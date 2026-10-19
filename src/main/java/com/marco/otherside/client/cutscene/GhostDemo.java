package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=ghosts}): in the Spirit Dimension, a skeleton with an
 * enchanted bow and a zombie with an enchanted sword and helmet, drawn as ghosts (the shine of enchanted items once
 * crashed the game there). Screenshot {@code run/screenshots/ghosts_enchanted.png}, then goes back and quits.
 */
public final class GhostDemo {

    private static int ticks;
    private static Vec3 start;
    private static final List<Mob> MOBS = new ArrayList<>();

    private GhostDemo() {
    }

    public static boolean enabled() {
        return "ghosts".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
                ServerLevel spirit = server.getLevel(SpiritDimension.SPIRIT);
                if (player == null || spirit == null) {
                    return;
                }
                start = player.position();
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(spirit, start.x, start.y + 2.0D, start.z, 0.0F, 10.0F);
            });
            case 90 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                spawn(level, EntityType.SKELETON, player.position().add(-1.2D, 0.0D, 4.0D), shiny(Items.BOW), ItemStack.EMPTY);
                spawn(level, EntityType.ZOMBIE, player.position().add(1.2D, 0.0D, 4.0D), shiny(Items.DIAMOND_SWORD), shiny(Items.IRON_HELMET));
            });
            case 150 -> Screenshot.grab(mc.gameDirectory, "ghosts_enchanted.png", mc.getMainRenderTarget(),
                    msg -> OtherSide.LOGGER.info("[ghost demo] {}", msg.getString()));
            case 160 -> server.execute(() -> {
                MOBS.forEach(Mob::discard);
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null && start != null) {
                    player.teleportTo(server.overworld(), start.x, start.y, start.z, 0.0F, 0.0F);
                }
            });
            case 180 -> {
                OtherSide.LOGGER.info("[ghost demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static ItemStack shiny(net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    private static void spawn(ServerLevel level, EntityType<? extends Mob> type, Vec3 at, ItemStack hand, ItemStack head) {
        Mob mob = type.create(level);
        if (mob == null) {
            return;
        }
        mob.moveTo(at.x, at.y, at.z, 180.0F, 0.0F);
        mob.setYHeadRot(180.0F);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setItemSlot(EquipmentSlot.MAINHAND, hand);
        mob.setItemSlot(EquipmentSlot.HEAD, head);
        level.addFreshEntity(mob);
        MOBS.add(mob);
    }
}
