package com.marco.otherside.rift;

import com.marco.otherside.eden.EdenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The clearing round a rift of the Eden, which opens in land already made (in the violet woods nothing tall grows there to begin with,
 * {@link RiftPiece#clears}): whole trees whose trunk stands near it are taken, with their crowns and what hangs from them, and no others.
 */
final class RiftClearing {

    private static final int NEAR = 12;
    /** How far from the middle a tree is followed, how many blocks of wood at the most, and how far from it its crown reaches. */
    private static final int FAR = 30;
    private static final int WOOD = 9000;
    private static final int CROWN = 8;

    private RiftClearing() {
    }

    static boolean trunk(BlockState s) {
        return s.is(BlockTags.LOGS) || s.is(EdenBlocks.STEM.get());
    }

    static boolean crown(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(EdenBlocks.CAP.get()) || s.is(EdenBlocks.LUME.get()) || s.is(EdenBlocks.VEIL_TIP.get()) || s.is(EdenBlocks.VEIL_PLANT.get());
    }

    static void fell(ServerLevel level, BlockPos at) {
        Set<BlockPos> wood = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        for (int x = -NEAR; x <= NEAR; x++) {
            for (int z = -NEAR; z <= NEAR; z++) {
                if (x * x + z * z > NEAR * NEAR) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX() + x, at.getZ() + z);
                for (int y = at.getY() - 3; y < top; y++) {
                    take(level, at.offset(x, y - at.getY(), z), wood, open);
                }
            }
        }
        if (wood.isEmpty()) {
            // (crowns that hang over from farther off are left: theirs is another tree)
            return;
        }
        while (!open.isEmpty() && wood.size() < WOOD) {
            BlockPos p = open.poll();
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (Math.hypot(q.getX() - at.getX(), q.getZ() - at.getZ()) < FAR && q.getY() > at.getY() - 8) {
                    take(level, q, wood, open);
                }
            }
        }
        // the crown: what is nearer to this wood than to any other
        Map<BlockPos, Integer> crown = spread(level, wood, CROWN, null);
        Set<BlockPos> other = new HashSet<>();
        for (BlockPos p : crown.keySet()) {
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos q = p.relative(d);
                if (!wood.contains(q) && trunk(level.getBlockState(q))) {
                    other.add(q);
                }
            }
        }
        Map<BlockPos, Integer> theirs = spread(level, other, CROWN, crown);
        for (BlockPos p : wood) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        for (Map.Entry<BlockPos, Integer> e : crown.entrySet()) {
            if (theirs.getOrDefault(e.getKey(), 99) >= e.getValue()) {
                level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
        // what stood on them or hung from them
        Set<BlockPos> gone = new HashSet<>(wood);
        gone.addAll(crown.keySet());
        for (BlockPos p : gone) {
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos q = p.relative(d);
                BlockState s = level.getBlockState(q);
                while (!s.isAir() && !s.canSurvive(level, q)) {
                    level.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
                    q = q.relative(d.getAxis().isVertical() ? d : net.minecraft.core.Direction.DOWN);
                    s = level.getBlockState(q);
                }
            }
        }
    }

    private static void take(ServerLevel level, BlockPos p, Set<BlockPos> wood, ArrayDeque<BlockPos> open) {
        if (!wood.contains(p) && trunk(level.getBlockState(p))) {
            BlockPos at = p.immutable();
            wood.add(at);
            open.add(at);
        }
    }

    /** The crown within {@code far} steps of {@code from}, and how many steps; {@code within}: only of these. */
    private static Map<BlockPos, Integer> spread(ServerLevel level, Set<BlockPos> from, int far, @org.jetbrains.annotations.Nullable Map<BlockPos, Integer> within) {
        Map<BlockPos, Integer> out = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(from);
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            int next = out.getOrDefault(p, 0) + 1;
            if (next > far) {
                continue;
            }
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos q = p.relative(d);
                if (!out.containsKey(q) && (within == null ? crown(level.getBlockState(q)) : within.containsKey(q))) {
                    out.put(q, next);
                    open.add(q);
                }
            }
        }
        return out;
    }
}
