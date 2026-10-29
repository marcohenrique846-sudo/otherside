package com.marco.otherside.client.cutscene;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

/**
 * The Ancestral Sword's title in its intro: a blade of light slashes across the screen, and the title appears cut in
 * two along it, its halves knocked apart and sliding back together while the cut glows and metal sparks fly off it.
 * The slash's sound is played by {@link CutsceneOverlay} when {@code ticks} starts.
 */
public final class SlashTitle {

    /** Ticks the slash takes to cross the title. */
    public static final float SWEEP = 4.0F;
    /** Ticks the halves take to slide back together after it. */
    private static final float REJOIN = 12.0F;
    private static final int SPARKS = 28;

    private SlashTitle() {
    }

    /**
     * Draws the title ({@code w} x {@code h}, centered on {@code cx}, {@code cy}) {@code ticks} after the slash began
     * (negative: not yet).
     */
    public static void draw(GuiGraphics g, ResourceLocation title, int texW, int texH, float cx, float cy, float w, float h,
                            float alpha, float ticks) {
        if (alpha <= 0.01F || ticks < 0.0F) {
            return;
        }
        float x0 = cx - w / 2.0F, x1 = cx + w / 2.0F, y0 = cy - h / 2.0F, y1 = cy + h / 2.0F;
        // the cut: a shallow diagonal, high on the left, low on the right
        float cutL = cy - h * 0.28F, cutR = cy + h * 0.22F;
        float sweep = Mth.clamp(ticks / SWEEP, 0.0F, 1.0F);
        float after = ticks - SWEEP;
        if (after >= 0.0F) {
            float apart = 1.0F - ease(Mth.clamp(after / REJOIN, 0.0F, 1.0F));
            if (apart > 0.001F) {
                // knocked apart along the cut, the top half back and up, the bottom half on and down
                float along = w * 0.045F * apart, off = h * 0.18F * apart;
                halves(g, title, x0, y0, x1, y1, cutL, cutR, along, off, alpha);
            } else {
                g.setColor(1.0F, 1.0F, 1.0F, alpha);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                g.blit(title, Math.round(x0), Math.round(y0), Math.round(w), Math.round(h), 0.0F, 0.0F, texW, texH, texW, texH);
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
        VertexConsumer vc = g.bufferSource().getBuffer(ElectricTitle.GLOW);
        Matrix4f m = g.pose().last().pose();
        // the slash: a white-hot edge with a fading trail, running a little past the title on both sides
        float sx0 = x0 - w * 0.1F, sy0 = Mth.lerp(-0.1F, cutL, cutR), sx1 = x1 + w * 0.1F, sy1 = Mth.lerp(1.1F, cutL, cutR);
        float fade = after < 0.0F ? 1.0F : Math.max(0.0F, 1.0F - after / 8.0F);
        if (fade > 0.0F) {
            float headX = Mth.lerp(sweep, sx0, sx1), headY = Mth.lerp(sweep, sy0, sy1);
            float tail = after < 0.0F ? Math.max(0.0F, sweep - 0.45F) : Math.min(1.0F, after / 8.0F);
            float tailX = Mth.lerp(tail, sx0, sx1), tailY = Mth.lerp(tail, sy0, sy1);
            float thick = Math.max(1.0F, h * 0.09F) * (after < 0.0F ? 1.0F : fade);
            ElectricTitle.line(vc, m, tailX, tailY, headX, headY, thick * 6.0F, ElectricTitle.argb(alpha * fade * 0.18F, 0x9FF6FF));
            ElectricTitle.line(vc, m, tailX, tailY, headX, headY, thick * 2.2F, ElectricTitle.argb(alpha * fade * 0.5F, 0xBFF8FF));
            ElectricTitle.line(vc, m, tailX, tailY, headX, headY, thick, ElectricTitle.argb(alpha * fade, 0xFFFFFF));
        }
        // the sparks it struck, flying off the cut and falling
        if (after >= 0.0F && after < 20.0F) {
            RandomSource random = RandomSource.create(1392L);
            float gravity = h * 0.035F;
            for (int i = 0; i < SPARKS; i++) {
                float k = random.nextFloat();
                float px = Mth.lerp(k, x0, x1), py = Mth.lerp(k, cutL, cutR);
                float angle = (float) (Math.PI * (1.0F + random.nextFloat()));
                float speed = h * (0.15F + random.nextFloat() * 0.35F);
                float life = 8.0F + random.nextFloat() * 12.0F;
                if (after > life) {
                    continue;
                }
                float vx = Mth.cos(angle) * speed * 0.6F + w * 0.012F, vy = Mth.sin(angle) * speed;
                float x = px + vx * after, y = py + vy * after + 0.5F * gravity * after * after;
                float tx = x - vx * 0.8F, ty = y - (vy + gravity * after) * 0.8F;
                float left = 1.0F - after / life;
                ElectricTitle.line(vc, m, tx, ty, x, y, Math.max(0.8F, h * 0.035F), ElectricTitle.argb(alpha * left, sparkColor(left)));
            }
        }
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** White-hot, then yellow, then orange as it cools. */
    static int sparkColor(float left) {
        if (left > 0.85F) {
            return 0xFFF6D8;
        }
        return left > 0.45F ? 0xFFD25A : 0xFF8A2A;
    }

    private static void halves(GuiGraphics g, ResourceLocation title, float x0, float y0, float x1, float y1, float cutL, float cutR,
                               float along, float off, float alpha) {
        g.flush();
        RenderSystem.setShaderTexture(0, title);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        Matrix4f m = g.pose().last().pose();
        float vL = (cutL - y0) / (y1 - y0), vR = (cutR - y0) / (y1 - y0);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        // wound like GuiGraphics.blit: top left, bottom left, bottom right, top right
        float dx = -along, dy = -off;
        b.addVertex(m, x0 + dx, y0 + dy, 0.0F).setUv(0.0F, 0.0F);
        b.addVertex(m, x0 + dx, cutL + dy, 0.0F).setUv(0.0F, vL);
        b.addVertex(m, x1 + dx, cutR + dy, 0.0F).setUv(1.0F, vR);
        b.addVertex(m, x1 + dx, y0 + dy, 0.0F).setUv(1.0F, 0.0F);
        dx = along;
        dy = off;
        b.addVertex(m, x0 + dx, cutL + dy, 0.0F).setUv(0.0F, vL);
        b.addVertex(m, x0 + dx, y1 + dy, 0.0F).setUv(0.0F, 1.0F);
        b.addVertex(m, x1 + dx, y1 + dy, 0.0F).setUv(1.0F, 1.0F);
        b.addVertex(m, x1 + dx, cutR + dy, 0.0F).setUv(1.0F, vR);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static float ease(float x) {
        float p = 1.0F - x;
        return 1.0F - p * p * p;
    }
}
