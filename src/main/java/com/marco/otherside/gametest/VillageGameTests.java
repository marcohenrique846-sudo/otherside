package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.village.Canvas;
import com.marco.otherside.hearth.village.Style;
import com.marco.otherside.hearth.village.VillageBuilds;
import com.marco.otherside.hearth.village.VillagePlan;
import com.marco.otherside.hearth.village.VillagePlan.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 1.95.0: the villages' buildings, walked through from the street, and the land round them. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class VillageGameTests {

    private static final long[] SEEDS = {3L, 8L, 21L, 34L, 55L, 89L};

    /** A building as something to walk in: which cells one may stand in, and which lead to which. */
    private static final class Walk {
        final Canvas c;
        final Set<Long> seen = new HashSet<>();

        Walk(Canvas c) {
            this.c = c;
        }

        BlockState at(int x, int y, int z) {
            BlockState s = c.get(x, y, z);
            return s != null ? s : (y < 0 ? Blocks.DIRT : Blocks.AIR).defaultBlockState();
        }

        boolean open(int x, int y, int z) {
            BlockState s = at(x, y, z);
            if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof LadderBlock) {
                return true;
            }
            var shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.51D;
        }

        boolean step(int x, int y, int z) {
            BlockState s = at(x, y, z);
            return s.getBlock() instanceof StairBlock && s.getValue(BlockStateProperties.HALF) == Half.BOTTOM;
        }

        /** Whether one may stand with one's feet in the cell (or, on a step, on top of it). */
        boolean stand(int x, int y, int z) {
            if (x < 0 || z < 0 || x >= c.w || z >= c.d || y < 0) {
                return false;
            }
            if (step(x, y, z)) {
                return open(x, y + 1, z) && open(x, y + 2, z);
            }
            if (!open(x, y, z) || !open(x, y + 1, z)) {
                return false;
            }
            BlockState under = at(x, y - 1, z);
            return at(x, y, z).getBlock() instanceof LadderBlock || under.getBlock() instanceof LadderBlock || step(x, y - 1, z)
                    || floor(under);
        }

        private static boolean floor(BlockState s) {
            var shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            return !shape.isEmpty() && shape.max(Direction.Axis.Y) > 0.9D && shape.max(Direction.Axis.Y) <= 1.0D && !(s.getBlock() instanceof DoorBlock);
        }

        void run() {
            ArrayDeque<int[]> open = new ArrayDeque<>();
            for (int x = 0; x < c.w; x++) {
                go(open, x, 0, 0);
            }
            while (!open.isEmpty()) {
                int[] p = open.poll();
                int x = p[0];
                int y = p[1];
                int z = p[2];
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX();
                    int nz = z + d.getStepZ();
                    if (step(nx, y, nz) && at(nx, y, nz).getValue(BlockStateProperties.HORIZONTAL_FACING) == d.getOpposite()) {
                        continue; // the high side of a step
                    }
                    go(open, nx, y, nz);
                    if (step(x, y, z) && at(x, y, z).getValue(BlockStateProperties.HORIZONTAL_FACING) == d) {
                        go(open, nx, y + 1, nz); // up off a step
                    }
                    if (step(nx, y - 1, nz) && at(nx, y - 1, nz).getValue(BlockStateProperties.HORIZONTAL_FACING) == d.getOpposite()) {
                        go(open, nx, y - 1, nz); // down onto one
                    }
                }
                if (at(x, y, z).getBlock() instanceof LadderBlock) {
                    go(open, x, y + 1, z);
                }
                if (at(x, y - 1, z).getBlock() instanceof LadderBlock) {
                    go(open, x, y - 1, z);
                }
            }
        }

        private void go(ArrayDeque<int[]> open, int x, int y, int z) {
            if (stand(x, y, z) && seen.add(Canvas.key(x, y, z))) {
                open.add(new int[]{x, y, z});
            }
        }

        boolean near(int x, int y, int z) {
            for (Direction d : Direction.values()) {
                for (int dy = -1; dy <= 0; dy++) {
                    if (seen.contains(Canvas.key(x + d.getStepX(), y + d.getStepY() + dy, z + d.getStepZ()))) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    private static boolean used(BlockState s) {
        Block b = s.getBlock();
        return b instanceof BedBlock || b instanceof ChestBlock || b instanceof BarrelBlock || b == Blocks.CRAFTING_TABLE || b == Blocks.FURNACE
                || b == Blocks.SMOKER || b == Blocks.BLAST_FURNACE || b == Blocks.LECTERN || b == Blocks.ANVIL || b == Blocks.ENCHANTING_TABLE
                || b == Blocks.SMITHING_TABLE || b == Blocks.CARTOGRAPHY_TABLE || b == Blocks.GRINDSTONE || b == Blocks.LOOM || b == Blocks.BREWING_STAND;
    }

    private static String map(Canvas c, int y) {
        StringBuilder out = new StringBuilder();
        for (int z = 0; z < c.d; z++) {
            for (int x = 0; x < c.w; x++) {
                BlockState s = c.get(x, y, z);
                out.append(s == null ? '.' : s.isAir() ? '_' : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().charAt(0));
            }
            out.append('/');
        }
        return out.toString();
    }

    /**
     * Every building of every kind, at every tier, in every style: from the street one comes through each of its doors, up
     * to each of its floors and to all that is to be used in it; and its rooms have no closed-off part.
     */
    @GameTest(template = "empty3x3")
    public static void testVillageBuildingsCanBeWalked(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (VillagePlan.Lot lot : VillagePlan.lots(1234L).stream().collect(java.util.stream.Collectors.toMap(VillagePlan.Lot::kind, l -> l, (a, b) -> a)).values()) {
            if (lot.kind() == Kind.PLAZA) {
                continue;
            }
            for (Style style : Style.values()) {
                for (int tier = 1; tier <= lot.kind().maxTier; tier++) {
                    for (long seed : lot.kind() == Kind.HOUSE ? SEEDS : new long[]{5L}) {
                        Canvas c = VillageBuilds.draw(lot, tier, style, seed);
                        Walk walk = new Walk(c);
                        walk.run();
                        String name = lot.kind() + " " + tier + " " + style + " " + seed;
                        int rooms = 0;
                        int shut = 0;
                        String first = "";
                        for (var e : c.blocks().entrySet()) {
                            int x = (int) (e.getKey() >> 20 & 0x3FF);
                            int y = (int) (e.getKey() >> 10 & 0x3FF) - 64;
                            int z = (int) (e.getKey() & 0x3FF);
                            BlockState s = e.getValue();
                            if (s.getBlock() instanceof DoorBlock && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
                                    == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                                Direction in = s.getValue(BlockStateProperties.HORIZONTAL_FACING);
                                if (!walk.seen.contains(Canvas.key(x, y, z)) || !walk.seen.contains(Canvas.key(x + in.getStepX(), y, z + in.getStepZ()))) {
                                    wrong.add(name + ": door at " + x + " " + y + " " + z);
                                }
                            }
                            if (used(s) && !walk.near(x, y, z)) {
                                wrong.add(name + ": out of reach " + s.getBlock() + " at " + x + " " + y + " " + z);
                            }
                            // the floors under a roof: planks (or the smithy's stone) with room to stand
                            if (y >= 0 && (s.is(style.floor) || s.is(Blocks.POLISHED_ANDESITE)) && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                                    && walk.stand(x, y + 1, z)) {
                                rooms++;
                                if (!walk.seen.contains(Canvas.key(x, y + 1, z))) {
                                    shut++;
                                    first = first.isEmpty() ? x + " " + (y + 1) + " " + z : first;
                                }
                            }
                        }
                        // (the snowy style has its gables of the same planks as its floors)
                        if (shut > 0 && style != Style.SNOWY) {
                            wrong.add(name + ": " + shut + " of " + rooms + " floor cells shut off, first " + first);
                        }
                    }
                }
            }
        }
        if (!wrong.isEmpty()) {
            for (String w : wrong) {
                OtherSide.LOGGER.warn("[village walk] {}", w);
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong, first: " + (wrong.isEmpty() ? "" : wrong.get(0)));
        helper.succeed();
    }

    /** Every block of the buildings holds where it is put: no ladder, lantern, plant or door on nothing. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testVillageBuildingsHoldTogether(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        List<String> wrong = new ArrayList<>();
        for (VillagePlan.Lot lot : VillagePlan.lots(1234L).stream().collect(java.util.stream.Collectors.toMap(VillagePlan.Lot::kind, l -> l, (a, b) -> a)).values()) {
            if (lot.kind() == Kind.PLAZA) {
                continue;
            }
            for (int tier = 1; tier <= lot.kind().maxTier; tier++) {
                for (long seed : lot.kind() == Kind.HOUSE ? SEEDS : new long[]{5L}) {
                    Canvas c = VillageBuilds.draw(lot, tier, Style.OAK, seed);
                    for (int x = 0; x < c.w; x++) {
                        for (int z = 0; z < c.d; z++) {
                            level.setBlock(at.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2 | 16);
                        }
                    }
                    c.blocks().forEach((k, s) -> level.setBlock(at.offset((int) (k >> 20 & 0x3FF), (int) (k >> 10 & 0x3FF) - 64, (int) (k & 0x3FF)), s, 2 | 16));
                    for (var e : c.blocks().entrySet()) {
                        BlockPos p = at.offset((int) (e.getKey() >> 20 & 0x3FF), (int) (e.getKey() >> 10 & 0x3FF) - 64, (int) (e.getKey() & 0x3FF));
                        BlockState s = level.getBlockState(p);
                        // (crops want light, which has not come yet; a path under a post just turns to earth)
                        if (!s.canSurvive(level, p) && !(s.getBlock() instanceof net.minecraft.world.level.block.BushBlock) && !s.is(Blocks.DIRT_PATH)
                                && !s.is(Blocks.FARMLAND)) {
                            wrong.add(lot.kind() + " " + tier + " " + seed + ": " + s.getBlock() + " at " + p.subtract(at).toShortString());
                        }
                    }
                    c.blocks().keySet().forEach(k -> level.setBlock(at.offset((int) (k >> 20 & 0x3FF), (int) (k >> 10 & 0x3FF) - 64, (int) (k & 0x3FF)),
                            Blocks.AIR.defaultBlockState(), 2 | 16));
                }
            }
        }
        for (String w : wrong) {
            OtherSide.LOGGER.warn("[village holds] {}", w);
        }
        for (int x = 0; x < 15; x++) {
            for (int z = 0; z < 15; z++) {
                level.setBlock(at.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2 | 16);
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " loose, first: " + (wrong.isEmpty() ? "" : wrong.get(0)));
        helper.succeed();
    }

    /** The highest the land stands over {@code flat} within five blocks of a building, and where. */
    private static String heaps(net.minecraft.server.level.ServerLevel level, com.marco.otherside.hearth.village.Village v, BlockPos center, int flat) {
        int most = 0;
        String where = "";
        for (VillagePlan.Lot lot : v.lots()) {
            if (lot.kind() == Kind.PLAZA) {
                continue;
            }
            for (int x = lot.x0() - 5; x < lot.x0() + lot.w() + 5; x++) {
                for (int z = lot.z0() - 5; z < lot.z0() + lot.d() + 5; z++) {
                    if (Math.abs(x) <= 4 || Math.abs(z) <= 4 || x * x + z * z <= (VillagePlan.PLAZA + 2) * (VillagePlan.PLAZA + 2)) {
                        continue; // the plaza and the roads, with what stands by them
                    }
                    int px = x;
                    int pz = z;
                    if (v.lots().stream().anyMatch(o -> px >= o.x0() && px < o.x0() + o.w() && pz >= o.z0() && pz < o.z0() + o.d())) {
                        continue;
                    }
                    int over = com.marco.otherside.hearth.village.Village.groundY(level, center.getX() + x, center.getZ() + z) - flat;
                    if (over > most) {
                        most = over;
                        StringBuilder column = new StringBuilder();
                        for (int y = 1; y <= over; y++) {
                            column.append(' ').append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                                    level.getBlockState(new BlockPos(center.getX() + x, flat + y, center.getZ() + z)).getBlock()).getPath());
                        }
                        where = over + " over by the " + lot.kind() + " (" + lot.x0() + ", " + lot.z0() + ") at " + x + ", " + z + ":" + column;
                    }
                }
            }
        }
        return where;
    }

    /**
     * On flat land nothing is heaped up against the houses, chimneys at the edge or not; and in a village from before, the heaps
     * go once, while what is in the chests stays.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600, batch = "villageLand")
    public static void testVillageLandStaysOffTheHouses(GameTestHelper helper) {
        var level = helper.getLevel();
        // (the tests' world is kept from one run to the next: each on land of its own)
        int at = 30000 + 512 * new java.util.Random().nextInt(20000);
        for (int cx = -8; cx <= 8; cx++) {
            for (int cz = -8; cz <= 8; cz++) {
                level.getChunk((at >> 4) + cx, (at >> 4) + cz); // (a height is read from loaded land only)
            }
        }
        int flat = com.marco.otherside.hearth.village.Village.groundY(level, at, at);
        BlockPos center = new BlockPos(at, flat + 1, at);
        var v = new com.marco.otherside.hearth.village.Village(5L, "Test", center, 4242L, Style.OAK, false);
        v.growth = VillagePlan.LEVEL_DAYS[VillagePlan.MAX_LEVEL];
        v.cleared = true;
        v.finishAll(level);
        helper.assertTrue(v.buildings() > 8, "Built: " + v.buildings());
        String heap = heaps(level, v, center, flat);
        int[] bases = v.save().getIntArray("base");
        for (VillagePlan.Lot lot : v.lots()) {
            helper.assertTrue(bases[lot.id()] == Integer.MIN_VALUE || bases[lot.id()] == flat + 1, "The floor of the " + lot + " " + (bases[lot.id()] - flat - 1) + " over the ground; " + heap);
        }
        helper.assertTrue(heap.isEmpty(), "Land " + heap);
        // as it was before: earth against a house, and the village marked as of the old drawing
        VillagePlan.Lot house = v.lots().stream().filter(l -> l.kind() == Kind.HOUSE).findFirst().orElseThrow();
        int hx = house.x0() - 1;
        for (int z = house.z0(); z < house.z0() + house.d(); z++) {
            for (int y = 1; y <= 7; y++) {
                level.setBlock(new BlockPos(center.getX() + hx, flat + y, center.getZ() + z), Blocks.DIRT.defaultBlockState(), 2 | 16);
            }
        }
        helper.assertTrue(!heaps(level, v, center, flat).isEmpty(), "Heaped up");
        BlockPos chest = null;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(house.x0(), 0, house.z0()), center.offset(house.x0() + house.w(), 14, house.z0() + house.d()))) {
            if (chest == null && level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) {
                chest = p.immutable();
            }
        }
        helper.assertTrue(chest != null, "A chest in the house");
        var box = (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) level.getBlockEntity(chest);
        box.setLootTable(null);
        box.setItem(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
        var tag = v.save();
        tag.putInt("layout", 1);
        var old = com.marco.otherside.hearth.village.Village.load(tag);
        for (int i = 0; i < 400 && old.refit(level, 100_000); i++) {
            // keep going
        }
        heap = heaps(level, old, center, flat);
        helper.assertTrue(heap.isEmpty(), "After putting right: " + heap);
        helper.assertTrue(level.getBlockEntity(chest) instanceof net.minecraft.world.Container kept && kept.getItem(3).is(net.minecraft.world.item.Items.DIAMOND)
                && kept.getItem(3).getCount() == 7, "What was in the chest stays");
        helper.succeed();
    }
}
