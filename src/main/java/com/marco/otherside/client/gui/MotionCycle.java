package com.marco.otherside.client.gui;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** 1.97.0: a {@link MotionButton} that goes round a few values: its name on the left, the value on the right rolling to the next, a dot for each below. */
public class MotionCycle<T> extends MotionButton {

    private final Component name;
    private final List<T> values;
    private final Function<T, Component> label;
    private final Function<T, Component> tip;
    private int at;
    private int from;
    private int way = 1;
    private long turnedAt;

    public MotionCycle(int x, int y, int w, int h, Component name, List<T> values, T value, Function<T, Component> label, Function<T, Component> tip, Consumer<T> set) {
        super(new net.minecraft.client.gui.components.Button.Builder(name, b -> {
            MotionCycle<T> self = MotionCycle.cast(b);
            self.turn(Screen.hasShiftDown() ? -1 : 1);
            set.accept(self.values.get(self.at));
        }).bounds(x, y, w, h));
        this.name = name;
        this.values = values;
        this.label = label;
        this.tip = tip;
        this.at = Math.max(0, values.indexOf(value));
        this.from = this.at;
        this.say();
    }

    @SuppressWarnings("unchecked")
    private static <T> MotionCycle<T> cast(net.minecraft.client.gui.components.Button b) {
        return (MotionCycle<T>) b;
    }

    private void turn(int way) {
        this.from = this.at;
        this.way = way;
        this.at = Math.floorMod(this.at + way, this.values.size());
        this.turnedAt = Util.getMillis();
        this.say();
    }

    private void say() {
        // (what is read aloud; the plate draws the two halves itself)
        this.setMessage(CommonComponents.optionNameValue(this.name, this.label.apply(this.values.get(this.at))));
        this.setTooltip(Tooltip.create(this.tip.apply(this.values.get(this.at))));
    }

    @Override
    protected void label(GuiGraphics g, int color, float lit) {
        Font font = Minecraft.getInstance().font;
        int accent = ScreenMotion.accent(Minecraft.getInstance().screen);
        int x = this.getX() + 8;
        int y = this.getY() + (this.getHeight() - 8) / 2;
        g.drawString(font, this.name, x, y, color, true);
        float t = Motion.out((Util.getMillis() - this.turnedAt) / 220.0F);
        int right = this.getX() + this.getWidth() - 8;
        for (int k = 0; k < 2; k++) {
            boolean now = k == 1;
            float a = now ? t : 1.0F - t;
            if (a < 0.04F) {
                continue;
            }
            Component text = this.label.apply(this.values.get(now ? this.at : this.from));
            g.pose().pushPose();
            g.pose().translate(0.0F, now ? (1.0F - t) * 9.0F * this.way : -t * 9.0F * this.way, 0.0F);
            g.drawString(font, text, right - font.width(text), y, Motion.alpha(a, Motion.mix(0xFF000000 | accent, 0xFFFFFFFF, 0.25F + 0.5F * lit)), true);
            g.pose().popPose();
        }
        // the dots: how many values there are, and which it is
        int n = this.values.size();
        float dot = this.getX() + this.getWidth() / 2.0F - (n - 1) * 3.0F;
        float mark = Motion.spring(this, this.at, this.at, 380.0F, 22.0F);
        for (int i = 0; i < n; i++) {
            Motion.box(g, dot + i * 6 - 1, this.getY() + this.getHeight() - 4, dot + i * 6 + 1, this.getY() + this.getHeight() - 2, 0x50FFFFFF);
        }
        Motion.box(g, dot + mark * 6 - 1.5F, this.getY() + this.getHeight() - 4.5F, dot + mark * 6 + 1.5F, this.getY() + this.getHeight() - 1.5F, 0xFF000000 | accent);
    }
}
