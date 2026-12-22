package com.marco.otherside.hearth.village;

/**
 * 1.88.0: how a Hearthlands villager feels right now (shown in their panel, with what they say): their nature's usual
 * mood, or what the moment makes of it (a monster near, the night, a good trade).
 */
public enum Mood {
    HAPPY("happy", 0x7CE06A, "☺"),
    CONTENT("content", 0x6AD8E8, "♪"),
    CALM("calm", 0xC8C8D0, "~"),
    ANNOYED("annoyed", 0xF0A040, "!"),
    WORRIED("worried", 0xF07070, "?"),
    SCARED("scared", 0xB070F0, "!!"),
    SLEEPY("sleepy", 0x8090E0, "z"),
    THRILLED("thrilled", 0xF8E060, "★");

    public final String key;
    public final int color;
    public final String glyph;

    Mood(String key, int color, String glyph) {
        this.key = key;
        this.color = color;
        this.glyph = glyph;
    }

    /** The mood a nature falls back to when nothing is going on. */
    public static Mood of(Personality p) {
        return switch (p) {
            case CHEERFUL -> HAPPY;
            case FRIENDLY -> CONTENT;
            case CALM -> CALM;
            case GRUMPY -> ANNOYED;
            case STRESSED -> WORRIED;
        };
    }

    public static Mood byId(int id) {
        Mood[] all = values();
        return all[Math.floorMod(id, all.length)];
    }
}
