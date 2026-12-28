package com.marco.otherside.client;

import com.marco.otherside.entity.MitEntity;
import com.marco.otherside.world.MitQuest;
import net.minecraft.client.Minecraft;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Mit's dialogue box (1.68.0): a panel at the foot of the screen with her portrait (her model, following the mouse), her name
 * and her lines typed out a letter at a time. A click (or space, or enter) shows the whole line, then the next; after the last
 * the box closes. It slides up into place with a small overshoot and does not pause the game. Since 1.73.0 she says each line
 * aloud (her voice, from Fish Audio), the letters typed at about the pace she speaks.
 */
public class MitDialogueScreen extends Screen {

    private static final int PANEL_H = 78;
    /** Letters typed per tick: about as fast as she says them. */
    private static final float SPEED = 0.8F;
    /** 1.91.1: the older Mit's English voice takes its time. */
    private static final float SLOW = 0.45F;

    private final int entityId;
    private final List<String> lines;
    /** The sound of a line, by its lang key. */
    private final java.util.function.Function<String, net.minecraft.resources.ResourceLocation> voices;
    /** What happens when she has said it all (not when the screen is just closed). */
    private final Runnable after;
    /** 1.91.0: the older Mit is taller, and her panel is violet and gold. */
    private final boolean older;
    private final float pace;
    private int line;
    private int ticks;
    /** Ticks since the line began. */
    private int lineTicks;
    private boolean full;
    /** The line whose voice has been started (-1: none yet), and its sound. */
    private int voiced = -1;
    @Nullable
    private SoundInstance voice;

    public MitDialogueScreen(MitQuest.Talk talk) {
        super(Component.translatable("entity.otherside.mit"));
        this.entityId = talk.entity();
        this.lines = talk.lines();
        this.voices = MitQuest::voice;
        this.after = () -> {
        };
        this.older = false;
        this.pace = SPEED;
    }

