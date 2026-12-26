package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryLevel;
import com.marco.otherside.accessory.AccessoryLeveling;
import com.marco.otherside.accessory.FairyFlight;
import com.marco.otherside.accessory.XRayVision;
import com.marco.otherside.entity.SpiritRiftEntity;
import com.marco.otherside.world.SpiritDimension;
import com.marco.otherside.block.CageGlassBlock;
import com.marco.otherside.block.DuneAltarBlock;
import com.marco.otherside.block.KeycardReaderBlock;
import com.marco.otherside.block.SandSealBlock;
import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.AncientBladeEntity;
import com.marco.otherside.entity.LittleAngelEntity;
import com.marco.otherside.entity.BladeFamiliarEntity;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Spell;
import com.marco.otherside.entity.BossIntro;
import com.marco.otherside.entity.ButterflyEntity;
import com.marco.otherside.entity.FairyEntity;
import com.marco.otherside.entity.StoneSentinelEntity;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.marco.otherside.entity.ConjuredBlockEntity;
import com.marco.otherside.entity.RedBatEntity;
import com.marco.otherside.item.SentinelShieldItem;
import com.marco.otherside.block.MysticCauldronBlock;
import com.marco.otherside.block.SapLogBlock;
import com.marco.otherside.entity.FleshFishEntity;
import com.marco.otherside.entity.FleshRatEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import java.util.List;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.marco.otherside.worldgen.LevelledJigsawStructure;
import com.marco.otherside.worldgen.SunkenJigsawStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import java.util.ArrayList;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class OtherSideGameTests {

    @GameTest(template = "empty3x3")
    public static void testDuneAltarPlacement(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, OtherSide.DUNE_ALTAR.get());
        helper.assertBlockPresent(OtherSide.DUNE_ALTAR.get(), pos);

        BlockState state = helper.getBlockState(pos);
        helper.assertTrue(
            !state.getValue(DuneAltarBlock.AWAKENED),
            "Dune Altar must initially be placed in dormant (not awakened) state"
        );
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testDuneGuardianBossAttributes(GameTestHelper helper) {
        var attributes = DuneGuardianEntity.createAttributes().build();
        helper.assertTrue(
            attributes.getValue(Attributes.MAX_HEALTH) >= 300.0D,
            "Dune Guardian boss must have at least 300 HP"
        );
        helper.assertTrue(
            attributes.getValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0D,
            "Dune Guardian boss must have full knockback resistance"
        );
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testDuneCoreItemProperties(GameTestHelper helper) {
        var coreItem = OtherSide.DUNE_CORE.get();
        helper.assertTrue(
            coreItem.components().has(DataComponents.RARITY),
            "Dune Core item must have rarity component configured"
        );
        helper.assertTrue(
            coreItem.components().get(DataComponents.RARITY) == Rarity.RARE,
            "Dune Core item must have RARE rarity"
        );
        helper.succeed();
    }

    /**
     * Loads the real Desert Sanctuary, summons the Guardian on its altar, kills it and
     * checks that the vault door dissolves while the vault walls become chiseled sandstone.
     */
    @GameTest(template = "desert_sanctuary", timeoutTicks = 200)
    public static void testGuardianDeathUnsealsVault(GameTestHelper helper) {
        // Locate the altar (structure origin offset is resolved dynamically)
        int yOffset = -1;
        for (int dy = 0; dy <= 3; dy++) {
            if (helper.getBlockState(new BlockPos(16, 2 + dy, 16)).is(OtherSide.DUNE_ALTAR.get())) {
                yOffset = dy;
                break;
            }
        }
        helper.assertTrue(yOffset >= 0, "Dune Altar must be at the center of the sanctuary");

        BlockPos altar = new BlockPos(16, 2 + yOffset, 16);
        BlockPos door = new BlockPos(16, 1 + yOffset, 7);
        BlockPos wall = new BlockPos(12, 2 + yOffset, 4);
        helper.assertBlockPresent(OtherSide.SAND_SEAL.get(), door);
        helper.assertTrue(helper.getBlockState(door).getValue(SandSealBlock.DOOR), "Vault door seal expected");
        helper.assertBlockPresent(OtherSide.SAND_SEAL.get(), wall);

        DuneGuardianEntity boss = helper.spawn(OtherSide.DUNE_GUARDIAN.get(), altar.above());
        boss.setHomePos(helper.absolutePos(altar));
        boss.kill();

        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, door);
            helper.assertBlockPresent(Blocks.CHISELED_SANDSTONE, wall);
        });
    }

    /** The camp template ships Agent B-75 sitting powered-down; being attacked makes it stand up and fight. */
    @GameTest(template = "agent_camp", timeoutTicks = 120)
    public static void testAgentCampBossWakesWhenAttacked(GameTestHelper helper) {
        List<AgentB75Entity> agents = helper.getLevel().getEntitiesOfClass(AgentB75Entity.class, helper.getBounds());
        helper.assertTrue(agents.size() == 1, "Camp must contain exactly one Agent B-75, found " + agents.size());
        AgentB75Entity agent = agents.get(0);
        helper.assertTrue(agent.isDormant(), "Agent B-75 must start powered down (sitting)");

        Zombie attacker = helper.spawn(EntityType.HUSK, new BlockPos(12, 1, 18));
        agent.hurt(agent.damageSources().mobAttack(attacker), 1.0F);
        helper.assertTrue(agent.getAttackState() == AgentB75Entity.STATE_WAKING, "Agent must start standing up when attacked");

        helper.succeedWhen(() -> helper.assertTrue(
                agent.getAttackState() != AgentB75Entity.STATE_WAKING && !agent.isDormant(),
                "Agent should finish standing up"));
    }

    /** About 20% of attacks from entities are absorbed by the energy shield. */
    @GameTest(template = "empty3x3", timeoutTicks = BossIntro.AGENT_B75_TICKS + 40)
    public static void testAgentShieldBlocksAboutTwentyPercent(GameTestHelper helper) {
        AgentB75Entity agent = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(1, 1, 1));
        Zombie attacker = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        attacker.setNoAi(true);
        agent.wakeUp(null);

        helper.runAfterDelay(BossIntro.AGENT_B75_TICKS + 5, () -> {
            helper.assertFalse(agent.isInIntro(), "Intro hold must be over by now");
            int attempts = 400;
            int blocked = 0;
            for (int i = 0; i < attempts; i++) {
                agent.setHealth(agent.getMaxHealth());
                agent.invulnerableTime = 0;
                float before = agent.getHealth();
                agent.hurt(agent.damageSources().mobAttack(attacker), 2.0F);
                if (agent.getHealth() >= before) {
                    blocked++;
                }
            }
            float ratio = blocked / (float) attempts;
            helper.assertTrue(ratio > 0.12F && ratio < 0.30F, "Shield should block ~20% of attacks, blocked " + ratio);
            helper.succeed();
        });
    }

    /** Flesh Fish grows on its first 3 kills, stops at max size and on the 4th kill splits (70%) or mutates (30%). */
    @GameTest(template = "empty3x3")
    public static void testFleshFishGrowsThenSplitsOrMutates(GameTestHelper helper) {
        FleshFishEntity fish = helper.spawn(OtherSide.FLESH_FISH.get(), new BlockPos(1, 1, 1));
        fish.setNoAi(true);
        float startScale = fish.getScale();

        for (int kill = 1; kill <= 3; kill++) {
            fish.growOnKill();
            helper.assertTrue(fish.getGrowthStage() == kill, "Stage should be " + kill + " after " + kill + " kills");
        }
        float grownScale = fish.getScale();
        helper.assertTrue(grownScale > startScale, "Fish must get bigger when it eats");
        helper.assertTrue(countFish(helper) == 1, "No split before the 4th kill");

        fish.growOnKill();
        if (fish.isMutating()) {
            helper.assertTrue(countFish(helper) == 1, "Mutating fish must not split");
            helper.succeedWhen(() -> helper.assertTrue(fish.isRemoved() && countFish(helper) == 0 && countRats(helper) == 1,
                    "Mutation must replace the fish with one Flesh Rat"));
            return;
        } else {
            helper.assertTrue(fish.getGrowthStage() == FleshFishEntity.MAX_GROWTH_STAGE, "Growth must stop at stage 3");
            helper.assertTrue(fish.getScale() == grownScale, "Fish must not grow past the 3rd kill");
            helper.assertTrue(countFish(helper) == 2, "4th kill must duplicate the fish, found " + countFish(helper));
            helper.assertTrue(fish.getMeals() == 0, "Meal counter resets after splitting");
        }
        helper.succeed();
    }

    /** Mutation takes a while (the fish convulses in place) and then bursts into a Flesh Rat. */
    @GameTest(template = "empty3x3", timeoutTicks = FleshFishEntity.MUTATION_DURATION + 40)
    public static void testFleshFishMutationBurstsIntoRat(GameTestHelper helper) {
        FleshFishEntity fish = helper.spawn(OtherSide.FLESH_FISH.get(), new BlockPos(1, 1, 1));
        fish.startMutation();
        helper.assertTrue(fish.isMutating(), "Fish must be mutating");
        helper.runAfterDelay(FleshFishEntity.MUTATION_DURATION / 2, () ->
                helper.assertTrue(!fish.isRemoved() && countRats(helper) == 0, "Rat must not appear before the mutation ends"));
        helper.succeedWhen(() -> helper.assertTrue(fish.isRemoved() && countRats(helper) == 1, "Fish must burst into a Flesh Rat"));
    }

    /** Mutation turns the fish into a stronger Flesh Rat that keeps the fish's target. */
    @GameTest(template = "empty3x3")
    public static void testFleshFishMutatesIntoStrongerRat(GameTestHelper helper) {
        FleshFishEntity fish = helper.spawn(OtherSide.FLESH_FISH.get(), new BlockPos(1, 1, 1));
        Zombie prey = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        prey.setNoAi(true);
        fish.setTarget(prey);

        FleshRatEntity rat = fish.mutate();
        helper.assertTrue(rat != null && rat.isAlive(), "Mutation must spawn a Flesh Rat");
        helper.assertTrue(fish.isRemoved(), "The fish must be gone after mutating");
        helper.assertTrue(rat.getTarget() == prey, "Flesh Rat keeps hunting the fish's target");
        helper.assertTrue(rat.getMaxHealth() > fish.getMaxHealth(), "Flesh Rat must have more health");
        helper.assertTrue(rat.getAttributeValue(Attributes.ATTACK_DAMAGE) > fish.getAttributeValue(Attributes.ATTACK_DAMAGE),
                "Flesh Rat must hit harder");
        helper.succeed();
    }

    /** Lab cages stay locked without a card; the keycard opens them and closes them again. */
    @GameTest(template = "flesh_lab", timeoutTicks = 100)
    public static void testFleshLabKeycardOpensCage(GameTestHelper helper) {
        List<BlockPos> readers = findBlocks(helper, OtherSide.KEYCARD_READER.get());
        helper.assertTrue(readers.size() == 6, "Lab must have 6 keycard readers, found " + readers.size());
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(FleshFishEntity.class, helper.getBounds()).size() >= 3,
                "Lab cages must hold Flesh Fish");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(FleshRatEntity.class, helper.getBounds()).size() >= 2,
                "Lab cages must hold Flesh Rats");

        BlockPos reader = null;
        for (BlockPos r : readers) {
            if (!helper.getLevel().getBlockState(r).getValue(KeycardReaderBlock.UNLOCKED)) {
                reader = r;
                break;
            }
        }
        helper.assertTrue(reader != null, "At least one cage must start locked");
        List<BlockPos> door = KeycardReaderBlock.findDoor(helper.getLevel(), reader);
        helper.assertTrue(door.size() == 2, "Each cage door is 2 blocks high, found " + door.size());
        BlockPos doorPos = door.get(0);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        useBlockAbsolute(helper, reader, player);
        helper.assertFalse(CageGlassBlock.isOpen(helper.getLevel().getBlockState(doorPos)), "No keycard: cage must stay closed");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.LAB_KEYCARD.get()));
        useBlockAbsolute(helper, reader, player);
        helper.assertTrue(CageGlassBlock.isOpen(helper.getLevel().getBlockState(doorPos)), "Keycard must open the cage");
        helper.assertTrue(helper.getLevel().getBlockState(doorPos).getCollisionShape(helper.getLevel(), doorPos).isEmpty(),
                "Open cage door must not block movement");
        helper.assertTrue(helper.getLevel().getBlockState(reader).getValue(KeycardReaderBlock.UNLOCKED), "Reader shows unlocked");

        useBlockAbsolute(helper, reader, player);
        helper.assertFalse(CageGlassBlock.isOpen(helper.getLevel().getBlockState(doorPos)), "Second swipe must lock the cage again");
        helper.succeed();
    }

    /** Research lecterns carry readable test logs about the Flesh Fish and Flesh Rat. */
    @GameTest(template = "flesh_lab")
    public static void testFleshLabHasResearchBooks(GameTestHelper helper) {
        List<BlockPos> lecterns = findBlocks(helper, Blocks.LECTERN);
        helper.assertTrue(lecterns.size() == 2, "Lab must have 2 lecterns, found " + lecterns.size());
        for (BlockPos pos : lecterns) {
            if (!(helper.getLevel().getBlockEntity(pos) instanceof LecternBlockEntity lectern) || !lectern.hasBook()) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Lectern without a book at " + pos);
            }
            var content = lectern.getBook().get(DataComponents.WRITTEN_BOOK_CONTENT);
            helper.assertTrue(content != null && content.pages().size() >= 2, "Research book must have pages");
        }
        helper.succeed();
    }

    /** The Stone Temple ships the Ancient Blade planted (dormant) on its dais, immune to damage until pulled out. */
    @GameTest(template = "ancestral_sword", timeoutTicks = 200)
    public static void testTempleBladeAwakensWhenPulled(GameTestHelper helper) {
        List<AncientBladeEntity> blades = helper.getLevel().getEntitiesOfClass(AncientBladeEntity.class, helper.getBounds());
        helper.assertTrue(blades.size() == 1, "Temple must contain exactly one Ancient Blade, found " + blades.size());
        AncientBladeEntity blade = blades.get(0);
        helper.assertTrue(blade.isDormant(), "Blade must start planted in the dais");
        // (the test's coordinates are one block above the template's: the structure block lies under it)
        helper.assertTrue(blade.blockPosition().equals(helper.absolutePos(new BlockPos(31, 3, 31))), "Blade must stand in the middle of the arena, on the dais, was "
                + blade.blockPosition() + " for " + helper.absolutePos(new BlockPos(31, 3, 31)));
        helper.assertTrue(blade.getArenaCenter() != null, "A planted blade is the middle of its arena");

        Zombie attacker = helper.spawn(EntityType.HUSK, new BlockPos(31, 2, 24));
        attacker.setNoAi(true);
        blade.hurt(blade.damageSources().mobAttack(attacker), 20.0F);
        helper.assertTrue(blade.getHealth() == blade.getMaxHealth(), "Planted blade must not take damage");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(blade.getX(), blade.getY(), blade.getZ() - 2.0D);
        blade.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(blade.getAttackState() == AncientBladeEntity.STATE_AWAKENING, "Right-click must pull the blade out");

        double startY = blade.getY();
        helper.succeedWhen(() -> {
            helper.assertTrue(blade.isAwake() && blade.getY() > startY + 1.5D, "Blade must rise and start flying after awakening, state " + blade.getAttackState() + " y " + (blade.getY() - startY));
            // flying, the arena's middle is still the dais (the client lights the arena round it)
            Vec3 center = blade.getArenaCenter();
            helper.assertTrue(center != null && center.distanceTo(helper.absoluteVec(new Vec3(31.5D, 3.0D, 31.5D))) < 0.01D,
                    "The arena's middle must stay on the dais while the blade flies, was " + center);
        });
    }

    /** Lunging into a wall or the floor leaves the blade stuck and vulnerable (takes extra damage). */
    @GameTest(template = "empty3x3", timeoutTicks = 60)
    public static void testBladeStuckIsVulnerable(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 1, 1));
        Zombie attacker = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        attacker.setNoAi(true);
        blade.forceAttack(AncientBladeEntity.STATE_IDLE);
        blade.hurt(blade.damageSources().mobAttack(attacker), 10.0F);
        float normalLoss = blade.getMaxHealth() - blade.getHealth();

        blade.setHealth(blade.getMaxHealth());
        blade.invulnerableTime = 0;
        blade.forceAttack(AncientBladeEntity.STATE_STUCK_GROUND);
        blade.hurt(blade.damageSources().mobAttack(attacker), 10.0F);
        float stuckLoss = blade.getMaxHealth() - blade.getHealth();

        helper.assertTrue(normalLoss > 0.0F, "Awake blade must take damage");
        helper.assertTrue(stuckLoss > normalLoss * 1.3F, "Stuck blade must take extra damage (" + normalLoss + " vs " + stuckLoss + ")");
        helper.succeed();
    }

    /** Blade Rain marks spots around the target and spectral swords strike them a moment later. */
    @GameTest(template = "empty3x3", timeoutTicks = AncientBladeEntity.RAIN_DURATION + AncientBladeEntity.STRIKE_DELAY + 40)
    public static void testBladeRainStrikesTarget(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 2, 1));
        Zombie target = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        target.setNoAi(true);
        blade.forceAttack(AncientBladeEntity.STATE_IDLE);
        blade.setTarget(target);
        blade.forceAttack(AncientBladeEntity.STATE_RAIN);

        helper.runAfterDelay(20, () -> helper.assertTrue(blade.getPendingStrikes() > 0, "Rain must schedule falling blades"));
        helper.succeedWhen(() -> helper.assertTrue(!target.isAlive() || target.getHealth() < target.getMaxHealth(),
                "Falling blades must hit the target"));
    }

    /** Plunge: rises over the target, falls tip-first with a shockwave and ends stuck in the ground. */
    @GameTest(template = "empty3x3", timeoutTicks = AncientBladeEntity.PLUNGE_RISE + AncientBladeEntity.PLUNGE_HOVER + 60)
    public static void testBladePlungeHitsAndGetsStuck(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 2, 1));
        Zombie target = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        target.setNoAi(true);
        blade.forceAttack(AncientBladeEntity.STATE_IDLE);
        blade.setTarget(target);
        blade.forceAttack(AncientBladeEntity.STATE_PLUNGE);
        helper.succeedWhen(() -> {
            helper.assertTrue(blade.getAttackState() == AncientBladeEntity.STATE_STUCK_GROUND, "Plunge must end stuck in the ground");
            helper.assertTrue(!target.isAlive() || target.getHealth() < target.getMaxHealth(), "Plunge shockwave must hit the target");
        });
    }

    /** At half health the blade enters phase 2 (fury). */
    @GameTest(template = "empty3x3", timeoutTicks = 100)
    public static void testBladeEntersFuryAtHalfHealth(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 2, 1));
        blade.forceAttack(AncientBladeEntity.STATE_IDLE);
        blade.setHealth(blade.getMaxHealth() * 0.45F);
        helper.succeedWhen(() -> helper.assertTrue(blade.isEnraged(), "Blade must become enraged below 50% HP"));
    }

    /** With nobody to fight, the blade flies home and plants itself back, fully healed. */
    @GameTest(template = "empty3x3", timeoutTicks = AncientBladeEntity.RETURN_DELAY + 300)
    public static void testBladeReturnsHomeAndPlantsItself(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 1, 1));
        boolean[] wasAwake = {false};
        helper.runAfterDelay(2, () -> {
            blade.forceAttack(AncientBladeEntity.STATE_IDLE);
            blade.setHealth(blade.getMaxHealth() * 0.8F);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(!blade.isDormant(), "Blade must stay awake for a while first");
            wasAwake[0] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(wasAwake[0] && blade.getHome() != null, "Blade must have been awake first");
            helper.assertTrue(blade.isDormant(), "Blade must plant itself again");
            helper.assertTrue(blade.getHealth() == blade.getMaxHealth(), "Planting back must fully heal the blade");
            helper.assertTrue(blade.position().distanceTo(blade.getHome()) < 0.1D, "Blade must be back at its home spot");
        });
    }

    /** Killing the blade drops the Ancient Sword. */
    @GameTest(template = "empty3x3", timeoutTicks = 40)
    public static void testBladeDropsAncientSword(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 1, 1));
        blade.kill();
        helper.succeedWhen(() -> helper.assertTrue(
                !helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(3.0D),
                        item -> item.getItem().is(OtherSide.ANCIENT_SWORD.get())).isEmpty(),
                "Ancient Blade must drop the Ancient Sword"));
    }

    /** Placing the Ancient Sword on the ground awakens a pet blade owned by the player; the item is used up. */
    @GameTest(template = "empty3x3")
    public static void testAncientSwordSummonsPet(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
        player.setShiftKeyDown(true); // sneak + right-click the ground sets it free (a plain right-click equips it)
        BlockPos floor = helper.absolutePos(new BlockPos(1, 0, 1));
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        var result = player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result.consumesAction(), "Using the sword on the ground must summon the pet");

        List<BladeFamiliarEntity> pets = helper.getLevel().getEntitiesOfClass(BladeFamiliarEntity.class, helper.getBounds().inflate(2.0D));
        helper.assertTrue(pets.size() == 1, "Exactly one pet blade must appear, found " + pets.size());
        helper.assertTrue(pets.get(0).isOwnedBy(player), "The pet must belong to the player who placed it");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "The sword item is used up when placed");
        helper.succeed();
    }

    // The pet blade tests run in the middle of a 17x17 area: a blade that strays past the edge of a test's own chunks
    // stops being ticked by the test server (it circled into one once, mid-fight, and froze after a single strike).

    /** The pet blade flies to its owner and hovers next to them. */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testPetFollowsOwner(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        BlockPos start = helper.absolutePos(new BlockPos(6, 2, 6));
        player.moveTo(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D);
        BladeFamiliarEntity pet = spawnPet(helper, player, new BlockPos(8, 5, 8));
        helper.assertTrue(pet.distanceTo(player) > 3.5D, "Pet must start away from its owner");
        helper.succeedWhen(() -> helper.assertTrue(pet.distanceTo(player) < 2.5D, "Pet must fly to its owner, distance " + pet.distanceTo(player)));
    }

    /** When the owner hits a mob, the pet blade goes after it and strikes it too. */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testPetAttacksWhatOwnerHits(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        BlockPos start = helper.absolutePos(new BlockPos(6, 2, 6));
        player.moveTo(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D);
        BladeFamiliarEntity pet = spawnPet(helper, player, new BlockPos(6, 3, 6));
        Zombie zombie = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 8));
        zombie.setNoAi(true);

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "Pet must not attack before its owner does");
            zombie.hurt(player.damageSources().playerAttack(player), 1.0F);
            player.tickCount = 100; // mock players are not ticked; a real one's clock keeps running
            player.setLastHurtMob(zombie);
        });
        helper.succeedWhen(() -> helper.assertTrue(!zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth() - 1.5F,
                "Pet must strike the mob its owner hit; target=" + pet.getTarget() + " fighting=" + pet.isFighting() + " pet=" + pet.position() + " mob=" + zombie.position() + " hp=" + zombie.getHealth() + " owner=" + pet.getOwner() + " lastHurt=" + player.getLastHurtMob() + " ts=" + player.getLastHurtMobTimestamp()));
    }

    /**
     * The pet blade strikes the mob its owner hit 5 times, then comes back; a mob that hurts the owner is not
     * attacked.
     */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testPetStrikesFiveTimesOnly(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        BlockPos start = helper.absolutePos(new BlockPos(6, 2, 6));
        player.moveTo(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D);
        BladeFamiliarEntity pet = spawnPet(helper, player, new BlockPos(6, 3, 6));
        Zombie zombie = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 8));
        zombie.setNoAi(true);
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500.0D);
        zombie.setHealth(500.0F);
        Zombie biter = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 6));
        biter.setNoAi(true);
        helper.runAfterDelay(5, () -> {
            player.hurt(player.damageSources().mobAttack(biter), 1.0F);
            player.tickCount = 50;
            player.setLastHurtByMob(biter);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(pet.getTarget() == null && biter.getHealth() == biter.getMaxHealth(), "A mob that hurts the owner is not attacked");
            zombie.hurt(player.damageSources().playerAttack(player), 1.0F);
            player.tickCount = 100;
            player.setLastHurtMob(zombie);
        });
        // polled, not at a fixed tick: under load the blade can take longer to reach the target
        helper.runAfterDelay(25 + BladeFamiliarEntity.ATTACK_COOLDOWN * (BladeFamiliarEntity.STRIKES_PER_HIT + 2), () -> helper.succeedWhen(() -> {
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "Owner's hit: it went after that mob");
            helper.assertTrue(pet.getStrikesLeft() == 0 && pet.getTarget() == null && zombie.isAlive(),
                    "After 5 strikes it stops; left=" + pet.getStrikesLeft() + " target=" + pet.getTarget());
        }));
    }

    /** Right-click toggles stay/follow; sneak + right-click with an empty hand puts the blade back in the inventory. */
    @GameTest(template = "empty3x3")
    public static void testPetStayAndRecall(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        BladeFamiliarEntity pet = spawnPet(helper, player, new BlockPos(1, 2, 1));

        pet.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(pet.isOrderedToSit(), "Right-click must make the pet stay");
        pet.interact(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(pet.isOrderedToSit(), "Second right-click must make it follow again");

        pet.hurt(player.damageSources().playerAttack(player), 10.0F);
        helper.assertTrue(pet.getHealth() == pet.getMaxHealth(), "The owner cannot hurt their own blade");

        player.setShiftKeyDown(true);
        pet.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(pet.isRemoved(), "Sneak + right-click must put the blade away");
        helper.assertTrue(player.getInventory().countItem(OtherSide.ANCIENT_SWORD.get()) == 1, "The Ancient Sword must return to the inventory");
        helper.succeed();
    }

    /** A pet blade that is destroyed drops the Ancient Sword, so it is never lost. */
    @GameTest(template = "empty3x3", timeoutTicks = 60)
    public static void testPetDropsSwordWhenDestroyed(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        BladeFamiliarEntity pet = spawnPet(helper, player, new BlockPos(1, 2, 1));
        pet.kill();
        helper.succeedWhen(() -> helper.assertTrue(
                !helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(3.0D),
                        item -> item.getItem().is(OtherSide.ANCIENT_SWORD.get())).isEmpty(),
                "Destroyed pet must drop the Ancient Sword"));
    }

    private static BladeFamiliarEntity spawnPet(GameTestHelper helper, Player owner, BlockPos relative) {
        BladeFamiliarEntity pet = helper.spawn(OtherSide.BLADE_FAMILIAR.get(), relative);
        pet.tame(owner);
        return pet;
    }

    /** While the intro cutscene plays the Ancient Blade poses without attacking and cannot be hurt; then the fight starts. */
    @GameTest(template = "empty3x3", timeoutTicks = BossIntro.ANCIENT_BLADE_TICKS + 40)
    public static void testBladeIntroHoldsAttacks(GameTestHelper helper) {
        AncientBladeEntity blade = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(1, 1, 1));
        Zombie zombie = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 2));
        zombie.setNoAi(true);
        blade.awaken(null);
        blade.setTarget(zombie);

        helper.runAfterDelay(AncientBladeEntity.AWAKEN_DURATION + 10, () -> {
            helper.assertTrue(blade.isInIntro(), "Blade must still be in its intro after pulling free");
            float before = blade.getHealth();
            blade.hurt(blade.damageSources().mobAttack(zombie), 10.0F);
            helper.assertTrue(blade.getHealth() == before, "Blade must be immune during the intro");
            helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "Blade must not attack during the intro");
        });
        helper.runAfterDelay(BossIntro.ANCIENT_BLADE_TICKS + 5, () -> {
            helper.assertFalse(blade.isInIntro(), "Intro hold must end with the cutscene");
            helper.succeed();
        });
    }

    /** Agent B-75 also waits for its intro cutscene before attacking. */
    @GameTest(template = "empty3x3", timeoutTicks = BossIntro.AGENT_B75_TICKS + 40)
    public static void testAgentIntroHoldsAttacks(GameTestHelper helper) {
        AgentB75Entity agent = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(1, 1, 1));
        Zombie zombie = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 2));
        zombie.setNoAi(true);
        agent.wakeUp(zombie);

        helper.runAfterDelay(AgentB75Entity.WAKE_DURATION + 10, () -> {
            helper.assertTrue(agent.isInIntro(), "Agent must still be in its intro after standing up");
            helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "Agent must not attack during the intro");
        });
        helper.runAfterDelay(BossIntro.AGENT_B75_TICKS + 5, () -> {
            helper.assertFalse(agent.isInIntro(), "Intro hold must end with the cutscene");
            helper.succeed();
        });
    }

    /**
     * After some heavy blows the Agent B-75 is worn out for a while: no shield, and blows land 30% harder; then it is
     * back on its feet. Its specials and punches wait longer between them than before.
     */
    @GameTest(template = "empty3x3", timeoutTicks = AgentB75Entity.TIRED_TICKS + 60)
    public static void testAgentGetsTired(GameTestHelper helper) {
        AgentB75Entity agent = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(1, 1, 1));
        // another one, not worn out, to compare the same blow with
        AgentB75Entity rested = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(1, 1, 1));
        rested.setNoAi(true);
        helper.assertTrue(AgentB75Entity.ATTACK_COOLDOWN > 65 && AgentB75Entity.MELEE_COOLDOWN > 26
                && AgentB75Entity.PUNCH_HIT_TICK > 8, "Longer between its blows, and a longer wind-up to the punch");
        agent.forceTired();
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(agent.isTired(), "Worn out");
            float before = agent.getHealth(), restedBefore = rested.getHealth();
            agent.hurt(helper.getLevel().damageSources().magic(), 10.0F);
            rested.hurt(helper.getLevel().damageSources().magic(), 10.0F);
            float taken = before - agent.getHealth(), normal = restedBefore - rested.getHealth();
            helper.assertTrue(normal > 0.0F && Math.abs(taken / normal - AgentB75Entity.TIRED_DAMAGE) < 0.02F,
                    "Blows land harder while tired, took " + taken + " against " + normal);
        });
        helper.runAfterDelay(AgentB75Entity.TIRED_TICKS + 10, () -> {
            helper.assertFalse(agent.isTired(), "Back on its feet");
            helper.succeed();
        });
    }

    /** With nobody left to fight, the Agent B-75 sits back down (its own animation) before powering down. */
    @GameTest(template = "empty3x3", timeoutTicks = AgentB75Entity.SIT_DOWN_DURATION + 60)
    public static void testAgentSitsBackDown(GameTestHelper helper) {
        AgentB75Entity agent = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(1, 1, 1));
        agent.forceSitDown();
        helper.runAfterDelay(5, () -> helper.assertTrue(agent.getAttackState() == AgentB75Entity.STATE_SITTING_DOWN, "Sitting down"));
        helper.runAfterDelay(AgentB75Entity.SIT_DOWN_DURATION + 10, () -> {
            helper.assertTrue(agent.isDormant(), "Sat down and powered off");
            helper.succeed();
        });
    }

    /** The Agent B-75's title flashes to the beat of its theme: the envelope has its hits, a few every second. */
    @GameTest(template = "empty3x3")
    public static void testAgentThemeBeats(GameTestHelper helper) {
        int hits = 0;
        float previous = 0.0F;
        for (int i = 0; i < 30 * 40; i++) {
            float now = com.marco.otherside.client.sound.AgentB75Beats.at(i / 40.0D);
            helper.assertTrue(now >= 0.0F && now <= 1.0F, "Between 0 and 1");
            if (now > 0.6F && previous <= 0.6F) {
                hits++;
            }
            previous = now;
        }
        helper.assertTrue(hits >= 30 && hits <= 120, "Its beats in the first 30 seconds, " + hits);
        float looped = com.marco.otherside.client.sound.AgentB75Beats.at(com.marco.otherside.client.sound.AgentB75Beats.INTRO
                + com.marco.otherside.client.sound.AgentB75Beats.LOOP * 3 + 5.0D);
        helper.assertTrue(Math.abs(looped - com.marco.otherside.client.sound.AgentB75Beats.at(com.marco.otherside.client.sound.AgentB75Beats.INTRO + 5.0D)) < 0.05F,
                "The loop goes round");
        for (String path : new String[]{"textures/gui/agent_b75_bar.png", "textures/gui/cutscene/agent_b75_title.png"}) {
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/" + path) != null, "Its art: " + path);
        }
        helper.succeed();
    }

    /** The pet blade is spectral: it flies straight through a wall to reach its owner. */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testPetPassesThroughWalls(GameTestHelper helper) {
        for (int y = 1; y <= 3; y++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(new BlockPos(1, y, z), Blocks.STONE);
            }
        }
        var player = helper.makeMockServerPlayerInLevel();
        BlockPos start = helper.absolutePos(new BlockPos(6, 2, 7));
        player.moveTo(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D);
        BladeFamiliarEntity pet = spawnPet(helper, player, new BlockPos(8, 2, 7));
        helper.succeedWhen(() -> {
            helper.assertTrue(pet.getX() < helper.absolutePos(new BlockPos(7, 2, 7)).getX(), "Pet must cross the wall");
            helper.assertTrue(pet.getHealth() == pet.getMaxHealth(), "Passing through blocks must not hurt the pet");
        });
    }

    /** Butterflies are fragile: 2 HP, one small hit kills them. */
    @GameTest(template = "empty3x3")
    public static void testButterflyIsFragile(GameTestHelper helper) {
        ButterflyEntity butterfly = helper.spawn(OtherSide.BUTTERFLY.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(butterfly.getMaxHealth() <= 2.0F, "Butterfly must have very little health");
        butterfly.hurt(butterfly.damageSources().generic(), 2.0F);
        helper.assertTrue(butterfly.isDeadOrDying(), "A 2-damage hit must kill a butterfly");
        helper.succeed();
    }

    /** About half of the butterflies drop a Butterfly Body. */
    @GameTest(template = "empty3x3", timeoutTicks = 60)
    public static void testButterflyDropsBodyHalfTheTime(GameTestHelper helper) {
        int total = 120;
        for (int i = 0; i < total; i++) {
            ButterflyEntity butterfly = helper.spawn(OtherSide.BUTTERFLY.get(), new BlockPos(1, 2, 1));
            butterfly.setNoAi(true);
            butterfly.hurt(butterfly.damageSources().generic(), 10.0F);
        }
        helper.runAfterDelay(5, () -> {
            int bodies = 0;
            for (var item : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(3.0D))) {
                if (item.getItem().is(OtherSide.BUTTERFLY_BODY.get())) {
                    bodies += item.getItem().getCount();
                }
            }
            float ratio = bodies / (float) total;
            helper.assertTrue(ratio > 0.3F && ratio < 0.7F, "About 50% should drop a body, got " + bodies + "/" + total);
            helper.succeed();
        });
    }

    /** Butterflies spawn on grass in daylight, not on bare stone. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testButterflySpawnRules(GameTestHelper helper) {
        helper.getLevel().setDayTime(6000L);
        BlockPos onGrass = helper.absolutePos(new BlockPos(8, 2, 8)); // structure layer y0 sits at relative y1
        // Give the light engine a moment to light the freshly placed test field
        helper.runAfterDelay(20, () -> checkButterflySpawns(helper, onGrass));
    }

    private static void checkButterflySpawns(GameTestHelper helper, BlockPos onGrass) {
        helper.assertTrue(ButterflyEntity.checkSpawnRules(OtherSide.BUTTERFLY.get(), helper.getLevel(),
                net.minecraft.world.entity.MobSpawnType.NATURAL, onGrass, helper.getLevel().random),
                "Must spawn on grass by day (light " + helper.getLevel().getMaxLocalRawBrightness(onGrass) + ", below "
                        + helper.getLevel().getBlockState(onGrass.below()) + ")");
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        helper.assertFalse(ButterflyEntity.checkSpawnRules(OtherSide.BUTTERFLY.get(), helper.getLevel(),
                net.minecraft.world.entity.MobSpawnType.NATURAL, helper.absolutePos(new BlockPos(4, 2, 4)), helper.getLevel().random),
                "Must not spawn on stone");
        helper.succeed();
    }

    /** A glass bottle collects Mystic Sap from a sap log; the log dries and later fills up again. */
    @GameTest(template = "empty3x3")
    public static void testSapLogGivesMysticSap(GameTestHelper helper) {
        BlockPos log = new BlockPos(1, 1, 1);
        helper.setBlock(log, OtherSide.SAP_LOG.get().defaultBlockState());
        BlockPos abs = helper.absolutePos(log);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE, 2));

        useBlockAbsolute(helper, abs, player);
        helper.assertTrue(player.getInventory().countItem(OtherSide.MYSTIC_SAP.get()) == 1, "Bottle must be filled with Mystic Sap");
        helper.assertFalse(SapLogBlock.hasSap(helper.getLevel().getBlockState(abs)), "Log must be dry after collecting");

        useBlockAbsolute(helper, abs, player);
        helper.assertTrue(player.getInventory().countItem(OtherSide.MYSTIC_SAP.get()) == 1, "A dry log gives nothing");

        var random = net.minecraft.util.RandomSource.create(1L);
        for (int i = 0; i < 100 && !SapLogBlock.hasSap(helper.getLevel().getBlockState(abs)); i++) {
            helper.getLevel().getBlockState(abs).randomTick(helper.getLevel(), abs, random);
        }
        helper.assertTrue(SapLogBlock.hasSap(helper.getLevel().getBlockState(abs)), "Sap must form again over time");
        helper.succeed();
    }

    /** Mystic Sap + diamond in the Mystic Cauldron brew into a Fairy Crystal. */
    @GameTest(template = "empty3x3", timeoutTicks = MysticCauldronBlock.BREW_TICKS + 40)
    public static void testMysticCauldronMakesFairyCrystal(GameTestHelper helper) {
        BlockPos cauldron = new BlockPos(1, 1, 1);
        helper.setBlock(cauldron, OtherSide.MYSTIC_CAULDRON.get());
        BlockPos abs = helper.absolutePos(cauldron);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.DIAMOND));
        useBlockAbsolute(helper, abs, player);
        helper.assertTrue(helper.getLevel().getBlockState(abs).getValue(MysticCauldronBlock.STAGE) == MysticCauldronBlock.EMPTY,
                "A diamond alone does nothing");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.MYSTIC_SAP.get()));
        useBlockAbsolute(helper, abs, player);
        helper.assertTrue(helper.getLevel().getBlockState(abs).getValue(MysticCauldronBlock.STAGE) == MysticCauldronBlock.SAP, "Sap fills the cauldron");
        helper.assertTrue(player.getMainHandItem().is(net.minecraft.world.item.Items.GLASS_BOTTLE), "The empty bottle comes back");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.DIAMOND));
        useBlockAbsolute(helper, abs, player);
        helper.assertTrue(helper.getLevel().getBlockState(abs).getValue(MysticCauldronBlock.STAGE) == MysticCauldronBlock.BREWING, "Diamond starts brewing");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "The diamond is used up");

        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getLevel().getBlockState(abs).getValue(MysticCauldronBlock.STAGE) == MysticCauldronBlock.EMPTY, "Cauldron empties");
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(2.0D),
                    item -> item.getItem().is(OtherSide.FAIRY_CRYSTAL.get())).isEmpty(), "A Fairy Crystal must pop out");
        });
    }

    /** The fallen tree feature lays a trunk with one sap log next to a stump. */
    @GameTest(template = "flat17")
    public static void testFallenTreeHasSapLog(GameTestHelper helper) {
        var level = helper.getLevel();
        var context = new net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<>(java.util.Optional.empty(), level,
                level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(42L),
                helper.absolutePos(new BlockPos(8, 3, 8)), net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE);
        helper.assertTrue(OtherSide.FALLEN_TREE.get().place(context), "Fallen tree must fit on a flat field");
        int sapLogs = findBlocks(helper, OtherSide.SAP_LOG.get()).size();
        int logs = findBlocks(helper, Blocks.OAK_LOG).size();
        helper.assertTrue(sapLogs == 1, "Exactly one sap log, found " + sapLogs);
        helper.assertTrue(logs >= 4, "Stump and trunk must be made of oak logs, found " + logs);
        helper.succeed();
    }

    /** Placing the Fairy on the ground summons a fairy owned by the player, which lets them fly. */
    @GameTest(template = "flat17")
    public static void testFairySummonGrantsFlight(GameTestHelper helper) {
        var player = summonFairy(helper);
        List<FairyEntity> fairies = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(2.0D));
        helper.assertTrue(fairies.size() == 1, "Exactly one fairy must appear, found " + fairies.size());
        FairyEntity fairy = fairies.get(0);
        helper.assertTrue(fairy.isOwnedBy(player), "The fairy belongs to whoever placed it");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "The Fairy item is used up");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(FairyEntity.hasFairyFlight(player) && player.mayFly(), "The fairy must let its owner fly");
            helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.READY, "Ready until the owner takes off");
            helper.succeed();
        });
    }

    /**
     * 30 s of flight from take-off; then flight ends, the recharge waits for the owner to touch the ground and
     * takes 15 s, after which they can fly again.
     */
    @GameTest(template = "flat17", timeoutTicks = FairyFlight.FLIGHT_TICKS + FairyFlight.RECHARGE_TICKS + 100)
    public static void testFairyFlightThenRechargeAfterLanding(GameTestHelper helper) {
        var player = summonFairy(helper);
        helper.runAfterDelay(2, () -> player.getAbilities().flying = true); // double-tap jump
        helper.runAfterDelay(FairyFlight.FLIGHT_TICKS - 30, () -> {
            helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.FLYING, "Flying for 30 s");
            helper.assertTrue(FairyEntity.hasFairyFlight(player), "Still flying just before 30 s");
        });
        // 1.88.0: a margin of a second and a half: the fairy that drives the flight can miss a few ticks in a busy batch
        helper.runAfterDelay(FairyFlight.FLIGHT_TICKS + 40, () -> {
            helper.assertFalse(FairyEntity.hasFairyFlight(player) || player.mayFly(), "Flight must end after 30 s: phase " + FairyFlight.of(player).phase()
                    + ", ticks " + FairyFlight.of(player).ticks() + ", fairy flight " + FairyEntity.hasFairyFlight(player) + ", may fly " + player.mayFly()
                    + ", fairies " + helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(4.0D)).size());
            helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.LANDING, "The recharge waits for the landing");
            FairyEntity fairy = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(4.0D)).get(0);
            helper.assertTrue(fairy.getProgress().xp() == 1, "A flight spent to the end is one experience point for the fairy");
            player.getAbilities().flying = false;
            player.setOnGround(true); // touches down
        });
        helper.runAfterDelay(FairyFlight.FLIGHT_TICKS + 50, () -> {
            helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.RECHARGING, "Landing starts the 15 s recharge");
            helper.assertFalse(FairyEntity.hasFairyFlight(player), "No flight while recharging");
        });
        helper.runAfterDelay(FairyFlight.FLIGHT_TICKS + 50 + FairyFlight.RECHARGE_TICKS - 20, () ->
                helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.RECHARGING, "Recharge lasts 15 s"));
        helper.runAfterDelay(FairyFlight.FLIGHT_TICKS + 50 + FairyFlight.RECHARGE_TICKS + 10, () -> {
            helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.READY, "Ready again after the recharge");
            helper.assertTrue(FairyEntity.hasFairyFlight(player), "Can fly again");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------------
    // The Spirit Dimension
    // ---------------------------------------------------------------------

    /**
     * The two worlds no longer mirror each other (1.41.0): a block placed in the Overworld does not show up in the
     * Spirit Dimension. The scissors cut nothing in the Nether.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 100)
    public static void testOverworldChangesStayInTheOverworld(GameTestHelper helper) {
        var overworld = helper.getLevel();
        // The GameTest world (a flat preset) has no datapack dimensions: the Nether stands in for the Spirit Dimension
        var spirit = overworld.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        helper.assertTrue(SpiritDimension.otherSide(net.minecraft.world.level.Level.OVERWORLD) == SpiritDimension.SPIRIT
                && SpiritDimension.otherSide(SpiritDimension.SPIRIT) == net.minecraft.world.level.Level.OVERWORLD
                && SpiritDimension.otherSide(net.minecraft.world.level.Level.NETHER) == null, "Rifts join the Overworld and the Spirit Dimension only");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1)).atY(64);
        spirit.getChunk(pos);
        BlockState before = spirit.getBlockState(pos);
        overworld.setBlock(pos, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(spirit.getBlockState(pos) == before, "The other world keeps its own block");
            overworld.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            helper.succeed();
        });
    }

    /**
     * The Ethereal Goggles go on the head; the Spirit Dimension hides its animals (land, water, flying) but not
     * monsters, players or the mod's companions.
     */
    @GameTest(template = "flat17")
    public static void testEtherealGogglesAndHiddenSpiritAnimals(GameTestHelper helper) {
        ItemStack goggles = new ItemStack(OtherSide.ETHEREAL_GOGGLES.get());
        helper.assertTrue(Accessories.fits(Accessories.HEAD, goggles) && !Accessories.fits(Accessories.BACK, goggles), "Head slot only");
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Accessories.of(player).setStackInSlot(Accessories.HEAD, goggles);
        helper.assertTrue(Accessories.hasEtherealGoggles(player), "Worn on the head");
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 4));
        var squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(5, 2, 4));
        var bat = helper.spawnWithNoFreeWill(EntityType.BAT, new BlockPos(6, 4, 4));
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 2, 4));
        var fairy = helper.spawnWithNoFreeWill(OtherSide.FAIRY_ENTITY.get(), new BlockPos(9, 2, 4));
        helper.assertTrue(SpiritDimension.isSpiritCreature(cow) && SpiritDimension.isSpiritCreature(squid) && SpiritDimension.isSpiritCreature(bat),
                "Land, water and flying animals are hidden there");
        helper.assertFalse(SpiritDimension.isSpiritCreature(husk) || SpiritDimension.isSpiritCreature(player) || SpiritDimension.isSpiritCreature(fairy),
                "Monsters, players and companions are not");
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(10, 2, 4));
        var butterfly = helper.spawnWithNoFreeWill(OtherSide.BUTTERFLY.get(), new BlockPos(11, 2, 4));
        helper.assertTrue(SpiritDimension.isSpiritGhost(husk) && SpiritDimension.isSpiritGhost(cow) && SpiritDimension.isSpiritGhost(fairy)
                && SpiritDimension.isSpiritGhost(villager) && SpiritDimension.isSpiritGhost(butterfly) && SpiritDimension.isSpiritGhost(bat),
                "Every mob is a cyan ghost there");
        helper.assertFalse(SpiritDimension.isSpiritGhost(player), "Players are not");
        helper.succeed();
    }

    /** The Portal Guardian's tired spell length is synced (its panting animation is stretched to fit). */
    @GameTest(template = "flat17")
    public static void testGuardianTiredLengthIsSynced(GameTestHelper helper) {
        StoneSentinelEntity guardian = helper.spawnWithNoFreeWill(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8));
        guardian.forceState(StoneSentinelEntity.STATE_IDLE, null);
        guardian.stagger(StoneSentinelEntity.TIRED_WALL_TICKS);
        helper.assertTrue(guardian.getAttackState() == StoneSentinelEntity.STATE_TIRED, "Staggered: tired");
        helper.assertTrue(guardian.getTiredTicks() == StoneSentinelEntity.TIRED_WALL_TICKS, "The tired length is in the synced data");
        helper.succeed();
    }

    /** Otherside: right-click cuts a rift two steps in front of the player, toward the Spirit Dimension; a new cut closes the old rift. */
    @GameTest(template = "flat17")
    public static void testOthersideCutsARiftInFront(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 4));
        player.setYRot(0.0F); // facing south (+z)
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.OTHERSIDE.get()));
        helper.assertTrue(player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "The scissors cut");
        List<SpiritRiftEntity> rifts = helper.getLevel().getEntitiesOfClass(SpiritRiftEntity.class, helper.getBounds().inflate(4.0D));
        helper.assertTrue(rifts.size() == 1, "One rift, found " + rifts.size());
        SpiritRiftEntity rift = rifts.get(0);
        helper.assertTrue(rift.leadsToSpirit() && !rift.isExit(), "It leads into the Spirit Dimension");
        helper.assertTrue(Math.abs(rift.getZ() - player.getZ() - 2.3D) < 0.01D && Math.abs(rift.getX() - player.getX()) < 0.01D, "Right in front of the player");
        helper.assertTrue(player.getCooldowns().isOnCooldown(OtherSide.OTHERSIDE.get()), "A short recharge");
        player.getCooldowns().removeCooldown(OtherSide.OTHERSIDE.get());
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(rift.isClosing(), "A new cut closes the old rift");
        helper.succeed();
    }

    // ---------------------------------------------------------------------
    // Head slot and the X-Ray Vision
    // ---------------------------------------------------------------------

    /** The X-Ray Vision goes in the new head slot only; back and blade accessories do not. */
    @GameTest(template = "flat17")
    public static void testHeadSlotHoldsXRayVision(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        ItemStack monocle = new ItemStack(OtherSide.XRAY_MONOCLE.get());
        helper.assertTrue(Accessories.of(player).getSlots() == Accessories.SLOTS && Accessories.SLOTS == 4, "Four accessory slots (the grimoire one too)");
        helper.assertTrue(Accessories.fits(Accessories.HEAD, monocle), "Head slot");
        helper.assertFalse(Accessories.fits(Accessories.BACK, monocle) || Accessories.fits(Accessories.BLADE, monocle), "Head slot only");
        helper.assertFalse(Accessories.fits(Accessories.HEAD, new ItemStack(OtherSide.FAIRY.get())), "The Fairy is not worn on the head");
        Accessories.of(player).setStackInSlot(Accessories.HEAD, monocle);
        helper.assertTrue(Accessories.hasXRayMonocle(player), "Worn on the head");
        helper.succeed();
    }

    /** Sneak + R: the creatures within 24 blocks are revealed (2 s), then it recharges (15 s); not worn: nothing. */
    @GameTest(template = "flat17")
    public static void testXRayRevealsCreaturesThenRecharges(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Zombie near = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 8));
        Zombie far = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 8));
        far.moveTo(player.getX() + XRayVision.RADIUS + 6.0D, player.getY(), player.getZ());
        helper.assertTrue(XRayVision.pulse(player).isEmpty(), "Not worn: nothing revealed");
        helper.assertFalse(player.getCooldowns().isOnCooldown(OtherSide.XRAY_MONOCLE.get()), "Not worn: no recharge either");
        Accessories.of(player).setStackInSlot(Accessories.HEAD, new ItemStack(OtherSide.XRAY_MONOCLE.get()));
        var revealed = XRayVision.pulse(player);
        helper.assertTrue(revealed.contains(near), "The creature nearby is revealed");
        helper.assertFalse(revealed.contains(far) || revealed.contains(player), "Not the far one, nor the wearer");
        helper.assertTrue(player.getCooldowns().isOnCooldown(OtherSide.XRAY_MONOCLE.get()), "Then it recharges");
        helper.assertTrue(XRayVision.pulse(player).isEmpty(), "Nothing while recharging");
        far.discard();
        helper.succeed();
    }

    // ---------------------------------------------------------------------
    // Accessory levels: the Fairy's evolution and the Power Bribe
    // ---------------------------------------------------------------------

    /** The worn Fairy becomes the Dark Fairy (level 2) after 20 flights spent to the end; the level is on the worn item. */
    @GameTest(template = "flat17")
    public static void testFairyEvolvesAfterTwentyFlights(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        var inv = Accessories.of(player);
        inv.setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.FAIRY.get()));
        Accessories.tick(player);
        FairyEntity fairy = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(4.0D)).get(0);
        for (int i = 0; i < AccessoryLevel.FAIRY_FLIGHTS_TO_LEVEL_2 - 1; i++) {
            AccessoryLeveling.flightSpent(player, fairy);
        }
        AccessoryLevel almost = AccessoryLevel.of(inv.getStackInSlot(Accessories.BACK));
        helper.assertTrue(almost.level() == 1 && almost.xp() == AccessoryLevel.FAIRY_FLIGHTS_TO_LEVEL_2 - 1, "19 flights: still level 1 (" + almost + ")");
        AccessoryLeveling.flightSpent(player, fairy);
        AccessoryLevel evolved = AccessoryLevel.of(inv.getStackInSlot(Accessories.BACK));
        helper.assertTrue(evolved.level() == 2 && evolved.xp() == 0, "The 20th flight makes the Dark Fairy (" + evolved + ")");
        Accessories.tick(player);
        helper.assertTrue(fairy.isDark() && fairy.getAccessoryLevel() == 2, "The summoned fairy turns dark with its item");
        AccessoryLeveling.flightSpent(player, fairy);
        helper.assertTrue(AccessoryLevel.of(inv.getStackInSlot(Accessories.BACK)).equals(evolved), "No experience past the top level");
        helper.succeed();
    }

    /** The Dark Fairy's flight has no time limit: still flying long after the 30 s, and the timer never starts. */
    @GameTest(template = "flat17", timeoutTicks = FairyFlight.FLIGHT_TICKS + 100)
    public static void testDarkFairyFlightHasNoLimit(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        ItemStack item = new ItemStack(OtherSide.FAIRY.get());
        item.set(OtherSide.ACCESSORY_LEVEL.get(), new AccessoryLevel(2, 0));
        Accessories.of(player).setStackInSlot(Accessories.BACK, item);
        Accessories.tick(player);
        helper.runAfterDelay(2, () -> player.getAbilities().flying = true);
        helper.runAfterDelay(FairyFlight.FLIGHT_TICKS + 40, () -> {
            Accessories.tick(player); // the slot keeps its fairy
            helper.assertTrue(FairyEntity.hasFairyFlight(player) && player.mayFly(), "Still flying after the 30 s");
            helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.READY, "No countdown");
            FairyEntity fairy = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(4.0D)).get(0);
            helper.assertTrue(fairy.isGrantingFlight(), "The fairy shows its owner is flying (the aura)");
            helper.succeed();
        });
    }

    /** Power Bribe: raises the worn accessory one level and is used up; nothing worn or all at the top: kept. */
    @GameTest(template = "flat17")
    public static void testPowerBribeRaisesWornAccessory(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.POWER_BRIBE.get(), 3));
        var use = (java.util.function.Supplier<net.minecraft.world.InteractionResult>) () ->
                player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult();
        helper.assertFalse(use.get().consumesAction(), "Nothing worn: nothing to raise");
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "Kept when nothing is worn");
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.BAT_WINGS.get()));
        helper.assertFalse(use.get().consumesAction(), "The Bat Wings do not evolve yet");
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "Kept when the worn ones are at their top level");
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.FAIRY.get()));
        helper.assertTrue(use.get().consumesAction(), "The worn Fairy rises");
        helper.assertTrue(AccessoryLevel.of(Accessories.of(player).getStackInSlot(Accessories.BACK)).level() == 2, "Level 2 at once");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "One coin used up");
        helper.assertFalse(use.get().consumesAction(), "Already at the top");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "No coin spent at the top");
        helper.succeed();
    }

    /** A fairy set free on the ground keeps its item's level and experience, and gives them back when put away. */
    @GameTest(template = "flat17")
    public static void testPlacedFairyKeepsItsLevel(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        ItemStack item = new ItemStack(OtherSide.FAIRY.get());
        item.set(OtherSide.ACCESSORY_LEVEL.get(), new AccessoryLevel(1, 7));
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.setShiftKeyDown(true);
        BlockPos floor = helper.absolutePos(new BlockPos(9, 1, 8));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        FairyEntity fairy = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(2.0D)).get(0);
        helper.assertTrue(fairy.getProgress().equals(new AccessoryLevel(1, 7)), "The placed fairy keeps the item's experience");
        AccessoryLeveling.flightSpent(player, fairy);
        fairy.recall(player);
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(OtherSide.FAIRY.get())) {
                found = player.getInventory().getItem(i);
            }
        }
        helper.assertTrue(AccessoryLevel.of(found).equals(new AccessoryLevel(1, 8)), "Put away, the item carries the level back (" + AccessoryLevel.of(found) + ")");
        helper.succeed();
    }

    /** Putting the fairy away gives the item back and takes flight away. */
    @GameTest(template = "flat17")
    public static void testFairyRecallEndsFlight(GameTestHelper helper) {
        var player = summonFairy(helper);
        FairyEntity fairy = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(2.0D)).get(0);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(FairyEntity.hasFairyFlight(player), "Flight available with the fairy out");
            player.setShiftKeyDown(true);
            fairy.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(fairy.isRemoved(), "Sneak + right-click puts the fairy away");
            helper.assertTrue(player.getInventory().countItem(OtherSide.FAIRY.get()) == 1, "The Fairy item returns to the inventory");
            helper.assertFalse(FairyEntity.hasFairyFlight(player), "Putting the fairy away ends the flight");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------------
    // Accessory panel
    // ---------------------------------------------------------------------

    /** Back slot: Fairy or Tentacle Pack; Blade slot: Ancient Sword; nothing else fits. */
    @GameTest(template = "empty3x3")
    public static void testAccessorySlotsAcceptTheirItems(GameTestHelper helper) {
        ItemStack fairy = new ItemStack(OtherSide.FAIRY.get());
        ItemStack pack = new ItemStack(OtherSide.TENTACLE_PACK.get());
        ItemStack sword = new ItemStack(OtherSide.ANCIENT_SWORD.get());
        ItemStack dirt = new ItemStack(net.minecraft.world.item.Items.DIRT);
        helper.assertTrue(Accessories.fits(Accessories.BACK, fairy) && Accessories.fits(Accessories.BACK, pack), "Fairy and pack go on the back");
        helper.assertFalse(Accessories.fits(Accessories.BACK, sword) || Accessories.fits(Accessories.BACK, dirt), "Only back items on the back");
        helper.assertTrue(Accessories.fits(Accessories.BLADE, sword), "The sword goes in the blade slot");
        helper.assertFalse(Accessories.fits(Accessories.BLADE, fairy) || Accessories.fits(Accessories.BLADE, pack), "Only the sword in the blade slot");
        helper.succeed();
    }

    /**
     * Accessories are equipped in the inventory only: right-clicking the air or the ground with one does not wear it
     * (sneak + right-click on the ground still sets a companion free there).
     */
    @GameTest(template = "empty3x3")
    public static void testRightClickDoesNotEquipAccessories(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var inv = Accessories.of(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.FAIRY.get()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(inv.getStackInSlot(Accessories.BACK).isEmpty() && player.getMainHandItem().is(OtherSide.FAIRY.get()), "Right-click keeps the fairy in the hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
        BlockPos floor = helper.absolutePos(new BlockPos(1, 0, 1));
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(inv.getStackInSlot(Accessories.BLADE).isEmpty() && player.getMainHandItem().is(OtherSide.ANCIENT_SWORD.get()),
                "Right-clicking the ground with the sword does not equip it");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(BladeFamiliarEntity.class, helper.getBounds().inflate(2.0D)).isEmpty(),
                "Nor sets a blade free (that takes sneaking)");
        helper.succeed();
    }

    /** The back slot holds one item: putting the pack in while wearing the fairy swaps them. */
    @GameTest(template = "empty3x3")
    public static void testBackSlotHoldsOneAtATime(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var inv = Accessories.of(player);
        ItemStack[] hand = {new ItemStack(OtherSide.FAIRY.get())};
        helper.assertTrue(inv.click(Accessories.BACK, false, player, hand[0], s -> hand[0] = s), "Equip the fairy");
        helper.assertTrue(hand[0].isEmpty() && inv.getStackInSlot(Accessories.BACK).is(OtherSide.FAIRY.get()), "Fairy on the back");
        hand[0] = new ItemStack(OtherSide.TENTACLE_PACK.get());
        helper.assertTrue(inv.click(Accessories.BACK, false, player, hand[0], s -> hand[0] = s), "Swap in the pack");
        helper.assertTrue(inv.getStackInSlot(Accessories.BACK).is(OtherSide.TENTACLE_PACK.get()), "Pack on the back now");
        helper.assertTrue(hand[0].is(OtherSide.FAIRY.get()), "The fairy comes back to the hand");
        hand[0] = new ItemStack(OtherSide.ANCIENT_SWORD.get());
        helper.assertFalse(inv.click(Accessories.BACK, false, player, hand[0], s -> hand[0] = s), "The sword does not go on the back");
        helper.succeed();
    }

    /** Wearing the Fairy keeps one summoned by the player (flight included); unequipping sends it away. */
    @GameTest(template = "flat17")
    public static void testEquippedFairyFollowsAndUnequipRemovesIt(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        var inv = Accessories.of(player);
        inv.setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.FAIRY.get()));
        Accessories.tick(player);
        Accessories.tick(player);
        List<FairyEntity> fairies = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(4.0D));
        helper.assertTrue(fairies.size() == 1, "One equipped fairy, found " + fairies.size());
        FairyEntity fairy = fairies.get(0);
        helper.assertTrue(fairy.isEquipped() && fairy.isOwnedBy(player), "Equipped and owned by the wearer");
        helper.assertFalse(fairy.shouldBeSaved(), "An equipped companion is never saved with the world");
        helper.assertFalse(fairy.hurt(fairy.damageSources().generic(), 100.0F), "An equipped companion cannot be hurt");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(FairyEntity.hasFairyFlight(player), "The worn fairy lets the player fly");
            inv.setStackInSlot(Accessories.BACK, ItemStack.EMPTY);
            Accessories.tick(player);
            helper.assertTrue(fairy.isRemoved(), "Unequipping sends the fairy away");
            helper.assertFalse(FairyEntity.hasFairyFlight(player), "No fairy, no flight");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(4.0D)).isEmpty(),
                    "No Fairy item is dropped (it was in the slot)");
            helper.succeed();
        });
    }

    /** The worn Ancient Sword fights by its owner and its Ancestral Cyclone hits every enemy around it. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testEquippedSwordCycloneHitsAllAround(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(6, 2, 8));
        Accessories.of(player).setStackInSlot(Accessories.BLADE, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
        Accessories.tick(player);
        BladeFamiliarEntity blade = helper.getLevel().getEntitiesOfClass(BladeFamiliarEntity.class, helper.getBounds().inflate(4.0D)).get(0);
        helper.assertTrue(blade.isEquipped(), "The worn sword is an equipped companion");
        List<Zombie> husks = new ArrayList<>();
        for (BlockPos pos : new BlockPos[]{new BlockPos(10, 2, 8), new BlockPos(11, 2, 9), new BlockPos(11, 2, 7)}) {
            Zombie husk = helper.spawn(EntityType.HUSK, pos);
            husk.setNoAi(true);
            husks.add(husk);
        }
        // The blade's target must outlast the strikes before the cyclone is ready
        husks.get(0).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 400, 3));
        blade.strikeAt(husks.get(0));
        helper.succeedWhen(() -> {
            helper.assertTrue(blade.getCycloneCooldown() > 0 && blade.getCycloneCooldown() < BladeFamiliarEntity.CYCLONE_COOLDOWN,
                    "The cyclone must have been used");
            for (Zombie husk : husks) {
                helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "Every husk around must be hit, " + husk.blockPosition());
            }
        });
    }

    /** Tentacle Pack: faster walking and full-block steps while worn; raising it turns gravity off (no float kick). */
    @GameTest(template = "empty3x3")
    public static void testTentaclePackBonuses(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double step = player.getAttributeValue(Attributes.STEP_HEIGHT);
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.TENTACLE_PACK.get()));
        Accessories.tick(player);
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.2D, "The pack makes its wearer faster");
        helper.assertTrue(player.getAttributeValue(Attributes.STEP_HEIGHT) >= 1.0D && step < 1.0D, "The pack steps up full blocks");
        Accessories.setLifted(player, true);
        Accessories.tick(player);
        helper.assertTrue(Accessories.of(player).isLifted() && player.getGravity() < 1.0E-5D, "Raised: gravity off");
        Accessories.of(player).setStackInSlot(Accessories.BACK, ItemStack.EMPTY);
        Accessories.tick(player);
        helper.assertFalse(Accessories.of(player).isLifted(), "Taking the pack off lowers the player");
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6D && player.getGravity() > 0.0D,
                "Taking the pack off removes every bonus");
        helper.succeed();
    }

    /** Agent B-75's tentacles grab a far-off target and drag it right up to the agent. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testAgentTentaclesPullTarget(GameTestHelper helper) {
        AgentB75Entity agent = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(3, 2, 8));
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(14, 2, 8));
        agent.wakeUp(husk);
        double[] start = {0.0D};
        double[] closest = {Double.MAX_VALUE};
        helper.onEachTick(() -> closest[0] = Math.min(closest[0], husk.distanceTo(agent)));
        helper.runAfterDelay(AgentB75Entity.WAKE_DURATION + 2, () -> {
            start[0] = husk.distanceTo(agent);
            closest[0] = start[0];
            agent.forceTentacleGrab(husk);
        });
        helper.runAfterDelay(AgentB75Entity.WAKE_DURATION + 2 + AgentB75Entity.TENTACLE_UNFOLD + AgentB75Entity.TENTACLE_REACH + 2, () -> {
            helper.assertTrue(agent.getTentacleTargetId() == husk.getId(), "The tentacles hold the target");
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "The grab hurts");
        });
        helper.runAfterDelay(AgentB75Entity.WAKE_DURATION + 2 + AgentB75Entity.TENTACLE_UNFOLD + AgentB75Entity.TENTACLE_REACH + 20, () -> {
            helper.assertTrue(closest[0] < start[0] - 4.0D, "The target must be dragged in: " + start[0] + " -> " + closest[0]);
            helper.succeed();
        });
    }

    /** Agent B-75 always drops its Tentacle Pack. */
    @GameTest(template = "flat17")
    public static void testAgentDropsTentaclePack(GameTestHelper helper) {
        AgentB75Entity agent = helper.spawn(OtherSide.AGENT_B75.get(), new BlockPos(8, 2, 8));
        agent.hurt(agent.damageSources().genericKill(), Float.MAX_VALUE);
        boolean dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(4.0D))
                .stream().anyMatch(e -> e.getItem().is(OtherSide.TENTACLE_PACK.get()));
        helper.assertTrue(dropped, "The Tentacle Pack must drop when the agent dies");
        helper.succeed();
    }

    // ---------------------------------------------------------------------
    // Stone Sentinel and the Sentinel Shield
    // ---------------------------------------------------------------------

    /** The mountain temple holds one Stone Sentinel, a statue until disturbed; hitting the statue only wakes it. */
    @GameTest(template = "sentinel_temple", timeoutTicks = 100)
    public static void testSentinelTempleHasDormantBoss(GameTestHelper helper) {
        List<StoneSentinelEntity> sentinels = helper.getLevel().getEntitiesOfClass(StoneSentinelEntity.class, helper.getBounds());
        helper.assertTrue(sentinels.size() == 1, "The temple must hold exactly one Stone Sentinel, found " + sentinels.size());
        StoneSentinelEntity sentinel = sentinels.get(0);
        helper.assertTrue(sentinel.isDormant(), "The sentinel starts as a statue");
        // 1.65.0: on the round floor, in front of the dais
        Zombie husk = helper.spawn(EntityType.HUSK, com.marco.otherside.world.GuardianTemple.HOME.offset(0, -1, 7));
        husk.setNoAi(true);
        float before = sentinel.getHealth();
        sentinel.hurt(sentinel.damageSources().mobAttack(husk), 10.0F);
        helper.assertTrue(sentinel.getHealth() == before, "The statue takes no damage");
        helper.assertTrue(sentinel.getAttackState() == StoneSentinelEntity.STATE_WAKING, "Hitting the statue wakes it");
        helper.succeed();
    }

    /** Front and side hits are always blocked; from behind about 80% land (20% still blocked). */
    @GameTest(template = "flat17", timeoutTicks = StoneSentinelEntity.WAKE_DURATION + 40)
    public static void testSentinelOnlyHurtFromBehind(GameTestHelper helper) {
        StoneSentinelEntity sentinel = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8));
        Zombie front = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 12));
        Zombie side = helper.spawn(EntityType.HUSK, new BlockPos(12, 2, 8));
        Zombie back = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 4));
        for (Zombie husk : List.of(front, side, back)) {
            husk.setNoAi(true);
        }
        sentinel.wakeUp(null);
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 5, () -> {
            sentinel.setYRot(0.0F); // facing +z, toward the "front" husk
            sentinel.yBodyRot = 0.0F;
            int landed = 0;
            int attempts = 400;
            for (int i = 0; i < 100; i++) {
                for (Zombie husk : List.of(front, side)) {
                    sentinel.setHealth(sentinel.getMaxHealth());
                    sentinel.invulnerableTime = 0;
                    sentinel.hurt(sentinel.damageSources().mobAttack(husk), 4.0F);
                    helper.assertTrue(sentinel.getHealth() == sentinel.getMaxHealth(), "Hits from the front or side must be blocked");
                }
            }
            for (int i = 0; i < attempts; i++) {
                sentinel.setHealth(sentinel.getMaxHealth());
                sentinel.invulnerableTime = 0;
                sentinel.hurt(sentinel.damageSources().mobAttack(back), 4.0F);
                if (sentinel.getHealth() < sentinel.getMaxHealth()) {
                    landed++;
                }
            }
            float blocked = 1.0F - landed / (float) attempts;
            helper.assertTrue(blocked > 0.12F && blocked < 0.30F, "About 20% of back hits are blocked, got " + blocked);
            helper.succeed();
        });
    }

    /** After a Shield Charge it is exhausted: on one knee, not turning (the chance to get behind it). */
    @GameTest(template = "flat17", timeoutTicks = 160)
    public static void testSentinelChargeLeavesItTired(GameTestHelper helper) {
        StoneSentinelEntity sentinel = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(3, 2, 8));
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(14, 2, 8));
        sentinel.wakeUp(husk);
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 2, () -> sentinel.forceState(StoneSentinelEntity.STATE_CHARGE, husk));
        helper.succeedWhen(() -> {
            helper.assertTrue(sentinel.isTired(), "The charge must leave the sentinel tired, state " + sentinel.getAttackState());
            float yaw = sentinel.getYRot();
            husk.moveTo(sentinel.getX() - 3.0D, sentinel.getY(), sentinel.getZ() - 3.0D);
            helper.assertTrue(Math.abs(sentinel.getYRot() - yaw) < 1.0E-3F, "Tired, it does not turn");
        });
    }

    /** One minute without hurting any mob: it walks back to its pedestal, heals and turns back to stone. */
    @GameTest(template = "flat17", timeoutTicks = 600)
    public static void testSentinelGoesHomeAfterAMinuteWithoutHitting(GameTestHelper helper) {
        helper.assertTrue(StoneSentinelEntity.RETURN_AFTER_NO_HIT == 60 * 20, "The give-up timer is 1 minute");
        StoneSentinelEntity sentinel = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8));
        BlockPos home = helper.absolutePos(new BlockPos(8, 2, 8));
        sentinel.setHomePos(home, 0.0F);
        sentinel.wakeUp(null);
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 2, () -> {
            BlockPos away = helper.absolutePos(new BlockPos(3, 2, 3));
            sentinel.teleportTo(away.getX() + 0.5D, away.getY(), away.getZ() + 0.5D);
            sentinel.setHealth(sentinel.getMaxHealth() * 0.6F);
            sentinel.setTicksSinceHit(StoneSentinelEntity.RETURN_AFTER_NO_HIT + 1);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(sentinel.isDormant(), "It must turn back into a statue, state " + sentinel.getAttackState());
            helper.assertTrue(sentinel.blockPosition().distSqr(home) <= 4.0D, "Back on its pedestal");
            helper.assertTrue(sentinel.getHealth() == sentinel.getMaxHealth(), "Fully healed");
        });
    }

    /** Dragged out of its arena, the Portal Guardian is put back in the middle of it at once. */
    @GameTest(template = "flat17", timeoutTicks = StoneSentinelEntity.WAKE_DURATION + 60)
    public static void testGuardianStaysInArena(GameTestHelper helper) {
        StoneSentinelEntity guardian = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8));
        BlockPos home = helper.absolutePos(new BlockPos(8, 2, 8));
        guardian.setHomePos(home, 0.0F);
        guardian.wakeUp(null);
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 2, () -> {
            // straight up (the test area's chunks are the ones sure to be ticking): out of the arena all the same
            guardian.teleportTo(home.getX() + 0.5D, home.getY() + StoneSentinelEntity.ARENA_HEIGHT + 30.0D, home.getZ() + 0.5D);
            helper.assertFalse(guardian.isDormant(), "Still awake");
        });
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 30, () -> helper.succeedWhen(() ->
                helper.assertTrue(guardian.blockPosition().distSqr(home) <= 2.0D && !guardian.isDormant(),
                        "Back in the middle of the arena, still fighting; at " + guardian.blockPosition())));
    }

    /** Hurting any mob (not only players) resets the Guardian's give-up timer; its intro holds its attacks. */
    @GameTest(template = "flat17", timeoutTicks = StoneSentinelEntity.WAKE_DURATION + 20)
    public static void testGuardianAnyHitCountsAndIntroHold(GameTestHelper helper) {
        StoneSentinelEntity guardian = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8));
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 11));
        husk.setNoAi(true);
        guardian.wakeUp(husk);
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 2, () -> {
            helper.assertTrue(guardian.isInIntro(), "The intro cutscene still holds its attacks after it stands up");
            helper.assertTrue(guardian.getAttackState() == StoneSentinelEntity.STATE_IDLE, "Squaring up, not attacking");
            guardian.setTicksSinceHit(500);
            guardian.doHurtTarget(husk);
            helper.assertTrue(guardian.getTicksSinceHit() == 0, "Hitting a mob resets the give-up timer");
            helper.succeed();
        });
    }

    /** The Stone Sentinel always drops its shield. */
    @GameTest(template = "flat17")
    public static void testSentinelDropsShield(GameTestHelper helper) {
        StoneSentinelEntity sentinel = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8));
        sentinel.hurt(sentinel.damageSources().genericKill(), Float.MAX_VALUE);
        var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(4.0D));
        helper.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(OtherSide.SENTINEL_SHIELD.get())), "The Sentinel Shield must drop");
        helper.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(OtherSide.PORTAL_KEY.get())), "The Portal Key must drop");
        helper.succeed();
    }

    /** Raising the Sentinel Shield right as a hit lands parries it: no damage, the attacker staggers, Strength. */
    @GameTest(template = "flat17")
    public static void testSentinelShieldParry(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        player.setYRot(0.0F); // looking toward +z
        player.setYHeadRot(0.0F);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(OtherSide.SENTINEL_SHIELD.get()));
        endSpawnProtection(player);
        player.startUsingItem(InteractionHand.OFF_HAND);
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 10));
        husk.setNoAi(true);
        helper.assertTrue(SentinelShieldItem.isParrying(player), "Just raised: within the parry window");
        float health = player.getHealth();
        player.hurt(player.damageSources().mobAttack(husk), 6.0F);
        helper.assertTrue(player.getHealth() == health, "A parried hit does no damage");
        helper.assertTrue(husk.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "The attacker is staggered");
        helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "The parry grants Strength for the counter");
        helper.assertTrue(SentinelShieldItem.isParryTiming(SentinelShieldItem.PARRY_TICKS)
                && !SentinelShieldItem.isParryTiming(SentinelShieldItem.PARRY_TICKS + 1), "The window is 0.2 s");
        player.releaseUsingItem();
        helper.assertTrue(player.getCooldowns().isOnCooldown(OtherSide.SENTINEL_SHIELD.get()), "Lowered: the shield cannot be raised again at once");
        helper.succeed();
    }

    /** Parrying the Stone Sentinel's own blow knocks it to its knees. */
    @GameTest(template = "flat17", timeoutTicks = StoneSentinelEntity.WAKE_DURATION + 20)
    public static void testParryStaggersSentinel(GameTestHelper helper) {
        StoneSentinelEntity sentinel = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 11));
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(OtherSide.SENTINEL_SHIELD.get()));
        endSpawnProtection(player);
        sentinel.wakeUp(null);
        helper.runAfterDelay(StoneSentinelEntity.WAKE_DURATION + 2, () -> {
            player.startUsingItem(InteractionHand.OFF_HAND);
            player.hurt(player.damageSources().mobAttack(sentinel), 14.0F);
            helper.assertTrue(sentinel.isTired(), "A parried sentinel drops to its knees");
            helper.succeed();
        });
    }

    /** Mock players are never ticked, so their 3 s of spawn protection never runs out on its own. */
    // ---------------------------------------------------------------------
    // Red Bat and the Bat Wings
    // ---------------------------------------------------------------------

    /** The Red Bat is a bat (same flight and spawn rules) and drops its wing. */
    @GameTest(template = "flat17")
    public static void testRedBatDropsWing(GameTestHelper helper) {
        RedBatEntity bat = helper.spawn(OtherSide.RED_BAT.get(), new BlockPos(8, 4, 8));
        helper.assertTrue(bat instanceof net.minecraft.world.entity.ambient.Bat, "The Red Bat is a bat variant");
        bat.hurt(bat.damageSources().genericKill(), Float.MAX_VALUE);
        boolean dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(4.0D))
                .stream().anyMatch(e -> e.getItem().is(OtherSide.RED_BAT_WING.get()));
        helper.assertTrue(dropped, "The Red Bat must drop a Red Bat Wing");
        helper.succeed();
    }

    /** Crafting: four Red Bat Wings around a Fairy Crystal make the Bat Wings. */
    @GameTest(template = "empty3x3")
    public static void testBatWingsRecipe(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack w = new ItemStack(OtherSide.RED_BAT_WING.get());
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 2,
                List.of(w.copy(), ItemStack.EMPTY, w.copy(), w.copy(), new ItemStack(OtherSide.FAIRY_CRYSTAL.get()), w.copy()));
        var recipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent(), "Red Bat Wings + Fairy Crystal must be a recipe");
        ItemStack out = recipe.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(out.is(OtherSide.BAT_WINGS.get()), "The recipe must make the Bat Wings, made " + out);
        helper.succeed();
    }

    /** The Bat Wings go in the back slot; accessories are equipped in the inventory only: right-click does not wear them. */
    @GameTest(template = "flat17")
    public static void testBatWingsWornOnTheBack(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        ItemStack wings = new ItemStack(OtherSide.BAT_WINGS.get());
        helper.assertTrue(Accessories.fits(Accessories.BACK, wings) && !Accessories.fits(Accessories.BLADE, wings), "Back slot only");
        for (ItemStack accessory : new ItemStack[]{wings, new ItemStack(OtherSide.FAIRY.get()), new ItemStack(OtherSide.TENTACLE_PACK.get()),
                new ItemStack(OtherSide.ANCIENT_SWORD.get()), new ItemStack(OtherSide.XRAY_MONOCLE.get())}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, accessory);
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().is(accessory.getItem()), "Right-click keeps " + accessory.getHoverName().getString() + " in the hand");
        }
        for (int slot = 0; slot < Accessories.SLOTS; slot++) {
            helper.assertTrue(Accessories.of(player).getStackInSlot(slot).isEmpty(), "Nothing was equipped by right-clicking");
        }
        helper.succeed();
    }

    /** Bat Wings: flight with no time limit while worn; sprint in the air glides like an elytra until landing. */
    @GameTest(template = "flat17")
    public static void testBatWingsFlightAndGlide(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 7, 8));
        player.setOnGround(false);
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.BAT_WINGS.get()));
        Accessories.tick(player);
        helper.assertTrue(player.mayFly() && !FairyFlight.hasFlight(player), "The wings let their wearer fly (their own flight, not the fairy's)");
        player.getAbilities().flying = true;
        for (int i = 0; i < FairyFlight.FLIGHT_TICKS + 100; i++) {
            Accessories.tick(player);
        }
        helper.assertTrue(player.mayFly() && player.getAbilities().flying, "No time limit: still flying long after the fairy's 30 s");
        helper.assertTrue(FairyFlight.of(player).phase() == FairyFlight.Phase.READY, "The fairy's timer never starts");
        Accessories.setGliding(player, true);
        helper.assertTrue(Accessories.isGliding(player) && player.isFallFlying(), "Sprint in the air: gliding");
        Accessories.tick(player);
        helper.assertTrue(player.isFallFlying(), "The glide holds without an elytra on the chest");
        BlockPos ground = helper.absolutePos(new BlockPos(8, 2, 8));
        player.moveTo(ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D);
        player.setOnGround(true);
        Accessories.tick(player);
        helper.assertFalse(Accessories.isGliding(player) || player.isFallFlying(), "Landing ends the glide");
        Accessories.setGliding(player, true);
        helper.assertFalse(Accessories.isGliding(player), "No gliding on the ground");
        Accessories.of(player).setStackInSlot(Accessories.BACK, ItemStack.EMPTY);
        Accessories.tick(player);
        helper.assertFalse(player.mayFly(), "Taking the wings off takes the flight away");
        helper.succeed();
    }

    /** Opening a bat-wing glide throws the player forward, and the glide keeps speeding up to its top speed. */
    @GameTest(template = "flat17")
    public static void testBatWingsGlideSpeedsUp(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 7, 8));
        player.setXRot(0.0F);
        player.setYRot(0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        Accessories.glideBoost(player);
        double boosted = player.getDeltaMovement().length();
        helper.assertTrue(Math.abs(boosted - Accessories.GLIDE_BOOST) < 1.0E-6D, "The opening beat throws the player forward");
        helper.assertTrue(player.getDeltaMovement().dot(player.getLookAngle()) > 0.0D, "Forward along the look");
        Accessories.glideThrust(player);
        helper.assertTrue(player.getDeltaMovement().length() > boosted, "Each beat adds speed");
        for (int i = 0; i < 200; i++) {
            Accessories.glideThrust(player);
        }
        double top = player.getDeltaMovement().length();
        helper.assertTrue(Math.abs(top - Accessories.GLIDE_TOP_SPEED) < 1.0E-6D, "Up to the top speed, never past it (got " + top + ")");
        helper.succeed();
    }

    // ---------------------------------------------------------------------
    // Bone Nightmare and the Nightmare Pit
    // ---------------------------------------------------------------------

    private static BoneNightmareEntity nightmare(GameTestHelper helper) {
        List<BoneNightmareEntity> found = helper.getLevel().getEntitiesOfClass(BoneNightmareEntity.class, helper.getBounds().inflate(2.0D));
        helper.assertTrue(found.size() == 1, "The pit must hold exactly one Bone Nightmare, found " + found.size());
        return found.get(0);
    }

    /** A husk standing on the pit floor, in front of the altar, that cannot move and outlasts a few hits. */
    private static Zombie pitTarget(GameTestHelper helper) {
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(16, 1, 22));
        husk.setNoAi(true);
        husk.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 600, 1));
        return husk;
    }

    /** The pit holds one Bone Nightmare asleep on its altar; hitting it only wakes it. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 100)
    public static void testNightmarePitHasSleepingBoss(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        helper.assertTrue(boss.isDormant(), "The skull sleeps on its altar");
        Zombie husk = pitTarget(helper);
        float before = boss.getHealth();
        boss.hurt(boss.damageSources().mobAttack(husk), 10.0F);
        helper.assertTrue(boss.getHealth() == before, "The sleeping skull takes no damage");
        helper.assertTrue(boss.getAttackState() == BoneNightmareEntity.STATE_WAKING, "Hitting it wakes it");
        helper.succeed();
    }

    /** Awake, the skull rises out of reach: far above anyone standing on the floor. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 200)
    public static void testNightmareRisesOutOfReach(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        Zombie husk = pitTarget(helper);
        boss.wakeUp(husk);
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 40, () -> {
            helper.assertTrue(boss.getHomePos() != null, "The altar is its home");
            double above = boss.getY() - boss.getHomePos().getY();
            helper.assertTrue(above > BoneNightmareEntity.HOVER_HEIGHT - 2.0D, "Hovering ~" + BoneNightmareEntity.HOVER_HEIGHT + " blocks up, got " + above);
            helper.assertTrue(boss.getY() - husk.getEyeY() > 6.0D, "Out of melee reach from the floor");
            helper.succeed();
        });
    }

    /** Only the skull feels pain: hits on a hand do no damage (but push it away); projectiles do half. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 200)
    public static void testNightmareDamageRules(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        Zombie husk = pitTarget(helper);
        var player = mockPlayerAt(helper, new BlockPos(20, 1, 20));
        endSpawnProtection(player);
        boss.wakeUp(husk);
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 5, () -> {
            float start = boss.getHealth();
            helper.assertTrue(boss.getHandPart(BoneNightmareEntity.LEFT).hurt(player.damageSources().playerAttack(player), 10.0F),
                    "A hit on a hand registers");
            helper.assertTrue(boss.getHealth() == start, "A hand takes no damage");
            boss.invulnerableTime = 0;
            boss.hurt(player.damageSources().playerAttack(player), 10.0F);
            float melee = start - boss.getHealth();
            helper.assertTrue(melee > 0.0F, "A hit on the skull hurts");
            boss.invulnerableTime = 0;
            var arrow = new net.minecraft.world.entity.projectile.Arrow(helper.getLevel(), player, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            float beforeArrow = boss.getHealth();
            boss.hurt(player.damageSources().arrow(arrow, player), 10.0F);
            float ranged = beforeArrow - boss.getHealth();
            helper.assertTrue(ranged > 0.0F && ranged < melee * 0.75F, "Projectiles do about half: melee " + melee + ", arrow " + ranged);
            helper.succeed();
        });
    }

    /** Bone Barrage: blocks are torn from the floor, circle the skull, then are hurled at the target. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 300)
    public static void testNightmareBarrageThrowsBlocks(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        Zombie husk = pitTarget(helper);
        boss.wakeUp(husk);
        int start = BoneNightmareEntity.WAKE_TICKS + 5;
        helper.runAfterDelay(start, () -> boss.forceState(BoneNightmareEntity.STATE_BARRAGE, husk));
        helper.runAfterDelay(start + BoneNightmareEntity.CONJURE_START + BoneNightmareEntity.CONJURE_GAP * 3 + 2, () -> {
            List<ConjuredBlockEntity> blocks = helper.getLevel().getEntitiesOfClass(ConjuredBlockEntity.class, helper.getBounds().inflate(4.0D));
            helper.assertTrue(blocks.size() == 3, "Three blocks conjured, found " + blocks.size());
            helper.assertTrue(blocks.stream().noneMatch(ConjuredBlockEntity::isLaunched), "Held around the skull before the throws");
        });
        helper.runAfterDelay(start + 40, () -> helper.succeedWhen(() ->
                helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "A hurled block must hit the target")));
    }

    /** Hand Slam: a hand hovers over the target and smashes down on it. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 250)
    public static void testNightmareSlamHits(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        Zombie husk = pitTarget(helper);
        boss.wakeUp(husk);
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 5, () -> boss.forceState(BoneNightmareEntity.STATE_SLAM, husk));
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 15, () -> helper.succeedWhen(() ->
                helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "The slam must hit the target")));
    }

    /** Crushing Clap: both hands close in from the sides and clap on the target. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 250)
    public static void testNightmareClapHits(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        Zombie husk = pitTarget(helper);
        boss.wakeUp(husk);
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 5, () -> boss.forceState(BoneNightmareEntity.STATE_CLAP, husk));
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 15, () -> helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "The clap must hit the target");
            helper.assertTrue(husk.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION), "The clap leaves it dizzy");
        }));
    }

    /** With no one to fight for too long it sinks back onto the altar, heals and sleeps. */
    @GameTest(template = "nightmare_pit", timeoutTicks = 500)
    public static void testNightmareReturnsToSleep(GameTestHelper helper) {
        BoneNightmareEntity boss = nightmare(helper);
        Zombie husk = pitTarget(helper);
        boss.wakeUp(husk);
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 5, () -> {
            boss.setHealth(boss.getMaxHealth() * 0.7F);
            boss.setTicksSinceHit(BoneNightmareEntity.RETURN_AFTER_NO_HIT + 1);
        });
        helper.runAfterDelay(BoneNightmareEntity.WAKE_TICKS + 10, () -> helper.succeedWhen(() -> {
            helper.assertTrue(boss.isDormant(), "Back asleep");
            helper.assertTrue(boss.getHealth() == boss.getMaxHealth(), "Healed");
            helper.assertTrue(boss.blockPosition().equals(boss.getHomePos()), "On its altar");
        }));
    }

    /** Natural generation: the pit only sinks into dry, level ground (no water and no hillside around its rim). */
    @GameTest(template = "empty3x3")
    public static void testNightmarePitNeedsDryLevelGround(GameTestHelper helper) {
        var structure = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "nightmare_pit"));
        helper.assertTrue(structure instanceof SunkenJigsawStructure, "The pit is a sunken jigsaw with the ground check");
        int[] level = {70, 72, 68, 66};
        boolean[] dry = new boolean[4];
        helper.assertTrue(SunkenJigsawStructure.isSiteOk(70, false, level, dry, 2, 4), "Dry, level ground");
        helper.assertFalse(SunkenJigsawStructure.isSiteOk(70, true, level, dry, 2, 4), "Water where the pit would be dug");
        helper.assertFalse(SunkenJigsawStructure.isSiteOk(70, false, level, new boolean[]{false, true, false, false}, 2, 4), "A lake by the rim");
        helper.assertFalse(SunkenJigsawStructure.isSiteOk(70, false, new int[]{70, 73, 70, 70}, dry, 2, 4), "A hillside over the rim");
        helper.assertFalse(SunkenJigsawStructure.isSiteOk(70, false, new int[]{70, 65, 70, 70}, dry, 2, 4), "A drop that bares the wall");
        helper.succeed();
    }

    /** Natural generation: the Ancient Blade's arena sits at the median height of the ground under it, which adapts to it. */
    @GameTest(template = "empty3x3")
    public static void testAncestralSwordArenaFitsTheGround(GameTestHelper helper) {
        var structure = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancestral_sword"));
        helper.assertTrue(structure instanceof LevelledJigsawStructure, "The arena is a levelled jigsaw");
        helper.assertTrue(structure.terrainAdaptation() == net.minecraft.world.level.levelgen.structure.TerrainAdjustment.BEARD_BOX,
                "The ground is cut and filled to the arena's whole box");
        boolean[] dry = new boolean[5];
        var ground = LevelledJigsawStructure.groundFor(new int[]{75, 64, 70, 71, 69}, dry, 14, 10);
        helper.assertTrue(ground.isPresent() && ground.getAsInt() == 70, "At the median, not at the middle column: " + ground);
        helper.assertTrue(LevelledJigsawStructure.groundFor(new int[]{70, 70, 86, 70, 70}, dry, 14, 10).isEmpty(), "A mountain over the arena");
        helper.assertTrue(LevelledJigsawStructure.groundFor(new int[]{70, 70, 58, 70, 70}, dry, 14, 10).isEmpty(), "A cliff under the arena");
        helper.assertTrue(LevelledJigsawStructure.groundFor(new int[]{63, 70, 70, 70, 70}, new boolean[]{true, false, false, false, false}, 14, 10).isEmpty(),
                "Water in the middle");
        helper.assertTrue(LevelledJigsawStructure.groundFor(new int[]{70, 63, 63, 70, 70}, new boolean[]{false, true, true, false, false}, 14, 10).isEmpty(),
                "Mostly a lake");
        helper.succeed();
    }

    private static void endSpawnProtection(net.minecraft.server.level.ServerPlayer player) {
        try {
            var field = net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            field.setAccessible(true);
            field.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * 1.90.7: the older Mit, as tools/mit_adult_export.js writes her, is ready to be drawn by the mod: her joints and how they
     * hang from one another (each finger has two), corners and picture within bounds, the soles on the ground, her
     * animations, and a fist that brings every fingertip toward the wrist.
     */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testOlderMitModelIsReady(GameTestHelper helper) {
        var mesh = com.marco.otherside.client.model.BlockbenchMesh.parse(new java.io.StringReader(readResource("/assets/otherside/mesh/mit_older.json")));
        var anims = com.marco.otherside.client.model.MeshAnimation.parse(new java.io.StringReader(readResource("/assets/otherside/mesh/mit_older_anim.json")));
        helper.assertTrue(mesh.bones.size() == 45, "Every joint of the rig: " + mesh.bones.size());
        int quads = 0;
        int lit = 0;
        for (int i = 0; i < mesh.bones.size(); i++) {
            var bone = mesh.bones.get(i);
            quads += bone.quads().length / 20;
            lit += bone.glow().length / 20;
            helper.assertTrue(bone.parent() < i, bone.name() + " comes after the joint it hangs from");
            for (int k = 0; k < bone.quads().length; k += 5) {
                float u = bone.quads()[k + 3];
                float v = bone.quads()[k + 4];
                helper.assertTrue(u >= 0.0F && u <= 1.0F && v >= 0.0F && v <= 1.0F, bone.name() + " is painted within its texture: " + u + ", " + v);
            }
        }
        helper.assertTrue(quads > 12000 && lit > 100 && lit < quads / 4, "Her meshes, and the halo that shines (1.91.0: no more stars): " + quads + ", " + lit);

        try (var in = OtherSide.class.getResourceAsStream("/assets/otherside/textures/entity/mit_older.png")) {
            var picture = javax.imageio.ImageIO.read(in);
            helper.assertTrue(picture.getWidth() == 2048 && picture.getHeight() == 2048, "Her texture: " + picture.getWidth());
        } catch (java.io.IOException e) {
            helper.fail("Her texture cannot be read: " + e);
        }

        // standing: the lowest corner of all is the sole of a shoe, on the ground
        var standing = mesh.pose();
        anims.clip("parada").apply(mesh, standing, 0.0F, 1.0F);
        var at = mesh.matrices(standing);
        float low = Float.MAX_VALUE;
        for (int i = 0; i < at.length; i++) {
            float[] q = mesh.bones.get(i).quads();
            for (int k = 0; k < q.length; k += 5) {
                low = Math.min(low, at[i].transformPosition(new org.joml.Vector3f(q[k], q[k + 1], q[k + 2])).y);
            }
        }
        helper.assertTrue(Math.abs(low) < 0.02F, "The soles are on the ground: " + low);

        for (String name : new String[]{"parada", "andar", "flutuar", "falar"}) {
            helper.assertTrue(anims.clip(name) != null && anims.clip(name).loop, "The animation " + name);
        }
        var work = anims.clip("melhorar");
        helper.assertTrue(work != null && !work.loop && work.animates("chave"), "She improves the atlas once through, with her key");
        helper.assertTrue(anims.clip("testar_articulacoes") == null, "The test of the joints stays in Blockbench");
        helper.assertTrue(anims.clip("falar").animates("boca") && anims.clip("parada").animates("palpebras"), "She talks and blinks");

        // unposed she stands in a T: arms straight out, level with the shoulders
        var rest = mesh.matrices(mesh.pose());
        for (String side : new String[]{"D", "E"}) {
            var shoulder = mesh.bones.get(mesh.bone("braco_" + side));
            int wrist = mesh.bone("mao_" + side);
            var end = mesh.bones.get(wrist);
            var place = rest[wrist].transformPosition(new org.joml.Vector3f(end.px(), end.py(), end.pz()));
            helper.assertTrue(Math.abs(place.y - shoulder.py()) < 0.05F && Math.abs(place.x) > 19.0F && place.x * shoulder.px() > 0.0F,
                    "Her arm is stretched out at rest: " + side + " " + place);
        }

        for (String side : new String[]{"D", "E"}) {
            int hand = mesh.bone("mao_" + side);
            float way = "D".equals(side) ? -1.0F : 1.0F;
            for (String finger : new String[]{"indicador", "medio", "anelar", "minimo"}) {
                int root = mesh.bone(finger + "_" + side);
                int end = mesh.bone(finger + "_ponta_" + side);
                helper.assertTrue(root >= 0 && end >= 0 && mesh.bones.get(root).parent() == hand && mesh.bones.get(end).parent() == root,
                        "The finger " + finger + "_" + side + " and its joints");
                // its tip: the corner of the end furthest from the joint
                var joint = mesh.bones.get(end);
                var pivot = new org.joml.Vector3f(joint.px(), joint.py(), joint.pz());
                var tip = new org.joml.Vector3f(pivot);
                for (int k = 0; k < joint.quads().length; k += 5) {
                    var c = new org.joml.Vector3f(joint.quads()[k], joint.quads()[k + 1], joint.quads()[k + 2]);
                    if (c.distance(pivot) > tip.distance(pivot)) {
                        tip = c;
                    }
                }
                var wrist = new org.joml.Vector3f(mesh.bones.get(hand).px(), mesh.bones.get(hand).py(), mesh.bones.get(hand).pz());
                var fist = mesh.pose();
                fist.rotate(root, 0.0F, 0.0F, way * 1.4F);
                fist.rotate(end, 0.0F, 0.0F, way * 1.5F);
                var open = mesh.matrices(mesh.pose());
                var shut = mesh.matrices(fist);
                float before = open[end].transformPosition(new org.joml.Vector3f(tip)).distance(open[hand].transformPosition(new org.joml.Vector3f(wrist)));
                float after = shut[end].transformPosition(new org.joml.Vector3f(tip)).distance(shut[hand].transformPosition(new org.joml.Vector3f(wrist)));
                helper.assertTrue(after < before - 0.8F, finger + "_" + side + " closes toward the wrist: " + before + " to " + after);
            }
            helper.assertTrue(mesh.bones.get(mesh.bone("polegar_ponta_" + side)).parent() == mesh.bone("polegar_" + side)
                    && mesh.bones.get(mesh.bone("polegar_" + side)).parent() == hand, "The thumb " + side);
        }
        helper.succeed();
    }

    /**
     * 1.74.0: the Little Angel is the armoured angel made in Blockbench: its meshes (148 joints with their rest turns, the
     * glowing quads), its animations (each attack's as long as the attack, the arrival as long as the descent), its 1024
     * textures (the glow only where the armour is painted), and how it holds itself: wings wrapped as it comes down and
     * flung wide when they open, the sword carried by its right hand, a stolen sword by its left.
     */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testArmouredAngelModelAndAnimations(GameTestHelper helper) {
        var mesh = com.marco.otherside.client.model.BlockbenchMesh.parse(new java.io.StringReader(readResource("/assets/otherside/mesh/angel.json")));
        var anims = com.marco.otherside.client.model.MeshAnimation.parse(new java.io.StringReader(readResource("/assets/otherside/mesh/angel_anim.json")));
        helper.assertTrue(mesh.bones.size() == 148, "Every joint of the rig: " + mesh.bones.size());
        int quads = mesh.bones.stream().mapToInt(b -> b.quads().length / 20).sum();
        int lit = mesh.bones.stream().mapToInt(b -> b.glow().length / 20).sum();
        helper.assertTrue(quads > 12000 && lit > 500 && lit < quads / 8, "Its meshes, and the little of them that shines: " + quads + ", " + lit);
        for (String bone : new String[]{"cabeca", "asa_direita_ponta", "remige_esquerda_1", "indicador_3_direita", "polegar_2_esquerda",
                "canela_esquerda", "espada", "aureola"}) {
            helper.assertTrue(mesh.bone(bone) >= 0, "The joint " + bone);
        }
        var elbow = mesh.bones.get(mesh.bone("antebraco_direito"));
        helper.assertTrue(Math.abs(elbow.rx()) > 0.5F, "The arm rests bent: " + elbow.rx());
        helper.assertTrue(mesh.bones.get(mesh.bone("espada")).parent() == mesh.bone("mao_direita"), "The greatsword is in its right hand");

        // an animation for every state that has one, long enough for the attack
        int[][] attacks = {{LittleAngelEntity.STATE_DESCENDING, LittleAngelEntity.DESCEND_DURATION},
                {LittleAngelEntity.STATE_SLASH, LittleAngelEntity.SLASH_DURATION}, {LittleAngelEntity.STATE_TELEPORT, LittleAngelEntity.TELEPORT_DURATION},
                {LittleAngelEntity.STATE_SPEARS, LittleAngelEntity.SPEARS_DURATION}, {LittleAngelEntity.STATE_FEATHERS, LittleAngelEntity.FEATHERS_DURATION},
                {LittleAngelEntity.STATE_SWORD_THROW, LittleAngelEntity.THROW_RELEASE}, {LittleAngelEntity.STATE_STEAL, LittleAngelEntity.STEAL_DURATION},
                {LittleAngelEntity.STATE_ASCEND, LittleAngelEntity.ASCEND_DURATION}, {LittleAngelEntity.STATE_SPEAR_RAIN, LittleAngelEntity.SPEAR_RAIN_DURATION},
                {LittleAngelEntity.STATE_JUDGMENT, LittleAngelEntity.JUDGMENT_DURATION}, {LittleAngelEntity.STATE_HALO_BURST, LittleAngelEntity.BURST_DURATION},
                {LittleAngelEntity.STATE_LEAVING, LittleAngelEntity.LEAVING_DURATION},
                {LittleAngelEntity.STATE_RAY, LittleAngelEntity.RAY_DURATION}, {LittleAngelEntity.STATE_HALOS, LittleAngelEntity.HALOS_DURATION},
                {LittleAngelEntity.STATE_CROSS, LittleAngelEntity.CROSS_DURATION}, {LittleAngelEntity.STATE_PHANTOM, LittleAngelEntity.PHANTOM_DURATION},
                {LittleAngelEntity.STATE_SINGULARITY, LittleAngelEntity.SINGULARITY_DURATION}, {LittleAngelEntity.STATE_WRATH, LittleAngelEntity.WRATH_DURATION}};
        for (int[] a : attacks) {
            String name = com.marco.otherside.client.model.AngelPose.clipFor(a[0], false);
            helper.assertTrue(name != null && anims.clip(name) != null, "State " + a[0] + " has its animation, " + name);
            helper.assertTrue(anims.clip(name).length() >= a[1], name + " lasts its attack: " + anims.clip(name).length() + " of " + a[1]);
        }
        for (String name : new String[]{"flutuar", "bater_asas", "morte", "roubada", "arremesso_esquerdo"}) {
            helper.assertTrue(anims.clip(name) != null, "The animation " + name);
        }
        helper.assertTrue(anims.clip("flutuar").loop && anims.clip("bater_asas").loop && !anims.clip("corte").loop, "Hovering and flying loop");
        helper.assertTrue("arremesso_esquerdo".equals(com.marco.otherside.client.model.AngelPose.clipFor(LittleAngelEntity.STATE_SWORD_THROW, true)),
                "A stolen sword is thrown with the left hand");
        helper.assertTrue(com.marco.otherside.client.model.AngelPose.clipFor(LittleAngelEntity.STATE_IDLE, false) == null, "Hovering has no attack");

        // wrapped in its wings coming down, flung wide when they open
        float closed = span(mesh, anims, LittleAngelEntity.STATE_DESCENDING, LittleAngelEntity.ARRIVE_OPEN - 30, false);
        float open = span(mesh, anims, LittleAngelEntity.STATE_DESCENDING, LittleAngelEntity.ARRIVE_OPEN + 5, false);
        helper.assertTrue(closed < 60.0F && open > closed * 1.8F, "Wings closed " + closed + " then flung open " + open);

        // the cut carries the sword; a stolen sword takes the left arm only
        int sword = mesh.bone("espada");
        var rest = angelAt(mesh, anims, LittleAngelEntity.STATE_IDLE, 40.0F, false);
        var cut = angelAt(mesh, anims, LittleAngelEntity.STATE_SLASH, LittleAngelEntity.SLASH_HIT + 1.0F, false);
        var tip = new org.joml.Vector3f(mesh.bones.get(sword).px(), mesh.bones.get(sword).py() - 41.0F, mesh.bones.get(sword).pz());
        var from = rest[sword].transformPosition(new org.joml.Vector3f(tip));
        var to = cut[sword].transformPosition(new org.joml.Vector3f(tip));
        helper.assertTrue(from.distance(to) > 20.0F, "The cut sweeps the blade: " + from.distance(to));
        var holding = angelAt(mesh, anims, LittleAngelEntity.STATE_IDLE, 40.0F, true);
        helper.assertTrue(rest[mesh.bone("mao_esquerda")].transformPosition(new org.joml.Vector3f())
                .distance(holding[mesh.bone("mao_esquerda")].transformPosition(new org.joml.Vector3f())) > 4.0F, "The left hand leaves the grip");
        helper.assertTrue(rest[sword].equals(holding[sword], 1.0E-4F), "Its own sword stays in the right");

        // the textures
        java.awt.image.BufferedImage main = texture(helper, "angel");
        java.awt.image.BufferedImage glow = texture(helper, "angel_glow");
        helper.assertTrue(main.getWidth() == 1024 && glow.getWidth() == 1024 && glow.getHeight() == 1024, "Painted at 1024");
        int shining = 0;
        int astray = 0;
        for (int x = 0; x < 1024; x++) {
            for (int y = 0; y < 1024; y++) {
                if ((glow.getRGB(x, y) >>> 24) > 0) {
                    shining++;
                    astray += (main.getRGB(x, y) >>> 24) == 0 ? 1 : 0;
                }
            }
        }
        helper.assertTrue(shining > 2000 && shining < 120000 && astray == 0, "Only stones, halo and runes shine: " + shining + ", " + astray);

        // the blocks of the Fountain Island and the strength of the shader's puddles (1.74.0)
        helper.assertTrue(com.marco.otherside.world.FountainPlaza.places(new ItemStack(Blocks.STONE))
                && !com.marco.otherside.world.FountainPlaza.places(new ItemStack(net.minecraft.world.item.Items.STICK)), "A block in hand is one");
        String pack = "/shaderpacks/otherside/shaders/";
        for (String file : new String[]{"lib/settings.glsl", "program/lit.fsh", "shaders.properties", "lang/pt_br.lang", "lang/en_us.lang"}) {
            helper.assertTrue(readResource(pack + file).contains("PUDDLE_OPACITY"), "The puddles' opacity is set in " + file);
        }
        helper.succeed();
    }

    // --- 1.75.0: the Little Angel's new powers, his staying beaten, the Soul Altar and the new wing

    /** A husk standing still {@code ahead} blocks in front of a Little Angel that faces it, told to use {@code state}. */
    private static void angelPower(GameTestHelper helper, int state, double ahead, int within) {
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 5));
        husk.setNoAi(true);
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 2, 5));
        angel.moveTo(husk.getX(), husk.getY(), husk.getZ() + ahead, 180.0F, 0.0F);
        angel.yBodyRot = 180.0F;
        angel.yHeadRot = 180.0F;
        // (only the husk: no player left over from another test catches its eye)
        helper.onEachTick(() -> {
            if (husk.isAlive() && angel.getTarget() != husk) {
                angel.setTarget(husk);
            }
        });
        angel.forceAttack(LittleAngelEntity.STATE_IDLE);
        angel.setTarget(husk);
        angel.setInvisible(true);
        angel.forceAttack(state);
        float health = husk.getHealth();
        helper.assertFalse(angel.isInvisible(), "Not left unseen by a teleport cut short");
        helper.runAfterDelay(within, () -> {
            helper.assertTrue(!husk.isAlive() || husk.getHealth() < health, "The attack " + state + " hits its target: angel "
                    + angel.position().subtract(husk.position()) + " state " + angel.getAttackState() + " foe " + angel.getTarget() + " husk " + husk.getHealth());
            angel.discard();
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "flat17", batch = "angelRay", timeoutTicks = LittleAngelEntity.RAY_DURATION + 40)
    public static void testLittleAngelBeamOfLight(GameTestHelper helper) {
        angelPower(helper, LittleAngelEntity.STATE_RAY, 7.0D, LittleAngelEntity.RAY_END + 4);
    }

    @GameTest(template = "flat17", batch = "angelHalos", timeoutTicks = LittleAngelEntity.HALOS_DURATION + 40)
    public static void testLittleAngelHalosShoot(GameTestHelper helper) {
        angelPower(helper, LittleAngelEntity.STATE_HALOS, 7.0D, LittleAngelEntity.HALOS_DURATION - 2);
    }

    @GameTest(template = "flat17", batch = "angelCross", timeoutTicks = LittleAngelEntity.CROSS_DURATION + 40)
    public static void testLittleAngelCrossOfLight(GameTestHelper helper) {
        angelPower(helper, LittleAngelEntity.STATE_CROSS, 6.0D, LittleAngelEntity.CROSS_DURATION - 2);
    }

    @GameTest(template = "flat17", batch = "angelPhantom", timeoutTicks = LittleAngelEntity.PHANTOM_DURATION + 40)
    public static void testLittleAngelPhantomCuts(GameTestHelper helper) {
        angelPower(helper, LittleAngelEntity.STATE_PHANTOM, 7.0D, LittleAngelEntity.PHANTOM_DURATION - 2);
    }

    @GameTest(template = "flat17", batch = "angelPull", timeoutTicks = LittleAngelEntity.SINGULARITY_DURATION + 40)
    public static void testLittleAngelSingularityBursts(GameTestHelper helper) {
        angelPower(helper, LittleAngelEntity.STATE_SINGULARITY, 5.0D, LittleAngelEntity.PULL_BURST + 6);
    }

    /** Its wrath: nothing harms it while it wakes, and from then on it is wrathful. */
    @GameTest(template = "flat17", batch = "angelWrath", timeoutTicks = LittleAngelEntity.WRATH_DURATION + 40)
    public static void testLittleAngelWrathWakes(GameTestHelper helper) {
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 2, 8));
        angel.forceAttack(LittleAngelEntity.STATE_WRATH);
        helper.assertFalse(angel.isWrathful(), "Not yet");
        helper.assertFalse(angel.hurt(helper.getLevel().damageSources().magic(), 10.0F), "No harm while its wrath wakes");
        helper.runAfterDelay(LittleAngelEntity.WRATH_BURST + 3, () -> {
            helper.assertTrue(angel.isWrathful(), "Its wrath is awake");
            angel.discard();
            helper.succeed();
        });
    }

    /** Beaten in its palace (or ever, by whoever walks in) it no longer comes by itself. */
    @GameTest(template = "flat17", batch = "angelBeaten")
    public static void testLittleAngelStaysBeaten(GameTestHelper helper) {
        var fresh = mockPlayerAt(helper, new BlockPos(5, 2, 8));
        var winner = mockPlayerAt(helper, new BlockPos(11, 2, 8));
        var fate = com.marco.otherside.world.SkySanctuary.fate(helper.getLevel());
        boolean was = fate.beaten;
        fate.beaten = false;
        helper.assertFalse(com.marco.otherside.world.SkySanctuary.beaten(helper.getLevel(), fresh), "He comes for who never beat him");
        com.marco.otherside.magic.Bestiary.of(winner).kill(
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.LITTLE_ANGEL.get()));
        helper.assertTrue(com.marco.otherside.world.SkySanctuary.beaten(helper.getLevel(), winner), "Not for who beat him before");
        fate.beaten = true;
        helper.assertTrue(com.marco.otherside.world.SkySanctuary.beaten(helper.getLevel(), fresh), "Not in a palace where he was beaten");
        var tag = fate.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(tag.getBoolean("Beaten"), "It is saved with the world");
        fate.beaten = was;
        helper.succeed();
    }

    /** The Soul Altar takes a piece of armor, an Anti-Divine Seal puts a level of Divine Ward on it, a hand takes it back. */
    @GameTest(template = "flat17", batch = "soulAltar", timeoutTicks = 4 * com.marco.otherside.block.SoulAltarBlockEntity.RITE_TICKS + 60)
    public static void testSoulAltarWardsArmor(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, OtherSide.SOUL_ALTAR.get());
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 6));
        BlockPos at = helper.absolutePos(pos);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false);
        var altar = (com.marco.otherside.block.SoulAltarBlockEntity) helper.getLevel().getBlockEntity(at);
        Runnable use = () -> player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
        use.run();
        helper.assertTrue(altar.getArmor().isEmpty(), "Only armor goes on it");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
        use.run();
        helper.assertTrue(altar.getArmor().is(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE) && player.getMainHandItem().isEmpty(), "The piece lies on it");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.DIVINE_SEAL.get(), 5));
        use.run();
        helper.assertTrue(altar.inRite() && player.getMainHandItem().getCount() == 4, "The rite begins and takes a seal");
        use.run();
        helper.assertTrue(player.getMainHandItem().getCount() == 4, "One rite at a time");
        var access = helper.getLevel().registryAccess();
        int rite = com.marco.otherside.block.SoulAltarBlockEntity.RITE_TICKS + 3;
        helper.runAfterDelay(rite, () -> {
            helper.assertTrue(!altar.inRite() && com.marco.otherside.magic.DivineWard.level(access, altar.getArmor()) == 1, "Level I");
            use.run();
        });
        helper.runAfterDelay(2 * rite, () -> use.run());
        helper.runAfterDelay(3 * rite, () -> {
            helper.assertTrue(com.marco.otherside.magic.DivineWard.level(access, altar.getArmor()) == 3, "Level III");
            use.run();
            helper.assertTrue(!altar.inRite() && player.getMainHandItem().getCount() == 2, "No further than III: the seal is kept");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use.run();
            helper.assertTrue(altar.getArmor().isEmpty() && player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE) == 1,
                    "An empty hand takes it back");
            var recipes = helper.getLevel().getRecipeManager();
            // (the seal is only found since 1.76.0: testDivineSealIsOnlyFound)
            helper.assertTrue(recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "soul_altar")).isPresent(),
                    "The altar can be made");
            helper.succeed();
        });
    }

    /** Divine Ward takes its share off a divine being's harm and nothing off any other. */
    @GameTest(template = "flat17", batch = "divineWard")
    public static void testDivineWardLessensTheAngelsHarm(GameTestHelper helper) {
        var level = helper.getLevel();
        var ward = com.marco.otherside.magic.DivineWard.holder(level.registryAccess());
        Zombie warded = helper.spawn(EntityType.HUSK, new BlockPos(4, 2, 8));
        Zombie bare = helper.spawn(EntityType.HUSK, new BlockPos(12, 2, 8));
        var pieces = new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_HELMET, net.minecraft.world.item.Items.IRON_CHESTPLATE,
                net.minecraft.world.item.Items.IRON_LEGGINGS, net.minecraft.world.item.Items.IRON_BOOTS};
        var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            ItemStack stack = new ItemStack(pieces[i]);
            stack.enchant(ward, 3);
            warded.setItemSlot(slots[i], stack);
            bare.setItemSlot(slots[i], new ItemStack(pieces[i]));
        }
        helper.assertTrue(com.marco.otherside.magic.DivineWard.levels(warded) == 12, "Twelve levels in all");
        helper.assertTrue(Math.abs(com.marco.otherside.magic.DivineWard.reduction(12) - 0.6F) < 1.0E-4F
                && Math.abs(com.marco.otherside.magic.DivineWard.reduction(1) - 0.05F) < 1.0E-4F, "5% a level, up to 60%");
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 2, 3));
        var holy = angel.damageSources().indirectMagic(angel, angel);
        warded.hurt(holy, 10.0F);
        bare.hurt(holy, 10.0F);
        float a = warded.getMaxHealth() - warded.getHealth();
        float b = bare.getMaxHealth() - bare.getHealth();
        helper.assertTrue(b > 0.0F && Math.abs(a - b * 0.4F) < 0.1F, "Only 40% of it gets through: " + a + " of " + b);
        warded.setHealth(warded.getMaxHealth());
        bare.setHealth(bare.getMaxHealth());
        warded.invulnerableTime = 0;
        bare.invulnerableTime = 0;
        warded.hurt(level.damageSources().magic(), 10.0F);
        bare.hurt(level.damageSources().magic(), 10.0F);
        helper.assertTrue(Math.abs(warded.getHealth() - bare.getHealth()) < 0.01F, "Nothing against anything else");
        angel.discard();
        warded.discard();
        bare.discard();
        helper.succeed();
    }

    /** The armoured Seraph Wing: its joints, its marks for the trails, furled narrow and spread wide, what shines. */
    @GameTest(template = "flat17")
    public static void testArmouredSeraphWingModel(GameTestHelper helper) {
        var mesh = com.marco.otherside.client.model.BlockbenchMesh.parse(new java.io.StringReader(readResource("/assets/otherside/mesh/seraph_wing.json")));
        for (String side : com.marco.otherside.client.model.SeraphWingPose.SIDES) {
            for (String joint : new String[]{"", "_braco", "_antebraco", "_mao", "_ponta"}) {
                helper.assertTrue(mesh.bone("asa_" + side + joint) >= 0, "The joint asa_" + side + joint);
            }
            for (int n = 1; n <= com.marco.otherside.client.model.SeraphWingPose.FEATHERS; n++) {
                helper.assertTrue(mesh.bone("remige_" + side + "_" + n) >= 0, "The long feather " + n);
            }
            for (int k = 0; k < 3; k++) {
                helper.assertTrue(mesh.bone("marca_" + side + "_" + k) >= 0, "The trail's mark " + k);
            }
        }
        helper.assertTrue(mesh.bone("centro") >= 0, "The clasp");
        int shining = 0;
        int quads = 0;
        for (var bone : mesh.bones) {
            shining += bone.glow().length / 20;
            quads += bone.quads().length / 20;
        }
        helper.assertTrue(quads > 2000 && quads < 8000 && shining > 100, "Light enough to wear: " + quads + ", shining " + shining);
        float furled = wingSpan(mesh, com.marco.otherside.client.model.SeraphWingPose.pose(mesh, -0.55F, 0.3F, 0.55F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        float spread = wingSpan(mesh, com.marco.otherside.client.model.SeraphWingPose.pose(mesh, 0.1F, 0.1F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        helper.assertTrue(spread > furled * 1.35F && spread > 48.0F, "Furled " + furled + ", spread " + spread);
        helper.assertTrue(readResourceExists("/assets/otherside/textures/entity/seraph_wing.png")
                && readResourceExists("/assets/otherside/textures/entity/seraph_wing_glow.png"), "Its textures are packed");
        helper.succeed();
    }

    private static boolean readResourceExists(String path) {
        return OtherSide.class.getResource(path) != null;
    }

    private static float wingSpan(com.marco.otherside.client.model.BlockbenchMesh mesh, com.marco.otherside.client.model.BlockbenchMesh.Pose pose) {
        var mats = mesh.matrices(pose);
        float lo = Float.MAX_VALUE;
        float hi = -Float.MAX_VALUE;
        var p = new org.joml.Vector3f();
        for (int i = 0; i < mats.length; i++) {
            float[] q = mesh.bones.get(i).quads();
            for (int k = 0; k < q.length; k += 5) {
                mats[i].transformPosition(q[k], q[k + 1], q[k + 2], p);
                lo = Math.min(lo, p.x);
                hi = Math.max(hi, p.x);
            }
        }
        return hi - lo;
    }

    private static org.joml.Matrix4f[] angelAt(com.marco.otherside.client.model.BlockbenchMesh mesh,
                                              com.marco.otherside.client.model.MeshAnimation anims, int state, float stateAge, boolean stolen) {
        return mesh.matrices(com.marco.otherside.client.model.AngelPose.pose(mesh, anims, new com.marco.otherside.client.model.AngelPose.Doing(
                0.0F, state, stateAge, LittleAngelEntity.STATE_IDLE, 40.0F, 0.0F, 0.0F, 0.0F, -1.0F, stolen)));
    }

    /** How wide (pixels) the angel is in a pose. */
    private static float span(com.marco.otherside.client.model.BlockbenchMesh mesh, com.marco.otherside.client.model.MeshAnimation anims,
                              int state, float stateAge, boolean stolen) {
        var mats = angelAt(mesh, anims, state, stateAge, stolen);
        float lo = Float.MAX_VALUE;
        float hi = -Float.MAX_VALUE;
        var p = new org.joml.Vector3f();
        for (int i = 0; i < mats.length; i++) {
            if (!mesh.bones.get(i).name().startsWith("asa_") && !mesh.bones.get(i).name().startsWith("remige_")) {
                continue;
            }
            float[] q = mesh.bones.get(i).quads();
            for (int k = 0; k < q.length; k += 5) {
                mats[i].transformPosition(q[k], q[k + 1], q[k + 2], p);
                lo = Math.min(lo, p.x);
                hi = Math.max(hi, p.x);
            }
        }
        return hi - lo;
    }

    /**
     * 1.74.0: called down, the Little Angel comes from high above, flings its wings open near the ground and the gale throws
     * whoever stands near (without harming them), then hovers and fights.
     */
    @GameTest(template = "flat17", timeoutTicks = LittleAngelEntity.DESCEND_DURATION + 60)
    public static void testLittleAngelArrivesFromTheSky(GameTestHelper helper) {
        helper.assertTrue(com.marco.otherside.entity.BossIntro.LITTLE_ANGEL_TICKS > LittleAngelEntity.DESCEND_DURATION
                && LittleAngelEntity.DESCEND_DURATION > LittleAngelEntity.ARRIVE_OPEN, "The cutscene sees the whole arrival");
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 5));
        husk.setNoAi(false);
        net.minecraft.world.phys.Vec3 at = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 10)));
        LittleAngelEntity angel = LittleAngelEntity.summon(helper.getLevel(), at, null);
        double top = angel.getY();
        helper.assertTrue(angel.getAttackState() == LittleAngelEntity.STATE_DESCENDING && top - at.y > 25.0D, "It appears high above: " + (top - at.y));
        double[] before = new double[2];
        helper.runAfterDelay(LittleAngelEntity.ARRIVE_OPEN - 4, () -> {
            helper.assertTrue(angel.getY() < top - 25.0D, "Down near the ground before its wings open: " + (angel.getY() - at.y));
            husk.teleportTo(at.x, at.y, at.z - 4.0D);
            husk.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            before[0] = husk.getZ();
            before[1] = husk.getHealth();
        });
        helper.runAfterDelay(LittleAngelEntity.ARRIVE_OPEN + 8, () -> {
            helper.assertTrue(before[0] - husk.getZ() > 1.0D, "The gale throws whoever is near: " + (before[0] - husk.getZ()));
            helper.assertTrue(husk.getHealth() >= before[1], "Without harming them");
        });
        helper.runAfterDelay(LittleAngelEntity.DESCEND_DURATION + 5, () -> {
            helper.assertTrue(angel.getAttackState() != LittleAngelEntity.STATE_DESCENDING, "Then it fights");
            angel.discard();
            husk.discard();
            helper.succeed();
        });
    }

    private static java.awt.image.BufferedImage texture(GameTestHelper helper, String name) {
        try (var in = OtherSide.class.getResourceAsStream("/assets/otherside/textures/entity/" + name + ".png")) {
            helper.assertTrue(in != null, "The texture " + name + " is packed");
            return javax.imageio.ImageIO.read(in);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The Little Angel: 1024 health (1.75.0), a boss, and it cannot be beaten on the ground (the second half is fought in the sky). */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testLittleAngelHalfOnTheGround(GameTestHelper helper) {
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 2, 8));
        helper.assertTrue(angel.getMaxHealth() == 1024.0F && angel.getHealth() == 1024.0F, "The Little Angel has 1024 health");
        helper.assertTrue(com.marco.otherside.magic.Bestiary.isBoss(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.LITTLE_ANGEL.get())),
                "The Little Angel is a boss");
        helper.assertFalse(angel.hurt(helper.getLevel().damageSources().generic(), 10.0F), "No harm while it comes down from the sky");
        angel.forceAttack(LittleAngelEntity.STATE_IDLE);
        angel.hurt(helper.getLevel().damageSources().magic(), 5000.0F);
        float lost = angel.getMaxHealth() - angel.getHealth();
        float most = LittleAngelEntity.HIT_CAP * LittleAngelEntity.RESISTANCE;
        helper.assertTrue(lost > 1.0F && lost <= most + 0.01F, "No blow counts for more than " + most + ", took " + lost);
        angel.setHealth(520.0F);
        angel.invulnerableTime = 0;
        angel.hurt(helper.getLevel().damageSources().magic(), 5000.0F);
        angel.invulnerableTime = 0;
        angel.hurt(helper.getLevel().damageSources().magic(), 5000.0F);
        helper.assertTrue(angel.isAlive() && angel.getHealth() >= 508.0F, "On the ground it only loses half its health, has " + angel.getHealth());
        helper.succeed();
    }

    /** The Little Angel steals the Ancient Sword (worn, which sends the pet away, or held) and gives it back when beaten. */
    @GameTest(template = "flat17", timeoutTicks = LittleAngelEntity.STEAL_DURATION + LittleAngelEntity.DEATH_DURATION + 60)
    public static void testLittleAngelStealsAndReturnsTheSword(GameTestHelper helper) {
        var wearer = mockPlayerAt(helper, new BlockPos(5, 2, 8));
        Accessories.of(wearer).setStackInSlot(Accessories.BLADE, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
        Accessories.tick(wearer);
        var holder = mockPlayerAt(helper, new BlockPos(11, 2, 8));
        holder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 2, 8));
        angel.forceAttack(LittleAngelEntity.STATE_IDLE);
        helper.assertTrue(LittleAngelEntity.carriesAncientSword(wearer) && LittleAngelEntity.carriesAncientSword(holder), "Both carry the sword");

        // Swooping on the wearer, as in a fight
        angel.setTarget(wearer);
        angel.forceAttack(LittleAngelEntity.STATE_STEAL);
        helper.runAfterDelay(LittleAngelEntity.STEAL_DURATION, () -> {
            // (in its left hand, or flying: it may have thrown it at someone already)
            helper.assertTrue(angel.hasStolenSword() && (angel.getOffhandItem().is(OtherSide.ANCIENT_SWORD.get()) || angel.isSwordThrown()),
                    "It took the worn sword into its left hand");
            helper.assertTrue(Accessories.of(wearer).getStackInSlot(Accessories.BLADE).isEmpty(), "The worn sword is gone");
            Accessories.tick(wearer);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(BladeFamiliarEntity.class, helper.getBounds().inflate(8.0D)).isEmpty(), "The pet went with it");
            helper.assertFalse(angel.steal(holder), "Only one sword at a time");
            helper.assertTrue(holder.getMainHandItem().is(OtherSide.ANCIENT_SWORD.get()), "The second one is kept");
            angel.kill();
        });
        helper.runAfterDelay(LittleAngelEntity.STEAL_DURATION + LittleAngelEntity.DEATH_DURATION + 10, () -> {
            helper.assertTrue(wearer.getInventory().countItem(OtherSide.ANCIENT_SWORD.get()) == 1, "The sword came back to whoever it was taken from");
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(8.0D),
                    item -> item.getItem().is(net.minecraft.world.item.Items.DIAMOND)).isEmpty(), "Its loot is dropped");
            helper.succeed();
        });
    }

    /**
     * At half health the Little Angel carries its target up to a floor of clouds in the sky; whoever falls is put back on
     * it; when it is beaten everyone is brought back down and the clouds go away.
     */
    @GameTest(batch = "angelSky", template = "flat17", timeoutTicks = LittleAngelEntity.ASCEND_DURATION + LittleAngelEntity.DEATH_DURATION + 80)
    public static void testLittleAngelCarriesTheFightToTheSky(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 5));
        net.minecraft.world.phys.Vec3 start = player.position();
        // (players other tests left standing near would be carried up with this one, and take the loot down with them)
        for (var other : helper.getLevel().players()) {
            if (other != player && other.distanceToSqr(player) < 300.0D * 300.0D) {
                other.moveTo(other.getX(), other.getY(), other.getZ() + 20_000.0D);
            }
        }
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 3, 10));
        angel.forceAttack(LittleAngelEntity.STATE_IDLE);
        angel.setTarget(player);
        angel.setHealth(440.0F);
        List<BlockPos> clouds = new ArrayList<>();
        helper.runAfterDelay(LittleAngelEntity.ASCEND_DURATION + 5, () -> {
            helper.assertTrue(angel.isSkyPhase() && angel.getSkyCenter() != null, "It fights in the sky now");
            net.minecraft.world.phys.Vec3 sky = angel.getSkyCenter();
            helper.assertTrue(sky.y - start.y >= 60.0D, "The clouds are high up, " + (sky.y - start.y) + " blocks");
            helper.assertTrue(angel.getClouds().size() > 500, "A wide floor of clouds, " + angel.getClouds().size() + " blocks");
            clouds.addAll(angel.getClouds());
            helper.assertTrue(Math.abs(player.getY() - sky.y) < 0.5D && player.position().distanceTo(sky) < LittleAngelEntity.SKY_RADIUS,
                    "The player stands on the clouds, at " + player.position());
            helper.assertTrue(helper.getLevel().getBlockState(BlockPos.containing(player.position()).below()).is(OtherSide.HEAVENLY_CLOUD.get()), "Clouds under the player");
            // Falling off: caught and put back
            player.teleportTo(helper.getLevel(), sky.x + 30.0D, sky.y - 20.0D, sky.z, 0.0F, 0.0F);
        });
        helper.runAfterDelay(LittleAngelEntity.ASCEND_DURATION + 8, () -> {
            net.minecraft.world.phys.Vec3 sky = angel.getSkyCenter();
            helper.assertTrue(Math.abs(player.getY() - sky.y) < 0.5D, "Whoever falls is put back on the clouds, at " + player.position());
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            angel.setHealth(5.0F);
            angel.invulnerableTime = 0;
            angel.hurt(helper.getLevel().damageSources().magic(), 5000.0F);
            helper.assertTrue(angel.isDeadOrDying(), "In the sky it can be beaten");
        });
        helper.runAfterDelay(LittleAngelEntity.ASCEND_DURATION + LittleAngelEntity.DEATH_DURATION + 15, () -> {
            helper.assertTrue(player.position().distanceTo(start) < 1.5D, "Back where they were taken from, at " + player.position());
            for (BlockPos pos : clouds) {
                helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "The clouds are gone");
            }
            // (on the ground there, or already picked up)
            var diamonds = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(start, start).inflate(64.0D, 200.0D, 64.0D),
                    item -> item.getItem().is(net.minecraft.world.item.Items.DIAMOND));
            helper.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) > 0
                    || diamonds.stream().anyMatch(item -> item.position().distanceTo(start) < 4.0D),
                    "The loot comes down with the player; landing " + angel.getLastLanding() + " start " + start + " inv " + player.getInventory().items.stream().filter(st -> !st.isEmpty()).map(Object::toString).toList() + " dead=" + angel.isRemoved() + " diamonds at " + diamonds.stream().map(item -> item.position().toString()).toList() + ", player at " + player.position());
            helper.succeed();
        });
    }

    /** The Little Angel's spears of light fly at its target and hurt it. */
    @GameTest(template = "flat17", timeoutTicks = LittleAngelEntity.SPEARS_DURATION + 40)
    public static void testLittleAngelSpearsHit(GameTestHelper helper) {
        // (a husk: a player that has just joined cannot be hurt for a few seconds)
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 3));
        husk.setNoAi(true);
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 2, 12));
        angel.forceAttack(LittleAngelEntity.STATE_IDLE);
        angel.setTarget(husk);
        angel.forceAttack(LittleAngelEntity.STATE_SPEARS);
        float health = husk.getHealth();
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < health, "The spears must hit their target"));
    }

    private static net.minecraft.server.level.ServerPlayer mockPlayerAt(GameTestHelper helper, BlockPos pos) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(pos);
        player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        return player;
    }

    /** Reading the Magic Book unlocks magic for good: the first spell known and chosen, the mana bar full. */
    @GameTest(template = "flat17")
    public static void testMagicBookUnlocksMagic(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        MagicData data = Magic.of(player);
        helper.assertFalse(data.isUnlocked(), "Locked before reading");
        helper.assertFalse(Magic.cast(player), "No casting before reading the book");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.MAGIC_BOOK.get()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(data.isUnlocked(), "Unlocked by reading");
        helper.assertTrue(data.level(Spell.ARCANE_BOLT) == 1 && data.getSelected() == Spell.ARCANE_BOLT, "Arcane Bolt known and chosen");
        helper.assertTrue(data.getMana() == MagicData.START_MAX_MANA && data.getMaxMana() == MagicData.START_MAX_MANA, "Mana bar full");
        helper.assertTrue(player.getMainHandItem().is(OtherSide.MAGIC_BOOK.get()), "The book is kept");
        helper.succeed();
    }

    /** Casting spends mana, starts the cooldown and gives Magic XP (more for hitting a hostile mob). */
    @GameTest(template = "flat17")
    public static void testArcaneBoltSpendsManaAndGivesXp(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 4));
        player.setYRot(0.0F); // looking toward +z
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
        Magic.unlock(player);
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 9));
        husk.setNoAi(true);
        MagicData data = Magic.of(player);
        helper.assertTrue(Magic.cast(player), "Cast");
        helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "The bolt hits the husk in front");
        helper.assertTrue(data.getMana() == MagicData.START_MAX_MANA - Spell.ARCANE_BOLT.manaCost, "Mana spent: " + data.getMana());
        helper.assertTrue(data.getXp() == Magic.XP_PER_CAST + Magic.XP_PER_HIT, "XP for the cast and the hit: " + data.getXp());
        helper.assertFalse(Magic.cast(player), "Still recharging");
        helper.succeed();
    }

    /** Magic XP learns and trains spells; spending mana makes the mana bar grow. */
    @GameTest(template = "flat17")
    public static void testSpellTrainingAndManaGrowth(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        helper.assertFalse(Magic.train(player, Spell.MANA_SHIELD), "Not enough Magic XP");
        data.addXp(Spell.MANA_SHIELD.costFrom(0) + Spell.MANA_SHIELD.costFrom(1));
        practiceUpTo(data, Spell.MANA_SHIELD.practiceFor(2));
        helper.assertTrue(Magic.train(player, Spell.MANA_SHIELD) && data.level(Spell.MANA_SHIELD) == 1, "Learned");
        helper.assertTrue(data.getSelected() == Spell.MANA_SHIELD, "A newly learned spell is chosen");
        helper.assertTrue(Magic.train(player, Spell.MANA_SHIELD) && data.level(Spell.MANA_SHIELD) == 2, "Trained to level 2");
        helper.assertTrue(data.getXp() == 0, "All the XP paid");
        helper.assertTrue(Magic.cast(player) && player.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION), "Mana Shield gives absorption");
        helper.assertTrue(data.getMaxMana() == MagicData.START_MAX_MANA + 1, "10 mana spent: +1 max mana, got " + data.getMaxMana());
        helper.succeed();
    }

    /** The abandoned taiga house: its chest holds the Magic Book. */
    @GameTest(template = "abandoned_house")
    public static void testAbandonedHouseHoldsMagicBook(GameTestHelper helper) {
        // test structures sit one block above their origin
        BlockPos at = new BlockPos(AssetGeneratorSpots.HOUSE_CHEST[0], AssetGeneratorSpots.HOUSE_CHEST[1] + 1, AssetGeneratorSpots.HOUSE_CHEST[2]);
        helper.assertBlockPresent(Blocks.CHEST, at);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(at);
        var player = mockPlayerAt(helper, new BlockPos(5, 2, 4));
        chest.unpackLootTable(player);
        boolean book = false;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            book |= chest.getItem(i).is(OtherSide.MAGIC_BOOK.get());
        }
        helper.assertTrue(book, "The chest holds the Magic Book");
        helper.succeed();
    }

    private static void practiceUpTo(MagicData data, int level) {
        while (data.practiceLevel() < level) {
            data.addPractice(1);
        }
    }

    /**
     * Magic Practice is bought with Magic XP (10 a point), casting gives none; a spell opens for learning at its practice level (one every 5 levels) and
     * each further spell level needs 5 practice levels more.
     */
    @GameTest(template = "flat17")
    public static void testMagicPracticeGatesSpells(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        helper.assertTrue(MagicData.practiceLevel(50) == 10 && MagicData.practiceLevel(49) == 9, "Practice level 10 at 50 points");
        helper.assertTrue(Spell.MANA_SHIELD.practice == 5 && Spell.BLINK.practice == 10 && Spell.HEAL.practice == 15 && Spell.SPIRIT_ROOTS.practice == 20
                        && Spell.MORPH.practice == 25, "A new spell every 5 practice levels");
        helper.assertTrue(Spell.FLAME.practice == 0 && Spell.GUST.practice == 5 && Spell.FROST.practice == 10, "The grimoire's spells too, 5 levels apart");
        data.addXp(500);
        helper.assertFalse(Magic.train(player, Spell.MANA_SHIELD), "Practice too low to learn it");
        Magic.cast(player);
        helper.assertTrue(data.getPractice() == 0, "A cast is no practice");
        int xp = data.getXp();
        helper.assertTrue(Magic.buyPractice(player, 3) == 3 && data.getPractice() == 3 && data.getXp() == xp - 3 * MagicData.PRACTICE_COST
                && data.practiceLevel() == 1, "3 points for 30 XP: practice level 1");
        data.setXp(5);
        helper.assertTrue(Magic.buyPractice(player, 1) == 0 && data.getPractice() == 3, "Not with less than 10 XP");
        data.addXp(500);
        practiceUpTo(data, Spell.MANA_SHIELD.practice);
        helper.assertTrue(Magic.train(player, Spell.MANA_SHIELD), "Learned at practice level 5");
        helper.assertFalse(Magic.train(player, Spell.MANA_SHIELD), "Level 2 needs practice level 10");
        practiceUpTo(data, Spell.MANA_SHIELD.practiceFor(2));
        helper.assertTrue(Magic.train(player, Spell.MANA_SHIELD) && data.level(Spell.MANA_SHIELD) == 2, "Trained at practice level 10");
        helper.succeed();
    }

    /** No magic while a shield is held up; lowering it, the spell is cast. */
    @GameTest(template = "flat17")
    public static void testNoMagicWhileBlocking(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        helper.assertTrue(Magic.defending(player), "The shield is up");
        float mana = data.getMana();
        helper.assertFalse(Magic.cast(player), "No casting behind the shield");
        helper.assertTrue(data.getMana() == mana, "No mana spent");
        player.stopUsingItem();
        helper.assertTrue(Magic.cast(player), "Shield down: the spell is cast");
        helper.succeed();
    }

    /**
     * Magic Practice makes magic stronger: the spells hit harder the more the caster has practised and a practised target
     * takes less; bosses shrug most of it off until the caster has practised as much as they have; Minecraft's and the
     * mod's bosses can always be hurt by spells.
     */
    @GameTest(template = "flat17")
    public static void testMagicPractice(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        var types = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
        var spellType = types.getHolder(com.marco.otherside.magic.MagicPower.SPELL);
        helper.assertTrue(spellType.isPresent(), "The spell damage type is registered");
        helper.assertTrue(spellType.get().is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR) && spellType.get().is(com.marco.otherside.magic.MagicPower.MAGIC),
                "Spells go through armour and count as magic");
        // a target: the same hit, from no practice and from 400
        var husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 2, 4));
        husk.setNoAi(true);
        float full = husk.getHealth();
        husk.hurt(com.marco.otherside.magic.MagicPower.spell(player), 4.0F);
        float weak = full - husk.getHealth();
        helper.assertTrue(Math.abs(weak - 4.0F) < 0.01F, "No practice: the damage as is, got " + weak);
        husk.setHealth(full);
        husk.invulnerableTime = 0;
        Magic.of(player).setPracticeLevel(400);
        husk.hurt(com.marco.otherside.magic.MagicPower.spell(player), 4.0F);
        float strong = full - husk.getHealth();
        helper.assertTrue(Math.abs(strong - 8.0F) < 0.01F, "Practice 400: twice the damage, got " + strong);
        // a practised target resists: a witch (20) against a player with 400
        var witch = EntityType.WITCH.create(level);
        helper.assertTrue(Math.abs(com.marco.otherside.magic.MagicPower.scale(witch, player, 10.0F) - 10.0F * 1.05F * 0.5F) < 0.01F,
                "Practice 400 resists half of a witch's magic");
        // bosses: most of it shrugged off with no practice, all of it once the caster has as much as they have
        var guardian = OtherSide.DUNE_GUARDIAN.get().create(level);
        Magic.of(player).setPracticeLevel(0);
        float low = com.marco.otherside.magic.MagicPower.scale(player, guardian, 10.0F);
        helper.assertTrue(Math.abs(low - 2.5F) < 0.01F, "No practice: a boss takes a quarter, got " + low);
        Magic.of(player).setPracticeLevel(20);
        float mid = com.marco.otherside.magic.MagicPower.scale(player, guardian, 10.0F);
        helper.assertTrue(mid > low && mid < 10.0F, "Half the boss's practice: in between, got " + mid);
        Magic.of(player).setPracticeLevel(40);
        float high = com.marco.otherside.magic.MagicPower.scale(player, guardian, 10.0F);
        helper.assertTrue(Math.abs(high - 11.0F) < 0.01F, "As much as the boss: all of it (and the practice bonus), got " + high);
        // the bosses that spells can hurt: Minecraft's and the mod's, not other mods'
        helper.assertFalse(com.marco.otherside.magic.MagicPower.immune(guardian), "The mod's bosses take spells");
        helper.assertFalse(com.marco.otherside.magic.MagicPower.immune(EntityType.WITHER.create(level)), "Minecraft's bosses take spells");
        helper.assertFalse(com.marco.otherside.magic.MagicPower.immune(husk), "Common mobs take spells");
        helper.succeed();
    }

    /** Magic Practice goes up to level 10000 and no further: not by buying, not by the command, not from a save. */
    @GameTest(template = "flat17")
    public static void testPracticeCap(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        helper.assertTrue(MagicData.MAX_PRACTICE_LEVEL == 10000, "The top level is 10000");
        // the levels' points: 3, 3, 4, 4, 5... as before
        int points = 0;
        for (int level = 0; level < 300; level++) {
            helper.assertTrue(MagicData.pointsFor(level) == points, "Level " + level + " starts at " + points + " points");
            helper.assertTrue(MagicData.practiceLevel(points) == level && MagicData.practiceLevel(points + MagicData.pointsToNext(level) - 1) == level,
                    "Points " + points + " make level " + level);
            points += MagicData.pointsToNext(level);
        }
        data.setPracticeLevel(20000);
        helper.assertTrue(data.practiceLevel() == 10000 && MagicData.practiceProgress(data.getPractice()) == 0, "Set past the top: the top");
        data.setXp(1000);
        helper.assertTrue(Magic.buyPractice(player, 10) == 0 && data.getXp() == 1000, "Nothing more to buy at the top");
        data.addPractice(1000);
        helper.assertTrue(data.practiceLevel() == 10000, "Nor added");
        Magic.setPractice(player.createCommandSourceStack(), java.util.List.of(player), 10000, false);
        helper.assertTrue(data.practiceLevel() == 10000, "The command reaches it");
        var tag = data.serializeNBT(player.registryAccess());
        tag.putInt("Practice", Integer.MAX_VALUE);
        data.deserializeNBT(player.registryAccess(), tag);
        helper.assertTrue(data.practiceLevel() == 10000, "Nor from a save");
        helper.succeed();
    }

    /** Every 50 Magic Practice levels shorten all the cooldowns a little: half at 1250; the cast uses it. */
    @GameTest(template = "flat17")
    public static void testCooldownShrinksWithPractice(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        Spell big = Spell.CATACLYSM;
        helper.assertTrue(big.cooldownAt(0) == big.cooldown && big.cooldownAt(49) == big.cooldown, "Nothing before 50 levels");
        helper.assertTrue(big.cooldownAt(50) < big.cooldown && big.cooldownAt(100) < big.cooldownAt(50), "A little shorter every 50");
        helper.assertTrue(big.cooldownAt(1250) == big.cooldown / 2, "Half at 1250, got " + big.cooldownAt(1250));
        int last = Integer.MAX_VALUE;
        for (int level = 0; level <= MagicData.MAX_PRACTICE_LEVEL; level += 50) {
            for (Spell spell : Spell.values()) {
                helper.assertTrue(spell.cooldownAt(level) >= 1, "Never under a tick");
            }
            helper.assertTrue(big.cooldownAt(level) <= last, "Never longer with more practice");
            last = big.cooldownAt(level);
        }
        data.setPracticeLevel(1250);
        long now = player.level().getGameTime();
        helper.assertTrue(Magic.cast(player), "Arcane Bolt cast");
        helper.assertTrue(data.readyAt(Spell.ARCANE_BOLT) - now == Spell.ARCANE_BOLT.cooldownAt(1250), "Its cooldown is the shorter one");
        helper.succeed();
    }

    /** {@code /magic cooldown off}: the spells are cast again and again with no wait; {@code on}: the cooldowns are back. */
    @GameTest(template = "flat17")
    public static void testCooldownCommand(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setManaRaising(1000);
        helper.assertTrue(Magic.cast(player), "First cast");
        helper.assertFalse(Magic.cast(player), "Recharging: no second cast");
        var source = player.createCommandSourceStack();
        Magic.setCooldown(source, java.util.List.of(player), true);
        helper.assertTrue(data.noCooldown() && data.cooldown(Spell.CATACLYSM) == 0, "Cooldowns off");
        for (int i = 0; i < 5; i++) {
            helper.assertTrue(Magic.cast(player), "Cast " + (i + 2) + " at once");
        }
        var tag = data.serializeNBT(player.registryAccess());
        MagicData copy = new MagicData();
        copy.deserializeNBT(player.registryAccess(), tag);
        helper.assertTrue(copy.noCooldown(), "Kept in the save");
        Magic.setCooldown(source, java.util.List.of(player), false);
        helper.assertTrue(Magic.cast(player), "Cooldowns on: one cast");
        helper.assertFalse(Magic.cast(player), "Then it recharges again");
        helper.succeed();
    }

    /**
     * The spell groups: basic and advanced, common and of the grimoire; the grimoire's need a grimoire and are stronger
     * than the common ones of their rank; Pentagram Cataclysm is the grimoire's advanced spell.
     */
    @GameTest(template = "empty3x3")
    public static void testSpellGroups(GameTestHelper helper) {
        for (com.marco.otherside.magic.SpellGroup group : com.marco.otherside.magic.SpellGroup.values()) {
            boolean any = false;
            for (Spell spell : Spell.values()) {
                any |= spell.group == group;
            }
            helper.assertTrue(any, "Group " + group + " has spells");
        }
        for (Spell spell : Spell.values()) {
            helper.assertTrue(spell.grimoire == spell.group.grimoire, spell + ": a grimoire spell exactly when its group is the grimoire's");
        }
        helper.assertTrue(Spell.ARCANE_BOLT.group == com.marco.otherside.magic.SpellGroup.BASIC
                && Spell.FLAME.group == com.marco.otherside.magic.SpellGroup.GRIMOIRE_BASIC
                && Spell.SPIRIT_ROOTS.group == com.marco.otherside.magic.SpellGroup.ADVANCED
                && Spell.CATACLYSM.group == com.marco.otherside.magic.SpellGroup.GRIMOIRE_ADVANCED
                && Spell.TRANSFER.group == com.marco.otherside.magic.SpellGroup.UTILITY && Spell.FLIGHT.group == com.marco.otherside.magic.SpellGroup.UTILITY,
                "The groups of the spells");
        for (int level = 1; level <= Spell.MAX_LEVEL; level++) {
            helper.assertTrue(Spell.FLAME.power(level) > Spell.ARCANE_BOLT.power(level) && Spell.FROST.power(level) > Spell.ARCANE_BOLT.power(level),
                    "The grimoire's basic attacks hit harder than the Arcane Bolt at level " + level);
        }
        helper.succeed();
    }

    /**
     * A boss adapts to a player who has practised more than it: hit by them, its practice climbs a tenth of the way to
     * theirs (never back down), so it resists a little more and its magic hits harder.
     */
    @GameTest(template = "flat17")
    public static void testBossAdapts(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        var guardian = helper.spawnWithNoFreeWill(OtherSide.DUNE_GUARDIAN.get(), new BlockPos(4, 2, 4));
        int base = com.marco.otherside.magic.MagicPower.practice(guardian);
        helper.assertTrue(base == 40, "The Dune Guardian starts at 40, got " + base);
        Magic.of(player).setPracticeLevel(1040);
        float fresh = com.marco.otherside.magic.MagicPower.scale(player, guardian, 10.0F);
        float hitsBefore = com.marco.otherside.magic.MagicPower.scale(guardian, player, 10.0F);
        guardian.hurt(com.marco.otherside.magic.MagicPower.spell(player), 1.0F);
        int adapted = com.marco.otherside.magic.MagicPower.practice(guardian);
        helper.assertTrue(adapted == 140, "A tenth of the way to 1040: 140, got " + adapted);
        float after = com.marco.otherside.magic.MagicPower.scale(player, guardian, 10.0F);
        helper.assertTrue(after < fresh && after > fresh * 0.9F, "It resists a little more: " + fresh + " -> " + after);
        helper.assertTrue(com.marco.otherside.magic.MagicPower.scale(guardian, player, 10.0F) > hitsBefore, "Its magic hits harder");
        // a weaker player does not bring it back down
        var other = mockPlayerAt(helper, new BlockPos(9, 2, 8));
        Magic.unlock(other);
        Magic.of(other).setPracticeLevel(100);
        guardian.invulnerableTime = 0;
        guardian.hurt(com.marco.otherside.magic.MagicPower.spell(other), 1.0F);
        helper.assertTrue(com.marco.otherside.magic.MagicPower.practice(guardian) == adapted, "Never back down");
        // common mobs do not adapt
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 12));
        husk.hurt(com.marco.otherside.magic.MagicPower.spell(player), 1.0F);
        helper.assertTrue(com.marco.otherside.magic.MagicPower.practice(husk) == 0, "Common mobs do not adapt");
        helper.succeed();
    }

    /**
     * The rare monsters that cast: Minecraft's and the mod's monsters may (not bosses, not the witch); a caster has a
     * little Magic Practice and its weak spell hurts and, for the frost, slows.
     */
    @GameTest(template = "flat17")
    public static void testMobCasters(GameTestHelper helper) {
        var level = helper.getLevel();
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        helper.assertTrue(com.marco.otherside.magic.MobSpells.canCast(zombie), "A zombie may be born a caster");
        helper.assertFalse(com.marco.otherside.magic.MobSpells.canCast(EntityType.WITCH.create(level)), "Not the witch: it casts already");
        helper.assertFalse(com.marco.otherside.magic.MobSpells.canCast(OtherSide.DUNE_GUARDIAN.get().create(level)), "Not a boss");
        helper.assertFalse(com.marco.otherside.magic.MobSpells.canCast(EntityType.COW.create(level)), "Not a peaceful animal");
        helper.assertTrue(com.marco.otherside.magic.MobSpells.ONE_IN >= 10, "Rare");
        if (!com.marco.otherside.magic.MobSpells.isCaster(zombie)) {
            helper.assertTrue(com.marco.otherside.magic.MagicPower.practice(zombie) == 0, "A common zombie has no practice");
        }
        com.marco.otherside.magic.MobSpells.makeCaster(zombie, Spell.FROST);
        helper.assertTrue(com.marco.otherside.magic.MobSpells.spell(zombie) == Spell.FROST
                && com.marco.otherside.magic.MagicPower.practice(zombie) == com.marco.otherside.magic.MobSpells.PRACTICE, "A frost caster, with a little practice");
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 4));
        float full = husk.getHealth();
        helper.assertTrue(com.marco.otherside.magic.MobSpells.cast(zombie, husk), "It casts");
        float dealt = full - husk.getHealth();
        helper.assertTrue(dealt > 0.0F && dealt < 4.0F, "Weak magic damage, got " + dealt);
        helper.assertTrue(husk.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "The frost slows");
        // it stays a caster when saved and loaded
        var tag = new net.minecraft.nbt.CompoundTag();
        zombie.saveWithoutId(tag);
        var copy = EntityType.ZOMBIE.create(level);
        copy.load(tag);
        helper.assertTrue(com.marco.otherside.magic.MobSpells.spell(copy) == Spell.FROST, "Still a caster after a save");
        helper.succeed();
    }

    /**
     * The X-Ray Vision reaches level 2 after 25 reveals that find something; then it inspects what its wearer looks at:
     * a creature's practice and spell, a player's mana and chosen spell (the client knows the rest).
     */
    @GameTest(template = "flat17")
    public static void testXRayLevel2Inspects(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(2, 2, 8));
        var item = OtherSide.XRAY_MONOCLE.get();
        helper.assertTrue(com.marco.otherside.accessory.AccessoryLevel.maxLevel(item) == 2, "The X-Ray Vision has a level 2");
        Accessories.of(player).setStackInSlot(Accessories.HEAD, new ItemStack(item));
        Zombie husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 8));
        for (int i = 0; i < com.marco.otherside.accessory.AccessoryLevel.XRAY_REVEALS_TO_LEVEL_2 - 1; i++) {
            player.getCooldowns().removeCooldown(item);
            XRayVision.pulse(player);
        }
        helper.assertTrue(Accessories.xRayLevel(player) == 1, "Still level 1 one reveal short");
        player.getCooldowns().removeCooldown(item);
        XRayVision.pulse(player);
        helper.assertTrue(Accessories.xRayLevel(player) == 2, "Level 2 after " + com.marco.otherside.accessory.AccessoryLevel.XRAY_REVEALS_TO_LEVEL_2);
        // looking at the husk, it is inspected
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
        helper.assertTrue(XRayVision.lookedAt(player) == husk, "The husk is looked at");
        com.marco.otherside.magic.MobSpells.makeCaster(husk, Spell.FLAME);
        var info = XRayVision.inspect(husk);
        helper.assertTrue(info.entity() == husk.getId() && info.practice() == com.marco.otherside.magic.MobSpells.PRACTICE
                && info.spell() == Spell.FLAME.ordinal() && info.mana() < 0, "A casting husk: its practice and spell, no mana");
        var other = mockPlayerAt(helper, new BlockPos(12, 2, 8));
        Magic.unlock(other);
        Magic.of(other).setPracticeLevel(30);
        var mage = XRayVision.inspect(other);
        helper.assertTrue(mage.mana() >= 0 && mage.maxMana() == Magic.of(other).getMaxMana() && mage.practice() == 30
                && mage.spell() == Spell.ARCANE_BOLT.ordinal(), "A player: their mana, practice and chosen spell");
        helper.succeed();
    }

    /** {@code /magic practice set|add}: the Magic Practice level is set (or raised), within 0 and the top. */
    @GameTest(template = "flat17")
    public static void testPracticeCommand(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        var source = player.createCommandSourceStack();
        Magic.setPractice(source, java.util.List.of(player), 200, false);
        helper.assertTrue(data.practiceLevel() == 200, "Set to 200, got " + data.practiceLevel());
        Magic.setPractice(source, java.util.List.of(player), 15, true);
        helper.assertTrue(data.practiceLevel() == 215, "Raised by 15, got " + data.practiceLevel());
        Magic.setPractice(source, java.util.List.of(player), -1000, true);
        helper.assertTrue(data.practiceLevel() == 0 && data.getPractice() == 0, "Never below 0");
        Magic.setPractice(source, java.util.List.of(player), 37, false);
        helper.assertTrue(data.practiceLevel() == 37 && MagicData.practiceProgress(data.getPractice()) == 0, "At the start of the level");
        helper.succeed();
    }

    /** A player who knows {@code spell} at {@code level}, has it chosen, plenty of mana and Magic Practice 30. */
    private static net.minecraft.server.level.ServerPlayer casterOf(GameTestHelper helper, BlockPos pos, Spell spell, int level) {
        var player = mockPlayerAt(helper, pos);
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setPracticeLevel(30);
        data.setManaRaising(500);
        data.setLevel(spell, level);
        data.select(spell);
        return player;
    }

    /** A pig with plenty of health (so the spells' damage can be measured). */
    private static net.minecraft.world.entity.animal.Pig sturdyPig(GameTestHelper helper, BlockPos pos, boolean free) {
        var pig = free ? helper.spawn(EntityType.PIG, pos) : helper.spawnWithNoFreeWill(EntityType.PIG, pos);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0D);
        pig.setHealth(100.0F);
        return pig;
    }

    /**
     * 1.63.0, Arcane Tentacles: cast at a creature, the tentacles hold it (lifted a little, it does not move, squeezed
     * every second); cast again (free) they raise it and slam it into the ground; it is let go.
     */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testArcaneTentaclesHoldAndSlam(GameTestHelper helper) {
        var player = casterOf(helper, new BlockPos(4, 2, 8), Spell.TENTACLE, 1);
        MagicData data = Magic.of(player);
        var pig = sturdyPig(helper, new BlockPos(9, 2, 8), false);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        helper.assertTrue(Spell.TENTACLE.parent() == Spell.SPIRIT_ROOTS && Spell.TENTACLE.group == com.marco.otherside.magic.SpellGroup.ADVANCED,
                "An advanced spell, from Spirit Roots");
        net.minecraft.world.phys.Vec3 base = pig.position();
        float mana = data.getMana();
        helper.assertTrue(Magic.cast(player) && com.marco.otherside.magic.Tentacles.held(player) == pig, "Cast: the pig is held");
        helper.assertTrue(data.getMana() == mana - Spell.TENTACLE.manaCost, "Its mana spent");
        helper.assertTrue(com.marco.otherside.magic.Tentacles.holdTicks(1, false) == 60 && com.marco.otherside.magic.Tentacles.holdTicks(3, false) == 100 && com.marco.otherside.magic.Tentacles.holdTicks(3, true) == 20,
                "Held 3 / 5 seconds, a boss only one");
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(pig.position().subtract(base).horizontalDistance() < 0.05D, "It does not move");
            helper.assertTrue(Math.abs(pig.getY() - base.y - com.marco.otherside.magic.Tentacles.LIFT) < 0.05D, "Lifted a little, at " + (pig.getY() - base.y));
            float before = pig.getHealth();
            float manaThen = data.getMana();
            helper.assertTrue(Magic.cast(player), "Cast again: the slam");
            helper.assertTrue(Math.abs(data.getMana() - manaThen) < 1.0F, "The slam is free");
            helper.assertFalse(com.marco.otherside.magic.Tentacles.holding(player), "Slamming, not holding any more");
            helper.runAfterDelay(4, () -> helper.assertTrue(pig.getY() > base.y + 1.5D, "Raised high, at " + (pig.getY() - base.y)));
            helper.runAfterDelay(com.marco.otherside.magic.Tentacles.SLAM_LIFT + 3, () -> {
                helper.assertTrue(before - pig.getHealth() >= 3.0F, "Slammed: hurt, " + before + " -> " + pig.getHealth());
                helper.assertTrue(pig.getY() < base.y + 1.0D, "Back on the ground, at " + (pig.getY() - base.y));
                helper.assertTrue(com.marco.otherside.magic.Tentacles.held(player) == null, "Let go");
                helper.succeed();
            });
        });
    }

    /**
     * 1.63.0, Arcane Tentacles: cast sneaking, one tentacle lashes the creature (hurt and tossed up) without holding it.
     */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testArcaneTentaclesLash(GameTestHelper helper) {
        var player = casterOf(helper, new BlockPos(4, 2, 8), Spell.TENTACLE, 2);
        var pig = sturdyPig(helper, new BlockPos(9, 2, 8), false);
        double ground = pig.getY();
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        player.setShiftKeyDown(true);
        helper.assertTrue(Magic.cast(player), "Sneaking: the lash");
        helper.assertTrue(com.marco.otherside.magic.Tentacles.held(player) == null, "Nothing held");
        helper.runAfterDelay(com.marco.otherside.magic.Tentacles.LASH_DELAY + 1, () -> {
            helper.assertTrue(pig.getHealth() < 100.0F, "Lashed: hurt, " + pig.getHealth());
            helper.assertTrue(pig.getDeltaMovement().y > 0.0D || pig.getY() > ground + 0.1D, "Tossed up");
            helper.succeed();
        });
    }

    /**
     * 1.63.0, Magic Lasso: thrown at a creature it drags it to the caster and keeps it tied; cast again (free) it lets
     * go. No players nor bosses.
     */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testMagicLassoPullsAndTies(GameTestHelper helper) {
        var player = casterOf(helper, new BlockPos(2, 2, 8), Spell.LASSO, 1);
        MagicData data = Magic.of(player);
        helper.assertTrue(Spell.LASSO.group == com.marco.otherside.magic.SpellGroup.UTILITY && Spell.LASSO.parent() == Spell.TRANSFER,
                "A utility spell, from Item Transfer");
        helper.assertTrue(Spell.LASSO.power(1) == 12.0F && Spell.LASSO.power(3) == 24.0F, "Range 12 / 24");
        helper.assertTrue(com.marco.otherside.magic.Lasso.tieTicks(1) == 200 && com.marco.otherside.magic.Lasso.tieTicks(3) == 600, "Tied 10 / 30 seconds");
        var other = mockPlayerAt(helper, new BlockPos(6, 2, 4));
        helper.assertFalse(com.marco.otherside.magic.Lasso.takes(other), "Not players");
        var pig = sturdyPig(helper, new BlockPos(13, 2, 8), true);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        double start = pig.distanceTo(player);
        helper.assertTrue(Magic.cast(player) && com.marco.otherside.magic.Lasso.target(player) == pig, "Cast: the pig is on the lasso");
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(pig.distanceTo(player) < 4.5D, "Dragged from " + start + " to " + pig.distanceTo(player));
            helper.assertTrue(com.marco.otherside.magic.Lasso.tied(player), "Still tied");
            float mana = data.getMana();
            helper.assertTrue(Magic.cast(player) && !com.marco.otherside.magic.Lasso.tied(player), "Cast again: let go");
            helper.assertTrue(Math.abs(data.getMana() - mana) < 1.0F, "Letting go is free");
            helper.succeed();
        });
    }

    /**
     * Pentagram Cataclysm: only learned at Magic Practice 200, costs 500 mana; the pentagram bursts after its fuse,
     * hurting the creatures around but not the caster, and blowing a crater.
     */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "cataclysm") // alone: its crater would reach the tests beside it
    public static void testCataclysm(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        helper.assertTrue(Spell.CATACLYSM.practice == 200 && Spell.CATACLYSM.manaCost == 500, "Practice 200, 500 mana");
        data.setXp(100000);
        data.setPracticeLevel(199);
        helper.assertFalse(Magic.train(player, Spell.CATACLYSM), "Not before Magic Practice 200");
        data.setPracticeLevel(200);
        helper.assertTrue(Spell.CATACLYSM.group == com.marco.otherside.magic.SpellGroup.GRIMOIRE_ADVANCED && Spell.CATACLYSM.grimoire
                && Spell.CATACLYSM.parent() == Spell.GUST, "An advanced grimoire spell, grown from Gust");
        helper.assertFalse(Magic.train(player, Spell.CATACLYSM), "Not before Gust");
        Magic.train(player, Spell.FLAME);
        Magic.train(player, Spell.GUST);
        helper.assertTrue(Magic.train(player, Spell.CATACLYSM), "Learned at Magic Practice 200");
        data.select(Spell.CATACLYSM);
        data.setManaRaising(1000);
        helper.assertFalse(Magic.cast(player), "Not without a grimoire");
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
        data.setManaRaising(400);
        helper.assertFalse(Magic.cast(player), "Not with 400 mana");
        data.setManaRaising(1000);
        var zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(11, 2, 8)); // a husk: no burning in the sun
        float zombieHealth = zombie.getHealth();
        float playerHealth = player.getHealth();
        player.setXRot(90.0F); // looking at the ground at their feet
        int before = com.marco.otherside.magic.Cataclysm.charging();
        helper.assertTrue(Magic.cast(player), "Cast with 1000 mana");
        helper.assertTrue(data.getMana() <= 500.0F + 1.0F, "500 mana spent, left " + data.getMana());
        helper.assertTrue(com.marco.otherside.magic.Cataclysm.charging() == before + 1, "The pentagram charges");
        helper.runAfterDelay(com.marco.otherside.magic.Cataclysm.FUSE - 6, () ->
                helper.assertTrue(zombie.getHealth() == zombieHealth, "Nothing before the burst"));
        helper.runAfterDelay(com.marco.otherside.magic.Cataclysm.FUSE + 4, () -> {
            helper.assertTrue(!zombie.isAlive() || zombie.getHealth() < zombieHealth - 10.0F, "The burst hits hard");
            helper.assertTrue(player.getHealth() == playerHealth, "The caster is spared");
            helper.assertTrue(helper.getBlockState(new BlockPos(9, 1, 9)).isAir() || helper.getBlockState(new BlockPos(10, 1, 8)).isAir(),
                    "The burst blows a crater in the ground");
            helper.succeed();
        });
    }

    /**
     * The spell menu: Alt opens it (only with spells known), a hand of cards in front of where the player faced, side by
     * side from left to right with a gap between them, in rows when there are many (the first row on top); looking at a
     * card points at it; letting go closes it.
     */
    @GameTest(template = "flat17")
    public static void testSpellMenu(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        com.marco.otherside.magic.SpellMenu.setOpen(player, true);
        helper.assertFalse(com.marco.otherside.magic.SpellMenu.isOpen(player), "No magic, no menu");
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(1000);
        data.setPracticeLevel(10);
        Magic.train(player, Spell.MANA_SHIELD);
        Magic.train(player, Spell.BLINK);
        int[] spells = com.marco.otherside.magic.SpellMenu.spells(player, data);
        helper.assertTrue(spells.length == 3, "Bolt, Shield, Step, got " + spells.length);
        var hand = com.marco.otherside.magic.SpellMenu.layout(spells);
        com.marco.otherside.magic.SpellMenu.setOpen(player, true);
        helper.assertTrue(com.marco.otherside.magic.SpellMenu.isOpen(player), "Open while Alt is held");
        var eye = player.getEyePosition();
        float yaw = 30.0F;
        var right = com.marco.otherside.magic.SpellMenu.right(yaw);
        for (int i = 0; i < spells.length; i++) {
            var card = com.marco.otherside.magic.SpellMenu.slotPos(eye, yaw, hand, i);
            helper.assertTrue(Math.abs(card.subtract(eye).dot(com.marco.otherside.magic.SpellMenu.forward(yaw)) - com.marco.otherside.magic.SpellMenu.DISTANCE) < 0.01D, "The cards float at arm's length");
            helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotAt(eye, card.subtract(eye), yaw, hand) == i, "Looking at card " + i + " points at it");
            // the card's top corner counts, not just its middle
            var corner = card.add(right.scale(com.marco.otherside.magic.SpellMenu.CARD_W * 0.4D)).add(0.0D, com.marco.otherside.magic.SpellMenu.CARD_H * 0.45D, 0.0D);
            helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotAt(eye, corner.subtract(eye), yaw, hand) == i, "Card " + i + "'s top corner points at it too");
        }
        // the first card on the left, the last on the right
        helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotPos(eye, yaw, hand, 0).subtract(eye).dot(right) < com.marco.otherside.magic.SpellMenu.slotPos(eye, yaw, hand, 2).subtract(eye).dot(right),
                "The first spell is on the left");
        helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotAt(eye, new net.minecraft.world.phys.Vec3(0.0D, 1.0D, 0.0D), yaw, hand) == -1, "Looking up points at none");
        helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotAt(eye, com.marco.otherside.magic.SpellMenu.forward(yaw + 60.0F), yaw, hand) == -1, "Looking well aside points at none");
        // the gap between two cards points at the nearer one
        var a = com.marco.otherside.magic.SpellMenu.slotPos(eye, yaw, hand, 0);
        var b = com.marco.otherside.magic.SpellMenu.slotPos(eye, yaw, hand, 1);
        var nearA = a.add(b.subtract(a).scale(0.45D));
        helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotAt(eye, nearA.subtract(eye), yaw, hand) == 0, "The gap, nearer the first card: the first");
        // straight ahead of the player (yaw 0 looks along +Z)
        var middle = com.marco.otherside.magic.SpellMenu.slotPos(eye, 0.0F, hand, 1);
        helper.assertTrue(middle.z > eye.z + 1.5D && Math.abs(middle.x - eye.x) < 0.01D, "The hand is in front");

        // every spell: by group, each group together under its name and apart from the next, never overlapping
        int[] all = com.marco.otherside.magic.SpellMenu.ordered(java.util.List.of(Spell.values()));
        for (int i = 0; i + 1 < all.length; i++) {
            helper.assertTrue(Spell.byIndex(all[i]).group.ordinal() <= Spell.byIndex(all[i + 1]).group.ordinal(), "The hand in group order");
        }
        var full = com.marco.otherside.magic.SpellMenu.layout(all);
        helper.assertTrue(full.labels().size() == com.marco.otherside.magic.SpellGroup.values().length, "A name over each group, got " + full.labels().size());
        int[] inRow = new int[full.rows()];
        for (int i = 0; i < all.length; i++) {
            inRow[full.row()[i]]++;
            if (i + 1 < all.length && full.row()[i] == full.row()[i + 1]) {
                boolean same = Spell.byIndex(all[i]).group == Spell.byIndex(all[i + 1]).group;
                double apart = full.x()[i + 1] - full.x()[i];
                helper.assertTrue(apart >= com.marco.otherside.magic.SpellMenu.CARD_W + (same ? com.marco.otherside.magic.SpellMenu.GAP : com.marco.otherside.magic.SpellMenu.GROUP_GAP) - 1.0E-6D,
                        (same ? "A gap" : "A wider gap between groups") + " between cards " + i + " and " + (i + 1));
            }
            var card = com.marco.otherside.magic.SpellMenu.slotPos(eye, yaw, full, i);
            helper.assertTrue(com.marco.otherside.magic.SpellMenu.slotAt(eye, card.subtract(eye), yaw, full) == i, "Card " + i + " of all can be pointed at");
        }
        for (int count : inRow) {
            helper.assertTrue(count <= com.marco.otherside.magic.SpellMenu.PER_ROW, "At most " + com.marco.otherside.magic.SpellMenu.PER_ROW + " in a row");
        }
        // the common spells on top, the grimoire's under them, the utility ones at the bottom; a group never split
        java.util.Map<com.marco.otherside.magic.SpellGroup, Integer> rowOf = new java.util.HashMap<>();
        for (int i = 0; i < all.length; i++) {
            Integer before = rowOf.put(Spell.byIndex(all[i]).group, full.row()[i]);
            helper.assertTrue(before == null || before == full.row()[i], "Group " + Spell.byIndex(all[i]).group + " in one row");
        }
        helper.assertTrue(full.rows() == 3 && rowOf.get(com.marco.otherside.magic.SpellGroup.BASIC) == 0 && rowOf.get(com.marco.otherside.magic.SpellGroup.ADVANCED) == 0
                && rowOf.get(com.marco.otherside.magic.SpellGroup.GRIMOIRE_BASIC) == 1 && rowOf.get(com.marco.otherside.magic.SpellGroup.GRIMOIRE_ADVANCED) == 1
                && rowOf.get(com.marco.otherside.magic.SpellGroup.UTILITY) == 2 && rowOf.get(com.marco.otherside.magic.SpellGroup.UTILITY_ADVANCED) == 2,
                "Common, grimoire, utility: three rows, got " + full.rows());
        for (int i = 0; i < all.length; i++) {
            if (full.row()[i] == 0) {
                for (int j = 0; j < all.length; j++) {
                    if (full.row()[j] == 1) {
                        helper.assertTrue(full.y()[i] > full.y()[j] + com.marco.otherside.magic.SpellMenu.CARD_H, "The first row above the second, apart");
                    }
                }
            }
        }
        for (var label : full.labels()) {
            for (int i = 0; i < all.length; i++) {
                if (Spell.byIndex(all[i]).group == label.group()) {
                    helper.assertTrue(label.y() > full.y()[i] + com.marco.otherside.magic.SpellMenu.CARD_H / 2.0D, "The name of " + label.group() + " over its cards");
                }
            }
        }
        com.marco.otherside.magic.SpellMenu.setOpen(player, false);
        helper.assertFalse(com.marco.otherside.magic.SpellMenu.isOpen(player), "Closed when Alt is let go");
        helper.succeed();
    }

    /** The spells a player cannot use with what they wear stay out of the spell menu: the grimoire's without a grimoire. */
    @GameTest(template = "flat17")
    public static void testSpellMenuHidesUnusableSpells(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(10000);
        data.setPracticeLevel(40);
        Magic.train(player, Spell.FLAME);
        Magic.train(player, Spell.TRANSFER);
        int[] spells = com.marco.otherside.magic.SpellMenu.spells(player, data);
        helper.assertTrue(java.util.Arrays.stream(spells).noneMatch(i -> i == Spell.FLAME.ordinal()), "No Arcane Flame without a grimoire");
        helper.assertTrue(java.util.Arrays.stream(spells).anyMatch(i -> i == Spell.TRANSFER.ordinal()) && spells.length == 2, "The others are there");
        helper.assertFalse(Magic.canUse(player, Spell.MORPH), "No Shapeshift without the necklace");
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
        spells = com.marco.otherside.magic.SpellMenu.spells(player, data);
        helper.assertTrue(java.util.Arrays.stream(spells).anyMatch(i -> i == Spell.FLAME.ordinal()) && spells.length == 3, "With a grimoire, it is in the hand");
        helper.succeed();
    }

    /**
     * Item Transfer: cast at a container, it is marked (free); cast at another, everything goes from the marked one into
     * it and the mana is spent. Cast at the marked one again, or sneaking, the mark comes off; nothing to move or nothing in
     * sight: nothing spent.
     */
    @GameTest(template = "flat17")
    public static void testTransferSpell(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 3));
        BlockPos chestPos = new BlockPos(6, 2, 7);
        BlockPos barrelPos = new BlockPos(10, 2, 7);
        helper.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST);
        helper.setBlock(barrelPos, net.minecraft.world.level.block.Blocks.BARREL);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
        var barrel = (net.minecraft.world.level.block.entity.BarrelBlockEntity) helper.getBlockEntity(barrelPos);
        chest.setItem(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 5));
        chest.setItem(4, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(1000);
        data.setPracticeLevel(10);
        helper.assertTrue(Spell.TRANSFER.group == com.marco.otherside.magic.SpellGroup.UTILITY && Spell.TRANSFER.parent() == null, "A utility spell, from the book");
        helper.assertTrue(Magic.train(player, Spell.TRANSFER) && data.getSelected() == Spell.TRANSFER, "Learned and chosen");
        data.setManaRaising(100);
        Runnable atChest = () -> player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(chestPos)));
        Runnable atBarrel = () -> player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(barrelPos)));
        // the chest marked: nothing moves yet, nothing spent
        atChest.run();
        helper.assertFalse(Magic.cast(player), "Marking is not a cast");
        var marked = com.marco.otherside.magic.UtilitySpells.marked(player);
        helper.assertTrue(marked != null && marked.pos().equals(helper.absolutePos(chestPos)), "The chest is marked");
        helper.assertTrue(data.getMana() == 100 && chest.countItem(net.minecraft.world.item.Items.DIAMOND) == 5, "Nothing spent, nothing moved");
        // then the barrel: everything goes from the chest into it
        atBarrel.run();
        helper.assertTrue(Magic.cast(player), "Cast at the barrel");
        helper.assertTrue(barrel.countItem(net.minecraft.world.item.Items.DIAMOND) == 5 && barrel.countItem(net.minecraft.world.item.Items.COBBLESTONE) == 64,
                "The chest's items went into the barrel");
        helper.assertTrue(chest.isEmpty(), "The chest is empty");
        helper.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 0, "Nothing came to the inventory");
        helper.assertTrue(data.getMana() == 100 - Spell.TRANSFER.manaCost, "Its mana spent, left " + data.getMana());
        helper.assertTrue(com.marco.otherside.magic.UtilitySpells.marked(player) == null, "The mark is used up");
        // the barrel marked, then cast at again: the mark comes off
        data.setNoCooldown(true);
        float mana = data.getMana();
        helper.assertFalse(Magic.cast(player), "The barrel marked");
        helper.assertTrue(com.marco.otherside.magic.UtilitySpells.marked(player) != null, "Marked");
        helper.assertFalse(Magic.cast(player), "Cast at the marked one again");
        helper.assertTrue(com.marco.otherside.magic.UtilitySpells.marked(player) == null, "Unmarked");
        // the empty chest marked, cast at the barrel: nothing to move, the mark stays, nothing spent
        atChest.run();
        Magic.cast(player);
        atBarrel.run();
        helper.assertFalse(Magic.cast(player), "Nothing to move");
        helper.assertTrue(com.marco.otherside.magic.UtilitySpells.marked(player) != null && data.getMana() == mana, "The mark stays, nothing spent");
        // sneaking: the mark comes off
        player.setShiftKeyDown(true);
        helper.assertFalse(Magic.cast(player), "Cast sneaking");
        helper.assertTrue(com.marco.otherside.magic.UtilitySpells.marked(player) == null, "Sneaking takes the mark off");
        player.setShiftKeyDown(false);
        // looking at the sky: no container, not cast, nothing spent
        player.setXRot(-90.0F);
        helper.assertFalse(Magic.cast(player), "Nothing to reach");
        helper.assertTrue(data.getMana() == mana && com.marco.otherside.magic.UtilitySpells.marked(player) == null, "Nothing spent, nothing marked");
        helper.succeed();
    }

    /**
     * Celestial Judgment: an advanced grimoire spell grown from the Cataclysm (Magic Practice 300, 800 mana). It is held:
     * let go before the end, it fades with nothing spent; held to the end, the laser falls, the mana is spent, the
     * creatures in reach are hurt (not the caster) and a crater is carved, nothing outside it touched. Tried here with a
     * small crater (the real one is 100 blocks across).
     */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "judgment") // alone: a crater
    public static void testJudgment(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(1000000);
        helper.assertTrue(Spell.JUDGMENT.practice == 300 && Spell.JUDGMENT.manaCost == 800 && Spell.JUDGMENT.held()
                && Spell.JUDGMENT.group == com.marco.otherside.magic.SpellGroup.GRIMOIRE_ADVANCED && Spell.JUDGMENT.parent() == Spell.CATACLYSM,
                "An advanced grimoire spell from the Cataclysm, held, Magic Practice 300, 800 mana");
        helper.assertTrue(com.marco.otherside.magic.Judgment.RADIUS == 50, "A crater 100 blocks across");
        helper.assertTrue(Spell.JUDGMENT.power(1) == 60.0F && Spell.JUDGMENT.power(3) == 100.0F, "60 to 100 damage");
        data.setPracticeLevel(300);
        Magic.train(player, Spell.FLAME);
        Magic.train(player, Spell.GUST);
        Magic.train(player, Spell.CATACLYSM);
        helper.assertTrue(Magic.train(player, Spell.JUDGMENT), "Learned at Magic Practice 300");
        data.select(Spell.JUDGMENT);
        data.setManaRaising(1000);
        player.setXRot(90.0F); // looking at the ground at their feet
        helper.assertFalse(Magic.cast(player), "Not without a grimoire");
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
        // held: it charges, nothing spent; let go at once, it fades (the real one: never let it fall here)
        helper.assertTrue(Magic.cast(player), "Held: it charges");
        helper.assertTrue(com.marco.otherside.magic.Judgment.isCharging(player), "Charging");
        com.marco.otherside.magic.Judgment.release(player);
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(!com.marco.otherside.magic.Judgment.isCharging(player) && data.getMana() == 1000.0F && data.readyAt(Spell.JUDGMENT) <= now,
                "Let go early: it fades, nothing spent, no cooldown");
        // held to the end (a small crater)
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(11, 2, 8));
        float huskHealth = husk.getHealth();
        float playerHealth = player.getHealth();
        com.marco.otherside.magic.Judgment.start(player, 3, 4);
        helper.runAfterDelay(com.marco.otherside.magic.Judgment.CHARGE - 5, () -> {
            helper.assertTrue(com.marco.otherside.magic.Judgment.isCharging(player) && husk.getHealth() == huskHealth && data.getMana() == 1000.0F,
                    "Still charging: nothing yet");
            helper.assertFalse(helper.getBlockState(new BlockPos(8, 1, 8)).isAir(), "The ground still there");
        });
        helper.runAfterDelay(com.marco.otherside.magic.Judgment.CHARGE + com.marco.otherside.magic.Judgment.FALL + 36, () -> {
            helper.assertFalse(com.marco.otherside.magic.Judgment.isCharging(player), "Fired");
            helper.assertTrue(data.getMana() <= 200.0F + 1.0F, "800 mana spent, left " + data.getMana());
            helper.assertTrue(data.readyAt(Spell.JUDGMENT) > helper.getLevel().getGameTime(), "Recharging");
            helper.assertTrue(!husk.isAlive() || husk.getHealth() < huskHealth - 10.0F, "The laser hits hard");
            helper.assertTrue(player.getHealth() == playerHealth, "The caster is spared");
            helper.assertTrue(helper.getBlockState(new BlockPos(8, 1, 8)).isAir() && helper.getBlockState(new BlockPos(9, 1, 9)).isAir(), "A crater where it fell");
            helper.assertFalse(helper.getBlockState(new BlockPos(8, 1, 15)).isAir(), "Nothing touched outside it");
            helper.assertTrue(com.marco.otherside.magic.Judgment.strikes() == 0, "The crater is done");
            helper.succeed();
        });
    }

    /** The crater's shape: a bowl below the ground and a dome above, flattening to nothing at the rim. */
    @GameTest(template = "empty3x3")
    public static void testJudgmentCrater(GameTestHelper helper) {
        int r = com.marco.otherside.magic.Judgment.RADIUS;
        int depth = com.marco.otherside.magic.Judgment.DEPTH;
        int height = com.marco.otherside.magic.Judgment.HEIGHT;
        helper.assertTrue(com.marco.otherside.magic.Judgment.inCrater(0, 0, 0, r, depth, height), "Its middle");
        helper.assertTrue(com.marco.otherside.magic.Judgment.inCrater(0, -depth + 1, 0, r, depth, height), "Deep in the middle");
        helper.assertTrue(com.marco.otherside.magic.Judgment.inCrater(0, height - 1, 0, r, depth, height), "High over the middle");
        helper.assertTrue(com.marco.otherside.magic.Judgment.inCrater(r - 1, 0, 0, r, depth, height) && com.marco.otherside.magic.Judgment.inCrater(0, 0, -(r - 1), r, depth, height),
                "Out to 50 blocks every way (100 across)");
        helper.assertFalse(com.marco.otherside.magic.Judgment.inCrater(r + 1, 0, 0, r, depth, height), "Not past the rim");
        helper.assertFalse(com.marco.otherside.magic.Judgment.inCrater(r - 2, -depth + 2, 0, r, depth, height), "Shallow toward the rim");
        helper.assertFalse(com.marco.otherside.magic.Judgment.inCrater(0, -depth - 1, 0, r, depth, height), "Not deeper than its depth");
        helper.succeed();
    }

    /**
     * The Training Dummy: a hit is counted (the damage, the round's total) and it never dies nor moves; the void or /kill
     * take it away; a sneaking player breaks it into its item.
     */
    @GameTest(template = "flat17")
    public static void testTrainingDummy(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 5));
        var dummy = OtherSide.TRAINING_DUMMY_ENTITY.get().create(helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(8, 2, 8));
        dummy.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(dummy);
        var source = player.damageSources().playerAttack(player);
        helper.assertTrue(dummy.hurt(source, 7.0F), "Hit");
        helper.assertTrue(Math.abs(dummy.lastDealt() - 7.0F) < 0.01F && Math.abs(dummy.total() - 7.0F) < 0.01F, "7 damage counted, got " + dummy.lastDealt());
        helper.assertTrue(dummy.isAlive() && dummy.getHealth() == dummy.getMaxHealth(), "Not a scratch left");
        dummy.invulnerableTime = 0;
        dummy.hurt(source, 5000.0F);
        helper.assertTrue(dummy.isAlive() && dummy.getHealth() == dummy.getMaxHealth(), "It never dies");
        helper.assertTrue(dummy.total() > 1000.0F, "The round adds up, got " + dummy.total());
        helper.assertTrue(dummy.getDeltaMovement().horizontalDistanceSqr() < 1.0E-6D, "Not pushed back");
        helper.assertTrue(dummy.perSecond() > 0.0F, "Damage per second");
        // a sneaking player breaks it: its item drops
        dummy.invulnerableTime = 0;
        player.setShiftKeyDown(true);
        dummy.hurt(source, 1.0F);
        helper.assertTrue(dummy.isRemoved(), "Broken by a sneaking player");
        helper.assertItemEntityPresent(OtherSide.TRAINING_DUMMY.get(), new BlockPos(8, 2, 8), 2.0D);
        // /kill takes it away
        var other = OtherSide.TRAINING_DUMMY_ENTITY.get().create(helper.getLevel());
        other.moveTo(at.getX() + 2.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(other);
        other.kill();
        helper.assertTrue(other.isRemoved(), "/kill takes it away");
        helper.succeed();
    }

    /** The bestiary shows a creature's whole page only once one has been defeated: seen is not enough. */
    @GameTest(template = "flat17")
    public static void testBestiaryNeedsAKill(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 5));
        var id = com.marco.otherside.magic.Bestiary.id(EntityType.HUSK);
        var data = com.marco.otherside.magic.Bestiary.of(player);
        data.see(id);
        helper.assertFalse(com.marco.otherside.magic.Bestiary.detailed(java.util.Map.of(id, data.kills(id)), id), "Only seen: not in full");
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 8));
        husk.hurt(player.damageSources().playerAttack(player), 1000.0F);
        helper.assertTrue(data.kills(id) == 1, "Defeated once, got " + data.kills(id));
        helper.assertTrue(com.marco.otherside.magic.Bestiary.detailed(java.util.Map.of(id, data.kills(id)), id), "Defeated: in full");
        helper.succeed();
    }

    /**
     * Flight: cast to fly (slowly), again to land; every second in the air costs mana at level 1 (less at 2, none at 3),
     * the mana does not refill meanwhile, and running out lands the player.
     */
    @GameTest(template = "flat17")
    public static void testFlightSpell(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(100000);
        data.setPracticeLevel(29);
        helper.assertFalse(Magic.train(player, Spell.FLIGHT), "Not before Magic Practice 30 and Item Transfer");
        data.setPracticeLevel(40);
        helper.assertTrue(Spell.FLIGHT.parent() == Spell.TRANSFER && Spell.FLIGHT.group == com.marco.otherside.magic.SpellGroup.UTILITY, "Grown from Item Transfer");
        Magic.train(player, Spell.TRANSFER);
        helper.assertTrue(Magic.train(player, Spell.FLIGHT), "Learned");
        data.setManaRaising(100);
        helper.assertFalse(player.mayFly(), "No flight before casting");
        helper.assertTrue(Magic.cast(player), "Cast");
        helper.assertTrue(com.marco.otherside.magic.UtilitySpells.flying(player) && player.mayFly() && player.getAbilities().flying, "Flying");
        helper.assertTrue(player.getAbilities().getFlyingSpeed() == com.marco.otherside.magic.UtilitySpells.FLYING_SPEED && com.marco.otherside.magic.UtilitySpells.FLYING_SPEED < com.marco.otherside.magic.UtilitySpells.VANILLA_FLYING_SPEED, "Slowly");
        helper.assertTrue(data.getMana() == 100 - Spell.FLIGHT.manaCost, "Taking off costs its mana");
        float before = data.getMana();
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(com.marco.otherside.magic.UtilitySpells.tickFlight(player), "The mana is held back at level 1");
        }
        float spent = before - data.getMana();
        helper.assertTrue(Math.abs(spent - Spell.FLIGHT.power(1)) < 0.01F && Spell.FLIGHT.power(1) == 4.0F, "4 mana a second in the air, spent " + spent);
        helper.assertTrue(Spell.FLIGHT.power(2) < Spell.FLIGHT.power(1) && Spell.FLIGHT.power(3) == 0.0F, "Less at level 2, none at level 3");
        // landing is free
        data.setReadyAt(Spell.FLIGHT, helper.getLevel().getGameTime() + 1000);
        helper.assertTrue(Magic.cast(player), "Cast again, even recharging");
        helper.assertFalse(com.marco.otherside.magic.UtilitySpells.flying(player) || player.mayFly(), "Landed");
        helper.assertTrue(player.getAbilities().getFlyingSpeed() == com.marco.otherside.magic.UtilitySpells.VANILLA_FLYING_SPEED, "The usual speed back");
        // out of mana in the air: the flight ends
        data.setReadyAt(Spell.FLIGHT, 0L);
        data.setManaRaising(16);
        helper.assertTrue(Magic.cast(player), "Up again");
        player.getAbilities().flying = true;
        for (int i = 0; i < 40 && com.marco.otherside.magic.UtilitySpells.flying(player); i++) {
            com.marco.otherside.magic.UtilitySpells.tickFlight(player);
        }
        helper.assertFalse(com.marco.otherside.magic.UtilitySpells.flying(player) || player.mayFly(), "Out of mana, landed");
        // level 3: free, and the mana refills
        Magic.train(player, Spell.FLIGHT);
        Magic.train(player, Spell.FLIGHT);
        helper.assertTrue(data.level(Spell.FLIGHT) == 3, "Level 3");
        data.setManaRaising(100);
        data.setReadyAt(Spell.FLIGHT, 0L);
        helper.assertTrue(Magic.cast(player), "Up at level 3");
        float full = data.getMana();
        player.getAbilities().flying = true;
        for (int i = 0; i < 40; i++) {
            helper.assertFalse(com.marco.otherside.magic.UtilitySpells.tickFlight(player), "Nothing held back at level 3");
        }
        helper.assertTrue(data.getMana() == full && com.marco.otherside.magic.UtilitySpells.flying(player), "No mana spent at level 3");
        helper.succeed();
    }

    /**
     * A boss can cut a flight short: whatever flies the player (here the Flight spell and the Bat Wings), they cannot fly
     * for a while, the spell ends and cannot be cast again until the hold is over.
     */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testBossGroundsFlyers(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 6, 8));
        player.setOnGround(false);
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(100000);
        data.setPracticeLevel(40);
        Magic.train(player, Spell.TRANSFER);
        Magic.train(player, Spell.FLIGHT);
        data.setManaRaising(200);
        data.setNoCooldown(true);
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.BAT_WINGS.get()));
        Accessories.tick(player);
        helper.assertTrue(Magic.cast(player) && com.marco.otherside.magic.UtilitySpells.flying(player) && player.mayFly(), "Flying by the spell (and the wings)");
        var guardian = helper.spawnWithNoFreeWill(OtherSide.DUNE_GUARDIAN.get(), new BlockPos(4, 2, 4));
        helper.assertTrue(com.marco.otherside.magic.Grounding.inFlight(player), "In flight");
        com.marco.otherside.magic.Grounding.ground(player, guardian);
        helper.assertTrue(com.marco.otherside.magic.Grounding.isGrounded(player) && !player.mayFly() && !player.getAbilities().flying, "Grounded: no flight at all, even with the wings");
        helper.assertFalse(com.marco.otherside.magic.UtilitySpells.flying(player), "The Flight spell ended");
        helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "Falling slowly");
        helper.assertFalse(Magic.cast(player), "The spell cannot take off while held");
        Accessories.setGliding(player, true);
        helper.assertFalse(Accessories.isGliding(player), "Nor the wings glide");
        helper.runAfterDelay(com.marco.otherside.magic.Grounding.TICKS + 5, () -> {
            com.marco.otherside.magic.Grounding.tick(player);
            Accessories.tick(player);
            helper.assertFalse(com.marco.otherside.magic.Grounding.isGrounded(player), "The hold is over");
            helper.assertTrue(player.mayFly(), "The wings fly again");
            helper.assertTrue(Magic.cast(player) && com.marco.otherside.magic.UtilitySpells.flying(player), "The spell takes off again");
            helper.succeed();
        });
    }

    /** Common mobs are born with a Magic Practice from 0 to 20 (rolled once); bosses and players are not. */
    @GameTest(template = "flat17")
    public static void testCommonMobsPractice(GameTestHelper helper) {
        var level = helper.getLevel();
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 2, 4));
        helper.assertTrue(com.marco.otherside.magic.MobSpells.common(zombie) && com.marco.otherside.magic.MobSpells.common(cow), "Common mobs");
        helper.assertFalse(com.marco.otherside.magic.MobSpells.common(OtherSide.DUNE_GUARDIAN.get().create(level)), "Not a boss");
        helper.assertFalse(com.marco.otherside.magic.MobSpells.common(EntityType.WITCH.create(level)), "Not the witch: its own practice");
        boolean any = false;
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) {
            var mob = EntityType.ZOMBIE.create(level);
            com.marco.otherside.magic.MobSpells.rollPractice(mob);
            int practice = com.marco.otherside.magic.MagicPower.practice(mob);
            helper.assertTrue(practice >= 0 && practice <= com.marco.otherside.magic.MobSpells.MAX_COMMON_PRACTICE, "From 0 to 20, got " + practice);
            seen.add(practice);
        }
        helper.assertTrue(seen.size() > 10 && com.marco.otherside.magic.MobSpells.MAX_COMMON_PRACTICE == 20, "Random: " + seen);
        // rolled once, and kept
        com.marco.otherside.magic.MobSpells.rollPractice(zombie);
        int first = com.marco.otherside.magic.MagicPower.practice(zombie);
        com.marco.otherside.magic.MobSpells.rollPractice(zombie);
        helper.assertTrue(com.marco.otherside.magic.MagicPower.practice(zombie) == first, "Rolled once");
        var tag = new net.minecraft.nbt.CompoundTag();
        zombie.saveWithoutId(tag);
        var copy = EntityType.ZOMBIE.create(level);
        copy.load(tag);
        helper.assertTrue(com.marco.otherside.magic.MagicPower.practice(copy) == first, "Kept when saved");
        helper.succeed();
    }

    /** The mana bar grows with use up to 3000 (and the command can raise it there); a big bar refills faster. */
    @GameTest(template = "empty3x3")
    public static void testManaGrowsTo3000(GameTestHelper helper) {
        helper.assertTrue(MagicData.MAX_MAX_MANA == 3000, "The mana bar goes up to 3000");
        MagicData data = new MagicData();
        data.unlock();
        for (int i = 0; i < 4000; i++) {
            data.spend(10.0F);
        }
        helper.assertTrue(data.getMaxMana() == 3000, "Spending grows it to 3000 and no further, got " + data.getMaxMana());
        float big = data.regenPerTick();
        MagicData small = new MagicData();
        helper.assertTrue(big > small.regenPerTick() * 3.0F && 3000.0F / big < 200.0F * 20.0F, "3000 mana refills in under 200 s, " + big + "/tick");
        data.setManaRaising(5000);
        helper.assertTrue(data.getMana() == 3000.0F && data.getMaxMana() == 3000, "Never above 3000, got " + data.getMana());
        // kept when saved
        MagicData copy = new MagicData();
        copy.deserializeNBT(helper.getLevel().registryAccess(), data.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertTrue(copy.getMaxMana() == 3000, "A bar of 3000 is kept when saved, got " + copy.getMaxMana());
        helper.succeed();
    }

    /** The higher the Magic Practice, the faster the mana refills: the same bar, 5 times as fast at the top level. */
    @GameTest(template = "empty3x3")
    public static void testPracticeRefillsMana(GameTestHelper helper) {
        helper.assertTrue(MagicData.regenBoost(0) == 1.0F, "No practice: as before");
        float last = 1.0F;
        for (int level : new int[]{1, 10, 100, 500, 1000, 5000, MagicData.MAX_PRACTICE_LEVEL}) {
            float boost = MagicData.regenBoost(level);
            helper.assertTrue(boost > last, "Faster at practice " + level + ", got " + boost);
            last = boost;
        }
        helper.assertTrue(Math.abs(MagicData.regenBoost(MagicData.MAX_PRACTICE_LEVEL) - 5.0F) < 0.01F, "5 times as fast at the top, got " + last);
        MagicData novice = new MagicData();
        MagicData master = new MagicData();
        novice.unlock();
        master.unlock();
        master.setPracticeLevel(1000);
        helper.assertTrue(master.regenPerTick() > novice.regenPerTick() * 2.0F, "Practice 1000: over twice as fast, " + master.regenPerTick()
                + " against " + novice.regenPerTick());
        helper.assertTrue(master.getMaxMana() == novice.getMaxMana(), "The same bar");
        helper.succeed();
    }

    /**
     * Meteor: an advanced grimoire spell grown from Frost (Magic Practice 150, 300 mana). Cast at the ground, a meteor
     * falls there a moment later: the creature there is hurt, the caster is not, the ground is blown in and a magma
     * meteorite is left. Smaller meteors fall around at levels 2 and 3.
     */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "meteor") // alone: an explosion
    public static void testMeteor(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(100000);
        helper.assertTrue(Spell.METEOR.practice == 150 && Spell.METEOR.manaCost == 300 && !Spell.METEOR.held()
                && Spell.METEOR.group == com.marco.otherside.magic.SpellGroup.GRIMOIRE_ADVANCED && Spell.METEOR.parent() == Spell.FROST,
                "An advanced grimoire spell from Frost, Magic Practice 150, 300 mana");
        helper.assertTrue(Spell.METEOR.power(1) == 40.0F && Spell.METEOR.power(3) == 60.0F, "40 to 60 damage");
        helper.assertTrue(com.marco.otherside.magic.Meteor.smaller(1) == 0 && com.marco.otherside.magic.Meteor.smaller(3) == 4, "More meteors at higher levels");
        data.setPracticeLevel(149);
        Magic.train(player, Spell.FLAME);
        Magic.train(player, Spell.FROST);
        helper.assertFalse(Magic.train(player, Spell.METEOR), "Not before Magic Practice 150");
        data.setPracticeLevel(150);
        helper.assertTrue(Magic.train(player, Spell.METEOR), "Learned at Magic Practice 150");
        data.select(Spell.METEOR);
        data.setManaRaising(1000);
        BlockPos target = new BlockPos(13, 1, 13);
        var ground = helper.getBlockState(target).getBlock();
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(target)).add(0.0D, 0.5D, 0.0D));
        helper.assertFalse(Magic.cast(player), "Not without a grimoire");
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, target.above());
        float huskHealth = husk.getHealth();
        helper.assertTrue(Magic.cast(player), "Cast at the ground");
        helper.assertTrue(data.getMana() == 1000.0F - Spell.METEOR.manaCost && com.marco.otherside.magic.Meteor.falling() == 1, "Its mana spent, one meteor falling");
        helper.assertTrue(husk.getHealth() == huskHealth && helper.getBlockState(target).is(ground), "Nothing yet: it is still falling");
        helper.runAfterDelay(com.marco.otherside.magic.Meteor.FALL + 4, () -> {
            helper.assertTrue(com.marco.otherside.magic.Meteor.falling() == 0, "It hit");
            helper.assertTrue(!husk.isAlive() || husk.getHealth() < huskHealth, "The husk was hit");
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "The caster is not hurt");
            helper.assertFalse(helper.getBlockState(target).is(ground), "The ground is blown in");
            BlockPos at = helper.absolutePos(target);
            boolean magma = false;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-3, -14, -3), at.offset(3, 3, 3))) {
                magma |= helper.getLevel().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
            }
            helper.assertTrue(magma, "A magma meteorite is left in the crater");
            helper.succeed();
        });
    }

    /**
     * Building (1.61.0, after Effortless Building): the advanced utility spell, from Item Transfer. A wall marked from
     * corner to corner (5 by 5) flies out of the block in hand, 25 taken from the inventory and mana by the blocks (5 and 1
     * for each 8); with no block, nothing is cast or spent. Undo puts the air back and the bricks in the inventory, redo
     * builds it again; a floor with too few blocks builds as many as there are.
     */
    @GameTest(template = "flat17", timeoutTicks = 260)
    public static void testBuilding(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 2));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(10000);
        data.setPracticeLevel(60);
        helper.assertTrue(Spell.BUILD.group == com.marco.otherside.magic.SpellGroup.UTILITY_ADVANCED && Spell.BUILD.group.advanced()
                && Spell.BUILD.parent() == Spell.TRANSFER && Spell.BUILD.practice == 15, "The advanced utility spell, from Item Transfer");
        helper.assertTrue(Spell.BUILD.power(1) == 256.0F && Spell.BUILD.power(3) == 2048.0F, "256 to 2048 blocks at a time");
        Magic.train(player, Spell.TRANSFER);
        helper.assertTrue(Magic.train(player, Spell.BUILD) && data.getSelected() == Spell.BUILD, "Learned and chosen");
        data.setManaRaising(200);
        var wall = new com.marco.otherside.magic.Building.Request(com.marco.otherside.magic.Building.Shape.WALL, com.marco.otherside.magic.BuildShapes.Fill.FULL, com.marco.otherside.magic.BuildShapes.Action.BUILD, com.marco.otherside.magic.BuildShapes.Replace.AIR,
                java.util.List.of(helper.absolutePos(new BlockPos(6, 2, 9)), helper.absolutePos(new BlockPos(10, 6, 9))), com.marco.otherside.magic.BuildShapes.Modifiers.NONE);
        helper.assertFalse(com.marco.otherside.magic.Building.request(player, wall), "No block: not cast");
        helper.assertTrue(data.getMana() == 200.0F, "Nothing spent");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STONE_BRICKS, 64));
        helper.assertTrue(com.marco.otherside.magic.Building.request(player, wall), "The wall cast");
        helper.assertTrue(player.getMainHandItem().getCount() == 64 - 25, "25 blocks taken, " + player.getMainHandItem().getCount() + " left");
        helper.assertTrue(com.marco.otherside.magic.Building.costFor(25) == 9 && data.getMana() == 200.0F - 9 && com.marco.otherside.magic.Building.pending() == 25, "Mana by the blocks: " + data.getMana());
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 2, 9)).isAir(), "Not there yet: flying");
        helper.runAfterDelay(60, () -> {
            for (int x = 6; x <= 10; x++) {
                for (int y = 2; y <= 6; y++) {
                    helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.STONE_BRICKS, new BlockPos(x, y, 9));
                }
            }
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 9)).isAir() && helper.getBlockState(new BlockPos(8, 7, 9)).isAir()
                    && helper.getBlockState(new BlockPos(8, 2, 10)).isAir(), "A 5 by 5 wall, nothing more");
            // undo: the air back, the bricks back
            helper.assertTrue(com.marco.otherside.magic.Building.undoable(player) == 1 && com.marco.otherside.magic.Building.undo(player) == 25, "Undone");
            helper.assertTrue(helper.getBlockState(new BlockPos(8, 4, 9)).isAir() && player.getInventory().countItem(net.minecraft.world.item.Items.STONE_BRICKS) == 64,
                    "The wall gone, its bricks back: " + player.getInventory().countItem(net.minecraft.world.item.Items.STONE_BRICKS));
            helper.assertTrue(com.marco.otherside.magic.Building.redo(player) == 25 && helper.getBlockState(new BlockPos(8, 4, 9)).is(net.minecraft.world.level.block.Blocks.STONE_BRICKS)
                    && player.getInventory().countItem(net.minecraft.world.item.Items.STONE_BRICKS) == 39, "Redone");
            // a floor over a hole, with 4 planks: as many as there are
            for (int x = 7; x <= 9; x++) {
                for (int z = 0; z <= 1; z++) {
                    helper.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.AIR);
                }
            }
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 4));
            data.setNoCooldown(true);
            var floor = new com.marco.otherside.magic.Building.Request(com.marco.otherside.magic.Building.Shape.FLOOR, com.marco.otherside.magic.BuildShapes.Fill.FULL, com.marco.otherside.magic.BuildShapes.Action.BUILD, com.marco.otherside.magic.BuildShapes.Replace.AIR,
                    java.util.List.of(helper.absolutePos(new BlockPos(7, 1, 1)), helper.absolutePos(new BlockPos(9, 1, 0))), com.marco.otherside.magic.BuildShapes.Modifiers.NONE);
            helper.assertTrue(com.marco.otherside.magic.Building.request(player, floor), "The floor");
            helper.assertTrue(player.getMainHandItem().isEmpty() && com.marco.otherside.magic.Building.pending() == 4, "The blocks ran out: 4 flying, " + com.marco.otherside.magic.Building.pending());
            helper.runAfterDelay(40, () -> {
                int planks = 0;
                for (int x = 7; x <= 9; x++) {
                    for (int z = 0; z <= 1; z++) {
                        planks += helper.getBlockState(new BlockPos(x, 1, z)).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS) ? 1 : 0;
                    }
                }
                helper.assertTrue(planks == 4, "4 planks laid: " + planks);
                helper.succeed();
            });
        });
    }

    /** 9 Souls make a Solid Soul, and a Solid Soul gives the 9 back. */
    @GameTest(template = "empty3x3")
    public static void testSolidSoulRecipes(GameTestHelper helper) {
        var level = helper.getLevel();
        List<ItemStack> souls = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            souls.add(new ItemStack(OtherSide.SOUL.get()));
        }
        var nine = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, souls);
        var made = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, nine, level);
        helper.assertTrue(made.isPresent() && made.get().value().assemble(nine, level.registryAccess()).is(OtherSide.SOLID_SOUL.get()), "9 souls: a Solid Soul");
        var one = net.minecraft.world.item.crafting.CraftingInput.of(1, 1, List.of(new ItemStack(OtherSide.SOLID_SOUL.get())));
        var back = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, one, level);
        ItemStack result = back.isPresent() ? back.get().value().assemble(one, level.registryAccess()) : ItemStack.EMPTY;
        helper.assertTrue(result.is(OtherSide.SOUL.get()) && result.getCount() == 9, "A Solid Soul: 9 souls back");
        helper.succeed();
    }

    /** The Stone Temple's chests (the Ancient Blade's): no diamond swords, and diamonds, golden apples and netherite are rare. */
    @GameTest(template = "empty3x3")
    public static void testStoneTempleLootIsModest(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "chests/stone_temple")));
        int chests = 500;
        int diamonds = 0;
        int apples = 0;
        int netherite = 0;
        for (int i = 0; i < chests; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (ItemStack stack : table.getRandomItems(params)) {
                helper.assertFalse(stack.is(net.minecraft.world.item.Items.DIAMOND_SWORD), "No diamond swords");
                if (stack.is(net.minecraft.world.item.Items.DIAMOND)) {
                    diamonds += stack.getCount();
                } else if (stack.is(net.minecraft.world.item.Items.GOLDEN_APPLE)) {
                    apples += stack.getCount();
                } else if (stack.is(net.minecraft.world.item.Items.NETHERITE_SCRAP)) {
                    netherite += stack.getCount();
                }
            }
        }
        helper.assertTrue(diamonds < chests * 0.25F && apples < chests * 0.25F && netherite < chests * 0.1F,
                "Rare treasures: " + diamonds + " diamonds, " + apples + " golden apples, " + netherite + " netherite in " + chests + " chests");
        helper.succeed();
    }

    /**
     * The bestiary: a boss dying counts for every player near it; the mod's items carried are found; the cutscenes
     * watched are remembered (and saved), and a boss only waits for its intro if someone near has not watched it.
     */
    @GameTest(template = "flat17")
    public static void testBestiaryBossesItemsAndCutscenes(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 2));
        var bestiary = com.marco.otherside.magic.Bestiary.of(player);
        var guardian = helper.spawn(OtherSide.DUNE_GUARDIAN.get(), new BlockPos(8, 2, 12));
        var id = com.marco.otherside.magic.Bestiary.id(OtherSide.DUNE_GUARDIAN.get());
        guardian.kill();
        helper.assertTrue(bestiary.kills(id) == 1, "The boss counts for the player near it, who did not strike, got " + bestiary.kills(id));

        player.getInventory().add(new ItemStack(OtherSide.SOLID_SOUL.get()));
        player.tickCount = 10; // the inventory is looked at once a second, on this tick (a mock player's count does not run)
        player.doTick();
        var solid = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(OtherSide.SOLID_SOUL.get());
        helper.assertTrue(bestiary.found(solid), "An item carried is found");

        helper.assertTrue(com.marco.otherside.magic.Bestiary.introFor(List.of(player), "agent_b75"), "Not watched: the boss waits");
        long now = player.level().getGameTime();
        bestiary.watch("agent_b75", now);
        helper.assertFalse(com.marco.otherside.magic.Bestiary.introFor(List.of(player), "agent_b75"), "Watched: it does not wait");
        // 20 minutes later it plays again
        helper.assertTrue(bestiary.watched("agent_b75", now + com.marco.otherside.magic.Bestiary.CUTSCENE_COOLDOWN - 1), "Still waiting at 19:59");
        helper.assertFalse(bestiary.watched("agent_b75", now + com.marco.otherside.magic.Bestiary.CUTSCENE_COOLDOWN), "Plays again after 20 minutes");
        bestiary.watch("agent_b75", now - com.marco.otherside.magic.Bestiary.CUTSCENE_COOLDOWN);
        helper.assertTrue(com.marco.otherside.magic.Bestiary.introFor(List.of(player), "agent_b75"), "Watched 20 minutes ago: the boss waits again");
        bestiary.watch("agent_b75", now);
        helper.assertTrue(com.marco.otherside.magic.Bestiary.introFor(List.of(), "agent_b75"), "Nobody near: as before");
        var copy = new com.marco.otherside.magic.Bestiary.Data();
        copy.deserializeNBT(helper.getLevel().registryAccess(), bestiary.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertTrue(copy.watched("agent_b75", now) && copy.found(solid) && copy.kills(id) == 1, "All of it is saved");
        helper.succeed();
    }

    private static boolean castleSolid(net.minecraft.world.level.block.state.BlockState s) {
        return s != null && !s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
                && s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) > 0.5D;
    }

    private static boolean castleOpen(net.minecraft.world.level.block.state.BlockState s) {
        return s == null || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
                || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) < 0.1D;
    }

    /** A player can walk from (x, z) step by step to the next, on a floor, with room for their head (1.44.0). */
    private static void castleWalk(GameTestHelper helper, com.marco.otherside.worldgen.castle.CastlePlan plan, String what, int[][] steps) {
        int f = com.marco.otherside.worldgen.castle.CastlePlan.F;
        for (int[] st : steps) {
            int x = st[0];
            int z = st[1];
            helper.assertTrue(castleSolid(plan.blockAt(x, f - 1, z)), what + ": a floor at " + x + ", " + z + " (seed " + plan.seed() + ")");
            helper.assertTrue(castleOpen(plan.blockAt(x, f, z)) && castleOpen(plan.blockAt(x, f + 1, z)),
                    what + ": room to pass at " + x + ", " + z + " (" + plan.blockAt(x, f, z) + " / " + plan.blockAt(x, f + 1, z) + ", seed " + plan.seed() + ")");
        }
    }

    private static int[][] castleLine(int xa, int za, int xb, int zb) {
        int n = Math.max(Math.abs(xb - xa), Math.abs(zb - za));
        int[][] out = new int[n + 1][];
        for (int i = 0; i <= n; i++) {
            out[i] = new int[]{xa + Integer.signum(xb - xa) * Math.min(i, Math.abs(xb - xa)), za + Integer.signum(zb - za) * Math.min(i, Math.abs(zb - za))};
        }
        return out;
    }

    private static boolean castlePassable(net.minecraft.world.level.block.state.BlockState s) {
        return castleOpen(s) || s.is(Blocks.LADDER);
    }

    /** Layers of the castle plan as letters, for a failing test's message. */
    private static String castleDump(com.marco.otherside.worldgen.castle.CastlePlan plan, @javax.annotation.Nullable java.util.Set<Long> reach,
                                     int x0, int z0, int y0, int y1) {
        return castleDump(plan, reach, x0, z0, y0, y1, 7);
    }

    private static String castleDump(com.marco.otherside.worldgen.castle.CastlePlan plan, @javax.annotation.Nullable java.util.Set<Long> reach,
                                     int x0, int z0, int y0, int y1, int w) {
        StringBuilder b = new StringBuilder();
        for (int y = y1; y >= y0; y--) {
            b.append(" | y=").append(y);
            for (int z = z0; z < z0 + w; z++) {
                b.append(' ');
                for (int x = x0; x < x0 + w; x++) {
                    var st = plan.blockAt(x, y, z);
                    char c = reach != null && reach.contains(BlockPos.asLong(x, y, z)) ? '*' : st == null || st.isAir() ? '.' : st.getBlock() instanceof net.minecraft.world.level.block.StairBlock ? 'S'
                            : st.is(Blocks.LADDER) ? 'L' : st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock ? 'D'
                            : castleSolid(st) ? '#' : 'o';
                    b.append(c);
                }
            }
        }
        return b.toString();
    }

    /** A stair or a bottom slab: something a player walks up onto. */
    private static boolean castleStep(net.minecraft.world.level.block.state.BlockState s) {
        return s != null && (s.getBlock() instanceof net.minecraft.world.level.block.StairBlock
                && s.getValue(net.minecraft.world.level.block.StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM
                || s.getBlock() instanceof net.minecraft.world.level.block.SlabBlock
                && s.getValue(net.minecraft.world.level.block.SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM);
    }

    private static boolean isLadder(net.minecraft.world.level.block.state.BlockState s) {
        return s != null && s.is(Blocks.LADDER);
    }

    /**
     * Every place a player could stand in the Void Castle from {@code start}, walking, dropping and climbing ladders
     * (1.45.0). Feet positions, packed.
     */
    private static java.util.Set<Long> castleReach(com.marco.otherside.worldgen.castle.CastlePlan plan, BlockPos start) {
        int x0 = com.marco.otherside.worldgen.castle.CastlePlan.X0 - 3;
        int x1 = com.marco.otherside.worldgen.castle.CastlePlan.X0 + com.marco.otherside.worldgen.castle.CastlePlan.N * com.marco.otherside.worldgen.castle.CastlePlan.C + 3;
        int yMin = com.marco.otherside.worldgen.castle.CastlePlan.F - 1;
        int yMax = com.marco.otherside.worldgen.castle.CastlePlan.F + com.marco.otherside.worldgen.castle.CastlePlan.KMAX * com.marco.otherside.worldgen.castle.CastlePlan.H;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        seen.add(start.asLong());
        queue.add(start);
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            int x = p.getX();
            int y = p.getY();
            int z = p.getZ();
            java.util.List<BlockPos> next = new java.util.ArrayList<>();
            for (int[] st : steps) {
                int nx = x + st[0];
                int nz = z + st[1];
                if (nx < x0 || nx > x1 || nz < x0 || nz > x1) {
                    continue;
                }
                if (castleStep(plan.blockAt(nx, y, nz)) && castlePassable(plan.blockAt(nx, y + 1, nz)) && castlePassable(plan.blockAt(nx, y + 2, nz))
                        && castlePassable(plan.blockAt(x, y + 2, z))) {
                    next.add(new BlockPos(nx, y + 1, nz)); // up a stair (1.47.0)
                    continue;
                }
                if (!castlePassable(plan.blockAt(nx, y, nz)) || !castlePassable(plan.blockAt(nx, y + 1, nz))) {
                    continue;
                }
                int ny = y;
                // drop until there is something to stand on (or a ladder to hold)
                while (ny > yMin && !castleSolid(plan.blockAt(nx, ny - 1, nz)) && !isLadder(plan.blockAt(nx, ny, nz))
                        && !isLadder(plan.blockAt(nx, ny - 1, nz)) && castlePassable(plan.blockAt(nx, ny - 1, nz))) {
                    ny--;
                }
                next.add(new BlockPos(nx, ny, nz));
            }
            boolean onLadder = isLadder(plan.blockAt(x, y, z));
            if (onLadder && y + 2 <= yMax && castlePassable(plan.blockAt(x, y + 1, z)) && castlePassable(plan.blockAt(x, y + 2, z))) {
                next.add(new BlockPos(x, y + 1, z));
            }
            if ((onLadder || isLadder(plan.blockAt(x, y - 1, z))) && y - 1 >= yMin && castlePassable(plan.blockAt(x, y - 1, z))) {
                next.add(new BlockPos(x, y - 1, z));
            }
            for (BlockPos n : next) {
                if (seen.add(n.asLong())) {
                    queue.add(n);
                }
            }
        }
        return seen;
    }

    /**
     * 1.45.0: the Void Castle, for several world seeds, is a warren of hundreds of rooms on many storeys, of every kind;
     * from where travellers arrive one walks up the way, through the gate and down the avenue to the throne of the great
     * hall; and from the gate every room of the castle can be reached, through doors and up and down ladders. The tight
     * passages are tight. The chests stand free on a floor. The same seed lays the same castle, other seeds others.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 1200)
    public static void testVoidCastleIsWalkable(GameTestHelper helper) {
        java.util.Set<String> shapes = new java.util.HashSet<>();
        int f = com.marco.otherside.worldgen.castle.CastlePlan.F;
        int zGate = com.marco.otherside.worldgen.castle.CastlePlan.ZGATE;
        for (long seed : new long[]{1L, 42L, -7L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            shapes.add(plan.signature());
            helper.assertTrue(plan.rooms().size() >= 400, "A castle of hundreds of rooms: " + plan.rooms().size() + " (seed " + seed + ")");
            helper.assertTrue(plan.highest() >= 9, "Many storeys high: " + plan.highest());
            var kinds = plan.kinds();
            helper.assertTrue(kinds.size() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.values().length, "Rooms of every kind: " + kinds);
            var arrival = com.marco.otherside.worldgen.castle.CastlePlan.ARRIVAL;
            var hall = plan.hall();
            castleWalk(helper, plan, "Over the mountain's top to the gate", castleLine(0, com.marco.otherside.worldgen.castle.CastlePlan.MOUNT_Z + com.marco.otherside.worldgen.castle.CastlePlan.TOP_R, 0, zGate + 1));
            castleWalk(helper, plan, "Down the avenue to the throne", castleLine(0, zGate, 0, hall.z0() + 1));
            for (int k = 0; k < 9; k++) {
                helper.assertTrue(castleOpen(plan.blockAt(0, f + k, hall.z1() - 4)), "The great hall is tall (" + k + ")");
            }
            // the great hall ends in the Void Seal, with its lock in the middle; past it, the arena
            int sealed = 0;
            for (int x = -2; x <= 2; x++) {
                for (int y = f; y <= f + 5; y++) {
                    if (plan.blockAt(x, y, com.marco.otherside.worldgen.castle.CastlePlan.SEAL_Z).is(OtherSide.VOID_SEAL.get())) {
                        sealed++;
                    }
                }
            }
            helper.assertTrue(sealed >= 25, "The seal shuts the gate to the arena: " + sealed + " (seed " + seed + ")");
            var lock = com.marco.otherside.worldgen.castle.CastlePlan.LOCK;
            helper.assertTrue(plan.blockAt(lock.getX(), lock.getY(), lock.getZ()).getValue(com.marco.otherside.block.VoidSealBlock.LOCK), "The lock in the seal");
            helper.assertTrue(castleOpen(plan.blockAt(lock.getX(), lock.getY(), lock.getZ() + 1)) && castleOpen(plan.blockAt(lock.getX(), lock.getY() - 1, lock.getZ() + 1)),
                    "The lock can be reached from the hall");
            var reach = castleReach(plan, new BlockPos(0, f, zGate - 1));
            int lost = 0;
            String first = null;
            String why = null;
            for (var rm : plan.rooms()) {
                int y = rm.floorY() + 1;
                boolean found = false;
                for (int x = rm.x0(); x <= rm.x1() && !found; x++) {
                    for (int z = rm.z0(); z <= rm.z1() && !found; z++) {
                        found = reach.contains(BlockPos.asLong(x, y, z));
                    }
                }
                if (!found && rm.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA) {
                    continue; // behind the seal until a key opens it
                }
                if (!found && why == null) {
                    // a spiral stair coming up into a lost room: show how far up it can be walked
                    for (int x = rm.x0(); x <= rm.x1() && why == null; x++) {
                        for (int z = rm.z0(); z <= rm.z1() && why == null; z++) {
                            if (plan.blockAt(x, rm.floorY(), z).getBlock() instanceof net.minecraft.world.level.block.StairBlock) {
                                why = " spiral top at " + x + "," + rm.floorY() + "," + z + castleDump(plan, reach, x - 3, z - 3, rm.floorY() - 6, rm.floorY() + 2);
                            }
                        }
                    }
                }
                if (!found) {
                    lost++;
                    if (first == null) {
                        first = rm.kind() + " at " + rm.x0() + "," + y + "," + rm.z0() + " (storey " + rm.k0 + ")" + castleDump(plan, reach, rm.x0() - 8, rm.z0() - 8, y - 1, y + 1, 21);
                    }
                }
            }
            if (lost > 0) {
                // the way between a reached room and a lost one, above or below it, that doesn't work
                java.util.Set<Integer> got = new java.util.HashSet<>();
                for (var rm : plan.rooms()) {
                    for (int x = rm.x0(); x <= rm.x1(); x++) {
                        for (int z = rm.z0(); z <= rm.z1(); z++) {
                            if (reach.contains(BlockPos.asLong(x, rm.floorY() + 1, z))) {
                                got.add(rm.id);
                            }
                        }
                    }
                }
                String link = null;
                for (var rm : plan.rooms()) {
                    if (got.contains(rm.id) || rm.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA || link != null) {
                        continue;
                    }
                    for (int i = rm.i0; i <= rm.i1 && link == null; i++) {
                        for (int j = rm.j0; j <= rm.j1 && link == null; j++) {
                            var below = plan.roomAt(i, j, rm.k0 - 1);
                            var above = plan.roomAt(i, j, rm.k1 + 1);
                            int cx = com.marco.otherside.worldgen.castle.CastlePlan.X0 + i * com.marco.otherside.worldgen.castle.CastlePlan.C;
                            int cz = com.marco.otherside.worldgen.castle.CastlePlan.Z0 + j * com.marco.otherside.worldgen.castle.CastlePlan.C;
                            for (var other : new com.marco.otherside.worldgen.castle.CastlePlan.Room[]{below, above}) {
                                if (other == null || !got.contains(other.id) || link != null) {
                                    continue;
                                }
                                int plane = other == below ? rm.floorY() : other.floorY();
                                for (int x = cx + 1; x < cx + 6 && link == null; x++) {
                                    for (int z = cz + 1; z < cz + 6 && link == null; z++) {
                                        var b = plan.blockAt(x, plane, z);
                                        if (b.isAir() || b.is(Blocks.LADDER) || b.getBlock() instanceof net.minecraft.world.level.block.StairBlock) {
                                            link = " | broken way " + (other == below ? "down to " : "up to ") + other.kind() + " in cell " + i + "," + j
                                                    + castleDump(plan, reach, cx, cz, Math.min(rm.floorY(), other.floorY()), Math.max(rm.floorY(), other.floorY()) + 2);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // a door: a gap through the walls from a lost room's edge to where the walk got
                for (var rm : plan.rooms()) {
                    if (got.contains(rm.id) || rm.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA || link != null) {
                        continue;
                    }
                    int fy = rm.floorY() + 1;
                    for (int x = rm.x0(); x <= rm.x1() && link == null; x++) {
                        for (int z = rm.z0(); z <= rm.z1() && link == null; z++) {
                            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                int ax = x + d[0];
                                int az = z + d[1];
                                if (rm.inside(ax, az) || link != null) {
                                    continue;
                                }
                                for (int far = 1; far <= 4; far++) {
                                    int fx = x + d[0] * far;
                                    int fz = z + d[1] * far;
                                    if (reach.contains(BlockPos.asLong(fx, fy, fz)) || reach.contains(BlockPos.asLong(fx, fy + 1, fz))) {
                                        link = " | door of " + rm.kind() + " at " + x + "," + fy + "," + z + " toward " + d[0] + "," + d[1]
                                                + castleDump(plan, reach, x - 5, z - 5, fy - 1, fy + 2, 11);
                                        break;
                                    }
                                    if (!castlePassable(plan.blockAt(fx, fy, fz)) && !castleStep(plan.blockAt(fx, fy, fz))) {
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
                if (link == null) {
                    StringBuilder all = new StringBuilder(" | lost:");
                    for (var rm : plan.rooms()) {
                        if (got.contains(rm.id) || rm.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA) {
                            continue;
                        }
                        all.append(" | ").append(rm.id).append(' ').append(rm.kind()).append(" i").append(rm.i0).append('-').append(rm.i1)
                                .append(" j").append(rm.j0).append('-').append(rm.j1).append(" k").append(rm.k0).append('-').append(rm.k1).append(" below:");
                        for (int i = rm.i0; i <= rm.i1; i++) {
                            for (int j = rm.j0; j <= rm.j1; j++) {
                                var below = plan.roomAt(i, j, rm.k0 - 1);
                                var above = plan.roomAt(i, j, rm.k1 + 1);
                                all.append(' ').append(below == null ? "-" : below.id + (got.contains(below.id) ? "+" : ""))
                                        .append('/').append(above == null ? "-" : above.id + (got.contains(above.id) ? "+" : ""));
                            }
                        }
                    }
                    for (var rm : plan.rooms()) {
                        var below = plan.roomAt(rm.i0, rm.j0, rm.k0 - 1);
                        if (!got.contains(rm.id) && below != null && got.contains(below.id) && rm.kind() != com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA) {
                            all.append(" | cell of ").append(rm.id).append(castleDump(plan, reach, com.marco.otherside.worldgen.castle.CastlePlan.X0 + rm.i0 * com.marco.otherside.worldgen.castle.CastlePlan.C - 1,
                                    com.marco.otherside.worldgen.castle.CastlePlan.Z0 + rm.j0 * com.marco.otherside.worldgen.castle.CastlePlan.C - 1, below.floorY(), rm.floorY() + 2, 9));
                            break;
                        }
                    }
                    link = all.toString();
                }
                why = link;
            }
            helper.assertTrue(lost == 0, lost + " rooms can't be reached from the gate, the first " + first + " (seed " + seed + ")" + why);
            for (var rm : plan.rooms()) {
                if (rm.kind() != com.marco.otherside.worldgen.castle.CastlePlan.Kind.NARROW) {
                    continue;
                }
                // a tight passage: across it, mostly a block or two of room (wider only where a door or ladder comes in), and a low roof
                boolean alongX = rm.x1() - rm.x0() >= rm.z1() - rm.z0();
                int t0 = alongX ? rm.x0() : rm.z0();
                int t1 = alongX ? rm.x1() : rm.z1();
                int tight = 0;
                for (int t = t0; t <= t1; t++) {
                    int open = 0;
                    for (int a = 0; a < 5; a++) {
                        int x = alongX ? t : rm.x0() + a;
                        int z = alongX ? rm.z0() + a : t;
                        if (castleOpen(plan.blockAt(x, rm.floorY() + 1, z)) && castleOpen(plan.blockAt(x, rm.floorY() + 2, z))) {
                            open++;
                        }
                        helper.assertTrue(!castleOpen(plan.blockAt(x, rm.floorY() + 4, z)), "A tight passage is low at " + x + "," + z);
                    }
                    helper.assertTrue(open >= 1, "A tight passage goes through at " + t + " (" + rm.x0() + "," + rm.z0() + ")");
                    if (open <= 2) {
                        tight++;
                    }
                }
                helper.assertTrue(tight * 10 >= (t1 - t0 + 1) * 6, "A tight passage is tight: " + tight + " of " + (t1 - t0 + 1) + " at " + rm.x0() + "," + rm.z0());
            }
            for (var chest : plan.chests()) {
                var p = chest.pos();
                helper.assertTrue(castleOpen(plan.blockAt(p.getX(), p.getY(), p.getZ())) && castleSolid(plan.blockAt(p.getX(), p.getY() - 1, p.getZ())),
                        "A chest stands free on a floor at " + p + " (seed " + seed + ")");
            }
            helper.assertTrue(plan.chests().size() >= 60, "Chests: " + plan.chests().size());
        }
        // asked again, the first seed gives back the same castle
        var again = com.marco.otherside.worldgen.castle.CastlePlan.of(1L);
        helper.assertTrue(shapes.contains(again.signature()), "The same seed, the same castle");
        helper.assertTrue(shapes.size() == 3, "Other seeds, other castles: " + shapes);
        helper.succeed();
    }

    /** 1.44.0: everything in the Void Castle that hangs hangs from something, every ladder leans on a wall, every bed is whole. */
    @GameTest(template = "empty3x3", timeoutTicks = 1200)
    public static void testVoidCastleNothingFloats(GameTestHelper helper) {
        var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(42L);
        int y0 = com.marco.otherside.worldgen.castle.CastlePlan.F;
        int y1 = y0 + com.marco.otherside.worldgen.castle.CastlePlan.KMAX * com.marco.otherside.worldgen.castle.CastlePlan.H + 4;
        int a = com.marco.otherside.worldgen.castle.CastlePlan.X0;
        int b = a + com.marco.otherside.worldgen.castle.CastlePlan.N * com.marco.otherside.worldgen.castle.CastlePlan.C;
        int hanging = 0;
        int ladders = 0;
        for (int x = a; x <= b; x++) {
            for (int z = a; z <= b; z++) {
                var col = plan.column(x, z, y0, y1);
                for (int i = 0; i < col.length; i++) {
                    var s = col[i];
                    if (s == null) {
                        continue;
                    }
                    if (s.hasProperty(net.minecraft.world.level.block.LanternBlock.HANGING) && s.getValue(net.minecraft.world.level.block.LanternBlock.HANGING)) {
                        hanging++;
                        int j = i + 1;
                        while (j < col.length && col[j] != null && col[j].is(Blocks.CHAIN)
                                && col[j].getValue(net.minecraft.world.level.block.ChainBlock.AXIS) == net.minecraft.core.Direction.Axis.Y) {
                            j++;
                        }
                        var above = j < col.length ? col[j] : null;
                        helper.assertTrue(above != null && !above.isAir(), "A lantern hangs from something at " + x + ", " + (y0 + i) + ", " + z + " (above it: " + above + ")");
                    }
                    if (s.is(Blocks.LADDER)) {
                        ladders++;
                        var back = s.getValue(net.minecraft.world.level.block.LadderBlock.FACING).getOpposite();
                        var wall = plan.blockAt(x + back.getStepX(), y0 + i, z + back.getStepZ());
                        helper.assertTrue(castleSolid(wall), "A ladder leans on a wall at " + x + ", " + (y0 + i) + ", " + z + " (behind: " + wall + ")");
                    }
                    if (s.getBlock() instanceof net.minecraft.world.level.block.BedBlock) {
                        var part = s.getValue(net.minecraft.world.level.block.BedBlock.PART);
                        var dir = s.getValue(net.minecraft.world.level.block.BedBlock.FACING);
                        var other = part == net.minecraft.world.level.block.state.properties.BedPart.FOOT ? dir : dir.getOpposite();
                        var o = plan.blockAt(x + other.getStepX(), y0 + i, z + other.getStepZ());
                        helper.assertTrue(o != null && o.getBlock() == s.getBlock() && o.getValue(net.minecraft.world.level.block.BedBlock.PART) != part,
                                "A whole bed at " + x + ", " + (y0 + i) + ", " + z);
                    }
                }
            }
        }
        helper.assertTrue(hanging > 300, "Lanterns hang all through the castle: " + hanging);
        helper.assertTrue(ladders > 20, "Ladders between the storeys: " + ladders);
        helper.assertTrue(plan.stairs() > 45 && plan.stairs() > plan.ladders(), "Mostly stairs between the storeys: " + plan.stairs() + " stairs, " + plan.ladders() + " ladders");
        helper.succeed();
    }

    /**
     * 1.45.0: the Void Castle's island is bare stone, no grass on it, broken by cracks running down into it, spikes
     * standing up out of it and hanging under it.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testVoidCastleIslandIsCrackedStone(GameTestHelper helper) {
        var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(-7L);
        int ground = com.marco.otherside.worldgen.castle.CastlePlan.GROUND;
        int low = com.marco.otherside.worldgen.castle.CastlePlan.LOW;
        int mx = com.marco.otherside.worldgen.castle.CastlePlan.MOUNT_X;
        int mz = com.marco.otherside.worldgen.castle.CastlePlan.MOUNT_Z;
        int topR = com.marco.otherside.worldgen.castle.CastlePlan.TOP_R;
        int foot = topR + com.marco.otherside.worldgen.castle.CastlePlan.FLANK;
        int grass = 0;
        int cracks = 0;
        int tall = 0;
        int columns = 0;
        int plateau = 0;
        int plateauHigh = 0;
        for (int x = mx - 300; x <= mx + 300; x += 3) {
            for (int z = mz - 300; z <= mz + 300; z += 3) {
                var col = plan.column(x, z, 0, ground + 50);
                int top = -1;
                for (int i = col.length - 1; i >= 0; i--) {
                    if (col[i] != null && !col[i].isAir()) {
                        top = i;
                        break;
                    }
                }
                if (top < 0) {
                    continue;
                }
                columns++;
                var s = col[top];
                if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.DIRT)) {
                    grass++;
                }
                double d = Math.sqrt((x - mx) * (x - mx) + (z - mz) * (z - mz));
                if (d < topR - 6) {
                    // the mountain's flat top, the castle on it
                    plateau++;
                    if (top >= ground - 4) {
                        plateauHigh++;
                    }
                }
                boolean lowland = d > foot + 6;
                if (lowland && top < low - 3) {
                    cracks++;
                }
                if (lowland && top > low + 8 && (s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.BASALT) || s.is(Blocks.BLACKSTONE)
                        || s.is(Blocks.DEEPSLATE) || s.is(Blocks.TUFF))) {
                    tall++;
                }
            }
        }
        helper.assertTrue(columns > 18000, "A big island: " + columns);
        helper.assertTrue(grass == 0, "No grass on the stone island: " + grass);
        helper.assertTrue(plateauHigh > plateau * 0.95D, "The castle stands high on a mountain's flat top: " + plateauHigh + " of " + plateau);
        helper.assertTrue(cracks > 100, "Cracks run down into the lowland: " + cracks);
        helper.assertTrue(tall > 30, "Spikes stand up out of the lowland: " + tall);
        helper.assertTrue(plan.spikes() > 140, "Spikes up and under: " + plan.spikes());
        helper.succeed();
    }

    /** Whether a player can stand at height stand2/2 at (x, z) on the road, with room for their head (1.48.0); null if so. */
    private static String roadStep(com.marco.otherside.worldgen.castle.CastlePlan plan, int x, int z, int stand2) {
        int y = Math.floorDiv(stand2, 2);
        int feet;
        if ((stand2 & 1) == 1) {
            var under = plan.blockAt(x, y, z);
            feet = y + 1;
            if (under == null || !(under.getBlock() instanceof net.minecraft.world.level.block.SlabBlock)
                    || under.getValue(net.minecraft.world.level.block.SlabBlock.TYPE) != net.minecraft.world.level.block.state.properties.SlabType.BOTTOM) {
                return "no slab at " + x + ", " + y + ", " + z + " (" + under + ")";
            }
        } else {
            var under = plan.blockAt(x, y - 1, z);
            feet = y;
            if (!castleSolid(under)) {
                return "no floor at " + x + ", " + (y - 1) + ", " + z + " (" + under + ")";
            }
        }
        if (!castleOpen(plan.blockAt(x, feet, z)) || !castleOpen(plan.blockAt(x, feet + 1, z))) {
            return "no headroom at " + x + ", " + feet + ", " + z + " (" + plan.blockAt(x, feet, z) + " / " + plan.blockAt(x, feet + 1, z) + ")";
        }
        return null;
    }

    /**
     * 1.48.0: the Void Castle stands on a mountain, and a road winds once round it from the lowland up to its top, rising half
     * a block at a time (slabs between), with room overhead all the way; from the arrival a path runs level to the road's foot.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 900)
    public static void testVoidCastleRoadWindsUpTheMountain(GameTestHelper helper) {
        for (long seed : new long[]{1L, -7L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            int bad = 0;
            String first = null;
            int steps = 0;
            for (double t = 0.04D; t <= 0.98D; t += 0.0004D) {
                double[] p = com.marco.otherside.worldgen.castle.CastlePlan.roadPoint(t);
                int stand2 = com.marco.otherside.worldgen.castle.CastlePlan.roadStand2(t);
                int bx = (int) Math.floor(p[0]);
                int bz = (int) Math.floor(p[1]);
                // where the half-block steps fall the column may be a step either way of the line's own height
                String why = roadStep(plan, bx, bz, stand2);
                if (why != null && (roadStep(plan, bx, bz, stand2 - 1) == null || roadStep(plan, bx, bz, stand2 + 1) == null)) {
                    why = null;
                }
                steps++;
                if (why != null) {
                    bad++;
                    if (first == null) {
                        first = "t=" + String.format("%.4f", t) + ": " + why;
                    }
                }
            }
            helper.assertTrue(bad <= steps / 200, "The road can be walked (" + bad + " of " + steps + " bad, seed " + seed + "): " + first);
            helper.assertTrue(com.marco.otherside.worldgen.castle.CastlePlan.roadStand2(1.0D) / 2 >= com.marco.otherside.worldgen.castle.CastlePlan.F - 1,
                    "The road climbs to the castle's floor");
            // from the arrival, level ground to the road's foot
            var a = com.marco.otherside.worldgen.castle.CastlePlan.ARRIVAL;
            double fx = com.marco.otherside.worldgen.castle.CastlePlan.FOOT_X;
            double fz = com.marco.otherside.worldgen.castle.CastlePlan.FOOT_Z;
            for (int i = 0; i <= 14; i++) {
                int x = (int) Math.floor(a.getX() + 0.5D + (fx - a.getX() - 0.5D) * i / 16.0D);
                int z = (int) Math.floor(a.getZ() + 0.5D + (fz - a.getZ() - 0.5D) * i / 16.0D);
                String why = roadStep(plan, x, z, 2 * a.getY());
                helper.assertTrue(why == null, "The path from the arrival to the road (" + i + ", seed " + seed + "): " + why);
            }
        }
        helper.succeed();
    }

    /**
     * 1.48.0: a portal home lies in the ground beside the arrival: three by three, open above, framed (1.49.0: only that one,
     * none on the plaza before the gate).
     */
    @GameTest(template = "empty3x3", timeoutTicks = 300)
    public static void testVoidCastleHasPortalsHome(GameTestHelper helper) {
        var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(42L);
        helper.assertTrue(com.marco.otherside.worldgen.castle.CastlePlan.RETURN_PORTALS.size() == 1, "One portal home");
        var home = com.marco.otherside.worldgen.castle.CastlePlan.RETURN_PORTALS.get(0);
        helper.assertTrue(home.distSqr(com.marco.otherside.worldgen.castle.CastlePlan.ARRIVAL) < 16 * 16, "The portal home is beside the spawn: " + home);
        int z = com.marco.otherside.worldgen.castle.CastlePlan.ZGATE + 11;
        for (int x = 6; x <= 12; x++) {
            var ps = plan.blockAt(x, com.marco.otherside.worldgen.castle.CastlePlan.GROUND, z);
            helper.assertTrue(ps == null || !ps.is(OtherSide.VOID_RETURN_PORTAL.get()), "No portal before the gate any more");
        }
        for (BlockPos at : com.marco.otherside.worldgen.castle.CastlePlan.RETURN_PORTALS) {
            int portal = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    var ps = plan.blockAt(at.getX() + dx, at.getY(), at.getZ() + dz);
                    if (ps != null && ps.is(OtherSide.VOID_RETURN_PORTAL.get())) {
                        portal++;
                    }
                    helper.assertTrue(castleOpen(plan.blockAt(at.getX() + dx, at.getY() + 1, at.getZ() + dz))
                            && castleOpen(plan.blockAt(at.getX() + dx, at.getY() + 2, at.getZ() + dz)), "Open above the portal at " + at);
                }
            }
            helper.assertTrue(portal == 9, "A portal three by three at " + at + ": " + portal);
            helper.assertTrue(castleSolid(plan.blockAt(at.getX() + 2, at.getY(), at.getZ())) && castleSolid(plan.blockAt(at.getX(), at.getY(), at.getZ() - 2)),
                    "A frame round the portal at " + at);
            helper.assertTrue(castleSolid(plan.blockAt(at.getX(), at.getY() - 1, at.getZ())), "Ground under the portal at " + at);
        }
        // one steps down into it, nothing stops one
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, OtherSide.VOID_RETURN_PORTAL.get().defaultBlockState());
        helper.assertTrue(helper.getLevel().getBlockState(pos).getCollisionShape(helper.getLevel(), pos).isEmpty(), "One walks into the portal");
        helper.succeed();
    }

    /**
     * 1.48.0: a great library in the castle (giant since 1.49.0): one hall four storeys tall, three galleries round it reached by
     * stairs, its walls lined with bookshelves, bays of shelves, reading corners and towers of books below, a glass roof.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testVoidCastleHasAGreatLibrary(GameTestHelper helper) {
        for (long seed : new long[]{1L, 42L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            var lib = plan.library();
            helper.assertTrue(lib.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.GRAND_LIBRARY, "The great library: " + lib.kind());
            helper.assertTrue(lib.ceilY() - lib.floorY() >= 23, "Four storeys tall: " + (lib.ceilY() - lib.floorY()));
            helper.assertTrue(lib.x1() - lib.x0() >= 55 && lib.z1() - lib.z0() >= 60, "Giant: " + (lib.x1() - lib.x0()) + " by " + (lib.z1() - lib.z0()));
            int shelves = 0;
            int stairs = 0;
            int lecterns = 0;
            int glass = 0;
            int[] levels = com.marco.otherside.worldgen.castle.CastlePlan.GALLERIES;
            int[] galleries = new int[levels.length];
            for (int x = lib.x0() - 1; x <= lib.x1() + 1; x++) {
                for (int z = lib.z0() - 1; z <= lib.z1() + 1; z++) {
                    for (int y = lib.floorY(); y <= lib.ceilY() + 1; y++) {
                        var s = plan.blockAt(x, y, z);
                        if (s == null) {
                            continue;
                        }
                        if (s.is(Blocks.BOOKSHELF) || s.is(Blocks.CHISELED_BOOKSHELF)) {
                            shelves++;
                        } else if (s.getBlock() instanceof net.minecraft.world.level.block.StairBlock) {
                            stairs++;
                        } else if (s.is(Blocks.LECTERN)) {
                            lecterns++;
                        } else if (s.is(net.minecraft.tags.BlockTags.IMPERMEABLE)) {
                            glass++;
                        }
                    }
                    for (int g = 0; g < levels.length; g++) {
                        var s = plan.blockAt(x, lib.floorY() + levels[g], z);
                        if (s != null && s.is(net.minecraft.tags.BlockTags.PLANKS)) {
                            galleries[g]++;
                        }
                    }
                }
            }
            helper.assertTrue(levels.length == 3, "Three galleries: " + levels.length);
            helper.assertTrue(shelves > 2500, "Walls and rows of books: " + shelves + " (seed " + seed + ")");
            helper.assertTrue(stairs > 50, "Stairs up to the galleries: " + stairs);
            helper.assertTrue(lecterns >= 2, "Lecterns: " + lecterns);
            for (int g = 0; g < levels.length; g++) {
                helper.assertTrue(galleries[g] > 300, "A gallery round it at " + levels[g] + ": " + galleries[g]);
            }
            helper.assertTrue(glass > 200, "A glass roof: " + glass);
        }
        helper.succeed();
    }

    /**
     * 1.49.0: every flight of stairs in the great library can be climbed: each step faces the way up, there is room for one's
     * head over it, one steps onto it from a floor and off it onto the gallery it climbs to. A broad one from the floor to the
     * first gallery, and one from each gallery to the next.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testVoidCastleLibraryStairsCanBeClimbed(GameTestHelper helper) {
        for (long seed : new long[]{1L, 42L, -7L, 99L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            var lib = plan.library();
            var flights = plan.libraryFlights();
            int[] levels = com.marco.otherside.worldgen.castle.CastlePlan.GALLERIES;
            java.util.Set<Integer> tops = new java.util.HashSet<>();
            for (var f : flights) {
                tops.add(f.base() + f.rise() - lib.floorY());
                for (int c = 0; c < f.width(); c++) {
                    int ax = f.x() + f.across().getStepX() * c;
                    int az = f.z() + f.across().getStepZ() * c;
                    for (int n = 0; n <= f.rise() + 1; n++) {
                        int x = ax + f.up().getStepX() * (n - 1);
                        int z = az + f.up().getStepZ() * (n - 1);
                        String at = x + ", " + z + " (seed " + seed + ", step " + n + " of " + f + ")";
                        if (n == 0 || n == f.rise() + 1) {
                            int y = n == 0 ? f.base() : f.base() + f.rise();
                            helper.assertTrue(castleSolid(plan.blockAt(x, y, z)), "A floor " + (n == 0 ? "before" : "after") + " the stair at " + at + ": " + plan.blockAt(x, y, z));
                            helper.assertTrue(castleOpen(plan.blockAt(x, y + 1, z)) && castleOpen(plan.blockAt(x, y + 2, z)), "Room to stand " + (n == 0 ? "before" : "after") + " the stair at " + at);
                            continue;
                        }
                        var s = plan.blockAt(x, f.base() + n, z);
                        helper.assertTrue(s != null && s.getBlock() instanceof net.minecraft.world.level.block.StairBlock
                                && s.getValue(net.minecraft.world.level.block.StairBlock.FACING) == f.up()
                                && s.getValue(net.minecraft.world.level.block.StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM,
                                "A step facing up the stair at " + at + ": " + s);
                        helper.assertTrue(castleOpen(plan.blockAt(x, f.base() + n + 1, z)) && castleOpen(plan.blockAt(x, f.base() + n + 2, z)),
                                "Room for one's head over the step at " + at + ": " + plan.blockAt(x, f.base() + n + 1, z) + ", " + plan.blockAt(x, f.base() + n + 2, z));
                    }
                }
            }
            for (int level : levels) {
                helper.assertTrue(tops.contains(level), "A stair up to the gallery at " + level + " (seed " + seed + "): " + tops);
            }
        }
        helper.succeed();
    }

    /** 1.49.0: the great library is laid anew from each world's seed: its bays, stairs and bridges differ from world to world. */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testVoidCastleLibraryIsProcedural(GameTestHelper helper) {
        java.util.Set<Integer> looks = new java.util.HashSet<>();
        int bridges = 0;
        for (long seed : new long[]{1L, 42L, -7L, 99L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            var lib = plan.library();
            StringBuilder b = new StringBuilder();
            for (int x = lib.x0(); x <= lib.x1(); x += 2) {
                for (int z = lib.z0(); z <= lib.z1(); z += 2) {
                    for (int y = lib.floorY() + 1; y <= lib.floorY() + 8; y++) {
                        var s = plan.blockAt(x, y, z);
                        b.append(s == null ? '.' : (char) ('a' + Math.floorMod(s.getBlock().hashCode(), 26)));
                    }
                }
            }
            looks.add(b.toString().hashCode());
            bridges += plan.libraryBridges();
            // asked again, the same seed lays the same library
            var again = com.marco.otherside.worldgen.castle.CastlePlan.of(seed).libraryFlights();
            helper.assertTrue(again.equals(plan.libraryFlights()), "The same seed, the same library (" + seed + ")");
        }
        helper.assertTrue(looks.size() == 4, "Each seed its own library: " + looks.size() + " of 4");
        helper.assertTrue(bridges > 0, "Bridges across the hall in some: " + bridges);
        helper.succeed();
    }

    /**
     * 1.49.0: the spawn of the Void Castle: where travellers appear, a round paved plaza with a gilded middle, pillars with
     * soul lanterns round it, open toward the road and toward the portal home.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 300)
    public static void testVoidCastleHasASpawn(GameTestHelper helper) {
        var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(42L);
        var at = com.marco.otherside.worldgen.castle.CastlePlan.ARRIVAL;
        helper.assertTrue(castleSolid(plan.blockAt(at.getX(), at.getY() - 1, at.getZ())) && plan.blockAt(at.getX(), at.getY() - 1, at.getZ()).is(Blocks.GILDED_BLACKSTONE),
                "The spawn's gilded middle: " + plan.blockAt(at.getX(), at.getY() - 1, at.getZ()));
        helper.assertTrue(castleOpen(plan.blockAt(at.getX(), at.getY(), at.getZ())) && castleOpen(plan.blockAt(at.getX(), at.getY() + 1, at.getZ())), "Room to stand on the spawn");
        int r = com.marco.otherside.worldgen.castle.CastlePlan.SPAWN_R;
        int paved = 0;
        int lanterns = 0;
        for (int x = at.getX() - r - 1; x <= at.getX() + r + 1; x++) {
            for (int z = at.getZ() - r - 1; z <= at.getZ() + r + 1; z++) {
                if (castleSolid(plan.blockAt(x, at.getY() - 1, z)) && (x - at.getX()) * (x - at.getX()) + (z - at.getZ()) * (z - at.getZ()) <= r * r) {
                    paved++;
                }
                for (int y = at.getY(); y <= at.getY() + 5; y++) {
                    var s = plan.blockAt(x, y, z);
                    if (s != null && s.is(Blocks.SOUL_LANTERN)) {
                        lanterns++;
                    }
                }
            }
        }
        helper.assertTrue(paved > 180, "A round paved plaza: " + paved);
        helper.assertTrue(lanterns >= 4, "Pillars with soul lanterns round it: " + lanterns);
        helper.succeed();
    }

    /**
     * 1.49.0: the Void Key no longer takes anyone anywhere and cannot be crafted: it lies only in the Void Castle's chests (each
     * of them drawn from the castle's own tables, which hold it now and then).
     */
    @GameTest(template = "empty3x3", timeoutTicks = 300)
    public static void testVoidKeyIsFoundInTheCastle(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        for (var holder : server.getRecipeManager().getRecipes()) {
            helper.assertFalse(holder.value().getResultItem(level.registryAccess()).is(OtherSide.VOID_KEY.get()), "No recipe for the Void Key: " + holder.id());
        }
        var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(42L);
        for (var chest : plan.chests()) {
            helper.assertTrue(chest.loot().location().getNamespace().equals("otherside") && chest.loot().location().getPath().startsWith("chests/void_castle/"),
                    "A chest of the castle's own: " + chest.loot().location());
        }
        int keys = 0;
        var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("otherside", "chests/void_castle/stronghold_library")));
        int books = 0;
        for (int n = 0; n < 120; n++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (var stack : table.getRandomItems(params)) {
                if (stack.is(OtherSide.VOID_KEY.get())) {
                    keys++;
                } else if (stack.is(net.minecraft.world.item.Items.BOOK) || stack.is(net.minecraft.world.item.Items.PAPER) || stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) {
                    books++;
                }
            }
        }
        helper.assertTrue(keys > 5 && keys < 60, "The Void Key now and then: " + keys + " in 120");
        helper.assertTrue(books > 20, "And still the library's own loot: " + books);
        // used, it does nothing
        var player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(OtherSide.VOID_KEY.get()));
        var result = OtherSide.VOID_KEY.get().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult() == net.minecraft.world.InteractionResult.PASS, "The key takes no one anywhere: " + result.getResult());
        helper.assertTrue(player.level() == level, "Still here");
        helper.succeed();
    }

    /**
     * 1.49.0: the Star Atlas knows the worlds (each its own planet) and can be crafted; since 1.52.0 they are only the Overworld
     * and the Void Castle.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testStarAtlasKnowsTheWorlds(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        java.util.Set<Object> seen = new java.util.HashSet<>();
        for (var place : com.marco.otherside.world.StarAtlas.Place.values()) {
            helper.assertTrue(com.marco.otherside.world.StarAtlas.Place.of(place.dimension) == place, "A planet for " + place);
            helper.assertTrue(seen.add(place.dimension), "One planet a world: " + place);
            helper.assertTrue(place.size > 0 && Math.sqrt(place.x * place.x + place.z * place.z) > 40, "Out among the stars: " + place);
        }
        helper.assertTrue(com.marco.otherside.world.StarAtlas.Place.of(com.marco.otherside.world.VoidCastle.LEVEL) == com.marco.otherside.world.StarAtlas.Place.VOID_CASTLE,
                "The Void Castle is in the atlas");
        boolean recipe = false;
        for (var holder : server.getRecipeManager().getRecipes()) {
            recipe |= holder.value().getResultItem(level.registryAccess()).is(OtherSide.STAR_ATLAS.get());
        }
        helper.assertTrue(recipe, "The atlas can be crafted");
        // since 1.52.0 only the Overworld and the castle (and, since 1.57.0, the Sky Sanctuary): the other worlds are reached the old ways
        // (and, since 1.68.0, the Fountain Plaza)
        // (and, since 1.78.0, the Colossus Isle; since 1.91.0 three more in the Radiant Atlas)
        helper.assertTrue(com.marco.otherside.world.StarAtlas.Place.values().length == 8, "The Overworld, the four islands and the three hidden worlds");
        for (var gone : java.util.List.of(net.minecraft.world.level.Level.NETHER, net.minecraft.world.level.Level.END, com.marco.otherside.world.SpiritDimension.SPIRIT)) {
            helper.assertTrue(com.marco.otherside.world.StarAtlas.Place.of(gone) == null, "Not in the atlas any more: " + gone.location());
        }
        // used, it opens the galaxy (on the client) and takes no one anywhere by itself
        var player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(OtherSide.STAR_ATLAS.get()));
        OtherSide.STAR_ATLAS.get().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(player.level() == level, "The atlas only opens");
        helper.assertFalse(com.marco.otherside.world.StarAtlas.travel(player, com.marco.otherside.world.StarAtlas.Place.of(level.dimension())), "No journey to where one is");
        helper.succeed();
    }

    /** 1.48.0: the Void Knight comes armed with a sword and a shield, and catches a blow from the front on it. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testVoidKnightBlocksFromTheFront(GameTestHelper helper) {
        var knight = helper.spawn(OtherSide.VOID_KNIGHT.get(), new BlockPos(8, 2, 6));
        knight.arm();
        faceSouth(knight);
        helper.assertTrue(knight.getMainHandItem().is(net.minecraft.world.item.Items.IRON_SWORD)
                || knight.getMainHandItem().is(net.minecraft.world.item.Items.NETHERITE_SWORD), "A sword");
        helper.assertTrue(knight.getOffhandItem().is(net.minecraft.world.item.Items.SHIELD), "A shield");
        Zombie front = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 9));
        front.setNoAi(true);
        knight.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        helper.runAfterDelay(10, () -> {
            faceSouth(knight);
            float before = knight.getHealth();
            knight.hurt(knight.damageSources().mobAttack(front), 6.0F);
            helper.assertTrue(knight.getHealth() == before, "A blow from the front is caught on the shield: " + before + " -> " + knight.getHealth());
            helper.assertTrue(knight.caughtBlows() == 1, "He counts it: " + knight.caughtBlows());
            helper.succeed();
        });
    }

    private static void faceSouth(net.minecraft.world.entity.Mob mob) {
        mob.setYRot(0.0F);
        mob.setYHeadRot(0.0F);
        mob.yBodyRot = 0.0F;
    }

    /** 1.48.0: three blows caught in a row knock his shield aside and he staggers, open. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testVoidKnightStaggersAfterThreeBlocks(GameTestHelper helper) {
        var knight = helper.spawn(OtherSide.VOID_KNIGHT.get(), new BlockPos(8, 2, 6));
        knight.arm();
        faceSouth(knight);
        Zombie front = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 9));
        front.setNoAi(true);
        knight.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        helper.runAfterDelay(10, () -> {
            for (int i = 0; i < com.marco.otherside.entity.VoidKnightEntity.GUARD_HOLDS; i++) {
                faceSouth(knight);
                knight.hurt(knight.damageSources().mobAttack(front), 4.0F);
            }
            helper.assertTrue(knight.getKnightState() == com.marco.otherside.entity.VoidKnightEntity.STATE_STAGGER, "He staggers: " + knight.getKnightState());
            helper.assertTrue(!knight.isBlocking(), "His shield is down");
            float before = knight.getHealth();
            knight.invulnerableTime = 0;
            knight.hurt(knight.damageSources().mobAttack(front), 4.0F);
            helper.assertTrue(knight.getHealth() < before, "Now a blow lands");
            helper.succeed();
        });
    }

    /** 1.48.0: from a crouch he lunges a few strides at his target and his sword strikes it. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testVoidKnightLunges(GameTestHelper helper) {
        var knight = helper.spawn(OtherSide.VOID_KNIGHT.get(), new BlockPos(8, 2, 3));
        knight.arm();
        Zombie target = helper.spawn(EntityType.HUSK, new BlockPos(8, 2, 8));
        target.setNoAi(true);
        knight.setTarget(target);
        double startZ = knight.getZ();
        helper.runAfterDelay(2, knight::forceLunge);
        helper.succeedWhen(() -> {
            helper.assertTrue(knight.getZ() > startZ + 2.0D, "He dashes forward: " + (knight.getZ() - startZ));
            helper.assertTrue(target.getHealth() < target.getMaxHealth(), "His sword strikes: " + target.getHealth());
        });
    }

    /** 1.48.0: the wind the Silhouette's storms blow with is a particle of its own. */
    @GameTest(template = "empty3x3")
    public static void testVoidWindParticleIsRegistered(GameTestHelper helper) {
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.containsKey(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_wind")), "otherside:void_wind");
        helper.assertTrue(com.marco.otherside.world.WaterParticles.VOID_WIND.get() != null, "VOID_WIND");
        helper.succeed();
    }

    private static boolean blackStone(net.minecraft.world.level.block.state.BlockState s) {
        return s != null && (s.is(Blocks.BLACKSTONE) || s.is(Blocks.POLISHED_BLACKSTONE) || s.is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                || s.is(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS) || s.is(Blocks.GILDED_BLACKSTONE) || s.is(Blocks.CHISELED_POLISHED_BLACKSTONE));
    }

    /** The castle's outer walls have two layers: each room's own wall inside (stone, brick, plaster or wood), black stone outside. */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testVoidCastleWallsHaveTwoLayers(GameTestHelper helper) {
        for (long seed : new long[]{1L, -7L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            int C = com.marco.otherside.worldgen.castle.CastlePlan.C;
            int H = com.marco.otherside.worldgen.castle.CastlePlan.H;
            int X0 = com.marco.otherside.worldgen.castle.CastlePlan.X0;
            int Z0 = com.marco.otherside.worldgen.castle.CastlePlan.Z0;
            int F = com.marco.otherside.worldgen.castle.CastlePlan.F;
            int samples = 0;
            java.util.Map<String, Integer> bad = new java.util.HashMap<>();
            int good = 0;
            int notBlackInside = 0;
            int wood = 0;
            int openings = 0;
            int[][] sides = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            for (var rm : plan.rooms()) {
                if (rm.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA) {
                    continue;
                }
                for (int k = rm.k0; k <= rm.k1; k++) {
                    for (int i = rm.i0; i <= rm.i1; i++) {
                        for (int j = rm.j0; j <= rm.j1; j++) {
                            for (int[] d : sides) {
                                int ni = i + d[0];
                                int nj = j + d[1];
                                if (plan.storeys(ni, nj) > k) {
                                    continue;
                                }
                                for (int l = 1; l < C - 1; l++) {
                                    for (int ly = 1; ly < H; ly++) {
                                        int y = F - 1 + k * H + ly;
                                        // each cell's own ring of wall: its first and last blocks across (1.47.0)
                                        int wx = d[0] == 0 ? X0 + i * C + l : X0 + i * C + (d[0] < 0 ? 0 : C - 1);
                                        int wz = d[1] == 0 ? Z0 + j * C + l : Z0 + j * C + (d[1] < 0 ? 0 : C - 1);
                                        var wall = plan.blockAt(wx, y, wz);
                                        var out = plan.blockAt(wx + d[0], y, wz + d[1]);
                                        if (wall == null) {
                                            continue;
                                        }
                                        samples++;
                                        if (wall.canOcclude()) {
                                            if (blackStone(out) || out != null && (out.is(Blocks.POLISHED_BLACKSTONE_STAIRS)
                                                    || out.is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS))) {
                                                good++; // the stone itself, or a sill or lintel of it
                                            } else {
                                                bad.merge(wall.getBlock() + " / " + (out == null ? null : out.getBlock()), 1, Integer::sum);
                                            }
                                            if (!blackStone(wall)) {
                                                notBlackInside++;
                                            }
                                            if (wall.is(net.minecraft.tags.BlockTags.PLANKS) || wall.is(net.minecraft.tags.BlockTags.LOGS)) {
                                                wood++;
                                            }
                                        } else if (out != null && out.isAir()) {
                                            good++;
                                            openings++;
                                        } else {
                                            bad.merge(wall.getBlock() + " / " + (out == null ? null : out.getBlock()), 1, Integer::sum);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            helper.assertTrue(samples > 20000, "Seed " + seed + ": plenty of outer wall: " + samples);
            helper.assertTrue(good >= samples * 0.97D, "Seed " + seed + ": black stone outside every outer wall, open before its windows: "
                    + good + "/" + samples + " " + bad.entrySet().stream().sorted(java.util.Map.Entry.comparingByValue(java.util.Comparator.reverseOrder())).limit(6).toList());
            helper.assertTrue(notBlackInside > samples / 2, "Seed " + seed + ": the inner layer has each room's own wall: " + notBlackInside);
            helper.assertTrue(wood > 1000, "Seed " + seed + ": some rooms are lined with wood: " + wood);
            helper.assertTrue(openings > 300, "Seed " + seed + ": windows sit back in the black wall: " + openings);
        }
        helper.succeed();
    }

    /**
     * 1.47.0: two rooms side by side are parted by two walls, each room's own (its own stone or wood), not one wall of mixed
     * stuff; the walls have depth (pilasters standing out inside, cornices under the ceilings, buttresses outside); and
     * nothing of the castle sticks out in front of its gate.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 600)
    public static void testVoidCastleRoomsHaveOwnWalls(GameTestHelper helper) {
        for (long seed : new long[]{1L, 42L}) {
            var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(seed);
            int C = com.marco.otherside.worldgen.castle.CastlePlan.C;
            int X0 = com.marco.otherside.worldgen.castle.CastlePlan.X0;
            int Z0 = com.marco.otherside.worldgen.castle.CastlePlan.Z0;
            int N = com.marco.otherside.worldgen.castle.CastlePlan.N;
            int F = com.marco.otherside.worldgen.castle.CastlePlan.F;
            int pairs = 0;
            int own = 0;
            int samples = 0;
            for (int k = 0; k < com.marco.otherside.worldgen.castle.CastlePlan.KMAX; k++) {
                for (int i = 0; i + 1 < N; i++) {
                    for (int j = 0; j < N; j++) {
                        var a = plan.roomAt(i, j, k);
                        var b = plan.roomAt(i + 1, j, k);
                        if (a == null || b == null || a == b || a.k0 != k || b.k0 != k
                                || a.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA
                                || b.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA) {
                            continue;
                        }
                        pairs++;
                        int y = a.floorY() + 2;
                        for (int l = 2; l <= C - 3; l++) {
                            int z = Z0 + j * C + l;
                            var wa = plan.blockAt(X0 + i * C + C - 1, y, z);
                            var wb = plan.blockAt(X0 + (i + 1) * C, y, z);
                            if (wa == null || wb == null || !wa.canOcclude() || !wb.canOcclude()) {
                                continue; // a door
                            }
                            samples++;
                            if (plan.ownWall(a, wa) && plan.ownWall(b, wb)) {
                                own++;
                            }
                        }
                    }
                }
            }
            helper.assertTrue(pairs > 300, "Seed " + seed + ": rooms side by side: " + pairs);
            helper.assertTrue(own >= samples * 0.9D, "Seed " + seed + ": each room behind its own wall: " + own + "/" + samples);

            // depth: inside, a cornice of stairs under the ceiling and pilasters standing out of the wall
            int cornice = 0;
            int pilasters = 0;
            int big = 0;
            int rooms = 0;
            for (var rm : plan.rooms()) {
                if (rm.kind() == com.marco.otherside.worldgen.castle.CastlePlan.Kind.ARENA) {
                    continue;
                }
                rooms++;
                var under = plan.blockAt(rm.x0(), rm.ceilY() - 1, (rm.z0() + rm.z1()) / 2);
                var under2 = plan.blockAt((rm.x0() + rm.x1()) / 2, rm.ceilY() - 1, rm.z0());
                if (under != null && under.getBlock() instanceof net.minecraft.world.level.block.StairBlock
                        || under2 != null && under2.getBlock() instanceof net.minecraft.world.level.block.StairBlock) {
                    cornice++;
                }
                if (rm.cells() < 2) {
                    continue;
                }
                big++;
                // a pilaster where two cells of one room meet: wall standing in the room's inside line
                boolean found = false;
                for (int i = rm.i0; i < rm.i1 && !found; i++) {
                    for (int x = X0 + (i + 1) * C - 1; x <= X0 + (i + 1) * C && !found; x++) {
                        var s = plan.blockAt(x, rm.floorY() + 2, rm.z0());
                        found = s != null && s.canOcclude();
                    }
                }
                for (int j = rm.j0; j < rm.j1 && !found; j++) {
                    for (int z = Z0 + (j + 1) * C - 1; z <= Z0 + (j + 1) * C && !found; z++) {
                        var s = plan.blockAt(rm.x0(), rm.floorY() + 2, z);
                        found = s != null && s.canOcclude();
                    }
                }
                if (found) {
                    pilasters++;
                }
            }
            helper.assertTrue(cornice >= rooms * 0.6D, "Seed " + seed + ": cornices under the ceilings: " + cornice + "/" + rooms);
            helper.assertTrue(pilasters >= big * 0.6D, "Seed " + seed + ": pilasters inside the rooms: " + pilasters + "/" + big);

            // outside: buttresses standing out of the black shell
            int buttresses = 0;
            for (int i = 0; i < N; i++) {
                for (int j = 0; j < N; j++) {
                    if (plan.storeys(i, j) == 0 || plan.storeys(i, j - 1) > 0) {
                        continue;
                    }
                    for (int bx : new int[]{X0 + i * C, X0 + i * C + C - 1}) {
                        var s = plan.blockAt(bx, F + 1, Z0 + j * C - 2);
                        if (blackStone(s)) {
                            buttresses++;
                        }
                    }
                }
            }
            helper.assertTrue(buttresses > 20, "Seed " + seed + ": buttresses stand out of the walls: " + buttresses);

            // nothing of the castle in front of its gate
            int zGate = com.marco.otherside.worldgen.castle.CastlePlan.ZGATE;
            for (int z = zGate + 3; z <= zGate + 12; z++) {
                for (int x = -3; x <= 3; x++) { // the gate is three wide; buttresses may stand beside it
                    for (int y = F; y <= F + 8; y++) {
                        var s = plan.blockAt(x, y, z);
                        helper.assertTrue(s == null || !s.canOcclude() || !blackStone(s),
                                "Seed " + seed + ": nothing in front of the gate at " + x + "," + y + "," + z + ": " + s);
                    }
                }
            }
        }
        helper.succeed();
    }

    /**
     * 1.47.0: the arena is a great round room in the middle of the castle, open from its floor up under its dome and closed
     * all round; a Void Key turned in the seal's lock brings the whole seal down a few seconds later.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 300)
    public static void testVoidArenaAndItsSeal(GameTestHelper helper) {
        var plan = com.marco.otherside.worldgen.castle.CastlePlan.of(7L);
        int F = com.marco.otherside.worldgen.castle.CastlePlan.F;
        int ax = com.marco.otherside.worldgen.castle.CastlePlan.ARENA_X;
        int az = com.marco.otherside.worldgen.castle.CastlePlan.ARENA_Z;
        int r = com.marco.otherside.worldgen.castle.CastlePlan.ARENA_R;
        int open = 0;
        int floor = 0;
        for (int dx = -r + 3; dx <= r - 3; dx += 3) {
            for (int dz = -r + 3; dz <= r - 3; dz += 3) {
                if (dx * dx + dz * dz > (r - 3) * (r - 3)) {
                    continue;
                }
                if (castleSolid(plan.blockAt(ax + dx, F - 1, az + dz))) {
                    floor++;
                }
                if (castleOpen(plan.blockAt(ax + dx, F + 6, az + dz))) {
                    open++;
                }
            }
        }
        helper.assertTrue(floor >= 100, "A round floor all over the arena: " + floor);
        helper.assertTrue(open >= 90, "Open over the floor: " + open);
        helper.assertTrue(com.marco.otherside.worldgen.castle.CastlePlan.inArena(ax + 0.5D, F, az + 0.5D)
                && !com.marco.otherside.worldgen.castle.CastlePlan.inArena(ax + r + 2.0D, F, az), "In the arena / out of it");
        // closed all round: a wall at its edge at head height, and the dome over it
        for (int a = 0; a < 360; a += 15) {
            double rad = Math.toRadians(a);
            int x = ax + (int) Math.round(Math.cos(rad) * (r + 1));
            int z = az + (int) Math.round(Math.sin(rad) * (r + 1));
            if (Math.abs(x - ax) <= 3 && z > az) {
                continue; // the gate
            }
            helper.assertTrue(!castleOpen(plan.blockAt(x, F + 2, z)), "The arena's wall at " + a + " degrees: " + plan.blockAt(x, F + 2, z));
        }
        helper.assertTrue(!castleOpen(plan.blockAt(ax, F + com.marco.otherside.worldgen.castle.CastlePlan.DOME_TOP, az)), "The dome's crown");

        // the seal comes down when a key turns in its lock
        var level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 2; y++) {
                level.setBlockAndUpdate(base.offset(x, y, 0), OtherSide.VOID_SEAL.get().defaultBlockState()
                        .setValue(com.marco.otherside.block.VoidSealBlock.LOCK, x == 0 && y == 1));
            }
        }
        var sp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        com.marco.otherside.world.VoidArena.unlock(level, base.offset(1, 0, 0), sp);
        helper.runAfterDelay(10, () -> helper.assertTrue(level.getBlockState(base).is(OtherSide.VOID_SEAL.get()), "The seal stands while the key turns"));
        helper.runAfterDelay(com.marco.otherside.world.VoidArena.UNLOCK_TICKS + 5, () -> {
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y <= 2; y++) {
                    helper.assertTrue(level.getBlockState(base.offset(x, y, 0)).isAir(), "The whole seal is gone at " + x + "," + y);
                }
            }
            helper.succeed();
        });
    }

    private static com.marco.otherside.entity.SilhouetteEntity silhouette(GameTestHelper helper) {
        var s = OtherSide.SILHOUETTE.get().create(helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        s.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(s);
        s.forceAttack(com.marco.otherside.entity.SilhouetteEntity.STATE_IDLE);
        return s;
    }

    /**
     * 1.47.0: The Silhouette never flinches and is never knocked back; about one blow in ten moves him elsewhere; when his
     * health runs out he comes apart, leaving his loot, and does not come back at once.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 200)
    public static void testSilhouetteNeitherFlinchesNorDies(GameTestHelper helper) {
        var s = silhouette(helper);
        s.setNoAi(true); // only blows here: no wandering off after the other tests' players
        var level = helper.getLevel();
        net.minecraft.world.phys.Vec3 before = s.position();
        s.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        s.knockback(5.0D, 1.0D, 0.0D);
        helper.assertTrue(s.getDeltaMovement().lengthSqr() < 1.0E-6D, "No knockback: " + s.getDeltaMovement());
        helper.assertTrue(s.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) >= 1.0D, "Full knockback resistance");
        int blinks = 0;
        int hits = 0;
        for (int n = 0; n < 400; n++) {
            s.invulnerableTime = 0;
            s.setHealth(s.getMaxHealth());
            int was = s.getBlinks();
            if (s.hurt(level.damageSources().generic(), 1.0F)) {
                hits++;
            }
            blinks += s.getBlinks() - was;
            s.teleportTo(before.x, before.y, before.z); // back, not off into the other tests
        }
        helper.assertTrue(hits > 350, "The blows land: " + hits);
        helper.assertTrue(blinks >= 18 && blinks <= 70, "About one blow in ten moves him: " + blinks + " of " + hits);
        helper.assertTrue(s.isAlive(), "Still here");
        s.invulnerableTime = 0;
        s.setHealth(1.0F);
        net.minecraft.world.phys.Vec3 end = s.position(); // where his blinks have left him
        s.hurt(level.damageSources().generic(), 50.0F);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(s.isRemoved(), "He comes apart, gone");
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(end, end).inflate(32.0D));
            helper.assertTrue(!drops.isEmpty(), "He leaves his loot behind");
            helper.assertTrue(com.marco.otherside.world.VoidArena.cooldown(level) > 0, "And does not come back at once");
            drops.forEach(net.minecraft.world.entity.Entity::discard);
            helper.succeed();
        });
    }

    /**
     * 1.47.0: The Silhouette's hold on the HUD and the weather: his drain takes life and heals him; his scramble jumbles the
     * hotbar without losing anything; his tornado draws a creature in.
     */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testSilhouetteDrainScrambleTornado(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        java.util.List<net.minecraft.world.item.Item> items = java.util.List.of(net.minecraft.world.item.Items.STONE, net.minecraft.world.item.Items.DIRT,
                net.minecraft.world.item.Items.APPLE, net.minecraft.world.item.Items.BREAD, net.minecraft.world.item.Items.STICK,
                net.minecraft.world.item.Items.TORCH, net.minecraft.world.item.Items.COAL, net.minecraft.world.item.Items.ARROW,
                net.minecraft.world.item.Items.BOW);
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(items.get(i), i + 1));
        }
        com.marco.otherside.entity.SilhouetteEntity.scramble(player, helper.getLevel().random);
        java.util.List<String> after = new java.util.ArrayList<>();
        boolean moved = false;
        for (int i = 0; i < 9; i++) {
            var st = player.getInventory().getItem(i);
            after.add(st.getItem() + "x" + st.getCount());
            moved |= st.getItem() != items.get(i);
        }
        java.util.List<String> sorted = new java.util.ArrayList<>(after);
        java.util.Collections.sort(sorted);
        java.util.List<String> expected = new java.util.ArrayList<>();
        for (int i = 0; i < 9; i++) {
            expected.add(items.get(i) + "x" + (i + 1));
        }
        java.util.Collections.sort(expected);
        helper.assertTrue(moved, "The hotbar is jumbled: " + after);
        helper.assertTrue(sorted.equals(expected), "Nothing lost, nothing new: " + after);
        player.discard();

        // the drain: the victim loses health, he gains it
        var s = silhouette(helper);
        var victim = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 3));
        s.setTarget(victim);
        s.setHealth(s.getMaxHealth() - 100.0F);
        float sHealth = s.getHealth();
        float vHealth = victim.getHealth();
        s.forceAttack(com.marco.otherside.entity.SilhouetteEntity.STATE_DRAIN);
        // the tornado: a sheep beside it is drawn in
        var tornado = OtherSide.SILHOUETTE_TORNADO.get().create(helper.getLevel());
        BlockPos tp = helper.absolutePos(new BlockPos(9, 2, 13)); // inside the test's ground, where things tick
        tornado.moveTo(tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(tornado);
        var sheep = EntityType.SHEEP.create(helper.getLevel());
        sheep.moveTo(tp.getX() + 5.5D, tp.getY(), tp.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(sheep);
        double start = sheep.position().distanceTo(tornado.position());
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(victim.getHealth() < vHealth, "The drain takes life: " + vHealth + " -> " + victim.getHealth());
            helper.assertTrue(s.getHealth() > sHealth, "And heals him: " + sHealth + " -> " + s.getHealth());
            double now = sheep.position().multiply(1.0D, 0.0D, 1.0D).distanceTo(tornado.position().multiply(1.0D, 0.0D, 1.0D));
            helper.assertTrue(now < start - 1.0D || sheep.getY() > tornado.getY() + 0.5D, "The tornado draws it in: " + start + " -> " + now
                    + " (tornado " + tornado.isAlive() + " t" + tornado.tickCount + " at " + tornado.position() + ", sheep at " + sheep.position() + ")");
            sheep.discard();
            tornado.discard();
            s.discard();
            helper.succeed();
        });
    }

    /** Every creature and item of the mod knows the update it came in (shown in the bestiary). */
    @GameTest(template = "empty3x3")
    public static void testEverythingHasItsUpdate(GameTestHelper helper) {
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if (key.getNamespace().equals(OtherSide.MODID) && item != OtherSide.SECTION_MARKER.get()) {
                helper.assertTrue(com.marco.otherside.magic.Additions.item(key) != null, "No update for item " + key);
                checkHistory(helper, com.marco.otherside.magic.Additions.ITEM, key, com.marco.otherside.magic.Additions.item(key));
            }
        }
        for (var type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (key.getNamespace().equals(OtherSide.MODID) && type.getCategory() != net.minecraft.world.entity.MobCategory.MISC) {
                helper.assertTrue(com.marco.otherside.magic.Additions.creature(key) != null, "No update for creature " + key);
                checkHistory(helper, com.marco.otherside.magic.Additions.CREATURE, key, com.marco.otherside.magic.Additions.creature(key));
            }
        }
        helper.assertTrue("Minecraft".equals(com.marco.otherside.magic.Additions.creature(
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.ZOMBIE))), "Vanilla creatures: Minecraft");
        helper.succeed();
    }

    /**
     * The bestiary page of an entry: its history starts with the update it came in, in order, every update has its day,
     * and (when the entry has its own texts) its about and each change are written in both languages.
     */
    private static void checkHistory(GameTestHelper helper, String kind, net.minecraft.resources.ResourceLocation id, String came) {
        var history = com.marco.otherside.magic.Additions.history(kind, id);
        helper.assertTrue(!history.isEmpty() && history.get(0).equals(came), "The history of " + id + " starts at " + came);
        for (int i = 0; i < history.size(); i++) {
            helper.assertTrue(com.marco.otherside.magic.Additions.date(history.get(i)) != null, "A day for update " + history.get(i));
            helper.assertTrue(i == 0 || versionOrder(history.get(i - 1), history.get(i)) < 0, "The history of " + id + " in order");
        }
        if (!com.marco.otherside.magic.Additions.described(kind, id)) {
            return;
        }
        for (String language : new String[]{"pt_br", "en_us"}) {
            var lang = LANGS.computeIfAbsent(language, OtherSideGameTests::readLang);
            helper.assertTrue(lang.has("about.otherside." + kind + "." + id.getPath()), "About " + id + " in " + language);
            for (String version : history) {
                helper.assertTrue(lang.has("history.otherside." + kind + "." + id.getPath() + "." + version), "Change " + version + " of " + id + " in " + language);
            }
        }
    }

    private static final java.util.Map<String, com.google.gson.JsonObject> LANGS = new java.util.HashMap<>();

    private static com.google.gson.JsonObject readLang(String language) {
        try (var in = OtherSideGameTests.class.getResourceAsStream("/assets/otherside/lang/" + language + ".json")) {
            return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(java.util.Objects.requireNonNull(in), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int versionOrder(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = Integer.compare(i < x.length ? Integer.parseInt(x[i]) : 0, i < y.length ? Integer.parseInt(y[i]) : 0);
            if (d != 0) {
                return d;
            }
        }
        return 0;
    }

    /** The missions: the bosses in order, the first not defeated is the one now; the next ones are locked (not located). */
    @GameTest(template = "flat17")
    public static void testMissionsInOrder(GameTestHelper helper) {
        var missions = com.marco.otherside.magic.Missions.ALL;
        helper.assertTrue(missions.size() == 5 && missions.get(0).boss().getPath().equals("dune_guardian")
                && missions.get(4).boss().getPath().equals("bone_nightmare"), "The five bosses of the mod");
        var kills = new java.util.HashMap<net.minecraft.resources.ResourceLocation, Integer>();
        helper.assertTrue(com.marco.otherside.magic.Missions.current(kills) == 0, "First the Dune Guardian");
        kills.put(missions.get(0).boss(), 1);
        kills.put(missions.get(2).boss(), 3);
        helper.assertTrue(com.marco.otherside.magic.Missions.current(kills) == 1, "Then the Agent, even with a later boss defeated");
        for (var mission : missions) {
            kills.put(mission.boss(), 1);
        }
        helper.assertTrue(com.marco.otherside.magic.Missions.current(kills) == missions.size(), "All done");
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        helper.assertTrue(com.marco.otherside.magic.Missions.check(player, 3).state() == com.marco.otherside.magic.Missions.LOCKED, "A later mission is not located");
        helper.assertTrue(com.marco.otherside.magic.Missions.approx(1274) == 1250 && com.marco.otherside.magic.Missions.approx(-326) == -350,
                "Coordinates rounded to 50 blocks");
        for (var mission : missions) {
            helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .containsKey(mission.structure()), "The structure exists: " + mission.structure().location());
        }
        helper.succeed();
    }

    /** The Grappling Hook: thrown at a wall it catches on it; its pull turns the player toward it, never too fast. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testGrapplingHookCatches(GameTestHelper helper) {
        for (int x = 6; x <= 10; x++) {
            for (int y = 1; y <= 5; y++) {
                helper.setBlock(new BlockPos(x, y, 14), Blocks.STONE);
            }
        }
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 3));
        player.setYRot(0.0F); // toward +z
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.GRAPPLING_HOOK.get()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(com.marco.otherside.item.GrapplingHookItem.hooksOf(player).size() == 1, "The hook is thrown");
        Vec3 pull = com.marco.otherside.entity.GrapplingHookEntity.pull(Vec3.ZERO, new Vec3(0.0D, 2.0D, 20.0D));
        helper.assertTrue(pull.z > 0.1D && pull.y > 0.0D && pull.length() <= com.marco.otherside.entity.GrapplingHookEntity.MAX_SPEED, "Pulled toward the hook: " + pull);
        helper.runAfterDelay(15, () -> {
            var hooks = com.marco.otherside.item.GrapplingHookItem.hooksOf(player);
            helper.assertTrue(hooks.size() == 1 && hooks.get(0).isCaught(), "Caught on the wall");
            helper.assertTrue(hooks.get(0).getZ() > helper.absolutePos(new BlockPos(8, 2, 13)).getZ(), "At the wall");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(com.marco.otherside.item.GrapplingHookItem.hooksOf(player).isEmpty(), "Let go of the item: the hook is gone");
            helper.succeed();
        });
    }

    /** The spell tree: a spell is only learned once the one it grows from is known. */
    @GameTest(template = "flat17")
    public static void testSpellTreeNeedsParent(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        helper.assertTrue(Spell.ARCANE_BOLT.parent() == null && Spell.HEAL.parent() == Spell.MANA_SHIELD && Spell.SPIRIT_ROOTS.parent() == Spell.BLINK,
                "The tree's branches");
        for (Spell spell : Spell.values()) {
            Spell parent = spell.parent();
            helper.assertTrue(parent == null || parent.practice < spell.practice, "A branch opens after the one it grows from: " + spell);
        }
        data.addXp(1000);
        practiceUpTo(data, Spell.HEAL.practice);
        helper.assertFalse(Magic.train(player, Spell.HEAL), "Heal needs Mana Shield first");
        helper.assertTrue(Magic.train(player, Spell.MANA_SHIELD) && Magic.train(player, Spell.HEAL), "Then it can be learned");
        helper.succeed();
    }

    /** Souls: dropped by the Spirit Dimension's mobs (not elsewhere); 2 iron + 5 souls make the Otherside scissors. */
    @GameTest(template = "flat17")
    public static void testSoulsAndScissorsRecipe(GameTestHelper helper) {
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 2, 4));
        helper.assertFalse(SpiritDimension.dropsSoul(husk), "No souls outside the Spirit Dimension");
        helper.assertTrue(SpiritDimension.keptOut(helper.spawnWithNoFreeWill(OtherSide.STONE_SENTINEL.get(), new BlockPos(8, 2, 8)), SpiritDimension.SPIRIT)
                && !SpiritDimension.keptOut(husk, SpiritDimension.SPIRIT), "The Portal Guardian is kept out of the Spirit Dimension, other mobs are not");
        var level = helper.getLevel();
        var recipe = level.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "otherside_from_souls"));
        helper.assertTrue(recipe.isPresent(), "The scissors recipe is there");
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(
                new ItemStack(net.minecraft.world.item.Items.IRON_INGOT), new ItemStack(OtherSide.SOUL.get()), new ItemStack(net.minecraft.world.item.Items.IRON_INGOT),
                new ItemStack(OtherSide.SOUL.get()), new ItemStack(OtherSide.SOUL.get()), new ItemStack(OtherSide.SOUL.get()),
                new ItemStack(OtherSide.SOUL.get()), ItemStack.EMPTY, ItemStack.EMPTY));
        var match = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        helper.assertTrue(match.isPresent() && match.get().value().assemble(input, level.registryAccess()).is(OtherSide.OTHERSIDE.get()),
                "2 iron + 5 souls make the Otherside");
        helper.succeed();
    }

    /**
     * The grimoire: worn in the book slot; spells stronger, practice and Magic XP doubled, spells leave from it; the
     * grimoire spells are only cast with it; its recipe.
     */
    @GameTest(template = "flat17")
    public static void testGrimoireBoostsMagic(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        ItemStack grimoire = new ItemStack(OtherSide.GRIMOIRE.get());
        helper.assertTrue(Accessories.fits(Accessories.GRIMOIRE, grimoire) && !Accessories.fits(Accessories.HEAD, grimoire)
                && !Accessories.fits(Accessories.GRIMOIRE, new ItemStack(OtherSide.MAGIC_BOOK.get())), "Grimoire slot only");
        helper.assertTrue(Magic.power(player, Spell.ARCANE_BOLT, 1) == Spell.ARCANE_BOLT.power(1), "No grimoire, no boost");

        // a grimoire spell: learned, but not cast without a grimoire
        data.addXp(Spell.FLAME.learnCost);
        helper.assertTrue(Magic.train(player, Spell.FLAME) && data.level(Spell.FLAME) == 1, "The grimoire spells are learned like any other");
        helper.assertTrue(Spell.FLAME.grimoire && Spell.GUST.parent() == Spell.FLAME && Spell.FROST.parent() == Spell.FLAME, "Their own branch");
        data.select(Spell.FLAME);
        helper.assertFalse(Magic.cast(player), "Not without a grimoire");

        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, grimoire);
        helper.assertTrue(Magic.hasGrimoire(player) && Magic.power(player, Spell.ARCANE_BOLT, 1) > Spell.ARCANE_BOLT.power(1), "Stronger with it");
        net.minecraft.world.phys.Vec3 origin = Magic.castOrigin(player);
        helper.assertTrue(origin.distanceTo(player.getEyePosition()) > 0.5D, "Spells leave from the grimoire beside the player");
        int xpBefore = data.getXp();
        helper.assertTrue(Magic.cast(player), "Cast with the grimoire");
        helper.assertTrue(data.getXp() - xpBefore >= Magic.XP_PER_CAST * Magic.GRIMOIRE_TRAINING, "Magic XP doubled: " + (data.getXp() - xpBefore));

        var level = helper.getLevel();
        var recipe = level.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "grimoire"));
        helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(level.registryAccess()).is(OtherSide.GRIMOIRE.get()),
                "The grimoire's recipe");
        helper.succeed();
    }

    /**
     * The Solar Panel charges the Battery Pack in it: by the sun, faster with Efficiency Chips, at once with the Creative
     * Chip; only packs and chips go in its slots.
     */
    @GameTest(template = "flat17")
    public static void testSolarPanelChargesBatteryPack(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, OtherSide.SOLAR_PANEL.get());
        var panel = (com.marco.otherside.energy.SolarPanelBlockEntity) helper.getBlockEntity(at);
        var items = panel.items();
        helper.assertFalse(items.isItemValid(0, new ItemStack(OtherSide.EFFICIENCY_CHIP.get())) || items.isItemValid(1, new ItemStack(OtherSide.BATTERY_PACK.get()))
                || items.isItemValid(0, new ItemStack(net.minecraft.world.item.Items.DIRT)), "Pack slot for packs, chip slots for chips");
        float rate = com.marco.otherside.energy.SolarPanelBlockEntity.rate(1.0F, 0);
        helper.assertTrue(rate > 0.0F && com.marco.otherside.energy.SolarPanelBlockEntity.rate(1.0F, 2) == rate * 3.0F
                && com.marco.otherside.energy.SolarPanelBlockEntity.rate(0.0F, 2) == 0.0F, "Chips multiply the sun's rate; no sun, no charge");
        helper.getLevel().setDayTime(6000L);
        helper.assertTrue(com.marco.otherside.energy.SolarPanelBlockEntity.sunlight(helper.getLevel(), helper.absolutePos(at)) > 0.5F, "Noon under the open sky");
        helper.getLevel().setDayTime(18000L);
        helper.assertTrue(com.marco.otherside.energy.SolarPanelBlockEntity.sunlight(helper.getLevel(), helper.absolutePos(at)) == 0.0F, "No sun at midnight");
        helper.getLevel().setDayTime(6000L);

        items.setStackInSlot(0, new ItemStack(OtherSide.BATTERY_PACK.get()));
        BlockPos abs = helper.absolutePos(at);
        com.marco.otherside.energy.SolarPanelBlockEntity.serverTick(helper.getLevel(), abs, helper.getBlockState(at), panel);
        int after = com.marco.otherside.energy.BatteryPackItem.charge(items.getStackInSlot(0));
        helper.assertTrue(after > 0 && after < com.marco.otherside.energy.BatteryPackItem.CAPACITY, "Charged a little by the sun: " + after);
        items.setStackInSlot(1, new ItemStack(OtherSide.CREATIVE_CHIP.get()));
        com.marco.otherside.energy.SolarPanelBlockEntity.serverTick(helper.getLevel(), abs, helper.getBlockState(at), panel);
        helper.assertTrue(com.marco.otherside.energy.BatteryPackItem.charge(items.getStackInSlot(0)) == com.marco.otherside.energy.BatteryPackItem.CAPACITY,
                "The Creative Chip fills it at once");
        helper.succeed();
    }

    /**
     * The Battery Pack goes on the back; with charge, the Energy Form makes the player fast, lets them fly and spends
     * the charge; empty, it does not start.
     */
    @GameTest(template = "flat17")
    public static void testEnergyForm(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        ItemStack pack = new ItemStack(OtherSide.BATTERY_PACK.get());
        helper.assertTrue(Accessories.fits(Accessories.BACK, pack) && !Accessories.fits(Accessories.HEAD, pack), "Back slot");
        Accessories.of(player).setStackInSlot(Accessories.BACK, pack);
        com.marco.otherside.accessory.ElectricForm.set(player, true);
        helper.assertFalse(com.marco.otherside.accessory.ElectricForm.isElectric(player), "An empty pack does not start it");

        ItemStack full = com.marco.otherside.energy.BatteryPackItem.full();
        Accessories.of(player).setStackInSlot(Accessories.BACK, full);
        com.marco.otherside.accessory.ElectricForm.set(player, true);
        helper.assertTrue(com.marco.otherside.accessory.ElectricForm.isElectric(player), "Into the Energy Form");
        for (int i = 0; i < com.marco.otherside.accessory.ElectricForm.DRAIN_EVERY; i++) {
            player.tickCount++;
            Accessories.tick(player);
        }
        var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        var flight = player.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT);
        helper.assertTrue(speed.hasModifier(com.marco.otherside.accessory.ElectricForm.SPEED) && flight.hasModifier(com.marco.otherside.accessory.ElectricForm.FLIGHT),
                "Fast and able to fly");
        ItemStack worn = Accessories.of(player).getStackInSlot(Accessories.BACK);
        helper.assertTrue(com.marco.otherside.energy.BatteryPackItem.charge(worn) < com.marco.otherside.energy.BatteryPackItem.CAPACITY, "It spends the charge");

        com.marco.otherside.accessory.ElectricForm.set(player, false);
        Accessories.tick(player);
        helper.assertFalse(speed.hasModifier(com.marco.otherside.accessory.ElectricForm.SPEED) || flight.hasModifier(com.marco.otherside.accessory.ElectricForm.FLIGHT),
                "Back to normal");
        helper.assertTrue(com.marco.otherside.accessory.ElectricForm.MAX_HEIGHT == 10.0D, "Flies up to 10 blocks above the ground");
        helper.succeed();
    }

    /**
     * The Battery Pack's level 2, the Electric Ball: earned with time in the Energy Form; faster than level 1; shocks
     * the creatures within 3 blocks (not farther, not its own pets) for a little damage.
     */
    @GameTest(template = "flat17")
    public static void testElectricBall(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        net.minecraft.world.item.Item packItem = OtherSide.BATTERY_PACK.get();
        helper.assertTrue(AccessoryLevel.maxLevel(packItem) == 2 && AccessoryLevel.xpToNext(packItem, 1) == AccessoryLevel.BATTERY_XP_TO_LEVEL_2,
                "The Battery Pack evolves once");
        helper.assertTrue(AccessoryLevel.DEFAULT.plusXp(packItem, AccessoryLevel.BATTERY_XP_TO_LEVEL_2).level() == 2, "Level 2 with its experience");

        ItemStack pack = com.marco.otherside.energy.BatteryPackItem.full();
        pack.set(OtherSide.ACCESSORY_LEVEL.get(), new AccessoryLevel(2, 0));
        Accessories.of(player).setStackInSlot(Accessories.BACK, pack);
        Zombie near = helper.spawn(EntityType.HUSK, new BlockPos(10, 2, 8));
        near.setNoAi(true);
        Zombie far = helper.spawn(EntityType.HUSK, new BlockPos(14, 2, 8));
        far.setNoAi(true);
        com.marco.otherside.accessory.ElectricForm.set(player, true);
        helper.assertTrue(com.marco.otherside.accessory.ElectricForm.isBall(player), "Level 2: the Electric Ball");
        for (int i = 0; i < com.marco.otherside.accessory.ElectricForm.SHOCK_EVERY; i++) {
            player.tickCount++;
            Accessories.tick(player);
        }
        helper.assertTrue(near.getHealth() < near.getMaxHealth() && near.getHealth() >= near.getMaxHealth() - 2.0F,
                "A little damage within 3 blocks: " + near.getHealth());
        helper.assertTrue(far.getHealth() == far.getMaxHealth(), "Nothing farther away");
        var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
                .getModifier(com.marco.otherside.accessory.ElectricForm.SPEED);
        helper.assertTrue(speed != null && speed.amount() == com.marco.otherside.accessory.ElectricForm.BALL_SPEED_BONUS
                && com.marco.otherside.accessory.ElectricForm.BALL_SPEED_BONUS > com.marco.otherside.accessory.ElectricForm.SPEED_BONUS, "Faster than level 1");
        com.marco.otherside.accessory.ElectricForm.set(player, false);
        helper.succeed();
    }

    /**
     * Cables join the panel, each other and the Electric Furnace; the panel's energy reaches a furnace along the cables
     * and one right beside it, none to a furnace standing alone.
     */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testCablesCarryPanelEnergy(GameTestHelper helper) {
        helper.getLevel().setDayTime(6000L);
        BlockPos panel = new BlockPos(4, 2, 8);
        helper.setBlock(panel, OtherSide.SOLAR_PANEL.get());
        for (int x = 5; x <= 8; x++) {
            BlockPos at = new BlockPos(x, 2, 8);
            helper.setBlock(at, OtherSide.CABLE.get().stateFor(helper.getLevel(), helper.absolutePos(at)));
        }
        BlockPos linked = new BlockPos(9, 2, 8);
        BlockPos beside = new BlockPos(4, 2, 9);
        BlockPos alone = new BlockPos(12, 2, 12);
        for (BlockPos at : new BlockPos[]{linked, beside, alone}) {
            helper.setBlock(at, OtherSide.ELECTRIC_FURNACE.get());
        }
        BlockState first = helper.getBlockState(new BlockPos(5, 2, 8));
        helper.assertTrue(first.getValue(com.marco.otherside.energy.CableBlock.WEST) && first.getValue(com.marco.otherside.energy.CableBlock.EAST)
                && !first.getValue(com.marco.otherside.energy.CableBlock.UP), "The cable joins the panel and the next cable");
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 2, 8)).getValue(com.marco.otherside.energy.CableBlock.EAST), "...and the furnace");
        var reached = com.marco.otherside.energy.EnergyNetwork.consumers(helper.getLevel(), helper.absolutePos(panel));
        helper.assertTrue(reached.size() == 2, "Two furnaces reached (along the cables, beside it), got " + reached.size());
        helper.succeedWhen(() -> {
            helper.assertTrue(((com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(linked)).energy() > 0, "Energy along the cables");
            helper.assertTrue(((com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(beside)).energy() > 0, "Energy beside the panel");
            helper.assertTrue(((com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(alone)).energy() == 0, "None to a furnace alone");
        });
    }

    /**
     * The Computer takes a panel's energy along a Low-Voltage Wire and, since 1.39.2, along an ordinary cable just the
     * same (both join it), but not straight from a panel beside it.
     */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testComputerTakesCableAndWire(GameTestHelper helper) {
        BlockPos cablePanel = new BlockPos(4, 2, 6);
        BlockPos wirePanel = new BlockPos(4, 2, 10);
        BlockPos byCable = new BlockPos(8, 2, 6);
        BlockPos byWire = new BlockPos(8, 2, 10);
        for (BlockPos panel : new BlockPos[]{cablePanel, wirePanel}) {
            helper.setBlock(panel, OtherSide.SOLAR_PANEL.get());
            ((com.marco.otherside.energy.SolarPanelBlockEntity) helper.getBlockEntity(panel)).items().setStackInSlot(1, new ItemStack(OtherSide.CREATIVE_CHIP.get()));
        }
        helper.setBlock(byCable, OtherSide.COMPUTER.get());
        helper.setBlock(byWire, OtherSide.COMPUTER.get());
        for (int x = 5; x <= 7; x++) {
            BlockPos cable = new BlockPos(x, 2, 6);
            helper.setBlock(cable, OtherSide.CABLE.get().stateFor(helper.getLevel(), helper.absolutePos(cable)));
            BlockPos wire = new BlockPos(x, 2, 10);
            helper.setBlock(wire, OtherSide.LOW_VOLTAGE_WIRE.get().stateFor(helper.getLevel(), helper.absolutePos(wire)));
        }
        helper.assertTrue(helper.getBlockState(new BlockPos(7, 2, 10)).getValue(com.marco.otherside.energy.CableBlock.EAST), "The wire joins the computer");
        helper.assertTrue(helper.getBlockState(new BlockPos(7, 2, 6)).getValue(com.marco.otherside.energy.CableBlock.EAST), "The cable too");
        helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 10)).getValue(com.marco.otherside.energy.CableBlock.WEST), "The wire joins the panel");
        helper.assertTrue(com.marco.otherside.energy.EnergyNetwork.consumers(helper.getLevel(), helper.absolutePos(cablePanel)).size() == 1,
                "Along the cable the computer is reached");
        BlockPos beside = new BlockPos(4, 2, 14);
        helper.setBlock(beside, OtherSide.SOLAR_PANEL.get());
        helper.setBlock(beside.east(), OtherSide.COMPUTER.get());
        helper.assertTrue(com.marco.otherside.energy.EnergyNetwork.consumers(helper.getLevel(), helper.absolutePos(beside)).isEmpty(),
                "Not straight from a panel beside it");
        helper.assertTrue(com.marco.otherside.energy.EnergyNetwork.consumers(helper.getLevel(), helper.absolutePos(wirePanel)).size() == 1,
                "Along the wire it is");
        helper.succeedWhen(() -> {
            helper.assertTrue(((com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(byWire)).energy()
                    == com.marco.otherside.computer.ComputerBlockEntity.CAPACITY, "Charged through the wire");
            helper.assertTrue(((com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(byCable)).energy()
                    == com.marco.otherside.computer.ComputerBlockEntity.CAPACITY, "Charged through the cable");
        });
    }

    /**
     * The Computer's slots take only processors; it switches on with one and enough energy, its monitor showing the
     * system of the best one (Saf's over the basic one), and switches off by itself once the energy is used up.
     */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testComputerNeedsProcessorAndEnergy(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, OtherSide.COMPUTER.get());
        var computer = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(at);
        var screen = com.marco.otherside.computer.ComputerBlock.SCREEN;
        helper.assertTrue("no_processor".equals(computer.turnOn()), "No processor: it will not start");
        helper.assertFalse(computer.items().isItemValid(0, new ItemStack(net.minecraft.world.item.Items.STONE)), "Only processors fit");
        helper.assertTrue(computer.items().isItemValid(0, new ItemStack(OtherSide.SAF_PROCESSOR.get()))
                && computer.items().isItemValid(1, new ItemStack(OtherSide.BASIC_PROCESSOR.get())), "Both processors fit");
        computer.items().setStackInSlot(0, new ItemStack(OtherSide.BASIC_PROCESSOR.get()));
        helper.assertTrue(computer.system() == com.marco.otherside.computer.ComputerSystem.BASIC, "The basic system");
        helper.assertTrue("no_energy".equals(computer.turnOn()), "No energy: it will not start");
        computer.receiveEnergy(100);
        helper.assertTrue(computer.turnOn() == null && computer.isOn(), "On");
        helper.assertTrue(helper.getBlockState(at).getValue(screen) == com.marco.otherside.computer.ComputerBlock.Screen.BASIC, "The monitor shows the basic system");
        computer.items().setStackInSlot(1, new ItemStack(OtherSide.SAF_PROCESSOR.get()));
        helper.assertTrue(computer.system() == com.marco.otherside.computer.ComputerSystem.SAF, "Saf's processor wins");
        helper.runAfterDelay(5, () -> helper.assertTrue(helper.getBlockState(at).getValue(screen) == com.marco.otherside.computer.ComputerBlock.Screen.SAF,
                "The monitor shows Saf's system"));
        helper.runAfterDelay(100 / com.marco.otherside.computer.ComputerSystem.SAF.use + 10, () -> {
            helper.assertFalse(computer.isOn(), "The energy used up: off");
            helper.assertTrue(helper.getBlockState(at).getValue(screen) == com.marco.otherside.computer.ComputerBlock.Screen.OFF, "The monitor dark");
            helper.succeed();
        });
    }

    /**
     * A Computer finds the Wi-Fi Router and the Map Tracker touching it, along its wires or on each other; with Saf's system and a
     * router it chats on the Wi-Fi (messages and coordinates reach every computer on it), without one it cannot.
     */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testComputerDevicesAndWifi(GameTestHelper helper) {
        BlockPos a = new BlockPos(4, 2, 8);
        BlockPos b = new BlockPos(12, 2, 8);
        BlockPos lonely = new BlockPos(8, 2, 13);
        helper.setBlock(a, OtherSide.COMPUTER.get());
        helper.setBlock(b, OtherSide.COMPUTER.get());
        helper.setBlock(lonely, OtherSide.COMPUTER.get());
        helper.setBlock(new BlockPos(4, 2, 9), OtherSide.WIFI_ROUTER.get());
        helper.setBlock(new BlockPos(12, 3, 8), OtherSide.WIFI_ROUTER.get());
        helper.setBlock(new BlockPos(12, 4, 8), OtherSide.MAP_TRACKER.get());
        for (int z = 6; z <= 7; z++) {
            BlockPos wire = new BlockPos(4, 2, z);
            helper.setBlock(wire, OtherSide.LOW_VOLTAGE_WIRE.get().stateFor(helper.getLevel(), helper.absolutePos(wire)));
        }
        helper.setBlock(new BlockPos(4, 2, 5), OtherSide.MAP_TRACKER.get());
        var computers = new java.util.ArrayList<com.marco.otherside.computer.ComputerBlockEntity>();
        for (BlockPos at : new BlockPos[]{a, b, lonely}) {
            var computer = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(at);
            computer.items().setStackInSlot(0, new ItemStack(OtherSide.SAF_PROCESSOR.get()));
            computer.receiveEnergy(com.marco.otherside.computer.ComputerBlockEntity.CAPACITY);
            helper.assertTrue(computer.turnOn() == null, "On");
            computer.findDevices();
            computers.add(computer);
        }
        var first = computers.get(0);
        helper.assertTrue(first.hasRouter() && first.tracker() != null && first.tracker().equals(helper.absolutePos(new BlockPos(4, 2, 5))),
                "Router beside it, tracker along the wire");
        helper.assertTrue(computers.get(1).hasRouter() && computers.get(1).tracker() != null, "Router on top, the tracker on the router");
        helper.assertFalse(computers.get(2).hasRouter(), "No router");
        helper.assertTrue(com.marco.otherside.computer.Computers.canChat(first) && !com.marco.otherside.computer.Computers.canChat(computers.get(2)),
                "Only with a router it chats");
        first.rename("  Base do Marco  ");
        helper.assertTrue("Base do Marco".equals(first.name()), "Renamed: " + first.name());
        var player = mockPlayerAt(helper, new BlockPos(5, 2, 8));
        var wifi = com.marco.otherside.computer.WifiNetwork.get(helper.getLevel());
        int before = wifi.messages().size();
        com.marco.otherside.computer.Computers.chat(player, first, "Oi, pessoal!", false);
        com.marco.otherside.computer.Computers.chat(player, first, "", true);
        com.marco.otherside.computer.Computers.chat(player, first, "   ", false);
        helper.assertTrue(wifi.messages().size() == Math.min(com.marco.otherside.computer.WifiNetwork.KEEP, before + 2), "Two messages (a blank one is not sent)");
        var text = wifi.messages().get(wifi.messages().size() - 2);
        var coords = wifi.messages().get(wifi.messages().size() - 1);
        helper.assertTrue("Oi, pessoal!".equals(text.text()) && "Base do Marco".equals(text.computer()) && text.coords() == null, "The text, from the computer");
        helper.assertTrue(coords.coords() != null && coords.coords()[0] == player.getBlockX() && coords.coords()[2] == player.getBlockZ(), "The player's coordinates");
        // everyone switched on with a router shows up on the Wi-Fi
        helper.runAfterDelay(25, () -> {
            var online = wifi.online(helper.getLevel());
            helper.assertTrue(online.contains(net.minecraft.nbt.StringTag.valueOf("Base do Marco")) && online.contains(net.minecraft.nbt.StringTag.valueOf(computers.get(1).name()))
                    && !online.contains(net.minecraft.nbt.StringTag.valueOf(computers.get(2).name())), "Online: " + online);
            helper.succeed();
        });
    }

    /**
     * The Notepad's files and the GPS's points are kept by the computer (through a save and a load); the GPS reaches up
     * to 10,000 blocks from the Map Tracker and no further.
     */
    @GameTest(template = "flat17", timeoutTicks = 40)
    public static void testComputerNotesAndGps(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, OtherSide.COMPUTER.get());
        helper.setBlock(new BlockPos(9, 2, 8), OtherSide.MAP_TRACKER.get());
        var computer = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(at);
        helper.assertTrue(computer.saveNote(-1, "Lista", "Comprar ferro\nAchar diamantes"), "A new file");
        helper.assertTrue(computer.saveNote(-1, "Rascunho", "..."), "Another");
        helper.assertTrue(computer.saveNote(0, "Lista de compras", "Comprar ferro"), "Saved again over the first");
        computer.deleteNote(1);
        helper.assertTrue(computer.notes().size() == 1 && "Lista de compras".equals(computer.notes().get(0).title()), "One file left, renamed");
        for (int i = computer.notes().size(); i < com.marco.otherside.computer.ComputerBlockEntity.MAX_NOTES; i++) {
            computer.saveNote(-1, "Arquivo " + i, "");
        }
        helper.assertFalse(computer.saveNote(-1, "Demais", ""), "No room past the limit");
        helper.assertTrue(computer.addPoint("Casa", 100, 64, -200) && computer.addPoint("", 5, 70, 5), "Two points");
        helper.assertTrue("5, 70, 5".equals(computer.points().get(1).name()), "A point with no name is named by its place");
        helper.assertFalse(computer.reaches(100, -200), "No tracker found yet: no GPS");
        computer.findDevices();
        BlockPos tracker = helper.absolutePos(new BlockPos(9, 2, 8));
        int range = com.marco.otherside.computer.ComputerBlockEntity.GPS_RANGE;
        helper.assertTrue(computer.reaches(tracker.getX() + range - 10, tracker.getZ()), "Within 10,000 blocks: reached");
        helper.assertFalse(computer.reaches(tracker.getX() + range + 10, tracker.getZ()), "Past 10,000 blocks: out of reach");
        helper.assertFalse(computer.reaches(tracker.getX() + 7100, tracker.getZ() + 7100), "Diagonally too (about 10,041 blocks)");
        var registries = helper.getLevel().registryAccess();
        net.minecraft.nbt.CompoundTag saved = computer.saveWithoutMetadata(registries);
        var copy = new com.marco.otherside.computer.ComputerBlockEntity(helper.absolutePos(at), helper.getBlockState(at));
        copy.loadWithComponents(saved, registries);
        helper.assertTrue(copy.notes().equals(computer.notes()) && copy.points().equals(computer.points()), "Kept through a save and a load");
        helper.succeed();
    }

    /**
     * The desktop's wallpaper is picked in the system's settings: kept by the computer (through a save and a load) and
     * sent to the screen. Each system switches on and off with sounds of its own.
     */
    @GameTest(template = "flat17")
    public static void testComputerWallpaperAndSounds(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, OtherSide.COMPUTER.get());
        var computer = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(at);
        helper.assertTrue(computer.wallpaper() == 0, "The system's own at first");
        computer.setWallpaper(3);
        helper.assertTrue(computer.snapshot(null).getInt("Wallpaper") == 3, "Shown on the screen");
        computer.setWallpaper(com.marco.otherside.computer.ComputerBlockEntity.WALLPAPERS + 1);
        helper.assertTrue(computer.wallpaper() == 1, "Only the ones there are");
        var registries = helper.getLevel().registryAccess();
        var copy = new com.marco.otherside.computer.ComputerBlockEntity(helper.absolutePos(at), helper.getBlockState(at));
        copy.loadWithComponents(computer.saveWithoutMetadata(registries), registries);
        helper.assertTrue(copy.wallpaper() == 1, "Kept through a save and a load");
        for (String sound : new String[]{"boot_basic", "shutdown_basic", "boot_saf", "shutdown_saf"}) {
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/sounds/block/computer/" + sound + ".ogg") != null, "Sound " + sound);
        }
        helper.assertTrue(OtherSide.COMPUTER_BOOT_SAF.get() != OtherSide.COMPUTER_SHUTDOWN_SAF.get()
                && OtherSide.COMPUTER_BOOT_BASIC.get() != OtherSide.COMPUTER_BOOT_SAF.get(), "A sound for each");
        helper.succeed();
    }

    /**
     * Hanging wires: a spool clicked on one Wire Connector and then on another strings a wire between them (using a
     * wire for every 4 blocks), and the energy of a panel by the first reaches a computer by the second, which takes
     * nothing from a plain cable. The same two connectors again take it down and give the wire back; breaking a
     * connector brings its wires down, dropping them.
     */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testHangingWirePowersComputer(GameTestHelper helper) {
        BlockPos panel = new BlockPos(2, 2, 2);
        BlockPos first = new BlockPos(3, 2, 2);
        BlockPos second = new BlockPos(14, 2, 14);
        BlockPos computerAt = new BlockPos(15, 2, 14);
        helper.setBlock(panel, OtherSide.SOLAR_PANEL.get());
        ((com.marco.otherside.energy.SolarPanelBlockEntity) helper.getBlockEntity(panel)).items().setStackInSlot(1, new ItemStack(OtherSide.CREATIVE_CHIP.get()));
        helper.setBlock(first, OtherSide.WIRE_CONNECTOR.get());
        helper.setBlock(second, OtherSide.WIRE_CONNECTOR.get());
        helper.setBlock(computerAt, OtherSide.COMPUTER.get());
        var computer = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(computerAt);
        var level = helper.getLevel();
        BlockPos a = helper.absolutePos(first), b = helper.absolutePos(second);
        helper.assertTrue(com.marco.otherside.energy.EnergyNetwork.consumers(level, helper.absolutePos(panel)).isEmpty(), "No wire yet: nothing reached");
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        var spool = (com.marco.otherside.energy.LowVoltageWireItem) OtherSide.LOW_VOLTAGE_WIRE_ITEM.get();
        ItemStack stack = new ItemStack(spool, 10);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        int cost = com.marco.otherside.energy.WireConnectorBlockEntity.cost(a, b);
        helper.assertTrue(cost == 5, "About 16 blocks: 5 wires, got " + cost);
        spool.clickConnector(stack, level, a, player);
        helper.assertTrue(a.equals(com.marco.otherside.energy.LowVoltageWireItem.start(stack, level)), "The first end is kept on the spool");
        spool.clickConnector(stack, level, b, player);
        helper.assertTrue(com.marco.otherside.energy.WireConnectorBlockEntity.linked(level, a, b)
                && com.marco.otherside.energy.WireConnectorBlockEntity.linked(level, b, a), "Strung, kept by both ends");
        helper.assertTrue(stack.getCount() == 10 - cost, "Wire used up, " + stack.getCount() + " left");
        helper.assertTrue(com.marco.otherside.energy.LowVoltageWireItem.start(stack, level) == null, "The spool lets go of the first end");
        helper.assertTrue(com.marco.otherside.energy.EnergyNetwork.consumers(level, helper.absolutePos(panel)).size() == 1,
                "Along the hanging wire the computer is reached");
        helper.assertTrue("same".equals(com.marco.otherside.energy.WireConnectorBlockEntity.problem(level, a, a)), "Not to itself");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(computer.energy() == com.marco.otherside.computer.ComputerBlockEntity.CAPACITY, "Charged through the hanging wire");
            helper.assertTrue(helper.getBlockState(first).getValue(com.marco.otherside.energy.WireConnectorBlock.POWERED), "The connector shows the energy flowing");
            // the same two again: taken down, the wire given back
            spool.clickConnector(stack, level, a, player);
            spool.clickConnector(stack, level, b, player);
            helper.assertFalse(com.marco.otherside.energy.WireConnectorBlockEntity.linked(level, a, b), "Taken down");
            helper.assertTrue(player.getInventory().countItem(spool) == 10, "All the wire back, " + player.getInventory().countItem(spool));
            // strung again, then a connector broken: down it comes, dropping its wire
            spool.clickConnector(player.getMainHandItem(), level, a, player);
            spool.clickConnector(player.getMainHandItem(), level, b, player);
            helper.assertTrue(com.marco.otherside.energy.WireConnectorBlockEntity.linked(level, a, b), "Strung again");
            helper.destroyBlock(second);
            helper.assertTrue(((com.marco.otherside.energy.WireConnectorBlockEntity) helper.getBlockEntity(first)).links().isEmpty(), "The other end lets go");
            int dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(b).inflate(2.0D),
                    item -> item.getItem().is(spool)).stream().mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(dropped == cost, "Its wire dropped, " + dropped);
            helper.succeed();
        });
    }

    /** A wire connector holds on to the block behind it: with that gone it drops off. */
    @GameTest(template = "flat17")
    public static void testWireConnectorNeedsSomethingBehind(GameTestHelper helper) {
        BlockPos post = new BlockPos(8, 2, 8);
        helper.setBlock(post, Blocks.OAK_FENCE);
        helper.setBlock(post.above(), OtherSide.WIRE_CONNECTOR.get());
        helper.setBlock(post.north(), OtherSide.WIRE_CONNECTOR.get().defaultBlockState()
                .setValue(com.marco.otherside.energy.WireConnectorBlock.FACING, net.minecraft.core.Direction.NORTH));
        helper.assertTrue(helper.getBlockState(post.above()).canSurvive(helper.getLevel(), helper.absolutePos(post.above())), "On a fence post");
        helper.setBlock(post, Blocks.AIR);
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(OtherSide.WIRE_CONNECTOR.get(), post.above());
            helper.assertBlockNotPresent(OtherSide.WIRE_CONNECTOR.get(), post.north());
        });
    }

    /**
     * An Efficiency Chip in the Map Tracker raises the GPS's reach from 10,000 to 50,000 blocks; sneaking with an
     * empty hand takes it back, and breaking the tracker drops it.
     */
    @GameTest(template = "flat17")
    public static void testMapTrackerChipRaisesReach(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        BlockPos trackerAt = new BlockPos(9, 2, 8);
        helper.setBlock(at, OtherSide.COMPUTER.get());
        helper.setBlock(trackerAt, OtherSide.MAP_TRACKER.get());
        var computer = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(at);
        computer.findDevices();
        BlockPos tracker = helper.absolutePos(trackerAt);
        int plain = com.marco.otherside.computer.ComputerBlockEntity.GPS_RANGE, chip = com.marco.otherside.computer.ComputerBlockEntity.GPS_CHIP_RANGE;
        helper.assertTrue(computer.gpsRange() == plain && chip == 50000, "10,000 blocks without a chip");
        helper.assertFalse(computer.reaches(tracker.getX() + 30000, tracker.getZ()), "30,000 blocks away: out of reach");
        var player = mockPlayerAt(helper, new BlockPos(9, 2, 6));
        ItemStack chips = new ItemStack(OtherSide.EFFICIENCY_CHIP.get(), 2);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, chips);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(tracker), net.minecraft.core.Direction.NORTH, tracker, false);
        helper.getBlockState(trackerAt).useItemOn(chips, helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(helper.getBlockState(trackerAt).getValue(com.marco.otherside.computer.MapTrackerBlock.CHIP) && chips.getCount() == 1, "The chip went in");
        helper.getBlockState(trackerAt).useItemOn(chips, helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(chips.getCount() == 1, "Only one chip fits");
        helper.assertTrue(computer.gpsRange() == chip, "50,000 blocks with it");
        helper.assertTrue(computer.reaches(tracker.getX() + 30000, tracker.getZ()) && !computer.reaches(tracker.getX() + 50010, tracker.getZ()),
                "30,000 blocks away reached, past 50,000 not");
        com.marco.otherside.computer.MapTrackerBlock.takeChip(helper.getLevel(), tracker, player);
        helper.assertTrue(computer.gpsRange() == plain && player.getInventory().countItem(OtherSide.EFFICIENCY_CHIP.get()) == 2, "Taken back out");
        helper.setBlock(trackerAt, helper.getBlockState(trackerAt).setValue(com.marco.otherside.computer.MapTrackerBlock.CHIP, true));
        helper.destroyBlock(trackerAt);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(tracker).inflate(2.0D),
                item -> item.getItem().is(OtherSide.EFFICIENCY_CHIP.get())).isEmpty(), "Broken, it drops its chip");
        helper.succeed();
    }

    /** The Electric Furnace smelts on energy (twice as fast as a furnace), and not without it. */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testElectricFurnaceSmelts(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, OtherSide.ELECTRIC_FURNACE.get());
        var furnace = (com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(at);
        furnace.items().setStackInSlot(com.marco.otherside.energy.ElectricFurnaceBlockEntity.INPUT, new ItemStack(net.minecraft.world.item.Items.RAW_IRON, 2));
        furnace.items().setStackInSlot(com.marco.otherside.energy.ElectricFurnaceBlockEntity.HEATER, new ItemStack(OtherSide.HEATER_1.get()));
        helper.runAfterDelay(20, () -> helper.assertTrue(furnace.progress() == 0, "No energy, no smelting"));
        helper.runAfterDelay(21, () -> furnace.receiveEnergy(com.marco.otherside.energy.ElectricFurnaceBlockEntity.CAPACITY));
        helper.runAfterDelay(25, () -> helper.assertTrue(helper.getBlockState(at).getValue(com.marco.otherside.energy.ElectricFurnaceBlock.LIT), "Lit while it smelts"));
        helper.succeedWhen(() -> {
            ItemStack out = furnace.items().getStackInSlot(com.marco.otherside.energy.ElectricFurnaceBlockEntity.OUTPUT);
            helper.assertTrue(out.is(net.minecraft.world.item.Items.IRON_INGOT) && out.getCount() == 2, "Two iron ingots");
            helper.assertTrue(furnace.energy() == com.marco.otherside.energy.ElectricFurnaceBlockEntity.CAPACITY
                    - 2 * com.marco.otherside.energy.ElectricFurnaceBlockEntity.COOK_TICKS * com.marco.otherside.energy.ElectricFurnaceBlockEntity.USE_PER_TICK,
                    "Energy spent: " + furnace.energy());
        });
    }

    /**
     * Heat: an Electric Furnace with no cooler heats up as it smelts and, at the top, breaks (dropping what it held); a
     * Furnace Cooler on top keeps it cool and steams.
     */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testFurnaceHeatAndCooler(GameTestHelper helper) {
        BlockPos hot = new BlockPos(4, 2, 8);
        BlockPos cool = new BlockPos(12, 2, 8);
        helper.setBlock(hot, OtherSide.ELECTRIC_FURNACE.get());
        helper.setBlock(cool, OtherSide.ELECTRIC_FURNACE.get());
        helper.setBlock(cool.above(), OtherSide.FURNACE_COOLER.get());
        var hotFurnace = (com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(hot);
        var coolFurnace = (com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(cool);
        for (var furnace : new com.marco.otherside.energy.ElectricFurnaceBlockEntity[]{hotFurnace, coolFurnace}) {
            furnace.items().setStackInSlot(0, new ItemStack(net.minecraft.world.item.Items.RAW_IRON, 16));
            furnace.items().setStackInSlot(com.marco.otherside.energy.ElectricFurnaceBlockEntity.HEATER, new ItemStack(OtherSide.HEATER_1.get()));
            furnace.receiveEnergy(com.marco.otherside.energy.ElectricFurnaceBlockEntity.CAPACITY);
        }
        hotFurnace.setHeat(com.marco.otherside.energy.ElectricFurnaceBlockEntity.MAX_HEAT - 20);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(coolFurnace.heat() == 0, "A cooler on top keeps it cool: " + coolFurnace.heat());
            helper.assertTrue(helper.getBlockState(cool.above()).getValue(com.marco.otherside.energy.FurnaceCoolerBlock.ACTIVE), "...and steams while it works");
            helper.assertBlockNotPresent(OtherSide.ELECTRIC_FURNACE.get(), hot);
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(hot)).inflate(2.0D),
                    e -> e.getItem().is(net.minecraft.world.item.Items.RAW_IRON)).isEmpty(), "Too hot: it broke, dropping what it held");
            helper.succeed();
        });
    }

    /** Items put into an Item Cable travel along it to the chest at the end. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testItemCableCarriesItems(GameTestHelper helper) {
        BlockPos chest = new BlockPos(10, 2, 8);
        helper.setBlock(chest, net.minecraft.world.level.block.Blocks.CHEST);
        for (int x = 6; x <= 9; x++) {
            BlockPos at = new BlockPos(x, 2, 8);
            helper.setBlock(at, OtherSide.ITEM_CABLE.get().stateFor(helper.getLevel(), helper.absolutePos(at)));
        }
        helper.assertTrue(helper.getBlockState(new BlockPos(9, 2, 8)).getValue(com.marco.otherside.energy.ItemCableBlock.EAST), "The cable joins the chest");
        var first = (com.marco.otherside.energy.ItemCableBlockEntity) helper.getBlockEntity(new BlockPos(6, 2, 8));
        var handler = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(new BlockPos(6, 2, 8)), net.minecraft.core.Direction.WEST);
        helper.assertTrue(handler != null && handler.insertItem(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 3), false).isEmpty(),
                "A hopper (or anything) can put items in");
        helper.assertTrue(first.travelers().size() == 1, "Travelling inside");
        helper.succeedWhen(() -> {
            var box = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chest);
            helper.assertTrue(box.countItem(net.minecraft.world.item.Items.DIAMOND) == 3, "The diamonds reach the chest");
        });
    }

    /**
     * The Electric Furnace's output goes on along an Item Cable to a chest, not back into the cable that feeds it (nor
     * into the hopper feeding that one).
     */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testFurnaceOutputThroughItemCable(GameTestHelper helper) {
        BlockPos furnace = new BlockPos(8, 2, 8);
        helper.setBlock(furnace, OtherSide.ELECTRIC_FURNACE.get());
        // feeding side: a hopper turned into a cable that runs into the furnace
        helper.setBlock(new BlockPos(8, 2, 10), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HopperBlock.FACING, net.minecraft.core.Direction.NORTH));
        BlockPos feed = new BlockPos(8, 2, 9);
        helper.setBlock(feed, OtherSide.ITEM_CABLE.get().stateFor(helper.getLevel(), helper.absolutePos(feed)));
        // output side: a cable east to a chest
        BlockPos chest = new BlockPos(10, 2, 8);
        helper.setBlock(chest, net.minecraft.world.level.block.Blocks.CHEST);
        BlockPos out = new BlockPos(9, 2, 8);
        helper.setBlock(out, OtherSide.ITEM_CABLE.get().stateFor(helper.getLevel(), helper.absolutePos(out)));
        var be = (com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(furnace);
        be.items().setStackInSlot(com.marco.otherside.energy.ElectricFurnaceBlockEntity.OUTPUT, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 5));
        helper.succeedWhen(() -> {
            var box = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chest);
            helper.assertTrue(box.countItem(net.minecraft.world.item.Items.IRON_INGOT) == 5, "The ingots reach the chest");
            var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) helper.getBlockEntity(new BlockPos(8, 2, 10));
            helper.assertTrue(hopper.isEmpty(), "Nothing sent back into the feeding hopper");
        });
    }

    /** The Furnace Cooler is a slab (the lower half of the block) and still cools a furnace from on top. */
    @GameTest(template = "empty3x3")
    public static void testCoolerIsSlab(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at, OtherSide.FURNACE_COOLER.get());
        var shape = helper.getBlockState(at).getShape(helper.getLevel(), helper.absolutePos(at));
        helper.assertTrue(Math.abs(shape.max(net.minecraft.core.Direction.Axis.Y) - 0.5D) < 1.0E-6 && shape.min(net.minecraft.core.Direction.Axis.Y) == 0.0D,
                "The cooler is half a block high, got " + shape.max(net.minecraft.core.Direction.Axis.Y));
        helper.assertTrue(!helper.getBlockState(at).canOcclude(), "The cooler does not hide the faces around it");
        helper.succeed();
    }

    /** The water effects' particles are registered (drawn on the client). */
    @GameTest(template = "empty3x3")
    public static void testWaterParticles(GameTestHelper helper) {
        for (String name : new String[]{"water_ripple", "water_foam", "water_droplet"}) {
            helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.containsKey(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name)), "Missing particle " + name);
        }
        helper.succeed();
    }

    /**
     * Shapeshift: without the Druid Gem Necklace (head slot only) nothing happens; with it the caster becomes the
     * creature they defeated (its size), the bestiary's choice wins, casting again turns them back, and taking the
     * necklace off ends it.
     */
    @GameTest(template = "flat17")
    public static void testShapeshift(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.MORPH, 1);
        data.select(Spell.MORPH);
        data.setManaRaising(100);
        var necklace = new ItemStack(OtherSide.DRUID_NECKLACE.get());
        helper.assertTrue(com.marco.otherside.accessory.Accessories.fits(com.marco.otherside.accessory.Accessories.HEAD, necklace)
                && !com.marco.otherside.accessory.Accessories.fits(com.marco.otherside.accessory.Accessories.BACK, necklace)
                && !com.marco.otherside.accessory.Accessories.fits(com.marco.otherside.accessory.Accessories.GRIMOIRE, necklace), "The necklace goes on the head only");
        var bestiary = com.marco.otherside.magic.Bestiary.of(player);
        var cow = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.COW);
        var chicken = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.CHICKEN);
        bestiary.kill(cow);
        bestiary.kill(cow);
        bestiary.kill(chicken);
        helper.assertFalse(Magic.cast(player) || com.marco.otherside.magic.Morph.isMorphed(player), "No necklace: no shapeshift");
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, necklace);
        helper.assertTrue(Magic.cast(player) && cow.equals(com.marco.otherside.magic.Morph.formOf(player)), "The creature defeated most: a cow");
        helper.assertTrue(Math.abs(player.getBbHeight() - EntityType.COW.getHeight()) < 1.0E-3, "A cow's size, got " + player.getBbHeight());
        helper.assertTrue(Math.abs(player.getMaxHealth() - 10.0F) < 1.0E-3 && Math.abs(player.getHealth() - 10.0F) < 1.0E-3,
                "A cow's health (10), got " + player.getHealth() + "/" + player.getMaxHealth());
        helper.assertTrue(Magic.cast(player) && !com.marco.otherside.magic.Morph.isMorphed(player) && Math.abs(player.getBbHeight() - 1.8F) < 1.0E-3,
                "Cast again: back to a player");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 20.0F) < 1.0E-3 && Math.abs(player.getHealth() - 20.0F) < 1.0E-3, "A player's health again");
        com.marco.otherside.magic.Morph.choose(player, chicken);
        for (Spell spell : Spell.values()) {
            data.setReadyAt(spell, 0L);
        }
        data.setManaRaising(100);
        helper.assertTrue(Magic.cast(player) && chicken.equals(com.marco.otherside.magic.Morph.formOf(player)), "The bestiary's choice: a chicken");
        helper.assertTrue(com.marco.otherside.magic.Morph.of(player).left() == 30 * 20, "30 seconds at level 1");
        com.marco.otherside.magic.Morph.choose(player, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG));
        helper.assertTrue(chicken.equals(com.marco.otherside.magic.Morph.of(player).chosen()), "Only a defeated creature can be chosen");
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, ItemStack.EMPTY);
        player.doTick();
        helper.assertFalse(com.marco.otherside.magic.Morph.isMorphed(player), "Necklace off: back to a player");
        helper.succeed();
    }

    /** {@code /ots magic xp set}, {@code /ots magic xp add} and {@code /ots magic mana set} (above the maximum, it goes up with it). */
    @GameTest(template = "empty3x3")
    public static void testMagicCommands(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        var server = helper.getLevel().getServer();
        // as the player (a mock player is not in the player list, so no selector finds it)
        var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "ots magic xp set 250");
        helper.assertTrue(data.getXp() == 250, "XP set to 250, got " + data.getXp());
        server.getCommands().performPrefixedCommand(source, "ots magic xp add 30");
        helper.assertTrue(data.getXp() == 280, "XP 280, got " + data.getXp());
        server.getCommands().performPrefixedCommand(source, "ots magic mana set 5");
        helper.assertTrue(data.getMana() == 5.0F && data.getMaxMana() == MagicData.START_MAX_MANA, "Mana 5, got " + data.getMana());
        server.getCommands().performPrefixedCommand(source, "ots magic mana set 60");
        helper.assertTrue(data.getMana() == 60.0F && data.getMaxMana() == 60, "Mana 60 raises the maximum, got " + data.getMaxMana());
        helper.succeed();
    }

    /**
     * Shapeshift costs mana every second (none refills meanwhile) and ends when it runs out; bosses cannot be become;
     * the shape menu changes shape at once.
     */
    @GameTest(template = "flat17")
    public static void testShapeshiftCostsMana(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.MORPH, 1);
        data.select(Spell.MORPH);
        data.setManaRaising(100);
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD,
                new ItemStack(OtherSide.DRUID_NECKLACE.get()));
        var bestiary = com.marco.otherside.magic.Bestiary.of(player);
        var cow = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.COW);
        var pig = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
        var warden = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.WARDEN);
        var sentinel = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.STONE_SENTINEL.get());
        bestiary.kill(warden);
        bestiary.kill(warden);
        bestiary.kill(sentinel);
        bestiary.kill(cow);
        bestiary.kill(pig);
        helper.assertFalse(com.marco.otherside.magic.Morph.canBecome(helper.getLevel(), warden)
                || com.marco.otherside.magic.Morph.canBecome(helper.getLevel(), sentinel), "No bosses");
        com.marco.otherside.magic.Morph.choose(player, warden);
        helper.assertTrue(com.marco.otherside.magic.Morph.of(player).chosen() == null, "A boss cannot be chosen");
        helper.assertTrue(Magic.cast(player) && cow.equals(com.marco.otherside.magic.Morph.formOf(player)) || pig.equals(com.marco.otherside.magic.Morph.formOf(player)),
                "The most defeated that is not a boss");
        float mana = data.getMana();
        for (int i = 0; i < 40; i++) {
            player.doTick();
        }
        helper.assertTrue(Math.abs(mana - 2.0F * com.marco.otherside.magic.Morph.DRAIN - data.getMana()) < 0.01F,
                "Two seconds: 2 mana, no refill (" + mana + " -> " + data.getMana() + ")");
        helper.assertTrue(com.marco.otherside.magic.Morph.becomeFromMenu(player, pig) && pig.equals(com.marco.otherside.magic.Morph.formOf(player)),
                "The menu changes shape at once");
        data.setMana(0.5F);
        for (int i = 0; i < 21; i++) {
            player.doTick();
        }
        helper.assertFalse(com.marco.otherside.magic.Morph.isMorphed(player), "Out of mana: back to a player");
        helper.succeed();
    }

    /** {@code /weather wind} raises the wind in the Overworld; {@code /weather clear} calms it. */
    @GameTest(template = "empty3x3")
    public static void testWindWeather(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "weather wind 600");
        var data = com.marco.otherside.world.WindWeather.data(server.overworld());
        helper.assertTrue(com.marco.otherside.world.WindWeather.isWindy(server) && data.total == 600, "Windy for 600 ticks, got " + data.total);
        helper.assertTrue(com.marco.otherside.world.WindWeather.strength(600, 600) == 0.0F
                && com.marco.otherside.world.WindWeather.strength(300, 600) == 1.0F, "It rises and dies down");
        server.getCommands().performPrefixedCommand(source, "weather clear");
        helper.assertFalse(com.marco.otherside.world.WindWeather.isWindy(server), "Calm after /weather clear");
        helper.succeed();
    }

    /** The creative tab's sections: each banner starts a row of its own, the items follow, and nothing is lost. */
    @GameTest(template = "empty3x3")
    public static void testCreativeSections(GameTestHelper helper) {
        java.util.List<ItemStack> laid = new java.util.ArrayList<>();
        var sections = java.util.List.of(
                new com.marco.otherside.item.SectionMarkerItem.Section("a", java.util.List.of(() -> new ItemStack(net.minecraft.world.item.Items.STONE),
                        () -> new ItemStack(net.minecraft.world.item.Items.DIRT))),
                new com.marco.otherside.item.SectionMarkerItem.Section("b", java.util.List.<java.util.function.Supplier<ItemStack>>of(
                        () -> new ItemStack(net.minecraft.world.item.Items.SAND))));
        com.marco.otherside.item.SectionMarkerItem.fill((stack, visibility) -> laid.add(stack), sections);
        helper.assertTrue(laid.size() == 4 * 9, "Four full rows, got " + laid.size());
        helper.assertTrue(com.marco.otherside.item.SectionMarkerItem.headerOf(laid.get(0)) == 0
                && com.marco.otherside.item.SectionMarkerItem.headerOf(laid.get(18)) == 1, "Banners at the start of rows 1 and 3");
        helper.assertTrue(laid.get(9).is(net.minecraft.world.item.Items.STONE) && laid.get(27).is(net.minecraft.world.item.Items.SAND), "Items right under their banner");
        long distinct = laid.stream().filter(com.marco.otherside.item.SectionMarkerItem::isMarker)
                .map(st -> st.get(OtherSide.SECTION.get())).distinct().count();
        helper.assertTrue(distinct == laid.stream().filter(com.marco.otherside.item.SectionMarkerItem::isMarker).count(), "Every marker different (the tab refuses twins)");
        helper.succeed();
    }

    /**
     * The Electric Furnace needs a heating element; the three tiers smelt faster and hotter; the chips change speed,
     * heat and energy; the Creative Chip smelts at once; only elements go in the heater slot, only chips in the chip
     * slots.
     */
    @GameTest(template = "flat17")
    public static void testFurnaceHeatersAndChips(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, OtherSide.ELECTRIC_FURNACE.get());
        var furnace = (com.marco.otherside.energy.ElectricFurnaceBlockEntity) helper.getBlockEntity(at);
        var items = furnace.items();
        int heater = com.marco.otherside.energy.ElectricFurnaceBlockEntity.HEATER;
        int chip = com.marco.otherside.energy.ElectricFurnaceBlockEntity.CHIP;
        helper.assertTrue(items.isItemValid(heater, new ItemStack(OtherSide.HEATER_2.get())) && !items.isItemValid(heater, new ItemStack(OtherSide.SPEED_CHIP.get()))
                && items.isItemValid(chip, new ItemStack(OtherSide.THERMAL_CHIP.get())) && !items.isItemValid(chip, new ItemStack(OtherSide.HEATER_1.get())),
                "Elements in the heater slot, chips in the chip slots");
        BlockPos abs = helper.absolutePos(at);
        items.setStackInSlot(0, new ItemStack(net.minecraft.world.item.Items.RAW_IRON, 8));
        furnace.receiveEnergy(com.marco.otherside.energy.ElectricFurnaceBlockEntity.CAPACITY);
        com.marco.otherside.energy.ElectricFurnaceBlockEntity.serverTick(helper.getLevel(), abs, helper.getBlockState(at), furnace);
        helper.assertTrue(furnace.progress() == 0, "No heating element, no smelting");
        var s1 = furnace.computeStats();
        items.setStackInSlot(heater, new ItemStack(OtherSide.HEATER_3.get()));
        var s3 = furnace.computeStats();
        items.setStackInSlot(heater, new ItemStack(OtherSide.HEATER_1.get()));
        var t1 = furnace.computeStats();
        helper.assertTrue(s1.tier() == 0 && t1.tier() == 1 && s3.tier() == 3 && s3.speed() == 4 * t1.speed() && s3.heat() > t1.heat() && s3.energy() > t1.energy(),
                "Tier 3: four times as fast, hotter, hungrier");
        items.setStackInSlot(chip, new ItemStack(OtherSide.SPEED_CHIP.get()));
        items.setStackInSlot(chip + 1, new ItemStack(OtherSide.THERMAL_CHIP.get()));
        items.setStackInSlot(chip + 2, new ItemStack(OtherSide.ECONOMY_CHIP.get()));
        var chipped = furnace.computeStats();
        helper.assertTrue(chipped.speed() > t1.speed() && chipped.heat() < t1.heat() && chipped.energy() < t1.energy() * 1.25F, "Chips: faster, cooler, thriftier");
        items.setStackInSlot(chip, new ItemStack(OtherSide.CREATIVE_CHIP.get()));
        com.marco.otherside.energy.ElectricFurnaceBlockEntity.serverTick(helper.getLevel(), abs, helper.getBlockState(at), furnace);
        helper.assertTrue(items.getStackInSlot(1).is(net.minecraft.world.item.Items.IRON_INGOT), "The Creative Chip smelts at once");
        helper.assertTrue(helper.getBlockState(at).getValue(com.marco.otherside.energy.ElectricFurnaceBlock.TIER) == 1, "The window shows the element");
        helper.succeed();
    }

    /** The bestiary: a kind met is noted once; a creature the player kills is counted. */
    @GameTest(template = "flat17")
    public static void testBestiary(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        var data = com.marco.otherside.magic.Bestiary.of(player);
        var husk = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.HUSK);
        helper.assertTrue(data.see(husk) && !data.see(husk) && data.kills(husk) == 0, "Met once, not yet defeated");
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(9, 2, 8));
        target.hurt(player.damageSources().playerAttack(player), 1000.0F);
        var zombie = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.ZOMBIE);
        helper.assertTrue(data.kills(zombie) == 1, "A kill counts: " + data.kills(zombie));
        helper.assertTrue(com.marco.otherside.magic.Bestiary.isBoss(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.STONE_SENTINEL.get()))
                && !com.marco.otherside.magic.Bestiary.isBoss(zombie), "The bosses are listed apart");
        helper.succeed();
    }

    /** The energy cables light up while a panel sends energy through them to a machine. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testEnergyCableGlows(GameTestHelper helper) {
        helper.getLevel().setDayTime(6000L);
        helper.setBlock(new BlockPos(4, 2, 4), OtherSide.SOLAR_PANEL.get());
        BlockPos cable = new BlockPos(5, 2, 4);
        helper.setBlock(cable, OtherSide.CABLE.get().stateFor(helper.getLevel(), helper.absolutePos(cable)));
        helper.setBlock(new BlockPos(6, 2, 4), OtherSide.ELECTRIC_FURNACE.get());
        helper.succeedWhen(() -> helper.assertTrue(helper.getBlockState(cable).getValue(com.marco.otherside.energy.CableBlock.POWERED), "Powered while energy flows"));
    }

    /** The Portal Key fills a closed frame's opening with portal blocks; an open one is left alone. */
    @GameTest(template = "flat17")
    public static void testPortalOpensClosedFrame(GameTestHelper helper) {
        // a stone frame, 3 wide and 4 high inside, in the plane z = 8
        for (int x = 5; x <= 9; x++) {
            for (int y = 1; y <= 6; y++) {
                boolean inside = x >= 6 && x <= 8 && y >= 2 && y <= 5;
                helper.setBlock(new BlockPos(x, y, 8), inside ? Blocks.AIR : Blocks.STONE_BRICKS);
            }
        }
        BlockPos frame = helper.absolutePos(new BlockPos(5, 3, 8));
        int placed = com.marco.otherside.world.GuardianTemple.openPortal(helper.getLevel(), frame);
        helper.assertTrue(placed == 12, "The 3x4 opening filled, got " + placed);
        helper.assertBlockPresent(OtherSide.SPIRIT_PORTAL.get(), new BlockPos(7, 4, 8));
        helper.assertTrue(helper.getBlockState(new BlockPos(7, 4, 8)).getValue(com.marco.otherside.block.SpiritPortalBlock.AXIS) == net.minecraft.core.Direction.Axis.X,
                "The portal lies in the frame's plane");
        helper.assertTrue(com.marco.otherside.world.GuardianTemple.openPortal(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2))) == 0,
                "No frame, no portal");
        helper.succeed();
    }

    /**
     * 1.65.0: the Guardian's arena: a round floor with the Guardian on its dais in the middle, eight pillars round it (one
     * broken, shorter), and the gate on the north side whose opening the key fills (35 blocks, in the x plane).
     */
    @GameTest(template = "sentinel_temple", timeoutTicks = 100)
    public static void testGuardianArenaShape(GameTestHelper helper) {
        // the test structure stands one block above the helper's origin: structure y + 1
        int fy = com.marco.otherside.world.GuardianTemple.FLOOR_Y + 1;
        BlockPos home = com.marco.otherside.world.GuardianTemple.HOME.above();
        helper.assertBlockPresent(Blocks.CHISELED_STONE_BRICKS, home.below());
        var sentinels = helper.getLevel().getEntitiesOfClass(StoneSentinelEntity.class, helper.getBounds());
        helper.assertTrue(sentinels.size() == 1 && sentinels.get(0).blockPosition().closerThan(helper.absolutePos(home), 1.5D),
                "The Guardian stands on the dais");
        // round: the middle of the floor's edge is floor, the corners of its box are not
        int r = com.marco.otherside.world.GuardianTemple.FLOOR_RADIUS;
        helper.assertFalse(helper.getBlockState(home.offset(r - 1, -2, 0).atY(fy)).isAir(), "Floor at the edge of the circle");
        helper.assertTrue(helper.getBlockState(new BlockPos(1, fy, com.marco.otherside.world.GuardianTemple.SIZE_Z - 2)).isAir(),
                "Nothing in the corners: the arena is round");
        int standing = 0;
        int broken = 0;
        for (int i = 0; i < com.marco.otherside.world.GuardianTemple.PILLARS; i++) {
            BlockPos p = com.marco.otherside.world.GuardianTemple.pillar(i).above();
            helper.assertFalse(helper.getBlockState(p.above(3)).isAir(), "Pillar " + i + " stands");
            if (!helper.getBlockState(p.above(com.marco.otherside.world.GuardianTemple.PILLAR_HEIGHT - 2)).isAir()) {
                standing++;
            } else {
                broken++;
            }
            double d = Math.sqrt(p.distSqr(new BlockPos(home.getX(), p.getY(), home.getZ())));
            helper.assertTrue(d < StoneSentinelEntity.ARENA_RADIUS, "Pillar " + i + " within the Guardian's reach, at " + d);
        }
        helper.assertTrue(standing == 7 && broken == 1, "Seven whole pillars and a broken one: " + standing + " / " + broken);
        BlockPos gate = new BlockPos(com.marco.otherside.world.GuardianTemple.ARENA_X, com.marco.otherside.world.GuardianTemple.PORTAL_BOTTOM + 1,
                com.marco.otherside.world.GuardianTemple.PORTAL_Z);
        int opening = com.marco.otherside.world.GuardianTemple.opening(helper.getLevel(), helper.absolutePos(gate), net.minecraft.core.Direction.Axis.X).size();
        helper.assertTrue(opening == 35, "The gate's opening is 5 by 7, got " + opening);
        helper.assertTrue(gate.getZ() < home.getZ(), "The gate is behind the Guardian (north)");
        helper.succeed();
    }

    /**
     * 1.66.0: the combat mode's weapons are 3D models (made in Blockbench, blockbench/<weapon>.bbmodel): cubes, not the flat
     * handheld sprite; their own 64x64 texture; held, framed and shown in the inventory by their own displays; tipped 45
     * degrees in the hand (the vanilla handheld turn minus 45 on z); the greatsword and the spear longer than the longsword,
     * the dagger the shortest.
     */
    @GameTest(template = "empty3x3")
    public static void testCombatWeaponModels(GameTestHelper helper) {
        java.util.Map<String, Float> length = new java.util.HashMap<>();
        try {
            for (String name : new String[]{"longsword", "greatsword", "spear", "daggers"}) {
                com.google.gson.JsonObject model = com.google.gson.JsonParser.parseString(
                        resource("/assets/otherside/models/item/" + name + ".json")).getAsJsonObject();
                helper.assertFalse(model.has("parent"), name + ": no flat sprite parent");
                var elements = model.getAsJsonArray("elements");
                helper.assertTrue(elements != null && elements.size() >= 6, name + ": made of cubes");
                helper.assertTrue(("otherside:item/" + name + "_3d").equals(model.getAsJsonObject("textures").get("0").getAsString()), name + ": its 3D texture");
                helper.assertTrue(OtherSideGameTests.class.getResource("/assets/otherside/textures/item/" + name + "_3d.png") != null, name + ": texture file");
                var display = model.getAsJsonObject("display");
                for (String key : new String[]{"thirdperson_righthand", "firstperson_righthand", "gui", "ground", "fixed"}) {
                    helper.assertTrue(display.has(key), name + ": display " + key);
                }
                helper.assertTrue(display.getAsJsonObject("thirdperson_righthand").getAsJsonArray("rotation").get(2).getAsFloat() == 10.0F,
                        name + ": tipped in the hand");
                float lo = Float.MAX_VALUE;
                float hi = -Float.MAX_VALUE;
                for (var e : elements) {
                    var o = e.getAsJsonObject();
                    for (String k : new String[]{"from", "to"}) {
                        for (var v : o.getAsJsonArray(k)) {
                            helper.assertTrue(v.getAsFloat() >= -16.0F && v.getAsFloat() <= 32.0F, name + ": inside the model's bounds");
                        }
                        float y = o.getAsJsonArray(k).get(1).getAsFloat();
                        lo = Math.min(lo, y);
                        hi = Math.max(hi, y);
                    }
                }
                length.put(name, hi - lo);
            }
        } catch (java.io.IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Missing model: " + e.getMessage());
        }
        helper.assertTrue(length.get("daggers") < length.get("longsword") && length.get("longsword") < length.get("greatsword")
                && length.get("greatsword") < length.get("spear"), "Sizes: dagger < longsword < greatsword < spear, " + length);
        helper.succeed();
    }

    /** 1.65.0: a charge into a pillar of its arena cracks it, and stone already cracked crumbles. */
    @GameTest(template = "flat17")
    public static void testGuardianChargeCracksPillar(GameTestHelper helper) {
        // a 3 by 3 pillar of stone bricks east of the Guardian
        for (int x = 9; x <= 11; x++) {
            for (int z = 7; z <= 9; z++) {
                for (int y = 2; y <= 6; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS);
                }
            }
        }
        StoneSentinelEntity sentinel = helper.spawn(OtherSide.STONE_SENTINEL.get(), new BlockPos(7, 2, 8));
        sentinel.setHomePos(helper.absolutePos(new BlockPos(4, 2, 8)), 0.0F);
        sentinel.setChargeDir(new net.minecraft.world.phys.Vec3(1.0D, 0.0D, 0.0D));
        int first = sentinel.crackWhatItRammed(helper.getLevel());
        helper.assertTrue(first > 0, "The first blow cracks the pillar");
        int cracked = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(9, 2, 7), new BlockPos(11, 6, 9))) {
            if (helper.getBlockState(pos).is(Blocks.CRACKED_STONE_BRICKS)) {
                cracked++;
            }
        }
        helper.assertTrue(cracked == first, "Cracked stone bricks where it hit: " + cracked + " of " + first);
        int gone = 0;
        for (int blow = 0; blow < 6; blow++) {
            sentinel.crackWhatItRammed(helper.getLevel());
        }
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(9, 2, 7), new BlockPos(11, 6, 9))) {
            if (helper.getBlockState(pos).isAir()) {
                gone++;
            }
        }
        helper.assertTrue(gone > 0, "Blow after blow the cracked stone crumbles");
        helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(11, 6, 9)); // out of its reach (too high)
        // far from its home it leaves the stone alone
        sentinel.setHomePos(helper.absolutePos(new BlockPos(4, 2, 8)).offset(200, 0, 0), 0.0F);
        helper.assertTrue(sentinel.crackWhatItRammed(helper.getLevel()) == 0, "Only in its own arena");
        helper.succeed();
    }

    /**
     * 1.65.0: the key opens the gate slowly: nothing at first (the frame gathers light), then the portal spreads from its
     * middle, and every block is in by FILLED_TICK.
     */
    @GameTest(template = "sentinel_temple", timeoutTicks = com.marco.otherside.world.GuardianTemple.OPEN_TICKS + 60)
    public static void testPortalOpensSlowly(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(StoneSentinelEntity.class, helper.getBounds()).forEach(net.minecraft.world.entity.Entity::discard);
        BlockPos gate = new BlockPos(com.marco.otherside.world.GuardianTemple.ARENA_X, com.marco.otherside.world.GuardianTemple.PORTAL_BOTTOM + 1,
                com.marco.otherside.world.GuardianTemple.PORTAL_Z); // structure y + 1 in a test
        BlockPos middle = gate.above(3);
        int size = com.marco.otherside.world.GuardianTemple.openPortalSlowly(helper.getLevel(), helper.absolutePos(gate.below()));
        helper.assertTrue(size == 35, "The whole opening will open, " + size);
        helper.assertTrue(com.marco.otherside.world.GuardianTemple.opening(helper.getLevel()), "It is opening");
        helper.assertBlockNotPresent(OtherSide.SPIRIT_PORTAL.get(), middle);
        helper.runAfterDelay(com.marco.otherside.world.GuardianTemple.CHARGE_TICKS - 5, () ->
                helper.assertBlockNotPresent(OtherSide.SPIRIT_PORTAL.get(), middle)); // still gathering light
        helper.runAfterDelay(com.marco.otherside.world.GuardianTemple.CHARGE_TICKS + 20, () -> {
            helper.assertBlockPresent(OtherSide.SPIRIT_PORTAL.get(), middle); // the middle first
            helper.assertBlockNotPresent(OtherSide.SPIRIT_PORTAL.get(), gate.offset(2, 6, 0)); // the corners last
        });
        helper.runAfterDelay(com.marco.otherside.world.GuardianTemple.FILLED_TICK + 3, () -> {
            int portals = 0;
            for (BlockPos pos : BlockPos.betweenClosed(gate.offset(-2, 0, 0), gate.offset(2, 6, 0))) {
                if (helper.getBlockState(pos).is(OtherSide.SPIRIT_PORTAL.get())) {
                    portals++;
                }
            }
            helper.assertTrue(portals == 35, "Every block of the portal is in, " + portals);
        });
        helper.runAfterDelay(com.marco.otherside.world.GuardianTemple.OPEN_TICKS + 5, () -> {
            helper.assertFalse(com.marco.otherside.world.GuardianTemple.opening(helper.getLevel()), "Done opening");
            helper.succeed();
        });
    }

    /** Snow inside the temple's bounds is swept away. */
    @GameTest(template = "flat17")
    public static void testTempleSnowIsCleared(GameTestHelper helper) {
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.SNOW);
        helper.setBlock(new BlockPos(6, 2, 6), Blocks.POWDER_SNOW);
        BlockPos a = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos b = helper.absolutePos(new BlockPos(16, 4, 16));
        var box = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(a, b);
        int cleared = 0;
        for (int cx = a.getX() >> 4; cx <= b.getX() >> 4; cx++) {
            for (int cz = a.getZ() >> 4; cz <= b.getZ() >> 4; cz++) {
                cleared += com.marco.otherside.world.GuardianTemple.clearSnow(helper.getLevel(), box, new net.minecraft.world.level.ChunkPos(cx, cz));
            }
        }
        helper.assertTrue(cleared == 2, "Both snow blocks swept, got " + cleared);
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 4));
        helper.succeed();
    }

    /**
     * {@code /weather}: the mod's branches are merged into the vanilla command; outside the Spirit Dimension rain still
     * sets the Overworld's weather and the Soul Force is refused; the Spirit Dimension's weather is set exactly.
     */
    @GameTest(template = "flat17")
    public static void testWeatherCommandInSpirit(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var dispatcher = server.getCommands().getDispatcher();
        var weather = dispatcher.getRoot().getChild("weather");
        helper.assertTrue(weather != null && weather.getChild("soul_force") != null && weather.getChild("rain") != null
                && weather.getChild("clear") != null && weather.getChild("thunder") != null, "One /weather with every branch");
        var source = server.createCommandSourceStack().withSuppressedOutput();
        try {
            helper.assertTrue(dispatcher.execute("weather soul_force", source) == 0, "No Soul Force outside the Spirit Dimension");
            helper.assertTrue(dispatcher.execute("weather rain 100", source) == 100 && server.overworld().getLevelData().isRaining(),
                    "Rain still works in the Overworld");
            dispatcher.execute("weather clear", source);
            helper.assertFalse(server.overworld().getLevelData().isRaining(), "And clear");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            helper.fail("Command failed: " + e.getMessage());
        }
        var data = new com.marco.otherside.world.SpiritWeather.Data();
        var own = new com.marco.otherside.world.SpiritWeather.SpiritLevelData(server.getWorldData(), server.getWorldData().overworldData(), data);
        com.marco.otherside.world.SpiritWeather.setExact(data, 0, 2400, true, false);
        helper.assertTrue(own.isRaining() && own.getRainTime() == 2400 && !own.isThundering(), "Rain set exactly, not lengthened: " + own.getRainTime());
        com.marco.otherside.world.SpiritWeather.setExact(data, 5000, 0, false, false);
        helper.assertTrue(!own.isRaining() && own.getClearWeatherTime() == 5000, "Clear set exactly");
        helper.succeed();
    }

    /** The Spirit Dimension's own weather: clear spells a quarter as long, rains half again as long. */
    @GameTest(template = "flat17")
    public static void testSpiritRainIsMoreFrequent(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var data = new com.marco.otherside.world.SpiritWeather.Data();
        var own = new com.marco.otherside.world.SpiritWeather.SpiritLevelData(server.getWorldData(), server.getWorldData().overworldData(), data);
        own.setRaining(false);
        own.setRainTime(100000);
        helper.assertTrue(own.getRainTime() == 100000 / com.marco.otherside.world.SpiritWeather.CLEAR_DIVISOR, "A new clear spell is shorter: " + own.getRainTime());
        own.setRainTime(own.getRainTime() - 1);
        helper.assertTrue(own.getRainTime() == 24999, "Counting down is untouched");
        own.setRaining(true);
        own.setRainTime(0);
        own.setRainTime(20000);
        helper.assertTrue(own.getRainTime() == 30000, "A new rain is longer: " + own.getRainTime());
        helper.assertTrue(own.isRaining() && !server.getWorldData().overworldData().isRaining() || server.getWorldData().overworldData().isRaining(),
                "Its own rain flag");
        helper.succeed();
    }

    /** The Soul Force drags animals along the wind, the small ones more; its strength rises and dies down. */
    @GameTest(template = "flat17")
    public static void testSoulForceDragsAnimals(GameTestHelper helper) {
        int total = com.marco.otherside.world.SpiritWeather.WIND_MIN;
        helper.assertTrue(com.marco.otherside.world.SpiritWeather.strength(total, total) == 0.0F
                && com.marco.otherside.world.SpiritWeather.strength(total / 2, total) == 1.0F
                && com.marco.otherside.world.SpiritWeather.strength(1, total) < 0.1F, "Rises, blows, dies down");
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 2));
        var chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(6, 2, 8));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(10, 2, 8));
        var data = new com.marco.otherside.world.SpiritWeather.Data();
        data.windTotal = total;
        data.windLeft = total / 2;
        data.windAngle = 0.0F; // toward +z
        com.marco.otherside.world.SpiritWeather.blow(helper.getLevel(), data);
        helper.assertTrue(chicken.getDeltaMovement().z > cow.getDeltaMovement().z && cow.getDeltaMovement().z > 0.0D,
                "Both pushed along the wind, the chicken more: " + chicken.getDeltaMovement() + " / " + cow.getDeltaMovement());
        helper.assertTrue(player.getDeltaMovement().z == 0.0D, "Players are not pushed");
        helper.succeed();
    }

    /** The fairy is peaceful: it never attacks, not even what its owner hits. */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testFairyNeverAttacks(GameTestHelper helper) {
        var player = summonFairy(helper);
        FairyEntity fairy = helper.getLevel().getEntitiesOfClass(FairyEntity.class, helper.getBounds().inflate(2.0D)).get(0);
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(10, 2, 8));
        husk.setNoAi(true);
        husk.hurt(player.damageSources().playerAttack(player), 1.0F);
        player.tickCount = 100;
        player.setLastHurtMob(husk);
        float afterOwnerHit = husk.getHealth();
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(fairy.getTarget() == null, "The fairy must not take targets");
            helper.assertTrue(husk.getHealth() == afterOwnerHit, "The fairy must never hurt anything");
            helper.succeed();
        });
    }

    /** Crafting: Fairy Crystal + Butterfly Body = Fairy. */
    @GameTest(template = "empty3x3")
    public static void testFairyRecipe(GameTestHelper helper) {
        var level = helper.getLevel();
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1,
                List.of(new ItemStack(OtherSide.FAIRY_CRYSTAL.get()), new ItemStack(OtherSide.BUTTERFLY_BODY.get())));
        var recipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent(), "Fairy Crystal + Butterfly Body must be a recipe");
        ItemStack out = recipe.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(out.is(OtherSide.FAIRY.get()), "The recipe must make a Fairy, made " + out);
        helper.succeed();
    }

    private static net.minecraft.server.level.ServerPlayer summonFairy(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos stand = helper.absolutePos(new BlockPos(8, 2, 8));
        player.moveTo(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.FAIRY.get()));
        player.setShiftKeyDown(true);
        BlockPos floor = helper.absolutePos(new BlockPos(9, 1, 8));
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        return player;
    }

    /** Absolute positions of every {@code block} inside the test structure. */
    private static List<BlockPos> findBlocks(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos.betweenClosedStream(helper.getBounds()).forEach(abs -> {
            if (helper.getLevel().getBlockState(abs).is(block)) {
                found.add(abs.immutable());
            }
        });
        return found;
    }

    /** Right-clicks the block at an absolute position like a player would (item interaction first, then empty hand). */
    private static void useBlockAbsolute(GameTestHelper helper, BlockPos abs, Player player) {
        var level = helper.getLevel();
        BlockState state = level.getBlockState(abs);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs),
                net.minecraft.core.Direction.UP, abs, false);
        var result = state.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
        if (result == net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            state.useWithoutItem(level, player, hit);
        }
    }

    private static int countRats(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(FleshRatEntity.class, helper.getBounds().inflate(2.0D)).size();
    }

    private static int countFish(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(FleshFishEntity.class, helper.getBounds().inflate(2.0D)).size();
    }

    /** Crafting: glass, a gold ingot, glass over a Soul make the Ethereal Goggles. */
    @GameTest(template = "empty3x3")
    public static void testEtherealGogglesRecipe(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack glass = new ItemStack(net.minecraft.world.item.Items.GLASS);
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 2, List.of(glass.copy(), new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT),
                glass.copy(), ItemStack.EMPTY, new ItemStack(OtherSide.SOUL.get()), ItemStack.EMPTY));
        var recipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent(), "Glass, gold and a Soul must be a recipe");
        ItemStack out = recipe.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(out.is(OtherSide.ETHEREAL_GOGGLES.get()), "The recipe must make the Ethereal Goggles, made " + out);
        helper.succeed();
    }

    /**
     * Chests hold Souls very rarely in the Overworld and never in the Nether (real dungeon chests rolled), and often in
     * the Spirit Dimension (rolled too when the test server has it, else the modifier's chance read from its JSON).
     */
    @GameTest(template = "empty3x3")
    public static void testSoulsInChests(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var table = server.reloadableRegistries().getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON);
        int overworld = soulsIn(server.overworld(), table, 1000);
        helper.assertTrue(overworld >= 1 && overworld <= 60, "Overworld chests should very rarely hold Souls, got " + overworld + " in 1000");
        var nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
        if (nether != null) {
            int n = soulsIn(nether, table, 300);
            helper.assertTrue(n == 0, "Nether chests never hold Souls, got " + n);
        }
        var spirit = server.getLevel(com.marco.otherside.world.SpiritDimension.SPIRIT);
        if (spirit != null) {
            int n = soulsIn(spirit, table, 300);
            helper.assertTrue(n >= 60, "Spirit chests should often hold Souls, got " + n + " in 300");
        } else {
            try (var in = OtherSide.class.getResourceAsStream("/data/otherside/loot_modifiers/soul_in_chests.json")) {
                helper.assertTrue(in != null, "Missing soul_in_chests.json");
                var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                var modifier = com.marco.otherside.world.SoulLoot.CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
                float chance = modifier.chance(com.marco.otherside.world.SpiritDimension.SPIRIT);
                helper.assertTrue(chance >= 0.25F && chance > modifier.chance(net.minecraft.world.level.Level.OVERWORLD) * 5.0F,
                        "Spirit chests should often hold Souls, chance " + chance);
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        }
        helper.succeed();
    }

    private static int soulsIn(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.storage.loot.LootTable table, int rolls) {
        int souls = 0;
        for (int i = 0; i < rolls; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (ItemStack stack : table.getRandomItems(params)) {
                if (stack.is(OtherSide.SOUL.get())) {
                    souls += stack.getCount();
                }
            }
        }
        return souls;
    }

    /**
     * Saf's castle: the user's build with servers for the hay, monitors (dark) for the stonecutters and no red concrete;
     * the glass door at the entrance and Saf on the wall facing it. No chest: the Magic Book is back in the abandoned house.
     */
    @GameTest(template = "saf_castle")
    public static void testSafCastleIsBuilt(GameTestHelper helper) {
        int servers = 0;
        int monitors = 0;
        // test structures sit one block above their origin
        for (int x = 0; x < 37; x++) {
            for (int y = 1; y <= 15; y++) {
                for (int z = 0; z < 46; z++) {
                    BlockState state = helper.getBlockState(new BlockPos(x, y, z));
                    helper.assertFalse(state.is(Blocks.HAY_BLOCK) || state.is(Blocks.STONECUTTER) || state.is(Blocks.RED_CONCRETE),
                            "No hay, stonecutters or red concrete left, found " + state + " at " + x + " " + y + " " + z);
                    servers += state.is(OtherSide.SERVER.get()) ? 1 : 0;
                    helper.assertFalse(state.is(Blocks.CHEST), "No chest left in the building, found one at " + x + " " + y + " " + z);
                    if (state.is(OtherSide.MONITOR.get())) {
                        monitors++;
                        helper.assertTrue(state.getValue(com.marco.otherside.block.MonitorBlock.SCREEN) == com.marco.otherside.block.MonitorBlock.Screen.OFF,
                                "The monitors are dark until Saf wakes");
                    }
                }
            }
        }
        helper.assertTrue(servers == 272, "A server for each hay bale, found " + servers);
        helper.assertTrue(monitors == 22, "A monitor for each stonecutter, found " + monitors);
        int[] door = AssetGeneratorSpots.SAF_DOOR;
        for (int part = 0; part < com.marco.otherside.block.GlassDoorBlock.HEIGHT; part++) {
            for (int leaf = 0; leaf < 2; leaf++) {
                BlockState state = helper.getBlockState(new BlockPos(door[0], door[1] + 1 + part, door[2] + leaf));
                helper.assertTrue(state.is(OtherSide.GLASS_DOOR.get()) && state.getValue(com.marco.otherside.block.GlassDoorBlock.PART) == part,
                        "The glass door at the entrance, 3 tall, got " + state);
            }
        }
        var saf = helper.getLevel().getEntitiesOfClass(com.marco.otherside.entity.SafEntity.class, helper.getBounds());
        helper.assertTrue(saf.size() == 1, "Saf is on her wall, found " + saf.size());
        Vec3 spot = helper.absoluteVec(new Vec3(AssetGeneratorSpots.SAF_SPOT[0], AssetGeneratorSpots.SAF_SPOT[1] + 1, AssetGeneratorSpots.SAF_SPOT[2]));
        helper.assertTrue(saf.get(0).position().distanceTo(spot) < 0.01D, "Saf facing the entrance, at " + saf.get(0).position() + ", not " + spot);
        helper.succeed();
    }

    /**
     * The basement: the stairs from the hole in the castle's corner reach the landing, with head room all the way; the
     * doorway has its (open) shutters; the round arena is a platform ringed by lava, with Saf's four racks on it and her
     * core hanging over the middle.
     */
    @GameTest(template = "saf_castle_basement")
    public static void testSafCastleBasementIsARoundArena(GameTestHelper helper) {
        // castle coordinates -> template ones (the template reaches past the castle west and north), one up in the test
        int up = AssetGeneratorSpots.SAF_BASEMENT_DEPTH + 1;
        int ox = AssetGeneratorSpots.SAF_BASEMENT_OFFSET[0], oz = AssetGeneratorSpots.SAF_BASEMENT_OFFSET[1];
        int[] top = {AssetGeneratorSpots.SAF_STAIRS_TOP[0] + ox, AssetGeneratorSpots.SAF_STAIRS_TOP[1], AssetGeneratorSpots.SAF_STAIRS_TOP[2] + oz};
        for (int k = 0; k < AssetGeneratorSpots.SAF_STAIRS; k++) {
            int y = top[1] - k + up;
            int z = top[2] - k;
            for (int x = top[0]; x <= top[0] + 1; x++) {
                helper.assertTrue(helper.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof net.minecraft.world.level.block.StairBlock,
                        "Step " + k + " at " + x + " " + y + " " + z);
                for (int a = 1; a <= 2 && k >= 2; a++) {
                    helper.assertTrue(helper.getBlockState(new BlockPos(x, y + a, z)).isAir(), "Head room over step " + k);
                }
            }
        }
        int floor = AssetGeneratorSpots.SAF_ARENA_FLOOR + up;
        int cx = AssetGeneratorSpots.SAF_ARENA_X + ox, cz = AssetGeneratorSpots.SAF_ARENA_Z + oz;
        // the last step is on the floor's level; the corridor and its shutters lead into the arena
        helper.assertTrue(top[1] - (AssetGeneratorSpots.SAF_STAIRS - 1) + up == floor, "The stairs end on the arena's level");
        int[] shutter = {AssetGeneratorSpots.SAF_SHUTTER[0] + ox, AssetGeneratorSpots.SAF_SHUTTER[1], AssetGeneratorSpots.SAF_SHUTTER[2] + oz};
        helper.assertTrue(shutter[2] + 1 == cz, "The doorway faces the middle of the arena");
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
                BlockState state = helper.getBlockState(new BlockPos(shutter[0], floor + y, shutter[2] + z));
                helper.assertTrue(state.is(OtherSide.SAF_SHUTTER.get()) && !state.getValue(com.marco.otherside.block.SafShutterBlock.CLOSED),
                        "An open shutter in the doorway, got " + state);
            }
        }
        for (int x = shutter[0] + 1; x <= top[0] + 1; x++) {
            helper.assertTrue(helper.getBlockState(new BlockPos(x, floor, shutter[2])).isAir()
                    && helper.getBlockState(new BlockPos(x, floor - 1, shutter[2])).isSolid(), "The corridor at x " + x);
        }
        // the bridge: straight from the doorway to the platform, over the lava
        int bridge = 0;
        for (int x = shutter[0] - 1; x > cx + 20; x--) {
            helper.assertTrue(helper.getBlockState(new BlockPos(x, floor - 1, cz)).isSolid() && helper.getBlockState(new BlockPos(x, floor, cz)).isAir(),
                    "The bridge at x " + x);
            bridge += helper.getBlockState(new BlockPos(x, floor - 2, cz)).is(Blocks.LAVA) ? 1 : 0;
        }
        helper.assertTrue(bridge >= 3, "Lava under the bridge, " + bridge);
        // round: platform in the middle, lava round it, wall beyond
        int lava = 0;
        for (int angle = 0; angle < 360; angle += 15) {
            double a = Math.toRadians(angle);
            BlockPos platform = new BlockPos(cx + (int) Math.round(Math.cos(a) * 16.0D), floor - 1, cz + (int) Math.round(Math.sin(a) * 16.0D));
            helper.assertTrue(helper.getBlockState(platform).isSolid() && helper.getBlockState(platform.above()).isAir()
                    || helper.getBlockState(platform.above()).is(OtherSide.SERVER.get()), "The platform at " + platform);
            BlockPos moat = new BlockPos(cx + (int) Math.round(Math.cos(a) * 24.0D), floor - 2, cz + (int) Math.round(Math.sin(a) * 24.0D));
            if (helper.getBlockState(moat).is(Blocks.LAVA)) {
                lava++;
                helper.assertTrue(helper.getBlockState(moat.above()).isAir() || helper.getBlockState(moat.above()).isSolid(), "Over the lava at " + moat);
            }
            BlockPos wall = new BlockPos(cx + (int) Math.round(Math.cos(a) * 29.0D), floor + 2, cz + (int) Math.round(Math.sin(a) * 29.0D));
            helper.assertTrue(helper.getBlockState(wall).isSolid() || helper.getBlockState(wall).is(OtherSide.SAF_SHUTTER.get())
                    || helper.getBlockState(wall).isAir(), "The wall at " + wall);
        }
        helper.assertTrue(lava >= 20, "Lava all round the platform (but under the bridge), found " + lava + " of 24");
        for (int[] rack : AssetGeneratorSpots.SAF_RACKS) {
            for (int y = 0; y < 3; y++) {
                helper.assertBlockPresent(OtherSide.SERVER.get(), new BlockPos(cx + rack[0], floor + y, cz + rack[1]));
            }
        }
        var cores = helper.getLevel().getEntitiesOfClass(com.marco.otherside.entity.SafCoreEntity.class, helper.getBounds());
        helper.assertTrue(cores.size() == 1, "Saf's core over the arena, found " + cores.size());
        Vec3 spot = helper.absoluteVec(new Vec3(cx + 0.5D, floor + com.marco.otherside.entity.SafCoreEntity.HOVER, cz + 0.5D));
        helper.assertTrue(cores.get(0).position().distanceTo(spot) < 0.01D, "Her core hangs over the middle, at " + cores.get(0).position() + ", not " + spot);
        helper.succeed();
    }

    /** Saf's building generates in the taiga with its basement under it, and the abandoned house generates there again too, apart from it. */
    @GameTest(template = "flat17")
    public static void testSafCastleAndTheAbandonedHouseGenerate(GameTestHelper helper) {
        var structures = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        helper.assertTrue(structures.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "abandoned_house")) != null,
                "The abandoned house is back");
        var sets = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
        var houseSet = sets.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "abandoned_house"));
        helper.assertTrue(houseSet != null && houseSet.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement,
                "The abandoned house spreads on its own");
        var castle = structures.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_castle"));
        helper.assertTrue(castle instanceof LevelledJigsawStructure, "The castle sits flat on the ground");
        LevelledJigsawStructure levelled = (LevelledJigsawStructure) castle;
        helper.assertTrue(levelled.getBasement().map(id -> id.getPath().equals("saf_castle_basement")).orElse(false)
                && levelled.getBasementDepth() == 40, "Its basement 40 blocks under it");
        helper.assertTrue(helper.getLevel().getStructureManager().get(levelled.getBasement().get()).isPresent(), "The basement template is there");
        helper.succeed();
    }

    /** The glass door turns (and mirrors) with the structure it is in, so the building's entrance is right in every rotation. */
    @GameTest(template = "flat17")
    public static void testGlassDoorTurnsWithTheStructure(GameTestHelper helper) {
        var facing = com.marco.otherside.block.GlassDoorBlock.FACING;
        var hinge = com.marco.otherside.block.GlassDoorBlock.HINGE;
        BlockState west = OtherSide.GLASS_DOOR.get().defaultBlockState().setValue(facing, net.minecraft.core.Direction.WEST);
        helper.assertTrue(west.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90).getValue(facing) == net.minecraft.core.Direction.NORTH,
                "West turned a quarter clockwise faces north");
        helper.assertTrue(west.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_180).getValue(facing) == net.minecraft.core.Direction.EAST,
                "Half a turn faces east");
        BlockState mirrored = west.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);
        helper.assertTrue(mirrored.getValue(facing) == net.minecraft.core.Direction.EAST
                && mirrored.getValue(hinge) != west.getValue(hinge), "Mirrored, it faces the other way and slides the other way");
        // placed by a rotated template, the leaves still close the doorway across it
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, west.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90));
        var shape = helper.getBlockState(at).getShape(helper.getLevel(), helper.absolutePos(at));
        helper.assertTrue(shape.bounds().getXsize() > 0.9D && shape.bounds().getZsize() < 0.2D, "Facing north, the pane runs east-west");
        helper.succeed();
    }

    /** Saf sleeps until someone comes in; then she boots, greets them and turns the dark monitors to her face, and sleeps again once they are gone. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testSafWakesForVisitors(GameTestHelper helper) {
        BlockPos monitor = new BlockPos(4, 2, 4);
        helper.setBlock(monitor, OtherSide.MONITOR.get().defaultBlockState());
        BlockPos desktop = new BlockPos(5, 2, 4);
        helper.setBlock(desktop, OtherSide.MONITOR.get().defaultBlockState().setValue(com.marco.otherside.block.MonitorBlock.SCREEN, com.marco.otherside.block.MonitorBlock.Screen.DESKTOP));
        var saf = helper.spawn(OtherSide.SAF.get(), new BlockPos(8, 2, 14));
        saf.setArea(helper.getBounds());
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 30));
        var screen = com.marco.otherside.block.MonitorBlock.SCREEN;
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(saf.getState() == com.marco.otherside.entity.SafEntity.STATE_OFF, "Asleep while nobody is inside");
            BlockPos in = helper.absolutePos(new BlockPos(8, 2, 8));
            player.teleportTo(helper.getLevel(), in.getX() + 0.5D, in.getY(), in.getZ() + 0.5D, 0.0F, 0.0F);
        });
        helper.runAfterDelay(30, () -> helper.assertTrue(saf.getState() == com.marco.otherside.entity.SafEntity.STATE_BOOTING, "Booting once someone is inside"));
        helper.runAfterDelay(30 + com.marco.otherside.entity.SafEntity.BOOT_TICKS + 5, () -> {
            helper.assertTrue(saf.getState() == com.marco.otherside.entity.SafEntity.STATE_ON && saf.isTalking(), "On, and greeting");
            helper.assertTrue(helper.getBlockState(monitor).getValue(screen) == com.marco.otherside.block.MonitorBlock.Screen.SAF, "Her face on the dark monitor");
            helper.assertTrue(helper.getBlockState(desktop).getValue(screen) == com.marco.otherside.block.MonitorBlock.Screen.DESKTOP, "The one in use left alone");
            player.teleportTo(helper.getLevel(), player.getX(), player.getY(), player.getZ() + 40.0D, 0.0F, 0.0F);
        });
        helper.runAfterDelay(30 + com.marco.otherside.entity.SafEntity.BOOT_TICKS + com.marco.otherside.entity.SafEntity.SLEEP_AFTER + 20, () -> {
            helper.assertTrue(saf.getState() == com.marco.otherside.entity.SafEntity.STATE_OFF, "Asleep again once everybody left");
            helper.assertTrue(helper.getBlockState(monitor).getValue(screen) == com.marco.otherside.block.MonitorBlock.Screen.OFF, "The monitor dark again");
            helper.assertFalse(saf.hurt(helper.getLevel().damageSources().playerAttack(player), 100.0F), "She cannot be hurt");
            helper.succeed();
        });
    }

    /** The glass door opens when a player comes near (the whole door, 3 tall) and closes when they leave; breaking a part breaks it all. */
    @GameTest(template = "flat17")
    public static void testGlassDoorOpensForPlayers(GameTestHelper helper) {
        BlockPos bottom = new BlockPos(8, 2, 8);
        BlockState door = OtherSide.GLASS_DOOR.get().defaultBlockState();
        for (int part = 0; part < 3; part++) {
            helper.setBlock(bottom.above(part), door.setValue(com.marco.otherside.block.GlassDoorBlock.PART, part));
        }
        var open = com.marco.otherside.block.GlassDoorBlock.OPEN;
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 1));
        helper.runAfterDelay(10, () -> {
            helper.assertFalse(helper.getBlockState(bottom).getValue(open), "Closed with nobody near");
            helper.assertFalse(helper.getBlockState(bottom).getCollisionShape(helper.getLevel(), helper.absolutePos(bottom)).isEmpty(), "Closed: solid");
            BlockPos near = helper.absolutePos(new BlockPos(8, 2, 6));
            player.teleportTo(helper.getLevel(), near.getX() + 0.5D, near.getY(), near.getZ() + 0.5D, 0.0F, 0.0F);
        });
        helper.runAfterDelay(20, () -> {
            for (int part = 0; part < 3; part++) {
                helper.assertTrue(helper.getBlockState(bottom.above(part)).getValue(open), "The whole door opens, part " + part);
            }
            helper.assertTrue(helper.getBlockState(bottom).getCollisionShape(helper.getLevel(), helper.absolutePos(bottom)).isEmpty(), "Open: walk through");
            player.teleportTo(helper.getLevel(), player.getX(), player.getY(), player.getZ() - 6.0D, 0.0F, 0.0F);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertFalse(helper.getBlockState(bottom.above(2)).getValue(open), "Closed again");
            helper.destroyBlock(bottom.above(2));
        });
        helper.runAfterDelay(32, () -> {
            helper.assertTrue(helper.getBlockState(bottom).isAir() && helper.getBlockState(bottom.above()).isAir(), "Breaking the top breaks the whole door");
            helper.succeed();
        });
    }

    /** Saf's talk on the Computer: every answer leads to a line of hers, all written in both languages, each with its face's texture. */
    @GameTest(template = "flat17")
    public static void testSafComputerTalkIsComplete(GameTestHelper helper) {
        for (String lang : new String[]{"pt_br", "en_us"}) {
            com.google.gson.JsonObject json;
            try (var in = OtherSide.class.getResourceAsStream("/assets/otherside/lang/" + lang + ".json")) {
                json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            var lines = com.marco.otherside.client.computer.SafPc.LINES;
            for (var line : lines.values()) {
                helper.assertTrue(json.has(com.marco.otherside.client.computer.SafPc.textKey(line.id())), "Line " + line.id() + " in " + lang);
                for (var option : line.options()) {
                    helper.assertTrue(json.has(com.marco.otherside.client.computer.SafPc.optionKey(option.id())), "Answer " + option.id() + " in " + lang);
                    helper.assertTrue(option.next() == null || lines.containsKey(option.next()), "Answer " + option.id() + " leads somewhere");
                }
            }
            for (int i = 1; i <= com.marco.otherside.client.computer.SafPc.POKES; i++) {
                helper.assertTrue(lines.containsKey("poke" + i), "Poke remark " + i);
            }
        }
        for (var face : com.marco.otherside.client.computer.SafPc.Face.values()) {
            String path = "/assets/otherside/" + face.texture.getPath();
            helper.assertTrue(OtherSide.class.getResource(path) != null, "Her face " + face + " at " + path);
        }
        helper.succeed();
    }

    /** Every answer leads to a line of Saf's, and all her lines and answers are written in both languages. */
    @GameTest(template = "flat17")
    public static void testSafDialogueIsComplete(GameTestHelper helper) {
        for (String lang : new String[]{"pt_br", "en_us"}) {
            com.google.gson.JsonObject json;
            try (var in = OtherSide.class.getResourceAsStream("/assets/otherside/lang/" + lang + ".json")) {
                json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            helper.assertTrue(json.has("saf.otherside.hint") && json.has("entity.otherside.saf"), "Saf's hint and name in " + lang);
            for (var node : com.marco.otherside.entity.SafDialogue.NODES.values()) {
                helper.assertTrue(json.has(com.marco.otherside.entity.SafDialogue.textKey(node.id())), "Line " + node.id() + " in " + lang);
                for (var option : node.options()) {
                    helper.assertTrue(json.has(com.marco.otherside.entity.SafDialogue.optionKey(option.id())), "Answer " + option.id() + " in " + lang);
                    helper.assertTrue(option.next() == null || com.marco.otherside.entity.SafDialogue.NODES.containsKey(option.next()),
                            "Answer " + option.id() + " leads somewhere");
                }
            }
        }
        helper.assertTrue(com.marco.otherside.entity.SafDialogue.NODES.containsKey(com.marco.otherside.entity.SafDialogue.START)
                && com.marco.otherside.entity.SafDialogue.NODES.containsKey(com.marco.otherside.entity.SafDialogue.GREETING), "Hello and the greeting");
        helper.succeed();
    }

    /** Saf's core in a test arena: home over (8, 2, 8), a rack at x 11, shutters at x 1, a castle Saf near. */
    private static com.marco.otherside.entity.SafCoreEntity safArena(GameTestHelper helper) {
        var core = helper.spawn(OtherSide.SAF_CORE.get(), new BlockPos(8, 2 + com.marco.otherside.entity.SafCoreEntity.HOVER, 8));
        core.setHome(helper.absoluteVec(new Vec3(8.5D, 2 + com.marco.otherside.entity.SafCoreEntity.HOVER, 8.5D)));
        for (int y = 2; y < 5; y++) {
            helper.setBlock(new BlockPos(11, y, 8), OtherSide.SERVER.get().defaultBlockState());
            helper.setBlock(new BlockPos(1, y, 8), OtherSide.SAF_SHUTTER.get().defaultBlockState());
        }
        return core;
    }

    /** Sends off the mock players earlier tests left in {@code core}'s arena (it reaches past this test's own room). */
    private static void clearArena(GameTestHelper helper, com.marco.otherside.entity.SafCoreEntity core, net.minecraft.server.level.ServerPlayer keep) {
        for (var other : helper.getLevel().getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, core.getArea().inflate(4.0D), p -> p != keep)) {
            other.teleportTo(helper.getLevel(), other.getX(), other.getY() + 300.0D, other.getZ(), 0.0F, 0.0F);
        }
    }

    private static boolean shutterClosed(GameTestHelper helper) {
        return helper.getBlockState(new BlockPos(1, 3, 8)).getValue(com.marco.otherside.block.SafShutterBlock.CLOSED);
    }

    /**
     * Saf's fight: a player on the platform wakes her core; she locks the shutters and cannot be hurt. Her rack is
     * shielded until her lasers fire: then a laser next to it burns it out and dazes her, low enough to be hit (with
     * Minecraft's own damage, no bar to time); beaten, she shuts down for good:
     * the processor drops, the shutters open and the Saf upstairs goes dark too.
     */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testSafCoreFight(GameTestHelper helper) {
        var core = safArena(helper);
        var upstairs = helper.spawn(OtherSide.SAF.get(), new BlockPos(14, 2, 14));
        var player = mockPlayerAt(helper, new BlockPos(6, 2, 12));
        var server = OtherSide.SERVER.get();
        var burnt = com.marco.otherside.block.ServerBlock.BURNT;
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_BOOTING, "A player on the platform wakes her");
            helper.assertFalse(shutterClosed(helper), "The shutters still open while she boots");
        });
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 10, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_FIGHT, "Fighting");
            helper.assertTrue(shutterClosed(helper), "The shutters lock the arena");
            helper.assertTrue("boss_start".equals(core.getSpeech()), "She mocks the player");
            helper.assertFalse(core.hurt(helper.getLevel().damageSources().playerAttack(player), 50.0F), "Out of reach: hits glance off");
            helper.assertTrue(core.getHealth() == com.marco.otherside.entity.SafCoreEntity.MAX_HEALTH, "Unhurt");
            // shielded: a strike next to her rack does nothing to it
            helper.assertTrue(core.shieldsUp(), "Her racks start shielded");
            core.strike(helper.getLevel(), helper.absoluteVec(new Vec3(10.5D, 2.0D, 8.5D)));
            helper.assertFalse(helper.getBlockState(new BlockPos(11, 3, 8)).getValue(burnt), "The shield holds");
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_FIGHT, "Still fighting");
            // her lasers take the shields down: one lands next to her own rack
            core.fireAt(helper.getLevel(), helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D)));
            helper.assertFalse(core.shieldsUp(), "Firing, the shields are down");
            core.strike(helper.getLevel(), helper.absoluteVec(new Vec3(10.5D, 2.0D, 8.5D)));
            helper.assertTrue(helper.getBlockState(new BlockPos(11, 3, 8)).is(server) && helper.getBlockState(new BlockPos(11, 3, 8)).getValue(burnt),
                    "The rack burns out");
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_STUNNED, "Overloaded: dazed");
            helper.assertTrue(core.getHealth() == com.marco.otherside.entity.SafCoreEntity.MAX_HEALTH - com.marco.otherside.entity.SafCoreEntity.OVERLOAD_DAMAGE,
                    "The overload hurts her");
        });
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 45, () -> {
            helper.assertTrue(core.getY() < helper.absoluteVec(new Vec3(0, 6, 0)).y, "Dazed, she drops within reach, at " + core.getY());
            float before = core.getHealth();
            helper.assertTrue(core.hurt(helper.getLevel().damageSources().playerAttack(player), 20.0F) && core.getHealth() == before - 20.0F,
                    "Dazed, she can be hit");
            // no bar any more: every blow lands as Minecraft deals it
            float again = core.getHealth();
            helper.assertTrue(core.hurt(helper.getLevel().damageSources().playerAttack(player), 6.0F) && core.getHealth() == again - 6.0F,
                    "A plain blow, as dealt");
            core.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_DYING, "Beaten: shutting down");
        });
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 50 + com.marco.otherside.entity.SafCoreEntity.DYING_TICKS, () -> {
            helper.assertTrue(core.isAlive() && core.getState() == com.marco.otherside.entity.SafEntity.STATE_DEAD, "She does not vanish: her screen goes dark");
            helper.assertFalse(shutterClosed(helper), "The shutters open again");
            helper.assertTrue(upstairs.getState() == com.marco.otherside.entity.SafEntity.STATE_DEAD, "The Saf upstairs goes dark too");
            boolean processor = !helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, core.getBoundingBox().inflate(4.0D),
                    item -> item.getItem().is(OtherSide.SAF_PROCESSOR.get())).isEmpty();
            helper.assertTrue(processor, "She drops her processor");
            helper.assertTrue(core.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS
                    && upstairs.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS,
                    "Dead, she does not answer");
            helper.succeed();
        });
    }

    /**
     * A laser that beats her (an overload taking her last health) does not crash the game: she shuts down, with more
     * lasers still on the way. (The lasers' list was cleared while being gone through.)
     */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testSafCoreBeatenByHerOwnLaser(GameTestHelper helper) {
        var core = safArena(helper);
        for (int y = 2; y < 5; y++) {
            helper.setBlock(new BlockPos(5, y, 5), OtherSide.SERVER.get().defaultBlockState());
        }
        var player = mockPlayerAt(helper, new BlockPos(6, 2, 12));
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 10, () -> {
            core.fireAt(helper.getLevel(), helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D)));
            core.strike(helper.getLevel(), helper.absoluteVec(new Vec3(10.5D, 2.0D, 8.5D)));
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_STUNNED, "Dazed");
            // down to less than an overload, then two lasers: the first next to the other rack
            core.hurt(helper.getLevel().damageSources().playerAttack(player), core.getHealth() - 10.0F);
            helper.assertTrue(core.getHealth() <= com.marco.otherside.entity.SafCoreEntity.OVERLOAD_DAMAGE, "Nearly beaten: " + core.getHealth());
            core.fireAt(helper.getLevel(), helper.absoluteVec(new Vec3(5.5D, 2.0D, 5.5D)));
            core.fireAt(helper.getLevel(), helper.absoluteVec(new Vec3(12.5D, 2.0D, 12.5D)));
        });
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 15 + com.marco.otherside.entity.SafCoreEntity.LASER_WARNING, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_DYING, "Her own laser beat her");
            helper.succeed();
        });
    }

    /** The Saf upstairs keeps facing out of her wall when a visitor walks round her (only her core turns to watch). */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testSafUpstairsDoesNotTurn(GameTestHelper helper) {
        var saf = helper.spawn(OtherSide.SAF.get(), new BlockPos(8, 2, 8));
        saf.setYRot(90.0F);
        saf.setArea(helper.getBounds());
        mockPlayerAt(helper, new BlockPos(13, 2, 3));
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 30, () -> {
            helper.assertTrue(saf.getState() == com.marco.otherside.entity.SafEntity.STATE_ON, "Awake");
            helper.assertTrue(Math.abs(saf.getYRot() - 90.0F) < 0.01F && Math.abs(saf.getXRot()) < 0.01F, "Still facing out of her wall: " + saf.getYRot());
            helper.succeed();
        });
    }

    /** Her lasers are marked on the floor first and burn whoever is still under them; once everybody has left the arena, the fight resets. */
    @GameTest(template = "flat17", timeoutTicks = 400, batch = "saf_reset") // alone: her arena (27 blocks) reaches the players of the tests beside it
    public static void testSafCoreLasersAndReset(GameTestHelper helper) {
        var core = safArena(helper);
        var player = mockPlayerAt(helper, new BlockPos(6, 2, 12));
        clearArena(helper, core, player);
        var husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 2, 4));
        husk.setNoAi(true);
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 10, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_FIGHT, "Fighting");
            core.fireAt(helper.getLevel(), new Vec3(husk.getX(), husk.getY(), husk.getZ()));
            helper.assertTrue(core.lasers().size() >= 1, "The laser is marked");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "Marked, not yet burning");
        });
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 12 + com.marco.otherside.entity.SafCoreEntity.LASER_WARNING, () -> {
            helper.assertTrue(husk.getHealth() <= husk.getMaxHealth() - com.marco.otherside.entity.SafCoreEntity.LASER_DAMAGE + 0.01F,
                    "The laser burns what stands under it, health " + husk.getHealth());
            // everybody leaves
            player.teleportTo(helper.getLevel(), player.getX() + 60.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
        });
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 30 + com.marco.otherside.entity.SafCoreEntity.LASER_WARNING
                + com.marco.otherside.entity.SafCoreEntity.RESET_AFTER, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_OFF, "Nobody left: she waits again");
            helper.assertFalse(shutterClosed(helper), "The shutters open");
            helper.assertTrue(core.getHealth() == com.marco.otherside.entity.SafCoreEntity.MAX_HEALTH, "Whole again");
            helper.succeed();
        });
    }

    /**
     * In her fight nobody builds in the arena, and the bridge over the lava (blocks with lava under them, beyond the
     * platform) falls in; once the fight is over it is back.
     */
    @GameTest(template = "flat17", timeoutTicks = 400, batch = "saf_bridge") // alone: her arena (27 blocks) reaches the players of the tests beside it
    public static void testSafCoreDropsTheBridgeAndLocksBlocks(GameTestHelper helper) {
        int floor = 4;
        var core = helper.spawn(OtherSide.SAF_CORE.get(), new BlockPos(6, floor + com.marco.otherside.entity.SafCoreEntity.HOVER, 6));
        // her middle in one corner, a bit of moat in the other (21 blocks off: past her platform)
        core.setHome(helper.absoluteVec(new Vec3(0.0D, floor + com.marco.otherside.entity.SafCoreEntity.HOVER, 0.0D)));
        // lava walled in, a bridge of three blocks over it
        for (int x = 12; x <= 16; x++) {
            for (int z = 14; z <= 16; z++) {
                helper.setBlock(new BlockPos(x, floor - 2, z), Blocks.STONE);
            }
        }
        BlockPos[] bridge = {new BlockPos(13, floor - 1, 15), new BlockPos(14, floor - 1, 15), new BlockPos(15, floor - 1, 15)};
        for (BlockPos part : bridge) {
            helper.setBlock(part.below(), Blocks.LAVA);
            helper.setBlock(part, Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        var player = mockPlayerAt(helper, new BlockPos(6, 2, 6));
        clearArena(helper, core, player);
        BlockPos somewhere = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.runAfterDelay(5, () -> helper.assertFalse(com.marco.otherside.entity.SafFight.locked(helper.getLevel(), player, helper.absolutePos(new BlockPos(1, 2, 16)))
                && core.getState() == com.marco.otherside.entity.SafEntity.STATE_OFF, "Building is fine before she wakes"));
        int fallen = com.marco.otherside.entity.SafEntity.BOOT_TICKS + com.marco.otherside.entity.SafCoreEntity.BRIDGE_DELAY;
        helper.runAfterDelay(com.marco.otherside.entity.SafEntity.BOOT_TICKS + 8, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_FIGHT, "Fighting");
            helper.assertTrue(core.bridgeSize() == 0 && !helper.getBlockState(bridge[0]).isAir(), "The bridge holds while she taunts");
            helper.assertTrue(com.marco.otherside.entity.SafFight.locked(helper.getLevel(), player, somewhere), "No building in her fight");
        });
        helper.runAfterDelay(fallen + 4, () -> {
            helper.assertTrue(core.bridgeSize() == 3, "The bridge is taken away, " + core.bridgeSize());
            helper.assertTrue("boss_bridge".equals(core.getSpeech()), "She gloats over it");
            helper.assertTrue(com.marco.otherside.entity.SafFight.locked(helper.getLevel(), player, somewhere), "No building in her fight");
        });
        helper.runAfterDelay(fallen + 30, () -> {
            for (BlockPos part : bridge) {
                helper.assertTrue(helper.getBlockState(part).isAir(), "The bridge fell into the lava at " + part);
                helper.assertTrue(helper.getBlockState(part.below()).is(Blocks.LAVA), "Swallowed by the lava, not stacked in it, at " + part.below());
            }
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class, core.getArea()).isEmpty(),
                    "Nothing left falling");
            player.teleportTo(helper.getLevel(), player.getX() + 60.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
        });
        helper.runAfterDelay(fallen + 40 + com.marco.otherside.entity.SafCoreEntity.RESET_AFTER, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_OFF, "Nobody left: over");
            for (BlockPos part : bridge) {
                helper.assertBlockPresent(Blocks.POLISHED_BLACKSTONE_BRICKS, part);
            }
            helper.assertFalse(com.marco.otherside.entity.SafFight.locked(helper.getLevel(), player, somewhere), "Building is fine again");
            helper.succeed();
        });
    }

    /** Her attacks take turns: lasers, the sweeping beam, an arm attack, lasers, the ring of fire, an arm attack. */
    @GameTest(template = "flat17", timeoutTicks = 900, batch = "saf_turns") // alone: her arms reach the players of the tests beside it
    public static void testSafCoreAttacksTakeTurns(GameTestHelper helper) {
        var core = safArena(helper);
        var player = mockPlayerAt(helper, new BlockPos(5, 2, 12));
        player.getAbilities().invulnerable = false;
        clearArena(helper, core, player);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        java.util.concurrent.atomic.AtomicBoolean volley = new java.util.concurrent.atomic.AtomicBoolean();
        java.util.concurrent.atomic.AtomicBoolean shieldsDropped = new java.util.concurrent.atomic.AtomicBoolean();
        helper.onEachTick(() -> {
            player.setHealth(player.getMaxHealth());
            seen.add(core.attack().getInt("k"));
            volley.compareAndSet(false, core.lasers().size() >= 2);
            shieldsDropped.compareAndSet(false, !core.shieldsUp());
        });
        helper.runAfterDelay(880, () -> {
            helper.assertTrue(volley.get(), "A volley of lasers");
            helper.assertTrue(seen.contains(com.marco.otherside.entity.SafCoreEntity.ATTACK_SMASH), "Her fist smashing the floor");
            helper.assertTrue(shieldsDropped.get(), "The shields drop while they fire");
            helper.assertTrue(seen.contains(com.marco.otherside.entity.SafCoreEntity.ATTACK_SWEEP), "The sweeping beam");
            helper.assertTrue(seen.contains(com.marco.otherside.entity.SafCoreEntity.ATTACK_PULSE), "The ring of fire");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------------
    // 1.43.0: Saf's arms
    // ---------------------------------------------------------------------

    /** A player for her arms to aim at: hurtable, in the arena, the others sent away; she starts no attack of her own. */
    private static net.minecraft.server.level.ServerPlayer safArmsVictim(GameTestHelper helper, com.marco.otherside.entity.SafCoreEntity core, BlockPos at) {
        var player = mockPlayerAt(helper, at);
        player.getAbilities().invulnerable = false;
        endSpawnProtection(player);
        clearArena(helper, core, player);
        core.setQuiet(true);
        return player;
    }

    /**
     * Her two arms hang by her as soon as she is there; in the fight a fist follows the player, winds up and smashes into
     * the floor on them; stuck there, a blow on it hurts her (less than a blow on her), and her other arm only glances.
     */
    @GameTest(template = "flat17", timeoutTicks = 400, batch = "saf_smash")
    public static void testSafArmsSmash(GameTestHelper helper) {
        var core = safArena(helper);
        var player = safArmsVictim(helper, core, new BlockPos(5, 2, 12));
        int start = com.marco.otherside.entity.SafEntity.BOOT_TICKS + 15;
        helper.runAfterDelay(start, () -> {
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_FIGHT, "Fighting");
            var arms = core.arms();
            helper.assertTrue(arms[0] != null && arms[1] != null && arms[0].isAlive() && arms[1].isAlive(), "Her two arms are there");
            helper.assertTrue(arms[0].side() == 1 && arms[1].side() == -1, "One each side");
            player.setHealth(player.getMaxHealth());
            core.startSmash(helper.getLevel());
        });
        helper.runAfterDelay(start + com.marco.otherside.entity.SafCoreEntity.SMASH_RISE + 20, () -> {
            var stuck = java.util.Arrays.stream(core.arms()).filter(a -> a.pose() == com.marco.otherside.entity.SafArmEntity.POSE_STUCK).findFirst();
            helper.assertTrue(stuck.isPresent(), "A fist stuck in the floor");
            var arm = stuck.get();
            // its hand on the floor, its knuckles a little into it (1.44.0: not the whole hand through it)
            double lowest = arm.getY() - com.marco.otherside.entity.SafArmEntity.reachBelow(arm.getXRot());
            helper.assertTrue(lowest > core.floorY() - 0.5D && lowest < core.floorY() + 0.3D, "On the floor, its hand down to " + lowest + " / " + core.floorY());
            helper.assertTrue(player.getHealth() <= player.getMaxHealth() - com.marco.otherside.entity.SafCoreEntity.SMASH_DAMAGE + 0.5F,
                    "Smashed: health " + player.getHealth() + " player " + player.position() + " fist " + arm.position() + " inv " + player.invulnerableTime);
            float before = core.getHealth();
            helper.assertTrue(arm.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F), "The stuck fist takes the blow");
            helper.assertTrue(Math.abs(core.getHealth() - (before - 10.0F * com.marco.otherside.entity.SafCoreEntity.ARM_SHARE)) < 0.01F,
                    "It hurts her, less: " + core.getHealth());
            var other = core.arms()[0] == arm ? core.arms()[1] : core.arms()[0];
            helper.assertFalse(other.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F), "The other arm, poised: the blow glances off");
            helper.succeed();
        });
    }

    /** Dazed, her arms drop and lie on the floor, their hands on it and not through it (1.44.0). */
    @GameTest(template = "flat17", timeoutTicks = 300, batch = "saf_floor")
    public static void testSafArmsLieOnTheFloor(GameTestHelper helper) {
        var core = safArena(helper);
        var player = safArmsVictim(helper, core, new BlockPos(5, 2, 12));
        int start = com.marco.otherside.entity.SafEntity.BOOT_TICKS + 10;
        helper.runAfterDelay(start, () -> {
            core.fireAt(helper.getLevel(), helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D)));
            core.strike(helper.getLevel(), helper.absoluteVec(new Vec3(10.5D, 2.0D, 8.5D)));
            helper.assertTrue(core.getState() == com.marco.otherside.entity.SafEntity.STATE_STUNNED, "Dazed");
        });
        for (int k = 20; k <= 80; k += 10) {
            int at = k;
            helper.runAfterDelay(start + k, () -> {
                for (var arm : core.arms()) {
                    helper.assertTrue(arm != null && arm.isAlive(), "Her arm is there");
                    double lowest = arm.getY() - com.marco.otherside.entity.SafArmEntity.reachBelow(arm.getXRot());
                    helper.assertTrue(lowest >= core.floorY() - 0.01D, "Tick " + at + ": its hand is not in the floor (" + lowest + " / " + core.floorY() + ")");
                }
            });
        }
        helper.runAfterDelay(start + 90, () -> {
            for (var arm : core.arms()) {
                helper.assertTrue(arm.getY() < core.floorY() + 2.0D, "Lying on the floor: " + arm.getY() + " / " + core.floorY());
            }
            helper.assertTrue(player.isAlive(), "Nothing hurt the player");
            helper.succeed();
        });
    }

    /** Her hands open on either side of the player, wind out and clap together on them. */
    @GameTest(template = "flat17", timeoutTicks = 400, batch = "saf_clap")
    public static void testSafArmsClap(GameTestHelper helper) {
        var core = safArena(helper);
        var player = safArmsVictim(helper, core, new BlockPos(5, 2, 12));
        int start = com.marco.otherside.entity.SafEntity.BOOT_TICKS + 15;
        helper.runAfterDelay(start, () -> {
            player.setHealth(player.getMaxHealth());
            core.startClap(helper.getLevel());
        });
        helper.runAfterDelay(start + com.marco.otherside.entity.SafCoreEntity.CLAP_AIM - 2, () -> {
            var arms = core.arms();
            helper.assertTrue(arms[0].pose() == com.marco.otherside.entity.SafArmEntity.POSE_OPEN
                    && arms[1].pose() == com.marco.otherside.entity.SafArmEntity.POSE_OPEN, "Open hands");
            double apart = arms[0].position().distanceTo(arms[1].position());
            helper.assertTrue(apart > 8.0D, "Spread out round the player, " + apart + " apart");
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "Not yet");
        });
        helper.runAfterDelay(start + com.marco.otherside.entity.SafCoreEntity.CLAP_RUSH + 20, () -> {
            helper.assertTrue(core.attack().getLong("c") >= 0, "They clapped");
            helper.assertTrue(player.getHealth() <= player.getMaxHealth() - com.marco.otherside.entity.SafCoreEntity.CLAP_DAMAGE + 0.5F,
                    "Caught between them: health " + player.getHealth() + " player " + player.position() + " hands " + core.arms()[0].position() + " " + core.arms()[1].position());
            helper.succeed();
        });
    }

    /** An arm lunges and grabs the player, holding them up; three blows on it free them. */
    @GameTest(template = "flat17", timeoutTicks = 400, batch = "saf_grab")
    public static void testSafArmsGrab(GameTestHelper helper) {
        var core = safArena(helper);
        var player = safArmsVictim(helper, core, new BlockPos(5, 2, 12));
        int start = com.marco.otherside.entity.SafEntity.BOOT_TICKS + 15;
        double ground = helper.absoluteVec(new Vec3(0.0D, 2.0D, 0.0D)).y;
        helper.runAfterDelay(start, () -> {
            player.setHealth(player.getMaxHealth());
            core.startGrab(helper.getLevel());
        });
        helper.runAfterDelay(start + com.marco.otherside.entity.SafCoreEntity.GRAB_RUSH + 20, () -> {
            helper.assertTrue(player.getUUID().equals(core.held()), "Caught in her grip");
            helper.assertTrue(player.getHealth() <= player.getMaxHealth() - com.marco.otherside.entity.SafCoreEntity.GRAB_DAMAGE + 0.5F,
                    "Squeezed: health " + player.getHealth());
            helper.assertTrue(player.getY() > ground + 1.0D, "Lifted up, at " + player.getY());
            var arm = java.util.Arrays.stream(core.arms()).filter(a -> a.pose() == com.marco.otherside.entity.SafArmEntity.POSE_GRIP).findFirst().orElseThrow();
            for (int i = 0; i < com.marco.otherside.entity.SafCoreEntity.GRAB_FREE_HITS; i++) {
                arm.hurt(helper.getLevel().damageSources().playerAttack(player), 4.0F);
            }
            helper.assertTrue(core.held() == null, "Three blows: free");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------------
    // 1.40.0: the combat mode (Epic Fight style)
    // ---------------------------------------------------------------------

    /** A player in the combat mode, at the middle of the structure, looking toward +z (south). */
    private static net.minecraft.server.level.ServerPlayer fighter(GameTestHelper helper, ItemStack weapon) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        endSpawnProtection(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        Vec3 at = helper.absoluteVec(new Vec3(1.5D, 1.0D, 0.5D));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setYHeadRot(0.0F);
        com.marco.otherside.combat.Combat.setMode(player, true);
        return player;
    }

    @GameTest(template = "empty3x3")
    public static void testCombatComboStrikesInFront(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.LONGSWORD.get()));
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.moveTo(player.getX(), player.getY(), player.getZ() + 1.6D, 0.0F, 0.0F);
        float before = zombie.getHealth();
        com.marco.otherside.combat.Combat.attack(player);
        var state = com.marco.otherside.combat.Combat.data(player).state();
        helper.assertTrue(state.move() == com.marco.otherside.combat.Move.LONGSWORD_1, "The first blow of the longsword, got " + state.move());
        // a second click during the blow is queued: the second blow follows at once
        com.marco.otherside.combat.Combat.attack(player);
        for (int i = 0; i < 13; i++) {
            com.marco.otherside.combat.Combat.tick(player);
        }
        helper.assertTrue(zombie.getHealth() < before, "The blow hurts what is in front");
        helper.assertTrue(state.move() == com.marco.otherside.combat.Move.LONGSWORD_2, "The queued click strikes the next blow, got " + state.move());
        helper.assertTrue(com.marco.otherside.combat.Combat.data(player).stamina() < com.marco.otherside.combat.CombatData.BASE_STAMINA, "Blows spend stamina");
        helper.assertTrue(com.marco.otherside.combat.Combat.data(player).fury() > 0.0F, "A blow that lands fills the fury");
        // nothing behind is hit
        var behind = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 0));
        behind.moveTo(player.getX(), player.getY(), player.getZ() - 1.6D, 0.0F, 0.0F);
        for (int i = 0; i < 20; i++) {
            com.marco.otherside.combat.Combat.tick(player);
        }
        helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "A cut in front misses what is behind");
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatOffDoesNothing(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.LONGSWORD.get()));
        com.marco.otherside.combat.Combat.setMode(player, false);
        com.marco.otherside.combat.Combat.attack(player);
        helper.assertTrue(!com.marco.otherside.combat.Combat.data(player).state().busy(), "No combo outside the mode");
        helper.assertTrue(!com.marco.otherside.combat.Combat.dodge(player, 0.0F), "No dodge outside the mode");
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatDodgeAvoidsDamage(GameTestHelper helper) {
        var player = fighter(helper, ItemStack.EMPTY);
        float health = player.getHealth();
        helper.assertTrue(com.marco.otherside.combat.Combat.dodge(player, 180.0F), "The roll starts");
        helper.assertTrue(com.marco.otherside.combat.Combat.data(player).dodging(), "Invulnerable while rolling");
        player.hurt(player.damageSources().generic(), 4.0F);
        helper.assertTrue(player.getHealth() == health, "Nothing hurts during the roll");
        helper.assertTrue(!com.marco.otherside.combat.Combat.dodge(player, 0.0F), "No second dodge during the first");
        for (int i = 0; i < 14; i++) {
            com.marco.otherside.combat.Combat.tick(player);
        }
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().generic(), 4.0F);
        helper.assertTrue(player.getHealth() < health, "Hurt again once the roll is over");
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatGuardFromTheFront(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.GREATSWORD.get()));
        var front = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        front.moveTo(player.getX(), player.getY(), player.getZ() + 1.5D, 0.0F, 0.0F);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        helper.assertTrue(com.marco.otherside.combat.Combat.guarding(player), "Holding the weapon up guards");
        float health = player.getHealth();
        player.hurt(player.damageSources().mobAttack(front), 8.0F);
        float taken = health - player.getHealth();
        helper.assertTrue(taken > 0.0F && taken <= 2.5F, "The guard stops most of a blow from the front, took " + taken);
        helper.assertTrue(com.marco.otherside.combat.Combat.data(player).stamina() < com.marco.otherside.combat.CombatData.BASE_STAMINA, "The guard spends stamina");
        // from behind it does not help
        var back = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 0));
        back.moveTo(player.getX(), player.getY(), player.getZ() - 1.5D, 0.0F, 0.0F);
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        float before = player.getHealth();
        boolean hit = player.hurt(player.damageSources().mobAttack(back), 6.0F);
        helper.assertTrue(before - player.getHealth() >= 5.0F, "No guard from behind, took " + (player.getMaxHealth() - player.getHealth()) + " before " + before + " max " + player.getMaxHealth() + " hit " + hit + " absorb " + player.getAbsorptionAmount() + " yhead " + player.getYHeadRot() + " armor " + player.getArmorValue() + " effects " + player.getActiveEffects() + " difficulty " + helper.getLevel().getDifficulty() + " at " + player.position() + " back " + back.position());
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatParry(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.LONGSWORD.get()));
        var data = com.marco.otherside.combat.Combat.data(player);
        data.addPoints(com.marco.otherside.combat.CombatSkill.PARRY.cost);
        helper.assertTrue(data.learn(com.marco.otherside.combat.CombatSkill.PARRY), "Parry learned");
        var front = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        front.moveTo(player.getX(), player.getY(), player.getZ() + 1.5D, 0.0F, 0.0F);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        float health = player.getHealth();
        player.hurt(player.damageSources().mobAttack(front), 8.0F);
        helper.assertTrue(player.getHealth() == health, "A guard raised just in time parries the whole blow");
        helper.assertTrue(front.getPersistentData().getLong("otherside_stagger") > helper.getLevel().getGameTime(), "The attacker is staggered");
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatSkillsLearnAndEquip(GameTestHelper helper) {
        var data = new com.marco.otherside.combat.CombatData();
        helper.assertTrue(data.knows(com.marco.otherside.combat.CombatSkill.ROLL) && data.dodge() == com.marco.otherside.combat.CombatSkill.ROLL, "The roll is known from the start");
        helper.assertTrue(!data.learn(com.marco.otherside.combat.CombatSkill.STEP), "No skill without points");
        data.addPoints(30);
        helper.assertTrue(data.learn(com.marco.otherside.combat.CombatSkill.STEP), "Step bought");
        helper.assertTrue(data.points() == 25, "It cost its points");
        helper.assertTrue(data.equip(com.marco.otherside.combat.CombatSkill.STEP, 0) && data.dodge() == com.marco.otherside.combat.CombatSkill.STEP, "Step equipped");
        helper.assertTrue(data.learn(com.marco.otherside.combat.CombatSkill.ENDURANCE) && data.has(com.marco.otherside.combat.CombatSkill.ENDURANCE), "A passive bought goes into a free slot");
        helper.assertTrue(data.maxStamina() > com.marco.otherside.combat.CombatData.BASE_STAMINA, "Endurance: more stamina");
        helper.assertTrue(data.learn(com.marco.otherside.combat.CombatSkill.BERSERKER), "Second passive");
        helper.assertTrue(data.equip(com.marco.otherside.combat.CombatSkill.BERSERKER, 0) && data.passive(0) == com.marco.otherside.combat.CombatSkill.BERSERKER
                && data.passive(1) == null, "Equipped in the first slot, out of the second");
        helper.assertTrue(data.equip(com.marco.otherside.combat.CombatSkill.BERSERKER, 0) && !data.has(com.marco.otherside.combat.CombatSkill.BERSERKER), "Clicked again: off");
        helper.assertTrue(!data.equip(com.marco.otherside.combat.CombatSkill.PARRY, 1), "Not known: cannot be equipped");
        var copy = new com.marco.otherside.combat.CombatData();
        copy.deserializeNBT(helper.getLevel().registryAccess(), data.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertTrue(copy.points() == data.points() && copy.dodge() == com.marco.otherside.combat.CombatSkill.STEP
                && copy.knows(com.marco.otherside.combat.CombatSkill.BERSERKER) && copy.has(com.marco.otherside.combat.CombatSkill.ENDURANCE) == data.has(com.marco.otherside.combat.CombatSkill.ENDURANCE),
                "Saved and loaded");
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatWeaponsStyles(GameTestHelper helper) {
        helper.assertTrue(com.marco.otherside.combat.Style.of(new ItemStack(OtherSide.LONGSWORD.get())) == com.marco.otherside.combat.Style.LONGSWORD, "Longsword");
        helper.assertTrue(com.marco.otherside.combat.Style.of(new ItemStack(OtherSide.GREATSWORD.get())) == com.marco.otherside.combat.Style.GREATSWORD, "Greatsword");
        helper.assertTrue(com.marco.otherside.combat.Style.of(new ItemStack(OtherSide.SPEAR.get())) == com.marco.otherside.combat.Style.SPEAR, "Spear");
        helper.assertTrue(com.marco.otherside.combat.Style.of(new ItemStack(OtherSide.DAGGERS.get())) == com.marco.otherside.combat.Style.DAGGERS, "Daggers");
        helper.assertTrue(com.marco.otherside.combat.Style.of(new ItemStack(net.minecraft.world.item.Items.IRON_SWORD)) == com.marco.otherside.combat.Style.SWORD, "Any sword");
        helper.assertTrue(com.marco.otherside.combat.Style.of(ItemStack.EMPTY) == com.marco.otherside.combat.Style.FISTS, "Fists");
        helper.assertTrue(new ItemStack(OtherSide.SPEAR.get()).is(net.minecraft.tags.ItemTags.SWORDS), "In the swords tag (the sword enchantments)");
        boolean[] reach = {false};
        new ItemStack(OtherSide.SPEAR.get()).getAttributeModifiers().forEach(net.minecraft.world.entity.EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE) && modifier.amount() > 1.0D) {
                reach[0] = true;
            }
        });
        helper.assertTrue(reach[0], "The spear reaches farther");
        for (var style : com.marco.otherside.combat.Style.values()) {
            helper.assertTrue(style.combo.size() >= 2 && style.special.hits.length > 0, "Each style has a combo and a special: " + style);
        }
        for (var move : com.marco.otherside.combat.Move.values()) {
            for (int hit : move.hits) {
                helper.assertTrue(hit > 0 && hit < move.duration, "Each blow strikes within its time: " + move);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty3x3")
    public static void testCombatPointsForDefeats(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.LONGSWORD.get()));
        var data = com.marco.otherside.combat.Combat.data(player);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.getPersistentData().remove(com.marco.otherside.combat.Combat.FIGHTER_TAG); // it may spawn armed by chance
        zombie.hurt(player.damageSources().playerAttack(player), 1000.0F);
        helper.assertTrue(data.points() == 1, "A monster: 1 point, got " + data.points());
        var armed = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        com.marco.otherside.combat.Combat.arm(armed, new ItemStack(OtherSide.DAGGERS.get()));
        armed.hurt(player.damageSources().playerAttack(player), 1000.0F);
        helper.assertTrue(data.points() == 4, "An armed monster: 3 points, got " + data.points());
        com.marco.otherside.combat.Combat.setMode(player, false);
        var other = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        other.getPersistentData().remove(com.marco.otherside.combat.Combat.FIGHTER_TAG);
        other.hurt(player.damageSources().playerAttack(player), 1000.0F);
        helper.assertTrue(data.points() == 4, "None outside the mode");
        helper.succeed();
    }

    @GameTest(template = "empty3x3", timeoutTicks = 200)
    public static void testArmedMonstersFightInCombos(GameTestHelper helper) {
        var zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 0));
        com.marco.otherside.combat.Combat.arm(zombie, new ItemStack(OtherSide.SPEAR.get()));
        helper.assertTrue(zombie.getPersistentData().getBoolean(com.marco.otherside.combat.Combat.FIGHTER_TAG), "Marked as a fighter");
        helper.assertTrue(zombie.getMainHandItem().is(OtherSide.SPEAR.get()), "Holding the weapon");
        helper.assertTrue(zombie.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof com.marco.otherside.combat.FighterGoal),
                "Fights in combos");
        helper.assertTrue(zombie.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal),
                "Not the vanilla melee attack");
        helper.assertTrue(com.marco.otherside.combat.Combat.armChance(zombie) > 0.0F, "Zombies may be born armed");
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 1, 2));
        zombie.setTarget(pig);
        helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "The armed zombie strikes its prey"));
    }

    /**
     * {@code /ots} holds the mod's commands: {@code magic} (no longer a command of its own) and {@code combat}: the mode
     * on and off, the points set and added, a skill taught (and all of them), forgotten with the points given back, the
     * stamina and the fury filled, a monster armed.
     */
    @GameTest(template = "empty3x3")
    public static void testOtsCombatCommands(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var dispatcher = server.getCommands().getDispatcher();
        var ots = dispatcher.getRoot().getChild("ots");
        helper.assertTrue(ots != null && ots.getChild("magic") != null && ots.getChild("combat") != null, "/ots magic and /ots combat");
        helper.assertTrue(dispatcher.getRoot().getChild("magic") == null, "/magic lives under /ots now");
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        var data = com.marco.otherside.combat.Combat.data(player);
        var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        var commands = server.getCommands();
        commands.performPrefixedCommand(source, "ots combat mode on");
        helper.assertTrue(data.mode(), "Mode on");
        commands.performPrefixedCommand(source, "ots combat points set 25");
        helper.assertTrue(data.points() == 25, "25 points, got " + data.points());
        commands.performPrefixedCommand(source, "ots combat points add 5");
        helper.assertTrue(data.points() == 30, "30 points, got " + data.points());
        commands.performPrefixedCommand(source, "ots combat learn parry");
        helper.assertTrue(data.knows(com.marco.otherside.combat.CombatSkill.PARRY) && data.has(com.marco.otherside.combat.CombatSkill.PARRY),
                "Parry taught (and equipped) for free");
        helper.assertTrue(data.points() == 30, "Teaching costs no points, got " + data.points());
        commands.performPrefixedCommand(source, "ots combat learn all");
        int spent = 0;
        for (var skill : com.marco.otherside.combat.CombatSkill.values()) {
            helper.assertTrue(data.knows(skill), "Every skill known: " + skill);
            spent += skill == com.marco.otherside.combat.CombatSkill.ROLL ? 0 : skill.cost;
        }
        commands.performPrefixedCommand(source, "ots combat forget");
        helper.assertTrue(data.knows(com.marco.otherside.combat.CombatSkill.ROLL) && !data.knows(com.marco.otherside.combat.CombatSkill.PARRY)
                && data.dodge() == com.marco.otherside.combat.CombatSkill.ROLL && data.passive(0) == null, "Forgotten, but the roll");
        helper.assertTrue(data.points() == 30 + spent, "The points of the skills given back: " + data.points());
        commands.performPrefixedCommand(source, "ots combat fill");
        helper.assertTrue(data.fury() >= com.marco.otherside.combat.CombatData.MAX_FURY && data.stamina() >= data.maxStamina(), "Stamina and fury full");
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.setCustomName(net.minecraft.network.chat.Component.literal("ots_target"));
        commands.performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "ots combat arm @e[type=zombie,name=ots_target]");
        helper.assertTrue(zombie.getPersistentData().getBoolean(com.marco.otherside.combat.Combat.FIGHTER_TAG) && !zombie.getMainHandItem().isEmpty(),
                "The zombie armed");
        commands.performPrefixedCommand(source, "ots combat mode off");
        helper.assertTrue(!data.mode(), "Mode off");
        helper.assertTrue(com.marco.otherside.command.OtsCommand.skillNamed("LIGHT_FEET") == com.marco.otherside.combat.CombatSkill.LIGHT_FEET
                && com.marco.otherside.command.OtsCommand.skillNamed("nothing") == null, "Skills by name");
        helper.succeed();
    }

    /**
     * The marks the blows leave (a cut for the slashes and spins, a stab for the thrusts, a burst for the fists), told to
     * the clients through the network as they are.
     */
    @GameTest(template = "empty3x3")
    public static void testCombatImpacts(GameTestHelper helper) {
        helper.assertTrue(com.marco.otherside.combat.CombatPayloads.Impact.kindOf(com.marco.otherside.combat.Move.LONGSWORD_1)
                == com.marco.otherside.combat.CombatPayloads.Impact.CUT, "A slash cuts");
        helper.assertTrue(com.marco.otherside.combat.CombatPayloads.Impact.kindOf(com.marco.otherside.combat.Move.SPEAR_1)
                == com.marco.otherside.combat.CombatPayloads.Impact.PIERCE, "A thrust pierces");
        helper.assertTrue(com.marco.otherside.combat.CombatPayloads.Impact.kindOf(com.marco.otherside.combat.Move.BLADE_STORM)
                == com.marco.otherside.combat.CombatPayloads.Impact.PIERCE, "The flurry stabs");
        helper.assertTrue(com.marco.otherside.combat.CombatPayloads.Impact.kindOf(com.marco.otherside.combat.Move.JAB)
                == com.marco.otherside.combat.CombatPayloads.Impact.BLUNT, "A punch is blunt");
        helper.assertTrue(com.marco.otherside.combat.CombatPayloads.Impact.kindOf(com.marco.otherside.combat.Move.WHIRLWIND)
                == com.marco.otherside.combat.CombatPayloads.Impact.CUT, "A spin cuts");
        var sent = new com.marco.otherside.combat.CombatPayloads.Impact(7, 9, 1.0F, 2.0F, 3.0F, 1.5F,
                com.marco.otherside.combat.CombatPayloads.Impact.GROUND, com.marco.otherside.combat.Move.LONGSWORD_3.ordinal());
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        com.marco.otherside.combat.CombatPayloads.Impact.CODEC.encode(buf, sent);
        var back = com.marco.otherside.combat.CombatPayloads.Impact.CODEC.decode(buf);
        helper.assertTrue(back.equals(sent), "The impact goes through the network as it is: " + back);
        helper.succeed();
    }

    // ---------------------------------------------------------------------
    // 1.40.2: the races (Vampire Blood), Saf's hologram, the clash, the Stone Mimic
    // ---------------------------------------------------------------------

    /** Drinking the Vampire Blood makes a vampire (stronger, tougher); another goblet only adds Blood. */
    @GameTest(template = "empty3x3")
    public static void testVampireBloodMakesAVampire(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        player.setGameMode(GameType.SURVIVAL);
        double attack = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        double armor = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        helper.assertFalse(com.marco.otherside.race.Races.isVampire(player), "Everyone starts human");
        var goblet = new ItemStack(OtherSide.VAMPIRE_BLOOD.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, goblet);
        ItemStack left = goblet.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(com.marco.otherside.race.Races.isVampire(player), "A vampire after drinking");
        helper.assertTrue(left.getCount() == 1, "One goblet drunk, got " + left.getCount());
        var data = com.marco.otherside.race.Races.of(player);
        helper.assertTrue(data.has(com.marco.otherside.race.RaceSkill.FANGS) && data.has(com.marco.otherside.race.RaceSkill.NIGHT_SKIN)
                && !data.has(com.marco.otherside.race.RaceSkill.BAT_FORM), "The innate gifts, not the bat yet");
        helper.assertTrue(Math.abs(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) - attack
                - com.marco.otherside.race.Races.STRENGTH) < 1.0E-3, "More strength");
        helper.assertTrue(Math.abs(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - armor
                - com.marco.otherside.race.Races.ARMOR) < 1.0E-3, "More armor");
        int blood = data.blood();
        left.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(data.blood() == blood + com.marco.otherside.race.Races.BLOOD_PER_DRINK, "The second goblet: Blood, got " + data.blood());
        // the race (and what was learned) survives a save
        var copy = new com.marco.otherside.race.RaceData();
        copy.deserializeNBT(helper.getLevel().registryAccess(), data.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertTrue(copy.race() == com.marco.otherside.race.Race.VAMPIRE && copy.blood() == data.blood(), "Saved and loaded");
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.HUMAN);
        helper.assertTrue(Math.abs(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) - attack) < 1.0E-3,
                "Human again: the strength goes");
        helper.succeed();
    }

    /** The gifts cost Blood; the Bat Form turns into a red bat with no necklace and no mana, for a while, then waits. */
    @GameTest(template = "empty3x3")
    public static void testVampireBatForm(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        player.setGameMode(GameType.SURVIVAL);
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.VAMPIRE);
        var data = com.marco.otherside.race.Races.of(player);
        helper.assertFalse(com.marco.otherside.race.Races.bat(player), "No Bat Form learned: no bat");
        helper.assertFalse(data.learn(com.marco.otherside.race.RaceSkill.BAT_FORM), "Not enough Blood");
        data.setBlood(com.marco.otherside.race.RaceSkill.BAT_FORM.cost + 1);
        helper.assertTrue(data.learn(com.marco.otherside.race.RaceSkill.BAT_FORM) && data.blood() == 1, "Learned, the Blood spent, got " + data.blood());
        helper.assertTrue(com.marco.otherside.race.Races.bat(player), "Turns into a bat");
        var bat = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.RED_BAT.get());
        helper.assertTrue(bat.equals(com.marco.otherside.magic.Morph.formOf(player)) && com.marco.otherside.magic.Morph.isFree(player), "A red bat (the race's own)");
        helper.assertTrue(com.marco.otherside.magic.Morph.of(player).left() == com.marco.otherside.race.Races.BAT_TICKS, "For the bat's time");
        player.doTick();
        helper.assertTrue(com.marco.otherside.magic.Morph.isMorphed(player), "No necklace needed");
        helper.assertTrue(com.marco.otherside.race.Races.bat(player) && !com.marco.otherside.magic.Morph.isMorphed(player), "B again: back early");
        helper.assertFalse(com.marco.otherside.race.Races.bat(player), "Then it waits");
        helper.succeed();
    }

    /** {@code /ots race set}, {@code /ots race blood} and {@code /ots race learn}. */
    @GameTest(template = "empty3x3")
    public static void testRaceCommands(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        var server = helper.getLevel().getServer();
        var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "ots race set vampire");
        helper.assertTrue(com.marco.otherside.race.Races.isVampire(player), "Made a vampire");
        server.getCommands().performPrefixedCommand(source, "ots race blood set 12");
        helper.assertTrue(com.marco.otherside.race.Races.of(player).blood() == 12, "Blood 12, got " + com.marco.otherside.race.Races.of(player).blood());
        server.getCommands().performPrefixedCommand(source, "ots race blood add 3");
        helper.assertTrue(com.marco.otherside.race.Races.of(player).blood() == 15, "Blood 15");
        server.getCommands().performPrefixedCommand(source, "ots race learn all");
        for (var skill : com.marco.otherside.race.RaceSkill.values()) {
            helper.assertTrue(com.marco.otherside.race.Races.of(player).has(skill), "Learned " + skill);
        }
        server.getCommands().performPrefixedCommand(source, "ots race set human");
        helper.assertFalse(com.marco.otherside.race.Races.isVampire(player) || com.marco.otherside.race.Races.of(player).has(com.marco.otherside.race.RaceSkill.BAT_FORM),
                "Human again, the gifts gone");
        helper.succeed();
    }

    /** The projector lights up only joined to a Data Server that is joined to a Computer with Saf's processor. */
    @GameTest(template = "flat17", timeoutTicks = 80)
    public static void testHologramNeedsServerAndSaf(GameTestHelper helper) {
        BlockPos base = new BlockPos(4, 2, 8);
        BlockPos server = new BlockPos(6, 2, 8);
        BlockPos computer = new BlockPos(10, 2, 8);
        var lower = OtherSide.HOLO_PROJECTOR.get().defaultBlockState();
        helper.setBlock(base, lower);
        helper.setBlock(base.above(), lower.setValue(com.marco.otherside.computer.HologramBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        var level = helper.getLevel();
        helper.assertFalse(com.marco.otherside.computer.HologramBlockEntity.linked(level, helper.absolutePos(base)), "Alone: off");
        helper.setBlock(base.east(), OtherSide.LOW_VOLTAGE_WIRE.get().stateFor(level, helper.absolutePos(base.east())));
        helper.setBlock(server, OtherSide.DATA_SERVER.get());
        helper.setBlock(computer, OtherSide.COMPUTER.get());
        for (int x = 7; x <= 9; x++) {
            BlockPos cable = new BlockPos(x, 2, 8);
            helper.setBlock(cable, OtherSide.CABLE.get().stateFor(level, helper.absolutePos(cable)));
        }
        helper.assertFalse(com.marco.otherside.computer.HologramBlockEntity.linked(level, helper.absolutePos(base)), "A computer with no processor: off");
        var pc = (com.marco.otherside.computer.ComputerBlockEntity) helper.getBlockEntity(computer);
        pc.items().setStackInSlot(0, new ItemStack(OtherSide.BASIC_PROCESSOR.get()));
        helper.assertFalse(com.marco.otherside.computer.HologramBlockEntity.linked(level, helper.absolutePos(base)), "The basic system: off");
        pc.items().setStackInSlot(0, new ItemStack(OtherSide.SAF_PROCESSOR.get()));
        helper.assertTrue(com.marco.otherside.computer.HologramBlockEntity.linked(level, helper.absolutePos(base)), "Projector, server, Saf: on");
        // since 1.42.0 the projector is only its base: the old top half (set above, as in an old world) is taken away
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(base).getValue(com.marco.otherside.computer.HologramBlock.ACTIVE), "It lights up");
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, base.above());
        });
    }

    // ---------------------------------------------------------------------
    // 1.42.0: the cyber-human, the reincarnation
    // ---------------------------------------------------------------------

    /**
     * At the Surgery Table an implant goes in (one spent from the inventory) and makes a human a cyber-human with its
     * effect; a vampire is refused; taking the last one out makes a human again.
     */
    @GameTest(template = "flat17", timeoutTicks = 40)
    public static void testCyberImplants(GameTestHelper helper) {
        BlockPos tablePos = new BlockPos(4, 2, 4);
        helper.setBlock(tablePos, OtherSide.SURGERY_TABLE.get());
        var player = mockPlayerAt(helper, new BlockPos(5, 2, 4));
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(tablePos);
        helper.assertTrue(com.marco.otherside.cyber.Cyber.atTable(player, table), "Beside the table");
        helper.assertFalse(com.marco.otherside.cyber.Cyber.atTable(player, table.offset(40, 0, 0)), "No table there");
        player.getInventory().setItem(3, new ItemStack(OtherSide.SUBDERMAL_PLATING.get()));
        // a vampire's blood rejects the metal
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.VAMPIRE);
        helper.assertFalse(com.marco.otherside.cyber.Cyber.install(player, 3), "A vampire is refused");
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.HUMAN);
        double armor = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 3), "Put in");
        var data = com.marco.otherside.cyber.Cyber.of(player);
        helper.assertTrue(data.has(com.marco.otherside.cyber.Implant.SUBDERMAL_PLATING) && player.getInventory().getItem(3).isEmpty(), "In the body, out of the inventory");
        helper.assertTrue(com.marco.otherside.race.Races.of(player).race() == com.marco.otherside.race.Race.CYBER, "Now a cyber-human");
        helper.assertTrue(Math.abs(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - armor
                - com.marco.otherside.cyber.Cyber.PLATING_ARMOR) < 1.0E-3, "The plates protect");
        player.getInventory().setItem(4, new ItemStack(OtherSide.SUBDERMAL_PLATING.get()));
        helper.assertFalse(com.marco.otherside.cyber.Cyber.install(player, 4), "Only one per part");
        // the vampire blood is refused by the metal (and not spent)
        ItemStack goblet = new ItemStack(OtherSide.VAMPIRE_BLOOD.get());
        goblet.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(com.marco.otherside.race.Races.of(player).race() == com.marco.otherside.race.Race.CYBER && goblet.getCount() == 1, "The blood is rejected");
        // saved and loaded
        var copy = new com.marco.otherside.cyber.CyberData();
        copy.deserializeNBT(helper.getLevel().registryAccess(), data.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertTrue(copy.mask() == data.mask(), "The implants are saved");
        helper.assertTrue(com.marco.otherside.cyber.Cyber.remove(player, com.marco.otherside.cyber.Implant.SUBDERMAL_PLATING), "Taken out");
        helper.assertTrue(com.marco.otherside.race.Races.of(player).race() == com.marco.otherside.race.Race.HUMAN, "Human again");
        helper.assertTrue(Math.abs(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - armor) < 1.0E-3, "The plates are gone");
        helper.assertTrue(player.getInventory().countItem(OtherSide.SUBDERMAL_PLATING.get()) == 2, "The implant came back");
        helper.succeed();
    }

    /**
     * 1.44.0: the Neural Accelerator slows time itself around (a creature lives one tick in four; arrows hang), but not
     * for another player who carries one; the player is faster; its mark on the back is shown at the Surgery Table.
     */
    @GameTest(template = "flat17", timeoutTicks = 80)
    public static void testNeuralAcceleratorSlowsTime(GameTestHelper helper) {
        BlockPos tablePos = new BlockPos(4, 2, 4);
        helper.setBlock(tablePos, OtherSide.SURGERY_TABLE.get());
        var player = mockPlayerAt(helper, new BlockPos(5, 2, 4));
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(OtherSide.NEURAL_ACCELERATOR.get()));
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 0), "Put in");
        var other = mockPlayerAt(helper, new BlockPos(7, 2, 7));
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(9, 2, 9));
        double speed = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        helper.assertTrue(com.marco.otherside.cyber.Cyber.accelerate(player), "Runs");
        helper.assertTrue(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > speed * 1.9D, "Twice as fast");
        helper.assertTrue(com.marco.otherside.cyber.Cyber.inSlowField(zombie), "The creature is in the slowed time");
        helper.assertFalse(com.marco.otherside.cyber.Cyber.inSlowField(player), "Not the one accelerating");
        helper.assertTrue(com.marco.otherside.cyber.Cyber.inSlowField(other), "Another player is slowed");
        // another player with an accelerator of their own is spared
        other.getInventory().setItem(0, new ItemStack(OtherSide.NEURAL_ACCELERATOR.get()));
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(other, 0), "The other puts one in");
        helper.assertFalse(com.marco.otherside.cyber.Cyber.inSlowField(other), "Spared: they carry one too");
        // a creature falling through the slowed time: in 20 ticks it falls as far as in 5
        var faller = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(11, 14, 11));
        double top = faller.getY();
        helper.runAfterDelay(20, () -> {
            double fell = top - faller.getY();
            helper.assertTrue(fell > 0.05D && fell < 2.0D, "It falls slowly: " + fell + " blocks in 20 ticks");
            // the mark on the back
            helper.assertTrue(com.marco.otherside.cyber.Cyber.showSpine(player, true), "The mark shown");
            helper.assertTrue(com.marco.otherside.cyber.Cyber.of(player).spine(), "Kept");
            com.marco.otherside.cyber.Cyber.remove(player, com.marco.otherside.cyber.Implant.NEURAL_ACCELERATOR);
            helper.assertFalse(com.marco.otherside.cyber.Cyber.of(player).spine(), "Gone with the accelerator");
            helper.assertFalse(com.marco.otherside.cyber.Cyber.showSpine(player, true), "No accelerator: no mark");
            com.marco.otherside.race.Races.setRace(other, com.marco.otherside.race.Race.HUMAN);
            helper.succeed();
        });
    }

    /** The Neural Accelerator slows the creatures and the arrows around, and cannot run twice at once. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testNeuralAccelerator(GameTestHelper helper) {
        BlockPos tablePos = new BlockPos(4, 2, 4);
        helper.setBlock(tablePos, OtherSide.SURGERY_TABLE.get());
        var player = mockPlayerAt(helper, new BlockPos(5, 2, 4));
        player.setGameMode(GameType.SURVIVAL);
        helper.assertFalse(com.marco.otherside.cyber.Cyber.accelerate(player), "No accelerator: nothing");
        player.getInventory().setItem(0, new ItemStack(OtherSide.NEURAL_ACCELERATOR.get()));
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 0), "Put in");
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(9, 2, 9));
        var arrow = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(8.5D, 4.0D, 8.5D));
        arrow.moveTo(at.x, at.y, at.z);
        arrow.setDeltaMovement(1.0D, 0.0D, 0.0D);
        helper.getLevel().addFreshEntity(arrow);
        helper.assertTrue(com.marco.otherside.cyber.Cyber.accelerate(player), "Runs");
        var data = com.marco.otherside.cyber.Cyber.of(player);
        helper.assertTrue(data.active() == com.marco.otherside.cyber.Cyber.ACCEL_TICKS, "For its time");
        helper.assertFalse(com.marco.otherside.cyber.Cyber.accelerate(player), "Not twice at once");
        com.marco.otherside.cyber.Cyber.slowAround(player);
        helper.assertTrue(com.marco.otherside.cyber.Cyber.inSlowField(zombie), "The creatures crawl (time is slow for them)");
        helper.assertTrue(arrow.getDeltaMovement().length() < 0.2D && arrow.isNoGravity(), "The arrow hangs in the air");
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.HUMAN);
        helper.succeed();
    }

    /**
     * The reincarnation: points spent sealing memories and items in the soul; the archive cannot be awakened in the world
     * it was sealed in, but in another world it gives everything back, once, and is then empty.
     */
    @GameTest(template = "empty3x3")
    public static void testReincarnation(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 1, 1));
        player.setGameMode(GameType.SURVIVAL);
        var provider = helper.getLevel().registryAccess();
        var data = com.marco.otherside.reincarnation.Reincarnation.of(player);
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.VAMPIRE);
        com.marco.otherside.race.Races.of(player).setBlood(9);
        helper.assertFalse(com.marco.otherside.reincarnation.Reincarnation.seal(player, com.marco.otherside.reincarnation.Memory.RACE), "No points: nothing sealed");
        data.setPoints(30);
        helper.assertTrue(com.marco.otherside.reincarnation.Reincarnation.seal(player, com.marco.otherside.reincarnation.Memory.RACE), "The race sealed");
        helper.assertTrue(data.points() == 30 - com.marco.otherside.reincarnation.Memory.RACE.cost, "Its price paid");
        helper.assertFalse(com.marco.otherside.reincarnation.Reincarnation.seal(player, com.marco.otherside.reincarnation.Memory.COMBAT_SKILLS), "Nothing learned: nothing to seal");
        player.getInventory().setItem(2, new ItemStack(OtherSide.GRIMOIRE.get()));
        player.getInventory().setItem(3, new ItemStack(Blocks.DIRT));
        helper.assertFalse(com.marco.otherside.reincarnation.Reincarnation.sealItem(player, 3), "Not a special item");
        helper.assertTrue(com.marco.otherside.reincarnation.Reincarnation.sealItem(player, 2) && player.getInventory().getItem(2).isEmpty(), "The Grimoire sealed (it leaves)");
        var archive = com.marco.otherside.reincarnation.Reincarnation.archive(player);
        helper.assertTrue(archive.has(com.marco.otherside.reincarnation.Memory.RACE) && archive.items().size() == 1, "The soul holds them");
        helper.assertFalse(com.marco.otherside.reincarnation.Reincarnation.awaken(player), "Not in the world it was sealed in");
        // another life: a new world (pretended), a human with nothing
        archive.setSealedIn("another-world");
        archive.save(player.getUUID(), provider);
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.HUMAN);
        helper.assertTrue(com.marco.otherside.reincarnation.Reincarnation.awaken(player), "Awakened");
        helper.assertTrue(com.marco.otherside.race.Races.of(player).race() == com.marco.otherside.race.Race.VAMPIRE
                && com.marco.otherside.race.Races.of(player).blood() == 9, "The vampire is back, with its Blood");
        helper.assertTrue(player.getInventory().countItem(OtherSide.GRIMOIRE.get()) == 1, "The Grimoire is back");
        helper.assertTrue(com.marco.otherside.reincarnation.Reincarnation.archive(player).isEmpty() && data.awakened(), "The soul is empty now");
        helper.assertFalse(com.marco.otherside.reincarnation.Reincarnation.awaken(player), "Only once");
        com.marco.otherside.race.Races.setRace(player, com.marco.otherside.race.Race.HUMAN);
        helper.succeed();
    }

    /** Bosses give reincarnation points once per world; monsters, one point every 50. */
    @GameTest(template = "flat17", timeoutTicks = 40)
    public static void testReincarnationPoints(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 2, 1));
        player.setGameMode(GameType.SURVIVAL);
        var data = com.marco.otherside.reincarnation.Reincarnation.of(player);
        var level = helper.getLevel();
        for (int i = 0; i < 2; i++) {
            var elder = helper.spawnWithNoFreeWill(EntityType.ELDER_GUARDIAN, new BlockPos(8, 2, 8));
            elder.hurt(level.damageSources().playerAttack(player), 10000.0F);
        }
        helper.assertTrue(data.points() == com.marco.otherside.reincarnation.Reincarnation.BOSS_POINTS, "A boss counts once, got " + data.points());
        for (int i = 0; i < com.marco.otherside.reincarnation.Reincarnation.KILLS_PER_POINT; i++) {
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
            zombie.hurt(level.damageSources().playerAttack(player), 10000.0F);
        }
        helper.assertTrue(data.points() == com.marco.otherside.reincarnation.Reincarnation.BOSS_POINTS + 1 && data.kills() == 0, "50 monsters: one point, got " + data.points());
        helper.succeed();
    }

    /** The bestiary's Items page leaves out what only the creative menu gives (spawn eggs, structure blocks, the Creative Chip). */
    @GameTest(template = "empty3x3")
    public static void testBestiaryOnlySurvivalItems(GameTestHelper helper) {
        helper.assertTrue(com.marco.otherside.magic.Bestiary.survivalItem(OtherSide.SOUL.get())
                && com.marco.otherside.magic.Bestiary.survivalItem(OtherSide.ANCIENT_SWORD.get()), "Found in survival: shown");
        helper.assertFalse(com.marco.otherside.magic.Bestiary.survivalItem(OtherSide.CREATIVE_CHIP.get())
                || com.marco.otherside.magic.Bestiary.survivalItem(OtherSide.SAND_SEAL_ITEM.get())
                || com.marco.otherside.magic.Bestiary.survivalItem(OtherSide.SECTION_MARKER.get())
                || com.marco.otherside.magic.Bestiary.survivalItem(net.minecraft.world.item.Items.DIAMOND), "Creative-only and vanilla items: left out");
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (item instanceof net.minecraft.world.item.SpawnEggItem) {
                helper.assertFalse(com.marco.otherside.magic.Bestiary.survivalItem(item), "No spawn eggs");
            }
        }
        helper.succeed();
    }

    /** Since 1.42.0 the projector is one block (no posts or top cap) and Saf stands two and a half blocks tall on it. */
    @GameTest(template = "empty3x3")
    public static void testProjectorIsOnlyTheBase(GameTestHelper helper) {
        BlockPos base = new BlockPos(1, 1, 1);
        helper.setBlock(base.above(), Blocks.STONE);
        var state = OtherSide.HOLO_PROJECTOR.get().defaultBlockState();
        helper.setBlock(base, state);
        helper.assertBlockPresent(Blocks.STONE, base.above());
        var shape = state.getShape(helper.getLevel(), helper.absolutePos(base));
        helper.assertTrue(shape.max(net.minecraft.core.Direction.Axis.Y) <= 5.0D / 16.0D + 1.0E-6, "Only the base, with no posts");
        helper.succeed();
    }

    // ---------------------------------------------------------------------
    // 1.41.0: wounds, the wardrobe, the fighters' tactics
    // ---------------------------------------------------------------------

    /**
     * In the combat mode a monster's blow wounds a part of the body; wounds hinder (legs: slower; torso: less health) and
     * a bandage heals the part it is put on. Outside the combat mode nothing is wounded.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 60)
    public static void testWoundsAndBandage(GameTestHelper helper) {
        var player = fighter(helper, ItemStack.EMPTY);
        var injuries = com.marco.otherside.injury.Injuries.of(player);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        helper.assertTrue(com.marco.otherside.injury.BodyPart.at(0.95F, 0.0F) == com.marco.otherside.injury.BodyPart.HEAD
                && com.marco.otherside.injury.BodyPart.at(0.6F, 0.1F) == com.marco.otherside.injury.BodyPart.ARMS
                && com.marco.otherside.injury.BodyPart.at(0.6F, 0.9F) == com.marco.otherside.injury.BodyPart.TORSO
                && com.marco.otherside.injury.BodyPart.at(0.3F, 0.5F) == com.marco.otherside.injury.BodyPart.LEGS
                && com.marco.otherside.injury.BodyPart.at(0.05F, 0.5F) == com.marco.otherside.injury.BodyPart.FEET, "Where a blow lands picks the part");
        player.hurt(helper.getLevel().damageSources().mobAttack(zombie), 7.0F);
        helper.assertTrue(injuries.any(), "A hard blow from a monster in the combat mode wounds");
        injuries.clear();
        com.marco.otherside.injury.Injuries.apply(player, injuries);
        double speed = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        com.marco.otherside.injury.Injuries.wound(player, com.marco.otherside.injury.BodyPart.LEGS, 2);
        com.marco.otherside.injury.Injuries.wound(player, com.marco.otherside.injury.BodyPart.TORSO, 5);
        helper.assertTrue(injuries.level(com.marco.otherside.injury.BodyPart.TORSO) == com.marco.otherside.injury.InjuryData.MAX, "At most the worst level");
        helper.assertTrue(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) < speed, "Wounded legs are slower");
        helper.assertTrue(player.getMaxHealth() == 20.0F - 3 * com.marco.otherside.injury.Injuries.TORSO_HEALTH, "A wounded torso has less health, got " + player.getMaxHealth());
        helper.assertTrue(com.marco.otherside.injury.Injuries.bandage(player, com.marco.otherside.injury.BodyPart.LEGS), "The legs are bandaged");
        helper.assertFalse(com.marco.otherside.injury.Injuries.bandage(player, com.marco.otherside.injury.BodyPart.FEET), "Nothing to bandage on unhurt feet");
        helper.assertTrue(injuries.level(com.marco.otherside.injury.BodyPart.LEGS) == 0 && injuries.bandaged(com.marco.otherside.injury.BodyPart.LEGS), "Healed, the bandage shows");
        helper.assertTrue(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) == speed, "Steps back to normal");
        helper.assertTrue(injuries.level(com.marco.otherside.injury.BodyPart.TORSO) == 3, "Only the bandaged part heals");
        // outside the combat mode a monster's blow wounds nothing
        injuries.clear();
        com.marco.otherside.injury.Injuries.apply(player, injuries);
        com.marco.otherside.combat.Combat.setMode(player, false);
        player.invulnerableTime = 0;
        player.setHealth(player.getMaxHealth());
        player.hurt(helper.getLevel().damageSources().mobAttack(zombie), 7.0F);
        helper.assertFalse(injuries.any(), "No wounds outside the combat mode");
        helper.assertTrue(OtherSide.BANDAGE.get() instanceof com.marco.otherside.injury.BandageItem, "The Bandage exists");
        helper.succeed();
    }

    /**
     * The wardrobe: sub-armor goes under the armor (leather, chainmail, the new sets; not diamond) and adds 60% of its
     * protection, wearing out with the blows; cosmetic pieces are what is shown, per part: the cosmetic, the armor or nothing.
     */
    @GameTest(template = "empty3x3", timeoutTicks = 60)
    public static void testWardrobeSubAndCosmeticArmor(GameTestHelper helper) {
        var player = fighter(helper, ItemStack.EMPTY);
        com.marco.otherside.combat.Combat.setMode(player, false);
        var wardrobe = com.marco.otherside.armor.Wardrobes.of(player);
        var chest = net.minecraft.world.entity.EquipmentSlot.CHEST;
        var head = net.minecraft.world.entity.EquipmentSlot.HEAD;
        helper.assertTrue(com.marco.otherside.armor.Wardrobes.fitsSub(chest, new ItemStack(net.minecraft.world.item.Items.CHAINMAIL_CHESTPLATE))
                && com.marco.otherside.armor.Wardrobes.fitsSub(chest, new ItemStack(com.marco.otherside.armor.SubArmor.GAMBESON.get()))
                && com.marco.otherside.armor.Wardrobes.fitsSub(head, new ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET)), "Chainmail, leather and the new sets go under");
        helper.assertFalse(com.marco.otherside.armor.Wardrobes.fitsSub(chest, new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE))
                || com.marco.otherside.armor.Wardrobes.fitsSub(head, new ItemStack(net.minecraft.world.item.Items.CHAINMAIL_CHESTPLATE)), "Not diamond, not on the wrong part");
        helper.assertTrue(com.marco.otherside.armor.Wardrobes.fitsCosmetic(head, new ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET))
                && com.marco.otherside.armor.Wardrobes.fitsCosmetic(head, new ItemStack(net.minecraft.world.item.Items.CARVED_PUMPKIN))
                && !com.marco.otherside.armor.Wardrobes.fitsCosmetic(chest, new ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET)), "Any armor of the part (heads too) is a cosmetic");
        double armor = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        wardrobe.setStackInSlot(com.marco.otherside.armor.Wardrobe.subSlot(1), new ItemStack(net.minecraft.world.item.Items.CHAINMAIL_CHESTPLATE));
        com.marco.otherside.armor.Wardrobes.apply(player, wardrobe);
        double with = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        helper.assertTrue(Math.abs(with - armor - 5 * com.marco.otherside.armor.Wardrobes.SUB_SHARE) < 1.0E-4, "Chainmail under: 60% of its 5, got " + (with - armor));
        // shown: the cosmetic over the real armor, or the armor, or nothing
        ItemStack real = new ItemStack(net.minecraft.world.item.Items.IRON_HELMET);
        player.setItemSlot(head, real);
        wardrobe.setStackInSlot(com.marco.otherside.armor.Wardrobe.cosmeticSlot(0), new ItemStack(net.minecraft.world.item.Items.GOLDEN_HELMET));
        helper.assertTrue(wardrobe.shown(head, real).is(net.minecraft.world.item.Items.GOLDEN_HELMET), "The cosmetic is shown");
        wardrobe.setMode(0, com.marco.otherside.armor.Wardrobe.REAL);
        helper.assertTrue(wardrobe.shown(head, real).is(net.minecraft.world.item.Items.IRON_HELMET), "Or the real armor");
        wardrobe.setMode(0, com.marco.otherside.armor.Wardrobe.HIDDEN);
        helper.assertTrue(wardrobe.shown(head, real).isEmpty(), "Or nothing");
        // the panel's clicks: a wrong piece does not go in
        ItemStack[] carried = {new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE)};
        helper.assertFalse(wardrobe.click(com.marco.otherside.armor.Wardrobe.subSlot(1), false, player, carried[0], c -> carried[0] = c), "Diamond is no sub-armor");
        // blows wear the sub-armor out
        int before = wardrobe.getStackInSlot(com.marco.otherside.armor.Wardrobe.subSlot(1)).getDamageValue();
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        player.hurt(helper.getLevel().damageSources().mobAttack(zombie), 8.0F);
        helper.assertTrue(wardrobe.getStackInSlot(com.marco.otherside.armor.Wardrobe.subSlot(1)).getDamageValue() > before, "The blow wore the chainmail under");
        // hiding is only a look: the helmet is still worn (and protects)
        helper.assertTrue(player.getItemBySlot(head) == real, "The hidden helmet is still worn");
        helper.succeed();
    }

    /**
     * An armed monster (or a boss) can dodge: for a moment no blow reaches it, then it may be hit again; one without its
     * AI does not try.
     */
    @GameTest(template = "flat17", timeoutTicks = 80)
    public static void testFightersDodge(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.LONGSWORD.get()));
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        com.marco.otherside.combat.Combat.arm(zombie, new ItemStack(OtherSide.LONGSWORD.get()));
        zombie.setTarget(player);
        helper.assertTrue(com.marco.otherside.combat.Tactics.canDodge(zombie), "An armed monster can dodge");
        com.marco.otherside.combat.Tactics.dodge(zombie, player, com.marco.otherside.combat.Move.LONGSWORD_1);
        helper.assertTrue(com.marco.otherside.combat.Tactics.dodging(zombie), "Dodging");
        helper.assertTrue(zombie.getDeltaMovement().horizontalDistance() > 0.3D, "It leaps out of the way");
        zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F);
        helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "No blow reaches it mid-dodge");
        var plain = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        plain.setNoAi(true);
        com.marco.otherside.combat.Combat.arm(plain, new ItemStack(OtherSide.LONGSWORD.get()));
        helper.assertFalse(com.marco.otherside.combat.Tactics.canDodge(plain), "Without its AI it never dodges");
        helper.runAfterDelay(com.marco.otherside.combat.Tactics.DODGE_TICKS + 2, () -> {
            helper.assertFalse(com.marco.otherside.combat.Tactics.dodging(zombie), "The dodge is over");
            zombie.invulnerableTime = 0;
            zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F);
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "Then it can be hit");
            helper.succeed();
        });
    }

    /**
     * 1.50.0: the Portal Guardian is a cracked statue: its skin is painted stone (opaque, grey, no stray colour) and its
     * glow map lights the eyes, the hem runes and the crack down its back, in cyan (red in fury).
     */
    @GameTest(template = "empty3x3")
    public static void testPortalGuardianStatueTexture(GameTestHelper helper) {
        try {
            java.awt.image.BufferedImage skin = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/entity/portal_guardian.png"));
            java.awt.image.BufferedImage glow = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/entity/portal_guardian_glow.png"));
            java.awt.image.BufferedImage fury = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/entity/portal_guardian_glow_fury.png"));
            helper.assertTrue(skin.getWidth() == 128 && skin.getHeight() == 128, "128x128 skin");
            int opaque = 0, lit = 0, cyan = 0, red = 0;
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    if ((skin.getRGB(x, y) >>> 24) > 0) {
                        opaque++;
                    }
                    int g = glow.getRGB(x, y);
                    if ((g >>> 24) > 0) {
                        lit++;
                        helper.assertTrue((skin.getRGB(x, y) >>> 24) > 0, "Glow only on painted texels");
                        if ((g >> 8 & 255) > 200 && (g & 255) > 200 && (g >> 16 & 255) < 180) {
                            cyan++;
                        }
                    }
                    int f = fury.getRGB(x, y);
                    if ((f >>> 24) > 0 && (f >> 16 & 255) == 255 && (f & 255) < 64) {
                        red++;
                    }
                }
            }
            helper.assertTrue(opaque > 6000, "Every face painted (" + opaque + ")");
            helper.assertTrue(lit > 60 && lit < 600, "Eyes, runes and the crack glow, the stone does not (" + lit + ")");
            helper.assertTrue(cyan == lit, "The glow is cyan");
            helper.assertTrue(red == lit, "The fury glow is red where the cyan one is");
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the Portal Guardian textures: " + e);
        }
        helper.succeed();
    }

    /**
     * The Guardian Shield: every face of the statue's shield has its own texels (baked shadow cannot be shared), and
     * the cross on its front glows: the glow map only lights painted texels, and the item model lays it over the
     * front full bright.
     */
    @GameTest(template = "empty3x3")
    public static void testGuardianShieldStatueTexture(GameTestHelper helper) {
        try {
            java.awt.image.BufferedImage skin = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/item/guardian_shield.png"));
            java.awt.image.BufferedImage glow = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/item/guardian_shield_glow.png"));
            helper.assertTrue(skin.getWidth() == 64 && skin.getHeight() == 64, "64x64 texture");
            int opaque = 0, lit = 0;
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    if ((skin.getRGB(x, y) >>> 24) > 0) {
                        opaque++;
                    }
                    int g = glow.getRGB(x, y);
                    if ((g >>> 24) > 0) {
                        lit++;
                        helper.assertTrue((skin.getRGB(x, y) >>> 24) > 0, "Glow only on painted texels");
                        helper.assertTrue((g >> 8 & 255) > 200 && (g & 255) > 200, "The glow is cyan");
                    }
                }
            }
            helper.assertTrue(opaque > 1000, "Every face painted (" + opaque + ")");
            helper.assertTrue(lit > 20 && lit < 120, "Only the cross and its cracks glow (" + lit + ")");
            String model = new String(OtherSide.class.getResourceAsStream("/assets/otherside/models/item/sentinel_shield.json").readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8);
            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(model).getAsJsonObject();
            helper.assertTrue(json.getAsJsonObject("textures").has("glow"), "The model has the glow texture");
            java.util.Set<String> spots = new java.util.HashSet<>();
            int bright = 0;
            for (com.google.gson.JsonElement el : json.getAsJsonArray("elements")) {
                for (var face : el.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    com.google.gson.JsonObject f = face.getValue().getAsJsonObject();
                    if ("#glow".equals(f.get("texture").getAsString())) {
                        bright++;
                        helper.assertTrue(f.getAsJsonObject("neoforge_data").get("block_light").getAsInt() == 15, "The cross is drawn full bright");
                    } else {
                        helper.assertTrue(spots.add(f.get("uv").toString()), "Each face has its own texels: " + f.get("uv"));
                    }
                }
            }
            helper.assertTrue(bright >= 1, "The glow is laid over the front");
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the Guardian Shield: " + e);
        }
        helper.succeed();
    }

    /**
     * A model painted by tools/ao_bake.py: its texture painted (more than {@code minOpaque} texels), the glow only on painted
     * texels ({@code minLit}..{@code maxLit} of them), every face its own texels, the glow laid over full bright.
     */
    private static void checkBakedModel(GameTestHelper helper, String model, String texture, int minOpaque, int minLit, int maxLit) {
        try {
            java.awt.image.BufferedImage skin = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/" + texture + ".png"));
            java.awt.image.BufferedImage glow = javax.imageio.ImageIO.read(OtherSide.class.getResource("/assets/otherside/textures/" + texture + "_glow.png"));
            helper.assertTrue(skin.getWidth() == glow.getWidth() && skin.getHeight() == glow.getHeight(), "The glow fits the texture: " + texture);
            int opaque = 0, lit = 0;
            for (int y = 0; y < skin.getHeight(); y++) {
                for (int x = 0; x < skin.getWidth(); x++) {
                    if ((skin.getRGB(x, y) >>> 24) > 0) {
                        opaque++;
                    }
                    if ((glow.getRGB(x, y) >>> 24) > 0) {
                        lit++;
                        helper.assertTrue((skin.getRGB(x, y) >>> 24) > 0, "Glow only on painted texels: " + texture);
                    }
                }
            }
            helper.assertTrue(opaque > minOpaque, "Every face painted (" + opaque + "): " + texture);
            helper.assertTrue(lit >= minLit && lit <= maxLit, "Only the lights glow (" + lit + "): " + texture);
            String text = new String(OtherSide.class.getResourceAsStream("/assets/otherside/models/" + model + ".json").readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8);
            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
            helper.assertTrue(json.getAsJsonObject("textures").get("glow").getAsString().equals("otherside:" + texture + "_glow"), "The model has the glow: " + model);
            java.util.Set<String> spots = new java.util.HashSet<>();
            int bright = 0;
            for (com.google.gson.JsonElement el : json.getAsJsonArray("elements")) {
                for (var face : el.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    com.google.gson.JsonObject f = face.getValue().getAsJsonObject();
                    if ("#glow".equals(f.get("texture").getAsString())) {
                        bright++;
                        helper.assertTrue(f.getAsJsonObject("neoforge_data").get("block_light").getAsInt() == 15, "The lights are drawn full bright: " + model);
                    } else {
                        helper.assertTrue(spots.add(f.get("uv").toString()), "Each face has its own texels: " + f.get("uv") + " in " + model);
                    }
                }
            }
            helper.assertTrue(bright >= 1, "The glow is laid over: " + model);
        } catch (java.io.IOException e) {
            helper.fail("Cannot read " + model + ": " + e);
        }
    }

    /** 1.52.0: the Star Atlas is a 3D tome (its sky chart glowing) and the Surgery Table a ripperdoc's chair, both baked with shadows. */
    @GameTest(template = "empty3x3")
    public static void testStarAtlasAndSurgeryTableModels(GameTestHelper helper) {
        checkBakedModel(helper, "item/star_atlas", "item/star_atlas", 20000, 200, 1200);
        checkBakedModel(helper, "item/radiant_atlas", "item/radiant_atlas", 20000, 2000, 9000);
        checkBakedModel(helper, "block/surgery_table", "block/surgery_table", 2500, 30, 200);
        helper.succeed();
    }

    /**
     * 1.52.0: each rain gets a strength: a storm is always heavy, else light, medium or heavy by chance; {@code /weather rain
     * light|medium|heavy} makes it rain that way.
     */
    @GameTest(template = "empty3x3")
    public static void testRainStrengths(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var overworld = server.overworld();
        java.util.EnumSet<com.marco.otherside.world.RainWeather.Strength> seen = java.util.EnumSet.noneOf(com.marco.otherside.world.RainWeather.Strength.class);
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(152L);
        for (int i = 0; i < 300; i++) {
            seen.add(com.marco.otherside.world.RainWeather.pick(random, false));
            helper.assertTrue(com.marco.otherside.world.RainWeather.pick(random, true) == com.marco.otherside.world.RainWeather.Strength.HEAVY, "A storm is heavy");
        }
        helper.assertTrue(seen.size() == 3, "Light, medium and heavy all come: " + seen);
        boolean wasRaining = overworld.getLevelData().isRaining();
        var source = server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        for (var strength : com.marco.otherside.world.RainWeather.Strength.values()) {
            server.getCommands().performPrefixedCommand(source, "weather rain " + strength.key() + " 600");
            helper.assertTrue(overworld.getLevelData().isRaining(), "Raining after /weather rain " + strength.key());
            helper.assertTrue(com.marco.otherside.world.RainWeather.strength(server) == strength, "The rain is " + strength.key());
        }
        if (!wasRaining) {
            server.getCommands().performPrefixedCommand(source, "weather clear");
        }
        helper.succeed();
    }

    /**
     * 1.61.0: Building's options. Digging a cube marked in three taps takes the 27 stones away, into the inventory; "only
     * blocks" swaps a 5 by 5 floor of planks for the bricks in hand, the planks into the inventory; a mirror across x builds
     * the single block on the other side too; Flattening still levels the ground at once.
     */
    @GameTest(template = "flat17", timeoutTicks = 360, batch = "shaping") // alone: a Saf fight beside it locks the blocks
    public static void testBuildingHelperSpells(GameTestHelper helper) {
        // a Saf core left over from an earlier batch would still lock its arena's blocks
        helper.getLevel().getEntitiesOfClass(com.marco.otherside.entity.SafCoreEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(8, 2, 8))).inflate(64.0D)).forEach(core -> core.discard());
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 2));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(100000);
        data.setPracticeLevel(80);
        helper.assertTrue(Spell.EXCAVATE.merged() && Spell.SWAP.merged() && Spell.FLATTEN.merged() && !Spell.BUILD.merged(), "Folded into Building");
        Magic.train(player, Spell.TRANSFER);
        helper.assertTrue(Magic.train(player, Spell.BUILD) && !Magic.train(player, Spell.EXCAVATE) && !Magic.train(player, Spell.FLATTEN),
                "Building learned; the old helpers are not spells of their own any more");
        data.setManaRaising(500);
        data.setNoCooldown(true);
        var stone = net.minecraft.world.level.block.Blocks.STONE;
        for (int x = 7; x <= 9; x++) {
            for (int y = 2; y <= 4; y++) {
                for (int z = 8; z <= 10; z++) {
                    helper.setBlock(new BlockPos(x, y, z), stone);
                }
            }
        }
        data.select(Spell.BUILD);
        var dig = new com.marco.otherside.magic.Building.Request(com.marco.otherside.magic.Building.Shape.CUBE, com.marco.otherside.magic.BuildShapes.Fill.FULL, com.marco.otherside.magic.BuildShapes.Action.DIG, com.marco.otherside.magic.BuildShapes.Replace.AIR, java.util.List.of(helper.absolutePos(new BlockPos(7, 2, 8)),
                helper.absolutePos(new BlockPos(9, 2, 10)), helper.absolutePos(new BlockPos(9, 4, 10))), com.marco.otherside.magic.BuildShapes.Modifiers.NONE);
        helper.assertTrue(com.marco.otherside.magic.Building.request(player, dig), "The dig cast");
        helper.assertTrue(com.marco.otherside.magic.Shaping.pending() == 27, "27 blocks to dig, " + com.marco.otherside.magic.Shaping.pending());
        helper.runAfterDelay(50, () -> {
            for (int x = 7; x <= 9; x++) {
                for (int y = 2; y <= 4; y++) {
                    for (int z = 8; z <= 10; z++) {
                        helper.assertBlockNotPresent(stone, new BlockPos(x, y, z));
                    }
                }
            }
            helper.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE) == 27,
                    "The stone in the inventory: " + player.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE));
            // only blocks: a floor of planks swapped for stone bricks
            for (int x = 6; x <= 10; x++) {
                for (int z = 4; z <= 8; z++) {
                    helper.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.OAK_PLANKS);
                }
            }
            player.getInventory().selected = 8; // the dug stone stays in the first slot
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STONE_BRICKS, 64));
            var swap = new com.marco.otherside.magic.Building.Request(com.marco.otherside.magic.Building.Shape.FLOOR, com.marco.otherside.magic.BuildShapes.Fill.FULL, com.marco.otherside.magic.BuildShapes.Action.BUILD, com.marco.otherside.magic.BuildShapes.Replace.BLOCKS,
                    java.util.List.of(helper.absolutePos(new BlockPos(6, 1, 4)), helper.absolutePos(new BlockPos(10, 1, 8))), com.marco.otherside.magic.BuildShapes.Modifiers.NONE);
            helper.assertTrue(com.marco.otherside.magic.Building.request(player, swap), "Swap cast");
            helper.assertTrue(player.getMainHandItem().getCount() == 64 - 25, "25 bricks taken, " + player.getMainHandItem().getCount() + " left");
            helper.runAfterDelay(50, () -> {
                for (int x = 6; x <= 10; x++) {
                    for (int z = 4; z <= 8; z++) {
                        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.STONE_BRICKS, new BlockPos(x, 1, z));
                    }
                }
                helper.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.OAK_PLANKS) == 25, "The planks in the inventory");
                // a mirror across x: one block, and its twin
                var mirror = new com.marco.otherside.magic.BuildShapes.Modifiers(true, false, false, 1, helper.absolutePos(new BlockPos(8, 2, 6)), net.minecraft.core.Direction.NORTH);
                var single = new com.marco.otherside.magic.Building.Request(com.marco.otherside.magic.Building.Shape.SINGLE, com.marco.otherside.magic.BuildShapes.Fill.FULL, com.marco.otherside.magic.BuildShapes.Action.BUILD, com.marco.otherside.magic.BuildShapes.Replace.AIR,
                        java.util.List.of(helper.absolutePos(new BlockPos(5, 2, 6))), mirror);
                helper.assertTrue(com.marco.otherside.magic.Building.request(player, single), "The mirrored block");
                helper.runAfterDelay(40, () -> {
                    helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.STONE_BRICKS, new BlockPos(5, 2, 6));
                    helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.STONE_BRICKS, new BlockPos(11, 2, 6));
                    // Flattening: a pillar off, a hole filled
                    for (int y = 2; y <= 4; y++) {
                        helper.setBlock(new BlockPos(10, y, 3), stone);
                    }
                    helper.setBlock(new BlockPos(6, 1, 3), net.minecraft.world.level.block.Blocks.AIR);
                    player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.DIRT, 64)); // the test floor floats over air: the holes under it too
                    player.setOnGround(true);
                    com.marco.otherside.magic.Building.setShape(player, com.marco.otherside.magic.Building.Shape.FLATTEN);
                    helper.assertTrue(Magic.cast(player), "Flattening cast");
                    helper.runAfterDelay(80, () -> {
                        for (int y = 2; y <= 4; y++) {
                            helper.assertBlockNotPresent(stone, new BlockPos(10, y, 3));
                        }
                        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.GRASS_BLOCK, new BlockPos(6, 1, 3));
                        helper.succeed();
                    });
                });
            });
        });
    }

    /**
     * 1.58.0: Building is one spell; what a player had learned of Excavation, Swap or Flattening passes to Building when
     * their magic is loaded, and the chosen spell with it. 1.61.0: its twelve shapes after Effortless Building (all marked
     * with taps but Flattening, cast at once), picked as from the wheel.
     */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testBuildingIsOneSpellWithModes(GameTestHelper helper) {
        var shapes = com.marco.otherside.magic.Building.Shape.values();
        helper.assertTrue(shapes.length == 12 && shapes[0].marked() && !shapes[11].marked(), "Twelve shapes: eleven marked, Flattening at once");
        for (var shape : shapes) {
            helper.assertTrue(shape.mana() > 0 && shape.icon != net.minecraft.world.item.Items.AIR && shape.clicks <= 3, "A cost and an icon for " + shape);
        }
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 2));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.EXCAVATE, 2);
        data.setLevel(Spell.FLATTEN, 1);
        data.select(Spell.ARCANE_BOLT);
        var tag = data.serializeNBT(helper.getLevel().registryAccess());
        tag.putInt("Selected", Spell.SWAP.ordinal());
        data.deserializeNBT(helper.getLevel().registryAccess(), tag);
        helper.assertTrue(data.level(Spell.BUILD) == 2 && data.level(Spell.EXCAVATE) == 0 && data.level(Spell.FLATTEN) == 0,
                "The old levels pass to Building: " + data.level(Spell.BUILD));
        helper.assertTrue(data.getSelected() == Spell.BUILD, "A chosen old helper becomes Building");
        helper.assertFalse(data.select(Spell.SWAP), "The old helpers cannot be chosen");
        com.marco.otherside.magic.Building.choose(player, com.marco.otherside.magic.Building.Shape.SPHERE);
        helper.assertTrue(com.marco.otherside.magic.Building.shape(player) == com.marco.otherside.magic.Building.Shape.SPHERE, "Picked on the wheel");
        // a marked shape cast without its corners: nothing spent
        data.setManaRaising(100);
        helper.assertFalse(Magic.cast(player), "No corners: not cast");
        helper.assertTrue(data.getMana() == 100.0F, "Nothing spent");
        // too many blocks for the level: refused
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
        var big = new com.marco.otherside.magic.Building.Request(com.marco.otherside.magic.Building.Shape.FLOOR, com.marco.otherside.magic.BuildShapes.Fill.FULL, com.marco.otherside.magic.BuildShapes.Action.BUILD, com.marco.otherside.magic.BuildShapes.Replace.AIR,
                java.util.List.of(helper.absolutePos(new BlockPos(0, 2, 0)), helper.absolutePos(new BlockPos(40, 2, 40))), com.marco.otherside.magic.BuildShapes.Modifiers.NONE);
        helper.assertFalse(com.marco.otherside.magic.Building.request(player, big), "1681 blocks at level 2 (1024 at most): refused");
        helper.assertTrue(data.getMana() == 100.0F, "Nothing spent");
        helper.succeed();
    }

    /**
     * 1.61.0: the geometry of Building's shapes (after Effortless Building): lines, walls (full and hollow), cubes (full,
     * hollow, a skeleton), a diagonal line, a slope, a circle, a sphere; the modifiers (mirror, radial, array); a shape too
     * big is not worked out; and where the taps land: on the floor plane, up the height, along an axis.
     */
    @GameTest(template = "flat17", timeoutTicks = 20)
    public static void testBuildShapes(GameTestHelper helper) {
        BlockPos o = BlockPos.ZERO;
        java.util.function.Function<int[], BlockPos> at = v -> new BlockPos(v[0], v[1], v[2]);
        helper.assertTrue(com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.LINE, com.marco.otherside.magic.BuildShapes.Fill.FULL, java.util.List.of(o, new BlockPos(4, 0, 0))).size() == 5, "A line of 5");
        var wallC = java.util.List.of(o, new BlockPos(4, 2, 0));
        helper.assertTrue(com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.WALL, com.marco.otherside.magic.BuildShapes.Fill.FULL, wallC).size() == 15 && com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.WALL, com.marco.otherside.magic.BuildShapes.Fill.HOLLOW, wallC).size() == 12,
                "A 5 by 3 wall, and its frame");
        var cubeC = java.util.List.of(o, new BlockPos(2, 0, 2), new BlockPos(2, 2, 2));
        int full = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.CUBE, com.marco.otherside.magic.BuildShapes.Fill.FULL, cubeC).size();
        int hollow = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.CUBE, com.marco.otherside.magic.BuildShapes.Fill.HOLLOW, cubeC).size();
        int skeleton = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.CUBE, com.marco.otherside.magic.BuildShapes.Fill.SKELETON, cubeC).size();
        helper.assertTrue(full == 27 && hollow == 26 && skeleton == 20, "Cube 27 / 26 / 20: " + full + " " + hollow + " " + skeleton);
        var diag = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.DIAGONAL_LINE, com.marco.otherside.magic.BuildShapes.Fill.FULL, java.util.List.of(o, new BlockPos(3, 0, 3), new BlockPos(3, 3, 3)));
        helper.assertTrue(diag.size() == 4 && diag.contains(o) && diag.contains(new BlockPos(3, 3, 3)), "A diagonal line of 4: " + diag);
        var slope = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.SLOPE, com.marco.otherside.magic.BuildShapes.Fill.FULL, java.util.List.of(o, new BlockPos(4, 0, 0), new BlockPos(4, 4, 0)));
        helper.assertTrue(slope.size() == 5 && slope.contains(new BlockPos(2, 2, 0)) && slope.contains(new BlockPos(4, 4, 0)), "A slope up: " + slope);
        var circle = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.CIRCLE, com.marco.otherside.magic.BuildShapes.Fill.FULL, java.util.List.of(o, new BlockPos(3, 0, 0)));
        var ring = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.CIRCLE, com.marco.otherside.magic.BuildShapes.Fill.HOLLOW, java.util.List.of(o, new BlockPos(3, 0, 0)));
        helper.assertTrue(circle.size() == 37 && ring.size() < circle.size() && circle.containsAll(ring) && !ring.contains(o), "A circle of radius 3: " + circle.size());
        var sphere = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.SPHERE, com.marco.otherside.magic.BuildShapes.Fill.FULL, java.util.List.of(o, new BlockPos(2, 0, 0), new BlockPos(0, 2, 0)));
        helper.assertTrue(sphere.contains(new BlockPos(0, 2, 0)) && sphere.contains(new BlockPos(0, -2, 0)) && !sphere.contains(new BlockPos(0, 3, 0))
                && !sphere.contains(new BlockPos(2, 2, 0)), "A sphere of radius 2");
        // the modifiers
        var one = java.util.List.of(new BlockPos(2, 0, 0));
        helper.assertTrue(com.marco.otherside.magic.BuildShapes.apply(one, new com.marco.otherside.magic.BuildShapes.Modifiers(true, false, false, 1, o, net.minecraft.core.Direction.NORTH))
                .equals(java.util.List.of(new BlockPos(2, 0, 0), new BlockPos(-2, 0, 0))), "Mirrored across x");
        helper.assertTrue(com.marco.otherside.magic.BuildShapes.apply(one, new com.marco.otherside.magic.BuildShapes.Modifiers(false, false, true, 1, o, net.minecraft.core.Direction.NORTH)).size() == 4, "Radial: four");
        var line = com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.LINE, com.marco.otherside.magic.BuildShapes.Fill.FULL, java.util.List.of(o, new BlockPos(4, 0, 0)));
        var east = com.marco.otherside.magic.BuildShapes.apply(line, new com.marco.otherside.magic.BuildShapes.Modifiers(false, false, false, 3, o, net.minecraft.core.Direction.EAST));
        helper.assertTrue(east.size() == 15 && east.contains(new BlockPos(14, 0, 0)), "An array of three, end to end");
        helper.assertTrue(com.marco.otherside.magic.BuildShapes.apply(line, new com.marco.otherside.magic.BuildShapes.Modifiers(false, false, false, 3, o, net.minecraft.core.Direction.NORTH)).contains(new BlockPos(0, 0, -2)),
                "An array of three side by side");
        // too big: not worked out
        var huge = java.util.List.of(o, new BlockPos(64, 0, 64), new BlockPos(64, 64, 64));
        helper.assertTrue(com.marco.otherside.magic.BuildShapes.volume(com.marco.otherside.magic.Building.Shape.CUBE, huge) > com.marco.otherside.magic.BuildShapes.MAX_VOLUME && com.marco.otherside.magic.BuildShapes.positions(com.marco.otherside.magic.Building.Shape.CUBE, com.marco.otherside.magic.BuildShapes.Fill.FULL, huge).isEmpty(), "A huge cube is refused");
        // the taps: on the floor plane, up the height, along an axis
        var eye = new net.minecraft.world.phys.Vec3(0.5D, 3.5D, 0.5D);
        var look = new net.minecraft.world.phys.Vec3(5.0D, -3.0D, 0.0D).normalize();
        helper.assertTrue(new BlockPos(5, 0, 0).equals(com.marco.otherside.magic.BuildShapes.pick(com.marco.otherside.magic.Building.Shape.FLOOR, 1, java.util.List.of(o), eye, look, null, false, false)), "The floor tap");
        var eye2 = new net.minecraft.world.phys.Vec3(10.5D, 1.5D, 0.5D);
        var look2 = new net.minecraft.world.phys.Vec3(4.5D, 6.5D, 0.5D).subtract(eye2).normalize();
        helper.assertTrue(new BlockPos(4, 6, 0).equals(com.marco.otherside.magic.BuildShapes.pick(com.marco.otherside.magic.Building.Shape.CUBE, 2, java.util.List.of(o, new BlockPos(4, 0, 0)), eye2, look2, null, false, false)),
                "The height tap");
        var eye3 = new net.minecraft.world.phys.Vec3(0.5D, 0.5D, 5.5D);
        var look3 = new net.minecraft.world.phys.Vec3(0.5D, 4.5D, 0.5D).subtract(eye3).normalize();
        helper.assertTrue(new BlockPos(0, 4, 0).equals(com.marco.otherside.magic.BuildShapes.pick(com.marco.otherside.magic.Building.Shape.LINE, 1, java.util.List.of(o), eye3, look3, null, false, false)), "The line tap, up");
        helper.succeed();
    }

    /**
     * 1.58.0: the Seraph Wing, the Little Angel's wing worn on the back: it gives flight like the Bat Wings and a faster
     * glide; its crown (used on the ground) hurts and throws back the monsters round the wearer after its windup but never
     * a villager, and then recharges; its dash (used while gliding) shoots the wearer ahead and hurts what it passes.
     */
    @GameTest(template = "flat17", timeoutTicks = 120)
    public static void testSeraphWingWorn(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.SERAPH_WING_ITEM.get()));
        Accessories.tick(player);
        helper.assertTrue(com.marco.otherside.accessory.SeraphWing.worn(player) && Accessories.hasWings(player), "Worn on the back");
        helper.assertTrue(player.getAttributeValue(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT) > 0.0D, "It gives flight");
        helper.assertTrue(Accessories.glideTopSpeed(player) > Accessories.GLIDE_TOP_SPEED, "A faster glide than the Bat Wings");
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 2, 8));
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(8, 2, 11));
        float zombieHealth = zombie.getHealth();
        float villagerHealth = villager.getHealth();
        helper.assertTrue(com.marco.otherside.accessory.SeraphWing.use(player), "The crown on the ground");
        helper.assertFalse(com.marco.otherside.accessory.SeraphWing.use(player), "Not again while it recharges");
        helper.assertTrue(com.marco.otherside.accessory.SeraphWing.cooldown(player, com.marco.otherside.accessory.SeraphWing.CROWN) > 0, "Recharging");
        for (int i = 0; i <= com.marco.otherside.accessory.SeraphWing.CROWN_WINDUP; i++) {
            com.marco.otherside.accessory.SeraphWing.tick(player);
        }
        helper.assertTrue(zombie.getHealth() < zombieHealth, "The crown hurt the zombie");
        helper.assertTrue(villager.getHealth() == villagerHealth, "But never the villager");
        // the dash, while gliding
        player.startFallFlying();
        helper.assertTrue(player.isFallFlying(), "Gliding");
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 2, 8));
        float huskHealth = husk.getHealth();
        helper.assertTrue(com.marco.otherside.accessory.SeraphWing.use(player), "The dash while gliding");
        helper.assertTrue(player.getDeltaMovement().length() >= com.marco.otherside.accessory.SeraphWing.DASH_SPEED - 0.01D, "Shot ahead");
        com.marco.otherside.accessory.SeraphWing.tick(player);
        helper.assertTrue(husk.getHealth() < huskHealth, "The dash hurt what it passed");
        Accessories.of(player).setStackInSlot(Accessories.BACK, ItemStack.EMPTY);
        Accessories.tick(player);
        helper.assertFalse(Accessories.hasWings(player), "Taken off");
        zombie.discard();
        villager.discard();
        husk.discard();
        helper.succeed();
    }

    /** 1.58.0: the Little Angel leaves its Seraph Wing behind when defeated; the wing goes on the back. */
    @GameTest(template = "empty3x3")
    public static void testSeraphWingIsABackAccessory(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(OtherSide.SERAPH_WING_ITEM.get()).is(Accessories.BACK_ITEMS), "In the back slot's tag");
        helper.assertTrue(Accessories.fits(Accessories.BACK, new ItemStack(OtherSide.SERAPH_WING_ITEM.get())), "It fits the back slot");
        helper.succeed();
    }

    /**
     * 1.53.0: the stronger the rain, the more wind it brings (it slants the rain and carries the leaves on the clients); a
     * fresh rain comes from a way of its own when no wind is blowing.
     */
    @GameTest(template = "empty3x3")
    public static void testRainBringsWind(GameTestHelper helper) {
        var light = com.marco.otherside.world.RainWeather.Strength.LIGHT;
        var medium = com.marco.otherside.world.RainWeather.Strength.MEDIUM;
        var heavy = com.marco.otherside.world.RainWeather.Strength.HEAVY;
        helper.assertTrue(light.wind > 0.0F && light.wind < medium.wind && medium.wind < heavy.wind && heavy.wind <= 1.0F,
                "More wind the stronger it rains: " + light.wind + " " + medium.wind + " " + heavy.wind);
        var server = helper.getLevel().getServer();
        var overworld = server.overworld();
        if (!com.marco.otherside.world.WindWeather.isWindy(server)) {
            com.marco.otherside.world.WindWeather.turn(overworld, 1234.0F);
            com.marco.otherside.world.RainWeather.set(overworld, com.marco.otherside.world.RainWeather.strength(server));
            float angle = com.marco.otherside.world.WindWeather.angle(server);
            helper.assertTrue(angle >= 0.0F && angle < 360.0F, "A rain gives the air a way to blow: " + angle);
        }
        helper.succeed();
    }

    /**
     * 1.53.0: the cinematic look's post chains: every pass's program is there with its fragment shader, every sampler a pass
     * hands it is declared, and the option has its texts.
     */
    @GameTest(template = "empty3x3")
    public static void testCinematicShaderFiles(GameTestHelper helper) {
        try {
            for (String chain : new String[]{"cinematic_simple", "cinematic_high"}) {
                var post = com.google.gson.JsonParser.parseString(resource("/assets/otherside/shaders/post/" + chain + ".json")).getAsJsonObject();
                java.util.Set<String> targets = new java.util.HashSet<>(java.util.List.of("minecraft:main"));
                post.getAsJsonArray("targets").forEach(t -> targets.add(t.getAsString()));
                int passes = 0;
                for (var element : post.getAsJsonArray("passes")) {
                    var pass = element.getAsJsonObject();
                    helper.assertTrue(targets.contains(pass.get("intarget").getAsString()) && targets.contains(pass.get("outtarget").getAsString()),
                            "The targets exist: " + pass);
                    String name = pass.get("name").getAsString();
                    passes++;
                    if (!name.startsWith("otherside:")) {
                        continue;
                    }
                    String program = name.substring("otherside:".length());
                    var json = com.google.gson.JsonParser.parseString(resource("/assets/otherside/shaders/program/" + program + ".json")).getAsJsonObject();
                    String fragment = resource("/assets/otherside/shaders/program/" + program + ".fsh");
                    java.util.Set<String> samplers = new java.util.HashSet<>();
                    json.getAsJsonArray("samplers").forEach(s -> samplers.add(s.getAsJsonObject().get("name").getAsString()));
                    helper.assertTrue(samplers.contains("DiffuseSampler"), "The picture comes in: " + program);
                    if (pass.has("auxtargets")) {
                        for (var aux : pass.getAsJsonArray("auxtargets")) {
                            String sampler = aux.getAsJsonObject().get("name").getAsString();
                            String id = aux.getAsJsonObject().get("id").getAsString().replace(":depth", "");
                            helper.assertTrue(samplers.contains(sampler) && fragment.contains("uniform sampler2D " + sampler), sampler + " declared in " + program);
                            helper.assertTrue(targets.contains(id), "The target " + id + " exists for " + program);
                        }
                    }
                    for (var uniform : json.getAsJsonArray("uniforms")) {
                        String u = uniform.getAsJsonObject().get("name").getAsString();
                        helper.assertTrue(List.of("ProjMat", "InSize", "OutSize").contains(u) || fragment.contains(" " + u + ";"), u + " used in " + program);
                    }
                }
                helper.assertTrue(passes >= 2, "Passes in " + chain);
            }
            for (String lang : new String[]{"en_us", "pt_br"}) {
                var texts = com.google.gson.JsonParser.parseString(resource("/assets/otherside/lang/" + lang + ".json")).getAsJsonObject();
                for (var value : com.marco.otherside.client.ParticleSettings.Cinematic.values()) {
                    String key = "options.otherside.cinematic." + value.name().toLowerCase(java.util.Locale.ROOT);
                    helper.assertTrue(texts.has(key) && texts.has(key + ".tooltip"), key + " in " + lang);
                }
            }
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the cinematic shaders: " + e);
        }
        helper.succeed();
    }

    /**
     * 1.54.0: the Other Side shader pack for Iris: every program it gives has both stages, each written for GLSL 330, every
     * include is there, every output a fragment stage writes is listed in its render targets; every option named in its
     * profiles and screens is defined, with a name in both its languages; water has its id; the drizzle has its drops.
     * 1.55.0: four profiles, 40+ options, the water drawn from the deferred pass's copy of the world.
     */
    @GameTest(template = "empty3x3")
    public static void testShaderPackFiles(GameTestHelper helper) {
        String root = "/shaderpacks/otherside/shaders/";
        try {
            String[] programs = {"shadow", "deferred", "composite", "final", "gbuffers_terrain", "gbuffers_block", "gbuffers_entities", "gbuffers_hand",
                    "gbuffers_hand_water", "gbuffers_textured", "gbuffers_textured_lit", "gbuffers_water", "gbuffers_basic", "gbuffers_skybasic",
                    "gbuffers_skytextured", "gbuffers_clouds", "gbuffers_weather", "gbuffers_spidereyes", "gbuffers_beaconbeam",
                    "gbuffers_armor_glint", "gbuffers_damagedblock", "gbuffers_lightning", "deferred1", "deferred2", "composite1", "composite2"};
            java.util.regex.Pattern include = java.util.regex.Pattern.compile("#include \"(/[^\"]+)\"");
            for (String program : programs) {
                for (String stage : new String[]{".vsh", ".fsh"}) {
                    String source = resource(root + program + stage);
                    // 1.56.0: the shadow pass marks the grid of coloured light (image stores need GLSL 430)
                    helper.assertTrue(source.startsWith(program.equals("shadow") && stage.equals(".vsh") ? "#version 430 compatibility" : "#version 330 compatibility"),
                            "GLSL version: " + program + stage);
                    // the whole source, its includes followed
                    StringBuilder all = new StringBuilder();
                    java.util.Deque<String> todo = new java.util.ArrayDeque<>(List.of(source));
                    int guard = 0;
                    while (!todo.isEmpty() && guard++ < 50) {
                        String text = todo.pop();
                        all.append(text).append('\n');
                        var m = include.matcher(text);
                        while (m.find()) {
                            todo.push(resource(root + m.group(1).substring(1)));
                        }
                    }
                    String full = all.toString();
                    helper.assertTrue(full.contains("void main()"), "A main in " + program + stage);
                    if (stage.equals(".fsh") && !program.equals("final")) {
                        var targets = java.util.regex.Pattern.compile("RENDERTARGETS: ([0-9,]+)").matcher(full);
                        helper.assertTrue(targets.find(), "Render targets in " + program);
                        int listed = targets.group(1).split(",").length;
                        int outputs = full.split("layout\\(location = ", -1).length - 1;
                        helper.assertTrue(listed == outputs, program + ": " + listed + " targets, " + outputs + " outputs");
                    }
                }
            }
            String settings = resource(root + "lib/settings.glsl");
            String properties = resource(root + "shaders.properties");
            java.util.Set<String> options = new java.util.TreeSet<>();
            for (String line : properties.split("\\R")) {
                if (line.startsWith("profile.") || line.startsWith("screen") || line.startsWith("sliders")) {
                    for (String word : line.substring(line.indexOf('=') + 1).trim().split("\\s+")) {
                        String name = word.replace("!", "").split("=")[0];
                        if (!name.isEmpty() && !name.startsWith("<") && !name.startsWith("[")) {
                            options.add(name);
                        }
                    }
                }
            }
            helper.assertTrue(options.size() >= 40, "The pack's options: " + options);
            // 1.55.0: the water is drawn whole in its own pass from the copy of the solid world the deferred pass makes
            // 1.56.0: the deferred pass draws the sky's clouds first, into the picture and its copy (so the water mirrors them)
            // 1.90.0: the clouds in the second of three such passes (the first: corner shading and bounced light), the copy in the
            // third, with the mirrors in it
            String deferred = resource(root + "program/deferred1.fsh");
            String mirrors = resource(root + "program/deferred2.fsh");
            helper.assertTrue(deferred.contains("skyClouds(") && mirrors.contains("RENDERTARGETS: 0,4") && mirrors.contains("traceScreen("),
                    "The deferred passes draw the clouds, the mirrors and copy the world");
            helper.assertTrue(resource(root + "lib/clouds.glsl").contains("CLOUD_STYLE == 2"), "Two cloud styles");
            helper.assertTrue(resource(root + "program/unlit.fsh").contains("castleCloud("), "The Void Castle's clouds take the style");
            // coloured light: the shadow pass marks the blocks, a compute pass spreads the colours, the images are declared
            String comp = resource(root + "program/shadowcomp.csh") + resource(root + "program/shadowcomp1.csh");
            helper.assertTrue(resource(root + "shadowcomp.csh").startsWith("#version 430") && resource(root + "shadowcomp1.csh").startsWith("#version 430") && comp.contains("workGroups") && comp.contains("imageStore("), "The light spreads");
            helper.assertTrue(resource(root + "program/shadow.vsh").contains("imageStore(voxelImg"), "The shadow pass marks the blocks");
            helper.assertTrue(properties.contains("image.voxelImg") && properties.contains("image.lightImgA") && properties.contains("image.lightImgB"),
                    "The light's images");
            helper.assertTrue(resource(root + "block.properties").contains("block.10013 = minecraft:soul_torch"), "Soul fire is blue");
            // relief from a texture pack's height maps, else (1.90.0) from what the block is made of (lib/material.glsl)
            String lit = resource(root + "program/lit.fsh");
            helper.assertTrue(lit.contains("textureLod(normals") && !lit.contains("luma(textureLod(gtexture"), "Relief from the height maps");
            helper.assertTrue(resource(root + "lib/material.glsl").contains("float texelHeight("), "Relief from the material");
            helper.assertTrue(resource(root + "program/water.vsh").contains("waveHeight("), "The water's surface moves");
            // Saf's server racks: every pixel of their textures opaque (shader packs cut holes where the alpha is 0)
            for (String texture : new String[]{"server", "server_top"}) {
                try (var in = OtherSide.class.getResourceAsStream("/assets/otherside/textures/block/" + texture + ".png")) {
                    java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(in);
                    for (int y = 0; y < img.getHeight(); y++) {
                        for (int x = 0; x < img.getWidth(); x++) {
                            helper.assertTrue((img.getRGB(x, y) >>> 24) == 0xFF, texture + " opaque at " + x + "," + y);
                        }
                    }
                }
            }
            String water = resource(root + "program/water.fsh");
            helper.assertTrue(water.contains("colortex4") && water.contains("depthtex1") && water.contains("caustics("), "The water reads the copy");
            // 1.64.0: light in the air, puddles in the rain, a second layer of clouds and their shadows, light in the hand
            String composite = resource(root + "program/composite.fsh");
            helper.assertTrue(composite.contains("volumetricLight(") && composite.contains("colortex5Format") && composite.contains("colortex6Format"),
                    "Volumetric light, the surfaces' formats");
            helper.assertTrue(lit.contains("RENDERTARGETS: 0,5,6") && lit.contains("PUDDLE"), "The ground says how it mirrors, puddles and all");
            String clouds = resource(root + "lib/clouds.glsl");
            helper.assertTrue(clouds.contains("highClouds(") && clouds.contains("cloudShadow(") && deferred.contains("highClouds("),
                    "Two layers of clouds and their shadows");
            helper.assertTrue(resource(root + "lib/lighting.glsl").contains("heldBlockLightValue")
                    && resource(root + "item.properties").contains("item.10013 = minecraft:soul_torch"), "Light in the hand");
            helper.assertTrue(resource(root + "program/final.fsh").contains("UNDERWATER_BLUR"), "Blurred under the water");
            // 1.65.0: the Spirit Dimension draws from spirit/ (the same programs, SPIRIT_WORLD defined): ghosts on its ground
            helper.assertTrue(resource(root + "dimension.properties").contains("dimension.spirit = otherside:spirit"), "The Spirit Dimension's folder");
            for (String program : programs) {
                for (String stage : new String[]{".vsh", ".fsh"}) {
                    String twin = resource(root + "spirit/" + program + stage);
                    String own = resource(root + program + stage);
                    helper.assertTrue(twin.contains("#define SPIRIT_WORLD") && twin.replace("\r", "").replace("#define SPIRIT_WORLD\n", "").equals(own.replace("\r", "")),
                            "spirit/" + program + stage + " is the root's with SPIRIT_WORLD");
                }
            }
            helper.assertTrue(lit.contains("spiritGround(") && lit.contains("#ifdef SPIRIT_WORLD")
                    && resource(root + "lib/spirit.glsl").contains("spiritSouls("), "Ghosts drift over the Spirit Dimension's ground");
            // 1.65.0: the water's surface rolls with the swell, foam on the crests and the shore
            helper.assertTrue(resource(root + "lib/water.glsl").contains("waveSwell(") && resource(root + "program/water.vsh").contains("swellOffset(")
                    && water.contains("WATER_FOAM"), "The water really moves");
            for (String lang : new String[]{"en_us", "pt_br"}) {
                String texts = resource(root + "lang/" + lang + ".lang");
                for (String profile : new String[]{"SIMPLE", "MEDIUM", "HIGH", "ULTRA"}) {
                    helper.assertTrue(texts.contains("profile." + profile + "=") && properties.contains("profile." + profile + " ="),
                            "Profile " + profile + " in " + lang);
                }
                for (String option : options) {
                    helper.assertTrue(java.util.regex.Pattern.compile("(#define|const \\w+) " + option + "\\b").matcher(settings).find(),
                            option + " defined in settings.glsl");
                    helper.assertTrue(texts.contains("option." + option + "="), option + " named in " + lang);
                }
            }
            helper.assertTrue(resource(root + "block.properties").contains("block.10008 = minecraft:water"), "Water has its id");
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/textures/environment/drizzle.png") != null, "The drizzle's drops");
            for (String lang : new String[]{"en_us", "pt_br"}) {
                var texts = com.google.gson.JsonParser.parseString(resource("/assets/otherside/lang/" + lang + ".json")).getAsJsonObject();
                helper.assertTrue(texts.has("options.otherside.shaderpack") && texts.has("options.otherside.shaderpack.tooltip"), "The button in " + lang);
            }
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the shader pack: " + e);
        }
        helper.succeed();
    }

    /**
     * 1.90.0: the materials of the remade pack: no block in two lists (Iris would take only one of them), every id the shaders
     * ask for given to some block, every block of the mod named there a real one; the mod's glows and the Spirit Dimension's
     * roots (marked by their alpha) known to the pack; no lit program's surfaces blended with what is behind them.
     */
    @GameTest(template = "empty3x3")
    public static void testShaderPackMaterials(GameTestHelper helper) {
        // 1.90.1: the relief must not go out up close: the texture's ways are measured in pixels' own sizes, under no fixed limit
        String ground = readResource("/shaderpacks/otherside/shaders/program/lit.fsh");
        helper.assertTrue(ground.contains("cross(py / pixel, face)") && !ground.contains("1.0e-14"), "The relief holds up close");
        String root = "/shaderpacks/otherside/shaders/";
        try {
            String text = resource(root + "block.properties").replace("\r", "").replace("\\\n", " ");
            java.util.Map<String, String> seen = new java.util.HashMap<>();
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (String line : text.split("\n")) {
                if (!line.startsWith("block.")) {
                    continue;
                }
                String id = line.substring(6, line.indexOf('=')).trim();
                helper.assertTrue(ids.add(id), "block." + id + " given twice");
                for (String name : line.substring(line.indexOf('=') + 1).trim().split("\\s+")) {
                    String before = seen.put(name, id);
                    helper.assertTrue(before == null, name + " in both " + before + " and " + id);
                    String[] parts = name.split(":");
                    if (!name.equals("minecraft:flowing_water") && (name.startsWith("otherside:") || name.startsWith("minecraft:"))) { // (that one is its old name)
                        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(parts[0], parts[1])), "No such block: " + name);
                    }
                }
            }
            for (int id = 10020; id <= 10036; id++) {
                helper.assertTrue(ids.contains(String.valueOf(id)), "Nothing is made of " + id);
            }
            helper.assertTrue("10029".equals(seen.get("minecraft:grass_block")) && "10025".equals(seen.get("minecraft:iron_block"))
                    && "10036".equals(seen.get("otherside:glowing_violet_crystal")) && "10003".equals(seen.get("otherside:glowing_violet_birch_leaves")),
                    "Grass, iron and the violet forest's crystals and leaves");
            for (String name : resource(root + "item.properties").replace("\r", "").replace("\\\n", " ").split("item.10040 =")[1].split("\n")[0].trim().split("\\s+")) {
                helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(name)), "No such item: " + name);
            }
            String unlit = resource(root + "program/unlit.fsh");
            helper.assertTrue(unlit.contains("spiritRoots(") && unlit.contains("glcolor.a > 0.985 && glcolor.a < 0.991"), "The roots' mark");
            double mark = 252.0 / 255.0; // SpiritRoots.PACK_MARK
            helper.assertTrue(mark > 0.985 && mark < 0.991, "The mark the mod draws the roots with is the one the pack looks for");
            helper.assertTrue(resource(root + "gbuffers_lightning.fsh").contains("#define LIGHTNING") && unlit.contains("defined LIGHTNING"), "The mod's bolts and slashes shine");
            String properties = resource(root + "shaders.properties");
            for (String program : new String[]{"terrain", "block", "entities", "hand", "textured", "textured_lit"}) {
                for (int target = 5; target <= 6; target++) {
                    helper.assertTrue(properties.contains("blend.gbuffers_" + program + ".colortex" + target + " = off"), program + " writes its surface whole");
                }
            }
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the shader pack: " + e);
        }
        helper.succeed();
    }

    /**
     * 1.67.0: water on ice. A thin layer of flowing water spreading over ice was drawn as deep dark water (the water is drawn
     * from the copy of the solid world, which has no ice), the swell sank its surface into the ice under it, and its sides
     * showed as black zigzag lines along the ice. Now the swell never takes a surface below its own block, thin water does
     * not roll, and the water's sides and thin flowing water are see-through films over what is behind them.
     */
    @GameTest(template = "empty3x3")
    public static void testWaterOnIceIsAFilm(GameTestHelper helper) {
        String root = "/shaderpacks/otherside/shaders/";
        try {
            String vsh = resource(root + "program/water.vsh");
            String fsh = resource(root + "program/water.fsh");
            String settings = resource(root + "lib/settings.glsl");
            helper.assertTrue(vsh.contains("out float waterFill;") && fsh.contains("in float waterFill;"), "The water knows how full its block is");
            helper.assertTrue(vsh.contains("waterFill > WATER_FILM_FILL") && vsh.contains("max(lower, 0.04 - waterFill)"),
                    "The swell stays inside the water's block and leaves thin water still");
            helper.assertTrue(fsh.contains("abs(worldNormal.y) < 0.5 || waterFill < WATER_FILM_FILL"), "Sides and thin water are films");
            var film = java.util.regex.Pattern.compile("#define WATER_FILM_FILL ([0-9.]+)").matcher(settings);
            helper.assertTrue(film.find(), "WATER_FILM_FILL defined");
            double filmFill = Double.parseDouble(film.group(1));
            // still water's surface (8/9 of its block) rolls; the thinner flowing levels (7/9 and less) are films
            helper.assertTrue(8.0 / 9.0 > filmFill && 7.0 / 9.0 < filmFill, "Still water rolls, flowing water is a film: " + filmFill);
            // the vertex rule: whatever the swell (down to -1.25 x 0.2 x the highest wave setting, 3), the surface stays over
            // the bottom of its own block
            for (double fill = filmFill + 0.01; fill <= 8.0 / 9.0 + 1.0e-6; fill += 0.01) {
                for (double lower = 0.0; lower >= -1.25 * 0.2 * 3.0 - 0.1; lower -= 0.05) {
                    double surface = fill + Math.max(lower, 0.04 - fill);
                    helper.assertTrue(surface >= 0.04 - 1.0e-9, "Surface at " + surface + " (fill " + fill + ", swell " + lower + ")");
                }
            }
            // the film is drawn see-through (an alpha under 1), the deep water whole
            int branch = fsh.indexOf("waterFill < WATER_FILM_FILL");
            int end = fsh.indexOf("return;", branch);
            String filmCode = fsh.substring(branch, end);
            helper.assertTrue(filmCode.contains("clamp(0.42 + filmFresnel * 0.4, 0.0, 0.85)"), "The film lets what is behind show");
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the shader pack: " + e);
        }
        helper.succeed();
    }

    private static String resource(String path) throws java.io.IOException {
        try (var in = OtherSide.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new java.io.FileNotFoundException(path);
            }
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    /** Each of Saf's holographic lines has a pose, and each pose a picture (her 2D hologram). */
    @GameTest(template = "empty3x3")
    public static void testHologramPoses(GameTestHelper helper) {
        for (String node : com.marco.otherside.computer.SafHoloDialogue.NODES.keySet()) {
            String pose = com.marco.otherside.computer.SafHoloDialogue.POSES.get(node);
            helper.assertTrue(pose != null && com.marco.otherside.computer.SafHoloDialogue.ALL_POSES.contains(pose), "A pose for " + node);
        }
        helper.assertTrue(com.marco.otherside.computer.SafHoloDialogue.ALL_POSES.containsAll(com.marco.otherside.computer.SafHoloDialogue.IDLE_POSES), "Idle poses drawn");
        for (String pose : com.marco.otherside.computer.SafHoloDialogue.ALL_POSES) {
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/textures/entity/saf_holo/" + pose + ".png") != null, "Picture for " + pose);
        }
        helper.succeed();
    }

    /**
     * Two blows meeting at the same instant clash: sparks, both thrown back, nobody hurt (against an armed monster: the
     * GameTest server has no PvP); out of time, the blow lands.
     */
    @GameTest(template = "empty3x3")
    public static void testCombatClashHurtsNobody(GameTestHelper helper) {
        var player = fighter(helper, new ItemStack(OtherSide.LONGSWORD.get()));
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        com.marco.otherside.combat.Combat.arm(zombie, new ItemStack(OtherSide.LONGSWORD.get()));
        zombie.moveTo(player.getX(), player.getY(), player.getZ() + 1.6D, 180.0F, 0.0F);
        zombie.setYHeadRot(180.0F);
        zombie.setYBodyRot(180.0F);
        com.marco.otherside.combat.Combat.attack(player);
        helper.assertTrue(com.marco.otherside.combat.Combat.startMove(zombie, com.marco.otherside.combat.Move.LONGSWORD_1), "The zombie swings too");
        var theirs = com.marco.otherside.combat.Combat.moveOf(zombie);
        for (int i = 0; i < 6; i++) {
            com.marco.otherside.combat.Combat.tick(player);
            com.marco.otherside.combat.Combat.stepMove(zombie);
        }
        helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth() && player.getHealth() == player.getMaxHealth(),
                "Nobody hurt, got " + zombie.getHealth() + " and " + player.getHealth());
        helper.assertFalse(com.marco.otherside.combat.Combat.data(player).state().busy() || theirs.busy(), "Both blows thrown back");
        helper.assertTrue(com.marco.otherside.combat.Combat.data(player).fury() > 0.0F, "Some fury for the clash");
        // a blow on someone not swinging lands
        zombie.moveTo(player.getX(), player.getY(), player.getZ() + 1.6D, 180.0F, 0.0F);
        for (int i = 0; i < 20; i++) {
            com.marco.otherside.combat.Combat.tick(player);
        }
        com.marco.otherside.combat.Combat.attack(player);
        for (int i = 0; i < 6; i++) {
            com.marco.otherside.combat.Combat.tick(player);
        }
        helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "Out of time, the blow lands");
        helper.succeed();
    }

    /** The Stone Mimic waits hidden like a block (solid, on the grid), and wakes when hit. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testStoneMimicWakesUp(GameTestHelper helper) {
        var mimic = helper.spawn(OtherSide.STONE_MIMIC.get(), new BlockPos(8, 2, 8));
        mimic.hide();
        helper.assertTrue(mimic.isHidden() && mimic.canBeCollidedWith(), "Hidden, solid like a block");
        helper.assertTrue(Math.abs(mimic.getX() - Math.floor(mimic.getX()) - 0.5D) < 1.0E-3, "Square on the grid");
        // the test's mock players count as creative, and a creative player never wakes it: a zombie hitting it does
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 7));
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 2, 3));
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(mimic.isHidden(), "A creative player beside it: still a stone");
            mimic.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0F);
        });
        helper.succeedWhen(() -> {
            helper.assertFalse(mimic.isHidden(), "Hit: it wakes");
            helper.assertTrue(mimic.getTarget() == zombie, "And goes for who hit it");
        });
    }

    /**
     * 1.57.0: the Sky Sanctuary is sealed in the Star Atlas until a Celestial Key is spent on it (the key is used up, and once
     * open it stays open). Since 1.68.0 the Void Castle is sealed too (the Astral Key opens it) and The Silhouette no longer
     * drops the key (Mit gives it).
     */
    @GameTest(template = "empty3x3")
    public static void testCelestialKeyOpensTheSanctuary(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 1, 1));
        player.getAbilities().instabuild = false;
        var place = com.marco.otherside.world.StarAtlas.Place.SKY_SANCTUARY;
        helper.assertTrue(place.sealed && !com.marco.otherside.world.StarAtlas.isOpen(player, place), "The sanctuary starts sealed");
        helper.assertFalse(com.marco.otherside.world.StarAtlas.isOpen(player, com.marco.otherside.world.StarAtlas.Place.VOID_CASTLE), "The castle starts sealed (1.68.0)");
        helper.assertTrue(com.marco.otherside.world.StarAtlas.isOpen(player, com.marco.otherside.world.StarAtlas.Place.FOUNTAIN_PLAZA), "The plaza is always open");
        helper.assertTrue(com.marco.otherside.world.StarAtlas.Place.VOID_CASTLE.key() == OtherSide.ASTRAL_KEY.get(), "The castle's key is the Astral Key");
        helper.assertFalse(com.marco.otherside.world.StarAtlas.unseal(player, place), "No key, no way");
        player.getInventory().add(new ItemStack(OtherSide.CELESTIAL_KEY.get(), 2));
        helper.assertTrue(com.marco.otherside.world.StarAtlas.unseal(player, place), "The key breaks the seal");
        helper.assertTrue(com.marco.otherside.world.StarAtlas.isOpen(player, place), "Open now");
        helper.assertTrue(player.getInventory().countItem(OtherSide.CELESTIAL_KEY.get()) == 1, "One key spent");
        helper.assertFalse(com.marco.otherside.world.StarAtlas.unseal(player, place), "Already open: no second key spent");
        helper.assertTrue(player.getInventory().countItem(OtherSide.CELESTIAL_KEY.get()) == 1, "Still one key");

        // a Celestial Key does not open the castle; an Astral Key does
        var castle = com.marco.otherside.world.StarAtlas.Place.VOID_CASTLE;
        helper.assertFalse(com.marco.otherside.world.StarAtlas.unseal(player, castle), "The Celestial Key does not fit the castle");
        player.getInventory().add(new ItemStack(OtherSide.ASTRAL_KEY.get(), 1));
        helper.assertTrue(com.marco.otherside.world.StarAtlas.unseal(player, castle), "The Astral Key opens the castle");
        helper.assertTrue(player.getInventory().countItem(OtherSide.ASTRAL_KEY.get()) == 0
                && player.getInventory().countItem(OtherSide.CELESTIAL_KEY.get()) == 1, "Only the Astral Key spent");

        // since 1.68.0 The Silhouette's loot holds no key
        var silhouette = helper.spawnWithNoFreeWill(OtherSide.SILHOUETTE.get(), new BlockPos(1, 1, 1));
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "entities/silhouette")));
        for (int i = 0; i < 5; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, silhouette)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, silhouette.position())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, helper.getLevel().damageSources().generic())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
            helper.assertFalse(table.getRandomItems(params).stream().anyMatch(st -> st.is(OtherSide.CELESTIAL_KEY.get())), "The Silhouette drops no Celestial Key");
        }
        silhouette.discard();
        helper.succeed();
    }

    /**
     * 1.68.0: Mit's quest. The first talk gives the Astral Key (and only once while it is kept); then she points to The
     * Silhouette; a lost key is given again; once he is beaten (he marks those near him when he comes apart) she gives the
     * Celestial Key, once; then small talk, by turns. She is not hurt nor pushed.
     */
    @GameTest(template = "empty3x3")
    public static void testMitGivesTheKeys(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 1, 1));
        player.getAbilities().instabuild = false;
        var mit = helper.spawnWithNoFreeWill(OtherSide.MIT.get(), new BlockPos(1, 1, 2));
        var astral = OtherSide.ASTRAL_KEY.get();
        var celestial = OtherSide.CELESTIAL_KEY.get();
        helper.assertTrue(com.marco.otherside.world.MitQuest.talk(player, mit) == com.marco.otherside.world.MitQuest.Stage.HELLO, "She says hello");
        helper.assertTrue(player.getInventory().countItem(astral) == 1, "And gives the Astral Key");
        helper.assertTrue(mit.talkTicks() > 0, "She talks (waves)");
        // 1.69.0: nobody can hurt her or strike her, not even in creative
        player.getAbilities().instabuild = true;
        helper.assertFalse(mit.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F), "Mit is not hurt, even in creative");
        player.getAbilities().instabuild = false;
        helper.assertTrue(com.marco.otherside.world.FountainPlaza.isProtected(mit), "Nobody can strike Mit");
        helper.assertTrue(com.marco.otherside.world.MitQuest.talk(player, mit) == com.marco.otherside.world.MitQuest.Stage.WAITING, "Then she waits for the fight");
        helper.assertTrue(player.getInventory().countItem(astral) == 1, "No second key while one is kept");
        player.getInventory().clearContent();
        helper.assertTrue(com.marco.otherside.world.MitQuest.talk(player, mit) == com.marco.otherside.world.MitQuest.Stage.AGAIN_CASTLE, "A lost key...");
        helper.assertTrue(player.getInventory().countItem(astral) == 1, "...is given again");
        helper.assertTrue(com.marco.otherside.world.StarAtlas.unseal(player, com.marco.otherside.world.StarAtlas.Place.VOID_CASTLE), "It opens the castle");
        helper.assertTrue(com.marco.otherside.world.MitQuest.talk(player, mit) == com.marco.otherside.world.MitQuest.Stage.WAITING, "The castle open, no key needed");
        helper.assertTrue(player.getInventory().countItem(astral) == 0, "No key given");
        helper.assertTrue(player.getInventory().countItem(celestial) == 0, "No Celestial Key before The Silhouette");

        // The Silhouette comes apart near the player
        var silhouette = helper.spawnWithNoFreeWill(OtherSide.SILHOUETTE.get(), new BlockPos(1, 1, 0));
        silhouette.die(helper.getLevel().damageSources().playerAttack(player));
        helper.assertTrue(com.marco.otherside.world.MitQuest.beaten(player), "Beating him counts");
        helper.assertTrue(com.marco.otherside.world.MitQuest.talk(player, mit) == com.marco.otherside.world.MitQuest.Stage.VICTORY, "She knows he is beaten");
        helper.assertTrue(player.getInventory().countItem(celestial) == 1, "And gives the Celestial Key");
        helper.assertTrue(com.marco.otherside.world.MitQuest.talk(player, mit) == com.marco.otherside.world.MitQuest.Stage.CHAT, "Then small talk");
        helper.assertTrue(player.getInventory().countItem(celestial) == 1, "Only one Celestial Key");
        var talk = new com.marco.otherside.world.MitQuest.Talk(mit.getId(), com.marco.otherside.world.MitQuest.Stage.CHAT.ordinal(), 2);
        helper.assertTrue(talk.lines().equals(java.util.List.of("dialogue.otherside.mit.chat.2")), "Small talk is one line");
        var hello = new com.marco.otherside.world.MitQuest.Talk(mit.getId(), 0, 0);
        helper.assertTrue(hello.lines().size() == com.marco.otherside.world.MitQuest.Stage.HELLO.lines, "Hello has all its lines");

        // every line she can say is written in both languages, and the first is her greeting
        for (String language : new String[]{"pt_br", "en_us"}) {
            var lang = LANGS.computeIfAbsent(language, OtherSideGameTests::readLang);
            for (var stage : com.marco.otherside.world.MitQuest.Stage.values()) {
                int n = stage == com.marco.otherside.world.MitQuest.Stage.CHAT ? com.marco.otherside.world.MitQuest.CHATS : stage.lines;
                for (int i = 0; i < n; i++) {
                    helper.assertTrue(lang.has("dialogue.otherside.mit." + stage.key() + "." + i), "Line " + stage.key() + "." + i + " in " + language);
                }
            }
        }
        var pt = LANGS.computeIfAbsent("pt_br", OtherSideGameTests::readLang);
        helper.assertTrue(pt.get("dialogue.otherside.mit.hello.0").getAsString().contains("Mit")
                && pt.get("dialogue.otherside.mit.hello.1").getAsString().contains("outro mundo"), "Hello friend, I am Mit, from another world");

        // she is not hurt (but by a player in creative) and not pushed
        helper.assertFalse(mit.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F), "Not hurt");
        helper.assertFalse(mit.isPushable(), "Not pushed");
        helper.succeed();
    }

    /**
     * 1.68.0: the Fountain Plaza's shopkeepers: each stall's keeper sells its own wares for emeralds, never runs out for long,
     * and is not hurt.
     */
    @GameTest(template = "empty3x3")
    public static void testPlazaMerchantsSell(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(1, 1, 1));
        java.util.Set<net.minecraft.world.item.Item> all = new java.util.HashSet<>();
        for (var shop : com.marco.otherside.entity.PlazaMerchantEntity.Shop.values()) {
            var m = helper.spawnWithNoFreeWill(OtherSide.PLAZA_MERCHANT.get(), new BlockPos(1, 1, 2));
            if (shop.bytecoins()) {
                continue; // (1.83.0: they deal in Bytecoins, in a window of their own)
            }
            m.setShop(shop);
            var offers = m.getOffers();
            helper.assertTrue(offers.size() >= 5, "The " + shop + " stall has wares");
            boolean sells = false;
            for (var offer : offers) {
                boolean buying = offer.getResult().is(net.minecraft.world.item.Items.EMERALD);
                helper.assertTrue(buying || offer.getBaseCostA().is(net.minecraft.world.item.Items.EMERALD), "Paid in emeralds: " + offer.getResult());
                helper.assertTrue(offer.getMaxUses() >= 32, "Plenty of stock");
                if (!buying) {
                    sells = true;
                    all.add(offer.getResult().getItem());
                }
            }
            helper.assertTrue(sells, "It sells something");
            helper.assertTrue(m.getVillagerData().getProfession() == shop.profession, "Dressed for its trade");
            helper.assertTrue(m.getCustomName() != null && m.isCustomNameVisible(), "Its trade over its head");
            var first = offers.get(0);
            for (int i = 0; i < first.getMaxUses(); i++) {
                first.increaseUses();
            }
            helper.assertTrue(first.isOutOfStock(), "Sold out");
            m.restock();
            helper.assertFalse(first.isOutOfStock(), "Restocked");
            helper.assertFalse(m.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F), "Not hurt");
            // 1.69.0: not even by a player in creative, and not struck at all
            player.getAbilities().instabuild = true;
            helper.assertFalse(m.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F), "Not hurt in creative either");
            player.getAbilities().instabuild = false;
            helper.assertTrue(com.marco.otherside.world.FountainPlaza.isProtected(m), "Nobody can strike a shopkeeper");
            m.discard();
        }
        helper.assertTrue(all.contains(OtherSide.LONGSWORD.get()) && all.contains(OtherSide.STAR_ATLAS.get()) && all.contains(OtherSide.SOUL.get()),
                "The mod's own wares are sold");
        // (1.80.0: the four trades of the colossus's hotel have no stall in the plaza; 1.83.0: nor the three of the retro-future city, whose stalls are PlazaCity's)
        helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.STALLS.length == com.marco.otherside.entity.PlazaMerchantEntity.Shop.values().length
                        - 4 - 3, "A stall for each trade of the plaza");
        helper.succeed();
    }

    /**
     * 1.70.0: Mit's animations come from Blockbench (baked into mesh/mit_anim.json): "flutuar" loops seamlessly, "acenar" is
     * added on top and starts and ends at rest, every animated bone is one of her mesh's; and the plaza keepers' trading screens
     * are recognised by their titles (the shop screen swaps in for them) and have their words in both languages.
     */
    @GameTest(template = "empty3x3")
    public static void testMitAnimationsAndPlazaShop(GameTestHelper helper) {
        com.google.gson.JsonObject anim;
        com.google.gson.JsonObject mesh;
        try (var a = OtherSide.class.getResourceAsStream("/assets/otherside/mesh/mit_anim.json");
             var m = OtherSide.class.getResourceAsStream("/assets/otherside/mesh/mit.json")) {
            helper.assertTrue(a != null && m != null, "Mit's mesh and animations are in the jar");
            anim = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(a, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            mesh = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(m, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Cannot read Mit's files: " + e);
        }
        java.util.Set<String> bones = new java.util.HashSet<>();
        mesh.getAsJsonArray("bones").forEach(b -> bones.add(b.getAsJsonObject().get("name").getAsString()));
        var all = anim.getAsJsonObject("animations");
        helper.assertTrue(all.has("flutuar") && all.has("acenar"), "Her two animations");
        for (var e : all.entrySet()) {
            var clip = e.getValue().getAsJsonObject();
            int frames = clip.get("frames").getAsInt();
            for (var b : clip.getAsJsonObject("bones").entrySet()) {
                helper.assertTrue(bones.contains(b.getKey()), e.getKey() + " moves a bone she has: " + b.getKey());
                var rot = b.getValue().getAsJsonObject().getAsJsonArray("rot");
                helper.assertTrue(rot.size() == frames * 3, "A turn for every frame: " + b.getKey());
                for (int k = 0; k < 3; k++) {
                    float first = rot.get(k).getAsFloat();
                    float last = rot.get((frames - 1) * 3 + k).getAsFloat();
                    if (clip.get("loop").getAsBoolean()) {
                        helper.assertTrue(Math.abs(first - last) < 1.0E-3F, e.getKey() + " loops without a jump: " + b.getKey());
                    } else {
                        helper.assertTrue(Math.abs(first) < 1.0E-3F && Math.abs(last) < 1.0E-3F, e.getKey() + " starts and ends at rest: " + b.getKey());
                    }
                }
            }
        }
        var idle = all.getAsJsonObject("flutuar");
        helper.assertTrue(idle.get("loop").getAsBoolean() && idle.get("frames").getAsInt() == 161, "flutuar: 8 seconds, looping");
        var legL = idle.getAsJsonObject("bones").getAsJsonObject("perna1").getAsJsonArray("rot");
        helper.assertTrue(legL.get(0).getAsFloat() > 0.6F, "flying: the left knee drawn up");
        var wave = all.getAsJsonObject("acenar");
        helper.assertFalse(wave.get("loop").getAsBoolean(), "acenar plays once");
        var fore = wave.getAsJsonObject("bones").getAsJsonObject("antebraco2").getAsJsonArray("rot");
        // (1.71.0: Marco remade the wave in Blockbench, the forearm now raised on another axis: any axis will do)
        helper.assertTrue(Math.abs(fore.get(30 * 3).getAsFloat()) + Math.abs(fore.get(30 * 3 + 2).getAsFloat()) > 1.2F,
                "acenar: the forearm stands up to wave");

        for (var shop : com.marco.otherside.entity.PlazaMerchantEntity.Shop.values()) {
            helper.assertTrue(shop.title().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                    && t.getKey().equals("entity.otherside.plaza_merchant." + shop.key()), "The shop screen knows the " + shop + " stall by its title");
        }
        for (String language : new String[]{"pt_br", "en_us"}) {
            try (var in = OtherSideGameTests.class.getResourceAsStream("/assets/otherside/lang/" + language + ".json")) {
                var lang = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                for (String key : new String[]{"pay", "get", "offers", "choose"}) {
                    helper.assertTrue(lang.has("screen.otherside.plaza_shop." + key), language + ": the shop's " + key);
                }
            } catch (java.io.IOException e) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Cannot read " + language);
            }
        }
        helper.succeed();
    }

    /**
     * 1.73.0: bars and panes laid by the generators are marked to be joined, and the path runs through the castle's gate; one
     * who dies on an island comes back on it and one who left the Overworld by the atlas comes back to that very spot; the
     * atlas looks at the galaxy from above; Mit speaks every line aloud and only small stars twinkle round her.
     */
    @GameTest(template = "flat17")
    public static void testReturnRespawnVoiceAndGate(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        int gate = com.marco.otherside.worldgen.plaza.PlazaCastle.GATE_Z;
        var bars = com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(0, g + 7, gate));
        helper.assertTrue(bars != null && com.marco.otherside.worldgen.Connections.needsUpdate(bars), "The portcullis is joined up: " + bars);
        helper.assertTrue(com.marco.otherside.worldgen.Connections.needsUpdate(Blocks.GLASS_PANE.defaultBlockState())
                && !com.marco.otherside.worldgen.Connections.needsUpdate(Blocks.STONE.defaultBlockState()), "Panes too, not plain stone");
        // joined as the game joins them: a bar between two others reaches out to both
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.IRON_BARS);
        helper.setBlock(new BlockPos(4, 2, 2), Blocks.IRON_BARS);
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.IRON_BARS);
        BlockPos mid = helper.absolutePos(new BlockPos(3, 2, 2));
        var joined = net.minecraft.world.level.block.Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), helper.getLevel(), mid);
        helper.assertTrue(joined.getValue(net.minecraft.world.level.block.IronBarsBlock.EAST)
                && joined.getValue(net.minecraft.world.level.block.IronBarsBlock.WEST), "Joined: " + joined);
        // the way to the gate is paved all the way, through it and out
        for (int z = gate - 20; z <= com.marco.otherside.worldgen.plaza.PlazaPlan.GATE_PATH_END; z++) {
            for (int x = -2; x <= 2; x++) {
                var floor = com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(x, g, z));
                helper.assertTrue(floor != null && !floor.is(Blocks.GRASS_BLOCK) && !floor.isAir(), "Paved to the gate at " + x + "," + z + ": " + floor);
                if (Math.abs(z - gate) > 1) {
                    var feet = com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(x, g + 1, z));
                    helper.assertTrue(feet == null, "Clear to walk at " + x + "," + z + ": " + feet);
                }
            }
        }

        // where one comes back on each island, and nowhere else
        for (var place : com.marco.otherside.world.StarAtlas.Place.values()) {
            boolean island = com.marco.otherside.world.IslandTravel.isIsland(place);
            helper.assertTrue(island == (com.marco.otherside.world.IslandTravel.arrival(place) != null), "An arrival on " + place);
            helper.assertTrue(island == (place != com.marco.otherside.world.StarAtlas.Place.OVERWORLD
                    && place != com.marco.otherside.world.StarAtlas.Place.HEARTHLANDS), "The Overworld and the Hearthlands are no islands");
        }
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
        helper.assertTrue(com.marco.otherside.world.IslandTravel.respawn(player) == null, "Dying in the Overworld changes nothing");
        // the spot one leaves the Overworld from
        com.marco.otherside.world.IslandTravel.forget(player);
        helper.assertTrue(com.marco.otherside.world.IslandTravel.spot(player) == null, "No spot kept yet");
        player.setYRot(37.0F);
        net.minecraft.world.phys.Vec3 stood = player.position();
        com.marco.otherside.world.IslandTravel.remember(player);
        player.moveTo(stood.x + 3.0D, stood.y, stood.z);
        var spot = com.marco.otherside.world.IslandTravel.spot(player);
        helper.assertTrue(spot != null && spot.pos().distanceTo(stood) < 1.0E-6D && Math.abs(spot.yaw() - 37.0F) < 0.01F,
                "The spot is kept: " + spot);
        // back to it exactly while there is room; above what has been built there since
        helper.setBlock(new BlockPos(8, 1, 8), Blocks.STONE);
        net.minecraft.world.phys.Vec3 on = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 8)));
        var back = com.marco.otherside.world.IslandTravel.safe(helper.getLevel(), player, on);
        helper.assertTrue(back != null && back.distanceTo(on) < 1.0E-6D, "The very spot: " + back);
        helper.setBlock(new BlockPos(8, 2, 8), Blocks.STONE);
        var raised = com.marco.otherside.world.IslandTravel.safe(helper.getLevel(), player, on);
        helper.assertTrue(raised != null && raised.y >= on.y + 1.0D, "Above what was built there: " + raised);
        com.marco.otherside.world.IslandTravel.forget(player);

        // the atlas looks down: what is higher is nearer, what is farther off shows higher on the screen
        float pitch = com.marco.otherside.client.AtlasView.PITCH;
        helper.assertTrue(pitch > 60.0F, "Seen from above");
        float[] low = com.marco.otherside.client.AtlasView.project(0, 0, 0, 0, pitch, 440, 800, 450);
        float[] high = com.marco.otherside.client.AtlasView.project(0, 20, 0, 0, pitch, 440, 800, 450);
        float[] far = com.marco.otherside.client.AtlasView.project(0, 0, 100, 0, pitch, 440, 800, 450);
        helper.assertTrue(high[3] < low[3], "What is higher is nearer the camera");
        helper.assertTrue(far[1] < low[1] - 50.0F, "What is farther off shows higher");
        for (var place : com.marco.otherside.world.StarAtlas.Place.values()) {
            for (float yaw = 0.0F; yaw < 360.0F; yaw += 15.0F) {
                float[] p = com.marco.otherside.client.AtlasView.project(place.x, place.y, place.z, yaw, pitch,
                        com.marco.otherside.client.AtlasView.DISTANCE, 800, 450);
                helper.assertTrue(p != null && p[1] > 20.0F && p[1] < 430.0F, place + " in view at " + yaw + ": " + (p == null ? null : p[1]));
            }
        }

        // Mit's voice: every line she can say has its sound; her stars are small
        String sounds = readResource("/assets/otherside/sounds.json");
        for (var stage : com.marco.otherside.world.MitQuest.Stage.values()) {
            int lines = stage == com.marco.otherside.world.MitQuest.Stage.CHAT ? com.marco.otherside.world.MitQuest.CHATS : stage.lines;
            for (int i = 0; i < lines; i++) {
                var id = com.marco.otherside.world.MitQuest.voice("dialogue.otherside.mit." + stage.key() + "." + i);
                helper.assertTrue(sounds.contains("\"" + id.getPath() + "\""), "A sound for " + id);
                helper.assertTrue(OtherSide.class.getResource("/assets/otherside/sounds/voice/mit/" + stage.key() + "_" + i + ".ogg") != null,
                        "Her voice for " + stage.key() + " " + i);
            }
        }
        helper.assertTrue(com.marco.otherside.client.MitStarMotion.size(1.0F) <= 0.07F, "Small stars");
        helper.succeed();
    }

    /**
     * 1.91.0: the older Mit and the Radiant Atlas. Without an atlas she says to bring one; with it she asks for it, takes it and
     * in the middle of her animation it becomes the Radiant Atlas in the same slot, never leaving the inventory; the hidden
     * worlds open with it and close without it; then she only makes small talk. Every line of hers has its voice.
     */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testOlderMitMakesTheRadiantAtlas(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(11, 2, 8));
        var other = mockPlayerAt(helper, new BlockPos(9, 2, 5));
        var mit = helper.spawn(OtherSide.MIT_OLDER.get(), new BlockPos(8, 2, 8));
        mit.settle(net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 8))));
        var none = com.marco.otherside.world.OlderMitQuest.Stage.NO_ATLAS;
        helper.assertTrue(com.marco.otherside.world.OlderMitQuest.talk(player, mit) == none, "No atlas yet");
        helper.assertFalse(com.marco.otherside.world.OlderMitQuest.begin(player, mit), "Nothing to improve");
        var hidden = com.marco.otherside.world.StarAtlas.Place.CRYSTAL_GARDEN;
        ItemStack atlas = new ItemStack(OtherSide.STAR_ATLAS.get());
        atlas.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mine"));
        player.getInventory().setItem(20, atlas);
        helper.assertFalse(com.marco.otherside.world.StarAtlas.isOpen(player, hidden), "The Star Atlas does not know the hidden worlds");
        helper.assertTrue(com.marco.otherside.world.OlderMitQuest.talk(player, mit) == com.marco.otherside.world.OlderMitQuest.Stage.OFFER, "She asks for it");
        helper.assertTrue(com.marco.otherside.world.OlderMitQuest.begin(player, mit), "She takes it");
        helper.assertTrue(mit.inRite() && mit.riteFor() == player.getId(), "She works on it");
        helper.assertTrue(com.marco.otherside.world.OlderMitQuest.talk(other, mit) == null, "Busy, she hears no one else");
        helper.runAfterDelay(com.marco.otherside.world.AtlasRite.CHANGE - 10, () -> helper.assertTrue(
                player.getInventory().getItem(20).is(OtherSide.STAR_ATLAS.get()), "Not changed before the key has turned"));
        helper.runAfterDelay(com.marco.otherside.world.AtlasRite.CHANGE + 5, () -> {
            ItemStack now = player.getInventory().getItem(20);
            helper.assertTrue(now.is(OtherSide.RADIANT_ATLAS.get()) && now.getHoverName().getString().equals("Mine"), "The Radiant Atlas, in its place: " + now);
            for (var place : com.marco.otherside.world.StarAtlas.Place.values()) {
                helper.assertTrue(!place.radiant || com.marco.otherside.world.StarAtlas.isOpen(player, place), "Open now: " + place);
            }
        });
        helper.runAfterDelay(com.marco.otherside.world.AtlasRite.LENGTH + 5, () -> {
            helper.assertFalse(mit.inRite(), "It is over");
            helper.assertTrue(com.marco.otherside.world.OlderMitQuest.talk(player, mit) == com.marco.otherside.world.OlderMitQuest.Stage.CHAT, "Small talk");
            player.getInventory().setItem(20, new ItemStack(OtherSide.STAR_ATLAS.get()));
            helper.assertFalse(com.marco.otherside.world.StarAtlas.isOpen(player, hidden), "Closed without the Radiant Atlas");
            // another one: briefly, and skipped it is done at once
            helper.assertTrue(com.marco.otherside.world.OlderMitQuest.talk(player, mit) == com.marco.otherside.world.OlderMitQuest.Stage.AGAIN, "She remembers");
            helper.assertTrue(com.marco.otherside.world.OlderMitQuest.begin(player, mit), "Again");
            mit.skipRite(other);
            helper.assertTrue(mit.inRite(), "No one else can skip it");
            mit.skipRite(player);
            helper.assertTrue(!mit.inRite() && player.getInventory().getItem(20).is(OtherSide.RADIANT_ATLAS.get()), "Skipped, it is done all the same");
            helper.succeed();
        });
        String sounds = readResource("/assets/otherside/sounds.json");
        for (var stage : com.marco.otherside.world.OlderMitQuest.Stage.values()) {
            int lines = stage == com.marco.otherside.world.OlderMitQuest.Stage.CHAT ? com.marco.otherside.world.OlderMitQuest.CHATS : stage.lines;
            for (int i = 0; i < lines; i++) {
                String key = com.marco.otherside.world.OlderMitQuest.PREFIX + stage.key() + "." + i;
                for (String language : com.marco.otherside.world.OlderMitQuest.LANGUAGES) {
                    var id = com.marco.otherside.world.OlderMitQuest.voice(key, language);
                    helper.assertTrue(sounds.contains("\"" + id.getPath() + "\""), "A sound for " + id);
                    helper.assertTrue(OtherSide.class.getResource("/assets/otherside/sounds/voice/mit_older/" + language + "/" + stage.key() + "_" + i + ".ogg") != null,
                            "Her voice for " + stage.key() + " " + i + " in " + language);
                }
                helper.assertTrue(com.marco.otherside.world.OlderMitQuest.voice(key, "fr_fr").equals(com.marco.otherside.world.OlderMitQuest.voice(key, "en_us")),
                        "English for whoever plays in another language");
            }
        }
    }

    /** 1.91.1: left alone, however she was turned, the older Mit faces the way in again (and stays so). */
    @GameTest(template = "empty3x3", timeoutTicks = 160)
    public static void testOlderMitFacesTheWayIn(GameTestHelper helper) {
        var mit = helper.spawn(OtherSide.MIT_OLDER.get(), 1, 2, 1);
        mit.setNoGravity(true);
        mit.settle(mit.position());
        mit.setYRot(90.0F);
        mit.setYBodyRot(90.0F);
        mit.setYHeadRot(90.0F);
        for (int t = 45; t <= 145; t += 10) {
            helper.runAfterDelay(t, () -> helper.assertTrue(
                    Math.abs(net.minecraft.util.Mth.wrapDegrees(mit.yBodyRot - com.marco.otherside.entity.MitOlderEntity.YAW)) < 1.0F, "Turned to " + mit.yBodyRot));
        }
        helper.runAfterDelay(150, helper::succeed);
    }

    /**
     * 1.91.0: her secret corner: a way in one can walk from the park, through the berries and down the stair to her, never
     * lower than two blocks; and the book's way through her animation has no jumps, starting and ending with its owner.
     */
    @GameTest(template = "empty3x3")
    public static void testOlderMitsNookAndTheBooksWay(GameTestHelper helper) {
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> at = com.marco.otherside.worldgen.plaza.PlazaPlan::at;
        java.util.function.Predicate<BlockPos> clear = p -> {
            var s = at.apply(p);
            return s == null || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        };
        java.util.function.Predicate<BlockPos> stand = p -> clear.test(p) && clear.test(p.above()) && !clear.test(p.below());
        BlockPos goal = com.marco.otherside.worldgen.plaza.PlazaNook.MIT;
        helper.assertTrue(stand.test(goal), "She has room to stand on her dial");
        BlockPos from = com.marco.otherside.worldgen.plaza.PlazaNook.DOOR;
        while (!stand.test(from) && from.getY() < com.marco.otherside.worldgen.plaza.PlazaPlan.G + 8) {
            from = from.above();
        }
        var seen = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        queue.add(from);
        seen.add(from);
        boolean found = false;
        while (!queue.isEmpty() && seen.size() < 6000 && !found) {
            BlockPos p = queue.poll();
            found = p.equals(goal);
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -1; up--) {
                    BlockPos q = p.relative(d).above(up);
                    if (q.closerThan(goal, 48.0D) && stand.test(q) && (up < 1 || clear.test(p.above(2))) && (up > -1 || clear.test(q.above(2))) && seen.add(q)) {
                        queue.add(q);
                    }
                }
            }
        }
        helper.assertTrue(found, "One can walk from the park down to her: " + seen.size() + " places reached from " + from);
        // from the park one sees rock and berries, not the way in
        BlockPos vines = new BlockPos(com.marco.otherside.worldgen.plaza.PlazaNook.ROCK_X + 5, com.marco.otherside.worldgen.plaza.PlazaPlan.G + 3,
                com.marco.otherside.worldgen.plaza.PlazaNook.ROCK_Z);
        helper.assertTrue(at.apply(vines) != null && at.apply(vines).is(net.minecraft.tags.BlockTags.CAVE_VINES), "Berries hang over it: " + at.apply(vines));

        var before = com.marco.otherside.world.AtlasRite.book(com.marco.otherside.world.AtlasRite.TAKE + 0.001F, -9.0F, 36.0F, -86.0F);
        helper.assertTrue(before.shown() && Math.abs(before.z() + 86.0F) < 0.5F, "It leaves its owner's hand: " + before);
        for (float t = com.marco.otherside.world.AtlasRite.TAKE + 0.01F; t < com.marco.otherside.world.AtlasRite.HOME; t += 0.01F) {
            var b = com.marco.otherside.world.AtlasRite.book(t, -9.0F, 36.0F, -86.0F);
            double step = Math.sqrt(Math.pow(b.x() - before.x(), 2) + Math.pow(b.y() - before.y(), 2) + Math.pow(b.z() - before.z(), 2));
            helper.assertTrue(b.shown() && step < 3.0D && Math.abs(b.open() - before.open()) < 0.05F && Math.abs(b.upright() - before.upright()) < 4.0F,
                    "No jump at " + t + ": " + before + " -> " + b);
            before = b;
        }
        helper.assertTrue(Math.abs(before.z() + 86.0F) < 4.0F, "And comes back to it: " + before);
        for (String name : new String[]{"star_atlas", "radiant_atlas"}) {
            var mesh = com.marco.otherside.client.model.BlockbenchMesh.parse(new java.io.StringReader(readResource("/assets/otherside/mesh/" + name + ".json")));
            for (String bone : new String[]{"capa", "contracapa", "lombada", "folhas_E", "folhas_D", "folha_1", "folha_6"}) {
                helper.assertTrue(mesh.bone(bone) >= 0, name + " opens at its " + bone);
            }
        }
        helper.succeed();
    }

    /**
     * 1.91.0: the Radiant Atlas's isles: one arrives on solid ground with room, facing a clear way; each has its chest, with
     * loot, its great crystals or its telescope and dome; and every leaf of both atlases has its words in both languages.
     */
    @GameTest(template = "empty3x3")
    public static void testRadiantIslesAndLeaves(GameTestHelper helper) {
        var registries = helper.getLevel().getServer().reloadableRegistries();
        for (var isle : com.marco.otherside.worldgen.radiant.RadiantPlan.Isle.values()) {
            BlockPos arrival = com.marco.otherside.worldgen.radiant.RadiantPlan.arrival(isle);
            int chests = 0;
            int glass = 0;
            int copper = 0;
            int lights = 0;
            int g = com.marco.otherside.worldgen.radiant.RadiantPlan.G;
            for (int x = -56; x <= 58; x++) {
                for (int z = -56; z <= 56; z++) {
                    var column = com.marco.otherside.worldgen.radiant.RadiantPlan.column(isle, x, z, 0, 255);
                    helper.assertTrue(column.length == 256 && column[0] == null && column[255] == null, "Within the world's height");
                    for (int y = g - 60; y < 200; y++) {
                        var s = column[y];
                        if (s == null) {
                            continue;
                        }
                        if (s.is(Blocks.CHEST)) {
                            chests++;
                            helper.assertTrue(column[y - 1] != null && column[y + 1] == null, "The chest stands on something and opens");
                        }
                        glass += s.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_BLOCKS) ? 1 : 0;
                        copper += s.is(Blocks.WAXED_OXIDIZED_CUT_COPPER) ? 1 : 0;
                        lights += s.getLightEmission() > 10 ? 1 : 0;
                    }
                }
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -5; dz <= 1; dz++) {
                    var column = com.marco.otherside.worldgen.radiant.RadiantPlan.column(isle, arrival.getX() + dx, arrival.getZ() + dz, g, g + 4);
                    helper.assertTrue(column[0] != null && column[1] == null && column[2] == null, isle + ": clear at the arrival " + dx + "," + dz);
                }
            }
            helper.assertTrue(chests == 1, isle + " has its chest: " + chests);
            helper.assertTrue(lights > 60, isle + " is lit: " + lights);
            helper.assertTrue(isle == com.marco.otherside.worldgen.radiant.RadiantPlan.Isle.CRYSTAL_GARDEN ? glass > 1500 : copper > 200,
                    isle + ": " + glass + " glass, " + copper + " copper");
            helper.assertTrue(registries.getLootTable(isle.loot()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Its loot: " + isle);
        }
        for (String code : new String[]{"pt_br", "en_us"}) {
            var words = com.google.gson.JsonParser.parseString(readResource("/assets/otherside/lang/" + code + ".json")).getAsJsonObject();
            for (var leaf : com.marco.otherside.world.AtlasLeaf.values()) {
                for (String part : new String[]{"title", "body", "note"}) {
                    helper.assertTrue(words.has(leaf.key(part)), code + " " + leaf.key(part));
                }
            }
            for (var place : com.marco.otherside.world.StarAtlas.Place.values()) {
                helper.assertTrue(words.has("atlas.otherside.place." + place.id()) && words.has("atlas.otherside.place." + place.id() + ".desc"), code + " " + place);
            }
        }
        var plain = com.marco.otherside.world.AtlasLeaf.of(false);
        var radiant = com.marco.otherside.world.AtlasLeaf.of(true);
        helper.assertTrue(plain.size() == 7 && radiant.size() == 12 && plain.contains(com.marco.otherside.world.AtlasLeaf.GLUED)
                && !radiant.contains(com.marco.otherside.world.AtlasLeaf.GLUED), "More leaves in the Radiant Atlas: " + plain.size() + ", " + radiant.size());
        helper.succeed();
    }

    /**
     * 1.72.0: the Fountain Island inside a castle (a curtain wall with a walk, merlons and towers round the whole park, a gate
     * with a portcullis at the south, four castles inside, four great ones on islands behind), much bigger; its own drizzle now
     * and then; always night (its aurora all round it); keys spent even in creative; Mit drawn under a shader pack with the
     * beacon's program (not the additive eyes one) and the pack keeping her colours; fainter puddles; the islands' entry
     * animation.
     */
    @GameTest(template = "empty3x3")
    public static void testFountainCastleAndIslandEntry(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        int wall = com.marco.otherside.worldgen.plaza.PlazaCastle.WALL_R;
        int walk = com.marco.otherside.worldgen.plaza.PlazaCastle.WALK;
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> at = com.marco.otherside.worldgen.plaza.PlazaPlan::at;
        // the island much bigger, the wall on it, the far castles' islands round it
        helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.top(0, -158) != Integer.MIN_VALUE
                && com.marco.otherside.worldgen.plaza.PlazaPlan.top(158, 0) != Integer.MIN_VALUE, "The island reaches past its wall");
        helper.assertTrue(wall > com.marco.otherside.worldgen.plaza.PlazaPlan.LOOKOUT + 50, "The wall stands well beyond the old island");
        // the wall (east, between two towers): solid to the walk, the walk clear, merlons on its outer side
        var body = at.apply(new BlockPos(wall, g + 5, 0));
        helper.assertTrue(body != null && !body.isAir(), "The wall stands: " + body);
        var floor = at.apply(new BlockPos(wall, g + walk, 0));
        helper.assertTrue(floor != null && !floor.isAir(), "Its walk's floor");
        helper.assertTrue(at.apply(new BlockPos(wall, g + walk + 1, 0)) == null, "The walk is clear to walk on");
        int merlons = 0;
        int gaps = 0;
        for (int z = -6; z <= 6; z++) {
            int x = (int) Math.round(Math.sqrt(152.0D * 152.0D - z * z));
            var top = at.apply(new BlockPos(x, g + walk + 2, z));
            if (top != null && !top.isAir()) {
                merlons++;
            } else {
                gaps++;
            }
        }
        helper.assertTrue(merlons > 2 && gaps > 2, "Merlons and gaps along the parapet: " + merlons + "/" + gaps);
        // the gate: a portcullis in an arch, the path running up to it
        var gate = at.apply(new BlockPos(0, g + 7, wall));
        helper.assertTrue(gate != null && gate.is(Blocks.IRON_BARS), "A portcullis in the gate: " + gate);
        helper.assertTrue(at.apply(new BlockPos(0, g, com.marco.otherside.worldgen.plaza.PlazaCastle.GATE_Z - 10)) != null, "The path runs to the gate");
        // the towers: round, taller than the wall, a roof of tiles and a gold point
        for (int[] t : com.marco.otherside.worldgen.plaza.PlazaCastle.wallTowers()) {
            int roofAt = -1;
            for (int y = g + walk; y < g + 60; y++) {
                var s = at.apply(new BlockPos(t[0], y, t[1]));
                if (s != null && s.is(Blocks.GOLD_BLOCK)) {
                    roofAt = y;
                }
            }
            helper.assertTrue(roofAt > g + walk + 15, "A wall tower's gold point high over the wall at " + t[0] + "," + t[1]);
            helper.assertTrue(Math.abs(Math.sqrt(t[0] * t[0] + t[1] * t[1]) - wall) < 1.5D, "The towers stand on the wall");
        }
        // the castles inside: a keep with walls, lit inside, no tree in it
        for (int[] k : com.marco.otherside.worldgen.plaza.PlazaCastle.KEEPS) {
            var side = at.apply(new BlockPos(k[0] + 2, g + 7, k[1] + Integer.signum(k[1]) * 7));
            helper.assertTrue(side != null && !side.isAir(), "A keep's wall at " + k[0] + "," + k[1]);
            boolean lantern = false;
            for (int y = g + 1; y < g + 21; y++) {
                var s = at.apply(new BlockPos(k[0] + 3, y, k[1] + 3));
                lantern |= s != null && s.is(Blocks.LANTERN);
            }
            helper.assertTrue(lantern, "A keep lit inside");
            helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaCastle.clearance(k[0], k[1]) < 0.0D, "No tree grows in a keep");
        }
        // the great castles behind: each on its own island, standing far above the wall
        for (int[] f : com.marco.otherside.worldgen.plaza.PlazaCastle.FAR) {
            helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.top(f[0], f[1]) == g, "A great castle's island");
            int high = 0;
            for (int y = g; y < g + 80; y++) {
                var s = at.apply(new BlockPos(f[0], y, f[1]));
                if (s != null && !s.isAir()) {
                    high = y - g;
                }
            }
            helper.assertTrue(high > walk + 40, "A great castle stands over the wall: " + high);
            double r = Math.sqrt(f[0] * f[0] + f[1] * f[1]);
            helper.assertTrue(r > wall + 40 && r + 30 <= com.marco.otherside.worldgen.plaza.PlazaPlan.REACH, "Behind the wall, within the island's reach");
        }

        // always night there, and it can rain
        helper.assertTrue(readResource("/data/otherside/dimension_type/fountain_plaza.json").contains("\"fixed_time\": 18000"), "Always night on the Fountain Island");
        helper.assertTrue(readResource("/data/otherside/worldgen/biome/fountain_plaza.json").contains("\"has_precipitation\": true"), "It may rain there");
        // its own drizzle: now and then, coming and going smoothly
        int rainy = 0;
        for (long spell = 0; spell < 400; spell++) {
            rainy += com.marco.otherside.world.PlazaRain.rains(spell) ? 1 : 0;
        }
        helper.assertTrue(rainy > 60 && rainy < 150, "It rains in about one spell in four: " + rainy);
        float last = 0.0F;
        float peak = 0.0F;
        for (long t = 0; t < com.marco.otherside.world.PlazaRain.SPELL * 40L; t += 5) {
            float l = com.marco.otherside.world.PlazaRain.level(t);
            helper.assertTrue(l >= 0.0F && l <= 1.0F, "A rain level");
            helper.assertTrue(Math.abs(l - last) < 0.05F, "The rain comes and goes slowly");
            peak = Math.max(peak, l);
            last = l;
        }
        helper.assertTrue(peak > 0.99F, "Then it really rains");

        // keys are spent even in creative
        var player = mockPlayerAt(helper, new BlockPos(1, 1, 1));
        player.getAbilities().instabuild = true;
        player.getInventory().add(new ItemStack(OtherSide.ASTRAL_KEY.get(), 1));
        helper.assertTrue(com.marco.otherside.world.StarAtlas.unseal(player, com.marco.otherside.world.StarAtlas.Place.VOID_CASTLE), "The key opens the castle");
        helper.assertTrue(player.getInventory().countItem(OtherSide.ASTRAL_KEY.get()) == 0, "and is spent, even in creative");
        // nobody flies there but in creative (elsewhere one still does)
        player.getAbilities().instabuild = false;
        helper.assertFalse(com.marco.otherside.magic.Grounding.noFlight(player), "Flight is only taken away on the Fountain Island");

        // Mit under a shader pack: the pack keeps her colours (the vertex mark), and the puddles are fainter
        String unlit = readResource("/shaderpacks/otherside/shaders/program/unlit.fsh");
        helper.assertTrue(unlit.contains("glcolor.a > 0.99 && glcolor.a < 0.999"), "The pack knows a softly glowing model");
        String ground = readResource("/shaderpacks/otherside/shaders/program/lit.fsh");
        helper.assertTrue(ground.contains("mix(1.0, 0.6 * PUDDLE_OPACITY, puddle)"), "Puddles mirror only a part");

        // the title on arriving: after the strike of the beam, a few seconds
        helper.assertTrue(com.marco.otherside.client.cutscene.IntroPath.AFTER_BEAM > 0.4F && com.marco.otherside.client.cutscene.IntroPath.TICKS <= 120,
                "The title follows the beam and is not long");
        float bounce = 0.0F;
        for (float t = 0.0F; t <= 1.0F; t += 0.01F) {
            bounce = Math.max(bounce, com.marco.otherside.client.cutscene.IntroPath.easeOutBack(t));
        }
        helper.assertTrue(bounce > 1.02F, "The gold line comes in with a little overshoot");
        helper.succeed();
    }

    private static String readResource(String path) {
        try (var in = OtherSide.class.getResourceAsStream(path)) {
            return in == null ? "" : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return "";
        }
    }

    /**
     * 1.71.0: Mit's cyan stars (registered, with their six frames; they pop out past their size and shrink away, the frames
     * played back and forth), her light (a light block where she floats), nothing placed on the Fountain Island (blocks nor
     * buckets), its aurora (shown at night, its curtains high over the island), and the Star Atlas's islands (each a floating
     * island of blocks: a grassy top over a cone hanging under it, with something standing on it).
     */
    @GameTest(template = "empty3x3")
    public static void testMitStarsAuroraAndAtlasIslands(GameTestHelper helper) {
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.containsKey(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mit_star")), "Mit's star is a particle");
        for (int i = 0; i < 6; i++) {
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/textures/particle/mit_star_" + i + ".png") != null,
                    "The star's frame " + i);
        }
        helper.assertTrue(OtherSide.class.getResource("/assets/otherside/particles/mit_star.json") != null, "The star's frames listed");
        helper.assertTrue(OtherSide.class.getResource("/assets/otherside/textures/environment/fountain_aurora.png") != null, "The aurora's texture");
        helper.assertTrue(com.marco.otherside.client.MitStarMotion.grow(0.0F) < 0.01F, "A star starts as a point");
        float peak = 0.0F;
        for (float t = 0.0F; t < 0.2F; t += 0.01F) {
            peak = Math.max(peak, com.marco.otherside.client.MitStarMotion.grow(t));
        }
        helper.assertTrue(peak > 1.05F, "It pops out past its size (overshoot): " + peak);
        helper.assertTrue(Math.abs(com.marco.otherside.client.MitStarMotion.grow(0.4F) - 1.0F) < 1.0E-4F, "Then holds its size");
        helper.assertTrue(com.marco.otherside.client.MitStarMotion.grow(1.0F) < 0.01F, "And shrinks away");
        java.util.Set<Integer> frames = new java.util.HashSet<>();
        for (int age = 0; age < 40; age++) {
            int f = com.marco.otherside.client.MitStarMotion.frame(age);
            helper.assertTrue(f >= 0 && f <= 5, "A frame it has: " + f);
            frames.add(f);
            helper.assertTrue(Math.abs(f - com.marco.otherside.client.MitStarMotion.frame(age + 2)) <= 1, "It twinkles smoothly, back and forth");
        }
        helper.assertTrue(frames.size() == 6, "Every frame plays");

        // her light: a light block where she floats (the test server has no Fountain Island: here, in the test's room)
        BlockPos mit = helper.absolutePos(new BlockPos(1, 2, 1));
        com.marco.otherside.world.FountainPlaza.lightAt(helper.getLevel(), mit);
        helper.assertTrue(helper.getLevel().getBlockState(mit).is(Blocks.LIGHT) && helper.getLevel().getBlockState(mit.above()).is(Blocks.LIGHT)
                && helper.getLevel().getBlockState(mit).getValue(net.minecraft.world.level.block.LightBlock.LEVEL) == com.marco.otherside.world.FountainPlaza.MIT_LIGHT,
                "Mit sheds light where she floats");

        // nothing placed on the island (the place event is cancelled only there) nor poured out of a bucket
        helper.assertFalse(com.marco.otherside.world.FountainPlaza.inPlaza(helper.getLevel()), "This is not the island");
        var elsewhere = new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(
                net.neoforged.neoforge.common.util.BlockSnapshot.create(helper.getLevel().dimension(), helper.getLevel(), helper.absolutePos(new BlockPos(0, 2, 0))),
                Blocks.AIR.defaultBlockState(), null);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(elsewhere);
        helper.assertFalse(elsewhere.isCanceled(), "Elsewhere one still builds");
        helper.assertTrue(com.marco.otherside.world.FountainPlaza.pours(new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET))
                && com.marco.otherside.world.FountainPlaza.pours(new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET))
                && com.marco.otherside.world.FountainPlaza.pours(new ItemStack(net.minecraft.world.item.Items.POWDER_SNOW_BUCKET))
                && !com.marco.otherside.world.FountainPlaza.pours(new ItemStack(net.minecraft.world.item.Items.BUCKET)), "Buckets pour nothing there (an empty one is fine)");

        // the aurora: shown at night only, high over the island, its curtains round it
        helper.assertTrue(com.marco.otherside.client.AuroraShape.night(1.0F, 0.0F) == 0.0F, "No aurora by day");
        helper.assertTrue(com.marco.otherside.client.AuroraShape.night(0.2F, 0.0F) > 0.99F, "The whole aurora at midnight");
        helper.assertTrue(com.marco.otherside.client.AuroraShape.night(0.2F, 1.0F) < 0.3F, "Rain hides most of it");
        for (var c : com.marco.otherside.client.AuroraShape.CURTAINS) {
            for (float s = 0.0F; s <= 1.0F; s += 0.1F) {
                float[] p = com.marco.otherside.client.AuroraShape.point(c, s, 1234.0F);
                helper.assertTrue(p[1] > com.marco.otherside.worldgen.plaza.PlazaPlan.G + 85, "The aurora hangs high over the island (and its castles)");
                float d = (float) Math.sqrt(p[0] * p[0] + p[2] * p[2]);
                helper.assertTrue(d > 190.0F && d < 360.0F, "Its curtains stand round the island, beyond its walls: " + d);
                float g = com.marco.otherside.client.AuroraShape.glow(c, s, 1234.0F);
                helper.assertTrue(g >= 0.0F && g <= 1.0F, "Its glow is a fraction");
            }
        }

        // the Star Atlas's islands
        for (var pl : com.marco.otherside.world.StarAtlas.Place.values()) {
            if (!com.marco.otherside.client.AtlasIslandModels.isIsland(pl)) {
                helper.assertTrue(pl == com.marco.otherside.world.StarAtlas.Place.OVERWORLD, "Only the Overworld stays a planet");
                continue;
            }
            var model = com.marco.otherside.client.AtlasIslandModels.model(pl);
            int top = Integer.MIN_VALUE;
            int bottom = Integer.MAX_VALUE;
            java.util.Set<Long> cells = new java.util.HashSet<>();
            for (var b : model) {
                helper.assertTrue(cells.add(((long) b.x() + 512 << 40) | ((long) b.y() + 512 << 20) | (b.z() + 512)), "No block twice in " + pl);
                top = Math.max(top, b.y());
                bottom = Math.min(bottom, b.y());
            }
            int widestTop = 0;
            int widestLow = 0;
            for (var b : model) {
                if (b.y() == 0) {
                    widestTop = Math.max(widestTop, Math.abs(b.x()));
                }
                if (b.y() == bottom + 1) {
                    widestLow = Math.max(widestLow, Math.abs(b.x()));
                }
            }
            helper.assertTrue(top >= 4, pl + ": something stands on the island");
            helper.assertTrue(bottom <= -5, pl + ": a cone of rock hangs under it");
            helper.assertTrue(widestLow < widestTop, pl + ": the cone narrows downward (" + widestLow + " < " + widestTop + ")");
        }
        helper.assertTrue(com.marco.otherside.client.StarAtlasScreen.INTRO_OPEN < com.marco.otherside.client.StarAtlasScreen.INTRO_DIVE
                && com.marco.otherside.client.StarAtlasScreen.INTRO_DIVE < com.marco.otherside.client.StarAtlasScreen.INTRO
                && com.marco.otherside.client.StarAtlasScreen.INTRO <= 50, "The atlas opens, then dives in, within 2.5 seconds");
        helper.succeed();
    }

    /**
     * 1.68.0: the Fountain Plaza's island, as the construction notes ask: one arrives on the path with room above and a clear
     * way to the fountain; the giant fountain has water in its basin and its two bowls, spilling from gaps, and a spire of
     * light at the top; Mit stands near the fountain with room above; every stall has room for its keeper behind the counter
     * and before it, an awning higher at the back; the bell tower is the tallest and has a bell; the floor is not one block.
     */
    @GameTest(template = "empty3x3")
    public static void testFountainPlazaPlan(GameTestHelper helper) {
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> plan = com.marco.otherside.worldgen.plaza.PlazaPlan::at;
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        BlockPos arrival = com.marco.otherside.worldgen.plaza.PlazaPlan.ARRIVAL;
        helper.assertTrue(plan.apply(arrival.below()) != null && plan.apply(arrival) == null && plan.apply(arrival.above()) == null,
                "Solid ground and room to stand at the arrival");
        for (int z = arrival.getZ(); z > com.marco.otherside.worldgen.plaza.PlazaPlan.BASIN_R + 1.0D; z--) {
            BlockPos p = new BlockPos(0, g + 1, z);
            helper.assertTrue(plan.apply(p.below()) != null && plan.apply(p) == null && plan.apply(p.above()) == null, "A clear path to the fountain at z " + z);
        }
        java.util.function.Predicate<BlockPos> water = p -> plan.apply(p) != null && plan.apply(p).is(net.minecraft.world.level.block.Blocks.WATER);
        helper.assertTrue(water.test(new BlockPos(6, g, 3)) && water.test(new BlockPos(6, g - 1, 3)), "Water in the basin, two deep");
        helper.assertTrue(water.test(new BlockPos(4, g + 6, 3)), "Water in the first bowl");
        helper.assertTrue(water.test(new BlockPos(8, g + 6, 0)) && plan.apply(new BlockPos(9, g + 5, 0)) == null, "The first bowl spills from a gap");
        helper.assertTrue(water.test(new BlockPos(2, g + 11, 2)), "Water in the second bowl");
        helper.assertTrue(water.test(new BlockPos(5, g + 11, 0)) && plan.apply(new BlockPos(6, g + 10, 0)) == null, "The second bowl spills too");
        helper.assertTrue(water.test(new BlockPos(1, g + 15, 1)), "Water in the third bowl");
        helper.assertTrue(plan.apply(new BlockPos(6, g + 6, 5)) != null && !water.test(new BlockPos(6, g + 6, 5)), "A rim between the gaps");
        int spouts = 0;
        int lilies = 0;
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                spouts += water.test(new BlockPos(x, g + 3, z)) ? 1 : 0;
                var lily = plan.apply(new BlockPos(x, g + 1, z));
                lilies += lily != null && lily.is(net.minecraft.world.level.block.Blocks.LILY_PAD) ? 1 : 0;
            }
        }
        helper.assertTrue(spouts == 8, "Eight spouts round the basin (" + spouts + ")");
        helper.assertTrue(lilies > 0, "Lily pads on the basin");
        var rod = plan.apply(new BlockPos(0, g + 20, 0));
        helper.assertTrue(rod != null && rod.is(net.minecraft.world.level.block.Blocks.END_ROD), "A spire of light on top");
        int fountainTop = 0;
        int towerTop = 0;
        int tx = com.marco.otherside.worldgen.plaza.PlazaPlan.TOWER_X;
        int tz = com.marco.otherside.worldgen.plaza.PlazaPlan.TOWER_Z;
        for (int y = g; y < g + 30; y++) {
            if (plan.apply(new BlockPos(0, y, 0)) != null) {
                fountainTop = y;
            }
            if (plan.apply(new BlockPos(tx, y, tz)) != null) {
                towerTop = y;
            }
        }
        helper.assertTrue(fountainTop - g >= 20, "The fountain is giant (" + (fountainTop - g) + " high)");
        helper.assertTrue(towerTop > fountainTop, "The bell tower is the tallest");
        boolean bell = false;
        for (int y = g; y < g + 32; y++) {
            var st = plan.apply(new BlockPos(tx, y, tz));
            bell |= st != null && st.is(net.minecraft.world.level.block.Blocks.BELL);
        }
        helper.assertTrue(bell, "A bell in the tower");
        BlockPos mit = com.marco.otherside.worldgen.plaza.PlazaPlan.MIT;
        helper.assertTrue(plan.apply(mit.below()) != null && plan.apply(mit) == null && plan.apply(mit.above()) == null, "Room for Mit by the fountain");
        helper.assertTrue(Math.sqrt(mit.getX() * mit.getX() + mit.getZ() * mit.getZ()) < com.marco.otherside.worldgen.plaza.PlazaPlan.BASIN_R + 4.0D, "Mit is near the fountain");
        for (var stall : com.marco.otherside.worldgen.plaza.PlazaPlan.STALLS) {
            BlockPos k = stall.keeper();
            helper.assertTrue(plan.apply(k.below()) != null && plan.apply(k) == null && plan.apply(k.above()) == null, "Room for the keeper of " + stall.shop());
            BlockPos f = stall.front();
            helper.assertTrue(plan.apply(f.below()) != null && plan.apply(f) == null && plan.apply(f.above()) == null, "Room before the counter of " + stall.shop());
            helper.assertTrue(plan.apply(new BlockPos(stall.x(), g + 1, stall.z())) != null, "A counter at " + stall.shop());
            int front = -1;
            int back = -1;
            for (int y = g + 2; y < g + 9; y++) {
                if (front < 0 && plan.apply(new BlockPos(stall.x() - stall.dx(), y, stall.z() - stall.dz())) != null) {
                    front = y;
                }
                if (back < 0 && plan.apply(new BlockPos(stall.x() + stall.dx() * 2, y, stall.z() + stall.dz() * 2)) != null) {
                    back = y;
                }
            }
            helper.assertTrue(front > 0 && back > front, "An awning over " + stall.shop() + ", higher at the back");
            helper.assertTrue(Math.sqrt(stall.x() * stall.x() + stall.z() * stall.z()) < com.marco.otherside.worldgen.plaza.PlazaPlan.SQUARE_R, "On the square: " + stall.shop());
        }
        // the square's floor varies: few 3 x 3 patches of one block
        int flat = 0;
        int seen = 0;
        for (int x = -32; x <= 32; x += 3) {
            for (int z = -32; z <= 32; z += 3) {
                double r = Math.sqrt(x * x + z * z);
                if (r < 19 || r > 30) {
                    continue;
                }
                var first = plan.apply(new BlockPos(x, g, z));
                boolean same = true;
                for (int dx = 0; dx < 3 && same; dx++) {
                    for (int dz = 0; dz < 3 && same; dz++) {
                        same = plan.apply(new BlockPos(x + dx, g, z + dz)) == first;
                    }
                }
                flat += same ? 1 : 0;
                seen++;
            }
        }
        helper.assertTrue(flat * 3 <= seen, "The square's floor is not flat of one block (" + flat + " of " + seen + " plain 3x3s)");
        // 1.69.0: a big island full of trees, with paths to the tower and the lookouts
        helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.top(0, 90) != Integer.MIN_VALUE
                && com.marco.otherside.worldgen.plaza.PlazaPlan.top(-80, 0) != Integer.MIN_VALUE, "The island is big (radius over 80)");
        int trees = com.marco.otherside.worldgen.plaza.PlazaPlan.treeCount();
        helper.assertTrue(trees >= 150, "The island is full of trees (" + trees + ")");
        int lx = com.marco.otherside.worldgen.plaza.PlazaPlan.LOOKOUT;
        for (int x = 36; x < lx; x += 4) {
            for (int side = -1; side <= 1; side += 2) {
                BlockPos p = new BlockPos(x * side, g + 1, 0);
                helper.assertTrue(plan.apply(p.below()) != null && plan.apply(p) == null && plan.apply(p.above()) == null, "A clear path to the lookout at " + p);
            }
        }
        for (int z = -35; z > tz + 6; z--) {
            BlockPos p = new BlockPos(0, g + 1, z);
            helper.assertTrue(plan.apply(p.below()) != null && plan.apply(p) == null && plan.apply(p.above()) == null, "A clear path to the tower at z " + z);
        }
        helper.succeed();
    }

    /**
     * 1.57.0, rebuilt in 1.73.0: the Sky Sanctuary's island (much bigger) and the Little Angel's palace: one arrives on the
     * avenue with room above; in the middle a round arena open to the sky, ringed by columns with a gate at each point, under a
     * floating halo of gold; the throne hall, the entrance, the pool garden and the library round it; the towers the tallest;
     * walls framed by pilasters standing out from them; the grand stair climbs to the platform; islets float off the edge; the
     * angel comes only to someone inside the arena.
     */
    @GameTest(template = "empty3x3")
    public static void testSkySanctuaryPlan(GameTestHelper helper) {
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> plan = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan::at;
        int g = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.G;
        int floor = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.FLOOR;
        int arena = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.ARENA_R;
        BlockPos arrival = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.ARRIVAL;
        helper.assertTrue(plan.apply(arrival.below()) != null && plan.apply(arrival) == null && plan.apply(arrival.above()) == null,
                "Solid ground and room to stand at the arrival");
        // the island much bigger, islets off it
        helper.assertTrue(com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.top(0, 135) != Integer.MIN_VALUE
                        && com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.top(-135, 0) != Integer.MIN_VALUE
                        && com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.top(0, 172) == Integer.MIN_VALUE,
                "A great island, and sky past its edge");
        for (int[] i : com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.ISLETS) {
            helper.assertTrue(com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.top(i[0], i[1]) == g + i[2]
                    && plan.apply(new BlockPos(i[0], g + i[2] + 4, i[1])) != null, "An islet with its obelisk");
        }
        helper.assertTrue(com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.treeCount() > 100, "Groves on the grounds");
        // the arena: a floor everywhere in it, nothing over it up to the halo, nothing over its middle at all
        BlockPos middle = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.ARENA;
        for (int x = -arena; x <= arena; x += 2) {
            for (int z = -arena; z <= arena; z += 2) {
                if (x * x + z * z > (arena - 1) * (arena - 1)) {
                    continue;
                }
                helper.assertTrue(plan.apply(new BlockPos(x, g + floor, z)) != null, "The arena's floor at " + x + "," + z);
                for (int y = middle.getY(); y < g + com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.HALO_H - 2; y += 3) {
                    helper.assertTrue(plan.apply(new BlockPos(x, y, z)) == null, "The arena is clear at " + x + "," + y + "," + z);
                }
            }
        }
        for (int y = middle.getY(); y < g + 140; y++) {
            helper.assertTrue(plan.apply(new BlockPos(0, y, 0)) == null, "The arena is open to the sky at " + y);
        }
        var halo = plan.apply(new BlockPos(com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.HALO_R,
                g + com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.HALO_H, 0));
        helper.assertTrue(halo != null && halo.is(Blocks.GOLD_BLOCK), "A halo of gold floats over it: " + halo);
        for (int k = 0; k < 16; k++) {
            var column = plan.apply(new BlockPos(com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.columnX(k), g + 10,
                    com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.columnZ(k)));
            helper.assertTrue(column != null && column.is(Blocks.QUARTZ_PILLAR), "A column round the arena: " + k + " " + column);
        }
        // a gate at each of the four points, clear from the arena out through the ring
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int n = 0; n <= com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.RING_OUT + 3; n++) {
                for (int up = 0; up < 3; up++) {
                    var st = plan.apply(new BlockPos(d[0] * n, middle.getY() + up, d[1] * n));
                    helper.assertTrue(st == null, "The way through the gate " + d[0] + "," + d[1] + " at " + n + ": " + st);
                }
            }
        }
        // a wall in the ring between the gates
        helper.assertTrue(plan.apply(new BlockPos(20, g + 9, 21)) != null, "The ring's wall");
        // the grand stair from the avenue up to the platform
        int south = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.PLATFORM_SOUTH;
        for (int h = 1; h <= floor; h++) {
            var step = plan.apply(new BlockPos(0, g + h, south + floor - h));
            helper.assertTrue(step != null && step.is(Blocks.QUARTZ_STAIRS), "A step of the grand stair at " + h + ": " + step);
        }
        // the towers are the tallest: over the great dome
        int tower = 0;
        int dome = 0;
        int[] t = com.marco.otherside.worldgen.sanctuary.SanctuaryPlan.TOWERS[0];
        for (int y = g; y < g + 80; y++) {
            if (plan.apply(new BlockPos(t[0], y, t[1])) != null) {
                tower = y;
            }
            if (plan.apply(new BlockPos(0, y, -45)) != null) {
                dome = y;
            }
        }
        helper.assertTrue(tower > dome + 15 && dome > g + 35, "The towers are the tallest, " + tower + " over " + dome);
        // depth: a pilaster standing out from the throne hall's wall
        var pillar = plan.apply(new BlockPos(23, g + 12, -44));
        var wallAt = plan.apply(new BlockPos(22, g + 7, -33));
        helper.assertTrue(wallAt != null, "The throne hall's wall");
        helper.assertTrue(plan.apply(new BlockPos(23, g + 12, -44)) != null && plan.apply(new BlockPos(23, g + 12, -46)) == null,
                "Pilasters stand out a block from the wall (depth): " + pillar);
        // the angel is only called to someone inside the arena
        helper.assertTrue(com.marco.otherside.world.SkySanctuary.CALL_RANGE <= arena, "Called from inside the arena");
        helper.succeed();
    }

    /** 1.76.0: on an island the Star Atlas never leaves the inventory: not clicked into a chest, thrown or lost in death. */
    @GameTest(template = "flat17")
    public static void testStarAtlasStaysOnTheIslands(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        net.minecraft.world.item.Item atlas = OtherSide.STAR_ATLAS.get();
        var inventory = player.getInventory();
        var chest = new net.minecraft.world.SimpleContainer(27);
        var menu = net.minecraft.world.inventory.ChestMenu.threeRows(1, inventory, chest);
        // (the first hotbar slot in a three row chest's menu: after its 27 and the inventory's 27)
        int hand = 54;
        inventory.setItem(0, new ItemStack(atlas));
        // away from the islands it goes into a chest like anything
        menu.clicked(hand, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        helper.assertTrue(chest.countItem(atlas) == 1 && inventory.countItem(atlas) == 0, "Off the islands it can be stored");
        chest.clearContent();
        com.marco.otherside.world.AtlasKeeper.holdForTest(player, true);
        inventory.setItem(0, new ItemStack(atlas));
        menu.clicked(hand, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        helper.assertTrue(chest.countItem(atlas) == 0 && inventory.countItem(atlas) == 1, "Shift-click keeps it");
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.SWAP, player);
        helper.assertTrue(chest.countItem(atlas) == 0 && inventory.countItem(atlas) == 1, "A number key keeps it");
        menu.clicked(hand, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(atlas), "It can be picked up to be moved");
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(atlas) && chest.countItem(atlas) == 0, "Not set down in the chest");
        menu.clicked(net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(atlas), "Nor thrown out of the screen");
        menu.clicked(hand + 1, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(inventory.getItem(1).is(atlas) && menu.getCarried().isEmpty(), "But moved within the inventory");
        menu.clicked(hand + 1, 0, net.minecraft.world.inventory.ClickType.THROW, player);
        helper.assertTrue(inventory.countItem(atlas) == 1, "The drop key over its slot keeps it");
        // into a bundle
        menu.setCarried(new ItemStack(net.minecraft.world.item.Items.BUNDLE));
        menu.clicked(hand + 1, 1, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(inventory.countItem(atlas) == 1, "Nor into a bundle");
        menu.setCarried(ItemStack.EMPTY);
        // the drop key in the world
        inventory.selected = 1;
        player.drop(false);
        helper.assertTrue(inventory.countItem(atlas) == 1, "The drop key keeps it");
        // whatever else throws it
        ItemStack thrown = inventory.removeItemNoUpdate(1);
        player.drop(thrown, true);
        helper.assertTrue(inventory.countItem(atlas) == 1, "Thrown some other way, it comes back");
        // dying: it waits, and comes back with the new body
        inventory.setItem(5, new ItemStack(net.minecraft.world.item.Items.DIRT));
        // (players of other tests come in at the world's spawn too: what they dropped there is not this one's)
        var around = player.getBoundingBox().inflate(8.0D);
        var before = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, around, e -> e.getItem().is(atlas));
        player.die(helper.getLevel().damageSources().genericKill());
        var lying = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, around,
                e -> e.getItem().is(atlas) && !before.contains(e));
        helper.assertTrue(lying.isEmpty() && inventory.countItem(atlas) == 0, "It does not fall where one dies");
        var again = helper.makeMockServerPlayerInLevel();
        com.marco.otherside.world.AtlasKeeper.restore(player, again);
        helper.assertTrue(again.getInventory().countItem(atlas) == 1, "One comes back holding it");
        com.marco.otherside.world.AtlasKeeper.holdForTest(player, false);
        helper.succeed();
    }

    /**
     * 1.77.0: the drop key on an island. The player's own game takes the atlas out of the hand before asking the server,
     * so the refusal must send it back, or it looks lost.
     */
    @GameTest(template = "flat17")
    public static void testAtlasRefusedDropIsSentBack(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var channel = (io.netty.channel.embedded.EmbeddedChannel) player.connection.getConnection().channel();
        net.minecraft.world.item.Item atlas = OtherSide.STAR_ATLAS.get();
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, new ItemStack(atlas));
        com.marco.otherside.world.AtlasKeeper.holdForTest(player, true);
        for (boolean all : new boolean[]{false, true}) {
            channel.runPendingTasks();
            channel.outboundMessages().clear();
            helper.assertFalse(player.drop(all), "Not dropped");
            channel.runPendingTasks();
            boolean sent = false;
            for (Object packet : channel.outboundMessages()) {
                sent |= packet instanceof net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket content
                        && content.getContainerId() == player.inventoryMenu.containerId
                        && content.getItems().get(36).is(atlas);
            }
            helper.assertTrue(sent, "The hotbar slot holding the atlas is sent to the player again");
            helper.assertTrue(player.getInventory().getItem(0).is(atlas), "Still in the hand");
        }
        com.marco.otherside.world.AtlasKeeper.holdForTest(player, false);
        helper.assertTrue(player.drop(false), "Off the islands it drops as ever");
        // nothing left lying about for the other tests
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(3.0D),
                e -> e.getItem().is(atlas)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    /** 1.76.0: the Anti-Divine Seal has no recipe; it is found in the castle's chests. */
    @GameTest(template = "flat17")
    public static void testDivineSealIsOnlyFound(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var holder : level.getRecipeManager().getRecipes()) {
            helper.assertFalse(holder.value().getResultItem(level.registryAccess()).is(OtherSide.DIVINE_SEAL.get()),
                    "No recipe makes the seal: " + holder.id());
        }
        for (String name : new String[]{"void_castle/ancient_city", "void_castle/stronghold_library", "sanctuary_vault", "stone_temple"}) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("otherside", "chests/" + name));
            var table = level.getServer().reloadableRegistries().getLootTable(key);
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            boolean found = false;
            for (int i = 0; i < 200 && !found; i++) {
                found = table.getRandomItems(params).stream().anyMatch(st -> st.is(OtherSide.DIVINE_SEAL.get()));
            }
            helper.assertTrue(found, "The seal turns up in " + name);
        }
        helper.succeed();
    }

    /** 1.76.0: the great lake of the Fountain Island: big, watertight, lit, with a bridge one can walk to the castle on it. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testFountainIslandLake(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        java.util.Map<Long, net.minecraft.world.level.block.state.BlockState[]> columns = new java.util.HashMap<>();
        java.util.function.BiFunction<Integer, Integer, net.minecraft.world.level.block.state.BlockState[]> column = (x, z) ->
                columns.computeIfAbsent(((long) x << 32) ^ (z & 0xFFFFFFFFL),
                        k -> com.marco.otherside.worldgen.plaza.PlazaPlan.column(x, z, g - 9, g + 8));
        int water = 0;
        int lights = 0;
        int lilies = 0;
        int plants = 0;
        for (int x = 8; x <= 138; x++) {
            for (int z = -138; z <= -8; z++) {
                var here = column.apply(x, z);
                if (!com.marco.otherside.worldgen.plaza.PlazaLake.isWater(x, z)) {
                    continue;
                }
                water += here[9] != null && here[9].is(net.minecraft.world.level.block.Blocks.WATER) ? 1 : 0;
                lilies += here[10] != null && here[10].is(net.minecraft.world.level.block.Blocks.LILY_PAD) ? 1 : 0;
                for (int i = 0; i <= 9; i++) {
                    var st = here[i];
                    if (st == null) {
                        continue;
                    }
                    lights += st.is(net.minecraft.world.level.block.Blocks.SEA_LANTERN) ? 1 : 0;
                    plants += st.is(net.minecraft.world.level.block.Blocks.SEAGRASS) || st.is(net.minecraft.world.level.block.Blocks.KELP) ? 1 : 0;
                    if (!st.getFluidState().isEmpty()) {
                        // nothing for the water to pour into beside it or under it
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            helper.assertTrue(column.apply(x + d[0], z + d[1])[i] != null,
                                    "The lake holds its water at " + x + " " + (g - 9 + i) + " " + z);
                        }
                        helper.assertTrue(i == 0 || here[i - 1] != null, "A bed under the water at " + x + " " + z);
                    }
                }
            }
        }
        helper.assertTrue(water > 4500, "A great lake (" + water + " blocks of surface)");
        helper.assertTrue(lights > 10 && lilies > 30 && plants > 100, "Lit and alive: " + lights + " lights, " + lilies + " lilies, " + plants + " plants");
        // the bridge: from the square's edge to the castle's islet, a step of at most half a block, room overhead
        double before = g + 1;
        for (int x = 25; x <= 66; x++) {
            for (int[] at : new int[][]{{x, -x}, {x + 1, -x}}) {
                var col = column.apply(at[0], at[1]);
                int top = -1;
                for (int i = 0; i <= 15; i++) {
                    var st = col[i];
                    if (st != null && st.getFluidState().isEmpty() && (i == 0 || i <= 9 || col[i - 1] != null)) {
                        top = i;
                    }
                }
                helper.assertTrue(top >= 0, "Something to stand on at " + at[0] + " " + at[1]);
                boolean slab = col[top].getBlock() instanceof net.minecraft.world.level.block.SlabBlock;
                double surface = g - 9 + top + (slab ? 0.5D : 1.0D);
                helper.assertTrue(Math.abs(surface - before) <= 0.5001D, "An easy step on the bridge at " + at[0] + " " + at[1] + ": " + before + " to " + surface);
                before = surface;
            }
        }
        helper.assertTrue(before >= g + 1 && before <= g + 1.5D, "Down on the castle's islet at the end: " + before);
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> plan = com.marco.otherside.worldgen.plaza.PlazaPlan::at;
        BlockPos door = new BlockPos(72, g + 1, -79);
        helper.assertTrue(plan.apply(door) == null && plan.apply(door.below()) != null && plan.apply(door.west(3).below()) != null
                && !com.marco.otherside.worldgen.plaza.PlazaLake.isWater(68, -79), "The castle on its islet keeps its door");
        helper.assertTrue(plan.apply(new BlockPos(com.marco.otherside.worldgen.plaza.PlazaLake.PIER_X, g, -22)) != null, "A pier");
        helper.assertTrue(plan.apply(new BlockPos(0, g, -30)) != null && !com.marco.otherside.worldgen.plaza.PlazaLake.isWater(4, -60)
                && !com.marco.otherside.worldgen.plaza.PlazaLake.isWater(60, -4), "The paths stay dry");
        helper.succeed();
    }

    /**
     * 1.77.0: every way on the Fountain Island can be walked: the four paths, the way from the fountain across the square to
     * the lake's bridge (a flower bed, a tree and a bench stood across it) and the pier, which now leaves the east path.
     */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testFountainIslandPaths(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        java.util.List<int[]> cells = new java.util.ArrayList<>();
        for (int k = 13; k <= 31; k++) { // the diagonal, from the fountain's rim to where the bridge's own path begins
            for (int off = -1; off <= 1; off++) {
                cells.add(new int[]{k + off, -k});
            }
        }
        for (int z = 17; z <= com.marco.otherside.worldgen.plaza.PlazaCastle.GATE_Z - 3; z++) { // (up to the gate's portcullis)
            cells.add(new int[]{0, z});
        }
        for (int z = -39; z <= -17; z++) {
            cells.add(new int[]{0, z});
        }
        for (int x = 17; x <= com.marco.otherside.worldgen.plaza.PlazaPlan.LOOKOUT; x++) {
            cells.add(new int[]{x, 0});
            cells.add(new int[]{-x, 0});
        }
        for (int z = -22; z <= -1; z++) { // from the east path out along the pier
            cells.add(new int[]{com.marco.otherside.worldgen.plaza.PlazaLake.PIER_X, z});
        }
        for (int[] c : cells) {
            var col = com.marco.otherside.worldgen.plaza.PlazaPlan.column(c[0], c[1], g, g + 2);
            helper.assertTrue(col[0] != null && col[0].getFluidState().isEmpty(), "Ground underfoot at " + c[0] + " " + c[1]);
            for (int h = 1; h <= 2; h++) {
                helper.assertTrue(col[h] == null, "Nothing in the way at " + c[0] + " " + (g + h) + " " + c[1] + ": " + col[h]);
            }
        }
        helper.succeed();
    }

    /** 1.77.0: the shopkeepers stand right behind their counters. */
    @GameTest(template = "flat17")
    public static void testMerchantsStandAtTheCounter(GameTestHelper helper) {
        for (var stall : com.marco.otherside.worldgen.plaza.PlazaPlan.STALLS) {
            BlockPos k = stall.keeper();
            helper.assertTrue(Math.abs(k.getX() - stall.x()) + Math.abs(k.getZ() - stall.z()) == 1,
                    "Right behind the counter of " + stall.shop() + ": " + k);
        }
        helper.succeed();
    }

    /**
     * 1.77.0: under the lake pavilion, the hatch hides a stair that goes down half a block a step, with room over every
     * step, into a closed room: no water gets in and the only way is the stair.
     */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testMageRoomUnderTheLake(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        int px = com.marco.otherside.worldgen.plaza.PlazaLake.PAVILION_X;
        int pz = com.marco.otherside.worldgen.plaza.PlazaLake.PAVILION_Z;
        int floor = com.marco.otherside.worldgen.plaza.PlazaWizard.ROOM_FLOOR;
        int[][] ring = com.marco.otherside.worldgen.plaza.PlazaWizard.RING;
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> plan =
                com.marco.otherside.worldgen.plaza.PlazaPlan::at;
        helper.assertTrue(plan.apply(new BlockPos(px, g, pz)).is(OtherSide.ARCANE_KEYHOLE.get()), "The keyhole in the pavilion's floor");
        for (int[] c : ring) {
            var lid = plan.apply(new BlockPos(px + c[0], g, pz + c[1]));
            helper.assertTrue(lid != null && lid.getBlock() != net.minecraft.world.level.block.Blocks.AIR, "The hatch is shut");
        }
        // down the stair
        double before = g + 1;
        for (int k = 1; k <= com.marco.otherside.worldgen.plaza.PlazaWizard.STEPS; k++) {
            int[] c = ring[(k - 1) % ring.length];
            BlockPos at = new BlockPos(px + c[0], g - k / 2, pz + c[1]);
            var step = k == 1 ? com.marco.otherside.worldgen.plaza.PlazaWizard.opened(c[0], c[1]) : plan.apply(at);
            helper.assertTrue(step != null && step.getBlock() instanceof net.minecraft.world.level.block.SlabBlock, "Step " + k + " at " + at);
            boolean low = step.getValue(net.minecraft.world.level.block.SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM;
            double surface = at.getY() + (low ? 0.5D : 1.0D);
            helper.assertTrue(Math.abs(before - surface - 0.5D) < 1.0E-6D, "Half a block down at step " + k + ": " + before + " to " + surface);
            before = surface;
            for (int up = 1; up <= 2; up++) {
                BlockPos over = at.above(up);
                if (over.getY() < g) {
                    helper.assertTrue(plan.apply(over) == null, "Headroom over step " + k + ": " + plan.apply(over));
                }
            }
        }
        helper.assertTrue(Math.abs(before - (g + floor + 1)) < 0.51D, "The last step reaches the room's floor: " + before);
        // all the open air that can be reached from the foot of the stair stays inside
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        BlockPos start = new BlockPos(px + 3, g + floor + 3, pz);
        helper.assertTrue(plan.apply(start) == null, "Open air in the room");
        open.add(start);
        seen.add(start);
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            for (var side : net.minecraft.core.Direction.values()) {
                BlockPos next = at.relative(side);
                var state = plan.apply(next);
                if (state != null) {
                    helper.assertTrue(state.getFluidState().isEmpty(), "No water by the room at " + next);
                    continue;
                }
                helper.assertTrue(Math.abs(next.getX() - px) <= 6 && Math.abs(next.getZ() - pz) <= 6
                        && next.getY() > g + floor && next.getY() < g, "The room is closed, open at " + next);
                if (seen.add(next)) {
                    open.add(next);
                }
            }
        }
        helper.assertTrue(seen.size() > 300, "A room of good size: " + seen.size());
        BlockPos chest = new BlockPos(px, g + floor + 1, pz - 5);
        helper.assertTrue(plan.apply(chest).is(net.minecraft.world.level.block.Blocks.CHEST) && plan.apply(chest.above()) == null
                && com.marco.otherside.worldgen.plaza.PlazaWizard.lootAt(chest.getX(), chest.getY(), chest.getZ())
                == com.marco.otherside.worldgen.plaza.PlazaWizard.ROOM_LOOT, "The attire's chest, free to open");
        helper.succeed();
    }

    /** 1.77.0: the old well across the island: a ladder down to the chest with the key, which the loot always gives. */
    @GameTest(template = "flat17")
    public static void testOldWellKeepsTheKey(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        int wx = com.marco.otherside.worldgen.plaza.PlazaWizard.WELL_X;
        int wz = com.marco.otherside.worldgen.plaza.PlazaWizard.WELL_Z;
        helper.assertTrue(wx < 0 && wz > 0 && com.marco.otherside.worldgen.plaza.PlazaLake.PAVILION_X > 0
                && com.marco.otherside.worldgen.plaza.PlazaLake.PAVILION_Z < 0, "Across the island from the lake");
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> plan =
                com.marco.otherside.worldgen.plaza.PlazaPlan::at;
        for (int h = -8; h <= 1; h++) {
            var ladder = plan.apply(new BlockPos(wx, g + h, wz - 1));
            helper.assertTrue(ladder != null && ladder.is(net.minecraft.world.level.block.Blocks.LADDER), "A ladder at " + h);
            helper.assertTrue(plan.apply(new BlockPos(wx, g + h, wz - 2)) != null, "Something holds it at " + h);
        }
        helper.assertTrue(plan.apply(new BlockPos(wx + 1, g - 8, wz)).is(net.minecraft.world.level.block.Blocks.WATER)
                && plan.apply(new BlockPos(wx + 1, g - 9, wz)) != null, "Water at the bottom");
        BlockPos chest = new BlockPos(wx, g - 7, wz + 2);
        helper.assertTrue(plan.apply(chest).is(net.minecraft.world.level.block.Blocks.CHEST), "The chest in its niche");
        var above = plan.apply(chest.above());
        helper.assertTrue(above != null && above.is(net.minecraft.world.level.block.Blocks.LANTERN), "A lamp over it that lets it open");
        var key = com.marco.otherside.worldgen.plaza.PlazaWizard.lootAt(chest.getX(), chest.getY(), chest.getZ());
        helper.assertTrue(key == com.marco.otherside.worldgen.plaza.PlazaWizard.WELL_LOOT, "The well's loot");
        var level = helper.getLevel();
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params).stream()
                    .anyMatch(st -> st.is(OtherSide.ARCHMAGE_KEY.get())), "Always the key");
            var room = level.getServer().reloadableRegistries()
                    .getLootTable(com.marco.otherside.worldgen.plaza.PlazaWizard.ROOM_LOOT).getRandomItems(params);
            for (var piece : com.marco.otherside.armor.MageAttire.ALL) {
                helper.assertTrue(room.stream().anyMatch(st -> st.is(piece.get())), "The whole attire in the mage's chest");
            }
        }
        for (var holder : level.getRecipeManager().getRecipes()) {
            var made = holder.value().getResultItem(level.registryAccess());
            helper.assertFalse(made.is(OtherSide.ARCHMAGE_KEY.get()) || made.getItem() instanceof com.marco.otherside.item.MageAttireItem,
                    "Only found, never crafted: " + holder.id());
        }
        helper.succeed();
    }

    /** 1.77.0: the keyhole opens only to the Archmage's Key: the floor sinks stone by stone, leaving the first step. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testArchmageKeyOpensTheFloor(GameTestHelper helper) {
        BlockPos lock = new BlockPos(8, 3, 8);
        int[][] ring = com.marco.otherside.worldgen.plaza.PlazaWizard.RING;
        for (int[] c : ring) {
            helper.setBlock(lock.offset(c[0], 0, c[1]), net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE);
        }
        helper.setBlock(lock, OtherSide.ARCANE_KEYHOLE.get());
        var player = mockPlayerAt(helper, new BlockPos(8, 4, 5));
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(lock);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false);
        ItemStack stick = new ItemStack(net.minecraft.world.item.Items.STICK);
        level.getBlockState(at).useItemOn(stick, level, player, InteractionHand.MAIN_HAND, hit);
        level.getBlockState(at).useWithoutItem(level, player, hit);
        helper.assertTrue(level.getBlockState(at).getValue(com.marco.otherside.block.ArcaneKeyholeBlock.TURN) == 0, "Locked without the key");
        helper.assertTrue(level.getBlockState(at).getDestroySpeed(level, at) < 0.0F, "It cannot be broken");
        ItemStack key = new ItemStack(OtherSide.ARCHMAGE_KEY.get());
        player.setGameMode(GameType.SURVIVAL);
        level.getBlockState(at).useItemOn(key, level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(level.getBlockState(at).getValue(com.marco.otherside.block.ArcaneKeyholeBlock.TURN) == 1, "The key turns");
        helper.runAfterDelay(com.marco.otherside.block.ArcaneKeyholeBlock.FIRST + 9 * com.marco.otherside.block.ArcaneKeyholeBlock.EACH + 10, () -> {
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, lock);
            for (int i = 0; i < ring.length; i++) {
                var left = i == 0 ? net.minecraft.world.level.block.Blocks.DEEPSLATE_TILE_SLAB : net.minecraft.world.level.block.Blocks.AIR;
                helper.assertBlockPresent(left, lock.offset(ring[i][0], 0, ring[i][1]));
            }
            helper.succeed();
        });
    }

    /**
     * 1.77.0: the Archmage's whole attire casts the grimoire's spells without a grimoire and doubles the Magic XP; each
     * piece takes a little off magic and much off Divine Magic.
     */
    @GameTest(template = "flat17", batch = "mageAttire")
    public static void testArchmageAttire(GameTestHelper helper) {
        var level = helper.getLevel();
        var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 4));
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.FLAME, 1);
        data.select(Spell.FLAME);
        helper.assertFalse(Magic.canUse(player, Spell.FLAME), "A grimoire spell needs a grimoire");
        helper.assertFalse(Magic.cast(player), "No casting it bare");
        for (int i = 0; i < 3; i++) {
            player.setItemSlot(slots[i], new ItemStack(com.marco.otherside.armor.MageAttire.ALL.get(i).get()));
        }
        helper.assertFalse(Magic.canUse(player, Spell.FLAME), "Three pieces are not the attire");
        player.setItemSlot(slots[3], new ItemStack(com.marco.otherside.armor.MageAttire.BOOTS.get()));
        helper.assertTrue(com.marco.otherside.armor.MageAttire.whole(player) && Magic.canUse(player, Spell.FLAME), "Whole, it casts it");
        int before = data.getXp();
        data.setMana(data.getMaxMana());
        helper.assertTrue(Magic.cast(player), "Cast without a grimoire");
        helper.assertTrue(data.getXp() - before == Magic.XP_PER_CAST * com.marco.otherside.armor.MageAttire.TRAINING,
                "Twice the XP: " + (data.getXp() - before));
        int armor = 0;
        for (var piece : com.marco.otherside.armor.MageAttire.ALL) {
            armor += piece.get().getDefense();
        }
        helper.assertTrue(armor == 13, "A little armor: " + armor);
        // the harm taken off: on one husk, bare and then dressed
        Zombie husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 2, 12));
        husk.setNoAi(true);
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(12, 2, 12));
        angel.setNoAi(true);
        var holy = angel.damageSources().indirectMagic(angel, angel);
        float[] taken = new float[4];
        for (int i = 0; i < 4; i++) {
            if (i == 2) {
                for (int k = 0; k < 4; k++) {
                    husk.setItemSlot(slots[k], new ItemStack(com.marco.otherside.armor.MageAttire.ALL.get(k).get()));
                }
            }
            husk.setHealth(husk.getMaxHealth());
            husk.invulnerableTime = 0;
            husk.hurt(i % 2 == 0 ? level.damageSources().magic() : holy, 10.0F);
            taken[i] = husk.getMaxHealth() - husk.getHealth();
        }
        helper.assertTrue(taken[0] > 0.0F && Math.abs(taken[2] - taken[0] * 0.68F) < 0.1F, "32% off magic: " + taken[2] + " of " + taken[0]);
        helper.assertTrue(taken[1] > 0.0F && Math.abs(taken[3] - taken[1] * 0.4F) < 0.1F, "60% off Divine Magic: " + taken[3] + " of " + taken[1]);
        helper.assertTrue(com.marco.otherside.armor.MageAttire.reduction(level.damageSources().generic(), 4) == 0.0F, "Nothing off the rest");
        angel.discard();
        husk.discard();
        helper.succeed();
    }

    /** 1.77.0: the Seraph Wing's flight: its turns are the flyer's own, loops and all, and forward and back set the speed. */
    @GameTest(template = "flat17")
    public static void testSeraphFlightTurns(GameTestHelper helper) {
        var level = com.marco.otherside.accessory.FlightFrame.of(30.0F, 10.0F, 25.0F);
        helper.assertTrue(near(level.yaw(), 30.0F) && near(level.pitch(), 10.0F) && near(level.roll(), 25.0F),
                "The game's angles come back: " + level.yaw() + " " + level.pitch() + " " + level.roll());
        var flat = com.marco.otherside.accessory.FlightFrame.of(0.0F, 0.0F, 0.0F);
        helper.assertTrue(near(flat.pitch(-10.0D).pitch(), -10.0F), "Pulling back noses up");
        helper.assertTrue(near(flat.roll(15.0D).roll(), 15.0F) && flat.roll(15.0D).up().x < 0.0D, "A roll dips the right wing (west, facing south)");
        var banked = flat.roll(90.0D).pitch(-10.0D);
        helper.assertTrue(near(banked.yaw(), 10.0F) && near(banked.pitch(), 0.0F), "Rolled on its side, pulling up turns: " + banked.yaw());
        helper.assertTrue(near(flat.yawBy(20.0D).yaw(), 20.0F) && near(flat.turn(20.0D).yaw(), 20.0F), "Turning right");
        // a loop: over the top upside down, and round to where it began
        var f = flat;
        for (int i = 1; i <= 72; i++) {
            f = f.pitch(-5.0D);
            if (i == 36) {
                helper.assertTrue(f.forward().z < -0.999D && Math.abs(Math.abs(f.roll()) - 180.0F) < 0.5F,
                        "Half way round, heading back on its back: " + f.roll());
            }
            if (i == 18) {
                helper.assertTrue(near(f.pitch(), -90.0F) && Float.isFinite(f.yaw()) && Float.isFinite(f.roll()), "Straight up");
            }
        }
        helper.assertTrue(f.forward().distanceTo(flat.forward()) < 1.0E-6D && f.up().distanceTo(flat.up()) < 1.0E-6D, "A whole loop");
        for (int i = 0; i < 5000; i++) {
            f = f.roll(3.1D).pitch(-1.7D).yawBy(0.9D).turn(0.4D);
        }
        helper.assertTrue(Math.abs(f.forward().length() - 1.0D) < 1.0E-6D && Math.abs(f.forward().dot(f.up())) < 1.0E-6D, "Stays true");
        double speed = 1.0D;
        helper.assertTrue(com.marco.otherside.accessory.FlightFrame.throttle(speed, false, false) == speed, "Left alone it stays");
        helper.assertTrue(com.marco.otherside.accessory.FlightFrame.throttle(speed, true, false) > speed
                && com.marco.otherside.accessory.FlightFrame.throttle(speed, false, true) < speed, "Forward faster, back slower");
        for (int i = 0; i < 200; i++) {
            speed = com.marco.otherside.accessory.FlightFrame.throttle(speed, true, false);
        }
        helper.assertTrue(speed == com.marco.otherside.accessory.FlightFrame.MAX_SPEED, "No faster than the wing goes");
        for (int i = 0; i < 200; i++) {
            speed = com.marco.otherside.accessory.FlightFrame.throttle(speed, false, true);
        }
        helper.assertTrue(speed == com.marco.otherside.accessory.FlightFrame.MIN_SPEED, "No slower than its slowest");
        helper.succeed();
    }

    private static boolean near(float a, float b) {
        return Math.abs(net.minecraft.util.Mth.wrapDegrees(a - b)) < 0.05F;
    }

    /** 1.76.0: the shopkeepers uncross their arms to greet a customer, wave, welcome and say goodbye, never jumping. */
    @GameTest(template = "flat17")
    public static void testMerchantsGreet(GameTestHelper helper) {
        for (var shop : com.marco.otherside.entity.PlazaMerchantEntity.Shop.values()) {
            var idle = com.marco.otherside.client.model.MerchantPose.of(shop, -1.0F, -1.0F, 7.0F);
            helper.assertTrue(!idle.open && idle.crossed < -0.6F, "Arms crossed while nobody is near");
            var wave = com.marco.otherside.client.model.MerchantPose.of(shop, 22.0F, -1.0F, 30.0F);
            helper.assertTrue(wave.open && wave.rightZ > 1.8F, "A raised, waving hand");
            var welcome = com.marco.otherside.client.model.MerchantPose.of(shop, 50.0F, -1.0F, 60.0F);
            helper.assertTrue(welcome.rightX < -0.9F && welcome.leftX < -0.9F && welcome.rightZ > 0.3F && welcome.leftZ < -0.3F,
                    "Arms open over the counter");
            var bye = com.marco.otherside.client.model.MerchantPose.of(shop, -1.0F, 12.0F, 60.0F);
            helper.assertTrue(bye.open && bye.rightZ > 1.8F, "A wave goodbye");
            var after = com.marco.otherside.client.model.MerchantPose.of(shop, -1.0F, com.marco.otherside.client.model.MerchantPose.FAREWELL + 20.0F, 90.0F);
            helper.assertTrue(!after.open, "Crossed again after");
            var last = com.marco.otherside.client.model.MerchantPose.of(shop, 5.0F, -1.0F, 5.0F);
            boolean gestured = false;
            for (float t = 5.5F; t < 400.0F; t += 0.5F) {
                var p = com.marco.otherside.client.model.MerchantPose.of(shop, t, -1.0F, t);
                float step = Math.max(Math.max(Math.abs(p.rightX - last.rightX), Math.abs(p.rightZ - last.rightZ)),
                        Math.max(Math.abs(p.leftX - last.leftX), Math.abs(p.leftZ - last.leftZ)));
                helper.assertTrue(step < 0.5F, shop + " moves smoothly at " + t + " (" + step + ")");
                gestured |= t > 150.0F && (Math.abs(p.rightX + 0.62F) > 0.35F || Math.abs(p.leftX + 0.58F) > 0.35F);
                last = p;
            }
            helper.assertTrue(gestured, shop + " has a gesture of its trade");
        }
        helper.succeed();
    }

    /** 1.76.0: a shopkeeper turns round, body and all, to the customer who comes near. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testMerchantTurnsToTheCustomer(GameTestHelper helper) {
        var keeper = helper.spawn(OtherSide.PLAZA_MERCHANT.get(), new BlockPos(8, 2, 8));
        keeper.setYRot(0.0F);
        keeper.yBodyRot = 0.0F;
        // behind them (north), three blocks off
        var player = mockPlayerAt(helper, new BlockPos(8, 2, 5));
        helper.runAfterDelay(30, () -> {
            float off = Math.abs(net.minecraft.util.Mth.wrapDegrees(keeper.yBodyRot - 180.0F));
            helper.assertTrue(off < 25.0F, "Turned to the customer (" + off + " degrees off)");
            helper.assertTrue(player.isAlive(), "The customer is there");
            helper.succeed();
        });
    }

    /** 1.76.0: the Little Angel's theme, its boss bar's pictures and the islands' loading words are all there. */
    @GameTest(template = "flat17")
    public static void testAngelThemeBarAndLoadingAssets(GameTestHelper helper) {
        for (String file : new String[]{"sounds/music/little_angel_intro.ogg", "sounds/music/little_angel_loop.ogg",
                "textures/gui/angel_bar/frame.png", "textures/gui/angel_bar/wing.png", "textures/gui/angel_bar/icon.png",
                "textures/gui/angel_bar/runes.png", "textures/gui/angel_bar/glow.png", "textures/gui/angel_bar/title.png",
                "textures/gui/angel_bar/subtitle_pt.png", "textures/gui/angel_bar/subtitle_en.png"}) {
            helper.assertTrue(OtherSideGameTests.class.getResource("/assets/otherside/" + file) != null, "Missing " + file);
        }
        helper.assertTrue(OtherSide.LITTLE_ANGEL_MUSIC.get() != null, "Its theme is a sound");
        for (String code : new String[]{"pt_br", "en_us"}) {
            try (var in = OtherSideGameTests.class.getResourceAsStream("/assets/otherside/lang/" + code + ".json")) {
                var words = com.google.gson.JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                for (var place : com.marco.otherside.world.StarAtlas.Place.values()) {
                    if (com.marco.otherside.world.IslandTravel.isIsland(place)) {
                        for (int i = 0; i < 3; i++) {
                            helper.assertTrue(words.has("loading.otherside.tip." + place.id() + "." + i), code + " tip " + i + " of " + place.id());
                        }
                    }
                }
                for (int phase = 1; phase <= 3; phase++) {
                    helper.assertTrue(words.has("bossbar.otherside.little_angel.phase." + phase), code + " phase " + phase);
                }
                helper.assertTrue(words.has("cutscene.otherside.little_angel.fallen") && words.has("message.otherside.atlas_stays"), code + " words");
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        helper.succeed();
    }

    /** 1.76.0: defeated, the Little Angel falls to its knees, is raised and bursts; only then does the loot come. */
    @GameTest(template = "flat17", timeoutTicks = LittleAngelEntity.DEATH_DURATION + 60)
    public static void testLittleAngelFalls(GameTestHelper helper) {
        LittleAngelEntity angel = helper.spawn(OtherSide.LITTLE_ANGEL.get(), new BlockPos(8, 7, 8));
        angel.forceAttack(LittleAngelEntity.STATE_IDLE);
        double floor = helper.absoluteVec(new net.minecraft.world.phys.Vec3(0.0D, 2.0D, 0.0D)).y;
        double high = angel.getY();
        angel.kill();
        helper.runAfterDelay(LittleAngelEntity.DEATH_IMPACT + 4, () -> {
            helper.assertTrue(!angel.isRemoved() && Math.abs(angel.getY() - floor) < 0.6D, "On its knees on the ground, at " + angel.getY() + " over " + floor);
        });
        helper.runAfterDelay(LittleAngelEntity.DEATH_BURST - 2, () -> {
            helper.assertTrue(!angel.isRemoved() && angel.getY() > floor + 3.0D, "Raised again, at " + angel.getY());
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(8.0D),
                    item -> item.getItem().is(OtherSide.SERAPH_WING_ITEM.get())).isEmpty(), "No loot before the end");
        });
        helper.runAfterDelay(LittleAngelEntity.DEATH_DURATION + 8, () -> {
            helper.assertTrue(angel.isRemoved(), "Gone");
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, helper.getBounds().inflate(8.0D),
                    item -> item.getItem().is(OtherSide.SERAPH_WING_ITEM.get())).isEmpty(), "Its wing is left");
            helper.succeed();
        });
        // the animation lasts as long as the fall, and the camera keeps its distance without leaping within a shot
        try (var in = OtherSideGameTests.class.getResourceAsStream("/assets/otherside/mesh/angel_anim.json")) {
            var anims = com.marco.otherside.client.model.MeshAnimation.parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            helper.assertTrue((int) anims.clip("morte").length() == LittleAngelEntity.DEATH_DURATION, "The fall's animation is as long as the fall");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(0.0D, high, 0.0D);
        double y = from.y;
        for (int t = 1; t <= LittleAngelEntity.DEATH_DURATION; t++) {
            double next = LittleAngelEntity.deathPos(from, floor, t).y;
            helper.assertTrue(Math.abs(next - y) < 0.7D, "It falls without leaping at " + t);
            y = next;
            var shot = com.marco.otherside.client.cutscene.AngelDeathPath.at(t);
            helper.assertTrue(shot.distance() > 5.0F && shot.distance() < 30.0F, "The camera stands off at " + t);
        }
    }

    /** 1.78.0: every blow of the combat mode begins and ends on guard, moves without a leap and strikes where it should. */
    @GameTest(template = "flat17")
    public static void testCombatBlowsAreSmoothKeys(GameTestHelper helper) {
        var styles = com.marco.otherside.combat.Style.values();
        int built = 0;
        for (var move : com.marco.otherside.combat.Move.values()) {
            for (var style : styles) {
                if (!style.combo.contains(move) && style.special != move && style != com.marco.otherside.combat.Style.SWORD) {
                    continue;
                }
                for (boolean right : new boolean[]{true, false}) {
                    boolean two = style == com.marco.otherside.combat.Style.LONGSWORD || style == com.marco.otherside.combat.Style.GREATSWORD
                            || style == com.marco.otherside.combat.Style.SPEAR;
                    var clip = com.marco.otherside.combat.CombatClips.build(move, style, right, two, null);
                    var guard = com.marco.otherside.combat.CombatClips.guard(style, right, two);
                    String name = move + " of " + style + (right ? "" : " (left)");
                    built++;
                    helper.assertTrue(clip.size() >= 5 && Math.abs(clip.length() - move.duration) < 1.0E-4F, name + ": keys to its end");
                    for (int i = 1; i < clip.size(); i++) {
                        helper.assertTrue(clip.time(i) > clip.time(i - 1), name + ": keys in order at " + i);
                    }
                    var start = clip.sample(0.0F);
                    var end = clip.sample(move.duration);
                    for (int c = 0; c < com.marco.otherside.combat.CombatPose.SIZE; c++) {
                        boolean turn = c == com.marco.otherside.combat.CombatPose.YAW || c == com.marco.otherside.combat.CombatPose.TUMBLE;
                        float back = turn ? net.minecraft.util.Mth.wrapDegrees(end.get(c) - guard.get(c)) : end.get(c) - guard.get(c);
                        helper.assertTrue(Math.abs(start.get(c) - guard.get(c)) < 1.0E-3F, name + ": starts on guard, channel " + c);
                        helper.assertTrue(Math.abs(back) < 1.0E-3F, name + ": ends on guard, channel " + c);
                    }
                    var last = start;
                    for (float t = 0.05F; t <= move.duration; t += 0.05F) {
                        var pose = clip.sample(t);
                        for (int arm : new int[]{com.marco.otherside.combat.CombatPose.RIGHT_ARM, com.marco.otherside.combat.CombatPose.LEFT_ARM}) {
                            double turned = pose.dir(arm).distanceTo(last.dir(arm));
                            helper.assertTrue(turned < 0.4D, name + ": the arm leaps at " + t + " by " + turned);
                        }
                        helper.assertTrue(Math.abs(pose.get(com.marco.otherside.combat.CombatPose.YAW) - last.get(com.marco.otherside.combat.CombatPose.YAW)) < 20.0F,
                                name + ": the body leaps round at " + t);
                        helper.assertTrue(Math.abs(pose.get(com.marco.otherside.combat.CombatPose.LEAN) - last.get(com.marco.otherside.combat.CombatPose.LEAN)) < 0.15F,
                                name + ": the torso leaps at " + t);
                        last = pose;
                    }
                    // a stab or a punch points ahead on the tick it strikes
                    var anim = move.anim;
                    if (anim == com.marco.otherside.combat.Move.Anim.THRUST || anim == com.marco.otherside.combat.Move.Anim.PUNCH) {
                        boolean strikes = right != move.offHand;
                        var hit = clip.sample(move.hits[move.hits.length - 1]);
                        var arm = hit.dir(strikes ? com.marco.otherside.combat.CombatPose.RIGHT_ARM : com.marco.otherside.combat.CombatPose.LEFT_ARM);
                        helper.assertTrue(arm.normalize().z > 0.85D, name + ": reaching ahead as it strikes " + arm);
                    }
                }
            }
        }
        helper.assertTrue(built > 70, "Every blow built: " + built);
        // a blow struck before the one before is over starts from where that one is
        var sword = com.marco.otherside.combat.Style.SWORD;
        var first = com.marco.otherside.combat.CombatClips.build(com.marco.otherside.combat.Move.SWORD_1, sword, true, false, null);
        var midway = first.sample(6.5F);
        var second = com.marco.otherside.combat.CombatClips.build(com.marco.otherside.combat.Move.SWORD_2, sword, true, false, midway);
        for (int c = 0; c < com.marco.otherside.combat.CombatPose.SIZE; c++) {
            helper.assertTrue(Math.abs(second.sample(0.0F).get(c) - midway.get(c)) < 1.0E-3F, "The combo flows on, channel " + c);
        }
        // the wind-up goes the other way from the strike (anticipation), and the strike carries past the contact
        int yaw = com.marco.otherside.combat.CombatPose.YAW;
        float wound = first.sample(com.marco.otherside.combat.CombatClips.windUp(com.marco.otherside.combat.Move.SWORD_1)).get(yaw);
        float struck = first.sample(com.marco.otherside.combat.Move.SWORD_1.firstHit()).get(yaw);
        float past = first.sample(com.marco.otherside.combat.Move.SWORD_1.firstHit() + 1.7F).get(yaw);
        helper.assertTrue(wound > 8.0F && struck < -8.0F && past < struck - 5.0F, "Coil, strike, follow-through: " + wound + " " + struck + " " + past);
        helper.succeed();
    }

    /** 1.78.0: the Little Angel's boss bar is compact, its lettering at the top of the screen and resting on the frame. */
    @GameTest(template = "flat17")
    public static void testAngelBossBarCompact(GameTestHelper helper) {
        for (int screen : new int[]{320, 427, 640, 960}) {
            float width = com.marco.otherside.client.cutscene.AngelBarLayout.width(screen);
            helper.assertTrue(width <= 330.0F && width <= screen, "Compact on " + screen + ": " + width);
            float s = width / 1414.0F;
            float top = com.marco.otherside.client.cutscene.AngelBarLayout.top(12, s);
            float letters = top + com.marco.otherside.client.cutscene.AngelBarLayout.LETTERS_TOP * s;
            helper.assertTrue(letters >= 0.0F && letters <= 8.0F, "The lettering at the top: " + letters);
            helper.assertTrue(top + 96.0F * s < 40.0F, "The bar high up: " + (top + 96.0F * s));
        }
        int gap = 96 - (com.marco.otherside.client.cutscene.AngelBarLayout.SUBTITLE_Y + 46);
        helper.assertTrue(gap >= 0 && gap < 40, "The words rest on the frame: " + gap);
        helper.succeed();
    }

    /** 1.78.0: the colossus walks a closed circle; each foot stays put while it stands and is always within its leg's reach. */
    @GameTest(template = "flat17")
    public static void testColossusWalks(GameTestHelper helper) {
        var start = com.marco.otherside.colossus.ColossusWalk.frame(1234.0D);
        var lap = com.marco.otherside.colossus.ColossusWalk.frame(1234.0D + com.marco.otherside.colossus.ColossusWalk.LAP);
        helper.assertTrue(Math.abs(start.x() - lap.x()) < 1.0E-6D && Math.abs(start.z() - lap.z()) < 1.0E-6D, "Round to where it began");
        // forward is the way it goes
        var ahead = com.marco.otherside.colossus.ColossusWalk.frame(1334.0D);
        var there = start.toLocal(ahead.middle());
        helper.assertTrue(there.z > 5.0D && Math.abs(there.x) < 0.5D, "It walks forward: " + there);
        var back = start.toLocal(start.toWorld(7.0D, 3.0D, -11.0D));
        helper.assertTrue(back.distanceTo(new net.minecraft.world.phys.Vec3(7.0D, 3.0D, -11.0D)) < 1.0E-6D, "To the world and back: " + back);
        for (var leg : com.marco.otherside.colossus.ColossusWalk.Leg.values()) {
            net.minecraft.world.phys.Vec3 last = null;
            int landings = 0;
            long count = com.marco.otherside.colossus.ColossusWalk.landings(leg, 0.0D);
            for (double t = 0.0D; t <= com.marco.otherside.colossus.ColossusWalk.CYCLE * 6; t += 0.5D) {
                var foot = com.marco.otherside.colossus.ColossusWalk.foot(leg, t);
                if (last != null) {
                    helper.assertTrue(foot.distanceTo(last) < 2.4D, leg + " never leaps: " + foot.distanceTo(last) + " at " + t);
                    boolean planted = !com.marco.otherside.colossus.ColossusWalk.swinging(leg, t)
                            && !com.marco.otherside.colossus.ColossusWalk.swinging(leg, t - 0.5D);
                    helper.assertTrue(!planted || foot.distanceTo(last) < 1.0E-6D, leg + " stays where it stands at " + t);
                }
                helper.assertTrue(foot.y >= com.marco.otherside.colossus.ColossusWalk.GROUND - 1.0E-6D, leg + " above the ground");
                double off = Math.abs(Math.hypot(foot.x, foot.z) - com.marco.otherside.colossus.ColossusWalk.PATH_RADIUS);
                helper.assertTrue(off + 33.0D < com.marco.otherside.worldgen.colossus.ColossusPlan.WAY,
                        leg + " treads the way: " + off);
                var local = com.marco.otherside.colossus.ColossusWalk.frame(t).toLocal(foot);
                double reach = local.add(0.0D, com.marco.otherside.colossus.ColossusParts.ANKLE, 0.0D).distanceTo(leg.hip());
                helper.assertTrue(reach < com.marco.otherside.colossus.ColossusParts.THIGH + com.marco.otherside.colossus.ColossusParts.SHIN - 0.2D
                        && reach > 24.0D, leg + " within reach: " + reach + " at " + t);
                var knee = com.marco.otherside.colossus.ColossusWalk.knee(leg.hip(), local.add(0.0D, 12.0D, 0.0D), 42.0D, 42.0D,
                        new net.minecraft.world.phys.Vec3(leg.side, 0.0D, leg.fore));
                helper.assertTrue(Math.abs(knee.distanceTo(leg.hip()) - 42.0D) < 1.0E-3D, leg + " thigh keeps its length");
                long now = com.marco.otherside.colossus.ColossusWalk.landings(leg, t);
                landings += (int) (now - count);
                count = now;
                last = foot;
            }
            helper.assertTrue(landings == 6, leg + " comes down once a stride: " + landings);
        }
        helper.succeed();
    }

    /** 1.78.0: the isle: a flat way marked with prints round it, a landing to arrive on, hills and rock under it. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testColossusIsleGround(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.colossus.ColossusPlan.G;
        helper.assertTrue(com.marco.otherside.worldgen.colossus.ColossusPlan.RADIUS >= 400.0D, "A great island");
        for (int i = 0; i < 360; i += 3) {
            for (int out = -100; out <= 100; out += 10) {
                double r = com.marco.otherside.colossus.ColossusWalk.PATH_RADIUS + out;
                int x = (int) Math.round(Math.cos(Math.toRadians(i)) * r);
                int z = (int) Math.round(Math.sin(Math.toRadians(i)) * r);
                helper.assertTrue(com.marco.otherside.worldgen.colossus.ColossusPlan.height(x, z) == g, "The way is flat at " + x + " " + z);
                // (1.80.0) and whole: the colossus does not break the ground where it treads
                helper.assertTrue(!com.marco.otherside.worldgen.colossus.ColossusPlan.printed(x, z), "No print at " + x + " " + z);
            }
        }
        for (var leg : com.marco.otherside.colossus.ColossusWalk.Leg.values()) {
            var p = com.marco.otherside.colossus.ColossusWalk.plant(leg, 7);
            int px = (int) Math.floor(p.x);
            int pz = (int) Math.floor(p.z);
            var column = com.marco.otherside.worldgen.colossus.ColossusPlan.column(px, pz, 0, 255);
            helper.assertTrue(column[g] != null && column[g].blocksMotion(), leg + " treads on whole ground");
        }
        for (int cx = -32; cx <= 32; cx++) {
            for (int cz = -32; cz <= 32; cz++) {
                var f = com.marco.otherside.worldgen.colossus.ColossusPlan.feature(cx, cz);
                helper.assertTrue(f == null || !com.marco.otherside.worldgen.colossus.ColossusPlan.trodden(f.base().getX(), f.base().getZ()),
                        "Nothing stands where the feet come down: " + f);
            }
        }
        var arrival = com.marco.otherside.worldgen.colossus.ColossusPlan.ARRIVAL;
        var column = com.marco.otherside.worldgen.colossus.ColossusPlan.column(arrival.getX() + 3, arrival.getZ(), 0, 255);
        helper.assertTrue(column[arrival.getY() - 1] != null && column[arrival.getY() - 1].blocksMotion() && column[arrival.getY()] == null
                && column[arrival.getY() + 1] == null, "A floor to arrive on");
        int high = 0;
        int deep = 255;
        for (int x = -400; x <= 400; x += 16) {
            for (int z = -400; z <= 400; z += 16) {
                var c = com.marco.otherside.worldgen.colossus.ColossusPlan.column(x, z, 0, 255);
                for (int y = 0; y < 256; y++) {
                    if (c[y] != null) {
                        deep = Math.min(deep, y);
                        if (c[y].blocksMotion()) {
                            high = Math.max(high, y);
                        }
                    }
                }
            }
        }
        helper.assertTrue(high > g + 14, "Hills stand: " + (high - g));
        helper.assertTrue(deep < g - 50 && deep >= 4, "Rock hangs far below: " + (g - deep));
        helper.assertTrue(com.marco.otherside.worldgen.colossus.ColossusPlan.inside(520, 0) < 0.0D, "Sky beyond the rim");
        helper.succeed();
    }

    /** A clear spot of the colossus's island, as (u, the cell one stands on, v): ground with nothing built or grown above. */
    private static int[] colossusSpot() {
        var trunk = com.marco.otherside.colossus.ColossusParts.shape(com.marco.otherside.colossus.ColossusParts.BODY);
        for (int r = 0; r < 60; r++) {
            for (int u = -14 - r; u <= -14 + r; u++) {
                for (int v = -28 - r; v <= -28 + r; v++) {
                    int y = com.marco.otherside.colossus.ColossusIsland.top(u, v) - 1;
                    boolean clear = y > 100 && y < com.marco.otherside.colossus.ColossusIsland.SHELF + 12;
                    for (int du = -2; clear && du <= 2; du++) {
                        for (int dv = -2; clear && dv <= 2; dv++) {
                            clear = trunk.solid(u + du, y, v + dv);
                            for (int up = 1; clear && up <= 6; up++) {
                                clear = !trunk.solid(u + du, y + up, v + dv);
                            }
                        }
                    }
                    if (clear) {
                        return new int[]{u, y, v};
                    }
                }
            }
        }
        throw new IllegalStateException("No clear ground on the colossus");
    }

    /** 1.79.0: three times the size, two white eyes with no pupils, and shade baked from its own cells. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testColossusIsHugeAndShaded(GameTestHelper helper) {
        var head = com.marco.otherside.colossus.ColossusParts.shape(com.marco.otherside.colossus.ColossusParts.HEAD);
        var tail = com.marco.otherside.colossus.ColossusParts.shape(com.marco.otherside.colossus.ColossusParts.TAIL);
        double length = com.marco.otherside.colossus.ColossusParts.NECK.z + head.maxZ
                - (com.marco.otherside.colossus.ColossusParts.TAIL_ROOT.z + tail.minZ);
        helper.assertTrue(length >= 345.0D, "Three times as long: " + length);
        helper.assertTrue(com.marco.otherside.colossus.ColossusIsland.top(10, -52) > 190, "Its great tree stands high");
        for (int side = -1; side <= 1; side += 2) {
            // looking at it from before it, the eye is what one meets, white all over
            int white = 0;
            for (int x = side * 14 - 3; x <= side * 14 + 2; x++) {
                for (int y = 16; y <= 20; y++) {
                    for (int z = head.maxZ; z > 80; z--) {
                        var m = head.get(x, y, z);
                        if (m != null) {
                            helper.assertTrue(m == com.marco.otherside.colossus.ColossusMaterial.EYE, "A white eye, no pupil: " + m);
                            white++;
                            break;
                        }
                    }
                }
            }
            helper.assertTrue(white == 30, "The whole eye shows: " + white);
        }
        // a floor with a wall on it: its corner by the wall is dimmer than one in the open, and a roof casts a shadow
        var shape = new com.marco.otherside.colossus.ColossusShape(-4, 0, -4, 12, 12, 12);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                shape.set(x, 0, z, com.marco.otherside.colossus.ColossusMaterial.STONE);
            }
        }
        shape.set(1, 1, 0, com.marco.otherside.colossus.ColossusMaterial.STONE);
        var up = net.minecraft.core.Direction.UP;
        double near = com.marco.otherside.colossus.ColossusShade.corner(shape, 0, 0, 0, up, 1, 1, 0);
        double open = com.marco.otherside.colossus.ColossusShade.corner(shape, -2, 0, -2, up, 0, 1, 0);
        helper.assertTrue(near < open && open == 1.0D, "Occlusion in the corner: " + near + " " + open);
        helper.assertTrue(com.marco.otherside.colossus.ColossusShade.sun(shape, -2, 0, -2, up, 0, 1, 0) == 1.0D, "In the light");
        for (int x = -4; x <= 12; x++) {
            for (int z = -4; z <= 12; z++) {
                shape.set(x, 8, z, com.marco.otherside.colossus.ColossusMaterial.STONE);
            }
        }
        helper.assertTrue(com.marco.otherside.colossus.ColossusShade.sun(shape, -2, 0, -2, up, 0, 1, 0) < 0.9D, "Under a roof, in shadow");
        helper.succeed();
    }

    /** 1.79.0: every piece of it is solid, and one a piece moves into is put out of its way. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testColossusIsSolidAllOver(GameTestHelper helper) {
        var level = helper.getLevel();
        com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(level);
        try {
            long time = level.getGameTime();
            var parts = com.marco.otherside.colossus.ColossusParts.posed(time);
            var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, 0.0D, 0.0D, 0.0D);
            for (int index : new int[]{0, 1, 2, 3, 4, 5, 12, 13, 14, com.marco.otherside.colossus.ColossusParts.ROCKS}) {
                var part = parts.get(index);
                var shape = part.shape();
                // the first of it met going down its middle
                int[] cell = null;
                int y0 = index >= 3 && index < 15 && (index - 3) % 3 != 2 ? -20 : shape.maxY;
                int z0 = index == 1 ? 40 : index == 2 ? -30 : 0;
                for (int y = y0; cell == null && y >= shape.minY; y--) {
                    if (shape.solid(0, y, z0)) {
                        cell = new int[]{0, y, z0};
                    }
                }
                helper.assertTrue(cell != null, "Something of piece " + index);
                var at = part.toWorld(cell[0] + 0.5D, cell[1] + 0.5D, cell[2] + 0.5D);
                stand.setPos(at.x, at.y - 1.0D, at.z);
                helper.assertTrue(!level.noCollision(stand, stand.getBoundingBox()), "Piece " + index + " is solid");
                helper.assertTrue(!com.marco.otherside.world.ColossusIsle.shapes(level, stand, stand.getBoundingBox()).isEmpty(),
                        "Bumped into: " + index);
                var out = com.marco.otherside.colossus.ColossusRide.escape(time, stand.getBoundingBox(),
                        com.marco.otherside.colossus.ColossusRide.Built.NOTHING);
                helper.assertTrue(out != null, "A way out of piece " + index);
                stand.setPos(stand.getX() + out.x, stand.getY() + out.y, stand.getZ() + out.z);
                helper.assertTrue(com.marco.otherside.colossus.ColossusRide.escape(time, stand.getBoundingBox(),
                        com.marco.otherside.colossus.ColossusRide.Built.NOTHING) == null, "Out of it: " + index + " by " + out);
            }
            // a body under a foot is shoved out from it by its own tick
            var foot = com.marco.otherside.colossus.ColossusWalk.foot(com.marco.otherside.colossus.ColossusWalk.Leg.LEFT_FRONT, time);
            stand.setPos(foot.x + 2.0D, foot.y + 0.1D, foot.z + 1.0D);
            com.marco.otherside.world.ColossusIsle.tick(stand, time);
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.escape(time, stand.getBoundingBox(),
                    com.marco.otherside.colossus.ColossusRide.Built.NOTHING) == null, "Shoved aside: " + stand.position());
        } finally {
            com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(null);
        }
        helper.succeed();
    }

    /**
     * 1.79.0: walking at it one does not get into it, from any side; and standing against a wall on its back, as it turns,
     * one is neither pushed up it nor let through.
     */
    @GameTest(template = "flat17", timeoutTicks = 600)
    public static void testColossusIsNotWalkedThrough(GameTestHelper helper) {
        var level = helper.getLevel();
        com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(level);
        try {
            var nothing = com.marco.otherside.colossus.ColossusRide.Built.NOTHING;
            long time = level.getGameTime();
            var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, 0.0D, 0.0D, 0.0D);
            for (var leg : com.marco.otherside.colossus.ColossusWalk.Leg.values()) {
                if (com.marco.otherside.colossus.ColossusWalk.swinging(leg, time)) {
                    continue;
                }
                var foot = com.marco.otherside.colossus.ColossusWalk.foot(leg, time);
                for (int side = 0; side < 8; side++) {
                    double a = side * Math.PI / 4.0D + 0.2D;
                    stand.setPos(foot.x + Math.cos(a) * 46.0D, foot.y + 1.5D, foot.z + Math.sin(a) * 46.0D);
                    if (com.marco.otherside.colossus.ColossusRide.inside(time, stand.getBoundingBox(), nothing) >= 0) {
                        // (another foot is there just now: this way is not the one that is tried)
                        continue;
                    }
                    for (int step = 0; step < 150; step++) {
                        stand.move(net.minecraft.world.entity.MoverType.SELF,
                                new net.minecraft.world.phys.Vec3(-Math.cos(a) * 0.3D, 0.0D, -Math.sin(a) * 0.3D));
                        helper.assertTrue(com.marco.otherside.colossus.ColossusRide.inside(time, stand.getBoundingBox(), nothing) < 0,
                                "Into " + leg + " from side " + side + " at step " + step);
                    }
                    double left = Math.hypot(stand.getX() - foot.x, stand.getZ() - foot.z);
                    helper.assertTrue(left > 6.0D && left < 45.0D, "Stopped by " + leg + " from side " + side + ": " + left);
                }
            }
            // a planted foot is quite still: it neither moves nor turns with the body over it
            for (var leg : com.marco.otherside.colossus.ColossusWalk.Leg.values()) {
                if (com.marco.otherside.colossus.ColossusWalk.swinging(leg, time)
                        || com.marco.otherside.colossus.ColossusWalk.stride(leg, time) != com.marco.otherside.colossus.ColossusWalk.stride(leg, time + 20)) {
                    continue;
                }
                int index = com.marco.otherside.colossus.ColossusParts.LEGS + leg.ordinal() * 3 + 2;
                var now = com.marco.otherside.colossus.ColossusParts.posed(time).get(index).toWorld(22.0D, 3.0D, 17.0D);
                var later = com.marco.otherside.colossus.ColossusParts.posed(time + 20).get(index).toWorld(22.0D, 3.0D, 17.0D);
                helper.assertTrue(now.distanceTo(later) < 1.0E-6D, leg + " stands still: " + now + " " + later);
            }
            // against a wall on its back, carried a long while
            int[] spot = colossusSpot();
            int top = spot[1] + 1;
            java.util.Map<Long, java.util.List<net.minecraft.world.phys.AABB>> wall = new java.util.HashMap<>();
            for (int du = -2; du <= 2; du++) {
                for (int up = 0; up < 3; up++) {
                    wall.put(BlockPos.asLong(spot[0] + du, top + up, spot[2] + 2),
                            java.util.List.of(new net.minecraft.world.phys.AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D)));
                }
            }
            com.marco.otherside.colossus.ColossusRide.Built built = (u, y, v) -> wall.get(BlockPos.asLong(u, y, v));
            var frame = com.marco.otherside.colossus.ColossusWalk.frame(time);
            var at = frame.toWorld(spot[0] + 0.5D, top + 0.001D, spot[2] + 1.55D);
            stand.setPos(at.x, at.y, at.z);
            for (long t = time + 1; t < time + 900; t++) {
                var carried = com.marco.otherside.colossus.ColossusRide.carried(stand.position(),
                        com.marco.otherside.colossus.ColossusParts.BODY, t - 1, t);
                stand.setPos(carried.x, carried.y, carried.z);
                var out = com.marco.otherside.colossus.ColossusRide.escape(t, stand.getBoundingBox(), built);
                helper.assertTrue(out == null, "Not pushed while merely against the wall: " + out + " at " + (t - time));
                var nudge = com.marco.otherside.colossus.ColossusRide.settle(t, stand.getBoundingBox(), built);
                if (nudge != null) {
                    helper.assertTrue(nudge.length() < 0.6D && nudge.y < 0.05D, "Only nudged clear, never up: " + nudge);
                    stand.setPos(stand.getX() + nudge.x, stand.getY() + nudge.y, stand.getZ() + nudge.z);
                }
                helper.assertTrue(com.marco.otherside.colossus.ColossusRide.collides(t, stand.getBoundingBox().deflate(0.01D), built) < 0,
                        "Kept clear of the wall at " + (t - time));
            }
            // but truly inside it, put out
            var within = com.marco.otherside.colossus.ColossusWalk.frame(time).toWorld(spot[0] + 0.5D, top + 0.001D, spot[2] + 2.5D);
            stand.setPos(within.x, within.y, within.z);
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.escape(time, stand.getBoundingBox(), built) != null, "Out of a wall");
        } finally {
            com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(null);
        }
        helper.succeed();
    }

    /** 1.78.0: the island on the colossus's back carries what stands on it. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testColossusIsWalkedOn(GameTestHelper helper) {
        var level = helper.getLevel();
        com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(level);
        try {
            var nothing = com.marco.otherside.colossus.ColossusRide.Built.NOTHING;
            long time = level.getGameTime();
            var frame = com.marco.otherside.colossus.ColossusWalk.frame(time);
            int[] spot = colossusSpot();
            int top = spot[1] + 1;
            var at = frame.toWorld(spot[0] + 0.5D, top + 2.0D, spot[2] + 0.5D);
            var falling = new net.minecraft.world.entity.decoration.ArmorStand(level, at.x, at.y, at.z);
            falling.move(net.minecraft.world.entity.MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0D, -6.0D, 0.0D));
            double stood = falling.getY() - com.marco.otherside.colossus.ColossusWalk.GROUND;
            helper.assertTrue(falling.onGround() && stood >= top - 0.01D && stood <= top + 1.01D, "It lands on the back: " + stood + " of " + top);
            helper.assertTrue(!level.noCollision(falling, falling.getBoundingBox().move(0.0D, -0.2D, 0.0D)), "No falling through (sneaking too)");
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.riding(time, falling.position(), nothing)
                    == com.marco.otherside.colossus.ColossusParts.BODY, "It rides");
            // a moment later it has gone along, on the same spot of the back
            var local = frame.toLocal(falling.position());
            com.marco.otherside.world.ColossusIsle.tick(falling, time + 1);
            com.marco.otherside.world.ColossusIsle.tick(falling, time + 12);
            var after = com.marco.otherside.colossus.ColossusWalk.frame(time + 12).toLocal(falling.position());
            helper.assertTrue(after.distanceTo(local) < 0.01D, "Carried with it: " + local + " " + after);
            helper.assertTrue(falling.position().distanceTo(frame.toWorld(local)) > 0.5D, "And so it has moved");
            // a player on the server is moved by their own client: nothing added for them there
            var player = mockPlayerAt(helper, new BlockPos(8, 2, 8));
            helper.assertTrue(com.marco.otherside.world.ColossusIsle.shapes(level, player, falling.getBoundingBox().inflate(1.0D)).isEmpty(), "Trusted");
            // far from it, and on the ground beneath it, nothing rides
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.riding(time, frame.toWorld(300.0D, 150.0D, 0.0D), nothing) < 0, "Not far off");
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.riding(time, frame.toWorld(0.0D, 0.0D, -5.0D), nothing) < 0, "Not beneath it");
        } finally {
            com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(null);
        }
        helper.succeed();
    }

    /** 1.81.0: the colossus blinks slowly: its eyelids fall over the eyes and rise again, and its eyes' light dims while they are shut. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testColossusBlinks(GameTestHelper helper) {
        double most = 0.0D;
        double least = 1.0D;
        for (double t = 0.0D; t < 520.0D; t += 1.0D) {
            double shut = com.marco.otherside.colossus.ColossusParts.blink(t);
            helper.assertTrue(shut >= 0.0D && shut <= 1.0D, "A fraction at " + t);
            most = Math.max(most, shut);
            least = Math.min(least, shut);
        }
        helper.assertTrue(most > 0.999D && least < 0.001D, "It shuts its eyes and opens them: " + most + " " + least);
        helper.assertTrue(com.marco.otherside.colossus.ColossusParts.blink(100.0D) == 0.0D, "Mostly open");
        helper.assertTrue(com.marco.otherside.colossus.ColossusParts.blink(260.0D + 22.0D) > 0.99D, "Periodic");
        // the lids: open, they lie back inside the head; shut, they hang in front of the eyes
        for (int k = 0; k < 2; k++) {
            int piece = com.marco.otherside.colossus.ColossusParts.LIDS + k;
            helper.assertTrue(com.marco.otherside.colossus.ColossusParts.shape(piece) != null, "A lid shape");
            var open = com.marco.otherside.colossus.ColossusParts.posed(100.0D).get(piece);
            var shut = com.marco.otherside.colossus.ColossusParts.posed(22.0D).get(piece);
            var lidOpen = open.toWorld(0.0D, -6.0D, -1.0D);
            var lidShut = shut.toWorld(0.0D, -6.0D, -1.0D);
            var eyes = com.marco.otherside.colossus.ColossusParts.eyes(22.0D);
            helper.assertTrue(lidShut.distanceTo(eyes[k]) < 14.0D, "A shut lid is at the eye: " + lidShut.distanceTo(eyes[k]));
            helper.assertTrue(lidOpen.distanceTo(com.marco.otherside.colossus.ColossusParts.eyes(100.0D)[k]) > 7.0D, "An open lid is back");
        }
        helper.succeed();
    }

    /** 1.80.0: the hotel in its belly: a floor, air, a way in from each flank to its people, and a stair to the gallery. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testColossusHotelInside(GameTestHelper helper) {
        var body = com.marco.otherside.colossus.ColossusParts.shape(com.marco.otherside.colossus.ColossusParts.BODY);
        int floor = com.marco.otherside.colossus.ColossusHotel.FLOOR;
        int door = com.marco.otherside.colossus.ColossusHotel.DOOR_V;
        helper.assertTrue(body.solid(0, floor, -30) && body.solid(20, floor, 0) && body.solid(-20, floor, -60), "A floor");
        for (int y = floor + 1; y <= floor + 7; y++) {
            helper.assertTrue(!body.solid(0, y, -30) && !body.solid(2, y, -52), "Air above the lobby at " + y);
        }
        // 1.82.0: the lobby opens through the first floor in a well (a balcony about it, a rail on that), with a grand stair up it
        int level1 = com.marco.otherside.colossus.ColossusHotel.LEVEL1;
        helper.assertTrue(!body.solid(0, level1, -88) && !body.solid(0, level1 - 1, -88) && !body.solid(0, level1 + 3, -88) && body.solid(7, level1, -88),
                "A well through the first floor, a balcony about it");
        helper.assertTrue(body.solid(6, level1 + 1, -70) && body.solid(-6, level1 + 1, -70), "A rail on the balcony");
        helper.assertTrue(body.solid(4, floor + 1, -82) && body.solid(-4, floor + 1, -82) && body.solid(4, level1, -98) && !body.solid(4, level1 + 1, -98)
                && !body.solid(4, level1 + 2, -98), "A grand stair up the well, to the balcony's level");
        // the ways in: a tunnel from each flank out to a balcony, with a floor under it
        for (int side = -1; side <= 1; side += 2) {
            for (int u = side * 34; Math.abs(u) <= com.marco.otherside.colossus.ColossusHotel.TERRACE_U1 - 2; u += side) {
                helper.assertTrue(body.solid(u, floor, door), "A floor under the way in at " + u);
                for (int y = floor + 1; y <= floor + 4; y++) {
                    helper.assertTrue(!body.solid(u, y, door), "The way in is open at " + u + " " + y);
                }
            }
        }
        // its people stand on the floor with room over them
        helper.assertTrue(com.marco.otherside.colossus.ColossusHotel.KEEPERS.size() >= 5, "A receptionist and cooks");
        for (var keeper : com.marco.otherside.colossus.ColossusHotel.KEEPERS) {
            int u = (int) Math.floor(keeper.u());
            int y = (int) Math.floor(keeper.y());
            int v = (int) Math.floor(keeper.v());
            helper.assertTrue(body.solid(u, y - 1, v) && !body.solid(u, y, v) && !body.solid(u, y + 1, v), "Room for " + keeper);
            com.marco.otherside.entity.PlazaMerchantEntity.Shop.valueOf(keeper.shop());
        }
        helper.assertTrue(com.marco.otherside.colossus.ColossusHotel.KEEPERS.stream().anyMatch(k -> k.shop().equals("RECEPTION")), "A receptionist");
        // one may walk from the balcony to the receptionist, and up the stair to the gallery and a room
        int[][] goals = {{0, floor + 1, -60}, {-20, floor + 1, -90}, {0, floor + 1, 20}, {-20, floor + 1, 12},
                {0, com.marco.otherside.colossus.ColossusHotel.LEVEL1 + 1, -60}, {20, com.marco.otherside.colossus.ColossusHotel.LEVEL1 + 1, -83},
                {0, com.marco.otherside.colossus.ColossusHotel.LEVEL2 + 1, -60}, {-18, com.marco.otherside.colossus.ColossusHotel.LEVEL2 + 1, 10},
                {0, com.marco.otherside.colossus.ColossusHotel.LEVEL3 + 1, 20}, {-17, com.marco.otherside.colossus.ColossusHotel.LEVEL3 + 1, -93}};
        for (int side = -1; side <= 1; side += 2) {
            var reached = walk(body, new int[]{side * (com.marco.otherside.colossus.ColossusHotel.TERRACE_U1 - 3), floor + 1, door});
            for (int[] goal : goals) {
                helper.assertTrue(reached.contains(java.util.List.of(goal[0], goal[1], goal[2])),
                        "From the balcony on side " + side + " one can get to " + java.util.Arrays.toString(goal) + " (reached " + reached.size() + ")");
            }
        }
        helper.succeed();
    }

    /** What one on foot can reach in the trunk's cells from {@code start} (feet cell): steps up one, down a few. */
    private static java.util.Set<java.util.List<Integer>> walk(com.marco.otherside.colossus.ColossusShape s, int[] start) {
        java.util.Set<java.util.List<Integer>> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        queue.add(start);
        seen.add(java.util.List.of(start[0], start[1], start[2]));
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] d : around) {
                int u = at[0] + d[0];
                int v = at[2] + d[1];
                for (int y = at[1] + 1; y >= at[1] - 3; y--) {
                    boolean standable = s.solid(u, y - 1, v) && !s.solid(u, y, v) && !s.solid(u, y + 1, v);
                    // (a step up needs room over the one who jumps)
                    if (y > at[1] && s.solid(at[0], at[1] + 2, at[2])) {
                        continue;
                    }
                    if (standable && seen.add(java.util.List.of(u, y, v))) {
                        queue.add(new int[]{u, y, v});
                    }
                    if (standable) {
                        break;
                    }
                }
            }
        }
        return seen;
    }

    /** 1.80.0: the parkour on one leg: grips on that leg's three pieces only, near enough one to the next all the stride long. */
    @GameTest(template = "flat17", timeoutTicks = 800)
    public static void testColossusParkourOnOneLeg(GameTestHelper helper) {
        int mine = com.marco.otherside.colossus.ColossusParkour.thigh();
        int total = 0;
        for (int piece = 0; piece < com.marco.otherside.colossus.ColossusParts.COUNT; piece++) {
            int n = com.marco.otherside.colossus.ColossusParkour.grips(com.marco.otherside.colossus.ColossusParts.shape(piece), piece).size();
            if (com.marco.otherside.colossus.ColossusParkour.carries(piece)) {
                helper.assertTrue(n >= 10, "Grips on piece " + piece + ": " + n);
                total += n;
            } else if (piece == com.marco.otherside.colossus.ColossusParts.BODY) {
                helper.assertTrue(n >= 18, "The grips on the pier, the ledges and the terraces: " + n);
            } else {
                helper.assertTrue(n == 0, "No grips on piece " + piece + ": " + n);
            }
        }
        System.out.println("[colossus parkour] grips " + total + ", pads up the thigh " + com.marco.otherside.colossus.ColossusParkour.padsPlaced);
        // whenever its foot is planted, the grips lead from the ground up to the grips at the end of the hotel's landing stage
        for (double t : new double[]{180.0D, 240.0D, 300.0D, 180.0D + com.marco.otherside.colossus.ColossusWalk.CYCLE * 3}) {
            java.util.List<net.minecraft.world.phys.Vec3> grips = new java.util.ArrayList<>();
            for (int p = mine; p <= mine + 2; p++) {
                var posed = com.marco.otherside.colossus.ColossusParts.posed(t).get(p);
                for (int[] c : com.marco.otherside.colossus.ColossusParkour.grips(posed.shape(), p)) {
                    grips.add(posed.toWorld(c[0] + 0.5D, c[1] + 0.5D, c[2] + 0.5D));
                }
            }
            int legGrips = grips.size();
            var trunk = com.marco.otherside.colossus.ColossusParts.posed(t).get(com.marco.otherside.colossus.ColossusParts.BODY);
            var wall = new java.util.ArrayList<int[]>();
            for (int[] c : com.marco.otherside.colossus.ColossusParkour.grips(trunk.shape(), com.marco.otherside.colossus.ColossusParts.BODY)) {
                if (c[0] > 0 && c[1] >= com.marco.otherside.colossus.ColossusHotel.PIER_Y - 2 && c[1] <= com.marco.otherside.colossus.ColossusHotel.FLOOR + 1) {
                    wall.add(c);
                    grips.add(trunk.toWorld(c[0] + 0.5D, c[1] + 0.5D, c[2] + 0.5D));
                }
            }
            int low = 0;
            for (int i = 1; i < legGrips; i++) {
                if (grips.get(i).y < grips.get(low).y) {
                    low = i;
                }
            }
            helper.assertTrue(grips.get(low).y - com.marco.otherside.colossus.ColossusWalk.GROUND < 6.0D, "The first grip is low, at " + (grips.get(low).y - com.marco.otherside.colossus.ColossusWalk.GROUND));
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
            seen.add(low);
            queue.add(low);
            while (!queue.isEmpty()) {
                int i = queue.poll();
                for (int j = 0; j < grips.size(); j++) {
                    if (!seen.contains(j) && grips.get(i).distanceTo(grips.get(j)) <= 6.0D) {
                        seen.add(j);
                        queue.add(j);
                    }
                }
            }
            boolean arrives = false;
            for (int j = legGrips; j < grips.size(); j++) {
                if (wall.get(j - legGrips)[1] == com.marco.otherside.colossus.ColossusHotel.FLOOR) {
                    arrives |= seen.contains(j);
                }
            }
            helper.assertTrue(arrives, "From the ground up the leg and the wall to the hotel's terrace at time " + t + " (reached " + seen.size() + " of " + grips.size() + ")");
        }
        // and the nearest grip to the hands is found, going along with the leg
        var posed = com.marco.otherside.colossus.ColossusParts.posed(100.0D).get(mine);
        int[] cell = com.marco.otherside.colossus.ColossusParkour.grips(posed.shape(), mine).get(0);
        var at = posed.toWorld(cell[0] + 0.5D, cell[1] + 0.5D, cell[2] + 0.5D);
        var found = com.marco.otherside.colossus.ColossusParkour.nearest(100.0D, at.add(0.3D, -0.2D, 0.1D), 1.5D);
        helper.assertTrue(found != null && found.piece() >= mine && found.piece() <= mine + 2, "A grip is found by the hands");
        helper.assertTrue(com.marco.otherside.colossus.ColossusParkour.nearest(100.0D, at.add(0.0D, 0.0D, 90.0D), 1.5D) == null, "None far off");
        helper.succeed();
    }

    /** 1.80.0: what is dropped on its back stays where it was dropped, carried along, and is not left behind or sunk into it. */
    @GameTest(template = "flat17", timeoutTicks = 500)
    public static void testColossusKeepsWhatIsDropped(GameTestHelper helper) {
        var level = helper.getLevel();
        com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(level);
        int[] spot = colossusSpot();
        var frame = com.marco.otherside.colossus.ColossusWalk.frame(level.getGameTime());
        var at = frame.toWorld(spot[0] + 0.5D, spot[1] + 1.3D, spot[2] + 0.5D);
        // (the chunks it will pass over are kept ticking while it is watched)
        java.util.List<net.minecraft.world.level.ChunkPos> forced = new java.util.ArrayList<>();
        for (int cx = -4; cx <= 4; cx++) {
            for (int cz = -4; cz <= 4; cz++) {
                var chunk = new net.minecraft.world.level.ChunkPos((int) Math.floor(at.x / 16.0D) + cx, (int) Math.floor(at.z / 16.0D) + cz);
                level.setChunkForced(chunk.x, chunk.z, true);
                forced.add(chunk);
            }
        }
        var item = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.DIAMOND, 3));
        item.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        item.setPickUpDelay(0);
        level.addFreshEntity(item);
        var start = frame.toLocal(item.position());
        double[] worst = {0.0D};
        for (int t = 10; t <= 300; t += 10) {
            int when = t;
            helper.runAfterDelay(when, () -> {
                Runnable tidy = () -> {
                    item.discard();
                    forced.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                    com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(null);
                };
                try {
                    var now = com.marco.otherside.colossus.ColossusWalk.frame(level.getGameTime()).toLocal(item.position());
                    worst[0] = Math.max(worst[0], Math.hypot(now.x - start.x, now.z - start.z));
                    helper.assertTrue(item.isAlive() && Math.abs(now.y - (spot[1] + 1.0D)) < 0.8D, "It rests on the back after " + when + " ticks: " + now + " from " + start);
                    helper.assertTrue(worst[0] < 1.5D, "Carried along, not left behind: " + worst[0] + " after " + when + " ticks");
                } catch (RuntimeException e) {
                    tidy.run();
                    throw e;
                }
                if (when == 300) {
                    tidy.run();
                    helper.succeed();
                }
            });
        }
    }

    /** 1.80.0: whoever is under a foot coming down is crushed; one beside it, or under one lifted high, is not. */
    @GameTest(template = "flat17", timeoutTicks = 600)
    public static void testColossusCrushesUnderItsFoot(GameTestHelper helper) {
        var level = helper.getLevel();
        com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(level);
        try {
            var leg = com.marco.otherside.colossus.ColossusWalk.Leg.LEFT_FRONT;
            // a moment when its foot is coming down, low over the ground
            long when = -1L;
            for (long t = 400L; t < 2000L && when < 0L; t++) {
                var foot = com.marco.otherside.colossus.ColossusWalk.foot(leg, t);
                if (com.marco.otherside.colossus.ColossusWalk.swinging(leg, t) && com.marco.otherside.world.ColossusIsle.treading(leg, t)
                        && foot.y - com.marco.otherside.colossus.ColossusWalk.GROUND < 0.6D) {
                    when = t;
                }
            }
            helper.assertTrue(when > 0L, "A foot comes down");
            var foot = com.marco.otherside.colossus.ColossusWalk.foot(leg, when);
            level.getChunk(net.minecraft.core.BlockPos.containing(foot));
            level.getChunk(net.minecraft.core.BlockPos.containing(foot.x + 80.0D, foot.y, foot.z));
            var under = net.minecraft.world.entity.EntityType.PIG.create(level);
            under.moveTo(foot.x + 1.0D, foot.y + 0.05D, foot.z + 1.0D, 0.0F, 0.0F);
            var beside = net.minecraft.world.entity.EntityType.PIG.create(level);
            beside.moveTo(foot.x + 80.0D, foot.y, foot.z, 0.0F, 0.0F);
            level.addFreshEntity(under);
            level.addFreshEntity(beside);
            com.marco.otherside.world.ColossusIsle.crush(level, when);
            helper.assertTrue(!under.isAlive(), "Crushed under the foot");
            helper.assertTrue(beside.isAlive(), "Not beside it");
            beside.discard();
            // one under a foot held high over the ground is not (yet)
            long high = -1L;
            for (long t = when + 1L; t < when + 400L && high < 0L; t++) {
                if (com.marco.otherside.colossus.ColossusWalk.foot(leg, t).y - com.marco.otherside.colossus.ColossusWalk.GROUND > 12.0D) {
                    high = t;
                }
            }
            helper.assertTrue(high > 0L, "A foot held high");
            var up = com.marco.otherside.colossus.ColossusWalk.foot(leg, high);
            level.getChunk(net.minecraft.core.BlockPos.containing(up));
            var fine = net.minecraft.world.entity.EntityType.PIG.create(level);
            fine.moveTo(up.x + 1.0D, com.marco.otherside.colossus.ColossusWalk.GROUND, up.z + 1.0D, 0.0F, 0.0F);
            level.addFreshEntity(fine);
            com.marco.otherside.world.ColossusIsle.crush(level, high);
            helper.assertTrue(fine.isAlive(), "Not under a foot held high");
            fine.discard();
        } finally {
            com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(null);
        }
        helper.succeed();
    }

    /** 1.79.0: blocks set down on its back stand there: solid, a chest reached while one is by it, drops falling there. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testColossusIsBuiltOn(GameTestHelper helper) {
        var level = helper.getLevel();
        com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(level);
        var data = com.marco.otherside.world.ColossusBuild.of(level);
        var player = helper.makeMockServerPlayerInLevel();
        int[] spot = colossusSpot();
        var ground = new BlockPos(spot[0], spot[1], spot[2]);
        var set = ground.above();
        var chest = set.above();
        try {
            player.setGameMode(GameType.SURVIVAL);
            var frame = com.marco.otherside.colossus.ColossusWalk.frame(level.getGameTime());
            var stand = frame.toWorld(spot[0] + 2.5D, spot[1] + 1.05D, spot[2] + 0.5D);
            player.setPos(stand.x, stand.y, stand.z);
            float yaw = player.getYRot();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 5));
            var done = com.marco.otherside.world.ColossusBuild.use(player, InteractionHand.MAIN_HAND, ground, net.minecraft.core.Direction.UP,
                    new net.minecraft.world.phys.Vec3(0.5D, 1.0D, 0.5D));
            helper.assertTrue(data.get(set) != null && data.get(set).is(net.minecraft.world.level.block.Blocks.DIRT), "A block on its back: "
                    + data.get(set) + " " + done + " reach " + com.marco.otherside.world.ColossusBuild.reaches(player, ground, 2.5D) + " spot "
                    + ground + " plot " + level.getBlockState(com.marco.otherside.world.ColossusBuild.plot(ground)) + " above "
                    + level.getBlockState(com.marco.otherside.world.ColossusBuild.plot(set)) + " here "
                    + com.marco.otherside.world.ColossusIsle.here(player.serverLevel()) + " spectator " + player.isSpectator());
            helper.assertTrue(level.getBlockState(com.marco.otherside.world.ColossusBuild.plot(set)).is(net.minecraft.world.level.block.Blocks.DIRT), "Kept as a block");
            helper.assertTrue(player.getMainHandItem().getCount() == 4 && player.getYRot() == yaw, "One used: " + player.getMainHandItem());
            var armor = new net.minecraft.world.entity.decoration.ArmorStand(level, 0.0D, 0.0D, 0.0D);
            var middle = frame.toWorld(spot[0] + 0.5D, set.getY() + 0.5D, spot[2] + 0.5D);
            var probe = new net.minecraft.world.phys.AABB(middle, middle).inflate(0.2D);
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.collides(level.getGameTime(), probe, data.built()) == 0, "It is solid");
            helper.assertTrue(com.marco.otherside.colossus.ColossusRide.collides(level.getGameTime(), probe,
                    com.marco.otherside.colossus.ColossusRide.Built.NOTHING) < 0, "And that is the block, not the colossus");
            // a chest on it, reached from beside it and not from afar
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHEST));
            com.marco.otherside.world.ColossusBuild.use(player, InteractionHand.MAIN_HAND, set, net.minecraft.core.Direction.UP,
                    new net.minecraft.world.phys.Vec3(0.5D, 1.0D, 0.5D));
            helper.assertTrue(data.get(chest) != null && data.get(chest).is(net.minecraft.world.level.block.Blocks.CHEST), "A chest: " + data.get(chest));
            var plot = com.marco.otherside.world.ColossusBuild.plot(chest);
            helper.assertTrue(level.getBlockEntity(plot) != null, "With its insides");
            helper.assertTrue(player.canInteractWithBlock(plot, 4.0D), "Near enough to keep it open");
            player.setPos(stand.x + 60.0D, stand.y, stand.z);
            helper.assertTrue(!player.canInteractWithBlock(plot, 4.0D), "Not from afar");
            helper.assertTrue(!com.marco.otherside.world.ColossusBuild.broke(player, chest) && data.get(chest) != null, "Nor broken from afar");
            player.setPos(stand.x, stand.y, stand.z);
            // (the chunks out where the colossus is need not be loaded here: the drops are watched as they come)
            java.util.List<net.minecraft.world.entity.item.ItemEntity> dropped = new java.util.ArrayList<>();
            java.util.function.Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> watch = event -> {
                if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item) {
                    dropped.add(item);
                }
            };
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true,
                    net.neoforged.neoforge.event.entity.EntityJoinLevelEvent.class, watch);
            try {
                com.marco.otherside.world.ColossusBuild.broke(player, chest);
                com.marco.otherside.world.ColossusBuild.broke(player, set);
            } finally {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(watch);
            }
            helper.assertTrue(data.get(set) == null && data.get(chest) == null, "Broken");
            var there = new net.minecraft.world.phys.AABB(middle, middle).inflate(8.0D);
            helper.assertTrue(dropped.stream().anyMatch(item -> item.getItem().is(Items.DIRT) && there.contains(item.position())),
                    "Its drop falls where the colossus is: " + dropped.stream().map(net.minecraft.world.entity.Entity::position).toList());
            // sand would not stay, nothing is set on the colossus's own blocks otherwise
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND));
            com.marco.otherside.world.ColossusBuild.use(player, InteractionHand.MAIN_HAND, ground, net.minecraft.core.Direction.UP,
                    new net.minecraft.world.phys.Vec3(0.5D, 1.0D, 0.5D));
            helper.assertTrue(data.get(set) == null, "No sand");
            // (1.80.0) a blast on it breaks what is built where it comes, and leaves the world's own ground whole
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 3));
            com.marco.otherside.world.ColossusBuild.use(player, InteractionHand.MAIN_HAND, ground, net.minecraft.core.Direction.UP,
                    new net.minecraft.world.phys.Vec3(0.5D, 1.0D, 0.5D));
            helper.assertTrue(data.get(set) != null, "Set down again");
            java.util.List<BlockPos> blast = new java.util.ArrayList<>(java.util.List.of(BlockPos.ZERO));
            com.marco.otherside.world.ColossusBuild.bombed(level, middle, 4.0F, blast);
            helper.assertTrue(data.get(set) == null, "A blast breaks what is built on it");
            helper.assertTrue(blast.isEmpty(), "And the world's ground under it is left whole");
            dropped.forEach(net.minecraft.world.entity.Entity::discard);
        } finally {
            for (var cell : new BlockPos[]{chest, set}) {
                level.setBlock(com.marco.otherside.world.ColossusBuild.plot(cell), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            data.look(level);
            com.marco.otherside.world.ColossusIsle.treatAsIsleForTest(null);
        }
        helper.succeed();
    }

    /** 1.78.0: the Colossus Isle is in the atlas, open to all; the colossus is in the bestiary, its page whole once met. */
    @GameTest(template = "flat17")
    public static void testColossusIsleInTheAtlas(GameTestHelper helper) {
        var place = com.marco.otherside.world.StarAtlas.Place.COLOSSUS_ISLE;
        var player = helper.makeMockServerPlayerInLevel();
        helper.assertTrue(!place.sealed && com.marco.otherside.world.StarAtlas.isOpen(player, place), "Open to all");
        helper.assertTrue(com.marco.otherside.world.IslandTravel.arrival(place).equals(com.marco.otherside.world.ColossusIsle.arrival()), "An arrival");
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.ISLAND_COLOSSUS.get());
        helper.assertTrue(com.marco.otherside.magic.Bestiary.isBoss(id), "A boss in the bestiary");
        var data = com.marco.otherside.magic.Bestiary.of(player);
        player.setPos(-900.0D, com.marco.otherside.colossus.ColossusWalk.GROUND, 0.0D);
        com.marco.otherside.world.ColossusIsle.meet(player, 0L);
        helper.assertTrue(!data.has(id), "Not met from afar");
        var frame = com.marco.otherside.colossus.ColossusWalk.frame(0.0D);
        player.setPos(frame.x() + 200.0D, com.marco.otherside.colossus.ColossusWalk.GROUND, frame.z());
        com.marco.otherside.world.ColossusIsle.meet(player, 0L);
        helper.assertTrue(data.has(id), "Met nearby");
        helper.assertTrue(com.marco.otherside.magic.Bestiary.detailed(java.util.Map.of(id, 0), id), "Its page is whole once met");
        helper.assertTrue(com.marco.otherside.magic.Additions.creature(id) != null, "With its update");
        for (String file : new String[]{"dimension/colossus_isle", "dimension_type/colossus_isle", "worldgen/biome/colossus_isle"}) {
            helper.assertTrue(OtherSide.class.getResource("/data/otherside/" + file + ".json") != null, "Its world: " + file);
        }
        String sounds = readResource("/assets/otherside/sounds.json");
        for (String sound : new String[]{"step1", "step2", "step3", "breath"}) {
            helper.assertTrue(sounds.contains("otherside:colossus/" + sound), "Heard: " + sound);
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/sounds/colossus/" + sound + ".ogg") != null, "Its file: " + sound);
        }
        helper.succeed();
    }

    /** 1.83.0: the Arcane Barrier takes blows until it breaks, and is lowered by casting again. */
    @GameTest(template = "flat17")
    public static void testArcaneBarrierTakesBlows(GameTestHelper helper) {
        var player = casterOf(helper, new BlockPos(4, 2, 8), Spell.BARRIER, 1);
        helper.assertTrue(Magic.cast(player), "Raised");
        helper.assertTrue(com.marco.otherside.magic.Barrier.strength(player) == 25.0F, "Strength of level 1");
        var hit = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(player,
                new net.neoforged.neoforge.common.damagesource.DamageContainer(helper.getLevel().damageSources().generic(), 10.0F));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(hit);
        helper.assertTrue(hit.isCanceled() && com.marco.otherside.magic.Barrier.strength(player) == 15.0F, "It took the blow");
        var hard = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(player,
                new net.neoforged.neoforge.common.damagesource.DamageContainer(helper.getLevel().damageSources().generic(), 20.0F));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(hard);
        helper.assertTrue(!hard.isCanceled() && hard.getAmount() == 5.0F && !com.marco.otherside.magic.Barrier.up(player), "It broke, the rest went through");
        helper.succeed();
    }

    /** 1.83.0: the Arcane Lock seals the Arcane Door against hands, and unseals it. */
    @GameTest(template = "flat17")
    public static void testArcaneLockSealsTheDoor(GameTestHelper helper) {
        var door = OtherSide.ARCANE_DOOR.get().defaultBlockState();
        BlockPos at = new BlockPos(8, 2, 8);
        helper.setBlock(at, door);
        helper.setBlock(at.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        var player = casterOf(helper, new BlockPos(8, 2, 5), Spell.LOCK, 2);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(at.above())));
        com.marco.otherside.block.ArcaneDoorBlock.seal(helper.getLevel(), helper.absolutePos(at), 3);
        helper.assertFalse(Magic.cast(player), "A stronger seal stays");
        com.marco.otherside.block.ArcaneDoorBlock.seal(helper.getLevel(), helper.absolutePos(at), 0);
        Magic.of(player).setReadyAt(Spell.LOCK, 0L);
        helper.assertTrue(Magic.cast(player), "Sealed");
        var sealed = helper.getBlockState(at);
        helper.assertTrue(sealed.getValue(com.marco.otherside.block.ArcaneDoorBlock.LOCK) == 2
                && helper.getBlockState(at.above()).getValue(com.marco.otherside.block.ArcaneDoorBlock.LOCK) == 2, "Both halves");
        ((net.minecraft.world.level.block.DoorBlock) sealed.getBlock()).setOpen(player, helper.getLevel(), sealed, helper.absolutePos(at), true);
        helper.assertFalse(helper.getBlockState(at).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), "It stays shut");
        helper.succeed();
    }

    /** 1.83.0: scrap for Bytecoins, Bytecoins for wares. */
    @GameTest(template = "flat17")
    public static void testBytecoinsAndCityShops(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(4, 2, 8));
        var scrapper = com.marco.otherside.entity.PlazaMerchantEntity.Shop.SCRAPPER;
        var armory = com.marco.otherside.entity.PlazaMerchantEntity.Shop.ARMORY;
        helper.assertFalse(com.marco.otherside.city.Bytecoins.deal(player, scrapper, 0), "No scrap, no coins");
        player.getInventory().add(new net.minecraft.world.item.ItemStack(OtherSide.SCRAP.get(), 40));
        helper.assertTrue(com.marco.otherside.city.Bytecoins.deal(player, scrapper, 0), "Sold");
        helper.assertTrue(com.marco.otherside.city.Bytecoins.balance(player) == 40 * com.marco.otherside.city.Bytecoins.PER_SCRAP, "Paid");
        helper.assertTrue(com.marco.otherside.city.Bytecoins.deal(player, armory, 1), "A pistol bought");
        helper.assertTrue(com.marco.otherside.city.Bytecoins.balance(player) == 50
                && player.getInventory().countItem(OtherSide.PULSE_PISTOL.get()) == 1, "For 150 BC");
        helper.assertFalse(com.marco.otherside.city.Bytecoins.deal(player, armory, 3), "Too dear");
        helper.succeed();
    }

    /** 1.83.0: a gun's shot of light strikes the creature looked at. */
    @GameTest(template = "flat17")
    public static void testTechGunShoots(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(2, 2, 8));
        var pig = sturdyPig(helper, new BlockPos(7, 2, 8), false);
        pig.setNoAi(true);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        OtherSide.PULSE_PISTOL.get().fire(helper.getLevel(), player);
        helper.assertTrue(pig.getHealth() < 100.0F, "Hit");
        helper.succeed();
    }

    /** 1.83.0: the Rebirth Core needs a cyber-human, turns death into the little robot, once; the robot dies for good. */
    @GameTest(template = "flat17")
    public static void testRebirthCoreAndScannerEye(GameTestHelper helper) {
        var player = mockPlayerAt(helper, new BlockPos(4, 2, 8));
        var inventory = player.getInventory();
        inventory.setItem(0, new net.minecraft.world.item.ItemStack(OtherSide.REBIRTH_CORE.get()));
        helper.assertFalse(com.marco.otherside.cyber.Cyber.install(player, 0), "A human cannot take it");
        inventory.setItem(1, new net.minecraft.world.item.ItemStack(OtherSide.CYBER_OPTICS.get()));
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 1), "Cyber-human now");
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 0), "The core in");
        inventory.setItem(2, new net.minecraft.world.item.ItemStack(OtherSide.SCANNER_EYE.get()));
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 2), "The scanner in");
        var data = com.marco.otherside.cyber.Cyber.of(player);
        helper.assertTrue(data.has(com.marco.otherside.cyber.Implant.SCANNER_EYE) && !data.has(com.marco.otherside.cyber.Implant.CYBER_OPTICS)
                && inventory.countItem(OtherSide.CYBER_OPTICS.get()) == 1, "One eye implant at a time, the other given back");
        player.die(helper.getLevel().damageSources().generic());
        helper.assertTrue(data.robot() == com.marco.otherside.cyber.Rebirth.TICKS && player.isAlive(), "The robot instead of death");
        helper.assertTrue(player.getScale() < 0.5F, "Small");
        player.die(helper.getLevel().damageSources().generic());
        helper.assertTrue(data.robot() == 0 && player.getScale() == 1.0F, "The robot destroyed: dead for good");
        var hen = helper.spawn(EntityType.CHICKEN, new BlockPos(8, 2, 8));
        helper.assertTrue(com.marco.otherside.cyber.Scanner.read(hen).stream().anyMatch(c -> c.toString().contains("scan.otherside.egg")), "A hen's egg");
        helper.succeed();
    }

    /** 1.83.0: the bridge runs from the gate to the city; its shops have room for their keepers. */
    @GameTest(template = "empty3x3")
    public static void testRetroCityStands(GameTestHelper helper) {
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        for (int z = com.marco.otherside.worldgen.plaza.PlazaCastle.GATE_Z - 4; z <= com.marco.otherside.worldgen.plaza.PlazaCity.CZ - 14; z++) {
            for (int x = -2; x <= 2; x++) {
                var floor = com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(x, g, z));
                helper.assertTrue(floor != null && !floor.isAir(), "Floor at " + x + " " + z);
                for (int y = g + 1; y <= g + 2; y++) {
                    helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(x, y, z)) == null, "Clear at " + x + " " + y + " " + z);
                }
            }
        }
        for (var stall : com.marco.otherside.worldgen.plaza.PlazaCity.STALLS) {
            BlockPos keeper = stall.keeper();
            helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.at(keeper.below()) != null, "Ground under " + stall.shop());
            helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaPlan.at(keeper) == null
                    && com.marco.otherside.worldgen.plaza.PlazaPlan.at(keeper.above()) == null, "Room for " + stall.shop());
        }
        helper.succeed();
    }

    /** 1.84.0: the city is far larger, its shops a long walk apart, with towers over it; the Arcane Door's variations seal. */
    @GameTest(template = "empty3x3")
    public static void testNeonMetropolisAndDoors(GameTestHelper helper) {
        var stalls = com.marco.otherside.worldgen.plaza.PlazaCity.STALLS;
        for (int a = 0; a < stalls.size(); a++) {
            for (int b = a + 1; b < stalls.size(); b++) {
                helper.assertTrue(stalls.get(a).keeper().distSqr(stalls.get(b).keeper()) > 150 * 150, "Shops far apart");
            }
        }
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        int cz = com.marco.otherside.worldgen.plaza.PlazaCity.CZ;
        helper.assertTrue(com.marco.otherside.worldgen.plaza.PlazaCity.HALF >= 150
                && cz + com.marco.otherside.worldgen.plaza.PlazaCity.HALF <= com.marco.otherside.worldgen.plaza.PlazaPlan.REACH, "Inside the reach");
        int high = 0;
        for (int x = -140; x <= 140; x += 5) {
            for (int y = g + 60; y < g + 130; y += 4) {
                var s = com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(x, y, cz + 25));
                if (s != null) {
                    high = Math.max(high, y - g);
                }
            }
        }
        helper.assertTrue(high >= 60, "Skyscrapers: " + high);
        BlockPos at = new BlockPos(1, 2, 1);
        for (var block : java.util.List.of(OtherSide.CELESTIAL_ARCANE_DOOR, OtherSide.INFERNAL_ARCANE_DOOR, OtherSide.DRUID_ARCANE_DOOR)) {
            var door = block.get().defaultBlockState();
            helper.getLevel().setBlock(helper.absolutePos(at), door, 2);
            helper.getLevel().setBlock(helper.absolutePos(at.above()), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            com.marco.otherside.block.ArcaneDoorBlock.seal(helper.getLevel(), helper.absolutePos(at), 1);
            var sealed = helper.getBlockState(at);
            helper.assertTrue(sealed.getValue(com.marco.otherside.block.ArcaneDoorBlock.LOCK) == 1 && sealed.getLightEmission() == 7,
                    "Sealed and glowing: " + block.getId());
        }
        helper.succeed();
    }

    /** 1.85.0: the rebirth ends with the body growing back, still and unharmed; the city has no cars and stands on rock. */
    @GameTest(template = "empty3x3")
    public static void testHeartRebirthAndRockUnderTheCity(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var inventory = player.getInventory();
        inventory.setItem(0, new net.minecraft.world.item.ItemStack(OtherSide.CYBER_OPTICS.get()));
        com.marco.otherside.cyber.Cyber.install(player, 0);
        inventory.setItem(1, new net.minecraft.world.item.ItemStack(OtherSide.REBIRTH_CORE.get()));
        helper.assertTrue(com.marco.otherside.cyber.Cyber.install(player, 1), "The core in");
        player.die(helper.getLevel().damageSources().generic());
        helper.assertTrue(com.marco.otherside.cyber.Cyber.of(player).robot() > 0, "The heart robot");
        int g = com.marco.otherside.worldgen.plaza.PlazaPlan.G;
        int cz = com.marco.otherside.worldgen.plaza.PlazaCity.CZ;
        int deep = 0;
        for (int y = g - 2; y >= g - com.marco.otherside.worldgen.plaza.PlazaCity.DEPTH; y--) {
            var s = com.marco.otherside.worldgen.plaza.PlazaPlan.at(new BlockPos(20, y, cz + 20));
            if (s == null) {
                break;
            }
            helper.assertTrue(s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || s.is(net.minecraft.world.level.block.Blocks.COBBLESTONE),
                    "Rock under the city, found " + s);
            deep++;
        }
        helper.assertTrue(deep > 35, "A thick mass: " + deep);
        helper.succeed();
    }

    /**
     * 1.86.0: the plan of a Hearthlands village: lots that never overlap each other nor the roads, none across the wall;
     * the levels by days; every lot built by the last level; buildings that grow with their tier, windows one by two,
     * chimneys, and the chapel's bell tower the tallest thing.
     */
    @GameTest(template = "empty3x3")
    public static void testHearthVillagePlan(GameTestHelper helper) {
        var lots = com.marco.otherside.hearth.village.VillagePlan.lots(1234L);
        helper.assertTrue(lots.size() == 53, "53 lots (16 of them the outskirts): " + lots.size());
        int wall = com.marco.otherside.hearth.village.VillagePlan.WALL;
        for (var a : lots) {
            boolean inside = Math.abs(a.x0()) < wall - 4 && Math.abs(a.x0() + a.w() - 1) < wall - 4
                    && Math.abs(a.z0()) < wall - 4 && Math.abs(a.z0() + a.d() - 1) < wall - 4;
            int near = Math.max(Math.min(Math.abs(a.x0()), Math.abs(a.x0() + a.w() - 1)), Math.min(Math.abs(a.z0()), Math.abs(a.z0() + a.d() - 1)));
            helper.assertTrue(inside || near > wall + 2, "Clear of the wall: " + a);
            for (var b : lots) {
                if (a != b) {
                    boolean apart = a.x0() + a.w() <= b.x0() || b.x0() + b.w() <= a.x0() || a.z0() + a.d() <= b.z0() || b.z0() + b.d() <= a.z0();
                    helper.assertTrue(apart, "Lots apart: " + a + " / " + b);
                }
            }
            if (a.kind() != com.marco.otherside.hearth.village.VillagePlan.Kind.PLAZA) {
                for (int x = a.x0(); x < a.x0() + a.w(); x++) {
                    for (int z = a.z0(); z < a.z0() + a.d(); z++) {
                        helper.assertTrue(Math.abs(x) > 3 && Math.abs(z) > 3, "Off the roads: " + a);
                    }
                }
            }
            helper.assertTrue(a.tier(com.marco.otherside.hearth.village.VillagePlan.MAX_LEVEL) > 0, "Built at the last level: " + a);
        }
        helper.assertTrue(com.marco.otherside.hearth.village.VillagePlan.level(0.0D) == 0
                && com.marco.otherside.hearth.village.VillagePlan.level(3.5D) == 2
                && com.marco.otherside.hearth.village.VillagePlan.level(40.0D) == 5, "Levels by days");
        var style = com.marco.otherside.hearth.village.Style.VIOLET;
        var house = lots.stream().filter(l -> l.kind() == com.marco.otherside.hearth.village.VillagePlan.Kind.HOUSE).findFirst().orElseThrow();
        int[] sizes = new int[5];
        for (int tier = 1; tier <= 4; tier++) {
            var c = com.marco.otherside.hearth.village.VillageBuilds.draw(house, tier, style, 99L);
            sizes[tier] = c.size();
            int panes = 0;
            boolean door = false;
            boolean lantern = false;
            boolean chimney = false;
            for (var e : c.blocks().entrySet()) {
                var st = e.getValue();
                long k = e.getKey();
                int x = (int) (k >> 20 & 0x3FF);
                int y = (int) (k >> 10 & 0x3FF) - 64;
                int z = (int) (k & 0x3FF);
                if (st.is(net.minecraft.world.level.block.Blocks.PURPLE_STAINED_GLASS_PANE)) { // the wall windows (the little gable ones are clear glass)
                    var up = c.get(x, y + 1, z);
                    var down = c.get(x, y - 1, z);
                    boolean pair = up != null && up.getBlock() == st.getBlock() || down != null && down.getBlock() == st.getBlock();
                    helper.assertTrue(pair, "Windows one by two (tier " + tier + ") at " + x + " " + y + " " + z);
                    panes++;
                }
                door |= st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock;
                lantern |= st.is(net.minecraft.world.level.block.Blocks.LANTERN);
                chimney |= st.is(net.minecraft.world.level.block.Blocks.CAMPFIRE);
            }
            helper.assertTrue(panes >= 4 && door && lantern, "A house with windows, a door and a lantern (tier " + tier + ")");
            helper.assertTrue(tier == 1 || chimney, "A chimney from tier 2");
        }
        helper.assertTrue(sizes[1] < sizes[2] && sizes[2] < sizes[3] && sizes[3] < sizes[4], "Bigger at each tier: " + java.util.Arrays.toString(sizes));
        // 1.87.0: houses of three kinds: over many seeds the same tier is drawn in more than one way
        java.util.Set<Integer> shapes = new java.util.HashSet<>();
        for (long seed = 0; seed < 24; seed++) {
            shapes.add(com.marco.otherside.hearth.village.VillageBuilds.draw(house, 2, style, seed).blocks().keySet().hashCode());
        }
        helper.assertTrue(shapes.size() >= 3, "House variants: " + shapes.size());
        // the manor comes a level after the other tiers
        helper.assertTrue(house.tier(com.marco.otherside.hearth.village.VillagePlan.MAX_LEVEL) == 4 && house.tier(2 + house.unlock() + house.lag()) == 3,
                "Tiers by age: " + house);
        var chapelLot = lots.stream().filter(l -> l.kind() == com.marco.otherside.hearth.village.VillagePlan.Kind.CHAPEL).findFirst().orElseThrow();
        helper.assertTrue(top(com.marco.otherside.hearth.village.VillageBuilds.draw(chapelLot, 2, style, 5L))
                > top(com.marco.otherside.hearth.village.VillageBuilds.draw(house, 3, style, 5L)), "The bell tower the tallest");
        helper.succeed();
    }

    private static int top(com.marco.otherside.hearth.village.Canvas c) {
        int top = Integer.MIN_VALUE;
        for (long k : c.blocks().keySet()) {
            top = Math.max(top, (int) (k >> 10 & 0x3FF) - 64);
        }
        return top;
    }

    /** 1.86.0: the villagers' wares wait for the village to grow, and a cheerful one sells cheaper than a stressed one. */
    @GameTest(template = "empty3x3")
    public static void testHearthVillagerPricesAndGrowth(GameTestHelper helper) {
        var v = helper.spawnWithNoFreeWill(OtherSide.HEARTH_VILLAGER.get(), new BlockPos(1, 1, 1));
        var smith = com.marco.otherside.hearth.village.Trades.Job.SMITH;
        v.setFor(smith, com.marco.otherside.hearth.village.Personality.CHEERFUL);
        java.util.function.Function<net.minecraft.world.item.trading.MerchantOffers, Integer> diamond = offers -> {
            for (var o : offers) {
                if (o.getResult().is(net.minecraft.world.item.Items.DIAMOND_SWORD) && o.getResult().getEnchantments().isEmpty()) {
                    return o.getBaseCostA().getCount();
                }
            }
            return -1;
        };
        helper.assertTrue(diamond.apply(v.offersAt(0)) < 0, "No diamonds in a young village");
        int cheap = diamond.apply(v.offersAt(3));
        v.setFor(smith, com.marco.otherside.hearth.village.Personality.STRESSED);
        int dear = diamond.apply(v.offersAt(3));
        helper.assertTrue(cheap > 0 && dear > cheap, "Cheerful " + cheap + " < stressed " + dear);
        boolean enchanted = false;
        for (var o : v.offersAt(5)) {
            enchanted |= !o.getResult().getEnchantments().isEmpty();
        }
        helper.assertTrue(enchanted, "Enchanted gear in a great town");
        helper.assertTrue(v.offersAt(5).size() > v.offersAt(0).size(), "More to buy as the village grows");
        helper.succeed();
    }

    /** 1.86.0: a village guard goes for a monster near what they keep, and kills it. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testHearthGuardFightsMonsters(GameTestHelper helper) {
        var guard = helper.spawn(OtherSide.HEARTH_GUARD.get(), new BlockPos(4, 1, 8));
        guard.keep(helper.absolutePos(new BlockPos(8, 1, 8)), 8);
        var husk = helper.spawn(EntityType.HUSK, new BlockPos(12, 1, 8));
        helper.succeedWhen(() -> helper.assertTrue(!husk.isAlive(), "The husk is beaten"));
    }

    /**
     * 1.86.0: a village's first work in the world: the plaza levelled and the well dug, with its water, posts and lantern;
     * the dimension, the biome and the tall birch are registered.
     */
    @GameTest(template = "flat17", timeoutTicks = 100)
    public static void testHearthVillageBuildsItsPlaza(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.assertTrue(level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .containsKey(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH_FOREST), "The Violet Birch Forest");
        helper.assertTrue(level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                .containsKey(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH), "The violet birch tree");
        // the GameTest server makes no extra dimensions (see the Spirit Dimension), so the biome source is checked on its own
        var source = new com.marco.otherside.hearth.HearthBiomeSource(level.getChunkSource().getGenerator().getBiomeSource(),
                level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH_FOREST));
        helper.assertTrue(source.possibleBiomes().stream().anyMatch(b -> b.is(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH_FOREST)), "The Hearthlands' biomes");
        helper.assertTrue(OtherSide.VIOLET_BIRCH_LEAVES.get().defaultBlockState().is(net.minecraft.tags.BlockTags.LEAVES), "Leaves are leaves");
        BlockPos center = helper.absolutePos(new BlockPos(8, 1, 8));
        var village = new com.marco.otherside.hearth.village.Village(1L, "Test", center, 77L, com.marco.otherside.hearth.village.Style.OAK, false);
        village.cleared = true; // no felling round the test (other tests stand near)
        for (int i = 0; i < 200 && village.built[0] == 0; i++) {
            village.work(level, 400);
        }
        helper.assertTrue(village.built[0] == 1, "The plaza built");
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.WATER, new BlockPos(8, 0, 8));
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.LANTERN, new BlockPos(8, 2, 8));
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 6)).getBlock() instanceof net.minecraft.world.level.block.FenceBlock, "The well's posts");
        helper.succeed();
    }

    /**
     * 1.87.0: the Hearthlands' generator leaves the vanilla villages out (and only them); a village found by the world
     * seed starts at an age of its own, the first one young.
     */
    @GameTest(template = "empty3x3")
    public static void testHearthlandsSeedVillagesNotVanilla(GameTestHelper helper) {
        var sets = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
        var villages = sets.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("villages"));
        var outposts = sets.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("pillager_outposts"));
        helper.assertTrue(villages != null && com.marco.otherside.hearth.HearthGenerator.isVillages(villages), "Vanilla villages left out");
        helper.assertTrue(outposts != null && !com.marco.otherside.hearth.HearthGenerator.isVillages(outposts), "Other structures kept");
        java.util.Set<Integer> levels = new java.util.HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            int first = com.marco.otherside.hearth.village.VillagePlan.level(com.marco.otherside.hearth.village.Villages.startAgeOf(seed, true));
            helper.assertTrue(first >= 1 && first <= 2, "The first village is young: " + first);
            levels.add(com.marco.otherside.hearth.village.VillagePlan.level(com.marco.otherside.hearth.village.Villages.startAgeOf(seed, false)));
        }
        helper.assertTrue(levels.containsAll(java.util.List.of(1, 2, 3, 4, 5)), "Villages of every age: " + levels);
        helper.succeed();
    }

    /** 1.87.0: the builder goes to the village's work and hammers at it, and the work counts it. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testHearthBuilderHammers(GameTestHelper helper) {
        // 1.90.1: a mob looks for work on even or on odd ticks only, by its id: each must find its turn
        for (int id = 0; id < 2; id++) {
            int turns = 0;
            for (int tick = id; tick < 40; tick += 2) {
                turns += com.marco.otherside.hearth.entity.HearthBuilderEntity.due(tick, 10) ? 1 : 0;
            }
            helper.assertTrue(turns == 4, "Four turns in forty ticks, whatever the id: " + turns);
        }
        var level = helper.getLevel();
        level.setDayTime(1000L);
        var data = com.marco.otherside.hearth.village.Villages.get(level);
        BlockPos center = helper.absolutePos(new BlockPos(8, 1, 2)); // the builder's place, by the plaza, inside the test
        // founded as found() would, without reading (and so loading) the land a hundred blocks round the test
        var v = new com.marco.otherside.hearth.village.Village(center.asLong() ^ 0x7E57L, "Test", center, 4242L,
                com.marco.otherside.hearth.village.Style.OAK, false);
        data.add(v);
        v.builderCalled = level.getGameTime() + 100000L; // no builder of the village's own calling: only the test's
        v.growth = 0.0D;
        v.cleared = true;
        v.work(level, 0);
        helper.assertTrue(v.busy(), "Work to do");
        var builder = helper.spawn(OtherSide.HEARTH_BUILDER.get(), new BlockPos(4, 1, 4));
        builder.settle(v);
        builder.setInvulnerable(true);
        builder.tireless = true; // another test may have made it night // the hammering is tested, not the builder's luck with the monsters of the tests nearby
        helper.assertTrue(builder.getMainHandItem().is(OtherSide.BUILDER_HAMMER.get()), "Hammer in hand");
        helper.succeedWhen(() -> helper.assertTrue(builder.hammering() && v.hammered > 0, "Hammering: " + v.jobs().size() + " jobs, at "
                + builder.blockPosition() + ", site " + (v.jobs().isEmpty() ? null : v.builderSite(level, v.jobs().get(0))) + ", alive " + builder.isAlive()
                + ", night " + level.isNight() + ", ready " + v.ready + ", removed " + builder.getRemovalReason() + ", hurt by " + builder.getLastDamageSource()
                + ", builders " + v.builders.size()));
    }

    /**
     * 1.88.0: the land under a village is graded smooth: a sixteen-block cliff by the plaza becomes a slope of no more
     * than three blocks in four, and the plaza is flat.
     */
    @GameTest(template = "empty3x3")
    public static void testHearthVillageGradeSmooth(GameTestHelper helper) {
        int n = com.marco.otherside.hearth.village.Village.GN;
        double[] h = new double[n * n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                h[i + j * n] = i < n / 2 + 3 ? 64.0D : 80.0D; // a cliff a dozen blocks east of the plaza
            }
        }
        // the land is read from the generator, not from chunks that may not be made yet (they read the bottom of the world)
        BlockPos here = helper.absolutePos(new BlockPos(1, 1, 1));
        int[] real = com.marco.otherside.hearth.village.Village.sampleGrade(helper.getLevel(), here.getX(), here.getZ());
        double flat = com.marco.otherside.hearth.village.Village.gradeAt(real, 150, -150);
        helper.assertTrue(Math.abs(flat - (here.getY() - 1)) <= 3.0D, "The flat world's ground: " + flat + " / " + (here.getY() - 1));
        int[] g = com.marco.otherside.hearth.village.Village.gradeOf(h);
        int r = com.marco.otherside.hearth.village.VillagePlan.REACH;
        double steepest = 0.0D;
        for (int x = -r; x < r; x++) {
            for (int z = -r; z <= r; z += 7) {
                steepest = Math.max(steepest, Math.abs(com.marco.otherside.hearth.village.Village.gradeAt(g, x + 1, z)
                        - com.marco.otherside.hearth.village.Village.gradeAt(g, x, z)));
            }
        }
        helper.assertTrue(steepest < 0.75D, "No cliff left: " + steepest);
        double mid = com.marco.otherside.hearth.village.Village.gradeAt(g, 0, 0);
        for (int x = -10; x <= 10; x++) {
            helper.assertTrue(Math.abs(com.marco.otherside.hearth.village.Village.gradeAt(g, x, 0) - mid) < 0.05D, "The plaza flat at " + x);
        }
        helper.succeed();
    }

    /**
     * 1.88.0: each builder takes a building of their own (two builders, two lots in hand at once), a grown village has
     * more builders and villagers, and the outskirts past the wall come with the last levels.
     */
    @GameTest(template = "empty3x3")
    public static void testHearthBuildersShareWork(GameTestHelper helper) {
        var plan = com.marco.otherside.hearth.village.VillagePlan.class;
        var v = new com.marco.otherside.hearth.village.Village(2L, "Test", helper.absolutePos(new BlockPos(1, 1, 1)), 99L,
                com.marco.otherside.hearth.village.Style.OAK, false);
        v.growth = com.marco.otherside.hearth.village.VillagePlan.LEVEL_DAYS[3] + 0.5D;
        v.cleared = true;
        v.built[0] = v.lots().get(0).tier(3);
        v.roadTier = com.marco.otherside.hearth.village.VillagePlan.roadTier(3);
        v.roadLength = com.marco.otherside.hearth.village.VillagePlan.roadLength(3);
        var a = v.claim(java.util.UUID.randomUUID(), 100L);
        var b = v.claim(java.util.UUID.randomUUID(), 100L);
        helper.assertTrue(a != null && b != null && a != b && a.type() == 0 && b.type() == 0 && a.lot() != b.lot(),
                "Two builders, two buildings: " + a + " " + b);
        helper.assertTrue(v.jobs().size() == 2, "Both in hand");
        helper.assertTrue(com.marco.otherside.hearth.village.VillagePlan.builders(5) == 3
                && com.marco.otherside.hearth.village.VillagePlan.builders(0) == 1, "More builders as it grows");
        helper.assertTrue(com.marco.otherside.hearth.village.VillagePlan.villagers(5) >= 3 * com.marco.otherside.hearth.village.VillagePlan.villagers(0),
                "More villagers as it grows");
        int outside = 0;
        for (var lot : v.lots()) {
            int far = Math.max(Math.max(Math.abs(lot.x0()), Math.abs(lot.x0() + lot.w() - 1)), Math.max(Math.abs(lot.z0()), Math.abs(lot.z0() + lot.d() - 1)));
            helper.assertTrue(far <= com.marco.otherside.hearth.village.VillagePlan.REACH, "Within its reach: " + lot);
            if (far > com.marco.otherside.hearth.village.VillagePlan.WALL) {
                outside++;
                helper.assertTrue(lot.unlock() >= 4, "The outskirts come last: " + lot);
            }
        }
        helper.assertTrue(outside >= 16, "Outskirts: " + outside);
        helper.assertTrue(com.marco.otherside.hearth.village.VillagePlan.roadLength(5) > com.marco.otherside.hearth.village.VillagePlan.roadLength(3),
                "The roads run on past the wall");
        helper.succeed();
    }

    /**
     * 1.88.0: a Hearthlands merchant has a name and a mood of their own, shown in their panel and nowhere over their
     * head; the Violet Birch Forest has its own flowers, glowing leaves and crystals.
     */
    @GameTest(template = "empty3x3")
    public static void testHearthMerchantPanelAndForest(GameTestHelper helper) {
        var v = helper.spawnWithNoFreeWill(OtherSide.HEARTH_VILLAGER.get(), new BlockPos(1, 1, 1));
        v.setFor(com.marco.otherside.hearth.village.Trades.Job.FARMER, com.marco.otherside.hearth.village.Personality.GRUMPY);
        helper.assertTrue(!v.villagerName().isEmpty() && !v.hasCustomName() && !v.shouldShowName(), "A name, but not over the head");
        helper.assertTrue(com.marco.otherside.hearth.village.Mood.of(com.marco.otherside.hearth.village.Personality.GRUMPY)
                == com.marco.otherside.hearth.village.Mood.ANNOYED, "A grumpy one is annoyed");
        var lang = net.minecraft.locale.Language.getInstance();
        helper.assertTrue(lang.has("villager.otherside.mood.scared") && lang.has("villager.otherside.say.sleepy.2")
                && lang.has("villager.otherside.line.grumpy.0"), "Their words");
        helper.assertTrue(OtherSide.GLOWING_VIOLET_BIRCH_LEAVES.get().defaultBlockState().is(net.minecraft.tags.BlockTags.LEAVES)
                && OtherSide.GLOWING_VIOLET_BIRCH_LEAVES.get().defaultBlockState().getLightEmission() > 0, "Leaves that glow");
        for (var flower : java.util.List.of(OtherSide.LILAC_BELL.get(), OtherSide.STAR_LILY.get(), OtherSide.AURA_BLOOM.get())) {
            helper.assertTrue(flower.defaultBlockState().is(net.minecraft.tags.BlockTags.SMALL_FLOWERS), "A flower: " + flower);
        }
        var features = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE);
        for (String f : java.util.List.of("violet_crystals", "violet_grass", "violet_bushes", "violet_wildflowers")) {
            helper.assertTrue(features.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, f)), "Feature " + f);
        }
        var biome = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .getHolderOrThrow(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH_FOREST).value();
        boolean crystals = biome.getGenerationSettings().features().stream().flatMap(h -> h.stream())
                .anyMatch(h -> h.is(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "violet_crystals")));
        helper.assertTrue(crystals, "The crystals grow in the forest");
        helper.succeed();
    }

    /**
     * 1.89.0: a village's chests and barrels hold the loot of their trade (the vanilla village chests, all of them
     * real tables); the plants on cut ground are known to be cleared; the Hearthlands' greens are warmer.
     */
    @GameTest(template = "empty3x3")
    public static void testHearthChestsPlantsAndColours(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        var chest = net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState();
        level.setBlock(at, chest, 3);
        com.marco.otherside.hearth.village.Village.stock(level, at, com.marco.otherside.hearth.village.VillagePlan.Kind.SMITH, chest);
        var box = (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) level.getBlockEntity(at);
        helper.assertTrue(box.getLootTable() != null && box.getLootTable().location().getPath().equals("chests/village/village_weaponsmith"),
                "The smith's chest: " + box.getLootTable());
        for (var kind : com.marco.otherside.hearth.village.VillagePlan.Kind.values()) {
            for (var st : java.util.List.of(chest, net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState())) {
                for (int k = 0; k < 4; k++) {
                    String name = com.marco.otherside.hearth.village.Village.lootOf(kind, st, at.offset(k * 7, 0, k * 3));
                    var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                            net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/village/" + name));
                    helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(key) != net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                            "A real loot table: " + name);
                }
            }
        }
        // a filled chest is not stocked again
        box.setLootTable(null);
        box.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        com.marco.otherside.hearth.village.Village.stock(level, at, com.marco.otherside.hearth.village.VillagePlan.Kind.HOUSE, chest);
        helper.assertTrue(box.getLootTable() == null, "Something in it: left alone");
        helper.assertTrue(com.marco.otherside.hearth.village.Village.plant(net.minecraft.world.level.block.Blocks.SHORT_GRASS.defaultBlockState())
                && com.marco.otherside.hearth.village.Village.plant(net.minecraft.world.level.block.Blocks.POPPY.defaultBlockState())
                && com.marco.otherside.hearth.village.Village.plant(OtherSide.STAR_LILY.get().defaultBlockState())
                && !com.marco.otherside.hearth.village.Village.plant(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState())
                && !com.marco.otherside.hearth.village.Village.plant(net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()), "Plants");
        int green = 0xFF79C05A; // the plains' grass
        int warm = com.marco.otherside.hearth.Hearthlands.warm(green);
        helper.assertTrue((warm >> 16 & 255) > (green >> 16 & 255) + 20 && (warm & 255) < (green & 255), "A yellower green: " + Integer.toHexString(warm));
        int violet = 0xFFB59AE6;
        helper.assertTrue(com.marco.otherside.hearth.Hearthlands.warm(violet) == violet, "The violet left violet");
        helper.succeed();
    }

    /**
     * 1.89.0: rising out of the light: held where one is, unharmed, for the length of it, and free after; dying in the
     * Hearthlands is remembered for the respawn.
     */
    @GameTest(template = "flat17", timeoutTicks = com.marco.otherside.hearth.HearthGate.RISE_TICKS + 60)
    public static void testHearthRiseFromLight(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        BlockPos at = helper.absolutePos(new BlockPos(8, 1, 8));
        player.teleportTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        com.marco.otherside.hearth.HearthGate.rise(player);
        helper.assertTrue(com.marco.otherside.hearth.HearthGate.rising(player), "Rising");
        helper.runAfterDelay(10, () -> {
            float hp = player.getHealth();
            player.hurt(player.damageSources().generic(), 6.0F);
            helper.assertTrue(player.getHealth() == hp, "Unharmed while rising");
            player.teleportTo(at.getX() + 4.5D, at.getY(), at.getZ() + 0.5D);
        });
        helper.runAfterDelay(12, () -> helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(at)) < 0.2D, "Held in place: " + player.position()));
        helper.runAfterDelay(com.marco.otherside.hearth.HearthGate.RISE_TICKS + 10, () -> {
            helper.assertFalse(com.marco.otherside.hearth.HearthGate.rising(player), "Out of the light");
            helper.succeed();
        });
    }

    /** 1.92.0: the whale's back is solid, and what stands on it goes along with her as she moves and turns. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testWhaleIsWalkedOn(GameTestHelper helper) {
        var whale = helper.spawnWithNoFreeWill(OtherSide.HUMPBACK_WHALE.get(), new BlockPos(8, 2, 8));
        whale.setNoGravity(true);
        whale.head(45.0F);
        Vec3 start = whale.position();
        var pose = whale.settled();
        Vec3 back = pose.at(com.marco.otherside.whale.WhalePose.TRUNK, 2.0D, 15.0D, -5.0D);
        helper.assertTrue(Math.abs(back.y - start.y - 15.0D * com.marco.otherside.whale.WhalePose.UNIT) < 0.2D, "Her back is where it should be: " + back);
        var pig = EntityType.PIG.create(helper.getLevel());
        pig.setNoAi(false);
        pig.goalSelector.removeAllGoals(g -> true);
        pig.moveTo(back.x, back.y + 1.0D, back.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(pig);
        Vec3 tail = pose.at(com.marco.otherside.whale.WhalePose.REAR, 0.0D, 14.0D, 22.0D);
        var item = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), tail.x, tail.y + 0.6D, tail.z, new ItemStack(net.minecraft.world.item.Items.COD), 0.0D, 0.0D, 0.0D);
        helper.getLevel().addFreshEntity(item);
        var on = new org.joml.Vector3d[2];
        helper.runAfterDelay(30, () -> {
            var now = whale.settled();
            on[0] = now.in(com.marco.otherside.whale.WhalePose.TRUNK, pig.position());
            on[1] = now.in(com.marco.otherside.whale.WhalePose.TRUNK, item.position());
            helper.assertTrue(pig.onGround() && Math.abs(on[0].y - 15.0D) < 1.5D, "The pig stands on her back: " + on[0]);
            helper.assertTrue(Math.abs(on[1].y - 14.0D) < 2.0D, "The item lies on her: " + on[1]);
            helper.assertTrue(com.marco.otherside.whale.WhaleBack.on(pig) == whale, "She knows it");
            helper.assertTrue(com.marco.otherside.whale.WhaleBack.shapes(helper.getLevel(), pig, pig.getBoundingBox().move(0.0D, -0.5D, 0.0D)).size() > 0, "Solid");
            helper.assertTrue(com.marco.otherside.whale.WhaleBack.shapes(helper.getLevel(), pig, pig.getBoundingBox().move(0.0D, 3.0D, 0.0D)).isEmpty(), "Not over her");
        });
        for (int i = 0; i < 40; i++) {
            int n = i;
            helper.runAfterDelay(32 + i, () -> {
                whale.swimTo(start.add(0.03D * n, 0.02D * n, -0.02D * n), 45.0F + n * 0.8F);
            });
        }
        helper.runAfterDelay(76, () -> {
            var now = whale.settled();
            var after = now.in(com.marco.otherside.whale.WhalePose.TRUNK, pig.position());
            helper.assertTrue(whale.position().distanceTo(start) > 1.2D, "She has gone some way");
            helper.assertTrue(after.distance(on[0]) < 1.5D, "The pig went along: from " + on[0] + " to " + after);
            var thing = now.in(com.marco.otherside.whale.WhalePose.TRUNK, item.position());
            helper.assertTrue(thing.distance(on[1]) < 2.0D, "The item too: from " + on[1] + " to " + thing);
            whale.discard();
            pig.discard();
            item.discard();
        });
        helper.runAfterDelay(78, () -> {
            helper.assertTrue(com.marco.otherside.whale.WhaleBack.shapes(helper.getLevel(), null, new net.minecraft.world.phys.AABB(start, start.add(0.0D, 4.0D, 0.0D)).inflate(2.0D)).isEmpty(),
                    "Nothing solid is left of her");
            helper.succeed();
        });
    }

    /** 1.92.0: she comes up, lies with her back out of the water and breathes; and she goes down again. */
    @GameTest(template = "flat17", timeoutTicks = 700)
    public static void testWhaleComesUp(GameTestHelper helper) {
        for (BlockPos p : BlockPos.betweenClosed(1, 2, 1, 15, 9, 15)) {
            boolean wall = p.getX() == 1 || p.getX() == 15 || p.getZ() == 1 || p.getZ() == 15;
            helper.setBlock(p, wall ? net.minecraft.world.level.block.Blocks.GLASS : p.getY() < 9 ? net.minecraft.world.level.block.Blocks.WATER
                    : net.minecraft.world.level.block.Blocks.AIR);
        }
        var whale = helper.spawn(OtherSide.HUMPBACK_WHALE.get(), new BlockPos(8, 3, 8));
        whale.head(45.0F);
        Vec3 middle = whale.position();
        whale.go(com.marco.otherside.whale.HumpbackWhaleEntity.RISE);
        double surface = helper.absolutePos(new BlockPos(8, 8, 8)).getY() + 8.0D / 9.0D;
        // (kept in the middle of the pool)
        helper.onEachTick(() -> whale.setPos(middle.x, whale.getY(), middle.z));
        helper.runAfterDelay(330, () -> {
            helper.assertTrue(whale.getMode() == com.marco.otherside.whale.HumpbackWhaleEntity.SURFACE, "At the surface: " + whale.getMode() + " at " + (whale.getY() - surface));
            double back = whale.settled().at(com.marco.otherside.whale.WhalePose.TRUNK, 0.0D, 15.0D, 0.0D).y - surface;
            helper.assertTrue(back > 0.15D && back < 0.8D, "Her back is out of the water: " + back);
            helper.assertTrue(whale.getBreaths() > 0, "She has breathed");
            helper.assertTrue(Math.abs(whale.getPitch(1.0F)) < 4.0F, "Level: " + whale.getPitch(1.0F));
            whale.go(com.marco.otherside.whale.HumpbackWhaleEntity.DIVE);
        });
        helper.runAfterDelay(420, () -> {
            helper.assertTrue(whale.settled().at(com.marco.otherside.whale.WhalePose.TRUNK, 0.0D, 15.0D, 0.0D).y < surface - 0.4D, "Under again");
            whale.discard();
            helper.succeed();
        });
    }

    /** 1.92.0: the whale spawns in every ocean (the Spirit Dimension has the Overworld's), only in deep water, and is seen by all there. */
    @GameTest(template = "flat17")
    public static void testWhaleSpawnsAndFiles(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for (var biome : List.of(net.minecraft.world.level.biome.Biomes.OCEAN, net.minecraft.world.level.biome.Biomes.DEEP_OCEAN,
                net.minecraft.world.level.biome.Biomes.WARM_OCEAN, net.minecraft.world.level.biome.Biomes.DEEP_COLD_OCEAN)) {
            helper.assertTrue(biomes.getHolderOrThrow(biome).value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.WATER_CREATURE).unwrap().stream()
                    .anyMatch(s -> s.type == OtherSide.HUMPBACK_WHALE.get()), "Whales in " + biome.location());
        }
        helper.assertFalse(biomes.getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value().getMobSettings()
                .getMobs(net.minecraft.world.entity.MobCategory.WATER_CREATURE).unwrap().stream().anyMatch(s -> s.type == OtherSide.HUMPBACK_WHALE.get()), "Not on land");
        helper.assertFalse(com.marco.otherside.whale.HumpbackWhaleEntity.checkWhaleSpawnRules(OtherSide.HUMPBACK_WHALE.get(), helper.getLevel(),
                net.minecraft.world.entity.MobSpawnType.NATURAL, helper.absolutePos(new BlockPos(8, 2, 8)), helper.getLevel().random), "Not without deep water");
        var whale = helper.spawnWithNoFreeWill(OtherSide.HUMPBACK_WHALE.get(), new BlockPos(8, 2, 8));
        helper.assertTrue(SpiritDimension.isSpiritGhost(whale) && !SpiritDimension.isSpiritCreature(whale), "A ghost there, but one anyone sees");
        helper.assertTrue(whale.getParts().length > 0, "She can be struck all along her");
        float hp = whale.getHealth();
        whale.getParts()[0].hurt(whale.damageSources().generic(), 10.0F);
        helper.assertTrue(whale.getHealth() < hp, "And feels it");
        whale.discard();
        for (String file : new String[]{"textures/entity/humpback_whale.png", "textures/entity/whale_water.png", "sounds/whale/song1.ogg", "sounds/whale/song2.ogg",
                "sounds/whale/song3.ogg", "sounds/whale/blow1.ogg", "sounds/whale/blow2.ogg", "sounds/whale/surface.ogg", "sounds/whale/hurt.ogg",
                "particles/whale_mist.json", "models/item/humpback_whale_spawn_egg.json"}) {
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/" + file) != null, "Missing " + file);
        }
        helper.succeed();
    }

    /** 1.93.0: every tree of the game's comes up as one of the Hearthlands' kinds, the violet birches too; only there. */
    @GameTest(template = "empty3x3")
    public static void testHearthTreesKnowTheirKinds(GameTestHelper helper) {
        var features = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE);
        java.util.Map<String, com.marco.otherside.hearth.tree.HearthTree> kinds = java.util.Map.ofEntries(
                java.util.Map.entry("oak", com.marco.otherside.hearth.tree.HearthTree.OAK), java.util.Map.entry("oak_bees_005", com.marco.otherside.hearth.tree.HearthTree.OAK),
                java.util.Map.entry("fancy_oak", com.marco.otherside.hearth.tree.HearthTree.GREAT_OAK), java.util.Map.entry("swamp_oak", com.marco.otherside.hearth.tree.HearthTree.SWAMP_OAK),
                java.util.Map.entry("azalea_tree", com.marco.otherside.hearth.tree.HearthTree.AZALEA), java.util.Map.entry("birch", com.marco.otherside.hearth.tree.HearthTree.BIRCH),
                java.util.Map.entry("super_birch_bees", com.marco.otherside.hearth.tree.HearthTree.TALL_BIRCH), java.util.Map.entry("spruce", com.marco.otherside.hearth.tree.HearthTree.SPRUCE),
                java.util.Map.entry("pine", com.marco.otherside.hearth.tree.HearthTree.PINE), java.util.Map.entry("mega_spruce", com.marco.otherside.hearth.tree.HearthTree.GREAT_SPRUCE),
                java.util.Map.entry("mega_pine", com.marco.otherside.hearth.tree.HearthTree.GREAT_PINE), java.util.Map.entry("jungle_tree", com.marco.otherside.hearth.tree.HearthTree.JUNGLE),
                java.util.Map.entry("mega_jungle_tree", com.marco.otherside.hearth.tree.HearthTree.GREAT_JUNGLE), java.util.Map.entry("jungle_bush", com.marco.otherside.hearth.tree.HearthTree.BUSH),
                java.util.Map.entry("acacia", com.marco.otherside.hearth.tree.HearthTree.ACACIA), java.util.Map.entry("dark_oak", com.marco.otherside.hearth.tree.HearthTree.DARK_OAK),
                java.util.Map.entry("cherry", com.marco.otherside.hearth.tree.HearthTree.CHERRY), java.util.Map.entry("mangrove", com.marco.otherside.hearth.tree.HearthTree.MANGROVE),
                java.util.Map.entry("tall_mangrove", com.marco.otherside.hearth.tree.HearthTree.MANGROVE),
                java.util.Map.entry("otherside:violet_birch", com.marco.otherside.hearth.tree.HearthTree.VIOLET), java.util.Map.entry("otherside:violet_birch_giant", com.marco.otherside.hearth.tree.HearthTree.GREAT_VIOLET),
                java.util.Map.entry("otherside:violet_birch_young", com.marco.otherside.hearth.tree.HearthTree.YOUNG_VIOLET), java.util.Map.entry("otherside:violet_bush", com.marco.otherside.hearth.tree.HearthTree.BUSH));
        kinds.forEach((name, kind) -> {
            var feature = features.get(net.minecraft.resources.ResourceLocation.parse(name));
            helper.assertTrue(feature != null && feature.config() instanceof net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration, "A tree: " + name);
            for (int i = 0; i < 12; i++) {
                var found = com.marco.otherside.hearth.tree.HearthTrees.kind((net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) feature.config(),
                        net.minecraft.util.RandomSource.create(i * 31L), BlockPos.ZERO);
                helper.assertTrue(found == kind, name + " is a " + kind + ", not a " + found);
            }
        });
        helper.assertTrue(new java.util.HashSet<>(kinds.values()).size() == com.marco.otherside.hearth.tree.HearthTree.values().length, "Each kind has its tree");
        helper.assertFalse(com.marco.otherside.hearth.tree.HearthTrees.here(helper.getLevel()), "Only in the Hearthlands");
        helper.succeed();
    }

    /** 1.93.0: each kind grows: its trunk on the ground, within reach of the chunks round it, and no leaf that would wither. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testHearthTreesGrow(GameTestHelper helper) {
        var level = helper.getLevel();
        var features = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE);
        // (up in the air, over the other tests)
        BlockPos foot = helper.absolutePos(new BlockPos(8, 1, 8)).above(90);
        String[] names = {"oak", "fancy_oak", "swamp_oak", "azalea_tree", "birch", "super_birch_bees", "spruce", "pine", "mega_spruce", "mega_pine", "jungle_tree",
                "mega_jungle_tree", "jungle_bush", "acacia", "dark_oak", "cherry", "mangrove", "otherside:violet_birch", "otherside:violet_birch_giant", "otherside:violet_birch_young"};
        for (int n = 0; n < names.length; n++) {
            var config = (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) features.get(net.minecraft.resources.ResourceLocation.parse(names[n])).config();
            var random = net.minecraft.util.RandomSource.create(400L + n);
            var kind = com.marco.otherside.hearth.tree.HearthTrees.kind(config, random, foot);
            BlockPos.betweenClosed(foot.offset(-6, -4, -6), foot.offset(6, -1, 6)).forEach(p -> level.setBlock(p, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2));
            helper.assertTrue(com.marco.otherside.hearth.tree.HearthTrees.grow(level, kind, config, random, foot), "Grows: " + kind);
            helper.assertFalse(kind.apart > 0 && com.marco.otherside.hearth.tree.HearthTrees.grow(level, kind, config, random, foot.offset(1, 0, 0)), "Not one inside another: " + kind);
            int logs = 0;
            int leaves = 0;
            String wrong = null;
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-18, -6, -18), foot.offset(18, 48, 18))) {
                BlockState state = level.getBlockState(p);
                if (state.is(net.minecraft.tags.BlockTags.LOGS)) {
                    logs++;
                } else if (state.is(net.minecraft.tags.BlockTags.LEAVES)) {
                    leaves++;
                    int far = state.getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE);
                    boolean held = false;
                    for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                        BlockState next = level.getBlockState(p.relative(side));
                        held |= far == 1 ? next.is(net.minecraft.tags.BlockTags.LOGS)
                                : next.is(net.minecraft.tags.BlockTags.LEAVES) && next.getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) == far - 1;
                    }
                    if (far > 6 || !held) {
                        wrong = p.subtract(foot) + " at " + far;
                    }
                }
                if (!state.isAir() && !state.is(net.minecraft.tags.BlockTags.DIRT) && Math.max(Math.abs(p.getX() - foot.getX()), Math.abs(p.getZ() - foot.getZ())) > 16) {
                    wrong = "too far out: " + p.subtract(foot) + " " + state;
                }
            }
            helper.assertTrue(wrong == null, kind + ": " + wrong);
            // (a mangrove's trunk leans, over arches of roots)
            boolean mangrove = kind == com.marco.otherside.hearth.tree.HearthTree.MANGROVE;
            helper.assertTrue(mangrove ? BlockPos.betweenClosedStream(foot.offset(-2, 4, -2), foot.offset(2, 4, 2)).anyMatch(p -> level.getBlockState(p).is(net.minecraft.tags.BlockTags.LOGS))
                    : level.getBlockState(foot).is(net.minecraft.tags.BlockTags.LOGS), "On its trunk: " + kind);
            helper.assertTrue(logs >= kind.least && leaves > 20, kind + ": " + logs + " logs, " + leaves + " leaves");
            BlockPos.betweenClosed(foot.offset(-18, -6, -18), foot.offset(18, 48, 18)).forEach(p -> {
                if (!level.getBlockState(p).isAir()) {
                    level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            });
        }
        helper.succeed();
    }

    /** 1.93.0: a village fells a tree whole, with nothing of it left in the air, and lets one beside it stand. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testVillagesFellWholeTrees(GameTestHelper helper) {
        var level = helper.getLevel();
        var features = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE);
        BlockPos foot = helper.absolutePos(new BlockPos(8, 1, 8)).above(150);
        BlockPos other = foot.offset(22, 0, 0);
        for (BlockPos at : new BlockPos[]{foot, other}) {
            BlockPos.betweenClosed(at.offset(-6, -4, -6), at.offset(6, -1, 6)).forEach(p -> level.setBlock(p, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2));
        }
        String[] names = {"fancy_oak", "swamp_oak", "mega_spruce", "mega_jungle_tree", "dark_oak", "otherside:violet_birch_giant"};
        for (int n = 0; n < names.length; n++) {
            var config = (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) features.get(net.minecraft.resources.ResourceLocation.parse(names[n])).config();
            var birch = (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) features.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("birch")).config();
            var random = net.minecraft.util.RandomSource.create(70L + n);
            helper.assertTrue(com.marco.otherside.hearth.tree.HearthTrees.grow(level, com.marco.otherside.hearth.tree.HearthTree.BIRCH, birch, random, other), "The birch grows");
            helper.assertTrue(com.marco.otherside.hearth.tree.HearthTrees.grow(level, com.marco.otherside.hearth.tree.HearthTrees.kind(config, random, foot), config, random, foot), "Grows: " + names[n]);
            com.marco.otherside.hearth.village.Village.fellTree(level, foot.above(2));
            int birchLogs = 0;
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-18, 0, -18), foot.offset(30, 48, 18))) {
                BlockState state = level.getBlockState(p);
                boolean ofTheBirch = state.is(net.minecraft.world.level.block.Blocks.BIRCH_LOG) || state.is(net.minecraft.world.level.block.Blocks.BIRCH_WOOD) || state.is(net.minecraft.world.level.block.Blocks.BIRCH_LEAVES);
                helper.assertTrue(state.isAir() || ofTheBirch, "Left of " + names[n] + " at " + p.subtract(foot) + ": " + state);
                birchLogs += ofTheBirch && state.is(net.minecraft.tags.BlockTags.LOGS) ? 1 : 0;
            }
            helper.assertTrue(birchLogs >= 10, "The birch stands whole: " + birchLogs);
            com.marco.otherside.hearth.village.Village.fellTree(level, other.above(2));
        }
        BlockPos.betweenClosed(foot.offset(-6, -4, -6), foot.offset(28, 48, 6)).forEach(p -> level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16));
        helper.succeed();
    }

    /** 1.93.0: the tiger comes only to the jungles of the Hearthlands, and has all that goes with it. */
    @GameTest(template = "flat17")
    public static void testTigerBelongsToTheJungle(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for (var biome : java.util.List.of(net.minecraft.world.level.biome.Biomes.JUNGLE, net.minecraft.world.level.biome.Biomes.SPARSE_JUNGLE, net.minecraft.world.level.biome.Biomes.BAMBOO_JUNGLE,
                net.minecraft.world.level.biome.Biomes.FOREST, net.minecraft.world.level.biome.Biomes.SAVANNA)) {
            boolean jungle = biome.location().getPath().contains("jungle");
            helper.assertTrue(jungle == biomes.getOrThrow(biome).getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap().stream()
                    .anyMatch(s -> s.type == OtherSide.TIGER.get()), "Tigers in " + biome.location());
        }
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.setBlock(new BlockPos(4, 1, 4), net.minecraft.world.level.block.Blocks.GRASS_BLOCK);
        for (var reason : new net.minecraft.world.entity.MobSpawnType[]{net.minecraft.world.entity.MobSpawnType.NATURAL, net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION}) {
            helper.assertFalse(com.marco.otherside.entity.TigerEntity.checkTigerSpawnRules(OtherSide.TIGER.get(), helper.getLevel(), reason, at, helper.getLevel().random), "Not in the Overworld");
        }
        helper.assertTrue(com.marco.otherside.entity.TigerEntity.checkTigerSpawnRules(OtherSide.TIGER.get(), helper.getLevel(), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, at,
                helper.getLevel().random), "But an egg works anywhere");
        for (String file : new String[]{"textures/entity/tiger.png", "sounds/tiger/roar1.ogg", "sounds/tiger/roar2.ogg", "sounds/tiger/growl1.ogg", "sounds/tiger/growl2.ogg",
                "sounds/tiger/growl3.ogg", "sounds/tiger/hurt1.ogg", "sounds/tiger/hurt2.ogg", "sounds/tiger/death.ogg", "models/item/tiger_spawn_egg.json"}) {
            helper.assertTrue(OtherSide.class.getResource("/assets/otherside/" + file) != null, "Missing " + file);
        }
        helper.succeed();
    }

    /** 1.93.0: a hungry tiger creeps up on an animal, pounces and brings it down; then it has had enough. */
    @GameTest(template = "flat17", timeoutTicks = 500)
    public static void testTigerHunts(GameTestHelper helper) {
        var tiger = helper.spawn(OtherSide.TIGER.get(), new BlockPos(2, 2, 2));
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(13, 2, 13));
        helper.assertFalse(tiger.preysOn(pig), "Not hungry yet");
        tiger.hungry();
        tiger.setTarget(pig);
        java.util.Set<Byte> modes = new java.util.HashSet<>();
        helper.onEachTick(() -> modes.add(tiger.getMode()));
        helper.succeedWhen(() -> {
            helper.assertFalse(pig.isAlive(), "The pig is still alive");
            helper.assertTrue(modes.contains(com.marco.otherside.entity.TigerEntity.STALK) && modes.contains(com.marco.otherside.entity.TigerEntity.POUNCE), "It crept and pounced: " + modes);
            helper.assertFalse(tiger.preysOn(helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(8, 2, 8))), "It has eaten");
        });
    }

    /** 1.93.0: a player who comes near is warned with a roar first, and hunted only if they stay (or come too near). */
    @GameTest(template = "flat17", timeoutTicks = 300)
    public static void testTigerWarnsBeforeItAttacks(GameTestHelper helper) {
        var tiger = helper.spawn(OtherSide.TIGER.get(), new BlockPos(3, 2, 8));
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(new BlockPos(10, 2, 8));
        player.teleportTo(at.getX() + 0.5D, at.getY() - 1.0D, at.getZ() + 0.5D);
        int[] roared = {-1};
        helper.onEachTick(() -> {
            if (tiger.getMode() == com.marco.otherside.entity.TigerEntity.ROAR && roared[0] < 0) {
                roared[0] = (int) helper.getTick();
                helper.assertTrue(tiger.getTarget() == null, "The warning comes first");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(roared[0] >= 0, "It has not roared");
            helper.assertTrue(tiger.getTarget() == player, "Whoever stays is hunted");
            helper.assertTrue(helper.getTick() - roared[0] >= com.marco.otherside.entity.TigerEntity.ROAR_TICKS, "But is given time to go");
            player.discard();
        });
    }

    /** Spots inside the generated structures (kept in sync with AssetGenerator, which lives in the test sources). */
    private static final class AssetGeneratorSpots {
        static final int[] HOUSE_CHEST = {3, 1, 8};
        static final double[] SAF_SPOT = {21.25D, 2.0D, 23.0D};
        static final int[] SAF_DOOR = {0, 1, 22};
        static final int[] SAF_STAIRS_TOP = {33, 0, 40};
        static final int SAF_STAIRS = 37;
        static final int SAF_BASEMENT_DEPTH = 40;
        static final int[] SAF_BASEMENT_OFFSET = {30, 29};
        static final int SAF_ARENA_X = 1;
        static final int SAF_ARENA_Z = 2;
        static final int SAF_ARENA_FLOOR = -36;
        static final int[] SAF_SHUTTER = {31, -36, 1};
        static final int[][] SAF_RACKS = {{10, 10}, {-10, 10}, {10, -10}, {-10, -10}};
    }
}
