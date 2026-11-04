package com.marco.otherside.client.combat;

import com.marco.otherside.OtherSide;
import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.CombatPayloads;
import com.marco.otherside.combat.CombatSkill;
import com.marco.otherside.combat.Move;
import com.marco.otherside.combat.Style;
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
 * blow by blow and its special).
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

    /** A button drawn this frame: where it is, and what it does. */
    private record Hit(int x0, int y0, int x1, int y1, int action, CombatSkill skill, int slot) {
    }

    private static final List<Hit> HITS = new ArrayList<>();

    private CombatPage() {
    }

    // ---------------------------------------------------------------------
    // Background and header
    // ---------------------------------------------------------------------

    public static void background(GuiGraphics g, int width, int height, int strip, int header, int sub, int margin) {
        g.fillGradient(0, 0, width, height, 0xFA120A0A, 0xFA080505);
        g.fill(0, strip, width, header, BAND);
        g.fill(0, header, width, header + sub, 0xFA140B0A);
        g.fill(margin, header + sub, width - margin, header + sub + 1, 0x50FF8A4A);
        // embers drifting up the page
        long now = Util.getMillis();
        for (int i = 0; i < 40; i++) {
            float seed = i * 37.7F;
            float x = (Mth.sin(seed) * 0.5F + 0.5F) * width + Mth.sin(now / 1400.0F + i) * 8.0F;
            float life = ((now / 22.0F + i * 53.0F) % (height - header)) / (height - header);
            float y = height - life * (height - header - sub);
            int a = (int) ((1.0F - life) * 90.0F);
            g.fill(Math.round(x), Math.round(y), Math.round(x) + 1, Math.round(y) + 1, a << 24 | 0xFF9A4A);
        }
    }

    /** The header in the toolbar: the title, the mode on or off, the points, the keys. */
    public static void header(GuiGraphics g, Font font, int width, int top, int toolbar, int margin) {
        CombatPayloads.Sync state = CombatClient.state();
        int y = top + 8;
        g.drawString(font, Component.translatable("combat.otherside.title"), margin, y, INK, false);
        boolean on = CombatClient.mode();
        Component status = Component.translatable(on ? "combat.otherside.status_on" : "combat.otherside.status_off",
                CombatClient.TOGGLE_KEY.getTranslatedKeyMessage());
        int sx = margin + font.width(Component.translatable("combat.otherside.title")) + 10;
        g.fill(sx - 3, y - 2, sx + font.width(status) + 3, y + 9, on ? 0x60E8503A : 0x40303030);
        g.drawString(font, status, sx, y, on ? 0xFFFFB08A : FADED, false);
        Component points = Component.translatable("combat.otherside.points", state != null ? state.points() : 0);
        g.drawString(font, points, width - margin - font.width(points), y, GOLD, false);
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

    /** Draws the page {@code sub} (0 skills, 1 weapons) from {@code top}, scrolled; returns its full height. */
    public static int render(GuiGraphics g, Font font, int sub, int width, int height, int top, int scroll, int margin, int mouseX, int mouseY) {
        HITS.clear();
        g.enableScissor(0, top, width, height);
        int h = sub == 0 ? skills(g, font, width, top + 10 - scroll, margin, mouseX, mouseY) : weapons(g, font, width, top + 10 - scroll, margin);
        g.disableScissor();
        return h - (top + 10 - scroll) + 20;
    }

    private static int skills(GuiGraphics g, Font font, int width, int y, int margin, int mouseX, int mouseY) {
        CombatPayloads.Sync state = CombatClient.state();
        int cols = Math.max(1, (width - 2 * margin + GAP) / (CARD_W + GAP));
        for (CombatSkill.Slot slot : CombatSkill.Slot.values()) {
            g.drawString(font, Component.translatable("combat.otherside.slot." + slot.name().toLowerCase(Locale.ROOT)), margin, y, ACCENT, false);
            g.fill(margin, y + 10, width - margin, y + 11, 0x30FF8A4A);
            y += 16;
            int i = 0;
            for (CombatSkill skill : CombatSkill.values()) {
                if (skill.slot != slot) {
                    continue;
                }
                int x = margin + (i % cols) * (CARD_W + GAP);
                int cy = y + (i / cols) * (CARD_H + GAP);
                card(g, font, skill, state, x, cy, mouseX, mouseY);
                i++;
            }
            y += ((i + cols - 1) / cols) * (CARD_H + GAP) + 6;
        }
        return y;
    }

    private static void card(GuiGraphics g, Font font, CombatSkill skill, CombatPayloads.Sync state, int x, int y, int mouseX, int mouseY) {
        boolean known = state != null && state.knows(skill);
        boolean on = state != null && state.has(skill);
        boolean over = mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
        g.fill(x, y, x + CARD_W, y + CARD_H, over ? 0xF0231514 : CARD);
        g.renderOutline(x, y, CARD_W, CARD_H, on ? skill.color : known ? 0x60FFFFFF : 0x30FFFFFF);
        g.fill(x, y, x + 3, y + CARD_H, known ? skill.color : 0xFF3A2A26);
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
            button(g, font, Component.translatable("combat.otherside.learn", skill.cost), x + 8, by, CARD_W - 16, can, false, mouseX, mouseY,
                    new Hit(0, 0, 0, 0, CombatPayloads.Action.LEARN, skill, 0));
        } else if (skill.slot == CombatSkill.Slot.DODGE) {
            button(g, font, Component.translatable(on ? "combat.otherside.equipped" : "combat.otherside.equip"), x + 8, by, CARD_W - 16, !on, on, mouseX, mouseY,
                    new Hit(0, 0, 0, 0, CombatPayloads.Action.EQUIP, skill, 0));
        } else if (skill.slot == CombatSkill.Slot.PASSIVE) {
            int w = (CARD_W - 20) / 2;
            for (int s = 0; s < CombatSkill.PASSIVE_SLOTS; s++) {
                boolean inSlot = state != null && (s == 0 ? state.passive0() : state.passive1()) == skill.ordinal();
                button(g, font, Component.translatable("combat.otherside.slot_n", s + 1), x + 8 + s * (w + 4), by, w, true, inSlot, mouseX, mouseY,
                        new Hit(0, 0, 0, 0, CombatPayloads.Action.EQUIP, skill, s));
            }
        } else {
            small(g, font, Component.translatable("combat.otherside.always").getString(), x + 8, by + 3, CARD_W - 16, skill.color);
        }
    }

    private static void button(GuiGraphics g, Font font, Component label, int x, int y, int w, boolean active, boolean lit, int mouseX, int mouseY, Hit what) {
        boolean over = active && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 11;
        int fill = lit ? 0xC0B8502A : over ? 0xC0603020 : active ? 0xA0301A16 : 0x80201412;
        g.fill(x, y, x + w, y + 11, fill);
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

    /** The weapons and the blows of each way of fighting. */
    private static int weapons(GuiGraphics g, Font font, int width, int y, int margin) {
        CombatPayloads.Sync state = CombatClient.state();
        boolean extended = state != null && state.has(CombatSkill.EXTENDED_COMBO);
        for (Style style : Style.values()) {
            String key = style.name().toLowerCase(Locale.ROOT);
            g.fill(margin, y, width - margin, y + 44, CARD);
            g.fill(margin, y, margin + 3, y + 44, ACCENT);
            g.renderFakeItem(new ItemStack(icon(style)), margin + 8, y + 6);
            g.drawString(font, Component.translatable("combat.otherside.style." + key), margin + 30, y + 5, INK, false);
            small(g, font, Component.translatable("combat.otherside.style." + key + ".desc").getString(), margin + 30, y + 16, width - 2 * margin - 40, 0xFFB8A89C);
            StringBuilder combo = new StringBuilder();
            for (Move move : Combat.combo(style, extended)) {
                if (!combo.isEmpty()) {
                    combo.append("  →  ");
                }
                combo.append(Component.translatable("combat.otherside.move." + move.name().toLowerCase(Locale.ROOT)).getString());
            }
            small(g, font, Component.translatable("combat.otherside.combo", combo.toString()).getString(), margin + 30, y + 25, width - 2 * margin - 40, INK);
            small(g, font, Component.translatable("combat.otherside.special", Component.translatable("combat.otherside.move." + style.special.name().toLowerCase(Locale.ROOT)),
                    CombatClient.SPECIAL_KEY.getTranslatedKeyMessage()).getString(), margin + 30, y + 34, width - 2 * margin - 40, GOLD);
            y += 50;
        }
        // the blows any weapon gets from the skills
        y += 4;
        g.drawString(font, Component.translatable("combat.otherside.controls"), margin, y, ACCENT, false);
        g.fill(margin, y + 10, width - margin, y + 11, 0x30FF8A4A);
        y += 16;
        for (String line : Component.translatable("combat.otherside.controls.text").getString().split("\n")) {
            small(g, font, line, margin, y, width - 2 * margin, 0xFFB8A89C);
            y += 9;
        }
        return y;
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

    /** A click on the page: a button of a card (learn, equip). */
    public static boolean click(double mouseX, double mouseY) {
        for (Hit hit : HITS) {
            if (mouseX >= hit.x0 && mouseX < hit.x1 && mouseY >= hit.y0 && mouseY < hit.y1) {
                CombatClient.send(hit.action, hit.skill.ordinal(), hit.slot);
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                        hit.action == CombatPayloads.Action.LEARN ? SoundEvents.SMITHING_TABLE_USE : SoundEvents.ARMOR_EQUIP_IRON.value(), 1.2F));
                return true;
            }
        }
        return false;
    }
}
