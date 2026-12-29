package com.marco.otherside.client;

import com.marco.otherside.worldgen.pyramid.PyramidWard;
import com.marco.otherside.worldgen.pyramid.SunPyramidPlan;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** 1.100.0: the pyramid the player is in, drawn again on the client, so that its guarded blocks do not crack under a pickaxe. */
public final class PyramidWardClient {

    private record Drawn(PyramidWard.Told told, SunPyramidPlan plan) {
    }

    @Nullable
    private static volatile Drawn drawn;
    @Nullable
    private static PyramidWard.Told last;

    private PyramidWardClient() {
    }

    public static void init() {
        PyramidWard.clientTold = PyramidWardClient::told;
        PyramidWard.clientGuards = PyramidWardClient::guards;
    }

    private static void told(PyramidWard.Told told) {
        last = told;
        Drawn now = drawn;
        if (now != null && now.told.at().equals(told.at()) && now.told.seed() == told.seed()) {
            drawn = new Drawn(told, now.plan);
        } else {
            // (it takes a moment: until then the server alone refuses)
            Util.backgroundExecutor().execute(() -> {
                SunPyramidPlan plan = SunPyramidPlan.of(told.seed());
                if (last != null && last.at().equals(told.at())) {
                    drawn = new Drawn(last, plan);
                }
            });
        }
    }

    private static boolean guards(BlockPos pos, BlockState state) {
        Drawn d = drawn;
        return d != null && d.told.guarded() && PyramidWard.holds(d.plan, d.told.at(), Rotation.values()[d.told.turn() & 3], pos, state);
    }
}
