package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * 1.74.0: server to client: one of the Little Angel's great moments happened at {@code pos} (the client draws its wind and
 * golden light there and shakes the camera, {@code client/AngelEffects}).
 */
public record AngelBurst(Vec3 pos, int kind) implements CustomPacketPayload {

    /** It flung its wings open on arriving: rings of golden wind, a column of light, a flash. */
    public static final int ARRIVAL = 0;
    /** It drove its sword into the ground. */
    public static final int SLAM = 1;
    /** A cut of its sword landed. */
    public static final int CUT = 2;
    /** A great stroke of its wings. */
    public static final int GUST = 3;
    /** It was taken by the light. */
    public static final int DEATH = 4;
    /** How far off (blocks) a player is still told. */
    public static final double RANGE = 96.0D;

    public static final Type<AngelBurst> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "angel_burst"));
    public static final StreamCodec<FriendlyByteBuf, AngelBurst> CODEC = CustomPacketPayload.codec(
            (p, buf) -> {
                buf.writeVec3(p.pos);
                buf.writeVarInt(p.kind);
            },
            buf -> new AngelBurst(buf.readVec3(), buf.readVarInt()));

    /** Set by the client: what to do with one. */
    public static Consumer<AngelBurst> client = p -> {
    };

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(TYPE, CODEC, (p, c) -> client.accept(p));
            registrar.playToClient(AngelFx.TYPE, AngelFx.CODEC, (p, c) -> AngelFx.client.accept(p));
        });
    }

    public static void send(ServerLevel level, Vec3 pos, int kind) {
        AngelBurst burst = new AngelBurst(pos, kind);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(pos) < RANGE * RANGE && player.connection != null && player.connection.hasChannel(TYPE)) {
                player.connection.send(burst);
            }
        }
    }

    @Override
    public Type<AngelBurst> type() {
        return TYPE;
    }
}
