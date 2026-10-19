package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Pentagram Cataclysm ({@link Spell#CATACLYSM}): where the caster looks (or on the ground under it), a burning
 * pentagram opens; it charges for {@link #FUSE} ticks (the clients draw it, see the client's CataclysmRenderer) and
 * then bursts: every creature in its radius but the caster takes heavy magic damage (less toward the edge), burns and
 * is thrown up and away, and a real explosion ({@link #blast}: 8 / 10 / 12, TNT is 4) blows a burning crater in the
 * ground. The caster is never hurt by it.
 */
public final class Cataclysm {

    /** Ticks between the cast and the burst. */
    public static final int FUSE = 36;
    /** How far the caster can aim it, and how far down it falls to the ground from there. */
    public static final double RANGE = 32.0D;
    private static final double DROP = 24.0D;
    /** Clients this far away are told (they see the pentagram and the burst). */
    private static final double SEEN = 128.0D;
    private static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(1.0F, 0.2F, 0.3F), 2.0F);

    /** A pentagram charging: where, how big, when it bursts, whose, how strong. */
    private record Charging(ResourceKey<Level> dimension, Vec3 at, float radius, long burstAt, UUID caster, float damage, float blast) {
    }

    private static final List<Charging> CHARGING = new ArrayList<>();

    /** Client: a pentagram opened (set by the client setup). */
    public static Consumer<Shown> client = shown -> {
    };

    private Cataclysm() {
    }

    /** Opens the pentagram for {@code player} at spell level {@code level}; it bursts {@link #FUSE} ticks later. */
    public static Vec3 cast(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        HitResult hit = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
        // down onto the ground
        HitResult ground = world.clip(new ClipContext(at.add(0.0D, 0.1D, 0.0D), at.subtract(0.0D, DROP, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (ground.getType() != HitResult.Type.MISS) {
            at = ground.getLocation();
        }
        float radius = Spell.CATACLYSM.power(level);
        float damage = (24.0F + 8.0F * level) * Magic.grimoirePower(player);
        long burstAt = world.getGameTime() + FUSE;
        CHARGING.add(new Charging(world.dimension(), at, radius, burstAt, player.getUUID(), damage, blast(level)));
        Shown shown = new Shown(at.x, at.y, at.z, radius, FUSE);
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(at) < SEEN * SEEN && viewer.connection != null && viewer.connection.hasChannel(Shown.TYPE)) {
                viewer.connection.send(shown);
            }
        }
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.5F);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 2.0F, 0.6F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.5F);
        return at;
    }

    /** The power of the explosion at spell level {@code level} (a TNT block is 4). */
    public static float blast(int level) {
        return 6.0F + 2.0F * Math.max(1, Math.min(Spell.MAX_LEVEL, level));
    }

    /** Charging pentagrams (for tests). */
    public static int charging() {
        return CHARGING.size();
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (CHARGING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        CHARGING.removeIf(charging -> {
            ServerLevel world = server.getLevel(charging.dimension());
            if (world == null) {
                return true;
            }
            long now = world.getGameTime();
            if (now < charging.burstAt()) {
                if ((charging.burstAt() - now) % 6 == 0) {
                    // embers rising from the pentagram while it charges
                    world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, charging.at().x, charging.at().y + 0.2D, charging.at().z, 12,
                            charging.radius() * 0.4D, 0.1D, charging.radius() * 0.4D, 0.02D);
                    world.playSound(null, charging.at().x, charging.at().y, charging.at().z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS,
                            1.5F, 0.6F + 0.8F * (1.0F - (charging.burstAt() - now) / (float) FUSE));
                }
                return false;
            }
            burst(world, charging);
            return true;
        });
    }

    private static void burst(ServerLevel world, Charging c) {
        Vec3 at = c.at();
        double r = c.radius();
        Entity caster = world.getEntity(c.caster());
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, r, r),
                e -> e.isAlive() && !e.isSpectator() && !e.getUUID().equals(c.caster()) && !MagicPower.immune(e) && e.distanceToSqr(at) <= r * r)) {
            double d = Math.sqrt(victim.distanceToSqr(at));
            float falloff = (float) (1.0D - 0.5D * d / r);
            victim.hurt(caster != null ? MagicPower.spell(caster) : world.damageSources().magic(), c.damage() * falloff);
            victim.igniteForSeconds(4.0F);
            Vec3 away = victim.position().subtract(at);
            Vec3 flat = away.horizontalDistanceSqr() < 1.0E-4D ? Vec3.ZERO : new Vec3(away.x, 0.0D, away.z).normalize();
            victim.push(flat.x * 1.6D * falloff, 0.9D * falloff + 0.3D, flat.z * 1.6D * falloff);
            victim.hurtMarked = true;
        }
        // the crater: a real explosion (blocks broken, fires lit) that spares the caster
        world.explode(caster, null, sparing(c.caster()), at.x, at.y + 0.5D, at.z, c.blast(), true, Level.ExplosionInteraction.TNT);
        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1.0D, at.z, 3, r * 0.3D, 0.5D, r * 0.3D, 0.0D);
        world.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1.0D, at.z, 2, 0.0D, 0.0D, 0.0D, 0.0D);
        world.sendParticles(CRIMSON, at.x, at.y + 1.0D, at.z, 160, r * 0.5D, 1.5D, r * 0.5D, 0.0D);
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 0.5D, at.z, 120, r * 0.4D, 0.4D, r * 0.4D, 0.25D);
        world.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5D, at.z, 40, r * 0.4D, 0.3D, r * 0.4D, 0.0D);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 6.0F, 0.6F);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.7F);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 4.0F, 0.8F);
    }

    /** An explosion's rules that leave {@code caster} (and those magic cannot touch) unhurt and unpushed. */
    static net.minecraft.world.level.ExplosionDamageCalculator sparing(UUID caster) {
        return new net.minecraft.world.level.ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(net.minecraft.world.level.Explosion explosion, Entity entity) {
                return !entity.getUUID().equals(caster) && !MagicPower.immune(entity);
            }

            @Override
            public float getKnockbackMultiplier(Entity entity) {
                return entity.getUUID().equals(caster) || MagicPower.immune(entity) ? 0.0F : 1.0F;
            }
        };
    }

    /** Server to client: a pentagram opened at ({@code x}, {@code y}, {@code z}), bursting in {@code fuse} ticks. */
    public record Shown(double x, double y, double z, float radius, int fuse) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "cataclysm"));
        public static final StreamCodec<FriendlyByteBuf, Shown> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                    buf.writeFloat(p.radius);
                    buf.writeVarInt(p.fuse);
                },
                buf -> new Shown(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readVarInt()));

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
