package com.marco.otherside.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.marco.otherside.OtherSide;
import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.bench.SoulBenchBlock;
import com.marco.otherside.bench.SoulBenchBlockEntity;
import com.marco.otherside.flora.VioletCaves;
import com.marco.otherside.hearth.village.Style;
import com.marco.otherside.hearth.village.VillagePlan;
import com.marco.otherside.hearth.village.VillageWall;
import com.marco.otherside.item.VesperiteSwordItem;
import com.marco.otherside.magic.Recruits;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.102.0: the violet caves, the Soul Bench, the Vesperite Sword, the recruits, and the thicker village walls. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class VesperGameTests {

    private VesperGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, double x, double y, double z) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos o = helper.absolutePos(BlockPos.ZERO);
        player.teleportTo(o.getX() + x, o.getY() + y, o.getZ() + z);
        return player;
    }

    /** The biome with its ore and its plants is there; a drop off its berries poisons whoever stands under it for two seconds and a half. */
    @GameTest(template = "flat17", timeoutTicks = 160)
    public static void testVioletCavesDrip(GameTestHelper helper) {
        var level = helper.getLevel();
        var biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(VioletCaves.BIOME);
        helper.assertTrue(biome.isPresent(), "The violet caves are a biome");
        var features = biome.get().value().getGenerationSettings().features().stream().flatMap(net.minecraft.core.HolderSet::stream)
                .map(h -> h.unwrapKey().map(k -> k.location().toString()).orElse("?")).toList();
        helper.assertTrue(features.stream().anyMatch(f -> f.contains("vesperite")), "With the ore in it: " + features);
        helper.assertTrue(features.contains("minecraft:ore_iron_upper") || features.stream().anyMatch(f -> f.contains("ore_iron")), "And everyone else's");
        ServerPlayer player = player(helper, 8.5D, 2.0D, 8.5D);
        var drop = VioletCaves.fall(level, helper.absolutePos(new BlockPos(8, 6, 8)));
        int[] most = {0};
        helper.onEachTick(() -> {
            if (player.hasEffect(MobEffects.POISON)) {
                most[0] = Math.max(most[0], player.getEffect(MobEffects.POISON).getDuration());
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(most[0] > 0, "Not poisoned yet");
            helper.assertTrue(most[0] <= 50 && most[0] >= 45, "Two seconds and a half: " + most[0]);
            helper.assertTrue(drop.isRemoved(), "The drop is spent");
            player.discard();
        });
    }

    /** Four benches in a square are one; what lies on it makes the sword; broken, the rest are small tables again and give back what they held. */
    @GameTest(template = "flat17")
    public static void testSoulBench(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(6, 2, 6));
        BlockState one = SoulBench.BLOCK.get().defaultBlockState();
        BlockPos[] quarters = SoulBenchBlock.quarters(at);
        for (int i = 0; i < 3; i++) {
            level.setBlock(quarters[i], one, 3);
            helper.assertFalse(level.getBlockState(quarters[i]).getValue(SoulBenchBlock.FORMED), "Three are not a bench");
        }
        level.setBlock(quarters[3], one, 3);
        for (BlockPos q : quarters) {
            helper.assertTrue(level.getBlockState(q).getValue(SoulBenchBlock.FORMED), "The four are one");
            helper.assertTrue(SoulBenchBlock.master(q, level.getBlockState(q)).equals(at), "And know their north-west one");
        }
        ServerPlayer player = player(helper, 4.5D, 2.0D, 4.5D);
        ItemStack[] things = {new ItemStack(Items.STICK, 2), new ItemStack(VioletCaves.VESPERITE.get(), 5), new ItemStack(Items.IRON_INGOT, 4), new ItemStack(OtherSide.SOUL.get(), 8)};
        for (int i = 0; i < 4; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, things[i]);
            ((SoulBenchBlockEntity) level.getBlockEntity(quarters[i])).lay(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Laid down");
        }
        SoulBenchBlockEntity master = (SoulBenchBlockEntity) level.getBlockEntity(at);
        var known = level.getRecipeManager().getAllRecipesFor(SoulBench.RECIPE.get()).stream().filter(r -> r.value().result().is(SoulBench.SWORD.get())).toList();
        helper.assertTrue(!known.isEmpty(), "The bench knows a recipe");
        for (var needed : known.getFirst().value().ingredients()) {
            helper.assertTrue(java.util.Arrays.stream(quarters).anyMatch(q -> needed.test(((SoulBenchBlockEntity) level.getBlockEntity(q)).item())), "Laid: " + needed.count() + " " + needed.ingredient().getItems()[0]);
        }
        var laid = new com.marco.otherside.bench.SoulBenchRecipe.Slots(java.util.Arrays.stream(quarters).map(q -> ((SoulBenchBlockEntity) level.getBlockEntity(q)).item()).toList());
        helper.assertTrue(known.getFirst().value().slots(laid) != null, "They are the recipe's: " + laid + " " + known.getFirst().value().ingredients().size());
        helper.assertTrue(level.getRecipeManager().getRecipeFor(SoulBench.RECIPE.get(), laid, level).isPresent(), "And the game finds it");
        helper.assertTrue(!known.getFirst().value().result().isEmpty(), "Which makes something");
        helper.assertTrue(master.result().is(SoulBench.SWORD.get()), "In any order they make the sword: " + master.result());
        master.take(player);
        helper.assertTrue(player.getInventory().contains(new ItemStack(SoulBench.SWORD.get())), "Taken");
        helper.assertTrue(master.result().isEmpty(), "And no second one");
        int left = 0;
        for (BlockPos q : quarters) {
            left += ((SoulBenchBlockEntity) level.getBlockEntity(q)).item().getCount();
        }
        helper.assertTrue(left == 1, "Only the vesperite there was too much of is left: " + left);
        level.destroyBlock(quarters[2], true);
        for (int i : new int[]{0, 1, 3}) {
            helper.assertTrue(level.getBlockState(quarters[i]).is(SoulBench.BLOCK.get()) && !level.getBlockState(quarters[i]).getValue(SoulBenchBlock.FORMED), "Small tables again");
        }
        int gems = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(4.0D), e -> e.getItem().is(VioletCaves.VESPERITE.get())).size();
        helper.assertTrue(gems == 1, "What lay on it is given back: " + gems);
        player.discard();
        helper.succeed();
    }

    /** The ore gives the metal raw, a furnace and a blast furnace make the bar, and the bar is counted with the metals. */
    @GameTest(template = "empty3x3")
    public static void testVesperiteIsSmelted(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var ore : List.of(VioletCaves.ORE.get(), VioletCaves.DEEP_ORE.get())) {
            var drops = net.minecraft.world.level.block.Block.getDrops(ore.defaultBlockState(), level, helper.absolutePos(new BlockPos(1, 2, 1)), null, null, new ItemStack(Items.DIAMOND_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(VioletCaves.RAW_VESPERITE.get()), "It falls raw: " + drops);
        }
        for (var what : List.of(new ItemStack(VioletCaves.RAW_VESPERITE.get()), new ItemStack(VioletCaves.ORE.get()), new ItemStack(VioletCaves.DEEP_ORE.get()))) {
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(what);
            var smelted = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, level);
            var blasted = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.BLASTING, input, level);
            helper.assertTrue(smelted.isPresent() && smelted.get().value().getResultItem(level.registryAccess()).is(VioletCaves.VESPERITE.get()), "A furnace makes the bar of " + what);
            helper.assertTrue(blasted.isPresent() && blasted.get().value().getCookingTime() * 2 == smelted.get().value().getCookingTime(), "And a blast furnace, in half the time");
        }
        helper.assertTrue(new ItemStack(VioletCaves.VESPERITE.get()).is(net.neoforged.neoforge.common.Tags.Items.INGOTS), "A bar");
        helper.assertTrue(new ItemStack(VioletCaves.RAW_VESPERITE.get()).is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS), "A raw metal");
        helper.assertFalse(new ItemStack(VioletCaves.VESPERITE.get()).is(net.neoforged.neoforge.common.Tags.Items.GEMS), "No gem any more");
        helper.succeed();
    }

    /** What the panel beside the crosshair says is missing: so many of each, whatever the slots; nothing for what is no part of it. */
    @GameTest(template = "empty3x3")
    public static void testBenchTellsWhatIsMissing(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().getAllRecipesFor(SoulBench.RECIPE.get()).stream().map(r -> r.value()).filter(r -> r.result().is(SoulBench.SWORD.get())).findFirst().orElseThrow();
        ItemStack none = ItemStack.EMPTY;
        int[] missing = new int[recipe.ingredients().size()];
        helper.assertTrue(recipe.fits(new com.marco.otherside.bench.SoulBenchRecipe.Slots(List.of(none, new ItemStack(OtherSide.SOUL.get(), 5), none, new ItemStack(VioletCaves.VESPERITE.get(), 9))), missing) == 2, "Two are there");
        for (int i = 0; i < missing.length; i++) {
            var need = recipe.ingredients().get(i);
            int left = need.ingredient().test(new ItemStack(OtherSide.SOUL.get())) ? need.count() - 5 : need.ingredient().test(new ItemStack(VioletCaves.VESPERITE.get())) ? 0 : need.count();
            helper.assertTrue(missing[i] == left, "Missing of " + need.ingredient().getItems()[0] + ": " + missing[i] + ", not " + left);
        }
        helper.assertTrue(recipe.fits(new com.marco.otherside.bench.SoulBenchRecipe.Slots(List.of(new ItemStack(Items.DIRT), none, none, none)), missing) == -1, "Earth is no part of it");
        helper.succeed();
    }

    /** Raised in time the sword undoes a blow, and does its giver no harm; held on, it does not. */
    @GameTest(template = "flat17", timeoutTicks = 80)
    public static void testVesperiteParry(GameTestHelper helper) {
        ServerPlayer player = player(helper, 8.5D, 2.0D, 8.5D);
        player.setYRot(0.0F);
        var zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 10));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoulBench.SWORD.get()));
        helper.runAfterDelay(65, () -> {                                    // (a player just come is safe for a while)
            player.setHealth(20.0F);
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(VesperiteSwordItem.isParrying(player), "Raised");
            float before = zombie.getHealth();
            player.hurt(helper.getLevel().damageSources().mobAttack(zombie), 6.0F);
            helper.assertTrue(player.getHealth() == 20.0F, "Undone: " + player.getHealth());
            helper.assertTrue(zombie.getHealth() == before, "And nothing given back");
            player.setYRot(180.0F);
            player.setYHeadRot(180.0F);
            player.hurt(helper.getLevel().damageSources().mobAttack(zombie), 6.0F);
            helper.assertTrue(player.getHealth() < 20.0F, "Not from behind");
            player.discard();
            helper.succeed();
        });
    }

    /** Falling before a wall, the sword finds it (and only then); the fall is forgotten. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testVesperiteWall(GameTestHelper helper) {
        for (int y = 2; y < 12; y++) {
            for (int x = 7; x <= 9; x++) {
                helper.setBlock(new BlockPos(x, y, 9), Blocks.STONE);
            }
        }
        ServerPlayer player = player(helper, 8.5D, 8.0D, 8.6D);
        player.setOnGround(false);
        player.setYRot(0.0F);
        helper.assertTrue(VesperiteSwordItem.wallAhead(player) != null, "The wall before them");
        player.setYRot(180.0F);
        helper.assertTrue(VesperiteSwordItem.wallAhead(player) == null, "Nothing the other way");
        player.setYRot(0.0F);
        ItemStack sword = new ItemStack(SoulBench.SWORD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        player.fallDistance = 20.0F;
        for (int i = 0; i < 30; i++) {
            sword.getItem().onUseTick(helper.getLevel(), player, sword, 71990 - i);
        }
        helper.assertTrue(player.fallDistance < 1.0F, "The fall is forgotten: " + player.fallDistance);
        // whoever is no player is moved here
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 8, 8));
        husk.moveTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
        husk.setOnGround(false);
        husk.setDeltaMovement(0.0D, -1.4D, 0.0D);
        for (int i = 0; i < 20; i++) {
            sword.getItem().onUseTick(helper.getLevel(), husk, sword, 71990 - i);
        }
        helper.assertTrue(husk.getDeltaMovement().y > -0.13D, "Braked: " + husk.getDeltaMovement().y);
        player.discard();
        helper.succeed();
    }

    /** A recruited monster leaves its caster alone and goes for the others; its time over, it is anyone's enemy again. */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testRecruits(GameTestHelper helper) {
        ServerPlayer player = player(helper, 3.5D, 2.0D, 3.5D);
        var husk = helper.spawn(EntityType.HUSK, new BlockPos(6, 2, 6));
        var other = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 12));
        helper.assertTrue(Recruits.takes(husk), "A husk can be turned");
        helper.assertFalse(Recruits.takes(helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(14, 2, 2))), "A pig is no monster");
        Recruits.recruit(husk, player, 200);
        helper.assertTrue(player.getUUID().equals(Recruits.owner(husk)) && !Recruits.takes(husk), "Sworn");
        husk.setTarget(player);
        helper.assertTrue(husk.getTarget() != player, "Not against its caster");
        float health = player.getHealth();
        player.hurt(helper.getLevel().damageSources().mobAttack(husk), 4.0F);
        helper.assertTrue(player.getHealth() == health, "Nor by accident");
        helper.succeedWhen(() -> {
            helper.assertTrue(other.getHealth() < other.getMaxHealth(), "It has not fought yet");
            helper.assertTrue(Recruits.owner(husk) == null, "Still sworn");
            player.discard();
        });
    }

    /**
     * The village wall, laid on paper over uneven ground: five blocks through, a gate one can go in by, a ladder in its tower and, from it, the
     * whole way round on foot along the walk, never a step of more than one.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 200)
    public static void testVillageWall(GameTestHelper helper) {
        java.util.function.IntBinaryOperator ground = (x, z) -> 64 + (int) Math.round(Math.sin(x * 0.06D) * 2.5D + Math.cos(z * 0.05D) * 2.0D);
        for (Style style : new Style[]{Style.OAK, Style.DESERT, Style.SAVANNA}) {
            VillageWall wall = new VillageWall(style, 77L, VillageWall.heights(ground, 64));
            Map<BlockPos, BlockState> laid = new HashMap<>();
            java.util.Set<Long> columns = new java.util.HashSet<>();
            int gates = 0;
            for (int i = 0; i < VillageWall.COLUMNS; i++) {
                int[] at = VillageWall.at(i);
                int x = VillageWall.dx(at[0], at[1], at[2]), z = VillageWall.dz(at[0], at[1], at[2]);
                helper.assertTrue(columns.add(BlockPos.asLong(x, 0, z)), "Each column once: " + x + " " + z);
                var column = wall.column(at[0], at[1], at[2], ground.applyAsInt(x, z));
                gates += column.gate != Integer.MIN_VALUE ? 1 : 0;
                column.blocks.forEach((y, state) -> laid.put(new BlockPos(x, y, z), state));
            }
            helper.assertTrue(gates == 4 * 5, "Four gates of five leaves: " + gates);
            for (int side = 0; side < 4; side++) {
                for (int t = -55; t <= 55; t++) {
                    if (Math.abs(t) <= VillageWall.OPENING) {
                        continue;
                    }
                    int solid = 0;
                    int y = wall.walkAt(side, t) - 1;
                    for (int r = VillageWall.INNER; r <= VillageWall.OUTER + 1; r++) {
                        BlockState state = laid.get(new BlockPos(VillageWall.dx(side, t, r), y, VillageWall.dz(side, t, r)));
                        solid += state != null && state.isSolid() ? 1 : 0;
                    }
                    helper.assertTrue(solid >= 4 || Math.abs(t) <= 8, "Thick at " + side + " " + t + ": " + solid);
                }
            }
            // on foot from the plaza's side of the east gate
            java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
            java.util.Set<BlockPos> been = new java.util.HashSet<>();
            BlockPos start = new BlockPos(VillageWall.dx(0, 0, 57), wall.floorAt(0, 57) + 1, VillageWall.dz(0, 0, 57));
            open.add(start);
            been.add(start);
            while (!open.isEmpty()) {
                BlockPos p = open.poll();
                java.util.List<BlockPos> next = new java.util.ArrayList<>();
                boolean ladder = laid.get(p) != null && laid.get(p).getBlock() instanceof LadderBlock;
                if (ladder) {
                    next.add(p.above());
                    next.add(p.below());
                }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    for (int up = 1; up >= -1; up--) {
                        next.add(p.relative(d).above(up));
                    }
                }
                for (BlockPos q : next) {
                    boolean rung = laid.get(q) != null && laid.get(q).getBlock() instanceof LadderBlock;
                    boolean inBand = VillageWall.covers(q.getX(), q.getZ());
                    if (inBand && free(laid, q) && free(laid, q.above()) && (rung || ladder && q.getX() == p.getX() && q.getZ() == p.getZ() || !free(laid, q.below()) || onLadder(laid, q.below()))
                            && laid.containsKey(q) && been.add(q)) {
                        open.add(q);
                    }
                }
            }
            for (int side = 0; side < 4; side++) {
                for (int t = -63; t <= 63; t += 3) {
                    int y = wall.walkAt(side, t) + 1;
                    BlockPos p = new BlockPos(VillageWall.dx(side, t, 59), y, VillageWall.dz(side, t, 59));
                    if (Math.abs(t) < 57 && (Math.abs(t) < 3 || Math.abs(t) > 7)) {
                        helper.assertTrue(been.contains(p), style + ": the walk is reached at side " + side + ", " + t + " (" + laid.get(p) + " over " + laid.get(p.below()) + ")");
                    }
                }
                BlockPos out = new BlockPos(VillageWall.dx(side, 0, 61), wall.floorAt(side, 61) + 1, VillageWall.dz(side, 0, 61));
                helper.assertTrue(free(laid, out) && free(laid, out.above()) && free(laid, out.above(2)), "The passage is open");
            }
        }
        helper.assertTrue(VillagePlan.lots(5L).stream().noneMatch(l -> Math.min(Math.abs(l.x0()), Math.abs(l.x0() + l.w() - 1)) < 56 && Math.min(Math.abs(l.z0()), Math.abs(l.z0() + l.d() - 1)) < 56
                && Math.max(Math.max(Math.abs(l.x0()), Math.abs(l.x0() + l.w() - 1)), Math.max(Math.abs(l.z0()), Math.abs(l.z0() + l.d() - 1))) >= 56), "No inner lot under the wall");
        helper.succeed();
    }

    private static boolean onLadder(Map<BlockPos, BlockState> laid, BlockPos p) {
        return laid.get(p) != null && laid.get(p).getBlock() instanceof LadderBlock;
    }

    private static boolean free(Map<BlockPos, BlockState> laid, BlockPos p) {
        BlockState state = laid.get(p);
        return state == null || state.isAir() || state.getBlock() instanceof LadderBlock || state.getBlock() instanceof FenceGateBlock || state.is(Blocks.LANTERN);
    }
}
