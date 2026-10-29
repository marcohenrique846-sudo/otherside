package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.sound.BossMusicController;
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
 * The Agent B-75's own health bar: the user's frame with lightning roots, its title (a little smaller than in the
 * intro) above it with the lightning flashing to the beat of its theme, and an electric fill (red once enraged) with
 * a white trail of the health just lost. Replaces the vanilla bar for its boss event.
 */
public final class AgentBossBar {

    public static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/agent_b75_bar.png");
    public static final int FRAME_W = 929;
    public static final int FRAME_H = 204;
    /** The empty slot inside the frame, where the health shows (frame pixels). */
    private static final int SLOT_X0 = 94, SLOT_X1 = 856, SLOT_Y0 = 77, SLOT_Y1 = 113;
    /** The title's size as a fraction of the bar's width. */
    private static final float TITLE_WIDTH = 0.6F;
    /** Vanilla's first boss bar goes this far down the screen. */
    private static final int FIRST_BAR_Y = 12;

    private static final Map<UUID, float[]> TRAIL = new HashMap<>();

    private AgentBossBar() {
    }

    public static boolean isAgent(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.agent_b75");
    }

    public static int width(int screenWidth) {
        return Math.min(220, screenWidth - 40);
    }

    /** Where the title sits above the bar, for the first bar on a screen {@code screenWidth} wide: {cx, cy, w, h}. */
    public static float[] titleRect(int screenWidth) {
        return titleRect(screenWidth, FIRST_BAR_Y);
    }

    private static float[] titleRect(int screenWidth, int barY) {
        float w = width(screenWidth) * TITLE_WIDTH;
        CutsceneKind kind = CutsceneKind.AGENT_B75;
        float h = w * kind.titleHeight / kind.titleWidth;
        return new float[]{screenWidth / 2.0F, barY - 10 + h / 2.0F, w, h};
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isAgent(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float time = (mc.level == null ? 0 : mc.level.getGameTime()) + partial;
        int screenW = g.guiWidth();
        float[] title = titleRect(screenW, event.getY());
        int bw = width(screenW);
        int bh = Math.round(bw * FRAME_H / (float) FRAME_W);
        int bx = (screenW - bw) / 2;
        int by = Math.round(title[1] + title[3] / 2.0F - bh * 0.32F);
        boolean enraged = event.getBossEvent().getColor() == BossEvent.BossBarColor.RED;
        float beat = BossMusicController.agentBeat(time, partial);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // the health, under the frame: dark slot, the trail of what was just lost, the electric fill
        float sx0 = bx + bw * SLOT_X0 / (float) FRAME_W, sx1 = bx + bw * SLOT_X1 / (float) FRAME_W;
        float sy0 = by + bh * SLOT_Y0 / (float) FRAME_H, sy1 = by + bh * SLOT_Y1 / (float) FRAME_H;
        int x0 = Math.round(sx0), x1 = Math.round(sx1), y0 = Math.round(sy0), y1 = Math.round(sy1);
        g.fill(x0, y0, x1, y1, 0x70080A10); // see-through where empty
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        float[] trail = TRAIL.computeIfAbsent(event.getBossEvent().getId(), id -> new float[]{progress, 0.0F});
        if (progress >= trail[0]) {
            trail[0] = progress;
            trail[1] = 0.0F;
        } else if (++trail[1] > 30.0F) {
            trail[0] = Math.max(progress, trail[0] - 0.006F); // after a moment it catches up
        }
        int fill = x0 + Math.round((x1 - x0) * progress);
        int lost = x0 + Math.round((x1 - x0) * trail[0]);
        if (lost > fill) {
            g.fill(fill, y0, lost, y1, 0xC0F0F0F0);
        }
        if (fill > x0) {
            int top = enraged ? 0xFFFF6A50 : 0xFF6FE0FF;
            int bottom = enraged ? 0xFF7A0C0C : 0xFF0B4F9A;
            g.fillGradient(x0, y0, fill, y1, top & 0xE8FFFFFF, bottom & 0xE8FFFFFF);
            // a light running along it, and the edge crackling on the beat
            int band = Math.max(6, (x1 - x0) / 8);
            int at = x0 + Math.floorMod((int) (time * 3.0F), Math.max(1, x1 - x0 + band)) - band;
            int b0 = Math.max(x0, at), b1 = Math.min(fill, at + band);
            if (b1 > b0) {
                g.fill(b0, y0, b1, y1, 0x30FFFFFF);
            }
            int edge = (int) (90 + 165 * beat);
            g.fill(fill - 1, y0, fill + 1, y1, (edge << 24) | 0xFFFFFF);
            g.fill(x0, y0, fill, y0 + 1, 0x60FFFFFF);
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        // the frame's smoke and roots are soft: blended (after setColor's flush, which switches blending off)
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(FRAME, bx, by, bw, bh, 0.0F, 0.0F, FRAME_W, FRAME_H, FRAME_W, FRAME_H);
        // the title on top, its lightning on the beat
        CutsceneKind kind = CutsceneKind.AGENT_B75;
        ElectricTitle.draw(g, kind.title, kind.titleWidth, kind.titleHeight, title[0], title[1], title[2], title[3],
                1.0F, time, beat, 1.0F);
        RenderSystem.disableBlend();
        event.setIncrement(by + bh - event.getY() + 6);
    }
}
