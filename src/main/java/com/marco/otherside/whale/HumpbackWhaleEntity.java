package com.marco.otherside.whale;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import javax.annotation.Nullable;

/**
 * 1.92.0: the humpback whale (after Marco's reference sheet; blockbench/humpback_whale.bbmodel). She cruises the oceans, of
 * the Spirit Dimension too; every so often she comes up, lies at the surface blowing, and goes under again with her flukes
 * in the air. One can walk about on her back ({@link WhaleBack}); while someone does, she stays up and swims slowly.
 * <p>
 * Which way she heads and how she tilts are synced as they are (the game's own bytes are too coarse for seventeen blocks
 * of whale), and each side works her stroke out for itself.
 */
public class HumpbackWhaleEntity extends WaterAnimal {

    public static final int CRUISE = 0;
    public static final int RISE = 1;
    public static final int SURFACE = 2;
    public static final int DIVE = 3;

    /** Her back over the water (blocks) when she lies at the surface. */
    public static final double DRY = 0.42D;
    /** Where her position is, under the surface, when she lies at it. */
    public static final double AFLOAT = WhalePose.BACK * WhalePose.UNIT - DRY;
    /** How much higher than that she heaves herself as she comes up, before she settles. */
    private static final double HEAVE = 1.5D;
    /** How long (ticks) a dive lasts at most; at its start she only tips over, her flukes rising out of the water. */
    private static final int DIVING = 400;
    private static final int TIPPING = 55;
    /** The least water (blocks, from the surface down) she lives in. */
    public static final int DEEP = 13;
    /** No other whale spawns within this. */
    private static final double APART = 96.0D;

    private static final EntityDataAccessor<Float> HEADING = SynchedEntityData.defineId(HumpbackWhaleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT = SynchedEntityData.defineId(HumpbackWhaleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(HumpbackWhaleEntity.class, EntityDataSerializers.INT);
    /** Counts her breaths (the client blows a spout at each). */
    private static final EntityDataAccessor<Integer> BREATHS = SynchedEntityData.defineId(HumpbackWhaleEntity.class, EntityDataSerializers.INT);

    private final WhalePart[] parts;

    // how she lies: now, and a tick ago
    private float yaw;
    private float yawO;
    private float pitch;
    private float pitchO;
    private float phase;
    private float phaseO;
    private float much = 0.6F;
    private float muchO = 0.6F;
    private float turn;
    private float turnO;
    /** How far her mouth is open, singing. */
    private float song;
    private float songO;
    private int singing;
    @Nullable
    private WhalePose settled;

    // her mind (server)
    private int left = 400;
    private int breathe = 20;
    private int ridden;
    private float wish;
    private float way;
    private float turning;
    private double depth = 9.0D;
    private double speed = 0.08D;
    /** The last surface found over her, NaN: none open to the air. */
    private double surface = Double.NaN;
    private double floor = -64.0D;

    public HumpbackWhaleEntity(EntityType<? extends HumpbackWhaleEntity> type, Level level) {
        super(type, level);
        this.parts = new WhalePart[]{new WhalePart(this, 0, 2.4F, 2.2F), new WhalePart(this, 2, 2.6F, 2.6F), new WhalePart(this, 4, 2.3F, 2.3F),
                new WhalePart(this, 5, 1.5F, 1.5F), new WhalePart(this, 7, 2.2F, 1.0F)};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1); // the parts' ids follow hers
        this.noCulling = false;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 140.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEADING, 0.0F);
        builder.define(TILT, 0.0F);
        builder.define(MODE, CRUISE);
        builder.define(BREATHS, 0);
    }

    // ---------------------------------------------------------------------
    // where she spawns
    // ---------------------------------------------------------------------

    /** Deep, open water, away from other whales. */
    public static boolean checkWhaleSpawnRules(EntityType<HumpbackWhaleEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (pos.getY() > level.getSeaLevel() - 4 || !roomy(level, pos)) {
            return false;
        }
        return reason != MobSpawnType.NATURAL || level.getEntitiesOfClass(HumpbackWhaleEntity.class, new AABB(pos).inflate(APART)).isEmpty();
    }

