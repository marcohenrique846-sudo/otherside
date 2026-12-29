package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.HollowStalkerEntity;
import com.marco.otherside.client.animation.HollowStalkerAnimations;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** 1.101.0: the Hollow Stalker, from blockbench/hollow_stalker.bbmodel. */
public class HollowStalkerModel extends HierarchicalModel<HollowStalkerEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "hollow_stalker"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;

    public HollowStalkerModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.neck = root.getChild("espreitador").getChild("corpo").getChild("tronco").getChild("peito").getChild("pescoco");
        this.head = this.neck.getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return HollowStalkerGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(HollowStalkerEntity stalker, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float going = Math.min(1.0F, limbSwingAmount * 3.0F);
        if (going > 0.001F) {
            KeyframeAnimations.animate(this, HollowStalkerAnimations.ANDAR, (long) (limbSwing * 125.0F), going, CACHE);
        }
        if (going < 0.999F) {
            KeyframeAnimations.animate(this, HollowStalkerAnimations.PARADO, (long) (ageInTicks * 50.0F), 1.0F - going, CACHE);
        }
        // the lights keep their own time, however it goes
        for (int i = 1; i <= 3; i++) {
            ModelPart orb = this.root.getChild("espreitador").getChild("orbe_" + i);
            orb.resetPose();
            orb.yRot = ageInTicks * (i == 2 ? -0.045F : 0.05F + i * 0.006F);
            orb.y += Mth.sin(ageInTicks * 0.08F + i * 2.0F) * 2.5F;
        }
        this.animate(stalker.state(HollowStalkerEntity.CLAWS.id()), HollowStalkerAnimations.GOLPEAR, ageInTicks);
        this.animate(stalker.state(HollowStalkerEntity.SCREAM.id()), HollowStalkerAnimations.GRITAR, ageInTicks);
        float yaw = Mth.clamp(netHeadYaw, -55.0F, 55.0F) * Mth.DEG_TO_RAD;
        this.neck.yRot += yaw * 0.3F;
        this.head.yRot += yaw * 0.6F;
        this.head.xRot += Mth.clamp(headPitch, -30.0F, 40.0F) * Mth.DEG_TO_RAD * 0.8F;
    }
}
