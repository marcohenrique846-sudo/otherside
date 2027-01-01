package com.marco.otherside.client.cyber;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.104.0: the parts of the Surgery Table's chair as tools/clinic_1104_chair.py wrote them ({@code mesh/surgery_chair.json}),
 * for the chair in the world (SurgeryTableRenderer) and in the surgery's menu. Lengths here are the
 * sheet's pixels (x across, y up from the floor, z toward the front; {@link #PX} of a block each).
 * <p>
 * An arm is drawn from where its claws are wanted: {@link Arm} finds the elbow (two lengths and a side to bend to) and turns
 * each part along its bone.
 */
final class ChairMesh {

    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/surgery_chair.png");
    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mesh/surgery_chair.json");
    /** One of the sheet's pixels, in blocks. */
    static final float PX = 0.75F / 16.0F;

    /** From the shoulder to the elbow, and from there to between the claws. */
    private static final float UPPER = 10.37F;
    private static final float FORE = 18.4F;

    private record Quad(float[] at, float nx, float ny, float nz, boolean glow) {
    }

    @Nullable
    private static Map<String, List<Quad>> parts;

    private ChairMesh() {
    }

    /** Read again the next time (the resources were reloaded). */
    static void forget() {
        parts = null;
    }

    private static List<Quad> part(String name) {
        if (parts == null) {
            Map<String, List<Quad>> read = new HashMap<>();
            try (Reader in = Minecraft.getInstance().getResourceManager().openAsReader(FILE)) {
                JsonObject all = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("parts");
                for (String key : all.keySet()) {
                    List<Quad> quads = new ArrayList<>();
                    for (var one : all.getAsJsonArray(key)) {
                        JsonArray a = one.getAsJsonArray();
                        float[] at = new float[20];
                        for (int i = 0; i < 20; i++) {
                            at[i] = a.get(i).getAsFloat();
                        }
                        quads.add(new Quad(at, a.get(20).getAsFloat(), a.get(21).getAsFloat(), a.get(22).getAsFloat(), a.get(23).getAsInt() != 0));
                    }
                    read.put(key, quads);
                }
            } catch (Exception e) {
                OtherSide.LOGGER.error("The surgery chair's mesh could not be read", e);
            }
            parts = read;
        }
        return parts.getOrDefault(name, List.of());
    }

    /** A part where the pose is (in the sheet's pixels). {@code glow}: only what shines, full bright; else all of it. */
    static void draw(PoseStack pose, VertexConsumer out, String name, boolean glow, int light, int argb) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        for (Quad q : part(name)) {
            if (q.glow != glow) {
                continue;
            }
            for (int i = 0; i < 20; i += 5) {
                // (the lights a little before the faces they lie on)
                float up = glow ? 0.05F : 0.0F;
                out.addVertex(m, q.at[i] + q.nx * up, q.at[i + 1] + q.ny * up, q.at[i + 2] + q.nz * up).setColor(argb).setUv(q.at[i + 3], q.at[i + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(glow ? 0xF000F0 : light).setNormal(last, q.nx, q.ny, q.nz);
            }
        }
    }

    /** One of the two arms: {@code side} -1 the left one on the sheet's front view (with three claws), 1 the right one (two). */
    static final class Arm {

        final int side;
        /** Where its claws are wanted, which way its elbow points, how far the claws are open (degrees) and turned. */
        final Vector3f claws = new Vector3f();
        final Vector3f bend = new Vector3f();
        float open = 5.0F;
        float twist;

        private final Vector3f shoulder;
        private final Vector3f elbow = new Vector3f();
        private final Matrix3f upper = new Matrix3f();
        private final Matrix3f fore = new Matrix3f();

        Arm(int side) {
            this.side = side;
            this.shoulder = new Vector3f(10.9F * side, 35.5F, -8.7F);
            this.rest();
        }

        /** As it hangs on the sheet. */
        void rest() {
            this.claws.set(17.5F * this.side, 27.5F - FORE * 0.8746F, -8.6F + FORE * 0.4848F);
            this.bend.set(this.side, -0.3F, -0.55F);
            this.open = 5.0F;
            this.twist = 0.0F;
        }

        void reach() {
            Vector3f way = new Vector3f(this.claws).sub(this.shoulder);
            float d = Mth.clamp(way.length(), FORE - UPPER + 0.6F, FORE + UPPER - 0.1F);
            way.normalize();
            float along = (UPPER * UPPER - FORE * FORE + d * d) / (2.0F * d);
            float off = Mth.sqrt(Math.max(0.0F, UPPER * UPPER - along * along));
            Vector3f out = new Vector3f(this.bend).sub(new Vector3f(way).mul(way.dot(this.bend)));
            if (out.lengthSquared() < 1.0E-4F) {
                out.set(this.side, 0.0F, 0.0F);
            }
            out.normalize();
            this.elbow.set(this.shoulder).add(way.x * along + out.x * off, way.y * along + out.y * off, way.z * along + out.z * off);
            Vector3f hand = new Vector3f(this.shoulder).add(way.mul(d));
            along(this.upper, new Vector3f(this.elbow).sub(this.shoulder));
            along(this.fore, hand.sub(this.elbow));
        }

        /** The turn that lays a part's -y along {@code way}, its front kept as near to the chair's front as can be. */
        private static void along(Matrix3f m, Vector3f way) {
            Vector3f y = way.normalize().negate();
            // (pointing at the front or away from it, the front becomes the top)
            float steep = Mth.clamp((Math.abs(y.z) - 0.8F) * 5.0F, 0.0F, 1.0F);
            Vector3f z = new Vector3f(0.0F, steep * (y.z > 0.0F ? -1.0F : 1.0F), 1.0F - steep * 0.9F);
            z.sub(new Vector3f(y).mul(y.dot(z))).normalize();
            Vector3f x = new Vector3f(y).cross(z);
            m.set(x, y, z);
        }

        private void at(PoseStack pose, Vector3f where, Matrix3f turn) {
            pose.pushPose();
            pose.translate(where.x, where.y, where.z);
            pose.last().pose().mul(new Matrix4f(turn));
            pose.last().normal().mul(turn);
        }

        void draw(PoseStack pose, VertexConsumer out, boolean glow, int light, int argb) {
            String name = this.side < 0 ? "_l" : "_r";
            this.at(pose, this.shoulder, this.upper);
            ChairMesh.draw(pose, out, "upper" + name, glow, light, argb);
            pose.popPose();
            this.at(pose, this.elbow, this.fore);
            ChairMesh.draw(pose, out, "fore" + name, glow, light, argb);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(this.twist));
            ChairMesh.draw(pose, out, "hand" + name, glow, light, argb);
            float[] turns = this.side < 0 ? new float[]{0.0F, 180.0F, -90.0F} : new float[]{0.0F, 180.0F};
            for (float turn : turns) {
                pose.pushPose();
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(turn));
                pose.translate(1.9F, -12.9F, 0.0F);
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(turn < 0.0F ? this.open + 7.0F : this.open - 5.0F));
                pose.translate(-1.9F, 12.9F, 0.0F);
                ChairMesh.draw(pose, out, "finger", glow, light, argb);
                pose.popPose();
            }
            pose.popPose();
        }
    }
}
