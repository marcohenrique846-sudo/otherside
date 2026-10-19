package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.CompanionEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Server side of the accessory levels ({@link AccessoryLevel}): experience earned by companions (on the worn item's
 * stack, or on a companion set free on the ground), the Power Bribe, and the level-up fanfare.
 */
public final class AccessoryLeveling {

    /** What a Power Bribe did: raised the worn accessory in {@code slot}, or nothing (all at their top, or none worn). */
    public record BribeResult(int slot, boolean anyWorn) {
        public boolean raised() {
            return this.slot >= 0;
        }
    }

    private AccessoryLeveling() {
    }

    /**
     * A fairy's flight ran out to the end (its whole cooldown spent): one experience point for that fairy, on the worn
     * item if it is the equipped one, otherwise on the fairy itself.
     */
    public static void flightSpent(ServerPlayer owner, Entity source) {
        if (source instanceof CompanionEntity companion) {
            grantXp(owner, companion, 1);
        }
    }

    /** Gives {@code amount} experience to {@code companion} (its slot's stack while equipped); celebrates a level-up. */
    public static void grantXp(ServerPlayer owner, CompanionEntity companion, int amount) {
        int slot = companion.isEquipped() ? Accessories.slotOf(owner, companion) : -1;
        if (slot >= 0) {
            AccessoryInventory inv = Accessories.of(owner);
            ItemStack stack = inv.getStackInSlot(slot);
            AccessoryLevel before = AccessoryLevel.of(stack);
            AccessoryLevel after = before.plusXp(stack.getItem(), amount);
            ItemStack copy = stack.copy();
            copy.set(OtherSide.ACCESSORY_LEVEL.get(), after);
            inv.setStackInSlot(slot, copy);
            companion.setProgress(after);
            if (after.level() > before.level()) {
                celebrate(owner, copy, after.level());
            }
        } else {
            Item item = companion.getProgressItem();
            AccessoryLevel before = companion.getProgress();
            AccessoryLevel after = before.plusXp(item, amount);
            companion.setProgress(after);
            if (after.level() > before.level()) {
                celebrate(owner, new ItemStack(item), after.level());
            }
        }
    }

    /**
     * Power Bribe: raises the first worn accessory that can still rise (the back slot, then the blade) one level at
     * once. On the client it only predicts the result (for the hand swing).
     */
    public static BribeResult bribe(net.minecraft.world.entity.player.Player player) {
        AccessoryInventory inv = Accessories.of(player);
        boolean anyWorn = false;
        for (int slot = 0; slot < Accessories.SLOTS; slot++) {
            ItemStack stack = inv.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            anyWorn = true;
            AccessoryLevel level = AccessoryLevel.of(stack);
            if (level.isMax(stack.getItem())) {
                continue;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                AccessoryLevel next = level.next(stack.getItem());
                ItemStack copy = stack.copy();
                copy.set(OtherSide.ACCESSORY_LEVEL.get(), next);
                inv.setStackInSlot(slot, copy);
                celebrate(serverPlayer, copy, next.level());
            }
            return new BribeResult(slot, true);
        }
        return new BribeResult(-1, anyWorn);
    }

    /** Level-up: chime, a burst of light around the owner and a message (the Dark Fairy has its own). */
    public static void celebrate(ServerPlayer owner, ItemStack stack, int level) {
        ServerLevel world = owner.serverLevel();
        double x = owner.getX();
        double y = owner.getY() + 1.0D;
        double z = owner.getZ();
        world.playSound(null, x, y, z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.8F);
        world.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
        world.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 40, 0.5D, 0.8D, 0.5D, 0.35D);
        boolean darkFairy = stack.is(OtherSide.FAIRY.get()) && level >= 2;
        boolean ball = stack.is(OtherSide.BATTERY_PACK.get()) && level >= 2;
        world.sendParticles(darkFairy ? ParticleTypes.REVERSE_PORTAL : ball ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD, x, y, z, 30,
                0.4D, 0.7D, 0.4D, ball ? 0.6D : 0.08D);
        owner.displayClientMessage(darkFairy ? Component.translatable("message.otherside.fairy_dark")
                : ball ? Component.translatable("message.otherside.battery_ball")
                : Component.translatable("message.otherside.accessory_level_up", stack.getHoverName(), level), true);
    }
}
