package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.gui.Motion;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * 1.106.0: the sheet on the hollow earth: four pages, two to an opening, written in the script of the world below (font
 * {@code otherside:depths}). While shift is held the words turn to plain letters, line after line, each where it stood. Pictures and texts:
 * {@code tools/curios_1106_assets.py}.
 */
public class HollowEarthScreen extends Screen {

    private static final Style SCRIPT = Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "depths"));
    private static final int W = 176;
    private static final int H = 232;
    private static final int INK = 0x34242A;
    private static final int RED = 0x8E2F38;
    private static final int OPENINGS = 2;

    private int opening;
    /** The opening turned to (or the same), how far, and which way. */
    private int next;
    private float turned = 1.0F;
    private float in;
    private float plain;
    /** (The demo.) Shown deciphered. */
    public boolean deciphered;

    public HollowEarthScreen() {
        super(Component.translatable("item.otherside.hollow_earth_sheet"));
    }

    private static ResourceLocation art(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/hollow_earth/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void turn(int by) {
        int to = Mth.clamp(this.opening + by, 0, OPENINGS - 1);
        if (to != this.opening && this.turned >= 1.0F) {
            this.next = to;
            this.turned = 0.0F;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, by > 0 ? 0.95F : 0.82F, 1.0F));
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        this.turn(x >= this.width / 2.0D ? 1 : -1);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        this.turn(dy < 0.0D ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(key, scan)) {
            this.onClose();
            return true;
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT || key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT) {
            this.turn(key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, this.width, this.height, 0xB0100810, 0xD01C0A12);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        float dt = Math.min(0.1F, Motion.dt());
        this.in = Math.min(1.0F, this.in + dt * 2.6F);
        this.plain = Mth.clamp(this.plain + (this.deciphered || hasShiftDown() ? dt * 1.1F : -dt * 2.2F), 0.0F, 1.0F);
        if (this.turned < 1.0F) {
            this.turned = Math.min(1.0F, this.turned + dt * 2.1F);
            if (this.turned >= 1.0F) {
                this.opening = this.next;
            }
        }
        float scale = Math.min(1.0F, Math.min((this.height - 22) / (float) H, (this.width - 16) / (2.0F * W)));
        float up = Motion.back(this.in);
        g.pose().pushPose();
        g.pose().translate(this.width / 2.0F, (this.height - 14) / 2.0F + (1.0F - up) * 70.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees((1.0F - up) * -5.0F));
        if (this.turned >= 1.0F) {
            this.leaf(g, this.opening * 2, 1.0F);
            this.leaf(g, this.opening * 2 + 1, 1.0F);
        } else {
            boolean on = this.next > this.opening;
            int low = Math.min(this.opening, this.next), high = Math.max(this.opening, this.next);
            float t = Motion.smooth(on ? this.turned : 1.0F - this.turned);
            this.leaf(g, low * 2, 1.0F);
            this.leaf(g, high * 2 + 1, 1.0F);
            float wide = Mth.cos(t * Mth.PI);
            g.pose().translate(0.0F, -6.0F * Mth.sin(t * Mth.PI), 40.0F);
            this.leaf(g, wide > 0.0F ? low * 2 + 1 : high * 2, Math.max(0.02F, Math.abs(wide)));
        }
        g.pose().popPose();
        if (this.in >= 1.0F) {
            g.drawCenteredString(this.font, Component.translatable("screen.otherside.hollow_earth.hint").append("  ·  ").append(Component.translatable("screen.otherside.hollow_earth.turn")), this.width / 2,
                    this.height - 11, 0xB59A9E);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ pages

    /** Page {@code n} (the even ones left of the fold), {@code wide} of its width seen: less while it turns. */
    private void leaf(GuiGraphics g, int n, float wide) {
        boolean left = n % 2 == 0;
        g.pose().pushPose();
        g.pose().scale(wide, 1.0F, 1.0F);
        int shade = Math.round(255 * (0.72F + 0.28F * wide));
        int tint = 0xFF000000 | shade << 16 | shade << 8 | shade;
        float y0 = -H / 2.0F;
        quad(g, art("leaf"), left ? -W : W, y0, 0.0F, y0 + H, tint);
        int x = left ? -W + 17 : 13;
        int w = W - 30;
        float y = y0 + 15;
        switch (n) {
            case 0 -> {
                y = this.title(g, "title1", x, y, w);
                y = this.text(g, "text1", x, y, w, y0);
            }
            case 1 -> {
                float cx = x + w / 2.0F;
                this.label(g, "north", cx, y - 2, y0);
                this.picture(g, "section", cx - 72, y + 14, 144, 144);
                this.label(g, "sun", cx, y + 113, y0);
                this.label(g, "south", cx, y + 161, y0);
                this.label(g, "fig1", cx, y + 183, y0);
            }
            case 2 -> {
                y = this.title(g, "title2", x, y, w);
                this.picture(g, "pole", x + w / 2.0F - 58, y, 116, 54);
                this.text(g, "text2", x, y + 59, w, y0);
            }
            default -> {
                this.picture(g, "rift", x + w / 2.0F - 70, y - 2, 140, 110);
                y = this.title(g, "title3", x, y + 111, w);
                this.text(g, "text3", x, y, w, y0);
            }
        }
        g.pose().popPose();
    }

    private void picture(GuiGraphics g, String name, float x, float y, float w, float h) {
        quad(g, art(name), x, y, x + w, y + h, 0xE6FFFFFF);
    }

    private static void quad(GuiGraphics g, ResourceLocation texture, float x0, float y0, float x1, float y1, int argb) {
        g.flush();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x0, y0, 0.0F).setUv(0.0F, 0.0F).setColor(argb);
        b.addVertex(m, x0, y1, 0.0F).setUv(0.0F, 1.0F).setColor(argb);
        b.addVertex(m, x1, y1, 0.0F).setUv(1.0F, 1.0F).setColor(argb);
        b.addVertex(m, x1, y0, 0.0F).setUv(1.0F, 0.0F).setColor(argb);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    // ------------------------------------------------------------------------------------------------------------------ words

    private float title(GuiGraphics g, String key, float x, float y, int w) {
        String s = I18n.get("hollow_earth.otherside." + key);
        float size = Math.min(1.25F, w / Math.max(1.0F, this.width(s)));
        float wide = this.width(s) * size;
        this.word(g, s, x + (w - wide) / 2.0F, y, size, RED, this.known(y + H / 2.0F));
        Motion.line(g, x + 8, y + 17.5F, x + w - 8, y + 17.5F, 0.7F, 0x90000000 | INK, 0x90000000 | INK);
        return y + 23.0F;
    }

    private void label(GuiGraphics g, String key, float cx, float y, float top) {
        String s = I18n.get("hollow_earth.otherside." + key);
        float size = Math.min(0.8F, (W - 34) / Math.max(1.0F, this.width(s)));
        this.word(g, s, cx - this.width(s) * size / 2.0F, y, size, key.startsWith("fig") ? RED : INK, this.known(y - top));
    }

    /** Paragraphs (parted by {@code |}), each word where the script puts it, so that nothing moves when it is deciphered. */
    private float text(GuiGraphics g, String key, float x, float y, int w, float top) {
        float size = 0.8F;
        while (size > 0.5F && y + this.tall(key, w, size) > top + H - 15) {
            size -= 0.02F; // (the script is wide: it is written as small as the page asks for)
        }
        float space = 5.75F * size;
        for (String paragraph : I18n.get("hollow_earth.otherside." + key).split("\\|")) {
            float at = 7.0F;
            for (String one : paragraph.trim().split(" ")) {
                float wide = this.width(one) * size;
                if (at + wide > w && at > 0.0F) {
                    at = 0.0F;
                    y += 14.5F * size;
                }
                this.word(g, one, x + at, y, size, INK, this.known(y - top + at * 0.08F));
                at += wide + space;
            }
            y += 18.0F * size;
        }
        return y;
    }

    /** How far down a text goes at {@code size}. */
    private float tall(String key, int w, float size) {
        float y = 0.0F;
        for (String paragraph : I18n.get("hollow_earth.otherside." + key).split("\\|")) {
            float at = 7.0F;
            for (String one : paragraph.trim().split(" ")) {
                float wide = this.width(one) * size;
                if (at + wide > w && at > 0.0F) {
                    at = 0.0F;
                    y += 14.5F * size;
                }
                at += wide + 5.75F * size;
            }
            y += 18.0F * size;
        }
        return y - 6.0F * size;
    }

    private float width(String s) {
        return this.font.width(Component.literal(s).withStyle(SCRIPT));
    }

    /** How far what stands {@code down} the page is deciphered: it runs down from the top. */
    private float known(float down) {
        return Mth.clamp(this.plain * 1.6F - down / H * 1.2F + 0.1F, 0.0F, 1.0F) * (this.plain > 0.0F ? 1.0F : 0.0F);
    }

    private void word(GuiGraphics g, String s, float x, float y, float size, int rgb, float known) {
        float wide = this.width(s);
        float script = Mth.clamp(1.0F - known * 2.0F, 0.0F, 1.0F);
        float letters = Mth.clamp(known * 2.0F - 1.0F, 0.0F, 1.0F);
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(size, size, 1.0F);
        if (script > 0.05F) {
            g.drawString(this.font, Component.literal(s).withStyle(SCRIPT), 0, 0, Motion.alpha(script * 0.94F, rgb), false);
        }
        if (letters > 0.05F) {
            float has = this.font.width(s);
            float fit = Math.min(1.25F, wide / Math.max(1.0F, has));
            g.pose().translate((wide - has * fit) / 2.0F, 2.0F + (1.0F - fit) * 4.0F, 0.0F);
            g.pose().scale(fit, fit, 1.0F);
            g.drawString(this.font, s, 0, 0, Motion.alpha(letters, rgb), false);
        }
        g.pose().popPose();
    }
}
