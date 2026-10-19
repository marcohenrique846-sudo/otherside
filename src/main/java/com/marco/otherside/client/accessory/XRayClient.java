package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.accessory.XRayVision;
import com.marco.otherside.item.XRayMonocleItem;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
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

    private XRayClient() {
    }

    public static void init() {
        XRayVision.clientReveal = XRayClient::reveal;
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
            return;
        }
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
