package com.marco.otherside.worldgen.bunker;

import com.marco.otherside.OtherSide;
import com.marco.otherside.flesh.FleshAmalgamEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** 1.106.0: the flesh bunker in the world, a chunk at a time, out of {@link BunkerPlan}. */
public class BunkerPiece extends StructurePiece {

    /** How far down the guard house's foundations look for the ground. */
    private static final int DEEP = 14;

    private final BlockPos at;
    private final Rotation rotation;
    private final long seed;
    private BunkerPlan plan;

    public BunkerPiece(BlockPos at, Rotation rotation, long seed) {
        super(OtherSide.BUNKER_PIECE.get(), 0, box(at, rotation));
        this.at = at;
        this.rotation = rotation;
        this.seed = seed;
    }

    public BunkerPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(OtherSide.BUNKER_PIECE.get(), tag);
        this.at = new BlockPos(tag.getInt("AtX"), tag.getInt("AtY"), tag.getInt("AtZ"));
        this.rotation = Rotation.values()[tag.getInt("Turn") & 3];
        this.seed = tag.getLong("Seed");
    }

    private static ResourceKey<LootTable> loot(BunkerPlan.What what) {
        String name = switch (what) {
            case OFFICE -> "flesh_lab_office";
            case LIBRARY -> "flesh_lab_library";
            case ARMOURY -> "flesh_lab_armoury";
            default -> "flesh_lab";
        };
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "chests/" + name));
    }

    private static BoundingBox box(BlockPos at, Rotation rotation) {
        BlockPos a = new BlockPos(BunkerPlan.X0, 0, BunkerPlan.Z0).rotate(rotation);
        BlockPos b = new BlockPos(BunkerPlan.X1, 0, BunkerPlan.Z1).rotate(rotation);
        return new BoundingBox(at.getX() + Math.min(a.getX(), b.getX()), at.getY() + BunkerPlan.Y0, at.getZ() + Math.min(a.getZ(), b.getZ()),
                at.getX() + Math.max(a.getX(), b.getX()), at.getY() + BunkerPlan.Y1, at.getZ() + Math.max(a.getZ(), b.getZ()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("AtX", this.at.getX());
        tag.putInt("AtY", this.at.getY());
        tag.putInt("AtZ", this.at.getZ());
        tag.putInt("Turn", this.rotation.ordinal());
        tag.putLong("Seed", this.seed);
    }

    private static Rotation back(Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : rotation == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : rotation;
    }

    private synchronized BunkerPlan plan() {
        if (this.plan == null) {
            this.plan = new BunkerPlan(this.seed);
        }
        return this.plan;
    }

    /** Where a cell of the plan is in the world. */
    public BlockPos world(BlockPos local) {
        return local.rotate(this.rotation).offset(this.at);
    }

    public Rotation turn() {
        return this.rotation;
    }

    public java.util.List<BunkerPlan.Mark> marks() {
        return this.plan().marks;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        BunkerPlan plan = this.plan();
        Rotation back = back(this.rotation);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), this.boundingBox.minX()); x <= Math.min(box.maxX(), this.boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), this.boundingBox.minZ()); z <= Math.min(box.maxZ(), this.boundingBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.at.getX(), 0, z - this.at.getZ()).rotate(back);
                for (int y = BunkerPlan.Y0; y <= BunkerPlan.Y1; y++) {
                    BlockState state = plan.get(local.getX(), y, local.getZ());
                    p.set(x, this.at.getY() + y, z);
                    if (state == null || !box.isInside(p) || state.isAir() && level.getBlockState(p).isAir()) {
                        continue;
                    }
                    level.setBlock(p, state.rotate(this.rotation), 2);
                    if (state.getBlock() instanceof IronBarsBlock || state.getBlock() instanceof FenceBlock || state.getBlock() instanceof WallBlock || state.getBlock() instanceof StairBlock) {
                        level.getChunk(p).markPosForPostprocessing(p.immutable());
                    }
                }
                if (plan.stands(local.getX(), local.getZ())) {
                    for (int y = -1; y > -DEEP; y--) {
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
        for (BunkerPlan.Mark mark : plan.marks) {
            BlockPos pos = this.world(mark.at());
            if (!box.isInside(pos)) {
                continue;
            }
            switch (mark.what()) {
                case OFFICE, CHEST, LIBRARY, ARMOURY -> {
                    if (level.getBlockState(pos).getBlock() instanceof ChestBlock) {
                        RandomizableContainer.setBlockEntityLootTable(level, random, pos, loot(mark.what()));
                    }
                }
                case LECTERN -> {
                    if (level.getBlockEntity(pos) instanceof LecternBlockEntity lectern) {
                        lectern.setBook(Reports.book(mark.more()));
                    }
                }
                case FISH, CAGED_FISH -> this.put(level, OtherSide.FLESH_FISH.get(), pos, random.nextFloat() * 360.0F);
                case RAT, CAGED_RAT -> this.put(level, OtherSide.FLESH_RAT.get(), pos, random.nextFloat() * 360.0F);
                case BRUTE, CAGED_BRUTE -> this.put(level, OtherSide.FLESH_BRUTE.get(), pos, this.rotation.rotate(Direction.SOUTH).toYRot());
                case BOSS -> this.put(level, OtherSide.FLESH_AMALGAM.get(), pos, this.rotation.rotate(Direction.SOUTH).toYRot());
            }
        }
    }

    private void put(WorldGenLevel level, EntityType<? extends Mob> type, BlockPos pos, float yaw) {
        Mob mob = type.create(level.getLevel());
        if (mob == null) {
            return;
        }
        mob.setPersistenceRequired();
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
        mob.yBodyRot = yaw;
        mob.yBodyRotO = yaw;
        mob.setYHeadRot(yaw);
        if (mob instanceof FleshAmalgamEntity flesh) {
            flesh.phase(FleshAmalgamEntity.TANK);
        }
        level.addFreshEntity(mob);
    }
}
