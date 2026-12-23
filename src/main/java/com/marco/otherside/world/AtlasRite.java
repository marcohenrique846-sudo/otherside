package com.marco.otherside.world;

import com.marco.otherside.entity.MitOlderEntity;
import net.minecraft.util.Mth;

/**
 * 1.91.0: the times of the older Mit improving an atlas, in ticks and in seconds of her animation ("melhorar", made by
 * {@code tools/mit_adult/motion.py}), shared by the entity (when the atlas really changes), the drawing of the book in her
 * hands, the cutscene and the tests.
 * <p>Where the book is, in her model's pixels (she faces -z, her right is +x, up is +y): it flies to her hands, lies in them
 * while she looks it over, rises and opens; the great key goes down into its gutter and turns; in the flash it becomes the
 * Radiant Atlas; it shuts, comes back to her hands and flies home.
 */
public final class AtlasRite {

    /** How long it lasts, and when the atlas becomes the Radiant one. */
    public static final int LENGTH = 260;
    public static final int CHANGE = 156;

    /** The moments of it (seconds). */
    public static final float TAKE = 0.95F;
    public static final float CRADLED = 1.9F;
    public static final float RISE = 3.5F;
    public static final float OPEN = 4.5F;
    public static final float KEY_IN = 7.1F;
    public static final float TURN = 7.42F;
    public static final float FLASH = 7.8F;
    public static final float KEY_OUT = 8.5F;
    public static final float SHUT = 9.35F;
    public static final float BACK = 10.4F;
    public static final float GIVE = 11.6F;
    public static final float HOME = 12.4F;

    /** Where the book lies in her hands, and where it floats open. */
    private static final float[] CRADLE = {0.0F, 42.3F, -12.0F};
    private static final float[] ALOFT = {0.0F, 46.0F, -17.0F};
    private static final float[] OFFERED = {0.0F, 42.0F, -19.0F};

    /** Client: sounds and motes, each tick (set by the client setup). */
    public static java.util.function.Consumer<MitOlderEntity> client = m -> {
    };

    private AtlasRite() {
    }

    public static void clientTick(MitOlderEntity mit) {
        client.accept(mit);
    }

    /**
     * The book at a moment: whether it is there, its place (x, y, z: its middle while shut, its gutter once open), how upright it stands (degrees: 0
     * lying face up, 90 upright facing away from her), its turn about the vertical (degrees), how open it is (0..1), its size.
     */
    public record Book(boolean shown, float x, float y, float z, float upright, float turn, float open, float size) {
    }

    /** The book at {@code t} seconds; the one it comes from and goes back to holds it at (px, py, pz) in her pixels. */
    public static Book book(float t, float px, float py, float pz) {
        if (t < TAKE || t > HOME) {
            return new Book(false, 0, 0, 0, 0, 0, 0, 1);
        }
        float[] at = new float[3];
        float upright = 0.0F;
        float turn = 0.0F;
        float[] hand = {px, py, pz};
        if (t < CRADLED) {
            float k = smooth((t - TAKE) / (CRADLED - TAKE));
            mix(at, hand, CRADLE, k);
            at[1] += Mth.sin(k * Mth.PI) * 14.0F; // in an arc, a full turn on the way
            upright = 90.0F * (1.0F - k);
            turn = 360.0F * k;
        } else if (t < RISE) {
            mix(at, CRADLE, CRADLE, 0.0F);
            at[1] += Mth.sin((t - CRADLED) * 2.2F) * 0.25F;
        } else if (t < SHUT) {
            float k = smooth((t - RISE) / (OPEN - RISE));
            mix(at, CRADLE, ALOFT, k);
            // it hovers, held still while the key is in it, and starts at the flash
            float calm = 1.0F - window(t, 6.4F, 6.9F, 8.0F, 8.6F);
            at[1] += (Mth.sin((t - RISE) * 2.4F) * 0.7F) * k * calm;
            upright = 10.0F * k * calm;
        } else if (t < GIVE) {
            float k = smooth((t - SHUT) / (BACK - SHUT));
            float give = smooth((t - 10.9F) / 0.6F);
            mix(at, ALOFT, CRADLE, k);
            at[1] += Mth.sin((t - RISE) * 2.4F) * 0.7F * (1.0F - k); // the hovering dies away as it sinks into her hands
            mix(at, at.clone(), OFFERED, give);
            upright = 10.0F * (1.0F - k) + 12.0F * give;
        } else {
            float k = (t - GIVE) / (HOME - GIVE);
            k = k * k * (2.2F - 1.2F * k); // slow to leave, quick to arrive
            mix(at, OFFERED, hand, k);
            at[1] += Mth.sin(k * Mth.PI) * 11.0F;
            upright = 12.0F + 78.0F * k;
            turn = 360.0F * smooth(k);
        }
        float open = smooth((t - 3.75F) / 0.85F) * (1.0F - smooth((t - 8.75F) / 0.6F));
        float size = 1.0F + 0.12F * window(t, FLASH - 0.05F, FLASH + 0.05F, FLASH + 0.1F, FLASH + 0.9F);
        return new Book(true, at[0], at[1], at[2], upright, turn, open, size);
    }

    private static void mix(float[] out, float[] a, float[] b, float k) {
        for (int i = 0; i < 3; i++) {
            out[i] = Mth.lerp(k, a[i], b[i]);
        }
    }

    public static float smooth(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    /** 0, rising to 1 from a to b, falling back from c to d. */
    public static float window(float t, float a, float b, float c, float d) {
        return smooth((t - a) / (b - a)) * (1.0F - smooth((t - c) / (d - c)));
    }
}
