package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 1.96.0: the breath of a colossal dragon: a great ball of fire, or of ice, that bursts where it hits and hurts all round it (never
 * its owner, who rides with them, or their animals), burning or slowing. It breaks and lights nothing.
 */
public class DragonOrbEntity extends AbstractHurtingProjectile implements ItemSupplier {

    public static final double REACH = 4.5D;
    /** Client: how far from its path it is first drawn, in the mouth that breathed it (null: not looked for yet), and since when. */
    @Nullable
    public Vec3 slip;
    public float slipFrom;
    /** Breathed by a tamed dragon of itself: whom at. It hurts nobody else. */
    private boolean choosy;
    @Nullable
    private LivingEntity quarry;

    private static final EntityDataAccessor<Boolean> ICE = SynchedEntityData.defineId(DragonOrbEntity.class, EntityDataSerializers.BOOLEAN);

    public DragonOrbEntity(EntityType<? extends DragonOrbEntity> type, Level level) {
        super(type, level);
    }

    public DragonOrbEntity(Level level, ColossalDragonEntity owner, Vec3 from, Vec3 way) {
        super(OtherSide.DRAGON_ORB.get(), level);
        this.setOwner(owner);
        this.entityData.set(ICE, owner.isSnow());
        this.moveTo(from.x, from.y - this.getBbHeight() * 0.5D, from.z, owner.getYRot(), owner.getXRot());
        this.reapplyPosition();
        this.setDeltaMovement(way.normalize().scale(1.7D).add(owner.getDeltaMovement().scale(0.5D)));
        this.accelerationPower = 0.03D;
        this.hasImpulse = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ICE, false);
    }

    /** It is for {@code target} alone: whoever else is in the way or near it comes to no harm (1.101.0). */
    void only(@Nullable LivingEntity target) {
        this.choosy = true;
        this.quarry = target;
    }

    /** Whether it lets {@code target} be. */
    private boolean spares(Entity target) {
        return this.friend(target) || this.choosy && target != this.quarry && !(target instanceof EnderDragonPart part && part.parentMob == this.quarry);
    }

    public boolean isIce() {
        return this.entityData.get(ICE);
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(this.isIce() ? OtherSide.ICE_BALL.get() : Items.FIRE_CHARGE);
    }

    /** Whether {@code target} is of its own side: the dragon, its owner, whoever rides with them, their animals. */
    private boolean friend(Entity target) {
        if (!(this.getOwner() instanceof TamableAnimal dragon)) {
            return false;
        }
        return target == dragon || target == dragon.getOwner() || dragon.hasIndirectPassenger(target)
                || target instanceof TamableAnimal pet && pet.isTame() && dragon.getOwnerUUID() != null && dragon.getOwnerUUID().equals(pet.getOwnerUUID());
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !this.spares(target) && super.canHitEntity(target);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel server) {
            this.burst(server, hit.getLocation());
            this.discard();
        }
    }

    private void burst(ServerLevel server, Vec3 at) {
        Entity owner = this.getOwner();
        LivingEntity dragon = owner instanceof LivingEntity living ? living : null;
        for (LivingEntity one : server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(REACH))) {
            double far = Math.max(0.0D, one.getBoundingBox().getCenter().distanceTo(at) - one.getBbWidth() * 0.5D);
            if (this.spares(one) || far > REACH) {
                continue;
            }
            float much = (float) (14.0D * (1.0D - 0.6D * far / REACH));
            if (one.hurt(this.damageSources().mobProjectile(this, dragon), much)) {
                if (this.isIce()) {
                    one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2), dragon);
                    one.setTicksFrozen(Math.max(one.getTicksFrozen(), one.getTicksRequiredToFreeze() + 60));
                } else {
                    one.igniteForSeconds(6.0F);
                }
                Vec3 off = one.position().subtract(at).multiply(1.0D, 0.0D, 1.0D);
                one.push(off.x * 0.12D, 0.25D, off.z * 0.12D);
            }
        }
        server.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.8D, 0.8D, 0.8D, 0.0D);
        server.sendParticles(this.isIce() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, at.x, at.y, at.z, 90, 0.8D, 0.8D, 0.8D, 0.22D);
        server.sendParticles(this.isIce() ? new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, this.getItem()) : ParticleTypes.LAVA, at.x, at.y, at.z, 24, 0.6D, 0.6D, 0.6D, 0.3D);
        server.playSound(null, at.x, at.y, at.z, this.isIce() ? SoundEvents.GLASS_BREAK : SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 2.5F, this.isIce() ? 0.6F : 1.2F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(this.isIce() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, this.getRandomX(0.8D), this.getRandomY(), this.getRandomZ(0.8D), 0.0D, 0.0D, 0.0D);
            }
        } else if (this.tickCount > 100) {
            this.discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return this.isIce() ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ice", this.isIce());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(ICE, tag.getBoolean("Ice"));
    }
}
