package com.marco.otherside.client.clockwork;

import com.marco.otherside.clockwork.Controls;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/** 1.94.0: the cam cylinder rolled out flat: eight steps across, four tracks down; a click puts a pin in or takes it out. */
public class CamScreen extends AbstractContainerScreen<Controls.CamMenu> {

    private static final String KEY = "gui.otherside.clockwork.";
    private static final int CELL = 16;
    private static final int GRID_X = 34;
    private static final int GRID_Y = 34;
    private static final int CLEAR_Y = 106;
    private static final int[] COLORS = {0xFFE8A33C, 0xFF6FBF5A, 0xFF5FA8E0, 0xFFD06AA8};

    public CamScreen(Controls.CamMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 132;
    }

    /** The hole under the mouse (step x 4 + track), or -1. */
    private int hole(double mouseX, double mouseY) {
        int x = (int) Math.floor((mouseX - this.leftPos - GRID_X) / CELL);
        int y = (int) Math.floor((mouseY - this.topPos - GRID_Y) / CELL);
        return x >= 0 && x < Controls.Cams.STEPS && y >= 0 && y < Controls.Cams.TRACKS ? x * Controls.Cams.TRACKS + y : -1;
    }

    private int clearWidth() {
        return this.font.width(Component.translatable(KEY + "cam.clear")) + 12;
    }

    private boolean overClear(double mouseX, double mouseY) {
        return this.isHovering(GRID_X, CLEAR_Y, this.clearWidth(), 14, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int hole = this.overClear(mouseX, mouseY) ? Controls.CamMenu.CLEAR : this.hole(mouseX, mouseY);
        if (hole >= 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, hole);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.15F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int hole = this.hole(mouseX, mouseY);
        int track = hole >= 0 ? hole % 4 : this.isHovering(8, GRID_Y, GRID_X - 8, CELL * 4, mouseX, mouseY) ? (mouseY - this.topPos - GRID_Y) / CELL : -1;
        if (track >= 0 && track < 4) {
            List<Component> lines = new ArrayList<>();
            Component name = Component.translatable(KEY + "cam.track", track + 1);
            lines.add(hole < 0 ? name : name.copy().append(" · ").append(Component.translatable(KEY + "cam.step", hole / 4 + 1)));
            for (String who : new String[]{"arm", "machine"}) {
                Component does = Component.translatable(KEY + "cam." + who + "." + track);
                if (!does.getString().isEmpty()) {
                    lines.add(does.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            }
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        ClockGui.panel(g, x, y, this.imageWidth, this.imageHeight);
        int w = CELL * Controls.Cams.STEPS;
        int h = CELL * Controls.Cams.TRACKS;
        int gx = x + GRID_X;
        int gy = y + GRID_Y;
        // the cylinder: round, so lighter along its middle
        g.fill(gx - 3, gy - 2, gx + w + 3, gy + h + 2, 0xFF2A1810);
        g.fill(gx - 2, gy - 1, gx + w + 2, gy + h + 1, 0xFFB98A52);
        g.fillGradient(gx - 2, gy - 1, gx + w + 2, gy + h / 2, 0x70301810, 0x00301810);
        g.fillGradient(gx - 2, gy + h / 2, gx + w + 2, gy + h + 1, 0x00301810, 0x80301810);
        int step = this.menu.step();
        g.fill(gx + step * CELL, gy - 1, gx + step * CELL + CELL, gy + h + 1, 0x60FFE9A0);
        g.fill(gx + step * CELL + 5, gy - 6, gx + step * CELL + 11, gy - 4, ClockGui.BRASS_LIGHT);
        g.fill(gx + step * CELL + 6, gy - 4, gx + step * CELL + 10, gy - 3, ClockGui.BRASS);
        int over = this.hole(mouseX, mouseY);
        for (int s = 0; s < Controls.Cams.STEPS; s++) {
            if (s > 0) {
                g.fill(gx + s * CELL, gy, gx + s * CELL + 1, gy + h, 0x40301810);
            }
            for (int t = 0; t < Controls.Cams.TRACKS; t++) {
                int cx = gx + s * CELL + CELL / 2;
                int cy = gy + t * CELL + CELL / 2;
                boolean pin = (this.menu.pins() & Controls.Cams.bit(s, t)) != 0;
                if (over == s * 4 + t) {
                    g.renderOutline(cx - 7, cy - 7, 14, 14, 0xC0FFF0C0);
                }
                if (pin) {
                    g.fill(cx - 4, cy - 4, cx + 5, cy + 5, 0xFF2A1810);
                    g.fill(cx - 4, cy - 4, cx + 4, cy + 4, ClockGui.BRASS_DARK);
                    g.fill(cx - 4, cy - 4, cx + 3, cy + 3, COLORS[t]);
                    g.fill(cx - 3, cy - 3, cx, cy - 1, 0xB0FFFFFF);
                } else {
                    g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF3A2216);
                    g.fill(cx - 1, cy + 1, cx + 2, cy + 2, 0xFFD0A468);
                }
            }
        }
        for (int t = 0; t < 4; t++) {
            g.fill(x + 14, gy + t * CELL + 3, x + 26, gy + t * CELL + 14, 0xFF2A1810);
            g.fill(x + 15, gy + t * CELL + 4, x + 25, gy + t * CELL + 13, COLORS[t]);
        }
        boolean hot = this.overClear(mouseX, mouseY);
        int bx = x + GRID_X;
        int by = y + CLEAR_Y;
        g.fill(bx - 1, by - 1, bx + this.clearWidth() + 1, by + 15, 0xFF2A1810);
        g.fill(bx, by, bx + this.clearWidth(), by + 14, hot ? ClockGui.BRASS_LIGHT : ClockGui.BRASS);
        g.fill(bx, by + 12, bx + this.clearWidth(), by + 14, ClockGui.BRASS_DARK);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 10, 9, ClockGui.CREAM, true);
        for (int s = 0; s < Controls.Cams.STEPS; s++) {
            g.drawString(this.font, String.valueOf(s + 1), GRID_X + s * CELL + 6, GRID_Y - 15, s == this.menu.step() ? ClockGui.CREAM : ClockGui.DIM, true);
        }
        for (int t = 0; t < 4; t++) {
            g.drawString(this.font, String.valueOf(t + 1), 18, GRID_Y + t * CELL + 5, ClockGui.INK, false);
        }
        g.drawString(this.font, Component.translatable(KEY + "cam.clear"), GRID_X + 6, CLEAR_Y + 3, ClockGui.INK, false);
    }
}
