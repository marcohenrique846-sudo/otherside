package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.100.0: the sand that flies round the Dune Guardian: grains that circle her, streaks of it blown round her body and a swirl of
 * dust at her feet. A thread of it while she sleeps on her throne, a storm once she fights, with embers in it when she burns; it
 * trails behind her as she runs, and scatters as she falls. Drawn with her, with no particles, so it is always there.
 */
final class GuardianSand {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/dune_sand.png");
    private static final int GRAINS = 150;
    private static final float GOLDEN = 0.618034F;

    /** How strong it blows round each of them now, and when that was; and the drift it trails with. */
    private static final Map<DuneGuardianEntity, float[]> NOW = new WeakHashMap<>();

    private GuardianSand() {
    }

    private static float wanted(DuneGuardianEntity entity) {
        return switch (entity.getAttackState()) {
            case DuneGuardianEntity.STATE_THRONE -> 0.2F;
            case DuneGuardianEntity.STATE_IDLE -> entity.isEnraged() ? 0.95F : entity.isAggressive() ? 0.75F : 0.5F;
            default -> 1.0F;
        };
    }

    static void draw(DuneGuardianEntity entity, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partial;
        Vec3 going = entity.getPosition(1.0F).subtract(entity.getPosition(0.0F));
        float[] now = NOW.computeIfAbsent(entity, e -> new float[]{wanted(e), entity.tickCount + partial, 0.0F, 0.0F, 0.0F});
        float since = Mth.clamp(age - now[1], 0.0F, 5.0F);
        now[1] = age;
        float ease = 1.0F - (float) Math.pow(0.93D, since);
        now[0] += (wanted(entity) - now[0]) * ease;
        float follow = 1.0F - (float) Math.pow(0.8D, since);
        now[2] += ((float) Mth.clamp(going.x, -0.8D, 0.8D) - now[2]) * follow;
        now[3] += ((float) Mth.clamp(going.y, -0.8D, 0.8D) - now[3]) * follow;
        now[4] += ((float) Mth.clamp(going.z, -0.8D, 0.8D) - now[4]) * follow;
        float strong = now[0];
        // as she crumbles it flies apart
        float gone = entity.deathTime > 0 ? Mth.clamp((entity.deathTime + partial - 40.0F) / 40.0F, 0.0F, 1.0F) : 0.0F;
        if (gone >= 1.0F) {
            return;
        }
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), 11), LightTexture.sky(light));
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = new Vector3f(camera.getLeftVector());
        Vector3f up = new Vector3f(camera.getUpVector());
        boolean ember = entity.isEnraged();
        PoseStack.Pose pose = stack.last();

        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int count = Math.round(GRAINS * strong);
        for (int i = 0; i < count; i++) {
            float a = Mth.frac(i * GOLDEN);
            float b = Mth.frac(i * 0.7548777F + 0.31F);
            float c = Mth.frac(i * 0.5698403F + 0.77F);
            // each climbs its own spiral, then begins again at her feet
            float life = Mth.frac(age / (46.0F + 60.0F * b) + c);
            float y = 0.05F + life * (1.5F + 1.2F * a);
            float swell = 0.62F + 0.55F * Mth.sin(life * Mth.PI) * (0.5F + 0.5F * c) + 0.55F * b * b + gone * 3.0F * (0.4F + a);
            float turn = i * 2.39996F + age * (0.075F + 0.10F * c) * (i % 7 == 0 ? 0.6F : 1.0F);
            float lag = 1.4F * (0.4F + life);
            float x = Mth.cos(turn) * swell - now[2] * lag * 1.6F;
            float z = Mth.sin(turn) * swell - now[4] * lag * 1.6F;
            float size = (0.012F + 0.016F * a) * Math.min(1.0F, Math.min(life, 1.0F - life) * 8.0F) * (1.0F - gone);
            if (size < 0.003F) {
                continue;
            }
            float u = (i % 4 * 8 + 4) / 64.0F;
            int tint = ember && i % 5 == 0 ? 0xFFFF7A2A : -1;
            grain(out, pose, x, y - now[3] * lag, z, size, left, up, u, 0.875F, tint, tint == -1 ? lit : LightTexture.FULL_BRIGHT);
        }

        out = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int ribbons = strong > 0.4F ? 4 : 2;
        for (int r = 0; r < ribbons; r++) {
            float alpha = Mth.clamp(strong * 0.85F, 0.12F, 0.8F) * (1.0F - gone) * (0.7F + 0.3F * Mth.sin(age * 0.07F + r * 1.9F));
            ribbon(out, pose, age * (0.085F + 0.013F * r) + r * 2.1F, 0.35F + 0.5F * r + 0.12F * Mth.sin(age * 0.05F + r), 0.85F + 0.16F * (r % 3) + gone * 2.0F,
                    0.2F + 0.05F * r, r % 2 == 0 ? 0.5F : -0.35F, age * 0.012F, alpha, lit, now);
        }
        // the dust that runs round her feet
        float ring = (0.35F + 0.45F * strong) * (1.0F - gone);
        for (int i = 0; i < 20; i++) {
            float p = Mth.TWO_PI * i / 20.0F + age * 0.06F;
            float q = Mth.TWO_PI * (i + 1) / 20.0F + age * 0.06F;
            float near = 0.45F;
            float far = 1.15F + 0.35F * strong;
            float u0 = i / 10.0F;
            float u1 = (i + 1) / 10.0F;
            int in = (int) (255.0F * ring) << 24 | 0xFFFFFF;
            put(out, pose, Mth.cos(p) * near, 0.03F, Mth.sin(p) * near, u0, 0.0F, in, lit);
            put(out, pose, Mth.cos(q) * near, 0.03F, Mth.sin(q) * near, u1, 0.0F, in, lit);
            put(out, pose, Mth.cos(q) * far, 0.05F, Mth.sin(q) * far, u1, 0.74F, in, lit);
            put(out, pose, Mth.cos(p) * far, 0.05F, Mth.sin(p) * far, u0, 0.74F, in, lit);
        }
    }

    /** A streak of blown sand: an arc round her, climbing by {@code climb}, thin at both ends. */
    private static void ribbon(VertexConsumer out, PoseStack.Pose pose, float from, float y, float radius, float half, float climb, float scroll, float alpha, int light, float[] now) {
        int n = 22;
        float arc = 4.1F;
        for (int i = 0; i < n; i++) {
            float s = i / (float) n;
            float t = (i + 1) / (float) n;
            float ws = Mth.sin(s * Mth.PI);
            float wt = Mth.sin(t * Mth.PI);
            float ps = from + s * arc;
            float pt = from + t * arc;
            float rs = radius * (1.0F + 0.1F * Mth.sin(s * 7.0F));
            float rt = radius * (1.0F + 0.1F * Mth.sin(t * 7.0F));
            float ys = y + climb * s;
            float yt = y + climb * t;
            int cs = (int) (255.0F * alpha * ws) << 24 | 0xFFFFFF;
            int ct = (int) (255.0F * alpha * wt) << 24 | 0xFFFFFF;
            float us = s * 1.6F - scroll;
            float ut = t * 1.6F - scroll;
            float dx = -now[2] * 1.6F;
            float dz = -now[4] * 1.6F;
            put(out, pose, Mth.cos(ps) * rs + dx * (0.4F + ys * 0.5F), ys - half, Mth.sin(ps) * rs + dz * (0.4F + ys * 0.5F), us, 0.74F, cs, light);
            put(out, pose, Mth.cos(pt) * rt + dx * (0.4F + yt * 0.5F), yt - half, Mth.sin(pt) * rt + dz * (0.4F + yt * 0.5F), ut, 0.74F, ct, light);
            put(out, pose, Mth.cos(pt) * rt * 1.06F + dx * (0.4F + yt * 0.5F), yt + half, Mth.sin(pt) * rt * 1.06F + dz * (0.4F + yt * 0.5F), ut, 0.0F, ct, light);
            put(out, pose, Mth.cos(ps) * rs * 1.06F + dx * (0.4F + ys * 0.5F), ys + half, Mth.sin(ps) * rs * 1.06F + dz * (0.4F + ys * 0.5F), us, 0.0F, cs, light);
        }
    }

    private static void grain(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float s, Vector3f left, Vector3f up, float u, float v, int color, int light) {
        put(out, pose, x + (left.x - up.x) * s, y + (left.y - up.y) * s, z + (left.z - up.z) * s, u, v, color, light);
        put(out, pose, x + (-left.x - up.x) * s, y + (-left.y - up.y) * s, z + (-left.z - up.z) * s, u, v, color, light);
        put(out, pose, x + (-left.x + up.x) * s, y + (-left.y + up.y) * s, z + (-left.z + up.z) * s, u, v, color, light);
        put(out, pose, x + (left.x + up.x) * s, y + (left.y + up.y) * s, z + (left.z + up.z) * s, u, v, color, light);
    }

    private static void put(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color, int light) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
