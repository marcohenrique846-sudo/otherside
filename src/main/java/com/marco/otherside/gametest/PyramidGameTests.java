package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SandSealBlock;
import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.marco.otherside.entity.SandworkEntity;
import com.marco.otherside.nether.NetherDragonEntity;
import com.marco.otherside.worldgen.base.AgentBasePiece;
import com.marco.otherside.worldgen.base.AgentBasePlan;
import com.marco.otherside.worldgen.pyramid.PyramidWard;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import com.marco.otherside.worldgen.pyramid.SunPyramidPiece;
import com.marco.otherside.worldgen.pyramid.SunPyramidPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 1.98.0: the great pyramid, the fight of the Dune Guardian in it, and the young dragons that dance. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class PyramidGameTests {

    // --- The pyramid

    private static boolean open(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        var shape = s.getCollisionShape(level, p);
        return s.getFluidState().isEmpty() && (shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.51D || s.getBlock() instanceof LadderBlock);
    }

    /** Every place one can get to on foot from there, with no more than a jump up and a drop of two. */
    private static Set<BlockPos> walk(ServerLevel level, BoundingBox box, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(from);
        seen.add(from);
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos q = p.relative(d).above(dy);
                    if (dy > 0 && !open(level, p.above(2)) || dy < 0 && !open(level, p.relative(d).above(1))) {
                        continue;
                    }
                    if (box.isInside(q) && !seen.contains(q) && open(level, q) && open(level, q.above()) && !open(level, q.below())) {
                        seen.add(q);
                        next.add(q);
                    }
                }
            }
        }
        return seen;
    }

    /** Built turned each way: one can walk from the gate to the hall and to every chest but the vault's; hers opens that. */
    @GameTest(template = "empty3x3", timeoutTicks = 1200, batch = "sunPyramid")
    public static void testSunPyramid(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        var random = new java.util.Random();
        var generator = nether.getChunkSource().getGenerator();
        Rotation turn = Rotation.values()[random.nextInt(4)];
        BlockPos at = new BlockPos((7000 + random.nextInt(4000)) * 16, 72, (7000 + random.nextInt(4000)) * 16);
        // (it goes through a save and back)
        var context = StructurePieceSerializationContext.fromLevel(nether);
        SunPyramidPiece laid = new SunPyramidPiece(at, turn, random.nextLong());
        SunPyramidPiece piece = new SunPyramidPiece(context, laid.createTag(context));
        BoundingBox box = piece.getBoundingBox();
        helper.assertTrue(box.equals(laid.getBoundingBox()), "The same after a save");
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                nether.getChunk(cx, cz);
                ChunkPos chunk = new ChunkPos(cx, cz);
                piece.postProcess(nether, nether.structureManager(), generator, nether.getRandom(),
                        new BoundingBox(chunk.getMinBlockX(), nether.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), nether.getMaxBuildHeight() - 1, chunk.getMaxBlockZ()), chunk, at);
            }
        }
        StringBuilder wrong = new StringBuilder();
        BlockPos altar = piece.world(new BlockPos(0, 0, 0));
        BlockPos throne = piece.world(piece.marks(SunPyramidPlan.What.THRONE).getFirst());
        BlockState stone = nether.getBlockState(throne);
        Direction ahead = turn.rotate(Direction.SOUTH);
        if (!stone.is(OtherSide.SUN_THRONE.get()) || stone.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) != ahead) {
            wrong.append("no throne in the hall: ").append(stone).append("; ");
        }
        var asleep = nether.getEntitiesOfClass(DuneGuardianEntity.class, AABB.of(box));
        if (asleep.size() != 1 || !asleep.getFirst().isSeated() || !throne.equals(asleep.getFirst().getThrone()) || !altar.equals(asleep.getFirst().getHomePos())) {
            wrong.append("she is not on it: ").append(asleep).append("; ");
        }
        // nothing in the way of her leap
        for (int far = 1; far <= SunPyramidPlan.THRONE_WAY; far++) {
            for (int y = far < 5 ? 0 : 2; y <= 8; y++) {
                BlockPos way = throne.relative(ahead, far).above(y);
                if (!nether.getBlockState(way).getCollisionShape(nether, way).isEmpty()) {
                    wrong.append("in the way of her leap, ").append(far).append(" ahead and ").append(y).append(" up; ");
                }
            }
        }
        for (int y = 1; y <= 4; y++) {
            BlockState seal = nether.getBlockState(piece.world(new BlockPos(0, y, -27)));
            if (!seal.is(OtherSide.SAND_SEAL.get()) || !seal.getValue(SandSealBlock.DOOR)) {
                wrong.append("no seal on the vault: ").append(seal).append("; ");
            }
        }
        // room for her over the middle of the hall
        for (int y = 1; y <= 26; y++) {
            if (!nether.getBlockState(altar.above(y)).getCollisionShape(nether, altar.above(y)).isEmpty()) {
                wrong.append("something hangs low over the hall at ").append(y).append("; ");
            }
        }
        BlockPos gate = null;
        for (int z = 76; z > 56 && gate == null; z--) {
            BlockPos p = piece.world(new BlockPos(0, 1, z));
            if (open(nether, p) && open(nether, p.above()) && !open(nether, p.below())) {
                gate = p;
            }
        }
        helper.assertTrue(gate != null, "A way in from the causeway");
        Set<BlockPos> seen = walk(nether, box, gate);
        boolean hall = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            hall |= seen.contains(throne.relative(d)) || seen.contains(throne.relative(d).below());
        }
        if (!hall || !seen.contains(altar.above())) {
            wrong.append("cannot walk to the throne; ");
        }
        int chests = chests(nether, piece, seen, SunPyramidPlan.What.CHEST, true, wrong);
        int vault = chests(nether, piece, seen, SunPyramidPlan.What.VAULT, false, wrong);
        var husks = nether.getEntitiesOfClass(Mob.class, AABB.of(box), Mob::isPersistenceRequired);

        // while she lives nothing takes it apart: neither one's hands, nor powder
        var structure = nether.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "desert_sanctuary"));
        ChunkPos home = new ChunkPos(at);
        nether.getChunk(home.x, home.z).setStartForStructure(structure, new net.minecraft.world.level.levelgen.structure.StructureStart(structure, home, 0,
                new net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer(List.of(piece))));
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                nether.getChunk(cx, cz).addReferenceForStructure(structure, home.toLong());
            }
        }
        BlockPos wall = piece.world(new BlockPos(20, 0, 20));
        BlockPos own = altar.above();
        ServerPlayer digger = helper.makeMockServerPlayerInLevel();
        digger.setGameMode(GameType.SURVIVAL);
        digger.getInventory().clearContent();
        digger.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
        digger.teleportTo(nether, wall.getX() + 0.5D, wall.getY() + 1.0D, wall.getZ() + 0.5D, 0.0F, 0.0F);
        BlockState before = nether.getBlockState(wall);
        nether.setBlockAndUpdate(own, Blocks.OAK_PLANKS.defaultBlockState());
        if (!PyramidWard.guards(nether, wall, before) || digger.gameMode.destroyBlock(wall) || !nether.getBlockState(wall).equals(before) || before.getDestroyProgress(digger, nether, wall) > 0.0F) {
            wrong.append("it is taken apart while she lives: ").append(before).append(", found ").append(PyramidWard.find(nether, wall)).append(", guarded ").append(PyramidWard.guards(nether, wall, before)).append(", speed ").append(before.getDestroyProgress(digger, nether, wall)).append("; ");
        }
        nether.explode(null, wall.getX() + 0.5D, wall.getY() + 1.5D, wall.getZ() + 0.5D, 4.0F, Level.ExplosionInteraction.TNT);
        if (!nether.getBlockState(wall).equals(before)) {
            wrong.append("powder breaks it; ");
        }
        if (PyramidWard.guards(nether, own, nether.getBlockState(own)) || !digger.gameMode.destroyBlock(own)) {
            wrong.append("what one put in it is held too; ");
        }
        // a chest with a pillar over its lid, as they were laid before
        BlockPos shut = piece.world(piece.marks(SunPyramidPlan.What.CHEST).getFirst());
        nether.setBlockAndUpdate(shut.above(), Blocks.SANDSTONE.defaultBlockState());
        PyramidWard.clear(nether, shut);
        if (net.minecraft.world.level.block.ChestBlock.isChestBlockedAt(nether, shut)) {
            wrong.append("a shut chest stays shut; ");
        }

        // she falls: the seals with her
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        DuneGuardianEntity boss = asleep.getFirst();
        boss.kill();
        helper.runAfterDelay(1, () -> {
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), at.getY(), box.minZ(), box.maxX(), at.getY() + 20, box.maxZ())) {
                if (nether.getBlockState(p).is(OtherSide.SAND_SEAL.get())) {
                    wrong.append("a seal left at ").append(p.subtract(at)).append("; ");
                    break;
                }
            }
            if (PyramidWard.guards(nether, wall, before) || !digger.gameMode.destroyBlock(wall)) {
                wrong.append("it is still held when she has fallen; ");
            }
            digger.discard();
            chests(nether, piece, walk(nether, box, altar.above()), SunPyramidPlan.What.VAULT, true, wrong);
            OtherSide.LOGGER.info("[sun pyramid] at {} turned {}, {} cells to walk, {} chests and {} in the vault, {} guards; {}", at, turn, seen.size(), chests, vault, husks.size(), wrong);
            husks.forEach(Entity::discard);
            boss.discard();
            helper.assertTrue(wrong.isEmpty(), wrong.toString());
            helper.assertTrue(chests == 9 && vault == 4, "Chests " + chests + ", in the vault " + vault);
            helper.assertTrue(husks.size() >= 3, "Its guards: " + husks.size());
            helper.succeed();
        });
    }

    /**
     * 1.100.0: a chunk still being made whose unloading waits in the queue does not keep the server going round it for ever
     * (the world that never ended saving: see {@code ChunkMapMixin}).
     */
    @GameTest(template = "empty3x3", timeoutTicks = 100)
    public static void testWorldClosesWithLandInTheMaking(GameTestHelper helper) throws ReflectiveOperationException {
        ServerLevel level = helper.getLevel();
        var map = level.getChunkSource().chunkMap;
        long pos = new ChunkPos(helper.absolutePos(BlockPos.ZERO)).toLong();
        var schedule = net.minecraft.server.level.ChunkMap.class.getDeclaredMethod("scheduleUnload", long.class, net.minecraft.server.level.ChunkHolder.class);
        var process = net.minecraft.server.level.ChunkMap.class.getDeclaredMethod("processUnloads", java.util.function.BooleanSupplier.class);
        schedule.setAccessible(true);
        process.setAccessible(true);
        // (it is asked for time before each try: one that never ends would ask for ever)
        int[] asked = {0};
        java.util.function.BooleanSupplier plenty = () -> ++asked[0] < 200_000;
        var holder = map.acquireGeneration(pos);
        try {
            schedule.invoke(map, pos, holder);
            process.invoke(map, plenty);
        } finally {
            map.releaseGeneration(holder);
        }
        helper.assertTrue(asked[0] < 200_000, "One round of unloading ends though a chunk is still being made");
        process.invoke(map, plenty);
        helper.assertTrue(level.hasChunk(ChunkPos.getX(pos), ChunkPos.getZ(pos)), "The chunk is still there");
        helper.succeed();
    }

    /** 1.100.0: the Agent B-75's base: he kneels in his hangar with room to stand, and one walks from the road to every chest. */
    @GameTest(template = "empty3x3", timeoutTicks = 100)
    public static void testAgentBase(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        // the bases keep off the places of the pyramids: these are told twice, in the data and in the code
        var set = nether.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("otherside", "desert_sanctuary"));
        var told = com.marco.otherside.worldgen.pyramid.SunPyramidStructure.SPREAD;
        helper.assertTrue(set != null && set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread
                && spread.spacing() == told.spacing() && spread.separation() == told.separation()
                && spread.getPotentialStructureChunk(77L, 500, -900).equals(told.getPotentialStructureChunk(77L, 500, -900)), "The pyramids are where the bases think they are");
        var random = new java.util.Random();
        Rotation turn = Rotation.values()[random.nextInt(4)];
        BlockPos at = new BlockPos((12000 + random.nextInt(4000)) * 16, 72, (7000 + random.nextInt(4000)) * 16);
        var context = StructurePieceSerializationContext.fromLevel(nether);
        AgentBasePiece piece = new AgentBasePiece(context, new AgentBasePiece(at, turn, random.nextLong()).createTag(context));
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
        BlockPos seat = piece.world(AgentBasePlan.AGENT);
        var agents = nether.getEntitiesOfClass(AgentB75Entity.class, AABB.of(box));
        if (agents.size() != 1 || !agents.getFirst().isDormant() || !agents.getFirst().blockPosition().equals(seat)) {
            wrong.append("he does not kneel in his place: ").append(agents).append("; ");
        } else {
            AgentB75Entity agent = agents.getFirst();
            if (!nether.noCollision(agent, agent.getBoundingBox().inflate(0.4D, 0.0D, 0.4D))) {
                wrong.append("no room for him to stand; ");
            }
            // and out of the hangar, onto the pad
            Vec3 out = Vec3.atLowerCornerOf(turn.rotate(Direction.SOUTH).getNormal());
            for (int far = 0; far <= 20; far++) {
                if (!nether.noCollision(agent, agent.getBoundingBox().move(out.scale(far)))) {
                    wrong.append("the way out is shut ").append(far).append(" ahead; ");
                }
            }
        }
        BlockPos gate = piece.world(new BlockPos(0, 1, 25));
        helper.assertTrue(open(nether, gate) && open(nether, gate.above()) && !open(nether, gate.below()), "A way in by the gate");
        Set<BlockPos> seen = walk(nether, box, gate);
        if (!seen.contains(piece.world(new BlockPos(0, 1, 0)))) {
            wrong.append("cannot walk to the pad; ");
        }
        int chests = 0;
        for (AgentBasePlan.What what : new AgentBasePlan.What[]{AgentBasePlan.What.CHEST, AgentBasePlan.What.VAULT}) {
            for (BlockPos local : piece.marks(what)) {
                BlockPos p = piece.world(local);
                chests++;
                boolean near = false;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    near |= seen.contains(p.relative(d));
                }
                if (!(nether.getBlockEntity(p) instanceof ChestBlockEntity) || net.minecraft.world.level.block.ChestBlock.isChestBlockedAt(nether, p) || !near) {
                    wrong.append("the chest at ").append(local).append(near ? " does not open; " : " cannot be walked to; ");
                }
            }
        }
        OtherSide.LOGGER.info("[agent base] at {} turned {}, {} cells to walk, {} chests; {}", at, turn, seen.size(), chests, wrong);
        agents.forEach(Entity::discard);
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.assertTrue(chests == 5, "Chests: " + chests);
        helper.succeed();
    }

    private static int chests(ServerLevel level, SunPyramidPiece piece, Set<BlockPos> seen, SunPyramidPlan.What what, boolean within, StringBuilder wrong) {
        int count = 0;
        for (BlockPos local : piece.marks(what)) {
            BlockPos p = piece.world(local);
            if (!(level.getBlockEntity(p) instanceof ChestBlockEntity chest)) {
                wrong.append("no chest at ").append(local).append("; ");
                continue;
            }
            count++;
            boolean near = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                near |= seen.contains(p.relative(d)) || seen.contains(p.relative(d).below());
            }
            if (net.minecraft.world.level.block.ChestBlock.isChestBlockedAt(level, p)) {
                wrong.append("a lid that does not open, under ").append(level.getBlockState(p.above()).getBlock()).append(", at ").append(local).append("; ");
            }
            if (near != within) {
                wrong.append(within ? "chest out of reach at " : "the vault is open at ").append(local).append("; ");
            }
            chest.unpackLootTable(null);
            if (chest.isEmpty()) {
                wrong.append("nothing in the chest at ").append(local).append("; ");
            }
        }
        return count;
    }

    // --- Her fight

    private static DuneGuardianEntity guardian(GameTestHelper helper, BlockPos at) {
        DuneGuardianEntity guardian = helper.spawn(OtherSide.DUNE_GUARDIAN.get(), at);
        guardian.setHomePos(helper.absolutePos(at).below());
        return guardian;
    }

    /** Something to strike that does not strike back, nor walks off. */
    private static IronGolem prey(GameTestHelper helper, BlockPos at) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, at);
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        golem.setHealth(1000.0F);
        return golem;
    }

    /** On her throne she sleeps, through a save too; a blow wakes her, she comes down into the hall, and only then fights. */
    @GameTest(template = "flat17", timeoutTicks = 300, batch = "duneGuardian0", skyAccess = true)
    public static void testGuardianOnHerThrone(GameTestHelper helper) {
        BlockPos seat = new BlockPos(8, 3, 2);
        helper.setBlock(seat.below(), Blocks.SANDSTONE);
        helper.setBlock(seat, OtherSide.SUN_THRONE.get().defaultBlockState());
        BlockPos throne = helper.absolutePos(seat);
        Direction ahead = helper.getTestRotation().rotate(Direction.SOUTH);
        BlockPos home = helper.absolutePos(new BlockPos(8, 1, 11));
        DuneGuardianEntity guardian = com.marco.otherside.block.SunThroneBlock.seat(helper.getLevel(), throne, ahead, home);
        IronGolem golem = prey(helper, new BlockPos(13, 2, 14));
        helper.assertTrue(guardian.getBbHeight() < 2.0F && guardian.getBbWidth() < 0.8F, "As big as a player: " + guardian.getBbHeight());
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(guardian.isSeated() && guardian.position().distanceTo(Vec3.atBottomCenterOf(throne)) < 0.01D, "She stays on it: " + guardian.position());
            var tag = guardian.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            DuneGuardianEntity back = OtherSide.DUNE_GUARDIAN.get().create(helper.getLevel());
            back.load(tag);
            helper.assertTrue(back.isSeated() && throne.equals(back.getThrone()) && home.equals(back.getHomePos()), "And after a save");
            var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            helper.assertTrue(!guardian.hurt(guardian.damageSources().playerAttack(player), 50.0F) && guardian.getHealth() == guardian.getMaxHealth(), "Not to be hurt in her sleep");
            helper.assertTrue(guardian.getAttackState() == DuneGuardianEntity.STATE_DESCEND, "But that wakes her: " + guardian.getAttackState());
        });
        double[] top = {0.0D};
        helper.onEachTick(() -> top[0] = Math.max(top[0], guardian.getY() - throne.getY()));
        helper.runAfterDelay(40 + DuneGuardianEntity.DESCEND_FALL + 6, () -> helper.assertTrue(
                guardian.position().distanceTo(Vec3.atBottomCenterOf(home.above())) < 0.8D && top[0] > 3.0D, "She lands in the middle: " + guardian.position() + ", from " + top[0]));
        helper.runAfterDelay(40 + DuneGuardianEntity.DESCEND_LENGTH + 6, () -> {
            helper.assertTrue(guardian.getAttackState() != DuneGuardianEntity.STATE_DESCEND && !guardian.isNoGravity(), "And fights: " + guardian.getAttackState());
            guardian.invulnerableTime = 0;
            helper.assertTrue(guardian.hurt(guardian.damageSources().mobAttack(golem), 20.0F), "She can be hurt now");
            guardian.discard();
            helper.succeed();
        });
    }

    /** Once she has fallen a Dune Core on her throne does not bring her back. */
    @GameTest(template = "flat17", batch = "duneGuardian0b")
    public static void testNoRevivalOnTheThrone(GameTestHelper helper) {
        BlockPos seat = new BlockPos(8, 2, 8);
        helper.setBlock(seat, OtherSide.SUN_THRONE.get().defaultBlockState());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        ItemStack core = new ItemStack(OtherSide.DUNE_CORE.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, core);
        BlockPos at = helper.absolutePos(seat);
        helper.getBlockState(seat).useItemOn(core, helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        helper.assertTrue(core.getCount() == 1, "The core is kept");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(DuneGuardianEntity.class, new AABB(at).inflate(12.0D)).isEmpty(), "Nobody comes");
        player.discard();
        helper.succeed();
    }

    /** Nothing hurts her while she wakes; then she fights. At half her life she burns. */
    @GameTest(template = "flat17", timeoutTicks = 300, batch = "duneGuardian1", skyAccess = true)
    public static void testGuardianWakesAndBurns(GameTestHelper helper) {
        DuneGuardianEntity guardian = guardian(helper, new BlockPos(8, 2, 8));
        IronGolem golem = prey(helper, new BlockPos(8, 2, 13));
        guardian.awaken();
        var source = guardian.damageSources().mobAttack(golem);
        helper.runAfterDelay(20, () -> helper.assertTrue(!guardian.hurt(source, 50.0F) && guardian.getHealth() == guardian.getMaxHealth(), "Not to be hurt as she wakes"));
        helper.runAfterDelay(DuneGuardianEntity.AWAKEN_LENGTH + 5, () -> {
            helper.assertTrue(guardian.getAttackState() != DuneGuardianEntity.STATE_AWAKEN && !guardian.isEnraged(), "Awake: " + guardian.getAttackState());
            guardian.forceState(DuneGuardianEntity.STATE_IDLE, golem);
            guardian.setHealth(guardian.getMaxHealth() * 0.49F);
        });
        helper.runAfterDelay(DuneGuardianEntity.AWAKEN_LENGTH + 8, () -> helper.assertTrue(guardian.getAttackState() == DuneGuardianEntity.STATE_ENRAGE && !guardian.hurt(source, 50.0F), "She rages: " + guardian.getAttackState()));
        helper.runAfterDelay(DuneGuardianEntity.AWAKEN_LENGTH + 90, () -> {
            helper.assertTrue(guardian.isEnraged() && guardian.getAttackState() != DuneGuardianEntity.STATE_ENRAGE, "She burns, and fights on");
            helper.succeed();
        });
    }

    /** The khopesh: one blow runs into the next, the third throws a crescent that reaches far. */
    @GameTest(template = "flat17", timeoutTicks = 120, batch = "duneGuardian2", skyAccess = true)
    public static void testGuardianKhopesh(GameTestHelper helper) {
        DuneGuardianEntity guardian = guardian(helper, new BlockPos(8, 2, 3));
        IronGolem golem = prey(helper, new BlockPos(8, 2, 6));
        guardian.setYRot(0.0F);
        guardian.forceState(DuneGuardianEntity.STATE_COMBO_1, golem);
        float[] after = new float[2];
        boolean[] crescent = {false};
        helper.onEachTick(() -> crescent[0] |= !works(helper, SandworkEntity.Kind.CRESCENT).isEmpty());
        helper.runAfterDelay(DuneGuardianEntity.COMBO_1_HIT + 2, () -> {
            after[0] = golem.getHealth();
            helper.assertTrue(after[0] < 1000.0F, "The first cuts");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(crescent[0], "The crescent");
            helper.assertTrue(golem.getHealth() < after[0], "The others too: " + golem.getHealth());
        });
    }

    private static List<SandworkEntity> works(GameTestHelper helper, SandworkEntity.Kind kind) {
        return helper.getLevel().getEntitiesOfClass(SandworkEntity.class, helper.getBounds().inflate(4.0D), s -> s.kind() == kind);
    }

    /** She rises and falls on the marked spot: whoever left it is not struck by her, and she stays open. */
    @GameTest(template = "flat17", timeoutTicks = 160, batch = "duneGuardian3", skyAccess = true)
    public static void testGuardianDives(GameTestHelper helper) {
        DuneGuardianEntity guardian = guardian(helper, new BlockPos(4, 2, 4));
        IronGolem golem = prey(helper, new BlockPos(11, 2, 11));
        guardian.forceState(DuneGuardianEntity.STATE_RISE, golem);
        boolean[] seen = new boolean[3];
        double floor = guardian.getY();
        helper.onEachTick(() -> {
            int state = guardian.getAttackState();
            seen[0] |= !works(helper, SandworkEntity.Kind.MARK).isEmpty();
            seen[1] |= guardian.getY() > floor + 4.0D;
            if (state == DuneGuardianEntity.STATE_LAND && !seen[2]) {
                seen[2] = true;
                double off = guardian.position().distanceTo(golem.position());
                helper.assertTrue(off < 5.0D && golem.getHealth() < 1000.0F, "On the mark: " + off + " blocks off, " + golem.getHealth());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(seen[0] && seen[1] && seen[2] && guardian.onGround(), "Marked " + seen[0] + ", up " + seen[1] + ", down " + seen[2]));
    }

    /** The feathers fly, the obelisks stand and are solid. */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "duneGuardian4", skyAccess = true)
    public static void testGuardianFeathersAndObelisks(GameTestHelper helper) {
        DuneGuardianEntity guardian = guardian(helper, new BlockPos(8, 2, 2));
        IronGolem golem = prey(helper, new BlockPos(8, 2, 12));
        guardian.forceState(DuneGuardianEntity.STATE_FEATHERS, golem);
        int[] most = new int[1];
        helper.onEachTick(() -> most[0] = Math.max(most[0], works(helper, SandworkEntity.Kind.FEATHER).size()));
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(most[0] >= 6 && golem.getHealth() < 1000.0F, "Feathers: " + most[0] + ", " + golem.getHealth());
            golem.setHealth(1000.0F);
            guardian.forceState(DuneGuardianEntity.STATE_OBELISKS, golem);
        });
        helper.succeedWhen(() -> {
            var standing = works(helper, SandworkEntity.Kind.OBELISK).stream().filter(SandworkEntity::standing).toList();
            helper.assertTrue(most[0] >= 6 && !standing.isEmpty() && standing.getFirst().canBeCollidedWith(), "They stand");
            helper.assertTrue(golem.getHealth() < 1000.0F, "One under it");
        });
    }

    /** The sun burns whoever is in its light, and nobody behind a wall; it leaves her spent, and open. */
    @GameTest(template = "flat17", timeoutTicks = 260, batch = "duneGuardian5", skyAccess = true)
    public static void testGuardianSun(GameTestHelper helper) {
        DuneGuardianEntity guardian = guardian(helper, new BlockPos(8, 2, 8));
        IronGolem bare = prey(helper, new BlockPos(8, 2, 14));
        IronGolem hidden = prey(helper, new BlockPos(14, 2, 8));
        bare.setNoAi(true);
        hidden.setNoAi(true);
        for (int z = 5; z <= 11; z++) {
            for (int y = 2; y <= 9; y++) {
                helper.setBlock(new BlockPos(12, y, z), Blocks.SANDSTONE);
            }
        }
        guardian.forceState(DuneGuardianEntity.STATE_SUN, bare);
        float[] before = {1000.0F, 1000.0F};
        helper.runAfterDelay(DuneGuardianEntity.SUN_JUDGEMENT - 4, () -> {
            before[0] = bare.getHealth();
            before[1] = hidden.getHealth();
            works(helper, SandworkEntity.Kind.OBELISK).forEach(Entity::discard); // (one may stand before the bare one)
        });
        helper.runAfterDelay(DuneGuardianEntity.SUN_LENGTH + 6, () -> {
            helper.assertTrue(guardian.getAttackState() == DuneGuardianEntity.STATE_STUNNED, "Spent: " + guardian.getAttackState());
            helper.assertTrue(bare.getHealth() < before[0] - 15.0F, "Burnt: " + before[0] + " to " + bare.getHealth());
            helper.assertTrue(hidden.getHealth() == before[1], "In the shade: " + before[1] + " to " + hidden.getHealth());
            guardian.invulnerableTime = 0;
            guardian.setHealth(300.0F);
            guardian.hurt(guardian.damageSources().mobAttack(bare), 40.0F);
            float open = 300.0F - guardian.getHealth();
            guardian.forceState(DuneGuardianEntity.STATE_IDLE, null);
            guardian.invulnerableTime = 0;
            guardian.setHealth(300.0F);
            guardian.hurt(guardian.damageSources().mobAttack(bare), 40.0F);
            float shut = 300.0F - guardian.getHealth();
            helper.assertTrue(open > shut * 1.4F, "Open while she is spent: " + open + " against " + shut);
            helper.succeed();
        });
    }

    /** Every other move of hers runs its course and comes back to rest. */
    @GameTest(template = "flat17", timeoutTicks = 420, batch = "duneGuardian6", skyAccess = true)
    public static void testGuardianOtherMoves(GameTestHelper helper) {
        DuneGuardianEntity guardian = guardian(helper, new BlockPos(8, 2, 8));
        IronGolem golem = prey(helper, new BlockPos(8, 2, 11));
        int[] moves = {DuneGuardianEntity.STATE_TAIL, DuneGuardianEntity.STATE_SUMMON, DuneGuardianEntity.STATE_VORTEX, DuneGuardianEntity.STATE_RAY};
        int[] now = {-1, 0};
        helper.onEachTick(() -> {
            if (now[0] >= moves.length) {
                return;
            }
            now[1]++;
            if (now[0] < 0 || guardian.getAttackState() != moves[now[0]] && now[1] > 5) {
                if (now[0] >= 0) {
                    helper.assertTrue(golem.getHealth() < 1000.0F || moves[now[0]] == DuneGuardianEntity.STATE_SUMMON, "Move " + moves[now[0]] + " struck nobody");
                }
                golem.setHealth(1000.0F);
                golem.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 11))));
                golem.setDeltaMovement(Vec3.ZERO);
                now[0]++;
                now[1] = 0;
                if (now[0] < moves.length) {
                    guardian.forceState(moves[now[0]], golem);
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(now[0] == moves.length, "Done " + now[0] + " of " + moves.length);
            guardian.kill();
        });
    }

    // --- The dance

    /** A note block or a jukebox near makes a young dragon dance, for a while; not one that is angry, nor the colossal one. */
    @GameTest(template = "flat17", timeoutTicks = 260, batch = "dragonDance", skyAccess = true)
    public static void testDragonsDance(GameTestHelper helper) {
        NetherDragonEntity red = helper.spawnWithNoFreeWill(OtherSide.RED_DRAGON.get(), new BlockPos(4, 2, 8));
        NetherDragonEntity snow = helper.spawnWithNoFreeWill(OtherSide.SNOW_DRAGON.get(), new BlockPos(12, 2, 8));
        LivingEntity colossal = helper.spawnWithNoFreeWill(OtherSide.COLOSSAL_ICE_DRAGON.get(), new BlockPos(8, 2, 13));
        BlockPos note = new BlockPos(8, 2, 6);
        helper.setBlock(note.below(), Blocks.HAY_BLOCK);
        helper.setBlock(note, Blocks.NOTE_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!red.isDancing() && !snow.isDancing(), "Not without music");
            helper.setBlock(note.north(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(red.isDancing() && snow.isDancing(), "They dance to the note: " + red.isDancing() + ", " + snow.isDancing());
            helper.assertTrue(!((NetherDragonEntity) colossal).isDancing(), "Not the colossal one");
        });
        helper.runAfterDelay(10 + NetherDragonEntity.DANCE_TICKS + 10, () -> {
            helper.assertTrue(!red.isDancing() && !snow.isDancing(), "The music is over");
            helper.setBlock(note, Blocks.JUKEBOX);
            var jukebox = (net.minecraft.world.level.block.entity.JukeboxBlockEntity) helper.getBlockEntity(note);
            jukebox.setTheItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MUSIC_DISC_CAT));
        });
        helper.runAfterDelay(180, () -> {
            helper.assertTrue(red.isDancing() && snow.isDancing(), "As long as the disc plays");
            helper.succeed();
        });
    }
}
