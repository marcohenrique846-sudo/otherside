package com.marco.otherside.deeds;

import com.marco.otherside.OtherSide;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.whale.HumpbackWhaleEntity;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.105.0: the mod's achievements. They are advancements of the game's own kind ({@code data/otherside/advancement}, written by
 * {@code tools/deeds_1105_assets.py}), so its own screen and its toasts show them too; the Adventure Book has a chapter of them, for which the
 * server tells each player all of them and how far they are with each (the game itself tells a client only of those next to what is done).
 */
public final class Deeds {

    /** In the order the book has them in. */
    public static final List<String> ORDER = List.of(
            "root", "first_spell", "grimoire", "more_than_human", "clockwork",
            "dune_guardian", "agent_b75", "ancient_blade", "stone_sentinel", "bone_nightmare", "five_lords", "silhouette", "saf",
            "spirit_world", "hollow_hunter", "soul_bench", "vesperite", "vesperite_sword", "roused_wings",
            "void_castle", "star_atlas", "fountain_island", "colossus", "sky_palace", "little_angel", "radiant_atlas",
            "frozen_spires", "dragon_tamed", "dragon_rider", "flesh_brute", "flesh_bunker", "flesh_amalgam", "whale_rider", "poison_berries", "tropical_breakfast",
            "crimson_eden", "rift_compass", "hollow_earth", "rose_crystal", "ember_fen", "hot_bath", "crocodile", "crimson_crocodile", "rose_ocean", "secret_garden");

    private Deeds() {
    }

    /** One of them, as the book needs it: {@code done} of {@code total} steps; {@code when}: where it stands in time among the done ones is not kept. */
    public record Deed(String id, ItemStack icon, Component title, Component text, byte frame, int done, int total) {

        static final StreamCodec<RegistryFriendlyByteBuf, Deed> CODEC = StreamCodec.of((buf, d) -> {
            buf.writeUtf(d.id);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, d.icon);
            ComponentSerialization.STREAM_CODEC.encode(buf, d.title);
            ComponentSerialization.STREAM_CODEC.encode(buf, d.text);
            buf.writeByte(d.frame);
            buf.writeVarInt(d.done);
            buf.writeVarInt(d.total);
        }, buf -> new Deed(buf.readUtf(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
                buf.readByte(), buf.readVarInt(), buf.readVarInt()));

        public boolean isDone() {
            return this.done >= this.total;
        }

        public boolean great() {
            return this.frame == AdvancementType.CHALLENGE.ordinal();
        }
    }

    public record Told(List<Deed> deeds) implements CustomPacketPayload {
        public static final Type<Told> TYPE = new Type<>(id("deeds"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Told> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.deeds.size());
            p.deeds.forEach(d -> Deed.CODEC.encode(buf, d));
        }, buf -> {
            int n = buf.readVarInt();
            List<Deed> all = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                all.add(Deed.CODEC.decode(buf));
            }
            return new Told(List.copyOf(all));
        });

        @Override
        public Type<Told> type() {
            return TYPE;
        }
    }

    /** On the client: what the server last told. */
    public static volatile List<Deed> client = List.of();
    private static final Set<UUID> CHANGED = ConcurrentHashMap.newKeySet();

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional().playToClient(Told.TYPE, Told.CODEC, (p, c) -> client = p.deeds()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.getRelevantPlayers().forEach(p -> CHANGED.add(p.getUUID())));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> CHANGED.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((AdvancementEvent.AdvancementEarnEvent event) -> changed(event.getEntity().getUUID(), event.getAdvancement()));
        NeoForge.EVENT_BUS.addListener((AdvancementEvent.AdvancementProgressEvent event) -> changed(event.getEntity().getUUID(), event.getAdvancement()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.connection != null) {
                if (player.tickCount % 20 == 7) {
                    look(player);
                }
                if (player.tickCount % 100 == 11) {
                    remember(player);
                }
                if (player.tickCount % 5 == 0 && CHANGED.remove(player.getUUID()) && player.connection.hasChannel(Told.TYPE)) {
                    PacketDistributor.sendToPlayer(player, new Told(of(player)));
                }
            }
        });
    }

    private static void changed(UUID player, AdvancementHolder what) {
        if (what.id().getNamespace().equals(OtherSide.MODID)) {
            CHANGED.add(player);
        }
    }

    /** All of them, in the book's order, and how far {@code player} is. */
    public static List<Deed> of(ServerPlayer player) {
        List<Deed> all = new ArrayList<>();
        for (AdvancementHolder holder : all(player.server)) {
            DisplayInfo display = holder.value().display().orElseThrow();
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
            int total = holder.value().requirements().size();
            int done = progress.isDone() ? total : (int) holder.value().requirements().requirements().stream()
                    .filter(any -> any.stream().anyMatch(c -> progress.getCriterion(c) != null && progress.getCriterion(c).isDone())).count();
            all.add(new Deed(holder.id().getPath(), display.getIcon(), display.getTitle(), display.getDescription(), (byte) display.getType().ordinal(), done, total));
        }
        return all;
    }

    /** The advancements of the mod that are shown (not those that only teach recipes). */
    public static List<AdvancementHolder> all(MinecraftServer server) {
        return server.getAdvancements().getAllAdvancements().stream()
                .filter(a -> a.id().getNamespace().equals(OtherSide.MODID) && a.value().display().isPresent())
                .sorted(Comparator.comparingInt((AdvancementHolder a) -> {
                    int at = ORDER.indexOf(a.id().getPath());
                    return at < 0 ? ORDER.size() : at;
                }).thenComparing(a -> a.id().getPath())).toList();
    }

    /** What the bestiary already knows: what was found and defeated before there were any deeds, and a boss that somebody else struck down beside one. */
    public static void remember(ServerPlayer player) {
        var known = Bestiary.of(player);
        for (AdvancementHolder holder : all(player.server)) {
            if (player.getAdvancements().getOrStartProgress(holder).isDone()) {
                continue;
            }
            for (String c : holder.value().criteria().keySet()) {
                if (c.startsWith("has_") ? known.found(id(c.substring(4))) : known.kills(id(c)) > 0) {
                    player.getAdvancements().award(holder, c);
                }
            }
        }
    }

    /** What the game has no trigger of its own for. */
    private static void look(ServerPlayer player) {
        if (Magic.of(player).isUnlocked()) {
            grant(player, "first_spell");
        }
        var body = Cyber.of(player);
        for (Implant implant : Implant.values()) {
            if (body.has(implant)) {
                grant(player, "more_than_human");
                break;
            }
        }
        // (on the back of a whale one stands firm with nothing but water under it)
        if (player.onGround() && !player.isInWater() && player.level().getFluidState(player.blockPosition().below(3)).is(FluidTags.WATER)
                && !player.level().getEntitiesOfClass(HumpbackWhaleEntity.class, player.getBoundingBox().inflate(9.0D, 5.0D, 9.0D)).isEmpty()
                && player.level().noCollision(null, player.getBoundingBox().move(0.0D, -0.3D, 0.0D))) {
            grant(player, "whale_rider");
        }
    }

    /** Gives {@code player} the whole of one of them; nothing if it is done already or there is no such. */
    public static boolean grant(ServerPlayer player, String name) {
        AdvancementHolder holder = player.server.getAdvancements().get(id(name));
        if (holder == null) {
            return false;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) {
            return false;
        }
        Set<String> left = new HashSet<>();
        progress.getRemainingCriteria().forEach(left::add);
        left.forEach(c -> player.getAdvancements().award(holder, c));
        return true;
    }
}
