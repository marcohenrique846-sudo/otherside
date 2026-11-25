package com.marco.otherside.client.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The magic system on the client: the player's magic as last sent by the server, the keys (F6: magic screen,
 * V: cast the chosen spell, Alt: the spell menu in front of the player, picked with a right-click; see SpellMenuRenderer) and the HUD beside the hotbar (or in the bottom-left corner when the GUI is too wide for
 * that), shown once magic is unlocked: the chosen spell (darkened while it recharges) with the mana bar and the
 * Magic XP (only its number). It slides away below the screen when magic has not been used for {@link #HUD_IDLE_TICKS} (mana full,
 * nothing recharging, nothing changed) and comes back as soon as it is.
 */
public final class MagicClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "magic_hud");
    public static final KeyMapping SCREEN_KEY = new KeyMapping("key.otherside.magic_screen", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, "key.categories.otherside");
    public static final KeyMapping CAST_KEY = new KeyMapping("key.otherside.magic_cast", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.otherside");

    static final int MANA_COLOR = 0xFF3FD8FF;
    static final int MANA_LIGHT = 0xFFA8F4FF;
    static final int XP_COLOR = 0xFFB86BFF;
    static final int XP_LIGHT = 0xFFE2B8FF;
    private static final int BAR_WIDTH = 56;
    private static final int HUD_WIDTH = 24 + BAR_WIDTH + 32;

    /** Ticks without magic in use before the HUD slides away, and how far it slides. */
    static final int HUD_IDLE_TICKS = 100;
    private static final int HUD_SLIDE = 32;

    private static int idle;
    /** 0: the HUD shown, 1: slid away (this tick and the last, for smooth drawing). */
    private static float hidden = 1.0F;
    private static float hiddenO = 1.0F;
    @Nullable
    private static MagicPayloads.Sync lastSeen;

    @Nullable
    private static MagicPayloads.Sync state;
    /** Alt held (the spell menu open) as last sent to the server; forced open by the demos. */
    private static boolean menuSent;
    private static boolean menuForced;
    /** V pressed with Shapeshift chosen: ticks it has been held (held {@link #MORPH_HOLD} ticks: the shape menu). */
    private static boolean morphPressed;
    /** V pressed with a held spell chosen (Celestial Judgment): the server is told when it is let go. */
    private static boolean holding;
    private static int morphHeld;
    static final int MORPH_HOLD = 6;
    /** Client game time the state arrived (cooldowns count down from it). */
    private static long receivedAt;

    private MagicClient() {
    }

    public static void init() {
        Magic.clientSync = payload -> {
            state = payload;
            Minecraft mc = Minecraft.getInstance();
            receivedAt = mc.level != null ? mc.level.getGameTime() : 0L;
        };
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SCREEN_KEY);
        event.register(CAST_KEY);
        event.register(BuildClicks.UNDO_KEY);
        event.register(BuildClicks.REDO_KEY);
    }

    @Nullable
    static MagicPayloads.Sync state() {
        return state;
    }

    public static boolean unlocked() {
        return state != null && state.unlocked();
    }

    /** Ticks until {@code spell} can be cast again. */
    static int cooldownLeft(Spell spell) {
        Minecraft mc = Minecraft.getInstance();
        if (state == null || mc.level == null) {
            return 0;
        }
        return (int) Math.max(0L, state.cooldowns()[spell.ordinal()] - (mc.level.getGameTime() - receivedAt));
    }

    /** Ticks {@code spell} recharges for us after a cast (shorter with Magic Practice; 0 with the cooldowns off). */
    static int cooldownOf(Spell spell) {
        if (state == null) {
            return spell.cooldown;
        }
        return state.noCooldown() ? 0 : spell.cooldownAt(com.marco.otherside.magic.MagicData.practiceLevel(state.practice()));
    }

    static void send(int action, Spell spell) {
        PacketDistributor.sendToServer(new MagicPayloads.Action(action, spell.ordinal()));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            state = null;
            com.marco.otherside.magic.Missions.client.clear(); // another world: its own structures
            return;
        }
        while (SCREEN_KEY.consumeClick()) {
            // opens without the book too: the magic tab is locked until it is read
            mc.setScreen(new MagicScreen());
        }
        // the spell menu: in front of the player while Alt is held (everyone around sees it)
        boolean menu = unlocked() && mc.screen == null && !mc.player.isSpectator() && (altDown(mc) || menuForced);
        if (menu != menuSent) {
            menuSent = menu;
            SpellMenuRenderer.openOwn(menu);
            PacketDistributor.sendToServer(new com.marco.otherside.magic.SpellMenu.Toggle(menu));
        }
        while (CAST_KEY.consumeClick()) {
            if (unlocked() && mc.screen == null) {
                if (Spell.byIndex(state.selected()) == Spell.MORPH
                        || Spell.byIndex(state.selected()) == Spell.BUILD && !mc.player.isShiftKeyDown()) {
                    // a tap casts, holding opens the shape menu (Shapeshift) or the wheel of modes (Building)
                    morphHeld = 0;
                    morphPressed = true;
                } else if (Spell.byIndex(state.selected()) == Spell.BUILD) {
                    BuildClicks.cancel(); // sneaking: the corners let go (1.61.0)
                } else if (Spell.byIndex(state.selected()).held()) {
                    // held: it charges while V stays down
                    holding = true;
                    send(MagicPayloads.Action.CAST, Spell.byIndex(state.selected()));
                } else {
                    send(MagicPayloads.Action.CAST, Spell.byIndex(state.selected()));
                }
                idle = 0;
            }
        }
        if (holding && (mc.screen != null || !unlocked() || !CAST_KEY.isDown())) {
            holding = false;
            send(MagicPayloads.Action.RELEASE, Spell.JUDGMENT);
        }
        if (morphPressed) {
            if (mc.screen != null || !unlocked()) {
                morphPressed = false;
            } else if (CAST_KEY.isDown()) {
                if (++morphHeld >= MORPH_HOLD) {
                    morphPressed = false;
                    mc.setScreen(Spell.byIndex(state.selected()) == Spell.BUILD ? new BuildModeScreen() : new MorphMenuScreen());
                }
            } else {
                morphPressed = false;
                if (Spell.byIndex(state.selected()) == Spell.BUILD) {
                    BuildClicks.tap(); // the next corner (1.61.0)
                } else {
                    send(MagicPayloads.Action.CAST, Spell.byIndex(state.selected()));
                }
            }
        }
        tickHud();
    }

    /** Counts the ticks magic has gone unused and slides the HUD away / back. */
    private static void tickHud() {
        if (!unlocked()) {
            idle = HUD_IDLE_TICKS;
            hidden = hiddenO = 1.0F;
            return;
        }
        boolean busy = menuSent || state.mana() < state.maxMana() || changed(lastSeen, state);
        for (Spell spell : Spell.values()) {
            busy |= cooldownLeft(spell) > 0;
        }
        lastSeen = state;
        idle = busy ? 0 : Math.min(idle + 1, HUD_IDLE_TICKS);
        hiddenO = hidden;
        hidden = idle >= HUD_IDLE_TICKS ? Math.min(1.0F, hidden + 0.08F) : Math.max(0.0F, hidden - 0.25F);
    }

    /** Whether something worth seeing changed: Magic XP, spells, the chosen spell, practice. */
    private static boolean changed(@Nullable MagicPayloads.Sync before, MagicPayloads.Sync now) {
        return before == null || before.xp() != now.xp() || before.selected() != now.selected() || before.practice() != now.practice()
                || before.maxMana() != now.maxMana() || !java.util.Arrays.equals(before.levels(), now.levels());
    }

    /** Whether the HUD is (at least partly) up. */
    public static boolean hudShown() {
        return hidden < 1.0F;
    }

    /** Development aid: shows the HUD as if magic had just been used. */
    public static void wakeHud() {
        idle = 0;
    }

    private static boolean altDown(Minecraft mc) {
        long window = mc.getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_ALT) || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_ALT);
    }

    /** The spells learned, in their order. */
    static List<Spell> known() {
        List<Spell> known = new ArrayList<>();
        if (state != null) {
            for (Spell spell : Spell.values()) {
                if (state.levels()[spell.ordinal()] > 0) {
                    known.add(spell);
                }
            }
        }
        return known;
    }

    /** Development aid (the demos): holds the spell menu open as if Alt were held. */
    public static void showSelector(boolean open) {
        menuForced = open;
    }

    /** Development aid (the spell demo): how many spells the menu shows. */
    public static int knownCount() {
        Minecraft mc = Minecraft.getInstance();
        return (int) known().stream().filter(spell -> mc.player != null && Magic.canUse(mc.player, spell)).count();
    }

    /** Development aid (the spell demo): the hand of cards the menu shows. */
    public static com.marco.otherside.magic.SpellMenu.Layout menuLayout() {
        Minecraft mc = Minecraft.getInstance();
        return com.marco.otherside.magic.SpellMenu.layout(com.marco.otherside.magic.SpellMenu.ordered(
                known().stream().filter(spell -> mc.player != null && Magic.canUse(mc.player, spell)).toList()));
    }

    /** Development aid (the spell demo): picks the spell the open menu is pointed at, as a right-click would. */
    public static void pickPointed() {
        Spell spell = SpellMenuRenderer.pointed(1.0F);
        if (spell != null) {
            pick(spell);
        }
    }

    /** A spell picked in the spell menu (right-click on it): chosen at once, the server confirms. */
    static void pick(Spell spell) {
        Minecraft mc = Minecraft.getInstance();
        if (state == null || state.levels()[spell.ordinal()] <= 0) {
            return;
        }
        if (spell.ordinal() != state.selected()) {
            choose(mc, spell);
        }
    }

    private static void choose(Minecraft mc, Spell next) {
        // shown at once; the server confirms with its next sync
        state = new MagicPayloads.Sync(state.unlocked(), state.mana(), state.maxMana(), state.growth(), state.xp(), state.levels(),
                next.ordinal(), state.cooldowns(), state.practice(), state.noCooldown(), state.flying(), state.buildMode());
        SpellMenuRenderer.chosenOwn(next.ordinal());
        send(MagicPayloads.Action.SELECT, next);
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT, 1.6F, 0.6F));
    }

    /** Development aid (the demos): chooses the next ({@code 1}) or the last ({@code -1}) learned spell, as a pick in the menu would. */
    public static void turnSelector(int by) {
        Minecraft mc = Minecraft.getInstance();
        List<Spell> known = known();
        if (state == null || known.size() < 2) {
            return;
        }
        int at = Math.max(0, known.indexOf(Spell.byIndex(state.selected())));
        choose(mc, known.get(Math.floorMod(at + by, known.size())));
    }

    /** False for a grimoire spell while no grimoire is equipped, and for every spell while a shield is held up. */
    static boolean castable(Minecraft mc, Spell spell) {
        return mc.player != null && !Magic.defending(mc.player) && Magic.canUse(mc.player, spell);
    }

    /** Magic XP needed for the cheapest spell to learn or train (0: everything is at its top level). */
    static int nextCost() {
        if (state == null) {
            return 0;
        }
        int best = 0;
        for (Spell spell : Spell.values()) {
            int level = state.levels()[spell.ordinal()];
            if (level < Spell.MAX_LEVEL && !spell.merged()) {
                int cost = spell.costFrom(level);
                if (cost > 0 && (best == 0 || cost < best)) {
                    best = cost;
                }
            }
        }
        return best;
    }

    // ---------------------------------------------------------------------
    // HUD
    // ---------------------------------------------------------------------

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!unlocked() || mc.options.hideGui || mc.player == null || mc.player.isSpectator()) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        float slide = Mth.lerp(delta.getGameTimeDeltaPartialTick(true), hiddenO, hidden);
        if (slide >= 1.0F) {
            return;
        }
        boolean offhandRight = mc.player.getMainArm() == HumanoidArm.LEFT && !mc.player.getOffhandItem().isEmpty();
        int x = w / 2 + 91 + 6 + (offhandRight ? 29 : 0);
        if (x + HUD_WIDTH > w - 2) {
            // No room on the right: on the left of the hotbar, or else in the bottom-left corner
            boolean offhandLeft = mc.player.getMainArm() == HumanoidArm.RIGHT && !mc.player.getOffhandItem().isEmpty();
            x = Math.max(4, w / 2 - 91 - 6 - HUD_WIDTH - (offhandLeft ? 29 : 0));
        }
        int y = h - 22 + Math.round(slide * slide * HUD_SLIDE);

        // The chosen spell, darkened from the top while it recharges
        Spell spell = Spell.byIndex(state.selected());
        g.fill(x, y + 1, x + 20, y + 21, 0xC0100A1E);
        g.renderOutline(x, y + 1, 20, 20, (spell.color & 0xFFFFFF) | 0xC0000000);
        com.marco.otherside.magic.Building.Shape mode = com.marco.otherside.magic.Building.Shape.byIndex(state.buildMode());
        // Building shows its mode's own icon, and costs what the mode costs
        g.renderItem(new ItemStack(spell == Spell.BUILD ? mode.icon : spell.icon), x + 2, y + 3);
        int cost = spell == Spell.BUILD ? (BuildClicks.previewCost() > 0 ? BuildClicks.previewCost() : mode.mana()) : spell.manaCost;
        int left = cooldownLeft(spell);
        if (left > 0) {
            int cover = Math.min(18, Math.round(18.0F * left / Math.max(1, cooldownOf(spell))));
            g.fill(x + 1, y + 2, x + 19, y + 2 + cover, 0xA0000000);
        } else if (state.mana() < cost || !castable(mc, spell)) {
            g.fill(x + 1, y + 2, x + 19, y + 20, 0x70000000);
        }

        // Mana (a bar) and Magic XP (just the number, under it)
        int bx = x + 24;
        float mana = state.mana() / Math.max(1, state.maxMana());
        bar(g, bx, y + 4, mana, MANA_COLOR, MANA_LIGHT);
        var font = mc.font;
        g.pose().pushPose();
        g.pose().translate(bx + BAR_WIDTH + 3, y + 3.5F, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, (int) state.mana() + "/" + state.maxMana(), 0, 0, MANA_LIGHT, true);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(bx, y + 12.5F, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, Component.translatable("hud.otherside.magic_xp", state.xp()), 0, 0, XP_LIGHT, true);
        g.pose().popPose();
    }

    static int darker(int color) {
        int r = (color >> 16 & 255) * 2 / 3;
        int gr = (color >> 8 & 255) * 2 / 3;
        int b = (color & 255) * 2 / 3;
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** A bar in the style of the experience bar: dark trough, coloured fill with a lighter top line. */
    static void bar(GuiGraphics g, int x, int y, float fill, int color, int light) {
        bar(g, x, y, BAR_WIDTH, fill, color, light);
    }

    static void bar(GuiGraphics g, int x, int y, int width, float fill, int color, int light) {
        g.fill(x - 1, y - 1, x + width + 1, y + 6, 0xE0000000);
        g.fill(x, y, x + width, y + 5, 0xFF2A2236);
        int fw = Math.round(width * Math.max(0.0F, Math.min(1.0F, fill)));
        if (fw > 0) {
            g.fill(x, y, x + fw, y + 5, color);
            g.fill(x, y, x + fw, y + 1, light);
            g.fill(x, y + 4, x + fw, y + 5, darker(color));
        }
    }
}
