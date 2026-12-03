package com.marco.otherside.worldgen.plaza;

import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 1.83.0: the retro-future city, an island beside the Fountain Island, reached by a bridge from its south gate. A rounded
 * square deck ({@link #HALF}) over a cone of dark metal with glowing seams; two avenues lit along their edges; in the
 * middle an atom on a mast; domed towers with bands of cyan glass, saucer rings and antennas; three shops under neon
 * canopies, their keepers dealing in Bytecoins ({@link #STALLS}).
 */
public final class PlazaCity {

    /** The deck's middle (x = 0) and half width. */
    public static final int CZ = 312;
    public static final int HALF = 52;
    /** The bridge's half width, and where it leaves from (just past the gate). */
    public static final int BRIDGE_HALF = 4;
    public static final int BRIDGE_START = PlazaCastle.GATE_Z + 3;

    /** A shop: where its keeper stands and which way they face (a yaw). */
    public record Stall(PlazaMerchantEntity.Shop shop, BlockPos keeper, float yaw) {
    }

    public static final List<Stall> STALLS = List.of(
            new Stall(PlazaMerchantEntity.Shop.SCRAPPER, new BlockPos(-19, PlazaPlan.G + 1, CZ), -90.0F),
            new Stall(PlazaMerchantEntity.Shop.ARMORY, new BlockPos(19, PlazaPlan.G + 1, CZ), 90.0F),
            new Stall(PlazaMerchantEntity.Shop.CLINIC, new BlockPos(0, PlazaPlan.G + 1, CZ + 19), 180.0F));

    /** The towers: x, z (from the middle), radius, height. */
    private static final int[][] TOWERS = {
            {-33, -31, 8, 27}, {33, -31, 7, 21}, {-34, 31, 7, 19}, {34, 32, 8, 35},
            {-38, 0, 6, 15}, {38, -2, 6, 17}, {0, 40, 7, 41}};

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_GRAY = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState GRAY = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState CYAN = Blocks.CYAN_CONCRETE.defaultBlockState();
    private static final BlockState ORANGE = Blocks.ORANGE_CONCRETE.defaultBlockState();
    private static final BlockState MAGENTA = Blocks.MAGENTA_CONCRETE.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState CYAN_GLASS = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
    private static final BlockState LAMP = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState WARM = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState PINK = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState ROD = Blocks.END_ROD.defaultBlockState();
    private static final BlockState BUSH = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState()
            .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
    private static final BlockState DEEP = Blocks.POLISHED_DEEPSLATE.defaultBlockState();

    private PlazaCity() {
    }

    /** Whether the deck covers (x, z): a square with rounded corners. */
    private static boolean deck(int x, int dz, int shrink) {
        int half = HALF - shrink;
        double ax = Math.max(0, Math.abs(x) - (half - 16));
        double az = Math.max(0, Math.abs(dz) - (half - 16));
        return Math.abs(x) <= half && Math.abs(dz) <= half && ax * ax + az * az <= 16 * 16;
    }

    /** What the city puts at a block: a block, AIR to keep it clear, or null where it leaves it be. */
    public static BlockState at(int x, int y, int z) {
        int h = y - PlazaPlan.G;
        int dz = z - CZ;
        if (z >= BRIDGE_START && dz < -HALF + 1 && Math.abs(x) <= BRIDGE_HALF + 1) {
            return bridge(x, h, z);
        }
        if (Math.abs(x) > HALF || Math.abs(dz) > HALF || h < -40 || h > 56) {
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
        BlockState s = atom(x, h, dz);
        for (int i = 0; s == null && i < TOWERS.length; i++) {
            s = tower(TOWERS[i], i, x, h, dz);
        }
        if (s == null) {
            s = shops(x, h, dz);
        }
        if (s == null) {
            s = street(x, h, dz);
        }
        return s;
    }

    private static BlockState bridge(int x, int h, int z) {
        int a = Math.abs(x);
        if (h == 0) {
            return a == BRIDGE_HALF + 1 ? WHITE : a == BRIDGE_HALF ? (z % 4 == 0 ? LAMP : CYAN) : a == 0 ? LIGHT_GRAY : GRAY;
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

    private static BlockState under(int x, int h, int dz) {
        // an upside-down stepped cone of metal, with a glowing seam every few courses
        int shrink = (int) Math.round(-h * 1.25D) - 1;
        if (!deck(x, dz, Math.max(0, shrink))) {
            return null;
        }
        boolean skin = !deck(x, dz, Math.max(0, shrink) + 2);
        if (skin && h % 9 == -4) {
            return LAMP;
        }
        return h == -1 ? LIGHT_GRAY : skin ? (h % 3 == 0 ? IRON : DEEP) : DEEP;
    }

    private static BlockState floor(int x, int dz) {
        if (!deck(x, dz, 2)) {
            return WHITE;
        }
        int ax = Math.abs(x);
        int az = Math.abs(dz);
        double r = Math.sqrt(x * x + dz * dz);
        if (r <= 12.5D) {
            return r > 11.5D ? LAMP : r > 8.5D ? QUARTZ : r > 7.5D ? ORANGE : ((int) Math.floor(r) & 1) == 0 ? WHITE : CYAN;
        }
        if (ax <= 5 || az <= 5) {
            int side = ax <= 5 ? ax : az;
            int along = ax <= 5 ? az : ax;
            return side == 5 ? (along % 3 == 0 ? LAMP : CYAN) : side == 0 && along % 4 < 2 ? WHITE : BLACK;
        }
        return Math.floorMod(x, 6) == 0 || Math.floorMod(dz, 6) == 0 ? GRAY : LIGHT_GRAY;
    }

    /** The mast in the middle: a glowing core with three rings about it. */
    private static BlockState atom(int x, int h, int dz) {
        double r = Math.sqrt(x * x + dz * dz);
        if (r > 9.0D || h > 24) {
            return null;
        }
        if (h <= 2) {
            return r <= 3.5D - h ? QUARTZ : null;
        }
        if (h < 12 && x == 0 && dz == 0) {
            return IRON;
        }
        int cy = h - 15;
        double d = Math.sqrt(r * r + cy * cy);
        if (d <= 2.6D) {
            return PINK;
        }
        boolean flat = Math.abs(cy) == 0 && Math.abs(r - 7.0D) < 0.6D;
        boolean upX = x == 0 && Math.abs(Math.sqrt(dz * dz + cy * cy) - 7.0D) < 0.6D;
        boolean upZ = dz == 0 && Math.abs(Math.sqrt(x * x + cy * cy) - 7.0D) < 0.6D;
        if (flat || upX || upZ) {
            return ORANGE;
        }
        return h >= 12 && h <= 22 && x == 0 && dz == 0 ? ROD : null;
    }

    private static BlockState tower(int[] t, int index, int x, int h, int dz) {
        int tx = x - t[0];
        int tz = dz - t[1];
        int radius = t[2];
        int height = t[3];
        double r = Math.sqrt(tx * tx + tz * tz);
        if (r > radius + 4.5D || h > height + radius + 8) {
            return null;
        }
        BlockState accent = index % 3 == 0 ? ORANGE : index % 3 == 1 ? CYAN : MAGENTA;
        // the saucer ring two thirds up
        int saucer = height * 2 / 3;
        if (r > radius + 0.5D) {
            if (h == saucer && r <= radius + 3.5D) {
                return r > radius + 2.5D ? LAMP : WHITE;
            }
            return h == saucer + 1 && r <= radius + 1.5D ? accent : null;
        }
        // the door, toward the middle of the city
        int dx = Integer.signum(-t[0]);
        int dd = Integer.signum(-t[1]);
        boolean alongX = Math.abs(t[0]) >= Math.abs(t[1]);
        boolean door = alongX ? Integer.signum(tx) == dx && Math.abs(tz) <= 1 : Integer.signum(tz) == dd && Math.abs(tx) <= 1;
        if (h <= height) {
            if (r > radius - 1.0D) {
                if (door && h <= 3) {
                    return AIR;
                }
                if (h == 4 || h == height) {
                    return accent;
                }
                return h % 5 == 2 || h % 5 == 3 ? GLASS : WHITE;
            }
            if (h % 7 == 0) {
                return r < 1.5D ? WARM : QUARTZ;
            }
            return AIR;
        }
        // the dome and the antenna
        int up = h - height;
        double dome = Math.sqrt(r * r + up * up);
        if (dome <= radius + 0.4D) {
            return dome > radius - 0.9D ? (up % 3 == 0 ? accent : WHITE) : AIR;
        }
        if (tx == 0 && tz == 0) {
            return up <= radius + 4 ? BARS : up == radius + 5 ? PINK : up == radius + 6 ? ROD : null;
        }
        return null;
    }

    /** The three shops: a counter before the keeper, a back wall of screens, a canopy of neon over both. */
    private static BlockState shops(int x, int h, int dz) {
        for (int i = 0; i < STALLS.size(); i++) {
            Stall stall = STALLS.get(i);
            int kx = stall.keeper().getX();
            int kz = stall.keeper().getZ() - CZ;
            // (depth: toward the middle is positive; side: along the counter)
            int depth = i == 0 ? x - kx : i == 1 ? kx - x : kz - dz;
            int side = i == 2 ? x - kx : dz - kz;
            if (depth < -3 || depth > 3 || Math.abs(side) > 5 || h > 7) {
                continue;
            }
            BlockState neon = i == 0 ? ORANGE : i == 1 ? CYAN : MAGENTA;
            if (h == 5) {
                return Math.abs(side) == 5 || depth == 3 ? (Math.floorMod(side + depth, 2) == 0 ? LAMP : neon) : neon;
            }
            if (h == 6) {
                return depth == 0 && Math.abs(side) <= 3 ? PINK : null;
            }
            if (h > 5) {
                return null;
            }
            if (depth == -3) {
                return h == 2 || h == 3 ? (Math.abs(side) % 3 == 0 ? BLACK : CYAN_GLASS) : WHITE;
            }
            if (Math.abs(side) == 5 && (depth == 3 || depth == -2)) {
                return IRON;
            }
            if (depth == 1 && Math.abs(side) <= 4) {
                return h == 1 ? QUARTZ : AIR;
            }
            return AIR;
        }
        return null;
    }

    /** Lamp posts and planters along the avenues, and the rail round the edge. */
    private static BlockState street(int x, int h, int dz) {
        int ax = Math.abs(x);
        int az = Math.abs(dz);
        if (!deck(x, dz, 1)) {
            boolean entry = dz < 0 && ax <= BRIDGE_HALF;
            return !entry && h == 1 ? CYAN_GLASS : null;
        }
        int side = Math.min(ax, az);
        int along = Math.max(ax, az);
        if (side == 7 && along > 20 && along % 10 == 5) {
            return h <= 3 ? LIGHT_GRAY : h == 4 ? WARM : null;
        }
        if (side == 7 && along > 20 && along % 10 == 0) {
            return h == 1 ? BUSH : null;
        }
        return null;
    }
}
