package com.marco.otherside.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A computer monitor (Saf's castle). Its screen faces {@code facing} and is off, on the desktop, or showing Saf's face;
 * right-click switches it. Saf turns the castle's dark monitors to her face when she wakes, and off again when she sleeps.
 */
public class MonitorBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<MonitorBlock> CODEC = simpleCodec(MonitorBlock::new);
    public static final EnumProperty<Screen> SCREEN = EnumProperty.create("screen", Screen.class);

    public MonitorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(SCREEN, Screen.OFF));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SCREEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // the screen towards whoever places it
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            Screen next = Screen.values()[(state.getValue(SCREEN).ordinal() + 1) % Screen.values().length];
            level.setBlock(pos, state.setValue(SCREEN, next), 3);
            level.playSound(null, pos, next == Screen.OFF ? SoundEvents.STONE_BUTTON_CLICK_OFF : SoundEvents.STONE_BUTTON_CLICK_ON,
                    SoundSource.BLOCKS, 0.4F, 1.6F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What a monitor shows. */
    public enum Screen implements StringRepresentable {
        OFF("off"),
        DESKTOP("desktop"),
        SAF("saf");

        private final String name;

        Screen(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
