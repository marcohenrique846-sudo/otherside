package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.78.0 (1.79.0: three times the size): the colossus's trunk and the island it carries on its back, as one grid of cells in
 * its own frame ({@link ColossusWalk}: x to a side, y up from the ground it walks on, z forward). A shell of carved stone
 * plates with glowing runes in their joints, a ragged belly hung with spikes of rock, and over it a plateau with an old
 * twisted tree, woods, paths, a watchtower with a stair, a colonnaded temple, a great arch, ruined houses, a bridge over a
 * cleft, obelisks and boulders.
 */
public final class ColossusIsland {

    /** The height of the island's ground (before its hills). */
    public static final int SHELF = 132;
    private static final double MIDDLE_V = -32.0D;
    private static final double HALF_U = 74.0D;
    private static final double HALF_V = 104.0D;

    /** Where the great tree stands, and the tall tower, the temple, the arch and the little tower (u, v). */
    public static final int[] TREE = {10, -52};
    public static final int[] TOWER = {40, 6};
    public static final int[] TEMPLE = {-28, -94};
    public static final int[] ARCH = {-36, -10};
    public static final int[] WATCH = {-22, 44};
    private static final int[][] HOUSES = {{30, -96}, {-48, 20}, {48, -42}};
    private static final int CLEFT = 24;

    private static ColossusShape shape;
    private static int[] top;

    private ColossusIsland() {
    }

    /** The grid (made once, the first time it is asked for). */
    public static synchronized ColossusShape shape() {
        if (shape == null) {
            ColossusShape made = new ColossusShape(-108, 34, -170, 108, 262, 104);
            RandomSource r = RandomSource.create(179_000L);
            hull(made, r);
            plateau(made);
            structures(made, r);
            woods(made, r);
            greenery(made, r);
            ColossusHotel.build(made);
            int[] tops = new int[(made.maxX - made.minX + 1) * (made.maxZ - made.minZ + 1)];
            for (int u = made.minX; u <= made.maxX; u++) {
                for (int v = made.minZ; v <= made.maxZ; v++) {
                    int t = 0;
                    for (int y = made.maxY; y >= made.minY; y--) {
                        if (made.solid(u, y, v)) {
                            t = y + 1;
                            break;
                        }
                    }
                    tops[(u - made.minX) * (made.maxZ - made.minZ + 1) + v - made.minZ] = t;
                }
            }
            top = tops;
            shape = made;
        }
        return shape;
    }

    public static boolean solid(int u, int y, int v) {
        return shape().solid(u, y, v);
    }

