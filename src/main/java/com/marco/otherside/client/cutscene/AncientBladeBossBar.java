package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Ancestral Sword's (Ancient Blade's) own health bar: the user's sword, its health shining down the groove of the
 * blade from the hilt (the tip going dark first), its title above it. An aura flickers and flows around the blade, and
 * metal sparks fly off where the health ends (a shower of them whenever it is struck). Cyan, orange once in its second
 * phase. The frame and the empty groove let the world show through. Replaces the vanilla bar for its boss event.
 */
public final class AncientBladeBossBar {

    public static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/ancient_blade_bar.png");
    public static final int FRAME_W = 656;
    public static final int FRAME_H = 170;
    /** The groove down the blade, where the health shows (frame pixels, from tools/ancestral_sword_hud.py). */
    private static final int GROOVE_X0 = 55, GROOVE_X1 = 525, GROOVE_Y0 = 71, GROOVE_Y1 = 95;
    /** The blade itself, tip to guard (frame pixels): where the aura burns. */
    private static final int BLADE_X0 = 0, BLADE_X1 = 528, BLADE_Y0 = 48, BLADE_Y1 = 123;
    private static final float TITLE_WIDTH = 0.5F;
    private static final int AURA = 0x7FF4FF;
    private static final int AURA_ENRAGED = 0xFF7A3A;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private AncientBladeBossBar() {
    }

    /** What a bar remembers between frames: the trail of health just lost, and its sparks in flight. */
    private static final class State {
        float trail;
        float trailWait;
        float lastProgress;
        float lastTime = Float.NaN;
        float emit;
        final List<float[]> sparks = new ArrayList<>(); // x, y (frame pixels), vx, vy (per tick), age, life
        final RandomSource random = RandomSource.create();
    }

    public static boolean isBlade(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.ancient_blade");
    }

