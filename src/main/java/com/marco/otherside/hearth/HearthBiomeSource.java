package com.marco.otherside.hearth;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * 1.86.0: the biomes of the Hearthlands: those of the Overworld, with the birch forests turned into the Violet Birch
 * Forest, and great patches of it (a slow noise, some 200 blocks a cell) over the plains, forests and meadows.
 */
public final class HearthBiomeSource extends BiomeSource {

    public static final MapCodec<HearthBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("base").forGetter(s -> s.base),
            Biome.CODEC.fieldOf("violet").forGetter(s -> s.violet)
    ).apply(i, HearthBiomeSource::new));

    private final BiomeSource base;
    private final Holder<Biome> violet;

    public HearthBiomeSource(BiomeSource base, Holder<Biome> violet) {
        this.base = base;
        this.violet = violet;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(base.possibleBiomes().stream(), Stream.of(violet)).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> b = base.getNoiseBiome(x, y, z, sampler);
        if (b.is(Biomes.BIRCH_FOREST) || b.is(Biomes.OLD_GROWTH_BIRCH_FOREST)) {
            return violet;
        }
        if ((b.is(Biomes.FOREST) || b.is(Biomes.FLOWER_FOREST) || b.is(Biomes.PLAINS) || b.is(Biomes.MEADOW) || b.is(Biomes.DARK_FOREST)
                || b.is(Biomes.SUNFLOWER_PLAINS)) && patch(x, z) > 0.58D) {
            return violet;
        }
        return b;
    }

    /** A smooth value noise in [0, 1] over quart coordinates, cells of 48 quarts. */
    static double patch(int qx, int qz) {
        double fx = qx / 48.0D;
        double fz = qz / 48.0D;
        int x0 = (int) Math.floor(fx);
        int z0 = (int) Math.floor(fz);
        double tx = smooth(fx - x0);
        double tz = smooth(fz - z0);
        double a = cell(x0, z0);
        double b = cell(x0 + 1, z0);
        double c = cell(x0, z0 + 1);
        double d = cell(x0 + 1, z0 + 1);
        return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz;
    }

    private static double smooth(double t) {
        return t * t * (3.0D - 2.0D * t);
    }

    private static double cell(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ 0x5EED_1860L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) / (double) (1L << 53);
    }
}
