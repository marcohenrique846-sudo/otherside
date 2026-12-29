package com.marco.otherside.world;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sending the mod's payloads to players who may not know them (another mod's players, the tests' mock ones). */
public final class Senders {

    private Senders() {
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Sends {@code payload} to the players who can see {@code entity} (and to it, if it is one). */
    public static void broadcast(Entity entity, CustomPacketPayload payload) {
        if (entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (player == entity || player.distanceToSqr(entity) < 128.0D * 128.0D) {
                    send(player, payload);
                }
            }
        }
    }
}
