package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.BladeFamiliarEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The pet blade: same geometry as the Ancient Blade boss ({@link AncientBladeModel#createBodyLayer()}), rendered small. */
public class BladeFamiliarModel extends HierarchicalModel<BladeFamiliarEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "blade_familiar"), "main");

    private static final float SINK = 13.4F;

    private final ModelPart root;
    private final ModelPart blade;

    public BladeFamiliarModel(ModelPart root) {
        this.root = root;
        this.blade = root.getChild("blade");
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(BladeFamiliarEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        if (entity.isInSittingPose()) {
            // Planted in the ground, waiting
            this.blade.y = SINK;
            this.blade.zRot = 0.1F;
            return;
        }
        float partial = ageInTicks - entity.tickCount;
        float strike = entity.getStrikeProgress(partial);
        this.blade.y = Mth.sin(ageInTicks * 0.15F) * 1.5F;
        if (entity.isFighting() || strike > 0.0F) {
            // Combat: point at the target, swing across it on each strike
            this.blade.xRot = -Mth.HALF_PI + headPitch * Mth.DEG_TO_RAD;
            this.blade.yRot = strike > 0.0F ? Mth.sin(strike * Mth.PI) * 1.6F - 0.8F * strike : 0.0F;
        } else {
            this.blade.xRot = 0.18F + Mth.sin(ageInTicks * 0.08F) * 0.06F;
            this.blade.zRot = Mth.cos(ageInTicks * 0.07F) * 0.08F;
        }
    }
}
