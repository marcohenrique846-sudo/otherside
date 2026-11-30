package com.marco.otherside.worldgen;

import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.73.0: bars, glass panes, fences and walls laid by a generator start unjoined (loose posts), since a block's arms come from
 * its neighbours only when they are updated. The generators mark them for the game's post-processing, which joins them once
 * the chunks round them are there.
 */
public final class Connections {

    private Connections() {
    }

    /** Whether a generator must mark {@code state} for post-processing (it reaches out to its neighbours, or it flows). */
    public static boolean needsUpdate(BlockState state) {
        return state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock
                || state.getBlock() instanceof LiquidBlock;
    }
}
