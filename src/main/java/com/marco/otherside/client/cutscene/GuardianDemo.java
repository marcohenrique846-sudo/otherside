package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.StoneSentinelEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=guardian}): on a barrier platform in the sky, a
 * Stone Sentinel (the Portal Guardian model) close up: waking, guard, shield bash, slam, spikes and tired from the
 * front, guard from the side, walking toward the player, then the Guardian Shield in the player's hand (held and
 * blocking). Screenshots {@code run/screenshots/guardian_*.png}; then removes everything and gives the player back
 * their hand, game mode and place, and quits.
 */
public final class GuardianDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousHand = ItemStack.EMPTY;
    private static BlockPos platform;
    private static StoneSentinelEntity guardian;
    private static Husk dummy;
    private static net.minecraft.world.entity.Mob rat;

    private GuardianDemo() {
    }

    public static boolean enabled() {
        return "guardian".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 34 -> shot(mc, "guardian_statue");
            case 36 -> server.execute(() -> guardian.wakeUp(dummy));
            case 56 -> shot(mc, "guardian_waking");
            case 90 -> shot(mc, "guardian_guard");
            case 92 -> force(server, StoneSentinelEntity.STATE_BASH);
            case 98 -> shot(mc, "guardian_bash_windup");
            case 102 -> shot(mc, "guardian_bash_hit");
            case 130 -> force(server, StoneSentinelEntity.STATE_SLAM);
            case 144 -> shot(mc, "guardian_slam_raised");
            case 151 -> shot(mc, "guardian_slam_hit");
            case 175 -> force(server, StoneSentinelEntity.STATE_SPIKES);
            case 190 -> shot(mc, "guardian_spikes");
            case 210 -> server.execute(() -> guardian.stagger(StoneSentinelEntity.TIRED_TICKS));
            case 230 -> shot(mc, "guardian_tired");
            case 300 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), 90.0F, 7.0D));
            case 310 -> shot(mc, "guardian_side");
            case 312 -> server.execute(() -> {
                // Survival again: the Guardian comes for the player, walking
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    dummy.discard();
                    player.setGameMode(GameType.SURVIVAL);
                    guardian.setTarget(player);
                    view(player, 90.0F, 12.0D);
                }
            });
            case 326 -> shot(mc, "guardian_walk_0");
            case 330 -> shot(mc, "guardian_walk_1");
            case 334 -> shot(mc, "guardian_walk_2");
            case 340 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                guardian.discard();
                if (player != null) {
                    player.setGameMode(GameType.CREATIVE);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.SENTINEL_SHIELD.get()));
                }
            });
            case 346 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            }
            case 352 -> shot(mc, "guardian_shield_held");
            case 354 -> net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), true); // holds right-click: blocks
            case 362 -> shot(mc, "guardian_shield_blocking");
            case 364 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 372 -> shot(mc, "guardian_shield_blocking_third");
            case 374 -> {
                net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), false);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
                server.execute(() -> rat(server.getPlayerList().getPlayer(uuid)));
            }
            case 384 -> shot(mc, "guardian_rat_front");
            case 386 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), 50.0F, 2.2D, rat));
            case 392 -> shot(mc, "guardian_rat_side");
            case 394 -> server.execute(() -> {
                rat.discard();
                restore(server.getPlayerList().getPlayer(uuid));
            });
            case 415 -> {
                OtherSide.LOGGER.info("[guardian demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void force(MinecraftServer server, int state) {
        server.execute(() -> guardian.forceState(state, dummy));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[guardian demo] {}", msg.getString()));
    }

    /** Puts the player {@code distance} blocks from the Guardian, at {@code angle} degrees round from its front, facing it. */
    private static void view(ServerPlayer player, float angle, double distance) {
        view(player, angle, distance, guardian);
    }

    private static void view(ServerPlayer player, float angle, double distance, net.minecraft.world.entity.Entity subject) {
        if (player == null) {
            return;
        }
        Vec3 c = subject.position();
        Vec3 dir = Vec3.directionFromRotation(0.0F, subject.getYRot() + angle);
        Vec3 at = c.add(dir.scale(distance));
        float yaw = (float) (Mth.atan2(c.z - at.z, c.x - at.x) * Mth.RAD_TO_DEG) - 90.0F;
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, yaw, subject == guardian ? 8.0F : 35.0F);
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        previousHand = player.getMainHandItem().copy();
        player.setGameMode(GameType.CREATIVE); // not a target until the walk
        platform = BlockPos.containing(player.getX(), Math.min(player.getY() + 60.0D, 250.0D), player.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-14, 0, -14), platform.offset(14, 0, 14))) {
            level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), 2);
        }
        guardian = OtherSide.STONE_SENTINEL.get().create(level);
        guardian.moveTo(platform.getX() + 0.5D, platform.getY() + 1.0D, platform.getZ() + 0.5D, 180.0F, 0.0F);
        guardian.setYHeadRot(180.0F);
        guardian.setYBodyRot(180.0F);
        guardian.setPersistenceRequired();
        level.addFreshEntity(guardian);
        // a target standing by the player (it never moves) for the attacks
        dummy = EntityType.HUSK.create(level);
        dummy.moveTo(platform.getX() + 3.5D, platform.getY() + 1.0D, platform.getZ() - 4.5D, 0.0F, 0.0F); // off the camera's line
        dummy.setNoAi(true);
        dummy.setInvulnerable(true);
        dummy.setSilent(true);
        level.addFreshEntity(dummy);
        view(player, 0.0F, 10.0D);
    }

    /** A Flesh Rat close up (its ears), standing still in front of the player. */
    private static void rat(ServerPlayer player) {
        if (player == null) {
            return;
        }
        rat = OtherSide.FLESH_RAT.get().create(player.serverLevel());
        rat.moveTo(platform.getX() + 0.5D, platform.getY() + 1.0D, platform.getZ() + 0.5D, 0.0F, 0.0F);
        rat.setYHeadRot(0.0F);
        rat.setYBodyRot(0.0F);
        rat.setNoAi(true);
        rat.setInvulnerable(true);
        player.serverLevel().addFreshEntity(rat);
        view(player, 0.0F, 2.2D, rat);
    }

    private static void restore(ServerPlayer player) {
        if (guardian != null) {
            guardian.discard();
        }
        if (dummy != null) {
            dummy.discard();
        }
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-14, 0, -14), platform.offset(14, 0, 14))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, previousHand);
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[guardian demo] restored");
    }
}
