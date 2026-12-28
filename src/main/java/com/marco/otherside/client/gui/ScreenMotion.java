package com.marco.otherside.client.gui;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.AtlasPagesScreen;
import com.marco.otherside.client.IslandLoadingScreen;
import com.marco.otherside.client.MitDialogueScreen;
import com.marco.otherside.client.ParticleSettingsScreen;
import com.marco.otherside.client.PlazaShopScreen;
import com.marco.otherside.client.SafChatScreen;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.client.city.CityShopScreen;
import com.marco.otherside.client.clockwork.CamScreen;
import com.marco.otherside.client.clockwork.ClockMachineScreen;
import com.marco.otherside.client.computer.ComputerCaseScreen;
import com.marco.otherside.client.computer.ComputerScreen;
import com.marco.otherside.client.computer.HoloChatScreen;
import com.marco.otherside.client.cyber.SurgeryScreen;
import com.marco.otherside.client.energy.ElectricFurnaceScreen;
import com.marco.otherside.client.energy.SolarPanelScreen;
import com.marco.otherside.client.hearth.HearthTalk;
import com.marco.otherside.client.hearth.WorldCardsScreen;
import com.marco.otherside.client.injury.BandageScreen;
import com.marco.otherside.client.magic.BuildModeScreen;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.client.magic.MorphMenuScreen;
import com.marco.otherside.client.nether.DragonScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * 1.97.0: what every menu of the mod does the same way, whatever it draws:
 * <ul>
 *   <li>it comes in growing out of the middle, a little past its size and back, fading in (the menus that open in a way of
 *       their own are left to it), and goes away shrinking and fading, quicker than it came;</li>
 *   <li>a click spreads a ring of the menu's colour from the mouse;</li>
 *   <li>in the menus with slots, a frame glides from slot to slot after the mouse, and an item that lands in one leaves a
 *       ring and a few sparks.</li>
 * </ul>
 */
public final class ScreenMotion {

    private static final float IN_MS = 260.0F;
    private static final float OUT_MS = 150.0F;

    /** The menu on the screen, and when it came. */
    @Nullable
    private static Screen current;
    private static long since;
    private static boolean moved;
    /** The menu that just closed, still shrinking away. */
    @Nullable
    private static Screen ghost;
    private static long ghostAt;
    /** What the slots held the last frame. */
    private static final Map<Integer, ItemStack> HELD = new HashMap<>();

