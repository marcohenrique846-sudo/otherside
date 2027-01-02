package com.marco.otherside.flesh;

import com.marco.otherside.OtherSide;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.IntConsumer;

/** 1.106.0: blood in someone's face: it runs down their screen for a few seconds (client/flesh/BloodScreen). */
public final class Blood {

    /** Set by the client. */
    public static IntConsumer screen = many -> {
    };

    private Blood() {
    }

    /** {@code many} splashes of it, one to four. */
    public static void splash(LivingEntity whom, int many) {
        if (whom instanceof ServerPlayer player && player.connection != null) {
            PacketDistributor.sendToPlayer(player, new Splash(many));
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Splash.TYPE, Splash.CODEC, (payload, context) -> context.enqueueWork(() -> screen.accept(payload.many())));
    }

    public record Splash(int many) implements CustomPacketPayload {
        public static final Type<Splash> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "blood_splash"));
        public static final StreamCodec<ByteBuf, Splash> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Splash::many, Splash::new);

        @Override
        public Type<Splash> type() {
            return TYPE;
        }
    }
}
