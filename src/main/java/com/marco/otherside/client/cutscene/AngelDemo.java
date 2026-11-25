package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=angel}): poses a Little Angel in front of the player
 * and screenshots it from the front and the side, holding a stolen Ancient Sword, then lets it fight: it carries the
 * player to its cloud arena (screenshots up there), is beaten, and everyone comes back down
 * ({@code run/screenshots/angel_*.png}). The player is made unhurtable for it. Then quits.
 */
public final class AngelDemo {

    private static int ticks;
    private static LittleAngelEntity angel;

    private AngelDemo() {
    }

    public static boolean enabled() {
        return "angel".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (BossCutscene.isActive()) {
            return;
        }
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
                level.getEntities(OtherSide.LITTLE_ANGEL.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
                player.setGameMode(GameType.CREATIVE);
                level.setWeatherParameters(6000, 0, false, false);
                // 1.62.0: a clean floor of quartz up in the sky, so the shots show the model and not a cave or the sea
                int y = 150;
                net.minecraft.core.BlockPos base = new net.minecraft.core.BlockPos(player.getBlockX(), y, player.getBlockZ());
                for (int dx = -24; dx <= 24; dx++) {
                    for (int dz = -24; dz <= 24; dz++) {
                        level.setBlock(base.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                        for (int dy = 0; dy < 16; dy++) {
                            level.setBlock(base.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
                player.teleportTo(level, base.getX() + 0.5D, y, base.getZ() + 0.5D, 0.0F, 0.0F);
                Vec3 at = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(3.0D));
                angel = OtherSide.LITTLE_ANGEL.get().create(level);
                angel.forceAttack(LittleAngelEntity.STATE_IDLE);
                angel.setNoAi(true);
                angel.moveTo(at.x, y + 0.5D, at.z, player.getYRot() + 180.0F, 0.0F);
                angel.setYHeadRot(player.getYRot() + 180.0F);
                angel.setYBodyRot(player.getYRot() + 180.0F);
                level.addFreshEntity(angel);
                look(player, angel, 0.0F, 10.0D);
            });
            case 90 -> shot(mc, "angel_front");
            case 100 -> server.execute(() -> look(server.getPlayerList().getPlayer(uuid), angel, 50.0F, 9.0D));
            case 140 -> shot(mc, "angel_side");
            case 150 -> server.execute(() -> look(server.getPlayerList().getPlayer(uuid), angel, 160.0F, 10.0D));
            case 190 -> shot(mc, "angel_back");
            case 200 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
                angel.steal(player);
                look(player, angel, 25.0F, 8.0D);
            });
            case 240 -> shot(mc, "angel_stolen");
            case 250 -> server.execute(() -> {
                // The fight: survival, but unhurtable; at half health it carries the player up
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400, 4, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 2400, 4, false, false));
                angel.setNoAi(false);
                angel.setTarget(player);
                angel.setHealth(440.0F);
            });
            case 380 -> server.execute(() -> look(server.getPlayerList().getPlayer(uuid), angel, 30.0F, 12.0D));
            case 395 -> shot(mc, "angel_sky");
            case 430 -> shot(mc, "angel_sky_fight");
            case 480 -> shot(mc, "angel_sky_fight_2");
            case 490 -> server.execute(() -> angel.hurt(angel.damageSources().genericKill(), 5000.0F));
            case 520 -> shot(mc, "angel_death");
            case 580 -> shot(mc, "angel_back_down");
            case 600 -> {
                OtherSide.LOGGER.info("[angel demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Puts {@code player} {@code distance} blocks from the angel, {@code angle} degrees round from its front, facing it. */
    private static void look(ServerPlayer player, LittleAngelEntity angel, float angle, double distance) {
        if (player == null || angel == null) {
            return;
        }
        Vec3 dir = Vec3.directionFromRotation(0.0F, angel.getYRot() + angle);
        Vec3 eye = angel.position().add(dir.scale(distance)).add(0.0D, 1.6D, 0.0D);
        Vec3 to = angel.position().add(0.0D, angel.getBbHeight() * 0.6D, 0.0D).subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[angel demo] {}", msg.getString()));
    }
}
