package com.marco.otherside.colossus;

import java.util.List;

/**
 * 1.80.0: the hotel in the colossus's belly: a great hall of dark oak and white stone carved out of its trunk, two floors
 * (a lobby with a reception desk and a restaurant of food stalls, and galleries of rooms over it, reached by a stair on
 * either side), and from the middle of each flank a tunnel out to a balcony on the outside, where one may step in.
 * Everything is cells of the trunk's frame ({@link ColossusIsland}); the people who work there are
 * {@code PlazaMerchantEntity}s (of the trade named) that stand at the places in {@link #KEEPERS} and go along with the colossus.
 */
public final class ColossusHotel {

    /** The hall inside: |u| up to this, v from {@link #V0} to {@link #V1}. */
    public static final int HALF_U = 31;
    public static final int V0 = -72;
    public static final int V1 = 16;
    /** The floor's cells; the lower floor's air above (67 to 77), the gallery's floor, the upper air and the ceiling. */
    public static final int FLOOR = 84;
    public static final int MEZZ = FLOOR + 12;
    public static final int CEIL = FLOOR + 23;
    /** The tunnels from the flanks: their middle (v) and half width. */
    public static final int DOOR_V = -64;
    private static final int DOOR_HALF = 3;
    /** The balconies outside: from this far out (|u|) to this, and from this v to this. */
    public static final int BALCONY_U0 = 72;
    public static final int BALCONY_U1 = 78;
    public static final int BALCONY_V0 = -68;
    public static final int BALCONY_V1 = -60;

    /** Someone who works there: what they are, and where they stand (the feet) and face (a yaw in the colossus's frame). */
    public record Keeper(String shop, double u, double y, double v, float yaw) {
    }

    /** The receptionist behind the desk, and the cooks and sellers behind the counters of the restaurant. */
    public static final List<Keeper> KEEPERS = List.of(
            new Keeper("RECEPTION", 0.5D, FLOOR + 1, -43.5D, 180.0F),
            new Keeper("FOOD", -23.5D, FLOOR + 1, 13.5D, 180.0F),
            new Keeper("BAKERY", -7.5D, FLOOR + 1, 13.5D, 180.0F),
            new Keeper("BAR", 8.5D, FLOOR + 1, 13.5D, 180.0F),
            new Keeper("SWEETS", 24.5D, FLOOR + 1, 13.5D, 180.0F));

    private static final int[] PILLARS = {-68, -54, -36, -12, 2, 14};
    private static final int[] PARTITIONS = {-46, -34, -22, -10, 2, 14};

    private ColossusHotel() {
    }

    /** Whether the cell is in a room or a tunnel of it, which is lit of itself. */
    public static boolean lit(int u, int y, int v) {
        if (y < FLOOR - 1 || y > CEIL + 2) {
            return false;
        }
        if (Math.abs(u) <= HALF_U + 3 && v >= V0 - 3 && v <= V1 + 3) {
            return true;
        }
        return Math.abs(u) <= 90 && v >= DOOR_V - DOOR_HALF - 2 && v <= DOOR_V + DOOR_HALF + 2 && y <= FLOOR + 11;
    }

