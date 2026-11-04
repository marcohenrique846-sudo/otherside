package com.marco.otherside.client.combat;

import com.marco.otherside.combat.CombatPayloads;
import com.marco.otherside.combat.CombatWeaponItem;
import com.marco.otherside.combat.Move;
import com.marco.otherside.combat.Style;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The combat mode as everyone sees it: the blows posed on the body of whoever strikes them (players and armed monsters,
 * told by the server: {@link CombatPayloads.Moved}). A blow winds up, sweeps fast through its strike and comes back:
 * the arm and the blade follow the slash's arc (the body twisting with it), a thrust drives the weapon forward, a smash
 * comes down from overhead with both hands, a spin turns the whole body around, a roll tumbles it along the ground.
 * Players in the combat mode stand on guard, the weapon raised. Seen from one's own eyes, the hand sweeps the same way.
 * <p>
 * The poses are given as directions: where the arm points and where the blade (the held item) points, in the body's
 * own frame (right, up, forward), turned into the arm's rotations ({@link #aim}).
 */
public final class CombatAnimator {

    /** A blow under way: the striker's age (ticks) when it began, how fast it goes, a dodge's direction. */
    record Active(Move move, int start, float speed, float angle, float pinned) {
        Active(Move move, int start, float speed, float angle) {
            this(move, start, speed, angle, -1.0F);
        }

        float time(Entity entity, float partialTick) {
            return this.pinned >= 0.0F ? this.pinned : (entity.tickCount + partialTick - this.start) * this.speed;
        }
    }

    /** Development aid (the combat demo): holds {@code entity} still at {@code time} ticks into {@code move}. */
    public static void pin(Entity entity, Move move, float time, float angle) {
        ACTIVE.put(entity.getId(), new Active(move, entity.tickCount, 0.0F, angle, time));
    }

    /** Development aid: the combat stance for {@code entity} on or off. */
    public static void stance(Entity entity, boolean on) {
        onStance(new CombatPayloads.Stance(entity.getId(), on));
    }

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();
    /** Players in the combat mode (on guard). */
    private static final Set<Integer> STANCE = new HashSet<>();
    /** Whether each body being drawn got a turn of ours on its pose stack (taken off after). */
    private static final Deque<Boolean> PUSHED = new ArrayDeque<>();

    private static final Vec3 RIGHT = new Vec3(1.0D, 0.0D, 0.0D);
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final Vec3 FORWARD = new Vec3(0.0D, 0.0D, 1.0D);

    private CombatAnimator() {
    }

