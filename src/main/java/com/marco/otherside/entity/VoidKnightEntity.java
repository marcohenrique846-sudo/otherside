package com.marco.otherside.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The Void Knight (1.48.0): a knight in black plate with a cyan light behind the slit of his visor, who walks the halls of the Void
 * Castle with a sword and a shield. He comes on behind his raised shield (blows from the front glance off it), lowers it to cut,
 * and from a few strides off he crouches and lunges, sword first. Three blows caught on his shield in a row and it is knocked
 * aside: he staggers, open, for two seconds.
 */
public class VoidKnightEntity extends Monster {

    public static final int STATE_GUARD = 0;
    public static final int STATE_WINDUP = 1;
    public static final int STATE_LUNGE = 2;
    public static final int STATE_STAGGER = 3;
    public static final int WINDUP_TICKS = 10;
    public static final int LUNGE_TICKS = 7;
    public static final int STAGGER_TICKS = 40;
    /** Blows caught on his shield in a row before it is knocked aside. */
    public static final int GUARD_HOLDS = 3;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(VoidKnightEntity.class, EntityDataSerializers.INT);

    private int stateTicks;
    private int attackCooldown;
    private int lungeCooldown = 60;
    private int caught;
    private boolean lungeHit;
    private Vec3 lungeDir = Vec3.ZERO;

