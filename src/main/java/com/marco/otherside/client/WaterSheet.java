package com.marco.otherside.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * 1.93.0: how the water's particles are drawn: blended one over the other without writing how far off they are. With the
 * game's own translucent sheet each patch of foam hid the ones lying level with it, or not, pixel by pixel and frame by
 * frame, which showed as flickering stripes wherever two overlapped.
 */
final class WaterSheet implements ParticleRenderType {

    static final ParticleRenderType TYPE = new WaterSheet();

    private WaterSheet() {
    }

    @Override
    public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public String toString() {
        return "OTHERSIDE_WATER";
    }
}
