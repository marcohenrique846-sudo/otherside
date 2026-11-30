package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Meteor ({@link Spell#METEOR}), an advanced grimoire spell: a burning rock falls from high in the sky, slanting in
 * from ahead of the caster, onto where they look ({@link #FALL} ticks; the clients draw it, see the client's
 * MeteorRenderer). It hits with a real explosion ({@link #blast}: 7 / 8 / 9, TNT is 4) that burns the crater, and every
 * creature around but the caster takes heavy magic damage (less toward the edge), burns and is thrown away. A
 * smouldering meteorite of magma and blackstone is left in the crater. At levels 2 and 3, 2 and 4 smaller meteors fall
 * around it a moment later.
 */
public final class Meteor {

    /** Ticks the big meteor takes to fall. */
    public static final int FALL = 40;
    /** How far the caster can aim it, and how far down it falls to the ground from there. */
    public static final double RANGE = 64.0D;
    private static final double DROP = 32.0D;
    /** Where it falls from: this high over where it hits, and this far beyond it (away from the caster). */
    private static final double SKY = 75.0D;
    private static final double AHEAD = 35.0D;
    /** The big meteor's and the small ones' size (blocks across, as drawn). */
    public static final float BIG = 4.0F;
    public static final float SMALL = 1.8F;
    /** Clients this far away are told (they see it fall and hit). */
    private static final double SEEN = 256.0D;

    /** A meteor falling: from where to where, when it hits, how big and strong, whose. */
    private record Falling(ResourceKey<Level> dimension, Vec3 from, Vec3 to, long hitAt, boolean big, float damage, float blast, UUID caster) {
    }

    private static final List<Falling> FALLING = new ArrayList<>();

    /** Client: a meteor started falling (set by the client setup). */
    public static Consumer<Shown> client = shown -> {
    };

    private Meteor() {
    }

    /** The power of the big meteor's explosion at spell level {@code level} (a TNT block is 4). */
    public static float blast(int level) {
        return 6.0F + Math.max(1, Math.min(Spell.MAX_LEVEL, level));
    }

    /** How many smaller meteors fall around the big one at spell level {@code level}. */
    public static int smaller(int level) {
        return 2 * (Math.max(1, Math.min(Spell.MAX_LEVEL, level)) - 1);
    }

    /** Meteors falling now (for tests). */
    public static int falling() {
        return FALLING.size();
    }

    /** Calls the meteor down for {@code player} at spell level {@code level}; returns where the big one hits. */
    public static Vec3 cast(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        HitResult hit = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
        HitResult ground = world.clip(new ClipContext(at.add(0.0D, 0.1D, 0.0D), at.subtract(0.0D, DROP, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (ground.getType() != HitResult.Type.MISS) {
            at = ground.getLocation();
        }
        return castAt(player, level, at);
    }

    /** Calls the meteor down for {@code player} onto {@code at} (the tests and the demo pick the place). */
    public static Vec3 castAt(ServerPlayer player, int level, Vec3 at) {
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        float damage = Magic.power(player, Spell.METEOR, level);
        // it slants in from beyond where it hits, seen coming from ahead
        Vec3 flat = new Vec3(at.x - player.getX(), 0.0D, at.z - player.getZ());
        Vec3 away = flat.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, player.getYRot()) : flat.normalize();
        Vec3 side = new Vec3(-away.z, 0.0D, away.x);
        fall(world, new Falling(world.dimension(), at.add(away.scale(AHEAD)).add(side.scale(12.0D)).add(0.0D, SKY, 0.0D), at, now + FALL, true,
                damage, blast(level), player.getUUID()));
        RandomSource random = world.getRandom();
        for (int i = 0; i < smaller(level); i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 7.0D + random.nextDouble() * 8.0D;
            int x = Mth.floor(at.x + Math.cos(angle) * distance);
            int z = Mth.floor(at.z + Math.sin(angle) * distance);
            Vec3 spot = new Vec3(x + 0.5D, Math.min(world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), at.y + 12.0D), z + 0.5D);
            int late = 8 + i * 5 + random.nextInt(4);
            fall(world, new Falling(world.dimension(), spot.add(away.scale(AHEAD * 0.7D)).add(side.scale(random.nextGaussian() * 10.0D))
                    .add(0.0D, SKY * 0.8D, 0.0D), spot, now + FALL + late, false, damage * 0.4F, 3.0F, player.getUUID()));
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.6F);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 3.0F, 0.4F);
        return at;
    }

    private static void fall(ServerLevel world, Falling falling) {
        FALLING.add(falling);
        int ticks = (int) (falling.hitAt() - world.getGameTime());
        Shown shown = new Shown(falling.from(), falling.to(), falling.big() ? BIG : SMALL, ticks);
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(falling.to()) < SEEN * SEEN && viewer.connection != null && viewer.connection.hasChannel(Shown.TYPE)) {
                viewer.connection.send(shown);
            }
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (FALLING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        FALLING.removeIf(falling -> {
            ServerLevel world = server.getLevel(falling.dimension());
            if (world == null) {
                return true;
            }
            long left = falling.hitAt() - world.getGameTime();
            if (left > 0) {
                if (falling.big() && left % 10 == 0) {
                    // the roar of it coming down, louder as it nears
                    Vec3 p = falling.from().lerp(falling.to(), 1.0D - left / (double) FALL);
                    world.playSound(null, p.x, p.y, p.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 4.0F, 0.4F + 0.3F * (1.0F - left / (float) FALL));
                }
                return false;
            }
            impact(world, falling);
            return true;
        });
    }

    private static void impact(ServerLevel world, Falling f) {
        Vec3 at = f.to();
        double r = f.blast() * (f.big() ? 1.2D : 1.0D);
        Entity caster = world.getEntity(f.caster());
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r),
                e -> e.isAlive() && !e.isSpectator() && !e.getUUID().equals(f.caster()) && !MagicPower.immune(e) && e.distanceToSqr(at) <= r * r)) {
            double d = Math.sqrt(victim.distanceToSqr(at));
            float falloff = (float) (1.0D - 0.5D * d / r);
            victim.hurt(caster != null ? MagicPower.spell(caster) : world.damageSources().magic(), f.damage() * falloff);
            victim.igniteForSeconds(5.0F);
            Vec3 away = victim.position().subtract(at);
            Vec3 flat = away.horizontalDistanceSqr() < 1.0E-4D ? Vec3.ZERO : new Vec3(away.x, 0.0D, away.z).normalize();
            victim.push(flat.x * 1.4D * falloff, 0.8D * falloff + 0.3D, flat.z * 1.4D * falloff);
            victim.hurtMarked = true;
        }
        world.explode(caster, null, Cataclysm.sparing(f.caster()), at.x, at.y + 0.5D, at.z, f.blast(), true, Level.ExplosionInteraction.TNT);
        meteorite(world, at, f.big());
        double spread = r * 0.4D;
        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1.0D, at.z, f.big() ? 3 : 1, spread * 0.5D, 0.5D, spread * 0.5D, 0.0D);
        world.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5D, at.z, f.big() ? 60 : 15, spread, 0.3D, spread, 0.0D);
        world.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.5D, at.z, f.big() ? 140 : 30, spread, 0.4D, spread, 0.2D);
        world.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.5D, at.z, f.big() ? 40 : 8, spread, 0.5D, spread, 0.04D);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, f.big() ? 7.0F : 3.0F, f.big() ? 0.5F : 0.8F);
        if (f.big()) {
            world.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 4.0F, 0.6F);
        }
    }

    /**
     * What is left of it at the bottom of the crater: a lump of magma blocks with blackstone and basalt (the big one,
     * about 3 across) or a single magma block (a small one). Only air and what plants or liquids filled is replaced.
     */
    private static void meteorite(ServerLevel world, Vec3 at, boolean big) {
        if (com.marco.otherside.world.FountainPlaza.inPlaza(world)) {
            return; // 1.74.0: the Fountain Island takes no block
        }
        BlockPos bottom = BlockPos.containing(at);
        for (int i = 0; i < 12 && world.getBlockState(bottom.below()).canBeReplaced() && bottom.getY() > world.getMinBuildHeight(); i++) {
            bottom = bottom.below();
        }
        RandomSource random = world.getRandom();
        int reach = big ? 1 : 0;
        for (BlockPos pos : BlockPos.betweenClosed(bottom.offset(-reach, 0, -reach), bottom.offset(reach, reach, reach))) {
            int dx = pos.getX() - bottom.getX();
            int dy = pos.getY() - bottom.getY();
            int dz = pos.getZ() - bottom.getZ();
            if (dx * dx + dy * dy * 2 + dz * dz > 2 || !world.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            BlockState rock = !big || random.nextInt(3) > 0 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                    : random.nextBoolean() ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState();
            world.setBlock(pos, rock, 3);
        }
    }

    /** Server to client: a meteor falls from {@code from} to {@code to} in {@code fall} ticks, {@code size} across. */
    public record Shown(Vec3 from, Vec3 to, float size, int fall) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "meteor"));
        public static final StreamCodec<FriendlyByteBuf, Shown> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVec3(p.from);
                    buf.writeVec3(p.to);
                    buf.writeFloat(p.size);
                    buf.writeVarInt(p.fall);
                },
                buf -> new Shown(buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt()));

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
