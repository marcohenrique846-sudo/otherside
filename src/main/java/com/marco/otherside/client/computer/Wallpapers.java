package com.marco.otherside.client.computer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * The desktop's wallpapers, all moving a little: the system's own (Saf's green grid with her face, the basic blue
 * with its window), a sunset, the ocean, space, falling code and an aurora. Drawn into any box, so the settings
 * show them as small previews too.
 */
public final class Wallpapers {

    public static final String[] IDS = {"system", "sunset", "ocean", "space", "matrix", "aurora"};

    private Wallpapers() {
    }

    /** Wallpaper {@code id} in the box; {@code cx}, {@code cy} is where its middle motif goes; {@code time} in ticks. */
    public static void draw(GuiGraphics g, int id, boolean saf, int x0, int y0, int x1, int y1, int cx, int cy, float time) {
        switch (Math.floorMod(id, IDS.length)) {
            case 1 -> sunset(g, x0, y0, x1, y1, cx, time);
            case 2 -> ocean(g, x0, y0, x1, y1, time);
            case 3 -> space(g, x0, y0, x1, y1, cx, cy, time);
            case 4 -> matrix(g, x0, y0, x1, y1, time);
            case 5 -> aurora(g, x0, y0, x1, y1, time);
            default -> system(g, saf, x0, y0, x1, y1, cx, cy, time);
        }
    }

    private static void system(GuiGraphics g, boolean saf, int x0, int y0, int x1, int y1, int cx, int cy, float time) {
        if (saf) {
            g.fillGradient(x0, y0, x1, y1, 0xFF12301A, 0xFF07140B);
            // the grid drifting slowly down
            int shift = (int) (time * 0.25F) % 12;
            for (int gx = x0 + 12; gx < x1; gx += 12) {
                g.fill(gx, y0, gx + 1, y1, 0x1460FF70);
            }
            for (int gy = y0 + shift; gy < y1; gy += 12) {
                g.fill(x0, gy, x1, gy + 1, 0x1460FF70);
            }
            // her face, breathing, blinking now and then
            int glow = (int) (0x18 + 0x10 * (0.5F + 0.5F * Mth.sin(time * 0.06F)));
            g.fill(cx - 40, cy - 26, cx + 40, cy + 26, (glow << 24) | 0x7BE34A);
            boolean blink = time % 90.0F < 5.0F;
            g.fill(cx - 24, cy - (blink ? 7 : 10), cx - 14, cy - 4, 0x307BE34A);
            g.fill(cx + 14, cy - (blink ? 7 : 10), cx + 24, cy - 4, 0x307BE34A);
            g.fill(cx - 8, cy + 8, cx + 8, cy + 10, 0x307BE34A);
            // a light sweeping down the screen, like an old monitor
            int scan = y0 + (int) (time * 1.5F) % Math.max(1, y1 - y0);
            g.fill(x0, scan, x1, Math.min(y1, scan + 2), 0x0CA0FFA0);
        } else {
            g.fillGradient(x0, y0, x1, y1, 0xFF2F6C9E, 0xFF163C62);
            // a faint four-pane window in the middle, a glint passing over it
            g.fill(cx - 22, cy - 18, cx - 1, cy - 1, 0x20FFFFFF);
            g.fill(cx + 1, cy - 18, cx + 22, cy - 1, 0x20FFFFFF);
            g.fill(cx - 22, cy + 1, cx - 1, cy + 18, 0x20FFFFFF);
            g.fill(cx + 1, cy + 1, cx + 22, cy + 18, 0x20FFFFFF);
            int glint = (int) (time * 0.8F) % 160 - 40;
            if (glint > -22 && glint < 22) {
                g.fill(cx + glint, cy - 18, Math.min(cx + 22, cx + glint + 4), cy + 18, 0x18FFFFFF);
            }
        }
    }

