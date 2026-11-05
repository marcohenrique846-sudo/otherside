package com.marco.otherside.armor;

import com.marco.otherside.OtherSide;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

/**
 * The sub-armors (1.41.0): light armors made to be worn under the real one, in the wardrobe's sub-armor slots (they
 * also go in the armor slots, as leather and chainmail do there). Three sets:
 * <ul>
 *   <li><b>Padded</b> (wool and leather): cheap, a little protection;</li>
 *   <li><b>Bone Mail</b> (bones): more protection, a little toughness;</li>
 *   <li><b>Spirit Weave</b> (Souls and string): light and tough, easy to enchant.</li>
 * </ul>
 */
public final class SubArmor {

    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, OtherSide.MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> PADDED = material("padded", 1, 3, 2, 1, 12, 0.0F, 0.0F,
            () -> Ingredient.of(ItemTags.WOOL), SoundEvents.ARMOR_EQUIP_LEATHER);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BONE_MAIL = material("bone_mail", 1, 4, 3, 1, 9, 0.5F, 0.0F,
            () -> Ingredient.of(Items.BONE), SoundEvents.ARMOR_EQUIP_CHAIN);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SPIRIT_WEAVE = material("spirit_weave", 1, 3, 2, 1, 22, 1.0F, 0.0F,
            () -> Ingredient.of(OtherSide.SOUL.get()), SoundEvents.ARMOR_EQUIP_ELYTRA);

    public static final DeferredItem<ArmorItem> PADDED_CAP = item("padded_cap", PADDED, ArmorItem.Type.HELMET, 6);
    public static final DeferredItem<ArmorItem> GAMBESON = item("gambeson", PADDED, ArmorItem.Type.CHESTPLATE, 6);
    public static final DeferredItem<ArmorItem> PADDED_TROUSERS = item("padded_trousers", PADDED, ArmorItem.Type.LEGGINGS, 6);
    public static final DeferredItem<ArmorItem> PADDED_BOOTS = item("padded_boots", PADDED, ArmorItem.Type.BOOTS, 6);
    public static final DeferredItem<ArmorItem> BONE_MAIL_COIF = item("bone_mail_coif", BONE_MAIL, ArmorItem.Type.HELMET, 11);
    public static final DeferredItem<ArmorItem> BONE_MAIL_SHIRT = item("bone_mail_shirt", BONE_MAIL, ArmorItem.Type.CHESTPLATE, 11);
    public static final DeferredItem<ArmorItem> BONE_MAIL_LEGGINGS = item("bone_mail_leggings", BONE_MAIL, ArmorItem.Type.LEGGINGS, 11);
    public static final DeferredItem<ArmorItem> BONE_MAIL_BOOTS = item("bone_mail_boots", BONE_MAIL, ArmorItem.Type.BOOTS, 11);
    public static final DeferredItem<ArmorItem> SPIRIT_WEAVE_HOOD = item("spirit_weave_hood", SPIRIT_WEAVE, ArmorItem.Type.HELMET, 14);
    public static final DeferredItem<ArmorItem> SPIRIT_WEAVE_ROBE = item("spirit_weave_robe", SPIRIT_WEAVE, ArmorItem.Type.CHESTPLATE, 14);
    public static final DeferredItem<ArmorItem> SPIRIT_WEAVE_LEGGINGS = item("spirit_weave_leggings", SPIRIT_WEAVE, ArmorItem.Type.LEGGINGS, 14);
    public static final DeferredItem<ArmorItem> SPIRIT_WEAVE_SHOES = item("spirit_weave_shoes", SPIRIT_WEAVE, ArmorItem.Type.BOOTS, 14);

    public static final List<DeferredItem<ArmorItem>> ALL = List.of(PADDED_CAP, GAMBESON, PADDED_TROUSERS, PADDED_BOOTS,
            BONE_MAIL_COIF, BONE_MAIL_SHIRT, BONE_MAIL_LEGGINGS, BONE_MAIL_BOOTS,
            SPIRIT_WEAVE_HOOD, SPIRIT_WEAVE_ROBE, SPIRIT_WEAVE_LEGGINGS, SPIRIT_WEAVE_SHOES);

    private SubArmor() {
    }

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> material(String name, int boots, int chest, int legs, int helmet,
                                                                          int enchantability, float toughness, float knockback,
                                                                          java.util.function.Supplier<Ingredient> repair,
                                                                          net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound) {
        return MATERIALS.register(name, () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
            map.put(ArmorItem.Type.BOOTS, boots);
            map.put(ArmorItem.Type.LEGGINGS, legs);
            map.put(ArmorItem.Type.CHESTPLATE, chest);
            map.put(ArmorItem.Type.HELMET, helmet);
            map.put(ArmorItem.Type.BODY, chest);
        }), enchantability, sound, repair, List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name))),
                toughness, knockback));
    }

    private static DeferredItem<ArmorItem> item(String name, DeferredHolder<ArmorMaterial, ArmorMaterial> material, ArmorItem.Type type, int durability) {
        return OtherSide.ITEMS.register(name, () -> new ArmorItem(material, type, new Item.Properties().durability(type.getDurability(durability))));
    }
}
