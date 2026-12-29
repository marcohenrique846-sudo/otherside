package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent B-75: futuristic desert boss. Kneels powered-down in the hangar of its base until a player comes close,
 * then stands up and fights with a pair of punches, lasers, drones, a jet leap, an EMP pulse, both fists brought down so that
 * the ground runs before it (1.100.0: one jumps it), a sheet of light its eyes draw across the field (1.100.0: one hides from
 * it, or stands behind it), back tentacles that drag a far-off (or out-of-reach) target in for a punch, and (phase 2) orbital
 * strikes. Drops its Tentacle Pack on death. What its blows look like is drawn by {@code AgentLights}, from what is synced here.
 * Every attack from an entity has a 20% chance of being absorbed by its energy shield.
 */
public class AgentB75Entity extends Monster {

    public static final int STATE_DORMANT = 0;
    public static final int STATE_WAKING = 1;
    public static final int STATE_IDLE = 2;
    public static final int STATE_PUNCH = 3;
    public static final int STATE_LASER = 4;
    public static final int STATE_DRONES = 5;
    public static final int STATE_LEAP = 6;
    public static final int STATE_LAND = 7;
    public static final int STATE_EMP = 8;
    public static final int STATE_ORBITAL = 9;
    public static final int STATE_OVERDRIVE = 10;
    public static final int STATE_DYING = 11;
    public static final int STATE_TENTACLES = 12;
    /** Worn out after a heavy blow: catches its breath, smoking, its shield down. */
    public static final int STATE_TIRED = 13;
    /** Nobody left to fight: sits back down at its camp before powering down. */
    public static final int STATE_SITTING_DOWN = 14;

    /** Both fists on the ground: a wave runs along it, ahead and to either side. */
    public static final int STATE_SLAM = 15;
    /** A sheet of light from its eyes, from one side to the other. */
    public static final int STATE_SWEEP = 16;
    /** The other fist, right after the first. */
    public static final int STATE_PUNCH_2 = 17;
    public static final int PUNCH_2_HIT_TICK = 10;

    public static final int SLAM_HIT_TICK = 18;
    public static final int SLAM_DURATION = 44;
    /** How far the waves run, how fast (blocks a tick), and the way each goes, off its own (degrees). */
    public static final float SLAM_REACH = 18.0F;
    public static final float SLAM_SPEED = 0.8F;
    public static final float[] SLAM_WAYS = {-28.0F, 0.0F, 28.0F};
    /** Half as wide as a wave is: at its start, and more for each block it has run. */
    public static final float SLAM_HALF = 1.0F;
    public static final float SLAM_SPREAD = 0.05F;

    public static final int SWEEP_FROM = 16;
    public static final int SWEEP_TO = 46;
    public static final int SWEEP_DURATION = 56;
    public static final float SWEEP_ANGLE = 62.0F;
    public static final float SWEEP_REACH = 18.0F;
    /** How high its eyes are, bent forward. */
    public static final float SWEEP_EYES = 3.0F;

    public static final int LASER_FROM = 12;
    public static final int LASER_TO = 52;
    public static final int ORBITAL_MARK_TICK = 8;
    public static final int ORBITAL_HIT_TICK = 36;
    public static final int ORBITAL_DURATION = 48;
    public static final int EMP_HIT_TICK = 15;
    public static final double EMP_RADIUS = 8.0D;
    public static final double OVERDRIVE_RADIUS = 11.0D;

    /** Ticks it stays tired (the "cansado" animation). */
    public static final int TIRED_TICKS = 100;
    /** Blows land this much harder while it is tired. */
    public static final float TIRED_DAMAGE = 1.3F;
    public static final int SIT_DOWN_DURATION = 40;
    /** Ticks between its special attacks (the second while enraged), and between punches. */
    public static final int ATTACK_COOLDOWN = 100;
    public static final int ATTACK_COOLDOWN_ENRAGED = 70;
    public static final int MELEE_COOLDOWN = 40;
    public static final int MELEE_COOLDOWN_ENRAGED = 30;
    /** Tick of the punch when the fist lands (after a longer wind-up). */
    public static final int PUNCH_HIT_TICK = 12;

    /** Tentacle grab: they unfold from the back, lash out, then drag the victim in front of the agent. */
    public static final int TENTACLE_UNFOLD = 12;
    public static final int TENTACLE_REACH = 8;
    public static final int TENTACLE_PULL_MAX = 25;
    public static final double TENTACLE_RANGE = 16.0D;

