package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Arcane Tentacles ({@link Spell#TENTACLE}, 1.63.0): violet tentacles of magic rise from the ground under a creature the
 * caster looks at (up to {@link #RANGE} blocks).
 * <ul>
 *   <li><b>Hold</b> (cast): three tentacles wrap the creature and lift it a little off the ground; it cannot move for
 *       {@link #holdTicks} (3 / 4 / 5 seconds) and is squeezed every second. Bosses break free in a second.</li>
 *   <li><b>Slam</b> (cast again while holding, free): the tentacles raise it high and smash it into the ground for the
 *       spell's {@link Spell#power} in damage.</li>
 *   <li><b>Lash</b> (cast sneaking, or at the ground): one great tentacle bursts out beside the spot and whips it, hurting
 *       and tossing up every creature there.</li>
 * </ul>
 * The server moves the creatures; the clients draw the tentacles ({@link Shown}, client side in
 * {@code client.magic.TentacleSpellRenderer}).
 */
public final class Tentacles {

    public static final double RANGE = 16.0D;
    /** Ticks the slam lifts the creature for before smashing it down. */
    public static final int SLAM_LIFT = 8;
    public static final double SLAM_HEIGHT = 3.2D;
    /** Ticks from the lash's cast to its hit (the tentacle rising and whipping down). */
    public static final int LASH_DELAY = 6;
    public static final double LASH_RADIUS = 1.6D;
    /** How high the hold lifts the creature, and how many ticks it takes. */
    public static final double LIFT = 0.6D;
    private static final int LIFT_TICKS = 6;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.62F, 0.3F, 0.95F), 1.2F);

    public static final int GRAB = 0;
    public static final int SLAM = 1;
    public static final int LASH = 2;
    public static final int RELEASE = 3;

    /** Client: tentacles seen (set by the client setup). */
    public static Consumer<Shown> client = shown -> {
    };

    private static final Map<UUID, Hold> HOLDS = new ConcurrentHashMap<>();
    private static final List<Lash> LASHES = new ArrayList<>();

    private static final class Hold {
        final ServerLevel level;
        final LivingEntity target;
        final Vec3 base;
        final long start;
        final long until;
        final int spellLevel;
        long slamAt = -1L;

        Hold(ServerLevel level, LivingEntity target, Vec3 base, long start, long until, int spellLevel) {
            this.level = level;
            this.target = target;
            this.base = base;
            this.start = start;
            this.until = until;
            this.spellLevel = spellLevel;
        }
    }

    private record Lash(ServerLevel level, UUID caster, Vec3 point, @Nullable LivingEntity target, long at, float damage) {
    }

    private Tentacles() {
    }

    /** Ticks the hold lasts at {@code level}: 3 / 4 / 5 seconds (a second for a boss). */
    public static int holdTicks(int level, boolean boss) {
        return boss ? 20 : (2 + Mth.clamp(level, 1, Spell.MAX_LEVEL)) * 20;
    }

    /** Whether {@code player}'s tentacles are holding a creature (casting again slams it). */
    public static boolean holding(ServerPlayer player) {
        Hold hold = HOLDS.get(player.getUUID());
        return hold != null && hold.slamAt < 0L && hold.target.isAlive() && hold.target.level() == player.level();
    }

    /** The creature {@code player}'s tentacles hold (null: none). */
    @Nullable
    public static LivingEntity held(ServerPlayer player) {
        Hold hold = HOLDS.get(player.getUUID());
        return hold == null ? null : hold.target;
    }

    /**
     * Arcane Tentacles cast by {@code player} at {@code level}: grabs the creature in sight, or (sneaking, or with no
     * creature in sight) lashes the spot. Returns 0 when there was nothing to aim at (nothing spent), 1 when cast, 2 when
     * it caught or hit a hostile mob.
     */
    public static int cast(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        HitResult block = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getLocation();
        }
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(world, player, from, to,
                new AABB(from, to).inflate(1.0D), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player, 0.4F);
        LivingEntity target = hit != null ? (LivingEntity) hit.getEntity() : null;
        float damage = Magic.power(player, Spell.TENTACLE, level);
        if (target != null && !player.isShiftKeyDown()) {
            grab(player, target, level);
            return target instanceof Enemy ? 2 : 1;
        }
        Vec3 point;
        if (target != null) {
            point = target.position();
        } else if (block instanceof BlockHitResult b && block.getType() == HitResult.Type.BLOCK) {
            point = Vec3.atBottomCenterOf(b.getBlockPos().relative(b.getDirection()));
            point = ground(world, point.add(0.0D, 0.5D, 0.0D));
        } else {
            player.displayClientMessage(Component.translatable("message.otherside.tentacle.none", Math.round(RANGE)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            world.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return 0;
        }
        lash(player, point, target, damage * 0.75F);
        return target instanceof Enemy ? 2 : 1;
    }

    /** The ground under {@code at} (up to 6 blocks down; {@code at} itself if there is none). */
    public static Vec3 ground(ServerLevel world, Vec3 at) {
        HitResult down = world.clip(new ClipContext(at, at.subtract(0.0D, 6.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return down.getType() == HitResult.Type.MISS ? at : down.getLocation();
    }

    private static void grab(ServerPlayer player, LivingEntity target, int level) {
        ServerLevel world = player.serverLevel();
        Hold old = HOLDS.remove(player.getUUID());
        if (old != null) {
            show(old.level, RELEASE, old.target.getId(), old.target.position(), 0);
        }
        long now = world.getGameTime();
        boolean boss = MagicPower.isBoss(target);
        int ticks = holdTicks(level, boss);
        Vec3 base = target.position();
        HOLDS.put(player.getUUID(), new Hold(world, target, base, now, now + ticks, level));
        show(world, GRAB, target.getId(), ground(world, base.add(0.0D, 0.3D, 0.0D)), ticks);
        burst(world, base, 1.0D);
        world.playSound(null, base.x, base.y, base.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.5F, 1.6F);
        world.playSound(null, base.x, base.y, base.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    /** The held creature is raised and smashed into the ground (cast again while holding; free). */
    public static boolean slam(ServerPlayer player) {
        Hold hold = HOLDS.get(player.getUUID());
        if (hold == null || hold.slamAt >= 0L || !hold.target.isAlive()) {
            return false;
        }
        hold.slamAt = hold.level.getGameTime();
        show(hold.level, SLAM, hold.target.getId(), hold.target.position(), SLAM_LIFT);
        hold.level.playSound(null, hold.target.getX(), hold.target.getY(), hold.target.getZ(), SoundEvents.WARDEN_ATTACK_IMPACT,
                SoundSource.PLAYERS, 0.6F, 1.4F);
        return true;
    }

    private static void lash(ServerPlayer player, Vec3 point, @Nullable LivingEntity target, float damage) {
        ServerLevel world = player.serverLevel();
        LASHES.add(new Lash(world, player.getUUID(), point, target, world.getGameTime() + LASH_DELAY, damage));
        show(world, LASH, target == null ? -1 : target.getId(), point, LASH_DELAY);
        burst(world, point, 0.7D);
        world.playSound(null, point.x, point.y, point.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    /** The ground bursts open where tentacles come out of it. */
    private static void burst(ServerLevel world, Vec3 at, double spread) {
        BlockState below = world.getBlockState(BlockPos.containing(at.x, at.y - 0.2D, at.z));
        if (!below.isAir()) {
            world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), at.x, at.y + 0.1D, at.z, 30, spread * 0.5D, 0.1D, spread * 0.5D, 0.15D);
        }
        world.sendParticles(VIOLET, at.x, at.y + 0.2D, at.z, 20, spread * 0.5D, 0.2D, spread * 0.5D, 0.0D);
        world.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.2D, at.z, 8, spread * 0.4D, 0.1D, spread * 0.4D, 0.02D);
    }

    private static void show(ServerLevel world, int kind, int target, Vec3 at, int ticks) {
        Shown shown = new Shown(kind, target, new Vector3f((float) at.x, (float) at.y, (float) at.z), ticks);
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(at) < 96.0D * 96.0D && viewer.connection != null && viewer.connection.hasChannel(Shown.TYPE)) {
                viewer.connection.send(shown);
            }
        }
    }

    /** Clears every hold and lash (tests). */
    public static void clear() {
        HOLDS.clear();
        LASHES.clear();
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!HOLDS.isEmpty()) {
            HOLDS.entrySet().removeIf(e -> tickHold(event.getServer().getPlayerList().getPlayer(e.getKey()), e.getValue()));
        }
        if (!LASHES.isEmpty()) {
            Iterator<Lash> it = LASHES.iterator();
            while (it.hasNext()) {
                Lash lash = it.next();
                if (lash.level().getGameTime() >= lash.at()) {
                    it.remove();
                    hitLash(event.getServer().getPlayerList().getPlayer(lash.caster()), lash);
                }
            }
        }
    }

    /** One tick of a hold; true when it is over. */
    private static boolean tickHold(@Nullable ServerPlayer caster, Hold hold) {
        LivingEntity target = hold.target;
        long now = hold.level.getGameTime();
        if (!target.isAlive() || target.level() != hold.level || caster == null || caster.level() != hold.level) {
            show(hold.level, RELEASE, target.getId(), target.position(), 0);
            return true;
        }
        if (hold.slamAt >= 0L) {
            int t = (int) (now - hold.slamAt);
            if (t < SLAM_LIFT) {
                // raised high, slowing as it nears the top
                double k = (t + 1) / (double) SLAM_LIFT;
                double up = SLAM_HEIGHT * (1.0D - (1.0D - k) * (1.0D - k));
                pin(target, hold.base.add(0.0D, LIFT + up, 0.0D));
                return false;
            }
            // and smashed down
            Vec3 floor = ground(hold.level, hold.base.add(0.0D, 0.5D, 0.0D));
            pin(target, floor);
            target.hurt(MagicPower.spell(caster), Magic.power(caster, Spell.TENTACLE, hold.spellLevel));
            target.setDeltaMovement(0.0D, 0.25D, 0.0D);
            target.hurtMarked = true;
            target.resetFallDistance();
            burst(hold.level, floor, 1.6D);
            hold.level.sendParticles(ParticleTypes.EXPLOSION, floor.x, floor.y + 0.3D, floor.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            hold.level.playSound(null, floor.x, floor.y, floor.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.0F, 0.8F);
            show(hold.level, RELEASE, target.getId(), floor, 0);
            return true;
        }
        if (now >= hold.until) {
            target.resetFallDistance();
            show(hold.level, RELEASE, target.getId(), target.position(), 0);
            return true;
        }
        double k = Math.min(1.0D, (now - hold.start) / (double) LIFT_TICKS);
        pin(target, hold.base.add(0.0D, LIFT * k, 0.0D));
        if ((now - hold.start) % 20L == 19L) {
            target.hurt(MagicPower.spell(caster), 1.0F + 0.5F * hold.spellLevel);
            hold.level.sendParticles(VIOLET, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 6,
                    target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.0D);
        }
        return false;
    }

    /** Keeps {@code target} at {@code at}: no walking, no falling. */
    private static void pin(LivingEntity target, Vec3 at) {
        if (target instanceof ServerPlayer player) {
            if (player.position().distanceToSqr(at) > 0.04D) {
                player.teleportTo(at.x, at.y, at.z);
            }
        } else {
            target.setPos(at.x, at.y, at.z);
        }
        target.setDeltaMovement(Vec3.ZERO);
        target.resetFallDistance();
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }
    }

    private static void hitLash(@Nullable ServerPlayer caster, Lash lash) {
        ServerLevel world = lash.level();
        Vec3 point = lash.target() != null && lash.target().isAlive() ? lash.target().position() : lash.point();
        AABB box = new AABB(point, point).inflate(LASH_RADIUS, 1.5D, LASH_RADIUS);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && (caster == null || e != caster))) {
            victim.hurt(caster != null ? MagicPower.spell(caster) : world.damageSources().magic(), lash.damage());
            Vec3 away = victim.position().subtract(point);
            Vec3 push = away.horizontalDistanceSqr() < 1.0E-4D ? Vec3.ZERO : new Vec3(away.x, 0.0D, away.z).normalize().scale(0.4D);
            victim.push(push.x, 0.75D, push.z);
            victim.hurtMarked = true;
        }
        burst(world, point, 1.2D);
        world.sendParticles(ParticleTypes.SWEEP_ATTACK, point.x, point.y + 0.8D, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.playSound(null, point.x, point.y, point.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.6F);
        world.playSound(null, point.x, point.y, point.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 0.5F);
    }

    /**
     * Tentacles seen: {@code kind} {@link #GRAB} (around creature {@code target}, rooted at {@code at}, for
     * {@code ticks}), {@link #SLAM} (raising it for {@code ticks} and smashing it), {@link #LASH} (whipping {@code at},
     * or creature {@code target} when not -1, after {@code ticks}) or {@link #RELEASE} (letting it go).
     */
    public record Shown(int kind, int target, Vector3f at, int ticks) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "tentacles_shown"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shown> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shown::kind,
                ByteBufCodecs.VAR_INT, Shown::target,
                ByteBufCodecs.VECTOR3F, Shown::at,
                ByteBufCodecs.VAR_INT, Shown::ticks,
                Shown::new);

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
