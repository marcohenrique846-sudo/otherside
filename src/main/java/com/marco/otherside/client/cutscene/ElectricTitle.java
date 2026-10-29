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
 * The Agent B-75's title with its effects: cracks spreading out from the letters as if they had slammed into the
 * screen, and electric tentacles (wavy branching arcs of lightning) crawling out of it. The lightning flashes with
 * the beat of its theme ({@code beat}, 0..1): reaching further, brighter, and changing shape on every hit.
 * Used by the intro cutscene (big) and by its health bar (small, above the bar).
 */
public final class ElectricTitle {

    /** Lightning: adds light (the GUI shader, additive blend, no depth writes). */
    private static final RenderType GLOW = Glow.TYPE;
    private static final int ELECTRIC = 0x7FD8FF;
    private static final int CORE = 0xE8FBFF;
    private static final int CRACKS = 9;
    private static final int TENTACLES = 10;

    private ElectricTitle() {
    }

    /**
     * Draws the title ({@code w} x {@code h}, centered on {@code cx}, {@code cy}) with its cracks ({@code cracks}: how
     * far they have spread, 0..1) and lightning. {@code time} is in ticks.
     */
    public static void draw(GuiGraphics g, ResourceLocation title, int texW, int texH, float cx, float cy, float w, float h,
                            float alpha, float time, float beat, float cracks) {
        if (alpha <= 0.01F) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // the lightning reshapes on every hit, and twitches a little between them
        int shape = (int) (time / 2.0F) + Math.round(beat * 3.0F) * 7919;
        if (cracks > 0.0F) {
            drawCracks(g, cx, cy, w, h, alpha, cracks, beat);
        }
        drawTentacles(g, cx, cy, w, h, alpha, time, beat, shape);
        g.flush();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(title, Math.round(cx - w / 2.0F), Math.round(cy - h / 2.0F), Math.round(w), Math.round(h), 0.0F, 0.0F, texW, texH, texW, texH);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        // a few thin arcs crawling over the letters on the strong hits
        if (beat > 0.35F) {
            drawCrawlers(g, cx, cy, w, h, alpha * (beat - 0.35F) / 0.65F, shape);
        }
        g.flush();
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------
    // Cracks: dark jagged lines with a lit edge, fixed in shape, spreading outward
    // ------------------------------------------------------------------

    private static void drawCracks(GuiGraphics g, float cx, float cy, float w, float h, float alpha, float grow, float beat) {
        RandomSource random = RandomSource.create(75L);
        VertexConsumer dark = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f m = g.pose().last().pose();
        float width = Math.max(1.0F, h * 0.035F);
        for (int i = 0; i < CRACKS; i++) {
            // from the rim of the letters, pointing out
            float a = (float) (Math.PI * 2.0D * i / CRACKS) + (random.nextFloat() - 0.5F) * 0.5F;
            float x = cx + Mth.cos(a) * w * 0.48F;
            float y = cy + Mth.sin(a) * h * 0.42F;
            float dir = a + (random.nextFloat() - 0.5F) * 0.6F;
            float length = h * (0.9F + random.nextFloat() * 0.9F);
            crack(dark, m, random, x, y, dir, length * grow, width, alpha, 2);
        }
        g.flush();
        // light leaking out of them on the beat
        if (beat > 0.05F) {
            RandomSource again = RandomSource.create(75L);
            VertexConsumer glow = g.bufferSource().getBuffer(GLOW);
            for (int i = 0; i < CRACKS; i++) {
                float a = (float) (Math.PI * 2.0D * i / CRACKS) + (again.nextFloat() - 0.5F) * 0.5F;
                float x = cx + Mth.cos(a) * w * 0.48F;
                float y = cy + Mth.sin(a) * h * 0.42F;
                float dir = a + (again.nextFloat() - 0.5F) * 0.6F;
                float length = h * (0.9F + again.nextFloat() * 0.9F);
                crackGlow(glow, m, again, x, y, dir, length * grow, width * 2.5F, alpha * beat * 0.5F, 2);
            }
            g.flush();
        }
    }

    private static void crack(VertexConsumer vc, Matrix4f m, RandomSource random, float x, float y, float dir, float length,
                              float width, float alpha, int depth) {
        float step = Math.max(2.0F, length / 6.0F);
        float done = 0.0F;
        while (done < length) {
            float d = Math.min(step * (0.6F + random.nextFloat() * 0.8F), length - done);
            dir += (random.nextFloat() - 0.5F) * 0.9F;
            float nx = x + Mth.cos(dir) * d, ny = y + Mth.sin(dir) * d;
            float taper = 1.0F - done / Math.max(1.0F, length) * 0.7F;
            // like cracked glass: a dark gap, a bright edge down its middle
            line(vc, m, x, y, nx, ny, width * taper * 1.8F, argb(alpha * 0.7F, 0x06060A));
            line(vc, m, x, y, nx, ny, Math.max(0.6F, width * taper * 0.55F), argb(alpha * 0.85F, 0xE6F2FF));
            if (depth > 0 && random.nextFloat() < 0.3F) {
                crack(vc, m, random, nx, ny, dir + (random.nextBoolean() ? 0.8F : -0.8F), (length - done) * 0.45F, width * 0.6F, alpha, depth - 1);
            }
            x = nx;
            y = ny;
            done += d;
        }
    }

    /** The same walk as {@link #crack} (same random draws), drawing light instead. */
    private static void crackGlow(VertexConsumer vc, Matrix4f m, RandomSource random, float x, float y, float dir, float length,
                                  float width, float alpha, int depth) {
        float step = Math.max(2.0F, length / 6.0F);
        float done = 0.0F;
        while (done < length) {
            float d = Math.min(step * (0.6F + random.nextFloat() * 0.8F), length - done);
            dir += (random.nextFloat() - 0.5F) * 0.9F;
            float nx = x + Mth.cos(dir) * d, ny = y + Mth.sin(dir) * d;
            float taper = 1.0F - done / Math.max(1.0F, length) * 0.7F;
            line(vc, m, x, y, nx, ny, width * taper, argb(alpha, ELECTRIC));
            if (depth > 0 && random.nextFloat() < 0.3F) {
                crackGlow(vc, m, random, nx, ny, dir + (random.nextBoolean() ? 0.8F : -0.8F), (length - done) * 0.45F, width * 0.6F, alpha, depth - 1);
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
                                      int shape) {
        VertexConsumer vc = g.bufferSource().getBuffer(GLOW);
        Matrix4f m = g.pose().last().pose();
        RandomSource fixed = RandomSource.create(1075L);
        RandomSource jitter = RandomSource.create(shape * 31L + 7L);
        float light = alpha * (0.3F + 0.7F * beat);
        for (int i = 0; i < TENTACLES; i++) {
            // anchored along the top and bottom edges and out of both ends
            float along = fixed.nextFloat();
            boolean top = i % 2 == 0;
            float ax, ay, dir;
            if (i < 2) {
                ax = cx + (i == 0 ? -0.5F : 0.5F) * w;
                ay = cy + (fixed.nextFloat() - 0.5F) * h * 0.4F;
                dir = i == 0 ? (float) Math.PI : 0.0F;
            } else {
                ax = cx + (along - 0.5F) * w * 0.9F;
                ay = cy + (top ? -0.38F : 0.38F) * h;
                dir = (top ? -1.0F : 1.0F) * (float) Math.PI / 2.0F + (along - 0.5F) * 1.2F;
            }
            float reach = h * (0.6F + fixed.nextFloat() * 0.7F) * (0.55F + 0.45F * beat);
            float phase = fixed.nextFloat() * 6.28F;
            float speed = 0.12F + fixed.nextFloat() * 0.1F;
            tentacle(vc, m, jitter, ax, ay, dir, reach, h, time * speed + phase, light, 1);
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
            if (forks > 0 && s > 3 && s < segments - 2 && jitter.nextFloat() < 0.18F) {
                tentacle(vc, m, jitter, qx, qy, dir + (jitter.nextBoolean() ? 0.9F : -0.9F), reach * (1.0F - k) * 0.6F, h * 0.6F,
                        wave * 1.7F, light * 0.7F, forks - 1);
            }
            px = qx;
            py = qy;
        }
    }

    /** Short jagged arcs over the letters. */
    private static void drawCrawlers(GuiGraphics g, float cx, float cy, float w, float h, float alpha, int shape) {
        VertexConsumer vc = g.bufferSource().getBuffer(GLOW);
        Matrix4f m = g.pose().last().pose();
        RandomSource random = RandomSource.create(shape * 131L);
        for (int i = 0; i < 3; i++) {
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

    private static void line(VertexConsumer vc, Matrix4f m, float x1, float y1, float x2, float y2, float width, int color) {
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

    private static int argb(float alpha, int rgb) {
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