    public static int width(int screenWidth) {
        return Math.min(240, screenWidth - 40);
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isBlade(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float time = (mc.level == null ? 0 : mc.level.getGameTime()) + partial;
        int screenW = g.guiWidth();
        CutsceneKind kind = CutsceneKind.ANCIENT_BLADE;
        int bw = width(screenW);
        float scale = bw / (float) FRAME_W;
        int bh = Math.round(FRAME_H * scale);
        float tw = bw * TITLE_WIDTH, th = tw * kind.titleHeight / kind.titleWidth;
        float titleY = event.getY() - 2 + th / 2.0F;
        int bx = (screenW - bw) / 2;
        // the blade just under the title (the guard reaches above and below it)
        int by = Math.round(titleY + th / 2.0F + 3 - BLADE_Y0 * scale);
        boolean enraged = event.getBossEvent().getColor() == BossEvent.BossBarColor.RED;
        int aura = enraged ? AURA_ENRAGED : AURA;
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        State state = STATES.computeIfAbsent(event.getBossEvent().getId(), id -> {
            State s = new State();
            s.trail = progress;
            s.lastProgress = progress;
            return s;
        });
        float dt = Float.isNaN(state.lastTime) ? 0.0F : Mth.clamp(time - state.lastTime, 0.0F, 3.0F);
        state.lastTime = time;

        // the groove: x of the health's end (it shines from the hilt toward the tip)
        float gx0 = GROOVE_X0, gx1 = GROOVE_X1;
        float edge = gx1 - (gx1 - gx0) * progress;
        if (progress < state.lastProgress - 1.0E-4F) {
            // struck: a shower of sparks off the edge
            for (int i = 0; i < 22; i++) {
                spark(state, edge, true);
            }
        }
        state.lastProgress = progress;
        if (progress >= state.trail) {
            state.trail = progress;
            state.trailWait = 0.0F;
        } else if ((state.trailWait += dt) > 15.0F) {
            state.trail = Math.max(progress, state.trail - 0.012F * dt); // after a moment it catches up
        }
        if (progress > 0.0F && progress < 1.0F) {
            state.emit += dt * 0.9F;
            while (state.emit >= 1.0F) {
                state.emit -= 1.0F;
                spark(state, edge, false);
            }
        }
        stepSparks(state, dt);

        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // the aura behind the sword
        drawAura(g, bx, by, scale, time, aura, 0.55F + 0.45F * progress);
        // the groove: see-through where empty, the trail of what was just lost, the steel's light
        int x0 = Math.round(bx + gx0 * scale), x1 = Math.round(bx + gx1 * scale);
        int y0 = Math.round(by + GROOVE_Y0 * scale), y1 = Math.round(by + GROOVE_Y1 * scale);
        int fill = Math.round(bx + edge * scale);
        int lost = Math.round(bx + (gx1 - (gx1 - gx0) * state.trail) * scale);
        g.fill(x0, y0, x1, y1, 0x5A0A1418);
        if (lost < fill) {
            g.fill(lost, y0, fill, y1, 0xB0FFF0D0);
        }
        if (fill < x1) {
            int top = enraged ? 0xE8FFD8A8 : 0xE8E8FFFF;
            int bottom = enraged ? 0xE8C2401A : 0xE83AA8C8;
            g.fillGradient(fill, y0, x1, y1, top, bottom);
            // a glint sliding down the steel
            int band = Math.max(5, (x1 - x0) / 10);
            int at = x1 - Math.floorMod((int) (time * 2.5F), Math.max(1, x1 - x0 + band));
            int b0 = Math.max(fill, at - band), b1 = Math.min(x1, at);
            if (b1 > b0) {
                g.fill(b0, y0, b1, y1, 0x50FFFFFF);
            }
            g.fill(fill, y0, fill + 1, y1, 0xFFFFFFFF);
        }
        // the sword over it (soft edges blended: after the flush, which switches blending off)
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, 0.94F);
        RenderSystem.enableBlend();
        g.blit(FRAME, bx, by, bw, bh, 0.0F, 0.0F, FRAME_W, FRAME_H, FRAME_W, FRAME_H);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        // flames of the aura licking over the blade's edges, and the sparks
        VertexConsumer vc = g.bufferSource().getBuffer(ElectricTitle.GLOW);
        m = g.pose().last().pose();
        flames(vc, m, bx, by, scale, time, aura, 0.5F + 0.5F * progress);
        for (float[] s : state.sparks) {
            float left = 1.0F - s[4] / s[5];
            float x = bx + s[0] * scale, y = by + s[1] * scale;
            float tx = x - s[2] * scale * 2.5F, ty = y - s[3] * scale * 2.5F;
            ElectricTitle.line(vc, m, tx, ty, x, y, Math.max(2.0F, 6.0F * scale), ElectricTitle.argb(left * 0.2F, SlashTitle.sparkColor(left)));
            ElectricTitle.line(vc, m, tx, ty, x, y, Math.max(1.0F, 3.0F * scale), ElectricTitle.argb(Math.min(1.0F, left * 1.5F), SlashTitle.sparkColor(left)));
        }
        g.flush();
        // the title
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(kind.title, Math.round(screenW / 2.0F - tw / 2.0F), Math.round(titleY - th / 2.0F), Math.round(tw), Math.round(th),
                0.0F, 0.0F, kind.titleWidth, kind.titleHeight, kind.titleWidth, kind.titleHeight);
        RenderSystem.disableBlend();
        event.setIncrement(by + bh - event.getY() + 4);
    }

    private static void spark(State state, float edge, boolean burst) {
        RandomSource r = state.random;
        float y = Mth.lerp(r.nextFloat(), GROOVE_Y0, GROOVE_Y1);
        float angle = (float) (Math.PI * (1.0F + r.nextFloat())); // upward, either way
        float speed = (burst ? 3.0F : 1.5F) + r.nextFloat() * (burst ? 6.0F : 3.0F);
        state.sparks.add(new float[]{edge, y, Mth.cos(angle) * speed, Mth.sin(angle) * speed, 0.0F, 8.0F + r.nextFloat() * 10.0F});
    }

    private static void stepSparks(State state, float dt) {
        state.sparks.removeIf(s -> {
            s[0] += s[2] * dt;
            s[1] += s[3] * dt;
            s[3] += 0.55F * dt; // falling
            s[2] *= 1.0F - 0.04F * dt;
            s[4] += dt;
            return s[4] >= s[5];
        });
        if (state.sparks.size() > 120) {
            state.sparks.subList(0, state.sparks.size() - 120).clear();
        }
    }

