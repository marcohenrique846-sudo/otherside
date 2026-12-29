package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.AgentB75Animations;
import com.marco.otherside.entity.AgentB75Entity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Agent B-75 model. Geometry and keyframe animations are generated from blockbench/agent_b75.bbmodel. */
public class AgentB75Model extends HierarchicalModel<AgentB75Entity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_b75"), "main");
    public static final ModelLayerLocation SHIELD_LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_b75"), "shield");

    private final ModelPart root;
    private final ModelPart up;
    private final ModelPart head;

    public AgentB75Model(ModelPart root) {
        this.root = root;
        this.up = root.getChild("agent").getChild("body").getChild("up");
        this.head = this.up.getChild("head");
    }

    public static LayerDefinition createBodyLayer() {
        return AgentB75Geometry.create(CubeDeformation.NONE);
    }

    public static LayerDefinition createShieldLayer() {
        return AgentB75Geometry.create(new CubeDeformation(1.5F));
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(AgentB75Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        if (entity.isDormant()) {
            this.animate(entity.sitState, AgentB75Animations.SENTADO, ageInTicks);
            return;
        }
        if (entity.deathTime > 0 || entity.getAttackState() == AgentB75Entity.STATE_DYING) {
            this.animate(entity.deathState, AgentB75Animations.MORTE, ageInTicks);
            return;
        }
        // whole poses of their own, from the sitting pose to the standing stance (and back), and worn out
        switch (entity.getAttackState()) {
            case AgentB75Entity.STATE_WAKING -> {
                this.animate(entity.wakeState, AgentB75Animations.LEVANTAR, ageInTicks);
                return;
            }
            case AgentB75Entity.STATE_SITTING_DOWN -> {
                this.animate(entity.sitDownState, AgentB75Animations.SENTAR, ageInTicks);
                return;
            }
            case AgentB75Entity.STATE_TIRED -> {
                this.animate(entity.tiredState, AgentB75Animations.CANSADO, ageInTicks);
                return;
            }
            default -> {
            }
        }

        if (entity.getAttackState() == AgentB75Entity.STATE_IDLE) {
            this.head.yRot += netHeadYaw * Mth.DEG_TO_RAD;
            this.head.xRot += headPitch * Mth.DEG_TO_RAD;
            this.animateWalk(AgentB75Animations.ANDAR, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        }
        this.animate(entity.idleState, AgentB75Animations.PARADO, ageInTicks);
        this.animate(entity.punchState, AgentB75Animations.SOCO, ageInTicks);
        this.animate(entity.punch2State, AgentB75Animations.SOCO_2, ageInTicks);
        this.animate(entity.slamState, AgentB75Animations.ESMAGAR, ageInTicks);
        this.animate(entity.sweepState, AgentB75Animations.VARREDURA, ageInTicks);
        this.animate(entity.tentacleState, AgentB75Animations.TENTACULOS, ageInTicks);
        this.animate(entity.overdriveState, AgentB75Animations.SOBRECARGA, ageInTicks);
        this.animate(entity.laserState, AgentB75Animations.LASER, ageInTicks);
        this.animate(entity.dronesState, AgentB75Animations.DRONES, ageInTicks);
        this.animate(entity.leapState, AgentB75Animations.SALTO, ageInTicks);
        this.animate(entity.landState, AgentB75Animations.POUSO, ageInTicks);
        this.animate(entity.empState, AgentB75Animations.EMP, ageInTicks);
        this.animate(entity.orbitalState, AgentB75Animations.ORBITAL, ageInTicks);
        if (entity.getAttackState() == AgentB75Entity.STATE_SWEEP) {
            // it turns as far as the light does: the trunk some, the head the rest
            float t = ageInTicks - entity.tickCount + entity.getStateAge(0.0F);
            float there = Mth.clamp((t - 4.0F) / 8.0F, 0.0F, 1.0F) * Mth.clamp((AgentB75Entity.SWEEP_DURATION - t) / 9.0F, 0.0F, 1.0F);
            float turn = AgentB75Entity.sweepAngle(t) * there * Mth.DEG_TO_RAD;
            this.up.yRot += turn * 0.45F;
            this.head.yRot += turn * 0.55F;
        }
    }

    /** From the space of the entity (blocks, from its feet, already turned with its body) to that of a part, as it is posed now. */
    public void toPart(com.mojang.blaze3d.vertex.PoseStack stack, String... path) {
        ModelPart part = this.root;
        part.translateAndRotate(stack);
        for (String name : path) {
            part = part.getChild(name);
            part.translateAndRotate(stack);
        }
    }
}
