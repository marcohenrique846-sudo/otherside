package com.marco.otherside.client.energy;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.BatteryPackItem;
import com.marco.otherside.energy.SolarPanelMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Solar Panel's screen, in the technology look ({@link TechGui}): on the left the sun (a glowing disc with turning
 * rays, a moon when nothing reaches the panel) and its percentage; in the middle the Battery Pack slot, its LED charge
 * bar, the charge, the charging speed and the machines powered; on the right the three chip slots, joined to the
 * middle by circuit traces; the player's inventory below a divider.
 */
public class SolarPanelScreen extends AbstractContainerScreen<SolarPanelMenu> {

    private static final int BAR_X = 66;
    private static final int BAR_Y = 38;
    private static final int BAR_W = 58;

    public SolarPanelScreen(SolarPanelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void renderTransparentBackground(GuiGraphics g) {
        com.marco.otherside.client.gui.ScreenMotion.dim(g, this);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float time = TechGui.time();
        TechGui.panel(g, x, y, this.imageWidth, this.imageHeight);
        // circuit traces: battery to the chips, chips to the bar
        TechGui.trace(g, x + 62, y + 21, x + 128, y + 25, 0);
        TechGui.trace(g, x + 128, y + 43, x + 128, y + 43, 1);
        TechGui.trace(g, x + 62, y + 47, x + 127, y + 61, 2);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            TechGui.slot(g, x + slot.x, y + slot.y, i == 0 ? TechGui.TEXT_GOLD : i <= 3 ? TechGui.TEXT_OK : TechGui.NEON);
        }
        if (!this.menu.slots.get(0).hasItem()) {
            TechGui.ghost(g, new ItemStack(OtherSide.BATTERY_PACK.get()), x + SolarPanelMenu.BATTERY_X, y + SolarPanelMenu.BATTERY_Y);
        }
        for (int i = 1; i <= 3; i++) {
            Slot chip = this.menu.slots.get(i);
            if (!chip.hasItem()) {
                TechGui.ghost(g, new ItemStack(OtherSide.EFFICIENCY_CHIP.get()), x + chip.x, y + chip.y);
            }
        }

        // the sun: a glowing disc with turning rays (a pale moon when nothing reaches the panel)
        int sun = this.menu.sun();
        int cx = x + 22;
        int cy = y + 34;
        if (sun > 0) {
            int color = TechGui.lerp(0xFFB08A30, 0xFFFFE040, sun / 100.0F);
            TechGui.disc(g, cx, cy, 11, 0x20000000 | (color & 0xFFFFFF));
            TechGui.disc(g, cx, cy, 9, 0x30000000 | (color & 0xFFFFFF));
            for (int i = 0; i < 8; i++) {
                float a = i * Mth.PI / 4.0F + time * 0.02F;
                int rx = Math.round(cx + Mth.cos(a) * 10.0F);
                int ry = Math.round(cy + Mth.sin(a) * 10.0F);
                g.fill(rx - 1, ry - 1, rx + 1, ry + 1, color);
            }
            TechGui.disc(g, cx, cy, 6, color);
            TechGui.disc(g, cx - 2, cy - 2, 2, 0xFFFFF8C8);
        } else {
            TechGui.disc(g, cx, cy, 6, 0xFF8A98A8);
            TechGui.disc(g, cx + 3, cy - 2, 5, 0xFF132232);
        }

        // the charge bar
        int charge = this.menu.charge();
        boolean full = charge >= BatteryPackItem.CAPACITY;
        TechGui.ledBar(g, x + BAR_X, y + BAR_Y, BAR_W, 9, charge <= 0 ? 0.0F : (float) charge / BatteryPackItem.CAPACITY,
                full ? 0xFF3ADCFF : 0xFFE0A020, full ? 0xFFB8FAFF : 0xFFFFE860, false);
        TechGui.divider(g, this.font, Component.empty(), x + 8, y + this.inventoryLabelY - 3, this.imageWidth - 16);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TechGui.TEXT, false);
        g.drawString(this.font, Component.translatable("screen.otherside.solar_panel.chips"), 130, 6, TechGui.TEXT_OK, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TechGui.TEXT_DIM, false);
        String percent = this.menu.sun() + "%";
        g.drawString(this.font, percent, 22 - this.font.width(percent) / 2, 50, this.menu.sun() > 0 ? TechGui.TEXT_GOLD : TechGui.TEXT_DIM, false);
        int machines = this.menu.machines();
        TechGui.small(g, this.font, Component.translatable("screen.otherside.solar_panel.machines", machines).getString(), BAR_X, 61, BAR_W + 6,
                machines > 0 ? TechGui.TEXT_OK : TechGui.TEXT_DIM);
        int charge = this.menu.charge();
        if (charge < 0) {
            TechGui.small(g, this.font, Component.translatable("screen.otherside.solar_panel.no_pack").getString(), BAR_X, 50, BAR_W + 6, TechGui.TEXT_DIM);
            if (this.menu.rate() > 0) {
                TechGui.small(g, this.font, Component.translatable("screen.otherside.solar_panel.rate", Math.round(this.menu.rate() * 20 / 100.0F)).getString(),
                        BAR_X, 27, BAR_W + 6, TechGui.TEXT_OK);
            }
            return;
        }
        TechGui.small(g, this.font, charge + " / " + BatteryPackItem.CAPACITY, BAR_X, 50, BAR_W + 6, TechGui.TEXT);
        String speed;
        int color;
        if (this.menu.creative()) {
            speed = Component.translatable("screen.otherside.solar_panel.instant").getString();
            color = TechGui.TEXT_MAGIC;
        } else if (charge >= BatteryPackItem.CAPACITY) {
            speed = Component.translatable("screen.otherside.solar_panel.full").getString();
            color = TechGui.TEXT;
        } else if (this.menu.rate() <= 0) {
            speed = Component.translatable("screen.otherside.solar_panel.no_sun").getString();
            color = TechGui.TEXT_WARN;
        } else {
            speed = Component.translatable("screen.otherside.solar_panel.rate", Math.round(this.menu.rate() * 20 / 100.0F)).getString();
            color = TechGui.TEXT_OK;
        }
        TechGui.small(g, this.font, speed, BAR_X, 27, BAR_W + 6, color);
    }
}
