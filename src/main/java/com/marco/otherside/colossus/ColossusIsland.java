package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.78.0: the island the colossus carries: a shelf of rock and earth on its back with grass, a stream falling off its
 * edges, an old twisted tree, a little wood, ruins (a tower, an arch, a domed shrine, broken columns), boulders heaped at
 * the shoulders, roots hanging under the rim and four thick roots reaching down to the ground, by which one climbs up.
 * <p>
 * It is a grid of blocks in the colossus's own frame ({@link ColossusWalk}), built once and the same every time: the
 * client draws it as blocks, and the same grid is what one stands on.
 */
public final class ColossusIsland {

    public static final int MIN_U = -34;
    public static final int MAX_U = 34;
    public static final int MIN_Y = 4;
    public static final int MAX_Y = 90;
    public static final int MIN_V = -52;
    public static final int MAX_V = 30;
    private static final int SIZE_U = MAX_U - MIN_U + 1;
    private static final int SIZE_Y = MAX_Y - MIN_Y + 1;
    private static final int SIZE_V = MAX_V - MIN_V + 1;
    /** The island's ground (the top block's height above the ground the colossus walks on, before its hills). */
    public static final int SHELF = 44;
    /** Its middle, its half width and half length. */
    private static final double MIDDLE_V = -11.0D;
    private static final double HALF_U = 28.0D;
    private static final double HALF_V = 37.0D;

    private static final BlockState[] BLOCKS = new BlockState[SIZE_U * SIZE_Y * SIZE_V];
    /** For each column, one above the highest block one can stand on (0: none). */
    private static final int[] TOP = new int[SIZE_U * SIZE_V];

    /**
     * A root one can climb: it hangs at ({@code u}, {@code v}) from {@code top} (a little above the island's rim there) to
     * just off the ground; {@code inward} is the way (along u) to step off onto the island.
     */
    public record Root(double u, double v, double top, int inward) {
    }

    public static final List<Root> ROOTS;

    static {
        RandomSource r = RandomSource.create(178_000L);
        shelf(r);
        stream();
        shoulders(r);
        tower(14, 6);
        arch(-15, -2);
        shrine(-9, -32);
        for (int[] c : new int[][]{{8, -26, 5}, {11, -29, 3}, {-18, -18, 4}, {19, -14, 6}, {5, 16, 3}}) {
            column(c[0], c[1], c[2]);
        }
        greatTree(r, 3, -17);
        for (int[] p : new int[][]{{-18, -30, 9}, {-14, -37, 11}, {-20, -12, 8}, {17, -30, 10}, {13, -38, 8}, {2, -42, 9},
                {-5, -40, 7}, {-11, 10, 8}, {21, -4, 7}, {-22, -3, 7}, {8, -36, 7}}) {
            pine(p[0], p[1], p[2]);
        }
        oak(r, -4, -46);
        oak(r, 20, -22);
        greenery(r);
        hanging(r);
        for (int u = MIN_U; u <= MAX_U; u++) {
            for (int v = MIN_V; v <= MAX_V; v++) {
                int top = 0;
                for (int y = MAX_Y; y >= MIN_Y; y--) {
                    if (solid(u, y, v)) {
                        top = y + 1;
                        break;
                    }
                }
                TOP[(u - MIN_U) * SIZE_V + v - MIN_V] = top;
            }
        }
        ROOTS = List.of(root(1, -14), root(-1, -20), root(1, 4), root(-1, 2));
    }

    private ColossusIsland() {
    }

    private static boolean in(int u, int y, int v) {
        return u >= MIN_U && u <= MAX_U && y >= MIN_Y && y <= MAX_Y && v >= MIN_V && v <= MAX_V;
    }

    private static int index(int u, int y, int v) {
        return ((u - MIN_U) * SIZE_Y + y - MIN_Y) * SIZE_V + v - MIN_V;
    }

    /** The block at ({@code u}, {@code y}, {@code v}) of the colossus's frame (the cell from u to u+1, and so on), or null. */
    @Nullable
    public static BlockState get(int u, int y, int v) {
        return in(u, y, v) ? BLOCKS[index(u, y, v)] : null;
    }

