package com.marco.otherside.hearth.village;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * 1.104.0: finds what hangs in the air over a village, joined to nothing, and takes it away, a column at a time.
 *
 * <ul>
 *   <li>{@code wild}, over land just shaped that nobody has seen: anything of the wild with no way down to the ground.</li>
 *   <li>Otherwise, over a village people live by: only what its making is known to have left up there, ores and what grows, with at
 *       most a few stones of its roads laid on them. Anything touching a block that may be somebody's stays, and so do soil and
 *       plain stone by themselves (the village never left those: whoever finds them in the air put them there).</li>
 * </ul>
 */
public final class Hanging {

    /** A piece bigger than this is taken to stand (a hill, a wood). */
    private static final int MOST = 1500;
    private static final int MOST_WILD = 9000;
    /** The most blocks of its roads and lamps a village laid on one plant it took for a hill. */
    private static final int MOST_ROAD = 24;

    private final ServerLevel level;
    private final Village village;
    private final boolean wild;
    private final LongOpenHashSet standing = new LongOpenHashSet();
    private final LongOpenHashSet water = new LongOpenHashSet();
    private final java.util.Map<Integer, Canvas> drawn = new java.util.HashMap<>();
    /** How many blocks it took away. */
    public int taken;

    public Hanging(ServerLevel level, Village village, boolean wild) {
        this.level = level;
        this.village = village;
        this.wild = wild;
    }

