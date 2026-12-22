package com.marco.otherside.client.hearth;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.entity.HearthVillagerEntity;
import com.marco.otherside.hearth.village.Mood;
import com.marco.otherside.hearth.village.Personality;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/**
 * 1.88.0: the merchants of the Hearthlands speak through a panel of their own, not over their heads nor in the chat.
 * Looking at one up close shows it above the hotbar (a portrait, their name and trade, how they feel, and what they say,
 * typed out); trading with one shows it over the trading window ({@link TradeScreen}).
 */
public final class HearthTalk {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "hearth_talk");

    private static HearthVillagerEntity shown;
    private static String lineKey = "";
    private static long lineStart;
    private static float fade;
    private static long lastSeen;
    private static HearthVillagerEntity clicked;
    private static long clickedAt;

    private HearthTalk() {
    }

    /** What {@code v} is saying now: a line of their nature, or of the moment when it is not their usual mood. */
    static String lineOf(HearthVillagerEntity v, long time) {
        Personality p = v.personality();
        Mood m = v.mood();
        int n = (int) Math.floorMod(v.getId() * 7L + time / 160L, 3L);
        return m == Mood.of(p) ? "villager.otherside.line." + p.key + "." + n : "villager.otherside.say." + m.key + "." + n;
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            fade = 0.0F;
            return;
        }
        long time = mc.level.getGameTime();
        if (mc.crosshairPickEntity instanceof HearthVillagerEntity v && v.distanceTo(mc.player) < 7.0F && v.isAlive()) {
            if (v != shown) {
                shown = v;
                lineKey = "";
            }
            lastSeen = time;
        }
        boolean on = shown != null && shown.isAlive() && time - lastSeen < 30;
        fade = Mth.clamp(fade + (on ? 0.12F : -0.12F), 0.0F, 1.0F);
        if (fade <= 0.0F || shown == null) {
            return;
        }
        String key = lineOf(shown, time);
        if (!key.equals(lineKey)) {
            lineKey = key;
            lineStart = time;
        }
        float ease = fade * fade * (3.0F - 2.0F * fade);
        int w = 236;
        int h = 54;
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() - 80 - h + Math.round((1.0F - ease) * 10.0F); // above the action bar (the village's name)
        panel(g, mc.font, shown, x, y, w, h, time - lineStart + delta.getGameTimeDeltaPartialTick(false), ease, -1, -1);
    }

    /**
     * Draws a villager's panel at {@code (x, y)}: the portrait in a frame, the name and trade, the mood, and the line
     * typed out over {@code age} ticks.
     */
    static void panel(GuiGraphics g, Font font, HearthVillagerEntity v, int x, int y, int w, int h, float age, float alpha,
                      int mouseX, int mouseY) {
        int a = Math.round(alpha * 255.0F) << 24;
        Mood mood = v.mood();
        // a frame of two shades with the mood's colour along the top
        g.fill(x, y, x + w, y + h, a | 0x15101F);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, a | 0x2A2142);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, (Math.round(alpha * 230.0F) << 24) | 0x1D1730);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, a | mood.color);
        // the portrait
        int px = x + 4;
        int py = y + 5;
        int ps = h - 9;
        g.fill(px, py, px + ps, py + ps, a | 0x0E0A18);
        g.fill(px + 1, py + 1, px + ps - 1, py + ps - 1, a | 0x3A2F5A);
        if (alpha > 0.6F) {
            g.enableScissor(px + 1, py + 1, px + ps - 1, py + ps - 1);
            float mx = mouseX < 0 ? px + ps / 2.0F + Mth.sin(age * 0.03F) * 12.0F : mouseX;
            float my = mouseY < 0 ? py + 6.0F : mouseY;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px + 1, py - 4, px + ps - 1, py + ps + 26, 26, 0.0625F, mx, my, v);
            g.disableScissor();
        }
        int tx = px + ps + 6;
        int tw = x + w - 6 - tx;
        Component name = Component.literal(v.villagerName()).withStyle(ChatFormatting.BOLD);
        Component job = Component.translatable("entity.minecraft.villager." + v.job().skin).withStyle(ChatFormatting.GRAY);
        g.drawString(font, name, tx, y + 6, 0xFFFFFF | a, true);
        g.drawString(font, job, tx + font.width(name) + 5, y + 6, 0xFFFFFF | a, false);
        Component feel = Component.literal(mood.glyph + " ").append(Component.translatable("villager.otherside.mood." + mood.key))
                .append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable("villager.otherside.personality." + v.personality().key).withStyle(v.personality().color));
        g.drawString(font, feel, tx, y + 17, mood.color | a, false);
        // the line, typed out a couple of letters a tick
        String full = Component.translatable(lineOf(v, v.level().getGameTime())).getString();
        int shownChars = Math.min(full.length(), (int) (age * 2.2F));
        String part = "\u201C" + full.substring(0, shownChars) + (shownChars >= full.length() ? "\u201D" : "");
        List<FormattedCharSequence> lines = font.split(FormattedText.of(part), tw);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(font, lines.get(i), tx, y + 29 + i * 10, 0xEDE4FF | a, false);
        }
    }

    // ------------------------------------------------------------------ the trading window

    /** Remembers the merchant just clicked (the trading window that opens next is theirs). */
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide && event.getTarget() instanceof HearthVillagerEntity v) {
            clicked = v;
            clickedAt = System.currentTimeMillis();
        }
    }

    public static void onScreenOpen(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof MerchantScreen ms && !(ms instanceof TradeScreen) && clicked != null
                && System.currentTimeMillis() - clickedAt < 3000L && Minecraft.getInstance().player != null) {
            event.setNewScreen(new TradeScreen(ms.getMenu(), Minecraft.getInstance().player.getInventory(), ms.getTitle(), clicked));
            clicked = null;
        }
    }

    /** The trading window with the merchant's panel over it (or at the top of the screen, if there is no room). */
    public static final class TradeScreen extends MerchantScreen {
        private final HearthVillagerEntity villager;
        private final long opened;

        public TradeScreen(MerchantMenu menu, Inventory inventory, Component title, HearthVillagerEntity villager) {
            super(menu, inventory, title);
            this.villager = villager;
            this.opened = villager.level().getGameTime();
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, mouseX, mouseY, partialTick);
            int w = Math.min(imageWidth, 276);
            int h = 50;
            int x = leftPos;
            int y = topPos - h - 4;
            if (y < 2) {
                y = 2;
                x = 4;
                w = Math.min(w, leftPos - 8);
                if (w < 150) {
                    return;
                }
            }
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 300.0F);
            float age = villager.level().getGameTime() - opened + partialTick;
            panel(g, font, villager, x, y, w, h, age, Mth.clamp(age / 6.0F, 0.0F, 1.0F), mouseX, mouseY);
            g.pose().popPose();
        }
    }
}
