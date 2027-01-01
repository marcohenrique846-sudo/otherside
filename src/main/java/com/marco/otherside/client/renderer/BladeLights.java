package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.client.model.AncientBladeModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 1.104.0: the light about the Ancient Blade (and, less of it, the pet one), after the user's sheet: two ribbons that wind up the
 * crystal, pale blue on one side of it and gold on the other, flames of the same two colours licking up from the guard, motes that
 * rise along them, a soft halo, and the small ghosts of swords that go round it. All are drawn from the time alone, in the mesh's
 * own space (pixels, y up, the point at -24), so they go wherever the blade goes; no particles.
 */
public final class BladeLights {

    public static final ResourceLocation TEXTURE = tex("ancient_blade");
    public static final ResourceLocation TEXTURE_ENRAGED = tex("ancient_blade_enraged");
    public static final ResourceLocation GLOW = tex("ancient_blade_glow");
    public static final ResourceLocation GLOW_ENRAGED = tex("ancient_blade_glow_enraged");
    private static final ResourceLocation GHOST = tex("ancient_blade_ghost");
    private static final ResourceLocation HALO = tex("ancient_blade_halo");

    private static final int CYAN = 0x4FD8FF;
    private static final int GOLD = 0xFFA63C;
    private static final int PALE = 0xFFF6E0;
    private static final int RED = 0xFF4A22;

    /** The open sky's light and a little of a flame's: a whole flame's would turn the blue of the crystal to cream under a shader pack. */
    private static final int COOL = LightTexture.pack(10, 15);
    private static final int ICE = 0xFFDCEEFF;

