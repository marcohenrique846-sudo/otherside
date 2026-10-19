package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.ButterflyEntity;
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

/** Butterfly: slim body, head with antennae and two flat wings that flap (slowly while resting on a flower). */
public class ButterflyModel extends HierarchicalModel<ButterflyEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "butterfly"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart leftWing;
    private final ModelPart rightWing;

    public ButterflyModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.leftWing = this.body.getChild("left_wing");
        this.rightWing = this.body.getChild("right_wing");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-0.5F, -0.5F, -2.5F, 1.0F, 1.0F, 5.0F)            // thorax/abdomen
                        .texOffs(12, 16).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 2.0F)           // head
                        .texOffs(0, 23).addBox(-1.5F, -3.0F, -4.0F, 3.0F, 2.0F, 0.0F),           // antennae
                PartPose.offset(0.0F, 21.0F, 0.0F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(0.0F, 0.0F, -3.5F, 6.0F, 0.0F, 7.0F),
                PartPose.offset(0.5F, -0.5F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 7).mirror().addBox(-6.0F, 0.0F, -3.5F, 6.0F, 0.0F, 7.0F),
                PartPose.offset(-0.5F, -0.5F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(ButterflyEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float flap;
        if (entity.isResting() || entity.onGround()) {
            // Wings held up together, opening slowly
            flap = 1.15F + Mth.sin(ageInTicks * 0.12F) * 0.35F;
        } else {
            flap = 0.25F + Mth.sin(ageInTicks * 1.7F + entity.getId()) * 0.95F;
            this.body.y += Mth.sin(ageInTicks * 0.35F) * 0.8F;
            this.body.xRot = -0.15F;
        }
        this.leftWing.zRot = -flap;
        this.rightWing.zRot = flap;
    }
}
