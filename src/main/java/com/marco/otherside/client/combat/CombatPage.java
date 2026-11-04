package com.marco.otherside.client.combat;

import com.marco.otherside.OtherSide;
import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.CombatPayloads;
import com.marco.otherside.combat.CombatSkill;
import com.marco.otherside.combat.Move;
import com.marco.otherside.combat.Style;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The F6 screen's Combat tab (a dark forge: near-black red, ember lines): its header shows the mode, the Combat Points and
 * the keys; its two pages are the <b>Skills</b> (the dodges, the passives and the new blows as cards, each bought with
 * Combat Points and equipped from here) and the <b>Weapons and Blows</b> (each way of fighting: its weapon, its combo
 * blow by blow and its special, with a figure striking them).
 * <p>
 * It moves: embers drift up, slashes of light cross the page now and then; the cards come in one after another, rise and
 * glow under the mouse, the equipped ones with a light running round their border, the affordable buttons pulsing; a
 * skill learned bursts into sparks; the points count up to their number; the figure strikes the picked style's blows,
 * the one being struck lit in its row.
 */
public final class CombatPage {

    public static final int BAND = 0xFF1A0E0D;
    public static final int ACCENT = 0xFFFF8A4A;
    private static final int INK = 0xFFEDE2D6;
    private static final int FADED = 0xFF8C7A70;
    private static final int GOLD = 0xFFFFD36B;
    private static final int CARD = 0xE0190F0E;
    private static final int CARD_W = 168;
    private static final int CARD_H = 62;
    private static final int GAP = 8;
    private static final int ROW_H = 50;

    /** A button drawn this frame: where it is, and what it does (a style row: {@code action} -1, the style in {@code slot}). */
    private record Hit(int x0, int y0, int x1, int y1, int action, CombatSkill skill, int slot) {
    }

    /** A skill just learned: its card's middle, when, its colour. */
    private record Burst(float x, float y, long at, int color) {
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static final List<Burst> BURSTS = new ArrayList<>();
    /** How lifted each card is under the mouse (eased), by skill. */
    private static final float[] LIFT = new float[CombatSkill.values().length];
    /** The points shown (counting toward the number), and when they last went up. */
    private static float shownPoints = -1.0F;
    private static int lastPoints;
    private static long pointsAt;
    /** The style picked on the weapons page (the figure strikes its blows), and the one under the mouse. */
    private static Style picked;
    private static Style hovered;
    /** The shader colour's alpha when the page began drawing (the screen fading in), cards faded on top of it. */
    private static float baseAlpha = 1.0F;
    private static long lastFrame;

    private CombatPage() {
    }

    // ---------------------------------------------------------------------
    // Background and header
    // ---------------------------------------------------------------------

    public static void background(GuiGraphics g, int width, int height, int strip, int header, int sub, int margin) {
        g.fillGradient(0, 0, width, height, 0xFA120A0A, 0xFA080505);
        long now = Util.getMillis();
        // a slow glow breathing up from the bottom
        int glow = (int) (18 + 12 * Mth.sin(now / 900.0F));
        g.fillGradient(0, height / 2, width, height, 0x00FF5A2A, glow << 24 | 0x5A1A0C);
        g.fill(0, strip, width, header, BAND);
        g.fill(0, header, width, header + sub, 0xFA140B0A);
        // the rule under the sub-tabs, with a spark running along it
        g.fill(margin, header + sub, width - margin, header + sub + 1, 0x50FF8A4A);
        float run = (now % 3200L) / 3200.0F;
        int rx = margin + Math.round(run * (width - 2 * margin));
        for (int i = 0; i < 24; i++) {
            int a = (int) ((1.0F - i / 24.0F) * 200);
            g.fill(rx - i, header + sub, rx - i + 1, header + sub + 1, a << 24 | 0xFFC08A);
        }
        // embers drifting up the page
        for (int i = 0; i < 46; i++) {
            float seed = i * 37.7F;
            float x = (Mth.sin(seed) * 0.5F + 0.5F) * width + Mth.sin(now / 1400.0F + i) * 8.0F;
            float life = ((now / 22.0F + i * 53.0F) % (height - header)) / (height - header);
            float y = height - life * (height - header - sub);
            int a = (int) ((1.0F - life) * 110.0F);
            int s = i % 5 == 0 ? 2 : 1;
            g.fill(Math.round(x), Math.round(y), Math.round(x) + s, Math.round(y) + s, a << 24 | (i % 3 == 0 ? 0xFFD07A : 0xFF9A4A));
        }
        // now and then a slash of light crosses the page
        long cycle = 2900L;
        long phase = now % cycle;
        if (phase < 420L) {
            float p = phase / 420.0F;
            int n = (int) (now / cycle);
            float cy = header + sub + (height - header - sub) * (0.25F + 0.5F * ((n * 0.618F) % 1.0F));
            float angle = (n % 2 == 0 ? -1.0F : 1.0F) * (14.0F + (n * 7) % 12);
            float len = width * 1.2F;
            float head = -len / 2.0F + len * (1.0F - (1.0F - p) * (1.0F - p));
            float tail = head - len * 0.35F * (1.0F - p);
            int a = (int) (Mth.sin(p * Mth.PI) * 120.0F);
            g.pose().pushPose();
            g.pose().translate(width / 2.0F, cy, 0.0F);
            g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
            g.fill(Math.round(tail), 0, Math.round(head), 1, a << 24 | 0xFFE0C0);
            g.fill(Math.round(tail + (head - tail) * 0.4F), -1, Math.round(head), 2, (a / 3) << 24 | 0xFF9A4A);
            g.pose().popPose();
        }
    }

