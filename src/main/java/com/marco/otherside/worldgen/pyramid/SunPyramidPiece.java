package com.marco.otherside.worldgen.pyramid;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/** 1.98.0: the great pyramid in the world, a chunk at a time, out of {@link SunPyramidPlan}. */
public class SunPyramidPiece extends StructurePiece {

    public static final ResourceKey<LootTable> LOOT = loot("chests/sun_pyramid");
    public static final ResourceKey<LootTable> VAULT = loot("chests/sanctuary_vault");
    private static final ResourceKey<LootTable> POT = loot("pots/sun_pyramid");
    /** How far down its foundations look for the ground. */
    private static final int DEEP = 44;

    private final BlockPos at;
    private final Rotation rotation;
    private final long seed;
    private SunPyramidPlan plan;

    public SunPyramidPiece(BlockPos at, Rotation rotation, long seed) {
        super(OtherSide.SUN_PYRAMID_PIECE.get(), 0, box(at, rotation));
        this.at = at;
        this.rotation = rotation;
        this.seed = seed;
    }

    public SunPyramidPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(OtherSide.SUN_PYRAMID_PIECE.get(), tag);
        this.at = new BlockPos(tag.getInt("AtX"), tag.getInt("AtY"), tag.getInt("AtZ"));
        this.rotation = Rotation.values()[tag.getInt("Turn") & 3];
        this.seed = tag.getLong("Seed");
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    private static BoundingBox box(BlockPos at, Rotation rotation) {
        BlockPos a = new BlockPos(SunPyramidPlan.X0, 0, SunPyramidPlan.Z0).rotate(rotation);
        BlockPos b = new BlockPos(SunPyramidPlan.X1, 0, SunPyramidPlan.Z1).rotate(rotation);
        return new BoundingBox(at.getX() + Math.min(a.getX(), b.getX()), at.getY() - DEEP, at.getZ() + Math.min(a.getZ(), b.getZ()),
                at.getX() + Math.max(a.getX(), b.getX()), at.getY() + SunPyramidPlan.Y1, at.getZ() + Math.max(a.getZ(), b.getZ()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("AtX", this.at.getX());
        tag.putInt("AtY", this.at.getY());
        tag.putInt("AtZ", this.at.getZ());
        tag.putInt("Turn", this.rotation.ordinal());
        tag.putLong("Seed", this.seed);
    }

    BlockPos at() {
        return this.at;
    }

    Rotation turn() {
        return this.rotation;
    }

    long seed() {
        return this.seed;
    }

    /** The turn that undoes {@code rotation}: from the world to the plan. */
    static Rotation back(Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : rotation == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : rotation;
    }

    synchronized SunPyramidPlan plan() {
        if (this.plan == null) {
            this.plan = new SunPyramidPlan(this.seed);
        }
        return this.plan;
    }

    /** Where a cell of the plan is in the world. */
    public BlockPos world(BlockPos local) {
        return local.rotate(this.rotation).offset(this.at);
    }

    /** Where in its plan the things of that kind are (for the tests). */
    public java.util.List<BlockPos> marks(SunPyramidPlan.What what) {
        return this.plan().marks.stream().filter(m -> m.what() == what).map(SunPyramidPlan.Mark::at).toList();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        SunPyramidPlan plan = this.plan();
        Rotation back = back(this.rotation);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), this.boundingBox.minX()); x <= Math.min(box.maxX(), this.boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), this.boundingBox.minZ()); z <= Math.min(box.maxZ(), this.boundingBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.at.getX(), 0, z - this.at.getZ()).rotate(back);
                for (int y = SunPyramidPlan.Y0; y <= SunPyramidPlan.Y1; y++) {
                    BlockState state = plan.get(local.getX(), y, local.getZ());
                    if (state == null) {
                        continue;
                    }
                    p.set(x, this.at.getY() + y, z);
                    if (!box.isInside(p)) {
                        continue;
                    }
                    if (state.isAir() && level.getBlockState(p).isAir()) {
                        continue;
                    }
                    level.setBlock(p, state.rotate(this.rotation), 2);
                    if (state.getBlock() instanceof IronBarsBlock || state.getBlock() instanceof FenceBlock || state.getBlock() instanceof WallBlock || state.getBlock() instanceof StairBlock) {
                        level.getChunk(p).markPosForPostprocessing(p.immutable());
                    }
                }
                if (plan.stands(local.getX(), local.getZ())) {
                    for (int y = -1; this.at.getY() + y > this.boundingBox.minY(); y--) {
                        if (plan.get(local.getX(), y, local.getZ()) != null) {
                            continue;
                        }
                        p.set(x, this.at.getY() + y, z);
                        BlockState there = level.getBlockState(p);
                        if (!there.canBeReplaced() && there.getFluidState().isEmpty()) {
                            break;
                        }
                        level.setBlock(p, plan.rock(local.getX(), y, local.getZ()), 2);
                    }
                }
            }
        }
        for (SunPyramidPlan.Mark mark : plan.marks) {
            BlockPos pos = this.world(mark.at());
            if (!box.isInside(pos)) {
                continue;
            }
            switch (mark.what()) {
                case CHEST -> RandomizableContainer.setBlockEntityLootTable(level, random, pos, LOOT);
                case VAULT -> RandomizableContainer.setBlockEntityLootTable(level, random, pos, VAULT);
                case SPAWN_HUSK -> {
                    if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
                        spawner.setEntityId(EntityType.HUSK, random);
                    }
                }
                case THRONE -> com.marco.otherside.block.SunThroneBlock.seat(level, pos, this.rotation.rotate(net.minecraft.core.Direction.SOUTH), this.world(BlockPos.ZERO));
                case HUSK -> this.put(level, EntityType.HUSK, pos, random);
                case DISPENSER -> {
                    if (level.getBlockEntity(pos) instanceof DispenserBlockEntity dispenser) {
                        dispenser.setItem(4, new ItemStack(Items.ARROW, 6 + random.nextInt(6)));
                    }
                }
                case SAND -> {
                    if (level.getBlockEntity(pos) instanceof BrushableBlockEntity sand) {
                        sand.setLootTable(BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, pos.asLong());
                    }
                }
                case POT -> {
                    if (level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot) {
                        pot.setLootTable(POT, random.nextLong());
                    }
                }
            }
        }
    }

    private void put(WorldGenLevel level, EntityType<? extends Mob> type, BlockPos pos, RandomSource random) {
        Mob mob = type.create(level.getLevel());
        if (mob != null) {
            mob.setPersistenceRequired();
            mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            level.addFreshEntityWithPassengers(mob);
        }
    }
}
