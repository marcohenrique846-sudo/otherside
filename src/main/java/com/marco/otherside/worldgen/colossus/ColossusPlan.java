package com.marco.otherside.worldgen.colossus;

import com.marco.otherside.colossus.ColossusWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.78.0: the grey island the colossus walks: a great shelf of land alone in a misty sky, some eight hundred and sixty
 * blocks across, grassy terraces and grey scree, ponds, scattered woods and dead trees, boulders and broken ruins, a
 * rocky height to the north-east, a ragged rim of stone and under it a mass of rock hanging in spikes. Round it runs the
 * broad flat way the colossus treads, marked with the two rings of great prints its feet leave (nothing stands where they
 * come down; between and beside them things grow).
 * <p>
 * Everything comes from the position alone (no seed), so every chunk can be made on its own.
 */
public final class ColossusPlan {

    /** The height of the ground block on the flat way (the colossus walks on top of it: {@link ColossusWalk#GROUND}). */
    public static final int G = (int) ColossusWalk.GROUND - 1;
    /** The island's radius, before its ragged edge. */
    public static final double RADIUS = 430.0D;
    /** Half the width of the flat way round it, and how far beyond that the hills come back in full. */
    public static final double WAY = 116.0D;
    private static final double WAY_BLEND = 22.0D;
    /** The radius of a footprint. */
    public static final double PRINT = 20.0D;
    /** How tall the isle's world is (the colossus stands some three hundred blocks over its ground). */
    public static final int HEIGHT = 448;

    /** Where the Star Atlas brings one: a ruined landing in the middle of the isle, inside the way's circle. */
    public static final BlockPos ARRIVAL = new BlockPos(0, G + 9, 34);
    private static final double LANDING = 13.0D;

    /** The prints the feet leave, in cells of 16 by 16 blocks. */
    private static final Map<Long, List<double[]>> PRINTS = new HashMap<>();

