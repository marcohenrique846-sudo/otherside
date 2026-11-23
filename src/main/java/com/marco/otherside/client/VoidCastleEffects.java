package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SilhouetteEntity;
import com.marco.otherside.world.VoidCastle;
import com.marco.otherside.worldgen.castle.CastlePlan;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * How the Void Castle looks (1.47.0): the Overworld's sky, but instead of its flat layer of clouds, great heaps of cloud
 * that wheel slowly round the castle in rings, some high over its spires and some low under the island. While The
 * Silhouette fights they darken and wheel faster, and lightning lights them from within. In the arena, motes of ash and
 * soul fire drift.
 */
public class VoidCastleEffects extends DimensionSpecialEffects.OverworldEffects {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_castle");
    private static final ResourceLocation PUFF = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/void_cloud.png");
    /** Radians per tick the clouds wheel round at rest. */
    public static final float CALM_SPIN = 0.0009F;
    public static final float STORM_SPIN = 0.0045F;

    /** A heap of cloud: where round the castle it is (angle, radius, height) and its puffs. */
    private record Heap(float angle, float radius, float y, float drift, float[] puffs) {
    }

    private static final List<Heap> HEAPS = new ArrayList<>();
    /** How stormy the sky is (0 calm → 1 while he fights), eased toward the target. */
    private static float storm;
    private static float stormBefore;
    private static float spin;
    private static float spinBefore;

    static {
        RandomSource r = RandomSource.create(47_000L);
        // two rings above (one close round the towers, one wide) and one below the island
        build(r, 26, 120.0F, 70.0F, CastlePlan.F + 95.0F, 30.0F);
        build(r, 34, 220.0F, 90.0F, CastlePlan.F + 70.0F, 50.0F);
        build(r, 20, 160.0F, 70.0F, CastlePlan.F - 70.0F, 25.0F);
    }

    private static void build(RandomSource r, int count, float radius, float spread, float y, float ySpread) {
        for (int i = 0; i < count; i++) {
            float angle = (float) (Math.PI * 2.0D * (i + r.nextFloat() * 0.6F) / count);
            int n = 7 + r.nextInt(8);
            float[] puffs = new float[n * 4];
            float size = 14.0F + r.nextFloat() * 10.0F;
            for (int p = 0; p < n; p++) {
                // a heap: wide and flat at the bottom, rounded on top
                float a = r.nextFloat() * Mth.TWO_PI;
                float d = r.nextFloat() * size * 1.4F;
                puffs[p * 4] = Mth.cos(a) * d;
                puffs[p * 4 + 1] = r.nextFloat() * size * 0.5F * (1.0F - d / (size * 1.6F));
                puffs[p * 4 + 2] = Mth.sin(a) * d * 0.7F;
                puffs[p * 4 + 3] = size * (0.6F + r.nextFloat() * 0.6F);
            }
            HEAPS.add(new Heap(angle, radius + (r.nextFloat() - 0.5F) * spread, y + (r.nextFloat() - 0.5F) * ySpread,
                    0.6F + r.nextFloat() * 0.8F, puffs));
        }
    }

    public VoidCastleEffects() {
        super();
    }

