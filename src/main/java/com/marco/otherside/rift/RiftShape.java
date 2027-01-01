package com.marco.otherside.rift;

import com.marco.otherside.OtherSide;
import com.marco.otherside.flora.VioletCaves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/**
 * 1.104.0: what a rift looks like, a column at a time: a round hole whose rim is broken inwards, lumpy walls that go from the stone of
 * the place to pale red rock, and a bowl of light at its bottom. All of it follows from its middle, its seed and the lie of the ground, so
 * the world's generation (a chunk at a time) and {@link RiftPairs} (all at once, in the Eden) make the same hole.
 */
public final class RiftShape {

    /** How deep the light lies under the rim, and how deep the bowl of it is. */
    public static final int DEPTH = 14;
    public static final int BOWL = 5;
    /** How far from its middle it touches anything, and how high over the rim. */
    public static final int REACH = 11;
    public static final int OVER = 9;
    /** Within this of the axis nothing ever stands in the way of the fall. */
    public static final double CLEAR = 3.4D;
    /** How thick its walls are at the least: what shuts out caves and water. */
    private static final double WALL = 3.2D;

    /** What it is made of: in the violet woods, or in the Eden. */
    public enum Kind {
        VIOLET, EDEN
    }

    public final BlockPos at;
    private final long seed;
    private final Kind kind;
    private final double[] turn = new double[6];
    private Map<BlockPos, BlockState> growth;

    /** {@code at}: the middle of the hole, at the height of the ground round it (the first free block). */
    public RiftShape(BlockPos at, long seed, Kind kind) {
        this.at = at;
        this.seed = seed;
        this.kind = kind;
        for (int i = 0; i < this.turn.length; i++) {
            this.turn[i] = hash(i * 31, 7, 3) * Math.PI * 2.0D;
        }
    }

    /** The heart of the light: the block in the middle of its surface. */
    public BlockPos heart() {
        return this.at.below(DEPTH);
    }

    public static BoundingBox box(BlockPos at) {
        return new BoundingBox(at.getX() - REACH, at.getY() - DEPTH - BOWL - 4, at.getZ() - REACH, at.getX() + REACH, at.getY() + OVER, at.getZ() + REACH);
    }

    // ------------------------------------------------------------------------------------------------------------------ its form

    /** A number in [0, 1) of a place, the same each time. */
    private double hash(int x, int y, int z) {
        long h = this.seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 32;
        return (h >>> 11) / (double) (1L << 53);
    }

    /** {@link #hash} made smooth over cells of {@code size} blocks: lumps, and patches of one stone in another. */
    private double lump(double x, double y, double z, double size) {
        x /= size;
        y /= size;
        z /= size;
        int x0 = Mth.floor(x);
        int y0 = Mth.floor(y);
        int z0 = Mth.floor(z);
        double tx = Mth.smoothstep(x - x0);
        double ty = Mth.smoothstep(y - y0);
        double tz = Mth.smoothstep(z - z0);
        return Mth.lerp3(tx, ty, tz, hash(x0, y0, z0), hash(x0 + 1, y0, z0), hash(x0, y0 + 1, z0), hash(x0 + 1, y0 + 1, z0),
                hash(x0, y0, z0 + 1), hash(x0 + 1, y0, z0 + 1), hash(x0, y0 + 1, z0 + 1), hash(x0 + 1, y0 + 1, z0 + 1));
    }

    /** How its outline swells and draws in round it, in [-1, 1]. */
    private double wave(double a) {
        return 0.45D * Math.sin(2.0D * a + this.turn[0]) + 0.33D * Math.sin(3.0D * a + this.turn[1]) + 0.22D * Math.sin(5.0D * a + this.turn[2]);
    }

    /** Where the rim has broken off and where it stands, in [0, 1]. */
    private double broken(double a) {
        return 0.5D + 0.28D * Math.sin(3.0D * a + this.turn[3]) + 0.22D * Math.sin(7.0D * a + this.turn[4]);
    }

