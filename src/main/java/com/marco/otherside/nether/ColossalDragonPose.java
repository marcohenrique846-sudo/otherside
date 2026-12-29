package com.marco.otherside.nether;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 1.101.0: where the mouth of a colossal dragon is, worked out where there is no model (the server). It walks the bones of
 * blockbench/colossal_dragon.bbmodel from the body along the neck to the jaws, each turned as the posture's animation turns it (its
 * middle), as the breath does and as {@code ColossalDragonModel.setupAnim} shares out the turns of the head. Redo a pose of the neck
 * there and it must be redone here; {@code testDragonBreathLeavesTheMouth} checks the two against one another's numbers.
 */
public final class ColossalDragonPose {

    /** How the neck's bones and the head stand at rest (radians) and how far apart they are (texels). */
    private static final float[] REST = {-0.576F, -0.4538F, -0.2793F, 0.0F, 0.2793F, 0.4887F, 0.576F};
    /** What each posture adds to them (degrees). */
    private static final float[] FLYING = {24.0F, 16.0F, 12.0F, 4.0F, -6.0F, -14.0F, -27.0F};
    private static final float[] LYING = {6.0F, 8.0F, 8.0F, 6.0F, -2.0F, -6.0F, -14.0F};
    private static final float[] STANDING = {0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F};
    /** And the breath, while the orbs leave. */
    private static final float[] BREATH = {7.5F, 6.5F, 5.0F, 2.0F, -3.0F, -5.0F, -10.5F};
    /** The opening between the jaws, in the head's own space (texels). */
    public static final Vector3f JAWS = new Vector3f(0.0F, 6.0F, -26.0F);

    private ColossalDragonPose() {
    }

    /**
     * The mouth from where the dragon stands, in blocks, the dragon facing {@code bodyYaw}.
     *
     * @param headYaw   how far its head is turned from its body (degrees)
     * @param headPitch how far it looks down (degrees)
     * @param climb     how it rises (1) or falls (-1), when it flies
     */
    public static Vec3 mouth(boolean flying, boolean lying, boolean breathing, float bodyYaw, float headYaw, float headPitch, float climb) {
        float[] posture = flying ? FLYING : lying ? LYING : STANDING;
        float yaw = Mth.clamp(headYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        float up = flying ? climb : 0.0F;
        Matrix4f at = new Matrix4f().translate(0.0F, -18.0F + (lying && !flying ? 27.5F : 0.0F), 0.0F).rotateX(-up * ColossalDragonEntity.CLIMB);
        for (int i = 0; i < 7; i++) {
            boolean head = i == 6;
            float x = REST[i] + (posture[i] + (breathing ? BREATH[i] : 0.0F)) * Mth.DEG_TO_RAD + (head ? pitch * 0.6F : pitch * 0.05F + up * 0.03F);
            at.translate(0.0F, i == 0 ? -4.0F : 0.0F, i == 0 ? -22.0F : -8.0F).rotateY(yaw * (head ? 0.25F : 0.11F)).rotateX(x);
        }
        Vector3f p = at.transformPosition(new Vector3f(JAWS));
        // (a model hangs head down, a block and a half and a bit up, its left at +x)
        Vec3 out = new Vec3(-p.x, 24.016F - p.y, p.z).scale(1.0D / ColossalDragonEntity.TEXELS);
        return out.yRot((180.0F - bodyYaw) * Mth.DEG_TO_RAD);
    }
}
