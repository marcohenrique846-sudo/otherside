package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.eden.GardenTitle;
import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.garden.GardenVisit;
import com.marco.otherside.eden.garden.SecretGardenPiece;
import com.marco.otherside.eden.garden.SecretGardenPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.land;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/** Development aid only (1.107.0), run by {@link WildsDemo}: {@code garden}: the Secret Garden; {@code edennight}: the Eden's day and night, its shadows and clouds; {@code sea}: its ocean. */
final class GardenDemo {

    private static volatile SecretGardenPiece piece;

    private GardenDemo() {
    }

    /** (the one who lives in the demos' world has eyes that see in the dark) */
    private static void eyes() {
        server(1, (mc, server, player) -> {
            com.marco.otherside.cyber.Cyber.scan(player, false);
            com.marco.otherside.cyber.Cyber.remove(player, com.marco.otherside.cyber.Implant.CYBER_OPTICS);
            player.removeAllEffects();
        });
    }

    private static void hour(int ticks) {
        server(1, (mc, server, player) -> server.overworld().setDayTime(ticks));
    }

    static void find() {
        server(5, (mc, server, player) -> {
            ServerLevel eden = server.getLevel(CrimsonEden.LEVEL);
            long t = System.nanoTime();
            var holder = eden.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(GardenVisit.STRUCTURE);
            var found = eden.getChunkSource().getGenerator().findNearestMapStructure(eden, HolderSet.direct(holder), BlockPos.ZERO, 30, false);
            OtherSide.LOGGER.info("[garden demo] found {} in {} ms", found == null ? null : found.getFirst(), (System.nanoTime() - t) / 1000000L);
            if (found == null) {
                return;
            }
            var chunk = eden.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            piece = (SecretGardenPiece) chunk.getStartForStructure(holder.value()).getPieces().getFirst();
            WildsDemo.spot = piece.world(new BlockPos(0, 60, 0));
            player.teleportTo(eden, WildsDemo.spot.getX() + 0.5D, 250.0D, WildsDemo.spot.getZ() + 0.5D, 0.0F, 30.0F);
        });
        land();
    }

    private static Vec3 world(double x, double y, double z) {
        return piece.world(BlockPos.containing(x, y, z)).getCenter();
    }

    /** From one cell of the plan, looking at another. */
    private static void at(String name, int wait, double x, double y, double z, double tx, double ty, double tz) {
        server(wait, (mc, server, player) -> view(player, world(x, y, z), world(tx, ty, tz)));
        client(1, (mc, server, player) -> shot(mc, name));
    }

