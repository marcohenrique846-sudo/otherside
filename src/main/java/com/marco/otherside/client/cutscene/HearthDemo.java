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

    private HearthDemo() {
    }

    public static boolean enabled() {
        return "hearth".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                server.overworld().setDayTime(5000L);
                Hearthlands.travel(player);
            });
            case 40 -> mc.options.hideGui = true;
            case 200 -> server.execute(() -> {
                Village v = village(server);
                if (v != null) {
                    v.growth = VillagePlan.LEVEL_DAYS[VillagePlan.MAX_LEVEL] + 1.0D;
                    long t0 = System.currentTimeMillis();
                    v.finishAll(server.getLevel(Hearthlands.LEVEL));
                    OtherSide.LOGGER.info("[hearth demo] {} built to level {} in {} ms ({} buildings)", v.name, v.level(),
                            System.currentTimeMillis() - t0, v.buildings());
                }
            });
            case 400 -> air(server, uuid, 72, 58, 96);
            case 560 -> shot(mc, "hearth_air");
            case 565 -> air(server, uuid, -80, 40, -70);
            case 700 -> shot(mc, "hearth_air2");
            case 705 -> street(server, uuid, 0, 3.2D, 52, 0, 4, 0);
            case 820 -> shot(mc, "hearth_street");
            case 825 -> street(server, uuid, 33, 3.5D, 9, 33, 4.0D, 22);
            case 940 -> shot(mc, "hearth_house");
            case 945 -> street(server, uuid, -6, 2.6D, 4, 0, 1.6D, 0);
            case 1060 -> shot(mc, "hearth_plaza");
            case 1065 -> server.execute(() -> server.overworld().setDayTime(18000L));
            case 1070 -> street(server, uuid, 0, 3.2D, 52, 0, 4, 0);
            case 1200 -> shot(mc, "hearth_night");
            case 1205 -> air(server, uuid, 0, 30, 92);
            case 1330 -> shot(mc, "hearth_wall_night");
            case 1335 -> server.execute(() -> {
                server.overworld().setDayTime(5000L);
                ServerLevel level = server.getLevel(Hearthlands.LEVEL);
                var found = level.findClosestBiome3d(b -> b.is(Hearthlands.VIOLET_BIRCH_FOREST), new BlockPos(0, 80, 0), 3000, 32, 64);
                forest = found == null ? null : found.getFirst();
                OtherSide.LOGGER.info("[hearth demo] violet forest at {}", forest);
                if (forest != null) {
                    level.getChunk(forest.getX() >> 4, forest.getZ() >> 4);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, forest);
                    view(server, uuid, new Vec3(top.getX() + 30.5D, top.getY() + 14, top.getZ() + 30.5D), Vec3.atCenterOf(top));
                }
            });
            case 1600 -> shot(mc, "hearth_forest");
            case 1605 -> server.execute(() -> {
                if (forest != null) {
                    ServerLevel level = server.getLevel(Hearthlands.LEVEL);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, forest.offset(6, 0, 6));
                    view(server, uuid, new Vec3(top.getX() + 0.5D, top.getY() + 1.7D, top.getZ() + 0.5D),
                            new Vec3(top.getX() + 20.5D, top.getY() + 12, top.getZ() - 10.5D));
                }
            });
            case 1760 -> shot(mc, "hearth_forest_floor");
            case 1780 -> mc.stop();
            default -> {
            }
        }
        if (ticks > 200 && ticks < 1100 && ticks % 40 == 0) {
            server.execute(() -> {
                Village v = village(server);
                if (v != null) {
                    v.nextVillager = 0;
                    v.nextGuard = 0;
                }
            });
        }
    }

    private static Village village(MinecraftServer server) {
        ServerLevel level = server.getLevel(Hearthlands.LEVEL);
        return level == null ? null : Villages.get(level).nearest(BlockPos.ZERO, 300);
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
            ServerLevel level = server.getLevel(Hearthlands.LEVEL);
            int ground = Village.groundY(level, c.getX() + ex, c.getZ() + ez);
            view(server, uuid, new Vec3(c.getX() + ex + 0.5D, ground + ey, c.getZ() + ez + 0.5D),
                    new Vec3(c.getX() + ax + 0.5D, c.getY() + ay, c.getZ() + az + 0.5D));
        });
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
        ServerLevel level = server.getLevel(Hearthlands.LEVEL);
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[hearth demo] {}", msg.getString()));
    }
}
