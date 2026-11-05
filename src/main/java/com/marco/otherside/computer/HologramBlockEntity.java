package com.marco.otherside.computer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.EnergyNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** The Holographic Projector's base: once a second it checks whether Saf can reach it, lighting it up or off. */
public class HologramBlockEntity extends BlockEntity {

    /** Ticks between the checks of the link. */
    public static final int CHECK = 20;

    /** Client (the renderer): how much Saf has appeared (0 to 1), the way her body faces, the last frame drawn. */
    public float appear;
    public float bodyYaw = Float.NaN;
    public long lastFrame;
    /** Client: the pose shown, the one fading out, how far the fade is (0..1), and when someone last came near. */
    public String pose = "front";
    public String lastPose = "front";
    public float poseFade = 1.0F;
    public boolean someoneNear;
    public float nearSince = -1000.0F;

    public HologramBlockEntity(BlockPos pos, BlockState state) {
        super(OtherSide.HOLO_PROJECTOR_ENTITY.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, HologramBlockEntity projector) {
        if ((level.getGameTime() + pos.asLong()) % CHECK != 0) {
            return;
        }
        boolean on = linked(level, pos);
        if (on != state.getValue(HologramBlock.ACTIVE)) {
            HologramBlock.setActive(level, pos, on);
            level.playSound(null, pos, on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, on ? 1.6F : 1.3F);
        }
    }

    /**
     * Whether the projector at {@code base} is joined (touching, or along wires and cables) to a Data Server that is
     * itself joined to a Computer with Saf's processor.
     */
    public static boolean linked(Level level, BlockPos base) {
        List<BlockPos> servers = new ArrayList<>();
        // the projector's two halves both touch the network
        search(level, List.of(base, base.above()), state -> state.getBlock() instanceof DataServerBlock, servers, false);
        if (servers.isEmpty()) {
            return false;
        }
        List<BlockPos> computers = new ArrayList<>();
        search(level, servers, state -> state.getBlock() instanceof ComputerBlock, computers, true);
        for (BlockPos at : computers) {
            if (level.getBlockEntity(at) instanceof ComputerBlockEntity computer && computer.system() == ComputerSystem.SAF) {
                return true;
            }
        }
        return false;
    }

    /**
     * The blocks matching {@code wanted} reached from {@code from} through lines (and, when {@code throughServers}, other
     * Data Servers touching each other), into {@code found}.
     */
    private static void search(Level level, List<BlockPos> from, Predicate<BlockState> wanted, List<BlockPos> found, boolean throughServers) {
        Set<BlockPos> seen = new HashSet<>(from);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(from);
        int lines = 0;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (BlockPos next : EnergyNetwork.neighbours(level, at)) {
                if (!seen.add(next) || !level.isLoaded(next)) {
                    continue;
                }
                BlockState state = level.getBlockState(next);
                if (wanted.test(state)) {
                    found.add(next);
                } else if (EnergyNetwork.isLine(state) && lines++ < ComputerBlockEntity.DEVICE_REACH) {
                    queue.add(next);
                } else if (throughServers && state.getBlock() instanceof DataServerBlock) {
                    queue.add(next);
                }
            }
        }
    }
}
