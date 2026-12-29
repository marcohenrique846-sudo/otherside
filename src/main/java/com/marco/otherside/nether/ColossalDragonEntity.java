package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 1.96.0: what a tame dragon of the Nether becomes with a Colossal Heart ({@link Dragons}): some sixteen blocks from the snout
 * to the tip of the tail (1.97.0; ten more before) (blockbench/colossal_dragon.bbmodel), of ice or red.
 * <ul>
 *   <li>Its owner rides it, one more behind them. On foot it goes where one steers it; jumping it takes wing, and then flies
 *       where one looks, gathering speed; still, it hovers. The attack key makes it breathe ({@link DragonOrbEntity}).</li>
 *   <li>Left alone it goes over to its owner when they are far and lands by them, circles over what they fight, and lies down
 *       when told to stay. It is far too big for path-finding: it flies straight, and is brought to its owner when stuck.</li>
 * </ul>
 */
public class ColossalDragonEntity extends NetherDragonEntity {

    /** Texels of the model to a block. */
    public static final float TEXELS = 10.0F;
    /** Its breath: when the orbs leave (ticks), how long the whole of it is, and how long until the next. */
    private static final int[] ORBS_AT = {10, 14, 18};
    public static final int BREATH_TICKS = 26;
    public static final int BREATH_AGAIN = 34;
    private static final byte EVENT_ROAR = 73;
    /** How fast it flies with a rider at most (blocks a tick), and how fast it rises. */
    public static final double TOP_SPEED = 1.3D;
    private static final double RISE = 0.5D;

    public final AnimationState roarState = new AnimationState();
    /** Client: how far (0..1) it is gliding on still wings instead of beating them. */
    private float glide;
    private float glideO;

    /** Server: the rider holds the jump key. */
    private boolean lift;
    private int breath = -1;
    private int again;
    private int aloft;
    private int hint;
    /** Where it is ridden: how fast it goes ahead. */
    private double pace;

    public ColossalDragonEntity(EntityType<? extends ColossalDragonEntity> type, Level level) {
        super(type, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 300.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.85D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.STEP_HEIGHT, 2.1D);
    }

    @Override
    public boolean isSnow() {
        return this.getType() == OtherSide.COLOSSAL_ICE_DRAGON.get();
    }