    /** Looks down a column of the world from the top to the ground. Returns how many blocks were taken away. */
    public int column(int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return 0;
        }
        int before = taken;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (int y = top; y > top - 64 && y > level.getMinBuildHeight(); y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState st = level.getBlockState(p);
            if (st.isAir()) {
                continue;
            }
            boolean grows = Village.growth(st) && !kept(st);
            if (!grows && !(wild ? Village.wild(st) : Village.ore(st))) {
                if (!wild && !st.getFluidState().isEmpty()) {
                    taken += village.dryOut(level, p, water);
                }
                break; // the ground, a roof, water
            }
            if (stands(p) && !grows) {
                break; // (under a tree that stands there may be something yet)
            }
        }
        return taken - before;
    }

    /** Leaves somebody put up. */
    private static boolean kept(BlockState st) {
        return st.is(Blocks.LIGHT) || st.is(BlockTags.LEAVES) && st.hasProperty(BlockStateProperties.PERSISTENT) && st.getValue(BlockStateProperties.PERSISTENT);
    }

    private boolean member(BlockPos p, BlockState st) {
        if (st.isAir() || kept(st)) {
            return false;
        }
        return Village.growth(st) || (wild ? Village.wild(st) : Village.ore(st) || road(p, st));
    }

    /** A block the village lays its roads or puts up its lamps with, by one of its roads. */
    private boolean road(BlockPos p, BlockState st) {
        int x = Math.abs(p.getX() - village.center.getX());
        int z = Math.abs(p.getZ() - village.center.getZ());
        if (Math.min(x, z) > 5) {
            return false;
        }
        return st.is(Blocks.COBBLESTONE) || st.is(Blocks.MOSSY_COBBLESTONE) || st.is(Blocks.STONE) || st.is(Blocks.STONE_BRICKS) || st.is(Blocks.MOSSY_STONE_BRICKS)
                || st.is(Blocks.CRACKED_STONE_BRICKS) || st.is(Blocks.POLISHED_ANDESITE) || st.is(Blocks.DIRT_PATH) || st.is(Blocks.COARSE_DIRT) || Village.lampPart(st);
    }

    /** Whether what is at {@code start} is held by something; if not, the whole piece goes. */
    private boolean stands(BlockPos start) {
        if (standing.contains(start.asLong())) {
            return true;
        }
        int floor = village.center.getY() - 26;
        // the lowest first: down a trunk or a hill to the ground, and no further
        PriorityQueue<BlockPos> open = new PriorityQueue<>(Comparator.comparingInt(BlockPos::getY));
        LongOpenHashSet seen = new LongOpenHashSet();
        List<BlockPos> piece = new ArrayList<>();
        List<BlockPos> houses = new ArrayList<>();
        open.add(start);
        seen.add(start.asLong());
        int ores = 0;
        int plants = 0;
        int roads = 0;
        int trunks = 0;
        int wood = 0;
        int leaves = 0;
        boolean holds = false;
        while (!open.isEmpty() && !holds) {
            BlockPos p = open.poll();
            BlockState st = level.getBlockState(p);
            piece.add(p);
            if (piece.size() > (wild ? MOST_WILD : MOST) || wild && p.getY() <= floor) {
                holds = true;
                break;
            }
            if (Village.banana(st) || st.is(Blocks.MUSHROOM_STEM) || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK)) {
                trunks++;
            } else if (st.is(BlockTags.LOGS)) {
                wood++;
            } else if (st.is(BlockTags.LEAVES)) {
                leaves++;
            } else if (Village.ore(st)) {
                ores++;
            } else if (Village.growth(st)) {
                plants++;
            } else {
                roads++;
            }
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                long key = q.asLong();
                if (seen.contains(key)) {
                    continue;
                }
                if (standing.contains(key) || !level.hasChunk(q.getX() >> 4, q.getZ() >> 4)) {
                    holds = true;
                    break;
                }
                BlockState there = level.getBlockState(q);
                if (member(q, there)) {
                    seen.add(key);
                    open.add(q.immutable());
                } else if (!there.isAir() && q.distManhattan(p) == 1) {
                    if (wild || !house(q, there)) {
                        holds = true;
                        break;
                    }
                    houses.add(q.immutable());
                }
            }
        }
        if (!holds && !wild) {
            // a few road stones on a plant or an ore; wood only as what is left of a tree
            holds = ores + trunks + leaves + plants == 0 || roads > (trunks > 0 ? MOST_ROAD : 0) || wood > 0 && (leaves < 6 || ores > 0)
                    // against a house of the village: an ore or a banana plant was there before it; leaves and flowers may be its own
                    || !houses.isEmpty() && (ores + trunks == 0 || piece.stream().anyMatch(this::inLot));
            if (!holds && ores + trunks + leaves == 0) {
                holds = piece.stream().allMatch(p -> level.getBlockState(p).canSurvive(level, p)); // (nothing but flowers, one on another)
            }
        }
        if (holds) {
            standing.addAll(seen);
            return true;
        }
        for (BlockPos p : piece) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        taken += piece.size();
        return false;
    }

    private boolean inLot(BlockPos p) {
        return lot(p) != null;
    }

    private VillagePlan.Lot lot(BlockPos p) {
        int x = p.getX() - village.center.getX();
        int z = p.getZ() - village.center.getZ();
        for (VillagePlan.Lot l : village.lots()) {
            if (x >= l.x0() && x < l.x0() + l.w() && z >= l.z0() && z < l.z0() + l.d()) {
                return l;
            }
        }
        return null;
    }

    /** Whether a block is one of a house of the village's, as the village put it there. */
    private boolean house(BlockPos p, BlockState st) {
        VillagePlan.Lot l = lot(p);
        if (l == null || village.built[l.id()] == 0) {
            return false;
        }
        Canvas c = drawn.computeIfAbsent(l.id(), id -> VillageBuilds.draw(l, village.built[id], village.style, village.seed));
        int y = p.getY() - village.lotCenter(l).getY();
        for (int lx = 0; lx < l.localW(); lx++) {
            for (int lz = 0; lz < l.localD(); lz++) {
                if (l.worldX(lx, lz) == p.getX() - village.center.getX() && l.worldZ(lx, lz) == p.getZ() - village.center.getZ()) {
                    BlockState put = c.get(lx, y, lz);
                    return put != null && put.is(st.getBlock());
                }
            }
        }
        return false;
    }
}
