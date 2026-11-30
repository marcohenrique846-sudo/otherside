package com.marco.otherside.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.70.0: animations made in Blockbench for a {@link BlockbenchMesh}, baked by {@code tools/mit_animations_170.js} into
 * {@code assets/<ns>/mesh/<name>_anim.json}: per animation, its frames (20 a second, one per game tick), whether it loops, and
 * per animated bone its turn (radians, x y z, the bone's Euler angles as Blockbench shows them) and move (pixels) at each
 * frame. Playing one adds it to a pose, lerped between frames; animations played together add up, as in Blockbench.
 */
public final class MeshAnimation {

    /** One animated bone's channels (3 floats a frame; {@code pos} may be null). */
    private record Channel(String bone, float[] rot, float[] pos) {
    }

    /** One animation. */
    public static final class Clip {
        public final String name;
        public final int frames;
        public final boolean loop;
        private final List<Channel> channels;

        Clip(String name, int frames, boolean loop, List<Channel> channels) {
            this.name = name;
            this.frames = frames;
            this.loop = loop;
            this.channels = channels;
        }

        /** Its length in ticks. */
        public float length() {
            return this.frames - 1;
        }

        /** Whether it moves {@code bone}. */
        public boolean animates(String bone) {
            return this.channels.stream().anyMatch(c -> c.bone().equals(bone));
        }

        /**
         * Adds the animation at {@code tick} (wrapped if it loops, else held at its ends) to {@code pose}, times
         * {@code weight}.
         */
        public void apply(BlockbenchMesh mesh, BlockbenchMesh.Pose pose, float tick, float weight) {
            this.apply(mesh, pose, tick, weight, null);
        }

        /** The same, but only moving the bones {@code which} accepts (null: all of them). */
        public void apply(BlockbenchMesh mesh, BlockbenchMesh.Pose pose, float tick, float weight,
                          java.util.function.Predicate<String> which) {
            if (this.frames <= 0 || weight == 0.0F) {
                return;
            }
            float last = this.frames - 1;
            float t = this.loop && last > 0.0F ? tick - (float) Math.floor(tick / last) * last : Mth.clamp(tick, 0.0F, last);
            int f0 = Math.min((int) t, this.frames - 1);
            int f1 = Math.min(f0 + 1, this.frames - 1);
            float k = t - f0;
            for (Channel c : this.channels) {
                int b = mesh.bone(c.bone());
                if (b < 0 || which != null && !which.test(c.bone())) {
                    continue;
                }
                pose.rotate(b, lerp(c.rot(), f0, f1, k, 0) * weight, lerp(c.rot(), f0, f1, k, 1) * weight,
                        lerp(c.rot(), f0, f1, k, 2) * weight);
                if (c.pos() != null) {
                    pose.move(b, lerp(c.pos(), f0, f1, k, 0) * weight, lerp(c.pos(), f0, f1, k, 1) * weight,
                            lerp(c.pos(), f0, f1, k, 2) * weight);
                }
            }
        }

        private static float lerp(float[] v, int f0, int f1, float k, int axis) {
            return Mth.lerp(k, v[f0 * 3 + axis], v[f1 * 3 + axis]);
        }
    }

    private static final Map<ResourceLocation, MeshAnimation> CACHE = new HashMap<>();
    private static final MeshAnimation EMPTY = new MeshAnimation(Map.of());

    private final Map<String, Clip> clips;

    private MeshAnimation(Map<String, Clip> clips) {
        this.clips = clips;
    }

    /** The animation called {@code name}, or null. */
    public Clip clip(String name) {
        return this.clips.get(name);
    }

    public java.util.Set<String> names() {
        return this.clips.keySet();
    }

    /** The animations of the mesh {@code id} ({@code mesh/<path>_anim.json}; cached, empty if it cannot be read). */
    public static MeshAnimation get(ResourceLocation id) {
        return CACHE.computeIfAbsent(id, MeshAnimation::load);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    /** Reads the animations from JSON (public for the tests). */
    public static MeshAnimation parse(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        Map<String, Clip> clips = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("animations").entrySet()) {
            JsonObject a = e.getValue().getAsJsonObject();
            int frames = a.get("frames").getAsInt();
            List<Channel> channels = new ArrayList<>();
            for (Map.Entry<String, JsonElement> b : a.getAsJsonObject("bones").entrySet()) {
                JsonObject o = b.getValue().getAsJsonObject();
                float[] rot = floats(o.getAsJsonArray("rot"), frames);
                float[] pos = o.has("pos") ? floats(o.getAsJsonArray("pos"), frames) : null;
                channels.add(new Channel(b.getKey(), rot, pos));
            }
            clips.put(e.getKey(), new Clip(e.getKey(), frames, a.get("loop").getAsBoolean(), List.copyOf(channels)));
        }
        return new MeshAnimation(Map.copyOf(clips));
    }

    private static float[] floats(JsonArray a, int frames) {
        float[] out = new float[frames * 3];
        for (int i = 0; i < Math.min(out.length, a.size()); i++) {
            out[i] = a.get(i).getAsFloat();
        }
        return out;
    }

    private static MeshAnimation load(ResourceLocation id) {
        ResourceLocation file = id.withPath(p -> "mesh/" + p + "_anim.json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            return parse(reader);
        } catch (Exception e) {
            OtherSide.LOGGER.warn("Could not read the mesh animations {}", file, e);
            return EMPTY;
        }
    }
}
