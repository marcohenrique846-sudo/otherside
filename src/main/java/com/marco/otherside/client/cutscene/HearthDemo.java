package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.hearth.village.Village;
import com.marco.otherside.hearth.village.VillagePlan;
import com.marco.otherside.hearth.village.Villages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=hearth}, 1.86.0): the Hearthlands' first village grown
 * to its last level, seen from the air, from its streets by day and by night, a villager up close, and the Violet Birch
 * Forest ({@code run/screenshots/hearth_*.png}).
 */
public final class HearthDemo {

    private static int ticks;
    private static BlockPos forest;
    private static BlockPos gallery;
    private static com.marco.otherside.hearth.entity.HearthVillagerEntity talker;

    private HearthDemo() {
    }

    public static boolean enabled() {
        String demo = System.getProperty("otherside.cutsceneDemo", "");
        return "hearth".equals(demo) || HOUSES;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        ticks++;
        if (ticks == 149 && village(server) == null) {
            ticks--; // waits for the first village to be founded and built to its age
            return;
        }
        if (HOUSES && ticks == 151) {
            ticks = 3129; // (only the gallery, its buildings cut open storey by storey)
        }
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                server.overworld().setDayTime(5000L);
                // (1.104.0: the villages are far from where one arrives: over to the nearest)
                ServerLevel land = Hearthlands.level(server);
                BlockPos at = Villages.firstSite(land).orElseThrow();
                Villages.prepareNear(land, at.getX(), at.getZ());
                player.teleportTo(land, at.getX() + 0.5D, 150.0D, at.getZ() + 74.5D, 180.0F, 5.0F);
            });
            case 40 -> mc.options.hideGui = true;
            case 150 -> air(server, uuid, 72, 58, 96);
            case 300 -> shot(mc, "hearth_young");
            case 305 -> server.execute(() -> {
                // a level more: the builder sets to work
                Village v = village(server);
                if (v != null) {
                    v.growth = VillagePlan.LEVEL_DAYS[Math.min(VillagePlan.MAX_LEVEL, v.level() + 1)] + 0.2D;
                }
            });
            case 1000 -> near(server, uuid, com.marco.otherside.hearth.entity.HearthBuilderEntity.class, -3.0D, 2.5D);
            case 1045 -> shot(mc, "hearth_builder");
            case 1050 -> near(server, uuid, com.marco.otherside.hearth.entity.HearthBuilderEntity.class, 0.8D, -3.5D);
            case 1093 -> shot(mc, "hearth_builder2");
            case 1100 -> server.execute(() -> {
                Village v = village(server);
                if (v != null) {
                    v.growth = VillagePlan.LEVEL_DAYS[VillagePlan.MAX_LEVEL] + 1.0D;
                    long t0 = System.currentTimeMillis();
                    v.finishAll(Hearthlands.level(server));
                    OtherSide.LOGGER.info("[hearth demo] {} built to level {} in {} ms ({} buildings)", v.name, v.level(),
                            System.currentTimeMillis() - t0, v.buildings());
                    ServerLevel hl = Hearthlands.level(server);
                    StringBuilder sb = new StringBuilder();
                    for (int along = 10; along <= 90; along += 4) {
                        int x = v.center.getX();
                        int z = v.center.getZ() + along;
                        sb.append(String.format(" %d:r%d/l%d/R%d/g%.1f", along, Village.groundY(hl, x, z), Village.groundY(hl, x - 8, z),
                                Village.groundY(hl, x + 8, z), v.gradeHere(along == 0 ? 0 : 0, along)));
                    }
                    OtherSide.LOGGER.info("[hearth demo] south road (centre y {}, graded {}):{}", v.center.getY(), v.graded, sb);
                }
            });
            case 1300 -> air(server, uuid, 72, 58, 96);
            case 1460 -> shot(mc, "hearth_air");
            case 1465 -> air(server, uuid, -80, 40, -70);
            case 1600 -> shot(mc, "hearth_air2");
            case 1605 -> street(server, uuid, 0, 3.2D, 52, 0, 4, 0);
            case 1720 -> shot(mc, "hearth_street");
            case 1725 -> street(server, uuid, 33, 3.5D, 9, 33, 4.0D, 22);
            case 1840 -> shot(mc, "hearth_house");
            case 1845 -> street(server, uuid, -6, 2.6D, 4, 0, 1.6D, 0);
            case 1960 -> shot(mc, "hearth_plaza");
            case 1980 -> near(server, uuid, com.marco.otherside.hearth.entity.HearthGuardEntity.class, 2.8D, 1.0D);
            case 2040 -> shot(mc, "hearth_guard");
            case 2065 -> server.execute(() -> server.overworld().setDayTime(18000L));
            case 2070 -> street(server, uuid, 0, 3.2D, 52, 0, 4, 0);
            case 2200 -> shot(mc, "hearth_night");
            case 2205 -> air(server, uuid, 0, 30, 92);
            case 2330 -> shot(mc, "hearth_wall_night");
            case 2335 -> server.execute(() -> {
                server.overworld().setDayTime(5000L);
                ServerLevel level = Hearthlands.level(server);
                var found = level.findClosestBiome3d(b -> b.is(Hearthlands.VIOLET_BIRCH_FOREST), new BlockPos(0, 80, 0), 3000, 32, 64);
                forest = found == null ? null : found.getFirst();
                OtherSide.LOGGER.info("[hearth demo] violet forest at {}", forest);
                if (forest != null) {
                    level.getChunk(forest.getX() >> 4, forest.getZ() >> 4);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, forest);
                    view(server, uuid, new Vec3(top.getX() + 30.5D, top.getY() + 14, top.getZ() + 30.5D), Vec3.atCenterOf(top));
                }
            });
            case 2600 -> shot(mc, "hearth_forest");
            case 2605 -> server.execute(() -> {
                if (forest != null) {
                    ServerLevel level = Hearthlands.level(server);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, forest.offset(6, 0, 6));
                    view(server, uuid, new Vec3(top.getX() + 0.5D, top.getY() + 1.7D, top.getZ() + 0.5D),
                            new Vec3(top.getX() + 20.5D, top.getY() + 12, top.getZ() - 10.5D));
                }
            });
            case 2760 -> shot(mc, "hearth_forest_floor");
            case 2765 -> mc.options.hideGui = false;
            case 2770 -> server.execute(() -> {
                // 1.88.0: the merchant's panel (looking at a villager)
                Village v = village(server);
                ServerLevel level = Hearthlands.level(server);
                if (v == null) {
                    return;
                }
                var list = new java.util.ArrayList<>(level.getEntitiesOfClass(com.marco.otherside.hearth.entity.HearthVillagerEntity.class,
                        new net.minecraft.world.phys.AABB(v.center).inflate(60, 30, 60)));
                list.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(Vec3.atCenterOf(v.center))));
                if (list.isEmpty()) {
                    return;
                }
                var e = list.get(0);
                e.setNoAi(true);
                talker = e;
                Vec3 look = Vec3.directionFromRotation(0.0F, e.getYRot());
                view(server, uuid, e.position().add(look.scale(2.6D)).add(0.0D, 1.62D, 0.0D), e.position().add(0.0D, 1.4D, 0.0D));
            });
            case 2850 -> shot(mc, "hearth_talk");
            case 2852 -> {
                // 1.89.0: the trading window with the merchant's panel (they speak only here)
                if (talker != null && mc.player != null) {
                    var client = mc.level.getEntity(talker.getId());
                    if (client instanceof com.marco.otherside.hearth.entity.HearthVillagerEntity cv) {
                        mc.setScreen(new com.marco.otherside.client.hearth.HearthTalk.TradeScreen(
                                new net.minecraft.world.inventory.MerchantMenu(0, mc.player.getInventory()), mc.player.getInventory(),
                                net.minecraft.network.chat.Component.literal(cv.villagerName()), cv));
                    }
                }
            }
            case 2880 -> shot(mc, "hearth_trade_open");
            case 2930 -> shot(mc, "hearth_trade");
            case 2995 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    // 1.89.0: rising out of the light, on the plaza
                    Village v = village(server);
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = Hearthlands.level(server);
                    if (v != null && player != null) {
                        int gx = v.center.getX() + 6;
                        int gz = v.center.getZ() - 6;
                        int gy = Village.groundY(level, gx, gz) + 1;
                        player.getAbilities().flying = false;
                        player.onUpdateAbilities();
                        player.teleportTo(level, gx + 0.5D, gy, gz + 0.5D, 135.0F, 10.0F);
                    }
                });
            }
            case 3005 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    com.marco.otherside.hearth.HearthGate.rise(player);
                }
            });
            case 3030 -> shot(mc, "hearth_rise_1");
            case 3065 -> shot(mc, "hearth_rise_2");
            case 3090 -> shot(mc, "hearth_rise_3");
            case 3100 -> shot(mc, "hearth_rise_4");
            case 3130 -> {
                mc.options.hideGui = true;
                server.execute(() -> {
                    if (talker != null) {
                        talker.setNoAi(false);
                    }
                    Village v = village(server);
                    ServerLevel level = Hearthlands.level(server);
                    if (v != null) {
                        gallery = v.center.offset(0, 70, 260);
                        Village.gallery(level, gallery, v.style);
                    }
                });
            }
            default -> {
                // 1.88.0: the gallery, a row a shot
                int row = (ticks - 3200) / 60;
                if (HOUSES && ticks >= 3200 && gallery != null) {
                    houses(mc, server, uuid);
                } else if (ticks >= 3200 && gallery != null && row < Village.GALLERY.size()) {
                    if ((ticks - 3200) % 60 == 0) {
                        int r = row;
                        server.execute(() -> view(server, uuid, new Vec3(gallery.getX() + 39.5D, gallery.getY() + 14, gallery.getZ() + r * 40 - 28.0D),
                                new Vec3(gallery.getX() + 39.5D, gallery.getY() + 5, gallery.getZ() + r * 40 + 6.0D)));
                    } else if ((ticks - 3200) % 60 == 55) {
                        shot(mc, "hearth_gallery_" + row + "_" + Village.GALLERY.get(row).getKey().name().toLowerCase());
                    }
                } else if (ticks >= 3200 && (gallery == null || row >= Village.GALLERY.size())) {
                    mc.stop();
                }
            }
        }
        if (ticks > 200 && ticks < 2100 && ticks % 40 == 0) {
            server.execute(() -> {
                Village v = village(server);
                if (v != null) {
                    v.nextVillager = 0;
                    v.nextGuard = 0;
                }
            });
        }
    }

    /** The camera before the nearest {@code type} to the village's centre: {@code ahead} in front, {@code side} aside. */
    private static void near(MinecraftServer server, UUID uuid, Class<? extends net.minecraft.world.entity.Mob> type, double ahead, double side) {
        server.execute(() -> {
            Village v = village(server);
            ServerLevel level = Hearthlands.level(server);
            if (v == null || level == null) {
                return;
            }
            var list = new java.util.ArrayList<>(level.getEntitiesOfClass(type, new net.minecraft.world.phys.AABB(v.center).inflate(90, 40, 90)));
            list.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(Vec3.atCenterOf(v.center))));
            if (list.isEmpty()) {
                OtherSide.LOGGER.info("[hearth demo] no {} found", type.getSimpleName());
                return;
            }
            var e = list.get(0);
            Vec3 look = Vec3.directionFromRotation(0.0F, e.getYRot());
            Vec3 across = new Vec3(-look.z, 0.0D, look.x);
            Vec3 at = e.position().add(0.0D, 1.1D, 0.0D);
            Vec3 eye = at.add(look.scale(ahead)).add(across.scale(side)).add(0.0D, 1.2D, 0.0D);
            OtherSide.LOGGER.info("[hearth demo] {} at {}", type.getSimpleName(), e.blockPosition());
            view(server, uuid, eye, at);
        });
    }

    private static Village village(MinecraftServer server) {
        ServerLevel level = Hearthlands.level(server);
        return level == null ? null : Villages.get(level).nearest(Villages.firstSite(level).orElse(BlockPos.ZERO), 100);
    }

    private static void air(MinecraftServer server, UUID uuid, int dx, int dy, int dz) {
        server.execute(() -> {
            Village v = village(server);
            BlockPos c = v == null ? BlockPos.ZERO.atY(80) : v.center;
            view(server, uuid, new Vec3(c.getX() + dx + 0.5D, c.getY() + dy, c.getZ() + dz + 0.5D), Vec3.atCenterOf(c));
        });
    }

    private static void street(MinecraftServer server, UUID uuid, int ex, double ey, int ez, double ax, double ay, double az) {
        server.execute(() -> {
            Village v = village(server);
            BlockPos c = v == null ? BlockPos.ZERO.atY(80) : v.center;
            ServerLevel level = Hearthlands.level(server);
            int ground = Village.groundY(level, c.getX() + ex, c.getZ() + ez);
            view(server, uuid, new Vec3(c.getX() + ex + 0.5D, ground + ey, c.getZ() + ez + 0.5D),
                    new Vec3(c.getX() + ax + 0.5D, c.getY() + ay, c.getZ() + az + 0.5D));
        });
    }

    private static final boolean HOUSES = "houses".equals(System.getProperty("otherside.cutsceneDemo", ""));

    /** 1.95.0 ({@code -PcutsceneDemo=houses}): the two highest levels of each building whole, then the upper storey and the ground floor laid open. */
    private static void houses(Minecraft mc, MinecraftServer server, UUID uuid) {
        int t = ticks - 3700; // (the land has to load first)
        if (t < 0) {
            if (t == -400) {
                server.execute(() -> view(server, uuid, Vec3.atLowerCornerOf(gallery.offset(40, 24, 0)), Vec3.atLowerCornerOf(gallery.offset(40, 0, 60))));
            }
            return;
        }
        int row = t / 90;
        if (row >= Village.GALLERY.size()) {
            mc.stop();
            return;
        }
        var kind = Village.GALLERY.get(row).getKey();
        int step = t % 90 / 30;
        int left = (Math.max(kind.maxTier, 2) - 2) * 26;
        if (t % 30 == 0) {
            server.execute(() -> {
                ServerLevel level = Hearthlands.level(server);
                BlockPos at = gallery.offset(left, 0, row * 40);
                if (step > 0) {
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, step == 1 ? 9 : 4, -4), at.offset(48, 48, 30))) {
                        if (!level.getBlockState(p).isAir()) {
                            level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
                }
                Vec3 mid = new Vec3(at.getX() + 21.0D, at.getY() + 4, at.getZ() + 8.0D);
                view(server, uuid, step == 0 ? mid.add(4, 12, -31) : mid.add(0, 18, -7), mid);
            });
        } else if (t % 30 == 27) {
            shot(mc, "houses_%02d_%s_%d".formatted(row, kind.name().toLowerCase(), step));
        }
    }

    private static void view(MinecraftServer server, UUID uuid, Vec3 eye, Vec3 at) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player == null) {
            return;
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        ServerLevel level = Hearthlands.level(server);
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[hearth demo] {}", msg.getString()));
    }
}
