package com.marco.otherside.eden;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 1.104.0: what the Eden's land is made of, column by column: turf where it is open, sand by and under the water, and the
 * layers of its cliffs; in the Ember Fen dark red turf, mud and a rock with glowing veins. In the caves patches of turf, where the lumes give them light.
 */
final class EdenGround {

    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    private final EdenLand land;
    private final BlockState stone = EdenBlocks.STONE.get().defaultBlockState();
    private final BlockState turf = EdenBlocks.TURF.get().defaultBlockState();
    private final BlockState sand = EdenBlocks.SAND.get().defaultBlockState();
    private final BlockState layer = Blocks.WHITE_TERRACOTTA.defaultBlockState();
    private final BlockState ember = EmberBlocks.STONE.get().defaultBlockState();
    private final BlockState vein = EmberBlocks.VEINED_STONE.get().defaultBlockState();
    private final BlockState scorched = EmberBlocks.TURF.get().defaultBlockState();
    private final BlockState mud = EmberBlocks.MUD.get().defaultBlockState();

    EdenGround(EdenLand land) {
        this.land = land;
    }

    /** The blocks of the column at {@code (x, z)}, which is {@code rock[from + y]} ({@link EdenLand#fill}); null for air. */
    void dress(int x, int z, byte[] rock, int from, BlockState[] out) {
        int depth = 99; // how deep under open air or water
        boolean wet = false;
        boolean cave = false;
        boolean fen = this.land.kindAt(x, z) == EdenLand.Kind.EMBER;
        double damp = this.land.patch(x, z, 17.0D, 133.0D);
        int shore = EdenLand.SEA + 1 + (int) Math.round(this.land.patch(x, z, 40.0D, 3.0D) * 3.0D);
        for (int y = EdenLand.TOP - 1; y >= 0; y--) {
            if (rock[from + y] != EdenLand.ROCK) {
                depth = -1;
                cave = rock[from + y] == EdenLand.CAVE;
                wet = y < EdenLand.SEA && !cave;
                out[y] = wet ? WATER : null;
                continue;
            }
            depth++;
            if (y == 0) {
                out[y] = Blocks.BEDROCK.defaultBlockState();
            } else if (cave && depth <= 2) {
                // the floor of a cave: turf in some places, bare rock in others, sand in its hollows
                out[y] = depth == 0 && damp > 0.02D ? fen ? this.scorched : this.turf : depth <= 1 && damp < -0.30D && rock[from + y - 1] == EdenLand.ROCK && !fen ? this.sand : this.rock(x, y, z, fen);
            } else if (fen) {
                out[y] = depth <= 2 && wet ? this.land.patch(x, z, 8.0D, 211.0D) > 0.24D ? this.vein : this.mud : depth == 0 ? damp < -0.34D ? this.mud : this.scorched : this.rock(x, y, z, true);
            } else if (depth <= 2 && (wet || y <= shore)) {
                // (never sand with nothing under it)
                out[y] = y > 0 && rock[from + y - 1] == EdenLand.ROCK ? this.sand : this.stone;
            } else if (depth == 0) {
                out[y] = this.turf;
            } else {
                out[y] = this.rock(x, y, z, false);
            }
        }
    }

    private BlockState rock(int x, int y, int z, boolean fen) {
        double l = this.land.layer(x, y, z);
        if (fen && y > 14 + l * 8.0D) {
            return Math.abs(this.land.patch(x + y * 1.3D, z - y * 0.9D, 13.0D, 177.0D)) < 0.035D ? this.vein : this.ember;
        }
        return l < 0.10D || l > 0.55D && l < 0.60D ? this.layer : this.stone;
    }
}
