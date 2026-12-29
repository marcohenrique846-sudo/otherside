package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.HearthGate;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.nether.ColossalDragonEntity;
import com.marco.otherside.nether.DragonOrbEntity;
import com.marco.otherside.nether.Dragons;
import com.marco.otherside.nether.FrozenBastionPiece;
import com.marco.otherside.nether.NetherDragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 1.96.0: the cards of the two worlds only once, the colossal dragons, a dragon's name, and the Frozen Bastion. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class ColossalGameTests {

    /** 1.97.0: a dragon that spawns is always the small one, in its own size, and no egg gives the colossal; the grown one is far larger, but no giant. */
    @GameTest(template = "flat17")
    public static void testDragonsSpawnSmall(GameTestHelper helper) {
        for (var type : List.of(OtherSide.RED_DRAGON, OtherSide.SNOW_DRAGON)) {
            for (int i = 0; i < 12; i++) {
                var dragon = type.get().create(helper.getLevel());
                dragon.moveTo(helper.absoluteVec(new Vec3(8.5D, 2.0D, 8.5D)));
                dragon.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(dragon.blockPosition()),
                        net.minecraft.world.entity.MobSpawnType.NATURAL, null);
                helper.assertFalse(dragon.isBaby(), "Never shrunk further");
                helper.assertTrue(Math.abs(dragon.getBbHeight() - type.get().getHeight()) < 0.01F && dragon.getBbHeight() < 2.5F, "Its size as before: " + dragon.getBbHeight());
                dragon.discard();
            }
        }
        for (var great : List.of(OtherSide.COLOSSAL_ICE_DRAGON, OtherSide.COLOSSAL_RED_DRAGON)) {
            helper.assertTrue(net.minecraft.world.item.SpawnEggItem.byId(great.get()) == null, "A colossal dragon has no egg");
            helper.assertTrue(great.get().getHeight() > 4.0F && great.get().getHeight() < 7.0F, "Its size: " + great.get().getHeight());
        }
        helper.succeed();
    }

    /** One is new to a world once: nobody is asked where to live any more; what world one was in outlives death. */
    @GameTest(template = "flat17")
    public static void testNewToTheWorldOnce(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getPersistentData().remove(Player.PERSISTED_NBT_TAG);
        helper.assertTrue(HearthGate.firstTime(player), "New here");
        helper.assertFalse(HearthGate.firstTime(player), "Once");
        ServerPlayer old = helper.makeMockServerPlayerInLevel();
        old.getPersistentData().remove(Player.PERSISTED_NBT_TAG);
        old.getStats().setValue(old, Stats.CUSTOM.get(Stats.PLAY_TIME), 400);
        helper.assertFalse(HearthGate.firstTime(old), "Played here before");
        helper.assertFalse(HearthGate.fromHearth(player), "From the Overworld");
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).putBoolean("otherside_from_hearthlands", true);
        helper.assertTrue(HearthGate.fromHearth(player), "From the Hearthlands");
        player.discard();
        old.discard();
        helper.succeed();
    }

    /** A new world of the default type has the Hearthlands for its Overworld, the Nether and the End as they were, and no Hearthlands apart. */
    @GameTest(template = "empty3x3")
    public static void testHearthlandsAreTheOverworld(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var stems = net.minecraft.world.level.levelgen.presets.WorldPresets.createNormalWorldDimensions(access).dimensions();
        var over = stems.get(net.minecraft.world.level.dimension.LevelStem.OVERWORLD).generator();
        helper.assertTrue(over instanceof com.marco.otherside.hearth.HearthGenerator, "The Overworld is made by " + over);
        helper.assertTrue(over.getBiomeSource().possibleBiomes().stream().anyMatch(b -> b.is(Hearthlands.VIOLET_BIRCH_FOREST)), "The violet forest is in it");
        helper.assertTrue(stems.containsKey(net.minecraft.world.level.dimension.LevelStem.NETHER) && stems.containsKey(net.minecraft.world.level.dimension.LevelStem.END) && stems.size() == 3, "And the others: " + stems.keySet());
        helper.assertTrue(helper.getLevel().getServer().getLevel(Hearthlands.LEVEL) == null, "No Hearthlands apart from it");
        helper.assertFalse(Hearthlands.in(helper.getLevel()) || Hearthlands.replaced(helper.getLevel().getServer()), "A flat world is not them");
        helper.succeed();
    }

    /** Where one may be set down: not in water, nor beside it, nor in the air. */
    @GameTest(template = "flat17")
    public static void testDryGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos feet = helper.absolutePos(new BlockPos(8, 2, 8));
        level.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
        helper.assertTrue(Hearthlands.dry(level, feet), "On the ground");
        helper.assertFalse(Hearthlands.dry(level, feet.above(2)), "Not in the air");
        level.setBlockAndUpdate(feet.offset(1, -1, 0), Blocks.WATER.defaultBlockState());
        helper.assertFalse(Hearthlands.dry(level, feet), "Not beside water");
        level.setBlockAndUpdate(feet.offset(1, -1, 0), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(feet, Blocks.STONE.defaultBlockState());
        helper.assertFalse(Hearthlands.dry(level, feet), "Not in the rock");
        helper.succeed();
    }

    private static ServerPlayer owner(GameTestHelper helper, NetherDragonEntity dragon) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(dragon.position().add(3.5D, 0.0D, 0.0D));
        dragon.tame(player);
        return player;
    }

    /** Its owner names it from the panel, and with a name tag; nobody else does, nor from far away. */
    @GameTest(template = "flat17", batch = "colossal")
    public static void testDragonIsNamed(GameTestHelper helper) {
        NetherDragonEntity dragon = helper.spawnWithNoFreeWill(OtherSide.SNOW_DRAGON.get(), new BlockPos(8, 2, 8));
        ServerPlayer player = owner(helper, dragon);
        ServerPlayer other = helper.makeMockServerPlayerInLevel();
        other.setPos(player.position());
        Dragons.order(other, new Dragons.Order(dragon.getId(), "Meu", true));
        helper.assertTrue(!dragon.hasCustomName() && !dragon.isOrderedToSit(), "Not by another");
        Dragons.order(player, new Dragons.Order(dragon.getId(), "  Nevasca  ", true));
        helper.assertTrue(dragon.hasCustomName() && dragon.getCustomName().getString().equals("Nevasca") && dragon.isOrderedToSit(), "Named, and stays: " + dragon.getCustomName());
        Dragons.order(player, new Dragons.Order(dragon.getId(), "x".repeat(60), false));
        helper.assertTrue(dragon.getCustomName().getString().length() == Dragons.NAME_LENGTH && !dragon.isOrderedToSit(), "No longer than it may be");
        Dragons.order(player, new Dragons.Order(dragon.getId(), "", false));
        helper.assertTrue(!dragon.hasCustomName(), "Its name taken back");
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Geada"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tag);
        helper.assertTrue(dragon.mobInteract(player, InteractionHand.MAIN_HAND) == InteractionResult.PASS && !dragon.isOrderedToSit(), "The tag is left to do its work");
        player.setPos(player.position().add(60.0D, 0.0D, 0.0D));
        Dragons.order(player, new Dragons.Order(dragon.getId(), "Longe", false));
        helper.assertTrue(!dragon.hasCustomName(), "Not from afar");
        player.discard();
        other.discard();
        helper.succeed();
    }

    /** A heart makes a tame dragon colossal: the same name and owner, of its own kind; a young one, or one with no room, stays as it is. */
    @GameTest(template = "flat17", timeoutTicks = NetherDragonEntity.EVOLVE_TICKS + 100, batch = "colossal", skyAccess = true)
    public static void testDragonBecomesColossal(GameTestHelper helper) {
        NetherDragonEntity dragon = helper.spawn(OtherSide.RED_DRAGON.get(), new BlockPos(8, 2, 8));
        ServerPlayer player = owner(helper, dragon);
        dragon.setCustomName(Component.literal("Brasa"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.COLOSSAL_HEART.get()));
        dragon.setBaby(true);
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dragon.isEvolving() && player.getMainHandItem().getCount() == 1, "Too young");
        dragon.setBaby(false);
        BlockPos roof = dragon.blockPosition().above(4);
        helper.getLevel().setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dragon.isEvolving() && player.getMainHandItem().getCount() == 1, "No room");
        helper.getLevel().setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(dragon.isEvolving() && player.getMainHandItem().isEmpty(), "It changes, and the heart is gone");
        helper.succeedWhen(() -> {
            helper.assertTrue(dragon.isRemoved(), "The small one is gone");
            var great = helper.getLevel().getEntitiesOfClass(ColossalDragonEntity.class, helper.getBounds().inflate(20.0D));
            helper.assertTrue(great.size() == 1, "One colossal dragon: " + great.size());
            ColossalDragonEntity one = great.getFirst();
            helper.assertTrue(!one.isSnow() && one.isOwnedBy(player) && one.getCustomName().getString().equals("Brasa") && one.getHealth() == 300.0F && one.getMaxHealth() == 300.0F, "Itself still: " + one + ", " + one.getHealth());
            helper.assertTrue(helper.getLevel().noCollision(one), "Not stuck in anything");
            one.discard();
            player.discard();
        });
    }

    /** Its owner gets on it, and one more behind; the jump key sends it up; it lands again when let down. */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "colossal", skyAccess = true)
    public static void testColossalIsRidden(GameTestHelper helper) {
        ColossalDragonEntity dragon = helper.spawn(OtherSide.COLOSSAL_ICE_DRAGON.get(), new BlockPos(8, 2, 8));
        ServerPlayer player = owner(helper, dragon);
        ServerPlayer other = helper.makeMockServerPlayerInLevel();
        other.setPos(player.position());
        dragon.mobInteract(other, InteractionHand.MAIN_HAND);
        helper.assertTrue(dragon.getPassengers().isEmpty(), "Not by a stranger alone");
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        dragon.mobInteract(other, InteractionHand.MAIN_HAND);
        helper.assertTrue(dragon.getPassengers().size() == 2 && dragon.getControllingPassenger() == player, "Two on it, its owner steering");
        dragon.positionRider(player);
        dragon.positionRider(other);
        double up = player.getY() - dragon.getY();
        helper.assertTrue(up > 5.0D && up < 6.8D && player.distanceTo(other) > 0.7F, "On its back: " + up + ", apart " + player.distanceTo(other));
        helper.assertTrue(!dragon.isFlying(), "On the ground");
        dragon.setLift(true);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(dragon.isFlying() && dragon.isNoGravity(), "On the wing");
            dragon.setLift(false);
            Dragons.keys(player, new Dragons.Keys(false, true));
        });
        boolean[] breath = new boolean[1];
        helper.onEachTick(() -> breath[0] |= !helper.getLevel().getEntitiesOfClass(DragonOrbEntity.class, dragon.getBoundingBox().inflate(40.0D), o -> o.getOwner() == dragon && o.isIce()).isEmpty());
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(breath[0], "It breathed");
            other.stopRiding();
            player.stopRiding();
            helper.assertTrue(helper.getLevel().noCollision(player) && player.distanceTo(dragon) > 2.0F, "Set down beside it: " + player.position().subtract(dragon.position()));
            player.discard();
            other.discard();
            dragon.discard();
            helper.succeed();
        });
    }

    /** Its breath hurts and burns all round where it bursts, but not its owner nor their animals. */
    @GameTest(template = "flat17", timeoutTicks = 80, batch = "colossal")
    public static void testColossalBreath(GameTestHelper helper) {
        ColossalDragonEntity dragon = helper.spawnWithNoFreeWill(OtherSide.COLOSSAL_RED_DRAGON.get(), new BlockPos(8, 2, 3));
        ServerPlayer player = owner(helper, dragon);
        var golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(8, 2, 14));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(10, 2, 14));
        var cat = helper.spawnWithNoFreeWill(EntityType.CAT, new BlockPos(6, 2, 14));
        cat.tame(player);
        player.setPos(golem.position().add(0.0D, 0.0D, 2.0D));
        Vec3 from = golem.position().add(0.0D, 6.0D, -6.0D);
        helper.getLevel().addFreshEntity(new DragonOrbEntity(helper.getLevel(), dragon, from, golem.getBoundingBox().getCenter().subtract(from)));
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth() && cow.getHealth() < cow.getMaxHealth() && cow.isOnFire(), "Hurt: " + golem.getHealth() + ", " + cow.getHealth());
            helper.assertTrue(cat.getHealth() == cat.getMaxHealth() && player.getHealth() == player.getMaxHealth(), "Its own spared");
            player.discard();
            dragon.discard();
        });
    }

    /**
     * 1.101.0: a tamed one goes for whom its owner hits and who hits its owner, and for nobody else, not even one who hits it; and
     * breathing of itself it hurts its target alone. A wild one still hits back.
     */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "colossal", skyAccess = true)
    public static void testColossalMindsItsOwnerAlone(GameTestHelper helper) {
        ColossalDragonEntity dragon = helper.spawn(OtherSide.COLOSSAL_RED_DRAGON.get(), new BlockPos(8, 2, 4));
        ServerPlayer player = owner(helper, dragon);
        var golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(8, 2, 14));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(9, 2, 14));
        dragon.hurt(helper.getLevel().damageSources().mobAttack(golem), 5.0F);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(dragon.getTarget() == null, "Not for its own sake: " + dragon.getTarget());
            player.tickCount += 200; // (one just come hits nobody it would mind)
            player.setLastHurtMob(golem);
        });
        helper.runAfterDelay(26, () -> helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "Its owner's quarry is hurt: " + dragon.getTarget());
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth() && !cow.isOnFire(), "The one beside it is not: " + cow.getHealth());
            player.discard();
            dragon.discard();
        }));
    }

    /** 1.101.0: the breath leaves between the jaws: ahead of the dragon and where its neck puts its head in each posture. */
    @GameTest(template = "empty3x3")
    public static void testDragonBreathLeavesTheMouth(GameTestHelper helper) {
        Vec3 stands = com.marco.otherside.nether.ColossalDragonPose.mouth(false, false, true, 0.0F, 0.0F, 0.0F, 0.0F);
        Vec3 flies = com.marco.otherside.nether.ColossalDragonPose.mouth(true, false, true, 0.0F, 0.0F, 0.0F, 0.0F);
        Vec3 lies = com.marco.otherside.nether.ColossalDragonPose.mouth(false, true, true, 0.0F, 0.0F, 0.0F, 0.0F);
        helper.assertTrue(stands.y > flies.y && flies.y > lies.y && lies.y > 0.5D, "High, stretched, low: " + stands + flies + lies);
        helper.assertTrue(flies.z > stands.z + 0.5D && stands.z > 5.0D && Math.abs(stands.x) < 0.01D, "Before it: " + stands + flies);
        Vec3 left = com.marco.otherside.nether.ColossalDragonPose.mouth(false, false, true, 0.0F, -50.0F, 0.0F, 0.0F);
        Vec3 east = com.marco.otherside.nether.ColossalDragonPose.mouth(false, false, true, -90.0F, 0.0F, 0.0F, 0.0F);
        helper.assertTrue(left.x > 1.0D && east.x > 5.0D && Math.abs(east.z) < 0.01D, "Where it looks: " + left + ", where it faces: " + east);
        helper.succeed();
    }

    /** The bastion, built in the Nether: its chests and its guards are there, and all of them can be walked to from the gate. */
    @GameTest(template = "empty3x3", timeoutTicks = 1200, batch = "frozenBastion")
    public static void testFrozenBastion(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        var structure = nether.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "frozen_bastion"));
        var random = new java.util.Random();
        ChunkPos chunk = new ChunkPos(2000 + random.nextInt(4000), 2000 + random.nextInt(4000));
        var generator = nether.getChunkSource().getGenerator();
        var start = structure.generate(nether.registryAccess(), generator, generator.getBiomeSource(), nether.getChunkSource().randomState(), nether.getStructureManager(), nether.getSeed(), chunk, 0, nether, b -> true);
        helper.assertTrue(start.isValid() && start.getPieces().size() == 1, "It is laid out");
        // (it goes through a save and back)
        var context = net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(nether);
        FrozenBastionPiece piece = new FrozenBastionPiece(context, start.getPieces().getFirst().createTag(context));
        BoundingBox box = piece.getBoundingBox();
        helper.assertTrue(box.equals(start.getPieces().getFirst().getBoundingBox()), "The same after a save");
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                nether.getChunk(cx, cz);
                ChunkPos at = new ChunkPos(cx, cz);
                piece.postProcess(nether, nether.structureManager(), generator, nether.getRandom(),
                        new BoundingBox(at.getMinBlockX(), nether.getMinBuildHeight(), at.getMinBlockZ(), at.getMaxBlockX(), nether.getMaxBuildHeight() - 1, at.getMaxBlockZ()), at, piece.world(BlockPos.ZERO));
            }
        }
        // on foot from before the gate
        BlockPos gate = piece.world(new BlockPos(0, 1, 28));
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(gate);
        seen.add(gate);
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos q = p.relative(d).above(dy);
                    if (dy > 0 && !open(nether, p.above(2)) || dy < 0 && !open(nether, p.relative(d).above(1))) {
                        continue;
                    }
                    if (box.isInside(q) && !seen.contains(q) && open(nether, q) && open(nether, q.above()) && (!open(nether, q.below()) || nether.getBlockState(q.below()).getBlock() instanceof LadderBlock)) {
                        seen.add(q);
                        next.add(q);
                    }
                }
            }
            for (BlockPos q : List.of(p.above(), p.below())) {
                if (nether.getBlockState(q).getBlock() instanceof LadderBlock && !seen.contains(q) || nether.getBlockState(p).getBlock() instanceof LadderBlock && open(nether, q) && !seen.contains(q)) {
                    seen.add(q);
                    next.add(q);
                }
            }
        }
        int chests = 0;
        int hearts = 0;
        StringBuilder wrong = new StringBuilder();
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (nether.getBlockEntity(p) instanceof ChestBlockEntity chest) {
                chests++;
                boolean near = false;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    near |= seen.contains(p.relative(d)) || seen.contains(p.relative(d).below());
                }
                if (!near) {
                    wrong.append("chest out of reach at ").append(p.subtract(piece.world(BlockPos.ZERO))).append("; ");
                }
                if (chest.getLootTable() == null) {
                    wrong.append("empty chest; ");
                } else if (chest.getLootTable() == FrozenBastionPiece.TREASURE) {
                    chest.unpackLootTable(null);
                    hearts += chest.countItem(OtherSide.COLOSSAL_HEART.get());
                } else {
                    chest.unpackLootTable(null);
                }
                if (chest.isEmpty()) {
                    wrong.append("nothing in the chest; ");
                }
            }
        }
        // up to the walks and the tops of the whole towers
        for (BlockPos local : List.of(new BlockPos(0, 11, 20), new BlockPos(0, 11, -21), new BlockPos(21, 11, 4), new BlockPos(-21, 11, 4), new BlockPos(18, 20, 17), new BlockPos(-18, 28, -18))) {
            BlockPos at = piece.world(local);
            boolean near = false;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 1, 2))) {
                near |= seen.contains(p);
            }
            if (!near) {
                wrong.append("cannot get to ").append(local).append("; ");
            }
        }
        var monsters = nether.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, net.minecraft.world.phys.AABB.of(box), m -> m.isPersistenceRequired());
        OtherSide.LOGGER.info("[frozen bastion] at {}, box {}, {} cells to walk, {} chests, {} guards; {}", piece.world(BlockPos.ZERO), box, seen.size(), chests, monsters.size(), wrong);
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.assertTrue(chests == 8 && hearts == 1, "Chests " + chests + ", hearts " + hearts);
        helper.assertTrue(monsters.size() >= 12 && monsters.stream().anyMatch(m -> m instanceof NetherDragonEntity), "Its guards: " + monsters.size());
        monsters.forEach(m -> m.discard());
        helper.succeed();
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        var shape = s.getCollisionShape(level, p);
        return s.getFluidState().isEmpty() && (shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.51D || s.getBlock() instanceof LadderBlock);
    }

    /** What the structure's set says: seldom enough, never by a fortress, and only in the ice. */
    @GameTest(template = "empty3x3", timeoutTicks = 600, batch = "frozenBastion")
    public static void testFrozenBastionIsFound(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        var holder = nether.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "frozen_bastion")));
        var state = nether.getChunkSource().getGeneratorState();
        var placements = state.getPlacementsForStructure(holder);
        helper.assertTrue(placements.size() == 1, "It has a place in the Nether: " + placements.size());
        var spread = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) placements.getFirst();
        var generator = nether.getChunkSource().getGenerator();
        int asked = 0;
        int found = 0;
        for (int i = -7; i <= 7 && found < 3; i++) {
            for (int k = -7; k <= 7 && found < 3; k++) {
                ChunkPos at = spread.getPotentialStructureChunk(state.getLevelSeed(), i * spread.spacing(), k * spread.spacing());
                if (!spread.isStructureChunk(state, at.x, at.z)) {
                    continue;
                }
                asked++;
                var start = holder.value().generate(nether.registryAccess(), generator, generator.getBiomeSource(), nether.getChunkSource().randomState(), nether.getStructureManager(), state.getLevelSeed(), at, 0, nether, holder.value().biomes()::contains);
                if (start.isValid()) {
                    found++;
                }
            }
        }
        OtherSide.LOGGER.info("[frozen bastion] {} found among {} places", found, asked);
        helper.assertTrue(found >= 1, "Somewhere within " + 7 * spread.spacing() + " chunks: " + found + " of " + asked);
        helper.succeed();
    }
}
