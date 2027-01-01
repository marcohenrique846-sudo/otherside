package com.marco.otherside.beast;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.Boiling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 1.105.0: the crocodile of swamps, rivers and lakes (blockbench/crocodile.bbmodel), and the red one of the Crimson Eden's Ember Fen. It lies
 * in the water with only its eyes and its back out of it, or basks on the shore; whoever bathes near it, or comes too close, is bitten, and in
 * the water dragged round in its roll. The red one lives in water that boils and breathes fire.
 */
public class CrocodileEntity extends PathfinderMob {

    public static final Beast.Move BITE = new Beast.Move(0, 18, 8);
    /** Its fire pours from the first of these ticks to the second. */
    public static final Beast.Move BREATH = new Beast.Move(1, 56, 12, 46);
    public static final Beast.Move ROLL = new Beast.Move(2, 30, 7, 15, 23);

    /** How far its fire reaches, and how near one on land may come. */
    public static final double FIRE = 7.5D;
    public static final double TOO_NEAR = 4.0D;
    /** Who bathes this near is hunted. */
    public static final double BATHING = 12.0D;
    private static final int EVENTS = 70;

    private static final EntityDataAccessor<Boolean> BASKING = SynchedEntityData.defineId(CrocodileEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimationState[] states = {new AnimationState(), new AnimationState(), new AnimationState()};
    /** Client: how far it swims, and how far it lies. */
    private float swim;
    private float swimO;
    private float lie;
    private float lieO;
    /** Client: ticks into its breath, or -1. */
    private int blowing = -1;
    private int fed = 300;
    private int dry;
    private int breathAgain = 40;
    private int rollAgain;

    public CrocodileEntity(EntityType<? extends CrocodileEntity> type, Level level) {
        super(type, level);
        this.xpReward = this.isCrimson() ? 10 : 6;
        this.moveControl = new CrocodileMoveControl();
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        if (this.isCrimson()) {
            this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
            this.setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
        }
    }

    public boolean isCrimson() {
        return this.getType() == OtherSide.CRIMSON_CROCODILE.get();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 36.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.2D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.STEP_HEIGHT, 1.1D);
    }

