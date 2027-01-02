package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.item.SectionMarkerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The banners over the sections of the mod's creative tab (see {@link SectionMarkerItem}): each section's first row is
 * a picture across the whole row (the Spirit Dimension's night for the main part, a circuit board for technology, gears for the clockwork, a wall of the bunker, the Eden's vault) with
 * its name on a dark plate at the left. The invisible markers under them show no tooltip and cannot be clicked.
 */
public final class CreativeSections {

    public static final String[] IDS = {"otherside", "tech", "clockwork", "bunker", "eden"};

    private CreativeSections() {
    }

    private static ResourceLocation banner(String id) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/creative/banner_" + id + ".png");
    }

    public static void onRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen)) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        var slots = screen.getMenu().slots;
        for (int i = 0; i < Math.min(45, slots.size()); i++) {
            Slot slot = slots.get(i);
            int section = SectionMarkerItem.headerOf(slot.getItem());
            if (section < 0 || section >= IDS.length) {
                continue;
            }
            int x = screen.getGuiLeft() + slot.x - 1;
            int y = screen.getGuiTop() + slot.y - 1;
            int w = SectionMarkerItem.COLUMNS * 18;
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 100.0F);
            g.blit(banner(IDS[section]), x, y, 0, 0, w, 18, w, 18);
            Component name = Component.translatable("creative.otherside.section." + IDS[section]);
            int tw = font.width(name);
            g.fill(x + 2, y + 2, x + tw + 10, y + 16, 0xD0101826);
            g.renderOutline(x + 2, y + 2, tw + 8, 14, section == 4 ? 0xFFF0788A : section == 3 ? 0xFFF0BB26 : section == 2 ? 0xFFE0B050 : section == 1 ? 0xFF2EE6FF : 0xFFB070F0);
            g.drawString(font, name, x + 6, y + 5, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
    }

    /** No tooltip for the markers. */
    public static void onTooltip(RenderTooltipEvent.Pre event) {
        if (SectionMarkerItem.isMarker(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    /** No picking a marker out of the tab (with the mouse or a hotbar key). */
    public static void onMouse(ScreenEvent.MouseButtonPressed.Pre event) {
        if (overMarker(event.getScreen())) {
            event.setCanceled(true);
        }
    }

    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (overMarker(event.getScreen())) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.keyInventory.matches(event.getKeyCode(), event.getScanCode())) {
                return; // closing the screen is fine
            }
            for (var key : mc.options.keyHotbarSlots) {
                if (key.matches(event.getKeyCode(), event.getScanCode())) {
                    event.setCanceled(true);
                    return;
                }
            }
            if (mc.options.keyDrop.matches(event.getKeyCode(), event.getScanCode()) || mc.options.keySwapOffhand.matches(event.getKeyCode(), event.getScanCode())) {
                event.setCanceled(true);
            }
        }
    }

    private static boolean overMarker(net.minecraft.client.gui.screens.Screen screen) {
        if (!(screen instanceof CreativeModeInventoryScreen creative)) {
            return false;
        }
        Slot slot = creative.getSlotUnderMouse();
        ItemStack stack = slot == null ? ItemStack.EMPTY : slot.getItem();
        return SectionMarkerItem.isMarker(stack);
    }
}
