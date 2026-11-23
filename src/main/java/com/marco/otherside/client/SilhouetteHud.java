package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.VoidArena;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The Silhouette at the player's HUD (1.47.0).
 * <ul>
 *   <li>Drain: red creeping in at the edges of the screen, beating; hearts torn off the health bar fly up and away, dark.</li>
 *   <li>Scramble: the hotbar breaks up into shifted, violet-tinted slices and noise for a moment while its items change places.</li>
 * </ul>
 */
public final class SilhouetteHud {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "silhouette_hud");
    private static final ResourceLocation HEART = ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation HEART_DARK = ResourceLocation.withDefaultNamespace("hud/heart/withered_full");

    private static int drainLeft;
    private static int drainTotal = 1;
    private static int scrambleLeft;
    private static int scrambleTotal = 1;
    private static int tick;
    private static final List<float[]> FLYING = new ArrayList<>(); // x, y, vx, vy, age, dark
    private static final RandomSource RANDOM = RandomSource.create();

    private SilhouetteHud() {
    }

    public static void receive(VoidArena.Hud hud) {
        Minecraft.getInstance().execute(() -> {
            if (hud.kind() == VoidArena.HUD_DRAIN) {
                drainLeft = drainTotal = Math.max(1, hud.ticks());
            } else {
                scrambleLeft = scrambleTotal = Math.max(1, hud.ticks());
            }
        });
    }

    public static boolean draining() {
        return drainLeft > 0;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        tick++;
        if (drainLeft > 0) {
            drainLeft--;
            if (tick % 6 == 0) {
                // a heart torn off the bar, from where the health is
                FLYING.add(new float[]{RANDOM.nextInt(80), 0.0F, (RANDOM.nextFloat() - 0.3F) * 1.6F, -2.0F - RANDOM.nextFloat() * 1.5F, 0.0F,
                        RANDOM.nextInt(3) == 0 ? 1.0F : 0.0F});
            }
        }
        if (scrambleLeft > 0) {
            scrambleLeft--;
        }
        FLYING.removeIf(f -> {
            f[0] += f[2];
            f[1] += f[3];
            f[3] += 0.12F; // up, slowing, curving
            f[4]++;
            return f[4] > 22;
        });
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (drainLeft > 0) {
            float life = Math.min(1.0F, Math.min((drainTotal - drainLeft + partial) / 8.0F, (drainLeft - partial) / 10.0F));
            float beat = 0.6F + 0.4F * Math.abs(Mth.sin((tick + partial) * 0.22F));
            int a = (int) (life * beat * 150.0F);
            vignette(g, w, h, a, 0x8A0010);
        }
        // the flying hearts, from the health bar (left of the hotbar's top)
        int baseX = w / 2 - 91;
        int baseY = h - 39;
        for (float[] f : FLYING) {
            float fade = 1.0F - f[4] / 22.0F;
            int x = (int) (baseX + f[0]);
            int y = (int) (baseY + f[1]);
            g.setColor(1.0F, 1.0F, 1.0F, fade);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blitSprite(f[5] > 0.5F ? HEART_DARK : HEART, x, y, 9, 9);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (scrambleLeft > 0) {
            glitch(g, w, h, partial);
        }
    }

    /** A frame of colour thickening toward the edges. */
    private static void vignette(GuiGraphics g, int w, int h, int alpha, int rgb) {
        int band = Math.max(24, Math.min(w, h) / 6);
        int c = (Mth.clamp(alpha, 0, 255) << 24) | rgb;
        int clear = rgb;
        g.fillGradient(0, 0, w, band, c, clear);
        g.fillGradient(0, h - band, w, h, clear, c);
        // sides: stepped strips (fillGradient only runs top to bottom)
        int steps = 8;
        for (int i = 0; i < steps; i++) {
            int sa = (int) (Mth.clamp(alpha, 0, 255) * (1.0F - i / (float) steps));
            int sc = (sa << 24) | rgb;
            int x0 = band * i / steps;
            int x1 = band * (i + 1) / steps;
            g.fill(x0, 0, x1, h, sc);
            g.fill(w - x1, 0, w - x0, h, sc);
        }
    }

    /** The hotbar torn into shifted slices, with violet and white noise. */
    private static void glitch(GuiGraphics g, int w, int h, float partial) {
        float k = scrambleLeft / (float) scrambleTotal;
        int x0 = w / 2 - 92;
        int y0 = h - 23;
        RandomSource r = RandomSource.create(tick / 2);
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        for (int s = 0; s < 6; s++) {
            int sy = y0 + r.nextInt(22);
            int sh = 1 + r.nextInt(4);
            int shift = (int) ((r.nextFloat() - 0.5F) * 30.0F * k);
            int color = r.nextBoolean() ? 0x9A55FF : 0xFFFFFF;
            int a = (int) ((60 + r.nextInt(120)) * k);
            g.fill(x0 + shift, sy, x0 + 184 + shift, sy + sh, (a << 24) | color);
        }
        for (int n = 0; n < 24; n++) {
            int px = x0 + r.nextInt(184);
            int py = y0 + r.nextInt(23);
            int a = (int) (r.nextInt(200) * k);
            g.fill(px, py, px + 1 + r.nextInt(3), py + 1, (a << 24) | (r.nextBoolean() ? 0x000000 : 0xD8C8FF));
        }
        // a violet wash over the whole bar, flickering
        int wash = (int) ((0.25F + 0.2F * Mth.sin((tick + partial) * 1.3F)) * 255.0F * k);
        g.fill(x0, y0, x0 + 184, y0 + 23, (Mth.clamp(wash, 0, 255) << 24) | 0x4A1A8A);
        g.pose().popPose();
    }
}