    static {
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            for (int n = 0; n < ColossusWalk.STRIDES; n++) {
                var p = ColossusWalk.plant(leg, n);
                for (int cx = Mth.floor((p.x - PRINT) / 16.0D); cx <= Mth.floor((p.x + PRINT) / 16.0D); cx++) {
                    for (int cz = Mth.floor((p.z - PRINT) / 16.0D); cz <= Mth.floor((p.z + PRINT) / 16.0D); cz++) {
                        PRINTS.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>()).add(new double[]{p.x, p.z});
                    }
                }
            }
        }
    }

    private ColossusPlan() {
    }

    private static double hash(int x, int z, int salt) {
        long h = x * 341873128712L ^ z * 132897987541L ^ salt * 42317861L;
        h = (h ^ h >>> 31) * 0x7FB5D329728EA185L;
        h = (h ^ h >>> 27) * 0x81DADEF4BC2DD44DL;
        return ((h ^ h >>> 33) >>> 24 & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    private static double smooth(double x, double z, double scale, int salt) {
        double px = x / scale;
        double pz = z / scale;
        int ix = Mth.floor(px);
        int iz = Mth.floor(pz);
        double fx = px - ix;
        double fz = pz - iz;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fz = fz * fz * (3.0D - 2.0D * fz);
        return Mth.lerp(fz, Mth.lerp(fx, hash(ix, iz, salt), hash(ix + 1, iz, salt)),
                Mth.lerp(fx, hash(ix, iz + 1, salt), hash(ix + 1, iz + 1, salt)));
    }

    /** How far inside the island's ragged edge the column is, in blocks (negative: off the island). */
    public static double inside(int x, int z) {
        double r = Math.hypot(x, z);
        if (r > RADIUS + 60.0D) {
            return -1.0D;
        }
        double edge = RADIUS + (smooth(x, z, 90.0D, 1) - 0.5D) * 56.0D + (smooth(x, z, 31.0D, 2) - 0.5D) * 22.0D
                + (smooth(x, z, 9.0D, 3) - 0.5D) * 7.0D;
        return edge - r;
    }

    /** How much of the hills stands in the column: none on the flat way and the landing, all of them away from them. */
    private static double rough(int x, int z) {
        double off = Math.abs(Math.hypot(x, z) - ColossusWalk.PATH_RADIUS) - WAY;
        return Mth.clamp(off / WAY_BLEND, 0.0D, 1.0D);
    }

    /** Whether the column lies on the colossus's way. */
    public static boolean onWay(int x, int z) {
        return Math.abs(Math.hypot(x, z) - ColossusWalk.PATH_RADIUS) <= WAY;
    }

    /** Whether the column is where the feet come down: within one of the two rings of prints. */
    public static boolean trodden(int x, int z) {
        double r = Math.hypot(x, z);
        for (ColossusWalk.Leg leg : new ColossusWalk.Leg[]{ColossusWalk.Leg.LEFT_FRONT, ColossusWalk.Leg.RIGHT_FRONT}) {
            net.minecraft.world.phys.Vec3 rest = leg.rest();
            if (Math.abs(r - Math.hypot(ColossusWalk.PATH_RADIUS + rest.x, rest.z)) < PRINT + 14.0D) {
                return true;
            }
        }
        return false;
    }

    /** Whether the column is part of a footprint. */
    public static boolean printed(int x, int z) {
        List<double[]> near = PRINTS.get(ChunkPos.asLong(x >> 4, z >> 4));
        if (near != null) {
            double ragged = (smooth(x, z, 3.0D, 4) - 0.5D) * 1.6D;
            for (double[] p : near) {
                if (Math.hypot(x + 0.5D - p[0], z + 0.5D - p[1]) < PRINT - 2.0D + ragged * 2.5D) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The height of the column's ground block. */
    public static int height(int x, int z) {
        double rough = rough(x, z);
        // broad terraces, stepped like the land of the picture
        double land = smooth(x, z, 74.0D, 5) * 15.0D + smooth(x, z, 29.0D, 6) * 6.0D - 6.0D;
        double step = Math.floor(land / 2.0D) * 2.0D + Mth.clamp((land / 2.0D - Math.floor(land / 2.0D) - 0.72D) / 0.28D, 0.0D, 1.0D) * 2.0D;
        // the rocky height to the north-east
        double hill = Math.max(0.0D, 1.0D - Math.hypot(x - 296, z + 262) / 74.0D)
                + Math.max(0.0D, 1.0D - Math.hypot(x + 286, z - 280) / 64.0D) * 0.75D;
        double crag = hill > 0.0D ? Math.pow(Math.min(1.0D, hill), 1.4D) * 36.0D + smooth(x, z, 6.0D, 7) * 5.0D * hill : 0.0D;
        int h = G + (int) Math.round((step + crag) * rough);
        double landing = Math.hypot(x - ARRIVAL.getX(), z - ARRIVAL.getZ());
        if (landing < LANDING + 12.0D) {
            double k = Mth.clamp((landing - LANDING) / 12.0D, 0.0D, 1.0D);
            h = (int) Math.round(Mth.lerp(k, ARRIVAL.getY() - 1.0D, h));
        }
        return h;
    }

    /** Whether the column is under a pond's water (its surface level with the ground round it). */
    private static boolean pond(int x, int z, int h) {
        if (trodden(x, z) || smooth(x, z, 23.0D, 8) < 0.76D) {
            return false;
        }
        // (only where the ground around is no lower than here: the water would spill)
        for (int d = 1; d <= 2; d++) {
            if (height(x + d, z) < h || height(x - d, z) < h || height(x, z + d) < h || height(x, z - d) < h) {
                return false;
            }
        }
        return Math.hypot(x - ARRIVAL.getX(), z - ARRIVAL.getZ()) > 40.0D;
    }

    private static BlockState surface(int x, int z, int h, double in, double pick) {
        if (printed(x, z)) {
            return (pick < 0.6D ? Blocks.TUFF : pick < 0.82D ? Blocks.COBBLED_DEEPSLATE : Blocks.ANDESITE).defaultBlockState();
        }
        double scree = smooth(x, z, 19.0D, 9) + smooth(x, z, 5.0D, 10) * 0.3D;
        if (in < 7.0D + smooth(x, z, 11.0D, 11) * 8.0D) {
            return (pick < 0.4D ? Blocks.GRAVEL : pick < 0.6D ? Blocks.ANDESITE : pick < 0.8D ? Blocks.TUFF : Blocks.STONE).defaultBlockState();
        }
        if (h > G + 19) {
            return (pick < 0.45D ? Blocks.STONE : pick < 0.65D ? Blocks.ANDESITE : pick < 0.8D ? Blocks.TUFF
                    : pick < 0.9D ? Blocks.MOSSY_COBBLESTONE : Blocks.GRAVEL).defaultBlockState();
        }
        if (trodden(x, z) && scree > 0.95D) {
            return (pick < 0.5D ? Blocks.TUFF : Blocks.ANDESITE).defaultBlockState();
        }
        if (scree > 0.98D) {
            return (pick < 0.5D ? Blocks.STONE : pick < 0.75D ? Blocks.ANDESITE : Blocks.GRAVEL).defaultBlockState();
        }
        if (smooth(x, z, 8.0D, 12) > 0.87D) {
            return Blocks.MOSS_BLOCK.defaultBlockState();
        }
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private static BlockState rock(int x, int y, int z) {
        double band = smooth(x + y * 0.4D, z - y * 0.4D, 7.0D, 13);
        double pick = hash(x * 31 + y, z * 17 - y, 14);
        if (y < G - 38 + smooth(x, z, 17.0D, 15) * 14.0D) {
            return (pick < 0.7D ? Blocks.DEEPSLATE : Blocks.TUFF).defaultBlockState();
        }
        if (pick < 0.004D) {
            return Blocks.COAL_ORE.defaultBlockState();
        }
        return (band < 0.34D ? Blocks.ANDESITE : band < 0.52D ? Blocks.TUFF : band > 0.82D ? Blocks.COBBLESTONE : Blocks.STONE).defaultBlockState();
    }

    /** The lowest block of the column: shallow at the rim, deep within, hanging in spikes. */
    private static int bottom(int x, int z, double in) {
        double body = 3.0D + Math.pow(Mth.clamp(in / 150.0D, 0.0D, 1.0D), 0.62D) * 52.0D;
        double lumps = smooth(x, z, 21.0D, 16) * 14.0D + smooth(x, z, 7.0D, 17) * 6.0D;
        double spike = smooth(x, z, 11.0D, 18);
        double spikes = spike > 0.68D ? Math.pow((spike - 0.68D) / 0.32D, 1.8D) * 38.0D : 0.0D;
        double k = Mth.clamp(in / 26.0D, 0.0D, 1.0D);
        return Math.max(4, G - (int) (body + (lumps + spikes) * k));
    }

    /**
     * The column of the island at (x, z) from {@code min} to {@code max}, without its trees and ruins: null where there is
     * nothing.
     */
    public static BlockState[] column(int x, int z, int min, int max) {
        BlockState[] out = new BlockState[max - min + 1];
        double in = inside(x, z);
        if (in <= 0.0D) {
            return out;
        }
        int h = height(x, z);
        boolean print = printed(x, z);
        if (print) {
            h -= 1;
        }
        int low = bottom(x, z, in);
        double pick = hash(x, z, 19);
        boolean water = !print && pond(x, z, h);
        int dirt = 2 + (int) (smooth(x, z, 12.0D, 20) * 3.0D);
        for (int y = Math.max(min, low); y <= Math.min(max, h); y++) {
            int down = h - y;
            BlockState s;
            if (water && down < 3) {
                s = down < 2 ? Blocks.WATER.defaultBlockState() : (pick < 0.5D ? Blocks.GRAVEL : Blocks.CLAY).defaultBlockState();
            } else if (down == 0) {
                s = surface(x, z, h, in, pick);
            } else if (down <= dirt && h <= G + 19) {
                s = (down == dirt && pick < 0.4D ? Blocks.ROOTED_DIRT : Blocks.DIRT).defaultBlockState();
            } else {
                s = rock(x, y, z);
            }
            out[y - min] = s;
        }
        // roots hanging from the underside near the rim
        if (in < 30.0D && hash(x, z, 21) < 0.04D && low - 1 >= min) {
            int length = 2 + (int) (hash(x, z, 22) * 9.0D);
            for (int y = low - 1; y >= Math.max(min, low - length); y--) {
                out[y - min] = Blocks.HANGING_ROOTS.defaultBlockState();
            }
        }
        // grass and ferns, thinly
        if (!water && !print && h + 1 <= max && out[h - min] != null && out[h - min].is(Blocks.GRASS_BLOCK)) {
            double plant = hash(x, z, 23);
            if (plant < 0.09D) {
                out[h + 1 - min] = (plant < 0.055D ? Blocks.SHORT_GRASS : plant < 0.08D ? Blocks.FERN : Blocks.DEAD_BUSH).defaultBlockState();
                if (plant >= 0.08D) {
                    out[h - min] = Blocks.COARSE_DIRT.defaultBlockState();
                }
            }
        }
        if (x * x + z * z < 1_000_000) {
            landing(x, z, min, out);
        }
        return out;
    }

    /** The landing: a round floor of old grey bricks, broken columns about it. */
    private static void landing(int x, int z, int min, BlockState[] out) {
        double d = Math.hypot(x - ARRIVAL.getX(), z - ARRIVAL.getZ());
        if (d > LANDING + 1.0D) {
            return;
        }
        int floor = ARRIVAL.getY() - 1;
        double pick = hash(x, z, 24);
        if (d <= LANDING - 2.0D + pick * 2.0D) {
            BlockState s = d < 2.5D ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : Math.abs(d - 7.0D) < 0.7D ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                    : (pick < 0.45D ? Blocks.STONE_BRICKS : pick < 0.7D ? Blocks.CRACKED_STONE_BRICKS
                    : pick < 0.9D ? Blocks.MOSSY_STONE_BRICKS : Blocks.GRAVEL).defaultBlockState();
            out[floor - min] = s;
            out[floor + 1 - min] = null;
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (i + 0.5D) / 4.0D;
            if (x == ARRIVAL.getX() + (int) Math.round(Math.cos(a) * 10.0D) && z == ARRIVAL.getZ() + (int) Math.round(Math.sin(a) * 10.0D)) {
                int tall = new int[]{6, 3, 5, 2, 7, 4, 1, 5}[i];
                for (int y = 1; y <= tall; y++) {
                    out[floor + y - min] = (y == tall ? Blocks.CHISELED_STONE_BRICKS : y % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS
                            : Blocks.STONE_BRICKS).defaultBlockState();
                }
                if (tall >= 5) {
                    out[floor + tall + 1 - min] = Blocks.SOUL_LANTERN.defaultBlockState();
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Trees, boulders and ruins: one to a cell of 14 blocks, where there is room
    // ---------------------------------------------------------------------------------------------------------------------

    private static final int CELL = 14;
    private static final int SPREAD = 6;

    /** What grows or stands in a cell, and where. */
    public record Feature(int kind, BlockPos base, long seed) {
        public static final int SPRUCE = 0;
        public static final int OAK = 1;
        public static final int DEAD = 2;
        public static final int BOULDER = 3;
        public static final int RUIN = 4;
    }

    /** The feature of the cell, if it has one. */
    @Nullable
    public static Feature feature(int cx, int cz) {
        double pick = hash(cx, cz, 25);
        if (pick > 0.5D) {
            return null;
        }
        int x = cx * CELL + (int) (hash(cx, cz, 26) * CELL);
        int z = cz * CELL + (int) (hash(cx, cz, 27) * CELL);
        boolean way = trodden(x, z) || trodden(x + SPREAD, z) || trodden(x - SPREAD, z) || trodden(x, z + SPREAD)
                || trodden(x, z - SPREAD);
        if (inside(x, z) < 12.0D || way || Math.hypot(x - ARRIVAL.getX(), z - ARRIVAL.getZ()) < LANDING + 9.0D) {
            return null;
        }
        int h = height(x, z);
        if (pond(x, z, h)) {
            return null;
        }
        int kind = pick < 0.17D ? Feature.SPRUCE : pick < 0.25D ? Feature.OAK : pick < 0.34D ? Feature.DEAD
                : pick < 0.47D ? Feature.BOULDER : Feature.RUIN;
        if (h > G + 19 && kind != Feature.BOULDER && kind != Feature.DEAD) {
            kind = Feature.BOULDER;
        }
        return new Feature(kind, new BlockPos(x, h + 1, z), (long) (hash(cx, cz, 28) * Long.MAX_VALUE));
    }

    private interface Placer {
        void set(int x, int y, int z, BlockState state, boolean over);
    }

    private static void build(Feature f, Placer out) {
        RandomSource r = RandomSource.create(f.seed());
        int x = f.base().getX();
        int y = f.base().getY();
        int z = f.base().getZ();
        switch (f.kind()) {
            case Feature.SPRUCE -> {
                int tall = 7 + r.nextInt(7);
                for (int i = 0; i < tall; i++) {
                    out.set(x, y + i, z, Blocks.SPRUCE_LOG.defaultBlockState(), true);
                }
                for (int i = 3; i <= tall; i++) {
                    int w = i == tall ? 0 : Math.max(1, Math.min(3, (tall - i) / 3 + (i % 2 == 0 ? 1 : 0)));
                    for (int dx = -w; dx <= w; dx++) {
                        for (int dz = -w; dz <= w; dz++) {
                            if (Math.abs(dx) + Math.abs(dz) <= w + (w > 1 ? 1 : 0)) {
                                out.set(x + dx, y + i, z + dz, leaves(Blocks.SPRUCE_LEAVES.defaultBlockState()), false);
                            }
                        }
                    }
                }
                out.set(x, y + tall + 1, z, leaves(Blocks.SPRUCE_LEAVES.defaultBlockState()), false);
            }
            case Feature.OAK -> {
                int tall = 4 + r.nextInt(3);
                for (int i = 0; i < tall; i++) {
                    out.set(x, y + i, z, Blocks.OAK_LOG.defaultBlockState(), true);
                }
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dz = -3; dz <= 3; dz++) {
                            if (dx * dx + dy * dy * 1.7D + dz * dz < 9.5D && r.nextFloat() < 0.88F) {
                                out.set(x + dx, y + tall + dy, z + dz, leaves(Blocks.OAK_LEAVES.defaultBlockState()), false);
                            }
                        }
                    }
                }
            }
            case Feature.DEAD -> {
                int tall = 4 + r.nextInt(6);
                for (int i = 0; i < tall; i++) {
                    out.set(x, y + i, z, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(), true);
                }
                for (int b = 0; b < 3; b++) {
                    boolean alongX = r.nextBoolean();
                    int way = r.nextBoolean() ? 1 : -1;
                    int at = 2 + r.nextInt(Math.max(1, tall - 2));
                    for (int i = 1; i <= 1 + r.nextInt(3); i++) {
                        out.set(x + (alongX ? way * i : 0), y + at + (i > 1 ? 1 : 0), z + (alongX ? 0 : way * i),
                                Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                                        alongX ? net.minecraft.core.Direction.Axis.X : net.minecraft.core.Direction.Axis.Z), false);
                    }
                }
            }
            case Feature.BOULDER -> {
                int size = 2 + r.nextInt(3);
                for (int dx = -size; dx <= size; dx++) {
                    for (int dy = -size; dy <= size; dy++) {
                        for (int dz = -size; dz <= size; dz++) {
                            if (dx * dx + dy * dy * 1.5D + dz * dz <= size * size - r.nextFloat() * 2.0F) {
                                float p = r.nextFloat();
                                out.set(x + dx, y + dy - 1, z + dz, (dy > size / 2 && p < 0.5F ? Blocks.MOSS_BLOCK
                                        : p < 0.4F ? Blocks.STONE : p < 0.65F ? Blocks.ANDESITE : p < 0.85F ? Blocks.TUFF
                                        : Blocks.MOSSY_COBBLESTONE).defaultBlockState(), true);
                            }
                        }
                    }
                }
            }
            default -> {
                // a stretch of broken wall with a column or two
                boolean alongX = r.nextBoolean();
                int length = 5 + r.nextInt(6);
                for (int i = 0; i < length; i++) {
                    int dx = alongX ? i - length / 2 : 0;
                    int dz = alongX ? 0 : i - length / 2;
                    int base = height(x + dx, z + dz) + 1;
                    int tall = i == 0 || i == length - 1 ? 4 + r.nextInt(3) : r.nextInt(4);
                    for (int j = -1; j < tall; j++) {
                        float p = r.nextFloat();
                        out.set(x + dx, base + j, z + dz, (p < 0.5F ? Blocks.STONE_BRICKS : p < 0.72F ? Blocks.CRACKED_STONE_BRICKS
                                : p < 0.9F ? Blocks.MOSSY_STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState(), true);
                    }
                }
            }
        }
    }

    private static BlockState leaves(BlockState state) {
        return state.setValue(BlockStateProperties.PERSISTENT, true);
    }

    /** Fills a chunk. */
    public static void fill(ChunkAccess chunk) {
        int min = chunk.getMinBuildHeight();
        int max = chunk.getMaxBuildHeight() - 1;
        ChunkPos at = chunk.getPos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap top = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = at.getMinBlockX() + dx;
                int z = at.getMinBlockZ() + dz;
                BlockState[] column = column(x, z, min, max);
                for (int i = 0; i < column.length; i++) {
                    BlockState s = column[i];
                    if (s != null) {
                        chunk.setBlockState(pos.set(x, min + i, z), s, false);
                        floor.update(dx, min + i, dz, s);
                        top.update(dx, min + i, dz, s);
                    }
                }
            }
        }
        Placer placer = (x, y, z, state, over) -> {
            if (x >> 4 != at.x || z >> 4 != at.z || y < min || y > max) {
                return;
            }
            pos.set(x, y, z);
            if (over || chunk.getBlockState(pos).canBeReplaced()) {
                chunk.setBlockState(pos, state, false);
                floor.update(x & 15, y, z & 15, state);
                top.update(x & 15, y, z & 15, state);
            }
        };
        for (int cx = Math.floorDiv(at.getMinBlockX() - SPREAD, CELL); cx <= Math.floorDiv(at.getMaxBlockX() + SPREAD, CELL); cx++) {
            for (int cz = Math.floorDiv(at.getMinBlockZ() - SPREAD, CELL); cz <= Math.floorDiv(at.getMaxBlockZ() + SPREAD, CELL); cz++) {
                Feature f = feature(cx, cz);
                if (f != null) {
                    build(f, placer);
                }
            }
        }
    }
}
