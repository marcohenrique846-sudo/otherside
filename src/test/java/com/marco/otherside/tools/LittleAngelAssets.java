package com.marco.otherside.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Paints the Little Angel's textures (armour, glowing wings/halo; 128x256), the Celestial Feather and Heavenly Cloud icons and the
 * cutscene title. Needs nothing from Minecraft: run it straight from the project root with
 * {@code java src/test/java/com/marco/otherside/tools/LittleAngelAssets.java}. The cube layout printed at the end is the
 * one {@code LittleAngelModel} uses (the texture offsets must match).
 */
public final class LittleAngelAssets {

    private static final int SIZE = 128;
    private static final int HEIGHT = 256;

    // palette
    private static final int GOLD = 0xC99326;
    private static final int GOLD_LIGHT = 0xF2C95A;
    private static final int GOLD_DARK = 0x6A410E;
    private static final int WHITE = 0xD8D5CC;
    private static final int WHITE_SHADE = 0x8F8C84;
    private static final int SUIT = 0x18181D;
    private static final int SUIT_LIGHT = 0x2C2D35;
    private static final int COPPER = 0xB9683A;
    private static final int COPPER_DARK = 0x6E351C;
    private static final int STEEL = 0x2E54B0;
    private static final int STEEL_LIGHT = 0x5D86E0;
    private static final int BLADE = 0xC9D9EC;
    private static final int GLOW = 0x5FD8FF;
    private static final int GLOW_LIGHT = 0xC8F6FF;

    /** A cube of the model: its size and where its faces sit in the texture. */
    record Cube(String name, int w, int h, int d, int u, int v) {
    }

    private static final Map<String, Cube> CUBES = new LinkedHashMap<>();
    private static final Random RANDOM = new Random(7);

