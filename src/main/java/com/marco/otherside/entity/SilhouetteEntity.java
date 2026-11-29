package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.VoidArena;
import com.marco.otherside.worldgen.castle.CastlePlan;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Silhouette (1.47.0): the master of the Void Castle's arena, a man made of shadow, all black but for his white eyes. He
 * comes when someone walks into the arena, out of a storm of lightning and wind in the middle of it, and he rules the weather:
 * bolts called down on marked ground, a tornado that hunts through the arena, gusts that throw everyone back. He reaches into his
 * foes' very sight: he drinks their life out of their hearts and jumbles the things in their hands. Between, he steps through
 * the shadows to strike from behind.
 *
 * <p>He never flinches and is never knocked back; one blow in ten he is simply somewhere else. He cannot die: when his health
 * runs out he comes apart into shadow, leaving what he carried, and returns another time.</p>
 */
public class SilhouetteEntity extends Monster {

    public static final int STATE_ARRIVING = 0;
    public static final int STATE_IDLE = 1;
    public static final int STATE_SHADOW_STEP = 2;
    public static final int STATE_COMBO = 3;
    public static final int STATE_STORM = 4;
    public static final int STATE_TORNADO = 5;
    public static final int STATE_DRAIN = 6;
    public static final int STATE_SCRAMBLE = 7;
    public static final int STATE_GUST = 8;

