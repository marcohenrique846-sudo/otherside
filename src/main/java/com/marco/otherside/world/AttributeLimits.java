package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.mixin.core.RangedAttributeAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 1.104.0: the game allows 1024 points of life, 2048 of damage, 30 of armour... Here those highest values are raised, never lowered (so a mod
 * that raises them more, or sets them by its own file, is left alone), and the lowest ones stay. Where more would stop the game rather than
 * help, the value is raised only as far as the game still bears it; fractions, size and gravity keep theirs.
 */
@EventBusSubscriber(modid = OtherSide.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class AttributeLimits {

    /** As good as no limit (the game keeps life and damage in floats: past sixteen million a single point is lost in them). */
    public static final double FREE = 1.0E9D;
    /** The armour the game's own sum knows. */
    public static final float ARMOR = 30.0F;
    /** Points of life and absorption up to which the game's rows of hearts are drawn as they are. */
    public static final float HEARTS_SHOWN = 200.0F;
    /** What is left of a blow whatever the armour, of the fifth the game lets through. */
    private static final float LEAST = 0.05F;

    private AttributeLimits() {
    }

    private static Map<Holder<Attribute>, Double> raised() {
        Map<Holder<Attribute>, Double> to = new LinkedHashMap<>();
        for (Holder<Attribute> free : java.util.List.of(Attributes.MAX_HEALTH, Attributes.MAX_ABSORPTION, Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.ARMOR,
                Attributes.ARMOR_TOUGHNESS, Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED, Attributes.MINING_EFFICIENCY, Attributes.BLOCK_BREAK_SPEED, Attributes.SUBMERGED_MINING_SPEED,
                Attributes.SAFE_FALL_DISTANCE, Attributes.FALL_DAMAGE_MULTIPLIER, Attributes.OXYGEN_BONUS, NeoForgeMod.SWIM_SPEED)) {
            to.put(free, FREE);
        }
        // the game goes block by block along these: with no end to them it would never finish
        to.put(Attributes.BLOCK_INTERACTION_RANGE, 1024.0D);
        to.put(Attributes.ENTITY_INTERACTION_RANGE, 1024.0D);
        to.put(Attributes.JUMP_STRENGTH, 1024.0D);
        to.put(Attributes.STEP_HEIGHT, 256.0D);
        to.put(Attributes.ATTACK_KNOCKBACK, 256.0D);
        // (rolls a chest's loot this many times over)
        to.put(Attributes.LUCK, 100000.0D);
        return to;
    }

    @SubscribeEvent
    static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Map<Holder<Attribute>, Double> to = raised();
            to.forEach((attribute, most) -> raise(attribute.value(), most));
            // other mods' own: 1024 and up is how one writes "as much as you like"; a smaller highest value means something
            BuiltInRegistries.ATTRIBUTE.holders().filter(h -> !h.key().location().getNamespace().equals("minecraft") && !to.containsKey(h))
                    .filter(h -> h.value() instanceof RangedAttribute ranged && ranged.getMaxValue() >= 1024.0D).forEach(h -> raise(h.value(), 1.0E6D));
        });
    }

    private static void raise(Attribute attribute, double most) {
        if (attribute instanceof RangedAttribute ranged && ranged.getMaxValue() < most) {
            ((RangedAttributeAccessor) ranged).otherside$setMaxValue(most);
        }
    }

    /** What part of a blow that got through 30 points of armour gets through {@code armor}: half at some 93, and never less than a twentieth. */
    public static float pierces(float armor) {
        return LEAST + (1.0F - LEAST) / (1.0F + Math.max(0.0F, armor - ARMOR) / 60.0F);
    }

    /** A number short enough to stand beside the hearts. */
    public static String brief(float points) {
        if (points < 100000.0F) {
            return Integer.toString((int) Math.ceil(points));
        }
        return points < 1.0E6F ? String.format(Locale.ROOT, "%.0fk", points / 1.0E3F) : points < 1.0E9F ? String.format(Locale.ROOT, "%.1fM", points / 1.0E6F)
                : String.format(Locale.ROOT, "%.1fG", points / 1.0E9F);
    }
}
