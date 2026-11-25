package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Magic Lasso ({@link Spell#LASSO}, 1.63.0), a utility spell: a loop of golden light is thrown at the creature the
 * caster looks at (up to {@link Spell#power}: 12 / 18 / 24 blocks), tightens round it and drags it to the caster's feet.
 * Then it stays tied for {@link #tieTicks} (10 / 20 / 30 seconds), following the caster like an animal on a lead (pulled
 * when it falls more than {@link #SLACK} blocks behind). Casting again (free) lets it go. It does not take players nor
 * bosses. The server moves the creature; the clients draw the rope ({@link Shown}, client side in
 * {@code client.magic.LassoRenderer}).
 */
public final class Lasso {

    /** The loop's speed in the air (blocks a tick). */
    public static final double THROW_SPEED = 1.6D;
    /** It stops pulling this close to the caster. */
    public static final double CLOSE = 2.5D;
    /** While tied, it follows when farther than this. */
    public static final double SLACK = 4.5D;
    /** The most ticks it pulls for before just holding on. */
    private static final int MAX_PULL = 60;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.35F), 1.0F);

    public static final int THROW = 0;
    public static final int RELEASE = 1;

    /** Client: a lasso seen (set by the client setup). */
    public static Consumer<Shown> client = shown -> {
    };

    private static final Map<UUID, Tie> TIES = new ConcurrentHashMap<>();

    private static final class Tie {
        final ServerLevel level;
        final LivingEntity target;
        final long caught;
        final long until;
        final double breakAt;
        boolean pulling = true;

        Tie(ServerLevel level, LivingEntity target, long caught, long until, double breakAt) {
            this.level = level;
            this.target = target;
            this.caught = caught;
            this.until = until;
            this.breakAt = breakAt;
        }
    }

    private Lasso() {
    }

    /** Ticks a creature stays tied at {@code level}: 10 / 20 / 30 seconds. */
    public static int tieTicks(int level) {
        return 200 * Mth.clamp(level, 1, Spell.MAX_LEVEL);
    }

    /** Ticks the loop flies to reach a creature {@code distance} away. */
    public static int flyTicks(double distance) {
        return Math.max(3, Mth.ceil(distance / THROW_SPEED));
    }

    /** Whether {@code player} has a creature on the lasso (casting again lets it go). */
    public static boolean tied(ServerPlayer player) {
        return TIES.containsKey(player.getUUID());
    }

    /** The creature on {@code player}'s lasso (null: none). */
    @Nullable
    public static LivingEntity target(ServerPlayer player) {
        Tie tie = TIES.get(player.getUUID());
        return tie == null ? null : tie.target;
    }

    /** Whether the lasso can take {@code entity}: no players, no bosses. */
    public static boolean takes(Entity entity) {
        return entity instanceof LivingEntity living && !(entity instanceof Player) && !MagicPower.isBoss(living) && !MagicPower.immune(entity);
    }

    /**
     * Magic Lasso cast by {@code player} at {@code level}: throws the loop at the creature in sight. Returns false (nothing
     * spent) when there is none it can take.
     */
    public static boolean cast(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        double range = Magic.power(player, Spell.LASSO, level);
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        HitResult block = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getLocation();
        }
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(world, player, from, to,
                new AABB(from, to).inflate(1.0D), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player, 0.5F);
        if (hit == null) {
            player.displayClientMessage(Component.translatable("message.otherside.lasso.none", Math.round(range)).withStyle(ChatFormatting.GOLD), true);
            world.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        if (!takes(hit.getEntity())) {
            player.displayClientMessage(Component.translatable("message.otherside.lasso.too_strong").withStyle(ChatFormatting.GOLD), true);
            world.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        LivingEntity target = (LivingEntity) hit.getEntity();
        release(player);
        long now = world.getGameTime();
        int fly = flyTicks(player.distanceTo(target));
        TIES.put(player.getUUID(), new Tie(world, target, now + fly, now + fly + tieTicks(level), Math.max(24.0D, range * 1.5D)));
        show(world, THROW, player.getId(), target.getId(), fly);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 0.7F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.4F);
        return true;
    }

    /** Lets the creature on {@code player}'s lasso go (casting again; free). Returns false if there was none. */
    public static boolean release(ServerPlayer player) {
        Tie tie = TIES.remove(player.getUUID());
        if (tie == null) {
            return false;
        }
        show(tie.level, RELEASE, player.getId(), tie.target.getId(), 0);
        tie.level.playSound(null, tie.target.getX(), tie.target.getY(), tie.target.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 0.8F, 1.3F);
        return true;
    }

    /** Clears every lasso (tests). */
    public static void clear() {
        TIES.clear();
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (TIES.isEmpty()) {
            return;
        }
        TIES.entrySet().removeIf(e -> {
            ServerPlayer caster = event.getServer().getPlayerList().getPlayer(e.getKey());
            Tie tie = e.getValue();
            boolean over = tick(caster, tie);
            if (over) {
                show(tie.level, RELEASE, caster == null ? -1 : caster.getId(), tie.target.getId(), 0);
            }
            return over;
        });
    }

    /** One tick of a lasso; true when it is over. */
    private static boolean tick(@Nullable ServerPlayer caster, Tie tie) {
        LivingEntity target = tie.target;
        if (caster == null || !caster.isAlive() || caster.level() != tie.level || !target.isAlive() || target.level() != tie.level) {
            return true;
        }
        long now = tie.level.getGameTime();
        if (now < tie.caught) {
            return false; // the loop is still in the air
        }
        if (now == tie.caught) {
            tie.level.sendParticles(GOLD, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 16,
                    target.getBbWidth() * 0.5D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.5D, 0.0D);
            tie.level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 12,
                    0.3D, 0.3D, 0.3D, 0.4D);
            tie.level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
        }
        if (now >= tie.until) {
            return true;
        }
        Vec3 to = caster.position().subtract(target.position());
        double distance = to.length();
        if (distance > tie.breakAt) {
            return true; // left too far behind: the rope snaps
        }
        double speed;
        if (tie.pulling) {
            if (distance <= CLOSE || now - tie.caught > MAX_PULL) {
                tie.pulling = false;
                target.setDeltaMovement(target.getDeltaMovement().multiply(0.2D, 1.0D, 0.2D));
                target.hurtMarked = true;
                return false;
            }
            speed = Math.min(0.9D, 0.3D + distance * 0.06D);
        } else if (distance > SLACK) {
            speed = Math.min(0.6D, 0.12D * (distance - SLACK) + 0.1D);
        } else {
            return false;
        }
        Vec3 dir = to.normalize();
        double lift = dir.y * speed;
        if (target.horizontalCollision) {
            lift = Math.max(lift, 0.42D); // over a step or a fence
        } else if (target.onGround()) {
            lift = Math.max(lift, 0.08D);
        }
        target.setDeltaMovement(dir.x * speed, Math.max(target.getDeltaMovement().y, lift), dir.z * speed);
        target.hurtMarked = true;
        target.resetFallDistance();
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        return false;
    }

    private static void show(ServerLevel world, int kind, int caster, int target, int ticks) {
        Shown shown = new Shown(kind, caster, target, ticks);
        Entity at = world.getEntity(target);
        for (ServerPlayer viewer : world.players()) {
            if ((at == null || viewer.distanceToSqr(at) < 96.0D * 96.0D) && viewer.connection != null && viewer.connection.hasChannel(Shown.TYPE)) {
                viewer.connection.send(shown);
            }
        }
    }

    /** A lasso seen: {@code kind} {@link #THROW} (from {@code caster} to {@code target}, flying {@code ticks}) or {@link #RELEASE}. */
    public record Shown(int kind, int caster, int target, int ticks) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "lasso_shown"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shown> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shown::kind,
                ByteBufCodecs.VAR_INT, Shown::caster,
                ByteBufCodecs.VAR_INT, Shown::target,
                ByteBufCodecs.VAR_INT, Shown::ticks,
                Shown::new);

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
