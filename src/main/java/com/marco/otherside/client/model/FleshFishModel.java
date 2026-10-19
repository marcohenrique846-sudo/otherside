package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.FleshFishAnimations;
import com.marco.otherside.entity.FleshFishEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Geometry and animation come from blockbench/flesh_fish.bbmodel
 * (regenerate with: python tools/bbmodel_to_java.py blockbench/flesh_fish.bbmodel FleshFish flesh_fish).
 */
public class FleshFishModel extends HierarchicalModel<FleshFishEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "flesh_fish"),
            "main"
    );

    private final ModelPart root;

    public FleshFishModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        return FleshFishGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(FleshFishEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        // "Andando" slither from the Blockbench file, driven by movement speed
        this.animateWalk(FleshFishAnimations.ANDANDO, limbSwing, limbSwingAmount, 4.0F, 2.5F);
    }
}
