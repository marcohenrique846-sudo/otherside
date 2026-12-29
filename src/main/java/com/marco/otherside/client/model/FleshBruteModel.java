package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.FleshBruteEntity;
import com.marco.otherside.client.animation.FleshBruteAnimations;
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

/** 1.101.0: the Flesh Brute, from blockbench/flesh_brute.bbmodel. */
public class FleshBruteModel extends HierarchicalModel<FleshBruteEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "flesh_brute"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;

    public FleshBruteModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.neck = root.getChild("bruto").getChild("corpo").getChild("tronco").getChild("peito").getChild("pescoco");
        this.head = this.neck.getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return FleshBruteGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(FleshBruteEntity brute, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        if (brute.beingBorn()) {
            this.animate(brute.birthState, FleshBruteAnimations.NASCER, ageInTicks);
            return;
        }
        float going = Math.min(1.0F, limbSwingAmount * 2.5F);
        if (going > 0.001F) {
            KeyframeAnimations.animate(this, FleshBruteAnimations.ANDAR, (long) (limbSwing * 75.0F), going, CACHE);
        }
        if (going < 0.999F) {
            KeyframeAnimations.animate(this, FleshBruteAnimations.PARADO, (long) (ageInTicks * 50.0F), 1.0F - going, CACHE);
        }
        this.animate(brute.state(FleshBruteEntity.CLAWS.id()), FleshBruteAnimations.GOLPEAR, ageInTicks);
        this.animate(brute.state(FleshBruteEntity.POUNCE.id()), FleshBruteAnimations.SALTAR, ageInTicks);
        float yaw = Mth.clamp(netHeadYaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD;
        this.neck.yRot += yaw * 0.35F;
        this.head.yRot += yaw * 0.65F;
        this.head.xRot += Mth.clamp(headPitch, -35.0F, 40.0F) * Mth.DEG_TO_RAD * 0.8F;
    }
}
