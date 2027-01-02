package com.marco.otherside.client.flesh;

import com.marco.otherside.OtherSide;
import com.marco.otherside.flesh.BloodClotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** 1.106.0: a clot of blood in the air: three lumps that tumble and wobble, drawn out along its way. */
public class BloodClotRenderer extends EntityRenderer<BloodClotEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "blood_clot"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/blood_clot.png");

    private final ModelPart root;

    public BloodClotRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.root = context.bakeLayer(LAYER);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("a", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("b", CubeListBuilder.create().texOffs(0, 16).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(3.0F, 2.0F, 1.0F, 0.6F, 0.4F, 0.8F));
        mesh.getRoot().addOrReplaceChild("c", CubeListBuilder.create().texOffs(24, 16).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-3.0F, -3.0F, 3.0F, 0.3F, 0.9F, 0.2F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(BloodClotEntity clot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = clot.tickCount + partial;
        pose.pushPose();
        pose.translate(0.0D, 0.25D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, clot.yRotO, clot.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, clot.xRotO, clot.getXRot())));
        float wobble = 0.12F * Mth.sin(t * 1.3F);
        pose.scale(0.95F - wobble, 0.95F + wobble, 1.35F);
        pose.mulPose(Axis.ZP.rotationDegrees(t * 21.0F));
        this.root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(clot, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodClotEntity clot) {
        return TEXTURE;
    }
}
