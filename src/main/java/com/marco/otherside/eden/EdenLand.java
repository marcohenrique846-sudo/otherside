package com.marco.otherside.eden;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

/**
 * 1.104.0: the shape of the Crimson Eden's land, worked out from the world's seed: wide seas at {@link #SEA}, and over them land as
 * wild as the Nether's (overhangs, arches, hanging shelves, pillars out of the water, floating shoulders of rock), but with no roof:
 * from {@link #TOP} up there is only sky. Knows nothing of the world or its blocks, so that it can be looked at by itself.
 */
public final class EdenLand {

    /** The first block over the water. */
    public static final int SEA = 40;
    /** No rock from here up. */
    public static final int TOP = 136;
    public static final int HEIGHT = 256;
    /** The density is worked out at the corners of cubes of this many blocks, and smooth between them. */
    private static final int CELL = 4;
    private static final int LAYERS = TOP / CELL + 1;

    /** What grows where; the biomes ({@link EdenBiomeSource}) are these. */
    public enum Kind {
        FOREST, GROVE, MEADOW, SHALLOWS
    }

    private final ImprovedNoise[] land;
    private final ImprovedNoise[] wild;
    private final ImprovedNoise[] kind;
    private final ImprovedNoise[] rock;
    private final ImprovedNoise[] cave;
    private final ImprovedNoise[] pillar;
    private final ImprovedNoise[] shelf;
    private final ImprovedNoise[] band;

    public EdenLand(long seed) {
        RandomSource random = RandomSource.create(seed ^ 0xEDE7_1104L);
        this.land = octaves(random, 4);
        this.wild = octaves(random, 2);
        this.kind = octaves(random, 3);
        this.rock = octaves(random, 4);
        this.cave = octaves(random, 2);
        this.pillar = octaves(random, 2);
        this.shelf = octaves(random, 2);
        this.band = octaves(random, 2);
    }

    private static ImprovedNoise[] octaves(RandomSource random, int n) {
        ImprovedNoise[] all = new ImprovedNoise[n];
        for (int i = 0; i < n; i++) {
            all[i] = new ImprovedNoise(random);
        }
        return all;
    }

    /** About -1..1, seldom past 0.6. */
    private static double sum(ImprovedNoise[] noise, double x, double y, double z) {
        double all = 0.0D;
        double size = 1.0D;
        double total = 0.0D;
        for (ImprovedNoise n : noise) {
            all += n.noise(x, y, z) * size;
            total += size;
            x *= 2.03D;
            y *= 2.03D;
            z *= 2.03D;
            size *= 0.5D;
        }
        return all / total * 1.5D;
    }

    private static double ramp(double low, double high, double v) {
        return Mth.smoothstep(Mth.clamp((v - low) / (high - low), 0.0D, 1.0D));
    }

    // ------------------------------------------------------------------------------------------------------------------ as seen from above

    /** Below 0 the sea, above it land, the higher the farther from the shore. */
    public double inland(double x, double z) {
        return sum(this.land, x / 330.0D, 0.0D, z / 330.0D) + 0.055D;
    }

    private static final double[][] RISE = {{-0.60, 14}, {-0.32, 20}, {-0.16, 33}, {-0.07, 38.2}, {0.015, 40.8}, {0.06, 46}, {0.13, 49}, {0.17, 59}, {0.27, 63}, {0.32, 75},
            {0.44, 79}, {0.52, 91}};

    /** How high the land would be were it not wild. */
    private static double rise(double inland) {
        if (inland <= RISE[0][0]) {
            return RISE[0][1];
        }
        for (int i = 1; i < RISE.length; i++) {
            if (inland <= RISE[i][0]) {
                return Mth.lerp((inland - RISE[i - 1][0]) / (RISE[i][0] - RISE[i - 1][0]), RISE[i - 1][1], RISE[i][1]);
            }
        }
        return RISE[RISE.length - 1][1];
    }

    /** 0 calm .. 1 as wild as the Nether. */
    private double wildness(double x, double z, double inland) {
        double w = ramp(-0.22D, 0.20D, sum(this.wild, x / 210.0D, 0.0D, z / 210.0D));
        // the shores and shallows are calm, but for a rock here and there
        return Mth.lerp(ramp(-0.10D, 0.14D, inland), w * w * 0.55D, 0.25D + 0.75D * w);
    }

    public Kind kindAt(int x, int z) {
        double inland = this.inland(x, z);
        if (inland < 0.035D) {
            return Kind.SHALLOWS;
        }
        double k = sum(this.kind, x / 260.0D, 0.0D, z / 260.0D);
        return k > 0.13D ? Kind.GROVE : k < -0.24D ? Kind.MEADOW : Kind.FOREST;
    }

    // ------------------------------------------------------------------------------------------------------------------ the rock

    /** All that is the same from top to bottom of a column. */
    private record Column(double x, double z, double rise, double wild, double slope, double strong, double shelf, double pillar, double tall, double fold) {
    }

    private Column above(double x, double z) {
        double inland = this.inland(x, z);
        double wild = this.wildness(x, z, inland);
        double pillar = sum(this.pillar, x / 46.0D, 0.0D, z / 46.0D);
        double tall = 66.0D + 46.0D * sum(this.shelf, x / 120.0D, 7.5D, z / 120.0D);
        double slope = 1.0D / Mth.lerp(wild, 12.0D, 30.0D);
        return new Column(x, z, rise(inland), wild, slope, Mth.lerp(wild, 0.34D, 2.05D), (slope * 3.9D + 0.22D * wild) * ramp(-0.02D, 0.09D, inland), pillar, tall,
                sum(this.shelf, x / 90.0D, 0.0D, z / 90.0D) * 2.2D);
    }

