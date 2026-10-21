package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -ParenaProbe}): in the "ArenaProbe" world (a copy of "New World"
 * without its chunks, so everything generates fresh), locates the Ancient Blade's arenas around spawn the way
 * {@code /locate} does, generates their chunks and logs how the ground meets each one: floor columns with nothing under
 * them and the ground's height round the edge, relative to the floor. Then screenshots the first few
 * ({@code run/screenshots/arena_probe_N.png}) and quits.
 */
public final class ArenaProbe {

    private static final ResourceKey<Structure> ARENA = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancestral_sword"));
    private static final int SEARCH_GRID = 2;       // (2 * 2 + 1)^2 = 25 search points
    private static final int SEARCH_STEP = 900;     // blocks between search points
    private static final int MEASURED = 8;
    private static final int VISITS = 5;
    private static final int VISIT_TICKS = 200;
    /** The arena's middle, from its corner, and the radius of its floor. */
    private static final int CENTER = 31;
    private static final double RADIUS = 30.0D;

    private record Report(BlockPos center, int floorY, String biome, int columns, int gapsUnder, int edgeLow, int edgeHigh,
                          int outerLow, int outerHigh) {
    }

    private static int ticks;
    private static int visit = -1;
    private static int visitTick;
    private static volatile List<Report> reports;

    private ArenaProbe() {
    }

    public static boolean enabled() {
        return "arenaprobe".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        ticks++;
        if (ticks == 40) {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            server.execute(() -> reports = scan(server.overworld()));
            return;
        }
        if (reports == null) {
            return;
        }
        if (visit < 0) {
            visit = 0;
            visitTick = 0;
        }
        if (visit >= Math.min(VISITS, reports.size())) {
            OtherSide.LOGGER.info("[arena probe] done");
            mc.stop();
            return;
        }
        Report report = reports.get(visit);
        visitTick++;
        if (visitTick == 1) {
            mc.options.hideGui = true;
            server.execute(() -> fly(server.getPlayerList().getPlayer(uuid), report));
        } else if (visitTick == VISIT_TICKS) {
            Screenshot.grab(mc.gameDirectory, "arena_probe_" + visit + ".png", mc.getMainRenderTarget(),
                    msg -> OtherSide.LOGGER.info("[arena probe] {}", msg.getString()));
        } else if (visitTick > VISIT_TICKS + 5) {
            visit++;
            visitTick = 0;
        }
    }

    private static List<Report> scan(ServerLevel level) {
        Holder<Structure> arena = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ARENA);
        List<ChunkPos> found = new ArrayList<>();
        BlockPos spawn = level.getSharedSpawnPos();
        for (int gx = -SEARCH_GRID; gx <= SEARCH_GRID; gx++) {
            for (int gz = -SEARCH_GRID; gz <= SEARCH_GRID; gz++) {
                Pair<BlockPos, Holder<Structure>> hit = level.getChunkSource().getGenerator()
                        .findNearestMapStructure(level, HolderSet.direct(arena), spawn.offset(gx * SEARCH_STEP, 0, gz * SEARCH_STEP), 40, false);
                if (hit != null && !found.contains(new ChunkPos(hit.getFirst()))) {
                    found.add(new ChunkPos(hit.getFirst()));
                }
            }
        }
        OtherSide.LOGGER.info("[arena probe] located {} distinct arenas", found.size());
        List<Report> out = new ArrayList<>();
        for (ChunkPos start : found.subList(0, Math.min(MEASURED, found.size()))) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    level.getChunk(start.x + dx, start.z + dz);
                }
            }
            StructureStart ss = level.getChunk(start.x, start.z).getStartForStructure(arena.value());
            if (ss == null || !ss.isValid()) {
                OtherSide.LOGGER.info("[arena probe] no start in chunk {}", start);
                continue;
            }
            // (the start's own box is grown by the terrain adaptation's reach)
            Report r = measure(level, ss.getPieces().stream().map(StructurePiece::getBoundingBox)
                    .reduce((a, b) -> BoundingBox.encapsulatingBoxes(List.of(a, b)).orElseThrow()).orElseThrow());
            out.add(r);
            OtherSide.LOGGER.info("[arena probe] arena at {} floor y={} biome={} gapsUnder={}/{} edge(r=33) {}..{} outer(r=40) {}..{} (floor = 0)",
                    r.center(), r.floorY(), r.biome(), r.gapsUnder(), r.columns(), r.edgeLow(), r.edgeHigh(), r.outerLow(), r.outerHigh());
        }
        int bad = 0;
        for (Report r : out) {
            if (r.gapsUnder() > 0 || r.edgeLow() < -2 || r.edgeHigh() > 2) {
                bad++;
            }
        }
        OtherSide.LOGGER.info("[arena probe] summary: {} arenas, {} with gaps under the floor or a step over 2 at the edge", out.size(), bad);
        return out;
    }

    private static Report measure(ServerLevel level, BoundingBox box) {
        int cx = box.minX() + CENTER;
        int cz = box.minZ() + CENTER;
        int floor = box.minY();
        int columns = 0;
        int gaps = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx - CENTER; x <= cx + CENTER; x++) {
            for (int z = cz - CENTER; z <= cz + CENTER; z++) {
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) > RADIUS * RADIUS || level.getBlockState(p.set(x, floor, z)).isAir()) {
                    continue;
                }
                columns++;
                BlockState under = level.getBlockState(p.set(x, floor - 1, z));
                if (under.isAir() || !under.getFluidState().isEmpty()) {
                    gaps++;
                }
            }
        }
        int[] edge = ring(level, cx, cz, 33.0D, floor + 1);
        int[] outer = ring(level, cx, cz, 40.0D, floor + 1);
        String biome = level.getBiome(new BlockPos(cx, floor + 1, cz)).unwrapKey().map(k -> k.location().toString()).orElse("?");
        return new Report(new BlockPos(cx, floor, cz), floor, biome, columns, gaps, edge[0], edge[1], outer[0], outer[1]);
    }

    /** The lowest and highest ground round a circle, relative to {@code level0}. */
    private static int[] ring(ServerLevel level, int cx, int cz, double radius, int level0) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2.0D * i / 48.0D;
            int h = ground(level, cx + Mth.floor(Math.cos(a) * radius), cz + Mth.floor(Math.sin(a) * radius), level0) - level0;
            low = Math.min(low, h);
            high = Math.max(high, h);
        }
        return new int[]{low, high};
    }

    /** First free block above the ground (trees and plants left out) of a column, looked for near {@code near}. */
    private static int ground(ServerLevel level, int x, int z, int near) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = near + 48; y > near - 64; y--) {
            BlockState state = level.getBlockState(p.set(x, y, z));
            if (!state.isAir() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.canBeReplaced()) {
                return y + 1;
            }
        }
        return near - 64;
    }

    private static void fly(ServerPlayer player, Report r) {
        if (player == null) {
            return;
        }
        player.setGameMode(GameType.SPECTATOR);
        player.serverLevel().setDayTime(6000L);
        double back = 52.0D;
        double y = r.floorY() + 30.0D;
        float pitch = (float) (Mth.atan2(30.0D, back) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), r.center().getX() + 0.5D, y, r.center().getZ() + back, 180.0F, pitch);
    }
}
