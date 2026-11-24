package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.OtherSideShaderPack;
import com.marco.otherside.client.ParticleSettings;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=shaderpack}, with Iris and Sodium in {@code run/mods}), for
 * 1.54.0: a meadow high over the player with a pond, an oak, tall grass and flowers and a stone wall, seen through the Other
 * Side shader pack. Screenshots ({@code run/screenshots/pack_*.png}): noon across the pond (shadows, reflections, waves),
 * the wall up close (relief), into the morning sun through the oak (rays), the sunset, the night by a torch, a downpour, and
 * the mod's particles over the water. Then removes everything and quits.
 */
public final class ShaderPackDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final int SIZE = 25;

    private ShaderPackDemo() {
    }

    public static boolean enabled() {
        return "shaderpack".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
                ParticleSettings.forced = ParticleSettings.Level.DEFAULT;
                OtherSide.LOGGER.info("[pack demo] Other Side pack in use: {}, Iris error: {}", OtherSideShaderPack.inUse(), irisError());
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            // across the pond to the oak, the sun high behind the camera
            case 40 -> look(server, uuid, origin.offset(4, 3, 4), origin.offset(16, 1, 16));
            case 140 -> shot(mc, "pack_noon");
            // low over the water: the waves and the reflection of the oak
            case 141 -> look(server, uuid, origin.offset(8, 1, 8), origin.offset(17, 2, 17));
            case 200 -> shot(mc, "pack_water");
            // the stone wall up close (relief)
            case 201 -> look(server, uuid, origin.offset(19, 2, 5), origin.offset(22, 1, 5));
            case 260 -> shot(mc, "pack_wall");
            // into the morning sun (east) through the oak's leaves
            case 261 -> {
                command(server, "time set 0");
                look(server, uuid, origin.offset(9, 1, 16), origin.offset(40, 9, 16));
            }
            case 340 -> {
                OtherSide.LOGGER.info("[pack demo] Iris error: {}", irisError());
                shot(mc, "pack_sunrise");
            }
            case 341 -> {
                command(server, "time set 12300");
                look(server, uuid, origin.offset(20, 2, 12), origin.offset(-20, 4, 12));
            }
            case 420 -> shot(mc, "pack_sunset");
            case 421 -> {
                command(server, "time set 18000");
                look(server, uuid, origin.offset(4, 3, 4), origin.offset(16, 1, 16));
            }
            case 480 -> shot(mc, "pack_night");
            case 481 -> {
                command(server, "time set 6000");
                command(server, "weather rain heavy 6000");
            }
            case 640 -> shot(mc, "pack_rain");
            case 641 -> {
                command(server, "weather clear");
                look(server, uuid, origin.offset(6, 2, 6), origin.offset(16, 0, 16));
            }
            case 700 -> shot(mc, "pack_clear");
            case 701 -> {
                ParticleSettings.forced = null;
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 730 -> {
                OtherSide.LOGGER.info("[pack demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Iris's last error loading the pack (empty: none). */
    private static String irisError() {
        try {
            Object error = Class.forName("net.irisshaders.iris.Iris").getMethod("getStoredError").invoke(null);
            return String.valueOf(error);
        } catch (ReflectiveOperationException | LinkageError e) {
            return "no Iris";
        }
    }

    private static void command(MinecraftServer server, String command) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), command));
    }

    private static void look(MinecraftServer server, UUID uuid, BlockPos eyeAt, BlockPos target) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                return;
            }
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            Vec3 eye = Vec3.atCenterOf(eyeAt);
            Vec3 to = Vec3.atCenterOf(target).subtract(eye);
            player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                    (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[pack demo] {}", msg.getString()));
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
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        origin = BlockPos.containing(player.getX() - SIZE / 2.0D, Math.max(player.getY() + 24.0D, 140.0D), player.getZ() - SIZE / 2.0D);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                boolean pond = x >= 8 && x <= 15 && z >= 8 && z <= 14 && !(x == 8 && z == 8) && !(x == 15 && z == 14);
                place(level, origin.offset(x, -3, z), Blocks.DIRT.defaultBlockState());
                if (pond) {
                    place(level, origin.offset(x, -2, z), Blocks.SAND.defaultBlockState());
                    place(level, origin.offset(x, -1, z), Blocks.WATER.defaultBlockState());
                } else {
                    place(level, origin.offset(x, -2, z), Blocks.DIRT.defaultBlockState());
                    place(level, origin.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
                    long h = (x * 73856093L) ^ (z * 19349663L);
                    int r = (int) Math.floorMod(h, 11);
                    if (r < 3) {
                        place(level, origin.offset(x, 0, z), Blocks.SHORT_GRASS.defaultBlockState());
                    } else if (r == 3) {
                        place(level, origin.offset(x, 0, z), Blocks.POPPY.defaultBlockState());
                    } else if (r == 4) {
                        place(level, origin.offset(x, 0, z), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                        place(level, origin.offset(x, 1, z), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                    }
                }
            }
        }
        // an oak beyond the pond
        BlockPos trunk = origin.offset(17, 0, 17);
        for (int y = 0; y < 6; y++) {
            place(level, trunk.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                for (int y = 4; y <= 7; y++) {
                    int r = Math.abs(x) + Math.abs(z) + Math.max(0, y - 5) * 2;
                    if (r <= 4 && (x != 0 || z != 0 || y >= 6)) {
                        place(level, trunk.offset(x, y, z), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                    }
                }
            }
        }
        // a stone wall with a torch
        for (int z = 2; z <= 9; z++) {
            for (int y = 0; y <= 2; y++) {
                BlockState stone = (z + y) % 3 == 0 ? Blocks.COBBLESTONE.defaultBlockState()
                        : (z * 7 + y) % 5 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                place(level, origin.offset(22, y, z), stone);
            }
        }
        place(level, origin.offset(21, 2, 5), Blocks.WALL_TORCH.defaultBlockState()
                .setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, net.minecraft.core.Direction.WEST));
        place(level, origin.offset(5, 0, 18), Blocks.LANTERN.defaultBlockState());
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
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, player.getYRot(), player.getXRot());
    }
}
