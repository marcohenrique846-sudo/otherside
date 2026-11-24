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

import java.util.ArrayList;
import java.util.List;

/**
 * How the Void Castle looks (1.47.0; square clouds in a vortex since 1.48.0): the Overworld's sky, but instead of its flat layer
 * of clouds, blocky clouds (flat boxes, like the game's own) in spiral arms wheeling round an open eye over the castle, a thick
 * ring of them round it; and a sparser ring low under the island. While The Silhouette fights they darken and wheel faster,
 * and lightning lights them from within. In the arena, motes of ash and soul fire drift.
 */
public class VoidCastleEffects extends DimensionSpecialEffects.OverworldEffects {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_castle");
    /** Radians per tick the clouds wheel round at rest. */
    public static final float CALM_SPIN = 0.0009F;
    public static final float STORM_SPIN = 0.0045F;
    /**
     * 1.53.0: which way round the clouds wheel, seen from above: -1 is clockwise (it was counter-clockwise before). The spiral
     * arms are mirrored with it, so they still trail behind the way they turn.
     */
    public static final int TURN = -1;
    /** The open eye of the vortex over the castle (radius, blocks). */
    public static final float EYE = 90.0F;

    /** A cloud: a flat box at an angle and radius round the castle, its size along the way it wheels and across it, and height. */
    private record Cloud(float angle, float radius, float y, float along, float across, float tall, float drift) {
    }

    private static final List<Cloud> CLOUDS = new ArrayList<>();
    /** How stormy the sky is (0 calm → 1 while he fights), eased toward the target. */
    private static float storm;
    private static float stormBefore;
    private static float spin;
    private static float spinBefore;

    static {
        RandomSource r = RandomSource.create(48_000L);
        // the vortex: five spiral arms out from the eye, higher toward the middle like a funnel seen from below
        int arms = 5;
        for (int arm = 0; arm < arms; arm++) {
            for (float rad = EYE; rad < 470.0F; rad += 7.0F + r.nextFloat() * 6.0F) {
                for (int k = 0; k < 2; k++) {
                    float jitter = (r.nextFloat() - 0.5F) * 0.22F;
                    float angle = (float) (arm * Math.PI * 2.0D / arms - TURN * Math.log(rad / EYE) * 1.35D) + jitter;
                    add(r, angle, rad + (r.nextFloat() - 0.5F) * 10.0F);
                }
            }
        }
        // the thick ring of cloud right round the eye
        for (int n = 0; n < 160; n++) {
            float rad = EYE + 4.0F + (float) Math.pow(r.nextFloat(), 1.6F) * 170.0F;
            add(r, r.nextFloat() * Mth.TWO_PI, rad);
        }
        // a sparser ring low under the island
        for (int n = 0; n < 70; n++) {
            float rad = 280.0F + r.nextFloat() * 160.0F;
            float along = 14.0F + r.nextFloat() * 22.0F;
            CLOUDS.add(new Cloud(r.nextFloat() * Mth.TWO_PI, rad, CastlePlan.LOW - 75.0F + r.nextFloat() * 20.0F, along,
                    10.0F + r.nextFloat() * 12.0F, 4.0F, 0.5F + r.nextFloat() * 0.3F));
        }
    }

