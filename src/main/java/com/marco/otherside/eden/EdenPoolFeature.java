package com.marco.otherside.eden;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** 1.104.0: a still pool on a terrace, two or three rounds run together. (The game's own lake reaches out of its chunks when it holds water.) */
public class EdenPoolFeature extends Feature<NoneFeatureConfiguration> {

    public EdenPoolFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = context.origin().below();
        if (ground.getY() <= EdenLand.SEA + 1 || !level.getBlockState(ground).is(EdenBlocks.TURF)) {
            return false;
        }
        int far = 3 + random.nextInt(3);
        EdenFallsFeature.basin(level, random, ground, far);
        for (int i = random.nextInt(3); i > 0; i--) {
            EdenFallsFeature.basin(level, random, ground.offset(random.nextInt(2 * far + 1) - far, 0, random.nextInt(2 * far + 1) - far), 2 + random.nextInt(3));
        }
        return true;
    }
}
