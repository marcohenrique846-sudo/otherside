package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.SafChat;
import com.marco.otherside.entity.SafEntity;
import com.marco.otherside.worldgen.LevelledJigsawStructure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=saf}): places Saf's castle (and its basement) ahead
 * of the player and screenshots it: the front with the glass door shut and open, Saf waking and greeting, the
 * conversation (a calm line and her evil grin about the basement), the server rooms, the stairs down, the round
 * arena, then the fight: her taunt with the shutters shut, a laser, an overloaded rack and her dazed, and her shut
 * down with the processor on the floor ({@code run/screenshots/saf_*.png}). Then quits.
 */
public final class SafDemo {

    private static int ticks;
    private static BlockPos origin;

    private SafDemo() {
    }

    public static boolean enabled() {
        return "saf".equals(System.getProperty("otherside.cutsceneDemo", "")) || world();
    }

    /** {@code -PcutsceneDemo=saf_world}: finds a castle the world generated instead, checks it and screenshots it. */
    private static boolean world() {
        return "saf_world".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    private static BlockPos found;

    private static void worldTick(Minecraft mc, MinecraftServer server, UUID uuid) {
        switch (ticks) {
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = player.serverLevel();
                var castle = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(SafEntity.CASTLE);
                var pair = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(castle),
                        player.blockPosition(), 100, false);
                if (pair == null) {
                    OtherSide.LOGGER.info("[saf demo] no castle found");
                    return;
                }
                found = pair.getFirst();
                OtherSide.LOGGER.info("[saf demo] castle near {}", found);
                level.setDayTime(6000L);
                player.setGameMode(GameType.SPECTATOR);
                player.teleportTo(level, found.getX() + 0.5D, 200.0D, found.getZ() + 0.5D, 0.0F, 90.0F);
            });
            case 300 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = player.serverLevel();
                if (found == null) {
                    return;
                }
                var castle = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(SafEntity.CASTLE);
                var start = level.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found), castle.value(), level.getChunk(found));
                if (start == null || !start.isValid()) {
                    OtherSide.LOGGER.info("[saf demo] no start at {}", found);
                    return;
                }
                var piece = (net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece) start.getPieces().get(0);
                BoundingBox box = piece.getBoundingBox();
                origin = piece.getPosition();
                var safs = level.getEntitiesOfClass(SafEntity.class, net.minecraft.world.phys.AABB.of(box).inflate(2.0D));
                OtherSide.LOGGER.info("[saf demo] piece {} rotation {} box {}; saf {}", origin, piece.getRotation(), box, safs.size());
                // the basement: count air and stairs in the arena's middle column and where the stairs reach the floor
                BlockPos mid = origin.offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(1, -20, 2), net.minecraft.world.level.block.Mirror.NONE, piece.getRotation(), BlockPos.ZERO));
                BlockPos step = origin.offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(33, -10, 30), net.minecraft.world.level.block.Mirror.NONE, piece.getRotation(), BlockPos.ZERO));
                BlockPos floor = origin.offset(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(1, -37, 2), net.minecraft.world.level.block.Mirror.NONE, piece.getRotation(), BlockPos.ZERO));
                OtherSide.LOGGER.info("[saf demo] arena middle {} = {}, step {} = {}, floor {} = {}", mid, level.getBlockState(mid), step, level.getBlockState(step), floor, level.getBlockState(floor));
                player.setGameMode(GameType.SPECTATOR);
                Vec3 c = Vec3.atCenterOf(mid);
                player.teleportTo(level, c.x, c.y, c.z, player.getYRot(), 20.0F);
            });
            case 340 -> shot(mc, "saf_world_arena");
            case 345 -> server.execute(() -> {
                if (origin == null) {
                    return;
                }
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Vec3 top = Vec3.atCenterOf(found).add(0.0D, 45.0D, 0.0D);
                player.teleportTo(player.serverLevel(), top.x - 30.0D, top.y, top.z - 30.0D, -45.0F, 40.0F);
            });
            case 420 -> shot(mc, "saf_world_above");
            case 430 -> {
                OtherSide.LOGGER.info("[saf demo] done");
                mc.stop();
            }
            default -> {
            }
        }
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
        if (world()) {
            worldTick(mc, server, uuid);
            return;
        }
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> place(server.getPlayerList().getPlayer(uuid)));
            // outside, facing the door from 9 blocks
            case 40 -> server.execute(() -> look(server, uuid, at(-9.0D, 1.0D, 23.0D), at(0.0D, 3.0D, 23.0D)));
            case 70 -> shot(mc, "saf_outside");
            case 75 -> server.execute(() -> look(server, uuid, at(-2.2D, 1.0D, 23.0D), at(4.0D, 2.6D, 23.0D)));
            case 90 -> shot(mc, "saf_door_open");
            // inside, facing Saf: she wakes and greets
            case 95 -> server.execute(() -> look(server, uuid, at(9.0D, 1.0D, 23.0D), at(21.0D, 3.0D, 23.0D)));
            case 112 -> shot(mc, "saf_booting");
            case 190 -> shot(mc, "saf_greeting");
            case 200 -> mc.level.getEntitiesOfClass(SafEntity.class, mc.player.getBoundingBox().inflate(40.0D)).stream().findFirst().ifPresent(SafChat::open);
            case 240 -> shot(mc, "saf_chat");
            case 245 -> {
                mc.setScreen(null);
                mc.level.getEntitiesOfClass(SafEntity.class, mc.player.getBoundingBox().inflate(40.0D)).stream().findFirst().ifPresent(saf -> {
                    SafChat.open(saf);
                    com.marco.otherside.client.SafChatScreen.demoGo("basement");
                });
            }
            case 300 -> shot(mc, "saf_chat_scary");
            case 305 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                server.execute(() -> look(server, uuid, at(23.0D, 1.0D, 10.5D), at(33.0D, 2.5D, 6.0D)));
            }
            case 330 -> shot(mc, "saf_servers");
            case 335 -> server.execute(() -> look(server, uuid, at(17.0D, 1.0D, 20.0D), at(14.0D, 2.0D, 26.0D)));
            case 355 -> shot(mc, "saf_monitors");
            case 360 -> server.execute(() -> look(server, uuid, at(34.0D, 1.0D, 43.5D), at(34.0D, -3.0D, 37.0D)));
            case 385 -> shot(mc, "saf_hole");
            // the arena from the doorway (the bridge straight to the middle), then from over the lava
            case 390 -> server.execute(() -> look(server, uuid, arena(32.0D, 0.0D, 0.0D), arena(0.0D, 4.0D, 0.0D)));
            case 415 -> shot(mc, "saf_arena");
            case 420 -> server.execute(() -> look(server, uuid, arena(0.0D, 7.0D, 18.0D), arena(0.0D, 0.0D, -8.0D)));
            case 445 -> shot(mc, "saf_arena_floor");
            // the fight: onto the platform (unhurtable, but not in creative, so she fights)
            case 449 -> mc.options.hideGui = false;
            case 450 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().invulnerable = true;
                player.onUpdateAbilities();
                core(server).ifPresent(core -> core.setQuiet(true));
                look(server, uuid, arena(14.0D, 0.0D, 0.0D), arena(0.0D, 12.0D, 0.0D));
            });
            case 530 -> shot(mc, "saf_boss_start");
            // the bridge falls in
            case 536 -> server.execute(() -> look(server, uuid, arena(18.0D, 0.0D, 0.0D), arena(24.0D, -1.0D, 0.0D)));
            case 552 -> shot(mc, "saf_boss_bridge");
            // the beam sweeping the floor
            case 560 -> server.execute(() -> core(server).ifPresent(core -> {
                core.startSweep((ServerLevel) core.level());
                look(server, uuid, arena(15.0D, 1.0D, 13.0D), arena(0.0D, 0.5D, 0.0D));
            }));
            case 605 -> shot(mc, "saf_boss_sweep");
            // the ring of fire
            case 680 -> server.execute(() -> core(server).ifPresent(core -> {
                core.startPulse((ServerLevel) core.level());
                look(server, uuid, arena(0.0D, 0.0D, -16.0D), arena(0.0D, 0.5D, 0.0D));
            }));
            case 712 -> shot(mc, "saf_boss_pulse");
            // her arms: a fist smashed into the floor (aimed at a spot, not at the camera)
            case 720 -> server.execute(() -> core(server).ifPresent(core -> {
                core.setDemoAim(arena(-6.0D, 0.0D, 6.0D));
                core.startSmash((ServerLevel) core.level());
                look(server, uuid, arena(10.0D, 0.0D, 12.0D), arena(-6.0D, 4.0D, 6.0D));
            }));
            case 746 -> shot(mc, "saf_boss_smash_windup");
            case 775 -> shot(mc, "saf_boss_smash");
            // the clap
            case 800 -> server.execute(() -> core(server).ifPresent(core -> {
                core.setDemoAim(arena(-6.0D, 0.0D, -6.0D));
                core.startClap((ServerLevel) core.level());
                look(server, uuid, arena(9.0D, 0.0D, -14.0D), arena(-6.0D, 1.5D, -6.0D));
            }));
            case 826 -> shot(mc, "saf_boss_clap_open");
            case 838 -> shot(mc, "saf_boss_clap");
            // the grab, lunging at a spot
            case 860 -> server.execute(() -> core(server).ifPresent(core -> {
                core.setDemoAim(arena(7.0D, 0.0D, -9.0D));
                core.startGrab((ServerLevel) core.level());
                look(server, uuid, arena(14.0D, 0.0D, 4.0D), arena(3.0D, 3.0D, -5.0D));
            }));
            case 874 -> shot(mc, "saf_boss_grab_windup");
            case 884 -> shot(mc, "saf_boss_grab");
            // her lasers drop the shields: one marked next to a rack
            case 920 -> server.execute(() -> core(server).ifPresent(core -> {
                core.setDemoAim(null);
                core.fireAt((ServerLevel) core.level(), arena(9.0D, 0.0D, 9.0D));
                look(server, uuid, arena(17.0D, 0.0D, -6.0D), arena(9.0D, 2.0D, 9.0D));
            }));
            case 938 -> shot(mc, "saf_boss_shields_down");
            // dazed: down on the floor, her arms dropped beside her
            case 975 -> server.execute(() -> look(server, uuid, arena(9.0D, 0.0D, -2.0D), arena(0.0D, 1.5D, 0.0D)));
            case 985 -> shot(mc, "saf_boss_stunned");
            // a plain sword blow (Minecraft's own damage, no bar)
            case 990 -> server.execute(() -> core(server).ifPresent(core -> {
                look(server, uuid, arena(3.5D, 0.0D, 0.0D), arena(0.0D, 2.0D, 0.0D));
                core.hurt(server.overworld().damageSources().playerAttack(server.getPlayerList().getPlayer(uuid)), 7.0F);
            }));
            case 993 -> shot(mc, "saf_boss_hit");
            case 1010 -> server.execute(() -> core(server).ifPresent(core ->
                    core.hurt(server.overworld().damageSources().playerAttack(server.getPlayerList().getPlayer(uuid)), 1000.0F)));
            case 1090 -> shot(mc, "saf_boss_dead");
            case 1100 -> {
                OtherSide.LOGGER.info("[saf demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** The castle, its basement under it, on the ground ahead of the player (castle's x toward the player's left). */
    private static void place(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        level.setWeatherParameters(6000, 0, false, false);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 ahead = player.position().add(20.0D, 0.0D, 0.0D);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(ahead.x), Mth.floor(ahead.z));
        origin = BlockPos.containing(ahead.x, y - 1, ahead.z - 23.0D);
        var castle = level.getStructureManager().get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_castle"));
        var basement = level.getStructureManager().get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_castle_basement"));
        level.getEntities(OtherSide.SAF.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
        level.getEntities(OtherSide.SAF_CORE.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
        castle.ifPresent(t -> t.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2));
        basement.ifPresent(t -> LevelledJigsawStructure.placeBasement(level, t, origin, Rotation.NONE, 40,
                new BlockPos(30, 0, 29), BoundingBox.infinite(), level.random));
        // clear what grows over the roof and in front of the door
        BlockPos.betweenClosed(origin.offset(-12, 1, 15), origin.offset(-1, 8, 31)).forEach(p -> level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2));
    }

    private static java.util.Optional<com.marco.otherside.entity.SafCoreEntity> core(MinecraftServer server) {
        return server.overworld().getEntitiesOfClass(com.marco.otherside.entity.SafCoreEntity.class,
                new net.minecraft.world.phys.AABB(origin).inflate(64.0D)).stream().findFirst();
    }

    private static Vec3 at(double x, double y, double z) {
        return Vec3.atLowerCornerOf(origin).add(x, y, z);
    }

    /** A spot in the arena: from the middle of its floor (castle 1, -36, 2). */
    private static Vec3 arena(double x, double y, double z) {
        return at(1.5D + x, -36.0D + y, 2.5D + z);
    }

    /** Puts the player at {@code eye - 1.62} looking at {@code target}. */
    private static void look(MinecraftServer server, UUID uuid, Vec3 feet, Vec3 target) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player == null) {
            return;
        }
        Vec3 to = target.subtract(feet.add(0.0D, player.getEyeHeight(), 0.0D));
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), feet.x, feet.y, feet.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[saf demo] {}", msg.getString()));
    }
}
