package com.marco.otherside.rift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The heart of a rift. It sends whoever falls towards the light on their way ({@link RiftTravel#begin}), and lifts out again what falls
 * in by itself: things lost over the rim, and creatures that are nobody's, rise softly and are set down beside it.
 */
public class RiftBlockEntity extends BlockEntity {

    /** How far under the rim one must have fallen to be taken (and no longer be able to hold on). */
    private static final int TAKEN = 4;
    /** Ticks after which something is no longer lifted (it is stuck, or flew off by itself). */
    private static final int LIFTED = 200;

    /** Whether the water that springs in the walls as the land is made has been let out. */
    private boolean dried;
    private final Map<UUID, Long> lifted = new HashMap<>();

    public RiftBlockEntity(BlockPos pos, BlockState state) {
        super(Rift.ENTITY.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, RiftBlockEntity heart) {
        if (level.getGameTime() % 70L == Math.floorMod(pos.asLong(), 70L)) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 4.0D, pos.getZ() + 0.5D, Rift.HUM.get(), SoundSource.BLOCKS, 1.3F, 0.9F + 0.2F * level.random.nextFloat(), false);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RiftBlockEntity heart) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (!heart.dried) {
            heart.dried = true;
            heart.setChanged();
            dry(server, pos);
        }
        Vec3 axis = Vec3.atBottomCenterOf(pos);
        int rim = pos.getY() + RiftShape.DEPTH;
        for (Entity entity : server.getEntities((Entity) null, new AABB(pos).inflate(RiftShape.REACH - 2.0D, 0.0D, RiftShape.REACH - 2.0D).expandTowards(0.0D, RiftShape.DEPTH + 2.0D, 0.0D).expandTowards(0.0D, -RiftShape.BOWL, 0.0D),
                e -> !e.isSpectator() && e.isAlive())) {
            double off = Math.hypot(entity.getX() - axis.x, entity.getZ() - axis.z);
            boolean in = touches(server, entity);
            if (entity instanceof ServerPlayer player) {
                boolean falling = !player.onGround() && !player.onClimbable() && !player.getAbilities().flying && !player.isFallFlying() && player.getY() < rim - TAKEN
                        && player.getY() - player.yo < -0.15D && off < RiftShape.CLEAR + 1.6D;
                if (in || falling) {
                    RiftTravel.begin(server, player, pos);
                }
            } else if (in && !heart.lifted.containsKey(entity.getUUID()) && !entity.isPassenger() && !entity.isVehicle() && !(entity instanceof Projectile) && !RiftTravel.follows(entity)) {
                heart.lifted.put(entity.getUUID(), server.getGameTime());
                server.playSound(null, pos, Rift.CLOSE.get(), SoundSource.BLOCKS, 0.5F, 1.5F);
            }
        }
        heart.lift(server, axis, rim);
    }

    /** Whether {@code entity} is in the light. */
    static boolean touches(Level level, Entity entity) {
        BlockPos feet = BlockPos.containing(entity.getX(), entity.getY() + 0.05D, entity.getZ());
        return level.getBlockState(feet).getBlock() instanceof RiftLightBlock || level.getBlockState(feet.below()).getBlock() instanceof RiftLightBlock && !entity.onGround();
    }

    /** What the light does not want rises to the rim, and is carried over it to the nearest side. */
    private void lift(ServerLevel level, Vec3 axis, int rim) {
        var it = this.lifted.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Entity entity = level.getEntity(e.getKey());
            long age = level.getGameTime() - e.getValue();
            if (entity == null || !entity.isAlive() || age > LIFTED || entity.isPassenger()) {
                it.remove();
                continue;
            }
            Vec3 out = entity.position().subtract(axis).multiply(1.0D, 0.0D, 1.0D);
            double off = out.length();
            out = off < 0.1D ? new Vec3(1.0D, 0.0D, 0.0D) : out.scale(1.0D / off);
            entity.fallDistance = 0.0F;
            if (entity.getY() < rim + 1.2D && off < 7.5D) {
                // (up the middle, clear of the walls, slowing as it comes to the rim)
                double up = Math.min(0.42D, 0.14D + (rim + 2.5D - entity.getY()) * 0.06D);
                entity.setDeltaMovement(new Vec3(out.x, 0.0D, out.z).scale(off > RiftShape.CLEAR - 0.6D && entity.getY() < rim ? -0.08D : 0.0D).add(0.0D, up, 0.0D));
            } else if (off < 9.5D) {
                entity.setDeltaMovement(out.x * 0.3D, Math.max(entity.getDeltaMovement().y, entity.getY() < rim + 1.6D ? 0.08D : 0.02D), out.z * 0.3D);
            } else {
                entity.setDeltaMovement(out.scale(0.12D));
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 60, 0, false, false));
                }
                it.remove();
            }
            entity.hasImpulse = true;
            entity.hurtMarked = true;
        }
    }

    /** Lets out of the shaft the springs that broke through its walls while the land was made, and closes the wall where they were. */
    private static void dry(ServerLevel level, BlockPos heart) {
        for (BlockPos p : BlockPos.betweenClosed(heart.offset(-9, 1, -9), heart.offset(9, RiftShape.DEPTH - 1, 9))) {
            if (level.getBlockState(p).getBlock() instanceof LiquidBlock) {
                boolean shaft = Math.hypot(p.getX() - heart.getX(), p.getZ() - heart.getZ()) < RiftShape.CLEAR + 1.0D;
                level.setBlock(p, (shaft ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 2);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Dried", this.dried);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.dried = tag.getBoolean("Dried");
    }
}
