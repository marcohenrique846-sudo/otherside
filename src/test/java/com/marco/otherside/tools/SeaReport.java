package com.marco.otherside.tools;

import com.marco.otherside.eden.EdenLand;

/** 1.107.0: how much of the Eden is ocean, and how many of the Secret Garden's places (one try for each region) would do. */
public final class SeaReport {
    public static void main(String[] args) {
        int spacing = Integer.parseInt(args[0]);
        int far = Integer.parseInt(args[1]);
        int ok = 0;
        int tried = 0;
        int sea = 0;
        int dry = 0;
        java.util.Random random = new java.util.Random(4L);
        for (long seed = 1; seed <= 3; seed++) {
            EdenLand land = new EdenLand(seed);
            for (int rx = -8; rx < 8; rx++) {
                for (int rz = -8; rz < 8; rz++) {
                    int x = (rx * spacing + random.nextInt(spacing * 2 / 3)) * 16 + 8;
                    int z = (rz * spacing + random.nextInt(spacing * 2 / 3)) * 16 + 8;
                    tried++;
                    sea += land.kindAt(x, z) == EdenLand.Kind.OCEAN ? 1 : 0;
                    dry += land.top(x, z) > EdenLand.SEA ? 1 : 0;
                    boolean all = true;
                    for (int ring = 0; all && ring <= far; ring += 21) {
                        int n = Math.max(1, ring * 6 / 21);
                        for (int i = 0; all && i < n; i++) {
                            double a = Math.PI * 2.0D * i / n;
                            all = land.top(x + (int) (Math.cos(a) * ring), z + (int) (Math.sin(a) * ring)) < EdenLand.SEA;
                        }
                    }
                    ok += all ? 1 : 0;
                }
            }
        }
        double side = spacing * 16;
        System.out.printf("spacing %d far %d: ocean %.1f%%, dry %.1f%%, %d of %d places do; one in %.0f x %.0f blocks%n", spacing, far, sea * 100.0 / tried, dry * 100.0 / tried, ok, tried, Math.sqrt(tried * side * side / Math.max(1, ok)), Math.sqrt(tried * side * side / Math.max(1, ok)));
    }
}