    private static void box(ColossusShape s, int u0, int u1, int y0, int y1, int v0, int v1, ColossusMaterial m) {
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) {
            for (int y = y0; y <= y1; y++) {
                for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) {
                    s.set(u, y, v, m);
                }
            }
        }
    }

    /** What the wall of the hall is made of at a height: wainscot, a white line, then dark oak. */
    private static ColossusMaterial wall(int y) {
        return y <= FLOOR + 3 ? ColossusMaterial.STRIPPED : y == FLOOR + 4 ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS;
    }

    static void build(ColossusShape s) {
        // the shell of the hall, then what is inside it carved out
        box(s, -HALF_U - 2, HALF_U + 2, FLOOR - 1, CEIL + 1, V0 - 2, V1 + 2, ColossusMaterial.PLANKS);
        box(s, -HALF_U, HALF_U, FLOOR + 1, CEIL - 1, V0, V1, null);
        // the two tunnels out, and what they are lined with
        for (int side = -1; side <= 1; side += 2) {
            int in = side * (HALF_U + 1);
            int out = side * 92;
            box(s, in, out, FLOOR + 1, FLOOR + 8, DOOR_V - DOOR_HALF, DOOR_V + DOOR_HALF, null);
            for (int u = Math.min(in, out); u <= Math.max(in, out); u++) {
                for (int y = FLOOR; y <= FLOOR + 9; y++) {
                    for (int v = DOOR_V - DOOR_HALF - 1; v <= DOOR_V + DOOR_HALF + 1; v++) {
                        boolean edge = y == FLOOR || y == FLOOR + 9 || Math.abs(v - DOOR_V) > DOOR_HALF;
                        if (edge && (s.filled(u, y, v) || y == FLOOR && Math.abs(u) < BALCONY_U0 + 4)) {
                            s.set(u, y, v, y == FLOOR ? (v - DOOR_V) % 4 == 0 ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS
                                    : y == FLOOR + 9 ? ColossusMaterial.STRIPPED : wall(y));
                        }
                    }
                }
            }
            // the doorway into the hall: framed in white
            for (int y = FLOOR + 1; y <= FLOOR + 9; y++) {
                for (int d = 0; d <= 1; d++) {
                    int u = side * (HALF_U + 1 + d);
                    s.set(u, y, DOOR_V - DOOR_HALF - 1, ColossusMaterial.PILLAR);
                    s.set(u, y, DOOR_V + DOOR_HALF + 1, ColossusMaterial.PILLAR);
                }
            }
            for (int u : new int[]{36, 44, 52, 60}) {
                s.set(side * u, FLOOR + 8, DOOR_V, ColossusMaterial.LANTERN);
            }
            balcony(s, side);
        }
        floor(s);
        walls(s);
        ceiling(s);
        gallery(s);
        lobby(s);
        restaurant(s);
    }

    /**
     * A landing stage of stone out of the tunnel's mouth, a rail round its three free sides and a light at each corner:
     * the thigh of the leg that is climbed comes up beside it, and its last rung is one hop from it.
     */
    private static void balcony(ColossusShape s, int side) {
        int near = side * BALCONY_U0;
        int far = side * BALCONY_U1;
        for (int u = Math.min(near, far); u <= Math.max(near, far); u++) {
            for (int v = BALCONY_V0; v <= BALCONY_V1; v++) {
                boolean edge = Math.abs(u) == BALCONY_U1 || v == BALCONY_V0 || v == BALCONY_V1;
                // (the end of the stage, where one climbs up from the thigh, is all grip: one may hang from it)
                s.set(u, FLOOR, v, Math.abs(u) == BALCONY_U1 && Math.abs(v - DOOR_V) <= 1 ? ColossusMaterial.GRIP
                        : edge ? ColossusMaterial.CHISELED_BRICKS : ColossusMaterial.STONE_BRICKS);
                if (Math.abs(u) <= BALCONY_U0 + 2) {
                    // a mass under its root, on the flank
                    for (int y = FLOOR - 1; y >= FLOOR - 7; y--) {
                        s.fill(u, y, v, ColossusMaterial.TUFF_BRICKS);
                    }
                }
                // the rail along both sides, and across the end except for a gap where one steps off toward the thigh
                boolean end = Math.abs(u) == BALCONY_U1 && Math.abs(v - DOOR_V) > 1;
                if (v == BALCONY_V0 || v == BALCONY_V1 || end) {
                    s.set(u, FLOOR + 1, v, ColossusMaterial.WALL);
                    if (Math.abs(u) == BALCONY_U1 && (v == BALCONY_V0 || v == BALCONY_V1)) {
                        s.set(u, FLOOR + 2, v, ColossusMaterial.WALL);
                        s.set(u, FLOOR + 3, v, ColossusMaterial.LANTERN);
                    }
                }
            }
        }
    }

    private static void floor(ColossusShape s) {
        for (int u = -HALF_U; u <= HALF_U; u++) {
            for (int v = V0; v <= V1; v++) {
                boolean runner = v <= -48 && v >= -70;
                ColossusMaterial m = Math.abs(u) <= 3 && runner ? ColossusMaterial.RED_WOOL
                        : Math.abs(u) == 4 && runner ? ColossusMaterial.GOLD
                        : Math.floorMod(u, 8) == 0 || Math.floorMod(v, 8) == 0 ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS;
                s.set(u, FLOOR, v, m);
            }
        }
    }

    private static void walls(ColossusShape s) {
        for (int y = FLOOR + 1; y < CEIL; y++) {
            for (int v = V0; v <= V1; v++) {
                // (the doorways of the tunnels stay open)
                if (Math.abs(v - DOOR_V) <= DOOR_HALF && y <= FLOOR + 8) {
                    continue;
                }
                s.set(-HALF_U - 1, y, v, wall(y));
                s.set(HALF_U + 1, y, v, wall(y));
            }
            for (int u = -HALF_U; u <= HALF_U; u++) {
                s.set(u, y, V0 - 1, wall(y));
                s.set(u, y, V1 + 1, wall(y));
            }
        }
        // white pillars along the side walls, and their feet and capitals in gold
        for (int side = -1; side <= 1; side += 2) {
            for (int p : PILLARS) {
                if (Math.abs(p - DOOR_V) <= DOOR_HALF + 2) {
                    continue;
                }
                for (int du = 0; du <= 1; du++) {
                    for (int dv = 0; dv <= 1; dv++) {
                        for (int y = FLOOR + 1; y < CEIL; y++) {
                            s.set(side * (HALF_U - du), y, p + dv, y == FLOOR + 1 || y == CEIL - 1 ? ColossusMaterial.GOLD : ColossusMaterial.PILLAR);
                        }
                    }
                }
            }
        }
    }

    private static void ceiling(ColossusShape s) {
        box(s, -HALF_U, HALF_U, CEIL, CEIL + 1, V0, V1, ColossusMaterial.PLANKS);
        // beams across, one over each row of pillars, and chandeliers on chains between them
        for (int p : PILLARS) {
            box(s, -HALF_U, HALF_U, CEIL - 1, CEIL - 1, p, p + 1, ColossusMaterial.STRIPPED);
        }
        for (int v = V0 + 8; v <= V1 - 4; v += 12) {
            for (int u : new int[]{-6, 0, 6}) {
                for (int y = CEIL - 2; y >= CEIL - 4; y--) {
                    s.set(u, y, v, ColossusMaterial.WALL);
                }
                s.set(u, CEIL - 5, v, ColossusMaterial.LANTERN);
                s.set(u + 1, CEIL - 5, v, ColossusMaterial.GOLD);
                s.set(u - 1, CEIL - 5, v, ColossusMaterial.GOLD);
                s.set(u, CEIL - 5, v + 1, ColossusMaterial.GOLD);
                s.set(u, CEIL - 5, v - 1, ColossusMaterial.GOLD);
            }
        }
    }

    /** The galleries of the upper floor, down either side, with the stairs up to them and a room beside each door. */
    private static void gallery(ColossusShape s) {
        for (int side = -1; side <= 1; side += 2) {
            for (int u = 12; u <= HALF_U; u++) {
                for (int v = V0; v <= V1; v++) {
                    boolean hole = u <= 17 && v <= V0 + 22;
                    int uu = side * u;
                    if (hole) {
                        continue;
                    }
                    s.set(uu, MEZZ, v, u == 12 ? ColossusMaterial.QUARTZ : (u + v) % 6 == 0 ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS);
                    // light under it
                    if (u % 6 == 0 && v % 8 == 0 && u > 12) {
                        s.set(uu, MEZZ - 1, v, ColossusMaterial.LANTERN);
                    }
                }
            }
            // the rail along the gallery's edge and round the stair's well
            for (int v = V0; v <= V1; v++) {
                s.set(side * 12, MEZZ + 1, v, ColossusMaterial.WALL);
            }
            for (int v = V0; v <= V0 + 22; v++) {
                s.set(side * 18, MEZZ + 1, v, ColossusMaterial.WALL);
            }
            // the stair: a step a block high and two long, rising toward the front
            for (int i = 0; i < 11; i++) {
                for (int u = 13; u <= 16; u++) {
                    for (int y = FLOOR + 1; y <= FLOOR + 1 + i; y++) {
                        s.set(side * u, y, V0 + 1 + i * 2, ColossusMaterial.QUARTZ);
                        s.set(side * u, y, V0 + 2 + i * 2, ColossusMaterial.PLANKS);
                    }
                }
            }
            // the rooms: partitions between them, a wall on the gallery's side with a doorway, a bed and a light in each
            for (int p : PARTITIONS) {
                box(s, side * 19, side * (HALF_U - 1), MEZZ + 1, CEIL - 1, p, p, ColossusMaterial.PLANKS);
            }
            for (int r = 0; r + 1 < PARTITIONS.length; r++) {
                int v0 = PARTITIONS[r] + 1;
                int v1 = PARTITIONS[r + 1] - 1;
                int middle = (v0 + v1) / 2;
                for (int v = v0; v <= v1; v++) {
                    for (int y = MEZZ + 1; y < CEIL; y++) {
                        boolean door = Math.abs(v - middle) <= 1 && y <= MEZZ + 4;
                        if (!door) {
                            s.set(side * 19, y, v, y == MEZZ + 5 ? ColossusMaterial.QUARTZ : ColossusMaterial.PLANKS);
                        }
                    }
                }
                // a bed along the far wall, with its pillow and a table by it, and a light over the door
                box(s, side * 27, side * 30, MEZZ + 1, MEZZ + 1, middle - 1, middle + 1, ColossusMaterial.WOOL);
                box(s, side * 30, side * 30, MEZZ + 2, MEZZ + 2, middle - 1, middle + 1, ColossusMaterial.QUARTZ);
                box(s, side * 27, side * 27, MEZZ + 1, MEZZ + 1, middle - 1, middle + 1, ColossusMaterial.RED_WOOL);
                box(s, side * 29, side * 30, MEZZ + 1, MEZZ + 2, middle + 3, middle + 3, ColossusMaterial.PLANKS);
                s.set(side * 30, MEZZ + 3, middle + 3, ColossusMaterial.LANTERN);
                s.set(side * 20, MEZZ + 5, middle, ColossusMaterial.LANTERN);
                box(s, side * 22, side * 24, MEZZ, MEZZ, middle - 2, middle + 2, ColossusMaterial.RED_WOOL);
            }
        }
    }

    /** The lobby: a long desk with shelves behind it, couches and low tables in the quiet middle, lights over it all. */
    private static void lobby(ColossusShape s) {
        // the reception desk and the shelves behind it
        int d = -46;
        // (a counter a block high: whoever stands behind it is seen over it)
        box(s, -9, 9, FLOOR + 1, FLOOR + 1, d, d, ColossusMaterial.QUARTZ);
        box(s, -10, -10, FLOOR + 1, FLOOR + 3, d, d + 6, ColossusMaterial.GOLD);
        box(s, 10, 10, FLOOR + 1, FLOOR + 3, d, d + 6, ColossusMaterial.GOLD);
        box(s, -9, 9, FLOOR + 1, FLOOR + 6, d + 6, d + 7, ColossusMaterial.BOOKS);
        box(s, -9, 9, FLOOR + 1, FLOOR + 1, d - 1, d - 1, ColossusMaterial.PLANKS);
        for (int u : new int[]{-9, 0, 9}) {
            s.set(u, FLOOR + 7, d + 7, ColossusMaterial.LANTERN);
        }
        // couches and low tables along the middle, shelves of books against the end wall
        for (int side = -1; side <= 1; side += 2) {
            box(s, side * 29, side * 30, FLOOR + 1, FLOOR + 1, -34, -24, ColossusMaterial.RED_WOOL);
            box(s, side * 30, side * 30, FLOOR + 2, FLOOR + 2, -34, -24, ColossusMaterial.RED_WOOL);
            box(s, side * 24, side * 25, FLOOR + 1, FLOOR + 1, -32, -26, ColossusMaterial.PLANKS);
            box(s, side * 24, side * 25, FLOOR + 2, FLOOR + 2, -32, -26, ColossusMaterial.QUARTZ);
            box(s, side * 21, side * 23, FLOOR, FLOOR, -32, -26, ColossusMaterial.WOOL);
            box(s, side * 20, side * 30, FLOOR + 1, FLOOR + 6, V0, V0 + 1, ColossusMaterial.BOOKS);
        }
        box(s, -2, 2, FLOOR, FLOOR, -36, -30, ColossusMaterial.WOOL);
        // the lights of the lower floor, under the galleries
        for (int side = -1; side <= 1; side += 2) {
            for (int v = V0 + 4; v <= V1 - 3; v += 8) {
                for (int u = 18; u <= 28; u += 10) {
                    s.set(side * u, MEZZ - 1, v, ColossusMaterial.LANTERN);
                }
            }
        }
    }

    /** The restaurant at the front: four counters under the gallery's edge, each with its keeper, and tables between. */
    private static void restaurant(ColossusShape s) {
        int[] counters = {-24, -8, 8, 24};
        for (int c : counters) {
            box(s, c - 4, c + 4, FLOOR + 1, FLOOR + 1, 12, 12, ColossusMaterial.QUARTZ);
            box(s, c - 4, c + 4, FLOOR + 1, FLOOR + 1, 11, 11, ColossusMaterial.PLANKS);
            // the cupboard behind, and a light over it
            box(s, c - 4, c + 4, FLOOR + 1, FLOOR + 7, V1 - 1, V1, ColossusMaterial.BOOKS);
            box(s, c - 4, c + 4, FLOOR + 8, FLOOR + 8, V1 - 1, V1, ColossusMaterial.GOLD);
            s.set(c, FLOOR + 9, 11, ColossusMaterial.LANTERN);
        }
        // tables to sit at, and a seat to each side
        for (int u : new int[]{-20, -6, 6, 20}) {
            for (int v : new int[]{-2, 5}) {
                box(s, u - 1, u + 1, FLOOR + 1, FLOOR + 1, v - 1, v + 1, ColossusMaterial.PLANKS);
                s.set(u, FLOOR + 2, v, ColossusMaterial.LANTERN);
                s.set(u - 3, FLOOR + 1, v, ColossusMaterial.RED_WOOL);
                s.set(u + 3, FLOOR + 1, v, ColossusMaterial.RED_WOOL);
            }
        }
    }
}