    /** The header in the toolbar: the title, the mode on or off, the points, the keys. */
    public static void header(GuiGraphics g, Font font, int width, int top, int toolbar, int margin) {
        CombatPayloads.Sync state = CombatClient.state();
        long now = Util.getMillis();
        int y = top + 8;
        g.drawString(font, Component.translatable("combat.otherside.title"), margin, y, INK, false);
        boolean on = CombatClient.mode();
        Component status = Component.translatable(on ? "combat.otherside.status_on" : "combat.otherside.status_off",
                CombatClient.TOGGLE_KEY.getTranslatedKeyMessage());
        int sx = margin + font.width(Component.translatable("combat.otherside.title")) + 10;
        int chip = on ? ((int) (0x50 + 0x28 * Mth.sin(now / 260.0F)) << 24 | 0xE8503A) : 0x40303030;
        g.fill(sx - 3, y - 2, sx + font.width(status) + 3, y + 9, chip);
        g.drawString(font, status, sx, y, on ? 0xFFFFB08A : FADED, false);
        // the points count up to their number, flashing gold when they rise
        int points = state != null ? state.points() : 0;
        if (shownPoints < 0.0F) {
            shownPoints = points;
            lastPoints = points;
        }
        if (points > lastPoints) {
            pointsAt = now;
        }
        lastPoints = points;
        shownPoints += (points - shownPoints) * 0.15F;
        if (Math.abs(points - shownPoints) < 0.5F) {
            shownPoints = points;
        }
        float flash = Mth.clamp(1.0F - (now - pointsAt) / 700.0F, 0.0F, 1.0F);
        Component text = Component.translatable("combat.otherside.points", Math.round(shownPoints));
        int px = width - margin - font.width(text);
        if (flash > 0.0F) {
            g.fill(px - 3, y - 2, px + font.width(text) + 3, y + 9, (int) (flash * 90) << 24 | 0xFFD36B);
        }
        g.pose().pushPose();
        float pop = 1.0F + flash * 0.15F;
        g.pose().translate(px + font.width(text) / 2.0F, y + 4, 0.0F);
        g.pose().scale(pop, pop, 1.0F);
        g.drawString(font, text, -font.width(text) / 2, -4, flash > 0.0F ? 0xFFFFF2C0 : GOLD, false);
        g.pose().popPose();
        Component keys = Component.translatable("combat.otherside.keys", CombatClient.TOGGLE_KEY.getTranslatedKeyMessage(),
                CombatClient.DODGE_KEY.getTranslatedKeyMessage(), CombatClient.SPECIAL_KEY.getTranslatedKeyMessage());
        small(g, font, keys.getString(), margin, y + 14, width - 2 * margin, FADED);
        if (toolbar > 50) {
            small(g, font, Component.translatable("combat.otherside.earn").getString(), margin, y + 24, width - 2 * margin, 0xFF6E5E56);
        }
    }

    // ---------------------------------------------------------------------
    // The pages
    // ---------------------------------------------------------------------

