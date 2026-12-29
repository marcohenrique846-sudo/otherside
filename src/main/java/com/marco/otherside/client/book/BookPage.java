package com.marco.otherside.client.book;

import com.marco.otherside.client.gui.Motion;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * One page of the Adventure Book while it is drawn: where its writing goes, the hand that writes it (letter after letter,
 * the drawings from corner to corner) and what on it can be clicked.
 */
final class BookPage {

    static final int INK = 0xFF43230F;
    static final int SOFT = 0xFF86592F;
    static final int RED = 0xFF9A2A14;
    static final int GREEN = 0xFF2C6A22;
    static final int BLUE = 0xFF2B4A78;

    /** What can be clicked: where, and what then happens. */
    record Hit(float x0, float y0, float x1, float y1, Runnable act) {
    }

    final GuiGraphics g;
    final Font font = Minecraft.getInstance().font;
    /** Where the writing goes. */
    final int x;
    final int y;
    final int w;
    final int h;
    final int mouseX;
    final int mouseY;
    final boolean right;
    /** Milliseconds since the page began to be written. */
    final long since;
    /** The size of the small writing. */
    final float small;
    private final List<Hit> hits;
    private int drawn;

    BookPage(GuiGraphics g, int x, int y, int w, int h, boolean right, int mouseX, int mouseY, long since, List<Hit> hits) {
        this.g = g;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.right = right;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.since = since + (right ? -140L : 0L); // (the right page is written a little after the left)
        this.small = w >= 200 ? 0.875F : 0.75F;
        this.hits = hits;
    }

    int bottom() {
        return this.y + this.h - 11; // (the page's number below)
    }

    boolean over(float x0, float y0, float x1, float y1) {
        return this.mouseX >= x0 && this.mouseX < x1 && this.mouseY >= y0 && this.mouseY < y1;
    }

    void hit(float x0, float y0, float x1, float y1, Runnable act) {
        this.hits.add(new Hit(x0, y0, x1, y1, act));
    }

    /** How far the page's next thing has come in, 0 to 1 with a little too much on the way. */
    float next() {
        return this.appear(this.drawn++);
    }

    float appear(int n) {
        float t = Mth.clamp((this.since - 40.0F - n * 45.0F) / 320.0F, 0.0F, 1.0F);
        float u = t - 1.0F;
        return 1.0F + 2.6F * u * u * u + 1.6F * u * u;
    }

    /** How far a hand that begins at the page's top would have drawn what is at {@code py}. */
    float written(float px, float py) {
        return Mth.clamp((this.since - 60.0F - Math.max(0.0F, py - this.y) * 2.2F - (px - this.x) * 0.6F) / 420.0F, 0.0F, 1.0F);
    }

    // ---------------------------------------------------------------------
    // Writing
    // ---------------------------------------------------------------------

    /** Writes {@code text}: each letter appears after the one before it. Returns its width on the page. */
    float write(String text, float px, float py, int color, float scale) {
        float width = this.font.width(text) * scale;
        this.g.pose().pushPose();
        this.g.pose().translate(px, py, 0.0F);
        this.g.pose().scale(scale, scale, 1.0F);
        float start = 60.0F + Math.max(0.0F, py - this.y) * 2.2F + (px - this.x) * 0.6F;
        if (this.since > start + text.length() * 9.0F + 200.0F) {
            this.g.drawString(this.font, text, 0, 0, color, false);
        } else {
            int at = 0;
            int i = 0;
            for (int offset = 0; offset < text.length(); ) {
                int cp = text.codePointAt(offset);
                String letter = new String(Character.toChars(cp));
                offset += Character.charCount(cp);
                float k = Mth.clamp((this.since - start - i++ * 9.0F) / 160.0F, 0.0F, 1.0F);
                int a = Math.round((color >>> 24) * k);
                if (a > 6 && !letter.isBlank()) {
                    this.g.pose().pushPose();
                    this.g.pose().translate(0.0F, (1.0F - k) * (1.0F - k) * -3.0F, 0.0F);
                    this.g.drawString(this.font, letter, at, 0, a << 24 | color & 0xFFFFFF, false);
                    this.g.pose().popPose();
                }
                at += this.font.width(letter);
            }
        }
        this.g.pose().popPose();
        return width;
    }

