package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.TrainingDummyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Training Dummy: a wooden base and post, and on it a straw body with a target on the chest, straw arms held out and a
 * sack head with a stitched face. Hit, the body rocks back and forth on the post, less and less.
 */
public class TrainingDummyModel extends HierarchicalModel<TrainingDummyEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "training_dummy"), "main");

    private final ModelPart root;
    private final ModelPart body;

    public TrainingDummyModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("stand").getChild("body");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // the base on the ground and the post (the ground is y = 24)
        PartDefinition stand = root.addOrReplaceChild("stand", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                        .texOffs(44, 16).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 10.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // the body rocks about the top of the post
        stand.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                        .texOffs(0, 0).addBox(-4.0F, -20.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                        .texOffs(24, 16).addBox(-10.0F, -11.0F, -2.0F, 6.0F, 4.0F, 4.0F)
                        .texOffs(24, 24).addBox(4.0F, -11.0F, -2.0F, 6.0F, 4.0F, 4.0F),
                PartPose.offset(0.0F, -12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(TrainingDummyEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float hit = entity.hurtTime > 0 ? entity.hurtTime - (ageInTicks - entity.tickCount) : 0.0F;
        if (hit > 0.0F) {
            // rocked back by the hit, swinging less and less
            this.body.xRot = Mth.sin(hit * 1.3F) * hit * 0.035F;
            this.body.zRot = Mth.cos(hit * 1.1F) * hit * 0.012F;
        }
    }
}
