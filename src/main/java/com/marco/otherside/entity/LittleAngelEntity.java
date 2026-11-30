package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.block.HeavenlyCloudBlock;
import com.marco.otherside.world.AngelBurst;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Little Angel: since 1.74.0 a towering armoured angel with no face under its hood, called down from the sky with a
 * Celestial Feather: it comes down wrapped in its wings and flings them open near the ground in a gale of golden light. He
 * fights with a greatsword: cuts, blinking behind his target, spears of light and a thrown sword. Anyone carrying the Ancient Sword (in
 * hand or worn as the pet) has it stolen: he fights with it in his left hand and gives it back when beaten (or when he
 * leaves). At half health he seizes his target and carries them up to an arena of clouds in the sky (everyone fighting
 * near him goes too), where he adds a rain of spears, sweeping beams of judgment, a burst of his halo and volleys of
 * feathers. Whoever falls off the clouds is caught and put back on them. When the fight ends everyone (and the loot) is
 * brought back down to where they were taken from, and the clouds go away.
 */
public class LittleAngelEntity extends Monster {

    // Attack states (synced to the client to drive the model)
    public static final int STATE_DORMANT = 0;
    public static final int STATE_DESCENDING = 1;
    public static final int STATE_IDLE = 2;
    public static final int STATE_SLASH = 3;
    public static final int STATE_TELEPORT = 4;
    public static final int STATE_SPEARS = 5;
    public static final int STATE_SWORD_THROW = 6;
    public static final int STATE_STEAL = 7;
    public static final int STATE_ASCEND = 8;
    public static final int STATE_SPEAR_RAIN = 9;
    public static final int STATE_JUDGMENT = 10;
    public static final int STATE_HALO_BURST = 11;
    public static final int STATE_FEATHERS = 12;
    public static final int STATE_LEAVING = 13;

