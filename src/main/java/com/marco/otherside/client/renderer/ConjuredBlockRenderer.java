package com.marco.otherside.client.renderer;

import com.marco.otherside.entity.ConjuredBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** A conjured block: the block itself, tumbling slowly while it circles the skull and fast once hurled. */
public class ConjuredBlockRenderer extends EntityRenderer<ConjuredBlockEntity> {

    private final BlockRenderDispatcher blocks;

    public ConjuredBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.4F;
    }

    @Override
    public void render(ConjuredBlockEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        BlockState state = entity.getBlockState();
        float time = entity.tickCount + partialTick;
        float spin = entity.isLaunched() ? time * 18.0F : time * 4.0F;
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.45D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.7F));
        poseStack.scale(0.9F, 0.9F, 0.9F);
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        this.blocks.renderSingleBlock(state, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(ConjuredBlockEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