    public VoidKnightEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        this.setDropChance(EquipmentSlot.MAINHAND, 0.04F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.04F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_GUARD);
    }

    public int getKnightState() {
        return this.entityData.get(STATE);
    }

    private int stateStart;

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.stateStart = this.tickCount;
        }
    }

    /** Ticks since his state last changed (for posing him on the client), from the renderer's {@code ageInTicks}. */
    public float stateAge(float ageInTicks) {
        return ageInTicks - this.stateStart;
    }

    private void setKnightState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FightGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, spawnType, data);
        this.arm();
        return out;
    }

    /** His sword (now and then a netherite one) and his shield. */
    public void arm() {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(this.random.nextFloat() < 0.15F ? Items.NETHERITE_SWORD : Items.IRON_SWORD));
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
    }

    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random, DifficultyInstance difficulty) {
    }

    // ---------------------------------------------------------------------
    // The shield
    // ---------------------------------------------------------------------

    private boolean hasShield() {
        return this.getOffhandItem().is(Items.SHIELD);
    }

    private void raiseShield() {
        if (this.hasShield() && !this.isUsingItem()) {
            this.startUsingItem(InteractionHand.OFF_HAND);
        }
    }

    private void lowerShield() {
        if (this.isUsingItem()) {
            this.stopUsingItem();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean blocked = amount > 0.0F && this.isDamageSourceBlocked(source);
        boolean hurt = super.hurt(source, amount);
        if (!this.level().isClientSide && blocked) {
            this.caught++;
            this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F + this.random.nextFloat() * 0.3F);
            if (this.caught >= GUARD_HOLDS) {
                // knocked aside: he staggers, open
                this.caught = 0;
                this.lowerShield();
                this.setKnightState(STATE_STAGGER);
                this.playSound(SoundEvents.SHIELD_BREAK, 1.2F, 0.7F);
                if (this.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 1.2D, this.getZ(), 16, 0.4D, 0.4D, 0.4D, 0.3D);
                }
            }
        } else if (hurt) {
            this.caught = 0;
        }
        return hurt;
    }

    // ---------------------------------------------------------------------
    // Ticking
    // ---------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            if (this.random.nextInt(10) == 0) {
                // the cold light behind his visor
                Vec3 eye = this.getEyePosition().add(this.getLookAngle().scale(0.3D));
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, eye.x, eye.y, eye.z, 0.0D, 0.01D, 0.0D);
            }
            if (this.getKnightState() == STATE_LUNGE) {
                this.level().addParticle(ParticleTypes.SWEEP_ATTACK, this.getX(), this.getY() + 1.0D, this.getZ(), 0.0D, 0.0D, 0.0D);
            }
            return;
        }
        this.stateTicks++;
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }
        if (this.lungeCooldown > 0) {
            this.lungeCooldown--;
        }
        int state = this.getKnightState();
        if (state == STATE_STAGGER && this.stateTicks >= STAGGER_TICKS) {
            this.setKnightState(STATE_GUARD);
        }
        if (state == STATE_WINDUP && this.stateTicks >= WINDUP_TICKS) {
            this.lunge();
        }
        if (state == STATE_LUNGE) {
            this.tickLunge();
        }
    }

    /** From the crouch: a dash forward, sword first, at whoever he faces. */
    private void lunge() {
        this.setKnightState(STATE_LUNGE);
        this.lungeHit = false;
        LivingEntity target = this.getTarget();
        Vec3 dir = target != null ? target.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D) : this.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        dir = dir.lengthSqr() > 1.0E-4D ? dir.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        this.lungeDir = dir;
        this.setDeltaMovement(dir.x * 1.0D, 0.12D, dir.z * 1.0D);
        this.hasImpulse = true;
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        this.playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.0F, 0.6F);
        this.swing(InteractionHand.MAIN_HAND);
    }

    private void tickLunge() {
        if (this.stateTicks <= LUNGE_TICKS - 2) {
            // driven on through the stride, not just thrown
            this.setDeltaMovement(this.lungeDir.x * 0.8D, this.getDeltaMovement().y, this.lungeDir.z * 0.8D);
        }
        LivingEntity target = this.getTarget();
        if (!this.lungeHit && target != null && target.isAlive() && this.getBoundingBox().inflate(0.6D).intersects(target.getBoundingBox())) {
            this.lungeHit = true;
            float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) + 3.0F;
            if (target.hurt(this.damageSources().mobAttack(this), damage)) {
                Vec3 push = target.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    push = push.normalize();
                    target.push(push.x * 0.9D, 0.3D, push.z * 0.9D);
                    target.hurtMarked = true;
                }
            }
        }
        if (this.stateTicks >= LUNGE_TICKS) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.3D, 1.0D, 0.3D));
            this.attackCooldown = 20;
            this.setKnightState(STATE_GUARD);
        }
    }

    // ---------------------------------------------------------------------
    // How he fights
    // ---------------------------------------------------------------------

    /** Shield up as he closes in; lowered for each cut; a lunge from a few strides off now and then. */
    private final class FightGoal extends Goal {
        private int repath;

        FightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = VoidKnightEntity.this.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void stop() {
            VoidKnightEntity.this.lowerShield();
            VoidKnightEntity.this.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            VoidKnightEntity k = VoidKnightEntity.this;
            LivingEntity t = k.getTarget();
            if (t == null) {
                return;
            }
            k.getLookControl().setLookAt(t, 30.0F, 30.0F);
            int state = k.getKnightState();
            double d = k.distanceTo(t);
            if (state == STATE_STAGGER) {
                k.getNavigation().stop();
                return;
            }
            if (state == STATE_WINDUP) {
                k.getNavigation().stop();
                k.lowerShield();
                k.setYRot(Mth.rotLerp(0.5F, k.getYRot(), (float) (Mth.atan2(t.getZ() - k.getZ(), t.getX() - k.getX()) * Mth.RAD_TO_DEG) - 90.0F));
                return;
            }
            if (state == STATE_LUNGE) {
                return;
            }
            if (d > 4.0D && d < 7.0D && k.lungeCooldown == 0 && k.hasLineOfSight(t) && k.onGround()) {
                k.lungeCooldown = 100 + k.random.nextInt(60);
                k.setKnightState(STATE_WINDUP);
                k.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.0F, 0.5F);
                return;
            }
            if (--this.repath <= 0) {
                this.repath = 5;
                k.getNavigation().moveTo(t, k.isUsingItem() ? 0.8D : 1.1D);
            }
            if (d < 2.8D && k.attackCooldown <= 0) {
                k.lowerShield();
                k.swing(InteractionHand.MAIN_HAND);
                k.doHurtTarget(t);
                k.attackCooldown = 24;
            } else if (k.attackCooldown < 14 && d < 10.0D) {
                k.raiseShield(); // back behind it a moment after each cut
            }
        }
    }

    // ---------------------------------------------------------------------
    // Sounds, saving
    // ---------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ARMOR_EQUIP_CHAIN.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        this.playSound(SoundEvents.NETHERITE_BLOCK_STEP, 0.4F, 0.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Caught", this.caught);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.caught = tag.getInt("Caught");
    }

    /** For the GameTests: start a lunge now. */
    public void forceLunge() {
        this.setKnightState(STATE_WINDUP);
        this.stateTicks = WINDUP_TICKS - 1;
    }

    public int caughtBlows() {
        return this.caught;
    }
}
