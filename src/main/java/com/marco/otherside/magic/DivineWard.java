package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 1.75.0: Divine Ward, the enchantment the Soul Altar puts on armor with an Anti-Divine Seal. Each level on each piece
 * takes {@link #PER_LEVEL} off the damage of divine beings (the entity tag {@code otherside:divine}: the Little Angel),
 * up to {@link #MAX_REDUCTION} with four pieces at level {@link #MAX_LEVEL}. It adds to armor and Protection (multiplied
 * with them), and does nothing against anything else.
 */
public final class DivineWard {

    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "divine_ward"));
    public static final TagKey<EntityType<?>> DIVINE = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "divine"));

    public static final int MAX_LEVEL = 3;
    /** The share of divine damage one level on one piece takes off. */
    public static final float PER_LEVEL = 0.05F;
    public static final float MAX_REDUCTION = 0.6F;

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private DivineWard() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DivineWard::onIncomingDamage);
    }

    public static Holder<Enchantment> holder(RegistryAccess access) {
        return access.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(KEY);
    }

    /** The ward's level on one item. */
    public static int level(RegistryAccess access, ItemStack stack) {
        return stack.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(holder(access), stack);
    }

    /** The ward's levels added up over the four armor pieces {@code wearer} has on. */
    public static int levels(LivingEntity wearer) {
        int sum = 0;
        for (EquipmentSlot slot : ARMOR) {
            sum += level(wearer.registryAccess(), wearer.getItemBySlot(slot));
        }
        return sum;
    }

    /** The share of divine damage that many levels take off. */
    public static float reduction(int levels) {
        return Math.min(MAX_REDUCTION, Math.max(0, levels) * PER_LEVEL);
    }

    public static boolean isDivine(DamageSource source) {
        return isDivine(source.getEntity()) || isDivine(source.getDirectEntity());
    }

    private static boolean isDivine(Entity entity) {
        return entity != null && entity.getType().is(DIVINE);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!isDivine(event.getSource())) {
            return;
        }
        int levels = levels(event.getEntity());
        if (levels > 0) {
            event.setAmount(event.getAmount() * (1.0F - reduction(levels)));
        }
    }
}
