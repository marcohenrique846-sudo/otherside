package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Ancient Blade: a giant sword planted in the Stone Temple dais. Right-clicking it pulls it out of the
 * stone and starts the fight; awake, it flies around its target and cycles through sword techniques.
 * With no one left to fight it flies home and plants itself back into the stone, fully healed.
 */
public class AncientBladeEntity extends Monster {

    // Attack states (synced to the client to drive the model animations)
    public static final int STATE_DORMANT = 0;
    public static final int STATE_AWAKENING = 1;
    public static final int STATE_IDLE = 2;
    public static final int STATE_SLASH = 3;
    public static final int STATE_LUNGE_WINDUP = 4;
    public static final int STATE_LUNGING = 5;
    public static final int STATE_STUCK_WALL = 6;
    public static final int STATE_SPIN = 7;
    public static final int STATE_PLUNGE = 8;
    public static final int STATE_STUCK_GROUND = 9;
    public static final int STATE_RAIN = 10;
    public static final int STATE_WAVES = 11;
    public static final int STATE_FURY = 12;
    public static final int STATE_RETURNING = 13;

    public static final int AWAKEN_DURATION = 50;
    public static final int SLASH_DURATION = 18;
    public static final int SLASH_HIT = 10;
    public static final int LUNGE_WINDUP = 20;
    public static final int LUNGE_DURATION = 16;
    public static final int STUCK_DURATION = 60;
    public static final int SPIN_DURATION = 70;
    /** Height (blocks above the entity origin) of the blade while it spins flat. */
    public static final double SPIN_HEIGHT = 1.1D;
    public static final int PLUNGE_RISE = 25;
    public static final int PLUNGE_HOVER = 12;
    public static final int RAIN_DURATION = 50;
    public static final int STRIKE_DELAY = 24;
    public static final int WAVES_DURATION = 32;
    public static final int FURY_DURATION = 60;
    public static final int DEATH_DURATION = 50;
    /** Ticks without a target before the blade flies home and plants itself again. */
    public static final int RETURN_DELAY = 300;
    /** Damage multiplier while the blade is stuck in a wall or in the ground. */
    public static final float STUCK_DAMAGE_MULTIPLIER = 1.5F;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(AncientBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(AncientBladeEntity.class, EntityDataSerializers.BOOLEAN);
    /** The middle of its arena (where it is planted), for the arena's lights on the client. */
    private static final EntityDataAccessor<java.util.Optional<BlockPos>> HOME = SynchedEntityData.defineId(AncientBladeEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private static final double LEASH_RADIUS = 40.0D;
    private static final double HOVER_HEIGHT = 1.0D;
    private static final ParticleOptions STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState());

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.NOTCHED_12
    ).setDarkenScreen(true);

    @Nullable
    private Vec3 home;
    private int stateTicks;
    /** Ticks it rests between techniques (3.5 s; 2 s in fury), and between rains of blades (20 s; 14 s in fury). */
    public static final int ATTACK_COOLDOWN = 70;
    public static final int ENRAGED_ATTACK_COOLDOWN = 40;
    public static final int RAIN_COOLDOWN = 400;
    public static final int ENRAGED_RAIN_COOLDOWN = 280;

    private int attackCooldown = 40;
    private int rainCooldown = 120;
    private int noTargetTicks;
    /** Ticks left of the intro cutscene: the blade hovers over the dais and does not attack yet. */
    private int introHold;
    private float orbitAngle;
    private Vec3 lungeDirection = Vec3.ZERO;
    private Vec3 plungeTarget = Vec3.ZERO;
    private double plungeHeight = 9.0D;
    private final Set<Integer> hitThisAttack = new HashSet<>();
    private final List<Strike> strikes = new ArrayList<>();
    private final List<SlashWave> waves = new ArrayList<>();

    // Client-side: tick on which the current state began, used by the model
    private int clientStateStart;

