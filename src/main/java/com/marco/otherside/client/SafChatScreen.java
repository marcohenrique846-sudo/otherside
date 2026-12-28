package com.marco.otherside.client;

import com.marco.otherside.entity.SafDialogue;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The conversation with Saf: her line typed out in the panel at the bottom of the screen, then the answers to pick
 * (click, or press their number). Space or a click skips the typing (and cuts off her voice). The game goes on behind it.
 */
public class SafChatScreen extends Screen {

    private static final int OPTION_HEIGHT = 12;

    private String answered = "";
    private long answersAt;

    public SafChatScreen() {
        super(Component.literal("Saf"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // no darkening or blur: the castle stays in view
    }

    private int panelWidth() {
        return Math.min(400, this.width - 20);
    }

    private List<SafDialogue.Option> options() {
        return SafDialogue.NODES.get(SafChat.node).options();
    }

    private boolean typing() {
        return SafChat.typed < SafChat.text(SafChat.node).length();
    }

    private int panelHeight() {
        // her line (wrapped), a gap, then the answers
        int text = SafChat.panelHeight(this.font, this.panelWidth(), SafChat.text(SafChat.node), 0);
        return Math.max(SafChat.PORTRAIT_H + 16, text + 4 + this.options().size() * OPTION_HEIGHT);
    }

    private int panelX() {
        return (this.width - this.panelWidth()) / 2;
    }

    private int panelY() {
        return this.height - 16 - this.panelHeight();
    }

    /** Top of the first answer. */
    private int optionsY() {
        return this.panelY() + this.panelHeight() - 8 - this.options().size() * OPTION_HEIGHT;
    }

    private int optionsX() {
        return this.panelX() + 8 + SafChat.PORTRAIT_W + 8;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (SafChat.talkingTo == null) {
            return;
        }
        if (!SafChat.node.equals(this.answered)) { // other answers: they come in anew
            this.answered = SafChat.node;
            this.answersAt = 0L;
        }
        String line = SafChat.text(SafChat.node);
        SafChat.drawPanel(graphics, this.font, this.panelX(), this.panelY(), this.panelWidth(), this.panelHeight(), SafChat.talkingTo, line, SafChat.typed, 1.0F);
        if (this.typing()) {
            return;
        }
        if (this.answersAt == 0L) {
            this.answersAt = net.minecraft.Util.getMillis();
        }
        int hovered = this.optionAt(mouseX, mouseY);
        List<SafDialogue.Option> options = this.options();
        for (int i = 0; i < options.size(); i++) {
            int y = this.optionsY() + i * OPTION_HEIGHT;
            boolean hot = i == hovered;
            Component label = Component.literal((i + 1) + ". ").append(Component.translatable(SafDialogue.optionKey(options.get(i).id())));
            // one after another from the right; the one under the mouse leans out, its light spreading behind it
            float in = Motion.out((net.minecraft.Util.getMillis() - this.answersAt - i * 60.0F) / 260.0F);
            if (in <= 0.03F) {
                continue;
            }
            float lit = Motion.hover("saf." + SafChat.node + "." + i, hot);
            if (lit > 0.01F) {
                float right = this.panelX() + this.panelWidth() - 8;
                Motion.across(graphics, this.optionsX() - 3, y - 2, Mth.lerp(Math.min(1.0F, lit), this.optionsX() - 3, right), y + OPTION_HEIGHT - 2, 0x903E7A26, 0x103E7A26);
                Motion.box(graphics, this.optionsX() - 3, y - 2, this.optionsX() - 2, y + OPTION_HEIGHT - 2, Motion.alpha(lit, SafChat.GREEN));
            }
            graphics.pose().pushPose();
            graphics.pose().translate((1.0F - in) * 24.0F + lit * 5.0F, 0.0F, 0.0F);
            graphics.drawString(this.font, label, this.optionsX(), y, Motion.alpha(in, Motion.mix(0xFFB8E0B0, SafChat.GREEN, lit)), false);
            graphics.pose().popPose();
        }
    }

    private int optionAt(double mouseX, double mouseY) {
        if (mouseX < this.optionsX() - 3 || mouseX > this.panelX() + this.panelWidth() - 8) {
            return -1;
        }
        int i = (int) Math.floor((mouseY - this.optionsY() + 2) / OPTION_HEIGHT);
        return i >= 0 && i < this.options().size() && mouseY >= this.optionsY() - 2 ? i : -1;
    }

    private void choose(int i) {
        SafDialogue.Option option = this.options().get(i);
        if (option.next() == null) {
            this.onClose();
        } else {
            SafChat.go(option.next());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.typing()) {
            SafChat.skip();
            return true;
        }
        int i = this.optionAt(mouseX, mouseY);
        if (i >= 0) {
            this.choose(i);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER) {
            if (this.typing()) {
                SafChat.skip();
            }
            return true;
        }
        int number = keyCode - GLFW.GLFW_KEY_1;
        if (!this.typing() && number >= 0 && number < this.options().size()) {
            this.choose(number);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Development aid ({@code SafDemo}): jumps the open conversation to {@code node}. */
    public static void demoGo(String node) {
        SafChat.go(node);
    }

    @Override
    public void onClose() {
        SafChat.close();
        super.onClose();
    }
}
