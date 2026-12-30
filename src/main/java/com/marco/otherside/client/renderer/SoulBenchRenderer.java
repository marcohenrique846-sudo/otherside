package com.marco.otherside.client.renderer;

import com.marco.otherside.bench.SoulBenchBlock;
import com.marco.otherside.bench.SoulBenchBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * 1.102.0: what lies on the Soul Bench: in each quarter its materials, one to five of them along the arc by how many there are; over the
 * circle, when they make something, a turning ring of light and the thing itself, floating, with threads of light running to it from the slots.
 */
public class SoulBenchRenderer implements BlockEntityRenderer<SoulBenchBlockEntity> {

    /** The slots' top, and the middle of their arcs from the bench's. */
    private static final float TOP = 16.6F / 16.0F;
    private static final float ARC = 12.2F / 16.0F;

    public SoulBenchRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SoulBenchBlockEntity bench, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (bench.getLevel() == null || !bench.getBlockState().getValue(SoulBenchBlock.FORMED)) {
            return;
        }
        light = LevelRenderer.getLightColor(bench.getLevel(), bench.getBlockPos().above());
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        // the quarter's own frame: the bench's middle, turned so that its arc runs from west to north
        int turn = switch (bench.getBlockState().getValue(SoulBenchBlock.FACING)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        ItemStack stack = bench.item();
        if (!stack.isEmpty()) {
            int copies = stack.getCount() >= 48 ? 5 : stack.getCount() >= 16 ? 4 : Math.min(3, stack.getCount());
            pose.pushPose();
            pose.translate(turn == 1 || turn == 2 ? 0.0F : 1.0F, TOP, turn == 2 || turn == 3 ? 0.0F : 1.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-90.0F * turn));
            boolean block = items.getModel(stack, bench.getLevel(), null, 0).isGui3d();
            for (int i = 0; i < copies; i++) {
                float a = (45.0F + (i - (copies - 1) / 2.0F) * 17.0F) * Mth.DEG_TO_RAD;
                pose.pushPose();
                pose.translate(-Mth.cos(a) * ARC, (block ? 0.075F : 0.016F) + (i & 1) * 0.006F, -Mth.sin(a) * ARC);
                pose.mulPose(Axis.YP.rotationDegrees(45.0F + (i - (copies - 1) / 2.0F) * 17.0F + (i * 37 % 23) - 11.0F));
                if (!block) {
                    pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                }
                pose.scale(block ? 0.3F : 0.26F, block ? 0.3F : 0.26F, block ? 0.3F : 0.26F);
                items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, bench.getLevel(), i);
                pose.popPose();
            }
            pose.popPose();
        }
        if (bench.isMaster() && !bench.result().isEmpty()) {
            this.result(bench, bench.result(), partialTick, pose, buffers, items);
        }
    }

    private void result(SoulBenchBlockEntity bench, ItemStack made, float partialTick, PoseStack pose, MultiBufferSource buffers, ItemRenderer items) {
        float time = bench.getLevel().getGameTime() % 24000L + partialTick;
        pose.pushPose();
        pose.translate(1.0F, TOP, 1.0F);
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        float pulse = 0.65F + 0.2F * Mth.sin(time * 0.12F);
        ring(out, m, 0.004F, 0.25F, 0.018F, time * 0.03F, 0.35F, 0.95F, 1.0F, pulse);
        ring(out, m, 0.010F, 0.19F, 0.010F, -time * 0.045F, 0.70F, 0.42F, 1.0F, pulse);
        // threads from the slots, running inwards
        for (int i = 0; i < 4; i++) {
            float a = (45.0F + 90.0F * i) * Mth.DEG_TO_RAD;
            for (int k = 0; k < 5; k++) {
                float t = (time * 0.02F + k / 5.0F + i * 0.13F) % 1.0F;
                float r = Mth.lerp(t * t * (3.0F - 2.0F * t), 0.62F, 0.05F);
                float y = 0.02F + Mth.sin(t * Mth.PI * 0.75F) * 0.28F;
                float s = 0.016F * Mth.sin(t * Mth.PI);
                cross(out, m, Mth.cos(a + t * 0.7F) * r, y, Mth.sin(a + t * 0.7F) * r, s, 0.45F + 0.3F * t, 0.9F - 0.45F * t, 1.0F, 0.9F);
            }
        }
        pose.translate(0.0F, 0.16F + Mth.sin(time * 0.07F) * 0.03F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.6F));
        pose.scale(0.5F, 0.5F, 0.5F);
        items.renderStatic(made, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, bench.getLevel(), 0);
        pose.popPose();
    }

    private static void ring(VertexConsumer out, Matrix4f m, float y, float radius, float width, float spin, float r, float g, float b, float a) {
        for (int i = 0; i < 24; i++) {
            float a0 = spin + i * Mth.TWO_PI / 24.0F;
            float a1 = a0 + Mth.TWO_PI / 24.0F * (i % 3 == 2 ? 0.55F : 1.0F);
            float in = radius - width, on = radius + width;
            out.addVertex(m, Mth.cos(a0) * in, y, Mth.sin(a0) * in).setColor(r, g, b, a);
            out.addVertex(m, Mth.cos(a1) * in, y, Mth.sin(a1) * in).setColor(r, g, b, a);
            out.addVertex(m, Mth.cos(a1) * on, y, Mth.sin(a1) * on).setColor(r, g, b, a);
            out.addVertex(m, Mth.cos(a0) * on, y, Mth.sin(a0) * on).setColor(r, g, b, a);
        }
    }

    private static void cross(VertexConsumer out, Matrix4f m, float x, float y, float z, float s, float r, float g, float b, float a) {
        for (int i = 0; i < 2; i++) {
            float dx = i == 0 ? s : 0.0F, dz = i == 0 ? 0.0F : s;
            out.addVertex(m, x - dx, y - s, z - dz).setColor(r, g, b, a);
            out.addVertex(m, x + dx, y - s, z + dz).setColor(r, g, b, a);
            out.addVertex(m, x + dx, y + s, z + dz).setColor(r, g, b, a);
            out.addVertex(m, x - dx, y + s, z - dz).setColor(r, g, b, a);
            out.addVertex(m, x - dx, y + s, z - dz).setColor(r, g, b, a);
            out.addVertex(m, x + dx, y + s, z + dz).setColor(r, g, b, a);
            out.addVertex(m, x + dx, y - s, z + dz).setColor(r, g, b, a);
            out.addVertex(m, x - dx, y - s, z - dz).setColor(r, g, b, a);
        }
    }

    @Override
    public AABB getRenderBoundingBox(SoulBenchBlockEntity bench) {
        return new AABB(bench.getBlockPos()).inflate(1.2D);
    }
}
