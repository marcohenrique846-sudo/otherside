package com.marco.otherside.client;

import com.marco.otherside.world.WaterParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Vector3f;

/**
 * A curl of The Silhouette's wind (1.48.0): a pale swirl of air that unfurls as it flies, turned on the screen to lie along the
 * way it is thrown, slowing as it goes and fading out. One in four is a dark one, of his shadow.
 */
public final class VoidWindParticle extends TextureSheetParticle {

    private final SpriteSet sprites;
    private final float peak;

    private VoidWindParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.friction = 0.9F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 12 + this.random.nextInt(10);
        this.quadSize = 0.45F + this.random.nextFloat() * 0.7F;
        boolean dark = this.random.nextInt(4) == 0;
        float shade = dark ? 0.22F + this.random.nextFloat() * 0.1F : 0.82F + this.random.nextFloat() * 0.15F;
        this.setColor(shade, shade * 0.97F, Math.min(1.0F, shade * 1.12F + 0.04F));
        this.peak = dark ? 0.75F : 0.6F;
        this.alpha = 0.0F;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
            float t = (float) this.age / this.lifetime;
            this.alpha = this.peak * Math.min(1.0F, Math.min(t * 6.0F, (1.0F - t) * 2.5F));
            this.quadSize *= 1.03F; // it spreads as it slows
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        // lie along the way it flies, as seen from the camera
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        double along = this.xd * left.x() + this.yd * left.y() + this.zd * left.z();
        double rise = this.xd * up.x() + this.yd * up.y() + this.zd * up.z();
        if (along * along + rise * rise > 1.0E-6D) {
            this.roll = (float) Mth.atan2(rise, along);
            this.oRoll = this.roll;
        }
        super.render(buffer, camera, partialTicks);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.VOID_WIND.get(), set ->
                (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new VoidWindParticle(level, x, y, z, vx, vy, vz, set));
    }
}
