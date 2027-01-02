package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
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
import org.joml.Vector3f;

import javax.annotation.Nullable;

public class FleshFishEntity extends Monster {

    public static final int MAX_GROWTH_STAGE = 3;
    /** Every this many kills the fish either splits or mutates into a Flesh Rat. */
    public static final int MEALS_TO_DUPLICATE = 4;
    /** No more splitting once this many Flesh Fish are already around, so they cannot flood the world. */
    public static final int MAX_NEARBY_FISH = 12;
    /** Chance that the 4th kill mutates the fish into a Flesh Rat instead of duplicating it. */
    public static final float MUTATION_CHANCE = 0.3F;

    /** How long the fish convulses before bursting into a Flesh Rat. */
    public static final int MUTATION_DURATION = 50;

    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.55F, 0.02F, 0.05F), 1.4F);
    public static final DustParticleOptions BLOOD_BIG = new DustParticleOptions(new Vector3f(0.45F, 0.0F, 0.05F), 2.5F);
    private static final DustParticleOptions BILE = new DustParticleOptions(new Vector3f(0.55F, 0.75F, 0.15F), 1.2F);

    private int meals;

    private static final EntityDataAccessor<Integer> GROWTH_STAGE = SynchedEntityData.defineId(
            FleshFishEntity.class,
            EntityDataSerializers.INT
    );
    /** 0 = normal, otherwise ticks spent mutating (synced so the client can shake / pulse / flash the model). */
    private static final EntityDataAccessor<Integer> MUTATION_TICKS = SynchedEntityData.defineId(
            FleshFishEntity.class,
            EntityDataSerializers.INT
    );

    public FleshFishEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D) // 4 damage per attack (2 hearts)
                .add(Attributes.SCALE, 1.15D); // Slightly bigger than silverfish
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GROWTH_STAGE, 0);
        builder.define(MUTATION_TICKS, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        // Aggressive: attacks any living entity that is not another FleshFish
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, FleshFishEntity.class, FleshRatEntity.class, com.marco.otherside.beast.FleshBruteEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this,
                LivingEntity.class,
                10,
                true,
                false,
                FleshFishEntity::isPrey
        ));
    }

    public int getGrowthStage() {
        return this.entityData.get(GROWTH_STAGE);
    }

    public void setGrowthStage(int stage) {
        this.entityData.set(GROWTH_STAGE, Math.min(stage, MAX_GROWTH_STAGE));
    }

    /** Flesh creatures hunt every living thing except their own kind. */
    public static boolean isPrey(LivingEntity target) {
        return target.isAlive() && !(target instanceof FleshFishEntity) && !(target instanceof FleshRatEntity)
                && !(target instanceof com.marco.otherside.beast.FleshBruteEntity) && !(target instanceof com.marco.otherside.flesh.FleshAmalgamEntity);
    }

    public boolean isMutating() {
        return this.entityData.get(MUTATION_TICKS) > 0;
    }

    /** 0..1 progress of the mutation, for the renderer. */
    public float getMutationProgress(float partialTick) {
        int ticks = this.entityData.get(MUTATION_TICKS);
        return ticks <= 0 ? 0.0F : Math.min(1.0F, (ticks + partialTick) / MUTATION_DURATION);
    }

    /** Starts the convulsing mutation; the fish bursts into a Flesh Rat after {@link #MUTATION_DURATION} ticks. */
    public void startMutation() {
        if (this.isMutating() || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.entityData.set(MUTATION_TICKS, 1);
        this.getNavigation().stop();
        serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE,
                this.getSoundSource(), 1.0F, 0.5F);
        serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 0.3D, this.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.02D);
    }

    /** Frozen in place while the body rebuilds itself. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.isMutating();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel serverLevel && this.isMutating() && this.isAlive()) {
            int ticks = this.entityData.get(MUTATION_TICKS) + 1;
            this.entityData.set(MUTATION_TICKS, ticks);
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            tickMutationEffects(serverLevel, ticks);
            if (ticks >= MUTATION_DURATION) {
                this.mutate();
            }
        }
    }

    private void tickMutationEffects(ServerLevel level, int ticks) {
        float progress = ticks / (float) MUTATION_DURATION;
        double x = this.getX();
        double y = this.getY() + this.getBbHeight() * 0.5D;
        double z = this.getZ();
        double spread = 0.25D + progress * 0.4D;

        // Blood and bile oozing out, more and more as it swells
        level.sendParticles(BLOOD, x, y, z, 2 + (int) (progress * 6), spread, spread * 0.6D, spread, 0.0D);
        if (ticks % 3 == 0) {
            level.sendParticles(BILE, x, y, z, 2, spread, 0.15D, spread, 0.0D);
            level.sendParticles(ParticleTypes.FALLING_LAVA, x, y + 0.2D, z, 1, spread * 0.5D, 0.05D, spread * 0.5D, 0.0D);
        }
        // Spiral of dark ink tightening around the body
        double angle = ticks * 0.6D;
        double radius = 0.9D - progress * 0.5D;
        for (int i = 0; i < 2; i++) {
            double a = angle + i * Math.PI;
            level.sendParticles(ParticleTypes.SQUID_INK, x + Math.cos(a) * radius, this.getY() + 0.1D + progress * 0.8D,
                    z + Math.sin(a) * radius, 0, 0.0D, 0.04D, 0.0D, 1.0D);
        }
        // Chunks of flesh ripping off
        if (ticks % 6 == 0) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.ROTTEN_FLESH)),
                    x, y, z, 4, 0.2D, 0.2D, 0.2D, 0.08D);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x, y + 0.2D, z, 1, 0.2D, 0.1D, 0.2D, 0.0D);
        }
        if (ticks > MUTATION_DURATION * 0.6F && ticks % 4 == 0) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 1, spread, 0.2D, spread, 0.03D);
        }
        // Heartbeat that speeds up, plus wet cracking sounds
        int beat = progress < 0.4F ? 14 : progress < 0.75F ? 9 : 5;
        if (ticks % beat == 0) {
            this.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.0F, 0.8F + progress * 0.6F);
        }
        if (ticks % 11 == 5) {
            this.playSound(SoundEvents.SLIME_SQUISH, 0.9F, 0.5F + progress * 0.4F);
            this.playSound(SoundEvents.SKELETON_HURT, 0.5F, 0.4F);
        }
    }

    public int getMeals() {
        return this.meals;
    }

    /**
     * Called whenever this fish kills something: grows on the first 3 kills (then stays at max size)
     * and on every 4th kill either splits off a new Flesh Fish (70%) or mutates into a Flesh Rat (30%).
     */
    public void growOnKill() {
        this.meals++;
        int currentStage = this.getGrowthStage();
        if (currentStage < MAX_GROWTH_STAGE) {
            int newStage = currentStage + 1;
            this.setGrowthStage(newStage);
            applyGrowthScale(newStage);
            this.heal(8.0F);

            // Sound and particles for growth
            this.playSound(SoundEvents.PLAYER_BURP, 0.9F, 1.3F);
            this.playSound(SoundEvents.SLIME_SQUISH_SMALL, 1.0F, 0.8F);

            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        this.getX(),
                        this.getY() + 0.3D,
                        this.getZ(),
                        10,
                        0.25D,
                        0.2D,
                        0.25D,
                        0.05D
                );
                serverLevel.sendParticles(
                        ParticleTypes.DAMAGE_INDICATOR,
                        this.getX(),
                        this.getY() + 0.3D,
                        this.getZ(),
                        8,
                        0.2D,
                        0.2D,
                        0.2D,
                        0.02D
                );
            }
        } else {
            this.playSound(SoundEvents.PLAYER_BURP, 0.9F, 0.9F);
            this.heal(4.0F);
        }

        if (this.meals >= MEALS_TO_DUPLICATE) {
            this.meals = 0;
            if (this.random.nextFloat() < MUTATION_CHANCE) {
                this.startMutation();
            } else {
                this.duplicate();
            }
        }
    }

    /** Turns this fish into a Flesh Rat in place: same spot, same target, same health fraction. */
    @Nullable
    public FleshRatEntity mutate() {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.isRemoved()) {
            return null;
        }
        FleshRatEntity rat = OtherSide.FLESH_RAT.get().create(serverLevel);
        if (rat == null) {
            return null;
        }
        rat.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
        rat.setYHeadRot(this.getYHeadRot());
        rat.setYBodyRot(this.yBodyRot);
        rat.setHealth(rat.getMaxHealth() * Math.max(0.5F, this.getHealth() / this.getMaxHealth()));
        if (this.hasCustomName()) {
            rat.setCustomName(this.getCustomName());
            rat.setCustomNameVisible(this.isCustomNameVisible());
        }
        if (this.isPersistenceRequired()) {
            rat.setPersistenceRequired();
        }
        rat.setTarget(this.getTarget());

        rat.markJustMutated();
        burstEffects(serverLevel);

        this.discard();
        serverLevel.addFreshEntity(rat);
        return rat;
    }

    /** The fish bursts open: gore explosion, expanding blood rings and a fountain of flesh. */
    private void burstEffects(ServerLevel level) {
        double x = this.getX();
        double y = this.getY() + 0.4D;
        double z = this.getZ();
        level.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 2, 0.2D, 0.1D, 0.2D, 0.0D);
        level.sendParticles(BLOOD_BIG, x, y, z, 70, 0.6D, 0.5D, 0.6D, 0.0D);
        level.sendParticles(BILE, x, y, z, 25, 0.5D, 0.4D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 14, 0.3D, 0.3D, 0.3D, 0.08D);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x, y + 0.3D, z, 10, 0.4D, 0.3D, 0.4D, 0.1D);
        // Fountain of flesh and bone chunks
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.ROTTEN_FLESH)),
                x, y + 0.2D, z, 50, 0.2D, 0.3D, 0.2D, 0.25D);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PORKCHOP)),
                x, y + 0.2D, z, 20, 0.2D, 0.3D, 0.2D, 0.2D);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE)),
                x, y + 0.2D, z, 12, 0.2D, 0.3D, 0.2D, 0.2D);
        // Expanding blood and bile rings along the ground (count 0 => dx/dz is the velocity)
        for (int ring = 0; ring < 2; ring++) {
            double speed = ring == 0 ? 0.35D : 0.2D;
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI * 2.0D / 32.0D;
                level.sendParticles(ring == 0 ? BLOOD_BIG : BILE, x, this.getY() + 0.15D, z, 0, Math.cos(a), 0.0D, Math.sin(a), speed * 4.0D);
                level.sendParticles(ParticleTypes.POOF, x + Math.cos(a) * 0.3D, this.getY() + 0.1D, z + Math.sin(a) * 0.3D,
                        0, Math.cos(a), 0.02D, Math.sin(a), speed);
            }
        }
        // Drips splattering on the floor around it
        level.sendParticles(ParticleTypes.DRIPPING_DRIPSTONE_LAVA, x, this.getY() + 0.05D, z, 12, 1.2D, 0.0D, 1.2D, 0.0D);

        level.playSound(null, x, y, z, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, this.getSoundSource(), 1.2F, 0.6F);
        level.playSound(null, x, y, z, SoundEvents.SLIME_SQUISH, this.getSoundSource(), 1.5F, 0.5F);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 0.6F, 1.6F);
        level.playSound(null, x, y, z, SoundEvents.RAVAGER_ROAR, this.getSoundSource(), 0.8F, 1.8F);
    }

    /** Splits off a newborn Flesh Fish next to this one, which keeps hunting the same target. */
    @Nullable
    public FleshFishEntity duplicate() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        int nearby = serverLevel.getEntitiesOfClass(FleshFishEntity.class, this.getBoundingBox().inflate(32.0D)).size();
        if (nearby >= MAX_NEARBY_FISH) {
            return null;
        }
        FleshFishEntity spawn = OtherSide.FLESH_FISH.get().create(serverLevel);
        if (spawn == null) {
            return null;
        }
        float yaw = this.random.nextFloat() * 360.0F;
        spawn.moveTo(this.getX(), this.getY(), this.getZ(), yaw, 0.0F);
        spawn.setDeltaMovement((this.random.nextDouble() - 0.5D) * 0.4D, 0.3D, (this.random.nextDouble() - 0.5D) * 0.4D);
        if (this.isPersistenceRequired()) {
            spawn.setPersistenceRequired();
        }
        spawn.setTarget(this.getTarget());
        serverLevel.addFreshEntity(spawn);

        this.playSound(SoundEvents.SLIME_SQUISH, 1.2F, 0.6F);
        this.playSound(SoundEvents.HONEY_BLOCK_BREAK, 1.0F, 0.5F);
        serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.ROTTEN_FLESH)),
                this.getX(), this.getY() + 0.4D, this.getZ(), 25, 0.3D, 0.3D, 0.3D, 0.12D);
        serverLevel.sendParticles(new DustParticleOptions(new Vector3f(0.6F, 0.05F, 0.08F), 1.5F),
                this.getX(), this.getY() + 0.3D, this.getZ(), 30, 0.4D, 0.3D, 0.4D, 0.0D);
        return spawn;
    }

    public void applyGrowthScale(int stage) {
        // Base scale: 1.15. Each stage adds +0.25 (up to stage 3 = 1.90)
        double newScale = 1.15D + (stage * 0.25D);
        var scaleAttr = this.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(newScale);
        }
        var maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr != null) {
            maxHealthAttr.setBaseValue(16.0D + (stage * 6.0D));
        }
        var damageAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(4.0D + (stage * 1.5D));
        }
    }

    @Override
    public void awardKillScore(Entity killed, int scoreValue, DamageSource damageSource) {
        super.awardKillScore(killed, scoreValue, damageSource);
        // growOnKill() is intentionally NOT called here.
        // Growth is handled centrally in OtherSide#onLivingDeath via LivingDeathEvent,
        // which correctly checks the damage source. Calling it here as well would cause
        // the fish to grow TWO stages per kill instead of one.
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GrowthStage", this.getGrowthStage());
        tag.putInt("Meals", this.meals);
        tag.putInt("MutationTicks", this.entityData.get(MUTATION_TICKS));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("GrowthStage")) {
            int stage = tag.getInt("GrowthStage");
            this.setGrowthStage(stage);
            this.applyGrowthScale(stage);
        }
        this.meals = tag.getInt("Meals");
        this.entityData.set(MUTATION_TICKS, tag.getInt("MutationTicks"));
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        // Drops meat and porkchop chunks
        this.spawnAtLocation(new ItemStack(Items.PORKCHOP, 1));
        if (this.random.nextBoolean()) {
            this.spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH, 1 + this.getGrowthStage()));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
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
        this.playSound(SoundEvents.SILVERFISH_STEP, 0.8F, 1.0F);
    }
}
