package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.HollowDeerEntity;
import com.marco.otherside.client.animation.HollowDeerAnimations;
import net.minecraft.client.Minecraft;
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

/** 1.101.0: the Hollow Deer, from blockbench/hollow_deer.bbmodel. */
public class HollowDeerModel extends HierarchicalModel<HollowDeerEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "hollow_deer"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;

    public HollowDeerModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.neck = root.getChild("veado").getChild("corpo").getChild("pescoco");
        this.head = this.neck.getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return HollowDeerGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(HollowDeerEntity deer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float going = Math.min(1.0F, limbSwingAmount * 3.0F);
        float gallop = deer.gallop(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) * going;
        if (gallop > 0.001F) {
            KeyframeAnimations.animate(this, HollowDeerAnimations.GALOPAR, (long) (ageInTicks * 50.0F), gallop, CACHE);
        }
        float walk = going - gallop;
        if (walk > 0.001F) {
            KeyframeAnimations.animate(this, HollowDeerAnimations.ANDAR, (long) (limbSwing * 115.0F), walk, CACHE);
        }
        if (going < 0.999F) {
            KeyframeAnimations.animate(this, HollowDeerAnimations.PARADO, (long) (ageInTicks * 50.0F), 1.0F - going, CACHE);
        }
        this.animate(deer.state(HollowDeerEntity.GORE.id()), HollowDeerAnimations.CHIFRAR, ageInTicks);
        this.animate(deer.state(HollowDeerEntity.STAMP.id()), HollowDeerAnimations.EMPINAR, ageInTicks);
        float yaw = Mth.clamp(netHeadYaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD * (1.0F - gallop);
        this.neck.yRot += yaw * 0.4F;
        this.head.yRot += yaw * 0.5F;
        this.head.xRot += Mth.clamp(headPitch, -30.0F, 40.0F) * Mth.DEG_TO_RAD * 0.7F * (1.0F - gallop);
    }
}