    /** How far the hole reaches from its axis towards {@code (dx, dz)}, {@code down} blocks under the rim. */
    public double radius(int dx, int down, int dz) {
        double a = Math.atan2(dz, dx);
        double d = Mth.clamp(down, 0, DEPTH);
        double flare = Math.max(0.0D, 1.0D - d / 4.5D);
        double r = 4.55D + 0.75D * wave(a) + (0.4D + 1.4D * broken(a)) * flare * flare - 0.35D * Math.sin(Math.PI * d / DEPTH)
                + 1.3D * (lump(dx, down, dz, 2.6D) - 0.5D);
        return Math.max(CLEAR + 0.3D, r);
    }

    /** Whether the cell is of the hole (not of the bowl of light under it). */
    private boolean open(int dx, int down, int dz) {
        return down < DEPTH && Math.sqrt(dx * dx + dz * dz) < radius(dx, down, dz);
    }

    /** Whether the cell is of the light. */
    private boolean light(int dx, int down, int dz) {
        int k = down - DEPTH;
        if (k < 0 || k >= BOWL) {
            return false;
        }
        double r = radius(dx, DEPTH, dz);
        return Math.sqrt(dx * dx + dz * dz) < (k == 0 ? r : Math.min(r, 5.0D) * Math.sqrt(1.0D - (k / 5.4D) * (k / 5.4D)));
    }

    // ------------------------------------------------------------------------------------------------------------------ its making

