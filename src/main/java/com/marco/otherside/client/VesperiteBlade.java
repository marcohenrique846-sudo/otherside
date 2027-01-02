package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.item.VesperiteSwordItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.102.0: how the Vesperite Sword lies in the hand (held across to parry, driven forward into a wall that slows a fall) and the light each
 * swing of it leaves in the air. Since 1.103.0 it has a way of its own: a guard with both hands on the hilt (seen by others) and the blade
 * lying slantwise before the eyes (seen by its bearer), and three blows that follow one another, down from the right, back from the left, and
 * down from overhead, each with its crescent, its sparks, and a cut that opens on what it strikes. Since 1.106.0 its bearer sees their own
 * two arms hold it ({@link #hands}: the sword and both arms are placed from where the fist is and which way blade and edge point), a fourth
 * blow, a thrust, ends the chain, and the crescents are textured ({@code tools/slash_1106.py}).
 */
public final class VesperiteBlade implements IClientItemExtensions {

    /** Ticks: to draw back, until the blade is through, until it has settled, until it is in guard again. */
    private static final float DRAWN = 1.8F;
    private static final float THROUGH = 4.2F;
    private static final float SETTLED = 6.4F;
    private static final float OVER = 12.0F;
    /** How many blows follow one another, and the last of them. */
    private static final int STEPS = 4;
    private static final int THRUST = 3;
    /** A blow struck within so many ticks of the last is the next of them. */
    private static final int CHAIN = 26;
    /** How long the crescent and a cut last. */
    private static final int TRAIL = 9;
    private static final int CUT = 9;

    /** A blow: the tick it began, which of the four, and how the arms and the hand were at that moment. */
    private record Blow(long began, int step, float[] arms, Grip hand) {
    }

    /** A cut on something struck: when, by which blow, and which way it runs. */
    private record Cut(long began, int step, int side) {
    }

    private static final Map<Integer, Blow> BLOWS = new HashMap<>();
    private static final Map<Integer, Integer> LAST = new HashMap<>();
    private static final Map<Integer, Cut> CUTS = new HashMap<>();

    // the arms: sword arm down/up (0 hanging, -90 before one, -180 overhead), the plane it moves in, its turn; the other arm's same; the body's turn
    private static final float[] GUARD = {-52, 0, -26, -58, 0, 40, 12};
    private static final float[][] ARMS_FROM = {{-172, -48, 10, -60, -30, 10, 30}, {-128, 66, -14, -84, 20, 30, -36}, {-196, -6, 0, -196, 6, 0, 6}, {34, 14, -34, -70, 0, 52, 40}};
    private static final float[][] ARMS_TO = {{-22, -56, -16, 10, -46, 20, -36}, {-34, 72, 14, 26, -40, 0, 34}, {-34, -4, -8, -34, 6, 10, -8}, {-94, -4, -4, 30, -34, 0, -40}};

    /** Before one's own eyes: where the fist is (right, up, back of the eyes), and how the sword is turned in it. */
    private record Grip(Vector3f at, Quaternionf turn) {

        /** {@code blade}: where the point goes; {@code edge}: where its edge looks, the way it cuts. */
        static Grip of(float x, float y, float z, float bx, float by, float bz, float ex, float ey, float ez) {
            Vector3f blade = new Vector3f(bx, by, bz).normalize();
            Vector3f edge = new Vector3f(ex, ey, ez);
            edge.sub(new Vector3f(blade).mul(edge.dot(blade))).normalize();
            Vector3f flat = new Vector3f(edge).cross(blade);
            return new Grip(new Vector3f(x, y, z), new Quaternionf().setFromNormalized(new Matrix3f(edge, blade, flat)));
        }

        Grip to(Grip other, float t) {
            return new Grip(new Vector3f(this.at).lerp(other.at, t), new Quaternionf(this.turn).slerp(other.turn, t));
        }
    }

    // (1.107.0: all of it lower and to the side: the middle of the view, where one aims, stays free but for the blink in which a blow crosses under it)
    private static final Grip REST = Grip.of(0.58F, -0.47F, -0.80F, -0.13F, 0.80F, -0.58F, -0.80F, -0.34F, -0.48F);
    private static final Grip PARRY = Grip.of(0.46F, -0.38F, -0.72F, -0.92F, 0.27F, -0.28F, 0.16F, 0.66F, -0.72F);
    private static final Grip WALL = Grip.of(0.44F, -0.26F, -0.56F, -0.10F, 0.10F, -1.0F, 0.0F, -1.0F, 0.0F);
    /** Each blow: drawn back, half way (under the middle of the view), through. */
    private static final Grip[][] BLOW = {
            {Grip.of(0.72F, -0.12F, -0.62F, 0.46F, 0.80F, 0.30F, -0.8F, -0.3F, -0.6F), Grip.of(0.34F, -0.47F, -0.92F, 0.10F, 0.14F, -0.98F, -1.0F, -0.7F, 0.0F), Grip.of(-0.22F, -0.62F, -0.72F, -0.86F, -0.24F, -0.44F, -0.3F, -0.6F, 0.8F)},
            {Grip.of(-0.26F, -0.58F, -0.64F, -0.88F, 0.06F, 0.34F, 0.5F, 0.1F, -0.9F), Grip.of(0.26F, -0.50F, -0.94F, -0.08F, 0.10F, -0.99F, 1.0F, 0.2F, 0.0F), Grip.of(0.74F, -0.38F, -0.70F, 0.88F, 0.38F, -0.28F, 0.3F, 0.3F, 0.9F)},
            {Grip.of(0.52F, 0.00F, -0.62F, 0.10F, 0.66F, 0.74F, 0.0F, 0.6F, -0.8F), Grip.of(0.44F, -0.28F, -0.90F, 0.02F, 0.52F, -0.85F, 0.0F, -0.8F, -0.6F), Grip.of(0.36F, -0.60F, -0.86F, -0.08F, -0.22F, -0.97F, 0.0F, -1.0F, 0.2F)},
            {Grip.of(0.62F, -0.44F, -0.40F, -0.20F, 0.16F, -0.96F, -0.7F, -0.7F, 0.0F), Grip.of(0.50F, -0.42F, -0.74F, -0.15F, 0.10F, -0.98F, -0.6F, -0.8F, 0.0F), Grip.of(0.34F, -0.38F, -1.10F, -0.11F, 0.09F, -0.99F, -0.4F, -0.9F, 0.0F)}};

    /** (For the demo's photographs.) The moment every blow is held at, or -1. */
    private static float held = -1.0F;

    /** (For the demo's photographs.) Holds a blow of {@code player}'s, and its cut on {@code struck}, at one moment. */
    public static void hold(AbstractClientPlayer player, int step, float age, LivingEntity struck) {
        held = age;
        BLOWS.clear();
        CUTS.clear();
        if (age >= 0.0F) {
            BLOWS.put(player.getId(), new Blow(player.level().getGameTime(), step, GUARD, REST));
            if (struck != null) {
                CUTS.put(struck.getId(), new Cut(player.level().getGameTime(), step, 1));
            }
        }
    }

    private static float mark(float age) {
        return held >= 0.0F ? held : age;
    }

    private static float[] mix(float[] a, float[] b, float t) {
        float[] out = new float[a.length];
        for (int i = 0; i < a.length; i++) {
            out[i] = Mth.lerp(t, a[i], b[i]);
        }
        return out;
    }

    /** Where a blow has brought it {@code age} ticks on: drawn back, thrown through (a little too far), settled, and home. */
    private static float[] at(float[] start, float[] from, float[] to, float[] home, float age) {
        if (age < DRAWN) {
            float t = age / DRAWN;
            return mix(start, from, 1.0F - (1.0F - t) * (1.0F - t));
        }
        if (age < THROUGH) {
            float t = (age - DRAWN) / (THROUGH - DRAWN);
            return mix(from, to, t * t * (3.0F - 2.0F * t) * 1.06F);
        }
        if (age < SETTLED) {
            float t = (age - THROUGH) / (SETTLED - THROUGH);
            return mix(from, to, 1.06F + 0.05F * Mth.sin(t * Mth.PI) - 0.06F * t);
        }
        float t = Mth.clamp((age - SETTLED) / (OVER - SETTLED), 0.0F, 1.0F);
        return mix(to, home, t * t * (3.0F - 2.0F * t));
    }

    private static float[] arms(Blow blow, float age) {
        return at(blow.arms, ARMS_FROM[blow.step], ARMS_TO[blow.step], GUARD, age);
    }

    /** The same for the fist: drawn back, swung in an arc by way of the middle and a little past its end, settled, and {@code home}. */
    private static Grip hand(Blow blow, float age, Grip home) {
        Grip[] way = BLOW[blow.step];
        if (age < DRAWN) {
            float t = age / DRAWN;
            return blow.hand.to(way[0], 1.0F - (1.0F - t) * (1.0F - t));
        }
        if (age < SETTLED) {
            float t = Math.min(1.0F, (age - DRAWN) / (THROUGH - DRAWN));
            float s = t * t * (3.0F - 2.0F * t) * 1.05F;
            if (age > THROUGH) {
                float u = (age - THROUGH) / (SETTLED - THROUGH);
                s = 1.05F + 0.05F * Mth.sin(u * Mth.PI) - 0.05F * u;
            }
            Vector3f at = new Vector3f(way[0].at).mul((1.0F - s) * (1.0F - 2.0F * s)).add(new Vector3f(way[1].at).mul(4.0F * s * (1.0F - s))).add(new Vector3f(way[2].at).mul(s * (2.0F * s - 1.0F)));
            return new Grip(at, s < 0.5F ? way[0].to(way[1], s * 2.0F).turn : way[1].to(way[2], s * 2.0F - 1.0F).turn);
        }
        float t = Mth.clamp((age - SETTLED) / (OVER - SETTLED), 0.0F, 1.0F);
        return way[2].to(home, t * t * (3.0F - 2.0F * t));
    }

    /** The bearer's arms, after the model's own animation (a mixin calls this): the guard, or the blow under way. */
    public static void pose(HumanoidModel<?> model, LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks) {
        if (!(entity.getMainHandItem().getItem() instanceof VesperiteSwordItem) || entity.isUsingItem() || entity.getSwimAmount(1.0F) > 0.0F || entity.isFallFlying()
                || entity.isSleeping() || entity.level() == null) {
            return;
        }
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        float out = right ? 1.0F : -1.0F;
        Blow blow = BLOWS.get(entity.getId());
        float age = blow == null ? OVER : mark(entity.level().getGameTime() - blow.began + Mth.frac(ageInTicks));
        boolean striking = blow != null && age < OVER;
        if (!striking && entity.swinging) {
            return; // (the off hand's swing, or one not yet seen)
        }
        float[] a = striking ? arms(blow, age) : GUARD.clone();
        float free = striking ? Mth.clamp((age - SETTLED) / (OVER - SETTLED), 0.0F, 1.0F) : 1.0F;
        // it breathes, and gives with the steps
        a[0] += free * (Mth.sin(ageInTicks * 0.07F) * 1.6F + Mth.cos(limbSwing * 0.6662F) * 7.0F * limbSwingAmount);
        a[3] += free * (Mth.sin(ageInTicks * 0.07F) * 1.6F + Mth.cos(limbSwing * 0.6662F) * 7.0F * limbSwingAmount);
        ModelPart main = right ? model.rightArm : model.leftArm;
        ModelPart off = right ? model.leftArm : model.rightArm;
        float twist = a[6] * out * Mth.DEG_TO_RAD;
        model.body.yRot = twist;
        model.rightArm.x = -Mth.cos(twist) * 5.0F;
        model.rightArm.z = Mth.sin(twist) * 5.0F;
        model.leftArm.x = Mth.cos(twist) * 5.0F;
        model.leftArm.z = -Mth.sin(twist) * 5.0F;
        main.xRot = a[0] * Mth.DEG_TO_RAD + (striking ? 0.0F : model.head.xRot * 0.25F);
        main.zRot = a[1] * out * Mth.DEG_TO_RAD;
        main.yRot = a[2] * out * Mth.DEG_TO_RAD + twist * 0.5F;
        if (entity.getOffhandItem().isEmpty()) {
            off.xRot = a[3] * Mth.DEG_TO_RAD + (striking ? 0.0F : model.head.xRot * 0.25F);
            off.zRot = a[4] * out * Mth.DEG_TO_RAD;
            off.yRot = a[5] * out * Mth.DEG_TO_RAD + twist * 0.5F;
        }
        // (1.106.0) the feet take part: one step into the blow, and back
        if (striking && entity.onGround() && !entity.isPassenger()) {
            float into = Mth.sin(Mth.clamp(age / OVER, 0.0F, 1.0F) * Mth.PI) * (1.0F - Math.min(1.0F, limbSwingAmount * 2.0F));
            float fore = (blow.step == 1 ? 0.34F : -0.34F) * (blow.step == THRUST ? 1.7F : 1.0F) * into * out;
            model.rightLeg.xRot += fore;
            model.leftLeg.xRot -= fore;
            model.rightLeg.yRot += 0.16F * into;
            model.leftLeg.yRot -= 0.16F * into;
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ one's own hands

    /** How large the sword and the arms are before the eyes; the middle of each fist on the hilt (the model's texels, down from its guard). */
    private static final float SWORD = 0.60F;
    private static final float ARM = 0.66F;
    private static final float FIST = 1.9F;
    private static final float OTHER = 5.5F;
    /** Where the shoulder of the sword arm is (the other's is on the other side). */
    private static final Vector3f SHOULDER = new Vector3f(0.40F, -0.66F, 0.06F);

    private static float raised;
    private static float walled;
    private static float lastTime;

    /** 1.106.0: the sword and both arms of the one who holds it, in place of the game's one hand. */
    public static void hands(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.isCanceled() || player == null || event.getHand() != InteractionHand.MAIN_HAND || !(event.getItemStack().getItem() instanceof VesperiteSwordItem) || player.isScoping()
                || player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND) {
            return;
        }
        event.setCanceled(true);
        float partial = event.getPartialTick();
        float time = player.tickCount + partial;
        float gone = Mth.clamp(time - lastTime, 0.0F, 3.0F);
        lastTime = time;
        boolean wall = player.isUsingItem() && VesperiteSwordItem.wallAhead(player) != null;
        raised = near(raised, player.isUsingItem() && !wall ? 1.0F : 0.0F, gone * (player.isUsingItem() ? 0.42F : 0.20F));
        walled = near(walled, wall ? 1.0F : 0.0F, gone * 0.34F);
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;

        Grip home = REST;
        if (raised > 0.0F) {
            home = home.to(PARRY, past(raised));
        }
        if (walled > 0.0F) {
            home = home.to(WALL, past(walled));
        }
        Blow blow = player.isUsingItem() ? null : BLOWS.get(player.getId());
        float age = blow == null ? 100.0F : mark(player.level().getGameTime() - blow.began + partial);
        Grip grip = blow != null && age < OVER ? hand(blow, age, home) : home;
        float free = Mth.clamp((age - SETTLED) / (OVER - SETTLED), 0.0F, 1.0F);
        Vector3f at = new Vector3f(grip.at);
        Quaternionf turn = new Quaternionf(grip.turn);
        // it breathes, and is late for the turns of the head
        at.add(Mth.sin(time * 0.045F) * 0.004F * free, Mth.sin(time * 0.07F) * 0.009F * free, 0.0F);
        float late = Mth.clamp(Mth.wrapDegrees(player.getViewYRot(partial) - Mth.rotLerp(partial, player.yBobO, player.yBob)) * 0.45F, -14.0F, 14.0F) * free * side;
        float nod = Mth.clamp((player.getViewXRot(partial) - Mth.lerp(partial, player.xBobO, player.xBob)) * 0.4F, -12.0F, 12.0F) * free;
        turn.premul(new Quaternionf().rotationZYX((late + Mth.sin(time * 0.07F + 0.8F) * 1.3F * free) * Mth.DEG_TO_RAD, 0.0F, -nod * Mth.DEG_TO_RAD));
        if (walled > 0.0F) {
            float speed = (float) Mth.clamp(-player.getDeltaMovement().y, 0.0D, 1.0D);
            float shake = (0.004F + 0.02F * speed) * walled;
            at.add(Mth.sin(time * 2.9F) * shake, Mth.sin(time * 3.7F) * shake + 0.08F * speed * walled, 0.0F);
        }
        // (the game lowers the hand after each blow until the next is ready: here the blow itself is that)
        at.y -= 0.7F * event.getEquipProgress() * (blow == null ? 1.0F : Mth.clamp((age - OVER) / 5.0F, 0.0F, 1.0F));
        if (side < 0) { // the left-handed: everything the other way round
            at.x = -at.x;
            turn = new Quaternionf(turn.x, -turn.y, -turn.z, turn.w);
        }

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(turn);
        pose.scale(SWORD, SWORD, SWORD);
        pose.translate(0.0F, 0.5F + FIST / 16.0F, 0.0F);
        mc.getItemRenderer().renderStatic(player, event.getItemStack(), ItemDisplayContext.NONE, false, pose, event.getMultiBufferSource(), player.level(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, player.getId());
        pose.popPose();

        if (!player.isInvisible() && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            Vector3f blade = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
            arm(renderer, event, player, side > 0, at, blade, side);
            if (player.getOffhandItem().isEmpty()) {
                arm(renderer, event, player, side < 0, new Vector3f(at).sub(new Vector3f(blade).mul((OTHER - FIST) / 16.0F * SWORD)), blade, -side);
            }
        }
    }

    private static float near(float now, float to, float by) {
        return now < to ? Math.min(to, now + by) : Math.max(to, now - by);
    }

    /** A little past its place, and back. */
    private static float past(float t) {
        float u = t - 1.0F;
        return 1.0F + 2.1F * u * u * u + 1.1F * u * u;
    }

    /** One arm, sleeve and all, from off the lower edge of the view to the fist at {@code fist}, closed round the hilt. */
    private static void arm(PlayerRenderer renderer, RenderHandEvent event, LocalPlayer player, boolean right, Vector3f fist, Vector3f hilt, int side) {
        Vector3f way = new Vector3f(fist).sub(SHOULDER.x * side, SHOULDER.y, SHOULDER.z);
        float far = way.length();
        way.normalize();
        Vector3f across = new Vector3f(hilt).sub(new Vector3f(way).mul(hilt.dot(way)));
        if (across.lengthSquared() < 0.01F) {
            across.set(1.0F, 0.0F, 0.0F).sub(new Vector3f(way).mul(way.x));
        }
        across.normalize();
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        ModelPart arm = right ? model.rightArm : model.leftArm;
        ModelPart sleeve = right ? model.rightSleeve : model.leftSleeve;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(fist.x, fist.y, fist.z);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(across, way, new Vector3f(across).cross(way))));
        // (as long as it must be to reach the shoulder, out of sight)
        pose.scale(ARM, Math.max(ARM, (far + 0.1F) / 0.625F), ARM);
        pose.translate((right ? 1.0F : -1.0F) * (slim ? 0.5F : 1.0F) / 16.0F, -10.0F / 16.0F, 0.0F);
        var out = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        for (ModelPart part : new ModelPart[]{arm, sleeve}) {
            float x = part.x, y = part.y, z = part.z, xr = part.xRot, yr = part.yRot, zr = part.zRot;
            boolean seen = part.visible;
            part.setPos(0.0F, 0.0F, 0.0F);
            part.setRotation(0.0F, 0.0F, 0.0F);
            part.visible = part == arm || player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
            part.render(pose, out, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            part.setPos(x, y, z);
            part.setRotation(xr, yr, zr);
            part.visible = seen;
        }
        pose.popPose();
    }

    /** A blow is felt: the view gives a little the way the blade goes, and swings back. */
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        Blow blow = BLOWS.get(mc.player.getId());
        if (blow == null) {
            return;
        }
        float age = mark(mc.player.level().getGameTime() - blow.began + (float) event.getPartialTick()) - DRAWN;
        if (age <= 0.0F || age > 8.0F) {
            return;
        }
        float k = (float) (Math.sin(age * 0.95F) * Math.exp(-age * 0.42F)) * mc.options.screenEffectScale().get().floatValue();
        int side = mc.player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        event.setRoll(event.getRoll() + k * side * (blow.step == 0 ? -1.7F : blow.step == 1 ? 1.7F : 0.0F));
        event.setPitch(event.getPitch() + k * (blow.step == 2 ? 1.8F : blow.step == THRUST ? -0.9F : 0.5F));
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (entity.isUsingItem() && entity.getUsedItemHand() == hand && VesperiteSwordItem.wallAhead(entity) != null) {
            return HumanoidModel.ArmPose.ITEM; // the arm forward, the blade level: in the wall
        }
        return null;
    }

    /** (In the other hand: the main one is drawn by {@link #hands}.) */
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        HumanoidArm using = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float t = player.isUsingItem() && using == arm ? Mth.clamp((player.getTicksUsingItem() + partialTick) / 3.5F, 0.0F, 1.0F) : 0.0F;
        t = past(t);
        pose.translate(side * Mth.lerp(t, 0.56F, 0.42F), -0.52F + equip * -0.6F + 0.10F * t, -0.72F);
        pose.mulPose(Axis.XP.rotationDegrees(-102.25F * t));
        pose.mulPose(Axis.YP.rotationDegrees(side * 13.365F * t));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 78.05F * t));
        return true;
    }

    // ------------------------------------------------------------------------------------------------------------------ the blows

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            BLOWS.clear();
            LAST.clear();
            CUTS.clear();
            return;
        }
        if (held >= 0.0F) {
            return;
        }
        long now = mc.level.getGameTime();
        for (AbstractClientPlayer player : mc.level.players()) {
            int swing = player.swinging && player.swingingArm != InteractionHand.OFF_HAND ? player.swingTime : -1;
            int last = LAST.getOrDefault(player.getId(), -1);
            Blow before = BLOWS.get(player.getId());
            if (swing >= 0 && (last < 0 || swing < last) && player.getMainHandItem().getItem() instanceof VesperiteSwordItem
                    && (before == null || now - before.began >= THROUGH)) { // (a blow is not broken off before it is through)
                float age = before == null ? OVER : now - before.began;
                int step = before != null && age <= CHAIN ? (before.step + 1) % STEPS : 0;
                BLOWS.put(player.getId(), new Blow(now, step, age < OVER ? arms(before, age) : GUARD, age < OVER ? hand(before, age, REST) : REST));
                mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F, step == 2 ? 0.95F : step == THRUST ? 1.75F : 1.35F + 0.15F * step, false);
                mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.5F + 0.2F * step, false);
            }
            LAST.put(player.getId(), swing);
            Blow blow = BLOWS.get(player.getId());
            if (blow != null && now - blow.began <= 6) {
                struck(mc, player, blow, now);
            }
        }
        BLOWS.entrySet().removeIf(e -> now - e.getValue().began > CHAIN || now < e.getValue().began);
        CUTS.entrySet().removeIf(e -> now - e.getValue().began > CUT || now < e.getValue().began);
    }

    /** What before the bearer has just been hurt: a cut opens on it, and light flies off the way the blade goes. */
    private static void struck(Minecraft mc, AbstractClientPlayer player, Blow blow, long now) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        for (LivingEntity one : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4.5D), e -> e != player && e.hurtDuration > 0 && e.hurtTime >= e.hurtDuration - 1)) {
            Cut had = CUTS.get(one.getId());
            Vec3 to = one.getBoundingBox().getCenter().subtract(eye);
            if (had != null && now - had.began < 6 || to.normalize().dot(look) < 0.35D) {
                continue;
            }
            int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            CUTS.put(one.getId(), new Cut(now, blow.step, side));
            Vec3 across = look.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize().scale(blow.step == 0 ? -side : blow.step == 1 ? side : 0.0D).add(blow.step == THRUST ? look.scale(0.9D) : Vec3.ZERO);
            Vec3 at = one.getBoundingBox().getCenter().subtract(to.normalize().scale(one.getBbWidth() * 0.5D));
            for (int i = 0; i < 16; i++) {
                double speed = 0.12D + one.getRandom().nextDouble() * 0.32D;
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, across.x * speed + one.getRandom().nextGaussian() * 0.07D,
                        (blow.step == 2 ? -0.18D : 0.02D) + one.getRandom().nextGaussian() * 0.09D, across.z * speed + one.getRandom().nextGaussian() * 0.07D);
            }
        }
    }

    private static ResourceLocation art(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + name + ".png");
    }

    private static final ResourceLocation SLASH = art("vesper_slash");
    private static final ResourceLocation LANCE = art("vesper_thrust");
    private static final ResourceLocation BURST = art("vesper_burst");

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || BLOWS.isEmpty() && CUTS.isEmpty() || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = mc.level.getGameTime();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 eye = event.getCamera().getPosition();
        for (Map.Entry<Integer, Blow> one : BLOWS.entrySet()) {
            Blow blow = one.getValue();
            float age = mark(now - blow.began + partial) - DRAWN * 0.9F;
            if (age < 0.0F || age > TRAIL || !(mc.level.getEntity(one.getKey()) instanceof AbstractClientPlayer player)) {
                continue;
            }
            boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 at = player.getEyePosition(partial).add(0.0D, own ? -0.62D : -0.40D, 0.0D).subtract(eye);
            int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(-player.getViewYRot(partial)));
            pose.mulPose(Axis.XP.rotationDegrees(player.getViewXRot(partial)));
            if (blow.step == THRUST) {
                thrust(buffers, pose, age, own, side);
                continue;
            }
            // the plane of the cut: from the upper right down, back across and a little up, straight down
            pose.mulPose(Axis.ZP.rotationDegrees(side * (blow.step == 0 ? -34.0F : blow.step == 1 ? -9.0F : -78.0F)));
            // (seen along its edge a crescent is but a line: its bearer has it tilted toward the eyes, and hollow like a dish)
            pose.mulPose(Axis.XP.rotationDegrees(own ? 4.0F : 0.0F));
            float radius = (own ? 1.95F : 2.1F) * (blow.step == 2 ? 1.1F : 1.0F);
            int way = blow.step == 1 ? -side : side;
            crescent(buffers.getBuffer(RenderType.eyes(SLASH)), pose.last(), age, way, radius, (blow.step == 2 ? 1.35F : 1.15F) * (own ? 0.72F : 1.0F), own ? 0.30F : 0.10F, 0.0F, own ? 0.75F : 1.0F);
            crescent(buffers.getBuffer(RenderType.eyes(SLASH)), pose.last(), age - 0.8F, way, radius * 0.80F, 0.62F, own ? 0.16F : 0.04F, own ? -0.10F : 0.16F, own ? 0.30F : 0.55F);
            sparks(buffers.getBuffer(RenderType.lightning()), pose.last().pose(), age, way, radius, blow.step);
        }
        for (Map.Entry<Integer, Cut> one : CUTS.entrySet()) {
            if (mc.level.getEntity(one.getKey()) instanceof LivingEntity hurt) {
                Vec3 at = hurt.getPosition(partial).add(0.0D, hurt.getBbHeight() * 0.55D, 0.0D);
                Vec3 to = eye.subtract(at).normalize().scale(hurt.getBbWidth() * 0.55D + 0.05D);
                PoseStack pose = new PoseStack();
                pose.translate(at.x + to.x - eye.x, at.y + to.y - eye.y, at.z + to.z - eye.z);
                pose.mulPose(event.getCamera().rotation());
                float age = held >= 0.0F ? Math.max(0.0F, held - 2.0F) : now - one.getValue().began + partial;
                float size = Mth.clamp(hurt.getBbWidth() + 0.5F, 0.9F, 2.6F);
                float k = Mth.clamp(age / 5.0F, 0.0F, 1.0F);
                if (k < 1.0F) { // the flash where it lands
                    float r = size * (0.45F + 0.55F * (1.0F - (1.0F - k) * (1.0F - k)));
                    PoseStack.Pose p = pose.last();
                    VertexConsumer out = buffers.getBuffer(RenderType.eyes(BURST));
                    float a = one.getKey() * 1.7F + one.getValue().step;
                    quad(out, p, (1.0F - k) * 0.95F, r * Mth.cos(a), r * Mth.sin(a));
                }
                cut(buffers.getBuffer(RenderType.lightning()), pose.last().pose(), one.getValue(), age, size);
            }
        }
        buffers.endBatch(RenderType.eyes(SLASH));
        buffers.endBatch(RenderType.eyes(LANCE));
        buffers.endBatch(RenderType.eyes(BURST));
        buffers.endBatch(RenderType.lightning());
    }

    /** A square that faces the eyes, turned: {@code (c, s)} is half its diagonal. */
    private static void quad(VertexConsumer out, PoseStack.Pose p, float bright, float c, float s) {
        for (int f = 0; f < 2; f++) {
            for (int i = 0; i < 4; i++) {
                int k = f == 0 ? i : 3 - i;
                float x = k == 0 ? c : k == 1 ? -s : k == 2 ? -c : s;
                float y = k == 0 ? s : k == 1 ? c : k == 2 ? -s : -c;
                lit(out, p, x, y, 0.0F, k == 0 || k == 3 ? 1.0F : 0.0F, k < 2 ? 0.0F : 1.0F, bright);
            }
        }
    }

    /** (Light is added to what is behind: fainter is darker.) */
    private static void lit(VertexConsumer out, PoseStack.Pose p, float x, float y, float z, float u, float v, float bright) {
        int c = Math.round(255.0F * Mth.clamp(bright, 0.0F, 1.0F));
        out.addVertex(p, x, y, z).setColor(c, c, c, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0.0F, 1.0F, 0.0F);
    }

    /**
     * From one side across to the other: its head runs ahead and slows, its tail follows, and as it fades it tears (the four states of its
     * texture). {@code broad}: from its rim inward; {@code dish}: how far its inner edge hangs; {@code lift}: off the plane of the cut.
     */
    private static void crescent(VertexConsumer out, PoseStack.Pose p, float age, int side, float radius, float broad, float dish, float lift, float strong) {
        float k = Mth.clamp(age / TRAIL, 0.0F, 1.0F);
        if (age <= 0.0F || k >= 1.0F) {
            return;
        }
        float head = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, k * 2.4F), 3.0F);
        float tail = Mth.clamp((k - 0.16F) / 0.84F, 0.0F, 1.0F);
        tail = tail * tail * 0.8F;
        float bright = strong * (k < 0.35F ? 1.0F : 1.0F - (k - 0.35F) / 0.65F * 0.8F);
        radius += 0.26F * (1.0F - (1.0F - k) * (1.0F - k)); // (it goes on outward a little)
        int state = Math.min(3, (int) (k * 4.6F));
        float v0 = state / 4.0F + 0.003F, v1 = (state + 1) / 4.0F - 0.003F;
        int parts = 24;
        for (int i = 0; i < parts; i++) {
            float s0 = i / (float) parts, s1 = (i + 1) / (float) parts;
            float a0 = side * Mth.lerp(Mth.lerp(s0, tail, head), -1.45F, 1.35F), a1 = side * Mth.lerp(Mth.lerp(s1, tail, head), -1.45F, 1.35F);
            float in = radius - broad;
            float[][] q = {{a0, radius, lift, s0, v1}, {a1, radius, lift, s1, v1}, {a1, in, lift - dish, s1, v0}, {a0, in, lift - dish, s0, v0}};
            for (int f = 0; f < 2; f++) {
                for (int c = 0; c < 4; c++) {
                    float[] one = q[f == 0 ? c : 3 - c];
                    lit(out, p, Mth.sin(one[0]) * one[1], one[2], Mth.cos(one[0]) * one[1], one[3], one[4], bright);
                }
            }
        }
    }

    /** The last blow: a lance of light straight out, and two rings it drives through. */
    private static void thrust(MultiBufferSource.BufferSource buffers, PoseStack pose, float age, boolean own, int side) {
        float k = Mth.clamp(age / (TRAIL * 0.85F), 0.0F, 1.0F);
        float out = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, k * 2.6F), 3.0F);
        float bright = k < 0.3F ? 1.0F : 1.0F - (k - 0.3F) / 0.7F;
        float from = Mth.lerp(k * k, 0.5F, 2.2F), to = 0.8F + 3.6F * out;
        float wide = (own ? 0.34F : 0.42F) * (1.0F - k * 0.55F);
        pose.pushPose();
        pose.translate(own ? -side * 0.22F : 0.0F, own ? 0.14F : 0.0F, 0.0F);
        VertexConsumer lance = buffers.getBuffer(RenderType.eyes(LANCE));
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 60.0F + 15.0F + age * 9.0F));
            PoseStack.Pose p = pose.last();
            for (int f = 0; f < 2; f++) {
                for (int c = 0; c < 4; c++) {
                    int n = f == 0 ? c : 3 - c;
                    lit(lance, p, n == 0 || n == 3 ? -wide : wide, 0.0F, n < 2 ? from : to, n < 2 ? 0.0F : 1.0F, n == 0 || n == 3 ? 0.0F : 1.0F, bright * 0.8F);
                }
            }
            pose.popPose();
        }
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        for (int ring = 0; ring < 2; ring++) {
            float t = Mth.clamp((k - 0.10F - 0.14F * ring) / 0.6F, 0.0F, 1.0F);
            if (t <= 0.0F || t >= 1.0F) {
                continue;
            }
            float r = (0.16F + 0.62F * (1.0F - (1.0F - t) * (1.0F - t))) * (ring == 0 ? 1.0F : 0.66F), w = 0.10F * (1.0F - t), z = 1.9F + 0.9F * ring;
            for (int i = 0; i < 24; i++) {
                float a0 = Mth.TWO_PI * i / 24.0F, a1 = Mth.TWO_PI * (i + 1) / 24.0F;
                float b = (1.0F - t) * (0.65F + 0.35F * Mth.sin(i * 1.9F));
                for (int f = 0; f < 2; f++) {
                    float p0 = f == 0 ? a0 : a1, p1 = f == 0 ? a1 : a0;
                    color(light, m, Mth.cos(p0) * r, Mth.sin(p0) * r, z, 1.0F, 0.4F, b);
                    color(light, m, Mth.cos(p1) * r, Mth.sin(p1) * r, z, 1.0F, 0.4F, b);
                    color(light, m, Mth.cos(p1) * (r - w), Mth.sin(p1) * (r - w), z, 0.0F, 0.0F, b * 0.3F);
                    color(light, m, Mth.cos(p0) * (r - w), Mth.sin(p0) * (r - w), z, 0.0F, 0.0F, b * 0.3F);
                }
            }
        }
        pose.popPose();
    }

    /** Splinters of light flung off outward, long the way they fly. */
    private static void sparks(VertexConsumer out, Matrix4f m, float age, int side, float radius, int seed) {
        float k = Mth.clamp(age / TRAIL, 0.0F, 1.0F);
        for (int i = 0; i < 22; i++) {
            float at = Mth.frac(i * 0.618F + seed * 0.37F);
            float born = at * 0.36F;
            float t = (k - born) / 0.64F;
            if (t <= 0.0F || t >= 1.0F) {
                continue;
            }
            float eased = 1.0F - (1.0F - t) * (1.0F - t);
            float a = side * (Mth.lerp(at, -1.25F, 1.2F) + 0.42F * eased);
            float r = radius + 0.02F + (0.16F + 0.62F * Mth.frac(i * 0.381F)) * eased;
            float y = (Mth.frac(i * 0.767F) - 0.5F) * 0.7F * eased;
            float s = 0.020F * (1.0F - t) * (0.6F + Mth.frac(i * 0.29F)), l = 0.16F * (1.0F - t);
            float c = i % 3 == 0 ? 0.0F : 1.0F;
            // along the way it flies: round with the blade, and outward
            float ax = Mth.cos(a) * side * 0.8F + Mth.sin(a) * 0.5F, az = -Mth.sin(a) * side * 0.8F + Mth.cos(a) * 0.5F;
            float x = Mth.sin(a) * r, z = Mth.cos(a) * r;
            for (int back = 0; back < 2; back++) {
                float f = back == 0 ? 1.0F : -1.0F;
                color(out, m, x - ax * l, y, z - az * l, 0.0F, 0.0F, 0.0F);
                color(out, m, x, y - s * f, z, c, 0.4F, 1.0F - t);
                color(out, m, x + ax * l * 0.3F, y, z + az * l * 0.3F, 1.0F, 1.0F, 1.0F - t);
                color(out, m, x, y + s * f, z, c, 0.4F, 1.0F - t);
            }
        }
    }

    /** A cut that opens on what was struck: a long thin lens of light the way the blade went, a shorter one across it, and a flash. */
    private static void cut(VertexConsumer out, Matrix4f m, Cut cut, float age, float size) {
        float k = Mth.clamp(age / CUT, 0.0F, 1.0F);
        float open = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, k * 3.2F), 3.0F);
        float fade = (1.0F - k) * (1.0F - k);
        // (the camera's frame: x to its right, or so its rotation has it; the blade's slope on the screen)
        float slope = (cut.step == 0 ? 38.0F : cut.step == 1 ? 8.0F : 78.0F) * cut.side * Mth.DEG_TO_RAD;
        float far = cut.step == THRUST ? 0.45F : 1.0F;
        for (int i = 0; i < (cut.step == THRUST ? 3 : 1); i++) {
            float on = slope + i * 1.047F;
            lens(out, m, on, size * (0.75F + 0.5F * open) * far, 0.13F * size * fade * open, 0.0F, 0.0F, fade * 0.8F);
            lens(out, m, on, size * (0.70F + 0.5F * open) * far, 0.055F * size * fade * open, 1.0F, 0.2F, fade);
            lens(out, m, on, size * (0.65F + 0.5F * open) * far, 0.022F * size * fade * open, 1.0F, 1.0F, Math.min(1.0F, fade * 1.6F));
        }
        lens(out, m, slope + 1.35F, size * 0.38F * open, 0.030F * size * fade, 1.0F, 0.5F, fade * 0.8F);
    }

    private static void lens(VertexConsumer out, Matrix4f m, float angle, float half, float thick, float cyan, float hot, float alpha) {
        float cx = Mth.cos(angle), cy = Mth.sin(angle);
        int parts = 8;
        for (int i = 0; i < parts; i++) {
            float t0 = -1.0F + 2.0F * i / parts, t1 = -1.0F + 2.0F * (i + 1) / parts;
            float w0 = thick * (1.0F - t0 * t0), w1 = thick * (1.0F - t1 * t1);
            float x0 = cx * half * t0, y0 = cy * half * t0, x1 = cx * half * t1, y1 = cy * half * t1;
            for (int f = 0; f < 2; f++) {
                float n = f == 0 ? 1.0F : -1.0F;
                color(out, m, x0 + cy * w0 * n, y0 - cx * w0 * n, 0.0F, cyan, hot, alpha);
                color(out, m, x1 + cy * w1 * n, y1 - cx * w1 * n, 0.0F, cyan, hot, alpha);
                color(out, m, x1 - cy * w1 * n, y1 + cx * w1 * n, 0.0F, cyan, hot, alpha);
                color(out, m, x0 - cy * w0 * n, y0 + cx * w0 * n, 0.0F, cyan, hot, alpha);
            }
        }
    }

    /** From violet to cyan, and by {@code hot} to white. */
    private static void color(VertexConsumer out, Matrix4f m, float x, float y, float z, float cyan, float hot, float alpha) {
        out.addVertex(m, x, y, z).setColor(Mth.lerp(hot, Mth.lerp(cyan, 0.62F, 0.34F), 1.0F), Mth.lerp(hot, Mth.lerp(cyan, 0.26F, 0.94F), 1.0F), 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
    }

    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new VesperiteBlade(), SoulBench.SWORD.get());
    }
}
