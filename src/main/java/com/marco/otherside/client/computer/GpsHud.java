package com.marco.otherside.client.computer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.computer.ComputerBlockEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * The GPS on the player's screen while they follow a point (set in Saf's system): at the top, the point's name, an arrow
 * turning toward it and the distance; out of the Map Tracker's reach (or in another dimension), a warning instead.
 */
public final class GpsHud {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "gps");

    @Nullable
    private static CompoundTag target;

    private GpsHud() {
    }

    public static void set(CompoundTag tag) {
        target = tag.isEmpty() ? null : tag;
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (target == null || mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        // under the boss bars, when there are any
        int y = mc.gui.getBossOverlay().shouldPlayMusic() ? 44 : 4;
        int cx = g.guiWidth() / 2;
        String name = target.getString("Name");
        boolean here = target.getString("Dimension").equals(mc.level.dimension().location().toString());
        boolean reach = here && ComputerBlockEntity.inRange(BlockPos.of(target.getLong("Tracker")), range(target), mc.player.getX(), mc.player.getZ());
        int w = Math.max(120, mc.font.width(name) + 40);
        g.fill(cx - w / 2 - 1, y - 1, cx + w / 2 + 1, y + 27, 0xC0101810);
        g.fill(cx - w / 2, y, cx + w / 2, y + 26, 0xA0081008);
        g.fill(cx - w / 2, y, cx + w / 2, y + 1, 0xFF7BE34A);
        g.drawCenteredString(mc.font, Component.literal(name), cx, y + 3, 0xFFB8F0A8);
        if (!reach) {
            g.drawCenteredString(mc.font, Component.translatable(here ? "computer.otherside.gps.out_of_range" : "computer.otherside.gps.other_dimension"),
                    cx, y + 15, 0xFFFF6A5A);
            return;
        }
        double dx = target.getInt("X") + 0.5D - mc.player.getX(), dz = target.getInt("Z") + 0.5D - mc.player.getZ();
        int distance = (int) Math.sqrt(dx * dx + dz * dz);
        String text = distance + " m";
        // the arrow: up is straight ahead
        float toward = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float turn = Mth.wrapDegrees(toward - mc.player.getYRot()) * Mth.DEG_TO_RAD;
        int ax = cx - mc.font.width(text) / 2 - 6, ay = y + 19;
        g.pose().pushPose();
        g.pose().translate(ax, ay, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(turn));
        g.fill(-1, -4, 1, 4, 0xFFFF4040);
        g.fill(-2, -3, 2, -2, 0xFFFF4040);
        g.fill(-3, -2, 3, -1, 0xFFFF4040);
        g.fill(-4, -1, 4, 0, 0xFFFF4040);
        g.pose().popPose();
        g.drawString(mc.font, text, cx - mc.font.width(text) / 2 + 4, y + 15, 0xFFFFFFFF);
    }

    /** The reach of the tracker that set {@code target} (a target from before chips: the plain one). */
    static int range(net.minecraft.nbt.CompoundTag target) {
        return target.contains("Range") ? target.getInt("Range") : ComputerBlockEntity.GPS_RANGE;
    }
}
