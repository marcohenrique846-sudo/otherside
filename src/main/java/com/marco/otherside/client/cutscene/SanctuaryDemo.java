package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.entity.LittleAngelEntity;
import com.marco.otherside.entity.SeraphWingEntity;
import com.marco.otherside.world.SkySanctuary;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.sanctuary.SanctuaryPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=sanctuary}, 1.57.0): the Star Atlas with the sealed Sky
 * Sanctuary and its panel, the seal breaking, the journey there, the island and the temple from several sides, and the
 * Seraph Wing beside a Little Angel turning each of its powers on a zombie ({@code run/screenshots/sanctuary_*.png}). Then quits.
 */
public final class SanctuaryDemo {

    private static int ticks;
    private static LittleAngelEntity angel;
    private static SeraphWingEntity wing;
    private static Mob dummy;

    private SanctuaryDemo() {
    }

    public static boolean enabled() {
        return "sanctuary".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        int g = SanctuaryPlan.G;
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.STAR_ATLAS.get()));
                player.getInventory().add(new ItemStack(OtherSide.CELESTIAL_KEY.get(), 1));
                player.getPersistentData().remove("otherside_atlas_opened"); // (sealed again, as for a new player)
                StarAtlas.sync(player, -1);
            });
            case 40 -> mc.setScreen(new StarAtlasScreen());
            case 90 -> shot(mc, "sanctuary_atlas_sealed");
            case 92 -> {
                if (mc.screen instanceof StarAtlasScreen atlas) {
                    atlas.demoOpenPanel(StarAtlas.Place.SKY_SANCTUARY);
                }
            }
            case 104 -> shot(mc, "sanctuary_atlas_panel");
            case 106 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.getAbilities().instabuild = false;
                StarAtlas.unseal(player, StarAtlas.Place.SKY_SANCTUARY);
                player.getAbilities().instabuild = true;
            });
            case 116 -> shot(mc, "sanctuary_atlas_shake");
            case 126 -> shot(mc, "sanctuary_atlas_burst");
            case 150 -> shot(mc, "sanctuary_atlas_open");
            case 155 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), StarAtlas.Place.SKY_SANCTUARY));
            }
            case 260 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 1, 40.5D), new Vec3(0.5D, g + 12, -14.0D)));
            case 330 -> shot(mc, "sanctuary_front");
            case 335 -> server.execute(() -> view(server, uuid, new Vec3(46.0D, g + 34, 44.0D), new Vec3(0.5D, g + 8, -14.0D)));
            case 400 -> shot(mc, "sanctuary_aerial");
            case 405 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 6.2D, -8.5D), new Vec3(0.5D, g + 9, -25.0D)));
            case 460 -> shot(mc, "sanctuary_hall");
            case 465 -> server.execute(() -> view(server, uuid, new Vec3(-26.0D, g + 18, -52.0D), new Vec3(0.5D, g + 14, -20.0D)));
            case 520 -> shot(mc, "sanctuary_towers");
            case 525 -> server.execute(() -> view(server, uuid, new Vec3(78.0D, g - 34, 30.0D), new Vec3(0.0D, g - 10, 0.0D)));
            case 590 -> shot(mc, "sanctuary_below");
            case 595 -> server.execute(() -> {
                // the angel in its court, still, with its wing, against a zombie
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = player.serverLevel();
                level.getEntities(OtherSide.LITTLE_ANGEL.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
                Vec3 at = Vec3.atBottomCenterOf(SanctuaryPlan.ANGEL).add(0.0D, 1.0D, 0.0D);
                angel = OtherSide.LITTLE_ANGEL.get().create(level);
                angel.forceAttack(LittleAngelEntity.STATE_IDLE);
                angel.setNoAi(true);
                angel.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
                angel.setYHeadRot(0.0F);
                angel.setYBodyRot(0.0F);
                level.addFreshEntity(angel);
                dummy = EntityType.ZOMBIE.create(level);
                dummy.setNoAi(true);
                dummy.setInvulnerable(true);
                dummy.moveTo(at.x, g + 1, at.z + 9.0D, 180.0F, 0.0F);
                level.addFreshEntity(dummy);
                angel.setTarget(dummy);
                wing = SeraphWingEntity.summon(level, angel);
                view(server, uuid, at.add(-13.0D, 3.0D, 12.0D), at.add(1.0D, 4.0D, 2.0D));
            });
            case 615 -> shot(mc, "sanctuary_wing_unfurl");
            case 660 -> shot(mc, "sanctuary_wing_idle");
            case 665 -> server.execute(() -> wing.forcePower(SeraphWingEntity.STATE_FEATHERS));
            case 675 -> shot(mc, "sanctuary_wing_feathers_gather");
            case 683 -> shot(mc, "sanctuary_wing_feathers");
            case 720 -> server.execute(() -> wing.forcePower(SeraphWingEntity.STATE_CRESCENTS));
            case 734 -> shot(mc, "sanctuary_wing_crescent_wind");
            case 740 -> shot(mc, "sanctuary_wing_crescent");
            case 780 -> server.execute(() -> wing.forcePower(SeraphWingEntity.STATE_ABYSS));
            case 825 -> shot(mc, "sanctuary_wing_abyss");
            case 844 -> shot(mc, "sanctuary_wing_abyss_burst");
            case 870 -> server.execute(() -> wing.forcePower(SeraphWingEntity.STATE_BEAT));
            case 886 -> shot(mc, "sanctuary_wing_beat_rise");
            case 893 -> shot(mc, "sanctuary_wing_beat_slam");
            case 900 -> shot(mc, "sanctuary_wing_beat_wave");
            case 930 -> {
                OtherSide.LOGGER.info("[sanctuary demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Puts the player at {@code eye}, looking at {@code at}. */
    private static void view(MinecraftServer server, UUID uuid, Vec3 eye, Vec3 at) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player == null) {
            return;
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        ServerLevel level = server.getLevel(SkySanctuary.LEVEL);
        player.teleportTo(level != null ? level : player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[sanctuary demo] {}", msg.getString()));
    }
}
