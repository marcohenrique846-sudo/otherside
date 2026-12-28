package com.marco.otherside.client;

import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.client.Minecraft;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The Fountain Plaza shopkeepers' own shop screen (1.70.0), in place of the villager's trading screen (same menu, same slots,
 * same trades; only the drawing and the offer list are new):
 * <ul>
 * <li>a striped awning in the stall's colour unrolls over the panel as it opens and its scallops sway; the keeper's portrait in
 * a medallion follows the mouse; the panel slides up and settles with a little overshoot;</li>
 * <li>the offers come in one after another as cards (staggered, eased), lift and light up under the mouse, the chosen one
 * pulses in the stall's colour; prices the player cannot pay are shown dimmed with the count in red;</li>
 * <li>an arrow fills and its chevrons run toward the result when a trade is ready, the result's frame glows; each purchase
 * bursts emerald sparks out of it and makes it bounce; a few sparks always drift up the panel.</li>
 * </ul>
 * Opened by {@link #onScreenOpening} when the server opens a trading screen titled with a plaza keeper's name.
 */
public class PlazaShopScreen extends AbstractContainerScreen<MerchantMenu> {

    private static final int ROWS = 7;
    private static final int ROW_H = 20;
    private static final int LIST_X = 5;
    private static final int LIST_Y = 18;
    private static final int LIST_W = 92;
    /** The header (awning and title) drawn above the panel. */
    private static final int HEADER = 34;

    private static final int PANEL = 0xF01B1E2B;
    private static final int PANEL_LIGHT = 0xF0262A3B;
    private static final int CARD = 0xFF2C3145;
    private static final int CREAM = 0xFFF3E9D2;
    private static final int TEXT = 0xFFE8E4F0;
    private static final int TEXT_DIM = 0xFF9A98AE;

    private final PlazaMerchantEntity.Shop shop;
    private final int accent;
    private int scrollOff;
    private int selected = -1;
    private int ticks;
    private final float[] hover = new float[ROWS];
    private final float[] hoverO = new float[ROWS];
    /** Ticks since the last purchase (for the result's bounce), and the payment counted last tick. */
    private int bought = 100;
    private int paidLast = -1;
    private boolean readyLast;
    private int nameChanged;
    private float slide;
    private final List<Spark> sparks = new ArrayList<>();
    private final RandomSource random = RandomSource.create();

    /** An emerald spark: where it is (panel coordinates), how it moves, how long it has left. */
    private static final class Spark {
        float x;
        float y;
        float vx;
        float vy;
        int life;
        final int max;
        final boolean burst;

        Spark(float x, float y, float vx, float vy, int life, boolean burst) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.max = life;
            this.burst = burst;
        }
    }

    public PlazaShopScreen(MerchantMenu menu, Inventory inventory, Component title, PlazaMerchantEntity.Shop shop) {
        super(menu, inventory, title);
        this.shop = shop;
        this.accent = 0xFF000000 | shop.color;
        this.imageWidth = 276;
        this.imageHeight = 166;
        this.inventoryLabelX = 107;
        this.inventoryLabelY = 73;
    }

    /** Swaps the villager trading screen for this one when the trader is a plaza keeper (by the title the server sent). */
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof MerchantScreen screen) {
            PlazaMerchantEntity.Shop shop = shopOf(screen.getTitle());
            Minecraft mc = Minecraft.getInstance();
            if (shop != null && mc.player != null) {
                event.setNewScreen(new PlazaShopScreen(screen.getMenu(), mc.player.getInventory(), screen.getTitle(), shop));
            }
        }
    }

    /** The stall a trading screen's title names, or null. */
    public static PlazaMerchantEntity.Shop shopOf(Component title) {
        if (title.getContents() instanceof TranslatableContents t && t.getKey().startsWith("entity.otherside.plaza_merchant.")) {
            String key = t.getKey().substring("entity.otherside.plaza_merchant.".length());
            for (PlazaMerchantEntity.Shop s : PlazaMerchantEntity.Shop.values()) {
                if (s.key().equals(key)) {
                    return s;
                }
            }
        }
        return null;
    }

    @Override
    protected void init() {
        super.init();
        // room for the awning above the panel
        this.topPos += HEADER / 2;
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Animation
    // -----------------------------------------------------------------------------------------------------------------

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Eases out past the end and back (an overshoot). */
    private static float back(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        float s = 1.70158F;
        return 1.0F + t * t * ((s + 1.0F) * t + s);
    }

    private float time(float partial) {
        return this.ticks + partial;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.ticks++;
        this.bought++;
        this.nameChanged++;
        int mx = (int) (this.minecraft.mouseHandler.xpos() * this.width / this.minecraft.getWindow().getScreenWidth());
        int my = (int) (this.minecraft.mouseHandler.ypos() * this.height / this.minecraft.getWindow().getScreenHeight());
        for (int i = 0; i < ROWS; i++) {
            this.hoverO[i] = this.hover[i];
            boolean over = this.rowAt(mx, my) == i;
            // quick to light, slower to fade (it eases out of the card)
            this.hover[i] += ((over ? 1.0F : 0.0F) - this.hover[i]) * (over ? 0.55F : 0.3F);
        }
        // a purchase: the payment went down while a result was ready
        int paid = this.menu.getSlot(0).getItem().getCount() + this.menu.getSlot(1).getItem().getCount();
        boolean ready = this.menu.getSlot(2).hasItem();
        if (this.paidLast >= 0 && paid < this.paidLast && this.readyLast) {
            this.purchased();
        }
        this.paidLast = paid;
        this.readyLast = ready;
        // sparks: a few always drifting up the panel; the burst ones fly and fall
        if (this.random.nextInt(6) == 0) {
            this.sparks.add(new Spark(4 + this.random.nextFloat() * (this.imageWidth - 8), this.imageHeight - 4,
                    (this.random.nextFloat() - 0.5F) * 0.2F, -0.35F - this.random.nextFloat() * 0.35F, 50 + this.random.nextInt(40), false));
        }
        for (int i = this.sparks.size() - 1; i >= 0; i--) {
            Spark s = this.sparks.get(i);
            s.x += s.vx;
            s.y += s.vy;
            if (s.burst) {
                s.vy += 0.12F;
                s.vx *= 0.94F;
            } else {
                s.vx += (this.random.nextFloat() - 0.5F) * 0.05F;
            }
            if (--s.life <= 0) {
                this.sparks.remove(i);
            }
        }
    }

    private void purchased() {
        this.bought = 0;
        for (int i = 0; i < 18; i++) {
            float a = this.random.nextFloat() * Mth.TWO_PI;
            float v = 1.2F + this.random.nextFloat() * 1.8F;
            this.sparks.add(new Spark(228, 45, Mth.cos(a) * v, Mth.sin(a) * v - 1.2F, 16 + this.random.nextInt(12), true));
        }
        this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F + this.random.nextFloat() * 0.2F, 0.7F));
    }

    // -----------------------------------------------------------------------------------------------------------------
    // The offer list
    // -----------------------------------------------------------------------------------------------------------------

    /** The visible row under the mouse, or -1. */
    private int rowAt(double mx, double my) {
        double x = mx - this.leftPos - LIST_X;
        double y = my - this.topPos - LIST_Y;
        if (x < 0 || x >= LIST_W || y < 0 || y >= ROWS * ROW_H) {
            return -1;
        }
        int row = (int) (y / ROW_H);
        return row + this.scrollOff < this.menu.getOffers().size() ? row : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int row = this.rowAt(mx, my);
        if (row >= 0 && button == 0) {
            int index = row + this.scrollOff;
            this.selected = index;
            this.nameChanged = 0;
            this.menu.setSelectionHint(index);
            this.menu.tryMoveItems(index);
            this.minecraft.getConnection().send(new ServerboundSelectTradePacket(index));
            this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.5F));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int max = Math.max(0, this.menu.getOffers().size() - ROWS);
        this.scrollOff = Mth.clamp((int) (this.scrollOff - sy), 0, max);
        return true;
    }

    /** How many of {@code cost}'s item the player has (inventory and payment slots). */
    private int has(ItemStack cost) {
        if (cost.isEmpty() || this.minecraft.player == null) {
            return Integer.MAX_VALUE;
        }
        int n = this.minecraft.player.getInventory().countItem(cost.getItem());
        for (int i = 0; i < 2; i++) {
            ItemStack s = this.menu.getSlot(i).getItem();
            if (ItemStack.isSameItem(s, cost)) {
                n += s.getCount();
            }
        }
        return n;
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Drawing
    // -----------------------------------------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        // the panel slides up as it opens and settles past its place and back
        this.slide = (1.0F - back((this.ticks + partial) / 9.0F)) * 24.0F;
        g.pose().pushPose();
        g.pose().translate(0.0F, this.slide, 0.0F);
        super.render(g, mx, my, partial);
        g.pose().popPose();
        this.renderOfferTooltips(g, mx, my);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        // the dimmed world stays put while the panel slides
        g.pose().pushPose();
        g.pose().translate(0.0F, -this.slide, 0.0F);
        this.renderTransparentBackground(g);
        g.pose().popPose();
        this.renderBg(g, partial, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = this.leftPos;
        int y = this.topPos;
        float t = this.time(partial);
        // the panel: a dark board with a coloured rim and a soft light on its top
        g.fill(x - 2, y - 2, x + this.imageWidth + 2, y + this.imageHeight + 2, darker(this.accent, 0.55F));
        g.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, this.accent);
        g.fillGradient(x, y, x + this.imageWidth, y + this.imageHeight, PANEL_LIGHT, PANEL);
        Motion.glow(g, x + this.imageWidth * (0.6F + 0.25F * Mth.sin(t * 0.02F)), y + this.imageHeight * 0.4F, this.imageWidth * 0.45F, this.imageHeight * 0.55F, Motion.alpha(0.12F, this.accent));
        // the sparks (behind everything else on the panel)
        for (Spark s : this.sparks) {
            float life = (s.life - partial) / s.max;
            int a = (int) (Mth.clamp(s.burst ? life : Mth.sin(life * Mth.PI), 0.0F, 1.0F) * (s.burst ? 255 : 110));
            int c = (a << 24) | (s.burst ? 0x7CF5A0 : 0x3FCF7A);
            float px = x + s.x + s.vx * partial;
            float py = y + s.y + s.vy * partial;
            int size = s.burst ? 2 : 1;
            g.fill((int) px, (int) py, (int) px + size, (int) py + size, c);
        }
        this.renderAwning(g, x, y, t);
        this.renderList(g, x, y, t, partial);
        this.renderTrade(g, x, y, t);
        // the inventory's slots
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                slotFrame(g, x + 107 + j * 18, y + 83 + i * 18, false);
            }
        }
        for (int k = 0; k < 9; k++) {
            slotFrame(g, x + 107 + k * 18, y + 141, false);
        }
    }

    /** The striped awning over the panel, unrolling as the screen opens, its scallops swaying; the title on a plaque. */
    private void renderAwning(GuiGraphics g, int x, int y, float t) {
        float unroll = ease(t / 7.0F);
        int top = y - HEADER;
        int bottom = top + (int) (18 * unroll);
        int stripe = 12;
        int n = this.imageWidth / stripe + 1;
        g.fill(x - 4, top - 2, x + this.imageWidth + 4, top + 1, darker(this.accent, 0.5F)); // the rod
        for (int i = 0; i < n; i++) {
            int sx = x - 2 + i * stripe;
            int ex = Math.min(sx + stripe, x + this.imageWidth + 2);
            if (ex <= sx) {
                continue;
            }
            int c = i % 2 == 0 ? this.accent : CREAM;
            // each scallop sways a little behind its neighbour
            int sway = Math.round(Mth.sin(t * 0.12F + i * 0.6F) * 1.2F * unroll);
            g.fill(sx, top + 1, ex, bottom + sway, c);
            g.fill(sx, top + 1, ex, top + 3, darker(c, 0.85F)); // the fold under the rod
            if (unroll > 0.5F) {
                // a round scallop: rows narrowing down
                int[] widths = {stripe, stripe - 2, stripe - 4, stripe - 8};
                for (int r = 0; r < widths.length; r++) {
                    int w = Math.min(widths[r], ex - sx);
                    int o = (ex - sx - w) / 2;
                    g.fill(sx + o, bottom + sway + r, sx + o + w, bottom + sway + r + 1, darker(c, r == widths.length - 1 ? 0.8F : 1.0F));
                }
            }
        }
        // the plaque with the stall's name
        int w = this.font.width(this.title) + 16;
        int px = x + this.imageWidth / 2 - w / 2;
        int py = y - 13;
        g.fill(px - 1, py - 1, px + w + 1, py + 12, darker(this.accent, 0.5F));
        g.fill(px, py, px + w, py + 11, 0xFF2A2333);
        g.drawString(this.font, this.title, px + 8, py + 2, CREAM, false);
        // the keeper in a medallion, looking at the mouse
        PlazaMerchantEntity keeper = this.keeper();
        int cx = x + 22;
        int cy = y - 17;
        g.fill(cx - 15, cy - 15, cx + 15, cy + 15, darker(this.accent, 0.5F));
        g.fill(cx - 14, cy - 14, cx + 14, cy + 14, this.accent);
        g.fill(cx - 12, cy - 12, cx + 12, cy + 12, 0xFF1B1E2B);
        if (keeper != null && this.slide < 0.5F) { // (its clip box does not slide with the panel)
            int mx = (int) (this.minecraft.mouseHandler.xpos() * this.width / this.minecraft.getWindow().getScreenWidth());
            int my = (int) (this.minecraft.mouseHandler.ypos() * this.height / this.minecraft.getWindow().getScreenHeight());
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx - 12, cy - 12, cx + 12, cy + 12, 22, 0.47F, mx, my, keeper);
        }
    }

    /** The nearest plaza keeper of this stall (for the portrait), or null. */
    private PlazaMerchantEntity keeper() {
        if (this.minecraft.level == null || this.minecraft.player == null) {
            return null;
        }
        PlazaMerchantEntity best = null;
        double bestD = 100.0D;
        for (PlazaMerchantEntity e : this.minecraft.level.getEntitiesOfClass(PlazaMerchantEntity.class,
                this.minecraft.player.getBoundingBox().inflate(10.0D))) {
            double d = e.distanceToSqr(this.minecraft.player);
            if (e.shop() == this.shop && d < bestD) {
                best = e;
                bestD = d;
            }
        }
        return best;
    }

    /** The offers, as cards coming in one after another. */
    private void renderList(GuiGraphics g, int x, int y, float t, float partial) {
        MerchantOffers offers = this.menu.getOffers();
        g.enableScissor(x + LIST_X - 2, y + LIST_Y - 2, x + LIST_X + LIST_W + 4, y + LIST_Y + ROWS * ROW_H + 1);
        float rolled = Motion.spring("shop.scroll", this.scrollOff, this.scrollOff, 300.0F, 27.0F);
        for (int row = -1; row <= ROWS; row++) {
            int index = row + Mth.floor(rolled);
            if (index < 0) {
                continue;
            }
            if (index >= offers.size()) {
                break;
            }
            int real = index - this.scrollOff; // (the row it rests on)
            MerchantOffer offer = offers.get(index);
            float in = back((t - 2.0F - Math.max(0, row) * 1.6F) / 8.0F);
            float h = real >= 0 && real < ROWS ? Mth.lerp(partial, this.hoverO[real], this.hover[real]) : 0.0F;
            int cx = x + LIST_X + (int) ((1.0F - in) * -LIST_W) + Math.round(h * 2.0F);
            int cy = y + LIST_Y + Math.round((index - rolled) * ROW_H);
            boolean chosen = index == this.selected;
            boolean afford = this.has(offer.getCostA()) >= offer.getCostA().getCount()
                    && this.has(offer.getCostB()) >= offer.getCostB().getCount();
            int bg = lerpColor(CARD, lighter(this.accent, 0.25F), h * 0.55F);
            if (chosen) {
                float pulse = 0.5F + 0.5F * Mth.sin(t * 0.25F);
                g.fill(cx - 1, cy - 1, cx + LIST_W + 1, cy + ROW_H - 1, lerpColor(this.accent, CREAM, pulse * 0.4F));
            }
            g.fill(cx, cy, cx + LIST_W, cy + ROW_H - 2, bg);
            g.fill(cx, cy, cx + 2, cy + ROW_H - 2, this.accent); // a coloured tab
            // cost(s) -> result
            this.costItem(g, offer.getCostA(), cx + 5, cy + 1, afford);
            if (!offer.getCostB().isEmpty()) {
                this.costItem(g, offer.getCostB(), cx + 25, cy + 1, afford);
            }
            float run = (t * 0.15F + row * 0.3F) % 1.0F;
            int ax = cx + 46 + (int) (h * run * 3.0F);
            drawArrow(g, ax, cy + 5, afford ? CREAM : TEXT_DIM);
            Motion.sheen(g, cx, cy, LIST_W, ROW_H - 2, h * 0.98F, 0.35F * h, 0xFFFFFF);
            // what one gets grows and rocks a little under the mouse
            g.pose().pushPose();
            g.pose().translate(cx + 74, cy + 9, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(t * 0.35F) * 7.0F * h));
            g.pose().scale(1.0F + 0.18F * h, 1.0F + 0.18F * h, 1.0F);
            g.renderItem(offer.getResult(), -8, -8);
            g.renderItemDecorations(this.font, offer.getResult(), -8, -8);
            g.pose().popPose();
            if (offer.isOutOfStock()) {
                g.fill(cx, cy + 7, cx + LIST_W, cy + 10, 0xC0B02E26);
            }
            if (!afford) {
                g.fill(cx, cy, cx + LIST_W, cy + ROW_H - 2, 0x701B1E2B);
            }
        }
        g.disableScissor();
        // the scroll bar
        int size = offers.size();
        if (size > ROWS) {
            int barH = ROWS * ROW_H * ROWS / size;
            int barY = y + LIST_Y + Math.round((ROWS * ROW_H - barH) * Mth.clamp(rolled / (size - ROWS), 0.0F, 1.0F));
            g.fill(x + LIST_X + LIST_W + 1, y + LIST_Y, x + LIST_X + LIST_W + 3, y + LIST_Y + ROWS * ROW_H, 0x40FFFFFF);
            g.fill(x + LIST_X + LIST_W + 1, barY, x + LIST_X + LIST_W + 3, barY + barH, this.accent);
        }
    }

    private void costItem(GuiGraphics g, ItemStack cost, int x, int y, boolean afford) {
        g.renderItem(cost, x, y);
        // the count in red when there is not enough
        g.renderItemDecorations(this.font, cost, x, y, cost.getCount() > 1 ? (afford ? null : "§c" + cost.getCount()) : null);
    }

    /** The payment slots, the arrow and the result. */
    private void renderTrade(GuiGraphics g, int x, int y, float t) {
        boolean ready = this.menu.getSlot(2).hasItem();
        g.drawString(this.font, Component.translatable("screen.otherside.plaza_shop.pay"), x + 136, y + 22, TEXT_DIM, false);
        Component get = Component.translatable("screen.otherside.plaza_shop.get");
        g.drawString(this.font, get, x + 228 - this.font.width(get) / 2, y + 21, TEXT_DIM, false);
        slotFrame(g, x + 135, y + 36, false);
        slotFrame(g, x + 161, y + 36, false);
        // the result's frame: glowing when ready, bouncing after a purchase
        float bounce = this.bought < 10 ? Mth.sin(this.bought / 10.0F * Mth.PI) * 3.0F : 0.0F;
        int b = Math.round(bounce);
        if (ready) {
            float glow = 0.5F + 0.5F * Mth.sin(t * 0.2F);
            int a = (int) (60 + glow * 90);
            g.fill(x + 214 - b, y + 31 - b, x + 242 + b, y + 59 + b, (a << 24) | (this.accent & 0xFFFFFF));
        }
        g.fill(x + 216 - b, y + 33 - b, x + 240 + b, y + 57 + b, darker(this.accent, 0.5F));
        g.fill(x + 217 - b, y + 34 - b, x + 239 + b, y + 56 + b, 0xFF11131C);
        // the arrow: chevrons running toward the result when a trade is ready
        for (int i = 0; i < 4; i++) {
            float phase = ready ? (t * 0.08F + i * 0.25F) % 1.0F : 0.0F;
            int cx = x + 185 + i * 7;
            int a = ready ? (int) (90 + 165 * Mth.sin(phase * Mth.PI)) : 70;
            drawArrow(g, cx, y + 41, (a << 24) | (ready ? (this.accent & 0xFFFFFF) : 0x9A98AE));
        }
        // the chosen trade's name, fading in when it changes
        if (this.selected >= 0 && this.selected < this.menu.getOffers().size()) {
            Component name = this.menu.getOffers().get(this.selected).getResult().getHoverName();
            float in = ease(this.nameChanged / 6.0F);
            int a = Math.max(8, (int) (in * 255));
            int w = this.font.width(name);
            g.drawString(this.font, name, x + 188 - w / 2, y + 60 + (int) ((1.0F - in) * 4), (a << 24) | (lighter(this.accent, 0.55F) & 0xFFFFFF), false);
        } else {
            Component hint = Component.translatable("screen.otherside.plaza_shop.choose");
            float a = 0.55F + 0.45F * Mth.sin(t * 0.1F);
            g.drawString(this.font, hint, x + 188 - this.font.width(hint) / 2, y + 60, ((int) (a * 255) << 24) | 0x9A98AE, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT_DIM, false);
        Component offers = Component.translatable("screen.otherside.plaza_shop.offers");
        g.drawString(this.font, offers, LIST_X + 2, 6, TEXT, false);
    }

    /** The tooltips of the items on the offer cards. */
    private void renderOfferTooltips(GuiGraphics g, int mx, int my) {
        int row = this.rowAt(mx, my);
        if (row < 0 || !this.menu.getCarried().isEmpty()) {
            return;
        }
        MerchantOffer offer = this.menu.getOffers().get(row + this.scrollOff);
        int lx = mx - this.leftPos - LIST_X;
        ItemStack stack = lx < 22 ? offer.getCostA() : lx < 42 ? offer.getCostB() : lx >= 64 ? offer.getResult() : ItemStack.EMPTY;
        if (!stack.isEmpty()) {
            g.renderTooltip(this.font, stack, mx, my);
        }
    }

    private static void slotFrame(GuiGraphics g, int x, int y, boolean lit) {
        g.fill(x, y, x + 18, y + 18, 0xFF0E1018);
        g.fill(x + 1, y + 1, x + 18, y + 18, lit ? 0xFF3A4160 : 0xFF2A2F42);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF1F2333);
    }

    /** A small right-pointing chevron (5 wide, 7 tall). */
    private static void drawArrow(GuiGraphics g, int x, int y, int color) {
        for (int i = 0; i < 4; i++) {
            g.fill(x + i, y + i, x + i + 2, y + i + 1, color);
            g.fill(x + i, y + 6 - i, x + i + 2, y + 7 - i, color);
        }
    }

    private static int darker(int c, float f) {
        return FastColor.ARGB32.color(FastColor.ARGB32.alpha(c), (int) (FastColor.ARGB32.red(c) * f),
                (int) (FastColor.ARGB32.green(c) * f), (int) (FastColor.ARGB32.blue(c) * f));
    }

    private static int lighter(int c, float f) {
        return lerpColor(c, 0xFFFFFFFF, f);
    }

    private static int lerpColor(int a, int b, float f) {
        return FastColor.ARGB32.lerp(Mth.clamp(f, 0.0F, 1.0F), a, b);
    }
}