    /** A soft glow around the blade, in its shape (pointed at the tip), swelling and fading slowly. */
    private static void drawAura(GuiGraphics g, int bx, int by, float scale, float time, int color, float strength) {
        VertexConsumer vc = g.bufferSource().getBuffer(ElectricTitle.GLOW);
        Matrix4f m = g.pose().last().pose();
        float pulse = 0.75F + 0.25F * Mth.sin(time * 0.15F);
        float cy = by + (BLADE_Y0 + BLADE_Y1) / 2.0F * scale;
        float tip = bx + BLADE_X0 * scale, guard = bx + BLADE_X1 * scale;
        float half = (BLADE_Y1 - BLADE_Y0) / 2.0F * scale;
        for (int i = 1; i <= 5; i++) {
            float grow = half * (0.35F + 0.3F * i * pulse);
            float point = tip - grow * 1.2F, shoulder = tip + half * 1.6F;
            int c = ElectricTitle.argb(0.06F * strength, color);
            // the point, then the body (wound like GuiGraphics.fill)
            vc.addVertex(m, point, cy, 0.0F).setColor(c);
            vc.addVertex(m, point, cy, 0.0F).setColor(c);
            vc.addVertex(m, shoulder, cy + half + grow, 0.0F).setColor(c);
            vc.addVertex(m, shoulder, cy - half - grow, 0.0F).setColor(c);
            vc.addVertex(m, shoulder, cy - half - grow, 0.0F).setColor(c);
            vc.addVertex(m, shoulder, cy + half + grow, 0.0F).setColor(c);
            vc.addVertex(m, guard + grow * 0.2F, cy + half + grow * 0.6F, 0.0F).setColor(c);
            vc.addVertex(m, guard + grow * 0.2F, cy - half - grow * 0.6F, 0.0F).setColor(c);
        }
        g.flush();
    }

    /**
     * Wisps of the aura rising off the blade like flames: each of its own size, curling as it climbs, flickering, and
     * drifting slowly toward the tip so the aura is always on the move.
     */
    private static void flames(VertexConsumer vc, Matrix4f m, int bx, int by, float scale, float time, int color, float strength) {
        int count = 34;
        float span = BLADE_X1 - 8.0F - BLADE_X0;
        float mid = by + (BLADE_Y0 + BLADE_Y1) / 2.0F * scale;
        for (int i = 0; i < count; i++) {
            float seed = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F);
            float seed2 = Mth.frac(Mth.sin(i * 78.233F) * 24634.635F);
            // where along the blade it burns, creeping toward the tip
            float k = Mth.frac((i + seed * 0.8F) / count - time * 0.004F);
            float fx = BLADE_X0 + span * k;
            float x = bx + fx * scale;
            // the blade narrows to its point
            float taper = Mth.clamp((fx - BLADE_X0) / 60.0F, 0.15F, 1.0F);
            float half = (BLADE_Y1 - BLADE_Y0) / 2.0F * scale * taper * 0.8F;
            boolean top = seed2 < 0.62F; // more flames rise off the top
            float side = top ? -1.0F : 1.0F;
            float life = Mth.frac(time * (0.02F + seed * 0.02F) + seed2); // each wisp grows and dies away in turn
            float flicker = 0.6F + 0.4F * Mth.sin(time * 0.6F + i * 2.3F);
            float length = (14.0F + 26.0F * seed) * scale * (top ? 1.0F : 0.6F) * Mth.sin(life * (float) Math.PI) * flicker;
            float a = strength * (0.3F + 0.4F * flicker) * Mth.sin(life * (float) Math.PI);
            if (length < 0.5F || a < 0.02F) {
                continue;
            }
            float px = x, py = mid + side * half;
            float width = (5.0F + 4.0F * seed) * scale;
            for (int s = 1; s <= 3; s++) {
                float f = s / 3.0F;
                float curl = Mth.sin(time * 0.18F + i + f * 2.0F) * length * 0.35F * f;
                float qx = x + curl - length * 0.15F * f, qy = mid + side * (half + length * f);
                ElectricTitle.line(vc, m, px, py, qx, qy, width * (1.15F - f * 0.75F), ElectricTitle.argb(a * (1.1F - f * 0.6F) * 0.5F, color));
                px = qx;
                py = qy;
            }
        }
    }
}
