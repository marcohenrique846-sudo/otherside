package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=angel}): shows the Soul Altar and its rite, then calls the
 * Little Angel down in front of the player (1.74.0's arrival) and plays each of its spells on a husk that cannot be hurt,
 * watched from the side ({@code run/screenshots/angel_*.png}), then its wrath, a fight in the clouds and its defeat. The
 * player is made unhurtable for the fight. Logs the frames a second with and without it. Then quits.
 */
public final class AngelDemo {

    private static int ticks;
    private static LittleAngelEntity angel;
    private static Vec3 spot = Vec3.ZERO;
    private static final Map<Integer, Runnable> PLAN = new HashMap<>();
    private static int end = Integer.MAX_VALUE;
    private static net.minecraft.core.BlockPos altar = net.minecraft.core.BlockPos.ZERO;
    private static net.minecraft.world.entity.monster.Husk husk;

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
            // (always in the Overworld, wherever the test world was left)
            ServerLevel level = server.overworld();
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
            level.getChunk(base);
            spot = Vec3.atBottomCenterOf(base).add(0.0D, 0.0D, 16.0D);
        }));
        // the Soul Altar: the piece floating, the souls going round, then the rite
        at(60, () -> on(server, uuid, player -> {
            ServerLevel level = player.serverLevel();
            altar = net.minecraft.core.BlockPos.containing(spot.x, spot.y, spot.z - 8.0D);
            level.setBlock(altar, OtherSide.SOUL_ALTAR.get().defaultBlockState(), 3);
            watch(player, Vec3.atBottomCenterOf(altar), 30.0F, 2.6D, 1.7D, 0.9D);
        }));
        at(100, () -> shot(mc, "angel_altar_empty"));
        at(104, () -> on(server, uuid, player -> altar(player).setArmor(new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE))));
        at(130, () -> shot(mc, "angel_altar_armor"));
        at(134, () -> on(server, uuid, player -> altar(player).startRite()));
        at(134 + 30, () -> shot(mc, "angel_altar_rite_30"));
        at(134 + 55, () -> shot(mc, "angel_altar_rite_55"));
        at(134 + 68, () -> shot(mc, "angel_altar_rite_68"));
        at(134 + 80, () -> shot(mc, "angel_altar_done"));

        // the arrival
        int a0 = 240;
        at(a0 - 20, () -> on(server, uuid, player -> {
            player.serverLevel().setBlock(altar, Blocks.AIR.defaultBlockState(), 2);
            player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(altar).inflate(8.0D)).forEach(net.minecraft.world.entity.Entity::discard);
            watch(player, spot, 0.0F, 22.0D, 2.0D, 8.0D);
        }));
        at(a0, () -> on(server, uuid, player -> angel = LittleAngelEntity.summon(player.serverLevel(), spot, null)));
        at(a0 + 62, () -> on(server, uuid, player -> watch(player, spot, 0.0F, 18.0D, 2.0D, 4.0D)));
        for (int m : new int[]{74, 82, 100}) {
            at(a0 + m, () -> shot(mc, "angel_arrival_" + m));
        }

        // its spells, one after another, on a husk, seen from the side
        int next = a0 + 130;
        at(next - 6, () -> on(server, uuid, player -> {
            ServerLevel level = player.serverLevel();
            husk = net.minecraft.world.entity.EntityType.HUSK.create(level);
            husk.setNoAi(true);
            husk.setInvulnerable(true);
            husk.setPersistenceRequired();
            husk.moveTo(spot.x, spot.y, spot.z - 11.0D, 0.0F, 0.0F);
            level.addFreshEntity(husk);
        }));
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_RAY, "raio", 20, 36, 52, 68);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_HALOS, "aureolas", 20, 30, 42, 56);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_CROSS, "cruz", 24, 32, 39, 52);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_PHANTOM, "fantasma", 12, 16, 28, 40);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_SINGULARITY, "gravidade", 24, 43, 50, 56);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_SPEARS, "lancas", 17, 20);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_FEATHERS, "penas", 14, 24);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_SPEAR_RAIN, "chuva", 18, 30, 44);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_JUDGMENT, "julgamento", 14, 30, 50);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_HALO_BURST, "explosao", 26, 32);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_WRATH, "ira", 20, 38, 42, 55);
        next = spell(mc, server, uuid, next, LittleAngelEntity.STATE_RAY, "raio_ira", 50);

        // the fight: survival, but unhurtable; then up to the clouds, its wrath there, and its defeat
        int f = next + 10;
        at(f, () -> on(server, uuid, player -> {
            husk.discard();
            angel.discard();
            angel = OtherSide.LITTLE_ANGEL.get().create(player.serverLevel());
            angel.moveTo(spot.x, spot.y + 2.0D, spot.z, 180.0F, 0.0F);
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            player.serverLevel().addFreshEntity(angel);
            watch(player, spot, 0.0F, 14.0D, 1.6D, 3.0D);
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4800, 4, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 4800, 4, false, false));
            angel.setTarget(player);
        }));
        for (int m : new int[]{70, 130, 190}) {
            at(f + m - 6, () -> on(server, uuid, AngelDemo::aim));
            at(f + m, () -> shot(mc, "angel_fight_" + m));
        }
        at(f + 60, () -> OtherSide.LOGGER.info("[angel demo] frames a second in the fight: {}", mc.getFps()));
        int sky = f + 200;
        at(sky, () -> on(server, uuid, player -> angel.setHealth(500.0F)));
        for (int m : new int[]{150, 220}) {
            at(sky + m - 6, () -> on(server, uuid, AngelDemo::aim));
            at(sky + m, () -> shot(mc, "angel_sky_" + m));
        }
        at(sky + 240, () -> on(server, uuid, player -> angel.setHealth(200.0F)));
        for (int m : new int[]{290, 330, 380}) {
            at(sky + m - 6, () -> on(server, uuid, AngelDemo::aim));
            at(sky + m, () -> shot(mc, "angel_wrath_" + m));
        }
        int death = sky + 400;
        at(death, () -> on(server, uuid, player -> angel.hurt(angel.damageSources().genericKill(), 5000.0F)));
        at(death + 44, () -> on(server, uuid, AngelDemo::aim));
        at(death + 50, () -> shot(mc, "angel_death_white"));
        end = death + 100;
    }

    /** One spell cast at the husk from where the angel stands, shot at the ticks asked. */
    private static int spell(Minecraft mc, MinecraftServer server, UUID uuid, int start, int state, String name, int... moments) {
        at(start, () -> on(server, uuid, player -> {
            // (still until the cast, so it picks no attack of its own meanwhile)
            angel.setNoAi(true);
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            angel.moveTo(spot.x, spot.y + 1.0D, spot.z, 180.0F, 0.0F);
            angel.setDeltaMovement(Vec3.ZERO);
            watch(player, spot.add(0.0D, 0.0D, -5.0D), 72.0F, 19.0D, 5.0D, 3.0D);
        }));
        int cast = start + 12;
        int last = 0;
        for (int m : moments) {
            at(cast + m, () -> shot(mc, "angel_" + name + "_" + m));
            last = Math.max(last, m);
        }
        at(cast, () -> on(server, uuid, player -> {
            angel.setNoAi(false);
            angel.moveTo(spot.x, spot.y + 1.0D, spot.z, 180.0F, 0.0F);
            angel.setTarget(husk);
            angel.forceAttack(state);
        }));
        // keep its eye on the husk while the spell lasts
        for (int t = cast + 1; t <= cast + last; t++) {
            at(t, () -> on(server, uuid, player -> angel.setTarget(husk)));
        }
        at(cast + last + 2, () -> on(server, uuid, player -> angel.setNoAi(true)));
        return cast + last + 16;
    }

    private static com.marco.otherside.block.SoulAltarBlockEntity altar(ServerPlayer player) {
        return (com.marco.otherside.block.SoulAltarBlockEntity) player.serverLevel().getBlockEntity(altar);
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
