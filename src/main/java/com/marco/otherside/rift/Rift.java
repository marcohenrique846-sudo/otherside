package com.marco.otherside.rift;

import com.marco.otherside.OtherSide;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.104.0: the Crimson Rift, the hole of light in the violet woods by which one falls into the Crimson Eden, and its like over there. Its
 * form is {@link RiftShape}, its place in the world {@link RiftStructure}, which two belong together {@link RiftPairs}, and the fall
 * itself {@link RiftTravel}; what is seen of it is in {@code client/rift}. Textures, data and texts: {@code tools/rift_1104_assets.py}.
 */
public final class Rift {

    /** The light one falls into: nothing stops in it, nothing breaks it, and water does not run into it. */
    public static final DeferredBlock<RiftLightBlock> LIGHT = OtherSide.BLOCKS.registerBlock("crimson_rift", RiftLightBlock::new, light());
    /** The middle of its surface, which draws it all and watches who falls. */
    public static final DeferredBlock<RiftHeartBlock> HEART = OtherSide.BLOCKS.registerBlock("crimson_rift_heart", RiftHeartBlock::new, light());
    public static final DeferredBlock<Block> ROCK = OtherSide.BLOCKS.registerSimpleBlock("rift_rock",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_PINK).sound(SoundType.CALCITE));
    public static final DeferredBlock<Block> VEINED_ROCK = OtherSide.BLOCKS.registerSimpleBlock("veined_rift_rock",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_PINK).sound(SoundType.CALCITE).lightLevel(s -> 9));

    static {
        OtherSide.ITEMS.registerSimpleBlockItem(ROCK);
        OtherSide.ITEMS.registerSimpleBlockItem(VEINED_ROCK);
    }

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OtherSide.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftBlockEntity>> ENTITY = ENTITIES.register("crimson_rift",
            () -> BlockEntityType.Builder.of(RiftBlockEntity::new, HEART.get()).build(null));

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, OtherSide.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, OtherSide.MODID);
    public static final DeferredHolder<StructureType<?>, StructureType<RiftStructure>> STRUCTURE = STRUCTURES.register("crimson_rift", () -> () -> RiftStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("crimson_rift", () -> RiftPiece::new);

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, OtherSide.MODID);
    /** It hums, one falls into it, the wind of the fall, the sky opening, and the soft landing. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HUM = sound("rift.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTER = sound("rift.enter");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND = sound("rift.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> OPEN = sound("rift.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> LAND = sound("rift.land");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOSE = sound("rift.close");

    private Rift() {
    }

    private static BlockBehaviour.Properties light() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).noCollission().noOcclusion().strength(-1.0F, 3600000.0F).noLootTable().lightLevel(s -> 15)
                .forceSolidOn().pushReaction(PushReaction.BLOCK).sound(SoundType.AMETHYST).isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name)));
    }

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        STRUCTURES.register(modEventBus);
        PIECES.register(modEventBus);
        SOUNDS.register(modEventBus);
        RiftTravel.register(modEventBus);
    }
}
