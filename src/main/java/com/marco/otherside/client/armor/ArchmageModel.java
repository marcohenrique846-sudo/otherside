package com.marco.otherside.client.armor;

import com.marco.otherside.OtherSide;
import com.marco.otherside.armor.MageAttire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.EnumMap;
import java.util.Map;

/**
 * 1.77.0: the shape of the Archmage's attire, one mesh a slot on one texture (tools/wizard_177_assets.py paints it, with
 * the same boxes): a wide-brimmed hat whose point bends back, a robe with a high collar, bell sleeves and a long skirt
 * that follows the legs, trousers with a sash, and cuffed boots.
 */
public final class ArchmageModel {

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> BAKED = new EnumMap<>(EquipmentSlot.class);

    private ArchmageModel() {
    }

    private static ModelLayerLocation layer(EquipmentSlot slot) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "archmage"), slot.getName());
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (EquipmentSlot slot : SLOTS) {
            event.registerLayerDefinition(layer(slot), () -> create(slot));
        }
    }

    /** A reload bakes the meshes anew. */
    public static void forget(EntityRenderersEvent.AddLayers event) {
        BAKED.clear();
    }

    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
                    return original;
                }
                HumanoidModel<LivingEntity> model = BAKED.computeIfAbsent(slot,
                        s -> new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer(s))));
                if (slot == EquipmentSlot.CHEST) {
                    // the skirt swings out with whichever leg goes furthest that way (and lies flat on one who sits)
                    float front = Math.min(original.rightLeg.xRot, original.leftLeg.xRot) - original.body.xRot;
                    float back = Math.max(original.rightLeg.xRot, original.leftLeg.xRot) - original.body.xRot;
                    ModelPart body = model.body;
                    body.getChild("skirt_front").xRot = Mth.clamp(front, -1.5F, 0.0F);
                    body.getChild("skirt_back").xRot = Mth.clamp(back, 0.0F, 1.5F);
                }
                return model;
            }
        }, MageAttire.ALL.stream().map(item -> item.get()).toArray(net.minecraft.world.item.Item[]::new));
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d, float grow) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(grow));
    }

    private static CubeListBuilder mirrored(int u, int v, float x, float y, float z, float w, float h, float d, float grow) {
        return CubeListBuilder.create().texOffs(u, v).mirror().addBox(x, y, z, w, h, d, new CubeDeformation(grow));
    }

    /** One slot's mesh: the humanoid's parts emptied, then this slot's pieces on them. */
    private static LayerDefinition create(EquipmentSlot slot) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        CubeListBuilder none = CubeListBuilder.create();
        PartDefinition head = root.addOrReplaceChild("head", none, PartPose.ZERO);
        root.addOrReplaceChild("hat", none, PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", none, PartPose.ZERO);
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", none, PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", none, PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", none, PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", none, PartPose.offset(1.9F, 12.0F, 0.0F));
        // (the chest's skirt is always there for its pose to be set, empty on the other slots)
        boolean chest = slot == EquipmentSlot.CHEST;
        PartDefinition front = body.addOrReplaceChild("skirt_front", chest ? box(40, 48, -4.5F, 0.0F, -0.5F, 9.0F, 11.0F, 1.0F, 0.15F) : none,
                PartPose.offset(0.0F, 12.0F, -2.4F));
        PartDefinition back = body.addOrReplaceChild("skirt_back", chest ? box(60, 48, -4.5F, 0.0F, -0.5F, 9.0F, 11.0F, 1.0F, 0.15F) : none,
                PartPose.offset(0.0F, 12.0F, 2.4F));
        switch (slot) {
            case HEAD -> {
                head.addOrReplaceChild("brim", box(0, 0, -7.0F, -8.8F, -7.0F, 14.0F, 1.0F, 14.0F, 0.0F), PartPose.ZERO);
                head.addOrReplaceChild("band", box(56, 0, -4.5F, -11.4F, -4.5F, 9.0F, 3.0F, 9.0F, 0.1F), PartPose.ZERO);
                head.addOrReplaceChild("buckle", box(40, 16, -1.5F, -11.4F, -5.4F, 3.0F, 3.0F, 1.0F, 0.0F), PartPose.ZERO);
                PartDefinition mid = head.addOrReplaceChild("mid", box(92, 0, -3.5F, -4.0F, -3.5F, 7.0F, 4.0F, 7.0F, 0.0F),
                        PartPose.offsetAndRotation(0.0F, -11.2F, 0.0F, -0.08F, 0.0F, 0.0F));
                PartDefinition upper = mid.addOrReplaceChild("upper", box(0, 16, -2.5F, -4.0F, -2.5F, 5.0F, 4.0F, 5.0F, 0.0F),
                        PartPose.offsetAndRotation(0.0F, -3.6F, 0.2F, -0.28F, 0.0F, 0.05F));
                PartDefinition tip = upper.addOrReplaceChild("tip", box(20, 16, -1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, 0.0F),
                        PartPose.offsetAndRotation(0.0F, -3.5F, 0.3F, -0.5F, 0.0F, 0.08F));
                tip.addOrReplaceChild("end", box(32, 16, -1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, 0.0F),
                        PartPose.offsetAndRotation(0.0F, -3.5F, 0.2F, -0.75F, 0.0F, 0.1F));
            }
            case CHEST -> {
                body.addOrReplaceChild("torso", box(0, 32, -4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, 0.55F), PartPose.ZERO);
                body.addOrReplaceChild("collar", box(24, 32, -5.0F, -3.0F, 2.2F, 10.0F, 4.0F, 1.0F, 0.0F),
                        PartPose.rotation(-0.12F, 0.0F, 0.0F));
                body.addOrReplaceChild("collar_right", box(46, 32, -5.4F, -1.8F, -0.4F, 1.0F, 3.0F, 3.0F, 0.0F), PartPose.ZERO);
                body.addOrReplaceChild("collar_left", mirrored(46, 32, 4.4F, -1.8F, -0.4F, 1.0F, 3.0F, 3.0F, 0.0F), PartPose.ZERO);
                body.addOrReplaceChild("belt", box(56, 32, -4.5F, 9.0F, -2.5F, 9.0F, 2.0F, 5.0F, 0.4F), PartPose.ZERO);
                body.addOrReplaceChild("mantle", box(92, 32, -5.0F, -0.4F, -3.0F, 10.0F, 2.0F, 6.0F, 0.25F), PartPose.ZERO);
                front.addOrReplaceChild("hem", none, PartPose.ZERO);
                back.addOrReplaceChild("hem", none, PartPose.ZERO);
                body.addOrReplaceChild("skirt_right", box(80, 48, -5.1F, 12.0F, -2.5F, 1.0F, 11.0F, 5.0F, 0.0F), PartPose.ZERO);
                body.addOrReplaceChild("skirt_left", mirrored(80, 48, 4.1F, 12.0F, -2.5F, 1.0F, 11.0F, 5.0F, 0.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("sleeve", box(0, 48, -3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, 0.45F), PartPose.ZERO);
                rightArm.addOrReplaceChild("cuff", box(16, 48, -3.5F, 5.6F, -2.5F, 5.0F, 4.0F, 5.0F, 0.35F), PartPose.ZERO);
                leftArm.addOrReplaceChild("sleeve", mirrored(0, 48, -1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, 0.45F), PartPose.ZERO);
                leftArm.addOrReplaceChild("cuff", mirrored(16, 48, -1.5F, 5.6F, -2.5F, 5.0F, 4.0F, 5.0F, 0.35F), PartPose.ZERO);
            }
            case LEGS -> {
                body.addOrReplaceChild("sash", box(16, 72, -4.0F, 9.0F, -2.0F, 8.0F, 3.0F, 4.0F, 0.35F), PartPose.ZERO);
                rightLeg.addOrReplaceChild("trouser", box(0, 72, -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, 0.25F), PartPose.ZERO);
                leftLeg.addOrReplaceChild("trouser", mirrored(0, 72, -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, 0.25F), PartPose.ZERO);
            }
            default -> {
                for (PartDefinition leg : new PartDefinition[]{rightLeg, leftLeg}) {
                    boolean right = leg == rightLeg;
                    leg.addOrReplaceChild("boot", right ? box(0, 96, -2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, 0.6F)
                            : mirrored(0, 96, -2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, 0.6F), PartPose.ZERO);
                    leg.addOrReplaceChild("toe", right ? box(16, 96, -2.0F, 10.4F, -4.4F, 4.0F, 2.0F, 2.0F, 0.2F)
                            : mirrored(16, 96, -2.0F, 10.4F, -4.4F, 4.0F, 2.0F, 2.0F, 0.2F), PartPose.ZERO);
                    leg.addOrReplaceChild("cuff", right ? box(28, 96, -2.5F, 5.2F, -2.5F, 5.0F, 2.0F, 5.0F, 0.55F)
                            : mirrored(28, 96, -2.5F, 5.2F, -2.5F, 5.0F, 2.0F, 5.0F, 0.55F), PartPose.ZERO);
                }
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
