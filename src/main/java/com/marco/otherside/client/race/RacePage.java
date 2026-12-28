package com.marco.otherside.client.race;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.client.gui.MotionCard;
import com.marco.otherside.race.Race;
import com.marco.otherside.race.RaceSkill;
import com.marco.otherside.race.Races;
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
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The F6 screen's Race tab (a moonlit night in deep crimson): its header shows the race, the Blood and the bat form's
 * key; its page shows a human the Vampire Blood and what a vampire gains, and a vampire their gifts: the innate ones
 * (always on) and those unlocked with Blood, as cards with their buttons.
 * <p>
 * It moves: drops of blood fall down the page, bats flit past the moon, a heartbeat line runs under the header; the
 * goblet floats and glows; the cards come in one after another and rise under the mouse; an unlocked gift bursts red.
 */
public final class RacePage {

    public static final int BAND = 0xFF1C0A10;
    public static final int ACCENT = 0xFFE0405A;
    private static final int INK = 0xFFF0E0E4;
    private static final int FADED = 0xFF8C7078;
    private static final int BLOOD = 0xFFC81E3A;
    private static final int CARD_W = 176;
    private static final int CARD_H = 62;
    private static final int GAP = 8;

    private record Hit(int x0, int y0, int x1, int y1, RaceSkill skill) {
    }

    private record Burst(float x, float y, long at) {
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static float baseAlpha = 1.0F;
    private static long lastFrame;

    private RacePage() {
    }

    // ---------------------------------------------------------------------
    // Background and header
    // ---------------------------------------------------------------------

    public static void background(GuiGraphics g, int width, int height, int strip, int header, int margin) {
        long now = Util.getMillis();
        g.fillGradient(0, 0, width, height, 0xFA12060A, 0xFA060205);
        // the moon, high on the right, with its glow
        int mx = width - margin - 50;
        int my = header + 46;
        // red mists drifting low, the moon's light breathing, all leaning a little with the mouse
        Motion.aurora(g, 0, header, width, height, Motion.mouseX(), Motion.mouseY(), 0.15F, 0x8A1028, 0x5A0A3A, 0xA02030);
        mx -= Math.round((Motion.mouseX() - width / 2.0F) * 0.02F);
        my -= Math.round((Motion.mouseY() - height / 2.0F) * 0.02F);
        Motion.glow(g, mx, my, 74.0F, 62.0F, Motion.alpha(0.42F + 0.07F * Mth.sin(now / 900.0F), 0xFF8090));
        // full and red at the edge, its seas darker
        disc(g, mx, my, 17, 0xFFD88890);
        disc(g, mx - 1, my - 1, 15, 0xFFF6E2E4);
        disc(g, mx + 5, my + 4, 4, 0xFFE4BCC2);
        disc(g, mx - 6, my + 5, 3, 0xFFE8C6CA);
        disc(g, mx - 3, my - 6, 5, 0xFFEBCDD1);
        disc(g, mx + 7, my - 6, 2, 0xFFE4BCC2);
        // bats flitting past the moon now and then
        for (int i = 0; i < 4; i++) {
            long period = 5200L + i * 1700L;
            float p = ((now + i * 1900L) % period) / (float) period;
            if (p > 0.45F) {
                continue;
            }
            float t = p / 0.45F;
            float bx = width * (1.1F - t * 1.25F) + i * 30;
            float by = header + 30 + i * 22 + Mth.sin(t * 18.0F + i) * 8.0F;
            bat(g, Math.round(bx), Math.round(by), now / 70L + i, 0xC0100408);
        }
        g.fill(0, strip, width, header, BAND);
        // the heartbeat running along the header's bottom
        int y = header - 1;
        g.fill(margin, y, width - margin, y + 1, 0x40E0405A);
        float run = (now % 2400L) / 2400.0F;
        int hx = margin + Math.round(run * (width - 2 * margin));
        for (int i = 0; i < 40; i++) {
            int x = hx - i;
            if (x < margin) {
                break;
            }
            int bump = i > 8 && i < 12 ? -4 : i >= 12 && i < 15 ? 3 : 0;
            int a = (int) ((1.0F - i / 40.0F) * 230);
            g.fill(x, y + bump, x + 1, y + bump + 1, a << 24 | 0xFF5A70);
        }
        // drops of blood falling down the page, each with a glint of its own
        Motion.motes(g, 0, header, width, height, 24, 7.0F, Motion.mouseX(), Motion.mouseY(), 0.4F, 0xFF5A70, 0xC81E3A, 0xFFB0B8);
        for (int i = 0; i < 26; i++) {
            float seed = i * 61.3F;
            float x = (Mth.sin(seed) * 0.5F + 0.5F) * width;
            float life = ((now / 16.0F + i * 97.0F) % (height - header)) / (height - header);
            float dy = header + life * life * (height - header);
            int a = (int) ((1.0F - life) * 150.0F);
            int xx = Math.round(x);
            int yy = Math.round(dy);
            g.fill(xx, yy, xx + 1, yy + 3, a << 24 | 0xB01428);
            g.fill(xx, yy + 1, xx + 2, yy + 3, (a / 2) << 24 | 0xD02038);
        }
    }

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        Motion.disc(g, cx, cy, r, color);
    }