    /** Whether all round {@code pos} there is water for a whale, and {@link #DEEP} of it from the surface down. */
    public static boolean roomy(LevelReader level, BlockPos pos) {
        int top = level.getSeaLevel() - 1;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int[] d : new int[][]{{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}, {6, 6}, {6, -6}, {-6, 6}, {-6, -6}}) {
            if (!level.hasChunkAt(pos.getX() + d[0], pos.getZ() + d[1])) {
                return false;
            }
            for (int y : new int[]{pos.getY() + 1, top - DEEP + 1, top - 4}) {
                if (!level.getFluidState(at.set(pos.getX() + d[0], y, pos.getZ() + d[1])).is(FluidTags.WATER)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        this.head(this.random.nextFloat() * 360.0F);
        this.left = 200 + this.random.nextInt(500);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    /** She does not fade away while she may be in sight. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return distance > 110.0D * 110.0D;
    }

    // ---------------------------------------------------------------------
    // her body
    // ---------------------------------------------------------------------

    /** Sets which way she heads, at once. */
    public void head(float yaw) {
        this.yaw = this.yawO = this.wish = this.way = Mth.wrapDegrees(yaw);
        this.turned();
        this.yRotO = this.yBodyRotO = this.yHeadRotO = this.yaw;
        if (!this.level().isClientSide) {
            this.entityData.set(HEADING, this.yaw);
        }
        this.settled = null;
    }

    /** Moves her there, turned that way, within the tick (for the tests: her own mind does it otherwise). */
    public void swimTo(Vec3 at, float yaw) {
        this.setPos(at);
        this.yaw = Mth.wrapDegrees(yaw);
        this.entityData.set(HEADING, this.yaw);
    }

    private void turned() {
        this.setYRot(this.yaw);
        this.yBodyRot = this.yaw;
        this.yHeadRot = this.yaw;
    }

    /** How she lies, {@code partial} of the way through the tick. */
    public WhalePose pose(float partial) {
        return new WhalePose(Mth.lerp(partial, this.xo, this.getX()), Mth.lerp(partial, this.yo, this.getY()), Mth.lerp(partial, this.zo, this.getZ()),
                Mth.rotLerp(partial, this.yawO, this.yaw), this.getPitch(partial), this.getPhase(partial), this.getMuch(partial), this.getTurn(partial));
    }

    /** How she lay at the end of the last tick: what is solid of her until the end of this one. */
    public WhalePose settled() {
        if (this.settled == null) {
            this.settled = this.pose(1.0F);
        }
        return this.settled;
    }

    void settle(WhalePose pose) {
        this.settled = pose;
        for (WhalePart part : this.parts) {
            WhalePose.Box b = WhalePose.BODY[part.box];
            Vec3 middle = pose.at(b.piece(), 0.0D, (b.y0() + b.y1()) * 0.5D, (b.z0() + b.z1()) * 0.5D);
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(middle.x, middle.y - part.getBbHeight() * 0.5D, middle.z);
        }
    }

    public float getPitch(float partial) {
        return Mth.lerp(partial, this.pitchO, this.pitch);
    }

    public float getPhase(float partial) {
        return Mth.lerp(partial, this.phaseO, this.phase);
    }

    public float getMuch(float partial) {
        return Mth.lerp(partial, this.muchO, this.much);
    }

    public float getTurn(float partial) {
        return Mth.lerp(partial, this.turnO, this.turn);
    }

    /** How far (0..1) her mouth is open. */
    public float getSong(float partial) {
        return Mth.lerp(partial, this.songO, this.song);
    }

    public int getMode() {
        return this.entityData.get(MODE);
    }

    public int getBreaths() {
        return this.entityData.get(BREATHS);
    }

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

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        WhaleBack.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        WhaleBack.remove(this);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.settled().bounds.inflate(3.0D);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
    }

    // ---------------------------------------------------------------------
    // a tick
    // ---------------------------------------------------------------------

    @Override
    public void tick() {
        this.yawO = this.yaw;
        this.pitchO = this.pitch;
        this.phaseO = this.phase;
        this.muchO = this.much;
        this.turnO = this.turn;
        this.songO = this.song;
        super.tick();
        if (this.level().isClientSide) {
            if (this.tickCount <= 1) {
                this.yaw = this.yawO = this.entityData.get(HEADING);
                this.pitch = this.pitchO = this.entityData.get(TILT);
            }
            this.yaw = Mth.wrapDegrees(this.yaw + Mth.wrapDegrees(this.entityData.get(HEADING) - this.yaw) * 0.3F);
            this.pitch += (this.entityData.get(TILT) - this.pitch) * 0.3F;
        }
        this.turned();
        this.yRotO = this.yBodyRotO = this.yHeadRotO = this.yawO;
        this.turn += (Mth.wrapDegrees(this.yaw - this.yawO) - this.turn) * 0.08F;
        // her stroke: longer and stronger the faster she goes; almost still at the surface
        double going = Math.sqrt(Mth.square(this.getX() - this.xo) + Mth.square(this.getY() - this.yo) + Mth.square(this.getZ() - this.zo));
        this.phase += (float) (0.035D + Math.min(going, 0.3D) * 0.55D);
        if (this.phase > Mth.TWO_PI * 64.0F) {
            this.phase -= Mth.TWO_PI * 64.0F;
            this.phaseO -= Mth.TWO_PI * 64.0F;
        }
        float strength = this.getMode() == SURFACE ? 0.28F : (float) Mth.clamp(0.45D + going * 4.0D, 0.45D, 1.0D);
        this.much += (strength - this.much) * 0.04F;
        if (this.singing > 0) {
            this.singing--;
        }
        this.song += ((this.singing > 0 ? 1.0F : 0.0F) - this.song) * 0.08F;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!this.isInWater()) {
            return;
        }
        if (this.tickCount % 5 == 1) {
            this.sound();
        }
        this.mind();
        this.steer();
        // the way she goes, and how she tilts for the height she wants
        double wanted = this.height();
        double off = wanted - this.getY();
        float tilt = switch (this.getMode()) {
            case RISE -> (float) Mth.clamp(off * 9.0D, 0.0D, 26.0D);
            case DIVE -> (float) Mth.clamp(off * 7.0D, -36.0D, 0.0D);
            case SURFACE -> 0.0F;
            default -> (float) Mth.clamp(off * 4.0D, -14.0D, 14.0D);
        };
        this.pitch += (tilt - this.pitch) * 0.05F;
        double fast = switch (this.getMode()) {
            case RISE -> 0.22D;
            case DIVE -> 0.15D;
            case SURFACE -> this.ridden > 0 ? 0.055D : 0.05D;
            default -> 0.1D;
        };
        this.speed += (fast - this.speed) * 0.04D;
        double yr = Math.toRadians(this.yaw);
        double pr = Math.toRadians(this.pitch);
        double up = Math.sin(pr) * this.speed + Mth.clamp(off * 0.05D, -0.04D, 0.04D);
        if (this.getMode() == DIVE) {
            double t = Mth.clamp((DIVING - this.left) / (double) TIPPING, 0.0D, 1.0D);
            up *= t * t;
        }
        this.setDeltaMovement(-Math.sin(yr) * Math.cos(pr) * this.speed, up, Math.cos(yr) * Math.cos(pr) * this.speed);
        this.entityData.set(HEADING, this.yaw);
        this.entityData.set(TILT, this.pitch);
    }

    /** The height she wants to be at. */
    private double height() {
        if (Double.isNaN(this.surface)) {
            return Math.max(this.floor + 4.0D, this.getY());
        }
        double afloat = this.surface - AFLOAT;
        if (this.getMode() == RISE) {
            return afloat + HEAVE;
        }
        if (this.getMode() == SURFACE) {
            return afloat;
        }
        return Math.min(afloat - 2.0D, Math.max(this.floor + 2.5D, afloat - this.depth));
    }

    /** What she is about: cruising, coming up, lying at the surface, going down. */
    private void mind() {
        if (this.tickCount % 10 == 0) {
            boolean someone = !this.level().getEntitiesOfClass(Player.class, this.settled().bounds.inflate(1.0D, 3.0D, 1.0D),
                    p -> !p.isSpectator() && WhaleBack.on(p) == this).isEmpty();
            this.ridden = someone ? 100 : Math.max(0, this.ridden - 10);
        }
        this.left--;
        int mode = this.getMode();
        double off = Double.isNaN(this.surface) ? Double.NaN : this.height() - this.getY();
        switch (mode) {
            case CRUISE -> {
                if (this.left <= 0 && !Double.isNaN(off)) {
                    this.set(RISE, 900);
                }
            }
            case RISE -> {
                if (Double.isNaN(off) || this.left <= 0) {
                    this.set(CRUISE, 200);
                } else if (off < 0.25D) {
                    this.set(SURFACE, 420 + this.random.nextInt(300));
                    this.breathe = 12;
                }
            }
            case SURFACE -> {
                if (--this.breathe <= 0) {
                    this.breathe = 90 + this.random.nextInt(60);
                    this.entityData.set(BREATHS, this.getBreaths() + 1);
                    this.playSound(OtherSide.WHALE_BLOW.get(), 3.0F, 0.94F + this.random.nextFloat() * 0.12F);
                }
                if (this.ridden > 0) {
                    this.left = Math.max(this.left, 120);
                }
                if (this.left <= 0 || Double.isNaN(off)) {
                    this.depth = 7.0D + this.random.nextInt(12);
                    this.set(DIVE, DIVING);
                }
            }
            default -> {
                if (this.left <= 0 || this.getY() < this.height() + 1.0D) {
                    this.set(CRUISE, 700 + this.random.nextInt(900));
                }
            }
        }
    }

    private void set(int mode, int left) {
        this.entityData.set(MODE, mode);
        this.left = left;
    }

    /** She goes down (or comes up) now. */
    public void go(int mode) {
        this.set(mode, mode == RISE ? 900 : DIVING);
    }

    /** Finds the surface over her and the floor under her. */
    private void sound() {
        Level level = this.level();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(this.getX(), this.getY() + 0.5D, this.getZ());
        while (at.getY() < level.getMaxBuildHeight() && level.getFluidState(at).is(FluidTags.WATER)) {
            at.move(Direction.UP);
        }
        BlockPos top = at.below();
        this.surface = level.getBlockState(at).isAir() && level.getFluidState(top).is(FluidTags.WATER)
                ? top.getY() + level.getFluidState(top).getHeight(level, top) : Double.NaN;
        at.set(this.getX(), this.getY(), this.getZ());
        int far = 0;
        while (at.getY() > level.getMinBuildHeight() && far++ < 40 && level.getFluidState(at).is(FluidTags.WATER)) {
            at.move(Direction.DOWN);
        }
        this.floor = at.getY() + 1.0D;
    }

    /** Whether the water {@code far} blocks off that way takes her. */
    private boolean clear(float yaw, double far) {
        double r = Math.toRadians(yaw);
        double x = this.getX() - Math.sin(r) * far;
        double z = this.getZ() + Math.cos(r) * far;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        double low = Math.min(this.getY(), Double.isNaN(this.surface) ? this.getY() : this.surface - 6.0D);
        for (double y : new double[]{low - 0.5D, this.getY() + 1.0D}) {
            if (!this.level().hasChunkAt(at.set(x, y, z)) || !this.level().getFluidState(at).is(FluidTags.WATER)) {
                return false;
            }
        }
        return true;
    }

    /** Wanders slowly, and turns from the shore in good time. */
    private void steer() {
        if (this.tickCount % 10 == 0) {
            if (this.random.nextInt(this.ridden > 0 ? 24 : 12) == 0) {
                this.wish = Mth.wrapDegrees(this.way + (this.random.nextFloat() - 0.5F) * 110.0F);
            }
            this.way = this.wish;
            if (!this.clear(this.wish, 12.0D) || !this.clear(this.wish, 18.0D) || !this.clear(this.yaw, 11.0D)) {
                float best = this.yaw + 180.0F;
                int side = Mth.wrapDegrees(this.wish - this.yaw) >= 0.0F ? 1 : -1;
                search:
                for (int a = 30; a <= 180; a += 30) {
                    for (int s : new int[]{side, -side}) {
                        float to = this.yaw + a * s;
                        if (this.clear(to, 10.0D) && this.clear(to, 18.0D)) {
                            best = to;
                            break search;
                        }
                    }
                }
                this.way = this.wish = Mth.wrapDegrees(best);
            }
        }
        float most = this.ridden > 0 ? 0.45F : 0.8F;
        float turn = Mth.clamp(Mth.wrapDegrees(this.way - this.yaw) * 0.03F, -most, most);
        this.turning += (turn - this.turning) * 0.05F;
        this.yaw = Mth.wrapDegrees(this.yaw + this.turning);
    }

    @Override
    public void travel(Vec3 input) {
        if (this.isEffectiveAi() && this.isInWater()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
        } else if (!this.isInWater()) {
            super.travel(Vec3.ZERO);
        }
    }

    @Override
    protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
        return new net.minecraft.world.entity.ai.control.BodyRotationControl(this) {
            @Override
            public void clientTick() {
            }
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && this.getMode() != DIVE && source.getEntity() != null) {
            this.ridden = 0;
            this.depth = 16.0D;
            this.set(DIVE, DIVING);
        }
        return hurt;
    }

    // ---------------------------------------------------------------------
    // her voice
    // ---------------------------------------------------------------------

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return OtherSide.WHALE_SONG.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        this.level().broadcastEntityEvent(this, SING);
    }

    private static final byte SING = 100;

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SING) {
            this.singing = 70;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.WHALE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.WHALE_HURT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    @Override
    protected int getBaseExperienceReward() {
        return 8 + this.random.nextInt(5);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Heading", this.yaw);
        tag.putInt("Mode", this.getMode());
        tag.putInt("Left", this.left);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Heading")) {
            this.head(tag.getFloat("Heading"));
            this.entityData.set(MODE, Mth.clamp(tag.getInt("Mode"), CRUISE, DIVE));
            this.left = tag.getInt("Left");
        }
    }
}
