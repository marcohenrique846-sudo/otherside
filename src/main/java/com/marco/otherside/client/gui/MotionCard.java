package com.marco.otherside.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** 1.97.0: the body of the cards that lie on the F6 screen's pages: it comes in turning up, lifts on a spring under the mouse, and is lit while what it tells of is had. */
public final class MotionCard {

    private MotionCard() {
    }

    /**
     * Draws a card's body and leaves the pose on it (pop it after what is written on it): {@code in} how far it has come in (a little past 1 on
     * the way), {@code had} whether it is lit, {@code over} whether the mouse is on it. Returns how far it is lifted.
     */
    public static float begin(GuiGraphics g, Object key, int x, int y, int w, int h, int body, int accent, boolean had, boolean over, float in) {
        float lift = Motion.spring(key + ".lift", 0.0F, over ? 1.0F : 0.0F, 280.0F, 15.0F);
        float shake = Motion.spring(key + ".shake", 0.0F, 0.0F, 900.0F, 12.0F);
        float lit = Mth.clamp(lift, 0.0F, 1.0F);
        float cx = x + w / 2.0F;
        float cy = y + h / 2.0F;
        float time = Motion.time();
        g.pose().pushPose();
        g.pose().translate(cx + shake, cy + (1.0F - Math.min(1.0F, in)) * 18.0F - lift * 3.5F, 0.0F);
        // it leans a little to the side the mouse is on
        float side = Motion.ease(key + ".side", 0.0F, over ? Mth.clamp((Motion.mouseX() - cx) / (w / 2.0F), -1.0F, 1.0F) : 0.0F, 12.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * 1.4F));
        float s = (0.86F + 0.14F * in) * (1.0F + 0.028F * lift);
        g.pose().scale(s, s, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
        Motion.glow(g, cx, cy + 6.0F + 4.0F * lit, w * 0.62F, h * 0.85F, Motion.alpha(0.35F + 0.15F * lit, 0x000000));
        if (lit > 0.01F || had) {
            float breath = had ? 0.10F + 0.04F * Mth.sin(time * 2.0F + x * 0.05F + y * 0.03F) : 0.0F;
            Motion.glow(g, cx, cy, w * 0.68F, h * 1.0F, Motion.alpha(breath + 0.22F * lit, accent));
        }
        g.fill(x, y, x + w, y + h, body);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, Motion.alpha(0.05F + 0.10F * lit, accent), Motion.alpha(had ? 0.10F : 0.02F, accent));
        // the light at its heart follows the mouse
        if (lit > 0.01F) {
            float gx = Mth.clamp(Motion.mouseX(), x + 24, x + w - 24);
            Motion.glow(g, gx, cy, 24.0F, h * 0.5F, Motion.alpha(0.20F * lit, accent));
        }
        float bar = had ? h : h * (0.35F + 0.65F * lit);
        Motion.box(g, x, cy - bar / 2.0F, x + 3, cy + bar / 2.0F, had ? 0xFF000000 | accent : Motion.alpha(0.35F + 0.65F * lit, accent));
        g.renderOutline(x, y, w, h, Motion.alpha((had ? 0.6F : 0.25F) + 0.35F * lit, accent));
        float sweep = Motion.ease(key + ".sweep", 0.0F, over ? 1.0F : 0.0F, over ? 4.5F : 40.0F);
        Motion.sheen(g, x + 1, y + 1, w - 2, h - 2, sweep, over ? 0.30F : 0.0F, 0xFFFFFF);
        if (had) {
            Motion.runner(g, x, y, w, h, time * 0.11F + (x + y) * 0.003F, 46.0F, Motion.mix(0xFF000000 | accent, 0xFFFFFFFF, 0.45F) & 0xFFFFFF, 0.85F);
        }
        return lift;
    }

    /** A small button on a card, its text at three quarters: {@code calls}, it breathes to be seen. Returns whether the mouse is on it. */
    public static boolean button(GuiGraphics g, Object key, String text, int x, int y, int w, int h, int accent, boolean active, boolean calls, int mouseX, int mouseY) {
        boolean hot = active && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        float lit = Motion.hover(key + ".lit", hot);
        float sink = Motion.spring(key + ".sink", 0.0F, 0.0F, 500.0F, 18.0F);
        float sweep = Motion.ease(key + ".sweep", 0.0F, hot ? 1.0F : 0.0F, hot ? 4.5F : 40.0F);
        if (active && calls) {
            Motion.glow(g, x + w / 2.0F, y + h / 2.0F, w * 0.56F, h * 1.1F, Motion.alpha((0.16F + 0.10F * Mth.sin(Motion.time() * 4.0F)) * (1.0F - lit * 0.5F), accent));
        }
        var font = net.minecraft.client.Minecraft.getInstance().font;
        MotionButton.plate(g, (gg, color, light) -> {
            int textW = font.width(text);
            float fit = Math.min(0.75F, (w - 6) / (float) Math.max(1, textW));
            gg.pose().pushPose();
            gg.pose().translate(x + w / 2.0F, y + h / 2.0F, 0.0F);
            gg.pose().scale(fit, fit, 1.0F);
            gg.pose().translate(-textW / 2.0F, -3.5F, 0.0F);
            gg.drawString(font, text, 0, 0, color, false);
            gg.pose().popPose();
        }, x, y, w, h, accent, active, false, lit, sink, sweep, 1.0F);
        return hot;
    }
}
