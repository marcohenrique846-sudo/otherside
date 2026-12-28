package com.marco.otherside.worldgen.pyramid;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/**
 * 1.98.0: the great pyramid of the deserts, the Dune Guardian's: one piece ({@link SunPyramidPiece}, from {@link SunPyramidPlan})
 * on ground that is level enough, its floor at the height most of that ground has. (Its id is still {@code desert_sanctuary}:
 * the maps and missions lead to it.)
 */
public class SunPyramidStructure extends Structure {

    public static final MapCodec<SunPyramidStructure> CODEC = simpleCodec(SunPyramidStructure::new);

    public SunPyramidStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        Rotation rotation = Rotation.getRandom(context.random());
        int[] heights = new int[14];
        for (int i = 0; i < 9; i++) {
            heights[i] = height(context, x + (i % 3 - 1) * 44, z + (i / 3 - 1) * 44);
        }
        // the causeway matters most: one walks in there
        for (int i = 0; i < 5; i++) {
            BlockPos way = new BlockPos((i % 2) * 8 - 4, 0, 48 + i * 4).rotate(rotation);
            heights[9 + i] = height(context, x + way.getX(), z + way.getZ());
        }
        int[] sorted = heights.clone();
        Arrays.sort(sorted);
        if (sorted[0] < context.chunkGenerator().getSeaLevel() - 2 || sorted[13] - sorted[0] > 22) {
            return Optional.empty();
        }
        BlockPos at = new BlockPos(x, Math.max(context.chunkGenerator().getSeaLevel(), (sorted[6] + heights[10] + heights[12]) / 3 - 1), z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new SunPyramidPiece(at, rotation, seed))));
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return OtherSide.SUN_PYRAMID.get();
    }
}
