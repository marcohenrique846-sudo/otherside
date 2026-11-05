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
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The accessory panel drawn to the left of the inventory (survival and the creative inventory tab): a small spirit
 * reliquary (since 1.40.2): a dark frame with a light running round its rim and a gem on top, soul motes drifting up
 * inside, the four slots as sockets joined by a chain, each one glowing in its own colour while something is worn in
 * it; below them, the player's race (a drop of blood for a vampire, a heart for a human, with their Blood) and their
 * Combat Points, explained on hover. Its slots are not menu slots: clicks go to the server ({@link AccessoryPayloads.Click}), or in
 * creative are applied here and sent as {@link AccessoryPayloads.CreativeSet}, like vanilla creative slots.
 * Shift-clicking an accessory in the inventory equips it; shift-clicking a panel slot sends it back.
 */
public final class AccessoryPanel {

    public static final int WIDTH = 30;
    /** The slots' part, then the whole panel with the race and combat below. */
    private static final int SLOTS_HEIGHT = 98;
    public static final int HEIGHT = SLOTS_HEIGHT + 44;
    /** Each slot's glow (back violet, blade silver, head green, grimoire gold). */
    private static final int[] GLOW = {0xB070FF, 0xD8E4F0, 0x5FE87A, 0xFFC850};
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
        float time = player.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        drawPanel(g, o[0], o[1], WIDTH, HEIGHT, time);
        AccessoryInventory inv = Accessories.of(player);
        int hovered = slotAt(o, event.getMouseX(), event.getMouseY());
        // the chain joining the sockets, head to grimoire
        int spine = o[0] + WIDTH / 2;
        g.fill(spine, o[1] + 8, spine + 1, o[1] + 90, 0x602E8C9A);
        for (int i = 0; i < Accessories.SLOTS; i++) {
            int x = o[0] + SLOT_POS[i][0];
            int y = o[1] + SLOT_POS[i][1];
            ItemStack stack = inv.getStackInSlot(i);
            drawSocket(g, x, y, stack.isEmpty() ? -1 : GLOW[i], time + i * 9.0F, i == hovered);
            if (stack.isEmpty()) {
                g.setColor(1.0F, 1.0F, 1.0F, 0.45F);
                g.blit(ICONS[i], x, y, 0, 0, 16, 16, 16, 16);
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                // what is worn floats a little in its socket
                g.pose().pushPose();
                g.pose().translate(0.0F, Mth.sin(time * 0.08F + i) * 0.6F, 0.0F);
                g.renderItem(stack, x, y);
                g.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
                g.pose().popPose();
            }
            if (i == hovered) {
                AbstractContainerScreen.renderSlotHighlight(g, x, y, 0);
            }
        }
        drawInfo(g, o[0], o[1] + SLOTS_HEIGHT, time);
    }

    /** The race and the combat below the slots: a drop of blood (vampire) or a heart (human), and crossed swords. */
    private static void drawInfo(GuiGraphics g, int x, int y, float time) {
        var font = Minecraft.getInstance().font;
        g.fill(x + 5, y, x + WIDTH - 5, y + 1, 0x602E8C9A);
        g.fill(x + WIDTH / 2 - 1, y - 1, x + WIDTH / 2 + 1, y + 2, 0xFF7FE8F0);
        boolean vampire = com.marco.otherside.client.race.RaceClient.race() == com.marco.otherside.race.Race.VAMPIRE;
        int cx = x + WIDTH / 2;
        int iy = y + 5;
        float beat = Math.max(0.0F, Mth.sin(time * 0.25F)) * (Mth.sin(time * 0.25F) > 0.85F ? 1.0F : 0.0F);
        if (vampire) {
            int red = 0xFFC81E3A;
            g.fill(cx - 1, iy, cx + 1, iy + 2, red);
            g.fill(cx - 2, iy + 2, cx + 2, iy + 4, red);
            g.fill(cx - 3, iy + 4, cx + 3, iy + 8, red);
            g.fill(cx - 2, iy + 8, cx + 2, iy + 9, red);
            g.fill(cx - 2, iy + 4, cx - 1, iy + 6, 0xFFFF8090);
        } else {
            int pink = beat > 0.0F ? 0xFFFF8AA0 : 0xFFE05A70;
            g.fill(cx - 3, iy + 1, cx - 1, iy + 2, pink);
            g.fill(cx + 1, iy + 1, cx + 3, iy + 2, pink);
            g.fill(cx - 4, iy + 2, cx + 4, iy + 5, pink);
            g.fill(cx - 3, iy + 5, cx + 3, iy + 6, pink);
            g.fill(cx - 2, iy + 6, cx + 2, iy + 7, pink);
            g.fill(cx - 1, iy + 7, cx + 1, iy + 8, pink);
        }
        String label = vampire ? String.valueOf(com.marco.otherside.client.race.RaceClient.state() != null ? com.marco.otherside.client.race.RaceClient.state().blood() : 0)
                : Component.translatable("race.otherside.race.human.short").getString();
        tiny(g, font, label, cx, iy + 11, vampire ? 0xFFFF7088 : 0xFFC8B8C0);
        // the combat points under crossed swords
        int sy = y + 26;
        var combat = com.marco.otherside.client.combat.CombatClient.state();
        boolean mode = com.marco.otherside.client.combat.CombatClient.mode();
        int steel = mode ? 0xFFFFB08A : 0xFFB8C0C8;
        for (int d = 0; d < 6; d++) {
            g.fill(cx - 3 + d, sy + d, cx - 2 + d, sy + d + 1, steel);
            g.fill(cx + 2 - d, sy + d, cx + 3 - d, sy + d + 1, steel);
        }
        g.fill(cx - 4, sy + 5, cx - 2, sy + 6, 0xFF8A6A40);
        g.fill(cx + 2, sy + 5, cx + 4, sy + 6, 0xFF8A6A40);
        tiny(g, font, String.valueOf(combat != null ? combat.points() : 0), cx, sy + 8, mode ? 0xFFFFC08A : 0xFFB8C0C8);
    }

    private static void tiny(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int cx, int y, int color) {
        String cut = font.plainSubstrByWidth(text, (int) ((WIDTH - 4) / 0.75F));
        g.pose().pushPose();
        g.pose().translate(cx - font.width(cut) * 0.375F, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, cut, 0, 0, color, true);
        g.pose().popPose();
    }

    /**
     * The reliquary's frame: dark and rounded, a teal rim with a light running round it, a gem on top, soul motes
     * drifting up inside.
     */
    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h, float time) {
        int rim = 0xFF1E5A66;
        g.fill(x + 2, y, x + w - 2, y + h, rim);
        g.fill(x, y + 2, x + w, y + h - 2, rim);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, rim);
        g.fillGradient(x + 1, y + 2, x + w - 1, y + h - 2, 0xF0121A22, 0xF0070A10);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, 0xFF2A7480);
        // the light running round the rim
        int perimeter = 2 * (w + h);
        int head = Math.round((time * 1.6F) % perimeter);
        for (int i = 0; i < 18; i++) {
            int p = Math.floorMod(head - i, perimeter);
            int a = (int) ((1.0F - i / 18.0F) * 230);
            int px;
            int py;
            if (p < w) {
                px = x + p;
                py = y;
            } else if (p < w + h) {
                px = x + w - 1;
                py = y + p - w;
            } else if (p < 2 * w + h) {
                px = x + w - 1 - (p - w - h);
                py = y + h - 1;
            } else {
                px = x;
                py = y + h - 1 - (p - 2 * w - h);
            }
            g.fill(px, py, px + 1, py + 1, a << 24 | 0x9FF6FF);
        }
        // soul motes drifting up
        for (int i = 0; i < 7; i++) {
            float life = ((time * 0.4F + i * 23.0F) % h) / h;
            int mx = x + 3 + Math.floorMod(i * 11 + (int) (Mth.sin(time * 0.05F + i) * 2.0F), w - 6);
            int my = y + h - 3 - Math.round(life * (h - 6));
            int a = (int) (Mth.sin(life * Mth.PI) * 120.0F);
            g.fill(mx, my, mx + 1, my + 1, a << 24 | 0x8FF0FF);
        }
        // the gem on top
        float pulse = 0.5F + 0.5F * Mth.sin(time * 0.12F);
        int cx = x + w / 2;
        int gem = lerp(0x3FB8D0, 0xB8FBFF, pulse) | 0xFF000000;
        g.fill(cx - 1, y - 2, cx + 1, y - 1, gem);
        g.fill(cx - 2, y - 1, cx + 2, y + 1, gem);
        g.fill(cx - 1, y + 1, cx + 1, y + 2, gem);
        g.fill(cx - 1, y - 1, cx, y, 0xFFFFFFFF);
    }

    /**
     * A socket for a slot: a dark well with a teal bevel; something worn in it ({@code glow} its colour, -1: empty) makes
     * it glow, breathing.
     */
    private static void drawSocket(GuiGraphics g, int x, int y, int glow, float time, boolean hot) {
        g.fill(x - 2, y - 2, x + 18, y + 18, 0xFF0A1218);
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF05080C);
        g.fill(x - 2, y - 2, x + 18, y - 1, 0xFF2A6A78);
        g.fill(x - 2, y - 2, x - 1, y + 18, 0xFF2A6A78);
        g.fill(x - 1, y + 17, x + 18, y + 18, 0xFF11303A);
        g.fill(x + 17, y - 1, x + 18, y + 18, 0xFF11303A);
        if (glow >= 0) {
            float breathe = 0.6F + 0.4F * Mth.sin(time * 0.1F);
            for (int r = 0; r < 4; r++) {
                int a = (int) ((4 - r) * 14 * breathe);
                g.fill(x + r, y + r, x + 16 - r, y + 16 - r, a << 24 | glow);
            }
            g.fill(x - 2, y - 2, x + 18, y - 1, (int) (180 * breathe) << 24 | glow);
        }
        if (hot) {
            g.renderOutline(x - 2, y - 2, 20, 20, 0xFF9FF6FF);
        }
    }

    private static int lerp(int a, int b, float t) {
        int r = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int gr = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int bl = Math.round(Mth.lerp(t, a & 255, b & 255));
        return r << 16 | gr << 8 | bl;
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
            int my = event.getMouseY();
            int mx = event.getMouseX();
            if (mx >= o[0] && mx < o[0] + WIDTH && my >= o[1] + SLOTS_HEIGHT && my < o[1] + HEIGHT) {
                var race = com.marco.otherside.client.race.RaceClient.race();
                var raceState = com.marco.otherside.client.race.RaceClient.state();
                var combat = com.marco.otherside.client.combat.CombatClient.state();
                java.util.List<Component> lines = new java.util.ArrayList<>();
                lines.add(Component.translatable("race.otherside.panel.race", Component.translatable("race.otherside.race." + race.key()))
                        .withStyle(race == com.marco.otherside.race.Race.VAMPIRE ? ChatFormatting.RED : ChatFormatting.WHITE));
                if (race == com.marco.otherside.race.Race.VAMPIRE) {
                    lines.add(Component.translatable("race.otherside.blood", raceState != null ? raceState.blood() : 0).withStyle(ChatFormatting.DARK_RED));
                }
                lines.add(Component.translatable("race.otherside.panel.combat", combat != null ? combat.points() : 0).withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("race.otherside.panel.hint").withStyle(ChatFormatting.GRAY));
                event.getGuiGraphics().renderComponentTooltip(mc.font, lines, mx, my);
            }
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
