package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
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
 * 1.99.0: the Dune Guardian's health bar, after the user's picture: carved sandstone between a medallion of Anubis and one of
 * the ankh and the scarab, her name in gold on it. Her life is molten gold in the groove, its threads running on, brightest where
 * it ends; what was just lost glows a moment and cools; a blow shakes the bar, spills embers and makes the medallions ring. Three
 * orbs tell the thirds of her life that are left: each goes out in a flash. Sand blows round it all, and when she burns the gold
 * turns to fire and the eye of Horus blazes. As it first appears the medallions slide apart, the stone is drawn out between
 * them, the orbs light one by one and the gold pours in.
 * Textures: {@code tools/dune_199_assets.py} (the places here are in its frame's pixels).
 */
public final class DuneBossBar {

    private static final ResourceLocation FRAME = tex("frame");
    private static final ResourceLocation ANUBIS = tex("anubis");
    private static final ResourceLocation SCARAB = tex("scarab");
    private static final ResourceLocation ORB = tex("orb");
    private static final ResourceLocation MOLTEN = tex("molten");
    private static final ResourceLocation SAND = tex("sand");
    private static final ResourceLocation GLOW = tex("glow");

    private static final float WIDTH = 1230.0F;
    private static final float HEIGHT = 264.0F;
    private static final float GROOVE_X0 = 214.0F;
    private static final float GROOVE_X1 = 1062.0F;
    private static final float GROOVE_Y0 = 129.0F;
    private static final float GROOVE_Y1 = 172.0F;
    /** The middles of the medallions, of the eye of Horus and of the orbs. */
    private static final float[] LEFT = {132.0F, 144.0F};
    private static final float[] RIGHT = {1144.0F, 146.0F};
    private static final float[] EYE = {131.0F, 144.0F};
    private static final float[] ORB_X = {975.0F, 1011.0F, 1046.5F};
    private static final float ORB_Y = 101.0F;
    private static final float INTRO = 46.0F;

    /** What a bar remembers between frames. */
    private static final class State {
        float since;
        float trail;
        float trailWait;
        float last;
        float hit = 100.0F;
        float hurt;
        float lastTime = Float.NaN;
        int orbs = 3;
        final float[] out = {100.0F, 100.0F, 100.0F};
        float burning;
        final float[][] embers = new float[40][];
        int next;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private DuneBossBar() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/dune_bar/" + name + ".png");
    }

    public static boolean isHers(BossEvent event) {
        return event.getName().getContents() instanceof TranslatableContents tc && tc.getKey().equals("entity.otherside.dune_guardian");
    }

    /** How many orbs burn with so much of her life left. */
    public static int orbs(float progress) {
        return progress <= 0.0F ? 0 : Math.min(3, Mth.ceil(progress * 3.0F - 1.0E-4F));
    }

    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!isHers(event.getBossEvent())) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float time = (mc.level == null ? 0 : mc.level.getGameTime() % 100000L) + partial;
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0.0F, 1.0F);
        boolean enraged = event.getBossEvent().getColor() == BossEvent.BossBarColor.RED;
        State state = STATES.computeIfAbsent(event.getBossEvent().getId(), id -> {
            State s = new State();
            s.trail = progress;
            s.last = progress;
            s.orbs = orbs(progress);
            return s;
        });
        float dt = Float.isNaN(state.lastTime) ? 0.0F : Mth.clamp(time - state.lastTime, 0.0F, 3.0F);
        if (!Float.isNaN(state.lastTime) && Math.abs(time - state.lastTime) > 40.0F) {
            state.since = 0.0F; // (not seen for a while: it comes in again)
        }
        state.lastTime = time;
        state.since += dt;
        state.hit += dt;
        state.burning = Mth.clamp(state.burning + (enraged ? dt : -dt) / 30.0F, 0.0F, 1.0F);
        if (progress < state.last - 1.0E-4F) {
            state.hurt = Mth.clamp((state.last - progress) * 14.0F, 0.35F, 1.0F);
            state.hit = 0.0F;
            for (int i = 0; i < 9; i++) {
                ember(state, GROOVE_X0 + (GROOVE_X1 - GROOVE_X0) * Mth.lerp((float) Math.random(), progress, state.last), time);
            }
        }
        state.last = progress;
        if (progress >= state.trail) {
            state.trail = progress;
            state.trailWait = 0.0F;
        } else if ((state.trailWait += dt) > 14.0F) {
            // (it drains quicker the more there is to drain)
            state.trail = Math.max(progress, state.trail - (0.004F + (state.trail - progress) * 0.09F) * dt);
        }
        int orbs = orbs(progress);
        for (int i = orbs; i < state.orbs; i++) {
            state.out[i] = 0.0F;
        }
        state.orbs = orbs;

        int screen = g.guiWidth();
        float s = Math.min(screen - 8.0F, Mth.clamp(screen * 0.5F, 260.0F, 350.0F)) / WIDTH;
        float struck = Math.max(0.0F, 1.0F - state.hit / 9.0F) * state.hurt;
        float shake = Mth.sin(time * 3.7F) * struck * 7.0F;
        float open = outBack(state.since / 26.0F);
        float solid = Mth.clamp(state.since / 8.0F, 0.0F, 1.0F);
        float pour = BossCutscene.ease((state.since - 20.0F) / (INTRO - 20.0F));
        float burn = state.burning;
        float top = event.getY() - 10.0F;

        var pose = g.pose();
        pose.pushPose();
        // everything below is in frame pixels
        pose.translate(screen / 2.0F - WIDTH / 2.0F * s, top + shake * s * 0.6F, 0.0F);
        pose.scale(s, s, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // how far each medallion still is from its place: they part from the middle
        float apart = (1.0F - open) * 470.0F;
        float x0 = GROOVE_X0 + apart;
        float x1 = GROOVE_X1 - apart;

        // sand behind it
        wind(pose.last().pose(), time, 0, -30.0F, 214.0F, WIDTH + 40.0F, 60.0F, 38.0F, 0.42F * solid, burn);

        if (x1 > x0) {
            groove(g, pose.last().pose(), state, time, progress * pour, state.trail * pour, x0, x1, burn, struck);
        }
        // the stone, uncovered from its middle outwards
        float fx0 = Math.max(0.0F, 150.0F + apart);
        float fx1 = Math.min(WIDTH, WIDTH - 100.0F - apart);
        if (fx1 > fx0) {
            float warm = 1.0F + struck * 0.25F;
            strip(pose.last().pose(), FRAME, fx0, 0.0F, fx1, HEIGHT, fx0 / WIDTH, 0.0F, fx1 / WIDTH, 1.0F, warm, warm, warm, solid);
        }
        // the orbs: lit one by one, breathing; put out in a flash
        for (int i = 0; i < 3; i++) {
            state.out[i] += dt;
            float lit = outBack((state.since - 26.0F - i * 6.0F) / 9.0F);
            float x = ORB_X[i];
            if (x > x1 + 8.0F) {
                continue;
            }
            float dying = Mth.clamp(state.out[i] / 14.0F, 0.0F, 1.0F);
            if (i < orbs && lit > 0.0F) {
                float breathe = 0.82F + 0.18F * Mth.sin(time * 0.11F + i * 1.3F);
                sprite(g, ORB, x, ORB_Y, 28.0F * lit, 1.0F, 1.0F - 0.3F * burn, 1.0F - 0.5F * burn, 1.0F);
                add();
                sprite(g, GLOW, x, ORB_Y, 76.0F * breathe * lit, 1.0F, 0.72F - 0.35F * burn, 0.22F, 0.55F * breathe);
                normal();
            } else if (dying < 1.0F) {
                add();
                sprite(g, GLOW, x, ORB_Y, 60.0F + 190.0F * dying, 1.0F, 0.7F, 0.3F, (1.0F - dying) * (1.0F - dying));
                sprite(g, ORB, x, ORB_Y, 28.0F * (1.0F + dying * 0.8F), 1.0F, 0.9F, 0.7F, 1.0F - dying);
                normal();
            }
        }

        // the medallions: they turn a little as they come to rest, and ring to a blow
        float ring = struck * Mth.sin(state.hit * 1.9F) * 5.0F;
        float turn = (1.0F - open) * 40.0F;
        float beat = 1.0F + 0.012F * Mth.sin(time * 0.08F) + 0.07F * struck;
        float glowEye = 0.35F + 0.2F * Mth.sin(time * 0.09F) + 0.45F * burn + struck * 0.6F;
        add();
        sprite(g, GLOW, LEFT[0] + apart, LEFT[1], 330.0F, 1.0F, 0.62F - 0.3F * burn, 0.18F, (0.16F + 0.2F * burn + 0.3F * struck) * solid);
        sprite(g, GLOW, RIGHT[0] - apart, RIGHT[1], 260.0F, 1.0F, 0.62F - 0.3F * burn, 0.18F, (0.13F + 0.2F * burn + 0.2F * struck) * solid);
        normal();
        medal(g, ANUBIS, LEFT[0] + apart, LEFT[1], -LEFT[0], -LEFT[1], 260.0F, HEIGHT, -turn + ring, beat, solid);
        medal(g, SCARAB, RIGHT[0] - apart, RIGHT[1], WIDTH - 172.0F - RIGHT[0], -RIGHT[1], 172.0F, HEIGHT, turn - ring * 0.7F, beat, solid);
        add();
        sprite(g, GLOW, EYE[0] + apart, EYE[1], 46.0F + 40.0F * glowEye, 1.0F, 0.75F - 0.35F * burn, 0.25F, Math.min(1.0F, glowEye) * solid);
        // his eyes
        for (int i = -1; i <= 1; i += 2) {
            sprite(g, GLOW, 131.0F + i * 10.0F + apart, 64.0F, 18.0F + 14.0F * burn, 1.0F, 0.8F - 0.4F * burn, 0.3F, (0.35F + 0.65F * burn) * solid);
        }
        normal();

        // her name: a light runs over it now and then
        float words = BossCutscene.ease((state.since - 24.0F) / 16.0F);
        if (words > 0.02F) {
            String lang = Component.translatable("bossbar.otherside.lettering").getString();
            ResourceLocation title = tex("title_" + (lang.equals("pt") ? "pt" : "en"));
            float rise = (1.0F - words) * 14.0F;
            float tx = 616.0F - 280.0F;
            strip(pose.last().pose(), title, tx, 46.0F + rise, tx + 560.0F, 106.0F + rise, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F - 0.18F * burn, 1.0F - 0.3F * burn, words);
            float run = (time * 6.0F) % 1100.0F - 120.0F;
            float a = Math.max(0.0F, run), b = Math.min(560.0F, run + 90.0F);
            if (b > a) {
                add();
                float mid = (a + b) / 2.0F;
                fade(pose.last().pose(), title, tx + a, tx + mid, 46.0F + rise, 106.0F + rise, a / 560.0F, mid / 560.0F, 0.0F, 0.75F * words);
                fade(pose.last().pose(), title, tx + mid, tx + b, 46.0F + rise, 106.0F + rise, mid / 560.0F, b / 560.0F, 0.75F * words, 0.0F);
                normal();
            }
        }

        // sand before it, and its grains
        wind(pose.last().pose(), time * 1.25F, 40, 860.0F - 700.0F * (1.0F - open), 178.0F, 1290.0F, 40.0F, 30.0F, 0.6F * solid, burn);
        wind(pose.last().pose(), time * 1.1F, 80, -46.0F, 226.0F, 420.0F, 176.0F, 24.0F, 0.55F * solid, burn);
        add();
        for (int i = 0; i < 26; i++) {
            float a = frac(Mth.sin(i * 12.9898F) * 43758.547F);
            float b = frac(Mth.sin(i * 78.233F) * 24634.635F);
            float life = frac(time * (0.004F + 0.006F * b) + a);
            float x = Mth.lerp(life, -40.0F, WIDTH + 60.0F);
            float y = 40.0F + b * 190.0F + Mth.sin(life * 9.0F + i) * 22.0F;
            float size = 5.0F + 8.0F * a;
            sprite(g, GLOW, x, y, size, 1.0F, 0.85F - 0.35F * burn, 0.5F - 0.3F * burn, Mth.sin(life * Mth.PI) * 0.8F * solid);
        }
        // what a blow spills
        for (int i = 0; i < state.embers.length; i++) {
            float[] e = state.embers[i];
            if (e == null) {
                continue;
            }
            float age = time - e[4];
            if (age > e[5] || age < 0.0F) {
                state.embers[i] = null;
                continue;
            }
            float k = age / e[5];
            sprite(g, GLOW, e[0] + e[2] * age, e[1] + e[3] * age + 0.16F * age * age, 18.0F * (1.0F - k), 1.0F, 0.8F - 0.55F * k, 0.35F * (1.0F - k), 1.0F - k * k);
        }
        normal();
        pose.popPose();
        RenderSystem.disableBlend();
        event.setIncrement(Math.round(top + HEIGHT * s - event.getY()) + 10);
    }

    /** The groove: dark where empty, the glow of what was just lost, the molten gold. */
    private static void groove(GuiGraphics g, Matrix4f m, State state, float time, float full, float trail, float x0, float x1, float burn, float struck) {
        float span = GROOVE_X1 - GROOVE_X0;
        float fill = Math.min(x1, GROOVE_X0 + span * full);
        float lost = Math.min(x1, GROOVE_X0 + span * trail);
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        // (glass: a pale line along its top)
        quad(vc, m, x0, GROOVE_Y0, x1, GROOVE_Y1, 0xEC241418, 0xEC241418, 0xEC100609, 0xEC100609);
        quad(vc, m, x0, GROOVE_Y0 + 4.0F, x1, GROOVE_Y0 + 9.0F, 0x30FFE8D0, 0x30FFE8D0, 0x08FFE8D0, 0x08FFE8D0);
        if (lost > fill) {
            float cool = Mth.clamp(state.trailWait / 14.0F, 0.0F, 1.0F);
            int c = lerp(0xFFF6D8, 0xC8401C, cool);
            quad(vc, m, Math.max(x0, fill), GROOVE_Y0, lost, GROOVE_Y1, shade(c, 0.75F), shade(c, 0.9F), shade(c, 0.55F), shade(c, 0.45F));
        }
        int[] colors = {lerp(0x7A1512, 0x8A0A10, burn), lerp(0xC83A16, 0xD01A10, burn), lerp(0xEE7A20, 0xF24A14, burn), lerp(0xFFC23C, 0xFF8A28, burn)};
        float waist = GROOVE_Y0 + (GROOVE_Y1 - GROOVE_Y0) * 0.42F;
        if (fill > x0) {
            for (int i = 0; i < 3; i++) {
                // (the colours are the flowing edge's: they come along as it goes back)
                float a = Math.max(x0, x0 + (fill - x0) * i / 3.0F);
                float b = x0 + (fill - x0) * (i + 1) / 3.0F;
                quad(vc, m, a, GROOVE_Y0, b, waist, shade(colors[i], 0.62F), shade(colors[i + 1], 0.62F), shade(colors[i + 1], 1.05F), shade(colors[i], 1.05F));
                quad(vc, m, a, waist, b, GROOVE_Y1, shade(colors[i], 1.05F), shade(colors[i + 1], 1.05F), shade(colors[i + 1], 0.6F), shade(colors[i], 0.6F));
            }
        }
        g.flush();
        if (fill <= x0) {
            normal();
            return;
        }
        add();
        // its bright threads, two depths of them, running on
        float speed = 0.0016F + 0.0016F * burn;
        for (int layer = 0; layer < 2; layer++) {
            float scale = layer == 0 ? 330.0F : 210.0F;
            float off = -time * speed * (layer == 0 ? 1.0F : 1.8F);
            float v = layer == 0 ? Mth.sin(time * 0.013F) * 0.06F : 0.4F - Mth.sin(time * 0.017F) * 0.05F;
            fadeStrip(m, MOLTEN, x0, fill, GROOVE_Y0, GROOVE_Y1, x0 / scale + off, fill / scale + off, v, v + 0.62F, 1.0F, 0.8F - 0.25F * burn, 0.55F - 0.25F * burn,
                    layer == 0 ? 0.55F : 0.3F, layer == 0 ? 1.0F : 0.6F);
        }
        // the edge, white hot
        float flare = 0.75F + 0.25F * Mth.sin(time * 0.37F) + struck;
        RenderSystem.setShaderTexture(0, GLOW);
        strip(m, GLOW, fill - 46.0F, GROOVE_Y0 - 16.0F, fill + 30.0F, GROOVE_Y1 + 16.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.86F - 0.2F * burn, 0.5F, Math.min(1.0F, 0.8F * flare));
        strip(m, GLOW, fill - 7.0F, GROOVE_Y0 - 6.0F, fill + 5.0F, GROOVE_Y1 + 6.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.9F, 1.0F);
        if (struck > 0.0F) {
            strip(m, GLOW, x0 - 60.0F, GROOVE_Y0 - 50.0F, x1 + 60.0F, GROOVE_Y1 + 50.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.8F, 0.55F, 0.45F * struck);
        }
        normal();
    }

    private static void ember(State state, float x, float time) {
        state.embers[state.next] = new float[]{x, GROOVE_Y1 - 6.0F, (float) (Math.random() - 0.5D) * 5.0F, -1.0F - (float) Math.random() * 3.6F, time, 16.0F + (float) Math.random() * 16.0F};
        state.next = (state.next + 1) % state.embers.length;
    }

    /** A ribbon of sand from one side to the other, waving, its grains running along it. */
    private static void wind(Matrix4f m, float time, int seed, float x0, float y0, float x1, float y1, float wide, float alpha, float burn) {
        if (alpha <= 0.02F) {
            return;
        }
        begin(SAND);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_TEX_COLOR);
        int n = 28;
        for (int i = 0; i <= n; i++) {
            float k = i / (float) n;
            float x = Mth.lerp(k, x0, x1);
            float y = Mth.lerp(BossCutscene.ease(k), y0, y1) + Mth.sin(k * 7.0F - time * 0.035F + seed) * wide * 0.7F + Mth.sin(k * 15.0F - time * 0.06F + seed * 2) * wide * 0.2F;
            float half = wide * (0.45F + 0.55F * Mth.sin(k * 4.0F + time * 0.02F + seed) * Mth.sin(k * 4.0F + time * 0.02F + seed));
            float a = alpha * Mth.sin(k * Mth.PI) * (0.65F + 0.35F * Mth.sin(k * 9.0F - time * 0.05F + seed));
            float u = k * (x1 - x0) / 420.0F - time * 0.006F;
            out.addVertex(m, x, y - half, 0.0F).setUv(u, 0.0F).setColor(1.0F, 1.0F - 0.25F * burn, 1.0F - 0.45F * burn, a);
            out.addVertex(m, x, y + half, 0.0F).setUv(u, 1.0F).setColor(1.0F, 1.0F - 0.25F * burn, 1.0F - 0.45F * burn, a);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void medal(GuiGraphics g, ResourceLocation tex, float x, float y, float dx, float dy, float w, float h, float turn, float scale, float alpha) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale(scale, scale, 1.0F);
        strip(pose.last().pose(), tex, dx, dy, dx + w, dy + h, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, alpha);
        pose.popPose();
    }

    private static void sprite(GuiGraphics g, ResourceLocation tex, float x, float y, float size, float red, float green, float blue, float alpha) {
        strip(g.pose().last().pose(), tex, x - size / 2.0F, y - size / 2.0F, x + size / 2.0F, y + size / 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, red, green, blue, alpha);
    }

    private static void begin(ResourceLocation tex) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
    }

    private static void strip(Matrix4f m, ResourceLocation tex, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1,
                              float red, float green, float blue, float alpha) {
        fadeStrip(m, tex, x0, x1, y0, y1, u0, u1, v0, v1, red, green, blue, alpha, alpha);
    }

    /** A piece of a picture, its light going from one alpha to another across it. */
    private static void fade(Matrix4f m, ResourceLocation tex, float x0, float x1, float y0, float y1, float u0, float u1, float a0, float a1) {
        fadeStrip(m, tex, x0, x1, y0, y1, u0, u1, 0.0F, 1.0F, 1.0F, 0.95F, 0.8F, a0, a1);
    }

    private static void fadeStrip(Matrix4f m, ResourceLocation tex, float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1,
                                  float red, float green, float blue, float a0, float a1) {
        a0 = Mth.clamp(a0, 0.0F, 1.0F);
        a1 = Mth.clamp(a1, 0.0F, 1.0F);
        if (a0 <= 0.004F && a1 <= 0.004F) {
            return;
        }
        red = Math.min(1.0F, red);
        green = Mth.clamp(green, 0.0F, 1.0F);
        blue = Mth.clamp(blue, 0.0F, 1.0F);
        begin(tex);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        out.addVertex(m, x0, y0, 0.0F).setUv(u0, v0).setColor(red, green, blue, a0);
        out.addVertex(m, x0, y1, 0.0F).setUv(u0, v1).setColor(red, green, blue, a0);
        out.addVertex(m, x1, y1, 0.0F).setUv(u1, v1).setColor(red, green, blue, a1);
        out.addVertex(m, x1, y0, 0.0F).setUv(u1, v0).setColor(red, green, blue, a1);
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void add() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }

    private static void normal() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static float frac(float x) {
        return x - Mth.floor(x);
    }

    private static float outBack(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.1F * x * x * x + 1.1F * x * x;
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
        return 0xF8000000 | r << 16 | g << 8 | b;
    }

    private static int lerp(int a, int b, float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }
}
