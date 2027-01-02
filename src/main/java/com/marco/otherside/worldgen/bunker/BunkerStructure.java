package com.marco.otherside.worldgen.bunker;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** 1.106.0: the flesh bunker ({@link BunkerPiece}), where its guard house stands level and nothing of what is below would come out of a slope. (Its id is still {@code flesh_lab}.) */
public class BunkerStructure extends Structure {

    public static final MapCodec<BunkerStructure> CODEC = simpleCodec(BunkerStructure::new);
    /** How far the ground may fall away over it: the first floor's roof is at -6. */
    private static final int COVER = 4;
    private static final int[][] OVER = {{0, 0}, {-18, -20}, {18, -20}, {-18, 20}, {18, 20}, {-18, 0}, {18, 0}, {0, -28}, {0, 18}, {0, 28}};
    /** The guard house and the way to its door stand free: the ground is not much higher there. */
    private static final int[][] FREE = {{0, 30}, {-6, 30}, {6, 30}, {-6, 40}, {6, 40}, {0, 36}, {0, 49}};

    public BunkerStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        for (Rotation rotation : Rotation.getShuffled(context.random())) {
            int door = height(context, x, z, 0, 42, rotation);
            if (door < context.chunkGenerator().getSeaLevel() || Math.abs(height(context, x, z, 0, 46, rotation) - door) > 2) {
                continue;
            }
            int ground = door - 1;
            boolean covered = ground + BunkerPlan.Y0 > context.heightAccessor().getMinBuildHeight() + 5;
            for (int i = 0; covered && i < OVER.length; i++) {
                covered = height(context, x, z, OVER[i][0], OVER[i][1], rotation) >= ground - COVER;
            }
            for (int i = 0; covered && i < FREE.length; i++) {
                covered = height(context, x, z, FREE[i][0], FREE[i][1], rotation) <= ground + 2;
            }
            if (covered) {
                BlockPos at = new BlockPos(x, ground, z);
                long seed = context.random().nextLong();
                return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new BunkerPiece(at, rotation, seed))));
            }
        }
        return Optional.empty();
    }

    private static int height(GenerationContext context, int x, int z, int dx, int dz, Rotation rotation) {
        BlockPos off = new BlockPos(dx, 0, dz).rotate(rotation);
        return context.chunkGenerator().getFirstFreeHeight(x + off.getX(), z + off.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return OtherSide.BUNKER.get();
    }
}
