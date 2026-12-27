package com.marco.otherside.mixin.core;

import com.marco.otherside.nether.ExtraBiomes;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * 1.95.0: the list of the biomes a source may give is made once, and the game has it made while it checks a world, before
 * {@link ExtraBiomes} are added: they are put to it here.
 */
@Mixin(BiomeSource.class)
public abstract class BiomeSourceMixin {

    @Inject(method = "possibleBiomes", at = @At("RETURN"), cancellable = true)
    private void otherside$withExtra(CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        if (this instanceof ExtraBiomes more) {
            Set<Holder<Biome>> all = more.otherside$with(cir.getReturnValue());
            if (all != cir.getReturnValue()) {
                cir.setReturnValue(all);
            }
        }
    }
}
