package com.marco.otherside.client.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.85.0: the Rebirth Core's robot, a mechanical heart on two bird-like legs, modelled in Blockbench
 * ({@code blockbench/rebirth_heart.bbmodel}) and read from {@code robot/rebirth_heart.json} (written by
 * {@code tools/heart_185_export.js}). Its legs walk, its heart beats, its veins and eye shine in the dark.
 */
final class HeartModel {

    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/rebirth_heart.png");
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "robot/rebirth_heart.json");
    /** A model unit in blocks: the whole robot about 0.6 tall. */
    static final float UNIT = 0.0154F;

    private record Cube(float[] from, float[] to, float[] origin, float[] rotation, float[][] uv) {
    }

    private record Part(String name, float[] pivot, float[] rotation, List<Cube> cubes, List<Part> children) {
    }

    private static final String[] FACES = {"north", "south", "east", "west", "up", "down"};
    private static List<Part> parts;
    private static float texture = 64.0F;

    private HeartModel() {
    }

    private static float[] floats(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = a.get(i).getAsFloat();
        }
        return out;
    }

    private static Part part(JsonObject o) {
        List<Cube> cubes = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("cubes")) {
            JsonObject c = e.getAsJsonObject();
            float[][] uv = new float[6][];
            for (int i = 0; i < 6; i++) {
                uv[i] = floats(c.getAsJsonObject("uv").get(FACES[i]));
            }
            cubes.add(new Cube(floats(c.get("from")), floats(c.get("to")), floats(c.get("origin")), floats(c.get("rotation")), uv));
        }
        List<Part> children = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("children")) {
            children.add(part(e.getAsJsonObject()));
        }
        return new Part(o.get("name").getAsString(), floats(o.get("pivot")), floats(o.get("rotation")), cubes, children);
    }

    private static List<Part> parts() {
        if (parts == null) {
            parts = new ArrayList<>();
            try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(MODEL)) {
                JsonObject o = JsonParser.parseReader(reader).getAsJsonObject();
                texture = o.getAsJsonArray("texture").get(0).getAsFloat();
                for (JsonElement e : o.getAsJsonArray("parts")) {
                    parts.add(part(e.getAsJsonObject()));
                }
            } catch (Exception e) {
                OtherSide.LOGGER.error("The Rebirth robot's model could not be read", e);
            }
        }
        return parts;
    }

    /**
     * Draws it standing at the pose's origin, facing -z. {@code walk} and {@code speed} are the walk animation's,
     * {@code time} drives the beat.
     */
    static void render(PoseStack pose, VertexConsumer buffer, int light, float walk, float speed, float time) {
        pose.pushPose();
        pose.scale(UNIT, UNIT, UNIT);
        pose.translate(0.0F, 0.5F + Math.abs(Mth.sin(walk * 1.8F)) * 1.4F * speed, 0.0F);
        for (Part part : parts()) {
            draw(part, pose, buffer, light, walk * 1.8F, speed, time);
        }
        pose.popPose();
    }

    private static void rotate(PoseStack pose, float x, float y, float z) {
        if (z != 0.0F) {
            pose.mulPose(Axis.ZP.rotationDegrees(z));
        }
        if (y != 0.0F) {
            pose.mulPose(Axis.YP.rotationDegrees(y));
        }
        if (x != 0.0F) {
            pose.mulPose(Axis.XP.rotationDegrees(x));
        }
    }

    private static void draw(Part part, PoseStack pose, VertexConsumer buffer, int light, float walk, float speed, float time) {
        float[] p = part.pivot();
        float phase = part.name().endsWith("_r") ? walk + Mth.PI : walk;
        float swing = 0.0F;
        float scale = 1.0F;
        if (part.name().startsWith("leg_")) {
            swing = Mth.sin(phase) * 30.0F * speed;
        } else if (part.name().startsWith("shin_")) {
            swing = Math.max(0.0F, Mth.cos(phase)) * 28.0F * speed;
        } else if (part.name().startsWith("foot_")) {
            // the foot stays flat: it undoes the leg's and the shin's turns
            swing = -(Mth.sin(phase) * 30.0F + Math.max(0.0F, Mth.cos(phase)) * 28.0F) * speed;
        } else if (part.name().equals("heart")) {
            // lub-dub: two swellings close together, then rest
            float beat = (time % 16.0F) / 16.0F;
            scale = 1.0F + 0.07F * bump(beat, 0.08F) + 0.045F * bump(beat, 0.28F);
        }
        pose.pushPose();
        pose.translate(p[0], p[1], p[2]);
        rotate(pose, part.rotation()[0] + swing, part.rotation()[1], part.rotation()[2]);
        pose.scale(scale, scale, scale);
        pose.translate(-p[0], -p[1], -p[2]);
        for (Cube cube : part.cubes()) {
            cube(cube, pose, buffer, light);
        }
        for (Part child : part.children()) {
            draw(child, pose, buffer, light, walk, speed, time);
        }
        pose.popPose();
    }

    private static float bump(float t, float at) {
        float d = Math.abs(t - at) / 0.09F;
        return d >= 1.0F ? 0.0F : 1.0F - d * d;
    }

    private static void cube(Cube c, PoseStack pose, VertexConsumer buffer, int light) {
        float[] o = c.origin();
        float[] r = c.rotation();
        pose.pushPose();
        if (r[0] != 0.0F || r[1] != 0.0F || r[2] != 0.0F) {
            pose.translate(o[0], o[1], o[2]);
            rotate(pose, r[0], r[1], r[2]);
            pose.translate(-o[0], -o[1], -o[2]);
        }
        float x0 = c.from()[0], y0 = c.from()[1], z0 = c.from()[2];
        float x1 = c.to()[0], y1 = c.to()[1], z1 = c.to()[2];
        PoseStack.Pose at = pose.last();
        quad(at, buffer, c.uv()[0], light, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(at, buffer, c.uv()[1], light, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(at, buffer, c.uv()[2], light, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(at, buffer, c.uv()[3], light, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(at, buffer, c.uv()[4], light, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(at, buffer, c.uv()[5], light, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        pose.popPose();
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float[] uv, int light, float nx, float ny, float nz, float... v) {
        // (the atlas's tiles 4, 5, 7 and 10 are the veins, the lens and the sparks: they shine)
        int tile = (int) (uv[0] / 16) + 4 * (int) (uv[1] / 16);
        int lit = tile == 4 || tile == 5 || tile == 7 || tile == 10 ? LightTexture.FULL_BRIGHT : light;
        float[] t = {uv[0], uv[1], uv[0], uv[3], uv[2], uv[3], uv[2], uv[1]};
        for (int i = 0; i < 4; i++) {
            buffer.addVertex(pose, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).setColor(-1).setUv(t[i * 2] / texture, t[i * 2 + 1] / texture)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(pose, nx, ny, nz);
        }
    }

    static RenderType type() {
        return RenderType.entityCutoutNoCull(TEXTURE);
    }
}
