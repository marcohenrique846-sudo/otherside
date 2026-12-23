package com.marco.otherside.worldgen.radiant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.91.0: the Star Observatory. A round hall of pale brick on a dark foot, ringed by pillars, under a dome of old copper
 * open in a slit; through the slit looks a telescope far too big for it ("I got the size wrong", says the older Mit). Shelves
 * line the hall and a chart of the sky is laid in its floor. West of it an orrery turns no more; dark pines stand round.
 */
final class StarObservatory {

    private static final int G = RadiantPlan.G;
    /** The hall's middle (z), its wall's radius, the wall's height; the dome springs from there. */
    static final int CZ = -8;
    static final double WALL = 13.5D;
    static final int EAVES = 7;
    static final BlockPos CHEST = new BlockPos(0, G + 1, CZ - 10);
    /** The telescope: where it turns, which way it looks (south and up), how far it reaches either way, how wide it is. */
    private static final double SCOPE_Y = G + 7.5D;
    private static final double SCOPE_UP = Math.sin(Math.toRadians(42.0D));
    private static final double SCOPE_OUT = Math.cos(Math.toRadians(42.0D));
    /** The orrery's middle. */
    private static final int OX = -25;
    private static final int OZ = 10;

    private static final BlockState AIR = RadiantPlan.AIR;
    private static final BlockState PINE = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState NEEDLES = RadiantPlan.leaves(Blocks.SPRUCE_LEAVES);
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState COPPER = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
    /** The pines: x, z, height. */
    private static final int[][] PINES = {{24, 12, 13}, {29, 5, 10}, {-31, -8, 12}, {-24, -20, 14}, {25, -18, 12}, {14, 26, 10}, {-13, 28, 11}, {31, -6, 9},
            {-17, -29, 10}, {17, -29, 13}, {-33, 3, 9}, {21, 21, 12}};

    private StarObservatory() {
    }

    /** 0 where the ground is to lie flat: round the hall and the orrery. */
    static double level(int x, int z) {
        return RadiantPlan.smooth(WALL + 3.0D, WALL + 9.0D, RadiantPlan.r(x, z - CZ)) * RadiantPlan.smooth(7.0D, 12.0D, RadiantPlan.r(x - OX, z - OZ));
    }

    static BlockState at(int x, int y, int z, int top) {
        BlockState s = scope(x, y, z);
        if (s != null) {
            return s;
        }
        s = hall(x, y - G, z - CZ);
        if (s != null) {
            return s;
        }
        s = orrery(x - OX, y - G, z - OZ);
        if (s != null) {
            return s;
        }
        if (top == Integer.MIN_VALUE) {
            return null;
        }
        if (z > 8 && z < 33 && z % 7 == 2 && y > top && y <= top + 3) {
            double d = RadiantPlan.path(RadiantPlan.Isle.STAR_OBSERVATORY, x, z);
            if (d >= 3.0D && d < 4.0D) {
                return y == top + 3 ? Blocks.SOUL_LANTERN.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
            }
        }
        for (int[] t : PINES) {
            int dx = x - t[0];
            int dz = z - t[1];
            if (Math.abs(dx) > 4 || Math.abs(dz) > 4) {
                continue;
            }
            int base = RadiantPlan.top(RadiantPlan.Isle.STAR_OBSERVATORY, t[0], t[1]);
            int up = y - base;
            if (base == Integer.MIN_VALUE || up < 1 || up > t[2] + 2) {
                continue;
            }
            if (dx == 0 && dz == 0 && up <= t[2]) {
                return PINE;
            }
            // tiers, wide and narrow by turns, to a point
            double w = up < 3 ? 0.0D : (t[2] + 2.2D - up) * 0.30D + ((up & 1) == 0 ? 0.9D : 0.0D);
            if (RadiantPlan.r(dx, dz) <= Math.min(4.0D, w)) {
                return NEEDLES;
            }
        }
        return null;
    }

    /** The tube: quartz ringed with copper, wider at the far end, a lens of light in it; and the fork that holds it. */
    private static BlockState scope(int x, int y, int z) {
        double dy = y - SCOPE_Y;
        double dz = z - CZ;
        double along = dz * SCOPE_OUT + dy * SCOPE_UP;
        double across = Math.sqrt(x * x + Math.pow(-dz * SCOPE_UP + dy * SCOPE_OUT, 2));
        if (along > -8.0D && along < 22.0D) {
            double w = along < -5.0D ? 0.9D : along < 6.0D ? 1.8D : along < 19.0D ? 2.5D : 3.1D;
            if (across <= w) {
                if (along > 19.0D && along <= 20.2D && across < w - 0.9D) {
                    return Blocks.SEA_LANTERN.defaultBlockState(); // the glass
                }
                if (along > 20.2D && across < w - 0.9D) {
                    return AIR; // the hood before it
                }
                boolean ring = along > 5.0D && along < 6.2D || along > 12.0D && along < 13.0D || along > 19.0D || along < -5.0D && along > -6.0D;
                return ring ? COPPER : along < -6.0D ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
            }
        }
        int h = y - G;
        if (Math.abs(x) == 3 && Math.abs(z - CZ) <= 1 && h >= 1 && h <= 8) {
            return h == 8 || h == 7 && z == CZ ? COPPER : Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
        }
        if (Math.abs(x) <= 4 && Math.abs(z - CZ) <= 2 && h == 1) {
            return Math.abs(x) == 4 || Math.abs(z - CZ) == 2 ? Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        }
        return null;
    }

