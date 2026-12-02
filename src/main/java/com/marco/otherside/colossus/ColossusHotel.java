package com.marco.otherside.colossus;

import java.util.List;

/**
 * 1.80.0 (1.81.0: four floors and much bigger): the hotel in the colossus's body: a great building of dark oak and white stone
 * carved out of its trunk, in four floors (the lobby, a reception desk and a restaurant of food stalls on the ground floor; guest
 * suites on the first; a recreation room, a library, a cinema, a cafe and a play area on the second; a gym, a sauna, a spa and a
 * roof garden with a pool on the third), joined by a stair up either side. From the middle of each flank a long carpeted
 * gallery leads in from a terrace set in the cliff of the island's wall. Everything is cells of the trunk's frame
 * ({@link ColossusIsland}); the people who work there are {@code PlazaMerchantEntity}s (of the trade named) that stand at the
 * places in {@link #KEEPERS} and go along with the colossus.
 */
public final class ColossusHotel {

    /** The hall inside: |u| up to this, v from {@link #V0} to {@link #V1}. */
    public static final int HALF_U = 30;
    public static final int V0 = -100;
    public static final int V1 = 40;
    /** The floors' slabs (the cell y of each; the air is over it), and the roof's. */
    public static final int FLOOR = 99;
    public static final int LEVEL1 = 108;
    public static final int LEVEL2 = 114;
    public static final int LEVEL3 = 120;
    public static final int ROOF = 128;
    public static final int[] LEVELS = {FLOOR, LEVEL1, LEVEL2, LEVEL3};
    /** The galleries in from the flanks: their middle (v) and half width. */
    public static final int DOOR_V = -64;
    private static final int DOOR_HALF = 3;
    /** The terraces outside the doors: from this far out (|u|) to this, and from this v to this. */
    public static final int TERRACE_U1 = 80;
    public static final int TERRACE_V0 = -69;
    public static final int TERRACE_V1 = -59;
    /** The little pier on the right flank, at the top of the leg that is climbed, and the ledges up the wall from it. */
    public static final int PIER_Y = 84;
    public static final int PIER_U0 = 72;
    public static final int PIER_U1 = 78;
    public static final int PIER_V0 = -68;
    public static final int PIER_V1 = -60;
    /** The feet heights and middles (v) of the ledges up the wall from the pier to the terrace. */
    public static final int[] LEDGE_Y = {88, 91, 94, 97};
    public static final int[] LEDGE_V = {DOOR_V + 2, DOOR_V - 2, DOOR_V + 2, DOOR_V};
    /** The stairs: |u| from this to this, and the flights (the level it climbs from, where it starts (v), how many steps). */
    private static final int LANE0 = 22;
    private static final int LANE1 = 25;
    private static final int[][] FLIGHTS = {{0, -44, 9}, {1, -26, 6}, {2, -14, 6}};

    /** Someone who works there: what they are, and where they stand (the feet) and face (a yaw in the colossus's frame). */
    public record Keeper(String shop, double u, double y, double v, float yaw) {
    }

    /** The receptionist behind the desk, and the cooks and sellers behind the counters of the restaurant. */
    public static final List<Keeper> KEEPERS = List.of(
            new Keeper("RECEPTION", 0.5D, FLOOR + 1, -53.5D, 180.0F),
            new Keeper("FOOD", -21.5D, FLOOR + 1, 31.5D, 180.0F),
            new Keeper("BAKERY", -7.5D, FLOOR + 1, 31.5D, 180.0F),
            new Keeper("BAR", 8.5D, FLOOR + 1, 31.5D, 180.0F),
            new Keeper("SWEETS", 22.5D, FLOOR + 1, 31.5D, 180.0F));

    private static final int[] PILLAR_V = {-94, -84, -74, -54, -48};

    private ColossusHotel() {
    }

