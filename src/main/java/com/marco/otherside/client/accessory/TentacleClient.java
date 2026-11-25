package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryInventory;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.item.TentaclePackItem;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Tentacle Pack movement for the local player (player movement is decided on the client):
 * <ul>
 *   <li>Raised, like Doctor Octopus: double-tap jump (or the key) and the four tentacles plant on the ground and lift
 *       the player {@link #START_HEIGHT} blocks up, walking them at ground speed. Hold jump to climb higher on them
 *       (up to {@link #MAX_HEIGHT}), sneak to go lower; double-tap jump again and they lower the player gently back
 *       to the ground. Past their reach the player falls.</li>
 *   <li>Wall climbing: pushing against a wall climbs it, sneaking clings to it, otherwise a slow slide down.</li>
 * </ul>
 * The server confirms the raised state (no gravity, no fall damage, no "floating" kick) and shows it to others.
 * In creative (where double-tap jump means flying) only the key raises the tentacles.
 */
public final class TentacleClient {

    public static final double START_HEIGHT = 3.0D;
    public static final double MIN_HEIGHT = 1.0D;
    public static final double MAX_HEIGHT = 5.0D;
    /** How far down the tentacles reach to hold the player up. */
    public static final double REACH = MAX_HEIGHT + 2.0D;
    /** Ticks between the two jump presses of a double-tap (same as vanilla flight). */
    private static final int DOUBLE_TAP_TICKS = 7;
    public static final KeyMapping LIFT_KEY = new KeyMapping("key.otherside.tentacle_lift", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G, "key.categories.otherside");

    /** Height the tentacles hold the local player at (0 while lowering them to the ground). */
    private static double height = START_HEIGHT;
    private static boolean lowering;
    private static boolean jumpWasDown;
    private static int clientTicks;
    private static int lastJumpTap = -100;

    private TentacleClient() {
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(LIFT_KEY);
        TentaclePackItem.liftKeyName = LIFT_KEY::getTranslatedKeyMessage;
        com.marco.otherside.energy.BatteryPackItem.keyName = LIFT_KEY::getTranslatedKeyMessage;
        com.marco.otherside.item.SeraphWingItem.powerKeyName = LIFT_KEY::getTranslatedKeyMessage;
        com.marco.otherside.item.SeraphWingItem.glideKeyName = () -> Minecraft.getInstance().options.keySprint.getTranslatedKeyMessage();
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        clientTicks++;
        boolean usable = Accessories.hasTentaclePack(player) && !player.isSpectator() && !player.isPassenger();
        while (LIFT_KEY.consumeClick()) {
            if (usable) {
                toggle(player);
            } else if (com.marco.otherside.accessory.SeraphWing.worn(player)) {
                // the same back key: the Seraph Wing's powers
                SeraphWingClient.onBackKey(player);
            } else {
                // the same back key: the Battery Pack's Energy Form
                ElectricClient.onBackKey(player);
            }
        }
        // Double-tap jump, like creative flight (which takes precedence for players who may fly)
        boolean jumpDown = mc.options.keyJump.isDown();
        if (jumpDown && !jumpWasDown && mc.screen == null && usable && !player.getAbilities().mayfly) {
            if (clientTicks - lastJumpTap <= DOUBLE_TAP_TICKS) {
                toggle(player);
                lastJumpTap = -100;
            } else {
                lastJumpTap = clientTicks;
            }
        }
        jumpWasDown = jumpDown;
        if (!usable && Accessories.of(player).isLifted()) {
            setLifted(player, false);
        }
    }

    private static void toggle(LocalPlayer player) {
        AccessoryInventory inv = Accessories.of(player);
        if (!inv.isLifted()) {
            height = START_HEIGHT;
            lowering = false;
            setLifted(player, true);
            player.displayClientMessage(Component.translatable("message.otherside.tentacle_up"), true);
        } else if (!lowering) {
            lowering = true; // set down gently, then fold up (see onPlayerTick)
            player.displayClientMessage(Component.translatable("message.otherside.tentacle_down"), true);
        }
    }

    private static void setLifted(LocalPlayer player, boolean lifted) {
        lowering = false;
        Accessories.setLifted(player, lifted);
        PacketDistributor.sendToServer(new AccessoryPayloads.Lift(lifted));
    }

    /** Before the local player moves: adjust the vertical motion for the tentacles. */
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player
                || !Accessories.hasTentaclePack(player) || player.isSpectator() || player.getAbilities().flying
                || player.isPassenger() || player.isFallFlying()) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        if (Accessories.of(player).isLifted()) {
            double ground = groundBelow(player);
            if (player.isInWater() || player.isInLava()) {
                player.setDeltaMovement(v.x, v.y - 0.02D, v.z); // swim as usual (gravity is off while raised)
            } else if (ground < 0.0D) {
                // Out of reach: fall (gravity is off while raised, so it is applied here)
                player.setDeltaMovement(v.x, Math.max(v.y - 0.08D, -3.0D) * 0.98D, v.z);
            } else {
                if (lowering) {
                    height = 0.0D;
                    if (ground < 0.15D) {
                        setLifted(player, false); // on the ground: the tentacles fold up
                        player.setOnGround(true);
                        return;
                    }
                } else if (player.input.jumping) {
                    height = Math.min(MAX_HEIGHT, height + 0.12D); // the tentacles extend
                } else if (player.input.shiftKeyDown) {
                    height = Math.max(MIN_HEIGHT, height - 0.12D);
                }
                // Springs to the held height; standing on the tentacles it walks at ground speed
                player.setDeltaMovement(v.x, Mth.clamp((height - ground) * 0.35D, lowering ? -0.25D : -0.4D, 0.35D), v.z);
                if (!player.input.jumping && !player.input.shiftKeyDown) {
                    player.setOnGround(true); // (not while jumping: no hop; not while sneaking: no edge stop)
                }
            }
            player.resetFallDistance();
            v = player.getDeltaMovement();
        }
        if (player.horizontalCollision && !player.onClimbable()) {
            if (player.input.forwardImpulse > 0.0F || player.input.jumping) {
                player.setDeltaMovement(v.x, Math.max(v.y, 0.22D), v.z); // climb
            } else if (player.isShiftKeyDown()) {
                player.setDeltaMovement(v.x, Math.max(v.y, 0.0D), v.z); // cling
            } else {
                player.setDeltaMovement(v.x, Math.max(v.y, -0.12D), v.z); // slide down slowly
            }
            player.resetFallDistance();
        }
    }

    /** Distance from the player's feet down to the ground within {@link #REACH}, or -1. */
    public static double groundBelow(LocalPlayer player) {
        Vec3 feet = player.position();
        HitResult hit = player.level().clip(new ClipContext(feet.add(0.0D, 0.05D, 0.0D), feet.subtract(0.0D, REACH, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? -1.0D : feet.y - hit.getLocation().y;
    }
}
