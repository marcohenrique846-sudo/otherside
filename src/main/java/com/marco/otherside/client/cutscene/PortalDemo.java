package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.GuardianTemple;
import com.marco.otherside.world.SpiritDimension;
import com.marco.otherside.world.SpiritWeather;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=portal}): places the Portal Guardian's temple ahead
 * of the player, opens its gate with the key (1.65.0: slowly, its cutscene shot as the light gathers, as the portal spreads
 * and at the flash; closed / open shots), steps through into the Spirit Dimension, puts a
 * few mobs ahead (cyan ghosts there), raises rain and the Soul Force there with {@code /weather} (shots of both) and looks down at the roots twice, three seconds apart (their slow
 * animation). Screenshots {@code run/screenshots/portal_*.png}; then goes home, removes the temple and quits.
 */
public final class PortalDemo {

    private static int ticks;
    private static int arrivedAt = -1;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos temple;
    private static final java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> ORIGINAL = new java.util.HashMap<>();

    private PortalDemo() {
    }

    public static boolean enabled() {
        return "portal".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        ticks++;
        if (ticks <= 210) {
            switch (ticks) {
                case 20 -> {
                    mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                    mc.options.hideGui = true;
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                }
                case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
                case 80 -> shot(mc, "portal_closed");
                case 82 -> server.execute(() -> GuardianTemple.openPortalSlowly(server.overworld(),
                        temple.offset(GuardianTemple.ARENA_X, GuardianTemple.PORTAL_BOTTOM - 1, GuardianTemple.PORTAL_Z)));
                case 102 -> shot(mc, "portal_opening_charge");
                case 132 -> shot(mc, "portal_opening_spread");
                case 163 -> shot(mc, "portal_opening_flash");
                case 200 -> shot(mc, "portal_open");
                case 202 -> server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.teleportTo(temple.getX() + GuardianTemple.ARENA_X + 0.5D, temple.getY() + GuardianTemple.PORTAL_BOTTOM,
                                temple.getZ() + GuardianTemple.PORTAL_Z + 0.5D);
                        SpiritDimension.travelByPortal(player);
                    }
                });
                default -> {
                }
            }
            return;
        }
        if (arrivedAt < 0) {
            if (mc.level.dimension() == SpiritDimension.SPIRIT && mc.screen == null) {
                arrivedAt = ticks;
            } else if (ticks > 1400) {
                OtherSide.LOGGER.error("[portal demo] never arrived");
                mc.stop();
            }
            return;
        }
        int since = ticks - arrivedAt;
        switch (since) {
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    // the mobs ahead, every one a cyan ghost there
                    Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
                    Vec3 side = new Vec3(-look.z, 0.0D, look.x);
                    var types = java.util.List.of(net.minecraft.world.entity.EntityType.VILLAGER, net.minecraft.world.entity.EntityType.HUSK,
                            OtherSide.BUTTERFLY.get(), net.minecraft.world.entity.EntityType.IRON_GOLEM);
                    for (int i = 0; i < types.size(); i++) {
                        Vec3 at = player.position().add(look.scale(5.0D)).add(side.scale((i - 1.5D) * 2.0D));
                        var mob = types.get(i).create(player.serverLevel());
                        if (mob instanceof net.minecraft.world.entity.Mob m) {
                            m.moveTo(at.x, player.getY(), at.z, player.getYRot() + 180.0F, 0.0F);
                            m.setNoAi(true);
                            m.setPersistenceRequired();
                            m.addTag("portal_demo");
                            player.serverLevel().addFreshEntity(m);
                        }
                    }
                    // the weather by command, as a player would
                    var source = player.createCommandSourceStack().withPermission(2);
                    server.getCommands().performPrefixedCommand(source, "weather rain");
                    server.getCommands().performPrefixedCommand(source, "weather soul_force 2400");
                }
            });
            case 50 -> shot(mc, "portal_arrival_spirit");
            case 60 -> server.execute(() -> {
                ServerLevel spirit = server.getLevel(SpiritDimension.SPIRIT);
                if (spirit != null) {
                    // a mob of the Spirit Dimension leaves a Soul; the twin temple has no Guardian
                    spirit.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.monster.Husk.class),
                            m -> m.getTags().contains("portal_demo")).forEach(m -> m.hurt(spirit.damageSources().genericKill(), 1000.0F));
                }
            });
            case 90 -> server.execute(() -> {
                ServerLevel spirit = server.getLevel(SpiritDimension.SPIRIT);
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (spirit != null && player != null) {
                    int souls = spirit.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(16.0D),
                            e -> e.getItem().is(OtherSide.SOUL.get())).stream().mapToInt(e -> e.getItem().getCount()).sum();
                    int guardians = spirit.getEntitiesOfClass(com.marco.otherside.entity.StoneSentinelEntity.class, player.getBoundingBox().inflate(64.0D)).size();
                    OtherSide.LOGGER.info("[portal demo] souls dropped: {}, guardians in the Spirit temple: {}", souls, guardians);
                }
            });
            case 200 -> shot(mc, "portal_ghosts_rain");
            case 300 -> shot(mc, "portal_soul_force_1");
            case 320 -> shot(mc, "portal_soul_force_2");
            case 322 -> mc.player.setXRot(60.0F);
            case 340 -> shot(mc, "portal_roots_1");
            case 400 -> shot(mc, "portal_roots_2");
            case 402 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 500 -> {
                OtherSide.LOGGER.info("[portal demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[portal demo] {}", msg.getString()));
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        level.setWeatherParameters(6000, 0, false, false);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) player.getX(), (int) player.getZ() - 22);
        // 1.65.0: the round arena, its floor on the ground, the player on the gate's platform
        temple = BlockPos.containing(player.getX() - GuardianTemple.ARENA_X, ground - 1 - GuardianTemple.FLOOR_Y, player.getZ() - 34.0D);
        ORIGINAL.clear();
        for (BlockPos pos : BlockPos.betweenClosed(temple, temple.offset(GuardianTemple.SIZE_X - 1, GuardianTemple.SIZE_Y - 1, GuardianTemple.SIZE_Z - 1))) {
            ORIGINAL.put(pos.immutable(), level.getBlockState(pos));
        }
        level.getStructureManager().get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sentinel_temple")).ifPresent(t -> {
            t.placeInWorld(level, temple, temple, new StructurePlaceSettings(), level.random, 2);
        });
        // no Guardian for this one
        level.getEntitiesOfClass(com.marco.otherside.entity.StoneSentinelEntity.class, new net.minecraft.world.phys.AABB(temple).inflate(40.0D))
                .forEach(net.minecraft.world.entity.Entity::discard);
        player.teleportTo(level, temple.getX() + GuardianTemple.ARENA_X + 3.5D, temple.getY() + GuardianTemple.FLOOR_Y + 1.0D,
                temple.getZ() + GuardianTemple.PORTAL_Z + 9.5D, 165.0F, -6.0F);
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel overworld = player.server.overworld();
        ORIGINAL.forEach((pos, state) -> overworld.setBlock(pos, state, 2 | 16));
        ORIGINAL.clear();
        ServerLevel spirit = player.server.getLevel(SpiritDimension.SPIRIT);
        if (spirit != null) {
            spirit.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class),
                    m -> m.getTags().contains("portal_demo")).forEach(net.minecraft.world.entity.Entity::discard);
            SpiritWeather.setExact(spirit, 6000, 0, false, false);
            SpiritWeather.calm(spirit);
        }
        player.teleportTo(overworld, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        player.setGameMode(previousMode);
        OtherSide.LOGGER.info("[portal demo] restored");
    }
}
