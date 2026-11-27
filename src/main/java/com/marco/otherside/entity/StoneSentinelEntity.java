package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Stone Sentinel: a stone colossus armed only with a giant tower shield, guarding the portal temple on a mountain top. It stands still until a
 * player comes close, then fights:
 * <ul>
 *   <li><b>Shield:</b> it always turns to face its foe and the shield blocks everything from the front and sides.
 *       Only hits from <b>behind</b> land, and even those are blocked {@link #BLOCK_CHANCE 20%} of the time.</li>
 *   <li><b>Tired:</b> after a Shield Charge (and often after a Quake Slam) it drops to one knee, panting, and stops
 *       turning: the window to get behind it. Running the charge into a wall leaves it tired for longer, and
 *       parrying its bash with the Sentinel Shield staggers it the same way.</li>
 *   <li><b>Abilities:</b> Shield Bash (melee knockback), Shield Charge (straight rush), Quake Slam (shockwave that
 *       only hits those on the ground: jump it), Stone Spikes (a line of fangs; a ring as well when enraged).</li>
 *   <li><b>Fury</b> below half health: faster, red eyes, shorter cooldowns.</li>
 *   <li><b>Leash:</b> if it goes {@link #RETURN_AFTER_NO_HIT 1 minute} without hitting any mob (or loses every
 *       target) it walks back to its pedestal in the middle of the arena, heals and turns back into a statue.
 *       Dragged or knocked further than {@link #ARENA_RADIUS} blocks from it, it is pulled back there at once.</li>
 * </ul>
 * Drops the Sentinel Shield, which can parry, and the Portal Key, which opens its temple's portal to the Spirit
 * Dimension.
 */
public class StoneSentinelEntity extends Monster {

    public static final int STATE_DORMANT = 0;
    public static final int STATE_WAKING = 1;
    public static final int STATE_IDLE = 2;
    public static final int STATE_BASH = 3;
    public static final int STATE_CHARGE = 4;
    public static final int STATE_SLAM = 5;
    public static final int STATE_SPIKES = 6;
    public static final int STATE_TIRED = 7;
    public static final int STATE_RETURNING = 8;
    public static final int STATE_DYING = 9;

    public static final float BLOCK_CHANCE = 0.2F;
    public static final int WAKE_DURATION = 40;
    public static final int RETURN_AFTER_NO_HIT = 60 * 20;
    /** The temple arena around its pedestal: beyond this (or this far above/below) it is pulled back to the middle. */
    public static final double ARENA_RADIUS = 20.0D;
    public static final double ARENA_HEIGHT = 10.0D;
    public static final int TIRED_TICKS = 80;
    public static final int TIRED_WALL_TICKS = 140;
    public static final int BASH_HIT = 10;
    public static final int CHARGE_WINDUP = 15;
    public static final int CHARGE_TICKS = 40;
    public static final int SLAM_HIT = 20;
    public static final int SPIKES_CAST = 15;
    public static final int DEATH_TICKS = 50;
    public static final byte EVENT_BLOCK = 71;
    public static final int BLOCK_FLASH_TICKS = 10;
    /** Hits from within this angle of straight behind it land (dot product of facing and attacker direction). */
    private static final double BACK_DOT = -0.35D;
    private static final double WAKE_RANGE = 9.0D;
    private static final double TURN_SPEED = 25.0D;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(StoneSentinelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(StoneSentinelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TIRED_LENGTH = SynchedEntityData.defineId(StoneSentinelEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10
    ).setDarkenScreen(false);

    @Nullable
    private BlockPos homePos;
    private float homeYaw;
    private int stateTicks;
    private int attackCooldown = 30;
    private int bashCooldown;
    private int tiredFor = TIRED_TICKS;
    /** Ticks since it last hurt a player (5 minutes: it gives up and goes home). */
    private int ticksSinceHit;
    private int noTargetTicks;
    private int returnTicks;
    /** Ticks left of the intro cutscene after waking: it squares up to its foe but does not attack yet. */
    private int introHold;
    private int blockMessageCooldown;
    private Vec3 chargeDir = Vec3.ZERO;
    private final Set<Integer> chargeHits = new HashSet<>();
    // Client
    private int stateStart;
    private int blockFlash;

    public StoneSentinelEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 400;
        this.setPersistenceRequired();
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 360.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_DORMANT);
        builder.define(ENRAGED, false);
        builder.define(TIRED_LENGTH, TIRED_TICKS);
    }

    /** How long the next (or current) tired spell lasts; synced so the client stretches its panting to fit. */
    private void setTiredFor(int ticks) {
        this.tiredFor = ticks;
        this.entityData.set(TIRED_LENGTH, ticks);
    }

    /** Client and server: length of the tired spell, in ticks. */
    public int getTiredTicks() {
        return this.entityData.get(TIRED_LENGTH);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                p -> !this.isDormant() && this.getAttackState() != STATE_RETURNING));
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

    public boolean isTired() {
        return this.getAttackState() == STATE_TIRED;
    }

    public boolean isEnraged() {
        return this.entityData.get(ENRAGED);
    }

    public int getTicksSinceHit() {
        return this.ticksSinceHit;
    }

    @Nullable
    public BlockPos getHomePos() {
        return this.homePos;
    }

    public void setHomePos(BlockPos pos, float yaw) {
        this.homePos = pos.immutable();
        this.homeYaw = yaw;
    }

    private void setState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
    }

    /** Client: ticks (with partial tick) since the current state began. */
    public float getStateTime(float partialTick) {
        return this.tickCount - this.stateStart + partialTick;
    }

    /** Client: 1 right after the shield blocked a hit, fading to 0. */
    public float getBlockFlash(float partialTick) {
        return Math.max(0.0F, (this.blockFlash - partialTick) / BLOCK_FLASH_TICKS);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.stateStart = this.tickCount;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BLOCK) {
            this.blockFlash = BLOCK_FLASH_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && this.blockFlash > 0) {
            this.blockFlash--;
        }
    }

    /** The statue comes to life. */
    public void wakeUp(@Nullable LivingEntity cause) {
        if (!this.isDormant() || this.level().isClientSide) {
            return;
        }
        this.setState(STATE_WAKING);
        this.bossEvent.setVisible(true);
        this.ticksSinceHit = 0;
        this.noTargetTicks = 0;
        this.playSound(SoundEvents.STONE_BREAK, 2.0F, 0.5F);
        this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 2.0F, 0.4F);
        if (cause != null) {
            this.setTarget(cause);
        }
    }

    /** Knocked off balance (its bash was parried): it drops into the tired state at once. */
    public void stagger(int ticks) {
        int s = this.getAttackState();
        if (s == STATE_DORMANT || s == STATE_WAKING || s == STATE_DYING || s == STATE_RETURNING) {
            return;
        }
        this.setTiredFor(ticks);
        this.setState(STATE_TIRED);
        this.setDeltaMovement(Vec3.ZERO);
        this.playSound(SoundEvents.RAVAGER_STUNNED, 1.5F, 0.6F);
    }

    /** Called when one of its attacks hurts any mob (resets the 1 minute give-up timer). */
    public void onLandedHit() {
        this.ticksSinceHit = 0;
    }

    /** Test hook: pretend it has not hurt a player for {@code ticks}. */
    public void setTicksSinceHit(int ticks) {
        this.ticksSinceHit = ticks;
    }

    /** Test hook: start {@code state} now against {@code target}. */
    public void forceState(int state, @Nullable LivingEntity target) {
        if (target != null) {
            this.setTarget(target);
        }
        this.introHold = 0;
        this.setState(state);
    }

    /** True while the intro cutscene holds its attacks. */
    public boolean isInIntro() {
        return this.introHold > 0 || this.getAttackState() == STATE_WAKING;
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
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.bashCooldown > 0) this.bashCooldown--;
        if (this.blockMessageCooldown > 0) this.blockMessageCooldown--;

        int state = this.getAttackState();
        if (state == STATE_DORMANT) {
            tickDormant(level);
            return;
        }
        if (state == STATE_DYING) {
            return;
        }
        this.ticksSinceHit++;
        if (this.introHold > 0) {
            this.introHold--;
        }
        if (keepInArena(level)) {
            return;
        }

        if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && state == STATE_IDLE) {
            enterFury(level);
        }

        LivingEntity target = this.getTarget();
        if (target != null && (!target.isAlive() || target instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            this.setTarget(null);
            target = null;
        }
        this.noTargetTicks = target == null ? this.noTargetTicks + 1 : 0;
        if (state != STATE_RETURNING && state != STATE_WAKING
                && (this.ticksSinceHit > RETURN_AFTER_NO_HIT || this.noTargetTicks > 600)) {
            startReturn();
            state = STATE_RETURNING;
        }
        if (state == STATE_RETURNING) {
            tickReturn(level);
            return;
        }
        if (state != STATE_IDLE) {
            this.stateTicks++;
            if (state != STATE_CHARGE) {
                this.getNavigation().stop();
            }
            if (target != null && state != STATE_TIRED && state != STATE_CHARGE) {
                turnTowards(target.position(), TURN_SPEED);
            }
            tickState(level, state, target);
            return;
        }
        if (target == null) {
            this.getNavigation().stop();
            return;
        }

        // Always facing its foe: the shield covers the front
        turnTowards(target.position(), TURN_SPEED);
        if (this.introHold > 0) {
            // Intro cutscene still running: squares up without moving in
            this.getNavigation().stop();
            return;
        }
        double dist = this.distanceTo(target);
        double reach = this.getBbWidth() * 0.5D + target.getBbWidth() * 0.5D + 2.2D;
        if (dist < reach && this.bashCooldown <= 0) {
            this.setState(STATE_BASH);
            return;
        }
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        } else {
            chooseAttack(dist);
            if (this.getAttackState() != STATE_IDLE) {
                return;
            }
        }
        if (dist > reach - 0.5D) {
            this.getNavigation().moveTo(target, 1.0D);
        } else {
            this.getNavigation().stop();
        }
    }

    private void chooseAttack(double dist) {
        float roll = this.random.nextFloat();
        int next;
        if (dist > 7.0D) {
            next = roll < 0.55F ? STATE_CHARGE : STATE_SPIKES;
        } else if (dist > 3.5D) {
            next = roll < 0.45F ? STATE_SLAM : roll < 0.75F ? STATE_SPIKES : STATE_CHARGE;
        } else {
            next = roll < 0.6F ? STATE_SLAM : STATE_SPIKES;
        }
        this.setState(next);
        this.attackCooldown = this.isEnraged() ? 35 : 60;
    }

    private void enterFury(ServerLevel level) {
        this.entityData.set(ENRAGED, true);
        this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.3D);
        for (ServerPlayer player : this.bossEvent.getPlayers()) {
            player.displayClientMessage(Component.translatable("message.otherside.sentinel_fury"), true);
        }
        this.playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 3.0D, this.getZ(), 20, 0.5D, 0.3D, 0.5D, 0.0D);
    }

    /** Yaw toward {@code point}, turning at most {@code maxTurn} degrees this tick (body, head and look together). */
    private void turnTowards(Vec3 point, double maxTurn) {
        double dx = point.x - this.getX();
        double dz = point.z - this.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) {
            return;
        }
        float want = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float yaw = Mth.approachDegrees(this.getYRot(), want, (float) (this.isEnraged() ? maxTurn * 1.3D : maxTurn));
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private Vec3 forward() {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
    }

    private void tickDormant(ServerLevel level) {
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        if (this.homePos != null) {
            this.setYRot(this.homeYaw);
            this.yBodyRot = this.homeYaw;
            this.yHeadRot = this.homeYaw;
        }
        if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(8.0F);
        }
        if (this.tickCount % 10 == 0) {
            Player player = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), WAKE_RANGE,
                    e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && this.hasLineOfSight(p));
            if (player != null) {
                this.wakeUp(player);
            }
        }
    }

    /**
     * Pulled out of its arena (knocked off the mountain, lured away, charged past the edge): it is put back in the
     * middle of it at once. Returns true if it was.
     */
    private boolean keepInArena(ServerLevel level) {
        if (this.homePos == null || this.tickCount % 10 != 0) {
            return false;
        }
        Vec3 home = Vec3.atBottomCenterOf(this.homePos);
        double dx = this.getX() - home.x;
        double dz = this.getZ() - home.z;
        if (dx * dx + dz * dz <= ARENA_RADIUS * ARENA_RADIUS && Math.abs(this.getY() - home.y) <= ARENA_HEIGHT) {
            return false;
        }
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.5D, this.getZ(), 30, 0.6D, 1.0D, 0.6D, 0.05D);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.teleportTo(home.x, home.y, home.z);
        this.fallDistance = 0.0F;
        level.sendParticles(ParticleTypes.CLOUD, home.x, home.y + 1.5D, home.z, 30, 0.6D, 1.0D, 0.6D, 0.05D);
        this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.5F);
        int state = this.getAttackState();
        if (state != STATE_RETURNING && state != STATE_IDLE) {
            this.setState(STATE_IDLE); // an attack in progress (a charge) ends where it lands
        }
        return true;
    }

    private void startReturn() {
        this.setState(STATE_RETURNING);
        this.setTarget(null);
        this.returnTicks = 0;
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.5F, 0.5F);
    }

    private void tickReturn(ServerLevel level) {
        if (this.homePos == null) {
            return;
        }
        this.returnTicks++;
        Vec3 home = Vec3.atBottomCenterOf(this.homePos);
        if (this.returnTicks % 20 == 1) {
            this.getNavigation().moveTo(home.x, home.y, home.z, 1.0D);
        }
        if (this.position().distanceToSqr(home) <= 2.5D || this.returnTicks > 400) {
            // Back on its pedestal (or stuck: it simply steps back into place) and turns to stone again
            if (this.position().distanceToSqr(home) > 2.5D) {
                level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.5D, this.getZ(), 30, 0.6D, 1.0D, 0.6D, 0.05D);
                this.teleportTo(home.x, home.y, home.z);
            }
            this.getNavigation().stop();
            this.setHealth(this.getMaxHealth());
            this.entityData.set(ENRAGED, false);
            var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.24D);
            this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            this.bossEvent.setVisible(false);
            this.ticksSinceHit = 0;
            this.introHold = 0;
            this.setState(STATE_DORMANT);
            this.playSound(SoundEvents.STONE_PLACE, 2.0F, 0.5F);
        }
    }

    private void tickState(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_WAKING -> {
                if (t % 4 == 0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                            this.getX(), this.getY() + 2.0D, this.getZ(), 10, 0.7D, 1.2D, 0.7D, 0.1D);
                }
                if (t == 25) {
                    this.playSound(SoundEvents.IRON_GOLEM_STEP, 2.0F, 0.4F);
                }
                if (t >= WAKE_DURATION) {
                    this.setState(STATE_IDLE);
                    this.attackCooldown = 30;
                    this.introHold = BossIntro.hold(this, "portal_guardian", BossIntro.PORTAL_GUARDIAN_TICKS - WAKE_DURATION);
                }
            }
            case STATE_BASH -> tickBash(level, t);
            case STATE_CHARGE -> tickCharge(level, t, target);
            case STATE_SLAM -> tickSlam(level, t);
            case STATE_SPIKES -> tickSpikes(level, t, target);
            case STATE_TIRED -> tickTired(level, t);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Shield Bash: pulls the shield back and rams it forward
    private void tickBash(ServerLevel level, int t) {
        if (t == 1) {
            this.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.5F, 0.5F);
        }
        if (t == BASH_HIT) {
            Vec3 fwd = forward();
            Vec3 center = this.position().add(fwd.scale(2.0D)).add(0.0D, 1.2D, 0.0D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(center, center).inflate(2.0D, 1.6D, 2.0D), this::isValidVictim)) {
                if (victim.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                    launch(victim, fwd.x * 1.6D, 0.5D, fwd.z * 1.6D);
                }
            }
            this.playSound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.5F);
            this.playSound(SoundEvents.ANVIL_LAND, 1.0F, 0.6F);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 2, 0.4D, 0.3D, 0.4D, 0.0D);
        }
        if (t >= 20) {
            this.setState(STATE_IDLE);
            this.bashCooldown = this.isEnraged() ? 20 : 30;
        }
    }

    // --- Shield Charge: digs in, then rushes straight ahead behind the shield; exhausted afterwards
    private void tickCharge(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t < CHARGE_WINDUP) {
            if (target != null) {
                turnTowards(target.position(), TURN_SPEED);
            }
            if (t % 3 == 0) {
                BlockState ground = level.getBlockState(this.blockPosition().below());
                if (!ground.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.1D, this.getZ(), 8, 0.6D, 0.1D, 0.6D, 0.1D);
                }
            }
            if (t == 1) {
                this.playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.8F);
            }
            return;
        }
        if (t == CHARGE_WINDUP) {
            this.chargeDir = forward();
            this.chargeHits.clear();
            this.playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.6F);
        }
        double speed = this.isEnraged() ? 0.85D : 0.7D;
        this.setDeltaMovement(this.chargeDir.x * speed, this.getDeltaMovement().y, this.chargeDir.z * speed);
        this.hasImpulse = true;
        if (t % 2 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2D, this.getZ(), 3, 0.5D, 0.1D, 0.5D, 0.02D);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.6D), this::isValidVictim)) {
            if (this.chargeHits.add(victim.getId())
                    && victim.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2F)) {
                launch(victim, this.chargeDir.x * 1.8D, 0.7D, this.chargeDir.z * 1.8D);
                this.playSound(SoundEvents.ANVIL_LAND, 1.2F, 0.8F);
            }
        }
        if (t > CHARGE_WINDUP + 2 && this.horizontalCollision) {
            // Rammed a wall: the impact leaves it dazed for longer
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX() + this.chargeDir.x, this.getY() + 1.5D, this.getZ() + this.chargeDir.z, 2, 0.3D, 0.5D, 0.3D, 0.0D);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.7F);
            this.playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.4F);
            this.setDeltaMovement(Vec3.ZERO);
            this.crackWhatItRammed(level);
            this.setTiredFor(TIRED_WALL_TICKS);
            this.setState(STATE_TIRED);
            return;
        }
        if (t >= CHARGE_WINDUP + CHARGE_TICKS) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setTiredFor(TIRED_TICKS);
            this.setState(STATE_TIRED);
        }
    }

    /**
     * 1.65.0: a charge run into a pillar (or the ring wall) of its arena cracks the stone it hit; stone already cracked
     * crumbles away. Only near its home (its own arena), and only the arena's stone.
     */
    public int crackWhatItRammed(ServerLevel level) {
        if (this.homePos == null) {
            return 0;
        }
        double reach = this.getBbWidth() * 0.5D + 0.6D;
        BlockPos front = BlockPos.containing(this.getX() + this.chargeDir.x * reach, this.getY(), this.getZ() + this.chargeDir.z * reach);
        int changed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(front.offset(-1, 0, -1), front.offset(1, 3, 1))) {
            double dx = pos.getX() + 0.5D - (this.homePos.getX() + 0.5D);
            double dz = pos.getZ() + 0.5D - (this.homePos.getZ() + 0.5D);
            if (dx * dx + dz * dz > (ARENA_RADIUS + 4.0D) * (ARENA_RADIUS + 4.0D)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.CRACKED_STONE_BRICKS)) {
                if (this.random.nextFloat() < 0.45F) {
                    level.destroyBlock(pos, false, this);
                    changed++;
                }
            } else if (state.is(Blocks.STONE_BRICKS) || state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.CHISELED_STONE_BRICKS)
                    || state.is(Blocks.POLISHED_ANDESITE)) {
                if (this.random.nextFloat() < 0.6F) {
                    level.setBlock(pos, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 3);
                    level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(state)); // its dust
                    changed++;
                }
            }
        }
        if (changed > 0) {
            this.playSound(SoundEvents.DEEPSLATE_BRICKS_BREAK, 2.0F, 0.6F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()),
                    front.getX() + 0.5D, this.getY() + 1.5D, front.getZ() + 0.5D, 40, 0.8D, 1.0D, 0.8D, 0.15D);
        }
        return changed;
    }

    /** Test hook: the way of its charge. */
    public void setChargeDir(Vec3 dir) {
        this.chargeDir = dir;
    }

    // --- Quake Slam: lifts the shield overhead and slams it down; the shockwave only hits those on the ground
    private void tickSlam(ServerLevel level, int t) {
        if (t == 1) {
            this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 2.0F, 0.5F);
        }
        double radius = this.isEnraged() ? 8.0D : 7.0D;
        if (t == SLAM_HIT) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.6F);
            this.playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.5F);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, 2.0D, radius), this::isValidVictim)) {
                if (!victim.onGround() || victim.distanceToSqr(this) > radius * radius) {
                    continue; // jumped over the shockwave
                }
                if (victim.hurt(this.damageSources().mobAttack(this), this.isEnraged() ? 12.0F : 10.0F)) {
                    Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                    push = push.lengthSqr() > 1.0E-4D ? push.normalize() : forward();
                    launch(victim, push.x * 0.8D, 0.7D, push.z * 0.8D);
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
                }
            }
        }
        if (t >= SLAM_HIT && t <= SLAM_HIT + 10) {
            // The shockwave ring rolling outwards
            double r = radius * (t - SLAM_HIT) / 10.0D;
            BlockState ground = level.getBlockState(this.blockPosition().below());
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.STONE.defaultBlockState() : ground);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2.0D * i / 24.0D;
                level.sendParticles(dust, this.getX() + Math.cos(a) * r, this.getY() + 0.2D, this.getZ() + Math.sin(a) * r, 2, 0.1D, 0.1D, 0.1D, 0.1D);
            }
        }
        if (t >= SLAM_HIT + 14) {
            if (this.random.nextFloat() < 0.5F) {
                this.setTiredFor(TIRED_TICKS);
                this.setState(STATE_TIRED);
            } else {
                this.setState(STATE_IDLE);
            }
        }
    }

    // --- Stone Spikes: drives the shield's edge into the ground; fangs of stone burst out toward the target
    private void tickSpikes(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            this.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.6F);
        }
        if (t == SPIKES_CAST) {
            this.playSound(SoundEvents.STONE_BREAK, 2.0F, 0.6F);
            Vec3 aim = target != null ? target.position() : this.position().add(forward().scale(10.0D));
            Vec3 d = aim.subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            Vec3 dir = d.lengthSqr() > 1.0E-4D ? d.normalize() : forward();
            float yaw = (float) Mth.atan2(dir.z, dir.x);
            for (int i = 0; i < 14; i++) {
                double dist = 1.8D + i * 1.15D;
                spawnFang(level, this.getX() + dir.x * dist, this.getZ() + dir.z * dist, yaw, i * 2);
            }
            if (this.isEnraged() && target != null) {
                for (int i = 0; i < 8; i++) {
                    float a = (float) (Math.PI * 2.0D * i / 8.0D);
                    spawnFang(level, target.getX() + Mth.cos(a) * 2.2D, target.getZ() + Mth.sin(a) * 2.2D, a, 8);
                }
            }
        }
        if (t >= SPIKES_CAST + 15) {
            this.setState(STATE_IDLE);
        }
    }

    private void spawnFang(ServerLevel level, double x, double z, float yaw, int warmup) {
        BlockPos pos = BlockPos.containing(x, this.getY() + 1.0D, z);
        // Find the ground near the sentinel's level
        for (int dy = 0; dy < 5 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); dy++) {
            pos = pos.below();
        }
        level.addFreshEntity(new EvokerFangs(level, x, pos.getY(), z, yaw, warmup, this));
    }

    // --- Tired: on one knee, panting, shield on the ground; it does not turn (the chance to get behind it)
    private void tickTired(ServerLevel level, int t) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        if (t == 1) {
            this.playSound(SoundEvents.RAVAGER_STUNNED, 1.5F, 0.6F);
        }
        if (t % 12 == 0) {
            Vec3 head = this.position().add(forward().scale(0.6D)).add(0.0D, 2.6D, 0.0D);
            level.sendParticles(ParticleTypes.CLOUD, head.x, head.y, head.z, 3, 0.15D, 0.05D, 0.15D, 0.02D);
            this.playSound(SoundEvents.HORSE_BREATHE, 1.5F, 0.5F);
        }
        if (t >= this.tiredFor) {
            this.setState(STATE_IDLE);
            this.attackCooldown = 20;
            this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.5F, 0.6F);
        }
    }

    boolean isValidVictim(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        return !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    private static void launch(LivingEntity victim, double x, double y, double z) {
        victim.setDeltaMovement(victim.getDeltaMovement().add(x, y, z));
        victim.hurtMarked = true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity) {
            onLandedHit();
        }
        return hit;
    }

    // ---------------------------------------------------------------------
    // The shield: only hits from behind get through, and 20% of those are blocked too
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
            blockFeedback(source, attacker, false);
            return false; // still stone
        }
        if (state == STATE_RETURNING && attacker instanceof Player) {
            this.setState(STATE_IDLE); // turns back to fight
            this.ticksSinceHit = 0;
        }
        if (attacker instanceof Player player && !player.isCreative() && this.getTarget() == null) {
            this.setTarget(player);
        }
        boolean fromBehind = isFromBehind(source);
        if (!fromBehind || this.random.nextFloat() < BLOCK_CHANCE) {
            blockFeedback(source, attacker, fromBehind);
            return false;
        }
        return super.hurt(source, amount);
    }

    /** True when the damage comes from behind the sentinel (where its shield does not reach). */
    public boolean isFromBehind(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return false; // no direction (fire, poison...): the stone shrugs it off
        }
        Vec3 to = from.subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
        if (to.lengthSqr() < 1.0E-4D) {
            return false;
        }
        return to.normalize().dot(forward()) <= BACK_DOT;
    }

    private void blockFeedback(DamageSource source, @Nullable LivingEntity attacker, boolean fromBehind) {
        this.level().broadcastEntityEvent(this, EVENT_BLOCK);
        this.playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.6F + this.random.nextFloat() * 0.2F);
        this.playSound(SoundEvents.STONE_HIT, 1.0F, 0.5F);
        if (this.level() instanceof ServerLevel level) {
            Vec3 at = this.position().add(forward().scale(fromBehind ? -0.8D : 1.2D)).add(0.0D, 1.6D, 0.0D);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.4D, 0.5D, 0.4D, 0.2D);
        }
        if (attacker instanceof ServerPlayer player && this.blockMessageCooldown <= 0 && !this.isDormant()) {
            player.displayClientMessage(Component.translatable(fromBehind ? "message.otherside.sentinel_blocked_back" : "message.otherside.sentinel_blocked"), true);
            this.blockMessageCooldown = 60;
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------------
    // Death: crumbles to rubble
    // ---------------------------------------------------------------------

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (this.dead && !this.level().isClientSide) {
            this.setState(STATE_DYING);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        BlockParticleOption stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState());
        if (this.deathTime % 2 == 0) {
            level.sendParticles(stone, this.getX(), this.getY() + 1.8D, this.getZ(), 12, 0.7D, 1.2D, 0.7D, 0.1D);
        }
        if (this.deathTime % 8 == 0) {
            this.playSound(SoundEvents.STONE_BREAK, 1.5F, 0.5F + this.random.nextFloat() * 0.3F);
        }
        if (this.deathTime >= DEATH_TICKS && !this.isRemoved()) {
            level.sendParticles(stone, this.getX(), this.getY() + 1.0D, this.getZ(), 120, 1.0D, 1.0D, 1.0D, 0.25D);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.6F);
            this.playSound(SoundEvents.DEEPSLATE_BREAK, 2.0F, 0.4F);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        this.spawnAtLocation(new ItemStack(OtherSide.SENTINEL_SHIELD.get()));
        this.spawnAtLocation(new ItemStack(OtherSide.PORTAL_KEY.get()));
        this.spawnAtLocation(new ItemStack(Items.EMERALD, 4 + this.random.nextInt(5)));
        this.spawnAtLocation(new ItemStack(Items.GOLD_INGOT, 3 + this.random.nextInt(4)));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 1 + this.random.nextInt(2)));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.6F);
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
            this.entityData.set(STATE, STATE_IDLE);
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
