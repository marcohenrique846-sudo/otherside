package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.bench.SoulBenchBlock;
import com.marco.otherside.block.MysticCauldronBlock;
import com.marco.otherside.client.HollowEarthScreen;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.item.Curios;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.land;
import static com.marco.otherside.client.cutscene.WildsDemo.near;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/** Development aid only (1.106.0), run by {@link WildsDemo}: {@code curios}: the bench and its outline, the cauldron, the hand in the dark, the wings, the compass, the sheet, the violet turf. */
final class CurioDemo {

    private CurioDemo() {
    }

    static void plan() {
        WildsDemo.stage();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            for (BlockPos q : SoulBenchBlock.quarters(WildsDemo.spot.offset(-1, 0, -1))) {
                level.setBlock(q, SoulBench.BLOCK.get().defaultBlockState(), 3);
            }
            for (int i = 0; i < 3; i++) {
                level.setBlock(WildsDemo.spot.offset(5 + 2 * i, 0, 0), OtherSide.MYSTIC_CAULDRON.get().defaultBlockState().setValue(MysticCauldronBlock.STAGE, i), 2);
            }
        });
        server(8, (mc, server, player) -> near(player, 2.2D, 1.6D, 3.2D, 0.5D));
        client(4, (mc, server, player) -> shot(mc, "curio_bench0"));
        client(11, (mc, server, player) -> shot(mc, "curio_bench1"));
        server(8, (mc, server, player) -> {
            player.setGameMode(GameType.CREATIVE);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Vec3 eye = Vec3.atBottomCenterOf(WildsDemo.spot).add(1.4D, 0.0D, 2.2D);
            player.teleportTo(player.serverLevel(), eye.x, eye.y, eye.z, 148.0F, 24.0F);
        });
        client(1, (mc, server, player) -> mc.options.hideGui = false);
        client(8, (mc, server, player) -> shot(mc, "curio_outline"));
        client(1, (mc, server, player) -> mc.options.hideGui = true);
        double[][] looks = {{7.0D, 1.1D, 3.4D, 7.0D}, {5.0D, 1.3D, 1.5D, 5.0D}, {7.0D, 1.6D, 1.3D, 7.0D}, {9.0D, 1.6D, 1.4D, 9.0D}};
        for (int i = 0; i < looks.length; i++) {
            double[] v = looks[i];
            String name = "curio_cauldron" + i;
            server(8, (mc, server, player) -> {
                Vec3 o = Vec3.atBottomCenterOf(WildsDemo.spot);
                view(player, o.add(v[0], v[1], v[2]), o.add(v[3], 0.5D, 0.0D));
            });
            client(4, (mc, server, player) -> shot(mc, name));
        }
        // the wings, from behind, as they are made and roused
        for (int k = 0; k < 2; k++) {
            boolean roused = k == 1;
            server(20, (mc, server, player) -> {
                ItemStack wings = new ItemStack(OtherSide.BAT_WINGS.get());
                if (roused) {
                    wings.set(Curios.ROUSED.get(), true);
                }
                player.setGameMode(GameType.CREATIVE);
                Accessories.of(player).setStackInSlot(Accessories.BACK, wings);
                player.teleportTo(player.serverLevel(), WildsDemo.spot.getX() + 0.5D, WildsDemo.spot.getY(), WildsDemo.spot.getZ() + 6.5D, 20.0F, 6.0F);
            });
            client(6, (mc, server, player) -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            client(3, (mc, server, player) -> shot(mc, "curio_wings" + (roused ? "_roused" : "")));
        }
        client(1, (mc, server, player) -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        // the sheet
        for (int k = 0; k < 4; k++) {
            int n = k;
            client(24, (mc, server, player) -> {
                HollowEarthScreen sheet = mc.screen instanceof HollowEarthScreen open ? open : new HollowEarthScreen();
                if (mc.screen != sheet) {
                    mc.setScreen(sheet);
                }
                if (n == 1 || n == 3) {
                    sheet.deciphered = true;
                } else if (n == 2) {
                    sheet.deciphered = false;
                    sheet.turn(1);
                }
            });
            client(40, (mc, server, player) -> {
            });
            client(3, (mc, server, player) -> shot(mc, "curio_sheet" + n));
        }
        client(5, (mc, server, player) -> mc.setScreen(null));
        // the hand in a dark room, while one looks about
        server(30, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            BlockPos o = WildsDemo.spot.offset(0, 8, -12);
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-4, -1, -4), o.offset(4, 4, 4))) {
                boolean wall = Math.abs(p.getX() - o.getX()) == 4 || Math.abs(p.getZ() - o.getZ()) == 4 || p.getY() == o.getY() - 1 || p.getY() == o.getY() + 4;
                level.setBlock(p, (wall ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState(), 2);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.teleportTo(level, o.getX() + 0.5D, o.getY(), o.getZ() + 0.5D, 0.0F, 10.0F);
        });
        for (int k = 0; k < 16; k++) {
            int n = k;
            client(1, (mc, server, player) -> {
                mc.player.setYRot(mc.player.getYRot() + 9.0F);
                mc.player.setXRot(10.0F + 8.0F * (float) Math.sin(n));
                if (n == 6) {
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }
                if (n > 5 && n % 2 == 1) {
                    shot(mc, String.format(Locale.ROOT, "curio_dark%02d", n));
                }
            });
        }
        // the turf of the violet woods, cut in steps
        client(1, (mc, server, player) -> mc.options.hideGui = true);
        server(20, (mc, server, player) -> {
            ServerLevel land = server.getLevel(Hearthlands.LEVEL) != null ? server.getLevel(Hearthlands.LEVEL) : server.overworld();
            var found = land.findClosestBiome3d(b -> b.is(Hearthlands.VIOLET_BIRCH_FOREST), new BlockPos(0, 70, 0), 6400, 64, 64);
            WildsDemo.spot = found.getFirst();
            player.teleportTo(land, WildsDemo.spot.getX() + 0.5D, 120.0D, WildsDemo.spot.getZ() + 0.5D, 0.0F, 30.0F);
        });
        land();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            WildsDemo.spot = WildsDemo.ground(level, WildsDemo.spot).above(2);
            for (int x = -7; x <= 7; x++) {
                for (int z = -7; z <= 7; z++) {
                    int top = z < -3 ? 2 : z < -1 ? 1 : 0;
                    for (int y = -3; y < 9; y++) {
                        level.setBlock(WildsDemo.spot.offset(x, y, z), (y < top - 1 ? Blocks.DIRT : y < top ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                    }
                }
            }
        });
        double[][] turf = {{0.4D, 1.2D, 1.4D, 1.0D}, {1.6D, 1.9D, 2.6D, 1.0D}};
        for (int i = 0; i < 2; i++) {
            double[] v = turf[i];
            String name = "curio_turf" + i;
            server(12, (mc, server, player) -> view(player, Vec3.atBottomCenterOf(WildsDemo.spot).add(v[0], v[1], v[2]), Vec3.atBottomCenterOf(WildsDemo.spot).add(0.0D, v[3], -2.5D)));
            client(40, (mc, server, player) -> shot(mc, name));
        }
        // the compass turning to its rift
        client(1, (mc, server, player) -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        server(100, (mc, server, player) -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Curios.RIFT_COMPASS.get())));
        for (int k = 0; k < 3; k++) {
            int n = k;
            server(14, (mc, server, player) -> {
                if (n == 0) {
                    var structures = player.serverLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                    var game = player.serverLevel().getChunkSource().getGenerator().findNearestMapStructure(player.serverLevel(), net.minecraft.core.HolderSet.direct(structures.getHolderOrThrow(com.marco.otherside.rift.RiftFinder.RIFT)), player.blockPosition(), 60, false);
                    OtherSide.LOGGER.info("[curio demo] at {} the compass says {}, the game {}", player.blockPosition(), player.getMainHandItem().get(Curios.RIFT.get()), game == null ? null : game.getFirst());
                }
                player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), 20.0F + 120.0F * n, 6.0F);
            });
            client(3, (mc, server, player) -> shot(mc, "curio_compass" + n));
        }
        server(4, (mc, server, player) -> player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND));
        client(3, (mc, server, player) -> shot(mc, "curio_compass_used"));
    }
}
