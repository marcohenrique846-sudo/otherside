package com.marco.otherside.worldgen.pyramid;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

import java.util.Arrays;
import java.util.Optional;

/**
 * 1.98.0: the great pyramid of the deserts, the Dune Guardian's: one piece ({@link SunPyramidPiece}, from {@link SunPyramidPlan})
 * on ground that is level enough, its floor at the height most of that ground has. (Its id is still {@code desert_sanctuary}:
 * the maps and missions lead to it.)
 */
public class SunPyramidStructure extends Structure {

    /** Where they may stand, as in its structure set (the Agent's bases keep off them). */
    public static final RandomSpreadStructurePlacement SPREAD = new RandomSpreadStructurePlacement(22, 12, RandomSpreadType.LINEAR, 48194721);
    /** How many of the nine places looked at may be under water, and how deep: its foundations go through it. */
    private static final int WET = 3;
    private static final int WET_DEPTH = 24;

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
            heights[i] = height(context, x + (i % 3 - 1) * 58, z + (i / 3 - 1) * 58);
        }
        // the causeway matters most: one walks in there
        for (int i = 0; i < 5; i++) {
            BlockPos way = new BlockPos((i % 2) * 8 - 4, 0, 64 + i * 4).rotate(rotation);
            heights[9 + i] = height(context, x + way.getX(), z + way.getZ());
        }
        // (deserts are few, and most of them lie by the sea or a river)
        int shore = context.chunkGenerator().getSeaLevel() - 2;
        int wet = 0;
        for (int i = 0; i < heights.length; i++) {
            if (heights[i] < shore) {
                if (i >= 9 || i == 4 || heights[i] < shore - WET_DEPTH || ++wet > WET) {
                    return Optional.empty();
                }
                heights[i] = shore;
            }
        }
        int[] sorted = heights.clone();
        Arrays.sort(sorted);
        if (sorted[13] - sorted[0] > 28) {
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
