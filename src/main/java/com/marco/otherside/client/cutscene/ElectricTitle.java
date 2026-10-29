package com.marco.otherside.client.cutscene;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

/**
 * The Agent B-75's title with its effects: electric tentacles (wavy branching arcs of lightning) crawling out of the
 * letters, arcs running over them, long bolts striking out on the strong hits and a halo of light behind it. The
 * lightning flashes with the beat of its theme ({@code beat}, 0..1): reaching further, brighter, and changing shape on
 * every hit. Used by the intro cutscene (big) and by its health bar (small, above the bar).
 */
public final class ElectricTitle {

    /** Lightning: adds light (the GUI shader, additive blend, no depth writes). */
    static final RenderType GLOW = Glow.TYPE;
    private static final int ELECTRIC = 0x7FD8FF;
    private static final int CORE = 0xE8FBFF;
    private static final int TENTACLES = 18;

    private ElectricTitle() {
    }

    /**
     * Draws the title ({@code w} x {@code h}, centered on {@code cx}, {@code cy}) with its lightning ({@code surge}: how
     * far it has spread out yet, 0..1). {@code time} is in ticks.
     */
    public static void draw(GuiGraphics g, ResourceLocation title, int texW, int texH, float cx, float cy, float w, float h,
                            float alpha, float time, float beat, float surge) {
        if (alpha <= 0.01F) {
            return;
        }
        // the lightning reshapes on every hit, and twitches a little between them
        int shape = (int) (time / 2.0F) + Math.round(beat * 3.0F) * 7919;
        drawHalo(g, cx, cy, w, h, alpha * (0.35F + 0.65F * beat) * surge);
        drawTentacles(g, cx, cy, w, h, alpha, time, beat, shape, surge);
        if (beat > 0.55F && surge > 0.5F) {
            drawBolts(g, cx, cy, w, h, alpha * (beat - 0.55F) / 0.45F, shape);
        }
        g.flush();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        // after the flushes (each switches blending off again), or the title's soft edges come out solid
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(title, Math.round(cx - w / 2.0F), Math.round(cy - h / 2.0F), Math.round(w), Math.round(h), 0.0F, 0.0F, texW, texH, texW, texH);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        // arcs crawling over the letters: always a few, more on the hits
        drawCrawlers(g, cx, cy, w, h, alpha * (0.35F + 0.65F * beat), shape, 2 + Math.round(beat * 4.0F));
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------
    // Halo: soft light behind the letters, swelling on the beat
    // ------------------------------------------------------------------

    private static void drawHalo(GuiGraphics g, float cx, float cy, float w, float h, float light) {
        if (light <= 0.01F) {
            return;
        }
        VertexConsumer vc = g.bufferSource().getBuffer(GLOW);
        Matrix4f m = g.pose().last().pose();
        for (int i = 1; i <= 5; i++) {
            float k = i / 5.0F;
            float hw = w * (0.42F + 0.14F * k), hh = h * (0.3F + 0.55F * k);
            int color = argb(light * 0.07F, ELECTRIC);
            vc.addVertex(m, cx - hw, cy - hh, 0.0F).setColor(color);
            vc.addVertex(m, cx - hw, cy + hh, 0.0F).setColor(color);
            vc.addVertex(m, cx + hw, cy + hh, 0.0F).setColor(color);
            vc.addVertex(m, cx + hw, cy - hh, 0.0F).setColor(color);
        }
        g.flush();
    }

    // ------------------------------------------------------------------
    // Bolts: long jagged strikes shooting out on the strong hits
    // ------------------------------------------------------------------

    private static void drawBolts(GuiGraphics g, float cx, float cy, float w, float h, float alpha, int shape) {
        VertexConsumer vc = g.bufferSource().getBuffer(GLOW);
        Matrix4f m = g.pose().last().pose();
        RandomSource random = RandomSource.create(shape * 977L + 13L);
        int bolts = 3 + random.nextInt(3);
        for (int i = 0; i < bolts; i++) {
            float a = random.nextFloat() * (float) Math.PI * 2.0F;
            float x = cx + Mth.cos(a) * w * 0.45F;
            float y = cy + Mth.sin(a) * h * 0.4F;
            float length = h * (1.6F + random.nextFloat() * 1.8F);
            bolt(vc, m, random, x, y, a, length, Math.max(1.0F, h * 0.07F), alpha, 2);
        }
        g.flush();
    }

    private static void bolt(VertexConsumer vc, Matrix4f m, RandomSource random, float x, float y, float dir, float length,
                             float width, float alpha, int depth) {
        float step = Math.max(2.0F, length / 7.0F);
        float done = 0.0F;
        while (done < length) {
            float d = Math.min(step * (0.5F + random.nextFloat()), length - done);
            float turn = dir + (random.nextFloat() - 0.5F) * 1.4F;
            float nx = x + Mth.cos(turn) * d, ny = y + Mth.sin(turn) * d;
            float fade = 1.0F - done / length * 0.8F;
            line(vc, m, x, y, nx, ny, width * 3.0F * fade, argb(alpha * 0.25F * fade, ELECTRIC));
            line(vc, m, x, y, nx, ny, width * fade, argb(alpha * fade, CORE));
            if (depth > 0 && random.nextFloat() < 0.35F) {
                bolt(vc, m, random, nx, ny, dir + (random.nextBoolean() ? 0.7F : -0.7F), (length - done) * 0.5F, width * 0.6F, alpha * 0.8F, depth - 1);
            }
            x = nx;
            y = ny;
            done += d;
        }
    }

    // ------------------------------------------------------------------
    // Electric tentacles: wavy arcs reaching out of the letters, forking, flickering with the beat
    // ------------------------------------------------------------------

    private static void drawTentacles(GuiGraphics g, float cx, float cy, float w, float h, float alpha, float time, float beat,
                                      int shape, float surge) {
        VertexConsumer vc = g.bufferSource().getBuffer(GLOW);
        Matrix4f m = g.pose().last().pose();
        RandomSource fixed = RandomSource.create(1075L);
        RandomSource jitter = RandomSource.create(shape * 31L + 7L);
        float light = alpha * (0.4F + 0.6F * beat);
        for (int i = 0; i < TENTACLES; i++) {
            // anchored along the top and bottom edges and out of both ends
            float along = fixed.nextFloat();
            boolean top = i % 2 == 0;
            float ax, ay, dir;
            if (i < 4) {
                ax = cx + (i % 2 == 0 ? -0.5F : 0.5F) * w;
                ay = cy + (fixed.nextFloat() - 0.5F) * h * 0.4F;
                dir = (i % 2 == 0 ? (float) Math.PI : 0.0F) + (i < 2 ? -0.35F : 0.35F);
            } else {
                ax = cx + (along - 0.5F) * w * 0.9F;
                ay = cy + (top ? -0.38F : 0.38F) * h;
                dir = (top ? -1.0F : 1.0F) * (float) Math.PI / 2.0F + (along - 0.5F) * 1.2F;
            }
            float reach = h * (0.7F + fixed.nextFloat() * 0.9F) * (0.6F + 0.5F * beat) * surge;
            float phase = fixed.nextFloat() * 6.28F;
            float speed = 0.12F + fixed.nextFloat() * 0.1F;
            tentacle(vc, m, jitter, ax, ay, dir, reach, h, time * speed + phase, light, 2);
        }
        g.flush();
    }

    private static void tentacle(VertexConsumer vc, Matrix4f m, RandomSource jitter, float x, float y, float dir, float reach,
                                 float h, float wave, float light, int forks) {
        int segments = 12;
        float px = x, py = y;
        float nx = -Mth.sin(dir), ny = Mth.cos(dir);
        for (int s = 1; s <= segments; s++) {
            float k = s / (float) segments;
            float bend = Mth.sin(wave + k * 4.5F) * reach * 0.28F * k;
            float shake = (jitter.nextFloat() - 0.5F) * h * 0.06F;
            float qx = x + Mth.cos(dir) * reach * k + nx * (bend + shake);
            float qy = y + Mth.sin(dir) * reach * k + ny * (bend + shake);
            float fade = 1.0F - k * 0.75F;
            float thick = Math.max(0.6F, h * 0.05F * (1.0F - k * 0.6F));
            line(vc, m, px, py, qx, qy, thick * 3.5F, argb(light * 0.18F * fade, ELECTRIC));
            line(vc, m, px, py, qx, qy, thick * 1.6F, argb(light * 0.45F * fade, ELECTRIC));
            line(vc, m, px, py, qx, qy, thick * 0.6F, argb(light * 0.9F * fade, CORE));
            if (forks > 0 && s > 3 && s < segments - 2 && jitter.nextFloat() < 0.24F) {
                tentacle(vc, m, jitter, qx, qy, dir + (jitter.nextBoolean() ? 0.9F : -0.9F), reach * (1.0F - k) * 0.6F, h * 0.6F,
                        wave * 1.7F, light * 0.7F, forks - 1);
            }
            px = qx;
            py = qy;
        }
    }

    /** Short jagged arcs over the letters. */
    private static void drawCrawlers(GuiGraphics g, float cx, float cy, float w, float h, float alpha, int shape, int count) {
        VertexConsumer vc = g.bufferSource().getBuffer(GLOW);
        Matrix4f m = g.pose().last().pose();
        RandomSource random = RandomSource.create(shape * 131L);
        for (int i = 0; i < count; i++) {
            float x = cx + (random.nextFloat() - 0.5F) * w * 0.85F;
            float y = cy + (random.nextFloat() - 0.5F) * h * 0.5F;
            for (int s = 0; s < 6; s++) {
                float nx = x + (random.nextFloat() - 0.2F) * h * 0.25F;
                float ny = y + (random.nextFloat() - 0.5F) * h * 0.25F;
                line(vc, m, x, y, nx, ny, Math.max(1.0F, h * 0.06F), argb(alpha * 0.4F, ELECTRIC));
                line(vc, m, x, y, nx, ny, Math.max(0.5F, h * 0.02F), argb(alpha, CORE));
                x = nx;
                y = ny;
            }
        }
    }

    // ------------------------------------------------------------------

    static void line(VertexConsumer vc, Matrix4f m, float x1, float y1, float x2, float y2, float width, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-3F || (color >>> 24) == 0) {
            return;
        }
        float ox = -dy / len * width * 0.5F, oy = dx / len * width * 0.5F;
        // wound like GuiGraphics.fill, so the GUI's back-face culling keeps it
        vc.addVertex(m, x1 - ox, y1 - oy, 0.0F).setColor(color);
        vc.addVertex(m, x1 + ox, y1 + oy, 0.0F).setColor(color);
        vc.addVertex(m, x2 + ox, y2 + oy, 0.0F).setColor(color);
        vc.addVertex(m, x2 - ox, y2 - oy, 0.0F).setColor(color);
    }

    static int argb(float alpha, int rgb) {
        return (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | rgb;
    }

    /** Holder for the additive GUI render type (RenderType's states are only reachable from a subclass). */
    private static final class Glow extends RenderType {
        static final RenderType TYPE = create("otherside_gui_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_GUI_SHADER)
                        .setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private Glow(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
