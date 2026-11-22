package com.marco.otherside.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * One of the two mechanical arms of Saf's core, hanging from the arena's ceiling by its cables. It belongs to a core
 * (which spawns it, steers it and keeps it, see {@link SafCoreEntity}); it is not saved, the core makes it again.
 * Its position is its fist (the bottom of it); its rotation is the way the arm points, from its shoulder (where the
 * cables come in) to its fist.
 * <p>
 * The core gives it a goal; it gets there on a damped spring, so it eases in and out and swings a little past the
 * goal before it settles (follow-through), or it "dives" at it, speeding up all the way to the impact with no easing
 * at the end (a punch, a clap, a lunge).
 */
public class SafArmEntity extends Entity {

    /** The poses of its hand, for the client (fingers) and the core's rules. */
    public static final int POSE_IDLE = 0;
    public static final int POSE_FIST = 1;
    public static final int POSE_OPEN = 2;
    public static final int POSE_GRIP = 3;
    /** Its fist stuck in the floor after a smash: open to blows. */
    public static final int POSE_STUCK = 4;
    public static final int POSE_LIMP = 5;
    /** How far its shoulder is behind its fist (blocks, as drawn). */
    public static final double LENGTH = 4.7D;
    /** How deep a fist stuck after a smash sits in the floor (just its knuckles). */
    private static final double STUCK_SINK = 0.3D;
    /** Sent to the clients when it hits (a smash, a clap, a grab): their screens shake. */
    public static final byte EVENT_IMPACT = 60;
    /** Set by the client: what an impact does there. */
    public static java.util.function.Consumer<SafArmEntity> onImpact = arm -> {
    };

    private static final EntityDataAccessor<Integer> CORE = SynchedEntityData.defineId(SafArmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(SafArmEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(SafArmEntity.class, EntityDataSerializers.BYTE);

    private Vec3 goal = Vec3.ZERO;
    private float goalYaw;
    private float goalPitch;
    private double stiffness = 0.1D;
    private double damping = 0.75D;
    /** Diving: speeding up toward the goal by this much a tick (0: on the spring). */
    private double dive;
    private Vec3 velocity = Vec3.ZERO;
    private float yawSpeed;
    private float pitchSpeed;
    private boolean arrived;
    private boolean diving;
    private int orphanTicks;

    /** Client: the fingers' curl (0 open, 1 a fist), trailing the pose; and the cables' sway, trailing the arm. */
    public float curl;
    public float curlO;
    public Vec3 drag = Vec3.ZERO;
    public Vec3 dragO = Vec3.ZERO;
    @Nullable
    public Vec3 anchor;
    @Nullable
    public Vec3 anchorO;

    public SafArmEntity(EntityType<? extends SafArmEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CORE, -1);
        builder.define(SIDE, (byte) 1);
        builder.define(POSE, (byte) POSE_IDLE);
    }

    /** Places a new arm for {@code core} on {@code side} (1 her right, -1 her left). */
    public void attach(SafCoreEntity core, int side) {
        this.entityData.set(CORE, core.getId());
        this.entityData.set(SIDE, (byte) side);
        this.goal = this.position();
        this.goalYaw = this.getYRot();
        this.goalPitch = this.getXRot();
    }

    /** 1: her right arm, -1: her left one (drawn mirrored). */
    public int side() {
        return this.entityData.get(SIDE);
    }

    public int pose() {
        return this.entityData.get(POSE);
    }

    public void setArmPose(int pose) {
        if (this.pose() != pose) {
            this.entityData.set(POSE, (byte) pose);
        }
    }

    @Nullable
    public SafCoreEntity core() {
        return this.level().getEntity(this.entityData.get(CORE)) instanceof SafCoreEntity core && !core.isRemoved() ? core : null;
    }

    /** The way it points (shoulder to fist). */
    public Vec3 direction() {
        return Vec3.directionFromRotation(this.getXRot(), this.getYRot());
    }

    /** Its fist's middle. */
    public Vec3 fist() {
        return this.position().add(0.0D, this.getBbHeight() / 2.0D, 0.0D);
    }

    /** Its shoulder, where the cables come in. */
    public Vec3 shoulder() {
        return this.fist().subtract(this.direction().scale(LENGTH));
    }

    // ---------------------------------------------------------------------
    // Steering (the core calls these each tick)
    // ---------------------------------------------------------------------

    /** Heads for {@code at} on a spring: {@code stiffness} pulls, {@code damping} keeps what is left of its speed each tick. */
    public void steer(Vec3 at, float yaw, float pitch, double stiffness, double damping) {
        this.goal = at;
        this.goalYaw = yaw;
        this.goalPitch = pitch;
        this.stiffness = stiffness;
        this.damping = damping;
        this.dive = 0.0D;
        this.diving = false;
        this.arrived = false;
    }

    /** Dives at {@code at}: faster every tick, no slowing down, until it gets there ({@link #arrived}). */
    public void dive(Vec3 at, float yaw, float pitch, double acceleration) {
        if (!this.diving) {
            this.diving = true;
            this.arrived = false;
        }
        if (this.arrived) {
            return; // it got there: it stays until it is told something else
        }
        this.goalYaw = yaw;
        this.goalPitch = pitch;
        // it dives to the floor, not through it
        this.goal = new Vec3(at.x, Math.max(at.y, this.lowest(pitch)), at.z);
        this.dive = acceleration;
    }

    /**
     * How far the drawn arm reaches below its position when it points {@code pitch} degrees down: its hand and
     * fingers hang under the fist's middle more the steeper it points (measured on the model, 1.5 times its size).
     */
    public static double reachBelow(float pitch) {
        float p = Mth.clamp(pitch, 0.0F, 62.0F);
        return 0.04D + 1.28D * Mth.sin(p / 62.0F * Mth.HALF_PI);
    }

    /** The lowest its position may go pointing {@code pitch} down: the arena's floor under its hand. */
    private double lowest(float pitch) {
        SafCoreEntity core = this.core();
        if (core == null) {
            return -Double.MAX_VALUE;
        }
        return core.floorY() + reachBelow(pitch) - (this.pose() == POSE_STUCK ? STUCK_SINK : 0.0D);
    }

    /** Whether its dive got there (it stopped dead on the goal). */
    public boolean arrived() {
        return this.arrived;
    }

    /** Stops dead (an impact), with a little kick back from it. */
    public void impact(Vec3 recoil) {
        this.dive = 0.0D;
        this.diving = false;
        this.velocity = recoil;
        this.goal = this.position();
    }

    /** Puts it right there, still. */
    public void snap(Vec3 at, float yaw, float pitch) {
        this.setPos(at);
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.yRotO = yaw;
        this.xRotO = pitch;
        this.velocity = Vec3.ZERO;
        this.goal = at;
        this.goalYaw = yaw;
        this.goalPitch = pitch;
    }

    public Vec3 velocity() {
        return this.velocity;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.clientTick();
            return;
        }
        if (this.core() == null) {
            if (++this.orphanTicks > 40) {
                this.discard();
            }
            return;
        }
        this.orphanTicks = 0;
        this.move();
    }

