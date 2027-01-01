package com.marco.otherside.client.book;

import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.magic.Missions;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Adventure Book open (1.99.0; it took the place of the menu of key F6): a book whose cover swings open, whose leaves
 * bend as they turn and whose pages are written by an unseen hand. The chapters are {@link BookChapters}; the pieces it is
 * drawn with, {@link BookArt}. While a leaf turns, the pages are drawn off the screen and put on a curved sheet.
 */
public class BookScreen extends Screen {

    /** Where the book is open: a chapter, two pages of it, and the creature or item read about, if any. */
    private record Place(int chapter, int spread, @Nullable ResourceLocation detail) {
    }

    private static final float OPEN_MS = 1050.0F;
    private static final float TURN_MS = 620.0F;
    private static final int EDGE = 9;

    private static Place place = new Place(BookChapters.MISSIONS, 0, null);
    /** Where each chapter was left. */
    private static final int[] LEFT_AT = new int[BookChapters.ALL.length];
    private static final Map<Integer, Long> ASKED = new HashMap<>();
    @Nullable
    private static Component hint;

    /** The pages as pictures while they turn: those before, those after, a blank leaf. */
    @Nullable
    private static RenderTarget before;
    @Nullable
    private static RenderTarget after;
    @Nullable
    private static RenderTarget blank;

    private final List<BookPage.Hit> hits = new ArrayList<>();
    private long opened;
    private long written;
    /** The turn going on: from where, since when, forward or back, how many leaves. */
    @Nullable
    private Place from;
    private long turned;
    private boolean forward;
    private int leaves;
    private Place view = place;
    private int bookX;
    private int bookY;
    private int bookW;
    private int bookH;

    public BookScreen() {
        super(Component.translatable("screen.otherside.book"));
    }

    // ---------------------------------------------------------------------
    // What others ask of it
    // ---------------------------------------------------------------------

    /** Development aid: how far it is open (0 to 1) in the pictures of the demo; below 0, as it should. */
    public static float held = -1.0F;

    /** Opens it next at a chapter and one of its pairs of pages. */
    public static void show(int chapter, int spread) {
        place = new Place(Mth.clamp(chapter, 0, BookChapters.ALL.length - 1), Math.max(0, spread), null);
    }

    /** Opens it next at what is told of a creature or an item. */
    public static void showEntry(ResourceLocation id, boolean item) {
        place = new Place(item ? BookChapters.ITEMS : BookChapters.BEASTS, 0, id);
    }

    /** The items' chapter, and the others by the number {@link #show} takes. */
    public static final int MISSIONS = BookChapters.MISSIONS;
    public static final int DEEDS = BookChapters.DEEDS;
    public static final int BEASTS = BookChapters.BEASTS;
    public static final int ITEMS = BookChapters.ITEMS;
    public static final int BENCH = BookChapters.BENCH;
    public static final int MAGIC = BookChapters.MAGIC;
    public static final int BODY = BookChapters.BODY;
    public static final int SOUL = BookChapters.SOUL;

    /** Turns the open book to a chapter, as a click on its ribbon does. */
    public void go(int chapter) {
        if (chapter != place.chapter || place.detail != null) {
            this.turn(new Place(chapter, LEFT_AT[chapter], null));
        }
    }

    /** Turns a leaf: 1 on, -1 back. */
    public void leaf(int step) {
        if (this.from != null) {
            return;
        }
        int spreads = this.spreads(place);
        int to = place.spread + step;
        if (to >= 0 && to < spreads) {
            this.turn(new Place(place.chapter, to, place.detail));
        } else if (place.detail != null) {
            if (to < 0) {
                this.closeDetail();
            }
        } else {
            int chapter = place.chapter + step;
            if (chapter >= 0 && chapter < BookChapters.ALL.length) {
                Place next = new Place(chapter, 0, null);
                this.turn(new Place(chapter, step > 0 ? 0 : this.spreads(next) - 1, null));
            }
        }
    }

    // --- what the chapters ask ---

    @Nullable
    ResourceLocation detail() {
        return this.view.detail;
    }

    void openDetail(ResourceLocation id) {
        LEFT_AT[place.chapter] = place.spread;
        this.turn(new Place(place.chapter, 0, id));
    }

