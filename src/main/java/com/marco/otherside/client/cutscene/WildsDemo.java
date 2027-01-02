package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.TigerEntity;
import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Development aid only (1.93.0). {@code ./gradlew runClient -PcutsceneDemo=tiger}: a clearing in a jungle of the
 * Hearthlands, and pictures there of the tiger from the sides of the reference sheet, in each posture, hunting a cow, and
 * warning and attacking the player. {@code trees}: pictures of the woods of that world, biome by biome. {@code clearing}: a village new made in the
 * woods, from above, to see that nothing of the trees felled for it is left in the air. {@code frozen} (1.95.0): the Frozen Spires
 * of the Nether, the ice monster and the dragons. {@code colossal}, {@code bastion}, {@code worlds} (1.96.0): the colossal dragons and
 * a flight on one; the Frozen Bastion; arriving, dying and lighting portals in the Hearthlands (what happens is logged). {@code fresh} (1.100.0): a world made anew. Then quits.
 */
public final class WildsDemo {

    private static int ticks;
    private static int step;
    private static int wait;
    private static int waited;
    /** A step is still being done by the server. */
    private static volatile boolean busy;
    static volatile BlockPos spot;
    private static volatile TigerEntity tiger;
    private static volatile LivingEntity prey;

    private WildsDemo() {
    }

    private static String demo() {
        return System.getProperty("otherside.cutsceneDemo", "");
    }

    public static boolean enabled() {
        return demo().equals("tiger") || demo().equals("trees") || demo().equals("clearing") || demo().equals("frozen") || demo().equals("colossal")
                || demo().equals("bastion") || demo().equals("worlds") || demo().equals("screens") || demo().equals("pyramid") || demo().equals("base") || demo().equals("duel") || demo().equals("dune") || demo().equals("dance") || demo().equals("throne")
                || demo().equals("breath") || demo().equals("vesper") || demo().equals("vesper2") || demo().equals("slash") || demo().equals("violet") || demo().equals("walls") || demo().equals("flora") || demo().equals("beasts") || demo().equals("night") || demo().equals("sketch") || demo().equals("book") || demo().equals("fresh")
                || PARTS.containsKey(demo());
    }

    /** 1.104.0: demos that live in classes of their own; each fills in the steps. */
    private static final java.util.Map<String, Runnable> PARTS = java.util.Map.ofEntries(java.util.Map.entry("settle", SettleDemo::plan), java.util.Map.entry("grove", GroveDemo::plan), java.util.Map.entry("ancient", AncientDemo::plan),
            java.util.Map.entry("clinic", ClinicDemo::plan), java.util.Map.entry("eden", EdenDemo::plan), java.util.Map.entry("rift", RiftDemo::plan),
            java.util.Map.entry("fen", FenDemo::plan), java.util.Map.entry("crocs", FenDemo::crocodiles), java.util.Map.entry("dive", FenDemo::dive), java.util.Map.entry("deeds", FenDemo::deeds), java.util.Map.entry("steam", FenDemo::steam),
            java.util.Map.entry("bunker", BunkerDemo::plan), java.util.Map.entry("flesh", BunkerDemo::flesh), java.util.Map.entry("curios", CurioDemo::plan), java.util.Map.entry("v1106", BunkerDemo::all),
            java.util.Map.entry("garden", GardenDemo::plan), java.util.Map.entry("edennight", GardenDemo::night), java.util.Map.entry("sea", GardenDemo::sea), java.util.Map.entry("v1107", GardenDemo::all));

    interface Act {
        void run(Minecraft mc, MinecraftServer server, ServerPlayer player);
    }

    private record Step(int after, boolean onServer, Act act) {
    }

    private static final List<Step> STEPS = new ArrayList<>();

    static void server(int after, Act act) {
        STEPS.add(new Step(after, true, act));
    }

    static void client(int after, Act act) {
        STEPS.add(new Step(after, false, act));
    }

    /** Waits (45 seconds at the most) until the land round the player is there. */
    static void land() {
        STEPS.add(null);
    }

