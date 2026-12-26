package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.WhaleEffects;
import com.marco.otherside.whale.HumpbackWhaleEntity;
import com.marco.otherside.whale.WhaleBack;
import com.marco.otherside.whale.WhalePose;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only (1.92.0). {@code ./gradlew runClient -PcutsceneDemo=whale}: finds an ocean, puts a whale in it and
 * takes pictures of her from the sides of the reference sheet, swimming, coming up, blowing, with the player walking on her
 * back (and logs whether they stay on), going down, and in the Spirit Dimension. {@code whalewater}: only her coming up; {@code whaleride}: only the walk on her back. Then quits.
 */
public final class WhaleDemo {

    private static int ticks;
    private static int step;
    private static int wait;
    private static volatile BlockPos sea;
    private static volatile HumpbackWhaleEntity whale;
    private static int serial;
    private static boolean walking;
    private static boolean wasOn;
    private static double worst;
    private static double jerk;
    private static Vec3 last;

    private WhaleDemo() {
    }

    private static String demo() {
        return System.getProperty("otherside.cutsceneDemo", "");
    }

    public static boolean enabled() {
        return demo().startsWith("whale");
    }

    private interface Act {
        void run(Minecraft mc, MinecraftServer server, ServerPlayer player);
    }

    private record Step(int after, boolean onServer, Act act) {
    }

    private static final java.util.List<Step> STEPS = new java.util.ArrayList<>();

    private static void server(int after, Act act) {
        STEPS.add(new Step(after, true, act));
    }

    private static void client(int after, Act act) {
        STEPS.add(new Step(after, false, act));
    }

    /** The camera beside her: {@code fore} blocks ahead of her middle, {@code side} to her right, {@code up} over the surface. */
    private static void from(ServerPlayer player, double fore, double side, double up, double lookFore, double lookUp) {
        double r = Math.toRadians(whale.getYRot());
        Vec3 ahead = new Vec3(-Math.sin(r), 0.0D, Math.cos(r));
        Vec3 right = new Vec3(-Math.cos(r), 0.0D, -Math.sin(r));
        Vec3 middle = new Vec3(whale.getX(), whale.level().getSeaLevel() - 0.1D, whale.getZ());
        view(player, (ServerLevel) whale.level(), middle.add(ahead.scale(fore)).add(right.scale(side)).add(0.0D, up, 0.0D),
                middle.add(ahead.scale(lookFore)).add(0.0D, lookUp, 0.0D));
    }

    private static void spawn(MinecraftServer server, ServerLevel level, double y, boolean still) {
        if (whale != null) {
            whale.discard();
        }
        whale = OtherSide.HUMPBACK_WHALE.get().create(level);
        whale.moveTo(sea.getX() + 0.5D, y, sea.getZ() + 0.5D, 0.0F, 0.0F);
        whale.setNoAi(still);
        whale.setPersistenceRequired();
        level.addFreshEntity(whale);
        whale.head(90.0F);
    }

