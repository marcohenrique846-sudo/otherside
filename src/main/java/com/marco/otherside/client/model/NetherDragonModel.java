package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.NetherDragonAnimations;
import com.marco.otherside.nether.NetherDragonEntity;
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

/**
 * 1.95.0: geometry and animations come from blockbench/nether_dragon.bbmodel
 * (regenerate with: python tools/bbmodel_to_java.py blockbench/nether_dragon.bbmodel NetherDragon red_dragon). Each posture has the
 * wings folded or spread by itself, and they fade into one another, their weights always adding up to one.
 */
public class NetherDragonModel extends HierarchicalModel<NetherDragonEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "nether_dragon"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private float partial;

    public NetherDragonModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("dragao").getChild("corpo");
        this.neck = this.body.getChild("pescoco");
        this.head = this.neck.getChild("pescoco2").getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return NetherDragonGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void prepareMobModel(NetherDragonEntity dragon, float limbSwing, float limbSwingAmount, float partial) {
        this.partial = partial;
    }

    private void play(AnimationDefinition what, float seconds, float much) {
        if (much > 0.001F) {
            KeyframeAnimations.animate(this, what, (long) (seconds * 1000.0F), much, CACHE);
        }
    }

    @Override
    public void setupAnim(NetherDragonEntity dragon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float fly = dragon.fly(this.partial);
        float sit = dragon.sit(this.partial) * (1.0F - fly);
        float wary = dragon.wary(this.partial) * (1.0F - fly) * (1.0F - sit);
        float dance = dragon.dance(this.partial) * (1.0F - fly) * (1.0F - sit) * (1.0F - wary);
        float stand = 1.0F - fly - sit - wary - dance;
        float going = Math.min(1.0F, limbSwingAmount * 3.0F);
        this.play(NetherDragonAnimations.VOAR, Mth.lerp(this.partial, dragon.beatO, dragon.beat), fly);
        this.play(NetherDragonAnimations.SENTAR, ageInTicks / 20.0F, sit);
        this.play(NetherDragonAnimations.ROSNAR, ageInTicks / 20.0F, wary);
        this.play(NetherDragonAnimations.DANCAR, ageInTicks / 20.0F, dance);
        this.body.y += dragon.hop(this.partial) * dance * 1.6F;
        this.play(NetherDragonAnimations.ANDAR, limbSwing * 0.17F, stand * going);
        this.play(NetherDragonAnimations.PARADO, ageInTicks / 20.0F, stand * (1.0F - going));
        this.animate(dragon.spitState, NetherDragonAnimations.CUSPIR, ageInTicks);
        // on the wing it leans into its turns and points where it goes
        this.body.zRot += Mth.lerp(this.partial, dragon.bankO, dragon.bank) * Mth.DEG_TO_RAD * fly;
        float climb = Mth.lerp(this.partial, dragon.climbO, dragon.climb) * fly;
        this.body.xRot -= climb * 0.5F;
        this.neck.xRot += climb * 0.3F;
        float yaw = Mth.clamp(netHeadYaw, -58.0F, 58.0F) * Mth.DEG_TO_RAD * (1.0F - 0.7F * dance);
        float pitch = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD * (1.0F - 0.7F * dance);
        this.neck.yRot += yaw * 0.45F;
        this.head.yRot += yaw * 0.5F;
        this.neck.xRot += pitch * 0.3F;
        this.head.xRot += pitch * 0.6F;
    }
}
