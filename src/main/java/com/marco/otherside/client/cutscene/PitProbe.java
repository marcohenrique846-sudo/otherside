package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.BoneNightmareEntity;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PpitProbe}): in the "PitProbe" world (a copy of "New World" without
 * its chunks, so everything generates fresh), locates Nightmare Pits around spawn the way {@code /locate} does, generates
 * their chunks and logs what natural generation made of each one: biome, depth, water and terrain at or above the rim.
 * Then flies over the first few, checks that the Bone Nightmare sleeps on its altar and that no water ran in,
 * screenshots them ({@code run/screenshots/pit_probe_N.png}) and quits.
 */
public final class PitProbe {

    private static final ResourceKey<Structure> PIT = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "nightmare_pit"));
    private static final int SEARCH_GRID = 3;       // (2 * 3 + 1)^2 = 49 search points
    private static final int SEARCH_STEP = 1100;    // blocks between search points
    private static final int VISITS = 4;
    private static final int VISIT_TICKS = 300;

    private record Report(BlockPos center, int floorY, String biome, int waterAtRim, int terrainAboveRim, int overhang,
                          int ringHigh, int ringLow) {
        boolean risky() {
            return this.waterAtRim > 0;
        }
    }

    private static int ticks;
    private static int visit = -1;
    private static int visitTick;
    private static volatile List<Report> reports;
    private static volatile boolean busy;

    private PitProbe() {
    }

    public static boolean enabled() {
        return "pitprobe".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        if (reports == null || busy) {
            return;
        }
        if (visit < 0) {
            visit = 0;
            visitTick = 0;
        }
        int visits = Math.min(VISITS, reports.size());
        if (visit >= visits) {
            OtherSide.LOGGER.info("[pit probe] done");
            mc.stop();
            return;
        }
        Report report = reports.get(visit);
        visitTick++;
        if (visitTick == 1) {
            mc.options.hideGui = true;
            server.execute(() -> fly(server.getPlayerList().getPlayer(uuid), report));
        } else if (visitTick == VISIT_TICKS) {
            busy = true;
            int n = visit;
            server.execute(() -> {
                inspect(server.overworld(), report, n);
                busy = false;
            });
        } else if (visitTick == VISIT_TICKS + 5) {
            Screenshot.grab(mc.gameDirectory, "pit_probe_" + visit + ".png", mc.getMainRenderTarget(),
                    msg -> OtherSide.LOGGER.info("[pit probe] {}", msg.getString()));
        } else if (visitTick > VISIT_TICKS + 10) {
            visit++;
            visitTick = 0;
        }
    }

    /** Finds pits like /locate around a grid of points, generates their chunks and measures the rim. */
    private static List<Report> scan(ServerLevel level) {
        Holder<Structure> pit = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(PIT);
        Structure structure = pit.value();
        List<ChunkPos> found = new ArrayList<>();
        BlockPos spawn = level.getSharedSpawnPos();
        for (int gx = -SEARCH_GRID; gx <= SEARCH_GRID; gx++) {
            for (int gz = -SEARCH_GRID; gz <= SEARCH_GRID; gz++) {
                BlockPos from = spawn.offset(gx * SEARCH_STEP, 0, gz * SEARCH_STEP);
                Pair<BlockPos, Holder<Structure>> hit = level.getChunkSource().getGenerator()
                        .findNearestMapStructure(level, HolderSet.direct(pit), from, 40, false);
                if (hit != null && !found.contains(new ChunkPos(hit.getFirst()))) {
                    found.add(new ChunkPos(hit.getFirst()));
                }
            }
        }
        OtherSide.LOGGER.info("[pit probe] located {} distinct pits", found.size());
        List<Report> out = new ArrayList<>();
        int risky = 0;
        for (ChunkPos start : found) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.getChunk(start.x + dx, start.z + dz);
                }
            }
            StructureStart ss = level.getChunk(start.x, start.z).getStartForStructure(structure);
            if (ss == null || !ss.isValid()) {
                OtherSide.LOGGER.info("[pit probe] no start in chunk {}", start);
                continue;
            }
            BoundingBox box = ss.getBoundingBox();
            Report r = measure(level, box);
            out.add(r);
            if (r.risky()) {
                risky++;
            }
            OtherSide.LOGGER.info("[pit probe] pit at {} floor y={} biome={} waterAtRim={} terrainAboveRim={} overhang={} ringTop {}..{} (rim top = 0)",
                    r.center(), r.floorY(), r.biome(), r.waterAtRim(), r.terrainAboveRim(), r.overhang(), r.ringLow(), r.ringHigh());
        }
        OtherSide.LOGGER.info("[pit probe] summary: {} pits generated, {} with water at or above the rim", out.size(), risky);
        return out;
    }

    private static Report measure(ServerLevel level, BoundingBox box) {
        int cx = box.minX() + 16;
        int cz = box.minZ() + 16;
        int floor = box.minY();
        int rimTop = floor + 13; // first air above the rim blocks
        int water = 0;
        int above = 0;
        int overhang = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx - 20; x <= cx + 20; x++) {
            for (int z = cz - 20; z <= cz + 20; z++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                for (int y = rimTop; y < rimTop + 16; y++) {
                    BlockState state = level.getBlockState(p.set(x, y, z));
                    if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) {
                        continue; // trees grow over everything; only the ground counts
                    }
                    if (d < 14.5D) {
                        if (!state.isAir() && state.getFluidState().isEmpty() && !state.is(Blocks.CHAIN)) {
                            overhang++;
                        }
                        if (state.getFluidState().is(FluidTags.WATER)) {
                            water++;
                        }
                    } else if (d < 19.0D) {
                        if (state.getFluidState().is(FluidTags.WATER)) {
                            water++;
                        } else if (d < 16.5D && state.isSolid()) {
                            above++;
                        }
                    }
                }
            }
        }
        int high = Integer.MIN_VALUE;
        int low = Integer.MAX_VALUE;
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2.0D * i / 32.0D;
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx + Mth.floor(Math.cos(a) * 18.0D), cz + Mth.floor(Math.sin(a) * 18.0D));
            high = Math.max(high, h - rimTop);
            low = Math.min(low, h - rimTop);
        }
        String biome = level.getBiome(new BlockPos(cx, floor + 12, cz)).unwrapKey().map(k -> k.location().toString()).orElse("?");
        return new Report(new BlockPos(cx, floor, cz), floor, biome, water, above, overhang, high, low);
    }

    private static void fly(ServerPlayer player, Report r) {
        if (player == null) {
            return;
        }
        player.setGameMode(GameType.SPECTATOR);
        double x = r.center().getX() + 0.5D;
        double z = r.center().getZ() + 26.5D;
        double y = r.floorY() + 26.0D;
        float pitch = (float) (Mth.atan2(y - r.floorY(), 26.0D) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), x, y, z, 180.0F, pitch);
    }

    /** After the chunks have ticked for a while: water inside the cylinder and the boss on its altar. */
    private static void inspect(ServerLevel level, Report r, int n) {
        int cx = r.center().getX();
        int cz = r.center().getZ();
        int water = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx - 15; x <= cx + 15; x++) {
            for (int z = cz - 15; z <= cz + 15; z++) {
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) >= 14.5D * 14.5D) {
                    continue;
                }
                for (int y = r.floorY() + 1; y <= r.floorY() + 13; y++) {
                    if (level.getFluidState(p.set(x, y, z)).is(FluidTags.WATER)) {
                        water++;
                    }
                }
            }
        }
        AABB pitBox = new AABB(cx - 16, r.floorY(), cz - 16, cx + 17, r.floorY() + 14, cz + 17);
        List<BoneNightmareEntity> bosses = level.getEntitiesOfClass(BoneNightmareEntity.class, pitBox);
        String boss = bosses.isEmpty() ? "none" : bosses.size() + " (dormant=" + bosses.get(0).isDormant()
                + ", at " + BlockPos.containing(bosses.get(0).position()) + ", altar " + new BlockPos(cx, r.floorY() + 2, cz) + ")";
        OtherSide.LOGGER.info("[pit probe] visit {}: pit at {} biome={} waterInside={} boss={}", n, r.center(), r.biome(), water, boss);
    }
}
