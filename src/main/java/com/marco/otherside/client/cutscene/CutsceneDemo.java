package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.AncientBladeEntity;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.marco.otherside.entity.StoneSentinelEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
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
    /** The Agent B-75 goes on: its title slamming in and moving up to its health bar, worn out, sitting back down. */
    private static final int[] AGENT_SHOTS = {66, 74, 104, 112, 135, 175, 200, 262, 300};
    private static final int AGENT_TIRED = 145;
    private static final int AGENT_SIT = 245;
    private static final int AGENT_END = 320;
    /** The Ancestral Sword goes on: its title slashed in two and rejoining, then its health bar struck twice. */
    private static final int[] BLADE_SHOTS = {50, 60, 62, 64, 67, 71, 80, 104, 125, 132, 136, 150, 172, 176, 200};
    private static final int[] BLADE_HITS = {130, 170};
    private static final int BLADE_END = 210;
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
        if (ticksInWorld == 40 && mc.player.isDeadOrDying()) {
            mc.player.respawn(); // a dev world saved with its player dead
            mc.setScreen(null);
        }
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
        boolean agent = MODE.equals("agent");
        boolean blade = MODE.equals("blade");
        for (int shot : agent ? AGENT_SHOTS : blade ? BLADE_SHOTS : SHOTS) {
            if (sinceWake == shot) {
                Screenshot.grab(mc.gameDirectory, "cutscene_" + MODE + "_" + String.format("%03d", shot) + ".png",
                        mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[cutscene demo] {}", msg.getString()));
            }
        }
        if (sinceWake == 40) {
            OtherSide.LOGGER.info("[cutscene demo] active={} at tick {}", BossCutscene.isActive(), sinceWake);
        }
        if (agent && sinceWake == AGENT_TIRED - 10) {
            // stand in front of it, a few blocks off, looking at it
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null && boss != null) {
                    boss.setYRot(0.0F);
                    boss.yBodyRot = 0.0F;
                    boss.yHeadRot = 0.0F;
                    Vec3 eye = boss.position().add(2.0D, 1.0D, 11.0D);
                    Vec3 d = boss.position().add(0.0D, 1.4D, 0.0D).subtract(eye.add(0.0D, player.getEyeHeight(), 0.0D));
                    float yaw = (float) (Math.atan2(d.z, d.x) * 180.0D / Math.PI) - 90.0F;
                    float pitch = (float) -(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0D / Math.PI);
                    player.teleportTo(player.serverLevel(), eye.x, eye.y, eye.z, yaw, pitch);
                }
            });
        }
        if (agent && sinceWake > AGENT_TIRED - 10 && sinceWake < AGENT_END) {
            // facing the camera
            mc.getSingleplayerServer().execute(() -> {
                if (boss != null) {
                    boss.setYRot(0.0F);
                    boss.yBodyRot = 0.0F;
                    boss.yHeadRot = 0.0F;
                }
            });
        }
        if (agent && (sinceWake == AGENT_TIRED || sinceWake == AGENT_SIT)) {
            boolean tired = sinceWake == AGENT_TIRED;
            mc.getSingleplayerServer().execute(() -> {
                if (boss instanceof AgentB75Entity b75) {
                    if (tired) {
                        b75.forceTired();
                    } else {
                        b75.forceSitDown();
                    }
                }
            });
        }
        for (int hit : BLADE_HITS) {
            if (blade && sinceWake == hit) {
                mc.getSingleplayerServer().execute(() -> {
                    if (boss != null) {
                        boss.setHealth(boss.getHealth() * 0.7F);
                    }
                });
            }
        }
        int end = agent ? AGENT_END : blade ? BLADE_END : 150;
        if (sinceWake == end) {
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                if (boss != null) {
                    boss.discard(); // leave the dev world as it was
                }
            });
        }
        if (sinceWake == end + 10) {
            OtherSide.LOGGER.info("[cutscene demo] done");
            mc.stop();
        }
    }

    private static net.minecraft.world.entity.Mob boss;

    private static void spawn(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        // the intros play once: forget them having been watched in this dev world
        com.marco.otherside.magic.Bestiary.clientCutscenes.clear();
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
            // on the surface, looking straight ahead (an earlier demo may have left the player underground)
            BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
            float facing = MODE.equals("agent") ? 0.0F : player.getYRot();
            if (MODE.equals("agent")) {
                // a clear stone yard to see it in, whatever grows here
                for (int x = -12; x <= 12; x++) {
                    for (int z = -6; z <= 26; z++) {
                        level.setBlock(feet.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                        for (int y = 0; y <= 10; y++) {
                            level.setBlock(feet.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
            player.teleportTo(level, feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D, facing, 0.0F);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE); // the boss leaves a creative player alone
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
