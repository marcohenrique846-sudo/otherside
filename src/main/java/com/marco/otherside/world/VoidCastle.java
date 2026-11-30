package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.worldgen.castle.CastlePlan;
import com.marco.otherside.worldgen.castle.VoidCastleGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * The Void Castle (1.44.0): a dimension of nothing but the void, an island and a huge gothic castle laid out from the
 * world's seed ({@link CastlePlan}). The Star Atlas takes a player there (1.49.0; before, the Void Key did), to the spawn on the
 * lowland at the foot of the mountain, and the portal home beside it back to where they left from.
 */
public final class VoidCastle {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_castle"));
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    static {
        GENERATORS.register("void_castle", () -> VoidCastleGenerator.CODEC);
    }

    /** How long the arrival's cutscene lasts (1.48.0: a beam of blue light falls from the sky and the traveller appears in it). */
    public static final int ARRIVAL_TICKS = 90;
    /** Client: the arrival's cutscene to play (set by the client setup). */
    public static Consumer<ArrivalScene> clientArrival = p -> {
    };

    /** Where the return from the castle is kept on the player. */
    static final String RETURN = "otherside_void_return";

    private VoidCastle() {
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
        modEventBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("1").playToClient(ArrivalScene.TYPE, ArrivalScene.CODEC, (p, c) -> clientArrival.accept(p)));
    }

    public static boolean inCastle(Level level) {
        return level.dimension() == LEVEL;
    }

    /** The world one came to the castle from (the Overworld when it is not known). */
    public static ResourceKey<Level> returnDimension(ServerPlayer player) {
        CompoundTag back = player.getPersistentData().getCompound(RETURN);
        return back.contains("dim") ? ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("dim"))) : Level.OVERWORLD;
    }

    /** Forgets where one came to the castle from (they leave it for somewhere else). */
    public static void forgetReturn(ServerPlayer player) {
        player.getPersistentData().remove(RETURN);
    }

    /** To the castle (keeping where they were), or back from it. False when the way cannot be taken. */
    public static boolean travel(ServerPlayer player) {
        ServerLevel from = player.serverLevel();
        ServerLevel target;
        Vec3 dest;
        float yaw;
        CompoundTag data = player.getPersistentData();
        if (inCastle(from)) {
            CompoundTag back = data.getCompound(RETURN);
            ResourceKey<Level> dim = back.contains("dim")
                    ? ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("dim"))) : Level.OVERWORLD;
            target = player.server.getLevel(dim);
            if (target == null) {
                target = player.server.overworld();
            }
            if (back.contains("x")) {
                dest = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
            } else {
                BlockPos spawn = target.getSharedSpawnPos();
                dest = Vec3.atBottomCenterOf(target.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn));
            }
            yaw = back.contains("yaw") ? back.getFloat("yaw") : player.getYRot();
            data.remove(RETURN);
            if (target.dimension() == Level.OVERWORLD) {
                IslandTravel.forget(player); // (1.73.0: home by the castle's own way)
            }
        } else {
            target = player.server.getLevel(LEVEL);
            if (target == null) {
                return false;
            }
            CompoundTag back = new CompoundTag();
            back.putString("dim", from.dimension().location().toString());
            back.putDouble("x", player.getX());
            back.putDouble("y", player.getY());
            back.putDouble("z", player.getZ());
            back.putFloat("yaw", player.getYRot());
            data.put(RETURN, back);
            dest = Vec3.atBottomCenterOf(CastlePlan.ARRIVAL);
            yaw = 180.0F; // facing north, up the way to the castle
        }
        from.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.3D, 0.9D, 0.3D, 0.06D);
        from.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.5F);
        Vec3 at = dest;
        boolean toCastle = !inCastle(from);
        player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, yaw, 0.0F,
                DimensionTransition.PLACE_PORTAL_TICKET.then(entity -> {
                    if (entity.level() instanceof ServerLevel arrived) {
                        if (toCastle) {
                            beam(arrived, entity, at);
                        } else {
                            arrived.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0D, at.z, 50, 0.5D, 1.0D, 0.5D, 0.06D);
                        }
                        arrived.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.4F);
                    }
                })));
        player.fallDistance = 0.0F;
        return true;
    }

    /**
     * {@code traveller} comes down at {@code at} in a beam of blue light (1.48.0 at the castle; since 1.73.0 on every island of
     * the atlas): its cutscene for them, a column of light for the others.
     */
    public static void beam(ServerLevel arrived, net.minecraft.world.entity.Entity traveller, Vec3 at) {
        if (traveller instanceof ServerPlayer p && p.connection != null && p.connection.hasChannel(ArrivalScene.TYPE)) {
            p.connection.send(new ArrivalScene(BlockPos.containing(at), ARRIVAL_TICKS));
        }
        for (int n = 0; n < 40; n++) {
            arrived.sendParticles(ParticleTypes.END_ROD, at.x, at.y + n * 0.8D, at.z, 2, 0.15D, 0.3D, 0.15D, 0.0D);
        }
        arrived.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 0.2D, at.z, 40, 1.2D, 0.1D, 1.2D, 0.05D);
    }

    /** Server to client (1.48.0): the traveller has just arrived at {@code pos}; play the beam of light they come down in. */
    public record ArrivalScene(BlockPos pos, int ticks) implements CustomPacketPayload {
        public static final Type<ArrivalScene> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_arrival_scene"));
        public static final StreamCodec<FriendlyByteBuf, ArrivalScene> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeVarInt(p.ticks);
                },
                buf -> new ArrivalScene(buf.readBlockPos(), buf.readVarInt()));

        @Override
        public Type<ArrivalScene> type() {
            return TYPE;
        }
    }
}
