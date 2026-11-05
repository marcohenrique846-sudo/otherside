package com.marco.otherside.race;

import java.util.Locale;

/** What a player is: a human (as everyone starts) or a vampire (after drinking the Vampire Blood). */
public enum Race {
    HUMAN,
    VAMPIRE;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static Race byIndex(int i) {
        Race[] all = values();
        return i >= 0 && i < all.length ? all[i] : HUMAN;
    }

    public static Race named(String name) {
        for (Race race : values()) {
            if (race.key().equals(name.toLowerCase(Locale.ROOT))) {
                return race;
            }
        }
        return null;
    }
}
