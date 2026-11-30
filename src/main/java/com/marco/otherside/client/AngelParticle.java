package com.marco.otherside.client;

import com.marco.otherside.world.AngelParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * 1.75.0: the Little Angel's particles ({@link AngelParticles}), all shining on their own. The feather sways and turns as
 * it sinks; the spark pops out past its size and shrinks away, twinkling; the rune rises, growing a little, and fades.
 */
public final class AngelParticle extends TextureSheetParticle {

    private enum Kind { FEATHER, SPARK, RUNE }

    private final Kind kind;
    private final float size;
    private final float phase;

    private AngelParticle(Kind kind, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.kind = kind;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.hasPhysics = false;
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        switch (kind) {
            case FEATHER -> {
                this.friction = 0.9F;
                this.gravity = 0.012F;
                this.lifetime = 50 + this.random.nextInt(40);
                this.size = 0.16F + this.random.nextFloat() * 0.14F;
                this.roll = this.phase;
            }
            case SPARK -> {
                this.friction = 0.86F;
                this.gravity = 0.0F;
                this.lifetime = 14 + this.random.nextInt(14);
                this.size = 0.12F + this.random.nextFloat() * 0.16F;
                this.roll = this.random.nextFloat() * 0.6F - 0.3F;
            }
            default -> {
                this.friction = 0.96F;
                this.gravity = -0.006F;
                this.lifetime = 26 + this.random.nextInt(20);
                this.size = 0.1F + this.random.nextFloat() * 0.08F;
                this.roll = 0.0F;
            }
        }
        this.oRoll = this.roll;
        this.quadSize = 0.0F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) {
            return;
        }
        float life = (float) this.age / this.lifetime;
        this.oRoll = this.roll;
        switch (this.kind) {
            case FEATHER -> {
                this.xd += Math.sin(this.age * 0.17F + this.phase) * 0.004D;
                this.zd += Math.cos(this.age * 0.15F + this.phase) * 0.004D;
                this.roll = this.phase + Mth.sin(this.age * 0.17F + this.phase) * 0.8F;
                this.quadSize = this.size * Mth.clamp(this.age / 4.0F, 0.0F, 1.0F);
                this.alpha = Mth.clamp((1.0F - life) * 4.0F, 0.0F, 1.0F);
            }
            case SPARK -> {
                float pop = Mth.clamp(this.age / 3.0F, 0.0F, 1.0F);
                float twinkle = 0.75F + 0.25F * Mth.sin(this.age * 1.4F + this.phase);
                this.quadSize = this.size * pop * (1.0F - life * life) * twinkle * 1.25F;
            }
            default -> {
                this.quadSize = this.size * (0.6F + 0.7F * life);
                this.alpha = Mth.clamp(this.age / 5.0F, 0.0F, 1.0F) * Mth.clamp((1.0F - life) * 2.0F, 0.0F, 1.0F);
            }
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
        register(event, AngelParticles.ANGEL_FEATHER.get(), Kind.FEATHER);
        register(event, AngelParticles.HOLY_SPARK.get(), Kind.SPARK);
        register(event, AngelParticles.LIGHT_RUNE.get(), Kind.RUNE);
    }

    private static void register(RegisterParticleProvidersEvent event, SimpleParticleType type, Kind kind) {
        event.registerSpriteSet(type, set -> (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, vx, vy, vz) ->
                new AngelParticle(kind, level, x, y, z, vx, vy, vz, set));
    }
}