    /** One above the highest cell one can stand on in the column of the cell ({@code u}, {@code v}); 0 if there is none. */
    public static int top(int u, int v) {
        ColossusShape s = shape();
        return u < s.minX || u > s.maxX || v < s.minZ || v > s.maxZ ? 0 : top[(u - s.minX) * (s.maxZ - s.minZ + 1) + v - s.minZ];
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The trunk: shell, belly, shoulders and haunches
    // ---------------------------------------------------------------------------------------------------------------------

    private static void hull(ColossusShape s, RandomSource r) {
        ColossusMaterial skin = ColossusMaterial.SKIN;
        ColossusSculpt.ellipsoid(s, 0.0D, 88.0D, -21.0D, 62.0D, 38.0D, 108.0D, 0.06D, skin, 1);
        ColossusSculpt.ellipsoid(s, 0.0D, 70.0D, -18.0D, 46.0D, 21.0D, 84.0D, 0.14D, skin, 2);
        // the great shell, its lip standing out all round
        ColossusSculpt.ellipsoid(s, 0.0D, 99.0D, -26.0D, 80.0D, 19.0D, 118.0D, 0.07D, skin, 3);
        for (int i = 0; i < 30; i++) {
            double a = i * Math.PI * 2.0D / 30.0D;
            ColossusSculpt.ellipsoid(s, Math.cos(a) * 78.0D, 96.0D + (i % 2) * 2.0D, -26.0D + Math.sin(a) * 115.0D, 11.0D, 9.0D,
                    12.0D, 0.25D, skin, 4);
            // a blunt horn of rock out of every other plate of the lip
            if (i % 2 == 0) {
                Vec3 from = new Vec3(Math.cos(a) * 82.0D, 95.0D, -26.0D + Math.sin(a) * 119.0D);
                Vec3 to = new Vec3(Math.cos(a) * (95.0D + r.nextDouble() * 8.0D), 86.0D - r.nextDouble() * 8.0D,
                        -26.0D + Math.sin(a) * (132.0D + r.nextDouble() * 8.0D));
                ColossusSculpt.limb(s, from, to, 6.0D, 1.2D, 0.2D, skin, 5);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            ColossusSculpt.ellipsoid(s, side * 52.0D, 82.0D, 52.0D, 24.0D, 28.0D, 28.0D, 0.18D, skin, 6);
            ColossusSculpt.ellipsoid(s, side * 52.0D, 80.0D, -62.0D, 23.0D, 27.0D, 30.0D, 0.18D, skin, 7);
            ColossusSculpt.ellipsoid(s, side * 44.0D, 68.0D, -4.0D, 17.0D, 17.0D, 36.0D, 0.25D, skin, 8);
        }
        ColossusSculpt.ellipsoid(s, 0.0D, 78.0D, 64.0D, 33.0D, 28.0D, 30.0D, 0.14D, skin, 9);
        ColossusSculpt.ellipsoid(s, 0.0D, 88.0D, -116.0D, 28.0D, 22.0D, 27.0D, 0.14D, skin, 10);
        // spikes of rock hanging under the belly
        for (int i = 0; i < 90; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double out = Math.sqrt(r.nextDouble());
            double u = Math.cos(a) * out * 40.0D;
            double v = -18.0D + Math.sin(a) * out * 76.0D;
            int y = 40;
            while (y < 80 && !s.filled(Mth.floor(u), y, Mth.floor(v))) {
                y++;
            }
            if (y < 80) {
                double length = 4.0D + r.nextDouble() * 11.0D;
                ColossusSculpt.limb(s, new Vec3(u, y + 2.0D, v),
                        new Vec3(u + r.nextDouble() * 4.0D - 2.0D, Math.max(36.0D, y - length), v + r.nextDouble() * 4.0D - 2.0D),
                        2.2D + r.nextDouble() * 2.4D, 0.4D, 0.2D, skin, 11);
            }
        }
        ColossusSculpt.plates(s, skin, 11.0D, 0.6D, 0.36D, 12);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The plateau on its back
    // ---------------------------------------------------------------------------------------------------------------------

    /** How far in from the plateau's ragged edge the column is (0 at the edge, 1 in the middle; negative outside). */
    private static double inside(int u, int v) {
        double du = (u + 0.5D) / HALF_U;
        double dv = (v + 0.5D - MIDDLE_V) / HALF_V;
        double d = Math.sqrt(du * du + dv * dv);
        double ragged = (ColossusSculpt.smooth(u, 0, v, 15.0D, 20) - 0.5D) * 0.24D
                + (ColossusSculpt.smooth(u, 0, v, 6.0D, 21) - 0.5D) * 0.09D;
        return 1.0D - d - ragged;
    }

    /** The height of the plateau's ground cell in the column. */
    private static int ground(int u, int v) {
        double hills = ColossusSculpt.smooth(u, 0, v, 30.0D, 22) * 7.0D + ColossusSculpt.smooth(u, 0, v, 13.0D, 23) * 3.0D - 5.0D;
        double mound = Math.max(0.0D, 1.0D - Math.hypot(u - TREE[0], v - TREE[1]) / 36.0D) * 8.0D;
        double rise = Mth.clamp((v - 36.0D) / 24.0D, 0.0D, 1.0D) * 6.0D;
        double h = SHELF + hills + mound + rise;
        // flat where something is built
        h = level(h, u, v, TOWER, 14.0D, SHELF + 1);
        h = level(h, u, v, TEMPLE, 27.0D, SHELF);
        h = level(h, u, v, ARCH, 17.0D, SHELF);
        h = level(h, u, v, WATCH, 9.0D, SHELF + 4);
        for (int[] house : HOUSES) {
            h = level(h, u, v, house, 11.0D, SHELF);
        }
        // the edge slopes down in terraces onto the shell
        double edge = Mth.clamp(1.0D - inside(u, v) / 0.16D, 0.0D, 1.0D);
        h -= Math.floor(edge * edge * 5.0D) * 2.4D;
        return (int) Math.round(h);
    }

    private static double level(double h, int u, int v, int[] at, double radius, double to) {
        double k = Mth.clamp((Math.hypot(u - at[0], v - at[1]) - radius) / 7.0D, 0.0D, 1.0D);
        return Mth.lerp(k, to, h);
    }

    /** How deep the cleft that crosses the front of the island is in the column (0: none). */
    private static int cleft(int u, int v) {
        double at = CLEFT + Math.sin(u * 0.07D) * 7.0D;
        double off = Math.abs(v - at) - 3.5D - (ColossusSculpt.smooth(u, 0, v, 5.0D, 24) - 0.5D) * 3.0D;
        return off >= 0.0D || u > 22 ? 0 : (int) Math.round(Math.min(1.0D, -off / 2.5D) * 11.0D * Mth.clamp((22 - u) / 14.0D, 0.0D, 1.0D));
    }

    private static final int[][][] PATHS = {{{-36, -10}, {-14, -28}, {2, -40}}, {{-36, -10}, {-34, -50}, {-30, -74}},
            {{-36, -10}, {-14, 10}, {-4, 38}, {-22, 44}}, {{-14, -28}, {14, -10}, {40, -6}}, {{2, -40}, {32, -44}, {48, -42}},
            {{-30, -74}, {4, -84}, {30, -96}}, {{-36, -10}, {-48, 14}}};

    private static boolean path(int u, int v) {
        for (int[][] run : PATHS) {
            for (int i = 0; i < run.length - 1; i++) {
                double ax = run[i][0];
                double az = run[i][1];
                double bx = run[i + 1][0] - ax;
                double bz = run[i + 1][1] - az;
                double k = Mth.clamp(((u - ax) * bx + (v - az) * bz) / (bx * bx + bz * bz), 0.0D, 1.0D);
                if (Math.hypot(u - ax - bx * k, v - az - bz * k) < 1.7D + ColossusSculpt.noise(u, 0, v, 25) * 0.9D) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void plateau(ColossusShape s) {
        for (int u = s.minX; u <= s.maxX; u++) {
            for (int v = s.minZ; v <= s.maxZ; v++) {
                double in = inside(u, v);
                if (in <= 0.0D) {
                    continue;
                }
                int high = ground(u, v) - cleft(u, v);
                // down to the shell under it, or as a shelf of rock standing out over its flank
                int shell = high - 1;
                while (shell > high - 44 && !s.filled(u, shell, v)) {
                    shell--;
                }
                int low = s.filled(u, shell, v) && shell > high - 44 ? shell - 1
                        : high - 5 - (int) (in * 14.0D + ColossusSculpt.smooth(u, 0, v, 5.0D, 26) * 5.0D);
                // clear what of the shell stood above the ground
                for (int y = high + 1; y <= SHELF + 20; y++) {
                    s.set(u, y, v, null);
                }
                for (int y = high; y >= low; y--) {
                    int down = high - y;
                    double pick = ColossusSculpt.noise(u, y, v, 27);
                    ColossusMaterial m;
                    if (down == 0) {
                        double patch = ColossusSculpt.smooth(u, 0, v, 9.0D, 28);
                        if (cleft(u, v) > 2) {
                            m = pick < 0.5D ? ColossusMaterial.GRAVEL : ColossusMaterial.MOSSY_COBBLE;
                        } else if (path(u, v)) {
                            m = pick < 0.45D ? ColossusMaterial.GRAVEL : pick < 0.75D ? ColossusMaterial.POLISHED_ANDESITE
                                    : ColossusMaterial.COBBLE;
                        } else if (in < 0.1D) {
                            m = pick < 0.35D ? ColossusMaterial.MOSSY_COBBLE : pick < 0.6D ? ColossusMaterial.ANDESITE
                                    : ColossusMaterial.MOSS;
                        } else {
                            m = patch > 0.7D ? ColossusMaterial.MOSS : patch < 0.22D ? ColossusMaterial.COARSE_DIRT : ColossusMaterial.GRASS;
                        }
                    } else if (down <= 3 && in > 0.1D && cleft(u, v) == 0) {
                        m = pick < 0.22D ? ColossusMaterial.ROOTED_DIRT : ColossusMaterial.DIRT;
                    } else {
                        // beds of rock, waving
                        double bed = y * 0.34D + ColossusSculpt.smooth(u, y, v, 11.0D, 29) * 3.0D;
                        m = switch (Math.floorMod((int) bed, 6)) {
                            case 0 -> ColossusMaterial.ANDESITE;
                            case 1, 4 -> ColossusMaterial.STONE;
                            case 2 -> ColossusMaterial.TUFF;
                            case 3 -> pick < 0.5D ? ColossusMaterial.COBBLE : ColossusMaterial.MOSSY_COBBLE;
                            default -> ColossusMaterial.DEEPSLATE;
                        };
                    }
                    s.set(u, y, v, m);
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // What is built on it
    // ---------------------------------------------------------------------------------------------------------------------

    private static ColossusMaterial brick(int u, int y, int v) {
        double pick = ColossusSculpt.noise(u, y, v, 30);
        double damp = ColossusSculpt.smooth(u, y, v, 6.0D, 31);
        return damp > 0.68D || pick > 0.94D ? ColossusMaterial.MOSSY_BRICKS : pick < 0.14D ? ColossusMaterial.CRACKED_BRICKS
                : pick < 0.2D ? ColossusMaterial.ANDESITE : ColossusMaterial.STONE_BRICKS;
    }

    private static void structures(ColossusShape s, RandomSource r) {
        tower(s, TOWER[0], TOWER[1], 11, 48);
        tower(s, WATCH[0], WATCH[1], 6, 22);
        temple(s, TEMPLE[0], TEMPLE[1]);
        arch(s, ARCH[0], ARCH[1]);
        for (int[] house : HOUSES) {
            house(s, r, house[0], house[1]);
        }
        bridge(s, -4, (int) Math.round(CLEFT + Math.sin(-4 * 0.07D) * 7.0D));
        bridge(s, -42, (int) Math.round(CLEFT + Math.sin(-42 * 0.07D) * 7.0D));
        for (int[] c : new int[][]{{-34, -26, 11}, {-36, -38, 7}, {-33, -62, 13}, {-22, -66, 5}, {-48, -6, 9}, {-24, -4, 4},
                {22, -72, 8}, {44, -66, 6}, {20, 36, 10}, {32, 34, 5}}) {
            column(s, c[0], c[1], c[2]);
        }
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2.0D * i / 5.0D + 0.5D;
            obelisk(s, TREE[0] + (int) Math.round(Math.cos(a) * 25.0D), TREE[1] + (int) Math.round(Math.sin(a) * 25.0D), 11 + i % 3 * 3);
        }
        // boulders heaped over the shoulders, behind the head, and scattered about
        int[][] rocks = {{-44, 52, 12}, {-26, 62, 14}, {-4, 66, 11}, {20, 62, 15}, {42, 50, 11}, {-56, 32, 8}, {56, 30, 9},
                {2, 54, 8}, {32, 44, 9}, {-40, 38, 7}};
        for (int[] rock : rocks) {
            ColossusSculpt.boulder(s, r, rock[0], ground(rock[0], rock[1]) + 2 + r.nextInt(4), rock[1], rock[2], true);
        }
        for (int i = 0; i < 70; i++) {
            int u = r.nextInt(150) - 75;
            int v = r.nextInt(210) - 136;
            if (inside(u, v) > 0.08D && free(u, v, 8)) {
                ColossusSculpt.boulder(s, r, u, ground(u, v) - cleft(u, v) + 0.5D, v, 1.5D + r.nextDouble() * 2.5D, true);
            }
        }
    }

    /** Whether nothing was built within {@code near} of the column. */
    private static boolean free(int u, int v, int near) {
        if (path(u, v) || Math.hypot(u - TREE[0], v - TREE[1]) < 14 + near || Math.hypot(u - TOWER[0], v - TOWER[1]) < 13 + near
                || Math.hypot(u - TEMPLE[0], v - TEMPLE[1]) < 26 + near || Math.hypot(u - ARCH[0], v - ARCH[1]) < 15 + near
                || Math.hypot(u - WATCH[0], v - WATCH[1]) < 8 + near) {
            return false;
        }
        for (int[] house : HOUSES) {
            if (Math.hypot(u - house[0], v - house[1]) < 9 + near) {
                return false;
            }
        }
        return true;
    }

    /** A round tower: a doorway, tiers of windows, floors, a stair winding up inside, a parapet broken on one side. */
    private static void tower(ColossusShape s, int cu, int cv, int radius, int height) {
        int base = ground(cu, cv);
        for (int u = cu - radius - 2; u <= cu + radius + 2; u++) {
            for (int v = cv - radius - 2; v <= cv + radius + 2; v++) {
                double d = Math.hypot(u - cu, v - cv);
                double a = Math.atan2(v - cv, u - cu);
                if (d <= radius + 1.4D) {
                    for (int y = base - 4; y <= base; y++) {
                        s.set(u, y, v, brick(u, y, v));
                    }
                }
                if (d > radius + 1.4D) {
                    continue;
                }
                int broken = (int) (Math.max(0.0D, Math.cos(a - 0.8D)) * height * 0.28D + ColossusSculpt.noise(u, 1, v, 32) * 3.0D);
                for (int y = base + 1; y <= base + height + 3; y++) {
                    int up = y - base;
                    boolean wall = d <= radius + 0.2D && d > radius - 2.0D;
                    boolean band = up % 12 == 0 && d <= radius + 1.4D && d > radius - 2.0D;
                    boolean door = v < cv - radius + 3 && Math.abs(u - cu) <= 2 && up <= 5;
                    boolean window = up % 12 >= 5 && up % 12 <= 7 && Math.floorMod((int) Math.round(a / (Math.PI / 4.0D) * 5.0D), 5) == 0;
                    boolean merlon = up > height && wall && Math.floorMod((int) Math.round(a * radius / 2.0D), 2) == 0;
                    ColossusMaterial m = null;
                    if (up <= height - broken) {
                        m = (wall || band) && !door && !window ? up % 12 == 0 ? ColossusMaterial.CHISELED_BRICKS : brick(u, y, v) : null;
                    } else if (merlon && broken < 2) {
                        m = brick(u, y, v);
                    }
                    s.set(u, y, v, m);
                }
                // a buttress at each quarter
                if (d > radius && Math.abs(Math.sin(2.0D * a)) < 0.22D && Math.abs(u - cu) > 3) {
                    for (int y = base + 1; y <= base + height / 3; y++) {
                        s.set(u, y, v, brick(u, y, v));
                    }
                }
            }
        }
        // the stair: a step up for every couple of cells round the inside
        double step = 2.2D / (radius - 3.5D);
        for (int h = 1; h < height - 8; h++) {
            for (double k = 0.0D; k <= 1.0D; k += 0.2D) {
                double a = -Math.PI / 4.0D + (h + k) * step;
                for (double d = radius - 5.0D; d <= radius - 1.6D; d += 0.5D) {
                    int u = Mth.floor(cu + 0.5D + Math.cos(a) * d);
                    int v = Mth.floor(cv + 0.5D + Math.sin(a) * d);
                    s.set(u, base + h, v, ColossusMaterial.PLANKS);
                }
            }
        }
        s.set(cu, base + 1, cv, ColossusMaterial.WALL);
        s.set(cu, base + 2, cv, ColossusMaterial.LANTERN);
    }

    /** A temple: three broad steps, two rings of columns under a beam, and half a dome fallen in. */
    private static void temple(ColossusShape s, int cu, int cv) {
        int base = ground(cu, cv);
        for (int step = 0; step < 3; step++) {
            int r = 24 - step * 3;
            for (int u = cu - r; u <= cu + r; u++) {
                for (int v = cv - r; v <= cv + r; v++) {
                    double d = Math.max(Math.abs(u - cu), Math.abs(v - cv)) * 0.45D + Math.hypot(u - cu, v - cv) * 0.55D;
                    if (d <= r && inside(u, v) > 0.0D) {
                        for (int y = base - 4; y <= base + step + 1; y++) {
                            s.set(u, y, v, y == base + step + 1 ? (d > r - 1.6D ? ColossusMaterial.CHISELED_TUFF
                                    : ColossusMaterial.POLISHED_ANDESITE) : brick(u, y, v));
                        }
                        for (int y = base + step + 2; y <= base + 34; y++) {
                            s.set(u, y, v, null);
                        }
                    }
                }
            }
        }
        int floor = base + 3;
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2.0D * (i + 0.5D) / 14.0D;
            int u = cu + (int) Math.round(Math.cos(a) * 15.0D);
            int v = cv + (int) Math.round(Math.sin(a) * 15.0D);
            int tall = i == 3 || i == 9 ? 6 + i % 3 : 14;
            pillar(s, u, floor, v, tall);
        }
        for (int u = cu - 18; u <= cu + 18; u++) {
            for (int v = cv - 18; v <= cv + 18; v++) {
                double d = Math.hypot(u - cu, v - cv);
                double a = Math.atan2(v - cv, u - cu);
                boolean fallen = a > 0.2D && a < 2.1D;
                if (d <= 17.0D && d > 12.5D && !(a > 0.7D && a < 1.5D)) {
                    s.set(u, floor + 15, v, brick(u, floor + 15, v));
                    if (d > 15.6D) {
                        s.set(u, floor + 16, v, ColossusMaterial.CHISELED_BRICKS);
                    }
                }
                for (int y = 16; y <= 26; y++) {
                    double up = (y - 16) / 10.0D;
                    double r = 13.5D * Math.sqrt(Math.max(0.0D, 1.0D - up * up));
                    if (d <= r && d > r - 2.0D && !(fallen && y > 18) && d > 3.0D) {
                        s.set(u, floor + y, v, up > 0.75D ? ColossusMaterial.DEEP_TILES : brick(u, floor + y, v));
                    }
                }
            }
        }
        // the altar and its light
        for (int u = cu - 3; u <= cu + 3; u++) {
            for (int v = cv - 3; v <= cv + 3; v++) {
                s.set(u, floor + 1, v, ColossusMaterial.CHISELED_TUFF);
                if (Math.abs(u - cu) <= 1 && Math.abs(v - cv) <= 1) {
                    s.set(u, floor + 2, v, ColossusMaterial.POLISHED_TUFF);
                }
            }
        }
        s.set(cu, floor + 3, cv, ColossusMaterial.RUNE);
        s.set(cu, floor + 4, cv, ColossusMaterial.LANTERN);
    }

    /** A column with its base and capital. */
    private static void pillar(ColossusShape s, int u, int floor, int v, int tall) {
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                s.set(u + du, floor + 1, v + dv, ColossusMaterial.CHISELED_BRICKS);
                if (tall >= 14) {
                    s.set(u + du, floor + tall, v + dv, ColossusMaterial.CHISELED_BRICKS);
                }
            }
        }
        for (int y = 2; y < tall; y++) {
            for (int du = 0; du <= 0; du++) {
                s.set(u, floor + y, v, brick(u, floor + y, v));
                s.set(u + 1, floor + y, v, y % 5 == 0 ? ColossusMaterial.CHISELED_BRICKS : ColossusMaterial.WALL);
                s.set(u - 1, floor + y, v, y % 5 == 0 ? ColossusMaterial.CHISELED_BRICKS : ColossusMaterial.WALL);
                s.set(u, floor + y, v + 1, y % 5 == 0 ? ColossusMaterial.CHISELED_BRICKS : ColossusMaterial.WALL);
                s.set(u, floor + y, v - 1, y % 5 == 0 ? ColossusMaterial.CHISELED_BRICKS : ColossusMaterial.WALL);
            }
        }
    }

    /** The great gateway: two thick piers, a round arch between them and what is left of the wall above. */
    private static void arch(ColossusShape s, int cu, int cv) {
        int base = ground(cu, cv);
        for (int u = cu - 15; u <= cu + 15; u++) {
            for (int v = cv - 3; v <= cv + 3; v++) {
                int du = Math.abs(u - cu);
                int crown = 28 - (int) (ColossusSculpt.smooth(u, 0, 0, 4.0D, 33) * 7.0D) - (u > cu + 6 ? 6 : 0);
                for (int y = base - 3; y <= base + crown; y++) {
                    int up = y - base;
                    boolean pier = du >= 9 && du <= 15;
                    boolean above = up >= 13 && Math.hypot(du, up - 13) > 9.2D && du < 9 && up <= crown - 3;
                    boolean thin = Math.abs(v - cv) <= (pier ? 3 : 2);
                    boolean niche = pier && du >= 11 && du <= 13 && up >= 5 && up <= 10 && Math.abs(v - cv) == 3;
                    if ((up <= 0 && du <= 15) || (pier || above) && thin && !niche) {
                        boolean trim = up == 13 || up == crown - 3 || pier && up == 2;
                        s.set(u, y, v, trim ? ColossusMaterial.CHISELED_BRICKS : brick(u, y, v));
                    } else if (niche && up == 5) {
                        s.set(u, y, v, ColossusMaterial.RUNE);
                    } else if (up > 0 && !pier) {
                        s.set(u, y, v, null);
                    }
                }
            }
        }
    }

    /** A house fallen to ruin: walls of stone and timber with windows, a doorway and part of its roof. */
    private static void house(ColossusShape s, RandomSource r, int cu, int cv) {
        int base = ground(cu, cv);
        int wu = 7 + r.nextInt(2);
        int wv = 5 + r.nextInt(2);
        for (int u = cu - wu - 1; u <= cu + wu + 1; u++) {
            for (int v = cv - wv - 1; v <= cv + wv + 1; v++) {
                if (inside(u, v) <= 0.0D) {
                    continue;
                }
                int du = Math.abs(u - cu);
                int dv = Math.abs(v - cv);
                if (du > wu || dv > wv) {
                    continue;
                }
                for (int y = base - 3; y <= base; y++) {
                    s.set(u, y, v, y == base && du < wu && dv < wv ? ColossusMaterial.SPRUCE_PLANKS : brick(u, y, v));
                }
                for (int y = base + 1; y <= base + 14; y++) {
                    s.set(u, y, v, null);
                }
                boolean wall = du == wu || dv == wv;
                if (wall) {
                    boolean corner = du == wu && dv == wv;
                    int tall = corner ? 9 : 3 + (int) (ColossusSculpt.smooth(u, 2, v, 4.0D, 34) * 8.0D);
                    boolean door = v - cv == -wv && du <= 1;
                    boolean window = !corner && (du % 4 == 2 && dv == wv || dv % 4 == 0 && du == wu);
                    for (int y = 1; y <= tall; y++) {
                        if (door && y <= 4 || window && (y == 3 || y == 4)) {
                            continue;
                        }
                        s.set(u, base + y, v, corner ? ColossusMaterial.SPRUCE_LOG : y <= 2 ? ColossusMaterial.MOSSY_COBBLE : brick(u, base + y, v));
                    }
                }
                // one slope of the roof still up
                if (u < cu + 1) {
                    int roof = 7 + (wv - dv);
                    if (ColossusSculpt.noise(u, 3, v, 35) > 0.12D) {
                        s.fill(u, base + roof, v, ColossusMaterial.PLANKS);
                    }
                }
            }
        }
        s.set(cu - wu + 2, base + 1, cv + wv - 2, ColossusMaterial.LANTERN);
    }

    /** An arched bridge of stone over the cleft, running forward. */
    private static void bridge(ColossusShape s, int cu, int cv) {
        int a = ground(cu, cv - 9);
        int b = ground(cu, cv + 9);
        for (int v = cv - 9; v <= cv + 9; v++) {
            double k = (v - cv + 9) / 18.0D;
            int deck = (int) Math.round(Mth.lerp(k, a, b) + Math.sin(Math.PI * k) * 1.4D);
            for (int u = cu - 3; u <= cu + 3; u++) {
                for (int y = deck + 1; y <= deck + 5; y++) {
                    s.set(u, y, v, null);
                }
                s.set(u, deck, v, Math.abs(u - cu) == 3 ? ColossusMaterial.CHISELED_BRICKS : brick(u, deck, v));
                s.set(u, deck - 1, v, brick(u, deck - 1, v));
                int under = deck - 2 - (int) (Math.abs(k - 0.5D) * 12.0D);
                for (int y = deck - 2; y >= under; y--) {
                    s.set(u, y, v, brick(u, y, v));
                }
            }
            for (int side = -3; side <= 3; side += 6) {
                s.set(cu + side, deck + 1, v, ColossusMaterial.WALL);
                if ((v - cv) % 9 == 0) {
                    s.set(cu + side, deck + 2, v, ColossusMaterial.LANTERN);
                }
            }
        }
    }

    private static void column(ColossusShape s, int u, int v, int height) {
        if (inside(u, v) <= 0.05D) {
            return;
        }
        int base = ground(u, v);
        for (int y = base - 1; y <= base + height; y++) {
            s.set(u, y, v, y == base + height ? ColossusMaterial.CHISELED_BRICKS : brick(u, y, v));
            s.set(u + 1, y, v, y < base + height - 2 ? brick(u + 1, y, v) : null);
            if (y <= base + 1) {
                s.set(u - 1, y, v, ColossusMaterial.CHISELED_BRICKS);
                s.set(u, y, v + 1, ColossusMaterial.CHISELED_BRICKS);
            }
        }
    }

    private static void obelisk(ColossusShape s, int u, int v, int height) {
        if (inside(u, v) <= 0.05D) {
            return;
        }
        int base = ground(u, v);
        for (int y = -1; y <= height; y++) {
            int half = y < 2 ? 2 : y < height - 3 ? 1 : 0;
            for (int du = -half; du <= half; du++) {
                for (int dv = -half; dv <= half; dv++) {
                    boolean corner = half == 1 && du != 0 && dv != 0;
                    if (!corner) {
                        boolean rune = half == 1 && y % 3 == 0 && y > 2;
                        s.set(u + du, base + y, v + dv, rune ? ColossusMaterial.RUNE : ColossusMaterial.POLISHED_TUFF);
                    }
                }
            }
        }
        s.set(u, base + height + 1, v, ColossusMaterial.LANTERN);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // What grows on it
    // ---------------------------------------------------------------------------------------------------------------------

    private static void leaves(ColossusShape s, RandomSource r, double cu, double cy, double cv, double radius, double tall,
                               ColossusMaterial material) {
        for (int u = Mth.floor(cu - radius) - 1; u <= Mth.floor(cu + radius) + 1; u++) {
            for (int y = Mth.floor(cy - tall) - 1; y <= Mth.floor(cy + tall) + 1; y++) {
                for (int v = Mth.floor(cv - radius) - 1; v <= Mth.floor(cv + radius) + 1; v++) {
                    double du = (u + 0.5D - cu) / radius;
                    double dy = (y + 0.5D - cy) / tall;
                    double dv = (v + 0.5D - cv) / radius;
                    double limit = 1.0D + (ColossusSculpt.smooth(u, y, v, 4.0D, 36) - 0.5D) * 0.7D;
                    double d = du * du + dy * dy + dv * dv;
                    if (d <= limit && (d < limit * 0.7D || r.nextFloat() < 0.7F)) {
                        s.fill(u, y, v, material);
                    }
                }
            }
        }
    }

    /** The old twisted tree: a leaning trunk, great roots over the ground, crooked boughs and wide crowns. */
    private static void greatTree(ColossusShape s, RandomSource r, int cu, int cv) {
        int base = ground(cu, cv);
        ColossusMaterial wood = ColossusMaterial.DARK_WOOD;
        Vec3 foot = new Vec3(cu + 0.5D, base - 1.0D, cv + 0.5D);
        Vec3 bend = foot.add(7.0D, 23.0D, -3.0D);
        Vec3 neck = foot.add(-3.0D, 43.0D, 4.0D);
        Vec3 crown = foot.add(3.0D, 58.0D, -1.0D);
        ColossusSculpt.limb(s, foot, bend, 8.0D, 5.5D, 0.2D, wood, 37);
        ColossusSculpt.limb(s, bend, neck, 5.5D, 4.0D, 0.2D, wood, 37);
        ColossusSculpt.limb(s, neck, crown, 4.0D, 1.6D, 0.2D, wood, 37);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2.0D / 9.0D + 0.4D;
            double reach = 17.0D + r.nextDouble() * 9.0D;
            int u = cu + (int) Math.round(Math.cos(a) * reach);
            int v = cv + (int) Math.round(Math.sin(a) * reach);
            Vec3 middle = new Vec3(cu + Math.cos(a) * reach * 0.5D, ground(u, v) + 4.0D, cv + Math.sin(a) * reach * 0.5D);
            ColossusSculpt.limb(s, foot.add(0.0D, 8.0D, 0.0D), middle, 3.2D, 1.8D, 0.2D, wood, 38);
            ColossusSculpt.limb(s, middle, new Vec3(u + 0.5D, ground(u, v) - 0.5D, v + 0.5D), 1.8D, 0.5D, 0.0D, wood, 38);
        }
        Vec3[] from = {neck, neck, bend, neck, neck, bend, crown};
        Vec3[] ends = {neck.add(-26.0D, 9.0D, -5.0D), neck.add(24.0D, 6.0D, 15.0D), bend.add(20.0D, 16.0D, -22.0D),
                neck.add(-8.0D, 14.0D, 27.0D), neck.add(-12.0D, 12.0D, -24.0D), bend.add(-22.0D, 10.0D, 10.0D), crown.add(0.0D, 6.0D, 0.0D)};
        for (int i = 0; i < ends.length; i++) {
            Vec3 half = from[i].lerp(ends[i], 0.55D).add(0.0D, 3.0D, 0.0D);
            ColossusSculpt.limb(s, from[i], half, 2.8D, 1.8D, 0.2D, wood, 39);
            ColossusSculpt.limb(s, half, ends[i], 1.8D, 0.6D, 0.0D, wood, 39);
            leaves(s, r, ends[i].x, ends[i].y + 3.0D, ends[i].z, i == 6 ? 19.0D : 13.0D, i == 6 ? 10.0D : 7.0D, ColossusMaterial.OAK_LEAVES);
            leaves(s, r, half.x + r.nextDouble() * 6.0D - 3.0D, half.y + 6.0D, half.z + r.nextDouble() * 6.0D - 3.0D, 6.0D, 4.0D,
                    ColossusMaterial.AZALEA_LEAVES);
        }
    }

    private static void pine(ColossusShape s, int u, int v, int height) {
        int base = ground(u, v) - cleft(u, v);
        if (!s.solid(u, base, v) || s.solid(u, base + 1, v)) {
            return;
        }
        for (int y = 1; y < height; y++) {
            s.set(u, base + y, v, ColossusMaterial.SPRUCE_LOG);
        }
        for (int y = 3; y <= height + 1; y++) {
            int r = y > height - 1 ? 0 : Math.max(1, Math.min(5, (height - y) / 3 + (y % 3 == 0 ? 2 : y % 3 == 1 ? 1 : 0)));
            for (int du = -r; du <= r; du++) {
                for (int dv = -r; dv <= r; dv++) {
                    if (Math.abs(du) + Math.abs(dv) <= r + (r > 1 ? 1 : 0)) {
                        s.fill(u + du, base + y, v + dv, ColossusMaterial.SPRUCE_LEAVES);
                    }
                }
            }
        }
    }

    private static void woods(ColossusShape s, RandomSource r) {
        greatTree(s, r, TREE[0], TREE[1]);
        List<int[]> planted = new ArrayList<>();
        for (int tries = 0; tries < 900 && planted.size() < 66; tries++) {
            int u = r.nextInt(150) - 75;
            int v = r.nextInt(210) - 136;
            if (inside(u, v) < 0.07D || !free(u, v, 4) || cleft(u, v) > 0
                    || planted.stream().anyMatch(p -> Math.hypot(p[0] - u, p[1] - v) < 9.0D)) {
                continue;
            }
            planted.add(new int[]{u, v});
            if (r.nextFloat() < 0.74F) {
                pine(s, u, v, 11 + r.nextInt(14));
            } else {
                int base = ground(u, v);
                int tall = 7 + r.nextInt(5);
                for (int y = 1; y <= tall; y++) {
                    s.set(u, base + y, v, ColossusMaterial.OAK_LOG);
                }
                leaves(s, r, u + 0.5D, base + tall + 2.0D, v + 0.5D, 5.0D + r.nextDouble() * 2.0D, 4.0D, ColossusMaterial.OAK_LEAVES);
            }
        }
        for (int i = 0; i < 110; i++) {
            int u = r.nextInt(150) - 75;
            int v = r.nextInt(210) - 136;
            if (inside(u, v) > 0.05D && free(u, v, 1)) {
                int base = ground(u, v) - cleft(u, v);
                if (s.solid(u, base, v)) {
                    leaves(s, r, u + 0.5D, base + 1.5D, v + 0.5D, 1.4D + r.nextDouble() * 1.4D, 1.4D, ColossusMaterial.AZALEA_LEAVES);
                }
            }
        }
    }

    private static void greenery(ColossusShape s, RandomSource r) {
        for (int u = s.minX; u <= s.maxX; u++) {
            for (int v = s.minZ; v <= s.maxZ; v++) {
                // the highest open ground of grass or moss, on the plateau and on the mossy plates of the shell
                for (int y = SHELF + 24; y >= 60; y--) {
                    ColossusMaterial m = s.get(u, y, v);
                    if (m == null) {
                        continue;
                    }
                    if ((m == ColossusMaterial.GRASS || m == ColossusMaterial.MOSS) && !s.filled(u, y + 1, v)) {
                        float pick = r.nextFloat();
                        if (pick < 0.24F) {
                            s.set(u, y + 1, v, pick < 0.15F ? ColossusMaterial.SHORT_GRASS : pick < 0.215F ? ColossusMaterial.FERN
                                    : pick < 0.23F ? ColossusMaterial.BLUET : ColossusMaterial.LILY);
                        }
                    }
                    break;
                }
            }
        }
    }
}
