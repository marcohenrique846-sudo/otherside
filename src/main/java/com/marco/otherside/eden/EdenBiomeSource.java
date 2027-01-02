package com.marco.otherside.eden;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/** 1.104.0: the biomes of the Crimson Eden, as its land has them ({@link EdenLand#kindAt}); the same from top to bottom. */
public final class EdenBiomeSource extends BiomeSource {

    public static final MapCodec<EdenBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryOps.retrieveElement(CrimsonEden.FOREST),
            RegistryOps.retrieveElement(CrimsonEden.GROVE),
            RegistryOps.retrieveElement(CrimsonEden.MEADOWS),
            RegistryOps.retrieveElement(CrimsonEden.SHALLOWS),
            RegistryOps.retrieveElement(CrimsonEden.EMBER),
            RegistryOps.retrieveElement(CrimsonEden.OCEAN)
    ).apply(i, EdenBiomeSource::new));

    private final Holder<Biome> forest;
    private final Holder<Biome> grove;
    private final Holder<Biome> meadows;
    private final Holder<Biome> shallows;
    private final Holder<Biome> ember;
    private final Holder<Biome> ocean;
    /** The land of this world's seed, told by {@link EdenGenerator} before any of it is made. */
    volatile EdenLand land = new EdenLand(0L);

    public EdenBiomeSource(Holder<Biome> forest, Holder<Biome> grove, Holder<Biome> meadows, Holder<Biome> shallows, Holder<Biome> ember, Holder<Biome> ocean) {
        this.forest = forest;
        this.grove = grove;
        this.meadows = meadows;
        this.shallows = shallows;
        this.ember = ember;
        this.ocean = ocean;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(this.forest, this.grove, this.meadows, this.shallows, this.ember, this.ocean);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return switch (this.land.kindAt(QuartPos.toBlock(x), QuartPos.toBlock(z))) {
            case FOREST -> this.forest;
            case GROVE -> this.grove;
            case MEADOW -> this.meadows;
            case SHALLOWS -> this.shallows;
            case EMBER -> this.ember;
            case OCEAN -> this.ocean;
        };
    }
}
