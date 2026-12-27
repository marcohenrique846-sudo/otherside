package com.marco.otherside.mixin.core;

import com.marco.otherside.client.FrozenLight;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 1.95.0: the cold light of the Frozen Spires, see {@link FrozenLight}. */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {

    @ModifyArg(method = "updateLightTexture", index = 7, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;adjustLightmapColors(Lnet/minecraft/client/multiplayer/ClientLevel;FFFFIILorg/joml/Vector3f;)V"))
    private Vector3f otherside$coldLight(Vector3f light) {
        return FrozenLight.cool(light);
    }
}
