package com.marco.otherside.client.model;

import com.marco.otherside.client.accessory.BatWingsClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Bat Wings worn on the back. Since 1.102.0 they are a bat's: an arm to the wrist and four fingers fanning from it, with a skin between them
 * that is drawn anew each frame from where the joints are, so it closes like an umbrella instead of crossing the body. Built in the player
 * body's space (pixels, y down, +z behind the back; +x is the left wing), the right wing being the left one's mirror.
 * <p>
 * The joints' places are blended by the smoothed {@link BatWingsClient.WingState}:
 * <ul>
 *   <li>folded: the wrists behind the shoulders, below the head, and the closed fingers hanging down the back, pleat over pleat, never nearer
 *       the body than its own skin; they sway with the walk and the breath;</li>
 *   <li>flapping, like a bat: a quick downstroke with the wing fully open and swept forward, then a slower upstroke with the fingers drawn in;
 *       the fingers lag behind the arm;</li>
 *   <li>gliding: held wide with a slow ripple from finger to finger, banking into turns.</li>
 * </ul>
 * Its texture (tools/bat_wings_1102.py): three webs of 16 by 32 side by side, the inner skin beside them, the bones' strip under them.
 */
public class BatWingsModel {

    /** Share of a wingbeat taken by the downstroke (the upstroke is slower). */
    private static final float DOWNSTROKE = 0.42F;
    private static final int FINGERS = 4;
    private static final int LONG = 6;
    private static final int ACROSS = 4;

    private static final Vector3f SHOULDER = new Vector3f(1.3F, 1.6F, 2.7F);
    /** From the shoulder, open: the wrist, the four fingers' tips, the hip where the skin ends. */
    private static final Vector3f OPEN_WRIST = new Vector3f(7.5F, -5.0F, 1.4F);
    private static final Vector3f[] OPEN_TIPS = {new Vector3f(20.5F, -7.5F, 1.6F), new Vector3f(21.0F, 2.5F, 3.0F), new Vector3f(15.5F, 9.0F, 3.4F), new Vector3f(8.0F, 11.5F, 2.4F)};
    private static final Vector3f HIP = new Vector3f(0.7F, 10.6F, 2.75F);
    /** Folded (in the body's own space). */
    private static final Vector3f SHUT_WRIST = new Vector3f(4.1F, 0.7F, 4.5F);
    private static final Vector3f[] SHUT_TIPS = {new Vector3f(4.5F, 18.2F, 4.2F), new Vector3f(3.7F, 19.2F, 5.3F), new Vector3f(2.6F, 17.4F, 4.4F), new Vector3f(1.6F, 15.2F, 5.1F)};

    private static final class Wing {
        final Vector3f shoulder = new Vector3f();
        final Vector3f wrist = new Vector3f();
        final Vector3f hip = new Vector3f();
        final Vector3f[] tips = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        /** How far the wind fills the webs. */
        float billow;
    }

    private final Wing left = new Wing();
    private final Wing right = new Wing();

    /** Height of the wings in a beat: 1 at the top, -1 at the bottom; a quick downstroke then a slower upstroke. */
    private static float elevation(float t) {
        return t < DOWNSTROKE ? Mth.cos(Mth.PI * t / DOWNSTROKE) : -Mth.cos(Mth.PI * (t - DOWNSTROKE) / (1.0F - DOWNSTROKE));
    }

    /** Where a wing's longest finger ends, in the body's space (pixels), after {@link #setupAnim}. */
    public Vector3f tip(int side) {
        return (side > 0 ? this.left : this.right).tips[0];
    }

    /**
     * Poses both wings. {@code limbSwing}/{@code limbSwingAmount} sway the folded wings with the walk, {@code ageInTicks}
     * drives the breath and the glide's ripple.
     */
    public void setupAnim(BatWingsClient.WingState state, float partialTick, float limbSwing, float limbSwingAmount, float ageInTicks) {
        this.pose(this.left, 1, state, partialTick, limbSwing, limbSwingAmount, ageInTicks);
        this.pose(this.right, -1, state, partialTick, limbSwing, limbSwingAmount, ageInTicks);
    }

