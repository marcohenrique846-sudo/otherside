package com.marco.otherside.entity;

import com.marco.otherside.world.MitQuest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Mit (1.68.0): a girl come from another world to help, standing by the great fountain on the Fountain Plaza. Talked to, she
 * hands over the Astral Key (which opens the Void Castle in the Star Atlas); once The Silhouette is beaten, the Celestial Key
 * (the Sky Sanctuary). What she says and gives is {@link MitQuest}'s.
 * <p>She stays where she stands (no walking, not pushed, never hurt, only /kill takes her away), turns her head to whoever is
 * near and waves while she talks.
 */
public class MitEntity extends PathfinderMob {

    /** Ticks left of her talking (she waves and faces the one she talks to). */
    private static final EntityDataAccessor<Integer> TALK = SynchedEntityData.defineId(MitEntity.class, EntityDataSerializers.INT);
    public static final int TALK_TICKS = 70;

    @Nullable
    private UUID listener;
    /** Where she belongs (she is put back if something moves her). */
    @Nullable
    private Vec3 home;

    public MitEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoGravity(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TALK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F, 1.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public int talkTicks() {
        return this.entityData.get(TALK);
    }

    /** She starts talking to {@code player} (waves, faces them). */
    public void startTalking(Player player) {
        this.entityData.set(TALK, TALK_TICKS);
        this.listener = player.getUUID();
    }

    public void setHome(Vec3 home) {
        this.home = home;
    }

    @Override
    public void tick() {
        super.tick();
        int t = this.entityData.get(TALK);
        if (this.level().isClientSide && this.random.nextInt(3) == 0) {
            // 1.71.0: cyan stars twinkle out of her, drifting away and up
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = 0.2D + this.random.nextDouble() * 0.3D;
            double s = 0.012D + this.random.nextDouble() * 0.02D;
            this.level().addParticle(com.marco.otherside.world.WaterParticles.MIT_STAR.get(),
                    this.getX() + Math.cos(a) * r, this.getY() + 0.5D + this.random.nextDouble() * 1.6D, this.getZ() + Math.sin(a) * r,
                    Math.cos(a) * s, 0.008D + this.random.nextDouble() * 0.015D, Math.sin(a) * s);
        }
        if (this.level().isClientSide && this.random.nextInt(9) == 0) {
            // she floats: now and then a mote of light drifts down from under her feet
            this.level().addParticle(net.minecraft.core.particles.ParticleTypes.GLOW,
                    this.getX() + (this.random.nextDouble() - 0.5D) * 0.4D, this.getY() + 0.15D, this.getZ() + (this.random.nextDouble() - 0.5D) * 0.4D,
                    0.0D, -0.01D, 0.0D);
        }
        if (!this.level().isClientSide) {
            if (t > 0) {
                this.entityData.set(TALK, t - 1);
                Player p = this.listener == null ? null : this.level().getPlayerByUUID(this.listener);
                if (p != null) {
                    this.getLookControl().setLookAt(p, 30.0F, 30.0F);
                    double dx = p.getX() - this.getX();
                    double dz = p.getZ() - this.getZ();
                    float yaw = (float) (Math.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
                    this.setYBodyRot(net.minecraft.util.Mth.approachDegrees(this.yBodyRot, yaw, 12.0F));
                    this.setYRot(this.yBodyRot);
                }
            }
            if (this.home != null && this.position().distanceToSqr(this.home) > 0.25D) {
                this.teleportTo(this.home.x, this.home.y, this.home.z);
                this.setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer sp) {
            MitQuest.talk(sp, this);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // nobody can hurt them, not even in creative (1.69.0); only /kill takes them away
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.home != null) {
            tag.putDouble("HomeX", this.home.x);
            tag.putDouble("HomeY", this.home.y);
            tag.putDouble("HomeZ", this.home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HomeX")) {
            this.home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        }
    }
}
