package com.marco.otherside.client.cutscene;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Presentation layer of {@link BossCutscene}: letterbox bars, edge vignette, a white flash on the hard cut,
 * the red BOSS badge popping in and the boss logo sliding in under it, the subtitle rising into place, then everything
 * lifting away as it fades. The Agent B-75's logo slams in with electric tentacles crawling out of it to the beat of
 * its theme, and at the end shrinks up to its place above its health bar instead of fading ({@link AgentBossBar}). The
 * Ancestral Sword's logo is slashed in two and its halves slide back together ({@link SlashTitle}).
 */
public final class CutsceneOverlay {

    private static final float BAR_HEIGHT = 0.12F;
    /** Whether this cutscene's slash has been heard yet. */
    private static boolean slashed;

    private CutsceneOverlay() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        CutsceneKind kind = BossCutscene.kind();
        if (kind == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = delta.getGameTimeDeltaPartialTick(true);
        float t = BossCutscene.progress(partial);
        float skip = BossCutscene.skipFade(partial);
        int w = g.guiWidth();
        int h = g.guiHeight();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Letterbox bars slide in, and back out at the end
        float bars = BossCutscene.ease(t / 0.08F) * (1.0F - BossCutscene.ease((t - 0.9F) / 0.1F)) * skip;
        int barH = Math.round(h * BAR_HEIGHT * bars);
        if (barH > 0) {
            g.fill(0, 0, w, barH, 0xFF000000);
            g.fill(0, h - barH, w, h, 0xFF000000);
        }

        // Vignette: soft darkness under the bars and along the sides
        int vignette = (int) (110 * bars);
        if (vignette > 0) {
            int band = h / 5;
            g.fillGradient(0, barH, w, barH + band, vignette << 24, 0);
            g.fillGradient(0, h - barH - band, w, h - barH, 0, vignette << 24);
            int steps = 12;
            int side = w / 7;
            for (int i = 0; i < steps; i++) {
                int a = (int) (vignette * (1.0F - i / (float) steps) * 0.6F);
                int x0 = side * i / steps;
                int x1 = side * (i + 1) / steps;
                g.fill(x0, barH, x1, h - barH, a << 24);
                g.fill(w - x1, barH, w - x0, h - barH, a << 24);
            }
        }

        if (kind == CutsceneKind.DUNE_GUARDIAN) {
            // the dark takes us from the player's eyes to hers
            float age = BossCutscene.age() + partial;
            float dark = age < BossCutscene.DUNE_DARK ? BossCutscene.ease(age / (BossCutscene.DUNE_DARK - 1.0F)) : 1.0F - BossCutscene.ease((age - BossCutscene.DUNE_DARK - 2.0F) / 12.0F);
            if (dark > 0.01F) {
                g.fill(0, 0, w, h, (int) (255 * dark * skip) << 24);
            }
        }
        // White flash on the hard cut to the close-up
        float sinceCut = (t - kind.cutAt) * kind.duration;
        if (sinceCut >= 0.0F && sinceCut < 7.0F) {
            int a = (int) (230 * (1.0F - sinceCut / 7.0F) * skip);
            g.fill(0, 0, w, h, (a << 24) | 0xFFFFFF);
        }

        // Title card: BOSS badge pops, logo slides in under it, subtitle fades in
        float titleOut = 1.0F - BossCutscene.ease((t - (kind.returnAt - 0.02F)) / 0.07F);
        // leaving, the texts lift a little as they fade
        int lift = Math.round((1.0F - titleOut) * -h * 0.04F);
        float badgeIn = (t - kind.cutAt - 0.03F) * kind.duration / 6.0F;
        float logoIn = (t - kind.cutAt - 0.07F) * kind.duration / 9.0F;
        float subIn = (t - kind.cutAt - 0.16F) * kind.duration / 10.0F;
        int centerX = w / 2;

        int logoW = Math.round(w * kind.titleScreenWidth);
        int logoH = Math.round(logoW * kind.titleHeight / (float) kind.titleWidth);
        int logoY = Math.round(h * 0.66F);

        if (badgeIn > 0.0F && titleOut > 0.0F) {
            float a = Mth.clamp(badgeIn, 0.0F, 1.0F) * titleOut * skip;
            float scale = 1.0F + 0.6F * (1.0F - backOut(Mth.clamp(badgeIn, 0.0F, 1.0F)));
            int badgeW = Math.round(w * 0.15F);
            int badgeH = Math.round(badgeW * CutsceneKind.BADGE_HEIGHT / (float) CutsceneKind.BADGE_WIDTH);
            int badgeY = logoY - logoH / 2 - badgeH / 2 - Math.max(4, h / 60) + lift;
            drawCentered(g, CutsceneKind.BOSS_BADGE, centerX, badgeY, badgeW, badgeH, CutsceneKind.BADGE_WIDTH, CutsceneKind.BADGE_HEIGHT, scale, a);
        }
        if (kind == CutsceneKind.AGENT_B75 && logoIn > 0.0F) {
            float k = Mth.clamp(logoIn, 0.0F, 1.0F);
            float time = BossCutscene.age() + partial;
            float beat = com.marco.otherside.client.sound.BossMusicController.agentBeat(time, partial);
            // slams in (a little big, settling), the cracks racing out from it
            float slam = 1.0F + 0.35F * (1.0F - backOut(k));
            float cx = centerX, cy = logoY, lw = logoW * slam, lh = logoH * slam;
            // then up to its place over the health bar, a little smaller
            float up = BossCutscene.ease((t - (kind.returnAt - 0.04F)) / 0.12F);
            if (up > 0.0F) {
                float[] bar = AgentBossBar.titleRect(w);
                cx = Mth.lerp(up, cx, bar[0]);
                cy = Mth.lerp(up, cy, bar[1]);
                lw = Mth.lerp(up, lw, bar[2]);
                lh = Mth.lerp(up, lh, bar[3]);
            }
            float surge = Mth.clamp(logoIn * 1.6F, 0.0F, 1.0F);
            // on its way it turns into the bar's own lettering
            float turned = Mth.clamp((up - 0.35F) / 0.5F, 0.0F, 1.0F);
            ElectricTitle.draw(g, kind.title, kind.titleWidth, kind.titleHeight, cx, cy, lw, lh, k * skip * (1.0F - turned), time, beat, surge);
            if (turned > 0.0F) {
                AgentBossBar.arrive(g, cx, cy, lw / AgentBossBar.titleRect(w)[2] * w, turned * skip, mc.level == null ? 0L : mc.level.getGameTime());
            }
        } else if (kind == CutsceneKind.ANCIENT_BLADE && titleOut > 0.0F) {
            // slashed onto the screen: the sound as the blade of light sets off
            float ticks = (t - kind.cutAt - 0.07F) * kind.duration;
            if (ticks < 0.0F) {
                slashed = false;
            } else if (!slashed) {
                slashed = true;
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        com.marco.otherside.OtherSide.BLADE_SLASH.get(), 1.0F, 1.0F));
            }
            SlashTitle.draw(g, kind.title, kind.titleWidth, kind.titleHeight, centerX, logoY + lift, logoW, logoH, titleOut * skip, ticks);
        } else if (logoIn > 0.0F && titleOut > 0.0F) {
            float k = Mth.clamp(logoIn, 0.0F, 1.0F);
            float a = k * titleOut * skip;
            float slide = (1.0F - backOut(k)) * -w * 0.35F;
            drawCentered(g, kind.title, centerX + Math.round(slide), logoY + lift, logoW, logoH, kind.titleWidth, kind.titleHeight, 1.0F, a);
        }
        if (subIn > 0.0F && titleOut > 0.0F) {
            float k = Mth.clamp(subIn, 0.0F, 1.0F);
            float a = k * titleOut * skip;
            int alpha = (int) (255 * a);
            if (alpha > 8) {
                Component sub = Component.translatable(kind.subtitleKey);
                // rising into place under the logo, its line drawing out from the middle
                int rise = Math.round((1.0F - BossCutscene.ease(k)) * 8.0F);
                int y = logoY + logoH / 2 + Math.max(6, h / 50) + lift;
                int lineW = Math.round((mc.font.width(sub) + 24) * BossCutscene.ease(k));
                g.fill(centerX - lineW / 2, y - 3, centerX + lineW / 2, y - 2, (alpha << 24) | kind.accentColor);
                g.drawCenteredString(mc.font, sub, centerX, y + 2 + rise, (alpha << 24) | 0xFFFFFF);
            }
        }

        // Skip hint inside the bottom bar
        if (BossCutscene.age() > BossCutscene.SKIP_AFTER && barH > 12) {
            int alpha = (int) (150 * bars);
            if (alpha > 8) {
                Component hint = Component.translatable("cutscene.otherside.skip", mc.options.keyShift.getTranslatedKeyMessage());
                g.drawString(mc.font, hint, w - mc.font.width(hint) - 8, h - barH / 2 - 4, (alpha << 24) | 0xAAAAAA);
            }
        }

        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void drawCentered(GuiGraphics g, net.minecraft.resources.ResourceLocation tex, int cx, int cy, int width, int height,
                                     int texW, int texH, float scale, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        // setColor flushes, and the flush switches blending off: without this the fade and the soft edges are lost
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(tex, -width / 2, -height / 2, width, height, 0.0F, 0.0F, texW, texH, texW, texH);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }

    /** Ease-out with a small overshoot (pop / slide that settles). */
    private static float backOut(float x) {
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float p = x - 1.0F;
        return 1.0F + c3 * p * p * p + c1 * p * p;
    }
}