    private static void plan() {
        boolean water = demo().equals("whalewater");
        boolean ride = demo().equals("whaleride");
        client(20, (mc, server, player) -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
        });
        server(20, (mc, server, player) -> {
            ServerLevel level = server.overworld();
            level.setDayTime(3000L);
            level.setWeatherParameters(12000, 0, false, false);
            player.setGameMode(GameType.SPECTATOR);
            var found = level.findClosestBiome3d(b -> b.is(BiomeTags.IS_DEEP_OCEAN) && !b.is(net.minecraft.world.level.biome.Biomes.DEEP_FROZEN_OCEAN),
                    player.blockPosition(), 9600, 64, 64);
            sea = (found == null ? player.blockPosition() : found.getFirst()).atY(level.getSeaLevel() - 1);
            OtherSide.LOGGER.info("[whale demo] the sea at {}", sea);
            player.teleportTo(level, sea.getX() + 0.5D, sea.getY() + 8.0D, sea.getZ() + 0.5D, 0.0F, 30.0F);
        });
        client(200, (mc, server, player) -> {
        });
        server(5, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            // to open, deep water
            search:
            for (int r = 0; r < 90; r += 8) {
                for (int a = 0; a < 360; a += 30) {
                    BlockPos at = sea.offset((int) (Math.cos(Math.toRadians(a)) * r), 0, (int) (Math.sin(Math.toRadians(a)) * r));
                    if (HumpbackWhaleEntity.roomy(level, at.below(8)) && HumpbackWhaleEntity.roomy(level, at.offset(-24, -8, 0))) {
                        sea = at;
                        break search;
                    }
                }
            }
            OtherSide.LOGGER.info("[whale demo] deep water at {}: {}", sea, HumpbackWhaleEntity.roomy(level, sea.below(8)));
            OtherSide.LOGGER.info("[whale demo] her spawn rules there: {}", HumpbackWhaleEntity.checkWhaleSpawnRules(OtherSide.HUMPBACK_WHALE.get(), level,
                    net.minecraft.world.entity.MobSpawnType.NATURAL, sea.below(8), level.random));
            for (HumpbackWhaleEntity other : WhaleBack.in(level)) {
                OtherSide.LOGGER.info("[whale demo] one that spawned by herself: {}, {} blocks off", other.blockPosition(), (int) Math.sqrt(other.blockPosition().distSqr(sea)));
            }
        });
        if (!water && !ride) {
            // still, over the water, as on the sheet
            server(40, (mc, server, player) -> spawn(server, server.overworld(), sea.getY() + 12.0D, true));
            double[][] views = {{0.0D, -17.0D, 13.5D}, {13.0D, -13.0D, 19.0D}, {17.0D, 0.01D, 13.8D}, {0.0D, 0.01D, 30.0D}, {-14.0D, 12.0D, 18.0D}, {9.0D, -9.0D, 7.0D}, {8.0D, -5.0D, 14.0D}};
            for (int i = 0; i < views.length; i++) {
                double[] v = views[i];
                String name = "whale_0" + i + "_sheet";
                boolean near = i == 6;
                server(12, (mc, server, player) -> from(player, v[0], v[1], v[2], near ? 5.0D : 0.0D, 13.4D));
                client(2, (mc, server, player) -> shot(mc, name));
            }
        }
        // under water, and up
        server(60, (mc, server, player) -> {
            spawn(server, server.overworld(), sea.getY() - 11.0D, false);
            from(player, -4.0D, -13.0D, -7.0D, 1.0D, -8.5D);
        });
        client(1, (mc, server, player) -> shot(mc, "whale_10_under"));
        server(20, (mc, server, player) -> {
            whale.go(HumpbackWhaleEntity.RISE);
            from(player, 13.0D, -13.0D, 3.2D, 8.0D, 0.6D);
        });
        for (int i = 0; i < (ride ? 0 : 26); i++) {
            client(5, (mc, server, player) -> {
                HumpbackWhaleEntity here = mine(mc);
                if (here != null) {
                    WhalePose pose = here.settled();
                    OtherSide.LOGGER.info("[whale demo] rising {}: mode {} pitch {} nose {} back {} wet {}", serial, here.getMode(), f(here.getPitch(1.0F)),
                            f(pose.at(WhalePose.HEAD, 0, 13, -38).y - here.level().getSeaLevel()), f(pose.at(WhalePose.TRUNK, 0, 15, 0).y - here.level().getSeaLevel()),
                            f(WhaleEffects.wet(here, 0.0D)));
                }
                shot(mc, String.format(java.util.Locale.ROOT, "whale_11_rise_%02d", serial++));
            });
        }
        if (ride) {
            server(150, (mc, server, player) -> {
            });
        }
        server(8, (mc, server, player) -> from(player, 3.0D, -7.5D, 2.6D, 1.0D, 0.0D));
        client(4, (mc, server, player) -> shot(mc, "whale_12_flank"));
        server(8, (mc, server, player) -> from(player, 10.0D, -4.0D, 3.0D, 2.0D, 0.2D));
        client(4, (mc, server, player) -> shot(mc, "whale_12_front"));
        for (int i = 0; i < (ride ? 0 : 5); i++) {
            int n = i;
            server(26, (mc, server, player) -> from(player, 4.0D, -10.0D, 3.6D, 3.0D, 1.4D));
            client(2, (mc, server, player) -> shot(mc, "whale_13_blow_" + n));
        }
        if (!water) {
            // on her back
            server(20, (mc, server, player) -> {
                player.setGameMode(GameType.SURVIVAL);
                Vec3 at = whale.settled().at(WhalePose.TRUNK, 0.0D, 15.0D, 6.0D);
                player.teleportTo(player.serverLevel(), at.x, at.y + 0.6D, at.z, whale.getYRot(), 14.0F);
                OtherSide.LOGGER.info("[whale demo] set down on her");
            });
            client(100, (mc, server, player) -> {
                walking = true;
                worst = 0.0D;
                jerk = 0.0D;
                last = null;
            });
            client(3, (mc, server, player) -> shot(mc, "whale_20_standing"));
            client(30, (mc, server, player) -> mc.options.keyUp.setDown(true));
            client(3, (mc, server, player) -> shot(mc, "whale_21_walking"));
            client(20, (mc, server, player) -> {
                mc.options.keyUp.setDown(false);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            client(3, (mc, server, player) -> shot(mc, "whale_22_third"));
            client(12, (mc, server, player) -> {
                // back along her, not over her side: she has turned meanwhile
                mc.player.setYRot(mine(mc).getYRot() + 180.0F);
                mc.options.keyUp.setDown(true);
                mc.options.keyJump.setDown(true);
            });
            client(34, (mc, server, player) -> mc.options.keyJump.setDown(false));
            client(3, (mc, server, player) -> {
                mc.options.keyUp.setDown(false);
                shot(mc, "whale_23_aft");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            });
            client(200, (mc, server, player) -> {
            });
            client(5, (mc, server, player) -> {
                walking = false;
                OtherSide.LOGGER.info("[whale demo] still on her: {} (server: {}), mode {}, furthest off her back {}, greatest jerk {}", WhaleBack.on(mc.player) != null,
                        WhaleBack.on(player) != null, mine(mc) == null ? -1 : mine(mc).getMode(), f(worst), f(jerk));
                shot(mc, "whale_24_later");
            });
        }
        if (!water && !ride) {
            // down
            server(10, (mc, server, player) -> {
                from(player, -12.0D, -12.0D, 3.6D, -3.0D, 0.6D);
                whale.go(HumpbackWhaleEntity.DIVE);
            });
            for (int i = 0; i < 12; i++) {
                int n = i;
                client(9, (mc, server, player) -> shot(mc, String.format(java.util.Locale.ROOT, "whale_30_dive_%02d", n)));
            }
            // the other world
            server(200, (mc, server, player) -> {
                ServerLevel spirit = server.getLevel(SpiritDimension.SPIRIT);
                view(player, spirit, new Vec3(sea.getX() - 12.0D, sea.getY() + 5.0D, sea.getZ() - 11.0D), Vec3.atCenterOf(sea));
            });
            server(60, (mc, server, player) -> {
                spawn(server, player.serverLevel(), sea.getY() - 8.0D, false);
                whale.go(HumpbackWhaleEntity.RISE);
                OtherSide.LOGGER.info("[whale demo] in {}: sea {}, spawn rules {}", player.level().dimension().location(), player.level().getSeaLevel(),
                        HumpbackWhaleEntity.checkWhaleSpawnRules(OtherSide.HUMPBACK_WHALE.get(), player.level(), net.minecraft.world.entity.MobSpawnType.COMMAND,
                                sea.below(8), player.getRandom()));
            });
            for (int i = 0; i < 5; i++) {
                int n = i;
                server(16, (mc, server, player) -> from(player, 9.0D, -8.0D, 3.6D, 3.0D, 0.0D));
                client(2, (mc, server, player) -> shot(mc, "whale_40_spirit_" + n));
            }
        }
        client(5, (mc, server, player) -> OtherSide.LOGGER.info("[whale demo] surfacings {}, spouts {}", WhaleEffects.surfacings, WhaleEffects.spouts));
    }

    private static HumpbackWhaleEntity mine(Minecraft mc) {
        for (HumpbackWhaleEntity w : WhaleBack.in(mc.level)) {
            if (whale != null && w.getId() == whale.getId()) {
                return w;
            }
        }
        return null;
    }

    private static String f(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.player == null || server == null || ++ticks < 40) {
            return;
        }
        if (STEPS.isEmpty()) {
            plan();
        }
        if (walking && mine(mc) != null) {
            // where they are on her, tick by tick: it should change only by their own steps
            var in = mine(mc).settled().in(WhalePose.TRUNK, mc.player.position());
            Vec3 now = new Vec3(in.x, in.y, in.z).scale(WhalePose.UNIT);
            worst = Math.max(worst, 15.0D * WhalePose.UNIT - now.y);
            if (last != null) {
                jerk = Math.max(jerk, now.subtract(last).horizontalDistance());
            }
            last = now;
            boolean on = WhaleBack.on(mc.player) != null;
            if (on != wasOn) {
                OtherSide.LOGGER.info("[whale demo] {} her at {} (units on her trunk: + is aft)", on ? "on" : "OFF", String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", in.x, in.y, in.z));
                wasOn = on;
            }
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (step >= STEPS.size()) {
            mc.stop();
            return;
        }
        Step s = STEPS.get(step++);
        wait = s.after();
        UUID uuid = mc.player.getUUID();
        if (s.onServer()) {
            server.execute(() -> s.act().run(mc, server, server.getPlayerList().getPlayer(uuid)));
        } else {
            s.act().run(mc, server, server.getPlayerList().getPlayer(uuid));
        }
    }

    private static void view(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 at) {
        if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
        }
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {
        });
    }
}