    private ScreenMotion() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ScreenMotion::before);
        bus.addListener(ScreenMotion::after);
        bus.addListener(ScreenMotion::pressed);
        bus.addListener(ScreenMotion::closing);
        bus.addListener(ScreenMotion::overHud);
    }

    private static boolean ours(@Nullable Screen screen) {
        return screen != null && screen.getClass().getName().startsWith("com.marco.otherside.") && !(screen instanceof IslandLoadingScreen);
    }

    /** Whether the menu opens in a way of its own. */
    private static boolean ownEntrance(Screen s) {
        return s instanceof MagicScreen || s instanceof CityShopScreen || s instanceof PlazaShopScreen || s instanceof StarAtlasScreen
                || s instanceof AtlasPagesScreen || s instanceof SurgeryScreen || s instanceof ComputerScreen || s instanceof HoloChatScreen
                || s instanceof BuildModeScreen || s instanceof WorldCardsScreen || s instanceof MitDialogueScreen || s instanceof SafChatScreen
                || s instanceof MorphMenuScreen;
    }

    /** Whether the menu can be drawn once more after it closed (it only draws, and holds nothing that is gone by then). */
    private static boolean leaves(Screen s) {
        return s instanceof MagicScreen || s instanceof PlazaShopScreen || s instanceof CamScreen || s instanceof ClockMachineScreen
                || s instanceof ComputerCaseScreen || s instanceof ElectricFurnaceScreen || s instanceof SolarPanelScreen || s instanceof BandageScreen
                || s instanceof MorphMenuScreen || s instanceof DragonScreen || s instanceof ParticleSettingsScreen || s instanceof HearthTalk.TradeScreen;
    }

    /** The menu's own colour, for its buttons and what a click leaves. */
    public static int accent(@Nullable Screen s) {
        if (s instanceof MagicScreen) {
            return MagicScreen.accent();
        }
        if (s instanceof CamScreen || s instanceof ClockMachineScreen) {
            return 0xF7D486;
        }
        if (s instanceof ElectricFurnaceScreen || s instanceof SolarPanelScreen || s instanceof ComputerCaseScreen || s instanceof ComputerScreen
                || s instanceof HoloChatScreen || s instanceof SurgeryScreen || s instanceof CityShopScreen) {
            return 0x2EE6FF;
        }
        if (s instanceof MorphMenuScreen || s instanceof SafChatScreen || s instanceof ParticleSettingsScreen) {
            return 0x7FF09A;
        }
        if (s instanceof BandageScreen) {
            return 0xFF8A7A;
        }
        if (s instanceof DragonScreen dragon) {
            return dragon.accent();
        }
        if (s instanceof AtlasPagesScreen || s instanceof StarAtlasScreen) {
            return 0xFFE0A0;
        }
        return 0xE8D8FF;
    }

    // ---------------------------------------------------------------------
    // Coming in
    // ---------------------------------------------------------------------

    private static void before(ScreenEvent.Render.Pre event) {
        Screen screen = event.getScreen();
        if (!ours(screen)) {
            return;
        }
        Motion.frame();
        Motion.mouseX = event.getMouseX();
        Motion.mouseY = event.getMouseY();
        ghost = null;
        if (current != screen) {
            current = screen;
            since = Util.getMillis();
            Motion.forget();
            HELD.clear();
        }
        float t = (Util.getMillis() - since) / IN_MS;
        moved = t < 1.0F && !ownEntrance(screen);
        if (moved) {
            begin(event.getGuiGraphics(), screen, 0.9F + 0.1F * Motion.back(t), (1.0F - Motion.out(t)) * 12.0F, Motion.smooth(t * 1.7F));
        }
    }

    private static void after(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (!ours(screen)) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        if (moved) {
            end(g);
            moved = false;
        }
        if (screen instanceof AbstractContainerScreen<?> menu && !(screen instanceof HearthTalk.TradeScreen)) {
            slots(g, menu);
        }
        Motion.drawOver(g);
    }

    private static void begin(GuiGraphics g, Screen s, float scale, float down, float alpha) {
        g.flush();
        g.pose().pushPose();
        g.pose().translate(s.width / 2.0F, s.height / 2.0F + down, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-s.width / 2.0F, -s.height / 2.0F, 0.0F);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
    }

    private static void end(GuiGraphics g) {
        g.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }

    /** The dark behind a menu: the whole window, however the menu itself is growing or sliding. */
    public static void dim(GuiGraphics g, Screen s) {
        g.pose().pushPose();
        g.pose().last().pose().identity();
        g.fillGradient(0, 0, s.width, s.height, 0xC0101010, 0xD0101010);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------------
    // Going out
    // ---------------------------------------------------------------------

    private static void closing(ScreenEvent.Closing event) {
        Screen screen = event.getScreen();
        if (current == screen) {
            current = null;
        }
        if (ours(screen) && leaves(screen)) {
            ghost = screen;
            ghostAt = Util.getMillis();
        }
    }

    private static void overHud(RenderGuiEvent.Post event) {
        Screen s = ghost;
        if (s == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = (Util.getMillis() - ghostAt) / OUT_MS;
        if (t >= 1.0F || mc.screen != null || mc.level == null || mc.player == null) {
            ghost = null;
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        Motion.frame();
        begin(g, s, 1.0F - 0.08F * t * t, 10.0F * t * t, (1.0F - t) * (1.0F - t * 0.4F));
        try {
            s.render(g, -10000, -10000, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        } catch (RuntimeException e) {
            OtherSide.LOGGER.warn("A menu could not be drawn going away", e);
            ghost = null;
        }
        end(g);
    }

    // ---------------------------------------------------------------------
    // The mouse
    // ---------------------------------------------------------------------

    private static void pressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen s = event.getScreen();
        if (ours(s) && event.getButton() <= 1) {
            Motion.ripple((float) event.getMouseX(), (float) event.getMouseY(), accent(s), 15.0F);
        }
    }

    private static void slots(GuiGraphics g, AbstractContainerScreen<?> menu) {
        int left = menu.getGuiLeft();
        int top = menu.getGuiTop();
        int accent = accent(menu);
        boolean settled = Util.getMillis() - since > 500L; // (what the server sends first is what was there already)
        for (Slot slot : menu.getMenu().slots) {
            ItemStack now = slot.getItem();
            ItemStack was = HELD.put(slot.index, now.copy());
            if (settled && was != null && !now.isEmpty() && (!ItemStack.isSameItem(was, now) || was.getCount() < now.getCount()) && slot.isActive()) {
                float x = left + slot.x + 8.0F;
                float y = top + slot.y + 8.0F;
                Motion.ripple(x, y, accent, 13.0F);
                Motion.burst(x, y, accent, 6, 55.0F);
            }
        }
        Slot over = menu.getSlotUnderMouse();
        float on = Motion.hover("slot.on", over != null);
        if (over != null) {
            if (on < 0.05F) { // out of nowhere: it lights up where the mouse is
                Motion.set("slot.x", over.x);
                Motion.set("slot.y", over.y);
            }
            slotX = over.x;
            slotY = over.y;
        }
        float x = left + Motion.spring("slot.x", slotX, slotX, 520.0F, 34.0F);
        float y = top + Motion.spring("slot.y", slotY, slotY, 520.0F, 34.0F);
        if (on > 0.01F) {
            float out = 1.5F + (1.0F - Math.min(1.0F, on)) * 5.0F + 0.5F * Mth.sin(Motion.time() * 5.0F);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 260.0F);
            corners(g, x - out, y - out, x + 16.0F + out, y + 16.0F + out, 5.0F, Motion.alpha(Math.min(1.0F, on), accent));
            g.pose().popPose();
        }
    }

    private static int slotX;
    private static int slotY;

    /** The four corners of a frame. */
    public static void corners(GuiGraphics g, float x0, float y0, float x1, float y1, float arm, int color) {
        for (int i = 0; i < 4; i++) {
            float cx = (i & 1) == 0 ? x0 : x1 - 1.0F;
            float cy = i < 2 ? y0 : y1 - 1.0F;
            float hx = (i & 1) == 0 ? x0 : x1 - arm;
            float vy = i < 2 ? y0 : y1 - arm;
            Motion.box(g, hx, cy, hx + arm, cy + 1.0F, color);
            Motion.box(g, cx, vy, cx + 1.0F, vy + arm, color);
        }
    }
}
