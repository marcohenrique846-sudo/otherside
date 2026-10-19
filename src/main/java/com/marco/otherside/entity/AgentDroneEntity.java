package com.marco.otherside.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Combat drone deployed by Agent B-75. Flies low around the target and fires laser shots.
 * Each shot is aimed where the target was when charging started, so moving dodges it.
 */
public class AgentDroneEntity extends FlyingMob implements Enemy {

    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(AgentDroneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final ParticleOptions LASER = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 0.9F);
    private static final int LIFETIME = 700;
    private static final int CHARGE_TIME = 15;

    @Nullable
    private UUID ownerId;
    @Nullable
    private AgentB75Entity ownerCache;
    private float orbitAngle;
    private int life;
    private int shotCooldown = 40;
    private int chargeTicks = -1;
    private Vec3 lockedAim = Vec3.ZERO;

    public AgentDroneEntity(EntityType<? extends FlyingMob> type, Level level) {
        super(type, level);
        this.xpReward = 3;
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.FLYING_SPEED, 0.4D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGING, false);
    }

    public boolean isCharging() {
        return this.entityData.get(CHARGING);
    }

    public void setOwner(AgentB75Entity owner) {
        this.ownerId = owner.getUUID();
        this.ownerCache = owner;
    }

    public void setOrbitOffset(float angle) {
        this.orbitAngle = angle;
    }

    public boolean isOwnedBy(AgentB75Entity agent) {
        return agent.getUUID().equals(this.ownerId);
    }

    @Nullable
    private AgentB75Entity getOwner() {
        if (this.ownerCache != null && !this.ownerCache.isRemoved()) {
            return this.ownerCache;
        }
        if (this.ownerId != null && this.level() instanceof ServerLevel level && level.getEntity(this.ownerId) instanceof AgentB75Entity agent) {
            this.ownerCache = agent;
            return agent;
        }
        return null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        this.life++;

        AgentB75Entity owner = this.getOwner();
        if (this.life > LIFETIME || ((owner == null || !owner.isAlive()) && this.life > 40)) {
            this.selfDestruct();
            return;
        }

        LivingEntity target = owner != null ? owner.getTarget() : null;
        if (target == null || !target.isAlive()) {
            target = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 24.0D,
                    e -> e instanceof Player p && !p.isCreative() && !p.isSpectator());
        }
        this.setTarget(target);

        // Movement: orbit the target at low altitude (or hover above the owner)
        this.orbitAngle += 0.035F;
        Vec3 desired;
        if (target != null) {
            desired = new Vec3(target.getX() + Mth.cos(this.orbitAngle) * 5.5D, target.getY() + 2.5D, target.getZ() + Mth.sin(this.orbitAngle) * 5.5D);
        } else if (owner != null) {
            desired = new Vec3(owner.getX() + Mth.cos(this.orbitAngle) * 3.0D, owner.getY() + 4.5D, owner.getZ() + Mth.sin(this.orbitAngle) * 3.0D);
        } else {
            desired = this.position();
        }
        BlockPos desiredPos = BlockPos.containing(desired);
        if (!level.getBlockState(desiredPos).getCollisionShape(level, desiredPos).isEmpty()) {
            desired = desired.add(0.0D, 2.0D, 0.0D);
        }
        Vec3 delta = desired.subtract(this.position());
        Vec3 velocity = this.getDeltaMovement().add(delta.normalize().scale(0.06D * Math.min(1.0D, delta.length())));
        if (velocity.length() > 0.45D) {
            velocity = velocity.normalize().scale(0.45D);
        }
        this.setDeltaMovement(velocity);

        if (target != null) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            Vec3 d = target.position().subtract(this.position());
            this.setYRot((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F);
            this.yBodyRot = this.getYRot();
        }

        tickWeapon(level, target);
    }

    private void tickWeapon(ServerLevel level, @Nullable LivingEntity target) {
        if (this.chargeTicks >= 0) {
            this.chargeTicks++;
            level.sendParticles(LASER, this.getX(), this.getY() + 0.2D, this.getZ(), 2, 0.1D, 0.1D, 0.1D, 0.0D);
            if (this.chargeTicks >= CHARGE_TIME) {
                fire(level);
                this.chargeTicks = -1;
                this.entityData.set(CHARGING, false);
                this.shotCooldown = 45 + this.random.nextInt(25);
            }
            return;
        }
        if (this.shotCooldown > 0) {
            this.shotCooldown--;
            return;
        }
        if (target != null && this.hasLineOfSight(target) && this.distanceToSqr(target) < 24.0D * 24.0D) {
            this.lockedAim = target.getBoundingBox().getCenter();
            this.chargeTicks = 0;
            this.entityData.set(CHARGING, true);
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 0.8F, 2.0F);
        }
    }

    private void fire(ServerLevel level) {
        Vec3 from = this.position().add(0.0D, 0.2D, 0.0D);
        Vec3 dir = this.lockedAim.subtract(from).normalize();
        Vec3 end = from.add(dir.scale(24.0D));
        HitResult blockHit = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        LivingEntity hit = null;
        double best = Double.MAX_VALUE;
        AgentB75Entity owner = this.getOwner();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0D),
                e -> e.isAlive() && e != this && e != owner && !(e instanceof AgentDroneEntity)
                        && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            var clip = e.getBoundingBox().inflate(0.2D).clip(from, end);
            if (clip.isPresent()) {
                double dist = clip.get().distanceToSqr(from);
                if (dist < best) {
                    best = dist;
                    hit = e;
                    end = clip.get();
                }
            }
        }

        double length = end.distanceTo(from);
        for (double s = 0; s < length; s += 0.35D) {
            Vec3 p = from.add(dir.scale(s));
            level.sendParticles(LASER, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 4, 0.1D, 0.1D, 0.1D, 0.05D);
        this.playSound(SoundEvents.GUARDIAN_ATTACK, 0.6F, 2.0F);

        if (hit != null) {
            float damage = owner != null && owner.isEnraged() ? 5.0F : 4.0F;
            hit.hurt(this.damageSources().mobAttack(this), damage);
            hit.igniteForSeconds(2.0F);
        }
    }

    public void selfDestruct() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 10, 0.2D, 0.2D, 0.2D, 0.1D);
        }
        this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.6F);
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof AgentB75Entity || attacker instanceof AgentDroneEntity) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
        tag.putInt("Life", this.life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.ownerId = tag.getUUID("Owner");
        }
        this.life = tag.getInt("Life");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEE_LOOP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GENERIC_EXPLODE.value();
    }

    @Override
    public float getVoicePitch() {
        return 1.8F;
    }
}
