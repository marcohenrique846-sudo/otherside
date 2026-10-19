package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Souls in chests: any chest's loot (vanilla's or the mod's structures') may hold a Soul. In the Spirit Dimension often
 * ({@code spirit_chance}, 1 or 2 of them), in the Overworld very rarely ({@code overworld_chance}, one), nowhere else.
 * Set in {@code data/otherside/loot_modifiers/soul_in_chests.json}.
 */
public final class SoulLoot extends LootModifier {

    public static final MapCodec<SoulLoot> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
            .and(Codec.FLOAT.fieldOf("spirit_chance").forGetter(m -> m.spiritChance))
            .and(Codec.FLOAT.fieldOf("overworld_chance").forGetter(m -> m.overworldChance))
            .apply(instance, SoulLoot::new));

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, OtherSide.MODID);

    static {
        SERIALIZERS.register("soul_in_chests", () -> CODEC);
    }

    private final float spiritChance;
    private final float overworldChance;

    public SoulLoot(LootItemCondition[] conditions, float spiritChance, float overworldChance) {
        super(conditions);
        this.spiritChance = spiritChance;
        this.overworldChance = overworldChance;
    }

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (context.getQueriedLootTableId() == null || !context.getQueriedLootTableId().getPath().startsWith("chests/")) {
            return generatedLoot;
        }
        boolean spirit = context.getLevel().dimension() == SpiritDimension.SPIRIT;
        float chance = this.chance(context.getLevel().dimension());
        if (chance > 0.0F && context.getRandom().nextFloat() < chance) {
            generatedLoot.add(new ItemStack(OtherSide.SOUL.get(), spirit ? 1 + context.getRandom().nextInt(2) : 1));
        }
        return generatedLoot;
    }

    /** The chance a chest holds a Soul in {@code dimension}. */
    public float chance(ResourceKey<Level> dimension) {
        return dimension == SpiritDimension.SPIRIT ? this.spiritChance : dimension == Level.OVERWORLD ? this.overworldChance : 0.0F;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
