package com.marco.otherside.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * 1.71.0: a solid glowing render type for whole models (Mit). The game's own glowing type ({@code entityTranslucentEmissive})
 * writes no depth, so a model drawn with it shows its far side through its near one; this is the same shader (so shader packs
 * draw it with their unlit "eyes" program: it shines, with no shading or shadows) but cut out and writing depth like any solid
 * model.
 */
public final class GlowRenderTypes extends RenderType {

    private static final Function<ResourceLocation, RenderType> GLOWING = Util.memoize(texture -> create("otherside_glowing",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false)));

    /**
     * 1.72.0: the same model for shader packs. Iris draws the emissive shader with a pack's "eyes" program, which adds its colour
     * to what is behind (additive blending, as for spiders' eyes): Mit came out white and see-through. The beacon beam's shader
     * is drawn with the pack's "beaconbeam" program instead: unlit and glowing too (no shading, no shadows), but blended normally,
     * so she covers what is behind her. (The game's own beacon shader keeps every texel: it is only used under a pack.)
     */
    private static final Function<ResourceLocation, RenderType> GLOWING_PACK = Util.memoize(texture -> create("otherside_glowing_pack",
            DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1536, true, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false)));

    /**
     * The vertex colour a glowing model is drawn with under a shader pack: white, its alpha 254 (no pack shows the difference).
     * The Other Side pack reads it as "a softly glowing model" and does not burn it white like a beam.
     */
    public static final int PACK_MARK = 0xFEFFFFFF;

    private GlowRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
                            Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** A solid model that shines on its own (cut out where the texture is see-through). */
    public static RenderType glowing(ResourceLocation texture) {
        return com.marco.otherside.client.CinematicShader.irisShaders() ? GLOWING_PACK.apply(texture) : GLOWING.apply(texture); // (the Other Side pack's)
    }

    /** The vertex colour to draw a glowing model with ({@link #PACK_MARK} under a shader pack, else plain white). */
    public static int color() {
        return com.marco.otherside.client.CinematicShader.irisShaders() ? PACK_MARK : -1;
    }
}
