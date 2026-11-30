package com.marco.otherside.client;

import com.marco.otherside.world.WaterParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * A cyan star twinkling out of Mit (1.71.0, textures from {@code tools/mit_star_171.py}). It pops out (growing past its size
 * and settling, an eased overshoot), drifts the way it was sent, slowing, rising a little and turning slowly, its points
 * growing and shrinking (the frames played back and forth, each star at its own beat), and at the end shrinks away. It shines
 * on its own (full bright), cyan, some paler.
 */
public final class MitStarParticle extends TextureSheetParticle {

    private final SpriteSet sprites;
    private final float size;
    private final int beat;
    private final float spin;

    private MitStarParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.friction = 0.93F;
        this.gravity = -0.004F; // it rises a little
        this.hasPhysics = false;
        this.lifetime = 28 + this.random.nextInt(24);
        this.size = MitStarMotion.size(this.random.nextFloat());
        this.quadSize = 0.0F;
        this.beat = this.random.nextInt(10);
        this.spin = (this.random.nextFloat() - 0.5F) * 0.12F;
        this.roll = this.random.nextFloat() * 0.6F - 0.3F;
        this.oRoll = this.roll;
        float pale = this.random.nextFloat() * 0.45F;
        this.setColor(0.25F + 0.75F * pale, 0.85F + 0.15F * pale, 1.0F);
        this.setSprite(sprites.get(0, 5));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.oRoll = this.roll;
            this.roll += this.spin;
            this.setSprite(this.sprites.get(MitStarMotion.frame(this.age + this.beat), 5));
            this.quadSize = this.size * MitStarMotion.grow((float) this.age / this.lifetime);
        }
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
        event.registerSpriteSet(WaterParticles.MIT_STAR.get(), set ->
                (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new MitStarParticle(level, x, y, z, vx, vy, vz, set));
    }
}