    /** Turns to what is told of an item, from any chapter. */
    void readItem(ResourceLocation id) {
        LEFT_AT[place.chapter] = place.spread;
        this.turn(new Place(BookChapters.ITEMS, 0, id));
    }

    void closeDetail() {
        this.turn(new Place(place.chapter, LEFT_AT[place.chapter], null));
    }

    void turnTo(int chapter, int page) {
        if (chapter != place.chapter || page / 2 != place.spread) {
            this.turn(new Place(chapter, page / 2, null));
        }
    }

    void tip(Component text) {
        hint = text;
    }

    static void hint(Component text) {
        hint = text;
    }

    /** Asks the server where the structure of mission {@code i} is, once in a while. */
    static void askWhere(int i) {
        long now = BookPage.now();
        if (!Missions.client.containsKey(i) && now - ASKED.getOrDefault(i, -100000L) > 15000L) {
            ASKED.put(i, now);
            PacketDistributor.sendToServer(new Missions.Locate(i));
        }
    }

    static void forgetAsked(int i) {
        ASKED.remove(i);
    }

    // ---------------------------------------------------------------------
    // Turning
    // ---------------------------------------------------------------------

    private int spreads(Place at) {
        Place was = this.view;
        this.view = at;
        int pages = BookChapters.ALL[at.chapter].pages(this, this.textW(), this.textH());
        this.view = was;
        return Math.max(1, Mth.positiveCeilDiv(pages, 2));
    }

    private void turn(Place to) {
        if (this.from != null || to.equals(place)) {
            return;
        }
        boolean far = to.chapter != place.chapter;
        this.forward = far ? to.chapter > place.chapter : (to.detail != null) == (place.detail != null) ? to.spread > place.spread : to.detail != null;
        this.leaves = far ? Math.min(4, 1 + Math.abs(to.chapter - place.chapter)) : 1;
        this.from = place;
        if (place.detail == null) {
            LEFT_AT[place.chapter] = place.spread;
        }
        place = to;
        this.turned = BookPage.now();
        this.written = this.turned + 200L;
        for (int i = 0; i < this.leaves; i++) {
            BookChapters.play(SoundEvents.BOOK_PAGE_TURN, (this.forward ? 1.0F : 0.9F) + i * 0.12F);
        }
    }

    @Override
    protected void init() {
        this.bookW = Mth.clamp(this.width - 116, 280, 520) / 2 * 2;
        this.bookH = Mth.clamp(this.height - 46, 176, 330);
        this.bookX = (this.width - this.bookW) / 2;
        this.bookY = Math.max(4, (this.height - 24 - this.bookH) / 2);
        if (this.opened == 0L) {
            this.opened = BookPage.now();
            this.written = this.opened + 700L;
            ASKED.clear();
            Missions.client.clear(); // (where the player is now, the answer may be another)
            BookChapters.play(SoundEvents.BOOK_PUT, 0.8F);
        }
    }

    private int textW() {
        return this.bookW / 2 - EDGE - 11 - 12;
    }

    private int textH() {
        return this.bookH - 2 * EDGE - 11 - 7;
    }

