package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The bottom of a {@link GlassDoorBlock}: opens the door while a player is near it. */
public class GlassDoorBlockEntity extends BlockEntity {

    /** How far (horizontally, in blocks) from the door a player opens it. */
    public static final double REACH = 2.5D;
    private static final int CHECK_INTERVAL = 4;

    public GlassDoorBlockEntity(BlockPos pos, BlockState state) {
        super(OtherSide.GLASS_DOOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GlassDoorBlockEntity door) {
        if ((level.getGameTime() + pos.asLong()) % CHECK_INTERVAL != 0) {
            return;
        }
        AABB area = new AABB(pos).expandTowards(0.0D, GlassDoorBlock.HEIGHT - 1, 0.0D).inflate(REACH, 0.5D, REACH);
        boolean near = !level.getEntitiesOfClass(Player.class, area, p -> !p.isSpectator() && p.isAlive()).isEmpty();
        GlassDoorBlock.setOpen(level, pos, near);
    }
}
