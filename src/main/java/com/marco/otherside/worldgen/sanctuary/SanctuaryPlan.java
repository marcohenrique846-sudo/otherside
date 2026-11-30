package com.marco.otherside.worldgen.sanctuary;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * The Sky Sanctuary (1.57.0; rebuilt much bigger in 1.73.0): a great island floating in an empty sky, and on it the Little
 * Angel's palace, the same in every world. Built as the construction notes ask: a plan of rectangles and circles, each shape
 * at its own height, the round towers the tallest; walls framed by pilasters standing out a block from the panels; the stone
 * running from grey at the foot to clean white at the top, with one block in nine of another.
 * <ul>
 * <li>In the middle, the round arena ({@link #ARENA_R}) open to the sky, where the Little Angel is fought: a sunburst of gold
 * in its floor, a colonnade and gallery round it with a gate at each of the four points, four angels' obelisks on its roof and
 * a great halo of gold floating over it.</li>
 * <li>Round it, on a platform of five steps: the throne hall to the north under the great dome, the entrance hall to the south
 * with its portico and gable, the pool garden to the east and the library to the west under smaller domes, colonnades and
 * flower courts between them, and six round towers (the two beside the throne hall the tallest).</li>
 * <li>Round the palace, the grounds: the long avenue from the arrival with its lamps, angels, reflecting pools and cherry
 * trees; two paths to round pavilions east and west; a great round pool behind; hills, groves and flowers; and six little
 * islets with obelisks floating off the edge.</li>
 * </ul>
 */
public final class SanctuaryPlan {

    /** The grass's height. */
    public static final int G = 100;
    /** How far the island and its islets reach (blocks from the middle, at most). */
    public static final int REACH = 206;
    public static final int MIN_Y = G - 100;
    public static final int MAX_Y = G + 80;

    /** The palace's platform: how high its floor lies over the grass, and how far it reaches (half-width, north, south). */
    public static final int FLOOR = 5;
    public static final int PLATFORM_X = 58;
    public static final int PLATFORM_NORTH = -64;
    public static final int PLATFORM_SOUTH = 54;
    private static final int STAIR_HALF = 8;
    /** The arena's radius, and its ring's outer one. */
    public static final int ARENA_R = 24;
    public static final int RING_OUT = 30;
    /** The floating halo over the arena: its radius and height over the grass. */
    public static final int HALO_R = 19;
    public static final int HALO_H = 47;

    /** Where the Star Atlas brings one: the far end of the avenue, facing the palace (north). */
    public static final BlockPos ARRIVAL = new BlockPos(0, G + 1, 112);
    /** The middle of the arena, one standing on its floor: where the Little Angel comes down. */
    public static final BlockPos ARENA = new BlockPos(0, G + FLOOR + 1, 0);
    public static final BlockPos ANGEL = ARENA;

    /** The towers: x, z, radius, the body's height, the cone's height (mirrored in x). */
    public static final int[][] TOWERS = {{28, -60, 6, 56, 13}, {52, -54, 7, 44, 13}, {52, 44, 7, 44, 13}};
    /** The islets off the edge: x, z, height over the grass, radius. */
    public static final int[][] ISLETS = {{166, 96, 6, 11}, {0, 192, -4, 9}, {-166, 96, 10, 12}, {-166, -96, -8, 10},
            {0, -192, 2, 12}, {166, -96, 12, 9}};

    private static final int DOME_NORTH_Z = -45;
    private static final int WING_DOME_X = 41;
    private static final int PAVILION_X = 110;
    private static final int POOL_Z = -100;
    private static final int POOL_R = 14;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState QUARTZ_BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState PANE = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState();
    private static final BlockState P_DIORITE = Blocks.POLISHED_DIORITE.defaultBlockState();
    private static final BlockState CALCITE = Blocks.CALCITE.defaultBlockState();
    private static final BlockState P_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState END_ROD = Blocks.END_ROD.defaultBlockState();
    private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState SHELF = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState WALL_BLOCK = Blocks.DIORITE_WALL.defaultBlockState();
    private static final BlockState TOP_SLAB = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    private static final BlockState SLAB = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
    private static final BlockState ROOF = Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
    private static final BlockState STEP = Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
    /** Walls, foot to top: grey, then white, then clean calcite (the accent is quartz bricks). */
    private static final BlockState[] WALL = {P_ANDESITE, Blocks.DIORITE.defaultBlockState(), P_DIORITE, CALCITE};
    /** The island's rock, bottom to top: dark, then stone, then pale. */
    private static final BlockState[] ROCK = {Blocks.TUFF.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(),
            Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), CALCITE};
    private static final BlockState[] FLOWERS = {Blocks.AZURE_BLUET.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(),
            Blocks.LILY_OF_THE_VALLEY.defaultBlockState(), Blocks.WHITE_TULIP.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
            Blocks.ALLIUM.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState()};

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

    /** Smooth value noise 0..1 over cells of {@code size}. */
    private static double valueNoise(int x, int z, int size, int salt) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = (x - cx * size) / (double) size;
        double fz = (z - cz * size) / (double) size;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fz = fz * fz * (3.0D - 2.0D * fz);
        return Mth.lerp(fz, Mth.lerp(fx, unit(cx, salt, cz), unit(cx + 1, salt, cz)),
                Mth.lerp(fx, unit(cx, salt, cz + 1), unit(cx + 1, salt, cz + 1)));
    }

    private static double smooth(double a, double b, double v) {
        double t = Mth.clamp((v - a) / (b - a), 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }

    private static double r(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** A wall's stone at {@code t} (0 foot, 1 top) of its height (one block in nine quartz bricks). */
    private static BlockState stone(int x, int y, int z, double t) {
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
        return 150.0D + 8.0D * Math.sin(3.0D * a + 1.0D) + 5.0D * Math.sin(7.0D * a) + 3.0D * Math.sin(11.0D * a + 2.0D);
    }

    /** How far (x, z) is from what is built on the grounds (0 or less: on it); hills flatten and trees keep off near it. */
    private static double clearance(int x, int z) {
        int ax = Math.abs(x);
        double d = Math.max(ax - (PLATFORM_X + 6.0D), Math.max(PLATFORM_NORTH - 6.0D - z, z - (PLATFORM_SOUTH + 6.0D)));
        d = Math.min(d, Math.max(ax - 22.0D, Math.max(54.0D - z, z - 118.0D))); // the avenue and its pools
        d = Math.min(d, Math.max(Math.abs(z) - 5.0D, Math.max(58.0D - ax, ax - (double) PAVILION_X))); // the side paths
        d = Math.min(d, r(ax - PAVILION_X, z) - 9.0D);
        d = Math.min(d, r(x, z - POOL_Z) - POOL_R - 3.0D);
        d = Math.min(d, Math.max(ax - 5.0D, Math.max(POOL_Z - (double) z, z - PLATFORM_NORTH))); // the back path
        d = Math.min(d, r(x - ARRIVAL.getX(), z - ARRIVAL.getZ()) - 8.0D);
        return d;
    }

    private static int islet(int x, int z) {
        for (int i = 0; i < ISLETS.length; i++) {
            if (r(x - ISLETS[i][0], z - ISLETS[i][1]) <= ISLETS[i][3]) {
                return i;
            }
        }
        return -1;
    }

    /** The grass's height at (x, z), or MIN_VALUE where there is no island. */
    public static int top(int x, int z) {
        double r = r(x, z);
        double e = edge(x, z);
        if (r > e) {
            int i = islet(x, z);
            if (i < 0) {
                return Integer.MIN_VALUE;
            }
            double rr = r(x - ISLETS[i][0], z - ISLETS[i][1]);
            int drop = rr > ISLETS[i][3] - 2.5D ? (int) Math.round((rr - (ISLETS[i][3] - 2.5D)) * 0.8D) : 0;
            return G + ISLETS[i][2] - drop;
        }
        // low hills away from what is built, flat by it and at the edge
        double hill = Math.pow(valueNoise(x, z, 24, 41), 1.5D) * 5.0D + valueNoise(x, z, 9, 42) * 1.2D;
        double w = smooth(2.0D, 14.0D, clearance(x, z)) * (1.0D - smooth(e - 16.0D, e - 4.0D, r));
        int drop = r > e - 3.0D ? (int) Math.round((r - (e - 3.0D)) * 0.8D) : 0;
        return G + (int) Math.round(hill * w) - drop;
    }

    /** The bottom of the island at (x, z): a hanging cone of rock, ragged. */
    private static int bottom(int x, int z) {
        double r = r(x, z);
        double ragged = (unit(x >> 2, 0, z >> 2) - 0.5D) * 7.0D + (unit(x, 1, z) - 0.5D) * 2.0D;
        if (r > edge(x, z)) {
            int i = islet(x, z);
            if (i < 0) {
                return Integer.MAX_VALUE;
            }
            double k = Math.max(0.0D, 1.0D - r(x - ISLETS[i][0], z - ISLETS[i][1]) / ISLETS[i][3]);
            return (int) Math.round(G + ISLETS[i][2] - 3 - Math.pow(k, 0.7D) * ISLETS[i][3] * 2.0D + ragged * 0.5D);
        }
        double k = Math.max(0.0D, 1.0D - r / edge(x, z));
        return (int) Math.round(G - 3 - Math.pow(k, 0.65D) * 90.0D + ragged);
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

    /** What grows on the grass at (x, z): flowers in drifts, grass, now and then a tall bush. */
    private static BlockState plant(int x, int z) {
        double u = unit(x, 7, z);
        double meadow = valueNoise(x, z, 11, 43);
        if (u < 0.01D + meadow * meadow * 0.14D) {
            int kind = (int) (valueNoise(x, z, 14, 44) * FLOWERS.length * 0.999D);
            return FLOWERS[unit(x, 8, z) < 0.65D ? kind : (kind + 1 + (int) (unit(x, 9, z) * 2)) % FLOWERS.length];
        }
        if (u < 0.2D) {
            return Blocks.SHORT_GRASS.defaultBlockState();
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The palace
    // ---------------------------------------------------------------------------------------------------------------------

    private static boolean onPlatform(int x, int z, int out) {
        return Math.abs(x) <= PLATFORM_X + out && z >= PLATFORM_NORTH - out && z <= PLATFORM_SOUTH + out;
    }

    /** What the palace puts at a block ({@code h} over the grass): a block, AIR for an opening, or null where it has nothing. */
    private static BlockState palace(int x, int h, int z) {
        int ax = Math.abs(x);
        if (h < -2 || ax > PLATFORM_X + 8 || z < PLATFORM_NORTH - 10 || z > PLATFORM_SOUTH + 6) {
            return null;
        }
        BlockState s;
        if ((s = towers(x, h, z)) != null) {
            return s;
        }
        double r = r(x, z);
        if (h >= HALO_H - 1 && h <= HALO_H + 3 && r < HALO_R + 2) {
            return halo(x, h, z, r);
        }
        if (h < FLOOR) {
            // the platform's five steps, each a block further in; the grand stair up the south side
            int out = FLOOR - Math.max(h, 1);
            if (h < 0 || !onPlatform(x, z, out)) {
                return null;
            }
            if (h >= 1 && ax <= STAIR_HALF && z == PLATFORM_SOUTH + out) {
                return STEP;
            }
            return stone(x, h, z, Math.max(0, h - 1) / 5.0D);
        }
        if (r <= RING_OUT + 0.5D) {
            return arena(x, h, z, r);
        }
        if (h == FLOOR && ax <= STAIR_HALF && z == PLATFORM_SOUTH) {
            return STEP;
        }
        if ((s = northHall(x, ax, h, z, r)) != null) {
            return s;
        }
        if ((s = southHall(x, ax, h, z)) != null) {
            return s;
        }
        if ((s = wing(x, ax, h, z)) != null) {
            return s;
        }
        if ((s = colonnades(x, ax, h, z)) != null) {
            return s;
        }
        if (!onPlatform(x, z, 0)) {
            return null;
        }
        return court(x, ax, h, z);
    }

    // --- the arena and its ring ------------------------------------------------------------------------------------------

    private static BlockState arena(int x, int h, int z, double r) {
        if (h == FLOOR) {
            return arenaFloor(x, z, r);
        }
        if (r <= ARENA_R + 0.5D) {
            return h <= 30 ? AIR : null; // open to the sky
        }
        double deg = Math.toDegrees(Math.atan2(z, x));
        int lateral = Math.min(Math.abs(x), Math.abs(z)); // how far from the line through the nearest gate
        double toDiagonal = Math.abs(Math.floorMod((int) Math.round(deg), 90) - 45);
        // the four angels' obelisks on the roof, at the diagonals
        if (h >= 19 && h <= 30 && toDiagonal < 8) {
            int cx = (x > 0 ? 1 : -1) * 19;
            int cz = (z > 0 ? 1 : -1) * 19;
            int dx = x - cx;
            int dz = z - cz;
            if (dx == 0 && dz == 0) {
                return h <= 25 ? PILLAR : h <= 27 ? GOLD : h <= 29 ? END_ROD : AIR;
            }
            // wings spread along the ring
            int along = Math.abs(dx);
            if (along <= 3 && dz == -dx * (x > 0 ? 1 : -1) * (z > 0 ? 1 : -1) && h >= 22 + along && h <= 24 + along) {
                return QUARTZ;
            }
        }
        if (h > 20) {
            return h <= 30 ? AIR : null;
        }
        if (h >= 19) {
            // the finials over the columns
            for (int k = 0; k < 16; k++) {
                if (x == columnX(k) && z == columnZ(k)) {
                    return h == 19 ? GOLD : END_ROD;
                }
            }
            return AIR;
        }
        boolean gate = lateral <= 4;
        if (h == 18) {
            boolean rim = r > RING_OUT - 0.8D || r < ARENA_R + 1.6D;
            return rim ? (((x + z) & 1) == 0 ? QUARTZ_BRICKS : SLAB) : AIR;
        }
        if (h == 17) {
            return gate && r > ARENA_R + 1.5D && r <= RING_OUT - 1.0D ? QUARTZ : CHISELED;
        }
        // the colonnade
        for (int k = 0; k < 16; k++) {
            if (x == columnX(k) && z == columnZ(k)) {
                return h == FLOOR + 1 || h == 16 ? CHISELED : PILLAR;
            }
        }
        if (r > 27.5D) {
            // the back wall, a gate at each point
            int head = lateral <= 2 ? 14 : lateral == 3 ? 13 : 12;
            if (gate && h <= head) {
                return AIR;
            }
            if (lateral == 5 && h <= 13 || gate && h == head + 1) {
                return GOLD;
            }
            // a niche with a lantern between the columns
            double toNiche = Math.abs(deg / 22.5D - Math.round(deg / 22.5D)) * 22.5D;
            if (r <= 28.6D && toNiche < 2.2D && h >= 8 && h <= 10) {
                return h == 8 ? LANTERN : AIR;
            }
            return stone(x, h, z, (h - FLOOR) / 12.0D);
        }
        // the gallery, lanterns hanging in it
        double toLamp = Math.abs(deg / 22.5D - Math.round(deg / 22.5D)) * 22.5D;
        if (h == 16 && toLamp < 1.6D && r > 26.3D && r <= 27.5D) {
            return HANGING_LANTERN;
        }
        return AIR;
    }

    /** The arena's sixteen columns (none stands before a gate). */
    public static int columnX(int k) {
        return (int) Math.round(Math.cos(Math.toRadians(11.25D + 22.5D * k)) * 25.6D);
    }

    public static int columnZ(int k) {
        return (int) Math.round(Math.sin(Math.toRadians(11.25D + 22.5D * k)) * 25.6D);
    }

    private static BlockState arenaFloor(int x, int z, double r) {
        if (x == 0 && z == 0) {
            return SEA_LANTERN;
        }
        if (r <= 2.5D) {
            return GOLD;
        }
        double a = Math.atan2(z, x);
        double ray = a / (Math.PI / 4.0D);
        double off = Math.abs(ray - Math.round(ray)) * (Math.PI / 4.0D) * r;
        // a sun: eight long rays of gold, eight short ones between
        if (off < 0.75D && r < 17.0D) {
            return GOLD;
        }
        double between = ray - 0.5D;
        if (Math.abs(between - Math.round(between)) * (Math.PI / 4.0D) * r < 0.6D && r > 5.0D && r < 9.0D) {
            return GOLD;
        }
        if (Math.abs(r - 11.0D) < 0.5D) {
            return CHISELED;
        }
        if (Math.abs(r - 19.0D) < 0.5D) {
            double half = ray + 0.5D;
            return Math.abs(half - Math.round(half)) * (Math.PI / 4.0D) * r < 0.7D ? SEA_LANTERN : CHISELED;
        }
        if (r > ARENA_R - 0.5D && r <= ARENA_R + 0.5D) {
            return GOLD;
        }
        if (r > ARENA_R - 2.5D) {
            return P_DIORITE;
        }
        return patch(x, 0, z) < 0.35D ? CALCITE : unit(x, 2, z) < 0.12D ? QUARTZ_BRICKS : QUARTZ;
    }

    /** The great halo of gold floating over the arena, lights along it. */
    private static BlockState halo(int x, int h, int z, double r) {
        if (Math.abs(r - HALO_R) > 0.8D) {
            return null;
        }
        if (h == HALO_H || h == HALO_H + 1) {
            return GOLD;
        }
        double deg = Math.toDegrees(Math.atan2(z, x)) / 15.0D;
        boolean spot = Math.abs(deg - Math.round(deg)) * 15.0D * Math.PI / 180.0D * r < 0.55D && Math.abs(r - HALO_R) < 0.5D;
        return spot && (h == HALO_H + 2 || h == HALO_H - 1) ? END_ROD : null;
    }

    // --- the halls -------------------------------------------------------------------------------------------------------

    /**
     * A hall's wall ({@code inner}: the inner of its two layers; {@code along}: how far along it), {@code top} its top: base and
     * top courses, a band, tall windows of blue glass every six blocks, recessed.
     */
    private static BlockState wall(int x, int h, int z, int along, int top, boolean inner) {
        if (h == top || h == FLOOR + 1) {
            return CHISELED;
        }
        int m = Math.floorMod(along, 6);
        if ((m == 2 || m == 3 || m == 4) && (h >= 9 && h <= 13 || top >= 24 && h >= 17 && h <= 22)) {
            if (m == 3 || h != 13 && h != 22) {
                return inner ? AIR : PANE;
            }
        }
        if (h == 15) {
            return QUARTZ_BRICKS;
        }
        return inner ? (unit(x, h, z) < 0.15D ? CALCITE : QUARTZ) : stone(x, h, z, (h - FLOOR) / (double) (top - FLOOR));
    }

    /** A pilaster standing out from a wall, or the cornice and parapet beside it. {@code along}: how far along the wall. */
    private static BlockState pilaster(int h, int along, int top) {
        if (h > FLOOR && h <= top && Math.floorMod(along, 6) == 0) {
            return h == top || h == FLOOR + 1 ? CHISELED : PILLAR;
        }
        return h == top ? TOP_SLAB : null;
    }

    private static BlockState parapet(int h, int along, int top) {
        if (h == top + 1) {
            return Math.floorMod(along, 6) == 0 ? CHISELED : (along & 1) == 0 ? QUARTZ_BRICKS : SLAB;
        }
        return Math.floorMod(along, 6) == 0 && h == top + 2 ? GOLD : null;
    }

    /** A dome of radius {@code R} springing at {@code base}: ribs of gold, an eye of glass, a spire; hollow. */
    private static BlockState dome(int dx, int h, int dz, int base, int R) {
        if (h < base || h > base + R + 4) {
            return null;
        }
        double flat = r(dx, dz);
        if (dx == 0 && dz == 0 && h > base + R) {
            return h == base + R + 1 ? GOLD : END_ROD;
        }
        double d = r(flat, h - base);
        if (d > R + 0.4D) {
            return null;
        }
        if (d <= R - 0.9D) {
            return AIR;
        }
        if (flat < 2.5D && h > base + R - 3) {
            return GLASS;
        }
        double a = Math.atan2(dz, dx) / (Math.PI / 4.0D);
        if (h == base + 1 || Math.abs(a - Math.round(a)) * (Math.PI / 4.0D) * flat < 0.6D) {
            return GOLD;
        }
        return h == base ? CHISELED : unit(dx, h, dz) < 0.12D ? CALCITE : QUARTZ;
    }

    private static BlockState chandelier(int dx, int h, int dz, int from, int to) {
        if (dx == 0 && dz == 0) {
            return h == from ? GOLD : h > from && h < to ? CHAIN : h == from - 1 ? HANGING_LANTERN : null;
        }
        if (Math.abs(dx) + Math.abs(dz) == 1) {
            return h == from ? TOP_SLAB : h == from - 1 ? HANGING_LANTERN : null;
        }
        return null;
    }

    private static BlockState aisle(int x, int ax, int z) {
        if (ax <= 2) {
            return x == 0 && (z & 3) == 0 ? GOLD : ax == 2 ? CHISELED : QUARTZ;
        }
        if (ax == 7 && Math.floorMod(z, 8) == 4) {
            return SEA_LANTERN;
        }
        return ((x >> 1) + (z >> 1) & 1) == 0 ? QUARTZ_BRICKS : P_DIORITE;
    }

    /** The throne hall to the north, under the great dome. */
    private static BlockState northHall(int x, int ax, int h, int z, double r) {
        final int top = 26;
        if (z > 0 || z < -63 || ax > 23 || h < FLOOR) {
            return null;
        }
        if (h >= top) {
            BlockState s = dome(x, h, z - DOME_NORTH_Z, top, 15);
            if (s != null) {
                return s;
            }
        }
        if (z == -63 || ax == 23) {
            return h == FLOOR ? CHISELED : pilaster(h, z == -63 ? x : z + 62, top);
        }
        boolean outer = ax == 22 || z == -62;
        boolean inner = !outer && (ax == 21 || z == -61);
        if (h > top) {
            return outer ? parapet(h, z == -62 ? x : z + 62, top) : null;
        }
        if (outer || inner) {
            // a door to the court on each side
            if (ax >= 21 && z >= -40 && z <= -36 && h > FLOOR && h <= (z == -38 ? 12 : 11)) {
                return AIR;
            }
            return h == FLOOR ? CHISELED : wall(x, h, z, z <= -61 ? x : z + 62, top, inner);
        }
        if (h == FLOOR) {
            return aisle(x, ax, z);
        }
        if (h == top) {
            return QUARTZ;
        }
        // two rows of columns
        if (ax == 11 && Math.floorMod(z + 55, 6) == 0 && z <= -31) {
            return h == FLOOR + 1 || h == top - 1 ? CHISELED : PILLAR;
        }
        // the dais and the throne at the north end, a halo of gold on the wall over it
        if (ax <= 7 && z <= -53 && h == FLOOR + 1) {
            return QUARTZ_BRICKS;
        }
        if (ax <= 5 && z <= -55 && h == FLOOR + 2) {
            return CHISELED;
        }
        if (x == 0 && z == -57 && h == FLOOR + 3) {
            return STEP;
        }
        if (ax == 1 && z == -57 && h == FLOOR + 3) {
            return GOLD;
        }
        if (x == 0 && z == -58 && h >= FLOOR + 3 && h <= FLOOR + 7) {
            return GOLD;
        }
        if (z == -60) {
            double d = Math.sqrt(x * x + (h - 17.0D) * (h - 17.0D));
            if (Math.abs(d - 6.0D) < 0.6D) {
                return GOLD;
            }
            if (x == 0 && h == 17) {
                return END_ROD;
            }
        }
        if (ax == 6 && Math.floorMod(z + 52, 8) == 0 && z <= -36) {
            if (h == 15) {
                return HANGING_LANTERN;
            }
            if (h > 15 && h < top) {
                return CHAIN;
            }
        }
        return AIR;
    }

    /** The entrance hall to the south: the portico, the great door and the gable with its sun. */
    private static BlockState southHall(int x, int ax, int h, int z) {
        final int top = 20;
        if (z < 0 || z > 53 || ax > 19 || h < FLOOR) {
            return null;
        }
        if (h > top + 1) {
            // the roof: a gable of blue tiles running back from the front, gold along its ridge, a sun on its face
            int k = h - (top + 1);
            int half = 18 - 2 * k;
            if (half < -1) {
                return null;
            }
            if (half <= 0) {
                return ax == 0 && z <= 53 ? GOLD : null;
            }
            if (ax > half) {
                return null;
            }
            if (z >= 52) {
                double d = Math.sqrt(x * x + (h - 24.5D) * (h - 24.5D));
                return d < 2.2D ? GOLD : ax > half - 2 ? GOLD : QUARTZ;
            }
            return ax > half - 2 ? ROOF : AIR;
        }
        if (z == 53) {
            // the portico's columns and their beam
            if (h == FLOOR) {
                return ax <= STAIR_HALF ? QUARTZ : CHISELED;
            }
            if (ax == 7 || ax == 12 || ax == 18) {
                return h == FLOOR + 1 || h >= top - 1 ? CHISELED : PILLAR;
            }
            return h == top ? CHISELED : h == top + 1 ? (ax <= 18 ? QUARTZ : null) : AIR;
        }
        if (ax == 19) {
            return h == FLOOR ? CHISELED : pilaster(h, z, top);
        }
        boolean outer = ax == 18 || z == 52;
        boolean inner = !outer && (ax == 17 || z == 51);
        if (h == top + 1) {
            return ax <= 18 ? (z >= 52 ? CHISELED : parapet(h, z, top)) : null;
        }
        if (outer || inner) {
            if (z >= 51 && h > FLOOR) {
                // the great door, its head stepped and framed in gold
                int head = ax <= 2 ? 17 : ax <= 4 ? 16 : 15;
                if (ax <= 5 && h <= head) {
                    return AIR;
                }
                if (ax == 6 && h <= 16 || ax <= 5 && h == head + 1) {
                    return GOLD;
                }
            }
            if (ax >= 17 && z >= 38 && z <= 42 && h > FLOOR && h <= (z == 40 ? 12 : 11)) {
                return AIR; // side doors
            }
            return h == FLOOR ? CHISELED : wall(x, h, z, z >= 51 ? x : z, top, inner);
        }
        if (h == FLOOR) {
            return aisle(x, ax, z);
        }
        if (h == top) {
            return (ax + z) % 7 == 0 ? CHISELED : QUARTZ;
        }
        if (ax == 10 && (z == 34 || z == 40 || z == 46)) {
            return h == FLOOR + 1 || h == top - 1 ? CHISELED : PILLAR;
        }
        for (int cz : new int[]{36, 44}) {
            BlockState s = chandelier(x, h, z - cz, 15, top);
            if (s != null) {
                return s;
            }
        }
        return AIR;
    }

    /** The east wing (a garden round a pool) and the west (the library), each under a dome. */
    private static BlockState wing(int x, int ax, int h, int z) {
        final int top = 20;
        int az = Math.abs(z);
        if (az > 21 || ax > 53 || ax < 19 || h < FLOOR) {
            return null;
        }
        int dx = ax - WING_DOME_X;
        if (h >= top) {
            BlockState s = dome(x > 0 ? dx : -dx, h, z, top, 10);
            if (s != null) {
                return s;
            }
        }
        if (az == 21 || ax == 53) {
            return h == FLOOR ? CHISELED : pilaster(h, ax == 53 ? z : ax, top);
        }
        boolean outer = az == 20 || ax == 52;
        boolean inner = !outer && (az == 19 || ax == 51);
        if (h > top) {
            return outer ? parapet(h, ax == 52 ? z : ax, top) : null;
        }
        if (outer || inner) {
            if (ax >= 51 && az <= 3 && h > FLOOR && h <= (az <= 1 ? 13 : 12)) {
                return AIR; // the door to the terrace
            }
            if (az >= 19 && ax >= 40 && ax <= 44 && h > FLOOR && h <= (ax == 42 ? 12 : 11)) {
                return AIR; // the doors to the courts
            }
            return h == FLOOR ? CHISELED : wall(x, h, z, ax >= 51 ? z : ax, top, inner);
        }
        if (h == top) {
            return QUARTZ;
        }
        if (x > 0) {
            return poolRoom(x, h, z, dx, az);
        }
        return library(h, z, ax, dx, az);
    }

    private static BlockState poolRoom(int x, int h, int z, int dx, int az) {
        int adx = Math.abs(dx);
        if (h == FLOOR) {
            if (adx <= 5 && az <= 5) {
                return WATER;
            }
            if (adx <= 6 && az <= 6) {
                return CHISELED;
            }
            return ((x >> 1) + (z >> 1) & 1) == 0 ? QUARTZ_BRICKS : P_DIORITE;
        }
        if (dx == 0 && z == 0) {
            return h <= 8 ? PILLAR : h == 9 ? GOLD : h == 10 ? END_ROD : AIR;
        }
        if (h == FLOOR + 1 && adx <= 6 && az <= 6 && (adx == 6 || az == 6) && adx > 1 && az > 1) {
            return SLAB;
        }
        // planters with flowering bushes along the walls
        if ((adx == 8 || adx == 4) && az == 15) {
            if (h == FLOOR + 1) {
                return Blocks.MOSS_BLOCK.defaultBlockState();
            }
            if (h == FLOOR + 2) {
                return Blocks.FLOWERING_AZALEA.defaultBlockState();
            }
        }
        BlockState s = chandelier(dx, h, z - 12, 15, 20);
        if (s == null) {
            s = chandelier(dx, h, z + 12, 15, 20);
        }
        return s != null ? s : AIR;
    }

    private static BlockState library(int h, int z, int ax, int dx, int az) {
        if (h == FLOOR) {
            return (ax + az) % 6 == 0 ? CHISELED : Blocks.SPRUCE_PLANKS.defaultBlockState();
        }
        // shelves along the walls (under the windows) and in two rows
        boolean alongWall = (ax == 50 && az > 4) || (az == 18 && (ax < 39 || ax > 45) && ax > 30);
        if (alongWall && h <= 8) {
            return SHELF;
        }
        if (az == 10 && ax >= 34 && ax <= 48 && ax != 41) {
            return h <= 9 ? SHELF : h == 10 ? ((ax & 3) == 0 ? LANTERN : SLAB) : AIR;
        }
        if (dx == 0 && az == 4 && h == FLOOR + 1) {
            return Blocks.LECTERN.defaultBlockState();
        }
        BlockState s = chandelier(dx, h, z, 15, 29);
        return s != null ? s : AIR;
    }

    // --- the colonnades and the courts -----------------------------------------------------------------------------------

    private static BlockState colonnades(int x, int ax, int h, int z) {
        if (h < FLOOR || h > 16) {
            return null;
        }
        // along the sides, between the towers and the wings; and along the front, either side of the entrance hall
        boolean side = ax >= 50 && ax <= 56 && (z >= -46 && z <= -22 || z >= 22 && z <= 36);
        boolean front = z >= 47 && z <= 52 && ax >= 20 && ax <= 44;
        if (!side && !front) {
            return null;
        }
        if (h == FLOOR) {
            return ((x + z) & 1) == 0 ? QUARTZ : P_DIORITE;
        }
        boolean row = side ? ax == 50 || ax == 56 : z == 47 || z == 52;
        int along = side ? z : ax;
        if (h <= 13) {
            if (row && Math.floorMod(along, 4) == 0) {
                return h == FLOOR + 1 || h == 13 ? CHISELED : PILLAR;
            }
            boolean middle = side ? ax == 53 : z == 49;
            return h == 13 && middle && Math.floorMod(along, 4) == 2 ? HANGING_LANTERN : AIR;
        }
        if (h == 14) {
            return QUARTZ;
        }
        return row ? (h == 15 ? (Math.floorMod(along, 4) == 0 ? CHISELED : SLAB) : Math.floorMod(along, 8) == 0 && h == 16 ? GOLD : null) : null;
    }

    /** The open courts on the platform: a checkered floor, flower beds with great cherry trees, the balustrade round the edge. */
    private static BlockState court(int x, int ax, int h, int z) {
        for (int side = -1; side <= 1; side += 2) {
            for (int[] bed : new int[][]{{36, -36}, {34, 33}}) {
                int dx = x - side * bed[0];
                int dz = z - bed[1];
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                if (h >= FLOOR + 6 && h <= FLOOR + 11) {
                    double d = (dx * dx + dz * dz) / 30.0D + Math.pow((h - FLOOR - 8.5D) / 2.8D, 2);
                    if (d < 1.0D && !(dx == 0 && dz == 0 && h <= FLOOR + 7) && (d < 0.7D || unit(x, h, z) > 0.35D)) {
                        return Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                    }
                }
                if (m > 6) {
                    continue;
                }
                if (h == FLOOR) {
                    return m == 6 ? CHISELED : GRASS;
                }
                if (dx == 0 && dz == 0 && h <= FLOOR + 7) {
                    return Blocks.CHERRY_LOG.defaultBlockState();
                }
                if (h == FLOOR + 1) {
                    if (m == 6) {
                        return SLAB;
                    }
                    double u = unit(x, 11, z);
                    return u < 0.35D ? FLOWERS[(int) (unit(x, 12, z) * FLOWERS.length)] : u < 0.5D ? Blocks.PINK_PETALS.defaultBlockState() : AIR;
                }
                return AIR;
            }
        }
        if (h == FLOOR) {
            boolean path = Math.floorMod(x, 9) == 0 || Math.floorMod(z, 9) == 0;
            return path ? QUARTZ : ((x >> 1) + (z >> 1) & 1) == 0 ? P_DIORITE : CALCITE;
        }
        // the balustrade round the platform's edge (open at the grand stair), lamps on its posts
        boolean rim = ax == PLATFORM_X || z == PLATFORM_NORTH || z == PLATFORM_SOUTH && ax > STAIR_HALF;
        if (rim) {
            int along = ax == PLATFORM_X ? z : x;
            boolean post = Math.floorMod(along, 8) == 0 || z == PLATFORM_SOUTH && ax == STAIR_HALF + 1;
            if (h == FLOOR + 1) {
                return post ? CHISELED : WALL_BLOCK;
            }
            if (h == FLOOR + 2 && post) {
                return LANTERN;
            }
        }
        return h <= 30 ? AIR : null;
    }

    // --- the towers ------------------------------------------------------------------------------------------------------

    private static BlockState towers(int x, int h, int z) {
        if (h < 0) {
            return null;
        }
        for (int[] t : TOWERS) {
            for (int side = -1; side <= 1; side += 2) {
                int dx = x - side * t[0];
                int dz = z - t[1];
                if (Math.abs(dx) > t[2] + 2 || Math.abs(dz) > t[2] + 2) {
                    continue;
                }
                BlockState s = tower(x, h, z, dx, dz, side * t[0], t[1], t[2], t[3], t[4]);
                if (s != null) {
                    return s;
                }
            }
        }
        return null;
    }

    private static BlockState tower(int x, int h, int z, int dx, int dz, int cx, int cz, int R, int body, int cone) {
        double d = r(dx, dz);
        if (h <= body) {
            if (d > R + 0.4D) {
                // the cornices standing out
                return d <= R + 1.4D && (h == body || h == 24) ? TOP_SLAB : null;
            }
            if (d > R - 1.0D) {
                boolean axis = dx == 0 || dz == 0;
                if (axis && h >= 12 && h <= body - 5 && Math.floorMod(h - 12, 10) <= 3) {
                    return PANE;
                }
                if (h == body || h == 24 || h == FLOOR + 1) {
                    return h == body ? GOLD : CHISELED;
                }
                // the door, toward the middle of the palace
                double toMiddle = -(dx * cx + dz * cz) / (d * r(cx, cz));
                if (h > FLOOR && h <= FLOOR + 4 && toMiddle > 0.9D) {
                    return AIR;
                }
                if (Math.abs(dx) == Math.abs(dz)) {
                    return PILLAR; // ribs
                }
                return stone(x, h, z, h / (double) body);
            }
            if (h <= FLOOR) {
                return h == FLOOR ? CHISELED : stone(x, h, z, 0.2D);
            }
            if (dx == 0 && dz == 0) {
                return h == body - 1 || h == 16 ? HANGING_LANTERN : h > 16 && h % 8 == 0 ? CHAIN : AIR;
            }
            return h == body ? QUARTZ : AIR;
        }
        int k = h - (body + 1);
        if (dx == 0 && dz == 0 && k > cone) {
            return k == cone + 1 ? GOLD : k <= cone + 4 ? END_ROD : null;
        }
        if (k > cone) {
            return null;
        }
        double radius = (R + 0.8D) * (1.0D - k / (cone + 1.0D));
        if (d > radius + 0.3D) {
            return null;
        }
        if (k == 0) {
            return GOLD;
        }
        if (d <= radius - 1.3D) {
            return AIR;
        }
        return dx == 0 || dz == 0 ? GOLD : ROOF;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The grounds
    // ---------------------------------------------------------------------------------------------------------------------

    private static BlockState grounds(int x, int h, int z) {
        int ax = Math.abs(x);
        int i = islet(x, z);
        if (i >= 0 && r(x, z) > edge(x, z)) {
            return obelisk(x - ISLETS[i][0], h - ISLETS[i][2], z - ISLETS[i][1], 7);
        }
        if (h < -3 || h > 18) {
            return null;
        }
        // the arrival: a round pad with a gold mark
        double toArrival = r(x - ARRIVAL.getX(), z - ARRIVAL.getZ());
        if (toArrival <= 6.5D) {
            if (h == 0) {
                return toArrival < 0.5D ? GOLD : toArrival < 1.8D || toArrival > 5.5D ? CHISELED : QUARTZ;
            }
            if (h > 0 && h <= 8) {
                return AIR;
            }
        }
        // the avenue from the arrival to the grand stair, lamps along it
        if (ax <= 5 && z >= PLATFORM_SOUTH + 5 && z <= 118) {
            if (ax == 5) {
                if (Math.floorMod(z - 60, 8) == 0) {
                    return h == 0 ? CHISELED : h <= 2 ? PILLAR : h == 3 ? LANTERN : null;
                }
                return h == 0 ? CHISELED : null;
            }
            if (h == 0) {
                return ax == 4 ? P_DIORITE : unit(x, h, z) < 1.0D / 9.0D ? CALCITE : x == 0 && (z & 3) == 0 ? GOLD : QUARTZ;
            }
            if (h < 0) {
                return QUARTZ_BRICKS;
            }
            return h <= 6 ? AIR : null;
        }
        // angels along it
        for (int sz : new int[]{68, 84, 100}) {
            int dx = ax - 9;
            int dz = z - sz;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 3) {
                BlockState s = angel(dx, h, dz);
                if (s != null) {
                    return s;
                }
            }
        }
        // the reflecting pools either side
        if (ax >= 13 && ax <= 19 && z >= 64 && z <= 104) {
            boolean rim = ax == 13 || ax == 19 || z == 64 || z == 104;
            if (h == 0) {
                return rim ? CHISELED : WATER;
            }
            if (h < 0) {
                return QUARTZ;
            }
            return h <= 4 ? AIR : null;
        }
        // the paths to the pavilions east and west
        if (Math.abs(z) <= 4 && ax >= PLATFORM_X + 5 && ax < PAVILION_X - 6) {
            if (Math.abs(z) == 4) {
                return Math.floorMod(ax, 8) == 0 ? h == 0 ? CHISELED : h <= 2 ? PILLAR : h == 3 ? LANTERN : null : null;
            }
            if (h == 0) {
                return Math.abs(z) == 3 ? P_DIORITE : QUARTZ;
            }
            return h > 0 && h <= 5 ? AIR : h < 0 ? QUARTZ_BRICKS : null;
        }
        BlockState s = pavilion(ax - PAVILION_X, h, z);
        if (s != null) {
            return s;
        }
        // the back path and the great round pool behind the palace
        if (ax <= 3 && z <= PLATFORM_NORTH - 5 && z >= POOL_Z + POOL_R + 1) {
            return h == 0 ? ax == 3 ? P_DIORITE : QUARTZ : h > 0 && h <= 4 ? AIR : null;
        }
        double toPool = r(x, z - POOL_Z);
        if (toPool <= POOL_R + 1.5D) {
            BlockState o = obelisk(x, h, z - POOL_Z, 12);
            if (o != null) {
                return o;
            }
            if (h == 0) {
                return toPool > POOL_R - 0.5D ? CHISELED : WATER;
            }
            if (h == -1) {
                return toPool < 4.0D ? SEA_LANTERN : QUARTZ;
            }
            return h == 1 && toPool > POOL_R + 0.5D ? SLAB : h > 0 && h <= 5 ? AIR : null;
        }
        return null;
    }

    /** An angel on a pedestal beside the avenue: white wings spread along it, a head of gold. */
    private static BlockState angel(int dx, int h, int dz) {
        int adz = Math.abs(dz);
        if (adz <= 1) {
            if (h == 0) {
                return CHISELED;
            }
            if (h == 1) {
                return dx == 0 && dz == 0 ? QUARTZ_BRICKS : SLAB;
            }
        }
        if (dx != 0) {
            return null;
        }
        if (adz == 0) {
            return h >= 2 && h <= 5 ? PILLAR : h == 6 ? GOLD : h == 8 ? END_ROD : null;
        }
        return h >= 3 + adz && h <= 4 + adz ? QUARTZ : null;
    }

    /** A spire of white stone with a gold cap and a light, {@code height} high, on its square foot. */
    private static BlockState obelisk(int dx, int h, int dz, int height) {
        int m = Math.max(Math.abs(dx), Math.abs(dz));
        if (m <= 2 && h == 1) {
            return m == 2 ? SLAB : CHISELED;
        }
        if (m <= 1 && h >= -1 && h <= 2) {
            return QUARTZ_BRICKS;
        }
        if (m == 0 && h >= -2) {
            return h < height ? PILLAR : h == height ? GOLD : h <= height + 2 ? END_ROD : null;
        }
        return null;
    }

    /** A round pavilion at the end of a side path: columns, a dome, benches. {@code dx} grows away from the palace. */
    private static BlockState pavilion(int dx, int h, int dz) {
        double d = r(dx, dz);
        if (d > 8.5D || h < -2) {
            return null;
        }
        if (h >= 7) {
            BlockState s = dome(dx, h, dz, 7, 7);
            return h == 7 && d > 5.5D && d <= 7.5D ? CHISELED : s;
        }
        if (d > 7.5D) {
            return null;
        }
        if (h < 0) {
            return QUARTZ_BRICKS;
        }
        if (h == 0) {
            return d < 0.5D ? SEA_LANTERN : d > 6.5D || Math.abs(d - 3.0D) < 0.5D ? CHISELED : QUARTZ;
        }
        double a = Math.toDegrees(Math.atan2(dz, dx)) - 22.5D;
        if (d > 5.4D && d <= 6.6D && Math.abs(a / 45.0D - Math.round(a / 45.0D)) * 45.0D < 5.5D) {
            return h == 1 || h == 6 ? CHISELED : PILLAR;
        }
        if (dx == 0 && dz == 0) {
            return h >= 4 ? h == 4 ? HANGING_LANTERN : CHAIN : AIR;
        }
        if (h == 1 && dx == 4 && Math.abs(dz) <= 1) {
            return Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        }
        return AIR;
    }

    // --- trees -----------------------------------------------------------------------------------------------------------

    private static final int CELL = 15;

    /** A tree of the grounds: where it stands, the ground under it, its trunk's height, its crown's radius and kind. */
    private record Tree(int x, int z, int ground, int trunk, double radius, boolean cherry) {
    }

    private static Tree parkTree(int cx, int cz) {
        if (unit(cx, 21, cz) < 0.3D) {
            return null;
        }
        int x = cx * CELL + (int) (unit(cx, 22, cz) * (CELL - 5)) + 2;
        int z = cz * CELL + (int) (unit(cx, 23, cz) * (CELL - 5)) + 2;
        if (clearance(x, z) < 5.0D || r(x, z) > edge(x, z) - 8.0D) {
            return null;
        }
        return new Tree(x, z, top(x, z), 4 + (int) (unit(cx, 24, cz) * 3), 2.8D + unit(cx, 25, cz) * 1.8D, unit(cx, 26, cz) < 0.6D);
    }

    private static List<Tree> treesNear(int x, int z) {
        List<Tree> out = new ArrayList<>(6);
        int cx = Math.floorDiv(x, CELL);
        int cz = Math.floorDiv(z, CELL);
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                Tree t = parkTree(cx + i, cz + k);
                if (t != null) {
                    out.add(t);
                }
            }
        }
        // the rows of cherry trees along the avenue
        if (Math.abs(Math.abs(x) - 25) <= 5 && z >= 60 && z <= 116) {
            for (int sz = 66; sz <= 111; sz += 9) {
                out.add(new Tree(x > 0 ? 25 : -25, sz, G, 5, 3.8D, true));
            }
        }
        return out;
    }

    private static BlockState trees(List<Tree> trees, int x, int y, int z) {
        BlockState leaves = null;
        for (Tree t : trees) {
            int dx = x - t.x();
            int dz = z - t.z();
            int h = y - t.ground();
            if (dx == 0 && dz == 0 && h >= 1 && h <= t.trunk()) {
                return (t.cherry() ? Blocks.CHERRY_LOG : Blocks.OAK_LOG).defaultBlockState();
            }
            double ry = t.radius() * 0.7D;
            double d = (dx * dx + dz * dz) / (t.radius() * t.radius()) + Math.pow((h - t.trunk() - 1.2D) / ry, 2);
            if (h >= 3 && d < 1.0D && (d < 0.7D || unit(x, y, z) > 0.35D)) {
                leaves = (t.cherry() ? Blocks.CHERRY_LEAVES : unit(x, y + 3, z) < 0.3D ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES)
                        .defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            }
        }
        return leaves;
    }

    /** For the tests: how many trees stand on the grounds. */
    public static int treeCount() {
        int n = 0;
        int cells = REACH / CELL + 1;
        for (int cx = -cells; cx <= cells; cx++) {
            for (int cz = -cells; cz <= cells; cz++) {
                n += parkTree(cx, cz) != null ? 1 : 0;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Laying it
    // ---------------------------------------------------------------------------------------------------------------------

    private static BlockState build(int x, int y, int z, List<Tree> trees) {
        int h = y - G;
        BlockState s;
        if ((s = palace(x, h, z)) != null) {
            return s;
        }
        if ((s = grounds(x, h, z)) != null) {
            return s;
        }
        return trees(trees, x, y, z);
    }

    /** The blocks of a column from {@code minY} to {@code maxY} (null: air). */
    public static BlockState[] column(int x, int z, int minY, int maxY) {
        BlockState[] out = new BlockState[maxY - minY + 1];
        if (Math.abs(x) > REACH || Math.abs(z) > REACH) {
            return out;
        }
        int top = top(x, z);
        int bottom = top == Integer.MIN_VALUE ? Integer.MAX_VALUE : bottom(x, z);
        List<Tree> trees = treesNear(x, z);
        int y0 = Math.max(minY, MIN_Y);
        int y1 = Math.min(maxY, MAX_Y);
        for (int y = y0; y <= y1; y++) {
            BlockState s = build(x, y, z, trees);
            if (s == null) {
                s = island(x, y, z, top, bottom);
                if (s == null && top != Integer.MIN_VALUE && y == top + 1 && build(x, top, z, trees) == null) {
                    s = plant(x, z);
                }
            }
            out[y - minY] = s == AIR ? null : s;
        }
        return out;
    }

    /** Lays the island and the palace into {@code chunk}. */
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
                    if (com.marco.otherside.worldgen.Connections.needsUpdate(s)) {
                        chunk.markPosForPostprocessing(pos); // (1.73.0: bars, panes and walls joined too)
                    }
                }
            }
        }
    }

    /** Kept for tests: the block the plan puts at a place (null: air). */
    public static BlockState at(BlockPos pos) {
        return column(pos.getX(), pos.getZ(), pos.getY(), pos.getY())[0];
    }
}
