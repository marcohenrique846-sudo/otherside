package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * The particles of the water effects (drawn by {@code client.WaterEffects}): a ring spreading on the surface, a patch of
 * foam floating on it and a drop of water thrown up; and the leaf falling from the trees ({@code client.LeafEffects}).
 */
public final class WaterParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, OtherSide.MODID);
    public static final Supplier<SimpleParticleType> RIPPLE = PARTICLES.register("water_ripple", () -> new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> FOAM = PARTICLES.register("water_foam", () -> new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> DROPLET = PARTICLES.register("water_droplet", () -> new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> FALLING_LEAF = PARTICLES.register("falling_leaf", () -> new SimpleParticleType(false));
    /** A faint streak of air in the wind ({@code client.WindClient}). */
    public static final Supplier<SimpleParticleType> WIND_WISP = PARTICLES.register("wind_wisp", () -> new SimpleParticleType(false));
    /** A curl of The Silhouette's wind (1.48.0, {@code client.VoidWindParticle}): sent with a speed, it streaks the way it is thrown. */
    public static final Supplier<SimpleParticleType> VOID_WIND = PARTICLES.register("void_wind", () -> new SimpleParticleType(true));

    /** A cyan star twinkling out of Mit (1.71.0, {@code client.MitStarParticle}): sent with a speed, it drifts that way. */
    public static final Supplier<SimpleParticleType> MIT_STAR = PARTICLES.register("mit_star", () -> new SimpleParticleType(true));

    /** The mist of a whale's breath (1.92.0, {@code client.WhaleEffects}). */
    public static final Supplier<SimpleParticleType> WHALE_MIST = PARTICLES.register("whale_mist", () -> new SimpleParticleType(true));

    private WaterParticles() {
    }

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
