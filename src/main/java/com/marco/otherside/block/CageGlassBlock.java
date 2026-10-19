package com.marco.otherside.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Unbreakable reinforced glass of the Flesh Lab containment cages.
 * Blocks with {@link #DOOR} are the cage doors: a {@link KeycardReaderBlock} next to them toggles {@link #OPEN},
 * which makes them vanish (no model, no collision) so the subject can get out.
 */
public class CageGlassBlock extends TransparentBlock {

    public static final MapCodec<CageGlassBlock> CODEC = simpleCodec(CageGlassBlock::new);
    public static final BooleanProperty DOOR = BooleanProperty.create("door");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public CageGlassBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(DOOR, false).setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends CageGlassBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DOOR, OPEN);
    }

    public static boolean isOpen(BlockState state) {
        return state.getBlock() instanceof CageGlassBlock && state.getValue(DOOR) && state.getValue(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isOpen(state) ? Shapes.empty() : Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isOpen(state) ? Shapes.empty() : Shapes.block();
    }

    /** Never hide a glass face next to an open (invisible) door, or the cage would look see-through. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        if (isOpen(adjacent)) {
            return false;
        }
        return super.skipRendering(state, adjacent, side);
    }
}
