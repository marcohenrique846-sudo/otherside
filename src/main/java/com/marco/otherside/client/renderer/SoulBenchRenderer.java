package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.bench.SoulBenchBlock;
import com.marco.otherside.bench.SoulBenchBlockEntity;
import com.marco.otherside.client.CinematicShader;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * 1.102.0: what lies on the Soul Bench: in each quarter its materials, one to five of them along the arc by how many there are; over the
 * circle, when they make something, the thing itself, floating in a pillar of light. Since 1.103.0 the bench is alive too: a wave of light runs
 * out over its runes, the disc and the eyes of the cloth breathe, an arc with something on it is lit and lets souls rise, and it answers with
 * rings of light when something is laid, made or taken.
 */
public class SoulBenchRenderer implements BlockEntityRenderer<SoulBenchBlockEntity> {

    /** The slots' top, and the middle of their arcs from the bench's; the tops of the board and of the disc. */
    private static final float TOP = 16.6F / 16.0F;
    private static final float ARC = 12.2F / 16.0F;
    private static final float BOARD = 15.6F / 16.0F;
    private static final float DISC = 16.75F / 16.0F;

    private static final RenderType RUNES = glow("runes");
    private static final RenderType DISC_LIGHT = glow("disc");
    private static final RenderType ARC_LIGHT = glow("arc");
    private static final RenderType EYES = glow("eyes");
    private static final RenderType PANEL = glow("panel_glow");

    public SoulBenchRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static RenderType glow(String name) {
        return RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/soul_bench_" + name + ".png"));
    }

