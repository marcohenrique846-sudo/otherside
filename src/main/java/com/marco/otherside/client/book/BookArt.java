package com.marco.otherside.client.book;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * The Adventure Book's pieces ({@code tools/book_199_assets.py}) and drawings ({@code tools/book_199_sketches.py}): one
 * texel to one pixel of the menu. The cover and the page are nine-slices drawn for the left half, mirrored for the right.
 */
final class BookArt {

    static final int CORNER = 40;
    static final int MIDDLE = 64;
    private static final int SIDE = CORNER * 2 + MIDDLE;
    static final int SPINE = 14;
    static final int RIBBON_H = 19;
    /** The drawings: small ones for the plates, large ones for the pages, three of each (the line trembles from one to the next). */
    static final int SMALL = 40;
    static final int LARGE = 96;
    static final int FRAMES = 3;

    private static final ResourceLocation COVER = gui("cover");
    private static final ResourceLocation PAGE = gui("page");
    private static final ResourceLocation SPINE_TEX = gui("spine");
    static final ResourceLocation CLOSED = gui("closed");
    private static final ResourceLocation RIBBON = gui("ribbon");
    private static final ResourceLocation STONE = gui("stone");
    private static final ResourceLocation MARKS = gui("marks");

    private static final Map<ResourceLocation, ResourceLocation> SKETCHES = new HashMap<>();
    private static final ResourceLocation NONE = gui("none");

    private BookArt() {
    }

    private static ResourceLocation gui(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/book/" + name + ".png");
    }

