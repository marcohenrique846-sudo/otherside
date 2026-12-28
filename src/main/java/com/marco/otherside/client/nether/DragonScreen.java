package com.marco.otherside.client.nether;

import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.client.gui.MotionButton;
import com.marco.otherside.client.gui.ScreenMotion;
import com.marco.otherside.nether.ColossalDragonEntity;
import com.marco.otherside.nether.Dragons;
import com.marco.otherside.nether.NetherDragonEntity;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** 1.96.0: a tame dragon's panel: itself, how it is, the name it goes by, and whether it stays or comes along. 1.97.0: alive, and it says if it is young or grown. */
public class DragonScreen extends Screen {

    private static final int WIDTH = 232;
    private static final int HEIGHT = 132;

    private final NetherDragonEntity dragon;
    private final boolean naming;
    private EditBox name;
    private boolean stay;
    private final long openedAt = Util.getMillis();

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
        this.addRenderableWidget(MotionButton.builder(this.order(), b -> {
            this.stay = !this.stay;
            Motion.kick("dragon.nod", 7.0F);
            b.setMessage(this.order());
        }).bounds(x, y + 82, 130, 18).build());
        this.addRenderableWidget(MotionButton.builder(Component.translatable("screen.otherside.dragon.done"), b -> this.done()).bounds(x, y + 104, 130, 18).build());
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

    /** The panel's colour: ice or ember. */
    public int accent() {
        return this.dragon.isSnow() ? 0x8FD4FF : 0xFF7A4A;
    }

    /** How far the {@code n}-th part of the panel has come in, one after another. */
    private float in(int n) {
        return Motion.out((Util.getMillis() - this.openedAt - 90.0F - n * 60.0F) / 260.0F);
    }

    private void line(GuiGraphics g, Component text, int n, int x, int y, int rgb, boolean shadow) {
        float in = this.in(n);
        if (in > 0.05F) {
            g.pose().pushPose();
            g.pose().translate((1.0F - in) * 16.0F, 0.0F, 0.0F);
            g.drawString(this.font, text, x, y, Motion.alpha(in, rgb), shadow);
            g.pose().popPose();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        ScreenMotion.dim(g, this);
        int x = this.left();
        int y = this.top();
        float time = Motion.time();
        boolean ice = this.dragon.isSnow();
        int edge = ice ? 0xFF7DB4D6 : 0xFFBD3A34;
        int light = this.accent();
        Motion.glow(g, x + WIDTH / 2.0F, y + HEIGHT / 2.0F, WIDTH * 0.8F, HEIGHT * 1.05F, Motion.alpha(0.16F + 0.05F * Mth.sin(time * 1.4F), light));
        g.fill(x - 2, y - 2, x + WIDTH + 2, y + HEIGHT + 2, 0xFF0B0910);
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, edge);
        g.fillGradient(x, y, x + WIDTH, y + HEIGHT, ice ? 0xFF1A2A40 : 0xFF33161A, ice ? 0xFF0E1726 : 0xFF1A0B0E);
        Motion.runner(g, x - 1, y - 1, WIDTH + 2, HEIGHT + 2, time * 0.1F, 80.0F, 0xFFFFFF, 0.9F);
        // snow falling through the ice one's panel, embers rising through the red one's
        Motion.motes(g, x + 2, y + 2, x + WIDTH - 2, y + HEIGHT - 2, 34, ice ? -12.0F : 18.0F, mouseX, mouseY, 0.45F, light, ice ? 0xFFFFFF : 0xFFD27A);
        // the dragon itself, in a frame of its own, its light breathing behind it
        g.fill(x + 8, y + 8, x + 84, y + HEIGHT - 8, 0xFF0B0910);
        g.fillGradient(x + 9, y + 9, x + 83, y + HEIGHT - 9, ice ? 0xFF31506E : 0xFF5A2A22, ice ? 0xFF16263A : 0xFF27100F);
        Motion.glow(g, x + 46, y + HEIGHT * 0.55F, 36.0F, 50.0F, Motion.alpha(0.35F + 0.12F * Mth.sin(time * 2.1F), light));
        boolean great = this.dragon instanceof ColossalDragonEntity;
        float nod = Motion.spring("dragon.nod", 0.0F, 0.0F, 260.0F, 13.0F);
        int bob = Math.round(Mth.sin(time * 1.6F) * 1.5F - nod * 14.0F);
        g.enableScissor(x + 9, y + 9, x + 83, y + HEIGHT - 9);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 9 + bob, x + 83, y + HEIGHT - 9 + bob, great ? 6 : 27, great ? 0.0F : 0.15F, mouseX, mouseY, this.dragon);
        g.disableScissor();
        this.line(g, this.title, 0, x + 92, y + 10, 0xFFFFFF, true);
        this.line(g, this.dragon.getType().getDescription(), 1, x + 92, y + 22, ice ? 0xA6D5EC : 0xE4A466, true);
        // young or grown
        Component age = Component.translatable(great ? "screen.otherside.dragon.grown" : "screen.otherside.dragon.young");
        float tag = Motion.back((Util.getMillis() - this.openedAt - 260.0F) / 280.0F);
        if (tag > 0.02F) {
            int w = this.font.width(age) + 8;
            g.pose().pushPose();
            g.pose().translate(x + WIDTH - 6 - w / 2.0F, y + HEIGHT - 122.0F, 200.0F);
            g.pose().scale(tag, tag, 1.0F);
            g.fill(-w / 2, -6, w / 2, 6, Motion.mix(0xFF0B0910, edge, 0.75F));
            g.drawString(this.font, age, -w / 2 + 4, -4, 0xFFFFFFFF, false);
            g.pose().popPose();
        }
        this.line(g, Component.translatable("screen.otherside.dragon.name"), 2, x + 92, y + 34, 0xB8B0C0, false);
        // its health: it fills up as the panel opens, a pulse running along it
        float part = Mth.clamp(this.dragon.getHealth() / this.dragon.getMaxHealth(), 0.0F, 1.0F);
        float shown = Motion.ease("dragon.health", 0.0F, part, 5.0F);
        g.fill(x + 92, y + 68, x + 222, y + 77, 0xFF0B0910);
        Motion.box(g, x + 93, y + 69, x + 93 + 128 * shown, y + 76, 0xFFC33A3A);
        Motion.box(g, x + 93, y + 69, x + 93 + 128 * shown, y + 71, 0x50FFFFFF);
        Motion.sheen(g, x + 93, y + 69, Math.max(1.0F, 128 * shown), 7, Mth.frac(time * 0.45F) * 1.5F - 0.2F, 0.5F, 0xFFFFFF);
        String health = Math.round(Mth.ceil(this.dragon.getHealth()) * (part <= 0.0F ? 0.0F : shown / part)) + " / " + Mth.ceil(this.dragon.getMaxHealth());
        g.drawCenteredString(this.font, health, x + 157, y + 69, 0xFFFFFFFF);
    }
}