    float write(Component text, float px, float py, int color, float scale) {
        return this.write(text.getString(), px, py, color, scale);
    }

    /** One line no wider than {@code width}: written smaller if it is too long, then sliding to its end and back. */
    void line(String text, float px, float py, float width, int color, float scale) {
        float fit = Mth.clamp(width / Math.max(1, this.font.width(text)), scale * 0.75F, scale);
        float over = this.font.width(text) * fit - width;
        if (over > 0.5F) {
            Motion.clip(this.g, px, py - 1, px + width, py + 10);
            this.write(text, px - Motion.slide(over), py + (scale - fit) * 4.0F, color, fit);
            this.g.disableScissor();
        } else {
            this.write(text, px, py + (scale - fit) * 4.0F, color, fit);
        }
    }

    void line(Component text, float px, float py, float width, int color, float scale) {
        this.line(text.getString(), px, py, width, color, scale);
    }

    void centered(String text, float cx, float py, float width, int color, float scale) {
        float fit = Math.min(scale, width / Math.max(1, this.font.width(text)));
        this.write(text, cx - this.font.width(text) * fit / 2.0F, py + (scale - fit) * 4.0F, color, fit);
    }

    /** The page's title, large and in capitals, a line of ink drawn under it. Returns the y below it. */
    int title(String text) {
        String big = text.toUpperCase(java.util.Locale.ROOT);
        float scale = Mth.clamp(this.w / (float) Math.max(1, this.font.width(big) + 8), 1.0F, this.w >= 200 ? 2.0F : 1.5F);
        float width = this.font.width(big) * scale;
        float tx = this.x + (this.w - width) / 2.0F;
        this.write(big, tx + scale * 0.5F, this.y, 0xFF5A2D10, scale);
        this.write(big, tx, this.y, 0xFF5A2D10, scale);
        float under = this.y + 9.0F * scale;
        float k = Motion.out(Mth.clamp((this.since - 200.0F) / 500.0F, 0.0F, 1.0F));
        this.rule(under + 1, k);
        return Math.round(under) + 7;
    }

    /** A line of ink from the middle out, thicker there, a lozenge on it. */
    void rule(float py, float k) {
        float cx = this.x + this.w / 2.0F;
        float half = this.w * 0.46F * k;
        Motion.across(this.g, cx - half, py, cx, py + 1, 0x005A2D10, 0xC05A2D10);
        Motion.across(this.g, cx, py, cx + half, py + 1, 0xC05A2D10, 0x005A2D10);
        for (int i = -2; i <= 2 && k > 0.2F; i++) {
            int n = 2 - Math.abs(i);
            this.g.fill(Math.round(cx) + i, Math.round(py) - n, Math.round(cx) + i + 1, Math.round(py) + n + 1, 0xFF9A3C0C);
        }
    }

    static String plain(FormattedCharSequence line) {
        StringBuilder out = new StringBuilder();
        line.accept((index, style, cp) -> {
            out.appendCodePoint(cp);
            return true;
        });
        return out.toString();
    }

    List<String> wrap(Component text, float width, float scale) {
        List<String> out = new ArrayList<>();
        for (FormattedCharSequence line : this.font.split(text, (int) (width / scale))) {
            out.add(plain(line));
        }
        return out;
    }

    /** Wrapped text down to {@code bottom}; returns the y below it. */
    float para(Component text, float px, float py, float width, int color, float scale, float bottom) {
        List<String> lines = this.wrap(text, width, scale);
        for (int i = 0; i < lines.size(); i++) {
            if (py + 9.0F * scale > bottom + 1.0F) {
                break;
            }
            boolean cut = i + 1 < lines.size() && py + 19.0F * scale > bottom + 1.0F;
            this.write(cut ? lines.get(i).stripTrailing() + "…" : lines.get(i), px, py, color, scale);
            py += 10.0F * scale;
        }
        return py + 2.0F;
    }

