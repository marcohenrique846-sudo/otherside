package com.marco.otherside.energy;

import com.marco.otherside.OtherSide;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Solar energy: the Solar Panel (a block with its own screen) charges the Battery Pack put in it, faster with
 * Efficiency Chips and at once with the Creative Chip; the charged pack, worn on the back, powers the Energy Form
 * ({@link com.marco.otherside.accessory.ElectricForm}). The panels also power machines (the Electric Furnace) beside them
 * or joined to them by Cables ({@link EnergyNetwork}).
 */
public final class Energy {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OtherSide.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, OtherSide.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL = BLOCK_ENTITIES.register("solar_panel",
            () -> BlockEntityType.Builder.of(SolarPanelBlockEntity::new, OtherSide.SOLAR_PANEL.get()).build(null));
    public static final Supplier<MenuType<SolarPanelMenu>> SOLAR_PANEL_MENU = MENUS.register("solar_panel",
            () -> IMenuTypeExtension.create(SolarPanelMenu::new));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<ElectricFurnaceBlockEntity>> ELECTRIC_FURNACE = BLOCK_ENTITIES.register("electric_furnace",
            () -> BlockEntityType.Builder.of(ElectricFurnaceBlockEntity::new, OtherSide.ELECTRIC_FURNACE.get()).build(null));
    public static final Supplier<MenuType<ElectricFurnaceMenu>> ELECTRIC_FURNACE_MENU = MENUS.register("electric_furnace",
            () -> IMenuTypeExtension.create(ElectricFurnaceMenu::new));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<ItemCableBlockEntity>> ITEM_CABLE = BLOCK_ENTITIES.register("item_cable",
            () -> BlockEntityType.Builder.of(ItemCableBlockEntity::new, OtherSide.ITEM_CABLE.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<WireConnectorBlockEntity>> WIRE_CONNECTOR = BLOCK_ENTITIES.register("wire_connector",
            () -> BlockEntityType.Builder.of(WireConnectorBlockEntity::new, OtherSide.WIRE_CONNECTOR.get()).build(null));

    private Energy() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(Energy::registerCapabilities);
    }

    /** Hoppers and other mods' pipes see the Item Cable and the Electric Furnace as containers. */
    private static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, ITEM_CABLE.get(), ItemCableBlockEntity::handler);
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, ELECTRIC_FURNACE.get(), (furnace, side) -> furnace.handler());
    }
}
