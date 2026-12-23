package com.marco.otherside.worldgen.plaza;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 1.91.0: the older Mit's secret corner of the Fountain Island. West of the square, among the park's trees, stands a mossy
 * boulder; behind the glow berries on its east side a stair goes down to a round grotto under a sky of its own: dark blue rock
 * set with little lights. In its middle a dial of quartz and gold is let into the moss, where she stands
 * ({@link com.marco.otherside.entity.MitOlderEntity}); round it a pond, a cherry tree, her shelves and her desk.
 */
public final class PlazaNook {

    private static final int G = PlazaPlan.G;
    /** The boulder's middle. */
    public static final int ROCK_X = -48;
    public static final int ROCK_Z = -30;
    /** The grotto's middle, the height (from the ground) of its floor's blocks, its radius and its dome's height. */
    public static final int X = -74;
    public static final int Z = -30;
    public static final int FLOOR = -14;
    public static final double R = 13.0D;
    public static final double DOME = 11.0D;
    /** Where she stands. */
    public static final BlockPos MIT = new BlockPos(X, G + FLOOR + 1, Z);
    /** Before the way in, on the grass (for the tests and the demo). */
    public static final BlockPos DOOR = new BlockPos(ROCK_X + 7, G + 1, ROCK_Z);
    /** The stair's first and last step (x). */
    private static final int STAIR_TOP = -48;
    private static final int STAIR_FOOT = -61;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState MOSSY = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
    private static final BlockState TUFF = Blocks.TUFF.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState NIGHT = Blocks.BLUE_CONCRETE.defaultBlockState();
    private static final BlockState DEEP_NIGHT = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState VIOLET_NIGHT = Blocks.PURPLE_CONCRETE.defaultBlockState();
    private static final BlockState BOOKS = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState CHERRY = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState BLOSSOM = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState PLANKS = Blocks.CHERRY_PLANKS.defaultBlockState();
    private static final BlockState LAMP = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
    /** The cherry's place, from the grotto's middle. */
    private static final int TREE_X = -6;
    private static final int TREE_Z = -7;
    /** The lanterns hanging from the dome: x, z from the middle, how far over the floor. */
    private static final int[][] LAMPS = {{6, -6, 6}, {5, 7, 5}, {-9, 1, 5}, {-2, 9, 6}, {1, -9, 5}};

    private PlazaNook() {
    }

    /** What stands at a block: a block, AIR for an opening, or null where the island is left as it is. */
    @Nullable
    static BlockState at(int x, int y, int z) {
        if (x < X - 16 || x > ROCK_X + 8 || Math.abs(z - Z) > 16) {
            return null;
        }
        int h = y - G;
        if (h < FLOOR - 3 || h > 8) {
            return null;
        }
        BlockState s = stair(x, h, z);
        if (s != null) {
            return s;
        }
        s = boulder(x, h, z);
        return s != null ? s : grotto(x - X, h - FLOOR, z - Z);
    }

    // --- The way in

