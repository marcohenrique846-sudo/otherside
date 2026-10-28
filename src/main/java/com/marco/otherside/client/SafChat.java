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
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;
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
    /** Saf's colours: her screen's green. */
    public static final int GREEN = 0xFF9CFF5E;
    private static final int GREEN_DARK = 0xFF3E7A26;
    private static final int BACKGROUND = 0xE00C1209;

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
    }

    static void close() {
        talkingTo = null;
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
            WAS_INSIDE.clear();
            HEARD.clear();
            return;
        }
        if (talkingTo != null) {
            if (!(mc.screen instanceof SafChatScreen) || talkingTo.isRemoved() || talkingTo.distanceToSqr(mc.player) > 16.0D * 16.0D) {
                if (mc.screen instanceof SafChatScreen) {
                    mc.setScreen(null);
                }
                talkingTo = null;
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
                greeter = saf;
                greetingNode = saf.getSpeech();
                greetingTyped = 0;
                greetingLeft = GREETING_LINGER;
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
            greeter = pendingGreeting;
            greetingNode = GREETED.add(greeter.getUUID()) ? SafDialogue.GREETING : SafDialogue.WELCOME_BACK;
            greetingTyped = 0;
            greetingLeft = GREETING_LINGER;
            pendingGreeting = null;
        }
        if (greeter != null) {
            String line = text(greetingNode);
            if (greeter.isRemoved() || talkingTo != null) {
                greeter = null;
            } else if (greetingTyped < line.length()) {
                greetingTyped = type(greetingTyped, line);
            } else if (--greetingLeft <= 0) {
                greeter = null;
            }
        }
    }

    /** Types a few more letters of {@code line}, with a blip now and then. */
    private static int type(int shown, String line) {
        if (shown >= line.length()) {
            return shown;
        }
        int next = Math.min(line.length(), shown + LETTERS_PER_TICK);
        if (shown / 4 != next / 4 && line.charAt(next - 1) != ' ') {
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

    /** The panel: her face on the left, her name, and the first {@code shown} letters of {@code line}. */
    static void drawPanel(GuiGraphics g, Font font, int x, int y, int w, int h, SafEntity saf, String line, int shown, float alpha) {
        int border = withAlpha(GREEN, alpha);
        g.fill(x, y, x + w, y + h, withAlpha(BACKGROUND, alpha));
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
        // her face, cut from the screen of her texture
        int px = x + PAD;
        int py = y + PAD;
        g.fill(px - 1, py - 1, px + PORTRAIT_W + 1, py + PORTRAIT_H + 1, withAlpha(GREEN_DARK, alpha));
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(SafRenderer.texture(SafRenderer.face(saf, saf.tickCount)), px, py, PORTRAIT_W, PORTRAIT_H, 11.0F, 11.0F, 44, 27, 128, 128);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        int tx = px + PORTRAIT_W + PAD;
        g.drawString(font, Component.literal("SAF"), tx, py, withAlpha(GREEN, alpha), false);
        int ty = py + 12;
        List<FormattedCharSequence> lines = font.split(FormattedText.of(line.substring(0, Math.min(shown, line.length()))), textWidth(w));
        for (FormattedCharSequence text : lines) {
            g.drawString(font, text, tx, ty, withAlpha(0xFFE6FFE0, alpha), false);
            ty += font.lineHeight + 2;
        }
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
