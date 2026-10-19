package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SpiritPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The Portal Guardian's temple, in the world:
 * <ul>
 *   <li><b>No snow:</b> it stands on snowy peaks, and worldgen (and snowfall) lays snow on its plaza. The snow inside
 *       its bounds is swept away when its chunks load, and again every half minute while they stay loaded.</li>
 *   <li><b>The portal:</b> the Portal Key, used on the arch at the north edge, fills it with {@link SpiritPortalBlock}s,
 *       in this world and in the other one (whose temple is its twin), so the way back is open too.</li>
 * </ul>
 */
public final class GuardianTemple {

    public static final ResourceKey<Structure> TEMPLE = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sentinel_temple"));
    /** The biggest opening the key fills (the temple's arch holds 33 blocks). */
    public static final int MAX_PORTAL = 64;
    private static final int RESWEEP_TICKS = 600;

    private record Pending(ResourceKey<Level> dimension, long chunk) {
    }

    private static final ConcurrentLinkedQueue<Pending> LOADED = new ConcurrentLinkedQueue<>();
    /** Temple chunks seen loaded, swept again now and then. */
    private static final Set<Pending> KNOWN = new HashSet<>();
    private static int timer;

    private GuardianTemple() {
    }

    public static void register() {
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
        for (BlockPos start : candidates(clicked)) {
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Set<BlockPos> opening = opening(level, start, axis);
                if (!opening.isEmpty()) {
                    fill(level, opening, axis);
                    ResourceKey<Level> other = SpiritDimension.otherSide(level.dimension());
                    ServerLevel twin = other != null ? level.getServer().getLevel(other) : null;
                    if (twin != null) {
                        twin.getChunk(clicked);
                        Set<BlockPos> twinOpening = opening(twin, start, axis);
                        if (!twinOpening.isEmpty()) {
                            fill(twin, twinOpening, axis);
                        }
                    }
                    return opening.size();
                }
            }
        }
        return 0;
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
