package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.StoneMimicModel;
import com.marco.otherside.entity.StoneMimicEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** The Stone Mimic: no shadow while it pretends to be a block; its eyes glow once it wakes. */
public class StoneMimicRenderer extends MobRenderer<StoneMimicEntity, StoneMimicModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/stone_mimic.png");
    private static final ResourceLocation EYES = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/stone_mimic_eyes.png");

    public StoneMimicRenderer(EntityRendererProvider.Context context) {
        super(context, new StoneMimicModel(context.bakeLayer(StoneMimicModel.LAYER_LOCATION)), 0.5F);
        this.addLayer(new Eyes(this));
    }

    @Override
    public void render(StoneMimicEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        this.shadowRadius = entity.isHidden() && entity.unfold < 0.05F ? 0.0F : 0.55F;
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(StoneMimicEntity entity) {
        return TEXTURE;
    }

    @Override
    protected boolean shouldShowName(StoneMimicEntity entity) {
        return !entity.isHidden() && entity.hasCustomName() && super.shouldShowName(entity);
    }

    /** A stone block does not fall over when it dies. */
    @Override
    protected float getFlipDegrees(StoneMimicEntity entity) {
        return 0.0F;
    }

    private static final class Eyes extends RenderLayer<StoneMimicEntity, StoneMimicModel> {

        Eyes(RenderLayerParent<StoneMimicEntity, StoneMimicModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, StoneMimicEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float unfold = Mth.lerp(partialTick, entity.unfoldO, entity.unfold);
            if (unfold < 0.3F) {
                return;
            }
            int a = Math.round(Mth.clamp((unfold - 0.3F) / 0.5F, 0.0F, 1.0F) * 255.0F);
            VertexConsumer vc = buffer.getBuffer(RenderType.eyes(EYES));
            this.getParentModel().renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(a, 255, 255, 255));
        }
    }
}
