package com.marco.otherside.client.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.client.gui.MotionButton;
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
 * <p>1.97.0: everything in it moves ({@link Motion}): each tab has a living sky behind it that leans with the mouse, the new
 * page wipes over the old one from the tab clicked, the scrolling glides, cards tilt, shine and turn over, the tree swings and
 * coasts, numbers count and bars fill, and what is learned throws sparks.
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

    /** Where the page is drawn scrolled to, gliding after {@link #scroll}. */
    private int view;
    private boolean grabbing;
    /** The tab left (its background stays under the new one while that wipes over it). */
    private int lastTab = -1;
    /** The tabs as drawn: left ends and widths. */
    private final float[] tabLeft = new float[TABS];
    private final float[] tabWide = new float[TABS];
    /** When each spell's card last began to turn over, and what was known the last frame (to see what is new). */
    private final long[] flipAt = new long[Spell.values().length];
    @Nullable
    private int[] levelsSeen;
    private int selectedSeen = -1;
    /** When the panel on the right last changed what it tells of. */
    private long panelAt;
    /** The card the bestiary's page opens out of. */
    @Nullable
    private int[] detailFrom;
    /** The tree's zoom on its way to {@link #zoomTo} about a point, how it swings on after a drag, and how it opens. */
    private float zoomTo = 1.0F;
    private float zoomX;
    private float zoomY;
    private float yawPush;
    private float pitchPush;
    private float yawSpeed;
    private float pitchSpeed;
    private float intro = 1.0F;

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
        this.trainButton = this.addRenderableWidget(MotionButton.builder(Component.empty(), b -> MagicClient.send(MagicPayloads.Action.TRAIN, this.shown))
                .bounds(bx, this.height - MARGIN - 48, bw, 20).build());
        this.selectButton = this.addRenderableWidget(MotionButton.builder(Component.empty(), b -> MagicClient.send(MagicPayloads.Action.SELECT, this.shown))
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
        this.zoomTo = this.zoom;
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

    /** The page begins again at {@code to}, not gliding there. */
    private void jump(int to) {
        this.scroll = to;
        this.view = to;
        Motion.set("f6.scroll", to);
    }

    /** How far the page can be scrolled. */
    private int scrollRoom() {
        return Math.max(0, this.contentHeight - (this.height - this.contentTop() - 20));
    }

    private boolean scrolls() {
        return tab == TAB_BESTIARY || tab == TAB_COMBAT || tab == TAB_RACE || tab == TAB_SOUL || tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SPELLS;
    }

    private void open(int which) {
        if (which != tab) {
            this.switchDir = which > tab ? 1 : -1;
            this.switchedAt = Util.getMillis();
            this.lastTab = tab;
            Motion.kick("tab.pop." + which, 7.0F);
        }
        tab = which;
        this.jump(0);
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
        return treeYaw + (this.turning ? 0.0F : Mth.sin((Util.getMillis() % 62_832L) / 2000.0F) * 0.07F) - (1.0F - this.intro) * 1.5F;
    }

    /** A point of the tree on the screen: x, y and how large things there look (1: at the book's depth). */
    private float[] project(float x, float y, float z) {
        float yaw = this.yawNow();
        float xr = x * Mth.cos(yaw) + z * Mth.sin(yaw);
        float zr = z * Mth.cos(yaw) - x * Mth.sin(yaw);
        float yr = y * Mth.cos(treePitch) - zr * Mth.sin(treePitch);
        float zz = zr * Mth.cos(treePitch) + y * Mth.sin(treePitch);
        float f = EYE / Math.max(160.0F, EYE - zz); // (+z comes toward the eye)
        float reach = this.zoom * (0.45F + 0.55F * this.intro);
        return new float[]{this.rootX + xr * f * reach, this.rootY + yr * f * reach, f};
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
            Motion.kick("buy", 22.0F);
            Motion.burst((float) mouseX, (float) mouseY, PRACTICE_COLOR & 0xFFFFFF, 10, 80.0F);
            return true;
        }
        if (button == 0 && this.scrolls() && mouseX >= this.width - 8 && mouseY > this.contentTop() && this.scrollRoom() > 0) {
            this.grabbing = true; // the scroll bar
            this.scroll = this.barTo(mouseY);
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
                Motion.kick("shake." + hit, 60.0F);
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
                    this.jump(0);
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
                        this.detailFrom = new int[]{card.x(), card.y(), card.w(), card.h()};
                        this.openDetail(card.id(), card.item());
                        return true;
                    }
                    if (button == 0) {
                        Motion.kick("shake." + card.id(), 60.0F); // unknown: it only shakes its head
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
                    Motion.kick("shake.medal." + hit, 60.0F);
                } else {
                    this.mission = hit;
                    this.askWhere();
                    this.panelAt = Util.getMillis();
                    Motion.kick("medal." + hit, 6.0F);
                    Motion.burst(this.medalX(hit), this.medalY(hit), MAP_GOLD & 0xFFFFFF, 14, 90.0F);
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
                if (this.shown != hit) {
                    this.panelAt = Util.getMillis();
                    this.flipAt[hit.ordinal()] = this.panelAt;
                }
                this.shown = hit;
                Motion.kick("pop." + hit, 5.0F);
                Motion.burst((float) mouseX, (float) mouseY, hit.color, 10, 80.0F);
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
        if (this.grabbing) {
            this.scroll = this.barTo(mouseY);
            return true;
        }
        if (this.turning) {
            treeYaw = Mth.clamp(treeYaw + (float) dragX * 0.012F, -1.35F, 1.35F);
            treePitch = Mth.clamp(treePitch - (float) dragY * 0.009F, -0.9F, 0.9F);
            this.yawPush += (float) dragX * 0.012F;
            this.pitchPush -= (float) dragY * 0.009F;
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
        this.grabbing = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D && this.scrolls() && mouseY > this.contentTop()) {
            int to = this.scroll - (int) Math.signum(scrollY) * 42;
            int room = this.scrollRoom();
            if (to < 0 && this.scroll == 0 || to > room && this.scroll == room) {
                Motion.kick("f6.scroll", (float) -Math.signum(scrollY) * 150.0F); // the end: it gives a little and springs back
            }
            this.scroll = Mth.clamp(to, 0, room);
            return true;
        }
        if (scrollY != 0.0D && this.inTree(mouseX, mouseY)) {
            // it glides there about the cursor (renderTree)
            this.zoomTo = Mth.clamp(this.zoomTo * (scrollY > 0.0D ? 1.18F : 1.0F / 1.18F), MIN_ZOOM, MAX_ZOOM);
            this.zoomX = (float) mouseX;
            this.zoomY = (float) mouseY;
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
        this.jump(0);
        this.reveal();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1F));
    }

    private void closeDetail() {
        Motion.kick("beast." + this.detail, 9.0F); // the plate it came out of answers
        this.detail = null;
        this.jump(this.platesScroll);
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

    /** Text at three-quarter size, within {@code width}. */
    private void small(GuiGraphics g, String text, int x, int y, int width, int color) {
        // (a line a little too long is written smaller; one longer still slides to its end and back)
        float scale = Mth.clamp(width / (float) Math.max(1, this.font.width(text)), 0.62F, 0.75F);
        float over = this.font.width(text) * scale - width;
        if (over > 0.5F) {
            Motion.clip(g, x, y - 1, x + width, y + 9);
            this.text(g, text, x - Motion.slide(over), y + (0.75F - scale) * 4.0F, color, false, scale);
            g.disableScissor();
        } else {
            this.text(g, text, x, y + (0.75F - scale) * 4.0F, color, false, scale);
        }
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
        float wipe = (Util.getMillis() - this.switchedAt) / 360.0F;
        if (wipe >= 1.0F || this.lastTab < 0 || this.lastTab == tab) {
            this.sky(g, tab);
            return;
        }
        // the new page spreads over the old one from its tab, a line of its light at each edge
        this.sky(g, this.lastTab);
        float k = Motion.out(wipe);
        float from = this.tabLeft[tab] + this.tabWide[tab] / 2.0F;
        float x0 = from * (1.0F - k);
        float x1 = from + (this.width - from) * k;
        g.flush();
        g.enableScissor(Math.round(x0), 0, Math.round(x1), this.height);
        this.sky(g, tab);
        g.flush();
        g.disableScissor();
        int light = Motion.alpha(0.7F * (1.0F - wipe), accent(tab));
        int none = accent(tab);
        Motion.across(g, x0, 0, x0 + 26.0F, this.height, light, none);
        Motion.across(g, x1 - 26.0F, 0, x1, this.height, none, light);
    }

    private void sky(GuiGraphics g, int which) {
        switch (which) {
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
        // northern lights wandering behind it all, and motes of magic rising
        Motion.aurora(g, 0, this.header, this.width, this.height, this.mouseX, this.mouseY, 0.17F, 0x5A2AC8, 0x1A6AA8, 0x8A2A9A, 0x1E8A9A);
        Motion.motes(g, 0, this.header + SUB, this.width, this.height, 54, 9.0F, this.mouseX, this.mouseY, 0.5F, 0x7FE8FF, 0xB99CFF, 0xFFFFFF);
        g.fill(0, STRIP, this.width, this.header, MAGIC_BAND);
        g.fill(0, this.header, this.width, this.header + SUB, 0xFA0F0C16);
        this.rule(g, this.header + SUB, 0x3FD8FF, 0.25F);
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
        int py = this.contentTop() + 8;
        int ph = this.height - MARGIN - py;
        g.fill(this.panelX, py, this.width - MARGIN, this.height - MARGIN, 0xC00B0912);
        Motion.glow(g, this.panelX + this.panelW / 2.0F, py + ph * 0.32F, this.panelW * 0.7F, ph * 0.5F, Motion.alpha(0.16F, this.shown.color));
        g.renderOutline(this.panelX, py, this.panelW, ph, 0x283FD8FF);
        Motion.runner(g, this.panelX, py, this.panelW, ph, Motion.time() * 0.07F, 70.0F, this.shown.color, 0.9F);
    }

    /** A thin rule across the page, a light running along it now and then. */
    private void rule(GuiGraphics g, int y, int rgb, float strength) {
        g.fill(MARGIN, y, this.width - MARGIN, y + 1, Motion.alpha(strength, rgb));
        float w = this.width - 2.0F * MARGIN;
        float at = Mth.frac(Motion.time() * 0.14F) * 1.5F - 0.25F;
        float x = MARGIN + w * at;
        float x0 = Math.max(MARGIN, x - 70.0F);
        float x1 = Math.min(MARGIN + w, x);
        if (x1 > x0) {
            Motion.across(g, x0, y, x1, y + 1, rgb, Motion.alpha(0.9F, Motion.mix(0xFF000000 | rgb, 0xFFFFFFFF, 0.5F)));
        }
    }

    /** The bestiary: a dark book, its band with a single thin gilt rule, then a near-black warm page. */
    private void bookBackground(GuiGraphics g) {
        g.fill(0, 0, this.width, this.height, PAGE_DARK);
        g.fill(0, STRIP, this.width, this.header, BOOK_BAND);
        g.fill(0, this.header - 1, this.width, this.header, 0x50D9B566);
        g.fillGradient(0, this.header, this.width, this.height, PAGE, PAGE_DARK);
        // candlelight from above, flickering, and gold dust hanging in it
        float time = Motion.time();
        float flicker = 0.85F + 0.09F * Mth.sin(time * 7.3F) * Mth.sin(time * 3.1F) + 0.06F * Mth.sin(time * 11.7F);
        Motion.glow(g, this.width * 0.16F - (this.mouseX - this.width / 2.0F) * 0.02F, this.header + 6, this.width * 0.42F, this.height * 0.75F, Motion.alpha(0.17F * flicker, 0xE09A3C));
        Motion.glow(g, this.width * 0.88F - (this.mouseX - this.width / 2.0F) * 0.02F, this.height * 0.95F, this.width * 0.36F, this.height * 0.5F, Motion.alpha(0.10F * flicker, 0xC06A2A));
        Motion.motes(g, 0, this.header, this.width, this.height, 48, 5.0F, this.mouseX, this.mouseY, 0.42F, 0xFFE0A0, 0xD9B566, 0xFFF4D8);
        this.rule(g, this.header + SUB - 1, 0xD9B566, 0.16F);
    }

    /** The missions: a near-black sea-green chart with a few faint lines of latitude and longitude. */
    private void mapBackground(GuiGraphics g) {
        g.fillGradient(0, 0, this.width, this.height, MAP_SEA, 0xFF060A0B);
        g.fill(0, STRIP, this.width, this.header, MAP_BAND);
        g.fill(0, this.header - 1, this.width, this.header, 0x50D8B055);
        // the sea's light, its swell going by, the shadows of clouds crossing the chart
        float time = Motion.time();
        Motion.aurora(g, 0, this.header, this.width, this.height, this.mouseX, this.mouseY, 0.13F, 0x12605E, 0x1A4A6A, 0x0E7A6A);
        for (int row = 0; row < 7; row++) {
            float y = this.header + (this.height - this.header) * (row + Mth.frac(time * 0.03F)) / 7.0F;
            float drift = time * (6.0F + row % 3 * 3.0F) * (row % 2 == 0 ? 1.0F : -1.0F);
            float px = 0.0F;
            float py = y + Mth.sin(drift * 0.05F) * 3.0F;
            for (float x = 14.0F; x <= this.width + 14.0F; x += 14.0F) {
                float ny = y + Mth.sin((x + drift) * 0.05F) * 3.0F + Mth.sin((x - drift) * 0.021F + row) * 2.0F;
                float crest = 0.5F + 0.5F * Mth.sin((x + drift * 1.6F) * 0.018F + row * 2.0F);
                Motion.line(g, px, py, x, ny, 1.0F, Motion.alpha(0.13F * crest, 0x7FF4E8), Motion.alpha(0.13F * crest, 0x7FF4E8));
                px = x;
                py = ny;
            }
        }
        for (int i = 0; i < 3; i++) {
            float cx = Mth.frac(time * 0.012F + i * 0.37F) * (this.width + 260.0F) - 130.0F;
            Motion.glow(g, cx, this.header + (this.height - this.header) * (0.25F + i * 0.27F), 120.0F, 46.0F, 0x50000000);
        }
        Motion.motes(g, 0, this.header, this.width, this.height, 30, 6.0F, this.mouseX, this.mouseY, 0.35F, 0x7FF4E8, 0xE8D8A8);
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
        this.view = Math.round(Motion.spring("f6.scroll", this.scroll, this.scroll, 210.0F, 26.0F));
        this.layoutTabs();
        this.watch();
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
            g.pose().translate(0.0F, -(1.0F - Motion.back(tabsIn)) * STRIP, 0.0F);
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
        float[] tint = com.mojang.blaze3d.systems.RenderSystem.getShaderColor().clone();
        if (sliding) {
            g.flush();
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(tint[0], tint[1], tint[2], tint[3] * Motion.smooth(slide * 1.3F));
            g.pose().pushPose();
            g.pose().translate((1.0F - Motion.back(slide)) * 44.0F * this.switchDir, 0.0F, 0.0F);
        }
        this.renderPage(g, mouseX, mouseY, partialTick);
        if (sliding) {
            g.flush();
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(tint[0], tint[1], tint[2], tint[3]);
            g.pose().popPose();
        }
        this.renderBar(g, mouseX, mouseY);
        if (opening) {
            g.flush();
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.pose().popPose();
        }
        // a glint crossing the tab strip and the toolbar just after it opened
        Motion.sheen(g, 0, 0, this.width, this.header, (now - this.openedAt - 220.0F) / 750.0F, 0.22F, 0xFFFFFF);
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
                        this.contentTop(), this.view, MARGIN, mouseX, mouseY, Util.getMillis() - this.shownAt);
            }
            case TAB_RACE -> {
                com.marco.otherside.client.race.RacePage.header(g, this.font, this.width, STRIP, this.toolbar, MARGIN);
                this.contentHeight = com.marco.otherside.client.race.RacePage.render(g, this.font, this.width, this.height,
                        this.contentTop(), this.view, MARGIN, mouseX, mouseY, Util.getMillis() - this.shownAt);
            }
            case TAB_SOUL -> {
                com.marco.otherside.client.reincarnation.ReincarnationPage.header(g, this.font, this.width, STRIP, this.toolbar, MARGIN);
                this.contentHeight = com.marco.otherside.client.reincarnation.ReincarnationPage.render(g, this.font, this.width, this.height,
                        this.contentTop(), this.view, MARGIN, mouseX, mouseY, Util.getMillis() - this.shownAt);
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

    /** Where the tabs are this frame: as wide as their names if they all fit; else the open one is, and the others share what is left. */
    private void layoutTabs() {
        float room = this.width - 10 - 72;
        float[] want = new float[TABS];
        float sum = 0.0F;
        for (int i = 0; i < TABS; i++) {
            want[i] = 24 + this.font.width(Component.translatable("screen.otherside.magic.tab." + TAB_KEYS[i])) + 18;
            sum += want[i];
        }
        if (sum <= room) {
            float more = Math.min(46.0F, (room - sum) / TABS);
            for (int i = 0; i < TABS; i++) {
                want[i] += more;
            }
        } else {
            float open = Math.min(want[tab], room - (TABS - 1) * 26.0F);
            for (int i = 0; i < TABS; i++) {
                want[i] = i == tab ? open : (room - open) / (TABS - 1);
            }
        }
        float x = 10.0F;
        for (int i = 0; i < TABS; i++) {
            this.tabLeft[i] = x;
            this.tabWide[i] = Motion.ease("tab.w." + i, want[i], want[i], 15.0F);
            x += this.tabWide[i];
        }
    }

    private int tabAt(double mouseX) {
        for (int i = 0; i < TABS; i++) {
            if (mouseX >= this.tabLeft[i] && mouseX < this.tabLeft[i] + this.tabWide[i]) {
                return i;
            }
        }
        return -1;
    }

    /** The colour of the tab open now (its line, what a click leaves, its buttons). */
    public static int accent() {
        return accent(tab);
    }

    private static int accent(int which) {
        return switch (which) {
            case TAB_BESTIARY -> 0xD9B566;
            case TAB_MISSIONS -> 0x4FE0D0;
            case TAB_COMBAT -> 0xFF8A4A;
            case TAB_RACE -> 0xF0506A;
            case TAB_SOUL -> 0xB89CFF;
            default -> 0x3FD8FF;
        };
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
        int hover = mouseY >= 0 && mouseY < STRIP ? this.tabAt(mouseX) : -1;
        for (int i = 0; i < TABS; i++) {
            if (i != tab) {
                this.renderTab(g, i, i == hover, false);
            }
        }
        this.renderTab(g, tab, tab == hover, true);
        // the open tab's line runs to the next one: the edge ahead gets there first, and it takes its colour on the way
        float left = Motion.spring("tab.l", this.tabLeft[tab] + 4, this.tabLeft[tab] + 4, this.switchDir > 0 ? 150.0F : 420.0F, this.switchDir > 0 ? 22.0F : 32.0F);
        float right = Motion.spring("tab.r", this.tabLeft[tab] + this.tabWide[tab] - 4, this.tabLeft[tab] + this.tabWide[tab] - 4,
                this.switchDir > 0 ? 420.0F : 150.0F, this.switchDir > 0 ? 32.0F : 22.0F);
        this.lineColor = this.lineColor == 0 ? 0xFF000000 | accent(tab) : Motion.mix(this.lineColor, 0xFF000000 | accent(tab), 1.0F - (float) Math.exp(-12.0F * Motion.dt()));
        float middle = (left + right) / 2.0F;
        Motion.glow(g, middle, 4.0F, (right - left) * 0.6F, 12.0F, Motion.alpha(0.30F, this.lineColor));
        Motion.across(g, left, 3.0F, middle, 4.5F, this.lineColor & 0xFFFFFF, this.lineColor);
        Motion.across(g, middle, 3.0F, right, 4.5F, this.lineColor, this.lineColor & 0xFFFFFF);
        if (hover >= 0) {
            Component name = Component.translatable("screen.otherside.magic.tab." + TAB_KEYS[hover]);
            if (hover == TAB_MAGIC && !MagicClient.unlocked()) {
                this.setTooltipForNextRenderPass(Component.translatable("screen.otherside.magic.tab_locked"));
            } else if (hover != tab && this.tabWide[hover] < 30 + this.font.width(name)) {
                this.setTooltipForNextRenderPass(name); // (its name does not fit)
            }
        }
        // the window buttons: minimise, maximise (for show) and close
        int bx = this.width - 66;
        for (int k = 0; k < 2; k++) {
            float lit = Motion.hover("window." + k, mouseY >= 0 && mouseY < STRIP && mouseX >= bx + k * 22 && mouseX < bx + 22 + k * 22);
            g.fill(bx + k * 22, 0, bx + 22 + k * 22, STRIP, Motion.alpha(0.10F * lit, 0xFFFFFF));
        }
        g.drawString(this.font, "—", bx + 6, 7, 0xFF8A7AA8, false);
        g.renderOutline(bx + 27, 7, 8, 7, 0xFF8A7AA8);
        float close = Motion.hover("window.close", mouseY >= 0 && mouseY < STRIP && mouseX >= this.width - 22);
        g.fill(this.width - 22, 0, this.width, STRIP, Motion.alpha(close, 0xC42B1C));
        g.pose().pushPose();
        g.pose().translate(this.width - 11.5F, 10.5F, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90.0F * close));
        g.pose().scale(1.0F + 0.15F * close, 1.0F + 0.15F * close, 1.0F);
        g.drawString(this.font, "✕", -3, -4, Motion.mix(0xFFB8A8D8, 0xFFFFFFFF, close), false);
        g.pose().popPose();
    }

    private int lineColor;

    /** The bar at the page's right edge: how far down one is; it widens under the mouse and can be dragged. */
    private void renderBar(GuiGraphics g, int mouseX, int mouseY) {
        int room = this.scrolls() ? this.scrollRoom() : 0;
        float on = Motion.ease("bar.on", 0.0F, room > 0 ? 1.0F : 0.0F, 10.0F);
        if (on < 0.02F) {
            return;
        }
        float top = this.contentTop() + 5;
        float track = this.height - 5 - top;
        float tall = Math.max(18.0F, track * track / (track + Math.max(1, room)));
        float at = top + (track - tall) * Mth.clamp(this.view / (float) Math.max(1, room), 0.0F, 1.0F);
        float lit = Motion.hover("bar.lit", this.grabbing || mouseX >= this.width - 8 && mouseY > top);
        float busy = Motion.ease("bar.busy", 0.0F, Math.abs(this.scroll - this.view) > 1 ? 1.0F : 0.0F, 8.0F);
        float x = this.width - 3.5F;
        float half = 0.75F + 1.25F * lit + 0.5F * busy;
        Motion.box(g, x - 0.5F, top, x + 0.5F, top + track, Motion.alpha(0.10F * on, 0xFFFFFF));
        if (lit + busy > 0.05F) {
            Motion.glow(g, x, at + tall / 2.0F, 10.0F, tall * 0.7F, Motion.alpha(0.35F * on * Math.min(1.0F, lit + busy), accent(tab)));
        }
        Motion.box(g, x - half, at, x + half, at + tall, Motion.alpha((0.55F + 0.45F * Math.min(1.0F, lit + busy)) * on, accent(tab)));
    }

    private int barTo(double mouseY) {
        float top = this.contentTop() + 5;
        float track = this.height - 5 - top;
        int room = this.scrollRoom();
        float tall = Math.max(18.0F, track * track / (track + Math.max(1, room)));
        return Mth.clamp(Math.round((float) (mouseY - top - tall / 2.0F) / Math.max(1.0F, track - tall) * room), 0, room);
    }

    /** What is new since the last frame: a spell learned or trained throws sparks and turns its card over; so does one chosen. */
    private void watch() {
        MagicPayloads.Sync state = MagicClient.state();
        if (state == null) {
            return;
        }
        long now = Util.getMillis();
        int[] levels = state.levels();
        boolean tree = tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SHOP;
        if (this.levelsSeen != null) {
            for (Spell spell : Spell.values()) {
                int i = spell.ordinal();
                if (levels[i] > this.levelsSeen[i]) {
                    this.flipAt[i] = now;
                    Motion.kick("pop." + spell, 9.0F);
                    if (tree && !spell.merged()) {
                        float[] at = this.project(spell);
                        Motion.burst(at[0], at[1], spell.color, 42, 170.0F);
                        Motion.ripple(at[0], at[1], spell.color, 60.0F);
                        Motion.ripple(at[0], at[1], 0xFFFFFF, 34.0F);
                    }
                    if (tree && spell == this.shown) {
                        this.panelAt = now;
                        Motion.burstFrom(this.panelCard[0], this.panelCard[1], this.panelCard[2], this.panelCard[3], spell.color, 40);
                    }
                }
            }
        }
        this.levelsSeen = levels.clone();
        int selected = state.selected();
        if (this.selectedSeen >= 0 && selected != this.selectedSeen && selected >= 0 && selected < this.flipAt.length) {
            this.flipAt[selected] = now;
            Spell chosen = Spell.values()[selected];
            List<Spell> known = this.learned(state);
            int at = known.indexOf(chosen);
            if (tab == TAB_MAGIC && sub[TAB_MAGIC] == SUB_SPELLS && at >= 0) {
                int[] pos = this.cardPos(at, known.size());
                Motion.burstFrom(pos[0], pos[1], this.cardW(), this.cardH(), chosen.color, 46);
            }
        }
        this.selectedSeen = selected;
    }

    private void renderTab(GuiGraphics g, int i, boolean over, boolean open) {
        boolean locked = i == TAB_MAGIC && !MagicClient.unlocked();
        float lit = Motion.hover("tab.lit." + i, over);
        float up = Motion.ease("tab.up." + i, open ? 1.0F : 0.0F, open ? 1.0F : 0.0F, 14.0F);
        float pop = Motion.spring("tab.pop." + i, 0.0F, 0.0F, 300.0F, 13.0F);
        float shake = Motion.spring("shake." + i, 0.0F, 0.0F, 900.0F, 12.0F);
        float x = this.tabLeft[i];
        float w = this.tabWide[i];
        float top = 6.0F - 2.0F * up - lit;
        int color = Motion.mix(Motion.mix(0xFF111016, 0xFF1F1C2A, lit), tabColor(i), up);
        g.pose().pushPose();
        g.pose().translate(shake, 0.0F, 0.0F);
        Motion.box(g, x + 3, top, x + w - 3, top + 1, color); // rounded tops
        Motion.box(g, x + 1.5F, top + 1, x + w - 1.5F, top + 2, color);
        Motion.box(g, x + 0.5F, top + 2, x + w - 0.5F, STRIP, color);
        if (lit > 0.01F && up < 0.99F) {
            Motion.glow(g, x + w / 2.0F, STRIP, w * 0.5F, 12.0F, Motion.alpha(0.28F * lit * (1.0F - up), accent(i)));
        }
        if (!open) {
            Motion.box(g, x + w - 1, 9, x + w, STRIP - 4, 0xFF24222C); // the separator
        }
        String title = Component.translatable("screen.otherside.magic.tab." + TAB_KEYS[i]).getString();
        int titleW = this.font.width(title);
        float room = w - 24 - 5;
        boolean named = room >= 22;
        // the icon hops and rocks under the mouse; alone in the middle when there is no room for the name
        float ix = named ? x + 14 : x + w / 2.0F;
        float size = 0.75F * (1.0F + 0.14F * lit + 0.06F * pop);
        g.pose().pushPose();
        g.pose().translate(ix, top + 9 - lit * 1.0F, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(Motion.time() * 7.0F) * 7.0F * lit + pop * 16.0F));
        g.pose().scale(size, size, 1.0F);
        g.renderItem(new ItemStack(tabIcon(i)), -8, -8);
        g.pose().popPose();
        if (locked) {
            // over the icon (items are drawn in front)
            g.pose().pushPose();
            g.pose().translate(ix, top + 9, 300.0F);
            g.fill(-7, -7, 7, 7, 0xB00C0716);
            padlock(g, -3, -4, 0xFFB8A8D8);
            g.pose().popPose();
        }
        if (named) {
            int ink = locked ? 0xFF5A4A78 : Motion.mix(Motion.mix(0xFF9A8AB8, 0xFFD8CCF0, lit), 0xFFFFFFFF, up);
            String shown = titleW <= room ? title : this.font.plainSubstrByWidth(title, (int) room);
            g.pose().pushPose();
            g.pose().translate(x + 24, top + 5, 0.0F);
            g.drawString(this.font, shown, 0, 0, ink, false);
            g.pose().popPose();
            if (shown.length() < title.length()) {
                Motion.across(g, x + w - 18, top + 4, x + w - 3, STRIP, color & 0xFFFFFF, color); // cut softly
            } else if (room - titleW >= 14) {
                g.drawString(this.font, "×", Math.round(x + w - 12), Math.round(top + 5), Motion.mix(0xFF5A4A78, 0xFFB8A8D8, Math.max(up, lit)), false);
            }
        }
        g.pose().popPose();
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
            float lit = Motion.hover("sub." + tab + "." + i, over && !on);
            float bright = Motion.ease("sub.on." + tab + "." + i, on ? 1.0F : 0.0F, on ? 1.0F : 0.0F, 12.0F);
            if (lit > 0.01F) {
                Motion.box(g, x + 4 * (1 - lit), y + 2, x + w - 4 * (1 - lit), y + SUB - 2, Motion.alpha(0.08F * lit, 0xFFFFFF));
            }
            if (on) {
                // the underline runs to the open sub-tab, stretching on the way, its light under it
                if (this.underX0 < 0.0F) {
                    this.underX0 = x + w / 2.0F;
                    Motion.set("under.l", this.underX0);
                    Motion.set("under.r", this.underX0);
                }
                boolean right = this.switchDir >= 0;
                float l = Motion.spring("under.l", x + 4, x + 4, right ? 170.0F : 420.0F, right ? 23.0F : 32.0F);
                float e = Motion.spring("under.r", x + w - 4, x + w - 4, right ? 420.0F : 170.0F, right ? 32.0F : 23.0F);
                Motion.glow(g, (l + e) / 2.0F, y + SUB - 2.5F, (e - l) * 0.6F, 9.0F, Motion.alpha(0.35F, accent));
                Motion.box(g, l, y + SUB - 3, e, y + SUB - 2, accent);
            }
            g.pose().pushPose();
            g.pose().translate(0.0F, -lit, 0.0F);
            g.drawString(this.font, label, x + 8, y + 5, Motion.mix(Motion.mix(0xFF7E786E, 0xFFC8C0B4, lit), 0xFFF2ECE0, bright), false);
            g.pose().popPose();
            this.subHits.add(new int[]{x, x + w});
            x += w + 4;
        }
    }

    private final List<int[]> subHits = new ArrayList<>();

    /** The toolbar's address bar: back, forward and reload, then the page's address. */
    private int renderAddressBar(GuiGraphics g, int y) {
        String arrows = "←  →  ↻";
        g.drawString(this.font, arrows, MARGIN, y + 3, 0xFF8A7AA8, false);
        int x = MARGIN + this.font.width(arrows) + 7;
        int w = Mth.clamp((int) (this.width * 0.3F) - 10, 90, 260);
        boolean over = this.mouseX >= x && this.mouseX < x + w && this.mouseY >= y + STRIP && this.mouseY < y + STRIP + 14;
        float lit = Motion.hover("address", over);
        g.fill(x, y, x + w, y + 14, 0xFF15121F);
        g.renderOutline(x, y, w, 14, Motion.mix(0xFF2C2640, 0xFF3FD8FF, lit * 0.6F));
        // the page loading: a bar of light runs along the bottom as it changes
        float load = (Util.getMillis() - this.shownAt) / 520.0F;
        if (load < 1.0F) {
            Motion.across(g, x + 1, y + 12, x + 1 + (w - 2) * Motion.out(load), y + 13, 0x003FD8FF, Motion.alpha(1.0F - load * load, 0x8FF0FF));
        }
        g.fill(x + 5, y + 5, x + 9, y + 10, 0xFF6AE0A0); // the padlock
        g.renderOutline(x + 5, y + 3, 4, 4, 0xFF6AE0A0);
        String url = "grimorio://" + Component.translatable("screen.otherside.magic.url." + SUB_KEYS[TAB_MAGIC][sub[TAB_MAGIC]]).getString();
        int typed = Math.min(url.length(), (int) ((Util.getMillis() - this.shownAt) / 14L));
        this.fit(g, url.substring(0, typed), url, x + 13, y + 3, w - 17, 0xFFE8E0FF, false);
        return x + w;
    }

    /** {@code text} drawn smaller if {@code whole} (what it will be) does not fit in {@code width}, and cut only below six tenths. */
    private void fit(GuiGraphics g, String text, String whole, int x, int y, int width, int color, boolean shadow) {
        float scale = Mth.clamp(width / (float) Math.max(1, this.font.width(whole)), 0.6F, 1.0F);
        g.pose().pushPose();
        g.pose().translate(x, y + (1.0F - scale) * 4.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(this.font, this.font.plainSubstrByWidth(text, Math.round(width / scale)), 0, 0, color, shadow);
        g.pose().popPose();
    }

    private void fit(GuiGraphics g, Component text, int x, int y, int width, int color, boolean shadow) {
        this.fit(g, text.getString(), text.getString(), x, y, width, color, shadow);
    }

    /** A bar that fills to its number, a light running along what is filled and shining at its tip. */
    static void bar(GuiGraphics g, String key, int x, int y, int w, float fill, int color, int light) {
        float shown = Motion.ease("bar." + key, 0.0F, Mth.clamp(fill, 0.0F, 1.0F), 5.0F);
        MagicClient.bar(g, x, y, w, 0.0F, color, light);
        float to = w * shown;
        if (to > 0.3F) {
            Motion.box(g, x, y, x + to, y + 5, color);
            Motion.box(g, x, y, x + to, y + 1, light);
            Motion.box(g, x, y + 4, x + to, y + 5, 0x60000000);
            Motion.sheen(g, x, y, to, 5, Mth.frac(Motion.time() * 0.4F + key.length() * 0.21F) * 1.6F - 0.3F, 0.55F, 0xFFFFFF);
            Motion.glow(g, x + to, y + 2.5F, 6.0F, 6.0F, Motion.alpha(0.55F, light));
        }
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
        int y = this.contentTop() + 26 + (i / cols) * (this.cardH() + CARD_GAP + CARD_FOOT) - this.view;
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
        Spell spell = face.spell();
        String key = "card." + spell;
        // it answers on springs: rising, leaning toward the mouse, and coming back past its place
        float lit = Motion.spring(key + ".lit", 0.0F, face.lit() ? 1.0F : 0.0F, 210.0F, 15.0F);
        float sideX = Motion.spring(key + ".x", 0.0F, face.lit() ? Mth.clamp((mouseX - cx) / (w / 2.0F), -1.0F, 1.0F) : 0.0F, 190.0F, 17.0F);
        float sideY = Motion.spring(key + ".y", 0.0F, face.lit() ? Mth.clamp((mouseY - cy) / (h / 2.0F), -1.0F, 1.0F) : 0.0F, 190.0F, 17.0F);
        float on = Mth.clamp(lit, 0.0F, 1.0F);
        float bob = Mth.sin(time * 1.4F + seed * 1.1F) * 1.5F * (1.0F - on) - 7.0F * lit;
        float roll = Mth.sin(time * 0.9F + seed * 1.7F) * 1.2F * (1.0F - 0.7F * on);
        float tiltY = Mth.sin(time * 0.7F + seed * 0.8F) * 6.0F * (1.0F - on) + sideX * 20.0F;
        float tiltX = -sideY * 15.0F;
        float grow = 1.0F + 0.07F * lit;
        // lifted well off the page: a card leaning in 3D reaches behind it, and the page (drawn first) would cut that part off
        float z = face.lit() ? 300.0F : 120.0F;
        // dealt in from below, turning
        float ease = Mth.clamp(k, 0.0F, 1.2F);
        bob += (1.0F - Math.min(1.0F, ease)) * 60.0F;
        roll += (1.0F - Math.min(1.0F, ease)) * (seed % 2 == 0 ? -25.0F : 25.0F);
        grow *= 0.6F + 0.4F * ease;
        // chosen, learned or trained: it hops and turns once all the way round, its back seen on the way
        float turn = this.flipAt[spell.ordinal()] == 0L ? 1.0F : Mth.clamp((Util.getMillis() - this.flipAt[spell.ordinal()]) / 640.0F, 0.0F, 1.0F);
        float angle = 0.0F;
        if (turn < 1.0F) {
            angle = 360.0F * Motion.smooth(turn);
            bob -= Mth.sin(turn * Mth.PI) * 16.0F;
            grow *= 1.0F + 0.10F * Mth.sin(turn * Mth.PI);
            z = 320.0F;
        }
        boolean back = angle > 90.0F && angle < 270.0F;
        // its shadow, further off the higher it is, and its own light on the page
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, z - 110.0F);
        Motion.glow(g, cx + sideX * -4.0F, cy + 6.0F + 8.0F * on, w * (0.62F + 0.06F * on), h * (0.60F + 0.04F * on), Motion.alpha((0.55F - 0.12F * on) * Math.min(1.0F, ease), 0x000000));
        if (face.chosen() || on > 0.01F) {
            float breath = 0.24F + 0.08F * Mth.sin(time * 2.6F);
            Motion.glow(g, cx, cy, w * 0.85F, h * 0.75F, Motion.alpha(Math.max(face.chosen() ? breath : 0.0F, 0.34F * on), spell.color));
        }
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(cx, cy + bob, z);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));
        g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(tiltY + (back ? angle - 180.0F : angle)));
        g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(tiltX));
        g.pose().scale(scale * grow, scale * grow, 1.0F);
        g.pose().translate(-SpellCard.W / 2.0F, -SpellCard.H / 2.0F, 0.0F);
        if (back) {
            SpellCard.drawBack(g, spell.color, time);
        } else {
            SpellCard.draw(new SpellCard.Gui(g), face);
            g.pose().translate(0.0F, 0.0F, 7.0F);
            if (on > 0.02F) {
                // foil: bands of colour sliding over it as it leans
                float at = 0.5F + sideX * 0.33F + sideY * 0.12F;
                Motion.sheen(g, 2.0F, 2.0F, SpellCard.W - 4.0F, SpellCard.H - 4.0F, at - 0.13F, 0.17F * on, 0xFF7AC8);
                Motion.sheen(g, 2.0F, 2.0F, SpellCard.W - 4.0F, SpellCard.H - 4.0F, at, 0.24F * on, 0xFFFFFF);
                Motion.sheen(g, 2.0F, 2.0F, SpellCard.W - 4.0F, SpellCard.H - 4.0F, at + 0.13F, 0.17F * on, 0x70E8FF);
            } else if (face.usable()) {
                // now and then a glint crosses one of them by itself
                Motion.sheen(g, 2.0F, 2.0F, SpellCard.W - 4.0F, SpellCard.H - 4.0F, Mth.frac(time * 0.16F + seed * 0.37F) * 5.0F, 0.20F, 0xFFFFFF);
            }
            if (face.chosen()) {
                Motion.runner(g, 0.0F, 0.0F, SpellCard.W, SpellCard.H, time * 0.16F, 60.0F, 0xFFFFFF, 0.95F);
                Motion.runner(g, 0.0F, 0.0F, SpellCard.W, SpellCard.H, time * 0.16F + 0.5F, 60.0F, spell.color, 0.95F);
            }
        }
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
            int[] at = this.cardPos(hoveredAt, known.size());
            this.setTooltipForNextRenderPass(this.cardTooltip(state, hovered, Math.max(at[0], this.width - at[0] - w)), this.beside(at[0], at[0] + w), true);
        }
    }

    /** Puts a card's tooltip beside it, where there is more room, so that the card itself is seen moving. */
    private net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner beside(int left, int right) {
        return (screenW, screenH, x, y, tipW, tipH) -> {
            int at = screenW - right >= left ? Math.min(right + 14, screenW - tipW - 6) : Math.max(6, left - 14 - tipW);
            return new org.joml.Vector2i(at, Mth.clamp(y - tipH / 2, 6, Math.max(6, screenH - tipH - 6)));
        };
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
    private List<FormattedCharSequence> cardTooltip(MagicPayloads.Sync state, Spell spell, int room) {
        int w = Mth.clamp(room - 30, 96, 220); // (no wider than the room beside its card)
        List<FormattedCharSequence> lines = new ArrayList<>();
        int level = state.levels()[spell.ordinal()];
        lines.add(Component.translatable(spell.nameKey()).withColor(spell.color).getVisualOrderText());
        lines.add(Component.translatable(spell.group.nameKey()).withColor(spell.group.frame & 0xFFFFFF).getVisualOrderText());
        lines.addAll(this.font.split(Component.translatable(spell.descKey()).withStyle(ChatFormatting.GRAY), w));
        lines.addAll(this.font.split(Component.translatable("screen.otherside.magic.now").append(Component.translatable(spell.effectKey(),
                number(spell.power(Math.max(1, level)) * this.boost(spell)))).withStyle(ChatFormatting.WHITE), w));
        lines.addAll(this.font.split(Component.translatable("screen.otherside.magic.cost", spell.manaCost, seconds(MagicClient.cooldownOf(spell)))
                .withStyle(ChatFormatting.AQUA), w));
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
        int y = top + 6 - this.view;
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
        this.contentHeight = y + this.view - top;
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
            float lift = this.plate(g, id, x, cy, BEAST_W, BEAST_H, known, over, bosses);
            var model = known ? this.model(id) : null;
            if (model != null) {
                int scale = (int) Math.max(4, Math.min(28, 40.0F / Math.max(model.getBbHeight(), model.getBbWidth())) * (1.0F + 0.14F * lift));
                int y1 = Math.max(cy + 2, top);
                if (y1 < cy + 50) {
                    net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 2, y1, x + BEAST_W - 2, cy + 50,
                            scale, 0.0625F, mouseX, mouseY, model);
                }
            } else {
                g.pose().pushPose();
                g.pose().translate(x + BEAST_W / 2.0F - this.font.width("???"), cy + 20, 0.0F);
                g.pose().scale(2.0F, 2.0F, 1.0F);
                // the unknown ones breathe in the dark, one after another
                g.drawString(this.font, "???", 0, 0, mix(0xFF37322B, 0xFF6E6452, 0.5F + 0.5F * Mth.sin(Motion.time() * 1.7F - i * 0.7F)), false);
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

    /** The body of a plate of the book, lifting on a spring under the mouse, a light crossing it, gilt running round a boss's. The pose is left on it. */
    private float plate(GuiGraphics g, ResourceLocation id, int x, int y, int w, int h, boolean known, boolean over, boolean gilt) {
        float lift = Motion.spring("beast." + id, 0.0F, over ? 1.0F : 0.0F, 290.0F, 15.0F);
        float shake = Motion.spring("shake." + id, 0.0F, 0.0F, 900.0F, 12.0F);
        float lit = Mth.clamp(lift, 0.0F, 1.0F);
        float cx = x + w / 2.0F;
        float cy = y + h / 2.0F;
        g.pose().translate(cx + shake, cy - 4.0F * lift, 0.0F);
        g.pose().scale(1.0F + 0.045F * lift, 1.0F + 0.045F * lift, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
        if (known) {
            Motion.glow(g, cx, cy + 5.0F, w * 0.66F, h * 0.72F, Motion.alpha(0.35F, 0x000000));
        }
        if (lit > 0.01F) {
            Motion.glow(g, cx, cy, w * 0.75F, h * 0.8F, Motion.alpha(0.30F * lit, gilt ? 0xFFC04A : 0xE2C08A));
        }
        g.fill(x, y, x + w, y + h, known ? 0xFF1F1A14 : 0xFF13110F);
        g.fillGradient(x, y, x + w, y + h, known ? Motion.alpha(0.07F + 0.08F * lit, 0xFFF0DC) : 0x06FFFFFF, known ? Motion.alpha(0.02F + 0.05F * lit, 0xFFF0DC) : 0x02FFFFFF);
        g.renderOutline(x, y, w, h, known ? Motion.mix(gilt ? 0x90D9B566 : 0x40E2D5BC, gilt ? 0xFFFFD98A : 0xD0F2E4CC, lit) : 0x18FFFFFF);
        if (gilt && known) {
            Motion.runner(g, x, y, w, h, Motion.time() * 0.12F + x * 0.002F, 42.0F, 0xFFF0B8, 0.85F);
        }
        if (known) {
            float sweep = Motion.ease("sweep." + id, 0.0F, over ? 1.0F : 0.0F, over ? 4.5F : 40.0F);
            Motion.sheen(g, x + 1, y + 1, w - 2, h - 2, sweep, over ? 0.30F : 0.0F, 0xFFF4D8);
        }
        return lift;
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
        int y = top + 6 - this.view;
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
            float lift = this.plate(g, id, x, cy, ITEM_W, ITEM_H, known, over, false);
            g.fill(x + 4, cy + 6, x + 36, cy + 38, known ? 0x10FFFFFF : 0x08FFFFFF);
            if (known) {
                g.pose().pushPose();
                // it floats, and spins up and rocks under the mouse
                float time = Motion.time();
                g.pose().translate(x + 20, cy + 22 + Mth.sin(time * 1.8F + i * 0.9F) * 0.8F - 1.5F * lift, 0.0F);
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(time * 6.0F) * 8.0F * lift));
                g.pose().scale(2.0F + 0.35F * lift, 2.0F + 0.35F * lift, 1.0F);
                g.renderItem(new ItemStack(item), -8, -8);
                g.pose().popPose();
            } else {
                g.drawString(this.font, "?", x + 18, cy + 18, mix(0xFF37322B, 0xFF6E6452, 0.5F + 0.5F * Mth.sin(Motion.time() * 1.7F - i * 0.7F)), false);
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
        this.contentHeight = y + this.view - top + ((items.size() + cols - 1) / cols) * (ITEM_H + 6);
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
        if (this.detailFrom != null) {
            // the page opens out of the plate clicked
            float fromX = Mth.lerp(turn, this.detailFrom[0], MARGIN);
            float fromY = Mth.lerp(turn, this.detailFrom[1], top);
            g.pose().translate(fromX, fromY, 0.0F);
            g.pose().scale(Mth.lerp(turn, this.detailFrom[2] / (float) (this.width - 2 * MARGIN), 1.0F), Mth.lerp(turn, this.detailFrom[3] / (float) Math.max(1, this.height - top), 1.0F), 1.0F);
            g.pose().translate(-MARGIN, -top, 0.0F);
            if (turn < 1.0F) {
                g.fill(MARGIN, top, this.width - MARGIN, this.height, Motion.alpha(0.5F * (1.0F - turn), 0x2A2218));
                g.renderOutline(MARGIN, top, this.width - 2 * MARGIN, this.height - top, Motion.alpha(1.0F - turn, 0xF2E4CC));
            }
        } else {
            // the page turns in about the book's spine on the left
            g.pose().translate(MARGIN, 0.0F, 0.0F);
            g.pose().scale(Math.max(0.02F, turn), 1.0F, 1.0F);
            g.pose().translate(-MARGIN, 0.0F, 0.0F);
        }
        g.enableScissor(0, top, this.width, this.height);
        int y0 = top + 6 - this.view;
        // back
        String back = "‹ " + Component.translatable("screen.otherside.magic.back").getString();
        boolean overBack = inside(this.backHit, mouseX, mouseY);
        float toBack = Motion.hover("back", overBack);
        int bw = this.text(g, back, MARGIN - 3.0F * toBack, y0, Motion.mix(INK_FADED, 0xFFF2ECE0, toBack), false, 1.0F);
        Motion.box(g, MARGIN - 3.0F * toBack, y0 + 9, MARGIN - 3.0F * toBack + bw * toBack, y0 + 10, 0xC0D9B566);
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
        // a stage for it: light from above, dust in the light, its frame gilt
        int show = !item && Bestiary.isBoss(id) ? 0xFFB040 : item ? 0x9AC8FF : 0xE8D0A0;
        g.fill(MARGIN, y, MARGIN + leftW, y + box, 0xFF17130F);
        g.fillGradient(MARGIN, y, MARGIN + leftW, y + box, Motion.alpha(0.05F, show), Motion.alpha(0.16F, show));
        float breath = 0.30F + 0.06F * Mth.sin(Motion.time() * 1.8F);
        Motion.glow(g, MARGIN + leftW / 2.0F, y + box * 0.55F, Math.min(leftW, box) * 0.62F, box * 0.5F, Motion.alpha(breath, show));
        Motion.motes(g, MARGIN + 2, y + 2, MARGIN + leftW - 2, y + box - 2, 16, 8.0F, mouseX, mouseY, 0.5F, show, 0xFFFFFF);
        g.renderOutline(MARGIN, y, leftW, box, Motion.alpha(0.45F, show));
        Motion.runner(g, MARGIN, y, leftW, box, Motion.time() * 0.09F, 60.0F, Motion.mix(0xFF000000 | show, 0xFFFFFFFF, 0.5F) & 0xFFFFFF, 0.9F);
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
            MotionButton.plate(g, MotionButton.written(label, MARGIN, ly, fw, 14), MARGIN, ly, fw, 14, chosen ? 0x3FB86A : 0xD9B566, true, chosen,
                    Motion.hover("form", over), 0.0F, Motion.ease("form.sweep", 0.0F, over ? 1.0F : 0.0F, over ? 4.5F : 40.0F), 1.0F);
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
            this.contentHeight = Math.max(ly, ry) + this.view - top + 10;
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
            if (newest) {
                float wave = Mth.frac(Motion.time() * 0.6F);
                Motion.ring(g, rightX + 3.5F, ry + 4.5F, 3.0F + 7.0F * wave, 1.0F, Motion.alpha(0.8F * (1.0F - wave), 0xD9B566));
            }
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
        this.contentHeight = Math.max(ly, ry) + this.view - top + 10;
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
        bar(g, "missions", barX, ty + 14, 168, now / (float) total, MAP_GOLD, 0xFFFFF0B0);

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
        if (length < 1.0F || reach <= 0.0F) {
            return;
        }
        float ex = x0 + dx * reach;
        float ey = y0 + dy * reach;
        if (walked) {
            Motion.line(g, x0, y0, ex, ey, 6.0F, 0x30D9A840, 0x30D9A840);
            Motion.line(g, x0, y0, ex, ey, 3.0F, MAP_GOLD, MAP_GOLD);
            // a light walking the way gone
            float at = Mth.frac(time * 0.012F) * 1.4F - 0.2F;
            float a = Mth.clamp(at - 0.18F, 0.0F, reach);
            float b = Mth.clamp(at, 0.0F, reach);
            if (b > a) {
                Motion.line(g, x0 + dx * a, y0 + dy * a, x0 + dx * b, y0 + dy * b, 3.0F, 0x00FFF6D0, 0xFFFFF6D0);
                Motion.glow(g, x0 + dx * b, y0 + dy * b, 9.0F, 9.0F, 0x90FFE9A0);
            }
            return;
        }
        // dashes setting out for the next medal
        for (float d = Mth.positiveModulo(time * 0.6F, 9.0F) - 9.0F; d < length * reach; d += 9.0F) {
            float a = Math.max(0.0F, d) / length;
            float b = Mth.clamp((d + 3.5F) / length, 0.0F, reach);
            if (b > a) {
                Motion.line(g, x0 + dx * a, y0 + dy * a, x0 + dx * b, y0 + dy * b, 2.0F, 0xB0E8D8A8, 0xB0E8D8A8);
            }
        }
    }

    /** A boss's medal: ticked and gold once defeated, pulsing with a bobbing mark while it is the one now, locked after. */
    private void medal(GuiGraphics g, int i, int now, boolean picked, boolean hover, float time) {
        float lit = Motion.spring("medal." + i, 0.0F, hover ? 1.0F : 0.0F, 300.0F, 14.0F);
        float shake = Motion.spring("shake.medal." + i, 0.0F, 0.0F, 900.0F, 12.0F);
        int cx = Math.round(this.medalX(i) + shake);
        int cy = Math.round(this.medalY(i) - 2.0F * lit);
        float r = this.medalRadius() + 3.0F * lit;
        var mission = Missions.ALL.get(i);
        boolean done = i < now;
        boolean current = i == now;
        float beat = 0.5F + 0.5F * Mth.sin(time * 0.2F);
        Motion.glow(g, cx, cy + 4.0F, r * 1.8F, r * 1.6F, 0x70000000);
        if (done || current || lit > 0.01F) {
            Motion.glow(g, cx, cy, r * 2.3F, r * 2.3F, Motion.alpha(Mth.clamp((done ? 0.22F : current ? 0.30F + 0.15F * beat : 0.0F) + 0.25F * lit, 0.0F, 1.0F), done ? 0xE0B040 : 0x3FD8E8));
        }
        if (picked) {
            // a ring round the one picked, two lights going round it
            Motion.ring(g, cx, cy, r + 5.0F, 1.0F, 0x90FFFFFF);
            for (int k = 0; k < 2; k++) {
                float a = time * 0.09F + k * Mth.PI;
                Motion.glow(g, cx + Mth.cos(a) * (r + 5.0F), cy + Mth.sin(a) * (r + 5.0F), 6.0F, 6.0F, 0xE0FFFFFF);
            }
        }
        int ring = done ? MAP_GOLD : current ? mix(0xFF2A8A9A, 0xFF7FF4FF, beat) : 0xFF2A3434;
        if (current) {
            for (int k = 0; k < 2; k++) {
                float wave = Mth.frac(time * 0.018F + k * 0.5F);
                Motion.ring(g, cx, cy, r + 16.0F * wave, 1.5F, Motion.alpha(0.7F * (1.0F - wave), 0x3FD8E8));
            }
        }
        Motion.disc(g, cx, cy, r, ring);
        Motion.disc(g, cx, cy, r - 3, done ? 0xFF2A2210 : current ? 0xFF0C2A2E : 0xFF0E1414);
        if (done) {
            Motion.ring(g, cx, cy, r - 1.0F, 1.0F, Motion.alpha(0.55F + 0.35F * Mth.sin(time * 0.08F + i), 0xFFF6D0));
        }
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
            int bx = Math.round(cx + r - 8);
            int by = Math.round(cy - r + 1);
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
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(time * 0.03F) * 6.0F + Motion.spring("needle", 0.0F, Mth.clamp((this.mouseX - cx) * 0.18F, -40.0F, 40.0F), 60.0F, 4.5F)));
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
        boolean over0 = i < now;
        int tone = over0 ? 0xD8B055 : 0x3FD8E8;
        // another mission: the panel turns over like a card
        float turned = this.panelAt == 0L ? 1.0F : Motion.back((Util.getMillis() - this.panelAt) / 340.0F);
        g.pose().pushPose();
        g.pose().translate((x0 + x1) / 2.0F, 0.0F, 0.0F);
        g.pose().scale(Math.max(0.03F, turned), 1.0F, 1.0F);
        g.pose().translate(-(x0 + x1) / 2.0F, 0.0F, 0.0F);
        Motion.glow(g, (x0 + x1) / 2.0F, (y0 + y1) / 2.0F, w * 0.75F, (y1 - y0) * 0.65F, Motion.alpha(0.13F + 0.03F * Mth.sin(Motion.time() * 1.5F), tone));
        g.fill(x0, y0, x1, y1, PANEL);
        g.renderOutline(x0, y0, w, y1 - y0, Motion.alpha(0.35F, tone));
        Motion.runner(g, x0, y0, w, y1 - y0, Motion.time() * 0.07F, 80.0F, Motion.mix(0xFF000000 | tone, 0xFFFFFFFF, 0.4F) & 0xFFFFFF, 0.9F);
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
        MotionButton.plate(g, MotionButton.written(again, x, by, bw, 13), x, by, bw, 13, 0x4FE0D0, true, false,
                Motion.hover("search", over), Motion.spring("search.sink", 0.0F, 0.0F, 500.0F, 18.0F), Motion.ease("search.sweep", 0.0F, over ? 1.0F : 0.0F, over ? 4.5F : 40.0F), 1.0F);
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
            Motion.glow(g, x + tw / 2.0F, y + box * 0.6F, tw * 0.45F, box * 0.5F, Motion.alpha(0.28F + 0.07F * Mth.sin(Motion.time() * 2.0F), tone));
            Motion.motes(g, x + 1, y + 1, x1 - 9, y + box - 1, 12, 9.0F, mouseX, mouseY, 0.5F, tone, 0xFFFFFF);
            g.renderOutline(x, y, tw, box, Motion.alpha(0.3F, tone));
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
        g.pose().popPose();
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
        float wave = Mth.frac(Motion.time() * 0.7F);
        Motion.ring(g, cx + 0.5F, cy + 0.5F, 8.0F + 5.0F * wave, 1.0F, Motion.alpha(0.5F * (1.0F - wave), INK_RED));
        g.pose().pushPose();
        g.pose().translate(cx + 0.5F, cy + 0.5F, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));
        g.pose().translate(0.0F, -1.5F * Mth.abs(Mth.sin(Motion.time() * 4.0F)), 0.0F); // it hops the way it points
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
        Component coins = Component.translatable("screen.otherside.bytecoins", Motion.count("coins", com.marco.otherside.city.Bytecoins.clientBalance));
        g.drawString(this.font, coins, MARGIN, big ? 41 : 36, 0xFF40E8FF, true);
        g.drawString(this.font, Component.translatable("screen.otherside.magic.xp", Motion.count("xp", state.xp())), MARGIN + this.font.width(this.title) + 10, big ? 30 : 25,
                MagicClient.XP_LIGHT, false);

        // Mana and Magic Practice, side by side on the right
        int titleW = barEnd + 12 - MARGIN;
        int barW = Mth.clamp((this.width - 2 * MARGIN - titleW - 16) / 2, 80, 220);
        int x = this.width - MARGIN - 2 * barW - 16;
        int top = big ? 14 : 8;
        this.fit(g, Component.translatable("screen.otherside.magic.mana", Motion.count("mana", (int) state.mana()), state.maxMana()), x, top, barW, MagicClient.MANA_LIGHT, false);
        bar(g, "mana", x, top + 12, barW, state.mana() / Math.max(1, state.maxMana()), MagicClient.MANA_COLOR, MagicClient.MANA_LIGHT);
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
        this.fit(g, Component.translatable("screen.otherside.magic.practice", level), px, top, barW, PRACTICE_LIGHT, false);
        // the button that buys practice with Magic XP
        Component buy = Component.translatable("screen.otherside.magic.buy_practice", MagicData.PRACTICE_COST);
        int bw = this.font.width(buy) + 8;
        this.buyX = px + barW - bw;
        this.buyY = top + 20 + STRIP;
        this.buyW = bw;
        boolean can = state.xp() >= MagicData.PRACTICE_COST;
        boolean over = can && this.mouseX >= this.buyX && this.mouseX < this.buyX + bw && this.mouseY >= this.buyY && this.mouseY < this.buyY + 11;
        int by = top + 20;
        MotionButton.plate(g, MotionButton.written(buy, this.buyX, by, bw, 11), this.buyX, by, bw, 11, PRACTICE_COLOR & 0xFFFFFF, can, false,
                Motion.hover("buy.lit", over), Motion.spring("buy", 0.0F, 0.0F, 500.0F, 18.0F), Motion.ease("buy.sweep", 0.0F, over ? 1.0F : 0.0F, over ? 4.5F : 40.0F), 1.0F);
        if (this.mouseX >= this.buyX && this.mouseX < this.buyX + bw && this.mouseY >= this.buyY && this.mouseY < this.buyY + 11) {
            this.setTooltipForNextRenderPass(Component.translatable("screen.otherside.magic.buy_practice_hint", MagicData.PRACTICE_COST));
        }
        bar(g, "practice", px, top + 12, barW, progress / (float) need, PRACTICE_COLOR, PRACTICE_LIGHT);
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
                px, top + 33, barW, 0xFF9A8A60);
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
        // it opens out of the book, turning; the zoom glides about the mouse; let go, it swings on and slows down
        this.intro = Motion.back((Util.getMillis() - this.shownAt) / 900.0F);
        if (this.zoom != this.zoomTo) {
            float old = this.zoom;
            this.zoom = Motion.toward(this.zoom, this.zoomTo, 13.0F);
            this.rootX = this.zoomX - (this.zoomX - this.rootX) * this.zoom / old;
            this.rootY = this.zoomY - (this.zoomY - this.rootY) * this.zoom / old;
        }
        float dt = Math.max(0.001F, Motion.dt());
        if (this.turning) {
            this.yawSpeed = Mth.lerp(0.35F, this.yawSpeed, Mth.clamp(this.yawPush / dt, -9.0F, 9.0F));
            this.pitchSpeed = Mth.lerp(0.35F, this.pitchSpeed, Mth.clamp(this.pitchPush / dt, -9.0F, 9.0F));
        } else if (Math.abs(this.yawSpeed) + Math.abs(this.pitchSpeed) > 0.001F) {
            treeYaw = Mth.clamp(treeYaw + this.yawSpeed * dt, -1.35F, 1.35F);
            treePitch = Mth.clamp(treePitch + this.pitchSpeed * dt, -0.9F, 0.9F);
            float slow = (float) Math.exp(-3.4F * dt);
            this.yawSpeed *= Math.abs(treeYaw) >= 1.35F ? -0.3F : slow; // (it bounces a little off the end)
            this.pitchSpeed *= Math.abs(treePitch) >= 0.9F ? -0.3F : slow;
        }
        this.yawPush = 0.0F;
        this.pitchPush = 0.0F;
        this.renderOrbits(g, time);
        List<Spell> spells = this.byDepth();
        // the links first, under the nodes: lit links carry a light running out from the book
        for (Spell spell : spells) {
            Spell parent = spell.parent();
            float[] from = parent == null ? this.project(0, 0, 0) : this.project(parent);
            float[] to = this.project(spell);
            boolean known = state.levels()[spell.ordinal()] > 0;
            int color = known ? 0xFF000000 | spell.color : open(state, spell) ? 0xFF8A7AB8 : 0xFF3A3050;
            // it grows out to its node just before that pops in
            float reach = Mth.clamp(this.appear(spell.ordinal()), 0.0F, 1.0F);
            this.link(g, from[0], from[1], Mth.lerp(reach, from[0], to[0]), Mth.lerp(reach, from[1], to[1]), color, known, time + spell.ordinal() * 9.0F);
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
        g.drawManaged(() -> this.orbits(g, time)); // (all in one go)
    }

    private void orbits(GuiGraphics g, float time) {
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
        if (dx * dx + dy * dy < 1.0F) {
            return;
        }
        float w = Math.max(1.6F, 2.6F * this.zoom);
        if (flow) {
            Motion.line(g, x0, y0, x1, y1, w * 3.2F, color & 0xFFFFFF | 0x24000000, color & 0xFFFFFF | 0x24000000);
        }
        Motion.line(g, x0, y0, x1, y1, w + 2.0F, 0xC0000000, 0xC0000000);
        Motion.line(g, x0, y0, x1, y1, w, color, color);
        if (flow) {
            // lights running out from the book, each with a tail
            int bright = lighter(color);
            for (int k = 0; k < 2; k++) {
                float at = Mth.frac(time * 0.014F + k * 0.5F) * 1.3F;
                float a = Mth.clamp(at - 0.3F, 0.0F, 1.0F);
                float b = Mth.clamp(at, 0.0F, 1.0F);
                if (b > a) {
                    Motion.line(g, x0 + dx * a, y0 + dy * a, x0 + dx * b, y0 + dy * b, w, bright & 0xFFFFFF, bright);
                    if (at < 1.0F) {
                        Motion.glow(g, x0 + dx * b, y0 + dy * b, w * 2.6F, w * 2.6F, bright & 0xFFFFFF | 0xC0000000);
                    }
                }
            }
        }
    }

    /** The book at the tree's root: a big round node with a slowly turning ring of teeth. */
    private void renderRoot(GuiGraphics g, float time) {
        int cx = Math.round(this.rootX);
        int cy = Math.round(this.rootY);
        int r = Math.round(ROOT * this.zoom);
        int tooth = Math.max(2, Math.round(3.0F * this.zoom));
        float breath = 0.5F + 0.5F * Mth.sin(time * 0.1F);
        Motion.glow(g, cx, cy, r * 3.2F, r * 3.2F, Motion.alpha(0.30F + 0.12F * breath, 0x8A5CFF));
        for (int k = 0; k < 2; k++) {
            float wave = Mth.frac(time * 0.008F + k * 0.5F);
            Motion.ring(g, cx, cy, r * (1.1F + 1.7F * wave), 1.0F, Motion.alpha(0.45F * (1.0F - wave), 0xB99CFF));
        }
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
        g.pose().translate(cx, cy + Mth.sin(time * 0.07F) * 1.5F * this.zoom, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(time * 0.05F) * 5.0F));
        g.pose().scale(scale, scale, 1.0F);
        g.renderItem(new ItemStack(OtherSide.MAGIC_BOOK.get()), -8, -8);
        g.pose().popPose();
    }

    private void renderNode(GuiGraphics g, MagicPayloads.Sync state, Spell spell, int mouseX, int mouseY, float time) {
        float[] spot = this.project(spell);
        int cx = Math.round(spot[0]);
        int cy = Math.round(spot[1]);
        int level = state.levels()[spell.ordinal()];
        boolean known = level > 0;
        boolean open = open(state, spell);
        boolean hover = this.inTree(mouseX, mouseY) && this.nodeAt(mouseX, mouseY) == spell;
        // it swells under the mouse and jumps when clicked or learned
        float lit = Motion.spring("node." + spell, 0.0F, hover ? 1.0F : 0.0F, 320.0F, 14.0F);
        float pop = Motion.spring("pop." + spell, 0.0F, 0.0F, 260.0F, 11.0F);
        float zoom = this.zoom * spot[2] * (1.0F + 0.16F * lit + 0.6F * pop); // (near ones larger)
        int r = Math.round(NODE * zoom);
        int edge = Math.max(2, Math.round(2.0F * zoom));
        if (known || open || lit > 0.01F) {
            float strength = (known ? 0.26F : open ? 0.20F + 0.12F * Mth.sin(time * 0.15F) : 0.0F) + 0.25F * lit;
            Motion.glow(g, cx, cy, r * 2.1F, r * 2.1F, Motion.alpha(Mth.clamp(strength, 0.0F, 1.0F), known ? spell.color : open ? PRACTICE_COLOR : 0x8A7AB8));
        }
        if (open && !known) {
            float wave = Mth.frac(time * 0.02F + spell.ordinal() * 0.3F);
            Motion.ring(g, cx, cy, r + 12.0F * zoom * wave, 1.2F, Motion.alpha(0.8F * (1.0F - wave), PRACTICE_COLOR));
        }
        if (spell == this.shown) {
            Motion.ring(g, cx, cy, r + edge + 1.5F, 1.4F, 0xF0FFFFFF);
            for (int k = 0; k < 2; k++) {
                float a = time * 0.11F + k * Mth.PI;
                float far = r + edge + 1.5F;
                Motion.glow(g, cx + Mth.cos(a) * far, cy + Mth.sin(a) * far, 6.0F, 6.0F, 0xF0FFFFFF);
            }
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
        g.pose().translate(cx, cy, 0.0F);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(time * 0.32F) * 9.0F * lit + pop * 30.0F));
        g.pose().scale(scale, scale, 1.0F);
        g.renderItem(new ItemStack(spell.icon), -8, -8);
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
            this.setTooltipForNextRenderPass(this.cardTooltip(state, spell, Math.max(cx, this.width - cx - cw)), this.beside(cx, cx + cw), true);
        }
        y += ch + 6;
        // what it says slides in when another spell is picked
        float in = this.panelAt == 0L ? 1.0F : Motion.back((Util.getMillis() - this.panelAt - 60.0F) / 320.0F);
        g.pose().pushPose();
        g.pose().translate((1.0F - in) * 24.0F, 0.0F, 0.0F);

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
        g.pose().popPose();
    }

    /** A filled circle of radius {@code r} around ({@code cx}, {@code cy}). */
    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        Motion.disc(g, cx + 0.5F, cy + 0.5F, r + 0.5F, color);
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
