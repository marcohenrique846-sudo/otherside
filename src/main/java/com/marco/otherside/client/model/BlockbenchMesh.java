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
 * and a parent, each with its quads (four corners of x, y, z in pixels and u, v in 0..1), y up and the face looking to -Z. A
 * pose turns bones round their pivots (Z, then Y, then X, as Blockbench does) and moves them; children follow.
 * <p>1.74.0 (the armoured angel, {@code tools/angel_export_174.js}): a bone may have a turn it rests at (its quads are then
 * in the bind space, every turn undone, and a pose adds to the rest turn, as Blockbench's animations do), and "glow" quads,
 * drawn again to shine.
 * <p>Loaded once from the resources the first time it is drawn (and again after a resource reload).
 */
public final class BlockbenchMesh {

    /**
     * One bone: its parent's index (-1: none), its pivot, its rest turn (radians), and its quads and glowing quads (20 floats
     * each: 4 x (x, y, z, u, v)).
     */
    public record Bone(String name, int parent, float px, float py, float pz, float rx, float ry, float rz, float[] quads,
                       float[] glow) {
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

    /** Per bone, each quad's normal in the bind space (3 floats), for its quads and its glowing ones. */
    private final float[][] normals;
    private final float[][] glowNormals;

    private BlockbenchMesh(List<Bone> bones) {
        this.bones = bones;
        this.normals = new float[bones.size()][];
        this.glowNormals = new float[bones.size()][];
        for (int i = 0; i < bones.size(); i++) {
            this.normals[i] = normals(bones.get(i).quads());
            this.glowNormals[i] = normals(bones.get(i).glow());
        }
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

    private static float[] normals(float[] q) {
        float[] out = new float[q.length / 20 * 3];
        Vector3f a = new Vector3f();
        Vector3f b = new Vector3f();
        for (int k = 0, n = 0; k < q.length; k += 20, n += 3) {
            a.set(q[k + 10] - q[k], q[k + 11] - q[k + 1], q[k + 12] - q[k + 2]);
            b.set(q[k + 15] - q[k + 5], q[k + 16] - q[k + 6], q[k + 17] - q[k + 7]);
            if (b.lengthSquared() < 1.0E-8F) {
                b.set(q[k + 10] - q[k + 5], q[k + 11] - q[k + 6], q[k + 12] - q[k + 7]);
            }
            a.cross(b);
            if (a.lengthSquared() < 1.0E-10F) {
                a.set(0.0F, 1.0F, 0.0F);
            }
            a.normalize();
            out[n] = a.x;
            out[n + 1] = a.y;
            out[n + 2] = a.z;
        }
        return out;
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
            JsonArray rest = b.has("rot") ? b.getAsJsonArray("rot") : null;
            out.add(new Bone(b.get("name").getAsString(), b.get("parent").getAsInt(),
                    pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat(),
                    rest == null ? 0.0F : rest.get(0).getAsFloat(), rest == null ? 0.0F : rest.get(1).getAsFloat(),
                    rest == null ? 0.0F : rest.get(2).getAsFloat(), quads(b.getAsJsonArray("quads")),
                    quads(b.has("glow") ? b.getAsJsonArray("glow") : new JsonArray())));
        }
        return new BlockbenchMesh(List.copyOf(out));
    }

    private static float[] quads(JsonArray quads) {
        float[] q = new float[quads.size() * 20];
        int n = 0;
        for (JsonElement quad : quads) {
            for (JsonElement v : quad.getAsJsonArray()) {
                q[n++] = v.getAsFloat();
            }
        }
        return q;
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
            float rx = b.rx() + pose.rot[i * 3];
            float ry = b.ry() + pose.rot[i * 3 + 1];
            float rz = b.rz() + pose.rot[i * 3 + 2];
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
        this.draw(stack, consumer, this.matrices(pose), null, false, light, overlay, color, flat ? 1.0F : 0.0F);
    }

    /**
     * Draws the quads of the bones, placed by {@code mats} (from {@link #matrices}), or only the glowing ones
     * ({@code glowing}), leaving out the bones {@code hidden} (null: none). {@code upward}: how far every face is lit as if
     * it looked at the sky (0: by its own normal; 1: all alike).
     */
    public void draw(PoseStack stack, VertexConsumer consumer, Matrix4f[] mats, boolean[] hidden, boolean glowing, int light,
                     int overlay, int color, float upward) {
        Matrix4f base = stack.last().pose();
        Matrix3f baseNormal = stack.last().normal();
        Matrix4f m = new Matrix4f();
        for (int i = 0; i < mats.length; i++) {
            Bone bone = this.bones.get(i);
            float[] q = glowing ? bone.glow() : bone.quads();
            if (q.length == 0 || hidden != null && hidden[i]) {
                continue;
            }
            base.mul(mats[i], m);
            emit(consumer, m, mats[i], baseNormal, q, glowing ? this.glowNormals[i] : this.normals[i], light, overlay, color, upward);
        }
    }

    /**
     * One bone alone, with nothing turning it, its pivot at the pose stack's origin (a thrown sword: its quads are upright
     * round the grip it hangs from).
     */
    public void drawLoose(PoseStack stack, VertexConsumer consumer, int index, boolean glowing, int light, int overlay, int color) {
        if (index < 0) {
            return;
        }
        Bone bone = this.bones.get(index);
        Matrix4f own = new Matrix4f().translate(-bone.px(), -bone.py(), -bone.pz());
        Matrix4f m = new Matrix4f(stack.last().pose()).mul(own);
        emit(consumer, m, own, stack.last().normal(), glowing ? bone.glow() : bone.quads(),
                glowing ? this.glowNormals[index] : this.normals[index], light, overlay, color, 0.0F);
    }

    private static void emit(VertexConsumer consumer, Matrix4f m, Matrix4f model, Matrix3f baseNormal, float[] q, float[] normals,
                             int light, int overlay, int color, float upward) {
        Vector3f p = new Vector3f();
        Vector3f n = new Vector3f();
        for (int k = 0, f = 0; k < q.length; k += 20, f += 3) {
            // the face's normal: turned with its bone, then into the view
            if (upward >= 1.0F) {
                n.set(0.0F, 1.0F, 0.0F);
            } else {
                model.transformDirection(n.set(normals[f], normals[f + 1], normals[f + 2])).normalize();
                if (upward > 0.0F) {
                    n.mul(1.0F - upward).add(0.0F, upward, 0.0F).normalize();
                }
            }
            baseNormal.transform(n);
            for (int v = 0; v < 4; v++) {
                int o = k + v * 5;
                m.transformPosition(q[o], q[o + 1], q[o + 2], p);
                // (all at once: the buffer's quick way of writing a vertex, which matters with thousands of them)
                consumer.addVertex(p.x, p.y, p.z, color, q[o + 3], q[o + 4], overlay, light, n.x, n.y, n.z);
            }
        }
    }
}
