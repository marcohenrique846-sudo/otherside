package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.ColossalDragonAnimations;
import com.marco.otherside.nether.ColossalDragonEntity;
import com.marco.otherside.nether.ColossalDragonPose;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * 1.96.0: geometry and animations come from blockbench/colossal_dragon.bbmodel (regenerate with:
 * python tools/bbmodel_to_java.py blockbench/colossal_dragon.bbmodel ColossalDragon colossal_ice_dragon). The postures fade into
 * one another as the small dragon's do ({@link NetherDragonModel}); the turns of the head are shared out along the whole neck.
 */
public class ColossalDragonModel extends HierarchicalModel<ColossalDragonEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "colossal_dragon"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart[] neck = new ModelPart[6];
    private final ModelPart head;
    private float partial;

    public ColossalDragonModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("dragao").getChild("corpo");
        ModelPart at = this.body;
        for (int i = 0; i < 6; i++) {
            at = at.getChild("pescoco" + (i + 1));
            this.neck[i] = at;
        }
        this.head = at.getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return ColossalDragonGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void prepareMobModel(ColossalDragonEntity dragon, float limbSwing, float limbSwingAmount, float partial) {
        this.partial = partial;
    }

    /** Where the opening between the jaws is as the model stands now, from the dragon's feet, in blocks. */
    public Vec3 mouth(float bodyYaw) {
        PoseStack pose = new PoseStack();
        this.root.translateAndRotate(pose);
        this.root.getChild("dragao").translateAndRotate(pose);
        this.body.translateAndRotate(pose);
        for (ModelPart part : this.neck) {
            part.translateAndRotate(pose);
        }
        this.head.translateAndRotate(pose);
        Vector3f p = pose.last().pose().transformPosition(new Vector3f(ColossalDragonPose.JAWS).div(16.0F));
        return new Vec3(-p.x, 1.501D - p.y, p.z).scale(16.0D / ColossalDragonEntity.TEXELS).yRot((180.0F - bodyYaw) * Mth.DEG_TO_RAD);
    }

    private void play(AnimationDefinition what, float seconds, float much) {
        if (much > 0.001F) {
            KeyframeAnimations.animate(this, what, (long) (seconds * 1000.0F), much, CACHE);
        }
    }

    @Override
    public void setupAnim(ColossalDragonEntity dragon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float fly = dragon.fly(this.partial);
        float glide = dragon.glide(this.partial);
        float sit = dragon.sit(this.partial) * (1.0F - fly);
        float stand = 1.0F - fly - sit;
        float going = Math.min(1.0F, limbSwingAmount * 2.5F);
        float seconds = ageInTicks / 20.0F;
        this.play(ColossalDragonAnimations.VOAR, Mth.lerp(this.partial, dragon.beatO, dragon.beat), fly * (1.0F - glide));
        this.play(ColossalDragonAnimations.PLANAR, seconds, fly * glide);
        this.play(ColossalDragonAnimations.DEITAR, seconds, sit);
        this.play(ColossalDragonAnimations.ANDAR, limbSwing * 0.11F, stand * going);
        this.play(ColossalDragonAnimations.PARADO, seconds, stand * (1.0F - going));
        this.animate(dragon.spitState, ColossalDragonAnimations.CUSPIR, ageInTicks);
        this.animate(dragon.roarState, ColossalDragonAnimations.RUGIR, ageInTicks);
        this.body.zRot += Mth.lerp(this.partial, dragon.bankO, dragon.bank) * Mth.DEG_TO_RAD * fly;
        float climb = Mth.lerp(this.partial, dragon.climbO, dragon.climb) * fly;
        this.body.xRot -= climb * ColossalDragonEntity.CLIMB;
        float yaw = Mth.clamp(netHeadYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        for (ModelPart part : this.neck) {
            part.yRot += yaw * 0.11F;
            part.xRot += pitch * 0.05F + climb * 0.03F;
        }
        this.head.yRot += yaw * 0.25F;
        this.head.xRot += pitch * 0.6F;
    }
}
