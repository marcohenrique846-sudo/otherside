package com.marco.otherside.combat;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

import java.util.List;

/** How a weapon fights in the combat mode: its combo (one blow per click) and its special (the full fury bar). */
public enum Style {
    FISTS(List.of(Move.JAB, Move.CROSS, Move.HOOK), Move.RISING_FIST),
    SWORD(List.of(Move.SWORD_1, Move.SWORD_2, Move.SWORD_3), Move.PIERCING_LUNGE),
    AXE(List.of(Move.AXE_1, Move.AXE_2), Move.CLEAVER),
    LONGSWORD(List.of(Move.LONGSWORD_1, Move.LONGSWORD_2, Move.LONGSWORD_3), Move.WHIRLWIND),
    GREATSWORD(List.of(Move.GREATSWORD_1, Move.GREATSWORD_2, Move.GREATSWORD_3), Move.EARTHQUAKE),
    SPEAR(List.of(Move.SPEAR_1, Move.SPEAR_2, Move.SPEAR_3), Move.STORM_CHARGE),
    DAGGERS(List.of(Move.DAGGERS_1, Move.DAGGERS_2, Move.DAGGERS_3, Move.DAGGERS_4, Move.DAGGERS_5), Move.BLADE_STORM);

    public final List<Move> combo;
    public final Move special;

    Style(List<Move> combo, Move special) {
        this.combo = combo;
        this.special = special;
    }

    /** The style of what is held: the mod's weapons have their own, any sword or axe fights as one, the rest with fists. */
    public static Style of(ItemStack stack) {
        if (stack.getItem() instanceof CombatWeaponItem weapon) {
            return weapon.style;
        }
        if (stack.getItem() instanceof SwordItem) {
            return SWORD;
        }
        if (stack.getItem() instanceof AxeItem) {
            return AXE;
        }
        return FISTS;
    }
}
