package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.OtherSideShaderPack;
import com.marco.otherside.client.ParticleSettings;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=shaderpack}, with Iris and Sodium in {@code run/mods}), for
 * 1.54.0: a meadow high over the player with a pond, an oak, tall grass and flowers and a stone wall, seen through the Other
 * Side shader pack. Screenshots ({@code run/screenshots/pack_*.png}): noon across the pond (shadows, reflections, waves),
 * the wall up close (relief), into the morning sun through the oak (rays), the sunset, the night by a torch, a downpour, and
 * the mod's particles over the water. 1.64.0: the night with a torch in the hand, the puddles of the rain, the lights by the
 * wall with a soul torch in the hand. Then removes everything and quits.
 */
public final class ShaderPackDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final int SIZE = 25;

    private ShaderPackDemo() {
    }

    public static boolean enabled() {
        String demo = System.getProperty("otherside.cutsceneDemo", "");
        return "shaderpack".equals(demo) || "shaderpackice".equals(demo) || lab();
    }

    /** 1.67.0: {@code -PcutsceneDemo=shaderpackice} shoots only the frozen lake (ice over the water, with a hole) and quits. */
    private static boolean iceOnly() {
        return "shaderpackice".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    /**
     * 1.90.0: {@code -PcutsceneDemo=shaderpacklab}: the bench the pack is worked on at. The game stays open; each time the file
     * {@code run/pack_lab.txt} appears, the pack is read again from the sources (when its first line is {@code reload}) and
     * every other line is a shot: {@code name time weather wait station [command...]}, a station being {@code x,y,z>x,y,z}
     * (from the meadow's corner) or {@code -} (wherever the command leaves the player); {@code quit} ends it.
     */
    private static boolean lab() {
        return "shaderpacklab".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    private static final java.util.ArrayDeque<String> LAB = new java.util.ArrayDeque<>();
    private static int labWait;
    private static String labShot;

    private static void labTick(Minecraft mc, MinecraftServer server, UUID uuid) {
        if (ticks == 31) {
            mc.getWindow().setWindowed(1280, 720);
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            command(server, "execute in minecraft:overworld run tp @a 900 120 900");
        }
        if (ticks == 90) {
            server.execute(() -> {
                // (Building's preview would stand in every shot)
                com.marco.otherside.magic.Magic.of(server.getPlayerList().getPlayer(uuid)).select(com.marco.otherside.magic.Spell.ARCANE_BOLT);
                com.marco.otherside.magic.Magic.sync(server.getPlayerList().getPlayer(uuid));
                setUp(server.getPlayerList().getPlayer(uuid));
                gallery(server.getPlayerList().getPlayer(uuid).serverLevel());
            });
        }
        if (ticks < 160 || labWait-- > 0) {
            return;
        }
        if (labShot != null) {
            shot(mc, "lab_" + labShot);
            OtherSide.LOGGER.info("[pack lab] {}: {} fps, Iris error: {}", labShot, mc.getFps(), irisError());
            labShot = null;
            labWait = 3;
            return;
        }
        java.nio.file.Path orders = mc.gameDirectory.toPath().resolve("pack_lab.txt");
        if (LAB.isEmpty()) {
            if (!java.nio.file.Files.isRegularFile(orders)) {
                labWait = 5;
                return;
            }
            try {
                LAB.addAll(java.nio.file.Files.readAllLines(orders));
                LAB.add("done");
                java.nio.file.Files.delete(orders);
            } catch (java.io.IOException e) {
                OtherSide.LOGGER.warn("[pack lab] {}", e.toString());
                labWait = 5;
                return;
            }
        }
        String line = LAB.poll().trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        if (line.equals("quit")) {
            server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            mc.stop();
        } else if (line.equals("done")) {
            OtherSide.LOGGER.info("[pack lab] all shot");
        } else if (line.equals("reload")) {
            java.nio.file.Path from = mc.gameDirectory.toPath().resolve("../src/main/resources/shaderpacks/otherside").normalize();
            java.nio.file.Path to = mc.gameDirectory.toPath().resolve("shaderpacks").resolve(OtherSideShaderPack.NAME);
            try (var walk = java.nio.file.Files.walk(from)) {
                for (java.nio.file.Path file : walk.filter(java.nio.file.Files::isRegularFile).toList()) {
                    java.nio.file.Path out = to.resolve(from.relativize(file).toString());
                    java.nio.file.Files.createDirectories(out.getParent());
                    java.nio.file.Files.copy(file, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (java.io.IOException e) {
                OtherSide.LOGGER.warn("[pack lab] {}", e.toString());
            }
            OtherSideShaderPack.use(true);
            OtherSide.LOGGER.info("[pack lab] pack read again, Iris error: {}", irisError());
            labWait = 10;
        } else {
            String[] w = line.split(" ", 6);
            command(server, "time set " + w[1]);
            command(server, "weather " + w[2] + " 100000");
            if (w.length > 5) {
                for (String each : w[5].split(";")) {
                    command(server, each.trim());
                }
            }
            if (!w[4].equals("-")) {
                String[] at = w[4].split(">");
                look(server, uuid, spot(at[0]), spot(at[1]));
            }
            labShot = w[0];
            labWait = Integer.parseInt(w[3]);
        }
    }

    private static BlockPos spot(String text) {
        String[] n = text.split(",");
        return origin.offset(Integer.parseInt(n[0]), Integer.parseInt(n[1]), Integer.parseInt(n[2]));
    }

    /** A gallery of materials south of the meadow: a wall of them, a polished floor before it, half of it under a roof. */
    private static void gallery(ServerLevel level) {
        net.minecraft.world.level.block.Block[] stuff = {Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.IRON_BLOCK,
                Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.OBSIDIAN, Blocks.COPPER_BLOCK, Blocks.STONE, Blocks.DEEPSLATE_BRICKS, Blocks.SPRUCE_LOG,
                Blocks.DIAMOND_ORE, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.EMERALD_ORE, Blocks.POLISHED_ANDESITE, Blocks.QUARTZ_BLOCK, Blocks.WHITE_WOOL, Blocks.SNOW_BLOCK,
                Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL, Blocks.PRISMARINE_BRICKS, Blocks.EMERALD_BLOCK, Blocks.LAPIS_BLOCK, Blocks.RED_GLAZED_TERRACOTTA, OtherSide.VIOLET_CRYSTAL.get(),
                OtherSide.GLOWING_VIOLET_CRYSTAL.get(), OtherSide.GLOWING_VIOLET_BIRCH_LEAVES.get(), OtherSide.SERVER.get(), OtherSide.SOLAR_PANEL.get()};
        for (int x = 0; x < 24; x++) {
            for (int z = 30; z < 44; z++) {
                place(level, origin.offset(x, -2, z), Blocks.STONE.defaultBlockState());
                place(level, origin.offset(x, -1, z), (x < 12 ? Blocks.POLISHED_DEEPSLATE : z < 37 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState());
            }
            for (int y = 0; y < 5; y++) {
                int i = (x / 3) + (y / 2) * 8;
                place(level, origin.offset(x, y, 43), y == 4 ? stuff[24 + x / 3].defaultBlockState() : stuff[i + (x % 3 == 2 ? 8 : 0)].defaultBlockState());
            }
        }
        // coloured glass the sun shines through, and a lamp under a roof
        for (int x = 14; x < 20; x++) {
            BlockState glass = (x < 16 ? Blocks.RED_STAINED_GLASS : x < 18 ? Blocks.LIME_STAINED_GLASS : Blocks.BLUE_STAINED_GLASS).defaultBlockState();
            for (int y = 0; y < 3; y++) {
                place(level, origin.offset(x, y, 33), glass);
            }
        }
        for (int x = 0; x < 6; x++) {
            for (int z = 36; z < 44; z++) {
                place(level, origin.offset(x, 5, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            place(level, origin.offset(0, 0, 36 + x), Blocks.OAK_FENCE.defaultBlockState());
        }
        place(level, origin.offset(2, 4, 40), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        ticks++;
        if (iceOnly() && ticks > 30) {
            iceTick(mc, server, uuid);
            return;
        }
        if (lab() && ticks > 30) {
            labTick(mc, server, uuid);
            return;
        }
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                ParticleSettings.forced = ParticleSettings.Level.DEFAULT;
                OtherSide.LOGGER.info("[pack demo] Other Side pack in use: {}, Iris error: {}", OtherSideShaderPack.inUse(), irisError());
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            // across the pond to the oak, the sun high behind the camera
            case 40 -> look(server, uuid, origin.offset(4, 3, 4), origin.offset(16, 1, 16));
            case 140 -> shot(mc, "pack_noon");
            // low over the water: the waves and the reflection of the oak
            case 141 -> look(server, uuid, origin.offset(8, 1, 8), origin.offset(17, 2, 17));
            case 200 -> shot(mc, "pack_water");
            // the stone wall up close (relief)
            case 201 -> look(server, uuid, origin.offset(19, 2, 5), origin.offset(22, 1, 5));
            case 260 -> shot(mc, "pack_wall");
            // into the morning sun (east) through the oak's leaves
            case 261 -> {
                command(server, "time set 0");
                look(server, uuid, origin.offset(9, 1, 16), origin.offset(40, 9, 16));
            }
            case 340 -> {
                OtherSide.LOGGER.info("[pack demo] Iris error: {}", irisError());
                shot(mc, "pack_sunrise");
            }
            case 341 -> {
                command(server, "time set 12300");
                look(server, uuid, origin.offset(20, 2, 12), origin.offset(-20, 4, 12));
            }
            case 420 -> shot(mc, "pack_sunset");
            case 421 -> {
                command(server, "time set 18000");
                // 1.64.0: a torch in the hand lights round the player
                command(server, "item replace entity @a weapon.mainhand with minecraft:torch");
                look(server, uuid, origin.offset(4, 3, 4), origin.offset(16, 1, 16));
            }
            case 480 -> shot(mc, "pack_night");
            case 481 -> {
                command(server, "time set 6000");
                command(server, "weather rain heavy 6000");
            }
            case 640 -> shot(mc, "pack_rain");
            // 1.64.0: low over the wet meadow: its puddles mirror the oak and the sky
            case 641 -> look(server, uuid, origin.offset(14, 3, 1), origin.offset(20, 0, 8));
            case 700 -> shot(mc, "pack_puddles");
            // 1.56.0: the grass's edge up close (no torn strip), Saf's server racks (whole), the clouds overhead
            case 701 -> {
                command(server, "weather clear");
                look(server, uuid, origin.offset(5, 0, -3), origin.offset(5, -1, 0));
            }
            case 760 -> shot(mc, "pack_grass");
            case 761 -> look(server, uuid, origin.offset(3, 1, 15), origin.offset(3, 1, 20));
            case 820 -> shot(mc, "pack_servers");
            case 821 -> look(server, uuid, origin.offset(12, 1, 12), origin.offset(40, 30, 40));
            case 900 -> shot(mc, "pack_clouds");
            // the lake: far across it (no dark spots), then under it
            case 901 -> look(server, uuid, origin.offset(26, 1, 15), origin.offset(56, -1, 15));
            case 960 -> shot(mc, "pack_lake");
            case 961 -> look(server, uuid, origin.offset(34, -3, 14), origin.offset(50, -4, 16));
            case 1040 -> shot(mc, "pack_underwater");
            case 1041 -> look(server, uuid, origin.offset(34, -2, 14), origin.offset(35, -5, 14));
            case 1100 -> shot(mc, "pack_underwater_down");
            // coloured lights by the wall at night
            case 1101 -> {
                command(server, "time set 18000");
                // 1.64.0: a soul torch in the hand: its light is blue
                command(server, "item replace entity @a weapon.mainhand with minecraft:soul_torch");
                look(server, uuid, origin.offset(16, 2, 6), origin.offset(21, 0, 6));
            }
            case 1200 -> shot(mc, "pack_lights");
            // 1.64.0: down at the ground away from the lamps, the soul torch's blue light round the player
            case 1201 -> look(server, uuid, origin.offset(4, 3, 4), origin.offset(5, 0, 6));
            case 1240 -> shot(mc, "pack_held_soul");
            case 1241 -> {
                command(server, "time set 6000");
                command(server, "item replace entity @a weapon.mainhand with minecraft:air");
                ParticleSettings.forced = null;
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            // the Void Castle's wheeling clouds in the pack's style
            case 1250 -> command(server, "execute in otherside:void_castle run tp @a 0 210 -260 0 -10");
            case 1400 -> shot(mc, "pack_castle");
            // 1.65.0: the Spirit Dimension's haunted ground, on a clean floor in the sky, at night
            case 1401 -> {
                command(server, "execute in otherside:spirit run fill 0 280 0 30 280 30 minecraft:grass_block");
                command(server, "execute in otherside:spirit run weather clear");
                command(server, "time set 18000");
                command(server, "execute in otherside:spirit run tp @a 15 284 34 180 30");
            }
            case 1540 -> shot(mc, "pack_spirit_ghosts");
            case 1600 -> shot(mc, "pack_spirit_ghosts_2");
            case 1601 -> {
                command(server, "execute in otherside:spirit run fill 0 280 0 30 280 30 minecraft:air");
                command(server, "time set 6000");
                command(server, "execute in minecraft:overworld run tp @a " + (int) startPos.x + " " + (int) startPos.y + " " + (int) startPos.z);
            }
            case 1640 -> {
                OtherSide.LOGGER.info("[pack demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void iceTick(Minecraft mc, MinecraftServer server, UUID uuid) {
        switch (ticks) {
            case 31 -> server.execute(() -> freezeLake(server.getPlayerList().getPlayer(uuid)));
            // across the frozen lake, as a player walking up to it sees it
            case 40 -> look(server, uuid, origin.offset(27, 2, 4), origin.offset(40, -1, 15));
            case 160 -> shot(mc, "pack_ice");
            // low and close over the hole's edge
            case 161 -> look(server, uuid, origin.offset(36, 1, 10), origin.offset(40, -1, 14));
            case 240 -> shot(mc, "pack_ice_hole");
            // straight down onto the ice
            case 241 -> look(server, uuid, origin.offset(46, 3, 20), origin.offset(46, -1, 21));
            case 320 -> shot(mc, "pack_ice_down");
            // water running off a stone block onto the ice: its thin sheet and its falling sides
            case 322 -> look(server, uuid, origin.offset(44, 2, 21), origin.offset(48, 0, 25));
            case 360 -> shot(mc, "pack_ice_fall");
            case 361 -> server.execute(() -> {
                restore(server.getPlayerList().getPlayer(uuid));
                toFrozenWater(server.getPlayerList().getPlayer(uuid));
                // it has rained a while (the ground is wet), as when the bug was seen
                server.overworld().setWeatherParameters(0, 6000, true, false);
            });
            // a real frozen river or ocean of the world, from four sides, at noon and then with the sun low
            case 420 -> shot(mc, "pack_ice_world_1");
            case 421 -> turn(server, uuid, 90.0F);
            case 470 -> shot(mc, "pack_ice_world_2");
            case 471 -> turn(server, uuid, 90.0F);
            case 520 -> shot(mc, "pack_ice_world_3");
            case 521 -> turn(server, uuid, 90.0F);
            case 570 -> shot(mc, "pack_ice_world_4");
            case 571 -> {
                command(server, "time set 11500");
                command(server, "weather clear");
            }
            case 640 -> shot(mc, "pack_ice_world_5");
            case 641 -> turn(server, uuid, 180.0F);
            case 690 -> shot(mc, "pack_ice_world_6");
            case 700 -> {
                OtherSide.LOGGER.info("[pack demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void turn(MinecraftServer server, UUID uuid, float by) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), player.getYRot() + by, player.getXRot());
            }
        });
    }

    /** Into the air over the nearest frozen river (or frozen ocean), looking down at the ice. */
    private static void toFrozenWater(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        var found = level.findClosestBiome3d(b -> b.is(net.minecraft.world.level.biome.Biomes.FROZEN_RIVER)
                || b.is(net.minecraft.world.level.biome.Biomes.FROZEN_OCEAN), player.blockPosition(), 6400, 32, 64);
        if (found == null) {
            OtherSide.LOGGER.info("[pack demo] no frozen water found");
            return;
        }
        BlockPos at = found.getFirst();
        level.getChunk(at);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
        OtherSide.LOGGER.info("[pack demo] frozen water at {} {} {}: {}", at.getX(), y, at.getZ(), level.getBlockState(new BlockPos(at.getX(), y - 1, at.getZ())));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, at.getX() + 0.5D, y + 5.0D, at.getZ() + 0.5D, 0.0F, 35.0F);
    }

    /** The lake's top layer turned to ice, but for a hole near the middle. */
    private static void freezeLake(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (int x = 26; x <= 55; x++) {
            for (int z = 0; z <= 29; z++) {
                double dx = x - 40.5;
                double dz = z - 14.5;
                if (dx * dx + dz * dz > 10.0) {
                    place(level, origin.offset(x, -1, z), Blocks.ICE.defaultBlockState());
                }
            }
        }
        for (int y = 0; y <= 1; y++) {
            place(level, origin.offset(48, y, 25), Blocks.STONE_BRICKS.defaultBlockState());
        }
        place(level, origin.offset(48, 2, 25), Blocks.WATER.defaultBlockState());
    }

    /** Iris's last error loading the pack (empty: none). */
    private static String irisError() {
        try {
            Object error = Class.forName("net.irisshaders.iris.Iris").getMethod("getStoredError").invoke(null);
            return String.valueOf(error);
        } catch (ReflectiveOperationException | LinkageError e) {
            return "no Iris";
        }
    }

    private static void command(MinecraftServer server, String command) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), command));
    }

    private static void look(MinecraftServer server, UUID uuid, BlockPos eyeAt, BlockPos target) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                return;
            }
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            Vec3 eye = Vec3.atCenterOf(eyeAt);
            Vec3 to = Vec3.atCenterOf(target).subtract(eye);
            player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                    (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[pack demo] {}", msg.getString()));
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
        PLACED.add(pos.immutable());
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        level.setWeatherParameters(6000, 0, false, false);
        startPos = player.position();
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        origin = BlockPos.containing(player.getX() - SIZE / 2.0D, Math.max(player.getY() + 24.0D, 140.0D), player.getZ() - SIZE / 2.0D);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                boolean pond = x >= 8 && x <= 15 && z >= 8 && z <= 14 && !(x == 8 && z == 8) && !(x == 15 && z == 14);
                place(level, origin.offset(x, -3, z), Blocks.DIRT.defaultBlockState());
                if (pond) {
                    place(level, origin.offset(x, -2, z), Blocks.SAND.defaultBlockState());
                    place(level, origin.offset(x, -1, z), Blocks.WATER.defaultBlockState());
                } else {
                    place(level, origin.offset(x, -2, z), Blocks.DIRT.defaultBlockState());
                    place(level, origin.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
                    long h = (x * 73856093L) ^ (z * 19349663L);
                    int r = (int) Math.floorMod(h, 11);
                    if (r < 3) {
                        place(level, origin.offset(x, 0, z), Blocks.SHORT_GRASS.defaultBlockState());
                    } else if (r == 3) {
                        place(level, origin.offset(x, 0, z), Blocks.POPPY.defaultBlockState());
                    } else if (r == 4) {
                        place(level, origin.offset(x, 0, z), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                        place(level, origin.offset(x, 1, z), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                    }
                }
            }
        }
        // an oak beyond the pond
        BlockPos trunk = origin.offset(17, 0, 17);
        for (int y = 0; y < 6; y++) {
            place(level, trunk.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                for (int y = 4; y <= 7; y++) {
                    int r = Math.abs(x) + Math.abs(z) + Math.max(0, y - 5) * 2;
                    if (r <= 4 && (x != 0 || z != 0 || y >= 6)) {
                        place(level, trunk.offset(x, y, z), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                    }
                }
            }
        }
        // a stone wall with a torch
        for (int z = 2; z <= 9; z++) {
            for (int y = 0; y <= 2; y++) {
                BlockState stone = (z + y) % 3 == 0 ? Blocks.COBBLESTONE.defaultBlockState()
                        : (z * 7 + y) % 5 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                place(level, origin.offset(22, y, z), stone);
            }
        }
        place(level, origin.offset(21, 2, 5), Blocks.WALL_TORCH.defaultBlockState()
                .setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, net.minecraft.core.Direction.WEST));
        place(level, origin.offset(5, 0, 18), Blocks.LANTERN.defaultBlockState());
        // 1.56.0: lights of colours by the wall (the plants before it cleared)
        for (int x = 15; x <= 21; x++) {
            for (int z = 1; z <= 10; z++) {
                place(level, origin.offset(x, 0, z), Blocks.AIR.defaultBlockState());
                place(level, origin.offset(x, 1, z), Blocks.AIR.defaultBlockState());
            }
        }
        place(level, origin.offset(20, 0, 3), Blocks.SOUL_LANTERN.defaultBlockState());
        place(level, origin.offset(20, 0, 5), Blocks.REDSTONE_TORCH.defaultBlockState());
        place(level, origin.offset(20, 0, 7), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        place(level, origin.offset(21, 0, 9), Blocks.SEA_LANTERN.defaultBlockState());
        // Saf's server racks
        for (int x = 2; x <= 4; x++) {
            for (int y = 0; y <= 1; y++) {
                place(level, origin.offset(x, y, 20), OtherSide.SERVER.get().defaultBlockState());
            }
        }
        // a lake east of the meadow, four deep, walled in stone
        for (int x = 25; x <= 56; x++) {
            for (int z = -1; z <= 30; z++) {
                boolean rim = x == 25 || x == 56 || z == -1 || z == 30;
                place(level, origin.offset(x, -5, z), rim ? Blocks.STONE.defaultBlockState() : Blocks.SAND.defaultBlockState());
                for (int y = -4; y <= -1; y++) {
                    place(level, origin.offset(x, y, z), rim ? Blocks.STONE.defaultBlockState()
                            : (y == -4 && (x * 7 + z * 3) % 11 == 0) ? Blocks.SEAGRASS.defaultBlockState() : Blocks.WATER.defaultBlockState());
                }
            }
        }
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, player.getYRot(), player.getXRot());
    }
}