    /** (x, dz) from the hall's middle, {@code h} over the ground (0: its floor). */
    private static BlockState hall(int x, int h, int dz) {
        double r = RadiantPlan.r(x, dz);
        if (r > WALL + 3.0D || h < -2 || h > EAVES + 17) {
            return null;
        }
        double a = Math.toDegrees(Math.atan2(dz, x));
        boolean door = dz > 0 && Math.abs(x) <= 1;
        if (h < 0) {
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        if (h == 0) {
            return r > WALL ? (r > WALL + 2.0D ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE).defaultBlockState() : chart(x, dz, r, a);
        }
        // pillars round it, sixteen, with a lantern on every other one
        if (r > WALL + 1.0D) {
            double off = Math.abs(a / 22.5D - Math.rint(a / 22.5D)) * 22.5D;
            boolean pillar = Math.toRadians(off) * r < 0.75D && r > WALL + 1.3D && r < WALL + 2.4D && Math.abs(x) > 2;
            if (h <= EAVES) {
                return pillar ? h == 1 || h == EAVES ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : PILLAR : h <= 4 ? AIR : null;
            }
            if (h == EAVES + 1 && r < WALL + 2.6D) {
                return Blocks.SMOOTH_QUARTZ.defaultBlockState(); // the ring they carry
            }
            return h == EAVES + 2 && pillar && ((int) Math.rint(a / 22.5D) & 1) == 0 ? Blocks.LANTERN.defaultBlockState() : null;
        }
        if (h <= EAVES) {
            if (r <= WALL - 1.0D) {
                return inside(x, h, dz, r, a);
            }
            if (door && h <= 4) {
                return h == 4 && Math.abs(x) == 1 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : AIR;
            }
            // windows 1 x 2 between the pillars
            double off = Math.abs((a + 11.25D) / 22.5D - Math.rint((a + 11.25D) / 22.5D)) * 22.5D;
            if ((h == 4 || h == 5) && Math.toRadians(off) * r < 0.6D && !door) {
                return Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
            }
            double u = RadiantPlan.unit(x, h, dz);
            double foot = 2.2D + RadiantPlan.unit(x >> 1, 5, dz >> 1) * 1.6D;
            return (h < foot ? u < 0.2D ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS : h == EAVES ? Blocks.CHISELED_STONE_BRICKS
                    : u < 0.10D ? Blocks.CALCITE : Blocks.QUARTZ_BRICKS).defaultBlockState();
        }
        // the dome, open in a slit from its crown down to the south
        double up = h - EAVES;
        double d = Math.sqrt(r * r + up * up * 0.94D);
        if (d > WALL + 0.4D) {
            return null;
        }
        if (d < WALL - 0.8D) {
            return hanging(x, h, dz);
        }
        if (Math.abs(x) <= 3 && dz > -2 && up > 1.0D) {
            return Math.abs(x) == 3 ? COPPER : AIR;
        }
        boolean rib = Math.toRadians(Math.abs(a / 45.0D - Math.rint(a / 45.0D)) * 45.0D) * r < 0.6D;
        if (rib) {
            return Blocks.WAXED_CUT_COPPER.defaultBlockState();
        }
        double old = RadiantPlan.unit(x >> 1, h >> 1, dz >> 1) * 0.6D + up / 26.0D;
        return (old < 0.35D ? Blocks.WAXED_WEATHERED_CUT_COPPER : Blocks.WAXED_OXIDIZED_CUT_COPPER).defaultBlockState();
    }

    /** The floor: the sky's chart, pale circles on night blue, with stars of light. */
    private static BlockState chart(int x, int dz, double r, double a) {
        if (r > WALL - 1.0D) {
            return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        }
        for (double ring : new double[]{5.5D, 9.0D, 12.0D}) {
            if (Math.abs(r - ring) < 0.5D) {
                return Math.abs(a / 30.0D - Math.rint(a / 30.0D)) < 0.09D ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.CUT_SANDSTONE.defaultBlockState();
            }
        }
        double u = RadiantPlan.unit(x, 80, dz);
        return (u < 0.035D ? Blocks.PEARLESCENT_FROGLIGHT : RadiantPlan.unit(x >> 2, 81, dz >> 2) < 0.35D ? Blocks.CYAN_TERRACOTTA
                : Blocks.BLUE_CONCRETE).defaultBlockState();
    }

    private static BlockState inside(int x, int h, int dz, double r, double a) {
        if (dz == CHEST.getZ() - CZ && x == 0) {
            return h == 1 ? Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH) : AIR;
        }
        // shelves along the wall, broken by the windows' light, not by the door
        if (r > WALL - 2.2D && !(dz > 0 && Math.abs(x) <= 3) && h <= 3) {
            boolean gap = Math.floorMod((int) Math.rint(a / 22.5D), 4) == 2 || Math.abs(x) <= 1;
            if (!gap) {
                return h == 3 && RadiantPlan.unit(x, 82, dz) < 0.3D ? Blocks.CHISELED_BOOKSHELF.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState();
            }
        }
        if (h == 1 && dz == 6 && Math.abs(x) == 6) {
            return Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, x < 0 ? Direction.EAST : Direction.WEST);
        }
        if (h == 1 && Math.abs(x) == 7 && Math.abs(dz) <= 1) {
            return dz == 0 ? Blocks.CARTOGRAPHY_TABLE.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
        }
        if (h == 2 && Math.abs(x) == 7 && dz == 1) {
            return Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3)
                    .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true);
        }
        return AIR;
    }

    /** Lanterns on chains from the dome, off the telescope's way. */
    private static BlockState hanging(int x, int h, int dz) {
        if (Math.abs(x) == 7 && Math.abs(dz) == 5) {
            return h == EAVES + 1 ? Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true) : Blocks.CHAIN.defaultBlockState();
        }
        return AIR;
    }

    /** A sun of light on a foot of stone, and four worlds stopped on their rings round it, each ring tipped its own way. */
    private static BlockState orrery(int dx, int h, int dz) {
        double r = RadiantPlan.r(dx, dz);
        if (r > 8.0D || h < 0 || h > 15) {
            return null;
        }
        if (h == 0) {
            return r > 6.6D ? null : (r > 5.6D ? Blocks.CHISELED_STONE_BRICKS : r < 1.5D ? Blocks.OCHRE_FROGLIGHT : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        }
        double up = h - 7.0D;
        if (r * r + up * up < 3.4D) {
            return (r < 0.5D || Math.abs(up) < 0.5D ? Blocks.SHROOMLIGHT : Blocks.OCHRE_FROGLIGHT).defaultBlockState();
        }
        if (dx == 0 && dz == 0 && h < 6) {
            return h == 1 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
        }
        double[][] rings = {{4.0D, 0.25D, 0.10D}, {5.6D, -0.18D, 0.28D}, {7.2D, 0.12D, -0.30D}};
        BlockState[] worlds = {Blocks.BLUE_CONCRETE.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.PRISMARINE_BRICKS.defaultBlockState()};
        for (int k = 0; k < rings.length; k++) {
            double[] ring = rings[k];
            double plane = up - dx * ring[1] - dz * ring[2];
            double angle = 1.0D + k * 2.3D;
            double wx = Math.cos(angle) * ring[0];
            double wz = Math.sin(angle) * ring[0];
            double wy = wx * ring[1] + wz * ring[2];
            if (Mth.square(dx - wx) + Mth.square(dz - wz) + Mth.square(up - wy) < 1.7D) {
                return worlds[k];
            }
            if (Math.abs(r - ring[0]) < 0.52D && Math.abs(plane) < 0.5D) {
                return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            }
        }
        return null;
    }

    static BlockState ground(int x, int z) {
        double path = RadiantPlan.path(RadiantPlan.Isle.STAR_OBSERVATORY, x, z);
        double u = RadiantPlan.unit(x, 90, z);
        if (path < 2.4D && z > 3) {
            return (u < 0.1D ? Blocks.CRACKED_STONE_BRICKS : path > 1.6D ? Blocks.POLISHED_DEEPSLATE : u < 0.45D ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS).defaultBlockState();
        }
        double here = RadiantPlan.r(x, z - 33);
        if (here < 4.6D) {
            return (here > 3.6D ? Blocks.POLISHED_DEEPSLATE : here < 1.2D ? Blocks.SEA_LANTERN : Blocks.SMOOTH_STONE).defaultBlockState();
        }
        double drift = RadiantPlan.noise(x, z, 7, 91);
        return (drift < 0.3D ? Blocks.PODZOL : drift < 0.36D ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
    }

    static BlockState plant(int x, int z) {
        double u = RadiantPlan.unit(x, 92, z);
        double drift = RadiantPlan.noise(x, z, 9, 93);
        return u < 0.16D ? Blocks.SHORT_GRASS.defaultBlockState() : u < 0.22D ? Blocks.FERN.defaultBlockState()
                : u < 0.22D + drift * 0.14D ? (RadiantPlan.unit(x, 94, z) < 0.6D ? Blocks.BLUE_ORCHID : Blocks.CORNFLOWER).defaultBlockState()
                : u > 0.985D ? Blocks.SWEET_BERRY_BUSH.defaultBlockState() : null;
    }
}