    public static final float MAX_HEALTH = 650.0F;
    /** One blow in ten moves him away. */
    public static final float BLINK_CHANCE = 0.1F;
    public static final int ARRIVE_DURATION = 70;
    /** The bolt he steps out of. */
    public static final int ARRIVE_STRIKE = 50;
    public static final int STEP_VANISH = 1;
    public static final int STEP_APPEAR = 7;
    public static final int STEP_HIT = 11;
    public static final int STEP_DURATION = 20;
    public static final int COMBO_DURATION = 30;
    public static final int STORM_DURATION = 80;
    /** Ticks from marking the ground to the bolts falling on it. */
    public static final int STORM_WARN = 26;
    public static final int TORNADO_CAST = 22;
    public static final int TORNADO_DURATION = 32;
    public static final int DRAIN_DURATION = 60;
    public static final int DRAIN_EVERY = 6;
    public static final int SCRAMBLE_HIT = 14;
    public static final int SCRAMBLE_DURATION = 24;
    public static final int GUST_BLAST = 14;
    public static final int GUST_DURATION = 26;
    public static final int ATTACK_COOLDOWN = 34;
    /** With nobody in the arena this long, he goes (without leaving anything). */
    public static final int LEAVE_DELAY = 600;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SilhouetteEntity.class, EntityDataSerializers.INT);
    private static final ParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.04F, 0.03F, 0.06F), 1.6F);
    private static final ParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.55F, 0.3F, 1.0F), 1.2F);
    private static final ParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.1F), 1.0F);
    private static final ParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.95F, 0.97F, 1.0F), 1.4F);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10).setDarkenScreen(true).setCreateWorldFog(true);

    private int stateTicks;
    private int attackCooldown = 30;
    private int stormCooldown = 60;
    private int tornadoCooldown = 160;
    private int drainCooldown = 200;
    private int scrambleCooldown = 260;
    private int introHold;
    private int alone;
    private float orbit;
    private int orbitDir = 1;
    /** He came to the arena by himself (he leaves it when it is empty); made otherwise, he stays. */
    private boolean arenaBound;
    @Nullable
    private Vec3 home;
    private final List<Vec3> marks = new ArrayList<>();
    private final Set<Integer> hit = new HashSet<>();
    @Nullable
    private LivingEntity drained;
    private int clientStateStart;
    private int blinks;

    public SilhouetteEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0; // given when he comes apart
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.STEP_HEIGHT, 1.1D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    /** Brings him into the middle of the arena out of a storm (he is unseen until the last bolt). */
    public static SilhouetteEntity arrive(ServerLevel level, Vec3 at) {
        SilhouetteEntity s = OtherSide.SILHOUETTE.get().create(level);
        s.home = at;
        s.arenaBound = true;
        s.moveTo(at.x, at.y, at.z, 180.0F, 0.0F);
        s.setInvisible(true);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_ARRIVING);
    }

    @Override
    protected void registerGoals() {
        // he moves and fights in customServerAiStep; goals only pick whom
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, p -> this.getAttackState() != STATE_ARRIVING));
    }

    // ---------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------

    public int getAttackState() {
        return this.entityData.get(STATE);
    }

    /** Client: ticks (with the partial tick) since the state began, for the model. */
    public float getStateAge(float ageInTicks) {
        return ageInTicks - this.clientStateStart;
    }

    public boolean isInIntro() {
        return this.introHold > 0 || this.getAttackState() == STATE_ARRIVING;
    }

    public int getBlinks() {
        return this.blinks;
    }

    private void setState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
        this.hit.clear();
        this.marks.clear();
    }

    /** Starts an attack at once (GameTests). */
    public void forceAttack(int state) {
        this.introHold = 0;
        this.setInvisible(false);
        this.setState(state);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.clientStateStart = this.tickCount;
        }
    }

    // ---------------------------------------------------------------------
    // Never flinching, never pushed, never dying
    // ---------------------------------------------------------------------

    @Override
    public void knockback(double strength, double x, double z) {
        // nothing moves him
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        // no red flash, no flinch: the blow simply lands
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.getAttackState() == STATE_ARRIVING || this.isInvisible() && this.getAttackState() == STATE_SHADOW_STEP) {
            return false;
        }
        boolean landed = super.hurt(source, amount);
        if (landed && !this.level().isClientSide && this.isAlive() && this.random.nextFloat() < BLINK_CHANCE) {
            this.blink(source.getEntity());
        }
        return landed;
    }

    /** Gone from under the blow, to somewhere else in the arena (or near) away from whoever struck. */
    private void blink(@Nullable Entity from) {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 was = this.position();
        smoke(level, was.add(0.0D, 1.0D, 0.0D), 30);
        for (int tries = 0; tries < 24; tries++) {
            Vec3 to;
            if (CastlePlan.inArena(was.x, was.y + 0.5D, was.z)) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double d = 4.0D + this.random.nextDouble() * (CastlePlan.ARENA_R - 7.0D);
                to = new Vec3(CastlePlan.ARENA_X + 0.5D + Math.cos(a) * d, CastlePlan.F, CastlePlan.ARENA_Z + 0.5D + Math.sin(a) * d);
            } else {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                to = was.add(Math.cos(a) * (5.0D + this.random.nextDouble() * 4.0D), 0.0D, Math.sin(a) * (5.0D + this.random.nextDouble() * 4.0D));
            }
            if (from != null && to.distanceToSqr(from.position()) < 25.0D) {
                continue;
            }
            if (level.noCollision(this, this.getBoundingBox().move(to.subtract(was)))) {
                this.teleportTo(to.x, to.y, to.z);
                break;
            }
        }
        this.blinks++;
        this.setDeltaMovement(Vec3.ZERO);
        smoke(level, this.position().add(0.0D, 1.0D, 0.0D), 30);
        level.playSound(null, was.x, was.y, was.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide) {
            // his bar is empty: he comes apart into shadow and is gone, leaving his loot; he will be back
            ServerLevel level = (ServerLevel) this.level();
            Vec3 c = this.position().add(0.0D, 1.0D, 0.0D);
            level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 80, 0.4D, 0.9D, 0.4D, 0.15D);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 120, 0.5D, 1.0D, 0.5D, 0.4D);
            level.sendParticles(SHADOW, c.x, c.y, c.z, 80, 0.6D, 1.0D, 0.6D, 0.0D);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c, 1.0D, 40, 0.7D);
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c.add(0.0D, 0.8D, 0.0D), 0.6D, 24, 0.45D);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.2F, 0.6F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
            ExperienceOrb.award(level, c, 160);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0D))) {
                p.displayClientMessage(Component.translatable("message.otherside.silhouette.vanish").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                // 1.68.0: Mit gives the Celestial Key to whoever was there
                com.marco.otherside.world.MitQuest.markBeaten(p);
            }
            VoidArena.defeated(level);
        }
        super.die(source);
        if (!this.level().isClientSide) {
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SCULK_CLICKING;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------------
    // The boss bar
    // ---------------------------------------------------------------------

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
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("ArenaBound", this.arenaBound);
        if (this.home != null) {
            tag.putDouble("HomeX", this.home.x);
            tag.putDouble("HomeY", this.home.y);
            tag.putDouble("HomeZ", this.home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.arenaBound = tag.getBoolean("ArenaBound");
        if (tag.contains("HomeX")) {
            this.home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        }
        // a saved fight picks up where it was, without the arrival again
        this.entityData.set(STATE, STATE_IDLE);
        this.setInvisible(false);
    }

    // ---------------------------------------------------------------------
    // The fight
    // ---------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && !this.isInvisible()) {
            // shadow coming off him like smoke, thicker at his feet
            if (this.random.nextInt(2) == 0) {
                this.level().addParticle(ParticleTypes.SMOKE, this.getRandomX(0.6D), this.getY() + this.random.nextDouble() * 0.4D,
                        this.getRandomZ(0.6D), 0.0D, 0.02D, 0.0D);
            }
            if (this.random.nextInt(4) == 0) {
                this.level().addParticle(ParticleTypes.SQUID_INK, this.getRandomX(0.5D), this.getY() + this.random.nextDouble() * 1.8D,
                        this.getRandomZ(0.5D), 0.0D, 0.01D, 0.0D);
            }
        }
    }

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
        this.stormCooldown = Math.max(0, this.stormCooldown - 1);
        this.tornadoCooldown = Math.max(0, this.tornadoCooldown - 1);
        this.drainCooldown = Math.max(0, this.drainCooldown - 1);
        this.scrambleCooldown = Math.max(0, this.scrambleCooldown - 1);

        int state = this.getAttackState();
        if (state == STATE_ARRIVING) {
            this.stateTicks++;
            this.tickArriving(level, this.stateTicks);
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && (!target.isAlive() || target.level() != level || target instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            this.setTarget(null);
            target = null;
        }
        if (this.arenaBound) {
            boolean anyone = !level.getEntitiesOfClass(Player.class, new AABB(this.home, this.home).inflate(CastlePlan.ARENA_R + 2, 24.0D, CastlePlan.ARENA_R + 2),
                    p -> !p.isSpectator() && !p.isCreative() && CastlePlan.inArena(p.getX(), p.getY() + 0.1D, p.getZ())).isEmpty();
            this.alone = anyone ? 0 : this.alone + 1;
            if (this.alone > LEAVE_DELAY) {
                smoke(level, this.position().add(0.0D, 1.0D, 0.0D), 40);
                this.discard();
                return;
            }
        }
        if (state != STATE_IDLE) {
            this.stateTicks++;
            this.tickAttack(level, state, target);
            return;
        }
        if (target == null) {
            this.steer(this.home, 0.2D);
            return;
        }
        // circling his prey at a few blocks, turning now and then
        this.face(target.position());
        if (this.introHold > 0) {
            this.steer(this.position(), 0.0D);
            return;
        }
        this.orbit += 0.045F * this.orbitDir;
        if (this.random.nextInt(80) == 0) {
            this.orbitDir = -this.orbitDir;
        }
        double r = 6.0D;
        this.steer(target.position().add(Math.cos(this.orbit) * r, 0.0D, Math.sin(this.orbit) * r), 0.3D);
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }
        this.choose(target);
    }

    private void choose(LivingEntity target) {
        double dist = this.distanceTo(target);
        float pick = this.random.nextFloat();
        int next;
        boolean player = target instanceof Player;
        if (this.stormCooldown == 0 && pick < 0.22F) {
            next = STATE_STORM;
            this.stormCooldown = 220;
        } else if (this.tornadoCooldown == 0 && pick < 0.38F) {
            next = STATE_TORNADO;
            this.tornadoCooldown = 420;
        } else if (player && this.drainCooldown == 0 && pick < 0.52F) {
            next = STATE_DRAIN;
            this.drainCooldown = 300;
        } else if (player && this.scrambleCooldown == 0 && pick < 0.62F) {
            next = STATE_SCRAMBLE;
            this.scrambleCooldown = 400;
        } else if (dist < 5.0D && pick < 0.8F) {
            next = this.random.nextBoolean() ? STATE_COMBO : STATE_GUST;
        } else {
            next = this.random.nextFloat() < 0.65F ? STATE_SHADOW_STEP : STATE_COMBO;
        }
        this.setState(next);
        this.attackCooldown = ATTACK_COOLDOWN;
    }

    private void tickAttack(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_SHADOW_STEP -> this.tickShadowStep(level, t, target);
            case STATE_COMBO -> this.tickCombo(level, t, target);
            case STATE_STORM -> this.tickStorm(level, t, target);
            case STATE_TORNADO -> this.tickTornado(level, t, target);
            case STATE_DRAIN -> this.tickDrain(level, t, target);
            case STATE_SCRAMBLE -> this.tickScramble(level, t, target);
            case STATE_GUST -> this.tickGust(level, t);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Arriving: lightning and wind in the middle of the arena, and he steps out of the last bolt
    private void tickArriving(ServerLevel level, int t) {
        Vec3 c = this.home;
        this.setDeltaMovement(Vec3.ZERO);
        if (t == 1) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 3.0F, 0.6F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
        }
        // the wind: a spiral of cloud and dark dust drawing in to the middle
        double spin = t * 0.35D;
        for (int arm = 0; arm < 4; arm++) {
            double a = spin + arm * Math.PI / 2.0D;
            double rad = Math.max(0.8D, 12.0D - t * 0.18D);
            level.sendParticles(ParticleTypes.CLOUD, c.x + Math.cos(a) * rad, c.y + 0.3D + (t % 10) * 0.25D, c.z + Math.sin(a) * rad,
                    2, 0.2D, 0.2D, 0.2D, 0.02D);
            level.sendParticles(SHADOW, c.x + Math.cos(a + 0.4D) * rad * 0.7D, c.y + 0.6D, c.z + Math.sin(a + 0.4D) * rad * 0.7D,
                    2, 0.15D, 0.4D, 0.15D, 0.0D);
            // 1.48.0: curls of his own wind, swept round and in
            for (int n = 0; n < 2; n++) {
                double b = a - 0.3D * n;
                double wr = rad * (1.0D + 0.25D * n);
                swirl(level, new Vec3(c.x + Math.cos(b) * wr, c.y + 0.4D + this.random.nextDouble() * 2.5D, c.z + Math.sin(b) * wr), c, 0.55D, 0.2D);
            }
        }
        if (t >= 10 && t < ARRIVE_STRIKE && t % 7 == 3) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double d = 5.0D + this.random.nextDouble() * 10.0D;
            bolt(level, new Vec3(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d));
        }
        if (t == ARRIVE_STRIKE) {
            bolt(level, c);
            this.setInvisible(false);
            this.bossEvent.setVisible(true);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.0D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 1.0D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            this.ring(level, ParticleTypes.CLOUD, c.add(0.0D, 0.2D, 0.0D), 3.0D, 20, 0.12D);
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c.add(0.0D, 0.3D, 0.0D), 1.5D, 50, 0.8D);
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c.add(0.0D, 1.2D, 0.0D), 1.0D, 36, 0.6D);
            smoke(level, c.add(0.0D, 1.0D, 0.0D), 60);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2.0F, 1.4F);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0D))) {
                p.displayClientMessage(Component.translatable("message.otherside.silhouette.arrives").withStyle(ChatFormatting.DARK_PURPLE), true);
                // everyone close is pushed back by the wind of his coming
                Vec3 away = p.position().subtract(c).multiply(1.0D, 0.0D, 1.0D);
                if (away.lengthSqr() < 64.0D && away.lengthSqr() > 1.0E-4D) {
                    p.push(away.normalize().scale(0.9D).add(0.0D, 0.3D, 0.0D));
                    p.hurtMarked = true;
                }
            }
        }
        if (t >= ARRIVE_DURATION) {
            this.introHold = BossIntro.hold(this, "silhouette", BossIntro.SILHOUETTE_TICKS - ARRIVE_DURATION);
            this.attackCooldown = 20;
            this.setState(STATE_IDLE);
        }
    }

    // --- Shadow step: gone in smoke, out of the shadow behind his prey, one hard blow
    private void tickShadowStep(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == STEP_VANISH) {
            smoke(level, this.position().add(0.0D, 1.0D, 0.0D), 30);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.5F);
            this.setInvisible(true);
        }
        if (t < STEP_APPEAR) {
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (t == STEP_APPEAR) {
            this.setInvisible(false);
            if (target != null) {
                Vec3 behind = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-2.2D);
                Vec3 dest = target.position().add(behind.x, 0.0D, behind.z);
                if (level.noCollision(this, this.getBoundingBox().move(dest.subtract(this.position())))) {
                    this.teleportTo(dest.x, dest.y, dest.z);
                }
                this.face(target.position());
            }
            smoke(level, this.position().add(0.0D, 1.0D, 0.0D), 30);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.8F);
        }
        if (t > STEP_APPEAR && target != null) {
            this.face(target.position());
        }
        if (t == STEP_HIT) {
            this.strike(level, 3.4D, 10.0F, 0.8D);
        }
        if (t >= STEP_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Combo: rushes in and strikes three times
    private void tickCombo(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null && t < 22) {
            this.face(target.position());
            Vec3 off = this.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
            Vec3 dest = off.lengthSqr() > 1.0E-4D ? target.position().add(off.normalize().scale(1.6D)) : target.position();
            this.steer(dest, 0.55D);
        }
        if (t % 4 == 0 && t < 22) {
            level.sendParticles(SHADOW, this.getX(), this.getY() + 0.3D, this.getZ(), 4, 0.2D, 0.1D, 0.2D, 0.0D);
        }
        if (t == 9 || t == 15 || t == 21) {
            this.strike(level, 3.0D, 6.0F, 0.35D);
        }
        if (t >= COMBO_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Storm: marks the ground under everyone (and round about), then calls lightning down on the marks, twice
    private void tickStorm(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.3D, 1.0D, 0.3D));
        if (target != null) {
            this.face(target.position());
        }
        if (t == 1 || t == 1 + STORM_WARN + 10) {
            this.marks.clear();
            for (Player p : this.foes(level, 32.0D)) {
                this.marks.add(new Vec3(p.getX(), p.getY(), p.getZ()));
            }
            Vec3 c = this.home != null ? this.home : this.position();
            for (int n = 0; n < 5; n++) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double d = 3.0D + this.random.nextDouble() * 14.0D;
                this.marks.add(new Vec3(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d));
            }
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.4F, 1.6F);
            this.hit.clear();
        }
        int wave = t <= STORM_WARN + 10 ? t - 1 : t - 1 - STORM_WARN - 10;
        if (wave < STORM_WARN && t % 2 == 0) {
            for (Vec3 m : this.marks) {
                double rr = 1.8D - wave * 0.04D;
                this.ring(level, ParticleTypes.ELECTRIC_SPARK, m.add(0.0D, 0.1D, 0.0D), rr, 10, 0.0D);
                level.sendParticles(ParticleTypes.END_ROD, m.x, m.y + 0.2D + (wave % 6) * 0.6D, m.z, 1, 0.05D, 0.1D, 0.05D, 0.0D);
            }
        }
        if (wave == STORM_WARN) {
            for (Vec3 m : this.marks) {
                bolt(level, m);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(m, m).inflate(2.0D, 3.0D, 2.0D),
                        e -> e != this && e.isAlive() && !(e instanceof SilhouetteEntity))) {
                    if (this.hit.add(e.getId())) {
                        e.hurt(this.damageSources().indirectMagic(this, this), 8.0F);
                    }
                }
            }
            this.hit.clear();
        }
        if (t >= STORM_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Tornado: winds a tornado up out of the floor near his prey; it hunts through the arena for a while
    private void tickTornado(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.3D, 1.0D, 0.3D));
        Vec3 at = target != null ? target.position().add(this.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(4.0D))
                : this.position().add(this.getLookAngle().multiply(6.0D, 0.0D, 6.0D));
        if (target != null) {
            this.face(target.position());
        }
        if (t < TORNADO_CAST) {
            double a = t * 0.6D;
            for (int n = 0; n < 3; n++) {
                double b = a + n * Math.PI * 2.0D / 3.0D;
                double rr = 3.0D - t * 0.1D;
                level.sendParticles(ParticleTypes.CLOUD, at.x + Math.cos(b) * rr, at.y + 0.2D + t * 0.12D, at.z + Math.sin(b) * rr, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                swirl(level, new Vec3(at.x + Math.cos(b) * rr * 1.3D, at.y + 0.3D + t * 0.15D, at.z + Math.sin(b) * rr * 1.3D), at, 0.5D, 0.1D);
            }
            if (t == 1) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 2.0F, 0.4F);
            }
        }
        if (t == TORNADO_CAST) {
            SilhouetteTornadoEntity tornado = OtherSide.SILHOUETTE_TORNADO.get().create(level);
            if (tornado != null) {
                tornado.moveTo(at.x, Math.floor(this.getY()), at.z, 0.0F, 0.0F);
                tornado.setOwner(this);
                level.addFreshEntity(tornado);
            }
            level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.0F, 0.6F);
        }
        if (t >= TORNADO_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Drain: reaches into his prey's hearts and drinks them (they see them torn off their health bar)
    private void tickDrain(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.2D, 1.0D, 0.2D));
        if (t == 1) {
            this.drained = target;
            if (target instanceof ServerPlayer sp) {
                VoidArena.hud(sp, VoidArena.HUD_DRAIN, DRAIN_DURATION);
            }
            this.playSound(SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.6F);
        }
        LivingEntity v = this.drained;
        if (v == null || !v.isAlive() || v.distanceToSqr(this) > 22.0D * 22.0D) {
            this.drained = null;
            this.setState(STATE_IDLE);
            return;
        }
        this.face(v.position());
        // a stream of blood and souls from them to his open hand
        Vec3 from = v.position().add(0.0D, v.getBbHeight() * 0.6D, 0.0D);
        Vec3 to = this.position().add(0.0D, 1.3D, 0.0D);
        for (int n = 0; n < 6; n++) {
            double f = ((t * 0.13D) + n / 6.0D) % 1.0D;
            Vec3 p = from.lerp(to, f).add(0.0D, Math.sin(f * Math.PI) * 0.8D, 0.0D);
            level.sendParticles(n % 2 == 0 ? BLOOD : ParticleTypes.SOUL, p.x, p.y, p.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
        if (t % DRAIN_EVERY == 0) {
            if (v.hurt(this.damageSources().indirectMagic(this, this), 1.0F)) {
                this.heal(4.0F);
                level.sendParticles(ParticleTypes.HEART, to.x, to.y + 0.6D, to.z, 1, 0.2D, 0.1D, 0.2D, 0.0D);
            }
            v.invulnerableTime = 0;
        }
        if (t >= DRAIN_DURATION) {
            this.drained = null;
            this.setState(STATE_IDLE);
        }
    }

    // --- Scramble: points at his prey and everything in their hotbar changes places
    private void tickScramble(ServerLevel level, int t, @Nullable LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.3D, 1.0D, 0.3D));
        if (target != null) {
            this.face(target.position());
            level.sendParticles(VIOLET, target.getX(), target.getY() + 1.0D, target.getZ(), 4, 0.4D, 0.6D, 0.4D, 0.0D);
        }
        if (t == 1) {
            this.playSound(SoundEvents.ENDERMAN_STARE, 1.0F, 1.6F);
        }
        if (t == SCRAMBLE_HIT && target instanceof Player p) {
            scramble(p, this.random);
            if (p instanceof ServerPlayer sp) {
                VoidArena.hud(sp, VoidArena.HUD_SCRAMBLE, 50);
            }
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1.5F, 0.6F);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1.0D, p.getZ(), 40, 0.4D, 0.6D, 0.4D, 0.2D);
        }
        if (t >= SCRAMBLE_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    /** Jumbles the nine places of {@code player}'s hotbar (nothing is lost, everything moves). */
    public static void scramble(Player player, net.minecraft.util.RandomSource random) {
        List<ItemStack> bar = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            bar.add(player.getInventory().getItem(i));
        }
        List<ItemStack> was = new ArrayList<>(bar);
        for (int n = 0; n < 4 && bar.equals(was); n++) {
            Collections.shuffle(bar, new java.util.Random(random.nextLong()));
        }
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, bar.get(i));
        }
        player.getInventory().setChanged();
    }

    // --- Gust: draws the wind in, then throws it out all round, flinging everyone near back
    private void tickGust(ServerLevel level, int t) {
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.2D, 1.0D, 0.2D));
        Vec3 c = this.position();
        if (t < GUST_BLAST) {
            double rr = 7.0D - t * 0.45D;
            this.ring(level, ParticleTypes.CLOUD, c.add(0.0D, 0.8D, 0.0D), rr, 8, 0.0D);
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c.add(0.0D, 0.5D + this.random.nextDouble(), 0.0D), rr + 2.0D, 12, -0.45D); // drawn in
            if (t == 1) {
                this.playSound(SoundEvents.BREEZE_INHALE, 2.0F, 0.6F);
            }
        }
        if (t == GUST_BLAST) {
            this.playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.5F, 0.5F);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.5F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(9.0D, 3.0D, 9.0D),
                    e -> e != this && e.isAlive())) {
                Vec3 away = e.position().subtract(c).multiply(1.0D, 0.0D, 1.0D);
                double d = away.length();
                if (d < 9.0D) {
                    Vec3 dir = d > 1.0E-3D ? away.scale(1.0D / d) : new Vec3(1.0D, 0.0D, 0.0D);
                    double power = 1.8D * (1.0D - d / 12.0D);
                    e.push(dir.x * power, 0.55D, dir.z * power);
                    e.hurtMarked = true;
                    e.hurt(this.damageSources().mobAttack(this), 4.0F);
                }
            }
        }
        if (t >= GUST_BLAST && t < GUST_BLAST + 10) {
            double rr = 1.0D + (t - GUST_BLAST) * 1.1D;
            this.ring(level, ParticleTypes.CLOUD, c.add(0.0D, 0.4D, 0.0D), rr, 14, 0.05D);
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c.add(0.0D, 0.6D, 0.0D), rr, 30, 0.75D); // thrown out
            this.ring(level, com.marco.otherside.world.WaterParticles.VOID_WIND.get(), c.add(0.0D, 1.6D, 0.0D), rr * 0.8D, 18, 0.6D);
            this.ring(level, ParticleTypes.SWEEP_ATTACK, c.add(0.0D, 1.0D, 0.0D), rr, 8, 0.0D);
        }
        if (t >= GUST_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private List<Player> foes(ServerLevel level, double range) {
        return level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(range), p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
    }

    /** Strikes whatever is in front of him within {@code reach}. */
    private void strike(ServerLevel level, double reach, float damage, double push) {
        this.swing(InteractionHand.MAIN_HAND, true);
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 c = this.position().add(look.scale(1.2D)).add(0.0D, 1.0D, 0.0D);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(SHADOW, c.x, c.y, c.z, 12, 0.5D, 0.3D, 0.5D, 0.0D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach), e -> e != this && e.isAlive())) {
            Vec3 to = e.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if (to.length() > reach || to.lengthSqr() > 1.0E-4D && to.normalize().dot(look) < 0.2D) {
                continue;
            }
            if (e.hurt(this.damageSources().mobAttack(this), damage)) {
                Vec3 dir = to.lengthSqr() > 1.0E-4D ? to.normalize() : look;
                e.push(dir.x * push, 0.15D, dir.z * push);
                e.hurtMarked = true;
            }
        }
    }

    /** Turns him (body, head and all) to look at {@code at}. */
    private void face(Vec3 at) {
        double dx = at.x - this.getX();
        double dz = at.z - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(yaw);
        this.yHeadRot = yaw;
        this.yBodyRot = yaw;
    }

    /** Walks (runs) along the ground toward {@code dest}. */
    private void steer(Vec3 dest, double speed) {
        Vec3 to = dest.subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
        double d = to.length();
        Vec3 want = d > 0.05D ? to.scale(Math.min(speed, d * 0.5D) / d) : Vec3.ZERO;
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x + (want.x - v.x) * 0.35D, v.y, v.z + (want.z - v.z) * 0.35D);
        if (this.horizontalCollision && this.onGround()) {
            this.jumpFromGround();
        }
    }

    private void ring(ServerLevel level, ParticleOptions p, Vec3 c, double r, int count, double speed) {
        for (int n = 0; n < count; n++) {
            double a = Math.PI * 2.0D * n / count;
            double cx = Math.cos(a);
            double cz = Math.sin(a);
            level.sendParticles(p, c.x + cx * r, c.y, c.z + cz * r, 0, cx, 0.0D, cz, speed);
        }
    }

    /** A curl of his wind at {@code p}, swept round {@code c} (and a little in toward it). */
    static void swirl(ServerLevel level, Vec3 p, Vec3 c, double speed, double inward) {
        double dx = p.x - c.x;
        double dz = p.z - c.z;
        double d = Math.max(0.3D, Math.sqrt(dx * dx + dz * dz));
        double vx = -dz / d - dx / d * inward;
        double vz = dx / d - dz / d * inward;
        level.sendParticles(com.marco.otherside.world.WaterParticles.VOID_WIND.get(), p.x, p.y, p.z, 0, vx, 0.05D, vz, speed);
    }

    private static void smoke(ServerLevel level, Vec3 c, int count) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, count / 2, 0.3D, 0.6D, 0.3D, 0.03D);
        level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, count / 2, 0.3D, 0.6D, 0.3D, 0.05D);
        level.sendParticles(SHADOW, c.x, c.y, c.z, count, 0.35D, 0.8D, 0.35D, 0.0D);
    }

    /** A bolt of lightning (only light and thunder; the harm is dealt by whoever called it). */
    private static void bolt(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at.x, at.y, at.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.3D, at.z, 30, 0.6D, 0.3D, 0.6D, 0.4D);
        level.sendParticles(WHITE, at.x, at.y + 0.2D, at.z, 12, 0.4D, 0.1D, 0.4D, 0.0D);
    }

    /** The ground under {@code pos} in the arena, for GameTests. */
    public static BlockPos arenaMiddle() {
        return new BlockPos(CastlePlan.ARENA_X, CastlePlan.F, CastlePlan.ARENA_Z);
    }
}
