package com.marco.otherside.client.hearth;

import com.marco.otherside.hearth.HearthGate;
import com.mojang.math.Axis;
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
    private final float[] lift = new float[2];
    private final float[] lastLift = new float[2];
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
        for (int i = 0; i < 2; i++) {
            lastLift[i] = lift[i];
            boolean hover = chosen < 0 && i == hovered;
            lift[i] = Mth.lerp(0.35F, lift[i], hover ? 1.0F : 0.0F);
        }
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
        // the night behind: darkened, a glow in the middle, stars drifting
        float bg = smooth(t / 8.0F);
        g.fillGradient(0, 0, width, height, Math.round(bg * 0xD0) << 24 | 0x0C0818, Math.round(bg * 0xE8) << 24 | 0x05030C);
        int glow = Math.round(bg * 60.0F) << 24 | 0x6A4CC0;
        g.fillGradient(width / 4, height / 3, width * 3 / 4, height * 2 / 3, 0x006A4CC0, glow);
        for (int i = 0; i < 46; i++) {
            float sx = Mth.frac(i * 0.6180339F + t * 0.0008F * (1 + i % 3)) * width;
            float sy = Mth.frac(i * 0.4142136F + t * 0.0012F) * height;
            float tw = 0.4F + 0.6F * Mth.abs(Mth.sin(t * 0.05F + i));
            int c = Math.round(bg * tw * 200.0F) << 24 | (i % 4 == 0 ? 0xBFE9FF : 0xFFFFFF);
            g.fill(Math.round(sx), Math.round(height - sy), Math.round(sx) + 1, Math.round(height - sy) + 1, c);
        }
        // the title
        float ta = smooth((t - 4.0F) / 10.0F);
        if (ta > 0.03F) {
            g.pose().pushPose();
            g.pose().translate(width / 2.0F, 18.0F + (1.0F - ta) * -8.0F, 0.0F);
            g.pose().scale(1.5F, 1.5F, 1.0F);
            g.drawCenteredString(font, title, 0, 0, Math.round(ta * 255.0F) << 24 | 0xF3E7FF);
            g.pose().popPose();
            g.drawCenteredString(font, Component.translatable("screen.otherside.worlds.hint"), width / 2, 34,
                    Math.round(ta * 180.0F) << 24 | 0xB8AECB);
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
        int over = chosen >= 0 ? chosen : lift[0] > lift[1] ? 0 : 1;
        g.flush();
        drawCard(g, 1 - over, t, partialTick, mouseX, mouseY);
        drawCard(g, over, t, partialTick, mouseX, mouseY);
        g.flush();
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
        float lifted = Mth.lerp(pt, lastLift[i], lift[i]);
        float sc = s * (1.0F + 0.07F * lifted);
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
        y -= lifted * 10.0F;
        g.pose().pushPose();
        g.pose().translate(x, y, 50.0F + lifted * 50.0F + (i == chosen ? 100.0F : 0.0F));
        g.pose().mulPose(Axis.ZP.rotationDegrees(spin + (i == 0 ? -3.0F : 3.0F) * (1.0F - lifted)));
        if (lifted > 0.01F) {
            // leaning towards the mouse
            float lx = Mth.clamp((mouseX - x) / (W * s / 2.0F), -1.0F, 1.0F);
            float ly = Mth.clamp((mouseY - y) / (H * s / 2.0F), -1.0F, 1.0F);
            g.pose().mulPose(Axis.YP.rotationDegrees(lx * 14.0F * lifted));
            g.pose().mulPose(Axis.XP.rotationDegrees(-ly * 10.0F * lifted));
        }
        g.pose().scale(sc * Math.max(0.04F, Math.abs(flip)), sc, 1.0F);
        g.pose().translate(-W / 2.0F, -H / 2.0F, 0.0F);
        if (face) {
            face(g, i, t, alpha, lifted);
        } else {
            back(g, t, alpha);
        }
        g.pose().popPose();
    }

    private static int a(float alpha, int rgb) {
        return Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int argb) {
        // card units are fractions of a pixel once scaled: draw in tenths
        g.pose().pushPose();
        g.pose().scale(0.1F, 0.1F, 1.0F);
        g.fill(RenderType.guiOverlay(), Math.round(x0 * 10.0F), Math.round(y0 * 10.0F), Math.round(x1 * 10.0F), Math.round(y1 * 10.0F), argb);
        g.pose().popPose();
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
        for (int i = 0; i < 6; i++) {
            float r = 6.0F + i * 4.0F;
            rect(g, W / 2 - r, H / 2 - 0.3F, W / 2 + r, H / 2 + 0.3F, a(alpha * 0.3F, 0xC9A24A));
            rect(g, W / 2 - 0.3F, H / 2 - r, W / 2 + 0.3F, H / 2 + r, a(alpha * 0.3F, 0xC9A24A));
        }
        rect(g, W / 2 - 5, H / 2 - 5, W / 2 + 5, H / 2 + 5, a(alpha, 0xC9A24A));
        rect(g, W / 2 - 3, H / 2 - 3, W / 2 + 3, H / 2 + 3, a(alpha, 0x2A1E4A));
    }

    private void face(GuiGraphics g, int i, float t, float alpha, float lifted) {
        boolean hearth = i == 1;
        int frame = hearth ? 0x9A6CE0 : 0x5FAF4A;
        // a glow round the card when lifted
        if (lifted > 0.02F) {
            float p = 0.5F + 0.5F * Mth.sin(t * 0.25F);
            rect(g, -2.0F, -2.0F, W + 2.0F, H + 2.0F, a(alpha * lifted * (0.35F + 0.25F * p), hearth ? 0xC8A8FF : 0xB8F0A0));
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
        // the picture
        float px0 = 4.5F;
        float py0 = 13.0F;
        float px1 = W - 4.5F;
        float py1 = 47.0F;
        rect(g, px0 - 0.6F, py0 - 0.6F, px1 + 0.6F, py1 + 0.6F, a(alpha, 0x0B0910));
        if (hearth) {
            hearthArt(g, px0, py0, px1, py1, t, alpha);
        } else {
            overworldArt(g, px0, py0, px1, py1, t, alpha);
        }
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
        text(g, foot, W / 2.0F, H - 7.0F, 0.45F, a(alpha * blink, isHere ? 0xC9A24A : 0xFFFFFF), true);
    }

    private static void overworldArt(GuiGraphics g, float x0, float y0, float x1, float y1, float t, float alpha) {
        grad(g, x0, y0, x1, y1, a(alpha, 0x7FB8F0), a(alpha, 0xCFE8FF));
        // the sun
        float sx = x0 + 40.0F;
        float sy = y0 + 8.0F + Mth.sin(t * 0.02F) * 0.6F;
        rect(g, sx - 3.5F, sy - 3.5F, sx + 3.5F, sy + 3.5F, a(alpha * 0.4F, 0xFFF3B0));
        rect(g, sx - 2.5F, sy - 2.5F, sx + 2.5F, sy + 2.5F, a(alpha, 0xFFE070));
        // clouds drifting
        for (int k = 0; k < 3; k++) {
            float cx = x0 + Mth.frac(k * 0.37F + t * 0.0025F) * (x1 - x0 + 14.0F) - 7.0F;
            float cy = y0 + 4.0F + k * 4.0F;
            rect(g, Math.max(x0, cx), cy, Math.min(x1, cx + 9.0F), cy + 2.0F, a(alpha * 0.9F, 0xFFFFFF));
            rect(g, Math.max(x0, cx + 2.0F), cy - 1.2F, Math.min(x1, cx + 6.0F), cy, a(alpha * 0.9F, 0xFFFFFF));
        }
        // hills, a tree, a house
        hills(g, x0, y1, x1, 14.0F, 0.11F, 0x6FB04A, alpha, 0.0F);
        hills(g, x0, y1, x1, 9.0F, 0.19F, 0x4E9A34, alpha, 2.0F);
        float tx = x0 + 12.0F;
        rect(g, tx, y1 - 13.0F, tx + 1.5F, y1 - 7.0F, a(alpha, 0x6B4A2A));
        rect(g, tx - 3.0F, y1 - 18.0F, tx + 4.5F, y1 - 12.0F, a(alpha, 0x3E8A2E));
        float hx = x0 + 34.0F;
        rect(g, hx, y1 - 10.0F, hx + 7.0F, y1 - 5.0F, a(alpha, 0xB8905A));
        rect(g, hx - 1.0F, y1 - 12.5F, hx + 8.0F, y1 - 10.0F, a(alpha, 0x8A3A2A));
        rect(g, hx + 3.0F, y1 - 8.0F, hx + 4.5F, y1 - 5.0F, a(alpha, 0x4A2E1A));
    }

    private static void hearthArt(GuiGraphics g, float x0, float y0, float x1, float y1, float t, float alpha) {
        grad(g, x0, y0, x1, y1, a(alpha, 0x9B86E0), a(alpha, 0xF0DDF8));
        // two moons
        rect(g, x0 + 38.0F, y0 + 4.0F, x0 + 42.0F, y0 + 8.0F, a(alpha, 0xFFF6FF));
        rect(g, x0 + 44.0F, y0 + 7.0F, x0 + 46.0F, y0 + 9.0F, a(alpha * 0.8F, 0xE0F4FF));
        hills(g, x0, y1, x1, 12.0F, 0.13F, 0xB49CE8, alpha, 1.0F);
        // a crystal, leaning, glowing
        float cx = x0 + 42.0F;
        float glow = 0.6F + 0.4F * Mth.sin(t * 0.1F);
        for (int k = 0; k < 10; k++) {
            float w = 3.0F - k * 0.28F;
            rect(g, cx + k * 0.45F - w / 2.0F, y1 - 8.0F - k * 1.6F, cx + k * 0.45F + w / 2.0F, y1 - 6.4F - k * 1.6F, a(alpha, 0x4A2490));
        }
        rect(g, cx + 0.5F, y1 - 18.0F, cx + 1.6F, y1 - 9.0F, a(alpha * glow, 0xC9A8FF));
        // tall birches with violet crowns
        for (int k = 0; k < 3; k++) {
            float bx = x0 + 6.0F + k * 11.0F;
            float top = y1 - 26.0F + k * 3.0F;
            rect(g, bx, top + 6.0F, bx + 1.4F, y1 - 5.0F, a(alpha, 0xEDEBE6));
            rect(g, bx, top + 12.0F, bx + 1.4F, top + 12.8F, a(alpha, 0x3A3540));
            float sway = Mth.sin(t * 0.04F + k) * 0.6F;
            rect(g, bx - 4.0F + sway, top, bx + 5.4F + sway, top + 7.0F, a(alpha, 0xA67FE0));
            rect(g, bx - 2.5F + sway, top - 1.5F, bx + 3.9F + sway, top, a(alpha, 0xBE9CF0));
        }
        hills(g, x0, y1, x1, 6.0F, 0.21F, 0x9A78D8, alpha, 3.0F);
        // the aura: motes of cyan, violet and white rising
        for (int k = 0; k < 12; k++) {
            float u = Mth.frac(k * 0.618F);
            float v = Mth.frac(t * (0.006F + k % 3 * 0.002F) + k * 0.29F);
            float mx = x0 + 1.0F + u * (x1 - x0 - 2.0F) + Mth.sin(t * 0.05F + k) * 0.8F;
            float my = y1 - 2.0F - v * (y1 - y0 - 4.0F);
            int col = k % 3 == 0 ? 0x8EF0FF : k % 3 == 1 ? 0xD2B4FF : 0xFFFFFF;
            float s = 0.5F + 0.4F * Mth.sin(v * Mth.PI);
            rect(g, mx, my, mx + s, my + s, a(alpha * Mth.sin(v * Mth.PI), col));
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
