package com.marco.otherside.flesh;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.FleshFishEntity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** 1.106.0: a clot of blood the Flesh Amalgam spits: it blinds whom it hits with blood, and where it falls a pool is left that holds one's feet. */
public class BloodClotEntity extends ThrowableProjectile {

    private static final float DAMAGE = 7.0F;
    private static final double GRAVITY = 0.06D;
    private static final DustParticleOptions POOL = new DustParticleOptions(new Vector3f(0.42F, 0.0F, 0.04F), 1.6F);

    public BloodClotEntity(EntityType<? extends BloodClotEntity> type, Level level) {
        super(type, level);
    }

    public BloodClotEntity(Level level, LivingEntity owner) {
        super(OtherSide.BLOOD_CLOT.get(), owner, level);
    }

    /** Throws it in an arc from {@code from} that comes down at {@code to}. */
    public void toss(Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double far = way.horizontalDistance();
        double time = Math.max(8.0D, far / 0.85D);
        this.setDeltaMovement(way.x / time, way.y / time + GRAVITY * time / 2.0D, way.z / time);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY() + 0.25D, this.getZ(), 0.0D, 0.0D, 0.0D);
        } else if (this.tickCount > 160) {
            this.discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity other) {
        return super.canHitEntity(other) && !(other instanceof LivingEntity living && !FleshFishEntity.isPrey(living));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        LivingEntity owner = this.getOwner() instanceof LivingEntity living ? living : null;
        if (hit.getEntity().hurt(this.damageSources().mobProjectile(this, owner), DAMAGE) && hit.getEntity() instanceof LivingEntity struck) {
            struck.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            Blood.splash(struck, 3);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!this.level().isClientSide && hit.getDirection().getStepY() > 0) {
            AreaEffectCloud pool = new AreaEffectCloud(this.level(), hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
            pool.setOwner(this.getOwner() instanceof LivingEntity living ? living : null);
            pool.setRadius(1.5F);
            pool.setDuration(70);
            pool.setWaitTime(0);
            pool.setRadiusPerTick(-0.012F);
            pool.setParticle(POOL);
            pool.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            this.level().addFreshEntity(pool);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY() + 0.2D, this.getZ(), 26, 0.5D, 0.3D, 0.5D, 0.0D);
            this.playSound(OtherSide.FLESH_AMALGAM_SPLAT.get(), 1.2F, 0.9F + this.random.nextFloat() * 0.3F);
            this.discard();
        }
    }
}
