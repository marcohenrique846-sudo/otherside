package com.marco.otherside.client;

import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.item.VesperiteSwordItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.102.0: how the Vesperite Sword lies in the hand (held across to parry, driven forward into a wall that slows a fall) and the light each
 * swing of it leaves in the air. Since 1.103.0 it has a way of its own: a guard with both hands on the hilt (seen by others) and the blade
 * lying slantwise before the eyes (seen by its bearer), and three blows that follow one another, down from the right, back from the left, and
 * down from overhead, each with its crescent, its sparks, and a cut that opens on what it strikes.
 */
public final class VesperiteBlade implements IClientItemExtensions {

    /** Ticks: to draw back, until the blade is through, until it has settled, until it is in guard again. */
    private static final float DRAWN = 1.3F;
    private static final float THROUGH = 3.9F;
    private static final float SETTLED = 5.6F;
    private static final float OVER = 11.0F;
    /** A blow struck within so many ticks of the last is the next of the three. */
    private static final int CHAIN = 26;
    /** How long the crescent and a cut last. */
    private static final int TRAIL = 9;
    private static final int CUT = 9;

    /** A blow: the tick it began, which of the three, and how the arms and the hand were at that moment. */
    private record Blow(long began, int step, float[] arms, float[] hand) {
    }

    /** A cut on something struck: when, by which blow, and which way it runs. */
    private record Cut(long began, int step, int side) {
    }

    private static final Map<Integer, Blow> BLOWS = new HashMap<>();
    private static final Map<Integer, Integer> LAST = new HashMap<>();
    private static final Map<Integer, Cut> CUTS = new HashMap<>();

    // the arms: sword arm down/up (0 hanging, -90 before one, -180 overhead), the plane it moves in, its turn; the other arm's same; the body's turn
    private static final float[] GUARD = {-52, 0, -26, -58, 0, 40, 12};
    private static final float[][] ARMS_FROM = {{-172, -48, 10, -40, -30, 10, 26}, {-128, 66, -14, -50, -12, 0, -30}, {-196, -6, 0, -196, 6, 0, 6}};
    private static final float[][] ARMS_TO = {{-22, -56, -16, 24, -46, 0, -30}, {-34, 72, 14, 26, -40, 0, 28}, {-34, -4, -8, -34, 6, 10, -8}};
    // the hand before one's eyes: where it is, and how it is turned round each axis
    private static final float[] REST = {0.50F, -0.50F, -0.78F, -14, 16, 42};
    private static final float[][] HAND_FROM = {{0.86F, -0.02F, -0.70F, 6, -10, -46}, {-0.46F, -0.16F, -0.74F, -6, 20, 104}, {0.34F, 0.34F, -0.62F, 58, 0, 8}};
    private static final float[][] HAND_TO = {{-0.34F, -0.52F, -0.86F, -50, 24, 104}, {0.68F, -0.36F, -0.84F, -46, -20, -58}, {0.20F, -0.60F, -0.92F, -88, 4, 14}};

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

    private static float[] hand(Blow blow, float age) {
        return at(blow.hand, HAND_FROM[blow.step], HAND_TO[blow.step], REST, age);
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
    }

