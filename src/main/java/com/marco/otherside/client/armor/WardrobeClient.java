package com.marco.otherside.client.armor;

import com.marco.otherside.armor.Wardrobe;
import com.marco.otherside.armor.Wardrobes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Every player's wardrobe as last synced (the local player's own is the attachment itself, kept up to date by the same
 * messages), and what the armor layers draw: {@link #shown} in place of the armor, {@link #shownSub} under it.
 */
public final class WardrobeClient {

    private static final Map<Integer, Wardrobe> OTHERS = new HashMap<>();
    /** While the sub-armor layer draws, the armor slots it reads are the sub-armor's. */
    static boolean drawingSub;

    private WardrobeClient() {
    }

    public static void init() {
        Wardrobes.clientSync = sync -> {
            Minecraft mc = Minecraft.getInstance();
            Wardrobe wardrobe;
            if (mc.player != null && sync.entityId() == mc.player.getId()) {
                wardrobe = Wardrobes.of(mc.player);
            } else {
                wardrobe = OTHERS.computeIfAbsent(sync.entityId(), id -> new Wardrobe());
            }
            for (int i = 0; i < Math.min(Wardrobe.SLOTS, sync.items().size()); i++) {
                wardrobe.setStackInSlot(i, sync.items().get(i));
            }
            wardrobe.unpackModes(sync.modes());
        };
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            OTHERS.clear();
        } else if (mc.level.getGameTime() % 100L == 0L) {
            OTHERS.keySet().removeIf(id -> !(mc.level.getEntity(id) instanceof Player));
        }
    }

    public static Wardrobe of(Player player) {
        if (player instanceof LocalPlayer) {
            return Wardrobes.of(player);
        }
        return OTHERS.getOrDefault(player.getId(), EMPTY);
    }

    private static final Wardrobe EMPTY = new Wardrobe();

    /** What the armor layer draws on {@code slot} of {@code entity} (its armor, its cosmetic piece, or nothing). */
    public static ItemStack shown(LivingEntity entity, EquipmentSlot slot, ItemStack real) {
        if (!(entity instanceof Player player) || slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
            return real;
        }
        Wardrobe wardrobe = of(player);
        return drawingSub ? wardrobe.shownSub(slot) : wardrobe.shown(slot, real);
    }
}
