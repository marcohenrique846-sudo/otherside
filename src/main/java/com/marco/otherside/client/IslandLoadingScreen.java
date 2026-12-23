package com.marco.otherside.client;

import com.marco.otherside.world.StarAtlas.Place;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import org.joml.Matrix4f;

import java.util.function.BooleanSupplier;

/**
 * 1.76.0: the loading screen of an island of the Star Atlas, in place of the game's "Loading terrain": under a sky of its own
 * (the castle's violet void with motes rising, the sanctuary's golden dawn with drifting clouds, the fountain island's night
 * with an aurora) the island's little model turns inside a ring of light with a star running round it; its name, a gold line,
 * its tagline, a bar of light and a tip about the place. It stays at least {@link #LEAST} milliseconds (so it can be seen),
 * then darkens away; the world comes out of that dark ({@link #renderAfter}).
 */
public class IslandLoadingScreen extends ReceivingLevelScreen {

    /** The least it stays up, the fade at each end, and the most it waits for the world (milliseconds). */
    public static final long LEAST = 2600L;
    private static final long FADE = 350L;
    private static final long MOST = 30000L;
    /** The fade out of the dark once it has closed (milliseconds). */
    private static final long AFTER = 600L;
    private static final int TIPS = 3;

    private static long closedAt;

    private final Place place;
    private final BooleanSupplier received;
    private final long since = System.currentTimeMillis();
    private final int tip;
    private long leaving = -1L;

    public IslandLoadingScreen(Place place, BooleanSupplier received, Reason reason) {
        super(received, reason);
        this.place = place;
        this.received = received;
        this.tip = (int) Math.floorMod(this.since / 7L, (long) TIPS);
    }

    public static void register(RegisterDimensionTransitionScreenEvent event) {
        for (Place place : Place.values()) {
            if (com.marco.otherside.world.IslandTravel.isIsland(place)) {
                event.registerIncomingEffect(place.dimension, (received, reason) -> new IslandLoadingScreen(place, received, reason));
            }
        }
    }

    public Place place() {
        return this.place;
    }

