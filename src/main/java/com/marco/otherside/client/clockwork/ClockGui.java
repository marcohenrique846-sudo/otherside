package com.marco.otherside.client.clockwork;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import com.marco.otherside.client.gui.Motion;

/** 1.94.0: the look of the clockwork's screens: boards in a brass frame, dark places let into the wood, a dial. */
final class ClockGui {

    static final int CREAM = 0xFFF6E8C8;
    static final int DIM = 0xFFC9AE80;
    static final int GOOD = 0xFFBFE58A;
    static final int BAD = 0xFFFF9A78;
    static final int INK = 0xFF3A2418;
    static final int BRASS = 0xFFCF9F45;
    static final int BRASS_LIGHT = 0xFFF7D486;
    static final int BRASS_DARK = 0xFF8A5B26;

    private ClockGui() {
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF1E120C);
        for (int i = 0; i < h; i += 12) { // the boards, each lit above and shaded below, their ends set apart
            int to = Math.min(h, i + 12);
            g.fill(x, y + i, x + w, y + to, (i / 12) % 2 == 0 ? 0xFF6E4A30 : 0xFF69452C);
            g.fill(x, y + i, x + w, y + i + 1, 0xFF835B3B);
            g.fill(x, y + to - 1, x + w, y + to, 0xFF4A2D1E);
            int joint = x + 24 + i * 7 % (w - 48);
            g.fill(joint, y + i, joint + 1, y + to, 0xFF4A2D1E);
            g.fill(x + 10 + i * 5 % 60, y + i + 4, x + 38 + i * 5 % 60, y + i + 5, 0xFF5E3D28);
            g.fill(x + w - 70 + i * 3 % 30, y + i + 7, x + w - 34 + i * 3 % 30, y + i + 8, 0xFF5E3D28);
        }
        g.fill(x, y, x + w, y + 1, BRASS_LIGHT);
        g.fill(x, y + 1, x + w, y + 3, BRASS);
        g.fill(x, y + h - 3, x + w, y + h - 1, BRASS);
        g.fill(x, y + h - 1, x + w, y + h, BRASS_DARK);
        g.fill(x, y + 1, x + 1, y + h, BRASS_LIGHT);
        g.fill(x + 1, y + 3, x + 3, y + h - 3, BRASS);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 3, BRASS);
        g.fill(x + w - 1, y + 1, x + w, y + h, BRASS_DARK);
        g.fill(x + 3, y + 3, x + w - 3, y + 4, 0x60000000);
        // the lamp's light wandering over the brass, and dust in it
        float time = Motion.time();
        Motion.sheen(g, x + 1, y, w - 2, 3, Mth.frac(time * 0.16F) * 1.6F - 0.3F, 0.55F, 0xFFFFE8);
        Motion.sheen(g, x + 1, y + h - 3, w - 2, 3, Mth.frac(time * 0.16F + 0.5F) * 1.6F - 0.3F, 0.4F, 0xFFFFE8);
        Motion.glow(g, x + w * (0.5F + 0.3F * Mth.sin(time * 0.5F)), y + 14, w * 0.5F, 44.0F, 0x1AFFD890);
        Motion.motes(g, x + 4, y + 4, x + w - 4, y + h - 4, 16, 6.0F, x + w / 2.0F, y + h / 2.0F, 0.30F, 0xFFE9B0, 0xFFD27A);
        for (int i = 0; i < 4; i++) { // a plate and a rivet at each corner
            int cx = (i & 1) == 0 ? x : x + w - 8;
            int cy = i < 2 ? y : y + h - 8;
            g.fill(cx, cy, cx + 8, cy + 8, BRASS);
            g.fill(cx, cy, cx + 8, cy + 1, BRASS_LIGHT);
            g.fill(cx, cy + 7, cx + 8, cy + 8, BRASS_DARK);
            g.fill(cx + 3, cy + 3, cx + 5, cy + 5, BRASS_DARK);
            g.fill(cx + 3, cy + 3, cx + 4, cy + 4, 0xFFFFF0C0);
        }
    }

    /** A place let into the wood, 18 by 18, its corner at (x - 1, y - 1). */
    static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF2A1810);
        g.fill(x, y + 16, x + 17, y + 17, 0xFF8E6542);
        g.fill(x + 16, y, x + 17, y + 17, 0xFF8E6542);
        g.fill(x, y, x + 16, y + 16, 0xFF3E281B);
        g.fill(x, y, x + 16, y + 2, 0xFF33200F);
    }

    static void inventory(GuiGraphics g, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slot(g, x + 8 + col * 18, y + 84 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            slot(g, x + 8 + col * 18, y + 142);
        }
    }

    /** A groove that fills with brass from its left. */
    static void bar(GuiGraphics g, int x, int y, int w, int h, float part, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF2A1810);
        g.fill(x, y, x + w, y + h, 0xFF3E281B);
        int to = x + Math.round(w * Mth.clamp(part, 0.0F, 1.0F));
        if (to > x) {
            g.fill(x, y, to, y + h, color);
            g.fill(x, y, to, y + 1, 0x60FFFFFF);
            g.fill(x, y + h - 1, to, y + h, 0x50000000);
        }
    }

    private static void disc(GuiGraphics g, int cx, int cy, float r, int color) {
        for (int dy = (int) -r; dy <= r; dy++) {
            int half = Math.round(Mth.sqrt(Math.max(0.0F, r * r - dy * dy)));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    /** A dial: 0, 1, 2, 4 and 8 round it, a red line at what is needed, a needle at what there is. */
    static void dial(GuiGraphics g, int cx, int cy, float has, float needs) {
        // (the needle swings to its number and past it, and quivers a little there)
        has = Math.max(0.0F, Motion.spring("clock.dial", 0.0F, has, 60.0F, 6.0F)) + (has > 0.0F ? 0.02F * has * Mth.sin(Motion.time() * 23.0F) : 0.0F);
        disc(g, cx, cy, 16.0F, 0xFF2A1810);
        disc(g, cx, cy, 15.0F, BRASS_DARK);
        disc(g, cx - 1, cy - 1, 14.0F, BRASS_LIGHT);
        disc(g, cx, cy, 13.5F, BRASS);
        disc(g, cx, cy, 12.0F, 0xFFB9A078);
        disc(g, cx, cy + 1, 11.0F, 0xFFF1E4C4);
        for (float t : new float[]{0.0F, 1.0F, 2.0F, 4.0F, 8.0F}) {
            hand(g, cx, cy, turn(t), 9.0F, 11.0F, INK);
        }
        hand(g, cx, cy, turn(needs), 6.0F, 11.0F, 0xFFC4342C);
        hand(g, cx, cy, turn(has), 0.0F, 9.0F, INK);
        disc(g, cx, cy, 1.6F, BRASS_DARK);
    }

    /** Each doubling is as far round as the one before. */
    private static float turn(float torque) {
        float k = torque <= 0.0F ? 0.0F : torque < 1.0F ? torque * 0.25F : 0.25F + 0.25F * (float) (Math.log(torque) / Math.log(2.0D));
        return (-135.0F + 270.0F * Mth.clamp(k, 0.0F, 1.0F)) * Mth.DEG_TO_RAD;
    }

    private static void hand(GuiGraphics g, int cx, int cy, float a, float from, float to, int color) {
        for (float r = from; r <= to; r += 0.5F) {
            int px = cx + Math.round(Mth.sin(a) * r);
            int py = cy - Math.round(Mth.cos(a) * r);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }
}