    // ---------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // the room goes dark; a candle somewhere near
        float k = Motion.smooth((BookPage.now() - this.opened) / 400.0F);
        g.fillGradient(0, 0, this.width, this.height, Motion.alpha(0.72F * k, 0x0C0604), Motion.alpha(0.82F * k, 0x140A04));
        float t = Motion.time();
        float flicker = 0.9F + 0.06F * Mth.sin(t * 7.3F) + 0.04F * Mth.sin(t * 17.9F + 1.0F);
        Motion.glow(g, this.width * 0.5F, this.height * 0.45F, this.width * 0.62F, this.height * 0.75F, Motion.alpha(0.26F * k * flicker, 0xFF9A3C));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        hint = null;
        this.hits.clear();
        long now = BookPage.now();
        float open = Mth.clamp((now - this.opened) / OPEN_MS, 0.0F, 1.0F);
        if (held >= 0.0F) {
            open = held;
        }
        if (open < 1.0F) {
            this.opening(g, open);
            return;
        }
        if (this.from != null && now - this.turned >= TURN_MS + (this.leaves - 1) * 90.0F) {
            this.from = null;
        }
        // it breathes a little as the leaves fall
        float settle = Motion.spring("book.settle", 0.0F, 0.0F, 160.0F, 11.0F);
        g.pose().pushPose();
        g.pose().translate(0.0F, settle * 0.6F, 0.0F);
        this.ribbons(g, mouseX, mouseY, 1.0F);
        this.binding(g);
        if (this.from != null) {
            this.turning(g, (now - this.turned));
        } else {
            place = new Place(place.chapter, Math.min(place.spread, this.spreads(place) - 1), place.detail);
            this.pages(g, place, mouseX, mouseY, now - this.written, true, true);
            this.corner(g, mouseX, mouseY);
        }
        this.arrows(g, mouseX, mouseY);
        g.pose().popPose();
        Motion.motes(g, this.bookX - 30, this.bookY, this.bookX + this.bookW + 30, this.bookY + this.bookH, 26, 5.0F, mouseX, mouseY, 0.35F, 0xFFE2A0, 0xFFC870);
        this.done(g, mouseX, mouseY);
        if (hint != null && this.from == null) {
            this.tag(g, hint, mouseX, mouseY);
        }
    }

    /** The cover, the spine and the thickness of the leaves on either side (more on the left the further on it is open). */
    private void binding(GuiGraphics g) {
        int half = this.bookW / 2;
        int cx = this.bookX + half;
        for (int i = 6; i > 0; i--) { // its shadow on nothing
            g.fill(this.bookX + 6 - i, this.bookY + 8, this.bookX + this.bookW - 6 + i, this.bookY + this.bookH + i, 0x16000000);
        }
        BookArt.cover(g, this.bookX, this.bookY, half, this.bookH, false);
        BookArt.cover(g, cx, this.bookY, half, this.bookH, true);
        BookArt.spine(g, cx, this.bookY, this.bookH);
    }

    /** The two pages of {@code at}, or one of them. */
    private void pages(GuiGraphics g, @Nullable Place at, int mouseX, int mouseY, long since, boolean left, boolean right) {
        int half = this.bookW / 2;
        int cx = this.bookX + half;
        int pw = half - EDGE;
        int ph = this.bookH - 2 * EDGE;
        int py = this.bookY + EDGE;
        this.view = at == null ? place : at;
        for (int side = 0; side < 2; side++) {
            if (side == 0 ? !left : !right) {
                continue;
            }
            boolean r = side == 1;
            int px = r ? cx : cx - pw;
            BookArt.page(g, px, py, pw, ph, r);
            // the paper bends down into the fold
            if (r) {
                Motion.across(g, cx, py + 1, cx + 22, py + ph - 1, 0x70703010, 0x00703010);
                Motion.across(g, cx + 22, py + 1, cx + 50, py + ph - 1, 0x00FFFFFF, 0x18FFFFFF);
            } else {
                Motion.across(g, cx - 22, py + 1, cx, py + ph - 1, 0x00703010, 0x70703010);
                Motion.across(g, cx - 50, py + 1, cx - 22, py + ph - 1, 0x18FFFFFF, 0x00FFFFFF);
            }
            if (at == null) {
                continue;
            }
            BookPage page = new BookPage(g, r ? cx + 12 : px + 11, py + 10, this.textW(), this.textH(), r, mouseX, mouseY, since, this.hits);
            int number = at.spread * 2 + side;
            int count = this.spreads(at) * 2;
            this.view = at;
            BookChapters.ALL[at.chapter].draw(this, page, number);
            String text = Component.translatable("screen.otherside.book.page", number + 1, count).getString();
            page.write(text, page.x + (page.w - page.font.width(text) * 0.75F) / 2.0F, page.y + page.h - 6, BookPage.SOFT, 0.75F);
        }
        g.flush();
        this.view = place;
    }

    /** The lower corner of the page under the mouse curls up, asking to be turned. */
    private void corner(GuiGraphics g, int mouseX, int mouseY) {
        int right = this.bookX + this.bookW - EDGE;
        int left = this.bookX + EDGE;
        int bottom = this.bookY + this.bookH - EDGE;
        boolean low = mouseY > bottom - 34 && mouseY < bottom + 12;
        for (int side = 0; side < 2; side++) {
            boolean r = side == 1;
            boolean near = low && (r ? mouseX > right - 34 && mouseX < right + 14 : mouseX < left + 34 && mouseX > left - 14);
            float size = 20.0F * Motion.spring("book.corner." + side, 0.0F, near && this.can(r ? 1 : -1) ? 1.0F : 0.0F, 150.0F, 12.0F);
            if (size < 0.5F) {
                continue;
            }
            float x = r ? right : left;
            float d = r ? -1.0F : 1.0F;
            size += 1.0F;
            g.flush();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            Matrix4f m = new Matrix4f(g.pose().last().pose()).translate(0.0F, 0.0F, 190.0F);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            // the page below it, the shadow, the curl
            tri(b, m, x, bottom, 0xFFEAB75C, x + d * size, bottom, 0xFFD8A24A, x, bottom - size, 0xFFD8A24A);
            tri(b, m, x + d * (size + 5), bottom, 0x00401800, x + d * size * 0.7F, bottom - size * 0.7F, 0x70401800, x, bottom - size - 5, 0x00401800);
            tri(b, m, x + d * size, bottom, 0xFFC98F3A, x + d * size * 0.86F, bottom - size * 0.86F, 0xFFFFF3C8, x, bottom - size, 0xFFE8BE68);
            BufferUploader.drawWithShader(b.buildOrThrow());
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void tri(BufferBuilder b, Matrix4f m, float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
        b.addVertex(m, x0, y0, 0.0F).setColor(c0);
        b.addVertex(m, x1, y1, 0.0F).setColor(c1);
        b.addVertex(m, x2, y2, 0.0F).setColor(c2);
    }

    private boolean can(int step) {
        if (place.detail != null) {
            return step < 0 || place.spread + 1 < this.spreads(place);
        }
        return step < 0 ? place.chapter > 0 || place.spread > 0 : place.chapter < BookChapters.ALL.length - 1 || place.spread + 1 < this.spreads(place);
    }

    // ---------------------------------------------------------------------
    // The leaves
    // ---------------------------------------------------------------------

    private static RenderTarget target(@Nullable RenderTarget was) {
        var window = Minecraft.getInstance().getWindow();
        RenderTarget target = was;
        if (target == null) {
            target = new TextureTarget(window.getWidth(), window.getHeight(), true, Minecraft.ON_OSX);
        } else if (target.width != window.getWidth() || target.height != window.getHeight()) {
            target.resize(window.getWidth(), window.getHeight(), Minecraft.ON_OSX);
        }
        target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        return target;
    }

    /** Draws something off the screen, at the very place it would have on it. */
    private static RenderTarget aside(GuiGraphics g, @Nullable RenderTarget was, Runnable drawing) {
        g.flush();
        RenderTarget target = target(was);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        g.pose().pushPose();
        g.pose().last().pose().identity();
        drawing.run();
        g.flush();
        g.pose().popPose();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        return target;
    }

    private void turning(GuiGraphics g, float ms) {
        Place low = this.forward ? this.from : place;
        Place high = this.forward ? place : this.from;
        long sinceLow = this.forward ? 100000L : BookPage.now() - this.written;
        long sinceHigh = this.forward ? BookPage.now() - this.written : 100000L;
        before = aside(g, before, () -> this.pages(g, low, -10000, -10000, sinceLow, true, true));
        after = aside(g, after, () -> this.pages(g, high, -10000, -10000, sinceHigh, true, true));
        if (this.leaves > 1) {
            blank = aside(g, blank, () -> this.pages(g, null, -10000, -10000, 0L, true, true));
        }
        this.hits.clear();
        hint = null;
        int cx = this.bookX + this.bookW / 2;
        int pw = this.bookW / 2 - EDGE;
        int top = this.bookY + EDGE;
        int bottom = this.bookY + this.bookH - EDGE;
        this.sheet(g, before.getColorTextureId(), cx - pw, top, cx, bottom);
        this.sheet(g, after.getColorTextureId(), cx, top, cx + pw, bottom);
        for (int i = 0; i < this.leaves; i++) {
            // (going back, the last of them lifts first)
            int order = this.forward ? i : this.leaves - 1 - i;
            float t = Mth.clamp((ms - order * 90.0F) / TURN_MS, 0.0F, 1.0F);
            if (t >= 1.0F && !this.landed(i)) {
                Motion.kick("book.settle", 14.0F);
            }
            float turn = this.forward ? t : 1.0F - t;
            this.bent(g, i == 0 ? before.getColorTextureId() : blank.getColorTextureId(),
                    i == this.leaves - 1 ? after.getColorTextureId() : blank.getColorTextureId(), cx, top, pw, bottom - top, turn, i);
        }
    }

    private int down;
    private long downOf;

    /** Whether leaf {@code i} of this turn was already down; from now on it is. */
    private boolean landed(int i) {
        if (this.downOf != this.turned) {
            this.downOf = this.turned;
            this.down = 0;
        }
        boolean was = (this.down & 1 << i) != 0;
        this.down |= 1 << i;
        return was;
    }

    /** A flat piece of a picture of the window, where it was drawn. */
    private void sheet(GuiGraphics g, int texture, float x0, float y0, float x1, float y1) {
        g.flush();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.disableBlend();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        this.at(b, m, x0, y0, 0.0F, x0, y0, 1.0F);
        this.at(b, m, x0, y1, 0.0F, x0, y1, 1.0F);
        this.at(b, m, x1, y1, 0.0F, x1, y1, 1.0F);
        this.at(b, m, x1, y0, 0.0F, x1, y0, 1.0F);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** A corner at ({@code x}, {@code y}, {@code z}) showing what the picture has at ({@code px}, {@code py}), lit by {@code light}. */
    private void at(BufferBuilder b, Matrix4f m, float x, float y, float z, float px, float py, float light) {
        int l = Mth.clamp((int) (light * 255.0F), 0, 255);
        b.addVertex(m, x, y, z).setUv(px / this.width, 1.0F - py / this.height).setColor(l, l, l, 255);
    }

    /**
     * One leaf on its way from the right ({@code turn} 0) to the left (1): the free edge goes first and the rest follows
     * from it back to the fold, so the paper rolls over; it rises toward the eye and is lit by how it lies.
     */
    private void bent(GuiGraphics g, int front, int back, float cx, float top, float pw, float ph, float turn, int leaf) {
        int n = 28;
        float[] x = new float[n + 1];
        float[] z = new float[n + 1];
        float[] tilt = new float[n + 1];
        float ease = turn * turn * (3.0F - 2.0F * turn);
        for (int i = 0; i <= n; i++) {
            float s = i / (float) n;
            float k = Mth.clamp(ease * 1.75F - 0.75F * (1.0F - s * 0.9F - 0.1F), 0.0F, 1.0F);
            tilt[i] = k * k * (3.0F - 2.0F * k) * Mth.PI;
            if (i > 0) {
                float a = (tilt[i] + tilt[i - 1]) / 2.0F;
                x[i] = x[i - 1] + Mth.cos(a) * pw / n;
                z[i] = z[i - 1] + Mth.sin(a) * pw / n;
            }
        }
        float edge = x[n];
        float high = Mth.clamp(z[n] / pw, 0.0F, 1.0F);
        if (high > 0.01F) { // its shadow on the pages beneath
            float reach = 14.0F + 50.0F * high;
            int dark = Motion.alpha(0.42F * (1.0F - 0.5F * high), 0x2A1000);
            float at = cx + Mth.clamp(edge, -pw, pw);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 150.0F);
            Motion.across(g, Math.max(cx - pw, at - reach), top + 2, at, top + ph - 2, dark & 0xFFFFFF, dark);
            Motion.across(g, at, top + 2, Math.min(cx + pw, at + reach), top + ph - 2, dark, dark & 0xFFFFFF);
            g.pose().popPose();
        }
        g.flush();
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        Matrix4f m = g.pose().last().pose();
        float mid = top + ph / 2.0F;
        float order = this.leaves / 2.0F;
        for (int face = 0; face < 2; face++) {
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            boolean any = false;
            for (int i = 0; i < n; i++) {
                boolean shown = Mth.cos((tilt[i] + tilt[i + 1]) / 2.0F) >= 0.0F;
                if (shown != (face == 0)) {
                    continue;
                }
                any = true;
                float s0 = i * pw / n;
                float s1 = (i + 1) * pw / n;
                for (int c = 0; c < 4; c++) {
                    int j = c < 2 ? i : i + 1;
                    boolean low = c == 1 || c == 2;
                    float near = 1.0F + 0.16F * z[j] / pw; // (nearer the eye: larger)
                    float px = cx + x[j] * near;
                    float py = mid + ((low ? top + ph : top) - mid) * near - z[j] * 0.10F;
                    float depth = 200.0F + z[j] * 0.35F + 5.0F * (order + x[j] / pw * (order - leaf));
                    float light = 1.0F - 0.34F * Mth.sin(tilt[j]) * (face == 0 ? 1.0F : 0.6F);
                    float from = c < 2 ? s0 : s1;
                    this.at(b, m, px, py, depth, face == 0 ? cx + from : cx - from, low ? top + ph : top, light);
                }
            }
            if (any) {
                RenderSystem.setShaderTexture(0, face == 0 ? front : back);
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                BufferUploader.drawWithShader(b.buildOrThrow());
            } else {
                b.build();
            }
        }
        RenderSystem.enableCull();
    }

    // ---------------------------------------------------------------------
    // Opening
    // ---------------------------------------------------------------------

    /** The closed book falls into the light, its cover swings open and it slides to the middle; then the ribbons come out. */
    private void opening(GuiGraphics g, float t) {
        float fall = Motion.back(Mth.clamp(t / 0.34F, 0.0F, 1.0F));
        float swing = Motion.smooth(Mth.clamp((t - 0.30F) / 0.52F, 0.0F, 1.0F));
        int half = this.bookW / 2;
        float cx = this.bookX + half;
        float shift = -half / 2.0F * (1.0F - swing);
        // (the left half, cover and page, is what the back of the cover shows)
        before = aside(g, before, () -> {
            BookArt.cover(g, this.bookX, this.bookY, half, this.bookH, false);
            this.pages(g, place, -10000, -10000, BookPage.now() - this.written, true, false);
        });
        g.pose().pushPose();
        g.pose().translate(shift, (1.0F - fall) * 70.0F, 0.0F);
        g.pose().translate(cx + half / 2.0F, this.bookY + this.bookH / 2.0F, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees((1.0F - fall) * -9.0F));
        g.pose().scale(0.72F + 0.28F * fall, 0.72F + 0.28F * fall, 1.0F);
        g.pose().translate(-cx - half / 2.0F, -this.bookY - this.bookH / 2.0F, 0.0F);
        if (swing > 0.0F) {
            this.ribbons(g, -10000, -10000, Motion.out(Mth.clamp((t - 0.72F) / 0.28F, 0.0F, 1.0F)));
        }
        BookArt.cover(g, cx, this.bookY, half, this.bookH, true);
        this.pages(g, place, -10000, -10000, BookPage.now() - this.written, false, true);
        BookArt.spine(g, cx, this.bookY, this.bookH);
        g.flush();
        // the cover, stiff: it only turns
        float a = swing * Mth.PI;
        float x = Mth.cos(a);
        float z = Mth.sin(a);
        float near = 1.0F + 0.20F * z;
        float mid = this.bookY + this.bookH / 2.0F;
        float far = cx + half * x * near;
        float y0 = mid - this.bookH / 2.0F * near - z * 14.0F;
        float y1 = mid + this.bookH / 2.0F * near - z * 14.0F;
        float light = 1.0F - 0.40F * z;
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int l = (int) (light * 255.0F);
        int n = 16; // (in strips: a slanted sheet drawn whole would bend its picture)
        boolean front = x >= 0.0F;
        for (int i = 0; i < n; i++) {
            float s0 = i / (float) n;
            float s1 = (i + 1) / (float) n;
            for (int c = 0; c < 4; c++) {
                float s = c < 2 ? s0 : s1;
                boolean low = c == 1 || c == 2;
                float px = Mth.lerp(s, cx, far);
                float py = low ? Mth.lerp(s, this.bookY + this.bookH, y1) : Mth.lerp(s, this.bookY, y0);
                if (front) {
                    b.addVertex(m, px, py, 210.0F).setUv(s, low ? 1.0F : 0.0F).setColor(l, l, l, 255);
                } else {
                    this.at(b, m, px, py, 210.0F, cx - half * s, low ? this.bookY + this.bookH : this.bookY, light);
                }
            }
        }
        if (front) {
            AbstractTexture closed = Minecraft.getInstance().getTextureManager().getTexture(BookArt.CLOSED);
            RenderSystem.setShaderTexture(0, closed.getId());
        } else {
            RenderSystem.disableBlend();
            RenderSystem.setShaderTexture(0, before.getColorTextureId());
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableCull();
        g.pose().popPose();
        this.hits.clear();
        hint = null;
        float glow = Mth.sin(Mth.clamp((t - 0.3F) / 0.5F, 0.0F, 1.0F) * Mth.PI);
        if (glow > 0.01F) { // light comes out of it as it opens
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 230.0F);
            Motion.glow(g, cx + shift, mid, half * 0.7F, this.bookH * 0.6F, Motion.alpha(0.40F * glow, 0xFFE0A0));
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------------
    // Round the pages
    // ---------------------------------------------------------------------

    private static float shift(int chapter) {
        float to = chapter <= place.chapter ? -1.0F : 1.0F;
        return Motion.spring("book.ribbon." + chapter, to, to, 95.0F, 13.0F);
    }

    /** The chapters' ribbons: those behind on the left, those ahead on the right; they are pulled through with the leaves. */
    private void ribbons(GuiGraphics g, int mouseX, int mouseY, float out) {
        float margin = this.bookX - 3.0F;
        for (int i = 0; i < BookChapters.ALL.length; i++) {
            float at = shift(i);
            boolean right = at > 0.0F;
            boolean open = i == place.chapter;
            float y = this.bookY + 16 + i * Math.min(27.0F, (this.bookH - 52.0F) / BookChapters.ALL.length);
            String text = BookChapters.tab(i).getString();
            float scale = Mth.clamp((margin - 24.0F) / Math.max(1, this.font.width(text)), 0.6F, 1.0F);
            float full = Math.min(margin, this.font.width(text) * scale + 24.0F);
            float root = right ? this.bookX + this.bookW - 4.0F : this.bookX + 4.0F;
            float w = full * Math.min(1.12F, Math.abs(at)) * out;
            boolean over = Math.abs(at) > 0.8F && mouseY >= y && mouseY < y + BookArt.RIBBON_H
                    && (right ? mouseX > root + 4 && mouseX < root + w + 4 : mouseX < root - 4 && mouseX > root - w - 4);
            float pull = Motion.spring("book.pull." + i, 0.0F, over ? 1.0F : 0.0F, 260.0F, 12.0F);
            w += 4.0F * pull + (open ? 3.0F : 0.0F);
            if (w < 19.0F) {
                continue;
            }
            float sway = 0.7F * Mth.sin(Motion.time() * 1.4F + i * 1.7F);
            g.pose().pushPose();
            g.pose().translate(0.0F, sway + 1.5F * pull, 0.0F);
            BookArt.ribbon(g, root, y + 2, w, right, false); // (its own shadow first)
            BookArt.ribbon(g, root, y, w, right, open);
            float end = right ? root + w : root - w;
            float tx = right ? end - 12.0F - this.font.width(text) * scale : end + 12.0F;
            float shown = Mth.clamp(w / full * 3.0F - 2.0F, 0.0F, 1.0F);
            if (shown > 0.05F) {
                g.pose().translate(tx, y + 9.5F - 4.0F * scale, 0.0F);
                g.pose().scale(scale, scale, 1.0F);
                g.drawString(this.font, text, 0, 0, (int) (shown * 255.0F) << 24 | (open ? 0x4A2006 : 0xFFF2D0), false);
            }
            g.pose().popPose();
            int to = i;
            float x0 = Math.min(root, end);
            float x1 = Math.max(root, end);
            this.hits.add(new BookPage.Hit(x0, y, x1, y + BookArt.RIBBON_H, () -> {
                Motion.kick("book.pull." + to, 14.0F);
                this.go(to);
            }));
        }
    }

    private void arrows(GuiGraphics g, int mouseX, int mouseY) {
        float y = this.bookY + this.bookH - 13;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 280.0F);
        for (int side = 0; side < 2; side++) {
            int step = side == 0 ? -1 : 1;
            float x = side == 0 ? this.bookX - 7 : this.bookX + this.bookW - 13;
            boolean can = this.can(step);
            boolean over = mouseX >= x && mouseX < x + 20 && mouseY >= y && mouseY < y + 18;
            float nudge = can && over ? step * (0.8F + 0.8F * Mth.sin(Motion.time() * 9.0F)) : 0.0F;
            BookPage.stone(g, this.font, "book.arrow." + side, side == 0 ? "<" : ">", x + nudge, y, 20, 18, can, over);
            if (can) {
                String key = "book.arrow." + side + ".sink";
                this.hits.add(0, new BookPage.Hit(x, y, x + 20, y + 18, () -> {
                    Motion.kick(key, 30.0F);
                    this.leaf(step);
                }));
            }
        }
        g.pose().popPose();
    }

    private void done(GuiGraphics g, int mouseX, int mouseY) {
        float w = Math.min(170.0F, this.bookW * 0.42F);
        float x = (this.width - w) / 2.0F;
        float y = this.bookY + this.bookH + 5.0F;
        float in = Motion.spring("book.done.in", 0.0F, 1.0F, 120.0F, 14.0F);
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 18;
        BookPage.stone(g, this.font, "book.done", Component.translatable("screen.otherside.book.done").getString().toUpperCase(java.util.Locale.ROOT),
                x, y + (1.0F - in) * 24.0F, w, 18, true, over);
        this.hits.add(new BookPage.Hit(x, y, x + w, y + 18, this::onClose));
    }

    /** A slip of paper by the mouse. */
    private void tag(GuiGraphics g, Component text, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = this.font.split(text, 150);
        int w = 0;
        for (var line : lines) {
            w = Math.max(w, this.font.width(line));
        }
        int h = lines.size() * 10 + 6;
        w += 10;
        float x = Mth.clamp(mouseX + 9, 2, this.width - w - 2);
        float y = Mth.clamp(mouseY - h - 3, 2, this.height - h - 2);
        g.pose().pushPose();
        g.pose().translate(x, y, 330.0F);
        g.fill(2, 2, w + 2, h + 2, 0x60200800);
        g.fill(0, 0, w, h, 0xFF6B270A);
        g.fill(1, 1, w - 1, h - 1, 0xFFFBE7A4);
        g.fill(1, h - 2, w - 1, h - 1, 0xFFEAB75C);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(this.font, lines.get(i), 5, 4 + i * 10, BookPage.INK, false);
        }
        g.pose().popPose();
    }

    // ---------------------------------------------------------------------
    // The hand on it
    // ---------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && place.detail != null && this.from == null) {
            this.closeDetail();
            return true;
        }
        if (button != 0) {
            return false;
        }
        for (BookPage.Hit hit : List.copyOf(this.hits)) {
            if (mouseX >= hit.x0() && mouseX < hit.x1() && mouseY >= hit.y0() && mouseY < hit.y1()) {
                hit.act().run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D) {
            this.leaf(scrollY < 0.0D ? 1 : -1);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_PAGEDOWN) {
            this.leaf(1);
            return true;
        }
        if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_PAGEUP) {
            this.leaf(-1);
            return true;
        }
        if (key == InputConstants.KEY_BACKSPACE && place.detail != null) {
            this.closeDetail();
            return true;
        }
        if (key >= InputConstants.KEY_1 && key < InputConstants.KEY_1 + BookChapters.ALL.length) {
            this.go(key - InputConstants.KEY_1);
            return true;
        }
        if (super.keyPressed(key, scan, modifiers)) {
            return true;
        }
        if (this.minecraft.options.keyInventory.matches(key, scan)) {
            this.onClose();
            return true;
        }
        return false;
    }

    @Override
    public void removed() {
        this.from = null; // (it is drawn once more as it goes away, open and still)
        this.opened = Math.min(this.opened, BookPage.now() - (long) OPEN_MS);
        BookChapters.forget();
        BookChapters.play(SoundEvents.BOOK_PUT, 1.1F);
        for (RenderTarget target : new RenderTarget[]{before, after, blank}) {
            if (target != null) {
                target.destroyBuffers();
            }
        }
        before = null;
        after = null;
        blank = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
