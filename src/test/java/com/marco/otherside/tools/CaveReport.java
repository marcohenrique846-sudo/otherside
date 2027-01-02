package com.marco.otherside.tools;

import com.marco.otherside.eden.EdenLand;

import java.util.stream.IntStream;

/** 1.107.0: how much of the Eden's caves can be walked into from the open air, place by place (./gradlew caveReport). */
public final class CaveReport {
    public static void main(String[] args) {
        int size = 176;
        IntStream.range(0, 24).parallel().mapToObj(n -> {
            EdenLand land = new EdenLand(20261231L + n / 12);
            int x0 = (n % 12 % 4 - 2) * 600 - size / 2;
            int z0 = (n % 12 / 4 - 1) * 600 - size / 2;
            byte[] all = new byte[size * size * EdenLand.TOP];
            int cave = 0;
            int dry = 0;
            int sea = 0;
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    byte[] column = land.column(x0 + x, z0 + z);
                    System.arraycopy(column, 0, all, (x * size + z) * EdenLand.TOP, EdenLand.TOP);
                    for (int y = 0; y < EdenLand.TOP; y++) {
                        cave += column[y] == EdenLand.CAVE ? 1 : 0;
                    }
                    int y = EdenLand.TOP - 1;
                    while (y > 0 && column[y] != EdenLand.ROCK) {
                        y--;
                    }
                    dry += y >= EdenLand.SEA ? 1 : 0;
                    sea += land.kindAt(x0 + x, z0 + z) == EdenLand.Kind.OCEAN ? 1 : 0;
                }
            }
            int[] sides = {EdenLand.TOP, -EdenLand.TOP, size * EdenLand.TOP, -size * EdenLand.TOP, 1, -1};
            boolean[] seen = new boolean[all.length];
            int[] queue = new int[cave + 1];
            int tail = 0;
            int wet = 0;
            for (int head = -1; head < tail; head++) {
                if (head < 0) {
                    for (int at = 0; at < all.length; at++) {
                        if (all[at] == EdenLand.CAVE && inside(at, size)) {
                            for (int side : sides) {
                                wet += all[at + side] == EdenLand.OPEN && (at + side) % EdenLand.TOP < EdenLand.SEA ? 1 : 0;
                                if (all[at + side] == EdenLand.OPEN && !seen[at]) {
                                    seen[at] = true;
                                    queue[tail++] = at;
                                }
                            }
                        }
                    }
                } else if (inside(queue[head], size)) {
                    for (int side : sides) {
                        int to = queue[head] + side;
                        if (!seen[to] && all[to] == EdenLand.CAVE) {
                            seen[to] = true;
                            queue[tail++] = to;
                        }
                    }
                }
                if (head + 1 == tail) {
                    break;
                }
            }
            return String.format("place %2d at %5d %5d: dry %3d%%, ocean %3d%%, caves %6d, open to the air %3d%%, cells by water %d", n, x0, z0, dry * 100 / size / size, sea * 100 / size / size, cave, tail * 100L / Math.max(1, cave), wet);
        }).forEachOrdered(System.out::println);
    }

    private static boolean inside(int at, int size) {
        int x = at / EdenLand.TOP / size;
        int z = at / EdenLand.TOP % size;
        int y = at % EdenLand.TOP;
        return x > 0 && z > 0 && y > 0 && x < size - 1 && z < size - 1 && y < EdenLand.TOP - 1;
    }
}
