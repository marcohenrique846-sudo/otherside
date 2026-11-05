package com.marco.otherside.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The Stone Mimic: a square creature of stone that lives in the caves. Hidden, it is a stone block: it sits on the
 * block grid, square to it, doesn't move or make a sound, and can be stood on. When a player comes within
 * {@link #WAKE_RANGE} (or something hits it) it springs up on its four stubby legs, its lid of a mouth opening, and bites.
 * After {@link #CALM_TICKS} with nobody to chase it settles down on the grid and becomes stone again.
 */
public class StoneMimicEntity extends Monster {

    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(StoneMimicEntity.class, EntityDataSerializers.BOOLEAN);

    /** How close a player must come for it to wake. */
    public static final double WAKE_RANGE = 3.5D;
    /** Ticks without a target before it hides again. */
    public static final int CALM_TICKS = 160;
    /** The entity event of a bite (the mouth snapping on the client). */
    private static final byte BITE = 4;

    private int calm;
    /** Client: how unfolded it is (0 a block, 1 awake) and the bite under way (ticks left). */
    public float unfold;
    public float unfoldO;
    public int bite;

    public StoneMimicEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.FOLLOW_RANGE, 18.0D);
    }

    /** Spawns in the dark on stone below y 50 (where a stone block draws no attention). */
    public static boolean checkMimicSpawnRules(EntityType<StoneMimicEntity> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.NATURAL && pos.getY() >= 50) {
            return false;
        }
        BlockState below = level.getBlockState(pos.below());
        return checkMonsterSpawnRules(type, level, spawnType, pos, random)
                && (spawnType != MobSpawnType.NATURAL || below.is(BlockTags.BASE_STONE_OVERWORLD));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HIDDEN, true);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true) {
            @Override
            public boolean canUse() {
                return !StoneMimicEntity.this.isHidden() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !StoneMimicEntity.this.isHidden() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F) {
            @Override
            public boolean canUse() {
                return !StoneMimicEntity.this.isHidden() && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return !StoneMimicEntity.this.isHidden() && super.canUse();
            }
        });
    }

    public boolean isHidden() {
        return this.entityData.get(HIDDEN);
    }

    /** Becomes a stone block: square on the grid, still. */
    public void hide() {
        this.entityData.set(HIDDEN, true);
        this.setTarget(null);
        this.getNavigation().stop();
        this.calm = 0;
        float yaw = Math.round(this.getYRot() / 90.0F) * 90.0F;
        this.moveTo(Mth.floor(this.getX()) + 0.5D, this.getY(), Mth.floor(this.getZ()) + 0.5D, yaw, 0.0F);
        this.setYBodyRot(yaw);
        this.setYHeadRot(yaw);
        this.yBodyRotO = yaw;
        this.yHeadRotO = yaw;
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
    }

    /** Springs up, turning on {@code target} (if any). */
    public void wake(@Nullable LivingEntity target) {
        if (!this.isHidden()) {
            return;
        }
        this.entityData.set(HIDDEN, false);
        this.calm = 0;
        if (target != null && !(target instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            this.setTarget(target);
        }
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.35D, 0.0D));
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                    this.getX(), this.getY() + 0.5D, this.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.15D);
        }
        this.playSound(SoundEvents.STONE_BREAK, 1.0F, 0.6F);
        this.playSound(SoundEvents.GRINDSTONE_USE, 0.7F, 0.6F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.unfoldO = this.unfold;
            float want = this.isHidden() ? 0.0F : 1.0F;
            this.unfold += Mth.clamp(want - this.unfold, -0.12F, 0.25F);
            if (this.bite > 0) {
                this.bite--;
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.isHidden()) {
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            this.getNavigation().stop();
            Player near = this.level().getNearestPlayer(this.getX(), this.getY() + 0.5D, this.getZ(), WAKE_RANGE,
                    p -> !p.isSpectator() && !((Player) p).isCreative());
            if (near != null) {
                this.wake(near);
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.distanceToSqr(target) > 20.0D * 20.0D) {
            if (++this.calm >= CALM_TICKS && this.onGround()) {
                this.hide();
            }
        } else {
            this.calm = 0;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.isHidden() && !this.level().isClientSide) {
            this.wake(source.getEntity() instanceof LivingEntity living ? living : null);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        this.level().broadcastEntityEvent(this, BITE);
        this.playSound(SoundEvents.STONE_BREAK, 0.8F, 1.3F);
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BITE) {
            this.bite = 8;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Hidden, it is solid like the block it pretends to be. */
    @Override
    public boolean canBeCollidedWith() {
        return this.isHidden() && this.isAlive();
    }

    @Override
    public boolean isPushable() {
        return !this.isHidden();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.isHidden()) {
            super.doPush(entity);
        }
    }

    @Override
    public boolean isSilent() {
        return this.isHidden() || super.isSilent();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isHidden() ? null : SoundEvents.GRINDSTONE_USE;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STONE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.STONE_STEP, 0.5F, 0.7F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, data);
        this.hide();
        return result;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hidden", this.isHidden());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(HIDDEN, !tag.contains("Hidden") || tag.getBoolean("Hidden"));
    }
}
