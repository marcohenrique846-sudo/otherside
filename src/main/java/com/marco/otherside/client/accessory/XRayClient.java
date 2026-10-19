package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.accessory.XRayVision;
import com.marco.otherside.item.XRayMonocleItem;
import com.marco.otherside.magic.Spell;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * X-Ray Vision on the wearer's client: sneak + R asks the server for a reveal; the creatures it sends back blink with
 * a purple outline (seen through walls) for 2 s, and the screen flashes purple. The outline is lit here only (the
 * glowing flag set on this client, the purple from a team on this client's scoreboard), so nobody else sees it.
 * <p>
 * At level 2, beside the crosshair, a small panel inspects the creature looked at: its name, health, mana, Magic
 * Practice, the item in its hand and its chosen spell (the server sends what this client cannot know).
 */
public final class XRayClient {

    public static final KeyMapping KEY = new KeyMapping("key.otherside.xray", KeyConflictContext.IN_GAME, KeyModifier.SHIFT,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.otherside");

    private static final String TEAM = "otherside_xray";
    /** Glowing flag of {@link Entity}'s shared flags. */
    private static final int GLOWING_FLAG = 6;
    private static final int FLASH_TICKS = 12;

    /** Revealed creature id -> ticks of outline left. */
    private static final Map<Integer, Integer> REVEALED = new HashMap<>();
    private static int flash;
    /** Ticks the inspect panel takes to fade in or out. */
    private static final int INSPECT_FADE = 5;
    /** The creature last inspected (kept while the panel fades out) and how far the panel is shown (0 to INSPECT_FADE). */
    @javax.annotation.Nullable
    private static AccessoryPayloads.XRayInspect inspected;
    private static boolean inspecting;
    private static int inspectShown;
    private static int inspectShownO;

    private XRayClient() {
    }

    public static void init() {
        XRayVision.clientReveal = XRayClient::reveal;
        XRayVision.clientInspect = payload -> {
            inspecting = payload.entity() >= 0;
            if (inspecting) {
                inspected = payload;
            }
        };
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
        XRayMonocleItem.keyName = () -> KEY.getTranslatedKeyMessage();
    }

    /** The key (or the demo): ask the server to reveal. */
    public static void trigger() {
        PacketDistributor.sendToServer(new AccessoryPayloads.XRayPulse());
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            REVEALED.clear();
            flash = 0;
            inspected = null;
            inspecting = false;
            inspectShown = inspectShownO = 0;
            return;
        }
        inspectShownO = inspectShown;
        boolean show = inspecting && inspected != null && Accessories.xRayLevel(mc.player) >= 2 && mc.level.getEntity(inspected.entity()) != null;
        inspectShown = Math.max(0, Math.min(INSPECT_FADE, inspectShown + (show ? 1 : -1)));
        while (KEY.consumeClick()) {
            if (Accessories.hasXRayMonocle(mc.player)) {
                trigger();
            }
        }
        if (flash > 0) {
            flash--;
        }
        Iterator<Map.Entry<Integer, Integer>> it = REVEALED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> entry = it.next();
            Entity entity = mc.level.getEntity(entry.getKey());
            int left = entry.getValue() - 1;
            if (entity == null || left <= 0) {
                if (entity != null) {
                    unlight(mc.level.getScoreboard(), entity);
                }
                it.remove();
                continue;
            }
            entry.setValue(left);
            // Blinks: lit 6 ticks, dark 2 (set again every tick in case the server sends the entity's flags)
            entity.setSharedFlag(GLOWING_FLAG, left % 8 >= 2);
        }
    }

    private static void reveal(AccessoryPayloads.XRayReveal payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Scoreboard scoreboard = mc.level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM);
        if (team == null) {
            team = scoreboard.addPlayerTeam(TEAM);
            team.setColor(ChatFormatting.DARK_PURPLE);
        }
        for (int id : payload.entityIds()) {
            Entity entity = mc.level.getEntity(id);
            if (entity == null) {
                continue;
            }
            if (entity.getTeam() == null) {
                scoreboard.addPlayerToTeam(entity.getScoreboardName(), team); // purple outline
            }
            entity.setSharedFlag(GLOWING_FLAG, true);
            REVEALED.put(id, payload.ticks());
        }
        flash = FLASH_TICKS;
    }

    private static void unlight(Scoreboard scoreboard, Entity entity) {
        entity.setSharedFlag(GLOWING_FLAG, false);
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM);
        if (team != null && entity.getTeam() == team) {
            scoreboard.removePlayerFromTeam(entity.getScoreboardName(), team);
        }
    }

    /** True while creatures are outlined (the worn lens glows brighter). */
    public static boolean isRevealing() {
        return !REVEALED.isEmpty() || flash > 0;
    }

    /** How opaque the inspect panel's background is, and its text and bars (0 to 255): see-through, the world shows behind. */
    private static final int PANEL_ALPHA = 0x60;
    private static final int CONTENT_ALPHA = 0xE0;

    /**
     * GUI layer: the level 2 lens's inspect panel, right of the crosshair: the name, a health bar, the mana (or none),
     * the Magic Practice, the item in hand and the chosen spell. It is see-through, so it hides little of the world.
     */
    public static void renderInspect(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        AccessoryPayloads.XRayInspect info = inspected;
        float shown = Mth.lerp(delta.getGameTimeDeltaPartialTick(false), inspectShownO, inspectShown) / INSPECT_FADE;
        if (info == null || shown <= 0.01F || mc.level == null || mc.options.hideGui
                || !(mc.level.getEntity(info.entity()) instanceof LivingEntity target)) {
            return;
        }
        Font font = mc.font;
        int a = Math.round(shown * CONTENT_ALPHA);
        int w = 128;
        int h = 72;
        int x = g.guiWidth() / 2 + 14 + Math.round((1.0F - shown) * 8.0F);
        int y = g.guiHeight() / 2 - 34;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        g.fill(x, y, x + w, y + h, Math.round(shown * PANEL_ALPHA) << 24 | 0x120A1C);
        g.fill(x, y, x + 2, y + h, (a * 3 / 4) << 24 | 0x9A3CFF);
        g.fill(x + 2, y, x + w, y + 1, (a / 3) << 24 | 0x9A3CFF);
        g.fill(x + 2, y + h - 1, x + w, y + h, (a / 3) << 24 | 0x9A3CFF);
        int tx = x + 6;
        int ty = y + 4;
        // the name
        g.drawString(font, font.plainSubstrByWidth(target.getDisplayName().getString(), w - 10), tx, ty, alpha(0xFFF0E0FF, a), true);
        ty += 11;
        // health
        float health = target.getHealth();
        float max = Math.max(1.0F, target.getMaxHealth());
        small(g, Component.translatable("xray.otherside.health", number(health), number(max)), tx, ty, alpha(0xFFFF7A7A, a));
        bar(g, tx + 62, ty + 1, w - 72, health / max, alpha(0xFFE03A3A, a), a);
        ty += 9;
        // mana
        if (info.mana() >= 0) {
            small(g, Component.translatable("xray.otherside.mana", info.mana(), info.maxMana()), tx, ty, alpha(0xFF7FC8FF, a));
            bar(g, tx + 62, ty + 1, w - 72, info.mana() / (float) Math.max(1, info.maxMana()), alpha(0xFF3A8AE0, a), a);
        } else {
            small(g, Component.translatable("xray.otherside.no_mana"), tx, ty, alpha(0xFF6A7A8A, a));
        }
        ty += 9;
        // Magic Practice
        small(g, Component.translatable("xray.otherside.practice", info.practice()), tx, ty, alpha(0xFFFFE9A8, a));
        ty += 10;
        // the item in hand
        ItemStack hand = target.getMainHandItem();
        if (hand.isEmpty()) {
            small(g, Component.translatable("xray.otherside.empty_hand"), tx, ty + 3, alpha(0xFF8A8098, a));
        } else {
            icon(g, hand, tx, ty);
            small(g, Component.literal(font.plainSubstrByWidth(hand.getHoverName().getString(), (int) ((w - 26) / 0.75F))), tx + 15, ty + 3,
                    alpha(0xFFE8E2D6, a));
        }
        ty += 13;
        // the chosen spell
        if (info.spell() >= 0) {
            Spell spell = Spell.byIndex(info.spell());
            icon(g, new ItemStack(spell.icon), tx, ty);
            small(g, Component.translatable(spell.nameKey()), tx + 15, ty + 3, alpha(0xFF000000 | spell.color, a));
        } else {
            small(g, Component.translatable("xray.otherside.no_spell"), tx, ty + 3, alpha(0xFF8A8098, a));
        }
        g.pose().popPose();
    }

    private static void icon(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private static void small(GuiGraphics g, Component text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(Minecraft.getInstance().font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float fill, int color, int a) {
        g.fill(x, y, x + w, y + 4, (a / 3) << 24);
        g.fill(x, y, x + Math.round(w * Mth.clamp(fill, 0.0F, 1.0F)), y + 4, color & 0xFFFFFF | (Math.min(color >>> 24, 0xC0)) << 24);
    }

    /** {@code argb} with its alpha at most {@code a} (never so low that the font draws it opaque). */
    private static int alpha(int argb, int a) {
        return Math.max(0x10, Math.min(argb >>> 24, a)) << 24 | argb & 0xFFFFFF;
    }

    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    /** GUI layer: the purple flash of the lens, fading from the edges of the screen. */
    public static void renderFlash(GuiGraphics g, DeltaTracker delta) {
        if (flash <= 0) {
            return;
        }
        float f = (flash - delta.getGameTimeDeltaPartialTick(false)) / FLASH_TICKS;
        int alpha = (int) (Math.max(0.0F, f) * 0x70);
        int w = g.guiWidth();
        int h = g.guiHeight();
        int edge = alpha << 24 | 0x5A10A0;
        int clear = 0x005A10A0;
        int band = h / 3;
        g.fillGradient(0, 0, w, band, edge, clear);
        g.fillGradient(0, h - band, w, h, clear, edge);
        g.fill(0, 0, w, h, (alpha / 3) << 24 | 0x5A10A0);
    }
}
