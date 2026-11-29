package com.marco.otherside.world;

/**
 * 1.72.0: the Fountain Island's own weather. Now and then a light rain (a drizzle) falls there, whatever the Overworld's
 * weather: the time is cut into spells of {@link #SPELL} ticks and about one in {@link #ONE_IN} of them brings rain, which
 * comes in slowly, falls for a while and goes. It only shows on the clients (the island's sky is drawn from it; the server
 * keeps no weather of its own there).
 */
public final class PlazaRain {

    /** The length of a spell of weather (ticks: five minutes). */
    public static final int SPELL = 6000;
    /** About one spell in this many rains. */
    public static final int ONE_IN = 4;
    /** How long the rain takes to come in, and to go (ticks). */
    public static final int FADE = 400;

    /** Development aid only (the plaza demo): the rain level to show instead (below 0: the island's own weather). */
    public static float demoLevel = -1.0F;

    private PlazaRain() {
    }

    /** Whether the spell {@code spell} brings rain (fixed for it). */
    public static boolean rains(long spell) {
        long h = spell * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return Math.floorMod(h, ONE_IN) == 0;
    }

    /** How much it rains at {@code time} (0..1, the game's rain level): 0 most of the time, coming and going smoothly. */
    public static float level(long time) {
        long spell = Math.floorDiv(time, SPELL);
        if (!rains(spell)) {
            return 0.0F;
        }
        long in = time - spell * SPELL;
        // the rain falls in the middle of the spell, a quiet sky before and after it
        long start = SPELL / 6;
        long end = SPELL - SPELL / 6;
        float up = (in - start) / (float) FADE;
        float down = (end - in) / (float) FADE;
        float k = Math.max(0.0F, Math.min(1.0F, Math.min(up, down)));
        return k * k * (3.0F - 2.0F * k);
    }
}
