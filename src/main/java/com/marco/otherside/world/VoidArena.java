package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.VoidSealBlock;
import com.marco.otherside.entity.SilhouetteEntity;
import com.marco.otherside.worldgen.castle.CastlePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The Void Castle's arena (1.47.0): its seal and lock, and The Silhouette who comes to it.
 *
 * <p>A Void Key used on the seal turns in its lock: those near watch the key go in, turn and glow (a short cutscene), and
 * the seal crumbles away for good. Whoever then walks into the arena calls The Silhouette down into its middle, out of
 * lightning and wind; when his bar runs out he comes apart and does not come back for {@link #RETURN_DELAY} ticks.</p>
 */
public final class VoidArena {

    /** How long the lock's turning lasts before the seal comes down. */
    public static final int UNLOCK_TICKS = 80;
    /** Ticks after he comes apart before he can be called again. */
    public static final int RETURN_DELAY = 6000;
    public static final int HUD_DRAIN = 0;
    public static final int HUD_SCRAMBLE = 1;

    /** Client: the lock's cutscene to play (set by the client setup). */
    public static Consumer<LockScene> clientLock = p -> {
    };
    /** Client: a mark on the HUD (set by the client setup). */
    public static Consumer<Hud> clientHud = p -> {
    };

    private static final List<Unlocking> UNLOCKING = new ArrayList<>();

    private VoidArena() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(LockScene.TYPE, LockScene.CODEC, (p, c) -> clientLock.accept(p));
            registrar.playToClient(Hud.TYPE, Hud.CODEC, (p, c) -> clientHud.accept(p));
        });
        NeoForge.EVENT_BUS.addListener(VoidArena::onLevelTick);
    }

    // ---------------------------------------------------------------------
    // The lock
    // ---------------------------------------------------------------------

    private record Unlocking(ServerLevel level, BlockPos lock, Set<BlockPos> seal, long start) {
    }

    /** Turns a Void Key in the seal that {@code pos} is part of; the seal comes down {@link #UNLOCK_TICKS} later. */
    public static void unlock(ServerLevel level, BlockPos pos, ServerPlayer by) {
        for (Unlocking u : UNLOCKING) {
            if (u.level == level && u.seal.contains(pos)) {
                return; // already turning
            }
        }
        Set<BlockPos> seal = sealAround(level, pos);
        BlockPos lock = pos;
        for (BlockPos p : seal) {
            if (level.getBlockState(p).getValue(VoidSealBlock.LOCK)) {
                lock = p;
                break;
            }
        }
        UNLOCKING.add(new Unlocking(level, lock.immutable(), seal, level.getGameTime()));
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(lock).inflate(32.0D))) {
            if (p.connection != null && p.connection.hasChannel(LockScene.TYPE)) {
                p.connection.send(new LockScene(lock, UNLOCK_TICKS));
            }
        }
        level.playSound(null, lock, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.5F, 0.5F);
    }

    /** Every seal block joined to {@code start}. */
    private static Set<BlockPos> sealAround(ServerLevel level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start.immutable());
        while (!todo.isEmpty() && seen.size() < 256) {
            BlockPos p = todo.poll();
            if (!seen.add(p)) {
                continue;
            }
            for (BlockPos n : new BlockPos[]{p.above(), p.below(), p.north(), p.south(), p.east(), p.west()}) {
                if (!seen.contains(n) && level.getBlockState(n).is(OtherSide.VOID_SEAL.get())) {
                    todo.add(n);
                }
            }
        }
        return seen;
    }

    private static void tickUnlocking(ServerLevel level) {
        Iterator<Unlocking> it = UNLOCKING.iterator();
        while (it.hasNext()) {
            Unlocking u = it.next();
            if (u.level != level) {
                continue;
            }
            int t = (int) (level.getGameTime() - u.start);
            Vec3 c = Vec3.atCenterOf(u.lock);
            Vec3 face = c.add(0.0D, 0.0D, 0.6D);
            if (t == 12) {
                level.playSound(null, u.lock, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.6F, 0.6F);
            }
            if (t == 30) {
                level.playSound(null, u.lock, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.6F, 0.5F);
                level.playSound(null, u.lock, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.6F, 0.6F);
            }
            if (t == 46) {
                level.playSound(null, u.lock, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.6F, 1.4F);
                level.playSound(null, u.lock, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2.0F, 0.5F);
            }
            if (t > 30 && t < UNLOCK_TICKS) {
                // the lock glows ever brighter, light spilling out of its seams
                level.sendParticles(ParticleTypes.END_ROD, face.x, face.y, face.z, 1 + t / 20, 0.25D, 0.25D, 0.05D, 0.02D);
                if (t % 4 == 0) {
                    for (BlockPos p : u.seal) {
                        if (level.random.nextInt(6) == 0) {
                            level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 1.0D,
                                    1, 0.3D, 0.3D, 0.05D, 0.02D);
                        }
                    }
                }
            }
            if (t >= UNLOCK_TICKS) {
                level.sendParticles(ParticleTypes.FLASH, face.x, face.y, face.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(ParticleTypes.END_ROD, face.x, face.y, face.z, 60, 0.3D, 0.3D, 0.3D, 0.25D);
                level.playSound(null, u.lock, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2.0F, 0.6F);
                level.playSound(null, u.lock, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.BLOCKS, 1.0F, 0.6F);
                BlockState stone = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                for (BlockPos p : u.seal) {
                    if (level.getBlockState(p).is(OtherSide.VOID_SEAL.get())) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        level.levelEvent(2001, p, Block.getId(stone));
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D,
                                6, 0.3D, 0.3D, 0.3D, 0.1D);
                    }
                }
                it.remove();
            }
        }
    }

    /** Whether a seal is turning in {@code level} (GameTests). */
    public static boolean unlocking(ServerLevel level) {
        return UNLOCKING.stream().anyMatch(u -> u.level == level);
    }

    // ---------------------------------------------------------------------
    // The Silhouette
    // ---------------------------------------------------------------------

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!UNLOCKING.isEmpty()) {
            UNLOCKING.removeIf(u -> u.level.getServer() != level.getServer() || u.level.isClientSide);
            tickUnlocking(level);
        }
        if (level.dimension() == VoidCastle.LEVEL && level.getGameTime() % 10L == 0L) {
            summonIfCalled(level);
        }
    }

    private static void summonIfCalled(ServerLevel level) {
        boolean called = level.players().stream().anyMatch(p -> !p.isCreative() && !p.isSpectator() && p.isAlive()
                && CastlePlan.inArena(p.getX(), p.getY() + 0.1D, p.getZ()));
        if (!called) {
            return;
        }
        Data data = data(level);
        if (data.lastVanish >= 0L && level.getGameTime() - data.lastVanish < RETURN_DELAY) {
            return;
        }
        Vec3 middle = new Vec3(CastlePlan.ARENA_X + 0.5D, CastlePlan.F, CastlePlan.ARENA_Z + 0.5D);
        AABB around = new AABB(middle, middle).inflate(CastlePlan.ARENA_R + 16, 40.0D, CastlePlan.ARENA_R + 16);
        if (!level.getEntitiesOfClass(SilhouetteEntity.class, around).isEmpty()) {
            return;
        }
        SilhouetteEntity.arrive(level, middle);
    }

    /** He came apart: he is not called again for a while. */
    public static void defeated(ServerLevel level) {
        Data data = data(level);
        data.lastVanish = level.getGameTime();
        data.setDirty();
    }

    /** Ticks left before he can be called again in {@code level} (0: now). */
    public static long cooldown(ServerLevel level) {
        Data data = data(level);
        return data.lastVanish < 0L ? 0L : Math.max(0L, RETURN_DELAY - (level.getGameTime() - data.lastVanish));
    }

    public static final class Data extends SavedData {
        long lastVanish = -1L;

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data data = new Data();
            data.lastVanish = tag.contains("LastVanish") ? tag.getLong("LastVanish") : -1L;
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putLong("LastVanish", this.lastVanish);
            return tag;
        }
    }

    private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

    private static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "otherside_void_arena");
    }

    // ---------------------------------------------------------------------
    // Packets
    // ---------------------------------------------------------------------

    /** Sends a HUD mark ({@link #HUD_DRAIN}, {@link #HUD_SCRAMBLE}) lasting {@code ticks} to {@code player}. */
    public static void hud(ServerPlayer player, int kind, int ticks) {
        if (player.connection != null && player.connection.hasChannel(Hud.TYPE)) {
            player.connection.send(new Hud(kind, ticks));
        }
    }

    /** Server to client: watch the key turn in the lock at {@code pos} for {@code ticks}. */
    public record LockScene(BlockPos pos, int ticks) implements CustomPacketPayload {
        public static final Type<LockScene> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_lock_scene"));
        public static final StreamCodec<FriendlyByteBuf, LockScene> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeVarInt(p.ticks);
                },
                buf -> new LockScene(buf.readBlockPos(), buf.readVarInt()));

        @Override
        public Type<LockScene> type() {
            return TYPE;
        }
    }

    /** Server to client: The Silhouette is at the player's HUD (draining their hearts, jumbling their hotbar). */
    public record Hud(int kind, int ticks) implements CustomPacketPayload {
        public static final Type<Hud> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "silhouette_hud"));
        public static final StreamCodec<FriendlyByteBuf, Hud> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.kind);
                    buf.writeVarInt(p.ticks);
                },
                buf -> new Hud(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Hud> type() {
            return TYPE;
        }
    }
}
