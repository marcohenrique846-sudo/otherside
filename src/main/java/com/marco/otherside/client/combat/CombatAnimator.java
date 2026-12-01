package com.marco.otherside.client.combat;

import com.marco.otherside.combat.CombatClips;
import com.marco.otherside.combat.CombatPayloads;
import com.marco.otherside.combat.CombatPose;
import com.marco.otherside.combat.CombatWeaponItem;
import com.marco.otherside.combat.Move;
import com.marco.otherside.combat.Style;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The combat mode as everyone sees it, in the manner of Epic Fight: the blows posed on the whole body of whoever strikes
 * them (players and armed monsters, told by the server: {@link CombatPayloads.Moved}). Since 1.78.0 every blow is a set of
 * keyframes with smooth curves between them ({@link CombatClips}): it gathers itself, coils up, drives through its strike,
 * carries on past it and comes back into the guard, the legs, the torso and the whole body with it; a blow struck while the
 * one before is still going starts from wherever that one had got to.
 * The blade leaves a trail of light along its path. A blow that lands freezes both bodies for an instant (the hit-stop,
 * {@link CombatFx}). Players in the combat mode stand on guard, each weapon its own way (the greatsword over the
 * shoulder, the spear low and forward, the daggers close to the chest), breathing; holding the use button raises the
 * blade across the body.
 * <p>
 * Seen from one's own eyes the arms are the body's own (as Epic Fight does): the same posed arms, holding the same items,
 * drawn from the camera, so the first person shows exactly the blows the others see.
 * <p>
 * The poses ({@link CombatPose}) give directions: where each arm points and where its blade (the held item) points, in
 * the body's own frame (right, up, forward), turned into the arm's rotations ({@link #aim}).
 */
public final class CombatAnimator {

    /** A blow under way: the striker's age (ticks) when it began, how fast it goes, a dodge's direction, its hit-stops. */
    static final class Active {
        final Move move;
        final int start;
        final float speed;
        final float angle;
        final float pinned;
        /** Ticks held still by hit-stops so far, and the one under way (from which age, for how long). */
        private float held;
        private float stopAt = -1.0F;
        private float stopLen;
        /** A clash: the blow held where the blades met ({@code bounceT}), then thrown back along its path from {@code bounceAt}. */
        private float bounceAt = -1.0F;
        private float bounceT;
        /** The pose it began in (null: the guard), and its keys, made when first posed. */
        @Nullable
        CombatPose from;
        @Nullable
        private CombatClips.Clip clip;

        CombatClips.Clip clip(LivingEntity entity) {
            if (this.clip == null) {
                ItemStack stack = entity.getMainHandItem();
                Style style = Style.of(stack);
                this.clip = CombatClips.build(this.move, style, entity.getMainArm() == HumanoidArm.RIGHT, twoHanded(stack, style), this.from);
            }
            return this.clip;
        }

        Active(Move move, int start, float speed, float angle, float pinned) {
            this.move = move;
            this.start = start;
            this.speed = speed;
            this.angle = angle;
            this.pinned = pinned;
        }

        float time(Entity entity, float partialTick) {
            if (this.pinned >= 0.0F) {
                return this.pinned;
            }
            float age = entity.tickCount + partialTick;
            if (this.bounceAt >= 0.0F) {
                if (age < this.bounceAt) {
                    return this.bounceT;
                }
                float back = this.bounceT - (age - this.bounceAt) * 1.8F;
                return back <= 0.0F ? this.move.duration + 2.0F : back;
            }
            float h = this.held;
            if (this.stopAt >= 0.0F) {
                h += Mth.clamp(age - this.stopAt, 0.0F, this.stopLen);
            }
            return (age - this.start - h) * this.speed;
        }

        void stop(float age, float length) {
            if (this.stopAt >= 0.0F) {
                this.held += Mth.clamp(age - this.stopAt, 0.0F, this.stopLen);
            }
            this.stopAt = age;
            this.stopLen = length;
        }
    }

    /** Two blows met ({@code entityId}'s one of them): it holds where the blades met, then bounces back to the guard. */
    static void clash(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        Active a = ACTIVE.get(entityId);
        Entity entity = mc.level != null ? mc.level.getEntity(entityId) : null;
        if (a != null && entity != null && a.pinned < 0.0F && a.bounceAt < 0.0F) {
            a.bounceT = a.time(entity, 0.0F);
            a.bounceAt = entity.tickCount + 4.0F;
        }
    }

    /** Development aid (the combat demo): holds {@code entity} still at {@code time} ticks into {@code move}. */
    public static void pin(Entity entity, Move move, float time, float angle) {
        ACTIVE.put(entity.getId(), new Active(move, entity.tickCount, 0.0F, angle, time));
    }

    /** Development aid: lets go of a blow held by {@link #pin}. */
    public static void unpin(Entity entity) {
        ACTIVE.remove(entity.getId());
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
    /** The figure fighting in the F6 screen (not in the world), on guard, and the blow it is held in. */
    @Nullable
    private static Entity previewEntity;
    @Nullable
    private static Active previewActive;

    private static final Set<Move> SPECIALS = EnumSet.noneOf(Move.class);

    static {
        for (Style style : Style.values()) {
            SPECIALS.add(style.special);
        }
    }

    private static final Vec3 RIGHT = new Vec3(1.0D, 0.0D, 0.0D);
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final Vec3 FORWARD = new Vec3(0.0D, 0.0D, 1.0D);

    /**
     * The first person: the neck below and in front of the eyes (blocks: the arms at about the distance of vanilla's
     * hands), the body's frame tilted up about it (degrees) so the guard and the blows come into view.
     */
    static float fpY = -0.34F;
    static float fpZ = -0.3F;
    static float fpTilt = 18.0F;

    private CombatAnimator() {
    }

    /** Whether {@code move} is one of the weapons' specials (gold trails and marks). */
    public static boolean isSpecial(Move move) {
        return SPECIALS.contains(move);
    }

    static void onMoved(CombatPayloads.Moved moved) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level != null ? mc.level.getEntity(moved.entity()) : null;
        if (entity != null) {
            Active next = new Active(Move.byIndex(moved.move()), entity.tickCount, moved.speed(), moved.angle(), -1.0F);
            Active before = ACTIVE.get(entity.getId());
            if (before != null && entity instanceof LivingEntity living) {
                float t = before.time(entity, 0.0F);
                if (t >= 0.0F && t < before.move.duration) {
                    next.from = before.clip(living).sample(t);
                }
            }
            ACTIVE.put(entity.getId(), next);
        }
    }

    static void onStance(CombatPayloads.Stance stance) {
        if (stance.on()) {
            STANCE.add(stance.entity());
        } else {
            STANCE.remove(stance.entity());
        }
    }

    /** A blow of {@code entityId} landed (or it was struck while striking): its blow holds still for {@code ticks}. */
    static void hitStop(int entityId, float ticks) {
        Minecraft mc = Minecraft.getInstance();
        Active a = ACTIVE.get(entityId);
        Entity entity = mc.level != null ? mc.level.getEntity(entityId) : null;
        if (a != null && entity != null && a.pinned < 0.0F) {
            a.stop(entity.tickCount, ticks);
        }
    }

    /** The F6 screen's figure ({@code null}: none): on guard, held {@code time} ticks into {@code move} (none: just standing guard). */
    public static void preview(@Nullable Entity entity, @Nullable Move move, float time) {
        previewEntity = entity;
        previewActive = entity != null && move != null ? new Active(move, 0, 0.0F, 0.0F, time) : null;
    }

    @Nullable
    private static Active find(Entity entity) {
        if (entity == previewEntity) {
            return previewActive;
        }
        return ACTIVE.isEmpty() ? null : ACTIVE.get(entity.getId());
    }

    /** The blow {@code entity} is striking now, if any. */
    @Nullable
    static Active active(Entity entity) {
        Active a = find(entity);
        return a != null && a.time(entity, 0.0F) < a.move.duration ? a : null;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE.clear();
            STANCE.clear();
            GUARDED.clear();
            previewEntity = null;
            previewActive = null;
            return;
        }
        ACTIVE.entrySet().removeIf(e -> {
            Entity entity = mc.level.getEntity(e.getKey());
            return entity == null || e.getValue().pinned < 0.0F && e.getValue().time(entity, 0.0F) >= e.getValue().move.duration + 1;
        });
        STANCE.removeIf(id -> !(mc.level.getEntity(id) instanceof LivingEntity));
        GUARDED.keySet().removeIf(id -> mc.level.getEntity(id) == null);
    }

    // ---------------------------------------------------------------------
    // Timing
    // ---------------------------------------------------------------------

    private static float smooth(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    // ---------------------------------------------------------------------
    // Posing the body
    // ---------------------------------------------------------------------

    /** The parts' pose before ours (the model's own animation), to pose the body again at other times (the trail). */
    private record Snapshot(PartPose head, PartPose body, PartPose rightArm, PartPose leftArm, PartPose rightLeg, PartPose leftLeg) {
        static Snapshot of(HumanoidModel<?> m) {
            return new Snapshot(m.head.storePose(), m.body.storePose(), m.rightArm.storePose(), m.leftArm.storePose(),
                    m.rightLeg.storePose(), m.leftLeg.storePose());
        }

        void load(HumanoidModel<?> m) {
            m.head.loadPose(this.head);
            m.body.loadPose(this.body);
            m.rightArm.loadPose(this.rightArm);
            m.leftArm.loadPose(this.leftArm);
            m.rightLeg.loadPose(this.rightLeg);
            m.leftLeg.loadPose(this.leftLeg);
        }
    }

    /** The whole body's part of the pose, gathered from the guard and the blow and laid on at the end ({@link #finish}). */
    private static float rigTwist;
    private static float rigLean;
    private static float rigLunge;
    private static float rigRightLeg;
    private static float rigLeftLeg;
    private static float rigSpread;
    private static float rigRightPush;
    private static float rigLeftPush;
    /** Posing the arms for one's own eyes: the body's crouching does not carry them down out of view. */
    private static boolean ownEyes;
    /** Whether the hips sink with the legs' stance (not while tumbling). */
    private static boolean rigSink;

    /** When each body last held its guard up (its age, ticks), to lower it smoothly. */
    private static final Map<Integer, Float> GUARDED = new HashMap<>();
    /** Ticks the guard takes to go up or come down. */
    private static final float RAISE = 4.0F;

    /**
     * Poses {@code model} for {@code entity}'s blow or guard, after the model's own animation (a mixin calls it, with
     * the pose stack and buffers the body is drawn with: the blade's trail is drawn there too).
     */
    public static void render(HumanoidModel<?> model, LivingEntity entity, float partialTick, PoseStack pose, @Nullable MultiBufferSource buffer) {
        if (ACTIVE.isEmpty() && STANCE.isEmpty() && previewEntity == null) {
            return;
        }
        Active active = find(entity);
        float t = active != null ? active.time(entity, partialTick) : -1.0F;
        boolean moving = active != null && t >= 0.0F && t < active.move.duration;
        boolean stance = onGuard(entity);
        if (!moving && !stance) {
            return;
        }
        float age = entity.tickCount + partialTick;
        boolean trail = moving && buffer != null && hasTrail(active.move);
        Snapshot base = trail ? Snapshot.of(model) : null;
        apply(model, entity, moving ? active : null, t, stance, age);
        if (trail) {
            trail(model, entity, active, t, stance, age, pose, buffer, base, wholeYaw(active, t, entity), 1.0F, false);
        }
    }

    /** Whether {@code entity} stands on guard now (in the combat mode, not swimming, flying or using something else). */
    private static boolean onGuard(LivingEntity entity) {
        boolean stance = entity == previewEntity || STANCE.contains(entity.getId());
        return stance && (!entity.isUsingItem() || guarding(entity)) && !entity.isSwimming() && !entity.isFallFlying() && !entity.isSleeping();
    }

    private static boolean guarding(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof CombatWeaponItem;
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, @Nullable Active active, float t, boolean stance, float age) {
        rigTwist = 0.0F;
        rigLean = 0.0F;
        rigLunge = 0.0F;
        rigRightLeg = -0.55F;
        rigLeftLeg = 0.45F;
        rigSpread = 0.1F;
        rigSink = true;
        rigRightPush = 0.0F;
        rigLeftPush = 0.0F;
        if (active != null) {
            CombatPose pose = active.clip(entity).sample(t);
            // coming into the end of the blow, the legs go back to walking if the body is on the move (as the guard does)
            float ending = smooth((t - active.move.duration + 3.0F) / 3.0F);
            pose.v[CombatPose.LUNGE] *= Mth.lerp(ending, 1.0F, still(entity));
            // one not on guard (no stance to start from) eases into the blow and out of it
            float blend = stance ? 1.0F : smooth(t / 2.0F) * (1.0F - smooth((t - active.move.duration + 2.0F) / 2.0F));
            rigSink = active.move.anim != Move.Anim.ROLL;
            lay(model, pose, blend);
        } else if (stance) {
            lay(model, standing(entity, age), 1.0F);
            if (model.attackTime > 0.0F && !guarding(entity)) {
                poseWork(model, entity, model.attackTime);
            }
        }
        finish(model);
    }

    /** How much the body stands still (1) rather than walks (0): the guard's stance of the legs is for standing. */
    private static float still(LivingEntity entity) {
        return 1.0F - Mth.clamp(entity.walkAnimation.speed() * 2.5F, 0.0F, 1.0F);
    }

    /** The guard now: the weapon's own, breathing, the block raised over it while the use button is held. */
    private static CombatPose standing(LivingEntity entity, float age) {
        ItemStack stack = entity.getMainHandItem();
        Style style = Style.of(stack);
        boolean mainRight = entity.getMainArm() == HumanoidArm.RIGHT;
        CombatPose pose = CombatClips.guard(style, mainRight, twoHanded(stack, style));
        float breath = Mth.sin(age * 0.09F) * 0.035F;
        pose.dir(CombatPose.RIGHT_ARM, pose.dir(CombatPose.RIGHT_ARM).add(0.0D, breath, 0.0D));
        pose.dir(CombatPose.LEFT_ARM, pose.dir(CombatPose.LEFT_ARM).add(0.0D, breath, 0.0D));
        pose.add(CombatPose.LEAN, breath * 0.5F);
        // (the weight shifting a little from foot to foot)
        pose.add(CombatPose.TWIST, Mth.sin(age * 0.045F) * 0.025F);
        pose.v[CombatPose.LUNGE] *= still(entity);
        float raised = raised(entity, age);
        return raised > 0.0F ? CombatPose.lerp(pose, blocking(style, mainRight), raised) : pose;
    }

    /** How far the guard is raised (0..1): up over a few ticks while the use button is held, down again after. */
    private static float raised(LivingEntity entity, float age) {
        if (guarding(entity)) {
            GUARDED.put(entity.getId(), age);
            return smooth((entity.getTicksUsingItem() + 1.0F) / RAISE);
        }
        Float last = GUARDED.get(entity.getId());
        return last == null || age < last ? 0.0F : 1.0F - smooth((age - last) / RAISE);
    }

    /** Holding the use button: the blade raised across the body (two hands on it), the feet set. */
    private static CombatPose blocking(Style style, boolean mainRight) {
        CombatPose p = new CombatPose().set(CombatPose.RIGHT_WEIGHT, 1.0F).set(CombatPose.LEFT_WEIGHT, 1.0F)
                .set(CombatPose.LUNGE, 0.55F).set(CombatPose.LEAN, 0.12F).set(CombatPose.RIGHT_LEG, 0.4F)
                .set(CombatPose.LEFT_LEG, -0.5F).set(CombatPose.SPREAD, 0.14F).set(CombatPose.HEAD, 0.05F)
                .dir(CombatPose.RIGHT_ARM, 0.15D, -0.4D, 0.9D);
        if (style == Style.DAGGERS) {
            // the two blades crossed before the face
            p.dir(CombatPose.RIGHT_BLADE, -0.7D, 0.7D, 0.2D).dir(CombatPose.LEFT_ARM, -0.15D, -0.4D, 0.9D)
                    .dir(CombatPose.LEFT_BLADE, 0.7D, 0.7D, 0.2D);
        } else {
            if (style == Style.SPEAR) {
                p.dir(CombatPose.RIGHT_BLADE, -0.8D, 0.55D, 0.3D);
            } else {
                p.dir(CombatPose.RIGHT_BLADE, -1.0D, 0.3D, 0.2D);
            }
            p.dir(CombatPose.LEFT_ARM, -0.15D, -0.4D, 0.9D).set(CombatPose.LEFT_GRIP, 1.0F)
                    .dir(CombatPose.LEFT_BLADE, p.dir(CombatPose.RIGHT_BLADE));
        }
        return mainRight ? p : p.mirrored();
    }

    /** Lays a pose on the model (by {@code blend}, over the model's own animation): the arms now, the rest in {@link #finish}. */
    private static void lay(HumanoidModel<?> model, CombatPose p, float blend) {
        Vec3 rightArm = p.dir(CombatPose.RIGHT_ARM);
        Vec3 rightBlade = p.dir(CombatPose.RIGHT_BLADE);
        Vec3 leftArm = p.dir(CombatPose.LEFT_ARM);
        Vec3 leftBlade = p.dir(CombatPose.LEFT_BLADE);
        float rightGrip = p.get(CombatPose.RIGHT_GRIP);
        float leftGrip = p.get(CombatPose.LEFT_GRIP);
        if (leftGrip > 0.0F) {
            leftArm = leftArm.lerp(toward(1.0F, rightArm.normalize(), -1.0F), leftGrip);
            leftBlade = leftBlade.lerp(rightBlade, leftGrip);
        } else if (rightGrip > 0.0F) {
            rightArm = rightArm.lerp(toward(-1.0F, leftArm.normalize(), -1.0F), rightGrip);
            rightBlade = rightBlade.lerp(leftBlade, rightGrip);
        }
        aim(model.rightArm, rightArm, rightBlade, p.get(CombatPose.RIGHT_WEIGHT) * blend);
        aim(model.leftArm, leftArm, leftBlade, p.get(CombatPose.LEFT_WEIGHT) * blend);
        rigRightPush = p.get(CombatPose.RIGHT_PUSH) * blend;
        rigLeftPush = p.get(CombatPose.LEFT_PUSH) * blend;
        model.head.xRot += p.get(CombatPose.HEAD) * blend;
        rigTwist = p.get(CombatPose.TWIST) * blend;
        rigLean = p.get(CombatPose.LEAN) * blend;
        rigLunge = p.get(CombatPose.LUNGE) * blend;
        rigRightLeg = p.get(CombatPose.RIGHT_LEG);
        rigLeftLeg = p.get(CombatPose.LEFT_LEG);
        rigSpread = p.get(CombatPose.SPREAD);
    }

    /**
     * Mining or placing a block in the combat mode (the vanilla swing, {@code s} 0 to 1): mining, the arm goes up over
     * the shoulder and chops down with the body bending into it; placing, the arm reaches forward and down with a short
     * step, the other hand held back.
     */
    private static void poseWork(HumanoidModel<?> model, LivingEntity entity, float s) {
        boolean right = entity.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm;
        ModelPart other = right ? model.leftArm : model.rightArm;
        float side = right ? 1.0F : -1.0F;
        if (placing(entity)) {
            float reach = Mth.sin(Mth.PI * Math.min(1.0F, s * 1.3F));
            arm.xRot = Mth.lerp(reach, arm.xRot, -1.35F);
            arm.yRot = Mth.lerp(reach, arm.yRot, -0.25F * side);
            arm.zRot = Mth.lerp(reach, arm.zRot, 0.05F * side);
            other.xRot = Mth.lerp(reach, other.xRot, 0.35F);
            other.zRot = Mth.lerp(reach, other.zRot, 0.25F * side);
            rigLean += 0.22F * reach;
            rigLunge = Math.max(rigLunge, 0.35F * reach);
            rigTwist += -0.18F * side * reach;
            return;
        }
        // mining: up over the shoulder (to 0.35), down hard (to 0.65), back to the guard
        float up = smooth(s / 0.35F);
        float down = smooth((s - 0.35F) / 0.3F);
        float back = smooth((s - 0.7F) / 0.3F);
        float raise = up * (1.0F - down);
        float chop = down * (1.0F - back);
        arm.xRot = Mth.lerp(Math.max(raise, chop), arm.xRot, raise > chop ? -2.75F : -0.55F);
        arm.yRot = Mth.lerp(raise, arm.yRot, 0.15F * side);
        arm.zRot = Mth.lerp(raise, arm.zRot, -0.12F * side);
        other.xRot = Mth.lerp(up * (1.0F - back), other.xRot, -0.55F);
        other.zRot = Mth.lerp(up * (1.0F - back), other.zRot, 0.2F * side);
        rigLean += -0.12F * raise + 0.32F * chop;
        rigTwist += 0.2F * side * raise - 0.12F * side * chop;
        rigLunge = Math.max(rigLunge, 0.4F * chop);
    }

    /** Whether the swing under way places a block (a block in hand, not mining) rather than mining one. */
    private static boolean placing(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player && mc.gameMode != null && mc.gameMode.isDestroying()) {
            return false;
        }
        return entity.getMainHandItem().getItem() instanceof net.minecraft.world.item.BlockItem;
    }

    /** The whole body: the torso twisted, leaning, the legs in a lunge, the body lowered so the feet stay on the ground. */
    private static void finish(HumanoidModel<?> model) {
        model.body.yRot += rigTwist;
        model.head.yRot += rigTwist * 0.2F;
        float b = model.body.yRot;
        model.rightArm.x = -Mth.cos(b) * 5.0F;
        model.rightArm.z = Mth.sin(b) * 5.0F - rigRightPush;
        model.leftArm.x = Mth.cos(b) * 5.0F;
        model.leftArm.z = -Mth.sin(b) * 5.0F - rigLeftPush;
        float drop = 0.0F;
        float lean = rigLean;
        if (Math.abs(lean) > 1.0E-3F) {
            // the torso bends at the neck; the hips go back (or forward) and up with it, the legs under them
            model.body.xRot += lean;
            float hipZ = 12.0F * Mth.sin(lean);
            float hipUp = 12.0F * (1.0F - Mth.cos(lean));
            model.rightLeg.z += hipZ;
            model.leftLeg.z += hipZ;
            model.rightLeg.y -= hipUp;
            model.leftLeg.y -= hipUp;
            drop += hipUp;
        }
        if (!model.riding && rigLunge > 1.0E-3F) {
            float k = Math.min(1.0F, rigLunge);
            model.rightLeg.xRot = Mth.lerp(k, model.rightLeg.xRot, rigRightLeg);
            model.leftLeg.xRot = Mth.lerp(k, model.leftLeg.xRot, rigLeftLeg);
            model.rightLeg.zRot = Mth.lerp(k, model.rightLeg.zRot, rigSpread);
            model.leftLeg.zRot = Mth.lerp(k, model.leftLeg.zRot, -rigSpread);
            if (rigSink) {
                drop += 12.0F * (1.0F - Mth.cos(0.5F * k * (Math.abs(rigRightLeg) + Math.abs(rigLeftLeg))));
            }
        }
        if (!model.riding && !ownEyes && drop > 0.0F) {
            model.head.y += drop;
            model.body.y += drop;
            model.rightArm.y += drop;
            model.leftArm.y += drop;
            model.rightLeg.y += drop;
            model.leftLeg.y += drop;
        }
        model.hat.copyFrom(model.head);
        if (model instanceof PlayerModel<?> player) {
            player.leftSleeve.copyFrom(player.leftArm);
            player.rightSleeve.copyFrom(player.rightArm);
            player.leftPants.copyFrom(player.leftLeg);
            player.rightPants.copyFrom(player.rightLeg);
            player.jacket.copyFrom(player.body);
        }
    }

    private static boolean twoHanded(ItemStack stack, Style style) {
        return stack.getItem() instanceof CombatWeaponItem && (style == Style.LONGSWORD || style == Style.GREATSWORD || style == Style.SPEAR);
    }

    /** Whether the blow strikes with the right arm. */
    private static boolean rightArm(LivingEntity entity, Move move) {
        return (entity.getMainArm() == HumanoidArm.RIGHT) != move.offHand;
    }

    /** The other hand's arm reaching for the first's hand (two hands on one grip). */
    private static Vec3 toward(float side, Vec3 armDir, float otherSide) {
        Vec3 shoulder = RIGHT.scale(5.0D * side);
        Vec3 hand = shoulder.add(armDir.scale(10.0D));
        Vec3 otherShoulder = RIGHT.scale(5.0D * side * otherSide);
        return hand.subtract(otherShoulder).normalize();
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
    // The whole body turning: with the blows, spins, rolls, steps
    // ---------------------------------------------------------------------

    /** How far the whole body (feet and all) is turned to the right by the blow now, in degrees. */
    private static float wholeYaw(Active active, float t, LivingEntity entity) {
        return active.clip(entity).sample(t).get(CombatPose.YAW);
    }

    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Active active = find(entity);
        float t = active != null ? active.time(entity, event.getPartialTick()) : -1.0F;
        if (active == null || t < 0.0F || t >= active.move.duration) {
            PUSHED.push(false);
            return;
        }
        CombatPose body = active.clip(entity).sample(t);
        PoseStack pose = event.getPoseStack();
        float h = entity.getBbHeight();
        pose.pushPose();
        PUSHED.push(true);
        pose.translate(0.0F, body.get(CombatPose.LIFT), 0.0F);
        if (active.move.dodge()) {
            // over (or leaning) the way the dodge goes
            double rad = active.angle * Mth.DEG_TO_RAD;
            float dx = (float) -Math.sin(rad);
            float dz = (float) Math.cos(rad);
            boolean roll = active.move == Move.ROLL;
            float middle = roll ? h * 0.45F : 0.0F;
            float sink = roll ? -Mth.sin(Mth.clamp(t / active.move.duration, 0.0F, 1.0F) * Mth.PI) * h * 0.2F : 0.0F;
            pose.translate(0.0F, middle + sink, 0.0F);
            pose.mulPose(Axis.of(new Vector3f(dz, 0.0F, -dx)).rotationDegrees(body.get(CombatPose.TUMBLE)));
            pose.translate(0.0F, -middle, 0.0F);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-body.get(CombatPose.YAW)));
        }
    }

    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        if (!PUSHED.isEmpty() && PUSHED.pop()) {
            event.getPoseStack().popPose();
        }
    }

    // ---------------------------------------------------------------------
    // The blade's trail
    // ---------------------------------------------------------------------

    /** Ticks of the blade's path left glowing behind it. */
    private static final float TRAIL = 2.6F;

    private static boolean hasTrail(Move move) {
        return move.anim == Move.Anim.SLASH || move.anim == Move.Anim.SMASH || move.anim == Move.Anim.SPIN;
    }

    /** How far the blade of the item in the striking hand reaches past the hand, in the model's pixels (0: no blade). */
    private static float bladeLength(LivingEntity entity, Move move) {
        ItemStack stack = move.offHand && Style.of(entity.getMainHandItem()) != Style.DAGGERS ? entity.getOffhandItem() : entity.getMainHandItem();
        return switch (Style.of(stack)) {
            case FISTS -> 0.0F;
            case SWORD -> 13.0F;
            case AXE -> 11.0F;
            // 1.66.0: the 3D models' tips past the hand (tip y - 1) x 0.85, the display scale
            case LONGSWORD -> 19.5F;
            case GREATSWORD -> 25.0F;
            case SPEAR -> 26.0F;
            case DAGGERS -> 9.5F;
        };
    }

    /** A point given in the arm's own pixels, in the model's frame (blocks). */
    private static Vector3f armPoint(ModelPart arm, float x, float y, float z) {
        Vector3f p = new Vector3f(x, y, z);
        new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).transform(p);
        return p.add(arm.x, arm.y, arm.z).mul(1.0F / 16.0F);
    }

    /**
     * The trail of light along the blade's path over the last {@link #TRAIL} ticks of its strike: the body posed again at
     * each moment along it ({@code base}: its own pose, to start from), the blade's inner and outer points joined, bright
     * at the edge and the newest end, fading behind. {@code yawNow}: the whole body's turn the pose stack has now (each
     * moment's own turn is put back on). {@code strength}: how bright (softer from one's own eyes, so close to them).
     */
    private static void trail(HumanoidModel<?> model, LivingEntity entity, Active active, float t, boolean stance, float age,
                              PoseStack pose, MultiBufferSource buffer, Snapshot base, float yawNow, float strength, boolean eyes) {
        Move move = active.move;
        float length = bladeLength(entity, move);
        if (length <= 0.0F) {
            return;
        }
        float from = CombatClips.windUp(move) - 0.25F;
        float to = move.anim == Move.Anim.SPIN ? move.duration - 2.0F : move.firstHit() + 2.5F;
        float lo = Math.max(from, t - TRAIL);
        float hi = Math.min(t, to);
        if (hi - lo < 0.1F) {
            return;
        }
        int n = Mth.clamp(Mth.ceil((hi - lo) / 0.15F), 2, 24);
        boolean useRight = rightArm(entity, move);
        float handX = useRight ? -1.0F : 1.0F;
        Vector3f[] inner = new Vector3f[n + 1];
        Vector3f[] outer = new Vector3f[n + 1];
        int[] alpha = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            float tau = lo + (hi - lo) * i / n;
            base.load(model);
            apply(model, entity, active, tau, stance, age);
            ModelPart arm = useRight ? model.rightArm : model.leftArm;
            inner[i] = armPoint(arm, handX, 10.0F, -2.0F - length * (eyes ? 0.6F : 0.3F));
            outer[i] = armPoint(arm, handX, 10.0F, -2.0F - length);
            float turn = (wholeYaw(active, tau, entity) - yawNow) * Mth.DEG_TO_RAD;
            if (Math.abs(turn) > 1.0E-4F) {
                inner[i].rotateY(turn);
                outer[i].rotateY(turn);
            }
            float f = Mth.clamp(1.0F - (t - tau) / TRAIL, 0.0F, 1.0F);
            alpha[i] = Math.round(210.0F * strength * f * f);
        }
        base.load(model);
        apply(model, entity, active, t, stance, age);
        int color = isSpecial(move) ? 0xFFAA40 : entity instanceof Player ? 0xE6F0FF : 0xFF7060;
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        VertexConsumer vc = buffer.getBuffer(CombatFx.GLOW);
        Matrix4f mat = pose.last().pose();
        if (eyes) {
            // From one's own eyes the blade sweeps right past them: what comes too close fades out (no sheet over the view).
            for (int i = 0; i <= n; i++) {
                float near = Math.min(mat.transformPosition(new Vector3f(inner[i])).length(), mat.transformPosition(new Vector3f(outer[i])).length());
                alpha[i] = Math.round(alpha[i] * Mth.clamp((near - 0.45F) / 0.5F, 0.0F, 1.0F));
            }
        }
        for (int i = 0; i < n; i++) {
            vc.addVertex(mat, inner[i].x, inner[i].y, inner[i].z).setColor(r, g, b, alpha[i] / 8);
            vc.addVertex(mat, outer[i].x, outer[i].y, outer[i].z).setColor(r, g, b, alpha[i]);
            vc.addVertex(mat, outer[i + 1].x, outer[i + 1].y, outer[i + 1].z).setColor(r, g, b, alpha[i + 1]);
            vc.addVertex(mat, inner[i + 1].x, inner[i + 1].y, inner[i + 1].z).setColor(r, g, b, alpha[i + 1] / 8);
        }
    }

    // ---------------------------------------------------------------------
    // First person
    // ---------------------------------------------------------------------

    /** Whether the local player's own arms are drawn in the first person (in the combat mode, not using something else). */
    static boolean firstPerson(LocalPlayer player) {
        return CombatClient.mode() && !player.isSpectator() && !player.isSleeping() && !player.isScoping()
                && (!player.isUsingItem() || guarding(player)) && !(player.getMainHandItem().getItem() instanceof MapItem)
                && !(player.getOffhandItem().getItem() instanceof MapItem);
    }

    /** Seen from one's own eyes, in the combat mode: the body's own arms, posed as the others see them (vanilla's hands left out). */
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !firstPerson(player)) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            renderArms(player, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getPartialTick());
        }
    }

    private static void renderArms(LocalPlayer player, PoseStack pose, MultiBufferSource buffer, int light, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = player.getAttackAnim(partialTick);
        model.crouching = false;
        model.swimAmount = 0.0F;
        model.riding = false;
        model.young = false;
        model.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        float age = player.tickCount + partialTick;
        model.setupAnim(player, player.walkAnimation.position(partialTick), player.walkAnimation.speed(partialTick), age, 0.0F, 0.0F);
        Active active = find(player);
        float t = active != null ? active.time(player, partialTick) : -1.0F;
        boolean moving = active != null && t >= 0.0F && t < active.move.duration;
        boolean trail = moving && hasTrail(active.move);
        Snapshot base = Snapshot.of(model);
        ownEyes = true;
        apply(model, player, moving ? active : null, t, true, age);
        float yaw = moving ? wholeYaw(active, t, player) : 0.0F;
        pose.pushPose();
        pose.translate(0.0F, fpY, fpZ);
        pose.mulPose(Axis.XP.rotationDegrees(fpTilt));
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.scale(-0.9375F, -0.9375F, 0.9375F);
        ResourceLocation skin = player.getSkin().texture();
        VertexConsumer solid = buffer.getBuffer(RenderType.entitySolid(skin));
        model.rightArm.visible = true;
        model.leftArm.visible = true;
        model.rightArm.render(pose, solid, light, OverlayTexture.NO_OVERLAY);
        model.leftArm.render(pose, solid, light, OverlayTexture.NO_OVERLAY);
        VertexConsumer wear = buffer.getBuffer(RenderType.entityTranslucent(skin));
        if (player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)) {
            model.rightSleeve.render(pose, wear, light, OverlayTexture.NO_OVERLAY);
        }
        if (player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)) {
            model.leftSleeve.render(pose, wear, light, OverlayTexture.NO_OVERLAY);
        }
        HumanoidArm mainArm = player.getMainArm();
        held(model, player, player.getMainHandItem(), mainArm, pose, buffer, light);
        ItemStack other = player.getOffhandItem().isEmpty() ? PairedDaggerLayer.pairedDagger(player) : player.getOffhandItem();
        held(model, player, other, mainArm.getOpposite(), pose, buffer, light);
        if (trail) {
            trail(model, player, active, t, true, age, pose, buffer, base, yaw, 0.7F, true);
        }
        ownEyes = false;
        pose.popPose();
    }

    /** The item in a hand of the first person's arms, held as the body holds it (as the hand layer draws it). */
    private static void held(PlayerModel<AbstractClientPlayer> model, LivingEntity entity, ItemStack stack, HumanoidArm arm, PoseStack pose,
                             MultiBufferSource buffer, int light) {
        if (stack.isEmpty()) {
            return;
        }
        boolean left = arm == HumanoidArm.LEFT;
        pose.pushPose();
        model.translateToHand(arm, pose);
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(entity, stack,
                left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffer, light);
        pose.popPose();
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
