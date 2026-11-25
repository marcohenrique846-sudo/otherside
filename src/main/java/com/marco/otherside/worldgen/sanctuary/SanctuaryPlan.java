package com.marco.otherside.worldgen.sanctuary;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Sky Sanctuary (1.57.0): one island floating in an empty sky, and on it the Little Angel's temple, the same in every
 * world. Built as the construction notes ask: a plan of rectangles and circles (a stepped base, a colonnade round an inner hall,
 * two round towers at the back), each shape at its own odd height (the colonnade's roof at 15, the hall's walls at 17 and its
 * dome to 27, the towers, tallest, to 32); walls framed by pillars standing out a block from the panels; the stone running from
 * grey at the foot to clean white at the top, with one block in nine of another; and the details (lanterns on chains, a halo
 * of gold over the throne, pools, lamp posts, flowers and cherry trees).
 * <p>The angel comes down over the court in front of the temple ({@link #ANGEL}) when someone walks up to it.
 */
public final class SanctuaryPlan {

    /** The grass's height. */
    public static final int G = 100;
    /** How far the island reaches (blocks from the middle, at most). */
    public static final int REACH = 54;
    public static final int MIN_Y = G - 52;
    public static final int MAX_Y = G + 34;
    /** Where the Star Atlas brings one: the end of the path, facing the temple (north). */
    public static final BlockPos ARRIVAL = new BlockPos(0, G + 1, 34);
    /** Where the Little Angel comes down: the court before the temple. */
    public static final BlockPos ANGEL = new BlockPos(0, G + 1, 10);
    /** The middle of the hall (for deciding someone has come to the temple). */
    public static final BlockPos HALL = new BlockPos(0, G + 4, -16);

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState QUARTZ_BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState P_DIORITE = Blocks.POLISHED_DIORITE.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState END_ROD = Blocks.END_ROD.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState LOG = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState CONE = Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
    private static final BlockState SEAT = Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
    /** Walls, foot to top: grey, then white, then clean calcite (the accent is quartz bricks). */
    private static final BlockState[] WALL = {Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.DIORITE.defaultBlockState(),
            Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.CALCITE.defaultBlockState()};
    /** The island's rock, bottom to top: dark, then stone, then pale. */
    private static final BlockState[] ROCK = {Blocks.TUFF.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(),
            Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), Blocks.CALCITE.defaultBlockState()};
    private static final BlockState[] FLOWERS = {Blocks.AZURE_BLUET.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(),
            Blocks.LILY_OF_THE_VALLEY.defaultBlockState(), Blocks.WHITE_TULIP.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState()};
    /** Where the cherry trees stand (x, z). */
    private static final int[][] TREES = {{-30, 4}, {30, 2}, {-22, 24}, {23, 25}, {-33, -14}, {32, -16}, {-6, -42}, {9, -41}};

    private SanctuaryPlan() {
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Noise
    // ---------------------------------------------------------------------------------------------------------------------

    private static long hash(int x, int y, int z) {
        long h = 0x5EEDL ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** 0..1, fixed for a block. */
    static double unit(int x, int y, int z) {
        return (hash(x, y, z) >>> 11) * 0x1.0p-53;
    }

    /** 0..1 in patches (a coarse hash mixed with a fine one). */
    private static double patch(int x, int y, int z) {
        return unit(x >> 2, y >> 2, z >> 2) * 0.7D + unit(x, y, z) * 0.3D;
    }

    /** A wall's stone at {@code h} of a wall {@code height} tall (foot grey, top clean; one block in nine quartz bricks). */
    private static BlockState wall(int x, int y, int z, double t) {
        if (unit(x, y, z) < 1.0D / 9.0D) {
            return QUARTZ_BRICKS;
        }
        double f = Mth.clamp(t + (patch(x, y, z) - 0.5D) * 0.35D, 0.0D, 0.9999D);
        return WALL[(int) (f * WALL.length)];
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The island
    // ---------------------------------------------------------------------------------------------------------------------

    /** How far the island reaches in the direction of (x, z). */
    private static double edge(int x, int z) {
        double a = Math.atan2(z, x);
        return 46.0D + 4.0D * Math.sin(3.0D * a + 1.0D) + 2.5D * Math.sin(7.0D * a) + 1.5D * Math.sin(11.0D * a + 2.0D);
    }

    /** The grass's height at (x, z), or MIN_VALUE where there is no island. */
    public static int top(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        double e = edge(x, z);
        if (r > e) {
            return Integer.MIN_VALUE;
        }
        // the rim rounds down a little
        return G - (r > e - 3.0D ? (int) Math.round((r - (e - 3.0D)) * 0.8D) : 0);
    }

    /** The bottom of the island at (x, z): a hanging cone of rock, ragged. */
    private static int bottom(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        double k = Math.max(0.0D, 1.0D - r / edge(x, z));
        double ragged = (unit(x >> 2, 0, z >> 2) - 0.5D) * 6.0D + (unit(x, 1, z) - 0.5D) * 2.0D;
        return (int) Math.round(G - 3 - Math.pow(k, 0.65D) * 44.0D + ragged);
    }

    private static BlockState island(int x, int y, int z, int top, int bottom) {
        if (y > top || y < bottom) {
            return null;
        }
        if (y == top) {
            return GRASS;
        }
        if (y >= top - 3) {
            return DIRT;
        }
        double t = (y - bottom) / (double) Math.max(1, top - 4 - bottom);
        double f = Mth.clamp(t + (patch(x, y, z) - 0.5D) * 0.3D, 0.0D, 0.9999D);
        return ROCK[(int) (f * ROCK.length)];
    }

    /** What grows on the grass at (x, z): flowers and short grass here and there. */
    private static BlockState plant(int x, int z) {
        double u = unit(x, 7, z);
        if (u < 0.045D) {
            return FLOWERS[(int) (unit(x, 8, z) * FLOWERS.length)];
        }
        return u < 0.11D ? Blocks.SHORT_GRASS.defaultBlockState() : null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The temple and the grounds
    // ---------------------------------------------------------------------------------------------------------------------

    /**
     * What the temple, the path, the pools and the trees put at a block: a block, AIR for an opening carved out, or null where
     * they leave the island as it is.
     */
    static BlockState build(int x, int y, int z) {
        int h = y - G;
        int ax = Math.abs(x);
        BlockState s;
        if ((s = towers(x, h, z)) != null) {
            return s;
        }
        if ((s = temple(x, ax, h, z)) != null) {
            return s;
        }
        if ((s = grounds(x, ax, h, z)) != null) {
            return s;
        }
        return trees(x, h, z);
    }

    private static boolean in(int x, int z, int x0, int x1, int z0, int z1) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    private static BlockState temple(int x, int ax, int h, int z) {
        // the base: three steps up all round, its top (h 3) the temple's floor
        if (h >= 1 && h <= 3 && in(x, z, -19 + (h - 1), 19 - (h - 1), -31 + (h - 1), -1 - (h - 1))) {
            if (h < 3) {
                return P_DIORITE;
            }
            if (in(x, z, -10, 10, -26, -6)) {
                // the hall's floor: an aisle of quartz with gold, a checker of bricks and diorite either side
                if (ax <= 1) {
                    return (z % 4 == 0 && ax == 0) ? GOLD : QUARTZ;
                }
                if ((ax == 4 || ax == 8) && (z + 26) % 5 == 3) {
                    return Blocks.SEA_LANTERN.defaultBlockState(); // lights set in the floor between the columns
                }
                return ((x >> 1) + (z >> 1) & 1) == 0 ? QUARTZ_BRICKS : P_DIORITE;
            }
            return QUARTZ;
        }
        if (h < 4 || h > 27 || !in(x, z, -17, 17, -31, -1)) {
            return null;
        }
        boolean cella = in(x, z, -10, 10, -26, -6);
        boolean cellaWall = cella && (ax == 10 || z == -26 || z == -6);
        // --- the dome over the hall (h 17 up)
        if (h >= 17) {
            double dx = x;
            double dy = h - 17;
            double dz = z + 16;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 9.0D && h > 17) {
                if (d < 8.0D) {
                    return AIR;
                }
                if (dx * dx + dz * dz < 2.0D) {
                    return GLASS; // the eye at its top
                }
                double a = Math.atan2(dz, dx) * 4.0D / Math.PI;
                boolean rib = Math.abs(a - Math.round(a)) < 0.09D;
                return rib ? GOLD : QUARTZ;
            }
            if (x == 0 && z == -16 && h == 26) {
                return GOLD;
            }
            if (x == 0 && z == -16 && h == 27) {
                return END_ROD;
            }
            if (h == 17 && cella) {
                // the roof round the dome's foot, gold where the walls meet
                if (dx * dx + dz * dz < 64.0D) {
                    return AIR;
                }
                return cellaWall && (ax == 10 && (z == -26 || z == -6)) ? GOLD : CHISELED;
            }
            if (h == 17 && (ax == 17 || z == -31 || z == -1) && ((x + z) & 1) == 0) {
                return CHISELED; // the colonnade roof's parapet
            }
            return null;
        }
        // --- the hall
        if (cella) {
            if (cellaWall) {
                // the door, with a stepped head
                if (z == -6 && ((ax <= 2 && h <= 8) || (ax <= 1 && h == 9))) {
                    return AIR;
                }
                int along = (ax == 10) ? z + 26 : x + 10;
                boolean frame = along % 4 == 0;
                if (frame) {
                    return h == 16 ? CHISELED : PILLAR;
                }
                // windows 1x2 in the middle of each panel, low and high, on the long sides
                if (ax == 10 && along % 4 == 2 && (h == 6 || h == 7 || h == 12 || h == 13)) {
                    return GLASS;
                }
                if (h == 16) {
                    return QUARTZ;
                }
                return wall(x, h, z, (h - 4) / 12.0D);
            }
            return hallInside(x, ax, h, z);
        }
        // the hall's frame stands a block out from its walls (depth): pillars outside each frame line
        if ((ax == 11 && in(x, z, -11, 11, -26, -6) && (z + 26) % 4 == 0) || ((z == -27 || z == -5) && ax <= 10 && (x + 10) % 4 == 0)) {
            return h <= 15 ? (h == 4 ? CHISELED : PILLAR) : null;
        }
        // --- the colonnade: columns every four blocks round the edge, a beam and a flat roof on them
        boolean ring = ax == 16 || z == -30 || z == -2;
        boolean columnSpot = (ax == 16 && (z + 30) % 4 == 0) || ((z == -30 || z == -2) && x % 4 == 0 && ax <= 16);
        if (ring && columnSpot && in(x, z, -16, 16, -30, -2) && h <= 14) {
            return h == 4 ? CHISELED : h == 14 ? CHISELED : PILLAR;
        }
        if (h == 15) {
            return QUARTZ;
        }
        if (h == 16 && (ax == 17 || z == -31 || z == -1)) {
            return ((ax == 17) && (z == -31 || z == -1)) ? GOLD : (x % 4 == 0 && (z == -31 || z == -1)) ? GOLD : QUARTZ_BRICKS;
        }
        if (h == 16 && in(x, z, -16, 16, -30, -2)) {
            return null;
        }
        // lanterns hanging under the colonnade's roof
        if (ring && !columnSpot && ((ax == 16 && (z + 30) % 4 == 2) || ((z == -30 || z == -2) && x % 4 == 2))) {
            if (h == 13) {
                return HANGING_LANTERN;
            }
            if (h == 14) {
                return CHAIN;
            }
        }
        return h <= 14 && in(x, z, -17, 17, -31, -1) ? AIR : null;
    }

    /** Inside the hall: two rows of columns, the throne under a halo of gold, lanterns on chains from the roof. */
    private static BlockState hallInside(int x, int ax, int h, int z) {
        if (ax == 6 && (z + 26) % 5 == 0 && z > -25 && z < -7) {
            return h == 4 || h == 16 ? CHISELED : PILLAR;
        }
        // the dais and the throne at the north end
        if (in(x, z, -4, 4, -25, -22) && h == 4) {
            return QUARTZ_BRICKS;
        }
        if (in(x, z, -3, 3, -25, -23) && h == 5) {
            return CHISELED;
        }
        if (x == 0 && z == -24 && h == 6) {
            return SEAT;
        }
        if (ax == 1 && z == -24 && h == 6) {
            return GOLD;
        }
        if (x == 0 && z == -25 && h >= 6 && h <= 9) {
            return GOLD;
        }
        // the halo: a ring of gold on the north wall's face, over the throne
        if (z == -25 && h >= 9) {
            double d = Math.sqrt(x * x + (h - 12.5D) * (h - 12.5D));
            if (Math.abs(d - 3.2D) < 0.55D) {
                return GOLD;
            }
            if (x == 0 && h == 12) {
                return END_ROD;
            }
        }
        // lanterns on chains
        if ((ax == 4) && (z == -11 || z == -20)) {
            if (h == 11) {
                return HANGING_LANTERN;
            }
            if (h >= 12 && h <= 16) {
                return CHAIN;
            }
        }
        if (h == 16) {
            // the ceiling round the dome's opening
            return x * x + (z + 16) * (z + 16) < 64 ? AIR : QUARTZ;
        }
        return AIR;
    }

    private static BlockState towers(int x, int h, int z) {
        for (int side = -1; side <= 1; side += 2) {
            int cx = side * 21;
            int cz = -31;
            double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
            if (h >= 0 && h <= 24 && d <= 4.5D) {
                int dx = x - cx;
                int dz = z - cz;
                // ribs of pillars round it, windows 1x2 in between facing four ways, a band on top
                boolean outer = d > 3.5D;
                if (outer && (Math.abs(dx) == 4 || Math.abs(dz) == 4) && (dx == 0 || dz == 0) && (h == 10 || h == 11 || h == 18 || h == 19)) {
                    return GLASS;
                }
                if (h == 24 || h == 12 && outer) {
                    return CHISELED;
                }
                if (outer && Math.abs(Math.abs(dx) - Math.abs(dz)) <= 0 && h > 0) {
                    return PILLAR;
                }
                return wall(x, h, z, h / 24.0D);
            }
            if (h >= 25 && h <= 33) {
                double r = 4.6D - (h - 25) * 0.62D;
                if (d <= r + 0.5D) {
                    if (h == 25) {
                        return GOLD;
                    }
                    if (r < 0.6D) {
                        return h == 33 ? END_ROD : GOLD;
                    }
                    return d > r - 0.8D ? CONE : AIR;
                }
            }
        }
        return null;
    }

    /** The path from the arrival to the temple's steps with lamps along it, the pools in the court, and the arrival's mark. */
    private static BlockState grounds(int x, int ax, int h, int z) {
        // the path
        if (ax <= 2 && z >= 0 && z <= 36) {
            if (h == 0) {
                if (z == 34 && ax <= 1) {
                    return ax == 0 ? GOLD : CHISELED;
                }
                return ax <= 1 ? (unit(x, h, z) < 1.0D / 9.0D ? Blocks.CALCITE.defaultBlockState() : QUARTZ) : P_DIORITE;
            }
            if (h > 0 && h < 6) {
                return AIR;
            }
        }
        // lamp posts every six blocks
        if (ax == 4 && z >= 2 && z <= 34 && (z - 2) % 6 == 0) {
            if (h == 0) {
                return CHISELED;
            }
            if (h >= 1 && h <= 2) {
                return PILLAR;
            }
            if (h == 3) {
                return LANTERN;
            }
        }
        // two pools in the court, with a light on a column in the middle
        for (int side = -1; side <= 1; side += 2) {
            int cx = side * 9;
            int cz = 12;
            int dx = Math.abs(x - cx);
            int dz = Math.abs(z - cz);
            if (dx <= 2 && dz <= 2) {
                if (dx == 0 && dz == 0) {
                    if (h >= -1 && h <= 1) {
                        return CHISELED;
                    }
                    if (h == 2) {
                        return END_ROD;
                    }
                }
                if (h == 0) {
                    return dx <= 1 && dz <= 1 ? WATER : QUARTZ_BRICKS;
                }
                if (h == 1) {
                    return dx == 2 || dz == 2 ? Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState() : AIR;
                }
                if (h == -1) {
                    return QUARTZ;
                }
            }
        }
        return null;
    }

    private static BlockState trees(int x, int h, int z) {
        for (int[] t : TREES) {
            int dx = x - t[0];
            int dz = z - t[1];
            if (dx == 0 && dz == 0 && h >= 1 && h <= 6) {
                return LOG;
            }
            double lx = dx / 3.6D;
            double ly = (h - 7.5D) / 2.4D;
            double lz = dz / 3.6D;
            double d = lx * lx + ly * ly + lz * lz;
            if (h >= 5 && d < 1.0D && (d < 0.7D || unit(x, h, z) > 0.35D)) {
                return LEAVES;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Laying it
    // ---------------------------------------------------------------------------------------------------------------------

    /** The blocks of a column from {@code minY} to {@code maxY} (null: air). */
    public static BlockState[] column(int x, int z, int minY, int maxY) {
        BlockState[] out = new BlockState[maxY - minY + 1];
        if (Math.abs(x) > REACH || Math.abs(z) > REACH) {
            return out;
        }
        int top = top(x, z);
        int bottom = top == Integer.MIN_VALUE ? Integer.MAX_VALUE : bottom(x, z);
        int y0 = Math.max(minY, MIN_Y);
        int y1 = Math.min(maxY, MAX_Y);
        for (int y = y0; y <= y1; y++) {
            BlockState s = build(x, y, z);
            if (s == null) {
                s = island(x, y, z, top, bottom);
                if (s == null && top != Integer.MIN_VALUE && y == top + 1 && build(x, top, z) == null) {
                    s = plant(x, z);
                }
            }
            out[y - minY] = s == AIR ? null : s;
        }
        return out;
    }

    /** Lays the island and the temple into {@code chunk}. */
    public static void fill(ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        if (cp.getMaxBlockX() < -REACH || cp.getMinBlockX() > REACH || cp.getMaxBlockZ() < -REACH || cp.getMinBlockZ() > REACH) {
            return;
        }
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight() - 1;
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx;
                int z = cp.getMinBlockZ() + lz;
                BlockState[] col = column(x, z, minY, maxY);
                for (int i = 0; i < col.length; i++) {
                    BlockState s = col[i];
                    if (s == null) {
                        continue;
                    }
                    int y = minY + i;
                    pos.set(x, y, z);
                    chunk.setBlockState(pos, s, false);
                    ocean.update(lx, y, lz, s);
                    surface.update(lx, y, lz, s);
                    Block block = s.getBlock();
                    if (block instanceof LiquidBlock) {
                        chunk.markPosForPostprocessing(pos);
                    }
                }
            }
        }
    }

    /** Kept for tests: the block the plan puts at a place (null: air). */
    public static BlockState at(BlockPos pos) {
        BlockState[] col = column(pos.getX(), pos.getZ(), pos.getY(), pos.getY());
        return col[0];
    }
}
