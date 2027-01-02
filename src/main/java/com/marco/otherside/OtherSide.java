package com.marco.otherside;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.block.CageGlassBlock;
import com.marco.otherside.block.KeycardReaderBlock;
import com.marco.otherside.block.MysticCauldronBlock;
import com.marco.otherside.block.SapLogBlock;
import com.marco.otherside.block.SandSealBlock;
import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.AncientBladeEntity;
import com.marco.otherside.entity.BladeFamiliarEntity;
import com.marco.otherside.entity.ButterflyEntity;
import com.marco.otherside.entity.FairyEntity;
import com.marco.otherside.entity.AgentDroneEntity;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.marco.otherside.entity.FleshFishEntity;
import com.marco.otherside.entity.FleshRatEntity;
import com.marco.otherside.entity.StoneSentinelEntity;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.marco.otherside.entity.ConjuredBlockEntity;
import com.marco.otherside.entity.RedBatEntity;
import com.marco.otherside.item.BatWingsItem;
import com.marco.otherside.item.PowerBribeItem;
import com.marco.otherside.item.XRayMonocleItem;
import com.marco.otherside.item.OthersideItem;
import com.marco.otherside.item.EtherealGogglesItem;
import com.marco.otherside.entity.SpiritRiftEntity;
import com.marco.otherside.world.SpiritDimension;
import com.marco.otherside.accessory.AccessoryLevel;
import net.minecraft.core.component.DataComponentType;
import com.marco.otherside.item.SentinelShieldItem;
import com.marco.otherside.item.CompanionItem;
import com.marco.otherside.item.DuneCoreItem;
import com.marco.otherside.item.TentaclePackItem;
import com.marco.otherside.worldgen.FallenTreeFeature;
import com.marco.otherside.worldgen.LevelledJigsawStructure;
import com.marco.otherside.worldgen.SunkenJigsawStructure;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(OtherSide.MODID)
public class OtherSide {
    public static final String MODID = "otherside";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MODID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MODID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);

    /** Level and experience of an accessory, carried by its stack (see {@link AccessoryLevel}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AccessoryLevel>> ACCESSORY_LEVEL = DATA_COMPONENTS.registerComponentType(
            "accessory_level", builder -> builder.persistent(AccessoryLevel.CODEC).networkSynchronized(AccessoryLevel.STREAM_CODEC));

    /** Charge of a Battery Pack (see {@link com.marco.otherside.energy.BatteryPackItem}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE = DATA_COMPONENTS.registerComponentType(
            "charge", builder -> builder.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    /** The number of a creative-tab section marker (see {@link com.marco.otherside.item.SectionMarkerItem}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SECTION = DATA_COMPONENTS.registerComponentType(
            "section", builder -> builder.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    public static final DeferredItem<com.marco.otherside.item.SectionMarkerItem> SECTION_MARKER = ITEMS.register(
            "section_marker", () -> new com.marco.otherside.item.SectionMarkerItem(new Item.Properties().stacksTo(1)));

    // Solar energy: the Solar Panel, the Battery Pack and the chips (see com.marco.otherside.energy.Energy)
    public static final DeferredBlock<com.marco.otherside.energy.SolarPanelBlock> SOLAR_PANEL = BLOCKS.registerBlock(
            "solar_panel",
            com.marco.otherside.energy.SolarPanelBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(2.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> SOLAR_PANEL_ITEM = ITEMS.registerSimpleBlockItem("solar_panel", SOLAR_PANEL);
    public static final DeferredBlock<com.marco.otherside.energy.CableBlock> CABLE = BLOCKS.registerBlock(
            "cable",
            com.marco.otherside.energy.CableBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> CABLE_ITEM = ITEMS.registerSimpleBlockItem("cable", CABLE);
    public static final DeferredBlock<com.marco.otherside.energy.LowVoltageWireBlock> LOW_VOLTAGE_WIRE = BLOCKS.registerBlock(
            "low_voltage_wire",
            com.marco.otherside.energy.LowVoltageWireBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(0.3F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> LOW_VOLTAGE_WIRE_ITEM = ITEMS.register("low_voltage_wire",
            () -> new com.marco.otherside.energy.LowVoltageWireItem(LOW_VOLTAGE_WIRE.get(), new Item.Properties()));
    public static final DeferredBlock<com.marco.otherside.energy.WireConnectorBlock> WIRE_CONNECTOR = BLOCKS.registerBlock(
            "wire_connector",
            com.marco.otherside.energy.WireConnectorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(0.8F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
    );
    public static final DeferredItem<BlockItem> WIRE_CONNECTOR_ITEM = ITEMS.registerSimpleBlockItem("wire_connector", WIRE_CONNECTOR);
    // The Computer and its devices (see com.marco.otherside.computer.Computers)
    public static final DeferredBlock<com.marco.otherside.computer.ComputerBlock> COMPUTER = BLOCKS.registerBlock(
            "computer",
            com.marco.otherside.computer.ComputerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(2.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(com.marco.otherside.computer.ComputerBlock.SCREEN)
                            == com.marco.otherside.computer.ComputerBlock.Screen.OFF ? 0 : 7)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> COMPUTER_ITEM = ITEMS.registerSimpleBlockItem("computer", COMPUTER);
    public static final DeferredBlock<com.marco.otherside.computer.WifiRouterBlock> WIFI_ROUTER = BLOCKS.registerBlock(
            "wifi_router",
            com.marco.otherside.computer.WifiRouterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 3)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> WIFI_ROUTER_ITEM = ITEMS.registerSimpleBlockItem("wifi_router", WIFI_ROUTER);
    public static final DeferredBlock<com.marco.otherside.computer.MapTrackerBlock> MAP_TRACKER = BLOCKS.registerBlock(
            "map_tracker",
            com.marco.otherside.computer.MapTrackerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> MAP_TRACKER_ITEM = ITEMS.registerSimpleBlockItem("map_tracker", MAP_TRACKER);
    public static final DeferredItem<com.marco.otherside.computer.BasicProcessorItem> BASIC_PROCESSOR = ITEMS.register("basic_processor",
            () -> new com.marco.otherside.computer.BasicProcessorItem(new Item.Properties().stacksTo(1)));
    public static final DeferredBlock<com.marco.otherside.energy.ElectricFurnaceBlock> ELECTRIC_FURNACE = BLOCKS.registerBlock(
            "electric_furnace",
            com.marco.otherside.energy.ElectricFurnaceBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(com.marco.otherside.energy.ElectricFurnaceBlock.LIT) ? 12 : 0)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> ELECTRIC_FURNACE_ITEM = ITEMS.registerSimpleBlockItem("electric_furnace", ELECTRIC_FURNACE);
    public static final DeferredBlock<com.marco.otherside.energy.FurnaceCoolerBlock> FURNACE_COOLER = BLOCKS.registerBlock(
            "furnace_cooler",
            com.marco.otherside.energy.FurnaceCoolerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(2.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
    );
    public static final DeferredItem<BlockItem> FURNACE_COOLER_ITEM = ITEMS.registerSimpleBlockItem("furnace_cooler", FURNACE_COOLER);
    // The Electric Furnace's heating elements (one is needed for it to work) and chips
    public static final DeferredItem<com.marco.otherside.energy.HeaterItem> HEATER_1 = ITEMS.register("heater_1",
            () -> new com.marco.otherside.energy.HeaterItem(new Item.Properties().stacksTo(1), 1));
    public static final DeferredItem<com.marco.otherside.energy.HeaterItem> HEATER_2 = ITEMS.register("heater_2",
            () -> new com.marco.otherside.energy.HeaterItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), 2));
    public static final DeferredItem<com.marco.otherside.energy.HeaterItem> HEATER_3 = ITEMS.register("heater_3",
            () -> new com.marco.otherside.energy.HeaterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant(), 3));
    public static final DeferredItem<com.marco.otherside.energy.FurnaceChipItem> SPEED_CHIP = ITEMS.register("speed_chip",
            () -> new com.marco.otherside.energy.FurnaceChipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
                    com.marco.otherside.energy.FurnaceChipItem.Kind.SPEED));
    public static final DeferredItem<com.marco.otherside.energy.FurnaceChipItem> THERMAL_CHIP = ITEMS.register("thermal_chip",
            () -> new com.marco.otherside.energy.FurnaceChipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
                    com.marco.otherside.energy.FurnaceChipItem.Kind.THERMAL));
    public static final DeferredItem<com.marco.otherside.energy.FurnaceChipItem> ECONOMY_CHIP = ITEMS.register("economy_chip",
            () -> new com.marco.otherside.energy.FurnaceChipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
                    com.marco.otherside.energy.FurnaceChipItem.Kind.ECONOMY));
    public static final DeferredBlock<com.marco.otherside.energy.ItemCableBlock> ITEM_CABLE = BLOCKS.registerBlock(
            "item_cable",
            com.marco.otherside.energy.ItemCableBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.6F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
    );
    public static final DeferredItem<BlockItem> ITEM_CABLE_ITEM = ITEMS.registerSimpleBlockItem("item_cable", ITEM_CABLE);
    public static final DeferredItem<com.marco.otherside.energy.BatteryPackItem> BATTERY_PACK = ITEMS.register(
            "battery_pack",
            () -> new com.marco.otherside.energy.BatteryPackItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.RARE))
    );
    public static final DeferredItem<com.marco.otherside.energy.ChipItem> EFFICIENCY_CHIP = ITEMS.register(
            "efficiency_chip",
            () -> new com.marco.otherside.energy.ChipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), 1, false)
    );
    public static final DeferredItem<com.marco.otherside.energy.ChipItem> CREATIVE_CHIP = ITEMS.register(
            "creative_chip",
            () -> new com.marco.otherside.energy.ChipItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true), 0, true)
    );

    // Desert Boss & Structure Content
    /** 1.99.0: the throne of the Dune Guardian (in place of the Dune Altar). */
    public static final DeferredBlock<com.marco.otherside.block.SunThroneBlock> SUN_THRONE = BLOCKS.registerBlock(
            "sun_throne",
            com.marco.otherside.block.SunThroneBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .noOcclusion()
                    .lightLevel(state -> 6)
    );
    public static final DeferredItem<BlockItem> SUN_THRONE_ITEM = ITEMS.registerSimpleBlockItem("sun_throne", SUN_THRONE);

    static {
        // (altars of older worlds become empty thrones)
        ResourceLocation altar = ResourceLocation.fromNamespaceAndPath(MODID, "dune_altar");
        BLOCKS.addAlias(altar, ResourceLocation.fromNamespaceAndPath(MODID, "sun_throne"));
        ITEMS.addAlias(altar, ResourceLocation.fromNamespaceAndPath(MODID, "sun_throne"));
    }

    // 1.99.0: what the Pyramid of the Sun is built of (textures: tools/dune_199_blocks.py)
    public static final DeferredBlock<Block> DUNE_BRICKS = BLOCKS.registerBlock("dune_bricks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> DUNE_BRICKS_ITEM = ITEMS.registerSimpleBlockItem("dune_bricks", DUNE_BRICKS);
    public static final DeferredBlock<Block> DUNE_GLYPHS = BLOCKS.registerBlock("dune_glyphs", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> DUNE_GLYPHS_ITEM = ITEMS.registerSimpleBlockItem("dune_glyphs", DUNE_GLYPHS);
    public static final DeferredBlock<Block> DUNE_TRIM = BLOCKS.registerBlock("dune_trim", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> DUNE_TRIM_ITEM = ITEMS.registerSimpleBlockItem("dune_trim", DUNE_TRIM);
    public static final DeferredBlock<Block> DUNE_TILE = BLOCKS.registerBlock("dune_tile", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> DUNE_TILE_ITEM = ITEMS.registerSimpleBlockItem("dune_tile", DUNE_TILE);
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> DUNE_PILLAR = BLOCKS.registerBlock("dune_pillar", net.minecraft.world.level.block.RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> DUNE_PILLAR_ITEM = ITEMS.registerSimpleBlockItem("dune_pillar", DUNE_PILLAR);
    public static final DeferredBlock<Block> DUNE_LAMP = BLOCKS.registerBlock("dune_lamp", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().lightLevel(state -> 15));
    public static final DeferredItem<BlockItem> DUNE_LAMP_ITEM = ITEMS.registerSimpleBlockItem("dune_lamp", DUNE_LAMP);
    // 1.100.0: the Agent B-75's base (worldgen/base)
    public static final DeferredBlock<Block> B75_PLATING = BLOCKS.registerBlock("b75_plating", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> B75_PLATING_ITEM = ITEMS.registerSimpleBlockItem("b75_plating", B75_PLATING);
    public static final DeferredBlock<Block> B75_TILES = BLOCKS.registerBlock("b75_tiles", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> B75_TILES_ITEM = ITEMS.registerSimpleBlockItem("b75_tiles", B75_TILES);
    public static final DeferredBlock<Block> B75_HAZARD = BLOCKS.registerBlock("b75_hazard", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> B75_HAZARD_ITEM = ITEMS.registerSimpleBlockItem("b75_hazard", B75_HAZARD);
    public static final DeferredBlock<Block> B75_CIRCUIT = BLOCKS.registerBlock("b75_circuit", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().lightLevel(state -> 14));
    public static final DeferredItem<BlockItem> B75_CIRCUIT_ITEM = ITEMS.registerSimpleBlockItem("b75_circuit", B75_CIRCUIT);
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> B75_PILLAR = BLOCKS.registerBlock("b75_pillar", net.minecraft.world.level.block.RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> B75_PILLAR_ITEM = ITEMS.registerSimpleBlockItem("b75_pillar", B75_PILLAR);

    // Unbreakable vault seal: dissolves when the Dune Guardian dies
    public static final DeferredBlock<SandSealBlock> SAND_SEAL = BLOCKS.registerBlock(
            "sand_seal",
            SandSealBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
                    .lightLevel(state -> 4)
    );
    public static final DeferredItem<BlockItem> SAND_SEAL_ITEM = ITEMS.registerSimpleBlockItem("sand_seal", SAND_SEAL);

    public static final DeferredItem<DuneCoreItem> DUNE_CORE = ITEMS.registerItem(
            "dune_core",
            DuneCoreItem::new,
            new Item.Properties().rarity(Rarity.RARE).stacksTo(16)
    );

    public static final DeferredHolder<EntityType<?>, EntityType<DuneGuardianEntity>> DUNE_GUARDIAN = ENTITY_TYPES.register(
            "dune_guardian",
            () -> EntityType.Builder.of(DuneGuardianEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.95F)
                    .eyeHeight(1.62F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("dune_guardian")
    );

    /** 1.98.0: what her power leaves in the world: the marks, rings, obelisks, crescents and feathers. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.SandworkEntity>> SANDWORK = ENTITY_TYPES.register(
            "sandwork",
            () -> EntityType.Builder.<com.marco.otherside.entity.SandworkEntity>of(com.marco.otherside.entity.SandworkEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("sandwork")
    );

    public static final DeferredItem<Item> DUNE_GUARDIAN_SPAWN_EGG = ITEMS.register(
            "dune_guardian_spawn_egg",
            () -> new DeferredSpawnEggItem(DUNE_GUARDIAN, 0xD2B48C, 0x00E5FF, new Item.Properties())
    );

    // Agent B-75 (futuristic desert boss) Content
    public static final DeferredHolder<EntityType<?>, EntityType<AgentB75Entity>> AGENT_B75 = ENTITY_TYPES.register(
            "agent_b75",
            () -> EntityType.Builder.of(AgentB75Entity::new, MobCategory.MONSTER)
                    .sized(1.6F, 3.8F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("agent_b75")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<AgentDroneEntity>> AGENT_DRONE = ENTITY_TYPES.register(
            "agent_drone",
            () -> EntityType.Builder.of(AgentDroneEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.5F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("agent_drone")
    );

    public static final DeferredItem<Item> AGENT_B75_SPAWN_EGG = ITEMS.register(
            "agent_b75_spawn_egg",
            () -> new DeferredSpawnEggItem(AGENT_B75, 0x2B2D33, 0xFFB000, new Item.Properties())
    );

    // Flesh Fish Content
    public static final DeferredHolder<EntityType<?>, EntityType<FleshFishEntity>> FLESH_FISH = ENTITY_TYPES.register(
            "flesh_fish",
            () -> EntityType.Builder.of(FleshFishEntity::new, MobCategory.MONSTER)
                    .sized(0.5F, 0.4F)
                    .clientTrackingRange(8)
                    .build("flesh_fish")
    );

    public static final DeferredItem<Item> FLESH_FISH_SPAWN_EGG = ITEMS.register(
            "flesh_fish_spawn_egg",
            () -> new DeferredSpawnEggItem(FLESH_FISH, 0x9E2B2B, 0xE06666, new Item.Properties())
    );

    // Flesh Rat: mutated Flesh Fish
    public static final DeferredHolder<EntityType<?>, EntityType<FleshRatEntity>> FLESH_RAT = ENTITY_TYPES.register(
            "flesh_rat",
            () -> EntityType.Builder.of(FleshRatEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.75F)
                    .clientTrackingRange(8)
                    .build("flesh_rat")
    );

    public static final DeferredItem<Item> FLESH_RAT_SPAWN_EGG = ITEMS.register(
            "flesh_rat_spawn_egg",
            () -> new DeferredSpawnEggItem(FLESH_RAT, 0x6E1A1A, 0xC9A0A0, new Item.Properties())
    );

    // Flesh Lab: containment cages opened with a keycard
    public static final DeferredBlock<CageGlassBlock> CAGE_GLASS = BLOCKS.registerBlock(
            "cage_glass",
            CageGlassBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
    );
    public static final DeferredItem<BlockItem> CAGE_GLASS_ITEM = ITEMS.registerSimpleBlockItem("cage_glass", CAGE_GLASS);

    public static final DeferredBlock<KeycardReaderBlock> KEYCARD_READER = BLOCKS.registerBlock(
            "keycard_reader",
            KeycardReaderBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .noLootTable()
                    .lightLevel(state -> 4)
    );
    public static final DeferredItem<BlockItem> KEYCARD_READER_ITEM = ITEMS.registerSimpleBlockItem("keycard_reader", KEYCARD_READER);

    public static final DeferredItem<Item> LAB_KEYCARD = ITEMS.registerSimpleItem(
            "lab_keycard",
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    // Stone Temple: the Ancient Blade boss (a sword planted in the dais) and its reward
    public static final DeferredHolder<EntityType<?>, EntityType<AncientBladeEntity>> ANCIENT_BLADE = ENTITY_TYPES.register(
            "ancient_blade",
            () -> EntityType.Builder.of(AncientBladeEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 4.5F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("ancient_blade")
    );

    public static final DeferredItem<Item> ANCIENT_BLADE_SPAWN_EGG = ITEMS.register(
            "ancient_blade_spawn_egg",
            () -> new DeferredSpawnEggItem(ANCIENT_BLADE, 0x8A8F96, 0x4FE3FF, new Item.Properties())
    );


    // Reward: placed on the ground it becomes a pet blade that follows its owner
    public static final DeferredItem<CompanionItem> ANCIENT_SWORD = ITEMS.register(
            "ancient_sword",
            () -> new CompanionItem(OtherSide.BLADE_FAMILIAR, new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant())
    );

    public static final DeferredHolder<EntityType<?>, EntityType<BladeFamiliarEntity>> BLADE_FAMILIAR = ENTITY_TYPES.register(
            "blade_familiar",
            () -> EntityType.Builder.of(BladeFamiliarEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 1.2F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("blade_familiar")
    );

    // Boss theme of the Ancient Blade (intro + seamless loop, see client/sound)
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCIENT_BLADE_MUSIC = SOUND_EVENTS.register(
            "music.ancient_blade",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "music.ancient_blade"))
    );

    // The Computer switching on and off (tools/computer_sounds.py), one pair for each system
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_BOOT_BASIC = computerSound("boot_basic");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_SHUTDOWN_BASIC = computerSound("shutdown_basic");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_BOOT_SAF = computerSound("boot_saf");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_SHUTDOWN_SAF = computerSound("shutdown_saf");

    // The slash across the Ancestral Sword's title in its intro (tools/ancestral_sword_hud.py)
    public static final DeferredHolder<SoundEvent, SoundEvent> BLADE_SLASH = SOUND_EVENTS.register("ui.blade_slash",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "ui.blade_slash")));

    /** 1.85.0: the body growing back round the Rebirth robot (tools/rebirth_185_sounds.py). */
    public static final DeferredHolder<SoundEvent, SoundEvent> REBIRTH_FLESH = SOUND_EVENTS.register("rebirth.flesh",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "rebirth.flesh")));
    public static final DeferredHolder<SoundEvent, SoundEvent> REBIRTH_SNAP = SOUND_EVENTS.register("rebirth.snap",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "rebirth.snap")));
    public static final DeferredHolder<SoundEvent, SoundEvent> REBIRTH_HEART = SOUND_EVENTS.register("rebirth.heart",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "rebirth.heart")));

    private static DeferredHolder<SoundEvent, SoundEvent> computerSound(String name) {
        return SOUND_EVENTS.register("block.computer." + name,
                () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "block.computer." + name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> AGENT_B75_MUSIC = SOUND_EVENTS.register(
            "music.agent_b75",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "music.agent_b75"))
    );

    // Butterfly: harmless ambient flutterer of forests and plains
    public static final DeferredHolder<EntityType<?>, EntityType<ButterflyEntity>> BUTTERFLY = ENTITY_TYPES.register(
            "butterfly",
            () -> EntityType.Builder.of(ButterflyEntity::new, MobCategory.AMBIENT)
                    .sized(0.4F, 0.3F)
                    .clientTrackingRange(8)
                    .build("butterfly")
    );

    public static final DeferredItem<Item> BUTTERFLY_SPAWN_EGG = ITEMS.register(
            "butterfly_spawn_egg",
            () -> new DeferredSpawnEggItem(BUTTERFLY, 0xE8862A, 0x2A1A12, new Item.Properties())
    );

    // 1.92.0: the humpback whale, cruising the oceans (of the Spirit Dimension too); one can walk on her back
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.whale.HumpbackWhaleEntity>> HUMPBACK_WHALE = ENTITY_TYPES.register(
            "humpback_whale",
            () -> EntityType.Builder.of(com.marco.otherside.whale.HumpbackWhaleEntity::new, MobCategory.WATER_CREATURE)
                    .sized(2.8F, 2.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("humpback_whale")
    );

    public static final DeferredItem<Item> HUMPBACK_WHALE_SPAWN_EGG = ITEMS.register(
            "humpback_whale_spawn_egg",
            () -> new DeferredSpawnEggItem(HUMPBACK_WHALE, 0x42648A, 0xD3DDE1, new Item.Properties())
    );

    // 1.93.0: the tiger of the Hearthlands' jungles
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.TigerEntity>> TIGER = ENTITY_TYPES.register(
            "tiger",
            () -> EntityType.Builder.of(com.marco.otherside.entity.TigerEntity::new, MobCategory.CREATURE)
                    .sized(0.98F, 1.4F)
                    .eyeHeight(1.25F)
                    .clientTrackingRange(10)
                    .build("tiger")
    );

    public static final DeferredItem<Item> TIGER_SPAWN_EGG = ITEMS.register(
            "tiger_spawn_egg",
            () -> new DeferredSpawnEggItem(TIGER, 0xD47C26, 0x211815, new Item.Properties())
    );

    public static final DeferredHolder<SoundEvent, SoundEvent> TIGER_ROAR = tigerSound("roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIGER_GROWL = tigerSound("growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIGER_HURT = tigerSound("hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIGER_DEATH = tigerSound("death");

    // 1.95.0: the Frozen Spires (a biome of ice in the Nether), the ice monster and the dragons
    public static final DeferredBlock<Block> FROZEN_NETHERRACK = BLOCKS.registerSimpleBlock("frozen_netherrack",
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.NETHERRACK).mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6F));
    public static final DeferredItem<BlockItem> FROZEN_NETHERRACK_ITEM = ITEMS.registerSimpleBlockItem(FROZEN_NETHERRACK);
    public static final DeferredBlock<Block> GLOWING_ICE = BLOCKS.registerSimpleBlock("glowing_ice",
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BLUE_ICE).lightLevel(s -> 11).emissiveRendering((s, l, p) -> true));
    public static final DeferredItem<BlockItem> GLOWING_ICE_ITEM = ITEMS.registerSimpleBlockItem(GLOWING_ICE);
    public static final DeferredHolder<Feature<?>, com.marco.otherside.nether.FrozenGroundFeature> FROZEN_GROUND = FEATURES.register(
            "frozen_ground", () -> new com.marco.otherside.nether.FrozenGroundFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, com.marco.otherside.nether.IceSpiresFeature> ICE_SPIRES = FEATURES.register(
            "ice_spires", () -> new com.marco.otherside.nether.IceSpiresFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    public static final DeferredItem<com.marco.otherside.nether.IceBallItem> ICE_BALL = ITEMS.register("ice_ball",
            () -> new com.marco.otherside.nether.IceBallItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.IceBallEntity>> ICE_BALL_ENTITY = ENTITY_TYPES.register("ice_ball",
            () -> EntityType.Builder.<com.marco.otherside.nether.IceBallEntity>of(com.marco.otherside.nether.IceBallEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(5).build("ice_ball"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.DragonFireballEntity>> DRAGON_FIREBALL = ENTITY_TYPES.register("dragon_fireball",
            () -> EntityType.Builder.<com.marco.otherside.nether.DragonFireballEntity>of(com.marco.otherside.nether.DragonFireballEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F).clientTrackingRange(6).updateInterval(5).build("dragon_fireball"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.IceMonsterEntity>> ICE_MONSTER = ENTITY_TYPES.register("ice_monster",
            () -> EntityType.Builder.of(com.marco.otherside.nether.IceMonsterEntity::new, MobCategory.MONSTER)
                    .sized(0.95F, 2.45F).eyeHeight(2.05F).clientTrackingRange(8).build("ice_monster"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.NetherDragonEntity>> RED_DRAGON = dragon("red_dragon");
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.NetherDragonEntity>> SNOW_DRAGON = dragon("snow_dragon");
    // 1.96.0: what a tame dragon becomes with a Colossal Heart, its breath, and the bastion of ice where the heart is found
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.ColossalDragonEntity>> COLOSSAL_ICE_DRAGON = colossal("colossal_ice_dragon");
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.ColossalDragonEntity>> COLOSSAL_RED_DRAGON = colossal("colossal_red_dragon");
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.DragonOrbEntity>> DRAGON_ORB = ENTITY_TYPES.register("dragon_orb",
            () -> EntityType.Builder.<com.marco.otherside.nether.DragonOrbEntity>of(com.marco.otherside.nether.DragonOrbEntity::new, MobCategory.MISC)
                    .sized(1.2F, 1.2F).clientTrackingRange(10).updateInterval(3).build("dragon_orb"));
    public static final DeferredItem<Item> COLOSSAL_HEART = ITEMS.register("colossal_heart",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("item.otherside.colossal_heart.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
    // 1.98.0: the Dune Guardian
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_AWAKEN = sound("dune.awaken");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_ROAR = sound("dune.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_ENRAGE = sound("dune.enrage");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_SWING = sound("dune.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_CUT = sound("dune.cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_SLAM = sound("dune.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_CRESCENT = sound("dune.crescent");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_FLAP = sound("dune.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_DIVE = sound("dune.dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_FEATHERS = sound("dune.feathers");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_FEATHER_HIT = sound("dune.feather_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_CALL = sound("dune.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_OBELISK = sound("dune.obelisk");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_BURST = sound("dune.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_VORTEX = sound("dune.vortex");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_RAY = sound("dune.ray");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_SUN = sound("dune.sun");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_JUDGEMENT = sound("dune.judgement");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_STUNNED = sound("dune.stunned");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_AMBIENT = sound("dune.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_HURT = sound("dune.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_DEATH = sound("dune.death");
    // 1.104.0: what plays along with those, out of the game's own recordings (tools/dune_1104_sounds.py)
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_CRY = sound("dune.cry");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_EFFORT = sound("dune.effort");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_PLATE = sound("dune.plate");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_FADE = sound("dune.fade");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_RING = sound("dune.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_SLEEP = sound("dune.sleep");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_STIR = sound("dune.stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_EDGE = sound("dune.edge");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_BLOW = sound("dune.blow");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_GUST = sound("dune.gust");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_FALL = sound("dune.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_GOLD = sound("dune.gold");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_QUAKE = sound("dune.quake");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_SAND = sound("dune.sand");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_STEP = sound("dune.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_CLINK = sound("dune.clink");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_SISTRUM = sound("dune.sistrum");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_RISEN = sound("dune.risen");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_GLOW = sound("dune.glow");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_CHARGE = sound("dune.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_BURN = sound("dune.burn");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUNE_GONG = sound("dune.gong");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_ROAR = sound("dragon.roar");
    public static final DeferredBlock<Block> FROZEN_BRICKS = BLOCKS.registerSimpleBlock("frozen_bricks",
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.NETHER_BRICKS).mapColor(MapColor.COLOR_LIGHT_BLUE));
    public static final DeferredItem<BlockItem> FROZEN_BRICKS_ITEM = ITEMS.registerSimpleBlockItem(FROZEN_BRICKS);
    public static final DeferredHolder<StructureType<?>, StructureType<com.marco.otherside.nether.FrozenBastionStructure>> FROZEN_BASTION = STRUCTURE_TYPES.register(
            "frozen_bastion", () -> () -> com.marco.otherside.nether.FrozenBastionStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> FROZEN_BASTION_PIECE =
            STRUCTURE_PIECES.register("frozen_bastion", () -> com.marco.otherside.nether.FrozenBastionPiece::new);
    /** 1.98.0: the great pyramid of the Dune Guardian. */
    public static final DeferredHolder<StructureType<?>, StructureType<com.marco.otherside.worldgen.pyramid.SunPyramidStructure>> SUN_PYRAMID = STRUCTURE_TYPES.register(
            "sun_pyramid", () -> () -> com.marco.otherside.worldgen.pyramid.SunPyramidStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> SUN_PYRAMID_PIECE =
            STRUCTURE_PIECES.register("sun_pyramid", () -> com.marco.otherside.worldgen.pyramid.SunPyramidPiece::new);
    /** 1.100.0: the Agent B-75's base. */
    /** 1.106.0: the flesh bunker. */
    public static final DeferredHolder<StructureType<?>, StructureType<com.marco.otherside.worldgen.bunker.BunkerStructure>> BUNKER = STRUCTURE_TYPES.register(
            "flesh_bunker", () -> () -> com.marco.otherside.worldgen.bunker.BunkerStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> BUNKER_PIECE =
            STRUCTURE_PIECES.register("flesh_bunker", () -> com.marco.otherside.worldgen.bunker.BunkerPiece::new);
    /** 1.107.0: the Secret Garden, an island in the clouds over the Crimson Eden's ocean. */
    public static final DeferredHolder<StructureType<?>, StructureType<com.marco.otherside.eden.garden.SecretGardenStructure>> SECRET_GARDEN = STRUCTURE_TYPES.register(
            "secret_garden", () -> () -> com.marco.otherside.eden.garden.SecretGardenStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> SECRET_GARDEN_PIECE =
            STRUCTURE_PIECES.register("secret_garden", () -> com.marco.otherside.eden.garden.SecretGardenPiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<com.marco.otherside.worldgen.base.AgentBaseStructure>> AGENT_BASE = STRUCTURE_TYPES.register(
            "agent_base", () -> () -> com.marco.otherside.worldgen.base.AgentBaseStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> AGENT_BASE_PIECE =
            STRUCTURE_PIECES.register("agent_base", () -> com.marco.otherside.worldgen.base.AgentBasePiece::new);

    private static DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.ColossalDragonEntity>> colossal(String name) {
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.of(com.marco.otherside.nether.ColossalDragonEntity::new, MobCategory.CREATURE)
                .sized(3.3F, 5.7F).eyeHeight(5.2F).clientTrackingRange(16).updateInterval(2).fireImmune().build(name));
    }

    // 1.101.0: what a Flesh Rat becomes after ten meals, and the two of the Spirit Dimension's night
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.beast.FleshBruteEntity>> FLESH_BRUTE = ENTITY_TYPES.register("flesh_brute",
            () -> EntityType.Builder.of(com.marco.otherside.beast.FleshBruteEntity::new, MobCategory.MONSTER).sized(1.35F, 3.1F).eyeHeight(2.9F).clientTrackingRange(10).build("flesh_brute"));
    public static final DeferredItem<Item> FLESH_BRUTE_SPAWN_EGG = ITEMS.register("flesh_brute_spawn_egg", () -> new DeferredSpawnEggItem(FLESH_BRUTE, 0xB95468, 0xE2DCC2, new Item.Properties()));
    // 1.105.0: the crocodiles: the green one of swamps, rivers and lakes, and the Crimson Eden's red one, which breathes fire
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.beast.CrocodileEntity>> CROCODILE = ENTITY_TYPES.register("crocodile",
            () -> EntityType.Builder.of(com.marco.otherside.beast.CrocodileEntity::new, MobCategory.CREATURE).sized(1.3F, 0.85F).eyeHeight(0.7F).clientTrackingRange(10).build("crocodile"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.beast.CrocodileEntity>> CRIMSON_CROCODILE = ENTITY_TYPES.register("crimson_crocodile",
            () -> EntityType.Builder.of(com.marco.otherside.beast.CrocodileEntity::new, MobCategory.CREATURE).sized(1.55F, 1.0F).eyeHeight(0.85F).fireImmune().clientTrackingRange(10).build("crimson_crocodile"));
    public static final DeferredItem<Item> CROCODILE_SPAWN_EGG = ITEMS.register("crocodile_spawn_egg", () -> new DeferredSpawnEggItem(CROCODILE, 0x5A6433, 0xC5B573, new Item.Properties()));
    public static final DeferredItem<Item> CRIMSON_CROCODILE_SPAWN_EGG = ITEMS.register("crimson_crocodile_spawn_egg", () -> new DeferredSpawnEggItem(CRIMSON_CROCODILE, 0x8C1C16, 0xFAD098, new Item.Properties()));
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_GROWL = sound("crocodile.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_HISS = sound("crocodile.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_BITE = sound("crocodile.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_DEATH = sound("crocodile.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_FIRE_BREATH = sound("crocodile.fire_breath");

    /** 1.106.0: the boss of the flesh bunker, and the blood it spits. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.flesh.FleshAmalgamEntity>> FLESH_AMALGAM = ENTITY_TYPES.register("flesh_amalgam",
            () -> EntityType.Builder.of(com.marco.otherside.flesh.FleshAmalgamEntity::new, MobCategory.MONSTER).sized(5.6F, 5.8F).eyeHeight(4.6F).fireImmune().clientTrackingRange(12).build("flesh_amalgam"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.flesh.BloodClotEntity>> BLOOD_CLOT = ENTITY_TYPES.register("blood_clot",
            () -> EntityType.Builder.<com.marco.otherside.flesh.BloodClotEntity>of(com.marco.otherside.flesh.BloodClotEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(6).updateInterval(4).build("blood_clot"));
    public static final DeferredItem<Item> FLESH_AMALGAM_SPAWN_EGG = ITEMS.register("flesh_amalgam_spawn_egg", () -> new DeferredSpawnEggItem(FLESH_AMALGAM, 0xA23A4C, 0xF0C9B0, new Item.Properties()));
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_AMBIENT = sound("flesh_amalgam.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_HURT = sound("flesh_amalgam.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_DEATH = sound("flesh_amalgam.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_ROAR = sound("flesh_amalgam.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_SWELL = sound("flesh_amalgam.swell");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_BURST = sound("flesh_amalgam.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_GULP = sound("flesh_amalgam.gulp");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_SPIT = sound("flesh_amalgam.spit");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_SPLAT = sound("flesh_amalgam.splat");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_LASH = sound("flesh_amalgam.lash");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_SLAM = sound("flesh_amalgam.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_AMALGAM_MUSIC = sound("music.flesh_amalgam");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_BRUTE_AMBIENT = sound("flesh_brute.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_BRUTE_HURT = sound("flesh_brute.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_BRUTE_DEATH = sound("flesh_brute.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLESH_BRUTE_ROAR = sound("flesh_brute.roar");
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.beast.HollowStalkerEntity>> HOLLOW_STALKER = ENTITY_TYPES.register("hollow_stalker",
            () -> EntityType.Builder.of(com.marco.otherside.beast.HollowStalkerEntity::new, MobCategory.MONSTER).sized(1.5F, 2.85F).eyeHeight(2.45F).clientTrackingRange(10).build("hollow_stalker"));
    public static final DeferredItem<Item> HOLLOW_STALKER_SPAWN_EGG = ITEMS.register("hollow_stalker_spawn_egg", () -> new DeferredSpawnEggItem(HOLLOW_STALKER, 0x241D22, 0x2222E6, new Item.Properties()));
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_STALKER_AMBIENT = sound("hollow_stalker.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_STALKER_HURT = sound("hollow_stalker.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_STALKER_DEATH = sound("hollow_stalker.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_STALKER_SCREAM = sound("hollow_stalker.scream");
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.beast.HollowDeerEntity>> HOLLOW_DEER = ENTITY_TYPES.register("hollow_deer",
            () -> EntityType.Builder.of(com.marco.otherside.beast.HollowDeerEntity::new, MobCategory.MONSTER).sized(1.35F, 2.2F).eyeHeight(2.05F).clientTrackingRange(10).build("hollow_deer"));
    public static final DeferredItem<Item> HOLLOW_DEER_SPAWN_EGG = ITEMS.register("hollow_deer_spawn_egg", () -> new DeferredSpawnEggItem(HOLLOW_DEER, 0x181C23, 0xBFB4B2, new Item.Properties()));
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEER_AMBIENT = sound("hollow_deer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEER_HURT = sound("hollow_deer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEER_DEATH = sound("hollow_deer.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEER_BELLOW = sound("hollow_deer.bellow");
    public static final DeferredItem<Item> ICE_MONSTER_SPAWN_EGG = ITEMS.register("ice_monster_spawn_egg",
            () -> new DeferredSpawnEggItem(ICE_MONSTER, 0x8FB0CC, 0x1B2C40, new Item.Properties()));
    public static final DeferredItem<Item> RED_DRAGON_SPAWN_EGG = ITEMS.register("red_dragon_spawn_egg",
            () -> new DeferredSpawnEggItem(RED_DRAGON, 0xA82A2A, 0xE8B23A, new Item.Properties()));
    public static final DeferredItem<Item> SNOW_DRAGON_SPAWN_EGG = ITEMS.register("snow_dragon_spawn_egg",
            () -> new DeferredSpawnEggItem(SNOW_DRAGON, 0xDCE9F2, 0x5FA8D8, new Item.Properties()));
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE_MONSTER_AMBIENT = sound("ice_monster.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE_MONSTER_HURT = sound("ice_monster.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE_MONSTER_DEATH = sound("ice_monster.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_AMBIENT = sound("dragon.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_GROWL = sound("dragon.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_HURT = sound("dragon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_DEATH = sound("dragon.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_FLAP = sound("dragon.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_SPIT_FIRE = sound("dragon.spit_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_SPIT_ICE = sound("dragon.spit_ice");

    private static DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.nether.NetherDragonEntity>> dragon(String name) {
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.of(com.marco.otherside.nether.NetherDragonEntity::new, MobCategory.CREATURE)
                .sized(1.2F, 1.45F).eyeHeight(1.25F).clientTrackingRange(10).fireImmune().build(name));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, name)));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> tigerSound(String name) {
        return SOUND_EVENTS.register("tiger." + name,
                () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "tiger." + name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_SONG = whaleSound("song");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_BLOW = whaleSound("blow");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_HURT = whaleSound("hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_SURFACE = whaleSound("surface");

    private static DeferredHolder<SoundEvent, SoundEvent> whaleSound(String name) {
        return SOUND_EVENTS.register("whale." + name,
                () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "whale." + name)));
    }

    public static final DeferredItem<Item> BUTTERFLY_BODY = ITEMS.registerSimpleItem("butterfly_body", new Item.Properties());

    // Fallen trees with Mystic Sap, the Mystic Cauldron and the Fairy Crystal
    public static final DeferredBlock<SapLogBlock> SAP_LOG = BLOCKS.registerBlock(
            "sap_log",
            SapLogBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()
                    .lightLevel(state -> state.getValue(SapLogBlock.SAP) ? 5 : 0)
    );
    public static final DeferredItem<BlockItem> SAP_LOG_ITEM = ITEMS.registerSimpleBlockItem("sap_log", SAP_LOG);

    public static final DeferredBlock<MysticCauldronBlock> MYSTIC_CAULDRON = BLOCKS.registerBlock(
            "mystic_cauldron",
            MysticCauldronBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(MysticCauldronBlock.STAGE) > 0 ? 7 : 2)
    );
    public static final DeferredItem<BlockItem> MYSTIC_CAULDRON_ITEM = ITEMS.registerSimpleBlockItem("mystic_cauldron", MYSTIC_CAULDRON);

    // 1.75.0: the Soul Altar (dark wood, little souls round a circle) and the seal it puts Divine Ward on armor with
    public static final DeferredBlock<com.marco.otherside.block.SoulAltarBlock> SOUL_ALTAR = BLOCKS.registerBlock(
            "soul_altar",
            com.marco.otherside.block.SoulAltarBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(2.5F)
                    .noOcclusion()
                    .sound(SoundType.WOOD)
                    .lightLevel(state -> 9)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
    );
    public static final DeferredItem<BlockItem> SOUL_ALTAR_ITEM = ITEMS.register(
            "soul_altar", () -> new BlockItem(SOUL_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));
    @SuppressWarnings("DataFlowIssue")
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.marco.otherside.block.SoulAltarBlockEntity>> SOUL_ALTAR_ENTITY =
            BLOCK_ENTITIES.register("soul_altar", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    com.marco.otherside.block.SoulAltarBlockEntity::new, SOUL_ALTAR.get()).build(null));
    public static final DeferredItem<com.marco.otherside.item.DivineSealItem> DIVINE_SEAL = ITEMS.register(
            "divine_seal", () -> new com.marco.otherside.item.DivineSealItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    // 1.77.0: the keyhole in the lake pavilion's floor (set only by the island's generator) and its key
    public static final DeferredBlock<com.marco.otherside.block.ArcaneKeyholeBlock> ARCANE_KEYHOLE = BLOCKS.registerBlock(
            "arcane_keyhole",
            com.marco.otherside.block.ArcaneKeyholeBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .lightLevel(state -> 10)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
    );
    public static final DeferredItem<com.marco.otherside.item.MageKeyItem> ARCHMAGE_KEY = ITEMS.register(
            "archmage_key", () -> new com.marco.otherside.item.MageKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    public static final DeferredItem<Item> MYSTIC_SAP = ITEMS.registerSimpleItem(
            "mystic_sap", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<Item> FAIRY_CRYSTAL = ITEMS.registerSimpleItem(
            "fairy_crystal", new Item.Properties().rarity(Rarity.RARE).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    public static final DeferredHolder<Feature<?>, FallenTreeFeature> FALLEN_TREE = FEATURES.register(
            "fallen_tree", () -> new FallenTreeFeature(NoneFeatureConfiguration.CODEC));

    // Jigsaw sunk into the ground that only generates on dry, level ground (the Nightmare Pit)
    public static final DeferredHolder<StructureType<?>, StructureType<SunkenJigsawStructure>> SUNKEN_JIGSAW = STRUCTURE_TYPES.register(
            "sunken_jigsaw", () -> () -> SunkenJigsawStructure.CODEC);

    // Wide flat jigsaw the ground adapts to: floor at the ground's median height (the Ancient Blade's arena)
    public static final DeferredHolder<StructureType<?>, StructureType<LevelledJigsawStructure>> LEVELLED_JIGSAW = STRUCTURE_TYPES.register(
            "levelled_jigsaw", () -> () -> LevelledJigsawStructure.CODEC);

    // Fairy: Fairy Crystal + Butterfly Body; placed on the ground it follows its owner and grants 30 s of flight
    public static final DeferredHolder<EntityType<?>, EntityType<FairyEntity>> FAIRY_ENTITY = ENTITY_TYPES.register(
            "fairy",
            () -> EntityType.Builder.of(FairyEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.6F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("fairy")
    );

    public static final DeferredItem<CompanionItem> FAIRY = ITEMS.register(
            "fairy",
            () -> new CompanionItem(OtherSide.FAIRY_ENTITY, new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC))
    );

    // Agent B-75's Tentacle Pack: worn in the accessory panel's back slot
    public static final DeferredItem<TentaclePackItem> TENTACLE_PACK = ITEMS.register(
            "tentacle_pack",
            () -> new TentaclePackItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant())
    );

    // Stone Sentinel: the shield statue of the mountain-top temple, and its parrying shield
    public static final DeferredHolder<EntityType<?>, EntityType<StoneSentinelEntity>> STONE_SENTINEL = ENTITY_TYPES.register(
            "stone_sentinel",
            () -> EntityType.Builder.of(StoneSentinelEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 3.6F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("stone_sentinel")
    );

    public static final DeferredItem<Item> STONE_SENTINEL_SPAWN_EGG = ITEMS.register(
            "stone_sentinel_spawn_egg",
            () -> new DeferredSpawnEggItem(STONE_SENTINEL, 0x8A8A86, 0xC9A23A, new Item.Properties())
    );

    public static final DeferredItem<SentinelShieldItem> SENTINEL_SHIELD = ITEMS.register(
            "sentinel_shield",
            () -> new SentinelShieldItem(new Item.Properties()
                    .durability(560)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.BANNER_PATTERNS, net.minecraft.world.level.block.entity.BannerPatternLayers.EMPTY))
    );

    // Red Bat: rare bat variant of the caves; its wing + a Fairy Crystal make the Bat Wings (back accessory)
    public static final DeferredHolder<EntityType<?>, EntityType<RedBatEntity>> RED_BAT = ENTITY_TYPES.register(
            "red_bat",
            () -> EntityType.Builder.of(RedBatEntity::new, MobCategory.AMBIENT)
                    .sized(0.5F, 0.9F)
                    .clientTrackingRange(5)
                    .build("red_bat")
    );

    public static final DeferredItem<Item> RED_BAT_SPAWN_EGG = ITEMS.register(
            "red_bat_spawn_egg",
            () -> new DeferredSpawnEggItem(RED_BAT, 0x5A0E12, 0x1A0A0A, new Item.Properties())
    );

    public static final DeferredItem<Item> RED_BAT_WING = ITEMS.registerSimpleItem(
            "red_bat_wing", new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BatWingsItem> BAT_WINGS = ITEMS.register(
            "bat_wings",
            () -> new BatWingsItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC))
    );

    // X-Ray Vision: half a pair of glasses (one purple lens), worn in the head slot; sneak + R reveals the creatures around
    public static final DeferredItem<XRayMonocleItem> XRAY_MONOCLE = ITEMS.register(
            "xray_monocle",
            () -> new XRayMonocleItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC))
    );

    // Druid Gem Necklace: dropped by the Bone Nightmare, worn in the head slot; lets the Shapeshift spell work
    public static final DeferredItem<com.marco.otherside.item.DruidNecklaceItem> DRUID_NECKLACE = ITEMS.register(
            "druid_necklace",
            () -> new com.marco.otherside.item.DruidNecklaceItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC))
    );

    // The Spirit Dimension: Otherside, glowing scissors that cut a rift to it (and back)
    public static final DeferredHolder<EntityType<?>, EntityType<SpiritRiftEntity>> SPIRIT_RIFT = ENTITY_TYPES.register(
            "spirit_rift",
            () -> EntityType.Builder.<SpiritRiftEntity>of(SpiritRiftEntity::new, MobCategory.MISC)
                    .sized(1.2F, 2.4F)
                    .fireImmune()
                    .noSave()
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .build("spirit_rift")
    );

    // Ethereal Goggles: worn on the head, they show the Spirit Dimension's hidden animals
    public static final DeferredItem<EtherealGogglesItem> ETHEREAL_GOGGLES = ITEMS.register(
            "ethereal_goggles",
            () -> new EtherealGogglesItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.RARE))
    );

    // The portal of the Portal Guardian's temple (to the Spirit Dimension) and the key that opens it
    public static final DeferredBlock<com.marco.otherside.block.SpiritPortalBlock> SPIRIT_PORTAL = BLOCKS.registerBlock(
            "spirit_portal",
            com.marco.otherside.block.SpiritPortalBlock::new,
            BlockBehaviour.Properties.of()
                    .noCollission()
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 11)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
    );
    public static final DeferredItem<com.marco.otherside.item.PortalKeyItem> PORTAL_KEY = ITEMS.register(
            "portal_key",
            () -> new com.marco.otherside.item.PortalKeyItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant())
    );

    // 1.44.0: the Void Key (since 1.49.0 it only opens the Void Seal, and is found in the castle's chests)
    public static final DeferredItem<com.marco.otherside.item.VoidKeyItem> VOID_KEY = ITEMS.register(
            "void_key",
            () -> new com.marco.otherside.item.VoidKeyItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant())
    );

    // 1.49.0: the Star Atlas opens a galaxy in 3D; picking a world in it takes its holder there (the Void Castle among them)
    public static final DeferredItem<com.marco.otherside.item.StarAtlasItem> STAR_ATLAS = ITEMS.register(
            "star_atlas",
            () -> new com.marco.otherside.item.StarAtlasItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant())
    );
    /** 1.91.0: the Star Atlas as the older Mit leaves it: three more worlds and the leaves she had hidden. */
    public static final DeferredItem<com.marco.otherside.item.StarAtlasItem> RADIANT_ATLAS = ITEMS.register(
            "radiant_atlas",
            () -> new com.marco.otherside.item.StarAtlasItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant())
    );

    // Soul: dropped by every mob of the Spirit Dimension; 2 iron + 5 souls make the Otherside scissors
    public static final DeferredItem<Item> SOUL = ITEMS.register("soul", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, Item.TooltipContext context, java.util.List<net.minecraft.network.chat.Component> tooltip,
                net.minecraft.world.item.TooltipFlag flag) {
            tooltip.add(net.minecraft.network.chat.Component.translatable("item.otherside.soul.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });

    // Solid Soul: 9 souls packed together (and back)
    public static final DeferredItem<Item> SOLID_SOUL = ITEMS.register("solid_soul", () -> new Item(new Item.Properties().rarity(Rarity.RARE)) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, Item.TooltipContext context, java.util.List<net.minecraft.network.chat.Component> tooltip,
                net.minecraft.world.item.TooltipFlag flag) {
            tooltip.add(net.minecraft.network.chat.Component.translatable("item.otherside.solid_soul.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });

    // Grappling Hook: throws a hook that pulls the player to the block it catches on
    public static final DeferredItem<com.marco.otherside.item.GrapplingHookItem> GRAPPLING_HOOK = ITEMS.register(
            "grappling_hook",
            () -> new com.marco.otherside.item.GrapplingHookItem(new Item.Properties().durability(256).rarity(Rarity.UNCOMMON))
    );
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.GrapplingHookEntity>> GRAPPLING_HOOK_ENTITY = ENTITY_TYPES.register(
            "grappling_hook",
            () -> EntityType.Builder.<com.marco.otherside.entity.GrapplingHookEntity>of(com.marco.otherside.entity.GrapplingHookEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .noSave()
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build("grappling_hook")
    );

    // Grimoire: The Truth of Potential, worn in the accessory panel's book slot
    public static final DeferredItem<com.marco.otherside.item.GrimoireItem> GRIMOIRE = ITEMS.register(
            "grimoire",
            () -> new com.marco.otherside.item.GrimoireItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant(), 1.3F)
    );

    // 1.99.0: the Adventure Book, in place of the menu of key F6
    public static final DeferredItem<com.marco.otherside.item.AdventureBookItem> ADVENTURE_BOOK = ITEMS.register(
            "adventure_book",
            () -> new com.marco.otherside.item.AdventureBookItem(new Item.Properties().stacksTo(1))
    );

    // Magic Book: found in the abandoned taiga house; reading it unlocks magic
    public static final DeferredItem<com.marco.otherside.item.MagicBookItem> MAGIC_BOOK = ITEMS.register(
            "magic_book",
            () -> new com.marco.otherside.item.MagicBookItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true))
    );

    public static final DeferredItem<OthersideItem> OTHERSIDE = ITEMS.register(
            "otherside",
            () -> new OthersideItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true))
    );

    // Power Bribe: a glowing coin that raises the worn accessory one level
    public static final DeferredItem<PowerBribeItem> POWER_BRIBE = ITEMS.register(
            "power_bribe",
            () -> new PowerBribeItem(new Item.Properties()
                    .stacksTo(16)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true))
    );

    // Bone Nightmare: flying horse skull with two skeletal hands, asleep in the sunken Nightmare Pit
    public static final DeferredHolder<EntityType<?>, EntityType<BoneNightmareEntity>> BONE_NIGHTMARE = ENTITY_TYPES.register(
            "bone_nightmare",
            () -> EntityType.Builder.of(BoneNightmareEntity::new, MobCategory.MONSTER)
                    .sized(1.5F, 1.3F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("bone_nightmare")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<ConjuredBlockEntity>> CONJURED_BLOCK = ENTITY_TYPES.register(
            "conjured_block",
            () -> EntityType.Builder.<ConjuredBlockEntity>of(ConjuredBlockEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("conjured_block")
    );

    // Training Dummy: a straw dummy on a post that shows the damage of each hit
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.TrainingDummyEntity>> TRAINING_DUMMY_ENTITY = ENTITY_TYPES.register(
            "training_dummy",
            () -> EntityType.Builder.<com.marco.otherside.entity.TrainingDummyEntity>of(com.marco.otherside.entity.TrainingDummyEntity::new, MobCategory.MISC)
                    .sized(0.8F, 2.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("training_dummy")
    );

    public static final DeferredItem<com.marco.otherside.item.TrainingDummyItem> TRAINING_DUMMY = ITEMS.register(
            "training_dummy",
            () -> new com.marco.otherside.item.TrainingDummyItem(new Item.Properties().stacksTo(16))
    );

    public static final DeferredItem<Item> BONE_NIGHTMARE_SPAWN_EGG = ITEMS.register(
            "bone_nightmare_spawn_egg",
            () -> new DeferredSpawnEggItem(BONE_NIGHTMARE, 0xE6DCC0, 0x3FE0C8, new Item.Properties())
    );

    // 1.78.0: the colossus of the grey isle, as the bestiary knows it (the one that walks there is not an entity)
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.ColossusEntity>> ISLAND_COLOSSUS = ENTITY_TYPES.register(
            "island_colossus",
            () -> EntityType.Builder.<com.marco.otherside.entity.ColossusEntity>of(com.marco.otherside.entity.ColossusEntity::new, MobCategory.MISC)
                    .sized(4.0F, 3.4F)
                    .noSave()
                    .build("island_colossus")
    );

    // Little Angel: winged knight who comes down from the sky at his palace; fights its second half on clouds
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.LittleAngelEntity>> LITTLE_ANGEL = ENTITY_TYPES.register(
            "little_angel",
            () -> EntityType.Builder.<com.marco.otherside.entity.LittleAngelEntity>of(com.marco.otherside.entity.LittleAngelEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 4.6F)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("little_angel")
    );

    public static final DeferredItem<Item> LITTLE_ANGEL_SPAWN_EGG = ITEMS.register(
            "little_angel_spawn_egg",
            () -> new DeferredSpawnEggItem(LITTLE_ANGEL, 0xE9E7E1, 0xD9A531, new Item.Properties())
    );

    public static final DeferredBlock<com.marco.otherside.block.HeavenlyCloudBlock> HEAVENLY_CLOUD = BLOCKS.registerBlock(
            "heavenly_cloud",
            com.marco.otherside.block.HeavenlyCloudBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.WOOL)
                    .noLootTable()
                    .lightLevel(state -> 10)
                    .isValidSpawn((state, level, pos, type) -> false)
    );

    // Saf's castle: server racks, monitors, the automatic glass door, Saf (the castle's AI) and the castle's music
    public static final DeferredBlock<com.marco.otherside.block.ServerBlock> SERVER = BLOCKS.registerBlock(
            "server",
            com.marco.otherside.block.ServerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(com.marco.otherside.block.ServerBlock.BURNT) ? 0 : 4)
    );
    public static final DeferredItem<BlockItem> SERVER_ITEM = ITEMS.registerSimpleBlockItem("server", SERVER);

    public static final DeferredBlock<com.marco.otherside.block.MonitorBlock> MONITOR = BLOCKS.registerBlock(
            "monitor",
            com.marco.otherside.block.MonitorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(com.marco.otherside.block.MonitorBlock.SCREEN) == com.marco.otherside.block.MonitorBlock.Screen.OFF ? 0 : 7)
    );
    public static final DeferredItem<BlockItem> MONITOR_ITEM = ITEMS.registerSimpleBlockItem("monitor", MONITOR);

    public static final DeferredBlock<com.marco.otherside.block.GlassDoorBlock> GLASS_DOOR = BLOCKS.registerBlock(
            "glass_door",
            com.marco.otherside.block.GlassDoorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
    );
    public static final DeferredItem<BlockItem> GLASS_DOOR_ITEM = ITEMS.registerSimpleBlockItem("glass_door", GLASS_DOOR);
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.marco.otherside.block.GlassDoorBlockEntity>> GLASS_DOOR_ENTITY = BLOCK_ENTITIES.register(
            "glass_door",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.marco.otherside.block.GlassDoorBlockEntity::new, GLASS_DOOR.get()).build(null)
    );

    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.SafEntity>> SAF = ENTITY_TYPES.register(
            "saf",
            () -> EntityType.Builder.<com.marco.otherside.entity.SafEntity>of(com.marco.otherside.entity.SafEntity::new, MobCategory.MISC)
                    .sized(2.6F, 3.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build("saf")
    );

    // Saf's arena: her core (the boss), the shutter that locks the arena, and the processor she drops
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.SafCoreEntity>> SAF_CORE = ENTITY_TYPES.register(
            "saf_core",
            () -> EntityType.Builder.<com.marco.otherside.entity.SafCoreEntity>of(com.marco.otherside.entity.SafCoreEntity::new, MobCategory.MISC)
                    .sized(2.6F, 3.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("saf_core")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.SafArmEntity>> SAF_ARM = ENTITY_TYPES.register(
            "saf_arm",
            () -> EntityType.Builder.<com.marco.otherside.entity.SafArmEntity>of(com.marco.otherside.entity.SafArmEntity::new, MobCategory.MISC)
                    .sized(1.8F, 1.8F)
                    .fireImmune()
                    .noSave()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("saf_arm")
    );

    // 1.47.0: the seal over the Void Castle's arena gate, The Silhouette and its tornado
    public static final DeferredBlock<com.marco.otherside.block.VoidSealBlock> VOID_SEAL = BLOCKS.registerBlock(
            "void_seal",
            com.marco.otherside.block.VoidSealBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .lightLevel(state -> state.getValue(com.marco.otherside.block.VoidSealBlock.LOCK) ? 10 : 4)
    );
    // 1.48.0: the portals home set into the Void Castle island's ground
    public static final DeferredBlock<com.marco.otherside.block.VoidReturnPortalBlock> VOID_RETURN_PORTAL = BLOCKS.registerBlock(
            "void_return_portal",
            com.marco.otherside.block.VoidReturnPortalBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noCollission()
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .lightLevel(state -> 12)
    );
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.SilhouetteEntity>> SILHOUETTE = ENTITY_TYPES.register(
            "silhouette",
            () -> EntityType.Builder.<com.marco.otherside.entity.SilhouetteEntity>of(com.marco.otherside.entity.SilhouetteEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("silhouette")
    );
    public static final DeferredItem<Item> SILHOUETTE_SPAWN_EGG = ITEMS.register(
            "silhouette_spawn_egg",
            () -> new DeferredSpawnEggItem(SILHOUETTE, 0x0B0B10, 0xF4F4FF, new Item.Properties())
    );
    // 1.48.0: the knights who walk the Void Castle's halls
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.VoidKnightEntity>> VOID_KNIGHT = ENTITY_TYPES.register(
            "void_knight",
            () -> EntityType.Builder.<com.marco.otherside.entity.VoidKnightEntity>of(com.marco.otherside.entity.VoidKnightEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("void_knight")
    );
    public static final DeferredItem<Item> VOID_KNIGHT_SPAWN_EGG = ITEMS.register(
            "void_knight_spawn_egg",
            () -> new DeferredSpawnEggItem(VOID_KNIGHT, 0x1A1C22, 0x3FE0E8, new Item.Properties())
    );
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.SilhouetteTornadoEntity>> SILHOUETTE_TORNADO = ENTITY_TYPES.register(
            "silhouette_tornado",
            () -> EntityType.Builder.<com.marco.otherside.entity.SilhouetteTornadoEntity>of(com.marco.otherside.entity.SilhouetteTornadoEntity::new, MobCategory.MISC)
                    .sized(3.0F, 9.0F)
                    .fireImmune()
                    .noSave()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("silhouette_tornado")
    );
    /**
     * 1.58.0: the Little Angel's wing, worn on the back (see {@link com.marco.otherside.accessory.SeraphWing}); since 1.59.0
     * the only Seraph Wing (the one that fought beside the angel is gone).
     */
    public static final DeferredItem<com.marco.otherside.item.SeraphWingItem> SERAPH_WING_ITEM = ITEMS.register(
            "seraph_wing",
            () -> new com.marco.otherside.item.SeraphWingItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant())
    );
    /** 1.57.0: the Celestial Key, dropped by The Silhouette, opens the Sky Sanctuary. */
    public static final DeferredItem<com.marco.otherside.item.CelestialKeyItem> CELESTIAL_KEY = ITEMS.register(
            "celestial_key",
            () -> new com.marco.otherside.item.CelestialKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant())
    );

    /** 1.68.0: the Astral Key, given by Mit, opens the Void Castle in the Star Atlas. */
    public static final DeferredItem<com.marco.otherside.item.CelestialKeyItem> ASTRAL_KEY = ITEMS.register(
            "astral_key",
            () -> new com.marco.otherside.item.CelestialKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).fireResistant())
    );
    /** 1.68.0: Mit, by the fountain of the Fountain Plaza. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.MitEntity>> MIT = ENTITY_TYPES.register(
            "mit",
            () -> EntityType.Builder.<com.marco.otherside.entity.MitEntity>of(com.marco.otherside.entity.MitEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("mit")
    );
    /** 1.91.0: Mit grown up, hidden under the Fountain Island's park. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.MitOlderEntity>> MIT_OLDER = ENTITY_TYPES.register(
            "mit_older",
            () -> EntityType.Builder.<com.marco.otherside.entity.MitOlderEntity>of(com.marco.otherside.entity.MitOlderEntity::new, MobCategory.MISC)
                    .sized(0.68F, 1.95F * com.marco.otherside.entity.MitOlderEntity.GROWN)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("mit_older")
    );
    /** 1.68.0: the shopkeepers of the Fountain Plaza's stalls. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.PlazaMerchantEntity>> PLAZA_MERCHANT = ENTITY_TYPES.register(
            "plaza_merchant",
            () -> EntityType.Builder.<com.marco.otherside.entity.PlazaMerchantEntity>of(com.marco.otherside.entity.PlazaMerchantEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("plaza_merchant")
    );

    public static final DeferredBlock<com.marco.otherside.block.SafShutterBlock> SAF_SHUTTER = BLOCKS.registerBlock(
            "saf_shutter",
            com.marco.otherside.block.SafShutterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .noLootTable()
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> state.getValue(com.marco.otherside.block.SafShutterBlock.CLOSED))
    );

    public static final DeferredItem<com.marco.otherside.item.SafProcessorItem> SAF_PROCESSOR = ITEMS.register(
            "saf_processor",
            () -> new com.marco.otherside.item.SafProcessorItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant())
    );

    /** 1.76.0: the Little Angel's theme. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LITTLE_ANGEL_MUSIC = SOUND_EVENTS.register(
            "music.little_angel",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "music.little_angel"))
    );

    public static final DeferredHolder<SoundEvent, SoundEvent> SAF_BOSS_MUSIC = SOUND_EVENTS.register(
            "music.saf_boss",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "music.saf_boss"))
    );

    public static final DeferredHolder<SoundEvent, SoundEvent> SAF_CASTLE_MUSIC = SOUND_EVENTS.register(
            "music.saf_castle",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "music.saf_castle"))
    );

    // 1.42.0: the cyber-human race: the Surgery Table and the implants (cyber.Cyber)
    public static final DeferredBlock<com.marco.otherside.cyber.SurgeryTableBlock> SURGERY_TABLE = BLOCKS.registerBlock(
            "surgery_table",
            com.marco.otherside.cyber.SurgeryTableBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
    );
    public static final DeferredItem<BlockItem> SURGERY_TABLE_ITEM = ITEMS.register(
            "surgery_table", () -> new BlockItem(SURGERY_TABLE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    @SuppressWarnings("DataFlowIssue")
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.marco.otherside.cyber.SurgeryTableBlock.SurgeryTableBlockEntity>> SURGERY_TABLE_ENTITY =
            BLOCK_ENTITIES.register("surgery_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    com.marco.otherside.cyber.SurgeryTableBlock.SurgeryTableBlockEntity::new, SURGERY_TABLE.get()).build(null));
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> CYBER_OPTICS = implant("cyber_optics", com.marco.otherside.cyber.Implant.CYBER_OPTICS, Rarity.UNCOMMON);
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> NEURAL_ACCELERATOR = implant("neural_accelerator", com.marco.otherside.cyber.Implant.NEURAL_ACCELERATOR, Rarity.EPIC);
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> HYDRAULIC_ARMS = implant("hydraulic_arms", com.marco.otherside.cyber.Implant.HYDRAULIC_ARMS, Rarity.UNCOMMON);
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> SUBDERMAL_PLATING = implant("subdermal_plating", com.marco.otherside.cyber.Implant.SUBDERMAL_PLATING, Rarity.UNCOMMON);
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> REINFORCED_TENDONS = implant("reinforced_tendons", com.marco.otherside.cyber.Implant.REINFORCED_TENDONS, Rarity.UNCOMMON);

    // 1.83.0: the Arcane Door, scrap, the city's guns and implants
    public static final DeferredBlock<com.marco.otherside.block.ArcaneDoorBlock> ARCANE_DOOR = arcaneDoor("arcane_door", MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> ARCANE_DOOR_ITEM = arcaneDoorItem(ARCANE_DOOR);
    // 1.84.0: its variations (the same seal, other faces)
    public static final DeferredBlock<com.marco.otherside.block.ArcaneDoorBlock> CELESTIAL_ARCANE_DOOR = arcaneDoor("celestial_arcane_door", MapColor.QUARTZ);
    public static final DeferredItem<BlockItem> CELESTIAL_ARCANE_DOOR_ITEM = arcaneDoorItem(CELESTIAL_ARCANE_DOOR);
    public static final DeferredBlock<com.marco.otherside.block.ArcaneDoorBlock> INFERNAL_ARCANE_DOOR = arcaneDoor("infernal_arcane_door", MapColor.COLOR_BLACK);
    public static final DeferredItem<BlockItem> INFERNAL_ARCANE_DOOR_ITEM = arcaneDoorItem(INFERNAL_ARCANE_DOOR);
    public static final DeferredBlock<com.marco.otherside.block.ArcaneDoorBlock> DRUID_ARCANE_DOOR = arcaneDoor("druid_arcane_door", MapColor.COLOR_GREEN);
    public static final DeferredItem<BlockItem> DRUID_ARCANE_DOOR_ITEM = arcaneDoorItem(DRUID_ARCANE_DOOR);

    private static DeferredBlock<com.marco.otherside.block.ArcaneDoorBlock> arcaneDoor(String name, MapColor color) {
        return BLOCKS.registerBlock(name, com.marco.otherside.block.ArcaneDoorBlock::new,
                BlockBehaviour.Properties.of().mapColor(color).strength(3.0F, 6.0F).sound(SoundType.WOOD).noOcclusion()
                        .lightLevel(state -> state.getValue(com.marco.otherside.block.ArcaneDoorBlock.LOCK) > 0 ? 7 : 0)
                        .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    }

    private static DeferredItem<BlockItem> arcaneDoorItem(DeferredBlock<com.marco.otherside.block.ArcaneDoorBlock> door) {
        return ITEMS.register(door.getId().getPath(), () -> new net.minecraft.world.item.DoubleHighBlockItem(door.get(), new Item.Properties()));
    }

    // 1.86.0: the Hearthlands: the violet birch, the villagers and their guards
    public static final DeferredBlock<net.minecraft.world.level.block.LeavesBlock> VIOLET_BIRCH_LEAVES = BLOCKS.registerBlock("violet_birch_leaves",
            net.minecraft.world.level.block.LeavesBlock::new,
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BIRCH_LEAVES).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredItem<BlockItem> VIOLET_BIRCH_LEAVES_ITEM = ITEMS.registerSimpleBlockItem(VIOLET_BIRCH_LEAVES);
    public static final net.minecraft.world.level.block.grower.TreeGrower VIOLET_BIRCH_GROWER = new net.minecraft.world.level.block.grower.TreeGrower(
            "otherside_violet_birch", java.util.Optional.empty(), java.util.Optional.of(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH), java.util.Optional.empty());
    public static final DeferredBlock<net.minecraft.world.level.block.SaplingBlock> VIOLET_BIRCH_SAPLING = BLOCKS.registerBlock("violet_birch_sapling",
            p -> new net.minecraft.world.level.block.SaplingBlock(VIOLET_BIRCH_GROWER, p),
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BIRCH_SAPLING).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredItem<BlockItem> VIOLET_BIRCH_SAPLING_ITEM = ITEMS.registerSimpleBlockItem(VIOLET_BIRCH_SAPLING);
    // 1.88.0: the Violet Birch Forest's glowing leaves, giant crystals and its own flowers
    public static final DeferredBlock<com.marco.otherside.hearth.block.GlowingVioletLeavesBlock> GLOWING_VIOLET_BIRCH_LEAVES = BLOCKS.registerBlock(
            "glowing_violet_birch_leaves", com.marco.otherside.hearth.block.GlowingVioletLeavesBlock::new,
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BIRCH_LEAVES).mapColor(MapColor.COLOR_MAGENTA)
                    .lightLevel(s -> 9).emissiveRendering((s, l, p) -> true));
    public static final DeferredItem<BlockItem> GLOWING_VIOLET_BIRCH_LEAVES_ITEM = ITEMS.registerSimpleBlockItem(GLOWING_VIOLET_BIRCH_LEAVES);
    public static final DeferredBlock<Block> VIOLET_CRYSTAL = BLOCKS.registerSimpleBlock("violet_crystal",
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK).mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.5F, 6.0F).requiresCorrectToolForDrops().lightLevel(s -> 3));
    public static final DeferredItem<BlockItem> VIOLET_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(VIOLET_CRYSTAL);
    public static final DeferredBlock<Block> GLOWING_VIOLET_CRYSTAL = BLOCKS.registerSimpleBlock("glowing_violet_crystal",
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK).mapColor(MapColor.COLOR_MAGENTA)
                    .strength(2.5F, 6.0F).requiresCorrectToolForDrops().lightLevel(s -> 11).emissiveRendering((s, l, p) -> true));
    public static final DeferredItem<BlockItem> GLOWING_VIOLET_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(GLOWING_VIOLET_CRYSTAL);
    public static final DeferredBlock<com.marco.otherside.hearth.block.VioletFlowerBlock> LILAC_BELL = BLOCKS.registerBlock("lilac_bell",
            p -> new com.marco.otherside.hearth.block.VioletFlowerBlock(net.minecraft.world.effect.MobEffects.REGENERATION, 5.0F, 0, p),
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.ALLIUM).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredItem<BlockItem> LILAC_BELL_ITEM = ITEMS.registerSimpleBlockItem(LILAC_BELL);
    public static final DeferredBlock<com.marco.otherside.hearth.block.VioletFlowerBlock> STAR_LILY = BLOCKS.registerBlock("star_lily",
            p -> new com.marco.otherside.hearth.block.VioletFlowerBlock(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 8.0F, 18, p),
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OXEYE_DAISY).mapColor(MapColor.SNOW).lightLevel(s -> 6));
    public static final DeferredItem<BlockItem> STAR_LILY_ITEM = ITEMS.registerSimpleBlockItem(STAR_LILY);
    public static final DeferredBlock<com.marco.otherside.hearth.block.VioletFlowerBlock> AURA_BLOOM = BLOCKS.registerBlock("aura_bloom",
            p -> new com.marco.otherside.hearth.block.VioletFlowerBlock(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 6.0F, 26, p),
            BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CORNFLOWER).mapColor(MapColor.COLOR_CYAN).lightLevel(s -> 4));
    public static final DeferredItem<BlockItem> AURA_BLOOM_ITEM = ITEMS.registerSimpleBlockItem(AURA_BLOOM);
    public static final DeferredHolder<Feature<?>, com.marco.otherside.hearth.VioletCrystalFeature> VIOLET_CRYSTALS = FEATURES.register(
            "violet_crystals", () -> new com.marco.otherside.hearth.VioletCrystalFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.hearth.entity.HearthVillagerEntity>> HEARTH_VILLAGER = ENTITY_TYPES.register(
            "hearth_villager",
            () -> EntityType.Builder.<com.marco.otherside.hearth.entity.HearthVillagerEntity>of(com.marco.otherside.hearth.entity.HearthVillagerEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("hearth_villager")
    );
    // 1.87.0: the village builder and their hammer
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.hearth.entity.HearthBuilderEntity>> HEARTH_BUILDER = ENTITY_TYPES.register(
            "hearth_builder",
            () -> EntityType.Builder.<com.marco.otherside.hearth.entity.HearthBuilderEntity>of(com.marco.otherside.hearth.entity.HearthBuilderEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("hearth_builder")
    );
    public static final DeferredItem<Item> BUILDER_HAMMER = ITEMS.registerSimpleItem("builder_hammer", new Item.Properties().stacksTo(1));
    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.hearth.entity.HearthGuardEntity>> HEARTH_GUARD = ENTITY_TYPES.register(
            "hearth_guard",
            () -> EntityType.Builder.<com.marco.otherside.hearth.entity.HearthGuardEntity>of(com.marco.otherside.hearth.entity.HearthGuardEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("hearth_guard")
    );

    public static final DeferredItem<Item> SCRAP = ITEMS.registerSimpleItem("scrap");
    public static final DeferredItem<Item> ENERGY_CELL = ITEMS.registerSimpleItem("energy_cell");
    public static final DeferredItem<com.marco.otherside.city.TechGunItem> PULSE_PISTOL = gun("pulse_pistol", com.marco.otherside.city.TechGunItem.Kind.PISTOL);
    public static final DeferredItem<com.marco.otherside.city.TechGunItem> SCATTER_BLASTER = gun("scatter_blaster", com.marco.otherside.city.TechGunItem.Kind.SCATTER);
    public static final DeferredItem<com.marco.otherside.city.TechGunItem> PLASMA_RIFLE = gun("plasma_rifle", com.marco.otherside.city.TechGunItem.Kind.RIFLE);
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> SCANNER_EYE = implant("scanner_eye", com.marco.otherside.cyber.Implant.SCANNER_EYE, Rarity.RARE);
    public static final DeferredItem<com.marco.otherside.cyber.ImplantItem> REBIRTH_CORE = implant("rebirth_core", com.marco.otherside.cyber.Implant.REBIRTH_CORE, Rarity.EPIC);

    private static DeferredItem<com.marco.otherside.city.TechGunItem> gun(String name, com.marco.otherside.city.TechGunItem.Kind kind) {
        return ITEMS.register(name, () -> new com.marco.otherside.city.TechGunItem(kind, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    private static DeferredItem<com.marco.otherside.cyber.ImplantItem> implant(String name, com.marco.otherside.cyber.Implant implant, Rarity rarity) {
        return ITEMS.register(name, () -> new com.marco.otherside.cyber.ImplantItem(implant, new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    // 1.40.2: Saf's hologram (Data Server + Holographic Projector), the Stone Mimic,
    // the Spirit Dimension's music

    public static final DeferredBlock<com.marco.otherside.computer.DataServerBlock> DATA_SERVER = BLOCKS.registerBlock(
            "data_server",
            com.marco.otherside.computer.DataServerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 5)
    );
    public static final DeferredItem<BlockItem> DATA_SERVER_ITEM = ITEMS.registerSimpleBlockItem("data_server", DATA_SERVER);

    public static final DeferredBlock<com.marco.otherside.computer.HologramBlock> HOLO_PROJECTOR = BLOCKS.registerBlock(
            "holo_projector",
            com.marco.otherside.computer.HologramBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(2.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(com.marco.otherside.computer.HologramBlock.ACTIVE) ? 10 : 2)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
    );
    // since 1.42.0 a plain block item: the projector is only its base (a DoubleHighBlockItem would clear the block above)
    public static final DeferredItem<BlockItem> HOLO_PROJECTOR_ITEM = ITEMS.register(
            "holo_projector", () -> new BlockItem(HOLO_PROJECTOR.get(), new Item.Properties().rarity(Rarity.RARE)));

    @SuppressWarnings("DataFlowIssue")
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.marco.otherside.computer.HologramBlockEntity>> HOLO_PROJECTOR_ENTITY =
            BLOCK_ENTITIES.register("holo_projector", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    com.marco.otherside.computer.HologramBlockEntity::new, HOLO_PROJECTOR.get()).build(null));

    public static final DeferredHolder<EntityType<?>, EntityType<com.marco.otherside.entity.StoneMimicEntity>> STONE_MIMIC = ENTITY_TYPES.register(
            "stone_mimic",
            () -> EntityType.Builder.of(com.marco.otherside.entity.StoneMimicEntity::new, MobCategory.MONSTER)
                    .sized(0.98F, 1.0F)
                    .clientTrackingRange(8)
                    .build("stone_mimic")
    );

    public static final DeferredItem<Item> STONE_MIMIC_SPAWN_EGG = ITEMS.register(
            "stone_mimic_spawn_egg",
            () -> new DeferredSpawnEggItem(STONE_MIMIC, 0x7F7F7F, 0xB0302A, new Item.Properties())
    );

    public static final DeferredHolder<SoundEvent, SoundEvent> SPIRIT_MUSIC = SOUND_EVENTS.register(
            "music.spirit_dimension",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "music.spirit_dimension"))
    );

    // Creative Mode Tab
    // The mod's creative tab, grouped: accessories, boss rewards, materials, blocks, bosses, creatures
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> OTHERSIDE_TAB = CREATIVE_MODE_TABS.register("otherside", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.otherside"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> FAIRY.get().getDefaultInstance())
            .displayItems((parameters, output) -> com.marco.otherside.item.SectionMarkerItem.fill(output, java.util.List.of(
                    // the mod itself: the Spirit Dimension, magic, accessories, bosses, creatures
                    new com.marco.otherside.item.SectionMarkerItem.Section("otherside", java.util.List.of(
                            () -> new net.minecraft.world.item.ItemStack(OTHERSIDE.get()),
                            () -> new net.minecraft.world.item.ItemStack(SOUL.get()),
                            () -> new net.minecraft.world.item.ItemStack(SOLID_SOUL.get()),
                            () -> new net.minecraft.world.item.ItemStack(ETHEREAL_GOGGLES.get()),
                            () -> new net.minecraft.world.item.ItemStack(ADVENTURE_BOOK.get()),
                            () -> new net.minecraft.world.item.ItemStack(MAGIC_BOOK.get()),
                            () -> new net.minecraft.world.item.ItemStack(GRIMOIRE.get()),
                            () -> new net.minecraft.world.item.ItemStack(PORTAL_KEY.get()),
                            () -> new net.minecraft.world.item.ItemStack(VOID_KEY.get()),
                            () -> new net.minecraft.world.item.ItemStack(STAR_ATLAS.get()),
                            () -> new net.minecraft.world.item.ItemStack(RADIANT_ATLAS.get()),
                            () -> new net.minecraft.world.item.ItemStack(ASTRAL_KEY.get()),
                            () -> new net.minecraft.world.item.ItemStack(CELESTIAL_KEY.get()),
                            () -> new net.minecraft.world.item.ItemStack(XRAY_MONOCLE.get()),
                            () -> new net.minecraft.world.item.ItemStack(DRUID_NECKLACE.get()),
                            () -> new net.minecraft.world.item.ItemStack(FAIRY.get()),
                            () -> new net.minecraft.world.item.ItemStack(BAT_WINGS.get()),
                            () -> new net.minecraft.world.item.ItemStack(SERAPH_WING_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(TENTACLE_PACK.get()),
                            () -> new net.minecraft.world.item.ItemStack(ANCIENT_SWORD.get()),
                            () -> new net.minecraft.world.item.ItemStack(POWER_BRIBE.get()),
                            () -> new net.minecraft.world.item.ItemStack(SENTINEL_SHIELD.get()),
                            () -> new net.minecraft.world.item.ItemStack(GRAPPLING_HOOK.get()),
                            () -> new net.minecraft.world.item.ItemStack(TRAINING_DUMMY.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_CORE.get()),
                            () -> new net.minecraft.world.item.ItemStack(SAF_PROCESSOR.get()),
                            () -> new net.minecraft.world.item.ItemStack(CYBER_OPTICS.get()),
                            () -> new net.minecraft.world.item.ItemStack(NEURAL_ACCELERATOR.get()),
                            () -> new net.minecraft.world.item.ItemStack(HYDRAULIC_ARMS.get()),
                            () -> new net.minecraft.world.item.ItemStack(SUBDERMAL_PLATING.get()),
                            () -> new net.minecraft.world.item.ItemStack(REINFORCED_TENDONS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.PADDED_CAP.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.GAMBESON.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.PADDED_TROUSERS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.PADDED_BOOTS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.BONE_MAIL_COIF.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.BONE_MAIL_SHIRT.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.BONE_MAIL_LEGGINGS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.BONE_MAIL_BOOTS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.SPIRIT_WEAVE_HOOD.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.SPIRIT_WEAVE_ROBE.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.SPIRIT_WEAVE_LEGGINGS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.SubArmor.SPIRIT_WEAVE_SHOES.get()),
                            () -> new net.minecraft.world.item.ItemStack(LAB_KEYCARD.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.item.Curios.RIFT_COMPASS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.item.Curios.HOLLOW_EARTH.get()),
                            () -> new net.minecraft.world.item.ItemStack(FAIRY_CRYSTAL.get()),
                            () -> new net.minecraft.world.item.ItemStack(BUTTERFLY_BODY.get()),
                            () -> new net.minecraft.world.item.ItemStack(RED_BAT_WING.get()),
                            () -> new net.minecraft.world.item.ItemStack(MYSTIC_SAP.get()),
                            () -> new net.minecraft.world.item.ItemStack(SUN_THRONE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_BRICKS_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_GLYPHS_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_TRIM_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_TILE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_PILLAR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_LAMP_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(B75_PLATING_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(B75_TILES_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(B75_HAZARD_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(B75_CIRCUIT_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(B75_PILLAR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(SAND_SEAL_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(CAGE_GLASS_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(KEYCARD_READER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(SAP_LOG_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(MYSTIC_CAULDRON_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(SOUL_ALTAR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DIVINE_SEAL.get()),
                            () -> new net.minecraft.world.item.ItemStack(ARCHMAGE_KEY.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.MageAttire.HAT.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.MageAttire.ROBE.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.MageAttire.TROUSERS.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.armor.MageAttire.BOOTS.get()),
                            () -> new net.minecraft.world.item.ItemStack(SERVER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(MONITOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(GLASS_DOOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DUNE_GUARDIAN_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(AGENT_B75_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(ANCIENT_BLADE_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(STONE_SENTINEL_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(BONE_NIGHTMARE_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(LITTLE_ANGEL_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(FLESH_FISH_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(FLESH_RAT_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(BUTTERFLY_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(HUMPBACK_WHALE_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(TIGER_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(FLESH_BRUTE_SPAWN_EGG.get()), () -> new net.minecraft.world.item.ItemStack(FLESH_AMALGAM_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(CROCODILE_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(CRIMSON_CROCODILE_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(HOLLOW_STALKER_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(HOLLOW_DEER_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(ICE_MONSTER_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(RED_DRAGON_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(SNOW_DRAGON_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(COLOSSAL_HEART.get()),
                            () -> new net.minecraft.world.item.ItemStack(ICE_BALL.get()),
                            () -> new net.minecraft.world.item.ItemStack(FROZEN_NETHERRACK_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(FROZEN_BRICKS_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(GLOWING_ICE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(RED_BAT_SPAWN_EGG.get()),
                            () -> new net.minecraft.world.item.ItemStack(STONE_MIMIC_SPAWN_EGG.get()))),
                    // technology: solar energy, cables, machines
                    new com.marco.otherside.item.SectionMarkerItem.Section("tech", java.util.List.of(
                            () -> new net.minecraft.world.item.ItemStack(SOLAR_PANEL_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(CABLE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(LOW_VOLTAGE_WIRE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(WIRE_CONNECTOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(COMPUTER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(BASIC_PROCESSOR.get()),
                            () -> new net.minecraft.world.item.ItemStack(WIFI_ROUTER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(MAP_TRACKER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DATA_SERVER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(HOLO_PROJECTOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(SURGERY_TABLE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(ARCANE_DOOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(CELESTIAL_ARCANE_DOOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(INFERNAL_ARCANE_DOOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(DRUID_ARCANE_DOOR_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(VIOLET_BIRCH_LEAVES_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.VESPERITE.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.RAW_VESPERITE.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.ORE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.DEEP_ORE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.bench.SoulBench.ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.bench.SoulBench.SWORD.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.BERRIES.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.MOSS_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.CARPET_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.AZALEA_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.FLOWERING_AZALEA_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.LEAVES_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.FLOWERING_LEAVES_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.BLOSSOM_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.BIG_DRIPLEAF_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.VioletCaves.SMALL_DRIPLEAF_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.Flora.LOW_GRASS_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.Flora.BANANA.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.Flora.BANANA_SAPLING_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.Flora.BANANA_STEM_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(com.marco.otherside.flora.Flora.PINEAPPLE.get()),
                            () -> new net.minecraft.world.item.ItemStack(VIOLET_BIRCH_SAPLING_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(GLOWING_VIOLET_BIRCH_LEAVES_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(VIOLET_CRYSTAL_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(GLOWING_VIOLET_CRYSTAL_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(LILAC_BELL_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(STAR_LILY_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(AURA_BLOOM_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(BUILDER_HAMMER.get()),
                            () -> new net.minecraft.world.item.ItemStack(SCRAP.get()),
                            () -> new net.minecraft.world.item.ItemStack(ENERGY_CELL.get()),
                            () -> new net.minecraft.world.item.ItemStack(PULSE_PISTOL.get()),
                            () -> new net.minecraft.world.item.ItemStack(SCATTER_BLASTER.get()),
                            () -> new net.minecraft.world.item.ItemStack(PLASMA_RIFLE.get()),
                            () -> new net.minecraft.world.item.ItemStack(SCANNER_EYE.get()),
                            () -> new net.minecraft.world.item.ItemStack(REBIRTH_CORE.get()),
                            () -> new net.minecraft.world.item.ItemStack(ITEM_CABLE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(ELECTRIC_FURNACE_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(FURNACE_COOLER_ITEM.get()),
                            () -> new net.minecraft.world.item.ItemStack(HEATER_1.get()),
                            () -> new net.minecraft.world.item.ItemStack(HEATER_2.get()),
                            () -> new net.minecraft.world.item.ItemStack(HEATER_3.get()),
                            () -> new net.minecraft.world.item.ItemStack(SPEED_CHIP.get()),
                            () -> new net.minecraft.world.item.ItemStack(THERMAL_CHIP.get()),
                            () -> new net.minecraft.world.item.ItemStack(ECONOMY_CHIP.get()),
                            () -> new net.minecraft.world.item.ItemStack(BATTERY_PACK.get()),
                            com.marco.otherside.energy.BatteryPackItem::full,
                            () -> new net.minecraft.world.item.ItemStack(EFFICIENCY_CHIP.get()),
                            () -> new net.minecraft.world.item.ItemStack(CREATIVE_CHIP.get()))),
                    // 1.94.0: the clockwork
                    new com.marco.otherside.item.SectionMarkerItem.Section("clockwork", com.marco.otherside.clockwork.Clockwork.tab()),
                    // 1.104.0: the Crimson Eden
                    new com.marco.otherside.item.SectionMarkerItem.Section("bunker", com.marco.otherside.flesh.Bunker.tab()),
                    new com.marco.otherside.item.SectionMarkerItem.Section("eden", com.marco.otherside.eden.CrimsonEden.tab())))).build());

    public OtherSide(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerEntityAttributes);
        modEventBus.addListener(this::registerSpawnPlacements);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        com.marco.otherside.flora.Flora.register();
        com.marco.otherside.flora.VioletCaves.register(); // (1.102.0)
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.beast.HollowEntity::addSpawns);
        FEATURES.register(modEventBus);
        STRUCTURE_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        com.marco.otherside.energy.Energy.register(modEventBus);
        com.marco.otherside.clockwork.Clockwork.register(modEventBus);
        com.marco.otherside.bench.SoulBench.register(modEventBus); // (1.102.0)
        com.marco.otherside.eden.CrimsonEden.register(modEventBus); // (1.104.0)
        com.marco.otherside.rift.Rift.register(modEventBus);
        com.marco.otherside.item.Curios.init(); // (1.106.0)
        com.marco.otherside.flesh.Bunker.init();
        modEventBus.addListener(com.marco.otherside.flesh.Blood::register);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.rift.RiftFinder::forget);
        com.marco.otherside.deeds.Deeds.register(modEventBus); // (1.105.0)
        Accessories.register(modEventBus);
        com.marco.otherside.magic.Magic.register(modEventBus);
        com.marco.otherside.magic.Bestiary.register(modEventBus);
        com.marco.otherside.entity.TrainingDummyEntity.register(modEventBus);
        com.marco.otherside.entity.SafFight.register(modEventBus);
        com.marco.otherside.computer.Computers.register(modEventBus);
        com.marco.otherside.magic.Morph.register(modEventBus);
        com.marco.otherside.magic.Missions.register(modEventBus);
        com.marco.otherside.race.Races.register(modEventBus);
        com.marco.otherside.armor.Wardrobes.register(modEventBus);
        com.marco.otherside.cyber.Cyber.register(modEventBus);
        com.marco.otherside.reincarnation.Reincarnation.register(modEventBus);
        com.marco.otherside.world.VoidCastle.register(modEventBus);
        com.marco.otherside.world.AngelBurst.register(modEventBus);
        com.marco.otherside.world.AngelParticles.register(modEventBus);
        com.marco.otherside.magic.DivineWard.register();
        com.marco.otherside.armor.MageAttire.register(modEventBus);
        com.marco.otherside.world.IslandTravel.register();
        com.marco.otherside.world.AtlasKeeper.register();
        com.marco.otherside.world.StarAtlas.register(modEventBus);
        com.marco.otherside.world.SkySanctuary.register(modEventBus);
        com.marco.otherside.world.FountainPlaza.register(modEventBus);
        com.marco.otherside.world.ColossusIsle.register(modEventBus);
        com.marco.otherside.whale.WhaleBack.register();
        com.marco.otherside.world.ColossusBuild.register(modEventBus);
        // 1.79.0: the colossus is sculpted in the background, before it is first needed
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> net.minecraft.Util.backgroundExecutor()
                .execute(() -> com.marco.otherside.colossus.ColossusParts.shape(0)));
        com.marco.otherside.world.MitQuest.register(modEventBus);
        com.marco.otherside.world.OlderMitQuest.register(modEventBus);
        com.marco.otherside.world.RadiantIsles.register(modEventBus);
        com.marco.otherside.world.VoidArena.register(modEventBus);
        com.marco.otherside.world.VoidKnights.register();
        com.marco.otherside.command.OtsCommand.register();
        com.marco.otherside.world.WaterParticles.register(modEventBus);
        SpiritDimension.register();
        com.marco.otherside.world.GuardianTemple.register(modEventBus);
        com.marco.otherside.world.SpiritWeather.register(modEventBus);
        com.marco.otherside.world.WindWeather.register(modEventBus);
        com.marco.otherside.world.RainWeather.register(modEventBus);
        com.marco.otherside.world.SoulLoot.register(modEventBus);
        com.marco.otherside.city.Bytecoins.register(modEventBus);
        com.marco.otherside.hearth.Hearthlands.register(modEventBus);
        com.marco.otherside.worldgen.pyramid.PyramidWard.register(modEventBus);
        com.marco.otherside.nether.Dragons.register(modEventBus);
        com.marco.otherside.item.AdventureBookItem.register();
        STRUCTURE_PIECES.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(SentinelShieldItem::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.item.VesperiteSwordItem::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.nether.FrozenSpires::onServerAboutToStart);
        modEventBus.addListener(this::addCreative);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, com.marco.otherside.clockwork.ClockConfig.SPEC, com.marco.otherside.clockwork.ClockConfig.FILE);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(ICE_BALL.get()));
        LOGGER.info("OtherSide common setup initialized.");
        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }
    }

    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(DUNE_GUARDIAN.get(), DuneGuardianEntity.createAttributes().build());
        event.put(FLESH_FISH.get(), FleshFishEntity.createAttributes().build());
        event.put(FLESH_RAT.get(), FleshRatEntity.createAttributes().build());
        event.put(AGENT_B75.get(), AgentB75Entity.createAttributes().build());
        event.put(AGENT_DRONE.get(), AgentDroneEntity.createAttributes().build());
        event.put(ANCIENT_BLADE.get(), AncientBladeEntity.createAttributes().build());
        event.put(BLADE_FAMILIAR.get(), BladeFamiliarEntity.createAttributes().build());
        event.put(BUTTERFLY.get(), ButterflyEntity.createAttributes().build());
        event.put(HUMPBACK_WHALE.get(), com.marco.otherside.whale.HumpbackWhaleEntity.createAttributes().build());
        event.put(TIGER.get(), com.marco.otherside.entity.TigerEntity.createAttributes().build());
        event.put(CROCODILE.get(), com.marco.otherside.beast.CrocodileEntity.createAttributes().build());
        event.put(CRIMSON_CROCODILE.get(), com.marco.otherside.beast.CrocodileEntity.createCrimsonAttributes().build());
        event.put(FLESH_AMALGAM.get(), com.marco.otherside.flesh.FleshAmalgamEntity.createAttributes().build());
        event.put(FLESH_BRUTE.get(), com.marco.otherside.beast.FleshBruteEntity.createAttributes().build());
        event.put(HOLLOW_STALKER.get(), com.marco.otherside.beast.HollowStalkerEntity.createAttributes().build());
        event.put(HOLLOW_DEER.get(), com.marco.otherside.beast.HollowDeerEntity.createAttributes().build());
        event.put(ICE_MONSTER.get(), com.marco.otherside.nether.IceMonsterEntity.createAttributes().build());
        event.put(RED_DRAGON.get(), com.marco.otherside.nether.NetherDragonEntity.createAttributes().build());
        event.put(COLOSSAL_ICE_DRAGON.get(), com.marco.otherside.nether.ColossalDragonEntity.createAttributes().build());
        event.put(COLOSSAL_RED_DRAGON.get(), com.marco.otherside.nether.ColossalDragonEntity.createAttributes().build());
        event.put(SNOW_DRAGON.get(), com.marco.otherside.nether.NetherDragonEntity.createAttributes().build());
        event.put(FAIRY_ENTITY.get(), FairyEntity.createAttributes().build());
        event.put(STONE_SENTINEL.get(), StoneSentinelEntity.createAttributes().build());
        event.put(RED_BAT.get(), net.minecraft.world.entity.ambient.Bat.createAttributes().build());
        event.put(BONE_NIGHTMARE.get(), BoneNightmareEntity.createAttributes().build());
        event.put(LITTLE_ANGEL.get(), com.marco.otherside.entity.LittleAngelEntity.createAttributes().build());
        event.put(ISLAND_COLOSSUS.get(), com.marco.otherside.entity.ColossusEntity.createAttributes().build());
        event.put(TRAINING_DUMMY_ENTITY.get(), com.marco.otherside.entity.TrainingDummyEntity.createAttributes().build());
        event.put(MIT.get(), com.marco.otherside.entity.MitEntity.createAttributes().build());
        event.put(MIT_OLDER.get(), com.marco.otherside.entity.MitEntity.createAttributes().build());
        event.put(PLAZA_MERCHANT.get(), com.marco.otherside.entity.PlazaMerchantEntity.createAttributes().build());
        event.put(STONE_MIMIC.get(), com.marco.otherside.entity.StoneMimicEntity.createAttributes().build());
        event.put(SILHOUETTE.get(), com.marco.otherside.entity.SilhouetteEntity.createAttributes().build());
        event.put(VOID_KNIGHT.get(), com.marco.otherside.entity.VoidKnightEntity.createAttributes().build());
        event.put(HEARTH_VILLAGER.get(), com.marco.otherside.hearth.entity.HearthVillagerEntity.createAttributes().build());
        event.put(HEARTH_GUARD.get(), com.marco.otherside.hearth.entity.HearthGuardEntity.createAttributes().build());
        event.put(HEARTH_BUILDER.get(), com.marco.otherside.hearth.entity.HearthBuilderEntity.createAttributes().build());
    }

    private void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(BUTTERFLY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ButterflyEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HUMPBACK_WHALE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.whale.HumpbackWhaleEntity::checkWhaleSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(TIGER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.entity.TigerEntity::checkTigerSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CROCODILE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.beast.CrocodileEntity::checkCrocodileSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CRIMSON_CROCODILE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.beast.CrocodileEntity::checkCrocodileSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HOLLOW_STALKER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.beast.HollowEntity::checkHollowSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HOLLOW_DEER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.beast.HollowEntity::checkHollowSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ICE_MONSTER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.nether.IceMonsterEntity::checkIceMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(RED_DRAGON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.nether.NetherDragonEntity::checkDragonSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(SNOW_DRAGON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.nether.NetherDragonEntity::checkDragonSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(RED_BAT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RedBatEntity::checkRedBatSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(STONE_MIMIC.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.marco.otherside.entity.StoneMimicEntity::checkMimicSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(SUN_THRONE_ITEM);
            event.accept(DUNE_BRICKS_ITEM);
            event.accept(DUNE_GLYPHS_ITEM);
            event.accept(DUNE_TRIM_ITEM);
            event.accept(DUNE_TILE_ITEM);
            event.accept(DUNE_PILLAR_ITEM);
            event.accept(DUNE_LAMP_ITEM);
            event.accept(B75_PLATING_ITEM);
            event.accept(B75_TILES_ITEM);
            event.accept(B75_HAZARD_ITEM);
            event.accept(B75_CIRCUIT_ITEM);
            event.accept(B75_PILLAR_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(DUNE_CORE);
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(DUNE_GUARDIAN_SPAWN_EGG);
            event.accept(AGENT_B75_SPAWN_EGG);
            event.accept(FLESH_FISH_SPAWN_EGG);
            event.accept(FLESH_RAT_SPAWN_EGG);
            event.accept(ANCIENT_BLADE_SPAWN_EGG);
            event.accept(BUTTERFLY_SPAWN_EGG);
            event.accept(HUMPBACK_WHALE_SPAWN_EGG);
            event.accept(TIGER_SPAWN_EGG);
            event.accept(CROCODILE_SPAWN_EGG);
            event.accept(CRIMSON_CROCODILE_SPAWN_EGG);
            event.accept(FLESH_BRUTE_SPAWN_EGG);
            event.accept(FLESH_AMALGAM_SPAWN_EGG);
            event.accept(HOLLOW_STALKER_SPAWN_EGG);
            event.accept(HOLLOW_DEER_SPAWN_EGG);
            event.accept(ICE_MONSTER_SPAWN_EGG);
            event.accept(RED_DRAGON_SPAWN_EGG);
            event.accept(SNOW_DRAGON_SPAWN_EGG);
            event.accept(STONE_SENTINEL_SPAWN_EGG);
            event.accept(RED_BAT_SPAWN_EGG);
            event.accept(BONE_NIGHTMARE_SPAWN_EGG);
            event.accept(LITTLE_ANGEL_SPAWN_EGG);
            event.accept(STONE_MIMIC_SPAWN_EGG);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        // 20% chance to spawn a Flesh Fish when a Pig dies
        if (event.getEntity() instanceof Pig pig && pig.level() instanceof ServerLevel serverLevel) {
            if (pig.getRandom().nextFloat() < 0.20F) {
                FleshFishEntity fish = FLESH_FISH.get().create(serverLevel);
                if (fish != null) {
                    fish.moveTo(pig.getX(), pig.getY(), pig.getZ(), pig.getYRot(), 0.0F);
                    serverLevel.addFreshEntity(fish);

                    serverLevel.sendParticles(
                            ParticleTypes.DAMAGE_INDICATOR,
                            pig.getX(),
                            pig.getY() + 0.3D,
                            pig.getZ(),
                            12,
                            0.25D,
                            0.25D,
                            0.25D,
                            0.02D
                    );
                    serverLevel.sendParticles(
                            ParticleTypes.POOF,
                            pig.getX(),
                            pig.getY() + 0.2D,
                            pig.getZ(),
                            8,
                            0.2D,
                            0.1D,
                            0.2D,
                            0.02D
                    );
                    serverLevel.playSound(null, pig.getX(), pig.getY(), pig.getZ(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
                }
            }
        }

        // When a Flesh Fish kills any entity it grows (up to 3 times); every 4th kill it splits or mutates into a Flesh Rat
        if (event.getSource().getEntity() instanceof FleshFishEntity killer) {
            killer.growOnKill();
        } else if (event.getSource().getEntity() instanceof FleshRatEntity killer) {
            killer.eat();
        } else if (event.getSource().getEntity() instanceof com.marco.otherside.beast.FleshBruteEntity killer) {
            killer.eat();
        }
    }

    @SubscribeEvent
    public void onLivingDamaged(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        // The Portal Guardian gives up after 1 minute without hurting any mob: any of its attacks counts
        if (event.getSource().getEntity() instanceof StoneSentinelEntity sentinel && event.getEntity() != sentinel) {
            sentinel.onLandedHit();
        }
        if (event.getSource().getEntity() instanceof BoneNightmareEntity nightmare && event.getEntity() instanceof net.minecraft.world.entity.player.Player) {
            nightmare.onHitPlayer();
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("OtherSide server starting.");
    }
}
