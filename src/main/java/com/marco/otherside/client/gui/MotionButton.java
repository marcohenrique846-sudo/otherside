package com.marco.otherside.client.gui;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * 1.97.0: the button of the mod's menus, in place of the game's grey one: a dark plate tinted with the menu's colour
 * ({@link ScreenMotion#accent}) that rises and lights up under the mouse on a spring, a line growing out from its middle and
 * a strip of light crossing it, sinks when pressed and throws a few sparks. Built like {@link Button#builder}.
 */
public class MotionButton extends Button {

    private boolean was;
    private long overAt;
    private final Object hover = new Object();
    private final Object press = new Object();

    protected MotionButton(Button.Builder builder) {
        super(builder);
    }

    public static Button.Builder builder(Component message, Button.OnPress press) {
        return new Builder(message, press);
    }

    private static final class Builder extends Button.Builder {
        Builder(Component message, Button.OnPress press) {
            super(message, press);
        }

        @Override
        public Button build() {
            return this.build(MotionButton::new);
        }
    }

    @Override
    public void onPress() {
        Motion.kick(this.press, 26.0F);
        Motion.burstFrom(this.getX(), this.getY(), this.getWidth(), this.getHeight(), ScreenMotion.accent(Minecraft.getInstance().screen), 12);
        super.onPress();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean on = this.active && this.isHoveredOrFocused();
        if (on && !this.was) {
            this.overAt = Util.getMillis();
        }
        this.was = on;
        float lit = Motion.hover(this.hover, on);
        float sink = Motion.spring(this.press, 0.0F, 0.0F, 420.0F, 20.0F);
        int accent = ScreenMotion.accent(Minecraft.getInstance().screen);
        plate(g, this::label, this.getX(), this.getY(), this.getWidth(), this.getHeight(), accent, this.active, false,
                lit, sink, (Util.getMillis() - this.overAt) / 520.0F, this.alpha);
    }

    /** What is written on the plate. */
    protected void label(GuiGraphics g, int color, float lit) {
        written(this.getMessage(), this.getX(), this.getY(), this.getWidth(), this.getHeight()).draw(g, color, lit);
    }

    /** What a plate has on it. */
    public interface Label {
        void draw(GuiGraphics g, int color, float lit);
    }

    /** A text in the middle of the plate, smaller if it does not fit. */
    public static Label written(Component message, int x, int y, int w, int h) {
        return (g, color, lit) -> {
            Font font = Minecraft.getInstance().font;
            int textW = font.width(message);
            float fit = Math.min(1.0F, (w - 8) / (float) Math.max(1, textW));
            g.pose().pushPose();
            g.pose().translate(x + w / 2.0F, y + h / 2.0F, 0.0F);
            g.pose().scale(fit, fit, 1.0F);
            g.drawString(font, message, -textW / 2, -4, color, true);
            g.pose().popPose();
        };
    }

    /** The plate itself, for the menus that draw their own buttons. {@code lit}: how far under the mouse; {@code sweep}: the light's way across. */
    public static void plate(GuiGraphics g, Label label, int x, int y, int w, int h, int accent, boolean active, boolean chosen,
                             float lit, float sink, float sweep, float alpha) {
        float cx = x + w / 2.0F;
        float cy = y + h / 2.0F;
        float scale = 1.0F + 0.025F * lit - 0.05F * Mth.clamp(sink, -1.0F, 1.0F);
        g.pose().pushPose();
        g.pose().translate(cx, cy - lit * 1.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
        float light = Mth.clamp(lit, 0.0F, 1.0F);
        if (lit > 0.01F) {
            Motion.glow(g, cx, cy, w * 0.62F, h * 1.5F, Motion.alpha(0.22F * light * alpha, accent));
        }
        int dark = Motion.mix(0xFF0B0A10, 0xFF000000 | accent, active ? 0.10F + 0.10F * light + (chosen ? 0.18F : 0.0F) : 0.03F);
        int body = Motion.mix(0xFF15131C, 0xFF000000 | accent, active ? 0.18F + 0.16F * light + (chosen ? 0.22F : 0.0F) : 0.05F);
        g.fill(x, y + 1, x + w, y + h - 1, Motion.alpha(alpha, 0x000000));
        g.fill(x + 1, y, x + w - 1, y + h, Motion.alpha(alpha, 0x000000));
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, Motion.alpha(alpha, body), Motion.alpha(alpha, dark));
        int edge = Motion.mix(Motion.alpha(alpha * (active ? 0.45F : 0.15F), accent), Motion.alpha(alpha, accent), chosen ? 1.0F : light);
        g.fill(x + 1, y, x + w - 1, y + 1, edge);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, edge);
        g.fill(x, y + 1, x + 1, y + h - 1, edge);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, edge);
        if (active) {
            float half = (w - 8) / 2.0F * light;
            if (half > 0.5F) { // a line growing out from the middle
                Motion.across(g, cx - half, y + h - 3, cx, y + h - 2, accent & 0xFFFFFF, Motion.alpha(alpha, accent));
                Motion.across(g, cx, y + h - 3, cx + half, y + h - 2, Motion.alpha(alpha, accent), accent & 0xFFFFFF);
            }
            if (light > 0.0F) {
                Motion.sheen(g, x + 1, y + 1, w - 2, h - 2, sweep, 0.35F * alpha, 0xFFFFFF);
            }
            if (chosen) {
                Motion.runner(g, x, y, w, h, Motion.time() * 0.3F, 40.0F, 0xFFFFFF, 0.7F * alpha);
            }
        }
        int ink = !active ? 0x6E6878 : chosen ? 0xFFFFFF : Motion.mix(0xFFDCD4E8, 0xFFFFFFFF, light) & 0xFFFFFF;
        if (alpha > 0.05F) { // (the game draws text nearly clear as if it were solid)
            label.draw(g, Motion.alpha(alpha, ink), light);
        }
        g.pose().popPose();
    }
}
