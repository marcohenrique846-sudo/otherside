package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 1.76.0: the Little Angel's health bar, after the user's picture: a frame of white gold between two great wings, a medallion
 * with an angel of light on the left and an emblem ringed by runes on the right, its name in gold over it. Its health burns in
 * the groove from pale gold through amber to red, sparks drifting through it; what was just taken away lingers white a
 * moment, and a blow shakes the bar and ruffles the wings. The wings unfold and the groove fills as it first appears. Its
 * three phases are told under the medallion (on the ground, in the sky, in its wrath, when everything burns redder).
 * Since 1.78.0 it is compact and sits at the top of the screen: the lettering rests right on the frame and the wings are
 * smaller and lower.
 * Textures: {@code tools/angel_bossbar_176.py} (the places here are in its frame's pixels).
 */
public final class AngelBossBar {

    private static final ResourceLocation FRAME = tex("frame");
    private static final ResourceLocation WING = tex("wing");
    private static final ResourceLocation ICON = tex("icon");
    private static final ResourceLocation RUNES = tex("runes");
    private static final ResourceLocation GLOW = tex("glow");
    private static final ResourceLocation TITLE = tex("title");

    private static final int GROOVE_X0 = 214;
    private static final int GROOVE_X1 = 916;
    private static final int GROOVE_Y0 = AngelBarLayout.GROOVE_Y0;
    private static final int GROOVE_Y1 = 140;
    /** How wide the whole thing is, wings and all, in frame pixels; the frame's own middle. */
    private static final float WHOLE = AngelBarLayout.WHOLE;
    private static final float MIDDLE = 565.0F;
    private static final float INTRO = 40.0F;
    /** The wings' root (frame pixels) and their size. */
    private static final float WING_ROOT_Y = 128.0F;
    private static final float WING_SIZE = 0.72F;
    /** The bottom of the whole thing (the phase's name included), in frame pixels. */
    private static final float BOTTOM = 214.0F;

    /** What a bar remembers between frames. */
    private static final class State {
        float since;
        float trail;
        float trailWait;
        float last;
        float hit = 100.0F;
        float lastTime = Float.NaN;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private AngelBossBar() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/angel_bar/" + name + ".png");
    }

    public static boolean isAngel(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.little_angel");
    }

    /** The phase the bar tells (1 on the ground, 2 in the sky, 3 in its wrath), from the colour the server gives it. */
    public static int phase(BossEvent.BossBarColor color) {
        return color == BossEvent.BossBarColor.RED ? 3 : color == BossEvent.BossBarColor.BLUE ? 2 : 1;
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isAngel(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float time = (mc.level == null ? 0 : mc.level.getGameTime()) + partial;
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        int phase = phase(event.getBossEvent().getColor());
        State state = STATES.computeIfAbsent(event.getBossEvent().getId(), id -> {
            State s = new State();
            s.trail = progress;
            s.last = progress;
            return s;
        });
        float dt = Float.isNaN(state.lastTime) ? 0.0F : Mth.clamp(time - state.lastTime, 0.0F, 3.0F);
        // (not seen for a while: it comes in again)
        if (!Float.isNaN(state.lastTime) && time - state.lastTime > 40.0F) {
            state.since = 0.0F;
        }
        state.lastTime = time;
        state.since += dt;
        state.hit += dt;
        if (progress < state.last - 1.0E-4F) {
            state.hit = 0.0F;
        }
        state.last = progress;
        if (progress >= state.trail) {
            state.trail = progress;
            state.trailWait = 0.0F;
        } else if ((state.trailWait += dt) > 15.0F) {
            state.trail = Math.max(progress, state.trail - 0.01F * dt);
        }

        int screen = g.guiWidth();
        float width = AngelBarLayout.width(screen);
        float s = width / WHOLE;
        float come = BossCutscene.ease(state.since / INTRO);
        float struck = Math.max(0.0F, 1.0F - state.hit / 8.0F);
        float shake = Mth.sin(time * 3.3F) * struck * 1.6F;
        float top = AngelBarLayout.top(event.getY(), s);

        var pose = g.pose();
        pose.pushPose();
        // everything below is in frame pixels
        pose.translate(screen / 2.0F - MIDDLE * s + shake, top, 0.0F);
        pose.scale(s, s, 1.0F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        // the wings, beating slowly, ruffled by a blow, unfolding as the bar comes in
        float beat = Mth.sin(time * (phase == 3 ? 0.16F : 0.07F)) * (phase == 3 ? 4.0F : 2.4F);
        float unfold = (1.0F - come) * 46.0F - struck * 5.0F * Mth.sin(state.hit * 1.4F);
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            pose.translate(side == 0 ? 236.0F : 2.0F * MIDDLE - 236.0F, WING_ROOT_Y, 0.0F);
            if (side == 1) {
                pose.scale(-1.0F, 1.0F, 1.0F);
            }
            pose.mulPose(Axis.ZP.rotationDegrees(-unfold + beat * (side == 0 ? 1.0F : 0.85F)));
            float grow = (0.55F + 0.45F * come) * WING_SIZE;
            pose.scale(grow, grow, 1.0F);
            blit(g, WING, -378, -262, 420, 310, 1.0F, phase == 3 ? 0.78F : 1.0F, phase == 3 ? 0.68F : 1.0F, come);
            pose.popPose();
        }
        RenderSystem.enableCull();

        // the groove: dark where empty, the white of what was just lost, the burning health
        float span = GROOVE_X1 - GROOVE_X0;
        float shown = progress * come;
        float fill = GROOVE_X0 + span * shown;
        float lost = GROOVE_X0 + span * state.trail * come;
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f m = pose.last().pose();
        quad(vc, m, GROOVE_X0, GROOVE_Y0, GROOVE_X1, GROOVE_Y1, 0xD0180806, 0xD0180806, 0xD02A0E08, 0xD02A0E08);
        if (lost > fill) {
            quad(vc, m, fill, GROOVE_Y0, lost, GROOVE_Y1, 0xE0FFF4E0, 0xE0FFF4E0, 0xE0FFD8B0, 0xE0FFD8B0);
        }
        int[] colors = phase == 3 ? new int[]{0xFFF0D8, 0xFF9A50, 0xF04020, 0x9A0818}
                : phase == 2 ? new int[]{0xFFFBE0, 0xFFE070, 0xFFA020, 0xC83018}
                : new int[]{0xFFEFA8, 0xFFC838, 0xF08018, 0xB82418};
        float[] stops = {0.0F, 0.42F, 0.74F, 1.0F};
        for (int i = 0; i < 3; i++) {
            float a = GROOVE_X0 + span * stops[i];
            float b = Math.min(fill, GROOVE_X0 + span * stops[i + 1]);
            if (b <= a) {
                break;
            }
            int left = colors[i];
            int right = lerp(colors[i], colors[i + 1], (b - a) / (span * (stops[i + 1] - stops[i])));
            // a bright upper half over a deeper lower one, like liquid light
            float waist = GROOVE_Y0 + (GROOVE_Y1 - GROOVE_Y0) * 0.45F;
            quad(vc, m, a, GROOVE_Y0, b, waist, shade(left, 0.82F), shade(right, 0.82F), shade(right, 1.12F), shade(left, 1.12F));
            quad(vc, m, a, waist, b, GROOVE_Y1, shade(left, 1.12F), shade(right, 1.12F), shade(right, 0.58F), shade(left, 0.58F));
        }
        g.flush();

        // light: sparks drifting through the health, the bright edge where it ends, the flash of a blow
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        for (int i = 0; i < 26; i++) {
            float seed = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F);
            float seed2 = Mth.frac(Mth.sin(i * 78.233F) * 24634.635F);
            float x = GROOVE_X0 + Mth.frac(seed + time * (0.001F + seed2 * 0.004F)) * span;
            if (x > fill - 4.0F) {
                continue;
            }
            float y = GROOVE_Y0 + 8.0F + seed2 * (GROOVE_Y1 - GROOVE_Y0 - 16.0F) + Mth.sin(time * 0.1F + i) * 4.0F;
            float twinkle = 0.4F + 0.6F * Math.abs(Mth.sin(time * 0.12F + i * 1.7F));
            int size = 6 + (int) (seed * 12.0F);
            blit(g, GLOW, Math.round(x - size / 2.0F), Math.round(y - size / 2.0F), size, size, 1.0F, 0.95F, 0.75F, 0.85F * twinkle);
        }
        if (shown > 0.0F) {
            float flare = 0.7F + 0.3F * Mth.sin(time * 0.4F) + struck;
            blit(g, GLOW, Math.round(fill) - 22, GROOVE_Y0 - 14, 44, 72, 1.0F, 0.9F, 0.6F, Math.min(1.0F, 0.75F * flare));
        }
        if (struck > 0.0F) {
            blit(g, GLOW, GROOVE_X0 - 60, GROOVE_Y0 - 46, (int) span + 120, 136, 1.0F, 0.95F, 0.85F, 0.6F * struck);
        }
        // the lights behind the medallion and the emblem, breathing
        float breathe = 0.5F + 0.5F * Mth.sin(time * 0.09F);
        blit(g, GLOW, 128 - 130, 118 - 130, 260, 260, 1.0F, phase == 3 ? 0.4F : 0.75F, phase == 3 ? 0.2F : 0.35F, (0.22F + 0.16F * breathe) * come);

        RenderSystem.defaultBlendFunc();
        blit(g, FRAME, 0, 0, 1100, 220, 1.0F, 1.0F, 1.0F, come);
        pose.pushPose();
        pose.translate(128.0F, 118.0F, 0.0F);
        float pulse = 1.0F + 0.04F * breathe + 0.12F * struck;
        pose.scale(pulse, pulse, 1.0F);
        blit(g, ICON, -64, -64, 128, 128, 1.0F, phase == 3 ? 0.66F : 1.0F, phase == 3 ? 0.5F : 1.0F, come);
        pose.popPose();
        blit(g, RUNES, 1022, 23, 100, 190, 1.0F, phase == 3 ? 0.6F : 1.0F, phase == 3 ? 0.45F : 1.0F, come * (0.55F + 0.45F * breathe));
        // the lettering over it
        float words = BossCutscene.ease((state.since - 14.0F) / 24.0F);
        if (words > 0.02F) {
            int rise = Math.round((1.0F - words) * 18.0F);
            blit(g, TITLE, (int) MIDDLE - 320, AngelBarLayout.TITLE_Y + rise, 640, 84, 1.0F, 1.0F, 1.0F, words);
            String lang = Component.translatable("bossbar.otherside.little_angel.lettering").getString();
            blit(g, tex("subtitle_" + (lang.equals("pt") ? "pt" : "en")), (int) MIDDLE - 320, AngelBarLayout.SUBTITLE_Y + rise, 640, 46, 1.0F, 1.0F, 1.0F, words);
        }
        pose.popPose();
        RenderSystem.disableBlend();

        // the phase, under the medallion
        if (come > 0.5F) {
            Component label = Component.translatable("bossbar.otherside.little_angel.phase." + phase);
            int x = Math.round(screen / 2.0F + (128.0F - MIDDLE) * s + shake);
            int y = Math.round(top + BOTTOM * s) - 4;
            g.drawCenteredString(mc.font, label, x, y, phase == 3 ? 0xFFFF9070 : 0xFFF2D890);
        }
        event.setIncrement(Math.round(top + BOTTOM * s - event.getY()) + 12);
    }

    private static void blit(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h, float red, float green, float blue,
                             float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        // (setting the colour flushes, which may switch blending off: on again before drawing)
        g.setColor(red, green, blue, Math.min(1.0F, alpha));
        RenderSystem.enableBlend();
        g.blit(tex, x, y, w, h, 0.0F, 0.0F, 1, 1, 1, 1);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
    }

    /** A quad of the GUI: its colours at the top left, top right, bottom right and bottom left. */
    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int tl, int tr, int br, int bl) {
        vc.addVertex(m, x0, y0, 0.0F).setColor(tl);
        vc.addVertex(m, x0, y1, 0.0F).setColor(bl);
        vc.addVertex(m, x1, y1, 0.0F).setColor(br);
        vc.addVertex(m, x1, y0, 0.0F).setColor(tr);
    }

    private static int shade(int rgb, float k) {
        int r = Math.min(255, (int) ((rgb >> 16 & 255) * k));
        int g = Math.min(255, (int) ((rgb >> 8 & 255) * k));
        int b = Math.min(255, (int) ((rgb & 255) * k));
        return 0xF4000000 | r << 16 | g << 8 | b;
    }

    private static int lerp(int a, int b, float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }
}
