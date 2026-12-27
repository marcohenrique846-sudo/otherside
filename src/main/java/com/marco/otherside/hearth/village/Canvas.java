package com.marco.otherside.hearth.village;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.86.0: a building drawn in its lot's own frame before it is put in the world: x across the front (0 to {@link #w}),
 * z from the front (0, by the road) to the back ({@link #d}), y up from the ground floor (0; the ground itself is -1).
 * Every state is drawn as if the front faced north; the lot turns it.
 */
public final class Canvas {

    public static final int MIN_Y = -1;
    public static final int MAX_Y = 30;

    public final int w;
    public final int d;
    public final Style style;
    public final long seed;
    private final Map<Long, BlockState> blocks = new HashMap<>();

    public Canvas(int w, int d, Style style, long seed) {
        this.w = w;
        this.d = d;
        this.style = style;
        this.seed = seed;
    }

    public static long key(int x, int y, int z) {
        return ((long) (x & 0x3FF) << 20) | ((long) ((y + 64) & 0x3FF) << 10) | (z & 0x3FF);
    }

    public boolean inside(int x, int y, int z) {
        return x >= 0 && x < w && z >= 0 && z < d && y >= MIN_Y && y <= MAX_Y;
    }

    public void set(int x, int y, int z, BlockState state) {
        if (inside(x, y, z)) {
            blocks.put(key(x, y, z), state);
        }
    }

    public void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    /** Puts {@code state} only where nothing is drawn yet. */
    public void add(int x, int y, int z, BlockState state) {
        if (inside(x, y, z)) {
            blocks.putIfAbsent(key(x, y, z), state);
        }
    }

    /** Puts {@code state} only where there is nothing or air (a carpet round the furniture). */
    public void lay(int x, int y, int z, BlockState state) {
        BlockState there = get(x, y, z);
        if (there == null || there.isAir()) {
            set(x, y, z, state);
        }
    }

    public void clear(int x, int y, int z) {
        blocks.remove(key(x, y, z));
    }

    public BlockState get(int x, int y, int z) {
        return blocks.get(key(x, y, z));
    }

    public boolean has(int x, int y, int z) {
        return blocks.containsKey(key(x, y, z));
    }

    public int size() {
        return blocks.size();
    }

    public Map<Long, BlockState> blocks() {
        return blocks;
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    /** A positional hash in [0, 100): coherent, repeatable choices (never one random roll per block). */
    public int hash(int x, int y, int z) {
        long h = seed * 31L + x * 73856093L ^ y * 19349663L ^ z * 83492791L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (int) Math.floorMod(h, 100L);
    }

    /**
     * Smooth value noise in [0, 1) over cells of {@code cell} blocks: patches with soft, irregular edges (a hash per
     * block reads as speckle, a hash per 2x2 as squares).
     */
    public double noise(int x, int z, int cell) {
        double fx = (double) x / cell;
        double fz = (double) z / cell;
        int ix = (int) Math.floor(fx);
        int iz = (int) Math.floor(fz);
        double tx = fx - ix;
        double tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = hash(ix, 91, iz) + (hash(ix + 1, 91, iz) - hash(ix, 91, iz)) * tx;
        double b = hash(ix, 91, iz + 1) + (hash(ix + 1, 91, iz + 1) - hash(ix, 91, iz + 1)) * tx;
        double v = (a + (b - a) * tz) / 100.0D;
        // a little per-block grain so the patch edges are ragged, not smooth curves
        return Math.min(0.999D, Math.max(0.0D, v + (hash(x, 92, z) - 50) / 600.0D));
    }

    /** The stone of a base course: {@link Style#base}, with {@link Style#baseAlt} at most one block in each 3x3. */
    public BlockState stone(int x, int y, int z) {
        boolean alt = Math.floorMod(x + 2 * y + 3 * z, 3) == 0 && Math.floorMod(x - y, 3) == 1 && hash(x, y, z) < 70;
        return (alt ? style.baseAlt : style.base).defaultBlockState();
    }

    // ---- states ----

    public static BlockState axis(Block block, Direction.Axis axis) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.AXIS) ? state.setValue(BlockStateProperties.AXIS, axis) : state;
    }

    public static BlockState stairs(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public static BlockState facing(Block block, Direction facing) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, facing);
        }
        return state;
    }

    /** An open trapdoor flat against a wall, as a window shutter: {@code out} is the side the wall faces. */
    public static BlockState shutter(Block trapdoor, Direction out) {
        return trapdoor.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out)
                .setValue(BlockStateProperties.OPEN, true);
    }

    /** A door, both halves; {@code facing} is the way one walks in. */
    public void door(int x, int y, int z, Block door, Direction facing) {
        BlockState lower = door.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
        set(x, y, z, lower);
        set(x, y + 1, z, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    /** A bed with its foot at {@code (x, y, z)} and its head towards {@code facing}. */
    public void bed(int x, int y, int z, Block bed, Direction facing) {
        BlockState foot = bed.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT);
        set(x, y, z, foot);
        set(x + facing.getStepX(), y, z + facing.getStepZ(), foot.setValue(BlockStateProperties.BED_PART,
                net.minecraft.world.level.block.state.properties.BedPart.HEAD));
    }

    /** A double-tall plant. */
    public void tall(int x, int y, int z, Block plant) {
        BlockState lower = plant.defaultBlockState();
        if (lower.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            set(x, y, z, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
            set(x, y + 1, z, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        } else {
            set(x, y, z, lower);
        }
    }

    public static BlockState lantern(boolean hanging) {
        return Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, hanging);
    }
}
