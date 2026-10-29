package com.marco.otherside.computer;

import com.marco.otherside.OtherSide;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Computer and its devices (the blocks and items are in {@link OtherSide}): the block entity and the case's menu, and
 * the messages between a computer's system on the client and the computer on the server. The client asks with an
 * {@link Action}; the server answers with the computer's {@link State} (also sent to whoever is looking at a computer
 * when the Wi-Fi gets a new message). The point a player follows on the GPS goes to them as a {@link GpsTarget}.
 */
public final class Computers {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OtherSide.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, OtherSide.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<ComputerBlockEntity>> COMPUTER = BLOCK_ENTITIES.register("computer",
            () -> BlockEntityType.Builder.of(ComputerBlockEntity::new, OtherSide.COMPUTER.get()).build(null));
    public static final Supplier<MenuType<ComputerMenu>> COMPUTER_MENU = MENUS.register("computer",
            () -> IMenuTypeExtension.create(ComputerMenu::new));

    /** How close a player must stay to use a computer. */
    public static final double REACH = 8.0D;

    /** Set by the client: a computer's state arrived (opening its system when {@code open}). */
    public static Consumer<State> clientState = state -> {
    };
    /** Set by the client: the point the player follows changed (empty: none). */
    public static Consumer<CompoundTag> clientGps = tag -> {
    };

    /** Who is looking at which computer (to send them the Wi-Fi's new messages). */
    private static final Map<UUID, BlockPos> VIEWERS = new HashMap<>();

    private Computers() {
    }