    /** A piece of {@code texture} ({@code u}, {@code v} from 0 to 1; {@code u0} past {@code u1}: mirrored). */
    static void quad(GuiGraphics g, ResourceLocation texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int argb) {
        g.flush();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x0, y0, 0.0F).setUv(u0, v0).setColor(argb);
        b.addVertex(m, x0, y1, 0.0F).setUv(u0, v1).setColor(argb);
        b.addVertex(m, x1, y1, 0.0F).setUv(u1, v1).setColor(argb);
        b.addVertex(m, x1, y0, 0.0F).setUv(u1, v0).setColor(argb);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    /** One of the two halves at any size: the corners as they are, the middle repeated. */
    private static void half(GuiGraphics g, ResourceLocation texture, float x, float y, int w, int h, boolean right) {
        g.flush();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int py = 0; py < h; ) {
            int[] row = piece(py, h);
            for (int px = 0; px < w; ) {
                int[] col = piece(px, w);
                float x0 = right ? x + w - px : x + px;
                float x1 = right ? x0 - col[1] : x0 + col[1];
                float u0 = col[0] / (float) SIDE;
                float u1 = (col[0] + col[1]) / (float) SIDE;
                float left = Math.min(x0, x1);
                float far = Math.max(x0, x1);
                float ul = right ? u1 : u0;
                float ur = right ? u0 : u1;
                float v0 = row[0] / (float) SIDE;
                float v1 = (row[0] + row[1]) / (float) SIDE;
                b.addVertex(m, left, y + py, 0.0F).setUv(ul, v0).setColor(-1);
                b.addVertex(m, left, y + py + row[1], 0.0F).setUv(ul, v1).setColor(-1);
                b.addVertex(m, far, y + py + row[1], 0.0F).setUv(ur, v1).setColor(-1);
                b.addVertex(m, far, y + py, 0.0F).setUv(ur, v0).setColor(-1);
                px += col[1];
            }
            py += row[1];
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    /** Which texels go at {@code at} of {@code size}: where they begin in the texture, and how many. */
    private static int[] piece(int at, int size) {
        if (at < CORNER) {
            return new int[]{at, Math.min(CORNER - at, size - at)};
        }
        if (at >= size - CORNER) {
            return new int[]{CORNER + MIDDLE + (at - (size - CORNER)), size - at};
        }
        int in = (at - CORNER) % MIDDLE;
        return new int[]{CORNER + in, Math.min(MIDDLE - in, size - CORNER - at)};
    }

    static void cover(GuiGraphics g, float x, float y, int w, int h, boolean right) {
        half(g, COVER, x, y, w, h, right);
    }

    static void page(GuiGraphics g, float x, float y, int w, int h, boolean right) {
        half(g, PAGE, x, y, w, h, right);
    }

    static void spine(GuiGraphics g, float cx, float y, int h) {
        float x = cx - SPINE / 2.0F;
        quad(g, SPINE_TEX, x, y, x + SPINE, y + CORNER, 0, 0, 1, CORNER / (float) SIDE, -1);
        quad(g, SPINE_TEX, x, y + CORNER, x + SPINE, y + h - CORNER, 0, CORNER / (float) SIDE, 1, (CORNER + MIDDLE) / (float) SIDE, -1);
        quad(g, SPINE_TEX, x, y + h - CORNER, x + SPINE, y + h, 0, (CORNER + MIDDLE) / (float) SIDE, 1, 1, -1);
    }

    /** A ribbon {@code w} long whose root is at {@code x}, going out to the left (or the right, mirrored). */
    static void ribbon(GuiGraphics g, float x, float y, float w, boolean right, boolean open) {
        float v0 = open ? 0.5F : 0.0F;
        float v1 = v0 + 0.5F;
        float dir = right ? 1.0F : -1.0F;
        float end = x + dir * w;
        strip(g, end, end - dir * 10.0F, y, 0.0F, 10.0F / 34.0F, v0, v1);
        float from = end - dir * 10.0F;
        float left = w - 18.0F;
        while (left > 0.0F) {
            float n = Math.min(16.0F, left);
            strip(g, from, from - dir * n, y, 10.0F / 34.0F, (10.0F + n) / 34.0F, v0, v1);
            from -= dir * n;
            left -= n;
        }
        strip(g, from, from - dir * 8.0F, y, 26.0F / 34.0F, 1.0F, v0, v1);
    }

    private static void strip(GuiGraphics g, float a, float b, float y, float ua, float ub, float v0, float v1) {
        if (a <= b) {
            quad(g, RIBBON, a, y, b, y + RIBBON_H, ua, v0, ub, v1, -1);
        } else {
            quad(g, RIBBON, b, y, a, y + RIBBON_H, ub, v0, ua, v1, -1);
        }
    }

    /** A plate of stone: resting (0), lit (1) or off (2). */
    static void stone(GuiGraphics g, float x, float y, float w, float h, int row, int argb) {
        float[] xs = {0, 6, w - 6, w};
        float[] ys = {0, 6, h - 6, h};
        float[] t = {0, 6, 26, 32};
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 3; i++) {
                float at = xs[i];
                while (at < xs[i + 1] - 0.01F) {
                    float n = Math.min(xs[i + 1] - at, t[i + 1] - t[i]);
                    quad(g, STONE, x + at, y + ys[j], x + at + n, y + ys[j + 1], t[i] / 32.0F, (row * 32 + t[j]) / 96.0F,
                            (t[i] + n) / 32.0F, (row * 32 + t[j + 1]) / 96.0F, argb);
                    at += n;
                }
            }
        }
    }

    /** A box to tick, and its tick drawn as far as {@code done} (0 to 1). */
    static void box(GuiGraphics g, float x, float y, float done) {
        quad(g, MARKS, x, y, x + 15, y + 15, 0, 0, 15 / 105.0F, 1, -1);
        int step = Math.min(6, (int) Math.ceil(done * 6.0F));
        if (step > 0) {
            quad(g, MARKS, x, y, x + 15, y + 15, step * 15 / 105.0F, 0, (step + 1) * 15 / 105.0F, 1, -1);
        }
    }

    /** The drawings of a creature (its three trembling lines side by side, the small ones under the large), or null if none was made. */
    static ResourceLocation drawing(ResourceLocation creature) {
        ResourceLocation at = SKETCHES.computeIfAbsent(creature, id -> {
            ResourceLocation path = gui("sketch/" + id.getNamespace() + "/" + id.getPath());
            return Minecraft.getInstance().getResourceManager().getResource(path).isPresent() ? path : NONE;
        });
        return at == NONE ? null : at;
    }

    /**
     * The drawing of {@code creature}, its middle at ({@code cx}, {@code cy}), as far as {@code done} (0 to 1): it is
     * drawn from its upper left corner on, as a hand would. False if there is none.
     */
    static boolean sketch(GuiGraphics g, ResourceLocation creature, float cx, float cy, boolean large, float scale, float done, float time) {
        ResourceLocation texture = drawing(creature);
        if (texture == null) {
            return false;
        }
        int size = large ? LARGE : SMALL;
        int frame = Math.floorMod((int) (time * 5.0F) + creature.hashCode(), FRAMES);
        float w = LARGE * FRAMES;
        float h = LARGE + SMALL;
        float u = frame * size / w;
        float v = large ? 0.0F : LARGE / h;
        float x0 = cx - size * scale / 2.0F;
        float y0 = cy - size * scale / 2.0F;
        if (done >= 1.0F) {
            quad(g, texture, x0, y0, x0 + size * scale, y0 + size * scale, u, v, u + size / w, v + size / h, -1);
            return true;
        }
        int n = 8;
        float step = size / (float) n;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float k = Math.clamp(done * 2.0F - (i + j) / (2.0F * n - 2.0F), 0.0F, 1.0F);
                if (k > 0.02F) {
                    quad(g, texture, x0 + i * step * scale, y0 + j * step * scale, x0 + (i + 1) * step * scale, y0 + (j + 1) * step * scale,
                            u + i * step / w, v + j * step / h, u + (i + 1) * step / w, v + (j + 1) * step / h, (int) (k * 255.0F) << 24 | 0xFFFFFF);
                }
            }
        }
        return true;
    }
}
