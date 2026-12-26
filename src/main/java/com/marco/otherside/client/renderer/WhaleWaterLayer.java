package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.WhaleEffects;
import com.marco.otherside.client.model.HumpbackWhaleModel;
import com.marco.otherside.whale.HumpbackWhaleEntity;
import com.marco.otherside.whale.WhalePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * 1.92.0: the water running off a whale that has just come up: a film sliding from the middle of her back to its edges, and
 * sheets falling from them down her flanks, thinning into separate streams as they run dry ({@link WhaleEffects#wet}).
 */
public class WhaleWaterLayer extends RenderLayer<HumpbackWhaleEntity, HumpbackWhaleModel> {

    private static final RenderType WATER = GlowRenderTypes.film(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/whale_water.png"));
    /** Where it runs: the piece, its joint (y, z), from z to z, the height of the edge, half the width there, how far down (units). */
    private static final double[][] RUNS = {
            {WhalePose.HEAD, 7.0D, -14.0D, -39.0D, -22.0D, 13.0D, 6.6D, 8.0D},
            {WhalePose.HEAD, 7.0D, -14.0D, -22.0D, -14.0D, 14.0D, 7.0D, 11.0D},
            {WhalePose.TRUNK, 7.0D, 0.0D, -14.0D, 14.0D, 15.0D, 7.5D, 12.0D},
            {WhalePose.REAR, 8.0D, 14.0D, 14.0D, 27.0D, 14.0D, 5.5D, 10.0D},
            {WhalePose.TAIL, 8.0D, 27.0D, 27.0D, 35.0D, 12.0D, 3.5D, 7.0D},
            {WhalePose.TIP, 8.5D, 35.0D, 35.0D, 41.0D, 12.0D, 2.5D, 6.0D}};
    /** The width (units) of a stream; four texels of the texture. */
    private static final double STREAM = 2.0D;

    public WhaleWaterLayer(RenderLayerParent<HumpbackWhaleEntity, HumpbackWhaleModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, HumpbackWhaleEntity whale, float limbSwing, float limbSwingAmount,
                       float partial, float ageInTicks, float netHeadYaw, float headPitch) {
        if (whale.isInvisible()) {
            return;
        }
        float most = 0.0F;
        for (double[] run : RUNS) {
            most = Math.max(most, WhaleEffects.wet(whale, (run[3] + run[4]) * 0.5D));
        }
        if (most <= 0.0F) {
            return;
        }
        VertexConsumer to = buffers.getBuffer(WATER);
        for (double[] run : RUNS) {
            pose.pushPose();
            this.getParentModel().into(pose, (int) run[0]);
            run(pose.last(), to, whale, run, ageInTicks, light);
            pose.popPose();
        }
    }

    private static void run(PoseStack.Pose pose, VertexConsumer to, HumpbackWhaleEntity whale, double[] run, float time, int light) {
        int streams = (int) Math.round((run[4] - run[3]) / STREAM);
        double wide = (run[4] - run[3]) / streams;
        for (int i = 0; i < streams; i++) {
            double z0 = run[3] + i * wide;
            float wet = WhaleEffects.wet(whale, z0 + wide * 0.5D);
            if (wet <= 0.0F) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                // each stream has its own beginning, pace and end
                int seed = (int) (z0 * 7.0D) * 31 + side * 17;
                float own = (Mth.murmurHash3Mixer(seed) & 0xFF) / 255.0F;
                float strength = Mth.clamp(wet * 1.7F - own * 0.75F, 0.0F, 1.0F);
                if (strength <= 0.0F) {
                    continue;
                }
                float u0 = (Mth.murmurHash3Mixer(seed + 5) & 7) * 0.125F;
                float flow = -time * (0.045F + 0.02F * own) + own * 3.0F;
                double x = side * run[6];
                double y = run[5];
                double down = run[7] * (0.6D + 0.4D * own) * Math.min(1.0D, 0.5D + strength);
                int film = FastColor.ARGB32.color((int) (95 * strength), 255, 255, 255);
                int full = FastColor.ARGB32.color((int) (210 * strength), 255, 255, 255);
                int gone = FastColor.ARGB32.color(0, 255, 255, 255);
                // the film over her back, from its middle to the edge
                quad(pose, to, run, light, u0, z0, z0 + wide, 0.0D, y + 0.12D, side * (run[6] + 0.3D), y + 0.12D, flow - 0.45F, flow, film, full, 0.0F, 1.0F, 0.0F);
                // the sheet, falling a little clear of her
                quad(pose, to, run, light, u0, z0, z0 + wide, x + side * 0.3D, y + 0.12D, x + side * 0.7D, y - down * 0.5D, flow, flow + 0.35F, full, full,
                        side, 0.0F, 0.0F);
                quad(pose, to, run, light, u0, z0, z0 + wide, x + side * 0.7D, y - down * 0.5D, x + side * 1.5D, y - down, flow + 0.35F, flow + 0.7F, full, gone,
                        side, 0.0F, 0.0F);
            }
        }
    }

    /** A strip between z0 and z1 from (xa, ya) to (xb, yb), in Blockbench's units, seen from both sides. */
    private static void quad(PoseStack.Pose pose, VertexConsumer to, double[] run, int light, float u, double z0, double z1, double xa, double ya, double xb, double yb,
                             float va, float vb, int a, int b, float nx, float ny, float nz) {
        double jy = run[1];
        double jz = run[2];
        double[][] c = {{xa, ya, z0}, {xa, ya, z1}, {xb, yb, z1}, {xb, yb, z0}};
        float[][] uv = {{u, va}, {u + 0.125F, va}, {u + 0.125F, vb}, {u, vb}};
        for (int i = 0; i < 4; i++) {
            to.addVertex(pose, (float) (-c[i][0] / 16.0D), (float) (-(c[i][1] - jy) / 16.0D), (float) ((c[i][2] - jz) / 16.0D))
                    .setColor(i < 2 ? a : b).setUv(uv[i][0], uv[i][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, -nx, -ny, nz);
        }
    }
}
