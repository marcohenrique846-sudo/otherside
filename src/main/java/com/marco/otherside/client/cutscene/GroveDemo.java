package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.flora.BananaPlant;
import com.marco.otherside.flora.Flora;
import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.land;
import static com.marco.otherside.client.cutscene.WildsDemo.near;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.spot;
import static com.marco.otherside.client.cutscene.WildsDemo.stage;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/** Development aid only (1.104.0), run by {@link WildsDemo}: {@code grove}: the banana plants of the jungles, stage by stage and in the wild, and the hearts of a long life. */
final class GroveDemo {

    private GroveDemo() {
    }

    private static void plant(ServerLevel level, BlockPos at, int height, int age, Direction side) {
        for (int y = 0; y < height; y++) {
            // (the older worlds' way, with nothing written of which part it is: the neighbours tell them)
            level.setBlock(at.above(y), Flora.BANANA_STEM.get().defaultBlockState(), 3);
        }
        level.setBlock(at.above(height), Flora.BANANA_CROWN.get().defaultBlockState(), 3);
        level.updateNeighborsAt(at, Flora.BANANA_STEM.get());
        for (int y = 0; y < height; y++) {
            BlockPos p = at.above(y);
            level.setBlock(p, level.getBlockState(p).updateShape(Direction.DOWN, level.getBlockState(p.below()), level, p, p.below()), 3);
        }
        level.setBlock(at.above(height - 1).relative(side), Flora.BANANA_BUNCH.get().defaultBlockState().setValue(BananaPlant.Bunch.STEM, side.getOpposite()).setValue(BananaPlant.Bunch.AGE, age), 3);
    }

