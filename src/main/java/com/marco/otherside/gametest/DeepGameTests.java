package com.marco.otherside.gametest;

import com.marco.otherside.eden.CrimsonEden;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.resources.ResourceKey;
import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.CrocodileEntity;
import com.marco.otherside.deeds.Deeds;
import com.marco.otherside.eden.Boiling;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.EmberBlocks;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.105.0: the crocodiles, the Ember Fen and its boiling water, the caves of the Crimson Eden, and the achievements. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class DeepGameTests {

    private DeepGameTests() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    /** A pool two deep in the test's ground. */
    private static void pool(GameTestHelper helper, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                helper.setBlock(new BlockPos(x, 2, z), edge ? Blocks.STONE : Blocks.WATER);
                helper.setBlock(new BlockPos(x, 3, z), edge ? Blocks.STONE : Blocks.WATER);
            }
        }
    }

    /** It leaves who is far alone, bites who is near, and lets who runs inland go. */
    @GameTest(template = "flat17", timeoutTicks = 300, batch = "crocodiles")
    public static void testCrocodileBites(GameTestHelper helper) {
        CrocodileEntity croc = helper.spawn(OtherSide.CROCODILE.get(), new BlockPos(4, 2, 8));
        Villager prey = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(11, 2, 8));
        helper.assertTrue(!croc.isCrimson() && !croc.fireImmune() && !croc.provokedBy(prey), "A green one, and the villager is too far to bother it");
        croc.setTarget(prey);
        helper.succeedWhen(() -> {
            helper.assertTrue(prey.getHealth() < prey.getMaxHealth(), "Bitten, the crocodile at " + croc.position().subtract(prey.position()));
            helper.assertTrue(!prey.isOnFire(), "No fire from a green one");
        });
    }

    /** In the water it holds on and rolls: more than one bite's worth of harm. */
    @GameTest(template = "flat17", timeoutTicks = 400, batch = "crocodiles")
    public static void testCrocodileRolls(GameTestHelper helper) {
        pool(helper, 1, 1, 15, 15);
        CrocodileEntity croc = helper.spawn(OtherSide.CROCODILE.get(), new BlockPos(5, 3, 8));
        Sheep prey = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(9, 3, 8));
        prey.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60.0D);
        prey.setHealth(60.0F);
        croc.setTarget(prey);
        helper.succeedWhen(() -> {
            float lost = 60.0F - prey.getHealth();
            helper.assertTrue(lost > 9.0F, "Bitten and rolled: " + lost);
            helper.assertTrue(croc.isInWater(), "In its water");
        });
    }

    /** The red one's fire reaches who stands back from its jaws and sets them alight; who does not fear fire is not hurt by it. */
    @GameTest(template = "flat17", timeoutTicks = 300, batch = "crocodiles")
    public static void testCrimsonCrocodileBreathesFire(GameTestHelper helper) {
        CrocodileEntity croc = helper.spawn(OtherSide.CRIMSON_CROCODILE.get(), new BlockPos(3, 2, 8));
        Villager prey = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(9, 2, 8));
        helper.assertTrue(croc.isCrimson() && croc.fireImmune() && Boiling.bears(croc), "Red, and at home in fire and boiling water");
        // (it has no breath for it in its first two seconds: before that it would go and bite)
        croc.setNoAi(true);
        helper.runAfterDelay(45, () -> {
            croc.setNoAi(false);
            croc.setTarget(prey);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(prey.isOnFire(), "Alight, " + croc.distanceTo(prey) + " away");
            helper.assertTrue(croc.distanceTo(prey) > 1.5F, "From where it stood");
            var source = prey.getLastDamageSource();
            helper.assertTrue(source != null && (source.is(Boiling.CROCODILE_FIRE) || source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)), "By its fire");
        });
    }

    /** They come where there is water and nowhere else, swim low in it and do not drown; each kind lives in its own biomes. */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "crocodiles")
    public static void testCrocodileWaters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RandomSource random = RandomSource.create(3L);
        BlockPos dry = helper.absolutePos(new BlockPos(8, 2, 8));
        helper.assertTrue(!CrocodileEntity.checkCrocodileSpawnRules(OtherSide.CROCODILE.get(), level, MobSpawnType.NATURAL, dry, random), "Not on dry land");
        pool(helper, 4, 4, 12, 12);
        helper.assertTrue(CrocodileEntity.checkCrocodileSpawnRules(OtherSide.CROCODILE.get(), level, MobSpawnType.NATURAL, helper.absolutePos(new BlockPos(8, 4, 8)), random), "On the water");
        helper.assertTrue(CrocodileEntity.checkCrocodileSpawnRules(OtherSide.CROCODILE.get(), level, MobSpawnType.NATURAL, helper.absolutePos(new BlockPos(4, 4, 8)), random), "And by it");
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        int there = 0;
        for (var holder : biomes.holders().toList()) {
            boolean green = holder.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream().anyMatch(e -> e.type == OtherSide.CROCODILE.get());
            boolean red = holder.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream().anyMatch(e -> e.type == OtherSide.CRIMSON_CROCODILE.get());
            boolean wet = holder.is(Biomes.SWAMP) || holder.is(Biomes.MANGROVE_SWAMP) || holder.is(Biomes.RIVER) || holder.is(BiomeTags.IS_JUNGLE) || holder.is(BiomeTags.IS_SAVANNA);
            helper.assertTrue(green == wet, "Green crocodiles in " + holder.key().location() + ": " + green);
            helper.assertTrue(red == holder.is(id("ember_fen")), "Red crocodiles in " + holder.key().location() + ": " + red);
            there += green ? 1 : 0;
        }
        helper.assertTrue(there >= 6, "Swamps, rivers, jungles, savannas: " + there);
        CrocodileEntity croc = helper.spawn(OtherSide.CROCODILE.get(), new BlockPos(8, 2, 8));
        double[] highest = {-1.0E9D}; // (it bobs: what counts is how high it comes up)
        helper.onEachTick(() -> highest[0] = helper.getTick() >= 80L ? Math.max(highest[0], croc.getY()) : highest[0]);
        helper.runAtTickTime(120, () -> {
            helper.assertTrue(croc.isInWater() || croc.onGround(), "Swims or stands");
            helper.assertTrue(croc.getAirSupply() == croc.getMaxAirSupply() && croc.getHealth() == croc.getMaxHealth(), "Does not drown");
            helper.assertTrue(!croc.isInWater() || highest[0] > helper.absolutePos(new BlockPos(0, 3, 0)).getY() - 0.1D, "Near the top of the water: " + highest[0]);
            helper.succeed();
        });
    }

    /** The boiling water hurts, but not through Fire Resistance, nor what fire cannot hurt; the Overworld's water does not boil. */
    @GameTest(template = "flat17", batch = "crocodiles")
    public static void testBoilingWater(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 4));
        helper.assertTrue(!Boiling.bears(cow) && Boiling.hurt(cow) && cow.getHealth() == cow.getMaxHealth() - Boiling.HURT, "It scalds: " + cow.getHealth());
        helper.assertTrue(cow.getLastDamageSource() != null && cow.getLastDamageSource().is(Boiling.SCALD), "By the water");
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(8, 2, 4));
        pig.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
        helper.assertTrue(Boiling.bears(pig) && Boiling.bears(helper.spawnWithNoFreeWill(EntityType.STRIDER, new BlockPos(12, 2, 4))), "Who bears fire bears it");
        helper.assertTrue(!Boiling.boils(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 4))), "Only in the fen");
        var message = cow.getLastDamageSource().getLocalizedDeathMessage(cow).getString();
        helper.assertTrue(!message.isEmpty(), "Something is said of who dies in it");
        helper.succeed();
    }

    /** The caves are many, never touch the water, and most of them can be walked into from the open air. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testEdenCaves(GameTestHelper helper) {
        EdenLand land = new EdenLand(20261231L);
        int size = 176;
        // (1.107.0: well inland; by the ocean and under it most are shut. ./gradlew caveReport looks at 24 places)
        int x0 = 600 - size / 2;
        int z0 = 600 - size / 2;
        byte[] all = new byte[size * size * EdenLand.TOP];
        long rock = 0;
        long cave = 0;
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                byte[] column = land.column(x0 + x, z0 + z);
                for (int y = 0; y < EdenLand.TOP; y++) {
                    all[(x * size + z) * EdenLand.TOP + y] = column[y];
                    rock += column[y] == EdenLand.ROCK ? 1 : 0;
                    cave += column[y] == EdenLand.CAVE ? 1 : 0;
                }
            }
        }
        helper.assertTrue(cave > rock * 0.03D && cave < rock * 0.2D, "Caves: " + cave + " in rock: " + rock);
        int[] sides = {EdenLand.TOP, -EdenLand.TOP, size * EdenLand.TOP, -size * EdenLand.TOP, 1, -1};
        boolean[] seen = new boolean[all.length];
        int[] queue = new int[(int) cave + 1];
        int tail = 0;
        for (int x = 1; x < size - 1; x++) {
            for (int z = 1; z < size - 1; z++) {
                for (int y = 1; y < EdenLand.TOP - 1; y++) {
                    int at = (x * size + z) * EdenLand.TOP + y;
                    if (all[at] != EdenLand.CAVE) {
                        continue;
                    }
                    for (int side : sides) {
                        if (all[at + side] == EdenLand.OPEN) {
                            int ny = (at + side) % EdenLand.TOP;
                            helper.assertTrue(ny >= EdenLand.SEA, "No water beside a cave at " + (x0 + x) + " " + y + " " + (z0 + z));
                            if (!seen[at]) {
                                seen[at] = true;
                                queue[tail++] = at;
                            }
                        }
                    }
                }
            }
        }
        for (int head = 0; head < tail; head++) {
            int at = queue[head];
            int x = at / EdenLand.TOP / size, z = at / EdenLand.TOP % size, y = at % EdenLand.TOP;
            if (x < 1 || z < 1 || y < 1 || x >= size - 1 || z >= size - 1 || y >= EdenLand.TOP - 1) {
                continue;
            }
            for (int side : sides) {
                if (!seen[at + side] && all[at + side] == EdenLand.CAVE) {
                    seen[at + side] = true;
                    queue[tail++] = at + side;
                }
            }
        }
        helper.assertTrue(tail > cave * 0.5D, "Reached from outside: " + tail + " of " + cave);
        helper.succeed();
    }

    /** The ores give what ores give, the crystals shine, the fen's wood is wood. */
    @GameTest(template = "flat17")
    public static void testEmberBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(5, 3, 5));
        ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
        var ores = java.util.Map.of("dawnstone_coal_ore", Items.COAL, "dawnstone_iron_ore", Items.RAW_IRON, "dawnstone_gold_ore", Items.RAW_GOLD, "dawnstone_diamond_ore", Items.DIAMOND);
        var smelting = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.SMELTING);
        ores.forEach((name, gives) -> {
            Block ore = BuiltInRegistries.BLOCK.get(id(name));
            helper.assertTrue(ore != Blocks.AIR && Block.getDrops(ore.defaultBlockState(), level, at, null, null, pick).stream().anyMatch(s -> s.is(gives)), name + " gives " + gives);
            helper.assertTrue(smelting.stream().anyMatch(r -> r.value().getIngredients().getFirst().test(new ItemStack(ore))), name + " is smelted");
            ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> vein = ResourceKey.create(Registries.PLACED_FEATURE, id("eden_" + name.replace("dawnstone_", "").replace("_ore", "")));
            for (ResourceKey<Biome> key : List.of(CrimsonEden.FOREST, CrimsonEden.GROVE, CrimsonEden.MEADOWS, CrimsonEden.EMBER)) {
                helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key).getGenerationSettings().features().stream()
                        .anyMatch(step -> step.stream().anyMatch(f -> f.is(vein))), name + " is in the ground of " + key.location());
            }
        });
        helper.assertTrue(EmberBlocks.CLUSTER.get().defaultBlockState().getLightEmission(level, at) > 5, "The crystals shine");
        helper.assertTrue(EmberBlocks.LOG.get().defaultBlockState().is(BlockTags.LOGS_THAT_BURN) && EmberBlocks.LEAVES.get().defaultBlockState().is(BlockTags.LEAVES), "Emberwood is wood");
        for (String name : List.of("planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "button", "pressure_plate", "wood")) {
            helper.assertTrue(level.getRecipeManager().byKey(id("emberwood_" + name)).isPresent(), "A recipe for the " + name);
        }
        helper.succeed();
    }

    /** Every achievement is there, in the book's order, with its picture and its words in both languages, and hangs on the first of them. */
    @GameTest(template = "flat17")
    public static void testDeeds(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var all = Deeds.all(server);
        helper.assertTrue(all.stream().map(a -> a.id().getPath()).toList().equals(Deeds.ORDER), "All of them, in order: " + all.stream().map(a -> a.id().getPath()).toList());
        String pt = text("/assets/otherside/lang/pt_br.json");
        String en = text("/assets/otherside/lang/en_us.json");
        Set<String> titles = new HashSet<>();
        for (var holder : all) {
            String name = holder.id().getPath();
            var display = holder.value().display().orElseThrow();
            helper.assertTrue(!display.getIcon().isEmpty(), "A picture for " + name);
            for (String end : List.of("title", "description")) {
                String key = "\"advancements.otherside." + name + "." + end + "\"";
                helper.assertTrue(pt.contains(key) && en.contains(key), key + " in both languages");
            }
            titles.add(display.getTitle().getString());
            var parent = holder;
            for (int n = 0; n < 20 && parent.value().parent().isPresent(); n++) {
                parent = server.getAdvancements().get(parent.value().parent().get());
                helper.assertTrue(parent != null, name + "'s parent is there");
            }
            helper.assertTrue(parent.id().equals(id("root")), name + " hangs on the root");
            // (what each asks is something that is)
            for (String c : holder.value().criteria().keySet()) {
                helper.assertTrue(!c.startsWith("has_") || BuiltInRegistries.ITEM.containsKey(id(c.substring(4))), name + " asks for " + c);
            }
        }
        helper.assertTrue(titles.size() == all.size(), "No two alike");
        helper.succeed();
    }

    /** One is given when it is earned, what the bestiary already knew counts, and the book is told of it. */
    @GameTest(template = "flat17")
    public static void testDeedsAreEarned(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        try {
            helper.assertTrue(Deeds.grant(player, "whale_rider") && !Deeds.grant(player, "whale_rider"), "Given once");
            com.marco.otherside.magic.Bestiary.of(player).kill(id("dune_guardian"));
            com.marco.otherside.magic.Bestiary.of(player).find(id("vesperite"));
            Deeds.remember(player);
            var told = Deeds.of(player);
            helper.assertTrue(told.size() == Deeds.ORDER.size(), "All are told of");
            for (var deed : told) {
                boolean should = Set.of("whale_rider", "dune_guardian", "vesperite").contains(deed.id());
                helper.assertTrue(deed.isDone() == should || deed.id().equals("root"), deed.id() + " done: " + deed.isDone());
            }
            var lords = told.stream().filter(d -> d.id().equals("five_lords")).findFirst().orElseThrow();
            helper.assertTrue(lords.done() == 1 && lords.total() == 5 && lords.great(), "One of five: " + lords.done() + "/" + lords.total());
        } finally {
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static String text(String path) {
        try (InputStream in = DeepGameTests.class.getResourceAsStream(path)) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }
}
