package com.marco.otherside.eden.garden;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.CrimsonEden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 1.107.0: tells a player's client that it has come to the Secret Garden, which then shows its title; again only after a while away. */
public final class GardenVisit {

    public static final ResourceKey<Structure> STRUCTURE = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "secret_garden"));
    /** Ticks away from it after which one arrives anew. */
    private static final int AWAY = 1200;

    public record Arrived() implements CustomPacketPayload {
        public static final Type<Arrived> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "secret_garden"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Arrived> CODEC = StreamCodec.unit(new Arrived());

        @Override
        public Type<Arrived> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static Runnable client = () -> {
    };
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private GardenVisit() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional().playToClient(Arrived.TYPE, Arrived.CODEC, (p, c) -> client.run()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> LAST.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 3 && player.connection != null && player.level().dimension() == CrimsonEden.LEVEL) {
                if (arrives(player) && player.connection.hasChannel(Arrived.TYPE)) {
                    PacketDistributor.sendToPlayer(player, new Arrived());
                }
            }
        });
    }

    /** Whether {@code player} has just come to the garden (and it is remembered that they are there). */
    public static boolean arrives(ServerPlayer player) {
        if (!inside(player)) {
            return false;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST.put(player.getUUID(), now);
        return last == null || now - last > AWAY || now < last;
    }

    private static boolean inside(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        if (pos.getY() < SecretGardenPlan.BASE + SecretGardenPlan.LOW - 2) {
            return false;
        }
        var structures = player.serverLevel().structureManager();
        Structure garden = player.serverLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).get(STRUCTURE);
        if (garden == null) {
            return false;
        }
        StructureStart start = structures.getStructureAt(pos, garden);
        if (!start.isValid()) {
            return false;
        }
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof SecretGardenPiece it && over(it.local(pos))) {
                return true;
            }
        }
        return false;
    }

    /** Over the island or right beside it, not only over the sea its box holds as well. */
    public static boolean over(BlockPos local) {
        return Math.pow(local.getX() / 80.0D, 2) + Math.pow(local.getZ() / 58.0D, 2) < 1.0D;
    }
}