    static void plan() {
        stage();
        server(30, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3500L);
            level.setWeatherParameters(100000, 0, false, false);
            for (int age = 0; age < 4; age++) {
                plant(level, spot.offset(-8 + age * 5, 0, -3 - age % 2), 3 + age % 4, age, Direction.SOUTH);
            }
            for (int n = 0; n < 3; n++) {
                level.setBlock(spot.offset(-6 + n * 5, 0, 2), Flora.BANANA_SAPLING.get().defaultBlockState().setValue(BananaPlant.Sapling.STAGE, n), 3);
            }
            RandomSource random = RandomSource.create(11L);
            for (int n = 0; n < 4; n++) {
                BananaPlant.grow(level, spot.offset(-9 + n * 5, 0, -14 - n % 2 * 3), random, true);
            }
            near(player, 0.0D, 3.6D, 9.5D, 2.6D);
        });
        double[][] eyes = {{0.0D, 3.0D, 10.5D, 0.0D, 3.0D, -3.0D}, {-2.0D, 1.7D, 1.2D, -3.0D, 4.6D, -4.0D}, {7.6D, 5.4D, 0.6D, 7.0D, 5.3D, -4.0D}, {2.4D, 3.3D, 0.0D, 2.0D, 3.6D, -3.0D},
                {-8.0D, 1.7D, 1.6D, -8.0D, 2.4D, -3.0D}, {-1.0D, 1.5D, 5.6D, -1.0D, 0.8D, 2.0D}, {-3.0D, 1.3D, -2.0D, -3.0D, 0.6D, -4.0D}, {0.0D, 13.0D, 6.0D, 0.0D, 2.0D, -4.0D}};
        for (int i = 0; i < eyes.length; i++) {
            double[] v = eyes[i];
            String name = "grove_0" + i;
            server(14, (mc, server, player) -> {
                Vec3 o = Vec3.atBottomCenterOf(spot);
                view(player, o.add(v[0], v[1], v[2]), o.add(v[3], v[4], v[5]));
            });
            client(2, (mc, server, player) -> shot(mc, name));
        }
        // a long life on the screen
        server(30, (mc, server, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(5000.0D);
            player.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(900.0D);
            player.getAttribute(Attributes.ARMOR).setBaseValue(120.0D);
            player.setHealth(4312.0F);
            player.setAbsorptionAmount(900.0F);
        });
        client(8, (mc, server, player) -> {
            OtherSide.LOGGER.info("[grove demo] on the client: {} of {} life, {} absorbs, {} armour", mc.player.getHealth(), mc.player.getMaxHealth(), mc.player.getAbsorptionAmount(), mc.player.getArmorValue());
            mc.options.hideGui = false;
        });
        client(2, (mc, server, player) -> shot(mc, "grove_10_hearts"));
        server(4, (mc, server, player) -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0D);
            player.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(0.0D);
            player.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
            player.setAbsorptionAmount(0.0F);
            player.setHealth(20.0F);
        });
        client(2, (mc, server, player) -> mc.options.hideGui = true);
        for (int n = 0; n < 2; n++) {
            wild(1200 + n * 2400, "grove_2" + n);
        }
    }

    private static void wild(int far, String name) {
        server(60, (mc, server, player) -> {
            ServerLevel level = Hearthlands.level(server);
            level.setDayTime(5000L);
            spot = jungle(level, far);
            player.setGameMode(GameType.SPECTATOR);
            player.teleportTo(level, spot.getX() + 0.5D, 120.0D, spot.getZ() + 0.5D, 0.0F, 60.0F);
        });
        land();
        server(40, (mc, server, player) -> look(player, 6.5D, 1.62D, name));
        client(2, (mc, server, player) -> shot(mc, name + "_near"));
        server(20, (mc, server, player) -> look(player, 17.0D, 1.62D, null));
        client(2, (mc, server, player) -> shot(mc, name + "_far"));
        server(20, (mc, server, player) -> look(player, 13.0D, 7.0D, null));
        client(2, (mc, server, player) -> shot(mc, name + "_up"));
    }

    /** The middle of a wide jungle not nearer than {@code far}, so that what grows in it can be counted; where there is none, the nearest bit of one. */
    private static BlockPos jungle(ServerLevel level, int far) {
        for (int ring = far; ring < far + 6000; ring += 96) {
            for (int along = -ring; along <= ring; along += 96) {
                for (BlockPos at : new BlockPos[] { new BlockPos(along, 70, ring), new BlockPos(ring, 70, along), new BlockPos(along, 70, -ring), new BlockPos(-ring, 70, along) }) {
                    int in = 0;
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            in += level.getUncachedNoiseBiome(at.getX() + dx * 36 >> 2, 17, at.getZ() + dz * 36 >> 2).is(BiomeTags.IS_JUNGLE) ? 1 : 0;
                        }
                        if (in == 0) {
                            break;
                        }
                    }
                    if (in >= 24) {
                        return at;
                    }
                }
            }
        }
        var found = level.findClosestBiome3d(b -> b.is(BiomeTags.IS_JUNGLE), new BlockPos(far, 70, -far), 6400, 64, 64);
        return found == null ? new BlockPos(far, 70, -far) : found.getFirst();
    }

    /** From where one would stand {@code away} from the plant nearest the middle, on the side that is most open. */
    private static void look(ServerPlayer player, double away, double high, String say) {
        ServerLevel level = player.serverLevel();
        BlockPos crown = null;
        int plants = 0;
        int shoots = 0;
        int pines = 0;
        for (BlockPos p : BlockPos.betweenClosed(spot.offset(-80, 0, -80).atY(60), spot.offset(80, 0, 80).atY(140))) {
            var state = level.getBlockState(p);
            if (state.is(Flora.BANANA_CROWN.get())) {
                plants++;
                crown = crown == null || p.distSqr(spot) < crown.distSqr(spot) ? p.immutable() : crown;
            } else if (state.is(Flora.BANANA_SAPLING.get())) {
                shoots++;
            } else if (state.is(Flora.PINEAPPLE_PLANT.get())) {
                pines++;
            }
        }
        if (say != null) {
            OtherSide.LOGGER.info("[grove demo] {} round {} in {}: {} banana plants, {} shoots, {} pineapples; one at {}", say, spot, level.getBiome(spot).unwrapKey().orElse(null), plants, shoots, pines, crown);
        }
        if (crown == null) {
            return;
        }
        Vec3 at = Vec3.atCenterOf(crown).add(0.0D, -1.4D, 0.0D);
        Vec3 best = null;
        double open = -1.0D;
        for (int a = 0; a < 360; a += 10) {
            Vec3 to = at.add(Vec3.directionFromRotation(0.0F, a).scale(away));
            int y = WildsDemo.ground(level, BlockPos.containing(to)).getY();
            Vec3 eye = new Vec3(to.x, high < 3.0D ? Math.min(y, crown.getY()) + high : at.y + high, to.z);
            if (!level.getFluidState(BlockPos.containing(eye)).isEmpty()) {
                continue;
            }
            Vec3 from = at.add(eye.subtract(at).normalize().scale(1.0D));
            double seen = level.clip(new ClipContext(from, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getLocation().distanceTo(from);
            if (seen > open + 0.5D) {
                open = seen;
                best = from.add(eye.subtract(from).normalize().scale(Math.max(1.0D, seen - 0.4D)));
            }
        }
        if (best != null) {
            view(player, best, at);
        }
    }
}
