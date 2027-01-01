package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The Ancient Blade's health bar. 1.104.0: redone after the user's sheet, without any text: a medallion with a compass rim and the
 * blade in it, runes turning about it, a long engraved frame with red gems, and a faint dial behind its point. Its life is a fire
 * that runs on in the groove, white where it ends, spitting embers there; what was just lost lingers, pale, and cools; a blow jolts
 * the bar. Each gem is lit while the fire reaches it, and goes out with a flash; the four of the rim count the quarters of its life.
 * In the second phase the fire runs faster and hotter and the runes and the dial race. As it appears the medallion opens, the frame
 * is drawn out of it and the fire floods in; when the blade is gone (or too far) all goes back the way it came.
 * Textures: {@code tools/ancient_bar_1104.py} (the places here are in its canvas' pixels). They exist at several sizes and the one
 * drawn is the one whose texels fall on the screen's pixels one to one.
 */
public final class AncientBladeBossBar {

    private static final float WIDTH = 1240.0F;
    private static final float HEIGHT = 272.0F;
    private static final int[] LABELS = {100, 75, 62, 50, 38, 25};
    private static final float[] SIZES = {1.0F, 0.75F, 0.625F, 0.5F, 0.375F, 0.25F};

    /** The groove: from under the medallion to where its end begins to close, and its point. */
    private static final float X0 = 246.0F;
    private static final float X1 = 1122.0F;
    private static final float TIP = 1142.0F;
    private static final float TOP = 114.0F;
    private static final float BOTTOM = 154.0F;
    private static final float MIDDLE = 134.0F;
    private static final float MED_X = 140.5F;
    private static final float MED_Y = 134.0F;
    private static final float DIAL_X = 1119.3F;
    private static final float DIAL_Y = 134.3F;
    /** What of the frame is the medallion's own, and how much of its end is the point. */
    private static final float CUFF = 248.0F;
    private static final float POINT = 192.0F;
    /** The gems along it: middle, half width, half height. */
    private static final float[][] GEMS = {{619, 90, 26, 32}, {619, 181, 26, 32}, {419, 157, 16, 19}, {816, 158, 16, 19}, {933, 92, 16, 19}, {933, 177, 16, 19}};
    /** The rim's: the top, then as a clock goes. */
    private static final float[][] RIM = {{140.5F, 37, 11, 14}, {237, 134, 14, 11}, {140.5F, 230, 11, 14}, {44, 134, 14, 11}};

    private static final float LEAVING = 34.0F;
    /** Light is being added: its strength goes into its colour (see {@link #add}). */
    private static boolean adding;

    private static final class State {
        float since;
        /** How long it has been gone; below 0: it is there. */
        float gone = -1.0F;
        boolean dead;
        boolean drawn;
        int top;
        float progress;
        float trail;
        float trailWait;
        float last;
        float hit = 100.0F;
        float hurt;
        float rage;
        boolean enraged;
        float time = Float.NaN;
        float flow;
        float spin;
        float emit;
        final float[] lit = new float[GEMS.length];
        final float[] flash = new float[GEMS.length + RIM.length];
        final float[] rim = new float[RIM.length];
        final float[][] embers = new float[90][];
        int next;
        final RandomSource random = RandomSource.create();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private AncientBladeBossBar() {
    }

    public static boolean isBlade(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.ancient_blade");
    }

    private static ResourceLocation tex(String name) {
        return TEXTURES.computeIfAbsent(name, n -> ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/ancient_bar/" + n + ".png"));
    }

    /** Which of the sizes (an index, and by how much each texel is enlarged) fits a screen so many pixels wide. */
    static float[] size(int pixels, double guiScale) {
        float gui = (float) (pixels / guiScale);
        float wanted = Math.min(gui - 8.0F, Mth.clamp(gui * 0.5F, 250.0F, 350.0F)) * (float) guiScale;
        int whole = Math.max(1, (int) (wanted * 1.1F / WIDTH));
        if (whole > 1) {
            return new float[]{0, whole};
        }
        for (int i = 0; i < SIZES.length; i++) {
            if (WIDTH * SIZES[i] <= wanted * 1.12F) {
                return new float[]{i, 1.0F};
            }
        }
        return new float[]{SIZES.length - 1, 1.0F};
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isBlade(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        State state = STATES.computeIfAbsent(event.getBossEvent().getId(), id -> {
            State made = new State();
            made.trail = progress;
            made.last = progress;
            return made;
        });
        if (state.gone >= 0.0F) {
            state.gone = -1.0F;
            state.since = 0.0F;
        }
        state.progress = progress;
        state.enraged = event.getBossEvent().getColor() == BossEvent.BossBarColor.RED;
        state.drawn = true;
        state.top = event.getY();
        float height = draw(event.getGuiGraphics(), state, time(event.getPartialTick().getGameTimeDeltaPartialTick(true)));
        event.setIncrement(Mth.ceil(height) + 2);
    }

    /** After the game's own bars: those whose blade is gone are still on their way out. */
    public static void onLayer(RenderGuiLayerEvent.Post event) {
        if (STATES.isEmpty() || !VanillaGuiLayers.BOSS_OVERLAY.equals(event.getName())) {
            return;
        }
        if (Minecraft.getInstance().level == null) {
            STATES.clear();
            return;
        }
        float time = time(event.getPartialTick().getGameTimeDeltaPartialTick(true));
        for (Iterator<State> it = STATES.values().iterator(); it.hasNext(); ) {
            State state = it.next();
            if (!state.drawn) {
                if (state.gone < 0.0F) {
                    state.gone = 0.0F;
                    state.dead = state.last <= 0.02F;
                }
                if (state.gone > LEAVING || Float.isNaN(state.time) || Math.abs(time - state.time) > 40.0F) {
                    it.remove();
                    continue;
                }
                draw(event.getGuiGraphics(), state, time);
            }
            state.drawn = false;
        }
    }

    private static float time(float partial) {
        Minecraft mc = Minecraft.getInstance();
        return (mc.level == null ? 0 : mc.level.getGameTime() % 100000L) + partial;
    }

    /** Where on the canvas so much of its life ends. */
    private static float along(float progress) {
        return X0 + (TIP - X0) * progress;
    }

    private static float draw(GuiGraphics g, State state, float time) {
        step(state, time);
        Minecraft mc = Minecraft.getInstance();
        float gui = (float) mc.getWindow().getGuiScale();
        float[] size = size(mc.getWindow().getWidth(), gui);
        String label = "_" + LABELS[(int) size[0]];
        String finer = "_" + LABELS[Math.max(0, (int) size[0] - 1)]; // (of what turns: so that it stays sharp)
        float px = SIZES[(int) size[0]] * size[1];          // the screen's pixels to one of the canvas
        float s = px / gui;

        float in = state.since;
        float out = Math.max(0.0F, state.gone);
        boolean leaving = state.gone >= 0.0F;
        float struck = Math.max(0.0F, 1.0F - state.hit / 9.0F) * state.hurt;
        float rage = state.rage;
        // the medallion opens, the frame is drawn out of it, the fire floods it, the dial turns in
        float open = leaving ? 1.0F - inCubic((out - 14.0F) / 18.0F) : outBack(in / 11.0F);
        float solid = leaving ? 1.0F - ease((out - 24.0F) / 9.0F) : ease(in / 6.0F);
        float drawnOut = leaving ? 1.0F - inCubic((out - 5.0F) / 17.0F) : outCubic((in - 7.0F) / 20.0F);
        float flood = leaving ? (state.dead ? 0.0F : 1.0F - ease(out / 9.0F)) : ease((in - 22.0F) / 24.0F);
        float dial = leaving ? 1.0F - ease(out / 10.0F) : ease((in - 26.0F) / 20.0F);

        // on whole pixels of the screen; a blow moves it by whole ones too
        float jx = Math.round(Mth.sin(time * 3.7F) * struck * 7.0F * px);
        float jy = Math.round(Mth.cos(time * 4.9F) * struck * 4.0F * px);
        float left = Math.round((mc.getWindow().getWidth() - WIDTH * px) / 2.0F) + jx;
        float top = Math.max(1.0F, Math.round((state.top - 10.0F) * gui)) + jy;

        g.flush();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(left / gui, top / gui, 0.0F);
        pose.scale(s, s, 1.0F);
        Matrix4f m = pose.last().pose();
        normal();
        RenderSystem.disableCull();

        float end = Mth.lerp(drawnOut, CUFF, WIDTH);
        float seam = Math.round(Math.max(CUFF, end - POINT) * px) / px;
        float shift = seam - (WIDTH - POINT);
        float most = drawnOut < 1.0F ? seam + 40.0F : TIP;
        float edge = Math.min(along(Math.min(state.progress, flood)), most);
        float lost = Math.min(along(Math.min(state.trail, flood)), most);

        // --- behind: the dial, faint toward the left
        if (dial > 0.01F) {
            dial(m, tex("dial" + finer), DIAL_X + shift, DIAL_Y, state.spin * 0.22F + (1.0F - dial) * 2.2F, 0.86F + 0.14F * dial, dial * (0.94F + 0.06F * Mth.sin(time * 0.07F)), rage, struck);
        }

        // --- the frame
        float warm = 1.0F + 0.35F * struck;
        part(m, tex("frame" + label), CUFF, drawnOut < 1.0F ? seam : WIDTH, 0.0F, warm, solid);
        if (drawnOut > 0.0F && drawnOut < 1.0F) {
            part(m, tex("frame" + label), WIDTH - POINT, WIDTH, shift, warm, solid * Mth.clamp(drawnOut * 6.0F, 0.0F, 1.0F));
        }

        // --- its life
        if (lost > edge + 0.5F) {
            lost(m, state, edge, lost);
        }
        if (edge > X0 + 0.5F) {
            fire(m, state, edge, time, rage, struck, solid);
        }

        // --- the gems: dark ones cover the fire, lit ones cover them
        float gemsSeen = seam;
        for (int i = 0; i < GEMS.length; i++) {
            float[] at = GEMS[i];
            if (at[0] + at[2] > gemsSeen) {
                continue;
            }
            if (i == 2 || i == 3) {
                piece(m, tex("front" + label), at, 1.0F, solid);
            }
            float beat = i < 2 ? rage * (0.5F + 0.5F * Mth.sin(time * 0.5F)) : 0.0F;
            piece(m, tex("lit" + label), at, 1.0F, solid * state.lit[i]);
            add();
            float glow = state.lit[i] * (0.13F + 0.05F * Mth.sin(time * 0.1F + i * 1.3F) + 0.35F * beat + 0.3F * struck);
            light(m, "glow", at[0], at[1], at[2] * 1.9F, at[3] * 1.7F, 1.0F, 0.16F + 0.12F * rage, 0.1F, glow * solid);
            flash(m, at[0], at[1], at[2] * 2.1F, state.flash[i], 1.0F, 0.5F, 0.4F);
            normal();
        }

        // --- the medallion, over the end of the groove
        medallion(pose, label, finer, state, time, open, solid, rage, struck, warm);

        embers(m, state, time);
        normal();
        pose.popPose();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        return (top - jy) / gui + HEIGHT * s - state.top;
    }

    /** Time goes on: what is remembered follows. */
    private static void step(State state, float time) {
        float dt = Float.isNaN(state.time) ? 0.0F : Mth.clamp(time - state.time, 0.0F, 3.0F);
        if (!Float.isNaN(state.time) && Math.abs(time - state.time) > 40.0F && state.gone < 0.0F) {
            state.since = 0.0F; // (not seen for a while, or behind its own intro: it comes in again)
        }
        state.time = time;
        state.since += dt;
        state.hit += dt;
        if (state.gone >= 0.0F) {
            state.gone += dt;
        }
        state.rage = Mth.clamp(state.rage + (state.enraged ? dt : -dt) / 30.0F, 0.0F, 1.0F);
        state.flow += dt * (1.0F + 1.1F * state.rage);
        state.spin += dt * (0.012F + 0.03F * state.rage) * (1.0F + 3.0F * Math.max(0.0F, 1.0F - state.hit / 12.0F));
        float progress = state.progress;
        if (state.gone >= 0.0F && state.dead) {
            progress = 0.0F;
        }
        if (progress < state.last - 1.0E-4F) {
            state.hurt = Mth.clamp((state.last - progress) * 14.0F, 0.4F, 1.0F);
            state.hit = 0.0F;
            for (int i = 0; i < 12; i++) {
                ember(state, Mth.lerp(state.random.nextFloat(), along(progress), along(state.last)), Mth.lerp(state.random.nextFloat(), TOP, BOTTOM), 1.5F);
            }
        }
        state.last = progress;
        if (progress >= state.trail) {
            state.trail = progress;
            state.trailWait = 0.0F;
        } else if ((state.trailWait += dt) > 11.0F) {
            state.trail = Math.max(progress, state.trail - (0.003F + (state.trail - progress) * 0.085F) * dt);
        }
        boolean there = state.since > 24.0F && state.gone < 0.0F;
        float reach = along(Math.min(progress, ease((state.since - 22.0F) / 24.0F)));
        for (int i = 0; i < GEMS.length + RIM.length; i++) {
            boolean rim = i >= GEMS.length;
            float[] glow = rim ? state.rim : state.lit;
            int n = rim ? i - GEMS.length : i;
            // (the rim's go out from the last quarter back to the first)
            boolean on = state.gone < 0.0F && (rim ? state.since > 9.0F + n * 3.0F && progress > n / 4.0F : reach >= GEMS[n][0] - 1.0F);
            float was = glow[n];
            glow[n] = Mth.clamp(was + (on ? dt / 6.0F : -dt / 9.0F), 0.0F, 1.0F);
            if (on && was <= 0.0F && glow[n] > 0.0F || !on && was >= 1.0F && there) {
                state.flash[i] = 1.0F;
                if (!on) {
                    float[] at = rim ? RIM[n] : GEMS[n];
                    for (int k = 0; k < 7; k++) {
                        ember(state, at[0], at[1], 1.3F);
                    }
                }
            }
            state.flash[i] = Math.max(0.0F, state.flash[i] - dt / 11.0F);
        }
        if (there && progress > 0.0F) {
            state.emit += dt * (0.5F + 0.5F * state.rage);
            while (state.emit >= 1.0F) {
                state.emit -= 1.0F;
                // most from where it ends, some off the top of the fire
                if (state.random.nextFloat() < 0.7F) {
                    ember(state, along(progress), Mth.lerp(state.random.nextFloat(), TOP, BOTTOM), 0.9F);
                } else {
                    ember(state, Mth.lerp(state.random.nextFloat(), X0 + 20.0F, along(progress)), state.random.nextBoolean() ? 90.0F : 178.0F, 0.5F);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------- the fire

    private static void fire(Matrix4f m, State state, float edge, float time, float rage, float struck, float solid) {
        float flow = state.flow;
        // the fire itself, running out from the blade
        groove(m, tex("energy"), X0, edge, -flow * 0.55F, 1.0F, false, 1.0F, 1.0F - 0.06F * rage, 1.0F - 0.25F * rage, solid);
        // darker, purple depths adrift in it
        for (int i = 0; i < 4; i++) {
            float span = TIP - X0 + 260.0F;
            float x = X0 - 130.0F + (i * span / 4.0F + flow * (0.32F + 0.07F * i)) % span;
            shade(m, x, MIDDLE + 5.0F * Mth.sin(time * 0.03F + i * 2.0F), 120.0F, edge, 0.5F * (1.0F - 0.6F * rage) * solid);
        }
        add();
        float pulse = 0.5F + 0.5F * Mth.sin(time * 0.09F);
        groove(m, tex("veins"), X0, edge, -flow * 1.35F, 0.8F, true, 1.0F, 0.9F, 0.75F + 0.25F * rage, (0.42F + 0.18F * pulse + 0.25F * rage) * solid);
        groove(m, tex("veins"), X0, edge, -flow * 2.3F + 97.0F, 1.3F, false, 1.0F, 0.75F, 0.5F, (0.2F + 0.4F * rage + 0.4F * struck) * solid);
        if (rage > 0.0F || struck > 0.0F) {
            groove(m, tex("energy"), X0, edge, -flow * 0.9F + 40.0F, 1.0F, false, 1.0F, 0.55F, 0.15F, (0.34F * rage * (0.75F + 0.25F * Mth.sin(time * 0.7F)) + 0.5F * struck) * solid);
        }
        // its red light on the metal above and below
        float glow = (0.8F + 0.2F * pulse + 0.3F * struck) * solid;
        quad(m, tex("warm"), X0, 88.0F, edge, 180.0F, 0.5F, 0.0F, 0.5F, 1.0F, 1.0F, 1.0F, 1.0F, glow, glow);
        normal();

        // where it ends it is hottest
        float full = 1.0F - Mth.clamp((edge - 1100.0F) / 22.0F, 0.0F, 1.0F);
        float from = Math.max(X0, edge - 142.0F);
        float u0 = (from - edge + 142.0F) / 142.0F;
        quad(m, tex("head"), from, TOP, edge, BOTTOM, u0, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, full * solid, full * solid);
        // (dark again by the medallion)
        line(m, X0, TOP, Math.min(edge, X0 + 190.0F), BOTTOM, 0.1F, 0.0F, 0.06F, 0.5F * solid, 0.5F * solid * (1.0F - Math.min(1.0F, (edge - X0) / 190.0F)));
        add();
        float flicker = 0.82F + 0.18F * Mth.sin(time * 0.83F) * Mth.sin(time * 0.37F + 1.0F);
        float hot = flicker * (0.35F + 0.65F * full) * solid;
        quad(m, tex("burst"), edge - 46.0F, 88.0F, edge + 46.0F, 180.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.75F * hot * full, 0.75F * hot * full);
        light(m, "glow", edge, MIDDLE, 40.0F, 42.0F, 1.0F, 0.34F, 0.16F, (0.5F + 0.5F * struck) * hot);
        light(m, "glow", edge - 2.0F, MIDDLE, 9.0F, 27.0F, 1.0F, 0.86F, 0.6F, (0.8F + 0.2F * struck) * hot * full);
        light(m, "star", edge, MIDDLE, 44.0F + 10.0F * flicker, 26.0F + 30.0F * struck, 1.0F, 0.8F, 0.55F, 0.75F * hot);
        // its red heat stands over the frame there, a thread of fire in it
        float high = (1.0F + 0.16F * Mth.sin(time * 0.41F) + 0.1F * Mth.sin(time * 0.77F) + 0.4F * rage + 0.8F * struck) * (0.4F + 0.6F * full);
        veil(m, edge - 7.0F + 3.0F * Mth.sin(time * 0.23F), 92.0F - 14.0F * high, 20.0F, 46.0F * high, 1.0F, 0.1F + 0.14F * rage, 0.12F, 0.5F * flicker * solid);
        veil(m, edge - 4.0F, 176.0F, 17.0F, 26.0F * high, 1.0F, 0.1F + 0.14F * rage, 0.12F, 0.34F * flicker * solid);
        quad(m, tex("glow"), edge - 1.2F, 104.0F - 82.0F * high, edge + 1.2F, 104.0F + 12.0F, 0.5F, 0.0F, 0.5F, 0.8F, 1.0F, 0.3F, 0.22F, 0.8F * flicker * solid, 0.8F * flicker * solid);
        normal();
    }

    /** What was just lost: pale and hot, then a dull rose, drawing in. */
    private static void lost(Matrix4f m, State state, float edge, float lost) {
        float cool = Mth.clamp(state.trailWait / 14.0F, 0.0F, 1.0F);
        groove(m, tex("energy"), edge, lost, -state.flow * 0.2F, 1.0F, false, 0.95F - 0.3F * cool, 0.9F - 0.3F * cool, 0.95F - 0.25F * cool, 0.85F);
        add();
        groove(m, tex("energy"), edge, lost, -state.flow * 0.2F, 1.0F, false, 1.0F, 0.85F, 0.75F, 0.9F - 0.55F * cool);
        light(m, "glow", lost, MIDDLE, 10.0F, 24.0F, 1.0F, 0.7F, 0.6F, 0.5F - 0.2F * cool);
        normal();
    }

    /** A stretch of the groove, its end closing to a point, filled with a strip that repeats every 288 pixels. */
    private static void groove(Matrix4f m, ResourceLocation tex, float x0, float x1, float shift, float stretch, boolean upside, float red, float green, float blue, float alpha) {
        float v0 = upside ? 0.985F : 0.015F;
        float v1 = 1.0F - v0;
        float body = Math.min(x1, X1);
        float k = 1.0F / (288.0F * stretch);
        if (body > x0) {
            quad(m, tex, x0, TOP, body, BOTTOM, (x0 + shift) * k, v0, (body + shift) * k, v1, red, green, blue, alpha, alpha);
        }
        if (x1 > X1) {
            float a = Math.max(x0, X1);
            float ha = (TIP - a) / (TIP - X1);
            float hb = (TIP - Math.min(x1, TIP)) / (TIP - X1);
            float half = (BOTTOM - TOP) / 2.0F;
            BufferBuilder out = begin(tex);
            corner(out, m, a, MIDDLE - half * ha, (a + shift) * k, Mth.lerp(0.5F - ha / 2.0F, v0, v1), red, green, blue, alpha);
            corner(out, m, a, MIDDLE + half * ha, (a + shift) * k, Mth.lerp(0.5F + ha / 2.0F, v0, v1), red, green, blue, alpha);
            corner(out, m, x1, MIDDLE + half * hb, (x1 + shift) * k, Mth.lerp(0.5F + hb / 2.0F, v0, v1), red, green, blue, alpha);
            corner(out, m, x1, MIDDLE - half * hb, (x1 + shift) * k, Mth.lerp(0.5F - hb / 2.0F, v0, v1), red, green, blue, alpha);
            end(out);
        }
    }

    /** A dark cloud in the groove, cut at its walls and where the fire ends. */
    private static void shade(Matrix4f m, float x, float y, float half, float edge, float alpha) {
        float a = Math.max(X0, x - half);
        float b = Math.min(Math.min(edge, X1), x + half);
        if (b > a) {
            float u0 = (a - x + half) / (2.0F * half);
            float u1 = (b - x + half) / (2.0F * half);
            dim();
            quad(m, tex("glow"), a, TOP, b, BOTTOM, u0, 0.5F + (TOP - y) / 76.0F, u1, 0.5F + (BOTTOM - y) / 76.0F, 1.0F, 1.0F, 1.0F, alpha, alpha);
            add();
            quad(m, tex("glow"), a, TOP, b, BOTTOM, u0, 0.5F + (TOP - y) / 76.0F, u1, 0.5F + (BOTTOM - y) / 76.0F, 0.2F, 0.02F, 0.2F, alpha, alpha);
            normal();
        }
    }

    // ------------------------------------------------------------------------------------------------- the medallion

    private static void medallion(com.mojang.blaze3d.vertex.PoseStack pose, String label, String finer, State state, float time, float open, float solid, float rage, float struck, float warm) {
        if (open <= 0.01F || solid <= 0.01F) {
            return;
        }
        pose.pushPose();
        if (open != 1.0F) {
            float k = 0.45F + 0.55F * open;
            pose.translate(MED_X, MED_Y, 0.0F);
            pose.scale(k, k, 1.0F);
            pose.translate(-MED_X, -MED_Y, 0.0F);
        }
        Matrix4f m = pose.last().pose();
        part(m, tex("frame" + label), 0.0F, CUFF, 0.0F, warm, solid);
        piece(m, tex("front" + label), new float[]{255.0F, 134.0F, 16.0F, 22.0F}, 1.0F, solid);
        add();
        float breath = 0.5F + 0.5F * Mth.sin(time * 0.08F);
        light(m, "glow", MED_X, MED_Y, 74.0F, 74.0F, 1.0F, 0.5F - 0.28F * rage, 0.16F, (0.1F + 0.08F * breath + 0.3F * rage + 0.4F * struck) * solid);
        turned(m, tex("ring" + finer), MED_X, MED_Y, 74.0F, state.spin + (1.0F - open) * 2.5F, 1.0F, 1.0F - 0.35F * rage, 1.0F - 0.6F * rage, (1.0F + 0.5F * struck) * solid);
        turned(m, tex("swirl" + finer), MED_X, MED_Y, 74.0F, -state.spin * 2.6F, 1.0F, 1.0F - 0.3F * rage, 1.0F - 0.5F * rage, (0.75F + 0.25F * breath) * solid);
        // the cold light about the blade (hot, in the second phase)
        for (int i = 0; i < 5; i++) {
            float k = i / 4.0F;
            float size = 15.0F + 3.0F * Mth.sin(time * 0.1F - i * 0.9F);
            light(m, "glow", Mth.lerp(k, 92.0F, 143.0F), Mth.lerp(k, 187.0F, 133.0F), size, size, 0.25F + 0.75F * rage, 0.6F - 0.25F * rage, 1.0F - 0.85F * rage, (0.3F + 0.14F * breath) * solid);
        }
        normal();
        sword(m, tex("sword" + label), 40.0F, 40.0F, 240.0F, 232.0F, solid);
        add();
        if (rage > 0.0F) {
            tinted(m, tex("sword" + label), 40.0F, 40.0F, 240.0F, 232.0F, 1.0F, 0.3F, 0.08F, rage * (0.4F + 0.15F * Mth.sin(time * 0.4F)) * solid);
        }
        glint(m, tex("sword" + label), time, solid);
        float since = Mth.frac(time / 84.0F) * 84.0F;
        float spark = Mth.clamp(1.0F - Math.abs(since - 19.0F) / 7.0F, 0.0F, 1.0F);
        light(m, "star", 89.0F, 190.0F, 24.0F * spark + 1.0F, 24.0F * spark + 1.0F, 0.8F, 0.95F, 1.0F, spark * solid);
        for (int i = 0; i < RIM.length; i++) {
            float[] at = RIM[i];
            normal();
            piece(m, tex("lit" + label), at, 1.0F, solid * state.rim[i]);
            add();
            light(m, "glow", at[0], at[1], at[2] * 1.9F, at[3] * 1.9F, 1.0F, 0.62F - 0.35F * rage, 0.28F - 0.2F * rage, state.rim[i] * (0.24F + 0.1F * breath + 0.3F * rage + 0.4F * struck) * solid);
            flash(m, at[0], at[1], at[2] * 3.0F, state.flash[GEMS.length + i], 1.0F, 0.8F, 0.45F);
        }
        normal();
        pose.popPose();
    }

    private static void sword(Matrix4f m, ResourceLocation tex, float x0, float y0, float x1, float y1, float alpha) {
        quad(m, tex, x0, y0, x1, y1, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, alpha, alpha);
    }

    private static void tinted(Matrix4f m, ResourceLocation tex, float x0, float y0, float x1, float y1, float red, float green, float blue, float alpha) {
        quad(m, tex, x0, y0, x1, y1, 0.0F, 0.0F, 1.0F, 1.0F, red, green, blue, alpha, alpha);
    }

    /** A band of light runs down the blade from the hilt to its point: the picture of the sword again, only where the band is. */
    private static void glint(Matrix4f m, ResourceLocation tex, float time, float solid) {
        float since = Mth.frac(time / 84.0F) * 84.0F;
        if (since > 24.0F) {
            return;
        }
        float at = Mth.lerp(ease(since / 22.0F), -0.15F, 1.1F);
        // from the pommel to the point, and across
        float ax = 192.0F;
        float ay = 84.0F;
        float dx = 86.0F - ax;
        float dy = 192.0F - ay;
        float nx = 0.72F * 46.0F;
        float ny = 0.7F * 46.0F;
        float band = 0.13F;
        for (int half = 0; half < 2; half++) {
            float k0 = at + (half == 0 ? -band : 0.0F);
            float k1 = at + (half == 0 ? 0.0F : band);
            float a0 = half == 0 ? 0.0F : 0.95F * solid;
            float a1 = half == 0 ? 0.95F * solid : 0.0F;
            float[][] p = {{ax + dx * k0 - nx, ay + dy * k0 - ny, a0}, {ax + dx * k1 - nx, ay + dy * k1 - ny, a1}, {ax + dx * k1 + nx, ay + dy * k1 + ny, a1}, {ax + dx * k0 + nx, ay + dy * k0 + ny, a0}};
            BufferBuilder out = begin(tex);
            for (float[] c : p) {
                corner(out, m, c[0], c[1], (c[0] - 40.0F) / 200.0F, (c[1] - 40.0F) / 192.0F, 0.9F, 1.0F, 1.0F, c[2]);
            }
            end(out);
        }
    }

    /** The dial, turned; it is faint where it goes off to the left, as if it went into the dark. */
    private static void dial(Matrix4f m, ResourceLocation tex, float cx, float cy, float angle, float grow, float alpha, float rage, float struck) {
        int n = 32;
        for (int pass = 0; pass < (rage > 0.0F || struck > 0.0F ? 2 : 1); pass++) {
            float a = pass == 0 ? alpha : alpha * Math.min(1.0F, 0.5F * rage + 0.6F * struck);
            if (pass == 1) {
                add();
            }
            BufferBuilder out = begin(tex);
            for (int i = 0; i < n; i++) {
                float b0 = Mth.TWO_PI * i / n;
                float b1 = Mth.TWO_PI * (i + 1) / n;
                for (int k = 0; k < 4; k++) {
                    float b = k == 0 || k == 3 ? b1 : b0;
                    float r = k < 2 ? 118.0F : 58.0F;
                    float x = Mth.cos(b);
                    float y = Mth.sin(b);
                    float u = Mth.cos(b - angle);
                    float v = Mth.sin(b - angle);
                    float seen = a * (0.1F + 0.9F * ease(x * 0.8F + 0.72F));
                    corner(out, m, cx + x * r * grow, cy + y * r * grow, 0.5F + u * r / 236.0F, 0.5F + v * r / 236.0F, 1.0F, pass == 0 ? 1.0F - 0.3F * rage : 0.5F, pass == 0 ? 1.0F - 0.5F * rage : 0.2F, seen);
                }
            }
            end(out);
        }
        normal();
    }

    // ------------------------------------------------------------------------------------------------- embers

    private static void ember(State state, float x, float y, float force) {
        RandomSource r = state.random;
        float angle = (float) (-Math.PI * (0.1F + 0.8F * r.nextFloat()));
        float speed = (1.2F + 3.2F * r.nextFloat()) * force;
        state.embers[state.next] = new float[]{x, y, Mth.cos(angle) * speed, Mth.sin(angle) * speed, state.time, 14.0F + 18.0F * r.nextFloat(), 1.0F + r.nextFloat() * 1.6F};
        state.next = (state.next + 1) % state.embers.length;
    }

    private static void embers(Matrix4f m, State state, float time) {
        add();
        for (int i = 0; i < state.embers.length; i++) {
            float[] e = state.embers[i];
            if (e == null) {
                continue;
            }
            float age = time - e[4];
            if (age < 0.0F || age > e[5]) {
                state.embers[i] = null;
                continue;
            }
            float k = age / e[5];
            // thrown up, slowed by the air, falling, blown about
            float slow = (1.0F - (float) Math.exp(-age * 0.09F)) / 0.09F;
            float x = e[0] + e[2] * slow + 3.0F * Mth.sin(age * 0.3F + i);
            float y = e[1] + e[3] * slow + 0.055F * age * age;
            float vx = e[2] * (float) Math.exp(-age * 0.09F);
            float vy = e[3] * (float) Math.exp(-age * 0.09F) + 0.11F * age;
            float fast = Mth.sqrt(vx * vx + vy * vy) + 1.0E-3F;
            float size = e[6] * (1.0F - k * k);
            veil(m, x, y, size * 6.0F, size * 6.0F, 1.0F, 0.14F, 0.08F, 0.5F * (1.0F - k));
            // the spark itself, long as it is fast
            float long_ = size * (1.6F + fast * 0.7F);
            float ux = vx / fast;
            float uy = vy / fast;
            BufferBuilder out = begin(tex("glow"));
            float a = 1.0F - k * k;
            float green = 0.85F - 0.45F * k;
            corner(out, m, x - ux * long_ - uy * size * 1.5F, y - uy * long_ + ux * size * 1.5F, 0.0F, 0.0F, 1.0F, green, 0.6F - 0.4F * k, a);
            corner(out, m, x - ux * long_ + uy * size * 1.5F, y - uy * long_ - ux * size * 1.5F, 0.0F, 1.0F, 1.0F, green, 0.6F - 0.4F * k, a);
            corner(out, m, x + ux * long_ + uy * size * 1.5F, y + uy * long_ - ux * size * 1.5F, 1.0F, 1.0F, 1.0F, green, 0.6F - 0.4F * k, a);
            corner(out, m, x + ux * long_ - uy * size * 1.5F, y + uy * long_ + ux * size * 1.5F, 1.0F, 0.0F, 1.0F, green, 0.6F - 0.4F * k, a);
            end(out);
        }
    }

    // ------------------------------------------------------------------------------------------------- pieces

    /** A stretch of the canvas in its place (or {@code off} from it). */
    private static void part(Matrix4f m, ResourceLocation tex, float x0, float x1, float off, float warm, float alpha) {
        if (x1 > x0) {
            quad(m, tex, x0 + off, 0.0F, x1 + off, HEIGHT, x0 / WIDTH, 0.0F, x1 / WIDTH, 1.0F, warm, warm, warm, alpha, alpha);
        }
    }

    /** What the canvas has about a place. */
    private static void piece(Matrix4f m, ResourceLocation tex, float[] at, float warm, float alpha) {
        float x0 = at[0] - at[2];
        float y0 = at[1] - at[3];
        float x1 = at[0] + at[2];
        float y1 = at[1] + at[3];
        quad(m, tex, x0, y0, x1, y1, x0 / WIDTH, y0 / HEIGHT, x1 / WIDTH, y1 / HEIGHT, warm, warm, warm, alpha, alpha);
    }

    private static void light(Matrix4f m, String name, float x, float y, float halfW, float halfH, float red, float green, float blue, float alpha) {
        quad(m, tex(name), x - halfW, y - halfH, x + halfW, y + halfH, 0.0F, 0.0F, 1.0F, 1.0F, red, green, blue, alpha, alpha);
    }

    /** A light laid over what is there, not added to it: red stays red against a bright sky. Leaves the adding of light on. */
    private static void veil(Matrix4f m, float x, float y, float halfW, float halfH, float red, float green, float blue, float alpha) {
        dim();
        light(m, "glow", x, y, halfW, halfH, 1.0F, 1.0F, 1.0F, alpha);
        add();
        light(m, "glow", x, y, halfW, halfH, red, green, blue, alpha);
    }

    private static void flash(Matrix4f m, float x, float y, float size, float left, float red, float green, float blue) {
        if (left > 0.0F) {
            float grow = size * (1.0F + 1.4F * outCubic(1.0F - left));
            light(m, "glow", x, y, grow, grow, red, green, blue, left * left);
            light(m, "star", x, y, grow * 1.4F, grow * 1.4F, 1.0F, 0.9F, 0.8F, left * left);
        }
    }

    private static void line(Matrix4f m, float x0, float y0, float x1, float y1, float red, float green, float blue, float a0, float a1) {
        if (x1 > x0) {
            quad(m, tex("glow"), x0, y0, x1, y1, 0.5F, 0.5F, 0.5F, 0.5F, red, green, blue, a0, a1);
        }
    }

    private static void turned(Matrix4f m, ResourceLocation tex, float cx, float cy, float half, float angle, float red, float green, float blue, float alpha) {
        float c = Mth.cos(angle) * half;
        float s = Mth.sin(angle) * half;
        BufferBuilder out = begin(tex);
        corner(out, m, cx - c + s, cy - s - c, 0.0F, 0.0F, red, green, blue, alpha);
        corner(out, m, cx - c - s, cy - s + c, 0.0F, 1.0F, red, green, blue, alpha);
        corner(out, m, cx + c - s, cy + s + c, 1.0F, 1.0F, red, green, blue, alpha);
        corner(out, m, cx + c + s, cy + s - c, 1.0F, 0.0F, red, green, blue, alpha);
        end(out);
    }

    private static void quad(Matrix4f m, ResourceLocation tex, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float red, float green, float blue, float a0, float a1) {
        if (a0 <= 0.004F && a1 <= 0.004F || x1 <= x0) {
            return;
        }
        BufferBuilder out = begin(tex);
        corner(out, m, x0, y0, u0, v0, red, green, blue, a0);
        corner(out, m, x0, y1, u0, v1, red, green, blue, a0);
        corner(out, m, x1, y1, u1, v1, red, green, blue, a1);
        corner(out, m, x1, y0, u1, v0, red, green, blue, a1);
        end(out);
    }

    private static BufferBuilder begin(ResourceLocation tex) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static void corner(BufferBuilder out, Matrix4f m, float x, float y, float u, float v, float red, float green, float blue, float alpha) {
        if (adding) {
            red *= alpha;
            green *= alpha;
            blue *= alpha;
            alpha = 1.0F;
        }
        out.addVertex(m, x, y, 0.0F).setUv(u, v).setColor(Mth.clamp(red, 0.0F, 1.0F), Mth.clamp(green, 0.0F, 1.0F), Mth.clamp(blue, 0.0F, 1.0F), Mth.clamp(alpha, 0.0F, 1.0F));
    }

    private static void end(BufferBuilder out) {
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    /** Light added as it is: the pictures of it are opaque, on black, and its strength is in its colour, for the shader drops what is hardly opaque. */
    private static void add() {
        adding = true;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
    }

    /** What is drawn takes light away. */
    private static void dim() {
        adding = true;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
    }

    private static void normal() {
        adding = false;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float outCubic(float x) {
        x = 1.0F - Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - x * x * x;
    }

    private static float inCubic(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * x;
    }

    private static float outBack(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.7F * x * x * x + 1.7F * x * x;
    }
}
