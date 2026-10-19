package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.AncientBladeModel;
import com.marco.otherside.entity.AncientBladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class AncientBladeRenderer extends MobRenderer<AncientBladeEntity, AncientBladeModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ancient_blade.png");
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ancient_blade_glow.png"));
    private static final RenderType GLOW_ENRAGED = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ancient_blade_glow_enraged.png"));
    private static final float SCALE = 1.5F;

    public AncientBladeRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientBladeModel(context.bakeLayer(AncientBladeModel.LAYER_LOCATION)), 0.6F);
        this.addLayer(new RuneLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AncientBladeEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(AncientBladeEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected float getFlipDegrees(AncientBladeEntity entity) {
        return 0.0F; // Shatters in place instead of tipping over
    }

    /** Glowing runes and gem: cyan normally, red in phase 2. */
    private static class RuneLayer extends RenderLayer<AncientBladeEntity, AncientBladeModel> {
        RuneLayer(RenderLayerParent<AncientBladeEntity, AncientBladeModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AncientBladeEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            var consumer = buffer.getBuffer(entity.isEnraged() ? GLOW_ENRAGED : GLOW);
            this.getParentModel().renderToBuffer(poseStack, consumer, 15728640, OverlayTexture.NO_OVERLAY);
        }
    }
}
