package com.marco.otherside.client.reincarnation;

import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.client.gui.MotionCard;
import com.marco.otherside.reincarnation.Memory;
import com.marco.otherside.reincarnation.Reincarnation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The F6 screen's Reincarnation tab (since 1.42.0), a deep violet night: a wheel of rebirth turns slowly on the right and
 * souls drift up the page. The header shows the points and the monsters towards the next one. The page shows, when the
 * soul holds memories of another world, the card to awaken them; then the memories to seal (with their price) and the
 * special items that can be sealed, with what the soul already holds.
 */
public final class ReincarnationPage {

    public static final int BAND = 0xFF140E22;
    public static final int ACCENT = 0xFFB89CFF;
    private static final int INK = 0xFFEDE6FF;
    private static final int FADED = 0xFF8A7CA8;
    private static final int GOLD = 0xFFFFD98A;
    private static final int CARD_W = 176;
    private static final int CARD_H = 62;
    private static final int GAP = 8;

    private record Hit(int x0, int y0, int x1, int y1, int action, int value) {
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static float baseAlpha = 1.0F;

    private ReincarnationPage() {
    }

    public static void background(GuiGraphics g, int width, int height, int strip, int header, int margin) {
        long now = Util.getMillis();
        g.fillGradient(0, 0, width, height, 0xFA100A1C, 0xFA06040C);
        // the wheel of rebirth, turning slowly
        int cx = width - margin - 70;
        int cy = header + 90;
        float turn = now / 9000.0F;
        Motion.aurora(g, 0, header, width, height, Motion.mouseX(), Motion.mouseY(), 0.17F, 0x5A34C8, 0x2A3AA8, 0x8A3AB0);
        cx -= Math.round((Motion.mouseX() - width / 2.0F) * 0.03F);
        cy -= Math.round((Motion.mouseY() - height / 2.0F) * 0.03F);
        Motion.glow(g, cx, cy, 96.0F, 96.0F, Motion.alpha(0.30F + 0.06F * Mth.sin(now / 1100.0F), 0x8060FF));
        Motion.ring(g, cx, cy, 52.0F, 1.4F, 0x70B89CFF);
        Motion.ring(g, cx, cy, 40.0F, 1.0F, 0x50B89CFF);
        Motion.ring(g, cx, cy, 10.0F, 1.4F, 0x90FFD98A);
        Motion.glow(g, cx, cy, 16.0F, 16.0F, 0x70FFD98A);
        for (int i = 0; i < 8; i++) {
            // the spokes, and the souls carried round on the rims, one way outside and the other inside
            float a = turn + i * Mth.TWO_PI / 8.0F;
            Motion.line(g, cx + Mth.cos(a) * 12, cy + Mth.sin(a) * 12, cx + Mth.cos(a) * 52, cy + Mth.sin(a) * 52, 1.0F, 0x90FFD98A, 0x40B89CFF);
            Motion.glow(g, cx + Mth.cos(a) * 52, cy + Mth.sin(a) * 52, 7.0F, 7.0F, 0xC0D8C8FF);
            float b = -turn * 1.7F + i * Mth.TWO_PI / 8.0F;
            Motion.glow(g, cx + Mth.cos(b) * 40, cy + Mth.sin(b) * 40, 4.0F, 4.0F, 0xA0B89CFF);
        }
        g.fill(0, strip, width, header, BAND);
        // souls rising up the page
        Motion.motes(g, 0, header, width, height, 36, 11.0F, Motion.mouseX(), Motion.mouseY(), 0.5F, 0xC8B8FF, 0x8A70FF, 0xFFE8B0);
        for (int i = 0; i < 22; i++) {
            float seed = i * 47.7F;
            float x = (Mth.sin(seed) * 0.5F + 0.5F) * width + Mth.sin(now / 900.0F + i) * 6.0F;
            float life = ((now / 22.0F + i * 83.0F) % (height - header)) / (height - header);
            float y = height - life * (height - header);
            int a = (int) (Mth.sin(life * Mth.PI) * 140.0F);
            int xx = Math.round(x);
            int yy = Math.round(y);
            g.fill(xx, yy, xx + 2, yy + 2, a << 24 | 0xC8B8FF);
            g.fill(xx, yy + 2, xx + 1, yy + 6, (a / 3) << 24 | 0x8A70FF);
        }
    }

