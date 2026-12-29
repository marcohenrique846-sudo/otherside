package com.marco.otherside.beast;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 1.101.0: the deer of the Spirit Dimension's night (blockbench/hollow_deer.bbmodel): it gores, stamps, and charges from afar in a straight line. */
public class HollowDeerEntity extends HollowEntity {

    public static final Move GORE = new Move(0, 18, 7);
    public static final Move STAMP = new Move(1, 26, 14);
    /** It scrapes the ground for {@link #SCRAPE} ticks, then runs. */
    public static final Move CHARGE = new Move(2, 48);
    public static final int SCRAPE = 18;

    private static final EntityDataAccessor<Boolean> GALLOPING = SynchedEntityData.defineId(HollowDeerEntity.class, EntityDataSerializers.BOOLEAN);

    private Vec3 way = Vec3.ZERO;
    private int nextCharge = 30;
    /** How far it is into its gallop, for the client: 0 walking, 1 galloping. */
    private float gallop;
    private float gallopBefore;

    public HollowDeerEntity(EntityType<? extends HollowDeerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 55.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.STEP_HEIGHT, 1.1D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GALLOPING, false);
    }

    public boolean galloping() {
        return this.entityData.get(GALLOPING);
    }

    public float gallop(float partial) {
        return Mth.lerp(partial, this.gallopBefore, this.gallop);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.gallopBefore = this.gallop;
            this.gallop = Mth.approach(this.gallop, this.galloping() ? 1.0F : 0.0F, 0.2F);
        }
    }

    @Override
    protected Move choose(LivingEntity target, double far, boolean seen) {
        if (!seen) {
            return null;
        }
        if (this.isWithinMeleeAttackRange(target)) {
            return this.random.nextInt(3) == 0 ? STAMP : GORE;
        }
        return far > 5.0D && far < 16.0D && this.onGround() && this.tickCount >= this.nextCharge && Math.abs(target.getY() - this.getY()) < 2.5D ? CHARGE : null;
    }

    @Override
    protected int restAfter(Move move) {
        return move == CHARGE ? 20 : 12 + this.random.nextInt(10);
    }

    @Override
    protected void ended(Move move) {
        if (move == CHARGE) {
            this.entityData.set(GALLOPING, false);
            this.nextCharge = this.tickCount + 120 + this.random.nextInt(80);
        }
    }

    @Override
    protected boolean during(Move move, int time, LivingEntity target) {
        if (move != CHARGE) {
            this.face(target, 14.0F);
            return true;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (time < SCRAPE) {
            this.face(target, 20.0F);
            if (time % 6 == 1) {
                BlockState ground = level.getBlockState(this.getOnPos());
                Vec3 on = Vec3.directionFromRotation(0.0F, this.getYRot());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX() + on.x, this.getY() + 0.1D, this.getZ() + on.z, 10, 0.2D, 0.05D, 0.2D, 0.1D);
                this.playSound(SoundEvents.HORSE_STEP, 1.0F, 0.6F);
            }
            return true;
        }
        if (time == SCRAPE) {
            this.voice(OtherSide.HOLLOW_DEER_BELLOW.get(), 1.6F, 1.0F);
            Vec3 to = target.position().add(target.getDeltaMovement().multiply(4.0D, 0.0D, 4.0D)).subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            this.way = to.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, this.getYRot()) : to.normalize();
            this.entityData.set(GALLOPING, true);
        }
        // it does not turn any more: one who steps aside is passed
        this.setYRot((float) (Mth.atan2(this.way.z, this.way.x) * Mth.RAD_TO_DEG) - 90.0F);
        this.yBodyRot = this.getYRot();
        this.setDeltaMovement(this.way.x * 0.62D, this.getDeltaMovement().y, this.way.z * 0.62D);
        if (time % 4 == 0) {
            this.playSound(SoundEvents.HORSE_GALLOP, 0.8F, 0.6F);
            level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.1D, this.getZ(), 3, 0.3D, 0.05D, 0.3D, 0.02D);
        }
        if (this.sweep(0.6D, 1.3F, 1.5D, 0.4D, false, target) > 0) {
            this.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.2F, 0.6F);
            this.level().broadcastEntityEvent(this, (byte) 70);
            return false;
        }
        return time < SCRAPE + 4 || !this.horizontalCollision;
    }

    @Override
    protected void strike(Move move, int n, LivingEntity target) {
        if (move == GORE) {
            this.sweep(1.2D, 1.0F, 0.8D, 0.2D, false, target);
            this.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
        } else if (move == STAMP) {
            ServerLevel level = (ServerLevel) this.level();
            Vec3 on = Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(1.0D);
            BlockState ground = level.getBlockState(this.getOnPos());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX() + on.x, this.getY() + 0.1D, this.getZ() + on.z, 40, 0.8D, 0.1D, 0.8D, 0.15D);
            this.playSound(SoundEvents.RAVAGER_STEP, 1.6F, 0.7F);
            this.sweep(1.8D, 0.9F, 0.4D, 0.3D, false, target);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OtherSide.HOLLOW_DEER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.HOLLOW_DEER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.HOLLOW_DEER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.HORSE_STEP, 0.3F, 0.7F);
    }
}
