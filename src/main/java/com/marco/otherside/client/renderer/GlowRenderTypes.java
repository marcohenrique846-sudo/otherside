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

    private GlowRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
                            Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** A solid model that shines on its own (cut out where the texture is see-through). */
    public static RenderType glowing(ResourceLocation texture) {
        return GLOWING.apply(texture);
    }
}
