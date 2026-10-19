package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AgentDroneEntity;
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

/** Quadcopter combat drone: armoured core, red laser eye, four arms with spinning rotors and an under-slung cannon. */
public class AgentDroneModel extends HierarchicalModel<AgentDroneEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_drone"), "main");

    private final ModelPart root;
    private final ModelPart core;
    private final ModelPart[] rotors = new ModelPart[4];

    public AgentDroneModel(ModelPart root) {
        this.root = root;
        this.core = root.getChild("core");
        for (int i = 0; i < 4; i++) {
            this.rotors[i] = this.core.getChild("arm_" + i).getChild("rotor_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 3.0F, 6.0F)
                        .texOffs(0, 9).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(12, 12).addBox(-0.5F, 1.0F, -3.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        for (int i = 0; i < 4; i++) {
            float angle = (45.0F + 90.0F * i) * Mth.DEG_TO_RAD;
            PartDefinition arm = core.addOrReplaceChild("arm_" + i, CubeListBuilder.create()
                            .texOffs(0, 12).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F),
                    PartPose.offsetAndRotation(0.0F, -1.5F, 0.0F, 0.0F, angle, 0.0F));
            arm.addOrReplaceChild("rotor_" + i, CubeListBuilder.create()
                            .texOffs(0, 18).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 0.0F, 5.0F),
                    PartPose.offset(0.0F, -1.0F, 5.0F));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(AgentDroneEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.core.y += Mth.sin(ageInTicks * 0.2F) * 0.6F;
        this.core.xRot = 0.15F + Mth.sin(ageInTicks * 0.13F) * 0.05F;
        this.core.zRot = Mth.cos(ageInTicks * 0.11F) * 0.06F;
        for (int i = 0; i < 4; i++) {
            this.rotors[i].yRot = ageInTicks * (i % 2 == 0 ? 1.6F : -1.6F);
        }
        if (entity.isCharging()) {
            this.core.xRot += 0.25F; // dips its nose while aiming
        }
    }
}
