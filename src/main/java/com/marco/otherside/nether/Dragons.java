package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * 1.96.0: what passes between a dragon and its owner's client: the panel with its name (opened when it is tamed, and by a crouching
 * click), the orders given there, and a rider's keys.
 */
public final class Dragons {

    public static final int NAME_LENGTH = 32;

    /** Client hooks, set by the client: the panel to open, and whether the jump key is held. */
    public static Consumer<Panel> clientPanel = p -> {
    };
    public static BooleanSupplier clientLift = () -> false;

    private Dragons() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    /** To the client: open the panel of the dragon {@code entityId}; {@code naming}: it was tamed just now. */
    public record Panel(int entityId, boolean naming) implements CustomPacketPayload {
        public static final Type<Panel> TYPE = payloadType("dragon_panel");
        public static final StreamCodec<ByteBuf, Panel> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Panel::entityId, ByteBufCodecs.BOOL, Panel::naming, Panel::new);

        @Override
        public Type<Panel> type() {
            return TYPE;
        }
    }

    /** To the server: the dragon {@code entityId} is to be called {@code name} (empty: nothing), and to stay ({@code stay}) or come along. */
    public record Order(int entityId, String name, boolean stay) implements CustomPacketPayload {
        public static final Type<Order> TYPE = payloadType("dragon_order");
        public static final StreamCodec<ByteBuf, Order> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Order::entityId, ByteBufCodecs.stringUtf8(NAME_LENGTH * 4), Order::name,
                ByteBufCodecs.BOOL, Order::stay, Order::new);

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    /** To the server: a rider's keys: up ({@code lift}), and the breath ({@code breathe}). */
    public record Keys(boolean lift, boolean breathe) implements CustomPacketPayload {
        public static final Type<Keys> TYPE = payloadType("dragon_keys");
        public static final StreamCodec<ByteBuf, Keys> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Keys::lift, ByteBufCodecs.BOOL, Keys::breathe, Keys::new);

        @Override
        public Type<Keys> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1").optional();
            registrar.playToClient(Panel.TYPE, Panel.CODEC, (p, c) -> clientPanel.accept(p));
            registrar.playToServer(Order.TYPE, Order.CODEC, (p, c) -> order((ServerPlayer) c.player(), p));
            registrar.playToServer(Keys.TYPE, Keys.CODEC, (p, c) -> keys((ServerPlayer) c.player(), p));
        });
        // whoever rides sticks out over it: brushing the rock under a hill, or a hard landing, does them no harm
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(NetherDragonEntity::music); // 1.98.0: the young ones dance
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) -> {
            if (e.getEntity().getVehicle() instanceof ColossalDragonEntity && (e.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)
                    || e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL))) {
                e.setCanceled(true);
            }
        });
    }

    /** Opens the panel of {@code dragon} for {@code player} (from the server). */
    static void openPanel(Player player, NetherDragonEntity dragon, boolean naming) {
        if (player instanceof ServerPlayer to && to.connection != null && to.connection.hasChannel(Panel.TYPE)) {
            PacketDistributor.sendToPlayer(to, new Panel(dragon.getId(), naming));
        }
    }

    static void openPanel(Player player, NetherDragonEntity dragon) {
        openPanel(player, dragon, false);
    }

    /** What the panel says, from the one whose dragon it is and who is by it. */
    public static void order(ServerPlayer player, Order order) {
        if (player.level().getEntity(order.entityId()) instanceof NetherDragonEntity dragon && dragon.isAlive() && dragon.isOwnedBy(player) && dragon.distanceToSqr(player) < 32.0D * 32.0D) {
            String name = StringUtil.filterText(order.name()).strip();
            if (name.length() > NAME_LENGTH) {
                name = name.substring(0, NAME_LENGTH);
            }
            if (!name.equals(dragon.hasCustomName() ? dragon.getCustomName().getString() : "")) {
                dragon.setCustomName(name.isEmpty() ? null : Component.literal(name));
            }
            if (order.stay() != dragon.isOrderedToSit() && !dragon.isVehicle() && !dragon.isEvolving()) {
                dragon.stay(order.stay());
            }
        }
    }

    public static void keys(ServerPlayer player, Keys keys) {
        if (player.getVehicle() instanceof ColossalDragonEntity dragon && dragon.getControllingPassenger() == player) {
            dragon.setLift(keys.lift());
            if (keys.breathe()) {
                dragon.breathe();
            }
        }
    }
}