    static void plan() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(16));
        eyes();
        find();
        hour(3000);
        at("garden_low", 600, -30, 20, 120, 4, 46, -10);
        at("garden_front", 400, -56, 96, 118, 2, 42, -6);
        at("garden_right", 80, 120, 90, 80, 8, 42, -4);
        at("garden_back", 80, 40, 110, -140, 0, 44, -6);
        at("garden_hill", 60, -72, 84, 42, -44, 56, -16);
        at("garden_castle", 50, 4, 52, 2, 6, 72, -40);
        at("garden_hall", 50, 13, 63, -35, -4, 64, -39);
        at("garden_glass", 50, 12, 47, 7, -2, 47, 5);
        at("garden_maze", 40, -33, 60, 12, -18, 45, -6);
        at("garden_court", 50, 31, 53, 13, 45, 45, 0);
        at("garden_terrace", 50, 60, 37, 44, 24, 42, 30);
        at("garden_well", 50, 46, 35, 38, 51, 35, 31);
        at("garden_stream", 50, 2, 50, 30, -24, 46, 8);
        at("garden_twins", 50, 46, 57, -14, 57, 58, -30);
        at("garden_islet", 120, 64, SecretGardenPlan.SEA + 9, 46, 51, SecretGardenPlan.SEA + 10, 31);
        at("garden_up", 50, 58, SecretGardenPlan.SEA + 3, 38, 30, 30, 10);
        title();
        hour(12600);
        at("garden_dusk", 160, -56, 96, 118, 2, 42, -6);
        hour(18000);
        at("garden_night", 160, -56, 96, 118, 2, 42, -6);
        at("garden_night_in", 60, 0, 50, 21, -24, 47, 2);
        EdenDemo.iris(false);
        at("garden_night_plain", 120, -56, 96, 118, 2, 42, -6);
        hour(3000);
        at("garden_front_plain", 120, -56, 96, 118, 2, 42, -6);
        at("garden_in_plain", 60, 0, 50, 21, -24, 47, 2);
        EdenDemo.iris(true);
    }

    static void title() {
        server(40, (mc, server, player) -> {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            view(player, world(4, 50, 28), world(-22, 56, -20));
            OtherSide.LOGGER.info("[garden demo] shown by itself {}", GardenTitle.isActive());
        });
        client(1, (mc, server, player) -> OtherSide.LOGGER.info("[garden demo] shown by itself {}", GardenTitle.isActive()));
        for (int t : new int[]{12, 24, 40, 70, 128, 138}) {
            client(1, (mc, server, player) -> {
                mc.options.hideGui = false;
                GardenTitle.at(t);
            });
            client(1, (mc, server, player) -> shot(mc, "garden_title_" + t));
        }
        client(30, (mc, server, player) -> mc.options.hideGui = true);
        server(5, (mc, server, player) -> player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
    }

    /** Shadows, clouds and the hours. */
    static void night() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(12));
        eyes();
        EdenDemo.go(EdenLand.Kind.MEADOW, 2);
        hours("", true);
        EdenDemo.iris(false);
        hours("_plain", false);
        EdenDemo.iris(true);
    }

    private static void hours(String end, boolean first) {
        int[] when = {1500, 6000, 12300, 13400, 18000};
        for (int k = 0; k < when.length; k++) {
            hour(when[k]);
            String name = "eden_h" + when[k] + end;
            server(k == 0 && first ? 260 : 70, (mc, server, player) -> view(player, WildsDemo.spot.getCenter().add(0, 34, 0), WildsDemo.spot.getCenter().add(-60, 12, -34)));
            client(1, (mc, server, player) -> shot(mc, name));
            server(50, (mc, server, player) -> EdenDemo.best(player, 3, (level, at) -> level.canSeeSky(at)));
            client(1, (mc, server, player) -> shot(mc, name + "_walk"));
        }
    }

    static void sea() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(12));
        EdenDemo.go(EdenLand.Kind.OCEAN, 5);
        hour(3000);
        server(300, (mc, server, player) -> view(player, WildsDemo.spot.getCenter().add(0, 30, 0), WildsDemo.spot.getCenter().add(60, 0, 40)));
        client(1, (mc, server, player) -> shot(mc, "sea_over"));
        for (int i = 0; i < 6; i++) {
            int n = i;
            server(70, (mc, server, player) -> reef(player, n));
            client(1, (mc, server, player) -> shot(mc, "sea_" + n));
        }
        hour(18000);
        server(70, (mc, server, player) -> reef(player, 1));
        client(1, (mc, server, player) -> shot(mc, "sea_night"));
        EdenDemo.iris(false);
        hour(3000);
        server(70, (mc, server, player) -> reef(player, 2));
        client(1, (mc, server, player) -> shot(mc, "sea_plain"));
        EdenDemo.iris(true);
    }

    /** The place under water round {@code spot} with most of the sea's own plants before it. */
    private static void reef(ServerPlayer player, int turn) {
        ServerLevel level = player.serverLevel();
        double most = -1.0D;
        Vec3 from = null;
        Vec3 to = null;
        var random = net.minecraft.util.RandomSource.create(71L * turn + 5L);
        for (int n = 0; n < 260; n++) {
            int x = WildsDemo.spot.getX() + random.nextInt(140) - 70;
            int z = WildsDemo.spot.getZ() + random.nextInt(140) - 70;
            int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z);
            BlockPos eye = new BlockPos(x, floor + 3, z);
            if (!level.getBlockState(eye).is(net.minecraft.world.level.block.Blocks.WATER) || !level.getBlockState(eye.above()).is(net.minecraft.world.level.block.Blocks.WATER)) {
                continue;
            }
            for (int a = 0; a < 8; a++) {
                Vec3 way = Vec3.directionFromRotation(8.0F, a * 45.0F);
                double sum = 0.0D;
                for (int s = 2; s <= 14; s += 2) {
                    BlockPos mid = BlockPos.containing(eye.getCenter().add(way.scale(s)));
                    for (BlockPos p : BlockPos.betweenClosed(mid.offset(-2, -3, -2), mid.offset(2, 2, 2))) {
                        var state = level.getBlockState(p);
                        boolean ours = state.getBlock().builtInRegistryHolder().key().location().getNamespace().equals(OtherSide.MODID);
                        sum += ours && state.getFluidState().isSource() ? (s < 4 ? -3.0D : 1.0D) : state.isSolid() && s < 5 && p.getY() >= mid.getY() ? -4.0D : 0.0D;
                    }
                }
                if (sum > most) {
                    most = sum;
                    from = eye.getCenter();
                    to = from.add(way.scale(8.0D));
                }
            }
        }
        OtherSide.LOGGER.info("[sea demo] {} from {} in {}", most, from, level.getBiome(player.blockPosition()).getRegisteredName());
        if (from != null) {
            view(player, from, to);
        }
    }

    static void all() {
        plan();
        night();
        sea();
    }
}
