package com.marco.otherside.energy;

import com.marco.otherside.computer.ComputerBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Low-Voltage Wire: a thin orange line on little terracotta insulators, like the ones strung between poles. It carries
 * a panel's energy like a {@link CableBlock cable} (and joins up with cables), and it is the only line, with the Wire
 * Connectors its spool strings wires between ({@link LowVoltageWireItem}), that can power a Computer
 * ({@link EnergyNetwork.Consumer#lowVoltage()}).
 */
public class LowVoltageWireBlock extends CableBlock {

    public static final MapCodec<LowVoltageWireBlock> CODEC = simpleCodec(LowVoltageWireBlock::new);

    public LowVoltageWireBlock(Properties properties) {
        super(0.0625F, properties);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean joins(BlockState state) {
        return connects(state) || state.getBlock() instanceof ComputerBlock;
    }
}