    private void move() {
        Vec3 to = this.goal.subtract(this.position());
        if (this.diving && this.arrived) {
            return;
        }
        if (this.diving) {
            // straight in, faster and faster: the impact does the stopping
            double distance = to.length();
            double speed = this.velocity.length() + this.dive;
            if (distance <= speed) {
                this.velocity = to.normalize().scale(speed);
                this.setPos(this.goal);
                this.dive = 0.0D;
                this.arrived = true;
            } else {
                this.velocity = to.scale(speed / distance);
                this.setPos(this.position().add(this.velocity));
            }
            // it turns faster than it moves
            this.setYRot(Mth.approachDegrees(this.getYRot(), this.goalYaw, 25.0F));
            this.setXRot(Mth.approach(this.getXRot(), this.goalPitch, 25.0F));
            return;
        }
        this.velocity = this.velocity.scale(this.damping).add(to.scale(this.stiffness));
        this.setPos(this.position().add(this.velocity));
        // the arm's angle trails its fist a little (overlap): a softer spring
        this.yawSpeed = (float) (this.yawSpeed * this.damping + Mth.wrapDegrees(this.goalYaw - this.getYRot()) * this.stiffness * 0.8D);
        this.pitchSpeed = (float) (this.pitchSpeed * this.damping + (this.goalPitch - this.getXRot()) * this.stiffness * 0.8D);
        this.setYRot(Mth.wrapDegrees(this.getYRot() + this.yawSpeed));
        this.setXRot(Mth.clamp(this.getXRot() + this.pitchSpeed, -89.0F, 89.0F));
        this.keepAboveFloor();
    }

    /** Its hand never sinks into the floor: dropped on it, it lands with a little bounce and settles. */
    private void keepAboveFloor() {
        double lowest = this.lowest(this.getXRot());
        if (this.getY() < lowest) {
            this.setPos(this.getX(), lowest, this.getZ());
            if (this.velocity.y < 0.0D) {
                // metal: a small bounce (follow-through), then the spring settles it
                this.velocity = new Vec3(this.velocity.x * 0.6D, -this.velocity.y * 0.2D, this.velocity.z * 0.6D);
            }
        }
    }

    private void clientTick() {
        this.curlO = this.curl;
        float target = switch (this.pose()) {
            case POSE_FIST, POSE_STUCK -> 1.0F;
            case POSE_OPEN -> 0.0F;
            case POSE_GRIP -> 0.85F;
            case POSE_LIMP -> 0.15F;
            default -> 0.35F;
        };
        // the fingers close (or open) after the arm has moved: they trail it
        this.curl += (target - this.curl) * 0.22F;
        this.dragO = this.drag;
        Vec3 moved = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
        // the cables lag behind the arm, then swing back past their rest (drag and follow-through)
        this.drag = this.drag.scale(0.86D).subtract(moved.scale(0.35D));
        Vec3 shoulder = this.shoulder();
        Vec3 over = new Vec3(shoulder.x, 0.0D, shoulder.z);
        this.anchorO = this.anchor;
        this.anchor = this.anchor == null ? over : this.anchor.lerp(over, 0.06D);
        if (this.anchorO == null) {
            this.anchorO = this.anchor;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_IMPACT) {
            onImpact.accept(this);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---------------------------------------------------------------------
    // Getting hit
    // ---------------------------------------------------------------------

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) {
            return false;
        }
        SafCoreEntity core = this.core();
        return core != null && core.armHit((ServerLevel) this.level(), this, source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // its shoulder and its cables up to the ceiling
        return this.getBoundingBox().inflate(LENGTH + 1.0D, SafCoreEntity.ROOF + LENGTH, LENGTH + 1.0D);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
