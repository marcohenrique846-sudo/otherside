package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.worldgen.radiant.RadiantGenerator;
import com.marco.otherside.worldgen.radiant.RadiantPlan;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.91.0: the two isles only the Radiant Atlas knows: the Crystal Garden (great crystals of light over a mossy isle at dusk)
 * and the Star Observatory (a domed observatory with a giant telescope, always at night). Data: {@code tools/radiant_191_assets.py}.
 */
public final class RadiantIsles {

    public static final ResourceKey<Level> CRYSTAL_GARDEN = level("crystal_garden");
    public static final ResourceKey<Level> STAR_OBSERVATORY = level("star_observatory");
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    static {
        GENERATORS.register("radiant_isle", () -> RadiantGenerator.CODEC);
    }

    private RadiantIsles() {
    }

    private static ResourceKey<Level> level(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name));
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
    }

    /** Where the atlas brings one: south of the middle, facing it (north). */
    public static Vec3 arrival(StarAtlas.Place place) {
        return Vec3.atBottomCenterOf(RadiantPlan.arrival(place == StarAtlas.Place.CRYSTAL_GARDEN ? RadiantPlan.Isle.CRYSTAL_GARDEN : RadiantPlan.Isle.STAR_OBSERVATORY));
    }
}
