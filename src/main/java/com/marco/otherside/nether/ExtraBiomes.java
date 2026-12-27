package com.marco.otherside.nether;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

/**
 * 1.95.0: what {@code MultiNoiseBiomeSourceMixin} makes a multi-noise biome source able to do: take one more biome among its own,
 * for as long as the game runs. What is saved with the world stays the vanilla preset, so a world opened without the mod (or by
 * another that brings its own biomes) is not broken by it.
 */
public interface ExtraBiomes {

    void otherside$add(Pair<Climate.ParameterPoint, Holder<Biome>> biome);

    /** {@code biomes} with those added, or itself if it has them all. */
    java.util.Set<Holder<Biome>> otherside$with(java.util.Set<Holder<Biome>> biomes);
}