    public static AttributeSupplier.Builder createCrimsonAttributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 56.0D).add(Attributes.ATTACK_DAMAGE, 9.0D).add(Attributes.ARMOR, 8.0D);
    }

    /** On the water, or on the ground where water is a few steps off. */
    public static boolean checkCrocodileSpawnRules(EntityType<CrocodileEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) {
            return true;
        }
        if (level.getFluidState(pos.below()).is(FluidTags.WATER) || level.getFluidState(pos).is(FluidTags.WATER)) {
            return level.canSeeSky(pos.above()) && level.getBlockState(pos.above()).isAir();
        }
        BlockState ground = level.getBlockState(pos.below());
        return ground.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) && !ground.is(BlockTags.LEAVES) && waterBy(level, pos, 5) != null;
    }

    /** The nearest open water to {@code pos}, among the blocks about it, or null. */
    @Nullable
    private static BlockPos waterBy(LevelReader level, BlockPos pos, int far) {
        BlockPos best = null;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int r = 1; r <= far && best == null; r++) {
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6.0D;
                int x = pos.getX() + (int) Math.round(Math.cos(a) * r);
                int z = pos.getZ() + (int) Math.round(Math.sin(a) * r);
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                for (int y = pos.getY(); y >= pos.getY() - 3; y--) {
                    if (level.getFluidState(at.set(x, y, z)).is(FluidTags.WATER) && level.getBlockState(at.above()).isAir()) {
                        return at.immutable();
                    }
                }
            }
        }
        return best;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BASKING, false);
    }

    public boolean isBasking() {
        return this.entityData.get(BASKING);
    }

    public void setBasking(boolean basking) {
        this.entityData.set(BASKING, basking);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FightGoal());
        this.goalSelector.addGoal(3, new ToWaterGoal());
        this.goalSelector.addGoal(4, new BaskGoal());
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.75D, 160));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, this::provokedBy));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, 40, true, false, this::preysOn));
    }

    public boolean provokedBy(LivingEntity player) {
        if (this.level().getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        double far = this.distanceTo(player);
        return far < (this.isCrimson() ? TOO_NEAR * 2.0D : TOO_NEAR) || player.isInWater() && !(player.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat) && far < BATHING;
    }

    /** What comes to drink: only when it is hungry, and only what is by the water. */
    public boolean preysOn(LivingEntity prey) {
        return this.fed <= 0 && prey.getBbWidth() < 1.2F && !(prey instanceof TamableAnimal pet && pet.isTame()) && !prey.hasCustomName()
                && this.distanceTo(prey) < 10.0F && (prey.isInWater() || waterBy(this.level(), prey.blockPosition(), 4) != null);
    }

    public void hungry() {
        this.fed = 0;
    }

    public AnimationState state(int id) {
        return this.states[id];
    }

    /** For pictures and for the sketches: plays {@code move} with nothing before it. */
    public void show(Beast.Move move) {
        this.level().broadcastEntityEvent(this, (byte) (EVENTS + move.id()));
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= EVENTS && id < EVENTS + this.states.length) {
            this.states[id - EVENTS].start(this.tickCount);
            this.blowing = id - EVENTS == BREATH.id() ? 0 : -1;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ how it moves

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.swimO = this.swim;
            this.lieO = this.lie;
            this.swim = Mth.clamp(this.swim + (this.isInWater() && !this.onGround() ? 0.12F : -0.12F), 0.0F, 1.0F);
            this.lie = Mth.clamp(this.lie + (this.isBasking() ? 0.05F : -0.1F), 0.0F, 1.0F);
            if (this.blowing >= 0 && ++this.blowing > BREATH.at()[0]) {
                this.flames();
                this.blowing = this.blowing > BREATH.at()[1] ? -1 : this.blowing;
            }
        } else {
            this.fed = Math.max(0, this.fed - 1);
            this.breathAgain = Math.max(0, this.breathAgain - 1);
            this.rollAgain = Math.max(0, this.rollAgain - 1);
            this.dry = this.isInWater() ? 0 : this.dry + 1;
        }
    }

    public float swimming(float partial) {
        return (float) Mth.smoothstep(Mth.lerp(partial, this.swimO, this.swim));
    }

    public float lying(float partial) {
        return (float) Mth.smoothstep(Mth.lerp(partial, this.lieO, this.lie));
    }

    /** For pictures: at once into how it lies or swims. */
    public void pose(float swim, float lie) {
        this.swim = this.swimO = swim;
        this.lie = this.lieO = lie;
    }

    @Override
    public void travel(Vec3 way) {
        if (!this.isControlledByLocalInstance() || !this.isInWater()) {
            super.travel(way);
            return;
        }
        // only the eyes and the back stand out of the water
        double deep = this.getFluidHeight(FluidTags.WATER) - this.getBbHeight() * 0.74D;
        double lift = Mth.clamp(deep * 0.05D, -0.05D, this.getNavigation().isDone() || this.getTarget() == null ? 0.045D : 0.012D);
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, lift, 0.0D));
        this.move(MoverType.SELF, this.getDeltaMovement());
        Vec3 now = this.getDeltaMovement();
        if (this.horizontalCollision && this.isFree(now.x, 0.7D, now.z) && !this.getNavigation().isDone()) {
            now = new Vec3(now.x, 0.32D, now.z); // (up the bank)
        }
        this.setDeltaMovement(now.multiply(0.88D, 0.8D, 0.88D));
        this.calculateEntityAnimation(false);
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 35;
    }

    /** It turns like the long thing it is, and in the water gathers speed from its tail. */
    private class CrocodileMoveControl extends MoveControl {

        CrocodileMoveControl() {
            super(CrocodileEntity.this);
        }

        @Override
        public void tick() {
            if (!this.mob.isInWater()) {
                float was = this.mob.getYRot();
                super.tick();
                this.mob.setYRot(was + Mth.clamp(Mth.wrapDegrees(this.mob.getYRot() - was), -12.0F, 12.0F));
                return;
            }
            this.mob.setSpeed(0.0F);
            this.mob.setZza(0.0F);
            this.mob.setYya(0.0F);
            if (this.operation != Operation.MOVE_TO) {
                return;
            }
            this.operation = Operation.WAIT;
            Vec3 to = new Vec3(this.wantedX - this.mob.getX(), this.wantedY - this.mob.getY(), this.wantedZ - this.mob.getZ());
            if (to.lengthSqr() < 1.0E-5D) {
                return;
            }
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.mob.setYRot(this.rotlerp(this.mob.getYRot(), yaw, 12.0F));
            this.mob.yBodyRot = this.mob.getYRot();
            double pace = this.speedModifier * 0.024D * (this.mob.getTarget() != null ? 1.25D : 1.0D);
            Vec3 ahead = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
            double turn = Math.max(0.25D, 1.0D - Mth.degreesDifferenceAbs(this.mob.getYRot(), yaw) / 90.0D);
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().add(ahead.x * pace * turn, Mth.clamp(to.y, -1.0D, 1.0D) * 0.03D, ahead.z * pace * turn));
        }
    }

    // ------------------------------------------------------------------ jaws and fire

    /** Where its jaws meet. */
    public Vec3 jaws() {
        return this.position().add(Vec3.directionFromRotation(0.0F, this.yHeadRot).scale(1.7D * this.reach())).add(0.0D, 0.55D * this.reach(), 0.0D);
    }

    /** How large it is against the sheet's. */
    public float reach() {
        return this.isCrimson() ? 1.2F : 1.0F;
    }

    private Vec3 breathWay(float partial) {
        return Vec3.directionFromRotation(this.getViewXRot(partial), this.getViewYRot(partial) + 8.0F * Mth.sin((this.tickCount + partial) * 0.4F));
    }

    private void flames() {
        Vec3 from = this.jaws();
        Vec3 way = this.breathWay(1.0F);
        for (int i = 0; i < 7; i++) {
            double pace = 0.32D + this.random.nextDouble() * 0.28D;
            Vec3 v = way.scale(pace).add(this.random.triangle(0.0D, 0.055D), this.random.triangle(0.012D, 0.045D), this.random.triangle(0.0D, 0.055D));
            this.level().addParticle(i == 6 ? ParticleTypes.LARGE_SMOKE : i == 5 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME,
                    from.x + v.x * this.random.nextDouble(), from.y + v.y * this.random.nextDouble(), from.z + v.z * this.random.nextDouble(), v.x, v.y, v.z);
        }
        if (this.random.nextInt(4) == 0) {
            this.level().addParticle(ParticleTypes.LAVA, from.x + way.x, from.y + way.y, from.z + way.z, 0.0D, 0.0D, 0.0D);
        }
    }

    private boolean bites(Entity target, double by) {
        return this.getBoundingBox().inflate(by, 0.7D, by).intersects(target.getBoundingBox());
    }

    private void burn(@Nullable LivingEntity target) {
        Vec3 from = this.jaws();
        Vec3 way = this.breathWay(1.0F);
        for (LivingEntity other : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(FIRE + 2.0D),
                e -> e != this && e.isAlive() && !(e instanceof CrocodileEntity) && (e == target || e instanceof Player) && this.canAttack(e))) {
            Vec3 to = other.getBoundingBox().getCenter().subtract(from);
            double far = to.length();
            if (far > FIRE || far > 1.5D && to.scale(1.0D / far).dot(way) < 0.86D || !this.hasLineOfSight(other)
                    || other.fireImmune() || other.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                continue;
            }
            if (other.hurt(this.damageSources().source(Boiling.CROCODILE_FIRE, this), 4.0F)) {
                other.igniteForSeconds(4.0F);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity prey && !prey.isAlive() && !(prey instanceof Player)) {
            this.fed = 4800 + this.random.nextInt(4800);
            this.heal(8.0F);
        }
        return hit;
    }

    private final class FightGoal extends Goal {
        @Nullable
        private Beast.Move move;
        private int time;
        private int rest;
        private int lost;

        FightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = CrocodileEntity.this.getTarget();
            return target != null && target.isAlive() && CrocodileEntity.this.canAttack(target);
        }

        /** It does not go far from its water: one who runs inland is let go. */
        @Override
        public boolean canContinueToUse() {
            return this.canUse() && (this.move != null || this.lost < 100 && CrocodileEntity.this.dry < 300
                    && CrocodileEntity.this.distanceTo(CrocodileEntity.this.getTarget()) < CrocodileEntity.this.getAttributeValue(Attributes.FOLLOW_RANGE));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.move = null;
            this.rest = this.lost = 0;
            CrocodileEntity.this.setBasking(false);
            CrocodileEntity.this.setAggressive(true);
        }

        @Override
        public void stop() {
            this.move = null;
            CrocodileEntity.this.setAggressive(false);
            CrocodileEntity.this.setTarget(null);
            CrocodileEntity.this.getNavigation().stop();
        }

        private void begin(Beast.Move next) {
            this.move = next;
            this.time = 0;
            CrocodileEntity.this.getNavigation().stop();
            CrocodileEntity.this.show(next);
        }

        @Override
        public void tick() {
            CrocodileEntity me = CrocodileEntity.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }
            me.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.move != null) {
                this.time++;
                this.during(me, target);
                if (this.move != null && this.time >= this.move.total()) {
                    this.rest = this.move == BITE ? 10 : 14;
                    this.move = null;
                }
                return;
            }
            this.rest--;
            boolean seen = me.getSensing().hasLineOfSight(target);
            this.lost = seen ? 0 : this.lost + 1;
            double far = me.distanceTo(target);
            if (this.rest <= 0 && seen && me.isCrimson() && me.breathAgain <= 0 && far > 2.5D && far < FIRE - 0.5D) {
                me.breathAgain = 110 + me.random.nextInt(60);
                this.begin(BREATH);
            } else if (this.rest <= 0 && seen && me.bites(target, 1.5D)) {
                this.begin(BITE);
            } else if (me.bites(target, 0.8D)) {
                me.getNavigation().stop();
                this.face(me, target, 12.0F);
            } else if (me.getNavigation().isDone() || me.tickCount % 8 == 0) {
                me.getNavigation().moveTo(target, 1.35D);
            }
        }

        private void face(CrocodileEntity me, LivingEntity target, float most) {
            float yaw = (float) (Mth.atan2(target.getZ() - me.getZ(), target.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90.0F;
            me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, most));
            me.yBodyRot = me.getYRot();
        }

        private void during(CrocodileEntity me, LivingEntity target) {
            if (this.move == BITE) {
                this.face(me, target, 14.0F);
                if (this.time == 5) {
                    Vec3 to = target.position().subtract(me.position()).multiply(1.0D, 0.0D, 1.0D);
                    if (to.lengthSqr() > 1.2D) {
                        me.setDeltaMovement(me.getDeltaMovement().add(to.normalize().scale(me.isInWater() ? 0.34D : 0.3D)));
                    }
                } else if (this.time == BITE.at()[0]) {
                    me.playSound(OtherSide.CROCODILE_BITE.get(), 1.0F, 0.9F + me.random.nextFloat() * 0.2F);
                    if (me.bites(target, 1.5D) && me.hasLineOfSight(target) && me.doHurtTarget(target) && target.isAlive()
                            && me.isInWater() && target.isInWater() && target.getBbWidth() < 1.2F && me.rollAgain <= 0 && !target.isPassenger()) {
                        me.rollAgain = 160;
                        this.begin(ROLL);
                    }
                }
            } else if (this.move == BREATH) {
                this.face(me, target, 5.0F);
                if (this.time == 2) {
                    me.playSound(OtherSide.CROCODILE_HISS.get(), 1.2F, 0.7F);
                }
                if (this.time >= BREATH.at()[0] && this.time <= BREATH.at()[1]) {
                    if (this.time % 9 == 3) {
                        me.playSound(OtherSide.CROCODILE_FIRE_BREATH.get(), 1.1F, 0.8F + me.random.nextFloat() * 0.25F);
                    }
                    if (this.time % 5 == 0) {
                        me.burn(target);
                    }
                }
            } else if (this.move == ROLL) {
                // its teeth hold what they have while it turns
                if (!target.isInWater() || !me.bites(target, 2.5D)) {
                    this.move = null;
                    this.rest = 12;
                    return;
                }
                Vec3 pull = me.jaws().subtract(target.getBoundingBox().getCenter());
                target.setDeltaMovement(pull.scale(0.3D));
                target.hurtMarked = true;
                if (this.time == 2) {
                    me.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.8F);
                }
                for (int at : ROLL.at()) {
                    if (this.time == at) {
                        target.hurt(me.damageSources().mobAttack(me), (float) me.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.35F);
                        me.playSound(SoundEvents.PLAYER_SPLASH, 0.8F, 0.7F + me.random.nextFloat() * 0.3F);
                    }
                }
                if (me.level() instanceof net.minecraft.server.level.ServerLevel level) {
                    double y = me.getY() + Math.min(me.getFluidHeight(FluidTags.WATER), 1.2D);
                    level.sendParticles(ParticleTypes.SPLASH, me.getX(), y, me.getZ(), 14, 1.1D, 0.1D, 1.1D, 0.1D);
                    level.sendParticles(ParticleTypes.BUBBLE, me.getX(), y - 0.4D, me.getZ(), 6, 0.9D, 0.2D, 0.9D, 0.05D);
                }
            }
        }
    }

    /** Back to the water when it has been long out of it. */
    private final class ToWaterGoal extends Goal {
        private BlockPos to;

        ToWaterGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (CrocodileEntity.this.isInWater() || CrocodileEntity.this.isBasking() || CrocodileEntity.this.dry < 300 || CrocodileEntity.this.random.nextInt(reducedTickDelay(30)) != 0) {
                return false;
            }
            this.to = waterBy(CrocodileEntity.this.level(), CrocodileEntity.this.blockPosition(), 16);
            return this.to != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !CrocodileEntity.this.isInWater() && !CrocodileEntity.this.getNavigation().isDone();
        }

        @Override
        public void start() {
            CrocodileEntity.this.getNavigation().moveTo(this.to.getX() + 0.5D, this.to.getY(), this.to.getZ() + 0.5D, 0.9D);
        }
    }

    /** On the shore, by day, with its jaws a little open. */
    private final class BaskGoal extends Goal {
        private int time;

        BaskGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return CrocodileEntity.this.random.nextInt(reducedTickDelay(260)) == 0 && CrocodileEntity.this.onGround() && !CrocodileEntity.this.isInWater()
                    && CrocodileEntity.this.dry < 1200 && CrocodileEntity.this.getNavigation().isDone()
                    && waterBy(CrocodileEntity.this.level(), CrocodileEntity.this.blockPosition(), 8) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.time > 0 && CrocodileEntity.this.getTarget() == null && CrocodileEntity.this.hurtTime == 0 && CrocodileEntity.this.onGround();
        }

        @Override
        public void start() {
            this.time = this.adjustedTickDelay(500 + CrocodileEntity.this.random.nextInt(900));
            CrocodileEntity.this.getNavigation().stop();
            CrocodileEntity.this.setBasking(true);
        }

        @Override
        public void tick() {
            this.time--;
            CrocodileEntity.this.dry = Math.min(CrocodileEntity.this.dry, 290);
        }

        @Override
        public void stop() {
            CrocodileEntity.this.setBasking(false);
        }
    }

    // ------------------------------------------------------------------ voice and what is saved

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 3;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isBasking() ? null : OtherSide.CROCODILE_GROWL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.CROCODILE_HISS.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.CROCODILE_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (this.isCrimson() ? 0.82F : 1.0F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.TURTLE_SHAMBLE, 0.25F, 0.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fed", this.fed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Fed")) {
            this.fed = tag.getInt("Fed");
        }
    }
}
