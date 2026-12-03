package com.marco.otherside.worldgen.plaza;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * 1.72.0: the Fountain Island inside a castle. Built as the construction notes ask (a plan of circles and squares, towers the
 * tallest, odd heights, a dark dirty foot and a clean top, depth on every face):
 * <ul>
 * <li>The curtain wall ({@link #WALL_R}): a ring of stone round the whole park, its foot of deepslate, its face broken by
 * pilasters and arrow slits, a corbelled parapet with merlons over a walk lit by lanterns.</li>
 * <li>Twelve round towers along it ({@link #WALL_TOWERS}), crenellated, under cones of tiles with a gold point, lit inside.</li>
 * <li>The gatehouse at the south, where the path from the arrival ends: two taller drum towers and an arch closed by a
 * portcullis.</li>
 * <li>Four castles inside the wall ({@link #KEEPS}, on the diagonals): square keeps with a roof of tiles, a round turret at each
 * corner, lit windows and a door toward the fountain.</li>
 * <li>Four great castles behind it ({@link #FAR}), each on an island of its own floating round the main one: a tall keep, four
 * towers, a spire in the middle and a smaller tower, their windows lit, standing over the wall from the square.</li>
 * </ul>
 */
public final class PlazaCastle {

    /** The curtain wall's middle line (radius from the fountain). */
    public static final int WALL_R = 150;
    /** The walk on the wall: its floor's height (h, above the square's floor). */
    public static final int WALK = 12;
    /** The towers along the wall. */
    public static final int WALL_TOWERS = 12;
    private static final int TOWER_R = 6;
    private static final int TOWER_BODY = 23;
    private static final int TOWER_ROOF = 9;
    /** The gate: its middle on the wall (south, x = 0) and the two drum towers either side of it (x = +-GATE_TOWER_X). */
    public static final int GATE_Z = 150;
    public static final int GATE_TOWER_X = 12; // (1.73.0: farther apart, so their feet leave the whole way through clear)
    /** The castles inside the wall: their keeps' middles (x, z). */
    public static final int[][] KEEPS = {{79, 79}, {-79, 79}, {79, -79}, {-79, -79}};
    private static final int KEEP_HALF = 7;
    private static final int KEEP_BODY = 21;
    /** The great castles behind the wall: their islands' middles (x, z), each castle's size (keep's half-width). */
    public static final int[][] FAR = {{214, 78}, {-60, 219}, {-216, -70}, {72, -216}};
    private static final int FAR_ISLAND_R = 30;
    private static final int FAR_HALF = 10;
    private static final int FAR_BODY = 33;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState MOSSY_BRICKS = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED_BRICKS = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final BlockState DEEP_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState DEEP_CRACKED = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState COBBLED_DEEP = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState SMOOTH_STONE = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState BRICK_WALL = Blocks.STONE_BRICK_WALL.defaultBlockState();
    private static final BlockState ROOF = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState PANE = Blocks.GLASS_PANE.defaultBlockState();
    private static final BlockState LIT_WINDOW = Blocks.GLOWSTONE.defaultBlockState();
    private static final BlockState PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState SLAB = Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);

    private PlazaCastle() {
    }

    private static double r(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** Stone for a wall {@code height} high at {@code h}: deepslate at the foot, mossy bricks above, clean bricks at the top. */
    private static BlockState stone(int x, int y, int z, int h, int height) {
        double t = (h + (PlazaPlan.unit(x >> 2, y >> 2, z >> 2) - 0.5D) * 4.0D) / height;
        double u = PlazaPlan.unit(x, y + 777, z);
        if (t < 0.16D) {
            return u < 0.1D ? DEEP_CRACKED : u < 0.2D ? COBBLED_DEEP : DEEP_BRICKS;
        }
        if (t < 0.45D) {
            return u < 0.1D ? MOSSY_BRICKS : u < 0.15D ? CRACKED_BRICKS : STONE_BRICKS;
        }
        return u < 0.07D ? CRACKED_BRICKS : u < 0.1D ? ANDESITE : STONE_BRICKS;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Where things stand
    // ---------------------------------------------------------------------------------------------------------------------

    /** The middle of the wall tower nearest the angle {@code a} (radians), as x, z. */
    private static int[] wallTower(double a) {
        double step = Math.PI * 2.0D / WALL_TOWERS;
        int k = (int) Math.round(a / step - 0.5D);
        double at = (k + 0.5D) * step;
        return new int[]{(int) Math.round(Math.cos(at) * WALL_R), (int) Math.round(Math.sin(at) * WALL_R)};
    }

    /** The middles of all the wall towers (for the tests). */
    public static int[][] wallTowers() {
        int[][] out = new int[WALL_TOWERS][];
        double step = Math.PI * 2.0D / WALL_TOWERS;
        for (int k = 0; k < WALL_TOWERS; k++) {
            out[k] = wallTower((k + 0.5D) * step);
        }
        return out;
    }

    /**
     * How far (x, z) is from the castle's walls, towers and keeps (0 or less: on them). The park's hills flatten and its trees
     * keep away near them.
     */
    public static double clearance(int x, int z) {
        double r = r(x, z);
        double d = Math.abs(r - WALL_R) - 4.0D;
        int[] t = wallTower(Math.atan2(z, x));
        d = Math.min(d, r(x - t[0], z - t[1]) - TOWER_R - 2.0D);
        d = Math.min(d, Math.min(r(x - GATE_TOWER_X, z - GATE_Z), r(x + GATE_TOWER_X, z - GATE_Z)) - TOWER_R - 3.0D);
        for (int[] k : KEEPS) {
            d = Math.min(d, Math.max(Math.abs(x - k[0]), Math.abs(z - k[1])) - KEEP_HALF - 5.0D);
        }
        return d;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The islands of the great castles
    // ---------------------------------------------------------------------------------------------------------------------

    private static double farEdge(int i, double a) {
        return FAR_ISLAND_R + 3.0D * Math.sin(3.0D * a + i) + 2.0D * Math.sin(7.0D * a + i * 2.0D);
    }

    /** The grass's height on one of the great castles' islands at (x, z), or MIN_VALUE where there is none. */
    public static int islandTop(int x, int z) {
        for (int i = 0; i < FAR.length; i++) {
            int dx = x - FAR[i][0];
            int dz = z - FAR[i][1];
            double rr = r(dx, dz);
            if (rr > FAR_ISLAND_R + 6.0D) {
                continue;
            }
            double e = farEdge(i, Math.atan2(dz, dx));
            if (rr > e) {
                return Integer.MIN_VALUE;
            }
            int drop = rr > e - 3.0D ? (int) Math.round((rr - (e - 3.0D)) * 0.8D) : 0;
            return PlazaPlan.G - drop;
        }
        return Integer.MIN_VALUE;
    }

    /** The lowest rock of a great castle's island at (x, z) (its top: {@link #islandTop}). */
    public static int islandBottom(int x, int z) {
        for (int i = 0; i < FAR.length; i++) {
            int dx = x - FAR[i][0];
            int dz = z - FAR[i][1];
            double rr = r(dx, dz);
            if (rr > FAR_ISLAND_R + 6.0D) {
                continue;
            }
            double k = Math.max(0.0D, 1.0D - rr / farEdge(i, Math.atan2(dz, dx)));
            double ragged = (PlazaPlan.unit(x >> 2, 3, z >> 2) - 0.5D) * 7.0D + (PlazaPlan.unit(x, 4, z) - 0.5D) * 2.0D;
            return (int) Math.round(PlazaPlan.G - 4 - Math.pow(k, 0.6D) * 56.0D + ragged);
        }
        return Integer.MAX_VALUE;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Building
    // ---------------------------------------------------------------------------------------------------------------------

    /** What the castle puts at a block (h above the square's floor): a block, AIR for an opening, or null where it leaves it. */
    public static BlockState at(int x, int y, int z) {
        int h = y - PlazaPlan.G;
        double r = r(x, z);
        if (r < 90.0D || h < -8 || h > 75) {
            return null;
        }
        BlockState s;
        if (r > WALL_R + 20.0D) {
            for (int i = 0; i < FAR.length; i++) {
                if ((s = farCastle(i, x, y, z, h)) != null) {
                    return s;
                }
            }
            return null;
        }
        // the gatehouse's drum towers, taller than the rest
        if (Math.abs(z - GATE_Z) <= 10) {
            for (int side = -1; side <= 1; side += 2) {
                if ((s = tower(x, y, z, h, side * GATE_TOWER_X, GATE_Z, TOWER_R + 1, TOWER_BODY + 6, TOWER_ROOF + 2, -6, false, true)) != null) {
                    return s;
                }
            }
        }
        if (Math.abs(r - WALL_R) <= TOWER_R + 2.0D) {
            int[] t = wallTower(Math.atan2(z, x));
            if ((s = tower(x, y, z, h, t[0], t[1], TOWER_R, TOWER_BODY, TOWER_ROOF, -6, false, true)) != null) {
                return s;
            }
            if ((s = wall(x, y, z, h, r)) != null) {
                return s;
            }
        }
        for (int[] k : KEEPS) {
            if (Math.abs(x - k[0]) <= KEEP_HALF + 6 && Math.abs(z - k[1]) <= KEEP_HALF + 6) {
                return keepCastle(k, x, y, z, h);
            }
        }
        return null;
    }

    /** The curtain wall at a block ({@code r}: its distance from the fountain). */
    private static BlockState wall(int x, int y, int z, int h, double r) {
        double d = r - WALL_R; // + outward
        if (d < -3.5D || d > 3.5D || h < -6 || h > WALK + 3) {
            return null;
        }
        double along = Math.atan2(z, x) * WALL_R; // the arc's length along the wall
        int m = Mth.floor(along);
        // the gate (south): an arch closed by a portcullis
        if (z > 0 && Math.abs(x) <= 3 && h >= 1) {
            int arch = 8 - (Math.abs(x) == 3 ? 2 : Math.abs(x) == 2 ? 1 : 0);
            if (h <= arch) {
                if (d < -2.5D || d > 2.5D) {
                    return null;
                }
                return Math.abs(d) <= 0.5D && h >= 6 ? BARS : AIR; // (1.83.0: raised, the way to the city)
            }
            if (h == arch + 1 && Math.abs(d) <= 2.5D) {
                return CHISELED; // the arch's ring
            }
        }
        if (z > 0 && Math.abs(x) <= 3 && h == 0) {
            // the way through the gate: the path's own floor, a band of chiseled stone under the portcullis
            return Math.abs(d) <= 0.5D ? CHISELED : Math.abs(x) == 3 ? ANDESITE : stone(x, y, z, WALK, WALK + 2);
        }
        boolean pilaster = Math.floorMod(m, 14) < 3;
        if (d > 2.5D) {
            // the outer face's depth: pilasters, and the corbels under the parapet, which stands out over them
            if (h >= WALK - 1 && h <= WALK + 1) {
                return h == WALK - 1 ? CHISELED : stone(x, y, z, h, WALK + 2);
            }
            if (h == WALK + 2) {
                return (Math.floorMod(m, 4) < 2) ? stone(x, y, z, h, WALK + 2) : AIR;
            }
            if (pilaster && h <= WALK - 2) {
                return h == WALK - 2 ? CHISELED : stone(x, y, z, h, WALK + 2);
            }
            return null;
        }
        if (d < -2.5D) {
            // the inner face: a lantern on a corbel every sixteen blocks
            if (Math.floorMod(m, 16) == 8) {
                return h == 4 ? CHISELED : h == 5 ? LANTERN : null;
            }
            return null;
        }
        if (h <= WALK) {
            // arrow slits on the outer face, between the pilasters
            if (d > 1.5D && (h == 6 || h == 7) && Math.floorMod(m, 14) == 8) {
                return AIR;
            }
            return h == WALK ? (d > 1.5D || d < -1.5D ? CHISELED : SMOOTH_STONE) : stone(x, y, z, h, WALK + 2);
        }
        if (d > 1.5D) {
            // the parapet, its merlons
            return h <= WALK + 1 ? stone(x, y, z, h, WALK + 2) : h == WALK + 2 ? (Math.floorMod(m, 4) < 2 ? stone(x, y, z, h, WALK + 2) : AIR) : AIR;
        }
        if (d < -1.5D) {
            // a low wall on the inner side, lanterns on it
            if (h == WALK + 1) {
                return BRICK_WALL;
            }
            return h == WALK + 2 && Math.floorMod(m, 12) == 6 ? LANTERN : AIR;
        }
        return AIR; // the walk, kept clear
    }

    /**
     * A round tower: its middle (cx, cz), radius {@code R}, its body {@code body} high (a parapet with merlons on corbels at the
     * top), a cone of tiles {@code roof} high with a gold point. {@code solid}: filled (a far castle's, its windows lit);
     * else hollow with floors and hanging lanterns, its windows of glass. {@code onWall}: doors where the wall's walk meets it.
     */
    private static BlockState tower(int x, int y, int z, int h, int cx, int cz, int R, int body, int roof, int foot, boolean solid,
                                    boolean onWall) {
        int dx = x - cx;
        int dz = z - cz;
        double r = r(dx, dz);
        if (r > R + 1.5D || h < foot || h > body + roof + 4) {
            return null;
        }
        if (h > body + 1) {
            if (r > R + 1.0D) {
                return null;
            }
            int k = h - (body + 2);
            double cone = (R + 1.0D) * (1.0D - (k + 0.5D) / (roof + 1.0D));
            if (k <= roof && r <= Math.max(cone, 0.5D)) {
                return k >= roof - 1 ? GOLD : ROOF;
            }
            return k == roof + 1 && r < 0.5D ? Blocks.END_ROD.defaultBlockState() : null;
        }
        double ang = Math.atan2(dz, dx);
        int around = Mth.floor(ang * (R + 1.0D));
        if (r > R + 0.5D) {
            // the corbels and the parapet standing out over the face; a plinth round the foot
            if (h >= body - 1) {
                return h == body - 1 ? CHISELED : h == body ? stone(x, y, z, h, body) : Math.floorMod(around, 4) < 2 ? stone(x, y, z, h, body) : AIR;
            }
            if (h <= 1 && h >= foot) {
                return h == 1 ? SLAB : CHISELED;
            }
            return null;
        }
        boolean ring = r > R - 1.0D;
        if (ring) {
            if (h >= body) {
                return h == body ? stone(x, y, z, h, body) : Math.floorMod(around, 4) < 2 ? stone(x, y, z, h, body) : AIR;
            }
            if (onWall) {
                double rr = r(x, z);
                // through the tower along the wall's walk, and a door at the foot toward the fountain
                if (Math.abs(rr - WALL_R) <= 1.5D && h >= WALK + 1 && h <= WALK + 2) {
                    return AIR;
                }
                double toCentre = -(dx * cx + dz * cz) / (r * Math.max(1.0D, r(cx, cz)));
                if (toCentre > 0.93D && h >= 1 && h <= 3) {
                    return AIR;
                }
            }
            boolean axis = Math.abs(dx) <= 0 || Math.abs(dz) <= 0;
            int level = Math.floorMod(h - 4, 7);
            if (axis && h >= 4 && h <= body - 4 && level <= 1) {
                return solid ? LIT_WINDOW : PANE;
            }
            return stone(x, y, z, h, body);
        }
        // inside
        if (h <= 0) {
            return h == 0 ? SMOOTH_STONE : STONE_BRICKS;
        }
        if (solid) {
            return STONE_BRICKS;
        }
        if (h == body || onWall && h == WALK) {
            return SMOOTH_STONE;
        }
        if (h % 8 == 0 && h < body) {
            return r < 1.0D && h + 8 < body ? AIR : PLANKS; // floors, a hatch-like gap in the lower ones
        }
        if (r < 0.5D && (h + 1) % 8 == 0 || r < 0.5D && h == body - 1 || onWall && r < 0.5D && h == WALK - 1) {
            return HANGING_LANTERN;
        }
        return AIR;
    }

    /**
     * A square keep: its middle (cx, cz), half-width {@code half}, its walls {@code body} high (a corbelled parapet with merlons)
     * and a roof of tiles inside the parapet. {@code solid}: filled, its windows lit; else hollow (two floors, lanterns) with
     * glass windows and a door on each face looking toward the fountain.
     */
    private static BlockState keep(int x, int y, int z, int h, int cx, int cz, int half, int body, boolean solid) {
        int dx = x - cx;
        int dz = z - cz;
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        int m = Math.max(ax, az);
        if (m > half + 1 || h < -6 || h > body + half + 3) {
            return null;
        }
        if (h > body + 1) {
            // the roof: a pyramid of tiles stepping in from the parapet, a gold point
            int k = h - (body + 1);
            int edge = half - 1 - k;
            if (edge >= 0 && m <= edge) {
                return edge == 0 ? GOLD : ROOF;
            }
            if (edge == -1 && m == 0) {
                return Blocks.END_ROD.defaultBlockState();
            }
            return null;
        }
        int along = ax == m ? dz : dx; // along the face
        if (m == half + 1) {
            if (h >= body - 1) {
                return h == body - 1 ? CHISELED : h == body ? stone(x, y, z, h, body) : (Math.floorMod(along, 4) < 2 ? stone(x, y, z, h, body) : AIR);
            }
            if (h <= 1) {
                return h == 1 ? SLAB : CHISELED;
            }
            return null;
        }
        if (m == half) {
            if (h > body) {
                return AIR;
            }
            if (!solid && h >= 1 && h <= 4 && Math.abs(along) <= 1 && (h <= 3 || along == 0)) {
                // doors toward the fountain (on the faces turned to it)
                boolean facesIn = ax == m ? dx * cx < 0 : dz * cz < 0;
                if (facesIn) {
                    return AIR;
                }
            }
            int level = Math.floorMod(h - 5, 6);
            if (h >= 5 && h <= body - 3 && level <= 1 && Math.floorMod(along + half, 4) == 2 && Math.abs(along) < half - 1) {
                return solid ? LIT_WINDOW : PANE;
            }
            if (h == body - 1 || h == 0) {
                return CHISELED; // bands
            }
            return stone(x, y, z, h, body);
        }
        if (h <= 0) {
            return h == 0 ? SMOOTH_STONE : STONE_BRICKS;
        }
        if (h == body) {
            return SMOOTH_STONE;
        }
        if (h == body + 1) {
            return AIR;
        }
        if (solid) {
            return STONE_BRICKS;
        }
        if (h == 10) {
            return PLANKS;
        }
        if ((h == 9 || h == body - 1) && ax == 3 && az == 3) {
            return HANGING_LANTERN;
        }
        return AIR;
    }

    /** One of the castles inside the wall: a keep with a round turret at each corner. */
    private static BlockState keepCastle(int[] k, int x, int y, int z, int h) {
        BlockState s;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if ((s = tower(x, y, z, h, k[0] + sx * KEEP_HALF, k[1] + sz * KEEP_HALF, 3, KEEP_BODY + 6, 7, -6, false, false)) != null) {
                    return s;
                }
            }
        }
        return keep(x, y, z, h, k[0], k[1], KEEP_HALF, KEEP_BODY, false);
    }

    /** A great castle on its island behind the wall: a tall keep, four towers, a spire in the middle and a smaller tower. */
    private static BlockState farCastle(int i, int x, int y, int z, int h) {
        int cx = FAR[i][0];
        int cz = FAR[i][1];
        if (Math.abs(x - cx) > FAR_ISLAND_R || Math.abs(z - cz) > FAR_ISLAND_R) {
            return null;
        }
        BlockState s;
        // the spire rising from the keep's middle, tallest of all
        if ((s = tower(x, y, z, h, cx, cz, 4, FAR_BODY + 22, 14, FAR_BODY - 1, true, false)) != null) {
            return s;
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if ((s = tower(x, y, z, h, cx + sx * FAR_HALF, cz + sz * FAR_HALF, 4, FAR_BODY + 10 + ((sx + sz + i) & 1) * 4, 11, -6, true, false)) != null) {
                    return s;
                }
            }
        }
        // a smaller tower out to one side, so no two castles look alike
        int ox = (i & 1) == 0 ? 17 : -17;
        int oz = (i & 2) == 0 ? 6 : -6;
        if ((s = tower(x, y, z, h, cx + ox, cz + oz, 3, 25, 8, -6, true, false)) != null) {
            return s;
        }
        if ((s = keep(x, y, z, h, cx, cz, FAR_HALF, FAR_BODY, true)) != null) {
            return s;
        }
        // a low wall joining the small tower to the keep
        int jx = x - cx;
        int jz = z - cz;
        if (Integer.signum(jx) == Integer.signum(ox) && Math.abs(jx) > FAR_HALF && Math.abs(jx) < Math.abs(ox)
                && Math.abs(jz - oz * (jx / (double) ox)) <= 1.0D && h >= -2 && h <= 9) {
            return h == 9 ? (Math.floorMod(jx, 2) == 0 ? stone(x, y, z, h, 10) : null) : stone(x, y, z, h, 10);
        }
        return null;
    }
}