    /** A small bat silhouette, wings flapping with {@code frame}. */
    private static void bat(GuiGraphics g, int x, int y, long frame, int color) {
        boolean up = frame % 4 < 2;
        g.fill(x - 1, y - 1, x + 2, y + 2, color);
        if (up) {
            g.fill(x - 6, y - 3, x - 1, y - 1, color);
            g.fill(x + 2, y - 3, x + 7, y - 1, color);
            g.fill(x - 8, y - 4, x - 5, y - 3, color);
            g.fill(x + 6, y - 4, x + 9, y - 3, color);
        } else {
            g.fill(x - 6, y, x - 1, y + 2, color);
            g.fill(x + 2, y, x + 7, y + 2, color);
            g.fill(x - 8, y + 2, x - 5, y + 3, color);
            g.fill(x + 6, y + 2, x + 9, y + 3, color);
        }
    }

    public static void header(GuiGraphics g, Font font, int width, int top, int toolbar, int margin) {
        Races.Sync state = RaceClient.state();
        Race race = RaceClient.race();
        long now = Util.getMillis();
        int y = top + 8;
        Component title = Component.translatable("race.otherside.title");
        g.drawString(font, title, margin, y, INK, false);
        Component name = Component.translatable("race.otherside.race." + race.key());
        int sx = margin + font.width(title) + 10;
        boolean vampire = race == Race.VAMPIRE;
        int chip = vampire ? ((int) (0x50 + 0x28 * Mth.sin(now / 420.0F)) << 24 | 0xC81E3A) : 0x40303030;
        g.fill(sx - 3, y - 2, sx + font.width(name) + 3, y + 9, chip);
        g.drawString(font, name, sx, y, vampire ? 0xFFFFC0C8 : FADED, false);
        if (race == Race.CYBER) {
            var cyber = com.marco.otherside.client.cyber.CyberClient.state();
            int n = cyber == null ? 0 : Integer.bitCount(cyber.implants());
            Component count = Component.translatable("cyber.otherside.count", n, com.marco.otherside.cyber.Implant.values().length);
            g.drawString(font, count, width - margin - font.width(count), y, 0xFF40FF90, false);
            Component keys = Component.translatable("cyber.otherside.keys", RaceClient.BAT_KEY.getTranslatedKeyMessage());
            small(g, font, keys.getString(), margin, y + 14, width - 2 * margin, FADED);
        } else if (vampire) {
            Component blood = Component.translatable("race.otherside.blood", Motion.count("race.blood", state != null ? state.blood() : 0));
            g.drawString(font, blood, width - margin - font.width(blood), y, 0xFFFF7088, false);
            Component keys = Component.translatable("race.otherside.keys", RaceClient.BAT_KEY.getTranslatedKeyMessage());
            small(g, font, keys.getString(), margin, y + 14, width - 2 * margin, FADED);
        } else {
            small(g, font, Component.translatable("race.otherside.human_hint").getString(), margin, y + 14, width - 2 * margin, FADED);
        }
        if (toolbar > 50) {
            small(g, font, Component.translatable("race.otherside.earn").getString(), margin, y + 24, width - 2 * margin, 0xFF6E5660);
        }
    }

    // ---------------------------------------------------------------------
    // The page
    // ---------------------------------------------------------------------

