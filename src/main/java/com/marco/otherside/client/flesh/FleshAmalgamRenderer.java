package com.marco.otherside.client.flesh;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.FleshRatEntity;
import com.marco.otherside.flesh.FleshAmalgamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.phys.Vec3;

/**
 * 1.106.0: the Flesh Amalgam; while it is in its tank, the Flesh Rat it is then and the three cows with it: it circles among them, darts at
 * one after the other, swells with each, and shakes before it bursts.
 */
public class FleshAmalgamRenderer extends MobRenderer<FleshAmalgamEntity, FleshAmalgamModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/flesh_amalgam.png");
    /** How large the rat is after none, one, two, three cows, and as it bursts. */
    private static final float[] GROWN = {1.5F, 2.1F, 2.9F, 3.8F, 5.4F};

    private FleshRatEntity rat;
    private final Cow[] cows = new Cow[3];
    private long stepped;

    public FleshAmalgamRenderer(EntityRendererProvider.Context context) {
        super(context, new FleshAmalgamModel(context.bakeLayer(FleshAmalgamModel.LAYER_LOCATION)), 3.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(FleshAmalgamEntity flesh) {
        return TEXTURE;
    }

    @Override
    protected void scale(FleshAmalgamEntity flesh, PoseStack pose, float partial) {
        float s = FleshAmalgamEntity.SIZE;
        float wide = 1.0F;
        if (flesh.isDeadOrDying()) {
            // it fills: faster and faster
            float k = Mth.clamp((flesh.deathTime + partial) / FleshAmalgamEntity.DYING, 0.0F, 1.0F);
            float beat = Mth.sin((float) Math.pow(k, 1.6D) * 44.0F) * 0.05F * (0.4F + k);
            s *= 1.0F + 0.28F * k * k * k + beat;
            wide = 1.0F + 0.10F * k * k - beat * 0.6F;
        } else if (flesh.phase() == FleshAmalgamEntity.RISING) {
            float k = Mth.clamp(flesh.age(partial) / 22.0F, 0.0F, 1.0F);
            float q = k - 1.0F;
            s *= 0.45F + 0.55F * (1.0F + 2.9F * q * q * q + 1.9F * q * q);
        }
        pose.scale(s * wide, s / wide, s * wide);
    }

    @Override
    protected float getWhiteOverlayProgress(FleshAmalgamEntity flesh, float partial) {
        if (flesh.isDeadOrDying()) {
            float k = Mth.clamp((flesh.deathTime + partial) / FleshAmalgamEntity.DYING, 0.0F, 1.0F);
            return k * k * 0.45F * (0.5F + 0.5F * Mth.sin(k * k * 60.0F));
        }
        return 0.0F;
    }

    /** (It does not fall over.) */
    @Override
    protected float getFlipDegrees(FleshAmalgamEntity flesh) {
        return 0.0F;
    }

    @Override
    protected float getShadowRadius(FleshAmalgamEntity flesh) {
        return flesh.inTank() ? 0.0F : 3.0F;
    }

    @Override
    public void render(FleshAmalgamEntity flesh, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (flesh.inTank()) {
            this.tank(flesh, partial, pose, buffers, light);
        } else {
            super.render(flesh, yaw, partial, pose, buffers, light);
        }
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private void tank(FleshAmalgamEntity flesh, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        ClientLevel level = (ClientLevel) flesh.level();
        if (this.rat == null || this.rat.level() != level) {
            this.rat = new FleshRatEntity(OtherSide.FLESH_RAT.get(), level);
            for (int i = 0; i < 3; i++) {
                this.cows[i] = new Cow(EntityType.COW, level);
            }
        }
        boolean feeding = flesh.phase() == FleshAmalgamEntity.FEEDING;
        float t = feeding ? flesh.age(partial) : -1.0F;
        long now = level.getGameTime();
        if (now != this.stepped) {
            this.stepped = now;
            this.rat.tickCount = (int) (now % 100000L);
            this.rat.walkAnimation.update(1.1F, 0.6F);
            this.rat.idleState.startIfStopped(this.rat.tickCount);
            for (Cow cow : this.cows) {
                cow.tickCount = this.rat.tickCount;
                cow.walkAnimation.update(feeding ? 1.1F : 0.35F, 0.6F);
            }
        }
        float clock = now % 100000L + partial;
        int eaten = 0;
        for (int i = 0; i < 3; i++) {
            if (t >= FleshAmalgamEntity.BITES[i]) {
                eaten = i + 1;
                continue;
            }
            // a cow, paddling in the water, turning slowly; near its end, in a fright
            Vec3 at = FleshAmalgamEntity.cow(i);
            Cow cow = this.cows[i];
            float turn = clock * (i == 1 ? -0.7F : 0.55F) + i * 130.0F;
            pose.pushPose();
            pose.translate(at.x, at.y + 0.22D * Mth.sin(clock * 0.06F + i * 2.0F) - 0.6D, at.z);
            pose.mulPose(Axis.ZP.rotationDegrees(14.0F * Mth.sin(clock * 0.045F + i)));
            pose.mulPose(Axis.XP.rotationDegrees(10.0F * Mth.sin(clock * 0.05F + i * 1.7F)));
            face(cow, turn);
            cow.hurtTime = 0;
            this.entityRenderDispatcher.render(cow, 0.0D, 0.0D, 0.0D, 0.0F, partial, pose, buffers, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT); // (the tank is lit from below and above)
            pose.popPose();
        }
        // the rat: round and round, then at each of them in a dart, back to the middle as it swells
        Vec3 at = circle(clock);
        Vec3 ahead = circle(clock + 1.0F);
        float size = GROWN[0];
        float shake = 0.0F;
        if (feeding) {
            Vec3 from = at;
            for (int i = 0; i < 3; i++) {
                float bite = FleshAmalgamEntity.BITES[i];
                Vec3 cow = FleshAmalgamEntity.cow(i);
                if (t < bite - 9.0F) {
                    break;
                }
                Vec3 start = i == 0 ? circle(clock - t + bite - 9.0F) : FleshAmalgamEntity.cow(i - 1).scale(0.72D);
                float k = (t - (bite - 9.0F)) / 9.0F;
                // (it draws back, then goes)
                float way = k < 0.45F ? -0.16F * Mth.sin(k / 0.45F * Mth.PI) : smoothIn((k - 0.45F) / 0.55F);
                at = start.lerp(cow.scale(0.72D), Math.min(way, 1.0F));
                ahead = cow;
                float fresh = Mth.clamp((t - bite) / 9.0F, 0.0F, 1.0F);
                size = t < bite ? GROWN[i] : Mth.lerp(springy(fresh), GROWN[i], GROWN[i + 1]);
                from = at;
            }
            float end = (t - FleshAmalgamEntity.BITES[2] - 4.0F) / (FleshAmalgamEntity.BURST - FleshAmalgamEntity.BITES[2] - 4.0F);
            if (end > 0.0F) {
                end = Math.min(end, 1.0F);
                Vec3 middle = new Vec3(0.0D, 3.4D, 0.0D);
                at = from.lerp(middle, smooth(end * 2.0F));
                shake = end;
                size = Mth.lerp(end * end, GROWN[3], GROWN[4]) * (1.0F + 0.10F * end * Mth.sin(t * (0.9F + 0.9F * end)));
                ahead = at.add(0.0D, 0.0D, 1.0D).yRot(0.0F);
            }
        }
        Vec3 way = ahead.subtract(at);
        float yaw = shake > 0.0F ? t * 9.0F : (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        pose.pushPose();
        pose.translate(at.x + shake * 0.16F * Mth.sin(t * 5.1F), at.y + shake * 0.12F * Mth.cos(t * 6.3F), at.z + shake * 0.16F * Mth.sin(t * 4.3F + 1.0F));
        float s = size / 1.3F;
        float fat = 1.0F + 0.10F * eaten + 0.35F * shake;
        pose.scale(s * fat, s * (1.0F + 0.2F * shake), s * (1.0F + 0.12F * shake));
        pose.translate(0.0D, -0.45D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(shake > 0.0F ? 18.0F * shake * Mth.sin(t * 1.9F) : 6.0F * Mth.sin(clock * 0.1F)));
        face(this.rat, yaw);
        this.rat.hurtTime = shake > 0.0F && Mth.sin(t * (1.0F + 1.4F * shake)) > 0.2F ? 8 : 0;
        this.entityRenderDispatcher.render(this.rat, 0.0D, 0.0D, 0.0D, 0.0F, partial, pose, buffers, light);
        pose.popPose();
    }

    private static float smoothIn(float x) {
        return x * x;
    }

    private static float springy(float x) {
        return x >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0D, -8.0D * x) * Mth.cos(x * 11.0F);
    }

    /** Where it swims when it is not after anything. */
    private static Vec3 circle(float clock) {
        float a = clock * 0.045F;
        return new Vec3(Mth.cos(a) * 1.5F, 3.6F + 1.3F * Mth.sin(a * 0.63F), Mth.sin(a) * 1.5F);
    }

    private static void face(LivingEntity who, float yaw) {
        who.yBodyRot = yaw;
        who.yBodyRotO = yaw;
        who.yHeadRot = yaw;
        who.yHeadRotO = yaw;
    }
}
