package com.marco.otherside.hearth.block;

import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.88.0: a violet birch leaf block that glows: a few of them in every crown (the trees' foliage is mostly plain
 * leaves), lit from within, pulsing slowly (its texture), now and then letting a mote of light go.
 */
public class GlowingVioletLeavesBlock extends LeavesBlock {

    public GlowingVioletLeavesBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(14) == 0) {
            level.addParticle(Hearthlands.VIOLET_MOTE.get(), pos.getX() + random.nextDouble(), pos.getY() - 0.05D,
                    pos.getZ() + random.nextDouble(), 0.0D, -0.01D, 0.0D);
        }
    }
}
