package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.BladeFamiliarModel;
import com.marco.otherside.entity.BladeFamiliarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Pet blade: the boss model and textures at 0.4x scale, runes glowing cyan. */
public class BladeFamiliarRenderer extends MobRenderer<BladeFamiliarEntity, BladeFamiliarModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ancient_blade.png");
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ancient_blade_glow.png"));
    private static final float SCALE = 0.4F;

    public BladeFamiliarRenderer(EntityRendererProvider.Context context) {
        super(context, new BladeFamiliarModel(context.bakeLayer(BladeFamiliarModel.LAYER_LOCATION)), 0.2F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(BladeFamiliarEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(BladeFamiliarEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void setupRotations(BladeFamiliarEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        if (entity.isSpinning()) {
            // Ancestral Cyclone: two fast turns, easing out
            float t = entity.getCycloneProgress(partialTick);
            poseStack.mulPose(Axis.YP.rotationDegrees(720.0F * (1.0F - (1.0F - t) * (1.0F - t))));
        }
    }

    @Override
    protected float getFlipDegrees(BladeFamiliarEntity entity) {
        return 0.0F;
    }
}