    private static void sunset(GuiGraphics g, int x0, int y0, int x1, int y1, int cx, float time) {
        int h = y1 - y0;
        int horizon = y0 + h * 2 / 3;
        g.fillGradient(x0, y0, x1, horizon, 0xFF2A1B4E, 0xFFF08A4B);
        // the sun, sinking and rising slowly, its rays turning
        int sy = horizon - (int) (h * 0.12F + Mth.sin(time * 0.01F) * h * 0.05F);
        int r = Math.max(4, h / 7);
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12.0F + time * 0.004F;
            int rx = cx + (int) (Mth.cos(a) * r * 1.8F), ry = sy + (int) (Mth.sin(a) * r * 1.8F);
            g.fill(rx - 1, ry - 1, rx + 1, ry + 1, 0x60FFD27A);
        }
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - half, sy + dy, cx + half, sy + dy + 1, 0xFFFFC65A);
        }
        // hills in front, the far ones drifting slower
        hills(g, x0, x1, horizon, y1, h * 0.10F, 0.05F, time * 0.15F, 0xFF5A2E5E);
        hills(g, x0, x1, horizon + h / 12, y1, h * 0.08F, 0.08F, time * 0.35F, 0xFF2C1638);
    }

    private static void hills(GuiGraphics g, int x0, int x1, int base, int bottom, float height, float freq, float scroll, int color) {
        for (int x = x0; x < x1; x += 2) {
            float u = (x + scroll) * freq;
            int top = base - (int) ((Mth.sin(u) * 0.6F + Mth.sin(u * 2.3F + 1.0F) * 0.4F + 1.0F) * height * 0.5F);
            g.fill(x, top, Math.min(x1, x + 2), bottom, color);
        }
    }

    private static void ocean(GuiGraphics g, int x0, int y0, int x1, int y1, float time) {
        int h = y1 - y0;
        int horizon = y0 + h * 9 / 20;
        g.fillGradient(x0, y0, x1, horizon, 0xFF7EC8F0, 0xFFD9F1FF);
        // two clouds crossing
        for (int c = 0; c < 2; c++) {
            int w = x1 - x0;
            int ccx = x0 + Math.floorMod((int) (time * (0.2F + c * 0.15F)) + c * w / 2, w + 40) - 20;
            int ccy = y0 + h / 8 + c * h / 10;
            g.fill(ccx - 14, ccy, ccx + 14, ccy + 4, 0xD0FFFFFF);
            g.fill(ccx - 8, ccy - 3, ccx + 8, ccy, 0xD0FFFFFF);
        }
        g.fillGradient(x0, horizon, x1, y1, 0xFF1F78B4, 0xFF0B3558);
        // the waves: rows of light crests rolling along, closer ones bigger and faster
        for (int row = 0; row < 8; row++) {
            float k = row / 7.0F;
            int y = horizon + 2 + (int) (k * k * (y1 - horizon - 4));
            int len = 4 + (int) (k * 10);
            float speed = 0.3F + k * 0.9F;
            int gap = 18 + (int) (k * 20);
            int offset = (int) (time * speed + row * 7) % gap;
            for (int x = x0 - gap + offset; x < x1; x += gap) {
                int bob = (int) (Mth.sin(time * 0.1F + x * 0.05F) * (1 + k));
                g.fill(Math.max(x0, x), y + bob, Math.min(x1, x + len), y + bob + 1, 0x70E8F8FF);
            }
        }
        // the sun glittering on the water
        int sx = (x0 + x1) / 2;
        for (int i = 0; i < 6; i++) {
            int y = horizon + 3 + i * 5;
            int w = (int) (6 + i * 3 + Mth.sin(time * 0.2F + i) * 3);
            if (y < y1) {
                g.fill(sx - w / 2, y, sx + w / 2, y + 1, 0x60FFF6C8);
            }
        }
    }

    private static void space(GuiGraphics g, int x0, int y0, int x1, int y1, int cx, int cy, float time) {
        g.fillGradient(x0, y0, x1, y1, 0xFF05040F, 0xFF140A2C);
        int w = x1 - x0, h = y1 - y0;
        // stars twinkling, drifting slowly left
        for (int i = 0; i < 90; i++) {
            int hash = i * 73856093 ^ 19349663;
            int sx = x0 + Math.floorMod(Math.floorMod(hash, 997) * w / 997 - (int) (time * (0.05F + (i % 3) * 0.05F)), w);
            int sy = y0 + Math.floorMod(hash >> 10, 991) * h / 991;
            float twinkle = 0.5F + 0.5F * Mth.sin(time * 0.15F + i * 1.7F);
            int a = (int) (80 + 175 * twinkle);
            int size = i % 11 == 0 ? 2 : 1;
            g.fill(sx, sy, sx + size, sy + size, (a << 24) | (i % 5 == 0 ? 0xFFE0A0 : 0xFFFFFF));
        }
        // a ringed planet, turning its light slowly
        int pr = Math.max(5, h / 6);
        int px = cx + w / 6, py = cy - h / 10;
        for (int dy = -pr; dy <= pr; dy++) {
            int half = (int) Math.sqrt(pr * pr - dy * dy);
            int shade = 0xFF6A4FB0 + (dy < 0 ? 0x101010 : 0);
            g.fill(px - half, py + dy, px + half, py + dy + 1, shade);
        }
        int lit = (int) (Mth.sin(time * 0.01F) * pr * 0.5F);
        g.fill(px - pr / 2 + lit, py - pr / 2, px + lit, py, 0x30FFFFFF);
        g.fill(px - pr * 2, py - 1, px + pr * 2, py + 1, 0xA0D8C8FF);
        // a shooting star now and then
        float shot = time % 140.0F;
        if (shot < 12.0F) {
            int sx = x0 + w / 5 + (int) (shot * w / 30.0F), sy = y0 + h / 6 + (int) (shot * h / 50.0F);
            for (int i = 0; i < 6; i++) {
                g.fill(sx - i * 3, sy - i * 2, sx - i * 3 + 2, sy - i * 2 + 1, ((200 - i * 30) << 24) | 0xFFFFFF);
            }
        }
    }

    private static void matrix(GuiGraphics g, int x0, int y0, int x1, int y1, float time) {
        g.fill(x0, y0, x1, y1, 0xFF020A04);
        int h = y1 - y0;
        for (int x = x0 + 1, col = 0; x < x1 - 2; x += 6, col++) {
            int hash = (int) Math.floorMod(col * 2654435761L, 1000L);
            float speed = 0.6F + Math.floorMod(hash, 7) * 0.12F;
            int length = 6 + Math.floorMod(hash, 9);
            int head = (int) (time * speed + Math.floorMod(hash * 13, h + 60)) % (h + length * 6) - length * 6;
            for (int i = 0; i < length; i++) {
                int y = y0 + head - i * 6;
                if (y < y0 || y + 4 > y1) {
                    continue;
                }
                int a = i == 0 ? 255 : 200 - i * 180 / length;
                int color = i == 0 ? 0xD8FFD8 : 0x30E060;
                // a "glyph": a few bars that change as it falls
                int glyph = Math.floorMod(hash + i * 7 + (int) (time / 6.0F), 5);
                g.fill(x, y, x + 3, y + 1, (a << 24) | color);
                g.fill(x + (glyph % 2), y + 1, x + 1 + (glyph % 2), y + 3, (a << 24) | color);
                g.fill(x, y + 3, x + 2 + glyph % 2, y + 4, (a << 24) | color);
            }
        }
    }

    private static void aurora(GuiGraphics g, int x0, int y0, int x1, int y1, float time) {
        g.fillGradient(x0, y0, x1, y1, 0xFF040B1C, 0xFF0D2236);
        int h = y1 - y0;
        // curtains of light waving across the sky
        int[] colors = {0x34FF8A, 0x7A5CFF, 0x2EE6D6};
        for (int band = 0; band < 3; band++) {
            float base = y0 + h * (0.25F + band * 0.12F);
            for (int x = x0; x < x1; x += 2) {
                float u = x * 0.03F + time * (0.02F + band * 0.01F);
                float y = base + Mth.sin(u + band * 2.0F) * h * 0.08F + Mth.sin(u * 2.7F) * h * 0.03F;
                float strength = 0.5F + 0.5F * Mth.sin(u * 0.7F + time * 0.03F + band);
                int len = (int) (h * (0.12F + 0.1F * strength));
                int a = (int) (40 + 70 * strength);
                g.fillGradient(x, (int) y, Math.min(x1, x + 2), (int) y + len, (a << 24) | colors[band], colors[band]);
            }
        }
        // snowy ground with pines
        int ground = y0 + h * 5 / 6;
        g.fill(x0, ground, x1, y1, 0xFF1A2A3A);
        for (int x = x0 + 4, i = 0; x < x1; x += 11, i++) {
            int th = 6 + (i * 7) % 6;
            for (int k = 0; k < th; k++) {
                int half = (k + 1) / 2;
                g.fill(x - half, ground - th + k, x + half + 1, ground - th + k + 1, 0xFF06121C);
            }
        }
    }
}
