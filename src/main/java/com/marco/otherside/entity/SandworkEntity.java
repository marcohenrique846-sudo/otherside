package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * 1.98.0: what the Dune Guardian's power leaves in the world, one entity of several {@link Kind}s: the circle that shows where
 * she will strike, the ring that runs along the ground, the obelisk that bursts out of it (and then stands: something to hide
 * behind when she calls the sun down), the crescent her third blow throws, her golden feathers and the ground her ray burned.
 * The server does the harm; the client draws it ({@code client/renderer/SandworkRenderer}) and throws the sand about.
 */
public class SandworkEntity extends Entity {

    public enum Kind {
        MARK, WAVE, OBELISK, CRESCENT, FEATHER, SCORCH
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SandworkEntity.class, EntityDataSerializers.INT);
    /** How far it reaches: a radius, a half width. */
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SandworkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SandworkEntity.class, EntityDataSerializers.INT);
    /** Ticks of warning before it does anything. */
    private static final EntityDataAccessor<Integer> WARM = SynchedEntityData.defineId(SandworkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EMBER = SynchedEntityData.defineId(SandworkEntity.class, EntityDataSerializers.BOOLEAN);
    /** A feather that has stuck in something: since when (its tick), else -1. */
    private static final EntityDataAccessor<Integer> STUCK = SynchedEntityData.defineId(SandworkEntity.class, EntityDataSerializers.INT);

    /** An obelisk comes up in this many ticks, and sinks in {@link #SINK}. */
    public static final int RISE = 4;
    public static final int SINK = 14;
    public static final float OBELISK_WIDTH = 1.5F;
    public static final float OBELISK_HEIGHT = 5.0F;
    /** The ring's speed, in blocks a tick. */
    public static final float WAVE_SPEED = 0.55F;

    public static final ParticleOptions SAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    private static final ParticleOptions STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CUT_SANDSTONE.defaultBlockState());
    private static final ParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.28F), 1.1F);
    private static final ParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.36F, 0.1F), 1.2F);

    @Nullable
    private DuneGuardianEntity owner;
    private float damage;
    private final Set<Integer> struck = new HashSet<>();

    public SandworkEntity(EntityType<? extends SandworkEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** A new one, not yet in the world. */
    public static SandworkEntity of(DuneGuardianEntity owner, Kind kind, Vec3 at, float size, int warm, int life, float damage) {
        SandworkEntity made = new SandworkEntity(OtherSide.SANDWORK.get(), owner.level());
        made.owner = owner;
        made.damage = damage;
        made.entityData.set(KIND, kind.ordinal());
        made.entityData.set(SIZE, size);
        made.entityData.set(WARM, warm);
        made.entityData.set(LIFE, life);
        made.entityData.set(EMBER, owner.isEnraged());
        made.setPos(at);
        made.setYRot(owner.getYRot());
        made.refreshDimensions();
        return made;
    }

    /** Sends it along {@code way} (a crescent, a feather). */
    public SandworkEntity flying(Vec3 way) {
        this.setDeltaMovement(way);
        this.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
        this.setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(SIZE, 1.0F);
        builder.define(LIFE, 20);
        builder.define(WARM, 0);
        builder.define(EMBER, false);
        builder.define(STUCK, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key) || SIZE.equals(key)) {
            this.refreshDimensions();
        }
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(this.entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    public int warm() {
        return this.entityData.get(WARM);
    }

    public boolean ember() {
        return this.entityData.get(EMBER);
    }

    public int stuck() {
        return this.entityData.get(STUCK);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (this.kind()) {
            case OBELISK -> EntityDimensions.fixed(OBELISK_WIDTH, OBELISK_HEIGHT);
            case CRESCENT -> EntityDimensions.fixed(this.size() * 1.4F, 1.6F);
            case FEATHER -> EntityDimensions.fixed(0.5F, 0.5F);
            default -> EntityDimensions.fixed(this.size() * 2.0F, 0.4F);
        };
    }

    /** How far out of the ground an obelisk is (0..1) at {@code age} ticks. */
    public float raised(float age) {
        float up = Mth.clamp((age - this.warm()) / RISE, 0.0F, 1.0F);
        float down = Mth.clamp((this.life() - age) / SINK, 0.0F, 1.0F);
        return Math.min(1.0F - (1.0F - up) * (1.0F - up), down);
    }

    /** Whether it stands and hides what is behind it. */
    public boolean standing() {
        return this.kind() == Kind.OBELISK && this.raised(this.tickCount) > 0.7F;
    }

    @Override
    public boolean canBeCollidedWith() {
        return this.standing();
    }

    /** Whether something solid (a block, a standing obelisk) lies between the two points. */
    public static boolean covered(Level level, Entity who, Vec3 from, Vec3 to) {
        if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() != HitResult.Type.MISS) {
            return true;
        }
        return !level.getEntitiesOfClass(SandworkEntity.class, new AABB(from, to).inflate(1.0D),
                s -> s.standing() && s.getBoundingBox().inflate(0.15D).clip(from, to).isPresent()).isEmpty();
    }

    @Override
    public void tick() {
        super.tick();
        int age = this.tickCount;
        Kind kind = this.kind();
        if (kind == Kind.CRESCENT || kind == Kind.FEATHER && this.stuck() < 0) {
            this.fly(kind);
        }
        if (this.level().isClientSide) {
            this.effects(kind, age);
            return;
        }
        if (this.owner == null || this.owner.isRemoved() || age > this.life() || this.owner.isDeadOrDying() && kind != Kind.OBELISK) {
            this.discard();
            return;
        }
        switch (kind) {
            case WAVE -> this.wave(age * WAVE_SPEED);
            case OBELISK -> this.erupt(age - this.warm());
            case CRESCENT -> this.strike(this.getBoundingBox(), 0.7D, 0.32D, true);
            case FEATHER -> this.feather(age);
            case SCORCH -> {
                if (age % 10 == 0) {
                    AABB burning = this.getBoundingBox().inflate(0.0D, 0.6D, 0.0D);
                    for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, burning, this.owner::canHarm)) {
                        if (victim.hurt(this.damageSources().indirectMagic(this, this.owner), this.damage)) {
                            victim.igniteForSeconds(2.0F);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    private void fly(Kind kind) {
        Vec3 way = this.getDeltaMovement();
        Vec3 from = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        HitResult hit = this.level().clip(new ClipContext(from, from.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            if (kind == Kind.CRESCENT) {
                if (!this.level().isClientSide) {
                    this.playSound(OtherSide.DUNE_BURST.get(), 0.7F, 1.5F);
                    this.discard();
                }
            } else if (!this.level().isClientSide) {
                // it sticks out of the wall, or the floor
                Vec3 at = hit.getLocation().subtract(way.normalize().scale(0.15D));
                this.setPos(at.x, at.y - 0.25D, at.z);
                this.setDeltaMovement(Vec3.ZERO);
                this.entityData.set(STUCK, this.tickCount);
                this.entityData.set(LIFE, this.tickCount + (this.ember() ? 24 : 30));
            }
            return;
        }
        this.setPos(this.position().add(way));
    }

    /** The ring that runs along the ground: whoever stands on the ground as it passes is struck (one can jump it). */
    private void wave(float radius) {
        if (radius > this.size()) {
            this.discard();
            return;
        }
        AABB area = new AABB(this.position(), this.position()).inflate(radius + 1.0D, 1.6D, radius + 1.0D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, area, this.owner::canHarm)) {
            double far = Math.sqrt(victim.position().subtract(this.position()).horizontalDistanceSqr());
            boolean low = victim.getY() - this.getY() < 0.45D;
            if (low && Math.abs(far - radius) < 0.75D && this.struck.add(victim.getId())) {
                Vec3 out = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                if (victim.hurt(this.damageSources().mobAttack(this.owner), this.damage)) {
                    DuneGuardianEntity.launch(victim, out.x * 0.7D, 0.42D, out.z * 0.7D);
                }
            }
        }
    }

    private void erupt(int since) {
        if (since == 0) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), OtherSide.DUNE_OBELISK.get(), SoundSource.HOSTILE, 1.4F,
                    0.9F + this.random.nextFloat() * 0.2F);
        }
        if (since >= 0 && since <= RISE) {
            AABB box = this.getBoundingBox().inflate(0.35D, 0.0D, 0.35D);
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box, this.owner::canHarm)) {
                Vec3 out = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                out = out.lengthSqr() < 1.0E-3D ? new Vec3(1.0D, 0.0D, 0.0D).yRot(this.random.nextFloat() * Mth.TWO_PI) : out.normalize();
                if (this.struck.add(victim.getId())) {
                    victim.hurt(this.damageSources().mobAttack(this.owner), this.damage);
                    DuneGuardianEntity.launch(victim, out.x * 0.55D, 0.62D, out.z * 0.55D);
                }
            }
        }
    }

    private void strike(AABB box, double push, double up, boolean slow) {
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box, this.owner::canHarm)) {
            if (this.struck.add(victim.getId()) && victim.hurt(this.damageSources().mobProjectile(this, this.owner), this.damage)) {
                Vec3 way = this.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).normalize();
                DuneGuardianEntity.launch(victim, way.x * push, up, way.z * push);
                if (slow) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), this.owner);
                }
            }
        }
    }

    private void feather(int age) {
        if (this.stuck() < 0) {
            int before = this.struck.size();
            this.strike(this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(0.15D), 0.25D, 0.1D, false);
            if (this.struck.size() > before) {
                this.playSound(OtherSide.DUNE_FEATHER_HIT.get(), 0.8F, 1.0F);
                this.discard();
            }
        } else if (this.ember() && age == this.life()) {
            // enraged, the feathers burst
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), OtherSide.DUNE_BURST.get(), SoundSource.HOSTILE, 0.6F, 1.7F);
            this.strike(this.getBoundingBox().inflate(1.4D), 0.0D, 0.25D, false);
        }
    }

    // --- What it throws about (client)

    private void effects(Kind kind, int age) {
        Level level = this.level();
        var r = this.random;
        ParticleOptions light = this.ember() ? RED : GOLD;
        switch (kind) {
            case MARK -> {
                for (int i = 0; i < 2; i++) {
                    double a = r.nextDouble() * Math.PI * 2.0D;
                    level.addParticle(light, this.getX() + Math.cos(a) * this.size(), this.getY() + 0.1D, this.getZ() + Math.sin(a) * this.size(), 0.0D, 0.08D, 0.0D);
                }
            }
            case WAVE -> {
                float radius = age * WAVE_SPEED;
                int n = (int) (radius * 5.0F);
                for (int i = 0; i < n; i++) {
                    double a = (i + r.nextDouble()) / n * Math.PI * 2.0D;
                    double x = this.getX() + Math.cos(a) * radius;
                    double z = this.getZ() + Math.sin(a) * radius;
                    level.addParticle(this.under(x, z), x, this.getY() + 0.15D, z, Math.cos(a) * 0.12D, 0.28D + r.nextDouble() * 0.12D, Math.sin(a) * 0.12D);
                    if (i % 4 == 0) {
                        level.addParticle(light, x, this.getY() + 0.3D, z, 0.0D, 0.05D, 0.0D);
                    }
                }
            }
            case OBELISK -> {
                int since = age - this.warm();
                if (since < 0) {
                    double a = r.nextDouble() * Math.PI * 2.0D;
                    double far = r.nextDouble() * this.size();
                    double x = this.getX() + Math.cos(a) * far;
                    double z = this.getZ() + Math.sin(a) * far;
                    level.addParticle(this.under(x, z), x, this.getY() + 0.1D, z, 0.0D, 0.18D, 0.0D);
                } else if (since <= RISE) {
                    for (int i = 0; i < 26; i++) {
                        double a = r.nextDouble() * Math.PI * 2.0D;
                        level.addParticle(i % 3 == 0 ? STONE : SAND, this.getX() + Math.cos(a) * 0.9D, this.getY() + r.nextDouble(), this.getZ() + Math.sin(a) * 0.9D,
                                Math.cos(a) * 0.3D, 0.3D + r.nextDouble() * 0.5D, Math.sin(a) * 0.3D);
                    }
                } else if (age > this.life() - SINK) {
                    for (int i = 0; i < 4; i++) {
                        double a = r.nextDouble() * Math.PI * 2.0D;
                        level.addParticle(SAND, this.getX() + Math.cos(a) * 0.9D, this.getY() + 0.1D, this.getZ() + Math.sin(a) * 0.9D, 0.0D, 0.1D, 0.0D);
                    }
                } else if (r.nextInt(4) == 0) {
                    level.addParticle(light, this.getRandomX(0.7D), this.getY() + 4.6D + r.nextDouble() * 0.6D, this.getRandomZ(0.7D), 0.0D, 0.02D, 0.0D);
                }
            }
            case CRESCENT -> {
                Vec3 side = new Vec3(0.0D, 0.0D, this.size()).yRot(-(this.getYRot() + 90.0F) * Mth.DEG_TO_RAD);
                for (int i = 0; i < 6; i++) {
                    double k = r.nextDouble() * 2.0D - 1.0D;
                    level.addParticle(i % 2 == 0 ? SAND : light, this.getX() + side.x * k, this.getY() + 0.1D + r.nextDouble() * 0.8D, this.getZ() + side.z * k, 0.0D, 0.12D, 0.0D);
                }
            }
            case FEATHER -> {
                if (this.stuck() < 0) {
                    level.addParticle(light, this.getX(), this.getY() + 0.25D, this.getZ(), 0.0D, 0.0D, 0.0D);
                } else if (this.ember() && age >= this.life() - 1) {
                    for (int i = 0; i < 14; i++) {
                        level.addParticle(i % 2 == 0 ? ParticleTypes.FLAME : RED, this.getX(), this.getY() + 0.3D, this.getZ(),
                                r.nextGaussian() * 0.12D, r.nextDouble() * 0.2D, r.nextGaussian() * 0.12D);
                    }
                }
            }
            case SCORCH -> {
                if (r.nextInt(2) == 0) {
                    level.addParticle(r.nextInt(3) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE, this.getRandomX(0.5D), this.getY() + 0.1D, this.getRandomZ(0.5D),
                            0.0D, 0.04D, 0.0D);
                }
            }
        }
    }

    /** Dust of what is underfoot there. */
    private ParticleOptions under(double x, double z) {
        BlockPos below = BlockPos.containing(x, this.getY() - 0.4D, z);
        var state = this.level().getBlockState(below);
        return state.isAir() ? SAND : new BlockParticleOption(ParticleTypes.BLOCK, state);
    }

    // --- It is no thing one can touch

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0D * 96.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0D);
    }
}
