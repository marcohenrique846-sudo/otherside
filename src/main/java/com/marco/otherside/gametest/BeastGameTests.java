package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.Beast;
import com.marco.otherside.beast.FleshBruteEntity;
import com.marco.otherside.beast.HollowDeerEntity;
import com.marco.otherside.beast.HollowEntity;
import com.marco.otherside.beast.HollowStalkerEntity;
import com.marco.otherside.entity.FleshRatEntity;
import com.marco.otherside.flora.BananaPlant;
import com.marco.otherside.flora.Flora;
import com.marco.otherside.flora.PineappleBlock;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** 1.101.0: the Flesh Brute, the two of the spirit's night, and the plants. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class BeastGameTests {

    private static final BlockPos MID = new BlockPos(8, 2, 8);

    private static <T extends Mob> T put(GameTestHelper helper, EntityType<T> type, double x, double z) {
        T mob = type.create(helper.getLevel());
        mob.moveTo(helper.absoluteVec(new Vec3(x, 2.0D, z)));
        mob.setPersistenceRequired();
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    /** One that stands still and can take a great deal. */
    private static LivingEntity target(GameTestHelper helper, double x, double z) {
        Mob cow = put(helper, EntityType.COW, x, z);
        cow.setNoAi(true);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0D);
        cow.setHealth(500.0F);
        return cow;
    }

    /** Nine meals: still a rat, and it remembers them; the tenth: the brute, which nothing hurts until it is out. */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testRatEvolvesAfterTenMeals(GameTestHelper helper) {
        FleshRatEntity rat = put(helper, OtherSide.FLESH_RAT.get(), 8.5D, 8.5D);
        rat.setNoAi(true);
        for (int i = 0; i < 8; i++) {
            rat.eat();
        }
        // the ninth by the common way: something it killed
        Mob pig = put(helper, EntityType.PIG, 10.5D, 8.5D);
        pig.hurt(helper.getLevel().damageSources().mobAttack(rat), 1000.0F);
        helper.assertTrue(rat.meals() == 9 && rat.isAlive(), "Nine meals and still a rat: " + rat.meals());
        CompoundTag tag = rat.saveWithoutId(new CompoundTag());
        FleshRatEntity again = OtherSide.FLESH_RAT.get().create(helper.getLevel());
        again.load(tag);
        helper.assertTrue(again.meals() == 9, "The meals are saved");
        rat.eat();
        helper.assertTrue(rat.isRemoved(), "The rat is gone");
        FleshBruteEntity brute = helper.getEntities(OtherSide.FLESH_BRUTE.get()).getFirst();
        helper.assertTrue(brute.getMaxHealth() >= rat.getMaxHealth() * 4.0F && brute.getAttributeValue(Attributes.ATTACK_DAMAGE) >= rat.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2.0D, "Far stronger than the rat");
        helper.assertTrue(brute.beingBorn() && !brute.hurt(helper.getLevel().damageSources().generic(), 5.0F), "Nothing hurts it as it comes out");
        helper.runAfterDelay(FleshBruteEntity.BIRTH + 5, () -> {
            helper.assertFalse(brute.beingBorn(), "It is out");
            helper.assertTrue(brute.hurt(helper.getLevel().damageSources().generic(), 5.0F), "And now it can be hurt");
            helper.succeed();
        });
    }

    /** It claws what is near, eats it and mends; its own kind it leaves alone. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testBruteHunts(GameTestHelper helper) {
        FleshBruteEntity brute = put(helper, OtherSide.FLESH_BRUTE.get(), 5.5D, 8.5D);
        brute.setHealth(100.0F);
        FleshRatEntity rat = put(helper, OtherSide.FLESH_RAT.get(), 4.5D, 4.5D);
        rat.setNoAi(true);
        Mob pig = put(helper, EntityType.PIG, 9.5D, 8.5D);
        pig.setNoAi(true);
        helper.succeedWhen(() -> {
            helper.assertTrue(!pig.isAlive(), "The pig is eaten");
            helper.assertTrue(brute.getHealth() > 110.0F, "It mended: " + brute.getHealth());
            helper.assertTrue(rat.getHealth() == rat.getMaxHealth(), "The rat is left alone");
        });
    }

    /** The pounce covers the way to one out of reach and lands on it. */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testBrutePounce(GameTestHelper helper) {
        FleshBruteEntity brute = put(helper, OtherSide.FLESH_BRUTE.get(), 3.5D, 8.5D);
        LivingEntity prey = target(helper, 12.5D, 8.5D);
        helper.runAfterDelay(3, () -> {
            brute.setTarget(prey);
            brute.begin(FleshBruteEntity.POUNCE);
        });
        helper.runAfterDelay(36, () -> {
            helper.assertTrue(brute.distanceTo(prey) < 4.5F, "It came down by its prey: " + brute.distanceTo(prey));
            helper.assertTrue(prey.getHealth() < 500.0F, "And hurt it");
            helper.succeed();
        });
    }

    /** They come at night, in the Spirit Dimension alone. */
    @GameTest(template = "flat17")
    public static void testHollowsHour(GameTestHelper helper) {
        helper.assertTrue(HollowEntity.theirHour(SpiritDimension.SPIRIT, true), "At night, there");
        helper.assertFalse(HollowEntity.theirHour(SpiritDimension.SPIRIT, false), "Not by day");
        helper.assertFalse(HollowEntity.theirHour(Level.OVERWORLD, true), "Nor in another world");
        var list = net.minecraft.util.random.WeightedRandomList.<net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData>create();
        var event = new LevelEvent.PotentialSpawns(helper.getLevel(), MobCategory.MONSTER, helper.absolutePos(MID), list);
        NeoForge.EVENT_BUS.post(event);
        helper.assertTrue(event.getSpawnerDataList().isEmpty(), "Nothing of theirs among the monsters of the common world");
        helper.assertTrue(HollowEntity.spawns().size() == 2 && HollowEntity.spawns().get(0) == HollowEntity.spawns().get(0) && HollowEntity.spawns().get(1) == HollowEntity.spawns().get(1),
                "The very same entries each time, or the game refuses them all");
        for (var type : List.of(OtherSide.HOLLOW_STALKER.get(), OtherSide.HOLLOW_DEER.get())) {
            helper.assertFalse(HollowEntity.checkHollowSpawnRules(type, helper.getLevel(), MobSpawnType.NATURAL, helper.absolutePos(MID), RandomSource.create(1L)), "No spawning here");
        }
        HollowStalkerEntity stalker = OtherSide.HOLLOW_STALKER.get().create(helper.getLevel());
        HollowDeerEntity deer = OtherSide.HOLLOW_DEER.get().create(helper.getLevel());
        FleshBruteEntity brute = OtherSide.FLESH_BRUTE.get().create(helper.getLevel());
        helper.assertTrue(strength(brute) > strength(stalker) * 3.0D && strength(stalker) > strength(deer), "The brute above both, the deer slightly under the stalker");
        helper.assertTrue(strength(deer) > strength(stalker) * 0.55D && strength(deer) > 20.0D * 3.0D * 4.0D, "Yet not weak");
        helper.succeed();
    }

    private static double strength(Mob mob) {
        return mob.getAttributeValue(Attributes.MAX_HEALTH) * mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** One the night brought does not outlast it; one somebody put there does. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testHollowsGoWithTheNight(GameTestHelper helper) {
        HollowEntity[] two = new HollowEntity[2];
        for (int i = 0; i < 2; i++) {
            two[i] = OtherSide.HOLLOW_DEER.get().create(helper.getLevel());
            two[i].moveTo(helper.absoluteVec(new Vec3(5.5D + i * 5.0D, 2.0D, 8.5D)));
            two[i].finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(two[i].blockPosition()), i == 0 ? MobSpawnType.NATURAL : MobSpawnType.SPAWN_EGG, null);
            helper.getLevel().addFreshEntity(two[i]);
        }
        helper.assertTrue(helper.getLevel().isDay(), "The tests run by day");
        helper.assertTrue(two[0].fades() && !two[1].fades(), "Only the night's fades");
        // (kept from the game's own clearing of monsters far from any player, which is not what is asked here)
        two[1].setPersistenceRequired();
        helper.runAfterDelay(330, () -> {
            helper.assertTrue(two[0].isRemoved(), "The night's is gone");
            helper.assertTrue(two[1].isAlive(), "The other stays");
            helper.succeed();
        });
    }

    /** The stalker's claws and the deer's antlers reach what stands before them. */
    @GameTest(template = "flat17", timeoutTicks = 160)
    public static void testHollowsStrike(GameTestHelper helper) {
        HollowStalkerEntity stalker = put(helper, OtherSide.HOLLOW_STALKER.get(), 3.5D, 3.5D);
        LivingEntity first = target(helper, 6.5D, 3.5D);
        HollowDeerEntity deer = put(helper, OtherSide.HOLLOW_DEER.get(), 3.5D, 13.5D);
        LivingEntity second = target(helper, 6.5D, 13.5D);
        helper.runAfterDelay(2, () -> {
            stalker.setTarget(first);
            deer.setTarget(second);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(first.getHealth() < 495.0F, "The stalker struck");
            helper.assertTrue(second.getHealth() < 495.0F, "The deer struck");
            helper.assertTrue(stalker.getHealth() == stalker.getMaxHealth() && deer.getHealth() == deer.getMaxHealth(), "Not each other");
        });
    }

    /** The charge: a scrape, then a straight run through what was there; no more running after. */
    @GameTest(template = "flat17", timeoutTicks = 140)
    public static void testDeerCharge(GameTestHelper helper) {
        HollowDeerEntity deer = put(helper, OtherSide.HOLLOW_DEER.get(), 2.5D, 8.5D);
        LivingEntity prey = target(helper, 12.5D, 8.5D);
        helper.runAfterDelay(3, () -> {
            deer.setTarget(prey);
            deer.begin(HollowDeerEntity.CHARGE);
        });
        helper.runAfterDelay(HollowDeerEntity.SCRAPE - 2, () -> helper.assertTrue(!deer.galloping() && prey.getHealth() == 500.0F && deer.distanceTo(prey) > 8.0F, "First it scrapes the ground"));
        helper.runAfterDelay(56, () -> {
            helper.assertTrue(prey.getHealth() <= 500.0F - 9.0F, "It ran into it: " + prey.getHealth());
            helper.assertFalse(deer.galloping(), "And stopped");
            helper.succeed();
        });
    }

    /** The moves' moments are within the moves. */
    @GameTest(template = "flat17")
    public static void testBeastMoves(GameTestHelper helper) {
        for (Beast.Move move : List.of(FleshBruteEntity.CLAWS, FleshBruteEntity.POUNCE, HollowStalkerEntity.CLAWS, HollowStalkerEntity.SCREAM, HollowDeerEntity.GORE, HollowDeerEntity.STAMP, HollowDeerEntity.CHARGE)) {
            for (int at : move.at()) {
                helper.assertTrue(at > 0 && at < move.total(), "Within the move: " + move);
            }
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------------------ the plants

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2.0D), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    /** Low grass: on earth, replaced by what is built, made short grass by bone meal. */
    @GameTest(template = "flat17")
    public static void testLowGrass(GameTestHelper helper) {
        helper.setBlock(MID.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(MID, Flora.LOW_GRASS.get());
        var state = helper.getBlockState(MID);
        BlockPos at = helper.absolutePos(MID);
        helper.assertTrue(state.canSurvive(helper.getLevel(), at) && state.canBeReplaced(), "It stands and gives way");
        helper.assertTrue(state.getShape(helper.getLevel(), at).max(Direction.Axis.Y) < 0.5D, "It is low");
        ((BonemealableBlock) state.getBlock()).performBonemeal(helper.getLevel(), RandomSource.create(1L), at, state);
        helper.assertBlockPresent(Blocks.SHORT_GRASS, MID);
        helper.succeed();
    }

    /** From the sapling to the bananas: it grows, bears, ripens, is picked, bears again, and falls whole when cut. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testBananaPlant(GameTestHelper helper) {
        helper.setBlock(MID.below(), Blocks.DIRT);
        helper.setBlock(MID, Flora.BANANA_SAPLING.get());
        BlockPos at = helper.absolutePos(MID);
        helper.assertTrue(helper.getBlockState(MID).canSurvive(helper.getLevel(), at), "The sapling stands on earth");
        helper.assertTrue(BananaPlant.grow(helper.getLevel(), at, RandomSource.create(7L), false), "It grows");
        int high = 0;
        while (helper.getBlockState(MID.above(high)).is(Flora.BANANA_STEM.get())) {
            high++;
        }
        helper.assertTrue(high >= 3 && helper.getBlockState(MID.above(high)).is(Flora.BANANA_CROWN.get()), "A stem and its crown: " + high);
        BlockPos bunch = null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (helper.getBlockState(MID.above(high - 1).relative(side)).is(Flora.BANANA_BUNCH.get())) {
                bunch = MID.above(high - 1).relative(side);
            }
        }
        helper.assertTrue(bunch != null, "It bears");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos there = helper.absolutePos(bunch);
        var hit = new BlockHitResult(Vec3.atCenterOf(there), Direction.UP, there, false);
        helper.getBlockState(bunch).useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(dropped(helper, Flora.BANANA.get()) == 0, "Nothing yet from a flower");
        for (int i = 0; i < 3; i++) {
            var state = helper.getBlockState(bunch);
            ((BonemealableBlock) state.getBlock()).performBonemeal(helper.getLevel(), RandomSource.create(1L), there, state);
        }
        helper.getBlockState(bunch).useWithoutItem(helper.getLevel(), player, hit);
        int picked = dropped(helper, Flora.BANANA.get());
        helper.assertTrue(picked >= 3 && picked <= 5, "Three to five bananas: " + picked);
        helper.assertTrue(helper.getBlockState(bunch).getValue(BananaPlant.Bunch.AGE) == 0, "And it flowers again");
        helper.assertTrue(new ItemStack(Flora.BANANA.get()).getFoodProperties(player) != null, "They are eaten");
        int top = high;
        BlockPos side = bunch;
        helper.getLevel().destroyBlock(at, true);
        helper.runAfterDelay(20, () -> {
            helper.assertBlockPresent(Blocks.AIR, MID.above(top));
            helper.assertBlockPresent(Blocks.AIR, MID.above(top - 1));
            helper.assertBlockPresent(Blocks.AIR, side);
            helper.assertTrue(dropped(helper, Flora.BANANA_SAPLING_ITEM.get()) >= 1, "A shoot from its crown");
            helper.succeed();
        });
    }

    /** Eaten in the hand, planted on earth; ripe, picked by hand, and it bears again. */
    @GameTest(template = "flat17")
    public static void testPineapple(GameTestHelper helper) {
        helper.setBlock(MID.below(), Blocks.FARMLAND);
        helper.setBlock(MID, Blocks.AIR);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Flora.PINEAPPLE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(stack.getFoodProperties(player) != null, "It is food");
        BlockPos ground = helper.absolutePos(MID.below());
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0.0D, 0.5D, 0.0D), Direction.UP, ground, false)));
        helper.assertBlockPresent(Flora.PINEAPPLE_PLANT.get(), MID);
        helper.assertTrue(stack.getCount() == 1, "One was planted");
        BlockPos at = helper.absolutePos(MID);
        for (int i = 0; i < PineappleBlock.RIPE; i++) {
            var state = helper.getBlockState(MID);
            ((BonemealableBlock) state.getBlock()).performBonemeal(helper.getLevel(), RandomSource.create(1L), at, state);
        }
        helper.assertTrue(helper.getBlockState(MID).getValue(PineappleBlock.AGE) == PineappleBlock.RIPE, "Ripe");
        helper.getBlockState(MID).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        helper.assertTrue(dropped(helper, Flora.PINEAPPLE.get()) >= 1, "Picked");
        helper.assertTrue(helper.getBlockState(MID).getValue(PineappleBlock.AGE) == 1, "And it bears again");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AIR));
        helper.succeed();
    }
}
