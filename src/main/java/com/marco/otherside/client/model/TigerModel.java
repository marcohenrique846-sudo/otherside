package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.TigerAnimations;
import com.marco.otherside.entity.TigerEntity;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * 1.93.0: geometry and animations come from blockbench/tiger.bbmodel
 * (regenerate with: python tools/bbmodel_to_java.py blockbench/tiger.bbmodel Tiger tiger). The postures fade into one another.
 */
public class TigerModel extends HierarchicalModel<TigerEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "tiger"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private float partial;

    public TigerModel(ModelPart root) {
        super(net.minecraft.client.renderer.RenderType::entityCutoutNoCull);
        this.root = root;
        this.neck = root.getChild("tigre").getChild("corpo").getChild("peito").getChild("pescoco");
        this.head = this.neck.getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return TigerGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void prepareMobModel(TigerEntity tiger, float limbSwing, float limbSwingAmount, float partial) {
        this.partial = partial;
    }

    private void play(AnimationDefinition what, float seconds, float much) {
        if (much > 0.001F) {
            KeyframeAnimations.animate(this, what, (long) (seconds * 1000.0F), much, CACHE);
        }
    }

    @Override
    public void setupAnim(TigerEntity tiger, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float stalk = tiger.posture(TigerEntity.STALK, this.partial);
        float run = tiger.posture(TigerEntity.RUN, this.partial);
        float leap = tiger.posture(TigerEntity.POUNCE, this.partial);
        float rest = tiger.posture(TigerEntity.REST, this.partial);
        float roar = tiger.posture(TigerEntity.ROAR, this.partial);
        float up = 1.0F - Math.max(leap, rest);
        float going = Math.min(1.0F, limbSwingAmount * 2.6F);
        // the steps go by the ground covered: so many seconds of each gait for a block's worth of limbSwing
        this.play(TigerAnimations.ANDAR, limbSwing * 0.21F, going * up * (1.0F - run) * (1.0F - stalk));
        this.play(TigerAnimations.CORRER, limbSwing * 0.052F, going * up * run);
        this.play(TigerAnimations.ESPREITAR, limbSwing * 0.33F, up * stalk);
        this.play(TigerAnimations.SALTAR, ageInTicks / 20.0F, leap);
        this.play(TigerAnimations.DEITAR, ageInTicks / 20.0F, rest);
        this.play(TigerAnimations.PARADO, ageInTicks / 20.0F, (1.0F - going) * up * (1.0F - stalk) * (1.0F - roar));
        this.animate(tiger.roarState, TigerAnimations.RUGIR, ageInTicks);
        this.animate(tiger.attackState, TigerAnimations.ATACAR, ageInTicks);
        float yaw = Mth.clamp(netHeadYaw, -56.0F, 56.0F) * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(headPitch, -34.0F, 34.0F) * Mth.DEG_TO_RAD;
        this.neck.yRot += yaw * 0.42F;
        this.head.yRot += yaw * 0.58F;
        this.neck.xRot += pitch * 0.35F;
        this.head.xRot += pitch * 0.65F;
    }
}