    public static int render(GuiGraphics g, Font font, int width, int height, int top, int scroll, int margin, int mouseX, int mouseY, long since) {
        HITS.clear();
        long now = Util.getMillis();
        float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        baseAlpha = RenderSystem.getShaderColor()[3];
        g.enableScissor(0, top, width, height);
        int y = top + 10 - scroll;
        int end;
        if (RaceClient.race() == Race.HUMAN) {
            end = human(g, font, width, y, margin, since, now);
        } else if (RaceClient.race() == Race.CYBER) {
            end = cyber(g, font, width, y, margin, mouseX, mouseY, since);
        } else {
            end = vampire(g, font, width, y, margin, mouseX, mouseY, since, dt);
        }
        bursts(g, now);
        g.disableScissor();
        return end - y + 20;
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

    /** A human: the goblet floating in its glow, what it does, and the gifts a vampire would have (greyed). */
    private static int human(GuiGraphics g, Font font, int width, int y, int margin, long since, long now) {
        float k = Math.min(1.0F, appear(since, 0));
        fade(g, k);
        int cx = width / 2;
        float bob = Mth.sin(now / 600.0F) * 3.0F;
        int gy = y + 22 + Math.round(bob);
        Motion.glow(g, cx, gy + 14, 62.0F, 46.0F, Motion.alpha(0.55F + 0.15F * Mth.sin(now / 500.0F), 0xC81E3A));
        for (int i = 0; i < 2; i++) {
            float wave = Mth.frac(now / 2600.0F + i * 0.5F);
            Motion.ring(g, cx, gy + 14, 20.0F + 30.0F * wave, 1.2F, Motion.alpha(0.6F * (1.0F - wave), 0xFF5A70));
        }
        g.pose().pushPose();
        g.pose().translate(cx, gy + 16.0F, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(now / 800.0F) * 5.0F));
        g.pose().scale(3.0F, 3.0F, 1.0F);
        g.renderItem(new ItemStack(OtherSide.VAMPIRE_BLOOD.get()), -8, -8);
        g.pose().popPose();
        int ty = y + 76;
        Component head = Component.translatable("race.otherside.human_title");
        g.drawString(font, head, cx - font.width(head) / 2, ty, INK, false);
        ty += 14;
        for (FormattedCharSequence line : font.split(Component.translatable("race.otherside.human_text"), Math.min(360, width - 2 * margin))) {
            g.drawString(font, line, cx - font.width(line) / 2, ty, 0xFFC8B0B6, false);
            ty += 10;
        }
        unfade(g);
        ty += 10;
        int n = 1;
        int cols = Math.max(1, (width - 2 * margin + GAP) / (CARD_W + GAP));
        int i = 0;
        int x0 = cx - (Math.min(cols, RaceSkill.values().length) * (CARD_W + GAP) - GAP) / 2;
        for (RaceSkill skill : RaceSkill.values()) {
            int x = x0 + (i % cols) * (CARD_W + GAP);
            int cy = ty + (i / cols) * (CARD_H + GAP);
            card(g, font, skill, x, cy, -1, -1, appear(since, n++), 0.0F, true);
            i++;
        }
        return ty + ((i + cols - 1) / cols) * (CARD_H + GAP);
    }

    /** A vampire: the innate gifts, then those bought with Blood. */
    private static int vampire(GuiGraphics g, Font font, int width, int y, int margin, int mouseX, int mouseY, long since, float dt) {
        int cols = Math.max(1, (width - 2 * margin + GAP) / (CARD_W + GAP));
        int n = 0;
        for (int section = 0; section < 2; section++) {
            boolean innate = section == 0;
            float k = Math.min(1.0F, appear(since, n++));
            fade(g, k);
            g.drawString(font, Component.translatable(innate ? "race.otherside.innate" : "race.otherside.gifts"), margin + Math.round((1.0F - k) * -12.0F), y, ACCENT, false);
            g.fill(margin, y + 10, margin + Math.round((width - 2 * margin) * k), y + 11, 0x30E0405A);
            unfade(g);
            y += 16;
            int i = 0;
            for (RaceSkill skill : RaceSkill.values()) {
                if (skill.innate != innate || skill.race != Race.VAMPIRE) {
                    continue;
                }
                int x = margin + (i % cols) * (CARD_W + GAP);
                int cy = y + (i / cols) * (CARD_H + GAP);
                card(g, font, skill, x, cy, mouseX, mouseY, appear(since, n++), dt, false);
                i++;
            }
            y += ((i + cols - 1) / cols) * (CARD_H + GAP) + 6;
        }
        return y;
    }

