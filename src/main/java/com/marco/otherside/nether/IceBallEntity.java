package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** 1.95.0: a ball of ice, thrown by the ice monster, spat by the snow dragon or thrown by a player: whoever it hits is slowed. */
public class IceBallEntity extends ThrowableItemProjectile {

    /** How long it slows, in ticks. */
    public static final int SLOW = 100;
    private float damage = 2.0F;
    private boolean straight;

    public IceBallEntity(EntityType<? extends IceBallEntity> type, Level level) {
        super(type, level);
    }

    public IceBallEntity(Level level, LivingEntity owner) {
        super(OtherSide.ICE_BALL_ENTITY.get(), owner, level);
    }

    public IceBallEntity(Level level, double x, double y, double z) {
        super(OtherSide.ICE_BALL_ENTITY.get(), x, y, z, level);
    }

    public IceBallEntity damage(float damage) {
        this.damage = damage;
        return this;
    }

    /** Flies nearly straight (a dragon's breath drives it). */
    public IceBallEntity straight() {
        this.straight = true;
        return this;
    }

    @Override
    protected Item getDefaultItem() {
        return OtherSide.ICE_BALL.get();
    }

    @Override
    protected double getDefaultGravity() {
        return this.straight ? 0.004D : 0.03D;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && this.random.nextInt(2) == 0) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.1D, this.getZ(), 0.0D, 0.0D, 0.0D);
        }
        if (this.tickCount > 200) {
            this.discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            var bits = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(OtherSide.ICE_BALL.get()));
            for (int i = 0; i < 10; i++) {
                this.level().addParticle(i % 2 == 0 ? bits : ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(),
                        (this.random.nextDouble() - 0.5D) * 0.24D, this.random.nextDouble() * 0.2D, (this.random.nextDouble() - 0.5D) * 0.24D);
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        // a tame dragon's ice passes its owner and the owner's other pets
        if (this.getOwner() instanceof TamableAnimal pet && pet.isTame()
                && (target == pet.getOwner() || target instanceof TamableAnimal other && other.isTame() && pet.getOwnerUUID().equals(other.getOwnerUUID()))) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        Entity target = hit.getEntity();
        target.hurt(this.damageSources().thrown(this, this.getOwner()), this.damage);
        if (target instanceof LivingEntity living && !(living instanceof IceMonsterEntity) && living.canFreeze()) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW, 1), this.getOwner());
            // the frost at the edges of the sight, as in powder snow (not so much that it hurts)
            living.setTicksFrozen(Math.max(living.getTicksFrozen(), Math.min(living.getTicksRequiredToFreeze() - 5, living.getTicksFrozen() + 90)));
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!this.level().isClientSide) {
            this.level().broadcastEntityEvent(this, (byte) 3);
            this.playSound(SoundEvents.GLASS_BREAK, 0.5F, 1.4F + this.random.nextFloat() * 0.3F);
            this.discard();
        }
    }
}
