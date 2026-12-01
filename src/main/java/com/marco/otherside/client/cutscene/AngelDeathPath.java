package com.marco.otherside.client.cutscene;

import com.marco.otherside.entity.LittleAngelEntity;
import net.minecraft.util.Mth;

/**
 * 1.76.0: the camera of the Little Angel's fall ({@link AngelDeathCutscene}), kept apart so the tests can walk it: round the
 * angel, {@code angle} degrees from the line it faces, {@code distance} blocks off, {@code height} over its middle. Four
 * shots, cut on its beats: close on it as the light tears it; low and wide as it falls; near and slowly circling while it
 * kneels; circling out and up as it is raised; then wide, drawing back, as only light and feathers are left.
 */
public final class AngelDeathPath {

    /** A moment of the camera. */
    public record Shot(float angle, float distance, float height, float roll, float lookUp) {
    }

    private AngelDeathPath() {
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float part(float t, float from, float to) {
        return ease((t - from) / (to - from));
    }

    /** Where the camera is {@code t} ticks into the fall. */
    public static Shot at(float t) {
        if (t < LittleAngelEntity.DEATH_FALL) {
            float k = part(t, 0.0F, LittleAngelEntity.DEATH_FALL);
            return new Shot(Mth.lerp(k, 22.0F, 8.0F), Mth.lerp(k, 12.0F, 8.5F), Mth.lerp(k, 0.4F, -0.4F), Mth.lerp(k, -3.0F, 2.0F), 0.5F);
        }
        if (t < LittleAngelEntity.DEATH_IMPACT + 12) {
            float k = part(t, LittleAngelEntity.DEATH_FALL, LittleAngelEntity.DEATH_IMPACT);
            return new Shot(Mth.lerp(k, -62.0F, -40.0F), Mth.lerp(k, 15.0F, 12.5F), Mth.lerp(k, -1.8F, -0.6F), Mth.lerp(k, 4.0F, 0.0F), 0.0F);
        }
        if (t < LittleAngelEntity.DEATH_RISE) {
            float k = part(t, LittleAngelEntity.DEATH_IMPACT + 12, LittleAngelEntity.DEATH_RISE);
            return new Shot(Mth.lerp(k, 34.0F, 8.0F), Mth.lerp(k, 9.5F, 7.0F), Mth.lerp(k, 0.8F, 0.2F), 0.0F, 0.2F);
        }
        if (t < LittleAngelEntity.DEATH_BURST) {
            float k = part(t, LittleAngelEntity.DEATH_RISE, LittleAngelEntity.DEATH_BURST);
            return new Shot(Mth.lerp(k, -8.0F, 44.0F), Mth.lerp(k, 9.0F, 16.0F), Mth.lerp(k, -1.4F, -2.0F), Mth.lerp(k, 0.0F, -5.0F), 0.6F);
        }
        float k = part(t, LittleAngelEntity.DEATH_BURST, LittleAngelEntity.DEATH_DURATION);
        return new Shot(Mth.lerp(k, 18.0F, 4.0F), Mth.lerp(k, 18.0F, 25.0F), Mth.lerp(k, 0.0F, 2.5F), 0.0F,
                Mth.lerp(part(t, LittleAngelEntity.DEATH_BURST, LittleAngelEntity.DEATH_BURST + 14), 0.5F, 3.5F) * (1.0F - 0.6F * k));
    }
}
