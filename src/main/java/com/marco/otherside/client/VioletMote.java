package com.marco.otherside.client;

import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * 1.87.0: a mote of magic in the Violet Birch Forest. It swells in, drifts up and sideways in a slow sway, twinkles as
 * it goes and fades out, shining on its own; lavender, pink or near-white.
 */
public final class VioletMote extends TextureSheetParticle {

    private final float size;
    private final float phase;
    private final SpriteSet sprites;

    private VioletMote(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.hasPhysics = false;
        this.gravity = -0.0025F;
        this.friction = 0.97F;
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.lifetime = 60 + this.random.nextInt(50);
        this.size = 0.05F + this.random.nextFloat() * 0.06F;
        this.xd = (this.random.nextDouble() - 0.5D) * 0.01D;
        this.yd = 0.004D + this.random.nextDouble() * 0.006D;
        this.zd = (this.random.nextDouble() - 0.5D) * 0.01D;
        float tint = this.random.nextFloat();
        if (tint < 0.55F) {
            setColor(0.86F, 0.74F, 1.0F);
        } else if (tint < 0.8F) {
            setColor(1.0F, 0.78F, 0.95F);
        } else {
            setColor(0.96F, 0.94F, 1.0F);
        }
        this.quadSize = 0.0F;
        this.alpha = 0.0F;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) {
            return;
        }
        float life = (float) this.age / this.lifetime;
        this.xd += Mth.sin(this.age * 0.08F + this.phase) * 0.0006D;
        this.zd += Mth.cos(this.age * 0.07F + this.phase) * 0.0006D;
        float twinkle = 0.7F + 0.3F * Mth.sin(this.age * 0.5F + this.phase);
        // swell in over the first fifth, fade over the last third
        float in = Mth.clamp(life * 5.0F, 0.0F, 1.0F);
        float out = Mth.clamp((1.0F - life) * 3.0F, 0.0F, 1.0F);
        this.quadSize = this.size * in * (0.85F + 0.15F * twinkle);
        this.alpha = in * out * twinkle;
        setSpriteFromAge(this.sprites);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Hearthlands.VIOLET_MOTE.get(), set -> (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, vx, vy, vz) ->
                new VioletMote(level, x, y, z, set));
    }
}