    /** Server to client: a computer's state ({@link ComputerBlockEntity#snapshot}); {@code open} opens its system. */
    public record State(BlockPos pos, CompoundTag data, boolean open) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "computer_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, State::pos, ByteBufCodecs.COMPOUND_TAG, State::data, ByteBufCodecs.BOOL, State::open, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    /** Client to server: something done in a computer's system ({@code kind}, with its {@code args}). */
    public record Action(BlockPos pos, String kind, CompoundTag args) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "computer_action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Action::pos, ByteBufCodecs.STRING_UTF8, Action::kind, ByteBufCodecs.COMPOUND_TAG, Action::args, Action::new);

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    /** Server to client: the point the player follows (empty: none). */
    public record GpsTarget(CompoundTag target) implements CustomPacketPayload {
        public static final Type<GpsTarget> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "gps_target"));
        public static final StreamCodec<ByteBuf, GpsTarget> CODEC = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, GpsTarget::target, GpsTarget::new);

        @Override
        public Type<GpsTarget> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(State.TYPE, State.CODEC, (payload, context) -> clientState.accept(payload));
            registrar.playToClient(GpsTarget.TYPE, GpsTarget.CODEC, (payload, context) -> clientGps.accept(payload.target()));
            registrar.playToServer(Action.TYPE, Action.CODEC, (payload, context) -> act((ServerPlayer) context.player(), payload));
        });
        // sneaking with something in hand skips the block: the case opens anyway
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getEntity().isSecondaryUseActive() && !event.getItemStack().isEmpty()
                    && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof ComputerBlock) {
                if (event.getEntity() instanceof ServerPlayer player) {
                    ComputerBlock.use(player, event.getPos());
                }
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Gps.tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && Gps.target(player) != null) {
                sendGps(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> VIEWERS.remove(event.getEntity().getUUID()));
    }

    /** Opens {@code computer}'s system for {@code player} (it is on; {@code wasOn}: it was already, so it does not boot again). */
    public static void open(ServerPlayer player, ComputerBlockEntity computer, boolean wasOn) {
        computer.findDevices();
        VIEWERS.put(player.getUUID(), computer.getBlockPos());
        CompoundTag data = computer.snapshot(player);
        data.putBoolean("WasOn", wasOn);
        sendTo(player, new State(computer.getBlockPos(), data, true));
    }

    private static void send(ServerPlayer player, ComputerBlockEntity computer) {
        sendTo(player, new State(computer.getBlockPos(), computer.snapshot(player), false));
    }

    /** {@code computer} changed by itself (switched off): whoever looks at it is told. */
    public static void changed(ComputerBlockEntity computer) {
        if (!(computer.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (Map.Entry<UUID, BlockPos> viewer : VIEWERS.entrySet()) {
            if (viewer.getValue().equals(computer.getBlockPos()) && level.getPlayerByUUID(viewer.getKey()) instanceof ServerPlayer player) {
                send(player, computer);
            }
        }
    }

    public static void sendGps(ServerPlayer player) {
        CompoundTag target = Gps.target(player);
        sendTo(player, new GpsTarget(target == null ? new CompoundTag() : target));
    }

    /** Sends {@code payload} to a player whose game can take it (not, say, a GameTest's stand-in). */
    private static void sendTo(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** What the client did in a computer's system. */
    public static void act(ServerPlayer player, Action action) {
        BlockPos pos = action.pos();
        if (action.kind().equals("close")) {
            VIEWERS.remove(player.getUUID());
            return;
        }
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > REACH * REACH
                || !(player.level().getBlockEntity(pos) instanceof ComputerBlockEntity computer)) {
            VIEWERS.remove(player.getUUID());
            return;
        }
        VIEWERS.put(player.getUUID(), pos);
        if (!computer.isOn()) {
            send(player, computer);
            return;
        }
        CompoundTag args = action.args();
        boolean saf = computer.system() == ComputerSystem.SAF;
        switch (action.kind()) {
            case "off" -> computer.turnOff();
            case "met" -> computer.meet();
            case "rename" -> computer.rename(args.getString("Name"));
            case "wallpaper" -> computer.setWallpaper(args.getInt("Index"));
            case "note_save" -> {
                if (!computer.saveNote(args.getInt("Index"), args.getString("Title"), args.getString("Text"))) {
                    player.displayClientMessage(Component.translatable("computer.otherside.notes.full"), true);
                }
            }
            case "note_delete" -> computer.deleteNote(args.getInt("Index"));
            case "chat", "chat_coords" -> {
                if (canChat(computer)) {
                    chat(player, computer, action.kind().equals("chat_coords") ? "" : args.getString("Text"), action.kind().equals("chat_coords"));
                    return;
                }
            }
            case "point_add" -> {
                if (saf && !computer.addPoint(args.getString("Name"), args.getInt("X"), args.getInt("Y"), args.getInt("Z"))) {
                    player.displayClientMessage(Component.translatable("computer.otherside.gps.full"), true);
                }
            }
            case "point_delete" -> computer.deletePoint(args.getInt("Index"));
            case "follow" -> {
                if (saf) {
                    follow(player, computer, args.getInt("Index"));
                }
            }
            case "unfollow" -> Gps.clear(player);
            default -> {
            }
        }
        send(player, computer);
    }

    private static void follow(ServerPlayer player, ComputerBlockEntity computer, int index) {
        computer.findDevices();
        if (index < 0 || index >= computer.points().size()) {
            return;
        }
        ComputerBlockEntity.Point point = computer.points().get(index);
        if (computer.tracker() == null) {
            player.displayClientMessage(Component.translatable("computer.otherside.gps.no_tracker"), true);
        } else if (!computer.reaches(point.x(), point.z())) {
            player.displayClientMessage(Component.translatable("computer.otherside.gps.too_far", computer.gpsRange()), true);
        } else {
            Gps.set(player, point.name(), point.x(), point.y(), point.z(), computer.tracker(), computer.gpsRange());
            player.level().playSound(null, computer.getBlockPos(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.4F, 1.4F);
        }
    }

    /** Whether {@code computer} is on the Wi-Fi: Saf's system and a router. */
    public static boolean canChat(ComputerBlockEntity computer) {
        return computer.system() == ComputerSystem.SAF && computer.hasRouter();
    }

    /** A message on the Wi-Fi from {@code computer} (or {@code player}'s coordinates); everyone looking at a computer on it gets it. */
    public static void chat(ServerPlayer player, ComputerBlockEntity computer, String text, boolean coords) {
        String clean = text.strip();
        if (!coords && clean.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        WifiNetwork wifi = WifiNetwork.get(level);
        wifi.seen(level, computer);
        int[] at = coords ? new int[]{player.getBlockX(), player.getBlockY(), player.getBlockZ()} : null;
        wifi.post(new WifiNetwork.Message(computer.name(), player.getGameProfile().getName(), clean, at, level.dimension().location().toString()));
        for (ServerPlayer other : level.getServer().getPlayerList().getPlayers()) {
            BlockPos viewing = VIEWERS.get(other.getUUID());
            if (viewing != null && other.level().getBlockEntity(viewing) instanceof ComputerBlockEntity there && there.isOn() && there.hasRouter()) {
                sendTo(other, new State(viewing, there.snapshot(other), false));
                other.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5F, 1.6F);
            }
        }
    }
}
