package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.flora.Flora;
import com.marco.otherside.flora.VioletCaves;
import com.marco.otherside.hearth.village.Style;
import com.marco.otherside.hearth.village.Village;
import com.marco.otherside.hearth.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Random;

/** 1.104.0: no village by where one is born; and nothing of a hill left hanging over a village laid on it. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class SettleGameTests {

    /** Over many worlds and many places to be born: every place a village may be founded at is far from there, and every region keeps some. */
    @GameTest(template = "empty3x3")
    public static void testNoVillageBySpawn(GameTestHelper helper) {
        Random random = new Random(4L);
        for (int world = 0; world < 300; world++) {
            long seed = random.nextLong();
            BlockPos hub = new BlockPos(random.nextInt(6000) - 3000, 70, random.nextInt(6000) - 3000);
            int hx = Math.floorDiv(hub.getX() + Villages.REGION / 2, Villages.REGION);
            int hz = Math.floorDiv(hub.getZ() + Villages.REGION / 2, Villages.REGION);
            int within = 0;
            for (int rx = hx - 2; rx <= hx + 2; rx++) {
                for (int rz = hz - 2; rz <= hz + 2; rz++) {
                    for (BlockPos at : Villages.places(seed, rx, rz, hub)) {
                        double d = Math.hypot(at.getX() - hub.getX(), at.getZ() - hub.getZ());
                        helper.assertTrue(d >= Villages.SPAWN_CLEAR, "A village " + d + " blocks from the spawn, in world " + seed);
                        within += d < 1800.0D ? 1 : 0;
                    }
                }
            }
            helper.assertTrue(within > 60, "Places for villages within a walk: " + within);
            helper.assertTrue(Villages.places(seed, hx + 5, hz, hub).equals(Villages.places(seed, hx + 5, hz, null)), "The far regions as they were");
        }
        // whoever is set down by a site sees no village come; whoever walks up from afar finds it standing
        BlockPos site = new BlockPos(1000, 64, 0);
        helper.assertTrue(Villages.watched(site, 284, List.of(new Vec3(900.0D, 70.0D, 0.0D))), "Seen from a hundred blocks");
        helper.assertTrue(Villages.watched(site, 284, List.of(new Vec3(0.0D, 70.0D, 0.0D), new Vec3(1000.0D, 200.0D, 280.0D))), "Seen by one of two");
        helper.assertFalse(Villages.watched(site, 284, List.of(new Vec3(600.0D, 70.0D, 0.0D))), "Not seen from four hundred");
        helper.succeed();
    }

    /** Land of its own for a test, loaded: the middle of it. */
    private static BlockPos land(ServerLevel level, int spread) {
        int x = 30000 + 512 * new Random().nextInt(20000);
        int z = -x - 20000;
        for (int cx = -spread; cx <= spread; cx++) {
            for (int cz = -spread; cz <= spread; cz++) {
                level.getChunk((x >> 4) + cx, (z >> 4) + cz);
            }
        }
        return new BlockPos(x, Village.groundY(level, x, z), z);
    }

    private static void set(ServerLevel level, BlockPos p, Block b) {
        level.setBlock(p, b.defaultBlockState(), 2 | 16);
    }

    private static void banana(ServerLevel level, BlockPos foot, int height) {
        for (int y = 0; y < height; y++) {
            set(level, foot.above(y), Flora.BANANA_STEM.get());
        }
        set(level, foot.above(height), Flora.BANANA_CROWN.get());
    }

    /**
     * A hill with all that lies and grows in one (ores of the game and of the mod, other stone, a geode's amethyst, banana plants, an
     * oak at its foot, cane, a great mushroom) under a village laid on flat ground: after the shaping only a player's planks are left.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600, batch = "settleLand")
    public static void testNothingOfAHillIsLeftHanging(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = land(level, 8);
        Block[] veins = {Blocks.COAL_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.REDSTONE_ORE, Blocks.EMERALD_ORE, VioletCaves.ORE.get(), VioletCaves.DEEP_ORE.get(), Blocks.ANDESITE, Blocks.TUFF,
                Blocks.DRIPSTONE_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.CALCITE, Blocks.MOSS_BLOCK, Blocks.RAW_IRON_BLOCK, Blocks.MOSSY_COBBLESTONE};
        // by the east road, where no house is: veins all through it, every other layer of them
        BlockPos mid = ground.offset(0, 0, 30);
        int r = 5; // (as far as the road is shaped in full)
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int h = (int) Math.round(9.0D * (1.0D - Math.hypot(x, z) / (r + 1)));
                for (int y = 1; y <= h; y++) {
                    int k = Math.floorMod(x / 2 * 3 + z / 2 * 5 + y / 2 * 7, veins.length * 2);
                    set(level, mid.offset(x, y, z), y == h ? Blocks.GRASS_BLOCK : k < veins.length ? veins[k] : Blocks.STONE);
                }
            }
        }
        BlockPos peak = mid.above(9);
        helper.assertTrue(level.getBlockState(peak).is(Blocks.GRASS_BLOCK), "The hill's top");
        banana(level, peak.above(), 5);
        BlockPos slope = new BlockPos(mid.getX() + 4, Village.groundY(level, mid.getX() + 4, mid.getZ()), mid.getZ());
        helper.assertTrue(slope.getY() > ground.getY() + 2, "On the slope");
        banana(level, slope.above(), 4);
        set(level, mid.atY(Village.groundY(level, mid.getX() - 3, mid.getZ()) + 1).west(3), Blocks.BROWN_MUSHROOM_BLOCK);
        int cane = Village.groundY(level, mid.getX(), mid.getZ() + 2);
        for (int y = 1; y <= 3; y++) {
            set(level, mid.atY(cane + y).south(2), Blocks.SUGAR_CANE);
        }
        // a pond in the hillside, and another on a hill of its own
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(1, 2, -3), mid.offset(3, 2, -2))) {
            set(level, p, Blocks.WATER);
        }
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-4, 1, 12), mid.offset(4, 6, 18))) {
            boolean bank = p.getY() < mid.getY() + 5 || Math.abs(p.getX() - mid.getX()) == 4 || p.getZ() == mid.getZ() + 12 || p.getZ() == mid.getZ() + 18;
            set(level, p, bank ? Blocks.DIRT : Blocks.WATER);
        }
        // somebody's planks on the hill
        BlockPos planks = new BlockPos(mid.getX() - 3, Village.groundY(level, mid.getX() - 3, mid.getZ() - 2) + 1, mid.getZ() - 2);
        set(level, planks, Blocks.OAK_PLANKS);
        set(level, planks.above(), Blocks.OAK_PLANKS);
        Village v = new Village(7L, "Test", ground.above(), 4242L, Style.OAK, false);
        CompoundTag tag = v.save();
        int[] grade = new int[Village.GN * Village.GN];
        java.util.Arrays.fill(grade, ground.getY() * 8);
        tag.putIntArray("grade", grade);
        tag.putBoolean("graded", false);
        tag.putBoolean("cleared", false);
        tag.putBoolean("ready", false);
        v = Village.load(tag);
        for (int i = 0; i < 4000 && !v.graded; i++) {
            v.work(level, 4000);
        }
        helper.assertTrue(v.graded, "The land is shaped");
        StringBuilder left = new StringBuilder();
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-16, 1, -16), mid.offset(16, 30, 20))) {
            var st = level.getBlockState(p);
            if (!st.isAir() && !st.is(Blocks.OAK_PLANKS) && left.length() < 300) {
                left.append(st.getBlock()).append(" at ").append(p.subtract(mid).toShortString()).append("; ");
            }
        }
        helper.assertTrue(left.isEmpty(), "Left over the village: " + left);
        helper.assertTrue(level.getBlockState(planks).is(Blocks.OAK_PLANKS) && level.getBlockState(planks.above()).is(Blocks.OAK_PLANKS), "Somebody's planks stay");
        helper.assertTrue(level.getBlockState(mid).is(Blocks.GRASS_BLOCK), "Grass on it: " + level.getBlockState(mid));
        helper.succeed();
    }

    /** Over a village from before: ores and a banana plant left in the air go; whatever stands, or may be somebody's, stays; and it is done once. */
    @GameTest(template = "empty3x3", timeoutTicks = 600, batch = "settleLand")
    public static void testSweepOverAnOldVillage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = land(level, 8);
        CompoundTag tag = new Village(8L, "Test", ground.above(), 4242L, Style.OAK, false).save();
        int[] grade = new int[Village.GN * Village.GN];
        java.util.Arrays.fill(grade, ground.getY() * 8);
        tag.putIntArray("grade", grade);
        Village v = Village.load(tag);
        helper.assertTrue(v.swept < Village.SWEEP, "A village from before is to be looked over");
        BlockPos ores = ground.offset(30, 15, 20);
        for (BlockPos p : BlockPos.betweenClosed(ores, ores.offset(2, 1, 2))) {
            set(level, p, p.getX() == ores.getX() ? VioletCaves.ORE.get() : Blocks.COAL_ORE);
        }
        // a banana plant with no foot, a road stone laid on it, and one that grows where it should
        BlockPos hung = ground.offset(2, 8, 40);
        banana(level, hung, 4);
        set(level, hung.above(4).north(), Blocks.COBBLESTONE);
        BlockPos grows = ground.offset(20, 1, 40);
        banana(level, grows, 4);
        // a pond whose hill was cut from round it, by the north road, bridged by it; and a pool somebody walled in
        for (BlockPos p : BlockPos.betweenClosed(ground.offset(-2, 1, -52), ground.offset(3, 7, -46))) {
            set(level, p, p.getY() < ground.getY() + 6 ? Blocks.DIRT : Blocks.WATER);
        }
        for (BlockPos p : BlockPos.betweenClosed(ground.offset(-2, 7, -50), ground.offset(2, 7, -49))) {
            set(level, p, Style.OAK.floor);
        }
        BlockPos pool = ground.offset(20, 1, 55);
        for (BlockPos p : BlockPos.betweenClosed(pool, pool.offset(5, 3, 5))) {
            boolean inner = p.getX() > pool.getX() && p.getX() < pool.getX() + 5 && p.getZ() > pool.getZ() && p.getZ() < pool.getZ() + 5;
            set(level, p, inner ? Blocks.WATER : Blocks.GLASS);
        }
        // what people build: a sky platform, ore set in it, a lone ore on a post, an island of earth with its tree, plain stone
        BlockPos platform = ground.offset(-30, 20, 30);
        for (int x = 0; x < 4; x++) {
            set(level, platform.offset(x, 0, 0), x == 2 ? Blocks.DIAMOND_ORE : Blocks.OAK_PLANKS);
        }
        BlockPos post = ground.offset(-40, 1, 30);
        set(level, post, Blocks.OAK_FENCE);
        set(level, post.above(), Blocks.GOLD_ORE);
        BlockPos isle = ground.offset(40, 20, -40);
        set(level, isle, Blocks.DIRT);
        banana(level, isle.above(), 3);
        BlockPos stone = ground.offset(1, 20, -40);
        set(level, stone, Blocks.STONE);
        int steps = 0;
        while (v.swept < Village.SWEEP && steps++ < 5000) {
            v.sweep(level, 40);
        }
        helper.assertTrue(v.swept == Village.SWEEP && steps < 1300, "Looked over in " + steps + " ticks");
        for (BlockPos p : BlockPos.betweenClosed(ores, ores.offset(2, 1, 2))) {
            helper.assertTrue(level.getBlockState(p).isAir(), "The hanging ores gone");
        }
        for (BlockPos p : BlockPos.betweenClosed(ground.offset(-3, 1, -53), ground.offset(4, 9, -45))) {
            helper.assertTrue(level.getBlockState(p).isAir(), "The pond in the air gone, its earth and the bridge over it: " + level.getBlockState(p) + " at " + p.subtract(ground));
        }
        helper.assertTrue(level.getBlockState(pool.offset(2, 2, 2)).is(Blocks.WATER) && level.getBlockState(pool.offset(1, 3, 1)).is(Blocks.WATER), "A pool stays");
        for (BlockPos p : BlockPos.betweenClosed(hung.offset(-1, 0, -1), hung.offset(1, 5, 1))) {
            helper.assertTrue(level.getBlockState(p).isAir(), "The hanging plant gone, with the stone on it: " + level.getBlockState(p));
        }
        helper.assertTrue(level.getBlockState(grows).is(Flora.BANANA_STEM.get()) && level.getBlockState(grows.above(4)).is(Flora.BANANA_CROWN.get()), "The one that grows stays");
        helper.assertTrue(level.getBlockState(platform.east(2)).is(Blocks.DIAMOND_ORE) && level.getBlockState(platform).is(Blocks.OAK_PLANKS), "A platform with ore in it stays");
        helper.assertTrue(level.getBlockState(post.above()).is(Blocks.GOLD_ORE), "An ore on a post stays");
        helper.assertTrue(level.getBlockState(isle).is(Blocks.DIRT) && level.getBlockState(isle.above()).is(Flora.BANANA_STEM.get()), "A little island stays");
        helper.assertTrue(level.getBlockState(stone).is(Blocks.STONE), "A lone stone stays");
        helper.assertTrue(Village.load(v.save()).swept == Village.SWEEP, "Remembered");
        helper.succeed();
    }
}
