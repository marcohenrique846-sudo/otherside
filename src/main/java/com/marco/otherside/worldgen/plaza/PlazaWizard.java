package com.marco.otherside.worldgen.plaza;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.ArcaneKeyholeBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

import javax.annotation.Nullable;

/**
 * 1.77.0: the mage's secret on the Fountain Island.
 * <ul>
 *   <li><b>The old well</b> at the south-west, across the island from the lake: a roofed stone well with a ladder down to
 *       a niche above the water, and in it a chest with the Archmage's Key.</li>
 *   <li><b>The keyhole</b> in the middle of the lake pavilion's floor: the nine stones of a hatch ({@link ArcaneKeyholeBlock}),
 *       over a stair already waiting: slabs winding round a pillar, half a block a step, {@link #STEPS} of them.</li>
 *   <li><b>The mage's room</b> under the lake: an eight-sided study of dark stone and bookshelves under a ceiling of
 *       little lights, the stair coming down its middle, and the chest with the Archmage's attire.</li>
 * </ul>
 */
public final class PlazaWizard {

    private static final int G = PlazaPlan.G;
    /** The old well's middle. */
    public static final int WELL_X = -52;
    public static final int WELL_Z = 52;
    /** Heights (from the ground) of the room's floor blocks, of its lowest air and of its ceiling. */
    public static final int ROOM_FLOOR = -17;
    public static final int ROOM_CEILING = -10;
    /** The stair's steps: the last stands on the room's floor. */
    public static final int STEPS = 33;
    /** The eight places round the pillar, in the order the stair takes them (and the hatch's stones sink). */
    public static final int[][] RING = {{0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}};

    public static final ResourceKey<LootTable> WELL_LOOT = loot("chests/old_well");
    public static final ResourceKey<LootTable> ROOM_LOOT = loot("chests/mage_room");

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState COBBLE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState MOSSY_COBBLE = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
    private static final BlockState BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState MOSSY = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState HANGING_LANTERN = LANTERN.setValue(LanternBlock.HANGING, true);
    private static final BlockState ROOF = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState ROOF_SLAB = Blocks.DARK_OAK_SLAB.defaultBlockState();
    private static final BlockState DEEP_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState DEEP_TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState CRACKED_DEEP = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState POLISHED = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState LID = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState LID_CORNER = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    private static final BlockState FROGLIGHT = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    private static final BlockState AMETHYST = Blocks.AMETHYST_BLOCK.defaultBlockState();
    private static final BlockState BOOKS = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState LOG = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState SKY = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState CARPET = Blocks.PURPLE_CARPET.defaultBlockState();
    private static final BlockState CARPET_EDGE = Blocks.MAGENTA_CARPET.defaultBlockState();

    private PlazaWizard() {
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    /** What the chest at a place holds (null: not one of these chests). */
    @Nullable
    public static ResourceKey<LootTable> lootAt(int x, int y, int z) {
        if (x == WELL_X && z == WELL_Z + 2 && y == G - 7) {
            return WELL_LOOT;
        }
        if (x == PlazaLake.PAVILION_X && z == PlazaLake.PAVILION_Z - 5 && y == G + ROOM_FLOOR + 1) {
            return ROOM_LOOT;
        }
        return null;
    }

    /** What a hatch stone at (dx, dz) from the keyhole leaves when it sinks: the stair's first step, or the open hole. */
    public static BlockState opened(int dx, int dz) {
        return dx == RING[0][0] && dz == RING[0][1] ? step(1) : AIR;
    }

    /** The stair's step {@code k} (from 1): a slab, low in its block on odd steps and high on even ones. */
    private static BlockState step(int k) {
        return Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, (k & 1) == 1 ? SlabType.BOTTOM : SlabType.TOP);
    }

    /** What stands at a block: a block, AIR for an opening, or null where the island is left as it is. */
    static BlockState at(int x, int y, int z) {
        int h = y - G;
        BlockState s = under(x - PlazaLake.PAVILION_X, h, z - PlazaLake.PAVILION_Z);
        return s != null ? s : well(x - WELL_X, h, z - WELL_Z);
    }

