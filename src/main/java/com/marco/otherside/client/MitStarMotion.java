package com.marco.otherside.client;

import net.minecraft.util.Mth;

/**
 * How Mit's cyan star moves (1.71.0; {@link MitStarParticle} draws it). Kept apart from the particle, which is client only,
 * so the tests can check it.
 */
public final class MitStarMotion {

    private MitStarMotion() {
    }

    /** A star's full size (its quad's half-width), {@code u} 0..1 (1.73.0: about half what it was). */
    public static float size(float u) {
        return 0.032F + u * 0.032F;
    }

    /** Its size at {@code t} (0..1 of its life), in units of its full size: an overshooting pop, then held, then shrinking. */
    public static float grow(float t) {
        if (t < 0.15F) {
            float k = t / 0.15F - 1.0F; // eased out with an overshoot ("back")
            return 1.0F + 2.7F * k * k * k + 1.7F * k * k;
        }
        return t > 0.7F ? Mth.clamp((1.0F - t) / 0.3F, 0.0F, 1.0F) : 1.0F;
    }

    /** Which of the six frames shows at {@code age} (back and forth, one frame every 2 ticks). */
    public static int frame(int age) {
        int i = (age / 2) % 10;
        return i < 6 ? i : 10 - i;
    }
}
