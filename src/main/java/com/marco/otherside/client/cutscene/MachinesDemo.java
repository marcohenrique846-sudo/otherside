package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.ElectricFurnaceBlockEntity;
import com.marco.otherside.energy.SolarPanelBlockEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=machines}): at noon, on a stone floor ahead of the
 * player, a Solar Panel with an Efficiency Chip; a line of Cables (along the floor, up a step and on) to an Electric
 * Furnace with a Furnace Cooler on top, fed raw iron and gold from a chest by a hopper and an Item Cable, its ingots
 * carried by another Item Cable to a chest; and a second furnace right beside the panel, no cooler, already hot (it
 * overheats and breaks). Screenshots ({@code run/screenshots/machines_*.png}): the setup, the hot one smoking, the
 * furnaces lit, the furnace's screen, the panel's screen, the glass cables up close; what happened is logged. Then
 * removes everything and quits.
 */
public final class MachinesDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static BlockPos panel;
    private static BlockPos furnace;
    private static BlockPos hotFurnace;
    private static final List<BlockPos> PLACED = new ArrayList<>();

    private MachinesDemo() {
    }

    public static boolean enabled() {
        return "machines".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 60 -> shot(mc, "machines_setup");
            case 100 -> shot(mc, "machines_overheating");
            case 140 -> shot(mc, "machines_lit");
            case 142 -> {
                mc.options.hideGui = false;
                open(server, uuid, furnace);
            }
            case 160 -> shot(mc, "machines_furnace_screen");
            case 162 -> {
                mc.setScreen(null);
                open(server, uuid, panel);
            }
            case 180 -> shot(mc, "machines_panel_screen");
            case 182 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) {
                        return;
                    }
                    ServerLevel level = player.serverLevel();
                    OtherSide.LOGGER.info("[machines demo] overheated furnace still there: {}", level.getBlockState(hotFurnace).is(OtherSide.ELECTRIC_FURNACE.get()));
                    if (level.getBlockEntity(furnace) instanceof ElectricFurnaceBlockEntity be) {
                        OtherSide.LOGGER.info("[machines demo] cooled furnace heat: {}", be.heat());
                    }
                    if (level.getBlockEntity(origin.offset(10, 0, 6)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                        OtherSide.LOGGER.info("[machines demo] chest at the end: {} iron ingots, {} gold ingots", chest.countItem(Items.IRON_INGOT), chest.countItem(Items.GOLD_INGOT));
                    }
                    // close to the glass cables
                    Vec3 eye = Vec3.atCenterOf(origin.offset(11, 1, 8)).add(0.3D, 0.2D, 0.3D);
                    Vec3 to = Vec3.atCenterOf(origin.offset(9, 0, 5)).subtract(eye);
                    player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                            (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
                });
            }
            case 200 -> shot(mc, "machines_item_cables");
            case 202 -> server.execute(() -> {
                // the furnace and its cooler up close, from the front
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    Vec3 eye = Vec3.atCenterOf(furnace).add(-0.9D, 0.7D, 1.9D);
                    Vec3 to = Vec3.atCenterOf(furnace).add(0.0D, 0.2D, 0.0D).subtract(eye);
                    player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                            (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
                }
            });
            case 220 -> shot(mc, "machines_furnace_close");
            case 400 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null && player.level().getBlockEntity(origin.offset(10, 0, 6)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                    OtherSide.LOGGER.info("[machines demo] later, chest at the end: {} iron ingots, {} gold ingots", chest.countItem(Items.IRON_INGOT),
                            chest.countItem(Items.GOLD_INGOT));
                }
            });
            case 402 -> shot(mc, "machines_item_cables_later");
            case 404 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 430 -> {
                OtherSide.LOGGER.info("[machines demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void open(MinecraftServer server, java.util.UUID uuid, BlockPos pos) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null && player.level().getBlockEntity(pos) instanceof net.minecraft.world.MenuProvider provider) {
                player.openMenu(provider, buf -> buf.writeBlockPos(pos));
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[machines demo] {}", msg.getString()));
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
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
        // a clear stone floor, 9 x 9, in the sky over the player's spot (nothing in the way of the sun)
        origin = BlockPos.containing(player.getX(), Math.max(player.getY() + 20.0D, 120.0D), player.getZ());
        for (int x = -1; x <= 11; x++) {
            for (int z = -1; z <= 9; z++) {
                place(level, origin.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        // a step for the cable to climb
        place(level, origin.offset(5, 0, 4), Blocks.SMOOTH_STONE.defaultBlockState());
        panel = origin.offset(2, 0, 4);
        place(level, panel, OtherSide.SOLAR_PANEL.get().defaultBlockState());
        BlockPos[] line = {origin.offset(3, 0, 4), origin.offset(4, 0, 4), origin.offset(4, 1, 4), origin.offset(5, 1, 4),
                origin.offset(6, 1, 4), origin.offset(6, 0, 4), origin.offset(7, 0, 4)};
        for (BlockPos pos : line) {
            place(level, pos, OtherSide.CABLE.get().defaultBlockState());
        }
        furnace = origin.offset(8, 0, 4);
        BlockState furnaceState = OtherSide.ELECTRIC_FURNACE.get().defaultBlockState()
                .setValue(com.marco.otherside.energy.ElectricFurnaceBlock.FACING, Direction.SOUTH);
        place(level, furnace, furnaceState);
        BlockPos beside = origin.offset(2, 0, 3);
        place(level, beside, furnaceState);
        // every cable re-reads its neighbours now that everything is there
        for (BlockPos pos : line) {
            level.setBlockAndUpdate(pos, OtherSide.CABLE.get().stateFor(level, pos));
        }
        // a cooler on the far furnace; items in by a hopper and an Item Cable, out by another to a chest
        place(level, furnace.above(), OtherSide.FURNACE_COOLER.get().defaultBlockState());
        place(level, origin.offset(8, 1, 7), Blocks.CHEST.defaultBlockState());
        place(level, origin.offset(8, 0, 7), Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING, Direction.NORTH));
        BlockPos[] itemLine = {origin.offset(8, 0, 6), origin.offset(8, 0, 5), origin.offset(9, 0, 4), origin.offset(10, 0, 4), origin.offset(10, 0, 5)};
        place(level, origin.offset(10, 0, 6), Blocks.CHEST.defaultBlockState());
        for (BlockPos pos : itemLine) {
            place(level, pos, OtherSide.ITEM_CABLE.get().defaultBlockState());
        }
        for (BlockPos pos : itemLine) {
            level.setBlockAndUpdate(pos, OtherSide.ITEM_CABLE.get().stateFor(level, pos));
        }
        if (level.getBlockEntity(origin.offset(8, 1, 7)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.RAW_IRON, 32));
            chest.setItem(1, new ItemStack(Items.RAW_GOLD, 16));
        }
        if (level.getBlockEntity(panel) instanceof SolarPanelBlockEntity be) {
            be.items().setStackInSlot(1, new ItemStack(OtherSide.EFFICIENCY_CHIP.get()));
            be.items().setStackInSlot(2, new ItemStack(OtherSide.EFFICIENCY_CHIP.get()));
        }
        if (level.getBlockEntity(furnace) instanceof ElectricFurnaceBlockEntity main) {
            main.items().setStackInSlot(ElectricFurnaceBlockEntity.HEATER, new ItemStack(OtherSide.HEATER_2.get()));
            main.items().setStackInSlot(ElectricFurnaceBlockEntity.CHIP, new ItemStack(OtherSide.THERMAL_CHIP.get()));
        }
        if (level.getBlockEntity(beside) instanceof ElectricFurnaceBlockEntity be) {
            be.items().setStackInSlot(ElectricFurnaceBlockEntity.HEATER, new ItemStack(OtherSide.HEATER_1.get()));
            // no cooler here: already hot, it will overheat
            be.items().setStackInSlot(ElectricFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_IRON, 8));
            be.setHeat(ElectricFurnaceBlockEntity.WARNING + 120);
            hotFurnace = beside;
        }
        // standing south-west of it all, looking at the line
        Vec3 eye = Vec3.atCenterOf(origin.offset(1, 1, 9));
        Vec3 to = Vec3.atCenterOf(origin.offset(5, 0, 4)).subtract(eye);
        player.teleportTo(level, eye.x, origin.getY(), eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                (float) -(Math.atan2(to.y - 1.0D, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (BlockPos pos : PLACED) {
            if (level.getBlockEntity(pos) instanceof ElectricFurnaceBlockEntity be) {
                for (int i = 0; i < ElectricFurnaceBlockEntity.SLOTS; i++) {
                    be.items().setStackInSlot(i, ItemStack.EMPTY);
                }
            } else if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) {
                container.clearContent();
            } else if (level.getBlockEntity(pos) instanceof com.marco.otherside.energy.ItemCableBlockEntity cable) {
                cable.travelers().clear();
            } else if (level.getBlockEntity(pos) instanceof SolarPanelBlockEntity be) {
                for (int i = 0; i < SolarPanelBlockEntity.SLOTS; i++) {
                    be.items().setStackInSlot(i, ItemStack.EMPTY);
                }
            }
        }
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[machines demo] restored");
    }
}