    private LittleAngelAssets() {
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : "").toAbsolutePath();
        Path assets = root.resolve("src/main/resources/assets/otherside/textures");
        layout();
        BufferedImage main = new BufferedImage(SIZE, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        BufferedImage glow = new BufferedImage(SIZE, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        paint(main, glow);
        write(main, assets.resolve("entity/little_angel.png"));
        write(glow, assets.resolve("entity/little_angel_glow.png"));
        write(feather(), assets.resolve("item/celestial_feather.png"));
        write(cloud(false), assets.resolve("block/heavenly_cloud.png"));
        write(cloud(true), assets.resolve("block/heavenly_cloud_rim.png"));
        write(title(), assets.resolve("gui/cutscene/little_angel_title.png"));
        for (Cube c : CUBES.values()) {
            System.out.printf("%-14s texOffs(%d, %d) %dx%dx%d%n", c.name, c.u, c.v, c.w, c.h, c.d);
        }
    }

    private static void write(BufferedImage img, Path path) throws IOException {
        Files.createDirectories(path.getParent());
        ImageIO.write(img, "png", path.toFile());
    }

    // ------------------------------------------------------------------
    // Layout: cubes packed in rows
    // ------------------------------------------------------------------

    private static void layout() {
        Object[][] list = {
                {"chest", 12, 10, 7}, {"abdomen", 8, 6, 5}, {"belt", 10, 2, 6}, {"skirt", 11, 8, 7}, {"tasset", 4, 6, 8},
                {"tabard", 4, 20, 1}, {"emblem", 4, 4, 1}, {"gorget", 8, 3, 7},
                {"helmet", 6, 8, 7}, {"faceplate", 5, 7, 1}, {"cross_v", 1, 6, 1}, {"cross_h", 4, 1, 1}, {"crest", 1, 6, 8}, {"horn", 1, 6, 1},
                {"arm", 4, 15, 4}, {"pauldron", 7, 7, 8}, {"pauldron_top", 6, 2, 7}, {"spike", 2, 7, 2}, {"gauntlet", 5, 5, 5},
                {"grip", 1, 1, 5}, {"guard", 6, 2, 1}, {"hook", 1, 4, 1}, {"sword", 1, 3, 24},
                {"thigh", 4, 9, 4}, {"knee", 5, 4, 5}, {"knee_spike", 1, 3, 2}, {"greave", 5, 8, 5}, {"boot", 5, 3, 7},
                {"halo_seg", 2, 3, 0}, {"halo_spike", 1, 8, 0}, {"halo_crown", 1, 16, 0},
                {"feather_a", 3, 38, 0}, {"feather_b", 3, 34, 0}, {"feather_c", 3, 29, 0}, {"feather_d", 3, 23, 0}, {"feather_e", 3, 16, 0},
        };
        int x = 0;
        int y = 0;
        int rowHeight = 0;
        for (Object[] e : list) {
            int w = (Integer) e[1];
            int h = (Integer) e[2];
            int d = (Integer) e[3];
            int width = 2 * (w + d);
            int height = h + d;
            if (x + width > SIZE) {
                x = 0;
                y += rowHeight + 1;
                rowHeight = 0;
            }
            CUBES.put((String) e[0], new Cube((String) e[0], w, h, d, x, y));
            x += width + 1;
            rowHeight = Math.max(rowHeight, height);
        }
        if (y + rowHeight > HEIGHT) {
            throw new IllegalStateException("texture too small");
        }
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    /** Faces of a cube, as rectangles {x, y, w, h}: top, bottom, right side, front, left side, back. */
    private static int[][] faces(Cube c) {
        int u = c.u;
        int v = c.v;
        return new int[][]{
                {u + c.d, v, c.w, c.d},
                {u + c.d + c.w, v, c.w, c.d},
                {u, v + c.d, c.d, c.h},
                {u + c.d, v + c.d, c.w, c.h},
                {u + c.d + c.w, v + c.d, c.d, c.h},
                {u + 2 * c.d + c.w, v + c.d, c.w, c.h},
        };
    }

    private static void paint(BufferedImage main, BufferedImage glow) {
        armour(main, "chest", WHITE, WHITE_SHADE);
        armour(main, "abdomen", SUIT, SUIT_LIGHT);
        armour(main, "belt", GOLD, GOLD_DARK);
        armour(main, "skirt", SUIT, SUIT_LIGHT);
        armour(main, "tasset", GOLD, GOLD_DARK);
        armour(main, "tabard", WHITE, WHITE_SHADE);
        armour(main, "emblem", COPPER, COPPER_DARK);
        armour(main, "gorget", GOLD, GOLD_DARK);
        armour(main, "helmet", WHITE, WHITE_SHADE);
        armour(main, "faceplate", GOLD, GOLD_DARK);
        armour(main, "cross_v", GOLD_LIGHT, GOLD);
        armour(main, "cross_h", GOLD_LIGHT, GOLD);
        armour(main, "crest", GOLD, GOLD_DARK);
        armour(main, "horn", GOLD_LIGHT, GOLD_DARK);
        armour(main, "arm", GOLD, GOLD_DARK);
        armour(main, "pauldron", GOLD, GOLD_DARK);
        armour(main, "pauldron_top", GOLD_LIGHT, GOLD_DARK);
        armour(main, "spike", GOLD_LIGHT, GOLD_DARK);
        armour(main, "gauntlet", GOLD_DARK, 0x3E2608);
        armour(main, "grip", 0x1B2340, 0x0E1222);
        armour(main, "guard", STEEL, 0x1C3576);
        armour(main, "hook", STEEL_LIGHT, STEEL);
        armour(main, "sword", BLADE, 0x7F94B2);
        armour(main, "thigh", SUIT, SUIT_LIGHT);
        armour(main, "knee", GOLD, GOLD_DARK);
        armour(main, "knee_spike", GOLD_LIGHT, GOLD_DARK);
        armour(main, "greave", GOLD, GOLD_DARK);
        armour(main, "boot", GOLD_DARK, 0x3E2608);

        // chest: bronze line down the middle, gold ribs, black gaps between the plates
        int[] front = faces(CUBES.get("chest"))[3];
        for (int y = 0; y < front[3]; y++) {
            set(main, front[0] + 5, front[1] + y, COPPER);
            set(main, front[0] + 6, front[1] + y, COPPER_DARK);
        }
        for (int x = 0; x < front[2]; x++) {
            set(main, front[0] + x, front[1] + front[3] - 1, GOLD);
            set(main, front[0] + x, front[1] + front[3] - 2, SUIT);
        }
        for (int y = 2; y < 7; y++) {
            set(main, front[0] + 1, front[1] + y, GOLD_DARK);
            set(main, front[0] + front[2] - 2, front[1] + y, GOLD_DARK);
        }
        int[] back = faces(CUBES.get("chest"))[5];
        for (int x = 0; x < back[2]; x++) {
            set(main, back[0] + x, back[1] + back[3] - 1, GOLD);
        }
        // emblem: a bronze ring with a dark middle
        int[] ring = faces(CUBES.get("emblem"))[3];
        set(main, ring[0] + 1, ring[1] + 1, 0x3A1D10);
        set(main, ring[0] + 2, ring[1] + 1, 0x3A1D10);
        set(main, ring[0] + 1, ring[1] + 2, 0x3A1D10);
        set(main, ring[0] + 2, ring[1] + 2, 0x3A1D10);
        // faceplate: a narrow black eye slit burning bright, and a dark vent under it
        int[] face = faces(CUBES.get("faceplate"))[3];
        for (int x = 0; x < face[2]; x++) {
            if (x != 2) {
                set(main, face[0] + x, face[1] + 2, 0x050508);
                set(glow, face[0] + x, face[1] + 2, 0xFFFFFF);
            }
            if (x > 0 && x < face[2] - 1 && x != 2) {
                set(main, face[0] + x, face[1] + 5, 0x101014);
            }
        }
        // helmet: gold bands, dark vents
        for (int[] f : faces(CUBES.get("helmet"))) {
            if (f[3] == 8) {
                for (int x = 0; x < f[2]; x++) {
                    set(main, f[0] + x, f[1], GOLD);
                    set(main, f[0] + x, f[1] + 7, GOLD_DARK);
                    if (x % 2 == 1) {
                        set(main, f[0] + x, f[1] + 5, 0x202024);
                    }
                }
            }
        }
        // pauldrons and greaves: engraved lines
        for (String name : new String[]{"pauldron", "greave", "arm"}) {
            for (int[] f : faces(CUBES.get(name))) {
                if (f[3] >= 7) {
                    for (int x = 1; x < f[2] - 1; x++) {
                        set(main, f[0] + x, f[1] + 2, GOLD_DARK);
                        set(main, f[0] + x, f[1] + f[3] - 3, GOLD_LIGHT);
                    }
                }
            }
        }
        // sword: glowing blue edges along the blade
        for (int[] f : faces(CUBES.get("sword"))) {
            if (f[2] == 24) {
                for (int x = 0; x < f[2]; x++) {
                    set(glow, f[0] + x, f[1], GLOW);
                    set(glow, f[0] + x, f[1] + f[3] - 1, GLOW);
                }
            }
        }

        // glow-only planes: transparent in the main texture
        halo(glow, "halo_seg");
        halo(glow, "halo_spike");
        halo(glow, "halo_crown");
        for (String f : new String[]{"feather_a", "feather_b", "feather_c", "feather_d", "feather_e"}) {
            feather(glow, f);
        }
    }

    /** Fills every face of a cube with {@code base}, shaded, with a darker rim. */
    private static void armour(BufferedImage img, String name, int base, int rim) {
        int[][] fs = faces(CUBES.get(name));
        for (int i = 0; i < fs.length; i++) {
            int[] f = fs[i];
            float shade = i == 0 ? 1.08F : i == 1 ? 0.8F : i == 3 ? 1.0F : 0.92F;
            for (int x = 0; x < f[2]; x++) {
                for (int y = 0; y < f[3]; y++) {
                    boolean edge = x == 0 || y == 0 || x == f[2] - 1 || y == f[3] - 1;
                    int c = edge && f[2] > 2 && f[3] > 2 ? rim : base;
                    float light = shade * (1.0F - 0.12F * y / Math.max(1, f[3])) * (0.96F + RANDOM.nextFloat() * 0.08F);
                    if (!edge && y == 1) {
                        light *= 1.08F; // highlight under the top edge
                    }
                    set(img, f[0] + x, f[1] + y, scale(c, light));
                }
            }
        }
    }

    private static void halo(BufferedImage glow, String name) {
        Cube c = CUBES.get(name);
        for (int[] f : new int[][]{faces(c)[3], faces(c)[5]}) {
            for (int x = 0; x < f[2]; x++) {
                for (int y = 0; y < f[3]; y++) {
                    boolean core = f[2] == 1 || (x > 0 && x < f[2] - 1);
                    set(glow, f[0] + x, f[1] + y, core ? GLOW_LIGHT : GLOW);
                }
            }
        }
    }

    /** A wing feather: blue, lighter at the edges, with light runes along it, fading to the tip. */
    private static void feather(BufferedImage glow, String name) {
        Cube c = CUBES.get(name);
        for (int[] f : new int[][]{faces(c)[3], faces(c)[5]}) {
            for (int y = 0; y < f[3]; y++) {
                float fade = 0.55F + 0.45F * y / (float) f[3];
                for (int x = 0; x < f[2]; x++) {
                    int col = x == 1 ? (y % 4 == 1 ? GLOW_LIGHT : 0x3FA8E0) : GLOW;
                    set(glow, f[0] + x, f[1] + y, scale(col, fade));
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Icons and title
    // ------------------------------------------------------------------

    private static BufferedImage feather() {
        String[] rows = {
                "..............LL",
                ".............LGL",
                "............LGGL",
                "...........LGGG.",
                "..........LGGgL.",
                ".........LGGgG..",
                "........LGGgGL..",
                ".......LGGgGG...",
                "......LGGgGL....",
                ".....BGGgGG.....",
                "....BBGgGL......",
                "...BBBgGG.......",
                "...BBg..........",
                "..Bg............",
                ".g..............",
                "g...............",
        };
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = switch (rows[y].charAt(x)) {
                    case 'L' -> GOLD_LIGHT;
                    case 'G' -> GOLD;
                    case 'g' -> GOLD_DARK;
                    case 'B' -> GLOW;
                    default -> -1;
                };
                if (c != -1) {
                    set(img, x, y, c);
                }
            }
        }
        return img;
    }

    private static BufferedImage cloud(boolean rim) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(rim ? 3 : 2);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double puff = Math.sin(x * 0.9 + y * 0.4) + Math.cos(y * 1.1 - x * 0.3);
                float light = 0.9F + 0.06F * (float) puff + r.nextFloat() * 0.04F;
                int base = rim ? (puff > 0.6 ? GOLD_LIGHT : 0xF2E6C0) : 0xF4F7FB;
                set(img, x, y, scale(base, Math.min(1.0F, light)));
            }
        }
        return img;
    }

    /** "LITTLE ANGEL" in blocky gold letters with a dark extruded side, like the other boss titles. */
    private static BufferedImage title() {
        String[][] font = {
                {"L", "1....", "1....", "1....", "1....", "1....", "1....", "11111"},
                {"I", "111", ".1.", ".1.", ".1.", ".1.", ".1.", "111"},
                {"T", "11111", "..1..", "..1..", "..1..", "..1..", "..1..", "..1.."},
                {"E", "11111", "1....", "1....", "1111.", "1....", "1....", "11111"},
                {"A", ".111.", "1...1", "1...1", "11111", "1...1", "1...1", "1...1"},
                {"N", "1...1", "11..1", "1.1.1", "1.1.1", "1..11", "1...1", "1...1"},
                {"G", ".1111", "1....", "1....", "1.111", "1...1", "1...1", ".111."},
                {" ", "..", "..", "..", "..", "..", "..", ".."},
        };
        Map<Character, String[]> glyphs = new LinkedHashMap<>();
        for (String[] g : font) {
            String[] rows = new String[7];
            System.arraycopy(g, 1, rows, 0, 7);
            glyphs.put(g[0].charAt(0), rows);
        }
        String text = "LITTLE ANGEL";
        int px = 12;
        int depth = 3;
        List<int[]> cells = new ArrayList<>();
        int cx = 0;
        for (char ch : text.toCharArray()) {
            String[] g = glyphs.get(ch);
            for (int y = 0; y < 7; y++) {
                for (int x = 0; x < g[y].length(); x++) {
                    if (g[y].charAt(x) == '1') {
                        cells.add(new int[]{cx + x, y});
                    }
                }
            }
            cx += g[0].length() + 1;
        }
        int width = (cx - 1) * px + depth * px / 2 + 8;
        int height = 7 * px + depth * px / 2 + 8;
        BufferedImage img = new BufferedImage(1024, Math.round(1024F * height / width), BufferedImage.TYPE_INT_ARGB);
        BufferedImage raw = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        // extruded side, then outline, then the gold face
        for (int k = depth * px / 2; k > 0; k--) {
            for (int[] c : cells) {
                fill(raw, 4 + c[0] * px + k, 4 + c[1] * px + k, px, px, scale(0x5A2A0E, 0.7F + 0.3F * k / (depth * px / 2F)));
            }
        }
        for (int[] c : cells) {
            fill(raw, 2 + c[0] * px, 2 + c[1] * px, px + 4, px + 4, 0x3B1A08);
        }
        for (int[] c : cells) {
            for (int y = 0; y < px; y++) {
                for (int x = 0; x < px; x++) {
                    float t = (c[1] * px + y) / (7F * px);
                    int col = blend(0xFFF1A8, 0xE0A020, t);
                    if ((x + y) % 9 < 2 && (x - y + 99) % 7 == 0) {
                        col = blend(col, 0xFFFFFF, 0.35F);
                    }
                    set(raw, 4 + c[0] * px + x, 4 + c[1] * px + y, col);
                }
            }
        }
        java.awt.Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(raw, 0, 0, img.getWidth(), img.getHeight(), null);
        g.dispose();
        System.out.println("title " + img.getWidth() + "x" + img.getHeight());
        return img;
    }

    // ------------------------------------------------------------------
    // Pixel helpers
    // ------------------------------------------------------------------

    private static void fill(BufferedImage img, int x0, int y0, int w, int h, int rgb) {
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                set(img, x, y, rgb);
            }
        }
    }

    private static void set(BufferedImage img, int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
            img.setRGB(x, y, 0xFF000000 | (rgb & 0xFFFFFF));
        }
    }

    private static int scale(int rgb, float f) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * f));
        int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * f));
        int b = Math.min(255, Math.round((rgb & 0xFF) * f));
        return (r << 16) | (g << 8) | b;
    }

    private static int blend(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