    public static final float MAX_HEALTH = 900.0F;
    /** Its arrival (ticks): down wrapped in its wings, then ({@link #ARRIVE_OPEN}) flinging them open, then settling. */
    public static final int DESCEND_DURATION = 110;
    public static final int ARRIVE_OPEN = 72;
    /** How far above the ground (blocks) it appears. */
    public static final double ARRIVE_HEIGHT = 34.0D;
    /** How far (blocks) the wind of its wings opening throws those near. */
    public static final double ARRIVE_GUST = 16.0D;
    /** How far round (blocks) its cuts reach. */
    public static final double CUT_REACH = 5.5D;
    public static final int SLASH_HIT = 12;
    public static final int SLASH_HIT_2 = 22;
    public static final int SLASH_DURATION = 32;
    public static final int TELEPORT_BLINK = 8;
    public static final int TELEPORT_HIT = 18;
    public static final int TELEPORT_DURATION = 28;
    public static final int SPEARS_LAUNCH = 14;
    public static final int SPEARS_DURATION = 26;
    public static final int THROW_RELEASE = 12;
    public static final int THROW_OUT = 18;
    public static final int THROW_DURATION = 70;
    public static final int STEAL_DURATION = 45;
    public static final int ASCEND_GRAB = 25;
    public static final int ASCEND_ARRIVE = 80;
    public static final int ASCEND_DURATION = 100;
    public static final int SPEAR_RAIN_DURATION = 60;
    public static final int STRIKE_DELAY = 22;
    public static final int JUDGMENT_START = 20;
    public static final int JUDGMENT_DURATION = 90;
    public static final int BURST_IMPACT = 22;
    public static final int BURST_DURATION = 56;
    public static final int FEATHERS_DURATION = 40;
    public static final int LEAVING_DURATION = 40;
    public static final int DEATH_DURATION = 60;
    /** Ticks it rests between attacks (3 s; 2 s in the sky). */
    public static final int ATTACK_COOLDOWN = 60;
    public static final int SKY_ATTACK_COOLDOWN = 40;
    /** Ticks without anyone to fight before it leaves (giving everything back). */
    public static final int LEAVE_DELAY = 300;
    /** Radius (blocks) of the cloud arena. */
    public static final int SKY_RADIUS = 14;
    /** How far above the ground below (blocks) the cloud arena is put, at most the build height less a margin. */
    public static final int SKY_HEIGHT = 100;
    /** Below the clouds by this much (blocks), a player is caught and put back on them. */
    public static final double FALL_CATCH = 10.0D;
    /** Players this close to it when it ascends are carried up too. */
    public static final double CARRY_RANGE = 24.0D;
    /** Only one Little Angel this close (blocks) to whoever calls one. */
    public static final double ONE_AT_A_TIME = 128.0D;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(LittleAngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SKY = SynchedEntityData.defineId(LittleAngelEntity.class, EntityDataSerializers.BOOLEAN);
    /** The stolen Ancient Sword (empty: none), for drawing it even while thrown. */
    private static final EntityDataAccessor<ItemStack> STOLEN = SynchedEntityData.defineId(LittleAngelEntity.class, EntityDataSerializers.ITEM_STACK);
    /** Where the thrown sword is (NaN x: not thrown). */
    private static final EntityDataAccessor<Vector3f> THROWN = SynchedEntityData.defineId(LittleAngelEntity.class, EntityDataSerializers.VECTOR3);
    private static final ParticleOptions GOLD_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.35F), 1.4F);
    /** The fine motes it sheds as it flies. */
    private static final ParticleOptions MOTE_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.35F), 0.6F);
    private static final ParticleOptions BLUE_DUST = new DustParticleOptions(new Vector3f(0.4F, 0.85F, 1.0F), 1.4F);
    private static final ParticleOptions WHITE_DUST = new DustParticleOptions(new Vector3f(0.95F, 0.98F, 1.0F), 1.8F);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_12
    ).setDarkenScreen(true).setPlayBossMusic(true);

    private int stateTicks;
    private int attackCooldown = 30;
    private int rainCooldown = 100;
    private int stealCooldown;
    private int noTargetTicks;
    /** Ticks left of the intro cutscene: no attacks yet. */
    private int introHold;
    private float orbitAngle;
    /** Where it was called down (it hovers there with nobody to fight). */
    @Nullable
    private Vec3 home;
    /** The Ancient Sword it took, and from whom. */
    private ItemStack stolen = ItemStack.EMPTY;
    @Nullable
    private UUID stolenFrom;
    // sword throw
    private Vec3 thrownPos = Vec3.ZERO;
    private boolean thrownBack;
    private final Set<Integer> thrownHits = new HashSet<>();
    // the sky arena
    @Nullable
    private Vec3 skyCenter;
    private final List<BlockPos> clouds = new ArrayList<>();
    /** Players carried up, and where they were taken from. */
    private final Map<UUID, Vec3> captives = new HashMap<>();
    // attacks in flight
    private final List<Bolt> bolts = new ArrayList<>();
    private final List<Strike> strikes = new ArrayList<>();
    private final Set<Integer> hitThisAttack = new HashSet<>();
    private final Map<Integer, Integer> beamHits = new HashMap<>();
    private float beamAngle;
    private Vec3 burstCenter = Vec3.ZERO;
    private float burstRadius = -1.0F;
    private boolean released;

    // Client-side: tick on which the current state began, used by the model
    private int clientStateStart;
    // Client-side: the state shown, the one before it and how long that one had run; how hard it is flying
    private int shownState = STATE_DESCENDING;
    private int previousState = STATE_IDLE;
    private float previousStateAge;
    private float flap;
    private float flapBefore;

    public LittleAngelEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 0; // given when everyone is back on the ground
        this.setPersistenceRequired();
        this.setNoGravity(true);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    /** Calls a Little Angel down from the sky over {@code at}; {@code caller} is its first target. */
    public static LittleAngelEntity summon(ServerLevel level, Vec3 at, @Nullable Player caller) {
        LittleAngelEntity angel = OtherSide.LITTLE_ANGEL.get().create(level);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        angel.home = new Vec3(at.x, ground + 1.5D, at.z);
        angel.moveTo(at.x, ground + ARRIVE_HEIGHT, at.z, caller != null ? caller.getYRot() + 180.0F : 0.0F, 0.0F);
        if (caller != null && !caller.getAbilities().instabuild && !caller.isSpectator()) {
            angel.setTarget(caller);
        }
        level.addFreshEntity(angel);
        return angel;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_DESCENDING);
        builder.define(SKY, false);
        builder.define(STOLEN, ItemStack.EMPTY);
        builder.define(THROWN, new Vector3f(Float.NaN, 0.0F, 0.0F));
    }

    @Override
    protected void registerGoals() {
        // Movement and attacks are driven by customServerAiStep; goals only pick targets
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, p -> this.isAwake()));
    }

    // ---------------------------------------------------------------------
    // State accessors
    // ---------------------------------------------------------------------

    public int getAttackState() {
        return this.entityData.get(STATE);
    }

    /** Fighting in the arena of clouds (the second phase). */
    public boolean isSkyPhase() {
        return this.entityData.get(SKY);
    }

    /** Holds an Ancient Sword taken from a player (both sides). */
    public boolean hasStolenSword() {
        return !this.entityData.get(STOLEN).isEmpty();
    }

    /** The stolen sword as the client knows it. */
    public ItemStack getStolenSwordForRender() {
        return this.entityData.get(STOLEN);
    }

    public ItemStack getStolenSword() {
        return this.stolen;
    }

    /** Its sword is flying (both sides). */
    public boolean isSwordThrown() {
        return !Float.isNaN(this.entityData.get(THROWN).x());
    }

    /** Where the thrown sword is (client: for drawing it). */
    public Vec3 getThrownPos() {
        Vector3f v = this.entityData.get(THROWN);
        return new Vec3(v.x(), v.y(), v.z());
    }

    /** Down from the sky and able to fight. */
    public boolean isAwake() {
        int state = this.getAttackState();
        return state != STATE_DORMANT && state != STATE_DESCENDING && state != STATE_LEAVING;
    }

    public boolean isInIntro() {
        return this.introHold > 0 || this.getAttackState() == STATE_DESCENDING;
    }

    @Nullable
    public Vec3 getSkyCenter() {
        return this.skyCenter;
    }

    public List<BlockPos> getClouds() {
        return this.clouds;
    }

    public Map<UUID, Vec3> getCaptives() {
        return this.captives;
    }

    public int getPendingStrikes() {
        return this.strikes.size();
    }

    public int getBoltsInFlight() {
        return this.bolts.size();
    }

    /** Client-side: ticks (with partial tick) elapsed in the current state. */
    public float getStateAge(float ageInTicks) {
        return ageInTicks - this.clientStateStart;
    }

    /** Client-side: the state before this one, and the ticks it had run. */
    public int getPreviousState() {
        return this.previousState;
    }

    public float getPreviousStateAge() {
        return this.previousStateAge;
    }

    /** Client-side: how hard it is flying (0 hovering, 1 beating its wings in full). */
    public float getFlap(float partialTick) {
        return Mth.lerp(partialTick, this.flapBefore, this.flap);
    }

    /** Its wings, its sword and the light it comes down in reach far past its body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(6.0D, this.getAttackState() == STATE_DESCENDING ? 52.0D : 4.0D, 6.0D);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            tickLook();
        }
    }

    /** Client-side: how it flies, and the motes of gold it sheds. */
    private void tickLook() {
        int state = this.getAttackState();
        double dx = this.getX() - this.xo;
        double dz = this.getZ() - this.zo;
        float speed = (float) Math.sqrt(dx * dx + dz * dz);
        float wanted = state == STATE_ASCEND || state == STATE_LEAVING ? 1.0F
                : Mth.clamp((speed - 0.07F) * 4.0F, 0.0F, 0.7F) + (this.isSkyPhase() ? 0.3F : 0.0F);
        this.flapBefore = this.flap;
        this.flap += (wanted - this.flap) * 0.12F;
        if (this.isInvisible() || this.deathTime > 0) {
            return;
        }
        for (int i = 0; i < (this.isSkyPhase() ? 3 : 2); i++) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = 1.0D + this.random.nextDouble() * 2.4D;
            this.level().addParticle(this.random.nextInt(5) == 0 ? ParticleTypes.END_ROD : MOTE_DUST, this.getX() + Math.cos(a) * r,
                    this.getY() + this.random.nextDouble() * 4.5D, this.getZ() + Math.sin(a) * r, 0.0D, 0.02D, 0.0D);
        }
    }

    private void setState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
        this.hitThisAttack.clear();
    }

    /** Starts an attack directly (used by GameTests). */
    public void forceAttack(int state) {
        this.introHold = 0;
        this.setState(state);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            int state = this.getAttackState();
            if (state != this.shownState) {
                this.previousState = this.shownState;
                this.previousStateAge = this.tickCount - this.clientStateStart;
                this.shownState = state;
            }
            this.clientStateStart = this.tickCount;
        }
    }

    // ---------------------------------------------------------------------
    // Server AI
    // ---------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        if (this.home == null) {
            this.home = this.position();
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.introHold > 0) {
            this.introHold--;
        }
        if (this.rainCooldown > 0) {
            this.rainCooldown--;
        }
        if (this.stealCooldown > 0) {
            this.stealCooldown--;
        }
        tickBolts(level);
        tickStrikes(level);
        tickBurst(level);
        tickThrownSword(level);
        catchFallers(level);
        if (this.skyCenter != null && this.tickCount % 90 == 0) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            thunder(level, this.skyCenter.add(Math.cos(a) * (SKY_RADIUS + 4), -2.0D, Math.sin(a) * (SKY_RADIUS + 4)));
        }

        int state = this.getAttackState();
        LivingEntity target = this.getTarget();
        boolean hasTarget = target != null && target.isAlive() && isValidVictim(target) && target.level() == level;
        if (!hasTarget) {
            this.setTarget(null);
            target = null;
        }

        if (state == STATE_DESCENDING || state == STATE_DORMANT) {
            this.stateTicks++;
            tickDescending(level, this.stateTicks);
            return;
        }
        if (state == STATE_LEAVING) {
            this.stateTicks++;
            tickLeaving(level, this.stateTicks);
            return;
        }
        if (state == STATE_ASCEND) {
            this.stateTicks++;
            tickAscend(level, this.stateTicks, target);
            return;
        }

        // Phase 2 at half health: carry the fight up to the sky
        if (!this.isSkyPhase() && this.getHealth() <= this.getMaxHealth() * 0.5F && state == STATE_IDLE && target != null) {
            this.setState(STATE_ASCEND);
            return;
        }

        if (!hasTarget) {
            this.noTargetTicks++;
            if (this.noTargetTicks >= LEAVE_DELAY) {
                this.setState(STATE_LEAVING);
                return;
            }
            if (state == STATE_IDLE) {
                Vec3 rest = this.skyCenter != null ? this.skyCenter.add(0.0D, 4.0D, 0.0D) : this.home.add(0.0D, 2.0D, 0.0D);
                hoverAt(rest, 0.25D);
                return;
            }
        } else {
            this.noTargetTicks = 0;
        }

        if (state != STATE_IDLE) {
            this.stateTicks++;
            tickState(level, state, target);
            return;
        }

        if (this.introHold > 0) {
            hoverAt(this.home.add(0.0D, 2.0D, 0.0D), 0.25D);
            faceTowards(target.getEyePosition());
            return;
        }

        // Idle: circle the target from a little above, facing it (the heavy beat of its wings heard)
        if (this.tickCount % 44 == 0) {
            this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.4F, 0.55F);
        }
        boolean sky = this.isSkyPhase();
        this.orbitAngle += sky ? 0.04F : 0.03F;
        double radius = sky ? 7.0D : 6.0D;
        Vec3 orbit = new Vec3(target.getX() + Math.cos(this.orbitAngle) * radius,
                target.getY() + (sky ? 3.0D : 2.0D), target.getZ() + Math.sin(this.orbitAngle) * radius);
        hoverAt(orbit, sky ? 0.45D : 0.35D);
        faceTowards(target.getEyePosition());

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }
        chooseAttack(target);
    }

    private void chooseAttack(LivingEntity target) {
        boolean sky = this.isSkyPhase();
        double dist = Math.sqrt(this.distanceToSqr(target));
        float pick = this.random.nextFloat();
        int next;
        if (target instanceof Player player && carriesAncientSword(player) && !this.hasStolenSword() && this.stealCooldown <= 0) {
            next = STATE_STEAL;
        } else if (sky && this.rainCooldown <= 0 && pick < 0.22F) {
            next = STATE_SPEAR_RAIN;
        } else if (dist < 5.0D && pick < 0.45F) {
            next = pick < 0.3F ? STATE_SLASH : STATE_TELEPORT;
        } else if (sky) {
            pick = this.random.nextFloat();
            next = pick < 0.22F ? STATE_JUDGMENT
                    : pick < 0.42F ? STATE_HALO_BURST
                    : pick < 0.6F ? STATE_FEATHERS
                    : pick < 0.75F ? STATE_SWORD_THROW
                    : pick < 0.9F ? STATE_TELEPORT : STATE_SPEARS;
        } else {
            pick = this.random.nextFloat();
            next = pick < 0.3F ? STATE_SPEARS
                    : pick < 0.55F ? STATE_SWORD_THROW
                    : pick < 0.85F ? STATE_TELEPORT : STATE_SLASH;
        }
        this.setState(next);
        this.attackCooldown = sky ? SKY_ATTACK_COOLDOWN : ATTACK_COOLDOWN;
    }

    private void tickState(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_SLASH -> tickSlash(level, t, target);
            case STATE_TELEPORT -> tickTeleport(level, t, target);
            case STATE_SPEARS -> tickSpears(level, t, target);
            case STATE_SWORD_THROW -> tickSwordThrow(level, t, target);
            case STATE_STEAL -> tickSteal(level, t, target);
            case STATE_SPEAR_RAIN -> tickSpearRain(level, t, target);
            case STATE_JUDGMENT -> tickJudgment(level, t);
            case STATE_HALO_BURST -> tickHaloBurst(level, t, target);
            case STATE_FEATHERS -> tickFeathers(level, t, target);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Coming down from the sky wrapped in its wings, in a pillar of light
    private void tickDescending(ServerLevel level, int t) {
        // down fast and slowing, a moment hanging curled up just over the ground, then thrown upward as its wings open
        double height;
        if (t <= ARRIVE_OPEN - 10) {
            double k = t / (double) (ARRIVE_OPEN - 10);
            height = 1.0D + (ARRIVE_HEIGHT - 2.5D) * (1.0D - k) * (1.0D - k);
        } else if (t < ARRIVE_OPEN) {
            height = 1.0D - 0.9D * (t - (ARRIVE_OPEN - 10)) / 10.0D;
        } else {
            double k = Math.min(1.0D, (t - ARRIVE_OPEN) / (double) (DESCEND_DURATION - ARRIVE_OPEN));
            height = 0.1D + 1.9D * (1.0D - Math.pow(1.0D - k, 3.0D));
        }
        double ground = this.home.y - 1.5D;
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(this.home.x, ground + 1.5D + height, this.home.z);
        Vec3 floor = new Vec3(this.home.x, ground + 0.15D, this.home.z);
        if (t < ARRIVE_OPEN && t % 2 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 9.0D, this.getZ(), 6, 0.7D, 6.0D, 0.7D, 0.0D);
            ring(level, GOLD_DUST, floor, 7.0D - t * 0.05D, 20);
        }
        if (t == 1) {
            this.bossEvent.setVisible(true);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BELL_RESONATE, this.getSoundSource(), 4.0F, 0.6F);
            level.playSound(null, this.home.x, ground, this.home.z, SoundEvents.BEACON_ACTIVATE, this.getSoundSource(), 3.0F, 0.7F);
        }
        if (t == ARRIVE_OPEN - 14) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, this.getSoundSource(), 3.0F, 0.6F);
        }
        if (t == ARRIVE_OPEN) {
            burstOpen(level, floor);
        }
        if (t > ARRIVE_OPEN && t < ARRIVE_OPEN + 16 && t % 2 == 0) {
            ring(level, ParticleTypes.CLOUD, floor, 3.0D + (t - ARRIVE_OPEN) * 0.8D, 28);
        }
        if (t >= DESCEND_DURATION) {
            this.attackCooldown = 20;
            this.introHold = BossIntro.hold(this, "little_angel", BossIntro.LITTLE_ANGEL_TICKS - DESCEND_DURATION);
            this.setState(STATE_IDLE);
        }
    }

    /** Its wings flung open: the gale (it throws those near, without harm), thunder, and the golden light. */
    private void burstOpen(ServerLevel level, Vec3 floor) {
        this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 6.0F, 0.5F);
        this.playSound(SoundEvents.TRIDENT_THUNDER.value(), 4.0F, 0.8F);
        level.playSound(null, floor.x, floor.y, floor.z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 3.0F, 0.6F);
        level.playSound(null, floor.x, floor.y, floor.z, SoundEvents.TOTEM_USE, this.getSoundSource(), 2.0F, 1.1F);
        level.playSound(null, floor.x, floor.y, floor.z, SoundEvents.BELL_RESONATE, this.getSoundSource(), 4.0F, 1.2F);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 0.5D * i + 0.4D;
            thunder(level, floor.add(Math.cos(a) * 11.0D, 0.0D, Math.sin(a) * 11.0D));
        }
        ring(level, ParticleTypes.CLOUD, floor, 3.0D, 40);
        ring(level, GOLD_DUST, floor.add(0.0D, 0.8D, 0.0D), 5.0D, 48);
        level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 2.5D, this.getZ(), 2, 0.2D, 0.2D, 0.2D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.5D, this.getZ(), 90, 0.8D, 1.0D, 0.8D, 0.55D);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(floor, floor).inflate(ARRIVE_GUST, 10.0D, ARRIVE_GUST),
                this::isValidVictim)) {
            Vec3 away = near.position().subtract(floor).multiply(1.0D, 0.0D, 1.0D);
            double d = away.length();
            if (d < ARRIVE_GUST) {
                Vec3 out = d > 1.0E-3D ? away.scale(1.0D / d) : Vec3.directionFromRotation(0.0F, this.getYRot());
                double force = 0.5D + 1.4D * (1.0D - d / ARRIVE_GUST);
                launch(near, out.x * force, 0.45D, out.z * force);
            }
        }
        AngelBurst.send(level, floor, AngelBurst.ARRIVAL);
        for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0D))) {
            nearby.displayClientMessage(Component.translatable("message.otherside.little_angel_arrives").withStyle(ChatFormatting.GOLD), true);
        }
    }

    // --- Slash: rushes in and cuts twice
    private void tickSlash(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null && t < SLASH_HIT_2) {
            Vec3 toward = target.position();
            Vec3 offset = this.position().subtract(toward).multiply(1.0D, 0.0D, 1.0D);
            Vec3 dest = offset.lengthSqr() > 1.0E-4D ? toward.add(offset.normalize().scale(3.0D)) : toward;
            hoverAt(dest, 0.8D);
            faceTowards(target.getEyePosition());
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.5D));
        }
        if (t == SLASH_HIT || t == SLASH_HIT_2) {
            AngelBurst.send(level, this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(3.0D)), AngelBurst.CUT);
            cut(level, this.isSkyPhase() ? 14.0F : 12.0F);
            this.hitThisAttack.clear();
        }
        if (t >= SLASH_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Teleport: vanishes in a flash and reappears behind its target, cutting
    private void tickTeleport(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.5D, this.getZ(), 30, 0.4D, 1.0D, 0.4D, 0.15D);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 1.4F);
            this.setInvisible(true);
        }
        if (t < TELEPORT_BLINK) {
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (t == TELEPORT_BLINK) {
            this.setInvisible(false);
            if (target != null) {
                Vec3 back = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-3.5D);
                Vec3 dest = target.position().add(back.x, 0.3D, back.z);
                if (!level.noCollision(this, this.getBoundingBox().move(dest.subtract(this.position())))) {
                    dest = target.position().add(0.0D, 3.0D, 0.0D);
                }
                this.teleportTo(dest.x, dest.y, dest.z);
                faceTowards(target.getEyePosition());
            }
            level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1.5D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.5D, this.getZ(), 30, 0.4D, 1.0D, 0.4D, 0.15D);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.9F);
        }
        if (t > TELEPORT_BLINK && target != null && t < TELEPORT_HIT) {
            faceTowards(target.getEyePosition());
        }
        if (t == TELEPORT_HIT) {
            AngelBurst.send(level, this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(3.0D)), AngelBurst.CUT);
            cut(level, this.isSkyPhase() ? 13.0F : 11.0F);
        }
        if (t >= TELEPORT_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Spears of light thrown in a fan at the target
    private void tickSpears(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6D));
        if (target != null) {
            faceTowards(target.getEyePosition());
        }
        if (t < SPEARS_LAUNCH && t % 3 == 0) {
            Vec3 hand = this.position().add(0.0D, this.getBbHeight() + 0.5D, 0.0D);
            level.sendParticles(GOLD_DUST, hand.x, hand.y, hand.z, 4, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        if (t == SPEARS_LAUNCH && target != null) {
            int count = this.isSkyPhase() ? 5 : 3;
            Vec3 from = this.position().add(0.0D, this.getBbHeight() * 0.9D, 0.0D);
            Vec3 aim = target.getEyePosition().subtract(0.0D, 0.4D, 0.0D).subtract(from).normalize();
            for (int i = 0; i < count; i++) {
                float spread = (i - (count - 1) / 2.0F) * 0.2F;
                this.bolts.add(new Bolt(from, aim.yRot(spread).scale(1.3D), 9.0F, false));
            }
            this.playSound(SoundEvents.TRIDENT_THROW.value(), 2.0F, 0.7F);
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.5F);
        }
        if (t >= SPEARS_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Feathers: three volleys of glowing feathers from the wings
    private void tickFeathers(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6D));
        if (target != null) {
            faceTowards(target.getEyePosition());
            if (t == 10 || t == 20 || t == 30) {
                Vec3 from = this.position().add(0.0D, this.getBbHeight() * 0.7D, 0.0D);
                Vec3 aim = target.getEyePosition().subtract(0.0D, 0.5D, 0.0D).subtract(from).normalize();
                for (int i = 0; i < 5; i++) {
                    float spread = (i - 2) * 0.28F + (this.random.nextFloat() - 0.5F) * 0.1F;
                    this.bolts.add(new Bolt(from.add(aim.yRot(Mth.HALF_PI).scale((i - 2) * 0.6D)), aim.yRot(spread).scale(1.0D), 6.0F, true));
                }
                this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5F, 1.6F);
            }
        }
        if (t >= FEATHERS_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Sword throw: the sword spins out to the target and back to his hand
    private void tickSwordThrow(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6D));
        if (target != null && t <= THROW_RELEASE) {
            faceTowards(target.getEyePosition());
        }
        if (t == THROW_RELEASE) {
            this.thrownPos = this.position().add(0.0D, this.getBbHeight() * 0.6D, 0.0D);
            this.thrownBack = false;
            this.thrownHits.clear();
            this.entityData.set(THROWN, this.thrownPos.toVector3f());
            if (this.hasStolenSword()) {
                this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            this.playSound(SoundEvents.TRIDENT_THROW.value(), 2.0F, 0.5F);
        }
        if (t > THROW_RELEASE && !this.isSwordThrown() || t >= THROW_DURATION) {
            catchSword();
            this.setState(STATE_IDLE);
        }
    }

    private void tickThrownSword(ServerLevel level) {
        if (!this.isSwordThrown()) {
            return;
        }
        int flown = this.getAttackState() == STATE_SWORD_THROW ? this.stateTicks - THROW_RELEASE : THROW_OUT;
        Vec3 hand = this.position().add(0.0D, this.getBbHeight() * 0.6D, 0.0D);
        Vec3 goal;
        double speed;
        LivingEntity target = this.getTarget();
        if (!this.thrownBack && flown < THROW_OUT && target != null) {
            goal = target.getEyePosition().subtract(0.0D, 0.5D, 0.0D);
            speed = 1.1D;
        } else {
            if (!this.thrownBack) {
                this.thrownBack = true;
                this.thrownHits.clear();
            }
            goal = hand;
            speed = 1.3D;
        }
        Vec3 to = goal.subtract(this.thrownPos);
        this.thrownPos = to.length() <= speed ? goal : this.thrownPos.add(to.normalize().scale(speed));
        this.entityData.set(THROWN, this.thrownPos.toVector3f());
        level.sendParticles(this.hasStolenSword() ? BLUE_DUST : WHITE_DUST, this.thrownPos.x, this.thrownPos.y, this.thrownPos.z, 2, 0.2D, 0.2D, 0.2D, 0.0D);
        if (this.tickCount % 4 == 0) {
            level.playSound(null, this.thrownPos.x, this.thrownPos.y, this.thrownPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, this.getSoundSource(), 0.8F, 1.6F);
        }
        AABB area = new AABB(this.thrownPos, this.thrownPos).inflate(1.3D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            if (this.thrownHits.add(victim.getId())) {
                victim.hurt(this.damageSources().mobAttack(this), this.isSkyPhase() ? 12.0F : 10.0F);
            }
        }
        if (this.thrownBack && this.thrownPos.distanceToSqr(hand) < 1.0D) {
            catchSword();
        }
    }

    private void catchSword() {
        if (!this.isSwordThrown()) {
            return;
        }
        this.entityData.set(THROWN, new Vector3f(Float.NaN, 0.0F, 0.0F));
        if (!this.stolen.isEmpty()) {
            this.setItemSlot(EquipmentSlot.OFFHAND, this.stolen.copy());
        }
        this.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.0F, 1.2F);
    }

    // --- Steal: swoops on whoever carries the Ancient Sword and takes it
    private void tickSteal(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (!(target instanceof Player player) || !carriesAncientSword(player)) {
            this.setState(STATE_IDLE);
            return;
        }
        hoverAt(player.getEyePosition().subtract(0.0D, 1.6D, 0.0D), 1.0D);
        faceTowards(player.getEyePosition());
        if (t % 2 == 0) {
            level.sendParticles(BLUE_DUST, this.getX(), this.getY() + 1.4D, this.getZ(), 3, 0.4D, 0.6D, 0.4D, 0.0D);
        }
        if (this.distanceToSqr(player) < 4.0D * 4.0D) {
            steal(player);
            Vec3 away = this.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D);
            this.setDeltaMovement(away.lengthSqr() > 1.0E-4D ? away.normalize().scale(0.9D).add(0.0D, 0.5D, 0.0D) : new Vec3(0.0D, 0.6D, 0.0D));
            this.setState(STATE_IDLE);
            this.attackCooldown = 30;
            return;
        }
        if (t >= STEAL_DURATION) {
            this.stealCooldown = 200;
            this.setState(STATE_IDLE);
        }
    }

    /** True if {@code player} has the Ancient Sword equipped: worn as the pet or held in a hand. */
    public static boolean carriesAncientSword(Player player) {
        return Accessories.of(player).getStackInSlot(Accessories.BLADE).is(OtherSide.ANCIENT_SWORD.get())
                || player.getMainHandItem().is(OtherSide.ANCIENT_SWORD.get())
                || player.getOffhandItem().is(OtherSide.ANCIENT_SWORD.get());
    }

    /** Takes {@code player}'s Ancient Sword (the worn one first, which sends the pet away, else the one in hand). */
    public boolean steal(Player player) {
        if (this.hasStolenSword()) {
            return false;
        }
        ItemStack taken = ItemStack.EMPTY;
        var accessories = Accessories.of(player);
        if (accessories.getStackInSlot(Accessories.BLADE).is(OtherSide.ANCIENT_SWORD.get())) {
            taken = accessories.getStackInSlot(Accessories.BLADE).copy();
            accessories.setStackInSlot(Accessories.BLADE, ItemStack.EMPTY);
        } else {
            for (InteractionHand hand : InteractionHand.values()) {
                if (player.getItemInHand(hand).is(OtherSide.ANCIENT_SWORD.get())) {
                    taken = player.getItemInHand(hand).copy();
                    player.setItemInHand(hand, ItemStack.EMPTY);
                    break;
                }
            }
        }
        if (taken.isEmpty()) {
            return false;
        }
        this.stolen = taken;
        this.stolenFrom = player.getUUID();
        this.entityData.set(STOLEN, taken.copy());
        this.setItemSlot(EquipmentSlot.OFFHAND, taken.copy());
        player.displayClientMessage(Component.translatable("message.otherside.little_angel_stole").withStyle(ChatFormatting.RED), true);
        if (this.level() instanceof ServerLevel level) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, this.getSoundSource(), 1.5F, 0.6F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ALLAY_ITEM_TAKEN, this.getSoundSource(), 2.0F, 0.7F);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.1D);
        }
        return true;
    }

    /** Gives the stolen Ancient Sword back to whoever it was taken from (or drops it at {@code where}). */
    private void returnStolen(ServerLevel level, Vec3 where) {
        if (this.stolen.isEmpty()) {
            return;
        }
        ItemStack sword = this.stolen;
        this.stolen = ItemStack.EMPTY;
        this.entityData.set(STOLEN, ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        Player owner = this.stolenFrom != null ? level.getPlayerByUUID(this.stolenFrom) : null;
        this.stolenFrom = null;
        if (owner != null && owner.isAlive()) {
            owner.displayClientMessage(Component.translatable("message.otherside.little_angel_returned").withStyle(ChatFormatting.AQUA), true);
            if (owner.getInventory().add(sword)) {
                return;
            }
            where = owner.position();
        }
        ItemEntity item = new ItemEntity(level, where.x, where.y + 0.5D, where.z, sword);
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
    }

    // --- Ascend: seizes its target and carries everyone fighting near it up to the clouds
    private void tickAscend(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BELL_RESONATE, this.getSoundSource(), 3.0F, 0.7F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, this.getSoundSource(), 4.0F, 0.6F);
            for (int i = 0; i < 3; i++) {
                double a = Math.PI * 2.0D / 3.0D * i;
                thunder(level, this.position().add(Math.cos(a) * 6.0D, 0.0D, Math.sin(a) * 6.0D));
            }
            for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(CARRY_RANGE + 8.0D))) {
                nearby.displayClientMessage(Component.translatable("message.otherside.little_angel_ascend").withStyle(ChatFormatting.GOLD), true);
            }
        }
        if (t < ASCEND_GRAB) {
            if (target != null) {
                hoverAt(target.position().add(0.0D, 0.5D, 0.0D), 0.9D);
                faceTowards(target.getEyePosition());
            }
            return;
        }
        if (t == ASCEND_GRAB) {
            AngelBurst.send(level, this.position(), AngelBurst.GUST);
            this.captives.clear();
            List<ServerPlayer> taken = new ArrayList<>();
            if (target instanceof ServerPlayer player && isValidVictim(player)) {
                taken.add(player);
            }
            for (ServerPlayer near : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(CARRY_RANGE), this::isValidVictim)) {
                if (!taken.contains(near)) {
                    taken.add(near);
                }
            }
            for (ServerPlayer player : taken) {
                this.captives.put(player.getUUID(), player.position());
            }
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, this.getSoundSource(), 3.0F, 0.8F);
        }
        // Rising, holding everyone in front of it
        this.setDeltaMovement(0.0D, 0.6D, 0.0D);
        Vec3 front = Vec3.directionFromRotation(0.0F, this.getYRot()).scale(2.2D);
        int i = 0;
        for (ServerPlayer player : captivePlayers(level)) {
            Vec3 at = this.position().add(front).add(Vec3.directionFromRotation(0.0F, this.getYRot() + 90.0F).scale((i++ - 0.5D) * 1.2D)).add(0.0D, 0.8D, 0.0D);
            if (t < ASCEND_ARRIVE) {
                player.teleportTo(level, at.x, at.y, at.z, player.getYRot(), player.getXRot());
            }
            player.fallDistance = 0.0F;
        }
        if (t % 2 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 8, 0.6D, 1.0D, 0.6D, 0.05D);
            level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() - 0.5D, this.getZ(), 4, 0.6D, 0.2D, 0.6D, 0.05D);
        }
        if (t == ASCEND_ARRIVE) {
            buildSkyArena(level);
            Vec3 c = this.skyCenter;
            this.teleportTo(c.x, c.y + 4.0D, c.z);
            int n = 0;
            List<ServerPlayer> players = captivePlayers(level);
            for (ServerPlayer player : players) {
                double a = Math.PI * 2.0D * n++ / Math.max(1, players.size());
                double x = c.x + Math.cos(a) * 7.0D;
                double z = c.z + Math.sin(a) * 7.0D;
                float yaw = (float) (Mth.atan2(c.z - z, c.x - x) * Mth.RAD_TO_DEG) - 90.0F;
                player.teleportTo(level, x, c.y, z, yaw, 0.0F);
                player.fallDistance = 0.0F;
                player.displayClientMessage(Component.translatable("message.otherside.little_angel_sky").withStyle(ChatFormatting.AQUA), true);
            }
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 2.0D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_POWER_SELECT, this.getSoundSource(), 3.0F, 0.8F);
            for (int k = 0; k < 6; k++) {
                double a = Math.PI / 3.0D * k;
                thunder(level, c.add(Math.cos(a) * (SKY_RADIUS + 3), 0.0D, Math.sin(a) * (SKY_RADIUS + 3)));
            }
            this.entityData.set(SKY, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.BLUE);
            this.bossEvent.setCreateWorldFog(true);
        }
        if (t >= ASCEND_DURATION) {
            this.attackCooldown = 20;
            this.rainCooldown = 60;
            this.setState(STATE_IDLE);
        }
    }

    /** Lays the floor of clouds in the sky above where the fight was (only where there is air). */
    private void buildSkyArena(ServerLevel level) {
        int x = Mth.floor(this.getX());
        int z = Mth.floor(this.getZ());
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        int y = Math.min(level.getMaxBuildHeight() - 12, Math.max(ground, Mth.floor(this.getY())) + SKY_HEIGHT);
        this.skyCenter = new Vec3(x + 0.5D, y, z + 0.5D);
        BlockState cloud = OtherSide.HEAVENLY_CLOUD.get().defaultBlockState();
        for (int dx = -SKY_RADIUS; dx <= SKY_RADIUS; dx++) {
            for (int dz = -SKY_RADIUS; dz <= SKY_RADIUS; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > SKY_RADIUS + 0.4D) {
                    continue;
                }
                BlockPos pos = new BlockPos(x + dx, y - 1, z + dz);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, cloud.setValue(HeavenlyCloudBlock.RIM, r > SKY_RADIUS - 1.6D), Block.UPDATE_CLIENTS);
                    this.clouds.add(pos);
                }
            }
        }
    }

    /** Puts back on the clouds anyone carried up who fell off them. */
    private void catchFallers(ServerLevel level) {
        if (this.skyCenter == null || this.captives.isEmpty() || this.getAttackState() == STATE_ASCEND) {
            return;
        }
        for (ServerPlayer player : captivePlayers(level)) {
            if (player.getY() < this.skyCenter.y - FALL_CATCH) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                player.teleportTo(level, this.skyCenter.x + Math.cos(a) * 5.0D, this.skyCenter.y, this.skyCenter.z + Math.sin(a) * 5.0D, player.getYRot(), 0.0F);
                player.fallDistance = 0.0F;
                player.setDeltaMovement(Vec3.ZERO);
                player.hurt(this.damageSources().magic(), 4.0F);
                player.displayClientMessage(Component.translatable("message.otherside.little_angel_caught").withStyle(ChatFormatting.AQUA), true);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.3D, 0.8D, 0.3D, 0.05D);
            }
        }
    }

    private List<ServerPlayer> captivePlayers(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : this.captives.keySet()) {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                out.add(player);
            }
        }
        return out;
    }

    /** The height of the cloud floor's top, or the target's feet out of the sky. */
    private double floorY(@Nullable LivingEntity target) {
        return this.skyCenter != null ? this.skyCenter.y : target != null ? target.getY() : this.getY();
    }

    // --- Spear rain: circles of light under everyone, then spears falling on them
    private void tickSpearRain(ServerLevel level, int t, @Nullable LivingEntity target) {
        Vec3 above = (this.skyCenter != null ? this.skyCenter : target != null ? target.position() : this.position()).add(0.0D, 7.0D, 0.0D);
        hoverAt(above, 0.4D);
        if (t <= 36 && t % 6 == 0) {
            List<LivingEntity> marked = new ArrayList<>(captivePlayers(level));
            if (marked.isEmpty() && target != null) {
                marked.add(target);
            }
            for (LivingEntity victim : marked) {
                Vec3 at = new Vec3(victim.getX() + (this.random.nextDouble() - 0.5D) * 2.0D, floorY(victim), victim.getZ() + (this.random.nextDouble() - 0.5D) * 2.0D);
                this.strikes.add(new Strike(at, STRIKE_DELAY));
            }
            if (this.skyCenter != null) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double r = this.random.nextDouble() * (SKY_RADIUS - 2);
                this.strikes.add(new Strike(this.skyCenter.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r), STRIKE_DELAY));
            }
            this.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 1.4F);
        }
        if (t >= SPEAR_RAIN_DURATION) {
            this.rainCooldown = 260;
            this.setState(STATE_IDLE);
        }
    }

    private void tickStrikes(ServerLevel level) {
        Iterator<Strike> it = this.strikes.iterator();
        while (it.hasNext()) {
            Strike s = it.next();
            s.delay--;
            if (s.delay > 0) {
                if (s.delay % 4 == 0) {
                    ring(level, GOLD_DUST, s.pos.add(0.0D, 0.1D, 0.0D), 1.3D, 10);
                }
                if (s.delay == 5) {
                    level.sendParticles(ParticleTypes.END_ROD, s.pos.x, s.pos.y + 8.0D, s.pos.z, 8, 0.05D, 2.0D, 0.05D, 0.0D);
                }
                continue;
            }
            level.sendParticles(ParticleTypes.END_ROD, s.pos.x, s.pos.y + 2.5D, s.pos.z, 16, 0.05D, 2.5D, 0.05D, 0.02D);
            level.sendParticles(GOLD_DUST, s.pos.x, s.pos.y + 0.2D, s.pos.z, 12, 0.6D, 0.1D, 0.6D, 0.0D);
            level.playSound(null, s.pos.x, s.pos.y, s.pos.z, SoundEvents.TRIDENT_HIT, this.getSoundSource(), 1.4F, 0.8F);
            AABB area = new AABB(s.pos.x - 1.6D, s.pos.y - 0.5D, s.pos.z - 1.6D, s.pos.x + 1.6D, s.pos.y + 2.5D, s.pos.z + 1.6D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                victim.hurt(this.damageSources().indirectMagic(this, this), 10.0F);
            }
            it.remove();
        }
    }

    // --- Judgment: two beams of light sweep round the clouds at foot height; jump them
    private void tickJudgment(ServerLevel level, int t) {
        Vec3 center = this.skyCenter != null ? this.skyCenter : this.home;
        hoverAt(center.add(0.0D, 5.0D, 0.0D), 0.5D);
        double floor = center.y;
        if (t == 1) {
            this.beamAngle = this.random.nextFloat() * Mth.TWO_PI;
            this.beamHits.clear();
        }
        boolean live = t >= JUDGMENT_START;
        if (live) {
            this.beamAngle += 0.045F + 0.0004F * (t - JUDGMENT_START);
            if (t == JUDGMENT_START) {
                this.playSound(SoundEvents.BEACON_ACTIVATE, 3.0F, 0.6F);
            }
            if (t % 10 == 0) {
                this.playSound(SoundEvents.BEACON_AMBIENT, 2.5F, 1.4F);
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, center.x, floor + 2.0D, center.z, 2, 0.1D, 2.0D, 0.1D, 0.0D);
        for (int beam = 0; beam < 2; beam++) {
            double a = this.beamAngle + beam * Math.PI;
            Vec3 dir = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
            for (double d = 1.0D; d <= SKY_RADIUS; d += live ? 0.7D : 2.0D) {
                Vec3 p = center.add(dir.scale(d));
                level.sendParticles(live ? BLUE_DUST : GOLD_DUST, p.x, floor + 0.4D, p.z, 1, 0.0D, live ? 0.15D : 0.0D, 0.0D, 0.0D);
            }
            if (!live) {
                continue;
            }
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(SKY_RADIUS + 1.0D, 3.0D, SKY_RADIUS + 1.0D), this::isValidVictim)) {
                Vec3 rel = victim.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
                double along = rel.dot(dir);
                double across = Math.abs(rel.x * dir.z - rel.z * dir.x);
                boolean onFloor = victim.getY() - floor < 0.9D;
                int last = this.beamHits.getOrDefault(victim.getId(), -100);
                if (along > 0.0D && along <= SKY_RADIUS + 0.5D && across < 0.9D && onFloor && t - last >= 10) {
                    this.beamHits.put(victim.getId(), t);
                    victim.hurt(this.damageSources().indirectMagic(this, this), 9.0F);
                    launch(victim, dir.z * 0.6D, 0.4D, -dir.x * 0.6D);
                }
            }
        }
        if (t >= JUDGMENT_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Halo burst: dives onto the clouds and a ring of light runs out from where it lands; jump it
    private void tickHaloBurst(ServerLevel level, int t, @Nullable LivingEntity target) {
        double floor = floorY(target);
        if (t < 14) {
            Vec3 over = (target != null ? target.position() : this.position());
            hoverAt(new Vec3(over.x, floor + 7.0D, over.z), 0.6D);
            if (target != null) {
                faceTowards(target.getEyePosition());
            }
        } else if (t < BURST_IMPACT) {
            Vec3 down = new Vec3(this.getX(), floor, this.getZ());
            hoverAt(down, 1.4D);
        } else if (t == BURST_IMPACT) {
            this.setDeltaMovement(Vec3.ZERO);
            this.burstCenter = new Vec3(this.getX(), floor, this.getZ());
            this.burstRadius = 0.5F;
            AngelBurst.send(level, this.burstCenter, AngelBurst.SLAM);
            this.hitThisAttack.clear();
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), floor + 0.5D, this.getZ(), 2, 0.4D, 0.1D, 0.4D, 0.0D);
            level.sendParticles(ParticleTypes.FLASH, this.getX(), floor + 1.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, this.getX(), floor, this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 2.0F, 1.3F);
            level.playSound(null, this.getX(), floor, this.getZ(), SoundEvents.BELL_BLOCK, this.getSoundSource(), 3.0F, 0.5F);
            AABB close = this.getBoundingBox().inflate(3.0D, 0.5D, 3.0D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, close, this::isValidVictim)) {
                victim.hurt(this.damageSources().mobAttack(this), 12.0F);
                this.hitThisAttack.add(victim.getId());
            }
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (t >= BURST_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    private void tickBurst(ServerLevel level) {
        if (this.burstRadius < 0.0F) {
            return;
        }
        this.burstRadius += 0.55F;
        ring(level, BLUE_DUST, this.burstCenter.add(0.0D, 0.3D, 0.0D), this.burstRadius, Math.max(12, (int) (this.burstRadius * 6.0F)));
        ring(level, GOLD_DUST, this.burstCenter.add(0.0D, 0.7D, 0.0D), this.burstRadius, Math.max(8, (int) (this.burstRadius * 3.0F)));
        AABB area = new AABB(this.burstCenter, this.burstCenter).inflate(this.burstRadius + 1.0D, 2.0D, this.burstRadius + 1.0D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            double r = Math.sqrt(victim.distanceToSqr(this.burstCenter.x, victim.getY(), this.burstCenter.z));
            if (Math.abs(r - this.burstRadius) < 0.9D && victim.getY() - this.burstCenter.y < 0.8D && this.hitThisAttack.add(victim.getId())) {
                victim.hurt(this.damageSources().indirectMagic(this, this), 9.0F);
                Vec3 out = victim.position().subtract(this.burstCenter).multiply(1.0D, 0.0D, 1.0D);
                if (out.lengthSqr() > 1.0E-4D) {
                    out = out.normalize();
                    launch(victim, out.x * 0.8D, 0.35D, out.z * 0.8D);
                }
            }
        }
        if (this.burstRadius > SKY_RADIUS + 2) {
            this.burstRadius = -1.0F;
        }
    }

    // --- Spears and feathers in flight
    private void tickBolts(ServerLevel level) {
        Iterator<Bolt> it = this.bolts.iterator();
        while (it.hasNext()) {
            Bolt b = it.next();
            Vec3 next = b.pos.add(b.vel);
            var hit = level.clip(new ClipContext(b.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            boolean blocked = hit.getType() != HitResult.Type.MISS;
            if (blocked) {
                next = hit.getLocation();
            }
            for (int i = 0; i < 3; i++) {
                Vec3 p = b.pos.add(next.subtract(b.pos).scale(i / 3.0D));
                level.sendParticles(b.feather ? BLUE_DUST : GOLD_DUST, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            level.sendParticles(b.feather ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD, next.x, next.y, next.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            AABB sweep = new AABB(b.pos, next).inflate(0.6D);
            boolean struck = false;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, sweep, this::isValidVictim)) {
                victim.hurt(this.damageSources().mobProjectile(this, this), b.damage);
                struck = true;
                break;
            }
            b.pos = next;
            if (struck || blocked || --b.life <= 0) {
                if (struck || blocked) {
                    level.sendParticles(b.feather ? BLUE_DUST : GOLD_DUST, next.x, next.y, next.z, 6, 0.2D, 0.2D, 0.2D, 0.0D);
                }
                it.remove();
            }
        }
    }

    // --- Leaving: nobody left to fight; gives everything back and rises out of sight
    private void tickLeaving(ServerLevel level, int t) {
        if (t == 1) {
            releaseAll(level, this.home != null ? this.home : this.position());
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BELL_RESONATE, this.getSoundSource(), 2.0F, 1.5F);
        }
        this.setDeltaMovement(0.0D, 0.5D, 0.0D);
        if (t % 2 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(), 6, 0.4D, 1.0D, 0.4D, 0.05D);
        }
        if (t >= LEAVING_DURATION) {
            this.discard();
        }
    }

    /**
     * Ends the fight: brings everyone carried up back down to where they were taken from, takes the clouds away and
     * gives the stolen sword back. Done once.
     */
    private void releaseAll(ServerLevel level, Vec3 fallback) {
        if (this.released) {
            return;
        }
        this.released = true;
        catchSword();
        // The loot comes down where its foe (else the first one carried up) was taken from
        Vec3 landing = fallback;
        LivingEntity foe = this.getTarget();
        if (foe != null && this.captives.containsKey(foe.getUUID())) {
            landing = this.captives.get(foe.getUUID());
        } else if (!this.captives.isEmpty()) {
            landing = this.captives.values().iterator().next();
        }
        for (ServerPlayer player : captivePlayers(level)) {
            Vec3 back = this.captives.get(player.getUUID());
            player.teleportTo(level, back.x, back.y, back.z, player.getYRot(), player.getXRot());
            player.fallDistance = 0.0F;
            player.setDeltaMovement(Vec3.ZERO);
            level.sendParticles(ParticleTypes.END_ROD, back.x, back.y + 1.0D, back.z, 20, 0.3D, 1.0D, 0.3D, 0.05D);
        }
        if (this.skyCenter != null) {
            // What dropped on the clouds comes down too
            AABB sky = new AABB(this.skyCenter, this.skyCenter).inflate(SKY_RADIUS + 4.0D, 12.0D, SKY_RADIUS + 4.0D);
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, sky)) {
                item.teleportTo(landing.x, landing.y + 0.5D, landing.z);
            }
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, sky)) {
                orb.teleportTo(landing.x, landing.y + 0.5D, landing.z);
            }
        }
        this.captives.clear();
        clearClouds(level);
        returnStolen(level, landing);
        this.lastLanding = landing;
    }

    /** Where everyone was brought back down to (where the loot is dropped). */
    private Vec3 lastLanding = Vec3.ZERO;

    public Vec3 getLastLanding() {
        return this.lastLanding;
    }

    private void clearClouds(ServerLevel level) {
        Block cloud = OtherSide.HEAVENLY_CLOUD.get();
        for (BlockPos pos : this.clouds) {
            if (level.getBlockState(pos).is(cloud)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (this.random.nextInt(4) == 0) {
                    level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 2, 0.3D, 0.2D, 0.3D, 0.02D);
                }
            }
        }
        this.clouds.clear();
        this.skyCenter = null;
        this.entityData.set(SKY, false);
        this.bossEvent.setCreateWorldFog(false);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** A wide cut in front of it. */
    private void cut(ServerLevel level, float damage) {
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.7F);
        Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 center = this.position().add(0.0D, 2.6D, 0.0D);
        for (int i = -2; i <= 2; i++) {
            Vec3 p = center.add(look.yRot(i * 0.45F).scale(4.2D));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(BLUE_DUST, p.x, p.y, p.z, 2, 0.2D, 0.2D, 0.2D, 0.0D);
        }
        AABB area = this.getBoundingBox().inflate(CUT_REACH - 0.8D, 1.0D, CUT_REACH - 0.8D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            Vec3 to = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if ((to.lengthSqr() < 1.0E-4D || to.normalize().dot(look) > 0.2D) && this.hitThisAttack.add(victim.getId())) {
                victim.hurt(this.damageSources().mobAttack(this), damage);
                launch(victim, look.x * 0.7D, 0.3D, look.z * 0.7D);
            }
        }
    }

    /** A bolt of lightning that only looks and sounds like one (no fire, no harm). */
    private static void thunder(ServerLevel level, Vec3 at) {
        net.minecraft.world.entity.LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at.x, at.y, at.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2.0D * i / count;
            level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void hoverAt(Vec3 dest, double speed) {
        Vec3 delta = dest.subtract(this.position());
        double len = delta.length();
        Vec3 wanted = len > speed ? delta.scale(speed / len) : delta;
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6D).add(wanted.scale(0.4D)));
    }

    private void faceTowards(Vec3 point) {
        Vec3 d = point.subtract(this.getEyePosition());
        double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Mth.atan2(d.z, d.x) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, horizontal) * (180.0D / Math.PI));
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot(pitch);
    }

    private boolean isValidVictim(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        // (the abilities, not isCreative: the GameTests' stand-in players always call themselves creative)
        return !(entity instanceof Player player && (player.getAbilities().instabuild || player.isSpectator()));
    }

    private static void launch(LivingEntity victim, double x, double y, double z) {
        victim.setDeltaMovement(victim.getDeltaMovement().add(x, y, z));
        victim.hurtMarked = true;
    }

    // ---------------------------------------------------------------------
    // Damage handling
    // ---------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        int state = this.getAttackState();
        if (this.introHold > 0 || state == STATE_DESCENDING || state == STATE_ASCEND || state == STATE_LEAVING
                || (state == STATE_TELEPORT && this.stateTicks < TELEPORT_BLINK)) {
            return false;
        }
        if (!this.isSkyPhase()) {
            // The first half of the fight ends in the sky: it cannot be beaten on the ground
            amount = Math.min(amount, Math.max(0.0F, this.getHealth() - this.getMaxHealth() * 0.5F + 1.0F));
            if (amount <= 0.0F) {
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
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
    // Death: rises in light, then everyone is brought back down with the loot
    // ---------------------------------------------------------------------

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(0.0D, 0.03D, 0.0D);
        if (this.level() instanceof ServerLevel level) {
            if (this.deathTime == 1) {
                this.bolts.clear();
                this.strikes.clear();
                this.burstRadius = -1.0F;
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BELL_RESONATE, this.getSoundSource(), 3.0F, 0.5F);
            }
            if (this.deathTime == 1 || this.deathTime == 25 || this.deathTime == 45) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                thunder(level, this.position().add(Math.cos(a) * 5.0D, -3.0D, Math.sin(a) * 5.0D));
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_HURT, this.getSoundSource(), 3.0F, 0.6F);
            }
            if (this.deathTime % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.5D, this.getZ(), 6, 0.5D, 1.2D, 0.5D, 0.06D);
                level.sendParticles(GOLD_DUST, this.getX(), this.getY() + 1.5D, this.getZ(), 6, 0.6D, 1.2D, 0.6D, 0.0D);
            }
            if (this.deathTime >= DEATH_DURATION && !this.isRemoved()) {
                AngelBurst.send(level, this.position(), AngelBurst.DEATH);
                level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1.5D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.5D, this.getZ(), 80, 0.6D, 1.4D, 0.6D, 0.3D);
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TOTEM_USE, this.getSoundSource(), 2.0F, 0.8F);
                releaseAll(level, this.home != null ? this.home : this.position());
                Vec3 at = this.lastLanding;
                dropReward(level, at);
                ExperienceOrb.award(level, at, 600);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    /** The loot, where the players come back down. */
    private void dropReward(ServerLevel level, Vec3 at) {
        List<ItemStack> loot = new ArrayList<>();
        loot.add(new ItemStack(Items.DIAMOND, 4 + this.random.nextInt(4)));
        loot.add(new ItemStack(Items.GOLD_BLOCK, 2 + this.random.nextInt(3)));
        loot.add(new ItemStack(Items.GOLDEN_APPLE, 2));
        loot.add(new ItemStack(Items.FEATHER, 6 + this.random.nextInt(6)));
        loot.add(new ItemStack(com.marco.otherside.OtherSide.SERAPH_WING_ITEM.get())); // 1.58.0: its wing, to wear
        if (this.random.nextFloat() < 0.2F) {
            loot.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
        }
        if (this.random.nextFloat() < 0.4F) {
            loot.add(new ItemStack(Items.NETHERITE_SCRAP, 1 + this.random.nextInt(2)));
        }
        for (ItemStack stack : loot) {
            ItemEntity item = new ItemEntity(level, at.x, at.y + 0.5D, at.z, stack);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        // (the reward is dropped where everyone lands; see tickDeath)
    }

    @Override
    public void remove(RemovalReason reason) {
        // Taken away some other way (peaceful difficulty, a command): still give everything back
        if (!this.level().isClientSide && reason.shouldDestroy() && this.level() instanceof ServerLevel level) {
            releaseAll(level, this.home != null ? this.home : this.position());
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------------
    // Persistence & boss bar
    // ---------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("State", this.getAttackState() == STATE_DESCENDING || this.getAttackState() == STATE_LEAVING ? this.getAttackState() : STATE_IDLE);
        tag.putInt("StateTicks", this.stateTicks);
        if (this.home != null) {
            tag.putDouble("HomeX", this.home.x);
            tag.putDouble("HomeY", this.home.y);
            tag.putDouble("HomeZ", this.home.z);
        }
        if (!this.stolen.isEmpty()) {
            tag.put("Stolen", this.stolen.save(this.registryAccess()));
            if (this.stolenFrom != null) {
                tag.putUUID("StolenFrom", this.stolenFrom);
            }
        }
        if (this.skyCenter != null) {
            tag.putDouble("SkyX", this.skyCenter.x);
            tag.putDouble("SkyY", this.skyCenter.y);
            tag.putDouble("SkyZ", this.skyCenter.z);
            tag.put("Clouds", new LongArrayTag(this.clouds.stream().mapToLong(BlockPos::asLong).toArray()));
        }
        ListTag carried = new ListTag();
        for (Map.Entry<UUID, Vec3> e : this.captives.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", e.getKey());
            c.putDouble("X", e.getValue().x);
            c.putDouble("Y", e.getValue().y);
            c.putDouble("Z", e.getValue().z);
            carried.add(c);
        }
        tag.put("Captives", carried);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HomeX")) {
            this.home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        }
        if (tag.contains("State")) {
            this.entityData.set(STATE, tag.getInt("State"));
            this.stateTicks = tag.getInt("StateTicks");
        }
        if (tag.contains("Stolen")) {
            this.stolen = ItemStack.parseOptional(this.registryAccess(), tag.getCompound("Stolen"));
            this.stolenFrom = tag.hasUUID("StolenFrom") ? tag.getUUID("StolenFrom") : null;
            this.entityData.set(STOLEN, this.stolen.copy());
            this.setItemSlot(EquipmentSlot.OFFHAND, this.stolen.copy());
        }
        if (tag.contains("SkyX")) {
            this.skyCenter = new Vec3(tag.getDouble("SkyX"), tag.getDouble("SkyY"), tag.getDouble("SkyZ"));
            this.clouds.clear();
            for (long l : tag.getLongArray("Clouds")) {
                this.clouds.add(BlockPos.of(l));
            }
            this.entityData.set(SKY, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.BLUE);
            this.bossEvent.setCreateWorldFog(true);
        }
        this.captives.clear();
        for (Tag t : tag.getList("Captives", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            this.captives.put(c.getUUID("Id"), new Vec3(c.getDouble("X"), c.getDouble("Y"), c.getDouble("Z")));
        }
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
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BELL_RESONATE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    /** A spear of light falling from the sky at {@code pos} after {@code delay} ticks. */
    private static final class Strike {
        final Vec3 pos;
        int delay;

        Strike(Vec3 pos, int delay) {
            this.pos = pos;
            this.delay = delay;
        }
    }

    /** A thrown spear of light (gold) or a feather (blue), flying straight until it hits something. */
    private static final class Bolt {
        Vec3 pos;
        final Vec3 vel;
        final float damage;
        final boolean feather;
        int life = 40;

        Bolt(Vec3 pos, Vec3 vel, float damage, boolean feather) {
            this.pos = pos;
            this.vel = vel;
            this.damage = damage;
            this.feather = feather;
        }
    }
}
