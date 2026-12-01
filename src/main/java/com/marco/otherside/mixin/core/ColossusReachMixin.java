package com.marco.otherside.mixin.core;

import com.marco.otherside.world.ColossusBuild;
import com.marco.otherside.world.ColossusIsle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.79.0: a chest or a table set down on the colossus is a block far out in its building plot ({@link ColossusBuild}). One
 * is near enough to keep it open while near where it is on the colossus.
 */
@Mixin(Player.class)
public abstract class ColossusReachMixin {

    @Inject(method = "canInteractWithBlock", at = @At("HEAD"), cancellable = true)
    private void otherside$onColossus(BlockPos pos, double distance, CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (ColossusBuild.inPlot(pos) && ColossusIsle.here(self.level())) {
            cir.setReturnValue(ColossusBuild.reaches(self, ColossusBuild.cellOf(pos), distance + 1.0D));
        }
    }
}
