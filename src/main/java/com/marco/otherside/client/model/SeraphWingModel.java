package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SeraphWingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Seraph Wing (1.57.0). Geometry from blockbench/seraph_wing.bbmodel (regenerate with:
 * python tools/bbmodel_to_java.py blockbench/seraph_wing.bbmodel SeraphWing seraph_wing).
 * <p>Posed by code, pose to pose: each power has an anticipation (the wings gather back or rise), a fast strike with no
 * slow-down into it, and an overshoot that settles. The outer half of each wing (the "fore" bone) trails the inner half
 * (overlapping action), and the two sides are a touch out of step so they never move as twins.
 */
public class SeraphWingModel extends Model {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "seraph_wing"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/seraph_wing.png");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart core;
    private final ModelPart[] wing = new ModelPart[2];
    private final ModelPart[] fore = new ModelPart[2];

    public SeraphWingModel(ModelPart root) {
        super(RenderType::entityTranslucentEmissive);
        this.root = root;
        this.body = root.getChild("body");
        this.core = this.body.getChild("core");
        this.wing[0] = this.body.getChild("wing_left");
        this.wing[1] = this.body.getChild("wing_right");
        this.fore[0] = this.wing[0].getChild("arm_left").getChild("fore_left");
        this.fore[1] = this.wing[1].getChild("arm_right").getChild("fore_right");
    }

    public static LayerDefinition createBodyLayer() {
        return SeraphWingGeometry.create(CubeDeformation.NONE);
    }

    /**
     * @param state  the wing's power ({@link SeraphWingEntity}'s STATE_*)
     * @param t      ticks into it (with the partial tick)
     * @param age    ticks since it appeared (with the partial tick)
     */
    public void setupAnim(int state, float t, float age) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        // idle: a slow beat; the tips lag behind the arms
        float beat = Mth.sin(age * 0.13F);
        float up = 0.12F + beat * 0.22F;
        float foreBend = Mth.sin(age * 0.13F - 0.9F) * 0.2F;
        float sweep = 0.0F; // + = back, - = wrapped forward
        float roll = 0.0F;

        switch (state) {
            case SeraphWingEntity.STATE_FEATHERS -> {
                // gather back (ease in-out), then a snap forward at each wave that settles back
                float gather = ease(t / 12.0F);
                float flick = 0.0F;
                for (int w : SeraphWingEntity.FEATHER_WAVES) {
                    flick += pulse(t, w, 1.5F, 6.0F);
                }
                sweep = 0.75F * gather - 1.2F * flick;
                up += 0.2F * gather - 0.3F * flick;
                foreBend += 0.35F * flick;
            }
            case SeraphWingEntity.STATE_CRESCENTS -> {
                // a wide cut each time: wind the body round one way, whip it the other, overshoot and settle
                for (int i = 0; i < SeraphWingEntity.CRESCENT_CUTS.length; i++) {
                    int hit = SeraphWingEntity.CRESCENT_CUTS[i];
                    float dir = i == 0 ? 1.0F : -1.0F;
                    float wind = ease(Mth.clamp((t - (hit - 10)) / 8.0F, 0.0F, 1.0F)) * (t < hit ? 1.0F : 0.0F);
                    roll += dir * (-0.55F * wind + 0.75F * pulse(t, hit, 1.0F, 7.0F));
                    sweep += 0.4F * wind - 0.5F * pulse(t, hit, 1.0F, 7.0F);
                }
            }
            case SeraphWingEntity.STATE_ABYSS -> {
                // the wings close round the core while the vortex grows, then burst open with the abyss
                float close = ease(Mth.clamp(t / 20.0F, 0.0F, 1.0F)) * (t < SeraphWingEntity.ABYSS_BURST ? 1.0F : 0.0F);
                float open = pulse(t, SeraphWingEntity.ABYSS_BURST, 1.0F, 12.0F);
                sweep = -1.0F * close + 0.6F * open;
                up += 0.35F * close - 0.5F * open + Mth.sin(t * 0.5F) * 0.04F * close;
                foreBend += 0.6F * close - 0.3F * open;
                this.core.yRot = t * 0.35F;
            }
            case SeraphWingEntity.STATE_BEAT -> {
                // rise high (anticipation), slam down with no easing into the hit, hold, settle with an overshoot
                float slam = SeraphWingEntity.BEAT_SLAM;
                if (t < slam) {
                    float k = ease(t / slam);
                    up = 1.15F * k;
                    foreBend = 0.5F * k;
                    sweep = 0.35F * k;
                } else {
                    float d = t - slam;
                    float hit = d < 3.0F ? d / 3.0F : 1.0F;
                    float settle = d < 3.0F ? 0.0F : (float) Math.exp(-(d - 3.0F) / 8.0F) * Mth.cos((d - 3.0F) * 0.35F);
                    float down = -0.75F * (d < 3.0F ? hit * hit : settle);
                    up = Mth.lerp(Math.min(1.0F, d / 3.0F), 1.15F, down);
                    foreBend = -0.45F * (d < 3.0F ? hit : settle);
                    sweep = 0.0F;
                }
            }
            default -> {
            }
        }

