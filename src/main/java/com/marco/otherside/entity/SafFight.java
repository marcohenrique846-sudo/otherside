package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The rules of Saf's fight: in her arena, while she fights, nobody (out of creative) places or breaks a block or pours
 * a bucket; and the blows timed on the bar come from the client as a {@link Strike}.
 */
public final class SafFight {

    private SafFight() {
    }

    /** Client to server: a blow timed on the bar at Saf's core (accuracy 0 at the bar's ends to 1 in its middle, below 0 a miss). */
    public record Strike(int entity, float accuracy) implements CustomPacketPayload {
        public static final Type<Strike> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_strike"));
        public static final StreamCodec<ByteBuf, Strike> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Strike::entity, ByteBufCodecs.FLOAT, Strike::accuracy, Strike::new);

        @Override
        public Type<Strike> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(Strike.TYPE, Strike.CODEC, (payload, context) -> {
                    ServerPlayer player = (ServerPlayer) context.player();
                    if (player.level().getEntity(payload.entity()) instanceof SafCoreEntity core) {
                        core.barStrike(player, payload.accuracy());
                    }
                }));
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
