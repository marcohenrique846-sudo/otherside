package com.marco.otherside.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * Small, harmless butterfly of forests and plains. Flutters around in daylight and now and then rests on a flower.
 * Very fragile (2 HP); half of them drop a Butterfly Body when killed (loot table entities/butterfly).
 */
public class ButterflyEntity extends PathfinderMob implements FlyingAnimal {

    public static final int VARIANTS = 4;
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(ButterflyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(ButterflyEntity.class, EntityDataSerializers.BOOLEAN);

    public ButterflyEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.FLYING_SPEED, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 12.0D);
    }

    /** Daylight on grass/dirt in the open: forests and plains during the day. */
    public static boolean checkSpawnRules(EntityType<ButterflyEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) && level.getMaxLocalRawBrightness(pos) >= 10;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
        builder.define(RESTING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.8D));
        this.goalSelector.addGoal(2, new RestOnFlowerGoal(this));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        this.setVariant(this.random.nextInt(VARIANTS));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    public int getVariant() {
        return this.entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, Math.floorMod(variant, VARIANTS));
    }

    public boolean isResting() {
        return this.entityData.get(RESTING);
    }

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

    // Light and fluttery: no fall damage, no stepping sounds, does not shove anyone around
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", this.getVariant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setVariant(tag.getInt("Variant"));
    }

    /** Flies to a nearby flower and rests on it for a few seconds, wings slowly opening and closing. */
    static class RestOnFlowerGoal extends Goal {
        private final ButterflyEntity butterfly;
        @Nullable
        private BlockPos flower;
        private int restTicks;
        private int searchCooldown;

        RestOnFlowerGoal(ButterflyEntity butterfly) {
            this.butterfly = butterfly;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--this.searchCooldown > 0) {
                return false;
            }
            this.searchCooldown = 100 + this.butterfly.random.nextInt(100);
            BlockPos origin = this.butterfly.blockPosition();
            for (BlockPos pos : BlockPos.withinManhattan(origin, 6, 3, 6)) {
                if (this.butterfly.level().getBlockState(pos).is(BlockTags.FLOWERS)) {
                    this.flower = pos.immutable();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            this.restTicks = 60 + this.butterfly.random.nextInt(80);
            moveToFlower();
        }

        private void moveToFlower() {
            Vec3 top = Vec3.atBottomCenterOf(this.flower).add(0.0D, 0.7D, 0.0D);
            this.butterfly.getNavigation().moveTo(top.x, top.y, top.z, 1.0D);
        }

        @Override
        public boolean canContinueToUse() {
            return this.flower != null && this.restTicks > 0 && this.butterfly.level().getBlockState(this.flower).is(BlockTags.FLOWERS);
        }

        @Override
        public void tick() {
            Vec3 top = Vec3.atBottomCenterOf(this.flower).add(0.0D, 0.7D, 0.0D);
            if (this.butterfly.position().distanceToSqr(top) < 0.5D) {
                this.butterfly.getNavigation().stop();
                this.butterfly.setDeltaMovement(this.butterfly.getDeltaMovement().scale(0.5D));
                this.butterfly.entityData.set(RESTING, true);
                this.restTicks--;
            } else if (this.butterfly.getNavigation().isDone()) {
                moveToFlower();
            }
        }

        @Override
        public void stop() {
            this.butterfly.entityData.set(RESTING, false);
            this.flower = null;
        }
    }
}
