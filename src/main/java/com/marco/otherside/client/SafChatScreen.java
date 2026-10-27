package com.marco.otherside.client;

import com.marco.otherside.entity.SafDialogue;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The conversation with Saf: her line typed out in the panel at the bottom of the screen, then the answers to pick
 * (click, or press their number). Space or a click skips the typing. The game goes on behind it.
 */
public class SafChatScreen extends Screen {

    private static final int OPTION_HEIGHT = 12;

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
        String line = SafChat.text(SafChat.node);
        SafChat.drawPanel(graphics, this.font, this.panelX(), this.panelY(), this.panelWidth(), this.panelHeight(), SafChat.talkingTo, line, SafChat.typed, 1.0F);
        if (this.typing()) {
            return;
        }
        int hovered = this.optionAt(mouseX, mouseY);
        List<SafDialogue.Option> options = this.options();
        for (int i = 0; i < options.size(); i++) {
            int y = this.optionsY() + i * OPTION_HEIGHT;
            boolean hot = i == hovered;
            Component label = Component.literal((i + 1) + ". ").append(Component.translatable(SafDialogue.optionKey(options.get(i).id())));
            if (hot) {
                graphics.fill(this.optionsX() - 3, y - 2, this.panelX() + this.panelWidth() - 8, y + OPTION_HEIGHT - 2, 0x553E7A26);
            }
            graphics.drawString(this.font, hot ? Component.literal("> ").append(label) : label, this.optionsX(), y, hot ? SafChat.GREEN : 0xFFB8E0B0, false);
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
            SafChat.typed = SafChat.text(SafChat.node).length();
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
                SafChat.typed = SafChat.text(SafChat.node).length();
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
