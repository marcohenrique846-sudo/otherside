package com.marco.otherside.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marco.otherside.world.AttributeLimits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.104.0: past two hundred points of life the rows of hearts would climb over the screen: one row stands for all of it then, with the numbers
 * beside it, and a second for what absorbs. (The hearts themselves are still the game's, or whoever's draws them.)
 */
@Mixin(Gui.class)
public abstract class GuiHeartsMixin {

    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private int tickCount;
    @Shadow(remap = false)
    public int leftHeight;

    @WrapOperation(method = "renderHealthLevel", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderHearts(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"))
    private void otherside$oneRow(Gui gui, GuiGraphics graphics, Player player, int x, int y, int rowHeight, int regenerating, float most, int health, int shown, int absorbs, boolean blink,
                                  Operation<Void> hearts) {
        if (most + absorbs <= AttributeLimits.HEARTS_SHOWN) {
            hearts.call(gui, graphics, player, x, y, rowHeight, regenerating, most, health, shown, absorbs, blink);
            return;
        }
        hearts.call(gui, graphics, player, x, y, 10, regenerating < 0 ? -1 : this.tickCount % 25, 20.0F, otherside$of(health, most), otherside$of(shown, most), otherside$of(absorbs, most), blink);
        this.leftHeight = graphics.guiHeight() - y + (absorbs > 0 ? 20 : 10);
        String text = AttributeLimits.brief(health) + "/" + AttributeLimits.brief(most);
        graphics.drawString(this.minecraft.font, text, x - 3 - this.minecraft.font.width(text), y + 1, 0xFFFFFFFF, true);
        if (absorbs > 0) {
            text = "+" + AttributeLimits.brief(absorbs);
            graphics.drawString(this.minecraft.font, text, x - 3 - this.minecraft.font.width(text), y - 9, 0xFFFFD95A, true);
        }
    }

    private static int otherside$of(int points, float most) {
        return points <= 0 ? 0 : Mth.clamp(Mth.ceil(points / most * 20.0F), 1, 20);
    }
}
