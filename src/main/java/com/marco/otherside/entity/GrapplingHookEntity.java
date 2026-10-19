package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The Grappling Hook's hook: thrown by a player, it flies (with a little drop) up to {@link #RANGE} blocks; caught on a
 * block it holds there and pulls its owner toward it, faster from farther, until they reach it, sneak, let go of the
 * hook item, use it again or {@link #MAX_PULL} ticks pass. The pull is done by the owner's own client (players move
 * themselves), the server only keeps them from taking fall damage while they hang on. Its rope is drawn by its renderer.
 */
public class GrapplingHookEntity extends Projectile {

    private static final EntityDataAccessor<Boolean> CAUGHT = SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far it flies, how long it may pull, how fast at most (blocks a tick), and how close counts as there. */
    public static final double RANGE = 32.0D;
    public static final int MAX_PULL = 80;
    public static final double MAX_SPEED = 1.1D;
    private static final double ARRIVED = 1.6D;
    /** Speed it is thrown at (blocks a tick). */
    public static final float SPEED = 2.4F;

    private int pulling;
    /** Caught, as this side saw it (the client may see it before the server says so). */
    private boolean stuck;

    public GrapplingHookEntity(EntityType<? extends GrapplingHookEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public GrapplingHookEntity(Level level, Player owner) {
        this(OtherSide.GRAPPLING_HOOK_ENTITY.get(), level);
        this.setOwner(owner);
        this.moveTo(owner.getX(), owner.getEyeY() - 0.1D, owner.getZ(), owner.getYRot(), owner.getXRot());
        this.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0.0F, SPEED, 0.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CAUGHT, false);
    }

    /** Whether it has caught on a block (and is pulling). */
    public boolean isCaught() {
        return this.entityData.get(CAUGHT);
    }

    @Nullable
    public Player playerOwner() {
        return this.getOwner() instanceof Player player ? player : null;
    }

    @Override
    public void tick() {
        super.tick();
        Player owner = this.playerOwner();
        if (!this.level().isClientSide && (owner == null || !owner.isAlive() || owner.level() != this.level() || !holding(owner)
                || owner.distanceToSqr(this) > (RANGE + 8.0D) * (RANGE + 8.0D))) {
            this.discard();
            return;
        }
        if (this.isCaught() || this.stuck) {
            this.setDeltaMovement(Vec3.ZERO);
            this.hold(owner);
            return;
        }
        // flying: a little drop, stopped by the first block (creatures are flown through)
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, entity -> false);
        Vec3 motion = this.getDeltaMovement();
        if (hit.getType() == HitResult.Type.BLOCK) {
            this.catchOn((BlockHitResult) hit);
            return;
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        this.setDeltaMovement(motion.scale(0.99D).add(0.0D, -0.03D, 0.0D));
        this.updateRotation();
        if (!this.level().isClientSide && owner != null && owner.distanceToSqr(this) > RANGE * RANGE) {
            // the rope ran out
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_FALL, SoundSource.PLAYERS, 0.6F, 1.4F);
            this.discard();
        }
    }

    /** The hook bites into the block it hit. */
    private void catchOn(BlockHitResult hit) {
        Vec3 at = hit.getLocation();
        this.setPos(at.x, at.y, at.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.stuck = true;
        if (!this.level().isClientSide) {
            this.entityData.set(CAUGHT, true);
            BlockPos pos = hit.getBlockPos();
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
            this.level().playSound(null, at.x, at.y, at.z, this.level().getBlockState(pos).getSoundType().getHitSound(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    /** Caught: pulls the owner toward it (on their own client), and lets go once they are there or give up. */
    private void hold(@Nullable Player owner) {
        if (owner == null) {
            return;
        }
        Vec3 to = this.position().subtract(owner.position().add(0.0D, owner.getBbHeight() * 0.5D, 0.0D));
        double distance = to.length();
        boolean done = distance < ARRIVED || owner.isShiftKeyDown() || ++this.pulling > MAX_PULL;
        if (this.level().isClientSide) {
            if (!done && owner.isLocalPlayer()) {
                owner.setDeltaMovement(pull(owner.getDeltaMovement(), to));
                owner.resetFallDistance();
            }
            return;
        }
        owner.resetFallDistance();
        if (done) {
            this.discard();
        }
    }

    /** The owner's motion a tick into the pull: turned toward the hook and sped up, faster from farther. */
    public static Vec3 pull(Vec3 motion, Vec3 toHook) {
        double distance = toHook.length();
        if (distance < 1.0E-4D) {
            return motion;
        }
        double speed = Math.min(MAX_SPEED, 0.35D + distance * 0.06D);
        Vec3 wanted = toHook.scale(speed / distance);
        return motion.lerp(wanted, 0.35D);
    }

    /** Whether {@code player} still holds a Grappling Hook (in either hand). */
    public static boolean holding(Player player) {
        return player.getMainHandItem().is(OtherSide.GRAPPLING_HOOK.get()) || player.getOffhandItem().is(OtherSide.GRAPPLING_HOOK.get());
    }

    @Override
    public boolean shouldBeSaved() {
        return false; // it only lives while thrown
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0D * 96.0D;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }
}