    // ---------------------------------------------------------------------
    // Things on the page
    // ---------------------------------------------------------------------

    /** A stone button that sinks under the mouse. */
    void button(String key, String text, float bx, float by, float bw, boolean active, Runnable act) {
        stone(this.g, this.font, "page." + key, text, bx, by, bw, 13.0F, active, this.over(bx, by, bx + bw, by + 13));
        if (active) {
            this.hit(bx, by, bx + bw, by + 13, () -> {
                Motion.kick("page." + key + ".sink", 26.0F);
                act.run();
            });
        }
    }

    static void stone(GuiGraphics g, Font font, String key, String text, float bx, float by, float bw, float bh, boolean active, boolean over) {
        float lit = Motion.hover(key, over && active);
        float sink = Motion.spring(key + ".sink", 0.0F, 0.0F, 500.0F, 18.0F);
        g.pose().pushPose();
        g.pose().translate(bx + bw / 2.0F, by + bh / 2.0F + sink - lit, 0.0F);
        float grow = 1.0F + 0.03F * lit - 0.04F * Math.max(0.0F, sink);
        g.pose().scale(grow, grow, 1.0F);
        g.pose().translate(-bw / 2.0F, -bh / 2.0F, 0.0F);
        g.fill(1, Math.round(bh), Math.round(bw) - 1, Math.round(bh + 1 + lit), 0x50301000);
        BookArt.stone(g, 0, 0, bw, bh, active ? 0 : 2, -1);
        if (lit > 0.02F) {
            BookArt.stone(g, 0, 0, bw, bh, 1, (int) (Math.min(1.0F, lit) * 255.0F) << 24 | 0xFFFFFF);
        }
        float scale = Math.min(bh >= 17.0F ? 1.0F : 0.875F, (bw - 6.0F) / Math.max(1, font.width(text)));
        g.pose().translate((bw - font.width(text) * scale) / 2.0F, (bh - 7.0F * scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, text, 0, 0, active ? 0xFFF6F2E8 : 0xFF8A8A8E, true);
        g.pose().popPose();
    }

    /** A bar drawn in ink, filled in {@code color}. */
    void bar(String key, float bx, float by, float bw, float fill, int color) {
        float k = Motion.ease("page.bar." + key, 0.0F, Mth.clamp(fill, 0.0F, 1.0F), 6.0F);
        this.g.fill(Math.round(bx), Math.round(by), Math.round(bx + bw), Math.round(by) + 5, 0xFF5A2D10);
        this.g.fill(Math.round(bx) + 1, Math.round(by) + 1, Math.round(bx + bw) - 1, Math.round(by) + 4, 0xFFD9A65A);
        Motion.box(this.g, bx + 1, by + 1, bx + 1 + (bw - 2) * k, by + 4, color);
        Motion.box(this.g, bx + 1, by + 1, bx + 1 + (bw - 2) * k, by + 2, 0x60FFFFFF);
    }

    /** The drawing of a creature, or a "?" where there is none (or it is not known). */
    void sketch(ResourceLocation id, float cx, float cy, boolean large, float scale, boolean known) {
        float size = (large ? BookArt.LARGE : BookArt.SMALL) * scale;
        float done = this.written(cx - size / 2.0F, cy - size / 2.0F) * 1.0F;
        if (!known || !BookArt.sketch(this.g, id, cx, cy, large, scale, done, Motion.time())) {
            if (done < 0.1F) {
                return; // (a letter drawn with next to no alpha comes out solid)
            }
            float s = size / 18.0F;
            this.g.pose().pushPose();
            this.g.pose().translate(cx, cy + Mth.sin(Motion.time() * 1.6F + cx) * 0.8F, 0.0F);
            this.g.pose().scale(s, s, 1.0F);
            this.g.drawString(this.font, "?", -2, -4, (int) (done * 130.0F) << 24 | 0x7A4A20, false);
            this.g.pose().popPose();
        }
    }

    static long now() {
        return Util.getMillis();
    }
}
