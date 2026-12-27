package com.marco.otherside.mixin.core;

import com.marco.otherside.nether.ExtraBiomes;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 1.95.0: lets the Nether's biomes have one more among them, see {@link ExtraBiomes}. */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin implements ExtraBiomes {

    @Unique
    private final List<Pair<Climate.ParameterPoint, Holder<Biome>>> otherside$extra = new ArrayList<>();
    @Unique
    private volatile Climate.ParameterList<Holder<Biome>> otherside$all;
    @Unique
    private volatile Set<Holder<Biome>> otherside$possible;

    @Override
    public void otherside$add(Pair<Climate.ParameterPoint, Holder<Biome>> biome) {
        this.otherside$extra.add(biome);
        this.otherside$all = null;
        this.otherside$possible = null;
    }

    @Override
    public Set<Holder<Biome>> otherside$with(Set<Holder<Biome>> biomes) {
        if (this.otherside$extra.isEmpty()) {
            return biomes;
        }
        Set<Holder<Biome>> possible = this.otherside$possible;
        if (possible == null) {
            possible = new LinkedHashSet<>(biomes);
            for (var extra : this.otherside$extra) {
                possible.add(extra.getSecond());
            }
            this.otherside$possible = possible = Collections.unmodifiableSet(possible);
        }
        return possible;
    }

    @Inject(method = "parameters", at = @At("RETURN"), cancellable = true)
    private void otherside$withExtra(CallbackInfoReturnable<Climate.ParameterList<Holder<Biome>>> cir) {
        if (this.otherside$extra.isEmpty()) {
            return;
        }
        Climate.ParameterList<Holder<Biome>> all = this.otherside$all;
        if (all == null) {
            List<Pair<Climate.ParameterPoint, Holder<Biome>>> values = new ArrayList<>(cir.getReturnValue().values());
            values.addAll(this.otherside$extra);
            all = new Climate.ParameterList<>(values);
            this.otherside$all = all;
        }
        cir.setReturnValue(all);
    }
}
