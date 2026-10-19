package com.marco.otherside.client.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.accessory.FairyFlight;
import com.marco.otherside.accessory.XRayVision;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Loading circles in the top-left corner of the screen for the worn accessories that are counting something down:
 * <ul>
 *   <li>the Fairy: the flight left while flying (draining, red in its last 5 s), a pulsing ring while waiting for the
 *       landing, the recharge filling up, and a flash when it is ready again;</li>
 *   <li>the X-Ray Vision: the reveal draining, then the recharge filling up, and a flash when ready.</li>
 * </ul>
 * Each is the worn item inside a dark disc, ringed by its progress, with the seconds left. The Fairy's phase comes
 * from the server only when it changes ({@link AccessoryPayloads.FairyStatus}) and is counted down here from the game
 * time; the X-Ray Vision's is its item cooldown. With nothing counting down nothing is drawn, and the ring's corners
 * come from a table made once.
 */
public final class AccessoryHud {

    private static final int SEGMENTS = 40;
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];
    private static final float RADIUS = 12.0F;
    private static final float RING = 2.5F;
    private static final int SIZE = 26;
    private static final int MARGIN = 4;
    private static final int FLASH_TICKS = 20;
    private static final String[] NUMBERS = new String[100];

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            double a = -Math.PI / 2.0D + Math.PI * 2.0D * i / SEGMENTS; // from the top, clockwise on screen
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
        for (int i = 0; i < NUMBERS.length; i++) {
            NUMBERS[i] = Integer.toString(i);
        }
    }

    // The Fairy, as last told by the server
    private static int fairyPhase = -1;
    private static long fairyEnd;
    private static int fairyTotal;
    private static boolean fairyDark;
    private static long fairyReadyFlash;
    // The X-Ray Vision's recharge, to flash when it ends
    private static boolean xrayCooling;
    private static long xrayReadyFlash;

    private AccessoryHud() {
    }

    public static void init() {
        FairyFlight.clientStatus = AccessoryHud::onFairyStatus;
    }

    private static void onFairyStatus(AccessoryPayloads.FairyStatus status) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        if (fairyPhase == FairyFlight.Phase.RECHARGING.ordinal() && status.phase() == FairyFlight.Phase.READY.ordinal()) {
            fairyReadyFlash = now + FLASH_TICKS;
        }
        fairyPhase = status.phase();
        fairyEnd = now + status.ticks();
        fairyTotal = Math.max(1, status.total());
        fairyDark = status.dark();
    }

    /** GUI layer. */
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float now = mc.level.getGameTime() + partial;
        int x = MARGIN;

        ItemStack back = Accessories.of(player).getStackInSlot(Accessories.BACK);
        if (back.is(OtherSide.FAIRY.get()) && !fairyDark && fairyPhase >= 0 && !player.getAbilities().instabuild) {
            float left = Math.max(0.0F, fairyEnd - now);
            FairyFlight.Phase phase = FairyFlight.Phase.values()[fairyPhase];
            switch (phase) {
                case FLYING -> {
                    boolean low = left < 100.0F;
                    indicator(g, x, back, left / fairyTotal, low ? 0xFFFF5060 : 0xFFFF8FE0, seconds(left), 1.0F);
                    x += SIZE;
                }
                case LANDING -> {
                    // waiting for the owner to touch the ground: an empty ring that pulses
                    float pulse = 0.5F + 0.5F * Mth.sin(now * 0.25F);
                    indicator(g, x, back, 0.0F, 0, "↓", 0.45F + 0.4F * pulse);
                    x += SIZE;
                }
                case RECHARGING -> {
                    indicator(g, x, back, 1.0F - left / fairyTotal, 0xFF6ED8F0, seconds(left), 1.0F);
                    x += SIZE;
                }
                case READY -> {
                    if (now < fairyReadyFlash) {
                        indicator(g, x, back, 1.0F, 0xFFFFFFFF, null, (fairyReadyFlash - now) / FLASH_TICKS);
                        x += SIZE;
                    }
                }
            }
        }

        ItemStack head = Accessories.of(player).getStackInSlot(Accessories.HEAD);
        Item xray = OtherSide.XRAY_MONOCLE.get();
        if (head.is(xray)) {
            float cooldown = player.getCooldowns().getCooldownPercent(xray, partial); // 1 when it starts, 0 when over
            if (cooldown > 0.0F) {
                xrayCooling = true;
                float total = XRayVision.REVEAL_TICKS + XRayVision.COOLDOWN_TICKS;
                float elapsed = (1.0F - cooldown) * total;
                if (elapsed < XRayVision.REVEAL_TICKS) {
                    indicator(g, x, head, 1.0F - elapsed / XRayVision.REVEAL_TICKS, 0xFFE0A0FF, seconds(XRayVision.REVEAL_TICKS - elapsed), 1.0F);
                } else {
                    indicator(g, x, head, (elapsed - XRayVision.REVEAL_TICKS) / XRayVision.COOLDOWN_TICKS, 0xFF9A3CFF, seconds(total - elapsed), 1.0F);
                }
            } else if (xrayCooling) {
                xrayCooling = false;
                xrayReadyFlash = mc.level.getGameTime() + FLASH_TICKS;
            } else if (now < xrayReadyFlash) {
                indicator(g, x, head, 1.0F, 0xFFFFFFFF, null, (xrayReadyFlash - now) / FLASH_TICKS);
            }
        } else {
            xrayCooling = false;
        }
    }

    private static String seconds(float ticks) {
        return NUMBERS[Mth.clamp(Mth.ceil(ticks / 20.0F), 0, NUMBERS.length - 1)];
    }

    /**
     * One loading circle at {@code x} along the top: dark disc, faint track, {@code progress} (0..1) of the ring in
     * {@code color} from the top clockwise, the item in the middle and {@code label} at its lower right. {@code alpha}
     * fades the disc and the ring.
     */
    private static void indicator(GuiGraphics g, int x, ItemStack stack, float progress, int color, String label, float alpha) {
        float cx = x + SIZE / 2.0F;
        float cy = MARGIN + SIZE / 2.0F;
        float a = Mth.clamp(alpha, 0.0F, 1.0F);
        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        int disc = (int) (0x90 * a) << 24;
        int track = (int) (0x50 * a) << 24 | 0xFFFFFF;
        for (int i = 0; i < SEGMENTS; i++) {
            quad(vc, m, cx, cy, cx, cy, cx + COS[i + 1] * RADIUS, cy + SIN[i + 1] * RADIUS, cx + COS[i] * RADIUS, cy + SIN[i] * RADIUS, disc);
            ring(vc, m, cx, cy, i, 1.0F, track);
        }
        float filled = Mth.clamp(progress, 0.0F, 1.0F) * SEGMENTS;
        int full = Mth.floor(filled);
        int fill = (int) ((color >>> 24) * a) << 24 | color & 0xFFFFFF;
        for (int i = 0; i < full; i++) {
            ring(vc, m, cx, cy, i, 1.0F, fill);
        }
        if (full < SEGMENTS && filled > full) {
            ring(vc, m, cx, cy, full, filled - full, fill);
        }
        g.flush();
        g.renderItem(stack, (int) cx - 8, (int) cy - 8);
        if (label != null) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            var font = Minecraft.getInstance().font;
            g.drawString(font, label, (int) (cx + RADIUS) - font.width(label), (int) (cy + RADIUS) - 8, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
    }

    /** Segment {@code i} of the ring, cut at {@code part} (0..1) of its length. */
    private static void ring(VertexConsumer vc, Matrix4f m, float cx, float cy, int i, float part, int color) {
        float c1 = Mth.lerp(part, COS[i], COS[i + 1]);
        float s1 = Mth.lerp(part, SIN[i], SIN[i + 1]);
        float in = RADIUS - RING;
        quad(vc, m, cx + COS[i] * in, cy + SIN[i] * in, cx + COS[i] * RADIUS, cy + SIN[i] * RADIUS,
                cx + c1 * RADIUS, cy + s1 * RADIUS, cx + c1 * in, cy + s1 * in, color);
    }

    /** A quad, wound the way the GUI draws its own (so it is not culled whichever way its corners were listed). */
    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        float area = (x0 * y1 - x1 * y0) + (x1 * y2 - x2 * y1) + (x2 * y3 - x3 * y2) + (x3 * y0 - x0 * y3);
        if (area > 0.0F) {
            vc.addVertex(m, x3, y3, 0.0F).setColor(color);
            vc.addVertex(m, x2, y2, 0.0F).setColor(color);
            vc.addVertex(m, x1, y1, 0.0F).setColor(color);
            vc.addVertex(m, x0, y0, 0.0F).setColor(color);
        } else {
            vc.addVertex(m, x0, y0, 0.0F).setColor(color);
            vc.addVertex(m, x1, y1, 0.0F).setColor(color);
            vc.addVertex(m, x2, y2, 0.0F).setColor(color);
            vc.addVertex(m, x3, y3, 0.0F).setColor(color);
        }
    }
}
