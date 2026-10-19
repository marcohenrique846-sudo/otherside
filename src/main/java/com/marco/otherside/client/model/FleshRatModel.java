package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.FleshRatAnimations;
import com.marco.otherside.entity.FleshRatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Geometry and animations come from blockbench/flesh_rat.bbmodel
 * (regenerate with: python tools/bbmodel_to_java.py blockbench/flesh_rat.bbmodel FleshRat flesh_rat).
 */
public class FleshRatModel extends HierarchicalModel<FleshRatEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "flesh_rat"),
            "main"
    );

    private final ModelPart root;
    private final ModelPart head;

    public FleshRatModel(ModelPart root) {
        // Culled: the ears are flat planes (zero-width boxes) whose two faces lie on the same plane; drawn
        // without culling (the default) both showed at once and fought each other
        super(net.minecraft.client.renderer.RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("FleshRatEntity").getChild("body").getChild("head");
    }

    public static LayerDefinition createBodyLayer() {
        return FleshRatGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(FleshRatEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += Mth.clamp(netHeadYaw, -30.0F, 30.0F) * Mth.DEG_TO_RAD;
        this.head.xRot += Mth.clamp(headPitch, -20.0F, 20.0F) * Mth.DEG_TO_RAD;
        this.animateWalk(FleshRatAnimations.ANDANDO, limbSwing, limbSwingAmount, 2.5F, 2.5F);
        this.animate(entity.idleState, FleshRatAnimations.PARADO, ageInTicks);
        this.animate(entity.attackState, FleshRatAnimations.ATAQUE, ageInTicks);
    }
}