    // --- The hatch, the stair and the room under the pavilion
    private static BlockState under(int dx, int h, int dz) {
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        int out = Math.max(ax, az);
        if (h > 0 || h < ROOM_FLOOR || out > 7) {
            return null;
        }
        if (h == 0) {
            if (out > 1) {
                return null;
            }
            if (out == 0) {
                return OtherSide.ARCANE_KEYHOLE.get().defaultBlockState();
            }
            return ax == 1 && az == 1 ? LID_CORNER : LID;
        }
        boolean inside = out <= 6 && ax + az <= 9;
        boolean shell = !inside && ax + az <= 11;
        if (out <= 1 && h > ROOM_FLOOR) {
            return stair(dx, h, dz);
        }
        if (h > ROOM_CEILING) {
            // the shaft's wall
            if (out == 2) {
                double u = PlazaPlan.unit(dx, h, dz);
                return u < 0.18D ? CRACKED_DEEP : DEEP_BRICKS;
            }
            return null;
        }
        if (!inside && !shell) {
            return null;
        }
        if (h == ROOM_FLOOR) {
            if (shell) {
                return DEEP_BRICKS;
            }
            double r = Math.sqrt(dx * dx + dz * dz);
            return r > 5.2D ? DEEP_TILES : r < 2.2D ? POLISHED : PlazaPlan.unit(dx, h, dz) < 0.11D ? Blocks.SPRUCE_PLANKS.defaultBlockState() : PLANKS;
        }
        if (h == ROOM_CEILING) {
            if (out == 2) {
                return AMETHYST; // a violet ring round the stair's mouth
            }
            return PlazaPlan.unit(dx, 61, dz) < 0.09D ? FROGLIGHT : SKY;
        }
        return shell ? wall(dx, h, dz) : furnishing(dx, h - ROOM_FLOOR, dz);
    }

    private static BlockState stair(int dx, int h, int dz) {
        if (dx == 0 && dz == 0) {
            if (h == -1) {
                return Blocks.SOUL_LANTERN.defaultBlockState();
            }
            return Math.floorMod(h, 4) == 0 ? FROGLIGHT : POLISHED;
        }
        for (int k = 2; k <= STEPS; k++) {
            int[] c = RING[(k - 1) % RING.length];
            if (c[0] == dx && c[1] == dz && h == -(k / 2)) {
                return step(k);
            }
        }
        return AIR;
    }

    /** The room's outer wall: a dark foot, shelves, a band of amethyst and a trim; wooden posts at its eight corners. */
    private static BlockState wall(int dx, int h, int dz) {
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        int up = h - ROOM_FLOOR; // 1..6
        boolean corner = ax + az >= 10 && Math.max(ax, az) == 7 || ax == 5 && az == 5;
        if (corner) {
            return LOG;
        }
        double u = PlazaPlan.unit(dx, h, dz);
        return switch (up) {
            case 1 -> u < 0.2D ? CRACKED_DEEP : DEEP_TILES;
            case 2, 3, 4 -> u < 0.08D ? PLANKS : BOOKS;
            case 5 -> (ax + az) % 3 == 0 ? FROGLIGHT : AMETHYST;
            default -> POLISHED;
        };
    }

