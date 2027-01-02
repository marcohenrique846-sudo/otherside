package com.marco.otherside.flesh;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.Beast;
import com.marco.otherside.beast.FleshBruteEntity;
import com.marco.otherside.entity.BossIntro;
import com.marco.otherside.entity.FleshFishEntity;
import com.marco.otherside.entity.FleshRatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * 1.106.0: the Flesh Amalgam, the boss of the flesh bunker (blockbench/flesh_amalgam.bbmodel). It waits as a Flesh Rat in the great tank of
 * the test hall, with three cows; when someone comes in it eats them one by one, swells and bursts out as what it is. It spits blood, lashes
 * with a tentacle of flesh, sweeps the hall with another and throws its whole weight on the floor; now and then Flesh Fish come out of it.
 * In the end it bursts, and a tentacle of it is left.
 */
public class FleshAmalgamEntity extends Beast {

    public static final int FIGHT = 0;
    /** A rat in its tank, swimming about among its cows. */
    public static final int TANK = 1;
    /** It eats them, swells, and bursts out at {@link #BURST}. */
    public static final int FEEDING = 2;
    /** It stands up out of the heap that is left. */
    public static final int RISING = 3;

    /** When it is at each of the three cows. */
    public static final int[] BITES = {14, 32, 50};
    /** On the first great blow of its theme, "The Flesh Awakens" (the second, 69 ticks later, brings its name). */
    public static final int BURST = 80;
    public static final int RISE = 60;
    private static final int ROAR = 46;
    /** How long it takes to die, and then it bursts. */
    public static final int DYING = 60;

