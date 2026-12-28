package com.marco.otherside.client.hearth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 1.96.0: a player's body in shards, for {@link LightRebirth}: every face of the player model cut into patches of two texels by
 * two, each wearing its own bit of the player's skin. They come in from all round in spirals, turning over, and settle where
 * they belong, the feet first and the head last. (Ordinary textured quads of an ordinary entity render type: the shader packs
 * treat them like the player's own body.)
 */
final class SkinShards {

    /** When, over the whole of the rebirth, the first shard sets off and the last one is in place; and how long each flies. */
    static final float FROM = 0.08F;
    static final float TO = 0.74F;
    private static final float FLIGHT = 0.2F;

    /** The player model's scale, and how far over the feet its own middle is. */
    private static final float SCALE = 0.9375F / 16.0F;

    /** One patch: its middle and its four corners' offsets from it (blocks, the body facing south), its side, its bit of skin, its flight. */
    record Shard(Vector3f at, Vector3f across, Vector3f down, Vector3f normal, float u0, float v0, float u1, float v1,
                 float leaves, float turn, float far, float from, Vector3f axis, boolean outer) {
    }

    private static final List<Shard> WIDE = cut(false);
    private static final List<Shard> SLIM = cut(true);

    private SkinShards() {
    }

    static List<Shard> of(AbstractClientPlayer player) {
        return player.getSkin().model() == PlayerSkin.Model.SLIM ? SLIM : WIDE;
    }

    private static List<Shard> cut(boolean slim) {
        List<Shard> out = new ArrayList<>();
        RandomSource random = RandomSource.create(196L);
        int arm = slim ? 3 : 4;
        // (the model's own boxes, y downwards from the neck: place, size, and where each is on the skin, then on its outer layer)
        box(out, random, -4, -8, -4, 8, 8, 8, 0, 0, 0.0F);
        box(out, random, -4, -8, -4, 8, 8, 8, 32, 0, 0.5F);
        box(out, random, -4, 0, -2, 8, 12, 4, 16, 16, 0.0F);
        box(out, random, -4, 0, -2, 8, 12, 4, 16, 32, 0.25F);
        box(out, random, -4 - arm, 0, -2, arm, 12, 4, 40, 16, 0.0F);
        box(out, random, -4 - arm, 0, -2, arm, 12, 4, 40, 32, 0.25F);
        box(out, random, 4, 0, -2, arm, 12, 4, 32, 48, 0.0F);
        box(out, random, 4, 0, -2, arm, 12, 4, 48, 48, 0.25F);
        box(out, random, -4, 12, -2, 4, 12, 4, 0, 16, 0.0F);
        box(out, random, -4, 12, -2, 4, 12, 4, 0, 32, 0.25F);
        box(out, random, 0, 12, -2, 4, 12, 4, 16, 48, 0.0F);
        box(out, random, 0, 12, -2, 4, 12, 4, 0, 48, 0.25F);
        out.sort(Comparator.comparing(Shard::outer)); // (the outer layer over the inner)
        return List.copyOf(out);
    }

    private static void box(List<Shard> out, RandomSource random, float x, float y, float z, int w, int h, int d, int u, int v, float grow) {
        float x0 = x - grow;
        float y0 = y - grow;
        float z0 = z - grow;
        float x1 = x + w + grow;
        float y1 = y + h + grow;
        float z1 = z + d + grow;
        // each face from its corner at the (left, top) of its bit of skin, along and down it (as ModelPart.Cube lays them out)
        face(out, random, new Vector3f(x0, y0, z1), new Vector3f(x1 - x0, 0, 0), new Vector3f(0, 0, z0 - z1), new Vector3f(0, -1, 0), u + d, v, w, d, grow > 0);
        face(out, random, new Vector3f(x0, y1, z1), new Vector3f(x1 - x0, 0, 0), new Vector3f(0, 0, z0 - z1), new Vector3f(0, 1, 0), u + d + w, v, w, d, grow > 0);
        face(out, random, new Vector3f(x0, y0, z1), new Vector3f(0, 0, z0 - z1), new Vector3f(0, y1 - y0, 0), new Vector3f(-1, 0, 0), u, v + d, d, h, grow > 0);
        face(out, random, new Vector3f(x0, y0, z0), new Vector3f(x1 - x0, 0, 0), new Vector3f(0, y1 - y0, 0), new Vector3f(0, 0, -1), u + d, v + d, w, h, grow > 0);
        face(out, random, new Vector3f(x1, y0, z0), new Vector3f(0, 0, z1 - z0), new Vector3f(0, y1 - y0, 0), new Vector3f(1, 0, 0), u + d + w, v + d, d, h, grow > 0);
        face(out, random, new Vector3f(x1, y0, z1), new Vector3f(x0 - x1, 0, 0), new Vector3f(0, y1 - y0, 0), new Vector3f(0, 0, 1), u + d + w + d, v + d, w, h, grow > 0);
    }

    private static void face(List<Shard> out, RandomSource random, Vector3f corner, Vector3f along, Vector3f down, Vector3f normal, int u, int v, int w, int h, boolean outer) {
        for (int i = 0; i < w; i += 2) {
            for (int j = 0; j < h; j += 2) {
                int cw = Math.min(2, w - i);
                int ch = Math.min(2, h - j);
                Vector3f a = new Vector3f(along).mul(cw / (float) w);
                Vector3f b = new Vector3f(down).mul(ch / (float) h);
                Vector3f middle = new Vector3f(corner).add(new Vector3f(along).mul((i + cw / 2.0F) / w)).add(new Vector3f(down).mul((j + ch / 2.0F) / h));
                float up = 1.0F - (middle.y + 8.0F) / 32.0F; // 0 at the soles, 1 at the crown
                float leaves = FROM + (TO - FROM - FLIGHT) * Mth.clamp(up * 0.84F + random.nextFloat() * 0.16F + (outer ? 0.03F : 0.0F), 0.0F, 1.0F);
                out.add(new Shard(world(middle).mul(SCALE).add(0.0F, 1.501F * 0.9375F, 0.0F), world(a).mul(SCALE), world(b).mul(SCALE), world(new Vector3f(normal)),
                        (u + i) / 64.0F, (v + j) / 64.0F, (u + i + cw) / 64.0F, (v + j + ch) / 64.0F, leaves,
                        1.9F + random.nextFloat() * 1.6F, 1.3F + random.nextFloat() * 1.5F, random.nextFloat() * 2.6F,
                        new Vector3f(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F).normalize(), outer));
            }
        }
    }

    /** The model's axes (x to the right, y downwards) turned into the world's. */
    private static Vector3f world(Vector3f v) {
        return v.set(-v.x, -v.y, v.z);
    }

    /** How far on its way {@code s} is at {@code t} (0: setting off, 1: in place; less than 0: not to be seen yet). */
    static float along(Shard s, float t) {
        return (t - s.leaves) / FLIGHT;
    }

    static float ease(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    /** Where {@code s} is, from the player's feet, the body facing {@code yaw}: in along a spiral that closes on its place. */
    static Vector3f place(Shard s, float t, float yaw) {
        float e = ease(along(s, t));
        Vector3f p = new Vector3f(s.at).rotateY((180.0F - yaw) * Mth.DEG_TO_RAD);
        if (e >= 1.0F) {
            return p;
        }
        float r = Mth.sqrt(p.x * p.x + p.z * p.z);
        float a = (float) Mth.atan2(p.z, p.x) + (1.0F - e) * s.turn;
        float rr = Mth.lerp(e, s.far, r);
        return p.set(Mth.cos(a) * rr, Mth.lerp(e, s.from, p.y) + Mth.sin(Mth.PI * e) * 0.25F, Mth.sin(a) * rr);
    }

    /** Draws what there is of the body at {@code t}, the pose standing at the player's feet. */
    static void draw(AbstractClientPlayer player, float t, float yaw, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(player.getSkin().texture()));
        PoseStack.Pose last = pose.last();
        Quaternionf stand = new Quaternionf().rotationY((180.0F - yaw) * Mth.DEG_TO_RAD);
        for (Shard s : of(player)) {
            float k = along(s, t);
            if (k <= 0.0F) {
                continue;
            }
            float e = ease(k);
            Vector3f p = place(s, t, yaw);
            Quaternionf turn = new Quaternionf(stand);
            if (e < 1.0F) {
                turn.rotateAxis((1.0F - e) * 9.0F, s.axis);
            }
            float size = 0.45F + 0.55F * e;
            Vector3f a = new Vector3f(s.across).mul(size * 0.5F).rotate(turn);
            Vector3f b = new Vector3f(s.down).mul(size * 0.5F).rotate(turn);
            Vector3f n = new Vector3f(s.normal).rotate(turn);
            // of light while it flies; the world's light on it once it has been in place a moment
            float cool = Mth.clamp((k - 1.0F) * 3.0F, 0.0F, 1.0F);
            int block = Math.round(Mth.lerp(cool, 240.0F, light & 0xFFFF));
            int sky = Math.round(Mth.lerp(cool, 240.0F, light >> 16 & 0xFFFF));
            int lit = sky << 16 | block;
            vertex(vc, last, p.x + a.x - b.x, p.y + a.y - b.y, p.z + a.z - b.z, s.u1, s.v0, lit, n);
            vertex(vc, last, p.x - a.x - b.x, p.y - a.y - b.y, p.z - a.z - b.z, s.u0, s.v0, lit, n);
            vertex(vc, last, p.x - a.x + b.x, p.y - a.y + b.y, p.z - a.z + b.z, s.u0, s.v1, lit, n);
            vertex(vc, last, p.x + a.x + b.x, p.y + a.y + b.y, p.z + a.z + b.z, s.u1, s.v1, lit, n);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, Vector3f n) {
        vc.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }
}
