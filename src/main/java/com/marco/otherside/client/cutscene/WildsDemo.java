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
 * of the Nether, the ice monster and the dragons. Then quits.
 */
public final class WildsDemo {

    private static int ticks;
    private static int step;
    private static int wait;
    private static int waited;
    private static volatile BlockPos spot;
    private static volatile TigerEntity tiger;
    private static volatile LivingEntity prey;

    private WildsDemo() {
    }

    private static String demo() {
        return System.getProperty("otherside.cutsceneDemo", "");
    }

    public static boolean enabled() {
        return demo().equals("tiger") || demo().equals("trees") || demo().equals("clearing") || demo().equals("frozen");
    }

    private interface Act {
        void run(Minecraft mc, MinecraftServer server, ServerPlayer player);
    }

    private record Step(int after, boolean onServer, Act act) {
    }

    private static final List<Step> STEPS = new ArrayList<>();

    private static void server(int after, Act act) {
        STEPS.add(new Step(after, true, act));
    }

    private static void client(int after, Act act) {
        STEPS.add(new Step(after, false, act));
    }

    /** Waits (45 seconds at the most) until the land round the player is there. */
    private static void land() {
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

    private static BlockPos ground(ServerLevel level, BlockPos at) {
        BlockPos.MutableBlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at).mutable();
        while (pos.getY() > level.getSeaLevel() - 4 && (level.getBlockState(pos.below()).is(BlockTags.LOGS) || !level.getBlockState(pos.below()).isSolid())) {
            pos.move(0, -1, 0);
        }
        return pos.immutable();
    }

    private static void plan() {
        client(20, (mc, server, player) -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
            mc.options.renderDistance().set(7);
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
    private static void near(ServerPlayer player, double x, double y, double z, double up) {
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

    private static void clearing() {
        server(60, (mc, server, player) -> {
            ServerLevel land = server.getLevel(Hearthlands.LEVEL);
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
                ServerLevel land = server.getLevel(Hearthlands.LEVEL);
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
            ServerLevel land = server.getLevel(Hearthlands.LEVEL);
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
        if (mc.player == null || server == null || ++ticks < 40) {
            return;
        }
        if (STEPS.isEmpty()) {
            plan();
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
            server.execute(() -> s.act().run(mc, server, server.getPlayerList().getPlayer(uuid)));
        } else {
            s.act().run(mc, server, server.getPlayerList().getPlayer(uuid));
        }
    }

    private static void view(ServerPlayer player, Vec3 eye, Vec3 at) {
        if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
        }
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {
        });
    }
}