    @Override
    protected boolean canDance() {
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new AttendGoal());
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        // 1.101.0: a tamed one minds nobody but whom its owner hits and who hits its owner
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return !ColossalDragonEntity.this.isTame() && super.canUse();
            }
        });
    }

    @Override
    protected void applyTamingSideEffects() {
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
        this.setHealth(300.0F);
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || super.isInvulnerableTo(source);
    }

    /** Its neck, tail and wings reach far past the box it stands in. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(10.5D, 6.0D, 10.5D);
    }

    // ------------------------------------------------------------------ to deal with

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.NAME_TAG)) {
            return InteractionResult.PASS;
        }
        boolean client = this.level().isClientSide;
        if (this.isFood(stack) && (!this.isTame() || this.getHealth() < this.getMaxHealth())) {
            if (!client) {
                this.usePlayerItem(player, hand, stack);
                this.playSound(SoundEvents.GENERIC_EAT, 2.0F, 0.5F);
                if (this.isTame()) {
                    this.heal(25.0F);
                } else {
                    this.tame(player);
                }
                this.level().broadcastEntityEvent(this, (byte) 7);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (!this.isTame() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.isOwnedBy(player) && player.isSecondaryUseActive()) {
            if (!client) {
                Dragons.openPanel(player, this);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (this.canAddPassenger(player) && (this.isOwnedBy(player) || this.getControllingPassenger() != null)) {
            if (!client) {
                if (this.isOwnedBy(player)) {
                    this.setOrderedToSit(false);
                    this.setInSittingPose(false);
                    this.setTarget(null);
                    this.hint = 60;
                }
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ ridden

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 2;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof Player player && this.isOwnedBy(player)) {
                return player;
            }
        }
        return null;
    }

    /** What the client's rider asks for: up, while the jump key is held. */
    public void setLift(boolean lift) {
        this.lift = lift;
    }

    /** Whether there is ground right under it (a ridden one's own "on ground" is not kept on the server). */
    private boolean grounded() {
        return this.onGround() || !this.level().noCollision(this, this.getBoundingBox().move(0.0D, -0.2D, 0.0D));
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (!this.isControlledByLocalInstance()) {
            if (!this.level().isClientSide) {
                // (its head goes where its rider looks for the others too, and for where its breath leaves)
                this.yBodyRot = this.getYRot();
                this.yHeadRot = this.getYRot() + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - this.getYRot()), -55.0F, 55.0F);
            }
            return;
        }
        // it comes round to where its rider looks, heavily; its head goes before
        float off = Mth.wrapDegrees(rider.getYRot() - this.getYRot());
        float most = this.isFlying() ? 4.2F : 3.2F;
        this.setYRot(this.getYRot() + Mth.clamp(off * 0.14F, -most, most));
        this.setXRot(Mth.clamp(rider.getXRot(), -50.0F, 50.0F) * 0.6F);
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot() + Mth.clamp(off, -55.0F, 55.0F);
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(rider.xxa * 0.3D, 0.0D, rider.zza > 0.0F ? rider.zza : rider.zza * 0.35D);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public void travel(Vec3 input) {
        if (this.isFlying() && this.getControllingPassenger() instanceof Player rider && this.isControlledByLocalInstance()) {
            this.setDeltaMovement(this.steered(this.getDeltaMovement(), rider.zza, rider.getXRot(), Dragons.clientLift.getAsBoolean()));
            this.move(MoverType.SELF, this.getDeltaMovement());
            if (this.horizontalCollision) {
                this.pace *= 0.6D;
            }
            this.calculateEntityAnimation(true);
            return;
        }
        this.pace = 0.0D;
        super.travel(input);
    }

    /** Its next movement in the air: on where it faces and its rider looks, up while the key is held; slow to gather speed and to lose it. */
    Vec3 steered(Vec3 now, float ahead, float pitch, boolean up) {
        Vec3 way = Vec3.directionFromRotation(Mth.clamp(pitch, -70.0F, 70.0F), this.getYRot());
        // (downhill it goes faster, uphill slower)
        double want = ahead > 0.0F ? TOP_SPEED * (1.0D - way.y * 0.25D) : ahead < 0.0F ? -0.15D : 0.0D;
        this.pace = Mth.lerp(want > this.pace ? 0.025D : 0.05D, this.pace, want);
        Vec3 to = way.scale(this.pace).add(0.0D, up ? RISE : 0.0D, 0.0D);
        return now.lerp(to, 0.13D);
    }

    /**
     * Where a rider sits: on the bare back between the wings (the second one behind), as the body stands in the animations: it
     * leans into turns, points up and down and is carried up and down by the beat.
     */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        boolean second = this.getPassengers().indexOf(passenger) > 0;
        double up = 17.4D;
        double ahead = second ? 1.0D : 10.0D;
        double pitch = this.climb * CLIMB * this.fly(1.0F);
        double lean = this.bank * Mth.DEG_TO_RAD * this.fly(1.0F);
        double y = up * Math.cos(pitch) + ahead * Math.sin(pitch);
        double z = ahead * Math.cos(pitch) - up * Math.sin(pitch);
        double x = y * Math.sin(lean);
        double bob = -4.0D * Math.sin(Math.PI * 2.0D * (this.beat / 2.0D - 0.06D)) * this.fly(1.0F) * (1.0D - this.glide(1.0F));
        double lying = -27.5D * this.sit(1.0F);
        return new Vec3(x, 42.0D + y * Math.cos(lean) + bob + lying, z).scale(1.0D / TEXELS).yRot(-this.yBodyRot * Mth.DEG_TO_RAD);
    }

    /** How far its body points up as it climbs (radians). */
    public static final float CLIMB = 0.35F;

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        if (passenger instanceof LivingEntity living) {
            living.yBodyRot = this.yBodyRot;
        }
    }

    /** Off it, beside it, on the ground; high up, one floats down. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (int i = 0; i < 8; i++) {
            // (left, right, before it...)
            double a = (this.getYRot() + new int[]{-90, 90, 45, -45, 0, 135, -135, 180}[i]) * Mth.DEG_TO_RAD;
            double x = this.getX() - Math.sin(a) * (this.getBbWidth() * 0.7D + 1.0D);
            double z = this.getZ() + Math.cos(a) * (this.getBbWidth() * 0.7D + 1.0D);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos p = BlockPos.containing(x, this.getY() + dy, z);
                double floor = this.level().getBlockFloorHeight(p);
                if (net.minecraft.world.entity.vehicle.DismountHelper.isBlockFloorValid(floor)) {
                    Vec3 at = new Vec3(x, p.getY() + floor, z);
                    if (this.level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(at)) && this.level().getFluidState(p).isEmpty()) {
                        return at;
                    }
                }
            }
        }
        if (!this.level().isClientSide) {
            passenger.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false, true));
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ------------------------------------------------------------------ on the wing

    @Override
    protected void wings() {
        if (this.again > 0) {
            this.again--;
        }
        this.breathing();
        boolean ground = this.grounded();
        if (this.isFlying()) {
            this.aloft++;
            if (this.aloft % 38 == 8 && !this.isSilent()) {
                this.playSound(OtherSide.DRAGON_FLAP.get(), 2.2F, 0.5F + this.random.nextFloat() * 0.06F);
            }
        } else {
            this.aloft = 0;
        }
        if (this.getControllingPassenger() instanceof Player rider) {
            if (this.hint > 0 && --this.hint == 0) {
                rider.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.otherside.dragon_ride"), true);
            }
            if (!this.isFlying()) {
                this.lost = ground ? 0 : this.lost + 1;
                if (this.lift || this.lost > 6 || this.isInWater() || this.isInLava()) {
                    this.setFlying(true);
                }
            } else if (ground && !this.lift && this.aloft > 20) {
                this.land();
            }
            return;
        }
        this.lift = false;
        if (!this.isFlying()) {
            this.lost = ground ? 0 : this.lost + 1;
            if (this.lost > 6 || this.isInWater() || this.isInLava()) {
                this.setFlying(true);
            }
        } else if (this.isOrderedToSit() || !this.isTame() && this.getTarget() == null) {
            this.descend(ground);
        }
    }

    private int lost;

    private void land() {
        this.setFlying(false);
        this.playSound(SoundEvents.RAVAGER_STEP, 2.5F, 0.5F);
        if (this.level() instanceof ServerLevel server) {
            BlockState ground = this.getBlockStateOn();
            if (!ground.isAir()) {
                server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.2D, this.getZ(), 90, 2.1D, 0.2D, 2.1D, 0.15D);
            }
            server.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3D, this.getZ(), 30, 1.8D, 0.1D, 1.8D, 0.12D);
        }
    }

    /** Down to the ground under it, if there is any. */
    private void descend(boolean ground) {
        if (ground && this.aloft > 20) {
            this.setDeltaMovement(Vec3.ZERO);
            this.land();
        } else if (this.landing()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.88D, 0.9D, 0.88D).add(0.0D, -0.035D, 0.0D));
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.85D));
        }
    }

    @Override
    protected double agility() {
        return 0.07D;
    }

    // ------------------------------------------------------------------ the breath

    /** Begins to breathe (false: it cannot yet). */
    public boolean breathe() {
        if (this.breath >= 0 || this.again > 0) {
            return false;
        }
        this.breath = 0;
        this.again = BREATH_AGAIN;
        this.level().broadcastEntityEvent(this, EVENT_SPIT);
        return true;
    }

    private void breathing() {
        if (this.breath < 0) {
            return;
        }
        this.breath++;
        for (int at : ORBS_AT) {
            if (this.breath == at) {
                this.orb();
            }
        }
        if (this.breath >= BREATH_TICKS) {
            this.breath = -1;
        }
    }

    /** One orb out of its mouth: at what its rider looks at, or at its target. */
    private void orb() {
        Vec3 from = this.mouth();
        Vec3 way;
        if (this.getControllingPassenger() instanceof Player rider) {
            Vec3 eye = rider.getEyePosition();
            Vec3 look = eye.add(rider.getLookAngle().scale(90.0D));
            Vec3 to = this.level().clip(new ClipContext(eye, look, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
            way = to.subtract(from);
            if (way.dot(rider.getLookAngle()) < 4.0D) {
                way = rider.getLookAngle(); // (something right before its nose)
            }
        } else if (this.getTarget() != null) {
            LivingEntity target = this.getTarget();
            way = target.getBoundingBox().getCenter().add(target.getKnownMovement().multiply(1.0D, 0.0D, 1.0D).scale(from.distanceTo(target.position()) / 1.6D)).subtract(from);
        } else {
            way = Vec3.directionFromRotation(this.getXRot(), this.getYHeadRot());
        }
        DragonOrbEntity orb = new DragonOrbEntity(this.level(), this, from, way.normalize().add(this.random.triangle(0.0D, 0.03D), this.random.triangle(0.0D, 0.03D), this.random.triangle(0.0D, 0.03D)));
        if (this.isTame() && this.getControllingPassenger() == null) {
            orb.only(this.getTarget());
        }
        this.level().addFreshEntity(orb);
        this.level().playSound(null, from.x, from.y, from.z, this.isSnow() ? OtherSide.DRAGON_SPIT_ICE.get() : OtherSide.DRAGON_SPIT_FIRE.get(), SoundSource.NEUTRAL, 3.0F, 0.6F + this.random.nextFloat() * 0.1F);
    }

    /** Where its mouth is: between the jaws, as its neck stands ({@link ColossalDragonPose}). */
    @Override
    public Vec3 mouth() {
        float climb = (float) Mth.clamp(this.getKnownMovement().y * 5.0D, -1.0D, 1.0D);
        return this.position().add(ColossalDragonPose.mouth(this.isFlying(), this.isInSittingPose(), this.breath >= 0, this.yBodyRot,
                Mth.wrapDegrees(this.getYHeadRot() - this.yBodyRot), this.getXRot(), climb));
    }

    @Override
    public void spitAt(LivingEntity target) {
        this.setTarget(target);
        this.breathe();
    }

    public void roar() {
        this.level().broadcastEntityEvent(this, EVENT_ROAR);
        this.playSound(OtherSide.DRAGON_ROAR.get(), 6.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_ROAR) {
            this.roarState.start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ to look at

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            return;
        }
        this.glideO = this.glide;
        double pace = Math.sqrt(Mth.square(this.getX() - this.xo) + Mth.square(this.getZ() - this.zo));
        // fast and level, or down, it glides, with a few beats now and then
        boolean still = pace > 0.55D && this.climb < 0.25F && (this.climb < -0.2F || this.tickCount % 140 > 45);
        this.glide = Mth.approach(this.glide, still ? 1.0F : 0.0F, 0.06F);
        for (int i = 0; i < 2; i++) {
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(this.isSnow() ? ParticleTypes.SNOWFLAKE : this.random.nextInt(3) == 0 ? ParticleTypes.LAVA : ParticleTypes.SMALL_FLAME, this.getRandomX(1.4D),
                        this.getY() + this.random.nextDouble() * 7.0D, this.getRandomZ(1.4D), 0.0D, this.isSnow() ? -0.05D : 0.02D, 0.0D);
            }
        }
    }

    public float glide(float partial) {
        float t = Mth.lerp(partial, this.glideO, this.glide);
        return t * t * (3.0F - 2.0F * t);
    }

    // ------------------------------------------------------------------ voice

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isInSittingPose() && this.random.nextInt(3) > 0 ? null : OtherSide.DRAGON_AMBIENT.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + this.random.nextFloat() * 0.06F;
    }

    @Override
    protected float getSoundVolume() {
        return 2.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.RAVAGER_STEP, 1.4F, 0.55F);
    }

    @Override
    protected float nextStep() {
        return this.moveDist + 2.2F;
    }

    // ------------------------------------------------------------------ left alone

    /** By its owner's side, or over what they fight. */
    private class AttendGoal extends Goal {

        private double round;
        private int rest;

        AttendGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            ColossalDragonEntity me = ColossalDragonEntity.this;
            if (me.isOrderedToSit() || me.getControllingPassenger() != null) {
                return false;
            }
            return me.getTarget() != null || me.isFlying() && me.isTame() || this.far();
        }

        private boolean far() {
            ColossalDragonEntity me = ColossalDragonEntity.this;
            LivingEntity owner = me.getOwner();
            return owner != null && owner.isAlive() && !owner.isSpectator() && me.distanceToSqr(owner) > 22.0D * 22.0D;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.rest = 20;
        }

        @Override
        public void tick() {
            ColossalDragonEntity me = ColossalDragonEntity.this;
            LivingEntity owner = me.getOwner();
            LivingEntity target = me.getTarget();
            boolean near = owner == null || owner.level() == me.level() && me.distanceToSqr(owner) < 96.0D * 96.0D;
            if (target != null && target.isAlive() && near) {
                if (!me.isFlying()) {
                    me.setFlying(true);
                }
                me.getLookControl().setLookAt(target, 12.0F, 40.0F);
                this.round += 0.018D;
                me.getMoveControl().setWantedPosition(target.getX() + Math.cos(this.round) * 16.0D, target.getY() + 7.0D + Math.sin(this.round * 1.7D) * 3.0D, target.getZ() + Math.sin(this.round) * 16.0D, 0.7D);
                if (--this.rest <= 0 && me.distanceTo(target) < 60.0F && me.hasLineOfSight(target)) {
                    this.rest = 45 + me.random.nextInt(30);
                    me.breathe();
                }
                return;
            }
            if (owner == null || owner.level() != me.level()) {
                me.descend(me.grounded());
                return;
            }
            double far = Math.sqrt(Mth.square(owner.getX() - me.getX()) + Mth.square(owner.getZ() - me.getZ()));
            if (me.distanceToSqr(owner) > 80.0D * 80.0D || me.horizontalCollision && far > 34.0D && me.tickCount % 60 == 0) {
                me.comeTo(owner);
                return;
            }
            me.getLookControl().setLookAt(owner, 12.0F, 40.0F);
            if (!me.isFlying()) {
                if (far > 22.0D || Math.abs(owner.getY() - me.getY()) > 14.0D) {
                    me.setFlying(true);
                }
            } else if (far > 12.0D || Math.abs(owner.getY() - me.getY()) > 26.0D) {
                me.getMoveControl().setWantedPosition(owner.getX(), owner.getY() + 7.0D, owner.getZ(), Math.min(1.2D, 0.35D + far * 0.02D));
                if (me.horizontalCollision) {
                    me.setDeltaMovement(me.getDeltaMovement().add(0.0D, 0.06D, 0.0D));
                }
            } else if (far < 5.0D && !me.landingClear(owner)) {
                // not on top of them
                Vec3 off = me.position().subtract(owner.position()).multiply(1.0D, 0.0D, 1.0D);
                off = off.lengthSqr() < 0.01D ? Vec3.directionFromRotation(0.0F, me.getYRot()) : off.normalize();
                me.getMoveControl().setWantedPosition(owner.getX() + off.x * 9.0D, me.getY(), owner.getZ() + off.z * 9.0D, 0.4D);
            } else {
                me.descend(me.grounded());
            }
        }
    }

    private boolean landingClear(LivingEntity owner) {
        return owner.getY() > this.getY() + 1.0D || Mth.square(owner.getX() - this.getX()) + Mth.square(owner.getZ() - this.getZ()) > 25.0D;
    }

    /** Brought into the air behind {@code owner}, where there is room for it. */
    boolean comeTo(LivingEntity owner) {
        for (int i = 0; i < 12; i++) {
            double a = (owner.getYRot() + 180.0F + (i - 6) * 25.0F) * Mth.DEG_TO_RAD;
            double x = owner.getX() - Math.sin(a) * 11.0D;
            double z = owner.getZ() + Math.cos(a) * 11.0D;
            for (int up = 12; up >= 0; up -= 4) {
                if (this.level().noCollision(this, this.getDimensions(Pose.STANDING).makeBoundingBox(x, owner.getY() + up, z).inflate(0.5D, 0.0D, 0.5D))) {
                    this.moveTo(x, owner.getY() + up, z, owner.getYRot(), 0.0F);
                    this.setDeltaMovement(Vec3.ZERO);
                    this.setFlying(true);
                    return true;
                }
            }
        }
        return false;
    }
}
