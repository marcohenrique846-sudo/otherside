package com.marco.otherside.flora;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 1.101.0: the plants: grass shorter than short grass, banana plants (a stem that falls whole when cut, a crown of great leaves, a bunch
 * that ripens on its side and is picked by hand) and pineapples, eaten and planted alike. Textures, models, loot and where they grow:
 * {@code tools/flora_1101_assets.py}; the banana plant since 1.104.0 and where both grow (jungles only): {@code tools/grove_1104_assets.py}.
 */
public final class Flora {

    public static final DeferredBlock<LowGrassBlock> LOW_GRASS = OtherSide.BLOCKS.registerBlock("low_grass", LowGrassBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));
    public static final DeferredItem<BlockItem> LOW_GRASS_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(LOW_GRASS);

    public static final DeferredBlock<BananaPlant.Stem> BANANA_STEM = OtherSide.BLOCKS.registerBlock("banana_stem", BananaPlant.Stem::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.8F).sound(SoundType.BAMBOO_WOOD).randomTicks().ignitedByLava().pushReaction(PushReaction.DESTROY).noOcclusion());
    public static final DeferredItem<BlockItem> BANANA_STEM_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(BANANA_STEM);
    public static final DeferredBlock<BananaPlant.Crown> BANANA_CROWN = OtherSide.BLOCKS.registerBlock("banana_crown", BananaPlant.Crown::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.3F).sound(SoundType.AZALEA_LEAVES).noCollission().noOcclusion().randomTicks().ignitedByLava().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BananaPlant.Bunch> BANANA_BUNCH = OtherSide.BLOCKS.registerBlock("banana_bunch", BananaPlant.Bunch::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.2F).sound(SoundType.SWEET_BERRY_BUSH).noCollission().noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BananaPlant.Sapling> BANANA_SAPLING = OtherSide.BLOCKS.registerBlock("banana_sapling", BananaPlant.Sapling::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_SAPLING));
    public static final DeferredItem<BlockItem> BANANA_SAPLING_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(BANANA_SAPLING);
    public static final DeferredBlock<PineappleBlock> PINEAPPLE_PLANT = OtherSide.BLOCKS.registerBlock("pineapple_plant", PineappleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().noOcclusion().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY));

    public static final DeferredItem<Item> BANANA = OtherSide.ITEMS.registerSimpleItem("banana",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).fast().build()));
    /** Eaten in the air; on earth, sand or tilled soil it is planted. */
    public static final DeferredItem<ItemNameBlockItem> PINEAPPLE = OtherSide.ITEMS.register("pineapple", () -> new ItemNameBlockItem(PINEAPPLE_PLANT.get(),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build())));

    public static final DeferredHolder<Feature<?>, BananaPlant.Grove> BANANA_GROVE = OtherSide.FEATURES.register("banana_grove", BananaPlant.Grove::new);

    private Flora() {
    }

    /** Loads the class, so that all of it is registered. */
    public static void register() {
    }

    /** What a banana plant and a pineapple take root in. */
    static boolean soil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.FARMLAND);
    }

    static boolean soil(LevelReader level, BlockPos pos) {
        return soil(level.getBlockState(pos));
    }
}
