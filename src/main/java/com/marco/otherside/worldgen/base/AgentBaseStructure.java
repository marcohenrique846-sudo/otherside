package com.marco.otherside.worldgen.base;

import com.marco.otherside.OtherSide;
import com.marco.otherside.worldgen.pyramid.SunPyramidStructure;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/**
 * 1.100.0: the base of the Agent B-75 in the deserts: one piece ({@link AgentBasePiece}, from {@link AgentBasePlan}) on ground that
 * is level enough. (Its id is still {@code agent_camp}: the maps and missions lead to it.)
 */
public class AgentBaseStructure extends Structure {

    /** How many chunks it keeps from a pyramid's middle. */
    private static final int CLEAR = 7;
    /** How many of the nine places looked at may be under water, and how deep: its foundations go through it. */
    private static final int WET = 2;
    private static final int WET_DEPTH = 16;

    public static final MapCodec<AgentBaseStructure> CODEC = simpleCodec(AgentBaseStructure::new);

    public AgentBaseStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        Rotation rotation = Rotation.getRandom(context.random());
        int[] heights = new int[10];
        for (int i = 0; i < 9; i++) {
            heights[i] = height(context, x + (i % 3 - 1) * 24, z + (i / 3 - 1) * 24);
        }
        // the road matters most: one walks in there
        BlockPos way = new BlockPos(0, 0, 32).rotate(rotation);
        heights[9] = height(context, x + way.getX(), z + way.getZ());
        int shore = context.chunkGenerator().getSeaLevel() - 2;
        int wet = 0;
        for (int i = 0; i < heights.length; i++) {
            if (heights[i] < shore) {
                if (i == 9 || i == 4 || heights[i] < shore - WET_DEPTH || ++wet > WET) {
                    return Optional.empty();
                }
                heights[i] = shore;
            }
        }
        int[] sorted = heights.clone();
        Arrays.sort(sorted);
        if (sorted[9] - sorted[0] > 16 || byPyramid(context)) {
            return Optional.empty();
        }
        BlockPos at = new BlockPos(x, Math.max(context.chunkGenerator().getSeaLevel(), (sorted[4] + sorted[5] + heights[9]) / 3 - 1), z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new AgentBasePiece(at, rotation, seed))));
    }

    /** Whether a pyramid may stand where this would: one of its places is near, and in the same kind of land. */
    private boolean byPyramid(GenerationContext context) {
        ChunkPos here = context.chunkPos();
        int spacing = SunPyramidStructure.SPREAD.spacing();
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                ChunkPos there = SunPyramidStructure.SPREAD.getPotentialStructureChunk(context.seed(), here.x + i * spacing, here.z + k * spacing);
                if (there.getChessboardDistance(here) <= CLEAR) {
                    int x = there.getMiddleBlockX();
                    int z = there.getMiddleBlockZ();
                    if (this.biomes().contains(context.biomeSource().getNoiseBiome(x >> 2, height(context, x, z) >> 2, z >> 2, context.randomState().sampler()))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return OtherSide.AGENT_BASE.get();
    }
}
