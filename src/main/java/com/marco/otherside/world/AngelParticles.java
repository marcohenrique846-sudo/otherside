package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * 1.75.0: the Little Angel's own particles (drawn by {@code client/AngelParticle}, textures from
 * {@code tools/angel_175_assets.py}): a golden feather drifting down, a four-pointed spark of holy light and a rune of
 * light rising and fading. The Soul Altar uses the spark and the rune too.
 */
public final class AngelParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, OtherSide.MODID);

    public static final Supplier<SimpleParticleType> ANGEL_FEATHER = PARTICLES.register("angel_feather", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> HOLY_SPARK = PARTICLES.register("holy_spark", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> LIGHT_RUNE = PARTICLES.register("light_rune", () -> new SimpleParticleType(true));

    private AngelParticles() {
    }

    public static void register(IEventBus modEventBus) {
        PARTICLES.register(modEventBus);
    }
}
