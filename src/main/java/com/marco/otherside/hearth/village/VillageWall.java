package com.marco.otherside.hearth.village;

import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 1.102.0: the wall of a Hearthlands village, five blocks through where it was two: a sloped plinth, a face of blind arches with barred
 * slits between its ribs, a parapet on corbels, a walk three wide behind it with a rail and lanterns, pilasters, a roofed tower at each
 * corner and a gatehouse of two towers over each road (in one of them, by the passage, the ladder up to the walk).
 *
 * <p>Drawn a column at a time and knowing nothing of the world but the heights it was given ({@link #heights}): {@link Village} lays it.
 * A column is told by the side it is on (an arm of the roads), {@code t} along that side (from the road, clockwise) and {@code r}, how far
 * out it is. A corner belongs to the side it ends.
 */
public final class VillageWall {

    /** The rows it may touch, from the centre: the body is {@link #INNER} to {@link #OUTER}. */
    public static final int FROM = 56;
    public static final int TO = 64;
    public static final int INNER = 57;
    public static final int OUTER = 61;
    private static final int LENGTH = TO + 56;                              // t from -55 to 64
    public static final int COLUMNS = 4 * LENGTH * (TO - FROM + 1);
    /** Sections of a side: three bays, the gatehouse, three bays. */
    public static final int SECTIONS = 7;
    private static final int GATE = 3;
    /** Half the gate's opening, and the gatehouse's towers (from and to, along and out). */
    public static final int OPENING = 2;
    private static final int TOWER_FROM = 3;
    private static final int TOWER_TO = 7;
    private static final int TOWER_IN = 57;
    private static final int TOWER_OUT = 62;

    private final long seed;
    private final Style style;
    /** For each side's sections the walk's height, then the lowest ground, then the gates' floors on their inner and outer ends. */
    private final int[] heights;
    private final Block main;
    private final Block alt;
    private final Block low;
    private final Block lowAlt;
    private final Block stairs;
    private final Block slab;
    private final Block rail;
    private final Block accent;

    public VillageWall(Style style, long seed, int[] heights) {
        this.style = style;
        this.seed = seed;
        this.heights = heights;
        switch (style) {
            case DESERT -> {
                main = Blocks.SANDSTONE;
                alt = Blocks.SMOOTH_SANDSTONE;
                low = Blocks.CUT_SANDSTONE;
                lowAlt = Blocks.SANDSTONE;
                stairs = Blocks.SANDSTONE_STAIRS;
                slab = Blocks.SANDSTONE_SLAB;
                rail = Blocks.SANDSTONE_WALL;
                accent = Blocks.CHISELED_SANDSTONE;
            }
            case SAVANNA -> {
                main = Blocks.MUD_BRICKS;
                alt = Blocks.PACKED_MUD;
                low = Blocks.PACKED_MUD;
                lowAlt = Blocks.MUD_BRICKS;
                stairs = Blocks.MUD_BRICK_STAIRS;
                slab = Blocks.MUD_BRICK_SLAB;
                rail = Blocks.MUD_BRICK_WALL;
                accent = Blocks.BRICKS;
            }
            default -> {
                main = Blocks.STONE_BRICKS;
                alt = style == Style.SNOWY ? Blocks.STONE : Blocks.CRACKED_STONE_BRICKS;
                low = Blocks.COBBLESTONE;
                lowAlt = style == Style.SNOWY ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE;
                stairs = Blocks.STONE_BRICK_STAIRS;
                slab = Blocks.STONE_BRICK_SLAB;
                rail = Blocks.STONE_BRICK_WALL;
                accent = Blocks.CHISELED_STONE_BRICKS;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------- where things are

    /** The side, {@code t} and {@code r} of the {@code i}th column of the work. */
    public static int[] at(int i) {
        int rows = TO - FROM + 1;
        int side = i / (LENGTH * rows);
        int rest = i % (LENGTH * rows);
        return new int[]{side, rest / rows - 55, FROM + rest % rows};
    }

    public static int dx(int side, int t, int r) {
        Direction out = VillagePlan.ARMS[side];
        return out.getStepX() * r + out.getClockWise().getStepX() * t;
    }

    public static int dz(int side, int t, int r) {
        Direction out = VillagePlan.ARMS[side];
        return out.getStepZ() * r + out.getClockWise().getStepZ() * t;
    }

    /** Whether the wall stands (or may stand) at {@code (x, z)} from the centre. */
    public static boolean covers(int x, int z) {
        int far = Math.max(Math.abs(x), Math.abs(z));
        return far >= FROM && far <= TO;
    }

    private static int section(int t) {
        int a = Math.abs(t);
        int bay = a <= 8 ? 0 : a <= 24 ? 1 : a <= 41 ? 2 : 3;
        return GATE + (t < 0 ? -bay : bay);
    }

    /**
     * The heights of a wall from the lie of the land: {@code ground} gives a column's top (from the centre). Each section is level, a good
     * way over its highest ground, and none is more than three off the next, so that one may walk all the way round.
     */
    public static int[] heights(java.util.function.IntBinaryOperator ground, int center) {
        int[] out = new int[4 * SECTIONS * 2 + 8];
        int n = 4 * SECTIONS;
        java.util.Arrays.fill(out, 0, n, Integer.MIN_VALUE);
        java.util.Arrays.fill(out, n, 2 * n, Integer.MAX_VALUE);
        for (int side = 0; side < 4; side++) {
            for (int t = -TO; t <= TO; t++) {
                int s = side * SECTIONS + section(t);
                // (the rows just inside and outside it: those under it may be an older wall's)
                for (int r : new int[]{FROM, TOWER_OUT}) {
                    int g = ground.applyAsInt(dx(side, t, r), dz(side, t, r));
                    out[s] = Math.max(out[s], g);
                    out[n + s] = Math.min(out[n + s], g);
                }
            }
            out[2 * n + side * 2] = ground.applyAsInt(dx(side, 0, FROM), dz(side, 0, FROM));
            out[2 * n + side * 2 + 1] = ground.applyAsInt(dx(side, 0, TOWER_OUT), dz(side, 0, TOWER_OUT));
        }
        for (int i = 0; i < n; i++) {
            // one lone hill does not lift a whole section out of reach of the rest
            out[i] = Math.max(center + 6, Math.min(out[i], out[n + i] + 8) + 7);
        }
        for (int pass = 0; pass < n; pass++) {
            for (int i = 0; i < n; i++) {
                int next = (i + 1) % n;
                out[i] = Math.max(out[i], out[next] - 3);
                out[next] = Math.max(out[next], out[i] - 3);
            }
        }
        return out;
    }

    private int walk(int side, int section) {
        return heights[Math.floorMod(side * SECTIONS + section, 4 * SECTIONS)];
    }

    /** A corner tower's floor: the higher of the two walls that meet in it. */
    private int corner(int side) {
        return Math.max(walk(side, SECTIONS - 1), walk(side, SECTIONS));
    }

    /** The walk's height at {@code t}: level along a section, with a step a column where it goes over to the next. */
    public int walkAt(int side, int t) {
        int a = Math.abs(t);
        int sign = t < 0 ? -1 : 1;
        if (a >= TO - 7) {
            return corner(t < 0 ? Math.floorMod(side - 1, 4) : side);
        }
        if (a >= 54) {
            int end = corner(t < 0 ? Math.floorMod(side - 1, 4) : side);
            return towards(walk(side, GATE + sign * 3), end, a - 53, 3);
        }
        if (a >= 40) {
            return a > 42 ? walk(side, GATE + sign * 3) : towards(walk(side, GATE + sign * 2), walk(side, GATE + sign * 3), a - 39, 3);
        }
        if (a >= 23) {
            return a > 25 ? walk(side, GATE + sign * 2) : towards(walk(side, GATE + sign), walk(side, GATE + sign * 2), a - 22, 3);
        }
        return a > 10 ? walk(side, GATE + sign) : a <= 7 ? walk(side, GATE) : towards(walk(side, GATE), walk(side, GATE + sign), a - 7, 3);
    }

    private static int towards(int from, int to, int step, int of) {
        return from + Math.round((to - from) * step / (float) of);
    }

    /** The passage's floor under a gate, row by row. */
    public int floorAt(int side, int r) {
        int in = heights[8 * SECTIONS + side * 2], out = heights[8 * SECTIONS + side * 2 + 1];
        return Math.round(in + (out - in) * (r - FROM) / (float) (TOWER_OUT - FROM));
    }

    // ------------------------------------------------------------------------------------------------------------------ the drawing

    /** What a column holds, from the bottom up, and how deep its foundation starts ({@link Integer#MAX_VALUE}: it has none). */
    public static final class Column {
        public final Map<Integer, BlockState> blocks = new TreeMap<>();
        public int foundation = Integer.MAX_VALUE;
        /** Where a gate leaf of this column is. */
        public int gate = Integer.MIN_VALUE;

        void set(int y, BlockState state) {
            blocks.put(y, state);
        }

        void set(int y, Block block) {
            blocks.put(y, block.defaultBlockState());
        }
    }

    /** The column at {@code (side, t, r)}; {@code ground} is its own ground, for what stands on it outside the body. */
    public Column column(int side, int t, int r, int ground) {
        Column c = new Column();
        if (t >= FROM && r >= FROM) {
            if (t >= FROM && r == FROM && t > FROM) {                       // the next side's wall, up to the tower
                bay(c, (side + 1) % 4, -FROM, t, ground);
            }
            if (t == FROM && r > FROM) {
                bay(c, side, t, r, ground);
            }
            cornerTower(c, side, t, r);
            return c;
        }
        int a = Math.abs(t);
        if (a <= 8 && !(a == 8 && r >= INNER && r <= OUTER)) {
            gatehouse(c, side, t, r);
        } else {
            bay(c, side, t, r, ground);
            if (a == 8) {
                towerRoof(c, a, r, TOWER_FROM - 1, TOWER_TO + 1, TOWER_IN - 1, TOWER_OUT + 1, walk(side, GATE) + 4, VillagePlan.ARMS[side], t);
            }
        }
        return c;
    }

    private void fill(Column c, int from, int to, int x, int z) {
        for (int y = from; y <= to; y++) {
            c.set(y, stone(x, y, z, y - from));
        }
        c.foundation = Math.min(c.foundation, from);
    }

    private void clear(Column c, int from, int to) {
        for (int y = from; y <= to; y++) {
            c.blocks.putIfAbsent(y, Blocks.AIR.defaultBlockState());
        }
    }

    private void bay(Column c, int side, int t, int r, int ground) {
        Direction out = VillagePlan.ARMS[side];
        Direction along = t < 0 ? out.getCounterClockWise() : out.getClockWise();
        int a = Math.abs(t);
        int top = walkAt(side, t);
        int base = Math.min(heights[4 * SECTIONS + side * SECTIONS + section(t)], top - 6);
        int x = dx(side, t, r), z = dz(side, t, r);
        int from = a <= 22 ? 9 : a <= 39 ? 26 : 43;
        int p = a - from;                                                   // the place in the bay, 0 to 13
        boolean pilaster = a >= 23 && a <= 25 || a >= 40 && a <= 42;
        boolean middle = a == 24 || a == 41;
        boolean rib = pilaster || p < 0 || p == 0 || p == 6 || p == 7 || p >= 13;
        if (r < INNER) {
            return;
        }
        if (r > OUTER) {                                                    // a pilaster's foot, and the lantern before it
            if (r == OUTER + 1 && pilaster) {
                fill(c, Math.min(base, ground), Math.min(ground + 2, top - 4), x, z);
                c.set(Math.min(ground + 3, top - 3), Canvas.stairs(stairs, out.getOpposite(), false));
                if (middle) {
                    c.set(top + 1, Canvas.slab(slab, false));
                    c.set(top, Canvas.lantern(true));
                }
            }
            return;
        }
        if (r == OUTER) {
            if (pilaster) {
                fill(c, Math.min(base, ground), top + 2, x, z);
                c.set(top + 2, middle ? accent : main);
                c.set(top + 3, middle ? main.defaultBlockState() : Canvas.slab(slab, false));
                if (middle) {
                    c.set(top + 4, Canvas.slab(slab, false));
                }
            } else {
                fill(c, Math.min(base, ground), ground + 1, x, z);
                c.set(ground + 2, Canvas.stairs(stairs, out.getOpposite(), false));
                clear(c, ground + 3, top - 1);
                c.set(top, Canvas.stairs(stairs, out.getOpposite(), true)); // the corbels
                c.set(top + 1, stone(x, top + 1, z, 9));
                if (Math.floorMod(p, 3) != 0) {
                    c.set(top + 2, stone(x, top + 2, z, 9));
                    c.set(top + 3, Canvas.slab(slab, false));
                }
            }
            clear(c, top + 1, top + 9);
            return;
        }
        fill(c, base, top, x, z);
        c.set(top, (Math.floorMod(x + z, 5) == 0 ? low : main).defaultBlockState());
        if (r == OUTER - 1 && !rib) {                                       // the blind arches between the ribs
            int q = (p - 1) % 7;                                            // 0 to 4 across an arch
            for (int y = Math.max(base + 1, ground(side, t) + 2); y <= top - 2; y++) {
                c.set(y, y == top - 2 && (q == 0 || q == 4) ? Canvas.stairs(stairs, q == 0 ? along.getOpposite() : along, true) : Blocks.AIR.defaultBlockState());
            }
        }
        if (r == OUTER - 2 && !rib) {
            for (int y = base + 1; y <= top - 2; y++) {
                boolean slit = (p - 1) % 7 == 2 && (y == top - 4 || y == top - 5);
                c.set(y, slit ? Blocks.IRON_BARS.defaultBlockState() : hash(x, y, z) < 14 ? low.defaultBlockState() : style == Style.DESERT ? Blocks.CUT_SANDSTONE.defaultBlockState()
                        : style == Style.SAVANNA ? Blocks.TERRACOTTA.defaultBlockState() : (y < top - 3 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState());
            }
        }
        if (r == INNER) {                                                   // the village's side: its own timber
            c.set(top - 1, Canvas.axis(style.post, out.getClockWise().getAxis()));
            if (rib && !(p == 6) && !(pilaster && !middle)) {
                for (int y = base + 1; y < top - 1; y++) {
                    c.set(y, Canvas.axis(style.post, Direction.Axis.Y));
                }
            }
            boolean post = middle || p == 7 && !pilaster;
            c.set(top + 1, (post ? rail : style.fence).defaultBlockState());
            if (post) {
                c.set(top + 2, Canvas.lantern(false));
            }
        }
        clear(c, top + 1, top + 9);
    }

    /** The ground just outside a column, as it was taken for its section (the arches stand on the plinth). */
    private int ground(int side, int t) {
        return heights[4 * SECTIONS + side * SECTIONS + section(t)];
    }

    // -------------------------------------------------------------------------------------------------------------------- the gate

    private void gatehouse(Column c, int side, int t, int r) {
        Direction out = VillagePlan.ARMS[side];
        Direction along = t < 0 ? out.getCounterClockWise() : out.getClockWise();
        int a = Math.abs(t);
        int top = walk(side, GATE);
        int base = Math.min(heights[4 * SECTIONS + side * SECTIONS + GATE], top - 6);
        int x = dx(side, t, r), z = dz(side, t, r);
        if (a >= TOWER_FROM && a <= TOWER_TO && r >= TOWER_IN && r <= TOWER_OUT) {
            tower(c, side, t, r, out, along, top, base);
        } else if (a <= OPENING && r >= INNER && r <= OUTER) {
            int floor = floorAt(side, r);
            fill(c, Math.min(base, floor), top, x, z);
            c.set(floor, (a == OPENING ? low : main).defaultBlockState());
            for (int y = floor + 1; y <= floor + 5; y++) {
                c.set(y, Blocks.AIR.defaultBlockState());
            }
            if (a == OPENING) {
                c.set(floor + 5, Canvas.stairs(stairs, along, true));
            } else if (r == OUTER - 1) {
                c.set(floor + 5, Blocks.IRON_BARS.defaultBlockState());     // a portcullis, drawn up
            } else if (a == 0 && r == INNER + 1) {
                c.set(floor + 5, Canvas.lantern(true));
            }
            if (a == 0 && (r == INNER || r == OUTER)) {
                c.set(floor + 6, accent);
            }
            if (r == OUTER - 1) {
                c.gate = floor + 1;
                c.set(floor + 1, style.gate.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out));
            }
            if (r == OUTER) {                                               // the parapet over the road, a merlon in its middle
                c.set(top + 1, stone(x, top + 1, z, 9));
                if (a != 1) {
                    c.set(top + 2, stone(x, top + 2, z, 9));
                    c.set(top + 3, Canvas.slab(slab, false));
                }
            } else if (r == INNER) {
                c.set(top, Canvas.axis(style.post, along.getAxis()));
                c.set(top + 1, style.fence.defaultBlockState());
            }
            clear(c, top + 1, top + 9);
        }
        towerRoof(c, a, r, TOWER_FROM - 1, TOWER_TO + 1, TOWER_IN - 1, TOWER_OUT + 1, top + 4, out, t);
    }

    /** One of the gatehouse's towers: a room by the passage with the ladder in it, a room on the walk above, a roof. */
    private void tower(Column c, int side, int t, int r, Direction out, Direction along, int top, int base) {
        int a = Math.abs(t);
        int x = dx(side, t, r), z = dz(side, t, r);
        boolean corner = (a == TOWER_FROM || a == TOWER_TO) && (r == TOWER_IN || r == TOWER_OUT);
        boolean wall = a == TOWER_FROM || a == TOWER_TO || r == TOWER_IN || r == TOWER_OUT;
        int floor = floorAt(side, INNER + 1);
        fill(c, Math.min(base, floor), top + 4, x, z);
        if (corner) {
            for (int y = floor + 1; y <= top + 4; y++) {
                c.set(y, y == top || y == top + 4 ? accent.defaultBlockState() : y > top ? Canvas.axis(style.post, Direction.Axis.Y) : c.blocks.get(y));
            }
            return;
        }
        if (!wall) {
            boolean ladder = a == TOWER_TO - 1 && r == TOWER_IN + 1 && t > 0;
            for (int y = floor + 1; y <= top + 3; y++) {
                if (y != top) {
                    c.set(y, Blocks.AIR.defaultBlockState());
                }
            }
            c.set(floor, style.floor);
            c.set(top, style.floor);
            if (ladder) {
                for (int y = floor + 1; y <= top; y++) {
                    c.set(y, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, along.getOpposite()));
                }
            } else if (a == 5 && r == TOWER_IN + 2) {
                c.set(top - 1, Canvas.lantern(true));
                c.set(top + 3, Canvas.lantern(true));
            } else if (t < 0 && a == TOWER_TO - 1 && r >= TOWER_OUT - 2) {  // the other tower keeps the guards' things
                c.set(floor + 1, r == TOWER_OUT - 1 ? Blocks.BARREL : Blocks.HAY_BLOCK);
            }
            return;
        }
        c.set(top + 4, Canvas.axis(style.post, a == TOWER_FROM || a == TOWER_TO ? out.getAxis() : along.getAxis()));
        if ((a == TOWER_FROM || a == TOWER_TO) && (r == INNER + 1 || r == INNER + 2)) { // the walk goes through it
            c.set(top + 1, Blocks.AIR.defaultBlockState());
            c.set(top + 2, Blocks.AIR.defaultBlockState());
        }
        if (a == TOWER_FROM && r == INNER + 1) {                            // its door, on the passage
            c.set(floor, style.floor);
            c.set(floor + 1, Blocks.AIR.defaultBlockState());
            c.set(floor + 2, Blocks.AIR.defaultBlockState());
        }
        if (a == 5) {                                                       // windows, one over the other, and a course under the upper room
            c.set(top + 1, stone(x, top + 1, z, 9));
            c.set(top + 2, Blocks.IRON_BARS.defaultBlockState());
            c.set(top + 3, Blocks.IRON_BARS.defaultBlockState());
            c.set(top - 3, Blocks.IRON_BARS.defaultBlockState());
        }
        if ((r == TOWER_IN || r == TOWER_OUT) && a != 5) {
            c.set(top, Canvas.slab(slab, true).setValue(BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE));
        }
    }

    /** A hipped roof with its eaves on the rectangle given ({@code u} along, {@code r} out), a lantern on its point. */
    private void towerRoof(Column c, int u, int r, int u0, int u1, int r0, int r1, int eaves, Direction out, int t) {
        if (u < u0 || u > u1 || r < r0 || r > r1) {
            return;
        }
        Direction along = t < 0 ? out.getCounterClockWise() : out.getClockWise();
        int du = Math.min(u - u0, u1 - u), dr = Math.min(r - r0, r1 - r);
        int ring = Math.min(du, dr);
        int y = eaves + ring;
        int half = Math.min(u1 - u0, r1 - r0) / 2;
        boolean ridge = 2 * half == Math.min(u1 - u0, r1 - r0) && ring == half;
        for (int fill = eaves + 1; fill < y; fill++) {
            c.set(fill, style.roofFull);
        }
        if (ridge) {
            c.set(y, style.roofFull);
            c.set(y + 1, Canvas.slab(style.roofSlab, false));
            if (2 * r == r0 + r1 || 2 * r == r0 + r1 - 1) {
                c.set(y + 1, style.fence);
                c.set(y + 2, Canvas.lantern(false));
            }
            return;
        }
        Direction up = dr < du ? (r - r0 < r1 - r ? out : out.getOpposite()) : (u - u0 < u1 - u ? along : along.getOpposite());
        c.set(y, Canvas.stairs(style.roofStairs, up, false));
        if (ring == 0) {
            c.blocks.putIfAbsent(y - 1, Blocks.AIR.defaultBlockState());
        }
    }

    // ----------------------------------------------------------------------------------------------------------------- the corners

    private void cornerTower(Column c, int side, int t, int r) {
        Direction out = VillagePlan.ARMS[side];
        Direction along = out.getClockWise();
        int top = corner(side);
        int lo = INNER, hi = TO - 1;
        if (t >= lo && t <= hi && r >= lo && r <= hi) {
            int x = dx(side, t, r), z = dz(side, t, r);
            boolean edgeT = t == lo || t == hi, edgeR = r == lo || r == hi;
            int base = Math.min(Math.min(ground(side, t), ground((side + 1) % 4, -r)), top - 6);
            fill(c, base, top + 5, x, z);
            if (edgeT && edgeR) {
                for (int y = top + 1; y <= top + 4; y++) {
                    c.set(y, Canvas.axis(style.post, Direction.Axis.Y));
                }
                c.set(top, accent);
                c.set(top + 5, accent);
            } else if (edgeT || edgeR) {
                int w = edgeT ? r : t;
                c.set(top + 5, Canvas.axis(style.post, edgeT ? out.getAxis() : along.getAxis()));
                boolean inner = edgeT && t == lo || edgeR && r == lo;
                if (inner && (w == INNER + 1 || w == INNER + 2)) {          // the two walks come in
                    c.set(top + 1, Blocks.AIR.defaultBlockState());
                    c.set(top + 2, Blocks.AIR.defaultBlockState());
                } else if (!inner && (w == lo + 2 || w == lo + 4)) {
                    c.set(top + 2, Blocks.IRON_BARS.defaultBlockState());
                    c.set(top + 3, Blocks.IRON_BARS.defaultBlockState());
                } else if (!inner && w == lo + 3) {
                    c.set(top + 1, accent);
                }
                if (!inner && (w == lo + 1 || w == lo + 3 || w == lo + 5)) {
                    for (int y = base + 2; y < top - 1; y++) {              // ribs of the lower stone down its faces
                        c.set(y, low);
                    }
                }
            } else {
                for (int y = top + 1; y <= top + 4; y++) {
                    c.set(y, Blocks.AIR.defaultBlockState());
                }
                c.set(top, style.floor);
                c.set(top + 5, style.floor);
                if (t == lo + 3 && r == lo + 3) {
                    c.set(top + 4, Canvas.lantern(true));
                } else if (t == hi - 1 && r == hi - 1) {
                    c.set(top + 1, Blocks.BARREL);
                } else if (t + r == 2 * hi - 3) {
                    c.set(top + 1, Blocks.HAY_BLOCK);
                }
            }
        }
        towerRoof(c, t, r, lo - 1, hi + 1, lo - 1, hi + 1, top + 5, out, t);
    }

    // ------------------------------------------------------------------------------------------------------------------- the stone

    /** The stone at {@code height} over the wall's foot: rough and mossy below, dressed above, the two mixed where they meet. */
    private BlockState stone(int x, int y, int z, int height) {
        int h = hash(x, y, z);
        boolean rough = height <= 2 || height == 3 && h < 60 || height == 4 && h < 25;
        Block b = rough ? h % 10 < 3 ? lowAlt : low : h < 9 ? alt : main;
        return b.defaultBlockState();
    }

    private int hash(int x, int y, int z) {
        long h = seed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L);
        h ^= h >>> 31;
        h *= 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        return (int) Math.floorMod(h, 100L);
    }
}
