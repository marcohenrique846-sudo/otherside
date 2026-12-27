package com.marco.otherside.hearth.village;

import com.marco.otherside.hearth.village.VillagePlan.Kind;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 1.86.0: the buildings of a Hearthlands village, drawn on a {@link Canvas} for each kind and tier. Built by the rules of
 * {@code construcao-minecraft}: plans of rectangles that overlap, roofs first in mind (each part its own odd height, the
 * towers the tallest), log posts and beams framing every wall, an upper floor jutting out over the lower, windows one by
 * two with shutters, base courses of stone flecked with a second stone, chimneys with a campfire, lanterns, flowers.
 */
public final class VillageBuilds {

    /** Something blocks can be put on: a canvas, or the world (the street lamps). */
    @FunctionalInterface
    public interface Put {
        void put(int x, int y, int z, BlockState state);
    }

    private VillageBuilds() {
    }

    /** The building of {@code lot} at {@code tier}, drawn facing north. */
    public static Canvas draw(VillagePlan.Lot lot, int tier, Style style, long seed) {
        Canvas c = new Canvas(lot.localW(), lot.localD(), style, seed * 1000003L + lot.id());
        if (tier <= 0) {
            return c;
        }
        switch (lot.kind()) {
            case PLAZA -> plaza(c, tier);
            case HOUSE -> house(c, tier, Kind.HOUSE);
            case SMITH -> smith(c, tier);
            case MARKET -> market(c, tier);
            case TAVERN -> house(c, tier + 1, Kind.TAVERN);
            case LIBRARY -> house(c, tier + 1, Kind.LIBRARY);
            case CHAPEL -> chapel(c, tier);
            case HALL -> hall(c, tier);
            case TOWER -> tower(c, tier);
            case FARM -> farm(c, tier);
            case PEN -> pen(c, tier);
        }
        return c;
    }

    // ------------------------------------------------------------------ frame, walls, roofs

    /**
     * Storeys over the box {@code [x0, x1] x [z0, z1]}: a base course of stone, log posts at the corners and every four
     * blocks, beams at each floor, infill between, windows in the middle of each bay. With {@code front} and {@code back}
     * the upper floors stick out one block at the front and the back, on brackets.
     *
     * <p>1.95.0: {@code part} is a piece set against another (a tower at a house's front): it has no windows, shutters or
     * planters in its back wall, which is the other piece's inside, and no shutters at its sides, which would cut into the
     * other's walls. The way up is no longer drawn here ({@link #flight}, {@link #ladder}).
     */
    static void storeys(Canvas c, int x0, int z0, int x1, int z1, int floors, int h, boolean front, boolean back, boolean part, int doorX, Block lower,
                        Block upper) {
        Style s = c.style;
        for (int f = 0; f < floors; f++) {
            int yb = f * h;
            int oz0 = front && f > 0 ? z0 - 1 : z0;
            int oz1 = back && f > 0 ? z1 + 1 : z1;
            Block infill = f == 0 ? lower : upper;
            c.fill(x0 + 1, yb, oz0 + 1, x1 - 1, yb, oz1 - 1, s.floor.defaultBlockState());
            for (int y = yb + 1; y < yb + h; y++) {
                c.fill(x0 + 1, y, oz0 + 1, x1 - 1, y, oz1 - 1, Blocks.AIR.defaultBlockState());
            }
            for (int x = x0; x <= x1; x++) {
                for (int z = oz0; z <= oz1; z++) {
                    if (x != x0 && x != x1 && z != oz0 && z != oz1) {
                        continue;
                    }
                    boolean xWall = z == oz0 || z == oz1;
                    boolean post = (x == x0 || x == x1) && (z == oz0 || z == oz1)
                            || xWall && (x - x0) % 4 == 0 || !xWall && (z - oz0) % 4 == 0;
                    for (int y = yb; y < yb + h; y++) {
                        BlockState state;
                        if (post) {
                            state = Canvas.axis(s.post, Direction.Axis.Y);
                        } else if (y == yb + h - 1 || y == yb && f > 0) {
                            state = Canvas.axis(s.post, xWall ? Direction.Axis.X : Direction.Axis.Z);
                        } else if (y == yb) {
                            state = c.stone(x, y, z);
                        } else {
                            state = infill.defaultBlockState();
                        }
                        c.set(x, y, z, state);
                    }
                    if (f > 0 && (front && z == oz0 || back && z == oz1) && post && x != x0 && x != x1) {
                        // a bracket under the jutting floor
                        c.set(x, yb - 1, z, Canvas.stairs(s.roofStairs == Blocks.PURPUR_STAIRS ? Blocks.DARK_OAK_STAIRS : s.roofStairs,
                                z == oz0 ? Direction.SOUTH : Direction.NORTH, true));
                    }
                }
            }
            // windows: the middle of each bay, one by two, with shutters where the bay is wide enough
            windows(c, x0, oz0, x1, oz0, yb, Direction.NORTH, f == 0 ? doorX : Integer.MIN_VALUE, true);
            if (!part) {
                windows(c, x0, oz1, x1, oz1, yb, Direction.SOUTH, Integer.MIN_VALUE, true);
            }
            windows(c, x0, oz0, x0, oz1, yb, Direction.WEST, Integer.MIN_VALUE, !part);
            windows(c, x1, oz0, x1, oz1, yb, Direction.EAST, Integer.MIN_VALUE, !part);
            // a tie beam across, and a lantern hanging from it
            int cz = (oz0 + oz1) / 2;
            int cx = (x0 + x1) / 2;
            for (int x = x0 + 1; x < x1; x++) {
                c.set(x, yb + h - 1, cz, Canvas.axis(s.post, Direction.Axis.X));
            }
            c.set(cx, yb + h - 2, cz, Canvas.lantern(true));
        }
        if (doorX != Integer.MIN_VALUE) {
            c.door(doorX, 1, z0, s.door, Direction.SOUTH);
            c.set(doorX, 0, z0 - 1, Canvas.stairs(stairsOf(s.base), Direction.SOUTH, false));
        }
    }

    /**
     * 1.95.0: a flight of five steps up from the floor at {@code yb} to the one above, along a wall: the first step at
     * {@code (x, yb + 1, z)}, climbing east. The floor above is opened over it and railed on the side of {@code rail}
     * (0: no rail, another flight stands right over this one).
     */
    static void flight(Canvas c, int x, int yb, int z, int rail, boolean last) {
        Block steps = c.style.roofStairs == Blocks.SPRUCE_STAIRS || c.style.roofStairs == Blocks.DARK_OAK_STAIRS ? c.style.roofStairs : Blocks.DARK_OAK_STAIRS;
        for (int i = 0; i < 5; i++) {
            c.set(x + i, yb + 1 + i, z, Canvas.stairs(steps, Direction.EAST, false));
            if (i > 0 && i < 4) {
                c.set(x + i, yb + 5, z, Blocks.AIR.defaultBlockState());
            }
            if (i < 4) {
                c.set(x + i, yb + 6, z + rail, c.style.fence.defaultBlockState());
            }
        }
        if (last) {
            c.set(x, yb + 6, z, c.style.fence.defaultBlockState());
        }
    }

    /** 1.95.0: a ladder from {@code y0} to {@code y1}, its back to a wall made whole behind it. */
    static void ladder(Canvas c, int x, int z, int y0, int y1, Direction facing, Block wall) {
        for (int y = y0; y <= y1; y++) {
            BlockState behind = c.get(x - facing.getStepX(), y, z - facing.getStepZ());
            if (behind == null || !behind.isSolid() || behind.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) {
                c.set(x - facing.getStepX(), y, z - facing.getStepZ(), wall.defaultBlockState());
            }
            c.set(x, y, z, Canvas.facing(Blocks.LADDER, facing));
        }
    }

