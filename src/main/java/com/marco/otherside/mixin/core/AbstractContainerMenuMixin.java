package com.marco.otherside.mixin.core;

import com.marco.otherside.world.AtlasKeeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.76.0: no click takes the Star Atlas out of the inventory of one who is on an island (both sides, see {@link AtlasKeeper}). */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void otherside$keepTheAtlas(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        if (AtlasKeeper.refuses((AbstractContainerMenu) (Object) this, slotId, button, clickType, player)) {
            ci.cancel();
        }
    }
}
