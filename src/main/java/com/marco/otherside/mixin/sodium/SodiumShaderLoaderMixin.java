package com.marco.otherside.mixin.sodium;

import com.marco.otherside.client.PlantSway;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With Sodium only: its chunk vertex shader, as read from its jar, gets the plants' swaying ({@link PlantSway}). */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", remap = false)
public abstract class SodiumShaderLoaderMixin {

    @Inject(method = "getShaderSource", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void otherside$plantSway(ResourceLocation name, CallbackInfoReturnable<String> cir) {
        if (name.getPath().endsWith("blocks/block_layer_opaque.vsh")) {
            cir.setReturnValue(PlantSway.patchSodium(cir.getReturnValue()));
        }
    }
}