        // the entrance: folded tight, then they unfurl (out past open, back to rest)
        if (age < SeraphWingEntity.ENTRANCE) {
            float k = age / SeraphWingEntity.ENTRANCE;
            float open = backOut(k);
            up = Mth.lerp(open, 1.4F, up);
            sweep = Mth.lerp(open, -1.3F, sweep);
            foreBend = Mth.lerp(open, 1.2F, foreBend);
        }

        // (left is +z rotation up, right mirrored; the right side runs a touch behind the left)
        float lag = 0.06F;
        float upR = up + (Mth.sin(age * 0.13F - 0.5F) - beat) * 0.22F * (state == SeraphWingEntity.STATE_IDLE ? 1.0F : 0.0F) - lag * up * 0.2F;
        this.wing[0].zRot = up;
        this.wing[1].zRot = -upR;
        this.wing[0].yRot = sweep;
        this.wing[1].yRot = -sweep * 0.96F;
        this.fore[0].zRot += foreBend;
        this.fore[1].zRot -= foreBend * 0.94F;
        this.body.zRot = roll;
        this.core.xRot += Mth.sin(age * 0.07F) * 0.2F;
        this.core.zRot += age * 0.05F;
    }

    /**
     * 1.58.0: worn on a player's back (see {@link com.marco.otherside.client.accessory.SeraphWingClient.WingState#pose}):
     * {@code up} raises both wings (left mirrored by right), {@code sweep} turns them back, {@code foreBend} folds the outer
     * halves; the right side runs a touch behind the left, and the core turns slowly.
     */
    public void setupWorn(float up, float sweep, float foreBend, float age) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float lag = Mth.sin(age * 0.13F - 0.5F) * 0.03F;
        this.wing[0].zRot = up;
        this.wing[1].zRot = -(up + lag);
        this.wing[0].yRot = sweep;
        this.wing[1].yRot = -sweep * 0.96F;
        this.fore[0].zRot += foreBend;
        this.fore[1].zRot -= foreBend * 0.94F;
        this.core.xRot += Mth.sin(age * 0.07F) * 0.2F;
        this.core.zRot += age * 0.05F;
    }

    /** Ease in and out (smoothstep). */
    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    /** Over its target and back: 0 → 1 → a little past → 1. */
    private static float backOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F) - 1.0F;
        float s = 1.9F;
        return x * x * ((s + 1.0F) * x + s) + 1.0F;
    }

    /** A quick strike at {@code at}: rises over {@code in} ticks (no slow-down into it), dies away over {@code out}. */
    private static float pulse(float t, float at, float in, float out) {
        if (t < at - in) {
            return 0.0F;
        }
        if (t < at) {
            float k = (t - (at - in)) / in;
            return k * k;
        }
        return (float) Math.exp(-(t - at) / out);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        this.root.render(pose, buffer, light, overlay, colour);
    }
}