    @Override
    protected void init() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F, 0.7F));
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        if (this.leaving < 0L) {
            if (now - this.since >= LEAST && this.received.getAsBoolean() || now - this.since >= MOST) {
                this.leaving = now;
            }
        } else if (now - this.leaving >= FADE) {
            closedAt = now;
            this.onClose();
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------------------------------------------------------

    private static float smooth(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    private static float seed(int i, int salt) {
        return Mth.frac(Mth.sin(i * 12.9898F + salt * 78.233F) * 43758.547F);
    }

    private int[] sky() {
        return switch (this.place) {
            case VOID_CASTLE -> new int[]{0xFF05020E, 0xFF261248};
            case SKY_SANCTUARY -> new int[]{0xFF14102A, 0xFF7A5424};
            case COLOSSUS_ISLE -> new int[]{0xFF1A2022, 0xFF6E7A78};
            case CRYSTAL_GARDEN -> new int[]{0xFF1E1040, 0xFFB0608C};
            case STAR_OBSERVATORY -> new int[]{0xFF03051A, 0xFF1C2C62};
            default -> new int[]{0xFF020A16, 0xFF0C3440};
        };
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int[] sky = sky();
        g.fillGradient(0, 0, this.width, this.height, sky[0], sky[1]);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // (not super: the game's own text is not wanted)
        this.renderBackground(g, mouseX, mouseY, partial);
        g.flush();
        long now = System.currentTimeMillis();
        float t = (now - this.since) / 1000.0F;
        float in = smooth((now - this.since) / (float) FADE);
        Matrix4f m = g.pose().last().pose();
        int w = this.width;
        int h = this.height;
        float cx = w / 2.0F;
        float cy = h * 0.33F;
        int color = this.place.color;

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        // light adds up: the sky's life, the stars, the glow behind the island
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 110; i++) {
            float x = seed(i, 1) * w;
            float y = seed(i, 2) * h;
            float twinkle = 0.45F + 0.55F * Mth.sin(t * (1.0F + seed(i, 3) * 3.0F) + i);
            float r = 0.6F + seed(i, 4) * 0.9F;
            glow(buf, m, x, y, r * 2.2F, r * 2.2F, 0xFFFFFF, 0.5F * twinkle);
        }
        switch (this.place) {
            case VOID_CASTLE -> {
                // motes of violet light rising out of the void
                for (int i = 0; i < 60; i++) {
                    float rise = Mth.frac(seed(i, 5) + t * (0.04F + seed(i, 6) * 0.08F));
                    float x = seed(i, 7) * w + Mth.sin(t * 0.8F + i) * 6.0F;
                    float y = h * (1.05F - rise * 1.1F);
                    float s = 2.0F + seed(i, 8) * 5.0F;
                    glow(buf, m, x, y, s, s, 0xA070FF, 0.55F * Mth.sin(rise * Mth.PI));
                }
            }
            case SKY_SANCTUARY -> {
                // rays of dawn fanning from behind the island, and clouds of light drifting
                for (int i = 0; i < 14; i++) {
                    float a = i * Mth.TWO_PI / 14.0F + t * 0.07F;
                    float far = Math.max(w, h);
                    float half = 0.05F + 0.03F * Mth.sin(t * 0.7F + i);
                    int core = argb(0.12F, 0xFFD890);
                    int edge = argb(0.0F, 0xFFD890);
                    buf.addVertex(m, cx, cy, 0.0F).setColor(core);
                    buf.addVertex(m, cx + Mth.cos(a - half) * far, cy + Mth.sin(a - half) * far, 0.0F).setColor(edge);
                    buf.addVertex(m, cx + Mth.cos(a + half) * far, cy + Mth.sin(a + half) * far, 0.0F).setColor(edge);
                }
                for (int i = 0; i < 18; i++) {
                    float x = Mth.frac(seed(i, 9) + t * (0.008F + seed(i, 10) * 0.012F)) * (w + 240.0F) - 120.0F;
                    float y = h * (0.45F + seed(i, 11) * 0.55F);
                    glow(buf, m, x, y, 60.0F + seed(i, 12) * 70.0F, 12.0F + seed(i, 13) * 14.0F, 0xFFE8C0, 0.1F);
                }
            }
            case COLOSSUS_ISLE -> {
                // banks of mist crossing, low and slow, and birds circling high up
                for (int i = 0; i < 34; i++) {
                    float x = Mth.frac(seed(i, 9) + t * (0.01F + seed(i, 10) * 0.02F)) * (w + 320.0F) - 160.0F;
                    float y = h * (0.3F + seed(i, 11) * 0.72F);
                    glow(buf, m, x, y, 70.0F + seed(i, 12) * 90.0F, 10.0F + seed(i, 13) * 18.0F, 0xC8D2D0, 0.09F);
                }
                for (int i = 0; i < 9; i++) {
                    float a = t * (0.25F + seed(i, 14) * 0.2F) + i * 2.1F;
                    float x = cx + Mth.cos(a) * h * (0.35F + seed(i, 15) * 0.3F);
                    float y = h * 0.17F + Mth.sin(a) * h * 0.06F + seed(i, 16) * h * 0.1F;
                    float flap = 0.6F + 0.4F * Mth.sin(t * 7.0F + i);
                    glow(buf, m, x - 2.5F, y - flap, 3.0F, 0.9F, 0xE8ECEA, 0.7F);
                    glow(buf, m, x + 2.5F, y - flap, 3.0F, 0.9F, 0xE8ECEA, 0.7F);
                }
            }
            case CRYSTAL_GARDEN -> {
                // shafts of coloured light leaning across, and motes and petals adrift
                for (int i = 0; i < 16; i++) {
                    float x = (seed(i, 5) * 1.3F - 0.15F) * w + Mth.sin(t * 0.3F + i) * 14.0F;
                    float half = 8.0F + seed(i, 6) * 26.0F;
                    float lean = h * 0.35F;
                    int c = i % 3 == 0 ? 0x8FE4FF : i % 3 == 1 ? 0xFFA6E4 : 0xB58CFF;
                    float a = 0.10F + 0.06F * Mth.sin(t * 0.8F + i * 1.9F);
                    vertex(buf, m, x - half, h, a, c);
                    vertex(buf, m, x + half, h, a, c);
                    vertex(buf, m, x + half + lean, 0.0F, 0.0F, c);
                    vertex(buf, m, x - half, h, a, c);
                    vertex(buf, m, x + half + lean, 0.0F, 0.0F, c);
                    vertex(buf, m, x - half + lean, 0.0F, 0.0F, c);
                }
                for (int i = 0; i < 50; i++) {
                    float fall = Mth.frac(seed(i, 7) + t * (0.03F + seed(i, 8) * 0.05F));
                    float x = seed(i, 9) * w + Mth.sin(t * 0.9F + i) * 18.0F;
                    glow(buf, m, x, h * (fall * 1.1F - 0.05F), 3.0F, 2.0F, i % 2 == 0 ? 0xFFC4EA : 0xC8F2FF, 0.7F * Mth.sin(fall * Mth.PI));
                }
            }
            case STAR_OBSERVATORY -> {
                // the sky's wheel: arcs of starlight round the pole, over the island, and a falling star now and then
                for (int i = 0; i < 46; i++) {
                    float r = h * (0.18F + seed(i, 5) * 1.1F);
                    float a0 = seed(i, 6) * Mth.TWO_PI + t * 0.06F;
                    float sweep = 0.35F + seed(i, 7) * 0.5F;
                    int c = i % 4 == 0 ? 0xFFE0A8 : 0xBCD8FF;
                    for (int k = 0; k < 14; k++) {
                        float a = a0 + sweep * k / 14.0F;
                        glow(buf, m, cx + Mth.cos(a) * r, h * 0.05F + Mth.sin(a) * r, 2.2F, 1.6F, c, 0.30F * k / 14.0F);
                    }
                }
                for (int i = 0; i < 3; i++) {
                    float k = Mth.frac(t * 0.14F + i * 0.37F) * 3.0F;
                    if (k < 1.0F) {
                        for (int n = 0; n < 16; n++) {
                            float at = k - n * 0.012F;
                            glow(buf, m, w * (0.15F + 0.3F * i + at * 0.35F), h * (0.05F + at * 0.4F), 3.5F, 2.0F, 0xF4FAFF, 0.8F * (1.0F - n / 16.0F) * (1.0F - k));
                        }
                    }
                }
            }
            default -> {
                // the aurora: curtains of green and violet waving high up
                for (int band = 0; band < 3; band++) {
                    int c = band == 1 ? 0x8A60FF : 0x40F0B0;
                    int steps = 48;
                    for (int i = 0; i < steps; i++) {
                        float x0 = w * i / (float) steps;
                        float x1 = w * (i + 1) / (float) steps;
                        float y0 = auroraY(h, band, i / (float) steps, t);
                        float y1 = auroraY(h, band, (i + 1) / (float) steps, t);
                        float a0 = 0.13F + 0.09F * Mth.sin(i * 0.55F + t * 1.3F + band);
                        float a1 = 0.13F + 0.09F * Mth.sin((i + 1) * 0.55F + t * 1.3F + band);
                        float tall = h * (0.14F + 0.03F * band);
                        vertex(buf, m, x0, y0, a0, c);
                        vertex(buf, m, x1, y1, a1, c);
                        vertex(buf, m, x1, y1 - tall, 0.0F, c);
                        vertex(buf, m, x0, y0, a0, c);
                        vertex(buf, m, x1, y1 - tall, 0.0F, c);
                        vertex(buf, m, x0, y0 - tall, 0.0F, c);
                        vertex(buf, m, x0, y0, a0, c);
                        vertex(buf, m, x0, y0 + 8.0F, 0.0F, c);
                        vertex(buf, m, x1, y1 + 8.0F, 0.0F, c);
                        vertex(buf, m, x0, y0, a0, c);
                        vertex(buf, m, x1, y1 + 8.0F, 0.0F, c);
                        vertex(buf, m, x1, y1, a1, c);
                    }
                }
            }
        }
        float breathe = 1.0F + 0.06F * Mth.sin(t * 2.0F);
        glow(buf, m, cx, cy, h * 0.42F * breathe, h * 0.34F * breathe, color, 0.34F * in);
        // the ring behind the island, then the island, then the ring before it
        float ringX = h * 0.31F;
        float ringY = h * 0.085F;
        ring(buf, m, cx, cy + h * 0.03F, ringX, ringY, color, 0.5F * in, t, false);
        draw(buf);

        RenderSystem.defaultBlendFunc();
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float dist = 400.0F;
        float rise = (1.0F - smooth(t / 0.9F)) * h * 0.08F;
        float bob = Mth.sin(t * 1.6F) * h * 0.008F;
        float size = 62.0F * (0.75F + 0.25F * smooth(t / 0.9F));
        AtlasIslands.draw(buf, m, (x, y, z) -> {
            float[] p = AtlasView.project(x, y, z, 0.0F, 24.0F, dist, w, h);
            if (p != null) {
                p[0] += cx - w / 2.0F;
                p[1] += cy - h / 2.0F + rise + bob;
            }
            return p;
        }, this.place, 0.0F, 0.0F, 0.0F, size, t * 0.55F, 1.0F, in);
        draw(buf);

        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        ring(buf, m, cx, cy + h * 0.03F, ringX, ringY, color, 0.75F * in, t, true);
        // the bar of light: how far along (it holds at nine tenths until the world has come)
        float timed = Mth.clamp((now - this.since) / (float) LEAST, 0.0F, 1.0F);
        float filled = this.leaving >= 0L ? 1.0F : smooth(timed) * (this.received.getAsBoolean() ? 1.0F : 0.9F);
        float barW = Math.min(220.0F, w * 0.55F);
        float barX = cx - barW / 2.0F;
        float barY = h * 0.83F;
        float end = barX + barW * filled;
        glow(buf, m, end, barY + 1.5F, 14.0F, 7.0F, color, 0.9F * in);
        glow(buf, m, end, barY + 1.5F, 5.0F, 3.0F, 0xFFFFFF, in);
        draw(buf);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();

        int alpha = (int) (255.0F * in);
        if (alpha > 8) {
            g.fill((int) barX - 1, (int) barY - 1, (int) (barX + barW) + 1, (int) barY + 4, (alpha / 2) << 24);
            g.fill((int) barX, (int) barY, (int) end, (int) barY + 3, alpha << 24 | color);
            g.fill((int) barX, (int) barY, (int) end, (int) barY + 1, (alpha * 2 / 3) << 24 | 0xFFFFFF);
            // the island's name, its letters closing in, over a gold line
            String name = Component.translatable("atlas.otherside.place." + this.place.id()).getString();
            float spread = Mth.lerp(smooth(t / 1.1F), 6.0F, 1.0F);
            float total = 0.0F;
            for (int i = 0; i < name.length(); i++) {
                total += this.font.width(String.valueOf(name.charAt(i))) + (i < name.length() - 1 ? spread : 0.0F);
            }
            float scale = Math.min(2.4F, (w - 20.0F) / Math.max(1.0F, total));
            g.pose().pushPose();
            g.pose().translate(cx, h * 0.58F, 0.0F);
            g.pose().scale(scale, scale, 1.0F);
            float x = -total / 2.0F;
            for (int i = 0; i < name.length(); i++) {
                String c = String.valueOf(name.charAt(i));
                g.drawString(this.font, c, (int) x, -4, alpha << 24 | 0xFFF4D8, true);
                x += this.font.width(c) + spread;
            }
            g.pose().popPose();
            int half = (int) (Math.min(w * 0.3F, 130.0F) * smooth((t - 0.2F) / 0.8F));
            int ly = (int) (h * 0.58F) + 15;
            g.fill((int) cx - half, ly, (int) cx + half, ly + 1, alpha << 24 | 0xE8B83A);
            g.fill((int) cx - 2, ly - 1, (int) cx + 2, ly + 2, alpha << 24 | 0xFFE08A);
            g.drawCenteredString(this.font, Component.translatable("intro.otherside." + this.place.id()), (int) cx, ly + 6,
                    alpha << 24 | 0xCFE6FF);
            String dots = ".".repeat(1 + (int) (t * 2.5F) % 3);
            g.drawString(this.font, Component.translatable("loading.otherside.island").getString() + dots,
                    (int) cx - this.font.width(Component.translatable("loading.otherside.island").getString() + "...") / 2, (int) barY - 12,
                    (alpha * 3 / 4) << 24 | 0xE0E0F0);
            g.drawWordWrap(this.font, Component.translatable("loading.otherside.tip." + this.place.id() + "." + this.tip),
                    (int) cx - Math.min(w - 40, 300) / 2, (int) barY + 10, Math.min(w - 40, 300), (alpha * 2 / 3) << 24 | 0xB8C0D8);
        }
        // darkening away
        if (this.leaving >= 0L) {
            int a = (int) (255.0F * smooth((now - this.leaving) / (float) FADE));
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 400.0F);
            g.fill(0, 0, w, h, a << 24 | 0x04030A);
            g.pose().popPose();
        } else if (in < 1.0F) {
            g.fill(0, 0, w, h, (int) (255.0F * (1.0F - in)) << 24 | 0x04030A);
        }
        RenderSystem.disableBlend();
    }

    private static float auroraY(int h, int band, float k, float t) {
        return h * (0.17F + 0.09F * band) + Mth.sin(k * 7.0F + t * 0.7F + band * 2.1F) * h * 0.045F
                + Mth.sin(k * 17.0F - t * 1.1F + band) * h * 0.015F;
    }

    private static int argb(float alpha, int rgb) {
        return (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 0xFFFFFF;
    }

    private static void vertex(BufferBuilder buf, Matrix4f m, float x, float y, float alpha, int rgb) {
        buf.addVertex(m, x, y, 0.0F).setColor(argb(alpha, rgb));
    }

    /** A soft light: bright in its middle, gone at its rim. */
    private static void glow(BufferBuilder buf, Matrix4f m, float x, float y, float rx, float ry, int rgb, float alpha) {
        int sides = rx > 30.0F ? 32 : 10;
        for (int i = 0; i < sides; i++) {
            float a = Mth.TWO_PI * i / sides;
            float b = Mth.TWO_PI * (i + 1) / sides;
            vertex(buf, m, x, y, alpha, rgb);
            vertex(buf, m, x + Mth.cos(a) * rx, y + Mth.sin(a) * ry, 0.0F, rgb);
            vertex(buf, m, x + Mth.cos(b) * rx, y + Mth.sin(b) * ry, 0.0F, rgb);
        }
    }

    /** One half (behind: the upper one, or before: the lower) of the ring round the island, and the star running on it. */
    private static void ring(BufferBuilder buf, Matrix4f m, float cx, float cy, float rx, float ry, int rgb, float alpha, float t,
                             boolean front) {
        int steps = 64;
        float star = t * 2.2F;
        for (int i = 0; i < steps; i++) {
            float a = Mth.TWO_PI * i / steps;
            float b = Mth.TWO_PI * (i + 1) / steps;
            if (Mth.sin(a + Mth.PI / steps) > 0.0F != front) {
                continue;
            }
            // brightest just behind the star
            float behind = Mth.positiveModulo(star - a, Mth.TWO_PI) / Mth.TWO_PI;
            float al = alpha * (0.25F + 0.75F * (1.0F - behind) * (1.0F - behind));
            for (int side = -1; side <= 1; side += 2) {
                float wide = 1.0F + side * 0.035F;
                vertex(buf, m, cx + Mth.cos(a) * rx, cy + Mth.sin(a) * ry, al, rgb);
                vertex(buf, m, cx + Mth.cos(a) * rx * wide, cy + Mth.sin(a) * ry * wide, 0.0F, rgb);
                vertex(buf, m, cx + Mth.cos(b) * rx * wide, cy + Mth.sin(b) * ry * wide, 0.0F, rgb);
                vertex(buf, m, cx + Mth.cos(a) * rx, cy + Mth.sin(a) * ry, al, rgb);
                vertex(buf, m, cx + Mth.cos(b) * rx * wide, cy + Mth.sin(b) * ry * wide, 0.0F, rgb);
                vertex(buf, m, cx + Mth.cos(b) * rx, cy + Mth.sin(b) * ry, al, rgb);
            }
        }
        if (Mth.sin(star) > 0.0F == front) {
            float x = cx + Mth.cos(star) * rx;
            float y = cy + Mth.sin(star) * ry;
            glow(buf, m, x, y, 11.0F, 11.0F, rgb, alpha);
            glow(buf, m, x, y, 8.0F, 1.4F, 0xFFFFFF, alpha);
            glow(buf, m, x, y, 1.4F, 8.0F, 0xFFFFFF, alpha);
        }
    }

    private static void draw(BufferBuilder buf) {
        var mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    /** The HUD layer after it closes: the world coming out of the dark. */
    public static void renderAfter(GuiGraphics g, DeltaTracker delta) {
        long since = System.currentTimeMillis() - closedAt;
        if (since >= AFTER || Minecraft.getInstance().level == null) {
            return;
        }
        int a = (int) (255.0F * (1.0F - smooth(since / (float) AFTER)));
        if (a > 3) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 0x04030A);
        }
    }
}
