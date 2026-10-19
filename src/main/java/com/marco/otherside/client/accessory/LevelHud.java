package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryLevel;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The accessory level panel: in any inventory screen, holding the level key (G) with the mouse over an accessory (in
 * the inventory or in the accessory panel) shows, in place of its tooltip, its level, an experience bar like the
 * vanilla one, how much is left to the next level and what each level gives. Accessory tooltips get a line with the
 * level and the key to hold.
 */
public final class LevelHud {

    /** Held in an inventory screen over an accessory (GUI only, so it never clashes with the in-game G of the tentacles). */
    public static final KeyMapping KEY = new KeyMapping("key.otherside.accessory_level", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.otherside");

    private static final ResourceLocation BAR_BACKGROUND = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation BAR_PROGRESS = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");
    private static final int BAR_WIDTH = 182;
    private static final int PAD = 6;
    private static final int WIDTH = BAR_WIDTH + PAD * 2;

    /** Development aid ({@code LevelDemo}): shows the panel for this stack at the given spot, key and mouse aside. */
    public static ItemStack forcedStack = ItemStack.EMPTY;
    public static int forcedX;
    public static int forcedY;

    /** The accessory whose panel is shown this frame (empty when none). */
    private static ItemStack shown = ItemStack.EMPTY;

    private LevelHud() {
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    /** True while the panel replaces the hovered accessory's tooltip. */
    public static boolean isShown() {
        return !shown.isEmpty();
    }

    public static boolean isAccessory(ItemStack stack) {
        return !stack.isEmpty() && (Accessories.fits(Accessories.BACK, stack) || Accessories.fits(Accessories.BLADE, stack));
    }

    private static boolean keyDown() {
        InputConstants.Key key = KEY.getKey();
        return key.getType() == InputConstants.Type.KEYSYM && key.getValue() >= 0
                && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
    }

    /** Before the screen draws: decide whether the panel replaces the tooltip this frame. */
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        shown = forcedStack.isEmpty() ? hovered(event.getScreen(), event.getMouseX(), event.getMouseY()) : forcedStack;
        if (forcedStack.isEmpty() && !keyDown()) {
            shown = ItemStack.EMPTY;
        }
    }

    private static ItemStack hovered(Screen screen, double mouseX, double mouseY) {
        if (!(screen instanceof AbstractContainerScreen<?> container) || !container.getMenu().getCarried().isEmpty()) {
            return ItemStack.EMPTY;
        }
        Slot slot = container.getSlotUnderMouse();
        if (slot != null && isAccessory(slot.getItem())) {
            return slot.getItem();
        }
        ItemStack worn = AccessoryPanel.hoveredStack(screen, mouseX, mouseY);
        return isAccessory(worn) ? worn : ItemStack.EMPTY;
    }

    /** The panel stands in for the accessory's tooltip. */
    public static void onTooltip(RenderTooltipEvent.Pre event) {
        if (isShown()) {
            event.setCanceled(true);
        }
    }

    public static void onRenderPost(ScreenEvent.Render.Post event) {
        if (!isShown()) {
            return;
        }
        boolean forced = !forcedStack.isEmpty();
        draw(event.getGuiGraphics(), shown, forced ? forcedX : event.getMouseX() + 12, forced ? forcedY : event.getMouseY() - 12,
                event.getScreen().width, event.getScreen().height);
    }

    /** Tooltip of an accessory: its level and the key that opens the panel. */
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!isAccessory(stack)) {
            return;
        }
        AccessoryLevel level = AccessoryLevel.of(stack);
        int max = AccessoryLevel.maxLevel(stack.getItem());
        List<Component> lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        lines.add(at, Component.translatable("accessory_level.otherside.tooltip", level.level(), max).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("accessory_level.otherside.hold", KEY.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));
    }

    // ---------------------------------------------------------------------
    // The panel
    // ---------------------------------------------------------------------

    private static void draw(GuiGraphics g, ItemStack stack, int x, int y, int screenWidth, int screenHeight) {
        Font font = Minecraft.getInstance().font;
        Item item = stack.getItem();
        String id = BuiltInRegistries.ITEM.getKey(item).getPath();
        AccessoryLevel level = AccessoryLevel.of(stack);
        int max = AccessoryLevel.maxLevel(item);
        int need = AccessoryLevel.xpToNext(item, level.level());

        // What each level gives (unlocked ones bright), or that this one does not evolve yet
        List<FormattedCharSequence> perks = new ArrayList<>();
        List<Integer> perkColors = new ArrayList<>();
        if (max <= 1) {
            for (FormattedCharSequence line : font.split(Component.translatable("accessory_level.otherside.no_evolution"), BAR_WIDTH)) {
                perks.add(line);
                perkColors.add(0xFFAAAAAA);
            }
        } else {
            for (int l = 1; l <= max; l++) {
                boolean unlocked = l <= level.level();
                Component line = Component.translatable("accessory_level.otherside.perk",
                        Component.literal(unlocked ? "✔" : "✖"), l, Component.translatable("accessory_level.otherside." + id + "." + l));
                for (FormattedCharSequence part : font.split(line, BAR_WIDTH)) {
                    perks.add(part);
                    perkColors.add(unlocked ? 0xFFE8E8E8 : 0xFF707070);
                }
            }
        }
        Component bribe = Component.translatable("accessory_level.otherside.bribe");
        boolean showBribe = !level.isMax(item);

        int height = PAD + 16 + 6 + 10 + 5 + 4 + 10 + 6 + perks.size() * 10 + (showBribe ? 12 : 0) + PAD - 2;
        x = Math.max(4, Math.min(x, screenWidth - WIDTH - 4));
        y = Math.max(4, Math.min(y, screenHeight - height - 4));

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 400.0F);
        TooltipRenderUtil.renderTooltipBackground(g, x, y, WIDTH, height, 0);
        int cx = x + PAD;
        int cy = y + PAD;

        // Item and name, level on the right
        g.renderItem(stack, cx, cy);
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F); // above the item
        g.drawString(font, stack.getHoverName().copy().withStyle(stack.getRarity().getStyleModifier()), cx + 20, cy + 4, 0xFFFFFFFF);
        Component levelOf = Component.translatable("accessory_level.otherside.level_of", level.level(), max);
        g.drawString(font, levelOf, x + WIDTH - PAD - font.width(levelOf), cy + 4, 0xFFFFAA00);
        cy += 16 + 6;

        // Level number in the vanilla experience style, then the bar
        Component title = Component.translatable("accessory_level.otherside.level", level.level());
        int tx = x + (WIDTH - font.width(title)) / 2;
        for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            g.drawString(font, title, tx + o[0], cy + o[1], 0xFF000000, false);
        }
        g.drawString(font, title, tx, cy, 0xFF80FF20, false);
        cy += 10;
        g.blitSprite(BAR_BACKGROUND, cx, cy, BAR_WIDTH, 5);
        int filled = need > 0 ? Math.min(BAR_WIDTH, level.xp() * BAR_WIDTH / need) : (level.level() >= max && max > 1 ? BAR_WIDTH : 0);
        if (filled > 0) {
            g.blitSprite(BAR_PROGRESS, BAR_WIDTH, 5, 0, 0, cx, cy, filled, 5);
        }
        cy += 5 + 4;
        Component progress;
        int progressColor;
        if (need > 0) {
            String key = "accessory_level.otherside." + id + ".xp";
            progress = Component.translatableWithFallback(key, level.xp() + " / " + need + " XP", level.xp(), need);
            progressColor = 0xFFB0B0B0;
        } else {
            progress = Component.translatable(max > 1 ? "accessory_level.otherside.max" : "accessory_level.otherside.base");
            progressColor = max > 1 ? 0xFFFFAA00 : 0xFF909090;
        }
        g.drawString(font, progress, x + (WIDTH - font.width(progress)) / 2, cy, progressColor);
        cy += 10 + 6;

        for (int i = 0; i < perks.size(); i++) {
            g.drawString(font, perks.get(i), cx, cy, perkColors.get(i));
            cy += 10;
        }
        if (showBribe) {
            cy += 2;
            g.drawString(font, bribe, cx, cy, 0xFFFF55FF);
        }
        g.pose().popPose();
        g.pose().popPose();
    }
}
