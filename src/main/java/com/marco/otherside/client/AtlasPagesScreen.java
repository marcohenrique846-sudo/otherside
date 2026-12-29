package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.AtlasLeaf;
import com.marco.otherside.world.StarAtlas.Place;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 1.91.0: the atlas read as a book ({@link AtlasLeaf}): on the left of each opening a window into the night with the world
 * it tells of turning in it (or what the leaf is about), on the right its words and, in the margin, Mit's note in her own
 * hand. The leaves turn over the spine: the page narrows to its edge, shaded, and widens on the other side with the next
 * leaf's picture on its back. The Radiant Atlas has its own covers, paper and inks.
 */
public class AtlasPagesScreen extends Screen {

    /** How long a leaf takes to turn (ticks). */
    public static final int TURN = 9;

    /** One atlas's colours: cover, its rim, paper, the paper's edge, ink, titles, notes, the frame round the window, its night. */
    private record Theme(int cover, int rim, int paper, int edge, int ink, int title, int note, int frame, int night, int nightLow) {
    }

    private static final Theme STAR = new Theme(0x1E2C5E, 0xE8B83A, 0xF2E8CC, 0xCDBD96, 0x3A3040, 0x7A4A12, 0x2E5C9A, 0xB98A2E, 0x070A1C, 0x1A2350);
    private static final Theme RADIANT = new Theme(0xE9DCEB, 0xD98F8A, 0xFBF5FA, 0xD8C6DC, 0x3C3452, 0x9A4F86, 0x1F8AA0, 0xD9A08C, 0x150B30, 0x4A2A6E);

    private final Screen galaxy;
    private final boolean radiant;
    private final Theme theme;
    private final List<AtlasLeaf> leaves;
    private int leaf;
    /** The leaf being turned to (-1: none), and for how long. */
    private int next = -1;
    private int turning;
    private int ticks;
    @Nullable
    private LivingEntity mit;

    public AtlasPagesScreen(Screen galaxy, boolean radiant) {
        super(Component.translatable(radiant ? "item.otherside.radiant_atlas" : "item.otherside.star_atlas"));
        this.galaxy = galaxy;
        this.radiant = radiant;
        this.theme = radiant ? RADIANT : STAR;
        this.leaves = AtlasLeaf.of(radiant);
        if (com.marco.otherside.hearth.Hearthlands.clientReplaced) {
            this.leaves.remove(AtlasLeaf.HEARTHLANDS);
        }
    }

