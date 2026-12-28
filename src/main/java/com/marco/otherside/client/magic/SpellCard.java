package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Spell;
import com.marco.otherside.magic.SpellGroup;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.List;

/**
 * A spell drawn as a playing card, the same in the magic screen (F6) and in the spell menu in the world (Alt). In card
 * units ({@link #W} by {@link #H}, y down), from the top:
 * <ul>
 *   <li>a dark frame and, inside it, a frame in its group's colour ({@link SpellGroup#frame});</li>
 *   <li>the title bar: its name, and its mana cost in a blue gem;</li>
 *   <li>the art: the spell's icon floating on a glow of its colour, sparks rising (and, while it recharges, darkened
 *       from the top as long as there is left);</li>
 *   <li>the type line: its group (basic, advanced, of the grimoire) and its level (pips);</li>
 *   <li>the text box, like parchment: what it does now and, when there is room, its description;</li>
 *   <li>the foot: its level and its cooldown.</li>
 * </ul>
 * It is drawn through a {@link Canvas}: one for the screen ({@link Gui}), one for the world ({@link World}). Nothing is
 * laid over the icon or the text: in the world, the text and the icons are drawn after every rectangle (other render
 * types), so a darkening layer in front of them would hide them. A card that cannot be cast now is darkened in its own
 * colours instead ({@link Dimmed}), and the recharge shade sits under the icon.
 */
public final class SpellCard {

    /** The card's size, in card units (the proportions of a playing card). */
    public static final float W = 63.0F;
    public static final float H = 88.0F;

    private static final int BORDER = 0xFF0B0910;
    private static final int BAR = 0xF0151120;
    private static final int PARCHMENT = 0xFFE9E0CA;
    private static final int INK = 0xFF2A2030;
    private static final int INK_FADED = 0xFF6A5E58;
    private static final int GEM = 0xFF2F6FD8;

    /**
     * What a card shows: the spell, its level (0: not learned), whether it is the chosen one, lit (pointed at), usable
     * now, the part of its cooldown left (0: ready), its cooldown, the number its effect line shows, whether the
     * description fits (the big cards), and the time (seconds) for its movement.
     */
    public record Face(Spell spell, int level, boolean chosen, boolean lit, boolean usable, float recharge, int cooldown, float power,
                       boolean detailed, float time) {
    }

    /** Where a card is drawn: card units, y down; {@code layer} a little nearer the viewer each step. */
    public interface Canvas {
        void fill(float x0, float y0, float x1, float y1, int argb, int layer);

        /** {@code text} with its top-left at ({@code x}, {@code y}), {@code scale} card units a font pixel. */
        void text(FormattedCharSequence text, float x, float y, float scale, int argb, int layer);

        /** A light, brightest in the middle (rectangles one in the other where nothing softer can be drawn). */
        default void glow(float cx, float cy, float rx, float ry, int argb, int layer) {
            for (int ring = 3; ring >= 1; ring--) {
                this.fill(cx - rx * ring / 3.0F, cy - ry * ring / 3.0F, cx + rx * ring / 3.0F, cy + ry * ring / 3.0F, (argb >>> 24) / 4 << 24 | argb & 0xFFFFFF, layer);
            }
        }

        /** {@code stack}'s icon, {@code size} units wide, its middle at ({@code cx}, {@code cy}), as bright as {@code bright} (1: fully). */
        void item(ItemStack stack, float cx, float cy, float size, int layer, float bright);
    }

    /** Draws on another canvas with every colour darkened to {@code k} of itself: a card that cannot be cast now. */
    private record Dimmed(Canvas c, float k) implements Canvas {
        @Override
        public void fill(float x0, float y0, float x1, float y1, int argb, int layer) {
            this.c.fill(x0, y0, x1, y1, argb & 0xFF000000 | shade(argb, this.k), layer);
        }

        @Override
        public void text(FormattedCharSequence text, float x, float y, float scale, int argb, int layer) {
            this.c.text(text, x, y, scale, argb & 0xFF000000 | shade(argb, this.k), layer);
        }

        @Override
        public void item(ItemStack stack, float cx, float cy, float size, int layer, float bright) {
            this.c.item(stack, cx, cy, size, layer, bright * this.k);
        }

        @Override
        public void glow(float cx, float cy, float rx, float ry, int argb, int layer) {
            this.c.glow(cx, cy, rx, ry, argb & 0xFF000000 | shade(argb, this.k), layer);
        }
    }

