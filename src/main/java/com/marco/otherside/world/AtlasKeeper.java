package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.76.0: on an island the Star Atlas never leaves its holder's inventory (it is the way home): it cannot be thrown out (the
 * drop key, dragging it off the screen), put into a chest or any other container (clicking, shift-clicking, number keys,
 * dragging, bundles: see {@code mixin.core.AbstractContainerMenuMixin}), hung in an item frame, given to an armor stand or an
 * allay or dropped into a decorated pot; and one who dies there comes back still holding it.
 */
public final class AtlasKeeper {

    /** Where the atlases of one who died wait for them to come back (kept on the player). */
    private static final String KEPT = "otherside_atlas_kept";
    /** For the GameTests, whose server has no islands: players held as if they were on one. */
    private static final Set<UUID> HELD = ConcurrentHashMap.newKeySet();

    private AtlasKeeper() {
    }

    public static void holdForTest(Player player, boolean held) {
        if (held) {
            HELD.add(player.getUUID());
        } else {
            HELD.remove(player.getUUID());
        }
    }

    /** Whether {@code player} is somewhere their atlas must stay with them: on an island. */
    public static boolean bound(Player player) {
        return HELD.contains(player.getUUID())
                || IslandTravel.isIsland(StarAtlas.Place.of(player.level().dimension()));
    }

    private static boolean atlas(ItemStack stack) {
        return stack.is(OtherSide.STAR_ATLAS.get());
    }

    /** Tells the player why nothing happened. */
    private static void warn(Player player) {
        if (player instanceof ServerPlayer sp && sp.connection != null) {
            sp.displayClientMessage(Component.translatable("message.otherside.atlas_stays").withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** Whether this click in {@code menu} would take an atlas out of the player's inventory. */
    public static boolean takesAway(AbstractContainerMenu menu, int slotId, int button, ClickType type, Player player) {
        ItemStack carried = menu.getCarried();
        Slot slot = slotId >= 0 && slotId < menu.slots.size() ? menu.slots.get(slotId) : null;
        boolean own = slot != null && slot.container == player.getInventory();
        ItemStack in = slot == null ? ItemStack.EMPTY : slot.getItem();
        boolean takes = switch (type) {
            // set down outside the screen or in a slot that is not one's own, or put into a bundle
            case PICKUP -> slot == null ? slotId == AbstractContainerMenu.SLOT_CLICKED_OUTSIDE && atlas(carried)
                    : !own && atlas(carried) || bundled(carried, in) || bundled(in, carried);
            // shift-clicked out of one's inventory into the container that is open
            case QUICK_MOVE -> own && atlas(in) && menu != player.inventoryMenu;
            // a number key (or the off hand key) over a slot that is not one's own
            case SWAP -> slot != null && !own && (button >= 0 && button < 9 || button == 40)
                    && atlas(player.getInventory().getItem(button));
            case THROW -> atlas(in);
            // dragged over a slot that is not one's own
            case QUICK_CRAFT -> slot != null && !own && atlas(carried);
            default -> false;
        };
        return takes && bound(player);
    }

    private static boolean bundled(ItemStack bundle, ItemStack item) {
        return bundle.getItem() instanceof BundleItem && atlas(item);
    }

    /** Called by the menu before a click: true if it must not happen. */
    public static boolean refuses(AbstractContainerMenu menu, int slotId, int button, ClickType type, Player player) {
        if (!takesAway(menu, slotId, button, type, player)) {
            return false;
        }
        warn(player);
        return true;
    }

    /**
     * 1.77.0: the drop key was refused. The player's own game had already taken the atlas out of the hand before asking (it
     * never asks the item), so unless the server sends the inventory again it seems to have vanished.
     */
    public static void refusedDrop(Player player) {
        if (player instanceof ServerPlayer sp && sp.connection != null) {
            sp.containerMenu.sendAllDataToRemote();
        }
        warn(player);
    }

    public static void register() {
        // whatever else would throw it out: it goes straight back
        NeoForge.EVENT_BUS.addListener((ItemTossEvent event) -> {
            Player player = event.getPlayer();
            ItemStack stack = event.getEntity().getItem();
            if (player.level().isClientSide || !atlas(stack) || !bound(player)) {
                return;
            }
            event.setCanceled(true);
            if (!player.isAlive()) {
                keep(player, stack.copy());
                return;
            }
            giveBack(player, stack.copy());
            warn(player);
        });
        // dying: it is taken out of what falls, and waits
        NeoForge.EVENT_BUS.addListener((LivingDropsEvent event) -> {
            if (!(event.getEntity() instanceof Player player) || !bound(player)) {
                return;
            }
            for (Iterator<ItemEntity> it = event.getDrops().iterator(); it.hasNext(); ) {
                ItemStack stack = it.next().getItem();
                if (atlas(stack)) {
                    keep(player, stack.copy());
                    it.remove();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone event) -> restore(event.getOriginal(), event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (givesAway(event.getEntity(), event.getTarget(), event.getItemStack())) {
                event.setCanceled(true);
                warn(event.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (givesAway(event.getEntity(), event.getTarget(), event.getItemStack())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (atlas(event.getItemStack()) && bound(event.getEntity())
                    && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DecoratedPotBlock) {
                event.setUseBlock(TriState.FALSE);
            }
        });
    }

    private static boolean givesAway(Player player, Entity target, ItemStack stack) {
        return atlas(stack) && bound(player)
                && (target instanceof ItemFrame || target instanceof ArmorStand || target instanceof Allay);
    }

    /** Back into the hand if it is free, else wherever there is room; the player's own screen is told. */
    private static void giveBack(Player player, ItemStack stack) {
        var inventory = player.getInventory();
        if (player.getMainHandItem().isEmpty()) {
            inventory.setItem(inventory.selected, stack);
        } else if (!inventory.add(stack)) {
            player.containerMenu.setCarried(stack);
        }
        if (player instanceof ServerPlayer sp && sp.connection != null) {
            sp.containerMenu.sendAllDataToRemote();
        }
    }

    private static void keep(Player player, ItemStack stack) {
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(KEPT, Tag.TAG_COMPOUND);
        list.add(stack.save(player.registryAccess()));
        data.put(KEPT, list);
    }

    /** Gives {@code to} the atlases kept from {@code from}. */
    public static void restore(Player from, Player to) {
        CompoundTag data = from.getPersistentData();
        if (!data.contains(KEPT)) {
            return;
        }
        ListTag list = data.getList(KEPT, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(to.registryAccess(), list.getCompound(i));
            if (!stack.isEmpty() && !to.getInventory().add(stack)) {
                // no room (never so after dying): it waits on the new body
                keep(to, stack);
            }
        }
        data.remove(KEPT);
    }
}
