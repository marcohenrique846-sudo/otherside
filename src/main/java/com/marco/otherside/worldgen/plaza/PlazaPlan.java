package com.marco.otherside.worldgen.plaza;

import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * The Fountain Plaza (1.68.0; made much bigger in 1.69.0): an island alone in the sky, the same in every world, a round market
 * square in the middle of a wooded park. Built as the construction notes ask: a plan of circles and rectangles (the square's
 * rings, the fountain's basin and three bowls, six stalls round it, a round bell tower at the north, tallest of all); the
 * square's stone in rings with one block in nine of another; stalls framed by posts with striped awnings stepping up to the
 * back; lamps, benches, flower beds.
 * <ul>
 * <li>The giant fountain (in the middle): a basin of radius 15 two deep, with lily pads and eight spouts round it, and three
 * bowls on pillars (radius 8 at 5, 5 at 10, 3 at 14) each spilling from four gaps into the one below, under a spire of gold
 * and light.</li>
 * <li>The stalls ({@link #STALLS}): their counters face the fountain, a shopkeeper ({@link PlazaMerchantEntity}) behind each.</li>
 * <li>Mit floats by the fountain on the south side ({@link #MIT}), where the path from the arrival comes in.</li>
 * <li>The park: low rolling hills full of trees (oak, birch, cherry and great dark oaks), bushes and flowers; four lit paths
 * leave the square: south to the arrival, north to the bell tower, east and west to round lookouts near the island's edge.</li>
 * <li>1.76.0: the great lake ({@link PlazaLake}) filling the north-east quarter, with the castle there on an islet.</li>
 * <li>1.91.0: a mossy boulder west of the square hides the way down to the older Mit's grotto ({@link PlazaNook}).</li>
 * <li>1.77.0: the old well at the south-west and the mage's room under the lake ({@link PlazaWizard}).</li>
 * </ul>
 */
public final class PlazaPlan {

    /** The ground's height (the square's floor). */
    public static final int G = 100;
    /** 1.72.0: the island much bigger (inside a castle, {@link PlazaCastle}), with the great castles' islands round it. */
    public static final int REACH = 560; // (1.83.0: the city to the south; 1.84.0: far larger)
    public static final int MIN_Y = G - 100;
    public static final int MAX_Y = G + 76;
    /** The square's radius (its border ring). */
    public static final int SQUARE_R = 34;
    /** The fountain's basin's radius. */
    public static final double BASIN_R = 15.5D;
    /** Where the Star Atlas brings one: the end of the south path, facing the fountain (north). */
    public static final BlockPos ARRIVAL = new BlockPos(0, G + 1, 70);
    /** Where Mit floats: by the fountain, on the side of the path. */
    public static final BlockPos MIT = new BlockPos(3, G + 1, 19);
    /** The bell tower's middle. */
    public static final int TOWER_X = 0;
    public static final int TOWER_Z = -46;
    /** The lookouts at the end of the east and west paths (x = +-LOOKOUT). */
    public static final int LOOKOUT = 72;

    /** A stall: its counter's middle (x, z), the way to its back (dx, dz: away from the fountain) and what it sells. */
    public record Stall(int x, int z, int dx, int dz, PlazaMerchantEntity.Shop shop) {
        /** Along the counter (the way to the right of one facing the stall's back). */
        int tx() {
            return -this.dz;
        }

        int tz() {
            return this.dx;
        }

        /** Where the shopkeeper stands: right behind the counter (1.77.0: it stood a block further back). */
        public BlockPos keeper() {
            return new BlockPos(this.x + this.dx, G + 1, this.z + this.dz);
        }

        /** Where a customer stands, before the counter. */
        public BlockPos front() {
            return new BlockPos(this.x - this.dx, G + 1, this.z - this.dz);
        }
    }

    // (a stall's keeper stands right behind its counter: see Stall.keeper)
    public static final Stall[] STALLS = {
            new Stall(26, -11, 1, 0, PlazaMerchantEntity.Shop.WEAPONS),
            new Stall(26, 11, 1, 0, PlazaMerchantEntity.Shop.FOOD),
            new Stall(-26, -11, -1, 0, PlazaMerchantEntity.Shop.MAGIC),
            new Stall(-26, 11, -1, 0, PlazaMerchantEntity.Shop.APOTHECARY),
            new Stall(11, -26, 0, -1, PlazaMerchantEntity.Shop.EXPLORER),
            new Stall(-11, -26, 0, -1, PlazaMerchantEntity.Shop.TECH),
    };

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState QUARTZ_BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState CHISELED_QUARTZ = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
    private static final BlockState QUARTZ_PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState QUARTZ_SLAB = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
    private static final BlockState QUARTZ_SLAB_TOP = QUARTZ_SLAB.setValue(SlabBlock.TYPE, SlabType.TOP);
    private static final BlockState PRISMARINE = Blocks.PRISMARINE_BRICKS.defaultBlockState();
    private static final BlockState DARK_PRISMARINE = Blocks.DARK_PRISMARINE.defaultBlockState();
    private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState END_ROD = Blocks.END_ROD.defaultBlockState();
    private static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState MOSSY_BRICKS = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED_BRICKS = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState CHISELED_BRICKS = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final BlockState SMOOTH_STONE = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState P_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState P_DIORITE = Blocks.POLISHED_DIORITE.defaultBlockState();
    private static final BlockState BRICK_WALL = Blocks.STONE_BRICK_WALL.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState POST = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState BARREL = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
    private static final BlockState WHITE_WOOL = Blocks.WHITE_WOOL.defaultBlockState();
    private static final BlockState DEEPSLATE_TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    /** The trees' kinds: their log and leaves (0 oak, 1 cherry, 2 birch, 3 great dark oak). */
    private static final BlockState[] LOGS = {Blocks.OAK_LOG.defaultBlockState(), Blocks.CHERRY_LOG.defaultBlockState(),
            Blocks.BIRCH_LOG.defaultBlockState(), Blocks.DARK_OAK_LOG.defaultBlockState()};
    private static final BlockState[] LEAVES = {leaves(Blocks.OAK_LEAVES), leaves(Blocks.CHERRY_LEAVES), leaves(Blocks.BIRCH_LEAVES),
            leaves(Blocks.DARK_OAK_LEAVES)};
    /** The island's rock, bottom to top. */
    private static final BlockState[] ROCK = {Blocks.DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(),
            Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), Blocks.GRANITE.defaultBlockState()};
    private static final BlockState[] FLOWERS = {Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(),
            Blocks.CORNFLOWER.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(),
            Blocks.ORANGE_TULIP.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState(),
            Blocks.LILY_OF_THE_VALLEY.defaultBlockState()};
    /** The trees standing on the square itself, in grass planters (x, z): cherries. */
    private static final int[][] SQUARE_TREES = {{19, 20}, {-19, 20}, {-20, -19}};
    /** 1.77.0: how wide each side of the diagonal the way from the lake's bridge crosses the square is kept clear. */
    private static final int LAKE_WAY = 5;
    /** The size of the cells of the park's trees (one tree at most in each, placed somewhere inside it). */
    private static final int CELL = 7;

    private PlazaPlan() {
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Noise
    // ---------------------------------------------------------------------------------------------------------------------

    private static long hash(int x, int y, int z) {
        long h = 0x51A2AL ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** 0..1, fixed for a block. */
    static double unit(int x, int y, int z) {
        return (hash(x, y, z) >>> 11) * 0x1.0p-53;
    }

    private static double patch(int x, int y, int z) {
        return unit(x >> 2, y >> 2, z >> 2) * 0.7D + unit(x, y, z) * 0.3D;
    }

    private static double smooth(double a, double b, double v) {
        double t = Mth.clamp((v - a) / (b - a), 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }

    /** Smooth value noise 0..1 over cells of {@code size}. */
    private static double valueNoise(int x, int z, int size, int salt) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = (x - cx * size) / (double) size;
        double fz = (z - cz * size) / (double) size;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fz = fz * fz * (3.0D - 2.0D * fz);
        double a = unit(cx, salt, cz);
        double b = unit(cx + 1, salt, cz);
        double c = unit(cx, salt, cz + 1);
        double d = unit(cx + 1, salt, cz + 1);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static double r(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The island
    // ---------------------------------------------------------------------------------------------------------------------

    private static double edge(int x, int z) {
        double a = Math.atan2(z, x);
        return 180.0D + 9.0D * Math.sin(3.0D * a + 2.0D) + 5.0D * Math.sin(5.0D * a + 1.0D) + 3.0D * Math.sin(11.0D * a);
    }

    /** Where the south path ends: through the gate and onto a landing outside it. */
    public static final int GATE_PATH_END = PlazaCastle.GATE_Z + 8;

    /** How far (x, z) is from the middle line of the nearest path (large where there is none). */
    private static int pathDistance(int x, int z) {
        int d = Integer.MAX_VALUE;
        if (z >= TOWER_Z && z <= GATE_PATH_END) {
            d = Math.abs(x);
        }
        if (Math.abs(x) <= LOOKOUT) {
            d = Math.min(d, Math.abs(z));
        }
        return d;
    }

    /** The grass's height at (x, z), or MIN_VALUE where there is no island. */
    public static int top(int x, int z) {
        double r = r(x, z);
        double e = edge(x, z);
        if (r > e) {
            return PlazaCastle.islandTop(x, z); // (1.72.0) the great castles' islands
        }
        // low rolling hills in the park, flat on the square, by the paths, round the tower and the lookouts, and at the edge
        double hill = Math.pow(valueNoise(x, z, 22, 31), 1.4D) * 6.0D + valueNoise(x, z, 9, 32) * 1.5D;
        double w = smooth(SQUARE_R + 4.0D, SQUARE_R + 14.0D, r)
                * smooth(4.0D, 14.0D, pathDistance(x, z))
                * smooth(8.0D, 15.0D, r(x - TOWER_X, z - TOWER_Z))
                * smooth(8.0D, 14.0D, Math.min(r(x - LOOKOUT, z), r(x + LOOKOUT, z)))
                * smooth(8.0D, 13.0D, r(x - ARRIVAL.getX(), z - ARRIVAL.getZ()))
                * smooth(2.0D, 12.0D, PlazaCastle.clearance(x, z))
                * smooth(2.0D, 12.0D, PlazaLake.clearance(x, z))
                * smooth(1.0D, 7.0D, PlazaLake.pierClearance(x, z))
                * smooth(5.0D, 12.0D, r(x - PlazaWizard.WELL_X, z - PlazaWizard.WELL_Z))
                * smooth(6.5D, 13.0D, r(x - PlazaNook.ROCK_X, z - PlazaNook.ROCK_Z))
                * (1.0D - smooth(e - 14.0D, e - 3.0D, r));
        int drop = r > e - 3.0D ? (int) Math.round((r - (e - 3.0D)) * 0.8D) : 0;
        return G + (int) Math.round(hill * w) - drop;
    }

    private static int bottom(int x, int z) {
        double r = r(x, z);
        if (r > edge(x, z)) {
            return PlazaCastle.islandBottom(x, z);
        }
        double k = Math.max(0.0D, 1.0D - r / edge(x, z));
        double ragged = (unit(x >> 2, 0, z >> 2) - 0.5D) * 8.0D + (unit(x, 1, z) - 0.5D) * 2.0D;
        return (int) Math.round(G - 3 - Math.pow(k, 0.6D) * 92.0D + ragged);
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

    /** What grows on the grass at (x, z): flowers in patches, grass, ferns, now and then an azalea bush. */
    private static BlockState plant(int x, int z) {
        double u = unit(x, 7, z);
        double meadow = valueNoise(x, z, 11, 33); // flowers grow in drifts
        if (u < 0.015D) {
            return unit(x, 10, z) < 0.4D ? Blocks.FLOWERING_AZALEA.defaultBlockState() : Blocks.AZALEA.defaultBlockState();
        }
        if (u < 0.015D + meadow * 0.12D) {
            // a drift keeps to two or three kinds
            int kind = (int) (valueNoise(x, z, 13, 34) * FLOWERS.length * 0.999D);
            int k = unit(x, 8, z) < 0.6D ? kind : (kind + 1 + (int) (unit(x, 9, z) * 2)) % FLOWERS.length;
            return FLOWERS[k];
        }
        if (u < 0.30D) {
            return Blocks.SHORT_GRASS.defaultBlockState();
        }
        return u < 0.34D ? Blocks.FERN.defaultBlockState() : null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The square
    // ---------------------------------------------------------------------------------------------------------------------

    /**
     * What the square, the fountain, the stalls, the tower, the paths and the trees put at a block: a block, AIR for an
     * opening, or null where they leave the island as it is.
     */
    static BlockState build(int x, int y, int z) {
        return build(x, y, z, treesNear(x, z));
    }

    private static BlockState build(int x, int y, int z, List<Tree> trees) {
        BlockState city = PlazaCity.at(x, y, z); // (1.83.0: the retro-future city and its bridge)
        if (city != null) {
            return city;
        }
        int h = y - G;
        BlockState s;
        if ((s = PlazaWizard.at(x, y, z)) != null) {
            return s;
        }
        if ((s = PlazaNook.at(x, y, z)) != null) {
            return s;
        }
        if ((s = PlazaCastle.at(x, y, z)) != null) {
            return s;
        }
        if ((s = tower(x, h, z)) != null) {
            return s;
        }
        if ((s = fountain(x, h, z)) != null) {
            return s;
        }
        for (Stall st : STALLS) {
            if ((s = stall(st, x, h, z)) != null) {
                return s;
            }
        }
        if ((s = square(x, h, z)) != null) {
            return s;
        }
        if ((s = lookout(x, h, z)) != null) {
            return s;
        }
        if ((s = paths(x, h, z)) != null) {
            return s;
        }
        if ((s = PlazaLake.at(x, y, z)) != null) {
            return s;
        }
        return trees(trees, x, y, z);
    }

    /** The floor of the square, the lamps, the benches, the flower beds and the cherry trees in their planters. */
    private static BlockState square(int x, int h, int z) {
        double r = r(x, z);
        if (r > SQUARE_R + 0.5D) {
            return null;
        }
        if (h == 0) {
            if (r > SQUARE_R - 0.5D) {
                return CHISELED_BRICKS; // the border
            }
            for (int[] t : SQUARE_TREES) {
                double d = r(x - t[0], z - t[1]);
                if (d <= 2.5D) {
                    return d <= 1.5D ? GRASS : CHISELED_BRICKS; // a planter with a stone kerb
                }
            }
            if (bed(x, z)) {
                return GRASS;
            }
            if (r <= BASIN_R + 2.5D) {
                return unit(x, 5, z) < 1.0D / 9.0D ? P_ANDESITE : P_DIORITE; // a pale ring round the fountain
            }
            // rings: bricks and smooth stone, and eight spokes of diorite from the fountain
            double a = Math.atan2(z, x);
            double spoke = Math.abs(Math.toDegrees(a) % 45.0D);
            double half = Math.toDegrees(0.6D / r);
            if (spoke < half || spoke > 45.0D - half) {
                return P_DIORITE;
            }
            int ring = (int) Math.floor((r - BASIN_R) / 3.0D);
            return (ring & 1) == 0 ? brick(x, h, z) : SMOOTH_STONE;
        }
        if (h < 0 && h >= -2) {
            return STONE_BRICKS;
        }
        if (h > 0 && h <= 12) {
            // lamps round the border, not where the paths come in
            if (lamp(x, z)) {
                return h <= 2 ? BRICK_WALL : h == 3 ? LANTERN : AIR;
            }
            BlockState b = bench(x, h, z);
            if (b != null) {
                return b;
            }
            if (h == 1 && bed(x, z)) {
                double u = unit(x, 9, z);
                return u < 0.4D ? Blocks.ROSE_BUSH.defaultBlockState() : u < 0.75D ? Blocks.FLOWERING_AZALEA.defaultBlockState()
                        : Blocks.PEONY.defaultBlockState();
            }
            if (h == 2 && bed(x, z)) {
                double u = unit(x, 9, z);
                // the upper halves of the tall flowers
                if (u < 0.4D) {
                    return Blocks.ROSE_BUSH.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF,
                            net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                }
                if (u >= 0.75D) {
                    return Blocks.PEONY.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF,
                            net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                }
            }
            for (int[] t : SQUARE_TREES) {
                BlockState leaf = tree(new Tree(t[0], t[1], G, 1, 5, 4.0D, 2.2D), x, G + h, z);
                if (leaf != null) {
                    return leaf;
                }
            }
            return AIR;
        }
        return null;
    }

    private static BlockState brick(int x, int h, int z) {
        double u = unit(x, h + 3, z);
        return u < 1.0D / 18.0D ? MOSSY_BRICKS : u < 2.0D / 18.0D ? CRACKED_BRICKS : STONE_BRICKS;
    }

    private static boolean lamp(int x, int z) {
        for (int k = 0; k < 24; k++) {
            double a = Math.toRadians(k * 15.0D + 7.5D);
            int lx = (int) Math.round(Math.cos(a) * (SQUARE_R - 1.5D));
            int lz = (int) Math.round(Math.sin(a) * (SQUARE_R - 1.5D));
            if (lx == x && lz == z && Math.abs(lx) > 5 && Math.abs(lz) > 5) {
                return true;
            }
        }
        return false;
    }

    /** Benches of stairs round the fountain on its four diagonals, their backs away from it. */
    private static BlockState bench(int x, int h, int z) {
        if (h != 1) {
            return null;
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int cx = sx * 14;
                int cz = sz * 14;
                if (z == cz && Math.abs(x - cx) <= 1 && !(sx > 0 && sz < 0)) { // (none across the way to the lake)
                    return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, sz > 0 ? Direction.SOUTH : Direction.NORTH);
                }
            }
        }
        return null;
    }

    /** Flower beds along the border, in the arcs between the stalls and the paths. */
    private static boolean bed(int x, int z) {
        double r = r(x, z);
        if (r < SQUARE_R - 4.5D || r > SQUARE_R - 2.5D || Math.abs(x) <= 6 || Math.abs(z) <= 6
                || x > 0 && z < 0 && Math.abs(x + z) <= LAKE_WAY) { // (1.77.0: the way to the lake's bridge)
            return false;
        }
        for (Stall st : STALLS) {
            if (Math.abs(x - st.x()) <= 5 && Math.abs(z - st.z()) <= 5) {
                return false;
            }
        }
        return !lamp(x, z);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The paths and the lookouts
    // ---------------------------------------------------------------------------------------------------------------------

    /** The four paths out of the square: five wide, edged with andesite, lamps on both sides every eight blocks. */
    private static BlockState paths(int x, int h, int z) {
        if (r(x, z) <= SQUARE_R + 0.5D || h < -2 || h > 8) {
            return null;
        }
        int along;
        int across;
        if (Math.abs(x) <= 3 && z > 0 && z <= GATE_PATH_END) { // (1.73.0: through the gate and a landing beyond)
            along = z;
            across = x;
        } else if (Math.abs(x) <= 3 && z < 0 && z >= TOWER_Z + 4) {
            along = -z;
            across = x;
        } else if (Math.abs(z) <= 3 && Math.abs(x) <= LOOKOUT - 5) {
            along = Math.abs(x);
            across = z;
        } else {
            return null;
        }
        int at = Math.abs(across);
        if (at == 3) {
            // the verge: lamps every eight blocks, grass between
            if ((along & 7) == 4) {
                return h <= 0 ? null : h <= 2 ? BRICK_WALL : h == 3 ? LANTERN : null;
            }
            return null;
        }
        if (h == 0) {
            // the arrival: a ring of chiseled stone round a gold mark
            if (x == ARRIVAL.getX() && z == ARRIVAL.getZ()) {
                return GOLD;
            }
            if (r(x - ARRIVAL.getX(), z - ARRIVAL.getZ()) <= 1.5D) {
                return CHISELED_BRICKS;
            }
            return at == 2 ? P_ANDESITE : brick(x, h, z);
        }
        if (h < 0) {
            return STONE_BRICKS;
        }
        // kept clear to head height (the trees' crowns may reach over it above)
        return h <= 3 ? AIR : null;
    }

    /** A round lookout at the end of the east and west paths: a stone floor, a low wall, lamps and two benches. */
    private static BlockState lookout(int x, int h, int z) {
        int side = x > 0 ? 1 : -1;
        int lx = x - side * LOOKOUT;
        double r = r(lx, z);
        if (r > 6.5D || h < -2 || h > 8) {
            return null;
        }
        if (h < 0) {
            return STONE_BRICKS;
        }
        boolean entry = Math.abs(z) <= 2 && lx * side < 0; // where the path comes in
        if (h == 0) {
            return r > 5.5D ? CHISELED_BRICKS : r < 1.5D ? CHISELED_QUARTZ : (((int) Math.floor(r)) & 1) == 0 ? P_DIORITE : brick(x, h, z);
        }
        if (r > 5.5D) {
            if (entry) {
                return AIR;
            }
            boolean post = Math.abs(lx) == Math.abs(z) && Math.abs(lx) >= 4;
            if (post) {
                return h <= 2 ? BRICK_WALL : h == 3 ? LANTERN : AIR;
            }
            return h == 1 ? BRICK_WALL : AIR;
        }
        // two benches facing out over the edge
        if (h == 1 && lx * side == 3 && Math.abs(z) >= 2 && Math.abs(z) <= 3) {
            return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST);
        }
        return AIR;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The fountain
    // ---------------------------------------------------------------------------------------------------------------------

    /** The eight spouts round the basin (between the falls from the first bowl). */
    private static boolean spout(int x, int z) {
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(k * 45.0D + 22.5D);
            if (x == (int) Math.round(Math.cos(a) * 12.0D) && z == (int) Math.round(Math.sin(a) * 12.0D)) {
                return true;
            }
        }
        return false;
    }

    /** A rim with gaps on the four ways (whole blocks: a slab would take the water in and spill all round). */
    private static BlockState rim(int x, int h, int z) {
        return x == 0 || z == 0 ? WATER : (unit(x, h, z) < 1.0D / 9.0D ? CHISELED_QUARTZ : QUARTZ_BRICKS);
    }

    private static BlockState fountain(int x, int h, int z) {
        double r = r(x, z);
        if (r > BASIN_R + 0.5D || h < -3 || h > 21) {
            return null;
        }
        // the basin: two deep, a prismarine floor in rings, a broad rim of quartz with lamps on eight pillars
        if (h == -3) {
            return STONE_BRICKS;
        }
        if (h == -2) {
            return r <= 2.5D ? QUARTZ_PILLAR : ((int) Math.floor(r) % 3 == 0 ? DARK_PRISMARINE : PRISMARINE);
        }
        if (r > BASIN_R - 1.5D) {
            boolean post = false;
            for (int k = 0; k < 8; k++) {
                double a = Math.toRadians(k * 45.0D + 22.5D);
                post |= x == (int) Math.round(Math.cos(a) * (BASIN_R - 0.5D)) && z == (int) Math.round(Math.sin(a) * (BASIN_R - 0.5D));
            }
            if (h <= 0) {
                return unit(x, h, z) < 1.0D / 9.0D ? CHISELED_QUARTZ : QUARTZ_BRICKS;
            }
            if (post) {
                return h <= 2 ? QUARTZ_PILLAR : h == 3 ? SEA_LANTERN : AIR;
            }
            return h == 1 && r > BASIN_R - 0.5D ? QUARTZ_SLAB : AIR;
        }
        // the spouts: a short pillar with water welling from its top
        if (spout(x, z)) {
            return h <= 2 ? (h == 2 ? CHISELED_QUARTZ : QUARTZ_PILLAR) : h == 3 ? WATER : AIR;
        }
        if (h <= 0) {
            return r <= 2.5D ? QUARTZ_PILLAR : WATER;
        }
        if (h == 1 && r > 9.5D && r < 13.5D && x != 0 && z != 0 && unit(x, 12, z) < 0.07D) {
            boolean nearSpout = false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    nearSpout |= spout(x + dx, z + dz);
                }
            }
            if (!nearSpout) {
                return Blocks.LILY_PAD.defaultBlockState();
            }
        }
        // the first bowl (radius 8.5 at 5) on a pillar
        if (h >= 1 && h <= 4) {
            if (r <= 2.5D) {
                return QUARTZ_PILLAR;
            }
            if (h == 4 && r <= 5.0D) {
                return QUARTZ_SLAB_TOP;
            }
            return AIR;
        }
        if (h == 5) {
            return r <= 8.5D ? (r > 7.5D ? QUARTZ_BRICKS : QUARTZ) : AIR;
        }
        if (h == 6) {
            if (r <= 1.5D) {
                return QUARTZ_PILLAR;
            }
            return r <= 7.5D ? WATER : r <= 8.5D ? rim(x, h, z) : AIR;
        }
        // the second bowl (radius 5.5 at 10)
        if (h >= 7 && h <= 9) {
            return r <= 1.5D ? QUARTZ_PILLAR : (h == 9 && r <= 3.0D ? QUARTZ_SLAB_TOP : AIR);
        }
        if (h == 10) {
            return r <= 5.5D ? (r > 4.5D ? QUARTZ_BRICKS : QUARTZ) : AIR;
        }
        if (h == 11) {
            if (r <= 1.0D) {
                return QUARTZ_PILLAR;
            }
            return r <= 4.5D ? WATER : r <= 5.5D ? rim(x, h, z) : AIR;
        }
        // the third bowl (radius 3 at 14)
        if (h >= 12 && h <= 13) {
            return r <= 1.0D ? QUARTZ_PILLAR : (h == 13 && r <= 1.5D ? QUARTZ_SLAB_TOP : AIR);
        }
        if (h == 14) {
            return r <= 3.0D ? (r > 2.0D ? QUARTZ_BRICKS : QUARTZ) : AIR;
        }
        if (h == 15) {
            if (r < 0.5D) {
                return CHISELED_QUARTZ;
            }
            return r <= 2.0D ? WATER : r <= 3.0D ? rim(x, h, z) : AIR;
        }
        // the spire: quartz, gold, a lantern of the sea, gold and a rod of light
        if (r < 0.5D) {
            return switch (h) {
                case 16 -> QUARTZ_PILLAR;
                case 17 -> GOLD;
                case 18 -> SEA_LANTERN;
                case 19 -> GOLD;
                case 20 -> END_ROD;
                default -> AIR;
            };
        }
        return AIR;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The stalls
    // ---------------------------------------------------------------------------------------------------------------------

    /** The stall's local place of (x, z): d toward its back (0 the counter), t along the counter. Null when outside. */
    private static BlockState stall(Stall s, int x, int h, int z) {
        int ox = x - s.x;
        int oz = z - s.z;
        int d = ox * s.dx + oz * s.dz;
        int t = ox * s.tx() + oz * s.tz();
        if (d < -1 || d > 3 || Math.abs(t) > 3 || h < 0 || h > 7) {
            return null;
        }
        int at = Math.abs(t);
        BlockState wool = wool(s.shop());
        Direction out = Direction.fromDelta(-s.dx, 0, -s.dz); // toward the fountain
        // the awning: striped, stepping up from the front to the back
        int roof = d <= -1 ? 4 : d <= 1 ? 5 : 6;
        if (h == roof) {
            return (t & 1) == 0 ? wool : WHITE_WOOL;
        }
        if (h > roof) {
            return AIR;
        }
        if (d == -1) {
            return h == 0 ? null : AIR; // the space before the counter stays open
        }
        if (h == 0) {
            return PLANKS;
        }
        // posts at the four corners
        if (at == 3 && (d == 0 || d == 3)) {
            return POST;
        }
        // the counter, with a cloth of the stall's colour and the trade's workstation at one end
        if (d == 0) {
            if (h == 1) {
                return at == 2 ? workstation(s.shop(), out) : at <= 1 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : AIR;
            }
            if (h == 2 && at <= 1) {
                return carpet(s.shop());
            }
            return AIR;
        }
        // the sides: a low fence
        if (at == 3) {
            return h == 1 ? FENCE : AIR;
        }
        // the back: barrels and shelves, a window over them
        if (d == 3) {
            if (h == 1) {
                return (t & 1) == 0 ? BARREL : PLANKS;
            }
            if (h == 2) {
                return at == 0 ? Blocks.SPRUCE_TRAPDOOR.defaultBlockState() : shelf(s.shop(), t);
            }
            if (h == 3) {
                return at <= 1 ? Blocks.GLASS_PANE.defaultBlockState() : PLANKS;
            }
            return PLANKS;
        }
        // inside: a lantern under the roof
        if (d == 1 && t == 0 && h == 4) {
            return HANGING_LANTERN;
        }
        return AIR;
    }

    private static BlockState shelf(PlazaMerchantEntity.Shop shop, int t) {
        return switch (shop) {
            case MAGIC -> Blocks.BOOKSHELF.defaultBlockState();
            case FOOD -> (t & 1) == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.PUMPKIN.defaultBlockState();
            case APOTHECARY -> Blocks.DECORATED_POT.defaultBlockState();
            case EXPLORER -> Blocks.CHISELED_BOOKSHELF.defaultBlockState();
            case TECH -> Blocks.COPPER_GRATE.defaultBlockState();
            default -> Blocks.CHEST.defaultBlockState();
        };
    }

    private static BlockState workstation(PlazaMerchantEntity.Shop shop, Direction out) {
        return switch (shop) {
            case WEAPONS -> Blocks.GRINDSTONE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out);
            case MAGIC -> Blocks.ENCHANTING_TABLE.defaultBlockState();
            case EXPLORER -> Blocks.CARTOGRAPHY_TABLE.defaultBlockState();
            case APOTHECARY -> Blocks.BREWING_STAND.defaultBlockState();
            case FOOD -> Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out);
            case TECH -> Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out);
            default -> Blocks.BARREL.defaultBlockState();
        };
    }

    private static BlockState wool(PlazaMerchantEntity.Shop shop) {
        return switch (shop) {
            case WEAPONS -> Blocks.RED_WOOL.defaultBlockState();
            case MAGIC -> Blocks.PURPLE_WOOL.defaultBlockState();
            case EXPLORER -> Blocks.BLUE_WOOL.defaultBlockState();
            case APOTHECARY -> Blocks.LIME_WOOL.defaultBlockState();
            case FOOD -> Blocks.ORANGE_WOOL.defaultBlockState();
            case TECH -> Blocks.CYAN_WOOL.defaultBlockState();
            default -> Blocks.WHITE_WOOL.defaultBlockState();
        };
    }

    private static BlockState carpet(PlazaMerchantEntity.Shop shop) {
        return switch (shop) {
            case WEAPONS -> Blocks.RED_CARPET.defaultBlockState();
            case MAGIC -> Blocks.PURPLE_CARPET.defaultBlockState();
            case EXPLORER -> Blocks.BLUE_CARPET.defaultBlockState();
            case APOTHECARY -> Blocks.LIME_CARPET.defaultBlockState();
            case FOOD -> Blocks.ORANGE_CARPET.defaultBlockState();
            case TECH -> Blocks.CYAN_CARPET.defaultBlockState();
            default -> Blocks.WHITE_CARPET.defaultBlockState();
        };
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The bell tower
    // ---------------------------------------------------------------------------------------------------------------------

    /** A round tower north of the square, its walls dark and mossy at the foot and clean above; a bell in its open top. */
    private static BlockState tower(int x, int h, int z) {
        int dx = x - TOWER_X;
        int dz = z - TOWER_Z;
        double r = r(dx, dz);
        if (r > 6.5D || h < -3 || h > 32) {
            return null;
        }
        // the roof: a cone of deepslate tiles, a gold point and a rod
        if (h >= 23) {
            double cone = 5.6D - (h - 23) * 0.75D;
            if (r <= cone) {
                return h >= 29 ? GOLD : DEEPSLATE_TILES;
            }
            if (h == 30 && r < 0.5D) {
                return Blocks.LIGHTNING_ROD.defaultBlockState();
            }
            return AIR;
        }
        if (r > 4.5D) {
            // a plinth round the foot, two steps
            if (h <= 0) {
                return CHISELED_BRICKS;
            }
            if (h == 1 && r <= 5.5D) {
                return Blocks.STONE_BRICK_SLAB.defaultBlockState();
            }
            return h <= 1 ? null : AIR;
        }
        if (h <= 0) {
            return h == 0 ? SMOOTH_STONE : STONE_BRICKS;
        }
        boolean wall = r > 3.5D;
        if (!wall) {
            // inside: hollow, with floors under the windows and the bell, the bell hanging from the roof
            if (h == 15) {
                return SMOOTH_STONE;
            }
            if (h == 22) {
                return r < 0.5D ? null : SMOOTH_STONE;
            }
            if (h == 21 && r < 0.5D) {
                return Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                        .setValue(BellBlock.FACING, Direction.SOUTH);
            }
            return AIR;
        }
        // the door (south, toward the square), windows 1 x 2, and the belfry's arches on the four ways
        if (dz > 0 && dx == 0 && h >= 1 && h <= 3) {
            return AIR;
        }
        boolean axis = dx == 0 || dz == 0;
        if (axis && h >= 17 && h <= 20) {
            return AIR;
        }
        if (axis && (h == 7 || h == 8 || h == 12 || h == 13) && !(dz > 0 && dx == 0 && h <= 8)) {
            return Blocks.GLASS_PANE.defaultBlockState();
        }
        if (h == 15 || h == 16 || h == 22) {
            return CHISELED_BRICKS; // bands where the floors are
        }
        // mossy and cracked at the foot, clean bricks above
        double u = unit(x, h, z);
        double dirt = Mth.clamp(1.0D - h / 9.0D + (patch(x, h, z) - 0.5D) * 0.5D, 0.0D, 1.0D);
        if (u < dirt * 0.45D) {
            return u < dirt * 0.25D ? MOSSY_BRICKS : CRACKED_BRICKS;
        }
        return STONE_BRICKS;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Trees
    // ---------------------------------------------------------------------------------------------------------------------

    /**
     * A tree: its trunk at (x, z) standing on the grass at {@code base}, its kind (0 oak, 1 cherry, 2 birch, 3 great dark oak
     * with a trunk two by two), the trunk's height, and its crown's half-width and half-height.
     */
    record Tree(int x, int z, int base, int kind, int trunk, double width, double height) {
    }

    /** The park's tree in a cell, or null (none there: the square, a path, the tower, a lookout, the arrival, the edge). */
    private static Tree parkTree(int cx, int cz) {
        if (unit(cx, 20, cz) < 0.12D) {
            return null; // a glade
        }
        int x = cx * CELL + 1 + (int) (unit(cx, 21, cz) * (CELL - 2));
        int z = cz * CELL + 1 + (int) (unit(cx, 22, cz) * (CELL - 2));
        double r = r(x, z);
        if (r < SQUARE_R + 5.0D || r > edge(x, z) - 6.0D || pathDistance(x, z) < 7
                || r(x - TOWER_X, z - TOWER_Z) < 11.0D || Math.min(r(x - LOOKOUT, z), r(x + LOOKOUT, z)) < 10.0D
                || r(x - ARRIVAL.getX(), z - ARRIVAL.getZ()) < 9.0D || PlazaCastle.clearance(x, z) < 5.0D
                || PlazaLake.clearance(x, z) < 6.0D || PlazaLake.pierClearance(x, z) < 5.0D
                || Math.abs(x + z) <= 9 && x > 0 && x < 50
                || r(x - PlazaNook.ROCK_X, z - PlazaNook.ROCK_Z) < 9.0D
                || r(x - PlazaWizard.WELL_X, z - PlazaWizard.WELL_Z) < 10.0D) {
            return null;
        }
        int base = top(x, z);
        if (base == Integer.MIN_VALUE) {
            return null;
        }
        double u = unit(cx, 23, cz);
        double size = unit(cx, 24, cz);
        if (u < 0.36D) {
            return new Tree(x, z, base, 0, 5 + (int) (size * 2.5D), 3.0D + size * 1.2D, 2.4D + size * 0.6D);
        }
        if (u < 0.62D) {
            return new Tree(x, z, base, 1, 4 + (int) (size * 2.0D), 3.6D + size * 1.0D, 2.0D + size * 0.5D);
        }
        if (u < 0.84D) {
            return new Tree(x, z, base, 2, 6 + (int) (size * 2.5D), 2.2D + size * 0.5D, 3.0D + size * 0.8D);
        }
        return new Tree(x, z, base, 3, 7 + (int) (size * 3.0D), 5.0D + size * 1.5D, 3.0D + size * 0.6D);
    }

    /** The trees whose trunk or crown may reach the column (x, z). */
    private static List<Tree> treesNear(int x, int z) {
        List<Tree> out = new ArrayList<>(4);
        int cx = Math.floorDiv(x, CELL);
        int cz = Math.floorDiv(z, CELL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                Tree t = parkTree(cx + i, cz + j);
                if (t != null && Math.abs(x - t.x()) <= 8 && Math.abs(z - t.z()) <= 8) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    /** A tree's block at (x, y, z), or null. */
    private static BlockState tree(Tree t, int x, int y, int z) {
        int h = y - t.base();
        boolean big = t.kind() == 3;
        int dx = x - t.x();
        int dz = z - t.z();
        boolean inTrunk = big ? (dx == 0 || dx == 1) && (dz == 0 || dz == 1) : dx == 0 && dz == 0;
        if (inTrunk && h >= 1 && h <= t.trunk()) {
            return LOGS[t.kind()];
        }
        // a great tree's roots spread over the ground round its foot
        if (big && h == 1 && !inTrunk && Math.abs(dx - 0.5D) + Math.abs(dz - 0.5D) <= 2.0D && (dx == 0 || dx == 1 || dz == 0 || dz == 1)
                && unit(x, 25, z) < 0.6D) {
            return LOGS[3].setValue(RotatedPillarBlock.AXIS, Math.abs(dx - 0.5D) > Math.abs(dz - 0.5D) ? Direction.Axis.X : Direction.Axis.Z);
        }
        double mid = big ? 0.5D : 0.0D;
        double centre = t.trunk() + (t.kind() == 2 ? 0.0D : t.kind() == 1 ? 0.8D : 1.2D);
        double lx = (dx - mid) / t.width();
        double ly = (h - centre) / t.height();
        double lz = (dz - mid) / t.width();
        // cherries and great oaks have flat-bottomed, wide crowns; birches tall narrow ones
        if (ly < 0.0D && (t.kind() == 1 || t.kind() == 3)) {
            ly *= 1.6D;
        }
        double d = lx * lx + ly * ly + lz * lz;
        if (h >= t.trunk() - 2 && d < 1.0D && (d < 0.6D || unit(x, y, z) > 0.32D)) {
            return LEAVES[t.kind()];
        }
        return null;
    }

    private static BlockState trees(List<Tree> trees, int x, int y, int z) {
        for (Tree t : trees) {
            BlockState s = tree(t, x, y, z);
            if (s != null) {
                return s;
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
        if (PlazaCity.covers(x, z)) {
            // (1.84.0) the city's deck: nothing of the island there, and towers far taller than anything on it
            int from = Math.max(minY, G - PlazaCity.DEPTH);
            for (int y = from; y <= Math.min(maxY, G + PlazaCity.HEIGHT); y++) {
                BlockState s = PlazaCity.at(x, y, z);
                out[y - minY] = s == AIR ? null : s;
            }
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

    /** Lays the island and the square into {@code chunk}. */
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
                    if (s.is(Blocks.CHEST)) {
                        loot(chunk, x, y, z); // (1.77.0: the well's and the mage's chests)
                    }
                    if (com.marco.otherside.worldgen.Connections.needsUpdate(s)) {
                        chunk.markPosForPostprocessing(pos); // (1.73.0: bars, panes and walls joined too)
                    }
                }
            }
        }
    }

    /** Puts the loot of one of the plan's chests ({@link PlazaWizard#lootAt}) in the block entity it will get. */
    private static void loot(ChunkAccess chunk, int x, int y, int z) {
        var table = PlazaWizard.lootAt(x, y, z);
        if (table != null) {
            chest(chunk, x, y, z, table);
        }
    }

    /** Gives the chest at (x, y, z) of a chunk being made its loot. */
    public static void chest(ChunkAccess chunk, int x, int y, int z, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> table) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("id", "minecraft:chest");
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        tag.putString("LootTable", table.location().toString());
        chunk.setBlockEntityNbt(tag);
    }

    /** Kept for tests: the block the plan puts at a place (null: air). */
    public static BlockState at(BlockPos pos) {
        return column(pos.getX(), pos.getZ(), pos.getY(), pos.getY())[0];
    }

    /** Kept for tests: how many park trees stand on the island. */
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
}
