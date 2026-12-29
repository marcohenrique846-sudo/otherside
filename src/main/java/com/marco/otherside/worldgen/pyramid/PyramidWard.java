package com.marco.otherside.worldgen.pyramid;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.DuneGuardianEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * 1.100.0: while the Dune Guardian lives nothing can take her pyramid apart, neither a pickaxe nor an explosion, a piston or a spell:
 * what is guarded is what the pyramid was built of ({@link SunPyramidPlan}), not what someone put in it, nor its spawners, pots,
 * sand and cobwebs. When she falls it is a building like any other, for good ({@link Fallen}).
 *
 * <p>The client is told of the pyramid it is in ({@link Told}), so that it does not crack blocks that will not break.
 */
public final class PyramidWard {

    private static final ResourceKey<Structure> STRUCTURE = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "desert_sanctuary"));
    /** How often a player is looked at (ticks), and for how many looks nobody must be seen on or near the throne to take her for dead. */
    private static final int EVERY = 10;
    private static final int LOOKS = 12;

    /** What each player's client was last told. */
    private static final Map<UUID, Told> TOLD = new HashMap<>();
    /** Pyramids whose guardian is not where she should be: how many looks in a row. */
    private static final Map<BlockPos, Integer> MISSED = new HashMap<>();

    /** Client hooks: a pyramid it is in; whether a block is guarded, as far as the client knows. */
    public static Consumer<Told> clientTold = t -> {
    };
    public static BiPredicate<BlockPos, BlockState> clientGuards = (p, s) -> false;

    private PyramidWard() {
    }

    /** To the client: the pyramid it stands in, and whether it is guarded. */
    public record Told(BlockPos at, int turn, long seed, boolean guarded) implements CustomPacketPayload {
        public static final Type<Told> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "pyramid_ward"));
        public static final StreamCodec<ByteBuf, Told> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Told::at, ByteBufCodecs.VAR_INT, Told::turn,
                ByteBufCodecs.VAR_LONG, Told::seed, ByteBufCodecs.BOOL, Told::guarded, Told::new);

        @Override
        public Type<Told> type() {
            return TYPE;
        }
    }

    /** The pyramids of a world whose guardian has fallen. */
    static final class Fallen extends SavedData {
        private static final Factory<Fallen> FACTORY = new Factory<>(Fallen::new, Fallen::load);
        private final Set<Long> at = new HashSet<>();

        static Fallen of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(FACTORY, "otherside_fallen_pyramids");
        }

        private static Fallen load(CompoundTag tag, HolderLookup.Provider lookup) {
            Fallen f = new Fallen();
            for (long l : tag.getLongArray("At")) {
                f.at.add(l);
            }
            return f;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putLongArray("At", this.at.stream().mapToLong(Long::longValue).toArray());
            return tag;
        }
    }

    // ------------------------------------------------------------------ what is guarded

    /** The pyramid that stands at {@code pos}, or null. */
    @Nullable
    public static SunPyramidPiece find(ServerLevel level, BlockPos pos) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(STRUCTURE);
        if (structure == null || !level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return null;
        }
        StructureStart start = level.structureManager().getStructureAt(pos, structure);
        if (start.isValid()) {
            for (StructurePiece piece : start.getPieces()) {
                if (piece instanceof SunPyramidPiece pyramid && pyramid.getBoundingBox().isInside(pos)) {
                    return pyramid;
                }
            }
        }
        return null;
    }

    public static boolean fallen(ServerLevel level, SunPyramidPiece piece) {
        return Fallen.of(level).at.contains(piece.at().asLong());
    }

    /** Her pyramid, if there is one round {@code pos}, is guarded no longer. */
    public static void fall(ServerLevel level, BlockPos pos) {
        SunPyramidPiece piece = find(level, pos);
        if (piece != null) {
            fall(level, piece);
        }
    }

    private static void fall(ServerLevel level, SunPyramidPiece piece) {
        Fallen fallen = Fallen.of(level);
        if (fallen.at.add(piece.at().asLong())) {
            fallen.setDirty();
        }
    }

    /** Whether a pyramid drawn so, there, has that very block at {@code pos}, and holds on to it. */
    public static boolean holds(SunPyramidPlan plan, BlockPos at, Rotation turn, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty() || loose(state)) {
            return false;
        }
        BlockPos local = pos.subtract(at).rotate(SunPyramidPiece.back(turn));
        BlockState drawn = plan.get(local.getX(), pos.getY() - at.getY(), local.getZ());
        return drawn != null && drawn.is(state.getBlock());
    }

    /** What one may break all the same: traps, webs, jars, spawners, sand. */
    private static boolean loose(BlockState state) {
        Block block = state.getBlock();
        return block.defaultDestroyTime() == 0.0F || block instanceof SpawnerBlock || block == Blocks.DECORATED_POT || block == Blocks.SAND || block == Blocks.SUSPICIOUS_SAND
                || block == Blocks.COBWEB;
    }

    /** Whether the guardian keeps the block at {@code pos} from being broken. */
    public static boolean guards(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel server)) {
            return clientGuards.test(pos, state);
        }
        SunPyramidPiece piece = find(server, pos);
        return piece != null && holds(piece.plan(), piece.at(), piece.turn(), pos, state) && !fallen(server, piece);
    }

    // ------------------------------------------------------------------ events

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional()
                .playToClient(Told.TYPE, Told.CODEC, (p, c) -> clientTold.accept(p)));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.BreakSpeed e) -> e.getPosition().ifPresent(pos -> {
            if (!e.getEntity().getAbilities().instabuild && guards(e.getEntity().level(), pos, e.getState())) {
                e.setNewSpeed(0.0F);
            }
        }));
        NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent e) -> {
            if (!e.getPlayer().getAbilities().instabuild && e.getLevel() instanceof ServerLevel level && guards(level, e.getPos(), e.getState())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> {
            if (e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && e.getEntity() instanceof ServerPlayer player && !player.getAbilities().instabuild
                    && guards(player.level(), e.getPos(), player.level().getBlockState(e.getPos()))) {
                refuse(player, e.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((ExplosionEvent.Detonate e) -> {
            if (e.getLevel() instanceof ServerLevel level && !e.getAffectedBlocks().isEmpty()) {
                e.getAffectedBlocks().removeIf(p -> guards(level, p, level.getBlockState(p)));
            }
        });
        NeoForge.EVENT_BUS.addListener((PistonEvent.Pre e) -> {
            if (e.getLevel() instanceof ServerLevel level) {
                var moved = e.getStructureHelper();
                if (moved != null && moved.resolve() && (moved.getToPush().stream().anyMatch(p -> guards(level, p, level.getBlockState(p)))
                        || moved.getToDestroy().stream().anyMatch(p -> guards(level, p, level.getBlockState(p))))) {
                    e.setCanceled(true);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.getBlockState(e.getPos()).getBlock() instanceof ChestBlock) {
                clear(level, e.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player && (player.tickCount + player.getId()) % EVERY == 0) {
                look(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> TOLD.remove(e.getEntity().getUUID()));
    }

    /** The sand closes over what was struck, and one is told why. */
    private static void refuse(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 14, 0.4D, 0.4D, 0.4D, 0.05D);
        level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 0.6F);
        player.displayClientMessage(Component.translatable("message.otherside.pyramid_guarded"), true);
    }

    /** A chest of a pyramid laid before 1.100.0 may have a pillar right over its lid: the block goes, as the plan has it now. */
    public static void clear(ServerLevel level, BlockPos chest) {
        BlockPos over = chest.above();
        if (!level.getBlockState(over).isRedstoneConductor(level, over)) {
            return;
        }
        SunPyramidPiece piece = find(level, chest);
        if (piece != null) {
            BlockPos local = chest.subtract(piece.at()).rotate(SunPyramidPiece.back(piece.turn()));
            BlockState drawn = piece.plan().get(local.getX(), chest.getY() - piece.at().getY(), local.getZ());
            BlockState above = piece.plan().get(local.getX(), over.getY() - piece.at().getY(), local.getZ());
            if (drawn != null && drawn.getBlock() instanceof ChestBlock && above != null && above.isAir()) {
                level.destroyBlock(over, false);
            }
        }
    }

    /** Tells the client of the pyramid the player is in; and sees whether its guardian is there at all (she may have fallen before 1.100.0). */
    private static void look(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SunPyramidPiece piece = find(level, player.blockPosition());
        if (piece == null) {
            return;
        }
        boolean guarded = !fallen(level, piece);
        BlockPos hall = piece.at();
        if (guarded && player.blockPosition().closerThan(hall, 40.0D) && level.areEntitiesLoaded(ChunkPos.asLong(hall))) {
            boolean here = !level.getEntitiesOfClass(DuneGuardianEntity.class, new AABB(hall).inflate(72.0D), DuneGuardianEntity::isAlive).isEmpty();
            int missed = here ? 0 : MISSED.getOrDefault(hall, 0) + 1;
            if (missed >= LOOKS) {
                fall(level, piece);
                MISSED.remove(hall);
                guarded = false;
            } else {
                MISSED.put(hall, missed);
            }
        }
        Told told = new Told(piece.at(), piece.turn().ordinal(), piece.seed(), guarded);
        if (!told.equals(TOLD.get(player.getUUID())) && player.connection != null && player.connection.hasChannel(Told.TYPE)) {
            TOLD.put(player.getUUID(), told);
            PacketDistributor.sendToPlayer(player, told);
        }
    }
}
