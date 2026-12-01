package com.marco.otherside.client.colossus;

import com.marco.otherside.colossus.ColossusParkour;
import com.marco.otherside.colossus.ColossusParts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 1.80.0: holding on to the grips of the parkour on the colossus's leg. In the air near a grip, with the use key held, one
 * takes hold of it and hangs there, going along with the leg wherever it goes; jump to push off upward (toward where one
 * looks), let go of the key or crouch to drop.
 */
public final class ColossusGrip {

    /** How near (blocks) the hands must come to a grip to take it, and how long one lets go before taking another. */
    private static final double REACH = 1.55D;
    private static final int PAUSE = 8;
    /** How hard the push off a grip is (upward), and sideways toward where one looks. */
    private static final double PUSH = 0.86D;
    private static final double LEAN = 0.16D;

    private static int piece = -1;
    private static Vec3 local = Vec3.ZERO;
    private static long freeAt;
    private static long hinted = -10_000L;

    private ColossusGrip() {
    }

    /** Whether the local player hangs from a grip now. */
    public static boolean hanging() {
        return piece >= 0;
    }

    private static void let() {
        piece = -1;
    }

    /**
     * Called before the local player's tick in the colossus's world: true when they hang (and so are placed here, not carried
     * or moved out of anything's way).
     */
    public static boolean handle(Entity entity, long time) {
        Minecraft mc = Minecraft.getInstance();
        if (!(entity instanceof LocalPlayer player) || entity != mc.player) {
            return false;
        }
        boolean using = mc.options.keyUse.isDown() && mc.screen == null;
        if (player.isSpectator() || player.getAbilities().flying || player.isPassenger() || player.isInWater() || player.isDeadOrDying()) {
            let();
            return false;
        }
        if (piece >= 0) {
            if (!using || mc.options.keyShift.isDown()) {
                let();
                freeAt = time + PAUSE;
                return false;
            }
            if (mc.options.keyJump.isDown()) {
                Vec3 look = player.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0.0D, look.z);
                flat = flat.lengthSqr() < 1.0E-4D ? Vec3.ZERO : flat.normalize().scale(LEAN);
                player.setDeltaMovement(flat.x, PUSH, flat.z);
                player.hasImpulse = true;
                player.setOnGround(false);
                let();
                freeAt = time + PAUSE;
                return false;
            }
            Vec3 at = ColossusParts.posed(time).get(piece).toWorld(local);
            player.setPos(at.x, at.y, at.z);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            player.setOnGround(false);
            player.setSprinting(false);
            return true;
        }
        Vec3 hands = player.position().add(0.0D, player.getBbHeight() + 0.15D, 0.0D);
        ColossusParkour.Grip near = ColossusParkour.nearest(time, hands, REACH + 3.0D);
        if (near == null) {
            return false;
        }
        if (!using && time - hinted > 400L && !player.onGround() && near.at().distanceToSqr(hands) < 6.0D * 6.0D) {
            hinted = time;
            player.displayClientMessage(Component.translatable("message.otherside.colossus.grip"), true);
        }
        if (using && time >= freeAt && !player.onGround() && near.at().distanceToSqr(hands) <= REACH * REACH) {
            piece = near.piece();
            local = ColossusParts.posed(time).get(piece).toLocal(player.position());
            player.setDeltaMovement(Vec3.ZERO);
            return true;
        }
        return false;
    }
}
