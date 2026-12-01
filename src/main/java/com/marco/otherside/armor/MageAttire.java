package com.marco.otherside.armor;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.DivineWard;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

/**
 * 1.77.0: the Archmage's attire, found in the mage's room under the Fountain Island's lake: hat, robe, trousers and boots.
 * <ul>
 *   <li><b>Whole</b> (all four): the grimoire's spells are cast without a grimoire, and casting gives twice the Magic XP.</li>
 *   <li><b>Each piece</b>: a little armor, {@link #MAGIC_PER_PIECE} off magic damage and, far stronger,
 *       {@link #DIVINE_PER_PIECE} off the damage of divine beings (the Little Angel; on top of Divine Ward).</li>
 * </ul>
 */
public final class MageAttire {

    /** The share of magic damage each piece takes off (four: 32%). */
    public static final float MAGIC_PER_PIECE = 0.08F;
    /** The share of divine damage each piece takes off (four: 60%). */
    public static final float DIVINE_PER_PIECE = 0.15F;
    /** How many times the Magic XP of a cast the whole attire gives. */
    public static final int TRAINING = 2;

    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, OtherSide.MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MATERIAL = MATERIALS.register("archmage",
            () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                map.put(ArmorItem.Type.BOOTS, 2);
                map.put(ArmorItem.Type.LEGGINGS, 4);
                map.put(ArmorItem.Type.CHESTPLATE, 5);
                map.put(ArmorItem.Type.HELMET, 2);
                map.put(ArmorItem.Type.BODY, 5);
            }), 25, SoundEvents.ARMOR_EQUIP_ELYTRA, () -> Ingredient.of(OtherSide.SOLID_SOUL.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "archmage"))), 0.0F, 0.0F));

    public static final DeferredItem<ArmorItem> HAT = item("archmage_hat", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> ROBE = item("archmage_robe", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> TROUSERS = item("archmage_trousers", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOOTS = item("archmage_boots", ArmorItem.Type.BOOTS);

    public static final List<DeferredItem<ArmorItem>> ALL = List.of(HAT, ROBE, TROUSERS, BOOTS);

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private MageAttire() {
    }

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        NeoForge.EVENT_BUS.addListener(MageAttire::onIncomingDamage);
    }

    private static DeferredItem<ArmorItem> item(String name, ArmorItem.Type type) {
        return OtherSide.ITEMS.register(name, () -> new com.marco.otherside.item.MageAttireItem(MATERIAL, type,
                new Item.Properties().durability(type.getDurability(22)).rarity(Rarity.RARE)));
    }

    /** How many pieces of the attire {@code wearer} has on. */
    public static int pieces(LivingEntity wearer) {
        int n = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (wearer.getItemBySlot(slot).getItem() instanceof com.marco.otherside.item.MageAttireItem) {
                n++;
            }
        }
        return n;
    }

    /** Whether {@code wearer} has the whole attire on. */
    public static boolean whole(LivingEntity wearer) {
        return pieces(wearer) == SLOTS.length;
    }

    /** The share of {@code source}'s damage that many pieces take off. */
    public static float reduction(DamageSource source, int pieces) {
        if (DivineWard.isDivine(source)) {
            return DIVINE_PER_PIECE * pieces;
        }
        return source.is(DamageTypeTags.WITCH_RESISTANT_TO) ? MAGIC_PER_PIECE * pieces : 0.0F;
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        int pieces = pieces(event.getEntity());
        if (pieces == 0) {
            return;
        }
        float off = reduction(event.getSource(), pieces);
        if (off > 0.0F) {
            event.setAmount(event.getAmount() * (1.0F - off));
        }
    }
}
