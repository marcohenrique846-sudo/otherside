package com.marco.otherside.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marco.otherside.client.RainClient;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.53.0: the game's rain and snow lean with the wind ({@link RainClient#slantX}): every corner of their columns (drawn
 * relative to the camera) is pushed along the wind by its height above the camera, so each column leans as one straight
 * sheet. Optional ({@code require = 0}): if another mod changes the weather drawing, the rain just falls straight.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererRainMixin {

    @WrapOperation(method = "renderSnowAndRain(Lnet/minecraft/client/renderer/LightTexture;FDDD)V", require = 0,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;addVertex(FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer otherside$slant(BufferBuilder buffer, float x, float y, float z, Operation<VertexConsumer> original) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        return original.call(buffer, x + RainClient.slantX(partialTick) * y, y, z + RainClient.slantZ(partialTick) * y);
    }
}
