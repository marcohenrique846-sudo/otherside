package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.renderer.SafRenderer;
import com.marco.otherside.entity.SafDialogue;
import com.marco.otherside.entity.SafEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Talking with Saf, on the client. Her lines are typed out letter by letter in a panel at the bottom of the screen,
 * with her face beside them: as a passing message when you come into her castle (her greeting), and in
 * {@link SafChatScreen} when you right-click her, where you pick your answers ({@link SafDialogue}).
 */
public final class SafChat {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_greeting");
    /** Letters typed per tick. */
    public static final int LETTERS_PER_TICK = 2;
    /** How long the greeting stays once typed. */
    private static final int GREETING_LINGER = 100;
    private static final int GREETING_FADE = 20;
    /** The pause between two lines the server made her say, once she finished the first. */
    static final int LINE_GAP = 20;
    /** How many of those lines wait their turn at most (the oldest left unsaid). */
    static final int MAX_QUEUED = 2;
    /** Saf's colours: her screen's green. */
    public static final int GREEN = 0xFF9CFF5E;
    private static final int GREEN_DARK = 0xFF3E7A26;
    private static final int BACKGROUND = 0xE00C1209;
    /** And her red, when she is being evil. */
    private static final int RED = 0xFFFF5A4A;
    private static final int RED_DARK = 0xFF7A2620;
    private static final int BACKGROUND_RED = 0xE0140808;

    /** The Saf being talked to in the screen, and the node and letters shown. */
    @Nullable
    static SafEntity talkingTo;
    static String node = SafDialogue.START;
    static int typed;

    /** The greeting shown as a passing message. */
    @Nullable
    private static SafEntity greeter;
    private static String greetingNode = SafDialogue.GREETING;
    private static int greetingTyped;
    private static int greetingLeft;
    /** Ticks since the greeting panel came up (it slides in). */
    private static int greetingAge;
    /** Ticks since she finished the passing line (typed and said). */
    private static int greetingQuiet;
    /** Lines the server made the greeter say while she was still on another, said one after the other. */
    private static final ArrayDeque<String> QUEUED = new ArrayDeque<>();

    private static final Map<UUID, Boolean> WAS_INSIDE = new HashMap<>();
    /** The last line (by its number) each Saf around was seen saying. */
    private static final Map<UUID, Integer> HEARD = new HashMap<>();
    private static final Set<UUID> GREETED = new HashSet<>();
    /** A Saf whose castle the player just walked into: greets once she is on. */
    @Nullable
    private static SafEntity pendingGreeting;

    private SafChat() {
    }

    public static void open(SafEntity saf) {
        talkingTo = saf;
        go(SafDialogue.START);
        greeter = null;
        Minecraft.getInstance().setScreen(new SafChatScreen());
    }

    static void go(String next) {
        node = next;
        typed = 0;
        SafVoice.play(SafVoice.CASTLE, next);
    }

    /** Shows the whole line at once, and she stops saying it. */
    static void skip() {
        typed = text(node).length();
        SafVoice.stop();
    }

    static void close() {
        talkingTo = null;
        SafVoice.stop();
    }

    /** The mood of the line this Saf is saying to the player, or null. */
    @Nullable
    public static SafDialogue.Mood moodOf(SafEntity saf) {
        if (talkingTo == saf) {
            return SafDialogue.NODES.get(node).mood();
        }
        if (greeter == saf) {
            return SafDialogue.NODES.get(greetingNode).mood();
        }
        return null;
    }

    /** Whether this Saf is typing a line to the player right now. */
    public static boolean isTyping(SafEntity saf) {
        return (talkingTo == saf && typed < text(node).length()) || (greeter == saf && greetingTyped < text(greetingNode).length());
    }

