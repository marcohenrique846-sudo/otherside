package com.marco.otherside.worldgen.radiant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.91.0: the Crystal Garden. A sheaf of great crystals leans out of the middle of a mossy isle, tallest in the middle, and
 * lesser ones stand round it: six-sided, of coloured glass over amethyst, with light down their core. Between them, cherries,
 * a pond that glows, petals; little isles float about, each with a crystal of its own. The chest waits behind the sheaf.
 */
final class CrystalGarden {

    /** A crystal: its foot, its axis (blocks sideways for each block up), its length up, half its width, its colour. */
    record Crystal(double x, int y, double z, double ax, double az, double length, double width, int color) {
    }

    /** A little isle in the air: its middle and radius. */
    private record Islet(int x, int y, int z, double r) {
    }

    private static final int G = RadiantPlan.G;
    static final BlockPos CHEST = new BlockPos(0, G + 2, -17);

    private static final Islet[] ISLETS = {new Islet(-52, G + 12, -14, 6.0D), new Islet(50, G + 17, 8, 7.0D), new Islet(27, G + 25, -45, 5.5D),
            new Islet(-33, G + 29, 36, 5.0D)};

    private static final Crystal[] CRYSTALS = {
            // the sheaf
            new Crystal(0, G - 2, -6, 0.02D, -0.03D, 44, 4.3D, 0),
            new Crystal(5, G - 2, -4, 0.34D, 0.10D, 30, 3.1D, 1),
            new Crystal(-5, G - 2, -5, -0.36D, 0.06D, 32, 3.2D, 2),
            new Crystal(2, G - 2, -10, 0.14D, -0.40D, 27, 2.8D, 2),
            new Crystal(-3, G - 2, -1, -0.16D, 0.38D, 20, 2.4D, 1),
            new Crystal(6, G - 2, -9, 0.55D, -0.28D, 19, 2.2D, 0),
            new Crystal(-6, G - 2, -10, -0.50D, -0.32D, 20, 2.3D, 1),
            new Crystal(4, G - 2, 0, 0.26D, 0.46D, 13, 1.8D, 2),
            // round the isle
            new Crystal(-27, G - 2, 8, -0.22D, 0.10D, 17, 2.3D, 1),
            new Crystal(-30, G - 2, 11, -0.40D, 0.30D, 11, 1.7D, 0),
            new Crystal(28, G - 2, -15, 0.25D, -0.12D, 19, 2.4D, 2),
            new Crystal(31, G - 2, -11, 0.44D, 0.16D, 12, 1.7D, 1),
            new Crystal(-20, G - 2, -27, -0.18D, -0.26D, 16, 2.2D, 0),
            new Crystal(-16, G - 2, -30, 0.18D, -0.42D, 10, 1.6D, 2),
            new Crystal(17, G - 2, -32, 0.12D, -0.24D, 13, 1.9D, 1),
            new Crystal(-15, G - 2, 27, -0.24D, 0.18D, 11, 1.7D, 2),
            new Crystal(30, G - 2, 20, 0.30D, 0.20D, 12, 1.8D, 0),
            // on the little isles
            new Crystal(-52, G + 11, -14, -0.10D, 0.12D, 12, 1.7D, 2),
            new Crystal(50, G + 16, 8, 0.14D, -0.08D, 14, 1.9D, 0),
            new Crystal(27, G + 24, -45, 0.10D, 0.18D, 11, 1.6D, 1),
            new Crystal(-33, G + 28, 36, -0.16D, -0.10D, 10, 1.5D, 1),
    };

    private static final BlockState[] SHELL = {Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(),
            Blocks.PINK_STAINED_GLASS.defaultBlockState()};
    private static final BlockState[] BODY = {Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
            Blocks.PINK_CONCRETE.defaultBlockState()};
    private static final BlockState[] CORE = {Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(), Blocks.SEA_LANTERN.defaultBlockState(),
            Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()};
    private static final BlockState LOG = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState BLOSSOM = RadiantPlan.leaves(Blocks.CHERRY_LEAVES);
    private static final BlockState AZALEA = RadiantPlan.leaves(Blocks.FLOWERING_AZALEA_LEAVES);
    /** The trees: x, z, height, crown. */
    private static final int[][] TREES = {{13, 18, 5, 4}, {-13, 14, 6, 4}, {21, 5, 5, 4}, {-24, -8, 6, 5}, {14, -20, 5, 3}, {-8, 33, 4, 3}, {24, 30, 5, 4},
            {-33, -2, 4, 3}, {4, -36, 5, 4}, {-28, 24, 5, 4}};

