package com.marco.otherside.client.clockwork;

import com.marco.otherside.clockwork.ClockMachine;
import com.marco.otherside.clockwork.ClockRecipe;
import com.marco.otherside.clockwork.Clockwork;
import com.marco.otherside.clockwork.DrumItem;
import com.marco.otherside.client.gui.Motion;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 1.94.0: a clockwork machine's screen: in, out, a gear that goes round as the work gets on, the drum, and a dial of the torque. */
public class ClockMachineScreen extends AbstractContainerScreen<ClockMachine.Menu> {

    private static final String KEY = "gui.otherside.clockwork.";
    private float round;

    public ClockMachineScreen(ClockMachine.Menu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void renderTransparentBackground(GuiGraphics g) {
        com.marco.otherside.client.gui.ScreenMotion.dim(g, this);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        this.renderTooltip(g, mouseX, mouseY);
        if (this.menu.getCarried().isEmpty() && this.isHovering(ClockMachine.Menu.DRUM_X, ClockMachine.Menu.DRUM_Y, 16, 16, mouseX, mouseY) && !this.menu.getSlot(ClockMachine.DRUM).hasItem()) {
            g.renderTooltip(this.font, Component.translatable(KEY + "drum"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        ClockGui.panel(g, x, y, this.imageWidth, this.imageHeight);
        ClockGui.inventory(g, x, y);
        ClockGui.slot(g, x + ClockMachine.Menu.INPUT_X, y + ClockMachine.Menu.ROW_Y);
        ClockGui.slot(g, x + ClockMachine.Menu.OUTPUT_X, y + ClockMachine.Menu.ROW_Y);
        ClockGui.slot(g, x + ClockMachine.Menu.DRUM_X, y + ClockMachine.Menu.DRUM_Y);
        ItemStack drum = this.menu.getSlot(ClockMachine.DRUM).getItem();
        if (drum.isEmpty()) { // the shape of what goes there
            g.renderFakeItem(new ItemStack(Clockwork.WOODEN_DRUM.get()), x + ClockMachine.Menu.DRUM_X, y + ClockMachine.Menu.DRUM_Y);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            g.fill(x + ClockMachine.Menu.DRUM_X, y + ClockMachine.Menu.DRUM_Y, x + ClockMachine.Menu.DRUM_X + 16, y + ClockMachine.Menu.DRUM_Y + 16, 0xB03E281B);
            g.pose().popPose();
        } else {
            ClockGui.bar(g, x + ClockMachine.Menu.DRUM_X, y + ClockMachine.Menu.DRUM_Y + 20, 16, 3, DrumItem.part(drum), 0xFF000000 | ((DrumItem) drum.getItem()).tier.color);
        }
        // the gear between them, going round while it works
        ClockMachine.Status status = this.menu.status();
        boolean going = status == ClockMachine.Status.WORKING || status == ClockMachine.Status.BEAT || status == ClockMachine.Status.CAMS;
        // (it takes a moment to get going and to run down)
        this.round += Motion.ease("clock.speed", 0.0F, going ? 150.0F : 0.0F, 3.0F) * Motion.dt();
        g.pose().pushPose();
        float beat = going ? 1.0F + 0.06F * Mth.sin(Motion.time() * 9.0F) : 1.0F;
        g.pose().translate(x + 88.0F, y + 34.0F, 0.0F);
        g.pose().scale(beat * 1.15F, beat * 1.15F, 1.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(this.round));
        g.renderFakeItem(new ItemStack((this.menu.least() > 2.0F ? Clockwork.STEEL_GEAR : Clockwork.WOODEN_GEAR).get()), -8, -8);
        g.pose().popPose();
        float part = this.menu.part();
        if (part < Motion.ease("clock.part", 0.0F, part, 14.0F) - 0.4F) {
            Motion.set("clock.part", 0.0F); // (one done: from the beginning again)
        }
        part = Motion.ease("clock.part", 0.0F, part, 14.0F);
        ClockGui.bar(g, x + 67, y + 46, 42, 3, part, ClockGui.BRASS);
        if (going && part > 0.02F) {
            Motion.glow(g, x + 67 + 42 * part, y + 47.5F, 7.0F, 5.0F, 0x90FFE9A0);
        }
        ClockGui.dial(g, x + 154, y + 36, this.menu.reaches(), this.menu.least());
        // what is going to come out
        ItemStack in = this.menu.getSlot(ClockMachine.INPUT).getItem();
        ClockRecipe recipe = this.minecraft == null || this.minecraft.level == null ? null : ClockMachine.find(this.minecraft.level, this.menu.kind, in);
        if (recipe != null && !this.menu.getSlot(ClockMachine.OUTPUT).hasItem()) {
            int ox = x + ClockMachine.Menu.OUTPUT_X;
            int oy = y + ClockMachine.Menu.ROW_Y;
            g.renderFakeItem(recipe.result(), ox, oy);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            g.fill(ox, oy, ox + 16, oy + 16, 0x903E281B);
            g.pose().popPose();
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 10, 9, ClockGui.CREAM, true);
        ClockMachine.Status status = this.menu.status();
        String least = DrumItem.number(this.menu.least());
        Component line = switch (status) {
            case WEAK -> Component.translatable(KEY + "weak", DrumItem.number(this.menu.reaches()), least);
            default -> Component.translatable(KEY + status.name().toLowerCase(java.util.Locale.ROOT));
        };
        boolean bad = status == ClockMachine.Status.WEAK || status == ClockMachine.Status.NO_POWER || status == ClockMachine.Status.FULL;
        g.drawString(this.font, line, 38, 58, bad ? ClockGui.BAD : status == ClockMachine.Status.IDLE ? ClockGui.DIM : ClockGui.GOOD, true);
        List<FormattedCharSequence> needs = this.font.split(Component.translatable(KEY + "needs", least, DrumItem.number(this.menu.each())), 130);
        g.drawString(this.font, needs.getFirst(), 38, 69, ClockGui.DIM, true);
    }
}
