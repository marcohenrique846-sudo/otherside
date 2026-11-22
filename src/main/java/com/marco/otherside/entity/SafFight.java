package com.marco.otherside.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The rules of Saf's fight: in her arena, while she fights, nobody (out of creative) places or breaks a block or pours
 * a bucket.
 */
public final class SafFight {

    private SafFight() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> stop(event, event.getPlayer(), event.getPlayer().level(), event.getPos()));
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (event.getEntity() instanceof Player player) {
                stop(event, player, player.level(), event.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getItemStack().getItem() instanceof BucketItem) {
                stop(event, event.getEntity(), event.getLevel(), event.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (event.getItemStack().getItem() instanceof BucketItem) {
                stop(event, event.getEntity(), event.getLevel(), event.getPos());
            }
        });
    }

    /** Whether Saf's fight keeps {@code player} from building at {@code pos}. */
    public static boolean locked(Level level, Player player, BlockPos pos) {
        return !level.isClientSide && SafCoreEntity.locks(level, player, pos);
    }

    private static void stop(ICancellableEvent event, Player player, Level level, BlockPos pos) {
        if (locked(level, player, pos)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable("saf.otherside.locked"), true);
        }
    }
}