    private static void set(int u, int y, int v, @Nullable BlockState state) {
        if (in(u, y, v)) {
            BLOCKS[index(u, y, v)] = state;
        }
    }

    private static void fill(int u, int y, int v, BlockState state) {
        if (get(u, y, v) == null) {
            set(u, y, v, state);
        }
    }

    /** Whether one can stand on (or walk into) the block there. */
    public static boolean solid(int u, int y, int v) {
        BlockState s = get(u, y, v);
        return s != null && s.blocksMotion();
    }

    /** One above the highest block one can stand on in the column of the cell ({@code u}, {@code v}); 0 if there is none. */
    public static int top(int u, int v) {
        return u < MIN_U || u > MAX_U || v < MIN_V || v > MAX_V ? 0 : TOP[(u - MIN_U) * SIZE_V + v - MIN_V];
    }

    private static double noise(int u, int v, int salt) {
        int h = u * 73856093 ^ v * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535.0D;
    }

    /** Smooth noise (0..1) with features {@code scale} blocks across. */
    private static double smooth(double u, double v, double scale, int salt) {
        double x = u / scale;
        double z = v / scale;
        int ix = Mth.floor(x);
        int iz = Mth.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fz = fz * fz * (3.0D - 2.0D * fz);
        return Mth.lerp(fz, Mth.lerp(fx, noise(ix, iz, salt), noise(ix + 1, iz, salt)),
                Mth.lerp(fx, noise(ix, iz + 1, salt), noise(ix + 1, iz + 1, salt)));
    }

    /** How far in from the island's ragged edge the column is (0 at the edge, 1 in the middle; negative outside). */
    private static double inside(int u, int v) {
        double du = (u + 0.5D) / HALF_U;
        double dv = (v + 0.5D - MIDDLE_V) / HALF_V;
        double d = Math.sqrt(du * du + dv * dv);
        double ragged = (smooth(u, v, 6.0D, 1) - 0.5D) * 0.26D + (smooth(u, v, 3.0D, 2) - 0.5D) * 0.1D;
        return 1.0D - d - ragged;
    }

    /** The height of the island's ground block in the column. */
    private static int ground(int u, int v) {
        double hills = smooth(u, v, 13.0D, 3) * 3.4D + smooth(u, v, 6.0D, 4) * 1.2D - 1.6D;
        // a mound under the great tree and a rise at the shoulders
        double mound = Math.max(0.0D, 1.0D - Math.hypot(u - 3, v + 17) / 13.0D) * 3.0D;
        double rise = Mth.clamp((v - 8.0D) / 10.0D, 0.0D, 1.0D) * 3.0D;
        return SHELF + (int) Math.round(hills + mound + rise);
    }

    private static void shelf(RandomSource r) {
        for (int u = MIN_U; u <= MAX_U; u++) {
            for (int v = MIN_V; v <= MAX_V; v++) {
                double in = inside(u, v);
                if (in <= 0.0D) {
                    continue;
                }
                int top = ground(u, v);
                // thick in the middle, thin and jagged at the rim
                int depth = 2 + (int) (Math.pow(Math.min(1.0D, in * 1.5D), 0.6D) * 9.0D + smooth(u, v, 4.0D, 5) * 3.0D);
                if (in > 0.04D && in < 0.45D && noise(u, v, 6) > 0.9D) {
                    depth += 3 + (int) (noise(u, v, 7) * 6.0D); // a spur of rock hanging down
                }
                for (int y = top; y > top - depth; y--) {
                    int down = top - y;
                    BlockState s;
                    double pick = noise(u * 7 + y, v * 3 - y, 8);
                    if (down == 0) {
                        double patch = smooth(u, v, 5.0D, 9);
                        s = in < 0.09D ? (pick < 0.5D ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE).defaultBlockState()
                                : patch > 0.72D ? Blocks.MOSS_BLOCK.defaultBlockState()
                                : patch < 0.2D ? Blocks.COARSE_DIRT.defaultBlockState()
                                : Blocks.GRASS_BLOCK.defaultBlockState();
                    } else if (down <= 2) {
                        s = (pick < 0.25D ? Blocks.ROOTED_DIRT : Blocks.DIRT).defaultBlockState();
                    } else {
                        s = (pick < 0.35D ? Blocks.STONE : pick < 0.55D ? Blocks.ANDESITE : pick < 0.72D ? Blocks.TUFF
                                : pick < 0.85D ? Blocks.COBBLESTONE : pick < 0.93D ? Blocks.MOSSY_COBBLESTONE : Blocks.DEEPSLATE)
                                .defaultBlockState();
                    }
                    set(u, y, v, s);
                }
            }
        }
    }

