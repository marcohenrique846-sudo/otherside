package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.clockwork.Carriers;
import com.marco.otherside.clockwork.ClockMachine;
import com.marco.otherside.clockwork.Clockwork;
import com.marco.otherside.clockwork.Controls;
import com.marco.otherside.clockwork.DrumItem;
import com.marco.otherside.clockwork.Generators;
import com.marco.otherside.clockwork.KineticBlock;
import com.marco.otherside.clockwork.ShaftBlocks;
import com.marco.otherside.clockwork.SpringTier;
import com.marco.otherside.clockwork.Stores;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only (1.94.0). {@code ./gradlew runClient -PcutsceneDemo=clockwork}: a floor in the sky with the whole clockwork
 * on it (generators, a first workshop, shafts and gears, the design document's automatic line) and pictures of it at
 * work and of its screens. Then quits. ({@code clockworkfloor} builds it and stays.)
 */
public final class ClockDemo {

    private static int ticks;
    private static int step;
    private static int wait;
    /** The floor's north-western corner. */
    private static BlockPos o;

    private ClockDemo() {
    }

    private static String demo() {
        return System.getProperty("otherside.cutsceneDemo", "");
    }

    public static boolean enabled() {
        return demo().equals("clockwork") || demo().equals("clockworkfloor");
    }

    private interface Act {
        void run(Minecraft mc, MinecraftServer server, ServerPlayer player);
    }

    private record Step(int after, boolean onServer, Act act) {
    }

    private static final List<Step> STEPS = new ArrayList<>();

    private static void server(int after, Act act) {
        STEPS.add(new Step(after, true, act));
    }

    private static void client(int after, Act act) {
        STEPS.add(new Step(after, false, act));
    }

    private static void put(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(o.offset(x, y, z), state, Block.UPDATE_ALL);
    }

    private static void put(ServerLevel level, int x, int y, int z, Block block, Direction front) {
        BlockState state = block.defaultBlockState();
        put(level, x, y, z, state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, front) : state.setValue(KineticBlock.FACING, front));
    }

    private static void shaft(ServerLevel level, int x, int y, int z, Direction.Axis axis) {
        put(level, x, y, z, Clockwork.SHAFT.get().defaultBlockState().setValue(ShaftBlocks.Shaft.AXIS, axis));
    }

    private static void chest(ServerLevel level, int x, int y, int z, Direction front, ItemStack... stacks) {
        put(level, x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, front));
        if (level.getBlockEntity(o.offset(x, y, z)) instanceof ChestBlockEntity chest) {
            for (int i = 0; i < stacks.length; i++) {
                chest.setItem(i, stacks[i]);
            }
        }
    }

    private static ItemStack drum(SpringTier tier, float part) {
        ItemStack stack = new ItemStack(Clockwork.drum(tier));
        DrumItem.set(stack, tier.energy() * part);
        return stack;
    }

    private static void stand(ServerLevel level, int x, int y, int z, Direction front, ItemStack drum) {
        put(level, x, y, z, Clockwork.DRUM_STAND.get(), front);
        ((Stores.Stand) level.getBlockEntity(o.offset(x, y, z))).setDrum(drum);
    }

    private static ClockMachine machine(ServerLevel level, int x, int y, int z, Block block, Direction front, ItemStack in, ItemStack drum) {
        put(level, x, y, z, block, front);
        ClockMachine machine = (ClockMachine) level.getBlockEntity(o.offset(x, y, z));
        machine.items().setStackInSlot(ClockMachine.INPUT, in);
        if (!drum.isEmpty()) {
            machine.setDrum(drum);
        }
        return machine;
    }

    private static void build(ServerLevel level) {
        Direction north = Direction.NORTH;
        Direction south = Direction.SOUTH;
        Direction east = Direction.EAST;
        Direction west = Direction.WEST;
        for (int x = -3; x <= 34; x++) {
            for (int z = -4; z <= 20; z++) {
                for (int y = 0; y <= 12; y++) {
                    level.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                boolean edge = x == -3 || x == 34 || z == -4 || z == 20;
                level.setBlock(o.offset(x, -1, z), (edge ? Blocks.DARK_OAK_PLANKS : (x + z & 1) == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        // 1: the first workshop: a crank, a drum on its stand, a sawmill
        put(level, 2, 0, 16, Clockwork.HAND_CRANK.get(), east);
        stand(level, 3, 0, 16, east, drum(SpringTier.WOOD, 0.6F));
        shaft(level, 4, 0, 16, Direction.Axis.X);
        machine(level, 5, 0, 16, Clockwork.SAWMILL.get(), south, new ItemStack(Items.OAK_LOG, 32), ItemStack.EMPTY);
        chest(level, 7, 0, 16, south);
        // 2: a row of every machine, each on a drum of its own
        machine(level, 11, 0, 16, Clockwork.SAWMILL.get(), south, new ItemStack(Items.SPRUCE_LOG, 64), drum(SpringTier.COPPER, 1));
        machine(level, 13, 0, 16, Clockwork.GRINDER.get(), south, new ItemStack(Items.RAW_COPPER, 64), drum(SpringTier.COPPER, 1));
        machine(level, 15, 0, 16, Clockwork.STRAP_LOOM.get(), south, new ItemStack(Items.STRING, 64), drum(SpringTier.STEEL, 1));
        machine(level, 17, 0, 16, Clockwork.FORGE_HAMMER.get(), south, new ItemStack(Clockwork.STEEL_INGOT.get(), 64), drum(SpringTier.ALLOY, 1));
        machine(level, 19, 0, 16, Clockwork.SPRING_PRESS.get(), south, new ItemStack(Clockwork.STEEL_PLATE.get(), 64), drum(SpringTier.ALLOY, 1));
        // 3: the generators, each with a drum to wind
        for (int z = 1; z <= 3; z++) {
            put(level, 0, 3, z, Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (int y = 0; y < 3; y++) {
            put(level, 0, y, 2, Blocks.STONE_BRICKS.defaultBlockState());
        }
        put(level, 0, 4, 2, Blocks.WATER.defaultBlockState());
        for (int[] rim : new int[][]{{-1, 2}, {0, 1}, {0, 3}}) {
            put(level, rim[0], 4, rim[1], Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }
        put(level, 2, 1, 2, Clockwork.WATER_WHEEL.get(), south);
        put(level, 2, 0, 4, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        shaft(level, 2, 1, 3, Direction.Axis.Z);
        stand(level, 2, 1, 4, south, drum(SpringTier.COPPER, 0.2F));
        put(level, 9, 0, 1, Blocks.OAK_LOG.defaultBlockState());
        put(level, 9, 1, 1, Blocks.OAK_LOG.defaultBlockState());
        put(level, 9, 2, 1, Blocks.OAK_LOG.defaultBlockState());
        put(level, 9, 3, 1, Clockwork.WINDMILL.get(), south);
        put(level, 14, 0, 2, Clockwork.EXPANSION_FURNACE.get(), south);
        Generators.Furnace furnace = (Generators.Furnace) level.getBlockEntity(o.offset(14, 0, 2));
        furnace.fuel.setStackInSlot(0, new ItemStack(Items.COAL, 64));
        put(level, 14, 0, 1, Blocks.WATER_CAULDRON.defaultBlockState());
        furnace.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        shaft(level, 15, 0, 2, Direction.Axis.X);
        stand(level, 16, 0, 2, east, drum(SpringTier.ALLOY, 0));
        for (int y = 0; y < 6; y++) {
            put(level, 20, y, 2, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        put(level, 21, 5, 2, Clockwork.COUNTERWEIGHT.get(), west);
        Stores.Weight weight = (Stores.Weight) level.getBlockEntity(o.offset(21, 5, 2));
        for (int i = 0; i < 8; i++) {
            weight.add(new ItemStack(Items.IRON_BLOCK));
        }
        put(level, 22, 5, 2, Clockwork.REDUCTION_GEAR.get(), west);
        stand(level, 23, 5, 2, west, drum(SpringTier.STEEL, 1));
        // 4: shafts, a corner, a reduction gear, a clutch
        stand(level, 26, 0, 3, east, drum(SpringTier.STEEL, 1));
        shaft(level, 27, 0, 3, Direction.Axis.X);
        put(level, 28, 0, 3, Clockwork.REDUCTION_GEAR.get(), east);
        shaft(level, 29, 0, 3, Direction.Axis.X);
        put(level, 30, 0, 3, Clockwork.GEARBOX.get().defaultBlockState());
        shaft(level, 30, 0, 4, Direction.Axis.Z);
        put(level, 30, 0, 5, Clockwork.CLUTCH.get().defaultBlockState().setValue(ShaftBlocks.Shaft.AXIS, Direction.Axis.Z));
        machine(level, 30, 0, 6, Clockwork.FORGE_HAMMER.get(), south, new ItemStack(Items.COPPER_INGOT, 64), ItemStack.EMPTY);
        shaft(level, 30, 1, 3, Direction.Axis.Y);
        // 5: the document's line: a stand winds steel drums (4 of torque), a belt takes them to the arm, the arm trades them with
        // the hammer's, the cams feed the hammer and strike, and the spent drums go back
        put(level, 12, 0, 8, Clockwork.EXPANSION_FURNACE.get(), north);
        Generators.Furnace steam = (Generators.Furnace) level.getBlockEntity(o.offset(12, 0, 8));
        steam.fuel.setStackInSlot(0, new ItemStack(Items.COAL, 64));
        steam.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        stand(level, 12, 0, 9, south, drum(SpringTier.STEEL, 0.9F));
        for (int x = 13; x <= 17; x++) {
            put(level, x, 0, 9, Clockwork.CONVEYOR.get(), east);
        }
        chest(level, 18, 0, 9, south, drum(SpringTier.STEEL, 1), drum(SpringTier.STEEL, 1));
        put(level, 18, 0, 10, Clockwork.MECHANICAL_ARM.get(), north);
        ((Carriers.Arm) level.getBlockEntity(o.offset(18, 0, 10))).only(Clockwork.STEEL_DRUM.get().wound());
        machine(level, 19, 0, 10, Clockwork.FORGE_HAMMER.get(), south, new ItemStack(Items.IRON_INGOT, 64), drum(SpringTier.STEEL, 0.14F));
        put(level, 19, 0, 11, Clockwork.CONVEYOR.get(), south);
        put(level, 18, 0, 11, Clockwork.CAM_CYLINDER.get(), south);
        ((Controls.Cams) level.getBlockEntity(o.offset(18, 0, 11))).setPins(Controls.Cams.bit(0, 0) | Controls.Cams.bit(2, 1) | Controls.Cams.bit(4, 2) | Controls.Cams.bit(6, 3) | Controls.Cams.bit(7, 2));
        put(level, 17, 0, 11, Clockwork.ESCAPEMENT.get().defaultBlockState().setValue(KineticBlock.FACING, east).setValue(Controls.EscapementBlock.PENDULUM, 0));
        stand(level, 16, 0, 11, east, drum(SpringTier.STEEL, 1));
        put(level, 20, 0, 10, Clockwork.END_BELL.get(), west);
        put(level, 16, 1, 11, Clockwork.END_BELL.get(), Direction.DOWN);
        // (a second cylinder, over the hammer's back, for the hammer itself)
        put(level, 19, 0, 9, Clockwork.CAM_CYLINDER.get(), north);
        ((Controls.Cams) level.getBlockEntity(o.offset(19, 0, 9))).setPins(0x21212121);
        put(level, 20, 0, 9, Clockwork.ESCAPEMENT.get().defaultBlockState().setValue(KineticBlock.FACING, west).setValue(Controls.EscapementBlock.PENDULUM, 0));
        stand(level, 21, 0, 9, west, drum(SpringTier.STEEL, 1));
    }

    private static void look(String name, double ex, double ey, double ez, double ax, double ay, double az, int settle) {
        server(settle, (mc, server, player) -> view(player, server.overworld(), Vec3.atLowerCornerOf(o).add(ex, ey, ez), Vec3.atLowerCornerOf(o).add(ax, ay, az)));
        client(3, (mc, server, player) -> shot(mc, "clock_" + name));
    }

    private static void open(String name, int x, int y, int z) {
        server(12, (mc, server, player) -> {
            player.setGameMode(GameType.CREATIVE);
            BlockPos at = o.offset(x, y, z);
            player.teleportTo(server.overworld(), at.getX() + 0.5D, at.getY(), at.getZ() + 2.5D, 180.0F, 30.0F);
            server.overworld().getBlockState(at).useWithoutItem(server.overworld(), player, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
        });
        client(3, (mc, server, player) -> shot(mc, "clock_gui_" + name));
        client(3, (mc, server, player) -> mc.player.closeContainer());
    }

    private static void plan() {
        client(20, (mc, server, player) -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
        });
        server(60, (mc, server, player) -> {
            ServerLevel level = server.overworld();
            level.setDayTime(3500L);
            level.setWeatherParameters(12000, 0, false, false);
            o = new BlockPos(Mth.floor(player.getX()) + 40, 150, Mth.floor(player.getZ()) + 40);
            view(player, level, Vec3.atLowerCornerOf(o).add(16, 9, 24), Vec3.atLowerCornerOf(o).add(16, 0, 8));
        });
        server(60, (mc, server, player) -> build(server.overworld()));
        server(1, (mc, server, player) -> server.overworld().getServer().getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "kill @e[type=item]"));
        if (demo().equals("clockworkfloor")) {
            server(1, (mc, server, player) -> player.setGameMode(GameType.CREATIVE));
            client(1, (mc, server, player) -> mc.options.hideGui = false);
            client(Integer.MAX_VALUE, (mc, server, player) -> {
            });
            return;
        }
        look("all", 16, 11, 26, 16, 0, 7, 30);
        look("start", 4.4, 1.9, 19.0, 4.5, 0.5, 16.5, 14);
        look("machines_a", 13.6, 1.9, 18.9, 13.6, 0.5, 16.5, 14);
        look("machines_b", 18.0, 2.0, 19.1, 18.0, 0.75, 16.5, 14);
        look("machines_b2", 18.0, 2.0, 19.1, 18.0, 0.75, 16.5, 5);
        look("wheel", 5.2, 2.6, 5.8, 2.2, 1.5, 2.8, 14);
        look("mill", 12.6, 5.0, 8.0, 9.5, 3.4, 2.0, 14);
        look("steam", 15.6, 1.8, 4.9, 15.4, 0.7, 2.5, 14);
        look("weight", 24.6, 4.0, 8.6, 21.8, 3.4, 2.5, 14);
        look("gears", 27.6, 2.6, 6.6, 28.6, 0.4, 3.5, 14);
        look("clutch", 33.4, 2.4, 6.2, 30.5, 0.4, 4.6, 14);
        for (int i = 0; i < 5; i++) {
            look("line_" + i, 18.2, 2.7, 13.6, 18.2, 0.5, 10.4, i == 0 ? 14 : 17);
        }
        look("line_back", 21.6, 3.0, 6.2, 19.4, 0.4, 9.9, 14);
        look("line_wide", 15.6, 5.0, 15.8, 16.2, 0.0, 9.8, 14);
        client(2, (mc, server, player) -> mc.options.hideGui = false);
        open("sawmill", 11, 0, 16);
        open("hammer", 17, 0, 16);
        open("cams", 18, 0, 11);
        server(5, (mc, server, player) -> {
            player.getInventory().clearContent();
            int slot = 0;
            for (var item : Clockwork.tab()) {
                if (slot < 36) {
                    player.getInventory().setItem(slot++, item.get());
                }
            }
        });
        client(8, (mc, server, player) -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        client(3, (mc, server, player) -> shot(mc, "clock_gui_pack"));
        client(3, (mc, server, player) -> mc.setScreen(null));
        server(8, (mc, server, player) -> {
            player.getInventory().clearContent();
            int slot = 0;
            int skip = 0;
            for (var item : Clockwork.tab()) {
                if (skip++ >= 20 && slot < 36) {
                    player.getInventory().setItem(slot++, item.get());
                }
            }
        });
        client(8, (mc, server, player) -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        client(3, (mc, server, player) -> shot(mc, "clock_gui_pack2"));
        client(3, (mc, server, player) -> mc.setScreen(null));
        server(3, (mc, server, player) -> player.getInventory().clearContent());
        server(5, (mc, server, player) -> {
            ServerLevel level = server.overworld();
            ClockMachine hammer = (ClockMachine) level.getBlockEntity(o.offset(19, 0, 10));
            OtherSide.LOGGER.info("[clock demo] line: made {}, drum {}, {}; fps {}", hammer.items().getStackInSlot(ClockMachine.OUTPUT), DrumItem.energy(hammer.drum()), hammer.status(), mc.getFps());
        });
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.player == null || server == null || ++ticks < 40) {
            return;
        }
        if (STEPS.isEmpty()) {
            plan();
        }
        if (o != null && ticks % 4 == 0) { // someone at the crank
            server.execute(() -> {
                if (server.overworld().getBlockEntity(o.offset(2, 0, 16)) instanceof Generators.Crank crank) {
                    crank.wind(null);
                }
            });
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (step >= STEPS.size()) {
            mc.stop();
            return;
        }
        Step s = STEPS.get(step++);
        wait = s.after();
        UUID uuid = mc.player.getUUID();
        if (s.onServer()) {
            server.execute(() -> s.act().run(mc, server, server.getPlayerList().getPlayer(uuid)));
        } else {
            s.act().run(mc, server, server.getPlayerList().getPlayer(uuid));
        }
    }

    private static void view(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 at) {
        if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
        }
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {
        });
    }
}