    public AncientBladeEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 350;
        this.setPersistenceRequired();
        this.setNoGravity(true);
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.ATTACK_DAMAGE, 11.0D)
                .add(Attributes.ARMOR, 16.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_DORMANT);
        builder.define(ENRAGED, false);
        builder.define(HOME, java.util.Optional.empty());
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

    public boolean isEnraged() {
        return this.entityData.get(ENRAGED);
    }

    public boolean isDormant() {
        return this.getAttackState() == STATE_DORMANT;
    }

    /** Out of the stone and able to fight (not dormant, not being pulled out). */
    public boolean isAwake() {
        int state = this.getAttackState();
        return state != STATE_DORMANT && state != STATE_AWAKENING;
    }

    public boolean isStuck() {
        int state = this.getAttackState();
        return state == STATE_STUCK_WALL || state == STATE_STUCK_GROUND;
    }

    /** True while the intro cutscene holds the blade's attacks. */
    public boolean isInIntro() {
        return this.introHold > 0 || this.getAttackState() == STATE_AWAKENING;
    }

    public int getPendingStrikes() {
        return this.strikes.size();
    }

    @Nullable
    public Vec3 getHome() {
        return this.home;
    }

    /** Where it is planted (the middle of its arena), on both sides: the server's home, or where it stands if planted. */
    @Nullable
    public Vec3 getArenaCenter() {
        java.util.Optional<BlockPos> synced = this.entityData.get(HOME);
        if (synced.isPresent()) {
            return Vec3.atBottomCenterOf(synced.get());
        }
        return this.isDormant() ? this.position() : null;
    }

    /** Client-side: ticks (with partial tick) elapsed in the current state. */
    public float getStateAge(float ageInTicks) {
        return ageInTicks - this.clientStateStart;
    }

    private void setState(int state) {
        int previous = this.getAttackState();
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
        this.hitThisAttack.clear();
        if ((previous == STATE_DORMANT) != (state == STATE_DORMANT)) {
            this.refreshDimensions();
        }
    }

    /** Starts a technique directly (used by GameTests). */
    public void forceAttack(int state) {
        this.setState(state);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.clientStateStart = this.tickCount;
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions dims = super.getDefaultDimensions(pose);
        // Planted: the lower part of the blade is buried in the stone
        return this.isDormant() ? dims.scale(1.0F, 0.72F) : dims;
    }

    // ---------------------------------------------------------------------
    // Awakening: right-click the planted sword
    // ---------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.isDormant()) {
            return super.mobInteract(player, hand);
        }
        if (!this.level().isClientSide && !player.isSpectator()) {
            this.awaken(player);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    /** Pulls the blade out of the stone; {@code player} becomes its first target. */
    public void awaken(@Nullable Player player) {
        if (!this.isDormant() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.home == null) {
            this.home = this.position();
        }
        this.setState(STATE_AWAKENING);
        this.bossEvent.setVisible(true);
        if (player != null && !player.isCreative()) {
            this.setTarget(player);
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BELL_RESONATE, this.getSoundSource(), 2.0F, 0.6F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_BREAK, this.getSoundSource(), 2.0F, 0.5F);
        for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(32.0D))) {
            nearby.displayClientMessage(Component.translatable("message.otherside.blade_awakens"), true);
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
        this.entityData.set(HOME, java.util.Optional.of(BlockPos.containing(this.home)));

        int state = this.getAttackState();
        if (state == STATE_DORMANT) {
            tickDormant(level);
            return;
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.introHold > 0) {
            this.introHold--;
        }
        if (this.rainCooldown > 0) {
            this.rainCooldown--;
        }
        tickStrikes(level);
        tickWaves(level);

        // Phase 2 at 50% HP
        if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && state == STATE_IDLE) {
            this.setState(STATE_FURY);
            state = STATE_FURY;
        }

        LivingEntity target = this.getTarget();
        boolean hasTarget = target != null && target.isAlive() && isValidVictim(target);
        if (!hasTarget) {
            this.setTarget(null);
            target = null;
        }

        if (state == STATE_AWAKENING || state == STATE_RETURNING) {
            this.stateTicks++;
            if (state == STATE_AWAKENING) {
                tickAwakening(level, this.stateTicks);
            } else {
                tickReturning(level, hasTarget);
            }
            return;
        }

        handleLeash(level);

        if (!hasTarget) {
            this.noTargetTicks++;
            if (state == STATE_IDLE) {
                hoverAt(this.home.add(0.0D, 3.0D, 0.0D), 0.25D);
                if (this.noTargetTicks >= RETURN_DELAY) {
                    this.setState(STATE_RETURNING);
                }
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
            // Intro cutscene still running: pose above the dais, facing the challenger
            hoverAt(this.home.add(0.0D, 3.0D, 0.0D), 0.25D);
            faceTowards(target.position());
            return;
        }

        // Idle: orbit the target, facing it
        this.orbitAngle += this.isEnraged() ? 0.045F : 0.03F;
        double radius = 5.0D;
        Vec3 orbit = new Vec3(target.getX() + Math.cos(this.orbitAngle) * radius,
                target.getY() + HOVER_HEIGHT, target.getZ() + Math.sin(this.orbitAngle) * radius);
        hoverAt(orbit, this.isEnraged() ? 0.45D : 0.35D);
        faceTowards(target.position());

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }
        chooseAttack(target);
    }

    private void tickDormant(ServerLevel level) {
        this.setDeltaMovement(Vec3.ZERO);
        this.setTarget(null);
        if (this.home != null && this.position().distanceToSqr(this.home) > 0.01D) {
            this.setPos(this.home.x, this.home.y, this.home.z);
        }
        if (this.tickCount % 40 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 2.6D, this.getZ(), 6, 0.4D, 0.6D, 0.4D, 0.4D);
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(5.0D), p -> !p.isSpectator())) {
                player.displayClientMessage(Component.translatable("message.otherside.blade_hint"), true);
            }
        }
        if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(10.0F);
        }
    }

    private void chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target));
        boolean enraged = this.isEnraged();
        float roll = this.random.nextFloat();
        int next;
        if (dist < 4.5D && roll < 0.55F) {
            next = roll < 0.35F ? STATE_SLASH : STATE_SPIN;
        } else {
            float pick = this.random.nextFloat();
            if (this.rainCooldown <= 0 && pick < 0.25F) {
                next = STATE_RAIN;
            } else if (pick < 0.5F) {
                next = STATE_LUNGE_WINDUP;
            } else if (pick < 0.7F) {
                next = STATE_WAVES;
            } else if (pick < 0.88F) {
                next = STATE_PLUNGE;
            } else {
                next = STATE_SPIN;
            }
        }
        this.setState(next);
        this.attackCooldown = enraged ? ENRAGED_ATTACK_COOLDOWN : ATTACK_COOLDOWN;
    }

    private void tickState(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_SLASH -> tickSlash(level, t, target);
            case STATE_LUNGE_WINDUP -> tickLungeWindup(level, t, target);
            case STATE_LUNGING -> tickLunging(level, t);
            case STATE_STUCK_WALL, STATE_STUCK_GROUND -> tickStuck(level, t);
            case STATE_SPIN -> tickSpin(level, t, target);
            case STATE_PLUNGE -> tickPlunge(level, t, target);
            case STATE_RAIN -> tickRain(level, t, target);
            case STATE_WAVES -> tickWaves(level, t, target);
            case STATE_FURY -> tickFury(level, t, target);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Awakening: shakes free of the stone, then rises above the dais
    private void tickAwakening(ServerLevel level, int t) {
        if (t < 30) {
            this.setDeltaMovement(Vec3.ZERO);
            if (t % 2 == 0) {
                level.sendParticles(STONE, this.getX(), this.getY() + 0.1D, this.getZ(), 8, 0.4D, 0.1D, 0.4D, 0.15D);
            }
            if (t % 6 == 0) {
                this.playSound(SoundEvents.STONE_BREAK, 1.5F, 0.6F + t * 0.01F);
            }
        } else {
            if (t == 30) {
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, this.getSoundSource(), 1.5F, 0.6F);
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, this.getSoundSource(), 2.0F, 0.7F);
                level.sendParticles(STONE, this.getX(), this.getY() + 0.2D, this.getZ(), 50, 0.6D, 0.2D, 0.6D, 0.3D);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, this.getX(), this.getY() + 1.0D, this.getZ(), 4, 1.0D, 0.2D, 1.0D, 0.0D);
            }
            hoverAt(this.home.add(0.0D, 3.0D, 0.0D), 0.3D);
            if (t % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.5D, this.getZ(), 3, 0.2D, 1.0D, 0.2D, 0.02D);
            }
        }
        if (t >= AWAKEN_DURATION) {
            this.attackCooldown = 20;
            this.introHold = BossIntro.hold(this, "ancient_blade", BossIntro.ANCIENT_BLADE_TICKS - AWAKEN_DURATION);
            this.setState(STATE_IDLE);
        }
    }

    // --- Slash: rushes in and cuts in a wide arc in front of it
    private void tickSlash(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null && t < SLASH_HIT) {
            Vec3 toward = target.position().add(0.0D, 0.5D, 0.0D);
            Vec3 offset = this.position().subtract(toward).multiply(1.0D, 0.0D, 1.0D);
            Vec3 dest = offset.lengthSqr() > 1.0E-4D ? toward.add(offset.normalize().scale(2.0D)) : toward;
            hoverAt(dest, 0.7D);
            faceTowards(target.position());
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.5D));
        }
        if (t == SLASH_HIT) {
            this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
            Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
            Vec3 center = this.position().add(0.0D, 1.5D, 0.0D);
            for (int i = -2; i <= 2; i++) {
                Vec3 p = center.add(look.yRot(i * 0.45F).scale(2.4D));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            float damage = this.isEnraged() ? 14.0F : 11.0F;
            AABB area = this.getBoundingBox().inflate(3.5D, 0.5D, 3.5D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                Vec3 to = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                if (to.lengthSqr() < 1.0E-4D || to.normalize().dot(look) > 0.3D) {
                    victim.hurt(this.damageSources().mobAttack(this), damage);
                    launch(victim, look.x * 0.8D, 0.3D, look.z * 0.8D);
                }
            }
        }
        if (t >= SLASH_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Lunge: backs off aiming at the target, locks the direction and dashes through
    private void tickLungeWindup(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null && t < LUNGE_WINDUP - 4) {
            Vec3 aim = target.getEyePosition().subtract(this.getBladeCenter());
            Vec3 back = aim.multiply(1.0D, 0.0D, 1.0D);
            if (back.lengthSqr() > 1.0E-4D) {
                this.setDeltaMovement(back.normalize().scale(-0.12D).add(0.0D, 0.03D, 0.0D));
            }
            if (aim.lengthSqr() > 1.0E-4D) {
                this.lungeDirection = aim.normalize();
            }
            faceTowards(target.getEyePosition());
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (t % 3 == 0) {
            Vec3 tip = this.getBladeCenter().add(this.lungeDirection.scale(2.0D));
            level.sendParticles(ParticleTypes.END_ROD, tip.x, tip.y, tip.z, 2, 0.1D, 0.1D, 0.1D, 0.01D);
        }
        if (t == 1) {
            this.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.5F);
        }
        if (t >= LUNGE_WINDUP) {
            if (this.lungeDirection.lengthSqr() < 1.0E-4D) {
                this.setState(STATE_IDLE);
                return;
            }
            this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 2.0F, 1.4F);
            this.setState(STATE_LUNGING);
        }
    }

    private void tickLunging(ServerLevel level, int t) {
        double speed = this.isEnraged() ? 1.8D : 1.45D;
        this.setDeltaMovement(this.lungeDirection.scale(speed));
        Vec3 c = this.getBladeCenter();
        level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 4, 0.3D, 0.3D, 0.3D, 0.1D);

        float damage = this.isEnraged() ? 18.0F : 14.0F;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.8D), this::isValidVictim)) {
            if (this.hitThisAttack.add(victim.getId())) {
                victim.hurt(this.damageSources().mobAttack(this), damage);
                launch(victim, this.lungeDirection.x * 1.2D, 0.4D, this.lungeDirection.z * 1.2D);
                this.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.5F, 0.6F);
            }
        }

        if (t > 1 && (this.horizontalCollision || this.verticalCollision)) {
            // Rammed a wall or the floor: stuck and vulnerable
            this.setDeltaMovement(Vec3.ZERO);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, this.getSoundSource(), 1.6F, 0.8F);
            level.sendParticles(STONE, c.x, c.y, c.z, 40, 0.5D, 0.5D, 0.5D, 0.25D);
            this.setState(this.verticalCollision && !this.horizontalCollision ? STATE_STUCK_GROUND : STATE_STUCK_WALL);
            return;
        }
        if (t >= LUNGE_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    private void tickStuck(ServerLevel level, int t) {
        this.setDeltaMovement(Vec3.ZERO);
        if (t % 5 == 0) {
            Vec3 c = this.getBladeCenter();
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y + 1.0D, c.z, 5, 0.4D, 0.4D, 0.4D, 0.05D);
        }
        if (t % 15 == 0) {
            this.playSound(SoundEvents.CHAIN_HIT, 1.0F, 0.5F);
        }
        if (t >= STUCK_DURATION) {
            level.sendParticles(STONE, this.getX(), this.getY() + 0.5D, this.getZ(), 30, 0.5D, 0.3D, 0.5D, 0.2D);
            this.playSound(SoundEvents.STONE_BREAK, 1.5F, 0.7F);
            this.setDeltaMovement(0.0D, 0.4D, 0.0D);
            this.setState(STATE_IDLE);
        }
    }

    // --- Whirlwind: spins flat at waist height and chases the target
    private void tickSpin(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null) {
            Vec3 dest = new Vec3(target.getX(), target.getY() - 0.8D, target.getZ());
            hoverAt(dest, this.isEnraged() ? 0.32D : 0.24D);
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
        }
        if (t % 8 == 0) {
            this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.8F + this.random.nextFloat() * 0.3F);
            // The model lowers the flat-spinning blade to waist height
            Vec3 c = this.position().add(0.0D, SPIN_HEIGHT, 0.0D);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3.0D + t * 0.4D;
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x + Math.cos(a) * 2.2D, c.y, c.z + Math.sin(a) * 2.2D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            float damage = this.isEnraged() ? 8.0F : 6.0F;
            AABB area = new AABB(c, c).inflate(3.2D, 1.4D, 3.2D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                victim.hurt(this.damageSources().mobAttack(this), damage);
                Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    push = push.normalize().scale(0.6D);
                    launch(victim, push.x, 0.25D, push.z);
                }
            }
        }
        if (t >= SPIN_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Plunge: rises above the target, marks the ground and falls tip-first with a shockwave
    private void tickPlunge(ServerLevel level, int t, @Nullable LivingEntity target) {
        int dropStart = PLUNGE_RISE + PLUNGE_HOVER;
        if (t < dropStart) {
            if (target != null && t < dropStart - 4) {
                this.plungeTarget = new Vec3(target.getX(), findGroundY(level, target.getX(), target.getY(), target.getZ()), target.getZ());
                this.plungeHeight = Mth.clamp(headroom(level, this.plungeTarget, 14) - this.getBbHeight() - 0.3D, 2.0D, 9.0D);
            }
            Vec3 above = new Vec3(this.plungeTarget.x, this.plungeTarget.y + this.plungeHeight, this.plungeTarget.z);
            if (this.plungeTarget.equals(Vec3.ZERO)) {
                this.setState(STATE_IDLE);
                return;
            }
            hoverAt(above, 0.8D);
            if (t >= PLUNGE_RISE && t % 3 == 0) {
                ringParticles(level, ParticleTypes.SOUL_FIRE_FLAME, this.plungeTarget.add(0.0D, 0.1D, 0.0D), 2.5D, 14);
            }
            if (t == PLUNGE_RISE) {
                this.playSound(SoundEvents.PHANTOM_SWOOP, 2.0F, 0.5F);
            }
            return;
        }
        this.setDeltaMovement(0.0D, -2.0D, 0.0D);
        if (this.onGround() || this.verticalCollision || this.getY() <= this.plungeTarget.y + 0.05D || t > dropStart + 25) {
            plungeImpact(level);
            this.setState(STATE_STUCK_GROUND);
        }
    }

    private void plungeImpact(ServerLevel level) {
        this.setDeltaMovement(Vec3.ZERO);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 1.6F, 0.7F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, this.getSoundSource(), 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.3D, this.getZ(), 2, 0.5D, 0.1D, 0.5D, 0.0D);
        for (double r = 1.5D; r <= 6.0D; r += 1.5D) {
            ringParticles(level, STONE, this.position().add(0.0D, 0.2D, 0.0D), r, (int) (r * 8));
        }
        float damage = this.isEnraged() ? 19.0F : 15.0F;
        AABB area = this.getBoundingBox().inflate(6.0D, 2.0D, 6.0D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            double dist = Math.sqrt(victim.distanceToSqr(this.getX(), this.getY(), this.getZ()));
            if (dist > 6.0D) {
                continue;
            }
            float scale = (float) Mth.clamp(1.2D - dist / 6.0D, 0.35D, 1.0D);
            victim.hurt(this.damageSources().mobAttack(this), damage * scale);
            Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            push = push.lengthSqr() > 1.0E-4D ? push.normalize().scale(0.9D) : Vec3.ZERO;
            launch(victim, push.x, 0.6D, push.z);
        }
    }

    // --- Blade Rain: raises itself and calls spectral swords down around the target
    private void tickRain(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null) {
            hoverAt(new Vec3(this.getX(), target.getY() + 5.0D, this.getZ()), 0.3D);
            faceTowards(target.position());
        }
        if (t == 1) {
            this.playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 2.0F, 0.6F);
            this.rainCooldown = this.isEnraged() ? ENRAGED_RAIN_COOLDOWN : RAIN_COOLDOWN;
        }
        if (target != null && t >= 10 && t <= 34 && t % 3 == 1) {
            int count = this.isEnraged() ? 2 : 1;
            for (int i = 0; i < count; i++) {
                boolean onTarget = (t / 3 + i) % 3 == 0;
                double x = target.getX() + (onTarget ? 0.0D : (this.random.nextDouble() - 0.5D) * 12.0D);
                double z = target.getZ() + (onTarget ? 0.0D : (this.random.nextDouble() - 0.5D) * 12.0D);
                this.strikes.add(new Strike(new Vec3(x, findGroundY(level, x, target.getY(), z), z), STRIKE_DELAY));
            }
        }
        if (t >= RAIN_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    private void tickStrikes(ServerLevel level) {
        if (this.strikes.isEmpty()) {
            return;
        }
        float damage = this.isEnraged() ? 12.0F : 9.0F;
        Iterator<Strike> it = this.strikes.iterator();
        while (it.hasNext()) {
            Strike s = it.next();
            s.delay--;
            if (s.delay > 0) {
                if (s.delay % 4 == 0) {
                    ringParticles(level, ParticleTypes.SOUL_FIRE_FLAME, s.pos.add(0.0D, 0.1D, 0.0D), 1.3D, 8);
                }
                if (s.delay == 6) {
                    level.sendParticles(ParticleTypes.END_ROD, s.pos.x, s.pos.y + 6.0D, s.pos.z, 6, 0.05D, 1.5D, 0.05D, 0.0D);
                }
                continue;
            }
            level.sendParticles(ParticleTypes.END_ROD, s.pos.x, s.pos.y + 2.0D, s.pos.z, 12, 0.05D, 2.0D, 0.05D, 0.02D);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, s.pos.x, s.pos.y + 0.5D, s.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(STONE, s.pos.x, s.pos.y + 0.1D, s.pos.z, 10, 0.4D, 0.1D, 0.4D, 0.15D);
            level.playSound(null, s.pos.x, s.pos.y, s.pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, this.getSoundSource(), 1.2F, 0.7F);
            AABB area = new AABB(s.pos.x - 1.6D, s.pos.y - 0.5D, s.pos.z - 1.6D, s.pos.x + 1.6D, s.pos.y + 2.5D, s.pos.z + 1.6D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                victim.hurt(this.damageSources().indirectMagic(this, this), damage);
            }
            it.remove();
        }
    }

    // --- Slash Waves: cuts the air sending crescent waves that fly in a fan (two volleys in phase 2)
    private void tickWaves(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null) {
            faceTowards(target.position());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.6D));
        }
        boolean volley = t == 12 || (this.isEnraged() && t == 24);
        if (volley && target != null) {
            Vec3 origin = this.getBladeCenter();
            Vec3 dir = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(origin);
            if (dir.lengthSqr() > 1.0E-4D) {
                dir = dir.normalize();
                int count = this.isEnraged() ? 5 : 3;
                float spread = this.isEnraged() ? 0.35F : 0.4F;
                for (int i = 0; i < count; i++) {
                    float angle = (i - (count - 1) / 2.0F) * spread;
                    this.waves.add(new SlashWave(origin, dir.yRot(angle)));
                }
                this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
                this.playSound(SoundEvents.WITHER_SHOOT, 0.8F, 1.6F);
            }
        }
        if (t >= WAVES_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    private void tickWaves(ServerLevel level) {
        if (this.waves.isEmpty()) {
            return;
        }
        float damage = this.isEnraged() ? 10.0F : 8.0F;
        Iterator<SlashWave> it = this.waves.iterator();
        while (it.hasNext()) {
            SlashWave w = it.next();
            w.pos = w.pos.add(w.dir.scale(0.8D));
            w.life--;
            BlockPos bp = BlockPos.containing(w.pos);
            if (w.life <= 0 || !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) {
                level.sendParticles(ParticleTypes.CRIT, w.pos.x, w.pos.y, w.pos.z, 4, 0.2D, 0.2D, 0.2D, 0.1D);
                it.remove();
                continue;
            }
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, w.pos.x, w.pos.y, w.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            AABB area = new AABB(w.pos, w.pos).inflate(0.9D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                if (w.hit.add(victim.getId())) {
                    victim.hurt(this.damageSources().indirectMagic(this, this), damage);
                    launch(victim, w.dir.x * 0.5D, 0.2D, w.dir.z * 0.5D);
                }
            }
        }
    }

    // --- Phase transition: invulnerable spinning ascent, shockwave and a ring of falling blades
    private void tickFury(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 1) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.playSound(SoundEvents.WITHER_SPAWN, 1.5F, 1.4F);
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.blade_fury"), true);
            }
        }
        this.setDeltaMovement(0.0D, t < 40 ? 0.05D : 0.0D, 0.0D);
        if (t % 2 == 0) {
            Vec3 c = this.getBladeCenter();
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 6, 0.5D, 1.5D, 0.5D, 0.05D);
        }
        if (t == 40) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.5D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.8F);
            AABB area = this.getBoundingBox().inflate(10.0D, 5.0D, 10.0D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                push = push.lengthSqr() > 1.0E-4D ? push.normalize().scale(1.6D) : Vec3.ZERO;
                victim.hurt(this.damageSources().mobAttack(this), 6.0F);
                launch(victim, push.x, 0.6D, push.z);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
            }
            Vec3 center = target != null ? target.position() : this.position();
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2.0D / 12.0D;
                double x = center.x + Math.cos(a) * 4.5D;
                double z = center.z + Math.sin(a) * 4.5D;
                this.strikes.add(new Strike(new Vec3(x, findGroundY(level, x, center.y, z), z), STRIKE_DELAY + i));
            }
        }
        if (t >= FURY_DURATION) {
            this.attackCooldown = 10;
            this.setState(STATE_IDLE);
        }
    }

    // --- Returning: flies home and plants itself back into the dais
    private void tickReturning(ServerLevel level, boolean hasTarget) {
        if (hasTarget) {
            this.noTargetTicks = 0;
            this.setState(STATE_IDLE);
            return;
        }
        Vec3 above = this.home.add(0.0D, 3.0D, 0.0D);
        if (this.stateTicks < 200 && this.position().distanceToSqr(above) > 0.36D && this.getY() > this.home.y + 0.5D) {
            hoverAt(above, 0.35D);
            return;
        }
        // Over the dais (or took too long): sink tip-first into the stone
        this.setDeltaMovement(0.0D, -0.25D, 0.0D);
        if (this.getY() <= this.home.y + 0.25D || this.stateTicks > 260) {
            plantAtHome(level);
        }
    }

    private void plantAtHome(ServerLevel level) {
        this.strikes.clear();
        this.waves.clear();
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(this.home.x, this.home.y, this.home.z);
        this.setHealth(this.getMaxHealth());
        this.entityData.set(ENRAGED, false);
        this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
        this.bossEvent.setVisible(false);
        this.noTargetTicks = 0;
        this.introHold = 0;
        this.setState(STATE_DORMANT);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, this.getSoundSource(), 1.5F, 0.5F);
        level.sendParticles(STONE, this.getX(), this.getY() + 0.1D, this.getZ(), 40, 0.5D, 0.1D, 0.5D, 0.2D);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(32.0D))) {
            player.displayClientMessage(Component.translatable("message.otherside.blade_rests"), true);
        }
    }

    private void handleLeash(ServerLevel level) {
        if (this.home == null || this.tickCount % 20 != 0 || this.isStuck()) {
            return;
        }
        if (this.position().distanceToSqr(this.home) > LEASH_RADIUS * LEASH_RADIUS) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.0D, this.getZ(), 30, 0.3D, 1.5D, 0.3D, 0.05D);
            this.teleportTo(this.home.x, this.home.y + 3.0D, this.home.z);
            level.sendParticles(ParticleTypes.END_ROD, this.home.x, this.home.y + 5.0D, this.home.z, 30, 0.3D, 1.5D, 0.3D, 0.05D);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.6F);
        }
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** World-space centre of the blade model (the entity origin is at the tip). */
    public Vec3 getBladeCenter() {
        return this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
    }

    private void hoverAt(Vec3 dest, double speed) {
        Vec3 delta = dest.subtract(this.position());
        double len = delta.length();
        Vec3 wanted = len > speed ? delta.scale(speed / len) : delta;
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6D).add(wanted.scale(0.4D)));
    }

    private void faceTowards(Vec3 point) {
        Vec3 d = point.subtract(this.getBladeCenter());
        double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Mth.atan2(d.z, d.x) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, horizontal) * (180.0D / Math.PI));
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot(pitch);
    }

    private static void ringParticles(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0D * i / points;
            level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /** Free blocks above {@code ground} (up to {@code max}), so the blade does not scrape low ceilings. */
    private static int headroom(ServerLevel level, Vec3 ground, int max) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(ground).mutable();
        for (int i = 0; i < max; i++) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return i;
            }
            pos.move(0, 1, 0);
        }
        return max;
    }

    private static double findGroundY(ServerLevel level, double x, double startY, double z) {
        BlockPos pos = BlockPos.containing(x, startY + 2.0D, z);
        for (int i = 0; i < 8; i++) {
            BlockPos below = pos.below();
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos.getY();
            }
            pos = below;
        }
        return Math.floor(startY);
    }

    private boolean isValidVictim(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        return !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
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
        if (this.introHold > 0) {
            return false;
        }
        if (state == STATE_DORMANT || state == STATE_AWAKENING || state == STATE_FURY || state == STATE_RETURNING) {
            if (state == STATE_DORMANT && source.getEntity() instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.otherside.blade_hint"), true);
            }
            return false;
        }
        if (this.isStuck()) {
            amount *= STUCK_DAMAGE_MULTIPLIER;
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
    // Death: the blade trembles, cracks and shatters
    // ---------------------------------------------------------------------

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (this.level() instanceof ServerLevel && this.dead) {
            this.strikes.clear();
            this.waves.clear();
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(0.0D, 0.02D, 0.0D);
        if (this.level() instanceof ServerLevel level) {
            Vec3 c = this.getBladeCenter();
            if (this.deathTime % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 4, 0.2D, 1.2D, 0.2D, 0.03D);
                level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, 0.3D, 1.2D, 0.3D, 0.1D);
            }
            if (this.deathTime % 10 == 0) {
                this.playSound(SoundEvents.CHAIN_BREAK, 1.5F, 0.5F + this.deathTime * 0.01F);
            }
            if (this.deathTime >= DEATH_DURATION && !this.isRemoved()) {
                level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.IRON_SWORD)),
                        c.x, c.y, c.z, 60, 0.4D, 1.4D, 0.4D, 0.2D);
                level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 3, 0.3D, 1.0D, 0.3D, 0.0D);
                level.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, this.getSoundSource(), 2.0F, 0.5F);
                level.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_BREAK, this.getSoundSource(), 1.5F, 0.6F);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        this.spawnAtLocation(new ItemStack(OtherSide.ANCIENT_SWORD.get()));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.IRON_BLOCK, 1 + this.random.nextInt(2)));
        this.spawnAtLocation(new ItemStack(Items.AMETHYST_SHARD, 4 + this.random.nextInt(6)));
        if (this.random.nextFloat() < 0.35F) {
            this.spawnAtLocation(new ItemStack(Items.NETHERITE_SCRAP, 1 + this.random.nextInt(2)));
        }
    }

    // ---------------------------------------------------------------------
    // Persistence & boss bar
    // ---------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", this.isEnraged());
        tag.putBoolean("Dormant", this.isDormant());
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
        if (tag.contains("Dormant") && !tag.getBoolean("Dormant")) {
            // Saved mid-fight: resume awake (it will fly home if nobody is around)
            this.entityData.set(STATE, STATE_IDLE);
            this.bossEvent.setVisible(true);
            this.refreshDimensions();
        }
        if (tag.getBoolean("Enraged")) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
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
        return this.isDormant() ? null : SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.ANVIL_PLACE;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ANVIL_DESTROY;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    /** Spectral sword falling from the sky at {@code pos} after {@code delay} ticks. */
    private static final class Strike {
        final Vec3 pos;
        int delay;

        Strike(Vec3 pos, int delay) {
            this.pos = pos;
            this.delay = delay;
        }
    }

    /** Crescent of air cut by the blade, flying in a straight line until it hits a block. */
    private static final class SlashWave {
        Vec3 pos;
        final Vec3 dir;
        int life = 30;
        final Set<Integer> hit = new HashSet<>();

        SlashWave(Vec3 pos, Vec3 dir) {
            this.pos = pos;
            this.dir = dir;
        }
    }
}