    /** 1.95.0: a hearth in the back wall: a fire in a niche of brick, the chimney's breast behind it out to {@code back}. */
    static void hearth(Canvas c, int x, int z, int back) {
        for (int xx = x - 1; xx <= x + 1; xx++) {
            for (int zz = z; zz <= back; zz++) {
                for (int y = 0; y <= 3; y++) {
                    c.set(xx, y, zz, ((xx + y) % 3 == 0 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
                }
            }
            if (xx != x) {
                c.set(xx, 4, back, Canvas.stairs(Blocks.BRICK_STAIRS, xx < x ? Direction.EAST : Direction.WEST, false));
            }
        }
        for (int zz = z + 1; zz < back; zz++) {
            c.set(x, 4, zz, Blocks.BRICKS.defaultBlockState());
        }
        c.set(x, 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.SIGNAL_FIRE, false));
        c.set(x, 2, z, Blocks.AIR.defaultBlockState());
    }

    /** Windows along one wall from {@code (ax, az)} to {@code (bx, bz)}, facing {@code out}. */
    private static void windows(Canvas c, int ax, int az, int bx, int bz, int yb, Direction out, int doorX, boolean dressed) {
        boolean alongX = az == bz;
        int a = alongX ? ax : az;
        int b = alongX ? bx : bz;
        for (int bay = a; bay < b; bay += 4) {
            int end = Math.min(bay + 4, b);
            int cells = end - bay - 1;
            if (cells <= 0) {
                continue;
            }
            int p = bay + (cells + 1) / 2;
            if (doorX != Integer.MIN_VALUE && alongX && Math.abs(p - doorX) <= 1) {
                continue;
            }
            int x = alongX ? p : ax;
            int z = alongX ? az : p;
            BlockState pane = (c.style == Style.VIOLET ? Blocks.PURPLE_STAINED_GLASS_PANE : Blocks.GLASS_PANE).defaultBlockState();
            c.set(x, yb + 1, z, pane);
            c.set(x, yb + 2, z, pane);
            if (cells >= 3 && dressed) {
                int ox = out.getStepX();
                int oz = out.getStepZ();
                for (int side : new int[]{-1, 1}) {
                    int sx = alongX ? p + side : ax;
                    int sz = alongX ? az : p + side;
                    c.set(sx + ox, yb + 1, sz + oz, Canvas.shutter(c.style.trapdoor, out));
                    c.set(sx + ox, yb + 2, sz + oz, Canvas.shutter(c.style.trapdoor, out));
                }
                if (yb == 0) {
                    // a planter under the ground-floor window
                    c.set(x + ox, 0, z + oz, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
                }
            }
        }
    }

    /**
     * A gable roof over {@code [x0, x1] x [z0, z1]}, the eaves one block out, the first row level with the top beams at
     * {@code y}; the ridge runs along x ({@code alongX}) or along z. Returns the ridge's height.
     */
    static int roof(Canvas c, int x0, int z0, int x1, int z1, int y, boolean alongX) {
        Style s = c.style;
        int lo = alongX ? z0 : x0;
        int hi = alongX ? z1 : x1;
        int e0 = alongX ? x0 : z0;
        int e1 = alongX ? x1 : z1;
        Direction up = alongX ? Direction.SOUTH : Direction.EAST;
        int top = y;
        for (int i = 0; ; i++) {
            int f = lo - 1 + i;
            int b = hi + 1 - i;
            int yy = y + i;
            if (f > b) {
                break;
            }
            top = yy;
            for (int e = e0 - 1; e <= e1 + 1; e++) {
                if (f == b) {
                    put(c, alongX, e, yy, f, Canvas.slab(s.roofSlab, false));
                    put(c, alongX, e, yy - 1, f, s.roofFull.defaultBlockState());
                } else {
                    put(c, alongX, e, yy, f, Canvas.stairs(s.roofStairs, up, false));
                    put(c, alongX, e, yy, b, Canvas.stairs(s.roofStairs, up.getOpposite(), false));
                    if (i > 0 && f + 1 <= b - 1 && (e == e0 || e == e1)) {
                        for (int g = f + 1; g <= b - 1; g++) {
                            put(c, alongX, e, yy, g, s.upper.defaultBlockState());
                        }
                    }
                }
            }
            if (i == 0) {
                // a trim of upside-down stairs under the gable eaves
                for (int g = f + 1; g <= b - 1; g++) {
                    put(c, alongX, e0 - 1, yy - 1, g, Canvas.stairs(s.roofStairs, alongX ? Direction.EAST : Direction.SOUTH, true));
                    put(c, alongX, e1 + 1, yy - 1, g, Canvas.stairs(s.roofStairs, alongX ? Direction.WEST : Direction.NORTH, true));
                }
            }
            if (i == 2 && b - f >= 3) {
                // a little window high in each gable
                int mid = (lo + hi) / 2;
                put(c, alongX, e0, yy, mid, Canvas.facing(s.trapdoor, alongX ? Direction.WEST : Direction.NORTH));
                put(c, alongX, e1, yy, mid, Canvas.facing(s.trapdoor, alongX ? Direction.EAST : Direction.SOUTH));
                put(c, alongX, e0, yy, mid, Blocks.GLASS_PANE.defaultBlockState());
                put(c, alongX, e1, yy, mid, Blocks.GLASS_PANE.defaultBlockState());
            }
        }
        return top;
    }

    /** {@code roof}'s put, with x and z swapped when the ridge runs along z (the states drawn for along x turn with it). */
    private static void put(Canvas c, boolean alongX, int e, int y, int g, BlockState state) {
        if (alongX) {
            c.set(e, y, g, state);
        } else {
            c.set(g, y, e, state);
        }
    }

    /** A hipped roof (four slopes) over a square tower, topped by a spire. */
    static void spire(Canvas c, int x0, int z0, int x1, int z1, int y) {
        Style s = c.style;
        int i = 0;
        while (x0 - 1 + i <= x1 + 1 - i && z0 - 1 + i <= z1 + 1 - i) {
            int ax = x0 - 1 + i;
            int bx = x1 + 1 - i;
            int az = z0 - 1 + i;
            int bz = z1 + 1 - i;
            int yy = y + i;
            if (ax == bx || az == bz) {
                c.fill(ax, yy, az, bx, yy, bz, s.roofFull.defaultBlockState());
                c.set((ax + bx) / 2, yy + 1, (az + bz) / 2, Blocks.LIGHTNING_ROD.defaultBlockState());
                return;
            }
            for (int x = ax; x <= bx; x++) {
                c.set(x, yy, az, Canvas.stairs(s.roofStairs, Direction.SOUTH, false));
                c.set(x, yy, bz, Canvas.stairs(s.roofStairs, Direction.NORTH, false));
            }
            for (int z = az + 1; z < bz; z++) {
                c.set(ax, yy, z, Canvas.stairs(s.roofStairs, Direction.EAST, false));
                c.set(bx, yy, z, Canvas.stairs(s.roofStairs, Direction.WEST, false));
            }
            if (i > 0) {
                c.fill(ax + 1, yy - 1, az + 1, bx - 1, yy - 1, bz - 1, s.roofFull.defaultBlockState());
            }
            i++;
        }
    }

    /** A chimney of brick against the back wall, out through the roof, a campfire smoking on top. */
    static void chimney(Canvas c, int x, int z, int ridge) {
        for (int y = 0; y <= ridge + 1; y++) {
            c.set(x, y, z, (y % 5 == 4 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
        }
        c.set(x, ridge + 2, z, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.SIGNAL_FIRE, false));
    }

    private static Block stairsOf(Block block) {
        if (block == Blocks.COBBLESTONE) {
            return Blocks.COBBLESTONE_STAIRS;
        }
        if (block == Blocks.STONE_BRICKS) {
            return Blocks.STONE_BRICK_STAIRS;
        }
        if (block == Blocks.SANDSTONE) {
            return Blocks.SANDSTONE_STAIRS;
        }
        if (block == Blocks.MUD_BRICKS) {
            return Blocks.MUD_BRICK_STAIRS;
        }
        return Blocks.COBBLESTONE_STAIRS;
    }

    // ------------------------------------------------------------------ yards and small things

    /** The ground of the lot: a path from the door to the road, flowers and bushes in clusters, a lantern on a post. */
    static void yard(Canvas c, int doorX, int z0, boolean fenced) {
        Style s = c.style;
        for (int z = 0; z < z0; z++) {
            c.set(doorX, -1, z, (c.hash(doorX, -1, z) < 25 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState());
        }
        Block[] flowers = flowers(s);
        for (int x = 0; x < c.w; x++) {
            for (int z = 0; z < c.d; z++) {
                if (c.has(x, 0, z) || Math.abs(x - doorX) <= 1 && z < z0) {
                    continue;
                }
                // flowers in patches: a coarse cell decides the kind, a fine hash thins them
                int cell = c.hash(x / 3, 7, z / 3);
                if (cell < 30 && c.hash(x, 0, z) < 45) {
                    c.tall(x, 0, z, flowers[cell % flowers.length]);
                } else if (cell > 88 && c.hash(x, 1, z) < 50) {
                    c.set(x, 0, z, Blocks.SHORT_GRASS.defaultBlockState());
                }
            }
        }
        if (fenced) {
            for (int x = 0; x < c.w; x++) {
                if (x != doorX) {
                    c.set(x, 0, 0, s.fence.defaultBlockState());
                    c.clear(x, 1, 0);
                }
            }
            c.set(doorX, 0, 0, Canvas.facing(s.gate, Direction.NORTH));
            c.set(doorX + 1, 1, 0, Canvas.lantern(false));
            c.set(doorX - 1, 1, 0, Canvas.lantern(false));
        } else {
            for (int side : new int[]{2, -2}) {
                // by the path, where nothing stands
                BlockState there = c.get(doorX + side, 0, 1);
                if (there == null || there.canBeReplaced() || there.getBlock() instanceof net.minecraft.world.level.block.BushBlock) {
                    c.set(doorX + side, 0, 1, s.fence.defaultBlockState());
                    c.set(doorX + side, 1, 1, Canvas.lantern(false));
                    break;
                }
            }
        }
    }

    private static Block[] flowers(Style s) {
        return switch (s) {
            case VIOLET -> new Block[]{Blocks.ALLIUM, Blocks.LILAC, Blocks.PINK_TULIP, Blocks.ALLIUM};
            case DESERT -> new Block[]{Blocks.DEAD_BUSH, Blocks.DEAD_BUSH};
            case SNOWY, TAIGA -> new Block[]{Blocks.FERN, Blocks.LARGE_FERN, Blocks.CORNFLOWER};
            case SAVANNA -> new Block[]{Blocks.DANDELION, Blocks.TALL_GRASS, Blocks.ORANGE_TULIP};
            default -> new Block[]{Blocks.POPPY, Blocks.DANDELION, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.ROSE_BUSH};
        };
    }

    /** A small tree: a trunk and a ball of leaves (persistent, so it never decays). */
    static void tree(Canvas c, int x, int z, int height) {
        Block log = c.style == Style.VIOLET ? Blocks.BIRCH_LOG : c.style == Style.TAIGA || c.style == Style.SNOWY ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG;
        Block leaves = c.style == Style.VIOLET ? com.marco.otherside.OtherSide.VIOLET_BIRCH_LEAVES.get()
                : c.style == Style.TAIGA || c.style == Style.SNOWY ? Blocks.SPRUCE_LEAVES : Blocks.OAK_LEAVES;
        BlockState l = leaves.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int r = dx * dx + dz * dz + dy * dy * 2;
                    if (r <= 5 && !(Math.abs(dx) == 2 && Math.abs(dz) == 2)) {
                        c.add(x + dx, height + dy, z + dz, l);
                    }
                }
            }
        }
        c.add(x, height + 2, z, l);
        for (int y = 0; y < height + 1; y++) {
            c.set(x, y, z, Canvas.axis(log, Direction.Axis.Y));
        }
    }

    /** A table (a fence and a pressure plate) with two chairs. */
    static void table(Canvas c, int x, int y, int z) {
        c.set(x, y, z, c.style.fence.defaultBlockState());
        c.set(x, y + 1, z, Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
        Block chair = c.style.roofStairs == Blocks.PURPUR_STAIRS || c.style.roofStairs == Blocks.BRICK_STAIRS
                || c.style.roofStairs == Blocks.DEEPSLATE_TILE_STAIRS || c.style.roofStairs == Blocks.RED_SANDSTONE_STAIRS
                ? Blocks.DARK_OAK_STAIRS : c.style.roofStairs;
        c.set(x - 1, y, z, Canvas.stairs(chair, Direction.WEST, false));
        c.set(x + 1, y, z, Canvas.stairs(chair, Direction.EAST, false));
    }

    // ------------------------------------------------------------------ houses (and the tavern, the library)

    static void house(Canvas c, int tier, Kind kind) {
        Style s = c.style;
        // 1.87.0: three kinds of house, fixed for each lot: the long house (ridge along the street, a corner tower when
        // it grows), the street gable (its gable to the street, a porch) and the stone cottage (stone below, a woodshed)
        int variant = c.hash(0, 77, 0) % 3;
        int x0;
        int z0;
        int x1;
        int z1;
        int floors;
        int door;
        boolean jetty;
        switch (Math.min(tier, 4)) {
            case 1 -> {
                x0 = 3;
                z0 = 4;
                x1 = 9;
                z1 = 9;
                floors = 1;
                door = 5;
                jetty = false;
            }
            case 2 -> {
                x0 = 2;
                z0 = 3;
                x1 = 10;
                z1 = 9;
                floors = 2;
                door = 5;
                jetty = true;
            }
            default -> {
                // the great house, and the manor a floor higher (three floors, its corner tower four)
                x0 = 1;
                z0 = 5;
                x1 = 11;
                z1 = 11;
                floors = tier >= 4 ? 3 : 2;
                door = 3;
                jetty = true;
            }
        }
        int h = 5;
        Block lower = variant == 2 ? s.base : s.lower;
        // 1.95.0: the great houses jut out at the front only, so their stairs and their chimney stand against one wall
        boolean back = jetty && tier < 3;
        storeys(c, x0, z0, x1, z1, floors, h, jetty, back, false, door, lower, s.upper);
        int rz0 = jetty ? z0 - 1 : z0;
        int rz1 = back ? z1 + 1 : z1;
        boolean alongX = variant != 1 || tier >= 3;
        int ridge = roof(c, x0, rz0, x1, rz1, floors * h - 1, alongX);
        if (tier >= 2) {
            hearth(c, x1 - 2, z1, rz1 + 1);
            chimney(c, x1 - 2, rz1 + 1, ridge - 1);
        }
        if (variant == 1 && tier <= 2) {
            porch(c, door, z0);
        }
        if (variant == 2 && tier <= 2) {
            woodshed(c, x1 + 1, z0 + 1);
        }
        if (tier >= 3) {
            // a tower at the front corner, the tallest part, with its own spire (one floor more on a manor); its back wall
            // is the house's own front wall, so it takes nothing from the rooms
            int tx0 = 7;
            int tz0 = 1;
            int tx1 = 11;
            int tz1 = 5;
            int tf = floors + 1;
            storeys(c, tx0, tz0, tx1, tz1, tf, h, false, false, true, Integer.MIN_VALUE, lower, s.upper);
            // a way through from the house into the tower, on every floor
            for (int f = 0; f < floors; f++) {
                for (int y = 1; y <= 2; y++) {
                    c.set(9, f * h + y, tz1, Blocks.AIR.defaultBlockState());
                }
            }
            // and a ladder from there to its top room
            ladder(c, 8, 2, (floors - 1) * h + 1, floors * h, Direction.EAST, s.upper);
            c.set(10, 1, 2, Canvas.facing(Blocks.BARREL, Direction.UP));
            c.set(10, 2, 2, Blocks.POTTED_FERN.defaultBlockState());
            c.set(10, floors * h + 1, 2, Canvas.facing(Blocks.CHEST, Direction.WEST));
            c.set(10, floors * h + 1, 4, Blocks.BOOKSHELF.defaultBlockState());
            c.set(8, floors * h + 1, 4, Canvas.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            if (floors > 2) {
                c.set(10, h + 1, 2, Blocks.BOOKSHELF.defaultBlockState());
                c.set(10, h + 2, 2, Blocks.POTTED_AZURE_BLUET.defaultBlockState());
            }
            spire(c, tx0, tz0, tx1, tz1, tf * h - 1);
        }
        if (tier >= 4) {
            // a balcony two blocks deep along the front of the second floor, railed, on posts, with flowers
            Block slab = s.roofSlab == Blocks.PURPUR_SLAB ? Blocks.DARK_OAK_SLAB : s.roofSlab;
            for (int x = x0; x <= 6; x++) {
                for (int z = rz0 - 2; z < rz0; z++) {
                    c.set(x, h, z, Canvas.slab(slab, true));
                    for (int y = h + 1; y <= h + 3; y++) {
                        c.set(x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
                c.set(x, h + 1, rz0 - 2, s.fence.defaultBlockState());
            }
            c.set(x0, h + 1, rz0 - 1, s.fence.defaultBlockState());
            for (int x : new int[]{x0, 6}) {
                c.fill(x, 0, rz0 - 2, x, h - 1, rz0 - 2, s.fence.defaultBlockState());
            }
            c.set(2, h + 2, rz0 - 2, Blocks.POTTED_RED_TULIP.defaultBlockState());
            c.set(5, h + 2, rz0 - 2, Blocks.POTTED_ALLIUM.defaultBlockState());
            c.door(door, h + 1, rz0, s.door, Direction.SOUTH);
        }
        furnish(c, kind, tier, x0, z0, x1, z1, floors, h, door);
        yard(c, door, Math.max(0, z0 - 1), tier >= 2);
        if (tier == 3) {
            tree(c, 0, 1, 3);
        }
    }

    /**
     * The rooms: what is inside depends on who lives or works there. 1.95.0: laid out anew. From tier 2 on, a stair climbs
     * along the back wall beside the hearth, the same on every floor, and nothing stands in its way, before a door or in
     * the passage to the tower (a GameTest walks every building through).
     */
    static void furnish(Canvas c, Kind kind, int tier, int x0, int z0, int x1, int z1, int floors, int h, int door) {
        Style s = c.style;
        int cx = (x0 + x1) / 2;
        int west = x0 + 1;
        int east = x1 - 1;
        int front = z0 + 1;
        int back = z1 - 1;
        if (floors == 1) {
            // one room: a bed, a chest, the stove, a table
            c.bed(east - 1, 1, back, bed(s), Direction.EAST);
            c.set(west, 1, back, Blocks.CRAFTING_TABLE.defaultBlockState());
            c.set(west + 1, 1, back, Canvas.facing(Blocks.FURNACE, Direction.NORTH));
            c.set(west, 1, back - 2, Canvas.facing(Blocks.CHEST, Direction.EAST));
            table(c, east - 1, 1, front + 1);
            c.set(east, 1, front, Blocks.POTTED_AZURE_BLUET.defaultBlockState());
            return;
        }
        int steps = x0 + 2;
        for (int f = 0; f < floors - 1; f++) {
            flight(c, steps, f * h, back, -1, f == floors - 2);
        }
        ground(c, kind, west, east, front, back, cx, steps, tier);
        for (int f = 1; f < floors; f++) {
            upstairs(c, kind, west, east, front, back, cx, f * h + 1, f, tier);
        }
    }

    /** The ground floor of a house of two floors or more: the hearth at the back right, the stair at the back left. */
    private static void ground(Canvas c, Kind kind, int west, int east, int front, int back, int cx, int steps, int tier) {
        Style s = c.style;
        int middle = back - 2;
        switch (kind) {
            case TAVERN -> {
                // the bar along the east wall, casks under the stair, tables before the fire
                for (int z = back - 1; z <= back; z++) {
                    c.set(east, 1, z, Canvas.facing(Blocks.BARREL, Direction.WEST));
                    c.set(east, 2, z, Canvas.facing(Blocks.BARREL, Direction.WEST));
                }
                c.set(east, 1, front, Canvas.facing(Blocks.SMOKER, Direction.WEST));
                c.set(east, 2, front, Blocks.CAKE.defaultBlockState());
                c.set(steps + 2, 1, back, Canvas.facing(Blocks.BARREL, Direction.NORTH));
                c.set(steps + 3, 1, back, Canvas.facing(Blocks.BARREL, Direction.NORTH));
                c.set(steps + 3, 2, back, Canvas.facing(Blocks.BARREL, Direction.NORTH));
                if (tier >= 3) {
                    table(c, west + 2, 1, middle);
                    table(c, east - 2, 1, middle);
                } else {
                    table(c, cx - 1, 1, middle);
                }
            }
            case LIBRARY -> {
                for (int y = 1; y <= 2; y++) {
                    for (int z = front; z <= back - 2; z++) {
                        c.set(west, y, z, Blocks.BOOKSHELF.defaultBlockState());
                    }
                    for (int z = front; z <= back - 1; z++) {
                        c.set(east, y, z, Blocks.BOOKSHELF.defaultBlockState());
                    }
                    c.set(steps + 3, y, back, Blocks.BOOKSHELF.defaultBlockState());
                }
                c.set(steps + 2, 1, back, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                c.set(cx, 1, middle, Canvas.facing(Blocks.LECTERN, Direction.NORTH));
            }
            case SMITH -> {
                c.fill(west, 0, front, east, 0, back, Blocks.POLISHED_ANDESITE.defaultBlockState());
                c.set(steps + 2, 1, back, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
                c.set(steps + 3, 1, back, Blocks.LAVA_CAULDRON.defaultBlockState());
                c.set(east, 1, back, Canvas.facing(Blocks.BLAST_FURNACE, Direction.WEST));
                c.set(east, 1, back - 1, Blocks.SMITHING_TABLE.defaultBlockState());
                c.set(east, 1, front, Canvas.facing(Blocks.CHEST, Direction.WEST));
                c.set(cx, 1, middle, Canvas.facing(Blocks.ANVIL, Direction.EAST));
                c.set(west, 1, front, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                return;
            }
            default -> {
                c.set(steps + 2, 1, back, Canvas.facing(Blocks.BARREL, Direction.NORTH));
                c.set(steps + 3, 1, back, Canvas.facing(Blocks.CHEST, Direction.NORTH));
                c.set(east, 1, back, Blocks.CRAFTING_TABLE.defaultBlockState());
                c.set(east, 1, back - 1, Canvas.facing(Blocks.FURNACE, Direction.WEST));
                c.set(west, 1, front, Blocks.BOOKSHELF.defaultBlockState());
                c.set(west, 2, front, Blocks.POTTED_AZURE_BLUET.defaultBlockState());
                table(c, cx, 1, middle);
                if (tier >= 3) {
                    c.set(cx, 1, front, Blocks.LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                }
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = middle - 1; z <= middle + 1; z++) {
                c.lay(x, 1, z, s.carpet.defaultBlockState());
            }
        }
    }

    /** A floor above: beds and chests (or the library's upper stacks), clear of the stairwell along the back. */
    private static void upstairs(Canvas c, Kind kind, int west, int east, int front, int back, int cx, int y, int f, int tier) {
        Style s = c.style;
        if (tier < 3) {
            // the strip behind the stairwell, under the jutting back wall
            for (int x = west; x <= east - 2; x++) {
                c.set(x, y, back + 1, Blocks.BOOKSHELF.defaultBlockState());
                if (kind == Kind.LIBRARY) {
                    c.set(x, y + 1, back + 1, Blocks.BOOKSHELF.defaultBlockState());
                }
            }
        }
        if (kind == Kind.LIBRARY) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int z = front; z <= front + 1; z++) {
                    c.set(west, y + dy, z, Blocks.BOOKSHELF.defaultBlockState());
                }
                for (int z = front + 1; z <= back - 1; z++) {
                    c.set(east, y + dy, z, Blocks.BOOKSHELF.defaultBlockState());
                }
            }
            if (f == 1) {
                c.set(cx, y, front + 1, Blocks.ENCHANTING_TABLE.defaultBlockState());
            } else {
                table(c, cx, y, front + 1);
            }
            return;
        }
        if (tier < 3) {
            c.bed(west + 1, y, front, bed(s), Direction.WEST);
            c.set(west, y, front + 1, Canvas.facing(Blocks.CHEST, Direction.EAST));
            c.set(west, y, front + 3, Blocks.POTTED_ALLIUM.defaultBlockState());
            c.bed(east - 1, y, front, bed(s), Direction.EAST);
            c.set(east, y, front + 1, Canvas.facing(Blocks.BARREL, Direction.WEST));
            c.set(east, y + 1, front + 1, Blocks.POTTED_FERN.defaultBlockState());
        } else if (f == 1) {
            c.bed(west + 1, y, front + 1, bed(s), Direction.WEST);
            c.bed(east - 1, y, front + 2, bed(s), Direction.EAST);
            c.set(east, y, back - 1, Canvas.facing(Blocks.CHEST, Direction.WEST));
            c.set(east, y, back, Blocks.BOOKSHELF.defaultBlockState());
            c.set(cx, y, front - 1, Blocks.BOOKSHELF.defaultBlockState());
            c.set(cx, y + 1, front - 1, Blocks.POTTED_FERN.defaultBlockState());
            c.set(cx - 1, y, front - 1, Canvas.facing(Blocks.CHEST, Direction.SOUTH));
        } else {
            // the manor's own room under the roof: a bed, a desk and the books
            c.bed(west + 1, y, front, bed(s), Direction.WEST);
            c.set(west, y, front + 1, Canvas.facing(Blocks.CHEST, Direction.EAST));
            for (int z = front + 1; z <= back; z++) {
                c.set(east, y, z, Blocks.BOOKSHELF.defaultBlockState());
            }
            c.set(cx, y, front + 1, Canvas.facing(Blocks.LECTERN, Direction.NORTH));
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = front + 1; z <= front + 2; z++) {
                c.lay(x, y, z, s.carpet.defaultBlockState());
            }
        }
    }

    /** A porch before the door: two posts, a slab roof and a lantern hanging under it. */
    static void porch(Canvas c, int door, int z0) {
        Style s = c.style;
        int z = z0 - 2;
        for (int x : new int[]{door - 1, door + 1}) {
            c.fill(x, 0, z, x, 2, z, s.fence.defaultBlockState());
        }
        for (int x = door - 1; x <= door + 1; x++) {
            for (int zz = z; zz < z0; zz++) {
                c.set(x, 3, zz, Canvas.slab(s.roofSlab, false));
            }
        }
        c.set(door, 2, z, Canvas.lantern(true));
        c.set(door - 1, 0, z0 - 1, Blocks.POTTED_CORNFLOWER.defaultBlockState());
    }

    /** A lean-to woodshed at the side: logs stacked under a slab roof on two posts. */
    static void woodshed(Canvas c, int x, int z) {
        Style s = c.style;
        for (int xx = x; xx <= x + 1; xx++) {
            for (int zz = z; zz <= z + 2; zz++) {
                for (int y = 0; y <= 1; y++) {
                    c.set(xx, y, zz, Canvas.axis(s.post, Direction.Axis.Z));
                }
                c.set(xx, 2, zz, Canvas.slab(s.roofSlab, false));
            }
        }
        c.set(x + 1, 0, z + 3, s.fence.defaultBlockState());
        c.set(x + 1, 1, z + 3, s.fence.defaultBlockState());
        c.set(x + 1, 2, z + 3, Canvas.slab(s.roofSlab, false));
        c.set(x, 0, z + 3, Canvas.axis(s.post, Direction.Axis.Y)); // a stump to split logs on
    }

    private static Block bed(Style s) {
        return switch (s) {
            case VIOLET -> Blocks.PURPLE_BED;
            case TAIGA -> Blocks.GREEN_BED;
            case DESERT -> Blocks.CYAN_BED;
            case SAVANNA -> Blocks.YELLOW_BED;
            case SNOWY -> Blocks.BLUE_BED;
            default -> Blocks.RED_BED;
        };
    }

    // ------------------------------------------------------------------ the forge

    static void smith(Canvas c, int tier) {
        Style s = c.style;
        if (tier == 1) {
            // an open shed on posts: the forge under a roof
            int x0 = 3;
            int z0 = 3;
            int x1 = 9;
            int z1 = 8;
            c.fill(x0, 0, z0, x1, 0, z1, Blocks.COBBLESTONE.defaultBlockState());
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (c.hash(x, 0, z) < 22) {
                        c.set(x, 0, z, Blocks.STONE.defaultBlockState());
                    }
                }
            }
            for (int[] p : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}, {6, z1}}) {
                c.fill(p[0], 1, p[1], p[0], 3, p[1], Canvas.axis(s.post, Direction.Axis.Y));
            }
            for (int x = x0; x <= x1; x++) {
                c.set(x, 4, z0, Canvas.axis(s.post, Direction.Axis.X));
                c.set(x, 4, z1, Canvas.axis(s.post, Direction.Axis.X));
            }
            roof(c, x0, z0, x1, z1, 4, true);
            c.fill(x0 + 1, 1, z1, x1 - 1, 2, z1, s.base.defaultBlockState());
            c.fill(x0 + 1, 3, z1, x1 - 1, 3, z1, Blocks.AIR.defaultBlockState());
            forge(c, x0, z0, x1, z1);
            chimney(c, x1 - 1, z1 + 1, 7);
            c.set(6, 0, z0 - 1, Canvas.stairs(stairsOf(s.base), Direction.SOUTH, false));
            yard(c, 6, z0 - 1, false);
            return;
        }
        house(c, tier == 2 ? 2 : 3, Kind.SMITH);
    }

    private static void forge(Canvas c, int x0, int z0, int x1, int z1) {
        c.set(x0 + 2, 1, z1 - 1, Canvas.facing(Blocks.BLAST_FURNACE, Direction.NORTH));
        c.set(x0 + 3, 1, z1 - 1, Blocks.LAVA_CAULDRON.defaultBlockState());
        c.set(x0 + 4, 1, z1 - 1, Canvas.facing(Blocks.FURNACE, Direction.NORTH));
        c.set(x1 - 1, 1, z1 - 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        c.set((x0 + x1) / 2, 1, (z0 + z1) / 2, Canvas.facing(Blocks.ANVIL, Direction.EAST));
        c.set(x1 - 1, 1, z0 + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        c.set(x0 + 1, 1, z0 + 1, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        c.set(x1 - 2, 1, z0 + 1, Canvas.facing(Blocks.CHEST, Direction.SOUTH));
    }

    // ------------------------------------------------------------------ the market

    static void market(Canvas c, int tier) {
        Style s = c.style;
        Block[] wools = {s.wool, Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL, Blocks.LIME_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.YELLOW_WOOL};
        int[][] stalls = tier == 1 ? new int[][]{{1, 3}, {5, 3}, {9, 3}}
                : new int[][]{{1, 2}, {5, 2}, {9, 2}, {1, 8}, {5, 8}, {9, 8}};
        if (tier >= 3) {
            // a market hall: a roof on log posts over the lot, open on every side, paved level with the street
            for (int x = 0; x <= 12; x++) {
                for (int z = 0; z <= 12; z++) {
                    c.set(x, -1, z, ((x + z) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS).defaultBlockState());
                }
            }
            for (int x = 1; x <= 11; x += 5) {
                for (int z = 1; z <= 11; z += 5) {
                    c.fill(x, 0, z, x, 5, z, Canvas.axis(s.post, Direction.Axis.Y));
                }
            }
            for (int x = 1; x <= 11; x++) {
                for (int z = 1; z <= 11; z += 5) {
                    c.set(x, 6, z, Canvas.axis(s.post, Direction.Axis.X));
                }
            }
            roof(c, 1, 1, 11, 11, 6, true);
            for (int x = 3; x <= 9; x += 6) {
                c.set(x, 5, 6, Blocks.CHAIN.defaultBlockState());
                c.set(x, 4, 6, Canvas.lantern(true));
            }
        } else {
            for (int x = 0; x < c.w; x++) {
                for (int z = 0; z < c.d; z++) {
                    c.set(x, -1, z, (c.noise(x, z, 3) < 0.38D ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState());
                }
            }
        }
        int n = 0;
        for (int[] st : stalls) {
            int x0 = st[0];
            int z0 = st[1];
            Block wool = wools[(n + (int) (c.seed & 3)) % wools.length];
            if (tier < 3) {
                for (int[] p : new int[][]{{0, 0}, {2, 0}, {0, 2}, {2, 2}}) {
                    c.fill(x0 + p[0], 0, z0 + p[1], x0 + p[0], 2, z0 + p[1], s.fence.defaultBlockState());
                }
                for (int x = 0; x <= 2; x++) {
                    for (int z = 0; z <= 2; z++) {
                        c.set(x0 + x, 3, z0 + z, (x == 1 ? Blocks.WHITE_WOOL : wool).defaultBlockState());
                    }
                }
            }
            // the counter and the wares
            boolean front = z0 < 6;
            int cz = front ? z0 : z0 + 2;
            c.set(x0 + 1, 0, cz, Canvas.facing(Blocks.BARREL, Direction.UP));
            c.set(x0, 0, front ? z0 + 2 : z0, Blocks.COMPOSTER.defaultBlockState());
            c.set(x0 + 2, 0, front ? z0 + 2 : z0, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.X));
            c.set(x0 + 1, 1, cz, n % 2 == 0 ? Blocks.MELON.defaultBlockState() : Blocks.PUMPKIN.defaultBlockState());
            n++;
        }
        if (tier < 3) {
            lamp((x, y, z, state) -> c.set(x, y, z, state), 6, -1, 6, Math.min(3, tier + 1), Direction.NORTH, s);
        }
    }

    // ------------------------------------------------------------------ the chapel

    static void chapel(Canvas c, int tier) {
        Style s = c.style;
        int x0 = 3;
        int z0 = 3;
        int x1 = 9;
        int z1 = 11;
        int h = 8;
        storeys(c, x0, z0, x1, z1, 1, h, false, false, false, 6, s.lower, s.upper);
        // tall windows of coloured glass down the sides
        Block glass = s == Style.VIOLET ? Blocks.PURPLE_STAINED_GLASS_PANE : Blocks.LIGHT_BLUE_STAINED_GLASS_PANE;
        for (int z = z0 + 2; z < z1; z += 4) {
            for (int y = 1; y <= 5; y++) {
                c.set(x0, y, z, glass.defaultBlockState());
                c.set(x1, y, z, glass.defaultBlockState());
            }
        }
        int ridge = roof(c, x0, z0, x1, z1, h - 1, false);
        // pews either side of the aisle, the altar at the back
        for (int z = tier >= 2 ? z0 + 3 : z0 + 2; z <= z1 - 3; z += 2) {
            for (int x = x0 + 1; x <= x1 - 1; x++) {
                if (x != 6) {
                    c.set(x, 1, z, Canvas.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
                }
            }
        }
        c.fill(x0 + 2, 1, z1 - 1, x1 - 2, 1, z1 - 1, Blocks.POLISHED_DIORITE.defaultBlockState());
        c.set(6, 2, z1 - 1, Blocks.BREWING_STAND.defaultBlockState());
        c.set(5, 2, z1 - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        c.set(7, 2, z1 - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        for (int z = z0 + 1; z < z1; z++) {
            c.add(6, 1, z, Blocks.RED_CARPET.defaultBlockState());
        }
        if (tier >= 2) {
            // the bell tower before the door: the tallest thing in the village
            int tx0 = 4;
            int tz0 = 1;
            int tx1 = 8;
            int tz1 = 5;
            // four floors of five: a floor above the big houses' corner towers (three floors)
            storeys(c, tx0, tz0, tx1, tz1, 4, 5, false, false, true, 6, s.base, s.lower);
            ladder(c, 5, 4, 1, 15, Direction.NORTH, s.base);
            c.set(6, 1, tz1, Blocks.AIR.defaultBlockState());
            c.set(6, 2, tz1, Blocks.AIR.defaultBlockState());
            // the belfry: open arches on all four sides of the top floor
            for (int i = tx0 + 1; i < tx1; i++) {
                for (int y = 16; y <= 17; y++) {
                    c.set(i, y, tz0, Blocks.AIR.defaultBlockState());
                    c.set(i, y, tz1, Blocks.AIR.defaultBlockState());
                }
            }
            for (int z = tz0 + 1; z < tz1; z++) {
                for (int y = 16; y <= 17; y++) {
                    c.set(tx0, y, z, Blocks.AIR.defaultBlockState());
                    c.set(tx1, y, z, Blocks.AIR.defaultBlockState());
                }
            }
            c.set(6, 18, 3, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING));
            spire(c, tx0, tz0, tx1, tz1, 19);
        }
        yard(c, 6, tier >= 2 ? 0 : z0 - 1, false);
        c.set(6, ridge + 1, z1 - 1, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    // ------------------------------------------------------------------ the town hall

    static void hall(Canvas c, int tier) {
        Style s = c.style;
        int x0 = 1;
        int z0 = 4;
        int x1 = 11;
        int z1 = 11;
        storeys(c, x0, z0, x1, z1, 2, 5, false, false, false, 6, s.base, s.lower);
        roof(c, x0, z0, x1, z1, 9, true);
        flight(c, 3, 0, z1 - 1, -1, true);
        // the long table of the council, a chair to each place, and the speaker's stand
        for (int x = 5; x <= 8; x++) {
            c.set(x, 1, 7, s.fence.defaultBlockState());
            c.set(x, 2, 7, Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
            c.set(x, 1, 6, Canvas.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            c.set(x, 1, 8, Canvas.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
        }
        c.set(10, 1, 7, Canvas.facing(Blocks.LECTERN, Direction.WEST));
        c.set(5, 1, z1 - 1, Canvas.facing(Blocks.BARREL, Direction.NORTH));
        c.set(6, 1, z1 - 1, Canvas.facing(Blocks.CHEST, Direction.NORTH));
        // upstairs: the archive and the mayor's desk
        for (int z = z0 + 1; z <= z1 - 1; z++) {
            c.set(10, 6, z, Blocks.BOOKSHELF.defaultBlockState());
            c.set(10, 7, z, Blocks.BOOKSHELF.defaultBlockState());
        }
        c.set(2, 6, z0 + 1, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        c.set(2, 6, z0 + 2, Canvas.facing(Blocks.CHEST, Direction.EAST));
        table(c, 6, 6, 7);
        // the bell and a lamp, either side of the way in
        c.set(5, 0, 2, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        c.set(5, 1, 2, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.FLOOR));
        c.set(7, 0, 2, s.fence.defaultBlockState());
        c.set(7, 1, 2, Canvas.lantern(false));
        if (tier >= 2) {
            // a turret at each front corner, entered from the hall, a ladder up to its lookout
            for (int tx : new int[]{1, 8}) {
                storeys(c, tx, 1, tx + 3, 4, 3, 5, false, false, true, Integer.MIN_VALUE, s.base, s.lower);
                int in = tx == 1 ? 3 : 9;
                int up = tx == 1 ? 2 : 10;
                for (int y = 1; y <= 2; y++) {
                    c.set(in, y, 4, Blocks.AIR.defaultBlockState());
                }
                ladder(c, up, 3, 1, 10, Direction.NORTH, s.base);
                c.set(up, 11, 2, Canvas.facing(Blocks.BARREL, Direction.UP));
                spire(c, tx, 1, tx + 3, 4, 14);
            }
        }
        yard(c, 6, z0 - 1, false);
    }

    // ------------------------------------------------------------------ the watchtower

    static void tower(Canvas c, int tier) {
        Style s = c.style;
        int r = tier >= 2 ? 3 : 2;
        int x0 = 6 - r;
        int x1 = 6 + r;
        int z0 = 6 - r;
        int z1 = 6 + r;
        int top = tier >= 2 ? 14 : 10;
        for (int y = 0; y < top; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    if (wall) {
                        c.set(x, y, z, corner ? Blocks.STONE_BRICKS.defaultBlockState() : c.stone(x, y, z));
                    } else {
                        c.set(x, y, z, (y == 0 ? s.floor : Blocks.AIR).defaultBlockState());
                    }
                }
            }
        }
        // arrow slits, the door, the ladder, the platform and its battlements
        for (int y = 3; y < top - 1; y += 4) {
            c.set(6, y, z0, Blocks.IRON_BARS.defaultBlockState());
            c.set(x0, y, 6, Blocks.IRON_BARS.defaultBlockState());
            c.set(x1, y, 6, Blocks.IRON_BARS.defaultBlockState());
        }
        c.set(6, 3, z0, s.base.defaultBlockState());
        c.door(6, 1, z0, s.door, Direction.SOUTH);
        // 1.95.0: a floor every five blocks (it was one bare shaft): the guardroom, and lookouts with a lantern to each
        for (int y = 5; y < top - 2; y += 5) {
            c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, s.floor.defaultBlockState());
            c.set(x0 + 1, y + 1, z0 + 1, Canvas.facing(Blocks.BARREL, Direction.UP));
            c.set(6, y - 1, 6, Canvas.lantern(true));
        }
        c.set(6, top - 1, 6, Canvas.lantern(true));
        c.set(x1 - 1, 1, z0 + 1, Canvas.facing(Blocks.CHEST, Direction.WEST));
        c.set(x0 + 1, 1, z0 + 1, Blocks.FLETCHING_TABLE.defaultBlockState());
        c.fill(x0 - 1, top, z0 - 1, x1 + 1, top, z1 + 1, s.floor.defaultBlockState());
        ladder(c, 6, z1 - 1, 1, top, Direction.NORTH, s.base);
        c.set(6, 0, z0 - 1, Canvas.stairs(stairsOf(s.base), Direction.SOUTH, false));
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean edge = x == x0 - 1 || x == x1 + 1 || z == z0 - 1 || z == z1 + 1;
                if (edge) {
                    c.set(x, top + 1, z, (x + z) % 2 == 0 ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            c.set(x, top - 1, z0 - 1, Canvas.stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, true));
            c.set(x, top - 1, z1 + 1, Canvas.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, true));
        }
        for (int z = z0; z <= z1; z++) {
            c.set(x0 - 1, top - 1, z, Canvas.stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
            c.set(x1 + 1, top - 1, z, Canvas.stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
        }
        c.set(x0 - 1, top + 2, z0 - 1, Canvas.lantern(false));
        c.set(x1 + 1, top + 2, z1 + 1, Canvas.lantern(false));
        if (tier >= 2) {
            // a little roof on posts over the platform, a bell under it
            for (int[] p : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) {
                c.fill(p[0], top + 1, p[1], p[0], top + 3, p[1], s.fence.defaultBlockState());
            }
            spire(c, x0, z0, x1, z1, top + 4);
            c.set(6, top + 3, 6, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING));
        }
        yard(c, 6, z0 - 1, false);
    }

    // ------------------------------------------------------------------ fields and pens

    static void farm(Canvas c, int tier) {
        Style s = c.style;
        int n = c.w - 1;
        Block[] crops = s == Style.DESERT ? new Block[]{Blocks.WHEAT, Blocks.BEETROOTS} : new Block[]{Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        int mid = n / 2;
        for (int x = 1; x < n; x++) {
            for (int z = 1; z < n; z++) {
                boolean channel = x == 3 || x == n - 3;
                boolean path = tier >= 2 && z == mid;
                if (channel) {
                    c.set(x, -1, z, Blocks.WATER.defaultBlockState());
                    if (path) {
                        c.set(x, 0, z, Canvas.slab(s.roofSlab == Blocks.PURPUR_SLAB ? Blocks.BIRCH_SLAB : Blocks.OAK_SLAB, false));
                    }
                } else if (path) {
                    c.set(x, -1, z, Blocks.DIRT_PATH.defaultBlockState());
                } else {
                    c.set(x, -1, z, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                    // one crop to each band of rows, all ripe or nearly
                    Block crop = crops[Math.floorMod(z / 4 + (int) c.seed, crops.length)];
                    if (tier >= 3 && x > n - 3) {
                        crop = x % 2 == 0 ? Blocks.PUMPKIN_STEM : Blocks.MELON_STEM;
                    }
                    BlockState state = crop.defaultBlockState();
                    int ripe = c.hash(x / 2, 0, z / 3) < 70 ? 7 : 5;
                    if (state.hasProperty(BlockStateProperties.AGE_7)) {
                        state = state.setValue(BlockStateProperties.AGE_7, ripe);
                    } else if (state.hasProperty(BlockStateProperties.AGE_3)) {
                        state = state.setValue(BlockStateProperties.AGE_3, ripe == 7 ? 3 : 2);
                    }
                    c.set(x, 0, z, state);
                }
            }
        }
        for (int x = 0; x <= n; x++) {
            c.set(x, 0, 0, s.fence.defaultBlockState());
            c.set(x, 0, n, s.fence.defaultBlockState());
        }
        for (int z = 0; z <= n; z++) {
            c.set(0, 0, z, s.fence.defaultBlockState());
            c.set(n, 0, z, s.fence.defaultBlockState());
        }
        c.set(mid, 0, 0, Canvas.facing(s.gate, Direction.NORTH));
        c.set(mid, -1, 0, Blocks.DIRT_PATH.defaultBlockState());
        c.set(mid - 1, 1, 0, Canvas.lantern(false));
        c.set(mid + 2, 0, 1, Blocks.COMPOSTER.defaultBlockState());
        c.set(mid + 2, -1, 1, Blocks.DIRT.defaultBlockState());
        if (tier >= 2) {
            // a scarecrow keeping the crows off
            c.set(mid + 3, 0, mid + 3, s.fence.defaultBlockState());
            c.set(mid + 3, 1, mid + 3, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.Y));
            c.set(mid + 3, 2, mid + 3, Canvas.facing(Blocks.CARVED_PUMPKIN, Direction.NORTH));
            c.set(mid + 2, 1, mid + 3, s.fence.defaultBlockState());
            c.set(mid + 4, 1, mid + 3, s.fence.defaultBlockState());
            c.set(mid + 3, -1, mid + 3, Blocks.DIRT.defaultBlockState());
            c.set(1, 0, 1, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.X));
            c.set(2, 0, 1, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.X));
            c.set(1, 1, 1, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.Z));
        }
        if (tier >= 3) {
            barn(c, n - 5, n - 5);
        }
    }

    /** A small barn of five by five in a corner of a field or pen. */
    private static void barn(Canvas c, int x0, int z0) {
        Style s = c.style;
        storeys(c, x0, z0, x0 + 4, z0 + 4, 1, 5, false, false, false, x0 + 2, s.lower, s.upper);
        for (int x = x0; x <= x0 + 4; x++) {
            for (int z = z0; z <= z0 + 4; z++) {
                c.set(x, -1, z, Blocks.DIRT.defaultBlockState());
            }
        }
        roof(c, x0, z0, x0 + 4, z0 + 4, 4, false);
        c.set(x0 + 1, 1, z0 + 3, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.Y));
        c.set(x0 + 1, 2, z0 + 3, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.Y));
        c.set(x0 + 3, 1, z0 + 3, Canvas.facing(Blocks.BARREL, Direction.UP));
    }

    static void pen(Canvas c, int tier) {
        Style s = c.style;
        int n = c.w - 1;
        for (int x = 0; x <= n; x++) {
            c.set(x, 0, 0, s.fence.defaultBlockState());
            c.set(x, 0, n, s.fence.defaultBlockState());
        }
        for (int z = 0; z <= n; z++) {
            c.set(0, 0, z, s.fence.defaultBlockState());
            c.set(n, 0, z, s.fence.defaultBlockState());
        }
        c.set(n / 2, 0, 0, Canvas.facing(s.gate, Direction.NORTH));
        c.set(n / 2 - 1, 1, 0, Canvas.lantern(false));
        c.set(n / 2 + 1, 1, 0, Canvas.lantern(false));
        c.set(n / 2, 1, 0, Blocks.AIR.defaultBlockState());
        // a lean-to shelter on the back fence, a trough and hay
        for (int x = 2; x <= 6; x++) {
            c.set(x, 3, n - 1, Canvas.slab(s.roofSlab, false));
            c.set(x, 3, n - 2, Canvas.slab(s.roofSlab, false));
            c.set(x, 3, n - 3, Canvas.slab(s.roofSlab, false));
        }
        for (int[] p : new int[][]{{2, n - 3}, {6, n - 3}, {2, n - 1}, {6, n - 1}}) {
            c.fill(p[0], 0, p[1], p[0], 2, p[1], s.fence.defaultBlockState());
        }
        c.set(3, 0, n - 1, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.X));
        c.set(4, 0, n - 1, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.X));
        c.set(3, 1, n - 1, Canvas.axis(Blocks.HAY_BLOCK, Direction.Axis.Z));
        c.set(n - 3, 0, 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        c.set(n - 2, 0, 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        if (tier >= 2) {
            barn(c, n - 5, n - 5);
        }
    }

    // ------------------------------------------------------------------ the plaza

    static void plaza(Canvas c, int tier) {
        Style s = c.style;
        int m = c.w / 2;
        for (int x = 0; x < c.w; x++) {
            for (int z = 0; z < c.d; z++) {
                int dx = x - m;
                int dz = z - m;
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > m + 0.6D) {
                    continue;
                }
                BlockState floor;
                // the rim frays into the grass: fewer paving blocks the further out, in patches
                double edge = (r - (m - 2.5D)) / 3.0D;
                double n = c.noise(x, z, 3);
                if (edge > 0 && n < edge * 0.8D) {
                    continue;
                }
                if (tier == 1) {
                    floor = (n < 0.3D ? Blocks.COARSE_DIRT : n > 0.82D ? Blocks.GRASS_BLOCK : Blocks.DIRT_PATH).defaultBlockState();
                } else if (tier == 2) {
                    floor = (n < 0.25D ? Blocks.MOSSY_COBBLESTONE : n > 0.8D ? Blocks.DIRT_PATH : (int) r % 3 == 0 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState();
                } else {
                    floor = ((int) Math.round(r) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS).defaultBlockState();
                }
                c.set(x, -1, z, floor);
            }
        }
        if (tier == 1) {
            // the well: a ring of stone round the water, four posts and a little roof
            for (int x = m - 2; x <= m + 2; x++) {
                for (int z = m - 2; z <= m + 2; z++) {
                    boolean ring = Math.abs(x - m) == 2 || Math.abs(z - m) == 2;
                    c.set(x, -1, z, ring ? c.stone(x, -1, z) : Blocks.WATER.defaultBlockState());
                    c.set(x, -2, z, s.base.defaultBlockState());
                    if (ring) {
                        c.set(x, 0, z, c.stone(x, 0, z));
                    }
                }
            }
            for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
                c.fill(m + p[0], 1, m + p[1], m + p[0], 2, m + p[1], s.fence.defaultBlockState());
            }
            for (int x = m - 2; x <= m + 2; x++) {
                for (int z = m - 2; z <= m + 2; z++) {
                    c.set(x, 3, z, Canvas.slab(s.roofSlab, false));
                }
            }
            c.set(m, 2, m, Blocks.CHAIN.defaultBlockState());
            c.set(m, 1, m, Canvas.lantern(true));
            c.set(m, 0, m, Blocks.AIR.defaultBlockState());
        } else {
            int r = tier == 2 ? 3 : 4;
            for (int x = m - r; x <= m + r; x++) {
                for (int z = m - r; z <= m + r; z++) {
                    boolean rim = Math.abs(x - m) == r || Math.abs(z - m) == r;
                    c.set(x, -2, z, s.base.defaultBlockState());
                    c.set(x, -1, z, rim ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
                    if (rim) {
                        c.set(x, 0, z, Canvas.slab(Blocks.STONE_BRICK_SLAB, false));
                    }
                }
            }
            c.fill(m, -1, m, m, 2, m, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            if (tier >= 3) {
                // a second basin up on the column, and a statue-like lantern crown
                for (int x = m - 1; x <= m + 1; x++) {
                    for (int z = m - 1; z <= m + 1; z++) {
                        if (x != m || z != m) {
                            c.set(x, 2, z, Canvas.slab(Blocks.STONE_BRICK_SLAB, false));
                        }
                    }
                }
                c.fill(m, 3, m, m, 4, m, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                c.set(m, 5, m, Blocks.WATER.defaultBlockState());
                for (int[] p : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
                    c.fill(m + p[0], -1, m + p[1], m + p[0], 0, m + p[1], Blocks.STONE_BRICKS.defaultBlockState());
                    tree(c, m + p[0], m + p[1], 3);
                }
            } else {
                c.set(m, 3, m, Blocks.WATER.defaultBlockState());
            }
            // flower beds and benches round the fountain
            Block[] flowers = flowers(s);
            for (int i = 0; i < 4; i++) {
                Direction d = Direction.from2DDataValue(i);
                int bx = m + d.getStepX() * (r + 2);
                int bz = m + d.getStepZ() * (r + 2);
                Direction side = d.getClockWise();
                for (int k = -1; k <= 1; k++) {
                    c.set(bx + side.getStepX() * k, 0, bz + side.getStepZ() * k, Canvas.stairs(Blocks.DARK_OAK_STAIRS, d, false));
                }
                for (int k = 2; k <= 3; k++) {
                    for (int sgn : new int[]{-1, 1}) {
                        int fx = bx + side.getStepX() * k * sgn;
                        int fz = bz + side.getStepZ() * k * sgn;
                        c.set(fx, -1, fz, Blocks.GRASS_BLOCK.defaultBlockState());
                        c.tall(fx, 0, fz, flowers[(i + k) % flowers.length]);
                    }
                }
            }
            c.set(m + r + 3, 0, m - r - 3, s.fence.defaultBlockState());
            c.set(m + r + 3, 1, m - r - 3, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.FLOOR));
        }
        int lampTier = Math.min(3, tier);
        for (int[] p : new int[][]{{1, 1}, {c.w - 2, 1}, {1, c.d - 2}, {c.w - 2, c.d - 2}}) {
            lamp((x, y, z, state) -> c.set(x, y, z, state), p[0], -1, p[1], lampTier, p[0] < m ? Direction.EAST : Direction.WEST, s);
        }
    }

    // ------------------------------------------------------------------ street lamps

    /**
     * A street lamp standing on the ground block at {@code y}: tier 1 a post with a lantern on top; tier 2 a stone foot,
     * a post and an arm reaching over {@code arm} with a lantern hanging from a chain, and a second on top; tier 3 a carved
     * stone base, a dark stone column, two arms along the street each with a hanging lantern, and a crown lantern.
     */
    public static void lamp(Put put, int x, int y, int z, int tier, Direction arm, Style s) {
        Block fence = s.fence;
        switch (tier) {
            case 1 -> {
                put.put(x, y + 1, z, fence.defaultBlockState());
                put.put(x, y + 2, z, fence.defaultBlockState());
                put.put(x, y + 3, z, Canvas.lantern(false));
            }
            case 2 -> {
                put.put(x, y + 1, z, Blocks.COBBLESTONE_WALL.defaultBlockState());
                for (int k = 2; k <= 4; k++) {
                    put.put(x, y + k, z, fence.defaultBlockState());
                }
                put.put(x + arm.getStepX(), y + 4, z + arm.getStepZ(), fence.defaultBlockState());
                put.put(x + arm.getStepX(), y + 3, z + arm.getStepZ(), Canvas.lantern(true));
                put.put(x, y + 5, z, Canvas.lantern(false));
            }
            default -> {
                put.put(x, y, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                for (int k = 1; k <= 5; k++) {
                    put.put(x, y + k, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
                }
                Direction side = arm.getClockWise();
                for (int sgn : new int[]{-1, 1}) {
                    int ax = x + side.getStepX() * sgn;
                    int az = z + side.getStepZ() * sgn;
                    put.put(ax, y + 5, az, Blocks.DARK_OAK_FENCE.defaultBlockState());
                    put.put(ax, y + 4, az, Blocks.CHAIN.defaultBlockState());
                    put.put(ax, y + 3, az, Canvas.lantern(true));
                }
                put.put(x, y + 6, z, Canvas.lantern(false));
            }
        }
    }

    /** The blocks whose shape follows their neighbours (re-shaped as the village is built round them). */
    public static boolean shaped(BlockState state) {
        Block b = state.getBlock();
        return b instanceof net.minecraft.world.level.block.FenceBlock || b instanceof net.minecraft.world.level.block.WallBlock
                || b instanceof net.minecraft.world.level.block.IronBarsBlock || b instanceof net.minecraft.world.level.block.StairBlock;
    }
}
