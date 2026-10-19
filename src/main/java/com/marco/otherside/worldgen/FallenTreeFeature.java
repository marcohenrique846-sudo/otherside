package com.marco.otherside.worldgen;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SapLogBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Fallen oak: a short stump with the trunk lying next to it (4-7 logs), mossy and with the odd mushroom.
 * One log of the trunk carries a vein of Mystic Sap.
 */
public class FallenTreeFeature extends Feature<NoneFeatureConfiguration> {

    public FallenTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos ground = findGround(level, context.origin());
        if (ground == null) {
            return false;
        }
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int length = 4 + random.nextInt(4);

        // The whole trunk must lie on solid ground in open air
        BlockPos start = ground.above().relative(dir, 2);
        for (int i = 0; i < length; i++) {
            BlockPos pos = start.relative(dir, i);
            if (!isReplaceable(level.getBlockState(pos)) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return false;
            }
        }
        if (!isReplaceable(level.getBlockState(ground.above()))) {
            return false;
        }

        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        // Stump, sometimes two blocks tall
        setBlock(level, ground.above(), log);
        if (random.nextInt(3) == 0 && isReplaceable(level.getBlockState(ground.above(2)))) {
            setBlock(level, ground.above(2), log);
        }

        Direction.Axis axis = dir.getAxis();
        int sapIndex = 1 + random.nextInt(length - 2);
        BlockState lying = log.setValue(RotatedPillarBlock.AXIS, axis);
        BlockState sapLog = SapLogBlock.lying(OtherSide.SAP_LOG.get().defaultBlockState(), axis, true);
        for (int i = 0; i < length; i++) {
            BlockPos pos = start.relative(dir, i);
            setBlock(level, pos, i == sapIndex ? sapLog : lying);
            BlockPos top = pos.above();
            if (i != sapIndex && level.getBlockState(top).isAir()) {
                int roll = random.nextInt(10);
                if (roll < 4) {
                    setBlock(level, top, Blocks.MOSS_CARPET.defaultBlockState());
                } else if (roll == 4) {
                    setBlock(level, top, (random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState());
                }
            }
        }
        return true;
    }

    /** Walks down through air, plants and leaves to the first solid, non-log ground block. */
    private static BlockPos findGround(WorldGenLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos pos = origin.mutable();
        for (int i = 0; i < 24; i++) {
            BlockState state = level.getBlockState(pos);
            if (!isReplaceable(state) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
                return state.isFaceSturdy(level, pos, Direction.UP) ? pos.immutable() : null;
            }
            pos.move(Direction.DOWN);
        }
        return null;
    }

    private static boolean isReplaceable(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.FLOWERS)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.SNOW);
    }
}
