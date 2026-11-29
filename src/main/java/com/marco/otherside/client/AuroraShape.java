package com.marco.otherside.client;

import com.marco.otherside.worldgen.plaza.PlazaPlan;
import net.minecraft.util.Mth;

/**
 * The shape of the Fountain Island's aurora (1.71.0; {@link FountainAurora} draws it): its curtains, where each stands and
 * how it waves and glows. Kept apart from the drawing, which is client only, so the tests can check it.
 */
public final class AuroraShape {

    /** A curtain: an arc round the island (angles in radians, radius), its lower edge's height, its height, how fast it waves. */
    public record Curtain(float from, float to, float radius, float bottom, float height, float speed, float phase) {
    }

    /** The curtains, over the north of the island (the bell tower's side) and arching overhead. */
    public static final Curtain[] CURTAINS = {
            new Curtain(-2.6F, -0.55F, 120.0F, PlazaPlan.G + 70.0F, 48.0F, 1.0F, 0.0F),
            new Curtain(-2.9F, -1.2F, 92.0F, PlazaPlan.G + 78.0F, 38.0F, 1.3F, 2.1F),
            new Curtain(-2.2F, -0.2F, 150.0F, PlazaPlan.G + 64.0F, 56.0F, 0.8F, 4.0F),
            new Curtain(-1.9F, -0.9F, 70.0F, PlazaPlan.G + 86.0F, 30.0F, 1.6F, 5.3F),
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
