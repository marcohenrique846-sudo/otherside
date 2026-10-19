package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.PortalGuardianAnimations;
import com.marco.otherside.entity.StoneSentinelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Portal Guardian (the Stone Sentinel's body): the Blockbench model {@code blockbench/portal_guardian.bbmodel},
 * converted by {@code tools/bbmodel_to_java.py} ({@link PortalGuardianGeometry}, {@link PortalGuardianAnimations}).
 * One arm carries the Guardian Shield on its forearm (drawn by the renderer from the shield item's own model).
 * <p>
 * Each state of the boss plays a Blockbench animation, timed to the boss's own ticks:
 * <ul>
 *   <li>asleep: the first frame of "levantando" (kneeling, head bowed); waking: "levantando" stretched over the wake;</li>
 *   <li>guard: "parado" standing, blended into "andar" (walking) by the walk speed;</li>
 *   <li>shield bash: "ataque escudo", its thrust landing on the hit tick; charge: "correndo" after a crouched wind-up;</li>
 *   <li>slam: "pancada"; spikes: "espinhos"; tired: "cansado", its panting held as long as the rest lasts;</li>
 *   <li>dying: "cansado" down onto a knee, then it sinks.</li>
 * </ul>
 */
public class PortalGuardianModel extends HierarchicalModel<StoneSentinelEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "portal_guardian"), "main");

    /** Scratch vector for the keyframe interpolation (the model is only animated on the render thread). */
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart guardian;
    private final ModelPart body;
    private final ModelPart up;
    private final ModelPart head;
    private final ModelPart arm;
    private final ModelPart forearm;

    public PortalGuardianModel(ModelPart root) {
        this.root = root;
        this.guardian = root.getChild("PortalGuardianEntity");
        this.body = this.guardian.getChild("body");
        this.up = this.body.getChild("up");
        this.head = this.up.getChild("cabeca");
        this.arm = this.up.getChild("arm1");
        this.forearm = this.arm.getChild("antebraco");
    }

    public static LayerDefinition createBodyLayer() {
        return PortalGuardianGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    /** Moves {@code pose} into the forearm's space (where the shield is strapped), after {@link #setupAnim}. */
    public void transformToForearm(PoseStack pose) {
        this.root.translateAndRotate(pose);
        this.guardian.translateAndRotate(pose);
        this.body.translateAndRotate(pose);
        this.up.translateAndRotate(pose);
        this.arm.translateAndRotate(pose);
        this.forearm.translateAndRotate(pose);
    }

    /** Plays {@code animation} at {@code seconds} into it. */
    private void pose(AnimationDefinition animation, float seconds) {
        KeyframeAnimations.animate(this, animation, (long) (seconds * 1000.0F), 1.0F, CACHE);
    }

    /**
     * Seconds into an animation that holds its middle: the first {@code in} seconds play as they are, the last
     * {@code out} seconds end the state, and the part between is stretched to fill {@code stateSeconds}.
     */
    private static float held(float t, float stateSeconds, float length, float in, float out) {
        if (t <= in) {
            return t;
        }
        float tail = stateSeconds - out;
        if (t >= tail) {
            return length - out + (t - tail);
        }
        return in + (t - in) / Math.max(0.001F, tail - in) * (length - out - in);
    }

    @Override
    public void setupAnim(StoneSentinelEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - entity.tickCount;
        float ticks = entity.getStateTime(partial);
        float t = ticks / 20.0F;
        switch (entity.getAttackState()) {
            case StoneSentinelEntity.STATE_DORMANT -> pose(PortalGuardianAnimations.LEVANTANDO, 0.0F);
            case StoneSentinelEntity.STATE_WAKING -> pose(PortalGuardianAnimations.LEVANTANDO,
                    Mth.clamp(ticks / StoneSentinelEntity.WAKE_DURATION, 0.0F, 1.0F) * PortalGuardianAnimations.LEVANTANDO.lengthInSeconds());
            case StoneSentinelEntity.STATE_TIRED -> pose(PortalGuardianAnimations.CANSADO,
                    held(t, entity.getTiredTicks() / 20.0F, 4.0F, 0.38F, 0.88F));
            case StoneSentinelEntity.STATE_DYING -> {
                pose(PortalGuardianAnimations.CANSADO, Math.min(t, 1.0F));
                float d = Mth.clamp(ticks / StoneSentinelEntity.DEATH_TICKS, 0.0F, 1.0F);
                this.guardian.y += 10.0F * d * d; // sinks
                this.up.xRot += 0.5F * d;
            }
            case StoneSentinelEntity.STATE_BASH -> {
                // the thrust (0.3 s into the animation) lands on the hit tick; the rest recovers before the state ends
                float hit = StoneSentinelEntity.BASH_HIT;
                float s = ticks <= hit ? ticks / hit * 0.3F : 0.3F + (ticks - hit) / (20.0F - hit) * 1.2F;
                pose(PortalGuardianAnimations.ATAQUE_ESCUDO, Math.min(s, 1.5F));
            }
            case StoneSentinelEntity.STATE_CHARGE -> {
                if (ticks < StoneSentinelEntity.CHARGE_WINDUP) {
                    pose(PortalGuardianAnimations.CORRENDO, 0.0F); // crouched behind the shield
                    this.body.y += 2.0F * Mth.clamp(ticks / 6.0F, 0.0F, 1.0F);
                } else {
                    pose(PortalGuardianAnimations.CORRENDO, (ticks - StoneSentinelEntity.CHARGE_WINDUP) / 20.0F
                            % PortalGuardianAnimations.CORRENDO.lengthInSeconds());
                }
            }
            case StoneSentinelEntity.STATE_SLAM -> pose(PortalGuardianAnimations.PANCADA, t);
            case StoneSentinelEntity.STATE_SPIKES -> pose(PortalGuardianAnimations.ESPINHOS, t);
            default -> {
                // Guard, walking blended in with the speed
                float walk = Mth.clamp(limbSwingAmount * 2.0F, 0.0F, 1.0F);
                KeyframeAnimations.animate(this, PortalGuardianAnimations.PARADO, (long) (ageInTicks * 50.0F), 1.0F - walk, CACHE);
                if (walk > 0.0F) {
                    this.animateWalk(PortalGuardianAnimations.ANDAR, limbSwing, limbSwingAmount, 1.0F, 2.0F);
                }
                if (entity.getAttackState() == StoneSentinelEntity.STATE_IDLE || entity.getAttackState() == StoneSentinelEntity.STATE_RETURNING) {
                    this.head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
                    this.head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
                }
            }
        }
        if (entity.isEnraged()) {
            this.head.zRot += Mth.sin(ageInTicks * 0.6F) * 0.02F; // trembling with fury
        }
    }
}
