package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.sound.BossMusicController;
import com.marco.otherside.entity.AgentB75Entity;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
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
 * The Agent B-75's health bar. 1.100.0: redone after the user's picture: a frame of riveted steel with its face in it, ten cells of
 * red light in a row (each a tenth of its life, going out from the right), its life in numbers on the plate below and its name
 * above. The light breathes with its theme; a blow shakes the frame, whitens what was lost, and a cell that empties bursts. Once it
 * burns, the cells run hot, its eyes flare and sparks jump along the steel. As it first appears the frame is drawn out from the
 * face, its eyes light and the cells fill one after another.
 * Textures: {@code tools/agent_bar_1100.py} (the places here are in its frame's pixels).
 */
public final class AgentBossBar {

    private static final ResourceLocation FRAME = tex("frame");
    private static final ResourceLocation CELLS = tex("cells");
    private static final ResourceLocation GLOW = tex("glow");

    private static final float WIDTH = 1168.0F;
    private static final float HEIGHT = 226.0F;
    /** How far over the frame the title reaches. */
    private static final float OVER = 44.0F;
    private static final int COUNT = 10;
    private static final float CELL_X = 218.0F;
    private static final float CELL_Y = 76.0F;
    private static final float PITCH = 90.55F;
    private static final float CELL_W = 87.0F;
    private static final float CELL_H = 68.0F;
    /** Where the picture of the cells is laid. */
    private static final float CELLS_X = 214.0F;
    private static final float CELLS_Y = 72.0F;
    private static final float CELLS_W = 910.0F;
    private static final float CELLS_H = 76.0F;
    /** The end of the face's own frame. */
    private static final float FACE = 210.0F;
    private static final float TITLE_X = 584.0F;
    private static final float TITLE_Y = 5.0F;
    private static final float PLATE_X = 668.0F;
    private static final float PLATE_Y = 184.0F;
    private static final float[][] EYES = {{78.0F, 111.0F}, {142.0F, 111.0F}};
    /** The lit slits of the frame: x, y, how wide, how high. */
    private static final float[][] SLITS = {{112, 20, 40, 10}, {112, 205, 40, 10}, {17, 111, 10, 34}, {277, 52, 56, 10}, {277, 167, 56, 10}, {1055, 52, 56, 10}, {1055, 167, 56, 10}, {1150, 111, 10, 34},
            {367, 188, 14, 8}, {972, 188, 14, 8}};
    /** Vanilla's first boss bar goes this far down the screen. */
    private static final int FIRST_BAR_Y = 12;

    private static final class State {
        float since;
        float trail;
        float trailWait;
        float last;
        float hit = 100.0F;
        float hurt;
        float burning;
        float lastTime = Float.NaN;
        final float[] out = new float[COUNT];
        final float[][] sparks = new float[48][];
        int next;
        /** The intro brought its name. */
        boolean named;
    }

    /** When the intro last had the name on its way here (it is not drawn in again then). */
    private static long brought = Long.MIN_VALUE / 2;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private AgentBossBar() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/agent_bar/" + name + ".png");
    }

    public static boolean isAgent(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.agent_b75");
    }

    /** How many cells hold any light with so much of its life left. */
    public static int cells(float progress) {
        return progress <= 0.0F ? 0 : Math.min(COUNT, Mth.ceil(progress * COUNT - 1.0E-4F));
    }

    private static float scale(int screen) {
        return Math.min(screen - 8.0F, Mth.clamp(screen * 0.5F, 250.0F, 345.0F)) / WIDTH;
    }

    private static float top(int barY) {
        return barY - 10.0F;
    }

    /** Where its name is above the bar, for the first bar on a screen {@code screenWidth} wide: {cx, cy, w, h} (the intro's title goes there). */
    public static float[] titleRect(int screenWidth) {
        float s = scale(screenWidth);
        CutsceneKind kind = CutsceneKind.AGENT_B75;
        float w = 400.0F * s;
        return new float[]{screenWidth / 2.0F + (TITLE_X - WIDTH / 2.0F) * s, top(FIRST_BAR_Y) + (OVER + TITLE_Y) * s, w, w * kind.titleHeight / kind.titleWidth};
    }

    /** The name as the intro brings it to the bar: {@code screen} wide were the screen for it to have this size. */
    static void arrive(GuiGraphics g, float cx, float cy, float screen, float alpha, long time) {
        brought = time;
        boolean pt = portuguese();
        float s = scale(g.guiWidth()) * screen / g.guiWidth();
        float w = (pt ? 420.0F : 384.0F) * s;
        g.flush();
        normal();
        strip(g.pose().last().pose(), tex(pt ? "title_pt" : "title_en"), cx - w / 2.0F, cy - 49.0F * s, cx + w / 2.0F, cy + 49.0F * s, 1.0F, 1.0F, 1.0F, alpha);
    }

    private static boolean portuguese() {
        return Component.translatable("bossbar.otherside.lettering").getString().equals("pt");
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isAgent(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float time = (mc.level == null ? 0 : mc.level.getGameTime() % 100000L) + partial;
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        boolean enraged = event.getBossEvent().getColor() == BossEvent.BossBarColor.RED;
        float beat = BossMusicController.agentBeat(mc.level == null ? 0.0F : mc.level.getGameTime() + partial, partial);
        State state = STATES.computeIfAbsent(event.getBossEvent().getId(), id -> {
            State made = new State();
            made.trail = progress;
            made.last = progress;
            java.util.Arrays.fill(made.out, 100.0F);
            return made;
        });
        float dt = Float.isNaN(state.lastTime) ? 0.0F : Mth.clamp(time - state.lastTime, 0.0F, 3.0F);
        if (!Float.isNaN(state.lastTime) && Math.abs(time - state.lastTime) > 40.0F) {
            state.since = 0.0F; // (not seen for a while: it comes in again)
        }
        state.lastTime = time;
        state.named |= state.since < 5.0F && mc.level != null && Math.abs(mc.level.getGameTime() - brought) < 60L;
        state.since += dt;
        state.hit += dt;
        state.burning = Mth.clamp(state.burning + (enraged ? dt : -dt) / 30.0F, 0.0F, 1.0F);
        if (progress < state.last - 1.0E-4F) {
            state.hurt = Mth.clamp((state.last - progress) * 14.0F, 0.35F, 1.0F);
            state.hit = 0.0F;
            for (int i = 0; i < 6; i++) {
                spark(state, along(progress), CELL_Y + CELL_H * (float) Math.random(), time, 1.0F);
            }
            for (int i = cells(progress); i < cells(state.last); i++) {
                state.out[i] = 0.0F;
                for (int k = 0; k < 9; k++) {
                    spark(state, CELL_X + PITCH * i + CELL_W * (float) Math.random(), CELL_Y + CELL_H * (float) Math.random(), time, 1.6F);
                }
            }
        }
        state.last = progress;
        if (progress >= state.trail) {
            state.trail = progress;
            state.trailWait = 0.0F;
        } else if ((state.trailWait += dt) > 12.0F) {
            state.trail = Math.max(progress, state.trail - (0.004F + (state.trail - progress) * 0.09F) * dt);
        }

        int screen = g.guiWidth();
        float s = scale(screen);
        float struck = Math.max(0.0F, 1.0F - state.hit / 8.0F) * state.hurt;
        float burn = state.burning;
        float open = outCubic(state.since / 18.0F);
        float solid = Mth.clamp(state.since / 6.0F, 0.0F, 1.0F);
        // (a machine: it jolts by whole steps)
        float jolt = struck > 0.05F ? Math.round(Mth.sin(time * 4.1F) * struck * 2.0F) * 4.0F : 0.0F;
        float top = top(event.getY());

        var pose = g.pose();
        pose.pushPose();
        pose.translate(screen / 2.0F - WIDTH / 2.0F * s + jolt * s, top + OVER * s - jolt * 0.4F * s, 0.0F);
        pose.scale(s, s, 1.0F);
        Matrix4f m = pose.last().pose();
        normal();

        float end = Mth.lerp(open, FACE, WIDTH);
        // behind the cells, where there is no light
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        float back = Math.min(end - 40.0F, CELLS_X + CELLS_W);
        if (back > CELLS_X) {
            quad(vc, m, CELLS_X, CELLS_Y, back, CELLS_Y + CELLS_H, 0xF0160E14, 0xF00B070B);
        }
        g.flush();
        normal();

        float filled = Mth.clamp((state.since - 16.0F) / 22.0F, 0.0F, 1.0F);
        float shown = Math.min(progress, filled);
        float lost = Math.min(state.trail, filled);
        float hot = 1.0F + 0.16F * beat + 0.12F * burn + struck * 0.25F;
        for (int i = 0; i < COUNT; i++) {
            float x0 = CELL_X + PITCH * i;
            float x1 = x0 + CELL_W;
            if (x1 > back) {
                break;
            }
            float has = Mth.clamp(shown * COUNT - i, 0.0F, 1.0F);
            float had = Mth.clamp(lost * COUNT - i, 0.0F, 1.0F);
            float cut = x0 - 1.0F + (CELL_W + 2.0F) * has;
            float was = x0 - 1.0F + (CELL_W + 2.0F) * had;
            // an empty cell: its glass, dark
            cell(m, x0 - 1.0F, x1 + 1.0F, 0.26F, 0.2F, 0.24F, 1.0F);
            if (was > cut) {
                float cool = Mth.clamp(state.trailWait / 12.0F, 0.0F, 1.0F);
                add();
                cell(m, cut, was, 1.0F, 1.0F, 1.0F, 1.0F);
                cell(m, cut, was, 1.0F, 1.0F, 1.0F, 1.0F - cool * 0.5F);
                normal();
            }
            if (has > 0.0F) {
                // a wave of light runs along them
                float wave = 0.12F * Mth.sin(time * 0.13F - i * 0.7F);
                float lit = 0.9F + wave;
                cell(m, x0 - 1.0F, cut, lit, lit, lit, 1.0F);
                add();
                float more = (hot - 1.0F) + Math.max(0.0F, wave) * 0.6F;
                cell(m, x0 - 1.0F, cut, 1.0F, 1.0F, 1.0F, more);
                if (burn > 0.0F) {
                    // (burning: towards orange)
                    float flick = 0.75F + 0.25F * Mth.sin(time * 0.9F + i * 2.1F);
                    strip(m, GLOW, x0 - 20.0F, CELL_Y - 16.0F, cut + 20.0F, CELL_Y + CELL_H + 16.0F, 1.0F, 0.45F, 0.1F, 0.3F * burn * flick);
                }
                if (has < 1.0F || i == cells(shown) - 1) {
                    // where its life ends, white
                    strip(m, GLOW, cut - 16.0F, CELL_Y - 8.0F, cut + 10.0F, CELL_Y + CELL_H + 8.0F, 1.0F, 0.75F, 0.65F, 0.55F + 0.3F * beat);
                }
                normal();
            }
            state.out[i] += dt;
            float dying = state.out[i] / 12.0F;
            if (dying < 1.0F) {
                add();
                float grow = 30.0F + 90.0F * outCubic(dying);
                strip(m, GLOW, x0 - grow, CELL_Y - grow * 0.6F, x1 + grow, CELL_Y + CELL_H + grow * 0.6F, 1.0F, 0.6F, 0.5F, (1.0F - dying) * (1.0F - dying));
                normal();
            }
        }

        // the steel, drawn out from the face
        float warm = 1.0F + struck * 0.3F;
        float seam = Math.max(FACE, end - 46.0F);
        part(m, FRAME, 0.0F, Math.min(seam, WIDTH - 46.0F), 0.0F, HEIGHT, 0.0F, warm, solid);
        if (open < 1.0F) {
            part(m, FRAME, WIDTH - 46.0F, WIDTH, 0.0F, HEIGHT, seam - (WIDTH - 46.0F), warm, solid);
        } else {
            part(m, FRAME, WIDTH - 46.0F, WIDTH, 0.0F, HEIGHT, 0.0F, warm, solid);
        }
        add();
        float slit = (0.12F + 0.3F * beat + 0.3F * burn + 0.5F * struck) * solid;
        for (float[] at : SLITS) {
            if (at[0] < end - 30.0F) {
                strip(m, GLOW, at[0] - at[2] * 1.2F, at[1] - at[3] * 1.8F, at[0] + at[2] * 1.2F, at[1] + at[3] * 1.8F, 1.0F, 0.25F + 0.2F * burn, 0.15F, slit);
            }
        }
        // its eyes: they light as it wakes, and flare as it is struck
        float eyes = Mth.clamp((state.since - 6.0F) / 5.0F, 0.0F, 1.0F) * (0.55F + 0.25F * beat + 0.4F * burn + 0.6F * struck);
        for (float[] eye : EYES) {
            strip(m, GLOW, eye[0] - 46.0F, eye[1] - 26.0F, eye[0] + 46.0F, eye[1] + 26.0F, 1.0F, 0.2F + 0.15F * burn, 0.12F, eyes);
            strip(m, GLOW, eye[0] - 20.0F, eye[1] - 13.0F, eye[0] + 20.0F, eye[1] + 13.0F, 1.0F, 0.75F, 0.65F, eyes * 0.8F);
            if (burn > 0.0F) {
                strip(m, GLOW, eye[0] - 90.0F, eye[1] - 5.0F, eye[0] + 90.0F, eye[1] + 5.0F, 1.0F, 0.35F, 0.15F, 0.6F * burn * (0.7F + 0.3F * Mth.sin(time * 0.8F)));
            }
        }
        if (burn > 0.0F && Math.random() < 0.05F * burn) {
            spark(state, FACE + (WIDTH - FACE) * (float) Math.random(), Math.random() < 0.5D ? 56.0F : 160.0F, time, 0.8F);
        }
        for (int i = 0; i < state.sparks.length; i++) {
            float[] e = state.sparks[i];
            if (e == null) {
                continue;
            }
            float age = time - e[4];
            if (age > e[5] || age < 0.0F) {
                state.sparks[i] = null;
                continue;
            }
            float k = age / e[5];
            float x = e[0] + e[2] * age;
            float y = e[1] + e[3] * age + 0.3F * age * age;
            float size = 4.5F * (1.0F - k);
            strip(m, GLOW, x - size * 3.0F, y - size * 3.0F, x + size * 3.0F, y + size * 3.0F, 1.0F, 0.4F, 0.2F, 0.6F * (1.0F - k));
            strip(m, GLOW, x - size, y - size, x + size, y + size, 1.0F, 0.9F, 0.8F, 1.0F - k * k);
        }
        normal();

        // its name; struck, it splits for a moment into its colours
        float words = state.named ? 1.0F : Mth.clamp((state.since - 20.0F) / 10.0F, 0.0F, 1.0F);
        if (words > 0.0F) {
            boolean pt = portuguese();
            ResourceLocation title = tex(pt ? "title_pt" : "title_en");
            float tw = pt ? 420.0F : 384.0F;
            float x0 = TITLE_X - tw / 2.0F;
            float y0 = TITLE_Y - 49.0F;
            float tear = struck > 0.1F ? Math.round(Mth.sin(time * 7.0F) * 2.0F) * 3.0F * struck : 0.0F;
            int bands = 7;
            for (int i = 0; i < bands; i++) {
                float a = i / (float) bands;
                float b = (i + 1) / (float) bands;
                float off = (i * 5 + (int) (time * 0.9F)) % 3 == 0 ? tear * 2.0F : 0.0F;
                // (it comes in as lines of a screen)
                float in = Mth.clamp(words * 2.0F - a, 0.0F, 1.0F);
                strip(m, title, x0 + off + (1.0F - in) * (i % 2 == 0 ? 60.0F : -60.0F), y0 + 98.0F * a, x0 + off + tw + (1.0F - in) * (i % 2 == 0 ? 60.0F : -60.0F), y0 + 98.0F * b, 0.0F, a, 1.0F, b,
                        1.0F, 1.0F, 1.0F, in);
            }
            add();
            strip(m, title, x0, y0, x0 + tw, y0 + 98.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.6F + 0.2F * burn, 0.4F, (0.1F + 0.35F * beat + 0.2F * burn) * words);
            normal();
        }
        pose.popPose();

        // its life in numbers, on the plate
        float text = Mth.clamp((state.since - 26.0F) / 8.0F, 0.0F, 1.0F);
        if (text > 0.05F) {
            float max = 380.0F;
            if (mc.level != null && mc.player != null) {
                AgentB75Entity near = mc.level.getEntitiesOfClass(AgentB75Entity.class, mc.player.getBoundingBox().inflate(96.0D)).stream()
                        .min(java.util.Comparator.comparingDouble(e -> Math.abs(e.getHealth() / e.getMaxHealth() - progress))).orElse(null);
                if (near != null) {
                    max = near.getMaxHealth();
                }
            }
            String numbers = Component.translatable("bossbar.otherside.agent_life", String.format(java.util.Locale.ROOT, "%,d", Mth.ceil(max * progress)), String.format(java.util.Locale.ROOT, "%,d", Math.round(max))).getString();
            // (on whole pixels of the screen, or its strokes come out uneven)
            float gui = (float) mc.getWindow().getGuiScale();
            float k = Math.max(1.0F, Math.round(3.0F * s * gui)) / gui;
            pose.pushPose();
            float w = mc.font.width(numbers) * k;
            float x = Math.round((screen / 2.0F + (PLATE_X - WIDTH / 2.0F) * s - w / 2.0F) * gui) / gui;
            float y = Math.round((top + (OVER + PLATE_Y) * s - 3.5F * k) * gui) / gui;
            pose.translate(x + jolt * s, y, 0.0F);
            pose.scale(k, k, 1.0F);
            int tone = (int) (255 * text) << 24 | (struck > 0.2F ? 0xFF9080 : 0xF4F0F0);
            g.drawString(mc.font, numbers, 0, 0, tone, false);
            pose.popPose();
        }
        RenderSystem.disableBlend();
        event.setIncrement(Math.round(top + (OVER + HEIGHT) * s - event.getY()) + 8);
    }

    /** Where on the frame so much of its life ends. */
    private static float along(float progress) {
        float at = progress * COUNT;
        int cell = Math.min(COUNT - 1, (int) at);
        return CELL_X + PITCH * cell + CELL_W * (at - cell);
    }

    private static void spark(State state, float x, float y, float time, float power) {
        state.sparks[state.next] = new float[]{x, y, (float) (Math.random() - 0.5D) * 9.0F * power, (-1.0F - (float) Math.random() * 4.0F) * power, time, 10.0F + (float) Math.random() * 12.0F};
        state.next = (state.next + 1) % state.sparks.length;
    }

    /** A slice of the picture of the cells, in its place. */
    private static void cell(Matrix4f m, float x0, float x1, float red, float green, float blue, float alpha) {
        if (x1 <= x0) {
            return;
        }
        strip(m, CELLS, x0, CELLS_Y, x1, CELLS_Y + CELLS_H, (x0 - CELLS_X) / CELLS_W, 0.0F, (x1 - CELLS_X) / CELLS_W, 1.0F, red, green, blue, alpha);
    }

    private static void part(Matrix4f m, ResourceLocation tex, float x0, float x1, float y0, float y1, float off, float warm, float alpha) {
        if (x1 > x0) {
            strip(m, tex, x0 + off, y0, x1 + off, y1, x0 / WIDTH, y0 / HEIGHT, x1 / WIDTH, y1 / HEIGHT, warm, warm, warm, alpha);
        }
    }

    private static void strip(Matrix4f m, ResourceLocation tex, float x0, float y0, float x1, float y1, float red, float green, float blue, float alpha) {
        strip(m, tex, x0, y0, x1, y1, 0.0F, 0.0F, 1.0F, 1.0F, red, green, blue, alpha);
    }

    private static void strip(Matrix4f m, ResourceLocation tex, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float red, float green, float blue, float alpha) {
        alpha = Mth.clamp(alpha, 0.0F, 1.0F);
        if (alpha <= 0.004F) {
            return;
        }
        red = Mth.clamp(red, 0.0F, 1.0F);
        green = Mth.clamp(green, 0.0F, 1.0F);
        blue = Mth.clamp(blue, 0.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.enableBlend();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        out.addVertex(m, x0, y0, 0.0F).setUv(u0, v0).setColor(red, green, blue, alpha);
        out.addVertex(m, x0, y1, 0.0F).setUv(u0, v1).setColor(red, green, blue, alpha);
        out.addVertex(m, x1, y1, 0.0F).setUv(u1, v1).setColor(red, green, blue, alpha);
        out.addVertex(m, x1, y0, 0.0F).setUv(u1, v0).setColor(red, green, blue, alpha);
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int top, int bottom) {
        vc.addVertex(m, x0, y0, 0.0F).setColor(top);
        vc.addVertex(m, x0, y1, 0.0F).setColor(bottom);
        vc.addVertex(m, x1, y1, 0.0F).setColor(bottom);
        vc.addVertex(m, x1, y0, 0.0F).setColor(top);
    }

    private static void add() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }

    private static void normal() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static float outCubic(float k) {
        k = 1.0F - Mth.clamp(k, 0.0F, 1.0F);
        return 1.0F - k * k * k;
    }
}
