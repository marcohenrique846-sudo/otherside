package com.marco.otherside.mixin.core;

import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.96.0: a frame of obsidian can be lit in the Hearthlands too. */
@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockMixin {

    @Inject(method = "inPortalDimension", at = @At("HEAD"), cancellable = true)
    private static void otherside$hearthlands(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (Hearthlands.in(level)) {
            cir.setReturnValue(true);
        }
    }
}
