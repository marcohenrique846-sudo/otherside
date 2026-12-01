package com.marco.otherside.client.colossus;

import com.marco.otherside.OtherSide;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusShape;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.world.ColossusIsle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 1.79.0: what the colossus carries about it: the white light of its eyes, stones and dust crumbling from under it, rings
 * of dust and flying rubble where a foot comes down, pale motes drifting round it, banks of mist about its feet and belly,
 * and a flock of birds wheeling over the great tree.
 */
public final class ColossusEffects {

    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/effect/colossus_glow.png");
    private static final ResourceLocation MIST = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/effect/colossus_mist.png");
    private static final String[] RUBBLE = {"stone", "andesite", "tuff", "cobblestone", "mossy_cobblestone", "deepslate"};
    private static final int MOST = 700;
    private static final int RING_LASTS = 50;

    /** A stone falling free. */
    private static final class Pebble {
        Vec3 before;
        Vec3 at;
        Vec3 speed;
        float size;
        float turned;
        float turning;
        int age;
        int life;
        int stone;
    }

    private record Ring(Vec3 at, long born) {
    }

    private static final List<Pebble> PEBBLES = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    /** Spots under it, in the trunk's frame, from which stones may fall. */
    private static List<Vec3> ledges;

    private ColossusEffects() {
    }

    /** How many stones are in the air and how many rings of dust spread (for the demo). */
    public static int[] count() {
        return new int[]{PEBBLES.size(), RINGS.size()};
    }

    private static List<Vec3> ledges() {
        if (ledges == null) {
            ColossusShape s = ColossusParts.shape(ColossusParts.BODY);
            List<Vec3> all = new ArrayList<>();
            for (int x = s.minX; x <= s.maxX; x += 3) {
                for (int z = s.minZ; z <= s.maxZ; z += 3) {
                    for (int y = s.minY; y <= 112; y++) {
                        if (s.solid(x, y, z)) {
                            all.add(new Vec3(x + 0.5D, y - 0.4D, z + 0.5D));
                            break;
                        }
                    }
                }
            }
            ledges = all;
        }
        return ledges;
    }

    private static void pebble(Vec3 at, Vec3 speed, float size, int life, RandomSource r) {
        if (PEBBLES.size() >= MOST) {
            return;
        }
        Pebble p = new Pebble();
        p.at = at;
        p.before = at;
        p.speed = speed;
        p.size = size;
        p.turning = (r.nextFloat() - 0.5F) * 0.3F;
        p.life = life;
        p.stone = r.nextInt(RUBBLE.length);
        PEBBLES.add(p);
    }

