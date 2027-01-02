package com.marco.otherside.eden;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

/**
 * 1.104.0: the shape of the Crimson Eden's land, worked out from the world's seed: wide seas at {@link #SEA}, and over them land as
 * wild as the Nether's (overhangs, arches, hanging shelves, pillars out of the water, floating shoulders of rock), but with no roof:
 * from {@link #TOP} up there is only sky. Since 1.105.0 there are caves under it, dry ones even below the sea, and the Ember Fen: low red
 * swamps full of ponds, with cliffs round them. Knows nothing of the world or its blocks, so that it can be looked at by itself.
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
        FOREST, GROVE, MEADOW, SHALLOWS, EMBER, OCEAN
    }

    /** What is at a place: open (air, or water below {@link #SEA}), rock, or a cave, which is dry at any depth. */
    public static final byte OPEN = 0;
    public static final byte ROCK = 1;
    public static final byte CAVE = 2;

    /** Nothing is hollowed out from here down. */
    private static final int FLOOR = 7;
    /** How much rock there has to be between a dry cave and the water. */
    private static final double WALL = 1.0D;

    private final ImprovedNoise[] land;
    private final ImprovedNoise[] wild;
    private final ImprovedNoise[] kind;
    private final ImprovedNoise[] rock;
    private final ImprovedNoise[] cave;
    private final ImprovedNoise[] pillar;
    private final ImprovedNoise[] shelf;
    private final ImprovedNoise[] band;
    // (made after all the others, so that the land of 1.104.0 stays as it was)
    private final ImprovedNoise[] ember;
    private final ImprovedNoise[] tunnel;
    private final ImprovedNoise[] across;
    private final ImprovedNoise[] hall;
    private final ImprovedNoise[] ocean;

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
        this.ember = octaves(random, 3);
        this.tunnel = octaves(random, 2);
        this.across = octaves(random, 2);
        this.hall = octaves(random, 2);
        this.ocean = octaves(random, 2);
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
        // (1.107.0: and far apart, where a slower noise is high, oceans)
        double ocean = ramp(0.14D, 0.36D, sum(this.ocean, x / 760.0D, 0.0D, z / 760.0D));
        return sum(this.land, x / 330.0D, 0.0D, z / 330.0D) * (1.0D - 0.55D * ocean) + 0.055D - 0.80D * ocean;
    }

    private static final double[][] RISE = {{-0.95, 8}, {-0.60, 14}, {-0.32, 20}, {-0.16, 33}, {-0.07, 38.2}, {0.015, 40.8}, {0.06, 46}, {0.13, 49}, {0.17, 59}, {0.27, 63}, {0.32, 75},
            {0.44, 79}, {0.52, 91}};

    /** Out from here it is the ocean: some twenty blocks of water. */
    private static final double DEEP = -0.30D;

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
        // (1.107.0: and the open sea has none)
        return Mth.lerp(ramp(-0.10D, 0.14D, inland), w * w * 0.55D * ramp(-0.44D, -0.26D, inland), 0.25D + 0.75D * w);
    }

    /** Where the fens are, and how much they are. */
    private double ember(double x, double z) {
        return sum(this.ember, x / 290.0D, 0.0D, z / 290.0D);
    }

    public Kind kindAt(int x, int z) {
        double inland = this.inland(x, z);
        if (inland < DEEP) {
            return Kind.OCEAN;
        }
        if (inland < 0.035D) {
            return Kind.SHALLOWS;
        }
        if (inland > 0.05D && this.ember(x, z) > 0.17D) {
            return Kind.EMBER;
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
        double pillar = sum(this.pillar, x / 46.0D, 0.0D, z / 46.0D) - ramp(-0.24D, -0.36D, inland); // (1.107.0: none in the open sea)
        double tall = 66.0D + 46.0D * sum(this.shelf, x / 120.0D, 7.5D, z / 120.0D);
        double slope = 1.0D / Mth.lerp(wild, 12.0D, 30.0D);
        double rise = rise(inland);
        double flat = 1.0D;
        // the fens: low and even, a pond at every few steps, and the land round them falls down to them in cliffs
        double fen = ramp(0.11D, 0.20D, this.ember(x, z)) * ramp(0.03D, 0.08D, inland);
        if (fen > 0.0D) {
            double pond = sum(this.hall, x / 31.0D, 0.5D, z / 31.0D);
            rise = Mth.lerp(fen, rise, 41.6D + Mth.clamp(pond * 11.0D, -5.5D, 2.6D));
            wild *= 1.0D - 0.9D * fen;
            slope = Mth.lerp(fen, slope, 1.0D / 9.0D);
            flat = 1.0D - 0.92D * fen;
        }
        return new Column(x, z, rise, wild, slope, Mth.lerp(wild, 0.34D, 2.05D) * (0.3D + 0.7D * flat), (slope * 3.9D + 0.22D * wild) * ramp(-0.02D, 0.09D, inland) * flat, pillar, tall,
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

    /** What is worked out at each corner: the rock, and three fields the caves are made of. */
    private static final int FIELDS = 4;

    private void corner(int x, int z, double[] out, int at) {
        Column c = this.above(x, z);
        for (int i = 0; i < LAYERS; i++) {
            int y = i * CELL;
            out[at + i] = this.density(c, y);
            // two slow noises: where both are near nothing, a tunnel winds on and on; and a third, high where the halls are
            out[at + LAYERS + i] = sum(this.tunnel, x / 74.0D, y / 40.0D, z / 74.0D);
            out[at + 2 * LAYERS + i] = sum(this.across, x / 74.0D, y / 31.0D, z / 74.0D);
            out[at + 3 * LAYERS + i] = sum(this.hall, x / 66.0D, y / 25.0D + 40.0D, z / 66.0D);
        }
    }

    /** What is where in a chunk: {@code out[(x * 16 + z) * TOP + y]} is {@link #OPEN}, {@link #ROCK} or {@link #CAVE}. */
    public void fill(int chunkX, int chunkZ, byte[] out) {
        int n = 16 / CELL + 1;
        int size = FIELDS * LAYERS;
        double[] corners = new double[n * n * size];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                this.corner(chunkX * 16 + i * CELL, chunkZ * 16 + j * CELL, corners, (i * n + j) * size);
            }
        }
        double[] line = new double[size];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int a = (x / CELL * n + z / CELL) * size;
                line(corners, a, a + size, a + n * size, a + (n + 1) * size, (x % CELL) / (double) CELL, (z % CELL) / (double) CELL, line);
                rock(line, out, (x * 16 + z) * TOP);
            }
        }
    }

    private static void line(double[] corners, int a, int b, int c, int d, double tx, double tz, double[] out) {
        for (int i = 0; i < out.length; i++) {
            out[i] = Mth.lerp(tx, Mth.lerp(tz, corners[a + i], corners[b + i]), Mth.lerp(tz, corners[c + i], corners[d + i]));
        }
    }

    /** A column's rock, without crumbs: nothing thinner than three blocks hangs in the air. */
    private static void rock(double[] line, byte[] out, int at) {
        int from = -1;
        for (int y = 0; y < TOP; y++) {
            double d = field(line, 0, y);
            out[at + y] = d <= 0.0D ? OPEN : y >= FLOOR && hollow(line, y, d) ? CAVE : ROCK;
            if (out[at + y] == ROCK) {
                from = from < 0 ? y : from;
            } else {
                if (from > SEA && y - from < 3) {
                    java.util.Arrays.fill(out, at + from, at + y, out[at + y]);
                }
                from = -1;
            }
        }
    }

    /** Whether the rock there, {@code d} thick, is hollowed out by a cave. */
    private static boolean hollow(double[] line, int y, double d) {
        // below the sea, and a little over it, a cave never comes near the water; higher up it may open in a hillside
        if (d < WALL * ramp(SEA + 7, SEA + 2, y)) {
            return false;
        }
        double low = ramp(FLOOR - 1, FLOOR + 7, y);
        double a = field(line, 1, y);
        double b = field(line, 2, y);
        double wide = 0.104D * low;
        // (the halls lie deep: near the top they would only break the land up)
        return a * a + b * b < wide * wide || field(line, 3, y) > 0.30D + 0.3D * (1.0D - low) + 0.5D * ramp(SEA - 2, SEA + 22, y);
    }

    private static double field(double[] line, int which, int y) {
        int i = y / CELL;
        return i + 1 < LAYERS ? Mth.lerp((y % CELL) / (double) CELL, line[which * LAYERS + i], line[which * LAYERS + i + 1]) : -1.0D;
    }

    /** One column of it, without its chunk. */
    public byte[] column(int x, int z) {
        int x0 = Math.floorDiv(x, CELL) * CELL;
        int z0 = Math.floorDiv(z, CELL) * CELL;
        int size = FIELDS * LAYERS;
        double[] corners = new double[4 * size];
        this.corner(x0, z0, corners, 0);
        this.corner(x0, z0 + CELL, corners, size);
        this.corner(x0 + CELL, z0, corners, 2 * size);
        this.corner(x0 + CELL, z0 + CELL, corners, 3 * size);
        double[] line = new double[size];
        line(corners, 0, size, 2 * size, 3 * size, (x - x0) / (double) CELL, (z - z0) / (double) CELL, line);
        byte[] out = new byte[TOP];
        rock(line, out, 0);
        return out;
    }

    /** The first free block over the highest rock at {@code (x, z)} (below {@link #SEA}: under water). */
    public int top(int x, int z) {
        byte[] rock = this.column(x, z);
        int y = TOP - 1;
        while (y > 0 && rock[y] != ROCK) {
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
