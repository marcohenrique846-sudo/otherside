package com.marco.otherside.clockwork;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 1.94.0: the clockwork ("sistema de corda"): turning made by hand, water, wind or steam is wound into springs, carried about in
 * drums or along shafts, traded by gears between force (torque) and turns, and let out to machines, on the beat of an
 * escapement and the pins of a cam cylinder when they are to work in turn. The numbers are {@link ClockConfig}'s; the
 * turning goes about in {@link ClockNet}.
 */
public final class Clockwork {

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OtherSide.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, OtherSide.MODID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, OtherSide.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, OtherSide.MODID);

    /** The energy wound in a drum. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> WOUND = OtherSide.DATA_COMPONENTS.registerComponentType("wound",
            b -> b.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));

    /** Every item of it, in the order of the creative tab. */
    private static final List<Supplier<ItemStack>> TAB = new ArrayList<>();

    // --- blocks

    public static final DeferredBlock<Generators.CrankBlock> HAND_CRANK = wood("hand_crank", Generators.CrankBlock::new);
    public static final DeferredBlock<Generators.WheelBlock> WATER_WHEEL = wood("water_wheel", Generators.WheelBlock::new);
    public static final DeferredBlock<Generators.MillBlock> WINDMILL = wood("windmill", Generators.MillBlock::new);
    public static final DeferredBlock<Generators.FurnaceBlock> EXPANSION_FURNACE = block("expansion_furnace", Generators.FurnaceBlock::new,
            metal().lightLevel(s -> s.getValue(Generators.FurnaceBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<Stores.WeightBlock> COUNTERWEIGHT = wood("counterweight", Stores.WeightBlock::new);
    public static final DeferredBlock<ShaftBlocks.Shaft> SHAFT = wood("shaft", ShaftBlocks.Shaft::new);
    public static final DeferredBlock<ShaftBlocks.Gearbox> GEARBOX = wood("gearbox", ShaftBlocks.Gearbox::new);
    public static final DeferredBlock<ShaftBlocks.Reduction> REDUCTION_GEAR = wood("reduction_gear", ShaftBlocks.Reduction::new);
    public static final DeferredBlock<ShaftBlocks.Clutch> CLUTCH = block("clutch", ShaftBlocks.Clutch::new, metal());
    public static final DeferredBlock<Stores.StandBlock> DRUM_STAND = wood("drum_stand", Stores.StandBlock::new);
    public static final DeferredBlock<Controls.EscapementBlock> ESCAPEMENT = wood("escapement", Controls.EscapementBlock::new);
    public static final DeferredBlock<Controls.CamBlock> CAM_CYLINDER = wood("cam_cylinder", Controls.CamBlock::new);
    public static final DeferredBlock<Controls.BellBlock> END_BELL = block("end_bell", Controls.BellBlock::new, metal().noCollission());
    public static final DeferredBlock<Carriers.BeltBlock> CONVEYOR = wood("conveyor", Carriers.BeltBlock::new);
    public static final DeferredBlock<Carriers.ArmBlock> MECHANICAL_ARM = block("mechanical_arm", Carriers.ArmBlock::new, metal());
    private static final VoxelShape TALL = Shapes.or(Block.box(0, 0, 0, 16, 9, 16), Block.box(1, 9, 1, 15, 16, 15));
    public static final DeferredBlock<ClockMachine.MachineBlock> SAWMILL = machine(MachineKind.SAWMILL, plain(), Block.box(0, 0, 0, 16, 11, 16));
    public static final DeferredBlock<ClockMachine.MachineBlock> GRINDER = machine(MachineKind.GRINDER, metal(), Shapes.or(Block.box(0, 0, 0, 16, 6, 16), Block.box(1, 6, 1, 15, 15, 15)));
    public static final DeferredBlock<ClockMachine.MachineBlock> STRAP_LOOM = machine(MachineKind.LOOM, plain(), TALL);
    public static final DeferredBlock<ClockMachine.MachineBlock> FORGE_HAMMER = machine(MachineKind.HAMMER, metal(), TALL);
    public static final DeferredBlock<ClockMachine.MachineBlock> SPRING_PRESS = machine(MachineKind.PRESS, metal(), TALL);

    // --- items

    public static final DeferredItem<Item> WOODEN_SPRING = item("wooden_spring");
    public static final DeferredItem<Item> COPPER_SPRING = item("copper_spring");
    public static final DeferredItem<Item> STEEL_SPRING = item("steel_spring");
    public static final DeferredItem<Item> ALLOY_SPRING = item("alloy_spring");
    public static final DeferredItem<DrumItem> WOODEN_DRUM = drum("wooden_drum", SpringTier.WOOD);
    public static final DeferredItem<DrumItem> COPPER_DRUM = drum("copper_drum", SpringTier.COPPER);
    public static final DeferredItem<DrumItem> STEEL_DRUM = drum("steel_drum", SpringTier.STEEL);
    public static final DeferredItem<DrumItem> ALLOY_DRUM = drum("alloy_drum", SpringTier.ALLOY);
    public static final DeferredItem<Item> WOODEN_GEAR = item("wooden_gear");
    public static final DeferredItem<Item> STEEL_GEAR = item("steel_gear");
    public static final DeferredItem<Item> DRIVE_STRAP = item("drive_strap");
    public static final DeferredItem<Item> IRON_DUST = item("iron_dust");
    public static final DeferredItem<Item> COPPER_DUST = item("copper_dust");
    public static final DeferredItem<Item> GOLD_DUST = item("gold_dust");
    public static final DeferredItem<Item> ALLOY_BLEND = item("alloy_blend");
    public static final DeferredItem<Item> STEEL_INGOT = item("steel_ingot");
    public static final DeferredItem<Item> ALLOY_INGOT = item("alloy_ingot");
    public static final DeferredItem<Item> IRON_PLATE = item("iron_plate");
    public static final DeferredItem<Item> COPPER_PLATE = item("copper_plate");
    public static final DeferredItem<Item> STEEL_PLATE = item("steel_plate");
    public static final DeferredItem<Item> ALLOY_PLATE = item("alloy_plate");

    // --- block entities, screens, recipes

    public static final Supplier<BlockEntityType<KineticBlockEntity>> SHAFT_ENTITY = entity("shaft", KineticBlockEntity::new, SHAFT, GEARBOX, REDUCTION_GEAR, CLUTCH);
    public static final Supplier<BlockEntityType<Generators.Crank>> CRANK_ENTITY = entity("hand_crank", Generators.Crank::new, HAND_CRANK);
    public static final Supplier<BlockEntityType<Generators.Wheel>> WHEEL_ENTITY = entity("water_wheel", Generators.Wheel::new, WATER_WHEEL);
    public static final Supplier<BlockEntityType<Generators.Mill>> MILL_ENTITY = entity("windmill", Generators.Mill::new, WINDMILL);
    public static final Supplier<BlockEntityType<Generators.Furnace>> FURNACE_ENTITY = entity("expansion_furnace", Generators.Furnace::new, EXPANSION_FURNACE);
    public static final Supplier<BlockEntityType<Stores.Weight>> WEIGHT_ENTITY = entity("counterweight", Stores.Weight::new, COUNTERWEIGHT);
    public static final Supplier<BlockEntityType<Stores.Stand>> STAND_ENTITY = entity("drum_stand", Stores.Stand::new, DRUM_STAND);
    public static final Supplier<BlockEntityType<Controls.Escapement>> ESCAPEMENT_ENTITY = entity("escapement", Controls.Escapement::new, ESCAPEMENT);
    public static final Supplier<BlockEntityType<Controls.Cams>> CAMS_ENTITY = entity("cam_cylinder", Controls.Cams::new, CAM_CYLINDER);
    public static final Supplier<BlockEntityType<Carriers.Belt>> BELT_ENTITY = entity("conveyor", Carriers.Belt::new, CONVEYOR);
    public static final Supplier<BlockEntityType<Carriers.Arm>> ARM_ENTITY = entity("mechanical_arm", Carriers.Arm::new, MECHANICAL_ARM);
    public static final Supplier<BlockEntityType<ClockMachine>> MACHINE_ENTITY = entity("clock_machine", ClockMachine::new, SAWMILL, GRINDER, STRAP_LOOM, FORGE_HAMMER, SPRING_PRESS);

    public static final Supplier<MenuType<ClockMachine.Menu>> MACHINE_MENU = MENUS.register("clock_machine", () -> IMenuTypeExtension.create(ClockMachine.Menu::new));
    public static final Supplier<MenuType<Controls.CamMenu>> CAM_MENU = MENUS.register("cam_cylinder", () -> IMenuTypeExtension.create(Controls.CamMenu::new));
    public static final Supplier<RecipeType<ClockRecipe>> RECIPE_TYPE = RECIPES.register("clockwork",
            () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "clockwork")));
    public static final Supplier<RecipeSerializer<ClockRecipe>> RECIPE_SERIALIZER = SERIALIZERS.register("clockwork", ClockRecipe.Serializer::new);

    private Clockwork() {
    }

    private static BlockBehaviour.Properties plain() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion();
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.COPPER).noOcclusion();
    }

    private static <T extends Block> DeferredBlock<T> wood(String id, Function<BlockBehaviour.Properties, T> make) {
        return block(id, make, plain());
    }

    private static <T extends Block> DeferredBlock<T> block(String id, Function<BlockBehaviour.Properties, T> make, BlockBehaviour.Properties properties) {
        DeferredBlock<T> block = OtherSide.BLOCKS.registerBlock(id, make, properties);
        var item = OtherSide.ITEMS.registerSimpleBlockItem(block);
        TAB.add(() -> new ItemStack(item.get()));
        return block;
    }

    private static DeferredBlock<ClockMachine.MachineBlock> machine(MachineKind kind, BlockBehaviour.Properties properties, VoxelShape shape) {
        return block(kind.id, p -> new ClockMachine.MachineBlock(kind, p, shape), properties);
    }

    private static DeferredItem<Item> item(String id) {
        DeferredItem<Item> item = OtherSide.ITEMS.registerSimpleItem(id);
        TAB.add(() -> new ItemStack(item.get()));
        return item;
    }

    private static DeferredItem<DrumItem> drum(String id, SpringTier tier) {
        DeferredItem<DrumItem> item = OtherSide.ITEMS.registerItem(id, p -> new DrumItem(tier, p), new Item.Properties().stacksTo(1));
        TAB.add(() -> new ItemStack(item.get()));
        TAB.add(() -> item.get().wound());
        return item;
    }

    @SuppressWarnings("DataFlowIssue")
    @SafeVarargs
    private static <T extends KineticBlockEntity> Supplier<BlockEntityType<T>> entity(String id, BlockEntityType.BlockEntitySupplier<T> make, Supplier<? extends Block>... blocks) {
        return ENTITIES.register(id, () -> {
            Block[] all = new Block[blocks.length];
            for (int i = 0; i < all.length; i++) {
                all[i] = blocks[i].get();
            }
            return BlockEntityType.Builder.of(make, all).build(null);
        });
    }

    /** What the creative tab shows of it. */
    public static List<Supplier<ItemStack>> tab() {
        return TAB;
    }

    public static DrumItem drum(SpringTier tier) {
        return switch (tier) {
            case WOOD -> WOODEN_DRUM.get();
            case COPPER -> COPPER_DRUM.get();
            case STEEL -> STEEL_DRUM.get();
            case ALLOY -> ALLOY_DRUM.get();
        };
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPES.register(modBus);
        SERIALIZERS.register(modBus);
        modBus.addListener(Clockwork::registerCapabilities);
    }

    /** Hoppers, belts, arms and other mods' pipes. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MACHINE_ENTITY.get(), (machine, side) -> machine.handler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, STAND_ENTITY.get(), (stand, side) -> stand.handler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BELT_ENTITY.get(), (belt, side) -> belt.handler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FURNACE_ENTITY.get(), (furnace, side) -> furnace.fuel);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FURNACE_ENTITY.get(), (furnace, side) -> furnace.tank);
    }
}
