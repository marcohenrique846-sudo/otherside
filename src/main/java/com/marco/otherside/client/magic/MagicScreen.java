package com.marco.otherside.client.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Additions;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Missions;
import com.marco.otherside.magic.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The F6 screen, over the whole screen, laid out like a web browser: a strip of tabs along the top (with the window
 * buttons on the right: the last one closes the screen), then a toolbar, then (for two of the tabs) a row of sub-tabs.
 * It opens with or without the Magic Book read; without it the magic tab is locked. The tabs, each with its own look:
 * <ol>
 *   <li><b>Magic</b> (the deep violet browser): the address bar, the mana, the Magic XP and the Magic Practice, and two
 *       sub-tabs: the <b>XP Shop</b> (the spell tree, below) and the <b>Spells Bought</b> (a card for each spell learned;
 *       clicking one makes it the spell cast with V);</li>
 *   <li><b>Bestiary</b> (an old book: leather band, parchment page, brown ink): the creatures met (the bosses first, the
 *       unknown ones as "???"), the ones defeated, and the mod's items found; each card says the update it came in
 *       ({@link Additions});</li>
 *   <li><b>Missions</b> (an explorer's map): the mod's bosses one after the other as medals along a trail; the defeated
 *       ones ticked, the one now pulsing, the next ones locked. Picking one shows the boss, where it lives and the
 *       approximate coordinates of its structure, with the distance and an arrow toward it ({@link Missions}).</li>
 * </ol>
 * The text of a page appears letter by letter, each letter fading in and rising into place, sweeping down and across
 * the page whenever the screen opens or the tab changes ({@link #text}).
 * <p>
 * The XP Shop: on the left the spell tree: the Magic Book at its root and the spells growing from it as round nodes
 * joined by links ({@link Spell#parent()}), lit in the spell's colour once learned, glowing gold when they can be
 * learned, dark while locked. It can be dragged around and zoomed with the wheel. On the right the spell picked (click a
 * node): what it does now and at the next level, what learning / training it needs, and the buttons to learn / train it
 * with Magic XP and to choose it as the spell cast with V.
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

    /** The tab strip's height, and the sub-tab row's. */
    private static final int STRIP = 22;
    private static final int SUB = 18;
    private static final int TABS = 3;
    private static final int TAB_MAGIC = 0;
    private static final int TAB_BESTIARY = 1;
    private static final int TAB_MISSIONS = 2;
    private static final Item[] TAB_ICONS = {Items.AMETHYST_SHARD, Items.BOOK, Items.FILLED_MAP};
    private static final String[] TAB_KEYS = {"magic", "bestiary", "missions"};
    /** The sub-tabs of each tab (none for the missions). */
    private static final String[][] SUB_KEYS = {{"shop", "spells"}, {"met", "defeated", "items"}, {}};
    private static final int SUB_SHOP = 0;
    private static final int SUB_SPELLS = 1;
    private static final int SUB_MET = 0;
    private static final int SUB_DEFEATED = 1;
    private static final int SUB_ITEMS = 2;
    /** The tab and sub-tabs open (kept while the game runs). */
    private static int tab = TAB_MAGIC;
    private static final int[] sub = new int[TABS];

    // The looks: the violet browser (magic), the old book (bestiary), the explorer's map (missions)
    private static final int INK = 0xFF3A2414;
    private static final int INK_RED = 0xFF8A2A1A;
    private static final int INK_GOLD = 0xFF8A5A10;
    private static final int INK_FADED = 0xFF7A6040;
    private static final int PARCHMENT = 0xFFEAD8AC;
    private static final int PARCHMENT_DARK = 0xFFD2B67E;
    private static final int LEATHER = 0xFF4A2A16;
    private static final int WOOD = 0xFF5A3A1E;
    private static final int MAP_SEA = 0xFF0E2A2E;
    private static final int MAP_GOLD = 0xFFE8B850;

    /** Development aid: the tab the next screen opens on (old numbering: 0 Spells Bought, 1 XP Shop, 2 Bestiary). */
    public static void showTab(int which) {
        switch (which) {
            case 0 -> show(TAB_MAGIC, SUB_SPELLS);
            case 1 -> show(TAB_MAGIC, SUB_SHOP);
            default -> show(TAB_BESTIARY, SUB_MET);
        }
    }

    /** Development aid: the tab and sub-tab the next screen opens on (tabs: 0 magic, 1 bestiary, 2 missions). */
    public static void show(int which, int subTab) {
        tab = Mth.clamp(which, 0, TABS - 1);
        sub[tab] = Mth.clamp(subTab, 0, Math.max(0, SUB_KEYS[tab].length - 1));
    }

    private int header;
    private int toolbar;
    /** Scrolled down in the cards pages. */
    private int scroll;
    private int contentHeight;
    private final Map<ResourceLocation, LivingEntity> models = new java.util.HashMap<>();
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
    /** When the page last appeared (its letters fade in from then). */
    private long shownAt;
    /** The mission picked on the map (-1: the one now). */
    private int mission = -1;

    public MagicScreen() {
        super(Component.translatable("screen.otherside.magic"));
        MagicPayloads.Sync state = MagicClient.state();
        this.shown = state != null ? Spell.byIndex(state.selected()) : Spell.ARCANE_BOLT;
    }

    @Override
    protected void init() {
        if (tab == TAB_MAGIC && !MagicClient.unlocked()) {
            tab = TAB_BESTIARY; // no magic yet: the book's tab is locked
        }
        this.toolbar = this.height < 300 ? 50 : 64;
        this.header = STRIP + this.toolbar;
        this.panelW = Mth.clamp((int) (this.width * 0.32F), 150, 230);
        this.panelX = this.width - MARGIN - this.panelW;
        this.treeTop = this.header + SUB + 1;
        this.treeRight = this.panelX - 8;
        int bx = this.panelX + 6;
        int bw = this.panelW - 12;
        this.trainButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> MagicClient.send(MagicPayloads.Action.TRAIN, this.shown))
                .bounds(bx, this.height - MARGIN - 48, bw, 20).build());
        this.selectButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> MagicClient.send(MagicPayloads.Action.SELECT, this.shown))
                .bounds(bx, this.height - MARGIN - 26, bw, 20).build());
        this.fit();
        this.updateButtons();
        this.reveal();
        if (tab == TAB_MISSIONS) {
            this.askWhere();
        }
    }

    /** The page appears again: its letters fade in anew. */
    private void reveal() {
        this.shownAt = Util.getMillis();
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
        if (tab == TAB_MAGIC && !MagicClient.unlocked()) {
            this.open(TAB_BESTIARY);
        }
        this.updateButtons();
    }

    private void updateButtons() {
        MagicPayloads.Sync state = MagicClient.state();
        if (this.trainButton == null) {
            return;
        }
        boolean visible = tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SHOP && state != null && state.unlocked();
        this.trainButton.visible = visible;
        this.selectButton.visible = visible;
        if (state == null) {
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

    /** Where the page's content starts (below the sub-tabs, if the tab has them). */
    private int contentTop() {
        return this.header + (SUB_KEYS[tab].length > 0 ? SUB : 0);
    }

    private void open(int which) {
        tab = which;
        this.scroll = 0;
        this.updateButtons();
        this.reveal();
        if (tab == TAB_MISSIONS) {
            this.askWhere();
        }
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
        return tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SHOP && mouseX < this.treeRight && mouseY > this.treeTop;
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

    private void click(float pitch) {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && tab == TAB_MAGIC && mouseX >= this.buyX && mouseX < this.buyX + this.buyW && mouseY >= this.buyY && mouseY < this.buyY + 11) {
            // shift: ten points at once
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new MagicPayloads.Action(MagicPayloads.Action.PRACTICE, hasShiftDown() ? 10 : 1));
            this.click(1.2F);
            return true;
        }
        if (button == 0 && mouseY < STRIP) {
            // a tab, or the window buttons
            if (mouseX >= this.width - 22) {
                this.onClose();
                return true;
            }
            int hit = this.tabAt(mouseX);
            if (hit == TAB_MAGIC && !MagicClient.unlocked()) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F));
                return true;
            }
            if (hit >= 0 && hit != tab) {
                this.open(hit);
                this.click(1.4F);
            }
            return true;
        }
        if (button == 0 && mouseY >= this.header && mouseY < this.header + SUB) {
            for (int i = 0; i < this.subHits.size(); i++) {
                int[] r = this.subHits.get(i);
                if (mouseX >= r[0] && mouseX < r[1] && sub[tab] != i) {
                    sub[tab] = i;
                    this.scroll = 0;
                    this.updateButtons();
                    this.reveal();
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(tab == TAB_BESTIARY ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.UI_BUTTON_CLICK.value(),
                            tab == TAB_BESTIARY ? 1.0F : 1.6F));
                    return true;
                }
            }
        }
        if (button == 0 && tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SPELLS) {
            Spell card = this.cardAt(mouseX, mouseY);
            if (card != null) {
                MagicClient.send(MagicPayloads.Action.SELECT, card);
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_HIT, 1.5F));
                return true;
            }
        }
        if (button == 0 && tab == TAB_BESTIARY && sub[TAB_BESTIARY] != SUB_ITEMS && knowsMorph() && mouseY > this.contentTop()) {
            for (BeastCard card : this.beastCards) {
                if (mouseX >= card.x() && mouseX < card.x() + BEAST_W && mouseY >= card.y() && mouseY < card.y() + BEAST_H
                        && Bestiary.client.getOrDefault(card.id(), 0) > 0) {
                    boolean same = card.id().equals(com.marco.otherside.magic.Morph.clientChosen);
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.magic.Morph.Choose(same ? "" : card.id().toString()));
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, same ? 0.8F : 1.3F));
                    return true;
                }
            }
        }
        if (button == 0 && tab == TAB_MISSIONS) {
            int hit = this.medalAt(mouseX, mouseY);
            if (hit >= 0) {
                if (hit > Missions.current(Bestiary.client)) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F));
                } else {
                    this.mission = hit;
                    this.askWhere();
                    this.reveal();
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.3F));
                }
                return true;
            }
            if (this.searchHit != null && mouseX >= this.searchHit[0] && mouseX < this.searchHit[2] && mouseY >= this.searchHit[1] && mouseY < this.searchHit[3]) {
                Missions.client.remove(this.picked());
                this.askWhere();
                this.click(1.0F);
                return true;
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
        boolean cards = tab == TAB_BESTIARY || tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SPELLS;
        if (scrollY != 0.0D && cards && mouseY > this.contentTop()) {
            int room = this.height - this.contentTop() - 20;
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
    // Letters that appear
    // ---------------------------------------------------------------------

    /** Milliseconds a letter takes to fade in, and after which every letter of a page is up. */
    private static final float LETTER_FADE = 180.0F;
    private static final long REVEAL_ALL = 2200L;

    /** When the letter at ({@code x}, {@code y}) starts to appear: a sweep down and across the page. */
    private float letterStart(float x, float y) {
        return Math.max(0.0F, y - this.header) * 1.1F + x * 0.3F;
    }

    /**
     * Draws {@code text} at ({@code x}, {@code y}) at {@code scale}: while the page is appearing, letter by letter, each
     * fading in and rising into place a little after the one before it; returns the width drawn (unscaled).
     */
    private int text(GuiGraphics g, String text, float x, float y, int color, boolean shadow, float scale) {
        long since = Util.getMillis() - this.shownAt;
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        int width = this.font.width(text);
        if (since > REVEAL_ALL) {
            g.drawString(this.font, text, 0, 0, color, shadow);
            g.pose().popPose();
            return width;
        }
        float start = this.letterStart(x, y);
        float alphaOf = (color >>> 24) / 255.0F;
        int at = 0;
        int i = 0;
        for (int offset = 0; offset < text.length(); ) {
            int cp = text.codePointAt(offset);
            String letter = new String(Character.toChars(cp));
            offset += Character.charCount(cp);
            float t = (since - start - i * 14.0F) / LETTER_FADE;
            i++;
            int w = this.font.width(letter);
            if (t > 0.0F) {
                float k = Math.min(1.0F, t);
                int a = Math.round(alphaOf * k * 255.0F);
                if (a > 6 && !letter.isBlank()) {
                    float rise = (1.0F - k) * (1.0F - k) * 5.0F;
                    g.pose().pushPose();
                    g.pose().translate(at, rise, 0.0F);
                    g.drawString(this.font, letter, 0, 0, a << 24 | color & 0xFFFFFF, shadow);
                    g.pose().popPose();
                }
            }
            at += w;
        }
        g.pose().popPose();
        return width;
    }

    private int text(GuiGraphics g, Component text, float x, float y, int color, boolean shadow) {
        return this.text(g, text.getString(), x, y, color, shadow, 1.0F);
    }

    /** Text at three-quarter size, cut to {@code width}. */
    private void small(GuiGraphics g, String text, int x, int y, int width, int color) {
        this.text(g, this.font.plainSubstrByWidth(text, (int) (width / 0.75F)), x, y, color, false, 0.75F);
    }

    /** Wrapped text; returns the y below it (stops at {@code bottom}). */
    private int para(GuiGraphics g, Component text, int x, int y, int width, int color, int bottom) {
        for (FormattedCharSequence line : this.font.split(text, width)) {
            if (y + 10 > bottom) {
                break;
            }
            StringBuilder plain = new StringBuilder();
            line.accept((index, style, cp) -> {
                plain.appendCodePoint(cp);
                return true;
            });
            this.text(g, plain.toString(), x, y, color, false, 1.0F);
            y += 10;
        }
        return y + 1;
    }

    // ---------------------------------------------------------------------
    // Rendering: backgrounds
    // ---------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        switch (tab) {
            case TAB_BESTIARY -> this.bookBackground(g);
            case TAB_MISSIONS -> this.mapBackground(g);
            default -> this.magicBackground(g);
        }
    }

    /** The magic tab: deep violet, a faint grid under the tree that moves with it, a cyan rule under the header. */
    private void magicBackground(GuiGraphics g) {
        g.fillGradient(0, 0, this.width, this.height, 0xF4140A26, 0xF40A0614);
        g.fillGradient(0, STRIP, this.width, this.header, 0xF42A1848, 0xF4140A26);
        g.fill(0, this.header, this.width, this.header + SUB, 0xF41A1030);
        g.fill(MARGIN, this.header + SUB, this.width - MARGIN, this.header + SUB + 1, 0x803FD8FF);
        if (sub[TAB_MAGIC] != SUB_SHOP || !MagicClient.unlocked()) {
            return;
        }
        float grid = 16.0F * this.zoom;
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
        // the spell panel
        g.fill(this.panelX, this.contentTop() + 8, this.width - MARGIN, this.height - MARGIN, 0xD0100A1E);
        g.renderOutline(this.panelX, this.contentTop() + 8, this.panelW, this.height - MARGIN - this.contentTop() - 8, 0x603FD8FF);
    }

    /** The bestiary: a leather band with gilt rules, then a parchment page, darker toward its edges, with a few stains. */
    private void bookBackground(GuiGraphics g) {
        g.fill(0, 0, this.width, this.height, 0xFF2A160A);
        g.fillGradient(0, STRIP, this.width, this.header, LEATHER, 0xFF2E180C);
        // the band's tooling: a gilt double rule and small studs
        g.fill(0, STRIP + 3, this.width, STRIP + 4, 0xFFB8903A);
        g.fill(0, this.header - 4, this.width, this.header - 3, 0xFFB8903A);
        for (int x = 18; x < this.width; x += 36) {
            g.fill(x, STRIP + 6, x + 2, STRIP + 8, 0xFF8A6A2A);
        }
        int top = this.header;
        g.fillGradient(0, top, this.width, this.height, PARCHMENT, PARCHMENT_DARK);
        // darker toward the edges, as old paper is
        for (int i = 0; i < 10; i++) {
            int a = (10 - i) * 6 << 24;
            g.fill(i, top, i + 1, this.height, a | 0x5A3A10);
            g.fill(this.width - i - 1, top, this.width - i, this.height, a | 0x5A3A10);
            g.fill(0, this.height - i - 1, this.width, this.height - i, a | 0x5A3A10);
        }
        // foxing: a few faint stains, always in the same places
        java.util.Random random = new java.util.Random(7L);
        for (int i = 0; i < 14; i++) {
            int x = random.nextInt(Math.max(1, this.width));
            int y = top + random.nextInt(Math.max(1, this.height - top));
            int r = 3 + random.nextInt(9);
            for (int dy = -r; dy <= r; dy++) {
                int half = (int) Math.sqrt(r * r - dy * dy);
                g.fill(x - half, y + dy, x + half, y + dy + 1, 0x0C6A4A1A);
            }
        }
        // the ribbon row of the sub-tabs
        g.fill(MARGIN, top + SUB - 1, this.width - MARGIN, top + SUB, 0x806A4A2A);
    }

    /** The missions: a deep sea-green chart with lines of latitude and longitude, a wooden band on top. */
    private void mapBackground(GuiGraphics g) {
        g.fillGradient(0, 0, this.width, this.height, MAP_SEA, 0xFF061416);
        g.fillGradient(0, STRIP, this.width, this.header, WOOD, 0xFF3A2410);
        for (int y = STRIP + 7; y < this.header - 2; y += 9) {
            g.fill(0, y, this.width, y + 1, 0x302A1608); // the planks
        }
        g.fill(0, this.header - 2, this.width, this.header, MAP_GOLD);
        for (int x = 24; x < this.width; x += 32) {
            g.fill(x, this.header, x + 1, this.height, 0x143FD8C8);
        }
        for (int y = this.header + 24; y < this.height; y += 32) {
            g.fill(0, y, this.width, y + 1, 0x143FD8C8);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTabs(g, mouseX, mouseY);
        this.subHits.clear();
        switch (tab) {
            case TAB_BESTIARY -> {
                this.bookHeader(g);
                this.renderSubTabs(g, mouseX, mouseY);
                if (sub[TAB_BESTIARY] == SUB_ITEMS) {
                    this.renderItems(g);
                } else {
                    this.renderBestiary(g, mouseX, mouseY, sub[TAB_BESTIARY] == SUB_DEFEATED);
                }
            }
            case TAB_MISSIONS -> this.renderMissions(g, mouseX, mouseY, partialTick);
            default -> this.renderMagic(g, mouseX, mouseY);
        }
    }

    private void renderMagic(GuiGraphics g, int mouseX, int mouseY) {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null || !state.unlocked()) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(0.0F, STRIP, 0.0F);
        this.renderHeader(g, state);
        g.pose().popPose();
        this.renderSubTabs(g, mouseX, mouseY);
        if (sub[TAB_MAGIC] == SUB_SPELLS) {
            this.renderSpells(g, state, mouseX, mouseY);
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
    // The browser: tabs, sub-tabs, address bar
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

    /** The colour of the open tab: the same as its page's band. */
    private static int tabColor(int which) {
        return which == TAB_BESTIARY ? LEATHER : which == TAB_MISSIONS ? WOOD : 0xFF2A1848;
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
        this.renderTab(g, tab, tabColor(tab), true);
        if (hover == TAB_MAGIC && !MagicClient.unlocked()) {
            this.setTooltipForNextRenderPass(Component.translatable("screen.otherside.magic.tab_locked"));
        }
        // the window buttons: minimise, maximise (for show) and close
        int bx = this.width - 66;
        g.drawString(this.font, "—", bx + 6, 7, 0xFF8A7AA8, false);
        g.renderOutline(bx + 27, 7, 8, 7, 0xFF8A7AA8);
        boolean overClose = mouseY < STRIP && mouseX >= this.width - 22;
        if (overClose) {
            g.fill(this.width - 22, 0, this.width, STRIP, 0xFFC42B1C);
        }
        g.drawString(this.font, "✕", this.width - 15, 7, overClose ? 0xFFFFFFFF : 0xFFB8A8D8, false);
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
        boolean locked = i == TAB_MAGIC && !MagicClient.unlocked();
        g.pose().pushPose();
        g.pose().translate(x + 8, top + 3, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.renderItem(new ItemStack(TAB_ICONS[i]), 0, 0);
        g.pose().popPose();
        if (locked) {
            // over the icon (items are drawn in front)
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 300.0F);
            g.fill(x + 7, top + 2, x + 21, top + 16, 0xB00C0716);
            padlock(g, x + 11, top + 5, 0xFFB8A8D8);
            g.pose().popPose();
        }
        String title = this.font.plainSubstrByWidth(Component.translatable("screen.otherside.magic.tab." + TAB_KEYS[i]).getString(), w - 34);
        g.drawString(this.font, title, x + 24, top + 5, locked ? 0xFF5A4A78 : open ? 0xFFFFFFFF : 0xFF9A8AB8, false);
        g.drawString(this.font, "×", x + w - 12, top + 5, open ? 0xFFB8A8D8 : 0xFF5A4A78, false);
    }

    /** A small padlock (7 x 8) with its top-left at ({@code x}, {@code y}). */
    private static void padlock(GuiGraphics g, int x, int y, int color) {
        g.fill(x + 1, y, x + 6, y + 1, color);
        g.fill(x + 1, y, x + 2, y + 3, color);
        g.fill(x + 5, y, x + 6, y + 3, color);
        g.fill(x, y + 3, x + 7, y + 8, color);
        g.fill(x + 3, y + 4, x + 4, y + 6, 0xFF0C0716);
    }

    /** The row of sub-tabs: bookmarks in the browser, ribbons in the book. Remembers where each is for clicks. */
    private void renderSubTabs(GuiGraphics g, int mouseX, int mouseY) {
        String[] keys = SUB_KEYS[tab];
        int x = MARGIN;
        int y = this.header;
        boolean book = tab == TAB_BESTIARY;
        for (int i = 0; i < keys.length; i++) {
            String label = Component.translatable("screen.otherside.magic.sub." + keys[i]).getString();
            int w = this.font.width(label) + (book ? 16 : 22);
            boolean on = sub[tab] == i;
            boolean over = mouseY >= y && mouseY < y + SUB && mouseX >= x && mouseX < x + w;
            if (book) {
                // a ribbon hanging from the band, the open one longer and red
                int color = on ? 0xFF8A2A1A : over ? 0xFF6A4A2A : 0xFF4A3A22;
                g.fill(x, y, x + w, y + SUB - (on ? 1 : 3), color);
                g.fill(x + 2, y, x + 3, y + SUB - (on ? 1 : 3), 0x40FFFFFF);
                g.drawString(this.font, label, x + 8, y + 5, on ? 0xFFFFE8B0 : 0xFFE0C890, false);
            } else {
                // a bookmark: a star and the name, the open one lit
                if (on || over) {
                    g.fill(x, y + 2, x + w, y + SUB - 2, on ? 0xFF3A2468 : 0xFF2A1A48);
                }
                if (on) {
                    g.fill(x, y + SUB - 3, x + w, y + SUB - 2, 0xFF3FD8FF);
                }
                g.drawString(this.font, "★", x + 5, y + 5, on ? PRACTICE_COLOR : 0xFF8A7AA8, false);
                g.drawString(this.font, label, x + 16, y + 5, on ? 0xFFFFFFFF : 0xFFB8A8D8, false);
            }
            this.subHits.add(new int[]{x, x + w});
            x += w + 4;
        }
    }

    private final List<int[]> subHits = new ArrayList<>();

    /** The toolbar's address bar: back, forward and reload, then the page's address. */
    private int renderAddressBar(GuiGraphics g, int y) {
        g.drawString(this.font, "←  →  ↻", MARGIN, y + 3, 0xFF8A7AA8, false);
        int x = MARGIN + 44;
        int w = Mth.clamp((int) (this.width * 0.3F), 120, 260);
        g.fill(x, y, x + w, y + 14, 0xFF1A1030);
        g.renderOutline(x, y, w, 14, 0xFF5A3A90);
        g.fill(x + 5, y + 4, x + 9, y + 10, 0xFF6AE0A0); // the padlock
        g.fill(x + 6, y + 2, x + 8, y + 4, 0xFF6AE0A0);
        String url = "grimorio://" + Component.translatable("screen.otherside.magic.url." + SUB_KEYS[TAB_MAGIC][sub[TAB_MAGIC]]).getString();
        g.drawString(this.font, this.font.plainSubstrByWidth(url, w - 18), x + 13, y + 3, 0xFFE8E0FF, false);
        return x + w;
    }

    // ---------------------------------------------------------------------
    // Magic: Spells Bought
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
        int top = this.contentTop();
        if (state == null || mouseY < top + 22) {
            return null;
        }
        List<Spell> known = this.learned(state);
        int cols = this.cardColumns();
        for (int i = 0; i < known.size(); i++) {
            int x = MARGIN + (i % cols) * (CARD_W + 8);
            int y = top + 22 + (i / cols) * (CARD_H + 8) - this.scroll;
            if (mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H) {
                return known.get(i);
            }
        }
        return null;
    }

    /** A card for each spell learned: its icon, name, level, what it does now, its cost; the one cast with V marked. */
    private void renderSpells(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        List<Spell> known = this.learned(state);
        int top = this.contentTop();
        this.text(g, Component.translatable("screen.otherside.magic.my_spells", known.size()), MARGIN, top + 8, 0xFFA8F4FF, false);
        this.small(g, Component.translatable("screen.otherside.magic.my_spells_hint").getString(), MARGIN + 150, top + 9, this.width - MARGIN - 162, 0xFF8A7AA8);
        int cols = this.cardColumns();
        float boost = this.grimoire();
        boolean hasGrimoire = boost > 1.0F;
        g.enableScissor(0, top + 20, this.width, this.height);
        Spell hovered = this.cardAt(mouseX, mouseY);
        for (int i = 0; i < known.size(); i++) {
            Spell spell = known.get(i);
            int level = state.levels()[spell.ordinal()];
            int x = MARGIN + (i % cols) * (CARD_W + 8);
            int y = top + 22 + (i / cols) * (CARD_H + 8) - this.scroll;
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
            this.text(g, Component.translatable(spell.nameKey()), x + 46, y + 6, 0xFF000000 | spell.color, true);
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
        this.contentHeight = ((known.size() + cols - 1) / cols) * (CARD_H + 8) + 22;
    }

    // ---------------------------------------------------------------------
    // Bestiary (the old book)
    // ---------------------------------------------------------------------

    /** The buy-practice button as last drawn, and the mouse then. */
    private int buyX = -1000;
    private int buyY = -1000;
    private int buyW;
    private int mouseX;
    private int mouseY;

    private static final int BEAST_W = 84;
    private static final int BEAST_H = 84;
    /** The bestiary's cards as last drawn (for clicks): x, y and the creature. */
    private record BeastCard(int x, int y, ResourceLocation id) {
    }
    private final List<BeastCard> beastCards = new ArrayList<>();

    /** Whether the Shapeshift spell is known (the bestiary then picks its form). */
    private static boolean knowsMorph() {
        MagicPayloads.Sync state = MagicClient.state();
        return state != null && state.levels()[Spell.MORPH.ordinal()] > 0;
    }

    @Nullable
    private LivingEntity model(ResourceLocation id) {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        return this.models.computeIfAbsent(id, key -> {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
            return type != null && type.create(this.minecraft.level) instanceof LivingEntity living ? living : null;
        });
    }

    private static String name(ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.get(id).getDescription().getString();
    }

    /** The band of the book: its title, gilt, and how much of it is filled. */
    private void bookHeader(GuiGraphics g) {
        boolean big = this.toolbar >= 64;
        int y = STRIP + (big ? 14 : 9);
        Component title = Component.translatable("screen.otherside.magic.bestiary_title");
        this.text(g, title.getString(), MARGIN + 4, y, 0xFFE8C060, true, big ? 2.0F : 1.5F);
        var met = Bestiary.client;
        long defeated = met.values().stream().filter(n -> n > 0).count();
        int items = Bestiary.clientItems.size();
        String line = Component.translatable("screen.otherside.magic.bestiary_count", met.size(), defeated, items, modItems().size()).getString();
        this.text(g, line, MARGIN + 4, y + (big ? 22 : 16), 0xFFC8A870, false, 1.0F);
    }

    /**
     * The creatures: the bosses (all of them, the unknown ones as "???"), then every other creature met; or, with
     * {@code defeatedOnly}, only those defeated, most defeated first. Each card turns its model.
     */
    private void renderBestiary(GuiGraphics g, int mouseX, int mouseY, boolean defeatedOnly) {
        var met = Bestiary.client;
        this.beastCards.clear();
        int cols = Math.max(1, (this.width - 2 * MARGIN + 6) / (BEAST_W + 6));
        int top = this.contentTop() + 2;
        int y = top + 6 - this.scroll;
        g.enableScissor(0, top, this.width, this.height);
        if (defeatedOnly) {
            List<ResourceLocation> beaten = new ArrayList<>();
            met.forEach((id, n) -> {
                if (n > 0) {
                    beaten.add(id);
                }
            });
            beaten.sort((a, b) -> met.get(b) - met.get(a) != 0 ? met.get(b) - met.get(a) : name(a).compareTo(name(b)));
            int total = beaten.stream().mapToInt(met::get).sum();
            this.text(g, Component.translatable("screen.otherside.magic.defeated_title", beaten.size(), total), MARGIN, y, INK_RED, false);
            y += 14;
            if (beaten.isEmpty()) {
                this.small(g, Component.translatable("screen.otherside.magic.defeated_none").getString(), MARGIN, y, this.width - 2 * MARGIN, INK_FADED);
                y += 12;
            }
            y = this.beastGrid(g, beaten, met, cols, y, top, mouseX, mouseY, false);
        } else {
            long bossesMet = Bestiary.BOSSES.stream().filter(met::containsKey).count();
            this.text(g, Component.translatable("screen.otherside.magic.bosses", bossesMet, Bestiary.BOSSES.size()), MARGIN, y, INK_RED, false);
            y += 14;
            y = this.beastGrid(g, Bestiary.BOSSES, met, cols, y, top, mouseX, mouseY, true);
            List<ResourceLocation> creatures = new ArrayList<>();
            for (var id : met.keySet()) {
                if (!Bestiary.isBoss(id)) {
                    creatures.add(id);
                }
            }
            creatures.sort(java.util.Comparator.comparing(MagicScreen::name));
            y += 6;
            this.text(g, Component.translatable("screen.otherside.magic.creatures", creatures.size()), MARGIN, y, INK_RED, false);
            y += 14;
            if (knowsMorph()) {
                this.small(g, Component.translatable("screen.otherside.magic.form_hint").getString(), MARGIN, y, this.width - 2 * MARGIN, 0xFF2A7A3A);
                y += 12;
            }
            if (creatures.isEmpty()) {
                this.small(g, Component.translatable("screen.otherside.magic.creatures_none").getString(), MARGIN, y, this.width - 2 * MARGIN, INK_FADED);
                y += 12;
            }
            y = this.beastGrid(g, creatures, met, cols, y, top, mouseX, mouseY, false);
        }
        g.disableScissor();
        this.contentHeight = y + this.scroll - top;
    }

    /** A plate of the book: a sepia frame (gilt for the bosses), the creature turning, its name, kills and update. */
    private int beastGrid(GuiGraphics g, List<ResourceLocation> ids, Map<ResourceLocation, Integer> met,
                          int cols, int y, int top, int mouseX, int mouseY, boolean bosses) {
        for (int i = 0; i < ids.size(); i++) {
            var id = ids.get(i);
            int x = MARGIN + (i % cols) * (BEAST_W + 6);
            int cy = y + (i / cols) * (BEAST_H + 6);
            if (cy > this.height || cy + BEAST_H < top) {
                continue;
            }
            boolean known = met.containsKey(id);
            int edge = bosses ? 0xFF9A6A1A : 0xFF6A4A2A;
            g.fill(x, cy, x + BEAST_W, cy + BEAST_H, known ? 0x40FFF6DC : 0x30402810);
            g.renderOutline(x, cy, BEAST_W, BEAST_H, known ? edge : 0xFF8A7A5A);
            g.renderOutline(x + 2, cy + 2, BEAST_W - 4, 48, known ? 0x806A4A2A : 0x408A7A5A);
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
                g.pose().pushPose();
                g.pose().translate(x + BEAST_W / 2.0F - this.font.width("???"), cy + 20, 0.0F);
                g.pose().scale(2.0F, 2.0F, 1.0F);
                g.drawString(this.font, "???", 0, 0, 0xFFA89870, false);
                g.pose().popPose();
            }
            String label = known ? name(id) : "???";
            this.small(g, label, x + 4, cy + 53, BEAST_W - 8, known ? (bosses ? INK_GOLD : INK) : INK_FADED);
            int kills = met.getOrDefault(id, 0);
            String line = !known ? Component.translatable("screen.otherside.magic.unknown").getString()
                    : kills > 0 ? Component.translatable("screen.otherside.magic.defeated", kills).getString()
                    : Component.translatable("screen.otherside.magic.seen").getString();
            this.small(g, line, x + 4, cy + 63, BEAST_W - 8, kills > 0 ? 0xFF2A7A3A : INK_FADED);
            String version = known ? Additions.creature(id) : null;
            if (version != null) {
                this.small(g, Component.translatable(version.equals("Minecraft") ? "screen.otherside.magic.vanilla" : "screen.otherside.magic.added_in", version).getString(),
                        x + 4, cy + 73, BEAST_W - 8, 0xFF5A6A8A);
            }
            if (id.equals(com.marco.otherside.magic.Morph.clientChosen)) {
                // the Shapeshift form
                g.renderOutline(x - 1, cy - 1, BEAST_W + 2, BEAST_H + 2, 0xFF2A9A4A);
                g.renderOutline(x, cy, BEAST_W, BEAST_H, 0xFF2A9A4A);
                String form = Component.translatable("screen.otherside.magic.form").getString();
                g.fill(x + 2, cy + 2, x + 6 + this.font.width(form), cy + 12, 0xE0103A1C);
                g.drawString(this.font, form, x + 4, cy + 3, 0xFF8AFFA8, false);
            }
            this.beastCards.add(new BeastCard(x, cy, id));
        }
        return y + ((ids.size() + cols - 1) / cols) * (BEAST_H + 6);
    }

    @Nullable
    private static List<Item> modItems;

    /** The mod's items, in the order they were registered (not the creative tab's section markers). */
    private static List<Item> modItems() {
        if (modItems == null) {
            List<Item> items = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (id.getNamespace().equals(OtherSide.MODID) && item != OtherSide.SECTION_MARKER.get()) {
                    items.add(item);
                }
            }
            modItems = items;
        }
        return modItems;
    }

    private static final int ITEM_W = 112;
    private static final int ITEM_H = 40;

    /** The mod's items: first the ones found, with their name and update, then the others as dark "???". */
    private void renderItems(GuiGraphics g) {
        List<Item> items = new ArrayList<>(modItems());
        items.sort(java.util.Comparator.comparing(item -> !Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))));
        int cols = Math.max(1, (this.width - 2 * MARGIN + 6) / (ITEM_W + 6));
        int top = this.contentTop() + 2;
        int y = top + 6 - this.scroll;
        g.enableScissor(0, top, this.width, this.height);
        long found = items.stream().filter(item -> Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))).count();
        this.text(g, Component.translatable("screen.otherside.magic.items_title", found, items.size()), MARGIN, y, INK_RED, false);
        y += 12;
        this.small(g, Component.translatable("screen.otherside.magic.items_hint").getString(), MARGIN, y, this.width - 2 * MARGIN, INK_FADED);
        y += 12;
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            int x = MARGIN + (i % cols) * (ITEM_W + 6);
            int cy = y + (i / cols) * (ITEM_H + 6);
            if (cy > this.height || cy + ITEM_H < top) {
                continue;
            }
            boolean known = Bestiary.clientItems.contains(id);
            g.fill(x, cy, x + ITEM_W, cy + ITEM_H, known ? 0x40FFF6DC : 0x30402810);
            g.renderOutline(x, cy, ITEM_W, ITEM_H, known ? 0xFF6A4A2A : 0xFF8A7A5A);
            g.fill(x + 4, cy + 4, x + 36, cy + 36, known ? 0x30FFFFFF : 0x40281808);
            if (known) {
                g.pose().pushPose();
                g.pose().translate(x + 4, cy + 4, 0.0F);
                g.pose().scale(2.0F, 2.0F, 1.0F);
                g.renderItem(new ItemStack(item), 0, 0);
                g.pose().popPose();
            } else {
                g.drawString(this.font, "?", x + 18, cy + 16, 0xFFA89870, false);
            }
            this.small(g, known ? new ItemStack(item).getHoverName().getString() : "???", x + 40, cy + 6, ITEM_W - 44, known ? INK : INK_FADED);
            String version = Additions.item(id);
            if (known && version != null) {
                this.small(g, Component.translatable("screen.otherside.magic.added_in", version).getString(), x + 40, cy + 18, ITEM_W - 44, 0xFF5A6A8A);
            }
        }
        g.disableScissor();
        this.contentHeight = y + this.scroll - top + ((items.size() + cols - 1) / cols) * (ITEM_H + 6);
    }

    // ---------------------------------------------------------------------
    // Missions (the explorer's map)
    // ---------------------------------------------------------------------

    private static final int MEDAL = 18;
    /** The compass rose's size, in the top-right corner of the chart. */
    private static final int ROSE = 12;
    /** The search button of the details as last drawn: x0, y0, x1, y1. */
    @Nullable
    private int[] searchHit;

    /** The mission shown: the one picked, or the one now. */
    private int picked() {
        int now = Math.min(Missions.current(Bestiary.client), Missions.ALL.size() - 1);
        return this.mission >= 0 && this.mission <= now ? this.mission : now;
    }

    /** Asks the server where the picked mission's boss is, unless it already said. */
    private void askWhere() {
        int which = this.picked();
        if (!Missions.client.containsKey(which) && this.minecraft != null && this.minecraft.getConnection() != null) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Missions.Locate(which));
        }
    }

    private int mapRight() {
        return this.width - MARGIN - Mth.clamp((int) (this.width * 0.36F), 170, 260) - 10;
    }

    // The trail winds along the longer side of the chart (across a wide one, down a tall one)
    private int mapLeft() {
        return MARGIN + 24;
    }

    private int mapTop() {
        return this.header + 30;
    }

    private int mapBottom() {
        return this.height - 30;
    }

    private int mapEnd() {
        return this.mapRight() - 2 * ROSE - 14;
    }

    private boolean across() {
        return this.mapEnd() - this.mapLeft() >= this.mapBottom() - this.mapTop();
    }

    private float medalX(int i) {
        float t = i / (float) Math.max(1, Missions.ALL.size() - 1);
        int w = this.mapEnd() - this.mapLeft();
        return this.across() ? this.mapLeft() + w * t : this.mapLeft() + w * (0.5F + 0.3F * Mth.sin(i * 1.7F + 0.6F));
    }

    private float medalY(int i) {
        float t = i / (float) Math.max(1, Missions.ALL.size() - 1);
        int h = this.mapBottom() - this.mapTop();
        return this.across() ? this.mapTop() + h * (0.5F + 0.32F * Mth.sin(i * 1.7F + 0.6F)) : this.mapTop() + h * t;
    }

    /** The medals' radius: as big as they fit along the trail. */
    private int medalRadius() {
        float along = Math.max(this.mapEnd() - this.mapLeft(), this.mapBottom() - this.mapTop()) / (float) Math.max(1, Missions.ALL.size() - 1);
        return Mth.clamp(Math.round(along * 0.36F), 9, MEDAL);
    }

    private int medalAt(double mouseX, double mouseY) {
        int r = this.medalRadius() + 2;
        for (int i = 0; i < Missions.ALL.size(); i++) {
            double dx = mouseX - this.medalX(i);
            double dy = mouseY - this.medalY(i);
            if (dx * dx + dy * dy <= r * r) {
                return i;
            }
        }
        return -1;
    }

    private void renderMissions(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var bestiary = Bestiary.client;
        int now = Missions.current(bestiary);
        int total = Missions.ALL.size();
        // the band: the title and the trail so far
        boolean big = this.toolbar >= 64;
        int ty = STRIP + (big ? 12 : 8);
        this.text(g, Component.translatable("screen.otherside.magic.missions_title").getString(), MARGIN + 4, ty, 0xFFFFE8B0, true, big ? 2.0F : 1.5F);
        int barX = this.width - MARGIN - 180;
        this.text(g, Component.translatable("screen.otherside.magic.missions_count", now, total), barX, ty + 2, 0xFFFFE8B0, true);
        MagicClient.bar(g, barX, ty + 14, 168, now / (float) total, MAP_GOLD, 0xFFFFF0B0);

        float time = (Util.getMillis() % 3_600_000L) / 50.0F;
        // the compass rose in the corner of the chart
        this.compass(g, this.mapRight() - ROSE - 4, this.header + ROSE + 14, ROSE, time);
        // the trail: gold where walked, dashed ahead
        for (int i = 0; i + 1 < total; i++) {
            this.trail(g, this.medalX(i), this.medalY(i), this.medalX(i + 1), this.medalY(i + 1), i < now, time);
        }
        int hover = this.medalAt(mouseX, mouseY);
        for (int i = 0; i < total; i++) {
            this.medal(g, i, now, i == this.picked(), i == hover, time);
        }
        this.missionPanel(g, this.picked(), now, mouseX, mouseY);
        if (hover >= 0) {
            List<Component> lines = new ArrayList<>();
            if (hover > now) {
                lines.add(Component.translatable("screen.otherside.magic.mission_locked").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.literal(name(Missions.ALL.get(hover).boss())).withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable(hover < now ? "screen.otherside.magic.mission_done" : "screen.otherside.magic.mission_now")
                        .withStyle(hover < now ? ChatFormatting.GREEN : ChatFormatting.AQUA));
            }
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    /** A leg of the trail between two medals: solid gold once walked, a dashed line of dots ahead (drifting along). */
    private void trail(GuiGraphics g, float x0, float y0, float x1, float y1, boolean walked, float time) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        for (int i = 0; i <= (int) length; i++) {
            float t = i / length;
            int px = Math.round(x0 + dx * t);
            int py = Math.round(y0 + dy * t);
            if (walked) {
                g.fill(px - 1, py - 1, px + 2, py + 2, MAP_GOLD);
            } else if (Mth.positiveModulo(i - time * 0.6F, 9.0F) < 3.0F) {
                g.fill(px - 1, py - 1, px + 1, py + 1, 0xA0E8D8A8);
            }
        }
    }

    /** A boss's medal: ticked and gold once defeated, pulsing with a bobbing mark while it is the one now, locked after. */
    private void medal(GuiGraphics g, int i, int now, boolean picked, boolean hover, float time) {
        int cx = Math.round(this.medalX(i));
        int cy = Math.round(this.medalY(i));
        int r = this.medalRadius() + (hover ? 2 : 0);
        var mission = Missions.ALL.get(i);
        boolean done = i < now;
        boolean current = i == now;
        if (picked) {
            disc(g, cx, cy, r + 5, 0x60FFFFFF);
        }
        int ring = done ? MAP_GOLD : current ? mix(0xFF2A8A9A, 0xFF7FF4FF, 0.5F + 0.5F * Mth.sin(time * 0.2F)) : 0xFF3A4A4A;
        if (current) {
            disc(g, cx, cy, r + 3 + Math.round(2.0F * (0.5F + 0.5F * Mth.sin(time * 0.2F))), 0x403FD8E8);
        }
        disc(g, cx, cy, r, ring);
        disc(g, cx, cy, r - 3, done ? 0xFF4A3410 : current ? 0xFF0E3A40 : 0xFF141E1E);
        if (i <= now) {
            float scale = r / 12.0F;
            g.pose().pushPose();
            g.pose().translate(cx - 8.0F * scale, cy - 8.0F * scale, 0.0F);
            g.pose().scale(scale, scale, 1.0F);
            g.renderItem(new ItemStack(mission.icon()), 0, 0);
            g.pose().popPose();
        } else {
            padlock(g, cx - 3, cy - 4, 0xFF6A7A7A);
        }
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 300.0F);
        if (done) {
            // the tick
            int bx = cx + r - 8;
            int by = cy - r + 1;
            disc(g, bx + 4, by + 4, 6, 0xFF2A8A3A);
            g.drawString(this.font, "✔", bx + 1, by, 0xFFFFFFFF, false);
        }
        if (current) {
            float bob = Mth.sin(time * 0.25F) * 2.5F;
            g.pose().translate(cx - 2.0F, cy - r - 14 + bob, 0.0F);
            g.pose().scale(1.5F, 1.5F, 1.0F);
            g.drawString(this.font, "!", 0, 0, 0xFFFFE040, true);
        }
        g.pose().popPose();
        String label = i > now ? "???" : Component.translatable("screen.otherside.magic.mission_n", i + 1).getString();
        int lw = this.font.width(label);
        this.text(g, label, cx - lw * 0.375F, cy + r + 4, i > now ? 0xFF6A7A7A : 0xFFFFE8B0, true, 0.75F);
    }

    /** A small compass rose: the needle swings gently. */
    private void compass(GuiGraphics g, int cx, int cy, int r, float time) {
        disc(g, cx, cy, r, 0x40E8D8A8);
        disc(g, cx, cy, r - 2, 0x60061416);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(time * 0.03F) * 12.0F));
        for (int k = 0; k < r - 3; k++) {
            int half = Math.max(0, 2 - k / 5);
            g.fill(-half, -k - 1, half + 1, -k, 0xFFE05040);
            g.fill(-half, k, half + 1, k + 1, 0xFFE8D8A8);
        }
        g.pose().popPose();
        g.drawString(this.font, "N", cx - 2, cy - r - 10, 0xFFE8D8A8, false);
    }

    /** The details of mission {@code i}: a parchment card with the boss, where it lives and where its structure is. */
    private void missionPanel(GuiGraphics g, int i, int now, int mouseX, int mouseY) {
        int x0 = this.mapRight() + 10;
        int x1 = this.width - MARGIN;
        int y0 = this.header + 10;
        int y1 = this.height - MARGIN;
        int w = x1 - x0;
        g.fill(x0 + 3, y0 + 3, x1 + 3, y1 + 3, 0x60000000);
        g.fillGradient(x0, y0, x1, y1, PARCHMENT, PARCHMENT_DARK);
        g.renderOutline(x0, y0, w, y1 - y0, 0xFF6A4A2A);
        g.renderOutline(x0 + 2, y0 + 2, w - 4, y1 - y0 - 4, 0x806A4A2A);
        int x = x0 + 8;
        int y = y0 + 8;
        int tw = w - 16;
        this.searchHit = null;
        if (now >= Missions.ALL.size() && this.mission < 0) {
            y = this.para(g, Component.translatable("screen.otherside.magic.missions_all_done"), x, y, tw, INK_RED, y1 - 8);
        }
        var mission = Missions.ALL.get(i);
        boolean done = i < now;
        this.text(g, Component.translatable("screen.otherside.magic.mission_n", i + 1).getString(), x, y, INK_FADED, false, 1.0F);
        String status = Component.translatable(done ? "screen.otherside.magic.mission_done" : "screen.otherside.magic.mission_now").getString();
        int sw = this.font.width(status) + 6;
        g.fill(x1 - 8 - sw, y - 1, x1 - 8, y + 9, done ? 0xFF2A7A3A : 0xFF1A6A7A);
        g.drawString(this.font, status, x1 - 5 - sw, y, 0xFFFFFFFF, false);
        y += 12;
        this.small(g, Component.translatable("screen.otherside.magic.mission_goal", name(mission.boss())).getString(), x, y, tw, INK_RED);
        y += 10;
        // from the bottom up: the search button, then where the structure is (it comes first), then the rest above
        Component again = Component.translatable("screen.otherside.magic.mission_search");
        int bw = this.font.width(again) + 10;
        int by = y1 - 20;
        boolean over = mouseX >= x && mouseX < x + bw && mouseY >= by && mouseY < by + 13;
        g.fill(x, by, x + bw, by + 13, over ? 0xFF6A4A2A : 0xFF4A3A22);
        g.drawString(this.font, again, x + 5, by + 3, 0xFFFFE8B0, false);
        this.searchHit = new int[]{x, by, x + bw, by + 13};
        Missions.Located where = Missions.client.get(i);
        int whereH = where != null && where.state() == Missions.FOUND ? 44 : 22;
        int wy = by - 4 - whereH;
        if (where == null) {
            this.small(g, Component.translatable("screen.otherside.magic.mission_searching").getString(), x, wy + 8, tw, INK_FADED);
        } else if (where.state() == Missions.FOUND) {
            this.small(g, Component.translatable("screen.otherside.magic.mission_coords").getString(), x, wy, tw, INK);
            this.text(g, "X ~" + where.x() + "   Z ~" + where.z(), x, wy + 9, INK_GOLD, false, 1.25F);
            if (this.minecraft.player != null) {
                double dx = where.x() + 0.5D - this.minecraft.player.getX();
                double dz = where.z() + 0.5D - this.minecraft.player.getZ();
                int distance = (int) Math.sqrt(dx * dx + dz * dz);
                // the arrow: where it is, turned to where the player faces
                float angle = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F - this.minecraft.player.getYRot();
                this.arrow(g, x + 8, wy + 32, angle);
                this.small(g, Component.translatable("screen.otherside.magic.mission_distance", Missions.approx(distance)).getString(), x + 20, wy + 29, tw - 20, INK);
            }
        } else {
            String key = switch (where.state()) {
                case Missions.NOT_OVERWORLD -> "screen.otherside.magic.mission_overworld";
                case Missions.LOCKED -> "screen.otherside.magic.mission_locked";
                default -> "screen.otherside.magic.mission_not_found";
            };
            int ly = wy;
            for (FormattedCharSequence line : this.font.split(Component.translatable(key), (int) (tw / 0.75F))) {
                StringBuilder plain = new StringBuilder();
                line.accept((index, style, cp) -> {
                    plain.appendCodePoint(cp);
                    return true;
                });
                if (ly + 8 <= by - 2) {
                    this.text(g, plain.toString(), x, ly, INK_RED, false, 0.75F);
                }
                ly += 8;
            }
        }
        // the boss turning, and where it lives, in what room is left
        int room = wy - 4 - y;
        int box = Mth.clamp(room / 2, 0, 90);
        if (box >= 24) {
            g.fill(x, y, x1 - 8, y + box, 0x30402810);
            g.renderOutline(x, y, tw, box, 0x806A4A2A);
            LivingEntity model = this.model(mission.boss());
            if (model != null) {
                int scale = (int) Math.max(4, Math.min(30, (box - 8) / Math.max(model.getBbHeight(), model.getBbWidth())));
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 2, y + 2, x1 - 10, y + box - 2,
                        scale, 0.0625F, mouseX, mouseY, model);
            }
            y += box + 4;
        }
        y = this.smallPara(g, Component.translatable(mission.placeKey()), x, y, tw, INK, wy - 2);
        this.smallPara(g, Component.translatable(mission.hintKey()), x, y, tw, INK_FADED, wy - 2);
    }

    /** Wrapped text at three-quarter size; returns the y below it (stops at {@code bottom}). */
    private int smallPara(GuiGraphics g, Component text, int x, int y, int width, int color, int bottom) {
        for (FormattedCharSequence line : this.font.split(text, (int) (width / 0.75F))) {
            if (y + 8 > bottom) {
                break;
            }
            StringBuilder plain = new StringBuilder();
            line.accept((index, style, cp) -> {
                plain.appendCodePoint(cp);
                return true;
            });
            this.text(g, plain.toString(), x, y, color, false, 0.75F);
            y += 8;
        }
        return y + 1;
    }

    /** An arrow pointing at {@code angle} degrees (0: straight ahead, up the screen). */
    private void arrow(GuiGraphics g, int cx, int cy, float angle) {
        disc(g, cx, cy, 8, 0x40402810);
        g.pose().pushPose();
        g.pose().translate(cx + 0.5F, cy + 0.5F, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));
        g.fill(-1, -2, 1, 6, INK_RED);
        for (int k = 0; k < 4; k++) {
            g.fill(-k, -6 + k, k + 1, -5 + k, INK_RED);
        }
        g.pose().popPose();
    }

    // ---------------------------------------------------------------------
    // Magic: the header and the XP Shop's tree and panel
    // ---------------------------------------------------------------------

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
            this.small(g, Component.translatable("screen.otherside.magic.grow", Math.round(MagicData.MANA_PER_GROWTH - state.growth()), MagicData.MAX_MAX_MANA).getString(),
                    x, top + 22, barW, 0xFF8A7AA8);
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
        this.buyY = top + 20 + STRIP;
        this.buyW = bw;
        boolean can = state.xp() >= MagicData.PRACTICE_COST;
        boolean over = can && this.mouseX >= this.buyX && this.mouseX < this.buyX + bw && this.mouseY >= this.buyY && this.mouseY < this.buyY + 11;
        int by = top + 20;
        g.fill(this.buyX, by, this.buyX + bw, by + 11, can ? (over ? 0xFF6A4A14 : 0xFF3A2A10) : 0xFF1E1A16);
        g.renderOutline(this.buyX, by, bw, 11, can ? PRACTICE_COLOR : 0xFF3A3428);
        g.drawString(this.font, buy, this.buyX + 4, by + 2, can ? PRACTICE_LIGHT : 0xFF6A6050, false);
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
            // locked: a padlock and the practice level that opens it (the tooltip says it in full)
            String text = String.valueOf(spell.practice);
            float s = 0.75F;
            int w = 9 + Math.round(this.font.width(text) * s);
            int lx = cx - w / 2;
            padlock(g, lx, cy + r + 3, 0xFF9A8A60);
            g.pose().pushPose();
            g.pose().translate(lx + 9, cy + r + 4, 0.0F);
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
        int y = this.contentTop() + 16;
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
        this.text(g, name.getString(), nx, y + 1, 0xFF000000 | spell.color, true, nameScale);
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

    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    private static String seconds(int ticks) {
        return number(ticks / 20.0F);
    }
}
