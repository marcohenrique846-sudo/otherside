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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=angel}): calls the Little Angel down in front of the
 * player and screenshots its arrival (wings wrapped, flung open, the golden wind), then poses it for its attacks and a
 * stolen Ancient Sword, then lets it fight: it carries the player to its cloud arena, is beaten, and everyone comes back
 * down ({@code run/screenshots/angel_*.png}). The player is made unhurtable for the fight. Logs the frames a second with
 * and without it. Then quits.
 */
public final class AngelDemo {

    private static int ticks;
    private static LittleAngelEntity angel;
    private static Vec3 spot = Vec3.ZERO;
    private static final Map<Integer, Runnable> PLAN = new HashMap<>();
    private static int end = Integer.MAX_VALUE;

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
        if (PLAN.isEmpty()) {
            plan(mc, server, mc.player.getUUID());
        }
        ticks++;
        Runnable now = PLAN.get(ticks);
        if (now != null) {
            now.run();
        }
        if (ticks >= end) {
            OtherSide.LOGGER.info("[angel demo] done");
            mc.stop();
        }
    }

    private static void plan(Minecraft mc, MinecraftServer server, UUID uuid) {
        at(20, () -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
        });
        at(30, () -> on(server, uuid, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(12600L);
            level.setWeatherParameters(24000, 0, false, false);
            level.getEntities(OtherSide.LITTLE_ANGEL.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
            player.setGameMode(GameType.CREATIVE);
            // a clean floor of quartz up in the sky, so the shots show the model and not a cave or the sea
            int y = 150;
            net.minecraft.core.BlockPos base = new net.minecraft.core.BlockPos(player.getBlockX(), y, player.getBlockZ());
            for (int dx = -40; dx <= 40; dx++) {
                for (int dz = -40; dz <= 40; dz++) {
                    level.setBlock(base.offset(dx, -1, dz), Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                    for (int dy = 0; dy < 20; dy++) {
                        level.setBlock(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            player.teleportTo(level, base.getX() + 0.5D, y, base.getZ() + 0.5D, 0.0F, 0.0F);
            spot = Vec3.atBottomCenterOf(base).add(0.0D, 0.0D, 16.0D);
        }));
        at(110, () -> OtherSide.LOGGER.info("[angel demo] frames a second without it: {}", mc.getFps()));

        // the arrival, with its cutscene
        at(120, () -> on(server, uuid, player -> angel = LittleAngelEntity.summon(player.serverLevel(), spot, player)));
        int t0 = 121;
        int[] moments = {24, 50, 66, 73, 76, 82, 92, 104, 130};
        for (int m : moments) {
            at(t0 + m, () -> shot(mc, "angel_cutscene_" + m));
        }
        // and again without it, watched from the ground
        int second = 320;
        at(second - 40, () -> on(server, uuid, player -> {
            angel.discard();
            watch(player, spot, 0.0F, 22.0D, 2.0D, 6.0D);
        }));
        at(second, () -> on(server, uuid, player -> angel = LittleAngelEntity.summon(player.serverLevel(), spot, null)));
        for (int m : new int[]{30, 56, 68, 74, 77, 84, 120}) {
            at(second + m, () -> shot(mc, "angel_arrival_" + m));
        }
        at(second + 40, () -> on(server, uuid, player -> watch(player, spot, 0.0F, 22.0D, 2.0D, 12.0D)));
        at(second + 64, () -> on(server, uuid, player -> watch(player, spot, 0.0F, 18.0D, 2.0D, 4.0D)));

        // posed: it keeps still and plays one animation at a time
        int p = 480;
        at(p, () -> on(server, uuid, player -> {
            angel.discard();
            ServerLevel level = player.serverLevel();
            angel = OtherSide.LITTLE_ANGEL.get().create(level);
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            angel.setNoAi(true);
            angel.moveTo(spot.x, spot.y + 0.5D, spot.z, 180.0F, 0.0F);
            angel.setYHeadRot(180.0F);
            angel.setYBodyRot(180.0F);
            level.addFreshEntity(angel);
            look(player, 0.0F, 9.0D);
        }));
        at(p + 40, () -> {
            shot(mc, "angel_front");
            OtherSide.LOGGER.info("[angel demo] frames a second with it: {}", mc.getFps());
        });
        // the same view with it hidden, to weigh what drawing it costs
        at(p + 41, () -> on(server, uuid, player -> angel.setInvisible(true)));
        at(p + 75, () -> OtherSide.LOGGER.info("[angel demo] frames a second, same view, hidden: {}", mc.getFps()));
        at(p + 76, () -> on(server, uuid, player -> angel.setInvisible(false)));
        at(p + 118, () -> OtherSide.LOGGER.info("[angel demo] frames a second, same view, shown: {}", mc.getFps()));
        at(p + 120, () -> on(server, uuid, player -> look(player, 50.0F, 10.0D)));
        at(p + 145, () -> shot(mc, "angel_side"));
        at(p + 150, () -> on(server, uuid, player -> look(player, 160.0F, 11.0D)));
        at(p + 175, () -> shot(mc, "angel_back"));
        at(p + 180, () -> on(server, uuid, player -> look(player, 20.0F, 6.0D)));
        at(p + 205, () -> shot(mc, "angel_close"));

        int next = p + 215;
        next = attack(mc, server, uuid, next, LittleAngelEntity.STATE_SLASH, "corte", 10, 13, 23);
        next = attack(mc, server, uuid, next, LittleAngelEntity.STATE_TELEPORT, "investida", 14, 19);
        next = attack(mc, server, uuid, next, LittleAngelEntity.STATE_SPEARS, "lancas", 15);
        next = attack(mc, server, uuid, next, LittleAngelEntity.STATE_SPEAR_RAIN, "chuva", 18);
        next = attack(mc, server, uuid, next, LittleAngelEntity.STATE_JUDGMENT, "julgamento", 30);
        next = attack(mc, server, uuid, next, LittleAngelEntity.STATE_HALO_BURST, "explosao", 19, 26);

        int s = next;
        at(s, () -> on(server, uuid, player -> {
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.ANCIENT_SWORD.get()));
            angel.steal(player);
            look(player, 20.0F, 8.0D);
        }));
        at(s + 40, () -> shot(mc, "angel_stolen"));

        // the fight: survival, but unhurtable; its blows and bursts, then at half health up to the clouds
        int f = s + 60;
        at(f, () -> on(server, uuid, player -> {
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4800, 4, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 4800, 4, false, false));
            look(player, 0.0F, 9.0D);
            angel.setNoAi(false);
            angel.setTarget(player);
        }));
        for (int m : new int[]{50, 80, 110, 140, 170}) {
            at(f + m - 6, () -> on(server, uuid, AngelDemo::aim));
            at(f + m, () -> shot(mc, "angel_fight_" + m));
        }
        int sky = f + 190;
        at(sky, () -> on(server, uuid, player -> angel.setHealth(440.0F)));
        for (int m : new int[]{40, 150, 200, 260}) {
            at(sky + m - 6, () -> on(server, uuid, AngelDemo::aim));
            at(sky + m, () -> shot(mc, "angel_sky_" + m));
        }
        int death = sky + 280;
        at(death, () -> on(server, uuid, player -> angel.hurt(angel.damageSources().genericKill(), 5000.0F)));
        at(death + 24, () -> on(server, uuid, AngelDemo::aim));
        at(death + 30, () -> shot(mc, "angel_death"));
        at(death + 44, () -> on(server, uuid, AngelDemo::aim));
        at(death + 50, () -> shot(mc, "angel_death_white"));
        at(death + 62, () -> shot(mc, "angel_death_burst"));
        end = death + 100;
    }

    /** Plays one attack's animation on the still angel and shoots it at the ticks asked. */
    private static int attack(Minecraft mc, MinecraftServer server, UUID uuid, int start, int state, String name, int... moments) {
        at(start, () -> on(server, uuid, player -> {
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            look(player, 25.0F, 10.5D);
        }));
        int when = start + 20;
        for (int m : moments) {
            at(when, () -> on(server, uuid, player -> angel.forceAttack(state)));
            at(when + m + 1, () -> shot(mc, "angel_" + name + "_" + m));
            at(when + m + 3, () -> on(server, uuid, player -> angel.forceAttack(LittleAngelEntity.STATE_IDLE)));
            when += m + 20;
        }
        return when;
    }

    private static void at(int tick, Runnable what) {
        PLAN.merge(tick, what, (a, b) -> () -> {
            a.run();
            b.run();
        });
    }

    private static void on(MinecraftServer server, UUID uuid, java.util.function.Consumer<ServerPlayer> what) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                what.accept(player);
            }
        });
    }

    /** Puts {@code player} {@code distance} blocks from the angel, {@code angle} degrees round from its front, facing it. */
    private static void look(ServerPlayer player, float angle, double distance) {
        if (angel != null) {
            watch(player, angel.position(), angle + angel.getYRot() - 180.0F, distance, 1.6D, angel.getBbHeight() * 0.62D);
        }
    }

    /** Puts {@code player} north of {@code target} (turned by {@code angle}), looking at a point {@code up} above it. */
    private static void watch(ServerPlayer player, Vec3 target, float angle, double distance, double eyeUp, double up) {
        Vec3 dir = Vec3.directionFromRotation(0.0F, 180.0F + angle);
        Vec3 eye = target.add(dir.scale(distance)).add(0.0D, eyeUp, 0.0D);
        Vec3 to = target.add(0.0D, up, 0.0D).subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    /** Turns {@code player}, where they stand, to face the angel. */
    private static void aim(ServerPlayer player) {
        if (angel == null || angel.level() != player.level()) {
            return;
        }
        Vec3 to = angel.position().add(0.0D, angel.getBbHeight() * 0.6D, 0.0D).subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[angel demo] {}", msg.getString()));
    }
}
