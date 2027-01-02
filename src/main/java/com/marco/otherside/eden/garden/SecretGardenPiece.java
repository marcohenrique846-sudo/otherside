package com.marco.otherside.eden.garden;

import com.marco.otherside.OtherSide;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluids;

import java.util.LinkedHashMap;
import java.util.Map;

/** 1.107.0: the Secret Garden in the world, a chunk at a time, out of {@link SecretGardenPlan}. */
public class SecretGardenPiece extends StructurePiece {

    /** How far under the plan's lowest blocks the islet's foot looks for the sea's floor. */
    private static final int DEEP = 48;
    /** Plans are big and one is asked for by some hundred chunks in a row; after a restart by pieces of their own. */
    private static final Map<Long, Built> BUILT = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Built> eldest) {
            return this.size() > 3;
        }
    };

    private record Built(SecretGardenPlan plan, BlockState[] states) {
    }

    private final BlockPos at;
    private final Rotation rotation;
    private final long seed;

    public SecretGardenPiece(BlockPos at, Rotation rotation, long seed) {
        super(OtherSide.SECRET_GARDEN_PIECE.get(), 0, box(at, rotation));
        this.at = at;
        this.rotation = rotation;
        this.seed = seed;
    }

    public SecretGardenPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(OtherSide.SECRET_GARDEN_PIECE.get(), tag);
        this.at = new BlockPos(tag.getInt("AtX"), tag.getInt("AtY"), tag.getInt("AtZ"));
        this.rotation = Rotation.values()[tag.getInt("Turn") & 3];
        this.seed = tag.getLong("Seed");
    }

    private static BoundingBox box(BlockPos at, Rotation rotation) {
        BlockPos a = new BlockPos(GardenCanvas.X0, 0, GardenCanvas.Z0).rotate(rotation);
        BlockPos b = new BlockPos(GardenCanvas.X1, 0, GardenCanvas.Z1).rotate(rotation);
        return new BoundingBox(at.getX() + Math.min(a.getX(), b.getX()), at.getY() + GardenCanvas.Y0, at.getZ() + Math.min(a.getZ(), b.getZ()),
                at.getX() + Math.max(a.getX(), b.getX()), at.getY() + GardenCanvas.Y1, at.getZ() + Math.max(a.getZ(), b.getZ()));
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

    private Built built() {
        synchronized (BUILT) {
            return BUILT.computeIfAbsent(this.seed, seed -> {
                SecretGardenPlan plan = new SecretGardenPlan(seed);
                BlockState[] states = new BlockState[plan.names.size()];
                for (int i = 1; i < states.length; i++) {
                    states[i] = state(plan.names.get(i));
                }
                return new Built(plan, states);
            });
        }
    }

    /** What a name of the plan is. */
    public static BlockState state(String name) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), name, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException("No such block in the Secret Garden: " + name, e);
        }
    }

    public SecretGardenPlan plan() {
        return this.built().plan;
    }

    /** Where a cell of the plan is in the world. */
    public BlockPos world(BlockPos local) {
        return local.rotate(this.rotation).offset(this.at);
    }

    /** A place of the world in the plan. */
    public BlockPos local(BlockPos world) {
        return world.subtract(this.at).rotate(back(this.rotation));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        Built built = this.built();
        SecretGardenPlan plan = built.plan;
        Rotation back = back(this.rotation);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), this.boundingBox.minX()); x <= Math.min(box.maxX(), this.boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), this.boundingBox.minZ()); z <= Math.min(box.maxZ(), this.boundingBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.at.getX(), 0, z - this.at.getZ()).rotate(back);
                int lowest = Integer.MAX_VALUE;
                for (int y = GardenCanvas.Y0; y <= GardenCanvas.Y1; y++) {
                    int id = plan.id(local.getX(), y, local.getZ());
                    p.set(x, this.at.getY() + y, z);
                    if (id == 0 || !box.isInside(p)) {
                        continue;
                    }
                    lowest = Math.min(lowest, y);
                    BlockState state = built.states[id];
                    level.setBlock(p, state.rotate(this.rotation), 2);
                    if (state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock || state.getBlock() instanceof StairBlock) {
                        level.getChunk(p).markPosForPostprocessing(p.immutable());
                    } else if (!state.getFluidState().isEmpty() && !state.getFluidState().isSource()) {
                        // (falling water runs on from here)
                        level.scheduleTick(p.immutable(), Fluids.WATER, 0);
                    }
                }
                if (plan.stands(local.getX(), local.getZ())) {
                    for (int y = GardenCanvas.Y0 - 1; y > GardenCanvas.Y0 - DEEP; y--) {
                        p.set(x, this.at.getY() + y, z);
                        BlockState there = level.getBlockState(p);
                        if (p.getY() <= level.getMinBuildHeight() || there.getFluidState().isEmpty() && !there.canBeReplaced()) {
                            break;
                        }
                        level.setBlock(p, state(plan.rock(local.getX(), y, local.getZ())), 2);
                    }
                }
            }
        }
        for (SecretGardenPlan.Mark mark : plan.marks) {
            BlockPos pos = this.world(mark.at());
            if (!box.isInside(pos)) {
                continue;
            }
            switch (mark.what()) {
                case CHEST, KEEP -> {
                    if (mark.what() == SecretGardenPlan.What.KEEP) {
                        level.setBlock(pos, state("chest[facing=east]").rotate(this.rotation), 2);
                    }
                    if (level.getBlockState(pos).getBlock() instanceof ChestBlock) {
                        RandomizableContainer.setBlockEntityLootTable(level, random, pos, ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, mark.what() == SecretGardenPlan.What.KEEP ? "chests/secret_garden_keep" : "chests/secret_garden")));
                    }
                }
                case BEES -> {
                    if (level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive) {
                        for (int i = 0; i < 3; i++) {
                            hive.storeBee(BeehiveBlockEntity.Occupant.create(random.nextInt(600)));
                        }
                    }
                }
                case RABBIT -> this.put(level, EntityType.RABBIT, pos, random);
                case ALLAY -> this.put(level, EntityType.ALLAY, pos, random);
            }
        }
    }

    private void put(WorldGenLevel level, EntityType<? extends Mob> type, BlockPos pos, RandomSource random) {
        Mob mob = type.create(level.getLevel());
        if (mob == null) {
            return;
        }
        mob.setPersistenceRequired();
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(mob);
    }
}
