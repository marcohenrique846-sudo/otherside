package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.DuneGuardianModel;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class DuneGuardianRenderer extends MobRenderer<DuneGuardianEntity, DuneGuardianModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/dune_guardian.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/dune_guardian_glow.png");
    private static final ResourceLocation GLOW_ENRAGED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/dune_guardian_glow_enraged.png");
    private static final float SCALE = 1.25F;

    public DuneGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new DuneGuardianModel(context.bakeLayer(DuneGuardianModel.LAYER_LOCATION)), 1.4F);
        this.addLayer(new GlowLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(DuneGuardianEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(DuneGuardianEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected float getFlipDegrees(DuneGuardianEntity entity) {
        return 0.0F; // The model crumbles into the sand instead of tipping over
    }

    /** Glowing eyes, chest gem and runes: cyan normally, burning orange when enraged. */
    private static class GlowLayer extends RenderLayer<DuneGuardianEntity, DuneGuardianModel> {
        GlowLayer(RenderLayerParent<DuneGuardianEntity, DuneGuardianModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, DuneGuardianEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.deathTime > DuneGuardianEntity.DEATH_DURATION / 2) {
                return;
            }
            var consumer = buffer.getBuffer(RenderType.eyes(entity.isEnraged() ? GLOW_ENRAGED : GLOW));
            this.getParentModel().renderToBuffer(poseStack, consumer, 15728640, OverlayTexture.NO_OVERLAY);
        }
    }
}