    /** Above 0: rock. */
    private double density(Column c, int y) {
        if (y <= 2) {
            return 1.0D;
        }
        double rock = sum(this.rock, c.x / 88.0D, y / 46.0D, c.z / 88.0D);
        double d = (c.rise - y) * c.slope + rock * c.strong;
        // shelves: the rock sticks out at some heights and is eaten away between them: terraces to walk on, with cliffs between
        d += Math.cos((y / 19.0D + c.fold) * Math.PI * 2.0D) * c.shelf;
        // pillars, slender in the middle, some of them standing in the sea
        double foot = 0.40D + 0.10D * Mth.square((y - c.tall * 0.62D) / 30.0D) * (y > c.tall * 0.62D ? -1.0D : -0.6D);
        double up = ramp(c.tall + 4.0D, c.tall - 6.0D, y);
        d = Math.max(d, Math.min((c.pillar - foot + rock * 0.22D) * 9.0D, 1.0D) * up - (1.0D - up));
        // caves: wide, and open to the cliffs
        if (y > 6) {
            double hollow = sum(this.cave, c.x / 52.0D, y / 27.0D, c.z / 52.0D);
            d = Math.min(d, (0.36D + 0.25D * ramp(14.0D, 6.0D, y) - hollow) * 7.0D);
        }
        // nothing up where one falls in
        return d - ramp(TOP - 26.0D, TOP - 4.0D, y) * 2.6D;
    }

    private void corner(int x, int z, double[] out, int at) {
        Column c = this.above(x, z);
        for (int i = 0; i < LAYERS; i++) {
            out[at + i] = this.density(c, i * CELL);
        }
    }

    /** Which blocks of a chunk are rock: {@code out[(x * 16 + z) * TOP + y]}. */
    public void fill(int chunkX, int chunkZ, boolean[] out) {
        int n = 16 / CELL + 1;
        double[] corners = new double[n * n * LAYERS];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                this.corner(chunkX * 16 + i * CELL, chunkZ * 16 + j * CELL, corners, (i * n + j) * LAYERS);
            }
        }
        double[] line = new double[LAYERS];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int a = (x / CELL * n + z / CELL) * LAYERS;
                line(corners, a, a + LAYERS, a + n * LAYERS, a + (n + 1) * LAYERS, (x % CELL) / (double) CELL, (z % CELL) / (double) CELL, line);
                rock(line, out, (x * 16 + z) * TOP);
            }
        }
    }

    private static void line(double[] corners, int a, int b, int c, int d, double tx, double tz, double[] out) {
        for (int i = 0; i < LAYERS; i++) {
            out[i] = Mth.lerp(tx, Mth.lerp(tz, corners[a + i], corners[b + i]), Mth.lerp(tz, corners[c + i], corners[d + i]));
        }
    }

    /** A column's rock, without crumbs: nothing thinner than three blocks hangs in the air. */
    private static void rock(double[] line, boolean[] out, int at) {
        int from = -1;
        for (int y = 0; y < TOP; y++) {
            out[at + y] = solid(line, y);
            if (out[at + y]) {
                from = from < 0 ? y : from;
            } else {
                if (from > SEA && y - from < 3) {
                    java.util.Arrays.fill(out, at + from, at + y, false);
                }
                from = -1;
            }
        }
    }

    private static boolean solid(double[] line, int y) {
        int i = y / CELL;
        return i + 1 < LAYERS && Mth.lerp((y % CELL) / (double) CELL, line[i], line[i + 1]) > 0.0D;
    }

    /** One column of it, without its chunk. */
    public boolean[] column(int x, int z) {
        int x0 = Math.floorDiv(x, CELL) * CELL;
        int z0 = Math.floorDiv(z, CELL) * CELL;
        double[] corners = new double[4 * LAYERS];
        this.corner(x0, z0, corners, 0);
        this.corner(x0, z0 + CELL, corners, LAYERS);
        this.corner(x0 + CELL, z0, corners, 2 * LAYERS);
        this.corner(x0 + CELL, z0 + CELL, corners, 3 * LAYERS);
        double[] line = new double[LAYERS];
        line(corners, 0, LAYERS, 2 * LAYERS, 3 * LAYERS, (x - x0) / (double) CELL, (z - z0) / (double) CELL, line);
        boolean[] out = new boolean[TOP];
        rock(line, out, 0);
        return out;
    }

    /** The first free block over the highest rock at {@code (x, z)} (below {@link #SEA}: under water). */
    public int top(int x, int z) {
        boolean[] rock = this.column(x, z);
        int y = TOP - 1;
        while (y > 0 && !rock[y]) {
            y--;
        }
        return y + 1;
    }

    /** The layers of the cliffs: 0..1, bent a little from place to place. */
    public double layer(int x, int y, int z) {
        double bend = sum(this.band, x / 130.0D, 0.0D, z / 130.0D) * 9.0D + sum(this.band, x / 23.0D, 31.0D, z / 23.0D) * 1.4D;
        return Mth.frac((y + bend) / 29.0D);
    }

    /** A slow noise for what lies in patches on the ground (about -1..1). */
    public double patch(double x, double z, double size, double salt) {
        return sum(this.band, x / size + salt, salt * 3.1D, z / size);
    }
}
