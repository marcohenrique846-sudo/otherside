package com.marco.otherside.worldgen.plaza;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * 1.76.0: the great lake of the Fountain Island, filling the north-east quarter of the park, between the north and east paths
 * and the castle's wall: a wavy shore of sand and reeds with lamps along it, water deepening toward the middle (sand, gravel
 * and clay on its bed, sea grass, kelp, and lights glowing up through it), lily pads in the shallows. The north-east castle
 * stands on an islet in it, reached from the square by a short path and an arched stone bridge; a pier with a rowing boat
 * runs out from the south shore, and a quartz pavilion sits on a second islet to the north.
 */
public final class PlazaLake {

    private static final int G = PlazaPlan.G;
    /** How far the lake keeps from the north and east paths' middle lines. */
    private static final double PATH_MARGIN = 12.0D;
    /** The lake's nearest and farthest reach from the fountain. */
    private static final double INNER = 47.0D;
    private static final double OUTER = 133.0D;
    /** The north-east castle's islet (its middle is the keep's) and how far it reaches. */
    public static final int ISLET_X = 79;
    public static final int ISLET_Z = -79;
    private static final double ISLET_R = 18.0D;
    /** The pavilion's islet. */
    public static final int PAVILION_X = 38;
    public static final int PAVILION_Z = -103;
    private static final double PAVILION_R = 8.0D;
    /** The bridge runs along the diagonal (x = -z): from this distance from the fountain to this one. */
    public static final double BRIDGE_FROM = 45.0D;
    public static final double BRIDGE_TO = 96.0D;
    /** The bridge's rise at its middle, in half blocks. */
    private static final int ARCH = 6;
    /**
     * The pier: along this x, from the east path's verge northward (1.77.0: it began five blocks short of the path, in a
     * cutting in the grass that led nowhere).
     */
    public static final int PIER_X = 46;
    public static final int PIER_FROM = -3;
    private static final int PIER_TO = -27;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState SAND = Blocks.SAND.defaultBlockState();
    private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState CLAY = Blocks.CLAY.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState COARSE = Blocks.COARSE_DIRT.defaultBlockState();
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState MOSSY = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState BRICK_SLAB = Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    private static final BlockState BRICK_WALL = Blocks.STONE_BRICK_WALL.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState HANGING_LANTERN = LANTERN.setValue(LanternBlock.HANGING, true);
    private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState QUARTZ_BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState QUARTZ_PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState ROOF = Blocks.DARK_PRISMARINE.defaultBlockState();
    private static final BlockState ROOF_SLAB = Blocks.DARK_PRISMARINE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState PLANK_SLAB = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    private static final BlockState FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState POST = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState CHERRY_LOG = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState CHERRY_LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private PlazaLake() {
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The shape
    // ---------------------------------------------------------------------------------------------------------------------

    private static double r(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    private static double wave(int x, int z, int size, int salt) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = (x - cx * size) / (double) size;
        double fz = (z - cz * size) / (double) size;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fz = fz * fz * (3.0D - 2.0D * fz);
        return Mth.lerp(fz, Mth.lerp(fx, PlazaPlan.unit(cx, salt, cz), PlazaPlan.unit(cx + 1, salt, cz)),
                Mth.lerp(fx, PlazaPlan.unit(cx, salt, cz + 1), PlazaPlan.unit(cx + 1, salt, cz + 1)));
    }

    /** How far inside the lake's outer shore (x, z) is (negative outside it), the islets not counted. */
    private static double shore(int x, int z) {
        if (x <= 0 || z >= 0) {
            return -100.0D;
        }
        double r = r(x, z);
        // a soft smallest of the four sides, so its corners are round
        double k = 5.0D;
        double sum = Math.exp(-(x - PATH_MARGIN) / k) + Math.exp(-(-z - PATH_MARGIN) / k)
                + Math.exp(-(r - INNER) / k) + Math.exp(-(OUTER - r) / k);
        double v = -k * Math.log(sum);
        return v + (wave(x, z, 17, 41) - 0.5D) * 7.0D + (wave(x, z, 6, 42) - 0.5D) * 2.5D;
    }

    private static double isletDistance(int x, int z, int cx, int cz, double radius) {
        double a = Math.atan2(z - cz, x - cx);
        return r(x - cx, z - cz) - radius - 1.2D * Math.sin(3.0D * a + cx) - 0.8D * Math.sin(7.0D * a);
    }

    /** How far into the water (x, z) is: above 0 in the lake, at most this far from land; 0 or less on land. */
    public static double depthInto(int x, int z) {
        double v = shore(x, z);
        if (v <= 0.0D) {
            return v;
        }
        v = Math.min(v, isletDistance(x, z, ISLET_X, ISLET_Z, ISLET_R));
        return Math.min(v, isletDistance(x, z, PAVILION_X, PAVILION_Z, PAVILION_R));
    }

    /** Whether the lake's water lies at (x, z) (a bridge or the pier may cross over it). */
    public static boolean isWater(int x, int z) {
        return depthInto(x, z) > 0.0D;
    }

    /** How far (x, z) is outside the lake's outer shore (0 or less: in the lake or on its islets): trees and hills keep off. */
    public static double clearance(int x, int z) {
        return -shore(x, z);
    }

    /** How far (x, z) is from the pier's way: hills and trees keep off, so it leaves the path on the level. */
    public static double pierClearance(int x, int z) {
        int dx = Math.max(0, Math.abs(x - PIER_X) - 2);
        int dz = Math.max(0, Math.max(PIER_TO - z, z - PIER_FROM));
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** How deep the water is at (x, z), in blocks (0: land). */
    public static int depth(int x, int z) {
        double v = depthInto(x, z);
        if (v <= 0.0D) {
            return 0;
        }
        return 1 + (int) Math.min(6.0D, v / 3.2D + wave(x, z, 9, 43) * 1.4D - 0.4D);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Building
    // ---------------------------------------------------------------------------------------------------------------------

    /** What the lake puts at a block: a block, AIR for an opening, or null where it leaves it. */
    static BlockState at(int x, int y, int z) {
        int h = y - G;
        if (h < -9 || h > 14 || x < -2 || z > 2 || x > 142 || z < -142) {
            return null;
        }
        BlockState s;
        if ((s = bridge(x, h, z)) != null) {
            return s;
        }
        if ((s = pier(x, h, z)) != null) {
            return s;
        }
        if ((s = pavilion(x, h, z)) != null) {
            return s;
        }
        int depth = depth(x, z);
        if (depth > 0) {
            return water(x, h, z, depth);
        }
        return land(x, h, z);
    }

    private static BlockState water(int x, int h, int z, int depth) {
        int bed = -depth;
        if (h > 1) {
            return null;
        }
        if (h == 1) {
            // lily pads in drifts over the shallows
            double v = depthInto(x, z);
            if (v < 7.0D && wave(x, z, 8, 44) > 0.62D && PlazaPlan.unit(x, 45, z) < 0.3D) {
                return Blocks.LILY_PAD.defaultBlockState();
            }
            return AIR;
        }
        if (h > bed) {
            // what grows from the bed
            double u = PlazaPlan.unit(x, 46, z);
            if (depth >= 4 && u < 0.025D) {
                int tall = bed + 1 + (int) (PlazaPlan.unit(x, 47, z) * (depth - 2));
                if (h < tall) {
                    return Blocks.KELP_PLANT.defaultBlockState();
                }
                if (h == tall) {
                    return Blocks.KELP.defaultBlockState();
                }
            }
            if (h == bed + 1) {
                if (u > 0.99D) {
                    return Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 3);
                }
                if (depth >= 2 && u > 0.8D && u < 0.93D) {
                    return Blocks.SEAGRASS.defaultBlockState();
                }
            }
            return WATER;
        }
        if (h == bed) {
            if (depth >= 3 && PlazaPlan.unit(x, 48, z) < 0.012D) {
                return SEA_LANTERN; // lights glowing up through the water
            }
            double patch = wave(x, z, 7, 49);
            if (depth <= 2) {
                return patch > 0.7D ? GRAVEL : SAND;
            }
            return patch < 0.35D ? SAND : patch < 0.6D ? GRAVEL : patch < 0.78D ? CLAY : STONE;
        }
        return h >= bed - 2 ? (h == bed - 1 ? SANDSTONE : STONE) : null;
    }

    /** The shore round it and the islets' ground: sand and moss at the water's edge, reeds, lamps; the islets' trees. */
    private static BlockState land(int x, int h, int z) {
        BlockState tree = trees(x, h, z);
        if (tree != null) {
            return tree;
        }
        double v = depthInto(x, z);
        if (v < -3.0D || shore(x, z) < -3.0D) {
            return null;
        }
        boolean edge = isWater(x + 1, z) || isWater(x - 1, z) || isWater(x, z + 1) || isWater(x, z - 1);
        if (h == 0) {
            if (!edge && v < -1.8D) {
                return null;
            }
            double patch = wave(x, z, 5, 50);
            return patch < 0.38D ? SAND : patch < 0.55D ? COARSE : patch < 0.75D ? MOSS : GRASS;
        }
        if (h < 0) {
            return h >= -3 && edge ? (PlazaPlan.unit(x, h, z) < 0.3D ? MOSSY : STONE) : null;
        }
        // a lamp on a post now and then, a step back from the water
        if (!edge && Math.floorMod(x, 11) == 3 && Math.floorMod(z, 11) == 7) {
            return h == 1 ? BRICK_WALL : h == 2 ? FENCE : h == 3 ? LANTERN : null;
        }
        if (edge && h <= 3) {
            // reeds standing at the water's edge, in clumps
            if (wave(x, z, 6, 51) > 0.6D && PlazaPlan.unit(x, 52, z) < 0.55D) {
                double ground = wave(x, z, 5, 50);
                // (sugar cane stands on sand, dirt or grass, not on moss)
                boolean holds = ground < 0.55D || ground >= 0.75D;
                int tall = 1 + (int) (PlazaPlan.unit(x, 53, z) * 3.0D);
                return holds && h <= tall ? Blocks.SUGAR_CANE.defaultBlockState() : AIR;
            }
        }
        return null;
    }

    /** Cherry trees on the two islets' edges. */
    private static final int[][] ISLET_TREES = {{91, -67}, {66, -91}, {93, -90}, {33, -107}};

    private static BlockState trees(int x, int h, int z) {
        for (int[] t : ISLET_TREES) {
            int dx = x - t[0];
            int dz = z - t[1];
            if (Math.abs(dx) > 5 || Math.abs(dz) > 5 || h < 1 || h > 10) {
                continue;
            }
            if (dx == 0 && dz == 0 && h <= 5) {
                return CHERRY_LOG;
            }
            double ly = (h - 5.6D) / 2.2D;
            if (ly < 0.0D) {
                ly *= 1.5D;
            }
            double d = (dx * dx + dz * dz) / 15.0D + ly * ly;
            if (h >= 4 && d < 1.0D && (d < 0.6D || PlazaPlan.unit(x, G + h, z) > 0.3D)) {
                return CHERRY_LEAVES;
            }
        }
        return null;
    }

    // --- The bridge: from the square's edge along the diagonal to the castle's islet
    /** The deck's height above the ground at this distance along the diagonal, in half blocks. */
    private static int arch(double s) {
        double k = (s - (BRIDGE_FROM + 3.0D)) / (BRIDGE_TO - 6.0D - (BRIDGE_FROM + 3.0D));
        return k <= 0.0D || k >= 1.0D ? 0 : (int) Math.round(ARCH * Math.sin(Math.PI * k));
    }

    private static BlockState bridge(int x, int h, int z) {
        int across = Math.abs(x + z);
        if (across > 5) {
            return null;
        }
        double s = (x - z) / Math.sqrt(2.0D);
        double from = PlazaPlan.SQUARE_R + 0.5D;
        if (s <= from || s > BRIDGE_TO) {
            return null;
        }
        if (s < BRIDGE_FROM) {
            // the path from the square to the bridge's foot
            if (across > 3) {
                return across == 5 && Math.floorMod(x, 4) == 0 ? (h == 1 ? BRICK_WALL : h == 2 ? LANTERN : null) : null;
            }
            if (h == 0) {
                return across >= 2 ? ANDESITE : PlazaPlan.unit(x, 54, z) < 0.12D ? MOSSY : BRICKS;
            }
            return h < 0 && h >= -2 ? BRICKS : h >= 1 && h <= 3 ? AIR : null;
        }
        int half = arch(s);
        // the deck's block: a whole one on even half steps, a slab on odd ones
        int deck = (half + 1) / 2;
        boolean slab = (half & 1) == 1;
        boolean rail = across >= 4;
        if (h > deck) {
            if (!rail) {
                return h <= deck + 4 ? AIR : null;
            }
            if (across == 5 && h == deck + 1) {
                return BRICK_WALL;
            }
            // lamps along the rails
            if (across == 5 && h == deck + 2 && Math.floorMod(x - z, 12) <= 1) {
                return LANTERN;
            }
            return h <= deck + 4 ? AIR : null;
        }
        if (h == deck) {
            if (rail) {
                return CHISELED;
            }
            return slab ? BRICK_SLAB : across >= 2 ? ANDESITE : PlazaPlan.unit(x, 55, z) < 0.1D ? MOSSY : BRICKS;
        }
        if (h == deck - 1) {
            return BRICKS;
        }
        // piers down to the bed every fourteen blocks, open arches between them
        double phase = Math.floorMod((int) Math.floor(s - BRIDGE_FROM), 14);
        boolean pier = phase < 3;
        boolean arching = h == deck - 2 && (phase < 5 || phase > 12);
        if (pier || arching || s < BRIDGE_FROM + 4.0D || s > BRIDGE_TO - 7.0D) {
            return h >= -8 ? (h < -1 && PlazaPlan.unit(x, h, z) < 0.35D ? MOSSY : BRICKS) : null;
        }
        // between the piers: the water (or air above it)
        int d = depth(x, z);
        if (h > 0) {
            return AIR;
        }
        return d > 0 ? water(x, h, z, d) : BRICKS;
    }

    // --- The pier with its rowing boat
    private static BlockState pier(int x, int h, int z) {
        int dx = x - PIER_X;
        if (z > PIER_FROM || z < PIER_TO - 1 || dx < -2 || dx > 6 || h < -7 || h > 4) {
            return null;
        }
        boolean post = Math.abs(dx) == 2 && Math.floorMod(z, 5) == 0 && z >= PIER_TO;
        boolean deck = Math.abs(dx) <= 1 && z >= PIER_TO;
        // its end: a wider head
        boolean head = Math.abs(dx) <= 2 && z <= PIER_TO + 3 && z >= PIER_TO;
        if (deck || head) {
            if (h == 0) {
                return Math.floorMod(z, 3) == 0 ? PLANK_SLAB : PLANKS;
            }
        }
        if (post) {
            if (h <= 1 && h >= -7) {
                return POST;
            }
            if (h == 2) {
                return Math.floorMod(z, 10) == 0 ? LANTERN : FENCE;
            }
            return null;
        }
        if ((deck || head) && h >= 1 && h <= 3) {
            return AIR;
        }
        // the boat moored beside its end: a hull of stairs and planks riding on the water
        int bx = dx - 4;
        int bz = z - (PIER_TO + 5);
        if (Math.abs(bx) <= 1 && Math.abs(bz) <= 3 && isWater(x, z) && (h == 0 || h == 1)) {
            boolean tip = Math.abs(bz) == 3;
            if (tip && bx != 0) {
                return null;
            }
            if (h == 0) {
                return PLANKS;
            }
            if (tip) {
                return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, bz > 0 ? Direction.NORTH : Direction.SOUTH)
                        .setValue(StairBlock.HALF, Half.BOTTOM);
            }
            if (bx != 0) {
                return Blocks.SPRUCE_TRAPDOOR.defaultBlockState();
            }
            return bz == -2 ? LANTERN : AIR;
        }
        return null;
    }

    // --- The pavilion: eight quartz columns under a stepped roof, a lamp hanging in it
    private static BlockState pavilion(int x, int h, int z) {
        int dx = x - PAVILION_X;
        int dz = z - PAVILION_Z;
        double r = r(dx, dz);
        if (r > 6.5D || h < 0 || h > 14) {
            return null;
        }
        if (h == 0) {
            return r <= 5.5D ? (r > 4.5D ? QUARTZ_BRICKS : r < 1.5D ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : QUARTZ) : null;
        }
        boolean column = false;
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(k * 45.0D + 22.5D);
            column |= dx == (int) Math.round(Math.cos(a) * 4.6D) && dz == (int) Math.round(Math.sin(a) * 4.6D);
        }
        if (h <= 5) {
            return column ? QUARTZ_PILLAR : r <= 5.5D ? AIR : null;
        }
        if (h == 6) {
            return r <= 5.5D ? (r > 3.8D ? QUARTZ_BRICKS : AIR) : r <= 6.5D ? ROOF_SLAB : null;
        }
        // the roof, stepping up to a gold point
        double edge = 5.5D - (h - 7) * 1.15D;
        if (r <= edge) {
            if (r > edge - 1.3D) {
                return ROOF;
            }
            if (h == 9 && r < 0.5D) {
                return Blocks.CHAIN.defaultBlockState();
            }
            return h == 7 || h == 8 ? (r < 0.5D ? (h == 7 ? HANGING_LANTERN : Blocks.CHAIN.defaultBlockState()) : AIR) : ROOF;
        }
        if (r < 0.5D) {
            return h == 12 ? GOLD : h == 13 ? Blocks.END_ROD.defaultBlockState() : null;
        }
        return null;
    }
}
