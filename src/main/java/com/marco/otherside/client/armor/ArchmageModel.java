package com.marco.otherside.client.armor;

import com.marco.otherside.OtherSide;
import com.marco.otherside.armor.MageAttire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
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
import java.util.HashMap;
import java.util.Map;

/**
 * 1.77.0: the shape of the Archmage's attire, one mesh a slot on one texture. Since 1.102.0 it is the one of Marco's sheet, modelled in Blockbench
 * (tools/archmage_1102_model.py and .js) and kept in {@link ArchmageParts}: a peaked hood with a golden border, shoulder guards, a strap, a
 * long cape that trails behind the legs, a tabard that swings before them, guards and boots.
 */
public final class ArchmageModel {

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> BAKED = new EnumMap<>(EquipmentSlot.class);

    /** Where the cape and the tabard hang from the body. */
    private static final float[] CAPE = {0.0F, 2.6F, 3.4F};
    private static final float[] TABARD = {0.0F, 11.0F, -3.0F};
    private static final float[] NONE = {0.0F, 0.0F, 0.0F};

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
                // the cape trails behind the hindmost leg and lifts as one runs; the tabard hangs before the foremost
                float bent = original.body.xRot;
                float back = Math.max(original.rightLeg.xRot, original.leftLeg.xRot) - bent;
                float front = Math.min(original.rightLeg.xRot, original.leftLeg.xRot) - bent;
                float pace = wearer == null ? 0.0F : Math.min(1.0F, wearer.walkAnimation.speed());
                float breath = wearer == null ? 0.0F : Mth.sin(wearer.tickCount * 0.07F) * 0.012F;
                float fall = wearer == null || wearer.onGround() ? 0.0F : (float) Mth.clamp(-wearer.getDeltaMovement().y * 0.9D, 0.0D, 1.1D);
                // (wings or a pack on the back take the cape's place)
                model.body.getChild("cape").visible = !(wearer instanceof net.minecraft.world.entity.player.Player player && com.marco.otherside.accessory.Accessories.coversBack(player));
                model.body.getChild("cape").xRot = Mth.clamp(Math.max(back * 0.9F, 0.35F * pace) + 0.075F + breath + fall, 0.06F, 1.5F);
                model.body.getChild("tabard").xRot = Mth.clamp(front - 0.05F, -1.5F, -0.2F);
                return model;
            }
        }, MageAttire.ALL.stream().map(item -> item.get()).toArray(net.minecraft.world.item.Item[]::new));
    }

    /** One slot's mesh: the humanoid's parts emptied, then this slot's boxes on them. */
    private static LayerDefinition create(EquipmentSlot slot) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        CubeListBuilder none = CubeListBuilder.create();
        Map<String, PartDefinition> bones = new HashMap<>();
        bones.put("head", root.addOrReplaceChild("head", none, PartPose.ZERO));
        root.addOrReplaceChild("hat", none, PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", none, PartPose.ZERO);
        bones.put("body", body);
        bones.put("right_arm", root.addOrReplaceChild("right_arm", none, PartPose.offset(-5.0F, 2.0F, 0.0F)));
        bones.put("left_arm", root.addOrReplaceChild("left_arm", none, PartPose.offset(5.0F, 2.0F, 0.0F)));
        bones.put("right_leg", root.addOrReplaceChild("right_leg", none, PartPose.offset(-1.9F, 12.0F, 0.0F)));
        bones.put("left_leg", root.addOrReplaceChild("left_leg", none, PartPose.offset(1.9F, 12.0F, 0.0F)));
        // (the moving pieces are there on every slot, for their pose to be set, empty on the others)
        bones.put("cape", body.addOrReplaceChild("cape", none, PartPose.offset(CAPE[0], CAPE[1], CAPE[2])));
        bones.put("tabard", body.addOrReplaceChild("tabard", none, PartPose.offset(TABARD[0], TABARD[1], TABARD[2])));
        for (ArchmageParts.Part p : ArchmageParts.ALL) {
            if (p.slot() == slot) {
                float[] from = "cape".equals(p.group()) ? CAPE : "tabard".equals(p.group()) ? TABARD : NONE;
                bones.get(p.group() == null ? p.bone() : p.group()).addOrReplaceChild(p.name(),
                        CubeListBuilder.create().texOffs(p.u(), p.v()).addBox(p.x(), p.y(), p.z(), p.w(), p.h(), p.d(), new CubeDeformation(p.grow())),
                        PartPose.offsetAndRotation(p.px() - from[0], p.py() - from[1], p.pz() - from[2], p.rx(), p.ry(), p.rz()));
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
