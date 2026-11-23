package com.marco.otherside.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.UUID;

/**
 * The Silhouette's tornado (1.47.0): a funnel of wind and shadow that wanders after the nearest foe for {@link #LIFE} ticks,
 * drawing everything near into it, whirling and lifting what it catches, hurting it, and flinging it out when it dies down.
 * His own wind never touches him.
 */
public class SilhouetteTornadoEntity extends Entity {

    public static final int LIFE = 220;
    public static final double PULL = 9.0D;
    public static final double CORE = 2.2D;
    public static final double HEIGHT = 9.0D;
    private static final ParticleOptions DARK = new DustParticleOptions(new Vector3f(0.12F, 0.1F, 0.16F), 2.0F);
    private static final ParticleOptions GREY = new DustParticleOptions(new Vector3f(0.55F, 0.55F, 0.62F), 1.6F);

    @Nullable
    private UUID owner;

    public SilhouetteTornadoEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setOwner(Entity owner) {
        this.owner = owner.getUUID();
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.owner = tag.getUUID("Owner");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    /** 0 → 1 as it winds up, 1 while it rages, back to 0 as it dies down. */
    public float strength(float partial) {
        float t = this.tickCount + partial;
        return Math.min(1.0F, Math.min(t / 20.0F, (LIFE - t) / 20.0F));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.clientTick();
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (this.tickCount >= LIFE) {
            this.burst(level);
            this.discard();
            return;
        }
        float power = this.strength(0.0F);
        // it wanders slowly after the nearest foe
        Player prey = level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(24.0D),
                        p -> p.isAlive() && !p.isSpectator() && !p.isCreative())
                .stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
        Vec3 drift = Vec3.ZERO;
        if (prey != null) {
            Vec3 to = prey.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if (to.lengthSqr() > 1.0E-3D) {
                drift = to.normalize().scale(0.07D);
            }
        }
        double wobble = this.tickCount * 0.11D;
        drift = drift.add(Math.cos(wobble) * 0.03D, 0.0D, Math.sin(wobble * 1.3D) * 0.03D);
        this.setPos(this.getX() + drift.x, this.getY(), this.getZ() + drift.z);

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(PULL, 3.0D, PULL), this::catches)) {
            Vec3 to = this.position().subtract(e.position()).multiply(1.0D, 0.0D, 1.0D);
            double d = to.length();
            if (d > PULL) {
                continue;
            }
            Vec3 in = d > 1.0E-3D ? to.scale(1.0D / d) : Vec3.ZERO;
            Vec3 round = new Vec3(-in.z, 0.0D, in.x);
            double near = Math.sqrt(1.0D - d / PULL); // felt well out from it, strong close in
            Vec3 v = e.getDeltaMovement();
            // the wind sets how it moves (not a push added each tick, which would only swing it round in orbit): in and round
            Vec3 wind = in.scale(0.4D * near * power).add(round.scale(0.18D * near * power));
            double grip = 0.5D * power;
            double lift = v.y;
            if (d < CORE) {
                // caught: whirled round fast, held close and lifted
                wind = round.scale(0.45D * power).add(in.scale(0.1D * power));
                grip = 0.45D * power;
                lift = e.getY() - this.getY() < HEIGHT * 0.6D ? Math.max(v.y, 0.16D * power) : v.y;
                e.fallDistance = 0.0F;
                if (this.tickCount % 10 == 0) {
                    e.hurt(this.damageSources().indirectMagic(this, this.ownerEntity(level)), 3.0F);
                }
            }
            e.setDeltaMovement(Mth.lerp(grip, v.x, wind.x), lift, Mth.lerp(grip, v.z, wind.z));
            e.hurtMarked = true;
        }
        if (this.tickCount % 18 == 0) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 1.4F * power, 0.5F);
        }
        if (this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2D, this.getZ(), 4, 1.4D, 0.1D, 1.4D, 0.05D);
        }
    }

    private boolean catches(LivingEntity e) {
        return e.isAlive() && !(e instanceof SilhouetteEntity) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    @Nullable
    private Entity ownerEntity(ServerLevel level) {
        return this.owner == null ? null : level.getEntity(this.owner);
    }

    /** It dies down all at once, throwing out whatever it held. */
    private void burst(ServerLevel level) {
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 2.0D, this.getZ(), 60, 2.0D, 2.0D, 2.0D, 0.2D);
        for (int n = 0; n < 40; n++) {
            double a = Math.PI * 2.0D * n / 40.0D;
            level.sendParticles(com.marco.otherside.world.WaterParticles.VOID_WIND.get(), this.getX(), this.getY() + 0.5D + (n % 5) * 1.2D, this.getZ(),
                    0, Math.cos(a), 0.05D, Math.sin(a), 0.7D);
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(CORE + 1.0D, HEIGHT, CORE + 1.0D), this::catches)) {
            Vec3 out = e.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            Vec3 dir = out.lengthSqr() > 1.0E-3D ? out.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
            e.push(dir.x * 1.4D, 0.4D, dir.z * 1.4D);
            e.hurtMarked = true;
        }
    }

    /** A funnel of dust and cloud turning round, wide at the top, with grit at its foot. */
    private void clientTick() {
        float power = this.strength(0.0F);
        if (power <= 0.0F) {
            return;
        }
        Level level = this.level();
        double spin = this.tickCount * 0.5D;
        int rings = 14;
        for (int n = 0; n < rings; n++) {
            double h = HEIGHT * n / rings;
            double r = (0.5D + h * 0.32D) * power;
            double a = spin * (1.4D - h / HEIGHT * 0.6D) + n * 1.1D;
            double sway = Math.sin(this.tickCount * 0.08D + h * 0.4D) * 0.25D * h / HEIGHT;
            for (int k = 0; k < 2; k++) {
                double b = a + k * Math.PI;
                double x = this.getX() + Math.cos(b) * r + sway;
                double z = this.getZ() + Math.sin(b) * r;
                double tx = -Math.sin(b) * 0.25D;
                double tz = Math.cos(b) * 0.25D;
                ParticleOptions p = n < 4 ? DARK : (n + k) % 3 == 0 ? ParticleTypes.CLOUD : GREY;
                level.addParticle(p, x, this.getY() + h, z, tx, 0.04D, tz);
            }
        }
        // 1.48.0: curls of wind streaking round the funnel
        for (int k = 0; k < 3; k++) {
            double h = this.random.nextDouble() * HEIGHT;
            double r = (0.9D + h * 0.34D) * power;
            double b = this.random.nextDouble() * Math.PI * 2.0D;
            double speed = 0.45D + h * 0.05D;
            level.addParticle(com.marco.otherside.world.WaterParticles.VOID_WIND.get(), this.getX() + Math.cos(b) * r, this.getY() + h,
                    this.getZ() + Math.sin(b) * r, -Math.sin(b) * speed, 0.08D, Math.cos(b) * speed);
        }
        if (this.random.nextInt(2) == 0) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = 1.5D + this.random.nextDouble() * 2.5D;
            level.addParticle(ParticleTypes.LARGE_SMOKE, this.getX() + Math.cos(a) * r, this.getY() + 0.1D, this.getZ() + Math.sin(a) * r,
                    -Math.sin(a) * 0.2D, 0.03D, Math.cos(a) * 0.2D);
        }
        if (this.random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX() + (this.random.nextDouble() - 0.5D) * 3.0D,
                    this.getY() + this.random.nextDouble() * HEIGHT, this.getZ() + (this.random.nextDouble() - 0.5D) * 3.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }
}
