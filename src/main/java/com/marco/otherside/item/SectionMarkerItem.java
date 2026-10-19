package com.marco.otherside.item;

import com.marco.otherside.OtherSide;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/**
 * Lays out the mod's creative tab in sections, each starting on a row of its own under a banner (drawn by
 * client/CreativeSections): an invisible marker item holds that row (the banner's, then empty ones to fill it) and
 * pads the end of each section so the next starts on a new row. The markers cannot be picked from the tab and vanish
 * if one ever reaches an inventory.
 */
public class SectionMarkerItem extends Item {

    /** The marker's number: a section's banner from {@link #HEADER} up, blanks below. */
    public static final int HEADER = 1000;
    public static final int COLUMNS = 9;

    /** The sections, in order: their banner's id and their items. */
    public record Section(String id, List<Supplier<ItemStack>> items) {
    }

    public SectionMarkerItem(Properties properties) {
        super(properties);
    }

    public static boolean isMarker(ItemStack stack) {
        return stack.getItem() instanceof SectionMarkerItem;
    }

    /** The section a banner marker heads (-1: a blank). */
    public static int headerOf(ItemStack stack) {
        int n = stack.getOrDefault(OtherSide.SECTION.get(), 0);
        return isMarker(stack) && n >= HEADER ? n - HEADER : -1;
    }

    private static ItemStack marker(int n) {
        ItemStack stack = new ItemStack(OtherSide.SECTION_MARKER.get());
        stack.set(OtherSide.SECTION.get(), n);
        return stack;
    }

    /** Fills the tab: for each section a banner row, its items, blanks to the end of the row. */
    public static void fill(CreativeModeTab.Output output, List<Section> sections) {
        int blank = 1;
        for (int s = 0; s < sections.size(); s++) {
            output.accept(marker(HEADER + s), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            for (int i = 1; i < COLUMNS; i++) {
                output.accept(marker(blank++), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            }
            List<Supplier<ItemStack>> items = sections.get(s).items();
            for (Supplier<ItemStack> item : items) {
                output.accept(item.get());
            }
            int rest = (COLUMNS - items.size() % COLUMNS) % COLUMNS;
            for (int i = 0; i < rest; i++) {
                output.accept(marker(blank++), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            }
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide) {
            stack.setCount(0);
        }
    }
}