    private CrystalGarden() {
    }

    /** 0 where the ground is to lie flat (round the pond), 1 elsewhere. */
    static double level(int x, int z) {
        return RadiantPlan.smooth(1.1D, 2.2D, pond(x, z));
    }

    /** Below 1 in the pond. */
    private static double pond(int x, int z) {
        double lx = (x - 17.0D) / 7.5D;
        double lz = (z - 9.0D) / 5.0D;
        return Math.sqrt(lx * lx + lz * lz) + (RadiantPlan.noise(x, z, 4, 60) - 0.5D) * 0.3D;
    }

    /** The crystals that may stand in the column (x, z). */
    static List<Crystal> near(int x, int z) {
        List<Crystal> out = new ArrayList<>(4);
        for (Crystal c : CRYSTALS) {
            double far = c.width() + 2.0D;
            double x1 = c.x() + c.ax() * c.length();
            double z1 = c.z() + c.az() * c.length();
            if (x >= Math.min(c.x(), x1) - far && x <= Math.max(c.x(), x1) + far && z >= Math.min(c.z(), z1) - far && z <= Math.max(c.z(), z1) + far) {
                out.add(c);
            }
        }
        return out;
    }

    static BlockState at(int x, int y, int z, int top, List<Crystal> crystals) {
        BlockState found = null;
        for (Crystal c : crystals) {
            BlockState s = crystal(c, x, y, z);
            if (s != null && (found == null || s != SHELL[c.color()])) {
                found = s; // where two cross, the body of either hides the other's glass
            }
        }
        if (found != null) {
            return found;
        }
        for (Islet i : ISLETS) {
            BlockState s = islet(i, x, y, z);
            if (s != null) {
                return s;
            }
        }
        // the chest on its step of quartz, facing whoever comes round the sheaf
        int cx = x - CHEST.getX();
        int cz = z - CHEST.getZ();
        if (Math.abs(cx) <= 2 && Math.abs(cz) <= 2 && y >= G && y <= G + 5) {
            int up = y - G;
            if (up == 0) {
                return Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
            }
            if (up == 1 && Math.abs(cx) <= 1 && Math.abs(cz) <= 1) {
                return cx == 0 && cz == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
            }
            if (up == 2 && cx == 0 && cz == 0) {
                return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
            }
            return up <= 2 && Math.abs(cx) == 2 && Math.abs(cz) == 2 ? up == 1 ? Blocks.QUARTZ_PILLAR.defaultBlockState() : Blocks.END_ROD.defaultBlockState()
                    : RadiantPlan.AIR;
        }
        if (top == Integer.MIN_VALUE) {
            return null;
        }
        double p = pond(x, z);
        if (p < 1.0D) {
            if (y == top) {
                return Blocks.WATER.defaultBlockState();
            }
            if (y == top - 1) {
                return p < 0.6D && RadiantPlan.unit(x, 61, z) < 0.25D ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
            }
            return y == top + 1 && RadiantPlan.unit(x, 62, z) < 0.12D ? Blocks.LILY_PAD.defaultBlockState() : null;
        }
        // lamps by the path: a post of quartz with a rod of light
        if (z > 6 && z < 40 && z % 8 == 3 && y > top && y <= top + 3) {
            double d = RadiantPlan.path(RadiantPlan.Isle.CRYSTAL_GARDEN, x, z);
            if (d >= 3.0D && d < 4.0D) {
                return y == top + 3 ? Blocks.END_ROD.defaultBlockState() : y == top + 2 ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()
                        : Blocks.QUARTZ_PILLAR.defaultBlockState();
            }
        }
        for (int[] t : TREES) {
            if (Math.abs(x - t[0]) > 6 || Math.abs(z - t[1]) > 6) {
                continue;
            }
            int base = RadiantPlan.top(RadiantPlan.Isle.CRYSTAL_GARDEN, t[0], t[1]);
            if (base != Integer.MIN_VALUE) {
                BlockState s = RadiantPlan.tree(x, y, z, t[0], t[1], base, t[2], t[3] + 0.4D, 2.3D, LOG, (t[0] + t[1] & 3) == 0 ? AZALEA : BLOSSOM);
                if (s != null) {
                    return s;
                }
            }
        }
        return null;
    }

