package com.marco.otherside.mixin.core;

import com.marco.otherside.world.SpiritDimension;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A sign written in the Overworld is written in the Spirit Dimension too. */
@Mixin(SignBlockEntity.class)
public abstract class SignBlockEntityMixin {

    @Inject(method = {"setText", "setWaxed"}, at = @At("RETURN"))
    private void otherside$mirror(CallbackInfoReturnable<Boolean> cir) {
        SignBlockEntity sign = (SignBlockEntity) (Object) this;
        if (cir.getReturnValueZ() && sign.getLevel() != null) {
            SpiritDimension.changed(sign.getLevel(), sign.getBlockPos());
        }
    }
}