    /** Two streams from a spring below the great tree to the island's sides, where they fall. */
    private static void stream() {
        int[][][] runs = {{{-3, -13}, {-8, -9}, {-13, -10}, {-19, -7}, {-24, -8}, {-30, -7}},
                {{4, -9}, {8, -5}, {10, 1}, {16, 0}, {22, 3}, {30, 3}}};
        for (int[][] run : runs) {
            int level = SHELF + 3;
            int[] last = null;
            for (int i = 0; i < run.length - 1; i++) {
                int steps = 12;
                for (int s = 0; s <= steps; s++) {
                    int u = (int) Math.round(Mth.lerp(s / (double) steps, run[i][0], run[i + 1][0]));
                    int v = (int) Math.round(Mth.lerp(s / (double) steps, run[i][1], run[i + 1][1]));
                    if (inside(u, v) <= 0.0D) {
                        if (last != null) {
                            fall(last[0] + Integer.signum(u - last[0]), last[1], level);
                            last = null;
                        }
                        break;
                    }
                    level = Math.min(level, ground(u, v));
                    for (int w = 0; w <= 1; w++) {
                        // a bed a block deep: the water lies level with the banks, stone under it
                        for (int y = MAX_Y; y > level; y--) {
                            set(u, y, v + w, null);
                        }
                        if (inside(u, v + w) > 0.0D) {
                            set(u, level, v + w, Blocks.WATER.defaultBlockState());
                            set(u, level - 1, v + w, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                        }
                    }
                    last = new int[]{u, v};
                }
            }
        }
    }

    /** The water falling from the rim at ({@code u}, {@code v}) almost to the ground. */
    private static void fall(int u, int v, int from) {
        for (int y = from; y >= 6; y--) {
            for (int w = 0; w <= 1; w++) {
                fill(u, y, v + w, Blocks.WATER.defaultBlockState());
            }
        }
    }

    /** Boulders heaped over the shoulders, behind the head. */
    private static void shoulders(RandomSource r) {
        int[][] rocks = {{-17, 17, 6}, {-9, 22, 7}, {1, 23, 6}, {11, 21, 7}, {19, 15, 5}, {-22, 8, 4}, {24, 8, 4}, {-3, 17, 5},
                {7, 15, 4}, {-13, 13, 4}};
        for (int[] rock : rocks) {
            boulder(r, rock[0], SHELF + 1 + r.nextInt(3), rock[1], rock[2]);
        }
        for (int i = 0; i < 16; i++) {
            int u = r.nextInt(40) - 20;
            int v = r.nextInt(56) - 42;
            if (inside(u, v) > 0.15D && Math.abs(u) > 4) {
                boulder(r, u, ground(u, v), v, 1 + r.nextInt(2));
            }
        }
    }

    private static void boulder(RandomSource r, int cu, int cy, int cv, int size) {
        double ru = size * (0.75D + r.nextDouble() * 0.4D);
        double ry = size * (0.7D + r.nextDouble() * 0.35D);
        double rv = size * (0.75D + r.nextDouble() * 0.4D);
        for (int u = cu - size - 1; u <= cu + size + 1; u++) {
            for (int y = cy - size - 1; y <= cy + size + 1; y++) {
                for (int v = cv - size - 1; v <= cv + size + 1; v++) {
                    double du = (u - cu) / ru;
                    double dy = (y - cy) / ry;
                    double dv = (v - cv) / rv;
                    if (du * du + dy * dy + dv * dv > 1.0D + (noise(u + y, v - y, 11) - 0.5D) * 0.35D) {
                        continue;
                    }
                    double pick = noise(u * 5 + y * 3, v * 7 - y, 12);
                    boolean mossy = get(u, y + 1, v) == null && dy > 0.35D && pick > 0.5D;
                    set(u, y, v, (mossy ? Blocks.MOSS_BLOCK : pick < 0.4D ? Blocks.STONE : pick < 0.65D ? Blocks.ANDESITE
                            : pick < 0.82D ? Blocks.TUFF : Blocks.COBBLESTONE).defaultBlockState());
                }
            }
        }
    }

    private static BlockState brick(int u, int y, int v) {
        double pick = noise(u * 11 + y, v * 5 + y * 3, 13);
        return (pick < 0.5D ? Blocks.STONE_BRICKS : pick < 0.72D ? Blocks.MOSSY_STONE_BRICKS : pick < 0.9D
                ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
    }

    /** A round old watchtower: a doorway, window slits, a floor half way and a broken crown. */
    private static void tower(int cu, int cv) {
        int base = ground(cu, cv);
        for (int u = cu - 4; u <= cu + 4; u++) {
            for (int v = cv - 4; v <= cv + 4; v++) {
                double d = Math.hypot(u - cu, v - cv);
                if (d > 4.2D) {
                    continue;
                }
                for (int y = base - 3; y <= base; y++) {
                    set(u, y, v, brick(u, y, v));
                }
                int height = 15 + (int) (noise(u, v, 14) * 4.0D) - (u > cu ? 2 : 0);
                for (int y = base + 1; y <= base + height; y++) {
                    boolean wall = d > 3.0D;
                    boolean door = v < cv - 2 && Math.abs(u - cu) <= 1 && y <= base + 3;
                    boolean slit = (y == base + 7 || y == base + 12) && (u == cu || v == cv);
                    set(u, y, v, wall && !door && !slit ? brick(u, y, v) : null);
                }
                if (d <= 3.0D && u <= cu) {
                    set(u, base + 9, v, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                }
            }
        }
    }

    /** A gateway left standing: two pillars and what is left of the arch between them. */
    private static void arch(int cu, int cv) {
        int base = Math.max(ground(cu - 4, cv), ground(cu + 4, cv));
        for (int side = -1; side <= 1; side += 2) {
            for (int u = cu + side * 4 - 1; u <= cu + side * 4 + 1; u++) {
                for (int v = cv - 1; v <= cv; v++) {
                    for (int y = base - 2; y <= base + 8; y++) {
                        set(u, y, v, brick(u, y, v));
                    }
                }
            }
        }
        for (int u = cu - 4; u <= cu + 4; u++) {
            int lift = u == cu - 4 || u == cu + 4 ? 9 : Math.abs(u - cu) >= 2 ? 10 : 11;
            for (int v = cv - 1; v <= cv; v++) {
                if (u != cu + 1) {
                    set(u, base + lift, v, brick(u, base + lift, v));
                    set(u, base + lift - 1, v, Math.abs(u - cu) >= 2 ? brick(u, base + lift - 1, v) : null);
                }
            }
        }
    }

    /** A little shrine: a floor, eight columns, a ring over them and a dome with a hole in it. */
    private static void shrine(int cu, int cv) {
        int base = ground(cu, cv) + 1;
        for (int u = cu - 6; u <= cu + 6; u++) {
            for (int v = cv - 6; v <= cv + 6; v++) {
                double d = Math.hypot(u - cu, v - cv);
                if (d <= 6.0D && inside(u, v) > 0.0D) {
                    for (int y = base - 3; y <= base; y++) {
                        set(u, y, v, y == base ? Blocks.POLISHED_ANDESITE.defaultBlockState() : brick(u, y, v));
                    }
                    for (int y = base + 1; y <= base + 12; y++) {
                        set(u, y, v, null);
                    }
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (i + 0.5D) / 4.0D;
            int u = cu + (int) Math.round(Math.cos(a) * 4.6D);
            int v = cv + (int) Math.round(Math.sin(a) * 4.6D);
            for (int y = base + 1; y <= base + 5; y++) {
                set(u, y, v, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            }
        }
        for (int u = cu - 5; u <= cu + 5; u++) {
            for (int v = cv - 5; v <= cv + 5; v++) {
                double d = Math.hypot(u - cu, v - cv);
                if (d <= 5.4D && d > 3.6D) {
                    set(u, base + 6, v, brick(u, base + 6, v));
                }
                for (int y = 7; y <= 10; y++) {
                    double r = 4.8D - (y - 7) * (y - 7) * 0.38D - (y - 7) * 0.5D;
                    boolean broken = u > cu + 1 && v < cv && y >= 8;
                    if (d <= r && d > r - 1.6D && !broken) {
                        set(u, base + y, v, brick(u, base + y, v));
                    }
                }
            }
        }
        set(cu, base + 1, cv, Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
        set(cu, base + 2, cv, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static void column(int u, int v, int height) {
        if (inside(u, v) <= 0.05D) {
            return;
        }
        int base = ground(u, v);
        for (int y = base + 1; y <= base + height; y++) {
            set(u, y, v, y == base + height ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : brick(u, y, v));
        }
    }

    private static void leaves(RandomSource r, double cu, double cy, double cv, double radius, double tall, BlockState state) {
        int reach = Mth.ceil(radius) + 1;
        for (int u = Mth.floor(cu) - reach; u <= Mth.floor(cu) + reach; u++) {
            for (int y = Mth.floor(cy - tall) - 1; y <= Mth.floor(cy + tall) + 1; y++) {
                for (int v = Mth.floor(cv) - reach; v <= Mth.floor(cv) + reach; v++) {
                    double du = (u + 0.5D - cu) / radius;
                    double dy = (y + 0.5D - cy) / tall;
                    double dv = (v + 0.5D - cv) / radius;
                    if (du * du + dy * dy + dv * dv <= 1.0D && r.nextFloat() < 0.88F) {
                        fill(u, y, v, state);
                    }
                }
            }
        }
    }

    private static void limb(Vec3 from, Vec3 to, double thick, double thin, BlockState state) {
        int steps = (int) (from.distanceTo(to) * 2.5D) + 1;
        for (int i = 0; i <= steps; i++) {
            double k = i / (double) steps;
            Vec3 p = from.lerp(to, k);
            double radius = Mth.lerp(k, thick, thin);
            for (int u = Mth.floor(p.x - radius); u <= Mth.floor(p.x + radius); u++) {
                for (int y = Mth.floor(p.y - radius); y <= Mth.floor(p.y + radius); y++) {
                    for (int v = Mth.floor(p.z - radius); v <= Mth.floor(p.z + radius); v++) {
                        if (Math.abs(u + 0.5D - p.x) + Math.abs(v + 0.5D - p.z) <= radius + 0.6D) {
                            set(u, y, v, state);
                        }
                    }
                }
            }
        }
    }

    /** The old twisted tree: a leaning trunk, great roots over the ground, crooked boughs and wide crowns. */
    private static void greatTree(RandomSource r, int cu, int cv) {
        int base = ground(cu, cv);
        BlockState wood = Blocks.DARK_OAK_WOOD.defaultBlockState();
        Vec3 foot = new Vec3(cu + 0.5D, base, cv + 0.5D);
        Vec3 bend = foot.add(2.5D, 9.0D, -1.0D);
        Vec3 neck = foot.add(-1.0D, 17.0D, 1.5D);
        Vec3 crown = foot.add(1.0D, 23.0D, -0.5D);
        limb(foot, bend, 3.0D, 2.0D, wood);
        limb(bend, neck, 2.0D, 1.5D, wood);
        limb(neck, crown, 1.5D, 0.8D, wood);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0D + 0.4D;
            int u = cu + (int) Math.round(Math.cos(a) * 8.0D);
            int v = cv + (int) Math.round(Math.sin(a) * 8.0D);
            limb(foot.add(0.0D, 2.5D, 0.0D), new Vec3(u + 0.5D, ground(u, v) + 0.5D, v + 0.5D), 1.2D, 0.3D, wood);
        }
        Vec3[] ends = {neck.add(-10.0D, 3.0D, -2.0D), neck.add(9.0D, 2.0D, 6.0D), bend.add(7.0D, 6.0D, -8.0D),
                neck.add(-3.0D, 5.0D, 10.0D), crown.add(0.0D, 3.0D, 0.0D)};
        for (int i = 0; i < ends.length; i++) {
            limb(i == 2 ? bend : neck, ends[i], 1.1D, 0.4D, wood);
            leaves(r, ends[i].x, ends[i].y + 1.0D, ends[i].z, i == 4 ? 7.5D : 5.5D, i == 4 ? 4.0D : 3.0D, Blocks.OAK_LEAVES.defaultBlockState());
        }
    }

    private static void pine(int u, int v, int height) {
        if (inside(u, v) <= 0.03D) {
            return;
        }
        int base = ground(u, v);
        if (!solid(u, base, v) || solid(u, base + 1, v)) {
            return;
        }
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState needles = Blocks.SPRUCE_LEAVES.defaultBlockState();
        for (int y = 1; y < height; y++) {
            set(u, base + y, v, log);
        }
        for (int y = 3; y <= height; y++) {
            int r = y == height ? 0 : Math.max(1, (height - y) / 3 + (y % 2 == 0 ? 1 : 0));
            for (int du = -r; du <= r; du++) {
                for (int dv = -r; dv <= r; dv++) {
                    if (Math.abs(du) + Math.abs(dv) <= r + (r > 1 ? 1 : 0)) {
                        fill(u + du, base + y, v + dv, needles);
                    }
                }
            }
        }
        fill(u, base + height + 1, v, needles);
    }

    private static void oak(RandomSource r, int u, int v) {
        if (inside(u, v) <= 0.0D) {
            return;
        }
        int base = ground(u, v);
        for (int y = 1; y <= 5; y++) {
            set(u, base + y, v, Blocks.OAK_LOG.defaultBlockState());
        }
        leaves(r, u + 0.5D, base + 7.0D, v + 0.5D, 3.6D, 2.8D, Blocks.OAK_LEAVES.defaultBlockState());
    }

    private static void greenery(RandomSource r) {
        for (int u = MIN_U; u <= MAX_U; u++) {
            for (int v = MIN_V; v <= MAX_V; v++) {
                for (int y = SHELF + 14; y >= SHELF - 3; y--) {
                    BlockState s = get(u, y, v);
                    if (s == null) {
                        continue;
                    }
                    if ((s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK)) && get(u, y + 1, v) == null) {
                        float pick = r.nextFloat();
                        if (pick < 0.2F) {
                            set(u, y + 1, v, (pick < 0.13F ? Blocks.SHORT_GRASS : Blocks.FERN).defaultBlockState());
                        }
                    }
                    break;
                }
            }
        }
    }

    /** Vines and roots hanging from the underside round the rim. */
    private static void hanging(RandomSource r) {
        for (int u = MIN_U; u <= MAX_U; u++) {
            for (int v = MIN_V; v <= MAX_V; v++) {
                double in = inside(u, v);
                if (in <= 0.0D || in > 0.22D || r.nextFloat() > 0.2F) {
                    continue;
                }
                int y = MIN_Y;
                while (y <= SHELF + 8 && !solid(u, y, v)) {
                    y++;
                }
                if (y > SHELF + 8) {
                    continue;
                }
                int length = 3 + r.nextInt(13);
                for (int i = 1; i <= length && get(u, y - i, v) == null; i++) {
                    set(u, y - i, v, Blocks.HANGING_ROOTS.defaultBlockState());
                }
            }
        }
    }

    /** The climbing root on the {@code side} (+1 or -1 along u) at {@code v}: just beyond the island's rim there. */
    private static Root root(int side, int v) {
        int u = side > 0 ? MAX_U : MIN_U;
        while (u != 0 && inside(u, v) <= 0.0D) {
            u -= side;
        }
        // clear of whatever stands out further on either side of it
        int edge = u;
        for (int dv = -1; dv <= 1; dv++) {
            for (int x = side > 0 ? MAX_U : MIN_U; x != edge; x -= side) {
                if (inside(x, v + dv) > 0.0D) {
                    edge = x;
                    break;
                }
            }
        }
        double at = side > 0 ? edge + 1.9D : edge - 0.9D;
        int top = ground(u, v) + 1;
        return new Root(at, v + 0.5D, top + 1.6D, -side);
    }
}
