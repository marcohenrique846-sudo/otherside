package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * 1.95.0: the Frozen Spires, a biome of ice in the Nether. It is put among the Nether's own biomes when the server starts
 * ({@link #onServerAboutToStart}); its ground is the Nether's, frozen over by {@link FrozenGroundFeature}, and out of it grow the giant ice
 * spikes of {@link IceSpiresFeature}. Only chunks made since then have it.
 */
public final class FrozenSpires {

    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "frozen_spires"));
    /** Where in the Nether's two noises (temperature, humidity) it lies: between the soul sand valleys and the basalt deltas. */
    private static final Climate.ParameterPoint PLACE = Climate.parameters(-0.33F, -0.33F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

    private FrozenSpires() {
    }

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        var registries = event.getServer().registryAccess();
        LevelStem nether = registries.registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.NETHER);
        if (nether != null && join(registries, nether.generator().getBiomeSource())) {
            nether.generator().refreshFeaturesPerStep(); // (worked out already when the world was checked, without it)
        }
    }

    /** Puts it among a source's biomes; false if they are not chosen by noise. */
    public static boolean join(RegistryAccess registries, BiomeSource source) {
        if (!(source instanceof MultiNoiseBiomeSource)) {
            return false;
        }
        Holder<Biome> biome = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(BIOME);
        ((ExtraBiomes) source).otherside$add(Pair.of(PLACE, biome));
        return true;
    }

    public static boolean here(LevelReader level, BlockPos pos) {
        return level.getBiome(pos).is(BIOME);
    }

    /** A steady noise in [0, 1), smooth over about {@code size} blocks. */
    static double noise(double x, double y, double z, double size, int salt) {
        x /= size;
        y /= size;
        z /= size;
        int i = Mth.floor(x);
        int j = Mth.floor(y);
        int k = Mth.floor(z);
        double u = smooth(x - i);
        double v = smooth(y - j);
        double w = smooth(z - k);
        double out = 0.0D;
        for (int n = 0; n < 8; n++) {
            int a = n & 1;
            int b = n >> 1 & 1;
            int c = n >> 2;
            out += hash(i + a, j + b, k + c, salt) * (a == 0 ? 1 - u : u) * (b == 0 ? 1 - v : v) * (c == 0 ? 1 - w : w);
        }
        return out;
    }

    private static double smooth(double t) {
        return t * t * (3.0D - 2.0D * t);
    }

    static double hash(int x, int y, int z, int salt) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L ^ salt * 7919L;
        h = (h ^ h >>> 13) * 0x5DEECE66DL + 0xB;
        h ^= h >>> 17;
        h *= 0x2545F4914F6CDD1DL;
        return (h >>> 40 & 0xFFFFFF) / (double) 0x1000000;
    }
}
