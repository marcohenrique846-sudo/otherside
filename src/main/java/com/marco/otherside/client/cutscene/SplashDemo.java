package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.WaterEffects;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=splash}): high over the player's spot, a water pool,
 * a lava pool and a narrow stream of running water down a slope. Screenshots ({@code run/screenshots/splash_*.png}):
 * the lava's edges; a cow dropped into the water (a burst of shots); a zombie dropped into the lava (a burst); the
 * player hopping in the running water (the splash stays in the stream). Then removes everything and quits.
 */
public final class SplashDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final List<Entity> SPAWNED = new ArrayList<>();
    /** A burst of shots is being taken: its name and the tick it began (0: none). */
    private static String burst;
    private static int burstStart;
    private static int splashesSeen;

    private SplashDemo() {
    }

    public static boolean enabled() {
        return "splash".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 70 -> look(server, uuid, origin.offset(12, 3, 9), origin.offset(12, -1, 3));
            case 100 -> shot(mc, "splash_lava_edges");
            case 102 -> {
                look(server, uuid, origin.offset(4, 4, 11), origin.offset(4, -1, 4));
                drop(server, EntityType.COW, origin.offset(4, 9, 4));
                watch("splash_cow");
            }
            case 182 -> {
                look(server, uuid, origin.offset(12, 4, 11), origin.offset(12, -1, 4));
                drop(server, EntityType.ZOMBIE, origin.offset(12, 9, 4));
                watch("splash_zombie_lava");
            }
            case 262 -> server.execute(() -> {
                // into the stream, the camera behind
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.setGameMode(GameType.SURVIVAL);
                    player.teleportTo(player.serverLevel(), origin.getX() + 8.5D, origin.getY() - 1.0D, origin.getZ() + 12.5D, -90.0F, 35.0F);
                }
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            case 280, 300, 320 -> {
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.setDeltaMovement(0.0D, 0.55D, 0.0D);
                        player.hurtMarked = true;
                    }
                });
                watch("splash_stream_hop" + (ticks - 260) / 20);
            }
            case 360 -> {
                OtherSide.LOGGER.info("[splash demo] splashes: {}", WaterEffects.splashes);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 385 -> {
                OtherSide.LOGGER.info("[splash demo] done");
                mc.stop();
            }
            default -> {
            }
        }
        if (burst != null && WaterEffects.splashes > splashesSeen) {
            int since = burstStart == 0 ? 0 : ticks - burstStart;
            if (burstStart == 0) {
                burstStart = ticks;
                OtherSide.LOGGER.info("[splash demo] {} splashed at tick {}", burst, ticks);
            }
            if (since == 1 || since == 4 || since == 8) {
                shot(mc, burst + "_" + since);
            }
            if (since >= 8) {
                burst = null;
            }
        }
    }

    private static void watch(String name) {
        burst = name;
        burstStart = 0;
        splashesSeen = WaterEffects.splashes;
    }

    private static void drop(MinecraftServer server, EntityType<? extends net.minecraft.world.entity.Mob> type, BlockPos at) {
        server.execute(() -> {
            ServerLevel level = server.overworld();
            var mob = type.spawn(level, at, MobSpawnType.COMMAND);
            if (mob != null) {
                mob.setPersistenceRequired();
                SPAWNED.add(mob);
            }
        });
    }

    private static void look(MinecraftServer server, UUID uuid, BlockPos eyeAt, BlockPos target) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                return;
            }
            Vec3 eye = Vec3.atCenterOf(eyeAt);
            Vec3 to = Vec3.atCenterOf(target).subtract(eye);
            player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                    (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[splash demo] {}", msg.getString()));
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
        PLACED.add(pos.immutable());
    }

    /** A pool 7 x 7, 3 deep, of {@code liquid}, in a stone-brick basin, its corner at {@code corner}. */
    private static void pool(ServerLevel level, BlockPos corner, BlockState liquid) {
        for (int x = -1; x <= 7; x++) {
            for (int z = -1; z <= 7; z++) {
                boolean wall = x == -1 || z == -1 || x == 7 || z == 7;
                place(level, corner.offset(x, -4, z), Blocks.STONE_BRICKS.defaultBlockState());
                for (int y = -3; y <= 0; y++) {
                    if (wall) {
                        place(level, corner.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                    } else if (y < 0) {
                        place(level, corner.offset(x, y, z), liquid);
                    }
                }
            }
        }
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(13000L);
        level.setWeatherParameters(6000, 0, false, false);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        origin = BlockPos.containing(player.getX() - 8.0D, Math.max(player.getY() + 20.0D, 130.0D), player.getZ() - 8.0D);
        pool(level, origin.offset(1, 0, 1), Blocks.WATER.defaultBlockState());
        pool(level, origin.offset(9, 0, 1), Blocks.LAVA.defaultBlockState());
        // a stream: a stone channel one wide, a source at its top, running down along x
        for (int x = 0; x <= 16; x++) {
            for (int z = 10; z <= 14; z++) {
                place(level, origin.offset(x, -3, z), Blocks.STONE.defaultBlockState());
                if (z != 12) {
                    place(level, origin.offset(x, -2, z), Blocks.STONE.defaultBlockState());
                    place(level, origin.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
                }
            }
        }
        place(level, origin.offset(0, -2, 12), Blocks.STONE.defaultBlockState());
        place(level, origin.offset(1, -2, 12), Blocks.WATER.defaultBlockState());
        level.scheduleTick(origin.offset(1, -2, 12), net.minecraft.world.level.material.Fluids.WATER, 1);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 eye = Vec3.atCenterOf(origin.offset(8, 4, 16));
        player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, 180.0F, 30.0F);
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (Entity entity : SPAWNED) {
            entity.discard();
        }
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        // the stream's running water
        for (int x = 0; x <= 16; x++) {
            level.setBlock(origin.offset(x, -2, 12), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[splash demo] restored");
    }
}
