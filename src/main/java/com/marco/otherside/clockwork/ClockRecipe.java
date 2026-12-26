package com.marco.otherside.clockwork;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** 1.94.0: what a clockwork machine makes ({@code "type": "otherside:clockwork"}): so many of one thing into another. */
public record ClockRecipe(String machine, Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return this.ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, this.ingredient);
    }

    /** (Not for the crafting book.) */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Clockwork.RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Clockwork.RECIPE_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<ClockRecipe> {

        private static final MapCodec<ClockRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("machine").forGetter(ClockRecipe::machine),
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ClockRecipe::ingredient),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(ClockRecipe::count),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ClockRecipe::result)).apply(i, ClockRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, ClockRecipe> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ClockRecipe::machine,
                Ingredient.CONTENTS_STREAM_CODEC, ClockRecipe::ingredient, ByteBufCodecs.VAR_INT, ClockRecipe::count, ItemStack.STREAM_CODEC, ClockRecipe::result, ClockRecipe::new);

        @Override
        public MapCodec<ClockRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ClockRecipe> streamCodec() {
            return STREAM;
        }
    }
}
