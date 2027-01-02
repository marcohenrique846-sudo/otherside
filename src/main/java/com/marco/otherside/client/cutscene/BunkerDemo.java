package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.Beast;
import com.marco.otherside.flesh.FleshAmalgamEntity;
import com.marco.otherside.worldgen.bunker.BunkerPiece;
import com.marco.otherside.worldgen.bunker.BunkerPlan;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.land;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/** Development aid only (1.106.0), run by {@link WildsDemo}: {@code bunker}: a walk through the flesh bunker; {@code flesh}: what waits in its hall. */
final class BunkerDemo {

    private static BlockPos at = BlockPos.ZERO;
    private static Rotation turn = Rotation.NONE;
    private static FleshAmalgamEntity flesh;
    private static IronGolem prey;

    private BunkerDemo() {
    }

    private static void build() {
        server(20, (mc, server, player) -> {
            ServerLevel level = server.overworld();
            // where the game would put one, turned as it would
            var source = level.getChunkSource();
            var structure = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "flesh_lab"));
            BunkerPiece piece = null;
            int tries = 0;
            int biomes = 0;
            long began = System.nanoTime();
            while (piece == null && tries < 4000) {
                tries++;
                ChunkPos chunk = new ChunkPos(player.getRandom().nextInt(6000) - 3000, player.getRandom().nextInt(6000) - 3000);
                var biome = source.getGenerator().getBiomeSource().getNoiseBiome(chunk.getMiddleBlockX() >> 2, 18, chunk.getMiddleBlockZ() >> 2, source.randomState().sampler());
                if (!structure.biomes().contains(biome)) {
                    continue;
                }
                biomes++;
                var start = structure.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed(), chunk, 0, level, structure.biomes()::contains);
                if (start.isValid()) {
                    piece = (BunkerPiece) start.getPieces().getFirst();
                }
            }
            at = piece.world(BlockPos.ZERO);
            turn = piece.turn();
            WildsDemo.spot = at;
            OtherSide.LOGGER.info("[bunker demo] {} chunks tried, {} in its biomes, {} ms", tries, biomes, (System.nanoTime() - began) / 1000000L);
            BoundingBox box = piece.getBoundingBox();
            long t = System.nanoTime();
            for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
                for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                    ChunkPos chunk = new ChunkPos(x, z);
                    level.getChunk(x, z);
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                            new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ()), chunk, at);
                }
            }
            OtherSide.LOGGER.info("[bunker demo] at {}, {} ms", at, (System.nanoTime() - t) / 1000000L);
            view(player, in(0, 12, 60), in(0, 2, 36));
        });
        land();
        client(60, (mc, server, player) -> mc.options.hideGui = true);
    }

    private static Vec3 in(double x, double y, double z) {
        Vec3 v = switch (turn) {
            case NONE -> new Vec3(x, y, z);
            case CLOCKWISE_90 -> new Vec3(-z, y, x);
            case CLOCKWISE_180 -> new Vec3(-x, y, -z);
            case COUNTERCLOCKWISE_90 -> new Vec3(z, y, -x);
        };
        return v.add(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
    }

    private static void photo(String name, double... v) {
        server(5, (mc, server, player) -> view(player, in(v[0], v[1], v[2]), in(v[3], v[4], v[5])));
        client(4, (mc, server, player) -> shot(mc, "bunker_" + name));
    }

    static void plan() {
        build();
        photo("00_out", 9, 6, 56, 0, 2, 38);
        photo("01_side", -18, 9, 44, 0, 3, 36);
        photo("02_door", 0, 3, 50, 0, 2.5, 41);
        photo("03_room", 2.5, 3.5, 40.3, -1, 0, 31);
        photo("04_stair", 0, -1, 30, 0, -11, 18);
        photo("10_corridor", 0, -9.6, 20, 0, -10.5, 0);
        photo("11_watch", 4.6, -8.8, 19.5, 14, -12, 11);
        photo("12_beds", -4.6, -8.8, 19.5, -15, -12, 10);
        photo("13_fish", 4.5, -9.5, 5.5, 12, -11.5, -1);
        photo("14_library", -4.5, -9, 5.8, -15, -11, -2);
        photo("15_cold", 4.6, -9, -8.6, 14, -11.5, -17);
        photo("16_canteen", -4.6, -9, -8.6, -14, -11.5, -17);
        photo("17_down", -2, -9.5, -21, -2, -17, -28);
        photo("18_down2", 2, -15, -28, 2, -20, -22);
        photo("20_corridor", 0, -17.6, -20, 0, -18.5, 0);
        photo("21_servers", 4.6, -16.8, 19.5, 14, -20, 11);
        photo("22_records", -4.6, -16.8, 19.5, -15, -20, 10);
        photo("23_rats", 4.5, -17.5, 5.5, 12, -19.5, -1);
        photo("24_operating", -4.5, -17, 5.8, -14, -19.5, -3);
        photo("25_furnace", 4.6, -17, -8.6, 14, -19.5, -16);
        photo("26_tanks", -4.6, -17, -8.6, -14, -19.5, -17);
        photo("27_deep", -2, -17, 22.5, -1.5, -26, 28);
        photo("28_deep2", 2.5, -24, 28.5, 1.5, -30, 22);
        photo("30_cells", 0, -32.5, 20.3, 0, -35, 8);
        photo("31_brute", 2, -34, 14, 9, -34.5, 14);
        photo("40_hall", 0, -33.5, 7.3, 0, -30, -11);
        photo("41_gallery", 17, -27, 6.5, -4, -32, -14);
        photo("42_gallery2", -17, -27, -28, 6, -32, -6);
        photo("43_floor", -13, -35, 2.5, 4, -32, -14);
        photo("44_stairs", -10, -33.5, 1, -18, -33, -8);
        photo("45_east", 8, -34, 2, 18, -34.5, -12);
        photo("46_north", 10, -34.5, -20, -4, -34, -29);
        photo("47_tank", 0, -31, -1.5, 0, -30, -11);
        photo("48_up", 6, -35, 0, 0, -24, -12);
    }

    static void flesh() {
        build();
        fight();
    }

    /** All that 1.106.0 brought, in one go; at last the drawing for the book. */
    static void all() {
        plan();
        fight();
        CurioDemo.plan();
        client(40, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.book.SketchPress()));
        client(1200, (mc, server, player) -> OtherSide.LOGGER.info("[sketch] out of time"));
    }

    private static void fight() {
        client(5, (mc, server, player) -> {
            mc.options.hideGui = false;
            com.marco.otherside.magic.Bestiary.clientCutscenes.clear();
        });
        server(20, (mc, server, player) -> view(player, in(0, -31, 14), in(0, -32, 0)));
        server(3, (mc, server, player) -> {
            flesh = player.serverLevel().getEntitiesOfClass(FleshAmalgamEntity.class, new AABB(at).inflate(50.0D)).getFirst();
            Vec3 door = in(0, -36, 5);
            player.teleportTo(player.serverLevel(), door.x, door.y, door.z, turn.rotate(net.minecraft.core.Direction.NORTH).toYRot(), -8.0F);
            player.setGameMode(GameType.CREATIVE);
        });
        for (int k = 0; k < 42; k++) {
            String name = String.format(Locale.ROOT, "flesh_1_%02d", k);
            client(5, (mc, server, player) -> {
                OtherSide.LOGGER.info("[bunker demo] {}: phase {} age {}, cutscene {}", name, flesh.phase(), flesh.age(0), BossCutscene.age());
                shot(mc, name);
            });
        }
        server(5, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            level.getEntitiesOfClass(com.marco.otherside.beast.FleshBruteEntity.class, new AABB(at).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
            prey = EntityType.IRON_GOLEM.create(level);
            prey.setNoAi(true);
            prey.setInvulnerable(true);
            prey.setPersistenceRequired();
            prey.moveTo(in(0, -36, -3.5));
            level.addFreshEntity(prey);
            player.setGameMode(GameType.SPECTATOR);
        });
        Beast.Move[] moves = {FleshAmalgamEntity.SPIT, FleshAmalgamEntity.LASH, FleshAmalgamEntity.SWEEP, FleshAmalgamEntity.SLAM};
        int[][] ticks = {{10, 6, 4, 5, 6}, {12, 6, 4, 3, 5}, {12, 6, 4, 4, 5}, {10, 9, 7, 3, 6}};
        for (int m = 0; m < moves.length; m++) {
            Beast.Move move = moves[m];
            server(3, (mc, server, player) -> {
                flesh.moveTo(in(0, -36, -11));
                flesh.setYRot(turn.rotate(net.minecraft.core.Direction.SOUTH).toYRot());
                flesh.yBodyRot = flesh.getYRot();
                flesh.setTarget(prey);
                flesh.begin(move);
                view(player, in(7.5, -34.2, -3), in(0, -34.2, -6.5));
            });
            for (int k = 0; k < ticks[m].length; k++) {
                String name = "flesh_2_" + m + k;
                client(ticks[m][k], (mc, server, player) -> shot(mc, name));
            }
            server(25, (mc, server, player) -> OtherSide.LOGGER.info("[bunker demo] move {} now {}", move.id(), flesh.position()));
        }
        // in their face
        server(8, (mc, server, player) -> {
            Vec3 near = in(0, -36, -1);
            player.teleportTo(player.serverLevel(), near.x, near.y, near.z, turn.rotate(net.minecraft.core.Direction.NORTH).toYRot(), -12.0F);
            player.setGameMode(GameType.CREATIVE);
            com.marco.otherside.flesh.Blood.splash(player, 4);
        });
        client(3, (mc, server, player) -> shot(mc, "flesh_3_blood"));
        server(1, (mc, server, player) -> flesh.hurt(flesh.damageSources().genericKill(), 290.0F));
        client(4, (mc, server, player) -> shot(mc, "flesh_3_half"));
        client(40, (mc, server, player) -> shot(mc, "flesh_3_raging"));
        server(1, (mc, server, player) -> {
            view(player, in(9, -32, 1), in(0, -33, -10));
            flesh.hurt(flesh.damageSources().genericKill(), 9999.0F);
        });
        for (int k = 0; k < 9; k++) {
            String name = "flesh_4_death" + k;
            client(k < 7 ? 8 : 4, (mc, server, player) -> shot(mc, name));
        }
        server(20, (mc, server, player) -> player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(60.0D))
                .forEach(i -> OtherSide.LOGGER.info("[bunker demo] left: {} at {}", i.getItem(), i.position())));
        client(5, (mc, server, player) -> shot(mc, "flesh_5_left"));
    }
}
