package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.AncientBladeEntity;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.marco.otherside.entity.StoneSentinelEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only: with {@code -Dotherside.cutsceneDemo=agent|blade|guardian_intro|nightmare_intro} (see {@code ./gradlew runClient -PcutsceneDemo=...})
 * it spawns that boss in front of the player in a singleplayer world, wakes it, saves screenshots through the intro
 * cutscene to {@code run/screenshots} and quits. Never active in normal play.
 */
public final class CutsceneDemo {

    private static final String MODE = System.getProperty("otherside.cutsceneDemo", "");
    private static final int[] SHOTS = {6, 24, 44, 52, 62, 80, 96, 110, 118, 126, 140};
    private static int ticksInWorld;
    private static int sinceWake = -1;

    private CutsceneDemo() {
    }

    public static boolean enabled() {
        return MODE.equals("agent") || MODE.equals("blade") || MODE.equals("guardian_intro") || MODE.equals("nightmare_intro") || MODE.equals("angel_intro");
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        ticksInWorld++;
        if (ticksInWorld == 100) {
            spawn(mc);
            return;
        }
        if (ticksInWorld == 130) {
            wake(mc);
            sinceWake = 0;
            return;
        }
        if (sinceWake < 0) {
            return;
        }
        sinceWake++;
        for (int shot : SHOTS) {
            if (sinceWake == shot) {
                Screenshot.grab(mc.gameDirectory, "cutscene_" + MODE + "_" + String.format("%03d", shot) + ".png",
                        mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[cutscene demo] {}", msg.getString()));
            }
        }
        if (sinceWake == 40) {
            OtherSide.LOGGER.info("[cutscene demo] active={} at tick {}", BossCutscene.isActive(), sinceWake);
        }
        if (sinceWake == 150) {
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                if (boss != null) {
                    boss.discard(); // leave the dev world as it was
                }
            });
        }
        if (sinceWake == 160) {
            OtherSide.LOGGER.info("[cutscene demo] done");
            mc.stop();
        }
    }

    private static net.minecraft.world.entity.Mob boss;

    private static void spawn(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000L);
            // Leftovers of earlier demo runs in this dev world
            for (var old : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(96.0D),
                    e -> e instanceof AncientBladeEntity || e instanceof AgentB75Entity || e instanceof com.marco.otherside.entity.AgentDroneEntity
                            || e instanceof StoneSentinelEntity || e instanceof BoneNightmareEntity
                            || e instanceof com.marco.otherside.entity.LittleAngelEntity)) {
                old.discard();
            }
            Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(8.0D));
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(ahead.x), (int) Math.floor(ahead.z));
            if (MODE.equals("angel_intro")) {
                // called down from the sky, as with the Celestial Feather (it starts coming down at once)
                boss = com.marco.otherside.entity.LittleAngelEntity.summon(level, ahead, player);
                return;
            }
            boss = switch (MODE) {
                case "blade" -> OtherSide.ANCIENT_BLADE.get().create(level);
                case "guardian_intro" -> OtherSide.STONE_SENTINEL.get().create(level);
                case "nightmare_intro" -> OtherSide.BONE_NIGHTMARE.get().create(level);
                default -> OtherSide.AGENT_B75.get().create(level);
            };
            boss.moveTo(Math.floor(ahead.x) + 0.5D, y, Math.floor(ahead.z) + 0.5D, player.getYRot() + 180.0F, 0.0F);
            level.addFreshEntity(boss);
            OtherSide.LOGGER.info("[cutscene demo] spawned {} at {} {} {}", MODE, ahead.x, y, ahead.z);
        });
    }

    private static void wake(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (boss instanceof AncientBladeEntity blade) {
                blade.awaken(player);
            } else if (boss instanceof AgentB75Entity agent) {
                agent.wakeUp(player);
            } else if (boss instanceof StoneSentinelEntity guardian) {
                guardian.wakeUp(player);
            } else if (boss instanceof BoneNightmareEntity nightmare) {
                nightmare.wakeUp(player);
            }
        });
    }
}
