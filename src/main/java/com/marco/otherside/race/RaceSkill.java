package com.marco.otherside.race;

import java.util.Locale;

/**
 * A race's gifts, shown in the F6 screen's Race tab. The vampire is born with the first two (its strength and its
 * resistance); the others are unlocked with Blood ({@link #cost}), earned by defeating creatures as a vampire.
 */
public enum RaceSkill {
    /** +{@link Races#STRENGTH} attack damage. */
    FANGS(Race.VAMPIRE, 0, true),
    /** +{@link Races#ARMOR} armor, +{@link Races#TOUGHNESS} toughness, a little knockback resistance. */
    NIGHT_SKIN(Race.VAMPIRE, 0, true),
    /** Sees in the dark (night vision while it lasts). */
    NIGHT_EYES(Race.VAMPIRE, 3, false),
    /** Faster at night. */
    NIGHT_STRIDE(Race.VAMPIRE, 4, false),
    /** A key (B) turns the vampire into a bat for a few seconds, flying. */
    BAT_FORM(Race.VAMPIRE, 5, false),
    /** Each blow heals a part of the damage it did. */
    BLOOD_THIRST(Race.VAMPIRE, 8, false);

    public final Race race;
    public final int cost;
    /** Given with the race (not bought). */
    public final boolean innate;

    RaceSkill(Race race, int cost, boolean innate) {
        this.race = race;
        this.cost = cost;
        this.innate = innate;
    }

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static RaceSkill byIndex(int i) {
        RaceSkill[] all = values();
        return all[Math.floorMod(i, all.length)];
    }
}