    /** Two wide (z -30 and -29): in from the east under the berries, then down to the west, a step a block. */
    @Nullable
    private static BlockState stair(int x, int h, int z) {
        if (z != ROCK_Z && z != ROCK_Z + 1 || x < STAIR_FOOT || x > ROCK_X + 6) {
            return null;
        }
        if (x > STAIR_TOP) {
            // the passage through the rock
            if (h == 0) {
                return x > ROCK_X + 5 ? null : PlazaPlan.unit(x, 3, z) < 0.5D ? MOSS : MOSSY;
            }
            if (h < 1 || h > 3) {
                return null;
            }
            if (x == ROCK_X + 5 && h >= 2) {
                boolean tip = h == 2;
                BlockState vine = (tip ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState();
                return z == ROCK_Z && tip ? AIR : vine.setValue(CaveVines.BERRIES, (z == ROCK_Z) != tip);
            }
            return AIR;
        }
        int step = x - STAIR_TOP; // 0, -1, ... : the step's own height
        if (h == step) {
            Block kind = PlazaPlan.unit(x, 5, z) < 0.35D ? Blocks.MOSSY_COBBLESTONE_STAIRS : Blocks.STONE_STAIRS;
            return kind.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        }
        if (h == step - 1) {
            return STONE;
        }
        if (h > step && h <= step + 3) {
            // a light every four steps, in the south wall's shadow
            return h == step + 3 && z == ROCK_Z && Math.floorMod(step, 4) == 2 ? LAMP : AIR;
        }
        return h == step + 4 ? rock(x, h, z) : null;
    }

    /** The boulder: a lump of stone and moss, ragged, leaning a little; moss carpets and a bush of azalea over it. */
    @Nullable
    private static BlockState boulder(int x, int h, int z) {
        if (h < -1) {
            return null;
        }
        double d = lump(x, h, z);
        if (d < 1.0D) {
            return rock(x, h, z);
        }
        if (h > 1 && lump(x, h - 1, z) < 1.0D) {
            double u = PlazaPlan.unit(x, h + 40, z);
            return u < 0.35D ? Blocks.MOSS_CARPET.defaultBlockState() : u < 0.45D ? Blocks.FLOWERING_AZALEA.defaultBlockState()
                    : u < 0.6D ? Blocks.FERN.defaultBlockState() : null;
        }
        return null;
    }

    private static double lump(int x, int h, int z) {
        double lx = (x - ROCK_X + 0.12D * h) / 6.4D;
        double ly = h / 6.6D;
        double lz = (z - ROCK_Z - 0.5D) / 5.2D;
        return lx * lx + ly * ly + lz * lz + (PlazaPlan.unit(x >> 1, h >> 1, z >> 1) - 0.5D) * 0.28D;
    }

    private static BlockState rock(int x, int h, int z) {
        double u = PlazaPlan.unit(x >> 1, (h + 64) >> 1, z >> 1) * 0.7D + PlazaPlan.unit(x, h, z) * 0.3D;
        return u < 0.30D ? MOSS : u < 0.52D ? MOSSY : u < 0.78D ? STONE : ANDESITE;
    }

    // --- The grotto

    /** (dx, dz) from its middle, {@code up} over its floor's blocks (0: the floor). */
    @Nullable
    private static BlockState grotto(int dx, int up, int dz) {
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > R + 2.5D || up < -2 || up > DOME + 2) {
            return null;
        }
        if (up <= 0) {
            return d > R + 1.5D ? null : up == 0 ? floor(dx, dz, d) : up == -1 && pond(dx, dz) ? bed(dx, dz) : STONE;
        }
        double in = dome(dx, up, dz, 0.0D);
        if (in >= 1.0D) {
            return dome(dx, up, dz, 1.9D) < 1.0D ? wall(dx, up, dz) : null;
        }
        return furnishing(dx, up, dz, d);
    }

    private static double dome(int dx, int up, int dz, double more) {
        double lx = dx / (R + more);
        double ly = up / (DOME + more);
        double lz = dz / (R + more);
        // (a little ragged, but not where the lights are to be read as stars)
        return lx * lx + ly * ly + lz * lz + (PlazaPlan.unit(dx >> 1, up >> 1, dz >> 1) - 0.5D) * 0.07D;
    }

    /** Rock and moss at the foot, the night above: blue, darker in drifts, with a violet band and lights for stars. */
    private static BlockState wall(int dx, int up, int dz) {
        double u = PlazaPlan.unit(dx, up + 9, dz);
        double drift = PlazaPlan.unit(dx + 200 >> 2, up >> 1, dz + 200 >> 2);
        double line = 4.0D + drift * 2.0D;
        if (up < line) {
            return drift < 0.4D ? u < 0.75D ? MOSS : MOSSY : u < 0.5D ? STONE : u < 0.8D ? TUFF : MOSSY;
        }
        if (u < 0.03D) {
            return Blocks.SEA_LANTERN.defaultBlockState();
        }
        if (u < 0.055D) {
            return Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        }
        double way = Math.abs(dx * 0.6D + dz * 0.8D - 1.0D) + (drift - 0.5D) * 3.0D; // the milky way across it
        return way < 1.6D ? u < 0.25D ? Blocks.AMETHYST_BLOCK.defaultBlockState() : VIOLET_NIGHT : drift < 0.5D ? DEEP_NIGHT : NIGHT;
    }

    private static boolean pond(int dx, int dz) {
        double lx = (dx + 5.5D) / 4.6D;
        double lz = (dz - 7.0D) / 3.4D;
        return lx * lx + lz * lz < 1.0D;
    }

    /** The pond's bed: dark prismarine and moss, a light here and there. */
    private static BlockState bed(int dx, int dz) {
        double u = PlazaPlan.unit(dx, 75, dz);
        return (u < 0.16D ? Blocks.SEA_LANTERN : u < 0.45D ? Blocks.DARK_PRISMARINE : u < 0.75D ? Blocks.MOSS_BLOCK : Blocks.PRISMARINE).defaultBlockState();
    }

