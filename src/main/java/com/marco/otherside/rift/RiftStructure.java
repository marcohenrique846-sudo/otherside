package com.marco.otherside.rift;

import com.marco.otherside.hearth.village.VillagePlan;
import com.marco.otherside.hearth.village.Villages;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.104.0: the Crimson Rift of the violet woods: one {@link RiftPiece} on ground that is level enough and dry, off the places where a
 * village may come to stand.
 */
public class RiftStructure extends Structure {

    public static final MapCodec<RiftStructure> CODEC = simpleCodec(RiftStructure::new);
    /** How much the ground round it may rise and fall. */
    private static final int UNEVEN = 6;
    /** A place is tried where the game says, and, if it is no good there, at these from it (blocks): the woods are not wide. */
    private static final int[][] TRIES = {{0, 0}, {28, 0}, {-28, 0}, {0, 28}, {0, -28}};

    private record Region(long seed, int x, int z) {
    }

    /** Where a region's village would stand, as {@link Villages} finds it (kept here as the land is made by many threads at once). */
    private static final Map<Region, Optional<BlockPos>> VILLAGES = new ConcurrentHashMap<>();

    public RiftStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        for (int[] off : TRIES) {
            int x = context.chunkPos().getMiddleBlockX() + off[0];
            int z = context.chunkPos().getMiddleBlockZ() + off[1];
            int y = level(context, x, z);
            if (y != Integer.MIN_VALUE && context.validBiome().test(biome(context, x, y, z)) && !byVillage(context, x, z)) {
                BlockPos at = new BlockPos(x, y, z);
                long seed = context.random().nextLong();
                return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new RiftPiece(at, seed))));
            }
        }
        return Optional.empty();
    }

    private static Holder<Biome> biome(GenerationContext context, int x, int y, int z) {
        return context.biomeSource().getNoiseBiome(x >> 2, y >> 2, z >> 2, context.randomState().sampler());
    }

    /** The height of the ground round {@code (x, z)}, or {@link Integer#MIN_VALUE} if it is no place for a rift. */
    private static int level(GenerationContext context, int x, int z) {
        int[] heights = new int[13];
        for (int i = 0; i < 13; i++) {
            double a = Math.PI * 2.0D * i / 8.0D;
            double r = i == 12 ? 0.0D : i < 8 ? 7.0D : 13.0D;
            heights[i] = context.chunkGenerator().getFirstFreeHeight(x + (int) Math.round(Math.cos(i < 8 ? a : a * 2.0D) * r), z + (int) Math.round(Math.sin(i < 8 ? a : a * 2.0D) * r),
                    Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            if (heights[i] <= context.chunkGenerator().getSeaLevel()) {
                return Integer.MIN_VALUE;
            }
        }
        int[] rim = Arrays.copyOf(heights, 8);
        Arrays.sort(heights);
        Arrays.sort(rim);
        return heights[12] - heights[0] > UNEVEN ? Integer.MIN_VALUE : rim[4];
    }

    /** Whether a village may come to cover {@code (x, z)}. */
    private static boolean byVillage(GenerationContext context, int x, int z) {
        int keep = VillagePlan.REACH + 24;
        int rx = Math.floorDiv(x + Villages.REGION / 2, Villages.REGION);
        int rz = Math.floorDiv(z + Villages.REGION / 2, Villages.REGION);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                // (its places lie up to 294 blocks from the region's middle: most regions need no looking at)
                if (Math.abs((rx + i) * Villages.REGION - x) > 294 + keep || Math.abs((rz + j) * Villages.REGION - z) > 294 + keep) {
                    continue;
                }
                Region region = new Region(context.seed(), rx + i, rz + j);
                Optional<BlockPos> site = VILLAGES.computeIfAbsent(region, k -> site(context, k));
                if (site.isPresent() && Math.abs(site.get().getX() - x) < keep && Math.abs(site.get().getZ() - z) < keep) {
                    return true;
                }
            }
        }
        return false;
    }

    /** As {@code Villages.find}: of the region's places with good land, the flattest, or the first that is flat enough. */
    private static Optional<BlockPos> site(GenerationContext context, Region region) {
        BlockPos best = null;
        int least = Integer.MAX_VALUE;
        for (BlockPos at : Villages.places(region.seed(), region.x(), region.z(), null)) {
            Holder<Biome> b = biome(context, at.getX(), 64, at.getZ());
            if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_BEACH)) {
                continue;
            }
            int lo = Integer.MAX_VALUE;
            int hi = Integer.MIN_VALUE;
            int wet = 0;
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    int h = context.chunkGenerator().getBaseHeight(at.getX() + i * 30, at.getZ() + j * 30, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                    lo = Math.min(lo, h);
                    hi = Math.max(hi, h);
                    wet += h < context.chunkGenerator().getSeaLevel() ? 1 : 0;
                }
            }
            int rough = hi - lo + wet * 4;
            if (rough < least) {
                least = rough;
                best = at;
            }
            if (rough <= 8) {
                break;
            }
        }
        return Optional.ofNullable(best);
    }

    @Override
    public StructureType<?> type() {
        return Rift.STRUCTURE.get();
    }
}
