package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.MonitorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Saf, the artificial intelligence of Saf's castle: a big monitor on the wall facing the entrance. She sleeps (screen
 * off) until a player steps into the castle, then boots up (a few glitchy frames), greets them and turns the castle's
 * dark monitors to her face. Right-click her to talk (the conversation is drawn by the client, see
 * {@link SafDialogue}). Once nobody has been inside for a while she goes back to sleep. She cannot be hurt; a player
 * in creative mode removes her with a hit.
 */
public class SafEntity extends Entity {

    public static final int STATE_OFF = 0;
    public static final int STATE_BOOTING = 1;
    public static final int STATE_ON = 2;
    /** Shut down for good (her core was beaten): a dark screen that never wakes again. */
    public static final int STATE_DEAD = 3;
    /** Her core only: fighting in the arena, and dazed after an overload. */
    public static final int STATE_FIGHT = 4;
    public static final int STATE_STUNNED = 5;
    /** Her core, beaten: glitching for a moment before she shuts down. */
    public static final int STATE_DYING = 6;
    /** How long she takes to boot. */
    public static final int BOOT_TICKS = 40;
    /** How long she talks when she greets someone coming in. */
    public static final int GREETING_TICKS = 100;
    /** She goes back to sleep after nobody has been inside this long. */
    public static final int SLEEP_AFTER = 200;
    private static final int CHECK_INTERVAL = 5;
    /** The castle's structure, whose box is "inside". */
    public static final ResourceKey<Structure> CASTLE = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_castle"));
    /** Outside the castle (spawned by hand, tests): the box around her that counts as inside. */
    public static final int FALLBACK_REACH = 20;
    /** She watches visitors this close, turning this far at most from the way she faces on the wall. */
    public static final double WATCH_RANGE = 24.0D;
    public static final float WATCH_TURN = 50.0F;
    /** The middle of her screen, over her position (the point she turns and tilts round). */
    public static final double SCREEN_HEIGHT = 1.6D;

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(SafEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> TALKING = SynchedEntityData.defineId(SafEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> AREA_MIN = SynchedEntityData.defineId(SafEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> AREA_MAX = SynchedEntityData.defineId(SafEntity.class, EntityDataSerializers.VECTOR3);
    /** A line the server makes her say (a {@link SafDialogue} node), shown to the players around; the count changes with each line. */
    private static final EntityDataAccessor<String> SPEECH = SynchedEntityData.defineId(SafEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SPEECH_COUNT = SynchedEntityData.defineId(SafEntity.class, EntityDataSerializers.INT);

    /** Set by the client: opens the conversation with this Saf. */
    public static Consumer<SafEntity> openChat = saf -> {
    };

    private boolean areaKnown;
    private int timer;
    private int emptyTicks;
    private final Set<UUID> inside = new HashSet<>();
    private final List<BlockPos> monitors = new ArrayList<>();
    /** Which way her screen faces at rest (on the wall), and the visitor she turns to watch while awake. */
    private float restYaw = Float.NaN;
    @javax.annotation.Nullable
    private Player watching;

    public SafEntity(EntityType<? extends SafEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, (byte) STATE_OFF);
        builder.define(TALKING, 0);
        builder.define(AREA_MIN, new Vector3f());
        builder.define(AREA_MAX, new Vector3f());
        builder.define(SPEECH, "");
        builder.define(SPEECH_COUNT, 0);
    }

    public int getState() {
        return this.entityData.get(STATE);
    }

    public boolean isTalking() {
        return this.entityData.get(TALKING) > 0;
    }

    protected void setState(int state) {
        this.entityData.set(STATE, (byte) state);
    }

    /** The last line the server made her say, and its number (0: none yet). */
    public String getSpeech() {
        return this.entityData.get(SPEECH);
    }

    public int getSpeechCount() {
        return this.entityData.get(SPEECH_COUNT);
    }

    /** Says {@code node} (a {@link SafDialogue} line) to the players around, as a passing message. */
    public void say(String node) {
        this.entityData.set(SPEECH, node);
        this.entityData.set(SPEECH_COUNT, this.getSpeechCount() + 1);
        this.entityData.set(TALKING, GREETING_TICKS);
    }

    /** Her core: the boss in the arena under the building. */
    public boolean isCore() {
        return false;
    }

    /** Shuts her down for good: her screen and her monitors go dark and she never wakes again. */
    public void shutDown(ServerLevel level) {
        if (this.getState() == STATE_DEAD) {
            return;
        }
        this.setState(STATE_DEAD);
        this.entityData.set(TALKING, 0);
        this.monitorsOff(level);
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.NEUTRAL, 1.2F, 0.6F);
    }

    /** The box that counts as inside the castle (synced, so the client knows when to play the castle's music). */
    public AABB getArea() {
        Vector3f min = this.entityData.get(AREA_MIN);
        Vector3f max = this.entityData.get(AREA_MAX);
        if (min.equals(max)) {
            return fallbackArea();
        }
        return new AABB(min.x, min.y, min.z, max.x, max.y, max.z);
    }

    public boolean isInside(Entity entity) {
        return this.getArea().contains(entity.position());
    }

    private AABB fallbackArea() {
        return new AABB(this.blockPosition()).inflate(FALLBACK_REACH, 0.0D, FALLBACK_REACH).expandTowards(0.0D, 12.0D, 0.0D).expandTowards(0.0D, -2.0D, 0.0D);
    }

    /** The positions of the monitors she turned on (empty while asleep). */
    public List<BlockPos> getMonitors() {
        return this.monitors;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (!this.areaKnown) {
            this.areaKnown = true;
            setArea(findArea(level));
        }
        if (this.getState() == STATE_DEAD) {
            return;
        }
        int talking = this.entityData.get(TALKING);
        if (talking > 0) {
            this.entityData.set(TALKING, talking - 1);
        }
        this.serverTick(level);
    }

    /** Her own work each tick (asleep, booting or awake): wakes for visitors, greets newcomers, sleeps once alone. */
    protected void serverTick(ServerLevel level) {
        if (this.getState() == STATE_BOOTING && --this.timer <= 0) {
            this.entityData.set(STATE, (byte) STATE_ON);
            this.entityData.set(TALKING, GREETING_TICKS);
            this.monitorsOn(level);
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 0.8F, 1.6F);
        }
        this.watch();
        if (this.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        Set<UUID> now = new HashSet<>();
        boolean newcomer = false;
        this.watching = null;
        double nearest = WATCH_RANGE * WATCH_RANGE;
        for (Player player : level.getEntitiesOfClass(Player.class, this.getArea(), p -> !p.isSpectator() && p.isAlive())) {
            now.add(player.getUUID());
            newcomer |= !this.inside.contains(player.getUUID());
            double d = player.distanceToSqr(this);
            if (d < nearest) {
                nearest = d;
                this.watching = player;
            }
        }
        this.inside.clear();
        this.inside.addAll(now);
        if (!now.isEmpty()) {
            this.emptyTicks = 0;
            if (this.getState() == STATE_OFF) {
                this.wake(level);
            } else if (newcomer && this.getState() == STATE_ON) {
                this.entityData.set(TALKING, GREETING_TICKS);
            }
        } else if (this.getState() != STATE_OFF && (this.emptyTicks += CHECK_INTERVAL) >= SLEEP_AFTER) {
            this.sleep(level);
        }
    }

    /** Awake, she turns her screen (a little, she hangs on the wall) toward the visitor nearest to her; asleep, back to rest. */
    private void watch() {
        if (Float.isNaN(this.restYaw)) {
            this.restYaw = this.getYRot();
        }
        float yaw = this.restYaw;
        float pitch = 0.0F;
        int state = this.getState();
        if (this.watching != null && this.watching.isAlive() && (state == STATE_ON || state == STATE_BOOTING)) {
            double dx = this.watching.getX() - this.getX(), dz = this.watching.getZ() - this.getZ();
            double dy = this.watching.getEyeY() - (this.getY() + SCREEN_HEIGHT);
            float toward = (float) (net.minecraft.util.Mth.atan2(dz, dx) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
            yaw = this.restYaw + net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.degreesDifference(this.restYaw, toward), -WATCH_TURN, WATCH_TURN);
            pitch = net.minecraft.util.Mth.clamp((float) -(net.minecraft.util.Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * net.minecraft.util.Mth.RAD_TO_DEG), -20.0F, 30.0F);
        }
        this.setYRot(net.minecraft.util.Mth.approachDegrees(this.getYRot(), yaw, 4.0F));
        this.setXRot(net.minecraft.util.Mth.approach(this.getXRot(), pitch, 3.0F));
    }

    /** Sets the box that counts as inside (found by herself on her first tick otherwise). */
    public void setArea(AABB area) {
        this.areaKnown = true;
        this.entityData.set(AREA_MIN, new Vector3f((float) area.minX, (float) area.minY, (float) area.minZ));
        this.entityData.set(AREA_MAX, new Vector3f((float) area.maxX, (float) area.maxY, (float) area.maxZ));
    }

    /** The castle around her (its pieces' box), or a box around her when she is not in one. */
    protected AABB findArea(ServerLevel level) {
        var castle = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(CASTLE);
        StructureStart start = castle.isEmpty() ? StructureStart.INVALID_START
                : level.structureManager().getStructureWithPieceAt(this.blockPosition(), net.minecraft.core.HolderSet.direct(castle.get()));
        if (start.isValid()) {
            BoundingBox box = null;
            for (StructurePiece piece : start.getPieces()) {
                box = box == null ? piece.getBoundingBox() : BoundingBox.encapsulatingBoxes(List.of(box, piece.getBoundingBox())).orElse(box);
            }
            if (box != null) {
                return AABB.of(box);
            }
        }
        return fallbackArea();
    }

    public void wake(ServerLevel level) {
        this.entityData.set(STATE, (byte) STATE_BOOTING);
        this.timer = BOOT_TICKS;
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 1.0F, 1.4F);
    }

    public void sleep(ServerLevel level) {
        this.entityData.set(STATE, (byte) STATE_OFF);
        this.entityData.set(TALKING, 0);
        this.monitorsOff(level);
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.NEUTRAL, 1.0F, 1.4F);
    }

