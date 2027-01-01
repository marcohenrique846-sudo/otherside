package com.marco.otherside.gametest;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import com.marco.otherside.flora.BananaPlant;
import com.marco.otherside.flora.Flora;
import com.marco.otherside.world.AttributeLimits;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.104.0 with the jungle's fruit, the Dune Guardian's sounds and the limits of attributes. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class GroveGameTests {

    private static final BlockPos MID = new BlockPos(8, 2, 8);

    private GroveGameTests() {
    }

    /** Every jungle has both fruits, and nothing that is not a jungle has either. */
    @GameTest(template = "flat17")
    public static void testFruitOnlyInJungles(GameTestHelper helper) {
        int jungles = 0;
        for (var biome : helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).holders().toList()) {
            long bananas = 0;
            long pines = 0;
            for (var feature : biome.value().getGenerationSettings().features().stream().flatMap(HolderSet::stream).toList()) {
                var of = feature.value().feature().unwrapKey().map(k -> k.location().getPath()).orElse("");
                bananas += of.equals("banana_grove") ? 1 : 0;
                pines += of.equals("pineapple_patch") ? 1 : 0;
            }
            boolean jungle = biome.is(BiomeTags.IS_JUNGLE);
            jungles += jungle ? 1 : 0;
            long want = jungle ? 1 : 0;
            helper.assertTrue(bananas == want && pines == want, biome.key().location() + ": " + bananas + " groves, " + pines + " patches");
        }
        helper.assertTrue(jungles >= 3, "The jungles: " + jungles);
        helper.succeed();
    }

    private static boolean isBanana(BlockState state) {
        return state.is(Flora.BANANA_STEM.get()) || state.is(Flora.BANANA_CROWN.get()) || state.is(Flora.BANANA_BUNCH.get());
    }

    private static int parts(GameTestHelper helper) {
        int parts = 0;
        for (BlockPos p : BlockPos.betweenClosed(MID.offset(-3, 0, -3), MID.offset(3, 9, 3))) {
            parts += isBanana(helper.getBlockState(p)) ? 1 : 0;
        }
        return parts;
    }

    /** Young, younger, grown; each part of the stem knows where it is; cut at the foot, nothing of it stays up. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testBananaPlantFallsWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(MID);
        helper.setBlock(MID.below(), Blocks.DIRT);
        helper.setBlock(MID, Flora.BANANA_SAPLING.get());
        RandomSource random = RandomSource.create(3L);
        for (int n = 1; n <= BananaPlant.Sapling.GROWN; n++) {
            Flora.BANANA_SAPLING.get().performBonemeal(level, random, at, level.getBlockState(at));
            helper.assertTrue(level.getBlockState(at).getValue(BananaPlant.Sapling.STAGE) == n, "Young: " + n);
        }
        Flora.BANANA_SAPLING.get().performBonemeal(level, random, at, level.getBlockState(at));
        int high = 0;
        while (level.getBlockState(at.above(high)).is(Flora.BANANA_STEM.get())) {
            high++;
        }
        helper.assertTrue(high >= 3, "Grown: " + high);
        helper.assertTrue(part(level, at) == BananaPlant.Part.FOOT && part(level, at.above(high - 1)) == BananaPlant.Part.TOP && part(level, at.above(high - 2)) == BananaPlant.Part.UPPER,
                "Foot, upper and top");
        helper.assertTrue(parts(helper) == high + 2, "With its crown and a bunch: " + parts(helper));
        level.destroyBlock(at, true);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(parts(helper) == 0, "Nothing hangs in the air: " + parts(helper));
            helper.succeed();
        });
    }

    private static BananaPlant.Part part(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getValue(BananaPlant.Stem.PART);
    }

    /** A stem of an older world (nothing written of its part) finds it; one whose foot went without a word falls all the same. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testBananaPlantNeverHangs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(MID);
        helper.setBlock(MID.below(), Blocks.DIRT);
        int silent = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int y = 0; y < 4; y++) {
            level.setBlock(at.above(y), Flora.BANANA_STEM.get().defaultBlockState(), silent);
        }
        level.setBlock(at.above(4), Flora.BANANA_CROWN.get().defaultBlockState(), silent);
        level.setBlock(at.above(3).north(), Flora.BANANA_BUNCH.get().defaultBlockState().setValue(BananaPlant.Bunch.STEM, Direction.SOUTH).setValue(BananaPlant.Bunch.AGE, BananaPlant.Bunch.RIPE), silent);
        for (int y = 0; y < 4; y++) {
            level.getBlockState(at.above(y)).randomTick(level, at.above(y), level.random);
        }
        helper.assertTrue(part(level, at) == BananaPlant.Part.FOOT && part(level, at.above()) == BananaPlant.Part.MID && part(level, at.above(3)) == BananaPlant.Part.TOP, "Each finds its part");
        // what a builder does: the stem under the crown is a stone now, and nobody was told
        level.setBlock(at.above(3), Blocks.STONE.defaultBlockState(), silent);
        helper.assertTrue(Flora.BANANA_BUNCH.get().defaultBlockState().setValue(BananaPlant.Bunch.AGE, 3).isRandomlyTicking(), "A ripe bunch has its turn too");
        level.getBlockState(at.above(4)).randomTick(level, at.above(4), level.random);
        level.getBlockState(at.above(3).north()).randomTick(level, at.above(3).north(), level.random);
        helper.assertTrue(level.isEmptyBlock(at.above(4)) && level.isEmptyBlock(at.above(3).north()), "Crown and bunch fell");
        level.setBlock(at, Blocks.AIR.defaultBlockState(), silent);
        level.getBlockState(at.above()).randomTick(level, at.above(), level.random);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(parts(helper) == 0, "And the stem: " + parts(helper));
            helper.succeed();
        });
    }

    private static void base(LivingEntity of, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        of.getAttribute(attribute).setBaseValue(value);
    }

    /** Five thousand points of life hold, are saved and read, ten thousand of damage are dealt, and the command gives more. */
    @GameTest(template = "flat17")
    public static void testLimitsAreOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(5, 2, 8));
        base(golem, Attributes.MAX_HEALTH, 5000.0D);
        golem.setHealth(5000.0F);
        helper.assertTrue(golem.getMaxHealth() == 5000.0F && golem.getHealth() == 5000.0F, "Five thousand: " + golem.getHealth() + " of " + golem.getMaxHealth());
        var copy = EntityType.IRON_GOLEM.create(level);
        copy.load(golem.saveWithoutId(new CompoundTag()));
        helper.assertTrue(copy.getMaxHealth() == 5000.0F && copy.getHealth() == 5000.0F, "Saved and read: " + copy.getHealth());

        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 2, 8));
        base(zombie, Attributes.ATTACK_DAMAGE, 10000.0D);
        helper.assertTrue(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE) == 10000.0D, "Ten thousand of damage");
        helper.getLevel().getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(level),
                "attribute " + golem.getUUID() + " minecraft:generic.max_health base set 250000");
        helper.assertTrue(golem.getMaxHealth() == 250000.0F, "By the command: " + golem.getMaxHealth());
        golem.setHealth(250000.0F);
        golem.invulnerableTime = 0;
        zombie.doHurtTarget(golem);
        float lost = 250000.0F - golem.getHealth();
        // (the difficulty does not change what a mob does to a mob)
        helper.assertTrue(Math.abs(lost - 10000.0F) < 1.0F, "All of it is felt: " + lost);

        base(golem, Attributes.MAX_HEALTH, 0.0D);
        helper.assertTrue(golem.getMaxHealth() == 1.0F, "The lowest value stays: " + golem.getMaxHealth());
        base(zombie, Attributes.SCALE, 500.0D);
        helper.assertTrue(zombie.getAttributeValue(Attributes.SCALE) == 16.0D, "And so does the size");
        for (var attribute : BuiltInRegistries.ATTRIBUTE) {
            helper.assertTrue(!(attribute instanceof RangedAttribute ranged) || ranged.getMinValue() <= attribute.getDefaultValue() && ranged.getMaxValue() >= attribute.getDefaultValue(),
                    "Its own value within its limits: " + attribute.getDescriptionId());
        }
        helper.assertTrue(((RangedAttribute) Attributes.KNOCKBACK_RESISTANCE.value()).getMaxValue() == 1.0D, "A fraction is a fraction");
        golem.discard();
        zombie.discard();
        helper.succeed();
    }

    /** Armour past 30 helps, ever less, and never makes anyone safe; up to 30 it is the game's own sum. */
    @GameTest(template = "flat17")
    public static void testArmourPastThirty(GameTestHelper helper) {
        var golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, MID);
        var blow = helper.getLevel().damageSources().generic();
        for (float damage : new float[]{10.0F, 200.0F, 1.0E6F}) {
            float game = damage * (1.0F - Math.max(6.0F, Math.min(20.0F, 30.0F - damage / 2.0F)) / 25.0F);
            float before = CombatRules.getDamageAfterAbsorb(golem, damage, blow, 30.0F, 0.0F);
            helper.assertTrue(Math.abs(before - game) < 0.001F * damage, "At thirty, as ever: " + before + " of " + damage);
            for (float armor : new float[]{31.0F, 60.0F, 120.0F, 1000.0F, 1.0E8F}) {
                float now = CombatRules.getDamageAfterAbsorb(golem, damage, blow, armor, 0.0F);
                helper.assertTrue(now < before && now > damage * 0.005F, armor + " of armour lets " + now + " of " + damage + " through, less than " + before);
                before = now;
            }
        }
        base(golem, Attributes.ARMOR, 300.0D);
        helper.assertTrue(golem.getArmorValue() == 300, "Three hundred: " + golem.getArmorValue());
        helper.assertTrue(AttributeLimits.brief(4312.0F).equals("4312") && AttributeLimits.brief(2.5E6F).equals("2.5M"), "Short numbers");
        golem.discard();
        helper.succeed();
    }

    private static JsonObject read(String file) throws java.io.IOException {
        try (var in = GroveGameTests.class.getResourceAsStream("/assets/otherside/" + file)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** All her sounds are there, each of more than one recording of the game's or at least one, and what is named on the screen is named in both languages. */
    @GameTest(template = "flat17")
    public static void testDuneGuardianSounds(GameTestHelper helper) throws java.io.IOException {
        JsonObject sounds = read("sounds.json");
        JsonObject[] texts = {read("lang/pt_br.json"), read("lang/en_us.json")};
        int found = 0;
        for (var key : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!key.getNamespace().equals(OtherSide.MODID) || !key.getPath().startsWith("dune.")) {
                continue;
            }
            found++;
            helper.assertTrue(sounds.has(key.getPath()), "No sound for " + key);
            var event = sounds.getAsJsonObject(key.getPath());
            for (var entry : event.getAsJsonArray("sounds")) {
                var one = entry.getAsJsonObject();
                helper.assertTrue(one.get("name").getAsString().startsWith("minecraft:") && one.get("volume").getAsFloat() > 0.0F, key + ": " + one);
            }
            if (event.has("subtitle")) {
                for (JsonObject text : texts) {
                    helper.assertTrue(text.has(event.get("subtitle").getAsString()), "No text: " + event.get("subtitle"));
                }
            }
        }
        for (String name : sounds.keySet()) {
            helper.assertTrue(!name.startsWith("dune.") || BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name)), "Nobody plays " + name);
        }
        helper.assertTrue(found >= 40, "Her sounds: " + found);
        helper.succeed();
    }
}
