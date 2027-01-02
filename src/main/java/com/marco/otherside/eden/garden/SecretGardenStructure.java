package com.marco.otherside.eden.garden;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenLand;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** 1.107.0: the Secret Garden ({@link SecretGardenPiece}), only over the open sea: no land reaches up to it nor lies in its shadow. */
public class SecretGardenStructure extends Structure {

    public static final MapCodec<SecretGardenStructure> CODEC = simpleCodec(SecretGardenStructure::new);
    /** No land rises out of the sea within so much of its middle; looked for in steps, from the middle out. */
    private static final int FAR = 84;
    private static final int STEP = 21;

    public SecretGardenStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        for (int ring = 0; ring <= FAR; ring += STEP) {
            int n = Math.max(1, ring * 6 / STEP);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2.0D * i / n;
                if (height(context, x + (int) Math.round(Math.cos(a) * ring), z + (int) Math.round(Math.sin(a) * ring)) >= EdenLand.SEA) {
                    return Optional.empty();
                }
            }
        }
        Rotation rotation = Rotation.getRandom(context.random());
        long seed = context.random().nextLong();
        BlockPos at = new BlockPos(x, SecretGardenPlan.BASE, z);
        // (its biome is asked for down in the sea)
        return Optional.of(new GenerationStub(new BlockPos(x, EdenLand.SEA - 4, z), builder -> builder.addPiece(new SecretGardenPiece(at, rotation, seed))));
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return OtherSide.SECRET_GARDEN.get();
    }
}
