package com.marco.otherside.mixin.core;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.marco.otherside.world.AttributeLimits;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.104.0: armour past 30, which the game never had, goes on helping. The game's own sum is asked with 30 at most (past 100 it would stop
 * clamping, and past 125 a great blow would heal), and what it leaves of the blow is then cut further.
 */
@Mixin(CombatRules.class)
public abstract class CombatRulesMixin {

    @WrapMethod(method = "getDamageAfterAbsorb")
    private static float otherside$pastThirty(LivingEntity entity, float damage, DamageSource source, float armor, float toughness, Operation<Float> original) {
        return armor <= AttributeLimits.ARMOR ? original.call(entity, damage, source, armor, toughness)
                : original.call(entity, damage, source, AttributeLimits.ARMOR, toughness) * AttributeLimits.pierces(armor);
    }
}