    /** A foot has come down at {@code foot}: a ring of dust spreads from it and rubble flies. */
    static void footfall(Vec3 foot, RandomSource r) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        RINGS.add(new Ring(foot, mc.level.getGameTime()));
        for (int i = 0; i < 60; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            double d = 18.0D + r.nextDouble() * 14.0D;
            double out = 0.15D + r.nextDouble() * 0.55D;
            pebble(foot.add(Mth.cos(a) * d, 0.5D, Mth.sin(a) * d),
                    new Vec3(Mth.cos(a) * out, 0.5D + r.nextDouble() * 0.9D, Mth.sin(a) * out), 0.4F + r.nextFloat() * r.nextFloat() * 2.4F,
                    60, r);
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null || !ColossusIsle.here(mc.level)) {
            PEBBLES.clear();
            RINGS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        long time = mc.level.getGameTime();
        RandomSource r = mc.level.random;
        for (Iterator<Pebble> it = PEBBLES.iterator(); it.hasNext(); ) {
            Pebble p = it.next();
            p.before = p.at;
            p.speed = p.speed.add(0.0D, -0.05D, 0.0D).scale(0.99D);
            p.at = p.at.add(p.speed);
            p.turned += p.turning;
            if (++p.age > p.life || p.at.y < ColossusWalk.GROUND - 0.5D) {
                it.remove();
            }
        }
        RINGS.removeIf(ring -> time - ring.born() > RING_LASTS || time < ring.born());
        ColossusParts.Posed trunk = ColossusParts.posed(time).get(ColossusParts.BODY);
        // stones and dust crumbling from under it
        List<Vec3> from = ledges();
        for (int i = 0; i < 14 && !from.isEmpty(); i++) {
            Vec3 local = from.get(r.nextInt(from.size()));
            Vec3 at = trunk.toWorld(local.x, local.y, local.z);
            if (at.distanceToSqr(player.position()) > 260.0D * 260.0D) {
                continue;
            }
            if (i < 2) {
                pebble(at, new Vec3(0.0D, -0.1D, 0.0D), 0.35F + r.nextFloat() * r.nextFloat() * 1.7F, 120, r);
            }
            mc.level.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST,
                            (r.nextBoolean() ? Blocks.GRAVEL : Blocks.ANDESITE).defaultBlockState()), true,
                    at.x + r.nextDouble() * 2.0D - 1.0D, at.y, at.z + r.nextDouble() * 2.0D - 1.0D, 0.0D, 0.0D, 0.0D);
        }
        // earth sifting off a lifted foot
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            if (!ColossusWalk.swinging(leg, time)) {
                continue;
            }
            Vec3 foot = ColossusWalk.foot(leg, time);
            if (foot.distanceToSqr(player.position()) > 260.0D * 260.0D) {
                continue;
            }
            for (int i = 0; i < 5; i++) {
                float a = r.nextFloat() * Mth.TWO_PI;
                double d = r.nextDouble() * 24.0D;
                mc.level.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.COARSE_DIRT.defaultBlockState()),
                        true, foot.x + Mth.cos(a) * d, foot.y + 0.3D, foot.z + Mth.sin(a) * d, 0.0D, 0.0D, 0.0D);
            }
            if (r.nextInt(3) == 0) {
                float a = r.nextFloat() * Mth.TWO_PI;
                pebble(foot.add(Mth.cos(a) * 18.0D, 1.0D, Mth.sin(a) * 18.0D), Vec3.ZERO, 0.4F + r.nextFloat(), 80, r);
            }
        }
        // a few pale sparks rising from its eyes
        for (Vec3 eye : ColossusParts.eyes(time)) {
            if (r.nextInt(3) == 0 && eye.distanceToSqr(player.position()) < 220.0D * 220.0D) {
                mc.level.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, eye.x + r.nextDouble() * 6.0D - 3.0D,
                        eye.y + r.nextDouble() * 5.0D - 2.0D, eye.z + r.nextDouble() * 6.0D - 3.0D, 0.0D, 0.05D, 0.0D);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------------------------------------------------------

    static void renderSolid(RenderLevelStageEvent event, ColossusWalk.Frame frame, double time) {
        if (PEBBLES.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer out = buffers.getBuffer(type);
        PoseStack pose = event.getPoseStack();
        TextureAtlasSprite[] sprites = new TextureAtlasSprite[RUBBLE.length];
        for (int i = 0; i < RUBBLE.length; i++) {
            sprites[i] = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/" + RUBBLE[i]));
        }
        for (Pebble p : PEBBLES) {
            Vec3 at = p.before.lerp(p.at, partial);
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            pose.mulPose(new Quaternionf().rotationXYZ(p.turned + p.turning * partial, p.turned * 0.7F, p.turned * 0.4F));
            PoseStack.Pose last = pose.last();
            TextureAtlasSprite t = sprites[p.stone];
            float h = p.size * 0.5F;
            float u1 = t.getU(Math.min(1.0F, p.size * 0.5F));
            float v1 = t.getV(Math.min(1.0F, p.size * 0.5F));
            float[] u = {t.getU0(), t.getU0(), u1, u1};
            float[] v = {t.getV0(), v1, v1, t.getV0()};
            for (Direction d : Direction.values()) {
                float[] c = ColossusMesh.corners(d, -h, -h, -h, h, h, h);
                for (int n = 0; n < 4; n++) {
                    out.addVertex(last, c[n * 3], c[n * 3 + 1], c[n * 3 + 2]).setColor(0xFFC8C8C4).setUv(u[n], v[n])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.pack(0, 15))
                            .setNormal(last, d.getStepX(), d.getStepY(), d.getStepZ());
                }
            }
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    static void renderClear(RenderLevelStageEvent event, ColossusWalk.Frame frame, double time) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack.Pose pose = event.getPoseStack().last();
        Vector3f right = event.getCamera().rotation().transform(new Vector3f(1.0F, 0.0F, 0.0F));
        Vector3f up = event.getCamera().rotation().transform(new Vector3f(0.0F, 1.0F, 0.0F));
        rings(buffers.getBuffer(RenderType.debugQuads()), pose, camera, time);
        birds(buffers.getBuffer(RenderType.debugQuads()), pose, camera, frame, time);
        buffers.endBatch(RenderType.debugQuads());
        RenderType mist = RenderType.entityTranslucentEmissive(MIST);
        mist(buffers.getBuffer(mist), pose, camera, right, up, frame, time);
        buffers.endBatch(mist);
        RenderType glow = RenderType.eyes(GLOW);
        VertexConsumer light = buffers.getBuffer(glow);
        // the eyes' light, breathing
        float breath = 0.85F + 0.15F * Mth.sin((float) (time % 100000.0D) * 0.06F);
        for (Vec3 eye : ColossusParts.eyes(time)) {
            Vec3 toward = camera.subtract(eye).normalize().scale(5.0D);
            Vec3 at = eye.add(toward);
            float far = (float) Mth.clamp(1.0D - (camera.distanceTo(eye) - 200.0D) / 600.0D, 0.35D, 1.0D);
            // (soft enough that the eye itself keeps its shape)
            billboard(light, pose, camera, right, up, at, 13.0F * breath, 0.09F * far, 0.13F * far, 0.17F * far, 1.0F);
            billboard(light, pose, camera, right, up, at, 4.0F, 0.14F * far, 0.17F * far, 0.19F * far, 1.0F);
        }
        motes(light, pose, camera, right, up, frame, time);
        buffers.endBatch(glow);
    }

    private static void billboard(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, Vector3f right, Vector3f up, Vec3 at,
                                  float half, float red, float green, float blue, float alpha) {
        float x = (float) (at.x - camera.x);
        float y = (float) (at.y - camera.y);
        float z = (float) (at.z - camera.z);
        float[][] corners = {{-1, 1, 0, 0}, {-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}};
        for (float[] c : corners) {
            out.addVertex(pose, x + (right.x * c[0] + up.x * c[1]) * half, y + (right.y * c[0] + up.y * c[1]) * half,
                            z + (right.z * c[0] + up.z * c[1]) * half)
                    .setColor(red, green, blue, alpha).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }

    private static void motes(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, Vector3f right, Vector3f up,
                              ColossusWalk.Frame frame, double time) {
        for (int i = 0; i < 260; i++) {
            double a = i * 2.399963D + time * (0.0009D + (i % 7) * 0.00013D);
            double out1 = 70.0D + (i * 37 % 90);
            Vec3 at = frame.toWorld(Math.cos(a) * out1, 70.0D + (i * 53 % 150) + Math.sin(time * 0.013D + i) * 4.0D,
                    -30.0D + Math.sin(a) * (out1 * 1.45D));
            double far = camera.distanceTo(at);
            if (far > 200.0D) {
                continue;
            }
            float shine = (float) ((0.45D + 0.4D * Math.sin(time * 0.05D + i * 1.7D)) * (1.0D - far / 200.0D));
            if (shine > 0.03F) {
                billboard(out, pose, camera, right, up, at, 0.35F + (i % 5) * 0.16F, shine * 0.75F, shine * 0.95F, shine, 1.0F);
            }
        }
    }

    /** Low banks of mist about its feet, and thinner ones drifting beneath its belly. */
    private static void mist(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, Vector3f right, Vector3f up, ColossusWalk.Frame frame,
                             double time) {
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            Vec3 foot = ColossusWalk.foot(leg, time);
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2.0D / 9.0D + time * 0.002D * (i % 2 == 0 ? 1 : -1) + leg.ordinal();
                double d = 26.0D + (i * 7 % 18);
                Vec3 at = new Vec3(foot.x + Math.cos(a) * d, ColossusWalk.GROUND + 2.5D + (i % 3) * 2.0D, foot.z + Math.sin(a) * d);
                puff(out, pose, camera, right, up, at, 9.0F + i % 4 * 2.0F, 0.11F);
            }
        }
        for (int i = 0; i < 10; i++) {
            double a = i * 2.399963D + time * 0.0011D;
            Vec3 at = frame.toWorld(Math.cos(a) * (60.0D + i % 5 * 12.0D), 24.0D + i % 4 * 4.0D, -30.0D + Math.sin(a) * (90.0D + i % 6 * 12.0D));
            puff(out, pose, camera, right, up, at, 20.0F, 0.06F);
        }
    }

    private static void puff(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, Vector3f right, Vector3f up, Vec3 at, float half,
                             float alpha) {
        // (none right before the eyes)
        float near = (float) Mth.clamp((camera.distanceTo(at) - half) / 30.0D, 0.0D, 1.0D);
        if (near > 0.02F) {
            billboard(out, pose, camera, right, up, at, half, 0.66F, 0.69F, 0.70F, alpha * near);
        }
    }

    private static void flat(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, Vec3 at, float r, float g, float b, float a) {
        out.addVertex(pose, (float) (at.x - camera.x), (float) (at.y - camera.y), (float) (at.z - camera.z)).setColor(r, g, b, a);
    }

    private static void rings(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, double time) {
        for (Ring ring : RINGS) {
            float age = (float) Math.max(0.0D, time - ring.born());
            float k = Math.min(1.0F, age / RING_LASTS);
            float grown = 1.0F - (1.0F - k) * (1.0F - k);
            float inner = 20.0F + grown * 34.0F;
            float wide = 5.0F + grown * 9.0F;
            float alpha = 0.55F * (1.0F - k);
            for (int i = 0; i < 40; i++) {
                float a = i * Mth.TWO_PI / 40.0F;
                float b = (i + 1) * Mth.TWO_PI / 40.0F;
                Vec3 base = ring.at().add(0.0D, 0.35D, 0.0D);
                // thickest along its middle, fading to either edge
                for (int half = 0; half < 2; half++) {
                    float from = inner + half * wide * 0.5F;
                    float to = from + wide * 0.5F;
                    float inside = half == 0 ? 0.0F : alpha;
                    float outside = half == 0 ? alpha : 0.0F;
                    flat(out, pose, camera, base.add(Mth.cos(a) * from, 0.0D, Mth.sin(a) * from), 0.62F, 0.6F, 0.55F, inside);
                    flat(out, pose, camera, base.add(Mth.cos(b) * from, 0.0D, Mth.sin(b) * from), 0.62F, 0.6F, 0.55F, inside);
                    flat(out, pose, camera, base.add(Mth.cos(b) * to, half == 0 ? 2.0D * (1.0F - k) : 0.0D, Mth.sin(b) * to), 0.62F, 0.6F,
                            0.55F, outside);
                    flat(out, pose, camera, base.add(Mth.cos(a) * to, half == 0 ? 2.0D * (1.0F - k) : 0.0D, Mth.sin(a) * to), 0.62F, 0.6F,
                            0.55F, outside);
                }
            }
        }
    }

    private static void birds(VertexConsumer out, PoseStack.Pose pose, Vec3 camera, ColossusWalk.Frame frame, double time) {
        for (int i = 0; i < 26; i++) {
            double way = i % 5 == 0 ? -1.0D : 1.0D;
            double a = i * 0.61D + way * time * (0.006D + (i % 4) * 0.0007D);
            double r = 34.0D + (i * 17 % 52);
            double y = 226.0D + (i * 11 % 30) + Math.sin(time * 0.02D + i) * 4.0D;
            Vec3 at = frame.toWorld(10.0D + Math.cos(a) * r, y, -52.0D + Math.sin(a) * r);
            if (camera.distanceToSqr(at) > 320.0D * 320.0D) {
                continue;
            }
            Vec3 ahead = frame.toWorld(10.0D + Math.cos(a + way * 0.03D) * r, y, -52.0D + Math.sin(a + way * 0.03D) * r).subtract(at)
                    .normalize();
            Vec3 side = new Vec3(-ahead.z, 0.0D, ahead.x);
            double flap = Math.sin(time * 0.45D + i * 2.1D) * 1.1D;
            for (int s = -1; s <= 1; s += 2) {
                Vec3 tip = at.add(side.scale(s * 2.4D)).add(0.0D, flap, 0.0D).subtract(ahead.scale(0.7D));
                flat(out, pose, camera, at.add(ahead.scale(0.9D)), 0.07F, 0.08F, 0.09F, 0.95F);
                flat(out, pose, camera, tip, 0.07F, 0.08F, 0.09F, 0.95F);
                flat(out, pose, camera, at.subtract(ahead.scale(0.4D)), 0.07F, 0.08F, 0.09F, 0.95F);
                flat(out, pose, camera, at.subtract(ahead.scale(0.4D)), 0.07F, 0.08F, 0.09F, 0.95F);
            }
        }
    }
}
