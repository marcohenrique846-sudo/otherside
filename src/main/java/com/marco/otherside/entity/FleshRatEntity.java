package com.marco.otherside.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mutated Flesh Fish: a fast, tougher flesh rat. Created when a Flesh Fish eats its 4th mob and
 * the mutation roll hits (see {@link FleshFishEntity#growOnKill()}).
 */
public class FleshRatEntity extends Monster {

    private static final byte EVENT_ATTACK = 4;

    /** Ticks the rat spends "unfolding" after bursting out of a Flesh Fish. */
    public static final int EMERGE_DURATION = 15;

    /** Synced: set when this rat was just born from a mutation, so the client plays the emerge effect. */
    private static final EntityDataAccessor<Boolean> JUST_MUTATED = SynchedEntityData.defineId(
            FleshRatEntity.class, EntityDataSerializers.BOOLEAN);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();

    public FleshRatEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 12;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JUST_MUTATED, false);
    }

    public void markJustMutated() {
        this.entityData.set(JUST_MUTATED, true);
    }

    /** 0..1 while emerging from the fish (0 = just burst out), 1 afterwards. */
    public float getEmergeProgress(float partialTick) {
        if (!this.entityData.get(JUST_MUTATED)) {
            return 1.0F;
        }
        return Math.min(1.0F, (this.tickCount + partialTick) / EMERGE_DURATION);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.SCALE, 1.3D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4F));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, FleshFishEntity.class, FleshRatEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false, FleshFishEntity::isPrey));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.entityData.get(JUST_MUTATED) && this.tickCount > EMERGE_DURATION + 5) {
            this.entityData.set(JUST_MUTATED, false);
        }
        if (this.level().isClientSide() && this.entityData.get(JUST_MUTATED) && this.tickCount < EMERGE_DURATION) {
            // Steam and drips coming off the freshly formed body
            this.level().addParticle(ParticleTypes.WHITE_SMOKE, this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, 0.03D, 0.0D);
            this.level().addParticle(ParticleTypes.DRIPPING_LAVA, this.getRandomX(0.5D), this.getRandomY(), this.getRandomZ(0.5D), 0.0D, 0.0D, 0.0D);
        }
        if (this.level().isClientSide()) {
            this.idleState.animateWhen(!this.walkAnimation.isMoving(), this.tickCount);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            this.level().broadcastEntityEvent(this, EVENT_ATTACK);
        }
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_ATTACK) {
            this.attackState.start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        this.spawnAtLocation(new ItemStack(Items.PORKCHOP, 1 + this.random.nextInt(2)));
        this.spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH, 2 + this.random.nextInt(3)));
        if (this.random.nextFloat() < 0.25F) {
            this.spawnAtLocation(new ItemStack(Items.BONE, 1 + this.random.nextInt(2)));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.4F, 1.4F);
    }
}