    static String text(String node) {
        return Component.translatable(SafDialogue.textKey(node)).getString();
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            talkingTo = null;
            greeter = null;
            pendingGreeting = null;
            QUEUED.clear();
            WAS_INSIDE.clear();
            HEARD.clear();
            return;
        }
        if (talkingTo != null) {
            if (!(mc.screen instanceof SafChatScreen) || talkingTo.isRemoved() || talkingTo.distanceToSqr(mc.player) > 16.0D * 16.0D) {
                if (mc.screen instanceof SafChatScreen) {
                    mc.setScreen(null);
                }
                close();
            } else {
                typed = type(typed, text(node));
            }
        }
        // walking into a castle: she greets you once she is on
        for (SafEntity saf : mc.level.getEntitiesOfClass(SafEntity.class, mc.player.getBoundingBox().inflate(64.0D))) {
            // a line the server made her say (her core in the arena): shown to whoever is in there
            Integer heard = HEARD.put(saf.getUUID(), saf.getSpeechCount());
            if (heard != null && heard != saf.getSpeechCount() && talkingTo == null && saf.isInside(mc.player)
                    && SafDialogue.NODES.containsKey(saf.getSpeech())) {
                if (greeter == saf && !finished()) {
                    if (QUEUED.size() >= MAX_QUEUED) {
                        QUEUED.poll();
                    }
                    QUEUED.add(saf.getSpeech());
                } else {
                    show(saf, saf.getSpeech());
                }
            }
            if (saf.isCore() || saf.getState() == SafEntity.STATE_DEAD) {
                continue;
            }
            boolean inside = saf.isInside(mc.player);
            Boolean was = WAS_INSIDE.put(saf.getUUID(), inside);
            if (inside && (was == null || !was)) {
                pendingGreeting = saf;
            } else if (!inside && pendingGreeting == saf) {
                pendingGreeting = null;
            }
        }
        if (pendingGreeting != null && pendingGreeting.getState() == SafEntity.STATE_ON && talkingTo == null) {
            show(pendingGreeting, GREETED.add(pendingGreeting.getUUID()) ? SafDialogue.GREETING : SafDialogue.WELCOME_BACK);
            pendingGreeting = null;
        }
        if (greeter != null) {
            greetingAge++;
            String line = text(greetingNode);
            if (greeter.isRemoved()) {
                greeter = null;
                QUEUED.clear();
                SafVoice.stop();
            } else if (talkingTo != null) {
                greeter = null;
                QUEUED.clear();
            } else if (greetingTyped < line.length()) {
                greetingTyped = type(greetingTyped, line);
            } else if (!SafVoice.speaking()) {
                greetingQuiet++;
                if (finished() && !QUEUED.isEmpty()) {
                    show(greeter, QUEUED.poll());
                } else if (--greetingLeft <= 0) {
                    greeter = null;
                }
            }
        }
    }

    /** Shows {@code node} as the passing line of {@code saf}, and she says it. */
    private static void show(SafEntity saf, String node) {
        greeter = saf;
        greetingNode = node;
        greetingTyped = 0;
        greetingLeft = GREETING_LINGER;
        greetingAge = 0;
        greetingQuiet = 0;
        SafVoice.play(SafVoice.CASTLE, node);
    }

    /** Whether the passing line is done: typed, said, and a moment of quiet after it. */
    private static boolean finished() {
        return greeter == null || (greetingTyped >= text(greetingNode).length() && !SafVoice.speaking() && greetingQuiet >= LINE_GAP);
    }

    /** Types a few more letters of {@code line}, with a blip now and then. */
    private static int type(int shown, String line) {
        if (shown >= line.length()) {
            return shown;
        }
        int next = Math.min(line.length(), shown + LETTERS_PER_TICK);
        if (shown / 4 != next / 4 && line.charAt(next - 1) != ' ' && !SafVoice.speaking()) {
            Minecraft mc = Minecraft.getInstance();
            float pitch = 1.5F + mc.player.getRandom().nextFloat() * 0.3F;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), pitch, 0.18F));
        }
        return next;
    }

    /** The greeting as a passing panel at the bottom of the screen (above the hotbar). */
    public static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (greeter == null || mc.options.hideGui || mc.screen instanceof SafChatScreen) {
            return;
        }
        String line = text(greetingNode);
        float alpha = greetingTyped < line.length() ? 1.0F : Mth.clamp(greetingLeft / (float) GREETING_FADE, 0.0F, 1.0F);
        int width = Math.min(360, graphics.guiWidth() - 20);
        Component hint = Component.translatable("saf.otherside.hint");
        int height = panelHeight(mc.font, width, line, 1);
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - 60 - height;
        // it slides up as it comes, and back down as it fades
        float in = Mth.clamp((greetingAge + delta.getGameTimeDeltaPartialTick(false)) / 8.0F, 0.0F, 1.0F);
        float slide = (1.0F - in) * (1.0F - in) * (1.0F - in) * 40.0F + (1.0F - alpha) * 12.0F;
        y += (int) slide;
        alpha *= in;
        drawPanel(graphics, mc.font, x, y, width, height, greeter, line, greetingTyped, alpha);
        if (greetingTyped >= line.length() && !greeter.isCore()) {
            graphics.drawString(mc.font, hint, x + PORTRAIT_W + 14, y + height - 13, withAlpha(GREEN_DARK | 0xFF000000, alpha), false);
        }
    }

    static final int PORTRAIT_W = 66;
    static final int PORTRAIT_H = 40;
    private static final int PAD = 8;

    static int textWidth(int panelWidth) {
        return panelWidth - PORTRAIT_W - PAD * 3;
    }

    /** Height of a panel holding {@code line} (wrapped) and {@code extraLines} more lines under it. */
    static int panelHeight(Font font, int width, String line, int extraLines) {
        int lines = font.split(FormattedText.of(line), textWidth(width)).size() + extraLines;
        return Math.max(PORTRAIT_H + PAD * 2, PAD * 2 + 12 + lines * (font.lineHeight + 2));
    }

    /**
     * The panel: her face on the left (with scan lines, and slipping out of place when she glitches or grins), her name
     * with a signal meter, and the first {@code shown} letters of {@code line} with a blinking cursor. In red when she
     * is being evil, the letters trembling.
     */
    static void drawPanel(GuiGraphics g, Font font, int x, int y, int w, int h, SafEntity saf, String line, int shown, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level == null ? 0L : mc.level.getGameTime()) + mc.getTimer().getGameTimeDeltaPartialTick(false);
        String face = SafRenderer.face(saf, saf.tickCount);
        boolean evil = face.startsWith("evil") || face.startsWith("scary");
        boolean glitch = face.startsWith("glitch");
        boolean typing = shown < line.length();
        int main = evil ? RED : GREEN;
        int dark = evil ? RED_DARK : GREEN_DARK;
        // the frame glows brighter while she is typing
        float glow = typing ? 0.75F + 0.25F * Mth.sin(time * 0.5F) : 1.0F;
        int border = withAlpha(lerp(dark, main, glow), alpha);
        g.fill(x, y, x + w, y + h, withAlpha(evil ? BACKGROUND_RED : BACKGROUND, alpha));
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
        // data drifting up behind her words, a glint going round the frame
        com.marco.otherside.client.gui.Motion.motes(g, x + 1, y + 1, x + w - 1, y + h - 1, 22, typing ? 16.0F : 8.0F, x + w / 2.0F, y + h / 2.0F, 0.4F * alpha, main & 0xFFFFFF);
        com.marco.otherside.client.gui.Motion.runner(g, x, y, w, h, time * 0.004F, 70.0F, 0xFFFFFF, 0.7F * alpha);
        // corner brackets
        int c = withAlpha(main, alpha);
        g.fill(x - 2, y - 2, x + 6, y, c);
        g.fill(x - 2, y - 2, x, y + 6, c);
        g.fill(x + w - 6, y + h, x + w + 2, y + h + 2, c);
        g.fill(x + w, y + h - 6, x + w + 2, y + h + 2, c);
        // her face, cut from the screen of her texture
        int px = x + PAD;
        int py = y + PAD;
        g.fill(px - 1, py - 1, px + PORTRAIT_W + 1, py + PORTRAIT_H + 1, withAlpha(dark, alpha));
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        ResourceLocation texture = SafRenderer.texture(face);
        boolean slip = (glitch || evil) && ((int) time / 3) % (glitch ? 2 : 9) == 0;
        if (slip) {
            // torn into strips, each pushed aside
            int strips = 5;
            for (int i = 0; i < strips; i++) {
                int sy = PORTRAIT_H * i / strips, ey = PORTRAIT_H * (i + 1) / strips;
                int shift = (int) (Mth.sin(time * 3.1F + i * 2.3F) * (glitch ? 4.0F : 2.0F));
                float v0 = 11.0F + 27.0F * sy / PORTRAIT_H;
                int vh = Math.max(1, Math.round(27.0F * (ey - sy) / PORTRAIT_H));
                g.enableScissor(px, py + sy, px + PORTRAIT_W, py + ey);
                g.blit(texture, px + shift, py + sy, PORTRAIT_W, ey - sy, 11.0F, v0, 44, vh, 128, 128);
                g.disableScissor();
            }
        } else {
            g.blit(texture, px, py, PORTRAIT_W, PORTRAIT_H, 11.0F, 11.0F, 44, 27, 128, 128);
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        // scan lines, and a brighter line rolling down
        for (int sy = 0; sy < PORTRAIT_H; sy += 2) {
            g.fill(px, py + sy, px + PORTRAIT_W, py + sy + 1, withAlpha(0x30000000, alpha));
        }
        int roll = (int) ((time * 1.5F) % (PORTRAIT_H + 10)) - 5;
        if (roll >= 0 && roll < PORTRAIT_H) {
            g.fill(px, py + roll, px + PORTRAIT_W, py + roll + 2, withAlpha((main & 0xFFFFFF) | 0x40000000, alpha));
        }
        int tx = px + PORTRAIT_W + PAD;
        g.drawString(font, Component.literal("SAF"), tx, py, withAlpha(main, alpha), false);
        // her signal: bars going up and down while she talks
        int bars = typing || saf.isTalking() ? 1 + (int) ((Mth.sin(time * 0.7F) * 0.5F + 0.5F) * 3.99F) : 4;
        int bx = tx + font.width("SAF") + 5;
        for (int i = 0; i < 4; i++) {
            int bh = 2 + i * 2;
            g.fill(bx + i * 3, py + 8 - bh, bx + i * 3 + 2, py + 8, withAlpha(i < bars ? main : dark, alpha));
        }
        int ty = py + 12;
        int textColour = evil ? 0xFFFFD6D0 : 0xFFE6FFE0;
        List<FormattedText> lines = font.getSplitter().splitLines(line.substring(0, Math.min(shown, line.length())), textWidth(w), net.minecraft.network.chat.Style.EMPTY);
        int lastX = tx, lastY = ty;
        int index = 0;
        for (FormattedText text : lines) {
            String row = text.getString();
            if (!evil) {
                g.drawString(font, row, tx, ty, withAlpha(textColour, alpha), false);
                lastX = tx + font.width(row);
            } else {
                // trembling letters
                int cx = tx;
                for (int i = 0; i < row.length(); i++, index++) {
                    String ch = String.valueOf(row.charAt(i));
                    float wobble = Mth.sin(time * 0.45F + index * 0.6F) * 1.2F;
                    int jitter = ((int) time + index * 7) % 23 == 0 ? 1 : 0;
                    g.drawString(font, ch, cx + jitter, (int) (ty + wobble), withAlpha(textColour, alpha), false);
                    cx += font.width(ch);
                }
                lastX = cx;
            }
            lastY = ty;
            ty += font.lineHeight + 2;
        }
        if (typing || ((int) time / 8) % 2 == 0) {
            g.fill(lastX + 1, lastY + font.lineHeight - 2, lastX + 6, lastY + font.lineHeight - 1, withAlpha(main, alpha));
        }
    }

    private static int lerp(int from, int to, float t) {
        int r = (int) Mth.lerp(t, from >> 16 & 255, to >> 16 & 255);
        int gr = (int) Mth.lerp(t, from >> 8 & 255, to >> 8 & 255);
        int b = (int) Mth.lerp(t, from & 255, to & 255);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    static int withAlpha(int argb, float alpha) {
        int a = (int) ((argb >>> 24) * alpha);
        return Math.max(a, 4) << 24 | (argb & 0xFFFFFF);
    }

    /** The area of the Saf the player is in (for the music), or null. */
    @Nullable
    public static AABB castleAround(Minecraft mc) {
        for (SafEntity saf : mc.level.getEntitiesOfClass(SafEntity.class, mc.player.getBoundingBox().inflate(64.0D))) {
            if (!saf.isCore() && saf.getState() != SafEntity.STATE_DEAD && saf.isInside(mc.player)) {
                return saf.getArea();
            }
        }
        return null;
    }
}
