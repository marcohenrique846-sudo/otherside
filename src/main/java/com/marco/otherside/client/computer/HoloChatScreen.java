package com.marco.otherside.client.computer;

import com.marco.otherside.client.SafVoice;
import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.computer.HologramBlock;
import com.marco.otherside.computer.SafHoloDialogue;
import com.marco.otherside.entity.SafDialogue;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Talking to Saf in a Holographic Projector: her line typed out in a holographic panel at the bottom of the screen
 * (cyan, with scan lines and a flicker), read aloud by her voice ({@code holo} lines), then the answers to pick (click,
 * or their number). Space or a click skips the typing (and cuts off her voice). Walking away, or the projector going
 * dark, ends the talk.
 */
public class HoloChatScreen extends Screen {

    private static final int OPTION_HEIGHT = 12;
    private static final int CYAN = 0xFF7FF4FF;
    private static final int CYAN_DIM = 0xFF3A9AB0;

    /** The projector being talked to (null: none), the line shown and how much of it is typed. */
    @Nullable
    private static BlockPos talkingAt;
    private static String node = SafHoloDialogue.START;
    private static int typed;
    private static long openedAt;

    private final BlockPos pos;
    /** The line whose answers are on the panel, and since when (they come in one after another). */
    private String answered = "";
    private long answersAt;

    public HoloChatScreen(BlockPos pos) {
        super(Component.literal("Saf"));
        this.pos = pos;
        talkingAt = pos;
        openedAt = Util.getMillis();
        go(SafHoloDialogue.START);
    }

    /** The mood of the line Saf says in the projector at {@code pos} (her pose), or null when nobody talks to her. */
    @Nullable
    public static SafDialogue.Mood moodAt(BlockPos pos) {
        return pos.equals(talkingAt) ? SafHoloDialogue.NODES.get(node).mood() : null;
    }

    /** The line Saf says in the projector at {@code pos}, or null when nobody talks to her. */
    @Nullable
    public static String nodeAt(BlockPos pos) {
        return pos.equals(talkingAt) ? node : null;
    }

    /** Whether Saf is typing or saying a line in the projector at {@code pos} (her mouth and her glow follow it). */
    public static boolean speakingAt(BlockPos pos) {
        return pos.equals(talkingAt) && (typed < text(node).length() || SafVoice.speaking());
    }

    private static void go(String next) {
        node = next;
        typed = 0;
        SafVoice.play(SafVoice.HOLO, next);
    }

