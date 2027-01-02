package com.marco.otherside.tools;

import com.marco.otherside.eden.garden.SecretGardenPlan;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** 1.107.0: writes the Secret Garden's plan to build/garden/plan.bin, to be drawn by tools/garden_report.py. */
public final class GardenReport {
    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0], "build", "garden");
        write(1107L, dir);
        // (and others, for tools/garden_walk.py: what one seed has open another may have shut)
        java.util.stream.LongStream.rangeClosed(1L, Long.parseLong(args[1])).parallel().forEach(seed -> write(seed, dir.resolve(Long.toString(seed))));
    }

    private static void write(long seed, Path dir) {
        try {
            plan(seed, dir);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void plan(long seed, Path dir) throws java.io.IOException {
        long t = System.nanoTime();
        SecretGardenPlan plan = new SecretGardenPlan(seed);
        System.out.printf("seed %d: %d ms, %d names, %d marks%n", seed, (System.nanoTime() - t) / 1000000L, plan.names.size(), plan.marks.size());
        Files.createDirectories(dir);
        Files.write(dir.resolve("names.txt"), plan.names);
        Files.write(dir.resolve("marks.txt"), plan.marks.stream().map(m -> m.what() + " " + m.at().getX() + " " + m.at().getY() + " " + m.at().getZ()).toList());
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(dir.resolve("plan.bin")), 1 << 20))) {
            for (int v : new int[]{SecretGardenPlan.X0, SecretGardenPlan.X1, SecretGardenPlan.Y0, SecretGardenPlan.Y1, SecretGardenPlan.Z0, SecretGardenPlan.Z1}) {
                out.writeInt(v);
            }
            for (int x = SecretGardenPlan.X0; x <= SecretGardenPlan.X1; x++) {
                for (int z = SecretGardenPlan.Z0; z <= SecretGardenPlan.Z1; z++) {
                    for (int y = SecretGardenPlan.Y0; y <= SecretGardenPlan.Y1; y++) {
                        out.writeShort(plan.id(x, y, z));
                    }
                }
            }
        }
    }
}
