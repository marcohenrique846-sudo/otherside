package com.marco.otherside.client.energy;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The look of the technology screens (Solar Panel, Electric Furnace): a dark steel-blue panel with a faint grid, cyan
 * neon edges and corner brackets, circuit traces with blinking nodes, a scan line sweeping down; dark slots rimmed in
 * cyan; segmented LED bars that glow; text in cyan.
 */
public final class TechGui {

    public static final int TEXT = 0xFF8FF6FF;
    public static final int TEXT_DIM = 0xFF5F98A8;
    public static final int TEXT_OK = 0xFF6AFFA0;
    public static final int TEXT_WARN = 0xFFFF6A5A;
    public static final int TEXT_GOLD = 0xFFFFD86A;
    public static final int TEXT_MAGIC = 0xFFE07AFF;
    public static final int NEON = 0xFF2EE6FF;
    public static final int NEON_DIM = 0xFF136A7C;
    private static final int BG_TOP = 0xFF132232;
    private static final int BG_BOTTOM = 0xFF0A121C;

    private TechGui() {
    }

    /** Milliseconds-based time in ticks (runs while the game is paused too). */
    public static float time() {
        return (Util.getMillis() % 3_600_000L) / 50.0F;
    }

    /** The panel: shadow, gradient, grid, neon frame with corner brackets, circuit traces, the scan line. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        float time = time();
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x90000000);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF04080C);
        g.fillGradient(x, y, x + w, y + h, BG_TOP, BG_BOTTOM);
        for (int gx = x + 8; gx < x + w; gx += 8) {
            g.fill(gx, y + 1, gx + 1, y + h - 1, 0x0E40D8F0);
        }
        for (int gy = y + 8; gy < y + h; gy += 8) {
            g.fill(x + 1, gy, x + w - 1, gy + 1, 0x0E40D8F0);
        }
        // light wandering behind the grid, motes of charge rising
        Motion.glow(g, x + w * (0.5F + 0.34F * Mth.sin(time * 0.021F)), y + h * (0.4F + 0.25F * Mth.cos(time * 0.017F)), w * 0.42F, h * 0.42F, 0x1E2EE6FF);
        Motion.motes(g, x + 3, y + 3, x + w - 3, y + h - 3, 18, 9.0F, x + w / 2.0F, y + h / 2.0F, 0.35F, 0x66F0FF, 0x2EB0FF);
        // frame: a dim line all round, bright brackets at the corners
        g.renderOutline(x, y, w, h, NEON_DIM);
        int b = 10;
        int pulse = (int) (180 + 75 * Mth.sin(time * 0.12F));
        int bright = pulse << 24 | (NEON & 0xFFFFFF);
        g.fill(x, y, x + b, y + 2, bright);
        g.fill(x, y, x + 2, y + b, bright);
        g.fill(x + w - b, y, x + w, y + 2, bright);
        g.fill(x + w - 2, y, x + w, y + b, bright);
        g.fill(x, y + h - 2, x + b, y + h, bright);
        g.fill(x, y + h - b, x + 2, y + h, bright);
        g.fill(x + w - b, y + h - 2, x + w, y + h, bright);
        g.fill(x + w - 2, y + h - b, x + w, y + h, bright);
        // a light running round the frame, and the scan line sweeping down with its trail
        Motion.runner(g, x, y, w, h, time * 0.006F, 60.0F, 0x9AF6FF, 0.9F);
        float sy = y + 2 + Mth.positiveModulo(time * 0.9F, h - 4);
        Motion.box(g, x + 2, sy, x + w - 2, sy + 1, 0x3066F0FF);
        for (int i = 1; i < 7 && sy - i * 2 > y + 2; i++) {
            Motion.box(g, x + 2, sy - i * 2, x + w - 2, sy - i * 2 + 2, 0x12 - i * 2 << 24 | 0x66F0FF);
        }
    }

    /** A circuit trace from ({@code x1}, {@code y}) right to {@code x2}, then down to {@code y2}, a node blinking at the end. */
    public static void trace(GuiGraphics g, int x1, int y, int x2, int y2, int phase) {
        g.fill(x1, y, x2, y + 1, 0x6036C8E0);
        g.fill(x2, Math.min(y, y2), x2 + 1, Math.max(y, y2) + 1, 0x6036C8E0);
        boolean on = ((int) (time() / 6.0F) + phase) % 4 != 0;
        g.fill(x2 - 1, y2 - 1, x2 + 2, y2 + 2, on ? NEON : NEON_DIM);
        // a spark running along the trace
        int len = Math.abs(x2 - x1) + Math.abs(y2 - y);
        if (len > 0) {
            int at = (int) (time() * 0.8F + phase * 7) % len;
            int px = at < Math.abs(x2 - x1) ? x1 + (x2 > x1 ? at : -at) : x2;
            int py = at < Math.abs(x2 - x1) ? y : y + (y2 > y ? 1 : -1) * (at - Math.abs(x2 - x1));
            g.fill(px, py, px + 1, py + 1, 0xFFC8FFFF);
        }
    }

