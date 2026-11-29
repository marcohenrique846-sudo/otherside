package com.marco.otherside.client;

import com.marco.otherside.worldgen.plaza.PlazaPlan;
import net.minecraft.util.Mth;

/**
 * The shape of the Fountain Island's aurora (1.71.0; 1.72.0 all round it, the island always at night; {@link FountainAurora} draws it): its curtains, where each stands and
 * how it waves and glows. Kept apart from the drawing, which is client only, so the tests can check it.
 */
public final class AuroraShape {

    /** A curtain: an arc round the island (angles in radians, radius), its lower edge's height, its height, how fast it waves. */
    public record Curtain(float from, float to, float radius, float bottom, float height, float speed, float phase) {
    }

    /**
     * The curtains (1.72.0: all round the island, beyond its walls and the castles behind them, in three rings: a near high one,
     * a middle one and a far one, their arcs overlapping so the sky is never bare).
     */
    public static final Curtain[] CURTAINS = {
            new Curtain(0.0F, 2.2F, 265.0F, PlazaPlan.G + 104.0F, 62.0F, 1.0F, 0.0F),
            new Curtain(2.1F, 4.3F, 255.0F, PlazaPlan.G + 98.0F, 66.0F, 0.9F, 1.4F),
            new Curtain(4.2F, 6.4F, 270.0F, PlazaPlan.G + 108.0F, 58.0F, 1.1F, 2.7F),
            new Curtain(1.0F, 3.3F, 320.0F, PlazaPlan.G + 96.0F, 78.0F, 0.8F, 4.0F),
            new Curtain(3.2F, 5.4F, 315.0F, PlazaPlan.G + 92.0F, 80.0F, 0.75F, 5.3F),
            new Curtain(5.3F, 7.4F, 325.0F, PlazaPlan.G + 100.0F, 74.0F, 0.85F, 0.7F),
            new Curtain(-0.6F, 1.5F, 215.0F, PlazaPlan.G + 128.0F, 42.0F, 1.4F, 2.1F),
            new Curtain(2.5F, 4.7F, 220.0F, PlazaPlan.G + 132.0F, 40.0F, 1.3F, 3.6F),
    };

    private AuroraShape() {
    }

    /**
     * The point of {@code c} at {@code s} (0..1 along it) at {@code time} ticks: on its arc, swaying in and out (two slow waves
     * running along it), its lower edge rising and falling a little. Returns x, bottom y, z.
     */
    public static float[] point(Curtain c, float s, float time) {
        float t = time * 0.01F * c.speed();
        float a = Mth.lerp(s, c.from(), c.to());
        float sway = 9.0F * Mth.sin(s * 7.0F + t * 1.7F + c.phase()) + 4.0F * Mth.sin(s * 17.0F - t * 2.3F + c.phase() * 1.7F);
        float r = c.radius() + sway;
        float y = c.bottom() + 3.0F * Mth.sin(s * 5.0F - t * 1.1F + c.phase());
        return new float[]{Mth.cos(a) * r, y, Mth.sin(a) * r};
    }

    /** How bright the curtain is at {@code s}: bands of brightness drifting along it, breathing slowly. */
    public static float glow(Curtain c, float s, float time) {
        float t = time * 0.01F * c.speed();
        float bands = 0.65F + 0.25F * Mth.sin(s * 11.0F - t * 3.0F + c.phase()) + 0.1F * Mth.sin(s * 29.0F + t * 5.0F);
        float breath = 0.8F + 0.2F * Mth.sin(t * 0.9F + c.phase());
        return Mth.clamp(bands * breath, 0.0F, 1.0F);
    }

    /** How much shows from the sky's brightness ({@code sky}: 1 at noon, 0.2 at midnight) and the rain (0..1). */
    public static float night(float sky, float rain) {
        return Mth.clamp((0.78F - sky) / 0.4F, 0.0F, 1.0F) * (1.0F - rain * 0.8F);
    }
}
