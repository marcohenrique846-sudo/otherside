package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.BatWingsClient;
import com.marco.otherside.client.accessory.SeraphWingClient;
import com.marco.otherside.client.magic.BuildModeScreen;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=seraph}, 1.58.0): Building's wheel of modes and the HUD
 * with the chosen mode; then the worn Seraph Wing from behind: folded on the ground, beating in the air, gliding with its
 * trails, the dash (its circle and the speed lines) and the Crystal Crown among a ring of zombies
 * ({@code run/screenshots/seraph_*.png}). Then quits.
 */
public final class SeraphDemo {

    private static int ticks;
    private static final List<Mob> DUMMIES = new ArrayList<>();
    private static int groundY;

    private SeraphDemo() {
    }

    public static boolean enabled() {
        return "seraph".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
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
                if (mc.player.isDeadOrDying()) {
                    mc.player.respawn(); // a world saved by an earlier run with its player dead
                    mc.setScreen(null);
                }
            }
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                Magic.unlock(player);
                MagicData data = Magic.of(player);
                data.setLevel(Spell.TRANSFER, 1);
                data.setLevel(Spell.BUILD, 2);
                data.select(Spell.BUILD);
                data.setManaRaising(300);
                Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.SERAPH_WING_ITEM.get()));
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STONE_BRICKS, 64));
                ServerLevel level = player.serverLevel();
                groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
                player.teleportTo(level, player.getBlockX() + 0.5D, groundY, player.getBlockZ() + 0.5D, 0.0F, 10.0F);
                level.setDayTime(6000L);
                Magic.sync(player);
            });
            case 45 -> mc.setScreen(new BuildModeScreen(false));
            case 60 -> shot(mc, "seraph_build_wheel");
            case 62 -> {
                if (mc.screen instanceof BuildModeScreen wheel) {
                    wheel.pick(5); // (1.61.0: the diagonal line)
                }
            }
            case 75 -> shot(mc, "seraph_build_hud");
            case 80 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.options.hideGui = true;
                mc.player.setYRot(0.0F);
                mc.player.setXRot(15.0F);
            }
            case 100 -> shot(mc, "seraph_worn_ground");
            case 102 -> {
                mc.player.getAbilities().flying = true;
                mc.player.setDeltaMovement(0.0D, 0.5D, 0.0D);
            }
            case 108 -> mc.player.setDeltaMovement(0.0D, 0.0D, 0.0D);
            case 125 -> shot(mc, "seraph_worn_flying");
            case 128 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.player.setXRot(-5.0F);
            }
            case 140 -> shot(mc, "seraph_worn_flying_front");
            case 142 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    player.teleportTo(player.serverLevel(), player.getX(), groundY + 40, player.getZ(), 0.0F, 20.0F);
                });
            }
            case 146 -> {
                mc.player.getAbilities().flying = false;
                mc.player.setXRot(20.0F);
            }
            case 150 -> BatWingsClient.toggleGlide(mc.player);
            case 168 -> shot(mc, "seraph_glide");
            case 170 -> {
                SeraphWingClient.resetCooldowns();
                mc.options.hideGui = false;
                SeraphWingClient.onBackKey(mc.player);
            }
            case 173 -> shot(mc, "seraph_dash");
            case 178 -> shot(mc, "seraph_dash_trail");
            case 182 -> {
                mc.options.hideGui = true;
                BatWingsClient.toggleGlide(mc.player);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = player.serverLevel();
                    int x = player.getBlockX() + 12;
                    int z = player.getBlockZ();
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    player.teleportTo(level, x + 0.5D, y, z + 0.5D, 0.0F, 35.0F);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2.0D * i / 8.0D;
                        Mob zombie = EntityType.ZOMBIE.create(level);
                        double zx = x + 0.5D + Math.cos(a) * 6.0D;
                        double zz = z + 0.5D + Math.sin(a) * 6.0D;
                        zombie.moveTo(zx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(zx), (int) Math.floor(zz)), zz,
                                (float) Math.toDegrees(a) + 90.0F, 0.0F);
                        zombie.setNoAi(true);
                        zombie.setInvulnerable(true);
                        level.addFreshEntity(zombie);
                        DUMMIES.add(zombie);
                    }
                });
            }
            case 200 -> {
                mc.player.getAbilities().flying = false;
                mc.player.setYRot(0.0F);
                mc.player.setXRot(35.0F);
                mc.options.hideGui = false;
            }
            case 205 -> shot(mc, "seraph_crown_before");
            case 206 -> {
                SeraphWingClient.resetCooldowns();
                SeraphWingClient.onBackKey(mc.player);
            }
            case 213 -> shot(mc, "seraph_crown_rise");
            case 219 -> shot(mc, "seraph_crown_burst");
            case 226 -> shot(mc, "seraph_crown_after");
            case 240 -> shot(mc, "seraph_crown_fading");
            case 260 -> {
                server.execute(() -> DUMMIES.forEach(net.minecraft.world.entity.Entity::discard));
                OtherSide.LOGGER.info("[seraph demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[seraph demo] {}", msg.getString()));
    }
}
