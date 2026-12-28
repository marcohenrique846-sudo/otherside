package com.marco.otherside.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** 1.98.0: shapes of light (for {@code RenderType.lightning()}): each seen from both sides, colours as 0xRRGGBB. */
final class Light {

    private Light() {
    }

    static void v(VertexConsumer out, Matrix4f m, float x, float y, float z, int c, float a) {
        out.addVertex(m, x, y, z).setColor(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (Mth.clamp(a, 0.0F, 1.0F) * 255.0F));
    }

    /** Four corners in order, each {x, y, z, alpha}. */
    static void quad(VertexConsumer out, Matrix4f m, int c, float[]... p) {
        for (int i = 0; i < 4; i++) {
            v(out, m, p[i][0], p[i][1], p[i][2], c, p[i][3]);
        }
        for (int i = 3; i >= 0; i--) {
            v(out, m, p[i][0], p[i][1], p[i][2], c, p[i][3]);
        }
    }

    /** A flat ring at height {@code y}, from {@code r0} (alpha a0) to {@code r1} (a1). */
    static void ring(VertexConsumer out, Matrix4f m, float y, float r0, float r1, int c, float a0, float a1) {
        int n = Mth.clamp((int) (Math.max(r0, r1) * 9.0F), 20, 72);
        for (int i = 0; i < n; i++) {
            float b = Mth.TWO_PI * i / n;
            float e = Mth.TWO_PI * (i + 1) / n;
            quad(out, m, c, new float[]{Mth.cos(b) * r0, y, Mth.sin(b) * r0, a0}, new float[]{Mth.cos(e) * r0, y, Mth.sin(e) * r0, a0},
                    new float[]{Mth.cos(e) * r1, y, Mth.sin(e) * r1, a1}, new float[]{Mth.cos(b) * r1, y, Mth.sin(b) * r1, a1});
        }
    }

    /** A wall round, from {@code r0} at {@code y0} to {@code r1} at {@code y1}. */
    static void wall(VertexConsumer out, Matrix4f m, float y0, float y1, float r0, float r1, int c, float a0, float a1) {
        int n = Mth.clamp((int) (Math.max(r0, r1) * 7.0F), 12, 60);
        for (int i = 0; i < n; i++) {
            float b = Mth.TWO_PI * i / n;
            float e = Mth.TWO_PI * (i + 1) / n;
            quad(out, m, c, new float[]{Mth.cos(b) * r0, y0, Mth.sin(b) * r0, a0}, new float[]{Mth.cos(e) * r0, y0, Mth.sin(e) * r0, a0},
                    new float[]{Mth.cos(e) * r1, y1, Mth.sin(e) * r1, a1}, new float[]{Mth.cos(b) * r1, y1, Mth.sin(b) * r1, a1});
        }
    }

    /** A flat kite pointing out at angle {@code a}: from {@code r0}, widest ({@code half}) at {@code r1}, to its point at {@code r2}. */
    static void kite(VertexConsumer out, Matrix4f m, float y, float a, float r0, float r1, float r2, float half, int c, float alpha) {
        float x = Mth.cos(a);
        float z = Mth.sin(a);
        quad(out, m, c, new float[]{x * r0, y, z * r0, alpha}, new float[]{x * r1 - z * half, y, z * r1 + x * half, alpha},
                new float[]{x * r2, y, z * r2, alpha}, new float[]{x * r1 + z * half, y, z * r1 - x * half, alpha});
    }
}
