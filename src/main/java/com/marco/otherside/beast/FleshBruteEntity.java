package com.marco.otherside.beast;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.FleshFishEntity;
import com.marco.otherside.entity.FleshRatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 1.101.0: what a Flesh Rat turns into after its tenth meal (blockbench/flesh_brute.bbmodel): a giant that claws twice, springs on what is out
 * of its reach, and mends itself with each thing it eats. It hunts all that lives but its own.
 */
public class FleshBruteEntity extends Beast {

    public static final Move CLAWS = new Move(0, 20, 7, 12);
    public static final Move POUNCE = new Move(1, 30, 9);
    /** How long it takes to come out of the rat, in which nothing hurts it, and when in that it howls. */
    public static final int BIRTH = 46;
    public static final int HOWL = 24;

    /** Ticks left of its birth. */
    private static final EntityDataAccessor<Integer> BORN = SynchedEntityData.defineId(FleshBruteEntity.class, EntityDataSerializers.INT);

    public final AnimationState birthState = new AnimationState();
    private boolean fell;
    private int nextPounce;

    public FleshBruteEntity(EntityType<? extends FleshBruteEntity> type, Level level) {
        super(type, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.SAFE_FALL_DISTANCE, 16.0D)
                .add(Attributes.STEP_HEIGHT, 1.1D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BORN, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, FleshFishEntity.class, FleshRatEntity.class, FleshBruteEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, FleshFishEntity::isPrey));
    }

    /** Fresh out of a rat: it unfolds before it does anything else. */
    public void bear() {
        this.entityData.set(BORN, BIRTH);
    }

    public boolean beingBorn() {
        return this.entityData.get(BORN) > 0;
    }

    /** 0 to 1 as it comes out of the rat's size. */
    public float grown(float partial) {
        int left = this.entityData.get(BORN);
        return left <= 0 ? 1.0F : Math.min(1.0F, (this.tickCount + partial) / HOWL);
    }

    @Override
    protected boolean foe(LivingEntity other) {
        return FleshFishEntity.isPrey(other);
    }

    /** It ate: some of its wounds close. */
    public void eat() {
        this.heal(14.0F);
        this.playSound(SoundEvents.GENERIC_EAT, 1.2F, 0.5F);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY(0.8D), this.getZ(), 14, 0.4D, 0.3D, 0.4D, 0.0D);
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.beingBorn();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !(this.beingBorn() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        int left = this.entityData.get(BORN);
        if (this.level().isClientSide) {
            this.birthState.animateWhen(left > 0, this.tickCount);
            if (left > 0) {
                this.level().addParticle(ParticleTypes.WHITE_SMOKE, this.getRandomX(0.7D), this.getRandomY(), this.getRandomZ(0.7D), 0.0D, 0.04D, 0.0D);
            }
        } else if (left > 0) {
            this.entityData.set(BORN, left - 1);
            int age = BIRTH - left;
            if (age < HOWL - 4 && age % 5 == 0) {
                this.playSound(SoundEvents.TURTLE_EGG_CRACK, 1.2F, 0.5F + age * 0.012F);
            } else if (age == HOWL) {
                this.howl();
            }
        }
    }

    private void howl() {
        this.voice(OtherSide.FLESH_BRUTE_ROAR.get(), 3.0F, 1.0F);
        ServerLevel level = (ServerLevel) this.level();
        level.sendParticles(ParticleTypes.GUST, this.getX(), this.getEyeY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY(0.6D), this.getZ(), 60, 1.0D, 1.0D, 1.0D, 0.0D);
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(5.0D), e -> e != this && e.isAlive() && this.foe(e) && this.canAttack(e))) {
            other.knockback(1.4D, this.getX() - other.getX(), this.getZ() - other.getZ());
            other.hurtMarked = true;
        }
    }

    @Override
    protected Move choose(LivingEntity target, double far, boolean seen) {
        if (this.isWithinMeleeAttackRange(target) && seen) {
            return CLAWS;
        }
        if (seen && far > 4.5D && far < 15.0D && this.onGround() && this.tickCount >= this.nextPounce && Math.abs(target.getY() - this.getY()) < 5.0D) {
            return POUNCE;
        }
        return null;
    }

    @Override
    public void begin(Move move) {
        super.begin(move);
        this.fell = false;
        this.voice(move == POUNCE ? OtherSide.FLESH_BRUTE_ROAR.get() : OtherSide.FLESH_BRUTE_AMBIENT.get(), move == POUNCE ? 1.4F : 1.0F, move == POUNCE ? 1.3F : 1.2F);
    }

    @Override
    protected boolean during(Move move, int time, LivingEntity target) {
        if (move == CLAWS) {
            this.face(target, 16.0F);
            if (time == 4 && this.distanceTo(target) > 1.6D) {
                Vec3 on = Vec3.directionFromRotation(0.0F, this.getYRot()).scale(0.42D);
                this.setDeltaMovement(this.getDeltaMovement().add(on.x, 0.0D, on.z));                // a step into the blow
            }
        } else if (time < 9) {
            this.face(target, 20.0F);
        } else if (time > 12 && !this.fell && (this.onGround() || this.isInWater() || time >= 28)) {
            this.fell = true;
            this.land(target);
        }
        return true;
    }

    @Override
    protected void strike(Move move, int n, LivingEntity target) {
        if (move == CLAWS) {
            if (n == 1) {
                target.invulnerableTime = 0;                                                          // the second is a blow of its own
            }
            this.sweep(1.8D, 0.6F, 0.5D, 0.0D, false, target);
            this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        } else {
            Vec3 to = target.position().subtract(this.position());
            double far = Math.max(0.1D, Math.sqrt(to.x * to.x + to.z * to.z));
            double push = Math.min(1.9D, Math.max(0.0D, far - 1.0D) / 7.2D);
            this.setDeltaMovement(to.x / far * push, 0.52D + Math.max(0.0D, to.y) * 0.09D, to.z / far * push);
            this.hasImpulse = true;
            this.playSound(SoundEvents.RAVAGER_STEP, 1.6F, 0.6F);
        }
    }

    /** It comes down on them. */
    private void land(LivingEntity target) {
        ServerLevel level = (ServerLevel) this.level();
        BlockState ground = level.getBlockState(this.getOnPos());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground), this.getX(), this.getY() + 0.1D, this.getZ(), 70, 1.4D, 0.1D, 1.4D, 0.2D);
        level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.2D, this.getZ(), 16, 1.3D, 0.1D, 1.3D, 0.05D);
        this.playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4F, 0.7F);
        this.sweep(2.4D, 0.85F, 0.9D, 0.35D, true, target);
        this.nextPounce = this.tickCount + 90 + this.random.nextInt(50);
    }

    @Override
    protected double chaseSpeed() {
        return 1.2D;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OtherSide.FLESH_BRUTE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.FLESH_BRUTE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.FLESH_BRUTE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.RAVAGER_STEP, 0.5F, 0.8F);
    }
}
