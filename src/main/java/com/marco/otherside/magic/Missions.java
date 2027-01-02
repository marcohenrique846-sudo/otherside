package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The missions of the magic screen's Missions tab: the mod's bosses, one after the other. The first not yet defeated
 * (in the player's {@link Bestiary}) is the mission now; the ones after it stay locked. The screen asks where the
 * current boss's structure is ({@link Locate}) and the server answers with its coordinates rounded to
 * {@link #ROUND} blocks ({@link Located}), near the player in the Overworld. The search ({@link #find}) works out where
 * the structure would generate without generating any chunk (unlike {@code /locate}), so the server does not stall.
 */
public final class Missions {

    /** One mission: the boss, the structure it waits in, an icon for its medal, and a hint of where to look. */
    public record Mission(ResourceLocation boss, ResourceKey<Structure> structure, Item icon, String key) {
        public String hintKey() {
            return "mission.otherside." + this.key + ".hint";
        }

        public String placeKey() {
            return "mission.otherside." + this.key + ".place";
        }
    }

    public static final List<Mission> ALL = List.of(
            mission("dune_guardian", "desert_sanctuary", Items.SANDSTONE),
            mission("agent_b75", "agent_camp", Items.IRON_BLOCK),
            mission("ancient_blade", "ancestral_sword", Items.IRON_SWORD),
            mission("stone_sentinel", "sentinel_temple", Items.SHIELD),
            mission("bone_nightmare", "nightmare_pit", Items.SKELETON_SKULL),
            mission("flesh_amalgam", "flesh_lab", Items.ROTTEN_FLESH));

    /** The coordinates are told to this many blocks. */
    public static final int ROUND = 50;
    /** How far the searches look, in chunks. */
    private static final int SEARCH_CHUNKS = 320;
    /** Ticks between two searches of a player. */
    private static final int COOLDOWN = 40;

    public static final int FOUND = 0;
    public static final int NOT_FOUND = 1;
    public static final int NOT_OVERWORLD = 2;
    public static final int LOCKED = 3;

    /** Client: the answers so far (mission -> the {@link Located} answer). */
    public static final Map<Integer, Located> client = new HashMap<>();

    private static final Map<UUID, Long> lastSearch = new java.util.concurrent.ConcurrentHashMap<>();

    private Missions() {
    }

    private static Mission mission(String boss, String structure, Item icon) {
        return new Mission(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, boss),
                ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, structure)), icon, boss);
    }

    /** The mission now: the first boss not defeated ({@link #ALL}'s size once all are). */
    public static int current(Map<ResourceLocation, Integer> bestiary) {
        for (int i = 0; i < ALL.size(); i++) {
            if (bestiary.getOrDefault(ALL.get(i).boss(), 0) <= 0) {
                return i;
            }
        }
        return ALL.size();
    }

    /** {@code value} rounded to {@link #ROUND} blocks. */
    public static int approx(int value) {
        return Math.round(value / (float) ROUND) * ROUND;
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToServer(Locate.TYPE, Locate.CODEC, (payload, context) -> {
                if (context.player() instanceof ServerPlayer player) {
                    locate(player, payload.mission(), answer -> player.connection.send(answer));
                }
            });
            registrar.playToClient(Located.TYPE, Located.CODEC, (payload, context) -> client.put(payload.mission(), payload));
        });
    }

    /**
     * The answer {@code player} gets at once for {@code mission}, without searching: {@link #LOCKED} (not reached
     * yet), {@link #NOT_OVERWORLD}, or the last answer if they just asked; null: it needs a search.
     */
    @javax.annotation.Nullable
    public static Located check(ServerPlayer player, int mission) {
        if (mission < 0 || mission >= ALL.size() || mission > current(Bestiary.of(player).met)) {
            return new Located(mission, LOCKED, 0, 0);
        }
        if (player.level().dimension() != Level.OVERWORLD) {
            return new Located(mission, NOT_OVERWORLD, 0, 0);
        }
        long now = player.level().getGameTime();
        Long last = lastSearch.get(player.getUUID());
        Located known = cached.get(player.getUUID());
        if (last != null && now - last < COOLDOWN && now >= last && known != null && known.mission() == mission) {
            return known;
        }
        return null;
    }

    /**
     * Where the structure of {@code mission} is, for {@code player} (locked missions are not told): answered at once
     * when {@link #check} can, else searched on a worker thread (as world generation works these out) and answered on
     * the server thread when found. A player has one search going at a time.
     */
    public static void locate(ServerPlayer player, int mission, java.util.function.Consumer<Located> reply) {
        Located now = check(player, mission);
        if (now != null) {
            reply.accept(now);
            return;
        }
        UUID id = player.getUUID();
        if (!searching.add(id)) {
            return;
        }
        lastSearch.put(id, player.level().getGameTime());
        ServerLevel level = player.serverLevel();
        BlockPos from = player.blockPosition();
        ResourceKey<Structure> structure = ALL.get(mission).structure();
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            long started = System.nanoTime();
            BlockPos at = find(level, structure, from);
            OtherSide.LOGGER.debug("[missions] {} searched in {} ms: {}", structure.location(), (System.nanoTime() - started) / 1_000_000L, at);
            return at;
        }, net.minecraft.Util.backgroundExecutor()).whenCompleteAsync((at, error) -> {
            searching.remove(id);
            if (error != null) {
                OtherSide.LOGGER.warn("[missions] search for {} failed", structure.location(), error);
            }
            Located answer = at == null ? new Located(mission, NOT_FOUND, 0, 0) : new Located(mission, FOUND, approx(at.getX()), approx(at.getZ()));
            cached.put(id, answer);
            reply.accept(answer);
        }, level.getServer());
    }

    private static final Map<UUID, Located> cached = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<UUID> searching = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * The nearest {@code structure} to {@code from} (null: none within {@link #SEARCH_CHUNKS}): its placement's
     * candidate chunks, ring by ring outward, each kept if the biome there suits it and the structure would really
     * start there (worked out, nothing generated).
     */
    @javax.annotation.Nullable
    public static BlockPos find(ServerLevel level, ResourceKey<Structure> key, BlockPos from) {
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key);
        if (holder.isEmpty()) {
            return null;
        }
        Structure structure = holder.get().value();
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        var state = chunks.getGeneratorState();
        long seed = state.getLevelSeed();
        int cx = net.minecraft.core.SectionPos.blockToSectionCoord(from.getX());
        int cz = net.minecraft.core.SectionPos.blockToSectionCoord(from.getZ());
        BlockPos best = null;
        for (var placement : state.getPlacementsForStructure(holder.get())) {
            if (!(placement instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread)) {
                continue;
            }
            int spacing = spread.spacing();
            for (int ring = 0; ring <= SEARCH_CHUNKS / spacing + 1 && best == null; ring++) {
                for (int rx = -ring; rx <= ring; rx++) {
                    for (int rz = -ring; rz <= ring; rz++) {
                        if (Math.max(Math.abs(rx), Math.abs(rz)) != ring) {
                            continue;
                        }
                        var chunk = spread.getPotentialStructureChunk(seed, cx + spacing * rx, cz + spacing * rz);
                        if (!spread.isStructureChunk(state, chunk.x, chunk.z) || !biomeSuits(level, structure, chunk)) {
                            continue;
                        }
                        var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), chunks.randomState(),
                                level.getStructureManager(), seed, chunk, level, structure.biomes()::contains);
                        if (structure.findValidGenerationPoint(context).isPresent()) {
                            BlockPos at = spread.getLocatePos(chunk);
                            if (best == null || at.distSqr(from) < best.distSqr(from)) {
                                best = at;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /** A quick first look: the biome at the middle of {@code chunk}, on the ground, is one the structure grows in. */
    private static boolean biomeSuits(ServerLevel level, Structure structure, net.minecraft.world.level.ChunkPos chunk) {
        var chunks = level.getChunkSource();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        int y = chunks.getGenerator().getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, level, chunks.randomState());
        var biome = chunks.getGenerator().getBiomeSource().getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x), net.minecraft.core.QuartPos.fromBlock(y),
                net.minecraft.core.QuartPos.fromBlock(z), chunks.randomState().sampler());
        return structure.biomes().contains(biome);
    }

    /** Client to server: where is the structure of mission {@code mission}? */
    public record Locate(int mission) implements CustomPacketPayload {
        public static final Type<Locate> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mission_locate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Locate> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Locate::mission, Locate::new);

        @Override
        public Type<Locate> type() {
            return TYPE;
        }
    }

    /** Server to client: the answer ({@link #FOUND} with the rounded x and z, or why not). */
    public record Located(int mission, int state, int x, int z) implements CustomPacketPayload {
        public static final Type<Located> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mission_located"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Located> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Located::mission, ByteBufCodecs.VAR_INT, Located::state,
                ByteBufCodecs.VAR_INT, Located::x, ByteBufCodecs.VAR_INT, Located::z, Located::new);

        @Override
        public Type<Located> type() {
            return TYPE;
        }
    }
}