    /**
     * Draws the page {@code sub} (0 skills, 1 weapons) from {@code top}, scrolled, {@code since} milliseconds after it
     * appeared (its cards coming in); returns its full height.
     */
    public static int render(GuiGraphics g, Font font, int sub, int width, int height, int top, int scroll, int margin, int mouseX, int mouseY, long since) {
        HITS.clear();
        long now = Util.getMillis();
        float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        baseAlpha = RenderSystem.getShaderColor()[3];
        g.enableScissor(0, top, width, height);
        int y0 = top + 10 - scroll;
        int h = sub == 0 ? skills(g, font, width, y0, margin, mouseX, mouseY, since, dt) : weapons(g, font, width, height, top, y0, margin, mouseX, mouseY, since);
        bursts(g, now);
        g.disableScissor();
        return h - y0 + 20;
    }

    /** How far the {@code n}-th thing of the page has come in, 0 to 1 (overshooting a little): one after another. */
    private static float appear(long since, int n) {
        float t = Mth.clamp((since - 60.0F - n * 45.0F) / 300.0F, 0.0F, 1.0F);
        float u = t - 1.0F;
        return 1.0F + 2.6F * u * u * u + 1.6F * u * u;
    }

    /** Begins drawing faded to {@code a} (on top of the screen's own fade): the batch so far drawn first. */
    private static void fade(GuiGraphics g, float a) {
        g.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, baseAlpha * Mth.clamp(a, 0.0F, 1.0F));
    }

