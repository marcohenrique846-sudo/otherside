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
 * V: cast the chosen spell, Alt + mouse wheel: the spell selector above the hotbar) and the HUD beside the hotbar (or in the bottom-left corner when the GUI is too wide for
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

    /** Ticks the spell selector stays up after the last turn of the wheel. */
    private static final int SELECTOR_TICKS = 30;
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
    private static int selectorShown;
    /** V pressed with Shapeshift chosen: ticks it has been held (held {@link #MORPH_HOLD} ticks: the shape menu). */
    private static boolean morphPressed;
    private static int morphHeld;
    static final int MORPH_HOLD = 6;
    /** The wheel of the selector: where it is turned to (a spell's place, between two while it turns) and how far open. */
    private static float wheelAt;
    private static float wheelOpen;
    private static long wheelFrame;
    /** The wheel's size (GUI pixels), the angle between two spells, how far round they are shown (radians). */
    private static final float WHEEL_RADIUS = 80.0F;
    private static final float WHEEL_STEP = 0.55F;
    private static final float WHEEL_LIMIT = 1.25F;
    /** How fast it turns and opens (per second), and the ticks it takes to close. */
    private static final float WHEEL_TURN = 11.0F;
    private static final float WHEEL_OPEN = 9.0F;
    private static final int SELECTOR_CLOSE = 6;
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
        if (unlocked() && mc.screen == null && altDown(mc)) {
            selectorShown = Math.max(selectorShown, 2); // up while Alt is held
        } else if (selectorShown > 0) {
            selectorShown--;
        }
        while (CAST_KEY.consumeClick()) {
            if (unlocked() && mc.screen == null) {
                if (Spell.byIndex(state.selected()) == Spell.MORPH) {
                    // a tap casts, holding opens the shape menu
                    morphHeld = 0;
                    morphPressed = true;
                } else {
                    send(MagicPayloads.Action.CAST, Spell.byIndex(state.selected()));
                }
                idle = 0;
            }
        }
        if (morphPressed) {
            if (mc.screen != null || !unlocked()) {
                morphPressed = false;
            } else if (CAST_KEY.isDown()) {
                if (++morphHeld >= MORPH_HOLD) {
                    morphPressed = false;
                    mc.setScreen(new MorphMenuScreen());
                }
            } else {
                morphPressed = false;
                send(MagicPayloads.Action.CAST, Spell.MORPH);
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
        boolean busy = selectorShown > 0 || state.mana() < state.maxMana() || changed(lastSeen, state);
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

    /** Development aid (the magic demo): shows the spell selector as if the wheel had just turned. */
    public static void showSelector() {
        selectorShown = SELECTOR_TICKS;
    }

    /** Alt + mouse wheel (in game): turns through the learned spells instead of the hotbar. */
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!unlocked() || mc.screen != null || mc.player == null || !altDown(mc) || event.getScrollDeltaY() == 0.0D) {
            return;
        }
        event.setCanceled(true);
        selectorShown = SELECTOR_TICKS;
        List<Spell> known = known();
        if (known.size() < 2) {
            return;
        }
        int at = Math.max(0, known.indexOf(Spell.byIndex(state.selected())));
        choose(mc, known.get(Math.floorMod(at + (event.getScrollDeltaY() > 0.0D ? -1 : 1), known.size())));
    }

    private static void choose(Minecraft mc, Spell next) {
        // shown at once; the server confirms with its next sync
        state = new MagicPayloads.Sync(state.unlocked(), state.mana(), state.maxMana(), state.growth(), state.xp(), state.levels(),
                next.ordinal(), state.cooldowns(), state.practice());
        send(MagicPayloads.Action.SELECT, next);
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT, 1.6F, 0.6F));
    }

    /**
     * The spell selector, a wheel: the learned spells sit on the rim of a wheel turned upright above the hotbar, the
     * chosen one at the top, framed and named. Opening it, the spells move apart from the top to their places on the rim;
     * turning the mouse wheel turns it smoothly to the next spell (the slots tilt with the rim, smaller and darker the
     * farther round they are); letting go of Alt, they close up again.
     */
    private static void renderSelector(GuiGraphics g, Minecraft mc, int w, int h) {
        List<Spell> known = known();
        if (known.isEmpty()) {
            return;
        }
        int n = known.size();
        Spell chosen = Spell.byIndex(state.selected());
        int target = Math.max(0, known.indexOf(chosen));
        long now = net.minecraft.Util.getMillis();
        if (wheelFrame == 0L) {
            wheelAt = target; // just opened: already turned to the chosen spell
        }
        float dt = wheelFrame == 0L ? 0.0F : Math.min(0.1F, (now - wheelFrame) / 1000.0F);
        wheelFrame = now;
        // turn toward the chosen spell the short way round
        float diff = wrap(target - wheelAt, n);
        wheelAt = Math.abs(diff) < 0.001F ? target : wheelAt + diff * (1.0F - (float) Math.exp(-WHEEL_TURN * dt));
        wheelAt = ((wheelAt % n) + n) % n;
        float open = selectorShown > SELECTOR_CLOSE ? 1.0F : selectorShown / (float) SELECTOR_CLOSE;
        wheelOpen += (open - wheelOpen) * (1.0F - (float) Math.exp(-WHEEL_OPEN * dt));
        float spread = 1.0F - (1.0F - wheelOpen) * (1.0F - wheelOpen);

        float cx = w / 2.0F;
        float cy = h - 96 + 11 + WHEEL_RADIUS;
        float step = Math.min(WHEEL_STEP, Mth.TWO_PI / n);
        // the rim: a faint arc of dots
        for (int i = -40; i <= 40; i++) {
            float a = i * WHEEL_LIMIT / 40.0F * spread;
            float fade = 1.0F - Math.abs(i) / 40.0F;
            int px = Math.round(cx + Mth.sin(a) * (WHEEL_RADIUS + 15));
            int py = Math.round(cy - Mth.cos(a) * (WHEEL_RADIUS + 15));
            g.fill(px, py, px + 1, py + 1, (Math.round(fade * 0x90 * spread) << 24) | 0x3FD8FF);
            int qx = Math.round(cx + Mth.sin(a) * (WHEEL_RADIUS - 15));
            int qy = Math.round(cy - Mth.cos(a) * (WHEEL_RADIUS - 15));
            g.fill(qx, qy, qx + 1, qy + 1, (Math.round(fade * 0x50 * spread) << 24) | 0xB86BFF);
        }
        // the slots, the farthest first
        List<float[]> slots = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            float angle = wrap(i - wheelAt, n) * step * spread;
            if (Math.abs(angle) <= WHEEL_LIMIT + 0.2F) {
                slots.add(new float[]{i, angle});
            }
        }
        slots.sort((a, b) -> Float.compare(Math.abs(b[1]), Math.abs(a[1])));
        for (float[] slot : slots) {
            Spell spell = known.get((int) slot[0]);
            float angle = slot[1];
            float near = Mth.clamp(1.0F - Math.abs(angle) / (WHEEL_LIMIT + 0.2F), 0.0F, 1.0F);
            float scale = 0.6F + 0.4F * Mth.cos(Math.min(Math.abs(angle), Mth.HALF_PI));
            boolean on = spell == chosen;
            g.pose().pushPose();
            g.pose().translate(cx + Mth.sin(angle) * WHEEL_RADIUS, cy - Mth.cos(angle) * WHEEL_RADIUS, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle));
            g.pose().scale(scale, scale, 1.0F);
            g.fill(-11, -11, 11, 11, on ? 0xC02A1848 : 0x90140C24);
            g.renderOutline(-11, -11, 22, 22, on ? 0xFF000000 | spell.color : 0x60FFFFFF);
            g.renderItem(new ItemStack(spell.icon), -8, -8);
            g.pose().translate(0.0F, 0.0F, 200.0F);
            if (cooldownLeft(spell) > 0 || state.mana() < spell.manaCost || !castable(mc, spell)) {
                g.fill(-10, -10, 10, 10, 0x70000000);
            }
            int shade = Math.round((1.0F - near) * 0xC0);
            if (shade > 0) {
                g.fill(-11, -11, 11, 11, shade << 24 | 0x05030A);
            }
            g.pose().popPose();
        }
        if (spread > 0.5F) {
            Component name = Component.translatable(chosen.nameKey());
            int alpha = Math.round(Mth.clamp((spread - 0.5F) * 2.0F, 0.0F, 1.0F) * 255.0F);
            if (alpha > 8) {
                g.drawCenteredString(mc.font, name, w / 2, Math.round(cy - WHEEL_RADIUS - 26), alpha << 24 | chosen.color & 0xFFFFFF);
            }
        }
    }

    /** {@code d} brought into (-n/2, n/2]: the short way round a wheel of {@code n}. */
    static float wrap(float d, int n) {
        float r = ((d % n) + n) % n;
        return r > n / 2.0F ? r - n : r;
    }

    /** Development aid (the magic demo): turns the selector as Alt + mouse wheel would ({@code 1}: the next spell). */
    public static void turnSelector(int by) {
        Minecraft mc = Minecraft.getInstance();
        List<Spell> known = known();
        if (state == null || known.size() < 2) {
            return;
        }
        selectorShown = SELECTOR_TICKS;
        int at = Math.max(0, known.indexOf(Spell.byIndex(state.selected())));
        choose(mc, known.get(Math.floorMod(at + by, known.size())));
    }

    /** False for a grimoire spell while no grimoire is equipped, and for every spell while a shield is held up. */
    private static boolean castable(Minecraft mc, Spell spell) {
        if (mc.player != null && Magic.defending(mc.player)) {
            return false;
        }
        if (spell == Spell.MORPH) {
            return mc.player != null && (com.marco.otherside.magic.Morph.isMorphed(mc.player) || com.marco.otherside.magic.Morph.hasNecklace(mc.player));
        }
        return !spell.grimoire || mc.player != null && Magic.hasGrimoire(mc.player);
    }

    /** Magic XP needed for the cheapest spell to learn or train (0: everything is at its top level). */
    static int nextCost() {
        if (state == null) {
            return 0;
        }
        int best = 0;
        for (Spell spell : Spell.values()) {
            int level = state.levels()[spell.ordinal()];
            if (level < Spell.MAX_LEVEL) {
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
        if (selectorShown > 0) {
            renderSelector(g, mc, w, h);
        } else {
            wheelOpen = 0.0F;
            wheelFrame = 0L;
        }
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
        g.renderItem(new ItemStack(spell.icon), x + 2, y + 3);
        int left = cooldownLeft(spell);
        if (left > 0) {
            int cover = Math.min(18, Math.round(18.0F * left / spell.cooldown));
            g.fill(x + 1, y + 2, x + 19, y + 2 + cover, 0xA0000000);
        } else if (state.mana() < spell.manaCost || !castable(mc, spell)) {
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
