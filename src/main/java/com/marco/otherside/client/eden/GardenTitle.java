package com.marco.otherside.client.eden;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.cutscene.IntroPath;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import com.mojang.math.Axis;

/**
 * 1.107.0: the Secret Garden's title, on coming to it: its letters come down one after another as leaves do, swinging, and settle with a little
 * nod; a vine grows out from the middle under them and puts out leaves; the line below follows, while golden petals drift over the view. At the
 * end a gust takes the letters away, the first ones first.
 */
public final class GardenTitle {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "secret_garden_title");
    public static final int TICKS = 150;
    /** Ticks a letter takes to come down, those between one and the next, and when the gust comes. */
    private static final float FALL = 22.0F;
    private static final float EACH = 2.2F;
    private static final float GUST = 122.0F;
    private static final int PETALS = 46;

    private static int age = -1;

    private GardenTitle() {
    }

    public static void start() {
        age = 0;
    }

    public static boolean isActive() {
        return age >= 0;
    }

    /** For pictures: {@code ticks} after it began. */
    public static void at(int ticks) {
        age = ticks;
    }

    public static void tick(Minecraft mc) {
        if (age < 0 || mc.isPaused()) {
            return;
        }
        if (mc.level == null) {
            age = -1;
            return;
        }
        if (age == 1) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F, 1.2F));
        } else if (age == 8 || age == 15 || age == 23) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, age == 8 ? 0.8F : age == 15 ? 1.0F : 1.2F, 0.9F));
        } else if (age == (int) GUST) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHERRY_LEAVES_FALL, 0.8F, 1.0F));
        }
        if (++age >= TICKS) {
            age = -1;
        }
    }

    private static int colour(float alpha, int rgb) {
        return (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb;
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (age < 0 || mc.screen != null) {
            return;
        }
        float t = age + delta.getGameTimeDeltaPartialTick(false);
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        int cy = (int) (h * 0.27F);
        float shown = IntroPath.ease(t / 20.0F) * (1.0F - IntroPath.ease((t - GUST - 6.0F) / 20.0F));
        int shade = colour(shown * 0.38F, 0x2A1400);
        graphics.fillGradient(0, cy - 40, w, cy, 0x2A1400, shade);
        graphics.fill(0, cy, w, cy + 24, shade);
        graphics.fillGradient(0, cy + 24, w, cy + 62, shade, 0x2A1400);
        petals(graphics, w, h, t, shown);
        Font font = mc.font;
        String text = Component.translatable("otherside.garden.title").getString();
        float scale = Math.min(3.0F, w * 0.72F / Math.max(1, font.width(text) + text.length() * 2));
        float total = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            total += font.width(String.valueOf(text.charAt(i))) + 2.0F;
        }
        float x = w / 2.0F - total * scale / 2.0F;
        var pose = graphics.pose();
        for (int i = 0; i < text.length(); i++) {
            String c = String.valueOf(text.charAt(i));
            float wide = font.width(c) * scale;
            float u = (t - 3.0F - i * EACH) / FALL;
            if (u > 0.0F && !c.isBlank()) {
                u = Math.min(1.0F, u);
                float left = 1.0F - IntroPath.ease(u);
                // down as a leaf: from side to side, less and less
                float swing = Mth.sin(u * 9.0F + i) * left;
                float settle = u >= 1.0F ? Mth.sin((t - 3.0F - i * EACH - FALL) * 0.42F) * 5.0F * (float) Math.exp(-(t - 3.0F - i * EACH - FALL) * 0.13F) : 0.0F;
                float dx = swing * 26.0F;
                float dy = -left * (h * 0.30F + 10.0F) + Math.abs(swing) * 6.0F;
                float turn = swing * 42.0F + settle;
                float alpha = Mth.clamp(u * 3.0F, 0.0F, 1.0F);
                float gone = (t - GUST - i * 0.9F) / 18.0F;
                if (gone > 0.0F) {
                    float g = IntroPath.easeIn(gone);
                    dx += g * w * 0.55F;
                    dy += -g * 46.0F + Mth.sin(gone * 7.0F + i) * 9.0F * Math.min(1.0F, gone);
                    turn += g * 150.0F;
                    alpha *= 1.0F - Mth.clamp(gone, 0.0F, 1.0F);
                }
                if (alpha > 0.04F) {
                    pose.pushPose();
                    pose.translate(x + wide / 2.0F + dx, cy + 4.0F + dy, 0.0F);
                    pose.mulPose(Axis.ZP.rotationDegrees(turn));
                    pose.scale(scale, scale, 1.0F);
                    int half = font.width(c) / 2;
                    graphics.drawString(font, c, 1 - half, -3, colour(alpha * 0.8F, 0x5A3206), false);
                    graphics.drawString(font, c, -half, -4, colour(alpha, 0xFFE27A), false);
                    pose.popPose();
                }
            }
            x += wide + 2.0F * scale;
        }
        vine(graphics, w / 2.0F, cy + 24.0F, Math.min(w * 0.34F, total * scale * 0.56F), t);
        float sub = IntroPath.ease((t - 48.0F) / 18.0F) * (1.0F - IntroPath.ease((t - GUST) / 12.0F));
        if (sub > 0.04F) {
            graphics.drawCenteredString(font, Component.translatable("otherside.garden.subtitle"), w / 2, cy + 36 + (int) ((1.0F - sub) * 5.0F), colour(sub * 0.92F, 0xFFF3CC));
        }
    }

    /** The vine under the name: it winds, and its leaves open one after another as its tip passes them. */
    private static void vine(GuiGraphics graphics, float cx, float y, float half, float t) {
        float grown = IntroPath.ease((t - 26.0F) / 34.0F);
        float fade = 1.0F - IntroPath.ease((t - GUST) / 14.0F);
        if (grown <= 0.0F || fade <= 0.04F) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            for (float s = 0.0F; s < half * grown; s += 1.0F) {
                float at = y + Mth.sin(s * 0.11F) * 2.4F * Math.min(1.0F, s / 20.0F);
                int px = (int) (cx + side * s);
                graphics.fill(px, (int) at, px + 1, (int) at + 1, colour(fade, 0xC98A1C));
                graphics.fill(px, (int) at + 1, px + 1, (int) at + 2, colour(fade * 0.7F, 0x7A4A0C));
            }
            for (int i = 1; i * 15.0F < half; i++) {
                float s = i * 15.0F;
                float open = IntroPath.easeOutBack((half * grown - s) / 22.0F);
                if (half * grown <= s || open <= 0.05F) {
                    continue;
                }
                float at = y + Mth.sin(s * 0.11F) * 2.4F * Math.min(1.0F, s / 20.0F);
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(cx + side * s, at, 0.0F);
                pose.mulPose(Axis.ZP.rotationDegrees(side * (i % 2 == 0 ? -48.0F : 48.0F) + Mth.sin(t * 0.09F + i) * 7.0F));
                pose.scale(open, open, 1.0F);
                leaf(graphics, side > 0 ? 0 : -6, fade);
                pose.popPose();
            }
        }
        graphics.fill((int) cx - 2, (int) y - 2, (int) cx + 2, (int) y + 2, colour(fade, 0xFFE58A));
        graphics.fill((int) cx - 1, (int) y - 1, (int) cx + 1, (int) y + 1, colour(fade, 0xFFFFF0));
    }

    /** A leaf of 6 by 3, lit from above. */
    private static void leaf(GuiGraphics graphics, int x, float alpha) {
        graphics.fill(x + 1, -1, x + 5, 0, colour(alpha, 0xFFDF6A));
        graphics.fill(x, 0, x + 6, 1, colour(alpha, 0xEDB82E));
        graphics.fill(x + 1, 1, x + 5, 2, colour(alpha, 0xB97C14));
    }

    private static void petals(GuiGraphics graphics, int w, int h, float t, float shown) {
        if (shown <= 0.04F) {
            return;
        }
        RandomSource random = RandomSource.create(1107L);
        var pose = graphics.pose();
        float gust = Math.max(0.0F, t - GUST);
        for (int i = 0; i < PETALS; i++) {
            float near = 0.5F + random.nextFloat() * 0.9F;
            float from = random.nextFloat() * 1.3F - 0.3F;
            float high = random.nextFloat() * 1.3F - 0.45F;
            float phase = random.nextFloat() * 6.28F;
            float x = (from * w + t * near * 1.1F + gust * gust * 0.16F * near) + Mth.sin(t * 0.07F + phase) * 14.0F * near;
            float y = high * h + t * near * 0.85F + Mth.cos(t * 0.11F + phase) * 6.0F;
            float alpha = shown * (0.35F + 0.5F * near) * 0.8F;
            pose.pushPose();
            pose.translate(x, y, 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.09F + phase) * 70.0F + phase * 57.0F));
            // (it turns over as it falls)
            pose.scale(near, near * (0.35F + 0.65F * Math.abs(Mth.sin(t * 0.06F + phase * 2.0F))), 1.0F);
            leaf(graphics, -3, alpha);
            pose.popPose();
        }
    }
}