    /** Client tick: the storm follows The Silhouette; the arena's motes. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.dimension() != VoidCastle.LEVEL) {
            return;
        }
        boolean fighting = !mc.level.getEntitiesOfClass(SilhouetteEntity.class, mc.player.getBoundingBox().inflate(160.0D),
                s -> !s.isInvisible() || s.getAttackState() == SilhouetteEntity.STATE_ARRIVING).isEmpty();
        stormBefore = storm;
        storm += ((fighting ? 1.0F : 0.0F) - storm) * 0.02F;
        spinBefore = spin;
        spin += Mth.lerp(storm, CALM_SPIN, STORM_SPIN);
        if (CastlePlan.inArena(mc.player.getX(), mc.player.getY() + 0.1D, mc.player.getZ()) && ParticleSettings.amount() > 0.0F) {
            RandomSource r = mc.level.random;
            for (int n = 0; n < 2 + (int) (storm * 4.0F); n++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double d = r.nextDouble() * (CastlePlan.ARENA_R - 1.0D);
                double x = CastlePlan.ARENA_X + 0.5D + Math.cos(a) * d;
                double z = CastlePlan.ARENA_Z + 0.5D + Math.sin(a) * d;
                double y = CastlePlan.F + 0.2D + r.nextDouble() * 10.0D;
                if (r.nextInt(3) == 0) {
                    mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0.0D, 0.01D, 0.0D);
                } else if (r.nextInt(2) == 0) {
                    mc.level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0.0D, 0.0D, 0.0D);
                } else {
                    // ash swept round the arena by the wind
                    mc.level.addParticle(ParticleTypes.ASH, x, y, z, -Math.sin(a) * 0.1D, 0.0D, Math.cos(a) * 0.1D);
                }
            }
        }
    }

    /** How stormy the castle's sky is now (0 calm, 1 while he fights). */
    public static float storm(float partial) {
        return Mth.lerp(partial, stormBefore, storm);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX, double camY, double camZ,
                                Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        float st = storm(partialTick);
        float turn = Mth.lerp(partialTick, spinBefore, spin);
        Vec3 tint = level.getCloudColor(partialTick);
        float flash = level.getSkyFlashTime() > 0 ? 0.6F : 0.0F;
        float dark = Mth.lerp(st, 1.0F, 0.42F);
        float r = Mth.clamp((float) tint.x * dark + flash, 0.0F, 1.0F);
        float g = Mth.clamp((float) tint.y * dark + flash, 0.0F, 1.0F);
        float b = Mth.clamp((float) tint.z * Mth.lerp(st, 1.0F, 0.55F) + flash * 1.1F, 0.0F, 1.0F);

        // every puff, farthest first so the nearer ones are laid over them
        List<float[]> puffs = new ArrayList<>(700);
        for (Heap h : HEAPS) {
            float a = h.angle + turn * h.drift;
            float cx = CastlePlan.ARENA_X + Mth.cos(a) * h.radius;
            float cz = CastlePlan.ARENA_Z + Mth.sin(a) * h.radius;
            float bob = Mth.sin((ticks + partialTick) * 0.004F + h.angle * 3.0F) * 3.0F;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            for (int p = 0; p < h.puffs.length; p += 4) {
                float ox = h.puffs[p] * ca - h.puffs[p + 2] * sa;
                float oz = h.puffs[p] * sa + h.puffs[p + 2] * ca;
                float x = (float) (cx + ox - camX);
                float y = (float) (h.y + bob + h.puffs[p + 1] - camY);
                float z = (float) (cz + oz - camZ);
                float shade = 0.78F + 0.22F * Mth.clamp(h.puffs[p + 1] / 10.0F, 0.0F, 1.0F); // lighter on top
                puffs.add(new float[]{x, y, z, h.puffs[p + 3], x * x + y * y + z * z, shade});
            }
        }
        puffs.sort((p1, p2) -> Float.compare(p2[4], p1[4]));

        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFF);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] p : puffs) {
            float s = p[3];
            float dist = Mth.sqrt(p[4]);
            float alpha = 0.85F * Mth.clamp((560.0F - dist) / 160.0F, 0.0F, 1.0F) * Mth.clamp((dist - 6.0F) / 20.0F, 0.0F, 1.0F);
            if (alpha <= 0.01F) {
                continue;
            }
            float lx = left.x() * s;
            float ly = left.y() * s;
            float lz = left.z() * s;
            float ux = up.x() * s;
            float uy = up.y() * s;
            float uz = up.z() * s;
            float cr = r * p[5];
            float cg = g * p[5];
            float cb = b * p[5];
            buf.addVertex(p[0] + lx - ux, p[1] + ly - uy, p[2] + lz - uz).setUv(0.0F, 1.0F).setColor(cr, cg, cb, alpha);
            buf.addVertex(p[0] - lx - ux, p[1] - ly - uy, p[2] - lz - uz).setUv(1.0F, 1.0F).setColor(cr, cg, cb, alpha);
            buf.addVertex(p[0] - lx + ux, p[1] - ly + uy, p[2] - lz + uz).setUv(1.0F, 0.0F).setColor(cr, cg, cb, alpha);
            buf.addVertex(p[0] + lx + ux, p[1] + ly + uy, p[2] + lz + uz).setUv(0.0F, 0.0F).setColor(cr, cg, cb, alpha);
        }
        var mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
        return true;
    }

    /** Where a heap is now (GameTests and the demo): its centre after {@code ticks} of calm. */
    public static Vec3 heapAt(int index, float turned) {
        Heap h = HEAPS.get(index);
        float a = h.angle + turned * h.drift;
        return new Vec3(CastlePlan.ARENA_X + Mth.cos(a) * h.radius, h.y, CastlePlan.ARENA_Z + Mth.sin(a) * h.radius);
    }

    public static int heaps() {
        return HEAPS.size();
    }
}
