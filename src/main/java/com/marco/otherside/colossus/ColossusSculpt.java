package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.79.0: the tools the colossus is sculpted with: noise, rounded masses and tapering limbs laid into a
 * {@link ColossusShape}, and the carving of its stone skin into plates with deep joints, some of them cut with runes.
 * Everything comes from the position alone, so every side sculpts the same.
 */
final class ColossusSculpt {

    private ColossusSculpt() {
    }

    static double noise(int x, int y, int z, int salt) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ salt * 50331653;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535.0D;
    }

    /** Smooth noise (0..1) with features {@code scale} blocks across. */
    static double smooth(double x, double y, double z, double scale, int salt) {
        double px = x / scale;
        double py = y / scale;
        double pz = z / scale;
        int ix = Mth.floor(px);
        int iy = Mth.floor(py);
        int iz = Mth.floor(pz);
        double fx = px - ix;
        double fy = py - iy;
        double fz = pz - iz;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fy = fy * fy * (3.0D - 2.0D * fy);
        fz = fz * fz * (3.0D - 2.0D * fz);
        return Mth.lerp3(fx, fy, fz, noise(ix, iy, iz, salt), noise(ix + 1, iy, iz, salt), noise(ix, iy + 1, iz, salt),
                noise(ix + 1, iy + 1, iz, salt), noise(ix, iy, iz + 1, salt), noise(ix + 1, iy, iz + 1, salt),
                noise(ix, iy + 1, iz + 1, salt), noise(ix + 1, iy + 1, iz + 1, salt));
    }

    /** A rounded mass about ({@code cx}, {@code cy}, {@code cz}), its surface {@code ragged} (0: smooth). */
    static void ellipsoid(ColossusShape shape, double cx, double cy, double cz, double rx, double ry, double rz, double ragged,
                          @Nullable ColossusMaterial material, int salt) {
        double over = 1.0D + ragged * 0.5D;
        for (int x = Mth.floor(cx - rx * over); x <= Mth.floor(cx + rx * over); x++) {
            for (int y = Mth.floor(cy - ry * over); y <= Mth.floor(cy + ry * over); y++) {
                for (int z = Mth.floor(cz - rz * over); z <= Mth.floor(cz + rz * over); z++) {
                    double dx = (x + 0.5D - cx) / rx;
                    double dy = (y + 0.5D - cy) / ry;
                    double dz = (z + 0.5D - cz) / rz;
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d > over * over) {
                        continue;
                    }
                    double limit = ragged == 0.0D ? 1.0D : 1.0D + (smooth(x, y, z, 7.0D, salt) - 0.5D) * ragged;
                    if (d <= limit * limit) {
                        shape.set(x, y, z, material);
                    }
                }
            }
        }
    }

    /** A limb from {@code a} to {@code b}, {@code r0} thick at its start and {@code r1} at its end. */
    static void limb(ColossusShape shape, Vec3 a, Vec3 b, double r0, double r1, double ragged, ColossusMaterial material, int salt) {
        double reach = Math.max(r0, r1) * (1.0D + ragged * 0.5D) + 1.0D;
        Vec3 ab = b.subtract(a);
        double length = Math.max(1.0E-6D, ab.lengthSqr());
        for (int x = Mth.floor(Math.min(a.x, b.x) - reach); x <= Mth.floor(Math.max(a.x, b.x) + reach); x++) {
            for (int y = Mth.floor(Math.min(a.y, b.y) - reach); y <= Mth.floor(Math.max(a.y, b.y) + reach); y++) {
                for (int z = Mth.floor(Math.min(a.z, b.z) - reach); z <= Mth.floor(Math.max(a.z, b.z) + reach); z++) {
                    double px = x + 0.5D - a.x;
                    double py = y + 0.5D - a.y;
                    double pz = z + 0.5D - a.z;
                    double k = Mth.clamp((px * ab.x + py * ab.y + pz * ab.z) / length, 0.0D, 1.0D);
                    double dx = px - ab.x * k;
                    double dy = py - ab.y * k;
                    double dz = pz - ab.z * k;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    double r = Mth.lerp(k, r0, r1);
                    if (d > r * (1.0D + ragged * 0.5D) + 0.4D) {
                        continue;
                    }
                    if (ragged != 0.0D) {
                        r *= 1.0D + (smooth(x, y, z, 6.0D, salt) - 0.5D) * ragged;
                    }
                    if (d <= r + 0.35D) {
                        shape.set(x, y, z, material);
                    }
                }
            }
        }
    }

    /** A boulder: a ragged mass of mixed stones, moss on its crown. */
    static void boulder(ColossusShape shape, RandomSource r, double cx, double cy, double cz, double size, boolean mossy) {
        double rx = size * (0.75D + r.nextDouble() * 0.4D);
        double ry = size * (0.65D + r.nextDouble() * 0.35D);
        double rz = size * (0.75D + r.nextDouble() * 0.4D);
        ColossusMaterial[] stones = {ColossusMaterial.STONE, ColossusMaterial.ANDESITE, ColossusMaterial.TUFF, ColossusMaterial.COBBLE};
        ColossusMaterial main = stones[r.nextInt(stones.length)];
        for (int x = Mth.floor(cx - rx - 2); x <= Mth.floor(cx + rx + 2); x++) {
            for (int y = Mth.floor(cy - ry - 2); y <= Mth.floor(cy + ry + 2); y++) {
                for (int z = Mth.floor(cz - rz - 2); z <= Mth.floor(cz + rz + 2); z++) {
                    double dx = (x + 0.5D - cx) / rx;
                    double dy = (y + 0.5D - cy) / ry;
                    double dz = (z + 0.5D - cz) / rz;
                    double limit = 1.0D + (smooth(x, y, z, 3.5D, 91) - 0.5D) * 0.6D;
                    if (dx * dx + dy * dy + dz * dz > limit) {
                        continue;
                    }
                    double pick = noise(x, y, z, 92);
                    ColossusMaterial m = pick < 0.78D ? main : pick < 0.9D ? ColossusMaterial.MOSSY_COBBLE : stones[(int) (pick * 31) % 4];
                    if (mossy && dy > 0.4D && smooth(x, y, z, 4.0D, 93) > 0.45D) {
                        m = ColossusMaterial.MOSS;
                    }
                    shape.set(x, y, z, m);
                }
            }
        }
    }

    /**
     * The stone skin from {@code y0} down to up: its surface cut into plates some {@code plate} blocks across, each of one
     * stone, with the joints between them sunk a block (dark, and here and there cut with glowing runes), moss on what
     * faces the sky. Only cells of {@code skin} (the raw mass) are touched, so what was built of other things stays.
     */
    static void plates(ColossusShape shape, ColossusMaterial skin, double plate, double mossAbove, double runes, int salt) {
        List<int[]> surface = new ArrayList<>();
        for (int x = shape.minX; x <= shape.maxX; x++) {
            for (int y = shape.minY; y <= shape.maxY; y++) {
                for (int z = shape.minZ; z <= shape.maxZ; z++) {
                    if (shape.get(x, y, z) == skin && !shape.buried(x, y, z)) {
                        surface.add(new int[]{x, y, z});
                    }
                }
            }
        }
        List<int[]> joints = new ArrayList<>();
        double[] two = new double[3];
        ColossusMaterial[] stones = {ColossusMaterial.STONE, ColossusMaterial.ANDESITE, ColossusMaterial.TUFF, ColossusMaterial.STONE,
                ColossusMaterial.POLISHED_TUFF, ColossusMaterial.ANDESITE, ColossusMaterial.TUFF_BRICKS, ColossusMaterial.COBBLE};
        for (int[] c : surface) {
            int x = c[0];
            int y = c[1];
            int z = c[2];
            cells(x, y, z, plate, salt, two);
            if (two[1] - two[0] < 1.25D) {
                joints.add(c);
                continue;
            }
            int id = (int) two[2];
            ColossusMaterial m = stones[Math.floorMod(id, stones.length)];
            double pick = noise(x, y, z, salt + 3);
            if (pick < 0.07D) {
                m = ColossusMaterial.COBBLE;
            } else if (pick < 0.11D) {
                m = ColossusMaterial.MOSSY_COBBLE;
            }
            // a rim of darker stone round the plate
            if (two[1] - two[0] < 2.6D && Math.floorMod(id, 3) == 0) {
                m = ColossusMaterial.BASALT;
            }
            if (!shape.filled(x, y + 1, z) && smooth(x, y, z, 9.0D, salt + 4) > mossAbove) {
                m = ColossusMaterial.MOSS;
            }
            shape.set(x, y, z, m);
        }
        for (int[] c : joints) {
            shape.set(c[0], c[1], c[2], null);
        }
        // the floor of each joint: dark, and runes along some stretches
        for (int[] c : joints) {
            for (int[] n : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                int x = c[0] + n[0];
                int y = c[1] + n[1];
                int z = c[2] + n[2];
                if (shape.get(x, y, z) == skin) {
                    boolean rune = smooth(x, y, z, 17.0D, salt + 5) > 1.0D - runes && noise(x, y, z, salt + 6) < 0.55D;
                    shape.set(x, y, z, rune ? ColossusMaterial.RUNE : noise(x, y, z, salt + 7) < 0.6D ? ColossusMaterial.COBBLED_DEEPSLATE
                            : ColossusMaterial.DEEPSLATE);
                }
            }
        }
        // what is left of the raw mass shows nowhere but may be uncovered: plain stone
        for (int x = shape.minX; x <= shape.maxX; x++) {
            for (int y = shape.minY; y <= shape.maxY; y++) {
                for (int z = shape.minZ; z <= shape.maxZ; z++) {
                    if (shape.get(x, y, z) == skin) {
                        shape.set(x, y, z, ColossusMaterial.TUFF);
                    }
                }
            }
        }
    }

    /** Cellular noise: the distance to the nearest and second nearest of scattered points, and the nearest one's number. */
    private static void cells(int x, int y, int z, double size, int salt, double[] out) {
        double px = (x + 0.5D) / size;
        double py = (y + 0.5D) / (size * 0.75D);
        double pz = (z + 0.5D) / size;
        int ix = Mth.floor(px);
        int iy = Mth.floor(py);
        int iz = Mth.floor(pz);
        double first = 1.0E9D;
        double second = 1.0E9D;
        int number = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int cx = ix + dx;
                    int cy = iy + dy;
                    int cz = iz + dz;
                    double ox = (cx + noise(cx, cy, cz, salt) - px) * size;
                    double oy = (cy + noise(cx, cy, cz, salt + 1) - py) * size * 0.75D;
                    double oz = (cz + noise(cx, cy, cz, salt + 2) - pz) * size;
                    double d = ox * ox + oy * oy + oz * oz;
                    if (d < first) {
                        second = first;
                        first = d;
                        number = cx * 31 + cy * 17 + cz * 7;
                    } else if (d < second) {
                        second = d;
                    }
                }
            }
        }
        out[0] = Math.sqrt(first);
        out[1] = Math.sqrt(second);
        out[2] = number;
    }
}
