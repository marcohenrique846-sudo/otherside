package com.marco.otherside.mixin.core;

import com.marco.otherside.client.accessory.SeraphFlight;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.77.0: gliding on the Seraph Wing, the mouse rolls and pitches the flight instead of turning the head (client). */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void otherside$barrelRoll(double yRot, double xRot, CallbackInfo ci) {
        if (SeraphFlight.turn((Entity) (Object) this, yRot, xRot)) {
            ci.cancel();
        }
    }
}
