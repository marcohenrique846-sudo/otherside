package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 1.95.0: the ice monster of the Frozen Spires (blockbench/ice_monster.bbmodel). From afar it throws balls of ice that slow; to one
 * who comes near it goes with its claws. Fire hurts it more.
 */
public class IceMonsterEntity extends Monster {

    /** The throw: when in it the ball leaves the hand, and how long the whole of it is (ticks). */
    public static final int THROW_AT = 13;
    public static final int THROW_TICKS = 24;
    public static final int CLAW_AT = 7;
    public static final int CLAW_TICKS = 18;
    private static final byte EVENT_THROW = 70;
    private static final byte EVENT_CLAW = 71;

    public final AnimationState throwState = new AnimationState();
    public final AnimationState clawState = new AnimationState();

    public IceMonsterEntity(EntityType<? extends IceMonsterEntity> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 34.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    public static boolean checkIceMonsterSpawnRules(EntityType<IceMonsterEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return level.getDifficulty() != Difficulty.PEACEFUL && (reason == MobSpawnType.SPAWNER || ground.isValidSpawn(level, pos.below(), type));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new FightGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, source.is(DamageTypeTags.IS_FIRE) ? amount * 1.5F : amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(6) == 0) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, -0.02D, 0.0D);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_THROW) {
            this.throwState.start(this.tickCount);
        } else if (id == EVENT_CLAW) {
            this.clawState.start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Throws a ball of ice at {@code target}, from the right hand. */
    public void throwAt(LivingEntity target) {
        IceBallEntity ball = new IceBallEntity(this.level(), this).damage((float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.55F);
        Vec3 side = Vec3.directionFromRotation(0.0F, this.yBodyRot + 90.0F).scale(0.45D);
        ball.setPos(this.getX() + side.x, this.getEyeY() + 0.15D, this.getZ() + side.z);
        double dx = target.getX() - ball.getX();
        double dz = target.getZ() - ball.getZ();
        double dy = target.getY(0.6D) - ball.getY();
        double far = Math.sqrt(dx * dx + dz * dz);
        ball.shoot(dx, dy + far * 0.13D, dz, 1.35F, 5.0F - this.level().getDifficulty().getId());
        this.playSound(SoundEvents.SNOWBALL_THROW, 1.0F, 0.5F);
        this.level().addFreshEntity(ball);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OtherSide.ICE_MONSTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.ICE_MONSTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.ICE_MONSTER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SNOW_STEP, 0.35F, 0.7F);
    }

    /** Far off: stands and throws. Near: closes in and claws. Out of sight or too far: comes nearer. */
    private class FightGoal extends Goal {

        private int time;
        private boolean throwing;
        private boolean clawing;
        private int rest;

        FightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = IceMonsterEntity.this.getTarget();
            return target != null && target.isAlive() && IceMonsterEntity.this.canAttack(target);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.throwing = this.clawing = false;
            this.rest = 10;
            IceMonsterEntity.this.setAggressive(true);
        }

        @Override
        public void stop() {
            this.throwing = this.clawing = false;
            IceMonsterEntity.this.setAggressive(false);
            IceMonsterEntity.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            IceMonsterEntity me = IceMonsterEntity.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }
            me.getLookControl().setLookAt(target, 40.0F, 40.0F);
            double far = me.distanceTo(target);
            boolean seen = me.getSensing().hasLineOfSight(target);
            if (this.throwing || this.clawing) {
                me.getNavigation().stop();
                this.time++;
                if (this.throwing && this.time == THROW_AT) {
                    me.throwAt(target);
                } else if (this.clawing && this.time == CLAW_AT && me.isWithinMeleeAttackRange(target)) {
                    me.doHurtTarget(target);
                }
                if (this.time >= (this.throwing ? THROW_TICKS : CLAW_TICKS)) {
                    this.rest = this.throwing ? 22 + me.random.nextInt(18) : 6;
                    this.throwing = this.clawing = false;
                }
                return;
            }
            this.rest--;
            if (me.isWithinMeleeAttackRange(target) && seen) {
                if (this.rest <= 0) {
                    this.clawing = true;
                    this.time = 0;
                    me.level().broadcastEntityEvent(me, EVENT_CLAW);
                }
            } else if (far > 4.0D && far < 17.0D && seen) {
                if (this.rest <= 0) {
                    this.throwing = true;
                    this.time = 0;
                    me.level().broadcastEntityEvent(me, EVENT_THROW);
                } else if (far > 11.0D) {
                    me.getNavigation().moveTo(target, 0.9D);
                } else {
                    me.getNavigation().stop();
                }
            } else if (me.getNavigation().isDone() || me.tickCount % 10 == 0) {
                me.getNavigation().moveTo(target, 1.15D);
            }
        }
    }
}