    private static boolean landed(Minecraft mc) {
        if (spot == null || mc.player.position().subtract(Vec3.atCenterOf(spot)).horizontalDistance() > 40.0D) {
            return false;
        }
        int x = mc.player.chunkPosition().x;
        int z = mc.player.chunkPosition().z;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (!mc.level.getChunkSource().hasChunk(x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static BlockPos find(ServerLevel level, ResourceKey<Biome> biome, BlockPos from) {
        var found = level.findClosestBiome3d(b -> b.is(biome), from, 9600, 64, 64);
        return found == null ? null : found.getFirst();
    }

    static BlockPos ground(ServerLevel level, BlockPos at) {
        BlockPos.MutableBlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at).mutable();
        while (pos.getY() > level.getSeaLevel() - 4 && (level.getBlockState(pos.below()).is(BlockTags.LOGS) || !level.getBlockState(pos.below()).isSolid())) {
            pos.move(0, -1, 0);
        }
        return pos.immutable();
    }

    private static boolean made;

    /** {@code fresh} (1.100.0): a world made anew, whose Overworld is the Hearthlands: coming into it, the first village, dying, and where the bosses are. */
    private static void fresh() {
        client(1, (mc, server, player) -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.renderDistance().set(9);
        });
        for (int k = 0; k < 18; k++) {
            String name = String.format(Locale.ROOT, "fresh_%02d", k);
            client(12, (mc, server, player) -> shot(mc, name));
        }
        server(20, (mc, server, player) -> {
            BlockPos feet = player.blockPosition();
            ServerLevel land = player.serverLevel();
            OtherSide.LOGGER.info("[wilds demo] in {} at {}, dry {}, the Hearthlands {}, apart there {}, biome {}, on {}", land.dimension().location(), feet, Hearthlands.dry(land, feet), Hearthlands.in(land),
                    server.getLevel(Hearthlands.LEVEL) != null, land.getBiome(feet).getRegisteredName(), land.getBlockState(feet.below()));
            OtherSide.LOGGER.info("[wilds demo] first village at {}", com.marco.otherside.hearth.village.Villages.firstSite(land));
            long t1 = System.currentTimeMillis();
            var violet = land.findClosestBiome3d(b -> b.is(Hearthlands.VIOLET_BIRCH_FOREST), feet, 6000, 64, 64);
            OtherSide.LOGGER.info("[wilds demo] violet forest at {} in {} ms", violet == null ? null : violet.getFirst(), System.currentTimeMillis() - t1);
            for (String at : new String[]{"agent_camp", "desert_sanctuary"}) {
                long t0 = System.currentTimeMillis();
                var key = ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, at));
                // from where one is born, and from four places far off: one world is little to judge the distances by
                for (BlockPos from : new BlockPos[]{feet, feet.offset(20000, 0, 0), feet.offset(-20000, 0, 0), feet.offset(0, 0, 20000), feet.offset(0, 0, -20000)}) {
                    BlockPos found = com.marco.otherside.magic.Missions.find(land, key, from);
                    OtherSide.LOGGER.info("[wilds demo] {}: {}, {} blocks off, in {} ms", at, found, found == null ? -1 : (int) Math.hypot(found.getX() - from.getX(), found.getZ() - from.getZ()), System.currentTimeMillis() - t0);
                    t0 = System.currentTimeMillis();
                }
            }
            player.setGameMode(GameType.SPECTATOR);
            BlockPos site = com.marco.otherside.hearth.village.Villages.firstSite(land).orElse(feet);
            view(player, Vec3.atCenterOf(site.above(45)).add(0, 0, 70), Vec3.atCenterOf(site));
        });
        client(160, (mc, server, player) -> mc.options.hideGui = true);
        client(5, (mc, server, player) -> shot(mc, "fresh_village"));
        // the bosses' places as this world has them, by the water often enough
        for (String at : Boolean.getBoolean("otherside.freshSites") ? new String[]{"desert_sanctuary", "agent_camp"} : new String[0]) {
            for (int side = 0; side < 3; side++) {
                int turn = side;
                server(side == 0 ? 900 : 100, (mc, server, player) -> {
                    var key = ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, at));
                    BlockPos found = turn == 0 ? com.marco.otherside.magic.Missions.find(player.serverLevel(), key, new BlockPos(20000, 64, 0)) : spot;
                    if (found != null) {
                        spot = found;
                        double a = Math.toRadians(40 + 120 * turn);
                        int far = at.equals("agent_camp") ? 56 : 100;
                        Vec3 mid = new Vec3(found.getX() + 8, 76, found.getZ() + 8);
                        view(player, mid.add(Math.cos(a) * far, 48, Math.sin(a) * far), mid);
                    }
                });
                client(5, (mc, server, player) -> shot(mc, "fresh_" + at + turn));
            }
        }
        server(20, (mc, server, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            player.kill();
        });
        client(60, (mc, server, player) -> mc.player.respawn());
        client(5, (mc, server, player) -> shot(mc, "fresh_again"));
        server(5, (mc, server, player) -> OtherSide.LOGGER.info("[wilds demo] born again in {} at {}, dry {}, client says {}", player.level().dimension().location(), player.blockPosition(),
                Hearthlands.dry(player.serverLevel(), player.blockPosition()), Hearthlands.clientReplaced));
    }

    private static void plan() {
        if (demo().equals("fresh")) {
            fresh();
            return;
        }
        client(20, (mc, server, player) -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
            mc.options.renderDistance().set(7);
            if (mc.player.isDeadOrDying()) {
                mc.player.respawn(); // (the demo before this one ended badly for them)
            }
        });
        server(5, (mc, server, player) -> {
            server.overworld().setDayTime(4000L);
            server.overworld().setWeatherParameters(12000, 0, false, false);
            player.setGameMode(GameType.SPECTATOR);
        });
        if (demo().equals("trees")) {
            trees();
        } else if (demo().equals("clearing")) {
            clearing();
        } else if (demo().equals("frozen")) {
            frozen();
        } else if (demo().equals("colossal")) {
            colossal();
        } else if (demo().equals("beasts")) {
            beasts();
        } else if (demo().equals("night")) {
            night();
        } else if (demo().equals("flora")) {
            flora();
        } else if (demo().equals("vesper2")) {
            vesper2();
        } else if (demo().equals("slash")) {
            blade();
        } else if (demo().equals("vesper")) {
            vesper();
        } else if (demo().equals("violet")) {
            violet();
        } else if (demo().equals("walls")) {
            walls();
        } else if (demo().equals("breath")) {
            breath();
        } else if (demo().equals("bastion")) {
            bastion();
        } else if (demo().equals("screens")) {
            screens();
        } else if (demo().equals("worlds")) {
            worlds();
        } else if (demo().equals("base")) {
            base();
        } else if (demo().equals("duel")) {
            duel();
        } else if (demo().equals("pyramid")) {
            pyramid();
        } else if (demo().equals("throne")) {
            throne();
        } else if (demo().equals("sketch")) {
            client(40, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.book.SketchPress()));
            client(1200, (mc, server, player) -> OtherSide.LOGGER.info("[sketch] out of time"));
        } else if (demo().equals("book")) {
            book();
        } else if (demo().equals("dance")) {
            dance();
        } else if (demo().equals("dune")) {
            dune();
        } else if (PARTS.containsKey(demo())) {
            PARTS.get(demo()).run();
        } else {
            tiger();
        }
    }

    private static volatile net.minecraft.world.entity.Mob model;

    /** One of the creatures alone at {@code spot}, still, looking south (+z). */
    private static void show(ServerPlayer player, EntityType<? extends net.minecraft.world.entity.Mob> type) {
        ServerLevel level = player.serverLevel();
        if (model != null) {
            model.discard();
        }
        model = type.create(level);
        model.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 0.0F);
        model.setYBodyRot(0.0F);
        model.setYHeadRot(0.0F);
        model.setNoAi(true);
        model.setPersistenceRequired();
        level.addFreshEntity(model);
    }

    /** The camera at {@code x, y, z} from {@code spot}, looking at what stands there. */
    static void near(ServerPlayer player, double x, double y, double z, double up) {
        Vec3 at = Vec3.atBottomCenterOf(spot);
        view(player, at.add(x, y, z), at.add(0.0D, up, 0.0D));
    }

    private static void frozen() {
        server(30, (mc, server, player) -> {
            ServerLevel nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
            spot = find(nether, com.marco.otherside.nether.FrozenSpires.BIOME, new BlockPos(player.getRandom().nextInt(4000), 64, player.getRandom().nextInt(4000)));
            OtherSide.LOGGER.info("[wilds demo] frozen spires at {}", spot);
            player.teleportTo(nether, spot.getX() + 0.5D, 70.0D, spot.getZ() + 0.5D, 0.0F, 0.0F);
        });
        land();
        for (int n = 0; n < 6; n++) {
            String name = "frozen_land_" + n;
            server(25, (mc, server, player) -> {
                ServerLevel level = player.serverLevel();
                double best = -1.0D;
                for (int i = 0; i < 260; i++) {
                    BlockPos at = spot.offset(player.getRandom().nextInt(110) - 55, 0, player.getRandom().nextInt(110) - 55).atY(38 + player.getRandom().nextInt(50));
                    if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above()) || !level.getBiome(at).is(com.marco.otherside.nether.FrozenSpires.BIOME)) {
                        continue;
                    }
                    Vec3 from = Vec3.atCenterOf(at);
                    float yaw = player.getRandom().nextInt(360);
                    double open = 0.0D;
                    int ice = 0;
                    for (int a = -32; a <= 32; a += 8) {
                        for (int p = -14; p <= 22; p += 9) {
                            var hit = level.clip(new net.minecraft.world.level.ClipContext(from, from.add(Vec3.directionFromRotation(p, yaw + a).scale(64.0D)),
                                    net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.ANY, player));
                            open += Math.min(34.0D, hit.getLocation().distanceTo(from)) - (hit.getLocation().distanceTo(from) < 7.0D ? 30.0D : 0.0D);
                            ice += level.getBlockState(hit.getBlockPos()).is(BlockTags.ICE) ? 1 : 0;
                        }
                    }
                    open += ice * 16.0D;
                    if (open > best) {
                        best = open;
                        player.teleportTo(level, from.x, from.y - player.getEyeHeight(), from.z, yaw, 5.0F);
                    }
                }
                for (var entity : level.getAllEntities()) {
                    if (entity instanceof com.marco.otherside.nether.IceMonsterEntity || entity instanceof com.marco.otherside.nether.NetherDragonEntity) {
                        OtherSide.LOGGER.info("[wilds demo] by itself: {} at {}", entity.getType().toShortString(), entity.blockPosition());
                    }
                }
            });
            client(3, (mc, server, player) -> shot(mc, name));
        }
        // a stage in it: a flat of snow, so that nothing stands in the way
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            spot = player.blockPosition();
            for (int x = -11; x <= 11; x++) {
                for (int z = -11; z <= 11; z++) {
                    for (int y = -2; y < 12; y++) {
                        if (x * x + z * z < 125) {
                            level.setBlock(spot.offset(x, y, z), (y < 0 ? Blocks.SNOW_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                        }
                    }
                }
            }
            for (int[] g : new int[][]{{-5, -5}, {5, -5}, {-6, 5}, {6, 5}}) {
                level.setBlock(spot.offset(g[0], 0, g[1]), OtherSide.GLOWING_ICE.get().defaultBlockState(), 3);
                level.setBlock(spot.offset(g[0], 1, g[1]), OtherSide.FROZEN_NETHERRACK.get().defaultBlockState(), 3);
            }
            show(player, OtherSide.ICE_MONSTER.get());
        });
        double[][] views = {{0.0D, 1.6D, 4.2D}, {2.6D, 1.8D, 3.2D}, {4.2D, 1.4D, 0.0D}, {-2.4D, 2.0D, -3.4D}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = "icem_0" + i;
            server(12, (mc, server, player) -> near(player, v[0], v[1], v[2], 1.25D));
            client(2, (mc, server, player) -> shot(mc, name));
        }
        for (byte act : new byte[]{70, 71}) {
            server(act == 70 ? 11 : 6, (mc, server, player) -> {
                near(player, -2.8D, 1.7D, 3.4D, 1.4D);
                player.serverLevel().broadcastEntityEvent(model, act);
            });
            for (int k = 0; k < 3; k++) {
                String name = "icem_" + act + "_" + k;
                client(3, (mc, server, player) -> shot(mc, name));
            }
            server(25, (mc, server, player) -> {
            });
        }
        for (boolean snow : new boolean[]{false, true}) {
            String who = snow ? "snow" : "red";
            server(20, (mc, server, player) -> show(player, snow ? OtherSide.SNOW_DRAGON.get() : OtherSide.RED_DRAGON.get()));
            double[][] round = {{0.0D, 1.1D, 4.4D}, {4.4D, 1.1D, 0.2D}, {2.9D, 1.8D, 3.3D}, {-3.0D, 2.0D, -3.4D}, {0.1D, 5.2D, 0.4D}};
            for (int i = 0; i < round.length; i++) {
                double[] v = round[i];
                String name = "dragon_" + who + "_0" + i;
                server(12, (mc, server, player) -> near(player, v[0], v[1], v[2], 0.8D));
                client(2, (mc, server, player) -> shot(mc, name));
            }
            server(25, (mc, server, player) -> {
                near(player, 3.1D, 1.6D, 3.3D, 0.8D);
                var dragon = (com.marco.otherside.nether.NetherDragonEntity) model;
                dragon.setTame(true, false);
                dragon.setInSittingPose(true);
            });
            client(2, (mc, server, player) -> shot(mc, "dragon_" + who + "_1_sit"));
            server(30, (mc, server, player) -> {
                var dragon = (com.marco.otherside.nether.NetherDragonEntity) model;
                dragon.setInSittingPose(false);
                dragon.moveTo(spot.getX() + 0.5D, spot.getY() + 1.6D, spot.getZ() + 0.5D, 0.0F, 0.0F);
                dragon.setFlying(true);
                near(player, 3.6D, 3.4D, 3.8D, 2.2D);
            });
            for (int k = 0; k < 4; k++) {
                String name = "dragon_" + who + "_2_fly" + k;
                client(4, (mc, server, player) -> shot(mc, name));
            }
            server(12, (mc, server, player) -> player.serverLevel().broadcastEntityEvent(model, (byte) 72));
            client(20, (mc, server, player) -> shot(mc, "dragon_" + who + "_3_spit"));
            server(15, (mc, server, player) -> model.setNoAi(false));
        }
        // alive: a monster and a red dragon against an iron golem, and what the player sees of them
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            model.discard();
            var golem = EntityType.IRON_GOLEM.create(level);
            golem.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() - 7.0D, 0.0F, 0.0F);
            golem.setNoAi(true);
            level.addFreshEntity(golem);
            var monster = OtherSide.ICE_MONSTER.get().create(level);
            monster.moveTo(spot.getX() - 4.0D, spot.getY(), spot.getZ() + 6.0D, 180.0F, 0.0F);
            level.addFreshEntity(monster);
            monster.setTarget(golem);
            var dragon = OtherSide.RED_DRAGON.get().create(level);
            dragon.moveTo(spot.getX() + 4.0D, spot.getY(), spot.getZ() + 6.0D, 180.0F, 0.0F);
            level.addFreshEntity(dragon);
            dragon.setTarget(golem);
            model = dragon;
            view(player, Vec3.atBottomCenterOf(spot).add(8.5D, 4.0D, 3.0D), Vec3.atBottomCenterOf(spot).add(-1.0D, 1.4D, 0.5D));
        });
        for (int i = 0; i < 16; i++) {
            String name = String.format(Locale.ROOT, "frozen_fight_%02d", i);
            client(5, (mc, server, player) -> shot(mc, name));
        }
    }

    // ------------------------------------------------------------------ 1.96.0

    private static volatile com.marco.otherside.nether.ColossalDragonEntity great;

    /** The camera at a place of the bastion's own plan, looking at another. */
    private static void inside(ServerPlayer player, com.marco.otherside.nether.FrozenBastionPiece piece, double x, double y, double z, double tx, double ty, double tz) {
        Vec3 zero = Vec3.atCenterOf(piece.world(BlockPos.ZERO));
        Vec3 ex = Vec3.atCenterOf(piece.world(new BlockPos(1, 0, 0))).subtract(zero);
        Vec3 ez = Vec3.atCenterOf(piece.world(new BlockPos(0, 0, 1))).subtract(zero);
        view(player, zero.add(ex.scale(x)).add(ez.scale(z)).add(0.0D, y, 0.0D), zero.add(ex.scale(tx)).add(ez.scale(tz)).add(0.0D, ty, 0.0D));
    }

    private static volatile com.marco.otherside.nether.FrozenBastionPiece bastion;

    /** {@code bastion}: the nearest Frozen Bastion, as it was generated. */
    private static void bastion() {
        server(30, (mc, server, player) -> {
            ServerLevel nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
            var structures = nether.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.getHolderOrThrow(ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "frozen_bastion")));
            long t0 = System.currentTimeMillis();
            var found = nether.getChunkSource().getGenerator().findNearestMapStructure(nether, net.minecraft.core.HolderSet.direct(holder), new BlockPos(player.getRandom().nextInt(6000), 64, player.getRandom().nextInt(6000)), 100, false);
            OtherSide.LOGGER.info("[wilds demo] bastion located at {} in {} ms", found == null ? null : found.getFirst(), System.currentTimeMillis() - t0);
            var chunk = nether.getChunk(found.getFirst());
            var start = nether.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), holder.value(), chunk);
            bastion = (com.marco.otherside.nether.FrozenBastionPiece) start.getPieces().getFirst();
            spot = bastion.world(BlockPos.ZERO);
            OtherSide.LOGGER.info("[wilds demo] bastion stands at {}", spot);
            player.teleportTo(nether, spot.getX() + 0.5D, spot.getY() + 20.0D, spot.getZ() + 0.5D, 0.0F, 0.0F);
        });
        land();
        double[][] views = {
                {0, 7, 40, 0, 11, 0}, {17, 19, 38, 0, 9, 0}, {-15, 28, 30, 0, 6, -4}, {27, 26, 27, -3, 8, -6}, {0, 1.7, 30, 0, 5, 18}, {0, 1.7, 16, 0, 9, 0}, {-9, 3, 15, 8, 6, -4}, {13, 12.6, 14, -6, 6, -8},
                {0, 2.2, 0.5, 0, 3, -14}, {-5.5, 5, -14, 3, 2, 0}, {-3, 12, 0.5, 0, 12, -12}, {0, 11.7, -10.5, 0, 11.6, -15}, {13.2, 2.2, -10.2, 18.5, 1.4, -4}, {13.3, 2.4, 9.5, 19, 1.6, 4}, {-13.4, 3.2, -3.4, -17, 1, -8}, {-13.3, 2.4, 3, -19, 1.8, 8},
                {10, 3, -8, 11, 4, 8}, {0, 12.7, 21, 5, 12, 24}, {-21, 12.6, -10, -21, 14, 12}, {16.6, 2.4, 19.4, 21, 3, 20}, {0, 45, 6, 0, 0, 0}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = String.format(Locale.ROOT, "bastion_%02d", i);
            server(i < 2 ? 40 : 14, (mc, server, player) -> inside(player, bastion, v[0], v[1], v[2], v[3], v[4], v[5]));
            client(2, (mc, server, player) -> shot(mc, name));
        }
    }

    private static volatile com.marco.otherside.worldgen.pyramid.SunPyramidPiece sunPyramid;

    /** To the nearest great pyramid of the Dune Guardian, as it was generated. */
    private static void toPyramid() {
        server(30, (mc, server, player) -> {
            ServerLevel level = server.overworld();
            var structures = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.getHolderOrThrow(ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "desert_sanctuary")));
            long t0 = System.currentTimeMillis();
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder), new BlockPos((int) (System.nanoTime() / 1000 % 400000) - 200000, 64, (int) (System.nanoTime() / 77 % 400000) - 200000), 60, false);
            OtherSide.LOGGER.info("[wilds demo] pyramid located at {} in {} ms", found == null ? null : found.getFirst(), System.currentTimeMillis() - t0);
            t0 = System.currentTimeMillis();
            var chunk = level.getChunk(found.getFirst());
            var start = level.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), holder.value(), chunk);
            sunPyramid = (com.marco.otherside.worldgen.pyramid.SunPyramidPiece) start.getPieces().getFirst();
            spot = sunPyramid.world(BlockPos.ZERO);
            OtherSide.LOGGER.info("[wilds demo] pyramid stands at {}, {} ms", spot, System.currentTimeMillis() - t0);
            player.teleportTo(level, spot.getX() + 0.5D, spot.getY() + 60.0D, spot.getZ() + 0.5D, 0.0F, 0.0F);
        });
        land();
    }

    private static void within(ServerPlayer player, double x, double y, double z, double tx, double ty, double tz) {
        Vec3 zero = Vec3.atCenterOf(sunPyramid.world(BlockPos.ZERO));
        Vec3 ex = Vec3.atCenterOf(sunPyramid.world(new BlockPos(1, 0, 0))).subtract(zero);
        Vec3 ez = Vec3.atCenterOf(sunPyramid.world(new BlockPos(0, 0, 1))).subtract(zero);
        view(player, zero.add(ex.scale(x)).add(ez.scale(z)).add(0.0D, y, 0.0D), zero.add(ex.scale(tx)).add(ez.scale(tz)).add(0.0D, ty, 0.0D));
    }

    /** {@code pyramid}: the great pyramid, without and within. */
    private static void pyramid() {
        toPyramid();
        client(5, (mc, server, player) -> mc.options.renderDistance().set(10));
        // (each as in the smaller pyramid of 1.98.0, moved with its part)
        double[][] views = {
                {40, 24, 116, 0, 20, 0}, {0, 5, 94, 0, 18, 46}, {-92, 50, 80, 0, 18, 0}, {14, 5, 76, 14, 8, 64}, {0, 11, 66, 0, 16, 54}, {0, 60, 14, 0, 54, 0},
                {0, 10.6, 53, 0, 4, 36}, {0, 3, 33, 0, 4, 17}, {5, 2.6, 24, 0, 5, -10}, {11, 2.6, 31, 24, 2, 31}, {33, 3.5, 27, 41, 2, 34}, {37, 3.6, 23, 37, 0, 14}, {32, 3.6, 2, 41, 3, -2},
                {-32.5, 3.6, 27, -42, 2, 33}, {-31, 3.6, 2, -41, 2, -4}, {21, 3, 21, 0, 12, -6}, {-22, 20, 20, 4, 4, -10}, {0, 5, 2, 0, 9, -19}, {0, 2.6, 13, 0, 40, 0}, {0, 3, -29.6, 0, 2, -38},
                {32, 4.5, -25, 40, 2, -32}, {-32, 4.5, -25, -40, 2, -32}, {15, -5.5, -38, -8, -8, -30}, {-6, -5, -20, 2, -9, -38}, {27, -1, -37.5, 19, -7, -37.5}, {0, 6, -9, 0, 5.2, -17}, {3.4, 5.4, -13, 0, 5, -17},
                {24, 15, -24, 0, 2, 4}, {0, 14, 24, 0, 8, -20}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = String.format(Locale.ROOT, "pyramid_%02d", i);
            server(i == 0 ? 80 : i < 3 ? 40 : 12, (mc, server, player) -> within(player, v[0], v[1], v[2], v[3], v[4], v[5]));
            client(i == 0 ? 60 : 3, (mc, server, player) -> shot(mc, name));
        }
    }

    private static volatile com.marco.otherside.worldgen.base.AgentBasePiece agentBase;
    private static volatile com.marco.otherside.entity.AgentB75Entity agent;

    /** To the nearest base of the Agent B-75, as it was generated. */
    private static void toBase() {
        server(30, (mc, server, player) -> {
            ServerLevel level = server.overworld();
            var structures = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structures.getHolderOrThrow(ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_camp")));
            long t0 = System.currentTimeMillis();
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder), new BlockPos((int) (System.nanoTime() / 1000 % 400000) - 200000, 64, (int) (System.nanoTime() / 77 % 400000) - 200000), 60, false);
            OtherSide.LOGGER.info("[wilds demo] base located at {} in {} ms", found == null ? null : found.getFirst(), System.currentTimeMillis() - t0);
            var chunk = level.getChunk(found.getFirst());
            var start = level.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), holder.value(), chunk);
            agentBase = (com.marco.otherside.worldgen.base.AgentBasePiece) start.getPieces().getFirst();
            spot = agentBase.world(BlockPos.ZERO);
            level.setDayTime(3000L);
            level.setWeatherParameters(20000, 0, false, false);
            player.teleportTo(level, spot.getX() + 0.5D, spot.getY() + 40.0D, spot.getZ() + 0.5D, 0.0F, 0.0F);
        });
        land();
    }

    private static Vec3 inBase(double x, double y, double z) {
        Vec3 zero = Vec3.atBottomCenterOf(agentBase.world(BlockPos.ZERO));
        Vec3 ex = Vec3.atBottomCenterOf(agentBase.world(new BlockPos(1, 0, 0))).subtract(zero);
        Vec3 ez = Vec3.atBottomCenterOf(agentBase.world(new BlockPos(0, 0, 1))).subtract(zero);
        return zero.add(ex.scale(x)).add(ez.scale(z)).add(0.0D, y, 0.0D);
    }

    private static void inBase(ServerPlayer player, double x, double y, double z, double tx, double ty, double tz) {
        view(player, inBase(x, y, z), inBase(tx, ty, tz));
    }

    /** {@code base}: the Agent B-75's base, without and within. */
    private static void base() {
        toBase();
        client(5, (mc, server, player) -> mc.options.renderDistance().set(10));
        double[][] views = {
                {38, 26, 50, 0, 6, 0}, {-46, 30, 30, 0, 5, -4}, {0, 3, 44, 0, 6, 0}, {6, 9, 20, 0, 6, -14}, {0, 44, 10, 0, 0, 0}, {-12, 4, 10, 6, 6, -14}, {0, 3, 2, 0, 6, -18}, {0, 4, -10, 0, 3.5, -18}, {4, 4.5, -14.5, 0, 3.5, -18},
                {-3.6, 5, -22.5, 0, 4, -14}, {10, 3, -3, 21, 3, 1}, {-11, 4, -4, -22, 2, 0}, {9, 4, 15, 13, 1, 22}, {-8.5, 3, -15.5, -12, 2, -23}, {8.5, 3, -15.5, 11, 2, -24}, {12.5, 2.6, -24, 12.5, -5, -17},
                {9, -4, -16, -3, -5, -21}, {-8.5, -3.5, -14.5, 2, -5.5, -22}, {3, -5, -21, -1, -6, -24}, {-30, 7, -6, -8, 8, -20}, {0, 22, -44, 0, 10, -18}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = String.format(Locale.ROOT, "base_%02d", i);
            server(i == 0 ? 80 : i < 3 ? 40 : 12, (mc, server, player) -> inBase(player, v[0], v[1], v[2], v[3], v[4], v[5]));
            client(i == 0 ? 60 : 3, (mc, server, player) -> shot(mc, name));
        }
    }

    /** {@code duel}: the Agent B-75 on his pad: how he stands, each of his blows, his bar, his end. */
    private static void duel() {
        toBase();
        client(5, (mc, server, player) -> mc.options.hideGui = false);
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            level.getEntitiesOfClass(com.marco.otherside.entity.AgentB75Entity.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
            agent = OtherSide.AGENT_B75.get().create(level);
            agent.setHomePos(spot.above(1));
            agent.moveTo(inBase(0, 1, -4));
            agent.setYRot(agentYaw());
            agent.yBodyRot = agentYaw();
            agent.yHeadRot = agentYaw();
            level.addFreshEntity(agent);
            var golem = EntityType.IRON_GOLEM.create(level);
            golem.setNoAi(true);
            golem.setInvulnerable(true);
            golem.setPersistenceRequired();
            golem.moveTo(inBase(0, 1, 5));
            level.addFreshEntity(golem);
            prey = golem;
            inBase(player, 4.5, 3.2, 2.5, 0, 2.6, -4);
        });
        client(20, (mc, server, player) -> shot(mc, "duel_00_kneels"));
        server(1, (mc, server, player) -> agent.wakeUp(prey));
        for (int k = 0; k < 4; k++) {
            String name = "duel_01_wakes" + k;
            client(10, (mc, server, player) -> shot(mc, name));
        }
        double[][] round = {{0, 2.8, 2.6}, {4.8, 2.8, 0.8}, {-6, 2.8, -4}, {0, 3, -10.4}, {1.2, 4.2, -1.4}};
        for (int i = 0; i < round.length; i++) {
            double[] v = round[i];
            String name = "duel_02_stands" + i;
            server(10, (mc, server, player) -> {
                agent.setNoAi(true);
                agent.moveTo(inBase(0, 1, -4));
                agent.setYBodyRot(agentYaw());
                agent.setYHeadRot(agentYaw());
                inBase(player, v[0], v[1], v[2], 0, v[1] > 4 ? 4.3 : 2.4, -4);
            });
            client(3, (mc, server, player) -> shot(mc, name));
        }
        server(5, (mc, server, player) -> agent.setNoAi(false));
        // state, ticks to each picture; the golem's place and the camera's
        int[][] acts = {{3, 8, 4, 5}, {17, 5, 5, 5}, {4, 8, 12, 14, 14}, {5, 10, 4, 10}, {6, 13, 5, 8, 4, 4}, {8, 8, 6, 4, 4}, {15, 12, 8, 5, 7, 7}, {16, 10, 10, 8, 8, 8}, {12, 10, 12, 6}, {13, 30}, {10, 8, 9, 5, 5}, {9, 14, 14, 9, 3, 4}, {15, 26}, {4, 26}};
        for (int a = 0; a < acts.length; a++) {
            int[] act = acts[a];
            int n = a;
            server(act[1], (mc, server, player) -> {
                player.serverLevel().getEntitiesOfClass(com.marco.otherside.entity.AgentDroneEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
                agent.setHealth(agent.getMaxHealth() * (1.0F - n * 0.035F));
                agent.moveTo(inBase(0, 1, -4));
                agent.setYRot(agentYaw());
                agent.setDeltaMovement(Vec3.ZERO);
                boolean near = act[0] == 3 || act[0] == 17;
                prey.moveTo(inBase(0, 1, near ? -1 : 6));
                if (near) {
                    inBase(player, 5, 3, 0, 0, 2.4, -3);
                } else if (act[0] == 9) {
                    inBase(player, 13, 6, 4, 0, 4, 3);
                } else {
                    inBase(player, 9, 5.5, 3, 0, 2.2, 0);
                }
                agent.forceState(act[0], prey);
            });
            for (int k = 1; k < act.length; k++) {
                String name = String.format(Locale.ROOT, "duel_%02d_%02d_%d", 10 + a, act[0], k);
                client(k + 1 < act.length ? act[k + 1] : 26, (mc, server, player) -> {
                    OtherSide.LOGGER.info("[wilds demo] {}: state {}", name, agent.getAttackState());
                    shot(mc, name);
                });
            }
        }
        server(30, (mc, server, player) -> {
            inBase(player, 5, 3, 0, 0, 2.2, -4);
            agent.moveTo(inBase(0, 1, -4));
            agent.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
        });
        for (int k = 0; k < 4; k++) {
            String name = "duel_95_falls" + k;
            client(k == 2 ? 8 : 14, (mc, server, player) -> shot(mc, name));
        }
    }

    private static float agentYaw() {
        Vec3 way = inBase(0, 0, 1).subtract(inBase(0, 0, 0));
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static volatile com.marco.otherside.entity.DuneGuardianEntity guardian;

    /** {@code throne}: she sleeps; someone walks in; the cutscene, tick by tick; her health bar, full, struck and burning. */
    private static void throne() {
        toPyramid();
        double[][] about = {{0, 5.4, -13.2, 0, 5.0, -17}, {2.6, 5.6, -14.6, 0, 5.0, -17}, {-3.0, 5.4, -15.5, 0, 4.9, -17}, {0, 3, 2, 0, 7, -17}};
        for (int i = 0; i < about.length; i++) {
            double[] v = about[i];
            String name = "throne_0" + i;
            server(i == 0 ? 60 : 14, (mc, server, player) -> within(player, v[0], v[1], v[2], v[3], v[4], v[5]));
            client(i == 0 ? 30 : 8, (mc, server, player) -> shot(mc, name));
        }
        client(5, (mc, server, player) -> {
            mc.options.hideGui = false;
            com.marco.otherside.magic.Bestiary.clientCutscenes.clear();
        });
        server(5, (mc, server, player) -> {
            guardian = player.serverLevel().getEntitiesOfClass(com.marco.otherside.entity.DuneGuardianEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).getFirst();
            within(player, 0, 2.7, 9, 0, 4, -17);
            player.setGameMode(GameType.CREATIVE);
        });
        for (int k = 0; k < 26; k++) {
            String name = String.format(Locale.ROOT, "throne_1_%02d", k);
            client(k == 0 ? 12 : 6, (mc, server, player) -> {
                OtherSide.LOGGER.info("[wilds demo] {}: state {}, cutscene {}", name, guardian.getAttackState(), BossCutscene.age());
                shot(mc, name);
            });
        }
        server(1, (mc, server, player) -> {
            guardian.setNoAi(true);
            within(player, 0, 2.7, 4, 0, 3.2, -4);
        });
        for (int k = 0; k < 5; k++) {
            String name = "throne_2_come" + k;
            client(k == 0 ? 2 : 7, (mc, server, player) -> shot(mc, name));
        }
        float[] lives = {0.8F, 0.6F, 0.45F, 0.2F};
        for (int k = 0; k < lives.length; k++) {
            float life = lives[k];
            int n = k;
            server(40, (mc, server, player) -> {
                guardian.setHealth(guardian.getMaxHealth() * life);
                guardian.showLife(n >= 2);
            });
            client(4, (mc, server, player) -> shot(mc, "throne_3_life" + n + "a"));
            client(12, (mc, server, player) -> shot(mc, "throne_3_life" + n + "b"));
        }
    }

    /** {@code dune}: the Dune Guardian in her hall: each move of the fight, then her face. */
    private static void dune() {
        toPyramid();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            level.getEntitiesOfClass(com.marco.otherside.entity.DuneGuardianEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
            guardian = OtherSide.DUNE_GUARDIAN.get().create(level);
            guardian.setHomePos(spot.above(1));
            guardian.moveTo(spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() - 5.5D, 0.0F, 0.0F);
            level.addFreshEntity(guardian);
            var golem = EntityType.IRON_GOLEM.create(level);
            golem.setNoAi(true);
            golem.setInvulnerable(true);
            golem.setPersistenceRequired();
            golem.moveTo(spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() + 4.5D, 180.0F, 0.0F);
            level.addFreshEntity(golem);
            prey = golem;
            guardian.awaken();
            stage(player, 4.5, 2.6, 0);
        });
        for (int k = 0; k < 6; k++) {
            int n = k;
            client(k == 0 ? 10 : 16, (mc, server, player) -> shot(mc, "dune_0_awaken" + n));
        }
        looks("calm", 0);
        server(5, (mc, server, player) -> guardian.setNoAi(false));
        // state, ticks to each picture
        int[][] acts = {{2, 6, 4, 4}, {3, 5, 4, 4}, {4, 10, 6, 4}, {5, 8, 4, 4, 6}, {6, 8, 12, 12, 12, 8, 6}, {9, 8, 8, 8, 8}, {10, 10, 10, 10, 10}, {11, 14, 14, 10}, {12, 20, 20, 20, 20},
                {13, 12, 12, 12, 24, 24}, {14, 20, 30, 30, 15, 10}, {15, 10, 20}, {16, 14, 14, 20}};
        for (int[] act : acts) {
            server(act[1], (mc, server, player) -> {
                player.serverLevel().getEntitiesOfClass(com.marco.otherside.entity.SandworkEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
                guardian.setHealth(guardian.getMaxHealth());
                guardian.moveTo(spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() - (act[0] >= 9 || act[0] == 6 ? 7.5D : 0.5D), 0.0F, 0.0F);
                guardian.setDeltaMovement(Vec3.ZERO);
                boolean far = act[0] >= 9 || act[0] == 6;
                prey.moveTo(spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() + (far ? 6.5D : 3.5D), 180.0F, 0.0F);
                if (act[0] == 6 || act[0] == 13 || act[0] == 14) {
                    stage(player, 8, 4.4, 7);
                } else if (far) {
                    stage(player, 7.5, 3.6, 5);
                } else {
                    stage(player, 4, 2.2, 3.4);
                }
                guardian.forceState(act[0], prey);
            });
            for (int k = 1; k < act.length; k++) {
                String name = String.format(Locale.ROOT, "dune_%02d_%d", act[0], k);
                client(k + 1 < act.length ? act[k + 1] : 26, (mc, server, player) -> {
                    OtherSide.LOGGER.info("[wilds demo] {}: state {} at {}", name, guardian.getAttackState(), guardian.position().subtract(Vec3.atBottomCenterOf(spot)));
                    shot(mc, name);
                });
            }
        }
        looks("enraged", 3);
        server(5, (mc, server, player) -> {
            stage(player, 4, 2.2, 3.4);
            guardian.setNoAi(false);
            guardian.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
        });
        for (int k = 0; k < 4; k++) {
            String name = "dune_95_death" + k;
            client(18, (mc, server, player) -> shot(mc, name));
        }
        server(10, (mc, server, player) -> within(player, 0, 4, -6, 0, 3, -24));
        client(10, (mc, server, player) -> shot(mc, "dune_96_vault"));
    }

    /** She alone, from each side, and her face. */
    private static void looks(String name, int from) {
        double[][] round = {{0, 1.4, 3.9}, {2.7, 1.5, 2.7}, {-3.9, 1.5, 0}, {0, 1.8, -3.9}, {0, 1.8, 1.4}, {0.85, 1.85, 1.3}};
        for (int i = from; i < round.length; i++) {
            double[] v = round[i];
            String shown = "dune_90_" + name + i;
            server(i == from ? 30 : 10, (mc, server, player) -> {
                prey.moveTo(spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() + 14.5D, 180.0F, 0.0F);
                guardian.moveTo(spot.getX() + 0.5D, spot.getY() + 1.0D, spot.getZ() + 0.5D, 0.0F, 0.0F);
                guardian.setYBodyRot(0.0F);
                guardian.setYHeadRot(0.0F);
                guardian.setNoAi(true);
                Vec3 at = Vec3.atBottomCenterOf(spot.above(1));
                view(player, at.add(v[0], v[1], v[2]), at.add(0.0D, v[2] < 2.0D && v[2] > 0.0D && v[0] < 1.0D ? 1.68D : 1.0D, 0.0D));
            });
            client(6, (mc, server, player) -> shot(mc, shown));
        }
    }

    /** The camera at {@code x, y, z} from the middle of the hall, on the midst of what happens there. */
    static void stage(ServerPlayer player, double x, double y, double z) {
        Vec3 at = Vec3.atBottomCenterOf(spot);
        view(player, at.add(x, y, z), at.add(0.0D, 1.9D, -1.0D));
    }

    /** {@code dance}: two young dragons by a note block, each note a hop. */
    private static void dance() {
        server(30, (mc, server, player) -> {
            var found = server.overworld().findClosestBiome3d(b -> b.is(Biomes.PLAINS), new BlockPos(player.getRandom().nextInt(400), 70, player.getRandom().nextInt(400)), 6400, 64, 64);
            spot = found.getFirst();
            server.overworld().setDayTime(3000L);
            player.teleportTo(server.overworld(), spot.getX() + 0.5D, 120.0D, spot.getZ() + 0.5D, 0.0F, 30.0F);
        });
        land();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            spot = ground(level, spot).above(3);
            for (int x = -14; x <= 14; x++) {
                for (int z = -14; z <= 14; z++) {
                    for (int y = -4; y < 12; y++) {
                        level.setBlock(spot.offset(x, y, z), (y < -1 ? Blocks.DIRT : y < 0 ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                    }
                }
            }
            level.setBlockAndUpdate(spot, Blocks.NOTE_BLOCK.defaultBlockState());
            for (int side = -1; side <= 1; side += 2) {
                var young = (side < 0 ? OtherSide.SNOW_DRAGON : OtherSide.RED_DRAGON).get().create(level);
                young.setTame(true, false);
                young.moveTo(spot.getX() + 0.5D + side * 2.6D, spot.getY(), spot.getZ() + 1.2D, side * -12.0F, 0.0F);
                young.setYBodyRot(side * -12.0F);
                young.setYHeadRot(side * -12.0F);
                level.addFreshEntity(young);
            }
            view(player, Vec3.atBottomCenterOf(spot).add(0.0D, 2.4D, 8.2D), Vec3.atBottomCenterOf(spot).add(0.0D, 0.9D, 0.0D));
        });
        client(70, (mc, server, player) -> shot(mc, "dance_00_still"));
        for (int k = 0; k < 11; k++) {
            int n = k;
            server(5, (mc, server, player) -> {
                if (n % 2 == 0) {
                    player.serverLevel().blockEvent(spot, Blocks.NOTE_BLOCK, 0, n);
                    player.serverLevel().gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.NOTE_BLOCK_PLAY, spot);
                }
            });
            client(2, (mc, server, player) -> shot(mc, "dance_1" + (char) ('a' + n)));
        }
    }

    /** A flat of grass (radius 24) with nothing over it, in the plains nearest the middle of the world; the camera near it. */
    static void stage() {
        server(30, (mc, server, player) -> {
            var found = server.overworld().findClosestBiome3d(b -> b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.PLAINS), new BlockPos(900, 70, 900), 6400, 64, 64);
            spot = found == null ? new BlockPos(900, 70, 900) : found.getFirst();
            player.teleportTo(server.overworld(), spot.getX() + 0.5D, 120.0D, spot.getZ() + 0.5D, 0.0F, 30.0F);
        });
        land();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            spot = ground(level, spot).above(3);
            for (int x = -24; x <= 24; x++) {
                for (int z = -24; z <= 24; z++) {
                    if (x * x + z * z < 580) {
                        for (int y = -4; y < 22; y++) {
                            level.setBlock(spot.offset(x, y, z), (y < 0 ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                        }
                    }
                }
            }
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
        });
    }

    /** {@code beasts} (1.101.0): the three new ones, from the sides of their sheets, then each of their moves, frame by frame. */
    private static void beasts() {
        stage();
        client(1, (mc, server, player) -> mc.options.hideGui = true);
        var all = List.of(OtherSide.FLESH_BRUTE.get(), OtherSide.HOLLOW_STALKER.get(), OtherSide.HOLLOW_DEER.get());
        String[] names = {"brute", "stalker", "deer"};
        for (int i = 0; i < 3; i++) {
            var type = all.get(i);
            String name = names[i];
            int which = i;
            server(12, (mc, server, player) -> {
                show(player, type);
                near(player, 0.0D, 1.8D, 6.0D, 1.6D);
            });
            double[][] sides = {{0.0D, 6.0D}, {-3.6D, 4.6D}, {-6.0D, 0.0D}, {4.0D, -4.4D}};
            for (int n = 0; n < sides.length; n++) {
                double[] v = sides[n];
                String shot = "beast_" + name + "_" + n;
                server(8, (mc, server, player) -> near(player, v[0], 1.9D, v[1], 1.6D));
                client(2, (mc, server, player) -> shot(mc, shot));
            }
            // its moves against a cow that can take them
            server(10, (mc, server, player) -> {
                ServerLevel level = player.serverLevel();
                model.setNoAi(false);
                var cow = EntityType.COW.create(level);
                cow.setNoAi(true);
                cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(900.0D);
                cow.setHealth(900.0F);
                cow.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + (which == 0 ? 8.5D : 9.5D), 180.0F, 0.0F);
                level.addFreshEntity(cow);
                prey = cow;
                near(player, -9.0D, 2.6D, 4.5D, 1.0D);
                view(player, Vec3.atBottomCenterOf(spot).add(-9.5D, 2.6D, 4.5D), Vec3.atBottomCenterOf(spot).add(0.0D, 1.4D, 4.5D));
            });
            server(3, (mc, server, player) -> {
                model.setTarget(prey);
                ((com.marco.otherside.beast.Beast) model).begin(which == 0 ? com.marco.otherside.beast.FleshBruteEntity.POUNCE : which == 1 ? com.marco.otherside.beast.HollowStalkerEntity.SCREAM : com.marco.otherside.beast.HollowDeerEntity.CHARGE);
            });
            for (int n = 0; n < 12; n++) {
                String shot = "beast_" + name + "_far" + (n < 10 ? "0" : "") + n;
                client(which == 0 ? 2 : 4, (mc, server, player) -> shot(mc, shot));
            }
            for (int n = 0; n < 12; n++) {
                String shot = "beast_" + name + "_near" + (n < 10 ? "0" : "") + n;
                server(1, (mc, server, player) -> {
                    Vec3 mid = model.position().lerp(prey.position(), 0.4D);
                    Vec3 along = prey.position().subtract(model.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                    view(player, mid.add(-along.z * 7.0D, 2.4D, along.x * 7.0D), mid.add(0.0D, 1.5D, 0.0D));
                });
                client(2, (mc, server, player) -> shot(mc, shot));
            }
            server(5, (mc, server, player) -> {
                OtherSide.LOGGER.info("[wilds demo] {}: the cow {} of 900", name, prey.getHealth());
                prey.discard();
                model.discard();
            });
        }
        // the rat's tenth meal
        server(20, (mc, server, player) -> {
            show(player, OtherSide.FLESH_RAT.get());
            model.setNoAi(false);
            for (int i = 0; i < 9; i++) {
                ((com.marco.otherside.entity.FleshRatEntity) model).eat();
            }
            near(player, -3.6D, 2.0D, 5.4D, 1.4D);
        });
        client(2, (mc, server, player) -> shot(mc, "beast_birth_00"));
        server(1, (mc, server, player) -> ((com.marco.otherside.entity.FleshRatEntity) model).eat());
        for (int n = 1; n < 14; n++) {
            String shot = "beast_birth_" + (n < 10 ? "0" : "") + n;
            client(3, (mc, server, player) -> shot(mc, shot));
        }
    }

    /** {@code night} (1.101.0): a night in the Spirit Dimension, as it comes: who is about, and at dawn who is left. */
    private static void night() {
        server(40, (mc, server, player) -> {
            ServerLevel spirit = server.getLevel(com.marco.otherside.world.SpiritDimension.SPIRIT);
            server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            server.overworld().setDayTime(18000L);
            var found = spirit.findClosestBiome3d(b -> b.is(Biomes.PLAINS), new BlockPos(1500, 70, 1500), 6400, 64, 64);
            spot = found == null ? new BlockPos(1500, 70, 1500) : found.getFirst();
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(spirit, spot.getX() + 0.5D, 110.0D, spot.getZ() + 0.5D, 0.0F, 60.0F);
        });
        land();
        for (int n = 0; n < 6; n++) {
            int minute = n;
            // each time from none, or the ones already there leave no room for more
            server(1, (mc, server, player) -> {
                List<net.minecraft.world.entity.Entity> gone = new java.util.ArrayList<>();
                player.serverLevel().getAllEntities().forEach(e -> {
                    if (e instanceof net.minecraft.world.entity.monster.Monster) {
                        gone.add(e);
                    }
                });
                gone.forEach(net.minecraft.world.entity.Entity::discard);
            });
            server(160, (mc, server, player) -> {
            });
            server(1, (mc, server, player) -> census(player.serverLevel(), minute));
        }
        server(20, (mc, server, player) -> {
            var some = player.serverLevel().getEntitiesOfClass(com.marco.otherside.beast.HollowEntity.class, player.getBoundingBox().inflate(140.0D));
            if (!some.isEmpty()) {
                var one = some.getFirst();
                one.setNoAi(true);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 2000));
                view(player, one.position().add(Vec3.directionFromRotation(0.0F, one.getYRot() + 25.0F).scale(6.5D)).add(0.0D, 2.2D, 0.0D), one.position().add(0.0D, 1.6D, 0.0D));
            }
        });
        client(30, (mc, server, player) -> mc.options.hideGui = true);
        client(2, (mc, server, player) -> shot(mc, "beast_night"));
        server(380, (mc, server, player) -> server.overworld().setDayTime(24000L + 2000L));
        server(5, (mc, server, player) -> census(player.serverLevel(), 99));
    }

    private static void census(ServerLevel level, int when) {
        java.util.Map<String, Integer> who = new java.util.TreeMap<>();
        for (var e : level.getAllEntities()) {
            if (e instanceof net.minecraft.world.entity.monster.Monster) {
                who.merge(EntityType.getKey(e.getType()).getPath(), 1, Integer::sum);
            }
        }
        OtherSide.LOGGER.info("[wilds demo] night {} ({}): {}", when, level.dimension().location(), who);
    }

    /** {@code flora} (1.101.0): the low grass, the banana plant and the pineapple on a flat, and a jungle where they grow. */
    private static void flora() {
        stage();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            var random = net.minecraft.util.RandomSource.create(5L);
            for (int n = 0; n < 4; n++) {
                com.marco.otherside.flora.BananaPlant.grow(level, spot.offset(-7 + n * 4, 0, -4 - n % 2 * 3), random, true);
            }
            for (int age = 0; age < 4; age++) {
                var stem = com.marco.otherside.flora.Flora.BANANA_STEM.get().defaultBlockState();
                BlockPos at = spot.offset(-3 + age * 2, 0, 3);
                level.setBlock(at, stem, 3);
                level.setBlock(at.above(), stem, 3);
                level.setBlock(at.above().south(), com.marco.otherside.flora.Flora.BANANA_BUNCH.get().defaultBlockState().setValue(com.marco.otherside.flora.BananaPlant.Bunch.AGE, age), 3);
                level.setBlock(spot.offset(-3 + age * 2, 0, 6), com.marco.otherside.flora.Flora.PINEAPPLE_PLANT.get().defaultBlockState().setValue(com.marco.otherside.flora.PineappleBlock.AGE, age), 3);
            }
            level.setBlock(spot.offset(5, 0, 6), com.marco.otherside.flora.Flora.BANANA_SAPLING.get().defaultBlockState(), 3);
            for (int x = -9; x <= 9; x++) {
                for (int z = 8; z <= 12; z++) {
                    level.setBlock(spot.offset(x, 0, z), x < -3 ? com.marco.otherside.flora.Flora.LOW_GRASS.get().defaultBlockState() : x < 3 ? Blocks.SHORT_GRASS.defaultBlockState()
                            : random.nextBoolean() ? com.marco.otherside.flora.Flora.LOW_GRASS.get().defaultBlockState() : random.nextInt(3) == 0 ? Blocks.SHORT_GRASS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                }
            }
            near(player, 0.0D, 3.6D, 9.5D, 3.6D);
        });
        double[][] views = {{0.0D, 4.6D, 9.5D, 3.4D}, {-1.0D, 2.0D, 7.4D, 1.0D}, {3.0D, 1.9D, 7.4D, 1.0D}, {-4.0D, 3.6D, 17.0D, 0.0D}, {5.0D, 9.0D, 6.0D, 3.0D}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = "flora_0" + i;
            server(12, (mc, server, player) -> near(player, v[0], v[1], v[2], v[3]));
            client(2, (mc, server, player) -> shot(mc, name));
        }
        // the wild: jungles new to this world
        for (int n = 0; n < 3; n++) {
            int far = 3000 + n * 2500;
            String name = "flora_wild" + n;
            server(60, (mc, server, player) -> {
                var found = server.overworld().findClosestBiome3d(b -> b.is(net.minecraft.tags.BiomeTags.IS_JUNGLE), new BlockPos(far, 70, -far), 6400, 64, 64);
                spot = found == null ? new BlockPos(far, 70, -far) : found.getFirst();
                player.teleportTo(server.overworld(), spot.getX() + 0.5D, 120.0D, spot.getZ() + 0.5D, 0.0F, 60.0F);
            });
            land();
            server(40, (mc, server, player) -> {
                ServerLevel level = player.serverLevel();
                int bananas = 0;
                int pines = 0;
                int low = 0;
                BlockPos crown = null;
                for (BlockPos p : BlockPos.betweenClosed(spot.offset(-80, 0, -80).atY(60), spot.offset(80, 0, 80).atY(130))) {
                    var state = level.getBlockState(p);
                    if (state.is(com.marco.otherside.flora.Flora.BANANA_CROWN.get())) {
                        bananas++;
                        crown = crown == null || p.distSqr(spot) < crown.distSqr(spot) ? p.immutable() : crown;
                    } else if (state.is(com.marco.otherside.flora.Flora.PINEAPPLE_PLANT.get())) {
                        pines++;
                    } else if (state.is(com.marco.otherside.flora.Flora.LOW_GRASS.get())) {
                        low++;
                    }
                }
                OtherSide.LOGGER.info("[wilds demo] {} round {}: {} banana plants, {} pineapples, {} low grass; one at {}", name, spot, bananas, pines, low, crown);
                if (crown != null) {
                    Vec3 at = Vec3.atCenterOf(crown).add(0.0D, -1.0D, 0.0D);
                    Vec3 best = at.add(6.0D, 1.0D, 6.0D);
                    double open = -1.0D;
                    for (int a = 0; a < 360; a += 15) {
                        Vec3 to = at.add(Vec3.directionFromRotation(-8.0F, a).scale(8.0D));
                        double d = level.clip(new net.minecraft.world.level.ClipContext(at.add(Vec3.directionFromRotation(-8.0F, a).scale(1.2D)), to, net.minecraft.world.level.ClipContext.Block.VISUAL,
                                net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getLocation().distanceTo(at);
                        if (d > open) {
                            open = d;
                            best = at.add(to.subtract(at).normalize().scale(d - 0.4D));
                        }
                    }
                    view(player, best, at);
                }
            });
            client(2, (mc, server, player) -> shot(mc, name));
        }
    }

    /** {@code vesper} (1.102.0): the bench, the sword in the hand, the archmage's attire, the Hollows by night, then the violet caves of the wild. */
    private static void vesper() {
        stage();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            BlockPos at = spot.offset(-1, 0, -1);
            for (BlockPos q : com.marco.otherside.bench.SoulBenchBlock.quarters(at)) {
                level.setBlock(q, com.marco.otherside.bench.SoulBench.BLOCK.get().defaultBlockState(), 3);
            }
            level.setBlock(spot.offset(4, 0, 0), com.marco.otherside.bench.SoulBench.BLOCK.get().defaultBlockState(), 3);
            level.setBlock(spot.offset(-5, 0, 0), com.marco.otherside.flora.VioletCaves.ORE.get().defaultBlockState(), 3);
            level.setBlock(spot.offset(-6, 0, 0), com.marco.otherside.flora.VioletCaves.DEEP_ORE.get().defaultBlockState(), 3);
            ItemStack[] things = {new ItemStack(com.marco.otherside.flora.VioletCaves.VESPERITE.get(), 4), new ItemStack(OtherSide.SOUL.get(), 8),
                    new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 4), new ItemStack(net.minecraft.world.item.Items.STICK, 2)};
            BlockPos[] q = com.marco.otherside.bench.SoulBenchBlock.quarters(at);
            for (int i = 0; i < 4; i++) {
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, things[i].copy());
                ((com.marco.otherside.bench.SoulBenchBlockEntity) level.getBlockEntity(q[i])).lay(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            near(player, 1.8D, 0.6D, 3.0D, 0.7D);
        });
        client(90, (mc, server, player) -> {
        });
        double[][] looks = {{1.6D, 0.7D, 2.8D, 0.6D}, {0.3D, 1.5D, 1.2D, 0.6D}, {6.0D, 0.5D, 3.0D, 0.3D}, {-7.0D, 0.6D, 2.6D, 0.4D}};
        for (int i = 0; i < looks.length; i++) {
            double[] v = looks[i];
            String name = "vesper_bench" + i;
            server(10, (mc, server, player) -> near(player, v[0], v[1], v[2], v[3]));
            client(4, (mc, server, player) -> shot(mc, name));
        }
        // the sword and the attire, worn
        server(5, (mc, server, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.marco.otherside.bench.SoulBench.SWORD.get()));
            player.teleportTo(player.serverLevel(), spot.getX() + 0.5D, spot.getY(), spot.getZ() + 8.5D, 0.0F, 6.0F);
        });
        client(20, (mc, server, player) -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false; // (it hides the hand too)
        });
        client(20, (mc, server, player) -> shot(mc, "vesper_sword_first"));
        for (int i = 0; i < 4; i++) {
            String name = "vesper_sword_swing" + i;
            client(i == 0 ? 2 : 1, (mc, server, player) -> {
                if (name.endsWith("0")) {
                    mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                shot(mc, name);
            });
        }
        client(12, (mc, server, player) -> mc.options.keyUse.setDown(true));
        client(6, (mc, server, player) -> shot(mc, "vesper_sword_parry"));
        client(2, (mc, server, player) -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            mc.options.hideGui = true;
        });
        client(4, (mc, server, player) -> shot(mc, "vesper_sword_parry3"));
        client(2, (mc, server, player) -> {
            mc.options.keyUse.setDown(false);
            var pieces = new net.minecraft.world.item.Item[]{com.marco.otherside.armor.MageAttire.HAT.get(), com.marco.otherside.armor.MageAttire.ROBE.get(), com.marco.otherside.armor.MageAttire.TROUSERS.get(), com.marco.otherside.armor.MageAttire.BOOTS.get()};
            var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                    net.minecraft.world.entity.EquipmentSlot.FEET};
            server.execute(() -> {
                for (int i = 0; i < 4; i++) {
                    player.setItemSlot(slots[i], new ItemStack(pieces[i]));
                }
            });
        });
        client(14, (mc, server, player) -> shot(mc, "vesper_mage_front"));
        client(2, (mc, server, player) -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        client(4, (mc, server, player) -> shot(mc, "vesper_mage_back"));
        client(1, (mc, server, player) -> mc.options.keyUp.setDown(true));
        client(9, (mc, server, player) -> shot(mc, "vesper_mage_walk"));
        client(1, (mc, server, player) -> {
            mc.options.keyUp.setDown(false);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        // the Hollows at night, as they are now
        server(5, (mc, server, player) -> {
            server.overworld().setDayTime(18000L);
            show(player, OtherSide.HOLLOW_STALKER.get());
        });
        server(30, (mc, server, player) -> near(player, 1.5D, 1.8D, 5.0D, 1.4D));
        client(20, (mc, server, player) -> shot(mc, "vesper_stalker"));
        server(5, (mc, server, player) -> server.overworld().setDayTime(4000L));
    }

    /** {@code vesper2} (1.103.0): the bench from all sides, empty, half laid, ready and taken from, with what is told of it beside the crosshair; its chapter in the book; the ore. */
    private static void vesper2() {
        stage();
        ItemStack[] things = {new ItemStack(com.marco.otherside.flora.VioletCaves.VESPERITE.get(), 4), new ItemStack(OtherSide.SOUL.get(), 8),
                new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 4), new ItemStack(net.minecraft.world.item.Items.STICK, 2)};
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            for (BlockPos q : com.marco.otherside.bench.SoulBenchBlock.quarters(spot.offset(-1, 0, -1))) {
                level.setBlock(q, com.marco.otherside.bench.SoulBench.BLOCK.get().defaultBlockState(), 3);
            }
            level.setBlock(spot.offset(4, 0, 0), com.marco.otherside.bench.SoulBench.BLOCK.get().defaultBlockState(), 3);
            level.setBlock(spot.offset(-5, 0, 0), com.marco.otherside.flora.VioletCaves.ORE.get().defaultBlockState(), 3);
            level.setBlock(spot.offset(-6, 0, 0), com.marco.otherside.flora.VioletCaves.DEEP_ORE.get().defaultBlockState(), 3);
        });
        double[][] looks = {{0.0D, 0.2D, 3.0D, 0.5D}, {2.2D, 1.4D, 2.4D, 0.5D}, {0.01D, 3.0D, 0.6D, 0.5D}, {6.0D, 0.8D, 2.4D, 0.4D}, {-7.0D, 0.6D, 2.6D, 0.4D}, {1.4D, 0.4D, 2.0D, 0.6D}};
        java.util.function.IntConsumer photo = i -> {
            server(8, (mc, server, player) -> near(player, looks[i][0], looks[i][1], looks[i][2], looks[i][3]));
            client(4, (mc, server, player) -> shot(mc, "vesper2_bench" + i));
        };
        for (int i = 0; i < 5; i++) {
            photo.accept(i);
        }
        BlockPos[] at = new BlockPos[1];
        java.util.function.BiConsumer<Integer, String> lay = (i, name) -> {
            server(8, (mc, server, player) -> {
                at[0] = spot.offset(-1, 0, -1);
                player.setGameMode(GameType.CREATIVE);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, things[i].copy());
                ((com.marco.otherside.bench.SoulBenchBlockEntity) player.serverLevel().getBlockEntity(com.marco.otherside.bench.SoulBenchBlock.quarters(at[0])[i])).lay(player, net.minecraft.world.InteractionHand.MAIN_HAND);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            client(4, (mc, server, player) -> shot(mc, name));
        };
        client(2, (mc, server, player) -> mc.options.hideGui = false);
        server(10, (mc, server, player) -> near(player, 0.9D, 0.5D, 1.9D, 0.9D));
        lay.accept(0, "vesper2_lay0");
        lay.accept(1, "vesper2_lay1");
        client(20, (mc, server, player) -> shot(mc, "vesper2_half"));
        lay.accept(2, "vesper2_lay2");
        lay.accept(3, "vesper2_made0");
        client(6, (mc, server, player) -> shot(mc, "vesper2_made1"));
        client(20, (mc, server, player) -> shot(mc, "vesper2_made2"));
        client(1, (mc, server, player) -> mc.options.hideGui = true);
        photo.accept(5);
        for (int i = 0; i < 2; i++) {
            String name = "vesper2_above" + i;
            double high = i == 0 ? 1.2D : 3.0D;
            server(8, (mc, server, player) -> near(player, 0.3D, high, high > 2.0D ? 0.7D : 1.5D, 0.9D));
            client(4, (mc, server, player) -> shot(mc, name));
        }
        server(8, (mc, server, player) -> ((com.marco.otherside.bench.SoulBenchBlockEntity) player.serverLevel().getBlockEntity(at[0])).take(player));
        client(5, (mc, server, player) -> shot(mc, "vesper2_taken"));
        // the book
        for (int page = 0; page < 2; page++) {
            int leaf = page * 2;
            client(90, (mc, server, player) -> {
                com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.BENCH, leaf);
                com.marco.otherside.item.AdventureBookItem.open.run();
            });
            client(4, (mc, server, player) -> shot(mc, "vesper2_book" + leaf));
            client(2, (mc, server, player) -> mc.setScreen(null));
        }
        client(90, (mc, server, player) -> {
            com.marco.otherside.magic.Bestiary.clientItems.add(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "vesperite"));
            com.marco.otherside.client.book.BookScreen.showEntry(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "vesperite"), true);
            com.marco.otherside.item.AdventureBookItem.open.run();
        });
        client(6, (mc, server, player) -> shot(mc, "vesper2_bar"));
        client(2, (mc, server, player) -> mc.setScreen(null));
    }

    /** {@code slash} (1.103.0): the Vesperite Sword in guard and its three blows, from one's own eyes and from before, on a dummy that is hurt; and the attire's neck. */
    private static void blade() {
        stage();
        server(20, (mc, server, player) -> {
            player.setGameMode(GameType.CREATIVE);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.marco.otherside.bench.SoulBench.SWORD.get()));
            player.teleportTo(player.serverLevel(), spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 4.0F);
            var golem = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            golem.setNoAi(true);
            golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400.0D);
            golem.setHealth(400.0F);
            golem.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 3.1D, 180.0F, 0.0F);
            golem.setYBodyRot(180.0F);
            golem.setYHeadRot(180.0F);
            player.serverLevel().addFreshEntity(golem);
        });
        client(20, (mc, server, player) -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        client(16, (mc, server, player) -> shot(mc, "blade_first"));
        client(6, (mc, server, player) -> mc.options.keyUse.setDown(true));
        client(2, (mc, server, player) -> shot(mc, "blade_parry"));
        client(6, (mc, server, player) -> mc.options.keyUse.setDown(false));
        float[] ages = {1.7F, 3.0F, 4.0F, 6.2F};
        for (int view = 0; view < 2; view++) {
            boolean own = view == 0;
            for (int blow = 0; blow < 4; blow++) {
                for (int i = 0; i < 4; i++) {
                    int step = blow;
                    float age = ages[i];
                    String name = (own ? "blade_a" : "blade_b") + blow + "_" + i;
                    client(1, (mc, server, player) -> com.marco.otherside.client.VesperiteBlade.hold(mc.player, step, age,
                            mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, mc.player.getBoundingBox().inflate(8.0D)).stream().findFirst().orElse(null)));
                    client(2, (mc, server, player) -> shot(mc, name));
                }
            }
            if (own) {
                client(1, (mc, server, player) -> {
                    com.marco.otherside.client.VesperiteBlade.hold(mc.player, 0, -1.0F, null);
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                    mc.options.hideGui = true;
                    server.execute(() -> {
                        player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, player.getBoundingBox().inflate(8.0D)).forEach(net.minecraft.world.entity.Entity::discard);
                        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                            if (slot.isArmor()) {
                                player.setItemSlot(slot, ItemStack.EMPTY);
                            }
                        }
                    });
                });
                client(10, (mc, server, player) -> shot(mc, "blade_guard"));
            }
        }
        client(1, (mc, server, player) -> com.marco.otherside.client.VesperiteBlade.hold(mc.player, 0, -1.0F, null));
        // the attire's neck, from near by: from before, from the side and from behind
        for (int k = 0; k < 3; k++) {
            float turn = 180.0F - k * 90.0F;
            String name = "blade_robe" + k;
            server(2, (mc, server, player) -> {
                player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, player.getBoundingBox().inflate(8.0D)).forEach(net.minecraft.world.entity.Entity::discard);
                player.teleportTo(player.serverLevel(), spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 8.0F);
                var one = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
                one.setNoAi(true);
                one.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 2.1D, turn, 0.0F);
                one.setYHeadRot(turn);
                one.setYBodyRot(turn);
                one.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(com.marco.otherside.armor.MageAttire.ROBE.get()));
                player.serverLevel().addFreshEntity(one);
            });
            client(1, (mc, server, player) -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            client(7, (mc, server, player) -> shot(mc, name));
        }
    }

    /** {@code violet} (1.102.0): the violet caves of the wild. */
    private static void violet() {
        for (int n = 0; n < 2; n++) {
            int far = 2500 + n * 4000;
            String name = "vesper_cave" + n;
            server(20, (mc, server, player) -> {
                player.setGameMode(GameType.SPECTATOR);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 100000, 0, false, false));
                ServerLevel land = Hearthlands.level(server);
                BlockPos found = find(land, com.marco.otherside.flora.VioletCaves.BIOME, new BlockPos(far, 20, -far));
                OtherSide.LOGGER.info("[wilds demo] violet caves at {}", found);
                spot = found == null ? new BlockPos(far, 20, -far) : found;
                player.teleportTo(land, spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 0.0F);
            });
            land();
            server(60, (mc, server, player) -> {
                ServerLevel level = player.serverLevel();
                java.util.Map<String, Integer> count = new java.util.TreeMap<>();
                BlockPos best = null;
                int most = 0;
                for (BlockPos p : BlockPos.betweenClosed(spot.offset(-48, 0, -48).atY(-60), spot.offset(48, 0, 48).atY(60))) {
                    var state = level.getBlockState(p);
                    var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    if (id.getNamespace().equals(OtherSide.MODID) && (id.getPath().contains("violet") || id.getPath().contains("vesperite"))) {
                        count.merge(id.getPath(), 1, Integer::sum);
                        if (state.is(com.marco.otherside.flora.VioletCaves.MOSS.get()) && level.getBlockState(p.above()).isAir() && (p.getX() + p.getZ() & 3) == 0) {
                            // the airiest place over the moss
                            int air = 0;
                            for (BlockPos a : BlockPos.betweenClosed(p.offset(-6, 1, -6), p.offset(6, 6, 6))) {
                                var s = level.getBlockState(a);
                                air += s.isAir() ? 1 : s.is(com.marco.otherside.flora.VioletCaves.VINES.get()) || s.is(com.marco.otherside.flora.VioletCaves.VINES_PLANT.get()) ? 6 : 0;
                            }
                            if (air > most) {
                                most = air;
                                best = p.immutable();
                            }
                        }
                    } else if (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) {
                        count.merge("(diamond)", 1, Integer::sum);
                    }
                }
                OtherSide.LOGGER.info("[wilds demo] {}: {} best {}", name, count, best);
                if (best != null) {
                    spot = best;
                    Vec3 eye = Vec3.atCenterOf(best).add(0.0D, 2.5D, 0.0D);
                    Vec3 to = eye.add(1.0D, 0.0D, 0.0D);
                    double open = 0.0D;
                    for (int a = 0; a < 360; a += 10) {
                        Vec3 end = eye.add(Vec3.directionFromRotation(4.0F, a).scale(24.0D));
                        double d = level.clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getLocation().distanceTo(eye);
                        if (d > open) {
                            open = d;
                            to = end;
                        }
                    }
                    view(player, eye, to);
                }
            });
            client(30, (mc, server, player) -> shot(mc, name));
            server(2, (mc, server, player) -> player.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot() + 100.0F, 10.0F));
            server(1, (mc, server, player) -> player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), 10.0F));
            client(10, (mc, server, player) -> shot(mc, name + "b"));
        }
    }

    /** {@code walls} (1.102.0): a walled village's wall, from without, within and on top. */
    private static void walls() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(11));
        server(30, (mc, server, player) -> {
            var found = server.overworld().findClosestBiome3d(b -> b.is(Biomes.PLAINS), new BlockPos(2500, 70, 2500), 6400, 64, 64);
            spot = found == null ? new BlockPos(2500, 70, 2500) : found.getFirst();
            player.teleportTo(server.overworld(), spot.getX() + 0.5D, 140.0D, spot.getZ() + 0.5D, 0.0F, 60.0F);
        });
        land();
        server(200, (mc, server, player) -> {
            // only its wall, on the land as it is
            ServerLevel level = player.serverLevel();
            spot = ground(level, spot);
            long t0 = System.currentTimeMillis();
            var village = new com.marco.otherside.hearth.village.Village(1L, "Demo", spot, 9L, com.marco.otherside.hearth.village.Style.of(level.getBiome(spot)), true);
            village.raiseWall(level);
            OtherSide.LOGGER.info("[wilds demo] a wall at {} in {} ms", spot, System.currentTimeMillis() - t0);
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(90.0D)).forEach(net.minecraft.world.entity.Entity::discard);
        });
        double[][] views = {{96, 16, 26, 60, 4, 0}, {80, 5, 3, 60, 4, 0}, {98, 34, 98, 60, 4, 60}, {40, 6, 12, 60, 6, 14}, {59, 10, 12, 59, 8, 40}, {55, 3, 1, 62, 3, -1}, {70, 7, 34, 60, 4, 28}, {0, 70, 100, 0, 0, 20}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = "walls_" + i;
            server(i == 0 ? 60 : 20, (mc, server, player) -> {
                Vec3 o = Vec3.atBottomCenterOf(spot);
                view(player, o.add(v[0], v[1], v[2]), o.add(v[3], v[4], v[5]));
            });
            client(24, (mc, server, player) -> shot(mc, name));
        }
        server(5, (mc, server, player) -> server.overworld().setDayTime(18000L));
        server(5, (mc, server, player) -> {
            Vec3 o = Vec3.atBottomCenterOf(spot);
            view(player, o.add(92, 12, 22), o.add(60, 4, 0));
        });
        client(30, (mc, server, player) -> shot(mc, "walls_night"));
    }

    /** {@code breath} (1.101.0): where a colossal dragon's breath leaves it, standing, lying and flying, and whom it goes for. */
    private static void breath() {
        stage();
        server(30, (mc, server, player) -> {
            show(player, OtherSide.COLOSSAL_RED_DRAGON.get());
            great = (com.marco.otherside.nether.ColossalDragonEntity) model;
            great.setNoAi(false);
            great.tame(player);
        });
        for (String how : new String[]{"stand", "lie", "fly"}) {
            server(how.equals("stand") ? 5 : 40, (mc, server, player) -> {
                great.setOrderedToSit(how.equals("lie"));
                if (how.equals("fly")) {
                    great.setInSittingPose(false);
                    ServerLevel level = player.serverLevel();
                    var pig = EntityType.PIG.create(level);
                    pig.setNoAi(true);
                    pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400.0D);
                    pig.setHealth(400.0F);
                    pig.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 14.5D, 0.0F, 0.0F);
                    level.addFreshEntity(pig);
                    prey = pig;
                    var cow = EntityType.COW.create(level);
                    cow.setNoAi(true);
                    cow.moveTo(spot.getX() + 2.5D, spot.getY(), spot.getZ() + 14.5D, 0.0F, 0.0F);
                    level.addFreshEntity(cow);
                    bystander = cow;
                    great.setTarget(pig);
                }
                near(player, 15.0D, 7.0D, 9.0D, 5.0D);
            });
            for (int k = 0; k < (how.equals("fly") ? 3 : 1); k++) {
                String name = "breath_" + how + k;
                server(8, (mc, server, player) -> {
                    if (how.equals("fly")) {
                        Vec3 at = great.position().add(0.0D, 4.0D, 0.0D);
                        Vec3 side = Vec3.directionFromRotation(0.0F, great.getYRot() - 70.0F).scale(17.0D);
                        view(player, at.add(side).add(0.0D, 2.0D, 0.0D), at);
                    }
                    great.breathe();
                });
                for (int n = 0; n < 6; n++) {
                    String shot = name + n;
                    client(2, (mc, server, player) -> {
                        var drawn = (com.marco.otherside.nether.ColossalDragonEntity) mc.level.getEntity(great.getId());
                        var renderer = (com.marco.otherside.client.renderer.ColossalDragonRenderer) mc.getEntityRenderDispatcher().getRenderer(drawn);
                        Vec3 seen = renderer.mouth(drawn, 1.0F).subtract(drawn.position());
                        OtherSide.LOGGER.info("[wilds demo] {}: mouth drawn {} worked out {}, {} apart", shot, seen, great.mouth().subtract(great.position()), f(seen.distanceTo(great.mouth().subtract(great.position()))));
                        shot(mc, shot);
                    });
                }
                client(24, (mc, server, player) -> {
                });
            }
        }
        client(5, (mc, server, player) -> OtherSide.LOGGER.info("[wilds demo] the pig {} of 400, the cow beside it {} of 10", prey.getHealth(), bystander.getHealth()));
    }

    private static volatile LivingEntity bystander;

    /** {@code colossal}: the colossal dragons from the sides of the sheet, their evolution, and a flight on one. */
    private static void colossal() {
        server(30, (mc, server, player) -> {
            spot = new BlockPos(player.getRandom().nextInt(400), 0, player.getRandom().nextInt(400));
            var found = server.overworld().findClosestBiome3d(b -> b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.PLAINS), spot.atY(70), 6400, 64, 64);
            spot = found == null ? spot : found.getFirst();
            player.teleportTo(server.overworld(), spot.getX() + 0.5D, 120.0D, spot.getZ() + 0.5D, 0.0F, 30.0F);
        });
        land();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            spot = ground(level, spot).above(3);
            for (int x = -24; x <= 24; x++) {
                for (int z = -24; z <= 24; z++) {
                    if (x * x + z * z < 580) {
                        for (int y = -6; y < 26; y++) {
                            level.setBlock(spot.offset(x, y, z), (y < 0 ? Blocks.SNOW_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                        }
                    }
                }
            }
            // (those of an earlier run, saved here, would be under the snow)
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(spot).inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
            // a person beside it, for the scale
            var stand = EntityType.VILLAGER.create(level);
            stand.setNoAi(true);
            stand.moveTo(spot.getX() + 4.5D, spot.getY(), spot.getZ() + 5.5D, 0.0F, 0.0F);
            level.addFreshEntity(stand);
            // and one as they are born wild
            var young = OtherSide.SNOW_DRAGON.get().create(level);
            young.setNoAi(true);
            young.moveTo(spot.getX() - 4.5D, spot.getY(), spot.getZ() + 5.5D, 0.0F, 0.0F);
            level.addFreshEntity(young);
        });
        double[][] round = {{0.0D, 3.7D, 15.5D}, {16.1D, 4.3D, 0.0D}, {10.5D, 5.6D, 11.2D}, {-11.2D, 6.8D, -11.2D}, {3.7D, 7.8D, 9.9D}};
        for (boolean ice : new boolean[]{true, false}) {
            String who = ice ? "ice" : "red";
            server(20, (mc, server, player) -> {
                show(player, ice ? OtherSide.COLOSSAL_ICE_DRAGON.get() : OtherSide.COLOSSAL_RED_DRAGON.get());
                great = (com.marco.otherside.nether.ColossalDragonEntity) model;
            });
            for (int i = 0; i < round.length; i++) {
                double[] v = round[i];
                String name = "colossal_" + who + "_0" + i;
                server(12, (mc, server, player) -> near(player, v[0], v[1], v[2], v == round[4] ? 7.4D : 4.3D));
                client(2, (mc, server, player) -> shot(mc, name));
            }
            server(22, (mc, server, player) -> {
                near(player, 9.3D, 5.6D, 10.5D, 5.0D);
                great.roar();
            });
            client(20, (mc, server, player) -> shot(mc, "colossal_" + who + "_1_roar"));
            server(30, (mc, server, player) -> {
                near(player, 9.3D, 5.6D, 10.5D, 2.5D);
                great.setTame(true, false);
                great.setInSittingPose(true);
            });
            client(2, (mc, server, player) -> shot(mc, "colossal_" + who + "_2_lying"));
            server(30, (mc, server, player) -> {
                great.setInSittingPose(false);
                great.moveTo(spot.getX() + 0.5D, spot.getY() + 7.0D, spot.getZ() + 0.5D, 0.0F, 0.0F);
                great.setFlying(true);
                near(player, 11.8D, 10.5D, 12.4D, 7.4D);
            });
            for (int k = 0; k < 4; k++) {
                String name = "colossal_" + who + "_3_fly" + k;
                client(9, (mc, server, player) -> shot(mc, name));
            }
        }
        // the change
        server(16, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            great.discard();
            player.setGameMode(GameType.CREATIVE);
            var small = OtherSide.SNOW_DRAGON.get().create(level);
            small.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 0.0F);
            level.addFreshEntity(small);
            small.tame(player);
            small.setCustomName(net.minecraft.network.chat.Component.literal("Nevasca"));
            model = small;
            OtherSide.LOGGER.info("[wilds demo] evolving: {}", small.beginEvolving(player));
            near(player, 6.8D, 3.7D, 8.1D, 2.5D);
        });
        for (int k = 0; k < 12; k++) {
            String name = String.format(Locale.ROOT, "colossal_4_evolve%02d", k);
            client(9, (mc, server, player) -> shot(mc, name));
        }
        // the panel, and off it goes
        server(10, (mc, server, player) -> {
            var all = player.serverLevel().getEntitiesOfClass(com.marco.otherside.nether.ColossalDragonEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(40.0D));
            OtherSide.LOGGER.info("[wilds demo] colossal now: {}", all);
            all.sort(java.util.Comparator.comparingDouble(d -> d.distanceToSqr(spot.getCenter())));
            great = all.getFirst();
            player.setGameMode(GameType.SURVIVAL);
            player.teleportTo(player.serverLevel(), spot.getX() + 6.0D, spot.getY(), spot.getZ() + 6.0D, 130.0F, -20.0F);
        });
        client(12, (mc, server, player) -> com.marco.otherside.nether.Dragons.clientPanel.accept(new com.marco.otherside.nether.Dragons.Panel(great.getId(), false)));
        client(2, (mc, server, player) -> shot(mc, "colossal_5_panel"));
        client(2, (mc, server, player) -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0));
        server(20, (mc, server, player) -> {
            great.mobInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            OtherSide.LOGGER.info("[wilds demo] riding: {}", player.getVehicle());
        });
        client(2, (mc, server, player) -> shot(mc, "colossal_6_ride_first"));
        client(12, (mc, server, player) -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        client(2, (mc, server, player) -> shot(mc, "colossal_6_ride_third"));
        client(25, (mc, server, player) -> mc.options.keyUp.setDown(true));
        client(2, (mc, server, player) -> shot(mc, "colossal_6_walk"));
        client(30, (mc, server, player) -> mc.options.keyJump.setDown(true));
        client(2, (mc, server, player) -> shot(mc, "colossal_7_up"));
        client(25, (mc, server, player) -> mc.options.keyJump.setDown(false));
        for (int k = 0; k < 6; k++) {
            int n = k;
            client(14, (mc, server, player) -> {
                mc.player.setYRot(mc.player.getYRot() + (n > 2 ? 50.0F : 0.0F));
                mc.player.setXRot(n == 5 ? 25.0F : 0.0F);
                OtherSide.LOGGER.info("[wilds demo] flight {}: rider at {} (server {}), dragon client {} server {}, flying {}, move {}", n, mc.player.position(), player.position(), mc.player.getVehicle() == null ? null : mc.player.getVehicle().position(), great.position(), great.isFlying(),
                        mc.player.getVehicle() == null ? null : mc.player.getVehicle().getDeltaMovement());
                shot(mc, "colossal_8_flight" + n);
            });
        }
        client(12, (mc, server, player) -> {
            mc.player.setXRot(20.0F);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.nether.Dragons.Keys(false, true));
        });
        for (int k = 0; k < 4; k++) {
            String name = "colossal_9_breath" + k;
            client(4, (mc, server, player) -> shot(mc, name));
        }
        // down again
        client(60, (mc, server, player) -> {
            mc.player.setXRot(60.0F);
        });
        client(60, (mc, server, player) -> OtherSide.LOGGER.info("[wilds demo] going down: {} flying {}", great.position(), great.isFlying()));
        client(4, (mc, server, player) -> {
            mc.options.keyUp.setDown(false);
            OtherSide.LOGGER.info("[wilds demo] down: {} flying {}, rider health {}", great.position(), great.isFlying(), player.getHealth());
            shot(mc, "colossal_a_down");
        });
        // left alone: it comes after its owner
        server(200, (mc, server, player) -> {
            player.stopRiding();
            ServerLevel level = player.serverLevel();
            BlockPos far = ground(level, player.blockPosition().offset(45, 0, 0));
            player.setGameMode(GameType.CREATIVE);
            player.teleportTo(level, far.getX() + 0.5D, far.getY() + 1.0D, far.getZ() + 0.5D, 90.0F, -15.0F);
        });
        client(5, (mc, server, player) -> {
            OtherSide.LOGGER.info("[wilds demo] came after me: {} away, flying {}", f(great.distanceTo(player)), great.isFlying());
            shot(mc, "colossal_b_follows");
        });
        client(1, (mc, server, player) -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
    }

    /** The mouse at a part of the window (0 to 1 both ways). */
    private static void mouse(Minecraft mc, double x, double y) {
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), mc.getWindow().getScreenWidth() * x, mc.getWindow().getScreenHeight() * y);
    }

    /** A screen opened: photographed coming in, settled with the mouse at the first place, then at the second, and leaving. */
    private static void shots(String name, double x0, double y0, double x1, double y1) {
        client(3, (mc, server, player) -> shot(mc, "scr_" + name + "_0"));
        client(1, (mc, server, player) -> mouse(mc, x0, y0));
        client(24, (mc, server, player) -> {
            OtherSide.LOGGER.info("[wilds demo] {}: {} fps", name, mc.getFps());
            shot(mc, "scr_" + name + "_1");
        });
        client(1, (mc, server, player) -> mouse(mc, x1, y1));
        client(10, (mc, server, player) -> shot(mc, "scr_" + name + "_2"));
        client(1, (mc, server, player) -> {
            if (mc.screen != null) {
                mc.screen.onClose();
            }
        });
        client(1, (mc, server, player) -> shot(mc, "scr_" + name + "_3"));
        client(5, (mc, server, player) -> mc.setScreen(null));
    }

    /** The one the player stands before, to be spoken to. */
    private static net.minecraft.world.entity.Entity met;

    private static <E extends net.minecraft.world.entity.Entity> void meet(java.util.function.Supplier<EntityType<E>> type, java.util.function.Consumer<E> dressed) {
        server(4, (mc, server, player) -> {
            if (met != null) {
                met.discard();
            }
            E one = type.get().create(player.serverLevel());
            if (one instanceof net.minecraft.world.entity.Mob mob) {
                mob.setNoAi(true);
            }
            dressed.accept(one);
            one.moveTo(player.getX(), player.getY(), player.getZ() - 1.6D, 0.0F, 0.0F);
            player.serverLevel().addFreshEntity(one);
            met = one;
        });
    }

    /** One of the mod's blocks set down by the player and used. */
    private static void use(String name, java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> block) {
        server(3, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            BlockPos at = player.blockPosition().north(2);
            level.setBlockAndUpdate(at, block.get().defaultBlockState());
            level.getBlockState(at).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.SOUTH, at, false));
        });
        shots(name, 0.45D, 0.75D, 0.55D, 0.4D);
        server(1, (mc, server, player) -> player.serverLevel().removeBlock(player.blockPosition().north(2), false));
    }

    /** {@code book}: the Adventure Book: its cover opening, every chapter, a leaf turning, one page read. */
    private static void book() {
        server(30, (mc, server, player) -> {
            var data = com.marco.otherside.magic.Bestiary.of(player);
            for (EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
                if (type.create(player.serverLevel()) instanceof LivingEntity living && !(living instanceof net.minecraft.world.entity.player.Player)) {
                    var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
                    data.see(id);
                    if (!id.getPath().equals("bone_nightmare") && !id.getPath().equals("stone_sentinel")) {
                        data.kill(id);
                    }
                }
            }
            for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                if (com.marco.otherside.magic.Bestiary.survivalItem(item) && item.hashCode() % 5 != 0) {
                    data.find(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
                }
            }
            com.marco.otherside.magic.Magic.unlock(player);
            com.marco.otherside.reincarnation.Reincarnation.of(player).addPoints(12);
            com.marco.otherside.reincarnation.Reincarnation.syncNow(player);
            player.addItem(new net.minecraft.world.item.ItemStack(OtherSide.GRIMOIRE.get()));
        });
        client(40, (mc, server, player) -> {
            com.marco.otherside.client.book.BookScreen.show(0, 0);
            com.marco.otherside.item.AdventureBookItem.open.run();
        });
        float[] holds = {0.12F, 0.42F, 0.52F, 0.62F, 0.74F, 0.9F};
        for (int k = 0; k < holds.length; k++) {
            String name = "book_open_" + k;
            float hold = holds[k];
            client(6, (mc, server, player) -> com.marco.otherside.client.book.BookScreen.held = hold);
            client(2, (mc, server, player) -> shot(mc, name));
        }
        client(1, (mc, server, player) -> com.marco.otherside.client.book.BookScreen.held = -1.0F);
        for (int size = 0; size < 2; size++) {
            int scale = size == 0 ? 0 : 1;
            String big = size == 0 ? "book_" : "book_big_";
            client(110, (mc, server, player) -> {
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                com.marco.otherside.client.book.BookScreen.show(0, 0);
                mc.setScreen(new com.marco.otherside.client.book.BookScreen());
            });
            client(2, (mc, server, player) -> shot(mc, big + "chapter_0"));
            for (int n = 1; n < 6; n++) {
                int chapter = n;
                client(95, (mc, server, player) -> ((com.marco.otherside.client.book.BookScreen) mc.screen).go(chapter));
                client(2, (mc, server, player) -> shot(mc, big + "chapter_" + chapter));
            }
            for (String entry : new String[]{"dune_guardian", "item/grappling_hook"}) {
                boolean item = entry.startsWith("item/");
                var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, entry.substring(item ? 5 : 0));
                client(100, (mc, server, player) -> {
                    com.marco.otherside.client.book.BookScreen.showEntry(id, item);
                    mc.setScreen(new com.marco.otherside.client.book.BookScreen());
                });
                client(2, (mc, server, player) -> shot(mc, big + "entry_" + id.getPath()));
            }
        }
        client(2, (mc, server, player) -> {
            mc.options.guiScale().set(0);
            mc.resizeDisplay();
            mc.setScreen(null);
        });
    }

    /** {@code screens}: every menu of the mod that can be opened by itself, each coming in, under the mouse and leaving. */
    private static void screens() {
        server(30, (mc, server, player) -> {
            player.setGameMode(GameType.CREATIVE);
            // on a floor of its own, looking north, where the ones to talk to stand
            BlockPos floor = new BlockPos(player.getBlockX(), 170, player.getBlockZ());
            for (BlockPos p : BlockPos.betweenClosed(floor.offset(-6, -1, -6), floor.offset(6, -1, 6))) {
                player.serverLevel().setBlockAndUpdate(p, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
            player.teleportTo(player.serverLevel(), floor.getX() + 0.5D, floor.getY(), floor.getZ() + 0.5D, 180.0F, 5.0F);
            com.marco.otherside.reincarnation.Reincarnation.of(player).addPoints(12);
            com.marco.otherside.reincarnation.Reincarnation.syncNow(player);
        });
        client(60, (mc, server, player) -> OtherSide.LOGGER.info("[wilds demo] no menu: {} fps", mc.getFps()));
        String[] tabs = {"missions", "beasts", "items", "magic", "body", "soul"};
        for (int n = 0; n < tabs.length; n++) {
            int tab = n;
            client(8, (mc, server, player) -> {
                com.marco.otherside.client.book.BookScreen.show(tab, 0);
                mc.setScreen(new com.marco.otherside.client.book.BookScreen());
            });
            shots(tabs[n], 0.3D, 0.6D, 0.7D, 0.62D);
        }
        // from one tab to another
        client(8, (mc, server, player) -> {
            com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.BEASTS, 0);
            mc.setScreen(new com.marco.otherside.client.book.BookScreen());
        });
        client(12, (mc, server, player) -> mc.screen.mouseClicked(mc.getWindow().getGuiScaledWidth() * 0.68D, 10.0D, 0));
        for (int k = 0; k < 4; k++) {
            String name = "scr_wipe_" + k;
            client(2, (mc, server, player) -> shot(mc, name));
        }
        client(2, (mc, server, player) -> mc.setScreen(null));
        client(6, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.ParticleSettingsScreen(null)));
        shots("settings", 0.5D, 0.5D, 0.5D, 0.6D);
        meet(OtherSide.SAF, e -> {
        });
        client(6, (mc, server, player) -> com.marco.otherside.client.SafChat.open((com.marco.otherside.entity.SafEntity) mc.level.getEntity(met.getId())));
        shots("saf", 0.5D, 0.7D, 0.5D, 0.8D);
        meet(OtherSide.MIT_OLDER, e -> {
        });
        client(6, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.MitDialogueScreen(new com.marco.otherside.world.OlderMitQuest.Say(met.getId(), 1, 0))));
        shots("mit", 0.5D, 0.7D, 0.5D, 0.8D);
        for (var shop : new com.marco.otherside.entity.PlazaMerchantEntity.Shop[]{com.marco.otherside.entity.PlazaMerchantEntity.Shop.MAGIC, com.marco.otherside.entity.PlazaMerchantEntity.Shop.CLINIC}) {
            meet(OtherSide.PLAZA_MERCHANT, e -> e.setShop(shop));
            server(3, (mc, server, player) -> ((net.minecraft.world.entity.Mob) met).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND));
            shots("shop_" + shop.name().toLowerCase(Locale.ROOT), 0.35D, 0.45D, 0.55D, 0.55D);
        }
        meet(OtherSide.HEARTH_VILLAGER, e -> e.setFor(com.marco.otherside.hearth.village.Trades.Job.values()[0], com.marco.otherside.hearth.village.Personality.values()[0]));
        client(6, (mc, server, player) -> mc.gameMode.interact(mc.player, mc.level.getEntity(met.getId()), net.minecraft.world.InteractionHand.MAIN_HAND));
        client(4, (mc, server, player) -> {
        });
        shots("trade", 0.35D, 0.45D, 0.55D, 0.55D);
        server(1, (mc, server, player) -> met.discard());
        client(6, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.StarAtlasScreen(false)));
        shots("atlas", 0.5D, 0.5D, 0.3D, 0.4D);
        client(6, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.magic.MorphMenuScreen(false)));
        shots("morph", 0.5D, 0.3D, 0.7D, 0.5D);
        client(6, (mc, server, player) -> mc.setScreen(new com.marco.otherside.client.magic.BuildModeScreen(false)));
        shots("build", 0.62D, 0.35D, 0.88D, 0.42D);
        // (the blocks of these two only here, for the server would find them without power)
        client(6, (mc, server, player) -> {
            BlockPos at = mc.player.blockPosition().north(2);
            mc.level.setBlock(at, OtherSide.SURGERY_TABLE.get().defaultBlockState(), 2);
            mc.setScreen(new com.marco.otherside.client.cyber.SurgeryScreen(at));
        });
        shots("surgery", 0.6D, 0.4D, 0.4D, 0.5D);
        client(3, (mc, server, player) -> {
            mc.level.setBlock(mc.player.blockPosition().north(2), OtherSide.HOLO_PROJECTOR.get().defaultBlockState()
                    .setValue(com.marco.otherside.computer.HologramBlock.ACTIVE, true), 2);
            mc.setScreen(new com.marco.otherside.client.computer.HoloChatScreen(mc.player.blockPosition().north(2)));
            mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE, 0, 0);
        });
        shots("holo", 0.5D, 0.8D, 0.5D, 0.88D);
        client(1, (mc, server, player) -> mc.level.setBlock(mc.player.blockPosition().north(2), Blocks.AIR.defaultBlockState(), 2));
        use("solar", OtherSide.SOLAR_PANEL);
        use("furnace", OtherSide.ELECTRIC_FURNACE);
        server(3, (mc, server, player) -> {
            BlockPos at = player.blockPosition().north(2);
            player.serverLevel().setBlockAndUpdate(at, OtherSide.COMPUTER.get().defaultBlockState());
            player.openMenu((net.minecraft.world.MenuProvider) player.serverLevel().getBlockEntity(at), buf -> buf.writeBlockPos(at));
        });
        shots("computer", 0.45D, 0.75D, 0.55D, 0.4D);
        use("cams", com.marco.otherside.clockwork.Clockwork.CAM_CYLINDER);
        use("grinder", com.marco.otherside.clockwork.Clockwork.GRINDER);
    }

    /** {@code worlds}: arriving and dying in the Hearthlands, and portals there: what a test server has no Hearthlands for. */
    private static void worlds() {
        server(20, (mc, server, player) -> {
            ServerLevel land = Hearthlands.level(server);
            var generator = land.getChunkSource().getGenerator();
            var random = land.getChunkSource().randomState();
            int wet = 0;
            int sea = 0;
            long t0 = System.currentTimeMillis();
            for (int i = 0; i < 2; i++) {
                int x = player.getRandom().nextInt(40000) - 20000;
                int z = player.getRandom().nextInt(40000) - 20000;
                boolean water = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, land, random) <= land.getSeaLevel();
                BlockPos at = Hearthlands.land(land, x, z, null);
                sea += water ? 1 : 0;
                wet += Hearthlands.dry(land, at) ? 0 : 1;
                if (water) {
                    OtherSide.LOGGER.info("[wilds demo] over water at {} {}: set down at {} on {}", x, z, at, land.getBlockState(at.below()).getBlock());
                }
            }
            OtherSide.LOGGER.info("[wilds demo] two landings, {} of them asked over water: {} wet, {} ms", sea, wet, System.currentTimeMillis() - t0);
        });
        server(40, (mc, server, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            OtherSide.LOGGER.info("[wilds demo] new to this world: {}", com.marco.otherside.hearth.HearthGate.firstTime(player));
            Hearthlands.travel(player);
            spot = player.blockPosition();
            OtherSide.LOGGER.info("[wilds demo] in {} at {}, dry {}", player.level().dimension().location(), spot, Hearthlands.dry(player.serverLevel(), spot));
        });
        land();
        server(20, (mc, server, player) -> player.kill());
        client(1, (mc, server, player) -> {
            mc.player.respawn();
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        for (int k = 0; k < 24; k++) {
            String name = String.format(Locale.ROOT, "rise_%02d", k);
            client(5, (mc, server, player) -> shot(mc, name));
        }
        server(20, (mc, server, player) -> {
            BlockPos feet = player.blockPosition();
            OtherSide.LOGGER.info("[wilds demo] born again in {} at {}, dry {}, rising {}", player.level().dimension().location(), feet, Hearthlands.dry(player.serverLevel(), feet), com.marco.otherside.hearth.HearthGate.rising(player));
            // a frame of obsidian, lit
            ServerLevel level = player.serverLevel();
            player.setGameMode(GameType.CREATIVE);
            BlockPos at = feet.offset(0, 0, -5);
            for (int x = -3; x <= 4; x++) {
                for (int y = -1; y <= 6; y++) {
                    for (int z = -3; z <= 3; z++) {
                        level.setBlockAndUpdate(at.offset(x, y, z), (y < 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
                    }
                }
            }
            for (int x = -1; x <= 2; x++) {
                for (int y = 0; y <= 4; y++) {
                    if (x == -1 || x == 2 || y == 0 || y == 4) {
                        level.setBlockAndUpdate(at.offset(x, y, 0), Blocks.OBSIDIAN.defaultBlockState());
                    }
                }
            }
            level.setBlockAndUpdate(at.offset(0, 1, 0), Blocks.FIRE.defaultBlockState());
            var lit = level.getBlockState(at.offset(1, 2, 0));
            OtherSide.LOGGER.info("[wilds demo] the frame holds {}", lit.getBlock());
            if (lit.getBlock() instanceof net.minecraft.world.level.block.NetherPortalBlock portal) {
                var there = portal.getPortalDestination(level, player, at.offset(0, 1, 0));
                OtherSide.LOGGER.info("[wilds demo] it leads to {} at {}", there == null ? null : there.newLevel().dimension().location(), there == null ? null : there.pos());
                if (there != null) {
                    player.changeDimension(there);
                    ServerLevel nether = player.serverLevel();
                    for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -4, -6), player.blockPosition().offset(6, 6, 6))) {
                        if (nether.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.NetherPortalBlock back) {
                            var home = back.getPortalDestination(nether, player, p.immutable());
                            OtherSide.LOGGER.info("[wilds demo] and back to {} at {}", home == null ? null : home.newLevel().dimension().location(), home == null ? null : home.pos());
                            break;
                        }
                    }
                }
            }
        });
        client(2, (mc, server, player) -> shot(mc, "portal_nether"));
        // and dying in the Nether, having come from there, without a bed
        server(30, (mc, server, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            player.kill();
        });
        client(60, (mc, server, player) -> mc.player.respawn());
        server(5, (mc, server, player) -> OtherSide.LOGGER.info("[wilds demo] died in the Nether, back in {}", player.level().dimension().location()));
    }

    private static void clearing() {
        server(60, (mc, server, player) -> {
            ServerLevel land = Hearthlands.level(server);
            var source = land.getChunkSource().getGenerator().getBiomeSource();
            int seen = 0;
            for (int i = 0; i < 400 && spot == null; i++) {
                // (each run other regions, so that the village is new)
                int rx = 40 + player.getRandom().nextInt(4000);
                int rz = 40 + player.getRandom().nextInt(4000);
                int mid = com.marco.otherside.hearth.village.Villages.REGION;
                var biome = source.getNoiseBiome(rx * mid >> 2, 20, rz * mid >> 2, land.getChunkSource().randomState().sampler());
                if (biome.is(Hearthlands.VIOLET_BIRCH_FOREST) || biome.is(net.minecraft.tags.BiomeTags.IS_FOREST) || biome.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) {
                    seen++;
                    spot = com.marco.otherside.hearth.village.Villages.site(land, rx, rz).orElse(null);
                }
            }
            long t0 = System.currentTimeMillis();
            com.marco.otherside.hearth.village.Villages.prepareNear(land, spot.getX(), spot.getZ());
            OtherSide.LOGGER.info("[wilds demo] village at {} ({}, {} woods looked at) in {} ms", spot, land.getBiome(spot).unwrapKey().orElse(null), seen, System.currentTimeMillis() - t0);
            spot = spot.atY(com.marco.otherside.hearth.village.Village.groundY(land, spot.getX(), spot.getZ()));
            player.teleportTo(land, spot.getX() + 0.5D, spot.getY() + 60.0D, spot.getZ() + 0.5D, 0.0F, 60.0F);
        });
        land();
        double[][] views = {{62, 34, 62}, {-62, 34, 62}, {-62, 34, -62}, {62, 34, -62}, {0, 95, 1}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = "clearing_" + i;
            server(50, (mc, server, player) -> view(player, new Vec3(spot.getX() + v[0], spot.getY() + v[1], spot.getZ() + v[2]), Vec3.atCenterOf(spot).add(0.0D, 6.0D, 0.0D)));
            client(3, (mc, server, player) -> shot(mc, name));
        }
    }

    @SuppressWarnings("unchecked")
    private static void trees() {
        ResourceKey<Biome>[] biomes = new ResourceKey[]{Hearthlands.VIOLET_BIRCH_FOREST, Biomes.FOREST, Biomes.JUNGLE, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.SAVANNA, Biomes.CHERRY_GROVE, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.OLD_GROWTH_SPRUCE_TAIGA};
        for (ResourceKey<Biome> biome : biomes) {
            String name = "trees_" + biome.location().getPath();
            client(0, (mc, server, player) -> spot = null);
            server(20, (mc, server, player) -> {
                ServerLevel land = Hearthlands.level(server);
                BlockPos at = find(land, biome, new BlockPos(24000, 64, 9000));
                spot = at;
                OtherSide.LOGGER.info("[wilds demo] {} at {}", biome.location(), at);
                if (at != null) {
                    player.teleportTo(land, at.getX() + 0.5D, 110.0D, at.getZ() + 0.5D, 0.0F, 40.0F);
                }
            });
            land();
            server(25, (mc, server, player) -> {
                if (spot == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                // a place on the ground with the most open before it
                double best = -1.0D;
                Vec3 eye = null;
                float yaw = 0.0F;
                for (int i = 0; i < 160; i++) {
                    BlockPos at = ground(level, spot.offset(player.getRandom().nextInt(48) - 24, 0, player.getRandom().nextInt(48) - 24));
                    if (!level.getBiome(at).is(biome) || !level.isEmptyBlock(at.above(2))) {
                        continue;
                    }
                    Vec3 from = Vec3.atBottomCenterOf(at).add(0.0D, 2.4D, 0.0D);
                    for (int a = 0; a < 360; a += 45) {
                        double open = 0.0D;
                        for (int side = -24; side <= 24; side += 12) {
                            Vec3 way = Vec3.directionFromRotation(-9.0F, a + side);
                            open += Math.min(20.0D, level.clip(new net.minecraft.world.level.ClipContext(from, from.add(way.scale(24.0D)),
                                    net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getLocation().distanceTo(from));
                        }
                        // open near, but not empty
                        open = open > 88.0D ? 20.0D : open;
                        if (open > best) {
                            best = open;
                            eye = from;
                            yaw = a;
                        }
                    }
                }
                if (eye != null) {
                    player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, -12.0F);
                }
            });
            client(3, (mc, server, player) -> shot(mc, name + "_a"));
            server(25, (mc, server, player) -> {
                float yaw = player.getYRot();
                Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-26.0D);
                player.teleportTo(player.serverLevel(), player.getX() + back.x, player.getY() + 28.0D, player.getZ() + back.z, yaw, 30.0F);
            });
            client(3, (mc, server, player) -> shot(mc, name + "_b"));
        }
    }

    /** The camera round the tiger: {@code fore} blocks ahead of it, {@code side} to its left, {@code up}. */
    private static void from(ServerPlayer player, double fore, double side, double up, double lookFore, double lookUp) {
        double r = Math.toRadians(tiger.getYRot());
        Vec3 ahead = new Vec3(-Math.sin(r), 0.0D, Math.cos(r));
        Vec3 left = new Vec3(Math.cos(r), 0.0D, Math.sin(r));
        view(player, tiger.position().add(ahead.scale(fore)).add(left.scale(side)).add(0.0D, up, 0.0D), tiger.position().add(ahead.scale(lookFore)).add(0.0D, lookUp, 0.0D));
    }

    private static void tiger() {
        server(30, (mc, server, player) -> {
            ServerLevel land = Hearthlands.level(server);
            spot = find(land, Biomes.JUNGLE, new BlockPos(0, 64, 0));
            OtherSide.LOGGER.info("[wilds demo] jungle at {}", spot);
            player.teleportTo(land, spot.getX() + 0.5D, 120.0D, spot.getZ() + 0.5D, 0.0F, 60.0F);
        });
        land();
        server(20, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            for (var entity : level.getAllEntities()) {
                if (entity instanceof TigerEntity t) {
                    OtherSide.LOGGER.info("[wilds demo] a tiger that came by itself at {} in {}", t.blockPosition(), level.getBiome(t.blockPosition()).unwrapKey().orElse(null));
                }
            }
            // dry land, as flat as can be found
            BlockPos best = null;
            double flat = 1.0E9D;
            for (int i = 0; i < 900; i++) {
                BlockPos at = ground(level, spot.offset(player.getRandom().nextInt(150) - 75, 0, player.getRandom().nextInt(150) - 75));
                if (!level.getBiome(at).is(net.minecraft.tags.BiomeTags.IS_JUNGLE) || at.getY() < level.getSeaLevel() + 3) {
                    continue;
                }
                double rough = 0.0D;
                for (int a = 0; a < 360; a += 45) {
                    BlockPos by = at.offset((int) (Math.cos(Math.toRadians(a)) * 12), 0, (int) (Math.sin(Math.toRadians(a)) * 12));
                    rough += Math.abs(ground(level, by).getY() - at.getY()) + (level.getFluidState(level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, by).below()).isEmpty() ? 0 : 50);
                }
                if (rough < flat) {
                    flat = rough;
                    best = at;
                }
            }
            OtherSide.LOGGER.info("[wilds demo] dry land at {} ({})", best, flat);
            spot = best == null ? ground(level, spot) : best;
            // a clearing
            for (int x = -13; x <= 13; x++) {
                for (int z = -13; z <= 13; z++) {
                    if (x * x + z * z > 170) {
                        continue;
                    }
                    for (int y = -3; y < 14; y++) {
                        level.setBlock(spot.offset(x, y, z), (y < -1 ? Blocks.DIRT : y == -1 ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                    }
                }
            }
            for (var entity : level.getEntities(null, new net.minecraft.world.phys.AABB(spot).inflate(40.0D))) {
                if (!(entity instanceof ServerPlayer)) {
                    entity.discard();
                }
            }
            tiger = OtherSide.TIGER.get().create(level);
            tiger.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 90.0F, 0.0F);
            tiger.setYBodyRot(90.0F);
            tiger.setYHeadRot(90.0F);
            tiger.setNoAi(true);
            level.addFreshEntity(tiger);
        });
        double[][] views = {{0.2D, 4.6D, 1.2D, 0.2D, 0.85D}, {3.4D, 2.7D, 1.5D, 0.3D, 0.85D}, {4.6D, 0.0D, 1.3D, 0.0D, 0.85D}, {-3.6D, 2.8D, 1.7D, 0.0D, 0.8D},
                {3.0D, 3.2D, 3.6D, 0.0D, 0.7D}, {2.7D, 0.9D, 1.3D, 0.9D, 1.15D}};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String name = "tiger_0" + i + "_sheet";
            server(14, (mc, server, player) -> from(player, v[0], v[1], v[2], v[3], v[4]));
            client(2, (mc, server, player) -> shot(mc, name));
        }
        String[] modes = {"prowl", "stalk", "roar", "run", "pounce", "rest"};
        for (byte mode : new byte[]{TigerEntity.STALK, TigerEntity.ROAR, TigerEntity.POUNCE, TigerEntity.REST}) {
            server(mode == TigerEntity.ROAR ? 21 : 30, (mc, server, player) -> {
                from(player, 3.0D, 2.6D, 1.4D, 0.5D, 0.8D);
                tiger.setMode(mode);
            });
            client(3, (mc, server, player) -> shot(mc, "tiger_1" + mode + "_" + modes[mode]));
        }
        // the hunt
        server(1, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            tiger.setMode(TigerEntity.PROWL);
            tiger.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 11.5D, 180.0F, 0.0F);
            tiger.setNoAi(false);
            tiger.hungry();
            var pig = EntityType.PIG.create(level);
            pig.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() - 6.5D, 0.0F, 0.0F);
            pig.setNoAi(true);
            level.addFreshEntity(pig);
            prey = pig;
            view(player, new Vec3(spot.getX() + 9.5D, spot.getY() + 2.6D, spot.getZ() + 1.0D), new Vec3(spot.getX(), spot.getY() + 0.8D, spot.getZ() + 2.0D));
        });
        for (int i = 0; i < 26; i++) {
            int n = i;
            client(7, (mc, server, player) -> {
                OtherSide.LOGGER.info("[wilds demo] hunt {}: mode {} at {} from the pig, target {}, pig alive {}", n, tiger.getMode(), f(tiger.distanceTo(prey)), tiger.getTarget() != null, prey.isAlive());
                shot(mc, String.format(Locale.ROOT, "tiger_2_hunt_%02d", n));
            });
        }
        // the player
        server(5, (mc, server, player) -> {
            tiger.discard();
            prey.discard();
            ServerLevel level = player.serverLevel();
            tiger = OtherSide.TIGER.get().create(level);
            tiger.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() - 5.0D, 0.0F, 0.0F);
            level.addFreshEntity(tiger);
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 1200, 3));
            player.teleportTo(level, spot.getX() + 0.5D, spot.getY(), spot.getZ() + 2.4D, 180.0F, 6.0F);
        });
        for (int i = 0; i < 30; i++) {
            int n = i;
            client(7, (mc, server, player) -> {
                OtherSide.LOGGER.info("[wilds demo] player {}: mode {} at {}, target {}, health {}", n, tiger.getMode(), f(tiger.distanceTo(player)), tiger.getTarget() != null, f(player.getHealth()));
                shot(mc, String.format(Locale.ROOT, "tiger_3_player_%02d", n));
            });
        }
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (demo().equals("fresh") && !made && mc.level == null && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen && ++ticks > 40) {
            made = true;
            ticks = 0;
            String name = "Fresh " + System.currentTimeMillis() / 1000L;
            OtherSide.LOGGER.info("[wilds demo] a new world: {}", name);
            mc.createWorldOpenFlows().createFreshLevel(name, new net.minecraft.world.level.LevelSettings(name, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.NORMAL, true,
                    new net.minecraft.world.level.GameRules(), net.minecraft.world.level.WorldDataConfiguration.DEFAULT), new net.minecraft.world.level.levelgen.WorldOptions(Long.getLong("otherside.freshSeed", System.nanoTime()), true, false),
                    net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions, mc.screen);
            return;
        }
        if (mc.player == null || server == null || ++ticks < (made ? 2 : 40)) {
            return;
        }
        if (STEPS.isEmpty()) {
            plan();
        }
        if (busy) {
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (step >= STEPS.size()) {
            mc.stop();
            return;
        }
        Step s = STEPS.get(step);
        if (s == null) {
            if (++waited < 900 && !landed(mc)) {
                return;
            }
            OtherSide.LOGGER.info("[wilds demo] land there after {} ticks", waited);
            waited = 0;
            wait = 40;
            step++;
            return;
        }
        step++;
        wait = s.after();
        UUID uuid = mc.player.getUUID();
        if (s.onServer()) {
            busy = true;
            server.execute(() -> {
                try {
                    s.act().run(mc, server, server.getPlayerList().getPlayer(uuid));
                } finally {
                    busy = false;
                }
            });
        } else {
            s.act().run(mc, server, server.getPlayerList().getPlayer(uuid));
        }
    }

    static void view(ServerPlayer player, Vec3 eye, Vec3 at) {
        if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
        }
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {
        });
    }
}
