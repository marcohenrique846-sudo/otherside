package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.magic.BuildClicks;
import com.marco.otherside.client.magic.BuildModeScreen;
import com.marco.otherside.magic.BuildShapes;
import com.marco.otherside.magic.Building;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=build}, 1.61.0): Building after Effortless Building.
 * The wheel with its side panels; a wall marked in two taps (the ghost, then built); a hollow glass sphere in three; four
 * walls at once with the radial mirror; and the last one undone ({@code run/screenshots/build_*.png}). Then quits.
 */
public final class BuildDemo {

    private static int ticks;
    private static BlockPos base = BlockPos.ZERO;

    private BuildDemo() {
    }

    public static boolean enabled() {
        return "build".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    private static void look(Minecraft mc, double x, double y, double z) {
        mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(base.getX() + x, base.getY() + y, base.getZ() + z));
    }

    private static void shape(Building.Shape shape) {
        PacketDistributor.sendToServer(new MagicPayloads.Action(MagicPayloads.Action.BUILD_MODE, shape.ordinal()));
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
                    mc.player.respawn();
                    mc.setScreen(null);
                }
            }
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                Magic.unlock(player);
                MagicData data = Magic.of(player);
                data.setLevel(Spell.TRANSFER, 1);
                data.setLevel(Spell.BUILD, 3);
                data.select(Spell.BUILD);
                data.setManaRaising(1000);
                data.setNoCooldown(true);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_BRICKS, 64));
                ServerLevel level = player.serverLevel();
                int x = player.getBlockX(), z = player.getBlockZ();
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                // a clear, flat yard to build on
                for (int dx = -20; dx <= 20; dx++) {
                    for (int dz = -8; dz <= 26; dz++) {
                        level.setBlock(new BlockPos(x + dx, y - 1, z + dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                        for (int dy = 0; dy <= 14; dy++) {
                            level.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
                player.teleportTo(level, x + 0.5D, y, z + 0.5D, 0.0F, 20.0F);
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                Magic.sync(player);
            });
            case 40 -> base = mc.player.blockPosition();
            case 45 -> mc.setScreen(new BuildModeScreen(false));
            case 60 -> shot(mc, "build_wheel");
            case 62 -> {
                if (mc.screen instanceof BuildModeScreen wheel) {
                    wheel.pick(Building.Shape.WALL.ordinal());
                }
            }
            // a wall: the start on the ground, then dragged out to the far top corner
            case 70 -> look(mc, -3.5D, 0.0D, 8.5D);
            case 72 -> BuildClicks.tap();
            case 74 -> look(mc, 5.5D, 4.6D, 8.5D);
            case 80 -> shot(mc, "build_wall_preview");
            case 82 -> BuildClicks.tap();
            case 125 -> shot(mc, "build_wall_built");
            // a hollow glass sphere: the centre, the radius, the height
            case 130 -> {
                shape(Building.Shape.SPHERE);
                BuildClicks.fill = BuildShapes.Fill.HOLLOW;
                server.execute(() -> server.getPlayerList().getPlayer(uuid).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        new ItemStack(Items.LIGHT_BLUE_STAINED_GLASS, 64)));
            }
            case 136 -> look(mc, 0.5D, 0.0D, 18.5D);
            case 138 -> BuildClicks.tap();
            case 140 -> look(mc, 5.5D, 0.5D, 18.5D);
            case 142 -> BuildClicks.tap();
            case 144 -> look(mc, 5.5D, 5.6D, 18.5D);
            case 150 -> shot(mc, "build_sphere_preview");
            case 152 -> BuildClicks.tap();
            case 200 -> shot(mc, "build_sphere_built");
            case 208 -> shot(mc, "build_sphere_settled");
            // four walls at once: the radial mirror round the player
            case 205 -> {
                shape(Building.Shape.WALL);
                BuildClicks.fill = BuildShapes.Fill.FULL;
                BuildClicks.radial = true;
                BuildClicks.centerHere();
                server.execute(() -> server.getPlayerList().getPlayer(uuid).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        new ItemStack(Items.OAK_PLANKS, 64)));
                mc.player.setXRot(60.0F);
            }
            case 210 -> {
                mc.player.setYRot(180.0F); // looking back, away from the wall and the sphere
                mc.player.setXRot(35.0F);
            }
            case 212 -> {
                look(mc, -2.5D, 0.0D, -4.5D);
            }
            case 214 -> BuildClicks.tap();
            case 216 -> look(mc, 3.5D, 2.6D, -4.5D);
            case 222 -> shot(mc, "build_radial_preview");
            case 224 -> BuildClicks.tap();
            case 270 -> {
                mc.player.setXRot(70.0F);
            }
            case 275 -> shot(mc, "build_radial_built");
            case 278 -> PacketDistributor.sendToServer(new MagicPayloads.Action(MagicPayloads.Action.BUILD_UNDO, Spell.BUILD.ordinal()));
            case 290 -> shot(mc, "build_radial_undone");
            case 300 -> {
                OtherSide.LOGGER.info("[build demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[build demo] {}", msg.getString()));
    }
}
