package com.marco.otherside.client.combat;

import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.Move;
import com.marco.otherside.combat.Style;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The figure fighting in the F6 screen's Combat tab: a copy of the player (their skin, never in the world) holding a
 * weapon of the style picked, on guard, striking its combo blow by blow and then its special, over and over, the blades
 * leaving their trails, slowly turning to show itself.
 */
public final class CombatPreview {

    /** Ticks on guard between two blows, and after the special. */
    private static final int GAP = 5;
    private static final int REST = 16;

    @Nullable
    private static RemotePlayer figure;
    @Nullable
    private static ClientLevel level;
    @Nullable
    private static Style style;
    private static long since;
    /** The blow of the sequence being struck now (-1: on guard between two). */
    private static int playing = -1;

    private CombatPreview() {
    }

    /** The blows the figure strikes for {@code style}: its combo, then its special. */
    public static List<Move> sequence(Style style, boolean extended) {
        List<Move> seq = new ArrayList<>(Combat.combo(style, extended));
        seq.add(style.special);
        return seq;
    }

    /** The blow of the sequence being struck now (-1: none). */
    public static int playing() {
        return playing;
    }

    /** Draws the figure standing at ({@code x}, {@code y}) (its feet), {@code size} pixels a block. */
    public static void render(GuiGraphics g, float x, float y, float size, Style picked, boolean extended, ItemStack weapon) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        long now = Util.getMillis();
        if (figure == null || level != mc.level) {
            figure = new RemotePlayer(mc.level, mc.player.getGameProfile());
            level = mc.level;
            style = null;
        }
        // far below the world: never close enough to the camera for a name tag
        figure.setPos(mc.player.getX(), -4000.0D, mc.player.getZ());
        if (picked != style) {
            style = picked;
            since = now;
            figure.setItemSlot(EquipmentSlot.MAINHAND, weapon.copy());
        }
        List<Move> seq = sequence(picked, extended);
        float total = 0.0F;
        for (int i = 0; i < seq.size(); i++) {
            total += seq.get(i).duration + (i == seq.size() - 1 ? REST : GAP);
        }
        float ticks = ((now - since) / 50.0F + 8.0F) % total;
        Move move = null;
        float t = 0.0F;
        playing = -1;
        for (int i = 0; i < seq.size(); i++) {
            Move m = seq.get(i);
            float pause = i == seq.size() - 1 ? REST : GAP;
            if (ticks < pause) {
                break; // on guard before this blow
            }
            ticks -= pause;
            if (ticks < m.duration) {
                move = m;
                t = ticks;
                playing = i;
                break;
            }
            ticks -= m.duration;
        }
        figure.tickCount = (int) (now / 50L);
        float yaw = 180.0F - 28.0F + Mth.sin(now / 2400.0F) * 14.0F;
        figure.yBodyRot = yaw;
        figure.yBodyRotO = yaw;
        figure.setYRot(yaw);
        figure.yRotO = yaw;
        figure.yHeadRot = yaw;
        figure.yHeadRotO = yaw;
        figure.setXRot(0.0F);
        figure.xRotO = 0.0F;
        CombatAnimator.preview(figure, move, t);
        try {
            InventoryScreen.renderEntityInInventory(g, x, y, size, new Vector3f(), new Quaternionf().rotateZ(Mth.PI), null, figure);
        } finally {
            CombatAnimator.preview(null, null, 0.0F);
        }
    }
}