    /** A cyber-human: the five implants, those in place lit, the others to be put in at the Surgery Table. */
    private static int cyber(GuiGraphics g, Font font, int width, int y, int margin, int mouseX, int mouseY, long since) {
        var state = com.marco.otherside.client.cyber.CyberClient.state();
        int cols = Math.max(1, (width - 2 * margin + GAP) / (CARD_W + GAP));
        float k = Math.min(1.0F, appear(since, 0));
        fade(g, k);
        g.drawString(font, Component.translatable("cyber.otherside.implants"), margin, y, 0xFF40FF90, false);
        g.fill(margin, y + 10, margin + Math.round((width - 2 * margin) * k), y + 11, 0x3040FF90);
        unfade(g);
        y += 16;
        int i = 0;
        for (com.marco.otherside.cyber.Implant implant : com.marco.otherside.cyber.Implant.values()) {
            int x = margin + (i % cols) * (CARD_W + GAP);
            int cy = y + (i / cols) * (CARD_H + GAP);
            boolean has = state != null && state.has(implant);
            float in = appear(since, 1 + i);
            boolean over = in > 0.95F && mouseX >= x && mouseX < x + CARD_W && mouseY >= cy && mouseY < cy + CARD_H;
            fade(g, in * (has || over ? 1.0F : 0.75F));
            float lift = MotionCard.begin(g, "cyber." + implant.key(), x, cy, CARD_W, CARD_H, 0xF0081418, has ? 0x40FF90 : 0x3AD8FF, has, over, in);
            // a scan line going down it
            float scan = Mth.frac(Util.getMillis() / 3200.0F + i * 0.21F) * (CARD_H + 20.0F) - 10.0F;
            if (scan > 1.0F && scan < CARD_H - 1.0F) {
                Motion.box(g, x + 3, cy + scan, x + CARD_W - 1, cy + scan + 1.0F, Motion.alpha(has ? 0.22F : 0.10F, 0x40FF90));
            }
            g.pose().pushPose();
            g.pose().translate(x + CARD_W - 14, cy + 12, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(Util.getMillis() / 160.0F) * 9.0F * lift));
            g.pose().scale(1.0F + 0.3F * lift, 1.0F + 0.3F * lift, 1.0F);
            g.renderItem(new ItemStack(com.marco.otherside.cyber.Cyber.item(implant)), -8, -8);
            g.pose().popPose();
            g.drawString(font, Component.translatable("item.otherside." + implant.key()), x + 9, cy + 5, has ? 0xFFE0FFF0 : 0xFFA8C0C8, false);
            int ly = cy + 16;
            for (FormattedCharSequence line : font.split(Component.translatable("cyber.otherside.implant." + implant.key() + ".desc"), (int) ((CARD_W - 34) / 0.75F))) {
                if (ly > cy + CARD_H - 22) {
                    break;
                }
                g.pose().pushPose();
                g.pose().translate(x + 9, ly, 0.0F);
                g.pose().scale(0.75F, 0.75F, 1.0F);
                g.drawString(font, line, 0, 0, 0xFF98B8C0, false);
                g.pose().popPose();
                ly += 8;
            }
            String status;
            if (!has) {
                status = Component.translatable("cyber.otherside.not_installed").getString();
            } else if (implant == com.marco.otherside.cyber.Implant.NEURAL_ACCELERATOR && state != null) {
                status = state.active() > 0 ? Component.translatable("cyber.otherside.accel_running").getString()
                        : state.cooldown() > 0 ? Component.translatable("cyber.otherside.hud_wait", (state.cooldown() + 19) / 20).getString()
                        : Component.translatable("cyber.otherside.accel_ready", RaceClient.BAT_KEY.getTranslatedKeyMessage()).getString();
            } else {
                status = Component.translatable("cyber.otherside.installed_here").getString();
            }
            small(g, font, status, x + 9, cy + CARD_H - 12, CARD_W - 18, has ? 0xFF80FFB0 : FADED);
            g.pose().popPose();
            unfade(g);
            i++;
        }
        return y + ((i + cols - 1) / cols) * (CARD_H + GAP);
    }

    private static void card(GuiGraphics g, Font font, RaceSkill skill, int x, int y, int mouseX, int mouseY, float in, float dt, boolean preview) {
        Races.Sync state = RaceClient.state();
        boolean has = !preview && RaceClient.has(skill);
        boolean over = !preview && in > 0.95F && mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
        fade(g, Math.min(1.0F, in) * (preview ? 0.55F : 1.0F));
        MotionCard.begin(g, "race." + skill.key(), x, y, CARD_W, CARD_H, 0xF0180A0E, has ? BLOOD & 0xFFFFFF : 0xE0405A, has, over, in);
        g.drawString(font, Component.translatable("race.otherside.skill." + skill.key()), x + 9, y + 5, has || preview ? INK : 0xFFC8B0B6, false);
        int ly = y + 16;
        for (FormattedCharSequence line : font.split(Component.translatable("race.otherside.skill." + skill.key() + ".desc"), (int) ((CARD_W - 16) / 0.75F))) {
            if (ly > y + CARD_H - 22) {
                break;
            }
            g.pose().pushPose();
            g.pose().translate(x + 9, ly, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(font, line, 0, 0, 0xFFB89CA4, false);
            g.pose().popPose();
            ly += 8;
        }
        int by = y + CARD_H - 15;
        if (preview) {
            small(g, font, Component.translatable(skill.innate ? "race.otherside.innate_short" : "race.otherside.cost", skill.cost).getString(), x + 9, by + 3, CARD_W - 18, FADED);
        } else if (skill.innate) {
            small(g, font, Component.translatable("race.otherside.always").getString(), x + 9, by + 3, CARD_W - 18, 0xFFFF7088);
        } else if (has) {
            String text = Component.translatable("race.otherside.learned").getString();
            if (skill == RaceSkill.BAT_FORM && state != null) {
                text = state.batCooldown() > 0 ? Component.translatable("race.otherside.bat_cooldown", (state.batCooldown() + 19) / 20).getString()
                        : Component.translatable("race.otherside.bat_ready", RaceClient.BAT_KEY.getTranslatedKeyMessage()).getString();
            }
            small(g, font, text, x + 9, by + 3, CARD_W - 18, 0xFFFF9AAA);
        } else {
            boolean can = state != null && state.blood() >= skill.cost;
            int bx = x + 8;
            int bw = CARD_W - 16;
            MotionCard.button(g, "learn." + skill.key(), Component.translatable("race.otherside.learn", skill.cost).getString(), bx, by, bw, 11, 0xE0405A, can, true, mouseX, mouseY);
            if (can) {
                HITS.add(new Hit(bx, by, bx + bw, by + 11, skill));
            }
        }
        g.pose().popPose();
        unfade(g);
    }

    private static void bursts(GuiGraphics g, long now) {
        BURSTS.removeIf(b -> now - b.at > 800L);
        for (Burst b : BURSTS) {
            float p = (now - b.at) / 800.0F;
            float r = 6.0F + 64.0F * (1.0F - (1.0F - p) * (1.0F - p));
            int a = (int) ((1.0F - p) * 230);
            for (int i = 0; i < 28; i++) {
                float ang = i * Mth.TWO_PI / 28.0F;
                float rr = r * (i % 2 == 0 ? 1.0F : 0.7F);
                int px = Math.round(b.x + Mth.cos(ang) * rr);
                int py = Math.round(b.y + Mth.sin(ang) * rr * 0.6F + p * p * 18.0F);
                g.fill(px, py, px + 2, py + 2, a << 24 | (i % 3 == 0 ? 0xFF8090 : 0xC81E3A));
            }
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

    /** A click on the page: a gift's unlock button. */
    public static boolean click(double mouseX, double mouseY) {
        for (Hit hit : HITS) {
            if (mouseX >= hit.x0 && mouseX < hit.x1 && mouseY >= hit.y0 && mouseY < hit.y1) {
                RaceClient.learn(hit.skill);
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ZOMBIE_VILLAGER_CURE, 1.6F, 0.5F));
                BURSTS.add(new Burst((hit.x0 + hit.x1) / 2.0F, hit.y0 + 15.0F - CARD_H / 2.0F, Util.getMillis()));
                return true;
            }
        }
        return false;
    }
}
