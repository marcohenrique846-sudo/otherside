package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.computer.ComputerScreen;
import com.marco.otherside.computer.ComputerBlock;
import com.marco.otherside.computer.ComputerBlockEntity;
import com.marco.otherside.computer.Computers;
import com.marco.otherside.computer.Gps;
import com.marco.otherside.energy.SolarPanelBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=computer}): sets up a Computer with Saf's processor
 * ahead of the player, on a Solar Panel through a Low-Voltage Wire, with a Wi-Fi Router and a Map Tracker (and a second
 * computer on the Wi-Fi that says hello), and screenshots it: the blocks, the boot, Saf greeting, her talk, each app,
 * the case, the GPS on the screen, the basic system (reopened while on: no boot) and hanging wires between Wire
 * Connectors on fence posts ({@code run/screenshots/computer_*.png}). Then quits.
 */
public final class ComputerDemo {

    private static int ticks;
    private static BlockPos computer;

    private ComputerDemo() {
    }

    public static boolean enabled() {
        return "computer".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 30 -> server.execute(() -> place(server.getPlayerList().getPlayer(uuid)));
            case 70 -> shot(mc, "computer_blocks");
            case 75 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Vec3 c = Vec3.atBottomCenterOf(computer);
                look(player, c.add(0.0D, -0.5D, 2.2D), c.add(0.0D, 0.5D, 0.0D));
                ComputerBlock.use(player, computer);
            });
            case 79 -> shot(mc, "computer_power_on");
            case 90 -> shot(mc, "computer_boot");
            case 250 -> shot(mc, "computer_saf_hello");
            case 255 -> ComputerScreen.demo("line:kill");
            case 265 -> shot(mc, "computer_saf_talk");
            case 270 -> ComputerScreen.demo("notes");
            case 300 -> shot(mc, "computer_notes");
            case 305 -> ComputerScreen.demo("chat");
            case 335 -> shot(mc, "computer_chat");
            case 340 -> ComputerScreen.demo("gps");
            case 380 -> shot(mc, "computer_gps");
            case 385 -> ComputerScreen.demo("info");
            case 387 -> shot(mc, "computer_window_open");
            case 410 -> shot(mc, "computer_info");
            case 412 -> ComputerScreen.demo("wallpaper:3");
            case 413 -> ComputerScreen.demo("close");
            case 415 -> shot(mc, "computer_window_close");
            case 418 -> ComputerScreen.demo("line:poke3");
            case 420 -> shot(mc, "computer_saf_poke");
            case 421 -> ComputerScreen.demo("wallpaper:1");
            case 423 -> shot(mc, "computer_wall_sunset");
            case 424 -> ComputerScreen.demo("wallpaper:2");
            case 426 -> shot(mc, "computer_wall_ocean");
            case 427 -> ComputerScreen.demo("wallpaper:5");
            case 429 -> shot(mc, "computer_wall_aurora");
            case 430 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    player.setShiftKeyDown(true);
                    ComputerBlock.use(player, computer);
                    player.setShiftKeyDown(false);
                });
            }
            case 450 -> shot(mc, "computer_case");
            case 455 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    Gps.set(player, "Vila do vale", computer.getX() + 600, 70, computer.getZ() - 900, computer.east(2), ComputerBlockEntity.GPS_RANGE);
                    player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), -150.0F, 0.0F);
                });
            }
            case 480 -> shot(mc, "computer_gps_hud");
            case 485 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Gps.clear(player);
                if (player.level().getBlockEntity(computer) instanceof ComputerBlockEntity pc) {
                    pc.items().setStackInSlot(0, new ItemStack(OtherSide.BASIC_PROCESSOR.get()));
                    Vec3 c = Vec3.atBottomCenterOf(computer);
                    look(player, c.add(0.0D, -0.5D, 2.2D), c.add(0.0D, 0.5D, 0.0D));
                    ComputerBlock.use(player, computer);
                }
            });
            case 489 -> shot(mc, "computer_reopen");
            case 540 -> ComputerScreen.demo("wallpaper:4");
            case 545 -> ComputerScreen.demo("notes");
            case 560 -> shot(mc, "computer_basic");
            case 562 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    look(player, Vec3.atBottomCenterOf(computer).add(2.0D, 0.0D, 6.0D), Vec3.atBottomCenterOf(computer).add(2.0D, 2.5D, -4.0D));
                });
            }
            case 580 -> shot(mc, "computer_wires");
            case 582 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                look(player, Vec3.atBottomCenterOf(computer).add(3.5D, 0.0D, 1.6D), Vec3.atBottomCenterOf(computer).add(2.0D, 0.3D, 0.0D));
            });
            case 595 -> shot(mc, "computer_tracker_chip");
            case 597 -> server.execute(() -> {
                // back to it (still on: straight to its desktop), then switched off
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Vec3 c = Vec3.atBottomCenterOf(computer);
                look(player, c.add(0.0D, -0.5D, 2.2D), c.add(0.0D, 0.5D, 0.0D));
                ComputerBlock.use(player, computer);
            });
            case 605 -> ComputerScreen.demo("off");
            case 612 -> shot(mc, "computer_shutting_down");
            case 625 -> shot(mc, "computer_crt_off");
            case 640 -> {
                OtherSide.LOGGER.info("[computer demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** The computer 3 blocks ahead (facing the player), its devices and power, and a second computer on the Wi-Fi. */
    private static void place(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        player.setGameMode(GameType.CREATIVE);
        // on the surface (an earlier demo may have left the player underground)
        BlockPos feet = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
        player.teleportTo(level, feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D, player.getYRot(), player.getXRot());
        computer = feet.north(3);
        // room for the hanging wires behind it and a camera in front of it
        for (int x = -8; x <= 11; x++) {
            for (int z = -8; z <= 8; z++) {
                for (int y = 0; y < 9; y++) {
                    level.setBlock(computer.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
                level.setBlock(computer.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            }
        }
        level.setBlock(computer.below(), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        level.setBlock(computer, OtherSide.COMPUTER.get().defaultBlockState().setValue(ComputerBlock.FACING, Direction.SOUTH), 3);
        level.setBlock(computer.east(), OtherSide.WIFI_ROUTER.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH), 3);
        level.setBlock(computer.east().below(), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        // the wire from the panel, along the floor, up to the computer
        BlockPos panel = computer.west(3).below();
        level.setBlock(panel, OtherSide.SOLAR_PANEL.get().defaultBlockState(), 3);
        if (level.getBlockEntity(panel) instanceof SolarPanelBlockEntity solar) {
            solar.items().setStackInSlot(1, new ItemStack(OtherSide.CREATIVE_CHIP.get()));
        }
        for (BlockPos wire : new BlockPos[]{panel.east(), panel.east(2), computer.west()}) {
            level.setBlock(wire, OtherSide.LOW_VOLTAGE_WIRE.get().stateFor(level, wire), 3);
        }
        for (BlockPos wire : new BlockPos[]{panel.east(), panel.east(2), computer.west()}) {
            level.setBlock(wire, OtherSide.LOW_VOLTAGE_WIRE.get().stateFor(level, wire), 3);
        }
        level.setBlock(computer.east(2), OtherSide.MAP_TRACKER.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                .setValue(com.marco.otherside.computer.MapTrackerBlock.CHIP, true), 3);
        // hanging wires behind it: fence posts with connectors on top, strung one to the next, and down to a connector on
        // the side of the panel
        BlockPos[] posts = {computer.offset(-4, -1, -3), computer.offset(2, -1, -3), computer.offset(8, -1, -3)};
        for (BlockPos post : posts) {
            for (int y = 0; y < 4; y++) {
                level.setBlock(post.above(y), Blocks.OAK_FENCE.defaultBlockState(), 3);
            }
            level.setBlock(post.above(4), OtherSide.WIRE_CONNECTOR.get().defaultBlockState(), 3);
        }
        BlockPos side = panel.north();
        level.setBlock(side.below(), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        level.setBlock(side, OtherSide.WIRE_CONNECTOR.get().defaultBlockState()
                .setValue(com.marco.otherside.energy.WireConnectorBlock.FACING, Direction.NORTH), 3);
        com.marco.otherside.energy.WireConnectorBlockEntity.link(level, side, posts[0].above(4));
        com.marco.otherside.energy.WireConnectorBlockEntity.link(level, posts[0].above(4), posts[1].above(4));
        com.marco.otherside.energy.WireConnectorBlockEntity.link(level, posts[1].above(4), posts[2].above(4));
        level.setBlock(computer.east(2).west(), OtherSide.WIFI_ROUTER.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH), 3);
        if (level.getBlockEntity(computer) instanceof ComputerBlockEntity pc) {
            pc.items().setStackInSlot(0, new ItemStack(OtherSide.SAF_PROCESSOR.get()));
            pc.receiveEnergy(ComputerBlockEntity.CAPACITY);
            pc.rename("Base do Marco");
            pc.saveNote(-1, "Lista de compras", "- Ferro\n- Redstone\n- Quartzo para outro processador\n- Bolo para a Saf (ela não come, mas gosta)");
            pc.saveNote(-1, "Diário", "Hoje a Saf me contou uma piada. Foi péssima.");
            pc.addPoint("Casa", computer.getX(), computer.getY(), computer.getZ());
            pc.addPoint("Mina de ferro", computer.getX() - 120, 40, computer.getZ() + 60);
            pc.addPoint("Vila do vale", computer.getX() + 600, 70, computer.getZ() - 900);
        }
        // a second computer far off, on the Wi-Fi, saying hello
        BlockPos other = computer.east(7);
        level.setBlock(other, OtherSide.COMPUTER.get().defaultBlockState(), 3);
        level.setBlock(other.above(), OtherSide.WIFI_ROUTER.get().defaultBlockState(), 3);
        if (level.getBlockEntity(other) instanceof ComputerBlockEntity pc) {
            pc.items().setStackInSlot(0, new ItemStack(OtherSide.SAF_PROCESSOR.get()));
            pc.receiveEnergy(ComputerBlockEntity.CAPACITY);
            pc.rename("PC da Ana");
            pc.turnOn();
            pc.findDevices();
            Computers.chat(player, pc, "Alguém aí? Achei uma vila enorme!", false);
            Computers.chat(player, pc, "", true);
        }
        if (level.getBlockEntity(computer) instanceof ComputerBlockEntity pc) {
            pc.findDevices();
            Computers.chat(player, pc, "Oi! Já vou aí.", false);
        }
        Vec3 c = Vec3.atBottomCenterOf(computer);
        look(player, c.add(1.5D, 0.0D, 4.5D), c.add(0.0D, 0.0D, 0.0D));
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 to = target.subtract(feet.add(0.0D, player.getEyeHeight(), 0.0D));
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), feet.x, feet.y, feet.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[computer demo] {}", msg.getString()));
    }
}
