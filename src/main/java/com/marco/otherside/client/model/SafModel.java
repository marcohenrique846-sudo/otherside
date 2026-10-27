package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SafEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Saf's big monitor (from the user's Blockbench model {@code blockbench/saf.bbmodel}): a frame round a screen 44 pixels
 * wide, the screen on the front (north) face of the body. 128x128 texture; one texture per face of hers.
 */
public class SafModel extends EntityModel<SafEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf"), "main");

    private final ModelPart root;

    public SafModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        // Blockbench (x, y, z) -> model (-x, 24 - y, z)
        mesh.getRoot().addOrReplaceChild("monitor", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-24.0F, 22.0F, -5.0F, 48.0F, 2.0F, 11.0F)
                .texOffs(0, 64).addBox(22.0F, -5.0F, -5.0F, 2.0F, 27.0F, 11.0F)
                .texOffs(0, 51).addBox(-24.0F, -7.0F, -5.0F, 48.0F, 2.0F, 11.0F)
                .texOffs(26, 64).addBox(-24.0F, -5.0F, -5.0F, 2.0F, 27.0F, 11.0F)
                .texOffs(0, 0).addBox(-22.0F, -5.0F, -3.0F, 44.0F, 27.0F, 11.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(SafEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