    private static String text(String id) {
        return I18n.get(SafHoloDialogue.textKey(id));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // nothing: the hologram stays in view
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        BlockState state = mc.level != null ? mc.level.getBlockState(this.pos) : null;
        if (mc.player == null || state == null || !(state.getBlock() instanceof HologramBlock) || !state.getValue(HologramBlock.ACTIVE)
                || mc.player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 1.0D, this.pos.getZ() + 0.5D) > 10.0D * 10.0D) {
            this.onClose();
            return;
        }
        String line = text(node);
        if (typed < line.length()) {
            int next = Math.min(line.length(), typed + 2);
            if (typed / 4 != next / 4 && line.charAt(next - 1) != ' ' && !SafVoice.speaking()) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.9F + mc.level.random.nextFloat() * 0.2F, 0.12F));
            }
            typed = next;
        }
    }

    private int panelWidth() {
        return Math.min(380, this.width - 20);
    }

    private List<SafDialogue.Option> options() {
        return SafHoloDialogue.NODES.get(node).options();
    }

    private boolean typing() {
        return typed < text(node).length();
    }

    private List<FormattedCharSequence> wrapped() {
        return this.font.split(Component.literal(text(node)), this.panelWidth() - 20);
    }

    private int panelHeight() {
        return 22 + this.wrapped().size() * 10 + 6 + this.options().size() * OPTION_HEIGHT + 4;
    }

    private int panelX() {
        return (this.width - this.panelWidth()) / 2;
    }

    private int panelY() {
        return this.height - 14 - this.panelHeight();
    }

    private int optionsY() {
        return this.panelY() + 22 + this.wrapped().size() * 10 + 6;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float open = Mth.clamp((now - openedAt) / 260.0F, 0.0F, 1.0F);
        int x = this.panelX();
        int w = this.panelWidth();
        int h = this.panelHeight();
        int y = this.panelY() + Math.round((1.0F - open) * 12.0F);
        // the panel unfolds from its middle line, like a projection switching on
        int half = Math.round(h / 2.0F * open);
        int mid = y + h / 2;
        g.fill(x, mid - half, x + w, mid + half, 0xC0061620);
        for (int sy = mid - half; sy < mid + half; sy += 2) {
            g.fill(x, sy, x + w, sy + 1, 0x14FFFFFF);
        }
        // a scan line sweeping down it
        int scan = y + (int) ((now / 9L) % Math.max(1, h));
        if (scan > mid - half && scan < mid + half) {
            g.fill(x, scan, x + w, scan + 1, 0x307FF4FF);
        }
        // light standing under it, specks rising through it, and two lights running round its edge
        Motion.glow(g, x + w / 2.0F, mid + half, w * 0.6F, 26.0F, Motion.alpha(0.22F * open, 0x2EE6FF));
        if (half > 6) {
            Motion.motes(g, x + 2, mid - half + 2, x + w - 2, mid + half - 2, 26, 12.0F, mouseX, mouseY, 0.45F * open, 0x7FF4FF, 0xE8FCFF);
            Motion.runner(g, x, mid - half, w, half * 2, Motion.time() * 0.12F, 70.0F, 0xFFFFFF, 0.8F);
            Motion.runner(g, x, mid - half, w, half * 2, Motion.time() * 0.12F + 0.5F, 70.0F, 0x7FF4FF, 0.8F);
        }
        int flicker = Mth.sin(now / 90.0F) > 0.97F ? 0x60 : 0xC0;
        g.fill(x, mid - half, x + w, mid - half + 1, flicker << 24 | 0x7FF4FF);
        g.fill(x, mid + half - 1, x + w, mid + half, flicker << 24 | 0x7FF4FF);
        g.fill(x, mid - half, x + 1, mid + half, 0x907FF4FF);
        g.fill(x + w - 1, mid - half, x + w, mid + half, 0x907FF4FF);
        // corner brackets
        int c = 6;
        g.fill(x - 2, mid - half - 2, x + c, mid - half - 1, 0xFF7FF4FF);
        g.fill(x - 2, mid - half - 2, x - 1, mid - half + c, 0xFF7FF4FF);
        g.fill(x + w - c, mid + half + 1, x + w + 2, mid + half + 2, 0xFF7FF4FF);
        g.fill(x + w + 1, mid + half - c, x + w + 2, mid + half + 2, 0xFF7FF4FF);
        if (open < 1.0F) {
            return;
        }
        // her name, with a little live dot while she speaks
        boolean speaking = speakingAt(this.pos);
        g.drawString(this.font, Component.translatable("holo.otherside.saf.name"), x + 10, y + 7, CYAN, false);
        int nx = x + 12 + this.font.width(Component.translatable("holo.otherside.saf.name"));
        // (her voice as a little row of bars)
        float voice = Motion.hover("holo.voice", speaking);
        for (int i = 0; i < 5; i++) {
            float high = 1.0F + 3.4F * voice * Math.abs(Mth.sin(Motion.time() * (9.0F + i * 1.7F) + i * 1.3F));
            Motion.box(g, nx + 2 + i * 3, y + 10.5F - high, nx + 4 + i * 3, y + 10.5F + high, Motion.mix(0xFF2C6A70, 0xFF8CFFB0, voice));
        }
        Component tag = Component.translatable("holo.otherside.saf.tag");
        g.drawString(this.font, tag, x + w - 10 - this.font.width(tag), y + 7, CYAN_DIM, false);
        g.fill(x + 8, y + 18, x + w - 8, y + 19, 0x407FF4FF);
        // her line, typed out
        String line = text(node);
        String shown = line.substring(0, Math.min(typed, line.length()));
        List<FormattedCharSequence> lines = this.font.split(Component.literal(shown), w - 20);
        int ty = y + 23;
        for (FormattedCharSequence l : lines) {
            g.drawString(this.font, l, x + 10, ty, 0xFFE8FCFF, false);
            ty += 10;
        }
        if (this.typing()) {
            if ((now / 300L) % 2 == 0) {
                g.drawString(this.font, "_", x + 10 + (lines.isEmpty() ? 0 : this.font.width(lines.get(lines.size() - 1))), ty - 10, CYAN, false);
            }
            return;
        }
        if (!node.equals(this.answered)) {
            this.answered = node;
            this.answersAt = now;
        }
        int hovered = this.optionAt(mouseX, mouseY);
        List<SafDialogue.Option> options = this.options();
        for (int i = 0; i < options.size(); i++) {
            int oy = this.optionsY() + i * OPTION_HEIGHT;
            boolean hot = i == hovered;
            Component label = Component.literal((i + 1) + ". ").append(Component.translatable(SafHoloDialogue.optionKey(options.get(i).id())));
            float in = Motion.out((now - this.answersAt - i * 60.0F) / 260.0F);
            if (in <= 0.03F) {
                continue;
            }
            float lit = Motion.hover("holo." + node + "." + i, hot);
            if (lit > 0.01F) {
                Motion.across(g, x + 7, oy - 2, Mth.lerp(Math.min(1.0F, lit), x + 7, x + w - 8), oy + OPTION_HEIGHT - 2, 0x702AB8D0, 0x102AB8D0);
                Motion.box(g, x + 7, oy - 2, x + 8, oy + OPTION_HEIGHT - 2, Motion.alpha(Math.min(1.0F, lit), CYAN));
            }
            g.pose().pushPose();
            g.pose().translate((1.0F - in) * 24.0F + lit * 5.0F, 0.0F, 0.0F);
            g.drawString(this.font, label, x + 11, oy, Motion.alpha(in, Motion.mix(0xFFA8D8E0, CYAN, Math.min(1.0F, lit))), false);
            g.pose().popPose();
        }
    }

    private int optionAt(double mouseX, double mouseY) {
        int x = this.panelX();
        if (mouseX < x + 7 || mouseX > x + this.panelWidth() - 8) {
            return -1;
        }
        int i = (int) Math.floor((mouseY - this.optionsY() + 2) / OPTION_HEIGHT);
        return i >= 0 && i < this.options().size() && mouseY >= this.optionsY() - 2 ? i : -1;
    }

    private void choose(int i) {
        SafDialogue.Option option = this.options().get(i);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.5F));
        if (option.next() == null) {
            this.onClose();
        } else {
            go(option.next());
        }
    }

    private void skip() {
        typed = text(node).length();
        SafVoice.stop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.typing()) {
            this.skip();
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
                this.skip();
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

    /** Development aid: jumps the open talk to {@code id}. */
    public static void demoGo(String id) {
        go(id);
    }

    @Override
    public void onClose() {
        talkingAt = null;
        SafVoice.stop();
        super.onClose();
    }
}
