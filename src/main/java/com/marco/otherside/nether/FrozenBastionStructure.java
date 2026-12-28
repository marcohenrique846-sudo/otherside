package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * 1.96.0: the Frozen Bastion of the Frozen Spires: one piece ({@link FrozenBastionPiece}, from {@link FrozenBastionPlan}), put at the
 * height where the cave is widest, over the lava, so that it stands in the open and little of it has to be dug.
 */
public class FrozenBastionStructure extends Structure {

    public static final MapCodec<FrozenBastionStructure> CODEC = simpleCodec(FrozenBastionStructure::new);
    private static final int LOWEST = 35;
    private static final int HIGHEST = 61;

    public FrozenBastionStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        // (cheap to know, and the columns below are not)
        int inside = 0;
        for (int i = 0; i < 5; i++) {
            int px = x + (i == 1 ? 22 : i == 2 ? -22 : 0);
            int pz = z + (i == 3 ? 22 : i == 4 ? -22 : 0);
            if (context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(px), QuartPos.fromBlock(45), QuartPos.fromBlock(pz), context.randomState().sampler()))) {
                inside++;
            } else if (i == 0) {
                return Optional.empty();
            }
        }
        if (inside < 4) {
            return Optional.empty();
        }
        NoiseColumn[] columns = new NoiseColumn[25];
        for (int i = 0; i < 25; i++) {
            columns[i] = context.chunkGenerator().getBaseColumn(x + (i % 5 - 2) * 10, z + (i / 5 - 2) * 10, context.heightAccessor(), context.randomState());
        }
        int best = LOWEST;
        double most = -1.0D;
        for (int y = LOWEST; y <= HIGHEST; y += 2) {
            double open = 0.0D;
            for (NoiseColumn column : columns) {
                for (int up = 2; up <= 26; up += 3) {
                    open += column.getBlock(y + up).isAir() ? 1.0D : 0.0D;
                }
                for (int down = 0; down < 8; down += 2) {
                    open += column.getBlock(y - down).isAir() ? 0.0D : 0.8D;
                }
            }
            if (open > most) {
                most = open;
                best = y;
            }
        }
        BlockPos at = new BlockPos(x, best, z);
        Rotation rotation = Rotation.getRandom(context.random());
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new FrozenBastionPiece(at, rotation, seed))));
    }

    @Override
    public StructureType<?> type() {
        return OtherSide.FROZEN_BASTION.get();
    }
}
