package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.client.ParticleSettings;
import com.marco.otherside.client.RainClient;
import com.marco.otherside.client.WindClient;
import com.marco.otherside.cyber.SurgeryTableBlock;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=rain}), for 1.52.0: a meadow high over the player with the
 * new Surgery Table on it. Screenshots ({@code run/screenshots/rain_*.png}): the table by day, from the side and at night
 * (its lights); then the meadow in heavy, light and medium rain (1.53.0: slanting in its wind, leaves blown off a little oak);
 * 1.53.0: the cinematic look off, simple and high (into the sunrise through the oak; the table by day; at night); then the
 * Star Atlas in hand.
 * Then removes everything and quits.
 */
public final class RainDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static ItemStack previousHand = ItemStack.EMPTY;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final int SIZE = 17;

    private RainDemo() {
    }

    public static boolean enabled() {
        return "rain".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 40 -> look(server, uuid, origin.offset(11, 3, 14), origin.offset(8, 0, 8));
            case 100 -> shot(mc, "rain_table");
            case 101 -> look(server, uuid, origin.offset(13, 2, 9), origin.offset(8, 0, 8));
            case 140 -> shot(mc, "rain_table_side");
            case 141 -> command(server, "time set 18000");
            case 180 -> shot(mc, "rain_table_night");
            case 181 -> {
                command(server, "time set 6000");
                command(server, "weather rain heavy 6000");
                ParticleSettings.forced = ParticleSettings.Level.DEFAULT;
                // across the meadow to the tree: the rain slanting in its wind, the leaves blown off
                look(server, uuid, origin.offset(4, 2, 4), origin.offset(13, 2, 12));
            }
            case 330 -> {
                log(mc, "heavy");
                shot(mc, "rain_heavy");
            }
            case 331 -> command(server, "weather rain light 6000");
            case 440 -> {
                log(mc, "light");
                shot(mc, "rain_light");
            }
            case 441 -> command(server, "weather rain medium 6000");
            case 540 -> {
                log(mc, "medium");
                shot(mc, "rain_medium");
            }
            case 541 -> {
                command(server, "weather clear");
                command(server, "time set 1500");
                ParticleSettings.forcedCinematic = ParticleSettings.Cinematic.OFF;
                // toward the morning sun in the east, through the oak's leaves
                look(server, uuid, origin.offset(6, 0, 12), origin.offset(40, 14, 12));
            }
            case 600 -> shot(mc, "cine_off");
            case 601 -> ParticleSettings.forcedCinematic = ParticleSettings.Cinematic.SIMPLE;
            case 640 -> {
                OtherSide.LOGGER.info("[rain demo] cinematic drawn: {}", CinematicShader.lastDrawn);
                shot(mc, "cine_simple");
            }
            case 641 -> ParticleSettings.forcedCinematic = ParticleSettings.Cinematic.HIGH;
            case 680 -> {
                OtherSide.LOGGER.info("[rain demo] cinematic drawn: {}, sun {}", CinematicShader.lastDrawn, CinematicShader.lastSunVis);
                shot(mc, "cine_high");
            }
            case 681 -> {
                command(server, "time set 6000");
                look(server, uuid, origin.offset(11, 3, 12), origin.offset(8, 0, 8));
            }
            case 720 -> shot(mc, "cine_high_table");
            case 721 -> ParticleSettings.forcedCinematic = ParticleSettings.Cinematic.OFF;
            case 750 -> shot(mc, "cine_off_table");
            case 751 -> {
                ParticleSettings.forcedCinematic = ParticleSettings.Cinematic.HIGH;
                command(server, "time set 18000");
            }
            case 790 -> shot(mc, "cine_high_night");
            case 791 -> {
                ParticleSettings.forcedCinematic = null;
                mc.options.hideGui = false;
                command(server, "time set 6000");
                look(server, uuid, origin.offset(8, 2, 14), origin.offset(8, 2, 4));
            }
            case 830 -> shot(mc, "rain_atlas_hand");
            case 831 -> {
                ParticleSettings.forced = null;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 860 -> {
                OtherSide.LOGGER.info("[rain demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void log(Minecraft mc, String what) {
        // 1.54.0: the drops fall along the wind (the column tops lean against it: slant = -wind direction)
        OtherSide.LOGGER.info("[rain demo] {}: rain level {}, downpour {}, drizzle {}, streaks {}, strength {}, wind {} towards {} {}, slant {} {}", what,
                mc.level.getRainLevel(1.0F), RainClient.heavy(1.0F), RainClient.drizzle(1.0F), RainClient.streaks(1.0F), RainClient.strength(),
                WindClient.strength(1.0F), WindClient.dirX(), WindClient.dirZ(), RainClient.slantX(1.0F), RainClient.slantZ(1.0F));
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
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[rain demo] {}", msg.getString()));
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
        origin = BlockPos.containing(player.getX() - SIZE / 2.0D, Math.max(player.getY() + 20.0D, 130.0D), player.getZ() - SIZE / 2.0D);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                place(level, origin.offset(x, -2, z), Blocks.DIRT.defaultBlockState());
                place(level, origin.offset(x, -1, z), (x + z) % 7 == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        // 1.53.0: a little oak on the meadow (its leaves blown off in the rain; the sun shining through it)
        for (int y = 0; y < 4; y++) {
            place(level, origin.offset(13, y, 12), Blocks.OAK_LOG.defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 3; y <= 5; y++) {
                    boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                    if ((x != 0 || z != 0 || y == 5) && !(corner && y != 4) && !(y == 5 && (Math.abs(x) == 2 || Math.abs(z) == 2))) {
                        place(level, origin.offset(13 + x, y, 12 + z),
                                Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                    }
                }
            }
        }
        place(level, origin.offset(8, 0, 8), OtherSide.SURGERY_TABLE.get().defaultBlockState().setValue(SurgeryTableBlock.FACING, Direction.NORTH));
        previousHand = player.getItemInHand(InteractionHand.MAIN_HAND).copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.STAR_ATLAS.get()));
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, previousHand);
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, player.getYRot(), player.getXRot());
    }
}
