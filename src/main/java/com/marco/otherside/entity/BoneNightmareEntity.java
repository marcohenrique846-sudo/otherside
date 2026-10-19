package com.marco.otherside.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Bone Nightmare: a horse skull that floats high above the floor of the sunken Nightmare Pit, with two skeletal hands
 * that fly on their own. It sleeps on the altar in the middle of the pit until a player climbs down.
 * <ul>
 *   <li><b>Out of reach:</b> the skull hovers {@link #HOVER_HEIGHT} blocks over the floor: it takes wings (a Fairy or
 *       the Bat Wings) to hit it. Arrows and other projectiles only do half damage.</li>
 *   <li><b>The hands</b> are only bones: hitting one does not hurt the boss, but knocks it away and cancels its slam.</li>
 *   <li><b>Abilities:</b> Bone Barrage (tears blocks out of the floor, circles them around the skull and hurls them),
 *       Hand Slam (a hand hovers over the target, then smashes down: watch the shadow), Crushing Clap (both hands come
 *       from the sides and clap together) and, enraged, Nightmare Charge (the skull rears up screaming and dives at you).</li>
 *   <li><b>Fury</b> below half health: red flames, more blocks, both hands slam, the charge, shorter pauses.</li>
 *   <li><b>Leash:</b> with no one to fight (or {@link #RETURN_AFTER_NO_HIT 5 minutes} without hurting a player) it
 *       sinks back onto its altar, heals and sleeps.</li>
 * </ul>
 */
public class BoneNightmareEntity extends Monster {

    public static final int STATE_DORMANT = 0;
    public static final int STATE_WAKING = 1;
    public static final int STATE_HOVER = 2;
    public static final int STATE_BARRAGE = 3;
    public static final int STATE_SLAM = 4;
    public static final int STATE_CLAP = 5;
    public static final int STATE_CHARGE = 6;
    public static final int STATE_RETURNING = 7;
    public static final int STATE_DYING = 8;

    public static final int LEFT = 0;
    public static final int RIGHT = 1;

    /** Height of the skull above its altar while fighting. */
    public static final double HOVER_HEIGHT = 10.0D;
    /** The skull stays this close (horizontally) to the middle of the pit. */
    public static final double HEAD_RADIUS = 8.0D;
    /** The hands stay this close to the middle of the pit. */
    public static final double HAND_RADIUS = 13.0D;
    public static final double WAKE_RADIUS = 13.0D;
    public static final double LEASH_RADIUS = 30.0D;
    public static final int WAKE_TICKS = 60;
    public static final int RETURN_AFTER_NO_HIT = 5 * 60 * 20;
    public static final int DEATH_TICKS = 70;
    public static final float PROJECTILE_FACTOR = 0.5F;
    // Barrage timing
    public static final int CONJURE_START = 8;
    public static final int CONJURE_GAP = 6;
    public static final int LAUNCH_DELAY = 12;
    public static final int LAUNCH_GAP = 8;
    // Slam timing (per hand)
    public static final int SLAM_TRACK = 22;
    public static final int SLAM_HOLD = 6;
    public static final int SLAM_REST = 18;
    // Clap timing
    public static final int CLAP_TRACK = 24;
    public static final int CLAP_WINDUP = 6;
    // Charge timing
    public static final int CHARGE_WINDUP = 20;
    public static final int CHARGE_TICKS = 24;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(BoneNightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(BoneNightmareEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> HAND_L = SynchedEntityData.defineId(BoneNightmareEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> HAND_R = SynchedEntityData.defineId(BoneNightmareEntity.class, EntityDataSerializers.VECTOR3);
    /** Bit per hand: clenched into a fist (slamming). */
    private static final EntityDataAccessor<Byte> FISTS = SynchedEntityData.defineId(BoneNightmareEntity.class, EntityDataSerializers.BYTE);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10
    ).setDarkenScreen(true);

    private final BoneNightmarePart[] parts;
    // Server: where each hand is, where it is going and how fast
    private final Vec3[] hands = new Vec3[2];
    private final Vec3[] handGoals = new Vec3[2];
    private final double[] handSpeeds = {0.5D, 0.5D};
    /** Ticks into each hand's slam (-1: not slamming). */
    private final int[] slamTimers = {-1, -1};
    private final Vec3[] slamPoints = new Vec3[2];
    private final int[] slamImpact = {-1, -1};
    private int nextSlamHand;

    @Nullable
    private BlockPos homePos;
    private float homeYaw;
    private int stateTicks;
    private int attackCooldown = 40;
    private int lastAttack = -1;
    private int ticksSinceHit;
    private int noTargetTicks;
    /** Ticks left of the intro cutscene after waking: it hovers and glares but does not attack yet. */
    private int introHold;
    private int handMessageCooldown;
    private double orbitAngle;
    private double orbitDir = 1.0D;
    private final List<ConjuredBlockEntity> conjured = new ArrayList<>();
    private Vec3 clapMid = Vec3.ZERO;
    private Vec3 clapSide = Vec3.ZERO;
    private int clapAt = -1;
    private Vec3 chargeDir = Vec3.ZERO;
    private final Set<Integer> chargeHits = new HashSet<>();
    // Client
    private int stateStart;
    private final Vec3[] clientHands = new Vec3[2];
    private final Vec3[] clientHandsO = new Vec3[2];

    public BoneNightmareEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.parts = new BoneNightmarePart[]{new BoneNightmarePart(this, LEFT), new BoneNightmarePart(this, RIGHT)};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1); // the hands' ids follow the skull's
        this.xpReward = 350;
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.bossEvent.setVisible(false);
        this.lookControl = new LookControl(this) {
            @Override
            public void tick() {
                // Turned by the boss itself (keeps its pitch)
            }
        };
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.FLYING_SPEED, 0.4D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_DORMANT);
        builder.define(ENRAGED, false);
        builder.define(HAND_L, new Vector3f());
        builder.define(HAND_R, new Vector3f());
        builder.define(FISTS, (byte) 0);
    }

    // ---------------------------------------------------------------------
    // Multipart: the two hands
    // ---------------------------------------------------------------------

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) {
            for (int i = 0; i < this.parts.length; i++) {
                this.parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    public BoneNightmarePart getHandPart(int hand) {
        return this.parts[hand];
    }

    /** Where hand {@code hand} is (client: smoothed, with partial tick). */
    public Vec3 getHandPos(int hand, float partialTick) {
        if (!this.level().isClientSide) {
            return this.hands[hand] != null ? this.hands[hand] : this.position();
        }
        Vec3 now = this.clientHands[hand];
        Vec3 old = this.clientHandsO[hand];
        if (now == null) {
            return syncedHand(hand);
        }
        return old == null ? now : old.lerp(now, partialTick);
    }

    private Vec3 syncedHand(int hand) {
        Vector3f v = this.entityData.get(hand == LEFT ? HAND_L : HAND_R);
        return v.lengthSquared() < 1.0E-6F ? this.position() : new Vec3(v.x(), v.y(), v.z());
    }

    public boolean isFist(int hand) {
        return (this.entityData.get(FISTS) & (1 << hand)) != 0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        for (BoneNightmarePart part : this.parts) {
            box = box.minmax(part.getBoundingBox());
        }
        return box.inflate(1.0D);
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

    @Nullable
    public BlockPos getHomePos() {
        return this.homePos;
    }

    public void setHomePos(BlockPos pos, float yaw) {
        this.homePos = pos.immutable();
        this.homeYaw = yaw;
    }

    public int getTicksSinceHit() {
        return this.ticksSinceHit;
    }

    /** Test hook: pretend it has not hurt a player for {@code ticks}. */
    public void setTicksSinceHit(int ticks) {
        this.ticksSinceHit = ticks;
    }

    /** Called when one of its attacks hurts a player (resets the 5 minute give-up timer). */
    public void onHitPlayer() {
        this.ticksSinceHit = 0;
    }

    private void setState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
    }

    /** Test / demo hook: start {@code state} now against {@code target}. */
    public void forceState(int state, @Nullable LivingEntity target) {
        if (target != null) {
            this.setTarget(target);
        }
        this.introHold = 0;
        if (state == STATE_SLAM || state == STATE_CLAP || state == STATE_BARRAGE || state == STATE_CHARGE) {
            startAttack(state);
        } else {
            this.setState(state);
        }
    }

    /** Client: ticks (with partial tick) since the current state began. */
    public float getStateTime(float partialTick) {
        return this.tickCount - this.stateStart + partialTick;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.stateStart = this.tickCount;
        }
    }

    // ---------------------------------------------------------------------
    // Tick: a ghost that flies through blocks
    // ---------------------------------------------------------------------

    @Override
    public void tick() {
        this.noPhysics = true;
        super.tick();
        this.noPhysics = false;
        this.setNoGravity(true);
        if (this.level().isClientSide) {
            for (int h = 0; h < 2; h++) {
                Vec3 target = syncedHand(h);
                this.clientHandsO[h] = this.clientHands[h];
                Vec3 now = this.clientHands[h];
                this.clientHands[h] = now == null || now.distanceToSqr(target) > 64.0D ? target : now.lerp(target, 0.6D);
                if (this.clientHandsO[h] == null) {
                    this.clientHandsO[h] = this.clientHands[h];
                }
            }
            clientParticles();
        }
        for (int h = 0; h < 2; h++) {
            Vec3 at = this.level().isClientSide ? this.clientHands[h] : this.hands[h];
            if (at == null) {
                at = this.position();
            }
            BoneNightmarePart part = this.parts[h];
            part.xo = part.getX();
            part.yo = part.getY();
            part.zo = part.getZ();
            part.xOld = part.getX();
            part.yOld = part.getY();
            part.zOld = part.getZ();
            part.setPos(at.x, at.y - part.getBbHeight() * 0.5D, at.z);
        }
    }

    @Override
    public void travel(Vec3 input) {
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.91D));
    }

    private void clientParticles() {
        if (this.getAttackState() == STATE_DORMANT && this.random.nextInt(6) != 0) {
            return;
        }
        boolean fury = this.isEnraged();
        Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 side = new Vec3(-fwd.z, 0.0D, fwd.x).normalize();
        Vec3 eyes = this.position().add(0.0D, this.getBbHeight() * 0.62D, 0.0D).add(fwd.scale(0.15D));
        for (int s = -1; s <= 1; s += 2) {
            Vec3 eye = eyes.add(side.scale(0.55D * s));
            this.level().addParticle(fury ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                    eye.x, eye.y, eye.z, side.x * 0.02D * s, 0.03D, side.z * 0.02D * s);
        }
        if (this.tickCount % 3 == 0) {
            for (int h = 0; h < 2; h++) {
                Vec3 hand = this.clientHands[h];
                if (hand != null) {
                    Vec3 wrist = hand.subtract(fwd.multiply(1.0D, 0.0D, 1.0D).scale(0.7D));
                    this.level().addParticle(ParticleTypes.SOUL, wrist.x + (this.random.nextDouble() - 0.5D) * 0.3D, wrist.y,
                            wrist.z + (this.random.nextDouble() - 0.5D) * 0.3D, 0.0D, 0.02D, 0.0D);
                }
            }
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
            this.setHomePos(this.blockPosition(), this.getYRot());
        }
        if (this.hands[LEFT] == null) {
            this.hands[LEFT] = restSpot(LEFT);
            this.hands[RIGHT] = restSpot(RIGHT);
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.handMessageCooldown > 0) {
            this.handMessageCooldown--;
        }
        int state = this.getAttackState();
        if (state == STATE_DORMANT) {
            tickDormant(level);
        } else {
            tickAwake(level, state);
        }
        moveHands();
        syncHands();
    }

    private Vec3 home() {
        return this.homePos == null ? this.position() : Vec3.atBottomCenterOf(this.homePos);
    }

    private Vec3 hoverCenter() {
        return home().add(0.0D, HOVER_HEIGHT, 0.0D);
    }

    private Vec3 forward() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    /** Unit vector to the skull's left ({@code hand == LEFT}) or right. */
    private Vec3 side(int hand) {
        Vec3 f = forward();
        Vec3 left = new Vec3(f.z, 0.0D, -f.x);
        return hand == LEFT ? left : left.scale(-1.0D);
    }

    /** Where a sleeping hand lies: flat on the floor beside the altar. */
    private Vec3 restSpot(int hand) {
        float yaw = this.homeYaw * Mth.DEG_TO_RAD;
        Vec3 f = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 left = new Vec3(f.z, 0.0D, -f.x);
        Vec3 spot = home().add((hand == LEFT ? left : left.scale(-1.0D)).scale(2.8D)).add(f.scale(0.8D));
        return new Vec3(spot.x, groundY(spot, 3) + 0.25D, spot.z);
    }

    /** Top of the first solid block at or below {@code at} (searching {@code depth} below), or {@code at.y}. */
    private double groundY(Vec3 at, int depth) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 1.0D, at.z);
        for (int i = 0; i < depth + 2; i++, pos = pos.below()) {
            BlockState state = this.level().getBlockState(pos);
            if (!state.getCollisionShape(this.level(), pos).isEmpty()) {
                return pos.getY() + state.getCollisionShape(this.level(), pos).max(net.minecraft.core.Direction.Axis.Y);
            }
        }
        return at.y;
    }

    private void tickDormant(ServerLevel level) {
        Vec3 home = home();
        this.setDeltaMovement(Vec3.ZERO);
        if (this.position().distanceToSqr(home) > 1.0E-4D) {
            this.setPos(home.x, home.y, home.z);
        }
        setRotation(this.homeYaw, 0.0F);
        for (int h = 0; h < 2; h++) {
            this.handGoals[h] = restSpot(h);
            this.handSpeeds[h] = 0.3D;
            this.slamTimers[h] = -1;
        }
        this.entityData.set(FISTS, (byte) 0);
        if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(10.0F);
        }
        if (this.tickCount % 10 == 0) {
            Player player = level.getNearestPlayer(home.x, home.y, home.z, WAKE_RADIUS + 6.0D,
                    e -> e instanceof Player p && isValidVictim(p) && horizontalDistance(p.position(), home) <= WAKE_RADIUS
                            && p.getY() > home.y - 4.0D && p.getY() < home.y + 9.0D);
            if (player != null) {
                wakeUp(player);
            }
        }
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** The skull opens its eyes and rises from the altar. */
    public void wakeUp(@Nullable LivingEntity cause) {
        if (!this.isDormant() || this.level().isClientSide) {
            return;
        }
        this.setState(STATE_WAKING);
        this.bossEvent.setVisible(true);
        this.ticksSinceHit = 0;
        this.noTargetTicks = 0;
        this.playSound(SoundEvents.SKELETON_HORSE_DEATH, 2.5F, 0.5F);
        this.playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.6F);
        if (cause != null && isValidVictim(cause)) {
            this.setTarget(cause);
        }
    }

    private void tickAwake(ServerLevel level, int state) {
        if (state == STATE_DYING) {
            return;
        }
        this.stateTicks++;
        this.ticksSinceHit++;
        LivingEntity target = updateTarget(level);
        if (state == STATE_WAKING) {
            tickWaking(level, target);
            return;
        }
        if (this.introHold > 0) {
            // Intro cutscene still running: hovers over the altar and glares, no attacks yet
            this.introHold--;
            flyTowards(hoverCenter(), 0.25D);
            if (target != null) {
                lookAt(target.getEyePosition(), 6.0F);
            }
            for (int h = 0; h < 2; h++) {
                this.handGoals[h] = idleSpot(h);
                this.handSpeeds[h] = 0.3D;
            }
            return;
        }
        if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && state == STATE_HOVER) {
            enterFury(level);
        }
        if (state != STATE_RETURNING && (this.ticksSinceHit > RETURN_AFTER_NO_HIT || this.noTargetTicks > 200)) {
            startReturn();
            state = STATE_RETURNING;
        }
        switch (state) {
            case STATE_RETURNING -> tickReturn(level);
            case STATE_HOVER -> tickHover(level, target);
            case STATE_BARRAGE -> tickBarrage(level, target);
            case STATE_SLAM -> tickSlam(level, target);
            case STATE_CLAP -> tickClap(level, target);
            case STATE_CHARGE -> tickCharge(level, target);
            default -> this.setState(STATE_HOVER);
        }
    }

    @Nullable
    private LivingEntity updateTarget(ServerLevel level) {
        LivingEntity target = this.getTarget();
        Vec3 home = home();
        if (target != null && (!isValidVictim(target) || horizontalDistance(target.position(), home) > LEASH_RADIUS + 4.0D
                || Math.abs(target.getY() - home.y) > 30.0D)) {
            this.setTarget(null);
            target = null;
        }
        if (target == null && this.tickCount % 10 == 0) {
            Player player = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), LEASH_RADIUS + 10.0D,
                    e -> e instanceof Player p && isValidVictim(p) && horizontalDistance(p.position(), home) <= LEASH_RADIUS
                            && Math.abs(p.getY() - home.y) < 24.0D);
            if (player != null) {
                this.setTarget(player);
                target = player;
            }
        }
        this.noTargetTicks = target == null ? this.noTargetTicks + 1 : 0;
        return target;
    }

    private void tickWaking(ServerLevel level, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        Vec3 goal = hoverCenter();
        flyTowards(goal, 0.25D);
        if (target != null) {
            lookAt(target.getEyePosition(), 6.0F);
        }
        for (int h = 0; h < 2; h++) {
            this.handGoals[h] = idleSpot(h);
            this.handSpeeds[h] = 0.3D;
        }
        if (t % 4 == 0) {
            level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.5D, this.getZ(), 6, 0.6D, 0.4D, 0.6D, 0.03D);
            if (t < 20) {
                Vec3 home = home();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()),
                        home.x, home.y + 0.2D, home.z, 12, 1.5D, 0.2D, 1.5D, 0.1D);
            }
        }
        if (t == 35) {
            this.playSound(SoundEvents.SKELETON_HORSE_AMBIENT, 3.0F, 0.4F);
            this.playSound(SoundEvents.WITHER_AMBIENT, 1.5F, 1.4F);
        }
        if (t >= WAKE_TICKS) {
            this.setState(STATE_HOVER);
            this.attackCooldown = 30;
            this.introHold = BossIntro.hold(this, "bone_nightmare", BossIntro.BONE_NIGHTMARE_TICKS - WAKE_TICKS);
        }
    }

    private void enterFury(ServerLevel level) {
        this.entityData.set(ENRAGED, true);
        this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        for (ServerPlayer player : this.bossEvent.getPlayers()) {
            player.displayClientMessage(Component.translatable("message.otherside.nightmare_fury"), true);
        }
        this.playSound(SoundEvents.SKELETON_HORSE_DEATH, 3.0F, 0.35F);
        this.playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 1.3F);
        level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.6D, this.getZ(), 40, 0.8D, 0.6D, 0.8D, 0.06D);
    }

    /** Moves the skull toward {@code goal}, easing in, at most {@code maxSpeed} blocks a tick. */
    private void flyTowards(Vec3 goal, double maxSpeed) {
        Vec3 d = goal.subtract(this.position());
        Vec3 want = d.scale(0.12D);
        if (want.length() > maxSpeed) {
            want = want.normalize().scale(maxSpeed);
        }
        this.setDeltaMovement(this.getDeltaMovement().lerp(want, 0.3D));
    }

    private void setRotation(float yaw, float pitch) {
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot(pitch);
    }

    /** Turns the skull toward {@code point} (at most {@code maxTurn} degrees a tick), pitch included. */
    private void lookAt(Vec3 point, float maxTurn) {
        Vec3 d = point.subtract(this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D));
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        if (flat < 1.0E-3D && Math.abs(d.y) < 1.0E-3D) {
            return;
        }
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, flat) * Mth.RAD_TO_DEG);
        setRotation(Mth.approachDegrees(this.getYRot(), yaw, maxTurn),
                Mth.approach(this.getXRot(), Mth.clamp(pitch, -25.0F, 25.0F), maxTurn * 0.5F)); // a nod, not a nosedive
    }

    /** Where a hand floats while waiting: beside the skull, a little below and ahead, bobbing. */
    private Vec3 idleSpot(int hand) {
        double bob = Math.sin((this.tickCount + hand * 20) * 0.08D) * 0.35D;
        return this.position().add(side(hand).scale(2.5D)).add(forward().scale(0.8D)).add(0.0D, -1.0D + bob, 0.0D);
    }

    private void tickHover(ServerLevel level, @Nullable LivingEntity target) {
        Vec3 center = hoverCenter();
        Vec3 goal;
        if (target != null) {
            this.orbitAngle += 0.015D * this.orbitDir;
            if (this.random.nextInt(200) == 0) {
                this.orbitDir = -this.orbitDir;
            }
            goal = target.position().add(Math.cos(this.orbitAngle) * 6.5D, 0.0D, Math.sin(this.orbitAngle) * 6.5D);
            goal = clampToRadius(new Vec3(goal.x, center.y, goal.z), center, HEAD_RADIUS);
            lookAt(target.getEyePosition(), 10.0F);
        } else {
            goal = center;
        }
        goal = goal.add(0.0D, Math.sin(this.tickCount * 0.05D) * 0.5D, 0.0D);
        flyTowards(goal, this.isEnraged() ? 0.42D : 0.32D);
        for (int h = 0; h < 2; h++) {
            this.handGoals[h] = idleSpot(h);
            this.handSpeeds[h] = 0.45D;
        }
        if (target == null) {
            return;
        }
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }
        chooseAttack(target);
    }

    private static Vec3 clampToRadius(Vec3 point, Vec3 center, double radius) {
        Vec3 d = new Vec3(point.x - center.x, 0.0D, point.z - center.z);
        if (d.lengthSqr() <= radius * radius) {
            return point;
        }
        Vec3 c = d.normalize().scale(radius);
        return new Vec3(center.x + c.x, point.y, center.z + c.z);
    }

    private void chooseAttack(LivingEntity target) {
        int next;
        do {
            float roll = this.random.nextFloat();
            if (this.isEnraged()) {
                next = roll < 0.3F ? STATE_BARRAGE : roll < 0.55F ? STATE_SLAM : roll < 0.75F ? STATE_CLAP : STATE_CHARGE;
            } else {
                next = roll < 0.4F ? STATE_BARRAGE : roll < 0.75F ? STATE_SLAM : STATE_CLAP;
            }
        } while (next == this.lastAttack && this.random.nextInt(3) != 0);
        startAttack(next);
    }

    private void startAttack(int state) {
        this.lastAttack = state;
        this.setState(state);
        switch (state) {
            case STATE_SLAM -> {
                this.slamTimers[this.nextSlamHand] = 0;
                if (this.isEnraged()) {
                    this.slamTimers[1 - this.nextSlamHand] = -14; // the other hand follows
                }
                this.nextSlamHand = 1 - this.nextSlamHand;
                this.playSound(SoundEvents.SKELETON_HORSE_AMBIENT, 2.0F, 0.6F);
            }
            case STATE_CLAP -> {
                this.clapAt = -1;
                this.playSound(SoundEvents.SKELETON_AMBIENT, 2.0F, 0.5F);
            }
            case STATE_BARRAGE -> {
                this.conjured.clear();
                this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.6F);
            }
            case STATE_CHARGE -> {
                this.chargeHits.clear();
                this.playSound(SoundEvents.SKELETON_HORSE_DEATH, 3.0F, 0.6F);
                this.playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.2F);
            }
            default -> {
            }
        }
    }

    private void endAttack() {
        this.setState(STATE_HOVER);
        this.attackCooldown = this.isEnraged() ? 28 : 50;
        this.slamTimers[LEFT] = -1;
        this.slamTimers[RIGHT] = -1;
        this.entityData.set(FISTS, (byte) 0);
    }

    // --- Bone Barrage: tears blocks out of the floor, circles them around the skull and hurls them one by one
    private int barrageCount() {
        return this.isEnraged() ? 5 : 3;
    }

    private int launchStart() {
        return CONJURE_START + CONJURE_GAP * barrageCount() + LAUNCH_DELAY;
    }

    private void tickBarrage(ServerLevel level, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        int n = barrageCount();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6D));
        if (target != null) {
            lookAt(target.getEyePosition(), 10.0F);
        }
        // Hands raised high beside the skull, palms up, conducting the stones
        for (int h = 0; h < 2; h++) {
            this.handGoals[h] = this.position().add(side(h).scale(2.3D)).add(0.0D, 1.2D + Math.sin((t + h * 10) * 0.2D) * 0.2D, 0.0D);
            this.handSpeeds[h] = 0.5D;
        }
        if (t >= CONJURE_START && t < CONJURE_START + CONJURE_GAP * n && (t - CONJURE_START) % CONJURE_GAP == 0) {
            conjure(level, (t - CONJURE_START) / CONJURE_GAP, n);
        }
        int start = launchStart();
        if (t >= start && (t - start) % LAUNCH_GAP == 0) {
            int i = (t - start) / LAUNCH_GAP;
            if (i < this.conjured.size()) {
                ConjuredBlockEntity block = this.conjured.get(i);
                if (block.isAlive() && target != null) {
                    block.launch(target, this.isEnraged() ? 1.3D : 1.1D);
                    this.playSound(SoundEvents.WITCH_THROW, 2.0F, 0.5F);
                    this.playSound(SoundEvents.SKELETON_HORSE_HURT, 1.5F, 0.6F);
                    // The hand on that side flings it
                    int h = i % 2;
                    Vec3 toward = target.position().subtract(this.position()).normalize();
                    this.handGoals[h] = this.hands[h].add(toward.scale(2.0D));
                    this.handSpeeds[h] = 1.0D;
                } else if (block.isAlive()) {
                    block.drop();
                }
            }
        }
        if (t >= start + LAUNCH_GAP * n + 12) {
            for (ConjuredBlockEntity block : this.conjured) {
                if (block.isAlive() && !block.isLaunched()) {
                    block.drop();
                }
            }
            this.conjured.clear();
            endAttack();
        }
    }

    private void conjure(ServerLevel level, int slot, int count) {
        double a = this.random.nextDouble() * Math.PI * 2.0D;
        double r = 3.0D + this.random.nextDouble() * 3.0D;
        Vec3 spot = this.position().add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
        spot = clampToRadius(spot, home(), HAND_RADIUS);
        BlockPos pos = BlockPos.containing(spot.x, this.getY(), spot.z);
        BlockState state = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int i = 0; i < 24; i++, pos = pos.below()) {
            BlockState here = level.getBlockState(pos);
            if (!here.getCollisionShape(level, pos).isEmpty()) {
                if (here.getRenderShape() == RenderShape.MODEL && !here.hasBlockEntity() && here.getDestroySpeed(level, pos) >= 0.0F
                        && here.isCollisionShapeFullBlock(level, pos)) {
                    state = here;
                } else if (this.random.nextBoolean()) {
                    state = Blocks.BONE_BLOCK.defaultBlockState();
                }
                break;
            }
        }
        ConjuredBlockEntity block = new ConjuredBlockEntity(level, this, state, slot, count, this.isEnraged() ? 8.0F : 6.0F);
        block.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(block);
        this.conjured.add(block);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                25, 0.4D, 0.2D, 0.4D, 0.15D);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 8, 0.3D, 0.2D, 0.3D, 0.03D);
        level.playSound(null, pos, state.getSoundType().getBreakSound(), this.getSoundSource(), 1.5F, 0.6F);
        level.playSound(null, pos, SoundEvents.EVOKER_CAST_SPELL, this.getSoundSource(), 1.0F, 0.7F);
    }

    /** Where conjured block {@code slot} of {@code count} circles while held over the battlefield. */
    public Vec3 orbitPoint(int slot, int count) {
        double a = slot * Math.PI * 2.0D / Math.max(1, count) + this.tickCount * 0.07D;
        return this.position().add(Math.cos(a) * 2.8D, 1.6D + Math.sin(this.tickCount * 0.12D + slot) * 0.25D, Math.sin(a) * 2.8D);
    }

    // --- Hand Slam: a hand hovers over the target (its shadow below), clenches, then smashes down
    private void tickSlam(ServerLevel level, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.7D));
        if (target != null) {
            lookAt(target.getEyePosition(), 10.0F);
        }
        byte fists = 0;
        boolean busy = false;
        for (int h = 0; h < 2; h++) {
            int s = this.slamTimers[h];
            if (s < 0) {
                if (s < -1) {
                    this.slamTimers[h]++; // waiting its turn
                    busy = true;
                    if (this.slamTimers[h] == -1) {
                        this.slamTimers[h] = 0;
                    }
                }
                this.handGoals[h] = idleSpot(h);
                this.handSpeeds[h] = 0.5D;
                continue;
            }
            busy = true;
            this.slamTimers[h] = ++s;
            Vec3 hand = this.hands[h];
            if (s <= SLAM_TRACK) {
                Vec3 over = target != null ? target.position() : hand.add(0.0D, -1.0D, 0.0D);
                over = clampToRadius(over, home(), HAND_RADIUS);
                this.handGoals[h] = new Vec3(over.x, groundY(over, 6) + 5.0D, over.z);
                this.handSpeeds[h] = 0.9D;
                if (s % 3 == 0) {
                    shadow(level, hand);
                }
            } else if (s <= SLAM_TRACK + SLAM_HOLD) {
                if (s == SLAM_TRACK + 1) {
                    this.slamPoints[h] = new Vec3(hand.x, groundY(hand, 12) + 0.6D, hand.z);
                    this.slamImpact[h] = -1;
                    this.playSound(SoundEvents.SKELETON_HORSE_HURT, 1.5F, 0.5F);
                }
                this.handGoals[h] = new Vec3(hand.x, this.slamPoints[h].y + 5.4D, hand.z);
                this.handSpeeds[h] = 0.2D;
                fists |= (byte) (1 << h);
                shadow(level, hand);
            } else if (this.slamImpact[h] < 0) {
                fists |= (byte) (1 << h);
                this.handGoals[h] = this.slamPoints[h];
                this.handSpeeds[h] = 1.8D;
                if (hand.distanceToSqr(this.slamPoints[h]) < 0.09D || s > SLAM_TRACK + SLAM_HOLD + 15) {
                    this.slamImpact[h] = s;
                    slamImpact(level, this.slamPoints[h]);
                }
            } else if (s < this.slamImpact[h] + SLAM_REST) {
                fists |= (byte) (1 << h);
                this.handGoals[h] = this.slamPoints[h];
            } else {
                this.slamTimers[h] = -1;
                this.handGoals[h] = idleSpot(h);
            }
        }
        this.entityData.set(FISTS, fists);
        if (!busy || this.stateTicks > 160) {
            endAttack();
        }
    }

    /** A dark ring on the ground below a hand about to fall. */
    private void shadow(ServerLevel level, Vec3 hand) {
        double y = groundY(hand, 12) + 0.1D;
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2.0D * i / 10.0D + this.tickCount * 0.2D;
            level.sendParticles(ParticleTypes.SMOKE, hand.x + Math.cos(a) * 1.4D, y, hand.z + Math.sin(a) * 1.4D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, hand.x, y, hand.z, 1, 0.3D, 0.0D, 0.3D, 0.0D);
    }

    private void slamImpact(ServerLevel level, Vec3 at) {
        double radius = 3.0D;
        float damage = this.isEnraged() ? 11.0F : 9.0F;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius, 2.5D, radius), this::isValidVictim)) {
            if (horizontalDistance(victim.position(), at) > radius) {
                continue;
            }
            if (victim.hurt(this.damageSources().mobAttack(this), damage)) {
                Vec3 push = victim.position().subtract(at).multiply(1.0D, 0.0D, 1.0D);
                push = push.lengthSqr() > 1.0E-4D ? push.normalize() : forward();
                launch(victim, push.x * 0.5D, 0.7D, push.z * 0.5D);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
            }
        }
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 1.0D, at.z));
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.BONE_BLOCK.defaultBlockState() : ground);
        level.sendParticles(dust, at.x, at.y, at.z, 50, 1.2D, 0.3D, 1.2D, 0.2D);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.3D, at.z, 2, 0.5D, 0.2D, 0.5D, 0.0D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, this.getSoundSource(), 1.5F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 1.0F, 0.8F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SKELETON_HURT, this.getSoundSource(), 1.5F, 0.5F);
    }

    // --- Crushing Clap: both hands close in from the sides of the target, then clap together
    private void tickClap(ServerLevel level, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        this.setDeltaMovement(this.getDeltaMovement().scale(0.7D));
        if (target != null) {
            lookAt(target.getEyePosition(), 10.0F);
        }
        if (t <= CLAP_TRACK) {
            if (target != null) {
                Vec3 d = target.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                Vec3 dir = d.lengthSqr() > 1.0E-4D ? d.normalize() : forward();
                this.clapSide = new Vec3(dir.z, 0.0D, -dir.x);
                this.clapMid = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            }
            setClapGoals(3.2D, 0.8D);
            if (t == CLAP_TRACK) {
                this.playSound(SoundEvents.SKELETON_HORSE_AMBIENT, 1.5F, 1.4F);
            }
        } else if (t <= CLAP_TRACK + CLAP_WINDUP) {
            setClapGoals(3.9D, 0.3D);
        } else if (this.clapAt < 0) {
            setClapGoals(0.45D, 1.4D);
            if (this.hands[LEFT].distanceTo(this.hands[RIGHT]) < 1.3D || t > CLAP_TRACK + CLAP_WINDUP + 10) {
                this.clapAt = t;
                clap(level);
            }
        } else if (t > this.clapAt + 14) {
            endAttack();
        }
    }

    private void setClapGoals(double apart, double speed) {
        Vec3 mid = clampToRadius(this.clapMid, home(), HAND_RADIUS);
        this.handGoals[LEFT] = mid.add(this.clapSide.scale(apart));
        this.handGoals[RIGHT] = mid.add(this.clapSide.scale(-apart));
        this.handSpeeds[LEFT] = speed;
        this.handSpeeds[RIGHT] = speed;
    }

    private void clap(ServerLevel level) {
        Vec3 mid = this.hands[LEFT].add(this.hands[RIGHT]).scale(0.5D);
        float damage = this.isEnraged() ? 12.0F : 10.0F;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(1.6D, 1.4D, 1.6D), this::isValidVictim)) {
            if (victim.hurt(this.damageSources().mobAttack(this), damage)) {
                launch(victim, 0.0D, 0.5D, 0.0D);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
                victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0), this);
            }
        }
        level.sendParticles(ParticleTypes.CRIT, mid.x, mid.y, mid.z, 20, 0.4D, 0.4D, 0.4D, 0.3D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), mid.x, mid.y, mid.z, 20, 0.3D, 0.3D, 0.3D, 0.2D);
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.BONE_BLOCK_BREAK, this.getSoundSource(), 2.0F, 0.6F);
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ANVIL_LAND, this.getSoundSource(), 1.0F, 1.4F);
    }

    // --- Nightmare Charge (enraged): rears up screaming, jaw open, then dives straight at the target
    private void tickCharge(ServerLevel level, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        for (int h = 0; h < 2; h++) {
            // The hands trail behind the skull, claws spread
            this.handGoals[h] = this.position().add(side(h).scale(1.8D)).subtract(forward().scale(2.0D)).add(0.0D, 0.3D, 0.0D);
            this.handSpeeds[h] = 1.2D;
        }
        if (t < CHARGE_WINDUP) {
            flyTowards(this.position().add(0.0D, 1.0D, 0.0D).subtract(forward().scale(0.6D)), 0.12D); // rears up and back
            if (target != null) {
                lookAt(target.getEyePosition(), 12.0F);
            }
            if (t % 3 == 0) {
                level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.7D, this.getZ(), 4, 0.4D, 0.3D, 0.4D, 0.02D);
            }
            return;
        }
        if (t == CHARGE_WINDUP) {
            Vec3 aim = target != null ? target.getEyePosition() : this.position().add(forward().scale(10.0D));
            this.chargeDir = aim.subtract(this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D)).normalize();
            this.playSound(SoundEvents.PHANTOM_SWOOP, 2.5F, 0.6F);
        }
        Vec3 next = this.position().add(this.chargeDir.scale(1.15D));
        double floor = home().y + 0.5D;
        boolean done = t >= CHARGE_WINDUP + CHARGE_TICKS || next.y < floor;
        if (!done) {
            this.setDeltaMovement(this.chargeDir.scale(1.15D));
            if (t % 2 == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.6D, this.getZ(), 3, 0.3D, 0.3D, 0.3D, 0.01D);
            }
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.7D), this::isValidVictim)) {
                if (this.chargeHits.add(victim.getId())
                        && victim.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                    launch(victim, this.chargeDir.x * 1.2D, 0.4D, this.chargeDir.z * 1.2D);
                    this.playSound(SoundEvents.SKELETON_HORSE_HURT, 2.0F, 0.5F);
                }
            }
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.3D));
            endAttack();
        }
    }

    // --- Return: back over the altar, then down onto it to sleep
    private void startReturn() {
        this.setState(STATE_RETURNING);
        this.setTarget(null);
        for (ConjuredBlockEntity block : this.conjured) {
            if (block.isAlive() && !block.isLaunched()) {
                block.drop();
            }
        }
        this.conjured.clear();
        this.entityData.set(FISTS, (byte) 0);
        this.slamTimers[LEFT] = -1;
        this.slamTimers[RIGHT] = -1;
        this.playSound(SoundEvents.SKELETON_HORSE_AMBIENT, 2.0F, 0.5F);
    }

    private void tickReturn(ServerLevel level) {
        Vec3 home = home();
        boolean above = horizontalDistance(this.position(), home) < 0.6D;
        flyTowards(above ? home : hoverCenter(), 0.3D);
        setRotation(Mth.approachDegrees(this.getYRot(), this.homeYaw, 6.0F), Mth.approach(this.getXRot(), 0.0F, 4.0F));
        for (int h = 0; h < 2; h++) {
            this.handGoals[h] = above && this.getY() < home.y + 3.0D ? restSpot(h) : idleSpot(h);
            this.handSpeeds[h] = 0.35D;
        }
        if ((above && this.position().distanceToSqr(home) < 0.04D) || this.stateTicks > 600) {
            this.setPos(home.x, home.y, home.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.setHealth(this.getMaxHealth());
            this.entityData.set(ENRAGED, false);
            this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
            this.bossEvent.setVisible(false);
            this.ticksSinceHit = 0;
            this.setState(STATE_DORMANT);
            this.playSound(SoundEvents.BONE_BLOCK_PLACE, 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.SOUL, home.x, home.y + 0.5D, home.z, 20, 0.6D, 0.3D, 0.6D, 0.02D);
        }
    }

    // ---------------------------------------------------------------------
    // Hands: physical movement toward their goals, synced to the client
    // ---------------------------------------------------------------------

    private void moveHands() {
        Vec3 home = home();
        for (int h = 0; h < 2; h++) {
            Vec3 goal = this.handGoals[h];
            if (goal == null) {
                goal = idleSpot(h);
            }
            if (!this.isDormant()) {
                goal = clampToRadius(goal, home, HAND_RADIUS);
            }
            Vec3 d = goal.subtract(this.hands[h]);
            double len = d.length();
            // Fast moves (slams, claps) keep their speed to the end; the rest ease in
            double speed = this.handSpeeds[h] >= 1.0D ? this.handSpeeds[h] : Math.min(this.handSpeeds[h], len * 0.35D + 0.05D);
            this.hands[h] = len <= speed ? goal : this.hands[h].add(d.scale(speed / len));
        }
    }

    private void syncHands() {
        for (int h = 0; h < 2; h++) {
            Vec3 p = this.hands[h];
            this.entityData.set(h == LEFT ? HAND_L : HAND_R, new Vector3f((float) p.x, (float) p.y, (float) p.z));
        }
    }

    /** A hand was hit: no damage to the boss (only the skull feels pain), but the hand is knocked away. */
    public boolean hurtHand(BoneNightmarePart part, DamageSource source, float amount) {
        if (this.level().isClientSide || this.getAttackState() == STATE_DYING) {
            return false;
        }
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        if (this.isDormant()) {
            this.wakeUp(attacker);
            return false;
        }
        int h = part.hand;
        Vec3 from = source.getSourcePosition();
        if (from != null && this.hands[h] != null) {
            Vec3 away = this.hands[h].subtract(from).multiply(1.0D, 0.0D, 1.0D);
            away = away.lengthSqr() > 1.0E-4D ? away.normalize() : forward();
            this.hands[h] = this.hands[h].add(away.scale(1.4D)).add(0.0D, 0.4D, 0.0D);
        }
        if (this.slamTimers[h] >= 0 && this.slamTimers[h] <= SLAM_TRACK + SLAM_HOLD) {
            this.slamTimers[h] = -1; // the slam is broken off
        }
        this.playSound(SoundEvents.SKELETON_HURT, 1.2F, 0.6F + this.random.nextFloat() * 0.2F);
        if (this.level() instanceof ServerLevel level) {
            Vec3 at = this.hands[h];
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.3D, 0.3D, 0.3D, 0.2D);
        }
        if (attacker instanceof ServerPlayer player && this.handMessageCooldown <= 0) {
            player.displayClientMessage(Component.translatable("message.otherside.nightmare_hand"), true);
            this.handMessageCooldown = 80;
        }
        if (attacker instanceof Player player && isValidVictim(player) && this.getTarget() == null) {
            this.setTarget(player);
        }
        return true;
    }

    // ---------------------------------------------------------------------
    // Damage: only the skull, projectiles at half
    // ---------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        int state = this.getAttackState();
        if (state == STATE_DYING) {
            return false;
        }
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        if (state == STATE_DORMANT || state == STATE_WAKING) {
            this.wakeUp(attacker);
            return false; // still waking up
        }
        if (state == STATE_RETURNING && attacker instanceof Player) {
            this.setState(STATE_HOVER);
            this.ticksSinceHit = 0;
        }
        if (attacker instanceof Player player && isValidVictim(player) && this.getTarget() == null) {
            this.setTarget(player);
        }
        if (source.getDirectEntity() instanceof Projectile) {
            amount *= PROJECTILE_FACTOR;
        }
        return super.hurt(source, amount);
    }

    boolean isValidVictim(LivingEntity entity) {
        if (entity == this || !entity.isAlive() || entity instanceof BoneNightmareEntity) {
            return false;
        }
        return !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    private static void launch(LivingEntity victim, double x, double y, double z) {
        victim.setDeltaMovement(victim.getDeltaMovement().add(x, y, z));
        victim.hurtMarked = true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    // ---------------------------------------------------------------------
    // Death: the hands crumble, the skull sinks and shatters
    // ---------------------------------------------------------------------

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (this.dead && !this.level().isClientSide) {
            this.setState(STATE_DYING);
            for (ConjuredBlockEntity block : this.conjured) {
                if (block.isAlive() && !block.isLaunched()) {
                    block.drop();
                }
            }
            this.conjured.clear();
            this.entityData.set(FISTS, (byte) 0);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.hands[LEFT] == null) {
            this.hands[LEFT] = this.position();
            this.hands[RIGHT] = this.position();
        }
        // The skull sinks toward the floor, the hands fall and lie still
        double floor = groundY(this.position(), 20);
        if (this.getY() > floor + 0.1D) {
            this.setPos(this.getX(), Math.max(floor, this.getY() - 0.12D), this.getZ());
        }
        for (int h = 0; h < 2; h++) {
            Vec3 hand = this.hands[h];
            this.handGoals[h] = new Vec3(hand.x, groundY(hand, 20) + 0.25D, hand.z);
            this.handSpeeds[h] = 0.4D;
        }
        moveHands();
        syncHands();
        BlockParticleOption bone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());
        if (this.deathTime % 2 == 0) {
            level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.6D, this.getZ(), 4, 0.5D, 0.4D, 0.5D, 0.04D);
            for (Vec3 hand : this.hands) {
                level.sendParticles(bone, hand.x, hand.y, hand.z, 3, 0.3D, 0.2D, 0.3D, 0.05D);
            }
        }
        if (this.deathTime % 12 == 0) {
            this.playSound(SoundEvents.SKELETON_HURT, 1.5F, 0.4F + this.random.nextFloat() * 0.3F);
        }
        if (this.deathTime >= DEATH_TICKS && !this.isRemoved()) {
            level.sendParticles(bone, this.getX(), this.getY() + 0.6D, this.getZ(), 80, 0.8D, 0.6D, 0.8D, 0.2D);
            level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.6D, this.getZ(), 40, 0.6D, 0.6D, 0.6D, 0.08D);
            for (Vec3 hand : this.hands) {
                level.sendParticles(bone, hand.x, hand.y, hand.z, 40, 0.5D, 0.3D, 0.5D, 0.15D);
            }
            this.playSound(SoundEvents.SKELETON_HORSE_DEATH, 2.5F, 0.4F);
            this.playSound(SoundEvents.BONE_BLOCK_BREAK, 2.0F, 0.5F);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        this.spawnAtLocation(new ItemStack(Items.BONE, 8 + this.random.nextInt(9)));
        this.spawnAtLocation(new ItemStack(Items.BONE_BLOCK, 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(2)));
        this.spawnAtLocation(new ItemStack(Items.EMERALD, 4 + this.random.nextInt(5)));
        this.spawnAtLocation(new ItemStack(Items.SKELETON_SKULL));
        this.spawnAtLocation(new ItemStack(com.marco.otherside.OtherSide.DRUID_NECKLACE.get()));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isDormant() ? null : SoundEvents.SKELETON_HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SKELETON_HORSE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_HORSE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.55F;
    }

    // ---------------------------------------------------------------------
    // Persistence & boss bar
    // ---------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dormant", this.isDormant());
        tag.putBoolean("Enraged", this.isEnraged());
        tag.putInt("TicksSinceHit", this.ticksSinceHit);
        if (this.homePos != null) {
            tag.put("HomePos", NbtUtils.writeBlockPos(this.homePos));
            tag.putFloat("HomeYaw", this.homeYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Dormant") && !tag.getBoolean("Dormant")) {
            this.entityData.set(STATE, STATE_HOVER);
            this.bossEvent.setVisible(true);
        }
        if (tag.getBoolean("Enraged")) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        }
        this.ticksSinceHit = tag.getInt("TicksSinceHit");
        NbtUtils.readBlockPos(tag, "HomePos").ifPresent(pos -> this.homePos = pos);
        this.homeYaw = tag.contains("HomeYaw") ? tag.getFloat("HomeYaw") : this.getYRot();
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

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
