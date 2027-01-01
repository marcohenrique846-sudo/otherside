package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SandSealBlock;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * The guardian of the great pyramid, the mod's first boss. (1.98.0: redone from Marco's sheet: a horned and winged guardian
 * with a khopesh, modelled in Blockbench, {@code tools/dune_guardian}, and a fight of its own to match.)
 * <p>
 * On her feet she comes after her target with three blows of the khopesh, the third throwing a crescent of light, and
 * sweeps the floor with her tail; she rises like a falcon and dives on a marked spot (missing leaves her open), throws her
 * golden feathers, raises obelisks and calls servants out of the sand. At half her life she burns: her ray follows whoever
 * she looks at, the sand is drawn in round her, and she holds up the sun itself, which only what stands (the pillars, her
 * own obelisks) can hide one from. That spends her.
 * <p>
 * The ticks of the blows are those of her animations ({@code tools/dune_guardian/motion.js}): change both together.
 */
public class DuneGuardianEntity extends Monster {

    // What she is doing (synced: the client poses her by it)
    public static final int STATE_IDLE = 0;
    public static final int STATE_AWAKEN = 1;
    public static final int STATE_COMBO_1 = 2;
    public static final int STATE_COMBO_2 = 3;
    public static final int STATE_COMBO_3 = 4;
    public static final int STATE_TAIL = 5;
    public static final int STATE_RISE = 6;
    public static final int STATE_DIVE = 7;
    public static final int STATE_LAND = 8;
    public static final int STATE_FEATHERS = 9;
    public static final int STATE_OBELISKS = 10;
    public static final int STATE_SUMMON = 11;
    public static final int STATE_VORTEX = 12;
    public static final int STATE_RAY = 13;
    public static final int STATE_SUN = 14;
    public static final int STATE_STUNNED = 15;
    public static final int STATE_ENRAGE = 16;
    /** 1.99.0: asleep on her throne, until someone walks into the hall; and coming down from it. */
    public static final int STATE_THRONE = 17;
    public static final int STATE_DESCEND = 18;

    /** A pixel of her model, in blocks: as tall as a player (1.84 to the top of her hair), her horns over that. */
    public static final float PIXEL = 0.0215F;
    /** How high over her feet she holds the sun. */
    public static final double SUN_HEIGHT = 4.6D;
    /** Coming down: her eyes open; she steps out of the throne; she leaps, and lands; the blade's salute; the roar. */
    public static final int DESCEND_EYES = 12;
    public static final int DESCEND_STEP = 38;
    public static final int DESCEND_STAND = 56;
    public static final int DESCEND_LEAP = 72;
    public static final int DESCEND_FALL = 96;
    public static final int DESCEND_ROAR = 132;
    public static final int DESCEND_LENGTH = 150;
    /** How far from her throne one may stand before she wakes. */
    private static final double THRONE_REACH = 30.0D;

    public static final int AWAKEN_LENGTH = 100;
    /** The tick of her awakening at which her wings burst open. */
    public static final int AWAKEN_BURST = 50;
    /** Her rage plays the awakening from this tick of it. */
    public static final int ENRAGE_FROM = 28;
    public static final int COMBO_1_HIT = 10;
    public static final int COMBO_2_HIT = 8;
    public static final int COMBO_3_HIT = 17;
    public static final int TAIL_HIT = 12;
    public static final int RISE_TICKS = 18;
    /** From when the mark no longer follows, and when she falls on it. */
    public static final int RISE_LOCK = 38;
    public static final int RISE_LENGTH = 46;
    public static final int LAND_LENGTH = 28;
    public static final int FEATHERS_OUT = 14;
    public static final int OBELISK_PLANT = 13;
    public static final int VORTEX_LENGTH = 64;
    public static final int RAY_AIM = 22;
    public static final int RAY_LENGTH = 100;
    public static final int SUN_JUDGEMENT = 92;
    public static final int SUN_LENGTH = 116;
    public static final int STUN_LENGTH = 60;
    public static final int DEATH_DURATION = 80;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(DuneGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(DuneGuardianEntity.class, EntityDataSerializers.BOOLEAN);
    /** Where her ray falls. */
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(DuneGuardianEntity.class, EntityDataSerializers.VECTOR3);

    public static final String MINION_TAG = "otherside_sand_servant";
    private static final int MAX_MINIONS = 6;
    /** She stays within this of her altar (the great hall's corners are 36 blocks off). */
    private static final double LEASH_RADIUS = 38.0D;
    /** How far from the altar the vault's seals may be. */
    private static final int VAULT_REACH = 46;
    private static final ParticleOptions SAND = SandworkEntity.SAND;
    private static final ParticleOptions SAND_DUST = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
    private static final int SUN_COOLDOWN = 620;

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10
    ).setDarkenScreen(true);

    @Nullable
    private BlockPos homePos;
    /** The throne she sits on, and which way it faces. */
    @Nullable
    private BlockPos throne;
    private float throneYaw;
    private Vec3 leapFrom = Vec3.ZERO;
    private int stateTicks;
    private int attackCooldown = 20;
    private int summonCooldown = 300;
    private int sunCooldown;
    private int lastAttack;
    private int noTargetTicks;
    private Vec3 mark = Vec3.ZERO;
    private double floor;
    @Nullable
    private SandworkEntity markShown;
    private final Set<Integer> hitThisAttack = new HashSet<>();

    // Client-side: when what she is doing began, and what she did before (to ease one pose into the other)
    private int clientStateStart;
    private int clientPreviousState;
    private float clientPreviousAge;

