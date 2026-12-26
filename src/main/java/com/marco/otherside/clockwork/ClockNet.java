package com.marco.otherside.clockwork;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.94.0: how turning gets from what gives it to what needs it, along shafts and gears. A machine asks ({@link #draw}); the
 * ways from it to every source are followed once and kept until some block of clockwork changes ({@link #changed}). Energy is
 * kept through gears (twice the torque, half the turns); only long shafts lose some.
 */
public final class ClockNet {

    /** The most blocks one search goes through. */
    public static final int MOST = 1024;

    /** A block that joins shafts. */
    public interface Part {
        /** Whether a shaft end comes out at that side. */
        boolean joins(BlockState state, Direction side);

        /** Whether turning passes through it (a shaft, a gear). */
        default boolean carries(BlockState state) {
            return false;
        }

        /** What the torque is multiplied by when the turning comes in at {@code from} and goes out at {@code to}. */
        default double gear(BlockState state, Direction from, Direction to) {
            return 1.0D;
        }
    }

    /** A block entity that gives turning out at some side. */
    public interface Source {
        boolean gives(Direction side);

        float torque();

        /** The energy it could give now. */
        float left();

        /** Takes up to that much out of it, and says how much it was. */
        float take(float energy);

        /** How fast its shaft goes round (degrees a tick), for the eye. */
        float pace();

        /** Whether it lets go in beats (the escapement). */
        default boolean beats() {
            return false;
        }
    }

    /** A block entity that acts on the escapement's beat. */
    public interface Pulsed {
        void pulse();
    }

    /** What a block on the way has for torque, against the source's. */
    private record Stop(BlockPos pos, float gear) {
    }

    /** The way from a source: what its torque is multiplied by, how much of its energy arrives, and what lies between. */
    private record Route(BlockPos source, float gear, float keeps, List<Stop> stops) {
    }

    /** Everything found from one block's shaft ends. */
    private record Found(List<Route> routes, List<BlockPos> ends) {
    }

    private record Reach(BlockPos pos, Direction from, double gear, int length, Reach back) {
    }

    private static final Map<Level, Map<Integer, Long2ObjectOpenHashMap<Found>>> KNOWN = new WeakHashMap<>();
    /** How many searches were made (for the tests). */
    public static int searches;
    private static int depth;

    private ClockNet() {
    }

    /** Some block of clockwork was put, taken or turned (or came with its chunk): every way is looked for anew when next needed. */
    public static void changed(Level level) {
        if (!level.isClientSide) {
            KNOWN.remove(level);
        }
    }

    private static int mask(Direction... sides) {
        int m = 0;
        for (Direction side : sides) {
            m |= 1 << side.ordinal();
        }
        return m;
    }

    private static Found find(Level level, BlockPos pos, Direction... sides) {
        return KNOWN.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(mask(sides), m -> new Long2ObjectOpenHashMap<>())
                .computeIfAbsent(pos.asLong(), p -> search(level, pos.immutable(), sides));
    }

    private static Found search(Level level, BlockPos start, Direction... sides) {
        searches++;
        List<Route> routes = new ArrayList<>();
        List<BlockPos> ends = new ArrayList<>();
        BlockState own = level.getBlockState(start);
        if (!(own.getBlock() instanceof Part me)) {
            return new Found(routes, ends);
        }
        it.unimi.dsi.fastutil.longs.LongOpenHashSet seen = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        seen.add(start.asLong());
        ArrayDeque<Reach> next = new ArrayDeque<>();
        for (Direction side : sides) {
            if (me.joins(own, side)) {
                next.add(new Reach(start.relative(side), side.getOpposite(), 1.0D, 0, null));
            }
        }
        while (!next.isEmpty() && seen.size() < MOST) {
            Reach at = next.poll();
            if (!level.isLoaded(at.pos) || seen.contains(at.pos.asLong())) {
                continue;
            }
            BlockState state = level.getBlockState(at.pos);
            if (!(state.getBlock() instanceof Part part) || !part.joins(state, at.from)) {
                continue;
            }
            seen.add(at.pos.asLong());
            if (part.carries(state)) {
                for (Direction side : Direction.values()) {
                    if (side != at.from && part.joins(state, side)) {
                        next.add(new Reach(at.pos.relative(side), side.getOpposite(), at.gear * part.gear(state, side, at.from), at.length + 1, at));
                    }
                }
                continue;
            }
            ends.add(at.pos);
            if (level.getBlockEntity(at.pos) instanceof Source source && source.gives(at.from)) {
                List<Stop> stops = new ArrayList<>();
                for (Reach r = at.back; r != null; r = r.back) {
                    stops.add(new Stop(r.pos, (float) (at.gear / r.gear)));
                }
                routes.add(new Route(at.pos, (float) at.gear, keeps(at.length), stops));
            }
        }
        return new Found(routes, Collections.unmodifiableList(ends));
    }

    /** What part of the energy arrives over that many blocks of shaft. */
    public static float keeps(int length) {
        int free = ClockConfig.of(ClockConfig.SHAFT_FREE);
        int stretches = Math.max(0, (length - 1) / free);
        return (float) Math.pow(1.0D - ClockConfig.of(ClockConfig.SHAFT_LOSS), stretches);
    }

    /** Takes up to {@code want} energy for the block at {@code pos}, from sources that turn hard enough. Returns what arrived. */
    public static float draw(Level level, BlockPos pos, float want, float least, Direction... sides) {
        if (want <= 0.0F || depth > 4) {
            return 0.0F;
        }
        depth++;
        try {
            float got = 0.0F;
            for (Route route : find(level, pos, sides).routes) {
                if (got >= want - 1.0E-4F) {
                    break;
                }
                if (!(level.getBlockEntity(route.source) instanceof Source source) || source.torque() * route.gear < least - 1.0E-3F || route.keeps <= 0.0F) {
                    continue;
                }
                float took = source.take((want - got) / route.keeps);
                if (took <= 0.0F) {
                    continue;
                }
                got += took * route.keeps;
                float pace = source.pace();
                for (Stop stop : route.stops) {
                    if (level.getBlockEntity(stop.pos) instanceof KineticBlockEntity shaft) {
                        shaft.turn(pace / stop.gear);
                    }
                }
            }
            return got;
        } finally {
            depth--;
        }
    }

    /** The hardest turning that reaches {@code pos} now (0: none). */
    public static float torque(Level level, BlockPos pos, Direction... sides) {
        if (depth > 4) {
            return 0.0F;
        }
        depth++;
        try {
            float best = 0.0F;
            for (Route route : find(level, pos, sides).routes) {
                if (level.getBlockEntity(route.source) instanceof Source source && source.left() > 0.0F) {
                    best = Math.max(best, source.torque() * route.gear);
                }
            }
            return best;
        } finally {
            depth--;
        }
    }

    /** Whether an escapement stands between {@code pos} and its turning. */
    public static boolean beaten(Level level, BlockPos pos, Direction... sides) {
        for (Route route : find(level, pos, sides).routes) {
            if (level.getBlockEntity(route.source) instanceof Source source && source.beats()) {
                return true;
            }
        }
        return false;
    }

    /** The blocks at the ends of the shafts that leave {@code pos}. */
    public static List<BlockPos> ends(Level level, BlockPos pos, Direction... sides) {
        return find(level, pos, sides).ends;
    }
}