    /** Turns the dark monitors of the castle to her face (and takes back the ones already showing it). */
    protected void monitorsOn(ServerLevel level) {
        AABB area = this.getArea();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = (int) Math.floor(area.minX); x < area.maxX; x++) {
            for (int y = (int) Math.floor(area.minY); y < area.maxY; y++) {
                for (int z = (int) Math.floor(area.minZ); z < area.maxZ; z++) {
                    p.set(x, y, z);
                    if (!level.isLoaded(p)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(p);
                    if (state.getBlock() instanceof MonitorBlock && state.getValue(MonitorBlock.SCREEN) != MonitorBlock.Screen.DESKTOP) {
                        // her face already on it too: left on when she was unloaded awake
                        level.setBlock(p, state.setValue(MonitorBlock.SCREEN, MonitorBlock.Screen.SAF), 2);
                        this.monitors.add(p.immutable());
                    }
                }
            }
        }
    }

    protected void monitorsOff(ServerLevel level) {
        for (BlockPos pos : this.monitors) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof MonitorBlock && state.getValue(MonitorBlock.SCREEN) == MonitorBlock.Screen.SAF) {
                level.setBlock(pos, state.setValue(MonitorBlock.SCREEN, MonitorBlock.Screen.OFF), 2);
            }
        }
        this.monitors.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.level() instanceof ServerLevel level) {
            this.monitorsOff(level);
        }
        super.remove(reason);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || this.getState() == STATE_DEAD) {
            return InteractionResult.PASS;
        }
        if (this.getState() != STATE_ON) {
            if (!this.level().isClientSide && this.getState() == STATE_OFF) {
                this.wake((ServerLevel) this.level());
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (this.level().isClientSide) {
            openChat.accept(this);
        } else {
            this.entityData.set(TALKING, 40);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getEntity() instanceof Player player && player.getAbilities().instabuild) {
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0D * 96.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(STATE, (byte) (tag.getBoolean("Dead") ? STATE_DEAD : STATE_OFF));
        if (tag.contains("RestYaw")) {
            this.restYaw = tag.getFloat("RestYaw");
            this.setYRot(this.restYaw);
            this.setXRot(0.0F);
        }
        if (tag.contains("AreaMin")) {
            int[] min = tag.getIntArray("AreaMin");
            int[] max = tag.getIntArray("AreaMax");
            if (min.length == 3 && max.length == 3) {
                this.areaKnown = true;
                setArea(new AABB(min[0], min[1], min[2], max[0], max[1], max[2]));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // she always comes back asleep (or dead); the monitors left on her face are hers again when she wakes
        tag.putBoolean("Dead", this.getState() == STATE_DEAD);
        if (!Float.isNaN(this.restYaw)) {
            tag.putFloat("RestYaw", this.restYaw);
        }
        if (this.areaKnown) {
            AABB area = this.getArea();
            tag.putIntArray("AreaMin", new int[]{(int) Math.floor(area.minX), (int) Math.floor(area.minY), (int) Math.floor(area.minZ)});
            tag.putIntArray("AreaMax", new int[]{(int) Math.ceil(area.maxX), (int) Math.ceil(area.maxY), (int) Math.ceil(area.maxZ)});
        }
    }
}