    public DuneGuardianEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 400;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.STEP_HEIGHT, 1.5D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_IDLE);
        builder.define(ENRAGED, false);
        builder.define(AIM, new Vector3f());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PursueGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Husk.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // --- What she is doing

    public int getAttackState() {
        return this.entityData.get(STATE);
    }

    public boolean isEnraged() {
        return this.entityData.get(ENRAGED);
    }

    public boolean isIdle() {
        return this.getAttackState() == STATE_IDLE;
    }

    /** Where her ray falls. */
    public Vec3 getAim() {
        return new Vec3(this.entityData.get(AIM));
    }

    /** The same, smoothly (client). */
    public Vec3 shownAim(float partial) {
        return this.aimBefore.lerp(this.aimNow, partial);
    }

    private Vec3 aimBefore = Vec3.ZERO;
    private Vec3 aimNow = Vec3.ZERO;

    /** Whether she is off the ground by her own wings. */
    public boolean isAloft() {
        int s = this.getAttackState();
        return s == STATE_RISE || s == STATE_DIVE || s == STATE_VORTEX || s == STATE_RAY || s == STATE_SUN;
    }

    /** Client-side: ticks (with partial tick) since she began what she is doing. */
    public float getStateAge(float ageInTicks) {
        return Math.max(0.0F, ageInTicks - this.clientStateStart);
    }

    /** Client-side: what she did before, and how far into it she was. */
    public int getPreviousState() {
        return this.clientPreviousState;
    }

    public float getPreviousAge() {
        return this.clientPreviousAge;
    }

    public void setHomePos(BlockPos pos) {
        this.homePos = pos.immutable();
    }

    /** She wakes on her altar (nothing can hurt her until she has). */
    public void awaken() {
        this.setState(STATE_AWAKEN);
    }

    private void setState(int state) {
        if (this.markShown != null && state != STATE_DIVE) {
            this.markShown.discard();
            this.markShown = null;
        }
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
        this.hitThisAttack.clear();
        this.setNoGravity(this.isAloft() || state == STATE_THRONE || state == STATE_DESCEND);
        this.bossEvent.setVisible(state != STATE_THRONE);
    }

    /** She sits down on the throne at {@code pos}, looking {@code yaw}; {@code home}: the block under the middle of her hall. */
    public void sit(BlockPos pos, float yaw, BlockPos home) {
        this.throne = pos.immutable();
        this.throneYaw = yaw;
        this.homePos = home.immutable();
        this.entityData.set(ENRAGED, false);
        this.setHealth(this.getMaxHealth());
        this.setTarget(null);
        this.setState(STATE_THRONE);
        this.pinToThrone();
    }

    private void pinToThrone() {
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        if (this.throne != null) {
            this.setPos(this.throne.getX() + 0.5D, this.throne.getY(), this.throne.getZ() + 0.5D);
        }
        this.turnTo(this.throneYaw);
    }

    private void turnTo(float yaw) {
        this.setYRot(yaw);
        this.setXRot(0.0F);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    public boolean isSeated() {
        return this.getAttackState() == STATE_THRONE;
    }

    @Nullable
    public BlockPos getHomePos() {
        return this.homePos;
    }

    @Nullable
    public BlockPos getThrone() {
        return this.throne;
    }

    /** She opens her eyes, rises and comes down into the hall. */
    public void rouse() {
        if (this.isSeated()) {
            this.setState(STATE_DESCEND);
        }
    }

    /** (for the demo, which keeps her still: her bar as it would be) */
    public void showLife(boolean burning) {
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setColor(burning ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }

    private Vec3 seat() {
        return this.throne == null ? this.position() : Vec3.atBottomCenterOf(this.throne);
    }

    /** Where she lands when she leaps from her throne. */
    private Vec3 landing(ServerLevel level) {
        Vec3 way = Vec3.directionFromRotation(0.0F, this.throneYaw);
        Vec3 to = this.homePos != null ? Vec3.atBottomCenterOf(this.homePos.above()) : this.seat().add(way.scale(8.0D));
        return to.distanceToSqr(this.seat()) < 9.0D ? this.seat().add(way.scale(3.0D)) : to;
    }

    private void tickThrone(ServerLevel level) {
        this.pinToThrone();
        this.stateTicks++;
        if (this.stateTicks % 170 == 20) {
            this.say(OtherSide.DUNE_SLEEP.get(), 1.0F, 1.0F);
        }
        if (this.stateTicks % 10 != 0) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, this.throneYaw);
        for (Player player : level.players()) {
            Vec3 to = player.position().subtract(this.position());
            if (!player.isSpectator() && player.isAlive() && to.length() < THRONE_REACH && Math.abs(to.y) < 8.0D && to.dot(look) > -2.0D && this.hasLineOfSight(player)) {
                this.rouse();
                return;
            }
        }
    }

    private void tickDescend(ServerLevel level, int t) {
        this.fallDistance = 0.0F;
        Vec3 look = Vec3.directionFromRotation(0.0F, this.throneYaw);
        Vec3 stand = this.seat().add(look.scale(1.15D));
        if (t < DESCEND_LEAP) {
            this.setDeltaMovement(Vec3.ZERO);
            Vec3 at = this.seat().lerp(stand, Mth.smoothstep(Mth.clamp((t - DESCEND_STEP) / (double) (DESCEND_STAND - DESCEND_STEP), 0.0D, 1.0D)));
            this.setPos(at.x, at.y, at.z);
            this.turnTo(this.throneYaw);
            this.leapFrom = at;
        }
        switch (t) {
            case 2 -> this.say(OtherSide.DUNE_STIR.get(), 2.0F, 1.0F);
            case 8, 20 -> this.say(OtherSide.DUNE_SAND.get(), 1.6F, 0.9F);
            case DESCEND_EYES -> this.say(OtherSide.DUNE_AMBIENT.get(), 1.6F, 0.85F);
            case 30 -> this.say(OtherSide.DUNE_AWAKEN.get(), 3.0F, 1.0F);
            case DESCEND_STEP + 2, DESCEND_STAND -> {
                this.say(OtherSide.DUNE_STEP.get(), 1.4F, 0.85F);
                this.say(OtherSide.DUNE_CLINK.get(), 1.4F, 0.9F);
                this.say(OtherSide.DUNE_SAND.get(), 1.6F, 1.0F);
            }
            case 52, 76, 88 -> this.say(OtherSide.DUNE_FLAP.get(), 2.0F, t == 52 ? 0.8F : 1.0F);
            case DESCEND_LEAP -> {
                this.crash(level, this.position(), 0.8F);
                this.say(OtherSide.DUNE_DIVE.get(), 2.0F, 1.1F);
            }
            case 90 -> this.say(OtherSide.DUNE_FALL.get(), 2.0F, 1.0F);
            case 122 -> {
                this.say(OtherSide.DUNE_SWING.get(), 1.6F, 0.9F);
                this.say(OtherSide.DUNE_RING.get(), 1.6F, 1.1F);
            }
            default -> {
            }
        }
        if (t < DESCEND_LEAP && t % 3 == 0) {
            // the sand of centuries runs off her
            level.sendParticles(SAND_DUST, this.getX(), this.getY() + 1.3D, this.getZ(), t < DESCEND_STEP ? 3 : 7, 0.35D, 0.4D, 0.35D, 0.0D);
        }
        if (t >= DESCEND_LEAP && t <= DESCEND_FALL) {
            Vec3 to = this.landing(level);
            double k = (t - DESCEND_LEAP) / (double) (DESCEND_FALL - DESCEND_LEAP);
            // up quickly, hanging a moment, down like a stone
            double along = Mth.lerp(0.5D, k, Mth.smoothstep(k));
            double arc = k < 0.5D ? 1.0D - (1.0D - 2.0D * k) * (1.0D - 2.0D * k) : 1.0D - Math.pow(2.0D * k - 1.0D, 3.0D);
            double high = Math.min(5.5D, Math.max(1.0D, this.headroom(this.leapFrom) - 2.6D));
            this.setDeltaMovement(Vec3.ZERO);
            this.setPos(Mth.lerp(along, this.leapFrom.x, to.x), Mth.lerp(k * k, this.leapFrom.y, to.y) + arc * high, Mth.lerp(along, this.leapFrom.z, to.z));
            level.sendParticles(SAND, this.getX(), this.getY() + 0.8D, this.getZ(), 5, 0.3D, 0.4D, 0.3D, 0.04D);
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 2, 0.3D, 0.5D, 0.3D, 0.02D);
            if (t == DESCEND_FALL) {
                this.floor = this.getY();
                this.crash(level, this.position(), 1.8F);
                level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.4D, this.getZ(), 3, 0.8D, 0.2D, 0.8D, 0.0D);
                this.put(SandworkEntity.Kind.WAVE, this.position(), 10.0F, 0, 60, 0.0F);
            }
        }
        if (t > DESCEND_FALL) {
            this.setNoGravity(false);
            this.still();
            Player near = level.getNearestPlayer(this, 40.0D);
            if (near != null) {
                this.face(near.position(), 5.0F);
            }
        }
        if (t == DESCEND_ROAR) {
            this.burst(level, 9.0D, 0.0F);
        }
        if (t >= DESCEND_LENGTH) {
            this.setState(STATE_IDLE);
            this.attackCooldown = 14;
        }
    }

    /** For the tests and the demos: she does this now. */
    public void forceState(int state, @Nullable LivingEntity target) {
        if (target != null) {
            this.setTarget(target);
        }
        if (state == STATE_ENRAGE || state == STATE_RAY || state == STATE_SUN) {
            this.entityData.set(ENRAGED, true);
        }
        this.floor = this.getY();
        this.setState(state);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && this.level().isClientSide) {
            this.clientPreviousAge = this.tickCount - this.clientStateStart;
            this.clientPreviousState = this.clientShownState;
            this.clientShownState = this.getAttackState();
            this.clientStateStart = this.tickCount;
        }
    }

    private int clientShownState;

    // --- Her mind (server)

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        int state = this.getAttackState();
        if (state == STATE_THRONE) {
            this.tickThrone(level);
            return;
        }
        this.bossEvent.setProgress(state == STATE_AWAKEN ? Mth.clamp(this.stateTicks / 70.0F, 0.0F, 1.0F) : this.getHealth() / this.getMaxHealth());

        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }
        if (this.sunCooldown > 0) {
            this.sunCooldown--;
        }
        if (this.onGround()) {
            this.floor = this.getY();
        }

        // half her life gone, she burns
        if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && (state == STATE_IDLE || state == STATE_STUNNED)) {
            this.setState(STATE_ENRAGE);
            state = STATE_ENRAGE;
        }

        this.handleLeash(level);

        LivingEntity target = this.getTarget();
        boolean hasTarget = target != null && target.isAlive();
        this.setAggressive(hasTarget);
        if (!hasTarget) {
            this.noTargetTicks++;
            // she heals slowly when nobody fights her
            if (this.noTargetTicks > 200 && this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(2.0F);
            }
            // nobody left in her hall: back to her throne, to sleep
            if (this.throne != null && this.noTargetTicks > 500 && state == STATE_IDLE && level.getNearestPlayer(this, 44.0D) == null) {
                this.noTargetTicks = 0;
                level.sendParticles(SAND, this.getX(), this.getY() + 1.0D, this.getZ(), 80, 0.6D, 0.9D, 0.6D, 0.2D);
                var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) {
                    speed.setBaseValue(0.29D);
                }
                this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
                this.sit(this.throne, this.throneYaw, this.homePos == null ? this.throne.below() : this.homePos);
                return;
            }
        } else {
            this.noTargetTicks = 0;
        }

        if (state != STATE_IDLE) {
            this.stateTicks++;
            this.getNavigation().stop();
            this.tickState(level, state, hasTarget ? target : null);
            return;
        }
        if (!hasTarget) {
            return;
        }
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            // someone right in front of her does not wait for long
            if (this.attackCooldown > 12 || this.distanceTo(target) > 3.0F || !this.hasLineOfSight(target)) {
                return;
            }
        }
        this.chooseAttack(target);
    }

    private void chooseAttack(LivingEntity target) {
        double far = Math.sqrt(target.position().subtract(this.position()).horizontalDistanceSqr());
        double above = target.getY() - this.getY();
        boolean unreachable = above > 3.0D || this.getNavigation().createPath(target, 1) == null;
        boolean enraged = this.isEnraged();
        boolean room = this.headroom(this.position()) > 6.0D;
        float roll = this.random.nextFloat();

        int next;
        if (enraged && this.sunCooldown <= 0 && room && this.homePos != null) {
            next = STATE_SUN;
        } else if (this.summonCooldown <= 0 && this.countMinions() < 3 && roll < 0.35F) {
            next = STATE_SUMMON;
        } else if (unreachable || far > 14.0D) {
            next = roll < 0.4F && room ? STATE_RISE : roll < 0.6F && enraged && room ? STATE_RAY : roll < 0.8F ? STATE_FEATHERS : STATE_OBELISKS;
        } else if (far < 4.2D) {
            next = roll < 0.62F ? STATE_COMBO_1 : roll < 0.84F ? STATE_TAIL : room ? STATE_RISE : STATE_OBELISKS;
        } else {
            next = roll < 0.22F ? STATE_FEATHERS : roll < 0.42F ? STATE_OBELISKS : roll < 0.64F && room ? STATE_RISE
                    : enraged && room ? (roll < 0.82F ? STATE_RAY : STATE_VORTEX) : roll < 0.8F ? STATE_FEATHERS : -1;
        }
        if (next < 0 || next == this.lastAttack && next != STATE_COMBO_1) {
            // on her feet, then: a little nearer first
            this.attackCooldown = 14;
            this.lastAttack = -1;
            return;
        }
        this.lastAttack = next;
        this.setState(next);
        this.attackCooldown = enraged ? 26 : 44;
    }

    private void tickState(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_AWAKEN -> this.tickAwaken(level, t);
            case STATE_DESCEND -> this.tickDescend(level, t);
            case STATE_COMBO_1, STATE_COMBO_2, STATE_COMBO_3 -> this.tickCombo(level, state, t, target);
            case STATE_TAIL -> this.tickTail(level, t, target);
            case STATE_RISE -> this.tickRise(level, t, target);
            case STATE_DIVE -> this.tickDive(level, t);
            case STATE_LAND -> this.tickLand(level, t);
            case STATE_FEATHERS -> this.tickFeathers(level, t, target);
            case STATE_OBELISKS -> this.tickObelisks(level, t, target);
            case STATE_SUMMON -> this.tickSummon(level, t, target);
            case STATE_VORTEX -> this.tickVortex(level, t);
            case STATE_RAY -> this.tickRay(level, t, target);
            case STATE_SUN -> this.tickSun(level, t);
            case STATE_STUNNED -> {
                if (t == 30) {
                    this.say(OtherSide.DUNE_AMBIENT.get(), 1.6F, 1.15F);
                } else if (t == STUN_LENGTH - 8) {
                    this.say(OtherSide.DUNE_CLINK.get(), 1.4F, 0.9F);
                }
                if (t >= STUN_LENGTH) {
                    this.setState(STATE_IDLE);
                }
            }
            case STATE_ENRAGE -> this.tickEnrage(level, t);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Helpers

    /** (1.104.0: never twice at quite the same pitch. The volumes are those tools/dune_1104_sounds.py reckons with.) */
    private void say(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), sound, this.getSoundSource(), volume, pitch * (0.95F + 0.1F * this.random.nextFloat()));
    }

    /** Turns to face {@code at}, by at most {@code speed} degrees. */
    private void face(@Nullable Vec3 at, float speed) {
        if (at == null) {
            return;
        }
        double dx = at.x - this.getX();
        double dz = at.z - this.getZ();
        if (dx * dx + dz * dz > 0.05D) {
            float yaw = Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F, speed);
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }
    }

    private void face(@Nullable LivingEntity target, float speed) {
        if (target != null) {
            this.face(target.position(), speed);
            this.getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
    }

    private Vec3 ahead() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    private float hurts(float calm, float enraged) {
        return this.isEnraged() ? enraged : calm;
    }

    private SandworkEntity put(SandworkEntity.Kind kind, Vec3 at, float size, int warm, int life, float damage) {
        SandworkEntity made = SandworkEntity.of(this, kind, at, size, warm, life, damage);
        this.level().addFreshEntity(made);
        return made;
    }

    /** Free height over {@code at} (up to 14). */
    private double headroom(Vec3 at) {
        Vec3 from = at.add(0.0D, 1.0D, 0.0D);
        HitResult hit = this.level().clip(new ClipContext(from, from.add(0.0D, 14.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? 14.0D : hit.getLocation().y - at.y;
    }

    private Vec3 onGround(ServerLevel level, double x, double z) {
        return new Vec3(x, this.findGroundY(level, x, this.floor, z), z);
    }

    /** Drifts toward {@code to}, easing in. */
    private void drift(Vec3 to, double most) {
        Vec3 way = to.subtract(this.position()).scale(0.16D);
        if (way.lengthSqr() > most * most) {
            way = way.normalize().scale(most);
        }
        this.setDeltaMovement(this.getDeltaMovement().scale(0.5D).add(way.scale(0.5D)));
        this.hasImpulse = true;
    }

    private void still() {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.5D, 1.0D, 0.5D));
    }

    // --- She wakes; she burns

    private void tickAwaken(ServerLevel level, int t) {
        this.still();
        Player near = level.getNearestPlayer(this, 40.0D);
        if (t > 22 && near != null) {
            this.face(near.position(), 4.0F);
        }
        if (t == 1) {
            this.say(OtherSide.DUNE_AWAKEN.get(), 3.0F, 1.0F);
        }
        if (t < AWAKEN_BURST && t % 11 == 5) {
            this.say(OtherSide.DUNE_SAND.get(), 1.6F, 0.8F + t * 0.008F);
        }
        if (t < AWAKEN_BURST && t % 2 == 0) {
            // the sand is drawn to her
            for (int i = 0; i < 8; i++) {
                double a = t * 0.22D + i * Math.PI / 4.0D;
                double far = 6.5D * (1.0D - t / (double) AWAKEN_BURST) + 1.0D;
                level.sendParticles(SAND_DUST, this.getX() + Math.cos(a) * far, this.getY() + 0.3D + t * 0.05D, this.getZ() + Math.sin(a) * far, 1, 0.1D, 0.1D, 0.1D, 0.0D);
            }
        }
        if (t == AWAKEN_BURST) {
            this.burst(level, 9.0D, 0.0F);
        }
        if (t >= AWAKEN_LENGTH) {
            this.setState(STATE_IDLE);
            this.attackCooldown = 10;
        }
    }

    /** Her wings burst open: whoever is near is thrown back (and hurt by {@code damage}). */
    private void burst(ServerLevel level, double reach, float damage) {
        this.say(OtherSide.DUNE_ROAR.get(), 3.0F, this.isEnraged() ? 0.85F : 1.0F);
        this.say(OtherSide.DUNE_CRY.get(), 3.0F, this.isEnraged() ? 0.9F : 1.0F);
        this.say(OtherSide.DUNE_GUST.get(), 2.4F, 1.0F);
        level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1.2D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(SAND, this.getX(), this.getY() + 1.0D, this.getZ(), 140, 0.9D, 0.9D, 0.9D, 0.5D);
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.2D, this.getZ(), 40, 0.6D, 1.0D, 0.6D, 0.25D);
        this.put(SandworkEntity.Kind.WAVE, this.position(), (float) reach, 0, 60, 0.0F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 4.0D, reach), this::canHarm)) {
            Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(1.5D);
            if (damage > 0.0F) {
                victim.hurt(this.damageSources().mobAttack(this), damage);
            }
            launch(victim, push.x, 0.5D, push.z);
        }
    }

    private void tickEnrage(ServerLevel level, int t) {
        this.still();
        if (t == 1) {
            this.say(OtherSide.DUNE_ENRAGE.get(), 3.0F, 1.0F);
            this.say(OtherSide.DUNE_GLOW.get(), 2.4F, 0.8F);
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.guardian_enraged"), true);
            }
        }
        if (t == AWAKEN_BURST - ENRAGE_FROM) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(0.33D);
            }
            this.burst(level, 11.0D, 6.0F);
            this.say(OtherSide.DUNE_RAY.get(), 2.4F, 0.9F);
            this.say(OtherSide.DUNE_BURN.get(), 2.0F, 0.9F);
            level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.1D, this.getZ(), 90, 0.5D, 0.7D, 0.5D, 0.3D);
            this.sunCooldown = 100;
            this.summonCooldown = 0;
        }
        if (t >= AWAKEN_LENGTH - ENRAGE_FROM) {
            this.setState(STATE_IDLE);
            this.attackCooldown = 10;
        }
    }

    // --- The khopesh

    private void tickCombo(ServerLevel level, int state, int t, @Nullable LivingEntity target) {
        int hit = state == STATE_COMBO_1 ? COMBO_1_HIT : state == STATE_COMBO_2 ? COMBO_2_HIT : COMBO_3_HIT;
        if (t < hit - 2) {
            this.face(target, state == STATE_COMBO_1 ? 24.0F : 16.0F);
        }
        double far = target == null ? 0.0D : this.distanceTo(target);
        if (t >= hit - 6 && t < hit && far > 1.9D && far < 11.0D) {
            // into the blow
            double push = state == STATE_COMBO_3 ? 0.62D : 0.5D;
            Vec3 way = this.ahead().scale(Math.min(push, (far - 1.6D) * 0.3D));
            this.setDeltaMovement(way.x, this.getDeltaMovement().y, way.z);
            this.hasImpulse = true;
        } else {
            this.still();
        }
        if (state == STATE_COMBO_3 && t == hit - 11 && this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.46D, 0.0D));
            this.say(OtherSide.DUNE_FLAP.get(), 1.2F, 1.1F);
        }
        if (t == hit - 6 && (state == STATE_COMBO_3 || this.random.nextInt(3) == 0)) {
            this.say(OtherSide.DUNE_EFFORT.get(), 1.6F, state == STATE_COMBO_3 ? 0.95F : 1.1F);
        }
        if (t == hit - 3) {
            this.say(OtherSide.DUNE_SWING.get(), 1.6F, state == STATE_COMBO_1 ? 0.95F : state == STATE_COMBO_2 ? 1.1F : 0.8F);
        }
        if (t == hit - 1) {
            this.say(OtherSide.DUNE_EDGE.get(), 1.6F, state == STATE_COMBO_1 ? 1.0F : state == STATE_COMBO_2 ? 1.15F : 0.85F);
        }
        if (t == hit) {
            float damage = state == STATE_COMBO_3 ? this.hurts(13.0F, 17.0F) : this.hurts(9.0F, 12.0F);
            this.slash(level, state == STATE_COMBO_3 ? 3.5D : 3.7D, state == STATE_COMBO_3 ? 0.45D : 0.1D, damage, state == STATE_COMBO_3);
            if (state == STATE_COMBO_3) {
                this.crash(level, this.position().add(this.ahead().scale(1.9D)), 1.0F);
                int half = this.isEnraged() ? 1 : 0;
                for (int i = -half; i <= half; i++) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, this.getYRot() + i * 26.0F);
                    this.put(SandworkEntity.Kind.CRESCENT, this.position().add(way.scale(1.5D)).add(0.0D, 0.1D, 0.0D), 1.5F, 0, 26, this.hurts(9.0F, 12.0F)).flying(way.scale(0.95D));
                }
                this.say(OtherSide.DUNE_CRESCENT.get(), 1.6F, 1.0F);
            }
        }
        // one blow runs into the next while there is someone to strike
        if (state == STATE_COMBO_1 && t >= 14 && far < 9.0D && target != null) {
            this.setState(STATE_COMBO_2);
        } else if (state == STATE_COMBO_2 && t >= 13 && far < 12.0D && target != null) {
            this.setState(STATE_COMBO_3);
        } else if (t >= (state == STATE_COMBO_3 ? 32 : state == STATE_COMBO_2 ? 18 : 20)) {
            this.setState(STATE_IDLE);
        }
    }

    /** What the blade cuts: everyone before her, wider than {@code narrow} (a cosine). */
    private void slash(ServerLevel level, double reach, double narrow, float damage, boolean heavy) {
        Vec3 ahead = this.ahead();
        boolean cut = false;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 1.5D, reach), this::canHarm)) {
            Vec3 to = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            double far = to.length() - victim.getBbWidth() * 0.5D;
            if (far > reach || far > 1.0D && to.normalize().dot(ahead) < narrow || !this.hitThisAttack.add(victim.getId())) {
                continue;
            }
            if (victim.hurt(this.damageSources().mobAttack(this), damage)) {
                cut = true;
                launch(victim, ahead.x * (heavy ? 0.9D : 0.35D), heavy ? 0.45D : 0.15D, ahead.z * (heavy ? 0.9D : 0.35D));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, victim.getX(), victim.getY(0.6D), victim.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 10, 0.2D, 0.3D, 0.2D, 0.3D);
            }
        }
        if (cut) {
            this.say(OtherSide.DUNE_CUT.get(), 1.4F, heavy ? 0.85F : 1.0F);
            this.say(OtherSide.DUNE_BLOW.get(), 1.4F, heavy ? 0.85F : 1.05F);
        }
    }

    /** Something heavy comes down there. */
    private void crash(ServerLevel level, Vec3 at, float size) {
        // (size is heard in the pitch and in what plays along, not in a louder file)
        level.playSound(null, at.x, at.y, at.z, size >= 1.5F ? OtherSide.DUNE_QUAKE.get() : OtherSide.DUNE_SLAM.get(), this.getSoundSource(), size >= 1.5F ? 2.4F : 1.4F,
                (1.25F - 0.2F * size) * (0.95F + 0.1F * this.random.nextFloat()));
        level.playSound(null, at.x, at.y, at.z, OtherSide.DUNE_SAND.get(), this.getSoundSource(), 1.6F, 1.1F - 0.15F * size);
        BlockState under = level.getBlockState(BlockPos.containing(at.x, at.y - 0.3D, at.z));
        ParticleOptions dust = under.isAir() ? SAND : new BlockParticleOption(ParticleTypes.BLOCK, under);
        level.sendParticles(dust, at.x, at.y + 0.2D, at.z, (int) (60 * size), 0.9D * size, 0.2D, 0.9D * size, 0.3D);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.2D, at.z, (int) (8 * size), 0.8D * size, 0.1D, 0.8D * size, 0.02D);
    }

    private void tickTail(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.still();
        if (t < 8) {
            this.face(target, 12.0F);
        }
        if (t == 8) {
            this.say(OtherSide.DUNE_SWING.get(), 1.6F, 0.65F);
            this.say(OtherSide.DUNE_EFFORT.get(), 1.6F, 0.9F);
        }
        if (t == TAIL_HIT) {
            this.say(OtherSide.DUNE_GUST.get(), 1.6F, 1.25F);
            this.say(OtherSide.DUNE_SAND.get(), 1.6F, 1.2F);
        }
        if (t >= TAIL_HIT && t <= TAIL_HIT + 5) {
            double reach = 4.0D;
            double a0 = (t - TAIL_HIT) / 6.0D * Math.PI * 2.0D;
            for (int i = 0; i < 8; i++) {
                double a = a0 + i * Math.PI / 24.0D;
                level.sendParticles(SAND, this.getX() + Math.cos(a) * 3.2D, this.getY() + 0.2D, this.getZ() + Math.sin(a) * 3.2D, 4, 0.3D, 0.1D, 0.3D, 0.2D);
            }
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 0.5D, reach), this::canHarm)) {
                Vec3 out = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                // it passes low: a jump clears it
                if (out.length() < reach && victim.getY() - this.getY() < 0.55D && this.hitThisAttack.add(victim.getId())
                        && victim.hurt(this.damageSources().mobAttack(this), this.hurts(10.0F, 13.0F))) {
                    out = out.normalize();
                    launch(victim, out.x * 1.15D, 0.5D, out.z * 1.15D);
                    this.say(OtherSide.DUNE_BLOW.get(), 1.4F, 0.7F);
                }
            }
        }
        if (t >= 32) {
            this.setState(STATE_IDLE);
        }
    }

    // --- The falcon

    private void tickRise(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            this.floor = this.getY();
            this.mark = target != null ? target.position() : this.position().add(this.ahead().scale(6.0D));
        }
        this.face(target, 14.0F);
        if (t < 7) {
            this.still();
            return;
        }
        if (t == 7) {
            this.crash(level, this.position(), 0.6F);
        }
        if (t % 12 == 7) {
            this.say(OtherSide.DUNE_FLAP.get(), 1.6F, t == 7 ? 0.85F : 1.0F);
        }
        double height = Math.min(11.0D, this.headroom(new Vec3(this.getX(), this.floor, this.getZ())) - this.getBbHeight() - 0.8D);
        Vec3 over = new Vec3(Mth.lerp(0.35D, this.getX(), this.mark.x), this.floor + height, Mth.lerp(0.35D, this.getZ(), this.mark.z));
        this.drift(over, t < RISE_TICKS ? 1.1D : 0.4D);
        if (t < RISE_LOCK && target != null) {
            Vec3 goal = this.onGround(level, target.getX() + target.getDeltaMovement().x * 4.0D, target.getZ() + target.getDeltaMovement().z * 4.0D);
            this.mark = t < 12 ? goal : this.mark.lerp(goal, 0.3D);
        }
        if (t == 12) {
            this.markShown = this.put(SandworkEntity.Kind.MARK, this.mark, 3.0F, RISE_LOCK - 12, 60, 0.0F);
        } else if (this.markShown != null) {
            this.markShown.setPos(this.mark.x, this.mark.y, this.mark.z);
        }
        if (t == RISE_LOCK) {
            this.say(OtherSide.DUNE_DIVE.get(), 2.4F, 1.0F);
        }
        if (t >= RISE_LENGTH) {
            this.say(OtherSide.DUNE_FALL.get(), 2.4F, 1.0F);
            this.setState(STATE_DIVE);
        }
    }

    private void tickDive(ServerLevel level, int t) {
        Vec3 way = this.mark.subtract(this.position());
        this.face(this.mark, 90.0F);
        double speed = 1.5D + t * 0.35D;
        if (way.length() <= speed || t > 24 || t > 3 && this.onGround()) {
            if (way.length() < 4.0D) {
                this.setPos(this.mark.x, this.mark.y, this.mark.z);
            }
            this.setDeltaMovement(Vec3.ZERO);
            this.fallDistance = 0.0F;
            this.setState(STATE_LAND);
            this.land(level);
            return;
        }
        this.setDeltaMovement(way.normalize().scale(speed));
        this.hasImpulse = true;
        level.sendParticles(SAND, this.getX(), this.getY() + 1.0D, this.getZ(), 6, 0.3D, 0.5D, 0.3D, 0.05D);
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 3, 0.2D, 0.5D, 0.2D, 0.02D);
    }

    private void land(ServerLevel level) {
        this.floor = this.getY();
        this.crash(level, this.position(), 2.0F);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5D, this.getZ(), 4, 1.2D, 0.2D, 1.2D, 0.0D);
        this.put(SandworkEntity.Kind.WAVE, this.position(), this.isEnraged() ? 11.0F : 8.0F, 0, 60, this.hurts(8.0F, 11.0F));
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.4D, 1.0D, 2.4D), this::canHarm)) {
            if (victim.position().subtract(this.position()).horizontalDistance() < 2.8D) {
                Vec3 out = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                this.hitThisAttack.add(victim.getId());
                victim.hurt(this.damageSources().mobAttack(this), this.hurts(15.0F, 20.0F));
                launch(victim, out.x, 0.6D, out.z);
            }
        }
    }

    private void tickLand(ServerLevel level, int t) {
        this.still();
        if (t == 6) {
            // what she threw up comes down
            this.say(OtherSide.DUNE_SAND.get(), 1.6F, 0.85F);
        }
        if (t == 14 && this.hitThisAttack.isEmpty() && !this.isEnraged()) {
            // she struck nothing but stone: her khopesh is stuck, and she is open
            this.setState(STATE_STUNNED);
            this.say(OtherSide.DUNE_STUNNED.get(), 1.6F, 1.0F);
            this.say(OtherSide.DUNE_RING.get(), 1.6F, 0.9F);
        } else if (t >= LAND_LENGTH) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Feathers, obelisks, servants

    private void tickFeathers(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.still();
        if (t < FEATHERS_OUT - 1) {
            this.face(target, 16.0F);
        }
        if (t == 4) {
            this.say(OtherSide.DUNE_FLAP.get(), 1.6F, 1.2F);
            this.say(OtherSide.DUNE_GOLD.get(), 1.4F, 0.9F);
        }
        if (t == FEATHERS_OUT || this.isEnraged() && t == FEATHERS_OUT + 5) {
            Vec3 from = this.position().add(0.0D, 1.35D, 0.0D);
            Vec3 at = target == null ? from.add(this.ahead().scale(8.0D)) : target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            Vec3 way = at.subtract(from).normalize();
            int count = t == FEATHERS_OUT ? 7 : 6;
            for (int i = 0; i < count; i++) {
                float turn = (i - (count - 1) / 2.0F) * 11.0F;
                Vec3 mine = way.yRot(turn * Mth.DEG_TO_RAD);
                this.put(SandworkEntity.Kind.FEATHER, from.add(mine.scale(1.0D)), 0.4F, 0, 70, this.hurts(6.0F, 8.0F)).flying(mine.scale(this.isEnraged() ? 1.25D : 1.05D));
            }
            this.say(OtherSide.DUNE_FEATHERS.get(), 1.8F, t == FEATHERS_OUT ? 1.0F : 1.15F);
            this.say(OtherSide.DUNE_GOLD.get(), 1.4F, 1.1F);
        }
        if (t >= 30) {
            this.setState(STATE_IDLE);
        }
    }

    private void tickObelisks(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.still();
        if (t < OBELISK_PLANT) {
            this.face(target, 12.0F);
        }
        if (t == OBELISK_PLANT) {
            this.crash(level, this.position().add(this.ahead().scale(1.0D)), 1.2F);
            this.say(OtherSide.DUNE_RING.get(), 1.6F, 0.9F);
            this.say(OtherSide.DUNE_GLOW.get(), 2.4F, 0.75F);
        }
        int waves = this.isEnraged() ? 4 : 3;
        if (t >= OBELISK_PLANT + 2 && (t - OBELISK_PLANT - 2) % 8 == 0 && (t - OBELISK_PLANT - 2) / 8 < waves) {
            // under everyone who fights her, and a few round about
            for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(28.0D, 10.0D, 28.0D), this::canHarm)) {
                this.obelisk(level, player.getX(), player.getZ(), 90);
            }
            if (target != null && !(target instanceof Player)) {
                this.obelisk(level, target.getX(), target.getZ(), 90);
            }
            for (int i = 0; i < 2; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double far = 4.5D + this.random.nextDouble() * 8.0D;
                this.obelisk(level, this.getX() + Math.cos(a) * far, this.getZ() + Math.sin(a) * far, 90);
            }
        }
        if (t >= 48) {
            this.setState(STATE_IDLE);
        }
    }

    /** One obelisk, where there is ground for it and room over it. */
    private void obelisk(ServerLevel level, double x, double z, int stands) {
        Vec3 at = this.onGround(level, x, z);
        BlockPos pos = BlockPos.containing(at);
        if (!level.getBlockState(pos.above()).isAir() || Math.abs(at.y - this.floor) > 4.0D || at.distanceTo(this.position()) < 2.0D && this.onGround()) {
            return;
        }
        int warm = this.isEnraged() ? 16 : 21;
        this.put(SandworkEntity.Kind.OBELISK, at, 1.3F, warm, warm + stands, this.hurts(11.0F, 14.0F));
    }

    private void tickSummon(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.still();
        this.face(target, 8.0F);
        if (t == 1) {
            this.say(OtherSide.DUNE_CALL.get(), 1.8F, 1.0F);
        }
        if (t == 3 || t == 7 || t == 11 || t == 15) {
            this.say(OtherSide.DUNE_SISTRUM.get(), 1.6F, t % 8 == 3 ? 1.0F : 1.15F);
        }
        if (t % 3 == 0 && t < 24) {
            level.sendParticles(SAND, this.getX(), this.getY() + 0.2D, this.getZ(), 12, 4.0D, 0.1D, 4.0D, 0.1D);
        }
        if (t == 19) {
            int amount = Math.min(MAX_MINIONS - this.countMinions(), this.isEnraged() ? 4 : 3);
            for (int i = 0; i < amount; i++) {
                this.spawnMinion(level, i, amount);
            }
            this.say(OtherSide.DUNE_RISEN.get(), 1.6F, 1.0F);
            this.say(OtherSide.DUNE_SAND.get(), 1.6F, 0.8F);
            this.summonCooldown = 700;
        }
        if (t >= 40) {
            this.setState(STATE_IDLE);
        }
    }

    private void spawnMinion(ServerLevel level, int index, int total) {
        Husk husk = EntityType.HUSK.create(level);
        if (husk == null) {
            return;
        }
        double angle = (Math.PI * 2.0D) * index / total + this.random.nextDouble() * 0.5D;
        double x = this.getX() + Math.cos(angle) * 5.0D;
        double z = this.getZ() + Math.sin(angle) * 5.0D;
        BlockPos spawnPos = BlockPos.containing(x, this.getY(), z);
        if (!level.getBlockState(spawnPos).getCollisionShape(level, spawnPos).isEmpty()) {
            x = this.getX();
            z = this.getZ();
        }
        husk.moveTo(x, this.getY(), z, this.random.nextFloat() * 360.0F, 0.0F);
        husk.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null);
        husk.setCustomName(Component.translatable("entity.otherside.sand_servant"));
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        husk.setDropChance(EquipmentSlot.HEAD, 0.0F);
        husk.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        husk.addTag(MINION_TAG);
        husk.setTarget(this.getTarget());
        level.addFreshEntity(husk);
        level.sendParticles(SAND, x, this.getY() + 0.5D, z, 40, 0.4D, 0.8D, 0.4D, 0.1D);
    }

    private int countMinions() {
        return this.level().getEntitiesOfClass(Husk.class, this.getBoundingBox().inflate(40.0D),
                h -> h.isAlive() && h.getTags().contains(MINION_TAG)).size();
    }

    // --- Burning: the storm, the ray, the sun

    private void tickVortex(ServerLevel level, int t) {
        double reach = 13.0D;
        this.drift(new Vec3(this.getX(), this.floor + 1.6D, this.getZ()), 0.4D);
        // one wave of wind over another, higher as it tightens (short ones: she may be stopped)
        if (t % 13 == 1 && t < VORTEX_LENGTH - 8) {
            this.say(OtherSide.DUNE_VORTEX.get(), 2.4F, 0.95F + 0.35F * t / VORTEX_LENGTH);
        }
        if (t % 9 == 5) {
            this.say(OtherSide.DUNE_SAND.get(), 1.6F, 1.1F);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 5.0D, reach), this::canHarm)) {
            Vec3 pull = this.position().subtract(victim.position()).multiply(1.0D, 0.0D, 1.0D);
            double far = pull.length();
            if (far > reach) {
                continue;
            }
            if (far > 2.0D && t > 8) {
                pull = pull.normalize().scale(0.055D + 0.045D * (1.0D - far / reach));
                launch(victim, pull.x, 0.0D, pull.z);
            }
            if (t % 10 == 0 && far < 4.0D) {
                victim.hurt(this.damageSources().mobAttack(this), 4.0F);
            }
        }
        if (t >= VORTEX_LENGTH) {
            // and whoever was drawn in meets her tail
            this.setState(STATE_TAIL);
        }
    }

    /** The jewel of her crown, from which the ray comes. */
    public Vec3 brow() {
        return this.position().add(0.0D, 81.0D * PIXEL, 0.0D).add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(0.22D));
    }

    private void tickRay(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.drift(new Vec3(this.getX(), this.floor + 3.0D, this.getZ()), 0.4D);
        if (t == 1) {
            this.say(OtherSide.DUNE_CHARGE.get(), 2.4F, 1.0F);
            this.say(OtherSide.DUNE_GLOW.get(), 2.4F, 1.0F);
            this.mark = target != null ? target.position() : this.onGround(level, this.getX() + this.ahead().x * 6.0D, this.getZ() + this.ahead().z * 6.0D);
        }
        if (target != null) {
            // as fast as one walks: running keeps ahead of it
            double speed = t < RAY_AIM ? 0.5D : t < RAY_AIM + 6 ? 0.0D : 0.2D;
            Vec3 to = target.position().subtract(this.mark);
            this.mark = to.length() <= speed ? target.position() : this.mark.add(to.normalize().scale(speed));
        }
        this.face(this.mark, 14.0F);
        Vec3 from = this.brow();
        Vec3 end = this.mark.add(0.0D, 0.1D, 0.0D);
        Vec3 beyond = end.add(end.subtract(from).normalize().scale(1.5D));
        HitResult hit = level.clip(new ClipContext(from, beyond, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            end = hit.getLocation();
        }
        // her own obelisks stop it too
        for (SandworkEntity stone : level.getEntitiesOfClass(SandworkEntity.class, new AABB(from, end).inflate(1.0D), SandworkEntity::standing)) {
            var on = stone.getBoundingBox().clip(from, end);
            if (on.isPresent()) {
                end = on.get();
            }
        }
        this.entityData.set(AIM, end.toVector3f());
        if (t < RAY_AIM) {
            return;
        }
        if (t == RAY_AIM) {
            this.say(OtherSide.DUNE_RAY.get(), 2.4F, 1.0F);
        }
        if ((t - RAY_AIM) % 15 == 0 && t < RAY_LENGTH - 8) {
            this.say(OtherSide.DUNE_BURN.get(), 2.0F, 1.0F);
        }
        if (t % 4 == 0) {
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(0.6D), this::canHarm)) {
                if (victim.getBoundingBox().inflate(0.55D).clip(from, end).isPresent() || victim.position().distanceTo(end) < 1.1D) {
                    if (victim.hurt(this.damageSources().indirectMagic(this, this), 6.0F)) {
                        victim.igniteForSeconds(3.0F);
                    }
                }
            }
        }
        if (t % 5 == 0 && Math.abs(end.y - this.floor) < 1.5D) {
            this.put(SandworkEntity.Kind.SCORCH, end.add(0.0D, 0.03D, 0.0D), 0.9F, 0, 60, 3.0F);
        }
        level.sendParticles(ParticleTypes.FLAME, end.x, end.y + 0.1D, end.z, 4, 0.2D, 0.1D, 0.2D, 0.08D);
        level.sendParticles(ParticleTypes.LAVA, end.x, end.y + 0.1D, end.z, 1, 0.1D, 0.0D, 0.1D, 0.0D);
        if (t >= RAY_LENGTH) {
            this.setState(STATE_IDLE);
        }
    }

    /** Where she holds the sun. */
    public Vec3 sun() {
        return this.position().add(0.0D, SUN_HEIGHT, 0.0D);
    }

    private void tickSun(ServerLevel level, int t) {
        Vec3 home = this.homePos == null ? new Vec3(this.getX(), this.floor, this.getZ()) : Vec3.atBottomCenterOf(this.homePos.above());
        double height = Math.min(5.0D, this.headroom(home) - 7.0D);
        this.drift(home.add(0.0D, Math.max(1.0D, height), 0.0D), 0.7D);
        if (t == 1) {
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.guardian_sun"), true);
            }
        }
        if (t == 14) {
            // she raises the only shade there is
            float turn = this.random.nextFloat() * Mth.TWO_PI;
            double stood = this.floor;
            this.floor = home.y;
            for (int i = 0; i < 5; i++) {
                float a = turn + i * Mth.TWO_PI / 5.0F;
                this.obelisk(level, home.x + Mth.cos(a) * 8.0F, home.z + Mth.sin(a) * 8.0F, SUN_LENGTH - 14);
            }
            this.floor = stood;
        }
        // the call climbs in four steps, and the last breath is drawn in right before the light falls
        if (t == 1 || t == 24 || t == 46 || t == 66) {
            this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), OtherSide.DUNE_SUN.get(), this.getSoundSource(), 3.0F, t == 1 ? 0.67F : t == 24 ? 0.8F : t == 46 ? 1.0F : 1.2F);
        }
        if (t == SUN_JUDGEMENT - 22) {
            this.say(OtherSide.DUNE_CHARGE.get(), 3.2F, 1.0F);
        }
        if (t == SUN_JUDGEMENT) {
            this.say(OtherSide.DUNE_JUDGEMENT.get(), 4.0F, 1.0F);
            this.say(OtherSide.DUNE_GONG.get(), 3.0F, 1.05F);
            this.say(OtherSide.DUNE_RAY.get(), 2.4F, 0.8F);
            level.sendParticles(ParticleTypes.FLASH, this.sun().x, this.sun().y, this.sun().z, 2, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (t == SUN_JUDGEMENT + 8) {
            this.say(OtherSide.DUNE_BURN.get(), 2.0F, 0.85F);
        }
        if (t >= SUN_JUDGEMENT && (t - SUN_JUDGEMENT) % 6 == 0) {
            Vec3 sun = this.sun();
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(28.0D, 14.0D, 28.0D), this::canHarm)) {
                if (!SandworkEntity.covered(level, victim, sun, victim.getEyePosition()) && !SandworkEntity.covered(level, victim, sun, victim.position().add(0.0D, 0.4D, 0.0D))) {
                    victim.invulnerableTime = 0;
                    if (victim.hurt(this.damageSources().indirectMagic(this, this), 9.0F)) {
                        victim.igniteForSeconds(4.0F);
                    }
                }
            }
        }
        if (t >= SUN_LENGTH) {
            // spent
            this.sunCooldown = SUN_COOLDOWN;
            this.setState(STATE_STUNNED);
            this.say(OtherSide.DUNE_STUNNED.get(), 1.6F, 0.9F);
        }
    }

    private double findGroundY(ServerLevel level, double x, double startY, double z) {
        BlockPos pos = BlockPos.containing(x, startY + 2.0D, z);
        for (int i = 0; i < 6; i++) {
            BlockPos below = pos.below();
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos.getY();
            }
            pos = below;
        }
        return startY;
    }

    // --- The rest

    private void handleLeash(ServerLevel level) {
        if (this.homePos == null || this.getAttackState() == STATE_DESCEND || this.tickCount % 20 != 0 || this.getAttackState() == STATE_DIVE) {
            return;
        }
        Vec3 home = Vec3.atBottomCenterOf(this.homePos.above());
        double distSq = this.position().distanceToSqr(home);
        if (distSq > LEASH_RADIUS * LEASH_RADIUS) {
            // lured too far from her hall: she falls to sand and stands again in the middle of it
            level.sendParticles(SAND, this.getX(), this.getY() + 2.0D, this.getZ(), 80, 1.0D, 1.5D, 1.0D, 0.2D);
            this.setState(STATE_IDLE);
            this.teleportTo(home.x, home.y, home.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.getNavigation().stop();
            level.sendParticles(SAND, home.x, home.y + 2.0D, home.z, 80, 1.0D, 1.5D, 1.0D, 0.2D);
            this.say(OtherSide.DUNE_BURST.get(), 2.0F, 0.8F);
        } else if (this.getTarget() == null && this.isIdle() && distSq > 64.0D && this.getNavigation().isDone()) {
            this.getNavigation().moveTo(home.x, home.y, home.z, 0.8D);
        }
    }

    /** Whether her blows are for this one. */
    public boolean canHarm(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        return !(entity instanceof Husk husk && husk.getTags().contains(MINION_TAG));
    }

    static void launch(LivingEntity victim, double x, double y, double z) {
        victim.setDeltaMovement(victim.getDeltaMovement().add(x, y, z));
        victim.hurtMarked = true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        int state = this.getAttackState();
        if ((state == STATE_AWAKEN || state == STATE_ENRAGE || state == STATE_THRONE || state == STATE_DESCEND) && !source.is(DamageTypes.GENERIC_KILL)) {
            if (state == STATE_THRONE && !this.level().isClientSide && source.getEntity() instanceof Player) {
                this.rouse();
            }
            return false;
        }
        if (source.getEntity() instanceof Husk husk && husk.getTags().contains(MINION_TAG)) {
            return false;
        }
        if (state == STATE_STUNNED) {
            amount *= 1.6F; // open
        }
        return super.hurt(source, amount);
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
        return !this.isSeated() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.isSeated()) {
            super.doPush(entity);
        }
    }

    /** (the throne is round her: it does not smother her) */
    @Override
    public boolean isInWall() {
        int s = this.getAttackState();
        return s != STATE_THRONE && s != STATE_DESCEND && super.isInWall();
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

    @Override
    public AABB getBoundingBoxForCulling() {
        // her wings, her horns; the ray and the sun reach across the hall
        int s = this.getAttackState();
        return super.getBoundingBoxForCulling().inflate(s == STATE_RAY || s == STATE_SUN ? 24.0D : 2.0D);
    }

    // --- What hangs about her (client)

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide || this.isDeadOrDying()) {
            return;
        }
        int state = this.getAttackState();
        int t = this.tickCount - this.clientStateStart;
        Vec3 aim = this.getAim();
        this.aimBefore = t < 3 ? aim : this.aimNow;
        this.aimNow = aim;
        ParticleOptions light = this.isEnraged() ? ParticleTypes.SMALL_FLAME : new DustParticleOptions(new Vector3f(1.0F, 0.8F, 0.32F), 0.8F);
        if (this.random.nextInt(this.isEnraged() ? 2 : 5) == 0) {
            this.level().addParticle(light, this.getRandomX(0.9D), this.getY() + this.random.nextDouble() * 1.9D, this.getRandomZ(0.9D), 0.0D, 0.03D, 0.0D);
        }
        if (state == STATE_VORTEX) {
            // walls of sand winding in
            for (int i = 0; i < 26; i++) {
                double k = this.random.nextDouble();
                double far = 1.5D + 11.5D * k;
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double x = this.getX() + Math.cos(a) * far;
                double z = this.getZ() + Math.sin(a) * far;
                double spin = 0.35D + 0.25D * (1.0D - k);
                this.level().addParticle(i % 5 == 0 ? ParticleTypes.CLOUD : SAND, x, this.getY() - 1.4D + this.random.nextDouble() * (1.0D + 5.0D * (1.0D - k)), z,
                        -Math.sin(a) * spin - Math.cos(a) * 0.2D, 0.1D, Math.cos(a) * spin - Math.sin(a) * 0.2D);
            }
        } else if (state == STATE_SUN && t < SUN_JUDGEMENT) {
            // light gathering into the sun
            Vec3 sun = this.sun();
            for (int i = 0; i < 5; i++) {
                Vec3 off = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).normalize().scale(4.0D + this.random.nextDouble() * 3.0D);
                this.level().addParticle(i == 0 ? ParticleTypes.FLAME : ParticleTypes.END_ROD, sun.x + off.x, sun.y + off.y, sun.z + off.z, -off.x * 0.06D, -off.y * 0.06D, -off.z * 0.06D);
            }
        } else if (state == STATE_STUNNED && t % 4 == 0) {
            double a = t * 0.35D;
            this.level().addParticle(ParticleTypes.CRIT, this.getX() + Math.cos(a) * 0.4D, this.getY() + 1.75D, this.getZ() + Math.sin(a) * 0.4D, 0.0D, 0.05D, 0.0D);
        }
    }

    // --- Her end: she sinks to her knees, bows, and the sand takes her

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (!(this.level() instanceof ServerLevel level) || !this.dead) {
            return;
        }
        this.setState(STATE_IDLE);

        // her servants fall with her
        for (Husk husk : level.getEntitiesOfClass(Husk.class, this.getBoundingBox().inflate(48.0D), h -> h.getTags().contains(MINION_TAG))) {
            level.sendParticles(SAND, husk.getX(), husk.getY() + 1.0D, husk.getZ(), 30, 0.3D, 0.6D, 0.3D, 0.1D);
            husk.discard();
        }

        this.unsealVault(level);
        com.marco.otherside.worldgen.pyramid.PyramidWard.fall(level, this.homePos != null ? this.homePos : this.blockPosition());
    }

    /** (She sleeps through peaceful days: nothing brings her back.) */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    private void unsealVault(ServerLevel level) {
        BlockPos center = this.homePos != null ? this.homePos : this.blockPosition();
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-VAULT_REACH, -12, -VAULT_REACH), center.offset(VAULT_REACH, 20, VAULT_REACH))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SandSealBlock) {
                SandSealBlock.dissolve(level, pos.immutable(), state);
                found++;
            }
        }
        if (found > 0) {
            level.playSound(null, center, SoundEvents.BEACON_DEACTIVATE, this.getSoundSource(), 2.0F, 0.6F);
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.vault_unsealed"), false);
            }
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel level) {
            if (this.deathTime == 8) {
                this.say(OtherSide.DUNE_FADE.get(), 2.0F, 1.0F);
            } else if (this.deathTime == 24) {
                // the blade leaves her hand
                this.say(OtherSide.DUNE_RING.get(), 1.6F, 0.8F);
            }
            if (this.deathTime == 42) {
                this.crash(level, this.position(), 0.6F);
            }
            if (this.deathTime > 52) {
                level.sendParticles(SAND_DUST, this.getX(), this.getY() + 0.9D, this.getZ(), 14, 0.45D, 0.5D, 0.45D, 0.0D);
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.7D, this.getZ(), 2, 0.4D, 0.4D, 0.4D, 0.05D);
                if (this.deathTime % 8 == 0) {
                    this.say(OtherSide.DUNE_SAND.get(), 1.6F, 0.8F);
                }
            }
            if (this.deathTime >= DEATH_DURATION && !this.isRemoved()) {
                level.sendParticles(SAND, this.getX(), this.getY() + 0.7D, this.getZ(), 180, 0.5D, 0.6D, 0.5D, 0.25D);
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.7D, this.getZ(), 50, 0.3D, 0.4D, 0.3D, 0.2D);
                this.say(OtherSide.DUNE_BURST.get(), 1.4F, 0.75F);
                this.say(OtherSide.DUNE_GOLD.get(), 1.4F, 0.8F);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);

        this.spawnAtLocation(new ItemStack(OtherSide.DUNE_CORE.get()));
        this.spawnAtLocation(new ItemStack(Items.GOLD_INGOT, 4 + this.random.nextInt(5)));
        this.spawnAtLocation(new ItemStack(Items.CHISELED_SANDSTONE, 4 + this.random.nextInt(6)));
        if (this.random.nextFloat() < 0.5F) {
            this.spawnAtLocation(new ItemStack(Items.DIAMOND, 1 + this.random.nextInt(2)));
        }
        if (this.random.nextFloat() < 0.35F) {
            this.spawnAtLocation(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
        }
    }

    // ---------------------------------------------------------------------
    // Persistence & boss bar
    // ---------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", this.isEnraged());
        if (this.homePos != null) {
            tag.put("HomePos", NbtUtils.writeBlockPos(this.homePos));
        }
        if (this.throne != null) {
            tag.put("Throne", NbtUtils.writeBlockPos(this.throne));
            tag.putFloat("ThroneYaw", this.throneYaw);
            tag.putBoolean("Seated", this.isSeated());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Enraged")) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        }
        NbtUtils.readBlockPos(tag, "HomePos").ifPresent(pos -> this.homePos = pos);
        NbtUtils.readBlockPos(tag, "Throne").ifPresent(pos -> {
            this.throne = pos;
            this.throneYaw = tag.getFloat("ThroneYaw");
            if (tag.getBoolean("Seated")) {
                this.setState(STATE_THRONE);
            }
        });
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
        this.bossEvent.setVisible(!this.isSeated());
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // --- Her voice

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isSeated() ? null : OtherSide.DUNE_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return OtherSide.DUNE_HURT.get();
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        super.playHurtSound(source);
        this.say(OtherSide.DUNE_PLATE.get(), 1.2F, 1.0F);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.DUNE_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(OtherSide.DUNE_STEP.get(), 1.0F, 0.92F + 0.16F * this.random.nextFloat());
        this.playSound(OtherSide.DUNE_CLINK.get(), 1.0F, 0.9F + 0.2F * this.random.nextFloat());
    }

    /** Between attacks she walks up to whoever she is after, and stops a blade's length off. */
    private static class PursueGoal extends Goal {
        private final DuneGuardianEntity guardian;
        private int again;

        PursueGoal(DuneGuardianEntity guardian) {
            this.guardian = guardian;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.guardian.getTarget();
            return this.guardian.isIdle() && target != null && target.isAlive();
        }

        @Override
        public void start() {
            this.again = 0;
        }

        @Override
        public void tick() {
            LivingEntity target = this.guardian.getTarget();
            if (target == null) {
                return;
            }
            this.guardian.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.guardian.distanceTo(target) < 2.0F) {
                this.guardian.getNavigation().stop();
            } else if (--this.again <= 0) {
                this.again = 6;
                this.guardian.getNavigation().moveTo(target, 1.0D);
            }
        }

        @Override
        public void stop() {
            this.guardian.getNavigation().stop();
        }
    }
}
