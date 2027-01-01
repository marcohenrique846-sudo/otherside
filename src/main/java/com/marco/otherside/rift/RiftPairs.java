package com.marco.otherside.rift;

import com.marco.otherside.eden.CrimsonEden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Which rift of the violet woods leads to which of the Eden, kept with the world. The one over there is made when somebody first falls
 * into the one here, near where they come down; two rifts close to each other here may share one there.
 */
public class RiftPairs extends SavedData {

    private static final String NAME = "otherside_crimson_rifts";
    /** One over there this near to where one comes down serves another rift too. */
    private static final int SHARED = 64;
    /** How far from its rift one is set down at the least, and looked for at the most (from its middle). */
    private static final int BESIDE = 13;
    private static final int FAR = 40;

    /** A rift ({@code here}: its heart) and the one it leads to, with the place beside that one where one comes down. */
    public record Pair(ResourceKey<Level> level, BlockPos here, BlockPos there, BlockPos landing) {
    }

    private final List<Pair> pairs = new ArrayList<>();

    public static RiftPairs get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(RiftPairs::new, RiftPairs::load, null), NAME);
    }

    public List<Pair> all() {
        return List.copyOf(this.pairs);
    }

    @Nullable
    private Pair of(ResourceKey<Level> level, BlockPos here) {
        return this.pairs.stream().filter(p -> p.level().equals(level) && p.here().equals(here)).findFirst().orElse(null);
    }

    /** Whether the rift at {@code here} has been gone through, and where that led. */
    @Nullable
    public BlockPos known(ResourceKey<Level> level, BlockPos here) {
        Pair pair = of(level, here);
        return pair == null ? null : pair.landing();
    }

    /** Where the rift {@code here} of {@code from} comes out in {@code eden} (its feet); the first time, the rift back is made by it. */
    public BlockPos there(ServerLevel from, BlockPos here, ServerLevel eden) {
        Pair pair = of(from.dimension(), here);
        if (pair != null && eden.getBlockState(pair.there()).is(Rift.HEART.get())) {
            BlockPos landing = stands(eden, pair.landing()) ? pair.landing() : beside(eden, pair.there());
            return landing == null ? pair.landing() : landing;
        }
        this.pairs.remove(pair);
        BlockPos landing = CrimsonEden.landing(eden, here);
        BlockPos there = this.pairs.stream().map(Pair::there).filter(p -> Math.hypot(p.getX() - landing.getX(), p.getZ() - landing.getZ()) < SHARED && eden.getBlockState(p).is(Rift.HEART.get()))
                .findFirst().orElse(null);
        if (there == null) {
            BlockPos at = site(eden, landing);
            RiftClearing.fell(eden, at);
            RiftShape shape = new RiftShape(at, here.asLong() * 31L + 1104L, RiftShape.Kind.EDEN);
            shape.carve(eden, RiftShape.box(at), (x, z) -> ground(eden, x, z));
            there = shape.heart();
        }
        BlockPos down = Math.hypot(there.getX() - landing.getX(), there.getZ() - landing.getZ()) >= BESIDE ? landing : beside(eden, there);
        pair = new Pair(from.dimension(), here.immutable(), there, down == null ? landing : down);
        this.pairs.add(pair);
        this.setDirty();
        return pair.landing();
    }

    /** The rift that leads to {@code there}: {@code came} (where the one who falls came from) if it is one of them, or the first. */
    @Nullable
    public Pair back(BlockPos there, @Nullable BlockPos came) {
        Pair first = null;
        for (Pair pair : this.pairs) {
            if (pair.there().equals(there)) {
                if (pair.here().equals(came)) {
                    return pair;
                }
                first = first == null ? pair : first;
            }
        }
        return first;
    }

    // ------------------------------------------------------------------------------------------------------------------ places

    /** The first free height over the ground at {@code (x, z)}: not a tree's crown, nor its trunk, nor what grows. */
    static int ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
        while (p.getY() > level.getMinBuildHeight() + 1) {
            BlockState s = level.getBlockState(p);
            if (s.getFluidState().isEmpty() && s.isSolid() && !RiftClearing.trunk(s) && !RiftClearing.crown(s) && s.isCollisionShapeFullBlock(level, p)) {
                break;
            }
            p.move(0, -1, 0);
        }
        return p.getY() + 1;
    }

    /** Whether one can stand with one's feet at {@code feet}, dry, with nothing over one's head up to the sky. */
    static boolean stands(ServerLevel level, BlockPos feet) {
        if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP) || level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ()) > feet.getY()) {
            return false;
        }
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))) {
            if (!level.getFluidState(p).isEmpty()) {
                return false;
            }
        }
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty();
    }

    /**
     * The best place to come down by the rift whose heart is at {@code heart}, or null if all round it is water: dry, under the open sky,
     * level with what is round it, with the fewest crowns near, and not far.
     */
    @Nullable
    public static BlockPos beside(ServerLevel level, BlockPos heart) {
        BlockPos best = null;
        double least = Double.MAX_VALUE;
        for (int r = BESIDE; r <= FAR; r += 3) {
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2.0D * i / 24.0D + r;
                int x = heart.getX() + (int) Math.round(Math.cos(a) * r);
                int z = heart.getZ() + (int) Math.round(Math.sin(a) * r);
                BlockPos feet = new BlockPos(x, ground(level, x, z), z);
                if (!stands(level, feet)) {
                    continue;
                }
                double bad = r * 0.35D + Math.abs(feet.getY() - heart.getY() - RiftShape.DEPTH) * 0.5D;
                for (int k = 0; k < 8; k++) {
                    for (int n = 2; n <= 6; n += 2) {
                        double b = Math.PI * 0.25D * k;
                        int over = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + (int) Math.round(Math.cos(b) * n), z + (int) Math.round(Math.sin(b) * n)) - feet.getY();
                        bad += over > 2 ? 2.0D - n * 0.2D : 0.0D;
                    }
                }
                if (bad < least) {
                    least = bad;
                    best = feet;
                }
            }
            if (best != null && least < 7.0D + r * 0.35D) {
                break;
            }
        }
        return best;
    }

    /** Where near {@code landing} the rift of the Eden is made: on the most level dry land there is. */
    private static BlockPos site(ServerLevel level, BlockPos landing) {
        BlockPos best = null;
        int least = Integer.MAX_VALUE;
        for (int r : new int[]{22, 30, 40}) {
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2.0D * i / 10.0D + r;
                int x = landing.getX() + (int) Math.round(Math.cos(a) * r);
                int z = landing.getZ() + (int) Math.round(Math.sin(a) * r);
                int lo = Integer.MAX_VALUE;
                int hi = Integer.MIN_VALUE;
                int bad = 0;
                int[] rim = new int[8];
                for (int k = 0; k < 16; k++) {
                    double b = Math.PI * 0.25D * k;
                    double n = k < 8 ? 7.0D : 11.0D;
                    int px = x + (int) Math.round(Math.cos(b) * n);
                    int pz = z + (int) Math.round(Math.sin(b) * n);
                    int y = ground(level, px, pz);
                    if (k < 8) {
                        rim[k] = y;
                    }
                    lo = Math.min(lo, y);
                    hi = Math.max(hi, y);
                    bad += !level.getFluidState(new BlockPos(px, y, pz)).isEmpty() ? 6 : level.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz) > y ? 2 : 0;
                }
                bad += (hi - lo) * 2;
                if (bad < least) {
                    least = bad;
                    java.util.Arrays.sort(rim);
                    best = new BlockPos(x, Mth.clamp(rim[4], level.getMinBuildHeight() + 32, level.getMaxBuildHeight() - 32), z);
                }
            }
            if (least <= 14) {
                break;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------------------------------ kept

    private static RiftPairs load(CompoundTag tag, HolderLookup.Provider registries) {
        RiftPairs out = new RiftPairs();
        for (Tag one : tag.getList("Pairs", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) one;
            out.pairs.add(new Pair(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Level"))), BlockPos.of(t.getLong("Here")), BlockPos.of(t.getLong("There")),
                    BlockPos.of(t.getLong("Landing"))));
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Pair pair : this.pairs) {
            CompoundTag t = new CompoundTag();
            t.putString("Level", pair.level().location().toString());
            t.putLong("Here", pair.here().asLong());
            t.putLong("There", pair.there().asLong());
            t.putLong("Landing", pair.landing().asLong());
            list.add(t);
        }
        tag.put("Pairs", list);
        return tag;
    }

    /** For the tests: as if the two had been gone through. */
    public void join(Pair pair) {
        this.pairs.add(pair);
        this.setDirty();
    }
}
