package com.marco.otherside.client.flesh;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 1.106.0: the Flesh Amalgam's health bar: a gullet of flesh between two rows of teeth, full of blood that flows and beats like a heart; an
 * eye over its middle looks about, blinks, and starts when it is struck; what was just lost stays a moment, pale. Textures:
 * tools/flesh_1106_assets.py (the places are in its frame's texels).
 */
public final class FleshBossBar {

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/flesh_bar.png");
    private static final int WIDE = 212;
    private static final int HIGH = 40;
    private static final int TUBE_X = 15;
    private static final int TUBE_Y = 17;
    private static final int TUBE_W = 182;
    private static final int TUBE_H = 11;

    private static final class State {
        float last;
        float trail;
        float wait;
        float hit = 100.0F;
        float since;
        float time = Float.NaN;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private FleshBossBar() {
    }

    public static boolean isFlesh(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.flesh_amalgam");
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isFlesh(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float time = (mc.level == null ? 0 : mc.level.getGameTime() % 100000L) + event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        boolean raging = event.getBossEvent().getColor() == BossEvent.BossBarColor.RED;
        State s = STATES.computeIfAbsent(event.getBossEvent().getId(), id -> new State());
        if (Float.isNaN(s.time) || Math.abs(time - s.time) > 40.0F) {
            s.since = 0.0F;
            s.last = s.trail = progress;
        }
        float dt = Float.isNaN(s.time) ? 0.0F : Mth.clamp(time - s.time, 0.0F, 3.0F);
        s.time = time;
        s.since += dt;
        s.hit += dt;
        if (progress < s.last - 1.0E-4F) {
            s.hit = 0.0F;
            s.wait = 0.0F;
        }
        s.last = progress;
        s.wait += dt;
        s.trail = progress >= s.trail ? progress : s.wait > 10.0F ? Math.max(progress, s.trail - (0.003F + (s.trail - progress) * 0.1F) * dt) : s.trail;

        // it opens out of its eye
        float in = Mth.clamp(s.since / 16.0F, 0.0F, 1.0F);
        float open = 1.0F - (1.0F - in) * (1.0F - in) * (1.0F - in);
        float struck = Math.max(0.0F, 1.0F - s.hit / 7.0F);
        // a heart: two beats, a rest
        float beatTime = time * (raging ? 1.7F : 1.0F) % 24.0F;
        float beat = Math.max(Math.max(0.0F, 1.0F - Math.abs(beatTime - 2.0F) / 2.5F), 0.7F * Math.max(0.0F, 1.0F - Math.abs(beatTime - 7.0F) / 2.5F));
        int x = g.guiWidth() / 2 - WIDE / 2;
        int y = event.getY() - 12;
        event.setIncrement(HIGH + 4);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x + WIDE / 2.0F + struck * 1.6F * Mth.sin(time * 5.0F), y + HIGH / 2.0F + struck * Mth.cos(time * 6.1F), 0.0F);
        pose.scale(1.0F + 0.006F * beat, 1.0F + 0.03F * beat + 0.05F * struck, 1.0F);
        pose.translate(-WIDE / 2.0F, -HIGH / 2.0F, 0.0F);
        int half = Math.round(WIDE / 2.0F * open);
        int from = WIDE / 2 - half;
        g.enableScissor(x + from - 3, y - 4, x + WIDE - from + 3, y + HIGH + 4);
        // the gullet, its blood, the teeth over it
        g.blit(TEX, 0, 0, 0, 0, WIDE, HIGH, 256, 256);
        int lost = Math.round(TUBE_W * s.trail * open);
        if (lost > 0) {
            g.blit(TEX, TUBE_X, TUBE_Y, 0, 102, lost, TUBE_H, 256, 256);
        }
        int full = Math.round(TUBE_W * progress * open);
        if (full > 0) {
            float glow = 1.0F + 0.25F * beat + 0.3F * struck;
            g.setColor(Math.min(1.0F, 0.84F * glow), 0.84F * glow, 0.84F * glow, 1.0F);
            int flow = (int) (time * (raging ? 1.1F : 0.6F)) % 64;
            for (int at = 0; at < full; ) {
                int u = (at + 64 - flow) % 64;
                int w = Math.min(full - at, 64 - u);
                g.blit(TEX, TUBE_X + at, TUBE_Y, u, raging ? 90 : 78, w, TUBE_H, 256, 256);
                at += w;
            }
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        g.blit(TEX, 0, 0, 0, HIGH, WIDE, 38, 256, 256);
        g.disableScissor();
        // the eye
        float look = Mth.sin(time * 0.05F) * 1.6F + Mth.sin(time * 0.021F + 1.0F) * 1.8F;
        int lx = Math.round(struck > 0.0F ? 0.0F : look);
        int ly = Math.round(struck > 0.0F ? 0.0F : Mth.sin(time * 0.033F) * 1.2F);
        int cx = WIDE / 2;
        g.blit(TEX, cx - 12, -3, 0, 116, 24, 24, 256, 256);
        g.blit(TEX, cx - 4 + lx, 5 + ly, struck > 0.3F || raging ? 34 : 24, 116, 8, 8, 256, 256);
        float blink = time % 74.0F;
        if (blink < 5.0F && struck <= 0.0F) {
            g.blit(TEX, cx - 12, -3, 48, 116, 24, 24, 256, 256);
        }
        pose.popPose();
        var font = mc.font;
        var name = event.getBossEvent().getName();
        int alpha = Mth.clamp((int) (255 * Mth.clamp((s.since - 8.0F) / 8.0F, 0.0F, 1.0F)), 5, 255);
        int nameWide = font.width(name);
        int nx = g.guiWidth() / 2 - nameWide / 2;
        int ny = y + HIGH - 4;
        g.drawString(font, name, nx, ny, alpha << 24 | (raging ? 0xFF6A6A : 0xF2B8BE), true);
        RenderSystem.disableBlend();
    }
}
