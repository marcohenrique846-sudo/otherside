package com.marco.otherside.client.cyber;

import com.marco.otherside.OtherSide;
import com.marco.otherside.cyber.SurgeryTableBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * The Surgery Table's two robotic arms, on the posts at its sides (since 1.44.0, when the table became a ripperdoc's
 * reclined chair): a turning base, an upper arm, a forearm and a tool (a needle on one, a claw on the other). Idle
 * they sway slowly; while the local player operates at this table ({@link SurgeryScreen}) they move quickly over the
 * chair and the tools glow. Beside the headrest stands a monitor on a stalk, its screen glowing with a pulse line.
 */
public class SurgeryTableRenderer implements BlockEntityRenderer<SurgeryTableBlock.SurgeryTableBlockEntity> {

    private static final ResourceLocation METAL = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/surgery_arm.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/surgery_glow.png");
    private static final float PX = 1.0F / 16.0F;
    /** The tops of the arms' posts (the block model's), and how far out at the sides they stand. */
    private static final float TOP = 15.0F * PX;
    private static final float POST = 9.0F;
    private static final ResourceLocation SCREEN = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/surgery_chair_screen.png");

    public SurgeryTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SurgeryTableBlock.SurgeryTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = Util.getMillis();
        float dt = table.lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - table.lastFrame) / 1000.0F);
        table.lastFrame = now;
        boolean operating = SurgeryScreen.operatingAt(table.getBlockPos());
        table.busy += ((operating ? 1.0F : 0.0F) - table.busy) * Math.min(1.0F, dt * 3.0F);
        float busy = table.busy;
        float t = mc.level.getGameTime() + partialTick;
        float facing = table.getBlockState().getValue(SurgeryTableBlock.FACING).toYRot();

        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing));
        // two passes (the metal, then the glowing tips), one buffer at a time
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer vc = buffers.getBuffer(pass == 0 ? RenderType.entityCutout(METAL) : RenderType.entityTranslucentEmissive(GLOW));
            for (int side = -1; side <= 1; side += 2) {
                this.arm(pose, pass == 0 ? vc : null, pass == 1 ? vc : null, side, t, busy, light);
            }
        }
        this.monitor(pose, buffers, t, busy, light);
        pose.popPose();
    }

    /** One arm, at the back corner on {@code side} (-1 left, 1 right). */
    private void arm(PoseStack pose, VertexConsumer metal, VertexConsumer glow, int side, float t, float busy, int light) {
        float phase = side * 1.7F;
        float fast = busy * Mth.sin(t * 0.45F + phase);
        // turned in toward the chair, swaying round it (faster while operating)
        float yaw = -side * 90.0F + Mth.sin(t * 0.03F + phase) * 18.0F + busy * Mth.sin(t * 0.33F + phase) * 30.0F;
        float shoulder = -25.0F + Mth.sin(t * 0.05F + phase) * 8.0F + busy * (-25.0F + fast * 18.0F);
        float elbow = 75.0F + Mth.sin(t * 0.07F + phase) * 10.0F + busy * (35.0F + Mth.cos(t * 0.5F + phase) * 20.0F);
        float wrist = 30.0F + busy * Mth.sin(t * 0.8F + phase) * 25.0F;

        pose.pushPose();
        pose.translate(side * POST * PX, TOP, 0.0F);
        // the base: a squat block that turns
        box(pose, metal, -2.5F, 0.0F, -2.5F, 2.5F, 2.0F, 2.5F, light);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0.0F, 2.0F * PX, 0.0F);
        box(pose, metal, -1.5F, 0.0F, -1.5F, 1.5F, 2.0F, 1.5F, light);
        // the upper arm
        pose.translate(0.0F, 2.0F * PX, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(shoulder));
        box(pose, metal, -1.0F, 0.0F, -1.0F, 1.0F, 9.0F, 1.0F, light);
        box(pose, metal, -1.5F, -0.5F, -1.5F, 1.5F, 1.0F, 1.5F, light);
        // the forearm
        pose.translate(0.0F, 9.0F * PX, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(elbow));
        box(pose, metal, -1.25F, -1.0F, -1.25F, 1.25F, 1.0F, 1.25F, light);
        box(pose, metal, -0.75F, 0.0F, -0.75F, 0.75F, 8.0F, 0.75F, light);
        // the tool
        pose.translate(0.0F, 8.0F * PX, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(wrist));
        pose.mulPose(Axis.YP.rotationDegrees(t * (4.0F + busy * 30.0F)));
        box(pose, metal, -1.0F, 0.0F, -1.0F, 1.0F, 1.5F, 1.0F, light);
        if (side < 0) {
            // a needle
            box(pose, metal, -0.25F, 1.5F, -0.25F, 0.25F, 5.0F, 0.25F, light);
        } else {
            // a claw of three fingers
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 120.0F));
                pose.translate(0.0F, 1.5F * PX, 0.6F * PX);
                pose.mulPose(Axis.XP.rotationDegrees(20.0F - busy * Mth.sin(t * 0.6F) * 15.0F));
                box(pose, metal, -0.3F, 0.0F, -0.3F, 0.3F, 3.0F, 0.3F, light);
                pose.popPose();
            }
        }
        // the tip glows while operating (and faintly when idle)
        float g = 0.15F + 0.85F * busy * (0.6F + 0.4F * Mth.sin(t * 1.3F + phase));
        int a = (int) (g * 255.0F);
        float tip = side < 0 ? 5.0F : 4.2F;
        glowBox(pose, glow, -0.55F, tip - 0.3F, -0.55F, 0.55F, tip + 0.8F, 0.55F, side < 0 ? 0x40FFD0 : 0xFF5050, a);
        pose.popPose();
    }

    /**
     * The monitor beside the headrest (the head is toward +z here): a stalk from the floor, a casing turned to the
     * chair, and its screen, lit and flickering a little (brighter while operating).
     */
    private void monitor(PoseStack pose, MultiBufferSource buffers, float t, float busy, int light) {
        pose.pushPose();
        pose.translate(-11.0F * PX, 0.0F, 5.0F * PX);
        VertexConsumer metal = buffers.getBuffer(RenderType.entityCutout(METAL));
        box(pose, metal, -1.5F, 0.0F, -1.5F, 1.5F, 1.0F, 1.5F, light);
        box(pose, metal, -0.5F, 1.0F, -0.5F, 0.5F, 17.0F, 0.5F, light);
        pose.translate(0.0F, 17.0F * PX, 0.0F);
        // turned toward the chair and tilted down at it
        pose.mulPose(Axis.YP.rotationDegrees(-35.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-12.0F));
        box(pose, metal, -0.75F, -2.5F, -3.5F, 0.75F, 2.5F, 3.5F, light);
        float flicker = 0.85F + 0.1F * Mth.sin(t * 0.7F) + 0.05F * busy;
        int a = (int) (Mth.clamp(flicker, 0.0F, 1.0F) * 255.0F);
        quads(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(SCREEN)), 0.76F * PX, -2.1F * PX, -3.1F * PX, 0.8F * PX, 2.1F * PX, 3.1F * PX,
                0xFFFFFF, a, 0xF000F0);
        pose.popPose();
    }

    /** A cuboid in pixels with the whole texture on each face. */
    private static void box(PoseStack pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        if (vc == null) {
            return;
        }
        quads(pose, vc, x0 * PX, y0 * PX, z0 * PX, x1 * PX, y1 * PX, z1 * PX, 0xFFFFFF, 255, light);
    }

    private static void glowBox(PoseStack pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int alpha) {
        if (vc == null) {
            return;
        }
        quads(pose, vc, x0 * PX, y0 * PX, z0 * PX, x1 * PX, y1 * PX, z1 * PX, rgb, alpha, 0xF000F0);
    }

    private static void quads(PoseStack pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int alpha, int light) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        int r = rgb >> 16 & 255;
        int g = rgb >> 8 & 255;
        int b = rgb & 255;
        // down, up, north, south, west, east
        face(vc, last, m, r, g, b, alpha, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(vc, last, m, r, g, b, alpha, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(vc, last, m, r, g, b, alpha, light, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(vc, last, m, r, g, b, alpha, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(vc, last, m, r, g, b, alpha, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(vc, last, m, r, g, b, alpha, light, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
    }

    private static void face(VertexConsumer vc, PoseStack.Pose last, Matrix4f m, int r, int g, int b, int a, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vc.addVertex(m, ax, ay, az).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
    }

    @Override
    public AABB getRenderBoundingBox(SurgeryTableBlock.SurgeryTableBlockEntity table) {
        var p = table.getBlockPos();
        return new AABB(p.getX() - 1.5D, p.getY(), p.getZ() - 1.5D, p.getX() + 2.5D, p.getY() + 3.0D, p.getZ() + 2.5D);
    }
}
