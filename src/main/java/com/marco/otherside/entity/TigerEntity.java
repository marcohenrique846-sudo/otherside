package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 1.93.0: the tiger of the Hearthlands' jungles (blockbench/tiger.bbmodel). It prowls and lies down to rest; it creeps
 * up on animals, breaks into a run and pounces. A player who comes near is warned with a roar; one who stays near all the
 * same, comes too close or hurts it is hunted down.
 */
public class TigerEntity extends PathfinderMob {

    public static final byte PROWL = 0;
    public static final byte STALK = 1;
    public static final byte ROAR = 2;
    public static final byte RUN = 3;
    public static final byte POUNCE = 4;
    public static final byte REST = 5;

    /** The roar, in ticks, and when in it the jaws open. */
    public static final int ROAR_TICKS = 40;
    private static final int ROAR_VOICE = 11;
    /** How near a player is warned, and how near is too near. */
    public static final double WARN = 12.0D;
    public static final double TOO_NEAR = 5.0D;
    /** One who is still this near a while after the warning is hunted too. */
    public static final double STILL_NEAR = 8.5D;
    private static final int PATIENCE = 60;

    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(TigerEntity.class, EntityDataSerializers.BYTE);

    public final AnimationState roarState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    /** How far (0..1) it is in each posture; client, for the model. */
    private final float[] posture = new float[6];
    private final float[] postureO = new float[6];

    private int roarCooldown;
    /** Ticks since the last warning. */
    private int warned = 10000;
    /** Ticks until it is hungry again. */
    private int fed = 200;

