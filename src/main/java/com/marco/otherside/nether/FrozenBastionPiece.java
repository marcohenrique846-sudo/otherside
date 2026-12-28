package com.marco.otherside.nether;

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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** 1.96.0: the Frozen Bastion in the world, a chunk at a time, out of {@link FrozenBastionPlan}. */
public class FrozenBastionPiece extends StructurePiece {

    public static final ResourceKey<LootTable> LOOT = loot("chests/frozen_bastion");
    public static final ResourceKey<LootTable> TREASURE = loot("chests/frozen_bastion_treasure");
    /** How far down its foundations look for the ground. */
    private static final int DEEP = 30;

    private final BlockPos at;
    private final Rotation rotation;
    private final long seed;
    private FrozenBastionPlan plan;

    public FrozenBastionPiece(BlockPos at, Rotation rotation, long seed) {
        super(OtherSide.FROZEN_BASTION_PIECE.get(), 0, box(at, rotation));
        this.at = at;
        this.rotation = rotation;
        this.seed = seed;
    }

    public FrozenBastionPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(OtherSide.FROZEN_BASTION_PIECE.get(), tag);
        this.at = new BlockPos(tag.getInt("AtX"), tag.getInt("AtY"), tag.getInt("AtZ"));
        this.rotation = Rotation.values()[tag.getInt("Turn") & 3];
        this.seed = tag.getLong("Seed");
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    private static BoundingBox box(BlockPos at, Rotation rotation) {
        BlockPos a = new BlockPos(FrozenBastionPlan.X0, 0, FrozenBastionPlan.Z0).rotate(rotation);
        BlockPos b = new BlockPos(FrozenBastionPlan.X1, 0, FrozenBastionPlan.Z1).rotate(rotation);
        return new BoundingBox(at.getX() + Math.min(a.getX(), b.getX()), Math.max(4, at.getY() - DEEP), at.getZ() + Math.min(a.getZ(), b.getZ()),
                at.getX() + Math.max(a.getX(), b.getX()), at.getY() + FrozenBastionPlan.Y1, at.getZ() + Math.max(a.getZ(), b.getZ()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("AtX", this.at.getX());
        tag.putInt("AtY", this.at.getY());
        tag.putInt("AtZ", this.at.getZ());
        tag.putInt("Turn", this.rotation.ordinal());
        tag.putLong("Seed", this.seed);
    }

    private synchronized FrozenBastionPlan plan() {
        if (this.plan == null) {
            this.plan = new FrozenBastionPlan(this.seed);
        }
        return this.plan;
    }

    /** Where a cell of the plan is in the world. */
    public BlockPos world(BlockPos local) {
        return local.rotate(this.rotation).offset(this.at);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        FrozenBastionPlan plan = this.plan();
        Rotation back = this.rotation == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : this.rotation == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : this.rotation;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), this.boundingBox.minX()); x <= Math.min(box.maxX(), this.boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), this.boundingBox.minZ()); z <= Math.min(box.maxZ(), this.boundingBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.at.getX(), 0, z - this.at.getZ()).rotate(back);
                for (int y = FrozenBastionPlan.Y0; y <= FrozenBastionPlan.Y1; y++) {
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
                    for (int y = FrozenBastionPlan.Y0 - 1; this.at.getY() + y > this.boundingBox.minY(); y--) {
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
        for (FrozenBastionPlan.Mark mark : plan.marks) {
            BlockPos pos = this.world(mark.at());
            if (!box.isInside(pos)) {
                continue;
            }
            switch (mark.what()) {
                case CHEST -> RandomizableContainer.setBlockEntityLootTable(level, random, pos, LOOT);
                case TREASURE -> RandomizableContainer.setBlockEntityLootTable(level, random, pos, TREASURE);
                case SPAWN_STRAY, SPAWN_ICE -> {
                    if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
                        spawner.setEntityId(mark.what() == FrozenBastionPlan.What.SPAWN_STRAY ? EntityType.STRAY : OtherSide.ICE_MONSTER.get(), random);
                    }
                }
                case ICE_MONSTER -> this.put(level, OtherSide.ICE_MONSTER.get(), pos, random);
                case STRAY -> this.put(level, EntityType.STRAY, pos, random);
                case DRAGON -> this.put(level, OtherSide.SNOW_DRAGON.get(), pos, random);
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
