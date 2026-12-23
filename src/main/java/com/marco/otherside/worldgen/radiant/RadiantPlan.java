package com.marco.otherside.worldgen.radiant;

import com.marco.otherside.OtherSide;
import com.marco.otherside.worldgen.Connections;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

import javax.annotation.Nullable;

/**
 * 1.91.0: the isles of the Radiant Atlas ({@link com.marco.otherside.world.RadiantIsles}), the same in every world: what they
 * share (the lump of land in the sky, the path in from the south, trees) is here; what stands on them is
 * {@link CrystalGarden}'s and {@link StarObservatory}'s.
 */
public final class RadiantPlan {

    public static final int HEIGHT = 256;
    /** The ground's height where it is flat. */
    public static final int G = 96;
    /** Nothing of an isle lies farther out than this. */
    public static final int REACH = 72;
    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public enum Isle implements StringRepresentable {
        CRYSTAL_GARDEN("crystal_garden", 46.0D, 40), STAR_OBSERVATORY("star_observatory", 41.0D, 33);

        public static final Codec<Isle> CODEC = StringRepresentable.fromEnum(Isle::values);
        private final String name;
        final double radius;
        final int arrivalZ;

        Isle(String name, double radius, int arrivalZ) {
            this.name = name;
            this.radius = radius;
            this.arrivalZ = arrivalZ;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        public ResourceKey<LootTable> loot() {
            return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "chests/" + this.name));
        }
    }

    private RadiantPlan() {
    }

    /** Where one arrives: the south end of the path, facing north. */
    public static BlockPos arrival(Isle isle) {
        return new BlockPos(0, G + 1, isle.arrivalZ);
    }

    // --- Noise

    private static long hash(int x, int y, int z) {
        long h = 0x1910AL ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** 0..1, fixed for a block. */
    static double unit(int x, int y, int z) {
        return (hash(x, y, z) >>> 11) * 0x1.0p-53;
    }

    static double smooth(double a, double b, double v) {
        double t = Mth.clamp((v - a) / (b - a), 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }

    static double noise(int x, int z, int size, int salt) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = smooth(0.0D, 1.0D, (x - cx * size) / (double) size);
        double fz = smooth(0.0D, 1.0D, (z - cz * size) / (double) size);
        return Mth.lerp(fz, Mth.lerp(fx, unit(cx, salt, cz), unit(cx + 1, salt, cz)), Mth.lerp(fx, unit(cx, salt, cz + 1), unit(cx + 1, salt, cz + 1)));
    }

    static double r(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    // --- The land

    static double edge(Isle isle, int x, int z) {
        double a = Math.atan2(z, x);
        double s = isle.ordinal() * 1.7D;
        return isle.radius + 3.4D * Math.sin(3.0D * a + 1.0D + s) + 2.2D * Math.sin(5.0D * a + s) + 1.2D * Math.sin(9.0D * a + 2.0D * s);
    }

    /** How far (x, z) is from the path (large away from it): from the arrival to the middle. */
    static double path(Isle isle, int x, int z) {
        if (z > isle.arrivalZ + 3 || z < 0) {
            return 99.0D;
        }
        // it wanders a little, straight at both ends
        double sway = Math.sin(z * Math.PI / isle.arrivalZ * 2.0D) * 2.4D;
        return Math.abs(x - sway * smooth(0.0D, 8.0D, Math.min(z, isle.arrivalZ - z)));
    }

    /** The grass's height, or MIN_VALUE where there is no land. */
    public static int top(Isle isle, int x, int z) {
        double r = r(x, z);
        double e = edge(isle, x, z);
        if (r > e) {
            return Integer.MIN_VALUE;
        }
        double hill = Math.pow(noise(x, z, 17, 31), 1.5D) * 6.0D + noise(x, z, 7, 32);
        double flat = isle == Isle.CRYSTAL_GARDEN ? smooth(9.0D, 20.0D, r) * CrystalGarden.level(x, z) : StarObservatory.level(x, z);
        double w = flat * smooth(2.5D, 9.0D, path(isle, x, z)) * smooth(5.0D, 10.0D, r(x, z - isle.arrivalZ)) * (1.0D - smooth(e - 9.0D, e - 2.0D, r));
        int drop = r > e - 2.0D ? (int) Math.round((r - (e - 2.0D)) * 0.9D) : 0;
        return G + (int) Math.round(hill * w) - drop;
    }

    private static int bottom(Isle isle, int x, int z) {
        double k = Math.max(0.0D, 1.0D - r(x, z) / edge(isle, x, z));
        double ragged = (unit(x >> 1, 0, z >> 1) - 0.5D) * 7.0D + (noise(x, z, 6, 40) - 0.5D) * 10.0D;
        return (int) Math.round(G - 3 - Math.pow(k, 0.72D) * 40.0D + Math.min(0.0D, ragged * Math.min(1.0D, k * 6.0D)));
    }

    /** The isle's rock, from its point up to under the soil: dark, then paler, the bands frayed into each other. */
    private static BlockState rock(Isle isle, int x, int y, int z, int bottom, int top) {
        double t = (y - bottom) / (double) Math.max(1, top - bottom) + (unit(x >> 1, y >> 1, z >> 1) - 0.5D) * 0.35D;
        if (isle == Isle.CRYSTAL_GARDEN) {
            return (t < 0.25D ? Blocks.SMOOTH_BASALT : t < 0.5D ? unit(x, y, z) < 0.12D ? Blocks.BUDDING_AMETHYST : Blocks.AMETHYST_BLOCK
                    : t < 0.72D ? Blocks.CALCITE : Blocks.STONE).defaultBlockState();
        }
        return (t < 0.3D ? Blocks.DEEPSLATE : t < 0.5D ? Blocks.TUFF : t < 0.75D ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    /** A round tree at (tx, tz) on {@code base}: trunk {@code h} high, crown {@code w} wide. */
    @Nullable
    static BlockState tree(int x, int y, int z, int tx, int tz, int base, int h, double w, double tall, BlockState log, BlockState leaves) {
        int dx = x - tx;
        int dz = z - tz;
        int up = y - base;
        if (dx == 0 && dz == 0 && up >= 1 && up <= h) {
            return log;
        }
        double ly = (up - h - 0.6D) / tall;
        double d = (dx * dx + dz * dz) / (w * w) + (ly < 0.0D ? ly * ly * 2.4D : ly * ly);
        return up >= h - 2 && d < 1.0D && (d < 0.6D || unit(x, y, z) > 0.33D) ? leaves : null;
    }

    static BlockState leaves(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    // --- Laying it

    /** The blocks of a column from {@code minY} to {@code maxY} (null: air). */
    public static BlockState[] column(Isle isle, int x, int z, int minY, int maxY) {
        BlockState[] out = new BlockState[maxY - minY + 1];
        if (Math.abs(x) > REACH || Math.abs(z) > REACH) {
            return out;
        }
        int top = top(isle, x, z);
        boolean land = top != Integer.MIN_VALUE;
        int bottom = land ? Math.min(top - 1, bottom(isle, x, z)) : Integer.MAX_VALUE;
        boolean garden = isle == Isle.CRYSTAL_GARDEN;
        var crystals = garden ? CrystalGarden.near(x, z) : null;
        for (int y = Math.max(minY, 30); y <= Math.min(maxY, G + 70); y++) {
            BlockState s = garden ? CrystalGarden.at(x, y, z, top, crystals) : StarObservatory.at(x, y, z, top);
            if (s == null && land && y >= bottom && y <= top) {
                s = y == top ? garden ? CrystalGarden.ground(x, z) : StarObservatory.ground(x, z)
                        : y >= top - 3 ? Blocks.DIRT.defaultBlockState() : rock(isle, x, y, z, bottom, top - 3);
            }
            if (s == null && land && y == top + 1 && out[Math.max(0, y - 1 - minY)] != null && out[Math.max(0, y - 1 - minY)].is(net.minecraft.tags.BlockTags.DIRT)) {
                s = garden ? CrystalGarden.plant(x, z) : StarObservatory.plant(x, z);
            }
            if (s == null && land && y < bottom && y >= bottom - 3 && unit(x, 50, z) < 0.05D) {
                // roots under the rim; under the garden, crystals
                s = garden ? y == bottom - 1 ? Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING,
                        net.minecraft.core.Direction.DOWN) : null : y == bottom - 1 ? Blocks.HANGING_ROOTS.defaultBlockState() : null;
            }
            out[y - minY] = s == AIR ? null : s;
        }
        return out;
    }

    /** The block the plan puts at a place (null: air), for the tests. */
    @Nullable
    public static BlockState at(Isle isle, BlockPos pos) {
        // (from two below it: what grows needs the ground to be known)
        return column(isle, pos.getX(), pos.getZ(), pos.getY() - 2, pos.getY())[2];
    }

    public static void fill(Isle isle, ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        if (cp.getMaxBlockX() < -REACH || cp.getMinBlockX() > REACH || cp.getMaxBlockZ() < -REACH || cp.getMinBlockZ() > REACH) {
            return;
        }
        int min = chunk.getMinBuildHeight();
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx;
                int z = cp.getMinBlockZ() + lz;
                BlockState[] col = column(isle, x, z, min, chunk.getMaxBuildHeight() - 1);
                for (int i = 0; i < col.length; i++) {
                    BlockState s = col[i];
                    if (s == null) {
                        continue;
                    }
                    pos.set(x, min + i, z);
                    chunk.setBlockState(pos, s, false);
                    ocean.update(lx, min + i, lz, s);
                    surface.update(lx, min + i, lz, s);
                    if (s.is(Blocks.CHEST)) {
                        PlazaPlan.chest(chunk, x, min + i, z, isle.loot());
                    }
                    if (Connections.needsUpdate(s)) {
                        chunk.markPosForPostprocessing(pos);
                    }
                }
            }
        }
    }
}
