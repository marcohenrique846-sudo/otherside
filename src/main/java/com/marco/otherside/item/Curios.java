package com.marco.otherside.item;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 1.106.0: the compass that looks for the Crimson Rifts, the sheet on the hollow earth (in a script of its own), and what the Soul Bench
 * wakes in the Bat Wings. Textures, models, texts and the script: {@code tools/curios_1106_assets.py}.
 */
public final class Curios {

    /** On Bat Wings worked with Vesperite at the Soul Bench: they fly, and do not only glide. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ROUSED = OtherSide.DATA_COMPONENTS.registerComponentType(
            "roused", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    /** On a Rift Compass: the rift it has found. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> RIFT = OtherSide.DATA_COMPONENTS.registerComponentType(
            "rift", b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    public static final DeferredItem<RiftCompassItem> RIFT_COMPASS = OtherSide.ITEMS.registerItem("rift_compass", RiftCompassItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final DeferredItem<HollowEarthItem> HOLLOW_EARTH = OtherSide.ITEMS.registerItem("hollow_earth_sheet", HollowEarthItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    private Curios() {
    }

    public static void init() {
    }
}
