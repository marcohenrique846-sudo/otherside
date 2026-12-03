package com.marco.otherside.worldgen.plaza;

import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The neon city beside the Fountain Island, reached by a bridge from its south gate (1.83.0; rebuilt far larger in 1.84.0,
 * after Cyberpunk 2077's Night City). A square deck of {@link #HALF} to a side over a cone of dark metal, cut by streets
 * every {@link #LOT} blocks into six by six lots: dark skyscrapers with grids of lit windows and neon edges, towers
 * carrying giant screens, twin towers, low arcades; skybridges over the streets, wet black asphalt, lamps,
 * the atom mast where the two avenues cross. Since 1.85.0 there are no cars: the streets have signed gantries, noodle
 * stalls, vending machines, hung cables and holograms, the towers blade signs, balconies and cooling boxes, and the
 * whole deck stands on a great mass of rock like the other islands. The three shops ({@link #STALLS}) stand far apart.
 */
public final class PlazaCity {

    /** The deck's half width, its middle (x = 0), and the width of a lot. */
    public static final int HALF = 150;
    public static final int CZ = 406;
    public static final int LOT = 50;
    private static final int LOTS = 2 * HALF / LOT;
    /** The bridge's half width, and where it leaves from (just past the gate). */
    public static final int BRIDGE_HALF = 4;
    public static final int BRIDGE_START = PlazaCastle.GATE_Z + 3;
    /** The lowest and highest the deck's footprint is built, from the plaza's ground. */
    public static final int DEPTH = 96;
    public static final int HEIGHT = 140;

    /** A shop: where its keeper stands and which way they face (a yaw). */
    public record Stall(PlazaMerchantEntity.Shop shop, BlockPos keeper, float yaw) {
    }

    public static final List<Stall> STALLS = List.of(
            new Stall(PlazaMerchantEntity.Shop.SCRAPPER, keeper(0, 1), -90.0F),
            new Stall(PlazaMerchantEntity.Shop.ARMORY, keeper(5, 2), 90.0F),
            new Stall(PlazaMerchantEntity.Shop.CLINIC, keeper(3, 5), 180.0F));

    private static BlockPos keeper(int i, int j) {
        return new BlockPos(centre(i), PlazaPlan.G + 1, CZ + centre(j));
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_GRAY = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState GRAY = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState CYAN = Blocks.CYAN_CONCRETE.defaultBlockState();
    private static final BlockState TEAL = Blocks.CYAN_TERRACOTTA.defaultBlockState();
    private static final BlockState YELLOW = Blocks.YELLOW_CONCRETE.defaultBlockState();
    private static final BlockState ORANGE = Blocks.ORANGE_CONCRETE.defaultBlockState();
    private static final BlockState MAGENTA = Blocks.MAGENTA_CONCRETE.defaultBlockState();
    private static final BlockState PURPLE = Blocks.PURPLE_CONCRETE.defaultBlockState();
    private static final BlockState RED = Blocks.RED_CONCRETE.defaultBlockState();
    private static final BlockState BLUE = Blocks.BLUE_CONCRETE.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState WINDOW = Blocks.BLACK_STAINED_GLASS.defaultBlockState();
    private static final BlockState DIM = Blocks.GRAY_STAINED_GLASS.defaultBlockState();
    private static final BlockState CYAN_GLASS = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
    private static final BlockState COOL = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState WARM = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState PINK = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    private static final BlockState GREEN = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
    private static final BlockState EMBER = Blocks.SHROOMLIGHT.defaultBlockState();
    private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState ROD = Blocks.END_ROD.defaultBlockState();
    private static final BlockState BUSH = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState()
            .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
    private static final BlockState DEEP = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState WET = Blocks.OBSIDIAN.defaultBlockState();
    private static final BlockState BASALT = Blocks.SMOOTH_BASALT.defaultBlockState();

    /** Wall stuff of the towers, and their neon. */
    private static final BlockState[] SKINS = {BLACK, GRAY, TILES, DEEP, Blocks.BLUE_TERRACOTTA.defaultBlockState()};
    private static final BlockState[] NEONS = {PINK, COOL, GREEN, EMBER, PINK, COOL};

    private PlazaCity() {
    }

    private static int centre(int lot) {
        return -HALF + LOT / 2 + lot * LOT;
    }

    private static int hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return (h ^ (h >>> 16)) & 0x7FFFFFFF;
    }

    /** Whether the city's deck (and everything under and over it) takes the column at (x, z). */
    public static boolean covers(int x, int z) {
        return deck(x, z - CZ, 0);
    }

    /** Whether the deck covers (x, z): a square with rounded corners. */
    private static boolean deck(int x, int dz, int shrink) {
        int half = HALF - shrink;
        double ax = Math.max(0, Math.abs(x) - (half - 16));
        double az = Math.max(0, Math.abs(dz) - (half - 16));
        return half > 0 && Math.abs(x) <= half && Math.abs(dz) <= half && ax * ax + az * az <= 16 * 16;
    }

    /** What the city puts at a block: a block, AIR to keep it clear, or null where it leaves it be. */
    public static BlockState at(int x, int y, int z) {
        int h = y - PlazaPlan.G;
        int dz = z - CZ;
        if (z >= BRIDGE_START && dz < -HALF && Math.abs(x) <= BRIDGE_HALF + 1) {
            return bridge(x, h, z);
        }
        if (Math.abs(x) > HALF || Math.abs(dz) > HALF || h < -DEPTH || h > HEIGHT) {
            return null;
        }
        if (h < 0) {
            return under(x, h, dz);
        }
        if (!deck(x, dz, 0)) {
            return null;
        }
        if (h == 0) {
            return floor(x, dz);
        }
        if (!deck(x, dz, 1)) {
            return h == 1 && !(dz < 0 && Math.abs(x) <= BRIDGE_HALF) ? CYAN_GLASS : null;
        }
        BlockState s = atom(x, h, dz);
        if (s != null) {
            return s;
        }
        int i = Math.min(LOTS - 1, (x + HALF) / LOT);
        int j = Math.min(LOTS - 1, (dz + HALF) / LOT);
        int shop = shopOf(i, j);
        s = shop >= 0 ? shop(shop, x, h, dz) : building(i, j, x - centre(i), h, dz - centre(j));
        if (s != null) {
            return s;
        }
        s = hologram(x, h, dz);
        if (s != null) {
            return s;
        }
        s = skybridge(x, h, dz);
        return s != null ? s : street(x, h, dz);
    }

    // --- the bridge and the underside --------------------------------------------------------------------------------

    private static BlockState bridge(int x, int h, int z) {
        int a = Math.abs(x);
        if (h == 0) {
            return a == BRIDGE_HALF + 1 ? WHITE : a == BRIDGE_HALF ? (z % 4 == 0 ? COOL : CYAN) : a == 0 ? LIGHT_GRAY : GRAY;
        }
        // an arch of metal beneath, deepest every 24
        if (h < 0) {
            int depth = 1 + (int) Math.round(3.0D * Math.abs(Math.sin(Math.PI * (z - BRIDGE_START) / 24.0D)));
            return h >= -depth && a >= BRIDGE_HALF - 1 && a <= BRIDGE_HALF ? DEEP : null;
        }
        if (a == BRIDGE_HALF + 1) {
            if ((z - BRIDGE_START) % 24 == 12) {
                return h <= 4 ? WHITE : h == 5 ? PINK : h == 6 ? ROD : null;
            }
            return h == 1 ? CYAN_GLASS : null;
        }
        return h <= 6 ? AIR : null;
    }

    /** The rock the islands are made of, bottom to top. */
    private static final BlockState[] ROCK = {Blocks.DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState(), Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState()};

    /** Value noise 0..1 over cells of {@code size}. */
    private static double noise(int x, int z, int size, int salt) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = (x - cx * size) / (double) size;
        double fz = (z - cz * size) / (double) size;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fz = fz * fz * (3.0D - 2.0D * fz);
        double a = hash(cx, salt, cz) % 1000 / 999.0D;
        double b = hash(cx + 1, salt, cz) % 1000 / 999.0D;
        double c = hash(cx, salt, cz + 1) % 1000 / 999.0D;
        double d = hash(cx + 1, salt, cz + 1) % 1000 / 999.0D;
        return (a + (b - a) * fx) * (1.0D - fz) + (c + (d - c) * fx) * fz;
    }

    /** How far below the ground (negative) the island's rock reaches under (x, dz). */
    private static int rockBottom(int x, int dz) {
        // distance in from the edge, as a part of the half width: the mass is thickest under the middle
        double k = Math.max(0.0D, 1.0D - Math.sqrt((Math.pow(x, 4) + Math.pow(dz, 4))) / ((double) HALF * HALF));
        double ragged = (noise(x, dz, 23, 41) - 0.5D) * 22.0D + (noise(x, dz, 8, 42) - 0.5D) * 9.0D + (noise(x, dz, 3, 43) - 0.5D) * 4.0D;
        double depth = 4.0D + Math.pow(k, 0.55D) * 70.0D + ragged * Math.min(1.0D, k * 5.0D);
        // hanging spikes here and there
        int spike = hash(Math.floorDiv(x, 5), Math.floorDiv(dz, 5), 44) % 23;
        if (spike == 0) {
            int off = Math.abs(Math.floorMod(x, 5) - 2) + Math.abs(Math.floorMod(dz, 5) - 2);
            depth += Math.max(0, 13 - off * 4);
        }
        return -(int) Math.round(Math.max(3.0D, Math.min(DEPTH, depth)));
    }

    private static BlockState under(int x, int h, int dz) {
        if (!deck(x, dz, 0)) {
            return null;
        }
        int bottom = rockBottom(x, dz);
        if (h < bottom) {
            return null;
        }
        if (h == -1) {
            return GRAY;
        }
        if (h >= -3) {
            // the city's footing: metal showing here and there at the rim
            return !deck(x, dz, 2) && Math.floorMod(x + dz, 7) == 0 ? (h == -2 ? COOL : IRON) : ROCK[3];
        }
        double t = (h - bottom) / (double) Math.max(1, -4 - bottom);
        double patch = noise(x + h * 3, dz - h * 2, 5, 45) - 0.5D;
        double f = Math.max(0.0D, Math.min(0.999D, t * 0.55D + (h + 80) / 80.0D * 0.45D + patch * 0.45D));
        return ROCK[(int) (f * ROCK.length)];
    }

    // --- the ground --------------------------------------------------------------------------------------------------

    /** How far (x or dz) is from the nearest street's middle line, and whether that line is an avenue. */
    private static int off(int v) {
        int m = Math.floorMod(v + HALF, LOT);
        return Math.min(m, LOT - m);
    }

    private static int halfStreet(int v) {
        return Math.abs(v) < LOT / 2 ? 8 : 6;
    }

    private static BlockState floor(int x, int dz) {
        if (!deck(x, dz, 2)) {
            return WHITE;
        }
        double r = Math.sqrt(x * x + dz * dz);
        if (r <= 12.5D) {
            return r > 11.5D ? COOL : r > 8.5D ? QUARTZ : r > 7.5D ? ORANGE : ((int) Math.floor(r) & 1) == 0 ? GRAY : CYAN;
        }
        int ox = off(x);
        int oz = off(dz);
        boolean roadX = ox <= halfStreet(x);
        boolean roadZ = oz <= halfStreet(dz);
        if (roadX || roadZ) {
            int side = roadX ? ox : oz;
            int half = halfStreet(roadX ? x : dz);
            int along = Math.floorMod(roadX ? dz : x, 100000);
            if (roadX && roadZ) {
                return patch(x, dz) ? WET : BLACK;
            }
            if (side == half) {
                return along % 5 == 0 ? COOL : TILES;
            }
            if (side == 0 && along % 6 < 3) {
                return YELLOW;
            }
            return patch(x, dz) ? WET : BLACK;
        }
        return Math.floorMod(x, 4) == 0 || Math.floorMod(dz, 4) == 0 ? TILES : BASALT;
    }

    /** The puddles: dark, glassy patches on the asphalt. */
    private static boolean patch(int x, int dz) {
        return hash(x >> 2, dz >> 2, 5) % 5 == 0 && hash(x, dz, 6) % 4 != 0;
    }

    /** The mast where the avenues cross: a glowing core with three rings about it. */
    private static BlockState atom(int x, int h, int dz) {
        double r = Math.sqrt(x * x + dz * dz);
        if (r > 9.0D || h > 34) {
            return null;
        }
        if (h <= 2) {
            return r <= 3.5D - h ? QUARTZ : null;
        }
        int cy = h - 25;
        if (h < 22 && x == 0 && dz == 0) {
            return IRON;
        }
        double d = Math.sqrt(r * r + cy * cy);
        if (d <= 2.6D) {
            return PINK;
        }
        boolean flat = cy == 0 && Math.abs(r - 7.0D) < 0.6D;
        boolean upX = x == 0 && Math.abs(Math.sqrt(dz * dz + cy * cy) - 7.0D) < 0.6D;
        boolean upZ = dz == 0 && Math.abs(Math.sqrt(x * x + cy * cy) - 7.0D) < 0.6D;
        if (flat || upX || upZ) {
            return EMBER;
        }
        return h >= 22 && h <= 32 && x == 0 && dz == 0 ? ROD : null;
    }

    // --- the buildings -----------------------------------------------------------------------------------------------

    private static final int TOWER = 0;
    private static final int SCREEN = 1;
    private static final int TWINS = 2;
    private static final int ARCADE = 3;

    private static int shopOf(int i, int j) {
        for (int s = 0; s < STALLS.size(); s++) {
            BlockPos k = STALLS.get(s).keeper();
            if (k.getX() == centre(i) && k.getZ() - CZ == centre(j)) {
                return s;
            }
        }
        return -1;
    }

    private static int kind(int i, int j) {
        if (j == 0 && (i == 2 || i == 3)) {
            return ARCADE; // (low by the gate, so the skyline shows from the bridge)
        }
        int roll = hash(i, j, 1) % 20;
        return roll < 8 ? TOWER : roll < 13 ? SCREEN : roll < 16 ? TWINS : ARCADE;
    }

    private static int height(int i, int j) {
        // taller toward the middle and the far side
        int middle = 5 - Math.abs(2 * i - 5);
        int base = 44 + middle * 6 + j * 4;
        return Math.min(HEIGHT - 20, base + hash(i, j, 2) % 36);
    }

    private static int halfWidth(int i, int j) {
        return 11 + hash(i, j, 3) % 6;
    }

    /** What stands in the lot (i, j), at (lx, lz) from its middle. */
    private static BlockState building(int i, int j, int lx, int h, int lz) {
        int kind = kind(i, j);
        if (kind == ARCADE) {
            return arcade(i, j, lx, h, lz);
        }
        int half = halfWidth(i, j);
        int height = height(i, j);
        int seed = i * 7 + j;
        if (kind == TWINS) {
            int w = 7;
            int side = lx < 0 ? -1 : 1;
            int tx = lx - side * 10;
            int tall = side < 0 ? height : height - 14;
            BlockState s = block(seed + side, tx, h, lz, w, half, tall, lx, lz);
            if (s != null) {
                return s;
            }
            if (Math.abs(lx) < 10 - w && Math.abs(lz) <= 2 && (h % 22 == 20 || h % 22 == 21) && h < height - 16) {
                return h % 22 == 20 ? COOL : CYAN_GLASS;
            }
            return null;
        }
        if (kind == SCREEN) {
            BlockState s = screen(i, j, lx, h, lz, half, height);
            if (s != null) {
                return s;
            }
        }
        return block(seed, lx, h, lz, half, half, height, lx, lz);
    }

    /**
     * A skyscraper of half widths (wx, wz): set back twice as it climbs, a grid of windows (some lit), neon up two of its
     * corners and round its setbacks, a door toward the middle of the city, a mast on top.
     */
    private static BlockState block(int seed, int x, int h, int z, int wx, int wz, int height, int lx, int lz) {
        int back = h > height * 17 / 20 ? 4 : h > height * 3 / 5 ? 2 : 0;
        int a = wx - back;
        int b = wz - back;
        BlockState skin = SKINS[Math.floorMod(hash(seed, 1, 4), SKINS.length)];
        BlockState neon = NEONS[Math.floorMod(hash(seed, 2, 4), NEONS.length)];
        if (h > height) {
            int up = h - height;
            if (x == 0 && z == 0) {
                return up <= 8 ? BARS : up == 9 ? PINK : up == 10 ? ROD : null;
            }
            // the machines on the roof
            if (up <= 2 && Math.abs(x - wx / 3) <= 2 && Math.abs(z + wz / 3) <= 1) {
                return up == 2 ? GRAY : LIGHT_GRAY;
            }
            return up == 1 && (Math.abs(x) == a && Math.abs(z) <= b || Math.abs(z) == b && Math.abs(x) <= a) ? neon : null;
        }
        if (Math.abs(x) > a || Math.abs(z) > b) {
            // a ledge of neon where it steps back
            boolean ledge = (h == height * 3 / 5 || h == height * 17 / 20) && Math.abs(x) <= a + 1 && Math.abs(z) <= b + 1;
            return ledge ? neon : back == 0 ? clinging(seed, x, h, z, a, b, height) : null;
        }
        boolean faceX = Math.abs(x) == a;
        boolean faceZ = Math.abs(z) == b;
        if (faceX && faceZ) {
            return x * z > 0 ? neon : skin;
        }
        if (!faceX && !faceZ) {
            // hollow, with a floor now and then and a lit lobby
            if (h % 12 == 0) {
                return Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0 ? COOL : TILES;
            }
            return h == 5 ? (Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 ? WARM : AIR) : AIR;
        }
        // the door: in the face that looks toward the middle of the lot's street, three wide
        if (h <= 4) {
            if (faceZ && z < 0 && Math.abs(x) <= 1 && h <= 3) {
                return AIR;
            }
            return h == 4 ? neon : Math.floorMod(faceX ? z : x, 4) == 0 ? skin : CYAN_GLASS;
        }
        int along = faceX ? z : x;
        int face = faceX ? (x > 0 ? 1 : 2) : (z > 0 ? 3 : 4);
        if (h % 4 == 0 || Math.floorMod(along, 3) == 0) {
            // now and then a whole mullion of light up the tower
            return Math.floorMod(along, 9) == 0 && hash(seed, face, along) % 4 == 0 ? neon : skin;
        }
        int roll = hash(seed * 31 + face, Math.floorDiv(along, 3), h / 4) % 100;
        return roll < 13 ? WARM : roll < 22 ? COOL : roll < 25 ? PINK : roll < 55 ? DIM : WINDOW;
    }

    // --- the giant screens -------------------------------------------------------------------------------------------

    private static final String[][] PICTURES = {
            {// an eye
                    ".....cccccc.....", "...ccwwwwwwcc...", "..cwwwmmmmwwwc..", ".cwwwmmkkmmwwwc.", "cwwwwmkkkkmwwwwc",
                    ".cwwwmmkkmmwwwc.", "..cwwwmmmmwwwc..", "...ccwwwwwwcc...", ".....cccccc.....", "................",
                    "..y.y.y.yy.y.y..", "................"},
            {// a face
                    "......rrrr......", "....rrwwwwrr....", "...rwwwwrrwww...", "..rwwwwrrrrwww..", "..rwkkwwrrkkwr..",
                    "..rwwwwwwwwwwr..", "..rwwwwwkwwwwr..", "...wwwwwkkwww...", "...wwwrrrrwww...", "....wwwwwwww....",
                    ".mm...wwww...mm.", "mmmmmmmmmmmmmmmm"},
            {// a can of something
                    "......wwww......", ".....cccccc.....", ".....cyyyyc.....", ".....cymmyc.....", ".....cymmyc.....",
                    ".....cyyyyc.....", ".....cccccc.....", ".....cmmmmc.....", ".....cccccc.....", "......wwww......",
                    "................", "..yy.yy.yy.yy..."},
    };

    private static final String[] WORDS = {"NEON", "BYTE", "PLUG", "VIVA", "SYNC", "NOVA"};

    private static BlockState pixel(char c) {
        return switch (c) {
            case 'c' -> COOL;
            case 'w' -> QUARTZ;
            case 'm' -> PINK;
            case 'y' -> WARM;
            case 'r' -> RED;
            case 'k' -> BLUE;
            default -> null;
        };
    }

    /** The great screen on the face that looks toward the nearer avenue: a picture over a word, framed. */
    private static BlockState screen(int i, int j, int lx, int h, int lz, int half, int height) {
        // (nx, nz): the way the screen faces
        boolean alongZ = hash(i, j, 8) % 2 == 0;
        int nx = alongZ ? (centre(i) < 0 ? 1 : -1) : 0;
        int nz = alongZ ? 0 : (centre(j) < 0 ? 1 : -1);
        int out = lx * nx + lz * nz;
        if (out != half + 1) {
            return null;
        }
        int side = lx * nz - lz * nx; // (rightward, as one reading it sees)
        int width = Math.min(half * 2 - 3, 22);
        int u = side + width / 2;
        int top = height * 3 / 5 - 3;
        int bottom = Math.max(9, top - 30);
        if (u < -1 || u > width || h < bottom - 1 || h > top + 1) {
            return null;
        }
        BlockState frame = NEONS[hash(i, j, 9) % NEONS.length];
        if (u == -1 || u == width || h == bottom - 1 || h == top + 1) {
            return frame;
        }
        BlockState back = hash(i, j, 10) % 2 == 0 ? PURPLE : BLUE;
        int row = top - h;
        String[] picture = PICTURES[hash(i, j, 11) % PICTURES.length];
        int px = u * 16 / width;
        int py = row * 12 / Math.max(1, top - bottom - 7);
        if (py < picture.length) {
            BlockState s = pixel(picture[py].charAt(px));
            return s != null ? s : back;
        }
        String word = WORDS[hash(i, j, 12) % WORDS.length];
        int textRow = h - bottom - 1;
        int col = u - (width - (word.length() * 4 - 1)) / 2;
        return letter(word, col, 4 - textRow) ? WARM : back;
    }

    /** Whether the 3 x 5 lettering of {@code word} is lit at column {@code col}, row {@code row} (from the top). */
    private static boolean letter(String word, int col, int row) {
        if (col < 0 || row < 0 || row > 4 || col >= word.length() * 4 || col % 4 == 3) {
            return false;
        }
        String glyph = switch (word.charAt(col / 4)) {
            case 'A' -> "010101111101101";
            case 'B' -> "110101110101110";
            case 'D' -> "110101101101110";
            case 'H' -> "101101111101101";
            case 'C' -> "011100100100011";
            case 'E' -> "111100110100111";
            case 'G' -> "011100101101011";
            case 'I' -> "111010010010111";
            case 'L' -> "100100100100111";
            case 'M' -> "101111111101101";
            case 'N' -> "101111111111101";
            case 'O' -> "010101101101010";
            case 'P' -> "110101110100100";
            case 'R' -> "110101110101101";
            case 'S' -> "011100010001110";
            case 'T' -> "111010010010010";
            case 'U' -> "101101101101111";
            case 'V' -> "101101101101010";
            case 'Y' -> "101101010010010";
            default -> "000000000000000";
        };
        return glyph.charAt(row * 3 + col % 4) == '1';
    }

    // --- the arcades and the skybridges ------------------------------------------------------------------------------

    /** Two low blocks with lit shop fronts, awnings, roof signs, and an alley between them. */
    private static BlockState arcade(int i, int j, int lx, int h, int lz) {
        int side = lz < 0 ? -1 : 1;
        int z = lz - side * 10;
        int seed = hash(i, j, 20 + side);
        int height = 8 + seed % 10;
        int wx = 13 + seed % 4;
        int wz = 6;
        BlockState neon = NEONS[seed % NEONS.length];
        if (h > height) {
            // a sign standing on the roof
            if (z == 0 && h <= height + 7 && Math.abs(lx) <= 9) {
                if (h == height + 1) {
                    return Math.floorMod(lx, 8) == 0 ? IRON : null;
                }
                String word = WORDS[(seed / 7) % WORDS.length];
                return letter(word, (word.length() * 4 - 1) / 2 - lx, height + 6 - h) ? neon : BLACK; // (read from the gate's side)
            }
            return null;
        }
        if (Math.abs(lx) > wx || Math.abs(z) > wz) {
            boolean awning = h == 4 && Math.abs(lx) <= wx && Math.abs(z) <= wz + 2;
            return awning ? (Math.floorMod(lx, 4) < 2 ? neon : BLACK) : null;
        }
        boolean wall = Math.abs(lx) == wx || Math.abs(z) == wz;
        if (!wall) {
            return h == height ? TILES : h == 5 ? (Math.floorMod(lx, 5) == 0 && z == 0 ? WARM : TILES) : AIR;
        }
        if (h <= 3) {
            if (Math.abs(lx) <= 1 && h <= 3 && Math.abs(z) == wz) {
                return AIR;
            }
            return Math.floorMod(lx + z, 5) == 0 ? IRON : seed % 2 == 0 ? CYAN_GLASS : DIM;
        }
        if (h == height) {
            return neon;
        }
        boolean window = h % 3 != 0 && Math.floorMod(lx + z, 3) != 0;
        return window ? (hash(seed, lx + z, h / 3) % 5 == 0 ? WARM : WINDOW) : SKINS[seed % SKINS.length];
    }

    private static boolean tall(int i, int j) {
        return shopOf(i, j) < 0 && (kind(i, j) == TOWER || kind(i, j) == SCREEN);
    }

    /** Glazed walkways over the streets that run north to south, between towers facing each other. */
    private static BlockState skybridge(int x, int h, int dz) {
        int line = Math.floorDiv(x + HALF + LOT / 2, LOT); // (the street between lots line - 1 and line)
        int j = Math.min(LOTS - 1, (dz + HALF) / LOT);
        if (line <= 0 || line >= LOTS || !tall(line - 1, j) || !tall(line, j) || hash(line, j, 30) % 2 != 0) {
            return null;
        }
        int y = 24 + hash(line, j, 31) % 16;
        int lz = dz - centre(j);
        if (h < y || h > y + 4 || Math.abs(lz) > 2) {
            return null;
        }
        if (x < centre(line - 1) + halfWidth(line - 1, j) + 1 || x > centre(line) - halfWidth(line, j) - 1) {
            return null;
        }
        if (h == y) {
            return Math.abs(lz) == 2 ? COOL : TILES;
        }
        if (h == y + 4) {
            return GRAY;
        }
        return Math.abs(lz) == 2 ? CYAN_GLASS : AIR;
    }

    // --- the streets -------------------------------------------------------------------------------------------------

    private static final String[] GANTRY = {"NEON", "BYTE", "SYNC", "NOVA", "RAMEN", "BAR", "NIGHT"};

    /**
     * Lamps and planters at the kerbs, noodle stalls, vending machines and benches, and over the road signed gantries and
     * sagging cables.
     */
    private static BlockState street(int x, int h, int dz) {
        if (h > 16) {
            return null;
        }
        int ox = off(x);
        int oz = off(dz);
        boolean roadX = ox <= halfStreet(x);
        boolean roadZ = oz <= halfStreet(dz);
        if (roadX == roadZ) {
            return null; // (a crossing, or inside a lot)
        }
        int side = roadX ? ox : oz;
        int half = halfStreet(roadX ? x : dz);
        int along = Math.floorMod(roadX ? dz : x, LOT);
        int signed = roadX ? Math.floorMod(x + HALF + LOT / 2, LOT) - LOT / 2 : Math.floorMod(dz + HALF + LOT / 2, LOT) - LOT / 2;
        int block = Math.floorDiv(roadX ? dz : x, LOT);
        int line = Math.floorDiv((roadX ? x : dz) + HALF + LOT / 2, LOT);
        int seed = hash(block, line, roadX ? 50 : 51);
        if (along == 37 && seed % 2 == 0) {
            BlockState neon = NEONS[seed / 3 % NEONS.length];
            if (side == half) {
                return h <= 9 ? (h % 3 == 0 ? neon : IRON) : null;
            }
            if (h == 9) {
                return TILES;
            }
            String word = GANTRY[seed / 7 % GANTRY.length];
            int wide = word.length() * 4 - 1;
            // (along the roads that run north to south it reads for one walking south, from the gate)
            int col = wide / 2 + (roadX ? -signed : signed);
            if (h >= 10 && h <= 16 && col >= -1 && col <= wide) {
                return h >= 11 && h <= 15 && letter(word, col, 15 - h) ? neon : BLACK;
            }
            return null;
        }
        // cables hung across, sagging in the middle, a paper lamp on some
        if (along % 13 == 3 && seed % 3 != 0 && side < half) {
            int y = 8 + (signed * signed) / 12;
            if (h == y) {
                return Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS,
                        roadX ? net.minecraft.core.Direction.Axis.X : net.minecraft.core.Direction.Axis.Z);
            }
            if (h == y - 1 && Math.floorMod(signed, 4) == 2) {
                return Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
            }
        }
        if (side == half && along % 12 == 6) {
            return h <= 5 ? TILES : h == 6 ? WARM : null;
        }
        if (side == half && along % 24 == 0) {
            return h == 1 ? BUSH : null;
        }
        // against the kerb, in some blocks: a noodle stall, vending machines or a bench
        if (along >= 14 && along <= 22 && side >= half - 2 && side <= half - 1) {
            int kind = hash(block, line * 2 + (signed > 0 ? 1 : 0), roadX ? 52 : 53) % 5;
            BlockState neon = NEONS[kind % NEONS.length];
            boolean back = side == half - 1;
            if (kind == 0 || kind == 1) {
                if (h == 4) {
                    return Math.floorMod(along, 2) == 0 ? (kind == 0 ? RED : MAGENTA) : QUARTZ;
                }
                if ((along == 14 || along == 22) && h <= 3) {
                    return Blocks.DARK_OAK_FENCE.defaultBlockState();
                }
                if (!back && h == 1) {
                    return Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING,
                            net.minecraft.core.Direction.UP);
                }
                if (back && h == 1) {
                    return along % 3 == 0 ? Blocks.SMOKER.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
                }
                return back && h == 3 && along % 4 == 0 ? WARM : null;
            }
            if (kind == 2 && back && along >= 16 && along <= 20 && h <= 3) {
                if (along % 2 != 0) {
                    return h == 3 ? neon : GRAY;
                }
                return h == 3 ? COOL : h == 2 ? CYAN_GLASS : WHITE;
            }
            if (kind == 3 && back && h == 1) {
                return along == 14 || along == 22 ? BUSH : Blocks.DARK_OAK_STAIRS.defaultBlockState();
            }
        }
        return null;
    }

    /** Holograms of coloured light hung over the avenues: great carp swimming in the air, and rings round them. */
    private static BlockState hologram(int x, int h, int dz) {
        for (int[] c : new int[][]{{0, -75}, {-75, 0}, {75, 0}, {0, 75}}) {
            int a = x - c[0];
            int b = dz - c[1];
            if (Math.abs(a) > 13 || Math.abs(b) > 13 || h < 17 || h > 33) {
                continue;
            }
            int up = h - 25;
            double r = Math.sqrt(a * a + b * b);
            if (up == -7 && Math.abs(r - 12.0D) < 0.5D) {
                return Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
            }
            // the fish: a long body that bends, a forked tail, an eye
            double bend = Math.sin(a * 0.3D) * 2.0D;
            double w = b - bend;
            double body = a * a / 64.0D + up * up / 9.0D + w * w / 5.0D;
            if (body <= 1.0D) {
                if (a == 5 && up == 1) {
                    return COOL;
                }
                return body > 0.55D ? (Math.floorMod(a + up, 4) == 0 ? Blocks.WHITE_STAINED_GLASS.defaultBlockState()
                        : Blocks.MAGENTA_STAINED_GLASS.defaultBlockState()) : null;
            }
            if (a <= -8 && a >= -12 && Math.abs(w) < 1.0D && Math.abs(up) <= -a - 7 && Math.abs(up) >= -a - 10) {
                return Blocks.PINK_STAINED_GLASS.defaultBlockState();
            }
            if (a >= -3 && a <= 1 && Math.abs(w) < 1.0D && up >= 3 && up <= 5 - Math.abs(a + 1) / 2) {
                return Blocks.PINK_STAINED_GLASS.defaultBlockState();
            }
        }
        return null;
    }

    // --- what clings to the towers -----------------------------------------------------------------------------------

    private static final String[] BLADES = {"BAR", "NOVA", "SYNC", "BYTE", "VIP", "CLUB"};

    /** Outside a tower's walls (half widths a, b): upright signs, balconies, cooling boxes and pipes. */
    private static BlockState clinging(int seed, int x, int h, int z, int a, int b, int height) {
        if (h < 6 || h >= height * 3 / 5) {
            return null;
        }
        // an upright sign standing out from the face toward the gate, near one corner
        int out = -z - b;
        int at = (hash(seed, 3, 60) % 2 == 0 ? 1 : -1) * (a - 3);
        if (x == at && out >= 1 && out <= 5 && hash(seed, 5, 60) % 3 != 0) {
            String word = BLADES[hash(seed, 4, 60) % BLADES.length];
            int top = 10 + word.length() * 6;
            if (h <= top + 1 && h >= 10 && top + 1 < height * 3 / 5) {
                BlockState neon = NEONS[hash(seed, 6, 60) % NEONS.length];
                int row = top - h;
                if (row < 0 || out == 1 || out == 5) {
                    return neon == EMBER ? PINK : neon;
                }
                int index = row / 6;
                boolean lit = index < word.length() && row % 6 < 5 && letter(word.substring(index, index + 1), out - 2, row % 6);
                return lit ? WARM : BLACK;
            }
        }
        boolean onX = Math.abs(x) == a + 1 && Math.abs(z) < b;
        boolean onZ = Math.abs(z) == b + 1 && Math.abs(x) < a;
        if (!onX && !onZ) {
            return null;
        }
        int along = onX ? z : x;
        int face = onX ? (x > 0 ? 1 : 2) : (z > 0 ? 3 : 4);
        if (along == (face % 2 == 0 ? 4 : -4) && hash(seed, face, 61) % 2 == 0) {
            return h % 9 == 0 ? IRON : Blocks.LIGHTNING_ROD.defaultBlockState();
        }
        if (h % 12 == 9 && Math.abs(along) <= 3 && hash(seed, face, h) % 3 == 0) {
            return Blocks.SMOOTH_STONE_SLAB.defaultBlockState(); // a balcony
        }
        if (h % 12 == 10 && Math.abs(along) <= 3 && hash(seed, face, h - 1) % 3 == 0) {
            return BARS;
        }
        if (h % 4 == 2 && hash(seed * 13 + face, along, h) % 19 == 0) {
            return LIGHT_GRAY; // a cooling box under a window
        }
        return null;
    }

    // --- the shops ---------------------------------------------------------------------------------------------------

    private static final String[] SIGNS = {"SUCATA", "ARMAS", "CYBER"};

    /**
     * A shop in a lot of its own: a counter before the keeper, a back wall of screens and vending machines, a long teal
     * canopy edged in light with the shop's great sign on it, and a tall beacon to be found by from afar.
     */
    private static BlockState shop(int index, int x, int h, int dz) {
        Stall stall = STALLS.get(index);
        int lx = x - stall.keeper().getX();
        int lz = dz - (stall.keeper().getZ() - CZ);
        int fx = index == 0 ? 1 : index == 1 ? -1 : 0;
        int fz = index == 2 ? -1 : 0;
        int depth = lx * fx + lz * fz; // (toward the customer)
        int side = lx * fz - lz * fx; // (rightward, as the customer sees)
        BlockState neon = index == 0 ? EMBER : index == 1 ? COOL : PINK;
        // the beacon behind
        if (depth >= -9 && depth <= -7 && Math.abs(side) <= 1 && h <= 50) {
            return h % 6 == 0 || h > 46 ? neon : side == 0 && depth == -8 ? IRON : BARS;
        }
        if (depth < -4 || depth > 6 || Math.abs(side) > 14 || h > 15) {
            return null;
        }
        if (h >= 6) {
            if (h <= 7) {
                return depth == 6 || Math.abs(side) == 14 ? (h == 6 ? neon : TEAL) : depth <= 5 ? TEAL : null;
            }
            // the sign standing on the canopy's front
            if (depth == 4 && h <= 14) {
                String word = SIGNS[index];
                int col = side + (word.length() * 4 - 1) / 2;
                if (Math.abs(side) <= word.length() * 2 + 1) {
                    return letter(word, col, 13 - h) ? BLACK : h == 8 || h == 14 ? ORANGE : WARM;
                }
            }
            return null;
        }
        if (depth == -4) {
            if (Math.abs(side) > 12) {
                return IRON;
            }
            if (h == 5) {
                return neon;
            }
            // the screens and the machines
            return Math.floorMod(side, 5) == 0 ? WHITE : h >= 2 && h <= 4 ? (h == 3 && Math.floorMod(side, 5) == 2 ? neon : CYAN_GLASS) : GRAY;
        }
        if (Math.abs(side) == 13 && (depth == 5 || depth == -3)) {
            return RED;
        }
        if (depth == 1 && Math.abs(side) <= 4) {
            return h == 1 ? QUARTZ : AIR;
        }
        if (h == 5) {
            return depth == 5 || Math.floorMod(side, 6) == 0 && depth == 0 ? COOL : AIR;
        }
        if (depth == -3 && Math.abs(side) >= 7 && Math.abs(side) <= 11 && h <= 3) {
            return h == 2 ? (side % 2 == 0 ? PINK : GREEN) : BLUE;
        }
        return AIR;
    }
}
