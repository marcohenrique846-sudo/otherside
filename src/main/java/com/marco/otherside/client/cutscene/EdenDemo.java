package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenGenerator;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.EdenTree;
import com.marco.otherside.eden.EdenTreeFeature;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.land;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/** Development aid only (1.104.0), run by {@link WildsDemo}: {@code eden}: the Crimson Eden, its woods and waters. */
final class EdenDemo {

    private EdenDemo() {
    }

    static void plan() {
        server(20, (mc, server, player) -> {
            ServerLevel eden = server.getLevel(CrimsonEden.LEVEL);
            time(server.overworld(), "the overworld");
            time(eden, "the Eden");
            long t = System.nanoTime();
            BlockPos at = CrimsonEden.landing(eden, new BlockPos(0, 0, 0));
            OtherSide.LOGGER.info("[eden demo] landing {} in {} ms, on {}, sky {}", at, (System.nanoTime() - t) / 1000000L, eden.getBlockState(at.below()), eden.canSeeSky(at));
        });
        client(1, (mc, server, player) -> mc.options.renderDistance().set(12));
        // as they come: falling out of the sky
        go(EdenLand.Kind.FOREST, 0);
        server(5, (mc, server, player) -> view(player, WildsDemo.spot.getCenter().add(0, 190 - WildsDemo.spot.getY(), 0), WildsDemo.spot.getCenter().add(40, 0, 25)));
        client(420, (mc, server, player) -> shot(mc, "eden_sky_down"));
        server(1, (mc, server, player) -> view(player, WildsDemo.spot.getCenter().add(0, 130 - WildsDemo.spot.getY(), 0), WildsDemo.spot.getCenter().add(-90, 75 - WildsDemo.spot.getY(), -40)));
        client(40, (mc, server, player) -> shot(mc, "eden_wide"));
        walk("eden_forest", 3);
        look("eden_sun", -90.0F, -32.0F);
        look("eden_vault", 180.0F, -38.0F);
        under();
        iris(false);
        client(60, (mc, server, player) -> shot(mc, "eden_vault_plain"));
        look("eden_sun_plain", -90.0F, -32.0F);
        walk("eden_forest_plain", 1);
        iris(true);
        go(EdenLand.Kind.GROVE, 1);
        walk("eden_grove", 3);
        go(EdenLand.Kind.MEADOW, 2);
        walk("eden_meadow", 2);
        go(EdenLand.Kind.SHALLOWS, 3);
        walk("eden_shore", 3);
        for (EdenTree kind : EdenTree.values()) {
            tree(kind);
        }
    }

