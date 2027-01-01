package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.rift.RiftCutscene;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.rift.RiftPairs;
import com.marco.otherside.rift.RiftShape;
import com.marco.otherside.rift.RiftTravel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/**
 * Development aid only (1.104.0), run by {@link WildsDemo}: {@code rift}: how many of the violet woods have a rift (in the log), the hole of
 * light from near and far, by day and by night, and both falls through it, a picture every half second.
 */
final class RiftDemo {

    /** What the pictures of the fall now going on are called, and the last of them taken. */
    private static String fall;
    private static int last = -1;
    private static int screen;
    /** The middle of the hole at its rim, here and there. */
    private static volatile BlockPos rim;
    private static volatile BlockPos there;

    private RiftDemo() {
    }

    static void plan() {
        NeoForge.EVENT_BUS.addListener(RiftDemo::watch);
        client(1, (mc, server, player) -> mc.options.renderDistance().set(10));
        server(60, (mc, server, player) -> {
            ServerLevel level = Hearthlands.level(server);
            rim = measure(level);
            WildsDemo.spot = rim;
            server.overworld().setDayTime(3000L);
            view2(player, level, Vec3.atCenterOf(rim).add(20, 14, 20), Vec3.atCenterOf(rim));
        });
        WildsDemo.land();
        look(20, 0.0D, 24.0D, 9.0D, -8.0D, "rift_above");
        look(20, 3.5D, 3.2D, 5.6D, -11.0D, "rift_rim");
        look(20, -16.0D, 7.0D, 8.0D, -1.0D, "rift_side");
        look(20, 1.5D, -9.0D, 1.5D, 4.0D, "rift_up", 3.0D);
        look(40, 50.0D, 44.0D, 34.0D, 6.0D, "rift_far_day");
        server(140, (mc, server, player) -> server.overworld().setDayTime(17500L));
        look(40, 50.0D, 44.0D, 34.0D, 6.0D, "rift_far_night");
        look(20, 7.0D, 6.0D, 10.0D, -6.0D, "rift_night");
        server(5, (mc, server, player) -> server.overworld().setDayTime(3000L));
        through("rift_in", () -> rim);
        server(10, (mc, server, player) -> {
            OtherSide.LOGGER.info("[rift demo] now in {} at {}, health {}, pairs {}", player.level().dimension().location(), player.blockPosition(), player.getHealth(), RiftPairs.get(server).all());
            there = RiftPairs.get(server).all().stream().filter(p -> p.here().equals(rim.below(RiftShape.DEPTH))).map(p -> p.there().above(RiftShape.DEPTH)).findFirst().orElse(null);
            WildsDemo.spot = there == null ? player.blockPosition() : there;
        });
        client(4, (mc, server, player) -> mc.options.keyUp.setDown(true));
        client(10, (mc, server, player) -> mc.options.keyUp.setDown(false));
        client(2, (mc, server, player) -> shot(mc, "rift_walk"));
        look(40, 10.0D, 7.0D, 10.0D, -4.0D, "rift_there");
        look(20, 4.0D, 16.0D, 4.0D, -10.0D, "rift_there_above");
        through("rift_out", () -> there);
        server(10, (mc, server, player) -> OtherSide.LOGGER.info("[rift demo] back in {} at {}, {} from the rift, health {}", player.level().dimension().location(), player.blockPosition(),
                Math.sqrt(player.blockPosition().distSqr(rim)), player.getHealth()));
        client(2, (mc, server, player) -> shot(mc, "rift_back"));
    }

    private static void look(int wait, double x, double y, double z, double at, String name) {
        look(wait, x, y, z, at, name, 0.0D);
    }

    private static void look(int wait, double x, double y, double z, double at, String name, double aside) {
        server(wait, (mc, server, player) -> view(player, Vec3.atCenterOf(WildsDemo.spot).add(x, y, z), Vec3.atCenterOf(WildsDemo.spot).add(aside, at, 0.0D)));
        client(2, (mc, server, player) -> shot(mc, name));
    }

    /** A player runs over the rim and falls in; pictures of it come by themselves ({@link #watch}). */
    private static void through(String name, java.util.function.Supplier<BlockPos> hole) {
        client(1, (mc, server, player) -> {
            fall = name;
            last = -1;
            screen = 0;
        });
        server(2, (mc, server, player) -> {
            if (hole.get() == null) {
                return;
            }
            player.setGameMode(GameType.SURVIVAL);
            Vec3 at = Vec3.atBottomCenterOf(hole.get());
            player.teleportTo(player.serverLevel(), at.x + 2.4D, at.y + 1.2D, at.z + 0.6D, 105.0F, 25.0F);
        });
        client(620, (mc, server, player) -> {
        });
        client(1, (mc, server, player) -> fall = null);
    }

    private static void watch(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (fall == null || mc.player == null) {
            return;
        }
        if (mc.screen instanceof ReceivingLevelScreen) {
            if ((++screen < 4 || screen % 20 == 0) && screen < 100) {
                shot(mc, String.format(Locale.ROOT, "%s_s%03d", fall, screen));
            }
            return;
        }
        int age = RiftCutscene.age();
        if (age >= 0 && age / 9 != last) {
            last = age / 9;
            shot(mc, String.format(Locale.ROOT, "%s_%04d", fall, age));
        }
    }

