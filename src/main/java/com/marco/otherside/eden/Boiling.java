package com.marco.otherside.eden;

import com.marco.otherside.beast.CrocodileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * 1.105.0: the water of the Ember Fen boils. It is the game's own water (so that it looks, flows and is swum in as any other, with any shader
 * pack): what makes it boil is where it is. Whoever is in it is scalded, unless fire does nothing to them; its steam is the client's
 * ({@link com.marco.otherside.client.eden.Steam}).
 */
public final class Boiling {

    public static final ResourceKey<DamageType> SCALD = ResourceKey.create(Registries.DAMAGE_TYPE, CrimsonEden.id("boiling_water"));
    public static final ResourceKey<DamageType> CROCODILE_FIRE = ResourceKey.create(Registries.DAMAGE_TYPE, CrimsonEden.id("crocodile_fire"));
    /** What it takes at each scald, and how many ticks lie between two. */
    public static final float HURT = 2.0F;
    public static final int EVERY = 12;

    private Boiling() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof LivingEntity living && living.level().dimension() == CrimsonEden.LEVEL && !living.level().isClientSide
                    && living.isInWater() && living.tickCount % EVERY == 0) {
                scald(living);
            }
        });
    }

    /** Whether water at {@code pos} boils. */
    public static boolean boils(Level level, BlockPos pos) {
        return level.dimension() == CrimsonEden.LEVEL && level.getBiome(pos).is(CrimsonEden.EMBER);
    }

    public static boolean bears(LivingEntity living) {
        return living.fireImmune() || living.hasEffect(MobEffects.FIRE_RESISTANCE) || living instanceof CrocodileEntity crocodile && crocodile.isCrimson();
    }

    private static void scald(LivingEntity living) {
        BlockPos at = BlockPos.containing(living.getX(), living.getY() + 0.1D, living.getZ());
        if (living.level().getFluidState(at).is(FluidTags.WATER) && boils(living.level(), at) && !bears(living)) {
            hurt(living);
        }
    }

    public static boolean hurt(LivingEntity living) {
        return living.hurt(living.damageSources().source(SCALD), HURT);
    }
}
