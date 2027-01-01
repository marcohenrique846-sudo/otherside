package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.rift.Rift;
import com.marco.otherside.rift.RiftLightBlock;
import com.marco.otherside.rift.RiftPairs;
import com.marco.otherside.rift.RiftShape;
import com.marco.otherside.rift.RiftTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.104.0: the Crimson Rift, its hole, its pair and the fall through it. They are made far off, high over the flat ground. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class RiftGameTests {

    private RiftGameTests() {
    }

    /** A rift at {@code at}, in a block of water (or stone), its chunks kept at work. */
    private static RiftShape make(ServerLevel level, BlockPos at, long seed, BlockState round) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                level.setChunkForced((at.getX() >> 4) + i, (at.getZ() >> 4) + j, true);
            }
        }
        int r = RiftShape.REACH + 1;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -RiftShape.DEPTH - RiftShape.BOWL - 4, -r), at.offset(r, -1, r))) {
            level.setBlock(p, round, 2 | 16);
        }
        RiftShape shape = new RiftShape(at, seed, RiftShape.Kind.VIOLET);
        shape.carve(level, RiftShape.box(at), (x, z) -> at.getY());
        return shape;
    }

    /** As deep and as wide as it is meant to be; the light at its bottom, nothing in the way of the fall, and its walls closed to water on all sides. */
    @GameTest(template = "flat17")
    public static void testRiftShape(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int n = 0; n < 5; n++) {
            BlockPos at = new BlockPos(6008 + n * 64, 120, 6008);
            RiftShape shape = make(level, at, 977L * n + 3L, Blocks.WATER.defaultBlockState());
            BlockPos heart = shape.heart();
            helper.assertTrue(heart.equals(at.below(RiftShape.DEPTH)) && level.getBlockState(heart).is(Rift.HEART.get()), "The heart lies at the bottom");
            helper.assertTrue(level.getBlockState(heart).getLightEmission(level, heart) == 15, "And shines");
            int wide = 0, deep = 0;
            for (int x = -RiftShape.REACH; x <= RiftShape.REACH; x++) {
                for (int z = -RiftShape.REACH; z <= RiftShape.REACH; z++) {
                    BlockState rim = level.getBlockState(at.offset(x, -1, z));
                    wide += rim.getFluidState().isEmpty() && rim.getCollisionShape(level, at.offset(x, -1, z)).isEmpty() ? 1 : 0; // (the water round it is not the hole)
                    deep += level.getBlockState(heart.offset(x, 0, z)).getBlock() instanceof RiftLightBlock ? 1 : 0;
                    for (int y = -RiftShape.DEPTH - RiftShape.BOWL; y < 0; y++) {
                        BlockPos p = at.offset(x, y, z);
                        BlockState s = level.getBlockState(p);
                        boolean light = s.getBlock() instanceof RiftLightBlock;
                        if (Math.hypot(x, z) <= RiftShape.CLEAR && y >= -RiftShape.DEPTH) {
                            helper.assertTrue(s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty(), "Nothing in the way at " + p.subtract(at) + ": " + s);
                        }
                        if (light || s.isAir()) {
                            for (Direction d : Direction.values()) {
                                helper.assertTrue(level.getFluidState(p.relative(d)).isEmpty(), "Water at the wall by " + p.subtract(at));
                            }
                        }
                    }
                }
            }
            double across = Math.sqrt(wide * 4.0D / Math.PI), light = Math.sqrt(deep * 4.0D / Math.PI);
            helper.assertTrue(across >= 9.0D && across <= 13.5D, "Across at the rim: " + across);
            helper.assertTrue(light >= 7.5D, "Across at the light: " + light);
            helper.assertFalse(level.getBlockState(heart).canBeReplaced(), "Nothing is put in its place");
            clean(level, at);
        }
        helper.succeed();
    }

    /** It is known to the game as a structure of the violet woods, in a set of its own. */
    @GameTest(template = "flat17")
    public static void testRiftIsAStructure(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "crimson_rift");
        var structure = access.registryOrThrow(Registries.STRUCTURE).get(id);
        helper.assertTrue(structure != null, "The structure is there");
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(ResourceKey.create(Registries.STRUCTURE_SET, id)), "And its set");
        helper.assertTrue(structure.biomes().stream().anyMatch(b -> b.is(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH_FOREST)), "In the violet woods");
        helper.assertTrue(structure.biomes().size() == 1, "And nowhere else");
        helper.succeed();
    }

    /** Things that fall in come out again by themselves, and lie beside it. */
    @GameTest(template = "flat17", timeoutTicks = 500)
    public static void testRiftGivesBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = new BlockPos(6008, 120, 7008);
        make(level, at, 77L, Blocks.STONE.defaultBlockState());
        ItemEntity[] item = {null};
        helper.runAfterDelay(30, () -> {
            item[0] = new ItemEntity(level, at.getX() + 1.5D, at.getY() - 2.0D, at.getZ() + 0.5D, new ItemStack(Items.DIAMOND));
            item[0].setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(item[0]);
        });
        helper.runAfterDelay(60, () -> helper.succeedWhen(() -> {
            helper.assertTrue(item[0].isAlive(), "It is not lost");
            double off = Math.hypot(item[0].getX() - at.getX() - 0.5D, item[0].getZ() - at.getZ() - 0.5D);
            helper.assertTrue(off > 7.0D && item[0].getY() > at.getY() - 1.5D, "Still in it: " + off + ", " + (item[0].getY() - at.getY()));
            item[0].discard();
            clean(level, at);
        }));
    }

    /** In, and out again: unharmed, held, into the other world and back beside the rift one went in by; the pair is kept. */
    @GameTest(template = "flat17", timeoutTicks = 900)
    public static void testRiftThereAndBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel other = level.getServer().getLevel(Level.NETHER); // (this server has no Eden: its roof stands for it)
        var before = RiftTravel.eden;
        RiftTravel.eden = server -> other;
        BlockPos at = new BlockPos(6008, 120, 8008);
        RiftShape shape = make(level, at, 5L, Blocks.STONE.defaultBlockState());
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-30, -1, -30), at.offset(30, -1, 30))) {
            if (level.isEmptyBlock(p) && Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) > RiftShape.REACH) {
                level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2 | 16);
            }
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(at.getX() + 2.5D, at.getY() - 6.0D, at.getZ() + 0.5D);
        float health = player.getHealth();
        BlockPos[] over = {null};
        net.minecraft.world.entity.animal.Wolf wolf = net.minecraft.world.entity.EntityType.WOLF.create(level);
        wolf.moveTo(at.getX() - 0.5D, at.getY() - 6.0D, at.getZ() + 0.5D, 0.0F, 0.0F);
        wolf.tame(player);
        wolf.setPersistenceRequired();
        level.addFreshEntity(wolf);
        helper.startSequence().thenExecuteAfter(10, () -> {
            helper.assertTrue(RiftTravel.travelling(player) || RiftTravel.begin(level, player, shape.heart()), "The light takes them");
            helper.assertTrue(RiftTravel.travelling(player), "They are on the way");
            player.hurt(level.damageSources().generic(), 5.0F);
            helper.assertTrue(player.getHealth() == health, "Unharmed meanwhile");
            helper.assertFalse(RiftTravel.begin(level, player, shape.heart()), "One fall at a time");
        }).thenWaitUntil(() -> helper.assertTrue(player.level() == other, "Not over there yet")).thenExecute(() -> {
            helper.assertTrue(RiftTravel.travelling(player), "Held till they have come down");
            var pairs = RiftPairs.get(level.getServer());
            var pair = pairs.all().stream().filter(p -> p.here().equals(shape.heart())).findFirst().orElse(null);
            helper.assertTrue(pair != null, "The pair is kept");
            over[0] = pair.there();
            helper.assertTrue(other.getBlockState(pair.there()).is(Rift.HEART.get()), "And there is a rift over there: " + other.getBlockState(pair.there()));
            double off = Math.hypot(player.getX() - pair.there().getX(), player.getZ() - pair.there().getZ());
            helper.assertTrue(off > 10.0D && off < 64.0D, "Not in it again, nor far from it: " + off);
            helper.assertTrue(shape.heart().equals(pairs.back(pair.there(), null).here()), "It leads back here");
            helper.assertTrue(pairs.there(level, shape.heart(), other).equals(pair.landing()) && pairs.all().stream().filter(p -> p.here().equals(shape.heart())).count() == 1, "The same one the next time");
        }).thenWaitUntil(() -> {
            // (a moment later: what comes along is seen once the land there is at work)
            var pets = other.getEntitiesOfClass(net.minecraft.world.entity.animal.Wolf.class, player.getBoundingBox().inflate(16.0D), w -> player.getUUID().equals(w.getOwnerUUID()));
            helper.assertTrue(pets.size() == 1, "Their wolf, that fell in with them, came along; " + pets.size() + " there, the one here: " + wolf.getRemovalReason() + " at " + wolf.position().subtract(Vec3.atLowerCornerOf(at)));
        }).thenWaitUntil(() -> helper.assertFalse(RiftTravel.travelling(player), "Not let go yet")).thenExecute(() -> {
            player.causeFallDamage(90.0F, 1.0F, level.damageSources().fall());
            helper.assertTrue(player.getHealth() == health, "The fall does them no harm");
            helper.assertTrue(RiftTravel.begin(other, player, over[0]), "And the light over there takes them too");
        }).thenWaitUntil(() -> helper.assertTrue(player.level() == level, "Not back yet")).thenWaitUntil(() -> helper.assertFalse(RiftTravel.travelling(player), "Not let go yet")).thenExecute(() -> {
            double off = Math.hypot(player.getX() - at.getX(), player.getZ() - at.getZ());
            helper.assertTrue(off > 10.0D && off < 45.0D, "Beside the rift they went in by: " + off);
            helper.assertTrue(player.getHealth() == health, "Whole");
            RiftTravel.eden = before;
            player.discard();
            clean(level, at);
        }).thenSucceed();
    }

    private static void clean(ServerLevel level, BlockPos at) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                level.setChunkForced((at.getX() >> 4) + i, (at.getZ() >> 4) + j, false);
            }
        }
    }
}
