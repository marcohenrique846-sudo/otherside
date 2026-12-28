package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.NetherDragonModel;
import com.marco.otherside.nether.NetherDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 1.95.0: the dragons of the Nether, the red one and the one of snow. */
public class NetherDragonRenderer extends MobRenderer<NetherDragonEntity, NetherDragonModel> {

    private static final ResourceLocation RED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/red_dragon.png");
    private static final ResourceLocation SNOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/snow_dragon.png");

    public NetherDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new NetherDragonModel(context.bakeLayer(NetherDragonModel.LAYER_LOCATION)), 0.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(NetherDragonEntity dragon) {
        return dragon.isSnow() ? SNOW : RED;
    }

    @Override
    protected void scale(NetherDragonEntity dragon, PoseStack pose, float partial) {
        if (dragon.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
        float t = dragon.evolved(partial);
        if (t > 0.0F) {
            // 1.96.0: it swells beat by beat, each beat greater and sooner than the last, then grows all at once
            float beat = (float) Math.pow(Math.abs(Math.sin(Math.PI * 7.0D * t * t)), 3.0D);
            float grown = 1.0F + 0.35F * t + 0.22F * beat * (0.4F + t) + 1.6F * (float) Math.pow(t, 7.0D);
            float shiver = t * t * 0.03F;
            pose.translate(Math.sin(t * 900.0F) * shiver, 0.0F, Math.cos(t * 1130.0F) * shiver);
            pose.scale(grown, grown, grown);
        }
    }

    @Override
    protected float getWhiteOverlayProgress(NetherDragonEntity dragon, float partial) {
        float t = dragon.evolved(partial);
        return t <= 0.0F ? 0.0F : Math.min(1.0F, 0.25F * (float) Math.pow(Math.abs(Math.sin(Math.PI * 7.0D * t * t)), 2.0D) + t * t);
    }

    @Override
    protected int getBlockLightLevel(NetherDragonEntity dragon, net.minecraft.core.BlockPos pos) {
        return dragon.isEvolving() ? 15 : super.getBlockLightLevel(dragon, pos);
    }

    /** The light breaking out of it, as out of a dying Ender Dragon, in its own colours. */
    @Override
    public void render(NetherDragonEntity dragon, float yaw, float partial, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(dragon, yaw, partial, pose, buffers, light);
        float t = dragon.evolved(partial);
        if (t > 0.15F) {
            pose.pushPose();
            pose.translate(0.0F, 0.9F + 0.6F * t, 0.0F);
            rays(pose, t, buffers.getBuffer(net.minecraft.client.renderer.RenderType.dragonRays()), dragon.isSnow());
            rays(pose, t, buffers.getBuffer(net.minecraft.client.renderer.RenderType.dragonRaysDepth()), dragon.isSnow());
            pose.popPose();
        }
    }

    private static void rays(PoseStack pose, float t, com.mojang.blaze3d.vertex.VertexConsumer to, boolean ice) {
        pose.pushPose();
        float swell = (t - 0.15F) / 0.85F;
        int inner = net.minecraft.util.FastColor.ARGB32.colorFromFloat(0.35F + 0.65F * swell, 1.0F, 1.0F, 1.0F);
        int outer = ice ? 0x0066C8FF : 0x00FF6A20;
        var random = net.minecraft.util.RandomSource.create(432L);
        int n = 4 + (int) (swell * 26.0F);
        var turn = new org.joml.Quaternionf();
        for (int i = 0; i < n; i++) {
            turn.rotationXYZ(random.nextFloat() * 6.2832F, random.nextFloat() * 6.2832F, random.nextFloat() * 6.2832F)
                    .rotateXYZ(random.nextFloat() * 6.2832F, random.nextFloat() * 6.2832F, random.nextFloat() * 6.2832F + t * 1.6F);
            pose.mulPose(turn);
            float far = (random.nextFloat() * 3.0F + 1.8F) * (0.35F + swell);
            float wide = (random.nextFloat() * 0.35F + 0.15F) * (0.4F + swell);
            var last = pose.last();
            org.joml.Vector3f a = new org.joml.Vector3f(-0.866F * wide, far, -0.5F * wide);
            org.joml.Vector3f b = new org.joml.Vector3f(0.866F * wide, far, -0.5F * wide);
            org.joml.Vector3f c = new org.joml.Vector3f(0.0F, far, wide);
            for (org.joml.Vector3f[] side : new org.joml.Vector3f[][]{{a, b}, {b, c}, {c, a}}) {
                to.addVertex(last, 0.0F, 0.0F, 0.0F).setColor(inner);
                to.addVertex(last, side[0].x, side[0].y, side[0].z).setColor(outer);
                to.addVertex(last, side[1].x, side[1].y, side[1].z).setColor(outer);
            }
        }
        pose.popPose();
    }
}
