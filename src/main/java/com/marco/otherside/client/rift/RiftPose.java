package com.marco.otherside.client.rift;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * How a body falls: spread out on the air with its limbs loose and trailing, each at its own beat and a little behind the body (1);
 * drawn upright, feet first and arms up, for the landing (2); and giving at the knees as it touches ground (3). Laid over the model's own
 * animation while {@link RiftCutscene} draws a player.
 */
public final class RiftPose {

    /** What is being drawn now: how much of each of the three, and the time (ticks) the limbs beat by. */
    static boolean on;
    static float spread;
    static float upright;
    static float crouch;
    static float time;

    private RiftPose() {
    }

    /** From the player model's hook ({@code HumanoidModelCastMixin}), after every other pose. */
    public static void pose(HumanoidModel<?> model) {
        if (!on) {
            return;
        }
        float s = spread;
        float u = upright;
        float c = crouch;
        // the wind takes each limb by itself: two beats of different lengths, the lower the later
        float ra = flutter(0.0F, 1.0F);
        float la = flutter(2.1F, 1.13F);
        float rl = flutter(4.0F, 0.87F);
        float ll = flutter(5.3F, 0.95F);
        float sway = Mth.sin(time * 0.11F);
        set(model.rightArm, s * (0.55F + 0.16F * ra) + u * (-0.5F + 0.10F * ra) + c * -0.55F, s * 0.25F, s * (1.75F + 0.28F * la + 0.20F * sway) + u * (2.25F + 0.14F * la) + c * 0.75F);
        set(model.leftArm, s * (0.62F + 0.16F * la) + u * (-0.4F + 0.10F * la) + c * -0.45F, s * -0.25F, -(s * (1.60F + 0.28F * ra - 0.20F * sway) + u * (2.1F + 0.14F * ra) + c * 0.85F));
        set(model.rightLeg, s * (0.50F + 0.24F * rl) + u * (0.22F + 0.08F * rl) + c * -0.34F, 0.0F, s * (0.32F + 0.07F * ll) + u * 0.09F + c * 0.14F);
        set(model.leftLeg, s * (0.30F + 0.24F * ll) + u * (-0.16F + 0.08F * ll) + c * 0.28F, 0.0F, -(s * (0.27F + 0.07F * rl) + u * 0.07F + c * 0.12F));
        float all = Mth.clamp(s + u + c, 0.0F, 1.0F);
        model.head.xRot = Mth.lerp(all, model.head.xRot, s * (-0.62F + 0.06F * sway) + u * 0.35F + c * 0.42F);
        model.head.yRot = Mth.lerp(all, model.head.yRot, s * 0.16F * Mth.sin(time * 0.083F + 1.0F));
        model.head.zRot = s * 0.09F * sway;
        model.hat.copyFrom(model.head);
    }

    private static float flutter(float phase, float pace) {
        return 0.62F * Mth.sin(time * 0.47F * pace + phase) + 0.38F * Mth.sin(time * 1.13F * pace + phase * 1.7F);
    }

    /** Turned to these angles as far as the three together weigh (the model's own animation comes back as they let go). */
    private static void set(ModelPart part, float x, float y, float z) {
        float all = Mth.clamp(spread + upright + crouch, 0.0F, 1.0F);
        part.xRot = part.xRot * (1.0F - all) + x;
        part.yRot = part.yRot * (1.0F - all) + y;
        part.zRot = part.zRot * (1.0F - all) + z;
    }
}
