package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 1.75.0: how the Seraph Wing ({@code mesh/seraph_wing.json}, made by {@code tools/seraph_wing_175_model.js}) holds itself
 * on a back, from the numbers {@code SeraphWingClient.WingState} gives: raised by {@code up}, turned back by {@code sweep},
 * its outer half bent by {@code fore}, furled against the back by {@code fold}, and, in the air, a wave running out along
 * the five joints at {@code beat} (radians), as strong as {@code amount}, and, gliding, its feathers lifted off the back by
 * {@code tilt} so they are still seen from behind. The right wing runs a touch behind the left,
 * the long feathers fan as it opens, so nothing moves as twins. Kept apart from the layer so the tests can pose it.
 */
public final class SeraphWingPose {

    public static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "seraph_wing");
    public static final String[] SIDES = {"direita", "esquerda"};
    private static final String[] JOINTS = {"", "_braco", "_antebraco", "_mao", "_ponta"};
    public static final int FEATHERS = 13;
    /** Gliding, how far (radians) the trailing feathers rise off the back: flat, they would be seen edge on. */
    public static final float GLIDE_TILT = 0.7F;
    /** Furled: per joint, the lift (z) and the turn back (y). */
    private static final float[] FOLD_LIFT = {-0.12F, 0.22F, -0.72F, -0.52F, -0.28F};
    private static final float[] FOLD_BACK = {0.72F, 0.2F, 0.05F, 0.0F, 0.0F};

    private SeraphWingPose() {
    }

    public static BlockbenchMesh.Pose pose(BlockbenchMesh mesh, float up, float sweep, float fore, float fold, float beat,
                                           float amount, float tilt, float age) {
        BlockbenchMesh.Pose pose = mesh.pose();
        fold = Mth.clamp(fold, 0.0F, 1.0F);
        for (int side = 0; side < 2; side++) {
            // +x is the right wing: lifting turns it +z, sweeping it back turns it -y
            float s = side == 0 ? 1.0F : -1.0F;
            float phase = beat - side * 0.28F;
            float[] lift = {up * 0.6F, up * 0.16F, fore * 0.34F, fore * 0.44F, fore * 0.36F};
            float[] back = {sweep * 0.75F, sweep * 0.26F, sweep * 0.16F, 0.0F, 0.0F};
            for (int j = 0; j < JOINTS.length; j++) {
                float wave = Mth.sin(phase - j * 0.62F) * amount * (j == 0 ? 0.04F : 0.1F + 0.015F * j);
                // furled it still breathes
                float breath = Mth.sin(age * 0.07F - j * 0.5F - side * 0.4F) * 0.025F;
                float z = Mth.lerp(fold, lift[j] + wave, FOLD_LIFT[j] + breath);
                float y = Mth.lerp(fold, back[j], FOLD_BACK[j]);
                float x = j == 0 ? -GLIDE_TILT * Mth.clamp(tilt, 0.0F, 1.0F) : 0.0F;
                pose.rotate(mesh.bone("asa_" + SIDES[side] + JOINTS[j]), x, -s * y, s * z);
            }
            for (int n = 1; n <= FEATHERS; n++) {
                float f = (n - 1) / (float) (FEATHERS - 1);
                float fan = (1.0F - fold) * (0.1F * (f - 0.35F) * (1.0F - Math.min(1.0F, Math.abs(sweep)))
                        + Mth.sin(phase - 2.6F - f * 1.4F) * amount * 0.09F * f)
                        - fold * 0.05F * f;
                pose.rotate(mesh.bone("remige_" + SIDES[side] + "_" + n), 0.0F, 0.0F, s * fan);
            }
        }
        return pose;
    }
}
