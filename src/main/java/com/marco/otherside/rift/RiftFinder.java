package com.marco.otherside.rift;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.CrimsonEden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 1.106.0: which Crimson Rift is nearest to a player. The places where the game may put one are looked at from the nearest outwards, a few
 * at a time (no land is made for it), and what was found at each is kept; the search starts over when its player has gone some way.
 */
public final class RiftFinder {

    public static final ResourceKey<Structure> RIFT = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "crimson_rift"));
    /** How far it looks (regions of the game's grid of rifts) and how far one walks before it looks again (blocks). */
    private static final int RINGS = 18;
    private static final int AGAIN = 96;
    /** How many nanoseconds of a look may be spent at the most. */
    private static final long SPENT = 2_500_000L;

    private static final class Search {
        ResourceKey<Level> level;
        BlockPos from;
        List<ChunkPos> places;
        int next;
        BlockPos found;
    }

    private record Place(ResourceKey<Level> level, long chunk) {
    }

    private static final Map<UUID, Search> SEARCHES = new HashMap<>();
    private static final Map<Place, Optional<BlockPos>> KNOWN = new HashMap<>();

    private RiftFinder() {
    }

    /** The world has changed (the server is stopping): nothing of it is kept. */
    public static void forget(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        SEARCHES.clear();
        KNOWN.clear();
    }

    /** Whether the search for {@code player} is still under way. */
    public static boolean looking(ServerPlayer player) {
        Search search = SEARCHES.get(player.getUUID());
        return search != null && search.places != null && search.next < search.places.size() && search.found == null;
    }

    /** The heart of the nearest rift as far as it has looked (each call looks a little further), or null. */
    @Nullable
    public static BlockPos nearest(ServerLevel level, ServerPlayer player) {
        BlockPos at = player.blockPosition();
        if (level.dimension().equals(CrimsonEden.LEVEL)) {
            return RiftPairs.get(level.getServer()).all().stream().map(RiftPairs.Pair::there).min(Comparator.comparingDouble(p -> flat(p, at))).orElse(null);
        }
        Search search = SEARCHES.get(player.getUUID());
        if (search == null || !level.dimension().equals(search.level) || flat(search.from, at) > (double) AGAIN * AGAIN) {
            BlockPos had = search != null && level.dimension().equals(search.level) ? search.found : null;
            search = new Search();
            search.level = level.dimension();
            search.from = at;
            search.places = places(level, at);
            search.found = null;
            SEARCHES.put(player.getUUID(), search);
            if (had != null) {
                search.found = had; // (until a nearer one turns up)
            }
        }
        long until = System.nanoTime() + SPENT;
        Structure rift = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RIFT);
        while (rift != null && search.next < search.places.size() && System.nanoTime() < until) {
            ChunkPos chunk = search.places.get(search.next);
            double least = Math.max(0.0D, Math.sqrt(flat(chunk.getMiddleBlockPosition(0), search.from)) - 48.0D);
            if (search.found != null && least * least > flat(search.found, search.from)) {
                search.next = search.places.size(); // nothing further out can be nearer
                break;
            }
            search.next++;
            Optional<BlockPos> there = look(level, rift, chunk);
            if (there.isPresent() && (search.found == null || flat(there.get(), search.from) < flat(search.found, search.from))) {
                search.found = there.get();
            }
        }
        return search.found;
    }

    private static double flat(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    /** The chunks round {@code at} where the game would try for a rift, the nearest first. */
    private static List<ChunkPos> places(ServerLevel level, BlockPos at) {
        List<ChunkPos> out = new ArrayList<>();
        var state = level.getChunkSource().getGeneratorState();
        for (var set : state.possibleStructureSets()) {
            if (set.value().structures().stream().noneMatch(e -> e.structure().is(RIFT)) || !(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) {
                continue;
            }
            int s = spread.spacing();
            int cx = Math.floorDiv(at.getX() >> 4, s), cz = Math.floorDiv(at.getZ() >> 4, s);
            for (int i = -RINGS; i <= RINGS; i++) {
                for (int k = -RINGS; k <= RINGS; k++) {
                    ChunkPos chunk = spread.getPotentialStructureChunk(state.getLevelSeed(), (cx + i) * s, (cz + k) * s);
                    if (((StructurePlacement) spread).applyAdditionalChunkRestrictions(chunk.x, chunk.z, state.getLevelSeed())) {
                        out.add(chunk);
                    }
                }
            }
        }
        out.sort(Comparator.comparingDouble(c -> flat(c.getMiddleBlockPosition(0), at)));
        return out;
    }

    @Nullable
    private static StructurePlacement placement(ServerLevel level) {
        for (var set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (set.value().structures().stream().anyMatch(e -> e.structure().is(RIFT))) {
                return set.value().placement();
            }
        }
        return null;
    }

    private static Optional<BlockPos> look(ServerLevel level, Structure rift, ChunkPos chunk) {
        return KNOWN.computeIfAbsent(new Place(level.dimension(), chunk.toLong()), k -> {
            var source = level.getChunkSource();
            var biomes = source.getGenerator().getBiomeSource();
            var sampler = source.randomState().sampler();
            // (the woods are a small part of the land: most places are done with at a glance)
            boolean woods = false;
            for (int i = 0; i < 5 && !woods; i++) {
                int x = chunk.getMiddleBlockX() + (i == 1 ? 28 : i == 2 ? -28 : 0), z = chunk.getMiddleBlockZ() + (i == 3 ? 28 : i == 4 ? -28 : 0);
                woods = rift.biomes().contains(biomes.getNoiseBiome(x >> 2, 20, z >> 2, sampler));
            }
            if (!woods) {
                return Optional.empty();
            }
            // land made before there were rifts has none, whatever the rules say of it: the game knows
            var manager = level.structureManager();
            var placement = placement(level);
            if (placement == null || manager.checkStructurePresence(chunk, rift, placement, false) == net.minecraft.world.level.levelgen.structure.StructureCheckResult.START_NOT_PRESENT) {
                return Optional.empty();
            }
            var start = manager.getStartForStructure(net.minecraft.core.SectionPos.bottomOf(level.getChunk(chunk.x, chunk.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS)), rift,
                    level.getChunk(chunk.x, chunk.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) {
                return Optional.empty();
            }
            return rift.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), biomes, source.randomState(), level.getStructureManager(),
                    level.getSeed(), chunk, level, rift.biomes()::contains)).map(Structure.GenerationStub::position);
        });
    }
}