    private BladeLights() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + name + ".png");
    }

    /** The crystal, which light goes through, and what shines on the whole sword. The pose stack is at the blade's part. */
    public static void glass(PoseStack pose, MultiBufferSource buffer, boolean enraged, float roll, float shine, int overlay) {
        ResourceLocation texture = enraged ? TEXTURE_ENRAGED : TEXTURE;
        RenderType type = GlowRenderTypes.inScreen() ? RenderType.entityTranslucent(texture) : RenderType.entityTranslucentCull(texture);
        AncientBladeModel.drawMesh(pose, buffer.getBuffer(type), true, roll, GlowRenderTypes.inScreen() ? LightTexture.FULL_BRIGHT : COOL, overlay, enraged ? -1 : ICE);
        if (CinematicShader.irisShadowPass()) {
            return;
        }
        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(enraged ? GLOW_ENRAGED : GLOW));
        AncientBladeModel.drawMesh(pose, glow, false, roll, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, grey(shine));
        AncientBladeModel.drawMesh(pose, glow, true, roll, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, grey(0.35F + shine * 0.8F));
    }

    private static int grey(float k) {
        return tint(0xFFFFFF, k);
    }

    /** (What is added to the picture is dimmed by its colour, not its alpha.) */
    private static int tint(int rgb, float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return FastColor.ARGB32.color(255, (int) ((rgb >> 16 & 255) * k), (int) ((rgb >> 8 & 255) * k), (int) ((rgb & 255) * k));
    }

    private static int mix(int a, int b, float k) {
        return FastColor.ARGB32.lerp(Mth.clamp(k, 0.0F, 1.0F), a | 0xFF000000, b | 0xFF000000) & 0xFFFFFF;
    }

    /**
     * Everything about it. The pose stack is at the blade's part (not rolled: the lights do not turn with it).
     *
     * @param power  0 asleep .. 1 striking
     * @param ghosts how many small swords go round it
     */
    public static void around(PoseStack pose, MultiBufferSource buffer, float time, float power, boolean enraged, int ghosts) {
        if (power <= 0.02F || CinematicShader.irisShadowPass()) {
            return;
        }
        pose.pushPose();
        AncientBladeModel.toMesh(pose, 0.0F);
        Matrix4f m = new Matrix4f(pose.last().pose());
        float there = Mth.clamp(power * 5.0F, 0.0F, 1.0F);
        int cold = enraged ? GOLD : CYAN;
        int warm = enraged ? RED : GOLD;

        // the halo: cold by the shoulders, warm toward the point
        VertexConsumer soft = buffer.getBuffer(RenderType.eyes(HALO));
        float breath = 0.9F + 0.1F * Mth.sin(time * 0.11F);
        halo(soft, m, 9.0F, -14.0F, 9.5F, tint(cold, (0.16F + 0.2F * power) * there * breath));
        halo(soft, m, -3.0F, -31.0F, 8.5F, tint(warm, (0.2F + 0.24F * power) * there * breath));

        // (added light that leaves no depth: what the shaders lay over the sky later would stop at its outline)
        VertexConsumer out = soft;
        float fast = time * 0.055F;
        for (int strand = 0; strand < 8; strand++) {
            // two bundles of four threads, one opposite the other
            int thread = strand % 4;
            float off = (strand < 4 ? 0.0F : Mth.PI * 0.94F) + thread * 0.29F;
            ribbon(out, m, time, fast, off, thread * 0.19F, thread == 0 ? 1.0F : 0.75F - 0.1F * thread, power, there, cold, warm, strand);
        }
        for (int i = 0; i < 4; i++) {
            flame(out, m, time, i, power, there, cold, warm);
        }
        motes(out, m, time, power, there, cold, warm);

        if (ghosts > 0) {
            ghosts(pose, buffer, time, power, there, ghosts, enraged);
        }
        pose.popPose();
    }

    /** One thread of light winding up the crystal; light runs along it. */
    private static void ribbon(VertexConsumer out, Matrix4f m, float time, float turn, float off, float lag, float bright, float power, float there, int cold, int warm, int seed) {
        int n = 34;
        float[][] at = new float[n + 1][];
        float[] width = new float[n + 1];
        float[] alpha = new float[n + 1];
        int[] color = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            float s = i / (float) n;
            float angle = off + turn * (1.0F + power * 0.6F) + s * Mth.TWO_PI * 1.15F;
            float swell = Mth.sin(s * Mth.PI);
            float r = 2.8F + (2.7F + 2.2F * power) * (0.3F + 0.7F * swell) * (0.8F + 0.13F * (seed % 4)) + 0.7F * Mth.sin(time * 0.13F + s * 8.0F + seed * 2.1F);
            float y = Mth.lerp(s, -18.5F, 9.0F) + (seed % 4) * 0.9F + 0.9F * Mth.sin(time * 0.09F + s * 6.0F + seed * 1.7F);
            float x = Mth.cos(angle) * r;
            at[i] = new float[]{x, y, Mth.sin(angle) * r};
            float run = 0.35F + 0.65F * Mth.square(Mth.sin((s * 1.4F - time * 0.035F - lag) * Mth.PI));
            width[i] = (0.5F + 1.15F * swell) * (0.55F + 0.45F * bright) * (1.0F + 0.35F * power);
            alpha[i] = (float) Math.pow(swell, 0.8D) * run * bright * there * (0.85F + 0.15F * power);
            // (in the mesh, the sheet's left is +x: that side is cold)
            color[i] = mix(warm, cold, 0.5F + x / 7.0F);
        }
        strip(out, m, at, width, 1.75F, alpha, 0.5F, color, 0.0F);
        strip(out, m, at, width, 0.55F, alpha, 1.4F, color, 0.35F);
    }

    /** Flames licking up from the guard, cold at the root. */
    private static void flame(VertexConsumer out, Matrix4f m, float time, int i, float power, float there, int cold, int warm) {
        float life = Mth.frac(time * 0.021F + i * 0.27F);
        float side = i % 2 == 0 ? 1.0F : -1.0F;
        float turn = time * 0.012F + i * 1.7F;
        int n = 12;
        float[][] at = new float[n + 1][];
        float[] width = new float[n + 1];
        float[] alpha = new float[n + 1];
        int[] color = new int[n + 1];
        float height = (7.0F + 4.0F * power) * (0.45F + 0.55F * AncientBladeModel.ease(life * 2.0F));
        for (int k = 0; k <= n; k++) {
            float s = k / (float) n;
            float reach = 2.4F + 3.4F * Mth.sin(s * 2.4F) + 0.8F * Mth.sin(time * 0.2F + s * 6.0F + i);
            at[k] = new float[]{side * reach * Mth.cos(turn * 0.35F), 13.5F + height * s, reach * 0.7F * Mth.sin(turn)};
            width[k] = 1.1F * (1.0F - s) * Mth.sqrt(s * 4.0F + 0.06F);
            alpha[k] = Mth.sin(life * Mth.PI) * (1.0F - s * s) * there * (0.75F + 0.25F * power);
            color[k] = mix(cold, warm, s * 3.2F - 0.3F);
        }
        strip(out, m, at, width, 1.9F, alpha, 0.5F, color, 0.0F);
        strip(out, m, at, width, 0.6F, alpha, 1.3F, color, 0.3F);
    }

    private static void motes(VertexConsumer out, Matrix4f m, float time, float power, float there, int cold, int warm) {
        for (int i = 0; i < 12; i++) {
            float seed = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F);
            float life = Mth.frac(time * (0.008F + 0.008F * seed) + seed * 7.0F);
            float angle = i * 2.4F + time * 0.02F * (1.0F + seed);
            float r = 4.5F + 4.5F * seed + 2.0F * power;
            float y = Mth.lerp(life, -22.0F, 16.0F);
            float x = Mth.cos(angle) * r;
            float a = Mth.sin(life * Mth.PI) * there * (0.6F + 0.4F * Mth.sin(time * 0.35F + i * 2.0F));
            float size = 0.28F + 0.3F * seed;
            star(out, m, x, y, Mth.sin(angle) * r, size, mix(warm, cold, 0.5F + x / 8.0F), a);
        }
    }

    /** The small ghosts of swords: two planes across, blue glass that glows, going round and dipping. */
    private static void ghosts(PoseStack pose, MultiBufferSource buffer, float time, float power, float there, int count, boolean enraged) {
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer out = buffer.getBuffer(pass == 0 ? RenderType.entityTranslucent(GHOST) : RenderType.eyes(GHOST));
            for (int i = 0; i < count; i++) {
                float seed = i * 2.399F;
                float angle = time * 0.045F + power * 0.6F + i * Mth.TWO_PI / count;
                float r = 8.6F + 3.4F * power + 0.7F * Mth.sin(time * 0.07F + seed);
                float y = (i % 2 == 0 ? 4.5F : -9.0F) + (i == 2 ? -3.0F : 0.0F) + 1.6F * Mth.sin(time * 0.06F + seed);
                pose.pushPose();
                pose.translate(Mth.cos(angle) * r, y, Mth.sin(angle) * r);
                pose.mulPose(com.mojang.math.Axis.YP.rotation(-angle + time * 0.03F));
                pose.mulPose(com.mojang.math.Axis.ZP.rotation(0.2F + 0.1F * Mth.sin(time * 0.08F + seed)));
                float h = 4.6F;
                float w = h * 0.5F;
                int color = pass == 0 ? FastColor.ARGB32.color((int) (205 * there), enraged ? 0xFFC8A0 : 0xFFFFFF) : tint(enraged ? 0xFF7A4A : 0x9FD0FF, (0.35F + 0.4F * power) * there);
                for (int plane = 0; plane < 2; plane++) {
                    Matrix4f at = pose.last().pose();
                    float px = plane == 0 ? w : 0.0F;
                    float pz = plane == 0 ? 0.0F : w;
                    vertex(out, at, pose.last(), -px, -h, -pz, 0.0F, 1.0F, color);
                    vertex(out, at, pose.last(), px, -h, pz, 1.0F, 1.0F, color);
                    vertex(out, at, pose.last(), px, h, pz, 1.0F, 0.0F, color);
                    vertex(out, at, pose.last(), -px, h, -pz, 0.0F, 0.0F, color);
                    if (pass == 1) {
                        // (this kind shows one side only)
                        vertex(out, at, pose.last(), -px, h, -pz, 0.0F, 0.0F, color);
                        vertex(out, at, pose.last(), px, h, pz, 1.0F, 0.0F, color);
                        vertex(out, at, pose.last(), px, -h, pz, 1.0F, 1.0F, color);
                        vertex(out, at, pose.last(), -px, -h, -pz, 0.0F, 1.0F, color);
                    }
                }
                pose.popPose();
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f m, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color) {
        out.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(COOL).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    // ------------------------------------------------------------------------------------------------- shapes that face the eye

    /** From the eye to {@code at} (the world is drawn with the eye at the origin; a screen is looked at straight on). */
    private static Vector3f sight(Vector3f at) {
        return GlowRenderTypes.inScreen() ? new Vector3f(0.0F, 0.0F, -1.0F) : new Vector3f(at).normalize();
    }

    /** A band along points of the mesh, as wide as {@code width} times {@code wide} (pixels), its edges clear: two halves, light in the middle. */
    private static void strip(VertexConsumer out, Matrix4f m, float[][] points, float[] width, float wide, float[] alpha, float strong, int[] color, float white) {
        int n = points.length;
        Vector3f[] at = new Vector3f[n];
        Vector3f[] side = new Vector3f[n];
        float px = m.getScale(new Vector3f()).y;
        for (int i = 0; i < n; i++) {
            at[i] = m.transformPosition(points[i][0], points[i][1], points[i][2], new Vector3f());
        }
        for (int i = 0; i < n; i++) {
            Vector3f along = new Vector3f(at[Math.min(n - 1, i + 1)]).sub(at[Math.max(0, i - 1)]);
            side[i] = along.cross(sight(at[i]));
            if (side[i].lengthSquared() > 1.0E-9F) {
                side[i].normalize(width[i] * wide * px);
            }
        }
        for (int i = 0; i + 1 < n; i++) {
            float a = Mth.clamp(alpha[i] * strong, 0.0F, 1.0F);
            float b = Mth.clamp(alpha[i + 1] * strong, 0.0F, 1.0F);
            if (a + b < 0.01F) {
                continue;
            }
            int c = mix(color[i], PALE, white);
            int d = mix(color[i + 1], PALE, white);
            band(out, at[i], side[i], at[i + 1], side[i + 1], c, a, d, b);
        }
    }

    /** A piece of a band, seen from both sides: full in its middle, clear at its edges (the halo's picture, across it). */
    private static void band(VertexConsumer out, Vector3f p, Vector3f ps, Vector3f q, Vector3f qs, int c, float a, int d, float b) {
        for (int turn = 0; turn < 2; turn++) {
            for (int k = 0; k < 4; k++) {
                switch (turn == 0 ? k : 3 - k) {
                    case 0 -> dot(out, p.x - ps.x, p.y - ps.y, p.z - ps.z, 0.0F, c, a);
                    case 1 -> dot(out, p.x + ps.x, p.y + ps.y, p.z + ps.z, 1.0F, c, a);
                    case 2 -> dot(out, q.x + qs.x, q.y + qs.y, q.z + qs.z, 1.0F, d, b);
                    default -> dot(out, q.x - qs.x, q.y - qs.y, q.z - qs.z, 0.0F, d, b);
                }
            }
        }
    }

    private static void dot(VertexConsumer out, float x, float y, float z, float across, int c, float a) {
        out.addVertex(x, y, z).setColor(tint(c, a)).setUv(across, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
    }

    /** A spark: four rays, toward the eye. */
    private static void star(VertexConsumer out, Matrix4f m, float x, float y, float z, float size, int color, float a) {
        if (a < 0.02F) {
            return;
        }
        Vector3f at = m.transformPosition(x, y, z, new Vector3f());
        Vector3f see = sight(at);
        float px = m.getScale(new Vector3f()).y;
        Vector3f right = new Vector3f(see).cross(0.0F, 1.0F, 0.0F);
        if (right.lengthSquared() < 1.0E-6F) {
            return;
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(see).normalize();
        float core = size * px * 0.5F;
        float ray = size * px * 2.4F;
        for (int turn = 0; turn < 2; turn++) {
            Vector3f u = new Vector3f(turn == 0 ? right : up).mul(ray);
            Vector3f v = new Vector3f(turn == 0 ? up : right).mul(core);
            band(out, new Vector3f(at).sub(u), new Vector3f(), at, v, color, 0.0F, color, a);
            band(out, new Vector3f(at).add(u), new Vector3f(), at, v, color, 0.0F, color, a);
        }
    }

    /** A soft light lying along the blade from {@code y0} to {@code y1}, toward the eye. */
    private static void halo(VertexConsumer out, Matrix4f m, float y0, float y1, float half, int color) {
        Vector3f a = m.transformPosition(0.0F, y0 + half * 0.6F, 0.0F, new Vector3f());
        Vector3f b = m.transformPosition(0.0F, y1 - half * 0.6F, 0.0F, new Vector3f());
        Vector3f mid = new Vector3f(a).add(b).mul(0.5F);
        Vector3f see = sight(mid);
        float px = m.getScale(new Vector3f()).y;
        Vector3f along = new Vector3f(a).sub(b);
        Vector3f side = new Vector3f(along).cross(see);
        // (seen from its end it is round)
        Vector3f flat = new Vector3f(see).mul(along.dot(see));
        along.sub(flat).mul(0.5F);
        if (side.lengthSquared() < 1.0E-8F || along.lengthSquared() < half * half * px * px) {
            along.normalize(half * px);
        }
        side.normalize(half * px);
        // behind the blade, so it is not washed out
        mid.add(new Vector3f(see).mul(2.0F * px));
        corner(out, mid, side, along, -1, -1, color);
        corner(out, mid, side, along, -1, 1, color);
        corner(out, mid, side, along, 1, 1, color);
        corner(out, mid, side, along, 1, -1, color);
        corner(out, mid, side, along, 1, -1, color);
        corner(out, mid, side, along, 1, 1, color);
        corner(out, mid, side, along, -1, 1, color);
        corner(out, mid, side, along, -1, -1, color);
    }

    private static void corner(VertexConsumer out, Vector3f mid, Vector3f side, Vector3f along, int s, int a, int color) {
        out.addVertex(mid.x + side.x * s + along.x * a, mid.y + side.y * s + along.y * a, mid.z + side.z * s + along.z * a).setColor(color)
                .setUv(s * 0.5F + 0.5F, a * 0.5F + 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
    }

    /**
     * The light the blade leaves in the air: the surface its edge went over. Each of {@code edges}: the point, a place up the blade
     * (both from the eye), newest first; the faster it went, the brighter.
     */
    public static void trail(MultiBufferSource buffer, Vector3f[][] edges, boolean enraged, float strength) {
        if (strength <= 0.02F || edges.length < 2) {
            return;
        }
        VertexConsumer out = buffer.getBuffer(RenderType.eyes(HALO));
        int n = edges.length;
        for (int i = 0; i + 1 < n; i++) {
            float speed = edges[i][0].distance(edges[i + 1][0]);
            float go = Mth.clamp((speed - 0.12F) / 0.5F, 0.0F, 1.0F) * strength;
            if (go <= 0.02F) {
                continue;
            }
            float k0 = 1.0F - i / (float) (n - 1);
            float k1 = 1.0F - (i + 1) / (float) (n - 1);
            int c0 = mix(enraged ? RED : GOLD, enraged ? 0xFFC46A : 0xC8F2FF, k0 * k0);
            int c1 = mix(enraged ? RED : GOLD, enraged ? 0xFFC46A : 0xC8F2FF, k1 * k1);
            sheet(out, edges[i], edges[i + 1], 0.0F, 0.72F, c0, c1, 0.0F, 0.0F, 0.5F * go * k0, 0.5F * go * k1);
            sheet(out, edges[i], edges[i + 1], 0.72F, 1.0F, c0, c1, 0.5F * go * k0, 0.5F * go * k1, go * k0, go * k1);
        }
    }

    private static void sheet(VertexConsumer out, Vector3f[] now, Vector3f[] then, float in, float to, int c0, int c1, float a0, float a1, float b0, float b1) {
        Vector3f p = new Vector3f(now[1]).lerp(now[0], in);
        Vector3f q = new Vector3f(now[1]).lerp(now[0], to);
        Vector3f r = new Vector3f(then[1]).lerp(then[0], to);
        Vector3f s = new Vector3f(then[1]).lerp(then[0], in);
        for (int turn = 0; turn < 2; turn++) {
            for (int k = 0; k < 4; k++) {
                switch (turn == 0 ? k : 3 - k) {
                    case 0 -> dot(out, p.x, p.y, p.z, 0.5F, c0, a0);
                    case 1 -> dot(out, q.x, q.y, q.z, 0.5F, c0, b0);
                    case 2 -> dot(out, r.x, r.y, r.z, 0.5F, c1, b1);
                    default -> dot(out, s.x, s.y, s.z, 0.5F, c1, a1);
                }
            }
        }
    }
}
