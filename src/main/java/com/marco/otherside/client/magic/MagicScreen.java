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
    private static final float MIN_ZOOM = 0.35F;
    private static final float MAX_ZOOM = 2.5F;

    /** The tab strip's height, and the sub-tab row's. */
    private static final int STRIP = 22;
    private static final int SUB = 18;
    private static final int TABS = 6;
    private static final int TAB_MAGIC = 0;
    private static final int TAB_BESTIARY = 1;
    private static final int TAB_MISSIONS = 2;
    private static final int TAB_COMBAT = 3;
    private static final int TAB_RACE = 4;
    private static final int TAB_SOUL = 5;
    private static final String[] TAB_KEYS = {"magic", "bestiary", "missions", "combat", "race", "reincarnation"};
    /** The sub-tabs of each tab (none for the missions and the race). */
    private static final String[][] SUB_KEYS = {{"shop", "spells"}, {"met", "defeated", "items"}, {}, {"skills", "weapons"}, {}, {}};
    private static final int SUB_SHOP = 0;
    private static final int SUB_SPELLS = 1;
    private static final int SUB_MET = 0;
    private static final int SUB_DEFEATED = 1;
    private static final int SUB_ITEMS = 2;
    /** The tab and sub-tabs open (kept while the game runs). */
    private static int tab = TAB_MAGIC;
    private static final int[] sub = new int[TABS];

    // The looks: the violet browser (magic), the old book (bestiary), the explorer's map (missions)
    // The themes are dark and plain: a near-black page in each tab's own hue, light ink, one thin gilt rule
    private static final int INK = 0xFFE2D5BC;
    private static final int INK_RED = 0xFFE09878;
    private static final int INK_GOLD = 0xFFD9B566;
    private static final int INK_FADED = 0xFF857A6A;
    private static final int INK_BLUE = 0xFF8AA6C8;
    private static final int PAGE = 0xFF15120F;
    private static final int PAGE_DARK = 0xFF0D0B0A;
    private static final int BOOK_BAND = 0xFF1B1713;
    private static final int MAGIC_BAND = 0xFF120F1A;
    private static final int MAP_BAND = 0xFF0F181A;
    private static final int MAP_SEA = 0xFF0B1214;
    private static final int MAP_GOLD = 0xFFD8B055;
    private static final int PANEL = 0xF0101719;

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

    /** Development aid: the bestiary page the next screen opens on. */
    @Nullable
    private static ResourceLocation pendingPage;
    private static boolean pendingItem;

    /** Development aid: the next screen opens on the bestiary's page of a creature (or an item). */
    public static void showPage(ResourceLocation id, boolean item) {
        show(TAB_BESTIARY, item ? SUB_ITEMS : SUB_MET);
        pendingPage = id;
        pendingItem = item;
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
    /** 1.84.0: the tree is seen in 3D: how it is turned (radians), kept while the game runs, and whether a drag turns it. */
    private static float treeYaw = -0.55F;
    private static float treePitch = 0.22F;
    private boolean turning;
    /** The eye's distance, in the tree's own units. */
    private static final float EYE = 520.0F;
    /** When the page last appeared (its letters fade in from then). */
    private long shownAt;
    /** When the screen opened (it grows in from the middle, fading in, the tabs dropping into place). */
    private final long openedAt = Util.getMillis();
    /** When the tab last changed, and which way (the page slides in from that side). */
    private long switchedAt;
    private int switchDir;
    /** Milliseconds the screen takes to open, and a page to slide in. */
    private static final float OPEN_MS = 420.0F;
    private static final float SWITCH_MS = 240.0F;
    /** The mission picked on the map (-1: the one now). */
    private int mission = -1;
    /** The bestiary page open (a creature, or an item with {@link #detailItem}); null: the plates. */
    @Nullable
    private ResourceLocation detail;
    private boolean detailItem;
    private long detailAt;
    /** The plates' scroll, back when the page closes. */
    private int platesScroll;
    /** The page's back link and Shapeshift button as last drawn: x0, y0, x1, y1. */
    @Nullable
    private int[] backHit;
    @Nullable
    private int[] formHit;
    /** The sub-tab underline, sliding to the open sub-tab: left and right ends. */
    private float underX0 = -1.0F;
    private float underX1;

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
        if (pendingPage != null) {
            this.detail = pendingPage;
            this.detailItem = pendingItem;
            this.detailAt = Util.getMillis();
            pendingPage = null;
        }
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
            if (spell.merged()) {
                continue; // (a mode of Building now)
            }
            minX = Math.min(minX, spell.treeX - 0.6F);
            maxX = Math.max(maxX, spell.treeX + 0.6F);
            minY = Math.min(minY, spell.treeY - 0.6F);
            maxY = Math.max(maxY, spell.treeY + 0.9F);
        }
        float w = this.treeRight - 24;
        float h = this.height - this.treeTop - 34;
        this.zoom = Mth.clamp(Math.min(w / ((maxX - minX) * STEP), h / ((maxY - minY) * STEP)) * 0.82F, MIN_ZOOM, 2.0F);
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

    private boolean knowsGrimoireSpells() {
        return this.minecraft != null && this.minecraft.player != null
                && com.marco.otherside.magic.Magic.knowsGrimoireSpells(this.minecraft.player);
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
        if (which != tab) {
            this.switchDir = which > tab ? 1 : -1;
            this.switchedAt = Util.getMillis();
        }
        tab = which;
        this.scroll = 0;
        this.detail = null;
        this.underX0 = -1.0F;
        this.updateButtons();
        this.reveal();
        if (tab == TAB_MISSIONS) {
            this.askWhere();
        }
    }

    // ---------------------------------------------------------------------
    // The tree: positions, mouse
    // ---------------------------------------------------------------------

    /** How deep a spell sits: each school on its own plane, the further spells of a branch a little further out. */
    private static float treeZ(Spell spell) {
        float plane = switch (spell.group) {
            case BASIC -> 0.5F;
            case ADVANCED -> 1.7F;
            case GRIMOIRE_BASIC -> -0.7F;
            case GRIMOIRE_ADVANCED -> -2.0F;
            case UTILITY -> -0.4F;
            case UTILITY_ADVANCED -> 1.2F;
        };
        return (plane + (spell.ordinal() % 3 - 1) * 0.35F) * STEP * 1.5F;
    }

    /** The sway of the tree left alone. */
    private float yawNow() {
        return treeYaw + (this.turning ? 0.0F : Mth.sin((Util.getMillis() % 62_832L) / 2000.0F) * 0.07F);
    }

    /** A point of the tree on the screen: x, y and how large things there look (1: at the book's depth). */
    private float[] project(float x, float y, float z) {
        float yaw = this.yawNow();
        float xr = x * Mth.cos(yaw) + z * Mth.sin(yaw);
        float zr = z * Mth.cos(yaw) - x * Mth.sin(yaw);
        float yr = y * Mth.cos(treePitch) - zr * Mth.sin(treePitch);
        float zz = zr * Mth.cos(treePitch) + y * Mth.sin(treePitch);
        float f = EYE / Math.max(160.0F, EYE - zz); // (+z comes toward the eye)
        return new float[]{this.rootX + xr * f * this.zoom, this.rootY + yr * f * this.zoom, f};
    }

    private float[] project(Spell spell) {
        return this.project(spell.treeX * STEP, spell.treeY * STEP, treeZ(spell));
    }

    /** The spells shown, the furthest first. */
    private List<Spell> byDepth() {
        List<Spell> out = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (!spell.merged()) {
                out.add(spell); // (the merged ones are modes of Building now)
            }
        }
        out.sort((p, q) -> Float.compare(this.project(p)[2], this.project(q)[2]));
        return out;
    }

    private boolean inTree(double mouseX, double mouseY) {
        return tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SHOP && mouseX < this.treeRight && mouseY > this.treeTop;
    }

    @Nullable
    private Spell nodeAt(double mouseX, double mouseY) {
        List<Spell> spells = this.byDepth();
        for (int i = spells.size() - 1; i >= 0; i--) {
            float[] at = this.project(spells.get(i));
            float r = NODE * this.zoom * at[2] + 1.0F;
            double dx = mouseX - at[0];
            double dy = mouseY - at[1];
            if (dx * dx + dy * dy <= r * r) {
                return spells.get(i);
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
                if (mouseX >= r[0] && mouseX < r[1] && (sub[tab] != i || this.detail != null)) {
                    if (sub[tab] != i) {
                        this.switchDir = i > sub[tab] ? 1 : -1;
                        this.switchedAt = Util.getMillis();
                    }
                    sub[tab] = i;
                    this.scroll = 0;
                    this.detail = null;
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
        if (tab == TAB_BESTIARY && this.detail != null && button == 0) {
            if (inside(this.backHit, mouseX, mouseY)) {
                this.closeDetail();
                return true;
            }
            if (inside(this.formHit, mouseX, mouseY)) {
                this.chooseForm(this.detail);
                return true;
            }
        } else if (tab == TAB_BESTIARY && mouseY > this.contentTop() && (button == 0 || button == 1)) {
            for (BeastCard card : this.beastCards) {
                if (mouseX >= card.x() && mouseX < card.x() + card.w() && mouseY >= card.y() && mouseY < card.y() + card.h()) {
                    boolean known = card.item() ? Bestiary.clientItems.contains(card.id()) : Bestiary.client.containsKey(card.id());
                    if (button == 1 && !card.item() && knowsMorph() && Bestiary.client.getOrDefault(card.id(), 0) > 0) {
                        // right-click: the Shapeshift form at once
                        this.chooseForm(card.id());
                        return true;
                    }
                    if (button == 0 && known) {
                        this.openDetail(card.id(), card.item());
                        return true;
                    }
                    if (button == 0) {
                        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F));
                        return true;
                    }
                }
            }
        }
        if (button == 0 && tab == TAB_COMBAT && mouseY > this.contentTop() && com.marco.otherside.client.combat.CombatPage.click(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && tab == TAB_SOUL && mouseY > this.contentTop() && com.marco.otherside.client.reincarnation.ReincarnationPage.click(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && tab == TAB_RACE && mouseY > this.contentTop() && com.marco.otherside.client.race.RacePage.click(mouseX, mouseY)) {
            return true;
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
        if (button == 1 && this.inTree(mouseX, mouseY)) {
            this.dragging = true; // (the right button moves the tree)
            return true;
        }
        if (button == 0 && this.inTree(mouseX, mouseY)) {
            Spell hit = this.nodeAt(mouseX, mouseY);
            if (hit != null) {
                this.shown = hit;
                this.updateButtons();
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                return true;
            }
            this.turning = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.turning) {
            treeYaw = Mth.clamp(treeYaw + (float) dragX * 0.012F, -1.35F, 1.35F);
            treePitch = Mth.clamp(treePitch - (float) dragY * 0.009F, -0.9F, 0.9F);
            return true;
        }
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
        this.turning = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        boolean cards = tab == TAB_BESTIARY || tab == TAB_COMBAT || tab == TAB_RACE || tab == TAB_SOUL || tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SPELLS;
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

    private static boolean inside(@Nullable int[] r, double mouseX, double mouseY) {
        return r != null && mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3];
    }

    /** Opens the bestiary's page on a creature or an item: it turns in like a page. */
    private void openDetail(ResourceLocation id, boolean item) {
        this.detail = id;
        this.detailItem = item;
        this.detailAt = Util.getMillis();
        this.platesScroll = this.scroll;
        this.scroll = 0;
        this.reveal();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1F));
    }

    private void closeDetail() {
        this.detail = null;
        this.scroll = this.platesScroll;
        this.reveal();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9F));
    }

    /** Shapeshift into {@code id} (or back to none if it already is the form). */
    private void chooseForm(ResourceLocation id) {
        boolean same = id.equals(com.marco.otherside.magic.Morph.clientChosen);
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.magic.Morph.Choose(same ? "" : id.toString()));
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, same ? 0.8F : 1.3F));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && this.detail != null && tab == TAB_BESTIARY) {
            this.closeDetail();
            return true;
        }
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

    // ---------------------------------------------------------------------
    // Things that pop in
    // ---------------------------------------------------------------------

    /**
     * How far the {@code n}-th thing of the page has appeared, from 0 (not yet) to 1, overshooting a little on the way:
     * one after another, each in 280 ms.
     */
    private float appear(int n) {
        float t = Mth.clamp((Util.getMillis() - this.shownAt - 30.0F - n * 38.0F) / 280.0F, 0.0F, 1.0F);
        float u = t - 1.0F;
        return 1.0F + 2.6F * u * u * u + 1.6F * u * u;
    }

    /** Starts drawing a thing popping in about ({@code cx}, {@code cy}) at {@code k}: growing and rising into place. Pop the pose after. */
    private static void popIn(GuiGraphics g, float k, float cx, float cy) {
        g.pose().pushPose();
        g.pose().translate(cx, cy + (1.0F - Math.min(1.0F, k)) * 8.0F, 0.0F);
        float s = 0.6F + 0.4F * k;
        g.pose().scale(s, s, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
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
            case TAB_COMBAT -> com.marco.otherside.client.combat.CombatPage.background(g, this.width, this.height, STRIP, this.header, SUB, MARGIN);
            case TAB_RACE -> com.marco.otherside.client.race.RacePage.background(g, this.width, this.height, STRIP, this.header, MARGIN);
            case TAB_SOUL -> com.marco.otherside.client.reincarnation.ReincarnationPage.background(g, this.width, this.height, STRIP, this.header, MARGIN);
            default -> this.magicBackground(g);
        }
    }

    /** The magic tab: near-black violet, a very faint grid under the tree that moves with it, a thin cyan rule. */
    private void magicBackground(GuiGraphics g) {
        g.fillGradient(0, 0, this.width, this.height, 0xFA0D0B13, 0xFA08070C);
        g.fill(0, STRIP, this.width, this.header, MAGIC_BAND);
        g.fill(0, this.header, this.width, this.header + SUB, 0xFA0F0C16);
        g.fill(MARGIN, this.header + SUB, this.width - MARGIN, this.header + SUB + 1, 0x403FD8FF);
        if (sub[TAB_MAGIC] != SUB_SHOP || !MagicClient.unlocked()) {
            return;
        }
        float grid = 16.0F * this.zoom;
        if (grid >= 6.0F) {
            g.enableScissor(0, this.treeTop, this.treeRight, this.height);
            for (float x = this.rootX % grid - grid; x < this.treeRight; x += grid) {
                g.fill(Math.round(x), this.treeTop, Math.round(x) + 1, this.height, 0x09FFFFFF);
            }
            for (float y = (this.rootY - this.treeTop) % grid + this.treeTop - grid; y < this.height; y += grid) {
                g.fill(0, Math.round(y), this.treeRight, Math.round(y) + 1, 0x09FFFFFF);
            }
            g.disableScissor();
        }
        // the spell panel
        g.fill(this.panelX, this.contentTop() + 8, this.width - MARGIN, this.height - MARGIN, 0xC00B0912);
        g.renderOutline(this.panelX, this.contentTop() + 8, this.panelW, this.height - MARGIN - this.contentTop() - 8, 0x283FD8FF);
    }

    /** The bestiary: a dark book, its band with a single thin gilt rule, then a near-black warm page. */
    private void bookBackground(GuiGraphics g) {
        g.fill(0, 0, this.width, this.height, PAGE_DARK);
        g.fill(0, STRIP, this.width, this.header, BOOK_BAND);
        g.fill(0, this.header - 1, this.width, this.header, 0x50D9B566);
        g.fillGradient(0, this.header, this.width, this.height, PAGE, PAGE_DARK);
        g.fill(MARGIN, this.header + SUB - 1, this.width - MARGIN, this.header + SUB, 0x20E2D5BC);
    }

    /** The missions: a near-black sea-green chart with a few faint lines of latitude and longitude. */
    private void mapBackground(GuiGraphics g) {
        g.fillGradient(0, 0, this.width, this.height, MAP_SEA, 0xFF060A0B);
        g.fill(0, STRIP, this.width, this.header, MAP_BAND);
        g.fill(0, this.header - 1, this.width, this.header, 0x50D8B055);
        for (int x = 24; x < this.width; x += 48) {
            g.fill(x, this.header, x + 1, this.height, 0x0A3FD8C8);
        }
        for (int y = this.header + 24; y < this.height; y += 48) {
            g.fill(0, y, this.width, y + 1, 0x0A3FD8C8);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        long now = Util.getMillis();
        float open = Mth.clamp((now - this.openedAt) / OPEN_MS, 0.0F, 1.0F);
        boolean opening = open < 1.0F;
        if (opening) {
            // growing in from the middle (overshooting a little), rising into place, fading in over the world
            float u = open - 1.0F;
            float grow = 1.0F + 2.2F * u * u * u + 1.2F * u * u;
            float cx = this.width / 2.0F;
            float cy = this.height / 2.0F;
            float scale = 0.9F + 0.1F * grow;
            g.flush();
            g.pose().pushPose();
            g.pose().translate(cx, cy + (1.0F - grow) * 18.0F, 0.0F);
            g.pose().scale(scale, scale, 1.0F);
            g.pose().translate(-cx, -cy, 0.0F);
            float fade = Mth.clamp(open * 1.7F, 0.0F, 1.0F);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, fade * fade * (3.0F - 2.0F * fade));
        }
        super.render(g, mouseX, mouseY, partialTick);
        // the tabs drop into place one after another as the screen opens
        float tabsIn = Mth.clamp((now - this.openedAt - 60.0F) / 320.0F, 0.0F, 1.0F);
        if (tabsIn < 1.0F) {
            g.pose().pushPose();
            g.pose().translate(0.0F, -(1.0F - tabsIn) * (1.0F - tabsIn) * STRIP, 0.0F);
        }
        this.renderTabs(g, mouseX, mouseY);
        if (tabsIn < 1.0F) {
            g.pose().popPose();
        }
        this.subHits.clear();
        this.pops = 0;
        // a new tab's page slides in from its side
        float slide = Mth.clamp((now - this.switchedAt) / SWITCH_MS, 0.0F, 1.0F);
        boolean sliding = slide < 1.0F && this.switchDir != 0;
        if (sliding) {
            g.pose().pushPose();
            g.pose().translate((1.0F - slide) * (1.0F - slide) * 26.0F * this.switchDir, 0.0F, 0.0F);
        }
        this.renderPage(g, mouseX, mouseY, partialTick);
        if (sliding) {
            g.pose().popPose();
        }
        if (opening) {
            g.flush();
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.pose().popPose();
        }
        // a glint crossing the tab strip and the toolbar just after it opened
        float glint = (now - this.openedAt - 250.0F) / 650.0F;
        if (glint > 0.0F && glint < 1.0F) {
            int gx = Math.round(-60.0F + glint * (this.width + 120.0F));
            for (int i = 0; i < 40; i++) {
                int a = (int) ((1.0F - Math.abs(i - 20) / 20.0F) * 46.0F * Mth.sin(glint * Mth.PI));
                int x = gx + i;
                g.fill(x, 0, x + 1, this.header, a << 24 | 0xFFFFFF);
            }
        }
    }

    private void renderPage(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        switch (tab) {
            case TAB_BESTIARY -> {
                this.bookHeader(g);
                this.renderSubTabs(g, mouseX, mouseY);
                if (this.detail != null) {
                    this.renderDetail(g, mouseX, mouseY);
                } else if (sub[TAB_BESTIARY] == SUB_ITEMS) {
                    this.renderItems(g, mouseX, mouseY);
                } else {
                    this.renderBestiary(g, mouseX, mouseY, sub[TAB_BESTIARY] == SUB_DEFEATED);
                }
            }
            case TAB_MISSIONS -> this.renderMissions(g, mouseX, mouseY, partialTick);
            case TAB_COMBAT -> {
                com.marco.otherside.client.combat.CombatPage.header(g, this.font, this.width, STRIP, this.toolbar, MARGIN);
                this.renderSubTabs(g, mouseX, mouseY);
                this.contentHeight = com.marco.otherside.client.combat.CombatPage.render(g, this.font, sub[TAB_COMBAT], this.width, this.height,
                        this.contentTop(), this.scroll, MARGIN, mouseX, mouseY, Util.getMillis() - this.shownAt);
            }
            case TAB_RACE -> {
                com.marco.otherside.client.race.RacePage.header(g, this.font, this.width, STRIP, this.toolbar, MARGIN);
                this.contentHeight = com.marco.otherside.client.race.RacePage.render(g, this.font, this.width, this.height,
                        this.contentTop(), this.scroll, MARGIN, mouseX, mouseY, Util.getMillis() - this.shownAt);
            }
            case TAB_SOUL -> {
                com.marco.otherside.client.reincarnation.ReincarnationPage.header(g, this.font, this.width, STRIP, this.toolbar, MARGIN);
                this.contentHeight = com.marco.otherside.client.reincarnation.ReincarnationPage.render(g, this.font, this.width, this.height,
                        this.contentTop(), this.scroll, MARGIN, mouseX, mouseY, Util.getMillis() - this.shownAt);
            }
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
        this.small(g, Component.translatable("screen.otherside.magic.hint3d").getString(), 6, this.height - 10, this.treeRight - 12, 0xFF6A5A88);
        this.renderPanel(g, state);
        if (this.inTree(mouseX, mouseY) && !this.dragging && !this.turning) {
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
        return which == TAB_BESTIARY ? BOOK_BAND : which == TAB_MISSIONS ? MAP_BAND : which == TAB_COMBAT ? com.marco.otherside.client.combat.CombatPage.BAND
                : which == TAB_RACE ? com.marco.otherside.client.race.RacePage.BAND
                : which == TAB_SOUL ? com.marco.otherside.client.reincarnation.ReincarnationPage.BAND : MAGIC_BAND;
    }

    /** Each tab's icon (the race's is the Vampire Blood). */
    private static Item tabIcon(int which) {
        return switch (which) {
            case TAB_MAGIC -> Items.AMETHYST_SHARD;
            case TAB_BESTIARY -> Items.BOOK;
            case TAB_MISSIONS -> Items.FILLED_MAP;
            case TAB_COMBAT -> Items.IRON_SWORD;
            case TAB_SOUL -> com.marco.otherside.OtherSide.SOUL.get();
            default -> com.marco.otherside.OtherSide.VAMPIRE_BLOOD.get();
        };
    }

    /** The tab strip: browser tabs (rounded tops; the open one joins the toolbar), the window buttons on the right. */
    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(0, 0, this.width, STRIP, 0xFF08070B);
        int hover = mouseY < STRIP ? this.tabAt(mouseX) : -1;
        for (int i = 0; i < TABS; i++) {
            if (i != tab) {
                this.renderTab(g, i, i == hover ? 0xFF1A1822 : 0xFF111016, false);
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
            g.fill(x + w - 1, top + 5, x + w, STRIP - 4, 0xFF24222C); // the separator
        }
        boolean locked = i == TAB_MAGIC && !MagicClient.unlocked();
        g.pose().pushPose();
        g.pose().translate(x + 8, top + 3, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.renderItem(new ItemStack(tabIcon(i)), 0, 0);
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

    /** The row of sub-tabs: plain words, the open one bright with a thin underline that slides to it. Remembers where each is for clicks. */
    private void renderSubTabs(GuiGraphics g, int mouseX, int mouseY) {
        String[] keys = SUB_KEYS[tab];
        int x = MARGIN;
        int y = this.header;
        int accent = tab == TAB_BESTIARY ? INK_GOLD : tab == TAB_COMBAT ? com.marco.otherside.client.combat.CombatPage.ACCENT : 0xFF3FD8FF;
        for (int i = 0; i < keys.length; i++) {
            String label = Component.translatable("screen.otherside.magic.sub." + keys[i]).getString();
            int w = this.font.width(label) + 16;
            boolean on = sub[tab] == i;
            boolean over = mouseY >= y && mouseY < y + SUB && mouseX >= x && mouseX < x + w;
            if (over && !on) {
                g.fill(x, y + 2, x + w, y + SUB - 2, 0x10FFFFFF);
            }
            if (on) {
                // the underline eases toward the open sub-tab
                if (this.underX0 < 0.0F) {
                    this.underX0 = x + w / 2.0F;
                    this.underX1 = this.underX0;
                }
                this.underX0 += (x + 4 - this.underX0) * 0.25F;
                this.underX1 += (x + w - 4 - this.underX1) * 0.25F;
                g.fill(Math.round(this.underX0), y + SUB - 3, Math.round(this.underX1), y + SUB - 2, accent);
            }
            g.drawString(this.font, label, x + 8, y + 5, on ? 0xFFF2ECE0 : over ? 0xFFC8C0B4 : 0xFF7E786E, false);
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
        g.fill(x, y, x + w, y + 14, 0xFF15121F);
        g.renderOutline(x, y, w, 14, 0xFF2C2640);
        g.fill(x + 5, y + 4, x + 9, y + 10, 0xFF6AE0A0); // the padlock
        g.fill(x + 6, y + 2, x + 8, y + 4, 0xFF6AE0A0);
        String url = "grimorio://" + Component.translatable("screen.otherside.magic.url." + SUB_KEYS[TAB_MAGIC][sub[TAB_MAGIC]]).getString();
        g.drawString(this.font, this.font.plainSubstrByWidth(url, w - 18), x + 13, y + 3, 0xFFE8E0FF, false);
        return x + w;
    }

    // ---------------------------------------------------------------------
    // Magic: Spells Bought
    // ---------------------------------------------------------------------

    /** Space between the cards, and under each (for its "in use" tag). */
    private static final int CARD_GAP = 12;
    private static final int CARD_FOOT = 12;

    private List<Spell> learned(MagicPayloads.Sync state) {
        List<Spell> known = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (state.levels()[spell.ordinal()] > 0) {
                known.add(spell);
            }
        }
        return known;
    }

    /** Pixels a card unit in the spells tab: two rows of cards fill the page's height (within limits). */
    private float cardScale() {
        float room = this.height - this.contentTop() - 22 - 2 * (CARD_GAP + CARD_FOOT);
        return Mth.clamp(room / (2.0F * SpellCard.H), 1.5F, 2.6F);
    }

    private int cardW() {
        return Math.round(SpellCard.W * this.cardScale());
    }

    private int cardH() {
        return Math.round(SpellCard.H * this.cardScale());
    }

    private int cardColumns() {
        return Math.max(1, (this.width - 2 * MARGIN + CARD_GAP) / (this.cardW() + CARD_GAP));
    }

    /** Where the {@code i}-th card of {@code count} is: x, y (the grid centred on the page). */
    private int[] cardPos(int i, int count) {
        int cols = this.cardColumns();
        int inRow = Math.min(cols, count);
        int rowW = inRow * this.cardW() + (inRow - 1) * CARD_GAP;
        int x0 = (this.width - rowW) / 2;
        int x = x0 + (i % cols) * (this.cardW() + CARD_GAP);
        int y = this.contentTop() + 26 + (i / cols) * (this.cardH() + CARD_GAP + CARD_FOOT) - this.scroll;
        return new int[]{x, y};
    }

    @Nullable
    private Spell cardAt(double mouseX, double mouseY) {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null || mouseY < this.contentTop() + 22) {
            return null;
        }
        List<Spell> known = this.learned(state);
        for (int i = 0; i < known.size(); i++) {
            int[] at = this.cardPos(i, known.size());
            if (mouseX >= at[0] && mouseX < at[0] + this.cardW() && mouseY >= at[1] && mouseY < at[1] + this.cardH()) {
                return known.get(i);
            }
        }
        return null;
    }

    /** What {@code spell}'s card shows to us. */
    private SpellCard.Face face(MagicPayloads.Sync state, Spell spell, boolean lit, boolean detailed, float time) {
        int level = state.levels()[spell.ordinal()];
        int cooldown = MagicClient.cooldownOf(spell);
        int left = MagicClient.cooldownLeft(spell);
        boolean usable = level > 0 ? this.minecraft == null || MagicClient.castable(this.minecraft, spell) : open(state, spell);
        return new SpellCard.Face(spell, level, state.selected() == spell.ordinal(), lit, usable,
                left > 0 ? left / (float) Math.max(1, cooldown) : 0.0F, cooldown, spell.power(Math.max(1, level)) * this.boost(spell), detailed, time);
    }

    /** What a grimoire multiplies {@code spell}'s number by (1: no grimoire, or a spell it does not strengthen). */
    private float boost(Spell spell) {
        return spell.boosted() ? this.grimoire() : 1.0F;
    }

    /**
     * Draws a card whose resting place is {@code w} by {@code h} at ({@code x}, {@code y}), moving: it bobs and sways a
     * little on its own; {@code lit}, it rises, grows a little and leans toward the mouse; {@code k} is how far it has
     * been dealt in (from below, turning).
     */
    private void drawCard(GuiGraphics g, SpellCard.Face face, float x, float y, float w, float h, float k, int seed, int mouseX, int mouseY) {
        float scale = w / SpellCard.W;
        float time = face.time();
        float cx = x + w / 2.0F;
        float cy = y + h / 2.0F;
        float bob = Mth.sin(time * 1.4F + seed * 1.1F) * 1.5F;
        float roll = Mth.sin(time * 0.9F + seed * 1.7F) * 1.2F;
        float tiltY = Mth.sin(time * 0.7F + seed * 0.8F) * 6.0F;
        float tiltX = 0.0F;
        float grow = 1.0F;
        // lifted well off the page: a card leaning in 3D reaches behind it, and the page (drawn first) would cut that part off
        float z = 120.0F;
        if (face.lit()) {
            bob = -5.0F;
            roll *= 0.3F;
            tiltY = Mth.clamp((mouseX - cx) / (w / 2.0F), -1.0F, 1.0F) * 16.0F;
            tiltX = -Mth.clamp((mouseY - cy) / (h / 2.0F), -1.0F, 1.0F) * 12.0F;
            grow = 1.06F;
            z = 300.0F;
        }
        // dealt in from below, turning
        float ease = Mth.clamp(k, 0.0F, 1.2F);
        bob += (1.0F - Math.min(1.0F, ease)) * 40.0F;
        roll += (1.0F - Math.min(1.0F, ease)) * (seed % 2 == 0 ? -25.0F : 25.0F);
        grow *= 0.6F + 0.4F * ease;
        g.pose().pushPose();
        g.pose().translate(cx, cy + bob, z);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));
        g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(tiltY));
        g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(tiltX));
        g.pose().scale(scale * grow, scale * grow, 1.0F);
        g.pose().translate(-SpellCard.W / 2.0F, -SpellCard.H / 2.0F, 0.0F);
        SpellCard.draw(new SpellCard.Gui(g), face);
        g.pose().popPose();
    }

    /** A card for each spell learned, dealt in one after another; the one cast marked; the one under the mouse lifted. */
    private void renderSpells(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        List<Spell> known = this.learned(state);
        int top = this.contentTop();
        this.text(g, Component.translatable("screen.otherside.magic.my_spells", known.size()), MARGIN, top + 8, 0xFFA8F4FF, false);
        this.small(g, Component.translatable("screen.otherside.magic.my_spells_hint").getString(), MARGIN + 150, top + 9, this.width - MARGIN - 162, 0xFF8A7AA8);
        float time = (Util.getMillis() % 1_000_000L) / 1000.0F;
        g.enableScissor(0, top + 20, this.width, this.height);
        Spell hovered = this.cardAt(mouseX, mouseY);
        int w = this.cardW();
        int h = this.cardH();
        int hoveredAt = -1;
        for (int i = 0; i < known.size(); i++) {
            Spell spell = known.get(i);
            float k = this.appear(i);
            if (k <= 0.0F) {
                continue;
            }
            int[] at = this.cardPos(i, known.size());
            if (spell == hovered) {
                hoveredAt = i; // drawn last, over its neighbours
                continue;
            }
            this.drawCard(g, this.face(state, spell, false, true, time), at[0], at[1], w, h, k, i, mouseX, mouseY);
            this.cardTag(g, state, spell, at[0], at[1] + h + 3, w);
        }
        if (hoveredAt >= 0) {
            int[] at = this.cardPos(hoveredAt, known.size());
            this.cardTag(g, state, hovered, at[0], at[1] + h + 3, w);
            this.drawCard(g, this.face(state, hovered, true, true, time), at[0], at[1], w, h, this.appear(hoveredAt), hoveredAt, mouseX, mouseY);
        }
        g.disableScissor();
        int cols = this.cardColumns();
        this.contentHeight = ((known.size() + cols - 1) / cols) * (h + CARD_GAP + CARD_FOOT) + 26;
        if (hovered != null) {
            this.setTooltipForNextRenderPass(this.cardTooltip(state, hovered), net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE,
                    true);
        }
    }

    /** Under a card: "in use" for the one cast, "needs a grimoire" for the grimoire's without one. */
    private void cardTag(GuiGraphics g, MagicPayloads.Sync state, Spell spell, int x, int y, int w) {
        Component tag = null;
        int color = 0;
        if (state.selected() == spell.ordinal()) {
            tag = Component.translatable("screen.otherside.magic.in_use");
            color = 0xFF000000 | spell.color;
        } else if (spell.grimoire && !this.knowsGrimoireSpells()) {
            tag = Component.translatable("screen.otherside.magic.needs_grimoire");
            color = 0xFFFF7070;
        }
        if (tag != null) {
            String text = this.font.plainSubstrByWidth(tag.getString(), (int) (w / 0.75F));
            int tw = Math.round(this.font.width(text) * 0.75F);
            this.small(g, text, x + (w - tw) / 2, y, w, color);
        }
    }

    /** The card's tooltip: its name, group, full description and what it does now. */
    private List<FormattedCharSequence> cardTooltip(MagicPayloads.Sync state, Spell spell) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        int level = state.levels()[spell.ordinal()];
        lines.add(Component.translatable(spell.nameKey()).withColor(spell.color).getVisualOrderText());
        lines.add(Component.translatable(spell.group.nameKey()).withColor(spell.group.frame & 0xFFFFFF).getVisualOrderText());
        lines.addAll(this.font.split(Component.translatable(spell.descKey()).withStyle(ChatFormatting.GRAY), 220));
        lines.add(Component.translatable("screen.otherside.magic.now").append(Component.translatable(spell.effectKey(),
                number(spell.power(Math.max(1, level)) * this.boost(spell)))).withStyle(ChatFormatting.WHITE).getVisualOrderText());
        lines.add(Component.translatable("screen.otherside.magic.cost", spell.manaCost, seconds(MagicClient.cooldownOf(spell)))
                .withStyle(ChatFormatting.AQUA).getVisualOrderText());
        return lines;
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
    /** The bestiary's cards as last drawn (for clicks): where, and the creature or item. */
    private record BeastCard(int x, int y, int w, int h, ResourceLocation id, boolean item) {
    }
    private final List<BeastCard> beastCards = new ArrayList<>();
    /** The things popped in so far this frame (each next one a little later). */
    private int pops;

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
        this.text(g, title.getString(), MARGIN + 4, y, 0xFFE8D4A8, false, big ? 2.0F : 1.5F);
        var met = Bestiary.client;
        long defeated = met.values().stream().filter(n -> n > 0).count();
        long items = modItems().stream().filter(item -> Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))).count();
        String line = Component.translatable("screen.otherside.magic.bestiary_count", met.size(), defeated, items, modItems().size()).getString();
        this.text(g, line, MARGIN + 4, y + (big ? 22 : 16), 0xFF8A7E6C, false, 1.0F);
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
            this.text(g, Component.translatable("screen.otherside.magic.defeated_title", beaten.size(), total), MARGIN, y, INK_GOLD, false);
            y += 14;
            if (beaten.isEmpty()) {
                this.small(g, Component.translatable("screen.otherside.magic.defeated_none").getString(), MARGIN, y, this.width - 2 * MARGIN, INK_FADED);
                y += 12;
            }
            y = this.beastGrid(g, beaten, met, cols, y, top, mouseX, mouseY, false);
        } else {
            long bossesMet = Bestiary.BOSSES.stream().filter(met::containsKey).count();
            this.text(g, Component.translatable("screen.otherside.magic.bosses", bossesMet, Bestiary.BOSSES.size()), MARGIN, y, INK_GOLD, false);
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
            this.text(g, Component.translatable("screen.otherside.magic.creatures", creatures.size()), MARGIN, y, INK_GOLD, false);
            y += 14;
            this.small(g, Component.translatable(knowsMorph() ? "screen.otherside.magic.form_hint" : "screen.otherside.magic.open_hint").getString(),
                    MARGIN, y, this.width - 2 * MARGIN, knowsMorph() ? 0xFF7FC08A : INK_FADED);
            y += 12;
            if (creatures.isEmpty()) {
                this.small(g, Component.translatable("screen.otherside.magic.creatures_none").getString(), MARGIN, y, this.width - 2 * MARGIN, INK_FADED);
                y += 12;
            }
            y = this.beastGrid(g, creatures, met, cols, y, top, mouseX, mouseY, false);
        }
        g.disableScissor();
        this.contentHeight = y + this.scroll - top;
    }

    /** A plate of the book: a thin frame (gilt for the bosses), the creature turning, its name, kills and update. Pops in; lifts under the mouse. */
    private int beastGrid(GuiGraphics g, List<ResourceLocation> ids, Map<ResourceLocation, Integer> met,
                          int cols, int y, int top, int mouseX, int mouseY, boolean bosses) {
        for (int i = 0; i < ids.size(); i++) {
            var id = ids.get(i);
            int x = MARGIN + (i % cols) * (BEAST_W + 6);
            int cy = y + (i / cols) * (BEAST_H + 6);
            if (cy > this.height || cy + BEAST_H < top) {
                continue;
            }
            this.beastCards.add(new BeastCard(x, cy, BEAST_W, BEAST_H, id, false));
            float k = this.appear(this.pops++);
            if (k <= 0.0F) {
                continue;
            }
            boolean known = met.containsKey(id);
            boolean over = known && mouseY >= top && mouseX >= x && mouseX < x + BEAST_W && mouseY >= cy && mouseY < cy + BEAST_H;
            popIn(g, k, x + BEAST_W / 2.0F, cy + BEAST_H / 2.0F);
            if (over) {
                g.pose().translate(0.0F, -2.0F, 0.0F);
            }
            int edge = bosses ? 0x90D9B566 : 0x40E2D5BC;
            g.fill(x, cy, x + BEAST_W, cy + BEAST_H, known ? (over ? 0x1CFFF0DC : 0x10FFF0DC) : 0x06FFFFFF);
            g.renderOutline(x, cy, BEAST_W, BEAST_H, known ? (over ? 0xC0E2D5BC : edge) : 0x18FFFFFF);
            var model = known ? this.model(id) : null;
            if (model != null) {
                int scale = (int) Math.max(4, Math.min(26, 40.0F / Math.max(model.getBbHeight(), model.getBbWidth())));
                int y1 = Math.max(cy + 2, top);
                if (y1 < cy + 50) {
                    net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 2, y1, x + BEAST_W - 2, cy + 50,
                            scale, 0.0625F, mouseX, mouseY, model);
                }
            } else {
                g.pose().pushPose();
                g.pose().translate(x + BEAST_W / 2.0F - this.font.width("???"), cy + 20, 0.0F);
                g.pose().scale(2.0F, 2.0F, 1.0F);
                g.drawString(this.font, "???", 0, 0, 0xFF4A443C, false);
                g.pose().popPose();
            }
            g.fill(x + 6, cy + 50, x + BEAST_W - 6, cy + 51, known ? 0x18E2D5BC : 0x0CFFFFFF);
            String label = known ? name(id) : "???";
            this.small(g, label, x + 4, cy + 54, BEAST_W - 8, known ? (bosses ? INK_GOLD : INK) : INK_FADED);
            int kills = met.getOrDefault(id, 0);
            String line = !known ? Component.translatable("screen.otherside.magic.unknown").getString()
                    : kills > 0 ? Component.translatable("screen.otherside.magic.defeated", kills).getString()
                    : Component.translatable("screen.otherside.magic.seen").getString();
            this.small(g, line, x + 4, cy + 64, BEAST_W - 8, kills > 0 ? 0xFF7FC08A : INK_FADED);
            String version = known ? Additions.creature(id) : null;
            if (version != null) {
                this.small(g, Component.translatable(version.equals("Minecraft") ? "screen.otherside.magic.vanilla" : "screen.otherside.magic.added_in", version).getString(),
                        x + 4, cy + 74, BEAST_W - 8, INK_BLUE);
            }
            if (id.equals(com.marco.otherside.magic.Morph.clientChosen)) {
                // the Shapeshift form
                g.renderOutline(x - 1, cy - 1, BEAST_W + 2, BEAST_H + 2, 0xFF3FB86A);
                String form = Component.translatable("screen.otherside.magic.form").getString();
                g.fill(x + 2, cy + 2, x + 6 + this.font.width(form), cy + 12, 0xE0103A1C);
                g.drawString(this.font, form, x + 4, cy + 3, 0xFF8AFFA8, false);
            }
            g.pose().popPose();
        }
        return y + ((ids.size() + cols - 1) / cols) * (BEAST_H + 6);
    }

    @Nullable
    private static List<Item> modItems;

    /** The mod's items that can be had in survival, in the order they were registered ({@link Bestiary#survivalItem}). */
    private static List<Item> modItems() {
        if (modItems == null) {
            List<Item> items = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (Bestiary.survivalItem(item)) {
                    items.add(item);
                }
            }
            modItems = items;
        }
        return modItems;
    }

    private static final int ITEM_W = 120;
    private static final int ITEM_H = 44;

    /** The mod's items: first the ones found, with their whole name (on two lines if needed) and update, then the others as "???". */
    private void renderItems(GuiGraphics g, int mouseX, int mouseY) {
        List<Item> items = new ArrayList<>(modItems());
        items.sort(java.util.Comparator.comparing(item -> !Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))));
        this.beastCards.clear();
        int cols = Math.max(1, (this.width - 2 * MARGIN + 6) / (ITEM_W + 6));
        int top = this.contentTop() + 2;
        int y = top + 6 - this.scroll;
        g.enableScissor(0, top, this.width, this.height);
        long found = items.stream().filter(item -> Bestiary.clientItems.contains(BuiltInRegistries.ITEM.getKey(item))).count();
        this.text(g, Component.translatable("screen.otherside.magic.items_title", found, items.size()), MARGIN, y, INK_GOLD, false);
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
            this.beastCards.add(new BeastCard(x, cy, ITEM_W, ITEM_H, id, true));
            float k = this.appear(this.pops++);
            if (k <= 0.0F) {
                continue;
            }
            boolean known = Bestiary.clientItems.contains(id);
            boolean over = known && mouseY >= top && mouseX >= x && mouseX < x + ITEM_W && mouseY >= cy && mouseY < cy + ITEM_H;
            popIn(g, k, x + ITEM_W / 2.0F, cy + ITEM_H / 2.0F);
            if (over) {
                g.pose().translate(0.0F, -2.0F, 0.0F);
            }
            g.fill(x, cy, x + ITEM_W, cy + ITEM_H, known ? (over ? 0x1CFFF0DC : 0x10FFF0DC) : 0x06FFFFFF);
            g.renderOutline(x, cy, ITEM_W, ITEM_H, known ? (over ? 0xC0E2D5BC : 0x40E2D5BC) : 0x18FFFFFF);
            g.fill(x + 4, cy + 6, x + 36, cy + 38, known ? 0x10FFFFFF : 0x08FFFFFF);
            if (known) {
                g.pose().pushPose();
                g.pose().translate(x + 4, cy + 6, 0.0F);
                g.pose().scale(2.0F, 2.0F, 1.0F);
                g.renderItem(new ItemStack(item), 0, 0);
                g.pose().popPose();
            } else {
                g.drawString(this.font, "?", x + 18, cy + 18, 0xFF4A443C, false);
            }
            int ty = cy + 6;
            if (known) {
                // the whole name, on a second line if it does not fit
                List<FormattedCharSequence> lines = this.font.split(new ItemStack(item).getHoverName(), (int) ((ITEM_W - 44) / 0.75F));
                for (int l = 0; l < Math.min(2, lines.size()); l++) {
                    StringBuilder plain = new StringBuilder();
                    lines.get(l).accept((index, style, cp) -> {
                        plain.appendCodePoint(cp);
                        return true;
                    });
                    this.text(g, plain.toString(), x + 40, ty, INK, false, 0.75F);
                    ty += 8;
                }
            } else {
                this.small(g, "???", x + 40, ty, ITEM_W - 44, INK_FADED);
                ty += 8;
            }
            String version = Additions.item(id);
            if (known && version != null) {
                this.small(g, Component.translatable("screen.otherside.magic.added_in", version).getString(), x + 40, ty + 3, ITEM_W - 44, INK_BLUE);
            }
            g.pose().popPose();
        }
        g.disableScissor();
        this.contentHeight = y + this.scroll - top + ((items.size() + cols - 1) / cols) * (ITEM_H + 6);
    }

    // ---------------------------------------------------------------------
    // A bestiary page: a creature or an item, at length
    // ---------------------------------------------------------------------

    /**
     * The page of {@link #detail}: on the left the creature turning (or the item floating), its name, what it is, its
     * numbers and the update it came in; on the right what it is about and every update that changed it, as a timeline.
     * It turns in like a page, and its parts pop in one after another.
     */
    private void renderDetail(GuiGraphics g, int mouseX, int mouseY) {
        ResourceLocation id = this.detail;
        boolean item = this.detailItem;
        String kind = item ? Additions.ITEM : Additions.CREATURE;
        int top = this.contentTop() + 2;
        float turn = Mth.clamp((Util.getMillis() - this.detailAt) / 260.0F, 0.0F, 1.0F);
        turn = 1.0F - (1.0F - turn) * (1.0F - turn) * (1.0F - turn);
        g.pose().pushPose();
        // the page turns in about the book's spine on the left
        g.pose().translate(MARGIN, 0.0F, 0.0F);
        g.pose().scale(Math.max(0.02F, turn), 1.0F, 1.0F);
        g.pose().translate(-MARGIN, 0.0F, 0.0F);
        g.enableScissor(0, top, this.width, this.height);
        int y0 = top + 6 - this.scroll;
        // back
        String back = "‹ " + Component.translatable("screen.otherside.magic.back").getString();
        boolean overBack = inside(this.backHit, mouseX, mouseY);
        int bw = this.text(g, back, MARGIN, y0, overBack ? 0xFFF2ECE0 : INK_FADED, false, 1.0F);
        this.backHit = new int[]{MARGIN - 2, y0 - 2, MARGIN + bw + 2, y0 + 10};
        int y = y0 + 16;
        int leftW = Mth.clamp((int) (this.width * 0.34F), 140, 230);
        int rightX = MARGIN + leftW + 16;
        int rightW = this.width - MARGIN - rightX;
        boolean stacked = rightW < 150;
        if (stacked) {
            leftW = this.width - 2 * MARGIN;
            rightX = MARGIN;
            rightW = leftW;
        }
        int n = 0;

        // the picture
        // small enough that the name and the numbers show under it without scrolling
        int box = Mth.clamp((int) Math.min(leftW * 0.6F, (this.height - y) * 0.45F), 56, 130);
        float k = this.appear(n++);
        popIn(g, k, MARGIN + leftW / 2.0F, y + box / 2.0F);
        g.fill(MARGIN, y, MARGIN + leftW, y + box, 0x0CFFF0DC);
        g.renderOutline(MARGIN, y, leftW, box, 0x30E2D5BC);
        Item theItem = item ? BuiltInRegistries.ITEM.get(id) : null;
        LivingEntity model = item ? null : this.model(id);
        if (model != null) {
            int scale = (int) Math.max(6, Math.min(60, (box - 16) / Math.max(model.getBbHeight(), model.getBbWidth())));
            int yTop = Math.max(y + 2, top);
            if (yTop < y + box - 2) {
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, MARGIN + 2, yTop, MARGIN + leftW - 2, y + box - 2,
                        scale, 0.0625F, mouseX, mouseY, model);
            }
        } else if (theItem != null) {
            float time = (Util.getMillis() % 3_600_000L) / 1000.0F;
            float size = Math.min(box - 24, 64);
            g.pose().pushPose();
            g.pose().translate(MARGIN + leftW / 2.0F, y + box / 2.0F + Mth.sin(time * 2.0F) * 3.0F, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(time * 1.3F) * 6.0F));
            g.pose().scale(size / 16.0F, size / 16.0F, 1.0F);
            g.renderItem(new ItemStack(theItem), -8, -8);
            g.pose().popPose();
        }
        g.pose().popPose();
        int ly = y + box + 8;

        // the name, what it is, its numbers
        String name = item ? new ItemStack(theItem).getHoverName().getString() : name(id);
        boolean boss = !item && Bestiary.isBoss(id);
        k = this.appear(n++);
        popIn(g, k, MARGIN, ly);
        // (a long name is drawn smaller rather than cut)
        float titleScale = Mth.clamp(leftW / (float) Math.max(1, this.font.width(name)), 1.0F, 1.5F);
        this.text(g, this.font.plainSubstrByWidth(name, (int) (leftW / titleScale)), MARGIN, ly, boss ? INK_GOLD : 0xFFF2ECE0, false, titleScale);
        g.pose().popPose();
        ly += 16;
        List<String> facts = new ArrayList<>();
        facts.add(this.kindLine(id, item, theItem, model));
        // a creature is only known in full once one has been defeated
        boolean locked = !item && !Bestiary.detailed(Bestiary.client, id);
        if (model != null && locked) {
            facts.add(Component.translatable("screen.otherside.magic.seen").getString());
        } else if (model != null && Bestiary.unbeatable(id)) {
            facts.add(Component.translatable("screen.otherside.magic.unbeatable").getString());
            facts.add(Component.translatable("screen.otherside.magic.size." + id.getPath()).getString());
        } else if (model != null) {
            facts.add(Component.translatable("screen.otherside.magic.stat_health", number(model.getMaxHealth())).getString());
            var attack = model.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            if (attack != null && attack.getValue() > 0.0D) {
                facts.add(Component.translatable("screen.otherside.magic.stat_attack", number((float) attack.getValue())).getString());
            }
            facts.add(Component.translatable("screen.otherside.magic.stat_size", number(model.getBbWidth()), number(model.getBbHeight())).getString());
            int practice = com.marco.otherside.magic.MagicPower.practice(id);
            if (practice > 0) {
                // how much of the player's magic it shrugs off
                MagicPayloads.Sync state = MagicClient.state();
                int own = state == null ? 0 : practiceLevel(state);
                float resisted = boss ? com.marco.otherside.magic.MagicPower.bossResistance(own, practice)
                        : com.marco.otherside.magic.MagicPower.resistance(practice);
                facts.add(Component.translatable("screen.otherside.magic.stat_practice", practice, Math.round(resisted * 100.0F)).getString());
            }
            int kills = Bestiary.client.getOrDefault(id, 0);
            facts.add(kills > 0 ? Component.translatable("screen.otherside.magic.defeated", kills).getString()
                    : Component.translatable("screen.otherside.magic.seen").getString());
        } else if (theItem != null) {
            ItemStack stack = new ItemStack(theItem);
            facts.add(stack.getMaxDamage() > 0 ? Component.translatable("screen.otherside.magic.stat_durability", stack.getMaxDamage()).getString()
                    : Component.translatable("screen.otherside.magic.stat_stack", stack.getMaxStackSize()).getString());
            facts.add(Component.translatable("screen.otherside.magic.stat_rarity",
                    Component.translatable("screen.otherside.magic.rarity." + stack.getRarity().name().toLowerCase(java.util.Locale.ROOT))).getString());
        }
        for (String fact : facts) {
            k = this.appear(n++);
            popIn(g, k, MARGIN, ly);
            this.small(g, fact, MARGIN, ly, leftW, INK);
            g.pose().popPose();
            ly += 10;
        }
        List<String> history = Additions.history(kind, id);
        String first = history.isEmpty() ? null : history.get(0);
        k = this.appear(n++);
        popIn(g, k, MARGIN, ly);
        if (first != null) {
            String date = Additions.date(first);
            this.small(g, date == null ? Component.translatable("screen.otherside.magic.added_in", first).getString()
                    : Component.translatable("screen.otherside.magic.added_on", first, dateText(date)).getString(), MARGIN, ly + 2, leftW, INK_BLUE);
        } else if (!item) {
            this.small(g, Component.translatable("screen.otherside.magic.vanilla").getString(), MARGIN, ly + 2, leftW, INK_BLUE);
        }
        g.pose().popPose();
        ly += 16;
        // Shapeshift into it
        this.formHit = null;
        if (!item && knowsMorph() && Bestiary.client.getOrDefault(id, 0) > 0 && !boss) {
            boolean chosen = id.equals(com.marco.otherside.magic.Morph.clientChosen);
            Component label = Component.translatable(chosen ? "screen.otherside.magic.form_current" : "screen.otherside.magic.form_use");
            int fw = Math.min(leftW, this.font.width(label) + 12);
            boolean over = mouseX >= MARGIN && mouseX < MARGIN + fw && mouseY >= ly && mouseY < ly + 14;
            g.fill(MARGIN, ly, MARGIN + fw, ly + 14, chosen ? 0xFF1E4A2C : over ? 0xFF2A2620 : 0xFF1E1B17);
            g.renderOutline(MARGIN, ly, fw, 14, chosen ? 0xFF3FB86A : 0x40E2D5BC);
            g.drawString(this.font, this.font.plainSubstrByWidth(label.getString(), fw - 12), MARGIN + 6, ly + 3, chosen ? 0xFF8AFFA8 : INK, false);
            this.formHit = new int[]{MARGIN, ly, MARGIN + fw, ly + 14};
            ly += 20;
        }
        // its recipe
        if (theItem != null) {
            ly = this.recipe(g, theItem, MARGIN, ly, leftW, n++);
        }

        // the right side: about it, then its updates
        int ry = stacked ? ly + 6 : y;
        k = this.appear(n++);
        popIn(g, k, rightX, ry);
        this.text(g, Component.translatable("screen.otherside.magic.about").getString(), rightX, ry, INK_GOLD, false, 1.0F);
        g.pose().popPose();
        ry += 13;
        if (locked) {
            ry = this.para(g, Component.translatable("screen.otherside.magic.locked", name), rightX, ry, rightW, INK_FADED, Integer.MAX_VALUE);
            g.disableScissor();
            g.pose().popPose();
            this.contentHeight = Math.max(ly, ry) + this.scroll - top + 10;
            return;
        }
        Component about = Additions.described(kind, id) ? Component.translatable("about.otherside." + kind + "." + id.getPath())
                : item ? Component.translatable("screen.otherside.magic.about_egg", name)
                : Component.translatable("screen.otherside.magic.about_vanilla", this.category(model));
        ry = this.para(g, about, rightX, ry, rightW, INK, Integer.MAX_VALUE) + 8;
        k = this.appear(n++);
        popIn(g, k, rightX, ry);
        this.text(g, Component.translatable("screen.otherside.magic.history").getString(), rightX, ry, INK_GOLD, false, 1.0F);
        g.pose().popPose();
        ry += 14;
        if (history.isEmpty()) {
            ry = this.para(g, Component.translatable("screen.otherside.magic.history_vanilla"), rightX, ry, rightW, INK_FADED, Integer.MAX_VALUE);
        }
        // the timeline: a thin line down the left, a dot per update, the newest last
        for (int h = 0; h < history.size(); h++) {
            String version = history.get(h);
            k = this.appear(n++);
            if (k <= 0.0F) {
                ry += 22;
                continue;
            }
            popIn(g, k, rightX, ry);
            boolean newest = h == history.size() - 1;
            disc(g, rightX + 3, ry + 4, 3, newest ? INK_GOLD : 0xFF6A6052);
            int vw = this.text(g, version, rightX + 12, ry, newest ? INK_GOLD : 0xFFF2ECE0, false, 1.0F);
            String date = Additions.date(version);
            if (date != null) {
                this.small(g, dateText(date), rightX + 18 + vw, ry + 1, rightW - vw - 20, INK_FADED);
            }
            g.pose().popPose();
            String key = "history.otherside." + kind + "." + id.getPath() + "." + version;
            Component change = Additions.described(kind, id) ? Component.translatable(key)
                    : Component.translatable("screen.otherside.magic.history_came");
            int end = this.smallPara(g, change, rightX + 12, ry + 11, rightW - 12, INK, Integer.MAX_VALUE);
            if (h + 1 < history.size()) {
                g.fill(rightX + 3, ry + 9, rightX + 4, end + 3, 0x40E2D5BC);
            }
            ry = end + 5;
        }
        g.disableScissor();
        g.pose().popPose();
        this.contentHeight = Math.max(ly, ry) + this.scroll - top + 10;
    }

    /** What the entry is: a boss, one of the mod's creatures, a Minecraft creature (and its kind), a block, an item, a spawn egg. */
    private String kindLine(ResourceLocation id, boolean item, @Nullable Item theItem, @Nullable LivingEntity model) {
        if (item) {
            String key = theItem instanceof net.minecraft.world.item.SpawnEggItem ? "kind_egg"
                    : theItem instanceof net.minecraft.world.item.BlockItem ? "kind_block" : "kind_item";
            return Component.translatable("screen.otherside.magic." + key).getString();
        }
        if (Bestiary.isBoss(id)) {
            return Component.translatable("screen.otherside.magic.kind_boss").getString();
        }
        if (id.getNamespace().equals(OtherSide.MODID)) {
            return Component.translatable("screen.otherside.magic.kind_mod", this.category(model)).getString();
        }
        return Component.translatable("screen.otherside.magic.kind_vanilla", this.category(model)).getString();
    }

    /** "hostile creature", "animal", "water creature"... */
    private String category(@Nullable LivingEntity model) {
        String key = "misc";
        if (model != null) {
            key = switch (model.getType().getCategory()) {
                case MONSTER -> "monster";
                case CREATURE -> "creature";
                case AMBIENT -> "ambient";
                case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> "water";
                default -> "misc";
            };
        }
        return Component.translatable("screen.otherside.magic.category." + key).getString();
    }

    /** "2026-10-16" as the language writes dates. */
    private static String dateText(String date) {
        String[] p = date.split("-");
        return p.length == 3 ? Component.translatable("screen.otherside.magic.date", p[0], p[1], p[2]).getString() : date;
    }

    /**
     * The crafting recipe that makes {@code item}, as a small 3 x 3 grid with the result beside it (ingredients with
     * several choices cycle through them); returns the y below it (as given, if there is none).
     */
    private int recipe(GuiGraphics g, Item item, int x, int y, int width, int n) {
        if (this.minecraft == null || this.minecraft.getConnection() == null || this.minecraft.level == null) {
            return y;
        }
        net.minecraft.world.item.crafting.CraftingRecipe found = null;
        for (var holder : this.minecraft.getConnection().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)) {
            if (holder.value().getResultItem(this.minecraft.level.registryAccess()).is(item)) {
                found = holder.value();
                break;
            }
        }
        if (found == null) {
            return y;
        }
        float k = this.appear(n);
        popIn(g, k, x, y);
        this.text(g, Component.translatable("screen.otherside.magic.recipe").getString(), x, y, INK_GOLD, false, 1.0F);
        int gy = y + 12;
        int cols = found instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped ? shaped.getWidth() : 3;
        var ingredients = found.getIngredients();
        int cycle = (int) (Util.getMillis() / 1000L);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int cx = x + c * 18;
                int cy = gy + r * 18;
                g.fill(cx, cy, cx + 17, cy + 17, 0x14FFFFFF);
                int index = c < cols ? r * cols + c : -1;
                if (index >= 0 && index < ingredients.size()) {
                    ItemStack[] options = ingredients.get(index).getItems();
                    if (options.length > 0) {
                        g.renderItem(options[cycle % options.length], cx, cy);
                    }
                }
            }
        }
        g.drawString(this.font, "→", x + 60, gy + 23, INK_FADED, false);
        g.fill(x + 72, gy + 18, x + 89, gy + 35, 0x20FFFFFF);
        ItemStack result = found.getResultItem(this.minecraft.level.registryAccess());
        g.renderItem(result, x + 72, gy + 18);
        g.renderItemDecorations(this.font, result, x + 72, gy + 18);
        g.pose().popPose();
        return gy + 60;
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
        this.text(g, Component.translatable("screen.otherside.magic.missions_title").getString(), MARGIN + 4, ty, 0xFFE8D8B0, false, big ? 2.0F : 1.5F);
        int barX = this.width - MARGIN - 180;
        this.text(g, Component.translatable("screen.otherside.magic.missions_count", now, total), barX, ty + 2, 0xFFB8AC90, false);
        MagicClient.bar(g, barX, ty + 14, 168, now / (float) total, MAP_GOLD, 0xFFFFF0B0);

        float time = (Util.getMillis() % 3_600_000L) / 50.0F;
        // the compass rose in the corner of the chart
        this.compass(g, this.mapRight() - ROSE - 4, this.header + ROSE + 14, ROSE, time);
        // the trail: gold where walked, dashed ahead; it draws itself from medal to medal as the page opens
        for (int i = 0; i + 1 < total; i++) {
            float reach = Mth.clamp(this.appear(2 * i + 1), 0.0F, 1.0F);
            this.trail(g, this.medalX(i), this.medalY(i), this.medalX(i + 1), this.medalY(i + 1), i < now, time, reach);
        }
        int hover = this.medalAt(mouseX, mouseY);
        for (int i = 0; i < total; i++) {
            float k = this.appear(2 * i);
            if (k <= 0.0F) {
                continue;
            }
            popIn(g, k, this.medalX(i), this.medalY(i));
            this.medal(g, i, now, i == this.picked(), i == hover, time);
            g.pose().popPose();
        }
        // the details slide in from the right
        float slide = Mth.clamp(this.appear(3), 0.0F, 1.0F);
        g.pose().pushPose();
        g.pose().translate((1.0F - slide) * 40.0F, 0.0F, 0.0F);
        this.missionPanel(g, this.picked(), now, mouseX, mouseY);
        g.pose().popPose();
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
    private void trail(GuiGraphics g, float x0, float y0, float x1, float y1, boolean walked, float time, float reach) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        for (int i = 0; i <= (int) (length * reach); i++) {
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
        int ring = done ? MAP_GOLD : current ? mix(0xFF2A8A9A, 0xFF7FF4FF, 0.5F + 0.5F * Mth.sin(time * 0.2F)) : 0xFF2A3434;
        if (current) {
            disc(g, cx, cy, r + 3 + Math.round(2.0F * (0.5F + 0.5F * Mth.sin(time * 0.2F))), 0x403FD8E8);
        }
        disc(g, cx, cy, r, ring);
        disc(g, cx, cy, r - 3, done ? 0xFF2A2210 : current ? 0xFF0C2A2E : 0xFF0E1414);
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
        this.text(g, label, cx - lw * 0.375F, cy + r + 4, i > now ? 0xFF4A5656 : 0xFFE8D8B0, false, 0.75F);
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

    /** The details of mission {@code i}: a dark card with the boss, where it lives and where its structure is. */
    private void missionPanel(GuiGraphics g, int i, int now, int mouseX, int mouseY) {
        int x0 = this.mapRight() + 10;
        int x1 = this.width - MARGIN;
        int y0 = this.header + 10;
        int y1 = this.height - MARGIN;
        int w = x1 - x0;
        g.fill(x0, y0, x1, y1, PANEL);
        g.renderOutline(x0, y0, w, y1 - y0, 0x40D8B055);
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
        g.fill(x1 - 8 - sw, y - 1, x1 - 8, y + 9, done ? 0xFF1E5A2C : 0xFF16505A);
        g.drawString(this.font, status, x1 - 5 - sw, y, 0xFFFFFFFF, false);
        y += 12;
        this.small(g, Component.translatable("screen.otherside.magic.mission_goal", name(mission.boss())).getString(), x, y, tw, INK_RED);
        y += 10;
        // from the bottom up: the search button, then where the structure is (it comes first), then the rest above
        Component again = Component.translatable("screen.otherside.magic.mission_search");
        int bw = this.font.width(again) + 10;
        int by = y1 - 20;
        boolean over = mouseX >= x && mouseX < x + bw && mouseY >= by && mouseY < by + 13;
        g.fill(x, by, x + bw, by + 13, over ? 0xFF26383A : 0xFF1A2628);
        g.renderOutline(x, by, bw, 13, 0x30D8B055);
        g.drawString(this.font, again, x + 5, by + 3, 0xFFE8D8B0, false);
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
            g.fill(x, y, x1 - 8, y + box, 0x0CFFFFFF);
            g.renderOutline(x, y, tw, box, 0x20E2D5BC);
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
        disc(g, cx, cy, 8, 0x18FFFFFF);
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
        // 1.83.0: the Bytecoins, under the title
        Component coins = Component.translatable("screen.otherside.bytecoins", com.marco.otherside.city.Bytecoins.clientBalance);
        g.drawString(this.font, coins, MARGIN, big ? 41 : 36, 0xFF40E8FF, true);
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
        // the Magic Practice refills the mana faster
        float boost = MagicData.regenBoost(practiceLevel(state));
        if (boost >= 1.01F) {
            this.small(g, Component.translatable("screen.otherside.magic.regen", String.format(java.util.Locale.ROOT, "%.1f", boost)).getString(),
                    x, top + (state.maxMana() < MagicData.MAX_MAX_MANA ? 30 : 22), barW, 0xFF7FB8E8);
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
        if (this.mouseX >= px && this.mouseX < this.buyX - 2 && this.mouseY >= top - 2 && this.mouseY < top + 18) {
            // what the practice does to magic damage
            this.setTooltipForNextRenderPass(Component.translatable("screen.otherside.magic.practice_power",
                    Math.round((com.marco.otherside.magic.MagicPower.damageFactor(level) - 1.0F) * 100.0F),
                    Math.round(com.marco.otherside.magic.MagicPower.resistance(level) * 100.0F),
                    Math.round((1.0F - 1.0F / Spell.cooldownDivisor(level)) * 100.0F)));
        }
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
            if (spell.merged()) {
                continue; // (a mode of Building now)
            }
            if (spell.practice > level && (best == null || spell.practice < best.practice)) {
                best = spell;
            }
        }
        return best;
    }

    private void renderTree(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        float time = (Util.getMillis() % 3_600_000L) / 50.0F;
        this.renderOrbits(g, time);
        List<Spell> spells = this.byDepth();
        // the links first, under the nodes: lit links carry a light running out from the book
        for (Spell spell : spells) {
            Spell parent = spell.parent();
            float[] from = parent == null ? this.project(0, 0, 0) : this.project(parent);
            float[] to = this.project(spell);
            boolean known = state.levels()[spell.ordinal()] > 0;
            int color = known ? 0xFF000000 | spell.color : open(state, spell) ? 0xFF8A7AB8 : 0xFF3A3050;
            this.link(g, from[0], from[1], to[0], to[1], color, known, time);
        }
        // the nodes and the book from the furthest to the nearest, each wholly over what is behind it
        boolean rootDrawn = false;
        for (int i = 0; i <= spells.size(); i++) {
            Spell spell = i < spells.size() ? spells.get(i) : null;
            if (!rootDrawn && (spell == null || this.project(spell)[2] >= 1.0F)) {
                this.layer(g);
                this.renderRoot(g, time);
                rootDrawn = true;
            }
            if (spell == null) {
                break;
            }
            // they pop in one after another, out from the book
            float k = this.appear(spell.ordinal() + 1);
            if (k <= 0.0F) {
                continue;
            }
            float[] at = this.project(spell);
            this.layer(g);
            popIn(g, k, at[0], at[1]);
            this.renderNode(g, state, spell, mouseX, mouseY, time);
            g.pose().popPose();
        }
        this.layer(g);
    }

    /** What is drawn from now on covers what was drawn before (the icons and their texts have depth of their own). */
    private void layer(GuiGraphics g) {
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(256, net.minecraft.client.Minecraft.ON_OSX);
    }

    /** Rings of faint motes round the book, lying flat: they show the tree's depth as it turns. */
    private void renderOrbits(GuiGraphics g, float time) {
        for (int ring = 1; ring <= 4; ring++) {
            float radius = ring * 1.7F * STEP;
            int motes = 40 + ring * 20;
            for (int i = 0; i < motes; i++) {
                float a = i * Mth.TWO_PI / motes + time * 0.002F * (ring % 2 == 0 ? 1 : -1);
                float[] p = this.project(Mth.cos(a) * radius, 1.2F * STEP, Mth.sin(a) * radius);
                int alpha = (int) Mth.clamp(70.0F * p[2] * p[2], 20.0F, 150.0F);
                int x = Math.round(p[0]);
                int y = Math.round(p[1]);
                g.fill(x, y, x + (p[2] > 1.1F ? 2 : 1), y + 1, alpha << 24 | 0x7FA8FF);
            }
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
        float[] spot = this.project(spell);
        int cx = Math.round(spot[0]);
        int cy = Math.round(spot[1]);
        float zoom = this.zoom * spot[2]; // (near ones larger)
        int r = Math.round(NODE * zoom);
        int level = state.levels()[spell.ordinal()];
        boolean known = level > 0;
        boolean open = open(state, spell);
        boolean hover = this.inTree(mouseX, mouseY) && this.nodeAt(mouseX, mouseY) == spell;
        int edge = Math.max(2, Math.round(2.0F * zoom));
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
        float scale = Math.max(0.75F, zoom);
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
            int pw = Math.max(4, Math.round(5 * zoom));
            int ph = Math.max(2, Math.round(3 * zoom));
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
            float s = 0.55F * Math.max(0.75F, zoom);
            g.pose().pushPose();
            g.pose().translate(cx - r - 3.0F, cy - r - 3.0F, 300.0F);
            g.pose().scale(s, s, 1.0F);
            g.renderItem(new ItemStack(OtherSide.GRIMOIRE.get()), 0, 0);
            g.pose().popPose();
        }
        if (spot[2] < 0.97F && spell != this.shown) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 350.0F);
            disc(g, cx, cy, r + 1, (int) Mth.clamp((0.97F - spot[2]) * 420.0F, 0.0F, 130.0F) << 24 | 0x08070C);
            g.pose().popPose();
        }
    }

    private void renderNodeTooltip(GuiGraphics g, MagicPayloads.Sync state, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        Spell spell = this.nodeAt(mouseX, mouseY);
        if (spell != null) {
            int level = state.levels()[spell.ordinal()];
            lines.add(Component.translatable(spell.nameKey()).withColor(spell.color));
            lines.add(Component.translatable(spell.group.nameKey()).withColor(spell.group.frame & 0xFFFFFF));
            if (spell.grimoire) {
                lines.add(Component.translatable("screen.otherside.magic.needs_grimoire")
                        .withStyle(this.knowsGrimoireSpells() ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE));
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

    /** The panel's card as last drawn: x, y, width, height. */
    private final int[] panelCard = new int[4];

    /** The spell picked, in the panel on the right: its card, what it does now and next, what learning it needs. */
    private void renderPanel(GuiGraphics g, MagicPayloads.Sync state) {
        Spell spell = this.shown;
        int level = state.levels()[spell.ordinal()];
        int practice = practiceLevel(state);
        int x = this.panelX + 8;
        int width = this.panelW - 16;
        int y = this.contentTop() + 10;
        int bottom = this.height - MARGIN - 52; // the buttons below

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
        float boost = this.boost(spell);
        int below = 32 + (spell.grimoire || boost > 1.0F ? 10 : 0);

        // the card, as big as fits
        float scale = Mth.clamp(Math.min(width / SpellCard.W, (textBottom - y - below) / SpellCard.H), 0.5F, 3.2F);
        int cw = Math.round(SpellCard.W * scale);
        int ch = Math.round(SpellCard.H * scale);
        int cx = x + (width - cw) / 2;
        boolean over = this.mouseX >= cx && this.mouseX < cx + cw && this.mouseY >= y && this.mouseY < y + ch;
        this.panelCard[0] = cx;
        this.panelCard[1] = y;
        this.panelCard[2] = cw;
        this.panelCard[3] = ch;
        float time = (Util.getMillis() % 1_000_000L) / 1000.0F;
        this.drawCard(g, this.face(state, spell, over, true, time), cx, y, cw, ch, this.appear(0), spell.ordinal(), this.mouseX, this.mouseY);
        if (over) {
            this.setTooltipForNextRenderPass(this.cardTooltip(state, spell), net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE,
                    true);
        }
        y += ch + 6;

        if (spell.grimoire && y + 10 <= textBottom) {
            this.small(g, Component.translatable("screen.otherside.magic.needs_grimoire").getString(), x, y + 1, width,
                    this.knowsGrimoireSpells() ? 0xFF55FF55 : 0xFFD080FF);
            y += 10;
        } else if (boost > 1.0F && y + 10 <= textBottom) {
            this.small(g, Component.translatable("screen.otherside.magic.grimoire_bonus", Math.round((boost - 1.0F) * 100.0F),
                    com.marco.otherside.magic.Magic.GRIMOIRE_TRAINING).getString(), x, y + 1, width, 0xFFFFD86A);
            y += 10;
        }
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

    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    private static String seconds(int ticks) {
        return number(ticks / 20.0F);
    }
}