    /** Six-sided, coming to a point over its last third; glass outside, amethyst or its like within, light down the core. */
    private static BlockState crystal(Crystal c, int x, int y, int z) {
        double up = y - c.y();
        if (up < 0.0D || up > c.length()) {
            return null;
        }
        double dx = x - c.x() - c.ax() * up;
        double dz = z - c.z() - c.az() * up;
        double tip = 0.62D * c.length();
        double w = up < tip ? c.width() * (0.82D + 0.18D * up / tip) : c.width() * (c.length() - up) / (c.length() - tip);
        double six = Math.max(Math.abs(dx), Math.max(Math.abs(dx * 0.5D + dz * 0.866D), Math.abs(dx * 0.5D - dz * 0.866D)));
        if (six > Math.max(0.5D, w)) {
            return null;
        }
        if (six > w - 1.0D || up > c.length() - 3.0D) {
            return SHELL[c.color()];
        }
        return Math.abs(dx) < 0.75D && Math.abs(dz) < 0.75D || six < w * 0.35D && RadiantPlan.unit(x, y, z) < 0.3D ? CORE[c.color()] : BODY[c.color()];
    }

    private static BlockState islet(Islet i, int x, int y, int z) {
        double d = RadiantPlan.r(x - i.x(), z - i.z()) + (RadiantPlan.unit(x, 63, z) - 0.5D) * 1.4D;
        if (d > i.r()) {
            return null;
        }
        int depth = 1 + (int) ((i.r() - d) * 1.25D);
        int down = i.y() - y;
        if (down < 0) {
            return down == -1 && RadiantPlan.unit(x, 64, z) < 0.3D ? Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 3) : null;
        }
        return down == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : down <= depth ? (down < 2 ? Blocks.ROOTED_DIRT : down > depth - 2 ? Blocks.AMETHYST_BLOCK
                : Blocks.CALCITE).defaultBlockState() : null;
    }

    static BlockState ground(int x, int z) {
        double path = RadiantPlan.path(RadiantPlan.Isle.CRYSTAL_GARDEN, x, z);
        if (path < 2.4D && z > 3) {
            double u = RadiantPlan.unit(x, 65, z);
            return (u < 0.12D ? Blocks.AMETHYST_BLOCK : path > 1.6D ? Blocks.CALCITE : u < 0.5D ? Blocks.POLISHED_DIORITE : Blocks.SMOOTH_QUARTZ).defaultBlockState();
        }
        if (RadiantPlan.r(x, z - 40) < 4.6D) {
            return (RadiantPlan.r(x, z - 40) > 3.6D ? Blocks.AMETHYST_BLOCK : Blocks.SMOOTH_QUARTZ).defaultBlockState(); // where one arrives
        }
        double drift = RadiantPlan.noise(x, z, 6, 66);
        return (drift < 0.55D ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState();
    }

    static BlockState plant(int x, int z) {
        double u = RadiantPlan.unit(x, 67, z);
        double drift = RadiantPlan.noise(x, z, 8, 68);
        if (u < 0.02D) {
            return Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP);
        }
        if (u < 0.02D + drift * 0.28D) {
            return Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + (int) (RadiantPlan.unit(x, 69, z) * 4))
                    .setValue(PinkPetalsBlock.FACING, Direction.from2DDataValue((int) (RadiantPlan.unit(x, 70, z) * 4)));
        }
        return u < 0.34D ? Blocks.SHORT_GRASS.defaultBlockState() : u < 0.38D ? Blocks.ALLIUM.defaultBlockState()
                : u < 0.40D ? Blocks.FLOWERING_AZALEA.defaultBlockState() : null;
    }
}
