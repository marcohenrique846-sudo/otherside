package com.marco.otherside.client.magic;

import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.magic.BuildShapes;
import com.marco.otherside.magic.Building;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Building's wheel (1.58.0; after Effortless Building's radial menu since 1.61.0), opened by holding V with Building
 * chosen: the twelve shapes on a ring round the middle, the one pointed at raised and named, the middle telling what it
 * does and how many taps mark it. Letting go of V (or clicking, or a number key) over a shape picks it
 * ({@link MagicPayloads.Action#BUILD_MODE}). On the right, the options (fill, build or dig, what building may cover); on
 * the left, undo and redo and the modifiers (mirrors, radial mirror, array, their centre). Those are clicked while V is
 * held; letting go over them changes no shape. It opens out with a little overshoot.
 */
public class BuildModeScreen extends Screen {

    private static final int GREEN = 0xFF7FE0A0;
    private static final int GREEN_LIGHT = 0xFFC8FFD8;
    private static final int GOLD = 0xFFE8C070;
    private static final int CENTER = 44;
    private static final int RING = 92;
    private static final int HALF = 12;
    private static final int PANEL = 104;
    private static final int ROW = 13;

    private final Building.Shape[] modes = Building.Shape.values();
    private int age;
    private boolean done;
    /** Where the beam points (radians from the top). */
    private float beam;
    /** Picks when V is let go (false: only by clicking, for the demo). */
    private final boolean held;
    private final float[] lift = new float[Building.Shape.values().length];
    private final float[] liftO = new float[Building.Shape.values().length];
    /** The buttons of the side panels, laid out on each frame. */
    private final List<Button> buttons = new ArrayList<>();

    /** A button of a side panel: its place, its words, whether it is on, and what clicking it does. */
    private record Button(int x, int y, int w, Component text, boolean on, boolean enabled, Runnable click) {
        boolean over(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + ROW - 1;
        }
    }

    public BuildModeScreen() {
        this(true);
    }

    public BuildModeScreen(boolean held) {
        super(Component.translatable("screen.otherside.build.title"));
        this.held = held;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float in = Motion.smooth((this.age + partialTick) / 5.0F);
        g.fillGradient(0, 0, this.width, this.height, Motion.alpha(0.31F * in, 0x000000), Motion.alpha(0.56F * in, 0x000000));
        Motion.glow(g, this.width / 2.0F, this.height / 2.0F, this.ring() * 1.9F, this.ring() * 1.9F, Motion.alpha(0.2F * in, 0x2FA84A));
        Motion.motes(g, 0, 0, this.width, this.height, 40, 12.0F, mouseX, mouseY, 0.5F * in, 0x7FE0A0, 0xFFE6A0);
    }

    private int ring() {
        return Math.max(56, Math.min(RING, Math.min(this.height / 2 - 34, this.width / 2 - PANEL - 16 - HALF)));
    }

    /** Opening: eases out past its size and settles (a UI entrance). */
    private float open(float partialTick) {
        float x = Mth.clamp((this.age + partialTick) / 6.0F, 0.0F, 1.0F) - 1.0F;
        float s = 1.6F;
        return x * x * ((s + 1.0F) * x + s) + 1.0F;
    }

    /** Where shape {@code i} sits: the first at the top, clockwise. */
    private float[] slot(int i, float open) {
        double angle = -Math.PI / 2.0D + Math.PI * 2.0D * i / this.modes.length;
        float r = this.ring() * open;
        return new float[]{this.width / 2.0F + (float) Math.cos(angle) * r, this.height / 2.0F + (float) Math.sin(angle) * r};
    }

    /** The shape pointed at (-1: the middle; -2: the side panels). */
    private int pointed(double mouseX, double mouseY) {
        double dx = mouseX - this.width / 2.0D;
        double dy = mouseY - this.height / 2.0D;
        if (Math.abs(dx) > this.ring() + HALF + 8) {
            return -2;
        }
        if (dx * dx + dy * dy < CENTER * CENTER * 0.6D) {
            return -1;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        int n = this.modes.length;
        return Math.floorMod((int) Math.round(angle / (Math.PI * 2.0D) * n), n);
    }

    private static Building.Shape current() {
        return BuildClicks.shape();
    }

    /** Lays the side panels' buttons out (the options on the right, the modifiers on the left). */
    private void layout() {
        this.buttons.clear();
        Building.Shape now = current();
        int top = this.height / 2 - 6 * ROW;
        int right = this.width - PANEL - 8;
        int y = top;
        // the fill
        y += ROW; // (its title)
        for (BuildShapes.Fill f : BuildShapes.Fill.values()) {
            boolean enabled = now.fills && (f != BuildShapes.Fill.SKELETON || now.skeleton());
            this.buttons.add(new Button(right, y, PANEL, Component.translatable(f.nameKey()), BuildClicks.fillFor(now) == f, enabled, () -> BuildClicks.fill = f));
            y += ROW;
        }
        y += ROW + 4;
        for (BuildShapes.Action a : BuildShapes.Action.values()) {
            this.buttons.add(new Button(right, y, PANEL, Component.translatable(a.nameKey()), BuildClicks.action == a, true, () -> BuildClicks.action = a));
            y += ROW;
        }
        y += ROW + 4;
        for (BuildShapes.Replace r : BuildShapes.Replace.values()) {
            this.buttons.add(new Button(right, y, PANEL, Component.translatable(r.nameKey()), BuildClicks.replace == r, BuildClicks.action == BuildShapes.Action.BUILD,
                    () -> BuildClicks.replace = r));
            y += ROW;
        }
        // the left: undo, redo, the modifiers
        int left = 8;
        y = top + ROW;
        boolean learned = BuildClicks.level() > 0;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.undo"), false, learned,
                () -> MagicClient.send(MagicPayloads.Action.BUILD_UNDO, Spell.BUILD)));
        y += ROW;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.redo"), false, learned,
                () -> MagicClient.send(MagicPayloads.Action.BUILD_REDO, Spell.BUILD)));
        y += 2 * ROW + 4;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.mod.mirror_x"), BuildClicks.mirrorX, true, () -> {
            BuildClicks.mirrorX = !BuildClicks.mirrorX;
            centerIfFirst();
        }));
        y += ROW;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.mod.mirror_z"), BuildClicks.mirrorZ, true, () -> {
            BuildClicks.mirrorZ = !BuildClicks.mirrorZ;
            centerIfFirst();
        }));
        y += ROW;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.mod.radial"), BuildClicks.radial, true, () -> {
            BuildClicks.radial = !BuildClicks.radial;
            centerIfFirst();
        }));
        y += ROW;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.mod.array", BuildClicks.array), BuildClicks.array > 1, true, () -> {
            BuildClicks.array = BuildClicks.array % BuildShapes.Modifiers.MAX_ARRAY + 1;
            centerIfFirst();
        }));
        y += ROW;
        this.buttons.add(new Button(left, y, PANEL, Component.translatable("build.otherside.mod.center"), false, true, BuildClicks::centerHere));
    }

    /** The first modifier turned on: its centre where the player stands. */
    private static void centerIfFirst() {
        int on = (BuildClicks.mirrorX ? 1 : 0) + (BuildClicks.mirrorZ ? 1 : 0) + (BuildClicks.radial ? 1 : 0) + (BuildClicks.array > 1 ? 1 : 0);
        if (on == 1) {
            BuildClicks.centerHere();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.layout();
        float open = this.open(partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int hit = this.pointed(mouseX, mouseY);
        Building.Shape now = current();

        // the ring, and a soft arc under the one pointed at
        int ring = Math.round(this.ring() * Math.min(open, 1.05F));
        for (int i = 0; i < 200; i++) {
            double a = Math.PI * 2.0D * i / 200.0D;
            int px = cx + (int) Math.round(Math.cos(a) * ring);
            int py = cy + (int) Math.round(Math.sin(a) * ring);
            int sector = Math.floorMod((int) Math.round((a + Math.PI / 2.0D) / (Math.PI * 2.0D) * this.modes.length), this.modes.length);
            g.fill(px, py, px + 1, py + 1, sector == hit ? 0xE0C8FFD8 : 0x707FE0A0);
        }
        for (int i = 0; i < 3; i++) { // lights running round it, each with its trail
            for (int k = 0; k < 14; k++) {
                float a = Motion.time() * 0.7F + i * Mth.TWO_PI / 3.0F - k * 0.035F;
                float size = 5.0F - k * 0.3F;
                Motion.glow(g, cx + Mth.cos(a) * ring, cy + Mth.sin(a) * ring, size, size, Motion.alpha(0.55F * (1.0F - k / 14.0F), 0xB8FFC8));
            }
        }
        // a beam from the middle to the one pointed at, following it round
        float point = Motion.hover("build.point", hit >= 0);
        if (hit >= 0) {
            float to = Mth.TWO_PI * hit / this.modes.length;
            this.beam += Mth.wrapDegrees((to - this.beam) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * (1.0F - (float) Math.exp(-16.0F * Motion.dt()));
        }
        if (point > 0.02F) {
            float a = this.beam - Mth.HALF_PI;
            Motion.line(g, cx + Mth.cos(a) * 24.0F, cy + Mth.sin(a) * 24.0F, cx + Mth.cos(a) * ring, cy + Mth.sin(a) * ring, 3.0F,
                    0x005FE87A, Motion.alpha(0.6F * point, 0xB8FFC8));
        }
        g.drawCenteredString(this.font, this.title, cx, Math.max(4, cy - ring - HALF - 18), GREEN);

        for (int i = 0; i < this.modes.length; i++) {
            Building.Shape mode = this.modes[i];
            float l = Mth.lerp(partialTick, this.liftO[i], this.lift[i]);
            float[] at = this.slot(i, open);
            int half = HALF + Math.round(3.0F * l);
            int x0 = Math.round(at[0]) - half;
            int y0 = Math.round(at[1]) - half - Math.round(2.0F * l);
            int accent = mode.marked() ? GREEN : GOLD;
            if (l > 0.02F) {
                Motion.glow(g, x0 + half, y0 + half, half * 2.0F, half * 2.0F, Motion.alpha(0.45F * l, accent));
            }
            g.fill(x0, y0, x0 + half * 2, y0 + half * 2, Motion.mix(0xC0101A14, 0xE0163A24, l));
            g.renderOutline(x0, y0, half * 2, half * 2, i == hit ? GREEN_LIGHT : mode == now ? accent : (accent & 0xFFFFFF) | 0x70000000);
            if (mode == now) {
                g.renderOutline(x0 - 2, y0 - 2, half * 2 + 4, half * 2 + 4, (accent & 0xFFFFFF) | 0x90000000);
                Motion.runner(g, x0 - 2, y0 - 2, half * 2 + 4, half * 2 + 4, Motion.time() * 0.4F, 30.0F, 0xFFFFFF, 0.9F);
            }
            g.pose().pushPose();
            float scale = 1.0F + 0.25F * l;
            g.pose().translate(x0 + half - 8.0F * scale, y0 + half - 8.0F * scale, 0.0F);
            g.pose().scale(scale, scale, 1.0F);
            g.renderItem(new ItemStack(mode.icon), 0, 0);
            g.pose().popPose();
            if (i < 9) {
                g.pose().pushPose();
                g.pose().translate(x0 + 2, y0 + 2, 200.0F);
                g.pose().scale(0.7F, 0.7F, 1.0F);
                g.drawString(this.font, String.valueOf(i + 1), 0, 0, 0xA0FFFFFF, true);
                g.pose().popPose();
            }
            if (i == hit) {
                g.drawCenteredString(this.font, Component.translatable(mode.nameKey()), Math.round(at[0]), y0 + half * 2 + 3, GREEN_LIGHT);
            }
        }

        // the middle: what the pointed (or current) shape does
        Building.Shape shown = hit >= 0 ? this.modes[hit] : now;
        g.fill(cx - CENTER, cy - 28, cx + CENTER, cy + 28, 0xD0101A14);
        g.renderOutline(cx - CENTER, cy - 28, CENTER * 2, 56, hit == -1 ? GREEN_LIGHT : 0x807FE0A0);
        g.drawCenteredString(this.font, Component.translatable(shown.nameKey()), cx, cy - 24, shown.marked() ? GREEN_LIGHT : GOLD);
        List<FormattedCharSequence> lines = this.font.split(Component.translatable(shown.descKey()), (int) ((CENTER * 2 - 6) / 0.7F));
        g.pose().pushPose();
        g.pose().translate(cx, cy - 13, 0.0F);
        g.pose().scale(0.7F, 0.7F, 1.0F);
        for (int k = 0; k < Math.min(4, lines.size()); k++) {
            g.drawCenteredString(this.font, lines.get(k), 0, k * 9, 0xFFD0E0D8);
        }
        g.pose().popPose();
        Component foot = shown.marked() ? Component.translatable("screen.otherside.build.taps", shown.clicks)
                : Component.translatable("screen.otherside.build.mana", shown.mana());
        g.pose().pushPose();
        g.pose().translate(cx, cy + 18, 0.0F);
        float fit = Math.min(0.8F, (CENTER * 2 - 8) / (float) Math.max(1, this.font.width(foot)));
        g.pose().scale(fit, fit, 1.0F);
        g.drawCenteredString(this.font, foot, 0, 0, 0xFF8FD8FF);
        g.pose().popPose();

        // the side panels
        int top = this.height / 2 - 6 * ROW;
        int right = this.width - PANEL - 8;
        // (each comes in from its side)
        float in = Motion.back((this.age + partialTick - 1.0F) / 7.0F);
        float away = (1.0F - in) * (PANEL + 14.0F);
        g.pose().pushPose();
        g.pose().translate(away, 0.0F, 0.0F);
        panelBack(g, right, top, 11 * ROW + 10);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(-away, 0.0F, 0.0F);
        panelBack(g, 8, top, 9 * ROW + 6);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(away, 0.0F, 0.0F);
        g.drawString(this.font, Component.translatable("screen.otherside.build.fill"), right + 2, top + 2, GOLD, true);
        g.drawString(this.font, Component.translatable("screen.otherside.build.action"), right + 2, top + 4 * ROW + 6, GOLD, true);
        g.drawString(this.font, Component.translatable("screen.otherside.build.replace"), right + 2, top + 7 * ROW + 10, GOLD, true);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(-away, 0.0F, 0.0F);
        g.drawString(this.font, Component.translatable("screen.otherside.build.history"), 10, top + 2, GOLD, true);
        g.drawString(this.font, Component.translatable("screen.otherside.build.modifiers"), 10, top + 3 * ROW + 6, GOLD, true);
        g.pose().popPose();
        for (Button b : this.buttons) {
            boolean over = b.enabled() && b.over(mouseX, mouseY);
            // the light spreads through it from its left, its words lean out, and what is on keeps its mark
            String key = "build." + b.x() + "." + b.y();
            float lit = Motion.hover(key, over);
            float on = Motion.ease(key + ".on", b.on() ? 1.0F : 0.0F, b.on() ? 1.0F : 0.0F, 14.0F);
            g.pose().pushPose();
            g.pose().translate(b.x() < cx ? -away : away, 0.0F, 0.0F);
            Motion.box(g, b.x(), b.y(), b.x() + b.w(), b.y() + ROW - 1, Motion.mix(0xB0141C18, 0xD01E3A2A, on));
            Motion.across(g, b.x(), b.y(), b.x() + b.w() * Math.min(1.0F, lit), b.y() + ROW - 1, Motion.alpha(0.8F * Math.min(1.0F, lit), 0x2A6A42), Motion.alpha(0.3F * Math.min(1.0F, lit), 0x2A6A42));
            Motion.box(g, b.x(), b.y() + (ROW - 1) * 0.5F * (1.0F - on), b.x() + 2, b.y() + (ROW - 1) * (0.5F + 0.5F * on), GREEN);
            int color = !b.enabled() ? 0xFF606A64 : Motion.mix(Motion.mix(0xFFC0CCC4, 0xFFFFFFFF, Math.min(1.0F, lit)), GREEN_LIGHT, on);
            g.pose().translate(3.0F * lit, 0.0F, 0.0F);
            g.drawString(this.font, b.text(), b.x() + 6, b.y() + 2, color, false);
            g.pose().popPose();
        }

        int y = Math.min(this.height - 14, cy + ring + HALF + 14);
        g.drawCenteredString(this.font, Component.translatable("screen.otherside.build.hint"), cx, y, 0xFFA8B8B0);
    }

    private static void panelBack(GuiGraphics g, int x, int y, int h) {
        g.fill(x - 3, y - 3, x + PANEL + 3, y + h, 0x90080C0A);
        g.renderOutline(x - 3, y - 3, PANEL + 6, h + 3, 0x607FE0A0);
    }

    @Override
    public void tick() {
        this.age++;
        double scale = this.minecraft.getWindow().getGuiScale();
        int hit = this.pointed(this.minecraft.mouseHandler.xpos() / scale, this.minecraft.mouseHandler.ypos() / scale);
        for (int i = 0; i < this.lift.length; i++) {
            this.liftO[i] = this.lift[i];
            this.lift[i] += ((i == hit ? 1.0F : 0.0F) - this.lift[i]) * 0.45F;
        }
        // letting go of V picks
        var key = MagicClient.CAST_KEY.getKey();
        long window = this.minecraft.getWindow().getWindow();
        boolean down = key.getType() == InputConstants.Type.KEYSYM ? InputConstants.isKeyDown(window, key.getValue())
                : key.getType() == InputConstants.Type.MOUSE && GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        if (this.held && !down && this.age > 1) {
            this.choose(hit);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.layout();
            for (Button b : this.buttons) {
                if (b.enabled() && b.over(mouseX, mouseY)) {
                    b.click().run();
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.3F));
                    return true;
                }
            }
            int hit = this.pointed(mouseX, mouseY);
            if (hit >= -1) {
                this.choose(hit);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            this.choose(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Picks shape {@code i} (-1 or -2: keeps the current one) and closes. */
    private void choose(int i) {
        if (this.done) {
            return;
        }
        this.done = true;
        if (i >= 0 && i < this.modes.length && this.modes[i] != current()) {
            PacketDistributor.sendToServer(new MagicPayloads.Action(MagicPayloads.Action.BUILD_MODE, i));
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F));
        }
        this.onClose();
    }

    /** Development aid (the demo): picks shape {@code i} as if clicked. */
    public void pick(int i) {
        this.choose(i);
    }
}
