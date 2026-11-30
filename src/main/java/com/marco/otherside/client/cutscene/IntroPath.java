package com.marco.otherside.client.cutscene;

import net.minecraft.util.Mth;

/**
 * 1.72.0: the timing of an island's title ({@link IslandIntro}), kept apart from the drawing (client only) so the tests can
 * check it. Since 1.73.0 the camera arrives in the beam of light ({@link ArrivalCutscene}), and this is the title alone.
 */
public final class IntroPath {

    /** How long the title shows (ticks). */
    public static final int TICKS = 100;
    /** Of the beam's cutscene, how far along the title starts (after the strike, as the beam thins). */
    public static final float AFTER_BEAM = 0.55F;
    /** Fractions of the title's time: how long it takes to come in, and when it starts to go. */
    public static final float TITLE_IN = 0.18F;
    public static final float TITLE_OUT = 0.86F;

    private IntroPath() {
    }

    /** Slow in, slow out (0..1 to 0..1). */
    public static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
    }

    /** Fast out with a little overshoot, settling (UI coming in). */
    public static float easeOutBack(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.7F * t * t * t + 1.7F * t * t;
    }

    /** Slow, then faster (UI going away). */
    public static float easeIn(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * t;
    }
}
