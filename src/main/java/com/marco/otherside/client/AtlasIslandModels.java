package com.marco.otherside.client;

import com.marco.otherside.world.StarAtlas.Place;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 1.71.0: the models of the Star Atlas's islands ({@link AtlasIslands} draws them): a grassy top over a rocky cone hanging
 * under it, and what stands on it: the Void Castle's dark keep and towers on its mountain, the Sky Sanctuary's white temple
 * with gold roof among clouds, the Fountain Island's square, fountain, trees and bell tower. Kept apart from the drawing,
 * which is client only, so the tests can check them.
 */
public final class AtlasIslandModels {

    /** A block of an island model: its cell (x, y, z; y up) and colour. */
    public record Block(int x, int y, int z, int color) {
    }

    /** The island models' half width, in blocks. */
    public static final int R = 7;

    private static final Map<Place, List<Block>> MODELS = new EnumMap<>(Place.class);

    private AtlasIslandModels() {
    }

    /** The model of {@code place} (built once). */
    public static List<Block> model(Place place) {
        return MODELS.computeIfAbsent(place, AtlasIslandModels::build);
    }

    private static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return h ^ h >>> 15;
    }

    private static List<Block> build(Place place) {
        List<Block> out = new ArrayList<>();
        int grass;
        int grass2;
        int dirt;
        int stone;
        int stone2;
        switch (place) {
            case VOID_CASTLE -> {
                grass = 0x4A3F6B;
                grass2 = 0x3C3358;
                dirt = 0x2E2840;
                stone = 0x26222F;
                stone2 = 0x1B1822;
            }
            case SKY_SANCTUARY -> {
                grass = 0x7CCB5A;
                grass2 = 0x6AB84C;
                dirt = 0x8A6A48;
                stone = 0xC9C2B4;
                stone2 = 0xA8A090;
            }
            case COLOSSUS_ISLE -> {
                grass = 0x768A66;
                grass2 = 0x64775A;
                dirt = 0x6E5E50;
                stone = 0x84878A;
                stone2 = 0x5E6164;
            }
            case HEARTHLANDS -> {
                grass = 0x9CC24E;
                grass2 = 0x8AB044;
                dirt = 0x80603C;
                stone = 0x949088;
                stone2 = 0x76726C;
            }
            case CRYSTAL_GARDEN -> {
                grass = 0x6E9A4E;
                grass2 = 0x5E8A46;
                dirt = 0xDCD8CE;
                stone = 0x9A72D0;
                stone2 = 0x7C56B4;
            }
            case STAR_OBSERVATORY -> {
                grass = 0x4F7F5E;
                grass2 = 0x446F54;
                dirt = 0x5E4C40;
                stone = 0x5A5E6C;
                stone2 = 0x42454F;
            }
            default -> {
                grass = 0x5DBB4A;
                grass2 = 0x4FA63E;
                dirt = 0x7A5634;
                stone = 0x8C8C8C;
                stone2 = 0x6E6E6E;
            }
        }
        // the ground: a round top, and under it a cone of earth then rock tapering to a point
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                float d = Mth.sqrt(x * x + z * z);
                float edge = R - 0.4F - (hash(x, 0, z) & 3) * 0.25F;
                if (d > edge) {
                    continue;
                }
                int top = place == Place.VOID_CASTLE ? Math.max(0, Math.round(3.0F - d * 0.75F)) : 0; // the castle's mountain
                int depth = Math.round((edge - d) * 1.1F) + 1 + (hash(x, 1, z) & 1);
                for (int y = -depth; y <= top; y++) {
                    int c;
                    if (y == top) {
                        c = (hash(x, y, z) & 3) == 0 ? grass2 : grass;
                    } else if (y >= top - 1) {
                        c = dirt;
                    } else {
                        c = (hash(x, y, z) & 3) == 0 ? stone2 : stone;
                    }
                    out.add(new Block(x, y, z, c));
                }
            }
        }
        switch (place) {
            case VOID_CASTLE -> {
                // a dark keep on the mountain top, four towers round it with violet lights, a spire
                int base = 4;
                box(out, -1, base, -1, 1, base + 4, 1, 0x3A3448);
                box(out, 0, base + 5, 0, 0, base + 7, 0, 0x2C2738);
                out.add(new Block(0, base + 8, 0, 0xB48CFF));
                for (int[] t : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
                    box(out, t[0], base - 1, t[1], t[0], base + 2, t[1], 0x332E40);
                    out.add(new Block(t[0], base + 3, t[1], 0x9A6BFF));
                }
                out.add(new Block(0, base + 2, -2, 0xB48CFF)); // a lit window
            }
            case SKY_SANCTUARY -> {
                // the palace (1.73.0): a platform, the round arena's ring in its middle under a halo of gold, the throne hall's
                // dome behind, a wing either side, the entrance in front and six towers with blue roofs and gold tips
                box(out, -5, 1, -5, 5, 1, 4, 0xEDE8DC);
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        float d = Mth.sqrt(x * x + z * z);
                        if (d > 1.9F && d < 3.2F && x != 0 && z != 0) {
                            out.add(new Block(x, 2, z, 0xF6F2E8));
                        }
                        if (d > 1.4F && d < 2.3F) {
                            out.add(new Block(x, 6, z, 0xFFD46B));
                        }
                    }
                }
                out.add(new Block(0, 1, 0, 0xE8B83A));
                box(out, -2, 2, -5, 2, 3, -4, 0xF6F2E8);
                box(out, -1, 4, -5, 1, 4, -4, 0xF0E4C0);
                out.add(new Block(0, 5, -4, 0xE8B83A));
                for (int side = -1; side <= 1; side += 2) {
                    box(out, side * 4, 2, -1, side * 5, 2, 1, 0xF6F2E8);
                    out.add(new Block(side * 5, 3, 0, 0x6FB8E8));
                    for (int[] t : new int[][]{{3, -5, 5}, {5, -5, 4}, {5, 4, 4}}) {
                        box(out, side * t[0], 2, t[1], side * t[0], t[2], t[1], 0xF6F2E8);
                        out.add(new Block(side * t[0], t[2] + 1, t[1], 0x6FB8E8));
                        out.add(new Block(side * t[0], t[2] + 2, t[1], 0xFFE08A));
                    }
                }
                box(out, -2, 2, 4, 2, 2, 4, 0xF6F2E8);
                box(out, -1, 3, 4, 1, 3, 4, 0x6FB8E8);
                // clouds round its feet
                for (int[] c : new int[][]{{-7, 0, 2}, {-6, 0, 3}, {6, -1, -3}, {7, -1, -2}, {5, -1, -4}, {-2, -1, 7}, {-1, -1, 7}}) {
                    out.add(new Block(c[0], c[1], c[2], 0xF4F8FF));
                }
            }
            case COLOSSUS_ISLE -> {
                // the colossus: four legs of rock, its body, the turtle's head, and on its back an island with a tree and a tower
                for (int[] leg : new int[][]{{-3, -3}, {3, -3}, {-3, 2}, {3, 2}}) {
                    box(out, leg[0], 1, leg[1], leg[0], 3, leg[1], 0x6A6760);
                }
                box(out, -3, 4, -3, 3, 5, 2, 0x7C786E);
                box(out, -1, 4, 3, 1, 5, 4, 0x8E8A7E);
                box(out, -1, 3, 5, 1, 4, 5, 0x9A968A);
                // its white eyes
                out.add(new Block(-1, 4, 5, 0xF4FBFF));
                out.add(new Block(1, 4, 5, 0xF4FBFF));
                box(out, -4, 6, -5, 4, 6, 2, 0x6B8250);
                box(out, -4, 5, -5, 4, 5, -4, 0x6E5E50);
                box(out, -1, 7, -2, -1, 8, -2, 0x4A3826);
                box(out, -2, 9, -3, 0, 9, -1, 0x4C7438);
                out.add(new Block(-1, 10, -2, 0x5C8844));
                box(out, 2, 7, 0, 3, 10, 1, 0xB0AC9E);
                for (int[] t : new int[][]{{-4, 1}, {3, -4}, {-3, -5}, {1, -5}}) {
                    box(out, t[0], 7, t[1], t[0], 8, t[1], 0x35523A);
                }
                // rocks floating about it, and trees on the ground under it
                out.add(new Block(-6, 7, -1, 0x6A6760));
                out.add(new Block(6, 9, 2, 0x7C786E));
                out.add(new Block(5, 5, -5, 0x6A6760));
                for (int[] t : new int[][]{{-6, 3}, {6, -3}, {5, 5}, {-4, -6}}) {
                    box(out, t[0], 1, t[1], t[0], 2, t[1], 0x3E5A40);
                }
            }
            case FOUNTAIN_PLAZA -> {
                // the round stone square, the fountain in its middle, trees round it
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        if (x * x + z * z <= 10) {
                            out.add(new Block(x, 1, z, x * x + z * z <= 2 ? 0x4FC8E8 : 0xB8B4A8));
                        }
                    }
                }
                box(out, 0, 2, 0, 0, 3, 0, 0xD0CCC0);
                out.add(new Block(0, 4, 0, 0x7FE8FF));
                for (int[] t : new int[][]{{-4, -1}, {4, 1}, {-2, 4}, {2, -4}, {-3, 3}}) {
                    box(out, t[0], 1, t[1], t[0], 2, t[1], 0x6B4A2A);
                    box(out, t[0] - 1, 3, t[1] - 1, t[0] + 1, 3, t[1] + 1, (t[0] + t[1] & 1) == 0 ? 0x4C9A38 : 0xF0A8C8);
                    out.add(new Block(t[0], 4, t[1], (t[0] + t[1] & 1) == 0 ? 0x5CAE44 : 0xF6BCD6));
                }
                // the bell tower
                box(out, 0, 2, -5, 0, 5, -5, 0xC8B89A);
                out.add(new Block(0, 6, -5, 0xC0503A));
                // 1.72.0: the castle round it: a ring of wall with merlons, a gate at the south, four towers with dark roofs
                for (int x = -R; x <= R; x++) {
                    for (int z = -R; z <= R; z++) {
                        float d = Mth.sqrt(x * x + z * z);
                        if (d < 5.6F || d > 6.5F || z > 0 && Math.abs(x) <= 1) {
                            continue;
                        }
                        box(out, x, 1, z, x, 2, z, (hash(x, 2, z) & 3) == 0 ? 0x77736B : 0x9A968C);
                        if ((x + z & 1) == 0) {
                            out.add(new Block(x, 3, z, 0x9A968C));
                        }
                    }
                }
                for (int[] t : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}, {-2, 6}, {2, 6}}) {
                    box(out, t[0], 1, t[1], t[0], 4, t[1], 0xA8A49A);
                    out.add(new Block(t[0], 5, t[1], 0x3A3F4A));
                    out.add(new Block(t[0], 6, t[1], 0xE8B83A));
                }
            }
            case HEARTHLANDS -> {
                // a village: three houses under warm roofs and a tower, a path, violet birches round them
                for (int z = -5; z <= 6; z++) {
                    out.add(new Block(z < 0 ? 0 : z / 4, 0, z, 0xC8B07A));
                }
                int[][] houses = {{-4, -3, 0xB5523A}, {2, -2, 0x8A5A34}, {-4, 2, 0x5F6FA8}};
                for (int[] b : houses) {
                    box(out, b[0], 1, b[1], b[0] + 2, 2, b[1] + 2, 0xE4D8BE);
                    out.add(new Block(b[0] + 1, 1, b[1] + 2, 0x6B4526));
                    out.add(new Block(b[0], 2, b[1] + 2, 0xFFD98A));
                    box(out, b[0], 3, b[1], b[0] + 2, 3, b[1] + 2, b[2]);
                    box(out, b[0] + 1, 4, b[1], b[0] + 1, 4, b[1] + 2, b[2]);
                }
                box(out, 3, 1, 3, 4, 5, 4, 0xA8A298);
                box(out, 3, 6, 3, 4, 6, 4, 0xB5523A);
                out.add(new Block(3, 7, 3, 0xFFD98A));
                for (int[] t : new int[][]{{-1, -6}, {6, 0}, {-6, 0}, {1, 5}, {5, -4}}) {
                    box(out, t[0], 1, t[1], t[0], 3, t[1], 0xEDE8E4);
                    box(out, t[0] - 1, 4, t[1], t[0] + 1, 5, t[1], 0xB48CF0);
                    box(out, t[0], 4, t[1] - 1, t[0], 5, t[1] + 1, 0xA27AE4);
                    out.add(new Block(t[0], 6, t[1], 0xC8A6FA));
                }
            }
            case CRYSTAL_GARDEN -> {
                // the sheaf: a tall crystal and those leaning out of its foot, lit down the core; blossom and floating isles
                box(out, -1, 1, -1, 1, 8, 1, 0xB58CFF);
                box(out, 0, 9, -1, 0, 10, 1, 0xCDB0FF);
                box(out, -1, 9, 0, 1, 10, 0, 0xCDB0FF);
                box(out, 0, 11, 0, 0, 12, 0, 0xF2E6FF);
                for (int[] c : new int[][]{{1, 0, 0x8FE4FF}, {-1, 0, 0xFFA6E4}, {0, 1, 0x8FE4FF}, {0, -1, 0xFFA6E4}}) {
                    for (int k = 0; k < 6; k++) {
                        int far = 2 + k / 2;
                        box(out, c[0] * far, 1 + k, c[1] * far, c[0] * far + Math.abs(c[1]), 1 + k, c[1] * far + Math.abs(c[0]), k == 5 ? 0xFFFFFF : c[2]);
                    }
                }
                for (int[] t : new int[][]{{-5, -3}, {4, 4}, {-4, 4}, {5, -3}}) {
                    out.add(new Block(t[0], 1, t[1], 0x6B3A44));
                    box(out, t[0] - 1, 2, t[1], t[0] + 1, 3, t[1], 0xF6BCD6);
                    box(out, t[0], 2, t[1] - 1, t[0], 3, t[1] + 1, 0xF0A8C8);
                }
                for (int[] i : new int[][]{{-7, 6, -2}, {7, 8, 2}}) {
                    box(out, i[0], i[1], i[2], i[0] + 1, i[1], i[2] + 1, 0x6E9A4E);
                    out.add(new Block(i[0], i[1] - 1, i[2], 0x9A72D0));
                    box(out, i[0], i[1] + 1, i[2], i[0], i[1] + 2, i[2], 0x8FE4FF);
                }
            }
            case STAR_OBSERVATORY -> {
                // the round hall, its copper dome, the telescope out of the slit, the orrery and the pines
                for (int x = -4; x <= 4; x++) {
                    for (int z = -5; z <= 3; z++) {
                        float d = Mth.sqrt(x * x + (z + 1) * (z + 1));
                        if (d < 4.3F) {
                            box(out, x, 1, z, x, 3, z, d > 3.3F && (x + z & 1) == 0 ? 0xF0ECE4 : 0xCFC8BE);
                        }
                        for (int up = 0; up <= 4; up++) {
                            float dome = Mth.sqrt(d * d + up * up);
                            if (dome < 4.3F && dome > 2.9F && !(x == 0 && z > -1)) {
                                out.add(new Block(x, 4 + up, z, Math.abs(x) == Math.abs(z + 1) || x == 0 ? 0xC87850 : 0x58A08C));
                            }
                        }
                    }
                }
                box(out, 0, 1, 3, 0, 2, 3, 0x4A3222);
                for (int k = 0; k < 8; k++) {
                    out.add(new Block(0, 4 + k * 3 / 4, k - 1, k == 7 ? 0x9AF0FF : k % 3 == 2 ? 0xE8A060 : 0xF6F4EE));
                }
                box(out, -5, 1, 4, -5, 2, 4, 0x58A08C);
                out.add(new Block(-5, 3, 4, 0xFFE08A));
                out.add(new Block(-6, 3, 4, 0x4F7FE0));
                out.add(new Block(-5, 4, 5, 0xE07A5A));
                for (int[] t : new int[][]{{5, 3}, {6, -2}, {-6, -2}, {3, 5}, {-2, 6}}) {
                    box(out, t[0], 1, t[1], t[0], 5, t[1], 0x2F5A48);
                    box(out, t[0] - 1, 2, t[1], t[0] + 1, 2, t[1], 0x376652);
                    box(out, t[0], 2, t[1] - 1, t[0], 2, t[1] + 1, 0x376652);
                }
            }
            default -> {
            }
        }
        // a block placed twice keeps its last colour
        Map<Long, Block> unique = new java.util.LinkedHashMap<>();
        for (Block b : out) {
            unique.put(key(b.x, b.y, b.z), b);
        }
        return List.copyOf(unique.values());
    }

    private static void box(List<Block> out, int x0, int y0, int z0, int x1, int y1, int z1, int color) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    out.add(new Block(x, y, z, color));
                }
            }
        }
    }

    static long key(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
    }

    /** Whether {@code place} is shown as an island (the Overworld stays a planet). */
    public static boolean isIsland(Place place) {
        return place != Place.OVERWORLD;
    }
}
