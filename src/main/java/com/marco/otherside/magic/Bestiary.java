package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The bestiary shown in the magic screen's third tab: every kind of creature the player has met (seen within
 * {@link #SIGHT} blocks, in the line of sight, or fought) and how many of each they have defeated. Kept with the player
 * (through death) and sent to them when it changes. {@link #BOSSES} are listed apart, even before they are met.
 */
public final class Bestiary {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<Data>> DATA = ATTACHMENTS.register("bestiary",
            () -> AttachmentType.serializable(Data::new).copyOnDeath().build());
    /** How far (blocks) a creature in sight counts as met; looked for once a second. */
    public static final double SIGHT = 24.0D;
    /** The bosses: the mod's, then the vanilla ones. */
    public static final List<ResourceLocation> BOSSES = List.of(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "dune_guardian"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_b75"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancient_blade"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "stone_sentinel"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bone_nightmare"),
            ResourceLocation.withDefaultNamespace("ender_dragon"),
            ResourceLocation.withDefaultNamespace("wither"),
            ResourceLocation.withDefaultNamespace("warden"),
            ResourceLocation.withDefaultNamespace("elder_guardian"));

    /** Client: the local player's bestiary as last sent (kind -> defeated). */
    public static Map<ResourceLocation, Integer> client = new LinkedHashMap<>();

    private Bestiary() {
    }

    /** A player's bestiary: each kind met, with how many were defeated (0: only seen). */
    public static final class Data implements INBTSerializable<CompoundTag> {
        final Map<ResourceLocation, Integer> met = new LinkedHashMap<>();
        boolean dirty = true;

        public boolean has(ResourceLocation id) {
            return this.met.containsKey(id);
        }

        public int kills(ResourceLocation id) {
            return this.met.getOrDefault(id, 0);
        }

        /** Marks {@code id} met; returns whether it is new. */
        public boolean see(ResourceLocation id) {
            if (this.met.containsKey(id)) {
                return false;
            }
            this.met.put(id, 0);
            this.dirty = true;
            return true;
        }

        public void kill(ResourceLocation id) {
            this.met.merge(id, 1, Integer::sum);
            this.dirty = true;
        }

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            this.met.forEach((id, n) -> tag.putInt(id.toString(), n));
            return tag;
        }

        @Override
        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
            this.met.clear();
            for (String key : tag.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    this.met.put(id, tag.getInt(key));
                }
            }
            this.dirty = true;
        }
    }

    /** Server to the player: their bestiary (kinds and kills, in the same order). */
    public record Sync(List<ResourceLocation> kinds, List<Integer> kills) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bestiary"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Sync::kinds,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Sync::kills,
                Sync::new);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(Sync.TYPE, Sync.CODEC, (payload, context) -> {
            Map<ResourceLocation, Integer> map = new LinkedHashMap<>();
            for (int i = 0; i < payload.kinds().size(); i++) {
                map.put(payload.kinds().get(i), i < payload.kills().size() ? payload.kills().get(i) : 0);
            }
            client = map;
        }));
        NeoForge.EVENT_BUS.addListener(Bestiary::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Bestiary::onDeath);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> of(e.getEntity()).dirty = true);
    }

    public static Data of(Player player) {
        return player.getData(DATA);
    }

    public static ResourceLocation id(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type);
    }

    public static boolean isBoss(ResourceLocation id) {
        return BOSSES.contains(id);
    }

    /** Once a second: the creatures in sight are met; the player is told when anything changed. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Data data = of(player);
        if (player.tickCount % 20 == 0 && !player.isSpectator()) {
            for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(SIGHT),
                    m -> m.isAlive() && !data.has(id(m.getType())) && m.distanceToSqr(player) <= SIGHT * SIGHT)) {
                if (player.hasLineOfSight(mob)) {
                    data.see(id(mob.getType()));
                }
            }
        }
        if (data.dirty && player.connection != null && player.connection.hasChannel(Sync.TYPE)) {
            data.dirty = false;
            List<ResourceLocation> kinds = new ArrayList<>(data.met.keySet());
            List<Integer> kills = new ArrayList<>(data.met.values());
            player.connection.send(new Sync(kinds, kills));
        }
    }

    /** A creature a player killed counts in their bestiary. */
    private static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof Player || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        of(player).kill(id(dead.getType()));
    }

    /** For tests and the demo: the met kinds of {@code player}. */
    public static void forEach(Player player, Consumer<ResourceLocation> action) {
        of(player).met.keySet().forEach(action);
    }
}
