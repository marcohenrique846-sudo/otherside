package com.marco.otherside.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.68.0: a model made of Blockbench meshes (not cubes), as written by {@code tools/mit_mesh_export.js}: bones with a pivot
 * and a parent, each with its quads (four corners of x, y, z in pixels and u, v in 0..1) in the rest pose, y up and the face
 * looking to -Z. A pose turns bones round their pivots (Z, then Y, then X, as Blockbench does) and moves them; children follow.
 * <p>Loaded once from the resources the first time it is drawn (and again after a resource reload).
 */
public final class BlockbenchMesh {

    /** One bone: its parent's index (-1: none), its pivot, and its quads (20 floats each: 4 x (x, y, z, u, v)). */
    public record Bone(String name, int parent, float px, float py, float pz, float[] quads) {
    }

    /** A pose: per bone, a turn (radians, x y z) and a move (pixels). */
    public static final class Pose {
        public final float[] rot;
        public final float[] move;

        public Pose(int bones) {
            this.rot = new float[bones * 3];
            this.move = new float[bones * 3];
        }

        public void rotate(int bone, float x, float y, float z) {
            if (bone < 0) {
                return;
            }
            this.rot[bone * 3] += x;
            this.rot[bone * 3 + 1] += y;
            this.rot[bone * 3 + 2] += z;
        }

        public void move(int bone, float x, float y, float z) {
            if (bone < 0) {
                return;
            }
            this.move[bone * 3] += x;
            this.move[bone * 3 + 1] += y;
            this.move[bone * 3 + 2] += z;
        }
    }

    private static final Map<ResourceLocation, BlockbenchMesh> CACHE = new HashMap<>();

    public final List<Bone> bones;
    private final Map<String, Integer> index = new HashMap<>();
    /** The lowest corner (pixels): the feet. */
    public final float minY;
    public final float maxY;

    private BlockbenchMesh(List<Bone> bones) {
        this.bones = bones;
        float lo = Float.MAX_VALUE;
        float hi = -Float.MAX_VALUE;
        for (int i = 0; i < bones.size(); i++) {
            this.index.put(bones.get(i).name(), i);
            float[] q = bones.get(i).quads();
            for (int k = 1; k < q.length; k += 5) {
                lo = Math.min(lo, q[k]);
                hi = Math.max(hi, q[k]);
            }
        }
        this.minY = lo == Float.MAX_VALUE ? 0.0F : lo;
        this.maxY = hi == -Float.MAX_VALUE ? 0.0F : hi;
    }

    /** The bone called {@code name}, or -1. */
    public int bone(String name) {
        return this.index.getOrDefault(name, -1);
    }

    public Pose pose() {
        return new Pose(this.bones.size());
    }

    /** The mesh at {@code assets/<ns>/mesh/<path>.json} (cached; null if it cannot be read). */
    public static BlockbenchMesh get(ResourceLocation id) {
        return CACHE.computeIfAbsent(id, BlockbenchMesh::load);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    /** Reads a mesh from JSON (kept public for the tests, which read the file straight from the jar). */
    public static BlockbenchMesh parse(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        JsonArray bones = root.getAsJsonArray("bones");
        java.util.ArrayList<Bone> out = new java.util.ArrayList<>(bones.size());
        for (JsonElement e : bones) {
            JsonObject b = e.getAsJsonObject();
            JsonArray pivot = b.getAsJsonArray("pivot");
            JsonArray quads = b.getAsJsonArray("quads");
            float[] q = new float[quads.size() * 20];
            int n = 0;
            for (JsonElement quad : quads) {
                for (JsonElement v : quad.getAsJsonArray()) {
                    q[n++] = v.getAsFloat();
                }
            }
            out.add(new Bone(b.get("name").getAsString(), b.get("parent").getAsInt(),
                    pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat(), q));
        }
        return new BlockbenchMesh(List.copyOf(out));
    }

    private static BlockbenchMesh load(ResourceLocation id) {
        ResourceLocation file = id.withPath(p -> "mesh/" + p + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            return parse(reader);
        } catch (Exception e) {
            OtherSide.LOGGER.warn("Could not read the mesh {}", file, e);
            return null;
        }
    }

    /** The matrices of the bones in {@code pose} (model space, pixels). */
    public Matrix4f[] matrices(Pose pose) {
        Matrix4f[] out = new Matrix4f[this.bones.size()];
        for (int i = 0; i < out.length; i++) {
            Bone b = this.bones.get(i);
            Matrix4f m = b.parent() >= 0 ? new Matrix4f(out[b.parent()]) : new Matrix4f();
            float rx = pose.rot[i * 3];
            float ry = pose.rot[i * 3 + 1];
            float rz = pose.rot[i * 3 + 2];
            m.translate(pose.move[i * 3], pose.move[i * 3 + 1], pose.move[i * 3 + 2]);
            if (rx != 0.0F || ry != 0.0F || rz != 0.0F) {
                m.translate(b.px(), b.py(), b.pz());
                m.rotateZYX(rz, ry, rx);
                m.translate(-b.px(), -b.py(), -b.pz());
            }
            out[i] = m;
        }
        return out;
    }

    /** Draws the mesh in {@code pose}; the pose stack is in pixels with y up. */
    public void render(PoseStack stack, VertexConsumer consumer, Pose pose, int light, int overlay, int color) {
        this.render(stack, consumer, pose, light, overlay, color, false);
    }

    /**
     * Draws the mesh in {@code pose}. {@code flat} (1.70.0): every face lit alike, as if it faced the sky (no side darker than
     * another: the model looks as it does in Blockbench, without shading).
     */
    public void render(PoseStack stack, VertexConsumer consumer, Pose pose, int light, int overlay, int color, boolean flat) {
        Matrix4f[] mats = this.matrices(pose);
        Matrix4f base = stack.last().pose();
        Matrix3f baseNormal = stack.last().normal();
        Matrix4f m = new Matrix4f();
        Vector3f[] c = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        Vector3f a = new Vector3f();
        Vector3f b = new Vector3f();
        Vector3f n = new Vector3f();
        for (int i = 0; i < mats.length; i++) {
            float[] q = this.bones.get(i).quads();
            if (q.length == 0) {
                continue;
            }
            base.mul(mats[i], m);
            for (int k = 0; k < q.length; k += 20) {
                for (int v = 0; v < 4; v++) {
                    int o = k + v * 5;
                    mats[i].transformPosition(q[o], q[o + 1], q[o + 2], c[v]);
                }
                // the face's normal from its corners (model space), then into the view
                c[2].sub(c[0], a);
                c[3].sub(c[1], b);
                if (b.lengthSquared() < 1.0E-8F) {
                    c[2].sub(c[1], b);
                }
                a.cross(b, n);
                if (flat || n.lengthSquared() < 1.0E-10F) {
                    n.set(0.0F, 1.0F, 0.0F);
                }
                n.normalize();
                baseNormal.transform(n);
                for (int v = 0; v < 4; v++) {
                    int o = k + v * 5;
                    Vector3f p = m.transformPosition(q[o], q[o + 1], q[o + 2], c[v]);
                    consumer.addVertex(p.x, p.y, p.z).setColor(color).setUv(q[o + 3], q[o + 4]).setOverlay(overlay).setLight(light)
                            .setNormal(n.x, n.y, n.z);
                }
            }
        }
    }
}