    private void pose(Wing wing, int side, BatWingsClient.WingState state, float partialTick, float limbSwing, float limbSwingAmount, float age) {
        float spread = state.spread(partialTick);
        spread = spread * spread * (3.0F - 2.0F * spread);
        float glide = state.glide(partialTick);
        float amp = state.amplitude(partialTick) * (1.0F - glide);
        float beat = state.phase(partialTick);
        float t = beat - Mth.floor(beat);
        float lag = t - 0.1F - (side < 0 ? 0.012F : 0.0F);
        float e = elevation(t);
        float eHand = elevation(lag - Mth.floor(lag));
        float fold = t < DOWNSTROKE ? 0.0F : Mth.sin(Mth.PI * (t - DOWNSTROKE) / (1.0F - DOWNSTROKE)) * amp;
        float sweep = t < DOWNSTROKE ? Mth.sin(Mth.PI * t / DOWNSTROKE) * amp : 0.0F;

        // the arm turns at the shoulder (up is less than nothing), the fingers at the wrist, later
        float arm = 0.10F - 0.62F * e * amp + glide * (0.02F + Mth.sin(age * 0.11F) * 0.035F) + side * state.bank(partialTick) * glide;
        float hand = arm - 0.42F * (eHand - e) * amp - 0.20F * eHand * amp;
        float forward = 0.45F * sweep;
        float sway = Mth.sin(limbSwing * 0.6662F + (side > 0 ? 0.0F : 0.5F)) * limbSwingAmount * 0.9F + Mth.sin(age * 0.08F + side) * 0.12F;
        float stride = limbSwingAmount * 1.6F;

        wing.shoulder.set(SHOULDER);
        wing.hip.set(HIP);
        Vector3f open = turned(OPEN_WRIST, arm, forward * 0.5F).add(SHOULDER);
        wing.wrist.set(SHUT_WRIST).add(sway * 0.12F, 0.0F, stride * 0.1F).lerp(open, spread);
        for (int i = 0; i < FINGERS; i++) {
            float far = 1.0F - i * 0.14F;
            Vector3f finger = new Vector3f(OPEN_TIPS[i]).sub(OPEN_WRIST).mul(1.0F - 0.30F * fold);
            // drawn in on the way up: the fan closes a little towards its middle
            float close = fold * 0.42F * (i - 1.5F) / 1.5F;
            Vector3f at = turned(finger, hand * far + arm * (1.0F - far) - close * 0.5F, forward * far + 0.5F * fold).add(open);
            float ripple = Mth.sin(age * 0.32F - i * 0.9F) * 0.55F * glide;
            at.add(0.0F, ripple, ripple * 0.6F + 1.6F * fold);
            Vector3f shut = new Vector3f(SHUT_TIPS[i]).add(sway * (0.5F + i * 0.1F), -0.4F * limbSwingAmount, stride * (1.3F - i * 0.18F) + Mth.sin(age * 0.09F + i) * 0.1F);
            wing.tips[i].set(shut).lerp(at, spread);
            // never within the back, whatever the pose
            wing.tips[i].z = Math.max(wing.tips[i].z, Math.abs(wing.tips[i].x) < 8.5F ? 2.7F : wing.tips[i].z);
        }
        wing.billow = Mth.lerp(spread, 0.35F, 1.2F + 2.2F * sweep - 1.6F * fold + glide * 1.1F);
        if (side < 0) {
            mirror(wing.shoulder);
            mirror(wing.wrist);
            mirror(wing.hip);
            for (Vector3f tip : wing.tips) {
                mirror(tip);
            }
        }
    }

    private static void mirror(Vector3f v) {
        v.x = -v.x;
    }

    /** {@code v} raised (by {@code z}, about the body's front-to-back line) and swept forward (by {@code y}, about its upright). */
    private static Vector3f turned(Vector3f v, float z, float y) {
        float c = Mth.cos(z), s = Mth.sin(z);
        float x1 = v.x * c - v.y * s, y1 = v.x * s + v.y * c;
        float c2 = Mth.cos(y), s2 = Mth.sin(y);
        return new Vector3f(x1 * c2 + v.z * s2, y1, -x1 * s2 + v.z * c2);
    }

    // ------------------------------------------------------------------------------------------------------------------ the drawing

    public void render(PoseStack pose, VertexConsumer out, int light, int overlay, int color) {
        this.wing(this.left, 1, pose.last(), out, light, overlay, color);
        this.wing(this.right, -1, pose.last(), out, light, overlay, color);
    }

    private void wing(Wing w, int side, PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
        for (int i = 0; i < FINGERS - 1; i++) {
            web(w, w.wrist, w.wrist, w.tips[i], w.tips[i + 1], i * 16, 0.20F, pose, out, light, overlay, color);
        }
        web(w, w.wrist, w.shoulder, w.tips[FINGERS - 1], w.hip, 48, 0.13F, pose, out, light, overlay, color);
        bone(w.shoulder, w.wrist, 0.62F, 0.5F, 0, pose, out, light, overlay, color);
        for (int i = 0; i < FINGERS; i++) {
            bone(w.wrist, w.tips[i], i == 0 ? 0.46F : 0.36F, 0.14F, 0, pose, out, light, overlay, color);
        }
        // the wrist's knob and its claw
        Vector3f knob = new Vector3f(w.wrist).add(0.0F, 0.62F, 0.0F);
        bone(new Vector3f(w.wrist).add(0.0F, -0.62F, 0.0F), knob, 0.66F, 0.66F, 0, pose, out, light, overlay, color);
        bone(new Vector3f(w.wrist).add(0.0F, -0.4F, 0.0F), new Vector3f(w.wrist).add(side * 0.9F, -2.5F, -0.5F), 0.36F, 0.08F, 36, pose, out, light, overlay, color);
    }

