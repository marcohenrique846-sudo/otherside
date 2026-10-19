package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AncientBladeEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Giant sword, tip down: pommel, leather grip, winged crossguard with a gem and a long runed blade.
 * The pivot sits at the middle of the sword so it can tilt, point and spin around its centre.
 * Model units: the renderer scales it by 1.5 (48 px tall = 4.5 blocks).
 */
public class AncientBladeModel extends HierarchicalModel<AncientBladeEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancient_blade"), "main");

    private static final float HALF_PI = Mth.HALF_PI;
    /** How deep (model px) the blade is buried while planted in the stone. */
    private static final float SINK = 13.4F;
    /** Drop (model px) that brings the flat-spinning blade to waist height. */
    private static final float SPIN_DROP = (float) ((2.25D - AncientBladeEntity.SPIN_HEIGHT) / 1.5D * 16.0D);

    private final ModelPart root;
    private final ModelPart blade;

    public AncientBladeModel(ModelPart root) {
        this.root = root;
        this.blade = root.getChild("blade");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("blade", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -24.0F, -2.0F, 4.0F, 3.0F, 4.0F)     // pommel
                        .texOffs(16, 0).addBox(-1.0F, -21.0F, -1.0F, 2.0F, 7.0F, 2.0F)    // grip
                        .texOffs(0, 10).addBox(-7.0F, -14.0F, -1.5F, 14.0F, 3.0F, 3.0F)   // crossguard
                        .texOffs(36, 0).addBox(-1.5F, -14.5F, -2.0F, 3.0F, 4.0F, 4.0F)    // gem housing
                        .texOffs(36, 10).addBox(-8.0F, -16.0F, -1.0F, 2.0F, 4.0F, 2.0F)   // left wing
                        .texOffs(46, 10).addBox(6.0F, -16.0F, -1.0F, 2.0F, 4.0F, 2.0F)    // right wing
                        .texOffs(0, 17).addBox(-2.0F, -11.0F, -0.5F, 4.0F, 31.0F, 1.0F)   // blade
                        .texOffs(12, 17).addBox(-1.0F, 20.0F, -0.5F, 2.0F, 3.0F, 1.0F)    // taper
                        .texOffs(20, 17).addBox(-0.5F, 23.0F, -0.5F, 1.0F, 1.0F, 1.0F),   // tip
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(AncientBladeEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float age = entity.getStateAge(ageInTicks);
        float pitch = headPitch * Mth.DEG_TO_RAD;
        float bob = Mth.sin(ageInTicks * 0.1F) * 1.2F;

        if (entity.deathTime > 0) {
            float shake = Math.min(1.0F, entity.deathTime / (float) AncientBladeEntity.DEATH_DURATION);
            this.blade.x = Mth.sin(ageInTicks * 2.7F) * shake * 1.5F;
            this.blade.zRot = Mth.sin(ageInTicks * 3.1F) * shake * 0.12F;
            this.blade.yRot = ageInTicks * 0.05F * shake * 4.0F;
            return;
        }

        switch (entity.getAttackState()) {
            case AncientBladeEntity.STATE_DORMANT -> {
                this.blade.y = SINK;
                this.blade.zRot = 0.1F;
                this.blade.xRot = 0.06F;
            }
            case AncientBladeEntity.STATE_AWAKENING -> {
                float pull = Mth.clamp(age / 30.0F, 0.0F, 1.0F);
                this.blade.y = SINK * (1.0F - pull * pull);
                float tremble = age < 30.0F ? (0.3F + pull) : Math.max(0.0F, 1.0F - (age - 30.0F) / 10.0F);
                this.blade.x = Mth.sin(ageInTicks * 2.3F) * 0.6F * tremble;
                this.blade.zRot = 0.1F * (1.0F - pull) + Mth.sin(ageInTicks * 1.9F) * 0.05F * tremble;
                if (age >= 30.0F) {
                    this.blade.yRot = (age - 30.0F) * 0.35F;
                }
            }
            case AncientBladeEntity.STATE_SLASH -> {
                this.blade.y = bob;
                this.blade.xRot = -HALF_PI * Mth.clamp(age / 5.0F, 0.0F, 1.0F);
                float wind = Mth.clamp(age / (float) AncientBladeEntity.SLASH_HIT, 0.0F, 1.0F);
                float swing = Mth.clamp((age - AncientBladeEntity.SLASH_HIT + 3.0F) / 4.0F, 0.0F, 1.0F);
                this.blade.yRot = -1.3F * wind + 2.8F * swing;
            }
            case AncientBladeEntity.STATE_LUNGE_WINDUP -> {
                float aim = Mth.clamp(age / 8.0F, 0.0F, 1.0F);
                this.blade.xRot = (-HALF_PI + pitch) * aim;
                this.blade.x = Mth.sin(ageInTicks * 3.0F) * 0.4F * aim;
                this.blade.z = 3.0F * aim; // drawn back
            }
            case AncientBladeEntity.STATE_LUNGING -> this.blade.xRot = -HALF_PI + pitch;
            case AncientBladeEntity.STATE_STUCK_WALL -> {
                this.blade.xRot = -HALF_PI + pitch;
                this.blade.z = -6.0F;
                this.blade.x = Mth.sin(ageInTicks * 2.0F) * 0.3F;
            }
            case AncientBladeEntity.STATE_STUCK_GROUND -> {
                this.blade.y = 8.0F;
                this.blade.zRot = 0.12F + Mth.sin(ageInTicks * 2.0F) * 0.02F;
            }
            case AncientBladeEntity.STATE_SPIN -> {
                float tilt = Mth.clamp(age / 6.0F, 0.0F, 1.0F);
                this.blade.y = SPIN_DROP * tilt;
                this.blade.xRot = -HALF_PI * tilt;
                this.blade.yRot = age * 0.9F;
            }
            case AncientBladeEntity.STATE_PLUNGE -> {
                int dropStart = AncientBladeEntity.PLUNGE_RISE + AncientBladeEntity.PLUNGE_HOVER;
                if (age < dropStart) {
                    this.blade.yRot = age * 0.25F;
                    this.blade.y = bob;
                } else {
                    this.blade.x = Mth.sin(ageInTicks * 3.0F) * 0.3F;
                }
            }
            case AncientBladeEntity.STATE_RAIN -> {
                float raise = Mth.clamp(age / 10.0F, 0.0F, 1.0F);
                float lower = Mth.clamp((AncientBladeEntity.RAIN_DURATION - age) / 8.0F, 0.0F, 1.0F);
                this.blade.xRot = Mth.PI * raise * lower;
                this.blade.yRot = age * 0.15F;
                this.blade.y = bob;
            }
            case AncientBladeEntity.STATE_WAVES -> {
                this.blade.y = bob;
                this.blade.xRot = -HALF_PI * Mth.clamp(age / 6.0F, 0.0F, 1.0F);
                float first = Mth.clamp((age - 9.0F) / 4.0F, 0.0F, 1.0F);
                float second = entity.isEnraged() ? Mth.clamp((age - 21.0F) / 4.0F, 0.0F, 1.0F) : 0.0F;
                this.blade.yRot = -1.2F + 2.4F * first - 2.4F * second;
            }
            case AncientBladeEntity.STATE_FURY -> {
                float spin = Math.min(age, 40.0F);
                this.blade.yRot = spin * spin * 0.02F;
                this.blade.x = Mth.sin(ageInTicks * 2.5F) * 0.4F;
            }
            default -> {
                // Idle / returning: hovering tip down, gently swaying
                this.blade.y = bob;
                this.blade.xRot = 0.12F + Mth.sin(ageInTicks * 0.07F) * 0.05F;
                this.blade.zRot = Mth.cos(ageInTicks * 0.06F) * 0.05F;
            }
        }
    }
}
