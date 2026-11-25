package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Building;
import com.marco.otherside.magic.MagicPayloads;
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

import java.util.List;

/**
 * Building's wheel of modes (1.58.0), opened by holding V with Building chosen: the eight modes on a ring round the middle
 * (the four it builds on the right, in green; the four that dig and level on the left, in gold), the one pointed at raised and named, the middle telling
 * what it does and what it costs. Letting go of V (or clicking, or a number key 1 to 8) over a mode picks it
 * ({@link MagicPayloads.Action#BUILD_MODE}); over the middle nothing changes. It opens out with a little overshoot.
 */
public class BuildModeScreen extends Screen {

    private static final int GREEN = 0xFF7FE0A0;
    private static final int GREEN_LIGHT = 0xFFC8FFD8;
    private static final int GOLD = 0xFFE8C070;
    private static final int CENTER = 40;
    private static final int RING = 86;
    private static final int HALF = 15;

    private final Building.Shape[] modes = Building.Shape.values();
    private int age;
    private boolean done;
    /** Picks when V is let go (false: only by clicking, for the demo). */
    private final boolean held;
    /** The mode lit last (it eases up and down). */
    private final float[] lift = new float[Building.Shape.values().length];
    private final float[] liftO = new float[Building.Shape.values().length];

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
        g.fillGradient(0, 0, this.width, this.height, 0x50000000, 0x90000000);
    }

    private int ring() {
        return Math.min(RING, Math.min(this.width, this.height) / 2 - 36);
    }

    /** Opening: eases out past its size and settles (a UI entrance). */
    private float open(float partialTick) {
        float x = Mth.clamp((this.age + partialTick) / 6.0F, 0.0F, 1.0F) - 1.0F;
        float s = 1.6F;
        return x * x * ((s + 1.0F) * x + s) + 1.0F;
    }

    /** Where mode {@code i} sits: the first at the top, clockwise. */
    private float[] slot(int i, float open) {
        double angle = -Math.PI / 2.0D + Math.PI * 2.0D * i / this.modes.length;
        float r = this.ring() * open;
        return new float[]{this.width / 2.0F + (float) Math.cos(angle) * r, this.height / 2.0F + (float) Math.sin(angle) * r};
    }

    /** The mode pointed at (-1: the middle). */
    private int pointed(double mouseX, double mouseY) {
        double dx = mouseX - this.width / 2.0D;
        double dy = mouseY - this.height / 2.0D;
        if (dx * dx + dy * dy < CENTER * CENTER * 0.6D) {
            return -1;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        int n = this.modes.length;
        return Math.floorMod((int) Math.round(angle / (Math.PI * 2.0D) * n), n);
    }

    private static Building.Shape current() {
        MagicPayloads.Sync state = MagicClient.state();
        return Building.Shape.byIndex(state == null ? 0 : state.buildMode());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        float open = this.open(partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int hit = this.pointed(mouseX, mouseY);
        Building.Shape now = current();

        // the ring, and a soft arc under the one pointed at
        int ring = Math.round(this.ring() * Math.min(open, 1.05F));
        for (int i = 0; i < 160; i++) {
            double a = Math.PI * 2.0D * i / 160.0D;
            int px = cx + (int) Math.round(Math.cos(a) * ring);
            int py = cy + (int) Math.round(Math.sin(a) * ring);
            int sector = Math.floorMod((int) Math.round((a + Math.PI / 2.0D) / (Math.PI * 2.0D) * this.modes.length), this.modes.length);
            g.fill(px, py, px + 1, py + 1, sector == hit ? 0xE0C8FFD8 : 0x707FE0A0);
        }
        g.drawCenteredString(this.font, this.title, cx, Math.max(4, cy - ring - HALF - 18), GREEN);

        for (int i = 0; i < this.modes.length; i++) {
            Building.Shape mode = this.modes[i];
            float l = Mth.lerp(partialTick, this.liftO[i], this.lift[i]);
            float[] at = this.slot(i, open);
            int half = HALF + Math.round(3.0F * l);
            int x0 = Math.round(at[0]) - half;
            int y0 = Math.round(at[1]) - half - Math.round(2.0F * l);
            int accent = mode.builds() ? GREEN : GOLD;
            g.fill(x0, y0, x0 + half * 2, y0 + half * 2, i == hit ? 0xE0163A24 : 0xC0101A14);
            g.renderOutline(x0, y0, half * 2, half * 2, i == hit ? GREEN_LIGHT : mode == now ? accent : (accent & 0xFFFFFF) | 0x70000000);
            if (mode == now) {
                g.renderOutline(x0 - 2, y0 - 2, half * 2 + 4, half * 2 + 4, (accent & 0xFFFFFF) | 0x90000000);
            }
            g.pose().pushPose();
            float scale = 1.25F + 0.25F * l;
            g.pose().translate(x0 + half - 8.0F * scale, y0 + half - 8.0F * scale, 0.0F);
            g.pose().scale(scale, scale, 1.0F);
            g.renderItem(new ItemStack(mode.icon), 0, 0);
            g.pose().popPose();
            g.drawString(this.font, String.valueOf(i + 1), x0 + 2, y0 + 2, 0xA0FFFFFF, true);
            if (i == hit) {
                g.drawCenteredString(this.font, Component.translatable(mode.nameKey()), Math.round(at[0]), y0 + half * 2 + 3, GREEN_LIGHT);
            }
        }

        // the middle: what the pointed (or current) mode does and costs
        Building.Shape shown = hit >= 0 ? this.modes[hit] : now;
        g.fill(cx - CENTER, cy - 26, cx + CENTER, cy + 26, 0xD0101A14);
        g.renderOutline(cx - CENTER, cy - 26, CENTER * 2, 52, hit < 0 ? GREEN_LIGHT : 0x807FE0A0);
        g.drawCenteredString(this.font, Component.translatable(shown.nameKey()), cx, cy - 22, shown.builds() ? GREEN_LIGHT : GOLD);
        List<FormattedCharSequence> lines = this.font.split(Component.translatable(shown.descKey()), (int) ((CENTER * 2 - 6) / 0.7F));
        g.pose().pushPose();
        g.pose().translate(cx, cy - 11, 0.0F);
        g.pose().scale(0.7F, 0.7F, 1.0F);
        for (int k = 0; k < Math.min(4, lines.size()); k++) {
            g.drawCenteredString(this.font, lines.get(k), 0, k * 9, 0xFFD0E0D8);
        }
        g.pose().popPose();
        g.drawCenteredString(this.font, Component.translatable("screen.otherside.build.mana", shown.mana), cx, cy + 15, 0xFF8FD8FF);

        int y = Math.min(this.height - 14, cy + ring + HALF + 16);
        g.drawCenteredString(this.font, Component.translatable("screen.otherside.build.hint"), cx, y, 0xFFA8B8B0);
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
            this.choose(this.pointed(mouseX, mouseY));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + this.modes.length) {
            this.choose(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Picks mode {@code i} (-1: keeps the current one) and closes. */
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

    /** Development aid (the demo): picks mode {@code i} as if clicked. */
    public void pick(int i) {
        this.choose(i);
    }
}
