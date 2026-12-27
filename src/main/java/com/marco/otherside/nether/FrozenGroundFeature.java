package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 1.95.0: freezes a chunk of the Nether where the Frozen Spires lie, before anything is built in it: snow and packed ice over
 * the ground, icy ceilings, frozen netherrack within, and a thick sheet of ice over the sea of lava, the lava still under it.
 */
public class FrozenGroundFeature extends Feature<NoneFeatureConfiguration> {

    public FrozenGroundFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean ground(BlockState s) {
        return s.is(Blocks.NETHERRACK) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL) || s.is(Blocks.BASALT) || s.is(Blocks.BLACKSTONE)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CRIMSON_NYLIUM) || s.is(Blocks.WARPED_NYLIUM);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ChunkAccess chunk = level.getChunk(ctx.origin());
        int cx = chunk.getPos().getMinBlockX();
        int cz = chunk.getPos().getMinBlockZ();
        int low = chunk.getMinBuildHeight();
        int high = Math.min(127, chunk.getMaxBuildHeight() - 1);
        BlockState frozen = OtherSide.FROZEN_NETHERRACK.get().defaultBlockState();
        BlockState packed = Blocks.PACKED_ICE.defaultBlockState();
        BlockState blue = Blocks.BLUE_ICE.defaultBlockState();
        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean any = false;
        boolean[] cold = new boolean[16];
        for (int q = 0; q < 16; q++) {
            // (the Nether's biomes are the same from top to bottom)
            cold[q] = chunk.getNoiseBiome(QuartPos.fromBlock(cx) + (q & 3), QuartPos.fromBlock(40), QuartPos.fromBlock(cz) + (q >> 2)).is(FrozenSpires.BIOME);
            any |= cold[q];
        }
        if (!any) {
            return false;
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                if (!cold[(x >> 2) + (z >> 2) * 4]) {
                    continue;
                }
                int wx = cx + x;
                int wz = cz + z;
                int under = 1000; // how deep under open air
                BlockState above = Blocks.BEDROCK.defaultBlockState();
                double drift = FrozenSpires.noise(wx, 0, wz, 9.0D, 1);
                for (int y = high; y >= low; y--) {
                    BlockState s = chunk.getBlockState(p.set(wx, y, wz));
                    if (s.isAir()) {
                        under = 0;
                    } else if (s.is(Blocks.LAVA)) {
                        if (under < 1000) {
                            // the sea: ice three blocks thick (blue in streaks), and a skin of obsidian before the lava
                            under++;
                            if (under <= 4) {
                                double streak = FrozenSpires.noise(wx, y, wz, 6.0D, 2);
                                chunk.setBlockState(p, under == 4 ? Blocks.OBSIDIAN.defaultBlockState() : streak > 0.62D ? blue : packed, false);
                            }
                        }
                    } else if (ground(s)) {
                        under++;
                        BlockState put = frozen;
                        if (under <= 4) {
                            int white = 1 + (int) (drift * 2.4D);
                            put = under <= white && drift > 0.28D ? snow : FrozenSpires.noise(wx, y, wz, 5.0D, 3) > 0.66D ? blue : packed;
                            if (under == 1 && put == snow && above.isAir() && y + 1 <= high) {
                                int layers = (int) (FrozenSpires.noise(wx, 7, wz, 5.0D, 4) * 5.5D) - 1;
                                if (layers > 0) {
                                    chunk.setBlockState(p.set(wx, y + 1, wz), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers), false);
                                    p.set(wx, y, wz);
                                }
                            }
                        } else {
                            // a ceiling: ice hangs under it
                            for (int d = 1; d <= 3; d++) {
                                if (y - d >= low && chunk.getBlockState(p.set(wx, y - d, wz)).isAir()) {
                                    put = FrozenSpires.noise(wx, y, wz, 6.0D, 5) > 0.45D ? packed : frozen;
                                    break;
                                }
                            }
                            p.set(wx, y, wz);
                        }
                        chunk.setBlockState(p, put, false);
                    } else {
                        under = Math.max(under, 1000);
                    }
                    above = s;
                }
            }
        }
        return true;
    }
}
