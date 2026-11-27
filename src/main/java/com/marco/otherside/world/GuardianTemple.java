package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SpiritPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The Portal Guardian's temple, in the world:
 * <ul>
 *   <li><b>No snow:</b> it stands on snowy peaks, and worldgen (and snowfall) lays snow on its plaza. The snow inside
 *       its bounds is swept away when its chunks load, and again every half minute while they stay loaded.</li>
 *   <li><b>The portal:</b> the Portal Key, used on the gate at the north edge, fills it with {@link SpiritPortalBlock}s,
 *       in this world and in the other one (whose temple is its twin), so the way back is open too. 1.65.0: it opens
 *       slowly ({@link #OPEN_TICKS}): the frame gathers light, the portal spreads from its middle to its edges, and
 *       those near watch it in a cutscene.</li>
 * </ul>
 */
public final class GuardianTemple {

    public static final ResourceKey<Structure> TEMPLE = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sentinel_temple"));
    /** The biggest opening the key fills (the arena's gate holds 35 blocks). */
    public static final int MAX_PORTAL = 64;

    // 1.65.0: the arena's measures, in the structure's own blocks (AssetGenerator builds it from these). It is sunk FLOOR_Y
    // blocks into the ground (its foundation), so its floor lies on the surface.
    public static final int SIZE_X = 51;
    public static final int SIZE_Y = 24;
    public static final int SIZE_Z = 59;
    /** The middle of the round arena. */
    public static final int ARENA_X = 25;
    public static final int ARENA_Z = 34;
    public static final int FLOOR_Y = 4;
    /** The floor's radius (the ring wall stands round it). */
    public static final int FLOOR_RADIUS = 21;
    /** The pillars the Guardian can be lured into: PILLARS of them on a ring, 3 by 3, PILLAR_HEIGHT tall. */
    public static final int PILLARS = 8;
    public static final int PILLAR_RING = 14;
    public static final int PILLAR_HEIGHT = 11;
    /** The gate of the portal, on the north side: its opening is 5 wide and 7 tall, in the x plane at z = PORTAL_Z. */
    public static final int PORTAL_Z = 6;
    public static final int PORTAL_HALF_WIDTH = 2;
    public static final int PORTAL_BOTTOM = FLOOR_Y + 2;
    public static final int PORTAL_HEIGHT = 7;
    /** Where the Guardian stands (on the dais in the middle), its back to the portal. */
    public static final BlockPos HOME = new BlockPos(ARENA_X, FLOOR_Y + 2, ARENA_Z);

    /** The centre of pillar {@code i} (on the floor, structure blocks): between the four winds, none in the way of the gate. */
    public static BlockPos pillar(int i) {
        double a = Math.toRadians(22.5D + 45.0D * i);
        return new BlockPos(ARENA_X + (int) Math.round(Math.cos(a) * PILLAR_RING), FLOOR_Y + 1, ARENA_Z + (int) Math.round(Math.sin(a) * PILLAR_RING));
    }
    private static final int RESWEEP_TICKS = 600;

    private record Pending(ResourceKey<Level> dimension, long chunk) {
    }

    private static final ConcurrentLinkedQueue<Pending> LOADED = new ConcurrentLinkedQueue<>();
    /** Temple chunks seen loaded, swept again now and then. */
    private static final Set<Pending> KNOWN = new HashSet<>();
    private static int timer;

    private GuardianTemple() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(PortalScene.TYPE, PortalScene.CODEC, (p, c) -> clientScene.accept(p)));
        NeoForge.EVENT_BUS.addListener(GuardianTemple::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(GuardianTemple::onServerTick);
    }

    // ---------------------------------------------------------------------
    // Snow
    // ---------------------------------------------------------------------

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        Structure temple = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(TEMPLE);
        if (temple != null && chunk.getAllReferences().containsKey(temple)) {
            LOADED.add(new Pending(level.dimension(), chunk.getPos().toLong()));
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (int i = 0; i < 4 && !LOADED.isEmpty(); i++) {
            Pending pending = LOADED.poll();
            if (sweep(server, pending)) {
                KNOWN.add(pending);
            }
        }
        tickOpenings();
        if (++timer >= RESWEEP_TICKS) {
            timer = 0;
            KNOWN.removeIf(pending -> !sweep(server, pending));
        }
    }

    /** Sweeps one temple chunk if it is loaded; false if it is not. */
    private static boolean sweep(MinecraftServer server, Pending pending) {
        ServerLevel level = server.getLevel(pending.dimension());
        ChunkPos pos = new ChunkPos(pending.chunk());
        if (level == null || !level.hasChunk(pos.x, pos.z)) {
            return false;
        }
        clearSnow(level, pos);
        return true;
    }

    /** Removes the snow (layers and powder snow) inside the temple's bounds within this chunk. Returns how many. */
    public static int clearSnow(ServerLevel level, ChunkPos chunk) {
        Structure temple = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(TEMPLE);
        if (temple == null) {
            return 0;
        }
        int cleared = 0;
        for (StructureStart start : level.structureManager().startsForStructure(chunk, s -> s == temple)) {
            cleared += clearSnow(level, start.getBoundingBox(), chunk);
        }
        return cleared;
    }

    /** Snow inside {@code box} (and up to 3 blocks over it, on top of its pillars) within {@code chunk}. */
    public static int clearSnow(ServerLevel level, BoundingBox box, ChunkPos chunk) {
        int x0 = Math.max(box.minX(), chunk.getMinBlockX());
        int x1 = Math.min(box.maxX(), chunk.getMaxBlockX());
        int z0 = Math.max(box.minZ(), chunk.getMinBlockZ());
        int z1 = Math.min(box.maxZ(), chunk.getMaxBlockZ());
        int cleared = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = box.minY(); y <= box.maxY() + 3; y++) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        cleared++;
                    }
                }
            }
        }
        return cleared;
    }

    // ---------------------------------------------------------------------
    // The portal
    // ---------------------------------------------------------------------

    /** Whether {@code pos} is in (a piece of) the Portal Guardian's temple. */
    public static boolean inTemple(ServerLevel level, BlockPos pos) {
        Structure temple = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(TEMPLE);
        return temple != null && level.structureManager().getStructureWithPieceAt(pos, temple).isValid();
    }

    /**
     * Fills the opening of the frame around {@code clicked} (the clicked frame block, or a spot in the opening) with
     * portal blocks, here and at the same place in the other world. Returns how many were placed here (0: no closed
     * opening there).
     */
    public static int openPortal(ServerLevel level, BlockPos clicked) {
        Found found = find(level, clicked);
        if (found == null) {
            return 0;
        }
        fill(level, found.opening, found.axis);
        fillTwin(level, found.start, found.axis);
        return found.opening.size();
    }

    private record Found(Set<BlockPos> opening, Direction.Axis axis, BlockPos start) {
    }

    /** The closed opening by {@code clicked}, or null. */
    @javax.annotation.Nullable
    private static Found find(ServerLevel level, BlockPos clicked) {
        for (BlockPos start : candidates(clicked)) {
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Set<BlockPos> opening = opening(level, start, axis);
                if (!opening.isEmpty()) {
                    return new Found(opening, axis, start);
                }
            }
        }
        return null;
    }

    /** The same opening in the other world (its temple is the twin of this one), filled at once. */
    private static void fillTwin(ServerLevel level, BlockPos start, Direction.Axis axis) {
        ResourceKey<Level> other = SpiritDimension.otherSide(level.dimension());
        ServerLevel twin = other != null ? level.getServer().getLevel(other) : null;
        if (twin != null) {
            twin.getChunk(start);
            Set<BlockPos> twinOpening = opening(twin, start, axis);
            if (!twinOpening.isEmpty()) {
                fill(twin, twinOpening, axis);
            }
        }
    }

    // ---------------------------------------------------------------------
    // 1.65.0: the portal opening slowly, watched
    // ---------------------------------------------------------------------

    /** How long the portal takes to open, from the key's turn to the last block. */
    public static final int OPEN_TICKS = 100;
    /** The frame gathers light this long before the portal starts to spread. */
    public static final int CHARGE_TICKS = 30;
    /** The last block of the portal is in place at this tick (then a flash, and the scene fades out). */
    public static final int FILLED_TICK = 80;
    /** Players this close watch the cutscene. */
    public static final double SCENE_RANGE = 48.0D;

    /** Client: the cutscene to play (set by the client setup). */
    public static Consumer<PortalScene> clientScene = p -> {
    };

    private record Opening(ServerLevel level, List<BlockPos> order, Direction.Axis axis, BlockPos start, Vec3 centre, long began) {
    }

    private static final List<Opening> OPENINGS = new ArrayList<>();

    /**
     * The Portal Key turned in the gate by {@code clicked}: the portal opens over {@link #OPEN_TICKS} (light gathering in
     * the frame, then the portal spreading from its middle outward), and those near watch it. Returns the opening's size
     * (0: no closed opening there).
     */
    public static int openPortalSlowly(ServerLevel level, BlockPos clicked) {
        Found found = find(level, clicked);
        if (found == null) {
            return 0;
        }
        for (Opening o : OPENINGS) {
            if (o.level == level && o.order.contains(found.start)) {
                return found.opening.size(); // already opening
            }
        }
        double x = 0.0D, y = 0.0D, z = 0.0D;
        int minY = Integer.MAX_VALUE;
        for (BlockPos p : found.opening) {
            x += p.getX();
            y += p.getY();
            z += p.getZ();
            minY = Math.min(minY, p.getY());
        }
        int n = found.opening.size();
        Vec3 centre = new Vec3(x / n + 0.5D, y / n + 0.5D, z / n + 0.5D);
        // from the middle outward, a ripple
        List<BlockPos> order = new ArrayList<>(found.opening);
        order.sort(Comparator.comparingDouble((BlockPos p) -> Vec3.atCenterOf(p).distanceToSqr(centre)).thenComparingLong(BlockPos::asLong));
        OPENINGS.add(new Opening(level, order, found.axis, found.start.immutable(), centre, level.getGameTime()));
        PortalScene scene = new PortalScene(centre.x, centre.y, centre.z, found.axis == Direction.Axis.X, n, OPEN_TICKS);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(BlockPos.containing(centre)).inflate(SCENE_RANGE))) {
            if (p.connection != null && p.connection.hasChannel(PortalScene.TYPE)) {
                p.connection.send(scene);
            }
        }
        level.playSound(null, BlockPos.containing(centre), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
        level.playSound(null, BlockPos.containing(centre), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 0.5F);
        return n;
    }

    /** Whether a portal is still opening in {@code level}. */
    public static boolean opening(ServerLevel level) {
        for (Opening o : OPENINGS) {
            if (o.level == level) {
                return true;
            }
        }
        return false;
    }

    private static void tickOpenings() {
        Iterator<Opening> it = OPENINGS.iterator();
        while (it.hasNext()) {
            Opening o = it.next();
            ServerLevel level = o.level;
            int t = (int) (level.getGameTime() - o.began);
            Vec3 c = o.centre;
            BlockPos at = BlockPos.containing(c);
            boolean alongX = o.axis == Direction.Axis.X;
            if (t < CHARGE_TICKS) {
                // light gathering in the frame: soul flames drawn in from its edges toward the middle, faster and faster
                int count = 2 + t / 4;
                for (int i = 0; i < count; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2.0D;
                    double r = 3.0D + level.random.nextDouble() * 1.5D;
                    double ox = Math.cos(a) * r;
                    double oy = Math.sin(a) * r;
                    double px = c.x + (alongX ? ox : 0.0D);
                    double pz = c.z + (alongX ? 0.0D : ox);
                    double speed = 0.06D + t * 0.004D;
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, c.y + oy, pz, 0, -(alongX ? ox : 0.0D), -oy, -(alongX ? 0.0D : ox), speed);
                }
                if (t == 12) {
                    level.playSound(null, at, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.6F, 0.6F);
                }
                if (t == CHARGE_TICKS - 2) {
                    level.playSound(null, at, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.7F, 1.6F);
                }
                continue;
            }
            // the portal spreading: by FILLED_TICK every block is in, eased (slow start, quick middle, slow end)
            float k = Math.min(1.0F, (t - CHARGE_TICKS) / (float) (FILLED_TICK - CHARGE_TICKS));
            float eased = k * k * (3.0F - 2.0F * k);
            int want = Math.round(eased * o.order.size());
            BlockState portal = OtherSide.SPIRIT_PORTAL.get().defaultBlockState().setValue(SpiritPortalBlock.AXIS, o.axis);
            for (int i = 0; i < want; i++) {
                BlockPos p = o.order.get(i);
                BlockState here = level.getBlockState(p);
                if (!(here.getBlock() instanceof SpiritPortalBlock) && isOpen(here)) {
                    level.setBlock(p, portal, 2 | 16);
                    if (i % 3 == 0) {
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 6, 0.3D, 0.3D, 0.3D, 0.05D);
                    }
                }
            }
            if (t % 10 == 0 && t < FILLED_TICK) {
                level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 0.5F + k);
            }
            if (t == FILLED_TICK) {
                fillTwin(level, o.start, o.axis);
                level.playSound(null, at, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.2F);
                level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 80, alongX ? 2.0D : 0.3D, 3.0D, alongX ? 0.3D : 2.0D, 0.15D);
            }
            if (t >= OPEN_TICKS) {
                it.remove();
            }
        }
    }

    /** Server to client: watch the portal at {@code (x, y, z)} (its middle) open, {@code size} blocks, over {@code ticks}. */
    public record PortalScene(double x, double y, double z, boolean alongX, int size, int ticks) implements CustomPacketPayload {
        public static final Type<PortalScene> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "portal_open_scene"));
        public static final StreamCodec<FriendlyByteBuf, PortalScene> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                    buf.writeBoolean(p.alongX);
                    buf.writeVarInt(p.size);
                    buf.writeVarInt(p.ticks);
                },
                buf -> new PortalScene(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<PortalScene> type() {
            return TYPE;
        }
    }

    private static Iterable<BlockPos> candidates(BlockPos clicked) {
        Set<BlockPos> list = new LinkedHashSet<>();
        list.add(clicked);
        for (Direction d : Direction.values()) {
            list.add(clicked.relative(d));
        }
        return list;
    }

    /**
     * The closed opening in the plane of {@code axis} that holds {@code start}: the empty blocks reachable from it
     * without leaving the plane, if there are at most {@link #MAX_PORTAL} of them (else it is not an enclosed frame).
     */
    public static Set<BlockPos> opening(Level level, BlockPos start, Direction.Axis axis) {
        Set<BlockPos> seen = new HashSet<>();
        if (!isOpen(level.getBlockState(start))) {
            return seen;
        }
        Direction[] plane = axis == Direction.Axis.X
                ? new Direction[]{Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST}
                : new Direction[]{Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH};
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction d : plane) {
                BlockPos next = pos.relative(d);
                if (!seen.contains(next) && isOpen(level.getBlockState(next))) {
                    if (seen.size() >= MAX_PORTAL) {
                        return new HashSet<>();
                    }
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    private static boolean isOpen(BlockState state) {
        return state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW) || state.getBlock() instanceof SpiritPortalBlock;
    }

    private static void fill(ServerLevel level, Set<BlockPos> opening, Direction.Axis axis) {
        BlockState portal = OtherSide.SPIRIT_PORTAL.get().defaultBlockState().setValue(SpiritPortalBlock.AXIS, axis);
        for (BlockPos pos : opening) {
            level.setBlock(pos, portal, 2 | 16); // no neighbour updates while it is being built
        }
    }
}
