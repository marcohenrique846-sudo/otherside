package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import com.marco.otherside.world.FountainPlaza;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=isles}), 1.76.0: the islands' loading screens, the
 * shopkeepers greeting, the great lake, and the Little Angel's boss bar and fall ({@code run/screenshots/isles_*.png}).
 * Then quits.
 */
public final class IslesDemo {

    private static int ticks;
    private static final Map<Integer, Runnable> PLAN = new HashMap<>();
    private static int end = Integer.MAX_VALUE;
    private static LittleAngelEntity angel;
    private static net.minecraft.world.item.ItemStack held = net.minecraft.world.item.ItemStack.EMPTY;

    private IslesDemo() {
    }

    public static boolean enabled() {
        return "isles".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        if (PLAN.isEmpty()) {
            plan(mc, mc.getSingleplayerServer(), mc.player.getUUID());
        }
        ticks++;
        Runnable now = PLAN.get(ticks);
        if (now != null) {
            now.run();
        }
        if (ticks >= end) {
            OtherSide.LOGGER.info("[isles demo] done");
            mc.stop();
        }
    }

    private static void plan(Minecraft mc, MinecraftServer server, UUID uuid) {
        int g = PlazaPlan.G;
        at(20, () -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE));
        at(30, () -> on(server, uuid, player -> {
            player.setGameMode(GameType.CREATIVE);
            // an empty hand, so nothing (a block's ghost) stands before the camera; what was held comes back at the end
            held = player.getMainHandItem().copy();
            player.getInventory().setItem(player.getInventory().selected, net.minecraft.world.item.ItemStack.EMPTY);
            server.overworld().setDayTime(6000L);
            if (player.level() != server.overworld()) {
                StarAtlas.travel(player, StarAtlas.Place.OVERWORLD);
            }
        }));
        // to the fountain island: its loading screen
        at(120, () -> on(server, uuid, player -> StarAtlas.travel(player, StarAtlas.Place.FOUNTAIN_PLAZA)));
        for (int m : new int[]{6, 22, 44}) {
            at(120 + m, () -> shot(mc, "isles_loading_plaza_" + m));
        }
        at(300, () -> {
            mc.options.hideGui = true;
            on(server, uuid, player -> {
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                FountainPlaza.populate(level);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
        });
        // the shopkeepers: far off, then up to the stall, then away
        PlazaPlan.Stall stall = PlazaPlan.STALLS[0];
        Vec3 keeper = Vec3.atBottomCenterOf(stall.keeper());
        Vec3 side = new Vec3(-stall.dz(), 0.0D, stall.dx());
        Vec3 far = keeper.add(-stall.dx() * 13.0D, 2.4D, 0.0D).add(side.scale(3.0D));
        Vec3 near = keeper.add(-stall.dx() * 4.4D, 2.3D, 0.0D).add(side.scale(1.6D));
        Vec3 face = keeper.add(0.0D, 1.6D, 0.0D);
        int s = 420;
        at(s - 60, () -> on(server, uuid, player -> view(player, far, face)));
        at(s - 4, () -> shot(mc, "isles_shop_far"));
        at(s, () -> on(server, uuid, player -> view(player, near, face)));
        for (int m : new int[]{6, 16, 22, 54, 72, 135, 146}) {
            at(s + m, () -> shot(mc, "isles_shop_" + m));
        }
        at(s + 160, () -> on(server, uuid, player -> view(player, far.add(0.0D, 0.0D, 0.0D), face)));
        at(s + 171, () -> shot(mc, "isles_shop_bye"));
        PlazaPlan.Stall magic = PlazaPlan.STALLS[2];
        Vec3 wizard = Vec3.atBottomCenterOf(magic.keeper());
        at(s + 180, () -> on(server, uuid, player -> view(player,
                wizard.add(-magic.dx() * 4.4D, 2.3D, 1.4D), wizard.add(0.0D, 1.6D, 0.0D))));
        for (int m : new int[]{26, 128}) {
            at(s + 180 + m, () -> shot(mc, "isles_shop_magic_" + m));
        }
        // the great lake
        int l = 760;
        at(l, () -> on(server, uuid, player -> view(player, new Vec3(70.0D, g + 78, 4.0D), new Vec3(66.0D, g, -74.0D))));
        at(l + 90, () -> shot(mc, "isles_lake_air"));
        at(l + 94, () -> on(server, uuid, player -> view(player, new Vec3(24.0D, g + 8, -20.0D), new Vec3(66.0D, g + 4, -70.0D))));
        at(l + 140, () -> shot(mc, "isles_lake_bridge"));
        at(l + 144, () -> on(server, uuid, player -> view(player, new Vec3(50.5D, g + 3.5D, -4.0D), new Vec3(60.0D, g + 1, -60.0D))));
        at(l + 190, () -> shot(mc, "isles_lake_pier"));
        at(l + 194, () -> on(server, uuid, player -> view(player, new Vec3(58.0D, g + 7, -88.0D), new Vec3(37.0D, g + 3, -103.0D))));
        at(l + 240, () -> shot(mc, "isles_lake_pavilion"));
        // the other islands' loading screens
        int t = l + 260;
        at(t, () -> {
            mc.options.hideGui = false;
            on(server, uuid, player -> StarAtlas.travel(player, StarAtlas.Place.SKY_SANCTUARY));
        });
        at(t + 30, () -> shot(mc, "isles_loading_sanctuary"));
        at(t + 160, () -> on(server, uuid, player -> StarAtlas.travel(player, StarAtlas.Place.VOID_CASTLE)));
        at(t + 190, () -> shot(mc, "isles_loading_castle"));
        // the angel: its bar, and its fall, on a floor of quartz in the Overworld's sky
        int a = t + 320;
        at(a, () -> on(server, uuid, player -> StarAtlas.travel(player, StarAtlas.Place.OVERWORLD)));
        at(a + 80, () -> on(server, uuid, player -> {
            ServerLevel level = server.overworld();
            level.setDayTime(12600L);
            level.setWeatherParameters(24000, 0, false, false);
            level.getEntities(OtherSide.LITTLE_ANGEL.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
            int y = 150;
            net.minecraft.core.BlockPos base = new net.minecraft.core.BlockPos(player.getBlockX(), y, player.getBlockZ());
            for (int dx = -30; dx <= 30; dx++) {
                for (int dz = -30; dz <= 30; dz++) {
                    level.setBlock(base.offset(dx, -1, dz), Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                    for (int dy = 0; dy < 16; dy++) {
                        level.setBlock(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            player.teleportTo(level, base.getX() + 0.5D, y, base.getZ() + 0.5D, 0.0F, -12.0F);
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4800, 4, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 4800, 4, false, false));
            angel = OtherSide.LITTLE_ANGEL.get().create(level);
            angel.moveTo(base.getX() + 0.5D, y + 3.0D, base.getZ() + 13.5D, 180.0F, 0.0F);
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            angel.setNoAi(true);
            level.addFreshEntity(angel);
        }));
        at(a + 105, () -> shot(mc, "isles_bar_coming"));
        at(a + 160, () -> shot(mc, "isles_bar_full"));
        at(a + 164, () -> on(server, uuid, player -> angel.setHealth(700.0F)));
        at(a + 167, () -> shot(mc, "isles_bar_struck"));
        at(a + 170, () -> on(server, uuid, player -> {
            angel.setNoAi(false);
            angel.setTarget(player);
            angel.setHealth(500.0F);
        }));
        at(a + 330, () -> on(server, uuid, player -> aim(player)));
        at(a + 336, () -> shot(mc, "isles_bar_sky"));
        at(a + 340, () -> on(server, uuid, player -> {
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            angel.setHealth(200.0F);
        }));
        at(a + 450, () -> shot(mc, "isles_bar_wrath"));
        int d = a + 470;
        at(d - 20, () -> on(server, uuid, player -> {
            angel.forceAttack(LittleAngelEntity.STATE_IDLE);
            angel.setNoAi(true);
            Vec3 c = angel.getSkyCenter() != null ? angel.getSkyCenter() : player.position();
            angel.moveTo(c.x, c.y + 4.0D, c.z, 0.0F, 0.0F);
            player.teleportTo(player.serverLevel(), c.x, c.y, c.z + 11.0D, 180.0F, -10.0F);
        }));
        at(d, () -> on(server, uuid, player -> {
            angel.setNoAi(false);
            angel.hurt(angel.damageSources().genericKill(), 5000.0F);
        }));
        for (int m : new int[]{7, 18, 34, 56, 74, 84, 100, 116, 136, 154, 165, 174, 190}) {
            at(d + m, () -> shot(mc, String.format("isles_fall_%03d", m)));
        }
        at(d + 230, () -> shot(mc, "isles_fall_after"));
        at(d + 236, () -> on(server, uuid, player -> player.getInventory().setItem(player.getInventory().selected, held)));
        end = d + 250;
    }

    private static void at(int tick, Runnable what) {
        PLAN.merge(tick, what, (a, b) -> () -> {
            a.run();
            b.run();
        });
    }

    private static void on(MinecraftServer server, UUID uuid, Consumer<ServerPlayer> what) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                what.accept(player);
            }
        });
    }

    /** Puts the player's eyes at {@code eye}, flying, looking at {@code to}. */
    private static void view(ServerPlayer player, Vec3 eye, Vec3 to) {
        Vec3 look = to.subtract(eye);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = player.getAbilities().mayfly;
        player.onUpdateAbilities();
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void aim(ServerPlayer player) {
        if (angel == null || angel.level() != player.level()) {
            return;
        }
        view(player, player.getEyePosition(), angel.position().add(0.0D, angel.getBbHeight() * 0.6D, 0.0D));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[isles demo] {}", msg.getString()));
    }
}