    private static void view2(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 at) {
        player.teleportTo(level, eye.x, eye.y, eye.z, 0.0F, 0.0F);
        view(player, eye, at);
    }

    /** Counts the violet woods of a piece of the world, and those with a rift in them; gives the rift nearest to the middle (its rim). */
    private static BlockPos measure(ServerLevel level) {
        long began = System.currentTimeMillis();
        var generator = level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        var set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(
                net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "crimson_rift")));
        Structure structure = set.structures().get(0).structure().value();
        RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) set.placement();
        int half = Boolean.getBoolean("otherside.riftCount") ? 2400 : 760, step = 24, n = half * 2 / step;
        int[] wood = new int[n * n];
        List<Integer> sizes = new ArrayList<>();
        sizes.add(0);
        boolean[] violet = new boolean[n * n];
        for (int i = 0; i < n * n; i++) {
            int x = (i % n) * step - half, z = (i / n) * step - half;
            violet[i] = generator.getBiomeSource().getNoiseBiome(x >> 2, 18, z >> 2, state.sampler()).is(Hearthlands.VIOLET_BIRCH_FOREST);
        }
        for (int i = 0; i < n * n; i++) {
            if (!violet[i] || wood[i] != 0) {
                continue;
            }
            int id = sizes.size(), size = 0;
            ArrayDeque<Integer> open = new ArrayDeque<>(List.of(i));
            wood[i] = id;
            while (!open.isEmpty()) {
                int c = open.poll();
                size++;
                for (int d : new int[]{-1, 1, -n, n}) {
                    int o = c + d;
                    if (o >= 0 && o < n * n && (Math.abs(d) != 1 || o / n == c / n) && violet[o] && wood[o] == 0) {
                        wood[o] = id;
                        open.add(o);
                    }
                }
            }
            sizes.add(size);
        }
        Map<Integer, Integer> has = new HashMap<>();
        List<BlockPos> rifts = new ArrayList<>();
        int chunks = half / 16, tried = 0;
        for (int i = -chunks; i < chunks; i += spread.spacing()) {
            for (int j = -chunks; j < chunks; j += spread.spacing()) {
                ChunkPos at = spread.getPotentialStructureChunk(level.getSeed(), i, j);
                tried++;
                var found = structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), state, level.getStructureManager(),
                        level.getSeed(), at, level, b -> structure.biomes().contains(b)));
                if (found.isPresent()) {
                    BlockPos p = found.get().position();
                    rifts.add(p);
                    int c = Math.floorDiv(p.getX() + half, step) + Math.floorDiv(p.getZ() + half, step) * n;
                    if (c >= 0 && c < n * n) {
                        has.merge(wood[c], 1, Integer::sum);
                    }
                }
            }
        }
        for (int least : new int[]{1, 20, 60, 150}) { // (cells of 24 by 24: 20 are some 110 blocks square)
            int woods = 0, with = 0;
            for (int id = 1; id < sizes.size(); id++) {
                if (sizes.get(id) >= least) {
                    woods++;
                    with += has.containsKey(id) ? 1 : 0;
                }
            }
            OtherSide.LOGGER.info("[rift demo] woods of {} cells or more: {}, with a rift: {}", least, woods, with);
        }
        double walk = 0.0D;
        int from = 0;
        for (int i = 7; i < n * n; i += 97) {
            if (violet[i]) {
                int x = (i % n) * step - half, z = (i / n) * step - half;
                walk += rifts.stream().mapToDouble(p -> Math.hypot(p.getX() - x, p.getZ() - z)).min().orElse(9999.0D);
                from++;
            }
        }
        rifts.sort(java.util.Comparator.comparingDouble(p -> -Math.hypot(p.getX(), p.getZ())));
        OtherSide.LOGGER.info("[rift demo] {} rifts out of {} places in {} by {} blocks; from a violet wood the nearest is {} blocks away on average; the first: {}; {} ms", rifts.size(), tried, half * 2, half * 2,
                from == 0 ? -1 : (int) (walk / from), rifts.stream().limit(4).toList(), System.currentTimeMillis() - began);
        // (one that the land, made before the rifts were, does not lack)
        for (BlockPos p : rifts) {
            if (RiftPairs.get(level.getServer()).known(level.dimension(), p.below(RiftShape.DEPTH)) != null) {
                continue; // (one nobody has gone through yet)
            }
            level.getChunk(p.getX() >> 4, p.getZ() >> 4);
            boolean open = true; // (nor land made before the woods stood back from them)
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-5, 4, -5), p.offset(5, 24, 5))) {
                open &= level.getBlockState(q).isAir();
            }
            if (open && level.getBlockState(p.below(RiftShape.DEPTH)).is(com.marco.otherside.rift.Rift.HEART.get())) {
                OtherSide.LOGGER.info("[rift demo] looking at the one at {}", p);
                return p;
            }
        }
        BlockPos p = rifts.get(0);
        new RiftShape(p, 1L, RiftShape.Kind.VIOLET).carve(level, RiftShape.box(p), (x, z) -> level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z));
        return p;
    }
}
