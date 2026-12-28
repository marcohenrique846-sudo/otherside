package com.marco.otherside.client.computer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.energy.TechGui;
import com.marco.otherside.computer.ComputerBlockEntity;
import com.marco.otherside.computer.ComputerMenu;
import com.marco.otherside.computer.ComputerSystem;
import com.marco.otherside.computer.Processor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * The Computer's open case, in the technology look ({@link TechGui}): its two processor slots joined by traces, the
 * system they run, the energy bar under them, the player's inventory below.
 */
public class ComputerCaseScreen extends AbstractContainerScreen<ComputerMenu> {

    private static final int BAR_X = 44;
    private static final int BAR_Y = 58;
    private static final int BAR_W = 88;

    public ComputerCaseScreen(ComputerMenu menu, Inventory inventory, Component title) {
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

    /** The system the processors in the slots run (null: none). */
    @Nullable
    private ComputerSystem system() {
        ComputerSystem best = null;
        for (int i = 0; i < ComputerBlockEntity.SLOTS; i++) {
            if (this.menu.slots.get(i).getItem().getItem() instanceof Processor processor && (best == null || processor.system().ordinal() > best.ordinal())) {
                best = processor.system();
            }
        }
        return best;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        TechGui.panel(g, x, y, this.imageWidth, this.imageHeight);
        TechGui.trace(g, x + ComputerMenu.SLOT_X + 17, y + ComputerMenu.SLOT_Y + 8, x + ComputerMenu.SLOT_X + ComputerMenu.SLOT_GAP - 2,
                y + ComputerMenu.SLOT_Y + 8, 0);
        TechGui.trace(g, x + 20, y + ComputerMenu.SLOT_Y + 8, x + ComputerMenu.SLOT_X - 3, y + ComputerMenu.SLOT_Y + 8, 1);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            TechGui.slot(g, x + slot.x, y + slot.y, i < ComputerBlockEntity.SLOTS ? TechGui.TEXT_OK : TechGui.NEON);
            if (i < ComputerBlockEntity.SLOTS && !slot.hasItem()) {
                TechGui.ghost(g, new ItemStack(i == 0 ? OtherSide.BASIC_PROCESSOR.get() : OtherSide.SAF_PROCESSOR.get()), x + slot.x, y + slot.y);
            }
        }
        int energy = this.menu.energy();
        TechGui.ledBar(g, x + BAR_X, y + BAR_Y, BAR_W, 7, (float) energy / ComputerBlockEntity.CAPACITY, 0xFFE0A020, 0xFF6AFFA0, false);
        TechGui.divider(g, this.font, Component.empty(), x + 8, y + this.inventoryLabelY - 3, this.imageWidth - 16);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TechGui.TEXT, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TechGui.TEXT_DIM, false);
        ComputerSystem system = this.system();
        Component runs = system == null ? Component.translatable("computer.otherside.case.no_processor")
                : Component.translatable("computer.otherside.case.runs", Component.translatable("computer.otherside.system." + system.id()));
        int energy = this.menu.energy();
        TechGui.small(g, this.font, Component.translatable("computer.otherside.case.energy", energy, ComputerBlockEntity.CAPACITY).getString(),
                BAR_X, BAR_Y - 8, BAR_W + 40, energy > 0 ? TechGui.TEXT : TechGui.TEXT_WARN);
        // one line for what it runs and, without energy, how to feed it: by turns (there is no room for both over the slots)
        if (energy > 0 || com.marco.otherside.client.gui.Motion.time() % 12.0F < 3.0F) {
            TechGui.small(g, this.font, runs.getString(), 8, 18, this.imageWidth - 16, system == null ? TechGui.TEXT_WARN : TechGui.TEXT_OK);
        } else {
            TechGui.small(g, this.font, Component.translatable("computer.otherside.case.no_energy").getString(), 8, 18, this.imageWidth - 16, TechGui.TEXT_DIM);
        }
    }
}
