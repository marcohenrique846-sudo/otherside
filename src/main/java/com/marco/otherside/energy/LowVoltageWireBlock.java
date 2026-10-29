package com.marco.otherside.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.PipeBlock;

/**
 * A Low-Voltage Wire: a thin orange line on little terracotta insulators, like the ones strung between poles. It carries
 * a panel's energy just like a {@link CableBlock cable} (and joins up with cables), Computers included; its spool strings
 * wires between Wire Connectors ({@link LowVoltageWireItem}).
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
}
