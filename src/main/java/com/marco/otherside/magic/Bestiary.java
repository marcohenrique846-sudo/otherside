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
 * The bestiary shown in the magic screen's Bestiary tab: every kind of creature the player has met (seen within
 * {@link #SIGHT} blocks, in the line of sight, or fought) and how many of each they have defeated, and every item of
 * the mod they have carried. Kept with the player (through death) and sent to them when it changes. {@link #BOSSES} are
 * listed apart, even before they are met; a boss counts as defeated for every player near it when it dies
 * ({@link #BOSS_CREDIT}). A creature's page is only shown in full once one has been defeated ({@link #detailed}). It also remembers when the player last watched each boss intro cutscene (it plays again only
 * {@link #CUTSCENE_COOLDOWN} ticks later).
 */
public final class Bestiary {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<Data>> DATA = ATTACHMENTS.register("bestiary",
            () -> AttachmentType.serializable(Data::new).copyOnDeath().build());
    /** How far (blocks) a creature in sight counts as met; looked for once a second. */
    public static final double SIGHT = 24.0D;
    /** How long (game ticks: 20 minutes) after a boss cutscene was watched before it plays again. */
    public static final long CUTSCENE_COOLDOWN = 20L * 60L * 20L;
    /** A boss dying counts for every player this close to it (blocks). */
    public static final double BOSS_CREDIT = 64.0D;
    /** The bosses: the mod's, then the vanilla ones. */
    public static final List<ResourceLocation> BOSSES = List.of(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "dune_guardian"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_b75"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancient_blade"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "stone_sentinel"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bone_nightmare"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "flesh_amalgam"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "little_angel"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "silhouette"),
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "island_colossus"),
            ResourceLocation.withDefaultNamespace("ender_dragon"),
            ResourceLocation.withDefaultNamespace("wither"),
            ResourceLocation.withDefaultNamespace("warden"),
            ResourceLocation.withDefaultNamespace("elder_guardian"));

    /** The ones that cannot be fought (1.78.0: the colossus): their page is open in full once met. */
    private static final java.util.Set<ResourceLocation> UNBEATABLE = java.util.Set.of(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "island_colossus"));
    /** Client: the local player's bestiary as last sent (kind -> defeated). */
    public static Map<ResourceLocation, Integer> client = new LinkedHashMap<>();
    /** Client: the mod's items the local player has found, and the boss cutscenes they have watched. */
    public static java.util.Set<ResourceLocation> clientItems = new java.util.LinkedHashSet<>();
    public static Map<String, Long> clientCutscenes = new java.util.HashMap<>();

    private Bestiary() {
    }

    /** A player's bestiary: each kind met, with how many were defeated (0: only seen). */
    public static final class Data implements INBTSerializable<CompoundTag> {
        final Map<ResourceLocation, Integer> met = new LinkedHashMap<>();
        final java.util.Set<ResourceLocation> items = new java.util.LinkedHashSet<>();
        /** Each boss cutscene watched, and the game time it was watched at. */
        final Map<String, Long> cutscenes = new java.util.HashMap<>();
        boolean dirty = true;

        public boolean found(ResourceLocation item) {
            return this.items.contains(item);
        }

        /** Marks the mod's item {@code item} found; returns whether it is new. */
        public boolean find(ResourceLocation item) {
            if (this.items.add(item)) {
                this.dirty = true;
                return true;
            }
            return false;
        }

        /** Whether the boss cutscene {@code cutscene} was watched less than {@link #CUTSCENE_COOLDOWN} before {@code now}. */
        public boolean watched(String cutscene, long now) {
            return recent(this.cutscenes.get(cutscene), now);
        }

        /** The boss cutscene {@code cutscene} has been watched at the game time {@code now}: not again for a while. */
        public void watch(String cutscene, long now) {
            this.cutscenes.put(cutscene, now);
            this.dirty = true;
        }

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
            // under keys that are not ids, so older saves read the same
            net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
            this.items.forEach(id -> items.add(net.minecraft.nbt.StringTag.valueOf(id.toString())));
            tag.put("#items", items);
            CompoundTag cutscenes = new CompoundTag();
            this.cutscenes.forEach(cutscenes::putLong);
            tag.put("#cutscene_times", cutscenes);
            return tag;
        }

        @Override
        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
            this.met.clear();
            this.items.clear();
            this.cutscenes.clear();
            for (String key : tag.getAllKeys()) {
                ResourceLocation id = key.startsWith("#") ? null : ResourceLocation.tryParse(key);
                if (id != null) {
                    this.met.put(id, tag.getInt(key));
                }
            }
            net.minecraft.nbt.ListTag items = tag.getList("#items", net.minecraft.nbt.Tag.TAG_STRING);
            for (int i = 0; i < items.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(items.getString(i));
                if (id != null) {
                    this.items.add(id);
                }
            }
            CompoundTag cutscenes = tag.getCompound("#cutscene_times");
            for (String id : cutscenes.getAllKeys()) {
                this.cutscenes.put(id, cutscenes.getLong(id));
            }
            this.dirty = true;
        }
    }

    /** Whether a cutscene watched at {@code at} (null: never) is still waiting at {@code now}. */
    public static boolean recent(Long at, long now) {
        return at != null && now >= at && now - at < CUTSCENE_COOLDOWN;
    }

    /**
     * Server to the player: their bestiary (kinds and kills, in the same order), the items found, the cutscenes watched
     * and when (in the same order).
     */
    public record Sync(List<ResourceLocation> kinds, List<Integer> kills, List<ResourceLocation> items, List<String> cutscenes,
                       List<Long> cutsceneTimes)
            implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bestiary"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Sync::kinds,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Sync::kills,
                ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Sync::items,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Sync::cutscenes,
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Sync::cutsceneTimes,
                Sync::new);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (payload, context) -> {
                Map<ResourceLocation, Integer> map = new LinkedHashMap<>();
                for (int i = 0; i < payload.kinds().size(); i++) {
                    map.put(payload.kinds().get(i), i < payload.kills().size() ? payload.kills().get(i) : 0);
                }
                client = map;
                clientItems = new java.util.LinkedHashSet<>(payload.items());
                Map<String, Long> watched = new java.util.HashMap<>();
                for (int i = 0; i < payload.cutscenes().size() && i < payload.cutsceneTimes().size(); i++) {
                    watched.put(payload.cutscenes().get(i), payload.cutsceneTimes().get(i));
                }
                clientCutscenes = watched;
            });
            registrar.playToServer(Watched.TYPE, Watched.CODEC, (payload, context) -> {
                if (context.player() instanceof ServerPlayer player && payload.cutscene().length() <= 64) {
                    of(player).watch(payload.cutscene(), player.level().getGameTime());
                }
            });
        });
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

    /** Items only the creative menu gives (spawn eggs, structure blocks, the Creative Chip...): left out of the bestiary. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> CREATIVE_ONLY =
            net.minecraft.tags.ItemTags.create(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "creative_only"));

    /** Whether the bestiary's Items page shows {@code item}: a mod item that can be had in survival (since 1.42.0). */
    public static boolean survivalItem(net.minecraft.world.item.Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(OtherSide.MODID)
                && !(item instanceof net.minecraft.world.item.SpawnEggItem)
                && !item.builtInRegistryHolder().is(CREATIVE_ONLY)
                && item != OtherSide.SECTION_MARKER.get();
    }

    /**
     * Whether the bestiary page of the creature {@code id} is open in full (its numbers, what it is about, its updates):
     * only once one has been defeated; met but not defeated, the page shows just its picture, its name and what kind of
     * creature it is. {@code kills}: the kinds met and how many of each were defeated.
     */
    public static boolean detailed(Map<ResourceLocation, Integer> kills, ResourceLocation id) {
        return kills.getOrDefault(id, 0) > 0 || unbeatable(id) && kills.containsKey(id);
    }

    /** Whether the creature {@code id} cannot be fought at all. */
    public static boolean unbeatable(ResourceLocation id) {
        return UNBEATABLE.contains(id);
    }

    /** Once a second: the creatures in sight are met; the player is told when anything changed. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Data data = of(player);
        if (player.tickCount % 20 == 10) {
            // the mod's items carried count as found
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (!stack.isEmpty()) {
                    ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (survivalItem(stack.getItem())) {
                        data.find(item);
                    }
                }
            }
        }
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
            List<String> cutscenes = new ArrayList<>(data.cutscenes.keySet());
            List<Long> times = cutscenes.stream().map(data.cutscenes::get).toList();
            player.connection.send(new Sync(kinds, kills, new ArrayList<>(data.items), cutscenes, times));
        }
    }

    /** A creature a player killed counts in their bestiary; a boss counts for every player near it. */
    private static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof Player || dead.level().isClientSide) {
            return;
        }
        ResourceLocation id = id(dead.getType());
        if (isBoss(id)) {
            for (Player near : dead.level().players()) {
                if (near instanceof ServerPlayer player && !player.isSpectator() && player.distanceToSqr(dead) <= BOSS_CREDIT * BOSS_CREDIT) {
                    of(player).kill(id);
                }
            }
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            of(player).kill(id);
        }
    }

    /** Whether a boss waking now should hold its attacks for the intro cutscene: someone near has not watched it lately. */
    public static boolean introFor(LivingEntity boss, String cutscene) {
        List<Player> near = new ArrayList<>();
        for (Player player : boss.level().players()) {
            if (!player.isSpectator() && player.distanceToSqr(boss) <= 40.0D * 40.0D) {
                near.add(player);
            }
        }
        return introFor(near, cutscene);
    }

    /** Whether any of {@code near} has not watched {@code cutscene} lately (nobody near, as in a test: hold as before). */
    public static boolean introFor(List<? extends Player> near, String cutscene) {
        return near.isEmpty() || near.stream().anyMatch(player -> !of(player).watched(cutscene, player.level().getGameTime()));
    }

    /** Client to server: the player watched the boss cutscene {@code cutscene} (it waits a while to play for them again). */
    public record Watched(String cutscene) implements CustomPacketPayload {
        public static final Type<Watched> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "cutscene_watched"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Watched> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Watched::cutscene, Watched::new);

        @Override
        public Type<Watched> type() {
            return TYPE;
        }
    }

    /** For tests and the demo: the met kinds of {@code player}. */
    public static void forEach(Player player, Consumer<ResourceLocation> action) {
        of(player).met.keySet().forEach(action);
    }
}
