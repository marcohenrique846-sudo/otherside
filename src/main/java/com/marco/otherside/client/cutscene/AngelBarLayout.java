package com.marco.otherside.client.cutscene;

import net.minecraft.util.Mth;

/**
 * 1.78.0: the sizes and places of the Little Angel's boss bar ({@link AngelBossBar}), in its frame's pixels, on their own so
 * that they can be checked without the client's drawing: compact, at the top of the screen, the lettering resting right on
 * the frame.
 */
public final class AngelBarLayout {

    /** How wide the whole thing is, wings and all. */
    public static final float WHOLE = 1414.0F;
    /** The groove's top. */
    public static final int GROOVE_Y0 = 96;
    /** The lettering's top, and the tops of the title's and the subtitle's images (the subtitle's is 46 tall). */
    public static final int LETTERS_TOP = -34;
    public static final int TITLE_Y = -52;
    public static final int SUBTITLE_Y = 14;

    private AngelBarLayout() {
    }

    /** How wide the whole bar is drawn on a screen {@code screen} wide (GUI pixels). */
    public static float width(int screen) {
        return Math.min(screen - 8.0F, Mth.clamp(screen * 0.48F, 250.0F, 330.0F));
    }

    /** Where the frame's top goes for the bar the game would put at {@code y}: its lettering right at the top of the screen. */
    public static float top(int y, float scale) {
        return y - 8.0F - LETTERS_TOP * scale;
    }
}
