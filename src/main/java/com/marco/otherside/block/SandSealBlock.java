package com.marco.otherside.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Unbreakable sandstone seal that protects the sanctuary vault.
 * When the Dune Guardian dies, door seals vanish and wall seals turn into regular chiseled sandstone.
 */
public class SandSealBlock extends Block {

    public static final BooleanProperty DOOR = BooleanProperty.create("door");

    public SandSealBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(DOOR, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DOOR);
    }

    public static void dissolve(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(DOOR)) {
            level.destroyBlock(pos, false);
        } else {
            level.levelEvent(2001, pos, Block.getId(state));
            level.setBlock(pos, Blocks.CHISELED_SANDSTONE.defaultBlockState(), 3);
        }
    }
}