    public TigerEntity(EntityType<? extends TigerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.4D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35D)
                .add(Attributes.STEP_HEIGHT, 1.1D)
                .add(Attributes.SAFE_FALL_DISTANCE, 7.0D);
    }

    /** Only the Hearthlands' jungles: the biomes are the Overworld's own, which has no tigers (nor has the Spirit Dimension). */
    public static boolean checkTigerSpawnRules(EntityType<TigerEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) {
            return true;
        }
        BlockState ground = level.getBlockState(pos.below());
        return Hearthlands.in(level.getLevel()) && (ground.is(BlockTags.ANIMALS_SPAWNABLE_ON) || ground.is(BlockTags.DIRT));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, PROWL);
    }

    public byte getMode() {
        return this.entityData.get(MODE);
    }

    public void setMode(byte mode) {
        this.entityData.set(MODE, mode);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HuntGoal());
        this.goalSelector.addGoal(2, new RoarGoal());
        this.goalSelector.addGoal(4, new RestGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.72D, 0.004F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, this::provokedBy));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, 40, true, false, this::preysOn));
    }

    /** Whether a player asks for it: too near, or still near some time after the warning. */
    public boolean provokedBy(LivingEntity player) {
        if (this.level().getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        double far = this.distanceTo(player);
        return far < TOO_NEAR && this.getMode() != REST || far < STILL_NEAR && this.warned > ROAR_TICKS + PATIENCE && this.warned < 600;
    }

    public boolean preysOn(LivingEntity prey) {
        return this.fed <= 0 && this.getMode() != REST && prey.getBbWidth() < 1.2F && !(prey instanceof TamableAnimal pet && pet.isTame()) && !prey.hasCustomName();
    }

    public void hungry() {
        this.fed = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            this.roarCooldown = Math.max(0, this.roarCooldown - 1);
            this.fed = Math.max(0, this.fed - 1);
            this.warned = Math.min(10000, this.warned + 1);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            byte mode = this.getMode();
            for (int i = 0; i < this.posture.length; i++) {
                this.postureO[i] = this.posture[i];
                // (out of a leap at once; down to rest slowly)
                float pace = i == POUNCE ? 0.34F : i == REST ? 0.06F : 0.16F;
                this.posture[i] = Mth.clamp(this.posture[i] + (mode == i ? pace : -pace), 0.0F, 1.0F);
            }
        }
    }

    /** How far (0..1, eased) it is in a posture. */
    public float posture(byte mode, float partial) {
        return (float) Mth.smoothstep(Mth.lerp(partial, this.postureO[mode], this.posture[mode]));
    }

    /** For pictures: straight into a posture. */
    public void pose(byte mode) {
        for (int i = 0; i < this.posture.length; i++) {
            this.posture[i] = this.postureO[i] = i == mode ? 1.0F : 0.0F;
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MODE.equals(key) && this.level().isClientSide) {
            if (this.getMode() == ROAR) {
                this.roarState.start(this.tickCount);
            } else {
                this.roarState.stop();
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            this.attackState.start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity prey && !prey.isAlive() && !(prey instanceof Player)) {
            this.fed = 3600 + this.random.nextInt(3600);
            this.heal(8.0F);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && (this.getMode() == REST || this.getMode() == ROAR)) {
            this.setMode(PROWL);
        }
        return hurt;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 2;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.getMode() == REST ? null : OtherSide.TIGER_GROWL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.TIGER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.TIGER_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.9F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.WOLF_STEP, this.getMode() == STALK ? 0.04F : 0.16F, 0.8F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fed", this.fed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Fed")) {
            this.fed = tag.getInt("Fed");
        }
    }

    /** The hunt: creeping up while the prey is calm and far, then the run, the pounce and the paws. */
    private final class HuntGoal extends Goal {
        private int swing;
        private int pounceCooldown;
        private int crouch;
        private int air;
        private boolean struck;
        private int repath;
        private int lost;

        HuntGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = TigerEntity.this.getTarget();
            return target != null && target.isAlive() && TigerEntity.this.canAttack(target);
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse() && this.lost < 100
                    && TigerEntity.this.distanceTo(TigerEntity.this.getTarget()) < TigerEntity.this.getAttributeValue(Attributes.FOLLOW_RANGE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.crouch = this.air = this.lost = this.repath = 0;
            TigerEntity.this.setAggressive(true);
        }

        @Override
        public void stop() {
            TigerEntity.this.setAggressive(false);
            TigerEntity.this.setTarget(null);
            TigerEntity.this.setMode(PROWL);
            TigerEntity.this.getNavigation().stop();
            TigerEntity.this.warned = 10000;
        }

        @Override
        public void tick() {
            TigerEntity me = TigerEntity.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }
            this.swing--;
            this.pounceCooldown--;
            double far = me.distanceTo(target);
            boolean seen = me.getSensing().hasLineOfSight(target);
            this.lost = seen ? 0 : this.lost + 1;
            me.getLookControl().setLookAt(target, 40.0F, 40.0F);
            if (this.air > 0) {
                this.fly(me, target);
                return;
            }
            if (this.crouch > 0) {
                me.getNavigation().stop();
                me.setYRot(Mth.approachDegrees(me.getYRot(), towards(me, target), 20.0F));
                me.yBodyRot = me.getYRot();
                if (--this.crouch == 0) {
                    this.leap(me, target);
                }
                return;
            }
            // (one that has just been hit knows of it already)
            boolean calm = !(target instanceof Player) && target.getLastHurtByMob() != me && me.getLastHurtByMob() != target;
            boolean creep = calm && far > 9.0D && seen;
            me.setMode(creep ? STALK : RUN);
            if (!creep && this.pounceCooldown <= 0 && far > 3.4D && far < 7.5D && seen && me.onGround() && Math.abs(target.getY() - me.getY()) < 3.0D) {
                this.crouch = 7;
                me.setMode(STALK);
                return;
            }
            if (!creep && far < 2.1D && seen) {
                // a paw's length away is near enough: it does not walk into its prey
                me.getNavigation().stop();
                me.setYRot(Mth.approachDegrees(me.getYRot(), towards(me, target), 25.0F));
                this.repath = 0;
            } else if (--this.repath <= 0) {
                this.repath = 4 + me.random.nextInt(5);
                me.getNavigation().moveTo(target, creep ? 0.62D : 1.35D);
            }
            if (this.swing <= 0 && reaches(me, target, 1.7D) && seen) {
                this.swing = 22;
                me.level().broadcastEntityEvent(me, (byte) 4);
                me.doHurtTarget(target);
            }
        }

        private void leap(TigerEntity me, LivingEntity target) {
            Vec3 to = target.position().add(target.getDeltaMovement().multiply(6.0D, 0.0D, 6.0D)).subtract(me.position());
            double flat = Math.max(0.1D, to.horizontalDistance());
            double push = Math.min(1.05D, flat / 7.2D);
            me.setDeltaMovement(to.x / flat * push, 0.42D + Mth.clamp(to.y, 0.0D, 2.5D) * 0.1D, to.z / flat * push);
            me.hasImpulse = true;
            me.setMode(POUNCE);
            me.playSound(OtherSide.TIGER_GROWL.get(), 1.2F, 1.25F);
            this.air = 1;
            this.struck = false;
            this.pounceCooldown = 90 + me.random.nextInt(60);
        }

        private void fly(TigerEntity me, LivingEntity target) {
            if (!this.struck && reaches(me, target, 0.9D)) {
                this.struck = true;
                this.swing = 16;
                if (me.doHurtTarget(target)) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2), me);
                }
            }
            if (++this.air > 5 && me.onGround() || this.air > 40 || me.isInWater()) {
                this.air = 0;
                me.setMode(RUN);
            }
        }
    }

    private static float towards(Entity from, Entity to) {
        return (float) (Mth.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static boolean reaches(TigerEntity me, LivingEntity target, double by) {
        return me.getBoundingBox().inflate(by, 0.6D, by).intersects(target.getBoundingBox());
    }

    /** The warning: a roar, and then it stands facing them for a while, giving them time to go. */
    private final class RoarGoal extends Goal {
        private Player at;
        private int time;

        RoarGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (TigerEntity.this.roarCooldown > 0 || TigerEntity.this.getTarget() != null || !TigerEntity.this.onGround()) {
                return false;
            }
            this.at = TigerEntity.this.level().getNearestPlayer(TigerEntity.this.getX(), TigerEntity.this.getY(), TigerEntity.this.getZ(), WARN,
                    p -> p instanceof LivingEntity l && l.canBeSeenAsEnemy());
            return this.at != null && TigerEntity.this.hasLineOfSight(this.at);
        }

        @Override
        public boolean canContinueToUse() {
            return this.time < ROAR_TICKS + PATIENCE + 20 && TigerEntity.this.getTarget() == null && TigerEntity.this.hurtTime == 0
                    && TigerEntity.this.distanceTo(this.at) < WARN + 4.0D;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.time = 0;
            TigerEntity.this.getNavigation().stop();
            TigerEntity.this.setMode(ROAR);
            TigerEntity.this.roarCooldown = 500 + TigerEntity.this.random.nextInt(200);
            TigerEntity.this.warned = 0;
        }

        @Override
        public void tick() {
            TigerEntity.this.getLookControl().setLookAt(this.at, 30.0F, 30.0F);
            TigerEntity.this.setYRot(Mth.approachDegrees(TigerEntity.this.getYRot(), towards(TigerEntity.this, this.at), 12.0F));
            if (++this.time == ROAR_VOICE) {
                TigerEntity.this.playSound(OtherSide.TIGER_ROAR.get(), 2.6F, 0.95F + TigerEntity.this.random.nextFloat() * 0.1F);
            }
            if (this.time == ROAR_TICKS) {
                TigerEntity.this.setMode(PROWL);
            }
        }

        @Override
        public void stop() {
            if (TigerEntity.this.getMode() == ROAR) {
                TigerEntity.this.setMode(PROWL);
            }
        }
    }

    /** Lying down for a while, when no one is about. */
    private final class RestGoal extends Goal {
        private int time;

        RestGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return TigerEntity.this.random.nextInt(reducedTickDelay(900)) == 0 && TigerEntity.this.onGround() && !TigerEntity.this.isInWater()
                    && TigerEntity.this.getTarget() == null && TigerEntity.this.getNavigation().isDone()
                    && TigerEntity.this.level().getNearestPlayer(TigerEntity.this, WARN + 4.0D) == null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.time > 0 && TigerEntity.this.getTarget() == null && TigerEntity.this.hurtTime == 0 && TigerEntity.this.onGround()
                    && TigerEntity.this.getMode() == REST;
        }

        @Override
        public void start() {
            this.time = this.adjustedTickDelay(400 + TigerEntity.this.random.nextInt(900));
            TigerEntity.this.getNavigation().stop();
            TigerEntity.this.setMode(REST);
        }

        @Override
        public void tick() {
            this.time--;
        }

        @Override
        public void stop() {
            if (TigerEntity.this.getMode() == REST) {
                TigerEntity.this.setMode(PROWL);
            }
        }
    }
}
