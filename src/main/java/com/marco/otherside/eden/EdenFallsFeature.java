package com.marco.otherside.eden;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * 1.104.0: a waterfall out of a cliff: a slit some blocks wide with springs in it, the sheet of water already hanging down when one first
 * sees it, and where it comes down on land a basin to hold it.
 */
public class EdenFallsFeature extends Feature<NoneFeatureConfiguration> {

    private static final int LEAST = 9;
    private static final BlockState SPRING = Blocks.WATER.defaultBlockState();

    public EdenFallsFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean rock(BlockState state) {
        return state.is(EdenBlocks.STONE) || state.is(EdenBlocks.TURF) || state.is(Blocks.WHITE_TERRACOTTA)
                || state.is(EmberBlocks.STONE) || state.is(EmberBlocks.TURF) || state.is(EmberBlocks.VEINED_STONE);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < 24; attempt++) {
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos lip = new BlockPos(context.origin().getX() + random.nextInt(16), EdenLand.SEA + LEAST + random.nextInt(70), context.origin().getZ() + random.nextInt(16));
            if (!rock(level.getBlockState(lip)) || !level.isEmptyBlock(at.setWithOffset(lip, out)) || !rock(level.getBlockState(at.setWithOffset(lip, out.getOpposite())))) {
                continue;
            }
            // as near under the upper edge of the cliff as may be
            while (rock(level.getBlockState(at.setWithOffset(lip, 0, 2, 0))) && level.isEmptyBlock(at.setWithOffset(lip, out).move(0, 1, 0)) && lip.getY() < EdenLand.TOP) {
                lip = lip.above();
            }
            int drop = drop(level, lip.relative(out));
            if (drop < LEAST) {
                continue;
            }
            Direction side = out.getClockWise();
            int wide = 1 + random.nextInt(2) + (drop > 24 ? 1 : 0);
            int from = 0;
            int to = 0;
            while (from > -wide && fits(level, lip.relative(side, from - 1), out)) {
                from--;
            }
            while (to < wide && fits(level, lip.relative(side, to + 1), out)) {
                to++;
            }
            for (int i = from; i <= to; i++) {
                BlockPos spring = lip.relative(side, i);
                level.setBlock(spring, SPRING, 2);
                level.scheduleTick(spring, Fluids.WATER, 0);
                sheet(level, spring.relative(out));
            }
            BlockPos foot = lip.relative(out).below(drop - 1);
            if (level.getFluidState(foot.below()).isEmpty()) {
                basin(level, random, foot.below().relative(out), 2 + wide);
            }
            return true;
        }
        return false;
    }

    /** How many blocks of air are under and at {@code from}, down to water or ground. */
    private static int drop(WorldGenLevel level, BlockPos from) {
        BlockPos.MutableBlockPos at = from.mutable();
        int n = 0;
        while (n < 100 && at.getY() > 2 && level.isEmptyBlock(at)) {
            at.move(Direction.DOWN);
            n++;
        }
        return n;
    }

    /** Whether the slit can go on here: open before it, shut in on the other sides. */
    private static boolean fits(WorldGenLevel level, BlockPos pos, Direction out) {
        if (!rock(level.getBlockState(pos)) || !rock(level.getBlockState(pos.below())) || !rock(level.getBlockState(pos.relative(out.getOpposite())))
                || !level.isEmptyBlock(pos.relative(out)) || drop(level, pos.relative(out)) < LEAST - 3) {
            return false;
        }
        return rock(level.getBlockState(pos.relative(out.getClockWise()))) && rock(level.getBlockState(pos.relative(out.getCounterClockWise())));
    }

    private static void sheet(WorldGenLevel level, BlockPos from) {
        BlockState falling = Fluids.FLOWING_WATER.getFlowing(8, true).createLegacyBlock();
        BlockPos.MutableBlockPos at = from.mutable();
        for (int i = 0; i < 100 && level.isEmptyBlock(at) && at.getY() > 2; i++) {
            level.setBlock(at, falling, 2);
            if (i % 8 == 0) {
                level.scheduleTick(at.immutable(), Fluids.FLOWING_WATER, 1);
            }
            at.move(Direction.DOWN);
        }
        level.scheduleTick(at.above(), Fluids.FLOWING_WATER, 1);
    }

    /** A pool in the ground, shut in all round by rock that is there or is put there. */
    static void basin(WorldGenLevel level, RandomSource random, BlockPos middle, int far) {
        double squash = 0.8D + random.nextDouble() * 0.4D;
        for (int dx = -far - 1; dx <= far + 1; dx++) {
            for (int dz = -far - 1; dz <= far + 1; dz++) {
                double d = Math.sqrt(dx * dx * squash + dz * dz / squash) / far;
                if (d > 1.0D) {
                    continue;
                }
                BlockPos at = middle.offset(dx, 0, dz);
                // only where the ground is level with the pool: it must not run out
                if (!rock(level.getBlockState(at)) || !open(level.getBlockState(at.above()))) {
                    continue;
                }
                boolean shut = true;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockState next = level.getBlockState(at.relative(side));
                    shut &= rock(next) || next.is(BlockTags.SAND) || next.is(Blocks.WATER) && next.getFluidState().isSource();
                }
                if (!shut || !level.getBlockState(at.below()).isSolid()) {
                    continue;
                }
                level.setBlock(at, SPRING, 2);
                if (d < 0.55D && rock(level.getBlockState(at.below())) && level.getBlockState(at.below(2)).isSolid()) {
                    level.setBlock(at.below(), SPRING, 2);
                    level.setBlock(at.below(2), EdenBlocks.SAND.get().defaultBlockState(), 2);
                } else {
                    level.setBlock(at.below(), EdenBlocks.SAND.get().defaultBlockState(), 2);
                }
                if (!level.getBlockState(at.above()).isAir() && level.getFluidState(at.above()).isEmpty()) {
                    level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static boolean open(BlockState state) {
        return state.isAir() || !state.getFluidState().isEmpty() || state.is(BlockTags.REPLACEABLE_BY_TREES);
    }
}
