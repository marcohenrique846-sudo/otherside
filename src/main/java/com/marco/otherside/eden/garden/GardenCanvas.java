package com.marco.otherside.eden.garden;

import it.unimi.dsi.fastutil.objects.Object2ShortOpenHashMap;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.107.0: the blocks of the Secret Garden before they are in the world: a grid of names (as a command would write them:
 * {@code stone_brick_stairs[facing=east]}), so that it can be drawn and walked through without the game.
 */
public class GardenCanvas {

    public static final int X0 = -84;
    public static final int X1 = 83;
    public static final int Z0 = -62;
    public static final int Z1 = 61;
    public static final int Y0 = -98;
    public static final int Y1 = 120;
    private static final int XS = X1 - X0 + 1;
    private static final int ZS = Z1 - Z0 + 1;
    private static final int YS = Y1 - Y0 + 1;

    /** 0 is nothing: what is in the world there stays. */
    private final short[] cells = new short[XS * ZS * YS];
    private final Object2ShortOpenHashMap<String> index = new Object2ShortOpenHashMap<>();
    public final List<String> names = new ArrayList<>();
    protected final long seed;

    public GardenCanvas(long seed) {
        this.seed = seed;
        this.index.defaultReturnValue((short) -1);
        this.names.add("");
        this.index.put("", (short) 0);
    }

    private static boolean in(int x, int y, int z) {
        return x >= X0 && x <= X1 && z >= Z0 && z <= Z1 && y >= Y0 && y <= Y1;
    }

    private static int at(int x, int y, int z) {
        return ((x - X0) * ZS + z - Z0) * YS + y - Y0;
    }

    public int id(int x, int y, int z) {
        return in(x, y, z) ? this.cells[at(x, y, z)] : 0;
    }

    public String get(int x, int y, int z) {
        return this.names.get(this.id(x, y, z));
    }

    public boolean empty(int x, int y, int z) {
        return this.id(x, y, z) == 0;
    }

    /** {@code name} ({@code ""}: nothing). */
    public void set(int x, int y, int z, String name) {
        if (!in(x, y, z)) {
            return;
        }
        short i = this.index.getShort(name);
        if (i < 0) {
            i = (short) this.names.size();
            this.names.add(name);
            this.index.put(name, i);
        }
        this.cells[at(x, y, z)] = i;
    }

    /** Only where there is nothing yet. */
    public boolean add(int x, int y, int z, String name) {
        if (!this.empty(x, y, z)) {
            return false;
        }
        this.set(x, y, z, name);
        return true;
    }

    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    this.set(x, y, z, "");
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ chance, the same at the same place

    public double hash(int x, int y, int z) {
        long h = this.seed ^ x * 73428767L ^ y * 912931L ^ z * 42317861L;
        h = (h ^ h >>> 15) * 0x2545F4914F6CDD1DL;
        h ^= h >>> 29;
        h *= 0x9E3779B97F4A7C15L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Smooth, 0..1. */
    public double noise(double x, double y, double z) {
        int i = Mth.floor(x);
        int j = Mth.floor(y);
        int k = Mth.floor(z);
        double u = Mth.smoothstep(x - i);
        double v = Mth.smoothstep(y - j);
        double w = Mth.smoothstep(z - k);
        double sum = 0.0D;
        for (int c = 0; c < 8; c++) {
            int a = c & 1;
            int b = c >> 1 & 1;
            int d = c >> 2;
            sum += this.hash(i + a, j + b, k + d) * (a == 0 ? 1 - u : u) * (b == 0 ? 1 - v : v) * (d == 0 ? 1 - w : w);
        }
        return sum;
    }

    /** -1..1. */
    public double wave(double x, double z, double size, int salt) {
        return this.noise(x / size + salt * 17.31D, salt * 5.7D, z / size - salt * 9.13D) * 2.0D - 1.0D;
    }
}
