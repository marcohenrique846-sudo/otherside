package com.marco.otherside.client.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The magic screen (F6), over the whole screen, laid out like a web browser: a strip of tabs along the top (with the
 * window buttons on the right: the last one closes the screen), then a toolbar with an address bar and the mana, the
 * Magic XP and the Magic Practice (the practice bar is only shown here). The tabs:
 * <ol>
 *   <li><b>My Spells</b>: a card for each spell learned (what it does, its cost); clicking one makes it the spell cast
 *       with V;</li>
 *   <li><b>XP Shop</b>: the spell tree, where spells are learned and trained with Magic XP (below);</li>
 *   <li><b>Bestiary</b>: the bosses (unknown ones as "???") and every creature met, each turning in its card, with how
 *       many were defeated ({@link com.marco.otherside.magic.Bestiary}).</li>
 * </ol>
 * The XP Shop: on the left the spell tree: the Magic Book at its root and the spells
 * growing from it as round nodes joined by links ({@link Spell#parent()}), lit in the spell's colour once learned,
 * glowing gold when they can be learned, dark while locked. It can be dragged around and zoomed with the wheel. On the
 * right the spell picked (click a node): what it does now and at the next level, what learning / training it needs,
 * and the buttons to learn / train it with Magic XP and to choose it as the spell cast with V.
 */
public class MagicScreen extends Screen {

    static final int PRACTICE_COLOR = 0xFFFFC94A;
    static final int PRACTICE_LIGHT = 0xFFFFE9A8;
    private static final int MARGIN = 12;
    /** One step of the tree at zoom 1, and the node / book radius, in GUI pixels. */
    private static final float STEP = 40.0F;
    private static final float NODE = 13.0F;
    private static final float ROOT = 19.0F;
    private static final float MIN_ZOOM = 0.5F;
    private static final float MAX_ZOOM = 2.5F;

    /** The tab strip's height, and the toolbar's (the old header). */
    private static final int STRIP = 22;
    private static final int TABS = 3;
    private static final int TAB_SPELLS = 0;
    private static final int TAB_SHOP = 1;
    private static final int TAB_BESTIARY = 2;
    private static final net.minecraft.world.item.Item[] TAB_ICONS = {net.minecraft.world.item.Items.AMETHYST_SHARD,
            net.minecraft.world.item.Items.EXPERIENCE_BOTTLE, net.minecraft.world.item.Items.ZOMBIE_HEAD};
    private static final String[] TAB_KEYS = {"spells", "shop", "bestiary"};
    /** The tab open (kept while the game runs). */
    private static int tab = TAB_SPELLS;

    /** Development aid (the magic demo): the tab the next screen opens on (0: My Spells, 1: XP Shop, 2: Bestiary). */
    public static void showTab(int which) {
        tab = Mth.clamp(which, 0, TABS - 1);
    }

    private int header;
    private int toolbar;
    /** Scrolled down in the cards of the first and third tabs. */
    private int scroll;
    private int contentHeight;
    private final java.util.Map<net.minecraft.resources.ResourceLocation, net.minecraft.world.entity.LivingEntity> models = new java.util.HashMap<>();
    private Spell shown;
    private Button trainButton;
    private Button selectButton;
    private int panelX;
    private int panelW;
    private int treeTop;
    private int treeRight;
    private float zoom;
    /** Where the book (the tree's root) is on the screen. */
    private float rootX;
    private float rootY;
    private boolean dragging;

    public MagicScreen() {
        super(Component.translatable("screen.otherside.magic"));
        MagicPayloads.Sync state = MagicClient.state();
        this.shown = state != null ? Spell.byIndex(state.selected()) : Spell.ARCANE_BOLT;
    }

    @Override
    protected void init() {
        this.toolbar = this.height < 300 ? 50 : 64;
        this.header = STRIP + this.toolbar;
        this.panelW = Mth.clamp((int) (this.width * 0.32F), 150, 230);
        this.panelX = this.width - MARGIN - this.panelW;
        this.treeTop = this.header + 1;
        this.treeRight = this.panelX - 8;
        int bx = this.panelX + 6;
        int bw = this.panelW - 12;
        this.trainButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> MagicClient.send(MagicPayloads.Action.TRAIN, this.shown))
                .bounds(bx, this.height - MARGIN - 48, bw, 20).build());
        this.selectButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> MagicClient.send(MagicPayloads.Action.SELECT, this.shown))
                .bounds(bx, this.height - MARGIN - 26, bw, 20).build());
        this.fit();
        this.updateButtons();
    }

    /** Zooms and centres the whole tree in its area. */
    private void fit() {
        float minX = -0.7F;
        float maxX = 0.7F;
        float minY = -0.8F;
        float maxY = 0.8F;
        for (Spell spell : Spell.values()) {
            minX = Math.min(minX, spell.treeX - 0.6F);
            maxX = Math.max(maxX, spell.treeX + 0.6F);
            minY = Math.min(minY, spell.treeY - 0.6F);
            maxY = Math.max(maxY, spell.treeY + 0.9F);
        }
        float w = this.treeRight - 24;
        float h = this.height - this.treeTop - 34;
        this.zoom = Mth.clamp(Math.min(w / ((maxX - minX) * STEP), h / ((maxY - minY) * STEP)), MIN_ZOOM, 2.0F);
        this.rootX = this.treeRight / 2.0F - (minX + maxX) / 2.0F * STEP * this.zoom;
        this.rootY = this.treeTop + (this.height - this.treeTop - 10) / 2.0F - (minY + maxY) / 2.0F * STEP * this.zoom;
    }

    @Override
    public void tick() {
        if (!MagicClient.unlocked()) {
            this.onClose();
            return;
        }
        this.updateButtons();
    }

    private void updateButtons() {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null || this.trainButton == null) {
            return;
        }
        int level = state.levels()[this.shown.ordinal()];
        if (level >= Spell.MAX_LEVEL) {
            this.trainButton.setMessage(Component.translatable("screen.otherside.magic.max"));
            this.trainButton.active = false;
        } else {
            int cost = this.shown.costFrom(level);
            this.trainButton.setMessage(Component.translatable(level == 0 ? "screen.otherside.magic.learn" : "screen.otherside.magic.train",
                    level + 1, cost));
            this.trainButton.active = state.xp() >= cost && practiceLevel(state) >= this.shown.practiceFor(level + 1) && rooted(state, this.shown);
        }
        boolean chosen = state.selected() == this.shown.ordinal();
        this.selectButton.setMessage(Component.translatable(chosen ? "screen.otherside.magic.chosen" : "screen.otherside.magic.choose"));
        this.selectButton.active = level > 0 && !chosen;
        this.trainButton.visible = tab == TAB_SHOP;
        this.selectButton.visible = tab == TAB_SHOP;
    }

    private static int practiceLevel(MagicPayloads.Sync state) {
        return MagicData.practiceLevel(state.practice());
    }

    /** Whether the spell it grows from is known. */
    private static boolean rooted(MagicPayloads.Sync state, Spell spell) {
        Spell parent = spell.parent();
        return parent == null || state.levels()[parent.ordinal()] > 0;
    }

    /** The equipped grimoire's power for the player looking (1: none). */
    private float grimoire() {
        return this.minecraft != null && this.minecraft.player != null ? com.marco.otherside.magic.Magic.grimoirePower(this.minecraft.player) : 1.0F;
    }

    /** Can be learned now, but for the Magic XP. */
    private static boolean open(MagicPayloads.Sync state, Spell spell) {
        return practiceLevel(state) >= spell.practice && rooted(state, spell);
    }

    // ---------------------------------------------------------------------
    // The tree: positions, mouse
    // ---------------------------------------------------------------------

    private float nodeX(Spell spell) {
        return this.rootX + spell.treeX * STEP * this.zoom;
    }

    private float nodeY(Spell spell) {
        return this.rootY + spell.treeY * STEP * this.zoom;
    }

    private boolean inTree(double mouseX, double mouseY) {
        return tab == TAB_SHOP && mouseX < this.treeRight && mouseY > this.treeTop;
    }

    @Nullable
    private Spell nodeAt(double mouseX, double mouseY) {
        float r = NODE * this.zoom + 1.0F;
        for (Spell spell : Spell.values()) {
            double dx = mouseX - this.nodeX(spell);
            double dy = mouseY - this.nodeY(spell);
            if (dx * dx + dy * dy <= r * r) {
                return spell;
            }
        }
        return null;
    }

    private boolean onRoot(double mouseX, double mouseY) {
        double dx = mouseX - this.rootX;
        double dy = mouseY - this.rootY;
        float r = ROOT * this.zoom;
        return dx * dx + dy * dy <= r * r;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= this.buyX && mouseX < this.buyX + this.buyW && mouseY >= this.buyY && mouseY < this.buyY + 11) {
            // shift: ten points at once
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new MagicPayloads.Action(MagicPayloads.Action.PRACTICE, hasShiftDown() ? 10 : 1));
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
            return true;
        }
        if (button == 0 && mouseY < STRIP) {
            // a tab, or the window buttons
            if (mouseX >= this.width - 22) {
                this.onClose();
                return true;
            }
            int hit = this.tabAt(mouseX);
            if (hit >= 0 && hit != tab) {
                tab = hit;
                this.scroll = 0;
                this.updateButtons();
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4F));
            }
            return true;
        }
        if (button == 0 && tab == TAB_SPELLS) {
            Spell card = this.cardAt(mouseX, mouseY);
            if (card != null) {
                MagicClient.send(MagicPayloads.Action.SELECT, card);
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_HIT, 1.5F));
                return true;
            }
        }
        if (button == 0 && tab == TAB_BESTIARY && knowsMorph() && mouseY > this.header) {
            for (BeastCard card : this.beastCards) {
                if (mouseX >= card.x() && mouseX < card.x() + BEAST_W && mouseY >= card.y() && mouseY < card.y() + BEAST_H
                        && com.marco.otherside.magic.Bestiary.client.getOrDefault(card.id(), 0) > 0) {
                    boolean same = card.id().equals(com.marco.otherside.magic.Morph.clientChosen);
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.magic.Morph.Choose(same ? "" : card.id().toString()));
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, same ? 0.8F : 1.3F));
                    return true;
                }
            }
        }
        if (button == 0 && this.inTree(mouseX, mouseY)) {
            Spell hit = this.nodeAt(mouseX, mouseY);
            if (hit != null) {
                this.shown = hit;
                this.updateButtons();
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                return true;
            }
            this.dragging = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging) {
            this.rootX += (float) dragX;
            this.rootY += (float) dragY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D && tab != TAB_SHOP && mouseY > this.header) {
            int room = this.height - this.header - 20;
            this.scroll = Mth.clamp(this.scroll - (int) Math.signum(scrollY) * 36, 0, Math.max(0, this.contentHeight - room));
            return true;
        }
        if (scrollY != 0.0D && this.inTree(mouseX, mouseY)) {
            float old = this.zoom;
            this.zoom = Mth.clamp(this.zoom * (scrollY > 0.0D ? 1.15F : 1.0F / 1.15F), MIN_ZOOM, MAX_ZOOM);
            // zoom about the cursor
            float f = this.zoom / old;
            this.rootX = (float) (mouseX - (mouseX - this.rootX) * f);
            this.rootY = (float) (mouseY - (mouseY - this.rootY) * f);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (MagicClient.SCREEN_KEY.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------------
    // Rendering
    // ---------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // The whole screen: deep violet, a faint grid under the tree that moves with it, a cyan rule under the header
        g.fillGradient(0, 0, this.width, this.height, 0xF4140A26, 0xF40A0614);
        float grid = 16.0F * this.zoom;
        if (tab != TAB_SHOP) {
            g.fillGradient(0, STRIP, this.width, this.header, 0xF42A1848, 0xF4140A26);
            g.fill(MARGIN, this.header, this.width - MARGIN, this.header + 1, 0x803FD8FF);
            return;
        }
        if (grid >= 6.0F) {
            g.enableScissor(0, this.treeTop, this.treeRight, this.height);
            for (float x = this.rootX % grid - grid; x < this.treeRight; x += grid) {
                g.fill(Math.round(x), this.treeTop, Math.round(x) + 1, this.height, 0x12FFFFFF);
            }
            for (float y = (this.rootY - this.treeTop) % grid + this.treeTop - grid; y < this.height; y += grid) {
                g.fill(0, Math.round(y), this.treeRight, Math.round(y) + 1, 0x12FFFFFF);
            }
            g.disableScissor();
        }
        g.fillGradient(0, STRIP, this.width, this.header, 0xF42A1848, 0xF4140A26);
        g.fill(MARGIN, this.header, this.width - MARGIN, this.header + 1, 0x803FD8FF);
        // the spell panel
        g.fill(this.panelX, this.header + 8, this.width - MARGIN, this.height - MARGIN, 0xD0100A1E);
        g.renderOutline(this.panelX, this.header + 8, this.panelW, this.height - MARGIN - this.header - 8, 0x603FD8FF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        super.render(g, mouseX, mouseY, partialTick);
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null) {
            return;
        }
        this.renderTabs(g, mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(0.0F, STRIP, 0.0F);
        this.renderHeader(g, state);
        g.pose().popPose();
        if (tab == TAB_SPELLS) {
            this.renderSpells(g, state, mouseX, mouseY);
            return;
        }
        if (tab == TAB_BESTIARY) {
            this.renderBestiary(g, mouseX, mouseY);
            return;
        }
        g.enableScissor(0, this.treeTop, this.treeRight, this.height);
        this.renderTree(g, state, mouseX, mouseY);
        g.disableScissor();
        this.small(g, Component.translatable("screen.otherside.magic.hint").getString(), 6, this.height - 10, this.treeRight - 12, 0xFF6A5A88);
        this.renderPanel(g, state);
        if (this.inTree(mouseX, mouseY) && !this.dragging) {
            this.renderNodeTooltip(g, state, mouseX, mouseY);
        }
    }

    // ---------------------------------------------------------------------
    // The browser: tabs, address bar
    // ---------------------------------------------------------------------

    private int tabWidth() {
        return Mth.clamp((this.width - 120) / TABS, 80, 190);
    }

    private int tabX(int i) {
        return 10 + i * (this.tabWidth() - 4);
    }

    private int tabAt(double mouseX) {
        // the open tab is drawn on top, so it wins where tabs overlap
        int w = this.tabWidth();
        if (mouseX >= this.tabX(tab) && mouseX < this.tabX(tab) + w) {
            return tab;
        }
        for (int i = 0; i < TABS; i++) {
            if (mouseX >= this.tabX(i) && mouseX < this.tabX(i) + w) {
                return i;
            }
        }
        return -1;
    }

    /** The tab strip: browser tabs (rounded tops; the open one joins the toolbar), the window buttons on the right. */
    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(0, 0, this.width, STRIP, 0xFF0C0716);
        int hover = mouseY < STRIP ? this.tabAt(mouseX) : -1;
        for (int i = 0; i < TABS; i++) {
            if (i != tab) {
                this.renderTab(g, i, i == hover ? 0xFF2A2040 : 0xFF181026, false);
            }
        }
        this.renderTab(g, tab, 0xFF2A1848, true);
        // the window buttons: minimise, maximise (for show) and close
        int bx = this.width - 66;
        g.drawString(this.font, "\u2014", bx + 6, 7, 0xFF8A7AA8, false);
        g.renderOutline(bx + 27, 7, 8, 7, 0xFF8A7AA8);
        boolean overClose = mouseY < STRIP && mouseX >= this.width - 22;
        if (overClose) {
            g.fill(this.width - 22, 0, this.width, STRIP, 0xFFC42B1C);
        }
        g.drawString(this.font, "\u2715", this.width - 15, 7, overClose ? 0xFFFFFFFF : 0xFFB8A8D8, false);
    }

    private void renderTab(GuiGraphics g, int i, int color, boolean open) {
        int x = this.tabX(i);
        int w = this.tabWidth();
        int top = 4;
        for (int y = top; y < STRIP; y++) {
            int r = y - top;
            int inset = r == 0 ? 4 : r == 1 ? 2 : r == 2 ? 1 : 0;
            g.fill(x + inset, y, x + w - inset, y + 1, color);
        }
        if (!open) {
            g.fill(x + w - 1, top + 5, x + w, STRIP - 4, 0xFF3A3050); // the separator
        }
        g.pose().pushPose();
        g.pose().translate(x + 8, top + 3, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.renderItem(new ItemStack(TAB_ICONS[i]), 0, 0);
        g.pose().popPose();
        String title = this.font.plainSubstrByWidth(Component.translatable("screen.otherside.magic.tab." + TAB_KEYS[i]).getString(), w - 34);
        g.drawString(this.font, title, x + 24, top + 5, open ? 0xFFFFFFFF : 0xFF9A8AB8, false);
        g.drawString(this.font, "\u00d7", x + w - 12, top + 5, open ? 0xFFB8A8D8 : 0xFF5A4A78, false);
    }

    /** The toolbar's address bar: back, forward and reload, then the page's address. */
    private int renderAddressBar(GuiGraphics g, int y) {
        g.drawString(this.font, "\u2190  \u2192  \u21bb", MARGIN, y + 3, 0xFF8A7AA8, false);
        int x = MARGIN + 44;
        int w = Mth.clamp((int) (this.width * 0.3F), 120, 260);
        g.fill(x, y, x + w, y + 14, 0xFF1A1030);
        g.renderOutline(x, y, w, 14, 0xFF5A3A90);
        g.fill(x + 5, y + 4, x + 9, y + 10, 0xFF6AE0A0); // the padlock
        g.fill(x + 6, y + 2, x + 8, y + 4, 0xFF6AE0A0);
        String url = "grimorio://" + Component.translatable("screen.otherside.magic.url." + TAB_KEYS[tab]).getString();
        g.drawString(this.font, this.font.plainSubstrByWidth(url, w - 18), x + 13, y + 3, 0xFFE8E0FF, false);
        return x + w;
    }

    // ---------------------------------------------------------------------
    // My Spells
    // ---------------------------------------------------------------------

    private static final int CARD_W = 176;
    private static final int CARD_H = 56;

    private List<Spell> learned(MagicPayloads.Sync state) {
        List<Spell> known = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (state.levels()[spell.ordinal()] > 0) {
                known.add(spell);
            }
        }
        return known;
    }

    private int cardColumns() {
        return Math.max(1, (this.width - 2 * MARGIN + 8) / (CARD_W + 8));
    }

    @Nullable
    private Spell cardAt(double mouseX, double mouseY) {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null || mouseY < this.header + 22) {
            return null;
        }
        List<Spell> known = this.learned(state);
        int cols = this.cardColumns();
        for (int i = 0; i < known.size(); i++) {
            int x = MARGIN + (i % cols) * (CARD_W + 8);
            int y = this.header + 22 + (i / cols) * (CARD_H + 8) - this.scroll;
            if (mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H) {
                return known.get(i);
            }
        }
        return null;
    }

    /** A card for each spell learned: its icon, name, level, what it does now, its cost; the one cast with V marked. */
    private void renderSpells(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        List<Spell> known = this.learned(state);
        g.drawString(this.font, Component.translatable("screen.otherside.magic.my_spells", known.size()), MARGIN, this.header + 8, 0xFFA8F4FF, false);
        this.small(g, Component.translatable("screen.otherside.magic.my_spells_hint").getString(), MARGIN + 150, this.header + 9, this.width - MARGIN - 162, 0xFF8A7AA8);
        int cols = this.cardColumns();
        float boost = this.grimoire();
        boolean hasGrimoire = boost > 1.0F;
        g.enableScissor(0, this.header + 20, this.width, this.height);
        Spell hovered = this.cardAt(mouseX, mouseY);
        for (int i = 0; i < known.size(); i++) {
            Spell spell = known.get(i);
            int level = state.levels()[spell.ordinal()];
            int x = MARGIN + (i % cols) * (CARD_W + 8);
            int y = this.header + 22 + (i / cols) * (CARD_H + 8) - this.scroll;
            boolean chosen = state.selected() == spell.ordinal();
            g.fill(x, y, x + CARD_W, y + CARD_H, spell == hovered ? 0xE0241838 : 0xD0140C24);
            g.renderOutline(x, y, CARD_W, CARD_H, chosen ? 0xFF000000 | spell.color : 0x80000000 | (spell.color & 0xFFFFFF));
            if (chosen) {
                g.renderOutline(x + 1, y + 1, CARD_W - 2, CARD_H - 2, 0xFF000000 | spell.color);
                Component badge = Component.translatable("screen.otherside.magic.in_use");
                int bw = this.font.width(badge) + 6;
                g.fill(x + CARD_W - bw - 3, y + 3, x + CARD_W - 3, y + 13, 0xFF000000 | spell.color);
                g.drawString(this.font, badge, x + CARD_W - bw, y + 4, 0xFF140C24, false);
            }
            g.fill(x + 6, y + 8, x + 40, y + 42, 0xA0080412);
            g.pose().pushPose();
            g.pose().translate(x + 7, y + 9, 0.0F);
            g.pose().scale(2.0F, 2.0F, 1.0F);
            g.renderItem(new ItemStack(spell.icon), 0, 0);
            g.pose().popPose();
            g.drawString(this.font, Component.translatable(spell.nameKey()), x + 46, y + 6, 0xFF000000 | spell.color, true);
            pips(g, x + 46, y + 17, level, spell.color);
            this.small(g, Component.translatable("screen.otherside.magic.now").append(Component.translatable(spell.effectKey(), number(spell.power(level) * boost))).getString(),
                    x + 46, y + 27, CARD_W - 52, 0xFFFFFFFF);
            this.small(g, Component.translatable("screen.otherside.magic.cost", spell.manaCost, seconds(spell.cooldown)).getString(), x + 46, y + 36, CARD_W - 52,
                    MagicClient.MANA_LIGHT);
            if (spell.grimoire) {
                this.small(g, Component.translatable("screen.otherside.magic.needs_grimoire").getString(), x + 46, y + 45, CARD_W - 52,
                        hasGrimoire ? 0xFF55FF55 : 0xFFFF7070);
            }
        }
        g.disableScissor();
        this.contentHeight = ((known.size() + cols - 1) / cols) * (CARD_H + 8);
    }

    // ---------------------------------------------------------------------
    // Bestiary
    // ---------------------------------------------------------------------

    /** The buy-practice button as last drawn, and the mouse then. */
    private int buyX = -1000;
    private int buyY = -1000;
    private int buyW;
    private int mouseX;
    private int mouseY;

    private static final int BEAST_W = 84;
    private static final int BEAST_H = 74;
    /** The bestiary's cards as last drawn (for clicks): x, y and the creature. */
    private record BeastCard(int x, int y, net.minecraft.resources.ResourceLocation id) {
    }
    private final List<BeastCard> beastCards = new ArrayList<>();

    /** Whether the Shapeshift spell is known (the bestiary then picks its form). */
    private static boolean knowsMorph() {
        MagicPayloads.Sync state = MagicClient.state();
        return state != null && state.levels()[Spell.MORPH.ordinal()] > 0;
    }

    @Nullable
    private net.minecraft.world.entity.LivingEntity model(net.minecraft.resources.ResourceLocation id) {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        return this.models.computeIfAbsent(id, key -> {
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
            return type != null && type.create(this.minecraft.level) instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
        });
    }

    /** The bosses (all of them, the unknown ones as "???"), then every other creature met; each card turns its model. */
    private void renderBestiary(GuiGraphics g, int mouseX, int mouseY) {
        var met = com.marco.otherside.magic.Bestiary.client;
        this.beastCards.clear();
        int cols = Math.max(1, (this.width - 2 * MARGIN + 6) / (BEAST_W + 6));
        int y = this.header + 8 - this.scroll;
        int top = this.header + 4;
        g.enableScissor(0, top, this.width, this.height);
        long bossesMet = com.marco.otherside.magic.Bestiary.BOSSES.stream().filter(met::containsKey).count();
        g.drawString(this.font, Component.translatable("screen.otherside.magic.bosses", bossesMet, com.marco.otherside.magic.Bestiary.BOSSES.size()),
                MARGIN, y, 0xFFFFC94A, false);
        y += 14;
        y = this.beastGrid(g, com.marco.otherside.magic.Bestiary.BOSSES, met, cols, y, top, mouseX, mouseY, true);
        List<net.minecraft.resources.ResourceLocation> creatures = new ArrayList<>();
        for (var id : met.keySet()) {
            if (!com.marco.otherside.magic.Bestiary.isBoss(id)) {
                creatures.add(id);
            }
        }
        creatures.sort(java.util.Comparator.comparing(id -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id).getDescription().getString()));
        y += 6;
        g.drawString(this.font, Component.translatable("screen.otherside.magic.creatures", creatures.size()), MARGIN, y, 0xFFA8F4FF, false);
        y += 14;
        if (knowsMorph()) {
            this.small(g, Component.translatable("screen.otherside.magic.form_hint").getString(), MARGIN, y, this.width - 2 * MARGIN, 0xFF5FE87A);
            y += 12;
        }
        if (creatures.isEmpty()) {
            this.small(g, Component.translatable("screen.otherside.magic.creatures_none").getString(), MARGIN, y, this.width - 2 * MARGIN, 0xFF8A7AA8);
            y += 12;
        }
        y = this.beastGrid(g, creatures, met, cols, y, top, mouseX, mouseY, false);
        g.disableScissor();
        this.contentHeight = y + this.scroll - this.header;
    }

    private int beastGrid(GuiGraphics g, List<net.minecraft.resources.ResourceLocation> ids, java.util.Map<net.minecraft.resources.ResourceLocation, Integer> met,
                          int cols, int y, int top, int mouseX, int mouseY, boolean bosses) {
        for (int i = 0; i < ids.size(); i++) {
            var id = ids.get(i);
            int x = MARGIN + (i % cols) * (BEAST_W + 6);
            int cy = y + (i / cols) * (BEAST_H + 6);
            if (cy > this.height || cy + BEAST_H < top) {
                continue;
            }
            boolean known = met.containsKey(id);
            int edge = bosses ? 0xFFB8862A : 0xFF3A5A8A;
            g.fill(x, cy, x + BEAST_W, cy + BEAST_H, known ? 0xD0140C24 : 0xD008060E);
            g.renderOutline(x, cy, BEAST_W, BEAST_H, known ? edge : 0xFF2A2236);
            var model = known ? this.model(id) : null;
            if (model != null) {
                int scale = (int) Math.max(4, Math.min(26, 40.0F / Math.max(model.getBbHeight(), model.getBbWidth())));
                int x1 = x + 2;
                int y1 = Math.max(cy + 2, top);
                if (y1 < cy + 50) {
                    net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x + BEAST_W - 2, cy + 50,
                            scale, 0.0625F, mouseX, mouseY, model);
                }
            } else {
                Component unknown = Component.literal("???");
                g.pose().pushPose();
                g.pose().translate(x + BEAST_W / 2.0F - this.font.width(unknown), cy + 20, 0.0F);
                g.pose().scale(2.0F, 2.0F, 1.0F);
                g.drawString(this.font, unknown, 0, 0, 0xFF3A3050, false);
                g.pose().popPose();
            }
            String name = known ? net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id).getDescription().getString() : "???";
            this.small(g, name, x + 4, cy + 52, BEAST_W - 8, known ? (bosses ? 0xFFFFC94A : 0xFFFFFFFF) : 0xFF6A5A88);
            int kills = met.getOrDefault(id, 0);
            String line = !known ? Component.translatable("screen.otherside.magic.unknown").getString()
                    : kills > 0 ? Component.translatable("screen.otherside.magic.defeated", kills).getString()
                    : Component.translatable("screen.otherside.magic.seen").getString();
            this.small(g, line, x + 4, cy + 62, BEAST_W - 8, kills > 0 ? 0xFF55FF55 : 0xFF8A7AA8);
            if (id.equals(com.marco.otherside.magic.Morph.clientChosen)) {
                // the Shapeshift form
                g.renderOutline(x - 1, cy - 1, BEAST_W + 2, BEAST_H + 2, 0xFF5FE87A);
                g.renderOutline(x, cy, BEAST_W, BEAST_H, 0xFF5FE87A);
                String form = Component.translatable("screen.otherside.magic.form").getString();
                g.fill(x + 2, cy + 2, x + 6 + this.font.width(form), cy + 12, 0xE0103A1C);
                g.drawString(this.font, form, x + 4, cy + 3, 0xFF8AFFA8, false);
            }
            this.beastCards.add(new BeastCard(x, cy, id));
        }
        return y + ((ids.size() + cols - 1) / cols) * (BEAST_H + 6);
    }

    private void renderHeader(GuiGraphics g, MagicPayloads.Sync state) {
        boolean big = this.toolbar >= 64;
        int barEnd = this.renderAddressBar(g, big ? 8 : 6);
        g.drawString(this.font, this.title, MARGIN, big ? 30 : 25, 0xFFA8F4FF, true);
        g.drawString(this.font, Component.translatable("screen.otherside.magic.xp", state.xp()), MARGIN + this.font.width(this.title) + 10, big ? 30 : 25,
                MagicClient.XP_LIGHT, false);

        // Mana and Magic Practice, side by side on the right
        int titleW = barEnd + 12 - MARGIN;
        int barW = Mth.clamp((this.width - 2 * MARGIN - titleW - 16) / 2, 80, 220);
        int x = this.width - MARGIN - 2 * barW - 16;
        int top = big ? 14 : 8;
        g.drawString(this.font, Component.translatable("screen.otherside.magic.mana", (int) state.mana(), state.maxMana()), x, top, MagicClient.MANA_LIGHT, false);
        MagicClient.bar(g, x, top + 12, barW, state.mana() / Math.max(1, state.maxMana()), MagicClient.MANA_COLOR, MagicClient.MANA_LIGHT);
        if (state.maxMana() < MagicData.MAX_MAX_MANA) {
            this.small(g, Component.translatable("screen.otherside.magic.grow", Math.round(MagicData.MANA_PER_GROWTH - state.growth())).getString(), x, top + 22, barW, 0xFF8A7AA8);
        }

        int px = x + barW + 16;
        int level = practiceLevel(state);
        int progress = MagicData.practiceProgress(state.practice());
        int need = MagicData.pointsToNext(level);
        g.drawString(this.font, Component.translatable("screen.otherside.magic.practice", level), px, top, PRACTICE_LIGHT, false);
        // the button that buys practice with Magic XP
        Component buy = Component.translatable("screen.otherside.magic.buy_practice", MagicData.PRACTICE_COST);
        int bw = this.font.width(buy) + 8;
        this.buyX = px + barW - bw;
        this.buyY = top + 20;
        this.buyW = bw;
        boolean can = state.xp() >= MagicData.PRACTICE_COST;
        boolean over = can && this.mouseX >= this.buyX && this.mouseX < this.buyX + bw && this.mouseY >= this.buyY && this.mouseY < this.buyY + 11;
        g.fill(this.buyX, this.buyY, this.buyX + bw, this.buyY + 11, can ? (over ? 0xFF6A4A14 : 0xFF3A2A10) : 0xFF1E1A16);
        g.renderOutline(this.buyX, this.buyY, bw, 11, can ? PRACTICE_COLOR : 0xFF3A3428);
        g.drawString(this.font, buy, this.buyX + 4, this.buyY + 2, can ? PRACTICE_LIGHT : 0xFF6A6050, false);
        if (this.mouseX >= this.buyX && this.mouseX < this.buyX + bw && this.mouseY >= this.buyY && this.mouseY < this.buyY + 11) {
            this.setTooltipForNextRenderPass(Component.translatable("screen.otherside.magic.buy_practice_hint", MagicData.PRACTICE_COST));
        }
        MagicClient.bar(g, px, top + 12, barW, progress / (float) need, PRACTICE_COLOR, PRACTICE_LIGHT);
        Spell next = nextUnlock(level);
        this.small(g, next == null ? Component.translatable("screen.otherside.magic.practice_all").getString()
                : Component.translatable("screen.otherside.magic.practice_next", Component.translatable(next.nameKey()), next.practice).getString(),
                px, top + 22, barW - this.buyW - 4, 0xFF9A8A60);
    }

    /** The next spell that a higher practice level opens for learning. */
    @Nullable
    private static Spell nextUnlock(int level) {
        Spell best = null;
        for (Spell spell : Spell.values()) {
            if (spell.practice > level && (best == null || spell.practice < best.practice)) {
                best = spell;
            }
        }
        return best;
    }

    private void renderTree(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        float time = (Util.getMillis() % 3_600_000L) / 50.0F;
        // the links first, under the nodes: lit links carry a light running out from the book
        for (Spell spell : Spell.values()) {
            Spell parent = spell.parent();
            float x0 = parent == null ? this.rootX : this.nodeX(parent);
            float y0 = parent == null ? this.rootY : this.nodeY(parent);
            boolean known = state.levels()[spell.ordinal()] > 0;
            int color = known ? 0xFF000000 | spell.color : open(state, spell) ? 0xFF8A7AB8 : 0xFF3A3050;
            this.link(g, x0, y0, this.nodeX(spell), this.nodeY(spell), color, known, time);
        }
        this.renderRoot(g, time);
        for (Spell spell : Spell.values()) {
            this.renderNode(g, state, spell, mouseX, mouseY, time);
        }
    }

    /** A thick line of small squares, a dark edge under it; {@code flow}: a brighter dash runs along it. */
    private void link(GuiGraphics g, float x0, float y0, float x1, float y1, int color, boolean flow, float time) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 1.0F) {
            return;
        }
        float w = Math.max(2.0F, 3.0F * this.zoom);
        int bright = lighter(color);
        for (int pass = 0; pass < 2; pass++) {
            float half = pass == 0 ? w / 2.0F + 1.0F : w / 2.0F;
            for (int i = 0; i <= (int) length; i++) {
                float t = i / length;
                float px = x0 + dx * t;
                float py = y0 + dy * t;
                int c = pass == 0 ? 0xC0000000 : color;
                if (pass == 1 && flow && Mth.positiveModulo(i / this.zoom - time * 1.2F, 14.0F) < 4.0F) {
                    c = bright;
                }
                g.fill(Math.round(px - half), Math.round(py - half), Math.round(px + half), Math.round(py + half), c);
            }
        }
    }

    /** The book at the tree's root: a big round node with a slowly turning ring of teeth. */
    private void renderRoot(GuiGraphics g, float time) {
        int cx = Math.round(this.rootX);
        int cy = Math.round(this.rootY);
        int r = Math.round(ROOT * this.zoom);
        int tooth = Math.max(2, Math.round(3.0F * this.zoom));
        for (int i = 0; i < 12; i++) {
            float a = (i * 30.0F + time * 0.4F) * Mth.DEG_TO_RAD;
            int tx = Math.round(cx + Mth.cos(a) * (r + tooth * 0.4F));
            int ty = Math.round(cy + Mth.sin(a) * (r + tooth * 0.4F));
            g.fill(tx - tooth, ty - tooth, tx + tooth, ty + tooth, 0xFF6A5A8A);
        }
        disc(g, cx, cy, r, 0xFF6A5A8A);
        disc(g, cx, cy, r - Math.max(2, Math.round(2 * this.zoom)), 0xFF22163A);
        float scale = 1.5F * this.zoom;
        g.pose().pushPose();
        g.pose().translate(cx - 8.0F * scale, cy - 8.0F * scale, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.renderItem(new ItemStack(OtherSide.MAGIC_BOOK.get()), 0, 0);
        g.pose().popPose();
    }

    private void renderNode(GuiGraphics g, MagicPayloads.Sync state, Spell spell, int mouseX, int mouseY, float time) {
        int cx = Math.round(this.nodeX(spell));
        int cy = Math.round(this.nodeY(spell));
        int r = Math.round(NODE * this.zoom);
        int level = state.levels()[spell.ordinal()];
        boolean known = level > 0;
        boolean open = open(state, spell);
        boolean hover = this.inTree(mouseX, mouseY) && this.nodeAt(mouseX, mouseY) == spell;
        int edge = Math.max(2, Math.round(2.0F * this.zoom));
        if (spell == this.shown) {
            disc(g, cx, cy, r + edge + 1, 0xE0FFFFFF);
        }
        int ring;
        if (known) {
            ring = 0xFF000000 | spell.color;
        } else if (open) {
            // glowing gold: it can be learned
            float pulse = 0.5F + 0.5F * Mth.sin(time * 0.15F);
            ring = mix(0xFF8A6A20, PRACTICE_COLOR, pulse);
        } else {
            ring = 0xFF3A3050;
        }
        disc(g, cx, cy, r, ring);
        disc(g, cx, cy, r - edge, hover ? 0xFF3A2A5C : known ? 0xFF2A1848 : 0xFF150E22);
        float scale = Math.max(0.75F, this.zoom);
        g.pose().pushPose();
        g.pose().translate(cx - 8.0F * scale, cy - 8.0F * scale, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.renderItem(new ItemStack(spell.icon), 0, 0);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 250.0F);
        if (!known) {
            // not learned: the icon dimmed (darker while locked)
            disc(g, cx, cy, r - edge, open ? 0x70150E22 : 0xC0150E22);
        }
        if (known || open) {
            int pw = Math.max(4, Math.round(5 * this.zoom));
            int ph = Math.max(2, Math.round(3 * this.zoom));
            int total = Spell.MAX_LEVEL * pw + (Spell.MAX_LEVEL - 1) * 2;
            int px = cx - total / 2;
            int py = cy + r + 3;
            for (int i = 0; i < Spell.MAX_LEVEL; i++) {
                g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, 0xFF000000);
                g.fill(px, py, px + pw, py + ph, i < level ? 0xFF000000 | spell.color : 0xFF2A2236);
                px += pw + 2;
            }
        } else {
            String text = Component.translatable("screen.otherside.magic.locked_short", spell.practice).getString();
            float s = 0.75F;
            g.pose().pushPose();
            g.pose().translate(cx - this.font.width(text) * s / 2.0F, cy + r + 3, 0.0F);
            g.pose().scale(s, s, 1.0F);
            g.drawString(this.font, text, 0, 0, 0xFF9A8A60, false);
            g.pose().popPose();
        }
        if (state.selected() == spell.ordinal()) {
            g.drawString(this.font, "V", cx + r - 3, cy - r - 3, 0xFFA8F4FF, true);
        }
        g.pose().popPose();
        if (spell.grimoire) {
            // the grimoire's mark: only cast with one equipped
            float s = 0.55F * Math.max(0.75F, this.zoom);
            g.pose().pushPose();
            g.pose().translate(cx - r - 3.0F, cy - r - 3.0F, 300.0F);
            g.pose().scale(s, s, 1.0F);
            g.renderItem(new ItemStack(OtherSide.GRIMOIRE.get()), 0, 0);
            g.pose().popPose();
        }
    }

    private void renderNodeTooltip(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        Spell spell = this.nodeAt(mouseX, mouseY);
        if (spell != null) {
            int level = state.levels()[spell.ordinal()];
            lines.add(Component.translatable(spell.nameKey()).withColor(spell.color));
            if (spell.grimoire) {
                lines.add(Component.translatable("screen.otherside.magic.needs_grimoire")
                        .withStyle(this.grimoire() > 1.0F ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE));
            }
            if (level > 0) {
                lines.add(Component.translatable("screen.otherside.magic.level", level, Spell.MAX_LEVEL).withStyle(ChatFormatting.GRAY));
            } else {
                if (practiceLevel(state) < spell.practice) {
                    lines.add(Component.translatable("screen.otherside.magic.locked", spell.practice).withStyle(ChatFormatting.RED));
                }
                if (!rooted(state, spell)) {
                    lines.add(Component.translatable("screen.otherside.magic.needs_parent", Component.translatable(spell.parent().nameKey()))
                            .withStyle(ChatFormatting.RED));
                }
                if (open(state, spell)) {
                    lines.add(Component.translatable("screen.otherside.magic.can_learn").withStyle(ChatFormatting.GOLD));
                }
            }
        } else if (this.onRoot(mouseX, mouseY)) {
            lines.add(Component.translatable("screen.otherside.magic.root").withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.translatable("screen.otherside.magic.root_desc").withStyle(ChatFormatting.GRAY));
        }
        if (!lines.isEmpty()) {
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    /** The spell picked, in the panel on the right. */
    private void renderPanel(GuiGraphics g, MagicPayloads.Sync state) {
        Spell spell = this.shown;
        int level = state.levels()[spell.ordinal()];
        int practice = practiceLevel(state);
        int x = this.panelX + 8;
        int width = this.panelW - 16;
        int y = this.header + 16;
        int bottom = this.height - MARGIN - 52; // the buttons below

        boolean roomy = this.height >= 300;
        int box = roomy ? 44 : 30;
        float scale = roomy ? 2.5F : 1.6F;
        g.fill(x, y, x + box, y + box, 0xA0140C24);
        g.renderOutline(x, y, box, box, 0xFF000000 | spell.color);
        g.pose().pushPose();
        g.pose().translate(x + (box - 16 * scale) / 2.0F, y + (box - 16 * scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.renderItem(new ItemStack(spell.icon), 0, 0);
        g.pose().popPose();
        int nx = x + box + 6;
        int nameW = width - box - 6;
        Component name = Component.translatable(spell.nameKey());
        float nameScale = roomy && this.font.width(name) * 1.5F <= nameW ? 1.5F : 1.0F;
        g.pose().pushPose();
        g.pose().translate(nx, y + 1, 0.0F);
        g.pose().scale(nameScale, nameScale, 1.0F);
        g.drawString(this.font, name, 0, 0, 0xFF000000 | spell.color, true);
        g.pose().popPose();
        pips(g, nx, y + (roomy ? 17 : 12), level, spell.color);
        this.small(g, Component.translatable("screen.otherside.magic.cost", spell.manaCost, seconds(spell.cooldown)).getString(),
                nx, y + (roomy ? 28 : 21), nameW, MagicClient.MANA_LIGHT);
        y += box + 8;

        // what learning / training needs goes right above the buttons; the text above stops short of it
        List<Component> needs = new ArrayList<>();
        if (level < Spell.MAX_LEVEL) {
            int needPractice = spell.practiceFor(level + 1);
            int cost = spell.costFrom(level);
            needs.add(Component.translatable("screen.otherside.magic.needs_practice", needPractice)
                    .withStyle(practice >= needPractice ? ChatFormatting.GREEN : ChatFormatting.RED));
            if (spell.parent() != null && level == 0) {
                needs.add(Component.translatable("screen.otherside.magic.needs_parent", Component.translatable(spell.parent().nameKey()))
                        .withStyle(rooted(state, spell) ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            needs.add(Component.translatable("screen.otherside.magic.needs_xp", cost).withStyle(state.xp() >= cost ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        int textBottom = bottom - needs.size() * 9;
        y = this.para(g, Component.translatable(spell.descKey()), x, y, width, 0xFFCFC4E6, textBottom);
        float boost = this.grimoire();
        if (spell.grimoire && y + 10 <= textBottom) {
            this.small(g, Component.translatable("screen.otherside.magic.needs_grimoire").getString(), x, y + 1, width, boost > 1.0F ? 0xFF55FF55 : 0xFFD080FF);
            y += 10;
        }
        if (boost > 1.0F && y + 10 <= textBottom) {
            this.small(g, Component.translatable("screen.otherside.magic.grimoire_bonus", Math.round((boost - 1.0F) * 100.0F),
                    com.marco.otherside.magic.Magic.GRIMOIRE_TRAINING).getString(), x, y + 1, width, 0xFFFFD86A);
            y += 10;
        }
        y += 4;
        if (level > 0) {
            y = this.para(g, Component.translatable("screen.otherside.magic.now").append(Component.translatable(spell.effectKey(), number(spell.power(level) * boost))),
                    x, y, width, 0xFFFFFFFF, textBottom);
        }
        if (level < Spell.MAX_LEVEL) {
            this.para(g, Component.translatable("screen.otherside.magic.next", level + 1)
                    .append(Component.translatable(spell.effectKey(), number(spell.power(level + 1) * boost))), x, y, width, 0xFF9FE89F, textBottom);
        }
        int ny = textBottom + 2;
        for (Component line : needs) {
            this.small(g, line.getString(), x, ny, width, 0xFF000000 | (line.getStyle().getColor() != null ? line.getStyle().getColor().getValue() : 0xFFFFFF));
            ny += 9;
        }
    }

    /** Wrapped text; returns the y below it (stops at {@code bottom}). */
    private int para(GuiGraphics g, Component text, int x, int y, int width, int color, int bottom) {
        for (FormattedCharSequence line : this.font.split(text, width)) {
            if (y + 10 > bottom) {
                break;
            }
            g.drawString(this.font, line, x, y, color, false);
            y += 10;
        }
        return y + 1;
    }

    /** A filled circle of radius {@code r} around ({@code cx}, {@code cy}). */
    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.floor(Math.sqrt(r * r - dy * dy + r * 0.8F));
            half = Math.min(half, r);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    private static int lighter(int color) {
        int r = Math.min(255, (color >> 16 & 255) + 90);
        int gr = Math.min(255, (color >> 8 & 255) + 90);
        int b = Math.min(255, (color & 255) + 90);
        return color & 0xFF000000 | r << 16 | gr << 8 | b;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
        int gr = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }

    /** Three small squares: filled up to {@code level}. */
    private static void pips(GuiGraphics g, int x, int y, int level, int color) {
        for (int i = 0; i < Spell.MAX_LEVEL; i++) {
            int px = x + i * 12;
            g.fill(px, y, px + 10, y + 6, 0xFF000000);
            g.fill(px + 1, y + 1, px + 9, y + 5, i < level ? 0xFF000000 | color : 0xFF2A2236);
        }
    }

    /** Text at three-quarter size, cut to {@code width}. */
    private void small(GuiGraphics g, String text, int x, int y, int width, int color) {
        String fit = this.font.plainSubstrByWidth(text, (int) (width / 0.75F));
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(this.font, fit, 0, 0, color, false);
        g.pose().popPose();
    }

    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    private static String seconds(int ticks) {
        return number(ticks / 20.0F);
    }
}
