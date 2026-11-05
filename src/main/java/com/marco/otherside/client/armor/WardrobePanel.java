package com.marco.otherside.client.armor;

import com.marco.otherside.armor.Wardrobe;
import com.marco.otherside.armor.Wardrobes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The wardrobe, drawn to the right of the inventory (survival and the creative inventory tab): for each part of the
 * body (head to feet) a sub-armor slot (left, under the armor), a cosmetic slot (right, what is shown) and a button
 * that cycles how that part is shown: the cosmetic piece (a sparkle), the real armor (a shield) or nothing (an eye
 * crossed out). Its slots are not menu slots: clicks go to the server ({@link Wardrobes.Click}), or in creative are
 * applied here and sent as {@link Wardrobes.CreativeSet}.
 */
public final class WardrobePanel {

    public static final int WIDTH = 60;
    public static final int HEIGHT = 102;
    private static final int GAP = 4;
    private static final int TOP = 14;
    private static final int ROW = 21;
    private static final int SUB_X = 6;
    private static final int COSMETIC_X = 27;
    private static final int MODE_X = 47;
    private static final String[] PART_KEYS = {"head", "chest", "legs", "feet"};
    private static final ResourceLocation[] GHOSTS = {
            ResourceLocation.withDefaultNamespace("textures/item/empty_armor_slot_helmet.png"),
            ResourceLocation.withDefaultNamespace("textures/item/empty_armor_slot_chestplate.png"),
            ResourceLocation.withDefaultNamespace("textures/item/empty_armor_slot_leggings.png"),
            ResourceLocation.withDefaultNamespace("textures/item/empty_armor_slot_boots.png")
    };

    private WardrobePanel() {
    }

