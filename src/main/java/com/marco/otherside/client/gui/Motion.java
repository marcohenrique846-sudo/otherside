package com.marco.otherside.client.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 1.97.0: how the mod's menus move. Everything here goes by the real time between frames, so it looks the same at 30 and at
 * 240 frames a second:
 * <ul>
 *   <li>springs and eased values remembered by a key ({@link #spring}, {@link #ease}): a menu asks for the value it wants and
 *       draws the one it gets, which travels there, overshoots a little and settles;</li>
 *   <li>curves for things that come in and go out;</li>
 *   <li>soft shapes that {@link GuiGraphics#fill} cannot draw: glows, rings, strips of light, floating specks, at places
 *       between pixels, all of one call in a single batch;</li>
 *   <li>the sparks and ripples a click leaves ({@link #burst}, {@link #ripple}), drawn over the menu by {@link ScreenMotion}.</li>
 * </ul>
 */
public final class Motion {

    private static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Object, Spring> SPRINGS = new HashMap<>();
    private static final List<Spark> SPARKS = new ArrayList<>();
    private static final List<Ripple> RIPPLES = new ArrayList<>();
    private static long last;
    private static float dt;
    private static int frame;

    private Motion() {
    }

    /** A value on a spring. */
    private static final class Spring {
        float at;
        float speed;
        int frame = -1;
    }

    private static final class Spark {
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float max;
        float size;
        float pull;
        int rgb;
    }

    private record Ripple(float x, float y, long at, int rgb, float size) {
    }

    // ---------------------------------------------------------------------
    // Time
    // ---------------------------------------------------------------------

    /** A new frame of a menu begins ({@link ScreenMotion}). */
    static void frame() {
        long now = Util.getNanos();
        dt = last == 0L ? 0.0F : Mth.clamp((now - last) / 1.0E9F, 0.0F, 0.1F);
        last = now;
        frame++;
        for (Iterator<Spark> it = SPARKS.iterator(); it.hasNext(); ) {
            Spark s = it.next();
            s.life -= dt;
            if (s.life <= 0.0F) {
                it.remove();
                continue;
            }
            float drag = (float) Math.exp(-2.6F * dt);
            s.vx *= drag;
            s.vy = s.vy * drag + s.pull * dt;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
        }
        RIPPLES.removeIf(r -> Util.getMillis() - r.at > 520L);
    }

    /** Seconds since the last frame. */
    public static float dt() {
        return dt;
    }

    /** Seconds, running on (kept small enough to stay exact). */
    public static float time() {
        return (Util.getMillis() % 3_600_000L) / 1000.0F;
    }

    /** Another menu: nothing it moved is remembered. */
    static void forget() {
        SPRINGS.clear();
        SPARKS.clear();
        RIPPLES.clear();
    }

    // ---------------------------------------------------------------------
    // Remembered values
    // ---------------------------------------------------------------------

    /** The value of {@code key} on its way to {@code target} on a spring: quick, a little past it, and back. */
    public static float spring(Object key, float target) {
        return spring(key, target, target, 340.0F, 21.0F);
    }

    /** {@link #spring(Object, float)} beginning at {@code start}, with the spring's strength and what slows it. */
    public static float spring(Object key, float start, float target, float strength, float damping) {
        Spring s = SPRINGS.computeIfAbsent(key, k -> {
            Spring fresh = new Spring();
            fresh.at = start;
            return fresh;
        });
        if (s.frame != frame) { // (asked twice in a frame, it moves once)
            s.frame = frame;
            int steps = Math.max(1, Mth.ceil(dt * 240.0F));
            float h = dt / steps;
            for (int i = 0; i < steps; i++) {
                s.speed += ((target - s.at) * strength - s.speed * damping) * h;
                s.at += s.speed * h;
            }
            if (Math.abs(target - s.at) < 1.0E-4F && Math.abs(s.speed) < 1.0E-3F) {
                s.at = target;
                s.speed = 0.0F;
            }
        }
        return s.at;
    }

    /** The value of {@code key} easing toward {@code target}, never past it; {@code speed}: how much of the way a second (about). */
    public static float ease(Object key, float start, float target, float speed) {
        Spring s = SPRINGS.computeIfAbsent(key, k -> {
            Spring fresh = new Spring();
            fresh.at = start;
            return fresh;
        });
        if (s.frame != frame) {
            s.frame = frame;
            s.at = toward(s.at, target, speed);
        }
        return s.at;
    }

    /** How far along a line {@code over} too long for its place is now: it slides to its end and back, resting at each. */
    public static float slide(float over) {
        float way = over / 26.0F; // the seconds it takes to its end
        float t = time() % (2.0F * way + 3.0F);
        return over * smooth(t < way + 1.5F ? (t - 1.5F) / way : 1.0F - (t - way - 3.0F) / way);
    }

    /** Clips to the box given in the pose's own units (undone with {@code g.disableScissor()}). */
    public static void clip(GuiGraphics g, float x0, float y0, float x1, float y1) {
        var from = g.pose().last().pose().transformPosition(new org.joml.Vector3f(x0, y0, 0.0F));
        var to = g.pose().last().pose().transformPosition(new org.joml.Vector3f(x1, y1, 0.0F));
        g.enableScissor((int) Math.floor(from.x), (int) Math.floor(from.y), (int) Math.ceil(to.x), (int) Math.ceil(to.y));
    }

    /** 0 to 1: how far {@code key} is lit (under the mouse, chosen): on a spring in, eased out. */
    public static float hover(Object key, boolean on) {
        return on ? spring(key, 0.0F, 1.0F, 420.0F, 24.0F) : Math.max(0.0F, spring(key, 0.0F, 0.0F, 160.0F, 25.0F));
    }

    /** Puts {@code key} at {@code value}, still. */
    public static void set(Object key, float value) {
        Spring s = SPRINGS.computeIfAbsent(key, k -> new Spring());
        s.at = value;
        s.speed = 0.0F;
    }

    /** A push to {@code key}'s spring. */
    public static void kick(Object key, float speed) {
        SPRINGS.computeIfAbsent(key, k -> new Spring()).speed += speed;
    }

    /** {@code from} a frame nearer {@code to}. */
    public static float toward(float from, float to, float speed) {
        float next = to + (from - to) * (float) Math.exp(-speed * dt);
        return Math.abs(to - next) < 1.0E-3F ? to : next;
    }

    /** A number counting to its value. */
    public static int count(Object key, int value) {
        return Math.round(ease(key, 0.0F, value, 7.0F));
    }

    // ---------------------------------------------------------------------
    // Curves (0 to 1)
    // ---------------------------------------------------------------------

    public static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Fast at first, then settling. */
    public static float out(float t) {
        float u = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - u * u * u;
    }

    /** Slow at first, then gone. */
    public static float in(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * t;
    }

    /** {@link #out} a little past the end and back. */
    public static float back(float t) {
        float u = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.7F * u * u * u + 1.7F * u * u;
    }

    // ---------------------------------------------------------------------
    // Colours
    // ---------------------------------------------------------------------

    public static int alpha(float a, int rgb) {
        return Mth.clamp(Math.round(a * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** From {@code a} to {@code b}, alpha too. */
    public static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int al = Math.round(Mth.lerp(t, a >>> 24, b >>> 24));
        int r = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int g = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int bl = Math.round(Mth.lerp(t, a & 255, b & 255));
        return al << 24 | r << 16 | g << 8 | bl;
    }

    // ---------------------------------------------------------------------
    // Shapes
    // ---------------------------------------------------------------------

    private static RenderType type = RenderType.gui();
    /** Where the mouse is this frame (the skies behind the menus lean with it). */
    static float mouseX;
    static float mouseY;

    public static float mouseX() {
        return mouseX;
    }

    public static float mouseY() {
        return mouseY;
    }

    /** Draws the shapes that follow without regard for depth, strictly one over the other (cards turning in one plane), or as usual again. */
    public static void flat(boolean on) {
        type = on ? RenderType.guiOverlay() : RenderType.gui();
    }

    private static VertexConsumer buffer(GuiGraphics g) {
        return g.bufferSource().getBuffer(type);
    }

    private static void quad(VertexConsumer b, Matrix4f m, float x0, float y0, float x1, float y1, int left, int right) {
        b.addVertex(m, x0, y0, 0.0F).setColor(left);
        b.addVertex(m, x0, y1, 0.0F).setColor(left);
        b.addVertex(m, x1, y1, 0.0F).setColor(right);
        b.addVertex(m, x1, y0, 0.0F).setColor(right);
    }

    /** A box at places between pixels. */
    public static void box(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
        quad(buffer(g), g.pose().last().pose(), x0, y0, x1, y1, color, color);
        g.flush();
    }

    /** A box whose colour goes from its left to its right. */
    public static void across(GuiGraphics g, float x0, float y0, float x1, float y1, int left, int right) {
        quad(buffer(g), g.pose().last().pose(), x0, y0, x1, y1, left, right);
        g.flush();
    }

    private static void glow(VertexConsumer b, Matrix4f m, float cx, float cy, float rx, float ry, int color, int sides) {
        int none = color & 0xFFFFFF;
        float px = cx + rx;
        float py = cy;
        for (int i = 1; i <= sides; i++) {
            float a = -i * Mth.TWO_PI / sides;
            float x = cx + Mth.cos(a) * rx;
            float y = cy + Mth.sin(a) * ry;
            b.addVertex(m, cx, cy, 0.0F).setColor(color);
            b.addVertex(m, cx, cy, 0.0F).setColor(color);
            b.addVertex(m, px, py, 0.0F).setColor(none);
            b.addVertex(m, x, y, 0.0F).setColor(none);
            px = x;
            py = y;
        }
    }

    /** A soft light: {@code color} in the middle, gone at the edge. */
    public static void glow(GuiGraphics g, float cx, float cy, float rx, float ry, int color) {
        glow(buffer(g), g.pose().last().pose(), cx, cy, rx, ry, color, 28);
        g.flush();
    }

    /** A filled circle. */
    public static void disc(GuiGraphics g, float cx, float cy, float r, int color) {
        if (r <= 0.0F) {
            return;
        }
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        int sides = Mth.clamp((int) (r * 2.0F), 16, 48) & ~1;
        for (int i = 0; i < sides; i += 2) { // (a slice of two sides each)
            float a0 = -i * Mth.TWO_PI / sides;
            float a1 = -(i + 1) * Mth.TWO_PI / sides;
            float a2 = -(i + 2) * Mth.TWO_PI / sides;
            b.addVertex(m, cx, cy, 0.0F).setColor(color);
            b.addVertex(m, cx + Mth.cos(a0) * r, cy + Mth.sin(a0) * r, 0.0F).setColor(color);
            b.addVertex(m, cx + Mth.cos(a1) * r, cy + Mth.sin(a1) * r, 0.0F).setColor(color);
            b.addVertex(m, cx + Mth.cos(a2) * r, cy + Mth.sin(a2) * r, 0.0F).setColor(color);
        }
        g.flush();
    }

    /** A round line of light, bright at {@code r} and gone {@code w} to either side of it. */
    public static void ring(GuiGraphics g, float cx, float cy, float r, float w, int color) {
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        int none = color & 0xFFFFFF;
        int sides = Mth.clamp((int) (r * 1.5F), 20, 72);
        for (int side = 0; side < 2; side++) {
            float r0 = side == 0 ? Math.max(0.0F, r - w) : r;
            float r1 = side == 0 ? r : r + w;
            int c0 = side == 0 ? none : color;
            int c1 = side == 0 ? color : none;
            for (int i = 0; i < sides; i++) {
                float a = -i * Mth.TWO_PI / sides;
                float c = -(i + 1) * Mth.TWO_PI / sides;
                b.addVertex(m, cx + Mth.cos(a) * r0, cy + Mth.sin(a) * r0, 0.0F).setColor(c0);
                b.addVertex(m, cx + Mth.cos(a) * r1, cy + Mth.sin(a) * r1, 0.0F).setColor(c1);
                b.addVertex(m, cx + Mth.cos(c) * r1, cy + Mth.sin(c) * r1, 0.0F).setColor(c1);
                b.addVertex(m, cx + Mth.cos(c) * r0, cy + Mth.sin(c) * r0, 0.0F).setColor(c0);
            }
        }
        g.flush();
    }

    /** A line between two points, {@code w} wide, its colour going from one end to the other. */
    public static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float w, int from, int to) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 0.01F) {
            return;
        }
        float nx = -dy / length * w / 2.0F;
        float ny = dx / length * w / 2.0F;
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        b.addVertex(m, x0 - nx, y0 - ny, 0.0F).setColor(from);
        b.addVertex(m, x0 + nx, y0 + ny, 0.0F).setColor(from);
        b.addVertex(m, x1 + nx, y1 + ny, 0.0F).setColor(to);
        b.addVertex(m, x1 - nx, y1 - ny, 0.0F).setColor(to);
        g.flush();
    }

    /** A slanted strip of light at {@code t} (0 to 1) of its way across a box, never outside it. */
    public static void sheen(GuiGraphics g, float x, float y, float w, float h, float t, float strength, int rgb) {
        if (t <= 0.0F || t >= 1.0F || strength <= 0.0F) {
            return;
        }
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        float half = Math.max(8.0F, w * 0.16F);
        float slant = h * 0.45F;
        float middle = x - half + (w + 2.0F * half + slant) * t;
        for (float row = 0.0F; row < h; row += 2.0F) {
            float cx = middle - slant * (row / h);
            float bottom = Math.min(y + h, y + row + 2.0F);
            for (int side = -1; side <= 1; side += 2) {
                float a = side < 0 ? cx - half : cx;
                float c = side < 0 ? cx : cx + half;
                float a1 = Mth.clamp(a, x, x + w);
                float c1 = Mth.clamp(c, x, x + w);
                if (c1 <= a1) {
                    continue;
                }
                float la = 1.0F - Math.abs(a1 - cx) / half;
                float lc = 1.0F - Math.abs(c1 - cx) / half;
                quad(b, m, a1, y + row, c1, bottom, alpha(strength * la, rgb), alpha(strength * lc, rgb));
            }
        }
        g.flush();
    }

    /** A bright piece of light running round a box's edge; {@code phase}: how far round (0 to 1). */
    public static void runner(GuiGraphics g, float x, float y, float w, float h, float phase, float length, int rgb, float strength) {
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        float around = 2.0F * (w + h);
        int pieces = 28;
        float head = Mth.positiveModulo(phase, 1.0F) * around;
        for (int i = 0; i < pieces; i++) {
            float a = Mth.positiveModulo(head - i * length / pieces, around);
            float size = length / pieces + 0.02F; // (more, and the pieces would show where they lie over each other)
            int color = alpha(strength * (1.0F - i / (float) pieces), rgb);
            if (a < w) {
                quad(b, m, x + Math.max(0.0F, a - size), y, x + a, y + 1.0F, color, color);
            } else if (a < w + h) {
                float at = a - w;
                quad(b, m, x + w - 1.0F, y + Math.max(0.0F, at - size), x + w, y + at, color, color);
            } else if (a < 2.0F * w + h) {
                float at = w - (a - w - h);
                quad(b, m, x + at, y + h - 1.0F, x + Math.min(w, at + size), y + h, color, color);
            } else {
                float at = h - (a - 2.0F * w - h);
                quad(b, m, x, y + at, x + 1.0F, y + Math.min(h, at + size), color, color);
            }
        }
        g.flush();
    }

    /**
     * Specks of light at different depths drifting over a box, the near ones larger, quicker and moving more with the mouse:
     * {@code rise} pixels a second upward (down if negative).
     */
    public static void motes(GuiGraphics g, float x0, float y0, float x1, float y1, int count, float rise, float mouseX, float mouseY, float strength, int... colors) {
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        float time = time();
        float w = x1 - x0;
        float h = y1 - y0;
        float leanX = (mouseX - (x0 + x1) / 2.0F) / Math.max(1.0F, w);
        float leanY = (mouseY - (y0 + y1) / 2.0F) / Math.max(1.0F, h);
        for (int i = 0; i < count; i++) {
            float depth = 0.25F + 0.75F * Mth.frac(i * 0.618F);
            float life = Mth.frac(time * Math.abs(rise) * depth / h + i * 0.7548F);
            float y = rise >= 0.0F ? y1 - life * h : y0 + life * h;
            float x = x0 + Mth.positiveModulo(Mth.frac(i * 0.5698F) * w + Mth.sin(time * (0.3F + depth * 0.4F) + i * 2.1F) * 14.0F * depth - leanX * 34.0F * depth, w);
            y = Mth.clamp(y - leanY * 18.0F * depth, y0, y1);
            float twinkle = 0.65F + 0.35F * Mth.sin(time * (1.5F + depth) + i * 1.7F);
            float a = strength * Mth.sin(life * Mth.PI) * twinkle * (0.35F + 0.65F * depth);
            int color = colors[i % colors.length];
            float r = 0.6F + depth * 1.1F;
            glow(b, m, x, y, r * 3.6F, r * 3.6F, alpha(a * 0.4F, color), 8);
            int solid = alpha(a, color);
            quad(b, m, x - r * 0.5F, y - r * 0.5F, x + r * 0.5F, y + r * 0.5F, solid, solid);
        }
        g.flush();
    }

    /** Great soft lights wandering over a box (the menu's own sky); they lean a little away from the mouse. */
    public static void aurora(GuiGraphics g, float x0, float y0, float x1, float y1, float mouseX, float mouseY, float strength, int... colors) {
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        float time = time();
        float w = x1 - x0;
        float h = y1 - y0;
        float leanX = (mouseX - (x0 + x1) / 2.0F) * -0.03F;
        float leanY = (mouseY - (y0 + y1) / 2.0F) * -0.03F;
        for (int i = 0; i < colors.length; i++) {
            float x = x0 + w * (0.5F + 0.42F * Mth.sin(time * (0.05F + i * 0.013F) + i * 2.4F)) + leanX * (1 + i % 3);
            float y = y0 + h * (0.5F + 0.40F * Mth.cos(time * (0.043F + i * 0.017F) + i * 1.7F)) + leanY * (1 + i % 3);
            float breath = 0.75F + 0.25F * Mth.sin(time * 0.4F + i * 1.9F);
            float r = Math.max(w, h) * (0.24F + 0.05F * (i % 3));
            glow(b, m, x, y, r * 1.25F, r * 0.8F, alpha(strength * breath, colors[i]), 32);
        }
        g.flush();
    }

    // ---------------------------------------------------------------------
    // What a click leaves
    // ---------------------------------------------------------------------

    /** Sparks flying out from a point of the screen. */
    public static void burst(float x, float y, int rgb, int count, float speed) {
        for (int i = 0; i < count && SPARKS.size() < 400; i++) {
            Spark s = new Spark();
            float a = RANDOM.nextFloat() * Mth.TWO_PI;
            float v = speed * (0.35F + 0.65F * RANDOM.nextFloat());
            s.x = x;
            s.y = y;
            s.vx = Mth.cos(a) * v;
            s.vy = Mth.sin(a) * v - speed * 0.25F;
            s.max = 0.45F + RANDOM.nextFloat() * 0.5F;
            s.life = s.max;
            s.size = 1.0F + RANDOM.nextFloat() * 1.4F;
            s.pull = speed * 1.1F;
            s.rgb = RANDOM.nextInt(3) == 0 ? mix(0xFF000000 | rgb, 0xFFFFFFFF, 0.6F) : rgb;
            SPARKS.add(s);
        }
    }

    /** Sparks rising from all along a box's edge (something won, learned, chosen). */
    public static void burstFrom(float x, float y, float w, float h, int rgb, int count) {
        for (int i = 0; i < count; i++) {
            float at = RANDOM.nextFloat() * 2.0F * (w + h);
            float px = at < w ? x + at : at < w + h ? x + w : at < 2.0F * w + h ? x + (at - w - h) : x;
            float py = at < w ? y : at < w + h ? y + (at - w) : at < 2.0F * w + h ? y + h : y + (at - 2.0F * w - h);
            burst(px, py, rgb, 1, 70.0F);
        }
    }

    /** A ring spreading from a point of the screen. */
    public static void ripple(float x, float y, int rgb, float size) {
        RIPPLES.add(new Ripple(x, y, Util.getMillis(), rgb, size));
    }

    /** The sparks and ripples, over everything ({@link ScreenMotion}). */
    static void drawOver(GuiGraphics g) {
        if (SPARKS.isEmpty() && RIPPLES.isEmpty()) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 390.0F);
        for (Ripple r : RIPPLES) {
            float t = (Util.getMillis() - r.at) / 520.0F;
            float fade = 1.0F - smooth(t);
            ring(g, r.x, r.y, 2.0F + out(t) * r.size, 1.0F + 2.5F * fade, alpha(0.55F * fade, r.rgb));
        }
        VertexConsumer b = buffer(g);
        Matrix4f m = g.pose().last().pose();
        for (Spark s : SPARKS) {
            float k = s.life / s.max;
            float size = s.size * (0.4F + 0.6F * k);
            glow(b, m, s.x, s.y, size * 3.0F, size * 3.0F, alpha(0.35F * k, s.rgb), 8);
            int color = alpha(Math.min(1.0F, k * 1.6F), s.rgb);
            quad(b, m, s.x - size / 2.0F, s.y - size / 2.0F, s.x + size / 2.0F, s.y + size / 2.0F, color, color);
        }
        g.flush();
        g.pose().popPose();
    }
}
