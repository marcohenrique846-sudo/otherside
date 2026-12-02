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
                s.set(u, y, d - 2, ColossusMaterial.PILLAR);
                s.set(u, y, d + 2, ColossusMaterial.PILLAR);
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
                s.set(d - 2, y, v, ColossusMaterial.PILLAR);
                s.set(d + 2, y, v, ColossusMaterial.PILLAR);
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

    private static void table(ColossusShape s, int u, int y, int v, int r) {
        box(s, u - r, u + r, y, y, v - r, v + r, ColossusMaterial.PLANKS);
        s.set(u, y + 1, v, ColossusMaterial.LANTERN);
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

    private static void arcade(ColossusShape s, int u, int y, int v, int toward) {
        box(s, u, u, y, y + 2, v, v + 1, ColossusMaterial.DEEP_TILES);
        box(s, u + toward, u + toward, y + 1, y + 1, v, v + 1, ColossusMaterial.LANTERN);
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
                    s.set(side * (LANE0 - 1), next + 1, v, ColossusMaterial.WALL);
                    s.set(side * (LANE1 + 1), next + 1, v, ColossusMaterial.WALL);
                }
                for (int u = LANE0; u <= LANE1; u++) {
                    s.set(side * u, next + 1, lowV - 1, ColossusMaterial.WALL);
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
        int fv = -76;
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
            }
        }
        plant(s, -29, f + 1, 4);
        plant(s, 29, f + 1, 4);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The first floor: suites
    // ---------------------------------------------------------------------------------------------------------------------

    /** A guest suite on each side of the corridor, each with a bed, a desk, a couch and a rug. */
    private static void suites(ColossusShape s, int level) {
        int y = LEVELS[level];
        int[] back = {-101, -89, -77, -65, -53, -45};
        int[] front = {1, 14, 27, 41};
        for (int side = -1; side <= 1; side += 2) {
            wallU(s, level, side * 5, -100, -46, -95, -83, -71, -59, -49);
            wallU(s, level, side * 5, 2, 40, 7, 20, 34);
            for (int p : back) {
                if (p == back[0] || p == back[back.length - 1]) {
                    continue;
                }
                for (int a = 5; a <= 30; a++) {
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
                suite(s, level, side, back[r] + 1, back[r + 1] - 1, (back[r] + back[r + 1]) / 2);
            }
            for (int r = 0; r < front.length - 1; r++) {
                suite(s, level, side, front[r] + 1, front[r + 1] - 1, (front[r] + front[r + 1]) / 2);
            }
        }
    }

    private static void suite(ColossusShape s, int level, int side, int v0, int v1, int mid) {
        int y = LEVELS[level] + 1;
        bed(s, y, side * 29, -side, mid - 1);
        box(s, side * 29, side * 29, y, y + 1, mid + 2, mid + 2, ColossusMaterial.PLANKS);
        s.set(side * 29, y + 2, mid + 2, ColossusMaterial.LANTERN);
        box(s, side * 29, side * 29, y, y, mid - 3, mid - 3, ColossusMaterial.PLANKS);
        // a rug, a desk with its seat, a couch and a plant
        box(s, side * 13, side * 22, y - 1, y - 1, mid - 2, mid + 2, ColossusMaterial.RED_WOOL);
        box(s, side * 24, side * 26, y, y, v0, v0, ColossusMaterial.PLANKS);
        s.set(side * 25, y + 1, v0, ColossusMaterial.LANTERN);
        s.set(side * 25, y, v0 + 2, ColossusMaterial.RED_WOOL);
        box(s, side * 10, side * 12, y, y, v1, v1, ColossusMaterial.BOOKS);
        box(s, side * 10, side * 12, y + 1, y + 2, v1, v1, ColossusMaterial.BOOKS);
        couch(s, y, side * 8, side * 9, v0 + 1, v0 + 3, -side);
        plant(s, side * 29, y, v1);
        s.set(side * 7, airTop(level) - 1, mid, ColossusMaterial.LANTERN);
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
}
