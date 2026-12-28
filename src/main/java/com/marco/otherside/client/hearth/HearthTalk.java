package com.marco.otherside.client.hearth;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.entity.HearthVillagerEntity;
import com.marco.otherside.hearth.village.Mood;
import com.marco.otherside.hearth.village.Personality;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/**
 * The merchants of the Hearthlands. 1.88.0: a panel of their own instead of names over their heads or lines in the chat.
 * 1.89.0: redrawn with movement, and they speak only when one trades with them:
 * <ul>
 *   <li>looking at one up close shows a small name plate above the hotbar ({@link #renderHud}): their name, trade and
 *       mood, popping up with a little overshoot, the mood's light running along its edge; no words;</li>
 *   <li>the trading window ({@link TradeScreen}) has the full panel over it ({@link #panel}): it drops in, the portrait
 *       breathes in a ring of the mood's colour, the mood's mark moves as the mood does (a hop when happy, a shiver when
 *       scared or worried, a drift when sleepy, a twinkle when thrilled), motes rise behind, and the merchant's words are
 *       typed into a speech bubble with a blinking caret, each letter popping in.</li>
 * </ul>
 */
public final class HearthTalk {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "hearth_talk");

    private static HearthVillagerEntity shown;
    private static float fade;
    private static long lastSeen;
    private static long shownSince;
    private static HearthVillagerEntity clicked;
    private static long clickedAt;

    /** How many letters a tick the words are typed at. */
    static final float TYPE_SPEED = 1.6F;
    /** How long a line stays (ticks) before the next. */
    static final int LINE_TICKS = 160;

    private HearthTalk() {
    }

    /** What {@code v} is saying now: a line of their nature, or of the moment when it is not their usual mood. */
    static String lineOf(HearthVillagerEntity v, long time) {
        Personality p = v.personality();
        Mood m = v.mood();
        int n = (int) Math.floorMod(v.getId() * 7L + time / LINE_TICKS, 3L);
        return m == Mood.of(p) ? "villager.otherside.line." + p.key + "." + n : "villager.otherside.say." + m.key + "." + n;
    }

    // ------------------------------------------------------------------ easing

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Ease out with a little overshoot past the end, then back (a pop). */
    static float back(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        float c = 1.70158F;
        float u = t - 1.0F;
        return 1.0F + (c + 1.0F) * u * u * u + c * u * u;
    }

    static int argb(float alpha, int rgb) {
        return Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        int r = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int g = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int bl = Math.round(Mth.lerp(t, a & 255, b & 255));
        return r << 16 | g << 8 | bl;
    }

    // ------------------------------------------------------------------ the name plate (in the world)

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            fade = 0.0F;
            return;
        }
        long time = mc.level.getGameTime();
        if (mc.crosshairPickEntity instanceof HearthVillagerEntity v && v.distanceTo(mc.player) < 7.0F && v.isAlive()) {
            if (v != shown || time - lastSeen > 40) {
                shownSince = time;
            }
            shown = v;
            lastSeen = time;
        }
        boolean on = shown != null && shown.isAlive() && time - lastSeen < 20;
        fade = Mth.clamp(fade + (on ? 0.16F : -0.14F), 0.0F, 1.0F);
        if (fade <= 0.0F || shown == null) {
            return;
        }
        float t = time - shownSince + delta.getGameTimeDeltaPartialTick(false);
        plate(g, mc.font, shown, g.guiWidth() / 2, g.guiHeight() / 2 + 44, t, fade); // under the crosshair, clear of the bars over the hotbar
    }

    /**
     * The small plate: centred on {@code cx}, its foot at {@code bottom}. Pops up out of a line ({@code t} ticks since it
     * was first looked at), fades with {@code alpha}.
     */
    static void plate(GuiGraphics g, Font font, HearthVillagerEntity v, int cx, int bottom, float t, float alpha) {
        Mood mood = v.mood();
        Component name = Component.literal(v.villagerName()).withStyle(ChatFormatting.BOLD);
        Component job = Component.translatable("entity.minecraft.villager." + v.job().skin);
        Component feel = Component.translatable("villager.otherside.mood." + mood.key);
        int top = font.width(name) + 6 + font.width(job);
        int w = Math.max(top, font.width(feel) + 16) + 18;
        int h = 26;
        float pop = back(t / 7.0F);
        float a = alpha * smooth(t / 4.0F);
        g.pose().pushPose();
        g.pose().translate(cx, bottom - h / 2.0F + (1.0F - smooth(t / 6.0F)) * 6.0F, 0.0F);
        g.pose().scale(0.6F + 0.4F * pop, Mth.lerp(Mth.clamp(pop, 0.0F, 1.2F), 0.15F, 1.0F), 1.0F);
        int x = -w / 2;
        int y = -h / 2;
        // the mood's light round it, a soft shadow, the body, and a light running along the top edge
        com.marco.otherside.client.gui.Motion.glow(g, 0.0F, 0.0F, w * 0.75F, h * 1.5F, argb(a * (0.16F + 0.05F * Mth.sin(t * 0.12F)), mood.color));
        g.fill(x - 1, y + 2, x + w + 1, y + h + 2, argb(a * 0.35F, 0x000000));
        g.fillGradient(x, y, x + w, y + h, argb(a * 0.92F, 0x2A2142), argb(a * 0.92F, 0x17112A));
        g.fill(x, y, x + w, y + 1, argb(a, mix(mood.color, 0x15101F, 0.55F)));
        g.fill(x, y + h - 1, x + w, y + h, argb(a, 0x0E0A18));
        float run = (t * 0.035F) % 1.6F - 0.3F;
        int sx = x + Math.round(run * w);
        for (int i = -10; i <= 10; i++) {
            int px = sx + i;
            if (px >= x && px < x + w) {
                float k = 1.0F - Math.abs(i) / 10.0F;
                g.fill(px, y, px + 1, y + 1, argb(a * k, 0xFFFFFF));
            }
        }
        // the mood mark at the left, moving as the mood does
        int mx = x + 9;
        int my = y + h / 2;
        drawMark(g, font, mood, mx, my, t, a);
        g.drawString(font, name, x + 17, y + 4, argb(a, 0xFFFFFF), true);
        g.drawString(font, job, x + 17 + font.width(name) + 6, y + 4, argb(a, 0xB8AECB), false);
        g.drawString(font, feel, x + 17, y + 15, argb(a, mood.color), false);
        g.pose().popPose();
    }

    /** The mood's mark, centred at {@code (cx, cy)}, with the movement of the mood. */
    static void drawMark(GuiGraphics g, Font font, Mood mood, float cx, float cy, float t, float a) {
        float dx = 0.0F;
        float dy = 0.0F;
        float scale = 1.0F;
        switch (mood) {
            case HAPPY, CONTENT -> dy = -Math.abs(Mth.sin(t * 0.18F)) * 2.5F;
            case THRILLED -> {
                dy = -Math.abs(Mth.sin(t * 0.3F)) * 3.0F;
                scale = 1.0F + 0.15F * Mth.sin(t * 0.6F);
            }
            case WORRIED, ANNOYED -> dx = Mth.sin(t * 1.7F) * (mood == Mood.ANNOYED ? 0.7F : 1.0F);
            case SCARED -> {
                dx = Mth.sin(t * 2.9F) * 1.3F;
                dy = Mth.cos(t * 2.3F) * 0.8F;
            }
            case SLEEPY -> dy = Mth.sin(t * 0.07F) * 1.5F;
            default -> scale = 1.0F + 0.06F * Mth.sin(t * 0.1F);
        }
        // a glow behind the mark, breathing
        float glow = 0.25F + 0.15F * Mth.sin(t * 0.12F);
        g.fill(Math.round(cx - 5), Math.round(cy - 5), Math.round(cx + 5), Math.round(cy + 5), argb(a * glow, mood.color));
        g.fill(Math.round(cx - 4), Math.round(cy - 6), Math.round(cx + 4), Math.round(cy + 6), argb(a * glow * 0.6F, mood.color));
        g.pose().pushPose();
        g.pose().translate(cx + dx, cy + dy, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, mood.glyph, -font.width(mood.glyph) / 2, -4, argb(a, 0xFFFFFF), true);
        g.pose().popPose();
        if (mood == Mood.SLEEPY) {
            // little z's drifting up
            for (int i = 0; i < 2; i++) {
                float k = (t * 0.02F + i * 0.5F) % 1.0F;
                g.pose().pushPose();
                g.pose().translate(cx + 4 + k * 5.0F, cy - 3 - k * 9.0F, 0.0F);
                g.pose().scale(0.5F + k * 0.3F, 0.5F + k * 0.3F, 1.0F);
                g.drawString(font, "z", 0, 0, argb(a * (1.0F - k), 0xC8D0FF), false);
                g.pose().popPose();
            }
        } else if (mood == Mood.THRILLED || mood == Mood.HAPPY) {
            // a sparkle winking round the mark
            float k = (t * 0.05F) % 1.0F;
            float ang = t * 0.09F;
            int sx = Math.round(cx + Mth.cos(ang) * 7.0F);
            int sy = Math.round(cy + Mth.sin(ang) * 6.0F);
            float s = Mth.sin(k * Mth.PI);
            g.fill(sx, sy - 1, sx + 1, sy + 2, argb(a * s, 0xFFFFFF));
            g.fill(sx - 1, sy, sx + 2, sy + 1, argb(a * s, 0xFFFFFF));
        }
    }

    // ------------------------------------------------------------------ the full panel (trading)

    /**
     * The trading window's panel at {@code (x, y)}, {@code w} by {@code h}: drops in over its first ticks ({@code age}
     * ticks since the window opened), the portrait breathing in the mood's ring, the words typed into a bubble.
     */
    static void panel(GuiGraphics g, Font font, HearthVillagerEntity v, int x, int y, int w, int h, float age, float alpha,
                      int mouseX, int mouseY) {
        Mood mood = v.mood();
        float drop = back(age / 9.0F);
        float a = alpha;
        g.pose().pushPose();
        g.pose().translate(0.0F, (drop - 1.0F) * 18.0F, 0.0F);
        // shadow, body with a slow gradient, double frame
        g.fill(x + 2, y + 3, x + w + 2, y + h + 3, argb(a * 0.4F, 0x000000));
        g.fill(x, y, x + w, y + h, argb(a, 0x120D1E));
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, argb(a * 0.97F, mix(0x2E2448, mood.color, 0.08F)), argb(a * 0.97F, 0x17112A));
        g.fill(x + 2, y + 2, x + w - 2, y + 3, argb(a, mix(mood.color, 0x2A2142, 0.35F)));
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, argb(a * 0.6F, mix(mood.color, 0x120D1E, 0.65F)));
        // a light running round the top edge
        float run = (age * 0.02F) % 1.4F - 0.2F;
        int sx = x + Math.round(run * w);
        for (int i = -16; i <= 16; i++) {
            int px = sx + i;
            if (px > x + 2 && px < x + w - 2) {
                float k = 1.0F - Math.abs(i) / 16.0F;
                g.fill(px, y + 2, px + 1, y + 3, argb(a * k * k, 0xFFFFFF));
            }
        }
        // corner studs, gold
        for (int[] c : new int[][]{{x + 1, y + 1}, {x + w - 4, y + 1}, {x + 1, y + h - 4}, {x + w - 4, y + h - 4}}) {
            g.fill(c[0], c[1], c[0] + 3, c[1] + 3, argb(a, 0xC9A24A));
            g.fill(c[0] + 1, c[1] + 1, c[0] + 2, c[1] + 2, argb(a, 0xFFE7A0));
        }
        // the mood's light breathing over the whole panel, and motes of its colour rising behind everything
        com.marco.otherside.client.gui.Motion.glow(g, x + w * (0.55F + 0.3F * Mth.sin(age * 0.018F)), y + h * 0.5F, w * 0.4F, h * 0.8F, argb(a * (0.12F + 0.05F * Mth.sin(age * 0.09F)), mood.color));
        com.marco.otherside.client.gui.Motion.runner(g, x, y, w, h, age * 0.004F, 80.0F, 0xFFFFFF, 0.8F * a);
        g.enableScissor(x + 2, y + 3, x + w - 2, y + h - 3);
        for (int i = 0; i < 9; i++) {
            float seed = i * 37.17F;
            float k = (age * (0.006F + i % 3 * 0.002F) + i * 0.137F) % 1.0F;
            int px = x + 6 + Math.round((Mth.frac(seed) * 0.97F + Mth.sin(age * 0.03F + i) * 0.01F) * (w - 12));
            int py = y + h - 4 - Math.round(k * (h - 6));
            float s = Mth.sin(k * Mth.PI);
            g.fill(px, py, px + 1 + i % 2, py + 1 + i % 2, argb(a * s * 0.55F, i % 3 == 0 ? 0xFFFFFF : mood.color));
        }
        g.disableScissor();
        // the portrait, in a ring of the mood's colour that breathes
        int ps = h - 12;
        int px = x + 7;
        int py = y + 6;
        float breath = 0.5F + 0.5F * Mth.sin(age * 0.09F);
        int ring = mix(mood.color, 0xFFFFFF, 0.15F * breath);
        g.fill(px - 2, py - 2, px + ps + 2, py + ps + 2, argb(a * (0.35F + 0.35F * breath), ring));
        g.fill(px - 1, py - 1, px + ps + 1, py + ps + 1, argb(a, 0x0E0A18));
        g.fillGradient(px, py, px + ps, py + ps, argb(a, mix(0x4A3D72, mood.color, 0.18F)), argb(a, 0x231B3A));
        if (alpha > 0.5F) {
            g.enableScissor(px, py, px + ps, py + ps);
            float mx = mouseX < 0 ? px + ps / 2.0F + Mth.sin(age * 0.03F) * 12.0F : mouseX;
            float my = mouseY < 0 ? py + 6.0F : mouseY;
            int bob = Math.round(Mth.sin(age * 0.09F) * 0.8F);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px, py - 4 + bob, px + ps, py + ps + 26 + bob, 26, 0.0625F, mx, my, v);
            g.disableScissor();
        }
        // name, trade, the mood with its mark and the nature
        int tx = px + ps + 8;
        int right = x + w - 8;
        Component name = Component.literal(v.villagerName()).withStyle(ChatFormatting.BOLD);
        Component job = Component.translatable("entity.minecraft.villager." + v.job().skin);
        g.drawString(font, name, tx, y + 6, argb(a, 0xFFFFFF), true);
        g.drawString(font, job, tx + font.width(name) + 6, y + 6, argb(a, 0xB8AECB), false);
        Component feel = Component.translatable("villager.otherside.mood." + mood.key);
        Component nature = Component.translatable("villager.otherside.personality." + v.personality().key).withStyle(v.personality().color);
        int chipW = font.width(feel) + 18;
        boolean low = h < 50; // the low panel: the mood beside the name, the bubble right under them, no nature
        int cy = low ? y + 4 : y + 17;
        int chipX = low ? right - chipW : tx;
        g.fill(chipX, cy, chipX + chipW, cy + 11, argb(a * 0.55F, mix(mood.color, 0x120D1E, 0.6F)));
        g.fill(chipX, cy, chipX + chipW, cy + 1, argb(a * 0.8F, mood.color));
        drawMark(g, font, mood, chipX + 6, cy + 6, age, a);
        g.drawString(font, feel, chipX + 13, cy + 2, argb(a, mood.color), false);
        if (!low) {
            g.drawString(font, nature, tx + chipW + 6, cy + 2, argb(a, 0xFFFFFF), false);
        }
        // the speech bubble, with its tail towards the portrait
        int bx = tx;
        int by = low ? y + 18 : y + 31;
        int bw = right - bx;
        int bh = y + h - 6 - by;
        float open = smooth((age - 6.0F) / 6.0F);
        if (open > 0.0F) {
            int bubble = argb(a * open, 0xEFE6D2);
            int edge = argb(a * open, 0x8C7A5C);
            g.fill(bx - 1, by, bx + bw + 1, by + bh, edge);
            g.fill(bx, by - 1, bx + bw, by + bh + 1, edge);
            g.fill(bx, by, bx + bw, by + bh, bubble);
            g.fill(bx - 3, by + 4, bx, by + 6, edge);
            g.fill(bx - 2, by + 5, bx, by + 6, bubble);
            // the words: typed after the bubble opens, the newest letter popping in from below
            long time = v.level().getGameTime();
            String key = lineOf(v, time);
            float since = (float) (Math.floorMod(time, LINE_TICKS)) + (age - (float) Math.floor(age));
            if (age < LINE_TICKS) {
                since = Math.min(since, age);
            }
            float typing = Math.max(0.0F, since - 8.0F) * TYPE_SPEED;
            String full = Component.translatable(key).getString();
            int shownChars = Math.min(full.length(), (int) typing);
            List<FormattedCharSequence> lines = font.split(FormattedText.of(full.substring(0, shownChars)), bw - 8);
            int ink = argb(a * open, 0x2A2030);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                g.drawString(font, lines.get(i), bx + 4, by + 3 + i * 10, ink, false);
            }
            if (shownChars < full.length() && shownChars > 0 && !lines.isEmpty()) {
                // the next letter rising into place
                int li = Math.min(1, lines.size() - 1);
                int lx = bx + 4 + font.width(lines.get(li));
                float f = typing - shownChars;
                String next = full.substring(shownChars, shownChars + 1);
                g.drawString(font, next, lx, by + 3 + li * 10 + Math.round((1.0F - f) * 3.0F), argb(a * open * f, 0x2A2030), false);
            }
            if (shownChars >= full.length() && ((int) (age / 8.0F)) % 2 == 0) {
                // a blinking caret: their turn is over
                int li = Math.max(0, Math.min(1, lines.size() - 1));
                int lx = bx + 5 + (lines.isEmpty() ? 0 : font.width(lines.get(li)));
                g.fill(lx, by + 3 + li * 10, lx + 1, by + 11 + li * 10, argb(a * open, 0x6A5E58));
            }
        }
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ the trading window

    /** Remembers the merchant just clicked (the trading window that opens next is theirs). */
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide && event.getTarget() instanceof HearthVillagerEntity v) {
            clicked = v;
            clickedAt = System.currentTimeMillis();
        }
    }

    public static void onScreenOpen(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof MerchantScreen ms && !(ms instanceof TradeScreen) && clicked != null
                && System.currentTimeMillis() - clickedAt < 3000L && Minecraft.getInstance().player != null) {
            event.setNewScreen(new TradeScreen(ms.getMenu(), Minecraft.getInstance().player.getInventory(), ms.getTitle(), clicked));
            clicked = null;
        }
    }

    /** The trading window with the merchant's panel over it (or at the top of the screen, if there is no room). */
    public static final class TradeScreen extends MerchantScreen {
        private final HearthVillagerEntity villager;
        private final long opened;

        public TradeScreen(MerchantMenu menu, Inventory inventory, Component title, HearthVillagerEntity villager) {
            super(menu, inventory, title);
            this.villager = villager;
            this.opened = villager.level().getGameTime();
        }

        /** The panel's height: full, or low when the window is short (a large GUI scale). */
        private int panelH = 58;
        /**
         * How far down the trading window is drawn to make room for the panel. Vanilla's window works out its own place
         * from the screen's size, so it is moved whole (drawing and mouse) rather than by {@code topPos}.
         */
        private int shift;

        @Override
        protected void init() {
            super.init();
            panelH = height >= imageHeight + 58 + 10 ? 58 : 46;
            int top = (height - imageHeight) / 2;
            shift = Math.max(0, Math.min(height - imageHeight - 2, panelH + 6) - top);
        }

        @Override
        public void renderTransparentBackground(GuiGraphics g) {
            com.marco.otherside.client.gui.ScreenMotion.dim(g, this); // the whole screen, moved or not
        }

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            return super.mouseClicked(x, y - shift, button);
        }

        @Override
        public boolean mouseReleased(double x, double y, int button) {
            return super.mouseReleased(x, y - shift, button);
        }

        @Override
        public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
            return super.mouseDragged(x, y - shift, button, dx, dy);
        }

        @Override
        public boolean mouseScrolled(double x, double y, double sx, double sy) {
            return super.mouseScrolled(x, y - shift, sx, sy);
        }

        @Override
        public void mouseMoved(double x, double y) {
            super.mouseMoved(x, y - shift);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.pose().pushPose();
            g.pose().translate(0.0F, shift, 0.0F);
            super.render(g, mouseX, mouseY - shift, partialTick);
            g.pose().popPose();
            int w = Math.min(imageWidth, 276);
            int h = Math.min(panelH, topPos + shift - 4);
            int x = leftPos;
            int y = topPos + shift - h - 3;
            if (h < 34) {
                return;
            }
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 300.0F);
            float age = villager.level().getGameTime() - opened + partialTick;
            panel(g, font, villager, x, y, w, h, age, smooth(age / 5.0F), mouseX, mouseY);
            g.pose().popPose();
        }
    }
}