    public static final float SHIELD_CHANCE = 0.2F;
    public static final byte EVENT_SHIELD = 67;
    public static final int SHIELD_FLASH_TICKS = 12;
    public static final int WAKE_DURATION = 40;
    public static final int DEATH_DURATION = 70;
    private static final DustParticleOptions DEATH_EMBER = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.1F), 1.2F);
    /** Tick of the "morte" animation where the knees hit the ground. */
    public static final int DEATH_KNEEL_TICK = 20;
    /** From this tick on the core overloads before the final explosion. */
    public static final int DEATH_OVERLOAD_TICK = 42;
    private static final double WAKE_RANGE = 12.0D;
    private static final double LEASH_RADIUS = 32.0D;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(AgentB75Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(AgentB75Entity.class, EntityDataSerializers.BOOLEAN);
    /** Entity id the tentacles reach for / hold (-1: none). */
    private static final EntityDataAccessor<Integer> TENTACLE_TARGET = SynchedEntityData.defineId(AgentB75Entity.class, EntityDataSerializers.INT);

    /** Where the laser is held (in the world); while it strikes the ground or sweeps, the way it faces. */
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(AgentB75Entity.class, EntityDataSerializers.VECTOR3);
    /** The marks of the orbital strike. */
    private static final EntityDataAccessor<CompoundTag> MARKS = SynchedEntityData.defineId(AgentB75Entity.class, EntityDataSerializers.COMPOUND_TAG);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_12
    ).setDarkenScreen(true);

    // Client animation states
    public final AnimationState sitState = new AnimationState();
    public final AnimationState wakeState = new AnimationState();
    public final AnimationState idleState = new AnimationState();
    public final AnimationState punchState = new AnimationState();
    public final AnimationState laserState = new AnimationState();
    public final AnimationState dronesState = new AnimationState();
    public final AnimationState leapState = new AnimationState();
    public final AnimationState landState = new AnimationState();
    public final AnimationState empState = new AnimationState();
    public final AnimationState orbitalState = new AnimationState();
    public final AnimationState deathState = new AnimationState();
    public final AnimationState tiredState = new AnimationState();
    public final AnimationState sitDownState = new AnimationState();
    public final AnimationState punch2State = new AnimationState();
    public final AnimationState slamState = new AnimationState();
    public final AnimationState sweepState = new AnimationState();
    public final AnimationState tentacleState = new AnimationState();
    public final AnimationState overdriveState = new AnimationState();
    /** Client: when the state it is in began, and its aim, smoothed. */
    private int stateStart;
    private Vec3 aimBefore = Vec3.ZERO;
    private Vec3 aimNow = Vec3.ZERO;
    private int shieldFlash;

    @Nullable
    private BlockPos homePos;
    private int stateTicks;
    private int attackCooldown = 40;
    /** Ticks left of the intro cutscene: the agent stands its ground and does not attack yet. */
    private int introHold;
    private int meleeCooldown;
    private int droneCooldown;
    private int tentacleCooldown = 100;
    // Client: tick the tentacles started unfolding
    private int tentacleStart;
    private int noTargetTicks;
    private Vec3 laserAim = Vec3.ZERO;
    private final List<Vec3> orbitalMarks = new ArrayList<>();
    private final Map<Integer, Integer> laserHitTimes = new HashMap<>();
    /** Its yaw while it strikes the ground or sweeps, and whom that has struck already. */
    private float heldYaw;
    private final java.util.Set<Integer> struck = new java.util.HashSet<>();

    public AgentB75Entity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 450;
        this.setPersistenceRequired();
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 380.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 13.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.STEP_HEIGHT, 1.5D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_DORMANT);
        builder.define(ENRAGED, false);
        builder.define(TENTACLE_TARGET, -1);
        builder.define(AIM, new Vector3f());
        builder.define(MARKS, new CompoundTag());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ChaseGoal(this));
        this.goalSelector.addGoal(6, new AwakeGoal(this, new LookAtPlayerGoal(this, Player.class, 16.0F)));
        this.goalSelector.addGoal(7, new AwakeGoal(this, new RandomLookAroundGoal(this)));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AgentDroneEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, p -> !this.isDormant()));
    }

    // ---------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------

    public int getAttackState() {
        return this.entityData.get(STATE);
    }

    public boolean isDormant() {
        return this.getAttackState() == STATE_DORMANT;
    }

    public boolean isEnraged() {
        return this.entityData.get(ENRAGED);
    }

    private boolean isBusy() {
        int s = this.getAttackState();
        return s != STATE_IDLE;
    }

    public void setHomePos(BlockPos pos) {
        this.homePos = pos.immutable();
    }

    private void setState(int state) {
        if (state != STATE_TENTACLES) {
            this.entityData.set(TENTACLE_TARGET, -1);
        }
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
    }

    /** Ticks since the state it is in began (client). */
    public float getStateAge(float partialTick) {
        return this.tickCount - this.stateStart + partialTick;
    }

    private void setAim(Vec3 aim) {
        this.entityData.set(AIM, aim.toVector3f());
    }

    /** Where the laser is held, smoothly (client). */
    public Vec3 shownAim(float partialTick) {
        return this.aimBefore.lerp(this.aimNow, partialTick);
    }

    /** The way it faces while it strikes the ground or sweeps, in degrees (synced). */
    public float getHeldYaw() {
        return this.entityData.get(AIM).x;
    }

    /** Where the orbital strike will fall (synced). */
    public List<Vec3> getOrbitalMarks() {
        List<Vec3> marks = new ArrayList<>();
        for (net.minecraft.nbt.Tag tag : this.entityData.get(MARKS).getList("At", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag at = (CompoundTag) tag;
            marks.add(new Vec3(at.getDouble("X"), at.getDouble("Y"), at.getDouble("Z")));
        }
        return marks;
    }

    private void showMarks() {
        CompoundTag tag = new CompoundTag();
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (Vec3 mark : this.orbitalMarks) {
            CompoundTag at = new CompoundTag();
            at.putDouble("X", mark.x);
            at.putDouble("Y", mark.y);
            at.putDouble("Z", mark.z);
            list.add(at);
        }
        tag.put("At", list);
        this.entityData.set(MARKS, tag);
    }

    /** How far to the side its eyes look, that long into the sweep (degrees; to its right is more). */
    public static float sweepAngle(float t) {
        float k = Mth.clamp((t - SWEEP_FROM) / (SWEEP_TO - SWEEP_FROM), 0.0F, 1.0F);
        k = Mth.lerp(0.35F, k, k * k * (3.0F - 2.0F * k));
        return Mth.lerp(k, -SWEEP_ANGLE, SWEEP_ANGLE);
    }

    /** Test and demo hook: that move, now, at {@code target}. */
    public void forceState(int state, @Nullable LivingEntity target) {
        this.introHold = 0;
        this.attackCooldown = 1000;
        if (target != null) {
            this.setTarget(target);
        }
        this.setState(state);
    }

    /** True while the intro cutscene holds the agent's attacks. */
    public boolean isInIntro() {
        return this.introHold > 0 || this.getAttackState() == STATE_WAKING;
    }

    /** Stands up and starts fighting. */
    public void wakeUp(@Nullable LivingEntity cause) {
        if (!this.isDormant() || this.level().isClientSide) {
            return;
        }
        this.setState(STATE_WAKING);
        this.noTargetTicks = 0;
        this.bossEvent.setVisible(true);
        this.playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 0.6F);
        this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.5F, 0.5F);
        if (cause != null) {
            this.setTarget(cause);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.refreshDimensions();
            this.stateStart = this.tickCount;
            if (this.getAttackState() == STATE_TENTACLES) {
                this.tentacleStart = this.tickCount;
            }
            if (this.level().isClientSide) {
                this.updateAnimationStates();
            }
        }
    }

    private void updateAnimationStates() {
        int s = this.getAttackState();
        AnimationState[] all = {sitState, wakeState, punchState, laserState, dronesState, leapState, landState, empState, orbitalState, deathState,
                tiredState, sitDownState, punch2State, slamState, sweepState, tentacleState, overdriveState};
        for (AnimationState a : all) {
            a.stop();
        }
        AnimationState next = switch (s) {
            case STATE_DORMANT -> sitState;
            case STATE_WAKING -> wakeState;
            case STATE_PUNCH -> punchState;
            case STATE_LASER -> laserState;
            case STATE_DRONES -> dronesState;
            case STATE_LEAP -> leapState;
            case STATE_LAND -> landState;
            case STATE_EMP -> empState;
            case STATE_OVERDRIVE -> overdriveState;
            case STATE_PUNCH_2 -> punch2State;
            case STATE_SLAM -> slamState;
            case STATE_SWEEP -> sweepState;
            case STATE_TENTACLES -> tentacleState;
            case STATE_ORBITAL -> orbitalState;
            case STATE_DYING -> deathState;
            case STATE_TIRED -> tiredState;
            case STATE_SITTING_DOWN -> sitDownState;
            default -> null;
        };
        if (next != null) {
            next.start(this.tickCount);
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions dims = super.getDefaultDimensions(pose);
        return this.isDormant() ? dims.scale(1.0F, 0.6F) : dims;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.isDormant()) {
                this.sitState.startIfStopped(this.tickCount);
            } else {
                this.idleState.startIfStopped(this.tickCount);
            }
            if (this.shieldFlash > 0) {
                this.shieldFlash--;
            }
            Vec3 aim = new Vec3(this.entityData.get(AIM));
            this.aimBefore = this.aimNow;
            this.aimNow = this.getStateAge(0.0F) < 2.0F || this.aimNow.distanceToSqr(aim) > 400.0D ? aim : this.aimNow.lerp(aim, 0.6D);
        }
    }

    /** 1 right after a shield block, fading to 0. */
    public float getShieldAlpha(float partialTick) {
        return Math.max(0.0F, (this.shieldFlash - partialTick) / SHIELD_FLASH_TICKS);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SHIELD) {
            this.shieldFlash = SHIELD_FLASH_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---------------------------------------------------------------------
    // Server AI
    // ---------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        if (this.homePos == null) {
            this.homePos = this.blockPosition();
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.meleeCooldown > 0) this.meleeCooldown--;
        if (this.introHold > 0) this.introHold--;
        if (this.droneCooldown > 0) this.droneCooldown--;
        if (this.tentacleCooldown > 0) this.tentacleCooldown--;

        int state = this.getAttackState();
        if (state == STATE_DORMANT) {
            tickDormant(level);
            return;
        }
        if (state == STATE_DYING) {
            return;
        }

        if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && state == STATE_IDLE) {
            this.setState(STATE_OVERDRIVE);
            state = STATE_OVERDRIVE;
        }

        handleLeash(level);

        LivingEntity target = this.getTarget();
        boolean hasTarget = target != null && target.isAlive() && !(target instanceof Player p && (p.isCreative() || p.isSpectator()));
        if (!hasTarget) {
            target = null;
            this.noTargetTicks++;
        } else {
            this.noTargetTicks = 0;
        }

        if (state != STATE_IDLE) {
            this.stateTicks++;
            if (state != STATE_LEAP) {
                this.getNavigation().stop();
            }
            if (target != null && state != STATE_LASER && state != STATE_LEAP && state != STATE_SLAM && state != STATE_SWEEP) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            tickState(level, state, target);
            return;
        }

        if (target == null) {
            tickReturnHome();
            return;
        }

        if (this.introHold > 0) {
            // Intro cutscene still running: hold position and stare the challenger down
            this.getNavigation().stop();
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return;
        }

        // Melee punch
        double reach = this.getBbWidth() * 0.5D + target.getBbWidth() * 0.5D + 2.4D;
        if (this.meleeCooldown <= 0 && this.distanceToSqr(target) < reach * reach) {
            this.setState(STATE_PUNCH);
            this.meleeCooldown = this.isEnraged() ? MELEE_COOLDOWN_ENRAGED : MELEE_COOLDOWN;
            return;
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }
        chooseAttack(target);
    }

    private void tickDormant(ServerLevel level) {
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(4.0F);
        }
        if (this.tickCount % 40 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 2.0D, this.getZ(), 2, 0.4D, 0.3D, 0.4D, 0.0D);
        }
        if (this.tickCount % 10 == 0) {
            Player player = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), WAKE_RANGE,
                    e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && this.hasLineOfSight(p));
            if (player != null) {
                this.wakeUp(player);
            }
        }
    }

    private void tickReturnHome() {
        if (this.homePos == null) {
            return;
        }
        Vec3 home = Vec3.atBottomCenterOf(this.homePos);
        double distSq = this.position().distanceToSqr(home);
        if (this.noTargetTicks > 100 && distSq > 4.0D && this.getNavigation().isDone()) {
            this.getNavigation().moveTo(home.x, home.y, home.z, 0.9D);
        }
        if (this.noTargetTicks > 300 && distSq <= 6.0D) {
            // Nobody left to fight: sits back down at the camp, then powers down
            this.getNavigation().stop();
            this.introHold = 0;
            this.setState(STATE_SITTING_DOWN);
            this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.5F, 0.5F);
        }
    }

    private void tickSittingDown(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null) {
            // someone came back: up again
            this.setState(STATE_IDLE);
            return;
        }
        if (t == 26) {
            this.playSound(SoundEvents.IRON_GOLEM_STEP, 2.0F, 0.4F);
            level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.2D, this.getZ(), 10, 0.6D, 0.1D, 0.6D, 0.02D);
        }
        if (t >= SIT_DOWN_DURATION) {
            this.setState(STATE_DORMANT);
            this.bossEvent.setVisible(false);
            this.playSound(SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.6F);
        }
    }

    /** After a heavy blow it may be worn out ({@code chance}, less while enraged); otherwise back to the fight. */
    private void tireOrIdle(float chance) {
        if (this.random.nextFloat() < (this.isEnraged() ? chance * 0.6F : chance)) {
            this.setState(STATE_TIRED);
        } else {
            this.setState(STATE_IDLE);
        }
    }

    public boolean isTired() {
        return this.getAttackState() == STATE_TIRED;
    }

    /** Test hook: wears it out now (past its intro). */
    public void forceTired() {
        this.introHold = 0;
        this.setState(STATE_TIRED);
    }

    /** Test hook: sits back down now, as when nobody is left to fight. */
    public void forceSitDown() {
        this.setState(STATE_SITTING_DOWN);
    }

    // --- Tired: stands hunched, catching its breath, smoke pouring from its back vents and joints
    private void tickTired(ServerLevel level, int t) {
        if (t == 1) {
            this.playSound(SoundEvents.LAVA_EXTINGUISH, 2.0F, 0.6F);
            this.playSound(SoundEvents.BEACON_DEACTIVATE, 1.2F, 0.5F);
        }
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 side = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
        Vec3 back = this.position().add(forward.scale(-0.45D));
        if (t % 2 == 0) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 vent = back.add(side.scale(0.55D * s)).add(0.0D, 2.75D, 0.0D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, vent.x, vent.y, vent.z, 1, 0.08D, 0.05D, 0.08D, 0.01D);
            }
        }
        if (t % 5 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, back.x, this.getY() + 3.1D, back.z, 1, 0.15D, 0.05D, 0.15D, 0.01D);
            // a little from the knees and the elbows too
            level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.9D, this.getZ(), 3, 0.4D, 0.1D, 0.4D, 0.01D);
            level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 2.1D, this.getZ(), 3, 0.8D, 0.1D, 0.8D, 0.01D);
        }
        if (t % 20 == 10) {
            this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.5F);
        }
        if (t % 12 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 2.4D, this.getZ(), 2, 0.5D, 0.4D, 0.5D, 0.02D);
        }
        if (t >= TIRED_TICKS) {
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 1.5F, 0.7F);
            this.setState(STATE_IDLE);
        }
    }

    private void handleLeash(ServerLevel level) {
        if (this.homePos == null || this.tickCount % 20 != 0) {
            return;
        }
        Vec3 home = Vec3.atBottomCenterOf(this.homePos);
        if (this.position().distanceToSqr(home) > LEASH_RADIUS * LEASH_RADIUS) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 2.0D, this.getZ(), 60, 0.6D, 1.5D, 0.6D, 0.1D);
            this.teleportTo(home.x, home.y, home.z);
            this.getNavigation().stop();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, home.x, home.y + 2.0D, home.z, 60, 0.6D, 1.5D, 0.6D, 0.1D);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.5F);
        }
    }

    private void chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target));
        boolean enraged = this.isEnraged();
        boolean canDrones = this.droneCooldown <= 0 && countDrones() < maxDrones();
        boolean unreachable = target.getY() - this.getY() > 3.5D || this.getNavigation().createPath(target, 0) == null;
        float roll = this.random.nextFloat();

        int next;
        if (enraged && roll < 0.2F) {
            next = STATE_ORBITAL;
        } else if (canDrones && roll < 0.42F) {
            next = STATE_DRONES;
        } else if (dist < 7.0D) {
            float near = this.random.nextFloat();
            next = near < 0.36F ? STATE_EMP : near < 0.68F ? STATE_SLAM : near < 0.86F ? STATE_SWEEP : STATE_LASER;
        } else if (unreachable || dist > 20.0D) {
            next = enraged && this.random.nextBoolean() ? STATE_ORBITAL : STATE_LASER;
        } else {
            float far = this.random.nextFloat();
            next = far < 0.3F ? STATE_LEAP : far < 0.52F ? STATE_LASER : far < 0.76F || dist > SWEEP_REACH - 2.0F ? STATE_SLAM : STATE_SWEEP;
        }
        // Back tentacles: drag in whoever keeps their distance, or hides somewhere it cannot walk to
        if (this.tentacleCooldown <= 0 && dist >= 4.5D && dist <= TENTACLE_RANGE && this.hasLineOfSight(target)
                && this.random.nextFloat() < (unreachable ? 0.65F : 0.3F)) {
            next = STATE_TENTACLES;
            this.tentacleCooldown = this.isEnraged() ? 100 : 160;
        }
        this.setState(next);
        this.attackCooldown = enraged ? ATTACK_COOLDOWN_ENRAGED : ATTACK_COOLDOWN;
    }

    private void tickState(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_WAKING -> {
                if (t % 4 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 2.5D, this.getZ(), 8, 0.6D, 1.0D, 0.6D, 0.05D);
                }
                if (t == 30) {
                    this.playSound(SoundEvents.IRON_GOLEM_STEP, 2.0F, 0.5F);
                }
                if (t >= WAKE_DURATION) {
                    this.setState(STATE_IDLE);
                    this.attackCooldown = 30;
                    this.introHold = BossIntro.hold(this, "agent_b75", BossIntro.AGENT_B75_TICKS - WAKE_DURATION);
                }
            }
            case STATE_PUNCH -> tickPunch(t, target, PUNCH_HIT_TICK);
            case STATE_PUNCH_2 -> tickPunch(t, target, PUNCH_2_HIT_TICK);
            case STATE_SLAM -> tickSlam(level, t, target);
            case STATE_SWEEP -> tickSweep(level, t, target);
            case STATE_LASER -> tickLaser(level, t, target);
            case STATE_DRONES -> tickDrones(level, t);
            case STATE_LEAP -> tickLeap(level, t, target);
            case STATE_LAND -> {
                if (t >= 16) this.tireOrIdle(0.75F);
            }
            case STATE_EMP -> tickEmp(level, t, EMP_RADIUS, this.isEnraged() ? 10.0F : 8.0F, 28);
            case STATE_OVERDRIVE -> tickOverdrive(level, t);
            case STATE_ORBITAL -> tickOrbital(level, t, target);
            case STATE_TENTACLES -> tickTentacles(level, t, target);
            case STATE_TIRED -> tickTired(level, t);
            case STATE_SITTING_DOWN -> tickSittingDown(level, t, target);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Melee punch (damage lands mid-animation)
    private void tickPunch(int t, @Nullable LivingEntity target, int hit) {
        if (t == hit - 4) {
            this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 1.6F); // winding up
        }
        if (t == hit && target != null) {
            double reach = this.getBbWidth() * 0.5D + target.getBbWidth() * 0.5D + 3.0D;
            if (this.distanceToSqr(target) < reach * reach) {
                this.doHurtTarget(target);
                this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.5F, 0.7F);
            }
        }
        if (hit == PUNCH_HIT_TICK && t == hit + 4 && target != null && this.random.nextFloat() < (this.isEnraged() ? 0.8F : 0.5F)) {
            // and the other fist, on whoever stayed
            double reach = this.getBbWidth() * 0.5D + target.getBbWidth() * 0.5D + 3.4D;
            if (this.distanceToSqr(target) < reach * reach) {
                target.invulnerableTime = 0;
                this.setState(STATE_PUNCH_2);
                return;
            }
        }
        if (t >= 20) {
            this.setState(STATE_IDLE);
        }
    }

    /** Turns to {@code target} (at first), then keeps that way. */
    private void hold(@Nullable LivingEntity target, boolean turning) {
        if (turning && target != null) {
            Vec3 d = target.position().subtract(this.position());
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.heldYaw = Mth.rotLerp(0.45F, this.getYRot(), yaw);
        } else if (turning) {
            this.heldYaw = this.getYRot();
        }
        this.setYRot(this.heldYaw);
        this.yBodyRot = this.heldYaw;
        this.yHeadRot = this.heldYaw;
        this.setAim(new Vec3(this.heldYaw, 0.0D, 0.0D));
    }

    // --- Both fists on the ground: three waves run along it. One jumps them, or stands between
    private void tickSlam(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.hold(target, t <= SLAM_HIT_TICK - 6);
        if (t == 1) {
            this.struck.clear();
            this.playSound(SoundEvents.PISTON_EXTEND, 2.0F, 0.5F);
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 1.4F, 0.8F);
        }
        if (t >= SLAM_HIT_TICK) {
            if (t == SLAM_HIT_TICK) {
                this.playSound(SoundEvents.ANVIL_LAND, 1.6F, 0.4F);
                this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.8F, 0.6F);
                this.playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.0F, 0.7F);
            }
            float from = (t - SLAM_HIT_TICK) * SLAM_SPEED + 1.0F;
            float to = from + SLAM_SPEED;
            if (from <= SLAM_REACH) {
                float damage = this.isEnraged() ? 15.0F : 12.0F;
                for (float way : SLAM_WAYS) {
                    Vec3 along = Vec3.directionFromRotation(0.0F, this.heldYaw + way);
                    Vec3 front = this.position().add(along.scale(to));
                    BlockPos under = BlockPos.containing(front.x, this.getY() - 0.4D, front.z);
                    BlockState ground = level.getBlockState(under);
                    if (!ground.isAir()) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), front.x, this.getY() + 0.2D, front.z, 10, 0.5D, 0.15D, 0.5D, 0.2D);
                    }
                    for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(front, front).inflate(2.6D, 1.6D, 2.6D), this::isValidVictim)) {
                        Vec3 d = victim.position().subtract(this.position());
                        double far = d.x * along.x + d.z * along.z;
                        double aside = Math.abs(d.x * along.z - d.z * along.x);
                        double half = victim.getBbWidth() * 0.5D;
                        if (far > to + half || far < from - half || aside > SLAM_HALF + SLAM_SPREAD * far + half || d.y > 0.55D || d.y < -1.6D || !this.struck.add(victim.getId())) {
                            continue;
                        }
                        victim.hurt(this.damageSources().mobAttack(this), damage);
                        launch(victim, along.x * 0.5D, 0.62D, along.z * 0.5D);
                    }
                }
            }
        }
        if (t >= SLAM_DURATION) {
            this.tireOrIdle(0.55F);
        }
    }

    // --- A sheet of light from its eyes to the ground, drawn from its left to its right. Walls stop it, and it cannot look behind
    private void tickSweep(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.hold(target, t <= SWEEP_FROM - 4);
        if (t == 1) {
            this.struck.clear();
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.4F);
        }
        if (t == SWEEP_FROM) {
            this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.2F, 1.7F);
        }
        if (t >= SWEEP_FROM && t <= SWEEP_TO) {
            if (t % 8 == 0) {
                this.playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 1.9F);
            }
            float before = sweepAngle(t - 1);
            float now = sweepAngle(t);
            Vec3 eyes = this.position().add(0.0D, SWEEP_EYES, 0.0D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(SWEEP_REACH, 4.0D, SWEEP_REACH), this::isValidVictim)) {
                Vec3 d = victim.position().subtract(this.position());
                double far = d.horizontalDistance();
                if (far > SWEEP_REACH || this.struck.contains(victim.getId())) {
                    continue;
                }
                float at = Mth.wrapDegrees((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F - this.heldYaw);
                float wide = (float) (Math.atan2(victim.getBbWidth() * 0.5D, Math.max(0.5D, far)) * Mth.RAD_TO_DEG);
                // (the sheet comes down to the ground at its far end: over one's head up close, and low enough to jump far off)
                if (at + wide < before || at - wide > now || d.y > SWEEP_EYES * (1.0D - far / SWEEP_REACH) || d.y + victim.getBbHeight() < -1.0D) {
                    continue;
                }
                Vec3 middle = victim.position().add(0.0D, Math.min(victim.getBbHeight() * 0.5D, 0.9D), 0.0D);
                if (level.clip(new ClipContext(eyes, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
                    continue; // hidden
                }
                this.struck.add(victim.getId());
                victim.hurt(this.damageSources().indirectMagic(this, this), this.isEnraged() ? 14.0F : 11.0F);
                victim.igniteForSeconds(4.0F);
            }
        }
        if (t >= SWEEP_DURATION) {
            this.tireOrIdle(0.45F);
        }
    }

    // --- Laser beam: charges in the hand, then sweeps slowly toward the target (can be outrun)
    public Vec3 getHandPosition() {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
        return this.position().add(forward.scale(2.0D)).add(left.scale(0.55D)).add(0.0D, 2.75D, 0.0D);
    }

    private void tickLaser(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            this.laserAim = target != null ? target.getEyePosition() : this.getHandPosition().add(this.getLookAngle().scale(8.0D));
            this.laserHitTimes.clear();
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.5F);
        }
        if (target != null) {
            double turn = this.isEnraged() ? 0.16D : 0.1D;
            this.laserAim = this.laserAim.add(target.getEyePosition().subtract(this.laserAim).scale(turn));
            Vec3 d = this.laserAim.subtract(this.position());
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(Mth.rotLerp(0.3F, this.getYRot(), yaw));
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
        }
        Vec3 hand = this.getHandPosition();
        this.setAim(this.laserAim);
        if (t < LASER_FROM) {
            return;
        }
        if (t <= LASER_TO) {
            if (t % 10 == 2) {
                this.playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 1.6F);
            }
            fireBeam(level, hand, this.laserAim, 32.0D, t);
        }
        if (t >= 60) {
            this.tireOrIdle(0.5F);
        }
    }

    private void fireBeam(ServerLevel level, Vec3 from, Vec3 towards, double range, int t) {
        Vec3 dir = towards.subtract(from).normalize();
        Vec3 end = from.add(dir.scale(range));
        HitResult blockHit = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
            level.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
        }
        float damage = this.isEnraged() ? 6.0F : 4.5F;
        AABB area = new AABB(from, end).inflate(1.0D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            if (victim.getBoundingBox().inflate(0.3D).clip(from, end).isPresent()) {
                int last = this.laserHitTimes.getOrDefault(victim.getId(), -100);
                if (t - last >= 6) {
                    this.laserHitTimes.put(victim.getId(), t);
                    victim.hurt(this.damageSources().mobAttack(this), damage);
                    victim.igniteForSeconds(3.0F);
                }
            }
        }
    }

    // --- Combat drones: low-flying drones that orbit the target and shoot lasers
    private int maxDrones() {
        return this.isEnraged() ? 5 : 3;
    }

    private int countDrones() {
        return this.level().getEntitiesOfClass(AgentDroneEntity.class, this.getBoundingBox().inflate(48.0D),
                d -> d.isAlive() && d.isOwnedBy(this)).size();
    }

    private void tickDrones(ServerLevel level, int t) {
        if (t == 12) {
            int amount = Math.min(maxDrones() - countDrones(), this.isEnraged() ? 3 : 2);
            for (int i = 0; i < amount; i++) {
                spawnDrone(level, i, amount);
            }
            this.droneCooldown = 400;
            this.playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 1.6F);
        }
        if (t >= 32) {
            this.setState(STATE_IDLE);
        }
    }

    private void spawnDrone(ServerLevel level, int index, int total) {
        AgentDroneEntity drone = OtherSide.AGENT_DRONE.get().create(level);
        if (drone == null) {
            return;
        }
        double angle = Math.PI * 2.0D * index / total;
        double x = this.getX() + Math.cos(angle) * 1.5D;
        double z = this.getZ() + Math.sin(angle) * 1.5D;
        drone.moveTo(x, this.getY() + 4.0D, z, this.getYRot(), 0.0F);
        drone.setOwner(this);
        drone.setOrbitOffset((float) angle);
        level.addFreshEntity(drone);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, this.getY() + 4.0D, z, 15, 0.3D, 0.3D, 0.3D, 0.1D);
    }

    // --- Tentacle grab: four tentacles burst from the back, one lashes out and drags the victim in for a punch
    private void tickTentacles(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            this.playSound(SoundEvents.PISTON_EXTEND, 2.0F, 0.5F);
            this.playSound(SoundEvents.WARDEN_TENDRIL_CLICKS, 2.0F, 0.7F);
        }
        Vec3 back = getTentacleRoot();
        if (t < TENTACLE_UNFOLD && t % 3 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y, back.z, 4, 0.4D, 0.3D, 0.4D, 0.05D);
        }
        if (t == TENTACLE_UNFOLD) {
            if (target == null || this.distanceTo(target) > TENTACLE_RANGE + 2.0D || !this.hasLineOfSight(target)) {
                this.setState(STATE_IDLE);
                return;
            }
            this.entityData.set(TENTACLE_TARGET, target.getId());
            this.playSound(SoundEvents.TRIDENT_THROW.value(), 2.0F, 0.6F);
            return;
        }
        if (t < TENTACLE_UNFOLD + TENTACLE_REACH) {
            return;
        }
        LivingEntity held = this.level().getEntity(this.entityData.get(TENTACLE_TARGET)) instanceof LivingEntity e ? e : null;
        if (t == TENTACLE_UNFOLD + TENTACLE_REACH) {
            if (held == null || !isValidVictim(held) || this.distanceTo(held) > TENTACLE_RANGE + 3.0D || !this.hasLineOfSight(held)) {
                this.playSound(SoundEvents.PISTON_CONTRACT, 1.5F, 0.6F); // missed: they reel back in
                this.setState(STATE_IDLE);
                return;
            }
            held.hurt(this.damageSources().mobAttack(this), this.isEnraged() ? 6.0F : 4.0F);
            held.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2), this);
            this.playSound(SoundEvents.SLIME_ATTACK, 2.0F, 0.5F);
            this.playSound(SoundEvents.CHAIN_HIT, 2.0F, 0.6F);
        }
        if (held == null || !held.isAlive()) {
            this.setState(STATE_IDLE);
            return;
        }
        // Reel the victim in to just in front of the agent
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 dest = this.position().add(forward.scale(this.getBbWidth() * 0.5D + held.getBbWidth() * 0.5D + 1.0D)).add(0.0D, 0.3D, 0.0D);
        Vec3 d = dest.subtract(held.position());
        double len = d.length();
        if (len < 1.4D || t >= TENTACLE_UNFOLD + TENTACLE_REACH + TENTACLE_PULL_MAX) {
            held.setDeltaMovement(held.getDeltaMovement().scale(0.2D));
            held.hurtMarked = true;
            this.playSound(SoundEvents.PISTON_CONTRACT, 1.5F, 0.7F);
            this.meleeCooldown = 0;
            this.setState(STATE_PUNCH); // and straight into a punch
            return;
        }
        held.setDeltaMovement(d.scale(Math.min(1.2D, len * 0.3D) / len).add(0.0D, 0.06D, 0.0D));
        held.hurtMarked = true;
        held.resetFallDistance();
        if (t % 2 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, held.getX(), held.getY() + held.getBbHeight() * 0.5D, held.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.05D);
        }
    }

    /** Where the tentacles come out of the agent's back (world space). */
    public Vec3 getTentacleRoot() {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        return this.position().add(forward.scale(-0.5D)).add(0.0D, 2.75D, 0.0D);
    }

    /** Synced: entity the tentacles reach for or hold, -1 if none. */
    public int getTentacleTargetId() {
        return this.entityData.get(TENTACLE_TARGET);
    }

    /** Client: ticks since the tentacles started unfolding (with partial tick), or -1 when they are not out. */
    public float getTentacleTime(float partialTick) {
        return this.getAttackState() == STATE_TENTACLES ? this.tickCount - this.tentacleStart + partialTick : -1.0F;
    }

    /** Test hook: start the tentacle grab on {@code target} now. */
    public void forceTentacleGrab(LivingEntity target) {
        this.setTarget(target);
        this.setState(STATE_TENTACLES);
    }

    // --- Jet leap: jumps at the target and lands with a shockwave
    private void tickLeap(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 11) {
            Vec3 goal = target != null ? target.position() : this.position().add(this.getLookAngle().scale(6.0D));
            Vec3 d = goal.subtract(this.position());
            double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
            double speed = Math.min(horizontal / 9.5D, 2.0D);
            Vec3 h = horizontal > 0.01D ? new Vec3(d.x / horizontal, 0.0D, d.z / horizontal).scale(speed) : Vec3.ZERO;
            this.setDeltaMovement(h.x, 0.95D, h.z);
            this.hasImpulse = true;
            this.playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 2.0F, 0.5F);
        }
        if (t > 11) {
            level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 6, 0.3D, 0.1D, 0.3D, 0.02D);
            level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 4, 0.3D, 0.1D, 0.3D, 0.02D);
            if ((t > 15 && this.onGround()) || t > 80) {
                landImpact(level);
                this.setState(STATE_LAND);
            }
        }
    }

    private void landImpact(ServerLevel level) {
        float damage = this.isEnraged() ? 15.0F : 12.0F;
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.7F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(5.0D, 2.0D, 5.0D), this::isValidVictim)) {
            victim.hurt(this.damageSources().mobAttack(this), damage);
            Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(1.0D);
            launch(victim, push.x, 0.6D, push.z);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
        }
    }

    // --- EMP pulse: charges, then releases an electromagnetic blast around itself
    private void tickEmp(ServerLevel level, int t, double radius, float damage, int duration) {
        if (t == 1) {
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.6F);
        }
        if (t == EMP_HIT_TICK) {
            level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 2.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            this.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 1.4F);
            this.playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.5F);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, 3.0D, radius), this::isValidVictim)) {
                if (victim.distanceToSqr(this) > radius * radius) {
                    continue;
                }
                victim.hurt(this.damageSources().indirectMagic(this, this), damage);
                Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(1.6D);
                launch(victim, push.x, 0.45D, push.z);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), this);
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), this);
                victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 1), this);
            }
        }
        if (t >= duration) {
            if (this.getAttackState() == STATE_EMP) {
                this.tireOrIdle(0.3F);
            } else {
                this.setState(STATE_IDLE);
            }
        }
    }

    // --- Overdrive (phase 2 at 50% HP): invulnerable surge, huge EMP and reinforcements
    private void tickOverdrive(ServerLevel level, int t) {
        if (t == 1) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.34D);
            var attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(17.0D);
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.agent_overdrive"), true);
            }
            this.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 1.2F);
        }
        tickEmp(level, t, OVERDRIVE_RADIUS, 6.0F, 40);
        if (t == 20) {
            this.droneCooldown = 0;
            int amount = Math.min(maxDrones() - countDrones(), 2);
            for (int i = 0; i < amount; i++) {
                spawnDrone(level, i, amount);
            }
        }
    }

    // --- Orbital strike (phase 2): marks the ground around the target, then calls down beams
    private void tickOrbital(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == ORBITAL_MARK_TICK) {
            this.orbitalMarks.clear();
            if (target != null) {
                this.orbitalMarks.add(groundAt(level, target, target.getX(), target.getZ()));
                for (int i = 0; i < 4; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0D;
                    double r = 2.5D + this.random.nextDouble() * 4.0D;
                    this.orbitalMarks.add(groundAt(level, target, target.getX() + Math.cos(a) * r, target.getZ() + Math.sin(a) * r));
                }
            }
            this.showMarks();
            this.playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 2.0F);
        }
        if (t > ORBITAL_MARK_TICK && t < ORBITAL_HIT_TICK) {
            if (t % 6 == 0) {
                this.playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 2.0F, 1.8F);
            }
        }
        if (t == ORBITAL_HIT_TICK) {
            this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0F, 1.5F);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.8F);
            for (Vec3 m : this.orbitalMarks) {
                level.sendParticles(ParticleTypes.EXPLOSION, m.x, m.y + 0.5D, m.z, 2, 0.5D, 0.3D, 0.5D, 0.0D);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(m, m).inflate(2.5D, 3.0D, 2.5D), this::isValidVictim)) {
                    victim.hurt(this.damageSources().indirectMagic(this, this), 12.0F);
                    victim.igniteForSeconds(4.0F);
                }
            }
            this.orbitalMarks.clear();
        }
        if (t >= ORBITAL_DURATION) {
            this.tireOrIdle(1.0F);
        }
    }

    /** The floor at that place on {@code near}'s own storey: under a roof too. */
    private static Vec3 groundAt(ServerLevel level, Entity near, double x, double z) {
        Vec3 from = new Vec3(x, near.getY() + 1.6D, z);
        HitResult floor = level.clip(new ClipContext(from, from.add(0.0D, -14.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, near));
        if (floor.getType() != HitResult.Type.MISS) {
            return floor.getLocation();
        }
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
        return new Vec3(x, top.getY(), z);
    }

    boolean isValidVictim(LivingEntity entity) {
        if (entity == this || !entity.isAlive() || entity instanceof AgentDroneEntity) {
            return false;
        }
        return !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    private static void launch(LivingEntity victim, double x, double y, double z) {
        victim.setDeltaMovement(victim.getDeltaMovement().add(x, y, z));
        victim.hurtMarked = true;
    }

    // ---------------------------------------------------------------------
    // Energy shield & damage
    // ---------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof AgentDroneEntity) {
            return false;
        }
        if (this.isDormant() && attacker instanceof LivingEntity living) {
            this.wakeUp(living);
            this.shieldBlock(source);
            return false;
        }
        int state = this.getAttackState();
        if (state == STATE_WAKING || state == STATE_OVERDRIVE || this.introHold > 0) {
            this.shieldBlock(source);
            return false;
        }
        if (state == STATE_TIRED) {
            // worn out: no shield, and the blows land harder
            return super.hurt(source, amount * TIRED_DAMAGE);
        }
        if (attacker != null && this.random.nextFloat() < SHIELD_CHANCE) {
            this.shieldBlock(source);
            return false;
        }
        return super.hurt(source, amount);
    }

    private void shieldBlock(DamageSource source) {
        ServerLevel level = (ServerLevel) this.level();
        level.broadcastEntityEvent(this, EVENT_SHIELD);
        this.playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.6F);
        this.playSound(SoundEvents.BEACON_DEACTIVATE, 0.8F, 2.0F);
        double cy = this.getY() + this.getBbHeight() * 0.5D;
        for (int i = 0; i < 24; i++) {
            Vec3 dir = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).normalize();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX() + dir.x * 1.8D, cy + dir.y * 2.2D, this.getZ() + dir.z * 1.8D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (source.getDirectEntity() instanceof LivingEntity melee && melee.distanceToSqr(this) < 36.0D) {
            Vec3 push = melee.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.6D);
            launch(melee, push.x, 0.2D, push.z);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return !this.isDormant() && super.isPushable();
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ---------------------------------------------------------------------
    // Death
    // ---------------------------------------------------------------------

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (this.level() instanceof ServerLevel level && this.dead) {
            this.setState(STATE_DYING);
            for (AgentDroneEntity drone : level.getEntitiesOfClass(AgentDroneEntity.class, this.getBoundingBox().inflate(64.0D), d -> d.isOwnedBy(this))) {
                drone.selfDestruct();
            }
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.bossEvent.setProgress(0.0F);
        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();
        double chest = y + (this.deathTime < DEATH_KNEEL_TICK ? 2.4D : 1.6D);

        if (this.deathTime == 1) {
            this.playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.6F);
            this.playSound(SoundEvents.IRON_GOLEM_HURT, 1.5F, 0.5F);
            level.sendParticles(ParticleTypes.FLASH, x, chest, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, chest, z, 40, 0.6D, 0.8D, 0.6D, 0.6D);
        }

        // Short-circuits: sparks and smoke leaking from the joints the whole time
        if (this.deathTime % 2 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, chest, z, 6, 0.7D, 0.9D, 0.7D, 0.15D);
            level.sendParticles(DEATH_EMBER, x, chest, z, 3, 0.6D, 0.8D, 0.6D, 0.0D);
        }
        if (this.deathTime % 4 == 0) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, chest + 0.4D, z, 2, 0.5D, 0.4D, 0.5D, 0.02D);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, chest + 0.8D, z, 1, 0.2D, 0.1D, 0.2D, 0.01D);
        }

        // Random small blasts across the chassis
        if (this.deathTime % 7 == 3 && this.deathTime < DEATH_DURATION - 4) {
            double bx = x + (this.random.nextDouble() - 0.5D) * 1.6D;
            double by = chest + (this.random.nextDouble() - 0.3D) * 1.4D;
            double bz = z + (this.random.nextDouble() - 0.5D) * 1.6D;
            level.sendParticles(ParticleTypes.EXPLOSION, bx, by, bz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.LAVA, bx, by, bz, 4, 0.2D, 0.2D, 0.2D, 0.0D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, by, bz, 15, 0.1D, 0.1D, 0.1D, 0.5D);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.4F + this.random.nextFloat() * 0.3F);
        }

        // Knees slam into the ground
        if (this.deathTime == DEATH_KNEEL_TICK) {
            this.playSound(SoundEvents.ANVIL_LAND, 1.6F, 0.5F);
            this.playSound(SoundEvents.IRON_GOLEM_DEATH, 1.6F, 0.6F);
            BlockState ground = level.getBlockState(this.blockPosition().below());
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, y + 0.1D, z, 60, 1.2D, 0.1D, 1.2D, 0.15D);
            }
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2.0D / 24.0D;
                level.sendParticles(ParticleTypes.POOF, x + Math.cos(a) * 1.6D, y + 0.1D, z + Math.sin(a) * 1.6D,
                        0, Math.cos(a), 0.05D, Math.sin(a), 0.25D);
            }
        }

        // Core overload: energy gets sucked into the chest while the hum rises
        if (this.deathTime >= DEATH_OVERLOAD_TICK) {
            float charge = (this.deathTime - DEATH_OVERLOAD_TICK) / (float) (DEATH_DURATION - DEATH_OVERLOAD_TICK);
            if (this.deathTime % 5 == 0) {
                this.playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 0.8F + charge * 1.2F);
            }
            for (int i = 0; i < 3; i++) {
                Vec3 dir = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.6D, this.random.nextGaussian()).normalize();
                double r = 2.5D;
                // count 0 => (dx,dy,dz) is the velocity; END_ROD drifts from the shell towards the core
                level.sendParticles(ParticleTypes.END_ROD, x + dir.x * r, chest + dir.y * r, z + dir.z * r,
                        0, -dir.x, -dir.y, -dir.z, 0.12D);
            }
            if (this.deathTime % 3 == 0) {
                level.sendParticles(ParticleTypes.GLOW, x, chest, z, 4, 0.3D, 0.3D, 0.3D, 0.0D);
            }
        }

        if (this.deathTime >= DEATH_DURATION && !this.isRemoved()) {
            level.sendParticles(ParticleTypes.FLASH, x, chest, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, chest, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.END_ROD, x, chest, z, 80, 0.2D, 0.2D, 0.2D, 0.6D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, chest, z, 80, 0.4D, 0.4D, 0.4D, 1.2D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, chest, z, 40, 1.0D, 1.0D, 1.0D, 0.08D);
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI * 2.0D / 36.0D;
                level.sendParticles(DEATH_EMBER, x + Math.cos(a) * 0.5D, y + 0.3D, z + Math.sin(a) * 0.5D,
                        0, Math.cos(a), 0.0D, Math.sin(a), 0.9D);
            }
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.7F);
            this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2F, 1.6F);
            // Harmless shockwave: pushes nearby players back
            for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(6.0D))) {
                Vec3 push = player.position().subtract(x, y, z).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    push = push.normalize().scale(1.1D);
                    player.push(push.x, 0.45D, push.z);
                    player.hurtMarked = true;
                }
            }
            level.broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        this.spawnAtLocation(new ItemStack(OtherSide.TENTACLE_PACK.get()));
        this.spawnAtLocation(new ItemStack(Items.NETHERITE_SCRAP, 1 + this.random.nextInt(2)));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.REDSTONE_BLOCK, 2 + this.random.nextInt(4)));
        this.spawnAtLocation(new ItemStack(Items.IRON_INGOT, 6 + this.random.nextInt(8)));
        if (this.random.nextFloat() < 0.4F) {
            this.spawnAtLocation(new ItemStack(Items.ECHO_SHARD, 1 + this.random.nextInt(2)));
        }
    }

    // ---------------------------------------------------------------------
    // Persistence & boss bar
    // ---------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dormant", this.isDormant());
        tag.putBoolean("Enraged", this.isEnraged());
        if (this.homePos != null) {
            tag.put("HomePos", NbtUtils.writeBlockPos(this.homePos));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Dormant") && !tag.getBoolean("Dormant")) {
            this.entityData.set(STATE, STATE_IDLE);
            this.bossEvent.setVisible(true);
        }
        if (tag.getBoolean("Enraged")) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        }
        NbtUtils.readBlockPos(tag, "HomePos").ifPresent(pos -> this.homePos = pos);
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // ---------------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------------

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isDormant() ? null : SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.NETHERITE_BLOCK_STEP, 1.5F, 0.6F);
    }

    // ---------------------------------------------------------------------
    // Goals
    // ---------------------------------------------------------------------

    /** Walks toward the target while not busy with a special attack. */
    private static class ChaseGoal extends Goal {
        private final AgentB75Entity agent;
        private int repath;

        ChaseGoal(AgentB75Entity agent) {
            this.agent = agent;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.agent.getTarget();
            return !this.agent.isBusy() && target != null && target.isAlive();
        }

        @Override
        public void start() {
            this.repath = 0;
        }

        @Override
        public void stop() {
            this.agent.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = this.agent.getTarget();
            if (target == null) {
                return;
            }
            this.agent.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.repath <= 0) {
                this.repath = 10;
                if (this.agent.distanceToSqr(target) > 9.0D) {
                    this.agent.getNavigation().moveTo(target, 1.0D);
                } else {
                    this.agent.getNavigation().stop();
                }
            }
        }
    }

    /** Runs the wrapped goal only while the agent is awake and idle. */
    private static class AwakeGoal extends Goal {
        private final AgentB75Entity agent;
        private final Goal inner;

        AwakeGoal(AgentB75Entity agent, Goal inner) {
            this.agent = agent;
            this.inner = inner;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !this.agent.isBusy() && this.inner.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.agent.isBusy() && this.inner.canContinueToUse();
        }

        @Override
        public void start() {
            this.inner.start();
        }

        @Override
        public void stop() {
            this.inner.stop();
        }

        @Override
        public void tick() {
            this.inner.tick();
        }
    }
}
