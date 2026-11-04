package com.marco.otherside.client.combat;

import com.marco.otherside.OtherSide;
import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.CombatData;
import com.marco.otherside.combat.CombatPayloads;
import com.marco.otherside.combat.Move;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/**
 * The combat mode on the client: the keys (Z the mode, R the dodge, G the special), the clicks turned into blows, the
 * player's own steps slowed while striking and carried by the blows and dodges, and the HUD under the crosshair: the
 * stamina bar and the fury bar (glowing when the special is ready).
 */
public final class CombatClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "combat_hud");
    public static final KeyMapping TOGGLE_KEY = new KeyMapping("key.otherside.combat_mode", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.otherside");
    public static final KeyMapping DODGE_KEY = new KeyMapping("key.otherside.combat_dodge", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.otherside");
    public static final KeyMapping SPECIAL_KEY = new KeyMapping("key.otherside.combat_special", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.otherside");

    @Nullable
    private static CombatPayloads.Sync state;
    /** The mode as this client knows it (switched at once on Z, then confirmed by the server). */
    private static boolean mode;
    /** Ticks since the last click sent (a held button strikes again only every few ticks). */
    private static int sinceClick = 100;
    /** The bars shown, eased toward the numbers. */
    private static float shownStamina = CombatData.BASE_STAMINA;
    private static float shownFury;
    /** 0: the HUD hidden, 1: shown (eased). */
    private static float hudIn;
    private static float hudInO;

    private CombatClient() {
    }

    public static void init() {
        Combat.clientSync = sync -> {
            state = sync;
            mode = sync.mode();
        };
        Combat.clientMode = player -> player == Minecraft.getInstance().player && mode;
        Combat.clientMoved = moved -> {
            CombatAnimator.onMoved(moved);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && moved.entity() == mc.player.getId()) {
                carry(mc.player, Move.byIndex(moved.move()), moved.angle());
            }
        };
        Combat.clientStance = CombatAnimator::onStance;
        Combat.clientClash = CombatClient::clash;
        Combat.clientImpact = CombatFx::onImpact;
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_KEY);
        event.register(DODGE_KEY);
        event.register(SPECIAL_KEY);
    }

    @Nullable
    public static CombatPayloads.Sync state() {
        return state;
    }

    public static boolean mode() {
        return mode;
    }

    static void send(int action, int skill, float param) {
        PacketDistributor.sendToServer(new CombatPayloads.Action(action, skill, param));
    }

    /** The player's own body carried by a blow (forward) or a dodge (its way); a blow from the air slams down. */
    private static void carry(Player player, Move move, float angle) {
        Vec3 motion = player.getDeltaMovement();
        if (move == Move.AIR_STRIKE) {
            player.setDeltaMovement(motion.x * 0.3D, -1.4D, motion.z * 0.3D);
            return;
        }
        if (move.lunge <= 0.0F || (!player.onGround() && !move.dodge())) {
            return;
        }
        Vec3 dir = Vec3.directionFromRotation(0.0F, angle).scale(move.lunge);
        player.setDeltaMovement(dir.x, move.dodge() ? Math.max(motion.y, 0.1D) : motion.y, dir.z);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        sinceClick++;
        hudInO = hudIn;
        if (mc.player == null || mc.level == null) {
            state = null;
            mode = false;
            return;
        }
        hudIn += ((mode ? 1.0F : 0.0F) - hudIn) * 0.3F;
        if (state != null) {
            shownStamina += (state.stamina() - shownStamina) * 0.4F;
            shownFury += (state.fury() - shownFury) * 0.3F;
        }
        while (TOGGLE_KEY.consumeClick()) {
            mode = !mode;
            send(CombatPayloads.Action.TOGGLE, 0, mode ? 1.0F : 0.0F);
            mc.player.displayClientMessage(Component.translatable(mode ? "combat.otherside.on" : "combat.otherside.off"), true);
        }
        while (DODGE_KEY.consumeClick()) {
            if (mode) {
                send(CombatPayloads.Action.DODGE, 0, dodgeAngle(mc.player));
            }
        }
        while (SPECIAL_KEY.consumeClick()) {
            if (mode) {
                if (state != null && state.fury() < CombatData.MAX_FURY) {
                    mc.player.displayClientMessage(Component.translatable("combat.otherside.no_fury"), true);
                }
                send(CombatPayloads.Action.SPECIAL, 0, 0.0F);
            }
        }
    }

    /** Where a dodge goes: the way the keys push (backward when none is held), as a yaw. */
    private static float dodgeAngle(Player player) {
        float forward = 0.0F;
        float left = 0.0F;
        if (player instanceof net.minecraft.client.player.LocalPlayer local) {
            forward = local.input.forwardImpulse;
            left = local.input.leftImpulse;
        }
        if (Math.abs(forward) < 0.1F && Math.abs(left) < 0.1F) {
            forward = -1.0F;
        }
        return player.getYRot() + (float) Math.toDegrees(Math.atan2(-left, forward));
    }

    /** In the combat mode a click strikes the combo instead of the vanilla swing (and breaks no blocks: Z again to mine). */
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mode || !event.isAttack() || mc.player == null || mc.player.isSpectator()) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (sinceClick >= 3) {
            sinceClick = 0;
            send(CombatPayloads.Action.ATTACK, 0, 0.0F);
        }
    }

    /** While striking a blow the player's own steps slow down (the blow carries them instead). */
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (mode && CombatAnimator.localBusy()) {
            event.getInput().forwardImpulse *= 0.25F;
            event.getInput().leftImpulse *= 0.25F;
            event.getInput().jumping = false;
        }
    }

    /** A parry (a bright flash and gold sparks) or a guard broken (grey shards). */
    private static void clash(CombatPayloads.Clash clash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (clash.parry()) {
            mc.level.addParticle(ParticleTypes.FLASH, clash.x(), clash.y(), clash.z(), 0.0D, 0.0D, 0.0D);
        }
        DustParticleOptions dust = new DustParticleOptions(clash.parry() ? new Vector3f(1.0F, 0.85F, 0.35F) : new Vector3f(0.6F, 0.6F, 0.65F), 0.9F);
        for (int i = 0; i < 14; i++) {
            double a = i * Mth.TWO_PI / 14.0D;
            mc.level.addParticle(dust, clash.x(), clash.y(), clash.z(), Math.cos(a) * 0.25D, 0.1D + Math.sin(a * 3) * 0.05D, Math.sin(a) * 0.25D);
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, clash.x(), clash.y(), clash.z(), Math.cos(a) * 0.4D, Math.sin(a) * 0.4D, 0.0D);
        }
    }

    // ---------------------------------------------------------------------
    // The HUD
    // ---------------------------------------------------------------------

    private static final int BAR_W = 50;

    /** Under the crosshair while in the combat mode: a crossed-swords mark, the stamina, the fury. */
    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        float in = Mth.lerp(delta.getGameTimeDeltaPartialTick(false), hudInO, hudIn);
        if (mc.player == null || mc.options.hideGui || in < 0.02F || state == null) {
            return;
        }
        int alpha = (int) (in * 255.0F) << 24;
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() / 2 + 12 + Math.round((1.0F - in) * 6.0F);
        int x = cx - BAR_W / 2;
        // stamina: green, amber when low, red when out
        float max = Math.max(1.0F, state.maxStamina());
        float frac = Mth.clamp(shownStamina / max, 0.0F, 1.0F);
        int color = frac > 0.5F ? 0x7CE36B : frac > 0.2F ? 0xF0C04A : 0xE8503A;
        g.fill(x - 1, y - 1, x + BAR_W + 1, y + 3, alpha | 0x101010);
        g.fill(x, y, x + Math.round(BAR_W * frac), y + 2, alpha | color);
        // fury: orange, pulsing gold when full
        float fury = Mth.clamp(shownFury / CombatData.MAX_FURY, 0.0F, 1.0F);
        boolean ready = state.fury() >= CombatData.MAX_FURY;
        int furyColor = ready ? (Mth.sin((mc.player.tickCount + delta.getGameTimeDeltaPartialTick(false)) * 0.4F) > 0.0F ? 0xFFE27A : 0xFF9A2A) : 0xD8682A;
        int fy = y + 4;
        g.fill(x - 1, fy - 1, x + BAR_W + 1, fy + 2, alpha | 0x101010);
        g.fill(x, fy, x + Math.round(BAR_W * fury), fy + 1, alpha | furyColor);
        // the mark beside them
        g.drawString(mc.font, "⚔", x - 10, y - 2, alpha | (ready ? 0xFFE27A : 0xE6E0D0), true);
        if (ready && in > 0.9F) {
            String key = SPECIAL_KEY.getTranslatedKeyMessage().getString();
            g.drawString(mc.font, key, x + BAR_W + 4, y - 2, 0xFFFFE27A, true);
        }
    }
}