    private static void unfade(GuiGraphics g) {
        g.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, baseAlpha);
    }

    private static int skills(GuiGraphics g, Font font, int width, int y, int margin, int mouseX, int mouseY, long since, float dt) {
        CombatPayloads.Sync state = CombatClient.state();
        int cols = Math.max(1, (width - 2 * margin + GAP) / (CARD_W + GAP));
        int n = 0;
        for (CombatSkill.Slot slot : CombatSkill.Slot.values()) {
            float k = appear(since, n);
            fade(g, Math.min(1.0F, k));
            Component title = Component.translatable("combat.otherside.slot." + slot.name().toLowerCase(Locale.ROOT));
            g.drawString(font, title, margin + Math.round((1.0F - Math.min(1.0F, k)) * -12.0F), y, ACCENT, false);
            int rule = Math.round((width - 2 * margin) * Math.min(1.0F, k));
            g.fill(margin, y + 10, margin + rule, y + 11, 0x30FF8A4A);
            unfade(g);
            y += 16;
            n++;
            int i = 0;
            for (CombatSkill skill : CombatSkill.values()) {
                if (skill.slot != slot) {
                    continue;
                }
                int x = margin + (i % cols) * (CARD_W + GAP);
                int cy = y + (i / cols) * (CARD_H + GAP);
                card(g, font, skill, state, x, cy, mouseX, mouseY, appear(since, n), dt);
                i++;
                n++;
            }
            y += ((i + cols - 1) / cols) * (CARD_H + GAP) + 6;
        }
        return y;
    }

    private static void card(GuiGraphics g, Font font, CombatSkill skill, CombatPayloads.Sync state, int x, int y, int mouseX, int mouseY, float in, float dt) {
        boolean known = state != null && state.knows(skill);
        boolean on = state != null && state.has(skill);
        boolean over = in > 0.95F && mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
        int idx = skill.ordinal();
        LIFT[idx] += ((over ? 1.0F : 0.0F) - LIFT[idx]) * Math.min(1.0F, dt * 14.0F);
        float lift = LIFT[idx];
        long now = Util.getMillis();
        if (in <= 0.0F) {
            return;
        }
        fade(g, Math.min(1.0F, in));
        g.pose().pushPose();
        // coming in: rising and growing into place; under the mouse: lifted a little
        float cx = x + CARD_W / 2.0F;
        float cy = y + CARD_H / 2.0F;
        float scale = (0.85F + 0.15F * in) * (1.0F + 0.03F * lift);
        g.pose().translate(cx, cy + (1.0F - Math.min(1.0F, in)) * 14.0F - 2.0F * lift, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
        // the glow round a lifted card, in the skill's colour
        if (lift > 0.02F) {
            int a = (int) (lift * (60 + 30 * Mth.sin(now / 180.0F)));
            g.fill(x - 3, y - 3, x + CARD_W + 3, y + CARD_H + 3, a << 24 | skill.color & 0xFFFFFF);
        }
        g.fill(x, y, x + CARD_W, y + CARD_H, lift > 0.5F ? 0xF0231514 : CARD);
        g.renderOutline(x, y, CARD_W, CARD_H, on ? skill.color : known ? 0x60FFFFFF : 0x30FFFFFF);
        if (on) {
            runner(g, x, y, CARD_W, CARD_H, skill.color, (now % 2400L) / 2400.0F + idx * 0.13F);
        }
        g.fill(x, y, x + 3, y + CARD_H, known ? skill.color : 0xFF3A2A26);
        // a shine sweeping across when the mouse comes onto it
        if (lift > 0.02F && lift < 0.98F && over) {
            int sx = x + Math.round(lift * (CARD_W + 30)) - 20;
            for (int i = 0; i < 10; i++) {
                int a = (int) ((1.0F - Math.abs(i - 5) / 5.0F) * 50);
                g.fill(Math.max(x, sx + i), y + 1, Math.min(x + CARD_W, sx + i + 1), y + CARD_H - 1, a << 24 | 0xFFFFFF);
            }
        }
        g.drawString(font, Component.translatable("combat.otherside.skill." + skill.key()), x + 8, y + 5, known ? INK : FADED, false);
        int ly = y + 16;
        for (FormattedCharSequence line : font.split(Component.translatable("combat.otherside.skill." + skill.key() + ".desc"), (int) ((CARD_W - 14) / 0.75F))) {
            if (ly > y + CARD_H - 22) {
                break;
            }
            g.pose().pushPose();
            g.pose().translate(x + 8, ly, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(font, line, 0, 0, 0xFFB8A89C, false);
            g.pose().popPose();
            ly += 8;
        }
        // the buttons along the bottom
        int by = y + CARD_H - 15;
        if (!known) {
            boolean can = state != null && state.points() >= skill.cost;
            button(g, font, Component.translatable("combat.otherside.learn", skill.cost), x + 8, by, CARD_W - 16, can, false, can, mouseX, mouseY,
                    new Hit(0, 0, 0, 0, CombatPayloads.Action.LEARN, skill, 0));
        } else if (skill.slot == CombatSkill.Slot.DODGE) {
            button(g, font, Component.translatable(on ? "combat.otherside.equipped" : "combat.otherside.equip"), x + 8, by, CARD_W - 16, !on, on, false, mouseX, mouseY,
                    new Hit(0, 0, 0, 0, CombatPayloads.Action.EQUIP, skill, 0));
        } else if (skill.slot == CombatSkill.Slot.PASSIVE) {
            int w = (CARD_W - 20) / 2;
            for (int s = 0; s < CombatSkill.PASSIVE_SLOTS; s++) {
                boolean inSlot = state != null && (s == 0 ? state.passive0() : state.passive1()) == skill.ordinal();
                button(g, font, Component.translatable("combat.otherside.slot_n", s + 1), x + 8 + s * (w + 4), by, w, true, inSlot, false, mouseX, mouseY,
                        new Hit(0, 0, 0, 0, CombatPayloads.Action.EQUIP, skill, s));
            }
        } else {
            small(g, font, Component.translatable("combat.otherside.always").getString(), x + 8, by + 3, CARD_W - 16, skill.color);
        }
        g.pose().popPose();
        unfade(g);
    }

    /** A bright segment of light running round the border of a box ({@code phase}: how far round, 0 to 1). */
    private static void runner(GuiGraphics g, int x, int y, int w, int h, int color, float phase) {
        int perimeter = 2 * (w + h);
        int head = Math.round((phase % 1.0F) * perimeter);
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < 26; i++) {
            int p = Math.floorMod(head - i, perimeter);
            int a = (int) ((1.0F - i / 26.0F) * 255);
            int px;
            int py;
            if (p < w) {
                px = x + p;
                py = y;
            } else if (p < w + h) {
                px = x + w - 1;
                py = y + p - w;
            } else if (p < 2 * w + h) {
                px = x + w - 1 - (p - w - h);
                py = y + h - 1;
            } else {
                px = x;
                py = y + h - 1 - (p - 2 * w - h);
            }
            g.fill(px, py, px + 1, py + 1, a << 24 | rgb);
        }
    }

    private static void button(GuiGraphics g, Font font, Component label, int x, int y, int w, boolean active, boolean lit, boolean pulse,
                               int mouseX, int mouseY, Hit what) {
        boolean over = active && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 11;
        int fill = lit ? 0xC0B8502A : over ? 0xC0603020 : active ? 0xA0301A16 : 0x80201412;
        g.fill(x, y, x + w, y + 11, fill);
        if (pulse && !over) {
            int a = (int) (40 + 40 * Mth.sin(Util.getMillis() / 220.0F));
            g.fill(x, y, x + w, y + 11, a << 24 | 0xFF8A4A);
        }
        g.renderOutline(x, y, w, 11, lit ? 0xFFFF9A5A : active ? 0x80FF8A4A : 0x40806050);
        String text = font.plainSubstrByWidth(label.getString(), (int) ((w - 4) / 0.75F));
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F - font.width(text) * 0.375F, y + 2.5F, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, active || lit ? 0xFFFFFFFF : FADED, false);
        g.pose().popPose();
        if (active) {
            HITS.add(new Hit(x, y, x + w, y + 11, what.action, what.skill, what.slot));
        }
    }

    /** The weapons and the blows of each way of fighting, the figure striking the picked one's on the right. */
    private static int weapons(GuiGraphics g, Font font, int width, int height, int top, int y, int margin, int mouseX, int mouseY, long since) {
        CombatPayloads.Sync state = CombatClient.state();
        boolean extended = state != null && state.has(CombatSkill.EXTENDED_COMBO);
        if (picked == null) {
            Minecraft mc = Minecraft.getInstance();
            picked = mc.player != null ? Style.of(mc.player.getMainHandItem()) : Style.SWORD;
        }
        boolean stage = width >= 420;
        int stageW = stage ? Mth.clamp(width / 3, 140, 220) : 0;
        int right = width - margin - (stage ? stageW + 10 : 0);
        Style show = hovered != null ? hovered : picked;
        hovered = null;
        long now = Util.getMillis();
        int n = 0;
        for (Style style : Style.values()) {
            float k = appear(since, n++);
            if (k <= 0.0F) {
                y += ROW_H;
                continue;
            }
            String key = style.name().toLowerCase(Locale.ROOT);
            boolean over = mouseX >= margin && mouseX < right && mouseY >= y && mouseY < y + ROW_H - 6 && mouseY >= top;
            if (over) {
                hovered = style;
            }
            boolean lit = style == show;
            fade(g, Math.min(1.0F, k));
            g.pose().pushPose();
            g.pose().translate((1.0F - Math.min(1.0F, k)) * -30.0F, 0.0F, 0.0F);
            g.fill(margin, y, right, y + ROW_H - 6, lit ? 0xF0261513 : CARD);
            int bar = lit ? (int) (0xC0 + 0x3F * Mth.sin(now / 200.0F)) << 24 | ACCENT & 0xFFFFFF : ACCENT;
            g.fill(margin, y, margin + (lit ? 4 : 3), y + ROW_H - 6, bar);
            if (lit) {
                g.renderOutline(margin, y, right - margin, ROW_H - 6, 0x60FF8A4A);
            }
            // the weapon's icon bobbing a little when lit
            g.pose().pushPose();
            g.pose().translate(0.0F, lit ? Mth.sin(now / 300.0F) * 1.5F : 0.0F, 0.0F);
            g.renderFakeItem(new ItemStack(icon(style)), margin + 8, y + 6);
            g.pose().popPose();
            g.drawString(font, Component.translatable("combat.otherside.style." + key), margin + 30, y + 5, INK, false);
            small(g, font, Component.translatable("combat.otherside.style." + key + ".desc").getString(), margin + 30, y + 16, right - margin - 40, 0xFFB8A89C);
            // the combo, the blow the figure is striking now lit in gold
            List<Move> seq = CombatPreview.sequence(style, extended);
            int playing = lit && stage ? CombatPreview.playing() : -1;
            float cx = margin + 30;
            String label = Component.translatable("combat.otherside.combo", "").getString();
            cx = smallAt(g, font, label, cx, y + 25, INK, right);
            for (int i = 0; i < seq.size() - 1; i++) {
                if (i > 0) {
                    cx = smallAt(g, font, "  →  ", cx, y + 25, FADED, right);
                }
                String move = Component.translatable("combat.otherside.move." + seq.get(i).name().toLowerCase(Locale.ROOT)).getString();
                if (i == playing) {
                    g.fill(Math.round(cx) - 1, y + 24, Math.round(cx + font.width(move) * 0.75F) + 1, y + 32, 0x60FF8A4A);
                }
                cx = smallAt(g, font, move, cx, y + 25, i == playing ? 0xFFFFF0B0 : INK, right);
            }
            boolean special = playing == seq.size() - 1;
            Component sp = Component.translatable("combat.otherside.special", Component.translatable("combat.otherside.move." + style.special.name().toLowerCase(Locale.ROOT)),
                    CombatClient.SPECIAL_KEY.getTranslatedKeyMessage());
            if (special) {
                g.fill(margin + 29, y + 33, margin + 31 + Math.round(font.width(sp) * 0.75F), y + 41, (int) (0x50 + 0x30 * Mth.sin(now / 90.0F)) << 24 | 0xFFB040);
            }
            small(g, font, sp.getString(), margin + 30, y + 34, right - margin - 40, special ? 0xFFFFF0B0 : GOLD);
            g.pose().popPose();
            unfade(g);
            HITS.add(new Hit(margin, Math.max(top, y), right, y + ROW_H - 6, -1, CombatSkill.ROLL, style.ordinal()));
            y += ROW_H;
        }
        // how to fight
        y += 4;
        g.drawString(font, Component.translatable("combat.otherside.controls"), margin, y, ACCENT, false);
        g.fill(margin, y + 10, right, y + 11, 0x30FF8A4A);
        y += 16;
        for (String line : Component.translatable("combat.otherside.controls.text").getString().split("\n")) {
            small(g, font, line, margin, y, right - margin, 0xFFB8A89C);
            y += 9;
        }
        if (stage) {
            stage(g, font, show, extended, width - margin - stageW, top + 8, width - margin, height - 8, since);
        }
        return y;
    }

    /** The figure's stage: a dark panel, a lit floor, the figure striking {@code style}'s blows, the blow's name under it. */
    private static void stage(GuiGraphics g, Font font, Style style, boolean extended, int x0, int y0, int x1, int y1, long since) {
        float k = Mth.clamp((since - 150.0F) / 400.0F, 0.0F, 1.0F);
        if (k <= 0.0F) {
            return;
        }
        long now = Util.getMillis();
        fade(g, k);
        g.fill(x0, y0, x1, y1, 0xD00C0707);
        g.renderOutline(x0, y0, x1 - x0, y1 - y0, 0x50FF8A4A);
        float cx = (x0 + x1) / 2.0F;
        int floor = y1 - 30;
        // the floor: a glowing ellipse, pulsing
        int rx = (x1 - x0) / 2 - 12;
        for (int i = 0; i < 8; i++) {
            float f = i / 8.0F;
            int a = (int) ((1.0F - f) * (40 + 15 * Mth.sin(now / 400.0F)));
            int w = Math.round(rx * (0.4F + 0.6F * f));
            int h = Math.max(1, Math.round(6 * (0.4F + 0.6F * f)));
            g.fill(Math.round(cx) - w, floor - h / 2, Math.round(cx) + w, floor + h / 2 + 1, a << 24 | 0xFF6A2A);
        }
        float size = Math.min((x1 - x0) * 0.42F, (floor - y0 - 24) / 2.1F);
        ItemStack weapon = new ItemStack(icon(style));
        if (style == Style.FISTS) {
            weapon = ItemStack.EMPTY;
        }
        // the figure drawn on top of the panel (its own lighting, in front)
        g.flush();
        g.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);
        CombatPreview.render(g, cx, floor, size * (0.92F + 0.08F * k), style, extended, weapon);
        g.disableScissor();
        // the blow being struck, named under the floor
        int playing = CombatPreview.playing();
        List<Move> seq = CombatPreview.sequence(style, extended);
        String name = playing >= 0 ? Component.translatable("combat.otherside.move." + seq.get(playing).name().toLowerCase(Locale.ROOT)).getString()
                : Component.translatable("combat.otherside.style." + style.name().toLowerCase(Locale.ROOT)).getString();
        int color = playing == seq.size() - 1 ? 0xFFFFC060 : playing >= 0 ? INK : FADED;
        g.drawCenteredString(font, name, Math.round(cx), y1 - 18, color);
        // the beats of the sequence as dots
        int dots = seq.size();
        int dx = Math.round(cx) - dots * 4;
        for (int i = 0; i < dots; i++) {
            boolean now2 = i == playing;
            int c = i == dots - 1 ? 0xFFFFB040 : 0xFFFF8A4A;
            g.fill(dx + i * 8, y1 - 7, dx + i * 8 + (now2 ? 5 : 3), y1 - (now2 ? 2 : 4), now2 ? c : (c & 0xFFFFFF) | 0x60000000);
        }
        unfade(g);
    }

    /** The bursts of sparks from skills just learned. */
    private static void bursts(GuiGraphics g, long now) {
        BURSTS.removeIf(b -> now - b.at > 700L);
        for (Burst b : BURSTS) {
            float p = (now - b.at) / 700.0F;
            float r = 6.0F + 60.0F * (1.0F - (1.0F - p) * (1.0F - p));
            int a = (int) ((1.0F - p) * 230);
            int rgb = b.color & 0xFFFFFF;
            for (int i = 0; i < 24; i++) {
                float ang = i * Mth.TWO_PI / 24.0F + p * 0.6F;
                float rr = r * (i % 2 == 0 ? 1.0F : 0.75F);
                int px = Math.round(b.x + Mth.cos(ang) * rr);
                int py = Math.round(b.y + Mth.sin(ang) * rr * 0.6F);
                int s = i % 3 == 0 ? 2 : 1;
                g.fill(px, py, px + s, py + s, a << 24 | rgb);
            }
            if (p < 0.3F) {
                int fa = (int) ((0.3F - p) / 0.3F * 120);
                g.fill(Math.round(b.x - CARD_W / 2.0F), Math.round(b.y - CARD_H / 2.0F), Math.round(b.x + CARD_W / 2.0F), Math.round(b.y + CARD_H / 2.0F),
                        fa << 24 | rgb);
            }
        }
    }

    private static Item icon(Style style) {
        return switch (style) {
            case FISTS -> Items.LEATHER;
            case SWORD -> Items.IRON_SWORD;
            case AXE -> Items.IRON_AXE;
            case LONGSWORD -> OtherSide.LONGSWORD.get();
            case GREATSWORD -> OtherSide.GREATSWORD.get();
            case SPEAR -> OtherSide.SPEAR.get();
            case DAGGERS -> OtherSide.DAGGERS.get();
        };
    }

    private static void small(GuiGraphics g, Font font, String text, int x, int y, int width, int color) {
        String cut = font.plainSubstrByWidth(text, (int) (width / 0.75F));
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, cut, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Small text at ({@code x}, {@code y}), stopping at {@code right}; returns where the next text goes. */
    private static float smallAt(GuiGraphics g, Font font, String text, float x, int y, int color, int right) {
        if (x >= right - 4) {
            return x;
        }
        String cut = font.plainSubstrByWidth(text, (int) ((right - 4 - x) / 0.75F));
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, cut, 0, 0, color, false);
        g.pose().popPose();
        return x + font.width(cut) * 0.75F;
    }

    /** A click on the page: a button of a card (learn, equip), or a style's row (its blows shown by the figure). */
    public static boolean click(double mouseX, double mouseY) {
        for (Hit hit : HITS) {
            if (mouseX >= hit.x0 && mouseX < hit.x1 && mouseY >= hit.y0 && mouseY < hit.y1) {
                Minecraft mc = Minecraft.getInstance();
                if (hit.action < 0) {
                    picked = Style.values()[hit.slot];
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.4F));
                    return true;
                }
                CombatClient.send(hit.action, hit.skill.ordinal(), hit.slot);
                boolean learn = hit.action == CombatPayloads.Action.LEARN;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(learn ? SoundEvents.SMITHING_TABLE_USE : SoundEvents.ARMOR_EQUIP_IRON.value(), 1.2F));
                if (learn) {
                    // the card's middle: the button is along its bottom
                    BURSTS.add(new Burst((hit.x0 + hit.x1) / 2.0F, hit.y0 + 15.0F - CARD_H / 2.0F, Util.getMillis(), hit.skill.color));
                }
                return true;
            }
        }
        return false;
    }

    /** Development aid (the combat demo): the style picked on the weapons page. */
    public static void pick(Style style) {
        picked = style;
    }
}