    public static void header(GuiGraphics g, Font font, int width, int top, int toolbar, int margin) {
        Reincarnation.Sync state = ReincarnationClient.state();
        int y = top + 8;
        Component title = Component.translatable("reincarnation.otherside.title");
        g.drawString(font, title, margin, y, INK, false);
        Component points = Component.translatable("reincarnation.otherside.points", Motion.count("soul.points", state != null ? state.points() : 0));
        g.drawString(font, points, width - margin - font.width(points), y, GOLD, false);
        int kills = state != null ? state.kills() : 0;
        String next = Component.translatable("reincarnation.otherside.next_point", kills, Reincarnation.KILLS_PER_POINT).getString();
        small(g, font, next, margin, y + 14, width - 2 * margin, FADED);
        int bw = Math.min(160, width / 4);
        int bx = width - margin - bw;
        g.fill(bx, y + 15, bx + bw, y + 18, 0x40B89CFF);
        float full = bw * Motion.ease("soul.kills", 0.0F, kills / (float) Reincarnation.KILLS_PER_POINT, 5.0F);
        if (full > 0.3F) {
            Motion.box(g, bx, y + 15, bx + full, y + 18, ACCENT);
            Motion.sheen(g, bx, y + 15, full, 3, Mth.frac(Motion.time() * 0.4F) * 1.6F - 0.3F, 0.7F, 0xFFFFFF);
            Motion.glow(g, bx + full, y + 16.5F, 6.0F, 6.0F, 0xA0E0D0FF);
        }
        if (toolbar > 50) {
            small(g, font, Component.translatable("reincarnation.otherside.earn", Reincarnation.BOSS_POINTS, Reincarnation.KILLS_PER_POINT).getString(),
                    margin, y + 26, width - 2 * margin, 0xFF6A5C88);
        }
    }

