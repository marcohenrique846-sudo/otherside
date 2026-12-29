package com.marco.otherside.worldgen.base;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AgentB75Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** 1.100.0: the Agent B-75's base in the world, a chunk at a time, out of {@link AgentBasePlan}. */
public class AgentBasePiece extends StructurePiece {

    public static final ResourceKey<LootTable> LOOT = loot("chests/agent_camp");
    /** How far down its foundations look for the ground. */
    private static final int DEEP = 30;

    private final BlockPos at;
    private final Rotation rotation;
    private final long seed;
    private AgentBasePlan plan;

    public AgentBasePiece(BlockPos at, Rotation rotation, long seed) {
        super(OtherSide.AGENT_BASE_PIECE.get(), 0, box(at, rotation));
        this.at = at;
        this.rotation = rotation;
        this.seed = seed;
    }

    public AgentBasePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(OtherSide.AGENT_BASE_PIECE.get(), tag);
        this.at = new BlockPos(tag.getInt("AtX"), tag.getInt("AtY"), tag.getInt("AtZ"));
        this.rotation = Rotation.values()[tag.getInt("Turn") & 3];
        this.seed = tag.getLong("Seed");
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    private static BoundingBox box(BlockPos at, Rotation rotation) {
        BlockPos a = new BlockPos(AgentBasePlan.X0, 0, AgentBasePlan.Z0).rotate(rotation);
        BlockPos b = new BlockPos(AgentBasePlan.X1, 0, AgentBasePlan.Z1).rotate(rotation);
        return new BoundingBox(at.getX() + Math.min(a.getX(), b.getX()), at.getY() - DEEP, at.getZ() + Math.min(a.getZ(), b.getZ()),
                at.getX() + Math.max(a.getX(), b.getX()), at.getY() + AgentBasePlan.Y1, at.getZ() + Math.max(a.getZ(), b.getZ()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("AtX", this.at.getX());
        tag.putInt("AtY", this.at.getY());
        tag.putInt("AtZ", this.at.getZ());
        tag.putInt("Turn", this.rotation.ordinal());
        tag.putLong("Seed", this.seed);
    }

    /** The turn that undoes {@code rotation}: from the world to the plan. */
    private static Rotation back(Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : rotation == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : rotation;
    }

    private synchronized AgentBasePlan plan() {
        if (this.plan == null) {
            this.plan = new AgentBasePlan(this.seed);
        }
        return this.plan;
    }

    /** Where a cell of the plan is in the world. */
    public BlockPos world(BlockPos local) {
        return local.rotate(this.rotation).offset(this.at);
    }

    /** Where in its plan the things of that kind are (for the tests). */
    public java.util.List<BlockPos> marks(AgentBasePlan.What what) {
        return this.plan().marks.stream().filter(m -> m.what() == what).map(AgentBasePlan.Mark::at).toList();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        AgentBasePlan plan = this.plan();
        Rotation back = back(this.rotation);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), this.boundingBox.minX()); x <= Math.min(box.maxX(), this.boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), this.boundingBox.minZ()); z <= Math.min(box.maxZ(), this.boundingBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.at.getX(), 0, z - this.at.getZ()).rotate(back);
                for (int y = AgentBasePlan.Y0; y <= AgentBasePlan.Y1; y++) {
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
        for (AgentBasePlan.Mark mark : plan.marks) {
            BlockPos pos = this.world(mark.at());
            if (!box.isInside(pos)) {
                continue;
            }
            if (mark.what() == AgentBasePlan.What.AGENT) {
                AgentB75Entity agent = OtherSide.AGENT_B75.get().create(level.getLevel());
                if (agent != null) {
                    float yaw = this.rotation.rotate(Direction.SOUTH).toYRot();
                    agent.setPersistenceRequired();
                    agent.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
                    agent.yBodyRot = yaw;
                    agent.yBodyRotO = yaw;
                    agent.setYHeadRot(yaw);
                    agent.setHomePos(pos);
                    level.addFreshEntity(agent);
                }
            } else {
                RandomizableContainer.setBlockEntityLootTable(level, random, pos, LOOT);
            }
        }
    }
}
