package com.marco.otherside.mixin.sodium;

import com.marco.otherside.client.PlantSway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With Sodium only: each time its terrain shader is set up for drawing, the plants' sway values go to it. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface", remap = false)
public abstract class SodiumShaderInterfaceMixin {

    @Inject(method = "setupState", at = @At("TAIL"), remap = false, require = 0)
    private void otherside$plantSway(CallbackInfo ci) {
        PlantSway.uploadToCurrentProgram();
    }
}