    /** A slot (around the 16x16 item at {@code x}, {@code y}): dark well, cyan rim, brighter corners. */
    public static void slot(GuiGraphics g, int x, int y, int accent) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF1A4A58);
        g.fill(x, y, x + 16, y + 16, 0xFF070D14);
        g.fill(x, y, x + 16, y + 1, 0xFF04080C);
        g.fill(x, y, x + 1, y + 16, 0xFF04080C);
        g.fill(x - 1, y - 1, x + 2, y, accent);
        g.fill(x - 1, y - 1, x, y + 2, accent);
        g.fill(x + 14, y + 16, x + 17, y + 17, accent);
        g.fill(x + 16, y + 14, x + 17, y + 17, accent);
    }

    /** An empty slot's hint: the item, faded into the dark. */
    public static void ghost(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderFakeItem(stack, x, y);
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        g.fill(x, y, x + 16, y + 16, 0xB0070D14);
        g.pose().popPose();
    }

    /**
     * A segmented LED bar, filled {@code fill} (0..1), the lit segments from {@code low} to {@code high} colour along
     * it, glowing; vertical bars fill from the bottom.
     */
    public static void ledBar(GuiGraphics g, int x, int y, int w, int h, float fill, int low, int high, boolean vertical) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF1A4A58);
        g.fill(x, y, x + w, y + h, 0xFF05090E);
        int length = vertical ? h : w;
        int segments = length / 3;
        // (it climbs to its number a segment at a time when the menu opens, and follows it after)
        fill = Motion.ease("led." + x + "." + y, 0.0F, Mth.clamp(fill, 0.0F, 1.0F), 6.0F);
        int lit = Math.round(segments * fill);
        for (int i = 0; i < segments; i++) {
            int color = i < lit ? lerp(low, high, segments <= 1 ? 1.0F : i / (float) (segments - 1)) : 0xFF101C26;
            float wave = Mth.sin(time() * 0.22F - i * 0.5F);
            if (i < lit && wave > 0.75F) {
                color = lerp(color, 0xFFFFFFFF, (wave - 0.75F) * 1.6F); // a pulse running up what is lit
            }
            if (vertical) {
                int sy = y + h - 1 - i * 3 - 2;
                g.fill(x + 1, sy, x + w - 1, sy + 2, color);
            } else {
                int sx = x + 1 + i * 3;
                g.fill(sx, y + 1, sx + 2, y + h - 1, color);
            }
        }
        if (lit > 0) {
            // the glow around what is lit
            int glow = 0x30000000 | (lerp(low, high, lit / (float) segments) & 0xFFFFFF);
            if (vertical) {
                g.fill(x - 2, y + h - lit * 3, x + w + 2, y + h, glow);
            } else {
                g.fill(x, y - 2, x + lit * 3, y + h + 2, glow);
            }
        }
    }

    /** A thin glowing divider with a label at its left. */
    public static void divider(GuiGraphics g, Font font, Component label, int x, int y, int w) {
        int tw = font.width(label);
        g.drawString(font, label, x, y - 4, TEXT_DIM, false);
        g.fillGradient(x + tw + 4, y, x + w, y + 1, 0x8036C8E0, 0x8036C8E0);
        g.fill(x + w - 1, y - 1, x + w, y + 2, NEON);
    }

    /** Text at three-quarter size in {@code width}: one that is longer slides to its end and back, resting at each. */
    public static void small(GuiGraphics g, Font font, String text, int x, int y, int width, int color) {
        float over = font.width(text) * 0.75F - width;
        float slide = 0.0F;
        if (over > 0.0F) {
            slide = com.marco.otherside.client.gui.Motion.slide(over);
            com.marco.otherside.client.gui.Motion.clip(g, x, y - 1, x + width, y + 8);
        }
        g.pose().pushPose();
        g.pose().translate(x - slide, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
        if (over > 0.0F) {
            g.disableScissor();
        }
    }

    public static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = Math.min(r, (int) Math.floor(Math.sqrt(r * r - dy * dy + r * 0.8F)));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    public static int lerp(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
        int gr = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }
}
