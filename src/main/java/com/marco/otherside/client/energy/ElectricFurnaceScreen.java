package com.marco.otherside.client.energy;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.ElectricFurnaceBlockEntity;
import com.marco.otherside.energy.ElectricFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Electric Furnace's screen, in the technology look ({@link TechGui}): on the left the energy store (a tall LED
 * bar) and a bolt (lit while powered); the input slot, the heater slot under it; a neon arrow that fills with a light
 * running along it, the output slot; the three chip slots in a row; on the right the heat (an LED bar, yellow to red,
 * with the danger mark). At the top, the heater's tier and speed, or a warning when there is none or it overheats.
 * Hovering the bars and the heater slot tells the numbers.
 */
public class ElectricFurnaceScreen extends AbstractContainerScreen<ElectricFurnaceMenu> {

    private static final int BAR_X = 16;
    private static final int BAR_Y = 16;
    private static final int BAR_W = 10;
    private static final int BAR_H = 60;
    private static final int ARROW_X = 80;
    private static final int ARROW_Y = 37;
    private static final int HEAT_X = 150;

    public ElectricFurnaceScreen(ElectricFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 176;
        this.inventoryLabelY = this.imageHeight - 94;
        this.titleLabelX = 32;
    }

    private boolean over(int mx, int my, int x, int y, int w, int h) {
        int lx = mx - this.leftPos;
        int ly = my - this.topPos;
        return lx >= x && lx < x + w && ly >= y && ly < y + h;
    }

    @Override
    public void renderTransparentBackground(GuiGraphics g) {
        com.marco.otherside.client.gui.ScreenMotion.dim(g, this);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        if (this.over(mouseX, mouseY, BAR_X - 1, BAR_Y - 1, BAR_W + 2, BAR_H + 2)) {
            int energy = this.menu.energy();
            g.renderComponentTooltip(this.font, List.of(
                    Component.translatable("screen.otherside.electric_furnace.energy", energy, ElectricFurnaceBlockEntity.CAPACITY),
                    Component.translatable(energy > 0 || this.menu.progress() > 0 ? "screen.otherside.electric_furnace.powered"
                            : "screen.otherside.electric_furnace.no_power")),
                    mouseX, mouseY);
        }
        if (this.over(mouseX, mouseY, HEAT_X - 1, BAR_Y - 1, BAR_W + 2, BAR_H + 2)) {
            int heat = this.menu.heat();
            g.renderComponentTooltip(this.font, List.of(
                    Component.translatable("screen.otherside.electric_furnace.heat", Math.round(100.0F * heat / ElectricFurnaceBlockEntity.MAX_HEAT)),
                    Component.translatable("screen.otherside.electric_furnace.coolers", this.menu.coolers()),
                    Component.translatable("screen.otherside.electric_furnace.heat_hint")), mouseX, mouseY);
        }
        if (this.menu.getCarried().isEmpty() && this.over(mouseX, mouseY, ElectricFurnaceMenu.HEATER_X - 1, ElectricFurnaceMenu.HEATER_Y - 1, 18, 18)
                && !this.menu.slots.get(2).hasItem()) {
            g.renderComponentTooltip(this.font, List.of(Component.translatable("screen.otherside.electric_furnace.heater_slot"),
                    Component.translatable("screen.otherside.electric_furnace.heater_hint")), mouseX, mouseY);
        }
        if (this.menu.tier() > 0 && this.over(mouseX, mouseY, ARROW_X, 16, 66, 12)) {
            g.renderComponentTooltip(this.font, List.of(
                    Component.translatable("screen.otherside.electric_furnace.speed", fmt(this.menu.speed())),
                    Component.translatable("screen.otherside.electric_furnace.use", fmt(this.menu.use() * 20.0F)),
                    Component.translatable("screen.otherside.electric_furnace.heating", fmt(this.menu.heating() * 20.0F))), mouseX, mouseY);
        }
    }

    private static String fmt(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float time = TechGui.time();
        TechGui.panel(g, x, y, this.imageWidth, this.imageHeight);
        // circuit traces: energy store to the heater, output to the heat sensor, the chips to the heater
        TechGui.trace(g, x + BAR_X + BAR_W + 2, y + 72, x + ElectricFurnaceMenu.HEATER_X - 3, y + 58, 0);
        TechGui.trace(g, x + ElectricFurnaceMenu.OUTPUT_X + 18, y + 42, x + HEAT_X - 3, y + 30, 1);
        TechGui.trace(g, x + ElectricFurnaceMenu.HEATER_X + 18, y + 58, x + ElectricFurnaceMenu.CHIP_X - 3, y + 70, 2);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            int accent = i == 0 ? TechGui.TEXT_GOLD : i == 1 ? TechGui.TEXT_OK : i == 2 ? 0xFFFF8A40 : i < ElectricFurnaceBlockEntity.SLOTS ? TechGui.TEXT_OK : TechGui.NEON;
            TechGui.slot(g, x + slot.x, y + slot.y, accent);
        }
        // empty heater and chip slots: their hint, faded
        if (!this.menu.slots.get(2).hasItem()) {
            TechGui.ghost(g, new ItemStack(OtherSide.HEATER_1.get()), x + ElectricFurnaceMenu.HEATER_X, y + ElectricFurnaceMenu.HEATER_Y);
        }
        for (int i = 3; i < ElectricFurnaceBlockEntity.SLOTS; i++) {
            Slot chip = this.menu.slots.get(i);
            if (!chip.hasItem()) {
                TechGui.ghost(g, new ItemStack(OtherSide.SPEED_CHIP.get()), x + chip.x, y + chip.y);
            }
        }