    @Override
    protected void init() {
        if (this.ticks == 0) {
            sound(0.9F);
        }
        this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(Component.translatable("atlas.otherside.leaves.back"), b -> this.onClose())
                .bounds(this.width / 2 - 60, this.height - 24, 120, 18).build());
    }

    private static void sound(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch, 1.0F));
    }

    /** Back to the galaxy. */
    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.galaxy);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Opens at leaf {@code index} at once (the demo). */
    public void show(int index) {
        this.leaf = Mth.clamp(index, 0, this.leaves.size() - 1);
        this.next = -1;
    }

    public int count() {
        return this.leaves.size();
    }

    /** Turns to the leaf {@code by} further on, if there is one. */
    public void turn(int by) {
        if (this.next >= 0) {
            this.leaf = this.next; // the one turning drops into place
            this.next = -1;
        }
        int to = this.leaf + by;
        if (to >= 0 && to < this.leaves.size()) {
            this.next = to;
            this.turning = 0;
            sound(by > 0 ? 1.0F : 0.85F);
        }
    }

    @Override
    public void tick() {
        this.ticks++;
        if (this.next >= 0 && ++this.turning >= TURN) {
            this.leaf = this.next;
            this.next = -1;
        }
    }

    // --- The book's place

    private int pageH() {
        return Math.min(this.height - 58, 226);
    }

    private int pageW() {
        return Math.min((this.width - 48) / 2, 208);
    }

    private int top() {
        return (this.height - 26 - this.pageH()) / 2 + 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, this.width, this.height, this.radiant ? 0xF0140A24 : 0xF0050714, this.radiant ? 0xF02A1638 : 0xF0141024);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        float time = this.ticks + partial;
        int cx = this.width / 2;
        int y = this.top();
        int w = this.pageW();
        int h = this.pageH();
        Theme c = this.theme;
        // it comes up into place
        float in = 1.0F - Mth.clamp(time / 7.0F, 0.0F, 1.0F);
        g.pose().pushPose();
        g.pose().translate(0.0F, in * in * 60.0F, 0.0F);
        // covers, their rim, the edges of the leaves under the open ones (thinner on the side already read)
        g.fill(cx - w - 7, y - 6, cx + w + 7, y + h + 6, 0xFF000000 | c.rim);
        g.fill(cx - w - 6, y - 5, cx + w + 6, y + h + 5, 0xFF000000 | c.cover);
        float read = this.leaves.size() < 2 ? 0.0F : this.leaf / (float) (this.leaves.size() - 1);
        for (int k = 3; k >= 1; k--) {
            int left = Math.round(k * (0.4F + 0.9F * read));
            int right = Math.round(k * (1.3F - 0.9F * read));
            int shade = 0xFF000000 | ((k & 1) == 0 ? c.edge : mix(c.edge, c.paper, 0.5F));
            g.fill(cx - w - left, y + k, cx, y + h - 3 + k, shade);
            g.fill(cx, y + k, cx + w + right, y + h - 3 + k, shade);
        }
        boolean forward = this.next > this.leaf;
        AtlasLeaf now = this.leaves.get(this.leaf);
        if (this.next < 0) {
            this.page(g, now, true, cx, y, w, h, 1.0F, time, partial, mouseX, mouseY);
            this.page(g, now, false, cx, y, w, h, 1.0F, time, partial, mouseX, mouseY);
        } else {
            AtlasLeaf to = this.leaves.get(this.next);
            float k = AtlasPagesScreen.ease((this.turning + partial) / TURN);
            float cos = Mth.cos(k * Mth.PI);
            // lying still: what the turning page uncovers, and what it will cover
            this.page(g, forward ? now : to, true, cx, y, w, h, 1.0F, time, partial, mouseX, mouseY);
            this.page(g, forward ? to : now, false, cx, y, w, h, 1.0F, time, partial, mouseX, mouseY);
            // its shadow on them, then the page itself: one side until it stands on edge, then the other
            boolean onRight = forward == cos > 0.0F;
            int reach = Math.round(w * Math.abs(cos));
            int dark = (int) (70.0F * Mth.sin(k * Mth.PI)) << 24;
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 150.0F);
            g.fill(cx, y, onRight ? cx + w : cx - w, y + h, dark);
            g.pose().popPose();
            if (reach > 1) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 200.0F);
                AtlasLeaf shown = onRight == forward ? now : to;
                this.page(g, shown, !onRight, cx, y - Math.round(3.0F * Mth.sin(k * Mth.PI)), w, h, Math.abs(cos), time, partial, mouseX, mouseY);
                g.pose().popPose();
            }
        }
        // the fold
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 300.0F);
        for (int k = 0; k < 7; k++) {
            int a = (int) (46.0F * (1.0F - k / 7.0F)) << 24;
            g.fill(cx - k - 1, y, cx - k, y + h, a);
            g.fill(cx + k, y, cx + k + 1, y + h, a);
        }
        // the corners one clicks
        boolean near = mouseY > y && mouseY < y + h;
        if (this.leaf > 0) {
            this.arrow(g, cx - w + 8, y + h - 12, -1, near && mouseX < cx && mouseX > cx - w);
        }
        if (this.leaf < this.leaves.size() - 1) {
            this.arrow(g, cx + w - 8, y + h - 12, 1, near && mouseX > cx && mouseX < cx + w);
        }
        g.pose().popPose();
        g.pose().popPose();
        g.drawCenteredString(this.font, Component.translatable("atlas.otherside.leaves.hint"), cx, 2, 0x9A90B8);
    }

    private void arrow(GuiGraphics g, int x, int y, int way, boolean lit) {
        int color = 0xFF000000 | (lit ? this.theme.note : this.theme.rim);
        for (int k = 0; k < 4; k++) {
            g.fill(x - way * k, y - k, x - way * k + 1, y + k + 1, color);
        }
    }

    // --- A page

    /** The {@code left} or right page of {@code leaf}, narrowed toward the spine to {@code wide} of its width (while it turns). */
    private void page(GuiGraphics g, AtlasLeaf leaf, boolean left, int cx, int y, int w, int h, float wide, float time, float partial, int mouseX, int mouseY) {
        Theme c = this.theme;
        g.flush();
        g.pose().pushPose();
        g.pose().translate(cx, y, 0.0F);
        g.pose().scale(wide, 1.0F, 1.0F);
        int x0 = left ? -w : 0;
        g.fill(x0, 0, x0 + w, h, 0xFF000000 | c.paper);
        // age: the paper a little darker toward its rim
        for (int k = 0; k < 5; k++) {
            int a = (int) (26.0F * (1.0F - k / 5.0F)) << 24 | c.edge & 0xFFFFFF;
            g.fill(x0, k, x0 + w, k + 1, a);
            g.fill(x0, h - k - 1, x0 + w, h - k, a);
        }
        if (left) {
            this.picture(g, leaf, x0 + 12, 12, w - 24, h - 34, wide, time, partial, mouseX, mouseY);
            g.flush();
        } else {
            this.words(g, leaf, x0 + 14, w - 27, h);
        }
        String number = Component.translatable("atlas.otherside.leaves.map", this.leaves.indexOf(leaf) + 1, this.leaves.size()).getString();
        if (left) {
            g.drawString(this.font, number, x0 + w / 2 - this.font.width(number) / 2, h - 15, 0xFF000000 | mix(c.ink, c.paper, 0.45F), false);
        }
        if (wide < 1.0F) {
            g.pose().translate(0.0F, 0.0F, 60.0F);
            g.fill(x0, 0, x0 + w, h, (int) (90.0F * (1.0F - wide)) << 24 | 0x100818);
        }
        g.flush();
        g.pose().popPose();
    }

    private void words(GuiGraphics g, AtlasLeaf leaf, int x, int w, int h) {
        Theme c = this.theme;
        Component title = Component.translatable(leaf.key("title")).withStyle(ChatFormatting.BOLD);
        int y = 13;
        for (FormattedCharSequence line : this.font.split(title, w)) {
            g.drawString(this.font, line, x, y, 0xFF000000 | c.title, false);
            y += 10;
        }
        g.fill(x, y + 1, x + w, y + 2, 0xFF000000 | c.frame);
        g.fill(x + w / 2 - 2, y - 1, x + w / 2 + 2, y + 4, 0xFF000000 | c.frame);
        y += 9;
        for (FormattedCharSequence line : this.font.split(Component.translatable(leaf.key("body")), w)) {
            g.drawString(this.font, line, x, y, 0xFF000000 | c.ink, false);
            y += 9;
        }
        // her note, written a little askew at the foot
        List<FormattedCharSequence> note = this.font.split(Component.translatable(leaf.key("note")).withStyle(ChatFormatting.ITALIC), w - 12);
        int foot = Math.max(y + 7, h - 22 - note.size() * 9);
        g.pose().pushPose();
        g.pose().translate(x + 6.0F, foot, 0.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-1.6F));
        for (int i = 0; i < note.size(); i++) {
            g.drawString(this.font, note.get(i), 0, i * 9, 0xFF000000 | c.note, false);
        }
        g.pose().popPose();
    }

    /** The window into the night, and what turns in it. */
    private void picture(GuiGraphics g, AtlasLeaf leaf, int x, int y, int w, int h, float wide, float time, float partial, int mouseX, int mouseY) {
        Theme c = this.theme;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF000000 | c.frame);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000 | c.paper);
        g.fillGradient(x, y, x + w, y + h, 0xFF000000 | c.night, 0xFF000000 | c.nightLow);
        for (int[] corner : new int[][]{{x - 4, y - 4}, {x + w, y - 4}, {x - 4, y + h}, {x + w, y + h}}) {
            g.fill(corner[0], corner[1], corner[0] + 4, corner[1] + 4, 0xFF000000 | c.rim);
        }
        for (int i = 0; i < 46; i++) {
            float sx = Mth.frac(Mth.sin(i * 12.9898F + leaf.ordinal()) * 43758.547F);
            float sy = Mth.frac(Mth.sin(i * 78.233F + leaf.ordinal() * 3.1F) * 12543.123F);
            int a = (int) (90.0F + 110.0F * Mth.sin(time * 0.08F + i * 1.7F));
            if (a > 20) {
                int px = x + 2 + (int) (sx * (w - 4));
                int py = y + 2 + (int) (sy * (h - 4));
                g.fill(px, py, px + 1, py + 1, a << 24 | (i % 5 == 0 ? 0xFFE0A8 : 0xDDE8FF));
            }
        }
        g.flush();
        float mx = x + w / 2.0F;
        float my = y + h * 0.5F;
        if (leaf.place != null) {
            this.world(g, leaf.place, mx, my + h * 0.03F, Math.min(w, h), time);
            return;
        }
        if (leaf == AtlasLeaf.LETTER && wide > 0.98F && this.minecraft != null && this.minecraft.level != null) {
            // the one who wrote it (she does not narrow with the page: only shown lying flat)
            if (this.mit == null) {
                this.mit = OtherSide.MIT_OLDER.get().create(this.minecraft.level);
            }
            if (this.mit != null) {
                Matrix4f at = g.pose().last().pose();
                int ax = Math.round(at.m30());
                int ay = Math.round(at.m31());
                g.pose().pushPose();
                g.pose().last().pose().identity();
                g.pose().translate(0.0F, 0.0F, at.m32());
                this.mit.tickCount = this.ticks;
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, ax + x, ay + y, ax + x + w, ay + y + h, (int) (h * 0.37F), 0.0F, mouseX, mouseY, this.mit);
                g.pose().popPose();
            }
            return;
        }
        ItemStack[] items = switch (leaf) {
            case GUIDE -> new ItemStack[]{new ItemStack(this.radiant ? OtherSide.RADIANT_ATLAS.get() : OtherSide.STAR_ATLAS.get())};
            case GLUED -> new ItemStack[]{new ItemStack(Items.MOSSY_COBBLESTONE), new ItemStack(Items.GLOW_BERRIES)};
            case GUARDIANS -> new ItemStack[]{new ItemStack(Items.WITHER_SKELETON_SKULL), new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.SHIELD)};
            default -> new ItemStack[]{new ItemStack(Items.TRIPWIRE_HOOK), new ItemStack(Items.LANTERN), new ItemStack(Items.SPYGLASS)};
        };
        float size = items.length == 1 ? h * 0.62F : h * 0.32F;
        for (int i = 0; i < items.length; i++) {
            // in a ring, bobbing each at its own time
            float a = i * Mth.TWO_PI / items.length - Mth.HALF_PI + Mth.sin(time * 0.02F) * 0.2F;
            float r = items.length == 1 ? 0.0F : h * 0.2F;
            g.pose().pushPose();
            g.pose().translate(mx + Mth.cos(a) * r - size / 2.0F, my + Mth.sin(a) * r - size / 2.0F + Mth.sin(time * 0.07F + i * 2.0F) * 2.5F, 0.0F);
            g.pose().scale(size / 16.0F, size / 16.0F, 0.3F);
            g.renderItem(items[i], 0, 0);
            g.pose().popPose();
        }
    }

    /** The world: its little isle of blocks turning (the Overworld: its planet). */
    private void world(GuiGraphics g, Place place, float mx, float my, float room, float time) {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (!AtlasIslands.isIsland(place)) {
            int s = Math.round(room * 0.52F);
            g.blit(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/star_atlas/planet_" + place.id() + ".png"),
                    Math.round(mx) - s / 2, Math.round(my) - s / 2 + Math.round(Mth.sin(time * 0.06F) * 2.0F), 0, 0.0F, 0.0F, s, s, s, s);
            g.flush();
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int side = Math.round(room);
        float bob = Mth.sin(time * 0.06F) * 2.0F;
        // the tall ones smaller, each with its middle in the window's
        int low = 0;
        int high = 0;
        for (AtlasIslandModels.Block b : AtlasIslandModels.model(place)) {
            low = Math.min(low, b.y());
            high = Math.max(high, b.y());
        }
        float size = 104.0F * Math.min(1.0F, 15.0F / (high - low + 1.0F));
        float middle = -(high + low) / 2.0F * size / (AtlasIslandModels.R + 0.5F);
        AtlasIslands.draw(buf, m, (px, py, pz) -> {
            float[] p = AtlasView.project(px, py, pz, 0.0F, 24.0F, 300.0F, side, side);
            if (p != null) {
                p[0] += mx - side / 2.0F;
                p[1] += my - side / 2.0F + bob;
            }
            return p;
        }, place, 0.0F, middle, 0.0F, size, time * 0.02F, 1.0F, 1.0F);
        var mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
    }

    private static float ease(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    private static int mix(int a, int b, float k) {
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255);
        int l = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    // --- Turning them

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int cx = this.width / 2;
        if (button == 0 && mouseY > this.top() && mouseY < this.top() + this.pageH() && Math.abs(mouseX - cx) < this.pageW()) {
            this.turn(mouseX > cx ? 1 : -1);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D) {
            this.turn(scrollY < 0.0D ? 1 : -1);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_LEFT) {
            this.turn(key == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