    /** What stands in the room, {@code up} blocks over its floor's block (1: standing on the floor). */
    private static BlockState furnishing(int dx, int up, int dz) {
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        // pilasters standing out from the walls, for depth between the shelves
        if (ax == 6 && az == 3 || ax == 3 && az == 6) {
            return up == 6 ? POLISHED : up == 1 ? DEEP_BRICKS : Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
        }
        // lamps hung on chains
        if (ax == 3 && az == 3) {
            if (up == 6) {
                return Blocks.CHAIN.defaultBlockState();
            }
            if (up == 5) {
                return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            }
        }
        if (up > 2) {
            return AIR;
        }
        if (dz == -5 && ax <= 2) {
            // the attire's chest against the north wall, candles beside it
            if (ax == 0) {
                return up == 1 ? Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH) : AIR;
            }
            if (ax == 2) {
                return up == 1 ? Blocks.PURPLE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true) : AIR;
            }
        }
        if (up == 1) {
            if (dx == -5 && dz == 0) {
                return Blocks.ENCHANTING_TABLE.defaultBlockState();
            }
            if (dx == 5 && dz == 0) {
                return Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST);
            }
            if (dx == 4 && dz == 4) {
                return Blocks.BREWING_STAND.defaultBlockState();
            }
            if (dx == -4 && dz == 4) {
                return Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
            }
            if (ax == 4 && dz == -4) {
                return AMETHYST;
            }
            if (dx == 2 && dz == 6 || dx == -2 && dz == 6) {
                return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true);
            }
            double r = Math.sqrt(dx * dx + dz * dz);
            if (r >= 2.4D && r <= 4.1D) {
                return r > 3.4D ? CARPET_EDGE : CARPET;
            }
        }
        if (up == 2 && ax == 4 && dz == -4) {
            return Blocks.AMETHYST_CLUSTER.defaultBlockState();
        }
        return AIR;
    }

    // --- The old well
    private static BlockState well(int dx, int h, int dz) {
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        int out = Math.max(ax, az);
        if (out > 4 || h < -9 || h > 9) {
            return null;
        }
        double u = PlazaPlan.unit(dx + WELL_X, h + 71, dz + WELL_Z);
        // the niche over the water on the south side, its chest and the lamp above it
        if (dx == 0 && dz == 2 && (h == -7 || h == -6)) {
            return h == -7 ? Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH) : HANGING_LANTERN;
        }
        if (dx == 0 && dz == 2 && h == -5) {
            return BRICKS; // (the lamp's hold)
        }
        if (dx == 0 && dz == 3 && h <= -6) {
            return STONE;
        }
        // the ladder up the north side
        if (dx == 0 && dz == -1 && h >= -8 && h <= 1) {
            return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH)
                    .setValue(BlockStateProperties.WATERLOGGED, h == -8);
        }
        if (h <= 0) {
            if (out <= 1) {
                return h == -9 ? MOSSY_COBBLE : h == -8 ? WATER : AIR;
            }
            if (out == 2) {
                if (h == 0) {
                    return u < 0.15D ? MOSSY : BRICKS;
                }
                // mossy at the foot, cleaner toward the top
                double damp = -h / 9.0D;
                return u < damp * 0.7D ? MOSSY_COBBLE : u < damp ? COBBLE : u < 0.9D ? BRICKS : CRACKED;
            }
            if (out == 3 && h == 0) {
                return u < 0.3D ? MOSSY_COBBLE : u < 0.55D ? COBBLE : u < 0.75D ? Blocks.GRAVEL.defaultBlockState() : BRICKS;
            }
            return null;
        }
        // the rim: a block high, to be jumped onto
        if (h == 1 && out == 2) {
            return u < 0.2D ? MOSSY : ax == 2 && az == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : BRICKS;
        }
        if (h >= 2 && h <= 4 && ax == 2 && az == 2) {
            return FENCE;
        }
        // the roof: eaves of slabs stepping up to a point, a lamp hung under it
        if (h == 4 && out == 0) {
            return HANGING_LANTERN;
        }
        if (h == 5) {
            return out <= 2 ? ROOF : out == 3 ? ROOF_SLAB : AIR;
        }
        if (h == 6) {
            return out <= 1 ? ROOF : out == 2 ? ROOF_SLAB : AIR;
        }
        if (h == 7) {
            return out == 0 ? ROOF : out == 1 ? ROOF_SLAB : AIR;
        }
        // a lamp on a post at each corner of the clearing
        if (ax == 4 && az == 4 && h <= 3) {
            return h == 1 ? Blocks.COBBLESTONE_WALL.defaultBlockState() : h == 2 ? FENCE : LANTERN;
        }
        return AIR;
    }
}
