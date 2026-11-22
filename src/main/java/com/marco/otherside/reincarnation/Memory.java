package com.marco.otherside.reincarnation;

import java.util.Locale;

/**
 * What can be sealed in the soul (since 1.42.0) and carried to another world, with its price in reincarnation points.
 * Items are sealed one by one ({@link #ITEM}, at most {@link Reincarnation#MAX_ITEMS}).
 */
public enum Memory {
    /** The race (vampire with its Blood and gifts, or cyber-human with the implants). */
    RACE(8),
    /** The spells bought and their levels. */
    SPELLS(6),
    /** The magic's growth: maximum mana, magic XP and Magic Practice. */
    MAGIC(5),
    /** The combat points. */
    COMBAT_POINTS(4),
    /** The combat skills learned and those equipped. */
    COMBAT_SKILLS(5),
    /** One of a few special items of the mod (the tag {@code otherside:reincarnation_items}). */
    ITEM(4);

    public final int cost;

    Memory(int cost) {
        this.cost = cost;
    }

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    public static Memory byIndex(int i) {
        Memory[] all = values();
        return all[Math.floorMod(i, all.length)];
    }
}
