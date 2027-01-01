package com.marco.otherside.eden;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 1.104.0: what the Eden's land is made of, column by column: turf where it is open, sand by and under the water, and the layers of its cliffs. */
final class EdenGround {

    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    private final EdenLand land;
    private final BlockState stone = EdenBlocks.STONE.get().defaultBlockState();
    private final BlockState turf = EdenBlocks.TURF.get().defaultBlockState();
    private final BlockState sand = EdenBlocks.SAND.get().defaultBlockState();
    private final BlockState layer = Blocks.WHITE_TERRACOTTA.defaultBlockState();

    EdenGround(EdenLand land) {
        this.land = land;
    }

    /** The blocks of the column at {@code (x, z)}, whose rock is {@code rock[from + y]}; null for air. */
    void dress(int x, int z, boolean[] rock, int from, BlockState[] out) {
        int depth = 99; // how deep under open air or water
        boolean wet = false;
        int shore = EdenLand.SEA + 1 + (int) Math.round(this.land.patch(x, z, 40.0D, 3.0D) * 3.0D);
        for (int y = EdenLand.TOP - 1; y >= 0; y--) {
            if (!rock[from + y]) {
                depth = -1;
                wet = y < EdenLand.SEA;
                out[y] = wet ? WATER : null;
                continue;
            }
            depth++;
            if (y == 0) {
                out[y] = Blocks.BEDROCK.defaultBlockState();
            } else if (depth <= 2 && (wet || y <= shore)) {
                // (never sand with nothing under it)
                out[y] = y > 0 && rock[from + y - 1] ? this.sand : this.stone;
            } else if (depth == 0) {
                out[y] = this.turf;
            } else {
                double l = this.land.layer(x, y, z);
                out[y] = l < 0.10D || l > 0.55D && l < 0.60D ? this.layer : this.stone;
            }
        }
    }
}
