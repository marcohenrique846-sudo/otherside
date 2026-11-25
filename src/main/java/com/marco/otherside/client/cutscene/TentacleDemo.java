package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=tentacles}): on a grass floor up in the sky, casts
 * Arcane Tentacles at a vindicator (the hold, from behind and from the side; the slam), the lash at another, and the Magic
 * Lasso at a pig, screenshotting each ({@code run/screenshots/tentacle_*.png}, {@code lasso_*.png}). Then quits.
 */
public final class TentacleDemo {

    private static int ticks;
    private static Mob zombie;
    private static Mob other;
    private static Mob pig;

    private TentacleDemo() {
    }

    public static boolean enabled() {
        return "tentacles".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
            }
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                player.setGameMode(GameType.CREATIVE);
                int y = 150;
                BlockPos base = new BlockPos(player.getBlockX(), y, player.getBlockZ());
                for (int dx = -24; dx <= 24; dx++) {
                    for (int dz = -24; dz <= 24; dz++) {
                        level.setBlock(base.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                        for (int dy = 0; dy < 16; dy++) {
                            level.setBlock(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
                player.teleportTo(level, base.getX() + 0.5D, y, base.getZ() + 0.5D, 0.0F, 0.0F);
                // the mobs left from an earlier run go first
                level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(base).inflate(40.0D), m -> true)
                        .forEach(net.minecraft.world.entity.Entity::discard);
                zombie = spawn(level, EntityType.VINDICATOR, base.offset(0, 0, 6));
                other = spawn(level, EntityType.HUSK, base.offset(5, 0, 6));
                pig = spawn(level, EntityType.PIG, base.offset(-6, 0, 12));
                Magic.unlock(player);
                MagicData data = Magic.of(player);
                data.setPracticeLevel(40);
                data.setManaRaising(1000);
                data.setLevel(Spell.TENTACLE, 3);
                data.setLevel(Spell.LASSO, 3);
                data.select(Spell.TENTACLE);
                data.setNoCooldown(true);
                player.setGameMode(GameType.SURVIVAL);
                player.setInvulnerable(true);
                // nothing on the back (a worn wing would hide the spells from behind)
                com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.BACK,
                        net.minecraft.world.item.ItemStack.EMPTY);
                Magic.sync(player);
                aim(player, zombie, 180.0F, 6.0D);
            });
            case 40 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 50 -> server.execute(() -> Magic.cast(server.getPlayerList().getPlayer(uuid)));
            case 53 -> shot(mc, "tentacle_rising");
            case 64 -> shot(mc, "tentacle_hold");
            case 66 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> look(server.getPlayerList().getPlayer(uuid), zombie, 100.0F, 5.0D));
            }
            case 76 -> shot(mc, "tentacle_hold_side");
            case 80 -> server.execute(() -> Magic.cast(server.getPlayerList().getPlayer(uuid)));
            case 85 -> shot(mc, "tentacle_slam_up");
            case 89 -> shot(mc, "tentacle_slam_down");
            case 100 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                aim(player, other, 130.0F, 7.0D);
                player.setShiftKeyDown(true);
            });
            case 104 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Magic.cast(player);
                player.setShiftKeyDown(false);
            });
            case 108 -> shot(mc, "tentacle_lash_windup");
            case 111 -> shot(mc, "tentacle_lash");
            case 130 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Magic.of(player).select(Spell.LASSO);
                pig.setNoAi(false); // a mob without a mind does not move, not even when dragged
                Magic.sync(player);
                aim(player, pig, 0.0F, 11.0D);
            });
            case 132 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 170 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 140 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                boolean cast = Magic.cast(player);
                OtherSide.LOGGER.info("[tentacles demo] lasso cast {} on {} at {} from {}", cast, com.marco.otherside.magic.Lasso.target(player),
                        pig.position(), player.position());
            });
            case 144 -> shot(mc, "lasso_throw");
            case 151 -> shot(mc, "lasso_caught");
            case 156 -> shot(mc, "lasso_pull");
            case 200 -> shot(mc, "lasso_tied");
            case 215 -> {
                OtherSide.LOGGER.info("[tentacles demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static Mob spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.create(level);
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 180.0F, 0.0F);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    /** Puts {@code player} {@code distance} blocks from {@code target}, {@code angle} degrees round from its front, looking at it. */
    private static void aim(ServerPlayer player, Mob target, float angle, double distance) {
        look(player, target, angle, distance);
    }

    private static void look(ServerPlayer player, Mob target, float angle, double distance) {
        if (player == null || target == null) {
            return;
        }
        Vec3 dir = Vec3.directionFromRotation(0.0F, 180.0F + angle); // from the world's axes, not the creature's turn
        Vec3 feet = target.position().add(dir.scale(distance));
        Vec3 eye = feet.add(0.0D, player.getEyeHeight(), 0.0D);
        Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), feet.x, feet.y, feet.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[tentacles demo] {}", msg.getString()));
    }
}