        // the energy store and its bolt
        int energy = this.menu.energy();
        TechGui.ledBar(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H, (float) energy / ElectricFurnaceBlockEntity.CAPACITY, 0xFFE09020, 0xFFFFF070, true);
        boolean powered = energy > 0 || this.menu.progress() > 0;
        int bolt = powered ? ((int) time % 6 < 5 ? 0xFFFFE040 : 0xFFFFFFFF) : 0xFF2A3A48;
        int bx = x + 34;
        int by = y + 22;
        if (powered) {
            g.fill(bx - 2, by - 1, bx + 11, by + 14, 0x30FFE040);
        }
        g.fill(bx + 4, by, bx + 8, by + 2, bolt);
        g.fill(bx + 2, by + 2, bx + 6, by + 5, bolt);
        g.fill(bx, by + 5, bx + 9, by + 7, bolt);
        g.fill(bx + 3, by + 7, bx + 7, by + 10, bolt);
        g.fill(bx + 1, by + 10, bx + 5, by + 13, bolt);

        // the arrow: dim neon, filling bright as it smelts, a light running along it
        int done = Math.round(22.0F * this.menu.progress() / ElectricFurnaceBlockEntity.COOK_TICKS);
        arrow(g, x + ARROW_X, y + ARROW_Y, 22, TechGui.NEON_DIM);
        if (done > 0) {
            g.enableScissor(x + ARROW_X, y + ARROW_Y - 4, x + ARROW_X + done, y + ARROW_Y + 12);
            arrow(g, x + ARROW_X, y + ARROW_Y, 22, TechGui.NEON);
            g.disableScissor();
            int run = (int) (time * 1.5F) % 22;
            g.fill(x + ARROW_X + run, y + ARROW_Y + 3, x + ARROW_X + run + 2, y + ARROW_Y + 5, 0xFFFFFFFF);
        }

        // the heat, with its danger mark
        int heat = this.menu.heat();
        TechGui.ledBar(g, x + HEAT_X, y + BAR_Y, BAR_W, BAR_H, (float) heat / ElectricFurnaceBlockEntity.MAX_HEAT, 0xFFFFD040, 0xFFFF3020, true);
        int warn = BAR_H - Math.round(BAR_H * (float) ElectricFurnaceBlockEntity.WARNING / ElectricFurnaceBlockEntity.MAX_HEAT);
        g.fill(x + HEAT_X - 3, y + BAR_Y + warn, x + HEAT_X + BAR_W + 3, y + BAR_Y + warn + 1, 0xFFFF4A3A);
        TechGui.divider(g, this.font, Component.empty(), x + 8, y + this.inventoryLabelY - 3, this.imageWidth - 16);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TechGui.TEXT, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TechGui.TEXT_DIM, false);
        int heat = Math.round(100.0F * this.menu.heat() / ElectricFurnaceBlockEntity.MAX_HEAT);
        boolean blink = (System.currentTimeMillis() / 400) % 2 == 0;
        TechGui.small(g, this.font, heat + "%", HEAT_X - 1, BAR_Y - 9, 20, heat >= 75 ? (blink ? TechGui.TEXT_WARN : 0xFF802018) : TechGui.TEXT_GOLD);
        TechGui.small(g, this.font, Component.translatable("screen.otherside.electric_furnace.chips").getString(), ElectricFurnaceMenu.CHIP_X, 54, 54,
                TechGui.TEXT_OK);
        // the status line: overheating, no heater, or the heater's tier and speed
        String status;
        int color;
        if (this.menu.heat() > ElectricFurnaceBlockEntity.WARNING) {
            status = Component.translatable("screen.otherside.electric_furnace.overheating").getString();
            color = blink ? TechGui.TEXT_WARN : 0xFF802018;
        } else if (this.menu.tier() == 0) {
            status = Component.translatable("screen.otherside.electric_furnace.no_heater").getString();
            color = blink ? TechGui.TEXT_WARN : TechGui.TEXT_DIM;
        } else {
            status = Component.translatable("screen.otherside.electric_furnace.tier", this.menu.tier(), fmt(this.menu.speed())).getString();
            color = TechGui.TEXT_GOLD;
        }
        TechGui.small(g, this.font, status, ARROW_X, 18, 66, color);
    }

    /** A thick arrow pointing right, {@code length} long. */
    private static void arrow(GuiGraphics g, int x, int y, int length, int color) {
        g.fill(x, y + 2, x + length - 7, y + 6, color);
        for (int i = 0; i < 6; i++) {
            g.fill(x + length - 7 + i, y - 2 + i, x + length - 6 + i, y + 10 - i, color);
        }
    }
}
