package com.marco.otherside.item;

import com.marco.otherside.OtherSide;
import com.marco.otherside.armor.MageAttire;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A piece of the Archmage's attire (1.77.0, {@link MageAttire}), drawn with its own shape (client/armor/ArchmageModel). */
public class MageAttireItem extends ArmorItem {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/models/armor/archmage.png");

    public MageAttireItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return TEXTURE;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String set = "item.otherside.archmage.";
        tooltip.add(Component.translatable(set + "magic", Math.round(MageAttire.MAGIC_PER_PIECE * 100.0F)).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable(set + "divine", Math.round(MageAttire.DIVINE_PER_PIECE * 100.0F)).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(set + "whole").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(set + "grimoire").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(set + "training", MageAttire.TRAINING).withStyle(ChatFormatting.AQUA));
    }
}
