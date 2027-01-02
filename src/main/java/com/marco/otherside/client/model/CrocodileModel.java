package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.CrocodileEntity;
import com.marco.otherside.client.animation.CrocodileAnimations;
import net.minecraft.client.animation.AnimationDefinition;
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

/** 1.105.0: the crocodiles, from blockbench/crocodile.bbmodel. */
public class CrocodileModel extends HierarchicalModel<CrocodileEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "crocodile"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] tail = new ModelPart[4];
    private float partial;

    public CrocodileModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("crocodilo").getChild("corpo");
        this.head = this.body.getChild("cabeca");
        ModelPart from = this.body;
        for (int i = 0; i < 4; i++) {
            from = this.tail[i] = from.getChild("cauda" + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        return CrocodileGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void prepareMobModel(CrocodileEntity crocodile, float limbSwing, float limbSwingAmount, float partial) {
        this.partial = partial;
    }

    private void play(AnimationDefinition animation, float ticks, float much) {
        if (much > 0.001F) {
            KeyframeAnimations.animate(this, animation, (long) (ticks * 50.0F), much, CACHE);
        }
    }

    @Override
    public void setupAnim(CrocodileEntity crocodile, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float swim = crocodile.swimming(this.partial);
        float lie = crocodile.lying(this.partial) * (1.0F - swim);
        float going = Math.min(1.0F, limbSwingAmount * 3.0F) * (1.0F - swim) * (1.0F - lie);
        // (in the water the tail beats as fast as it goes; adrift it hardly stirs)
        float beat = Mth.clamp(limbSwingAmount * 2.2F, 0.0F, 1.0F);
        // (1.107.0: adrift it paddles; at speed the legs are laid back and the tail does it; under the water it is all one long wave)
        float under = swim * crocodile.under(this.partial), over = swim - under;
        this.play(CrocodileAnimations.REMAR, limbSwing * 1.2F + ageInTicks * 0.6F, over * (1.0F - beat));
        this.play(CrocodileAnimations.NADAR, limbSwing * 1.5F + ageInTicks * 0.35F, over * beat);
        this.play(CrocodileAnimations.SUBMERSO, limbSwing * 1.3F + ageInTicks * 0.55F, under);
        this.animate(crocodile.dive, CrocodileAnimations.MERGULHAR, ageInTicks);
        this.animate(crocodile.rise, CrocodileAnimations.EMERGIR, ageInTicks);
        this.play(CrocodileAnimations.REPOUSO, ageInTicks, lie);
        this.play(CrocodileAnimations.ANDAR, limbSwing * 2.1F, going);
        this.play(CrocodileAnimations.PARADO, ageInTicks, (1.0F - going) * (1.0F - swim) * (1.0F - lie));
        this.animate(crocodile.state(0), CrocodileAnimations.MORDER, ageInTicks);
        this.animate(crocodile.state(1), CrocodileAnimations.SOPRAR, ageInTicks);
        this.animate(crocodile.state(2), CrocodileAnimations.GIRAR, ageInTicks);
        this.head.yRot += Mth.clamp(netHeadYaw, -35.0F, 35.0F) * Mth.DEG_TO_RAD * (1.0F - 0.6F * lie);
        this.head.xRot += Mth.clamp(headPitch, -22.0F, 16.0F) * Mth.DEG_TO_RAD * (1.0F - lie);
        if (swim > 0.0F) {
            this.body.xRot += Mth.clamp(crocodile.getViewXRot(this.partial), -20.0F, 20.0F) * Mth.DEG_TO_RAD * over * 0.3F;
            // as steep as it goes, the tail a little late
            float steep = -crocodile.pitch(this.partial) * Mth.DEG_TO_RAD * swim;
            this.body.xRot += steep;
            this.head.xRot -= steep * 0.25F;
            for (ModelPart part : this.tail) {
                part.xRot -= steep * 0.16F;
            }
        }
    }
}
