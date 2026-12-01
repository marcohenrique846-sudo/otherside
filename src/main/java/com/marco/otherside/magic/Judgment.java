package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Celestial Judgment ({@link Spell#JUDGMENT}), the grimoire's second advanced spell. It is held, not tapped: while the
 * caster keeps the cast key down, yellow pentagrams open one above the other in the sky over where they looked (the
 * clients draw them, see the client's JudgmentRenderer); let go before {@link #CHARGE} ticks and it fades, nothing
 * spent. Held to the end, it fires: a yellow laser falls from the pentagrams ({@link #FALL} ticks) and blasts a crater
 * {@link #RADIUS} blocks round (100 by 100 across, {@link #DEPTH} deep, everything up to {@link #HEIGHT} above swept
 * away), carved ring after ring outward over {@link #CARVE_TICKS} ticks so the server keeps up. Every creature in it but
 * the caster takes heavy magic damage (less toward the edge) and is flung away. Unbreakable blocks and blocks that hold
 * things (chests, furnaces...) are spared; nothing drops.
 */
public final class Judgment {

    /** Ticks the cast key must be held before the laser falls. */
    public static final int CHARGE = 60;
    /** Ticks the laser takes to fall from the sky. */
    public static final int FALL = 12;
    /** The crater: its radius (100 blocks across), how deep its middle goes and how high above it everything is swept away. */
    public static final int RADIUS = 50;
    public static final int DEPTH = 20;
    public static final int HEIGHT = 32;
    /** Ticks the crater takes to carve, from the middle out. */
    public static final int CARVE_TICKS = 30;
    /** How far the caster can aim it. */
    public static final double RANGE = 96.0D;
    /** How high over the ground the lowest pentagram opens (blocks). */
    public static final float SKY = 28.0F;
    /** Clients this far away are told (they see the pentagrams, the laser and the blast). */
    private static final double SEEN = 320.0D;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.88F, 0.25F), 2.5F);

    /** Phases told to the clients. */
    public static final int START = 0;
    public static final int CANCEL = 1;
    public static final int FIRE = 2;

    /** A caster holding the spell: where it will fall, since when, how strong, how big. */
    private record Charge(ResourceKey<Level> dimension, Vec3 at, long since, int level, int radius) {
    }

    /** A laser fired: it hits at {@code impactAt}; then its crater is carved. */
    private static final class Strike {
        final ResourceKey<Level> dimension;
        final Vec3 at;
        final long impactAt;
        final UUID caster;
        final float damage;
        final int radius;
        @Nullable
        Crater crater;

        Strike(ResourceKey<Level> dimension, Vec3 at, long impactAt, UUID caster, float damage, int radius) {
            this.dimension = dimension;
            this.at = at;
            this.impactAt = impactAt;
            this.caster = caster;
            this.damage = damage;
            this.radius = radius;
        }
    }

    private static final Map<UUID, Charge> CHARGING = new HashMap<>();
    private static final List<Strike> STRIKES = new ArrayList<>();

    /** Client: a judgment began, faded or fired (set by the client setup). */
    public static Consumer<Shown> client = shown -> {
    };

    private Judgment() {
    }

    // ---------------------------------------------------------------------
    // Holding, letting go, firing
    // ---------------------------------------------------------------------

    public static boolean isCharging(ServerPlayer player) {
        return CHARGING.containsKey(player.getUUID());
    }

    /** Lasers fired whose craters are not carved yet (for tests). */
    public static int strikes() {
        return STRIKES.size();
    }

    /** The damage at spell level {@code level} for {@code player} (with their grimoire). */
    public static float damage(ServerPlayer player, int level) {
        return Magic.power(player, Spell.JUDGMENT, level);
    }

    /** Where {@code player} aims it: what they look at (up to {@link #RANGE}), or the ground under the end of their look. */
    public static Vec3 aim(ServerPlayer player) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        HitResult hit = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
        HitResult ground = world.clip(new ClipContext(at.add(0.0D, 0.1D, 0.0D), at.subtract(0.0D, 64.0D, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player));
        return ground.getType() != HitResult.Type.MISS ? ground.getLocation() : at;
    }

    /** {@code player} starts holding it at spell level {@code level}: the pentagrams open over where they look. */
    public static void start(ServerPlayer player, int level, int radius) {
        startAt(player, level, radius, aim(player));
    }

    /** {@code player} starts holding it, falling on {@code at} (the demo picks the place). */
    public static void startAt(ServerPlayer player, int level, int radius, Vec3 at) {
        if (isCharging(player)) {
            return;
        }
        ServerLevel world = player.serverLevel();
        CHARGING.put(player.getUUID(), new Charge(world.dimension(), at, world.getGameTime(), level, radius));
        tell(world, new Shown(player.getId(), START, at.x, at.y, at.z, CHARGE, radius));
        player.displayClientMessage(Component.translatable("message.otherside.judgment.hold").withStyle(ChatFormatting.YELLOW), true);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 0.7F);
        world.playSound(null, at.x, at.y + SKY, at.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 6.0F, 0.6F);
    }

    /** {@code player} let go of the cast key: before the end of the charge, it fades (nothing is spent). */
    public static void release(ServerPlayer player) {
        Charge charge = CHARGING.remove(player.getUUID());
        if (charge != null) {
            fade(player, charge, "message.otherside.judgment.cancel");
        }
    }

    private static void fade(ServerPlayer player, Charge charge, String why) {
        ServerLevel world = player.serverLevel();
        tell(world, new Shown(player.getId(), CANCEL, charge.at().x, charge.at().y, charge.at().z, 0, charge.radius()));
        player.displayClientMessage(Component.translatable(why).withStyle(ChatFormatting.GRAY), true);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Held to the end: the mana is spent and the laser falls. Without the mana (or the grimoire) any more, it fades. */
    private static void fire(ServerPlayer player, Charge charge) {
        ServerLevel world = player.serverLevel();
        MagicData data = Magic.of(player);
        if (data.getMana() < Spell.JUDGMENT.manaCost && !player.getAbilities().instabuild) {
            fade(player, charge, "message.otherside.no_mana");
            return;
        }
        Magic.finish(player, Spell.JUDGMENT, false);
        long now = world.getGameTime();
        STRIKES.add(new Strike(world.dimension(), charge.at(), now + FALL, player.getUUID(), damage(player, charge.level()), charge.radius()));
        Vec3 at = charge.at();
        tell(world, new Shown(player.getId(), FIRE, at.x, at.y, at.z, FALL, charge.radius()));
        world.playSound(null, at.x, at.y + SKY, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 8.0F, 0.5F);
        world.playSound(null, at.x, at.y + SKY, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 8.0F, 1.4F);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (CHARGING.isEmpty() && STRIKES.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (Iterator<Map.Entry<UUID, Charge>> it = CHARGING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Charge> entry = it.next();
            Charge charge = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                it.remove();
                continue;
            }
            if (!player.isAlive() || player.isSpectator() || player.level().dimension() != charge.dimension() || !Magic.knowsGrimoireSpells(player)) {
                it.remove();
                fade(player, charge, "message.otherside.judgment.cancel");
                continue;
            }
            long held = player.level().getGameTime() - charge.since();
            if (held >= CHARGE) {
                it.remove();
                fire(player, charge);
            } else if (held % 10 == 0) {
                ServerLevel world = player.serverLevel();
                Vec3 at = charge.at();
                world.playSound(null, at.x, at.y + SKY, at.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 5.0F,
                        0.5F + 1.0F * held / CHARGE);
                world.sendParticles(GOLD, at.x, at.y + 0.5D, at.z, 20, charge.radius() * 0.2D, 0.3D, charge.radius() * 0.2D, 0.0D);
            }
        }
        for (Iterator<Strike> it = STRIKES.iterator(); it.hasNext(); ) {
            Strike strike = it.next();
            ServerLevel world = server.getLevel(strike.dimension);
            if (world == null) {
                it.remove();
                continue;
            }
            long now = world.getGameTime();
            if (now < strike.impactAt) {
                continue;
            }
            if (strike.crater == null) {
                strike.crater = impact(world, strike);
            }
            if (strike.crater.step(Math.max(1, Mth.ceil(strike.crater.columns() / (float) CARVE_TICKS)))) {
                it.remove();
            }
        }
    }

    /** The laser hits: everything in the crater's reach is hurt and flung, the blast is heard far away; the carving begins. */
    private static Crater impact(ServerLevel world, Strike s) {
        Vec3 at = s.at;
        double r = s.radius;
        Entity caster = world.getEntity(s.caster);
        AABB reach = new AABB(at, at).inflate(r, Math.max(DEPTH, HEIGHT), r);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, reach,
                e -> e.isAlive() && !e.isSpectator() && !MagicPower.immune(e) && e.position().subtract(at).horizontalDistanceSqr() <= r * r)) {
            if (victim.getUUID().equals(s.caster)) {
                // the caster is spared, and does not fall to death into their own crater
                victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, true));
                continue;
            }
            double d = Math.sqrt(victim.position().subtract(at).horizontalDistanceSqr());
            float falloff = (float) (1.0D - 0.6D * d / r);
            victim.hurt(caster != null ? MagicPower.spell(caster) : world.damageSources().magic(), s.damage * falloff);
            victim.igniteForSeconds(6.0F);
            Vec3 away = victim.position().subtract(at);
            Vec3 flat = away.horizontalDistanceSqr() < 1.0E-4D ? Vec3.ZERO : new Vec3(away.x, 0.0D, away.z).normalize();
            victim.push(flat.x * 2.4D * falloff, 1.2D * falloff + 0.4D, flat.z * 2.4D * falloff);
            victim.hurtMarked = true;
        }
        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1.0D, at.z, 12, r * 0.35D, 2.0D, r * 0.35D, 0.0D);
        world.sendParticles(ParticleTypes.FLASH, at.x, at.y + 2.0D, at.z, 4, 0.0D, 0.0D, 0.0D, 0.0D);
        world.sendParticles(GOLD, at.x, at.y + 2.0D, at.z, 400, r * 0.5D, 4.0D, r * 0.5D, 0.0D);
        world.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0D, at.z, 200, 3.0D, 6.0D, 3.0D, 0.6D);
        world.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5D, at.z, 80, r * 0.3D, 0.5D, r * 0.3D, 0.0D);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 16.0F, 0.5F);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 10.0F, 0.6F);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 16.0F, 0.6F);
        int depth = Math.max(2, Math.round(DEPTH * s.radius / (float) RADIUS));
        int height = Math.max(3, Math.round(HEIGHT * s.radius / (float) RADIUS));
        return new Crater(world, BlockPos.containing(at), s.radius, depth, height, world.getGameTime());
    }

    private static void tell(ServerLevel world, Shown shown) {
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(shown.x(), shown.y(), shown.z()) < SEEN * SEEN && viewer.connection != null && viewer.connection.hasChannel(Shown.TYPE)) {
                viewer.connection.send(shown);
            }
        }
    }

    // ---------------------------------------------------------------------
    // The crater
    // ---------------------------------------------------------------------

    /**
     * Whether a block {@code dx}, {@code dy}, {@code dz} from the middle of a crater (of {@code radius}, {@code depth},
     * {@code height}) is blown away: a bowl below the ground and a dome above it, both flattening toward the rim.
     */
    public static boolean inCrater(double dx, double dy, double dz, double radius, double depth, double height) {
        double r2 = (dx * dx + dz * dz) / (radius * radius);
        if (r2 > 1.0D) {
            return false;
        }
        double v = dy < 0.0D ? dy / depth : dy / height;
        return r2 + v * v <= 1.0D;
    }

    /**
     * A crater being carved, its columns from the middle out (a few each tick: {@link #step}). Its rim is a little
     * ragged; the bottom is left scorched (blackstone, magma, a few fires).
     */
    public static final class Crater {
        private final ServerLevel world;
        private final BlockPos center;
        private final int radius;
        private final int depth;
        private final int height;
        private final float phase;
        private final RandomSource random;
        /** Each column as (dx + radius) * (2 * radius + 1) + (dz + radius), nearest the middle first. */
        private final int[] columns;
        private int next;

        public Crater(ServerLevel world, BlockPos center, int radius, int depth, int height, long seed) {
            this.world = world;
            this.center = center;
            this.radius = radius;
            this.depth = depth;
            this.height = height;
            this.random = RandomSource.create(seed);
            this.phase = this.random.nextFloat() * Mth.TWO_PI;
            int side = 2 * radius + 1;
            List<Integer> list = new ArrayList<>();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz <= radius * radius) {
                        list.add((dx + radius) * side + dz + radius);
                    }
                }
            }
            Integer[] sorted = list.toArray(new Integer[0]);
            Arrays.sort(sorted, (a, b) -> Integer.compare(distance2(a), distance2(b)));
            this.columns = Arrays.stream(sorted).mapToInt(Integer::intValue).toArray();
        }

        private int distance2(int packed) {
            int side = 2 * this.radius + 1;
            int dx = packed / side - this.radius;
            int dz = packed % side - this.radius;
            return dx * dx + dz * dz;
        }

        public int columns() {
            return this.columns.length;
        }

        /** Carves the next {@code count} columns; returns whether the crater is done. */
        public boolean step(int count) {
            if (com.marco.otherside.world.FountainPlaza.inPlaza(this.world)) {
                this.next = this.columns.length; // 1.74.0: the Fountain Island is not carved
            }
            int side = 2 * this.radius + 1;
            int end = Math.min(this.columns.length, this.next + Math.max(0, count));
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (; this.next < end; this.next++) {
                int packed = this.columns[this.next];
                int dx = packed / side - this.radius;
                int dz = packed % side - this.radius;
                // a ragged rim
                float angle = (float) Math.atan2(dz, dx);
                double reach = this.radius * (0.93D + 0.07D * Mth.sin(angle * 5.0F + this.phase) * Mth.cos(angle * 3.0F - this.phase));
                int lowest = Integer.MAX_VALUE;
                for (int dy = -this.depth; dy <= this.height; dy++) {
                    if (!inCrater(dx, dy, dz, reach, this.depth, this.height)) {
                        continue;
                    }
                    lowest = Math.min(lowest, dy);
                    pos.set(this.center.getX() + dx, this.center.getY() + dy, this.center.getZ() + dz);
                    if (this.world.isOutsideBuildHeight(pos)) {
                        continue;
                    }
                    BlockState state = this.world.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(this.world, pos) < 0.0F || state.hasBlockEntity()) {
                        continue;
                    }
                    this.world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                if (lowest != Integer.MAX_VALUE) {
                    this.scorch(pos.set(this.center.getX() + dx, this.center.getY() + lowest - 1, this.center.getZ() + dz));
                }
            }
            return this.next >= this.columns.length;
        }

        /** The bottom of a column: sometimes blackstone or magma, now and then a fire on it. */
        private void scorch(BlockPos.MutableBlockPos floor) {
            if (this.world.isOutsideBuildHeight(floor)) {
                return;
            }
            BlockState state = this.world.getBlockState(floor);
            if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(this.world, floor) < 0.0F || !state.isSolid()) {
                return;
            }
            float roll = this.random.nextFloat();
            if (roll < 0.25F) {
                this.world.setBlock(floor, Blocks.BLACKSTONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (roll < 0.33F) {
                this.world.setBlock(floor, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            BlockPos above = floor.above();
            if (this.random.nextFloat() < 0.05F && this.world.getBlockState(above).isAir()) {
                this.world.setBlock(above, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    // ---------------------------------------------------------------------
    // Messages
    // ---------------------------------------------------------------------

    /**
     * Server to client: player {@code entity}'s judgment over ({@code x}, {@code y}, {@code z}): {@link #START}ed (the
     * pentagrams open over {@code ticks} ticks), {@link #CANCEL}led, or {@link #FIRE}d (the laser hits in {@code ticks}).
     */
    public record Shown(int entity, int phase, double x, double y, double z, int ticks, int radius) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "judgment"));
        public static final StreamCodec<FriendlyByteBuf, Shown> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeVarInt(p.phase);
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                    buf.writeVarInt(p.ticks);
                    buf.writeVarInt(p.radius);
                },
                buf -> new Shown(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