    static void onMoved(CombatPayloads.Moved moved) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level != null ? mc.level.getEntity(moved.entity()) : null;
        if (entity != null) {
            ACTIVE.put(entity.getId(), new Active(Move.byIndex(moved.move()), entity.tickCount, moved.speed(), moved.angle()));
        }
    }

    static void onStance(CombatPayloads.Stance stance) {
        if (stance.on()) {
            STANCE.add(stance.entity());
        } else {
            STANCE.remove(stance.entity());
        }
    }

    /** The blow {@code entity} is striking now, if any. */
    @Nullable
    static Active active(Entity entity) {
        Active a = ACTIVE.get(entity.getId());
        return a != null && a.time(entity, 0.0F) < a.move.duration ? a : null;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE.clear();
            STANCE.clear();
            return;
        }
        ACTIVE.entrySet().removeIf(e -> {
            Entity entity = mc.level.getEntity(e.getKey());
            return entity == null || e.getValue().pinned < 0.0F && e.getValue().time(entity, 0.0F) >= e.getValue().move.duration + 1;
        });
        STANCE.removeIf(id -> !(mc.level.getEntity(id) instanceof LivingEntity));
    }

    // ---------------------------------------------------------------------
    // Timing
    // ---------------------------------------------------------------------

    private static float smooth(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    /** When the swing begins (the wind-up before it) and ends, in the move's ticks. */
    private static float swingStart(Move move) {
        return Math.max(1.0F, move.firstHit() - 2.0F);
    }

    private static float swingEnd(Move move) {
        return move.firstHit() + 1.0F;
    }

    /** How far the swing has gone: 0 wound up, 1 struck through. */
    private static float swing(Move move, float t) {
        float a = swingStart(move);
        float b = swingEnd(move);
        if (t <= a) {
            return 0.0F;
        }
        if (t >= b) {
            return 1.0F;
        }
        float x = (t - a) / (b - a);
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }

    /** How much of the move's pose shows over the body's own: it comes in fast and lets go at the end. */
    private static float weight(Move move, float t) {
        float in = smooth(t / Math.min(3.0F, swingStart(move)));
        float hold = swingEnd(move) + (move.duration - swingEnd(move)) * 0.35F;
        float out = 1.0F - smooth((t - hold) / Math.max(1.0F, move.duration - hold));
        return Math.min(in, out);
    }

    // ---------------------------------------------------------------------
    // Third person
    // ---------------------------------------------------------------------

    /** Poses {@code model} for {@code entity}'s blow or guard, after the model's own animation (a mixin calls it). */
    public static void pose(HumanoidModel<?> model, LivingEntity entity, float partialTick) {
        if (ACTIVE.isEmpty() && STANCE.isEmpty()) {
            return;
        }
        Active active = ACTIVE.get(entity.getId());
        boolean posed = false;
        if (active != null) {
            float t = active.time(entity, partialTick);
            if (t >= 0.0F && t < active.move.duration) {
                poseMove(model, entity, active, t);
                posed = true;
            }
        }
        if (!posed && STANCE.contains(entity.getId()) && !entity.isUsingItem() && !entity.isSwimming() && !entity.isFallFlying()) {
            poseStance(model, entity, 0.75F);
            posed = true;
        }
        if (posed && model instanceof PlayerModel<?> player) {
            player.leftSleeve.copyFrom(player.leftArm);
            player.rightSleeve.copyFrom(player.rightArm);
            player.leftPants.copyFrom(player.leftLeg);
            player.rightPants.copyFrom(player.rightLeg);
            player.jacket.copyFrom(player.body);
        }
    }

    /** The guard stance: the weapon held up before the body (both hands on the big ones), fists raised without one. */
    private static void poseStance(HumanoidModel<?> model, LivingEntity entity, float k) {
        Style style = Style.of(entity.getMainHandItem());
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = right ? model.rightArm : model.leftArm;
        ModelPart off = right ? model.leftArm : model.rightArm;
        float side = right ? 1.0F : -1.0F;
        if (style == Style.FISTS) {
            aim(main, dir(0.15F * side, -0.45F, 0.75F), dir(0, 1, 0), k);
            aim(off, dir(-0.1F * side, -0.35F, 0.8F), dir(0, 1, 0), k);
            return;
        }
        Vec3 blade = dir(-0.25F * side, 0.75F, 0.6F);
        Vec3 arm = dir(0.1F * side, -0.7F, 0.6F);
        aim(main, arm, blade, k);
        if (twoHanded(entity.getMainHandItem(), style)) {
            aim(off, toward(side, arm, -1.0F), blade, k);
        } else if (style == Style.DAGGERS) {
            aim(off, dir(-0.1F * side, -0.6F, 0.65F), dir(0.2F * side, 0.7F, 0.6F), k);
        }
    }

    private static boolean twoHanded(ItemStack stack, Style style) {
        return stack.getItem() instanceof CombatWeaponItem && (style == Style.LONGSWORD || style == Style.GREATSWORD || style == Style.SPEAR);
    }

    private static void poseMove(HumanoidModel<?> model, LivingEntity entity, Active active, float t) {
        Move move = active.move;
        float k = weight(move, t);
        float s = swing(move, t);
        boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
        boolean useRight = rightHanded != move.offHand;
        ModelPart arm = useRight ? model.rightArm : model.leftArm;
        ModelPart other = useRight ? model.leftArm : model.rightArm;
        float side = useRight ? 1.0F : -1.0F;
        switch (move.anim) {
            case SLASH, SMASH -> {
                boolean smash = move.anim == Move.Anim.SMASH;
                float a = move.angle * Mth.DEG_TO_RAD;
                // where the slash comes from (seen from behind), mirrored for the other hand
                Vec3 from = RIGHT.scale(Mth.cos(a) * side).add(UP.scale(Mth.sin(a)));
                float theta = Mth.lerp(s, smash ? 150.0F : 110.0F, smash ? -70.0F : -100.0F) * Mth.DEG_TO_RAD;
                Vec3 blade = FORWARD.scale(Mth.cos(theta)).add(from.scale(Mth.sin(theta))).normalize();
                Vec3 armDir = blade.scale(0.75D).add(UP.scale(-0.35D)).add(FORWARD.scale(0.35D)).add(RIGHT.scale(0.2D * side)).normalize();
                aim(arm, armDir, blade, k);
                float twist = (float) Math.atan2(blade.x, Math.max(0.2D, blade.z)) * 0.4F;
                twist(model, twist * k);
                if (move.twoHanded || smash) {
                    aim(other, toward(side, armDir, -1.0F), blade, k);
                }
                if (smash) {
                    model.body.xRot += 0.45F * s * k;
                    model.head.xRot += 0.2F * s * k;
                }
                lunge(model, k * (0.3F + 0.7F * s));
            }
            case THRUST -> {
                float ext = s;
                Vec3 armDir = UP.scale(-0.8D + 0.3D * ext).add(FORWARD.scale(-0.55D + 1.35D * ext)).add(RIGHT.scale(0.15D * side)).normalize();
                Vec3 blade = FORWARD.add(UP.scale(0.05D));
                twist(model, -0.25F * side * ext * k);
                aim(arm, armDir, blade, k);
                arm.z -= 3.5F * ext * k;
                if (move.twoHanded) {
                    aim(other, UP.scale(-0.75D).add(FORWARD.scale(0.6D * ext)).add(RIGHT.scale(0.35D * side)).normalize(), blade, k);
                    other.z -= 1.5F * ext * k;
                }
                model.body.xRot += 0.2F * ext * k;
                lunge(model, k * (0.4F + 0.6F * ext));
            }
            case SPIN -> {
                Vec3 armDir = RIGHT.scale(0.85D * side).add(UP.scale(-0.2D)).add(FORWARD.scale(0.3D)).normalize();
                Vec3 blade = FORWARD.add(RIGHT.scale(0.4D * side)).normalize();
                aim(arm, armDir, blade, k);
                if (move.twoHanded) {
                    aim(other, toward(side, armDir, -1.0F), blade, k);
                } else {
                    aim(other, RIGHT.scale(-0.8D * side).add(UP.scale(-0.4D)).normalize(), FORWARD, k * 0.7F);
                }
                lunge(model, k * 0.6F);
            }
            case PUNCH -> {
                Vec3 armDir = UP.scale(-0.35D + 0.3D * s).add(FORWARD.scale(-0.5D + 1.5D * s)).add(RIGHT.scale(0.25D * side * (1.0F - s))).normalize();
                twist(model, -0.35F * side * s * k);
                aim(arm, armDir, UP, k);
                arm.z -= 2.5F * s * k;
                aim(other, dir(-0.1F * side, -0.4F, 0.8F), UP, k * 0.8F);
                lunge(model, k * 0.5F);
            }
            case UPPERCUT -> {
                float theta = Mth.lerp(s, -40.0F, 150.0F) * Mth.DEG_TO_RAD;
                Vec3 armDir = UP.scale(-Mth.cos(theta)).add(FORWARD.scale(Math.max(0.3F, Mth.sin(theta)))).normalize();
                aim(arm, armDir, FORWARD, k);
                model.body.xRot += (0.25F - 0.45F * s) * k;
                lunge(model, k * 0.7F);
            }
            case FLURRY -> {
                // the hands stab in turn, two ticks each
                float phase = t / 2.0F;
                int beat = Mth.floor(phase);
                float ext = Mth.sin((phase - beat) * Mth.PI);
                ModelPart stabbing = beat % 2 == 0 ? arm : other;
                ModelPart resting = beat % 2 == 0 ? other : arm;
                float sideNow = beat % 2 == 0 ? side : -side;
                twist(model, 0.2F * sideNow * ext * k);
                aim(stabbing, UP.scale(-0.6D + 0.4D * ext).add(FORWARD.scale(-0.2D + 1.2D * ext)).add(RIGHT.scale(0.2D * sideNow)).normalize(), FORWARD, k);
                stabbing.z -= 3.0F * ext * k;
                aim(resting, dir(-0.15F * sideNow, -0.7F, 0.4F), dir(0, 0.6F, 0.8F), k);
                lunge(model, k * 0.6F);
            }
            case ROLL -> {
                // tucked in while the body tumbles (the turn itself in onRenderPre)
                float tuck = smooth(t / 2.0F) * (1.0F - smooth((t - move.duration + 3.0F) / 3.0F));
                aim(model.rightArm, dir(-0.2F, -0.3F, 0.9F), FORWARD, tuck);
                aim(model.leftArm, dir(0.2F, -0.3F, 0.9F), FORWARD, tuck);
                model.rightLeg.xRot = Mth.lerp(tuck, model.rightLeg.xRot, -1.4F);
                model.leftLeg.xRot = Mth.lerp(tuck, model.leftLeg.xRot, -1.2F);
                model.head.xRot = Mth.lerp(tuck, model.head.xRot, 0.6F);
            }
            case STEP -> {
                float lean = Mth.sin(Mth.clamp(t / move.duration, 0.0F, 1.0F) * Mth.PI);
                aim(model.rightArm, dir(0.3F, -0.8F, 0.3F), FORWARD, lean * 0.6F);
                aim(model.leftArm, dir(-0.3F, -0.8F, 0.3F), FORWARD, lean * 0.6F);
            }
        }
    }

    /** The other hand's arm reaching for the first's hand (two hands on one grip). */
    private static Vec3 toward(float side, Vec3 armDir, float otherSide) {
        Vec3 shoulder = RIGHT.scale(5.0D * side);
        Vec3 hand = shoulder.add(armDir.scale(10.0D));
        Vec3 otherShoulder = RIGHT.scale(5.0D * side * otherSide);
        return hand.subtract(otherShoulder).normalize();
    }

    /** A direction in the body's frame (right, up, forward). */
    private static Vec3 dir(float right, float up, float forward) {
        return new Vec3(right, up, forward).normalize();
    }

    /** The body turned by {@code yaw} (toward the right when positive), the shoulders going with it. */
    private static void twist(HumanoidModel<?> model, float yaw) {
        model.body.yRot += yaw;
        float b = model.body.yRot;
        model.rightArm.x = -Mth.cos(b) * 5.0F;
        model.rightArm.z = Mth.sin(b) * 5.0F;
        model.leftArm.x = Mth.cos(b) * 5.0F;
        model.leftArm.z = -Mth.sin(b) * 5.0F;
    }

    /** The legs set apart in a lunge (front foot forward). */
    private static void lunge(HumanoidModel<?> model, float k) {
        if (model.riding) {
            return;
        }
        model.rightLeg.xRot = Mth.lerp(k, model.rightLeg.xRot, -0.45F);
        model.leftLeg.xRot = Mth.lerp(k, model.leftLeg.xRot, 0.35F);
        model.rightLeg.zRot = Mth.lerp(k, model.rightLeg.zRot, 0.08F);
        model.leftLeg.zRot = Mth.lerp(k, model.leftLeg.zRot, -0.08F);
    }

    /**
     * Turns {@code arm} (blending by {@code k}) so that it points along {@code armDir} with the held item pointing along
     * {@code bladeDir}, both in the body's frame (right, up, forward). The model's own frame is that one turned inside
     * out (x left, y down, z back), which leaves rotations as they are: the arm's +y goes along the arm, its -z is where
     * the item points.
     */
    static void aim(ModelPart arm, Vec3 armDir, Vec3 bladeDir, float k) {
        if (k <= 0.0F) {
            return;
        }
        Vec3 y = armDir.normalize().scale(-1.0D);
        Vec3 w = bladeDir.scale(-1.0D);
        // the blade at a right angle to the arm
        Vec3 z = w.subtract(y.scale(w.dot(y))).scale(-1.0D);
        if (z.lengthSqr() < 1.0E-6D) {
            z = new Vec3(0.0D, 0.0D, 1.0D).subtract(y.scale(y.z));
        }
        z = z.normalize();
        Vec3 x = y.cross(z);
        // R = Rz(c) Ry(b) Rx(a), columns x, y, z
        double r00 = x.x, r10 = x.y, r20 = x.z;
        double r21 = y.z, r22 = z.z;
        float b = (float) Math.asin(Mth.clamp(-r20, -1.0D, 1.0D));
        float a = (float) Math.atan2(r21, r22);
        float c = (float) Math.atan2(r10, r00);
        arm.xRot = lerpAngle(k, arm.xRot, a);
        arm.yRot = lerpAngle(k, arm.yRot, b);
        arm.zRot = lerpAngle(k, arm.zRot, c);
    }

    private static float lerpAngle(float k, float from, float to) {
        return from + k * Mth.wrapDegrees((to - from) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    // ---------------------------------------------------------------------
    // The whole body turning: spins, rolls, steps
    // ---------------------------------------------------------------------

    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Active active = ACTIVE.isEmpty() ? null : ACTIVE.get(entity.getId());
        float t = active != null ? active.time(entity, event.getPartialTick()) : -1.0F;
        if (active == null || t < 0.0F || t >= active.move.duration) {
            PUSHED.push(false);
            return;
        }
        Move move = active.move;
        PoseStack pose = event.getPoseStack();
        float h = entity.getBbHeight();
        switch (move.anim) {
            case SPIN -> {
                pose.pushPose();
                float turn = smooth((t - swingStart(move) + 2.0F) / (move.duration - swingStart(move)));
                if (move.hits.length > 1) {
                    turn = smooth(t / move.duration) * 2.0F; // the whirlwind: two turns
                }
                pose.mulPose(Axis.YP.rotationDegrees(-360.0F * turn));
                PUSHED.push(true);
            }
            case ROLL -> {
                pose.pushPose();
                float p = smooth(t / move.duration);
                double rad = active.angle * Mth.DEG_TO_RAD;
                float dx = (float) -Math.sin(rad);
                float dz = (float) Math.cos(rad);
                pose.translate(0.0F, h * 0.45F - Mth.sin(p * Mth.PI) * h * 0.2F, 0.0F);
                pose.mulPose(Axis.of(new org.joml.Vector3f(dz, 0.0F, -dx)).rotationDegrees(360.0F * p));
                pose.translate(0.0F, -h * 0.45F, 0.0F);
                PUSHED.push(true);
            }
            case STEP -> {
                pose.pushPose();
                float lean = Mth.sin(Mth.clamp(t / move.duration, 0.0F, 1.0F) * Mth.PI) * 14.0F;
                double rad = active.angle * Mth.DEG_TO_RAD;
                float dx = (float) -Math.sin(rad);
                float dz = (float) Math.cos(rad);
                pose.mulPose(Axis.of(new org.joml.Vector3f(dz, 0.0F, -dx)).rotationDegrees(lean));
                PUSHED.push(true);
            }
            default -> PUSHED.push(false);
        }
    }

    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        if (!PUSHED.isEmpty() && PUSHED.pop()) {
            event.getPoseStack().popPose();
        }
    }

    // ---------------------------------------------------------------------
    // First person
    // ---------------------------------------------------------------------

    /** Seen from one's own eyes: the hand winds up and sweeps through the blow (the other hand, for its blows). */
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        Active active = ACTIVE.get(player.getId());
        if (active == null) {
            return;
        }
        Move move = active.move;
        float t = active.time(player, event.getPartialTick());
        if (t < 0.0F || t >= move.duration || move.dodge()) {
            return;
        }
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        boolean striking = main != move.offHand || move.twoHanded || move.anim == Move.Anim.FLURRY;
        if (!striking) {
            return;
        }
        float k = weight(move, t);
        float s = swing(move, t);
        boolean rightHand = (player.getMainArm() == HumanoidArm.RIGHT) == main;
        float side = rightHand ? 1.0F : -1.0F;
        PoseStack pose = event.getPoseStack();
        switch (move.anim) {
            case SLASH, SMASH, SPIN -> {
                float a = (move.anim == Move.Anim.SPIN ? 0.0F : move.angle) * Mth.DEG_TO_RAD;
                float fromX = Mth.cos(a) * side;
                float fromY = Mth.sin(a);
                // the hand sweeps across the view, the blade tilting the way it goes (it never leaves the screen)
                float sweep = Mth.lerp(s, 1.0F, -1.0F);
                float across = fromX * side;
                pose.translate((fromX * sweep * 0.32F - 0.12F * side) * k, (fromY * sweep * 0.22F + 0.06F) * k, -0.12F * k);
                pose.mulPose(Axis.ZP.rotationDegrees(-fromX * sweep * 55.0F * k));
                pose.mulPose(Axis.XP.rotationDegrees((fromY * sweep * 40.0F - 12.0F) * k));
                pose.mulPose(Axis.YP.rotationDegrees(across * 12.0F * k));
            }
            case THRUST, PUNCH -> {
                float ext = s;
                pose.translate(0.0F, 0.05F * k, (0.12F - 0.5F * ext) * k);
                pose.mulPose(Axis.XP.rotationDegrees(-25.0F * ext * k));
            }
            case UPPERCUT -> {
                pose.translate(0.0F, (-0.25F + 0.55F * s) * k, -0.2F * s * k);
                pose.mulPose(Axis.XP.rotationDegrees(-40.0F * s * k));
            }
            case FLURRY -> {
                float phase = t / 2.0F;
                int beat = Mth.floor(phase);
                boolean mine = (beat % 2 == 0) == main;
                float ext = mine ? Mth.sin((phase - beat) * Mth.PI) : 0.0F;
                pose.translate(0.0F, 0.0F, -0.45F * ext * k);
            }
            default -> {
            }
        }
    }

    /** Whether the local player is striking a blow now (their steps slowed while they do). */
    static boolean localBusy() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        Active a = active(mc.player);
        return a != null && !a.move.dodge();
    }
}
