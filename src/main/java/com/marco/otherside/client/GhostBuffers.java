package com.marco.otherside.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Draws whatever is rendered through it as a ghost: every textured layer is switched to the translucent entity render
 * type with the same texture, and every vertex is tinted cyan and made see-through. Used for every mob in the Spirit
 * Dimension. Enchanted things lose their shine there.
 */
public final class GhostBuffers implements MultiBufferSource {

    /** Requested render type -> its translucent twin (null: no texture, drawn as requested). */
    private static final Map<RenderType, RenderType> TRANSLUCENT = new HashMap<>();
    /** The shine of enchanted items and armour: not drawn on ghosts. */
    private static final RenderType NO_SHINE = RenderType.entityTranslucent(ItemRenderer.ENCHANTED_GLINT_ENTITY);

    private MultiBufferSource delegate;

    /** Points this (reused) source at the frame's real buffers. */
    public GhostBuffers wrap(MultiBufferSource delegate) {
        this.delegate = delegate;
        return this;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        RenderType ghost = TRANSLUCENT.computeIfAbsent(type, GhostBuffers::translucent);
        if (ghost == NO_SHINE) {
            // the shine is drawn together with the item, vertex by vertex: two see-through buffers filled at once
            // would end each other ("Not building!")
            return NOTHING;
        }
        return new Tint(this.delegate.getBuffer(ghost != null ? ghost : type));
    }

    private static RenderType translucent(RenderType type) {
        if (type instanceof RenderType.CompositeRenderType composite) {
            Optional<ResourceLocation> texture = ((RenderStateShard.EmptyTextureStateShard) composite.state.textureState).cutoutTexture();
            if (texture.isPresent() && (texture.get().equals(ItemRenderer.ENCHANTED_GLINT_ENTITY) || texture.get().equals(ItemRenderer.ENCHANTED_GLINT_ITEM))) {
                return NO_SHINE;
            }
            if (texture.isPresent()) {
                return RenderType.entityTranslucent(texture.get());
            }
        }
        return null;
    }

    /** Takes vertices and draws nothing. */
    private static final VertexConsumer NOTHING = new VertexConsumer() {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    };

    /** Passes every vertex on, its colour turned cyan (the shading kept) and half see-through. */
    private record Tint(VertexConsumer out) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            int light = (red * 3 + green * 6 + blue) / 10;
            this.out.setColor(light * 60 / 255 + 20, Math.min(255, light * 150 / 255 + 105), Math.min(255, light * 150 / 255 + 110), alpha * 120 / 255);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.out.setNormal(x, y, z);
            return this;
        }
    }
}
