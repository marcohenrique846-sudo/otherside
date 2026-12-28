package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 1.95.0: the small dragon of the Nether (blockbench/nether_dragon.bbmodel), red, or the colour of snow in the Frozen Spires: the
 * same animal in two types. A wild one lets nobody run at it: it turns, growls, and if one keeps coming spits fire (ice, the
 * snow one). To one who comes slowly, crouching, with a fire charge in the hand, it stays, eats it, and is tame from then on:
 * it follows, on foot or on the wing, sits when told to and spits at what its owner fights.
 */
public class NetherDragonEntity extends TamableAnimal implements FlyingAnimal {

    public static final byte CALM = 0;
    public static final byte WARY = 1;
    public static final byte ANGRY = 2;

    /** From how far it minds what players do. */
    public static final double MIND = 14.0D;
    /** How startled it has to be to growl, and to attack. */
    public static final int GROWL_AT = 24;
    public static final int ATTACK_AT = 60;
    /** Faster than this over the ground (blocks a tick) is no longer creeping up; and running. */
    public static final double CREEP = 0.13D;
    public static final double RUN = 0.24D;
    /** The breath: when in it the ball leaves the mouth, and how long the whole of it is (ticks). */
    public static final int SPIT_AT = 9;
    public static final int SPIT_TICKS = 18;
    protected static final byte EVENT_SPIT = 72;
    /** 1.96.0: how long it takes to become colossal (ticks). */
    public static final int EVOLVE_TICKS = 100;

    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(NetherDragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(NetherDragonEntity.class, EntityDataSerializers.BYTE);

    private static final EntityDataAccessor<Boolean> EVOLVING = SynchedEntityData.defineId(NetherDragonEntity.class, EntityDataSerializers.BOOLEAN);

    /** 1.98.0: music near it (a note block, a jukebox) and it dances: how far it hears, how long one note keeps it going (ticks). */
    public static final double HEARS = 10.0D;
    public static final int DANCE_TICKS = 50;
    private static final byte EVENT_NOTE = 73;
    private static final EntityDataAccessor<Boolean> DANCING = SynchedEntityData.defineId(NetherDragonEntity.class, EntityDataSerializers.BOOLEAN);

    public final AnimationState spitState = new AnimationState();
    /** Client: how far (0..1) it is on the wing, sitting, growling; and where its wings are in their beat (seconds). */
    private float fly;
    private float flyO;
    private float sit;
    private float sitO;
    private float wary;
    private float dance;
    private float danceO;
    private float hop;
    private float hopO;
    private int music;
    private float waryO;
    public float beat;
    public float beatO;
    /** Client: how much it leans into a turn (degrees) and how steeply it climbs (-1..1). */
    public float bank;
    public float bankO;
    public float climb;
    public float climbO;

    private final PathNavigation walking;
    private final PathNavigation winging;
    private int startled;
    private int calmFor;
    private int airborne;
    /** How far it is on its way to being colossal (ticks, on both sides). */
    private int evolved;

    public NetherDragonEntity(EntityType<? extends NetherDragonEntity> type, Level level) {
        super(type, level);
        this.moveControl = new DragonMoveControl();
        this.walking = this.navigation;
        FlyingPathNavigation wings = new FlyingPathNavigation(this, level);
        wings.setCanOpenDoors(false);
        wings.setCanFloat(true);
        wings.setCanPassDoors(true);
        this.winging = wings;
        this.xpReward = 7;
        this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
        this.setPathfindingMalus(PathType.LAVA, 8.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 36.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FLYING_SPEED, 0.42D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.STEP_HEIGHT, 1.1D);
    }

    public static boolean checkDragonSpawnRules(EntityType<NetherDragonEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return reason == MobSpawnType.SPAWNER || ground.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) && !ground.is(Blocks.BEDROCK)
                && !ground.is(Blocks.NETHER_WART_BLOCK) && !ground.is(Blocks.WARPED_WART_BLOCK) && level.getFluidState(pos).isEmpty();
    }