    private static void add(RandomSource r, float angle, float rad) {
        float y = CastlePlan.F + 150.0F - (rad - EYE) * 0.11F + r.nextFloat() * 5.0F;
        float along = 10.0F + rad * 0.05F + r.nextFloat() * 14.0F;
        float across = 8.0F + r.nextFloat() * 9.0F;
        float tall = r.nextFloat() < 0.3F ? 8.0F : 4.0F;
        // the inner clouds wheel a little faster than the outer
        float drift = 1.0F + 0.35F * EYE / rad;
        CLOUDS.add(new Cloud(angle, rad, Math.round(y / 4.0F) * 4.0F, along, across, tall, drift));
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
        spin += TURN * Mth.lerp(storm, CALM_SPIN, STORM_SPIN);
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
                    // ash swept round the arena by the wind, the same way as the clouds
                    mc.level.addParticle(ParticleTypes.ASH, x, y, z, -Math.sin(a) * 0.1D * TURN, 0.0D, Math.cos(a) * 0.1D * TURN);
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
        float st = storm(partialTick);
        float turn = Mth.lerp(partialTick, spinBefore, spin);
        Vec3 tint = level.getCloudColor(partialTick);
        float flash = level.getSkyFlashTime() > 0 ? 0.6F : 0.0F;
        float dark = Mth.lerp(st, 1.0F, 0.42F);
        float r = Mth.clamp((float) tint.x * dark + flash, 0.0F, 1.0F);
        float g = Mth.clamp((float) tint.y * dark + flash, 0.0F, 1.0F);
        float b = Mth.clamp((float) tint.z * Mth.lerp(st, 1.0F, 0.55F) + flash * 1.1F, 0.0F, 1.0F);

        // every cloud, farthest first so the nearer ones are laid over them
        List<float[]> boxes = new ArrayList<>(CLOUDS.size());
        for (Cloud c : CLOUDS) {
            float a = c.angle + turn * c.drift;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float x = (float) (CastlePlan.MOUNT_X + ca * c.radius - camX);
            float z = (float) (CastlePlan.MOUNT_Z + sa * c.radius - camZ);
            float y = (float) (c.y - camY);
            float d2 = x * x + (y + c.tall * 0.5F) * (y + c.tall * 0.5F) + z * z;
            boxes.add(new float[]{x, y, z, ca, sa, c.along, c.across, c.tall, d2});
        }
        boxes.sort((p1, p2) -> Float.compare(p2[8], p1[8]));

        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        // 1.49.0: the model-view stack already holds the camera's turn when the clouds are drawn (the level renderer pushes it
        // before the entities and pops it after the weather); turning by it again tumbled every cloud across the sky
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableCull();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (float[] p : boxes) {
            float dist = Mth.sqrt(p[8]);
            float alpha = 0.82F * Mth.clamp((640.0F - dist) / 180.0F, 0.0F, 1.0F);
            if (alpha <= 0.01F) {
                continue;
            }
            box(buf, p, r, g, b, alpha);
        }
        var mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
        return true;
    }

    /**
     * A flat box of cloud lying along the way it wheels: lit like the game's own clouds (the top brightest, the bottom darkest,
     * the sides between); its faces wound outward, so only those turned to the camera are drawn.
     */
    private static void box(BufferBuilder buf, float[] p, float r, float g, float b, float a) {
        float cx = p[0];
        float y0 = p[1];
        float cz = p[2];
        float ca = p[3];
        float sa = p[4];
        float hl = p[5] * 0.5F;
        float hc = p[6] * 0.5F;
        float y1 = y0 + p[7];
        // along: the way round (-sin, cos); across: out from the middle (cos, sin)
        float tx = -sa * hl;
        float tz = ca * hl;
        float nx = ca * hc;
        float nz = sa * hc;
        float[][] c = {
                {cx - tx - nx, cz - tz - nz}, {cx + tx - nx, cz + tz - nz}, {cx + tx + nx, cz + tz + nz}, {cx - tx + nx, cz - tz + nz}};
        // top and bottom
        face(buf, c[0][0], y1, c[0][1], c[1][0], y1, c[1][1], c[2][0], y1, c[2][1], c[3][0], y1, c[3][1], r, g, b, a, 1.0F);
        face(buf, c[0][0], y0, c[0][1], c[3][0], y0, c[3][1], c[2][0], y0, c[2][1], c[1][0], y0, c[1][1], r, g, b, a, 0.7F);
        // the four sides
        for (int i = 0; i < 4; i++) {
            float[] p0 = c[i];
            float[] p1 = c[(i + 1) % 4];
            float shade = i % 2 == 0 ? 0.88F : 0.8F;
            face(buf, p0[0], y0, p0[1], p1[0], y0, p1[1], p1[0], y1, p1[1], p0[0], y1, p0[1], r, g, b, a, shade);
        }
    }

    private static void face(BufferBuilder buf, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float r, float g, float b, float a, float shade) {
        buf.addVertex(ax, ay, az).setColor(r * shade, g * shade, b * shade, a);
        buf.addVertex(bx, by, bz).setColor(r * shade, g * shade, b * shade, a);
        buf.addVertex(cx, cy, cz).setColor(r * shade, g * shade, b * shade, a);
        buf.addVertex(dx, dy, dz).setColor(r * shade, g * shade, b * shade, a);
    }

    /** Where a cloud is now (GameTests and the demo): its middle after the clouds have wheeled {@code turned} radians. */
    public static Vec3 cloudAt(int index, float turned) {
        Cloud c = CLOUDS.get(index);
        float a = c.angle + turned * c.drift;
        return new Vec3(CastlePlan.MOUNT_X + Mth.cos(a) * c.radius, c.y, CastlePlan.MOUNT_Z + Mth.sin(a) * c.radius);
    }

    public static int clouds() {
        return CLOUDS.size();
    }
}
