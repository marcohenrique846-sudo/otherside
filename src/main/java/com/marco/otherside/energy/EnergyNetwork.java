package com.marco.otherside.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * How a Solar Panel reaches the machines it powers: the machines right beside it, and any machine at the end of a line
 * of {@link CableBlock cables} touching it (up to {@link #MAX_CABLES} cables), and along the wires hung between
 * {@link WireConnectorBlock Wire Connectors} on the way. A low-voltage machine (the Computer) is only reached through a
 * line touching it (a cable, a {@link LowVoltageWireBlock low-voltage wire} or a Wire Connector), not straight from a
 * panel beside it. Looked up again every tick, so placing or
 * breaking a cable takes effect at once.
 */
public final class EnergyNetwork {

    public static final int MAX_CABLES = 256;

    /** A machine that takes energy from the network. */
    public interface Consumer {
        /** Energy it can take right now (0: full). */
        int energySpace();

        void receiveEnergy(int amount);

        /** Takes its energy only from a line touching it, not from a panel beside it (the Computer). */
        default boolean lowVoltage() {
            return false;
        }
    }

    private EnergyNetwork() {
    }

    /** Whether energy passes along the block in {@code state}: a cable, a wire or a Wire Connector. */
    public static boolean isLine(BlockState state) {
        return state.getBlock() instanceof CableBlock || state.getBlock() instanceof WireConnectorBlock;
    }

    /**
     * Whether a Computer takes its energy from the block in {@code state}: any line (since 1.39.2 a cable powers it just
     * like a low-voltage wire).
     */
    public static boolean isLowVoltage(BlockState state) {
        return isLine(state);
    }

    /** What {@code at} passes energy to: the blocks touching it and, for a Wire Connector, the far ends of its wires. */
    public static List<BlockPos> neighbours(Level level, BlockPos at) {
        List<BlockPos> next = new ArrayList<>(6);
        for (Direction direction : Direction.values()) {
            next.add(at.relative(direction));
        }
        if (level.getBlockEntity(at) instanceof WireConnectorBlockEntity connector) {
            next.addAll(connector.links());
        }
        return next;
    }

    /** The machines reached from {@code origin} (a panel): beside it or along the cables touching it. */
    public static List<Consumer> consumers(Level level, BlockPos origin) {
        return scan(level, origin, null);
    }

    /** As {@link #consumers}, also listing the cables passed through in {@code cablesOut}. */
    public static List<Consumer> scan(Level level, BlockPos origin, @javax.annotation.Nullable List<BlockPos> cablesOut) {
        List<Consumer> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        int cables = 0;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (BlockPos next : neighbours(level, at)) {
                if (!seen.add(next) || !level.isLoaded(next)) {
                    continue;
                }
                if (level.getBlockEntity(next) instanceof Consumer consumer) {
                    if (!consumer.lowVoltage() || isLowVoltage(level.getBlockState(at))) {
                        found.add(consumer);
                    }
                } else if (isLine(level.getBlockState(next)) && cables++ < MAX_CABLES) {
                    queue.add(next);
                    if (cablesOut != null) {
                        cablesOut.add(next);
                    }
                }
            }
        }
        return found;
    }

    /**
     * Shares {@code amount} fairly among {@code takers} (each its space at most; what one cannot take goes to the others).
     * Returns what was left over.
     */
    public static int share(int amount, List<? extends Consumer> takers) {
        List<Consumer> open = new ArrayList<>();
        for (Consumer taker : takers) {
            if (taker.energySpace() > 0) {
                open.add(taker);
            }
        }
        open.sort((a, b) -> Integer.compare(a.energySpace(), b.energySpace()));
        for (int i = 0; i < open.size() && amount > 0; i++) {
            Consumer taker = open.get(i);
            int fair = Math.max(1, amount / (open.size() - i));
            int give = Math.min(Math.min(fair, amount), taker.energySpace());
            taker.receiveEnergy(give);
            amount -= give;
        }
        return amount;
    }
}
