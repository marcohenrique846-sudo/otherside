package com.marco.otherside.rift;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A rift in the world, a chunk at a time, out of {@link RiftShape}. */
public class RiftPiece extends StructurePiece {

    /** How far from its middle the woods stand back from it: it lies in a clearing, and is seen. */
    private static final int OPEN = 16;

    private final BlockPos at;
    private final long seed;

    public RiftPiece(BlockPos at, long seed) {
        super(Rift.PIECE.get(), 0, RiftShape.box(at).inflatedBy(OPEN + 2 - RiftShape.REACH)); // (as far as it keeps the trees off, so that those chunks know of it)
        this.at = at;
        this.seed = seed;
    }

    public RiftPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(Rift.PIECE.get(), tag);
        this.at = new BlockPos(tag.getInt("AtX"), tag.getInt("AtY"), tag.getInt("AtZ"));
        this.seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("AtX", this.at.getX());
        tag.putInt("AtY", this.at.getY());
        tag.putInt("AtZ", this.at.getZ());
        tag.putLong("Seed", this.seed);
    }

    /** Whether something tall that would grow at {@code pos} (a tree, a spire of crystal) would stand in the clearing round a rift. */
    public static boolean clears(WorldGenLevel level, BlockPos pos) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        for (var e : region.getChunk(pos).getAllReferences().entrySet()) {
            if (!(e.getKey() instanceof RiftStructure)) {
                continue;
            }
            for (long where : e.getValue()) {
                ChunkPos from = new ChunkPos(where);
                StructureStart start = region.getChunk(from.x, from.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                if (start == null) {
                    continue;
                }
                for (StructurePiece piece : start.getPieces()) {
                    if (piece instanceof RiftPiece rift && pos.getY() > rift.at.getY() - 6) {
                        // (an uneven edge: 13 to 16 blocks)
                        double off = Math.hypot(pos.getX() - rift.at.getX(), pos.getZ() - rift.at.getZ());
                        if (off < OPEN - 1.5D + 1.5D * Math.sin(Math.atan2(pos.getZ() - rift.at.getZ(), pos.getX() - rift.at.getX()) * 3.0D + rift.seed % 7L)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        new RiftShape(this.at, this.seed, RiftShape.Kind.VIOLET).carve(level, box, (x, z) -> level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
    }
}
