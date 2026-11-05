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

    /**
     * In the combat mode a click strikes the combo instead of the vanilla swing; aimed at a block (and not mid-blow) it
     * mines it as usual, with the combat mode's own swing (since 1.41.0; before, Z had to be pressed again to mine).
     */
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mode || !event.isAttack() || mc.player == null || mc.player.isSpectator()) {
            return;
        }
        if (mc.hitResult != null && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && !CombatAnimator.localBusy()) {
            return; // mining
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
        if (clash.kind() == CombatPayloads.Clash.CLASH) {
            // two blows met: both blades thrown back, a white-gold burst between them, the screen jolted
            CombatAnimator.clash(clash.a());
            CombatAnimator.clash(clash.b());
            CombatFx.clash(clash.x(), clash.y(), clash.z());
            if (mc.player != null && (clash.a() == mc.player.getId() || clash.b() == mc.player.getId())) {
                CombatFx.kick(1.6F);
            }
            mc.level.addParticle(ParticleTypes.FLASH, clash.x(), clash.y(), clash.z(), 0.0D, 0.0D, 0.0D);
            for (int i = 0; i < 28; i++) {
                double a = i * Mth.TWO_PI / 28.0D;
                double up = (mc.level.random.nextDouble() - 0.3D) * 0.5D;
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, clash.x(), clash.y(), clash.z(), Math.cos(a) * 0.55D, up, Math.sin(a) * 0.55D);
                mc.level.addParticle(ParticleTypes.CRIT, clash.x(), clash.y(), clash.z(), Math.cos(a) * 0.8D, up + 0.2D, Math.sin(a) * 0.8D);
            }
            for (int i = 0; i < 8; i++) {
                mc.level.addParticle(ParticleTypes.FIREWORK, clash.x(), clash.y(), clash.z(), (mc.level.random.nextDouble() - 0.5D) * 0.3D,
                        mc.level.random.nextDouble() * 0.25D, (mc.level.random.nextDouble() - 0.5D) * 0.3D);
            }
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

    /** A wing of the HUD: its width and height. */
    private static final int WING_W = 96;
    private static final int WING_H = 18;
    /** The guide width from which the wings fit beside the hotbar (and its off-hand slot and attack indicator). */
    private static final int WIDE = 2 * (91 + 32 + WING_W) + 8;

    /**
     * At the bottom of the screen while in the combat mode, two wings flanking the hotbar: on the left the stamina (a
     * cell for each point, green, amber when low, flashing red when out) with the weapon held at its end; on the right the
     * fury (a flame filling up with a shimmer running along it; when full it burns gold, its border pulses and the
     * special's key shows above it). Narrow screens get the two wings side by side above the health. They rise into
     * place when the mode turns on.
     */
    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        float pt = delta.getGameTimeDeltaPartialTick(false);
        float in = Mth.lerp(pt, hudInO, hudIn);
        if (mc.player == null || mc.options.hideGui || in < 0.02F || state == null) {
            return;
        }
        float time = mc.player.tickCount + pt;
        int width = g.guiWidth();
        int height = g.guiHeight();
        int cx = width / 2;
        int slide = Math.round((1.0F - in) * (WING_H + 8));
        int lx;
        int rx;
        int y;
        if (width >= WIDE) {
            lx = cx - 91 - 32 - WING_W;
            rx = cx + 91 + 32;
            y = height - WING_H - 2 + slide;
        } else {
            lx = cx - WING_W - 3;
            rx = cx + 3;
            y = height - 39 - 12 - WING_H - (mc.player.getArmorValue() > 0 ? 10 : 0) + slide;
        }
        float alpha = in;
        // ---- left wing: the stamina ----
        float max = Math.max(1.0F, state.maxStamina());
        float frac = Mth.clamp(shownStamina / max, 0.0F, 1.0F);
        boolean out = state.stamina() < 0.5F;
        boolean blink = out && Mth.sin(time * 0.6F) > 0.0F;
        int rim = blink ? 0xE8503A : frac > 0.5F ? 0x5FB04E : frac > 0.2F ? 0xC89A3A : 0xC8503A;
        wing(g, lx, y, true, rim, alpha);
        int cells = Math.round(max);
        int bx0 = lx + 20;
        int bx1 = lx + WING_W - 8;
        int by = y + 6;
        float cellW = (bx1 - bx0 - (cells - 1)) / (float) cells;
        float shown = shownStamina;
        int fillColor = frac > 0.5F ? 0x7CE36B : frac > 0.2F ? 0xF0C04A : 0xE8503A;
        for (int i = 0; i < cells; i++) {
            int x0 = bx0 + Math.round(i * (cellW + 1.0F));
            int x1 = bx0 + Math.round(i * (cellW + 1.0F) + cellW);
            g.fill(x0, by, x1, by + 6, argb(0x0C0F0A, alpha * 0.9F));
            float f = Mth.clamp(shown - i, 0.0F, 1.0F);
            if (f > 0.0F) {
                int fx = x0 + Math.max(1, Math.round((x1 - x0) * f));
                g.fill(x0, by, fx, by + 6, argb(fillColor, alpha));
                g.fill(x0, by, fx, by + 2, argb(0xFFFFFF, alpha * 0.25F));
            }
        }
        // the weapon held, at the wing's outer end
        var held = mc.player.getMainHandItem();
        g.pose().pushPose();
        g.pose().translate(lx + 4.0F, y + 2.0F + (1.0F - in) * 4.0F, 0.0F);
        g.pose().scale(0.875F, 0.875F, 1.0F);
        if (!held.isEmpty()) {
            g.renderItem(held, 0, 0);
        } else {
            g.drawString(mc.font, "\u270a", 4, 4, argb(0xE6E0D0, alpha), true);
        }
        g.pose().popPose();
        // ---- right wing: the fury ----
        float fury = Mth.clamp(shownFury / CombatData.MAX_FURY, 0.0F, 1.0F);
        boolean ready = state.fury() >= CombatData.MAX_FURY;
        float pulse = 0.5F + 0.5F * Mth.sin(time * 0.35F);
        int furyRim = ready ? lerpColor(0xFF9A2A, 0xFFE27A, pulse) : 0xB0582A;
        wing(g, rx, y, false, furyRim, alpha);
        int fx0 = rx + 8;
        int fx1 = rx + WING_W - 20;
        g.fill(fx0, by, fx1, by + 6, argb(0x140A06, alpha * 0.9F));
        int fill = Math.round((fx1 - fx0) * fury);
        for (int x = 0; x < fill; x++) {
            float t = x / (float) Math.max(1, fx1 - fx0);
            int c = ready ? lerpColor(0xFFB040, 0xFFF0A0, 0.5F + 0.5F * Mth.sin(time * 0.3F - t * 6.0F)) : lerpColor(0xB8401C, 0xFFA040, t);
            // the flame's top edge flickers
            int lick = (int) (Mth.sin(time * 0.9F + x * 1.7F) * 1.2F + 1.2F);
            g.fill(fx0 + x, by + lick, fx0 + x + 1, by + 6, argb(c, alpha));
        }
        if (fill > 3) {
            // a shimmer running along the flame
            float run = (time * 2.2F) % (fill + 12.0F) - 6.0F;
            for (int d = -3; d <= 3; d++) {
                int x = Math.round(run) + d;
                if (x >= 0 && x < fill) {
                    g.fill(fx0 + x, by, fx0 + x + 1, by + 6, argb(0xFFFFFF, alpha * 0.35F * (1.0F - Math.abs(d) / 4.0F)));
                }
            }
        }
        // the crossed swords at the wing's outer end, burning when the special is ready
        String mark = "\u2694";
        int markColor = ready ? lerpColor(0xFFD36B, 0xFFFFFF, pulse) : 0xD8C8B8;
        g.drawString(mc.font, mark, rx + WING_W - 14, y + 5, argb(markColor, alpha), true);
        if (ready && in > 0.9F) {
            Component key = Component.translatable("combat.otherside.hud_special", SPECIAL_KEY.getTranslatedKeyMessage());
            int kw = mc.font.width(key);
            int kx = rx + WING_W / 2 - kw / 2;
            int ky = y - 10 - Math.round(pulse * 1.5F);
            g.fill(kx - 3, ky - 2, kx + kw + 3, ky + 9, argb(0x2A1206, 0.75F));
            g.drawString(mc.font, key, kx, ky, argb(lerpColor(0xFFB040, 0xFFF2C0, pulse), 1.0F), true);
        }
    }

    /**
     * A wing plate: dark, its outer end cut on a slant (the left wing's on its left), a thin {@code rim} border and a
     * brighter line along its top.
     */
    private static void wing(GuiGraphics g, int x, int y, boolean left, int rim, float alpha) {
        for (int r = 0; r < WING_H; r++) {
            int cut = (WING_H - 1 - r) / 2; // the slant: wider at the bottom
            int x0 = left ? x + cut : x;
            int x1 = left ? x + WING_W : x + WING_W - cut;
            g.fill(x0, y + r, x1, y + r + 1, argb(r == 0 || r == WING_H - 1 ? rim : 0x0E0B09, r == 0 || r == WING_H - 1 ? alpha : alpha * 0.82F));
            // the rim on the slanted end and the inner end
            g.fill(left ? x0 : x1 - 1, y + r, left ? x0 + 1 : x1, y + r + 1, argb(rim, alpha));
            g.fill(left ? x1 - 1 : x0, y + r, left ? x1 : x0 + 1, y + r + 1, argb(rim, alpha * 0.6F));
        }
        g.fill(left ? x + WING_H / 2 : x + 1, y + 1, left ? x + WING_W - 1 : x + WING_W - WING_H / 2, y + 2, argb(0xFFFFFF, alpha * 0.12F));
        // a small notch where the wing meets the hotbar
        int nx = left ? x + WING_W - 4 : x + 1;
        g.fill(nx, y + WING_H / 2 - 2, nx + 3, y + WING_H / 2 + 2, argb(rim, alpha * 0.8F));
    }

    private static int argb(int rgb, float alpha) {
        return (Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static int lerpColor(int a, int b, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int r = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int gr = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int bl = Math.round(Mth.lerp(t, a & 255, b & 255));
        return r << 16 | gr << 8 | bl;
    }
}
