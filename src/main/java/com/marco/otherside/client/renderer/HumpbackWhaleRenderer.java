package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.HumpbackWhaleModel;
import com.marco.otherside.whale.HumpbackWhaleEntity;
import com.marco.otherside.whale.WhalePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LightLayer;

/** 1.92.0: draws the humpback whale, laid just as {@link WhalePose} lays what is solid of her. */
public class HumpbackWhaleRenderer extends MobRenderer<HumpbackWhaleEntity, HumpbackWhaleModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/humpback_whale.png");

    public HumpbackWhaleRenderer(EntityRendererProvider.Context context) {
        super(context, new HumpbackWhaleModel(context.bakeLayer(HumpbackWhaleModel.LAYER_LOCATION)), 0.0F);
        this.addLayer(new WhaleWaterLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(HumpbackWhaleEntity whale) {
        return TEXTURE;
    }

    /** The light on her is that over her back: most of her is under water, where it is dim, even when she lies at the surface. */
    @Override
    protected int getSkyLightLevel(HumpbackWhaleEntity whale, BlockPos pos) {
        return Math.max(super.getSkyLightLevel(whale, pos), whale.level().getBrightness(LightLayer.SKY, over(whale)));
    }

    @Override
    protected int getBlockLightLevel(HumpbackWhaleEntity whale, BlockPos pos) {
        return Math.max(super.getBlockLightLevel(whale, pos), whale.level().getBrightness(LightLayer.BLOCK, over(whale)));
    }

    private static BlockPos over(HumpbackWhaleEntity whale) {
        return BlockPos.containing(whale.settled().at(WhalePose.TRUNK, 0.0D, 17.0D, 0.0D));
    }

    @Override
    protected void setupRotations(HumpbackWhaleEntity whale, PoseStack pose, float bob, float bodyYaw, float partial, float scale) {
        super.setupRotations(whale, pose, bob, bodyYaw, partial, scale);
        float middle = (float) (WhalePose.MIDDLE * WhalePose.UNIT + WhalePose.bob(whale.getPhase(partial), whale.getMuch(partial)) * WhalePose.UNIT);
        pose.translate(0.0F, middle, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(whale.getPitch(partial)));
        pose.translate(0.0F, -middle, 0.0F);
    }

    @Override
    protected void scale(HumpbackWhaleEntity whale, PoseStack pose, float partial) {
        // (the game sets a model down 1.501 blocks, not 1.5: over a scale of three, two hundredths of a block)
        pose.scale(WhalePose.SCALE, WhalePose.SCALE, WhalePose.SCALE);
    }

    @Override
    protected float getFlipDegrees(HumpbackWhaleEntity whale) {
        return 180.0F;
    }
}
