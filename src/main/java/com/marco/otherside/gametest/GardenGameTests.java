package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.CrocodileEntity;
import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.GardenBlocks;
import com.marco.otherside.eden.OceanBlocks;
import com.marco.otherside.eden.garden.GardenVisit;
import com.marco.otherside.eden.garden.SecretGardenPiece;
import com.marco.otherside.eden.garden.SecretGardenPlan;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.107.0: the Eden's ocean and night, the Secret Garden over it, and crocodiles that dive. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class GardenGameTests {

    private GardenGameTests() {
    }

    /** From the islet in the sea up the vine, and on foot to every chest of the garden; its animals have room. */
    @GameTest(template = "empty3x3", timeoutTicks = 1600, batch = "secretGarden")
    public static void testSecretGarden(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        var random = new java.util.Random();
        Rotation turn = Rotation.values()[random.nextInt(4)];
        BlockPos at = new BlockPos((27000 + random.nextInt(4000)) * 16, SecretGardenPlan.BASE, (7000 + random.nextInt(4000)) * 16);
        var context = StructurePieceSerializationContext.fromLevel(nether);
        SecretGardenPiece piece = new SecretGardenPiece(context, new SecretGardenPiece(at, turn, random.nextLong()).createTag(context));
        BoundingBox box = piece.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                nether.getChunk(cx, cz);
                ChunkPos chunk = new ChunkPos(cx, cz);
                piece.postProcess(nether, nether.structureManager(), nether.getChunkSource().getGenerator(), nether.getRandom(),
                        new BoundingBox(chunk.getMinBlockX(), nether.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), nether.getMaxBuildHeight() - 1, chunk.getMaxBlockZ()), chunk, at);
            }
        }
        StringBuilder wrong = new StringBuilder();
        // (the foot of the vine hangs a block over the islet: one stands right under it)
        BlockPos foot = piece.world(new BlockPos(SecretGardenPlan.WELL_X, SecretGardenPlan.SEA + 4, SecretGardenPlan.WELL_Z));
        helper.assertTrue(nether.getBlockState(foot).is(BlockTags.CLIMBABLE) && nether.getBlockState(foot.below()).is(GardenBlocks.TURF.get()), "The vine comes down to the islet: " + nether.getBlockState(foot));
        Set<BlockPos> seen = climb(nether, box, foot);
        for (int[] to : new int[][]{{39, 33, 34}, {39, 45, 20}, {4, 61, -28}, {-54, 65, -18}, {5, 45, 5}}) {
            BlockPos p = piece.world(new BlockPos(to[0], to[1], to[2]));
            if (BlockPos.betweenClosedStream(p.offset(-2, -1, -2), p.offset(2, 1, 2)).noneMatch(seen::contains)) {
                wrong.append("cannot get to ").append(java.util.Arrays.toString(to)).append("; ");
            }
        }
        int chests = 0;
        int nests = 0;
        for (SecretGardenPlan.Mark mark : piece.plan().marks) {
            BlockPos p = piece.world(mark.at());
            switch (mark.what()) {
                case CHEST, KEEP -> {
                    chests++;
                    boolean near = Direction.Plane.HORIZONTAL.stream().anyMatch(d -> seen.contains(p.relative(d)) || seen.contains(p.relative(d).below()));
                    if (!(nether.getBlockEntity(p) instanceof ChestBlockEntity chest) || ChestBlock.isChestBlockedAt(nether, p) || !near) {
                        wrong.append("the chest at ").append(mark.at()).append(near ? " does not open; " : " cannot be walked to; ");
                    } else {
                        chest.unpackLootTable(null);
                        if (chest.isEmpty()) {
                            wrong.append("nothing in the chest at ").append(mark.at()).append("; ");
                        }
                    }
                }
                case BEES -> {
                    nests++;
                    if (!(nether.getBlockEntity(p) instanceof BeehiveBlockEntity hive) || hive.isEmpty()) {
                        wrong.append("no bees at ").append(mark.at()).append("; ");
                    }
                }
                default -> {
                    if (nether.getEntitiesOfClass(Mob.class, new AABB(p).inflate(1.0D), m -> mark.what() == SecretGardenPlan.What.RABBIT ? m instanceof Rabbit : m instanceof Allay).isEmpty()) {
                        wrong.append("no ").append(mark.what()).append(" at ").append(mark.at()).append("; ");
                    }
                    if (!nether.getBlockState(p).getCollisionShape(nether, p).isEmpty()) {
                        wrong.append("no room for the ").append(mark.what()).append(" at ").append(mark.at()).append("; ");
                    }
                }
            }
        }
        // what hangs hangs on something, and the leaves would not wither
        int vines = 0;
        int loose = 0;
        int withering = 0;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), SecretGardenPlan.BASE + 10, box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = nether.getBlockState(p);
            if (state.is(GardenBlocks.VINE.get()) || state.is(GardenBlocks.VINE_PLANT.get())) {
                vines++;
                loose += state.canSurvive(nether, p) ? 0 : 1;
            } else if (state.is(GardenBlocks.LEAVES.get())) {
                withering += state.getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) >= 7 && !state.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT) ? 1 : 0;
            }
        }
        OtherSide.LOGGER.info("[secret garden] at {} turned {}, {} cells to walk, {} chests, {} nests, {} vines, {} loose, {} withering; {}", at, turn, seen.size(), chests, nests, vines, loose, withering, wrong);
        nether.getEntitiesOfClass(Entity.class, AABB.of(box)).forEach(Entity::discard);
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.assertTrue(chests >= 5 && seen.size() > 6000, "Chests " + chests + ", places " + seen.size());
        helper.assertTrue(vines > 300 && loose == 0 && withering == 0, "Vines " + vines + ", loose " + loose + ", leaves withering " + withering);
        helper.succeed();
    }

    /** As {@link PyramidGameTests#walk}, and up and down what can be climbed. */
    private static Set<BlockPos> climb(ServerLevel level, BoundingBox box, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(from);
        seen.add(from);
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            boolean hangs = level.getBlockState(p).is(BlockTags.CLIMBABLE);
            for (int dy = 1; dy >= -1; dy -= 2) {
                BlockPos q = p.above(dy);
                if ((hangs || level.getBlockState(q).is(BlockTags.CLIMBABLE)) && PyramidGameTests.open(level, q) && PyramidGameTests.open(level, q.above()) && box.isInside(q) && seen.add(q)) {
                    next.add(q);
                }
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos q = p.relative(d).above(dy);
                    if (dy > 0 && !PyramidGameTests.open(level, p.above(2)) || dy < 0 && !PyramidGameTests.open(level, p.relative(d).above(1))) {
                        continue;
                    }
                    if (box.isInside(q) && !seen.contains(q) && PyramidGameTests.open(level, q) && PyramidGameTests.open(level, q.above()) && !PyramidGameTests.open(level, q.below())) {
                        seen.add(q);
                        next.add(q);
                    }
                }
            }
        }
        return seen;
    }

    /** The title is for the island, not for the sea under it; the structure stands in the ocean alone. */
    @GameTest(template = "empty3x3")
    public static void testGardenVisit(GameTestHelper helper) {
        SecretGardenPlan plan = new SecretGardenPlan(5L);
        int over = 0;
        int beside = 0;
        for (int x = SecretGardenPlan.X0; x <= SecretGardenPlan.X1; x++) {
            for (int z = SecretGardenPlan.Z0; z <= SecretGardenPlan.Z1; z++) {
                if (plan.top(x, z) > Integer.MIN_VALUE) {
                    over++;
                    beside += GardenVisit.over(new BlockPos(x, 0, z)) ? 0 : 1;
                }
            }
        }
        helper.assertTrue(over > 9000 && beside < over / 100, "All the island counts: " + over + " but " + beside);
        helper.assertTrue(!GardenVisit.over(new BlockPos(95, 0, 0)) && !GardenVisit.over(new BlockPos(0, 0, 75)), "And not the air beside it");
        var access = helper.getLevel().registryAccess();
        var structure = access.registryOrThrow(Registries.STRUCTURE).get(GardenVisit.STRUCTURE);
        helper.assertTrue(structure != null && structure.biomes().stream().allMatch(b -> b.is(CrimsonEden.OCEAN)) && structure.biomes().size() == 1, "In the rose ocean");
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "secret_garden")), "And it is placed");
        helper.succeed();
    }

    /** The ocean is deep, wide enough for the island, and has plants of its own that live under water. */
    @GameTest(template = "flat17")
    public static void testRoseOcean(GameTestHelper helper) {
        EdenLand land = new EdenLand(20270102L);
        int seas = 0;
        int deepest = EdenLand.SEA;
        int wide = 0;
        for (int i = 0; i < 2500; i++) {
            int x = (i % 50 - 25) * 90;
            int z = (i / 50 - 25) * 90;
            if (land.kindAt(x, z) != EdenLand.Kind.OCEAN) {
                continue;
            }
            seas++;
            deepest = Math.min(deepest, land.top(x, z));
            boolean all = true;
            for (int k = 0; k < 9 && all; k++) {
                all = land.top(x + (k % 3 - 1) * 72, z + (k / 3 - 1) * 72) < EdenLand.SEA;
            }
            wide += all ? 1 : 0;
        }
        helper.assertTrue(seas > 100 && seas < 1500 && deepest < EdenLand.SEA - 18 && wide > 40, "A sea: " + seas + " deep to " + deepest + ", wide " + wide);
        var ocean = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(CrimsonEden.OCEAN);
        helper.assertTrue(!ocean.getMobSettings().getMobs(MobCategory.WATER_AMBIENT).isEmpty() && ocean.getMobSettings().getMobs(MobCategory.MONSTER).isEmpty(), "Fish and no monsters");
        for (int y = 2; y <= 5; y++) {
            for (BlockPos p : BlockPos.betweenClosed(2, y, 2, 10, y, 10)) {
                boolean edge = p.getX() == 2 || p.getX() == 10 || p.getZ() == 2 || p.getZ() == 10;
                helper.setBlock(p.immutable(), edge ? Blocks.STONE : Blocks.WATER);
            }
        }
        int x = 3;
        for (var plant : List.of(OceanBlocks.SEAGRASS, OceanBlocks.FAN, OceanBlocks.ANEMONE, OceanBlocks.LUME, OceanBlocks.ROSE_CORAL, OceanBlocks.AMBER_CORAL)) {
            BlockPos p = helper.absolutePos(new BlockPos(x++, 2, 5));
            BlockState state = plant.get().defaultBlockState();
            helper.assertTrue(state.canSurvive(helper.getLevel(), p), "Grows under water: " + state);
            helper.getLevel().setBlock(p, state, 3);
            helper.assertTrue(helper.getLevel().getFluidState(p).isSource(), "And leaves the water where it is: " + state);
        }
        helper.succeed();
    }

    /** It goes down to the bottom of deep water, stays there without drowning, and comes up again. */
    @GameTest(template = "flat17", timeoutTicks = 900, batch = "crocodiles")
    public static void testCrocodileDives(GameTestHelper helper) {
        for (int y = 1; y <= 8; y++) {
            for (BlockPos p : BlockPos.betweenClosed(1, y, 1, 15, y, 15)) {
                boolean edge = y == 1 || p.getX() == 1 || p.getX() == 15 || p.getZ() == 1 || p.getZ() == 15;
                helper.setBlock(p.immutable(), edge ? Blocks.STONE : Blocks.WATER);
            }
        }
        CrocodileEntity croc = helper.spawn(OtherSide.CROCODILE.get(), new BlockPos(8, 7, 8));
        double floor = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        boolean[] was = new boolean[2];
        double[] deepest = {1.0E9D};
        helper.onEachTick(() -> {
            if (helper.getTick() == 60L) {
                croc.diveNow();
            }
            if (croc.isDiving()) {
                was[0] = true;
                deepest[0] = Math.min(deepest[0], croc.getY());
            } else if (was[0] && croc.getY() > floor + 5.0D) {
                was[1] = true;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(was[0], "It dives");
            // (how deep is up to it, but never near the top, where it floats some 6.3 over the floor)
            helper.assertTrue(deepest[0] < floor + 4.6D, "Down: " + (deepest[0] - floor));
            helper.assertTrue(was[1], "And comes up");
            helper.assertTrue(croc.getHealth() == croc.getMaxHealth(), "Unharmed");
        });
    }
}
