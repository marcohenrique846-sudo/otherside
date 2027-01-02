package com.marco.otherside.eden.garden;

import com.marco.otherside.eden.EdenTree;
import com.marco.otherside.hearth.tree.TreeSketch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.107.0: the Secret Garden, after the picture it was asked for with: an island in the clouds over the Crimson Eden's ocean. At its back
 * the ruin of a castle on a cliff; to the left of it a watchtower with an aqueduct and a hill of stepped cliffs, a willow on its top and a
 * stream down its side; in the middle a house of glass between two mazes of hedges; to the right a walled garden and two towers with a bridge;
 * and in front of that a lower terrace under a great willow, with the well out of which the vine hangs, by which one climbs up from the sea.
 * <p>x: left to right, z: back to front, y: {@link #G} is the turf of the garden. Whoever places it puts y 0 at {@link #BASE}.
 */
public final class SecretGardenPlan extends GardenCanvas {

    /** The world's height of y 0, and of the first block over the water here. */
    public static final int BASE = 132;
    public static final int SEA = 40 - BASE;
    /** The turf of the garden and of the terrace in front of it; the court of the castle, the top of the hill. */
    public static final int G = 44;
    public static final int LOW = G - 12;
    public static final int COURT = G + 16;
    public static final int HILL = G + 20;
    /** The way up: where the vine hangs, and the islet it hangs down to. */
    public static final int WELL_X = 51;
    public static final int WELL_Z = 31;

    private static final String O = "otherside:";
    private static final String TURF = O + "golden_turf";
    private static final String HEDGE = O + "golden_hedge";
    private static final String LEAF = O + "goldwillow_leaves[persistent=true]";
    private static final String WATER = "water";
    private static final String FALL = "water[level=8]";

    public enum What {
        CHEST, KEEP, BEES, RABBIT, ALLAY
    }

    public record Mark(What what, BlockPos at) {
    }

    public final List<Mark> marks = new ArrayList<>();
    private final RandomSource random;
    /** The highest block of the ground by column, {@link Integer#MIN_VALUE} beside the island. */
    private final int[][] top = new int[X1 - X0 + 1][Z1 - Z0 + 1];
    /** Where nothing is to grow. */
    private final boolean[][] kept = new boolean[X1 - X0 + 1][Z1 - Z0 + 1];

    public SecretGardenPlan(long seed) {
        super(seed);
        this.random = RandomSource.create(seed ^ 0x6A2DE7L);
        this.ground();
        this.cascade();
        this.stream();
        this.walls();
        this.castle();
        this.watchtower();
        this.twins();
        this.court();
        this.glasshouse();
        this.maze(-31, -13, 7, 5, -10, -5, -20, 2);
        this.maze(-52, 18, 8, 5, -28, 24, -46, 18);
        this.hillStair();
        this.paths();
        this.well();
        this.trees();
        this.rocks();
        this.contain();
        this.growth();
        this.ivy();
        this.roots();
        this.loose();
    }

    // ------------------------------------------------------------------------------------------------------------------ the ground

    public int top(int x, int z) {
        return x < X0 || x > X1 || z < Z0 || z > Z1 ? Integer.MIN_VALUE : this.top[x - X0][z - Z0];
    }

    private boolean land(int x, int z) {
        return this.top(x, z) > Integer.MIN_VALUE;
    }

    private void keep(int x0, int z0, int x1, int z1) {
        for (int x = Math.max(x0, X0); x <= Math.min(x1, X1); x++) {
            for (int z = Math.max(z0, Z0); z <= Math.min(z1, Z1); z++) {
                this.kept[x - X0][z - Z0] = true;
            }
        }
    }

    private boolean free(int x, int z) {
        return this.land(x, z) && !this.kept[x - X0][z - Z0];
    }

    /** 0 at the rim .. 1 in the middle; below 0 beside the island. */
    private double edge(int x, int z) {
        double r = Math.pow(Math.pow(Math.abs(x / 75.0D), 2.3D) + Math.pow(Math.abs(z / 53.0D), 2.3D), 1.0D / 2.3D);
        double e = 1.0D - r + this.wave(x, z, 16.0D, 1) * 0.055D + this.wave(x, z, 6.0D, 2) * 0.03D;
        // (in front the stream goes out through a wall built straight across)
        return x >= -26 && x <= 5 ? Math.min(e, (36.5D - z) / 40.0D) : e;
    }

    /** The cliffs stand in columns: one height for each patch of a few blocks. */
    private double column(int x, int z, int salt) {
        int i = Math.floorDiv(x + (Math.floorDiv(z, 3) & 1), 3);
        int k = Math.floorDiv(z, 3);
        return this.hash(i, salt, k);
    }

    private static boolean low(int x, int z) {
        return x > 5 && z > 23;
    }

    private int height(int x, int z) {
        if (low(x, z)) {
            return LOW;
        }
        double up = 0.0D;
        double c = this.column(x, z, 7);
        double d = Math.hypot((x + 59) / 26.0D, (z + 15) / 23.0D);
        double hill = Mth.clamp((1.0D - d) * 1.75D, 0.0D, 1.0D) * (HILL - G);
        if (hill > 0.0D) {
            up = hill >= HILL - G - 0.01D ? HILL - G : Math.min(HILL - G - 1, Math.floor((hill + c * 3.4D) / 5.0D) * 5.0D + Math.round(c * 1.3D));
        }
        double cliff = Math.pow(Math.pow(Math.abs(x - 7) / 32.0D, 4) + Math.pow(Math.abs(z + 36) / 19.0D, 4), 0.25D);
        double rise = Mth.clamp((1.06D - cliff) * 7.5D, 0.0D, 1.0D) * (COURT - G);
        if (rise > 0.0D) {
            up = Math.max(up, rise >= COURT - G - 0.01D ? COURT - G : Math.floor((rise + c * 4.0D) / 4.0D) * 4.0D);
        }
        up = Math.min(up, cliff < 0.9D ? COURT - G : HILL - G);
        double mound = 1.0D - Math.hypot((x - 57) / 17.0D, (z + 28) / 15.0D);
        if (mound > 0.0D) {
            up = Math.max(up, Math.min(4.0D, Math.floor(mound * 14.0D + c)));
        }
        return G + (int) up;
    }

    /** The rock: grey, with bands of red-brown earth in it. */
    public String rock(int x, int y, int z) {
        double s = Mth.frac((y + this.wave(x, z, 31.0D, 3) * 5.0D + this.wave(x, z, 5.0D, 4)) / 12.0D);
        double n = this.noise(x / 3.1D, y / 2.3D, z / 3.1D);
        if (s < 0.17D) {
            return n < 0.5D ? "brown_terracotta" : "packed_mud";
        }
        if (s < 0.24D) {
            return "granite";
        }
        return n < 0.34D ? "tuff" : n < 0.52D ? "andesite" : n < 0.60D ? "cobblestone" : "stone";
    }

    private void ground() {
        for (int[] row : this.top) {
            java.util.Arrays.fill(row, Integer.MIN_VALUE);
        }
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                double e = this.edge(x, z);
                if (e <= 0.0D) {
                    continue;
                }
                int up = this.height(x, z);
                double c = this.column(x, z, 11);
                // a cone of hanging columns under it, one long tooth here and there
                int down = (int) Math.round(G - 9 - 50.0D * Math.pow(Mth.clamp(e, 0.0D, 1.0D), 0.9D) - c * 7.0D - (c > 0.86D ? 7 : 0));
                down = Math.min(down, Math.min(up, G) - 7 - (int) (c * 4.0D));
                this.top[x - X0][z - Z0] = up;
                for (int y = down; y <= up; y++) {
                    int deep = up - y;
                    this.set(x, y, z, deep == 0 ? TURF : deep < (up > G ? 2 : 3) ? "dirt" : this.rock(x, y, z));
                }
            }
        }
    }

    /** Levels the ground there: cuts it down or fills it up. */
    private void level(int x0, int z0, int x1, int z1, int to) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                this.level(x, z, to);
            }
        }
    }

    private void level(int x, int z, int to) {
        if (!this.land(x, z)) {
            return;
        }
        int was = this.top(x, z);
        for (int y = to + 1; y <= was; y++) {
            this.set(x, y, z, "");
        }
        for (int y = was; y < to; y++) {
            this.set(x, y, z, this.rock(x, y, z));
        }
        this.set(x, to, z, TURF);
        this.set(x, to - 1, z, "dirt");
        this.top[x - X0][z - Z0] = to;
    }

    // ------------------------------------------------------------------------------------------------------------------ water

    /** A round basin of water, {@code y} its surface, its rim one block of rock. */
    private void basin(int cx, int cz, double wide, int y, boolean rim) {
        int r = Mth.ceil(wide) + 1;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                double d = Math.hypot(x - cx, z - cz) + this.wave(x, z, 3.0D, 5) * 0.5D;
                if (!this.land(x, z) || d > wide + 1.0D) {
                    continue;
                }
                if (this.top(x, z) != y) {
                    this.level(x, z, y);
                }
                this.keep(x, z, x, z);
                if (d <= wide) {
                    this.set(x, y, z, WATER);
                    boolean deep = d < wide - 1.3D;
                    if (deep) {
                        this.set(x, y - 1, z, WATER);
                    }
                    this.set(x, y - (deep ? 2 : 1), z, this.hash(x, 3, z) < 0.6D ? "gravel" : "sand");
                } else if (rim) {
                    this.set(x, y, z, this.rock(x, y, z));
                    if (this.hash(x, 9, z) < 0.3D) {
                        this.set(x, y + 1, z, this.hash(x, 8, z) < 0.5D ? "andesite_slab" : "cobblestone_slab");
                    }
                }
            }
        }
    }

    /** The stream's way down the hill: three basins, each falling into the next. */
    private static final int[][] STEPS = {{-58, -5, G + 18}, {-52, 1, G + 12}, {-46, 6, G + 6}, {-39, 9, G}};

    private void cascade() {
        for (int i = 0; i < STEPS.length; i++) {
            this.basin(STEPS[i][0], STEPS[i][1], i == 3 ? 4.6D : i == 0 ? 3.4D : 2.7D, STEPS[i][2], i < 3);
        }
        for (int i = 0; i < 3; i++) {
            double dx = STEPS[i + 1][0] - STEPS[i][0];
            double dz = STEPS[i + 1][1] - STEPS[i][1];
            double far = Math.hypot(dx, dz);
            for (double side = -1.0D; side <= 1.0D; side += 0.5D) {
                boolean over = false;
                for (double t = 0.0D; t < far; t += 0.25D) {
                    int x = (int) Math.round(STEPS[i][0] + dx / far * t - dz / far * side);
                    int z = (int) Math.round(STEPS[i][1] + dz / far * t + dx / far * side);
                    int y = STEPS[i][2];
                    if (over) {
                        break;
                    }
                    if (this.top(x, z) < y) {
                        // over the edge, down to the water below
                        for (int k = y; k > STEPS[i + 1][2]; k--) {
                            this.set(x, k, z, FALL);
                        }
                        this.set(x, STEPS[i + 1][2], z, WATER);
                        this.set(x, STEPS[i + 1][2] - 1, z, "gravel");
                        this.keep(x, z, x, z);
                        over = true;
                    } else if (!this.get(x, y, z).equals(WATER)) {
                        this.set(x, y, z, WATER);
                        this.set(x, y + 1, z, "");
                        this.set(x, y - 1, z, "gravel");
                    }
                }
            }
        }
    }

    private static final int[][] STREAM = {{-36, 9}, {-28, 7}, {-20, 9}, {-13, 13}, {-9, 20}, {-9, 29}, {-9, 37}};

    private void stream() {
        for (int i = 0; i + 1 < STREAM.length; i++) {
            double far = Math.hypot(STREAM[i + 1][0] - STREAM[i][0], STREAM[i + 1][1] - STREAM[i][1]);
            for (double t = 0.0D; t <= far; t += 0.5D) {
                double x = Mth.lerp(t / far, STREAM[i][0], STREAM[i + 1][0]);
                double z = Mth.lerp(t / far, STREAM[i][1], STREAM[i + 1][1]);
                for (int px = (int) x - 3; px <= x + 3; px++) {
                    for (int pz = (int) z - 3; pz <= z + 3; pz++) {
                        double d = Math.hypot(px - x, pz - z) + this.wave(px, pz, 4.0D, 6) * 0.35D;
                        if (d > 1.9D || !this.land(px, pz)) {
                            continue;
                        }
                        this.set(px, G, pz, WATER);
                        this.set(px, G - 1, pz, this.hash(px, 4, pz) < 0.5D ? "gravel" : "sand");
                        this.keep(px, pz, px, pz);
                    }
                }
            }
        }
        this.basin(-9, 23, 4.4D, G, false);
        // out through the wall, and down to the sea
        for (int x = -10; x <= -8; x++) {
            for (int z = 34; z <= 37; z++) {
                if (this.land(x, z)) {
                    this.set(x, G, z, WATER);
                    this.set(x, G - 1, z, "stone_bricks");
                }
            }
            int z = 36;
            while (this.land(x, z)) {
                z++;
            }
            for (int y = G; y > SEA - 1; y--) {
                this.set(x, y, z, FALL);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ stone

    /** Old masonry: mixed stones, darker and rougher low down. */
    private String brick(int x, int y, int z, int foot) {
        double n = this.noise(x / 2.2D, y / 1.9D, z / 2.2D);
        double h = this.hash(x, y, z);
        double low = Mth.clamp((6 - (y - foot)) / 6.0D, 0.0D, 1.0D);
        if (h < 0.30D * low) {
            return h < 0.12D * low ? "cobbled_deepslate" : "cobblestone";
        }
        return n < 0.27D ? "cracked_stone_bricks" : n > 0.76D ? "andesite" : h > 0.93D ? "stone" : h > 0.90D ? "cobblestone" : "stone_bricks";
    }

    /** How much of a wall's top has fallen here. */
    private double fallen(int x, int z, int salt) {
        double n = this.noise(x / 7.0D + salt, salt * 3.1D, z / 7.0D);
        return Mth.clamp((n - 0.42D) / 0.4D, 0.0D, 1.0D);
    }

    private static String stair(String of, Direction facing, boolean top) {
        return of + "_stairs[facing=" + facing.getSerializedName() + (top ? ",half=top]" : "]");
    }

    /** Down from {@code y} to the ground. */
    private void footing(int x, int y, int z) {
        for (int k = y; k > y - 24 && (this.empty(x, k, z) || this.get(x, k, z).equals(TURF) || this.get(x, k, z).equals("dirt")); k--) {
            if (k < y && this.empty(x, k, z) && !this.land(x, z)) {
                // over the rim: a corbel, not a pillar into nothing
                if (y - k > 4) {
                    return;
                }
            }
            this.set(x, k, z, this.brick(x, k, z, y));
        }
    }

    /** A straight wall one block thick with a broken, crenellated top and narrow windows, {@code out} the side it shows its buttresses on. */
    private void curtain(int x0, int z0, int x1, int z1, int foot, int high, Direction out, int salt, double ruin, int windows) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i++) {
            int x = x0 + Integer.signum(x1 - x0) * i;
            int z = z0 + Integer.signum(z1 - z0) * i;
            int up = high - (int) Math.round(this.fallen(x, z, salt) * ruin * high);
            this.footing(x, foot, z);
            this.keep(x, z, x, z);
            boolean slit = windows > 0 && i % windows == windows / 2;
            for (int y = 1; y <= up; y++) {
                if (slit && high >= 7 && (y % 6 == 3 || y % 6 == 4) && y < up - 1) {
                    this.set(x, foot + y, z, "");
                    continue;
                }
                this.set(x, foot + y, z, this.brick(x, foot + y, z, foot));
            }
            if (up == high) {
                if (i % 2 == 0) {
                    this.set(x, foot + up + 1, z, this.brick(x, foot + up + 1, z, foot));
                } else {
                    this.set(x, foot + up + 1, z, "stone_brick_slab");
                }
            } else if (this.hash(x, 1, z) < 0.4D) {
                this.set(x, foot + up + 1, z, this.hash(x, 2, z) < 0.5D ? "stone_brick_slab" : "cobblestone_slab");
            }
            // buttresses, and a course that stands out
            int ox = x + out.getStepX();
            int oz = z + out.getStepZ();
            if (i % 6 == 0) {
                int b = Math.min(up - 1, high * 2 / 3);
                this.footing(ox, foot, oz);
                for (int y = 1; y < b; y++) {
                    this.set(ox, foot + y, oz, this.brick(ox, foot + y, oz, foot));
                }
                if (b > 1) {
                    this.set(ox, foot + b, oz, stair("stone_brick", out.getOpposite(), false));
                }
            } else if (up >= high - 1 && high >= 7) {
                this.add(ox, foot + high - 1, oz, stair("stone_brick", out.getOpposite(), true));
            }
        }
    }

    /** A square tower, {@code half} blocks from its middle to its wall, its top broken; stairs wind up inside it if {@code stairs}. */
    private void tower(int cx, int cz, int half, int foot, int high, double ruin, int salt, boolean stairs, Direction door) {
        this.keep(cx - half - 1, cz - half - 1, cx + half + 1, cz + half + 1);
        int most = 0;
        for (int x = cx - half; x <= cx + half; x++) {
            for (int z = cz - half; z <= cz + half; z++) {
                int dx = Math.abs(x - cx);
                int dz = Math.abs(z - cz);
                boolean wall = dx == half || dz == half;
                this.footing(x, foot, z);
                for (int y = foot + 1; y <= foot + high + 2; y++) {
                    this.set(x, y, z, "");
                }
                if (!wall) {
                    this.set(x, foot, z, this.hash(x, 5, z) < 0.3D ? "cobblestone" : "stone_bricks");
                    continue;
                }
                int up = high - (int) Math.round(this.fallen(x, z, salt) * ruin * high);
                boolean corner = dx == half && dz == half;
                int along = dx == half ? z - cz : x - cx;
                for (int y = 1; y <= up; y++) {
                    boolean slit = Math.abs(along) == half / 2 && (y % 8 == 4 || y % 8 == 5) && y < up - 1 && half > 2;
                    if (!slit) {
                        this.set(x, foot + y, z, this.brick(x, foot + y, z, foot));
                    }
                }
                if (up >= high - 1 && (corner || along % 2 == 0)) {
                    this.set(x, foot + up + 1, z, this.brick(x, foot + up + 1, z, foot));
                }
                most = Math.max(most, up);
            }
        }
        // the corners stand out, a course runs round under the top
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                int up = high - (int) Math.round(this.fallen(cx + a * half, cz + b * half, salt) * ruin * high);
                for (int k = 0; k < 2; k++) {
                    int x = cx + a * (half + (k == 0 ? 1 : 0));
                    int z = cz + b * (half + (k == 0 ? 0 : 1));
                    this.footing(x, foot, z);
                    for (int y = 1; y <= Math.min(up - 2, high - 4); y++) {
                        this.set(x, foot + y, z, this.brick(x, foot + y, z, foot));
                    }
                }
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int i = -half + 1; i < half; i++) {
                int wx = cx + side.getStepX() * half + side.getClockWise().getStepX() * i;
                int wz = cz + side.getStepZ() * half + side.getClockWise().getStepZ() * i;
                for (int y : new int[]{high - 1, high / 2}) {
                    if (!this.empty(wx, foot + y, wz)) {
                        this.add(wx + side.getStepX(), foot + y, wz + side.getStepZ(), stair("stone_brick", side.getOpposite(), true));
                    }
                }
            }
        }
        if (door != null) {
            this.door(cx + door.getStepX() * half, foot, cz + door.getStepZ() * half, door, 1);
        }
        if (stairs) {
            this.winding(cx, cz, half - 1, foot, high - (int) (ruin * high * 0.5D));
        }
    }

    /** An opening 1 + 2 {@code wide} across, rounded at the top, through a wall at {@code (x, z)} that faces {@code out}. */
    private void door(int x, int foot, int z, Direction out, int wide) {
        Direction side = out.getClockWise();
        for (int i = -wide; i <= wide; i++) {
            for (int o = -1; o <= 1; o++) {
                int px = x + side.getStepX() * i + out.getStepX() * o;
                int pz = z + side.getStepZ() * i + out.getStepZ() * o;
                for (int y = 1; y <= 3 + wide; y++) {
                    if (o == 0 || y <= 2 + wide) {
                        this.set(px, foot + y, pz, "");
                    }
                }
            }
            int px = x + side.getStepX() * i;
            int pz = z + side.getStepZ() * i;
            if (Math.abs(i) == wide && wide > 0) {
                this.set(px, foot + 3 + wide, pz, stair("stone_brick", i < 0 ? side.getOpposite() : side, true));
            }
            this.set(px, foot, pz, "polished_andesite");
        }
        for (int i = -wide - 1; i <= wide + 1; i += 2 * wide + 2) {
            for (int y = 1; y <= 3 + wide; y++) {
                this.set(x + side.getStepX() * i, foot + y, z + side.getStepZ() * i, y == 3 + wide ? "chiseled_stone_bricks" : "polished_andesite");
            }
        }
    }

    /** A stair along the four inner walls of a square shaft, {@code r} from the middle to its steps, and a floor at the top of it. */
    private void winding(int cx, int cz, int r, int foot, int high) {
        int x = -r;
        int z = r;
        Direction way = Direction.EAST;
        int y = foot + 1;
        int to = foot + high - 3;
        for (int i = 0; y < to; i++) {
            this.set(cx + x, y, cz + z, stair("stone_brick", way, false));
            this.set(cx + x, y - 1, cz + z, y == foot + 1 ? "stone_bricks" : stair("stone_brick", way.getOpposite(), true));
            if (x + way.getStepX() > r || x + way.getStepX() < -r || z + way.getStepZ() > r || z + way.getStepZ() < -r) {
                // a landing in the corner
                this.set(cx + x, y, cz + z, "");
                this.set(cx + x, y - 1, cz + z, "stone_bricks");
                way = way.getCounterClockWise();
            } else {
                y++;
            }
            x += way.getStepX();
            z += way.getStepZ();
        }
        // the floor at the top: open over the last of the stairs
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                boolean open = false;
                for (int k = 1; k <= 3 && !open; k++) {
                    open = this.get(cx + dx, y - 1 - k, cz + dz).startsWith("stone_brick");
                }
                if (!open) {
                    this.set(cx + dx, y - 1, cz + dz, this.hash(dx + cx, 6, dz + cz) < 0.25D ? "spruce_planks" : O + "goldwillow_planks");
                }
            }
        }
    }

    /** A round tower. */
    private void round(int cx, int cz, double r, int foot, int high, double ruin, int salt, Direction door) {
        int b = Mth.ceil(r) + 1;
        this.keep(cx - b, cz - b, cx + b, cz + b);
        for (int x = cx - b; x <= cx + b; x++) {
            for (int z = cz - b; z <= cz + b; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > r + 1.45D) {
                    continue;
                }
                boolean collar = d > r + 0.45D;
                boolean wall = !collar && d > r - 0.6D;
                int up = high - (int) Math.round(this.fallen(x, z, salt) * ruin * high);
                if (collar) {
                    // it stands out at its foot and under its top
                    for (int y : new int[]{1, 2, high - 2, high - 1}) {
                        if (y <= up) {
                            this.footingLow(x, foot, z, y);
                            this.set(x, foot + y, z, this.brick(x, foot + y, z, foot));
                        }
                    }
                    continue;
                }
                this.footing(x, foot, z);
                for (int y = foot + 1; y <= foot + high + 2; y++) {
                    this.set(x, y, z, "");
                }
                if (!wall) {
                    this.set(x, foot, z, this.hash(x, 5, z) < 0.3D ? "cobblestone" : "stone_bricks");
                    continue;
                }
                double a = Math.toDegrees(Math.atan2(z - cz, x - cx)) + 360.0D;
                for (int y = 1; y <= up; y++) {
                    boolean slit = (a + 22.5D) % 90.0D > 82.0D && (y % 7 == 4 || y % 7 == 5) && y < up - 1;
                    if (!slit) {
                        this.set(x, foot + y, z, this.brick(x, foot + y, z, foot));
                    }
                }
                if (up == high && (x + z & 1) == 0) {
                    this.set(x, foot + up + 1, z, "stone_bricks");
                }
            }
        }
        if (door != null) {
            this.door(cx + door.getStepX() * (int) Math.round(r - 0.1D), foot, cz + door.getStepZ() * (int) Math.round(r - 0.1D), door, 1);
        }
    }

    private void footingLow(int x, int foot, int z, int y) {
        if (y == 1) {
            this.footing(x, foot, z);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ what was built

    /** The wall in front, which the stream goes out through, and the one over the terrace. */
    private void walls() {
        for (int x = -26; x <= 5; x++) {
            int z = 36;
            while (z > 20 && !this.land(x, z)) {
                z--;
            }
            for (int y = G - 13 - (int) (this.hash(x, 2, z) * 5.0D); y <= G; y++) {
                if (!this.get(x, y, z).startsWith(WATER)) {
                    this.set(x, y, z, this.brick(x, y, z, G - 13));
                }
            }
            boolean gap = x >= -11 && x <= -7;
            if (!gap) {
                this.set(x, G + 1, z, x % 3 == 0 ? "stone_bricks" : "stone_brick_wall");
                if (x % 3 == 0) {
                    this.set(x, G + 2, z, "stone_brick_slab");
                }
            }
            if (x % 6 == 0 && !gap) {
                for (int y = G - 15; y <= G - 1; y++) {
                    this.set(x, y, z + 1, y == G - 1 ? stair("stone_brick", Direction.NORTH, false) : this.brick(x, y, z + 1, G - 15));
                }
            }
            this.keep(x, z, x, z);
        }
        // two posts with lanterns where it falls
        for (int x : new int[]{-12, -6}) {
            for (int y = 1; y <= 3; y++) {
                this.set(x, G + y, 36, y == 3 ? "chiseled_stone_bricks" : "stone_bricks");
            }
            this.set(x, G + 4, 36, "lantern");
        }
        for (int x = 6; x <= X1; x++) {
            if (!this.land(x, 23) || !this.land(x, 24)) {
                continue;
            }
            for (int y = LOW - 1; y <= G; y++) {
                this.set(x, y, 23, this.brick(x, y, 23, LOW));
            }
            this.set(x, G + 1, 23, x % 4 == 0 ? "stone_bricks" : "stone_brick_wall");
            if (x % 4 == 0) {
                this.set(x, G + 2, 23, x % 8 == 0 ? "lantern" : "stone_brick_slab");
            }
            this.keep(x, 23, x, 24);
            if (x % 5 == 0) {
                // buttresses with blind arches between them
                for (int y = LOW + 1; y <= G - 3; y++) {
                    this.set(x, y, 24, this.brick(x, y, 24, LOW));
                }
                this.set(x, G - 2, 24, stair("stone_brick", Direction.NORTH, false));
            } else if (x % 5 == 1 || x % 5 == 4) {
                this.set(x, G - 4, 24, stair("stone_brick", x % 5 == 1 ? Direction.WEST : Direction.EAST, true));
                this.set(x, G - 3, 24, "stone_brick_slab");
            } else {
                this.set(x, G - 3, 24, "stone_brick_slab");
            }
        }
        // the left end of it, where the terrace meets the garden's side
        for (int z = 24; z <= 45; z++) {
            if (this.land(5, z) && this.land(6, z)) {
                for (int y = LOW - 1; y <= G; y++) {
                    this.set(5, y, z, this.brick(5, y, z, LOW));
                }
                this.set(5, G + 1, z, z % 3 == 0 ? "stone_bricks" : "stone_brick_wall");
                this.keep(5, z, 6, z);
            }
        }
        // broad stairs from one to the other
        this.steps(39, 24, LOW, Direction.NORTH, G - LOW, 2, true);
    }

    /**
     * Stairs going up {@code way}, {@code count} steps, {@code wide} to each side of their middle; {@code down}: {@code (x, z)} is where they
     * end at the top, otherwise where they begin at the foot {@code y}.
     */
    private void steps(int x, int z, int y, Direction way, int count, int wide, boolean down) {
        if (down) {
            x -= way.getStepX() * (count - 1);
            z -= way.getStepZ() * (count - 1);
        }
        Direction side = way.getClockWise();
        for (int i = 0; i < count; i++) {
            for (int s = -wide - 1; s <= wide + 1; s++) {
                int px = x + way.getStepX() * i + side.getStepX() * s;
                int pz = z + way.getStepZ() * i + side.getStepZ() * s;
                boolean cheek = Math.abs(s) > wide;
                for (int k = 1; k <= 6; k++) {
                    this.set(px, y + i + 1 + k, pz, "");
                }
                this.set(px, y + i + 1, pz, cheek ? this.brick(px, y + i, pz, y) : this.hash(px, 7, pz) < 0.14D ? stair("cobblestone", way, false) : stair("stone_brick", way, false));
                if (cheek) {
                    this.set(px, y + i + 2, pz, i % 4 == 0 ? "stone_brick_wall" : "stone_brick_slab");
                }
                for (int k = y + i; k > y - 2; k--) {
                    this.set(px, k, pz, this.brick(px, k, pz, y));
                }
                this.keep(px, pz, px, pz);
            }
        }
        // (nothing before the lowest step nor after the highest)
        for (int s = -wide; s <= wide; s++) {
            for (int i : new int[]{-1, count}) {
                int px = x + way.getStepX() * i + side.getStepX() * s;
                int pz = z + way.getStepZ() * i + side.getStepZ() * s;
                int floor = i < 0 ? y : y + count;
                this.set(px, floor, pz, "polished_andesite");
                this.clear(px, floor + 1, pz, px, floor + 4, pz);
                this.keep(px, pz, px, pz);
            }
        }
    }

    private void castle() {
        int y = COURT;
        this.level(-22, -49, 32, -24, y);
        for (int x = -18; x <= 26; x++) {
            for (int z = -45; z <= -26; z++) {
                double h = this.noise(x / 2.5D, 1.5D, z / 2.5D);
                if (h > 0.36D) {
                    this.set(x, y, z, h > 0.62D ? "cobblestone" : h > 0.5D ? "andesite" : "stone_bricks");
                    this.keep(x, z, x, z);
                }
            }
        }
        this.curtain(-18, -25, 26, -25, y, 11, Direction.SOUTH, 3, 0.75D, 5);
        this.curtain(-18, -46, 26, -46, y, 12, Direction.NORTH, 5, 0.85D, 6);
        this.curtain(-20, -44, -20, -27, y, 11, Direction.WEST, 7, 0.55D, 5);
        this.curtain(28, -44, 28, -30, y, 11, Direction.EAST, 9, 0.9D, 5);
        this.tower(-20, -26, 4, y, 21, 0.45D, 21, false, Direction.EAST);
        this.tower(-20, -45, 4, y, 29, 0.35D, 23, true, Direction.EAST);
        this.tower(28, -45, 4, y, 36, 0.40D, 31, false, Direction.SOUTH);
        // the gate: two slender towers with an arch between them
        this.tower(-1, -24, 2, y, 17, 0.2D, 37, false, null);
        this.tower(9, -24, 2, y, 17, 0.5D, 41, false, null);
        for (int x = 2; x <= 6; x++) {
            for (int k = 1; k <= 13; k++) {
                for (int z = -26; z <= -23; z++) {
                    boolean arch = k > 8 - (Math.abs(x - 4) == 2 ? 2 : Math.abs(x - 4) == 1 ? 1 : 0);
                    this.set(x, y + k, z, arch && z < -23 && z > -26 ? this.brick(x, y + k, z, y) : "");
                }
            }
            this.set(x, y + 14, -24, x % 2 == 0 ? "stone_bricks" : "stone_brick_slab");
            this.set(x, y, -25, "polished_andesite");
            this.set(x, y, -24, "polished_andesite");
            if (x != 4 && this.hash(x, 12, 0) < 0.7D) {
                this.set(x, y + 6 - Math.abs(x - 4) / 2, -25, "iron_bars");
            }
        }
        this.steps(4, -23, G, Direction.NORTH, COURT - G, 2, true);
        this.keepHall(y);
        // the tower with the flag: round, its stair whole
        this.round(30, -28, 5.0D, y, 31, 0.10D, 43, Direction.WEST);
        this.winding(30, -28, 3, y, 31);
        this.marks.add(new Mark(What.KEEP, new BlockPos(29, this.floorOver(29, -28, y + 20), -28)));
        int pole = y + 33;
        for (int k = 0; k < 15; k++) {
            this.set(34, pole - 4 + k, -28, k < 3 ? "stone_brick_wall" : O + "goldwillow_fence");
        }
        for (int i = 0; i < 8; i++) {
            for (int k = 0; k < 5; k++) {
                int z = -28 + (int) Math.round(Math.sin(i * 0.85D) * 1.1D * i / 7.0D);
                if (i < 7 || k % 2 == 0) {
                    this.set(35 + i, pole + 9 - k - i / 4, z, k == 2 ? "white_wool" : "yellow_wool");
                }
            }
        }
        // what fell
        for (int i = 0; i < 26; i++) {
            int x = -16 + this.random.nextInt(42);
            int z = -44 + this.random.nextInt(17);
            if (this.empty(x, y + 1, z) && this.empty(x, y + 2, z) && Math.abs(x - 4) > 2) {
                this.set(x, y + 1, z, this.random.nextInt(3) == 0 ? "cobblestone" : this.random.nextBoolean() ? "stone_brick_slab" : stair("stone_brick", Direction.from2DDataValue(i), false));
            }
        }
    }

    /** The first free place over a floor, looked for from {@code y} up. */
    private int floorOver(int x, int z, int y) {
        for (int k = Y1 - 1; k > y; k--) {
            if (!this.empty(x, k, z)) {
                return k + 1;
            }
        }
        return y;
    }

    /** The keep: a hall with pillars, half its roof gone, a throne at its end. */
    private void keepHall(int y) {
        int x0 = -7;
        int x1 = 15;
        int z0 = -44;
        int z1 = -33;
        this.keep(x0 - 1, z0 - 1, x1 + 1, z1 + 1);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                this.clear(x, y + 1, z, x, y + 32, z);
                this.set(x, y, z, (x + z & 1) == 0 ? "polished_andesite" : this.hash(x, 13, z) < 0.2D ? "cracked_stone_bricks" : "stone_bricks");
            }
        }
        this.curtain(x0, z1, x1, z1, y, 19, Direction.SOUTH, 51, 0.5D, 4);
        this.curtain(x0, z0, x1, z0, y, 23, Direction.NORTH, 53, 0.35D, 4);
        this.curtain(x0, z0, x0, z1, y, 21, Direction.WEST, 55, 0.3D, 4);
        this.curtain(x1, z0, x1, z1, y, 21, Direction.EAST, 57, 0.7D, 4);
        this.tower(x0, z0, 3, y, 42, 0.25D, 61, false, null);
        this.tower(x1, z0, 3, y, 33, 0.5D, 67, false, null);
        this.tower(x1, z1, 2, y, 26, 0.6D, 71, false, null);
        this.door(4, y, z1, Direction.SOUTH, 1);
        for (int x = x0 + 4; x <= x1 - 4; x += 5) {
            for (int z : new int[]{z0 + 3, z1 - 3}) {
                int high = 9 - (int) (this.hash(x, 14, z) * 5.0D);
                this.set(x, y + 1, z, "chiseled_stone_bricks");
                for (int k = 2; k <= high; k++) {
                    this.set(x, y + k, z, "stone_brick_wall");
                }
                if (high > 7) {
                    this.set(x, y + high + 1, z, "chiseled_stone_bricks");
                }
            }
        }
        // the throne at the left end, and what is left of its carpet
        for (int z = -40; z <= -37; z++) {
            for (int x = -3; x <= -1; x++) {
                this.set(x, y + 1, z, x == -1 ? stair("stone_brick", Direction.WEST, false) : "polished_andesite");
            }
        }
        for (int z = -39; z <= -38; z++) {
            this.set(-3, y + 2, z, stair(O + "goldwillow", Direction.WEST, false));
            this.set(-4, y + 2, z, O + "goldwillow_planks");
            this.set(-4, y + 3, z, O + "goldwillow_planks");
            for (int x = 0; x <= 12; x++) {
                if (this.hash(x, 15, z) < 0.7D) {
                    this.set(x, y + 1, z, "yellow_carpet");
                }
            }
        }
        this.set(-4, y + 4, -39, "gold_block");
        this.set(-4, y + 4, -38, "gold_block");
        for (int[] c : new int[][]{{-3, -41}, {-3, -36}}) {
            this.set(c[0], y + 1, c[1], "candle[candles=3,lit=true]");
        }
        this.clear(8, y + 1, -43, 10, y + 3, -42);
        this.set(10, y + 1, -43, "chest[facing=south]");
        this.marks.add(new Mark(What.CHEST, new BlockPos(10, y + 1, -43)));
        this.marks.add(new Mark(What.ALLAY, new BlockPos(4, y + 3, -38)));
    }

    private void watchtower() {
        int y = G;
        this.level(-55, -38, -30, -23, y);
        this.tower(-48, -33, 4, y, 41, 0.14D, 81, true, Direction.SOUTH);
        // the aqueduct to the castle: two tall arches, water on top of them
        int deck = COURT + 8;
        int from = -43;
        int to = -25;
        int span = (to - from) / 2;
        for (int x = from; x <= to; x++) {
            int t = (x - from) % span;
            boolean pier = t <= 1 || t == span - 1 && x < to - 1;
            double a = (t - span / 2.0D - 0.5D) / (span / 2.0D - 0.5D);
            int arch = (int) Math.round(7.0D * Math.sqrt(Math.max(0.0D, 1.0D - a * a)));
            for (int z = -35; z <= -31; z++) {
                boolean face = z == -35 || z == -31;
                int down = pier ? Math.max(this.top(x, z), y - 1) : deck - 10 + arch;
                if (face) {
                    // a thinner course in front of the piers and along the top
                    if (pier && t == 0) {
                        for (int k = down; k <= deck - 4; k++) {
                            this.set(x, k, z, this.brick(x, k, z, y));
                        }
                    }
                    this.set(x, deck - 1, z, stair("stone_brick", z == -35 ? Direction.SOUTH : Direction.NORTH, true));
                    continue;
                }
                for (int k = down; k <= deck; k++) {
                    this.set(x, k, z, this.brick(x, k, z, y));
                }
                this.set(x, deck + 1, z, z == -33 ? "" : x % 4 == 0 ? "stone_bricks" : "stone_brick_slab");
                this.keep(x, z, x, z);
                if (z == -33) {
                    this.set(x, deck, z, WATER);
                }
            }
        }
        this.set(-44, deck, -33, "stone_bricks");
        this.set(to + 1, deck, -33, "stone_bricks");
    }

    /** The two towers to the right, with a bridge high up between them. */
    private void twins() {
        int ax = 50;
        int az = -35;
        int bx = 64;
        int bz = -21;
        int y = G + 3;
        this.level(ax - 6, az - 6, ax + 6, az + 6, y);
        this.level(bx - 5, bz - 5, bx + 5, bz + 5, y);
        this.round(ax, az, 5.0D, y, 27, 0.5D, 91, Direction.SOUTH);
        this.round(bx, bz, 4.0D, y, 21, 0.55D, 97, Direction.WEST);
        this.winding(ax, az, 3, y, 17);
        int deck = y + 13;
        double far = Math.hypot(bx - ax, bz - az);
        for (double t = 4.8D; t < far - 3.8D; t += 0.4D) {
            double u = (t - 4.8D) / (far - 8.6D);
            int arch = (int) Math.round(6.0D * Math.pow(Math.abs(u * 2.0D - 1.0D), 2.0D));
            for (double s = -2.0D; s <= 2.0D; s += 0.5D) {
                int x = (int) Math.round(ax + (bx - ax) / far * t - (bz - az) / far * s);
                int z = (int) Math.round(az + (bz - az) / far * t + (bx - ax) / far * s);
                // (its middle has fallen out, but for a beam)
                boolean gone = Math.abs(u - 0.55D) < 0.13D && Math.abs(s) > 0.4D + this.hash(x, 21, z);
                if (gone) {
                    continue;
                }
                for (int k = deck - 1 - arch; k <= deck; k++) {
                    this.set(x, k, z, this.brick(x, k, z, y));
                }
                if (Math.abs(s) >= 1.9D) {
                    this.set(x, deck + 1, z, "stone_brick_wall");
                } else {
                    this.clear(x, deck + 1, z, x, deck + 3, z);
                }
            }
        }
        this.set(bx, y + 1, bz - 2, "chest[facing=south]");
        this.marks.add(new Mark(What.CHEST, new BlockPos(bx, y + 1, bz - 2)));
        // a fallen column between them
        for (int i = 0; i < 6; i++) {
            this.set(54 + i, this.top(54 + i, -18) + 1, -18, i == 3 ? "" : "stone_brick_wall");
        }
    }

    /** The walled garden. */
    private void court() {
        int x0 = 20;
        int x1 = 58;
        int z0 = -11;
        int z1 = 17;
        int y = G;
        this.level(x0 - 2, z0 - 2, x1 + 2, z1 + 2, y);
        this.curtain(x0, z0, x1, z0, y, 6, Direction.NORTH, 103, 0.35D, 0);
        this.curtain(x0, z1, x1, z1, y, 6, Direction.SOUTH, 105, 0.15D, 0);
        this.curtain(x0, z0, x0, z1, y, 6, Direction.WEST, 107, 0.2D, 0);
        this.curtain(x1, z0, x1, z1, y, 6, Direction.EAST, 109, 0.4D, 0);
        this.tower(x0, z0, 3, y, 12, 0.3D, 113, false, null);
        this.tower(x1, z0, 3, y, 14, 0.45D, 115, false, null);
        this.tower(x0, z1, 3, y, 12, 0.15D, 117, false, null);
        this.tower(x1, z1, 3, y, 13, 0.25D, 119, false, null);
        for (int x = 36; x <= 42; x += 6) {
            this.tower(x, z1, 1, y, 10, 0.0D, 121, false, null);
        }
        this.door(39, y, z1, Direction.SOUTH, 1);
        this.set(39, y + 6, z1, "stone_bricks");
        for (int x = 38; x <= 40; x++) {
            this.set(x, y + 7, z1, x == 39 ? "chiseled_stone_bricks" : "stone_brick_slab");
        }
        this.door(x0, y, 5, Direction.WEST, 1);
        // a cross of paths, a fountain in the middle, four beds round it
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                boolean way = Math.abs(x - 39) <= 1 || Math.abs(z - 5) <= 1;
                boolean ring = Math.hypot(x - 39, z - 5) < 6.2D;
                if (way || ring) {
                    this.set(x, y, z, this.pave(x, z));
                    this.keep(x, z, x, z);
                } else if (Math.abs(x - 39) == 2 || Math.abs(z - 5) == 2 || Math.hypot(x - 39, z - 5) < 7.2D) {
                    this.set(x, y + 1, z, this.hash(x, 22, z) < 0.12D ? "" : LEAF);
                    this.keep(x, z, x, z);
                } else if (Math.floorMod(x - 39, 5) != 0 && Math.floorMod(z - 5, 5) != 0) {
                    boolean sun = (Math.floorDiv(x - 39, 5) + Math.floorDiv(z - 5, 5) & 1) == 0;
                    if (this.hash(x, 23, z) < 0.72D) {
                        this.set(x, y + 1, z, O + (this.hash(x, 24, z) < 0.15D ? "golden_grass" : sun ? "sunpetal" : "honeybell"));
                    }
                }
            }
        }
        this.fountain(39, 5, y);
        this.bench(33, 12, y);
        this.bench(46, -3, y);
    }

    private String pave(int x, int z) {
        double n = this.noise(x / 1.9D, 2.5D, z / 1.9D);
        return n < 0.34D ? "cobblestone" : n < 0.52D ? "andesite" : n < 0.66D ? "gravel" : "stone_bricks";
    }

    private void fountain(int cx, int cz, int y) {
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                int d = Math.max(Math.abs(x - cx), Math.abs(z - cz)) + (Math.abs(x - cx) == 3 && Math.abs(z - cz) == 3 ? 1 : 0);
                if (d == 3) {
                    this.set(x, y + 1, z, "stone_bricks");
                    if (Math.abs(x - cx) == 2 || Math.abs(z - cz) == 2) {
                        this.set(x, y + 2, z, "stone_brick_slab");
                    }
                } else if (d < 3) {
                    this.set(x, y + 1, z, WATER);
                    this.set(x, y, z, d == 2 && (x + z & 1) == 0 ? "glowstone" : "stone_bricks");
                }
            }
        }
        for (int k = 1; k <= 4; k++) {
            this.set(cx, y + k, cz, k == 4 ? "stone_bricks" : "stone_brick_wall");
        }
        this.set(cx, y + 5, cz, WATER);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            this.set(cx + side.getStepX(), y + 4, cz + side.getStepZ(), FALL);
            this.set(cx + side.getStepX(), y + 5, cz + side.getStepZ(), "water[level=1]");
            for (int k = 2; k <= 4; k++) {
                this.set(cx + side.getStepX(), y + k, cz + side.getStepZ(), FALL);
            }
        }
    }

    private void bench(int x, int z, int y) {
        for (int i = 0; i < 3; i++) {
            this.set(x + i, y + 1, z, stair(O + "goldwillow", Direction.NORTH, false));
            this.keep(x + i, z - 1, x + i, z + 1);
        }
        this.set(x - 1, y + 1, z, "lantern");
    }

    /** The house of glass: a stepped gable on ribs of stone. */
    private void glasshouse() {
        int x0 = -4;
        int x1 = 14;
        int z0 = 0;
        int z1 = 12;
        int y = G;
        this.keep(x0 - 1, z0 - 1, x1 + 1, z1 + 1);
        for (int x = x0; x <= x1; x++) {
            boolean rib = (x - x0) % 6 == 0;
            boolean end = x == x0 || x == x1;
            for (int z = z0; z <= z1; z++) {
                int in = Math.min(z - z0, z1 - z);
                int roof = 5 + in;
                this.set(x, y, z, in == 0 || end ? "stone_bricks" : Math.abs(z - 6) <= 1 || Math.abs(x - 5) <= 1 ? this.pave(x, z) : O + "golden_turf");
                for (int k = 1; k <= roof; k++) {
                    boolean shell = in == 0 || k >= roof - 1 || end;
                    if (!shell) {
                        this.set(x, y + k, z, "");
                        continue;
                    }
                    boolean frame = in == 0 && (k == 1 || k == 5) || end && (k == 1 || in == 0 || k >= roof - 1 || k == 5) || rib && (in == 0 || k >= roof - 1);
                    this.set(x, y + k, z, frame ? this.brick(x, y + k, z, y) : this.hash(x, k, z) < 0.05D ? "" : this.hash(x, k + 40, z) < 0.2D ? "yellow_stained_glass" : "glass");
                }
                if (in == 6) {
                    this.set(x, y + roof + 1, z, rib ? "stone_brick_wall" : "stone_brick_slab");
                } else if (rib || end) {
                    this.set(x, y + roof + 1, z, stair("stone_brick", z - z0 < z1 - z ? Direction.SOUTH : Direction.NORTH, false));
                }
            }
        }
        this.door(x0, y, 6, Direction.WEST, 1);
        this.door(x1, y, 6, Direction.EAST, 1);
        this.door(5, y, z0, Direction.NORTH, 1);
        this.door(5, y, z1, Direction.SOUTH, 1);
        // in it: beds of flowers, low trees, lights under the ridge, the gardener's things
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                if (Math.abs(z - 6) <= 1 || Math.abs(x - 5) <= 1) {
                    continue;
                }
                double h = this.hash(x, 31, z);
                if (Math.abs(z - 6) == 2 || Math.abs(x - 5) == 2) {
                    if (h < 0.5D) {
                        this.set(x, y + 1, z, O + "golden_petals[flower_amount=" + (1 + (int) (h * 7.9D)) + "]");
                    }
                } else if (h < 0.75D) {
                    this.set(x, y + 1, z, O + (h < 0.3D ? "sunpetal" : h < 0.55D ? "honeybell" : "golden_grass"));
                }
            }
        }
        for (int x : new int[]{-1, 5, 11}) {
            this.set(x, y + 10, 6, O + "lume[hanging=true]");
        }
        for (int[] c : new int[][]{{-2, 2}, {12, 10}, {12, 2}}) {
            for (int k = 1; k <= 2; k++) {
                this.set(c[0], y + k, c[1], O + "goldwillow_log");
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int k = 3; k <= 4; k++) {
                        if (k == 3 || dx == 0 || dz == 0) {
                            this.add(c[0] + dx, y + k, c[1] + dz, LEAF);
                        }
                    }
                }
            }
        }
        this.set(-3, y + 1, 10, "composter[level=5]");
        this.set(-3, y + 1, 11, "barrel[facing=up]");
        this.set(-2, y + 1, 11, "chest[facing=north]");
        this.marks.add(new Mark(What.CHEST, new BlockPos(-2, y + 1, 11)));
        this.set(-3, y + 1, 9, "water_cauldron[level=3]");
    }

    /**
     * A maze of hedges, {@code nx} by {@code nz} cells of two blocks with a hedge between them, with its corner at {@code (x0, z0)}. It is open
     * at {@code (ax, az)} and {@code (bx, bz)}, on its sides; something waits in its middle.
     */
    private void maze(int x0, int z0, int nx, int nz, int ax, int az, int bx, int bz) {
        int x1 = x0 + nx * 3;
        int z1 = z0 + nz * 3;
        boolean[][] hedge = new boolean[nx * 3 + 1][nz * 3 + 1];
        for (int i = 0; i <= nx * 3; i++) {
            for (int k = 0; k <= nz * 3; k++) {
                hedge[i][k] = i % 3 == 0 || k % 3 == 0;
            }
        }
        boolean[][] seen = new boolean[nx][nz];
        List<int[]> way = new ArrayList<>();
        way.add(new int[]{nx / 2, nz / 2});
        seen[nx / 2][nz / 2] = true;
        while (!way.isEmpty()) {
            int[] c = way.getLast();
            List<Direction> open = new ArrayList<>();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int i = c[0] + d.getStepX();
                int k = c[1] + d.getStepZ();
                if (i >= 0 && i < nx && k >= 0 && k < nz && !seen[i][k]) {
                    open.add(d);
                }
            }
            if (open.isEmpty()) {
                way.removeLast();
                continue;
            }
            Direction d = open.get(this.random.nextInt(open.size()));
            for (int s = 1; s <= 2; s++) {
                int i = c[0] * 3 + (d.getStepX() > 0 ? 3 : d.getStepX() < 0 ? 0 : s);
                int k = c[1] * 3 + (d.getStepZ() > 0 ? 3 : d.getStepZ() < 0 ? 0 : s);
                hedge[i][k] = false;
            }
            int[] next = {c[0] + d.getStepX(), c[1] + d.getStepZ()};
            seen[next[0]][next[1]] = true;
            way.add(next);
        }
        for (int i = 0; i <= nx * 3; i++) {
            for (int k = 0; k <= nz * 3; k++) {
                int x = x0 + i;
                int z = z0 + k;
                if (!this.land(x, z)) {
                    continue;
                }
                boolean wet = this.get(x, G, z).startsWith(WATER);
                if (this.top(x, z) != G && !wet) {
                    this.level(x, z, G);
                }
                boolean gate = Math.abs(x - ax) + Math.abs(z - az) <= 1 && (x == ax || z == az) || Math.abs(x - bx) + Math.abs(z - bz) <= 1 && (x == bx || z == bz);
                // (on its own side only)
                gate &= i == 0 || k == 0 || i == nx * 3 || k == nz * 3;
                this.keep(x, z, x, z);
                if (hedge[i][k] && !gate) {
                    for (int y = 1; y <= 3; y++) {
                        this.set(x, G + y, z, HEDGE);
                    }
                    if (i % 3 == 0 && k % 3 == 0 && this.hash(x, 41, z) < 0.25D) {
                        this.set(x, G + 4, z, LEAF);
                    }
                } else {
                    this.set(x, G, z, this.hash(x, 42, z) < 0.25D ? "gravel" : this.hash(x, 42, z) < 0.5D ? "coarse_dirt" : "dirt_path");
                    if (gate) {
                        this.clear(x, G + 1, z, x, G + 3, z);
                        this.set(x, G + 4, z, HEDGE);
                    }
                }
            }
        }
        // the gates lead into a cell, whatever the maze came to
        for (int[] g : new int[][]{{ax, az, x0, z0, x1, z1}, {bx, bz, x0, z0, x1, z1}}) {
            int dx = g[0] == x1 ? -1 : g[0] == x0 ? 1 : 0;
            int dz = g[1] == z1 ? -1 : g[1] == z0 ? 1 : 0;
            for (int s = 1; s <= 2; s++) {
                this.clear(g[0] + dx * s, G + 1, g[1] + dz * s, g[0] + dx * s, G + 3, g[1] + dz * s);
            }
        }
        int mx = x0 + nx / 2 * 3 + 1;
        int mz = z0 + nz / 2 * 3 + 1;
        this.set(mx, G + 1, mz, "chest[facing=south]");
        this.set(mx + 1, G + 1, mz, "stone_brick_wall");
        this.set(mx + 1, G + 2, mz, "lantern");
        this.marks.add(new Mark(What.CHEST, new BlockPos(mx, G + 1, mz)));
    }

    /** Up the hill from between it and the castle. */
    private void hillStair() {
        this.level(-32, -21, -27, -14, G);
        this.steps(-31, -18, G, Direction.WEST, HILL - G, 1, false);
        for (int x = -56; x <= -52; x++) {
            for (int z = -19; z <= -17; z++) {
                this.level(x, z, HILL);
                this.set(x, HILL, z, this.pave(x, z));
                this.keep(x, z, x, z);
            }
        }
    }

    private static final int[][][] PATHS = {
            {{4, -6}, {-7, -5}, {-7, 14}, {2, 16}, {17, 16}, {18, 20}, {39, 20}, {59, 21}},
            {{5, -3}, {16, -2}, {17, 5}, {17, 16}},
            {{-7, -5}, {-9, -5}}, {{-7, -5}, {-7, -16}, {-29, -16}, {-29, -18}},
            {{-29, -18}, {-34, -25}, {-48, -26}},
            {{-20, 3}, {-20, 15}, {-26, 16}, {-46, 15}, {-58, 14}}, {{-20, 15}, {-22, 24}, {-27, 24}},
            {{-20, 15}, {-14, 18}, {-16, 30}}, {{-7, 14}, {-2, 20}, {-1, 32}},
            {{39, 37}, {30, 37}, {14, 33}}, {{39, 37}, {48, 35}, {51, 33}}, {{20, 20}, {18, -13}, {36, -16}, {50, -28}}, {{42, -18}, {58, -20}}
    };

    private void paths() {
        for (int[][] path : PATHS) {
            for (int i = 0; i + 1 < path.length; i++) {
                double far = Math.hypot(path[i + 1][0] - path[i][0], path[i + 1][1] - path[i][1]);
                for (double t = 0.0D; t <= far; t += 0.4D) {
                    double x = Mth.lerp(t / far, path[i][0], path[i + 1][0]);
                    double z = Mth.lerp(t / far, path[i][1], path[i + 1][1]);
                    for (int px = (int) Math.floor(x) - 1; px <= x + 2; px++) {
                        for (int pz = (int) Math.floor(z) - 1; pz <= z + 2; pz++) {
                            if (Math.hypot(px - x, pz - z) > 1.35D + this.hash(px, 51, pz) * 0.3D || !this.land(px, pz)) {
                                continue;
                            }
                            int y = this.top(px, pz);
                            String ground = this.get(px, y, pz);
                            if (ground.equals(TURF) && this.empty(px, y + 1, pz)) {
                                double h = this.hash(px, 52, pz);
                                this.set(px, y, pz, h < 0.55D ? "dirt_path" : h < 0.75D ? "gravel" : h < 0.9D ? "coarse_dirt" : "cobblestone");
                                this.keep(px, pz, px, pz);
                            } else if (ground.startsWith(WATER) && y == G && this.empty(px, y + 1, pz)) {
                                // a little bridge
                                this.set(px, y + 1, pz, O + "goldwillow_slab");
                                this.keep(px, pz, px, pz);
                            }
                        }
                    }
                }
            }
        }
        // the islands in the plaza: round beds edged with stone
        for (int[] bed : new int[][]{{11, -7, 3}, {-3, -9, 2}, {27, 20, 1}, {48, 20, 1}, {-24, 20, 2}, {2, 26, 3}, {-3, 30, 2}}) {
            for (int x = bed[0] - bed[2]; x <= bed[0] + bed[2]; x++) {
                for (int z = bed[1] - bed[2]; z <= bed[1] + bed[2]; z++) {
                    double d = Math.hypot(x - bed[0], z - bed[1]);
                    if (d > bed[2] + 0.3D || !this.land(x, z) || this.top(x, z) != G || !this.empty(x, G + 1, z) || this.get(x, G, z).startsWith(WATER)) {
                        continue;
                    }
                    boolean rim = d > bed[2] - 0.7D && bed[2] > 1;
                    this.keep(x, z, x, z);
                    if (rim) {
                        this.set(x, G + 1, z, "stone_brick_slab");
                    } else {
                        this.set(x, G, z, TURF);
                        this.set(x, G + 1, z, O + (this.hash(x, 53, z) < 0.5D ? "sunpetal" : "honeybell"));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the way up

    /** A ruined well on the terrace: through its shaft a vine hangs all the way to an islet in the sea; two rocks beside it to rest on. */
    private void well() {
        int x = WELL_X;
        int z = WELL_Z;
        this.level(x - 4, z - 4, x + 4, z + 4, LOW);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (!this.land(x + dx, z + dz) || Math.hypot(dx, dz) > 4.4D) {
                    continue;
                }
                this.set(x + dx, LOW, z + dz, this.pave(x + dx, z + dz));
                this.keep(x + dx, z + dz, x + dx, z + dz);
            }
        }
        // four pillars, two of them whole, and the beam the vine hangs from
        int[][] posts = {{-2, -2, 5}, {2, -2, 5}, {-2, 2, 5}, {2, 2, 2}};
        for (int[] p : posts) {
            for (int k = 1; k <= p[2]; k++) {
                this.set(x + p[0], LOW + k, z + p[1], k == 1 ? "chiseled_stone_bricks" : "stone_brick_wall");
            }
        }
        for (int i = -2; i <= 2; i++) {
            this.set(x + i, LOW + 6, z - 2, O + "stripped_goldwillow_log[axis=x]");
            if (i < 2) {
                this.set(x - 2, LOW + 6, z + i + 1, O + "stripped_goldwillow_log[axis=z]");
            }
            this.set(x + i, LOW + 6, z, O + "goldwillow_log[axis=x]");
            this.set(x + i, LOW + 7, z - 2, "stone_brick_slab");
            if (i < 1) {
                this.set(x + i, LOW + 7, z - 1, stair("stone_brick", Direction.SOUTH, false));
            }
        }
        this.set(x + 2, LOW + 5, z, O + "goldwillow_fence");
        for (int k = 1; k <= 4; k++) {
            this.set(x + 2, LOW + k, z, O + "goldwillow_fence");
        }
        this.set(x - 1, LOW + 5, z, "lantern[hanging=true]");
        int down = LOW + 5;
        int foot = SEA + 4;
        for (int y = down; y >= foot; y--) {
            this.set(x, y, z, y == foot ? O + "golden_vine[age=25]" : O + "golden_vine_plant");
        }
        // round the shaft no loose blocks; below the island it hangs free
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int y = LOW - 1; y > Y0; y--) {
                String there = this.get(x + side.getStepX(), y, z + side.getStepZ());
                if (there.equals("gravel") || there.equals("dirt")) {
                    this.set(x + side.getStepX(), y, z + side.getStepZ(), "andesite");
                }
            }
        }
        for (int[] rest : new int[][]{{1, 0, -18, 3}, {0, 1, -50, 3}}) {
            this.rest(x, z, rest[0], rest[1], rest[2], rest[3]);
        }
        this.islet(x, z, foot);
    }

    /** A rock beside the vine, its turf level with a foot on it. */
    private void rest(int x, int z, int dx, int dz, int y, int wide) {
        int cx = x + dx * (wide + 1);
        int cz = z + dz * (wide + 1);
        this.rock(cx, cz, y, wide + 0.4D, 5);
        // (right up to the vine)
        for (int i = 1; i <= wide; i++) {
            this.set(x + dx * i, y, z + dz * i, TURF);
            this.clear(x + dx * i, y + 1, z + dz * i, x + dx * i, y + 3, z + dz * i);
        }
        this.set(cx, y + 1, cz, "");
        this.set(cx + dz * 2, y + 1, cz + dx * 2, "lantern");
    }

    private void islet(int x, int z, int foot) {
        int y = foot - 1;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double d = Math.hypot(dx, dz) + this.wave(x + dx, z + dz, 4.0D, 61) * 1.3D;
                if (d > 8.2D) {
                    continue;
                }
                int up = d < 4.6D ? y : d < 6.2D ? y - 1 : d < 7.3D ? y - 2 : y - 3;
                for (int k = up; k >= Y0; k--) {
                    this.set(x + dx, k, z + dz, k == up && up > SEA - 1 ? TURF : k > up - 3 && up > SEA - 1 ? "dirt" : this.rock(x + dx, k, z + dz));
                }
                if (up <= SEA - 1) {
                    this.set(x + dx, up, z + dz, "sand");
                }
            }
        }
        // an old ring of stones, and a light to find it by at night
        int[][] ring = {{4, 0, 3}, {3, 3, 1}, {0, 4, 4}, {-3, 3, 2}, {-4, 0, 4}, {-3, -3, 3}, {0, -4, 1}, {3, -3, 4}};
        for (int[] s : ring) {
            int top = y;
            while (this.empty(x + s[0], top, z + s[1]) && top > SEA - 4) {
                top--;
            }
            for (int k = 1; k <= s[2]; k++) {
                this.set(x + s[0], top + k, z + s[1], k == s[2] && s[2] > 2 ? "chiseled_stone_bricks" : "stone_brick_wall");
            }
            if (s[2] == 4) {
                this.set(x + s[0], top + 5, z + s[1], "lantern");
            }
        }
        this.set(x + 1, y + 1, z, O + "golden_petals[flower_amount=3]");
        this.set(x - 1, y + 1, z + 1, O + "sunpetal");
        this.set(x - 2, y + 1, z - 1, O + "golden_grass");
        this.set(x + 1, y + 1, z + 2, O + "golden_grass");
        this.set(x + 2, y + 1, z - 2, O + "honeybell");
    }

    // ------------------------------------------------------------------------------------------------------------------ what grows

    private void tree(EdenTree kind, int x, int z, int height) {
        if (!this.land(x, z)) {
            return;
        }
        int y = this.top(x, z) + 1;
        TreeSketch sketch = kind.sketch(RandomSource.create(this.seed ^ x * 341873128712L ^ z * 132897987541L), height);
        var held = TreeSketch.held(sketch.cells);
        for (var cell : sketch.cells.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            int cx = BlockPos.getX(cell.getLongKey());
            int cy = BlockPos.getY(cell.getLongKey());
            int cz = BlockPos.getZ(cell.getLongKey());
            if (part == TreeSketch.LEAF) {
                byte far = held.get(cell.getLongKey());
                if (far > 0) {
                    this.add(x + cx, y + cy, z + cz, O + "goldwillow_leaves[distance=" + far + "]");
                }
            } else if (part != EdenTree.VEIL) {
                String wood = part == TreeSketch.WOOD ? "goldwillow_wood" : "goldwillow_log[axis=" + (part == TreeSketch.LOG_X ? "x]" : part == TreeSketch.LOG_Z ? "z]" : "y]");
                this.set(x + cx, y + cy, z + cz, O + wood);
                for (int k = cy - 1; cy == 0 && k > -6 && this.empty(x + cx, y + k, z + cz); k--) {
                    this.set(x + cx, y + k, z + cz, O + "goldwillow_wood");
                }
            }
        }
        // the vines last, from the leaves that came to be down to the ground
        long[] veils = sketch.cells.keySet().toLongArray();
        java.util.Arrays.sort(veils);
        List<int[]> hung = new ArrayList<>();
        for (long at : veils) {
            if (sketch.cells.get(at) == EdenTree.VEIL) {
                hung.add(new int[]{BlockPos.getX(at), BlockPos.getY(at), BlockPos.getZ(at)});
            }
        }
        hung.sort((a, b) -> b[1] - a[1]);
        for (int[] v : hung) {
            String over = this.get(x + v[0], y + v[1] + 1, z + v[2]);
            if ((over.startsWith(O + "goldwillow_leaves") || over.equals(O + "golden_vine_plant")) && this.empty(x + v[0], y + v[1], z + v[2])) {
                boolean on = sketch.cells.get(BlockPos.asLong(v[0], v[1] - 1, v[2])) == EdenTree.VEIL && this.empty(x + v[0], y + v[1] - 1, z + v[2]);
                this.set(x + v[0], y + v[1], z + v[2], O + (on ? "golden_vine_plant" : "golden_vine[age=25]"));
            }
        }
    }

    private void bush(int x, int z) {
        int y = this.top(x, z) + 1;
        double wide = 1.3D + this.hash(x, 71, z) * 1.3D;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int k = 0; k <= 2; k++) {
                    double d = Math.hypot(Math.hypot(dx, dz), k * 1.3D) + this.hash(x + dx, 72 + k, z + dz) * 0.7D;
                    if (d < wide && this.top(x + dx, z + dz) == y - 1 && (k == 0 || !this.empty(x + dx, y + k - 1, z + dz))) {
                        this.add(x + dx, y + k, z + dz, LEAF);
                    }
                }
            }
        }
    }

    private void trees() {
        this.tree(EdenTree.OLD_WILLOW, -60, -16, 15);
        this.tree(EdenTree.OLD_WILLOW, 20, 37, 16);
        int[][] some = {{-66, 5, 9}, {-60, 21, 8}, {-34, -45, 9}, {37, -19, 9}, {66, 0, 10}, {64, 12, 8}, {33, 44, 8}, {63, 27, 8}, {-22, 31, 8}};
        for (int[] t : some) {
            if (this.free(t[0], t[1])) {
                this.tree(EdenTree.GOLDWILLOW, t[0], t[1], t[2]);
            }
        }
        for (int[] t : new int[][]{{26, -5}, {52, -5}, {26, 11}, {52, 11}}) {
            this.set(t[0], G + 1, t[1], "");
            this.tree(EdenTree.GOLD_SCION, t[0], t[1], 6);
        }
        int grown = 0;
        for (int i = 0; i < 900 && grown < 60; i++) {
            int x = X0 + 6 + this.random.nextInt(X1 - X0 - 12);
            int z = Z0 + 6 + this.random.nextInt(Z1 - Z0 - 12);
            if (this.free(x, z) && this.free(x + 1, z) && this.free(x - 1, z) && this.free(x, z + 1) && this.free(x, z - 1) && this.empty(x, this.top(x, z) + 1, z)) {
                if (grown % 3 == 0) {
                    this.tree(EdenTree.GOLD_SCION, x, z, 4 + this.random.nextInt(3));
                } else {
                    this.bush(x, z);
                }
                grown++;
            }
        }
        // bees under the boughs of some
        int nests = 0;
        for (int i = 0; i < 4000 && nests < 5; i++) {
            int x = X0 + this.random.nextInt(X1 - X0);
            int z = Z0 + this.random.nextInt(Z1 - Z0);
            int y = G + this.random.nextInt(30);
            if (this.get(x, y, z).startsWith(O + "goldwillow_log") && this.empty(x, y, z + 1) && this.empty(x, y, z + 2)) {
                this.set(x, y, z + 1, "bee_nest[facing=south,honey_level=3]");
                this.marks.add(new Mark(What.BEES, new BlockPos(x, y, z + 1)));
                nests++;
            }
        }
        for (int i = 0, n = 0; i < 400 && n < 5; i++) {
            int x = -50 + this.random.nextInt(100);
            int z = -20 + this.random.nextInt(60);
            if (this.free(x, z) && this.empty(x, this.top(x, z) + 1, z)) {
                this.marks.add(new Mark(What.RABBIT, new BlockPos(x, this.top(x, z) + 1, z)));
                n++;
            }
        }
        this.marks.add(new Mark(What.ALLAY, new BlockPos(5, G + 3, 6)));
    }

    /** A small floating rock, {@code y} its turf. */
    private void rock(int cx, int cz, int y, double wide, int deep) {
        int r = Mth.ceil(wide);
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                double d = (Math.hypot(x - cx, z - cz) + this.wave(x, z, 3.0D, 77) * 0.6D) / wide;
                if (d > 1.0D) {
                    continue;
                }
                int down = (int) Math.round((1.0D - d) * deep + this.column(x, z, 78) * 1.5D) + 1;
                for (int k = 0; k <= down; k++) {
                    this.add(x, y - k, z, k == 0 ? TURF : k == 1 ? "dirt" : this.rock(x, y - k, z));
                }
                double h = this.hash(x, 79, z);
                if (h < 0.5D) {
                    this.add(x, y + 1, z, O + (h < 0.06D ? "sunpetal" : "golden_grass"));
                }
            }
        }
    }

    private void rocks() {
        int[][] all = {{-78, 14, 30, 4, 7}, {-76, -30, 38, 3, 6}, {-66, 42, 24, 4, 7}, {-38, 50, 32, 3, 5}, {76, 28, 26, 4, 8}, {78, -14, 40, 3, 5}, {70, 44, 14, 3, 5}, {-30, 46, 12, 4, 8},
                {8, 56, 20, 3, 5}, {44, 56, 24, 3, 6}, {-58, -52, 34, 4, 8}, {60, -50, 36, 4, 7}, {20, -58, 30, 3, 5}, {-20, -57, 22, 3, 6}};
        for (int[] r : all) {
            this.rock(r[0], r[1], r[2], r[3], r[4]);
            if (r[3] > 3) {
                int y = r[2] + 1;
                this.set(r[0], y, r[1], O + "goldwillow_log");
                this.set(r[0], y + 1, r[1], O + "goldwillow_log");
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int k = 1; k <= 3; k++) {
                            if (Math.abs(dx) + Math.abs(dz) + (k - 1) <= 3 - (this.hash(dx, k, dz) < 0.3D ? 1 : 0)) {
                                this.add(r[0] + dx, y + k, r[1] + dz, O + "goldwillow_leaves[distance=" + Math.max(1, Math.min(6, Math.abs(dx) + Math.abs(dz) + Math.max(0, k - 1))) + "]");
                            }
                        }
                    }
                }
            }
        }
    }

    /** No water stands beside nothing: a stone where its bank is missing. */
    private void contain() {
        for (int x = X0 + 1; x < X1; x++) {
            for (int z = Z0 + 1; z < Z1; z++) {
                for (int y = SEA + 20; y <= Y1; y++) {
                    if (!this.get(x, y, z).equals(WATER)) {
                        continue;
                    }
                    for (Direction side : Direction.values()) {
                        int px = x + side.getStepX();
                        int pz = z + side.getStepZ();
                        if (side == Direction.UP || y == G + 5 && Math.abs(x - 39) <= 1) {
                            continue;
                        }
                        String there = this.get(px, y + side.getStepY(), pz);
                        if (there.isEmpty() || there.endsWith("_slab") || there.endsWith("_wall") || there.contains("fence")) {
                            this.set(px, y + side.getStepY(), pz, this.hash(px, y, pz) < 0.5D ? "andesite" : "stone_bricks");
                        }
                    }
                }
            }
        }
    }

    private void growth() {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                if (!this.land(x, z)) {
                    continue;
                }
                int y = this.top(x, z);
                String here = this.get(x, y, z);
                if (here.equals(WATER) && this.empty(x, y + 1, z)) {
                    if (this.hash(x, 81, z) < 0.10D) {
                        this.set(x, y + 1, z, O + "golden_lily");
                    }
                    continue;
                }
                if (!here.equals(TURF) || !this.empty(x, y + 1, z)) {
                    continue;
                }
                double h = this.hash(x, 82, z);
                double thick = this.noise(x / 9.0D, 3.3D, z / 9.0D);
                double sun = this.noise(x / 7.0D, 11.3D, z / 7.0D);
                double bell = this.noise(x / 6.0D, 21.3D, z / 6.0D);
                boolean shade = false;
                for (int k = 3; k < 20 && !shade; k++) {
                    shade = this.get(x, y + k, z).startsWith(O + "goldwillow_leaves");
                }
                if (sun > 0.68D && h < 0.40D) {
                    this.set(x, y + 1, z, O + "sunpetal");
                } else if (bell > 0.70D && h < 0.36D) {
                    this.set(x, y + 1, z, O + "honeybell");
                } else if (shade && h > 0.62D) {
                    this.set(x, y + 1, z, O + "golden_petals[flower_amount=" + (1 + (int) (this.hash(x, 83, z) * 3.99D)) + ",facing=" + Direction.from2DDataValue((int) (this.hash(x, 84, z) * 4.0D)).getSerializedName() + "]");
                } else if (h < 0.12D + 0.55D * thick) {
                    if (h < 0.10D && this.empty(x, y + 2, z)) {
                        this.set(x, y + 1, z, O + "tall_golden_grass");
                        this.set(x, y + 2, z, O + "tall_golden_grass[half=upper]");
                    } else {
                        this.set(x, y + 1, z, O + "golden_grass");
                    }
                }
            }
        }
    }

    private static boolean stony(String name) {
        return switch (name) {
            case "stone_bricks", "cracked_stone_bricks", "andesite", "cobblestone", "stone", "cobbled_deepslate", "tuff", "granite", "brown_terracotta", "packed_mud" -> true;
            default -> false;
        };
    }

    /** Ivy on the walls and cliffs, in curtains that begin somewhere and hang down. */
    private void ivy() {
        for (int x = X0 + 1; x < X1; x++) {
            for (int z = Z0 + 1; z < Z1; z++) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int left = 0;
                    for (int y = COURT + 44; y > G - 34; y--) {
                        int wx = x + side.getStepX();
                        int wz = z + side.getStepZ();
                        boolean wall = this.empty(x, y, z) && stony(this.get(wx, y, wz));
                        if (!wall) {
                            left = this.empty(x, y, z) ? Math.min(left, 1) : 0;
                            if (left == 0) {
                                continue;
                            }
                        }
                        if (wall && left == 0 && this.hash(x * 4 + side.get2DDataValue(), y, z) < 0.05D && this.noise(x / 5.0D, y / 9.0D, z / 5.0D) > 0.60D) {
                            left = 2 + (int) (this.hash(x, y + 300, z) * 9.0D);
                        }
                        if (left > 0) {
                            if (wall) {
                                this.set(x, y, z, O + "golden_ivy[" + side.getSerializedName() + "=true]");
                            }
                            left--;
                        }
                    }
                }
            }
        }
    }

    /** Vines and roots from the edges and the underside. */
    private void roots() {
        for (int x = X0 + 1; x < X1; x++) {
            for (int z = Z0 + 1; z < Z1; z++) {
                if (!this.land(x, z) || Math.abs(x - WELL_X) < 3 && Math.abs(z - WELL_Z) < 3) {
                    continue;
                }
                int y = G;
                while (y > -30 && !this.empty(x, y, z)) {
                    y--;
                }
                if (this.top(x, z) < y || y <= -30) {
                    continue;
                }
                double rim = this.edge(x, z);
                double h = this.hash(x, 91, z);
                double thick = this.noise(x / 6.0D, 41.5D, z / 6.0D);
                if (h < (rim < 0.06D ? (thick > 0.58D ? 0.30D : 0.03D) : 0.02D)) {
                    int n = 2 + (int) (this.hash(x, 92, z) * (rim < 0.06D ? 15.0D : 7.0D));
                    for (int k = 0; k < n && this.empty(x, y - k, z); k++) {
                        this.set(x, y - k, z, O + (k == n - 1 || !this.empty(x, y - k - 1, z) ? "golden_vine[age=25]" : "golden_vine_plant"));
                    }
                } else if (h > 0.975D) {
                    this.set(x, y, z, "hanging_roots");
                }
                // over the rim
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int px = x + side.getStepX();
                    int pz = z + side.getStepZ();
                    if (this.land(px, pz) || this.hash(px, 93, pz) > (this.noise(px / 5.0D, 51.5D, pz / 5.0D) > 0.56D ? 0.50D : 0.08D)) {
                        continue;
                    }
                    int t = this.top(x, z);
                    int n = 2 + (int) (this.hash(px, 94, pz) * 11.0D);
                    for (int k = 0; k < n; k++) {
                        if (this.empty(px, t - k, pz) && !this.empty(x, t - k, z) && !this.get(x, t - k, z).startsWith(O + "golden_vine") && !this.get(x, t - k, z).startsWith(WATER)) {
                            this.set(px, t - k, pz, O + "golden_ivy[" + side.getOpposite().getSerializedName() + "=true]");
                        }
                    }
                }
            }
        }
    }

    /** What hangs from nothing (something took the place of what held it) is taken away, and a chain that lost its end gets one. */
    private void loose() {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                for (int y = Y1 - 1; y > Y0; y--) {
                    if (!this.get(x, y, z).startsWith(O + "golden_vine")) {
                        continue;
                    }
                    String over = this.get(x, y + 1, z);
                    boolean thin = over.isEmpty() || over.contains("_wall") || over.contains("fence") || over.contains("bars") || over.contains("half=top") || over.contains("type=top") || over.contains("golden_ivy")
                            || over.contains("grass") || over.contains("petal") || over.contains("honeybell") || over.contains("lily") || over.contains("lantern") || over.contains("lume") || over.startsWith(WATER);
                    if (thin) {
                        this.set(x, y, z, "");
                    } else if (!this.get(x, y - 1, z).startsWith(O + "golden_vine")) {
                        this.set(x, y, z, O + "golden_vine[age=25]");
                    }
                }
            }
        }
    }

    /** Whether the foot of the islet goes on down there to the floor of the sea. */
    public boolean stands(int x, int z) {
        return !this.empty(x, Y0, z);
    }
}
