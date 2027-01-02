package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.bench.SoulBenchRecipe;
import com.marco.otherside.flesh.BloodClotEntity;
import com.marco.otherside.flesh.Bunker;
import com.marco.otherside.flesh.FleshAmalgamEntity;
import com.marco.otherside.flora.VioletCaves;
import com.marco.otherside.item.Curios;
import com.marco.otherside.worldgen.bunker.BunkerPiece;
import com.marco.otherside.worldgen.bunker.BunkerPlan;
import com.marco.otherside.worldgen.bunker.Reports;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.106.0: the flesh bunker and what waits in it, and what the Soul Bench makes of other things. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class BunkerGameTests {

    private BunkerGameTests() {
    }

    /** Down all three floors on foot, to every chest and every desk with a report on it; everyone in their cell, and the boss in its tank. Then it comes out. */
    @GameTest(template = "empty3x3", timeoutTicks = 1200, batch = "fleshBunker")
    public static void testFleshBunker(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        var random = new java.util.Random();
        Rotation turn = Rotation.values()[random.nextInt(4)];
        BlockPos at = new BlockPos((17000 + random.nextInt(4000)) * 16, 76, (7000 + random.nextInt(4000)) * 16);
        var context = StructurePieceSerializationContext.fromLevel(nether);
        BunkerPiece piece = new BunkerPiece(context, new BunkerPiece(at, turn, random.nextLong()).createTag(context));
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
        BlockPos door = piece.world(BunkerPlan.ENTRY);
        helper.assertTrue(PyramidGameTests.open(nether, door) && !PyramidGameTests.open(nether, door.below()), "Room behind the door");
        Set<BlockPos> seen = PyramidGameTests.walk(nether, box, door);
        for (BlockPos local : new BlockPos[]{new BlockPos(0, 1, 42), new BlockPos(0, -12, 0), new BlockPos(0, -20, 0), new BlockPos(0, -36, 7), new BlockPos(0, -29, -28), new BlockPos(16, -29, 5)}) {
            if (!seen.contains(piece.world(local))) {
                wrong.append("cannot walk to ").append(local).append("; ");
            }
        }
        int chests = 0;
        int mobs = 0;
        FleshAmalgamEntity boss = null;
        for (BunkerPlan.Mark mark : piece.marks()) {
            BlockPos p = piece.world(mark.at());
            boolean near = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                near |= seen.contains(p.relative(d));
            }
            switch (mark.what()) {
                case OFFICE, CHEST, LIBRARY, ARMOURY -> {
                    chests++;
                    if (!(nether.getBlockEntity(p) instanceof ChestBlockEntity chest) || ChestBlock.isChestBlockedAt(nether, p) || !near) {
                        wrong.append("the chest at ").append(mark.at()).append(near ? " does not open; " : " cannot be walked to; ");
                    } else {
                        chest.unpackLootTable(null);
                        if (chest.isEmpty()) {
                            wrong.append("nothing in the chest at ").append(mark.at()).append("; ");
                        }
                    }
                }
                case LECTERN -> {
                    if (!(nether.getBlockEntity(p) instanceof LecternBlockEntity lectern) || !lectern.hasBook() || !near) {
                        wrong.append("no report to read at ").append(mark.at()).append("; ");
                    }
                }
                default -> {
                    mobs++;
                    boolean caged = mark.what().name().startsWith("CAGED");
                    if (caged == seen.contains(p) && mark.what() != BunkerPlan.What.BOSS) {
                        wrong.append(mark.what()).append(caged ? " is not shut in at " : " is shut in at ").append(mark.at()).append("; ");
                    }
                    List<Mob> there = nether.getEntitiesOfClass(Mob.class, new AABB(p).inflate(0.4D), m -> m.blockPosition().equals(p)); // (its neighbour in the cage reaches over)
                    if (there.size() != 1 || !there.getFirst().isPersistenceRequired() || !nether.noBlockCollision(there.getFirst(), there.getFirst().getBoundingBox())) {
                        wrong.append("who should be at ").append(mark.at()).append(" ").append(mark.what()).append(": ").append(there).append("; ");
                    } else if (there.getFirst() instanceof FleshAmalgamEntity flesh) {
                        boss = flesh;
                    }
                }
            }
        }
        OtherSide.LOGGER.info("[flesh bunker] at {} turned {}, {} cells to walk, {} chests, {} creatures; {}", at, turn, seen.size(), chests, mobs, wrong);
        if (boss == null || boss.phase() != FleshAmalgamEntity.TANK) {
            wrong.append("no rat in the tank; ");
        } else {
            // it has eaten: out of the tank, and on the hall's floor
            boss.burstOut(nether);
            if (boss.phase() != FleshAmalgamEntity.RISING || !boss.blockPosition().equals(piece.world(BunkerPlan.BOSS.below(2)))) {
                wrong.append("it does not stand on the floor: ").append(boss.blockPosition()).append("; ");
            }
            if (!nether.noBlockCollision(boss, boss.getBoundingBox()) || nether.noBlockCollision(boss, boss.getBoundingBox().move(0.0D, -0.5D, 0.0D))) {
                wrong.append("no room or no floor for it; ");
            }
            for (BlockPos p : BlockPos.betweenClosed(boss.blockPosition().offset(-9, 0, -9), boss.blockPosition().offset(9, 14, 9))) {
                if (nether.getBlockState(p).is(Bunker.TANK_GLASS.get()) || !nether.getFluidState(p).isEmpty()) {
                    wrong.append("left of the tank: ").append(p).append("; ");
                    break;
                }
            }
        }
        nether.getEntitiesOfClass(Entity.class, AABB.of(box)).forEach(Entity::discard);
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.assertTrue(chests >= 12 && mobs >= 15, "Chests " + chests + ", creatures " + mobs);
        for (int i = 0; i < Reports.count(); i++) {
            ItemStack book = Reports.book(i);
            var text = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
            helper.assertTrue(text != null && text.title().raw().length() <= 32 && text.pages().size() >= 2, "A report");
        }
        helper.succeed();
    }

    /** It feeds, bursts, stands up and fights; its clot bleeds someone; dead, it leaves its tentacle. */
    @GameTest(template = "flat17", timeoutTicks = 420, batch = "fleshAmalgam")
    public static void testFleshAmalgam(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FleshAmalgamEntity flesh = helper.spawn(OtherSide.FLESH_AMALGAM.get(), new BlockPos(8, 2, 8));
        flesh.phase(FleshAmalgamEntity.TANK);
        helper.assertTrue(flesh.getBbWidth() < 2.0F, "A rat in its tank");
        float whole = flesh.getHealth();
        flesh.hurt(level.damageSources().magic(), 50.0F);
        helper.assertTrue(flesh.getHealth() == whole, "Nothing touches it there");
        flesh.feed();
        Cow cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(8, 2, 15));
        int[] clots = {0};
        helper.onEachTick(() -> clots[0] += level.getEntitiesOfClass(BloodClotEntity.class, helper.getBounds().inflate(4.0D)).size());
        helper.runAfterDelay(FleshAmalgamEntity.BURST + 6, () -> {
            helper.assertTrue(flesh.phase() == FleshAmalgamEntity.RISING && flesh.getBbWidth() > 5.0F, "Out, and as large as it is: " + flesh.phase() + " " + flesh.getBbWidth());
        });
        helper.runAfterDelay(FleshAmalgamEntity.BURST + FleshAmalgamEntity.RISE + 130, () -> {
            helper.assertTrue(flesh.phase() == FleshAmalgamEntity.FIGHT, "It fights: " + flesh.phase());
            flesh.moveTo(helper.absoluteVec(new Vec3(8.5D, 2.0D, 6.0D)));
            flesh.setTarget(cow);
            flesh.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.FEET, cow.position());
            flesh.yBodyRot = flesh.getYRot();
            flesh.begin(FleshAmalgamEntity.SPIT);
        });
        helper.runAfterDelay(FleshAmalgamEntity.BURST + FleshAmalgamEntity.RISE + 190, () -> {
            helper.assertTrue(clots[0] > 0, "It spat");
            flesh.hurt(level.damageSources().genericKill(), 100000.0F);
            helper.assertTrue(flesh.isDeadOrDying(), "Dying");
        });
        helper.runAfterDelay(FleshAmalgamEntity.BURST + FleshAmalgamEntity.RISE + 190 + FleshAmalgamEntity.DYING + 10, () -> {
            helper.assertTrue(flesh.isRemoved(), "Burst");
            var left = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(8.0D), e -> e.getItem().is(Bunker.FLESH_TENTACLE.get()));
            helper.assertTrue(!left.isEmpty(), "Its tentacle is left");
            level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(8.0D)).forEach(Entity::discard);
            cow.discard();
            helper.succeed();
        });
    }

    /** Twelve Vesperite rouse the Bat Wings, which keep their name; roused, there is nothing more to do to them. A compass, a Vesperite and two Souls are the one that finds the rifts. */
    @GameTest(template = "empty3x3")
    public static void testBenchWakesWings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack wings = new ItemStack(OtherSide.BAT_WINGS.get());
        wings.set(DataComponents.CUSTOM_NAME, Component.literal("Noite"));
        var few = new SoulBenchRecipe.Slots(List.of(wings, new ItemStack(VioletCaves.VESPERITE.get(), 11), ItemStack.EMPTY, ItemStack.EMPTY));
        helper.assertTrue(level.getRecipeManager().getRecipeFor(SoulBench.RECIPE.get(), few, level).isEmpty(), "Eleven are too few");
        var enough = new SoulBenchRecipe.Slots(List.of(ItemStack.EMPTY, new ItemStack(VioletCaves.VESPERITE.get(), 12), wings, ItemStack.EMPTY));
        var recipe = level.getRecipeManager().getRecipeFor(SoulBench.RECIPE.get(), enough, level);
        helper.assertTrue(recipe.isPresent(), "Twelve are enough");
        ItemStack made = recipe.get().value().assemble(enough, level.registryAccess());
        helper.assertTrue(made.is(OtherSide.BAT_WINGS.get()) && Boolean.TRUE.equals(made.get(Curios.ROUSED.get())) && made.getHoverName().getString().equals("Noite"), "Roused, and theirs still: " + made);
        var again = new SoulBenchRecipe.Slots(List.of(made, new ItemStack(VioletCaves.VESPERITE.get(), 12), ItemStack.EMPTY, ItemStack.EMPTY));
        helper.assertTrue(level.getRecipeManager().getRecipeFor(SoulBench.RECIPE.get(), again, level).isEmpty(), "Once is enough");
        var compass = new SoulBenchRecipe.Slots(List.of(new ItemStack(Items.COMPASS), new ItemStack(VioletCaves.VESPERITE.get()), new ItemStack(OtherSide.SOUL.get(), 2), ItemStack.EMPTY));
        var found = level.getRecipeManager().getRecipeFor(SoulBench.RECIPE.get(), compass, level);
        helper.assertTrue(found.isPresent() && found.get().value().assemble(compass, level.registryAccess()).is(Curios.RIFT_COMPASS.get()), "The Rift Compass");
        helper.succeed();
    }
}
