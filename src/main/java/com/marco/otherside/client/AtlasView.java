package com.marco.otherside.client;

import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * 1.73.0: how the Star Atlas looks at its galaxy: from above. The camera stands {@code dist} from the point looked at, tipped
 * {@code pitch} degrees down onto the galaxy's disc (90: straight down) and turned {@code yaw} degrees round it. Kept apart
 * from the screen, which is client only, so the tests can check it.
 */
public final class AtlasView {

    /** How steeply the camera looks down when the atlas opens, and how far dragging can tip it (degrees). */
    public static final float PITCH = 74.0F;
    public static final float PITCH_MIN = 35.0F;
    public static final float PITCH_MAX = 89.0F;
    /** How far off the camera comes to rest (the whole galaxy and its worlds in view from above). */
    public static final float DISTANCE = 440.0F;

    private AtlasView() {
    }

    /**
     * Screen x, y, the scale and the depth of the point ({@code px, py, pz}, from the point looked at) on a screen
     * {@code width} by {@code height}; null behind the camera.
     */
    @Nullable
    public static float[] project(float px, float py, float pz, float yaw, float pitch, float dist, int width, int height) {
        float ya = yaw * Mth.DEG_TO_RAD;
        float pa = pitch * Mth.DEG_TO_RAD;
        float rx = px * Mth.cos(ya) - pz * Mth.sin(ya);
        float rz = px * Mth.sin(ya) + pz * Mth.cos(ya);
        // looking down: what is higher is nearer, what is farther off shows higher on the screen
        float ry = py * Mth.cos(pa) + rz * Mth.sin(pa);
        float depth = rz * Mth.cos(pa) - py * Mth.sin(pa) + dist;
        if (depth < 4.0F) {
            return null;
        }
        float scale = height * 1.1F / depth;
        return new float[]{width / 2.0F + rx * scale, height / 2.0F - ry * scale, scale, depth};
    }
}