    /** Moss, with the dial let into it: a ring of twelve hours round a star of gold. */
    private static BlockState floor(int dx, int dz, double d) {
        if (d <= 4.6D) {
            if (d < 0.5D) {
                return Blocks.SEA_LANTERN.defaultBlockState();
            }
            if (d > 3.6D) {
                double hour = Math.toDegrees(Math.atan2(dz, dx)) / 30.0D;
                return Math.abs(hour - Math.rint(hour)) < 0.24D ? GOLD : Blocks.QUARTZ_BRICKS.defaultBlockState();
            }
            // a compass rose: gold to the four winds, violet between them
            boolean wind = (dx == 0 || dz == 0) && d <= 2.0D;
            return wind ? GOLD : Math.abs(dx) == 1 && Math.abs(dz) == 1 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : QUARTZ;
        }
        if (pond(dx, dz)) {
            return Blocks.WATER.defaultBlockState();
        }
        double u = PlazaPlan.unit(dx, 71, dz);
        return u < 0.14D ? Blocks.GRASS_BLOCK.defaultBlockState() : u < 0.22D ? MOSSY : MOSS;
    }

    private static BlockState furnishing(int dx, int up, int dz, double d) {
        // the way from the stair stays clear
        boolean way = dx > 3 && (dz == 0 || dz == 1) && up <= 3;
        if (way || d <= 4.6D) {
            return AIR;
        }
        // the cherry tree
        int tx = dx - TREE_X;
        int tz = dz - TREE_Z;
        if (tx == 0 && tz == 0 && up <= 5) {
            return CHERRY;
        }
        if (up == 4 && tz == 0 && tx == 1) {
            return CHERRY.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        }
        double crown = (tx * tx + tz * tz) / 15.0D + (up - 5.6D) * (up - 5.6D) / 3.4D;
        if (crown < 1.0D && (crown < 0.6D || PlazaPlan.unit(dx, up, dz) > 0.35D)) {
            return BLOSSOM;
        }
        for (int[] lamp : LAMPS) {
            if (lamp[0] == dx && lamp[1] == dz && up >= lamp[2]) {
                return up == lamp[2] ? LAMP : CHAIN;
            }
        }
        // her shelves along the north-east wall, her desk before them
        if (dz <= -8 && dx >= 2 && dx <= 8 && d > 9.6D && up <= 3) {
            return up == 3 && PlazaPlan.unit(dx, 81, dz) < 0.4D ? Blocks.POTTED_FLOWERING_AZALEA.defaultBlockState() : BOOKS;
        }
        if (dz == -7 && dx >= 4 && dx <= 6) {
            if (up == 1) {
                return dx == 5 ? Blocks.CARTOGRAPHY_TABLE.defaultBlockState() : PLANKS;
            }
            if (up == 2) {
                return dx == 4 ? Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3)
                        .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true) : AIR;
            }
        }
        if (dx == 7 && dz == -5 && up == 1) {
            return Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST);
        }
        // light in the air, so the grotto is bright round her (the lights in the rock are far)
        if (up == 3 && (Math.abs(dx) == 6 && dz == 0 || dx == 0 && Math.abs(dz) == 6 || Math.abs(dx) == 5 && Math.abs(dz) == 5)) {
            return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12);
        }
        if (up == 1) {
            if (pond(dx, dz)) {
                return PlazaPlan.unit(dx, 72, dz) < 0.22D ? Blocks.LILY_PAD.defaultBlockState() : AIR;
            }
            double u = PlazaPlan.unit(dx, 73, dz);
            double tree = Math.sqrt(tx * tx + tz * tz);
            if (tree < 4.5D && u < 0.6D) {
                return Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + (int) (u * 6.6D))
                        .setValue(PinkPetalsBlock.FACING, Direction.from2DDataValue((int) (PlazaPlan.unit(dx, 74, dz) * 4)));
            }
            if (d > 10.5D && u < 0.12D) {
                return Blocks.AMETHYST_CLUSTER.defaultBlockState();
            }
            return u < 0.10D ? Blocks.AZALEA.defaultBlockState() : u < 0.16D ? Blocks.FLOWERING_AZALEA.defaultBlockState()
                    : u < 0.30D ? Blocks.MOSS_CARPET.defaultBlockState() : u < 0.36D ? Blocks.ALLIUM.defaultBlockState()
                    : u < 0.40D ? Blocks.CORNFLOWER.defaultBlockState() : u < 0.52D ? Blocks.SHORT_GRASS.defaultBlockState() : AIR;
        }
        return AIR;
    }
}
