package com.marco.otherside.client.hearth;

import com.marco.otherside.hearth.HearthGate;
import com.mojang.math.Axis;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * 1.89.0: on joining a world, the two worlds dealt as cards, like the spell cards: the Overworld and the Hearthlands.
 * <ul>
 *   <li>they are dealt from below, turning over from their backs as they fly to their places, one after the other;</li>
 *   <li>the one under the mouse lifts, leans towards it and glows; each card's picture moves (clouds and the sun over
 *       the green hills; violet crowns, crystals and rising motes over the lilac ones);</li>
 *   <li>picking one draws it to the middle and up while the other falls away, a flash, and off one goes
 *       ({@link HearthGate.Chosen}); Esc keeps one where one is.</li>
 * </ul>
 * 1.96.0: everything on a card lies in one plane and is drawn one thing over another without the depth test: leaning towards
 * the mouse, a card's layers used to fight for the same depth and flicker.
 */
public class WorldCardsScreen extends Screen {

    /** A card in card units (a playing card's proportions, as the spell cards). */
    static final float W = 63.0F;
    static final float H = 88.0F;

    private final int here;
    private long opened = -1L;
    private int ticks;
    private int chosen = -1;
    private int chosenAt;
    private final boolean[] landed = new boolean[2];
    private boolean sent;

