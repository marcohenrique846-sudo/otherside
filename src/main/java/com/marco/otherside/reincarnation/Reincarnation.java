package com.marco.otherside.reincarnation;

import com.marco.otherside.OtherSide;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.race.Race;
import com.marco.otherside.race.Races;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The reincarnation (since 1.42.0). In each world a player earns reincarnation points ({@link #BOSS_POINTS} for each boss
 * defeated the first time, 1 for every {@link #KILLS_PER_POINT} monsters) and spends them sealing memories in their soul
 * ({@link Memory}: the race, the spells, the magic's growth, and up to {@link #MAX_ITEMS}
 * special items). Points are earned only in a world made in survival and without commands ({@link #fair}, 1.101.0). The soul's archive ({@link SoulArchive}) lives outside the worlds: in another world the player awakens
 * it once, from the Adventure Book's last chapter, and gets back all it holds (the archive is then empty).
 */
public final class Reincarnation {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<ReincarnationData>> DATA = ATTACHMENTS.register("reincarnation",
            () -> AttachmentType.serializable(ReincarnationData::new).copyOnDeath().build());

    public static final int BOSS_POINTS = 3;
    public static final int KILLS_PER_POINT = 50;
    public static final int MAX_ITEMS = 3;
    /** The few items that can be sealed. */
    public static final TagKey<Item> ITEMS = ItemTags.create(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "reincarnation_items"));

    public static Consumer<Sync> clientSync = p -> {
    };

    private Reincarnation() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    /**
     * Server to client: the points, the monsters towards the next point, whether the soul was awakened here, what the
     * archive holds (memories by bit, items), whether it was sealed in this world, and whether it can be awakened now.
     */
    public record Sync(int points, int kills, boolean awakened, int archive, List<ItemStack> items, boolean sealedHere, boolean canAwaken, boolean fair)
            implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("reincarnation_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.points);
            buf.writeVarInt(p.kills);
            buf.writeBoolean(p.awakened);
            buf.writeVarInt(p.archive);
            buf.writeVarInt(p.items.size());
            for (ItemStack stack : p.items) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
            }
            buf.writeBoolean(p.sealedHere);
            buf.writeBoolean(p.canAwaken);
            buf.writeBoolean(p.fair);
        }, buf -> {
            int points = buf.readVarInt();
            int kills = buf.readVarInt();
            boolean awakened = buf.readBoolean();
            int archive = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), MAX_ITEMS);
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                items.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
            }
            return new Sync(points, kills, awakened, archive, items, buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
        });

        public boolean holds(Memory memory) {
            return (this.archive & memory.bit()) != 0;
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Client to server: seal a memory ({@link #SEAL}), seal the item in an inventory slot ({@link #SEAL_ITEM}), or awaken. */
    public record Action(int action, int value) implements CustomPacketPayload {
        public static final int SEAL = 0;
        public static final int SEAL_ITEM = 1;
        public static final int AWAKEN = 2;
        public static final Type<Action> TYPE = new Type<>(id("reincarnation_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.action);
            buf.writeVarInt(p.value);
        }, buf -> new Action(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientSync.accept(p));
            registrar.playToServer(Action.TYPE, Action.CODEC, Reincarnation::handleAction);
        });
        NeoForge.EVENT_BUS.addListener(Reincarnation::onDeath);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> fair(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player && of(player).dirty) {
                syncNow(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
    }

    public static ReincarnationData of(Player player) {
        return player.getData(DATA);
    }

    // ---------------------------------------------------------------------
    // The world's own id (an archive cannot be awakened in the world it was sealed in)
    // ---------------------------------------------------------------------

    static final class WorldId extends SavedData {
        String id = UUID.randomUUID().toString();
        /** It was once in another mode than survival, or with commands: no points are earned in it any more. */
        boolean spoilt;

        static WorldId load(CompoundTag tag, HolderLookup.Provider provider) {
            WorldId world = new WorldId();
            if (!tag.getString("id").isEmpty()) {
                world.id = tag.getString("id");
            }
            world.spoilt = tag.getBoolean("spoilt");
            return world;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putString("id", this.id);
            tag.putBoolean("spoilt", this.spoilt);
            return tag;
        }
    }

    /** This world's id, made the first time it is asked for. */
    public static String worldId(MinecraftServer server) {
        return world(server).id;
    }

    private static WorldId world(MinecraftServer server) {
        WorldId world = server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(WorldId::new, WorldId::load, null), "otherside_world_id");
        world.setDirty();
        return world;
    }

    /** For the GameTests, whose world is a creative one: what {@link #fair} says there (null: the truth). */
    @javax.annotation.Nullable
    public static Boolean judged;

    /**
     * Whether points can be earned in this world (1.101.0): one made in survival (hardcore too) and without commands. Once its
     * commands are allowed (opened to the LAN with them) or its mode is another, it is no longer one, for good.
     */
    public static boolean fair(MinecraftServer server) {
        if (judged != null) {
            return judged;
        }
        WorldId world = world(server);
        if (!world.spoilt && (server.getWorldData().getGameType() != GameType.SURVIVAL || server.getWorldData().isAllowCommands()
                || server.getPlayerList().isAllowCommandsForAllPlayers())) {
            world.spoilt = true;
        }
        return !world.spoilt;
    }

    /** The only name the points' command answers to. */
    public static final String KEEPER = "MarcoH4";

    /** Whether {@code player} may use the points' command: Marco alone (on a server of others, as an operator). */
    public static boolean keeper(String name, boolean operator, boolean ownWorld) {
        return KEEPER.equals(name) && (operator || ownWorld);
    }

    // ---------------------------------------------------------------------
    // Earning points
    // ---------------------------------------------------------------------

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == event.getEntity()) {
            return;
        }
        if (!fair(player.server)) {
            return;
        }
        ResourceLocation kind = Bestiary.id(event.getEntity().getType());
        ReincarnationData data = of(player);
        if (Bestiary.isBoss(kind)) {
            if (data.bosses.add(kind.toString())) {
                data.addPoints(BOSS_POINTS);
                player.displayClientMessage(Component.translatable("reincarnation.otherside.boss_points", BOSS_POINTS).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
        } else if (event.getEntity() instanceof Enemy) {
            data.kills++;
            if (data.kills >= KILLS_PER_POINT) {
                data.kills = 0;
                data.addPoints(1);
                player.displayClientMessage(Component.translatable("reincarnation.otherside.kill_point").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            data.dirty = true;
        }
    }

    // ---------------------------------------------------------------------
    // Sealing and awakening
    // ---------------------------------------------------------------------

    private static void handleAction(Action action, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        switch (action.action) {
            case Action.SEAL -> seal(player, Memory.byIndex(action.value));
            case Action.SEAL_ITEM -> sealItem(player, action.value);
            case Action.AWAKEN -> awaken(player);
            default -> {
            }
        }
    }

    public static SoulArchive archive(ServerPlayer player) {
        return SoulArchive.load(player.getUUID(), player.registryAccess());
    }

    /** Whether the archive holds memories from another world, not awakened yet (they must be awakened before sealing). */
    private static boolean waiting(ServerPlayer player, SoulArchive archive) {
        return !archive.isEmpty() && !archive.sealedIn.equals(worldId(player.server));
    }

    /** What {@code memory} would carry now, or null if there is nothing to carry. */
    static CompoundTag snapshot(ServerPlayer player, Memory memory) {
        HolderLookup.Provider provider = player.registryAccess();
        switch (memory) {
            case RACE -> {
                if (Races.of(player).race() == Race.HUMAN) {
                    return null;
                }
                CompoundTag tag = new CompoundTag();
                tag.put("race", Races.of(player).serializeNBT(provider));
                tag.put("cyber", Cyber.of(player).serializeNBT(provider));
                return tag;
            }
            case SPELLS -> {
                int[] levels = Magic.of(player).serializeNBT(provider).getIntArray("Levels");
                boolean any = false;
                for (int level : levels) {
                    any |= level > 0;
                }
                if (!any) {
                    return null;
                }
                CompoundTag tag = new CompoundTag();
                tag.putIntArray("Levels", levels);
                return tag;
            }
            case MAGIC -> {
                CompoundTag magic = Magic.of(player).serializeNBT(provider);
                if (!magic.getBoolean("Unlocked")) {
                    return null;
                }
                CompoundTag tag = new CompoundTag();
                for (String key : new String[]{"MaxMana", "Xp", "Practice", "Growth"}) {
                    if (magic.contains(key)) {
                        tag.put(key, magic.get(key).copy());
                    }
                }
                return tag;
            }
            default -> {
                return null;
            }
        }
    }

    /** Seals {@code memory} in the soul for its price (sealed again, it replaces the old one). */
    public static boolean seal(ServerPlayer player, Memory memory) {
        if (memory == Memory.ITEM) {
            return false;
        }
        ReincarnationData data = of(player);
        SoulArchive archive = archive(player);
        if (waiting(player, archive)) {
            player.displayClientMessage(Component.translatable("reincarnation.otherside.awaken_first").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return false;
        }
        if (data.points < memory.cost) {
            return false;
        }
        CompoundTag snapshot = snapshot(player, memory);
        if (snapshot == null) {
            player.displayClientMessage(Component.translatable("reincarnation.otherside.nothing." + memory.key()).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        data.addPoints(-memory.cost);
        archive.memories.put(memory, snapshot);
        archive.sealedIn = worldId(player.server);
        archive.save(player.getUUID(), player.registryAccess());
        sealed(player);
        return true;
    }

    /** Seals the special item in inventory slot {@code slot} (it leaves the inventory). */
    public static boolean sealItem(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        ReincarnationData data = of(player);
        SoulArchive archive = archive(player);
        if (stack.isEmpty() || !stack.is(ITEMS) || data.points < Memory.ITEM.cost || waiting(player, archive)) {
            return false;
        }
        if (archive.items.size() >= MAX_ITEMS) {
            player.displayClientMessage(Component.translatable("reincarnation.otherside.items_full", MAX_ITEMS).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        data.addPoints(-Memory.ITEM.cost);
        archive.items.add(stack.split(1));
        archive.sealedIn = worldId(player.server);
        archive.save(player.getUUID(), player.registryAccess());
        sealed(player);
        return true;
    }

    private static void sealed(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.playSound(null, player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.8F);
        level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.02D);
        player.displayClientMessage(Component.translatable("reincarnation.otherside.sealed").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        of(player).dirty = true;
    }

    /** Whether the archive can be awakened now: it holds something from another world and nothing was awakened here. */
    public static boolean canAwaken(ServerPlayer player, SoulArchive archive) {
        return !of(player).awakened && waiting(player, archive);
    }

    /** Awakens the soul's archive here: every memory comes back, the items too; the archive is then empty. */
    public static boolean awaken(ServerPlayer player) {
        SoulArchive archive = archive(player);
        if (!canAwaken(player, archive)) {
            return false;
        }
        HolderLookup.Provider provider = player.registryAccess();
        archive.memories.forEach((memory, tag) -> restore(player, memory, tag, provider));
        for (ItemStack stack : archive.items) {
            ItemStack copy = stack.copy();
            if (!player.getInventory().add(copy)) {
                player.drop(copy, false);
            }
        }
        ReincarnationData data = of(player);
        data.awakened = true;
        data.dirty = true;
        new SoulArchive().save(player.getUUID(), provider);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
        level.playSound(null, player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
        level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.0D, player.getZ(), 60, 0.6D, 1.0D, 0.6D, 0.04D);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.5D, 1.0D, 0.5D, 0.06D);
        player.displayClientMessage(Component.translatable("reincarnation.otherside.awakened").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return true;
    }

    static void restore(ServerPlayer player, Memory memory, CompoundTag tag, HolderLookup.Provider provider) {
        switch (memory) {
            case RACE -> {
                Races.of(player).deserializeNBT(provider, tag.getCompound("race"));
                Cyber.of(player).deserializeNBT(provider, tag.getCompound("cyber"));
                Races.setRace(player, Races.of(player).race());
                Cyber.apply(player, Cyber.of(player));
                Cyber.syncNow(player);
            }
            case SPELLS, MAGIC -> {
                var magic = Magic.of(player);
                CompoundTag now = magic.serializeNBT(provider);
                now.merge(tag);
                now.putBoolean("Unlocked", true);
                magic.deserializeNBT(provider, now);
                Magic.sync(player);
            }
            default -> {
            }
        }
    }

    public static void syncNow(ServerPlayer player) {
        ReincarnationData data = of(player);
        data.dirty = false;
        if (player.connection == null || !player.connection.hasChannel(Sync.TYPE)) {
            return;
        }
        SoulArchive archive = archive(player);
        boolean here = !archive.isEmpty() && archive.sealedIn.equals(worldId(player.server));
        PacketDistributor.sendToPlayer(player, new Sync(data.points, data.kills, data.awakened, archive.mask(),
                List.copyOf(archive.items), here, canAwaken(player, archive), fair(player.server)));
    }
}