    public static final Move SPIT = new Move(0, 34, 18);
    public static final Move LASH = new Move(1, 38, 22);
    public static final Move SWEEP = new Move(2, 42);
    public static final Move SLAM = new Move(3, 44, 26);
    /** When the sweep begins and ends, and from where to where (degrees to its right). */
    private static final int SWEEP_FROM = 18;
    private static final int SWEEP_TO = 30;
    private static final float SWEEP_RIGHT = 78.0F;
    private static final float SWEEP_LEFT = -68.0F;
    /** How far its tentacles reach from its middle, and how far beside it the mouths are they come out of. */
    public static final double REACH = 9.2D;
    private static final double MOUTH = 1.5D;
    /** How much larger it is than its model. */
    public static final float SIZE = 1.9F;
    /** The hall it waits in reaches this far from it. */
    private static final double HALL = 18.5D;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(FleshAmalgamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SINCE = SynchedEntityData.defineId(FleshAmalgamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> RAGING = SynchedEntityData.defineId(FleshAmalgamEntity.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS).setDarkenScreen(true);
    public final AnimationState riseState = new AnimationState();
    public final AnimationState deathState = new AnimationState();
    private final Set<Integer> swept = new HashSet<>();
    private int hold;
    private int broods;
    private int lonely;
    private Move last = SPIT;
    @Nullable
    private DamageSource killer;

    public FleshAmalgamEntity(EntityType<? extends FleshAmalgamEntity> type, Level level) {
        super(type, level);
        this.xpReward = 400;
        this.setPersistenceRequired();
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.15D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.STEP_HEIGHT, 1.6D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, RISING);
        builder.define(SINCE, -1L);
        builder.define(RAGING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.FloatGoal);
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, FleshFishEntity.class, FleshRatEntity.class, FleshBruteEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // ------------------------------------------------------------------ from the tank to the fight

    public int phase() {
        return this.entityData.get(STATE);
    }

    /** Ticks it has been in this state. */
    public float age(float partial) {
        long since = this.entityData.get(SINCE);
        return since < 0L ? 0.0F : Math.max(0.0F, this.level().getGameTime() - since + partial);
    }

    public void phase(int phase) {
        this.entityData.set(STATE, phase);
        this.entityData.set(SINCE, this.level().getGameTime());
        this.refreshDimensions();
        this.setNoGravity(phase == TANK || phase == FEEDING);
        this.bossEvent.setVisible(phase == FIGHT || phase == RISING);
    }

    public boolean raging() {
        return this.entityData.get(RAGING);
    }

    /** Whether it is the rat still. */
    public boolean inTank() {
        int phase = this.phase();
        return phase == TANK || phase == FEEDING;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.refreshDimensions();
            if (this.level().isClientSide && this.phase() == RISING) {
                this.riseState.start(this.tickCount);
            }
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.inTank() ? EntityDimensions.scalable(1.6F, 2.0F) : super.getDefaultDimensions(pose);
    }

    /** Someone came in: it begins to eat. */
    public void feed() {
        this.phase(FEEDING);
        this.hold = BossIntro.hold(this, "flesh_amalgam", BossIntro.FLESH_AMALGAM_TICKS - BURST);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            this.look();
            return;
        }
        if (this.isDeadOrDying()) {
            return;
        }
        if (this.entityData.get(SINCE) < 0L) {
            this.phase(this.phase());                                                               // (out of an egg, or a command)
        }
        int age = (int) this.age(0.0F);
        switch (this.phase()) {
            case TANK -> {
                this.setDeltaMovement(Vec3.ZERO);
                if (this.tickCount % 5 == 0 && !this.level().getEntitiesOfClass(Player.class, new AABB(this.position(), this.position()).inflate(HALL, 0.0D, HALL).expandTowards(0.0D, 11.0D, 0.0D)
                        .expandTowards(0.0D, -3.5D, 0.0D), p -> !p.isSpectator() && p.isAlive()).isEmpty()) {
                    this.feed();
                }
            }
            case FEEDING -> {
                this.setDeltaMovement(Vec3.ZERO);
                this.feeding(level, age);
            }
            case RISING -> {
                if (age == 6 || age == 18 || age == 30) {
                    this.voice(OtherSide.FLESH_AMALGAM_SWELL.get(), 2.0F, 0.7F);
                } else if (age == ROAR) {
                    this.voice(OtherSide.FLESH_AMALGAM_ROAR.get(), 4.0F, 1.0F);
                    level.sendParticles(ParticleTypes.GUST, this.getX(), this.getEyeY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY(0.6D), this.getZ(), 80, 2.6D, 1.6D, 2.6D, 0.0D);
                }
                if (age >= Math.max(RISE, this.hold)) {
                    this.phase(FIGHT);
                }
            }
            default -> this.fighting(level);
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
    }

    private void feeding(ServerLevel level, int age) {
        for (int i = 0; i < BITES.length; i++) {
            if (age == BITES[i]) {
                Vec3 at = this.position().add(cow(i));
                level.sendParticles(FleshFishEntity.BLOOD_BIG, at.x, at.y + 0.6D, at.z, 46, 0.6D, 0.5D, 0.6D, 0.0D);
                level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y + 0.6D, at.z, 40, 0.6D, 0.5D, 0.6D, 0.1D);
                level.playSound(null, at.x, at.y, at.z, OtherSide.FLESH_AMALGAM_GULP.get(), this.getSoundSource(), 3.0F, 1.0F - 0.12F * i);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.COW_HURT, this.getSoundSource(), 1.6F, 0.8F);
            }
        }
        if (age > BITES[2] + 4 && age < BURST && age % 5 == 0) {
            float k = (age - BITES[2]) / (float) (BURST - BITES[2]);
            this.playSound(OtherSide.FLESH_AMALGAM_SWELL.get(), 1.6F + k, 0.7F + 0.5F * k);
            this.playSound(SoundEvents.GLASS_HIT, 2.0F, 0.6F + 0.3F * k);
            level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY() + 3.0D, this.getZ(), 10 + (int) (k * 30.0F), 1.0D + k, 0.8D + k, 1.0D + k, 0.0D);
        }
        if (age >= BURST) {
            this.burstOut(level);
        }
    }

    /** Where in the tank the {@code i}th cow floats, from its middle. */
    public static Vec3 cow(int i) {
        double a = Math.PI * 2.0D * i / 3.0D + 0.5D;
        return new Vec3(Math.cos(a) * 3.1D, 2.3D + 1.1D * i, Math.sin(a) * 3.1D);
    }

    /** The tank goes to pieces: its glass, its water, the foot it stands on. */
    public void burstOut(ServerLevel level) {
        BlockPos middle = this.blockPosition();
        int glass = 0;
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-8, 0, -8), middle.offset(8, 15, 8))) {
            BlockState state = level.getBlockState(p);
            double far = Math.hypot(p.getX() - middle.getX(), p.getZ() - middle.getZ());
            if (far < 8.3D && (state.is(Bunker.TANK_GLASS.get()) || state.is(Blocks.WATER))) {
                if (state.is(Bunker.TANK_GLASS.get())) {
                    glass++;
                    if (this.random.nextInt(3) == 0) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 5, 0.3D, 0.3D, 0.3D, 0.25D);
                    }
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
        if (glass > 20) {
            // its foot: what is between the floor and the glass
            for (BlockPos p : BlockPos.betweenClosed(middle.offset(-9, -2, -9), middle.offset(9, -1, 9))) {
                BlockState state = level.getBlockState(p);
                if (!state.isAir() && Math.hypot(p.getX() - middle.getX(), p.getZ() - middle.getZ()) < 9.2D) {
                    if (this.random.nextInt(6) == 0) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 6, 0.4D, 0.3D, 0.4D, 0.2D);
                    }
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
            this.moveTo(this.getX(), this.getY() - 2.0D, this.getZ(), this.getYRot(), 0.0F);
        }
        this.phase(RISING);
        this.gore(level, 1.0F);
        level.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, this.getSoundSource(), 4.0F, 0.6F);
        for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(14.0D), p -> !p.isSpectator())) {
            Blood.splash(player, 3);
            Vec3 away = player.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
            if (player.distanceTo(this) < 11.0F) {
                player.push(away.x * 1.1D, 0.35D, away.z * 1.1D);
                player.hurtMarked = true;
            }
        }
    }

    /** Blood everywhere. */
    private void gore(ServerLevel level, float much) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 2.5D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY() + 2.5D, this.getZ(), (int) (500 * much), 3.4D, 2.2D, 3.4D, 0.0D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHER_WART_BLOCK.defaultBlockState()), this.getX(), this.getY() + 2.5D, this.getZ(), (int) (260 * much), 2.0D, 1.6D, 2.0D, 0.6D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), this.getX(), this.getY() + 2.5D, this.getZ(), (int) (60 * much), 1.6D, 1.4D, 1.6D, 0.6D);
        this.playSound(OtherSide.FLESH_AMALGAM_BURST.get(), 4.0F, 1.0F);
    }

    // ------------------------------------------------------------------ the fight

    private void fighting(ServerLevel level) {
        float left = this.getHealth() / this.getMaxHealth();
        if (left < 0.5F && !this.raging()) {
            this.entityData.set(RAGING, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.voice(OtherSide.FLESH_AMALGAM_ROAR.get(), 4.0F, 0.85F);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.20D);
        }
        if (this.broods < 2 && left < (this.broods == 0 ? 0.7F : 0.35F)) {
            this.broods++;
            this.brood(level);
        }
        LivingEntity target = this.getTarget();
        this.lonely = target == null ? this.lonely + 1 : 0;
        if (this.lonely > 160 && this.tickCount % 10 == 0) {
            this.heal(5.0F);                                                                        // nobody is left: it mends
        }
    }

    /** Flesh Fish come out of its mouths. */
    private void brood(ServerLevel level) {
        for (int i = 0; i < 3; i++) {
            FleshFishEntity fish = OtherSide.FLESH_FISH.get().create(level);
            if (fish == null) {
                continue;
            }
            Vec3 at = this.beside(i - 1.0D, 3.6D);
            fish.moveTo(at.x, this.getY() + 1.8D, at.z, this.getYRot(), 0.0F);
            Vec3 on = Vec3.directionFromRotation(0.0F, this.yBodyRot + (i - 1) * 28.0F);
            fish.setDeltaMovement(on.x * 0.5D, 0.3D, on.z * 0.5D);
            fish.setTarget(this.getTarget());
            level.addFreshEntity(fish);
            level.sendParticles(FleshFishEntity.BLOOD_BIG, at.x, this.getY() + 1.8D, at.z, 26, 0.4D, 0.4D, 0.4D, 0.0D);
        }
        this.voice(OtherSide.FLESH_AMALGAM_GULP.get(), 2.5F, 0.6F);
    }

    /** A place {@code side} blocks to its left and {@code on} before its middle. */
    private Vec3 beside(double side, double on) {
        Vec3 look = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        return this.position().add(look.scale(on)).add(look.z * side, 0.0D, -look.x * side);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.phase() != FIGHT;
    }

    @Nullable
    @Override
    protected Move choose(LivingEntity target, double far, boolean seen) {
        if (this.phase() != FIGHT) {
            return null;
        }
        double near = far - this.getBbWidth() / 2.0D;
        boolean low = Math.abs(target.getY() - this.getY()) < 3.5D;
        int die = this.random.nextInt(10);
        Move next;
        if (!low || near > REACH - 2.4D) {
            next = seen && near < 24.0D ? SPIT : null;
        } else if (near < 2.6D) {
            next = die < 5 ? SLAM : die < 8 ? SWEEP : LASH;
        } else {
            next = die < 4 ? LASH : die < 7 ? SWEEP : SPIT;
        }
        if (next != null && next == this.last && low && this.random.nextBoolean()) {
            next = next == SPIT ? null : SPIT;                                                     // (not the same thing over and over)
        }
        return next;
    }

    @Override
    public void begin(Move move) {
        super.begin(move);
        this.last = move;
        this.swept.clear();
        this.voice(move == SPIT ? OtherSide.FLESH_AMALGAM_GULP.get() : OtherSide.FLESH_AMALGAM_AMBIENT.get(), 2.0F, move == SLAM ? 0.7F : 1.0F);
    }

    @Override
    protected int restAfter(Move move) {
        return (this.raging() ? 8 : 20) + this.random.nextInt(this.raging() ? 8 : 14);
    }

    @Override
    protected double chaseSpeed() {
        return 1.0D;
    }

    @Override
    protected boolean during(Move move, int time, LivingEntity target) {
        ServerLevel level = (ServerLevel) this.level();
        if (move == LASH && time < 17) {
            // (so that the mouth it comes out of points at them)
            this.turn(target, (float) Math.toDegrees(Math.asin(Mth.clamp(MOUTH / Math.max(2.0D, this.distanceTo(target)), 0.0D, 1.0D))), 12.0F);
        } else if (move != LASH && time < 16) {
            this.turn(target, 0.0F, move == SPIT ? 14.0F : 9.0F);
        }
        if (move == SPIT && this.raging() && time == 24) {
            this.spit(target, 4);
        }
        if (move == SWEEP && time >= SWEEP_FROM && time <= SWEEP_TO) {
            if (time == SWEEP_FROM) {
                this.voice(OtherSide.FLESH_AMALGAM_LASH.get(), 2.5F, 0.7F);
            }
            this.sweepTo(level, Mth.lerp((time - SWEEP_FROM) / (float) (SWEEP_TO - SWEEP_FROM), SWEEP_RIGHT, SWEEP_LEFT), target);
        }
        if (move == SLAM && time == 10) {
            this.voice(OtherSide.FLESH_AMALGAM_ROAR.get(), 2.5F, 1.15F);
        }
        return true;
    }

    private void turn(LivingEntity target, float more, float most) {
        float yaw = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90.0F + more;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, most));
        this.yBodyRot = this.getYRot();
    }

    @Override
    protected void strike(Move move, int n, LivingEntity target) {
        ServerLevel level = (ServerLevel) this.level();
        if (move == SPIT) {
            this.spit(target, this.raging() ? 6 : 5);
        } else if (move == LASH) {
            this.lash(level, target);
        } else if (move == SLAM) {
            this.slam(level, target);
        }
    }

    /** A burst of blood: one clot at them, the others about them. */
    private void spit(LivingEntity target, int many) {
        Vec3 from = this.beside(0.0D, 3.3D).add(0.0D, 3.6D, 0.0D);
        for (int i = 0; i < many; i++) {
            BloodClotEntity clot = new BloodClotEntity(this.level(), this);
            clot.setPos(from.x, from.y, from.z);
            Vec3 at = target.position().add(0.0D, target.getBbHeight() * 0.4D, 0.0D);
            if (i > 0) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double r = 1.2D + this.random.nextDouble() * 2.6D;
                at = at.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
            } else {
                at = at.add(target.getDeltaMovement().multiply(6.0D, 0.0D, 6.0D));
            }
            clot.toss(from, at);
            this.level().addFreshEntity(clot);
        }
        this.voice(OtherSide.FLESH_AMALGAM_SPIT.get(), 3.0F, 1.0F);
        ((ServerLevel) this.level()).sendParticles(FleshFishEntity.BLOOD_BIG, from.x, from.y, from.z, 40, 0.5D, 0.5D, 0.5D, 0.0D);
    }

    private void lash(ServerLevel level, LivingEntity target) {
        Vec3 from = this.beside(MOUTH, 1.6D);
        Vec3 to = this.beside(MOUTH, REACH);
        Vec3 way = to.subtract(from);
        for (LivingEntity other : this.within(target)) {
            double k = Mth.clamp(other.position().subtract(from).multiply(1.0D, 0.0D, 1.0D).dot(way) / way.lengthSqr(), 0.0D, 1.0D);
            Vec3 near = from.add(way.scale(k));
            if (Math.hypot(other.getX() - near.x, other.getZ() - near.z) < 0.9D + other.getBbWidth() / 2.0D && this.hit(other, 1.2F, 1.3D, 0.35D)) {
                Blood.splash(other, 2);
            }
        }
        BlockState floor = level.getBlockState(BlockPos.containing(to.x, this.getY() - 0.5D, to.z));
        for (int i = 2; i <= 8; i++) {
            Vec3 at = from.add(way.scale(i / 8.0D));
            level.sendParticles(FleshFishEntity.BLOOD_BIG, at.x, this.getY() + 0.3D, at.z, 6, 0.3D, 0.1D, 0.3D, 0.0D);
            if (!floor.isAir() && i > 4) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, this.getY() + 0.1D, at.z, 12, 0.4D, 0.1D, 0.4D, 0.15D);
            }
        }
        level.playSound(null, to.x, to.y, to.z, OtherSide.FLESH_AMALGAM_LASH.get(), this.getSoundSource(), 3.0F, 1.0F);
    }

    /** The tentacle is {@code right} degrees to its right now: whom it has passed is hit, once. */
    private void sweepTo(ServerLevel level, float right, LivingEntity target) {
        float yaw = this.yBodyRot + right;
        for (LivingEntity other : this.within(target)) {
            Vec3 to = other.position().subtract(this.position());
            float at = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            if (to.horizontalDistance() < REACH + other.getBbWidth() / 2.0D && Math.abs(Mth.wrapDegrees(at - yaw)) < 11.0F && this.swept.add(other.getId()) && this.hit(other, 0.9F, 1.6D, 0.3D)) {
                Blood.splash(other, 1);
            }
        }
        Vec3 tip = this.position().add(Vec3.directionFromRotation(0.0F, yaw).scale(REACH - 1.0D));
        level.sendParticles(FleshFishEntity.BLOOD_BIG, tip.x, this.getY() + 0.7D, tip.z, 8, 0.4D, 0.2D, 0.4D, 0.0D);
    }

    private void slam(ServerLevel level, LivingEntity target) {
        for (LivingEntity other : this.within(target)) {
            double far = this.distanceTo(other) - this.getBbWidth() / 2.0D;
            if (far < 4.2D && other.getY() < this.getY() + 1.4D) {
                this.hit(other, far < 1.5D ? 1.4F : 0.9F, 1.5D, 0.7D);
            }
        }
        BlockState floor = level.getBlockState(this.getOnPos());
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2.0D * i / 48.0D;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor.isAir() ? Blocks.STONE.defaultBlockState() : floor), this.getX() + Math.cos(a) * 4.2D, this.getY() + 0.1D, this.getZ() + Math.sin(a) * 4.2D,
                    0, Math.cos(a) * 0.6D, 0.35D, Math.sin(a) * 0.6D, 1.0D);
            level.sendParticles(ParticleTypes.CLOUD, this.getX() + Math.cos(a) * 3.4D, this.getY() + 0.15D, this.getZ() + Math.sin(a) * 3.4D, 0, Math.cos(a) * 0.5D, 0.02D, Math.sin(a) * 0.5D, 1.0D);
        }
        level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX(), this.getY() + 0.4D, this.getZ(), 60, 3.2D, 0.2D, 3.2D, 0.0D);
        this.voice(OtherSide.FLESH_AMALGAM_SLAM.get(), 3.5F, 1.0F);
    }

    /** All it could hurt that stand about where it does. */
    private java.util.List<LivingEntity> within(LivingEntity target) {
        return this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(REACH, 1.0D, REACH),
                e -> e != this && e.isAlive() && (e == target || this.foe(e)) && this.canAttack(e) && e.getY() < this.getY() + 2.6D);
    }

    // ------------------------------------------------------------------ what it looks like between times (client)

    private void look() {
        if (this.inTank()) {
            Vec3 in = this.position();
            for (int i = 0; i < 2; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double r = this.random.nextDouble() * 4.6D;
                this.level().addParticle(ParticleTypes.BUBBLE_COLUMN_UP, in.x + Math.cos(a) * r, in.y + 0.3D + this.random.nextDouble() * 6.0D, in.z + Math.sin(a) * r, 0.0D, 0.06D, 0.0D);
            }
            return;
        }
        this.deathState.animateWhen(this.isDeadOrDying(), this.tickCount);
        if (this.random.nextInt(this.raging() ? 1 : 3) == 0) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            this.level().addParticle(FleshFishEntity.BLOOD_BIG, this.getX() + Math.cos(a) * 2.9D, this.getY() + 0.4D + this.random.nextDouble() * 4.0D, this.getZ() + Math.sin(a) * 2.9D, 0.0D, -0.05D, 0.0D);
        }
    }

    // ------------------------------------------------------------------ its end

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.bossEvent.setProgress(0.0F);
        if (this.dead && !this.level().isClientSide) {
            this.voice(OtherSide.FLESH_AMALGAM_DEATH.get(), 4.0F, 1.0F);
        }
    }

    /** What it leaves comes out as it bursts. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        this.killer = source;
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) {
            return;
        }
        if (this.deathTime % Math.max(3, 12 - this.deathTime / 6) == 0) {
            float k = this.deathTime / (float) DYING;
            this.playSound(OtherSide.FLESH_AMALGAM_SWELL.get(), 2.0F + k, 0.6F + k * 0.8F);
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            level.sendParticles(FleshFishEntity.BLOOD_BIG, this.getX() + Math.cos(a) * 2.8D, this.getY() + 1.0D + this.random.nextDouble() * 4.0D, this.getZ() + Math.sin(a) * 2.8D, 36, 0.4D, 0.4D, 0.4D, 0.0D);
        }
        if (this.deathTime >= DYING) {
            this.gore(level, 1.6F);
            for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(12.0D), p -> !p.isSpectator())) {
                Blood.splash(player, 4);
            }
            super.dropAllDeathLoot(level, this.killer == null ? this.damageSources().generic() : this.killer);
            this.remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ the rest

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.phase() != FIGHT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !this.inTank() && super.isPickable();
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
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 30;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(this.inTank() ? 5.0D : 8.0D);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        int phase = this.phase();
        tag.putInt("Phase", phase == FEEDING ? TANK : phase);
        tag.putInt("Broods", this.broods);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            this.phase(tag.getInt("Phase"));
        }
        this.broods = tag.getInt("Broods");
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

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.phase() == FIGHT ? OtherSide.FLESH_AMALGAM_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.FLESH_AMALGAM_HURT.get();
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SLIME_SQUISH, 1.2F, 0.5F);
    }
}
