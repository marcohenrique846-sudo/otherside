package com.marco.otherside.client.flesh;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.FleshAmalgamAnimations;
import com.marco.otherside.client.model.FleshAmalgamGeometry;
import com.marco.otherside.flesh.FleshAmalgamEntity;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import org.joml.Vector3f;

/** 1.106.0: the Flesh Amalgam, from blockbench/flesh_amalgam.bbmodel. */
public class FleshAmalgamModel extends HierarchicalModel<FleshAmalgamEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "flesh_amalgam"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart eye;
    private final ModelPart left;
    private final ModelPart right;

    public FleshAmalgamModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        ModelPart first = root.getChild("raiz").getChild("base").getChild("dobra1");
        this.body = first.getChild("dobra2").getChild("dobra3").getChild("tronco");
        this.head = this.body.getChild("cabeca");
        this.eye = this.head.getChild("olho");
        this.left = first.getChild("tentaculo_E_0");
        this.right = first.getChild("tentaculo_D_0");
    }

    public static LayerDefinition createBodyLayer() {
        return FleshAmalgamGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    private static boolean out(AnimationState state, float seconds) {
        return state.isStarted() && state.getAccumulatedTime() < seconds * 1000.0F;
    }

    @Override
    public void setupAnim(FleshAmalgamEntity flesh, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.left.visible = false;
        this.right.visible = false;
        if (flesh.isDeadOrDying()) {
            this.animate(flesh.deathState, FleshAmalgamAnimations.MORRER, ageInTicks);
            return;
        }
        if (flesh.phase() == FleshAmalgamEntity.RISING && out(flesh.riseState, 3.0F) || flesh.phase() == FleshAmalgamEntity.RISING && flesh.age(0.0F) < 2.0F) {
            this.animate(flesh.riseState, FleshAmalgamAnimations.SURGIR, ageInTicks);
            return;
        }
        float going = Math.min(1.0F, limbSwingAmount * 4.0F);
        if (going > 0.001F) {
            KeyframeAnimations.animate(this, FleshAmalgamAnimations.ARRASTAR, (long) (limbSwing * 260.0F), going, CACHE);
        }
        if (going < 0.999F) {
            KeyframeAnimations.animate(this, FleshAmalgamAnimations.PARADO, (long) (ageInTicks * (flesh.raging() ? 80.0F : 50.0F)), 1.0F - going, CACHE);
        }
        AnimationState lash = flesh.state(FleshAmalgamEntity.LASH.id());
        AnimationState sweep = flesh.state(FleshAmalgamEntity.SWEEP.id());
        this.animate(flesh.state(FleshAmalgamEntity.SPIT.id()), FleshAmalgamAnimations.CUSPIR, ageInTicks);
        this.animate(lash, FleshAmalgamAnimations.CHICOTEAR, ageInTicks);
        this.animate(sweep, FleshAmalgamAnimations.VARRER, ageInTicks);
        this.animate(flesh.state(FleshAmalgamEntity.SLAM.id()), FleshAmalgamAnimations.ESMAGAR, ageInTicks);
        this.left.visible = out(lash, 1.88F);
        this.right.visible = out(sweep, 2.08F);
        // what is over its folds turns to them a little, its eye more
        float yaw = Mth.clamp(netHeadYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        this.body.yRot += yaw * 0.18F;
        this.head.yRot += yaw * 0.3F;
        this.eye.yRot += yaw * 0.35F;
        this.eye.xRot += Mth.clamp(headPitch, -30.0F, 40.0F) * Mth.DEG_TO_RAD * 0.5F;
    }
}
