package com.marco.otherside.client.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryInventory;
import com.marco.otherside.accessory.AccessoryPayloads;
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
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The accessory panel drawn to the left of the inventory (survival and the creative inventory tab), in the vanilla
 * container style. Its slots are not menu slots: clicks go to the server ({@link AccessoryPayloads.Click}), or in
 * creative are applied here and sent as {@link AccessoryPayloads.CreativeSet}, like vanilla creative slots.
 * Shift-clicking an accessory in the inventory equips it; shift-clicking a panel slot sends it back.
 */
public final class AccessoryPanel {

    public static final int WIDTH = 30;
    public static final int HEIGHT = 98;
    private static final int GAP = 4;
    // By slot index (back, blade, head, grimoire); drawn head first, then back, blade, grimoire
    private static final int[][] SLOT_POS = {{7, 30}, {7, 52}, {7, 8}, {7, 74}};
    private static final String[] SLOT_NAMES = {"back", "blade", "head", "grimoire"};
    private static final ResourceLocation[] ICONS = {
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/accessory/back.png"),
            ResourceLocation.withDefaultNamespace("textures/item/empty_slot_sword.png"), // vanilla's ghost sword
            ResourceLocation.withDefaultNamespace("textures/item/empty_armor_slot_helmet.png"), // vanilla's ghost helmet
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/accessory/grimoire.png") // the book symbol
    };

    private AccessoryPanel() {
    }

