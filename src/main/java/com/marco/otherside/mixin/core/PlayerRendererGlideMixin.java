package com.marco.otherside.mixin.core;

import com.marco.otherside.client.accessory.SeraphFlight;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 1.77.0: a gliding player's body is twisted toward the way they move by an angle the game takes with {@code acos} of a
 * number that rounding can put a hair above 1: flying exactly along the look (as the Seraph Wing's flight and its dash
 * do) that gave no angle at all, and the body vanished. The number is kept in range; the one flying with
 * {@link SeraphFlight} is not twisted (its roll is the flyer's own).
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererGlideMixin {

    @Redirect(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;acos(D)D"))
    private double otherside$twist(double cosine, AbstractClientPlayer player, PoseStack poseStack, float bob, float yBodyRot,
                                   float partialTick, float scale) {
        return SeraphFlight.flying(player) ? 0.0D : Math.acos(Mth.clamp(cosine, -1.0D, 1.0D));
    }
}