    /** How long a field of chunks far from everything takes, one after the other. */
    private static void time(ServerLevel level, String name) {
        long t = System.nanoTime();
        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                level.getChunk(500 + x, 500 + z);
            }
        }
        OtherSide.LOGGER.info("[eden demo] 100 chunks of {}: {} ms", name, (System.nanoTime() - t) / 1000000L);
    }

    /** To the middle of a land of that kind. */
    static void go(EdenLand.Kind kind, int seed) {
        server(1, (mc, server, player) -> {
            ServerLevel eden = server.getLevel(CrimsonEden.LEVEL);
            EdenLand land = ((EdenGenerator) eden.getChunkSource().getGenerator()).land();
            RandomSource random = RandomSource.create(4711L + seed);
            BlockPos best = BlockPos.ZERO;
            int most = -1;
            for (int n = 0; n < 1500 && most < 9; n++) {
                int x = random.nextInt(4000) - 2000;
                int z = random.nextInt(4000) - 2000;
                int like = 0;
                int dry = 0;
                for (int k = 0; k < 9; k++) {
                    int px = x + (k % 3 - 1) * 28;
                    int pz = z + (k / 3 - 1) * 28;
                    like += land.kindAt(px, pz) == kind ? 1 : 0;
                    dry += land.top(px, pz) > EdenLand.SEA ? 1 : 0;
                }
                // (a shore is where land and sea meet)
                int value = kind == EdenLand.Kind.SHALLOWS ? like - Math.abs(dry - 4) : kind == EdenLand.Kind.OCEAN ? like - dry : Math.min(like, dry);
                if (value > most) {
                    most = value;
                    best = new BlockPos(x, Math.max(EdenLand.SEA + 2, land.top(x, z) + 1), z);
                }
            }
            WildsDemo.spot = best;
            OtherSide.LOGGER.info("[eden demo] {} at {} ({})", kind, best, most);
            player.teleportTo(eden, best.getX() + 0.5D, 150.0D, best.getZ() + 0.5D, 0.0F, 30.0F);
        });
        land();
    }

    /** Pictures from a walker's eyes, each from the place about the spot with the best view. */
    static void walk(String name, int count) {
        for (int n = 0; n < count; n++) {
            int turn = n;
            server(5, (mc, server, player) -> best(player, turn, (level, at) -> turn == 0 || level.canSeeSky(at)));
            client(50, (mc, server, player) -> shot(mc, name + turn));
        }
    }

    private static void under() {
        server(5, (mc, server, player) -> best(player, 7, (level, at) -> {
            int roof = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - at.getY();
            return roof > 8 && !level.getBlockState(at.above(roof - 1)).is(BlockTags.LOGS);
        }));
        client(50, (mc, server, player) -> shot(mc, "eden_under"));
    }

    static void best(ServerPlayer player, int seed, BiPredicate<ServerLevel, BlockPos> good) {
        ServerLevel level = player.serverLevel();
        RandomSource random = RandomSource.create(99L + seed * 31L);
        double most = -1.0D;
        Vec3 from = null;
        Vec3 to = null;
        for (int n = 0; n < 220; n++) {
            int x = WildsDemo.spot.getX() + random.nextInt(88) - 44;
            int z = WildsDemo.spot.getZ() + random.nextInt(88) - 44;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, EdenLand.SEA + random.nextInt(50), z);
            for (int k = 0; k < 30 && !level.getBlockState(pos.below()).isSolid(); k++) {
                pos.move(0, -1, 0);
            }
            if (!level.getBlockState(pos.below()).isSolid() || !level.isEmptyBlock(pos.above()) || level.getBlockState(pos).isSolid() || level.getBlockState(pos.below()).is(BlockTags.LEAVES)
                    || level.getBlockState(pos.below()).is(BlockTags.LOGS) || !level.getFluidState(pos.above()).isEmpty() || !good.test(level, pos.immutable())) {
                continue;
            }
            Vec3 eye = pos.getBottomCenter().add(0.0D, 1.62D, 0.0D);
            for (int a = 0; a < 16; a++) {
                double sum = 0.0D;
                for (int r = -3; r <= 3; r++) {
                    for (int p = -1; p <= 1; p++) {
                        Vec3 way = Vec3.directionFromRotation(p * 11.0F - 3.0F, a * 22.5F + r * 17.0F);
                        var hit = level.clip(new ClipContext(eye, eye.add(way.scale(70.0D)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
                        double far = hit.getType() == HitResult.Type.MISS ? 30.0D : hit.getLocation().distanceTo(eye);
                        // (near things spoil it, things in the middle make it)
                        sum += far < 6.0D ? -90.0D : Math.min(far, 42.0D);
                    }
                }
                if (sum > most) {
                    most = sum;
                    from = eye;
                    to = eye.add(Vec3.directionFromRotation(-3.0F, a * 22.5F).scale(10.0D));
                }
            }
        }
        OtherSide.LOGGER.info("[eden demo] view {} from {} in {}", most, from, level.getBiome(player.blockPosition()).getRegisteredName());
        if (from != null) {
            view(player, from, to);
        }
    }

    static void look(String name, float yaw, float pitch) {
        server(2, (mc, server, player) -> {
            Vec3 eye = WildsDemo.spot.getCenter().add(0.0D, 118.0D - WildsDemo.spot.getY(), 0.0D);
            view(player, eye, eye.add(Vec3.directionFromRotation(pitch, yaw).scale(10.0D)));
        });
        client(30, (mc, server, player) -> shot(mc, name));
    }

    /** One of a kind by itself on a patch of its ground, high over the sea. */
    static void tree(EdenTree kind) {
        server(2, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            BlockPos at = new BlockPos(WildsDemo.spot.getX() + (kind.ordinal() - 4) * 56, 130, WildsDemo.spot.getZ() + 60);
            for (int x = -12; x <= 12; x++) {
                for (int z = -12; z <= 12; z++) {
                    if (x * x + z * z < 150) {
                        level.setBlock(at.offset(x, -1, z), (kind.golden() ? com.marco.otherside.eden.GardenBlocks.TURF : kind.ember() ? com.marco.otherside.eden.EmberBlocks.TURF : com.marco.otherside.eden.EdenBlocks.TURF).get().defaultBlockState(), 2);
                        level.setBlock(at.offset(x, -2, z), com.marco.otherside.eden.EdenBlocks.STONE.get().defaultBlockState(), 2);
                    }
                }
            }
            boolean grown = EdenTreeFeature.grow(level, kind, RandomSource.create(5L + kind.ordinal()), at);
            int top = 1;
            while (top < 50 && !clear(level, at, top)) {
                top++;
            }
            OtherSide.LOGGER.info("[eden demo] tree {} grown {}, {} high", kind, grown, top);
            double far = Math.max(9.0D, top * 1.25D);
            view(player, at.getBottomCenter().add(far * 0.5D, top * 0.42D, far), at.getBottomCenter().add(0.0D, top * 0.5D, 0.0D));
        });
        client(kind == EdenTree.BLUSHWOOD ? 220 : 70, (mc, server, player) -> shot(mc, "eden_tree_" + kind.getSerializedName()));
    }

    private static boolean clear(ServerLevel level, BlockPos at, int up) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, up, -4), at.offset(4, up, 4))) {
            if (!level.isEmptyBlock(p)) {
                return false;
            }
        }
        return true;
    }

    /** Turns the shader pack off and on again, if Iris is there. */
    static void iris(boolean on) {
        client(1, (mc, server, player) -> {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object config = api.getMethod("getConfig").invoke(api.getMethod("getInstance").invoke(null));
                Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, on);
            } catch (ReflectiveOperationException e) {
                OtherSide.LOGGER.info("[eden demo] no Iris: {}", e.toString());
            }
        });
        client(60, (mc, server, player) -> {
        });
    }
}