    public static int render(GuiGraphics g, Font font, int width, int height, int top, int scroll, int margin, int mouseX, int mouseY, long since) {
        HITS.clear();
        baseAlpha = RenderSystem.getShaderColor()[3];
        Reincarnation.Sync state = ReincarnationClient.state();
        g.enableScissor(0, top, width, height);
        int y0 = top + 10 - scroll;
        int y = y0;
        long now = Util.getMillis();
        if (state == null) {
            g.disableScissor();
            return 20;
        }
        boolean waiting = state.archive() != 0 && !state.sealedHere();
        // 1. memories of another life, to awaken
        if (state.canAwaken()) {
            y = awakenCard(g, font, width, y, margin, state, mouseX, mouseY, since, now);
        } else if (state.awakened()) {
            small(g, font, Component.translatable("reincarnation.otherside.awakened_here").getString(), margin, y, width - 2 * margin, 0xFF9A8CC8);
            y += 14;
        }
        // 2. the memories to seal
        y = section(g, font, width, y, margin, Component.translatable("reincarnation.otherside.seal_title"), since, 1);
        int cols = Math.max(1, (width - 2 * margin + GAP) / (CARD_W + GAP));
        int i = 0;
        for (Memory memory : Memory.values()) {
            if (memory == Memory.ITEM) {
                continue;
            }
            int x = margin + (i % cols) * (CARD_W + GAP);
            int cy = y + (i / cols) * (CARD_H + GAP);
            card(g, font, memory, x, cy, mouseX, mouseY, state, waiting, appear(since, 2 + i));
            i++;
        }
        y += ((i + cols - 1) / cols) * (CARD_H + GAP) + 6;
        // 3. the special items
        y = section(g, font, width, y, margin, Component.translatable("reincarnation.otherside.items_title", state.items().size(), Reincarnation.MAX_ITEMS), since, 8);
        int x = margin;
        for (ItemStack stack : state.items()) {
            boolean on = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
            float lit = Motion.spring("soul.item." + x, 0.0F, on ? 1.0F : 0.0F, 300.0F, 14.0F);
            Motion.glow(g, x + 9, y + 9, 16.0F + 6.0F * lit, 16.0F + 6.0F * lit, Motion.alpha(0.35F + 0.1F * Mth.sin(now / 400.0F + x) + 0.2F * Mth.clamp(lit, 0.0F, 1.0F), 0xB89CFF));
            g.pose().pushPose();
            g.pose().translate(x + 9, y + 9 + Mth.sin(now / 500.0F + x * 0.05F) - 2.0F * lit, 0.0F);
            g.pose().scale(1.0F + 0.3F * lit, 1.0F + 0.3F * lit, 1.0F);
            g.renderItem(stack, -8, -8);
            g.pose().popPose();
            if (on) {
                g.renderTooltip(font, stack.getHoverName(), mouseX, mouseY);
            }
            x += 24;
        }
        if (!state.items().isEmpty()) {
            y += 26;
        }
        Player player = Minecraft.getInstance().player;
        boolean anyItem = false;
        if (player != null) {
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty() || !stack.is(Reincarnation.ITEMS)) {
                    continue;
                }
                anyItem = true;
                g.renderItem(stack, margin, y);
                g.drawString(font, stack.getHoverName(), margin + 22, y + 4, INK, false);
                boolean can = !waiting && state.points() >= Memory.ITEM.cost && state.items().size() < Reincarnation.MAX_ITEMS;
                int bx = Math.max(margin + 160, margin + 30 + font.width(stack.getHoverName()));
                button(g, font, bx, y + 2, 110, Component.translatable("reincarnation.otherside.seal", Memory.ITEM.cost).getString(), can, mouseX, mouseY,
                        Reincarnation.Action.SEAL_ITEM, slot);
                y += 20;
            }
        }
        if (!anyItem) {
            for (FormattedCharSequence line : font.split(Component.translatable("reincarnation.otherside.no_items"), Math.min(420, width - 2 * margin))) {
                g.drawString(font, line, margin, y, FADED, false);
                y += 10;
            }
        }
        g.disableScissor();
        return y - y0 + 20;
    }

    private static float appear(long since, int n) {
        float t = Mth.clamp((since - 60.0F - n * 45.0F) / 300.0F, 0.0F, 1.0F);
        float u = t - 1.0F;
        return 1.0F + 2.6F * u * u * u + 1.6F * u * u;
    }

    private static void fade(GuiGraphics g, float a) {
        g.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, baseAlpha * Mth.clamp(a, 0.0F, 1.0F));
    }

    private static void unfade(GuiGraphics g) {
        g.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, baseAlpha);
    }

    private static int section(GuiGraphics g, Font font, int width, int y, int margin, Component title, long since, int n) {
        float k = Math.min(1.0F, appear(since, n));
        fade(g, k);
        g.drawString(font, title, margin + Math.round((1.0F - k) * -12.0F), y, ACCENT, false);
        g.fill(margin, y + 10, margin + Math.round((width - 2 * margin) * k), y + 11, 0x30B89CFF);
        unfade(g);
        return y + 16;
    }

    /** The memories of another life: what they hold, and the button that awakens them. */
    private static int awakenCard(GuiGraphics g, Font font, int width, int y, int margin, Reincarnation.Sync state, int mouseX, int mouseY, long since, long now) {
        int w = Math.min(420, width - 2 * margin);
        int x = margin;
        int lines = 0;
        for (Memory memory : Memory.values()) {
            if (memory != Memory.ITEM && state.holds(memory)) {
                lines++;
            }
        }
        int h = 44 + lines * 10 + (state.items().isEmpty() ? 0 : 22) + 20;
        float k = Math.min(1.0F, appear(since, 0));
        fade(g, k);
        Motion.glow(g, x + w / 2.0F, y + h / 2.0F, w * 0.62F, h * 0.9F, Motion.alpha(0.30F + 0.10F * Mth.sin(now / 400.0F), 0xB89CFF));
        g.fill(x, y, x + w, y + h, 0xF0140E26);
        Motion.motes(g, x + 1, y + 1, x + w - 1, y + h - 1, 26, 12.0F, mouseX, mouseY, 0.6F, 0xFFD98A, 0xC8B8FF);
        g.renderOutline(x, y, w, h, 0xC0FFD98A);
        Motion.runner(g, x, y, w, h, now / 6000.0F, 90.0F, 0xFFFFFF, 1.0F);
        Motion.runner(g, x, y, w, h, now / 6000.0F + 0.5F, 90.0F, 0xFFF0C0, 1.0F);
        g.drawString(font, Component.translatable("reincarnation.otherside.awaken_title"), x + 10, y + 8, GOLD, false);
        small(g, font, Component.translatable("reincarnation.otherside.awaken_text").getString(), x + 10, y + 22, w - 20, 0xFFC8B8F0);
        int ly = y + 36;
        for (Memory memory : Memory.values()) {
            if (memory != Memory.ITEM && state.holds(memory)) {
                g.drawString(font, "✦ " + Component.translatable("reincarnation.otherside.memory." + memory.key()).getString(), x + 14, ly, INK, false);
                ly += 10;
            }
        }
        if (!state.items().isEmpty()) {
            int ix = x + 14;
            for (ItemStack stack : state.items()) {
                g.renderItem(stack, ix, ly + 2);
                ix += 20;
            }
            ly += 22;
        }
        unfade(g);
        button(g, font, x + 10, ly + 2, w - 20, Component.translatable("reincarnation.otherside.awaken").getString(), true, mouseX, mouseY,
                Reincarnation.Action.AWAKEN, 0);
        return y + h + 14;
    }

    private static void card(GuiGraphics g, Font font, Memory memory, int x, int y, int mouseX, int mouseY, Reincarnation.Sync state, boolean waiting, float in) {
        boolean held = state.holds(memory) && state.sealedHere();
        boolean over = in > 0.95F && mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
        fade(g, Math.min(1.0F, in));
        MotionCard.begin(g, "memory." + memory.key(), x, y, CARD_W, CARD_H, 0xF0120C20, held ? GOLD & 0xFFFFFF : 0xB89CFF, held, over, in);
        g.drawString(font, Component.translatable("reincarnation.otherside.memory." + memory.key()), x + 9, y + 5, INK, false);
        int ly = y + 16;
        for (FormattedCharSequence line : font.split(Component.translatable("reincarnation.otherside.memory." + memory.key() + ".desc"), (int) ((CARD_W - 16) / 0.75F))) {
            if (ly > y + CARD_H - 22) {
                break;
            }
            g.pose().pushPose();
            g.pose().translate(x + 9, ly, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(font, line, 0, 0, 0xFFB0A4CC, false);
            g.pose().popPose();
            ly += 8;
        }
        boolean can = !waiting && state.points() >= memory.cost;
        String label = Component.translatable(held ? "reincarnation.otherside.seal_again" : "reincarnation.otherside.seal", memory.cost).getString();
        button(g, font, x + 8, y + CARD_H - 15, CARD_W - 16, label, can, mouseX, mouseY, Reincarnation.Action.SEAL, memory.ordinal());
        g.pose().popPose();
        unfade(g);
    }

    private static void button(GuiGraphics g, Font font, int x, int y, int w, String label, boolean can, int mouseX, int mouseY, int action, int value) {
        MotionCard.button(g, "seal." + action + "." + value, label, x, y, w, 11, action == Reincarnation.Action.AWAKEN ? 0xFFD98A : 0xB89CFF, can, true, mouseX, mouseY);
        if (can) {
            HITS.add(new Hit(x, y, x + w, y + 11, action, value));
        }
    }

    private static void small(GuiGraphics g, Font font, String text, int x, int y, int width, int color) {
        String cut = font.plainSubstrByWidth(text, (int) (width / 0.75F));
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, cut, 0, 0, color, false);
        g.pose().popPose();
    }

    public static boolean click(double mouseX, double mouseY) {
        for (Hit hit : HITS) {
            if (mouseX >= hit.x0 && mouseX < hit.x1 && mouseY >= hit.y0 && mouseY < hit.y1) {
                ReincarnationClient.send(hit.action, hit.value);
                boolean great = hit.action == Reincarnation.Action.AWAKEN;
                Motion.kick("seal." + hit.action + "." + hit.value + ".sink", 22.0F);
                Motion.burstFrom(hit.x0, hit.y0, hit.x1 - hit.x0, hit.y1 - hit.y0, great ? 0xFFD98A : 0xB89CFF, great ? 70 : 32);
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                        hit.action == Reincarnation.Action.AWAKEN ? SoundEvents.TOTEM_USE : SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.6F));
                return true;
            }
        }
        return false;
    }
}
