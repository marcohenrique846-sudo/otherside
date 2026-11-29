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
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Fountain Plaza (1.68.0): an island alone in the sky with a round market square, the same in every world. Built as the
 * construction notes ask: a plan of circles and rectangles (the square's rings, the fountain's three bowls, six stalls round
 * it, a round bell tower at the north, tallest of all at 21); the square's stone in rings with one block in nine of another;
 * stalls framed by posts with striped awnings stepping up to the back; lamps, benches, flower beds and trees.
 * <ul>
 * <li>The giant fountain (in the middle): a basin of radius 10, a bowl of 5 on a pillar at 4, one of 3 at 8, and a spire of
 * light at the top; the bowls spill from four gaps into the one below.</li>
 * <li>The stalls ({@link #STALLS}): their counters face the fountain, a shopkeeper ({@link PlazaMerchantEntity}) behind each.</li>
 * <li>Mit stands by the fountain on the south side ({@link #MIT}), where the path from the arrival comes in.</li>
 * </ul>
 */
public final class PlazaPlan {

    /** The ground's height (the square's floor). */
    public static final int G = 100;
    public static final int REACH = 62;
    public static final int MIN_Y = G - 54;
    public static final int MAX_Y = G + 24;
    /** The square's radius (its border ring). */
    public static final int SQUARE_R = 23;
    /** The fountain's basin's radius. */
    public static final double BASIN_R = 10.5D;
    /** Where the Star Atlas brings one: the end of the path, facing the fountain (north). */
    public static final BlockPos ARRIVAL = new BlockPos(0, G + 1, 40);
    /** Where Mit stands: by the fountain, on the side of the path. */
    public static final BlockPos MIT = new BlockPos(2, G + 1, 13);
    /** The bell tower's middle. */
    public static final int TOWER_X = 0;
    public static final int TOWER_Z = -24;

    /** A stall: its counter's middle (x, z), the way to its back (dx, dz: away from the fountain) and what it sells. */
    public record Stall(int x, int z, int dx, int dz, PlazaMerchantEntity.Shop shop) {
        /** Along the counter (the way to the right of one facing the stall's back). */
        int tx() {
            return -this.dz;
        }

        int tz() {
            return this.dx;
        }

        /** Where the shopkeeper stands, behind the counter. */
        public BlockPos keeper() {
            return new BlockPos(this.x + this.dx * 2, G + 1, this.z + this.dz * 2);
        }

        /** Where a customer stands, before the counter. */
        public BlockPos front() {
            return new BlockPos(this.x - this.dx, G + 1, this.z - this.dz);
        }
    }

    public static final Stall[] STALLS = {
            new Stall(17, -8, 1, 0, PlazaMerchantEntity.Shop.WEAPONS),
            new Stall(17, 8, 1, 0, PlazaMerchantEntity.Shop.FOOD),
            new Stall(-17, -8, -1, 0, PlazaMerchantEntity.Shop.MAGIC),
            new Stall(-17, 8, -1, 0, PlazaMerchantEntity.Shop.APOTHECARY),
            new Stall(9, -17, 0, -1, PlazaMerchantEntity.Shop.EXPLORER),
            new Stall(-9, -17, 0, -1, PlazaMerchantEntity.Shop.TECH),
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
    private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState CHERRY_LOG = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState CHERRY_LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    /** The island's rock, bottom to top. */
    private static final BlockState[] ROCK = {Blocks.DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(),
            Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), Blocks.GRANITE.defaultBlockState()};
    private static final BlockState[] FLOWERS = {Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(),
            Blocks.CORNFLOWER.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(),
            Blocks.ORANGE_TULIP.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState()};
    /** Trees round the square (x, z, 0 oak / 1 cherry). */
    private static final int[][] TREES = {{-30, 14, 0}, {30, 16, 1}, {-34, -6, 1}, {34, -4, 0}, {-24, -28, 0}, {25, -27, 1},
            {-14, 32, 1}, {15, 31, 0}, {-34, 18, 0}, {33, 20, 0}, {-14, -34, 1}, {15, -35, 0}};

    private PlazaPlan() {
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

    // ---------------------------------------------------------------------------------------------------------------------
    // The island
    // ---------------------------------------------------------------------------------------------------------------------

    private static double edge(int x, int z) {
        double a = Math.atan2(z, x);
        return 50.0D + 4.0D * Math.sin(3.0D * a + 2.0D) + 2.5D * Math.sin(7.0D * a + 1.0D) + 1.5D * Math.sin(11.0D * a);
    }

    /** The grass's height at (x, z), or MIN_VALUE where there is no island. */
    public static int top(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        double e = edge(x, z);
        if (r > e) {
            return Integer.MIN_VALUE;
        }
        return G - (r > e - 3.0D ? (int) Math.round((r - (e - 3.0D)) * 0.8D) : 0);
    }

    private static int bottom(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        double k = Math.max(0.0D, 1.0D - r / edge(x, z));
        double ragged = (unit(x >> 2, 0, z >> 2) - 0.5D) * 6.0D + (unit(x, 1, z) - 0.5D) * 2.0D;
        return (int) Math.round(G - 3 - Math.pow(k, 0.6D) * 48.0D + ragged);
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

    private static BlockState plant(int x, int z) {
        double u = unit(x, 7, z);
        if (u < 0.05D) {
            return FLOWERS[(int) (unit(x, 8, z) * FLOWERS.length)];
        }
        return u < 0.14D ? Blocks.SHORT_GRASS.defaultBlockState() : null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The square
    // ---------------------------------------------------------------------------------------------------------------------

    /**
     * What the square, the fountain, the stalls, the tower and the trees put at a block: a block, AIR for an opening, or null
     * where they leave the island as it is.
     */
    static BlockState build(int x, int y, int z) {
        int h = y - G;
        BlockState s;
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
        return trees(x, h, z);
    }

    private static double r(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** The floor of the square and the path, the lamps, the benches and the flower beds. */
    private static BlockState square(int x, int h, int z) {
        double r = r(x, z);
        int ax = Math.abs(x);
        boolean path = ax <= 2 && z > 0 && z <= 41;
        if (r <= SQUARE_R + 0.5D || path) {
            if (h == 0) {
                if (path && r > SQUARE_R + 0.5D) {
                    if (z == 40 && ax <= 1) {
                        return ax == 0 ? GOLD : CHISELED_BRICKS;
                    }
                    return ax == 2 ? P_ANDESITE : brick(x, h, z);
                }
                if (r > SQUARE_R - 0.5D) {
                    return CHISELED_BRICKS; // the border
                }
                // rings: bricks and smooth stone, and eight spokes of diorite from the fountain
                double a = Math.atan2(z, x);
                double spoke = Math.abs(Math.toDegrees(a) % 45.0D);
                double half = Math.toDegrees(0.6D / r);
                if (r > BASIN_R + 1.5D && (spoke < half || spoke > 45.0D - half)) {
                    return P_DIORITE;
                }
                int ring = (int) Math.floor((r - BASIN_R) / 3.0D);
                return (ring & 1) == 0 ? brick(x, h, z) : SMOOTH_STONE;
            }
            if (h < 0 && h >= -2) {
                return STONE_BRICKS;
            }
            if (h > 0 && h <= 6) {
                // lamps round the border, not on the path
                if (lamp(x, z)) {
                    return h <= 2 ? BRICK_WALL : h == 3 ? LANTERN : AIR;
                }
                BlockState b = bench(x, h, z);
                if (b != null) {
                    return b;
                }
                // flower beds between the stalls, by the border
                if (h == 1 && bed(x, z)) {
                    return unit(x, 9, z) < 0.5D ? Blocks.ROSE_BUSH.defaultBlockState() : Blocks.FLOWERING_AZALEA.defaultBlockState();
                }
                return AIR;
            }
        }
        if (h == 0 && bed(x, z)) {
            return GRASS;
        }
        return null;
    }

    private static BlockState brick(int x, int h, int z) {
        double u = unit(x, h + 3, z);
        return u < 1.0D / 18.0D ? MOSSY_BRICKS : u < 2.0D / 18.0D ? CRACKED_BRICKS : STONE_BRICKS;
    }

    private static boolean lamp(int x, int z) {
        for (int k = 0; k < 16; k++) {
            double a = Math.toRadians(k * 22.5D + 11.25D);
            int lx = (int) Math.round(Math.cos(a) * (SQUARE_R - 1.5D));
            int lz = (int) Math.round(Math.sin(a) * (SQUARE_R - 1.5D));
            if (lx == x && lz == z && !(Math.abs(lx) <= 4 && lz > 0) && !(Math.abs(lx) <= 4 && lz < -15)) {
                return true;
            }
        }
        return false;
    }

    /** Benches of stairs round the fountain, their backs to the square (not where the paths come in). */
    private static BlockState bench(int x, int h, int z) {
        if (h != 1) {
            return null;
        }
        // on the four diagonals, three wide, at 13 from the middle
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int cx = sx * 9;
                int cz = sz * 9;
                // three stairs along x, their backs away from the fountain
                if (z == cz && Math.abs(x - cx) <= 1) {
                    return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, sz > 0 ? Direction.SOUTH : Direction.NORTH);
                }
            }
        }
        return null;
    }

    private static boolean bed(int x, int z) {
        // two beds at the south-east and south-west of the square, either side of the path
        return (Math.abs(x) >= 5 && Math.abs(x) <= 10 && z >= 19 && z <= 21 && r(x, z) <= SQUARE_R - 1.0D);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The fountain
    // ---------------------------------------------------------------------------------------------------------------------

    private static BlockState fountain(int x, int h, int z) {
        double r = r(x, z);
        if (r > BASIN_R + 0.5D || h < -2 || h > 15) {
            return null;
        }
        boolean cardinal = x == 0 || z == 0;
        // the basin: prismarine floor, water, a rim of quartz bricks capped with a slab
        if (h == -2) {
            return STONE_BRICKS;
        }
        if (h == -1) {
            return r <= 2.5D ? QUARTZ_PILLAR : ((int) Math.floor(r) % 3 == 0 ? DARK_PRISMARINE : PRISMARINE);
        }
        if (r > BASIN_R - 1.0D) {
            if (h == 0) {
                return unit(x, h, z) < 1.0D / 9.0D ? CHISELED_QUARTZ : QUARTZ_BRICKS;
            }
            if (h == 1) {
                return QUARTZ_SLAB;
            }
            return AIR;
        }
        // the pillars and the bowls
        if (h == 0) {
            return r <= 2.5D ? QUARTZ_PILLAR : WATER;
        }
        // the first bowl (radius 5.5 at 4), on a pillar
        if (h >= 1 && h <= 3) {
            if (r <= 1.5D) {
                return QUARTZ_PILLAR;
            }
            if (h == 3 && r <= 3.5D) {
                return QUARTZ_SLAB.setValue(SlabBlock.TYPE, SlabType.TOP);
            }
            return AIR;
        }
        if (h == 4) {
            return r <= 5.5D ? (r > 4.5D ? QUARTZ_BRICKS : QUARTZ) : AIR;
        }
        if (h == 5) {
            if (r <= 1.0D) {
                return QUARTZ_PILLAR;
            }
            if (r <= 4.5D) {
                return WATER;
            }
            if (r <= 5.5D) {
                // gaps on the four ways, where it spills; the rim whole blocks (a slab would take the water in and spill all round)
                return cardinal ? WATER : (unit(x, h, z) < 1.0D / 9.0D ? CHISELED_QUARTZ : QUARTZ_BRICKS);
            }
            return AIR;
        }
        // the second bowl (radius 3.5 at 8)
        if (h >= 6 && h <= 7) {
            return r <= 1.0D ? QUARTZ_PILLAR : (h == 7 && r <= 2.0D ? QUARTZ_SLAB.setValue(SlabBlock.TYPE, SlabType.TOP) : AIR);
        }
        if (h == 8) {
            return r <= 3.5D ? (r > 2.5D ? QUARTZ_BRICKS : QUARTZ) : AIR;
        }
        if (h == 9) {
            if (r < 0.5D) {
                return CHISELED_QUARTZ;
            }
            if (r <= 2.5D) {
                return WATER;
            }
            if (r <= 3.5D) {
                return cardinal ? WATER : QUARTZ_BRICKS;
            }
            return AIR;
        }
        // the spire: gold, a lantern of the sea and a rod of light
        if (r < 0.5D) {
            return switch (h) {
                case 10 -> CHISELED_QUARTZ;
                case 11 -> GOLD;
                case 12 -> SEA_LANTERN;
                case 13 -> END_ROD;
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
        };
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The bell tower
    // ---------------------------------------------------------------------------------------------------------------------

    /** A round tower at the north edge, its walls dark and mossy at the foot and clean above; a bell in its open top. */
    private static BlockState tower(int x, int h, int z) {
        double r = r(x - TOWER_X, z - TOWER_Z);
        if (r > 4.5D || h < -2 || h > 22) {
            return null;
        }
        // the roof: a cone of deepslate tiles, a gold point
        if (h >= 16) {
            double cone = 4.4D - (h - 16) * 0.75D;
            if (r <= cone) {
                return h >= 21 ? GOLD : DEEPSLATE_TILES;
            }
            if (h == 22 && r < 0.5D) {
                return Blocks.LIGHTNING_ROD.defaultBlockState();
            }
            return AIR;
        }
        if (r > 3.5D) {
            // a plinth round the foot
            return h <= 0 ? CHISELED_BRICKS : h == 1 ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : AIR;
        }
        if (h <= 0) {
            return h == 0 ? SMOOTH_STONE : STONE_BRICKS;
        }
        boolean wall = r > 2.5D;
        int dx = x - TOWER_X;
        int dz = z - TOWER_Z;
        if (!wall) {
            // inside: hollow, with a floor under the bell and the bell hanging from the roof
            if (h == 11) {
                return SMOOTH_STONE;
            }
            if (h == 15) {
                return r < 0.5D ? Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                        .setValue(BellBlock.FACING, Direction.SOUTH) : SMOOTH_STONE;
            }
            if (h == 14 && r < 0.5D) {
                return AIR;
            }
            return AIR;
        }
        // the door (south, toward the square), the windows 1 x 2, and the belfry's arches on the four ways
        if (dz > 0 && dx == 0 && h >= 1 && h <= 3) {
            return AIR;
        }
        if ((dx == 0 || dz == 0) && h >= 12 && h <= 14) {
            return AIR;
        }
        if ((dx == 0 || dz == 0) && (h == 6 || h == 7) && !(dz > 0 && dx == 0)) {
            return Blocks.GLASS_PANE.defaultBlockState();
        }
        if (h == 11 || h == 15) {
            return CHISELED_BRICKS; // bands where the floors are
        }
        // mossy and cracked at the foot, clean bricks above
        double u = unit(x, h, z);
        double dirt = Mth.clamp(1.0D - h / 7.0D + (patch(x, h, z) - 0.5D) * 0.5D, 0.0D, 1.0D);
        if (u < dirt * 0.45D) {
            return u < dirt * 0.25D ? MOSSY_BRICKS : CRACKED_BRICKS;
        }
        return STONE_BRICKS;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Trees
    // ---------------------------------------------------------------------------------------------------------------------

    private static BlockState trees(int x, int h, int z) {
        for (int[] t : TREES) {
            int dx = x - t[0];
            int dz = z - t[1];
            int trunk = t[2] == 0 ? 5 : 4;
            if (dx == 0 && dz == 0 && h >= 1 && h <= trunk) {
                return t[2] == 0 ? OAK_LOG : CHERRY_LOG;
            }
            double lx = dx / (t[2] == 0 ? 3.2D : 3.8D);
            double ly = (h - trunk - 1.5D) / 2.4D;
            double lz = dz / (t[2] == 0 ? 3.2D : 3.8D);
            double d = lx * lx + ly * ly + lz * lz;
            if (h >= trunk - 1 && d < 1.0D && (d < 0.65D || unit(x, h, z) > 0.35D)) {
                return t[2] == 0 ? OAK_LEAVES : CHERRY_LEAVES;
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
        return column(pos.getX(), pos.getZ(), pos.getY(), pos.getY())[0];
    }
}
