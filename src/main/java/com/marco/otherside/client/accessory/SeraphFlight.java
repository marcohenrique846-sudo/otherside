package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.FlightFrame;
import com.marco.otherside.accessory.SeraphWing;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 1.77.0: gliding on the Seraph Wing flies as in the mod "Do a Barrel Roll": the mouse rolls (sideways) and pitches
 * (up and down), the left and right keys turn, a banked wing carries the flyer round, and the view rolls with them, over
 * the top and all. Forward and back set the speed, and forward tapped twice dashes ({@link SeraphWing}'s dash). The
 * turns are kept in a {@link FlightFrame}; the game gets its yaw and pitch from it, the camera its roll.
 */
public final class SeraphFlight {

    /** Degrees a second the left and right keys turn, and the most a banked wing turns on its own. */
    private static final double KEY_TURN = 70.0D;
    private static final double BANK_TURN = 45.0D;
    /** Ticks within which a second tap of forward dashes. */
    private static final int TAP = 7;

    private static FlightFrame frame;
    /** The yaw and pitch last given to the player: a change from elsewhere is taken up. */
    private static float givenYaw;
    private static float givenPitch;
    /** The roll the view and the body show (after the flight, easing back to level). */
    private static float shownRoll;
    private static double speed;
    private static long lastNanos;
    private static int ticks;
    private static int tapped = -100;
    private static boolean forwardWasDown;
    private static int dashTicks;
    private static boolean tilted;

    private SeraphFlight() {
    }

    private static boolean flies(LocalPlayer player) {
        return player != null && player.isFallFlying() && !player.getAbilities().flying && SeraphWing.worn(player)
                && Minecraft.getInstance().getCameraEntity() == player;
    }

    /** Whether the local player is flying this way now. */
    public static boolean active() {
        return frame != null && flies(Minecraft.getInstance().player);
    }

    /** Whether {@code entity} is the local player flying this way. */
    public static boolean flying(Entity entity) {
        return entity == Minecraft.getInstance().player && active();
    }

    /** The speed set, as a share of the fastest (the HUD's gauge). */
    public static float speedShare() {
        return (float) ((speed - FlightFrame.MIN_SPEED) / (FlightFrame.MAX_SPEED - FlightFrame.MIN_SPEED));
    }

    /** Begins or ends the flight as the player takes to it or leaves it. */
    private static boolean update(LocalPlayer player) {
        if (!flies(player)) {
            frame = null;
            dashTicks = 0;
            return false;
        }
        if (frame == null) {
            frame = FlightFrame.of(player.getYRot(), player.getXRot(), 0.0F);
            givenYaw = player.getYRot();
            givenPitch = player.getXRot();
            speed = Mth.clamp(Math.max(1.1D, player.getDeltaMovement().length()), FlightFrame.MIN_SPEED, FlightFrame.MAX_SPEED);
            forwardWasDown = Minecraft.getInstance().options.keyUp.isDown();
            tapped = -100;
        } else if (Math.abs(Mth.wrapDegrees(player.getYRot() - givenYaw)) > 0.5F || Math.abs(player.getXRot() - givenPitch) > 0.5F) {
            // turned from outside (a teleport, a command): carry on from there, as rolled as before
            frame = FlightFrame.of(player.getYRot(), player.getXRot(), frame.roll());
            givenYaw = player.getYRot();
            givenPitch = player.getXRot();
        }
        return true;
    }

    private static void apply(LocalPlayer player) {
        float yaw = player.getYRot() + Mth.wrapDegrees(frame.yaw() - player.getYRot());
        float pitch = frame.pitch();
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.yHeadRot = yaw;
        player.yHeadRotO = yaw;
        player.yBodyRot = yaw;
        player.yBodyRotO = yaw;
        givenYaw = yaw;
        givenPitch = pitch;
        shownRoll = frame.roll();
    }

    /** The mouse's turn, from {@code mixin.core.EntityTurnMixin}: true when this flight takes it. */
    public static boolean turn(Entity entity, double sideways, double downward) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (entity != player || !update(player)) {
            return false;
        }
        frame = frame.roll(sideways * 0.15D).pitch(downward * 0.15D);
        apply(player);
        return true;
    }

    /** Every frame: the keys' turn and the bank's, and the camera rolled with the flyer. */
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        long now = System.nanoTime();
        double dt = Math.min(0.1D, (now - lastNanos) / 1.0E9D);
        lastNanos = now;
        if (!update(player)) {
            if (Math.abs(shownRoll) > 0.1F) {
                shownRoll *= (float) Math.exp(-dt * 8.0D); // landed: the view levels out
                event.setRoll(event.getRoll() + shownRoll);
            }
            return;
        }
        if (!mc.isPaused()) {
            double keys = mc.screen != null ? 0.0D
                    : (mc.options.keyRight.isDown() ? 1.0D : 0.0D) - (mc.options.keyLeft.isDown() ? 1.0D : 0.0D);
            double level = 1.0D - Math.abs(frame.forward().y);
            double bank = Math.sin(frame.roll() * Mth.DEG_TO_RAD) * level * BANK_TURN;
            if (keys != 0.0D) {
                frame = frame.yawBy(keys * KEY_TURN * dt);
            }
            frame = frame.turn(bank * dt);
            apply(player);
        }
        event.setYaw(frame.yaw());
        event.setPitch(frame.pitch());
        event.setRoll(frame.roll());
    }

    /** Every tick: forward and back set the speed, two taps of forward dash, and the flyer is carried along the look. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ticks++;
        if (mc.isPaused() || !update(player)) {
            return;
        }
        boolean forward = mc.screen == null && mc.options.keyUp.isDown();
        boolean back = mc.screen == null && mc.options.keyDown.isDown();
        if (forward && !forwardWasDown) {
            if (ticks - tapped <= TAP) {
                dash(player);
                tapped = -100;
            } else {
                tapped = ticks;
            }
        }
        forwardWasDown = forward;
        speed = FlightFrame.throttle(speed, forward, back);
        if (dashTicks > 0) {
            dashTicks--;
            return; // the dash carries on its own
        }
        Vec3 motion = player.getDeltaMovement();
        Vec3 along = frame.forward().scale(speed);
        // gently down from a burst (a dash, a rocket) unless braking, firmly otherwise
        double k = !back && motion.dot(frame.forward()) > speed + 0.1D ? 0.06D : 0.22D;
        player.setDeltaMovement(motion.lerp(along, k));
    }

    /** Forward twice: the wing's dash, if it has recharged. */
    private static void dash(LocalPlayer player) {
        if (SeraphWingClient.cooldowns()[0] > 0 && !player.getAbilities().instabuild) {
            return;
        }
        SeraphWingClient.onBackKey(player);
        dashTicks = SeraphWing.DASH_TICKS;
        speed = Math.max(speed, 1.6D);
    }

    /** The body rolled with the view, about the line it flies along. */
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        tilted = false;
        if (event.getEntity() != player || !active() || Math.abs(shownRoll) < 0.1F) {
            return;
        }
        event.getPoseStack().pushPose();
        event.getPoseStack().mulPose(Axis.of(frame.forward().toVector3f()).rotationDegrees(shownRoll));
        tilted = true;
    }

    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (tilted && event.getEntity() == Minecraft.getInstance().player) {
            event.getPoseStack().popPose();
            tilted = false;
        }
    }

    /** Development aid (the demo and tests of it): rolls and pitches as the mouse would. */
    public static void steer(float roll, float pitch) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (update(player)) {
            frame = frame.roll(roll).pitch(pitch);
            apply(player);
        }
    }
}
