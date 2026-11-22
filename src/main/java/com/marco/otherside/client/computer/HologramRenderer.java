package com.marco.otherside.client.computer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.computer.HologramBlock;
import com.marco.otherside.computer.HologramBlockEntity;
import com.marco.otherside.computer.SafHoloDialogue;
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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * Saf in a lit Holographic Projector (2D since 1.41.0): a flat picture of Saf standing on the lens in her everyday
 * clothes, one of the poses of the user's sheet, lightly tinted cyan and glowing, always turned
 * to the camera. She materialises from her feet up when the projector lights. Talking, each line has its pose
 * ({@link SafHoloDialogue#POSES}); alone she changes pose every few seconds, and is surprised when someone comes near.
 * A changed pose fades over the old one, and every few seconds she glitches: the picture tears into slices that slide
 * sideways. Since 1.41.1 she is drawn alone, nearly in her own colours (no cone, rings or scanlines around her).
 */
public class HologramRenderer implements BlockEntityRenderer<HologramBlockEntity> {

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    /** Her height in blocks (the sprite is 1:2; since 1.42.0 two and a half blocks) and where she stands (the top of the lens). */
    public static final float HEIGHT = 2.5F;
    private static final float FLOOR = 5.0F / 16.0F;
    /** Horizontal slices the picture is drawn in (they slide apart when she glitches). */
    private static final int SLICES = 24;
    private static final float POSE_SECONDS = 7.0F;

    public HologramRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static ResourceLocation texture(String pose) {
        return TEXTURES.computeIfAbsent(pose, p -> ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf_holo/" + p + ".png"));
    }

    @Override
    public void render(HologramBlockEntity projector, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        boolean on = projector.getBlockState().getValue(HologramBlock.ACTIVE);
        long now = Util.getMillis();
        float dt = projector.lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - projector.lastFrame) / 1000.0F);
        projector.lastFrame = now;
        projector.appear = Mth.clamp(projector.appear + (on ? dt * 0.9F : -dt * 1.6F), 0.0F, 1.0F);
        if (projector.appear <= 0.0F) {
            return;
        }
        float appear = projector.appear;
        float grow = appear * appear * (3.0F - 2.0F * appear);
        float time = mc.level.getGameTime() + partialTick;
        BlockPos pos = projector.getBlockPos();

        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        double dx = eye.x - (pos.getX() + 0.5D);
        double dz = eye.z - (pos.getZ() + 0.5D);
        double flat = Math.sqrt(dx * dx + dz * dz);
        float facing = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;

        // which pose: the line she says, a surprise when someone comes near, or her idle round
        boolean near = flat < 6.0D;
        if (near && !projector.someoneNear) {
            projector.nearSince = time;
        }
        projector.someoneNear = near;
        String node = HoloChatScreen.nodeAt(pos);
        String want;
        if (node != null) {
            want = SafHoloDialogue.POSES.getOrDefault(node, "front");
        } else if (time - projector.nearSince < 40.0F) {
            want = "surprised";
        } else if (time - projector.nearSince < 90.0F) {
            want = "peace";
        } else {
            int round = (int) (time / (POSE_SECONDS * 20.0F) + (pos.asLong() & 7L));
            want = SafHoloDialogue.IDLE_POSES.get(Math.floorMod(round, SafHoloDialogue.IDLE_POSES.size()));
        }
        if (!want.equals(projector.pose)) {
            projector.lastPose = projector.pose;
            projector.pose = want;
            projector.poseFade = 0.0F;
        }
        projector.poseFade = Math.min(1.0F, projector.poseFade + dt * 4.0F);

        boolean glitch = (time % 97.0F) < 2.5F || !on;
        float flicker = (glitch ? 0.6F : 1.0F) * (0.95F + 0.05F * Mth.sin(time * 0.9F));

        // Saf: a picture turned to the camera
        pose.pushPose();
        pose.translate(0.5F, FLOOR, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing));
        pose.translate(0.0F, Mth.sin(time * 0.05F) * 0.02F, 0.0F);
        float alpha = 0.95F * appear * flicker;
        float fade = projector.poseFade;
        float seed = glitch ? Mth.floor(time * 3.0F) : 0.0F;
        if (fade < 1.0F) {
            picture(pose, buffers, projector.lastPose, alpha * (1.0F - fade), grow, glitch, seed, 1.0F, 215, 245, 255);
        }
        picture(pose, buffers, projector.pose, alpha * fade, grow, glitch, seed, 1.0F, 215, 245, 255);
        pose.popPose();
    }

    /**
     * One pose as a quad facing +z, feet at y 0, in {@link #SLICES} strips (slid sideways when {@code glitch}), cut off
     * above {@code grow} of her height (she appears from her feet up).
     */
    private static void picture(PoseStack pose, MultiBufferSource buffers, String name, float alpha, float grow, boolean glitch,
                                float seed, float scale, int r, int g, int b) {
        if (alpha <= 0.01F) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(texture(name)));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float h = HEIGHT * scale;
        // half her width: the sprite is 1:2, so she is a quarter of her height to each side (1.44.0: was half, which
        // drew her twice as wide as she is)
        float w = h * 0.25F;
        float base = (HEIGHT - h) * 0.5F * 0.0F;
        int a = Mth.clamp((int) (alpha * 255.0F), 0, 255);
        float top = grow; // fraction of her shown
        for (int i = 0; i < SLICES; i++) {
            float v0 = (float) i / SLICES;
            float v1 = (float) (i + 1) / SLICES;
            // v runs top to bottom; y from the feet up
            float y0 = (1.0F - v1);
            float y1 = (1.0F - v0);
            if (y0 >= top) {
                continue;
            }
            if (y1 > top) {
                v0 = 1.0F - top;
                y1 = top;
            }
            float shift = 0.0F;
            if (glitch) {
                float n = Mth.sin(seed * 12.9898F + i * 78.233F) * 43758.547F;
                n -= Mth.floor(n);
                shift = n > 0.7F ? (n - 0.85F) * 0.5F : 0.0F;
            }
            float x0 = -w + shift;
            float x1 = w + shift;
            float yy0 = base + y0 * h;
            float yy1 = base + y1 * h;
            vc.addVertex(m, x0, yy0, 0.0F).setColor(r, g, b, a).setUv(0.0F, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(last, 0.0F, 0.0F, 1.0F);
            vc.addVertex(m, x1, yy0, 0.0F).setColor(r, g, b, a).setUv(1.0F, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(last, 0.0F, 0.0F, 1.0F);
            vc.addVertex(m, x1, yy1, 0.0F).setColor(r, g, b, a).setUv(1.0F, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(last, 0.0F, 0.0F, 1.0F);
            vc.addVertex(m, x0, yy1, 0.0F).setColor(r, g, b, a).setUv(0.0F, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(last, 0.0F, 0.0F, 1.0F);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(HologramBlockEntity projector) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(HologramBlockEntity projector) {
        BlockPos p = projector.getBlockPos();
        return new AABB(p.getX() - 1.0D, p.getY(), p.getZ() - 1.0D, p.getX() + 2.0D, p.getY() + 3.0D, p.getZ() + 2.0D);
    }
}
