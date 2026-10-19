package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.WaterEffects;
import com.marco.otherside.client.WindClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=swim}): high over the player's spot, a deep pool, a
 * shallow pool and a snowfield. The player (moved by holding the forward key, and jump to keep at the surface) wades through the shallow water, swims in
 * the deep one, then rows a boat across it; last, the wind blows over the snow. Screenshots
 * ({@code run/screenshots/swim_*.png}) of each, seen from behind. Then removes
 * everything and quits.
 */
public final class SwimDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static Boat boat;
    private static int wakesBefore;
    private static final List<BlockPos> PLACED = new ArrayList<>();

    private SwimDemo() {
    }

    public static boolean enabled() {
        return "swim".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    private static void forward(Minecraft mc, boolean on, boolean jump) {
        mc.options.keyUp.setDown(on);
        mc.options.keyJump.setDown(jump);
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
            case 70 -> {
                // wading: into the shallow pool, walking along it
                put(server, uuid, origin.offset(15, -1, 1), 0.0F);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                wakesBefore = WaterEffects.wakes;
            }
            case 80 -> forward(mc, true, false);
            case 100 -> shot(mc, "swim_wading_1");
            case 108 -> shot(mc, "swim_wading_2");
            case 112 -> forward(mc, false, false);
            case 120 -> {
                OtherSide.LOGGER.info("[swim demo] wading wakes: {}", WaterEffects.wakes - wakesBefore);
                // swimming: in the deep pool, at the surface
                put(server, uuid, origin.offset(4, -1, 1), 0.0F);
                wakesBefore = WaterEffects.wakes;
            }
            case 130 -> forward(mc, true, true);
            case 150 -> shot(mc, "swim_swimming_1");
            case 160 -> shot(mc, "swim_swimming_2");
            case 165 -> forward(mc, false, false);
            case 175 -> server.execute(() -> {
                OtherSide.LOGGER.info("[swim demo] swimming wakes: {}", WaterEffects.wakes - wakesBefore);
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                // a boat at the start of the pool, the player in it
                ServerLevel level = player.serverLevel();
                boat = new Boat(level, origin.getX() + 4.5D, origin.getY() - 0.4D, origin.getZ() + 1.5D);
                if (boat != null) {
                    boat.setYRot(0.0F);
                    level.addFreshEntity(boat);
                    player.teleportTo(level, boat.getX(), boat.getY() + 0.5D, boat.getZ(), 0.0F, 20.0F);
                    player.startRiding(boat, true);
                }
                wakesBefore = WaterEffects.wakes;
            });
            case 190 -> forward(mc, true, false);
            case 215 -> shot(mc, "swim_boat_1");
            case 225 -> shot(mc, "swim_boat_2");
            case 234 -> {
                forward(mc, false, false);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> {
                    OtherSide.LOGGER.info("[swim demo] boat wakes: {}", WaterEffects.wakes - wakesBefore);
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.stopRiding();
                        if (boat != null) {
                            boat.discard();
                        }
                        // over the snowfield, the wind blowing
                        player.getAbilities().flying = true;
                        player.getAbilities().mayfly = true;
                        player.onUpdateAbilities();
                        Vec3 eye = Vec3.atCenterOf(origin.offset(5, 2, 26));
                        Vec3 to = Vec3.atCenterOf(origin.offset(5, -1, 20)).subtract(eye);
                        player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                                (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
                    }
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather wind 2000");
                });
                WindClient.forced = 1.0F;
            }
            case 300 -> shot(mc, "swim_snow_wind_1");
            case 310 -> shot(mc, "swim_snow_wind_2");
            case 312 -> {
                WindClient.forced = -1.0F;
                server.execute(() -> {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather clear");
                    restore(server.getPlayerList().getPlayer(uuid));
                });
            }
            case 335 -> {
                OtherSide.LOGGER.info("[swim demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Puts the player at {@code at} (feet), looking along +z ({@code yaw} 0), not flying. */
    private static void put(MinecraftServer server, UUID uuid, BlockPos at, float yaw) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.teleportTo(player.serverLevel(), at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, yaw, 5.0F);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[swim demo] {}", msg.getString()));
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
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().invulnerable = true;
        player.onUpdateAbilities();
        origin = BlockPos.containing(player.getX() - 8.0D, Math.max(player.getY() + 20.0D, 130.0D), player.getZ() - 8.0D);
        // a stone floor under everything; the deep pool (x 0..8, 3 deep), the shallow one (x 11..19, 1 deep), z 0..17
        for (int x = -1; x <= 20; x++) {
            for (int z = -1; z <= 30; z++) {
                place(level, origin.offset(x, -5, z), Blocks.STONE.defaultBlockState());
                boolean deep = x >= 0 && x <= 8 && z >= 0 && z <= 17;
                boolean shallow = x >= 11 && x <= 19 && z >= 0 && z <= 17;
                boolean snowfield = z >= 19 && z <= 29 && x >= 0 && x <= 10;
                for (int y = -4; y <= -1; y++) {
                    BlockState state;
                    if (deep && y >= -3) {
                        state = Blocks.WATER.defaultBlockState();
                    } else if (shallow && y == -1) {
                        state = Blocks.WATER.defaultBlockState();
                    } else if (snowfield && y == -1) {
                        state = Blocks.SNOW_BLOCK.defaultBlockState();
                    } else {
                        state = y == -1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
                    }
                    place(level, origin.offset(x, y, z), state);
                }
                if (snowfield) {
                    place(level, origin.offset(x, 0, z), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + (x + z) % 3));
                }
            }
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, origin.getX() + 9.5D, origin.getY() + 4.0D, origin.getZ() - 4.0D, 0.0F, 30.0F);
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.getAbilities().invulnerable = false;
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[swim demo] restored");
    }
}
