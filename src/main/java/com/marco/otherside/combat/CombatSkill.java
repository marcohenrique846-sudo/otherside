package com.marco.otherside.combat;

import javax.annotation.Nullable;

/**
 * The combat mode's skills, bought in the F6 screen's Combat tab with Combat Points (won by defeating monsters in the
 * combat mode): a dodge (one at a time; the roll is known from the start), passives (two at a time) and new blows
 * (always on once learned).
 */
public enum CombatSkill {
    ROLL(Slot.DODGE, 0, 0xFF8FD3FF),
    STEP(Slot.DODGE, 5, 0xFF7FFFD4),
    PARRY(Slot.PASSIVE, 8, 0xFFFFD36B),
    ENDURANCE(Slot.PASSIVE, 6, 0xFF9BE36B),
    BERSERKER(Slot.PASSIVE, 10, 0xFFFF5A4A),
    LIGHT_FEET(Slot.PASSIVE, 6, 0xFFB9A8FF),
    DASH_STRIKE(Slot.MOVE, 6, 0xFFFFA24A),
    AIR_STRIKE(Slot.MOVE, 6, 0xFF6BD8FF),
    EXTENDED_COMBO(Slot.MOVE, 12, 0xFFFF7AD9);

    public enum Slot {
        DODGE, PASSIVE, MOVE
    }

    /** How many passives can be on at once. */
    public static final int PASSIVE_SLOTS = 2;

    public final Slot slot;
    public final int cost;
    public final int color;

    CombatSkill(Slot slot, int cost, int color) {
        this.slot = slot;
        this.cost = cost;
        this.color = color;
    }

    public String key() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    @Nullable
    public static CombatSkill byIndex(int i) {
        CombatSkill[] all = values();
        return i >= 0 && i < all.length ? all[i] : null;
    }
}
