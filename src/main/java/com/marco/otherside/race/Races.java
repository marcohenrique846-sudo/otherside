package com.marco.otherside.race;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** The races: human, as everyone starts, or cyber-human. The race stays through death; the client is told of it. */
public final class Races {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<RaceData>> DATA = ATTACHMENTS.register("race",
            () -> AttachmentType.serializable(RaceData::new).copyOnDeath().build());

    public static Consumer<Sync> clientSync = p -> {
    };

    private Races() {
    }

    /** Server to client: the player's race. */
    public record Sync(int race) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "race_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, buf) -> buf.writeVarInt(p.race),
                buf -> new Sync(buf.readVarInt()));

        public Race raceType() {
            return Race.byIndex(this.race);
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("2").playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientSync.accept(p)));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player && of(player).dirty) {
                syncNow(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> of(e.getEntity()).dirty = true);
    }

    public static RaceData of(Player player) {
        return player.getData(DATA);
    }

    public static void setRace(ServerPlayer player, Race race) {
        of(player).setRace(race);
        syncNow(player);
    }

    public static void syncNow(ServerPlayer player) {
        RaceData data = of(player);
        data.dirty = false;
        if (player.connection != null && player.connection.hasChannel(Sync.TYPE)) {
            PacketDistributor.sendToPlayer(player, new Sync(data.race.ordinal()));
        }
    }
}
