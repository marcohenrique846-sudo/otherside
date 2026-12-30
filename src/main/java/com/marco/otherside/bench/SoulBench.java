package com.marco.otherside.bench;

import com.marco.otherside.OtherSide;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * 1.102.0: the Soul Bench, a table of dark wood under a dark cyan cloth, made of four blocks set in a square, with no screen: what is to be
 * worked is laid by hand in its four arcs, and what comes of it shines over the circle in the middle until it is taken. Models, textures and
 * texts: {@code tools/bench_1102_assets.py}.
 */
public final class SoulBench {

    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, OtherSide.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, OtherSide.MODID);

    public static final Supplier<RecipeType<SoulBenchRecipe>> RECIPE = RECIPES.register("soul_bench", () -> new RecipeType<>() {
        @Override
        public String toString() {
            return "otherside:soul_bench";
        }
    });
    public static final Supplier<RecipeSerializer<SoulBenchRecipe>> SERIALIZER = SERIALIZERS.register("soul_bench", SoulBenchRecipe.Serializer::new);

    public static final DeferredBlock<SoulBenchBlock> BLOCK = OtherSide.BLOCKS.registerBlock("soul_bench", SoulBenchBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_CYAN).strength(2.5F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(SoulBenchBlock.FORMED) ? 5 : 0));
    public static final DeferredItem<BlockItem> ITEM = OtherSide.ITEMS.registerSimpleBlockItem(BLOCK, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Supplier<BlockEntityType<SoulBenchBlockEntity>> ENTITY = OtherSide.BLOCK_ENTITIES.register("soul_bench",
            () -> BlockEntityType.Builder.of(SoulBenchBlockEntity::new, BLOCK.get()).build(null));

    public static final DeferredItem<com.marco.otherside.item.VesperiteSwordItem> SWORD = OtherSide.ITEMS.registerItem("vesperite_sword",
            com.marco.otherside.item.VesperiteSwordItem::new, new Item.Properties().rarity(Rarity.EPIC));

    private SoulBench() {
    }

    public static void register(IEventBus modBus) {
        RECIPES.register(modBus);
        SERIALIZERS.register(modBus);
    }
}
