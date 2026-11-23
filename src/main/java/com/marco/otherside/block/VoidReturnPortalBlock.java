package com.marco.otherside.block;

import com.marco.otherside.world.VoidCastle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The portal home (1.48.0): set into the ground of the Void Castle's island, beside the arrival and before the gate. Whoever
 * steps down into it is taken back to where they came from, as the Void Key would.
 */
public class VoidReturnPortalBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 12.0D, 16.0D);
    /** Ticks a traveller must wait before a portal takes them again. */
    public static final int COOLDOWN = 60;

    public VoidReturnPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || !VoidCastle.inCastle(level)) {
            return;
        }
        if (player.isOnPortalCooldown() || player.isPassenger() || player.isVehicle() || player.isSpectator()) {
            return;
        }
        if (VoidCastle.travel(player)) {
            player.setPortalCooldown(COOLDOWN);
            player.displayClientMessage(Component.translatable("message.otherside.void_key.back").withStyle(ChatFormatting.DARK_AQUA), true);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        double y = pos.getY() + 0.8D;
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z, 0.0D, 0.04D + random.nextDouble() * 0.04D, 0.0D);
        }
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.03D + random.nextDouble() * 0.05D, 0.0D);
        }
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.1D, z, 0.0D, 0.02D, 0.0D);
        }
    }
}
