package com.marco.otherside.client.nether;

import com.marco.otherside.nether.ColossalDragonEntity;
import com.marco.otherside.nether.Dragons;
import com.marco.otherside.nether.NetherDragonEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** 1.96.0: a tame dragon's panel: itself, how it is, the name it goes by, and whether it stays or comes along. */
public class DragonScreen extends Screen {

    private static final int WIDTH = 232;
    private static final int HEIGHT = 132;

    private final NetherDragonEntity dragon;
    private final boolean naming;
    private EditBox name;
    private boolean stay;

    public DragonScreen(NetherDragonEntity dragon, boolean naming) {
        super(Component.translatable(naming ? "screen.otherside.dragon.naming" : "screen.otherside.dragon.title"));
        this.dragon = dragon;
        this.naming = naming;
        this.stay = dragon.isOrderedToSit() || dragon.isInSittingPose();
    }

    private int left() {
        return (this.width - WIDTH) / 2;
    }

    private int top() {
        return (this.height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        int x = this.left() + 92;
        int y = this.top();
        String was = this.name != null ? this.name.getValue() : this.dragon.hasCustomName() ? this.dragon.getCustomName().getString() : "";
        this.name = new EditBox(this.font, x, y + 44, 130, 18, Component.translatable("screen.otherside.dragon.name"));
        this.name.setMaxLength(Dragons.NAME_LENGTH);
        this.name.setValue(was);
        this.name.setHint(Component.translatable("screen.otherside.dragon.hint").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        this.addRenderableWidget(this.name);
        this.setInitialFocus(this.name);
        this.addRenderableWidget(Button.builder(this.order(), b -> {
            this.stay = !this.stay;
            b.setMessage(this.order());
        }).bounds(x, y + 82, 130, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.otherside.dragon.done"), b -> this.done()).bounds(x, y + 104, 130, 18).build());
    }

    private Component order() {
        return Component.translatable(this.stay ? "screen.otherside.dragon.stay" : "screen.otherside.dragon.come");
    }

    private void done() {
        PacketDistributor.sendToServer(new Dragons.Order(this.dragon.getId(), this.name.getValue(), this.stay));
        this.onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            this.done();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void tick() {
        if (!this.dragon.isAlive() || this.dragon.isRemoved()) {
            this.onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderTransparentBackground(g);
        int x = this.left();
        int y = this.top();
        boolean ice = this.dragon.isSnow();
        int edge = ice ? 0xFF7DB4D6 : 0xFFBD3A34;
        g.fill(x - 2, y - 2, x + WIDTH + 2, y + HEIGHT + 2, 0xFF0B0910);
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, edge);
        g.fillGradient(x, y, x + WIDTH, y + HEIGHT, ice ? 0xFF1A2A40 : 0xFF33161A, ice ? 0xFF0E1726 : 0xFF1A0B0E);
        // the dragon itself, in a frame of its own
        g.fill(x + 8, y + 8, x + 84, y + HEIGHT - 8, 0xFF0B0910);
        g.fillGradient(x + 9, y + 9, x + 83, y + HEIGHT - 9, ice ? 0xFF31506E : 0xFF5A2A22, ice ? 0xFF16263A : 0xFF27100F);
        boolean great = this.dragon instanceof ColossalDragonEntity;
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 9, x + 83, y + HEIGHT - 9, great ? 5 : 27, great ? 0.0F : 0.15F, mouseX, mouseY, this.dragon);
        g.drawString(this.font, this.title, x + 92, y + 10, 0xFFFFFFFF);
        Component kind = this.dragon.getType().getDescription();
        g.drawString(this.font, kind, x + 92, y + 22, ice ? 0xFFA6D5EC : 0xFFE4A466);
        g.drawString(this.font, Component.translatable("screen.otherside.dragon.name"), x + 92, y + 34, 0xFFB8B0C0, false);
        // its health
        float part = Mth.clamp(this.dragon.getHealth() / this.dragon.getMaxHealth(), 0.0F, 1.0F);
        g.fill(x + 92, y + 68, x + 222, y + 77, 0xFF0B0910);
        g.fill(x + 93, y + 69, x + 93 + Math.round(128 * part), y + 76, 0xFFC33A3A);
        String health = Mth.ceil(this.dragon.getHealth()) + " / " + Mth.ceil(this.dragon.getMaxHealth());
        g.drawCenteredString(this.font, health, x + 157, y + 69, 0xFFFFFFFF);
    }
}