    private SpellCard() {
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    /** Draws {@code face} on {@code canvas}, from (0, 0) to ({@link #W}, {@link #H}). */
    public static void draw(Canvas canvas, Face face) {
        Canvas c = face.usable ? canvas : new Dimmed(canvas, 0.5F);
        Spell spell = face.spell;
        SpellGroup group = spell.group;
        float t = face.time;
        int frame = group.frame;
        // the chosen card glows, softly pulsing
        if (face.chosen || face.lit) {
            float pulse = 0.55F + 0.45F * Mth.sin(t * 4.0F);
            int glow = face.lit ? 0xFFFFFF : spell.color;
            c.fill(-1.6F, -1.6F, W + 1.6F, H + 1.6F, alpha(glow, 0x60 * pulse), 0);
        }
        // the border, its corners cut, and the frame
        c.fill(1.0F, 0.0F, W - 1.0F, H, BORDER, 1);
        c.fill(0.0F, 1.0F, W, H - 1.0F, BORDER, 1);
        c.fill(2.0F, 2.0F, W - 2.0F, H - 2.0F, frame, 2);
        c.fill(2.0F, 2.0F, W - 2.0F, 24.0F, 0x30FFFFFF, 3);
        c.fill(2.0F, H - 24.0F, W - 2.0F, H - 2.0F, 0x30000000, 3);
        if (group == SpellGroup.GRIMOIRE_ADVANCED) {
            // a gold rim for the grimoire's advanced spells
            float r = 0.7F;
            int gold = 0xFFE0B050;
            c.fill(2.0F, 2.0F, W - 2.0F, 2.0F + r, gold, 3);
            c.fill(2.0F, H - 2.0F - r, W - 2.0F, H - 2.0F, gold, 3);
            c.fill(2.0F, 2.0F, 2.0F + r, H - 2.0F, gold, 3);
            c.fill(W - 2.0F - r, 2.0F, W - 2.0F, H - 2.0F, gold, 3);
        }

        // the title bar: the name and the cost
        c.fill(4.0F, 4.0F, W - 4.0F, 11.6F, BAR, 4);
        String cost = String.valueOf(spell.manaCost);
        float costScale = 0.38F;
        float gemW = Math.max(6.0F, font().width(cost) * costScale + 2.6F);
        float gemX = W - 4.6F - gemW;
        c.fill(gemX, 4.8F, gemX + gemW, 10.8F, GEM, 5);
        c.fill(gemX + 0.6F, 4.8F, gemX + gemW - 0.6F, 6.0F, 0x50FFFFFF, 6);
        c.text(text(cost), gemX + (gemW - font().width(cost) * costScale) / 2.0F, 6.1F, costScale, 0xFFFFFFFF, 7);
        float nameScale = 0.44F;
        c.text(cut(Component.translatable(spell.nameKey()).getString(), (gemX - 6.6F) / nameScale), 5.8F, 5.9F, nameScale,
                face.lit ? 0xFFFFFFFF : 0xFF000000 | brighten(spell.color), 7);

        // the art
        float ax0 = 5.0F;
        float ay0 = 13.0F;
        float ax1 = W - 5.0F;
        float ay1 = 47.0F;
        c.fill(ax0 - 0.6F, ay0 - 0.6F, ax1 + 0.6F, ay1 + 0.6F, 0xFF000000, 4);
        int strips = 8;
        for (int i = 0; i < strips; i++) {
            float y0 = ay0 + (ay1 - ay0) * i / strips;
            float y1 = ay0 + (ay1 - ay0) * (i + 1) / strips;
            c.fill(ax0, y0, ax1, y1, 0xFF000000 | shade(spell.color, 0.16F + 0.3F * i / (strips - 1)), 5);
        }
        float cx = (ax0 + ax1) / 2.0F;
        float cy = (ay0 + ay1) / 2.0F;
        float breathe = 1.0F + 0.08F * Mth.sin(t * 2.2F);
        c.glow(cx, cy, 17.0F * breathe, 14.0F * breathe, alpha(brighten(spell.color), face.lit ? 0xB0 : 0x70), 6);
        // sparks rising through the art, each on its own path
        for (int i = 0; i < 7; i++) {
            float seed = i * 1.618F + spell.ordinal() * 0.37F;
            float u = (t * (0.18F + 0.05F * (i % 3)) + seed) % 1.0F;
            float sx = ax0 + 3.0F + (ax1 - ax0 - 6.0F) * ((seed * 7.31F) % 1.0F) + Mth.sin(t * 1.7F + seed * 5.0F) * 1.5F;
            float sy = ay1 - 2.0F - (ay1 - ay0 - 4.0F) * u;
            float s = 0.5F + 0.4F * ((seed * 3.7F) % 1.0F);
            int a = Math.round(0xC0 * Mth.sin(u * Mth.PI));
            c.fill(sx - s, sy - s, sx + s, sy + s, alpha(0xFFFFFF, a), 6);
        }
        if (face.lit) {
            // a shine sweeping across
            float band = 7.0F;
            float at = ax0 - band + ((t * 26.0F) % (ax1 - ax0 + 2.0F * band));
            c.fill(Math.max(ax0, at), ay0, Math.min(ax1, at + band), ay1, 0x26FFFFFF, 7);
            c.fill(Math.max(ax0, at + band * 0.35F), ay0, Math.min(ax1, at + band * 0.6F), ay1, 0x20FFFFFF, 7);
        }
        if (face.recharge > 0.0F) {
            // recharging: the art darkened from the top, as much as is left (under the icon, which dims)
            c.fill(ax0, ay0, ax1, ay0 + (ay1 - ay0) * Mth.clamp(face.recharge, 0.0F, 1.0F), 0xA0000000, 7);
        }
        float bob = Mth.sin(t * 1.9F + spell.ordinal()) * 1.3F;
        c.item(new ItemStack(spell.icon), cx, cy + bob, 20.0F * (face.lit ? 1.08F : 1.0F), 8, face.recharge > 0.0F ? 0.45F : 1.0F);

        // the type line: the group and the level
        c.fill(4.0F, 48.6F, W - 4.0F, 55.2F, BAR, 4);
        float typeScale = 0.34F;
        c.text(cut(Component.translatable(group.nameKey()).getString(), 40.0F / typeScale), 5.8F, 50.4F, typeScale, 0xFFE8E0F0, 7);
        float pip = 2.2F;
        for (int l = 0; l < Spell.MAX_LEVEL; l++) {
            float px = W - 6.2F - (Spell.MAX_LEVEL - l) * (pip + 1.0F) + 1.0F;
            int color = l < face.level ? 0xFF000000 | spell.color : 0xFF3A3448;
            c.fill(px - 0.3F, 50.5F, px + pip + 0.3F, 53.3F, 0xFF000000, 5);
            c.fill(px, 50.8F, px + pip, 53.0F, color, 6);
        }

        // the text box
        float bx0 = 5.0F;
        float by0 = 56.6F;
        float bx1 = W - 5.0F;
        float by1 = 81.0F;
        c.fill(bx0 - 0.5F, by0 - 0.5F, bx1 + 0.5F, by1 + 0.5F, 0xFF000000, 4);
        c.fill(bx0, by0, bx1, by1, PARCHMENT, 5);
        c.fill(bx0, by0, bx1, by0 + 1.2F, 0x18000000, 6);
        float effectScale = 0.36F;
        Component effect = Component.translatable(spell.effectKey(), number(face.power));
        float y = by0 + 1.8F;
        float inner = (bx1 - bx0 - 3.0F);
        c.text(cut(effect.getString(), inner / effectScale), bx0 + 1.5F, y, effectScale, INK, 7);
        y += 9.0F * effectScale + 1.2F;
        float rule = bx0 + 1.5F;
        c.fill(rule, y - 0.7F, bx1 - 1.5F, y - 0.4F, 0x40000000, 6);
        if (face.detailed) {
            float descScale = 0.31F;
            List<FormattedCharSequence> lines = font().split(Component.translatable(spell.descKey()), (int) (inner / descScale));
            int room = (int) ((by1 - 0.8F - y) / (9.0F * descScale));
            for (int i = 0; i < Math.min(room, lines.size()); i++) {
                FormattedCharSequence line = lines.get(i);
                if (i == room - 1 && lines.size() > room) {
                    line = cut(plain(line), inner / descScale - font().width("…"), "…");
                }
                c.text(line, bx0 + 1.5F, y, descScale, INK_FADED, 7);
                y += 9.0F * descScale;
            }
        } else {
            float smallScale = 0.32F;
            c.text(cut(Component.translatable("card.otherside.mana", spell.manaCost).getString(), inner / smallScale), bx0 + 1.5F, y, smallScale,
                    0xFF2A4A8A, 7);
            y += 9.0F * smallScale + 0.4F;
            c.text(cut(Component.translatable("card.otherside.cooldown", seconds(face.cooldown)).getString(), inner / smallScale), bx0 + 1.5F, y,
                    smallScale, INK_FADED, 7);
        }

        // the foot: level and cooldown on the frame
        float footScale = 0.3F;
        int foot = 0xFFF2ECE0;
        c.text(text(face.level > 0 ? Component.translatable("card.otherside.level", face.level, Spell.MAX_LEVEL).getString()
                : Component.translatable("card.otherside.unknown").getString()), 5.6F, 82.6F, footScale, foot, 7);
        String recharge = Component.translatable("card.otherside.cooldown_short", seconds(face.cooldown)).getString();
        c.text(text(recharge), W - 5.6F - font().width(recharge) * footScale, 82.6F, footScale, foot, 7);
    }

    /** The card's back, seen while it turns over: a night of its own with a star turning in the middle. */
    public static void drawBack(GuiGraphics g, int color, float t) {
        Canvas c = new Gui(g);
        c.fill(1.0F, 0.0F, W - 1.0F, H, BORDER, 1);
        c.fill(0.0F, 1.0F, W, H - 1.0F, BORDER, 1);
        c.fill(2.0F, 2.0F, W - 2.0F, H - 2.0F, 0xFFC9A24A, 2);
        c.fill(2.8F, 2.8F, W - 2.8F, H - 2.8F, 0xFF1C1436, 3);
        c.fill(5.0F, 5.0F, W - 5.0F, H - 5.0F, 0xFF2A1E52, 4);
        c.glow(W / 2.0F, H / 2.0F, 27.0F, 36.0F, alpha(brighten(color), 0x90), 5);
        g.pose().pushPose();
        g.pose().translate(W / 2.0F, H / 2.0F, 3.0F);
        Motion.ring(g, 0.0F, 0.0F, 17.0F, 0.9F, 0xFFC9A24A);
        Motion.ring(g, 0.0F, 0.0F, 12.0F, 0.6F, 0xA0F2D88A);
        for (int i = 0; i < 8; i++) {
            float a = t * 0.8F + i * Mth.TWO_PI / 8.0F;
            float far = i % 2 == 0 ? 16.0F : 9.0F;
            Motion.line(g, 0.0F, 0.0F, Mth.cos(a) * far, Mth.sin(a) * far, 1.6F, 0xFFFFF2C0, 0x40C9A24A);
        }
        g.pose().popPose();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private static FormattedCharSequence text(String s) {
        return Component.literal(s).getVisualOrderText();
    }

    /** {@code s} cut to {@code width} font pixels, ending in "…" when cut. */
    private static FormattedCharSequence cut(String s, float width) {
        if (font().width(s) <= width) {
            return text(s);
        }
        return cut(s, width - font().width("…"), "…");
    }

    private static FormattedCharSequence cut(String s, float width, String end) {
        return text(font().plainSubstrByWidth(s, Math.max(0, (int) width)) + end);
    }

    private static String plain(FormattedCharSequence line) {
        StringBuilder out = new StringBuilder();
        line.accept((index, style, cp) -> {
            out.appendCodePoint(cp);
            return true;
        });
        return out.toString();
    }

    static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    static String seconds(int ticks) {
        return number(Math.round(ticks / 2.0F) / 10.0F);
    }

    private static int alpha(int rgb, float a) {
        return Mth.clamp(Math.round(a), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** {@code rgb} darkened to {@code k} of itself. */
    private static int shade(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 255) * k);
        int g = Math.round((rgb >> 8 & 255) * k);
        int b = Math.round((rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }

    /** A colour halfway to white. */
    static int brighten(int rgb) {
        int r = (rgb >> 16 & 255) + 255 >> 1;
        int g = (rgb >> 8 & 255) + 255 >> 1;
        int b = (rgb & 255) + 255 >> 1;
        return r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------------
    // The canvases
    // ---------------------------------------------------------------------

    /**
     * The screen's: the pose's origin is the card's top-left corner and one card unit is {@code scale} pixels (set by
     * the caller). Everything is drawn at once, in order (layers a step nearer each).
     */
    public static final class Gui implements Canvas {
        private final GuiGraphics g;

        public Gui(GuiGraphics g) {
            this.g = g;
        }

        @Override
        public void fill(float x0, float y0, float x1, float y1, int argb, int layer) {
            if (x1 <= x0 || y1 <= y0) {
                return;
            }
            Matrix4f m = this.g.pose().last().pose();
            float z = layer * 0.5F;
            VertexConsumer buffer = this.g.bufferSource().getBuffer(RenderType.gui());
            buffer.addVertex(m, x0, y0, z).setColor(argb);
            buffer.addVertex(m, x0, y1, z).setColor(argb);
            buffer.addVertex(m, x1, y1, z).setColor(argb);
            buffer.addVertex(m, x1, y0, z).setColor(argb);
            this.g.flush();
        }

        @Override
        public void text(FormattedCharSequence text, float x, float y, float scale, int argb, int layer) {
            PoseStack pose = this.g.pose();
            pose.pushPose();
            pose.translate(x, y, layer * 0.5F);
            pose.scale(scale, scale, 1.0F);
            this.g.drawString(font(), text, 0, 0, argb, false);
            pose.popPose();
        }

        @Override
        public void item(ItemStack stack, float cx, float cy, float size, int layer, float bright) {
            PoseStack pose = this.g.pose();
            pose.pushPose();
            // flattened: a 3D model (the shield) would stick out through the card's layers otherwise
            float flat = 0.05F;
            pose.translate(cx - size / 2.0F, cy - size / 2.0F, layer * 0.5F - 150.0F * flat);
            pose.scale(size / 16.0F, size / 16.0F, flat);
            float[] was = com.mojang.blaze3d.systems.RenderSystem.getShaderColor().clone(); // (the menu may be fading)
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(was[0] * bright, was[1] * bright, was[2] * bright, was[3]);
            this.g.renderItem(stack, 0, 0);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(was[0], was[1], was[2], was[3]);
            pose.popPose();
        }

        @Override
        public void glow(float cx, float cy, float rx, float ry, int argb, int layer) {
            this.g.pose().pushPose();
            this.g.pose().translate(0.0F, 0.0F, layer * 0.5F);
            Motion.glow(this.g, cx, cy, rx, ry, argb);
            this.g.pose().popPose();
        }
    }

    /**
     * The world's: the pose's origin is the card's top-left corner, y down, one card unit a block fraction (set by the
     * caller), nearer the viewer toward -z. Flat rectangles are seen from both sides.
     */
    public static final class World implements Canvas {
        /** Depth between two layers (card units). */
        public static final float LAYER = 0.12F;
        private final PoseStack pose;
        private final MultiBufferSource buffers;

        public World(PoseStack pose, MultiBufferSource buffers) {
            this.pose = pose;
            this.buffers = buffers;
        }

        @Override
        public void fill(float x0, float y0, float x1, float y1, int argb, int layer) {
            if (x1 <= x0 || y1 <= y0) {
                return;
            }
            // fetched anew each time: an item or text drawn since ends the batch
            VertexConsumer buffer = this.buffers.getBuffer(RenderType.textBackground());
            Matrix4f m = this.pose.last().pose();
            float z = -layer * LAYER;
            int light = LightTexture.FULL_BRIGHT;
            buffer.addVertex(m, x0, y0, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x0, y1, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x1, y1, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x1, y0, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x1, y0, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x1, y1, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x0, y1, z).setColor(argb).setLight(light);
            buffer.addVertex(m, x0, y0, z).setColor(argb).setLight(light);
        }

        @Override
        public void text(FormattedCharSequence text, float x, float y, float scale, int argb, int layer) {
            this.pose.pushPose();
            this.pose.translate(x, y, -layer * LAYER);
            this.pose.scale(scale, scale, scale);
            int color = Math.max(0x10, argb >>> 24) << 24 | argb & 0xFFFFFF;
            font().drawInBatch(text, 0.0F, 0.0F, color, false, this.pose.last().pose(), this.buffers, Font.DisplayMode.NORMAL, 0,
                    LightTexture.FULL_BRIGHT);
            this.pose.popPose();
        }

        @Override
        public void item(ItemStack stack, float cx, float cy, float size, int layer, float bright) {
            Minecraft mc = Minecraft.getInstance();
            this.pose.pushPose();
            this.pose.translate(cx, cy, -layer * LAYER);
            this.pose.scale(size, -size, 0.001F);
            this.pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            // dimmed by its light: it is drawn after everything else, so nothing laid over it would show
            int light = Mth.clamp(Math.round(15.0F * bright), 0, 15);
            mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.GUI, LightTexture.pack(light, light), OverlayTexture.NO_OVERLAY, this.pose,
                    this.buffers, mc.level, 0);
            this.pose.popPose();
        }
    }
}
