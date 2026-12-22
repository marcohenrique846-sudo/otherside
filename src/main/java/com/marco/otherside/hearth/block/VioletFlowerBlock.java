package com.marco.otherside.hearth.block;

import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.88.0: the flowers that grow only in the Violet Birch Forest. The glowing ones ({@code sparkle} &gt; 0) give off a
 * mote of light now and then.
 */
public class VioletFlowerBlock extends FlowerBlock {

    private final int sparkle;

    public VioletFlowerBlock(Holder<MobEffect> effect, float seconds, int sparkle, Properties properties) {
        super(effect, seconds, properties);
        this.sparkle = sparkle;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (sparkle > 0 && random.nextInt(sparkle) == 0) {
            var off = state.getOffset(level, pos);
            level.addParticle(Hearthlands.VIOLET_MOTE.get(), pos.getX() + 0.5D + off.x, pos.getY() + 0.6D, pos.getZ() + 0.5D + off.z,
                    0.0D, 0.01D, 0.0D);
        }
    }
}