    public WorldCardsScreen(int here) {
        super(Component.translatable("screen.otherside.worlds.title"));
        this.here = here;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks == 6 || ticks == 12) {
            play(SoundEvents.BOOK_PAGE_TURN, 1.2F);
        }
        if (chosen >= 0 && ticks - chosenAt == 22 && !sent) {
            pick(chosen);
            onClose();
        }
    }

    /** Tells the server (once), also when one stays where one is: the cards are not dealt again. */
    private void pick(int world) {
        if (!sent) {
            sent = true;
            var net = Minecraft.getInstance().getConnection();
            if (net != null && net.hasChannel(HearthGate.Chosen.TYPE)) {
                PacketDistributor.sendToServer(new HearthGate.Chosen(world));
            }
        }
    }

    /** Esc: one stays where one is. */
    @Override
    public void onClose() {
        pick(chosen >= 0 ? chosen : here);
        super.onClose();
    }

    private void play(net.minecraft.sounds.SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, pitch));
    }

    private int hovered = -1;

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    static float back(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        float c = 1.4F;
        float u = t - 1.0F;
        return 1.0F + (c + 1.0F) * u * u * u + c * u * u;
    }

    private float scale() {
        return Math.min(2.6F, Math.min(height * 0.62F / H, width * 0.36F / W));
    }

    /** The middle of card {@code i} at rest, on screen. */
    private float restX(int i) {
        return width / 2.0F + (i == 0 ? -1 : 1) * (W * scale() * 0.62F + 8.0F);
    }

    private float restY() {
        return height / 2.0F + 10.0F;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float t = ticks + partialTick;
        // the night behind: darkened, lights of both worlds wandering in it (the one under the mouse the stronger), stars at three depths
        float bg = smooth(t / 8.0F);
        g.fillGradient(0, 0, width, height, Math.round(bg * 0xD0) << 24 | 0x0C0818, Math.round(bg * 0xE8) << 24 | 0x05030C);
        Motion.aurora(g, 0, 0, width, height, mouseX, mouseY, 0.16F * bg, 0x4A34A8, 0x24508A, 0x6A3A9A, 0x2A6A5A);
        for (int i = 0; i < 2; i++) {
            float on = Math.max(0.0F, lift(i));
            Motion.glow(g, restX(i), restY(), width * 0.30F, height * 0.62F, Motion.alpha(bg * Math.min(1.0F, 0.12F + 0.26F * on), LIGHT[i]));
        }
        float leanX = (mouseX - width / 2.0F) / width;
        float leanY = (mouseY - height / 2.0F) / height;
        for (int i = 0; i < 60; i++) {
            float depth = 0.3F + 0.35F * (i % 3);
            float sx = Mth.frac(i * 0.6180339F + t * 0.0008F * (1 + i % 3) - leanX * 0.06F * depth) * width;
            float sy = Mth.frac(i * 0.4142136F + t * 0.0012F + leanY * 0.06F * depth) * height;
            float tw = 0.4F + 0.6F * Mth.abs(Mth.sin(t * 0.05F + i));
            float r = 0.35F + 0.35F * depth;
            Motion.box(g, sx - r, height - sy - r, sx + r, height - sy + r, Motion.alpha(bg * tw * 0.85F, i % 4 == 0 ? 0xBFE9FF : 0xFFFFFF));
        }
        Motion.motes(g, 0, 0, width, height, 40, 9.0F, mouseX, mouseY, 0.55F * bg, 0xB48CFF, 0x8FE070, 0xFFFFFF);
        // the title, letter after letter rising into place, and a line growing out from under it
        float titleW = font.width(title) * 1.5F;
        float at = width / 2.0F - titleW / 2.0F;
        String name = title.getString();
        for (int i = 0; i < name.length(); i++) {
            String letter = name.substring(i, i + 1);
            float in = Motion.back((t - 3.0F - i * 0.45F) / 9.0F);
            float a = Mth.clamp((t - 3.0F - i * 0.45F) / 5.0F, 0.0F, 1.0F);
            if (a > 0.05F) {
                g.pose().pushPose();
                g.pose().translate(at, 18.0F + (1.0F - in) * 12.0F, 0.0F);
                g.pose().scale(1.5F, 1.5F, 1.0F);
                g.drawString(font, letter, 0, 0, Motion.alpha(a, 0xF3E7FF));
                g.pose().popPose();
            }
            at += font.width(letter) * 1.5F;
        }
        float ta = Motion.out((t - 8.0F) / 14.0F);
        Motion.across(g, width / 2.0F - titleW * 0.6F * ta, 32.5F, width / 2.0F, 33.5F, 0x00B48CFF, 0xFFB48CFF);
        Motion.across(g, width / 2.0F, 32.5F, width / 2.0F + titleW * 0.6F * ta, 33.5F, 0xFFB48CFF, 0x00B48CFF);
        if (ta > 0.05F) {
            g.drawCenteredString(font, Component.translatable("screen.otherside.worlds.hint"), width / 2, height - 14, Math.round(ta * 180.0F) << 24 | 0xB8AECB);
        }
        // which card is under the mouse (the nearer one if both)
        hovered = -1;
        float s = scale();
        for (int i = 0; i < 2; i++) {
            float cx = restX(i);
            float cy = restY();
            if (Math.abs(mouseX - cx) <= W * s / 2.0F && Math.abs(mouseY - cy) <= H * s / 2.0F && dealt(i, t) >= 1.0F) {
                hovered = i;
            }
        }
        // the one lifted, or picked, over the other
        int over = chosen >= 0 ? chosen : lift(0) > lift(1) ? 0 : 1;
        g.flush();
        Motion.flat(true);
        drawCard(g, 1 - over, t, partialTick, mouseX, mouseY);
        drawCard(g, over, t, partialTick, mouseX, mouseY);
        g.flush();
        Motion.flat(false);
        // the flash on picking
        if (chosen >= 0) {
            float k = (ticks - chosenAt + partialTick);
            float white = Math.max(0.0F, 1.0F - Math.abs(k - 18.0F) / 5.0F);
            if (white > 0.0F) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 500.0F);
                g.fill(0, 0, width, height, Math.round(white * 230.0F) << 24 | 0xF4F8FF);
                g.pose().popPose();
            }
        }
    }

    private static final int[] LIGHT = {0x8FE070, 0xB48CFF};

    /** How far card {@code i} is lifted under the mouse, on a spring. */
    private float lift(int i) {
        return Motion.spring("world.lift." + i, 0.0F, chosen < 0 && i == hovered || i == chosen ? 1.0F : 0.0F, 190.0F, 14.0F);
    }

    /** What picking a card throws: sparks off its edge and rings opening from it. */
    private void picked() {
        float s = scale();
        float x = restX(chosen);
        float y = restY();
        Motion.burstFrom(x - W * s / 2.0F, y - H * s / 2.0F, W * s, H * s, LIGHT[chosen], 90);
        Motion.ripple(x, y, LIGHT[chosen], width * 0.4F);
        Motion.ripple(x, y, 0xFFFFFF, width * 0.25F);
        Motion.kick("world.hop." + chosen, 9.0F);
    }

    /** How far card {@code i} has been dealt (0: in the hand, 1: at its place), with a little overshoot. */
    private float dealt(int i, float t) {
        return Mth.clamp((t - 4.0F - i * 6.0F) / 16.0F, 0.0F, 1.0F);
    }

    private void drawCard(GuiGraphics g, int i, float t, float pt, int mouseX, int mouseY) {
        float d = dealt(i, t);
        if (d <= 0.0F) {
            return;
        }
        float s = scale();
        float move = back(d);
        // from the bottom middle, turning
        float x = Mth.lerp(move, width / 2.0F, restX(i));
        float y = Mth.lerp(move, height + H * s, restY());
        float spin = (1.0F - smooth(d)) * (i == 0 ? -35.0F : 35.0F);
        // turning over from its back: the face shows once past the half
        float flip = Mth.cos(Mth.PI * (1.0F - smooth(d * 1.3F)));
        boolean face = flip >= 0.0F;
        float lifted = lift(i);
        float hop = Motion.spring("world.hop." + i, 0.0F, 0.0F, 240.0F, 12.0F);
        if (d >= 0.72F && !landed[i]) {
            // it lands: a jolt and a puff of its world's light
            landed[i] = true;
            Motion.kick("world.hop." + i, -5.0F);
            Motion.burstFrom(restX(i) - W * s / 2.0F, restY() - H * s / 2.0F, W * s, H * s, LIGHT[i], 28);
        }
        float sc = s * (1.0F + 0.07F * lifted + 0.35F * hop);
        float alpha = 1.0F;
        if (chosen >= 0) {
            float k = smooth((ticks - chosenAt + pt) / 14.0F);
            if (i == chosen) {
                x = Mth.lerp(k, x, width / 2.0F);
                y = Mth.lerp(k, y, height / 2.0F - 4.0F);
                sc *= 1.0F + 0.25F * k;
            } else {
                y += k * k * height * 0.8F;
                spin += k * (i == 0 ? -40.0F : 40.0F);
                alpha = 1.0F - k;
            }
        }
        y -= lifted * 10.0F - Mth.sin(t * 0.06F + i * 2.2F) * 2.0F * (1.0F - Mth.clamp(lifted, 0.0F, 1.0F));
        g.pose().pushPose();
        g.pose().translate(x, y, 50.0F + lifted * 50.0F + (i == chosen ? 100.0F : 0.0F));
        g.pose().mulPose(Axis.ZP.rotationDegrees(spin + (i == 0 ? -3.0F : 3.0F) * (1.0F - lifted) + Mth.sin(t * 0.045F + i * 1.3F) * 0.8F));
        // leaning towards the mouse on a spring (a little even from afar); the picture's depths shift with it
        boolean on = i == hovered && chosen < 0;
        float far = on ? 1.0F : 0.25F;
        float lx = Motion.spring("world.x." + i, 0.0F, chosen >= 0 ? 0.0F : far * Mth.clamp((mouseX - x) / (W * s / 2.0F), -1.0F, 1.0F), 130.0F, 13.0F);
        float ly = Motion.spring("world.y." + i, 0.0F, chosen >= 0 ? 0.0F : far * Mth.clamp((mouseY - y) / (H * s / 2.0F), -1.0F, 1.0F), 130.0F, 13.0F);
        g.pose().mulPose(Axis.YP.rotationDegrees(lx * 16.0F));
        g.pose().mulPose(Axis.XP.rotationDegrees(-ly * 12.0F));
        g.pose().scale(sc * Math.max(0.04F, Math.abs(flip)), sc, 1.0F);
        g.pose().translate(-W / 2.0F, -H / 2.0F, 0.0F);
        // its shadow, further the higher it is, and its light
        float up = Mth.clamp(lifted, 0.0F, 1.0F);
        Motion.glow(g, W / 2.0F - lx * 3.0F, H / 2.0F + 3.0F + 4.0F * up, W * 0.68F, H * 0.64F, Motion.alpha(0.6F * alpha, 0x000000));
        Motion.glow(g, W / 2.0F, H / 2.0F, W * 0.88F, H * 0.78F, Motion.alpha(alpha * ((0.10F + 0.04F * Mth.sin(t * 0.12F + i)) + 0.36F * up), LIGHT[i]));
        if (face) {
            face(g, i, t, alpha, lifted, lx, ly);
        } else {
            back(g, t, alpha);
        }
        g.pose().popPose();
    }

    private static int a(float alpha, int rgb) {
        return Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** While a picture is drawn: its frame, which nothing in it goes past. */
    @org.jetbrains.annotations.Nullable
    private static float[] window;

    private static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int argb) {
        if (window != null) {
            x0 = Math.max(x0, window[0]);
            y0 = Math.max(y0, window[1]);
            x1 = Math.min(x1, window[2]);
            y1 = Math.min(y1, window[3]);
        }
        if (x1 > x0 && y1 > y0) {
            Motion.box(g, x0, y0, x1, y1, argb);
        }
    }

    private static void grad(GuiGraphics g, float x0, float y0, float x1, float y1, int top, int bottom) {
        g.pose().pushPose();
        g.pose().scale(0.1F, 0.1F, 1.0F);
        g.fillGradient(RenderType.guiOverlay(), Math.round(x0 * 10.0F), Math.round(y0 * 10.0F), Math.round(x1 * 10.0F), Math.round(y1 * 10.0F), top, bottom, 0);
        g.pose().popPose();
    }

    private void text(GuiGraphics g, Component c, float x, float y, float size, int argb, boolean centred) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(size, size, 1.0F);
        ink(g, c.getVisualOrderText(), centred ? -font.width(c) / 2.0F : 0.0F, argb);
        g.pose().popPose();
    }

    /** Letters without the depth test; none at all when all but clear (the font takes an alpha under 4 for none given: opaque). */
    private void ink(GuiGraphics g, FormattedCharSequence line, float x, int argb) {
        if (argb >>> 24 >= 4) {
            font.drawInBatch(line, x, 0.0F, argb, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        }
    }

    private void back(GuiGraphics g, float t, float alpha) {
        rect(g, 0, 0, W, H, a(alpha, 0x0B0910));
        grad(g, 2, 2, W - 2, H - 2, a(alpha, 0x3A2A6A), a(alpha, 0x1A1230));
        rect(g, 4, 4, W - 4, 4.6F, a(alpha * 0.7F, 0xC9A24A));
        rect(g, 4, H - 4.6F, W - 4, H - 4, a(alpha * 0.7F, 0xC9A24A));
        rect(g, 4, 4, 4.6F, H - 4, a(alpha * 0.7F, 0xC9A24A));
        rect(g, W - 4.6F, 4, W - 4, H - 4, a(alpha * 0.7F, 0xC9A24A));
        // a star turning, the two worlds going round it
        Motion.glow(g, W / 2, H / 2, 26, 32, a(alpha * 0.5F, 0x9A7CFF));
        Motion.ring(g, W / 2, H / 2, 19, 0.7F, a(alpha, 0xC9A24A));
        Motion.ring(g, W / 2, H / 2, 13, 0.5F, a(alpha * 0.7F, 0xF2D88A));
        for (int i = 0; i < 8; i++) {
            float turn = t * 0.05F + i * Mth.TWO_PI / 8.0F;
            float far = i % 2 == 0 ? 18.0F : 9.0F;
            Motion.line(g, W / 2, H / 2, W / 2 + Mth.cos(turn) * far, H / 2 + Mth.sin(turn) * far, 1.6F, a(alpha, 0xFFF2C0), a(alpha * 0.3F, 0xC9A24A));
        }
        for (int i = 0; i < 2; i++) {
            float turn = -t * 0.08F + i * Mth.PI;
            Motion.disc(g, W / 2 + Mth.cos(turn) * 19, H / 2 + Mth.sin(turn) * 19, 2.6F, a(alpha, LIGHT[i]));
        }
    }

    private void face(GuiGraphics g, int i, float t, float alpha, float lifted, float lx, float ly) {
        boolean hearth = i == 1;
        int frame = hearth ? 0x9A6CE0 : 0x5FAF4A;
        // a glow round the card when lifted
        if (lifted > 0.02F) {
            float p = 0.5F + 0.5F * Mth.sin(t * 0.25F);
            rect(g, -0.8F, -0.8F, W + 0.8F, H + 0.8F, a(alpha * Math.min(1.0F, lifted) * (0.45F + 0.3F * p), hearth ? 0xC8A8FF : 0xB8F0A0));
        }
        rect(g, 0, 0, W, H, a(alpha, 0x0B0910));
        rect(g, 1.5F, 1.5F, W - 1.5F, H - 1.5F, a(alpha, frame));
        rect(g, 2.5F, 2.5F, W - 2.5F, H - 2.5F, a(alpha, 0x151120));
        // title bar
        grad(g, 3.5F, 3.5F, W - 3.5F, 11.5F, a(alpha, 0x2A2142), a(alpha, 0x151120));
        Component name = Component.translatable(hearth ? "screen.otherside.worlds.hearthlands" : "screen.otherside.worlds.overworld");
        text(g, name, 5.5F, 5.0F, 0.55F, a(alpha, 0xFFFFFF), false);
        // a gem: a green or violet stone
        rect(g, W - 10.5F, 4.5F, W - 4.5F, 10.5F, a(alpha, 0x0B0910));
        rect(g, W - 9.5F, 5.5F, W - 5.5F, 9.5F, a(alpha, frame));
        rect(g, W - 9.0F, 6.0F, W - 7.5F, 7.5F, a(alpha, 0xFFFFFF));
        Motion.glow(g, W - 7.5F, 7.5F, 6.0F, 6.0F, a(alpha * (0.35F + 0.25F * Mth.sin(t * 0.15F)), LIGHT[i]));
        // the picture
        float px0 = 4.5F;
        float py0 = 13.0F;
        float px1 = W - 4.5F;
        float py1 = 47.0F;
        rect(g, px0 - 0.6F, py0 - 0.6F, px1 + 0.6F, py1 + 0.6F, a(alpha, 0x0B0910));
        window = new float[]{px0, py0, px1, py1};
        if (hearth) {
            hearthArt(g, px0, py0, px1, py1, t, alpha, lx, ly);
        } else {
            overworldArt(g, px0, py0, px1, py1, t, alpha, lx, ly);
        }
        window = null;
        // the type line
        rect(g, 3.5F, 48.5F, W - 3.5F, 54.5F, a(alpha, 0x2A2142));
        text(g, Component.translatable("screen.otherside.worlds.type"), 5.5F, 49.6F, 0.42F, a(alpha, 0xD8CCE8), false);
        for (int k = 0; k < 3; k++) {
            rect(g, W - 7.0F - k * 3.0F, 50.3F, W - 5.5F - k * 3.0F, 51.8F, a(alpha, frame));
        }
        // the text box, parchment
        rect(g, 3.5F, 55.5F, W - 3.5F, H - 9.0F, a(alpha, 0xE9E0CA));
        List<FormattedCharSequence> lines = font.split(FormattedText.of(Component.translatable(
                hearth ? "screen.otherside.worlds.hearthlands.text" : "screen.otherside.worlds.overworld.text").getString()), 118);
        for (int k = 0; k < Math.min(5, lines.size()); k++) {
            g.pose().pushPose();
            g.pose().translate(5.5F, 56.8F + k * 4.1F, 0.0F);
            g.pose().scale(0.43F, 0.43F, 1.0F);
            ink(g, lines.get(k), 0.0F, a(alpha, 0x2A2030));
            g.pose().popPose();
        }
        // the foot
        boolean isHere = i == here;
        Component foot = Component.translatable(isHere ? "screen.otherside.worlds.here" : "screen.otherside.worlds.enter");
        float blink = isHere ? 1.0F : 0.65F + 0.35F * Mth.sin(t * 0.15F);
        float on = Mth.clamp(lifted, 0.0F, 1.0F);
        rect(g, W / 2.0F - (W / 2.0F - 6.0F) * on, H - 3.4F, W / 2.0F + (W / 2.0F - 6.0F) * on, H - 2.9F, a(alpha * on, LIGHT[i]));
        text(g, foot, W / 2.0F, H - 7.0F - 0.4F * on, 0.45F + 0.04F * on, a(alpha * blink, isHere ? 0xC9A24A : 0xFFFFFF), true);
        // foil sliding over it as it leans, a glint now and then on its own, a light round its edge
        float foil = 0.5F + lx * 0.34F + ly * 0.12F;
        Motion.sheen(g, 1.5F, 1.5F, W - 3.0F, H - 3.0F, foil - 0.12F, 0.16F * on * alpha, 0xFF8AD0);
        Motion.sheen(g, 1.5F, 1.5F, W - 3.0F, H - 3.0F, foil, 0.24F * on * alpha, 0xFFFFFF);
        Motion.sheen(g, 1.5F, 1.5F, W - 3.0F, H - 3.0F, foil + 0.12F, 0.16F * on * alpha, 0x80F0FF);
        Motion.sheen(g, 1.5F, 1.5F, W - 3.0F, H - 3.0F, Mth.frac(t * 0.008F + i * 0.5F) * 4.0F, 0.22F * (1.0F - on) * alpha, 0xFFFFFF);
        Motion.runner(g, 0.0F, 0.0F, W, H, t * 0.008F, 70.0F, 0xFFFFFF, (0.35F + 0.65F * on) * alpha);
        Motion.runner(g, 0.0F, 0.0F, W, H, t * 0.008F + 0.5F, 70.0F, LIGHT[i], (0.35F + 0.65F * on) * alpha);
    }

    // The pictures are laid in depths: the nearer a thing, the more it slides against the way the card leans.

    private static void overworldArt(GuiGraphics g, float x0, float y0, float x1, float y1, float t, float alpha, float lx, float ly) {
        grad(g, x0, y0, x1, y1, a(alpha, 0x6FAEEC), a(alpha, 0xD6ECFF));
        // the sun, its rays turning
        float sx = x0 + 40.0F + lx * 1.0F;
        float sy = y0 + 8.0F + Mth.sin(t * 0.02F) * 0.6F + ly * 0.8F;
        for (int k = 0; k < 8; k++) {
            float turn = t * 0.012F + k * Mth.TWO_PI / 8.0F;
            for (float r = 4.5F; r < 7.5F; r += 1.0F) {
                float rx = sx + Mth.cos(turn) * r;
                float ry = sy + Mth.sin(turn) * r;
                rect(g, rx - 0.45F, ry - 0.45F, rx + 0.45F, ry + 0.45F, a(alpha * (0.75F - (r - 4.5F) * 0.2F), 0xFFF3B0));
            }
        }
        rect(g, sx - 3.5F, sy - 3.5F, sx + 3.5F, sy + 3.5F, a(alpha * (0.35F + 0.1F * Mth.sin(t * 0.1F)), 0xFFF3B0));
        rect(g, sx - 2.5F, sy - 2.5F, sx + 2.5F, sy + 2.5F, a(alpha, 0xFFE070));
        // clouds drifting, the higher ones further
        for (int k = 0; k < 4; k++) {
            float depth = 0.6F + 0.35F * k;
            float cx = x0 + Mth.frac(k * 0.37F + t * 0.0022F * depth) * (x1 - x0 + 18.0F) - 9.0F - lx * depth * 1.4F;
            float cy = y0 + 3.0F + k * 3.6F - ly * depth;
            rect(g, cx, cy, cx + 9.0F, cy + 2.0F, a(alpha * 0.9F, 0xFFFFFF));
            rect(g, cx + 2.0F, cy - 1.2F, cx + 6.0F, cy, a(alpha * 0.9F, 0xFFFFFF));
            rect(g, cx, cy + 1.4F, cx + 9.0F, cy + 2.0F, a(alpha * 0.35F, 0x9AB8D8));
        }
        // birds, their wings beating
        for (int k = 0; k < 3; k++) {
            float bx = x0 + Mth.frac(t * 0.0045F + k * 0.07F) * (x1 - x0 + 16.0F) - 8.0F;
            float by = y0 + 13.0F + k * 1.6F + Mth.sin(t * 0.05F + k) * 1.5F - ly * 1.5F;
            float beat = Mth.sin(t * 0.7F + k * 1.4F) * 0.7F;
            rect(g, bx - 1.5F, by - beat, bx - 0.3F, by - beat + 0.5F, a(alpha * 0.8F, 0x2A3A4A));
            rect(g, bx - 0.3F, by, bx + 0.3F, by + 0.6F, a(alpha * 0.8F, 0x2A3A4A));
            rect(g, bx + 0.3F, by - beat, bx + 1.5F, by - beat + 0.5F, a(alpha * 0.8F, 0x2A3A4A));
        }
        // mountains, hills, a wood and a house with its smoke
        hills(g, x0, y1, x1, 19.0F - ly * 0.6F, 0.17F, 0x8FB4C8, alpha, 4.0F + lx * 0.20F);
        hills(g, x0, y1, x1, 14.0F - ly * 1.0F, 0.11F, 0x6FB04A, alpha, lx * 0.22F);
        for (int k = 0; k < 3; k++) {
            float tx = x0 + 6.0F + k * 7.0F - lx * 2.4F;
            float ty = y1 - 7.0F - (k % 2) * 1.6F - ly * 1.6F;
            float sway = Mth.sin(t * 0.05F + k * 1.7F) * 0.5F;
            rect(g, tx, ty - 6.0F, tx + 1.5F, ty, a(alpha, 0x6B4A2A));
            rect(g, tx - 3.0F + sway, ty - 11.0F, tx + 4.5F + sway, ty - 5.0F, a(alpha, k % 2 == 0 ? 0x3E8A2E : 0x347A28));
            rect(g, tx - 1.5F + sway * 1.4F, ty - 12.5F, tx + 3.0F + sway * 1.4F, ty - 11.0F, a(alpha, 0x57A640));
            rect(g, tx - 3.0F + sway, ty - 11.0F, tx - 1.0F + sway, ty - 9.0F, a(alpha * 0.5F, 0x8AD068));
        }
        float hx = x0 + 34.0F - lx * 2.8F;
        float hy = y1 - ly * 1.8F;
        for (int k = 0; k < 5; k++) {
            float life = Mth.frac(t * 0.012F + k * 0.2F);
            float px = hx + 6.0F + life * 3.0F + Mth.sin(t * 0.06F + k * 2.0F) * 0.8F * life;
            float size = 0.6F + 1.3F * life;
            rect(g, px - size, hy - 14.0F - life * 9.0F - size, px + size, hy - 14.0F - life * 9.0F + size, a(alpha * 0.6F * (1.0F - life), 0xF4F4F4));
        }
        rect(g, hx + 5.0F, hy - 14.5F, hx + 6.6F, hy - 11.0F, a(alpha, 0x7A6A60));
        rect(g, hx, hy - 10.0F, hx + 7.0F, hy - 4.0F, a(alpha, 0xB8905A));
        rect(g, hx - 1.0F, hy - 12.5F, hx + 8.0F, hy - 10.0F, a(alpha, 0x8A3A2A));
        rect(g, hx - 1.0F, hy - 12.5F, hx + 8.0F, hy - 11.7F, a(alpha, 0xB0503A));
        rect(g, hx + 3.6F, hy - 8.0F, hx + 5.1F, hy - 4.0F, a(alpha, 0x4A2E1A));
        rect(g, hx + 1.0F, hy - 8.4F, hx + 2.6F, hy - 6.8F, a(alpha, 0xFFE28A));
        hills(g, x0, y1, x1, 7.5F - ly * 1.8F, 0.19F, 0x4E9A34, alpha, 2.0F + lx * 0.6F);
        // the near grass, blown in waves, with flowers in it
        for (int k = 0; k < 18; k++) {
            float gx = x0 + k * 3.1F - lx * 4.0F;
            float blow = Mth.sin(t * 0.09F - k * 0.5F) * 0.8F;
            rect(g, gx + blow, y1 - 3.6F - ly * 1.5F, gx + 0.7F + blow, y1 - 2.0F - ly * 1.5F, a(alpha, 0x7CC656));
            rect(g, gx, y1 - 2.0F - ly * 1.5F, gx + 0.7F, y1, a(alpha, 0x5FAE40));
            if (k % 5 == 2) {
                rect(g, gx + blow - 0.4F, y1 - 4.6F - ly * 1.5F, gx + blow + 1.1F, y1 - 3.4F - ly * 1.5F, a(alpha, k % 2 == 0 ? 0xFF7A8A : 0xFFE060));
            }
        }
    }

    private static void hearthArt(GuiGraphics g, float x0, float y0, float x1, float y1, float t, float alpha, float lx, float ly) {
        grad(g, x0, y0, x1, y1, a(alpha, 0x8A72DC), a(alpha, 0xF4E0FA));
        // ribbons of light waving in the sky
        for (int k = 0; k < 2; k++) {
            for (float x = x0; x < x1; x += 1.5F) {
                float wave = y0 + 6.0F + k * 5.0F + Mth.sin(x * 0.12F + t * 0.03F + k * 2.0F) * 2.4F + ly * 0.6F;
                float strong = 0.5F + 0.5F * Mth.sin(x * 0.2F - t * 0.05F + k);
                rect(g, x, wave, x + 1.5F, wave + 3.5F, a(alpha * 0.28F * strong, k == 0 ? 0x9CF6FF : 0xF6B8FF));
                rect(g, x, wave, x + 1.5F, wave + 1.0F, a(alpha * 0.35F * strong, 0xFFFFFF));
            }
        }
        // two moons
        float mx = x0 + 38.0F + lx * 1.0F;
        float my = y0 + 4.0F + ly * 0.8F;
        rect(g, mx - 1.5F, my - 1.5F, mx + 5.5F, my + 5.5F, a(alpha * (0.25F + 0.08F * Mth.sin(t * 0.07F)), 0xFFF6FF));
        rect(g, mx, my, mx + 4.0F, my + 4.0F, a(alpha, 0xFFF6FF));
        rect(g, mx + 2.4F, my + 2.0F, mx + 3.4F, my + 3.0F, a(alpha, 0xE0D0F0));
        rect(g, mx + 6.0F + lx * 0.5F, my + 3.0F, mx + 8.0F + lx * 0.5F, my + 5.0F, a(alpha * 0.8F, 0xE0F4FF));
        hills(g, x0, y1, x1, 18.0F - ly * 0.6F, 0.15F, 0xCDB6F0, alpha, 5.0F + lx * 0.2F);
        hills(g, x0, y1, x1, 12.0F - ly * 1.0F, 0.13F, 0xB49CE8, alpha, 1.0F + lx * 0.26F);
        // a crystal, leaning, light running up it
        float cx = x0 + 42.0F - lx * 2.6F;
        float cy = y1 - ly * 1.7F;
        float glow = 0.6F + 0.4F * Mth.sin(t * 0.1F);
        rect(g, cx - 3.0F, cy - 24.0F, cx + 7.0F, cy - 5.0F, a(alpha * 0.16F * glow, 0xD8B8FF));
        for (int k = 0; k < 10; k++) {
            float w = 3.0F - k * 0.28F;
            float run = Mth.clamp(1.0F - Math.abs(Mth.frac(t * 0.02F) * 14.0F - k), 0.0F, 1.0F);
            rect(g, cx + k * 0.45F - w / 2.0F, cy - 8.0F - k * 1.6F, cx + k * 0.45F + w / 2.0F, cy - 6.4F - k * 1.6F, a(alpha, 0x4A2490));
            rect(g, cx + k * 0.45F - w / 2.0F, cy - 8.0F - k * 1.6F, cx + k * 0.45F, cy - 6.4F - k * 1.6F, a(alpha * (0.35F + 0.65F * run), 0xC9A8FF));
        }
        rect(g, cx + 0.5F, cy - 18.0F, cx + 1.6F, cy - 9.0F, a(alpha * glow, 0xE8D4FF));
        // tall birches with violet crowns
        for (int k = 0; k < 3; k++) {
            float bx = x0 + 6.0F + k * 11.0F - lx * (2.0F + k * 0.4F);
            float top = y1 - 26.0F + k * 3.0F - ly * 1.6F;
            rect(g, bx, top + 6.0F, bx + 1.4F, y1 - 3.0F, a(alpha, 0xEDEBE6));
            rect(g, bx + 1.0F, top + 6.0F, bx + 1.4F, y1 - 3.0F, a(alpha, 0xC4BCCB));
            rect(g, bx, top + 12.0F, bx + 1.0F, top + 12.8F, a(alpha, 0x3A3540));
            rect(g, bx + 0.4F, top + 16.0F, bx + 1.4F, top + 16.7F, a(alpha, 0x3A3540));
            float sway = Mth.sin(t * 0.04F + k) * 0.7F;
            rect(g, bx - 4.0F + sway, top, bx + 5.4F + sway, top + 7.0F, a(alpha, 0xA67FE0));
            rect(g, bx - 4.0F + sway, top + 5.0F, bx + 5.4F + sway, top + 7.0F, a(alpha, 0x8A64C8));
            rect(g, bx - 2.5F + sway * 1.4F, top - 1.5F, bx + 3.9F + sway * 1.4F, top, a(alpha, 0xBE9CF0));
            rect(g, bx - 3.4F + sway, top + 0.6F, bx - 0.4F + sway, top + 2.6F, a(alpha * 0.6F, 0xDCC4FF));
        }
        hills(g, x0, y1, x1, 6.0F - ly * 1.6F, 0.21F, 0x9A78D8, alpha, 3.0F + lx * 0.6F);
        // petals coming down, turning edge on and back
        for (int k = 0; k < 9; k++) {
            float v = Mth.frac(t * (0.005F + k % 3 * 0.0015F) + k * 0.37F);
            float px = x0 + Mth.frac(k * 0.618F + v * 0.25F) * (x1 - x0) + Mth.sin(t * 0.07F + k * 1.9F) * 2.0F - lx * 3.5F;
            float py = y0 + v * (y1 - y0);
            float wide = 0.35F + 0.7F * Mth.abs(Mth.sin(t * 0.12F + k * 1.3F));
            rect(g, px - wide, py, px + wide, py + 0.8F, a(alpha * Mth.sin(v * Mth.PI), k % 2 == 0 ? 0xD9B8FF : 0xF4DCFF));
        }
        // the aura: motes of cyan, violet and white rising
        for (int k = 0; k < 14; k++) {
            float u = Mth.frac(k * 0.618F);
            float v = Mth.frac(t * (0.006F + k % 3 * 0.002F) + k * 0.29F);
            float ax = x0 + 1.0F + u * (x1 - x0 - 2.0F) + Mth.sin(t * 0.05F + k) * 0.8F - lx * (1.5F + k % 3);
            float ay = y1 - 2.0F - v * (y1 - y0 - 4.0F);
            int col = k % 3 == 0 ? 0x8EF0FF : k % 3 == 1 ? 0xD2B4FF : 0xFFFFFF;
            float s = 0.5F + 0.4F * Mth.sin(v * Mth.PI);
            rect(g, ax - s, ay - s, ax + s * 2.0F, ay + s * 2.0F, a(alpha * 0.25F * Mth.sin(v * Mth.PI), col));
            rect(g, ax, ay, ax + s, ay + s, a(alpha * Mth.sin(v * Mth.PI), col));
        }
    }

    /** Rolling hills of {@code rgb}, {@code height} tall, filling down to {@code bottom}. */
    private static void hills(GuiGraphics g, float x0, float bottom, float x1, float height, float freq, int rgb, float alpha, float phase) {
        for (float x = x0; x < x1; x += 1.0F) {
            float h = height * (0.55F + 0.3F * Mth.sin(x * freq + phase) + 0.15F * Mth.sin(x * freq * 2.7F + phase * 2.0F));
            rect(g, x, bottom - h, Math.min(x1, x + 1.0F), bottom, a(alpha, rgb));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && chosen < 0 && hovered >= 0) {
            chosen = hovered;
            chosenAt = ticks;
            picked();
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F);
            play(SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (chosen < 0 && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT)) {
            int pick = key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? 0 : 1;
            chosen = pick;
            chosenAt = ticks;
            picked();
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // the night is drawn in render
    }

    /** Client hook: open the cards once in the world (the screen waits for the level to load). */
    public static void deal(HearthGate.Choose choose) {
        if (!System.getProperty("otherside.cutsceneDemo", "").isEmpty()) {
            return; // the demos go where they go (the hearth demo shows the cards itself)
        }
        pending = choose.here();
    }

    private static int pending = -2;

    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (pending >= -1 && mc.level != null && mc.player != null && mc.screen == null && mc.getOverlay() == null) {
            int here = pending;
            pending = -2;
            mc.setScreen(new WorldCardsScreen(here));
        }
    }
}