    /** A skin from the line a-b to the line c-d (a and c on one finger, b and d on the next), its free edge hollowed and its middle filled by the wind. */
    private static void web(Wing w, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int u, float hollow, PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
        for (int j = 0; j < LONG; j++) {
            for (int i = 0; i < ACROSS; i++) {
                float s0 = i / (float) ACROSS, s1 = (i + 1) / (float) ACROSS, r0 = j / (float) LONG, r1 = (j + 1) / (float) LONG;
                skin(w, a, b, c, d, s0, r0, u, hollow, pose, out, light, overlay, color);
                skin(w, a, b, c, d, s1, r0, u, hollow, pose, out, light, overlay, color);
                skin(w, a, b, c, d, s1, r1, u, hollow, pose, out, light, overlay, color);
                skin(w, a, b, c, d, s0, r1, u, hollow, pose, out, light, overlay, color);
            }
        }
    }

    private static void skin(Wing w, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float s, float r, int u, float hollow, PoseStack.Pose pose, VertexConsumer out, int light, int overlay,
                             int color) {
        float arch = 4.0F * s * (1.0F - s);
        float k = r * (1.0F - hollow * arch * r);
        float x0 = Mth.lerp(s, a.x, b.x), y0 = Mth.lerp(s, a.y, b.y), z0 = Mth.lerp(s, a.z, b.z);
        float x1 = Mth.lerp(s, c.x, d.x), y1 = Mth.lerp(s, c.y, d.y), z1 = Mth.lerp(s, c.z, d.z);
        float z = Mth.lerp(k, z0, z1) + arch * w.billow * Mth.sin(k * Mth.PI * 0.8F);
        vertex(pose, out, Mth.lerp(k, x0, x1), Mth.lerp(k, y0, y1), z, (u + 0.02F + s * 15.96F) / 64.0F, r * 31.98F / 64.0F, light, overlay, color, 0.0F, -0.35F, 1.0F);
    }

    /** A four-sided bone from one joint to the next, thinner at its end. */
    private static void bone(Vector3f from, Vector3f to, float thick, float thin, int u, PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
        Vector3f along = new Vector3f(to).sub(from);
        float length = along.length();
        if (length < 0.05F) {
            return;
        }
        along.div(length);
        Vector3f side = new Vector3f(along).cross(0.0F, 0.0F, 1.0F);
        if (side.lengthSquared() < 1.0E-4F) {
            side.set(1.0F, 0.0F, 0.0F);
        }
        side.normalize();
        Vector3f up = new Vector3f(side).cross(along).normalize();
        float u0 = u / 64.0F, u1 = Math.min(u + 28.0F, u + length * 1.5F) / 64.0F;
        for (int i = 0; i < 4; i++) {
            float a0 = (i + 0.5F) * Mth.HALF_PI, a1 = a0 + Mth.HALF_PI, mid = a0 + Mth.HALF_PI / 2.0F;
            Vector3f n = new Vector3f(side).mul(Mth.cos(mid)).add(new Vector3f(up).mul(Mth.sin(mid)));
            float v0 = (32.0F + i) / 64.0F, v1 = (32.98F + i) / 64.0F;
            corner(pose, out, from, side, up, a0, thick, u0, v0, light, overlay, color, n);
            corner(pose, out, to, side, up, a0, thin, u1, v0, light, overlay, color, n);
            corner(pose, out, to, side, up, a1, thin, u1, v1, light, overlay, color, n);
            corner(pose, out, from, side, up, a1, thick, u0, v1, light, overlay, color, n);
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer out, Vector3f at, Vector3f side, Vector3f up, float a, float r, float u, float v, int light, int overlay, int color, Vector3f n) {
        float c = Mth.cos(a) * r * 1.2F, s = Mth.sin(a) * r * 1.2F;
        vertex(pose, out, at.x + side.x * c + up.x * s, at.y + side.y * c + up.y * s, at.z + side.z * c + up.z * s, u, v, light, overlay, color, n.x, n.y, n.z);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, int light, int overlay, int color, float nx, float ny, float nz) {
        out.addVertex(pose, x / 16.0F, y / 16.0F, z / 16.0F).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