    /** 1.91.0: the older Mit's lines; when she has asked for the atlas, the end of them lets her take it. */
    public MitDialogueScreen(com.marco.otherside.world.OlderMitQuest.Say say) {
        super(Component.translatable("entity.otherside.mit_older"));
        this.entityId = say.entity();
        this.lines = say.lines();
        this.voices = key -> com.marco.otherside.world.OlderMitQuest.voice(key, Minecraft.getInstance().options.languageCode);
        this.after = () -> {
            if (say.stageOf().asks()) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.world.OlderMitQuest.Ready(say.entity(), false));
            }
        };
        this.older = true;
        this.pace = Minecraft.getInstance().options.languageCode.equals("pt_br") ? SPEED : SLOW;
    }

    @Nullable
    private MitEntity mit() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getEntity(this.entityId) instanceof MitEntity m ? m : null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private String text() {
        return Component.translatable(this.lines.get(this.line)).getString();
    }

    @Override
    public void tick() {
        this.ticks++;
        this.lineTicks++;
        String text = this.text();
        int shown = Math.min(text.length(), (int) (this.lineTicks * this.pace));
        if (!this.full && shown >= text.length()) {
            this.full = true;
        }
        if (this.voiced != this.line) {
            this.say();
        }
        Minecraft mc = Minecraft.getInstance();
        MitEntity mit = this.mit();
        if (mc.player != null && (mit == null || mit.distanceToSqr(mc.player) > 12.0D * 12.0D)) {
            this.onClose();
        }
    }

    /** Says the line on screen (stopping the one before). */
    private void say() {
        this.hush();
        this.voiced = this.line;
        this.voice = new SimpleSoundInstance(this.voices.apply(this.lines.get(this.line)), SoundSource.VOICE, 1.0F, 1.0F,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true);
        Minecraft.getInstance().getSoundManager().play(this.voice);
    }

    private void hush() {
        if (this.voice != null) {
            Minecraft.getInstance().getSoundManager().stop(this.voice);
            this.voice = null;
        }
    }

    @Override
    public void removed() {
        this.hush();
        super.removed();
    }

    private void advance() {
        if (!this.full) {
            this.full = true;
            this.lineTicks = (int) Math.ceil(this.text().length() / this.pace) + 1;
            return;
        }
        if (this.line + 1 >= this.lines.size()) {
            this.onClose();
            this.after.run();
            return;
        }
        this.line++;
        this.lineTicks = 0;
        this.full = false;
        this.say();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.advance();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            this.advance();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        // no blur: the world stays in view
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        int w = Math.min(380, this.width - 24);
        int x = (this.width - w) / 2;
        // slides up with a little overshoot (ease out back)
        float k = Mth.clamp((this.ticks + partial) / 7.0F, 0.0F, 1.0F);
        float c1 = 1.70158F;
        float back = 1.0F + (c1 + 1.0F) * (float) Math.pow(k - 1.0F, 3) + c1 * (float) Math.pow(k - 1.0F, 2);
        int y = this.height - PANEL_H - 10 + Math.round((1.0F - back) * 40.0F);
        int alpha = (int) (Mth.clamp(k * 1.5F, 0.0F, 1.0F) * 235.0F) << 24;

        // the panel: a pale blue edge, deep blue inside, a lighter band at the top
        graphics.fill(x - 2, y - 2, x + w + 2, y + PANEL_H + 2, alpha | (this.older ? 0xE8C27A : 0x9FD8FF));
        graphics.fill(x - 1, y - 1, x + w + 1, y + PANEL_H + 1, alpha | (this.older ? 0x3A2A5E : 0x24345A));
        graphics.fill(x, y, x + w, y + PANEL_H, alpha | (this.older ? 0x181230 : 0x10182C));
        graphics.fill(x, y, x + w, y + 2, alpha | (this.older ? 0x54408A : 0x2C4472));

        // her light wandering behind the words, stars rising through it, a glint running round the edge
        int light = this.older ? 0xE8C27A : 0x9FD8FF;
        Motion.glow(graphics, x + w * (0.55F + 0.3F * Mth.sin(Motion.time() * 0.35F)), y + PANEL_H * 0.6F, w * 0.4F, PANEL_H * 0.8F, Motion.alpha(0.13F * k, light));
        Motion.motes(graphics, x + 2, y + 3, x + w - 2, y + PANEL_H - 2, 26, 7.0F, mouseX, mouseY, 0.5F * k, light, 0xFFFFFF, this.older ? 0xB99CFF : 0x7FA8FF);
        Motion.runner(graphics, x - 2, y - 2, w + 4, PANEL_H + 4, Motion.time() * 0.08F, 90.0F, 0xFFFFFF, 0.8F * k);

        // the portrait
        int px = x + 6;
        int py = y + 6;
        int pw = 58;
        int ph = PANEL_H - 12;
        graphics.fill(px, py, px + pw, py + ph, alpha | 0x1C2A48);
        MitEntity mit = this.mit();
        if (mit != null && k > 0.3F) {
            // close on her head and shoulders (she floats: her chest is about 1.4 above her feet)
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, px, py, px + pw, py + ph, this.older ? 51 : 50, this.older ? 0.70F : 0.55F, mouseX, mouseY, mit);
        }
        graphics.renderOutline(px, py, pw, ph, alpha | 0x5E86C2);
        if (!this.full) { // she is speaking
            float beat = 0.5F + 0.5F * Mth.sin((this.ticks + partial) * 0.5F);
            graphics.renderOutline(px - 1, py - 1, pw + 2, ph + 2, Motion.alpha(0.25F + 0.45F * beat, light));
        }

        // the name tag
        Component name = this.title;
        int nw = this.font.width(name) + 12;
        // (it pops out a moment after the panel)
        float tag = Motion.back((this.ticks + partial - 4.0F) / 6.0F);
        graphics.pose().pushPose();
        graphics.pose().translate(px + pw + 8, y - 1, 0.0F);
        graphics.pose().scale(Math.max(0.01F, tag), Math.max(0.01F, tag), 1.0F);
        graphics.pose().translate(-(px + pw + 8), -(y - 1), 0.0F);
        graphics.fill(px + pw + 8, y - 8, px + pw + 8 + nw, y + 6, alpha | (this.older ? 0x7A5BB8 : 0x3D6FB8));
        graphics.fill(px + pw + 9, y - 7, px + pw + 7 + nw, y + 5, alpha | (this.older ? 0x9A7AD9 : 0x5B8FD9));
        graphics.drawString(this.font, name, px + pw + 14, y - 4, 0xFFFFFF, true);
        graphics.pose().popPose();

        // the line, typed out
        String text = this.text();
        int shown = this.full ? text.length() : Math.min(text.length(), (int) ((this.lineTicks + partial) * this.pace));
        int tx = px + pw + 10;
        int ty = y + 12;
        List<FormattedCharSequence> wrapped = this.font.split(Component.literal(text.substring(0, shown)), x + w - tx - 10);
        for (int i = 0; i < wrapped.size(); i++) {
            graphics.drawString(this.font, wrapped.get(i), tx, ty, 0xEAF4FF, false);
            if (!this.full && i == wrapped.size() - 1 && shown > 0) { // the light at the tip of what is being said
                Motion.glow(graphics, tx + this.font.width(wrapped.get(i)), ty + 4, 9.0F, 8.0F, Motion.alpha(0.55F, light));
            }
            ty += 11;
        }

        // where one is in what she says, and how to go on (blinking once the line is all there)
        graphics.drawString(this.font, (this.line + 1) + "/" + this.lines.size(), x + w - 24, y + 6, 0x6F8FC0, false);
        if (this.full) {
            Component hint = Component.translatable(this.line + 1 >= this.lines.size() ? "dialogue.otherside.close" : "dialogue.otherside.next");
            float hop = Mth.sin((this.ticks + partial) * 0.22F);
            graphics.drawString(this.font, hint, x + w - 8 - this.font.width(hint) + Math.round(hop * 1.5F), y + PANEL_H - 12,
                    Motion.alpha(0.7F + 0.3F * hop, 0x9FD8FF), false);
        }
    }
}
