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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Void Castle (1.44.0): a dimension of nothing but the void, an island and a huge gothic castle laid out from the
 * world's seed ({@link CastlePlan}). The Void Key takes a player there, to the ring at the end of the way to the castle,
 * and back to where they left from.
 */
public final class VoidCastle {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_castle"));
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    static {
        GENERATORS.register("void_castle", () -> VoidCastleGenerator.CODEC);
    }

    /** Where the return from the castle is kept on the player. */
    private static final String RETURN = "otherside_void_return";

    private VoidCastle() {
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
    }

    public static boolean inCastle(Level level) {
        return level.dimension() == LEVEL;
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
        player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, yaw, 0.0F,
                DimensionTransition.PLACE_PORTAL_TICKET.then(entity -> {
                    if (entity.level() instanceof ServerLevel arrived) {
                        arrived.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0D, at.z, 50, 0.5D, 1.0D, 0.5D, 0.06D);
                        arrived.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.4F);
                    }
                })));
        player.fallDistance = 0.0F;
        return true;
    }
}
