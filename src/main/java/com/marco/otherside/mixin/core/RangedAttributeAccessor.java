package com.marco.otherside.mixin.core;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.104.0: lets {@link com.marco.otherside.world.AttributeLimits} raise how much an attribute may be. */
@Mixin(RangedAttribute.class)
public interface RangedAttributeAccessor {

    @Mutable
    @Accessor("maxValue")
    void otherside$setMaxValue(double max);
}
