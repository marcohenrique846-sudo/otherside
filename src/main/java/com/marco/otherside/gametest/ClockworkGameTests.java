package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.clockwork.Carriers;
import com.marco.otherside.clockwork.ClockConfig;
import com.marco.otherside.clockwork.ClockMachine;
import com.marco.otherside.clockwork.ClockNet;
import com.marco.otherside.clockwork.Clockwork;
import com.marco.otherside.clockwork.Controls;
import com.marco.otherside.clockwork.DrumItem;
import com.marco.otherside.clockwork.Generators;
import com.marco.otherside.clockwork.KineticBlock;
import com.marco.otherside.clockwork.MachineKind;
import com.marco.otherside.clockwork.ShaftBlocks;
import com.marco.otherside.clockwork.SpringTier;
import com.marco.otherside.clockwork.Stores;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** 1.94.0: the clockwork: the design document's numbers and rules, and its machines at work. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class ClockworkGameTests {

    private static final Direction E = Direction.EAST;

    private static BlockState at(Block block, Direction front) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, front) : state.setValue(KineticBlock.FACING, front);
    }

    private static BlockState shaft(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(ShaftBlocks.Shaft.AXIS, axis);
    }

    private static ItemStack drum(SpringTier tier, float energy) {
        ItemStack stack = new ItemStack(Clockwork.drum(tier));
        DrumItem.set(stack, energy);
        return stack;
    }

    private static Stores.Stand stand(GameTestHelper helper, BlockPos pos, Direction front, ItemStack drum) {
        helper.setBlock(pos, at(Clockwork.DRUM_STAND.get(), front));
        Stores.Stand stand = helper.getBlockEntity(pos);
        stand.setDrum(drum);
        return stand;
    }

    private static ClockMachine machine(GameTestHelper helper, BlockPos pos, Block block, Direction front, ItemStack in) {
        helper.setBlock(pos, at(block, front));
        ClockMachine machine = helper.getBlockEntity(pos);
        machine.items().setStackInSlot(ClockMachine.INPUT, in);
        return machine;
    }

    private static ItemStack out(ClockMachine machine) {
        return machine.items().getStackInSlot(ClockMachine.OUTPUT);
    }

    private static void near(GameTestHelper helper, double is, double should, double by, String what) {
        helper.assertTrue(Math.abs(is - should) <= by, what + ": " + is + ", should be " + should);
    }

    /** The document's table of springs and machines, as the config file starts. */
    @GameTest(template = "empty3x3")
    public static void testClockworkNumbers(GameTestHelper helper) {
        double[][] springs = {{1, 64, 64}, {2, 128, 256}, {4, 256, 1024}, {8, 512, 4096}};
        for (SpringTier tier : SpringTier.values()) {
            double[] n = springs[tier.ordinal()];
            near(helper, tier.torque(), n[0], 0.001, tier + " torque");
            near(helper, tier.turns(), n[1], 0.001, tier + " turns");
            near(helper, tier.energy(), n[2], 0.001, tier + " energy");
        }
        double[][] machines = {{1, 2}, {1, 4}, {2, 8}, {4, 16}, {8, 32}};
        for (MachineKind kind : MachineKind.values()) {
            near(helper, kind.torque(), machines[kind.ordinal()][0], 0.001, kind + " torque");
            near(helper, kind.energy(), machines[kind.ordinal()][1], 0.001, kind + " energy");
        }
        near(helper, SpringTier.STEEL.energy() / MachineKind.HAMMER.energy(), 64, 0.001, "Plates out of a full steel drum");
        near(helper, ClockNet.keeps(16), 1.0, 0.0001, "Kept over 16 blocks");
        near(helper, ClockNet.keeps(17), 0.95, 0.0001, "Kept over 17 blocks");
        near(helper, ClockNet.keeps(33), 0.9025, 0.0001, "Kept over 33 blocks");
        near(helper, ClockConfig.of(ClockConfig.PENDULUM[0]) + ClockConfig.of(ClockConfig.PENDULUM[1]) + ClockConfig.of(ClockConfig.PENDULUM[2]), 70, 0, "Pendulums (10, 20 and 40 ticks)");
        // every machine makes something, and steel and alloy springs come out of the press alone
        for (MachineKind kind : MachineKind.values()) {
            helper.assertTrue(helper.getLevel().getRecipeManager().getAllRecipesFor(Clockwork.RECIPE_TYPE.get()).stream().anyMatch(r -> r.value().machine().equals(kind.id)), "Recipes of " + kind);
        }
        for (Item spring : new Item[]{Clockwork.STEEL_SPRING.get(), Clockwork.ALLOY_SPRING.get()}) {
            helper.assertTrue(helper.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING).stream()
                    .noneMatch(r -> r.value().getResultItem(helper.getLevel().registryAccess()).is(spring)), spring + " is not made by hand");
        }
        helper.assertTrue(ClockMachine.find(helper.getLevel(), MachineKind.PRESS, new ItemStack(Clockwork.STEEL_PLATE.get(), 2)).result().is(Clockwork.STEEL_SPRING.get()), "The press makes steel springs");
        helper.assertTrue(ClockMachine.find(helper.getLevel(), MachineKind.SAWMILL, new ItemStack(Items.OAK_LOG)).result().is(Items.OAK_PLANKS), "The sawmill makes planks");
        helper.succeed();
    }

    /** A crank winds a wooden drum; a copper one is too strong for it, until a reduction gear stands between (as much energy, half the turns). */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testCrankAndReduction(GameTestHelper helper) {
        Stores.Stand[] stands = new Stores.Stand[3];
        Generators.Crank[] cranks = new Generators.Crank[3];
        for (int i = 0; i < 3; i++) {
            BlockPos at = new BlockPos(3, 2, 3 + 4 * i);
            helper.setBlock(at, at(Clockwork.HAND_CRANK.get(), E));
            helper.setBlock(at.east(), i == 2 ? at(Clockwork.REDUCTION_GEAR.get(), E) : shaft(Clockwork.SHAFT.get(), Direction.Axis.X));
            stands[i] = stand(helper, at.east(2), E, drum(i == 0 ? SpringTier.WOOD : SpringTier.COPPER, 0));
            cranks[i] = helper.getBlockEntity(at);
        }
        for (int t = 1; t <= 40; t++) {
            helper.runAtTickTime(t, () -> {
                for (Generators.Crank crank : cranks) {
                    crank.wind(null);
                }
            });
        }
        helper.runAtTickTime(60, () -> {
            near(helper, DrumItem.energy(stands[0].drum()), 10, 1.5, "Two and a half seconds of cranking into wood");
            near(helper, DrumItem.energy(stands[1].drum()), 0, 0, "A crank against a copper spring");
            near(helper, DrumItem.energy(stands[2].drum()), DrumItem.energy(stands[0].drum()), 0.3, "Through a reduction gear");
            helper.succeed();
        });
    }

    /** Machines run on the drum put in them or on the shaft; below their torque they stand, and a reduction gear gets them going. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testClockMachines(GameTestHelper helper) {
        ClockMachine saw = machine(helper, new BlockPos(2, 2, 2), Clockwork.SAWMILL.get(), Direction.NORTH, new ItemStack(Items.OAK_LOG, 4));
        saw.setDrum(drum(SpringTier.WOOD, 64));
        // a copper drum drives a hammer: straight, and through a reduction gear
        Stores.Stand weak = stand(helper, new BlockPos(2, 2, 6), E, drum(SpringTier.COPPER, 256));
        ClockMachine idle = machine(helper, new BlockPos(3, 2, 6), Clockwork.FORGE_HAMMER.get(), Direction.NORTH, new ItemStack(Clockwork.STEEL_INGOT.get(), 4));
        Stores.Stand strong = stand(helper, new BlockPos(2, 2, 10), E, drum(SpringTier.COPPER, 256));
        helper.setBlock(new BlockPos(3, 2, 10), at(Clockwork.REDUCTION_GEAR.get(), E));
        ClockMachine hammer = machine(helper, new BlockPos(4, 2, 10), Clockwork.FORGE_HAMMER.get(), Direction.NORTH, new ItemStack(Clockwork.STEEL_INGOT.get(), 4));
        ClockMachine loom = machine(helper, new BlockPos(2, 2, 14), Clockwork.STRAP_LOOM.get(), Direction.NORTH, new ItemStack(Items.STRING, 9));
        loom.setDrum(drum(SpringTier.COPPER, 256));
        ClockMachine grinder = machine(helper, new BlockPos(8, 2, 14), Clockwork.GRINDER.get(), Direction.NORTH, new ItemStack(Items.RAW_IRON, 3));
        grinder.setDrum(drum(SpringTier.WOOD, 64));
        ClockMachine press = machine(helper, new BlockPos(12, 2, 14), Clockwork.SPRING_PRESS.get(), Direction.NORTH, new ItemStack(Clockwork.STEEL_PLATE.get(), 2));
        press.setDrum(drum(SpringTier.ALLOY, 100));
        helper.runAtTickTime(240, () -> {
            helper.assertTrue(out(saw).is(Items.OAK_PLANKS) && out(saw).getCount() == 24, "24 planks: " + out(saw));
            near(helper, DrumItem.energy(saw.drum()), 56, 0.05, "Left in the sawmill's drum");
            helper.assertTrue(idle.status() == ClockMachine.Status.WEAK && out(idle).isEmpty(), "A hammer on a copper drum: " + idle.status());
            near(helper, DrumItem.energy(weak.drum()), 256, 0.01, "Left in the drum that is too weak");
            helper.assertTrue(out(hammer).is(Clockwork.STEEL_PLATE.get()) && out(hammer).getCount() == 4, "4 plates: " + out(hammer));
            near(helper, DrumItem.energy(strong.drum()), 256 - 64, 0.1, "Left in the drum behind the reduction gear");
            helper.assertTrue(out(loom).is(Clockwork.DRIVE_STRAP.get()) && out(loom).getCount() == 4 && loom.items().getStackInSlot(ClockMachine.INPUT).getCount() == 1, "4 straps: " + out(loom));
            helper.assertTrue(out(grinder).is(Clockwork.IRON_DUST.get()) && out(grinder).getCount() == 6, "6 dust: " + out(grinder));
            helper.assertTrue(out(press).is(Clockwork.STEEL_SPRING.get()), "A steel spring: " + out(press));
            near(helper, DrumItem.energy(press.drum()), 68, 0.05, "Left in the press's drum");
            helper.succeed();
        });
    }

    /** The ways are looked for once, and again only when a block changes; a clutch with a signal, or a shaft taken out, cuts them. */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "clockNet")
    public static void testShaftNetwork(GameTestHelper helper) {
        Stores.Stand stand = stand(helper, new BlockPos(1, 2, 3), E, drum(SpringTier.STEEL, 1024));
        for (int x = 2; x <= 6; x++) {
            helper.setBlock(new BlockPos(x, 2, 3), shaft(Clockwork.SHAFT.get(), Direction.Axis.X));
        }
        helper.setBlock(new BlockPos(7, 2, 3), Clockwork.GEARBOX.get());
        for (int z = 4; z <= 8; z++) {
            helper.setBlock(new BlockPos(7, 2, z), shaft(z == 6 ? Clockwork.CLUTCH.get() : Clockwork.SHAFT.get(), Direction.Axis.Z));
        }
        ClockMachine saw = machine(helper, new BlockPos(7, 2, 9), Clockwork.SAWMILL.get(), Direction.SOUTH, new ItemStack(Items.OAK_PLANKS, 64));
        int[] before = new int[2];
        helper.runAtTickTime(20, () -> before[0] = ClockNet.searches);
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(ClockNet.searches == before[0], "No new search while nothing changes: " + (ClockNet.searches - before[0]));
            helper.assertTrue(out(saw).getCount() > 0, "Turning goes round the corner");
            helper.assertTrue(helper.<com.marco.otherside.clockwork.KineticBlockEntity>getBlockEntity(new BlockPos(7, 2, 3)).speed() > 0.0F, "The gearbox goes round");
            helper.setBlock(new BlockPos(8, 2, 6), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(64, () -> before[1] = out(saw).getCount());
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(7, 2, 6)).getValue(ShaftBlocks.Clutch.POWERED), "The clutch has let go");
            helper.assertTrue(out(saw).getCount() == before[1] && saw.status() == ClockMachine.Status.NO_POWER, "Nothing goes through it: " + saw.status());
            helper.destroyBlock(new BlockPos(8, 2, 6));
        });
        helper.runAtTickTime(180, () -> {
            helper.assertTrue(out(saw).getCount() > before[1], "It takes hold again");
            near(helper, 1024 - DrumItem.energy(stand.drum()), out(saw).getCount() * 2, 2.01, "What the stand gave");
            helper.succeed();
        });
    }

    /** Behind an escapement a machine works once a beat: a short pendulum is quicker, and empties the drum sooner. */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testEscapementBeats(GameTestHelper helper) {
        ClockMachine[] saws = new ClockMachine[3];
        Stores.Stand[] stands = new Stores.Stand[3];
        for (int i = 0; i < 3; i++) {
            BlockPos at = new BlockPos(3, 2, 3 + 4 * i);
            stands[i] = stand(helper, at, E, drum(SpringTier.STEEL, 1024));
            helper.setBlock(at.east(), at(Clockwork.ESCAPEMENT.get(), E).setValue(Controls.EscapementBlock.PENDULUM, i));
            saws[i] = machine(helper, at.east(2), Clockwork.SAWMILL.get(), Direction.NORTH, new ItemStack(Items.OAK_PLANKS, 64));
        }
        helper.runAtTickTime(205, () -> {
            int[] done = {out(saws[0]).getCount(), out(saws[1]).getCount(), out(saws[2]).getCount()};
            helper.assertTrue(done[0] >= 18 && done[0] <= 21 && done[1] >= 9 && done[1] <= 11 && done[2] >= 4 && done[2] <= 6, "Beats of 10, 20 and 40 ticks: " + java.util.Arrays.toString(done));
            helper.assertTrue(DrumItem.energy(stands[0].drum()) < DrumItem.energy(stands[1].drum()) && DrumItem.energy(stands[1].drum()) < DrumItem.energy(stands[2].drum()), "The quicker empties it sooner");
            near(helper, 1024 - DrumItem.energy(stands[1].drum()), done[1] * 3, 3.1, "Two an operation and one a beat");
            helper.succeed();
        });
    }

    /** The document's program: take, turn right, let go, come back. */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testCamsMoveTheArm(GameTestHelper helper) {
        stand(helper, new BlockPos(3, 2, 8), E, drum(SpringTier.STEEL, 1024));
        helper.setBlock(new BlockPos(4, 2, 8), at(Clockwork.ESCAPEMENT.get(), E).setValue(Controls.EscapementBlock.PENDULUM, 0));
        BlockPos camsAt = new BlockPos(5, 2, 8);
        helper.setBlock(camsAt, at(Clockwork.CAM_CYLINDER.get(), Direction.SOUTH));
        Controls.Cams cams = helper.getBlockEntity(camsAt);
        BlockPos armAt = camsAt.north();
        helper.setBlock(armAt, at(Clockwork.MECHANICAL_ARM.get(), Direction.NORTH));
        Carriers.Arm arm = helper.getBlockEntity(armAt);
        arm.only(new ItemStack(Items.IRON_INGOT));
        helper.setBlock(armAt.north(), Blocks.CHEST);
        helper.setBlock(armAt.east(2), Blocks.CHEST); // (one block further off: it reaches there too)
        ChestBlockEntity from = helper.getBlockEntity(armAt.north());
        ChestBlockEntity to = helper.getBlockEntity(armAt.east(2));
        from.setItem(0, new ItemStack(Items.DIRT, 5));
        from.setItem(1, new ItemStack(Items.IRON_INGOT, 20));
        helper.assertTrue(cams.tracks(0) == 1 && cams.tracks(2) == 2 && cams.tracks(4) == 4 && cams.tracks(6) == 8, "It comes with the document's program");
        boolean[] seen = new boolean[1];
        helper.onEachTick(() -> seen[0] |= arm.turned() && arm.held().getCount() == 16);
        helper.runAtTickTime(95, () -> {
            helper.assertTrue(seen[0], "The arm turned with 16 ingots in hand");
            helper.assertTrue(to.getItem(0).is(Items.IRON_INGOT) && to.getItem(0).getCount() == 16, "Let go in the chest to the right: " + to.getItem(0));
            helper.assertTrue(from.getItem(0).getCount() == 5, "It takes only what it was told to");
        });
        helper.runAtTickTime(200, () -> {
            helper.assertTrue(to.getItem(0).getCount() == 20, "And the rest the second time round: " + to.getItem(0));
            helper.succeed();
        });
    }

    /** Cams beside a machine have it in hand: track 1 feeds, track 2 works. */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testCamsDriveAHammer(GameTestHelper helper) {
        stand(helper, new BlockPos(3, 2, 8), E, drum(SpringTier.STEEL, 1024));
        helper.setBlock(new BlockPos(4, 2, 8), at(Clockwork.ESCAPEMENT.get(), E).setValue(Controls.EscapementBlock.PENDULUM, 0));
        BlockPos camsAt = new BlockPos(5, 2, 8);
        helper.setBlock(camsAt, at(Clockwork.CAM_CYLINDER.get(), Direction.SOUTH));
        Controls.Cams cams = helper.getBlockEntity(camsAt);
        cams.setPins(Controls.Cams.bit(0, 0) | Controls.Cams.bit(2, 1) | Controls.Cams.bit(4, 0) | Controls.Cams.bit(6, 1));
        ClockMachine hammer = machine(helper, camsAt.north(), Clockwork.FORGE_HAMMER.get(), Direction.NORTH, new ItemStack(Items.IRON_INGOT, 10));
        hammer.setDrum(drum(SpringTier.STEEL, 1024));
        ClockMachine lazy = machine(helper, camsAt.above(), Clockwork.FORGE_HAMMER.get(), Direction.NORTH, ItemStack.EMPTY);
        helper.runAtTickTime(165, () -> {
            int made = out(hammer).getCount();
            helper.assertTrue(made == 4 && out(hammer).is(Clockwork.IRON_PLATE.get()), "Two plates a turn of the cylinder: " + made);
            helper.assertTrue(hammer.status() == ClockMachine.Status.CAMS && lazy.status() == ClockMachine.Status.IDLE, "Moved by the cams");
            helper.succeed();
        });
    }

    /** The end bell, the arm that trades a spent drum for a full one, and a stand that winds what a belt brings it. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testBellAndDrumSwap(GameTestHelper helper) {
        BlockPos sawAt = new BlockPos(8, 2, 8);
        ClockMachine saw = machine(helper, sawAt, Clockwork.SAWMILL.get(), Direction.EAST, new ItemStack(Items.OAK_PLANKS, 64));
        saw.setDrum(drum(SpringTier.WOOD, 12));
        BlockPos bell = sawAt.above();
        helper.setBlock(bell, at(Clockwork.END_BELL.get(), Direction.DOWN));
        BlockPos armAt = sawAt.west();
        helper.setBlock(armAt, at(Clockwork.MECHANICAL_ARM.get(), Direction.NORTH));
        helper.setBlock(armAt.north(), Blocks.CHEST);
        Carriers.Arm hand = helper.getBlockEntity(armAt);
        ChestBlockEntity chest = helper.getBlockEntity(armAt.north());
        chest.setItem(0, drum(SpringTier.WOOD, 3));
        chest.setItem(1, drum(SpringTier.WOOD, 64));
        hand.only(drum(SpringTier.WOOD, 64)); // (a wound one: it leaves the spent one be)
        helper.runAtTickTime(3, () -> {
            hand.cam(0);
            hand.cam(1);
            hand.cam(2);
            helper.assertTrue(DrumItem.full(hand.held()), "Drum with turns left: the arm keeps the full one");
            helper.assertFalse(helper.getBlockState(bell).getValue(Controls.BellBlock.POWERED), "No bell yet");
        });
        helper.runAtTickTime(180, () -> {
            helper.assertTrue(helper.getBlockState(bell).getValue(Controls.BellBlock.POWERED), "The bell rings at a tenth of the turns: " + DrumItem.energy(saw.drum()));
            hand.cam(2);
            helper.assertTrue(DrumItem.energy(saw.drum()) == 64.0F && hand.held().getItem() instanceof DrumItem && DrumItem.part(hand.held()) <= 0.1F, "A full drum for the spent one");
            hand.cam(3);
            hand.cam(2);
            helper.assertTrue(chest.getItem(1).getItem() instanceof DrumItem && hand.held().isEmpty(), "The spent one put away");
        });
        helper.runAtTickTime(190, () -> {
            helper.assertFalse(helper.getBlockState(bell).getValue(Controls.BellBlock.POWERED), "The bell is quiet again");
            helper.succeed();
        });
        // drums along a belt to a stand and, wound, out of it again
        BlockPos start = new BlockPos(2, 2, 13);
        helper.setBlock(start, Blocks.CHEST);
        helper.<ChestBlockEntity>getBlockEntity(start).setItem(0, drum(SpringTier.WOOD, 60));
        for (int i = 1; i <= 2; i++) {
            helper.setBlock(start.east(i), at(Clockwork.CONVEYOR.get(), E));
            helper.setBlock(start.east(3 + i), at(Clockwork.CONVEYOR.get(), E));
        }
        helper.setBlock(start.east(6), Blocks.CHEST);
        BlockPos standAt = start.east(3);
        stand(helper, standAt, Direction.NORTH, ItemStack.EMPTY);
        helper.setBlock(standAt.south(), at(Clockwork.DRUM_STAND.get(), Direction.NORTH));
        helper.<Stores.Stand>getBlockEntity(standAt.south()).setDrum(drum(SpringTier.STEEL, 200));
        helper.runAtTickTime(170, () -> helper.assertTrue(DrumItem.full(helper.<ChestBlockEntity>getBlockEntity(start.east(6)).getItem(0)), "A drum came wound out of the stand at the other end"));
    }

    /** The other generators: running water, wind, steam; and the weight on its rope, energy = weight x height. */
    @GameTest(template = "flat17", timeoutTicks = 500, skyAccess = true)
    public static void testGenerators(GameTestHelper helper) {
        // the wheel: dry at first, then water comes down beside it
        BlockPos wheelAt = new BlockPos(3, 3, 3);
        helper.setBlock(wheelAt, at(Clockwork.WATER_WHEEL.get(), Direction.SOUTH));
        Stores.Stand byWheel = stand(helper, wheelAt.south(), Direction.SOUTH, drum(SpringTier.COPPER, 0));
        Generators.Wheel wheel = helper.getBlockEntity(wheelAt);
        // steam
        BlockPos fireAt = new BlockPos(10, 2, 3);
        helper.setBlock(fireAt, at(Clockwork.EXPANSION_FURNACE.get(), Direction.NORTH));
        Generators.Furnace furnace = helper.getBlockEntity(fireAt);
        furnace.fuel.setStackInSlot(0, new ItemStack(Items.COAL, 2));
        Stores.Stand byFire = stand(helper, fireAt.south(), Direction.SOUTH, drum(SpringTier.ALLOY, 0));
        // the weight: wound by a stand, over a shaft of four free blocks
        BlockPos weightAt = new BlockPos(10, 6, 10);
        helper.setBlock(weightAt, at(Clockwork.COUNTERWEIGHT.get(), E));
        Stores.Weight weight = helper.getBlockEntity(weightAt);
        for (int i = 0; i < 2; i++) {
            helper.assertTrue(weight.add(new ItemStack(Items.IRON_BLOCK)), "Iron is a load");
        }
        helper.assertFalse(weight.add(new ItemStack(Items.STONE)), "Not iron and stone together");
        near(helper, weight.torque(), 2, 0, "Torque of 64 of weight");
        int drop = weight.drop();
        near(helper, weight.most(), 64 * drop, 0.01, "Weight x height");
        stand(helper, weightAt.west(), E, drum(SpringTier.STEEL, 1024));
        // the mill
        BlockPos millAt = new BlockPos(3, 5, 12);
        helper.setBlock(millAt, at(Clockwork.WINDMILL.get(), E));
        Generators.Mill mill = helper.getBlockEntity(millAt);
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(wheel.rate() == 0.0F && DrumItem.energy(byWheel.drum()) == 0.0F, "A dry wheel stands still");
            helper.assertTrue(DrumItem.energy(byFire.drum()) == 0.0F && !helper.getBlockState(fireAt).getValue(Generators.FurnaceBlock.LIT) && furnace.fuel.getStackInSlot(0).getCount() == 2, "No steam without water");
            helper.assertTrue(mill.rate() >= 8.0F && mill.rate() <= 24.0F && mill.torque() >= 1.0F && mill.torque() <= 4.0F, "The mill turns in the open: " + mill.rate());
            helper.setBlock(millAt.east().above(2), Blocks.STONE);
            helper.setBlock(new BlockPos(2, 6, 3), Blocks.WATER);
            furnace.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        });
        float[] was = new float[2];
        helper.runAtTickTime(150, () -> {
            helper.assertTrue(wheel.rate() == 16.0F, "Water beside it turns the wheel");
            was[0] = DrumItem.energy(byWheel.drum());
            was[1] = DrumItem.energy(byFire.drum());
        });
        helper.runAtTickTime(250, () -> {
            near(helper, DrumItem.energy(byWheel.drum()) - was[0], 80, 2, "Five seconds of the wheel");
            near(helper, DrumItem.energy(byFire.drum()) - was[1], 320, 7, "Five seconds of steam");
            helper.assertTrue(helper.getBlockState(fireAt).getValue(Generators.FurnaceBlock.LIT) && furnace.tank.getFluidAmount() < 3900 && furnace.fuel.getStackInSlot(0).getCount() == 1, "It burns coal and drinks water");
            helper.assertTrue(mill.rate() == 0.0F, "A stone in the sails' way stops the mill");
            near(helper, weight.left(), weight.most(), 0.5, "The weight is up");
            near(helper, weight.take(10000), 64 * drop, 0.5, "And gives back all that was put into it");
            helper.succeed();
        });
    }
}