    /** Top-left corner of the panel for {@code screen}, or null when it is not shown there. */
    @Nullable
    private static int[] origin(Screen screen) {
        if (screen instanceof InventoryScreen inventory) {
            if (inventory.getRecipeBookComponent().isVisible()) {
                return null; // the recipe book takes that side
            }
            return new int[]{inventory.getGuiLeft() - WIDTH - GAP, inventory.getGuiTop()};
        }
        if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
            return new int[]{creative.getGuiLeft() - WIDTH - GAP, creative.getGuiTop()};
        }
        return null;
    }

    private static int slotAt(int[] o, double mouseX, double mouseY) {
        for (int i = 0; i < Accessories.SLOTS; i++) {
            int x = o[0] + SLOT_POS[i][0];
            int y = o[1] + SLOT_POS[i][1];
            if (mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17) {
                return i;
            }
        }
        return -1;
    }

    private static boolean inside(int[] o, double mouseX, double mouseY) {
        return mouseX >= o[0] && mouseX < o[0] + WIDTH && mouseY >= o[1] && mouseY < o[1] + HEIGHT;
    }

    // ---------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------

    public static void onRenderBackground(ContainerScreenEvent.Render.Background event) {
        int[] o = origin(event.getContainerScreen());
        LocalPlayer player = Minecraft.getInstance().player;
        if (o == null || player == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        drawPanel(g, o[0], o[1], WIDTH, HEIGHT);
        AccessoryInventory inv = Accessories.of(player);
        int hovered = slotAt(o, event.getMouseX(), event.getMouseY());
        for (int i = 0; i < Accessories.SLOTS; i++) {
            int x = o[0] + SLOT_POS[i][0];
            int y = o[1] + SLOT_POS[i][1];
            drawSlot(g, x, y);
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) {
                g.blit(ICONS[i], x, y, 0, 0, 16, 16, 16, 16);
            } else {
                g.renderItem(stack, x, y);
                g.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
            }
            if (i == hovered) {
                AbstractContainerScreen.renderSlotHighlight(g, x, y, 0);
            }
        }
    }

    /** Vanilla container frame: rounded black outline, white top-left bevel, dark bottom-right bevel. */
    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        int black = 0xFF000000, light = 0xFFFFFFFF, face = 0xFFC6C6C6, shadow = 0xFF555555;
        g.fill(x + 2, y, x + w - 2, y + h, black);
        g.fill(x, y + 2, x + w, y + h - 2, black);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, black);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, light);
        g.fill(x + 1, y + 2, x + 3, y + h - 3, light);
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, shadow);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, shadow);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, face);
        g.fill(x + 2, y + h - 3, x + 3, y + h - 2, face);
        g.fill(x + w - 3, y + 2, x + w - 2, y + 3, face);
    }

    /** Vanilla 18x18 slot: dark top-left edge, white bottom-right edge. */
    private static void drawSlot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8B8B8B);
        g.fill(x - 1, y - 1, x + 17, y, 0xFF373737);
        g.fill(x - 1, y - 1, x, y + 17, 0xFF373737);
        g.fill(x, y + 16, x + 17, y + 17, 0xFFFFFFFF);
        g.fill(x + 16, y, x + 17, y + 17, 0xFFFFFFFF);
    }

    /** The worn accessory under the mouse in the panel of {@code screen} (empty if none). */
    public static ItemStack hoveredStack(Screen screen, double mouseX, double mouseY) {
        int[] o = origin(screen);
        Minecraft mc = Minecraft.getInstance();
        int i = o == null || mc.player == null ? -1 : slotAt(o, mouseX, mouseY);
        return i < 0 ? ItemStack.EMPTY : Accessories.of(mc.player).getStackInSlot(i);
    }

    public static void onRenderPost(ScreenEvent.Render.Post event) {
        int[] o = origin(event.getScreen());
        Minecraft mc = Minecraft.getInstance();
        if (o == null || mc.player == null || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || !screen.getMenu().getCarried().isEmpty() || LevelHud.isShown()) {
            return;
        }
        int i = slotAt(o, event.getMouseX(), event.getMouseY());
        if (i < 0) {
            return;
        }
        ItemStack stack = Accessories.of(mc.player).getStackInSlot(i);
        GuiGraphics g = event.getGuiGraphics();
        if (stack.isEmpty()) {
            g.renderComponentTooltip(mc.font, List.of(
                    Component.translatable("accessory.otherside." + SLOT_NAMES[i]),
                    Component.translatable("accessory.otherside." + SLOT_NAMES[i] + ".hint").withStyle(ChatFormatting.GRAY)
            ), event.getMouseX(), event.getMouseY());
        } else {
            g.renderTooltip(mc.font, stack, event.getMouseX(), event.getMouseY());
        }
    }

    // ---------------------------------------------------------------------
    // Clicks
    // ---------------------------------------------------------------------

    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        Minecraft mc = Minecraft.getInstance();
        int[] o = origin(screen);
        if (o == null || mc.player == null || !(screen instanceof AbstractContainerScreen<?> container)) {
            return;
        }
        if (!inside(o, event.getMouseX(), event.getMouseY())) {
            quickEquip(event, container, mc.player);
            return;
        }
        event.setCanceled(true); // the panel is part of the screen: no dropping the held item through it
        int slot = slotAt(o, event.getMouseX(), event.getMouseY());
        if (slot < 0 || event.getButton() > 1) {
            return;
        }
        if (screen instanceof CreativeModeInventoryScreen) {
            // Creative: the held item only exists on this side, so the result is sent as is
            AccessoryInventory inv = Accessories.of(mc.player);
            var menu = container.getMenu();
            if (inv.click(slot, false, mc.player, menu.getCarried(), menu::setCarried)) {
                PacketDistributor.sendToServer(new AccessoryPayloads.CreativeSet(slot, inv.getStackInSlot(slot)));
            }
        } else {
            PacketDistributor.sendToServer(new AccessoryPayloads.Click(slot, Screen.hasShiftDown()));
        }
    }

    /** Survival inventory: shift-click on an accessory equips it into its free slot. */
    private static void quickEquip(ScreenEvent.MouseButtonPressed.Pre event, AbstractContainerScreen<?> screen, LocalPlayer player) {
        if (!(screen instanceof InventoryScreen) || event.getButton() != 0 || !Screen.hasShiftDown()) {
            return;
        }
        Slot slot = screen.getSlotUnderMouse();
        if (slot != null && slot.hasItem() && Accessories.equip(player, slot.getItem()) >= 0) {
            event.setCanceled(true);
            PacketDistributor.sendToServer(new AccessoryPayloads.QuickEquip(slot.index));
        }
    }

    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        int[] o = origin(event.getScreen());
        if (o != null && inside(o, event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
        }
    }
}