    /** 1.97.0: every one that comes into the world is this same size, itself the young of the colossal one: no smaller ones among them. */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty, MobSpawnType reason, @javax.annotation.Nullable net.minecraft.world.entity.SpawnGroupData group) {
        return super.finalizeSpawn(level, difficulty, reason, group != null ? group : new AgeableMob.AgeableMobGroupData(false));
    }

    /** The one of snow and ice. */
    public boolean isSnow() {
        return this.getType() == OtherSide.SNOW_DRAGON.get();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLYING, false);
        builder.define(MOOD, CALM);
        builder.define(EVOLVING, false);
        builder.define(DANCING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new SpitGoal());
        this.goalSelector.addGoal(2, new DanceGoal());
        this.goalSelector.addGoal(3, new WatchGoal());
        this.goalSelector.addGoal(4, new FollowGoal());
        this.goalSelector.addGoal(5, new BreedGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new FlyAboutGoal());
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    // ------------------------------------------------------------------ its mood

    public byte getMood() {
        return this.entityData.get(MOOD);
    }

    private void setMood(byte mood) {
        if (mood != this.getMood()) {
            this.entityData.set(MOOD, mood);
            if (mood == WARY) {
                this.playSound(OtherSide.DRAGON_GROWL.get(), 1.0F, this.getVoicePitch());
            }
        }
    }

    public int getStartled() {
        return this.startled;
    }

    /**
     * How much a player who is {@code far} away and moves by {@code move} (a tick) startles it: one who runs, or jumps down at it,
     * a lot; one who walks at it, near; one who creeps, not at all.
     */
    public static int startles(double far, Vec3 move, Vec3 towards, boolean crouching) {
        double pace = move.horizontalDistance();
        if (far > MIND || crouching && pace < RUN) {
            return 0;
        }
        boolean nearer = move.x * towards.x + move.z * towards.z > 0.0D;
        double near = 1.0D - far / MIND;
        if (pace > RUN) {
            return nearer ? 3 + (int) (near * 5.0D) : far < 6.0D ? 2 : 0;
        }
        if (move.y < -0.6D && far < 8.0D) {
            return 6;
        }
        return pace > CREEP && nearer && far < 8.0D ? 1 + (int) (near * 2.5D) : far < 2.0D ? 1 : 0;
    }

    /** Wild: minds the players round it. */
    private void mind() {
        int most = 0;
        Player who = null;
        for (Player player : this.level().players()) {
            if (player.isSpectator() || player.isCreative() || !player.isAlive() || this.distanceToSqr(player) > MIND * MIND || !this.hasLineOfSight(player)) {
                continue;
            }
            int much = startles(this.distanceTo(player), player.getKnownMovement(), this.position().subtract(player.position()), player.isCrouching());
            if (much > most) {
                most = much;
                who = player;
            }
        }
        if (most > 0) {
            this.startled = Math.min(ATTACK_AT + 20, this.startled + most);
            this.calmFor = 0;
        } else if (++this.calmFor > 10 && this.startled > 0) {
            this.startled--;
        }
        if (who != null && this.startled >= ATTACK_AT && this.getTarget() == null && this.level().getDifficulty() != Difficulty.PEACEFUL) {
            this.setTarget(who);
        }
        LivingEntity target = this.getTarget();
        if (target != null && this.calmFor > 160 && this.tickCount - this.getLastHurtByMobTimestamp() > 200) {
            this.setTarget(null); // left alone a while: it lets be
            this.startled = 0;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.isEvolving()) {
            this.evolving();
            return;
        }
        if (this.isTame() || this.isBaby()) {
            this.startled = 0;
        } else {
            this.mind();
        }
        this.setMood(this.getTarget() != null ? ANGRY : this.startled >= GROWL_AT ? WARY : CALM);
        if (this.music > 0) {
            this.music--;
        }
        this.entityData.set(DANCING, this.music > 0 && this.canDance());
        this.wings();
    }

    // ------------------------------------------------------------------ 1.98.0: dancing

    /** Only the young ones dance (the colossal one is above it), and only at peace and with their feet on the ground. */
    protected boolean canDance() {
        return this.getMood() == CALM && !this.isFlying() && !this.isEvolving() && !this.isPassenger() && !this.isInWater() && this.isAlive();
    }

    public boolean isDancing() {
        return this.entityData.get(DANCING);
    }

    /** Music reached it: a {@code note} of a note block (it hops to each), or a jukebox still playing. */
    public void hear(boolean note) {
        this.music = DANCE_TICKS;
        if (note && this.isDancing()) {
            this.level().broadcastEntityEvent(this, EVENT_NOTE);
        }
    }

    /** Every game event passes here: note blocks tell of each note, a jukebox of itself every second while it plays. */
    public static void music(net.neoforged.neoforge.event.VanillaGameEvent e) {
        boolean note = e.getVanillaEvent().is(net.minecraft.world.level.gameevent.GameEvent.NOTE_BLOCK_PLAY);
        if (!e.getLevel().isClientSide() && (note || e.getVanillaEvent().is(net.minecraft.world.level.gameevent.GameEvent.JUKEBOX_PLAY))) {
            Vec3 at = e.getEventPosition();
            for (NetherDragonEntity dragon : e.getLevel().getEntitiesOfClass(NetherDragonEntity.class, net.minecraft.world.phys.AABB.ofSize(at, HEARS * 2.0D, HEARS * 2.0D, HEARS * 2.0D))) {
                dragon.hear(note);
            }
        }
    }

    // ------------------------------------------------------------------ wings

    @Override
    public boolean isFlying() {
        return this.entityData.get(FLYING);
    }

    public void setFlying(boolean flying) {
        if (flying != this.isFlying()) {
            this.navigation.stop();
            this.entityData.set(FLYING, flying);
            this.navigation = flying ? this.winging : this.walking;
            this.setNoGravity(flying);
            this.airborne = 0;
            if (flying && this.onGround()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.42D, 0.0D));
                this.playSound(OtherSide.DRAGON_FLAP.get(), 0.8F, 1.0F);
            }
        }
    }

    /** Opens its wings when it falls or stands in lava or water, and lands when there is no more reason to fly. */
    protected void wings() {
        if (this.isPassenger() || this.isLeashed() && this.onGround()) {
            this.setFlying(false);
            return;
        }
        if (!this.isFlying()) {
            boolean falls = !this.onGround() && this.fallDistance > 1.6F;
            if (!this.isOrderedToSit() && (falls || this.isInLava() || this.isInWater()) || falls && this.isOrderedToSit()) {
                this.setFlying(true);
            }
            return;
        }
        this.airborne++;
        if (this.airborne % 14 == 1 && !this.isSilent()) {
            this.playSound(OtherSide.DRAGON_FLAP.get(), 0.45F, 0.95F + this.random.nextFloat() * 0.1F);
        }
        if (this.isInLava() || this.isInWater()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.09D, 0.0D));
        } else if (this.getTarget() == null && this.navigation.isDone()) {
            // down, gently; over lava onwards to somewhere solid
            if (this.landing()) {
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.9D, 0.8D, 0.9D).add(0.0D, -0.035D, 0.0D));
                if (this.onGround() && this.airborne > 10) {
                    this.setFlying(false);
                }
            } else if (this.airborne % 20 == 0) {
                Vec3 view = this.getViewVector(0.0F);
                Vec3 on = HoverRandomPos.getPos(this, 12, 6, view.x, view.z, (float) Math.PI, 3, 1);
                if (on != null) {
                    this.navigation.moveTo(on.x, on.y, on.z, 1.0D);
                }
            }
        }
    }

    /** Whether there is ground under it to land on. */
    protected boolean landing() {
        BlockPos.MutableBlockPos p = this.blockPosition().mutable();
        for (int i = 0; i < 24; i++) {
            BlockState s = this.level().getBlockState(p);
            if (!s.getFluidState().isEmpty()) {
                return false;
            }
            if (!s.getCollisionShape(this.level(), p).isEmpty()) {
                return true;
            }
            p.move(0, -1, 0);
        }
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (this.isFlying()) {
            this.resetFallDistance();
        } else {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    @Override
    protected boolean canFlyToOwner() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return !this.isFlying();
    }

    @Override
    public boolean canFreeze() {
        return !this.isSnow() && super.canFreeze();
    }

    // ------------------------------------------------------------------ to look at

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            return;
        }
        this.evolved = this.isEvolving() ? this.evolved + 1 : 0;
        this.flyO = this.fly;
        this.sitO = this.sit;
        this.waryO = this.wary;
        this.danceO = this.dance;
        this.hopO = this.hop;
        this.beatO = this.beat;
        this.bankO = this.bank;
        this.climbO = this.climb;
        this.fly = Mth.approach(this.fly, this.isFlying() ? 1.0F : 0.0F, 0.12F);
        this.sit = Mth.approach(this.sit, this.isInSittingPose() && !this.isFlying() && !this.isDancing() ? 1.0F : 0.0F, 0.1F);
        this.wary = Mth.approach(this.wary, this.getMood() == WARY ? 1.0F : 0.0F, 0.12F);
        this.dance = Mth.approach(this.dance, this.isDancing() ? 1.0F : 0.0F, 0.125F);
        this.hop *= 0.72F;
        if (this.dance > 0.5F && this.random.nextInt(9) == 0) {
            this.level().addParticle(ParticleTypes.NOTE, this.getRandomX(0.9D), this.getY() + this.getBbHeight() + 0.2D + this.random.nextDouble() * 0.4D, this.getRandomZ(0.9D),
                    this.random.nextInt(25) / 24.0D, 0.0D, 0.0D);
        }
        double dy = this.getY() - this.yo;
        double pace = Math.sqrt(Mth.square(this.getX() - this.xo) + Mth.square(this.getZ() - this.zo));
        this.climb = Mth.lerp(0.2F, this.climb, (float) Mth.clamp(dy * 5.0D, -1.0D, 1.0D));
        this.bank = Mth.lerp(0.15F, this.bank, Mth.clamp(Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO) * 3.0F * this.fly, -32.0F, 32.0F));
        // hovering and climbing it beats hard, going fast and down it glides
        this.beat += 0.05F * (0.75F + 0.8F * Math.max(0.0F, this.climb) + (pace < 0.12D ? 0.35F : 0.0F) - 0.35F * Math.max(0.0F, -this.climb));
        if (this.isSnow() ? this.random.nextInt(8) == 0 : this.random.nextInt(28) == 0) {
            this.level().addParticle(this.isSnow() ? ParticleTypes.SNOWFLAKE : ParticleTypes.SMALL_FLAME, this.getRandomX(0.7D), this.getRandomY(), this.getRandomZ(0.7D),
                    0.0D, this.isSnow() ? -0.02D : 0.02D, 0.0D);
        }
    }

    public float fly(float partial) {
        return smooth(Mth.lerp(partial, this.flyO, this.fly));
    }

    public float sit(float partial) {
        return smooth(Mth.lerp(partial, this.sitO, this.sit));
    }

    public float wary(float partial) {
        return smooth(Mth.lerp(partial, this.waryO, this.wary));
    }

    public float dance(float partial) {
        return smooth(Mth.lerp(partial, this.danceO, this.dance));
    }

    /** The hop a note gives it, dying away. */
    public float hop(float partial) {
        return Mth.lerp(partial, this.hopO, this.hop);
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_NOTE) {
            this.hop = 1.0F;
            return;
        }
        if (id == EVENT_SPIT) {
            this.spitState.start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ food, taming, young

    /** A fire charge; the snow one takes a ball of ice too. */
    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.FIRE_CHARGE) || this.isSnow() && stack.is(OtherSide.ICE_BALL.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = this.isFood(stack);
        if (!this.isTame()) {
            if (!food) {
                return super.mobInteract(player, hand);
            }
            if (!this.level().isClientSide) {
                if (!player.isCrouching() || this.getTarget() != null) {
                    // thrust at it standing up: it takes that badly
                    this.startled = Math.min(ATTACK_AT, Math.max(this.startled + 20, GROWL_AT));
                    this.calmFor = 0;
                    return InteractionResult.CONSUME;
                }
                this.eatFrom(player, hand, stack);
                this.tame(player);
                this.startled = 0;
                this.setTarget(null);
                this.navigation.stop();
                this.level().broadcastEntityEvent(this, (byte) 7);
                Dragons.openPanel(player, this, true); // what is it to be called?
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (stack.is(Items.NAME_TAG) || this.isEvolving()) {
            return InteractionResult.PASS; // (the tag does its own work)
        }
        if (stack.is(OtherSide.COLOSSAL_HEART.get()) && this.isOwnedBy(player)) {
            if (!this.level().isClientSide && this.beginEvolving(player)) {
                stack.consume(1, player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (this.isOwnedBy(player) && player.isSecondaryUseActive() && !food) {
            if (!this.level().isClientSide) {
                Dragons.openPanel(player, this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (food && this.getHealth() < this.getMaxHealth()) {
            if (!this.level().isClientSide) {
                this.eatFrom(player, hand, stack);
                this.heal(10.0F);
                this.level().broadcastEntityEvent(this, (byte) 7);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && this.isOwnedBy(player)) {
            if (!this.level().isClientSide) {
                this.stay(!this.isOrderedToSit());
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return result;
    }

    /** Told to stay where it is, or to come along. */
    public void stay(boolean stay) {
        this.setOrderedToSit(stay);
        this.jumping = false;
        this.navigation.stop();
        this.setTarget(null);
    }

    // ------------------------------------------------------------------ 1.96.0: becoming colossal

    public boolean isEvolving() {
        return this.entityData.get(EVOLVING);
    }

    /** Whether there is room round it for what it would become. */
    public boolean roomToEvolve() {
        var kind = this.isSnow() ? OtherSide.COLOSSAL_ICE_DRAGON.get() : OtherSide.COLOSSAL_RED_DRAGON.get();
        return this.level().noCollision(this, kind.getDimensions().makeBoundingBox(this.position().add(0.0D, 0.1D, 0.0D)));
    }

    /** The heart is given to it: it begins to change, if it is grown and has the room (the player is told why not). */
    public boolean beginEvolving(Player player) {
        String why = this.isBaby() ? "young" : !this.roomToEvolve() ? "room" : null;
        if (why != null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.otherside.dragon_evolve." + why), true);
            return false;
        }
        this.setFlying(false);
        this.stay(false);
        this.setDeltaMovement(Vec3.ZERO);
        this.evolved = 0;
        this.entityData.set(EVOLVING, true);
        this.playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 0.6F);
        this.playSound(OtherSide.DRAGON_GROWL.get(), 1.5F, 0.8F);
        return true;
    }

    private void evolving() {
        this.navigation.stop();
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        this.evolved++;
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        float t = this.evolved / (float) EVOLVE_TICKS;
        if (this.evolved % 10 == 0) {
            this.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.5F + t * 2.0F, 0.8F + t * 0.6F);
        }
        // drawn in from all round, faster and faster
        for (int i = 0; i < 2 + (int) (t * 6.0F); i++) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = 4.0D + this.random.nextDouble() * 5.0D;
            double up = this.random.nextDouble() * 5.0D;
            server.sendParticles(this.isSnow() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, this.getX() + Math.cos(a) * r, this.getY() + up, this.getZ() + Math.sin(a) * r, 0,
                    -Math.cos(a), (1.0D - up) / r, -Math.sin(a), r * (this.isSnow() ? 0.09D : 0.06D));
            if (i % 3 == 0) {
                server.sendParticles(ParticleTypes.END_ROD, this.getX() + Math.cos(a) * r, this.getY() + up, this.getZ() + Math.sin(a) * r, 0, -Math.cos(a), (1.0D - up) / r, -Math.sin(a), r * 0.055D);
            }
        }
        // and a ring of it goes out along the ground with every beat
        if (this.evolved % 20 == 0) {
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2.0D * i / 40.0D;
                server.sendParticles(this.isSnow() ? ParticleTypes.CLOUD : ParticleTypes.FLAME, this.getX() + Math.cos(a), this.getY() + 0.15D, this.getZ() + Math.sin(a), 0, Math.cos(a), 0.02D, Math.sin(a), 0.25D + 0.35D * t);
            }
        }
        if (this.evolved >= EVOLVE_TICKS) {
            this.evolve(server);
        }
    }

    /** Now: the colossal one stands in its place, with its name and its owner. */
    @javax.annotation.Nullable
    public ColossalDragonEntity evolve(ServerLevel server) {
        ColossalDragonEntity great = (this.isSnow() ? OtherSide.COLOSSAL_ICE_DRAGON.get() : OtherSide.COLOSSAL_RED_DRAGON.get()).create(server);
        if (great == null) {
            return null;
        }
        great.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
        great.yBodyRot = great.yHeadRot = this.getYRot();
        great.setOwnerUUID(this.getOwnerUUID());
        great.setTame(true, true);
        great.setCustomName(this.getCustomName());
        great.setCustomNameVisible(this.isCustomNameVisible());
        great.setPersistenceRequired();
        this.discard();
        server.addFreshEntity(great);
        great.roar();
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 2.6D, this.getZ(), 2, 1.3D, 1.3D, 1.3D, 0.0D);
        server.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 3.0D, this.getZ(), 3, 1.3D, 1.3D, 1.3D, 0.0D);
        server.sendParticles(this.isSnow() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, this.getX(), this.getY() + 2.6D, this.getZ(), 300, 2.0D, 2.0D, 2.0D, 0.4D);
        server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.NEUTRAL, 3.0F, 0.6F);
        return great;
    }

    /** How far it has changed (0..1), for its look. */
    public float evolved(float partial) {
        return this.isEvolving() ? Mth.clamp((this.evolved + partial) / EVOLVE_TICKS, 0.0F, 1.0F) : 0.0F;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.isEvolving() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    private void eatFrom(Player player, InteractionHand hand, ItemStack stack) {
        this.usePlayerItem(player, hand, stack);
        this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F);
        this.gameEvent(GameEvent.EAT);
        if (this.level() instanceof ServerLevel server) {
            Vec3 mouth = this.mouth();
            server.sendParticles(this.isSnow() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z, 10, 0.1D, 0.1D, 0.1D, 0.02D);
        }
    }

    @Override
    protected void applyTamingSideEffects() {
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(this.isTame() ? 50.0D : 36.0D);
        if (this.isTame()) {
            this.setHealth(50.0F);
        }
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        NetherDragonEntity young = (this.random.nextBoolean() ? this : (NetherDragonEntity) mate).isSnow() ? OtherSide.SNOW_DRAGON.get().create(level) : OtherSide.RED_DRAGON.get().create(level);
        if (young != null && this.isTame()) {
            young.setOwnerUUID(this.getOwnerUUID());
            young.setTame(true, true);
        }
        return young;
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && this.isTame() && other instanceof NetherDragonEntity mate && !(mate instanceof ColossalDragonEntity) && mate.isTame() && !mate.isInSittingPose() && this.isInLove() && mate.isInLove();
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof Creeper || target instanceof Ghast) {
            return !(target instanceof Creeper);
        }
        if (target instanceof TamableAnimal pet) {
            return !pet.isTame() || pet.getOwner() != owner;
        }
        return !(target instanceof Player other && owner instanceof Player mine && !mine.canHarmPlayer(other)) && !(target instanceof AbstractHorse horse && horse.isTamed());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source)) {
            this.setOrderedToSit(false);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ------------------------------------------------------------------ the breath

    /** Where its mouth is. */
    public Vec3 mouth() {
        float s = this.getAgeScale();
        Vec3 way = Vec3.directionFromRotation(this.getXRot(), this.getYHeadRot());
        return this.getEyePosition().add(way.scale(1.0D * s)).add(0.0D, -0.15D * s, 0.0D);
    }

    public void spitAt(LivingEntity target) {
        Vec3 from = this.mouth();
        double far = from.distanceTo(target.position());
        // a little ahead of one who runs
        Vec3 to = new Vec3(target.getX(), target.getY(0.5D), target.getZ()).add(target.getKnownMovement().multiply(1.0D, 0.0D, 1.0D).scale(Math.min(8.0D, far * 0.6D)));
        double off = this.isTame() ? 0.03D : 0.07D;
        Vec3 way = to.subtract(from).normalize().add(this.random.triangle(0.0D, off), this.random.triangle(0.0D, off * 0.5D), this.random.triangle(0.0D, off));
        if (this.isSnow()) {
            IceBallEntity ball = new IceBallEntity(this.level(), this).damage(4.0F).straight();
            ball.setPos(from);
            ball.shoot(way.x, way.y, way.z, 1.3F, 0.0F);
            this.level().addFreshEntity(ball);
        } else {
            this.level().addFreshEntity(new DragonFireballEntity(this.level(), this, from, way));
        }
        this.playSound(this.isSnow() ? OtherSide.DRAGON_SPIT_ICE.get() : OtherSide.DRAGON_SPIT_FIRE.get(), 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
    }

    // ------------------------------------------------------------------ voice and what is saved

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isInSittingPose() && this.random.nextInt(3) > 0 ? null : OtherSide.DRAGON_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.DRAGON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.DRAGON_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.WOLF_STEP, 0.2F, 0.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Flying", this.isFlying());
        tag.putBoolean("Evolving", this.isEvolving());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(EVOLVING, tag.getBoolean("Evolving"));
        this.setFlying(tag.getBoolean("Flying"));
        this.setNoGravity(this.isFlying());
    }

    // ------------------------------------------------------------------ what it does

    /** How readily it changes its course in the air. */
    protected double agility() {
        return 0.16D;
    }

    /** On foot like any animal; on the wing it gathers speed towards where it wants to go and turns with it. */
    private class DragonMoveControl extends MoveControl {

        DragonMoveControl() {
            super(NetherDragonEntity.this);
        }

        @Override
        public void tick() {
            NetherDragonEntity me = NetherDragonEntity.this;
            if (!me.isFlying()) {
                super.tick();
                return;
            }
            me.setZza(0.0F);
            me.setYya(0.0F);
            me.setXxa(0.0F);
            if (this.operation != Operation.MOVE_TO) {
                return;
            }
            this.operation = Operation.WAIT;
            Vec3 way = new Vec3(this.wantedX - me.getX(), this.wantedY - me.getY(), this.wantedZ - me.getZ());
            double far = way.length();
            if (far < 0.05D) {
                return;
            }
            double speed = this.speedModifier * me.getAttributeValue(Attributes.FLYING_SPEED) * (me.isBaby() ? 0.8D : 1.0D);
            me.setDeltaMovement(me.getDeltaMovement().lerp(way.scale(Math.min(speed, 0.12D + far * 0.3D) / far), me.agility()));
            if (way.horizontalDistanceSqr() > 0.02D) {
                me.setYRot(this.rotlerp(me.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, (float) (me.agility() * 88.0D)));
                me.yBodyRot = me.getYRot();
            }
        }
    }

    /** Wild: stands and watches the one who startles it, or the one who creeps up to it with food. */
    private class WatchGoal extends Goal {

        private Player who;

        WatchGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            NetherDragonEntity me = NetherDragonEntity.this;
            if (me.isTame() || me.isFlying()) {
                return false;
            }
            this.who = me.level().getNearestPlayer(me, MIND);
            return this.who != null && (me.getMood() == WARY || this.offers());
        }

        private boolean offers() {
            return this.who.isCrouching() && (NetherDragonEntity.this.isFood(this.who.getMainHandItem()) || NetherDragonEntity.this.isFood(this.who.getOffhandItem()));
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void tick() {
            NetherDragonEntity.this.getNavigation().stop();
            NetherDragonEntity.this.getLookControl().setLookAt(this.who, 30.0F, 30.0F);
        }
    }

    /** 1.98.0: stays put while it dances. */
    private class DanceGoal extends Goal {

        DanceGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return NetherDragonEntity.this.isDancing();
        }

        @Override
        public void tick() {
            NetherDragonEntity.this.getNavigation().stop();
        }
    }

    /** Spits at its target from some way off, rising into the air when it has been at it a while or cannot reach it. */
    private class SpitGoal extends Goal {

        private int time = -1;
        private int rest;
        private int at;
        private int blind;

        SpitGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = NetherDragonEntity.this.getTarget();
            return target != null && target.isAlive() && !NetherDragonEntity.this.isBaby() && !NetherDragonEntity.this.isOrderedToSit();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.time = -1;
            this.rest = 4;
            this.at = 0;
            this.blind = 0;
        }

        @Override
        public void tick() {
            NetherDragonEntity me = NetherDragonEntity.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }
            this.at++;
            boolean seen = me.getSensing().hasLineOfSight(target);
            this.blind = seen ? 0 : this.blind + 1;
            double far = me.distanceTo(target);
            me.getLookControl().setLookAt(target, 40.0F, 40.0F);
            if (this.blind > 200 || me.isTame() && me.getOwner() != null && me.distanceToSqr(me.getOwner()) > 34 * 34) {
                me.setTarget(null);
                return;
            }
            if (!me.isFlying() && (this.at > 50 || far < 5.0D || this.blind > 20) && !me.isLeashed()) {
                me.setFlying(true);
            }
            if (this.time >= 0) {
                this.time++;
                if (me.isFlying()) {
                    me.setDeltaMovement(me.getDeltaMovement().scale(0.85D));
                } else {
                    me.getNavigation().stop();
                }
                me.setYRot(Mth.approachDegrees(me.getYRot(), me.getYHeadRot(), 20.0F));
                if (this.time == SPIT_AT) {
                    me.spitAt(target);
                }
                if (this.time >= SPIT_TICKS) {
                    this.time = -1;
                    this.rest = 16 + me.random.nextInt(16);
                }
                return;
            }
            if (--this.rest <= 0 && seen && far < 20.0D) {
                this.time = 0;
                me.getNavigation().stop();
                me.level().broadcastEntityEvent(me, EVENT_SPIT);
            } else if (this.at % 12 == 0) {
                if (far > 14.0D || !seen) {
                    me.getNavigation().moveTo(target.getX(), target.getY() + (me.isFlying() ? 3.0D : 0.0D), target.getZ(), 1.1D);
                } else if (me.isFlying()) {
                    // round it, some eight blocks off and above
                    double a = Math.atan2(me.getZ() - target.getZ(), me.getX() - target.getX()) + (me.getId() % 2 == 0 ? 0.6D : -0.6D);
                    me.getNavigation().moveTo(target.getX() + Math.cos(a) * 8.0D, target.getY() + 3.5D, target.getZ() + Math.sin(a) * 8.0D, 0.8D);
                }
            }
        }
    }

    /** Tame: stays by its owner, on foot when near, on the wing when not. */
    private class FollowGoal extends Goal {

        private LivingEntity owner;
        private int again;

        FollowGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.owner = NetherDragonEntity.this.getOwner();
            return this.owner != null && !NetherDragonEntity.this.unableToMoveToOwner() && NetherDragonEntity.this.distanceToSqr(this.owner) > 49.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return this.owner.isAlive() && !NetherDragonEntity.this.unableToMoveToOwner() && NetherDragonEntity.this.distanceToSqr(this.owner) > 12.0D;
        }

        @Override
        public void start() {
            this.again = 0;
        }

        @Override
        public void stop() {
            NetherDragonEntity.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            NetherDragonEntity me = NetherDragonEntity.this;
            me.getLookControl().setLookAt(this.owner, 20.0F, 30.0F);
            if (--this.again > 0) {
                return;
            }
            this.again = this.adjustedTickDelay(8);
            if (me.shouldTryTeleportToOwner() && me.distanceToSqr(this.owner) > 26 * 26) {
                me.tryToTeleportToOwner();
                return;
            }
            double far = me.distanceToSqr(this.owner);
            if (!me.isFlying() && (far > 13 * 13 || Math.abs(this.owner.getY() - me.getY()) > 3.0D || me.getNavigation().isStuck())) {
                me.setFlying(true);
            }
            me.getNavigation().moveTo(this.owner.getX(), this.owner.getY() + (me.isFlying() && far > 36.0D ? 2.0D : 0.0D), this.owner.getZ(), me.isFlying() ? 1.15D : 1.2D);
        }
    }

    /** Now and then it takes wing for a while. */
    private class FlyAboutGoal extends Goal {

        private int legs;

        FlyAboutGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            NetherDragonEntity me = NetherDragonEntity.this;
            return me.getMood() == CALM && !me.isOrderedToSit() && !me.isLeashed() && me.random.nextInt(reducedTickDelay(me.isTame() ? 900 : 420)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return NetherDragonEntity.this.getMood() == CALM && !NetherDragonEntity.this.isOrderedToSit() && (this.legs > 0 || !NetherDragonEntity.this.getNavigation().isDone());
        }

        @Override
        public void start() {
            this.legs = 2 + NetherDragonEntity.this.random.nextInt(4);
            NetherDragonEntity.this.setFlying(true);
        }

        @Override
        public void tick() {
            NetherDragonEntity me = NetherDragonEntity.this;
            if (me.getNavigation().isDone() && this.legs > 0) {
                this.legs--;
                Vec3 view = me.getViewVector(0.0F);
                Vec3 to = HoverRandomPos.getPos(me, 14, 7, view.x, view.z, (float) Math.PI / 2.0F, 6, 2);
                if (to != null) {
                    me.getNavigation().moveTo(to.x, to.y, to.z, 0.85D);
                }
            }
        }
    }
}