    @Override
    public void render(SoulBenchBlockEntity bench, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (bench.getLevel() == null || !bench.getBlockState().getValue(SoulBenchBlock.FORMED)) {
            return;
        }
        light = LevelRenderer.getLightColor(bench.getLevel(), bench.getBlockPos().above());
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        boolean lights = !CinematicShader.irisShadowPass(); // (a light throws no shadow)
        long now = bench.getLevel().getGameTime();
        float time = now % 24000L + partialTick;
        // the quarter's own frame: the bench's middle, turned so that its arc runs from west to north
        int turn = switch (bench.getBlockState().getValue(SoulBenchBlock.FACING)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        ItemStack stack = bench.item();
        float laid = now - bench.laidAt + partialTick;
        pose.pushPose();
        pose.translate(turn == 1 || turn == 2 ? 0.0F : 1.0F, 0.0F, turn == 2 || turn == 3 ? 0.0F : 1.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F * turn));
        if (lights) {
            this.quarter(pose, buffers, stack, laid, time, turn);
        }
        if (!stack.isEmpty()) {
            int copies = stack.getCount() >= 48 ? 5 : stack.getCount() >= 16 ? 4 : Math.min(3, stack.getCount());
            boolean block = items.getModel(stack, bench.getLevel(), null, 0).isGui3d();
            // (they drop onto the arc and rebound a little)
            float fall = laid < 8.0F ? Math.abs(Mth.cos(laid * 0.62F)) * (float) Math.exp(-laid * 0.42F) * 0.22F : 0.0F;
            for (int i = 0; i < copies; i++) {
                float a = (45.0F + (i - (copies - 1) / 2.0F) * 17.0F) * Mth.DEG_TO_RAD;
                pose.pushPose();
                pose.translate(-Mth.cos(a) * ARC, TOP + (block ? 0.075F : 0.016F) + (i & 1) * 0.006F + fall, -Mth.sin(a) * ARC);
                pose.mulPose(Axis.YP.rotationDegrees(45.0F + (i - (copies - 1) / 2.0F) * 17.0F + (i * 37 % 23) - 11.0F));
                if (!block) {
                    pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                }
                pose.scale(block ? 0.3F : 0.26F, block ? 0.3F : 0.26F, block ? 0.3F : 0.26F);
                items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, bench.getLevel(), i);
                pose.popPose();
            }
        }
        pose.popPose();
        if (bench.isMaster()) {
            if (lights) {
                this.whole(bench, pose, buffers, now, partialTick, time);
            }
            if (!bench.result().isEmpty()) {
                this.result(bench, bench.result(), now - bench.madeAt + partialTick, time, pose, buffers, items);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the bench's own light

    /** One quarter's: the eyes on its two sides of cloth, the light in its arc, and the souls that rise from what lies there. */
    private void quarter(PoseStack pose, MultiBufferSource buffers, ItemStack stack, float laid, float time, int turn) {
        PoseStack.Pose at = pose.last();
        float flash = laid < 16.0F ? (1.0F - laid / 16.0F) * (1.0F - laid / 16.0F) : 0.0F;
        float breath = 0.5F + 0.5F * Mth.sin(time * 0.055F + turn * 1.3F);
        float eyes = 0.22F + 0.16F * breath + (stack.isEmpty() ? 0.0F : 0.2F) + 0.5F * flash;
        VertexConsumer out = buffers.getBuffer(EYES);
        float low = 5.0F / 16.0F, high = 15.0F / 16.0F, near = 16.36F / 16.0F;
        // (seen from outside: the north side's left is the east, the west side's the north)
        corner(out, at, 0.0F, high, -near, 0.0F, 1.0F / 16.0F, eyes);
        corner(out, at, 0.0F, low, -near, 0.0F, 11.0F / 16.0F, eyes);
        corner(out, at, -1.0F, low, -near, 1.0F, 11.0F / 16.0F, eyes);
        corner(out, at, -1.0F, high, -near, 1.0F, 1.0F / 16.0F, eyes);
        corner(out, at, -near, high, -1.0F, 0.0F, 1.0F / 16.0F, eyes);
        corner(out, at, -near, low, -1.0F, 0.0F, 11.0F / 16.0F, eyes);
        corner(out, at, -near, low, 0.0F, 1.0F, 11.0F / 16.0F, eyes);
        corner(out, at, -near, high, 0.0F, 1.0F, 1.0F / 16.0F, eyes);
        // the rune on the panel behind it, half of it to each quarter
        out = buffers.getBuffer(PANEL);
        float rune = 0.45F + 0.35F * Mth.sin(time * 0.04F);
        float face = 14.52F / 16.0F;
        low = 0.6F / 16.0F;
        high = 6.0F / 16.0F;
        float v0 = (16.0F - 6.0F) / 32.0F, v1 = (16.0F - 0.6F) / 32.0F;
        corner(out, at, 0.0F, high, -face, 0.5F, v0, rune);
        corner(out, at, 0.0F, low, -face, 0.5F, v1, rune);
        corner(out, at, -0.5F, low, -face, 0.75F, v1, rune);
        corner(out, at, -0.5F, high, -face, 0.75F, v0, rune);
        corner(out, at, -face, high, -0.5F, 0.25F, v0, rune);
        corner(out, at, -face, low, -0.5F, 0.25F, v1, rune);
        corner(out, at, -face, low, 0.0F, 0.5F, v1, rune);
        corner(out, at, -face, high, 0.0F, 0.5F, v0, rune);
        // the arc
        float lit = (stack.isEmpty() ? 0.06F + 0.05F * breath : 0.26F + 0.12F * breath) + flash;
        out = buffers.getBuffer(ARC_LIGHT);
        float y = TOP + 0.003F;
        boolean swap = (turn & 1) == 1; // (the quarters between are drawn with the diagonal swapped)
        corner(out, at, -1.0F, y, -1.0F, 0.0F, 0.0F, lit);
        corner(out, at, -1.0F, y, 0.0F, swap ? 1.0F : 0.0F, swap ? 0.0F : 1.0F, lit);
        corner(out, at, 0.0F, y, 0.0F, 1.0F, 1.0F, lit);
        corner(out, at, 0.0F, y, -1.0F, swap ? 0.0F : 1.0F, swap ? 1.0F : 0.0F, lit);
        out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = at.pose();
        if (!stack.isEmpty()) {
            for (int k = 0; k < 5; k++) {
                float t = Mth.frac(time * 0.011F + k * 0.2F + turn * 0.07F);
                float a = (45.0F + (Mth.frac(k * 0.618F + turn * 0.31F) - 0.5F) * 74.0F + Mth.sin(time * 0.05F + k * 2.1F) * 3.0F) * Mth.DEG_TO_RAD;
                float s = 0.020F * Mth.sin(t * Mth.PI) * (1.0F - 0.4F * t);
                cross(out, m, -Mth.cos(a) * ARC, TOP + 0.03F + t * t * 0.42F, -Mth.sin(a) * ARC, s, 0.40F + 0.25F * t, 0.98F - 0.35F * t, 1.0F, 0.85F * (1.0F - t * 0.5F));
            }
        }
        if (flash > 0.0F) {
            // what is laid sends a ring out over its arc
            pose.pushPose();
            pose.translate(-0.707F * ARC, TOP + 0.02F, -0.707F * ARC);
            float r = 0.08F + 0.34F * (1.0F - (1.0F - laid / 16.0F) * (1.0F - laid / 16.0F));
            ring(out, pose.last().pose(), 0.0F, r, 0.012F + 0.02F * flash, 0.0F, 0.55F, 1.0F, 0.98F, flash);
            pose.popPose();
        }
    }

    /** What is of all four: the runes with the wave that runs over them, the disc and its light, the rings of what was made or taken. */
    private void whole(SoulBenchBlockEntity bench, PoseStack pose, MultiBufferSource buffers, long now, float partialTick, float time) {
        int laid = 0;
        for (SoulBenchBlockEntity one : bench.all()) {
            laid += one.item().isEmpty() ? 0 : 1;
        }
        boolean made = !bench.result().isEmpty();
        float since = now - bench.madeAt + partialTick, gone = now - bench.takenAt + partialTick;
        float flash = Math.max(since < 24.0F ? 1.0F - since / 24.0F : 0.0F, gone < 24.0F ? 1.0F - gone / 24.0F : 0.0F);
        flash *= flash;
        PoseStack.Pose at = pose.last();
        VertexConsumer out = buffers.getBuffer(RUNES);
        int parts = 10;
        float speed = made ? 0.16F : 0.075F;
        for (int j = 0; j < parts; j++) {
            for (int i = 0; i < parts; i++) {
                for (int c = 0; c < 4; c++) {
                    float u = (i + (c == 2 || c == 3 ? 1 : 0)) / (float) parts, v = (j + (c == 1 || c == 2 ? 1 : 0)) / (float) parts;
                    float r = Mth.sqrt((u - 0.5F) * (u - 0.5F) + (v - 0.5F) * (v - 0.5F)) * 2.0F;
                    float wave = Math.max(0.0F, Mth.sin(r * 5.0F - time * speed));
                    corner(out, at, u * 2.0F, BOARD + 0.004F, v * 2.0F, u, v, 0.28F + 0.08F * laid + 0.55F * wave * wave * wave + flash);
                }
            }
        }
        float beat = 0.5F + 0.5F * Mth.sin(time * (made ? 0.13F : 0.06F));
        float core = 0.30F + 0.18F * beat + (made ? 0.2F : 0.0F) + 0.6F * flash;
        out = buffers.getBuffer(DISC_LIGHT);
        corner(out, at, 0.0F, DISC + 0.003F, 0.0F, 0.0F, 0.0F, core);
        corner(out, at, 0.0F, DISC + 0.003F, 2.0F, 0.0F, 1.0F, core);
        corner(out, at, 2.0F, DISC + 0.003F, 2.0F, 1.0F, 1.0F, core);
        corner(out, at, 2.0F, DISC + 0.003F, 0.0F, 1.0F, 0.0F, core);

        out = buffers.getBuffer(RenderType.lightning());
        pose.pushPose();
        pose.translate(1.0F, DISC, 1.0F);
        Matrix4f m = pose.last().pose();
        // the light that stands on the disc, thin and low until there is something in it
        float tall = made ? Mth.lerp(Math.min(1.0F, since / 12.0F), 1.5F, 0.95F) : 0.32F + 0.05F * beat;
        pillar(out, m, 0.20F, 0.26F, tall, time * 0.01F, 0.45F, 0.95F, 1.0F, (made ? 0.24F : 0.12F) + 0.35F * flash);
        pillar(out, m, 0.11F, 0.07F, tall * 0.75F, -time * 0.02F, 0.80F, 1.0F, 1.0F, (made ? 0.26F : 0.12F) + 0.3F * flash);
        // souls that wander round over it, each with its tail
        for (int k = 0; k < 3; k++) {
            float a = time * (0.021F + k * 0.004F) + k * 2.094F;
            for (int n = 0; n < 7; n++) {
                float b = a - n * 0.085F;
                float r = 0.42F + 0.10F * Mth.sin(time * 0.017F + k * 1.7F - n * 0.05F);
                float y = 0.26F + 0.11F * Mth.sin(time * 0.043F + k * 2.3F - n * 0.12F);
                float s = (0.028F - n * 0.0036F) * (0.75F + 0.08F * laid);
                cross(out, m, Mth.cos(b) * r, y, Mth.sin(b) * r, s, 0.55F - n * 0.03F, 0.98F, 1.0F, 0.85F - n * 0.11F);
            }
        }
        if (since < 24.0F) {
            shock(out, m, since / 24.0F, 0.35F, 0.95F, 1.0F);
        }
        if (gone < 24.0F) {
            shock(out, m, gone / 24.0F, 0.72F, 0.42F, 1.0F);
            shock(out, m, Math.max(0.0F, gone - 5.0F) / 19.0F, 0.35F, 0.95F, 1.0F);
        }
        pose.popPose();
    }

    private static void shock(VertexConsumer out, Matrix4f m, float t, float r, float g, float b) {
        float k = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        ring(out, m, 0.03F + 0.05F * k, 0.2F + 1.15F * k, 0.05F * (1.0F - k) + 0.006F, 0.0F, r, g, b, (1.0F - t) * (1.0F - t));
    }

    private void result(SoulBenchBlockEntity bench, ItemStack made, float since, float time, PoseStack pose, MultiBufferSource buffers, ItemRenderer items) {
        pose.pushPose();
        pose.translate(1.0F, TOP, 1.0F);
        if (!CinematicShader.irisShadowPass()) {
            VertexConsumer out = buffers.getBuffer(RenderType.lightning());
            Matrix4f m = pose.last().pose();
            float pulse = 0.65F + 0.2F * Mth.sin(time * 0.12F);
            ring(out, m, 0.030F, 0.33F, 0.014F, time * 0.03F, 0.35F, 0.95F, 1.0F, pulse);
            ring(out, m, 0.10F + 0.04F * Mth.sin(time * 0.06F), 0.27F, 0.010F, -time * 0.045F, 0.70F, 0.42F, 1.0F, pulse);
            ring(out, m, 0.62F + 0.05F * Mth.sin(time * 0.05F + 1.0F), 0.20F, 0.008F, time * 0.05F, 0.60F, 0.70F, 1.0F, pulse * 0.8F);
            // threads from the slots, running inwards
            for (int i = 0; i < 4; i++) {
                float a = (45.0F + 90.0F * i) * Mth.DEG_TO_RAD;
                for (int k = 0; k < 9; k++) {
                    float t = Mth.frac(time * 0.02F + k / 9.0F + i * 0.13F);
                    float r = Mth.lerp(t * t * (3.0F - 2.0F * t), 0.72F, 0.05F);
                    float y = 0.02F + Mth.sin(t * Mth.PI * 0.75F) * 0.34F;
                    float s = 0.018F * Mth.sin(t * Mth.PI);
                    cross(out, m, Mth.cos(a + t * 0.7F) * r, y, Mth.sin(a + t * 0.7F) * r, s, 0.45F + 0.3F * t, 0.9F - 0.45F * t, 1.0F, 0.9F);
                }
            }
        }
        // it comes out of the disc and passes its place a little before it hangs there
        float in = Mth.clamp(since / 14.0F, 0.0F, 1.0F);
        float u = in - 1.0F;
        float grown = 1.0F + 2.7F * u * u * u + 1.7F * u * u;
        pose.translate(0.0F, 0.16F * grown + Mth.sin(time * 0.07F) * 0.03F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.6F + (1.0F - in) * (1.0F - in) * 420.0F));
        float size = Math.max(0.02F, 0.5F * grown);
        pose.scale(size, size, size);
        items.renderStatic(made, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, bench.getLevel(), 0);
        pose.popPose();
    }

    /** A corner of a picture made of light: as bright as {@code k}. */
    private static void corner(VertexConsumer out, PoseStack.Pose at, float x, float y, float z, float u, float v, float k) {
        int c = Mth.clamp(Math.round(k * 255.0F), 0, 255);
        out.addVertex(at, x, y, z).setColor(c, c, c, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0.0F, 1.0F, 0.0F);
    }

    /** Light standing in a round wall that opens from one radius to another and is gone at its top. */
    private static void pillar(VertexConsumer out, Matrix4f m, float r0, float r1, float tall, float spin, float r, float g, float b, float a) {
        int sides = 12;
        for (int i = 0; i < sides; i++) {
            float a0 = spin + i * Mth.TWO_PI / sides, a1 = spin + (i + 1) * Mth.TWO_PI / sides;
            float k = a * (0.7F + 0.3F * Mth.sin(i * 2.4F + spin * 9.0F));
            for (int side = 0; side < 2; side++) {
                float p = side == 0 ? a0 : a1, q = side == 0 ? a1 : a0;
                out.addVertex(m, Mth.cos(p) * r0, 0.0F, Mth.sin(p) * r0).setColor(r, g, b, k);
                out.addVertex(m, Mth.cos(q) * r0, 0.0F, Mth.sin(q) * r0).setColor(r, g, b, k);
                out.addVertex(m, Mth.cos(q) * r1, tall, Mth.sin(q) * r1).setColor(r, g, b, 0.0F);
                out.addVertex(m, Mth.cos(p) * r1, tall, Mth.sin(p) * r1).setColor(r, g, b, 0.0F);
            }
        }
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
