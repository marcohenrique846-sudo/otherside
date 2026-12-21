package com.marco.otherside.hearth;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * 1.87.0: the Hearthlands' terrain, the plain noise generator but for the vanilla villages, left out of its structure
 * sets: the villages of this world are its own ({@link com.marco.otherside.hearth.village.Villages}).
 */
public class HearthGenerator extends NoiseBasedChunkGenerator {

    public static final MapCodec<HearthGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings)
    ).apply(i, i.stable(HearthGenerator::new)));

    public HearthGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource, settings);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> lookup, RandomState randomState, long seed) {
        if (lookup instanceof HolderLookup.RegistryLookup<StructureSet> registry) {
            lookup = registry.filterElements(set -> !isVillages(set));
        }
        return super.createState(lookup, randomState, seed);
    }

    /** Whether a structure set places vanilla villages (their structures are all {@code village_*}). */
    public static boolean isVillages(StructureSet set) {
        return set.structures().stream().anyMatch(e -> e.structure().is(k -> k.location().getNamespace().equals("minecraft")
                && k.location().getPath().startsWith("village_")));
    }
}
