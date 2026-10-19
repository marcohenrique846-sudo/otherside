package com.marco.otherside.magic;

/**
 * The groups of spells: the common ones (basic and advanced), the grimoire's, which are only cast with a grimoire
 * equipped and are stronger than the common spells of their rank, and the utility ones, which help rather than fight
 * (moving items, flying, building). A spell's card shows its group (its frame colour and its type line).
 */
public enum SpellGroup {
    BASIC("basic", 0xFF9AA4B0, false),
    ADVANCED("advanced", 0xFF4F86E0, false),
    GRIMOIRE_BASIC("grimoire_basic", 0xFFA066E0, true),
    GRIMOIRE_ADVANCED("grimoire_advanced", 0xFFD0343F, true),
    UTILITY("utility", 0xFF3FAF7F, false),
    UTILITY_ADVANCED("utility_advanced", 0xFF1F8A8A, false);

    public final String id;
    /** The colour of its cards' frame. */
    public final int frame;
    /** Only cast with a grimoire equipped. */
    public final boolean grimoire;

    SpellGroup(String id, int frame, boolean grimoire) {
        this.id = id;
        this.frame = frame;
        this.grimoire = grimoire;
    }

    public boolean advanced() {
        return this == ADVANCED || this == GRIMOIRE_ADVANCED || this == UTILITY_ADVANCED;
    }

    public String nameKey() {
        return "spell_group.otherside." + this.id;
    }
}
