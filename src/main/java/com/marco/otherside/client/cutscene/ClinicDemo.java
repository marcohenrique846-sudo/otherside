package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.cyber.SurgeryScreen;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.cyber.SurgerySeatEntity;
import com.marco.otherside.cyber.SurgeryTableBlock;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Development aid only (1.104.0), run by {@link WildsDemo}: {@code clinic}: the surgery chair from the five sides of its
 * sheet, somebody on it and the arms at work, then its screen: empty, each part looked at, an implant put in and one taken
 * out, in both languages and in windows of several sizes.
 */
final class ClinicDemo {

    private ClinicDemo() {
    }

    static void plan() {
        WildsDemo.stage();
        WildsDemo.server(20, (mc, server, player) -> {
            player.serverLevel().setDayTime(5000L);
            for (Implant implant : Implant.values()) { // (the world is kept from one run to the next)
                Cyber.remove(player, implant);
            }
            player.serverLevel().setBlock(WildsDemo.spot, OtherSide.SURGERY_TABLE.get().defaultBlockState().setValue(SurgeryTableBlock.FACING, Direction.NORTH), 3);
        });
        WildsDemo.client(2, (mc, server, player) -> {
            mc.options.hideGui = true;
            mc.options.fov().set(30);
            window(mc, 1280, 720, 2);
        });
        double[][] sides = {{0.0D, 1.15D, 5.4D}, {3.1D, 3.1D, 4.0D}, {5.4D, 1.15D, 0.0D}, {0.0D, 1.15D, -5.4D}, {-3.1D, 3.1D, 4.0D}};
        for (int i = 0; i < sides.length; i++) {
            double[] s = sides[i];
            String name = "clinic_chair_" + i;
            WildsDemo.server(10, (mc, server, player) -> WildsDemo.near(player, s[0], s[1], s[2], 1.05D));
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, name));
        }
        // broken a little, and as an item
        WildsDemo.server(4, (mc, server, player) -> {
            WildsDemo.near(player, 1.9D, 2.3D, 3.4D, 1.05D);
            player.getInventory().setItem(0, new ItemStack(OtherSide.SURGERY_TABLE.get()));
            player.getInventory().setItem(1, new ItemStack(Cyber.item(Implant.SCANNER_EYE)));
        });
        WildsDemo.client(6, (mc, server, player) -> mc.level.destroyBlockProgress(777, WildsDemo.spot, 6));
        WildsDemo.client(2, (mc, server, player) -> WildsDemo.shot(mc, "clinic_crack"));
        WildsDemo.client(2, (mc, server, player) -> mc.level.destroyBlockProgress(777, WildsDemo.spot, -1));
        WildsDemo.server(6, (mc, server, player) -> player.setGameMode(GameType.SURVIVAL));
        WildsDemo.client(10, (mc, server, player) -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        WildsDemo.client(2, (mc, server, player) -> WildsDemo.shot(mc, "clinic_item"));
        WildsDemo.client(2, (mc, server, player) -> mc.player.closeContainer());
        WildsDemo.server(2, (mc, server, player) -> player.getInventory().clearContent());
        // somebody on it, the arms at rest over them, then at work
        WildsDemo.server(30, (mc, server, player) -> sit(player));
        WildsDemo.client(8, (mc, server, player) -> {
            mc.options.fov().set(60);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        WildsDemo.client(2, (mc, server, player) -> WildsDemo.shot(mc, "clinic_sit_0"));
        WildsDemo.client(8, (mc, server, player) -> {
            mc.player.setYRot(mc.player.getYRot() + 62.0F);
            mc.player.setXRot(18.0F);
        });
        WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "clinic_sit_1"));
        WildsDemo.server(8, (mc, server, player) -> player.level().blockEvent(WildsDemo.spot, OtherSide.SURGERY_TABLE.get(), SurgeryTableBlock.OPERATE, Implant.Part.CHEST.ordinal()));
        for (int i = 0; i < 3; i++) {
            String name = "clinic_work_" + i;
            WildsDemo.client(7, (mc, server, player) -> WildsDemo.shot(mc, name));
        }
        WildsDemo.server(10, (mc, server, player) -> player.stopRiding());
        WildsDemo.client(2, (mc, server, player) -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        // the menu, used: opened by a click on the chair, in pt_br
        WildsDemo.server(10, (mc, server, player) -> {
            sit(player);
            player.stopRiding();
            player.getInventory().clearContent();
        });
        WildsDemo.client(4, (mc, server, player) -> {
            speak(mc, "pt_br");
            use(mc);
        });
        for (int i = 0; i < 4; i++) {
            String name = "clinic_open_" + i;
            WildsDemo.client(7, (mc, server, player) -> WildsDemo.shot(mc, name));
        }
        WildsDemo.client(6, (mc, server, player) -> mouse(mc, "none"));
        WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "clinic_menu_empty"));
        WildsDemo.server(6, (mc, server, player) -> {
            int n = 0;
            for (Implant implant : Implant.values()) {
                player.getInventory().setItem(n++, new ItemStack(Cyber.item(implant), implant == Implant.CYBER_OPTICS ? 2 : 1));
            }
        });
        for (Implant.Part part : Implant.Part.values()) {
            WildsDemo.client(12, (mc, server, player) -> mouse(mc, "big." + part.name()));
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "clinic_part_" + part.key()));
        }
        WildsDemo.client(12, (mc, server, player) -> mouse(mc, "cell.CHEST.0"));
        WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "clinic_card_core"));
        // one put in by a click on it below
        WildsDemo.client(8, (mc, server, player) -> mouse(mc, "tray.1"));
        WildsDemo.client(4, (mc, server, player) -> click(mc, "tray.1"));
        for (int i = 0; i < 6; i++) {
            String name = "clinic_op_" + i;
            WildsDemo.client(6, (mc, server, player) -> WildsDemo.shot(mc, name));
        }
        WildsDemo.client(20, (mc, server, player) -> OtherSide.LOGGER.info("[clinic demo] in place: {}, {} fps", Cyber.clientImplants.applyAsInt(mc.player), mc.getFps()));
        // the rest at once, on the server
        WildsDemo.server(25, (mc, server, player) -> {
            for (int slot = 0; slot < 9; slot++) {
                if (player.getInventory().getItem(slot).is(Cyber.item(Implant.SCANNER_EYE)) || player.getInventory().getItem(slot).is(Cyber.item(Implant.REBIRTH_CORE))) {
                    continue;
                }
                Cyber.install(player, slot);
            }
            Cyber.accelerate(player);
        });
        WildsDemo.client(12, (mc, server, player) -> mouse(mc, "big.NERVES"));
        WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "clinic_many_nerves"));
        WildsDemo.client(12, (mc, server, player) -> mouse(mc, "cell.EYES.1"));
        WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "clinic_many_swap"));
        // one taken out, holding the click
        WildsDemo.client(7, (mc, server, player) -> {
            mouse(mc, "big.ARMS");
            press(mc, "big.ARMS");
        });
        WildsDemo.client(1, (mc, server, player) -> mouse(mc, "big.ARMS"));
        WildsDemo.client(13, (mc, server, player) -> WildsDemo.shot(mc, "clinic_out_0"));
        WildsDemo.client(20, (mc, server, player) -> WildsDemo.shot(mc, "clinic_out_1"));
        WildsDemo.client(8, (mc, server, player) -> {
            release(mc, "big.ARMS");
            WildsDemo.shot(mc, "clinic_out_2");
        });
        // the X-ray
        WildsDemo.client(6, (mc, server, player) -> click(mc, "ray"));
        WildsDemo.client(20, (mc, server, player) -> mouse(mc, "none"));
        WildsDemo.client(4, (mc, server, player) -> WildsDemo.shot(mc, "clinic_ray"));
        WildsDemo.client(20, (mc, server, player) -> click(mc, "ray"));
        // every size of window, and English
        int[][] sizes = {{854, 480, 2}, {1280, 720, 3}, {1280, 720, 2}, {1920, 1017, 3}, {1920, 1017, 2}, {700, 520, 2}};
        for (int i = 0; i < sizes.length; i++) {
            int[] size = sizes[i];
            String name = "clinic_size_" + size[0] + "_" + size[2];
            String lang = i % 2 == 0 ? "en_us" : "pt_br";
            WildsDemo.client(14, (mc, server, player) -> {
                speak(mc, lang);
                window(mc, size[0], size[1], size[2]);
            });
            WildsDemo.client(12, (mc, server, player) -> mouse(mc, "cell.CHEST.0"));
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, name + "_chest"));
            WildsDemo.client(12, (mc, server, player) -> mouse(mc, "big.LEGS"));
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, name + "_legs"));
        }
        WildsDemo.client(2, (mc, server, player) -> mc.screen.onClose());
        WildsDemo.client(8, (mc, server, player) -> WildsDemo.shot(mc, "clinic_close"));
        WildsDemo.client(5, (mc, server, player) -> OtherSide.LOGGER.info("[clinic demo] closed: {}, still sitting: {}", mc.screen == null, mc.player.isPassenger()));
    }

    private static void sit(ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(WildsDemo.spot);
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z + 2.0D, 180.0F, 15.0F);
        SurgerySeatEntity.sit(player, WildsDemo.spot, player.serverLevel().getBlockState(WildsDemo.spot));
    }

    private static void use(Minecraft mc) {
        BlockPos pos = WildsDemo.spot;
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
    }

    private static void window(Minecraft mc, int width, int height, int scale) {
        mc.getWindow().setWindowed(width, height);
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    private static void speak(Minecraft mc, String code) {
        Language.inject(ClientLanguage.loadFrom(mc.getResourceManager(), code.equals("en_us") ? List.of("en_us") : List.of("en_us", code), false));
    }

    private static double[] spot(Minecraft mc, String what) {
        return mc.screen instanceof SurgeryScreen screen ? what.equals("none") ? new double[]{mc.getWindow().getGuiScaledWidth() / 2.0D, 3.0D} : screen.spot(what) : new double[2];
    }

    /** The game told its mouse is there (the real one is left alone). */
    private static void mouse(Minecraft mc, String what) {
        double[] at = spot(mc, what);
        double scale = mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth();
        try {
            for (int i = 0; i < 2; i++) {
                var field = MouseHandler.class.getDeclaredField(i == 0 ? "xpos" : "ypos");
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, at[i] * scale);
            }
        } catch (ReflectiveOperationException e) {
            OtherSide.LOGGER.error("[clinic demo] no mouse", e);
        }
    }

    private static void press(Minecraft mc, String what) {
        double[] at = spot(mc, what);
        mc.screen.mouseClicked(at[0], at[1], 0);
    }

    private static void release(Minecraft mc, String what) {
        double[] at = spot(mc, what);
        mc.screen.mouseReleased(at[0], at[1], 0);
    }

    private static void click(Minecraft mc, String what) {
        press(mc, what);
        release(mc, what);
    }
}