    /** Before one's own eyes: at rest slantwise across, swaying after the steps; or the blow. */
    private void held(PoseStack pose, LocalPlayer player, HumanoidArm arm, int side, float partialTick, float equip) {
        Blow blow = arm == player.getMainArm() ? BLOWS.get(player.getId()) : null;
        float age = blow == null ? 100.0F : mark(player.level().getGameTime() - blow.began + partialTick);
        float[] h = blow != null && age < OVER ? hand(blow, age) : REST.clone();
        float free = Mth.clamp((age - SETTLED) / (OVER - SETTLED), 0.0F, 1.0F);
        float time = player.tickCount + partialTick;
        h[1] += free * Mth.sin(time * 0.07F) * 0.008F;
        h[5] += free * Mth.sin(time * 0.07F + 0.8F) * 1.4F;
        // the blade is late for the turns of the head
        float late = Mth.wrapDegrees(player.getViewYRot(partialTick) - Mth.rotLerp(partialTick, player.yBobO, player.yBob));
        h[5] += free * Mth.clamp(late * 0.5F * side, -14.0F, 14.0F);
        // (the game lowers the hand after each blow until the next is ready: here the blow itself is that)
        float down = equip * Mth.clamp((age - OVER) / 5.0F, 0.0F, 1.0F);
        pose.translate(side * h[0], h[1] - 0.6F * down, h[2]);
        pose.mulPose(Axis.ZP.rotationDegrees(side * h[5]));
        pose.mulPose(Axis.YP.rotationDegrees(side * h[4]));
        pose.mulPose(Axis.XP.rotationDegrees(h[3]));
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (entity.isUsingItem() && entity.getUsedItemHand() == hand && VesperiteSwordItem.wallAhead(entity) != null) {
            return HumanoidModel.ArmPose.ITEM; // the arm forward, the blade level: in the wall
        }
        return null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
        HumanoidArm using = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (!player.isUsingItem() || using != arm) {
            this.held(pose, player, arm, side, partialTick, equip);
            return true;
        }
        float t = Mth.clamp((player.getTicksUsingItem() + partialTick) / 3.5F, 0.0F, 1.0F);
        t = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        if (VesperiteSwordItem.wallAhead(player) != null) {
            float speed = (float) Mth.clamp(-player.getDeltaMovement().y, 0.0D, 1.0D);
            float time = player.tickCount + partialTick;
            float shake = 0.004F + 0.02F * speed;
            pose.translate(side * Mth.lerp(t, 0.56F, 0.40F) + Mth.sin(time * 2.9F) * shake, Mth.lerp(t, -0.52F, -0.20F) + Mth.sin(time * 3.7F) * shake + 0.10F * speed, Mth.lerp(t, -0.72F, -0.86F));
            pose.mulPose(Axis.YP.rotationDegrees(side * 6.0F * t));
            pose.mulPose(Axis.XP.rotationDegrees(-74.0F * t + 8.0F * speed));
            return true;
        }
        // up and across, a little past its place, and settled
        float over = Mth.sin(t * Mth.PI) * 6.0F;
        pose.translate(side * Mth.lerp(t, 0.56F, 0.42F), -0.52F + equip * -0.6F + 0.10F * t, -0.72F);
        pose.mulPose(Axis.XP.rotationDegrees(-102.25F * t));
        pose.mulPose(Axis.YP.rotationDegrees(side * 13.365F * t));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (78.05F * t + over)));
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
                int step = before != null && age <= CHAIN ? (before.step + 1) % 3 : 0;
                BLOWS.put(player.getId(), new Blow(now, step, age < OVER ? arms(before, age) : GUARD, age < OVER ? hand(before, age) : REST));
                mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F, step == 2 ? 0.95F : 1.35F + 0.15F * step, false);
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
            Vec3 across = look.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize().scale(blow.step == 0 ? -side : blow.step == 1 ? side : 0.0D);
            Vec3 at = one.getBoundingBox().getCenter().subtract(to.normalize().scale(one.getBbWidth() * 0.5D));
            for (int i = 0; i < 12; i++) {
                double speed = 0.12D + one.getRandom().nextDouble() * 0.32D;
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, across.x * speed + one.getRandom().nextGaussian() * 0.07D,
                        (blow.step == 2 ? -0.18D : 0.02D) + one.getRandom().nextGaussian() * 0.09D, across.z * speed + one.getRandom().nextGaussian() * 0.07D);
            }
        }
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || BLOWS.isEmpty() && CUTS.isEmpty() || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = mc.level.getGameTime();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Vec3 eye = event.getCamera().getPosition();
        for (Map.Entry<Integer, Blow> one : BLOWS.entrySet()) {
            Blow blow = one.getValue();
            float age = mark(now - blow.began + partial) - DRAWN * 0.8F;
            if (age < 0.0F || age > TRAIL || !(mc.level.getEntity(one.getKey()) instanceof AbstractClientPlayer player)) {
                continue;
            }
            boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 at = player.getEyePosition(partial).add(0.0D, own ? -0.24D : -0.40D, 0.0D).subtract(eye);
            int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(-player.getViewYRot(partial)));
            pose.mulPose(Axis.XP.rotationDegrees(player.getViewXRot(partial)));
            // the plane of the cut: from the upper right down, back across and a little up, straight down
            pose.mulPose(Axis.ZP.rotationDegrees(side * (blow.step == 0 ? -34.0F : blow.step == 1 ? -9.0F : -74.0F)));
            // (seen along its edge a crescent is but a line: its bearer has it tilted toward the eyes)
            pose.mulPose(Axis.XP.rotationDegrees(own ? 5.0F : 0.0F));
            float radius = own ? 1.75F : 1.95F;
            crescent(out, pose.last().pose(), age, blow.step == 1 ? -side : side, blow.step == 2 ? radius * 1.12F : radius, (blow.step == 2 ? 1.25F : 1.0F) * (own ? 1.25F : 1.0F), blow.step);
        }
        for (Map.Entry<Integer, Cut> one : CUTS.entrySet()) {
            if (mc.level.getEntity(one.getKey()) instanceof LivingEntity hurt) {
                Vec3 at = hurt.getPosition(partial).add(0.0D, hurt.getBbHeight() * 0.55D, 0.0D);
                Vec3 to = eye.subtract(at).normalize().scale(hurt.getBbWidth() * 0.55D + 0.05D);
                PoseStack pose = new PoseStack();
                pose.translate(at.x + to.x - eye.x, at.y + to.y - eye.y, at.z + to.z - eye.z);
                pose.mulPose(event.getCamera().rotation());
                cut(out, pose.last().pose(), one.getValue(), held >= 0.0F ? Math.max(0.0F, held - 2.0F) : now - one.getValue().began + partial, Mth.clamp(hurt.getBbWidth() + 0.5F, 0.9F, 2.6F));
            }
        }
        buffers.endBatch(RenderType.lightning());
    }

    /**
     * From one side across to the other: its head runs ahead and slows, its tail follows and thins away. A broad violet smear, a cyan edge, a
     * white line of heat at the very rim, a second thinner arc behind it, and sparks that are flung off outward.
     */
    private static void crescent(VertexConsumer out, Matrix4f m, float age, int side, float radius, float broad, int seed) {
        float k = Mth.clamp(age / TRAIL, 0.0F, 1.0F);
        float head = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, k * 2.1F), 3.0F);
        float tail = Mth.clamp((k - 0.10F) / 0.90F, 0.0F, 1.0F);
        tail = tail * tail * (3.0F - 2.0F * tail) * 0.92F;
        float fade = (1.0F - k) * (1.0F - k * 0.6F);
        radius += 0.22F * (1.0F - (1.0F - k) * (1.0F - k)); // (it goes on outward a little)
        int parts = 22;
        for (int layer = 0; layer < 4; layer++) {
            float strong = switch (layer) {
                case 0 -> 0.62F;
                case 1 -> 0.95F;
                case 2 -> 1.0F;
                default -> 0.45F;
            };
            for (int i = 0; i < parts; i++) {
                float s0 = i / (float) parts, s1 = (i + 1) / (float) parts;
                float a0 = side * Mth.lerp(Mth.lerp(s0, tail, head), -1.30F, 1.22F), a1 = side * Mth.lerp(Mth.lerp(s1, tail, head), -1.30F, 1.22F);
                float w0 = width(s0, layer) * broad, w1 = width(s1, layer) * broad;
                float on = radius + (layer == 3 ? -0.62F : 0.012F * layer);
                float b0 = fade * s0 * strong, b1 = fade * s1 * strong;
                float cyan0 = layer == 0 ? 0.0F : layer == 3 ? 0.2F : 1.0F, cyan1 = layer == 0 ? s0 * 0.5F : 1.0F;
                float hot = layer == 2 ? 0.85F : 0.0F;
                vertex(out, m, a0, on - w0, cyan0, hot, b0 * 0.10F);
                vertex(out, m, a1, on - w1, cyan0, hot, b1 * 0.10F);
                vertex(out, m, a1, on, cyan1, hot, b1);
                vertex(out, m, a0, on, cyan1, hot, b0);
                // (and its other side)
                vertex(out, m, a0, on, cyan1, hot, b0);
                vertex(out, m, a1, on, cyan1, hot, b1);
                vertex(out, m, a1, on - w1, cyan0, hot, b1 * 0.10F);
                vertex(out, m, a0, on - w0, cyan0, hot, b0 * 0.10F);
            }
        }
        for (int i = 0; i < 16; i++) {
            float at = Mth.frac(i * 0.618F + seed * 0.37F);
            float born = at * 0.42F;
            float t = (k - born) / 0.58F;
            if (t <= 0.0F || t >= 1.0F) {
                continue;
            }
            float a = side * (Mth.lerp(at, -1.2F, 1.15F) + 0.32F * t);
            float r = radius + 0.05F + (0.18F + 0.45F * Mth.frac(i * 0.381F)) * t;
            float y = (Mth.frac(i * 0.767F) - 0.5F) * 0.5F * t;
            float s = 0.030F * (1.0F - t) * (0.6F + Mth.frac(i * 0.29F));
            float x = Mth.sin(a) * r, z = Mth.cos(a) * r;
            float c = i % 3 == 0 ? 0.0F : 1.0F;
            for (int turn = 0; turn < 2; turn++) {
                float dx = turn == 0 ? s : 0.0F, dz = turn == 0 ? 0.0F : s;
                for (int back = 0; back < 2; back++) {
                    float f = back == 0 ? 1.0F : -1.0F;
                    color(out, m, x - dx * f, y - s, z - dz * f, c, 0.3F, 1.0F - t);
                    color(out, m, x + dx * f, y - s, z + dz * f, c, 0.3F, 1.0F - t);
                    color(out, m, x + dx * f, y + s, z + dz * f, c, 0.3F, 1.0F - t);
                    color(out, m, x - dx * f, y + s, z - dz * f, c, 0.3F, 1.0F - t);
                }
            }
        }
    }

    private static float width(float s, int layer) {
        float w = layer == 0 ? 0.62F : layer == 1 ? 0.17F : layer == 2 ? 0.045F : 0.10F;
        return w * Mth.sin(Mth.clamp(s, 0.0F, 1.0F) * Mth.PI * 0.86F + 0.1F);
    }

    /** A cut that opens on what was struck: a long thin lens of light the way the blade went, a shorter one across it, and a flash. */
    private static void cut(VertexConsumer out, Matrix4f m, Cut cut, float age, float size) {
        float k = Mth.clamp(age / CUT, 0.0F, 1.0F);
        float open = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, k * 3.2F), 3.0F);
        float fade = (1.0F - k) * (1.0F - k);
        // (the camera's frame: x to its right, or so its rotation has it; the blade's slope on the screen)
        float slope = (cut.step == 0 ? 38.0F : cut.step == 1 ? 8.0F : 78.0F) * cut.side * Mth.DEG_TO_RAD;
        lens(out, m, slope, size * (0.75F + 0.5F * open), 0.13F * size * fade * open, 0.0F, 0.0F, fade * 0.8F);
        lens(out, m, slope, size * (0.70F + 0.5F * open), 0.055F * size * fade * open, 1.0F, 0.2F, fade);
        lens(out, m, slope, size * (0.65F + 0.5F * open), 0.022F * size * fade * open, 1.0F, 1.0F, Math.min(1.0F, fade * 1.6F));
        lens(out, m, slope + 1.35F, size * 0.38F * open, 0.030F * size * fade, 1.0F, 0.5F, fade * 0.8F);
        if (k < 0.45F) {
            float f = 1.0F - k / 0.45F;
            for (int i = 0; i < 4; i++) {
                lens(out, m, slope + 0.5F + i * 0.785F, size * (0.24F + 0.2F * open), 0.03F * size * f, 0.3F, 0.7F, f * 0.8F);
            }
        }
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

    private static void vertex(VertexConsumer out, Matrix4f m, float angle, float radius, float cyan, float hot, float alpha) {
        // (the frame looks along +z: the player's own way)
        color(out, m, Mth.sin(angle) * radius, 0.0F, Mth.cos(angle) * radius, cyan, hot, alpha);
    }

    /** From violet to cyan, and by {@code hot} to white. */
    private static void color(VertexConsumer out, Matrix4f m, float x, float y, float z, float cyan, float hot, float alpha) {
        out.addVertex(m, x, y, z).setColor(Mth.lerp(hot, Mth.lerp(cyan, 0.62F, 0.34F), 1.0F), Mth.lerp(hot, Mth.lerp(cyan, 0.26F, 0.94F), 1.0F), 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
    }

    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new VesperiteBlade(), SoulBench.SWORD.get());
    }
}
