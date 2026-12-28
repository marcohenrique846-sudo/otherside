package com.marco.otherside.client.injury;

import com.marco.otherside.injury.BandageItem;
import com.marco.otherside.injury.BodyPart;
import com.marco.otherside.injury.Injuries;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The bandage's screen: the body drawn large with each part coloured by its wound; hovering a part tells what the wound
 * does, clicking a wounded one bandages it (the server takes one bandage). Closes when the bandages run out.
 */
public class BandageScreen extends Screen {

    private static final int SCALE = 5;
    private int bodyX;
    private int bodyY;
    private long openedAt;

    public BandageScreen() {
        super(Component.translatable("injury.otherside.screen"));
    }

    @Override
    protected void init() {
        this.bodyX = this.width / 2 - 8 * SCALE;
        this.bodyY = this.height / 2 - 17 * SCALE + 6;
        this.openedAt = net.minecraft.Util.getMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static boolean holdingBandage() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof BandageItem) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        if (!holdingBandage()) {
            this.onClose();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        com.marco.otherside.client.gui.ScreenMotion.dim(g, this);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Injuries.Sync s = InjuryClient.of(player);
        float open = Mth.clamp((net.minecraft.Util.getMillis() - this.openedAt) / 250.0F, 0.0F, 1.0F);
        int cx = this.width / 2;
        int top = this.bodyY - 28;
        g.drawCenteredString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), cx, top, 0xFFF4F0E6);
        int hovered = InjuryClient.partAt(this.bodyX, this.bodyY, SCALE, mouseX, mouseY);
        // a soft red glow behind the body when badly wounded
        int worst = 0;
        for (BodyPart part : BodyPart.ALL) {
            worst = Math.max(worst, s == null ? 0 : s.level(part));
        }
        if (worst > 0) {
            float beat = 0.7F + 0.3F * Mth.sin(Motion.time() * (2.0F + worst));
            Motion.glow(g, cx, this.bodyY + 14 * SCALE, 22 * SCALE, 26 * SCALE, Motion.alpha(0.16F * worst * open * beat, 0xB01020));
        }
        Motion.motes(g, cx - 26 * SCALE, this.bodyY - 10, cx + 26 * SCALE, this.bodyY + 36 * SCALE, 24, 8.0F, mouseX, mouseY, 0.4F * open, worst > 0 ? 0xFF8A7A : 0xA8F0C0);
        InjuryClient.drawLiving(g, this.bodyX, this.bodyY, s, SCALE, hovered, (net.minecraft.Util.getMillis() - this.openedAt) / 520.0F);
        // the parts' names beside the body
        for (BodyPart part : BodyPart.ALL) {
            int[] r = InjuryClient.rects(part)[0];
            int level = s == null ? 0 : s.level(part);
            int y = this.bodyY + (r[1] + r[3] / 2) * SCALE - 4;
            Component name = Component.translatable("injury.otherside.part." + part.key);
            // they slide out of the body, and lean out while the mouse is on their part
            float in = Motion.out((net.minecraft.Util.getMillis() - this.openedAt - 180.0F - part.ordinal() * 55.0F) / 260.0F);
            if (in <= 0.03F) {
                continue;
            }
            float lit = Motion.hover("name." + part, hovered == part.ordinal());
            int color = Motion.alpha(in, Motion.mix(level > 0 ? InjuryClient.colour(level) : 0xFF9AA8A0, 0xFFFFFFFF, lit * 0.7F));
            float away = (1.0F - in) * -22.0F + lit * 4.0F;
            boolean right = part == BodyPart.ARMS || part == BodyPart.FEET;
            int nx = right ? this.bodyX + 16 * SCALE + 12 : this.bodyX - 12 - this.font.width(name);
            g.pose().pushPose();
            g.pose().translate(right ? away : -away, 0.0F, 0.0F);
            g.drawString(this.font, name, nx, y, color);
            float rule = this.font.width(name) * lit;
            Motion.box(g, right ? nx : nx + this.font.width(name) - rule, y + 10, right ? nx + rule : nx + this.font.width(name), y + 11, color);
            g.pose().popPose();
        }
        g.drawCenteredString(this.font, Component.translatable(s == null || s.levels() == 0 ? "injury.otherside.none" : "injury.otherside.hint")
                .withStyle(ChatFormatting.GRAY), cx, this.bodyY + 34 * SCALE + 10, 0xFFFFFFFF);
        if (hovered >= 0) {
            BodyPart part = BodyPart.byIndex(hovered);
            int level = s == null ? 0 : s.level(part);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("injury.otherside.part." + part.key).withStyle(ChatFormatting.WHITE));
            lines.add(Component.translatable("injury.otherside.level." + level).withStyle(level > 0 ? ChatFormatting.RED : ChatFormatting.GREEN));
            if (level > 0) {
                lines.add(Component.translatable("injury.otherside.effect." + part.key).withStyle(ChatFormatting.GRAY));
                if (level >= InjuryClient.max()) {
                    lines.add(Component.translatable("injury.otherside.bleeding").withStyle(ChatFormatting.DARK_RED));
                }
                lines.add(Component.translatable("injury.otherside.click").withStyle(ChatFormatting.YELLOW));
            } else if (s != null && s.bandaged(part)) {
                lines.add(Component.translatable("injury.otherside.wrapped").withStyle(ChatFormatting.GRAY));
            }
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int part = InjuryClient.partAt(this.bodyX, this.bodyY, SCALE, mouseX, mouseY);
        var player = Minecraft.getInstance().player;
        if (part >= 0 && button == 0 && player != null && InjuryClient.level(player, BodyPart.byIndex(part)) > 0) {
            PacketDistributor.sendToServer(new Injuries.Bandage(part));
            Motion.kick("body." + BodyPart.byIndex(part), 9.0F);
            Motion.burst((float) mouseX, (float) mouseY, 0xF4F0E6, 16, 90.0F);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
