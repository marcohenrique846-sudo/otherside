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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=water}): a pool high over the player's spot (stone
 * walls, a few pillars and a stone island in it), at noon. Screenshots ({@code run/screenshots/water_*.png}): the foam
 * along the edges in clear weather; the rain's rings on it; then the player dropped into it from 10 blocks, seen from
 * behind, a burst of shots while it splashes. Then removes everything and quits.
 */
public final class WaterDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static int splashesBefore;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final int SIZE = 13;

    private WaterDemo() {
    }

    public static boolean enabled() {
        return "water".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        ticks++;
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 90 -> shot(mc, "water_edges");
            case 92 -> {
                // up close to an edge
                look(server, uuid, origin.offset(3, 2, SIZE - 3), origin.offset(1, -1, SIZE - 1));
            }
            case 120 -> shot(mc, "water_edges_close");
            case 122 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.serverLevel().setWeatherParameters(0, 6000, true, false);
                    OtherSide.LOGGER.info("[water demo] raining at the pool: {}", player.serverLevel().isRainingAt(origin.offset(SIZE / 2, 0, SIZE / 2)));
                }
                look(server, uuid, origin.offset(SIZE / 2, 5, SIZE + 2), origin.offset(SIZE / 2, -1, SIZE / 2));
            });
            case 260 -> {
                OtherSide.LOGGER.info("[water demo] rain level {}, particles {}", mc.level.getRainLevel(1.0F), mc.particleEngine.countParticles());
                shot(mc, "water_rain");
            }
            case 262 -> look(server, uuid, origin.offset(SIZE / 2 - 1, 3, SIZE / 2 + 2), origin.offset(SIZE / 2 - 1, -1, SIZE / 2 - 2));
            case 290 -> shot(mc, "water_rain_close");
            case 292 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                player.serverLevel().setWeatherParameters(6000, 0, false, false);
                // dropped from 10 blocks over the middle, the camera behind
                BlockPos drop = origin.offset(SIZE / 2, 10, SIZE / 2 + 2);
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.teleportTo(player.serverLevel(), drop.getX() + 0.5D, drop.getY(), drop.getZ() + 0.5D, 180.0F, 50.0F);
                splashesBefore = WaterEffects.splashes;
            });
            case 293 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            default -> {
            }
        }
        if (ticks >= 300 && ticks <= 340 && WaterEffects.splashes > splashesBefore) {
            // a burst of shots once it has hit the water
            int since = splashTick == 0 ? 0 : ticks - splashTick;
            if (splashTick == 0) {
                splashTick = ticks;
                OtherSide.LOGGER.info("[water demo] splash at tick {}", ticks);
            }
            if (since == 0 || since == 3 || since == 6 || since == 10 || since == 16) {
                shot(mc, "water_splash_" + since);
            }
        }
        if (ticks == 360) {
            OtherSide.LOGGER.info("[water demo] splashes seen: {}", WaterEffects.splashes - splashesBefore);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
        }
        if (ticks == 385) {
            OtherSide.LOGGER.info("[water demo] done");
            mc.stop();
        }
    }

    private static int splashTick;

    private static void look(MinecraftServer server, java.util.UUID uuid, BlockPos eyeAt, BlockPos target) {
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
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[water demo] {}", msg.getString()));
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
        PLACED.add(pos.immutable());
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        level.setWeatherParameters(6000, 0, false, false);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        origin = BlockPos.containing(player.getX() - SIZE / 2.0D, Math.max(player.getY() + 20.0D, 130.0D), player.getZ() - SIZE / 2.0D);
        // a stone basin 3 deep, walls one block over the water
        for (int x = -1; x <= SIZE; x++) {
            for (int z = -1; z <= SIZE; z++) {
                boolean wall = x == -1 || z == -1 || x == SIZE || z == SIZE;
                place(level, origin.offset(x, -4, z), Blocks.STONE_BRICKS.defaultBlockState());
                for (int y = -3; y <= 0; y++) {
                    if (wall) {
                        place(level, origin.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                    } else if (y < 0) {
                        place(level, origin.offset(x, y, z), Blocks.WATER.defaultBlockState());
                    }
                }
            }
        }
        // pillars and a small island for the water to meet
        for (BlockPos pillar : new BlockPos[]{origin.offset(3, 0, 3), origin.offset(9, 0, 4), origin.offset(4, 0, 9)}) {
            for (int y = -3; y <= 0; y++) {
                place(level, pillar.offset(0, y, 0), Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            }
        }
        for (int x = 8; x <= 9; x++) {
            for (int z = 8; z <= 9; z++) {
                for (int y = -3; y <= -1; y++) {
                    place(level, origin.offset(x, y, z), y == -1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState());
                }
            }
        }
        // over the pool, looking down at it
        Vec3 eye = Vec3.atCenterOf(origin.offset(SIZE / 2, 6, SIZE + 3));
        Vec3 to = Vec3.atCenterOf(origin.offset(SIZE / 2, -1, SIZE / 2)).subtract(eye);
        player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[water demo] restored");
    }
}