    @Nullable
    private static int[] origin(Screen screen) {
        if (screen instanceof InventoryScreen inventory) {
            if (inventory.getRecipeBookComponent().isVisible()) {
                return null;
            }
            return new int[]{inventory.getGuiLeft() + inventory.getXSize() + GAP, inventory.getGuiTop()};
        }
        if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
            return new int[]{creative.getGuiLeft() + creative.getXSize() + GAP, creative.getGuiTop()};
        }
        return null;
    }

    /** The wardrobe slot (0-3 sub-armor, 4-7 cosmetic) under the mouse, or -1. */
    private static int slotAt(int[] o, double mouseX, double mouseY) {
        for (int row = 0; row < Wardrobe.PARTS.length; row++) {
            int y = o[1] + TOP + row * ROW;
            if (mouseY >= y - 1 && mouseY < y + 17) {
                if (mouseX >= o[0] + SUB_X - 1 && mouseX < o[0] + SUB_X + 17) {
                    return Wardrobe.subSlot(row);
                }
                if (mouseX >= o[0] + COSMETIC_X - 1 && mouseX < o[0] + COSMETIC_X + 17) {
                    return Wardrobe.cosmeticSlot(row);
                }
            }
        }
        return -1;
    }

    /** The mode button's row under the mouse, or -1. */
    private static int modeAt(int[] o, double mouseX, double mouseY) {
        for (int row = 0; row < Wardrobe.PARTS.length; row++) {
            int x = o[0] + MODE_X;
            int y = o[1] + TOP + row * ROW + 4;
            if (mouseX >= x - 1 && mouseX < x + 10 && mouseY >= y - 1 && mouseY < y + 10) {
                return row;
            }
        }
        return -1;
    }

    private static boolean inside(int[] o, double mouseX, double mouseY) {
        return mouseX >= o[0] && mouseX < o[0] + WIDTH && mouseY >= o[1] && mouseY < o[1] + HEIGHT;
    }

    public static void onRenderBackground(ContainerScreenEvent.Render.Background event) {
        int[] o = origin(event.getContainerScreen());
        LocalPlayer player = Minecraft.getInstance().player;
        if (o == null || player == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        float time = player.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        int x = o[0];
        int y = o[1];
        // the frame: dark wood with a bronze rim, like a wardrobe's door
        g.fill(x + 1, y, x + WIDTH - 1, y + HEIGHT, 0xFF4A3420);
        g.fill(x, y + 1, x + WIDTH, y + HEIGHT - 1, 0xFF4A3420);
        g.fillGradient(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xF0241A12, 0xF0120C08);
        g.fill(x + 2, y + 1, x + WIDTH - 2, y + 2, 0xFFB8894A);
        g.fill(x + WIDTH / 2 - 1, y + TOP - 2, x + WIDTH / 2, y + HEIGHT - 4, 0x40B8894A);
        tiny(g, font, Component.translatable("wardrobe.otherside.sub").getString(), x + SUB_X + 8, y + 4, 0xFFC8A070);
        tiny(g, font, Component.translatable("wardrobe.otherside.cosmetic").getString(), x + COSMETIC_X + 8, y + 4, 0xFFE8C8FF);
        Wardrobe wardrobe = Wardrobes.of(player);
        int hovered = slotAt(o, event.getMouseX(), event.getMouseY());
        int hoveredMode = modeAt(o, event.getMouseX(), event.getMouseY());
        for (int row = 0; row < Wardrobe.PARTS.length; row++) {
            int sy = y + TOP + row * ROW;
            int mode = wardrobe.mode(Wardrobe.PARTS[row]);
            for (int col = 0; col < 2; col++) {
                int slot = col == 0 ? Wardrobe.subSlot(row) : Wardrobe.cosmeticSlot(row);
                int sx = x + (col == 0 ? SUB_X : COSMETIC_X);
                ItemStack stack = wardrobe.getStackInSlot(slot);
                boolean active = col == 0 ? mode != Wardrobe.HIDDEN : mode == Wardrobe.COSMETIC;
                drawSocket(g, sx, sy, col == 0 ? 0xC8A070 : 0xD8A8FF, !stack.isEmpty() && active, time + row * 7 + col * 3, slot == hovered);
                if (stack.isEmpty()) {
                    g.setColor(col == 0 ? 0.9F : 0.85F, col == 0 ? 0.75F : 0.7F, col == 0 ? 0.55F : 1.0F, 0.4F);
                    g.blit(GHOSTS[row], sx, sy, 0, 0, 16, 16, 16, 16);
                    g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                } else {
                    if (!active) {
                        g.setColor(1.0F, 1.0F, 1.0F, 0.45F);
                    }
                    g.renderItem(stack, sx, sy);
                    g.renderItemDecorations(font, stack, sx, sy);
                    g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                }
                if (slot == hovered) {
                    AbstractContainerScreen.renderSlotHighlight(g, sx, sy, 0);
                }
            }
            drawMode(g, x + MODE_X, sy + 4, mode, row == hoveredMode, time);
        }
    }

    private static void tiny(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int cx, int y, int color) {
        String cut = font.plainSubstrByWidth(text, 26);
        g.pose().pushPose();
        g.pose().translate(cx - font.width(cut) * 0.35F, y, 0.0F);
        g.pose().scale(0.7F, 0.7F, 1.0F);
        g.drawString(font, cut, 0, 0, color, true);
        g.pose().popPose();
    }

    private static void drawSocket(GuiGraphics g, int x, int y, int glow, boolean lit, float time, boolean hot) {
        g.fill(x - 2, y - 2, x + 18, y + 18, 0xFF2A1C10);
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0E0906);
        g.fill(x - 2, y - 2, x + 18, y - 1, 0xFF8A6438);
        g.fill(x - 2, y - 2, x - 1, y + 18, 0xFF8A6438);
        if (lit) {
            float breathe = 0.6F + 0.4F * Mth.sin(time * 0.1F);
            for (int r = 0; r < 3; r++) {
                int a = (int) ((3 - r) * 14 * breathe);
                g.fill(x + r, y + r, x + 16 - r, y + 16 - r, a << 24 | glow);
            }
        }
        if (hot) {
            g.renderOutline(x - 2, y - 2, 20, 20, 0xFFFFE0A0);
        }
    }

    /** The mode button: a sparkle (cosmetic), a little shield (the armor) or an eye crossed out (nothing). */
    private static void drawMode(GuiGraphics g, int x, int y, int mode, boolean hot, float time) {
        g.fill(x - 1, y - 1, x + 10, y + 10, hot ? 0xFF6A4A28 : 0xFF2A1C10);
        g.renderOutline(x - 1, y - 1, 11, 11, hot ? 0xFFFFE0A0 : 0xFF8A6438);
        switch (mode) {
            case Wardrobe.COSMETIC -> {
                int c = 0xFF000000 | (int) (200 + 55 * Mth.sin(time * 0.2F)) << 16 | 0xA8FF;
                g.fill(x + 4, y + 1, x + 5, y + 8, c);
                g.fill(x + 1, y + 4, x + 8, y + 5, c);
                g.fill(x + 3, y + 3, x + 6, y + 6, 0xFFFFFFFF);
            }
            case Wardrobe.REAL -> {
                g.fill(x + 2, y + 1, x + 7, y + 6, 0xFFB8C0C8);
                g.fill(x + 3, y + 6, x + 6, y + 7, 0xFFB8C0C8);
                g.fill(x + 4, y + 7, x + 5, y + 8, 0xFFB8C0C8);
                g.fill(x + 4, y + 2, x + 5, y + 6, 0xFF6A7480);
            }
            default -> {
                g.fill(x + 1, y + 3, x + 8, y + 6, 0xFFC8B8A8);
                g.fill(x + 3, y + 3, x + 6, y + 6, 0xFF2A1C10);
                for (int i = 0; i < 8; i++) {
                    g.fill(x + i, y + i, x + i + 1, y + i + 1, 0xFFE04040);
                }
            }
        }
    }

    public static void onRenderPost(ScreenEvent.Render.Post event) {
        int[] o = origin(event.getScreen());
        Minecraft mc = Minecraft.getInstance();
        if (o == null || mc.player == null || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || !screen.getMenu().getCarried().isEmpty()) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        Wardrobe wardrobe = Wardrobes.of(mc.player);
        int row = modeAt(o, event.getMouseX(), event.getMouseY());
        if (row >= 0) {
            int mode = wardrobe.mode(Wardrobe.PARTS[row]);
            String name = mode == Wardrobe.COSMETIC ? "cosmetic" : mode == Wardrobe.REAL ? "real" : "hidden";
            g.renderComponentTooltip(mc.font, List.of(
                    Component.translatable("wardrobe.otherside.mode." + name).withStyle(ChatFormatting.WHITE),
                    Component.translatable("wardrobe.otherside.mode." + name + ".hint").withStyle(ChatFormatting.GRAY),
                    Component.translatable("wardrobe.otherside.mode.click").withStyle(ChatFormatting.DARK_GRAY)
            ), event.getMouseX(), event.getMouseY());
            return;
        }
        int slot = slotAt(o, event.getMouseX(), event.getMouseY());
        if (slot < 0) {
            return;
        }
        ItemStack stack = wardrobe.getStackInSlot(slot);
        boolean sub = slot < Wardrobe.PARTS.length;
        String part = PART_KEYS[slot % Wardrobe.PARTS.length];
        if (stack.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable(sub ? "wardrobe.otherside.sub_slot" : "wardrobe.otherside.cosmetic_slot",
                    Component.translatable("wardrobe.otherside.part." + part)));
            lines.add(Component.translatable(sub ? "wardrobe.otherside.sub_slot.hint" : "wardrobe.otherside.cosmetic_slot.hint")
                    .withStyle(ChatFormatting.GRAY));
            g.renderComponentTooltip(mc.font, lines, event.getMouseX(), event.getMouseY());
        } else {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(mc, stack));
            lines.add(Component.translatable(sub ? "wardrobe.otherside.sub_worn" : "wardrobe.otherside.cosmetic_worn",
                    Math.round(Wardrobes.SUB_SHARE * 100)).withStyle(sub ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE));
            g.renderComponentTooltip(mc.font, lines, event.getMouseX(), event.getMouseY());
        }
    }

    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        Minecraft mc = Minecraft.getInstance();
        int[] o = origin(screen);
        if (o == null || mc.player == null || !(screen instanceof AbstractContainerScreen<?> container)
                || !inside(o, event.getMouseX(), event.getMouseY())) {
            return;
        }
        event.setCanceled(true);
        Wardrobe wardrobe = Wardrobes.of(mc.player);
        int row = modeAt(o, event.getMouseX(), event.getMouseY());
        if (row >= 0) {
            int mode = Math.floorMod(wardrobe.mode(Wardrobe.PARTS[row]) + (event.getButton() == 1 ? -1 : 1), 3);
            wardrobe.setMode(row, mode);
            PacketDistributor.sendToServer(new Wardrobes.Mode(row, mode));
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.4F));
            return;
        }
        int slot = slotAt(o, event.getMouseX(), event.getMouseY());
        if (slot < 0 || event.getButton() > 1) {
            return;
        }
        if (screen instanceof CreativeModeInventoryScreen) {
            var menu = container.getMenu();
            if (wardrobe.click(slot, false, mc.player, menu.getCarried(), menu::setCarried)) {
                PacketDistributor.sendToServer(new Wardrobes.CreativeSet(slot, wardrobe.getStackInSlot(slot)));
            }
        } else {
            PacketDistributor.sendToServer(new Wardrobes.Click(slot, Screen.hasShiftDown()));
        }
    }

    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        int[] o = origin(event.getScreen());
        if (o != null && inside(o, event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
        }
    }
}
