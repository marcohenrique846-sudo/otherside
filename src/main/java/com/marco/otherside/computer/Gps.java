package com.marco.otherside.computer;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * The GPS of Saf's system: a player follows one point at a time (kept with the player), shown on their screen as an
 * arrow and the distance ({@code GpsHud} on the client) while they are within its reach ({@link ComputerBlockEntity#gpsRange}) of
 * the Map Tracker that set it. Coming within {@link #ARRIVED} blocks of it, they have arrived and it is done.
 */
public final class Gps {

    public static final double ARRIVED = 4.0D;
    private static final String KEY = "OthersideGps";

    private Gps() {
    }

    /** What {@code player} follows: {Name, X, Y, Z, Dimension, Tracker, Range}, or null. */
    @Nullable
    public static CompoundTag target(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(KEY) ? data.getCompound(KEY) : null;
    }

    public static void set(ServerPlayer player, String name, int x, int y, int z, BlockPos tracker, int range) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Name", name);
        tag.putInt("X", x);
        tag.putInt("Y", y);
        tag.putInt("Z", z);
        tag.putString("Dimension", player.level().dimension().location().toString());
        tag.putLong("Tracker", tracker.asLong());
        tag.putInt("Range", range);
        player.getPersistentData().put(KEY, tag);
        Computers.sendGps(player);
    }

    public static void clear(ServerPlayer player) {
        player.getPersistentData().remove(KEY);
        Computers.sendGps(player);
    }

    /** Every half second: arrived? */
    public static void tick(ServerPlayer player) {
        if (player.tickCount % 10 != 0) {
            return;
        }
        CompoundTag target = target(player);
        if (target == null || !target.getString("Dimension").equals(player.level().dimension().location().toString())) {
            return;
        }
        double dx = player.getX() - (target.getInt("X") + 0.5D), dz = player.getZ() - (target.getInt("Z") + 0.5D);
        if (dx * dx + dz * dz <= ARRIVED * ARRIVED) {
            player.displayClientMessage(Component.translatable("computer.otherside.gps.arrived", target.getString("Name")), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
            clear(player);
        }
    }
}