    /**
     * Makes of it what lies in {@code box}. {@code ground} gives the first free height over a column as the land is now (trees and plants
     * not counted).
     */
    public void carve(LevelAccessor level, BoundingBox box, IntBinaryOperator ground) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bottom = -DEPTH - BOWL - 3;
        for (int x = Math.max(box.minX(), this.at.getX() - REACH); x <= Math.min(box.maxX(), this.at.getX() + REACH); x++) {
            for (int z = Math.max(box.minZ(), this.at.getZ() - REACH); z <= Math.min(box.maxZ(), this.at.getZ() + REACH); z++) {
                int dx = x - this.at.getX();
                int dz = z - this.at.getZ();
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > REACH) {
                    continue;
                }
                int top = Math.min(ground.applyAsInt(x, z) - this.at.getY(), OVER); // the first free cell, from the rim's height
                boolean hole = false;
                for (int y = OVER; y >= bottom; y--) {
                    p.set(x, this.at.getY() + y, z);
                    if (!box.isInside(p)) {
                        continue;
                    }
                    int down = -y;
                    BlockState now = level.getBlockState(p);
                    if (now.is(Blocks.BEDROCK)) {
                        continue;
                    }
                    if (light(dx, down, dz)) {
                        level.setBlock(p, (dx == 0 && dz == 0 && down == DEPTH ? Rift.HEART : Rift.LIGHT).get().defaultBlockState(), 2);
                    } else if (open(dx, down, dz)) {
                        hole = true;
                        if (!now.isAir()) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        }
                    } else if (y < top && r < radius(dx, down, dz) + WALL) {
                        BlockState wall = wall(dx, down, dz, now, r, hole || y == top - 1);
                        if (wall != now) {
                            level.setBlock(p, wall, 2);
                        }
                    }
                }
                // what grows round the rim
                if (!hole && top > -4) {
                    double out = r - radius(dx, Math.max(0, -top), dz);
                    p.set(x, this.at.getY() + top, z);
                    if (out < 3.2D && box.isInside(p) && (level.isEmptyBlock(p) || level.getBlockState(p).canBeReplaced()) && level.getFluidState(p).isEmpty()) {
                        BlockState plant = plant(dx, dz, out);
                        if (plant != null && plant.canSurvive(level, p)) {
                            level.setBlock(p, plant, 2);
                        }
                    }
                }
            }
        }
        for (Map.Entry<BlockPos, BlockState> e : growth().entrySet()) {
            BlockPos pos = this.at.offset(e.getKey());
            if (!box.isInside(pos)) {
                continue;
            }
            BlockState now = level.getBlockState(pos);
            boolean hangs = e.getValue().getBlock() instanceof VineBlock || e.getValue().getBlock() instanceof AmethystClusterBlock;
            if (hangs ? now.isAir() : now.isAir() || now.canBeReplaced() || !now.is(Rift.LIGHT.get()) && !now.is(Rift.HEART.get())) {
                level.setBlock(pos, e.getValue(), 2);
            }
        }
    }

    /** What a cell of the wall is of, {@code now} being what is there. */
    private BlockState wall(int dx, int down, int dz, BlockState now, double r, boolean under) {
        boolean firm = now.isSolid() && now.getFluidState().isEmpty() && !now.canBeReplaced() && !now.hasBlockEntity();
        double out = r - radius(dx, down, dz);
        double patch = lump(dx, down * 1.4D, dz, 2.2D);
        double red = (down - 3.5D) / 6.5D + (patch - 0.5D) * 0.9D;
        if (red > 0.62D) {
            // veins of the light run up through the rock, thicker near it
            double vein = Math.abs(lump(dx, down * 0.6D, dz, 2.4D) - 0.5D);
            boolean lit = out < 1.1D && vein < 0.045D + 0.075D * (down - 7) / (DEPTH - 7.0D);
            return (lit ? Rift.VEINED_ROCK : Rift.ROCK).get().defaultBlockState();
        }
        if (this.kind == Kind.VIOLET) {
            if (down <= 3 && under && out < 2.4D && lump(dx + 40, down, dz, 2.0D) > 0.42D) {
                return VioletCaves.MOSS.get().defaultBlockState();
            }
            if (!firm || down > 2 && now.is(net.minecraft.tags.BlockTags.DIRT) || under && out < 1.2D && patch > 0.5D) {
                double s = hash(dx, down, dz);
                return (red > 0.35D ? Blocks.GRANITE : s < 0.22D ? Blocks.COBBLESTONE : s < 0.34D ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState();
            }
            return red > 0.38D ? Blocks.GRANITE.defaultBlockState() : now;
        }
        return firm && red < 0.4D && !under ? now : firm && red < 0.25D ? now : Rift.ROCK.get().defaultBlockState();
    }

    /** What stands on the ground by the rim, {@code out} blocks from it; null: nothing. */
    @org.jetbrains.annotations.Nullable
    private BlockState plant(int dx, int dz, double out) {
        double s = hash(dx, 91, dz);
        double patch = lump(dx, 77, dz, 2.5D);
        if (patch > 0.52D && s < 0.75D) {
            return Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + (int) (s * 5.3D))
                    .setValue(PinkPetalsBlock.FACING, Direction.from2DDataValue((int) (hash(dx, 92, dz) * 4.0D)));
        }
        if (this.kind == Kind.VIOLET && s < 0.38D) {
            return VioletCaves.CARPET.get().defaultBlockState();
        }
        if (this.kind == Kind.VIOLET && s > 0.95D && out > 1.0D) {
            return (s > 0.975D ? VioletCaves.FLOWERING_AZALEA : VioletCaves.AZALEA_BUSH).get().defaultBlockState();
        }
        return null;
    }

    /** What stands out of its rim and hangs down its walls: crystals, roots and vines (from the middle of the rim). */
    private Map<BlockPos, BlockState> growth() {
        if (this.growth != null) {
            return this.growth;
        }
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        // spires of crystal leaning out from the rim
        int spires = 3 + (int) (hash(1, 50, 1) * 2.0D);
        for (int i = 0; i < spires; i++) {
            double a = this.turn[5] + Math.PI * 2.0D * (i + 0.35D * hash(i, 51, 0)) / spires;
            double foot = radius((int) Math.round(Math.cos(a) * 6.0D), 0, (int) Math.round(Math.sin(a) * 6.0D)) + 1.3D;
            int tall = 3 + (int) (hash(i, 52, 0) * 4.0D);
            double lean = 0.16D + 0.2D * hash(i, 53, 0);
            for (int y = -4; y <= tall; y++) {
                double k = Math.max(0, y) / (double) tall;
                double thick = y < 0 ? 1.1D : 1.05D * (1.0D - k) + 0.3D;
                double cx = Math.cos(a) * (foot + Math.max(0, y) * lean);
                double cz = Math.sin(a) * (foot + Math.max(0, y) * lean);
                for (int x = Mth.floor(cx - 2); x <= cx + 2; x++) {
                    for (int z = Mth.floor(cz - 2); z <= cz + 2; z++) {
                        if (Math.hypot(x - cx, z - cz) <= thick && Math.hypot(x, z) < REACH && !open(x, -y, z)) {
                            boolean lit = k < 0.5D && hash(x, 54 + y, z) < 0.3D;
                            out.put(new BlockPos(x, y, z), crystal(lit));
                        }
                    }
                }
            }
        }
        // roots that come out under the turf and climb down the wall
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2.0D * (i + 0.6D * hash(i, 60, 0)) / 6.0D + 0.4D;
            int from = 1 + (int) (hash(i, 61, 0) * 2.0D);
            int to = from + 3 + (int) (hash(i, 62, 0) * 5.0D);
            for (int down = from; down <= to; down++) {
                a += (hash(i, 63, down) - 0.5D) * 0.16D;
                double r = radius((int) Math.round(Math.cos(a) * 5.0D), down, (int) Math.round(Math.sin(a) * 5.0D)) - 0.35D;
                int x = (int) Math.round(Math.cos(a) * r);
                int z = (int) Math.round(Math.sin(a) * r);
                if (Math.hypot(x, z) > CLEAR + 0.4D) {
                    out.put(new BlockPos(x, -down, z), Blocks.MANGROVE_ROOTS.defaultBlockState());
                }
            }
        }
        // vines, from where they have a wall to hold to, hanging free further down
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                if (hash(x, 70, z) > 0.34D || Math.hypot(x, z) < CLEAR + 0.2D) {
                    continue;
                }
                int from = 1 + (int) (hash(x, 71, z) * 4.0D);
                for (Direction to : Direction.Plane.HORIZONTAL) {
                    if (!open(x, from, z) || open(x + to.getStepX(), from, z + to.getStepZ())) {
                        continue;
                    }
                    BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(to), true);
                    int length = 2 + (int) (hash(x, 72, z) * 7.0D);
                    for (int down = from; down < from + length && open(x, down, z) && down < DEPTH - 2; down++) {
                        out.putIfAbsent(new BlockPos(x, -down, z), vine);
                    }
                    break;
                }
            }
        }
        // buds of crystal on the walls
        for (int i = 0; i < 26; i++) {
            double a = hash(i, 80, 0) * Math.PI * 2.0D;
            int down = 2 + (int) (hash(i, 81, 0) * (DEPTH - 4));
            for (double r = CLEAR + 0.5D; r < 8.0D; r += 0.5D) {
                int x = (int) Math.round(Math.cos(a) * r);
                int z = (int) Math.round(Math.sin(a) * r);
                Direction to = Direction.getNearest(Math.cos(a), 0.0D, Math.sin(a));
                if (open(x, down, z) && !open(x + to.getStepX(), down, z + to.getStepZ())) {
                    Block bud = hash(i, 82, 0) < 0.5D ? Blocks.AMETHYST_CLUSTER : Blocks.MEDIUM_AMETHYST_BUD;
                    out.putIfAbsent(new BlockPos(x, -down, z), bud.defaultBlockState().setValue(AmethystClusterBlock.FACING, to.getOpposite()));
                    break;
                }
            }
        }
        this.growth = out;
        return out;
    }

    private BlockState crystal(boolean lit) {
        if (this.kind == Kind.VIOLET) {
            return (lit ? OtherSide.GLOWING_VIOLET_CRYSTAL : OtherSide.VIOLET_CRYSTAL).get().defaultBlockState();
        }
        return (lit ? Rift.VEINED_ROCK : Rift.ROCK).get().defaultBlockState();
    }
}
