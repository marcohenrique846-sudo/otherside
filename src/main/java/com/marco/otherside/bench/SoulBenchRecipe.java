package com.marco.otherside.bench;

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
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 1.102.0: what the Soul Bench makes ({@code "type": "otherside:soul_bench"}): up to four ingredients, so many of each, one to a slot, in
 * whichever slots they are laid.
 */
public record SoulBenchRecipe(List<SizedIngredient> ingredients, ItemStack result) implements Recipe<SoulBenchRecipe.Slots> {

    public static final int SLOTS = 4;

    /** What lies in the four slots. */
    public record Slots(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return this.stacks.get(index);
        }

        @Override
        public int size() {
            return this.stacks.size();
        }
    }

    /** Which slot each ingredient comes from, or null when they are not all there (or something else is). */
    public int @Nullable [] slots(Slots input) {
        int laid = 0;
        for (ItemStack stack : input.stacks()) {
            laid += stack.isEmpty() ? 0 : 1;
        }
        int[] from = new int[this.ingredients.size()];
        return laid == from.length && this.find(input, from, 0, 0) && !this.done(input) ? from : null;
    }

    /** 1.106.0: what comes of it: the recipe's, or, when the thing itself was laid, that one (its name, its wear) with what is new to it. */
    public ItemStack made(Slots input) {
        for (ItemStack laid : input.stacks()) {
            if (laid.is(this.result.getItem())) {
                ItemStack better = laid.copyWithCount(this.result.getCount());
                better.applyComponents(this.result.getComponentsPatch());
                return better;
            }
        }
        return this.result.copy();
    }

    /** Whether what was laid has already what this would give it. */
    private boolean done(Slots input) {
        for (ItemStack laid : input.stacks()) {
            if (laid.is(this.result.getItem()) && ItemStack.isSameItemSameComponents(laid, this.made(input))) {
                return true;
            }
        }
        return false;
    }

    /**
     * How well what is laid agrees with this: how many of the ingredients have some of theirs in a slot, or -1 when something that is no
     * part of it lies there. {@code short_} is given, for each ingredient, how many are still missing.
     */
    public int fits(Slots input, int[] short_) {
        int[] of = new int[this.ingredients.size()];
        java.util.Arrays.fill(of, -1);
        int met = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack laid = input.getItem(slot);
            if (laid.isEmpty()) {
                continue;
            }
            int at = -1;
            for (int i = 0; i < of.length && at < 0; i++) {
                at = of[i] < 0 && this.ingredients.get(i).ingredient().test(laid) ? i : -1;
            }
            if (at < 0) {
                return -1;
            }
            of[at] = laid.getCount();
            met++;
        }
        for (int i = 0; i < of.length; i++) {
            short_[i] = Math.max(0, this.ingredients.get(i).count() - Math.max(0, of[i]));
        }
        return met;
    }

    private boolean find(Slots input, int[] from, int ingredient, int used) {
        if (ingredient == from.length) {
            return true;
        }
        for (int slot = 0; slot < input.size(); slot++) {
            if ((used & 1 << slot) == 0 && this.ingredients.get(ingredient).test(input.getItem(slot))) {
                from[ingredient] = slot;
                if (this.find(input, from, ingredient + 1, used | 1 << slot)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean matches(Slots input, Level level) {
        return this.slots(input) != null;
    }

    @Override
    public ItemStack assemble(Slots input, HolderLookup.Provider registries) {
        return this.made(input);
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
        NonNullList<Ingredient> list = NonNullList.create();
        this.ingredients.forEach(i -> list.add(i.ingredient()));
        return list;
    }

    /** (Not for the crafting book.) */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SoulBench.SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return SoulBench.RECIPE.get();
    }

    public static class Serializer implements RecipeSerializer<SoulBenchRecipe> {

        private static final MapCodec<SoulBenchRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SizedIngredient.FLAT_CODEC.listOf(1, SLOTS).fieldOf("ingredients").forGetter(SoulBenchRecipe::ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SoulBenchRecipe::result)).apply(i, SoulBenchRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, SoulBenchRecipe> STREAM = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(SLOTS)), SoulBenchRecipe::ingredients, ItemStack.STREAM_CODEC, SoulBenchRecipe::result, SoulBenchRecipe::new);

        @Override
        public MapCodec<SoulBenchRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SoulBenchRecipe> streamCodec() {
            return STREAM;
        }
    }
}
