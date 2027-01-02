package com.marco.otherside.mixin.core;

import com.marco.otherside.client.eden.EdenSky;
import com.marco.otherside.eden.CrimsonEden;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.107.0: the clouds of the Crimson Eden have its colours ({@link EdenSky#clouds}), whoever draws them (the game or Sodium). */
@Mixin(ClientLevel.class)
public abstract class CloudColorMixin {

    @Inject(method = "getCloudColor", at = @At("HEAD"), cancellable = true)
    private void otherside$edenClouds(float partialTick, CallbackInfoReturnable<Vec3> result) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (level.dimension() == CrimsonEden.LEVEL) {
            result.setReturnValue(EdenSky.clouds(level, partialTick));
        }
    }
}