    /** Whether the cell is in the hotel or its galleries, which is lit of itself. */
    public static boolean lit(int u, int y, int v) {
        if (y < FLOOR - 1 || y > ROOF + 2) {
            return false;
        }
        if (Math.abs(u) <= HALF_U + 3 && v >= V0 - 3 && v <= V1 + 3) {
            return true;
        }
        return Math.abs(u) <= 92 && v >= DOOR_V - DOOR_HALF - 2 && v <= DOOR_V + DOOR_HALF + 2 && y <= FLOOR + 9;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------------------------------

    private static void box(ColossusShape s, int u0, int u1, int y0, int y1, int v0, int v1, ColossusMaterial m) {
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) {
                    s.set(u, y, v, m);
                }
            }
        }
    }

    /** The same box on both sides of the middle (u0 and u1 are the distances from it). */
    private static void both(ColossusShape s, int u0, int u1, int y0, int y1, int v0, int v1, ColossusMaterial m) {
        box(s, u0, u1, y0, y1, v0, v1, m);
        box(s, -u0, -u1, y0, y1, v0, v1, m);
    }

    /** The highest cell of air of a floor (the layer over it is a dark ceiling, under the next floor's slab). */
    private static int airTop(int level) {
        return (level < 3 ? LEVELS[level + 1] : ROOF) - 2;
    }

    /** What a wall is made of at a height over a floor: wainscot, a white line, then dark oak. */
    private static ColossusMaterial wall(int y, int base) {
        int d = y - base;
        return d <= 3 ? ColossusMaterial.STRIPPED : d == 4 ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS;
    }

    /** A wall across the floor of the level at {@code u} (from v0 to v1), with doorways at the given v's. */
    private static void wallU(ColossusShape s, int level, int u, int v0, int v1, int... doors) {
        int base = LEVELS[level];
        for (int v = v0; v <= v1; v++) {
            for (int y = base + 1; y <= airTop(level); y++) {
                s.set(u, y, v, wall(y, base));
            }
        }
        for (int d : doors) {
            for (int v = d - 1; v <= d + 1; v++) {
                for (int y = base + 1; y <= Math.min(base + 4, airTop(level)); y++) {
                    s.set(u, y, v, null);
                }
            }
            for (int y = base + 1; y <= airTop(level); y++) {
                // (a gold plate on each post, where a room's number would be)
                s.set(u, y, d - 2, y == base + 3 ? ColossusMaterial.GOLD : ColossusMaterial.PILLAR);
                s.set(u, y, d + 2, y == base + 3 ? ColossusMaterial.GOLD : ColossusMaterial.PILLAR);
            }
            s.set(u, base + 5, d, ColossusMaterial.LANTERN);
        }
    }

    /** A wall across the level at {@code v} (from u0 to u1), with doorways at the given u's. */
    private static void wallV(ColossusShape s, int level, int v, int u0, int u1, int... doors) {
        int base = LEVELS[level];
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) {
            for (int y = base + 1; y <= airTop(level); y++) {
                s.set(u, y, v, wall(y, base));
            }
        }
        for (int d : doors) {
            for (int u = d - 1; u <= d + 1; u++) {
                for (int y = base + 1; y <= Math.min(base + 4, airTop(level)); y++) {
                    s.set(u, y, v, null);
                }
            }
            for (int y = base + 1; y <= airTop(level); y++) {
                s.set(d - 2, y, v, y == base + 3 ? ColossusMaterial.GOLD : ColossusMaterial.PILLAR);
                s.set(d + 2, y, v, y == base + 3 ? ColossusMaterial.GOLD : ColossusMaterial.PILLAR);
            }
            s.set(d, base + 5, v, ColossusMaterial.LANTERN);
        }
    }

    /** A wide opening in a wall of the level, from u0 to u1 (or v) up to a height over the floor. */
    private static void openU(ColossusShape s, int level, int u0, int u1, int v, int height) {
        for (int u = u0; u <= u1; u++) {
            for (int y = LEVELS[level] + 1; y <= Math.min(LEVELS[level] + height, airTop(level)); y++) {
                s.set(u, y, v, null);
            }
        }
        for (int y = LEVELS[level] + 1; y <= airTop(level); y++) {
            s.set(u0 - 1, y, v, ColossusMaterial.PILLAR);
            s.set(u1 + 1, y, v, ColossusMaterial.PILLAR);
        }
    }

    /** A table (a cloth over it, red in the middle) with a warm lamp on it. */
    private static void table(ColossusShape s, int u, int y, int v, int r) {
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                boolean corner = Math.abs(a) == r && Math.abs(b) == r;
                s.set(u + a, y, v + b, r == 0 || corner ? ColossusMaterial.PLANKS : a == 0 && b == 0 ? ColossusMaterial.RED_WOOL : ColossusMaterial.WOOL);
            }
        }
        s.set(u, y + 1, v, ColossusMaterial.GLOWSTONE);
    }

    private static void plant(ColossusShape s, int u, int y, int v) {
        s.set(u, y, v, ColossusMaterial.STRIPPED);
        s.set(u, y + 1, v, ColossusMaterial.FERN);
    }

    /** A couch of red wool along the cells (u0, v0) to (u1, v1), its back on the {@code back} side (+1/-1 along u). */
    private static void couch(ColossusShape s, int y, int u0, int u1, int v0, int v1, int back) {
        box(s, u0, u1, y, y, v0, v1, ColossusMaterial.RED_WOOL);
        box(s, back > 0 ? Math.max(u0, u1) : Math.min(u0, u1), back > 0 ? Math.max(u0, u1) : Math.min(u0, u1), y + 1, y + 1, v0, v1,
                ColossusMaterial.RED_WOOL);
    }

    /** A bed two wide, three long, its head at {@code head} and its foot {@code dir} further. */
    private static void bed(ColossusShape s, int y, int head, int dir, int v) {
        for (int k = 0; k < 3; k++) {
            box(s, head + dir * k, head + dir * k, y, y, v, v + 1, k == 0 ? ColossusMaterial.QUARTZ : k == 1 ? ColossusMaterial.WOOL : ColossusMaterial.RED_WOOL);
        }
        box(s, head - dir, head - dir, y, y + 1, v, v + 1, ColossusMaterial.PLANKS);
    }

    /** An arcade machine: a dark cabinet, a coloured screen on the side that faces {@code toward}, a lit marquee. */
    private static void arcade(ColossusShape s, int u, int y, int v, int toward) {
        ColossusMaterial[] screens = {ColossusMaterial.BLUE_WOOL, ColossusMaterial.PURPLE_WOOL, ColossusMaterial.ORANGE_WOOL,
                ColossusMaterial.GREEN_WOOL, ColossusMaterial.YELLOW_WOOL};
        box(s, u, u, y, y + 2, v, v + 1, ColossusMaterial.DEEP_TILES);
        box(s, u + toward, u + toward, y + 1, y + 1, v, v + 1, screens[Math.floorMod(v, screens.length)]);
        box(s, u, u, y + 3, y + 3, v, v + 1, ColossusMaterial.GLOWSTONE);
        box(s, u + toward, u + toward, y, y, v, v + 1, ColossusMaterial.RED_WOOL);
    }

    private static void chandelier(ColossusShape s, int u, int v, int top, int drop) {
        for (int y = top; y > top - drop; y--) {
            s.set(u, y, v, ColossusMaterial.WALL);
        }
        s.set(u, top - drop, v, ColossusMaterial.LANTERN);
        if (drop >= 2) {
            s.set(u + 1, top - drop, v, ColossusMaterial.GOLD);
            s.set(u - 1, top - drop, v, ColossusMaterial.GOLD);
            s.set(u, top - drop, v + 1, ColossusMaterial.GOLD);
            s.set(u, top - drop, v - 1, ColossusMaterial.GOLD);
        }
    }

    /** A line of posts (a rail) from (u0, v0) to (u1, v1) along one axis at height {@code y}, gold at its ends and every sixth. */
    private static void rail(ColossusShape s, int u0, int v0, int u1, int v1, int y) {
        int du = Integer.signum(u1 - u0);
        int dv = Integer.signum(v1 - v0);
        int n = Math.max(Math.abs(u1 - u0), Math.abs(v1 - v0));
        for (int k = 0; k <= n; k++) {
            s.set(u0 + du * k, y, v0 + dv * k, k == 0 || k == n || k % 6 == 0 ? ColossusMaterial.GOLD_POST : ColossusMaterial.FENCE);
        }
    }

    /**
     * A framed picture on a wall, {@code w} wide and {@code h} high with its foot at {@code y}: on the plane u = {@code fixed}
     * (spreading over v about {@code mid}) when {@code onSide}, else on v = {@code fixed} (spreading over u). Gold frame; the
     * picture is a landscape (0), a sunset (1), a starry night (2) or a pattern (3).
     */
    private static void painting(ColossusShape s, boolean onSide, int fixed, int y, int mid, int w, int h, int style) {
        for (int a = -(w / 2); a <= w / 2; a++) {
            for (int b = 0; b < h; b++) {
                boolean frame = Math.abs(a) == w / 2 || b == 0 || b == h - 1;
                double t = h > 3 ? (b - 1) / (double) (h - 3) : 0.5D;
                ColossusMaterial m;
                if (frame) {
                    m = ColossusMaterial.GOLD;
                } else if (style == 0) {
                    boolean hill = t < 0.45D + 0.18D * Math.sin(a * 0.7D);
                    m = hill ? (t < 0.2D ? ColossusMaterial.GREEN_WOOL : ColossusMaterial.MOSS) : ColossusMaterial.BLUE_WOOL;
                    if (!hill && t > 0.7D && a == -(w / 2) + 2) {
                        m = ColossusMaterial.YELLOW_WOOL;
                    }
                } else if (style == 1) {
                    m = t < 0.3D ? ColossusMaterial.ORANGE_WOOL : t < 0.6D ? ColossusMaterial.RED_WOOL : ColossusMaterial.PURPLE_WOOL;
                    if (t >= 0.25D && t <= 0.5D && Math.abs(a) <= 1) {
                        m = ColossusMaterial.YELLOW_WOOL;
                    }
                } else if (style == 2) {
                    m = t < 0.15D ? ColossusMaterial.BLUE_WOOL : ColossusMaterial.BLACK_WOOL;
                    if (m == ColossusMaterial.BLACK_WOOL && Math.floorMod(a * 7 + b * 13, 5) == 0) {
                        m = ColossusMaterial.YELLOW_WOOL;
                    }
                } else {
                    ColossusMaterial[] pattern = {ColossusMaterial.RED_WOOL, ColossusMaterial.WOOL, ColossusMaterial.BLUE_WOOL, ColossusMaterial.YELLOW_WOOL};
                    m = pattern[Math.floorMod(a + b * 2, pattern.length)];
                }
                if (onSide) {
                    s.set(fixed, y + b, mid + a, m);
                } else {
                    s.set(mid + a, y + b, fixed, m);
                }
            }
        }
    }

    /** A great chandelier: a chain down from {@code top} to rings of gold with warm lamps about them. */
    private static void grandChandelier(ColossusShape s, int u, int v, int top, int drop) {
        for (int y = top; y > top - drop; y--) {
            s.set(u, y, v, ColossusMaterial.WALL);
        }
        int y = top - drop;
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                int r2 = a * a + b * b;
                if (r2 >= 6 && r2 <= 10) {
                    s.set(u + a, y, v + b, ColossusMaterial.GOLD);
                }
            }
        }
        s.set(u, y, v, ColossusMaterial.GOLD);
        for (int[] p : new int[][]{{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
            s.set(u + p[0], y - 1, v + p[1], ColossusMaterial.GLOWSTONE);
        }
        for (int[] p : new int[][]{{2, 2}, {-2, 2}, {2, -2}, {-2, -2}}) {
            s.set(u + p[0], y - 1, v + p[1], ColossusMaterial.GOLD_POST);
        }
        // the upper ring, smaller, on four spokes
        for (int[] p : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            s.set(u + p[0], y + 2, v + p[1], ColossusMaterial.GOLD);
            s.set(u + 2 * p[0], y + 1, v + 2 * p[1], ColossusMaterial.GOLD);
            s.set(u + 2 * p[0], y + 2, v + 2 * p[1], ColossusMaterial.LANTERN);
        }
        s.set(u, y + 1, v, ColossusMaterial.LANTERN);
    }

    /** A lamp set into a wall (flush with it, so that it is in no one's way). */
    private static void lamp(ColossusShape s, int u, int y, int v) {
        s.set(u, y, v, ColossusMaterial.GLOWSTONE);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The building
    // ---------------------------------------------------------------------------------------------------------------------

    static void build(ColossusShape s) {
        // the shell of the building, then the air of each floor carved out of it
        box(s, -HALF_U - 2, HALF_U + 2, FLOOR - 1, ROOF + 1, V0 - 2, V1 + 2, ColossusMaterial.PLANKS);
        for (int i = 0; i < 4; i++) {
            box(s, -HALF_U, HALF_U, LEVELS[i] + 1, airTop(i), V0, V1, null);
            outerWalls(s, i);
            floor(s, i);
            ceiling(s, i);
        }
        for (int side = -1; side <= 1; side += 2) {
            gallery(s, side);
        }
        pier(s);
        stairs(s);
        // the bands: the back (V0 to -46), the middle with the stairs (-44 to 0) and the front (2 to V1), cut by walls
        for (int i = 0; i < 4; i++) {
            wallV(s, i, -45, -HALF_U, HALF_U);
            wallV(s, i, 1, -HALF_U, HALF_U);
            openU(s, i, -6, 6, -45, 7);
            openU(s, i, -6, 6, 1, 7);
            openU(s, i, LANE0 - 1, LANE1 + 1, -45, 7);
            openU(s, i, -LANE1 - 1, -LANE0 + 1, -45, 7);
        }
        lobby(s);
        shops(s);
        restaurant(s);
        suites(s, 1);
        leisure(s);
        spa(s);
        garden(s);
        halls(s);
        atrium(s);
    }

    private static void outerWalls(ColossusShape s, int level) {
        int base = LEVELS[level];
        for (int y = base + 1; y <= airTop(level); y++) {
            ColossusMaterial m = wall(y, base);
            for (int v = V0; v <= V1; v++) {
                s.set(-HALF_U - 1, y, v, m);
                s.set(HALF_U + 1, y, v, m);
            }
            for (int u = -HALF_U; u <= HALF_U; u++) {
                s.set(u, y, V0 - 1, m);
                s.set(u, y, V1 + 1, m);
            }
        }
    }

    private static void floor(ColossusShape s, int level) {
        int y = LEVELS[level];
        for (int u = -HALF_U; u <= HALF_U; u++) {
            for (int v = V0; v <= V1; v++) {
                boolean grid = Math.floorMod(u, 8) == 0 || Math.floorMod(v, 8) == 0;
                ColossusMaterial m = grid ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS;
                // the runner down the middle: red, between white, as in a great hotel's hall
                boolean runner = level < 3 || v < -46;
                if (runner && Math.abs(u) <= 1) {
                    m = ColossusMaterial.RED_WOOL;
                } else if (runner && Math.abs(u) <= 3) {
                    m = ColossusMaterial.WOOL;
                }
                s.set(u, y, v, m);
            }
        }
    }

    private static void ceiling(ColossusShape s, int level) {
        int top = airTop(level);
        int drop = level == 0 ? 3 : level == 3 ? 2 : 1;
        for (int v = V0 + 6; v <= V1 - 3; v += 12) {
            // (the beams stop short of the stairs, whose last steps climb to the ceiling)
            box(s, -(LANE0 - 2), LANE0 - 2, top, top, v, v + 1, ColossusMaterial.STRIPPED);
            both(s, LANE1 + 2, HALF_U, top, top, v, v + 1, ColossusMaterial.STRIPPED);
            for (int u : new int[]{-18, 0, 18}) {
                chandelier(s, u, v + 6, top, drop);
            }
        }
    }

    /** The long carpeted gallery in from a flank, and the terrace outside it. */
    private static void gallery(ColossusShape s, int side) {
        int base = FLOOR;
        int in = side * (HALF_U + 1);
        int out = side * 92;
        // where the rock's face is, along the gallery (before it is cut)
        int mouth = 60;
        while (mouth < 92 && s.filled(side * mouth, base + 4, DOOR_V)) {
            mouth++;
        }
        box(s, in, out, base + 1, base + 7, DOOR_V - DOOR_HALF, DOOR_V + DOOR_HALF, null);
        for (int u = Math.min(in, out); u <= Math.max(in, out); u++) {
            for (int y = base; y <= base + 8; y++) {
                for (int v = DOOR_V - DOOR_HALF - 1; v <= DOOR_V + DOOR_HALF + 1; v++) {
                    boolean edge = y == base || y == base + 8 || Math.abs(v - DOOR_V) > DOOR_HALF;
                    if (!edge) {
                        continue;
                    }
                    boolean floor = y == base && Math.abs(u) <= mouth + 2;
                    if (!s.filled(u, y, v) && !floor) {
                        continue;
                    }
                    ColossusMaterial m;
                    if (y == base) {
                        int d = Math.abs(v - DOOR_V);
                        m = d <= 1 ? ColossusMaterial.RED_WOOL : d <= 3 ? ColossusMaterial.WOOL : ColossusMaterial.PLANKS;
                    } else if (y == base + 8) {
                        m = ColossusMaterial.STRIPPED;
                    } else {
                        m = Math.floorMod(u, 8) == 0 ? ColossusMaterial.PILLAR : wall(y, base);
                    }
                    s.set(u, y, v, m);
                }
            }
        }
        // the doorway into the hall: framed in white, and the lights down the gallery
        for (int y = base + 1; y <= base + 8; y++) {
            for (int d = 0; d <= 1; d++) {
                int u = side * (HALF_U + 1 + d);
                s.set(u, y, DOOR_V - DOOR_HALF - 1, ColossusMaterial.PILLAR);
                s.set(u, y, DOOR_V + DOOR_HALF + 1, ColossusMaterial.PILLAR);
            }
        }
        for (int u = 36; u < mouth; u += 6) {
            s.set(side * u, base + 7, DOOR_V, ColossusMaterial.LANTERN);
            for (int dv = -1; dv <= 1; dv += 2) {
                s.set(side * u, base + 4, DOOR_V + dv * DOOR_HALF, ColossusMaterial.LANTERN);
            }
        }
        // the great doorway in the cliff: two white posts and a lintel
        for (int du = -1; du <= 1; du++) {
            for (int y = base + 1; y <= base + 8; y++) {
                s.set(side * (mouth + du), y, DOOR_V - DOOR_HALF - 1, ColossusMaterial.PILLAR);
                s.set(side * (mouth + du), y, DOOR_V + DOOR_HALF + 1, ColossusMaterial.PILLAR);
            }
            for (int v = DOOR_V - DOOR_HALF - 1; v <= DOOR_V + DOOR_HALF + 1; v++) {
                s.set(side * (mouth + du), base + 8, v, ColossusMaterial.GOLD);
                s.set(side * (mouth + du), base + 9, v, ColossusMaterial.PILLAR);
            }
        }
        stage(s, side, base, mouth + 1, TERRACE_U1, TERRACE_V0, TERRACE_V1);
    }

    /**
     * A landing stage of stone, a rail round its three free sides and a light at each far corner; the end (the {@code far}
     * edge, away from the rock) is all grip but for a gap where one steps up from the climb.
     */
    private static void stage(ColossusShape s, int side, int y, int near, int far, int v0, int v1) {
        int mid = (v0 + v1) / 2;
        for (int a = near; a <= far; a++) {
            int u = side * a;
            for (int v = v0; v <= v1; v++) {
                boolean edge = a == far || v == v0 || v == v1;
                s.set(u, y, v, a == far && Math.abs(v - mid) <= 1 ? ColossusMaterial.GRIP
                        : edge ? ColossusMaterial.CHISELED_BRICKS : ColossusMaterial.STONE_BRICKS);
                if (a <= near + 3) {
                    // a mass under its root, on the flank
                    for (int yy = y - 1; yy >= y - 7; yy--) {
                        s.fill(u, yy, v, ColossusMaterial.TUFF_BRICKS);
                    }
                }
                boolean end = a == far && Math.abs(v - mid) > 1;
                if (v == v0 || v == v1 || end) {
                    s.set(u, y + 1, v, ColossusMaterial.WALL);
                    if (a == far && (v == v0 || v == v1)) {
                        s.set(u, y + 2, v, ColossusMaterial.WALL);
                        s.set(u, y + 3, v, ColossusMaterial.LANTERN);
                    }
                }
            }
        }
    }

    /** The little pier at the top of the climbed leg, and the ledges up the wall from it to the terrace. */
    private static void pier(ColossusShape s) {
        stage(s, 1, PIER_Y, PIER_U0, PIER_U1, PIER_V0, PIER_V1);
        // (all out to one plane, so that each is a hop from the one below)
        int[] surface = new int[LEDGE_Y.length];
        int plane = 0;
        for (int k = 0; k < LEDGE_Y.length; k++) {
            int u = 60;
            while (u < 92 && s.filled(u, LEDGE_Y[k] - 1, LEDGE_V[k])) {
                u++;
            }
            surface[k] = u;
            plane = Math.max(plane, u + 1);
        }
        for (int k = 0; k < LEDGE_Y.length; k++) {
            int y = LEDGE_Y[k] - 1;
            int v = LEDGE_V[k];
            for (int a = -1; a <= 1; a++) {
                for (int u = surface[k] - 1; u <= plane + 1; u++) {
                    s.set(u, y, v + a, u == plane + 1 ? ColossusMaterial.GRIP : ColossusMaterial.TUFF_BRICKS);
                    if (u >= surface[k]) {
                        for (int up = 1; up <= 2; up++) {
                            s.set(u, y + up, v + a, null);
                        }
                    }
                }
            }
        }
    }

    /** The three flights of the stairs up either side, the holes they come up through, and a rail round each. */
    private static void stairs(ColossusShape s) {
        for (int side = -1; side <= 1; side += 2) {
            for (int[] flight : FLIGHTS) {
                int base = LEVELS[flight[0]];
                int start = flight[1];
                int rise = flight[2];
                int next = LEVELS[flight[0] + 1];
                for (int j = 0; j < rise; j++) {
                    for (int u = LANE0; u <= LANE1; u++) {
                        for (int y = base + 1; y <= base + 1 + j; y++) {
                            s.set(side * u, y, start + 2 * j, ColossusMaterial.QUARTZ);
                            s.set(side * u, y, start + 2 * j + 1, ColossusMaterial.PLANKS);
                        }
                    }
                    // a red carpet down the middle of the steps, and (where the slab is not yet over them) a rail with a lamp
                    int top = base + 1 + j;
                    for (int u = LANE0 + 1; u <= LANE1 - 1; u++) {
                        s.set(side * u, top, start + 2 * j, ColossusMaterial.RED_WOOL);
                        s.set(side * u, top, start + 2 * j + 1, ColossusMaterial.RED_WOOL);
                    }
                    if (j <= rise - 6) {
                        for (int dv = 0; dv <= 1; dv++) {
                            s.set(side * (LANE0 - 1), top + 1, start + 2 * j + dv, ColossusMaterial.FENCE);
                            s.set(side * (LANE1 + 1), top + 1, start + 2 * j + dv, ColossusMaterial.FENCE);
                        }
                        if (j % 2 == 0) {
                            s.set(side * (LANE0 - 1), top + 2, start + 2 * j, ColossusMaterial.GLOWSTONE);
                            s.set(side * (LANE1 + 1), top + 2, start + 2 * j, ColossusMaterial.GLOWSTONE);
                        }
                    }
                }
                // the slab over the last steps is cut away, so one comes up through it
                int lowV = start + 2 * (rise - 5);
                int highV = start + 2 * (rise - 2) + 1;
                for (int v = lowV; v <= highV; v++) {
                    for (int u = LANE0; u <= LANE1; u++) {
                        s.set(side * u, next, v, null);
                        // (the layer under the slab too, but for where the last step but one stands)
                        if (v < start + 2 * (rise - 2)) {
                            s.set(side * u, next - 1, v, null);
                        }
                    }
                    s.set(side * (LANE0 - 1), next + 1, v, v == lowV || v == highV ? ColossusMaterial.GOLD_POST : ColossusMaterial.FENCE);
                    s.set(side * (LANE1 + 1), next + 1, v, v == lowV || v == highV ? ColossusMaterial.GOLD_POST : ColossusMaterial.FENCE);
                }
                for (int u = LANE0; u <= LANE1; u++) {
                    s.set(side * u, next + 1, lowV - 1, ColossusMaterial.FENCE);
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The ground floor
    // ---------------------------------------------------------------------------------------------------------------------

    /** The lobby: a fountain, the reception desk with shelves behind it, couches, plants and pillars. */
    private static void lobby(ColossusShape s) {
        int f = FLOOR;
        // pillars, in white with gold feet and capitals
        for (int v : PILLAR_V) {
            for (int u : new int[]{12, 24}) {
                for (int side = -1; side <= 1; side += 2) {
                    for (int du = 0; du <= 1; du++) {
                        for (int dv = 0; dv <= 1; dv++) {
                            for (int y = f + 1; y <= airTop(0); y++) {
                                s.set(side * (u + du), y, v + dv, y == f + 1 || y == airTop(0) ? ColossusMaterial.GOLD : ColossusMaterial.PILLAR);
                            }
                        }
                    }
                }
            }
        }
        // the fountain in the middle of the lobby
        int fv = -72;
        for (int u = -7; u <= 7; u++) {
            for (int v = fv - 7; v <= fv + 7; v++) {
                double r = Math.hypot(u, v - fv);
                if (r <= 5.0D) {
                    s.set(u, f, v, ColossusMaterial.POOL);
                } else if (r <= 6.6D) {
                    s.set(u, f, v, ColossusMaterial.CONCRETE);
                    s.set(u, f + 1, v, ColossusMaterial.CONCRETE);
                }
            }
        }
        for (int y = f + 1; y <= f + 5; y++) {
            s.set(0, y, fv, y == f + 5 ? ColossusMaterial.LANTERN : ColossusMaterial.GOLD);
        }
        // the desk across the way, with the shelves behind where the receptionist stands
        int d = -56;
        box(s, -9, 9, f + 1, f + 1, d, d, ColossusMaterial.QUARTZ);
        box(s, -10, -10, f + 1, f + 3, d, d + 6, ColossusMaterial.GOLD);
        box(s, 10, 10, f + 1, f + 3, d, d + 6, ColossusMaterial.GOLD);
        box(s, -9, 9, f + 1, f + 1, d - 1, d - 1, ColossusMaterial.PLANKS);
        box(s, -9, 9, f + 1, f + 6, d + 6, d + 7, ColossusMaterial.BOOKS);
        for (int u : new int[]{-9, 0, 9}) {
            s.set(u, f + 7, d + 7, ColossusMaterial.LANTERN);
        }
        // couches and low tables against the side walls, plants in the corners
        for (int side = -1; side <= 1; side += 2) {
            for (int v : new int[]{-94, -86}) {
                couch(s, f + 1, side * 28, side * 30, v, v + 5, side);
                table(s, side * 25, f + 1, v + 2, 1);
            }
            couch(s, f + 1, side * 28, side * 30, -72, -68, side);
            plant(s, side * 29, f + 1, -98);
            plant(s, side * 29, f + 1, -48);
            both(s, 20, 30, f + 1, f + 6, V0, V0 + 1, ColossusMaterial.BOOKS);
        }
        box(s, -2, 2, f, f, -34, -30, ColossusMaterial.WOOL);
        lobbyDetails(s);
    }

    /** The lobby's finery: rings of stone about the fountain, pictures and lamps on the walls, a piano and a fireplace. */
    private static void lobbyDetails(ColossusShape s) {
        int f = FLOOR;
        int fv = -72;
        // the floor about the fountain: black, gold and white rings, like a compass set in the stone
        for (int u = -11; u <= 11; u++) {
            for (int v = fv - 11; v <= fv + 11; v++) {
                double r = Math.hypot(u, v - fv);
                if (r > 6.6D && r <= 7.6D) {
                    s.set(u, f, v, ColossusMaterial.DEEP_TILES);
                } else if (r > 7.6D && r <= 8.6D) {
                    s.set(u, f, v, ColossusMaterial.GOLD);
                } else if (r > 8.6D && r <= 10.2D) {
                    s.set(u, f, v, ((u + v) & 1) == 0 ? ColossusMaterial.CHISELED_QUARTZ : ColossusMaterial.QUARTZ);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            // pictures over the couches, and the lamps set in the wall between
            painting(s, true, side * 30, f + 3, -92, 9, 5, side < 0 ? 0 : 1);
            painting(s, true, side * 30, f + 3, -82, 9, 5, side < 0 ? 2 : 3);
            painting(s, true, side * 30, f + 3, -72, 7, 5, side < 0 ? 1 : 0);
            for (int v : new int[]{-96, -88, -80, -72, -56, -48}) {
                lamp(s, side * (HALF_U + 1), f + 5, v);
            }
        }
        painting(s, false, V0, f + 3, 0, 5, 5, 0);
        // a piano in the left-hand corner, with its stool
        box(s, -19, -16, f + 1, f + 1, -98, -96, ColossusMaterial.BLACK_WOOL);
        box(s, -19, -16, f + 2, f + 2, -98, -97, ColossusMaterial.BLACK_WOOL);
        box(s, -19, -16, f + 1, f + 1, -95, -95, ColossusMaterial.WOOL);
        s.set(-17, f + 1, -93, ColossusMaterial.RED_WOOL);
        // a fireplace in the right-hand corner, with a mantel and an armchair
        box(s, 28, 30, f + 1, airTop(0), -97, -95, ColossusMaterial.BRICKS);
        s.set(28, f + 1, -96, ColossusMaterial.GLOWSTONE);
        s.set(28, f + 2, -96, ColossusMaterial.ORANGE_WOOL);
        box(s, 27, 27, f + 3, f + 3, -97, -95, ColossusMaterial.PLANKS);
        box(s, 25, 26, f + 1, f + 1, -98, -97, ColossusMaterial.RED_WOOL);
        box(s, 25, 25, f + 2, f + 2, -98, -97, ColossusMaterial.RED_WOOL);
    }

    /** Shops along the middle band of the ground floor: a counter and shelves in each, and benches to wait on. */
    private static void shops(ColossusShape s) {
        int f = FLOOR;
        for (int side = -1; side <= 1; side += 2) {
            int s0 = side * 5;
            int s1 = side * 20;
            wallU(s, 0, s0, -27, -3, -21, -9);
            wallU(s, 0, s1, -27, -3);
            for (int v : new int[]{-27, -15, -3}) {
                for (int a = 5; a <= 20; a++) {
                    for (int y = f + 1; y <= airTop(0); y++) {
                        s.set(side * a, y, v, wall(y, f));
                    }
                }
            }
            for (int v : new int[]{-21, -9}) {
                // a counter across, shelves on the back wall, a light and a plant
                box(s, side * 14, side * 14, f + 1, f + 1, v - 3, v + 3, ColossusMaterial.QUARTZ);
                box(s, side * 15, side * 15, f + 1, f + 1, v - 3, v + 3, ColossusMaterial.PLANKS);
                box(s, side * 18, side * 19, f + 1, f + 5, v - 4, v + 4, ColossusMaterial.BOOKS);
                s.set(side * 12, f + 4, v, ColossusMaterial.LANTERN);
                plant(s, side * 7, f + 1, v - 4);
                table(s, side * 9, f + 1, v + 3, 0);
            }
            // the waiting area in front of the stairs
            couch(s, f + 1, side * 7, side * 8, -42, -34, -side);
            table(s, side * 11, f + 1, -38, 1);
            couch(s, f + 1, side * 14, side * 15, -42, -34, side);
        }
    }

    /** The restaurant at the front: four counters, each with its keeper, a kitchen behind, and tables. */
    private static void restaurant(ColossusShape s) {
        int f = FLOOR;
        // the way in from the middle band is wide
        openU(s, 0, -14, 14, 1, 7);
        int[] counters = {-22, -8, 8, 22};
        for (int c : counters) {
            box(s, c - 4, c + 4, f + 1, f + 1, 30, 30, ColossusMaterial.QUARTZ);
            box(s, c - 4, c + 4, f + 1, f + 1, 29, 29, ColossusMaterial.PLANKS);
            box(s, c - 4, c + 4, f + 1, f + 6, V1 - 1, V1, ColossusMaterial.BOOKS);
            box(s, c - 4, c + 4, f + 7, f + 7, V1 - 1, V1, ColossusMaterial.GOLD);
            s.set(c, f + 5, 37, ColossusMaterial.LANTERN);
            s.set(c, f + 6, 30, ColossusMaterial.LANTERN);
        }
        // partitions of the kitchen between the stalls
        for (int u : new int[]{-30, -15, 0, 15, 30}) {
            box(s, u, u, f + 1, airTop(0), 30, V1, ColossusMaterial.PILLAR);
        }
        // the tables, with a seat at each side
        for (int u : new int[]{-24, -16, 16, 24}) {
            for (int v : new int[]{8, 16, 23}) {
                table(s, u, f + 1, v, 1);
                s.set(u - 3, f + 1, v, ColossusMaterial.RED_WOOL);
                s.set(u + 3, f + 1, v, ColossusMaterial.RED_WOOL);
                // a lamp hung over each table on a chain
                s.set(u, airTop(0), v, ColossusMaterial.GOLD);
                s.set(u, airTop(0) - 1, v, ColossusMaterial.WALL);
                s.set(u, airTop(0) - 2, v, ColossusMaterial.WALL);
                s.set(u, airTop(0) - 3, v, ColossusMaterial.GLOWSTONE);
            }
        }
        plant(s, -29, f + 1, 4);
        plant(s, 29, f + 1, 4);
        for (int side = -1; side <= 1; side += 2) {
            painting(s, true, side * 30, f + 3, 11, 11, 5, side < 0 ? 1 : 0);
            painting(s, true, side * 30, f + 3, 24, 9, 5, side < 0 ? 0 : 2);
            for (int v : new int[]{6, 17, 28}) {
                lamp(s, side * (HALF_U + 1), f + 5, v);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The first floor: suites
    // ---------------------------------------------------------------------------------------------------------------------

    /** The back suites' wall is this far from the middle (the hall between is wide, for the well of the lobby to open into). */
    private static final int BACK_W = 10;

    /** A guest suite on each side of the corridor, each with a bed, a desk, a wardrobe, a couch and a rug. */
    private static void suites(ColossusShape s, int level) {
        int y = LEVELS[level];
        int[] back = {-101, -89, -77, -65, -53, -45};
        int[] front = {1, 14, 27, 41};
        for (int side = -1; side <= 1; side += 2) {
            wallU(s, level, side * BACK_W, -100, -46, -95, -83, -71, -59, -49);
            wallU(s, level, side * 5, 2, 40, 7, 20, 34);
            for (int p : back) {
                if (p == back[0] || p == back[back.length - 1]) {
                    continue;
                }
                for (int a = BACK_W; a <= 30; a++) {
                    for (int yy = y + 1; yy <= airTop(level); yy++) {
                        s.set(side * a, yy, p, wall(yy, y));
                    }
                }
            }
            for (int p : front) {
                if (p == front[0] || p == front[front.length - 1]) {
                    continue;
                }
                for (int a = 5; a <= 30; a++) {
                    for (int yy = y + 1; yy <= airTop(level); yy++) {
                        s.set(side * a, yy, p, wall(yy, y));
                    }
                }
            }
            for (int r = 0; r < back.length - 1; r++) {
                suite(s, level, side, back[r] + 1, back[r + 1] - 1, (back[r] + back[r + 1]) / 2, BACK_W);
            }
            for (int r = 0; r < front.length - 1; r++) {
                suite(s, level, side, front[r] + 1, front[r + 1] - 1, (front[r] + front[r + 1]) / 2, 5);
            }
        }
        // (the back wall across the hall is opened as wide as the hall)
        openU(s, level, -(BACK_W - 1), BACK_W - 1, -45, 7);
    }

    private static void suite(ColossusShape s, int level, int side, int v0, int v1, int mid, int w) {
        int y = LEVELS[level] + 1;
        bed(s, y, side * 29, -side, mid - 1);
        // a nightstand with a warm lamp on each side of the bed
        box(s, side * 29, side * 29, y, y, mid + 2, mid + 2, ColossusMaterial.PLANKS);
        s.set(side * 29, y + 1, mid + 2, ColossusMaterial.GLOWSTONE);
        box(s, side * 29, side * 29, y, y, mid - 3, mid - 3, ColossusMaterial.PLANKS);
        s.set(side * 29, y + 1, mid - 3, ColossusMaterial.GLOWSTONE);
        // a rug with a gold border
        int r0 = Math.max(13, w + 6);
        for (int a = r0; a <= 22; a++) {
            for (int dv = -2; dv <= 2; dv++) {
                boolean border = a == r0 || a == 22 || Math.abs(dv) == 2;
                s.set(side * a, y - 1, mid + dv, border ? ColossusMaterial.YELLOW_WOOL : ColossusMaterial.RED_WOOL);
            }
        }
        // a desk with its lamp and chair
        box(s, side * 24, side * 26, y, y, v0, v0, ColossusMaterial.PLANKS);
        s.set(side * 25, y + 1, v0, ColossusMaterial.GLOWSTONE);
        s.set(side * 25, y, v0 + 2, ColossusMaterial.RED_WOOL);
        // books, a wardrobe (with a gold handle), a couch and a plant against the other wall
        box(s, side * (w + 5), side * (w + 7), y, y + 2, v1, v1, ColossusMaterial.BOOKS);
        box(s, side * 26, side * 28, y, y + 2, v1, v1, ColossusMaterial.PLANKS);
        s.set(side * 27, y + 1, v1, ColossusMaterial.GOLD);
        couch(s, y, side * (w + 3), side * (w + 4), v0 + 1, v0 + 3, -side);
        plant(s, side * 29, y, v1);
        // a light hung over the rug
        s.set(side * 17, airTop(level), mid, ColossusMaterial.GOLD);
        s.set(side * 17, airTop(level) - 1, mid, ColossusMaterial.GLOWSTONE);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The second floor: leisure
    // ---------------------------------------------------------------------------------------------------------------------

    private static void leisure(ColossusShape s) {
        int level = 2;
        int y = LEVELS[level] + 1;
        // left, at the back: the recreation room (billiards and arcade machines); right: games and library
        wallU(s, level, -5, -98, -46, -72);
        wallU(s, level, 5, -98, -46, -72);
        for (int v : new int[]{-90, -80, -70, -60}) {
            for (int u : new int[]{-20, -12}) {
                box(s, u - 2, u + 2, y, y, v - 1, v + 1, ColossusMaterial.GREEN_WOOL);
                box(s, u - 3, u + 3, y, y, v - 2, v - 2, ColossusMaterial.PLANKS);
                box(s, u - 3, u + 3, y, y, v + 2, v + 2, ColossusMaterial.PLANKS);
                box(s, u - 3, u - 3, y, y, v - 1, v + 1, ColossusMaterial.PLANKS);
                box(s, u + 3, u + 3, y, y, v - 1, v + 1, ColossusMaterial.PLANKS);
                s.set(u, y + 3, v, ColossusMaterial.LANTERN);
                s.set(u, y + 2, v, ColossusMaterial.WALL);
            }
        }
        for (int v = -96; v <= -50; v += 5) {
            arcade(s, -29, y, v, 1);
        }
        box(s, -27, -27, y - 1, y - 1, -97, -48, ColossusMaterial.RED_WOOL);
        // the library: rows of shelves, tables to read at, couches
        for (int u : new int[]{10, 17, 24}) {
            for (int v = -96; v <= -60; v += 14) {
                box(s, u, u, y, y + 3, v, v + 9, ColossusMaterial.BOOKS);
                table(s, u + 3, y, v + 5, 0);
                couch(s, y, u + 5, u + 6, v + 2, v + 3, 1);
            }
        }
        plant(s, 29, y, -98);
        plant(s, 29, y, -48);
        // the front: the cinema on the left, the cafe and the play area on the right
        wallU(s, level, -5, 2, 40, 20);
        wallU(s, level, 5, 2, 40, 10, 30);
        // (a screen at the end, and the rows of seats, an aisle between)
        box(s, -28, -8, y, y + 5, 39, 40, ColossusMaterial.DEEP_TILES);
        box(s, -26, -10, y + 1, y + 4, 38, 38, ColossusMaterial.BASALT);
        for (int v = 8; v <= 30; v += 4) {
            for (int u = -27; u <= -8; u++) {
                if (u >= -18 && u <= -17) {
                    continue;
                }
                s.set(u, y, v, ColossusMaterial.RED_WOOL);
                s.set(u, y + 1, v - 1, ColossusMaterial.RED_WOOL);
            }
        }
        for (int v : new int[]{6, 20, 34}) {
            s.set(-28, y + 3, v, ColossusMaterial.LANTERN);
        }
        // red curtains at either end of the screen, a low stage before it, and a popcorn stand by the door
        box(s, -28, -27, y, y + 3, 36, 38, ColossusMaterial.RED_WOOL);
        box(s, -9, -8, y, y + 3, 36, 38, ColossusMaterial.RED_WOOL);
        box(s, -26, -10, y, y, 35, 36, ColossusMaterial.QUARTZ);
        box(s, -7, -6, y, y, 24, 28, ColossusMaterial.YELLOW_WOOL);
        box(s, -7, -7, y + 1, y + 1, 24, 28, ColossusMaterial.RED_WOOL);
        s.set(-6, y + 1, 26, ColossusMaterial.GLOWSTONE);
        // the cafe: a counter, tables, a light over each
        wallV(s, level, 21, 5, 30, 14);
        box(s, 8, 26, y, y, 18, 18, ColossusMaterial.QUARTZ);
        box(s, 8, 26, y, y, 17, 17, ColossusMaterial.PLANKS);
        for (int u : new int[]{10, 16, 22}) {
            table(s, u, y, 8, 1);
            s.set(u - 3, y, 8, ColossusMaterial.RED_WOOL);
        }
        // the play area: blocks of every colour, steps and a slide of wool
        ColossusMaterial[] colours = {ColossusMaterial.RED_WOOL, ColossusMaterial.GREEN_WOOL, ColossusMaterial.WOOL, ColossusMaterial.GOLD};
        for (int u = 8; u <= 28; u += 5) {
            for (int v = 24; v <= 38; v += 5) {
                int h = 1 + (u + v) % 3;
                box(s, u, u + 2, y, y + h - 1, v, v + 2, colours[((u / 5) + (v / 5)) % colours.length]);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            plant(s, side * 29, y, 4);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The third floor: gym, sauna, spa and the garden with its pool
    // ---------------------------------------------------------------------------------------------------------------------

    private static void spa(ColossusShape s) {
        int level = 3;
        int y = LEVELS[level] + 1;
        wallU(s, level, -5, -98, -46, -72);
        wallU(s, level, 5, -98, -80, -90);
        wallV(s, level, -79, 5, 30, 8, 24);
        wallU(s, level, 17, -98, -80, -90);
        // the gym: machines in rows and a rubber floor
        box(s, -29, -6, LEVELS[level], LEVELS[level], -98, -46, ColossusMaterial.DEEP_TILES);
        for (int v = -96; v <= -52; v += 5) {
            for (int u : new int[]{-26, -20, -14, -9}) {
                box(s, u, u + 1, y, y, v, v + 2, ColossusMaterial.BASALT);
                box(s, u, u, y + 1, y + 2, v, v + 2, ColossusMaterial.DEEP_TILES);
                s.set(u, y + 3, v + 1, ColossusMaterial.LANTERN);
            }
        }
        // the sauna: benches in two tiers, hot stones
        box(s, 6, 16, LEVELS[level], LEVELS[level], -98, -80, ColossusMaterial.PLANKS);
        box(s, 12, 16, y, y, -97, -88, ColossusMaterial.PLANKS);
        box(s, 14, 16, y + 1, y + 1, -97, -88, ColossusMaterial.PLANKS);
        box(s, 7, 8, y, y + 1, -90, -88, ColossusMaterial.COBBLE);
        s.set(7, y + 2, -89, ColossusMaterial.LANTERN);
        // the spa: white wool floor, beds to lie on, a warm tub
        box(s, 18, 29, LEVELS[level], LEVELS[level], -98, -80, ColossusMaterial.WOOL);
        for (int v : new int[]{-96, -91}) {
            box(s, 20, 24, y, y, v, v + 1, ColossusMaterial.WOOL);
            box(s, 20, 20, y, y, v, v + 1, ColossusMaterial.QUARTZ);
        }
        box(s, 25, 28, LEVELS[level], LEVELS[level], -90, -83, ColossusMaterial.POOL);
        box(s, 24, 29, y, y, -91, -91, ColossusMaterial.CONCRETE);
        plant(s, 29, y, -98);
        plant(s, 18, y, -81);
        // the rest of the back: loungers and plants, a place to sit by the light
        for (int side = -1; side <= 1; side += 2) {
            for (int v : new int[]{-72, -66, -60, -54}) {
                couch(s, y, side * 24, side * 26, v, v + 1, side);
            }
            plant(s, side * 29, y, -48);
        }
    }

    private static void garden(ColossusShape s) {
        int level = 3;
        int f = LEVELS[level];
        int y = f + 1;
        openU(s, level, -14, 14, 1, 7);
        // grass over the whole front, a paved path down the middle, a pool to one side with loungers about it
        for (int u = -HALF_U; u <= HALF_U; u++) {
            for (int v = 2; v <= V1; v++) {
                s.set(u, f, v, Math.abs(u) <= 3 ? ColossusMaterial.STONE_BRICKS : ColossusMaterial.GRASS);
            }
        }
        box(s, 9, 26, f, f, 8, 30, ColossusMaterial.POOL);
        box(s, 8, 27, y, y, 7, 7, ColossusMaterial.CONCRETE);
        box(s, 8, 27, y, y, 31, 31, ColossusMaterial.CONCRETE);
        box(s, 8, 8, y, y, 7, 31, ColossusMaterial.CONCRETE);
        box(s, 27, 27, y, y, 7, 31, ColossusMaterial.CONCRETE);
        for (int u : new int[]{10, 14, 18, 22}) {
            box(s, u, u + 1, y, y, 3, 5, ColossusMaterial.WOOL);
            box(s, u, u + 1, y, y, 33, 35, ColossusMaterial.WOOL);
        }
        // trees, bushes and flowers
        for (int[] tree : new int[][]{{-24, 8}, {-14, 22}, {-24, 32}, {-10, 36}, {28, 38}}) {
            for (int up = 0; up < 4; up++) {
                s.set(tree[0], y + up, tree[1], ColossusMaterial.OAK_LOG);
            }
            for (int a = -2; a <= 2; a++) {
                for (int b = -2; b <= 2; b++) {
                    for (int c = 3; c <= 5; c++) {
                        if (Math.abs(a) + Math.abs(b) + Math.abs(c - 4) <= 3) {
                            s.fill(tree[0] + a, y + c, tree[1] + b, ColossusMaterial.OAK_LEAVES);
                        }
                    }
                }
            }
        }
        for (int u = -28; u <= 28; u += 4) {
            for (int v : new int[]{4, 14, 28}) {
                if (Math.abs(u) > 4 && !(u >= 8 && u <= 27 && v >= 7 && v <= 31)) {
                    s.set(u, y, v, (u + v) % 3 == 0 ? ColossusMaterial.BLUET : (u + v) % 3 == 1 ? ColossusMaterial.LILY : ColossusMaterial.FERN);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int v : new int[]{12, 26}) {
                for (int up = 0; up < 5; up++) {
                    s.set(side * 5 + 0, y + up, v, up == 4 ? ColossusMaterial.LANTERN : ColossusMaterial.WALL);
                }
            }
            // low hedges along the path (open every eighth cell to cross it), a pergola over each row of loungers
            for (int v = 6; v <= 38; v++) {
                if (v % 8 != 0 && v != 12 && v != 26) {
                    s.set(side * 4, y, v, ColossusMaterial.AZALEA_LEAVES);
                }
            }
        }
        for (int[] pergola : new int[][]{{8, 25, 2, 6}, {8, 25, 32, 36}}) {
            for (int u : new int[]{pergola[0], pergola[1]}) {
                for (int v : new int[]{pergola[2], pergola[3]}) {
                    box(s, u, u, y, y + 3, v, v, ColossusMaterial.DARK_WOOD);
                }
            }
            box(s, pergola[0], pergola[1], y + 4, y + 4, pergola[2], pergola[2], ColossusMaterial.PLANKS);
            box(s, pergola[0], pergola[1], y + 4, y + 4, pergola[3], pergola[3], ColossusMaterial.PLANKS);
            for (int u = pergola[0]; u <= pergola[1]; u += 3) {
                box(s, u, u, y + 4, y + 4, pergola[2], pergola[3], ColossusMaterial.PLANKS);
            }
            for (int u = pergola[0] + 1; u <= pergola[1]; u += 3) {
                s.set(u, y + 5, (pergola[2] + pergola[3]) / 2, ColossusMaterial.AZALEA_LEAVES);
            }
        }
        // a fountain at the far end of the path: a round basin of white with a golden jet
        for (int u = -4; u <= 4; u++) {
            for (int v = 27; v <= 37; v++) {
                double r = Math.hypot(u, v - 32);
                if (r <= 2.6D) {
                    s.set(u, f, v, ColossusMaterial.POOL);
                } else if (r <= 3.7D) {
                    s.set(u, y, v, ColossusMaterial.CONCRETE);
                }
            }
        }
        for (int up = 0; up <= 2; up++) {
            s.set(0, y + up, 32, ColossusMaterial.GOLD);
        }
    }

    /** The halls of the middle band on every floor but the ground: couches, plants and lights by the stairs. */
    private static void halls(ColossusShape s) {
        for (int level = 1; level <= 3; level++) {
            int y = LEVELS[level] + 1;
            for (int side = -1; side <= 1; side += 2) {
                couch(s, y, side * 28, side * 30, -43, -38, side);
                table(s, side * 25, y, -41, 1);
                plant(s, side * 29, y, -2);
                plant(s, side * 7, y, -43);
                for (int v : new int[]{-34, -24, -14, -6}) {
                    lamp(s, side * (HALF_U + 1), y + 2, v);
                }
                if (level == 3) {
                    painting(s, true, side * 30, y + 1, -24, 11, 5, side < 0 ? 1 : 2);
                }
                if (level == 1) {
                    box(s, side * 8, side * 18, y - 1, y - 1, -40, -4, ColossusMaterial.RED_WOOL);
                    for (int v : new int[]{-36, -10}) {
                        couch(s, y, side * 9, side * 10, v, v + 4, -side);
                        table(s, side * 13, y, v + 2, 1);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The atrium: the lobby opened through the first floor, with a grand stair up either side
    // ---------------------------------------------------------------------------------------------------------------------

    /** The well through the first floor's slab: |u| up to this, and v from here to there. */
    private static final int WELL_U = 5;
    private static final int WELL_V0 = -99;
    private static final int WELL_V1 = -62;
    /** The grand stairs: the v of the first step's near edge, and how many steps (up to the first floor's own level). */
    private static final int GRAND_V = -82;
    private static final int GRAND_RISE = 9;

    private static void atrium(ColossusShape s) {
        int f = FLOOR;
        int slab = LEVELS[1];
        int air = airTop(1);
        // the well, through the dark layer under the slab, the slab itself, and what hung in it (the beams come back)
        for (int u = -WELL_U; u <= WELL_U; u++) {
            for (int v = WELL_V0; v <= WELL_V1; v++) {
                for (int y = f + 2; y <= air; y++) {
                    s.set(u, y, v, null);
                }
            }
        }
        for (int v : new int[]{-94, -82, -70}) {
            box(s, -WELL_U, WELL_U, air, air, v, v + 1, ColossusMaterial.STRIPPED);
        }
        // the edge of the balcony all round it, in chiselled quartz, with a rail on it (open where the stairs come up)
        for (int v = WELL_V0 - 1; v <= WELL_V1 + 1; v++) {
            s.set(-WELL_U - 1, slab, v, ColossusMaterial.CHISELED_QUARTZ);
            s.set(WELL_U + 1, slab, v, ColossusMaterial.CHISELED_QUARTZ);
        }
        for (int u = -WELL_U - 1; u <= WELL_U + 1; u++) {
            s.set(u, slab, WELL_V0 - 1, ColossusMaterial.CHISELED_QUARTZ);
            s.set(u, slab, WELL_V1 + 1, ColossusMaterial.CHISELED_QUARTZ);
        }
        int topV = GRAND_V - 2 * (GRAND_RISE - 1) - 1;
        for (int side = -1; side <= 1; side += 2) {
            rail(s, side * (WELL_U + 1), topV + 4, side * (WELL_U + 1), WELL_V1 + 1, slab + 1);
        }
        rail(s, -WELL_U - 1, WELL_V0 - 1, WELL_U + 1, WELL_V0 - 1, slab + 1);
        rail(s, -WELL_U - 1, WELL_V1 + 1, WELL_U + 1, WELL_V1 + 1, slab + 1);
        // the fountain's jet, now that there is room: a golden column to a lantern, the chandelier beyond
        for (int y = f + 2; y <= f + 5; y++) {
            s.set(0, y, -72, ColossusMaterial.GOLD);
        }
        s.set(0, f + 6, -72, ColossusMaterial.GLOWSTONE);
        grandChandelier(s, 0, -80, air, 7);
        grandChandelier(s, 0, -66, air, 5);
        // the grand stairs: dark oak below, a white tread with a red carpet down it, a rail along either side
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < GRAND_RISE; j++) {
                int top = f + 1 + j;
                for (int u = 3; u <= WELL_U; u++) {
                    for (int y = f + 1; y <= top; y++) {
                        ColossusMaterial m = y == top ? (u == 4 ? ColossusMaterial.RED_WOOL : ColossusMaterial.QUARTZ) : ColossusMaterial.PLANKS;
                        s.set(side * u, y, GRAND_V - 2 * j, m);
                        s.set(side * u, y, GRAND_V - 2 * j - 1, m);
                    }
                }
                for (int dv = 0; dv <= 1; dv++) {
                    s.set(side * 2, top + 1, GRAND_V - 2 * j - dv, ColossusMaterial.FENCE);
                    if (j <= 5) {
                        s.set(side * (WELL_U + 1), top + 1, GRAND_V - 2 * j - dv, ColossusMaterial.FENCE);
                    }
                }
                if (j % 3 == 1) {
                    s.set(side * 2, top + 2, GRAND_V - 2 * j, ColossusMaterial.GLOWSTONE);
                }
            }
            // (the nook behind the top step is a bookcase)
            box(s, side * 3, side * WELL_U, f + 1, airTop(0), V0, V0, ColossusMaterial.BOOKS);
        }
        // the first floor's hall about the well: a red carpet down either side, lamps in the walls, plants at the ends
        for (int side = -1; side <= 1; side += 2) {
            for (int v = V0; v <= -46; v++) {
                s.set(side * 7, slab, v, ColossusMaterial.RED_WOOL);
                s.set(side * 8, slab, v, ColossusMaterial.RED_WOOL);
            }
            for (int v : new int[]{-89, -77, -65, -54}) {
                lamp(s, side * BACK_W, slab + 3, v);
            }
            plant(s, side * (BACK_W - 1), slab + 1, V0);
            plant(s, side * (BACK_W - 1), slab + 1, -47);
        }
    }
}
