package com.marco.otherside.client.computer;

import com.marco.otherside.client.SafVoice;
import com.marco.otherside.computer.ComputerBlockEntity;
import com.marco.otherside.computer.ComputerSystem;
import com.marco.otherside.computer.Computers;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A Computer's system, on the monitor: after it boots, a desktop with icons down the left and a taskbar along the
 * bottom (the start button, the open app, Wi-Fi, energy and the clock), the open app in a window. The Basic Processor's
 * plain system has the Notepad and the system's details; Saf's has, besides, the Wi-Fi Chat and the GPS (with a map),
 * and Saf herself in the corner of the screen, in her human form: she greets you, talks in a speech bubble (her face
 * changing with what she says, the answers to pick under it) and pipes up as you use the computer.
 * Everything done goes to the computer as a {@link Computers.Action}; it answers with its {@link Computers.State}.
 */
public class ComputerScreen extends Screen {

    private static final int BOOT_TICKS = 36;
    private static final int TASKBAR = 16;
    private static final int ICONS_W = 50;
    private static final int SAF_W = 120;
    private static final int SAF_H = 96;
    private static final int BUBBLE_W = 196;
    private static final int MAP = 128;
    private static final ResourceLocation MAP_ID = ResourceLocation.fromNamespaceAndPath("otherside", "computer_gps_map");
    private static final int INK = 0xFF202020;
    private static final int INK_DIM = 0xFF6A6A6A;

    @Nullable
    private static ComputerScreen current;

    private final BlockPos pos;
    private CompoundTag data;
    private final ComputerSystem system;
    private int age;
    private int shutdown = -1;
    @Nullable
    private String app;
    private int refresh;

    // the monitor, its desktop, the open window
    private int mx, my, mw, mh;
    private int dx, dy, dw, dh;
    private int taskbarY;
    private int wx, wy, ww, wh;

    // Saf
    @Nullable
    private SafPc.Line line;
    private int lineAge;
    private int remarkLeft;
    private int safShown;
    private int pokes;
    private final List<int[]> optionBoxes = new ArrayList<>();
    private int[] bubbleBox = new int[4];
    private boolean greeted;

    // the apps
    private int noteIndex = -1;
    private boolean newNote;
    @Nullable
    private EditBox noteTitle;
    @Nullable
    private MultiLineEditBox noteText;
    @Nullable
    private EditBox chatInput;
    private final List<int[]> chatLinks = new ArrayList<>();
    private int pointIndex = -1;
    @Nullable
    private EditBox pointName, pointX, pointY, pointZ;
    private int zoom = 1;
    @Nullable
    private DynamicTexture map;
    private int mapAge = -1;
    private int mapX, mapZ;
    @Nullable
    private EditBox rename;
    private final List<int[]> rows = new ArrayList<>();
    private final List<int[]> wallBoxes = new ArrayList<>();

    // the animations: the window popping open (and shrinking away), the icons, the screen switching on and off
    private static final int WINDOW_TICKS = 6;
    private int windowAge = WINDOW_TICKS;
    @Nullable
    private String closing;
    private int closeAge = WINDOW_TICKS;
    private final float[] iconLift = new float[8];
    private int pressed = -1;
    private int pressAge;
    /** Whether it was off: the screen lights up from a line, like an old monitor. */
    private boolean fromOff = true;
    /** Ticks (with the partial tick) as this frame draws. */
    private float time;

    public ComputerScreen(BlockPos pos, CompoundTag data) {
        super(Component.translatable("block.otherside.computer"));
        this.pos = pos;
        this.data = data;
        this.system = ComputerSystem.byId(data.getString("System"));
        if (data.getBoolean("WasOn")) {
            // it was on already: straight to the desktop, Saf there already (she only greets someone new)
            this.age = BOOT_TICKS;
            this.safShown = 15;
            this.greeted = data.getBoolean("Met");
            this.fromOff = false;
        }
    }

    /** A computer's state came from the server: opens its system, or updates the one open. */
    public static void receive(Computers.State state) {
        Minecraft mc = Minecraft.getInstance();
        if (state.open()) {
            mc.setScreen(new ComputerScreen(state.pos(), state.data()));
        } else if (current != null && current.pos.equals(state.pos()) && mc.screen == current) {
            current.update(state.data());
        }
    }

    /** Development aid ({@code ComputerDemo}): opens an app (filling it in a little), or has Saf say a line ({@code line:<id>}) at once. */
    public static void demo(String what) {
        if (current == null) {
            return;
        }
        if (what.startsWith("line:")) {
            current.say(what.substring(5));
            current.lineAge = 1000;
            return;
        }
        if (what.startsWith("wallpaper:")) {
            int index = Integer.parseInt(what.substring(10));
            current.data.putInt("Wallpaper", index);
            CompoundTag args = new CompoundTag();
            args.putInt("Index", index);
            current.send("wallpaper", args);
            return;
        }
        if ("close".equals(what)) {
            current.open(null);
            return;
        }
        if ("off".equals(what)) {
            current.send("off");
            return;
        }
        current.line = null;
        current.open(what);
        current.line = null;
        if ("notes".equals(what)) {
            current.noteIndex = 0;
            current.fillNote();
        } else if ("gps".equals(what)) {
            current.pointIndex = 2;
            current.zoom = 2;
            current.drawMap();
            if (current.pointName != null) {
                current.pointName.setValue("Portal do Nether");
                current.here();
            }
        } else if ("chat".equals(what) && current.chatInput != null) {
            current.chatInput.setValue("Vou levar o bolo!");
        }
    }

    private boolean saf() {
        return this.system == ComputerSystem.SAF;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("computer.otherside." + key, args);
    }

    private void send(String kind, CompoundTag args) {
        PacketDistributor.sendToServer(new Computers.Action(this.pos, kind, args));
    }

    private void send(String kind) {
        this.send(kind, new CompoundTag());
    }

    private void update(CompoundTag next) {
        int before = this.data.getList("Chat", Tag.TAG_COMPOUND).size();
        int notesBefore = this.data.getList("Notes", Tag.TAG_COMPOUND).size();
        this.data = next;
        if (!next.getBoolean("On") && this.shutdown < 0) {
            this.shutdown = 0;
            this.say("shutdown");
            return;
        }
        if (this.saf() && next.getList("Chat", Tag.TAG_COMPOUND).size() > before && before > 0 && !"chat".equals(this.app)) {
            this.say("new_message");
        }
        if (this.newNote && next.getList("Notes", Tag.TAG_COMPOUND).size() > notesBefore) {
            this.noteIndex = next.getList("Notes", Tag.TAG_COMPOUND).size() - 1;
            this.newNote = false;
        }
        if (this.saf() && next.getInt("Energy") < ComputerBlockEntity.CAPACITY / 10 && this.age % 600 == 0) {
            this.say("low_energy");
        }
    }

    // ------------------------------------------------------------------
    // Layout and widgets
    // ------------------------------------------------------------------

    @Override
    protected void init() {
        current = this;
        this.mw = Math.min(this.width - 16, 470);
        this.mh = Math.min(this.height - 12, 290);
        this.mx = (this.width - this.mw) / 2;
        this.my = (this.height - this.mh) / 2;
        this.dx = this.mx + 7;
        this.dy = this.my + 7;
        this.dw = this.mw - 14;
        this.dh = this.mh - 14;
        this.taskbarY = this.dy + this.dh - TASKBAR;
        this.wx = this.dx + ICONS_W;
        this.wy = this.dy + 5;
        this.ww = this.dw - ICONS_W - 5 - (this.saf() ? SAF_W + 2 : 0);
        this.wh = this.taskbarY - 5 - this.wy;
        this.rebuild();
    }

    private void rebuild() {
        String title = this.noteTitle != null ? this.noteTitle.getValue() : "";
        String text = this.noteText != null ? this.noteText.getValue() : "";
        this.clearWidgets();
        this.noteTitle = null;
        this.noteText = null;
        this.chatInput = null;
        this.pointName = this.pointX = this.pointY = this.pointZ = null;
        this.rename = null;
        if (this.app == null || this.age < BOOT_TICKS || this.shutdown >= 0) {
            return;
        }
        int x = this.wx + 4, y = this.wy + 16, w = this.ww - 8, bottom = this.wy + this.wh - 4;
        switch (this.app) {
            case "notes" -> {
                int list = Math.min(80, w / 3);
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("notes.new"), b -> {
                    this.noteIndex = -1;
                    this.fillNote();
                }).bounds(x, bottom - 14, list, 14).build());
                int ex = x + list + 4, ew = w - list - 4;
                this.noteTitle = new EditBox(this.font, ex, y, ew, 14, tr("notes.title"));
                this.noteTitle.setMaxLength(ComputerBlockEntity.MAX_TITLE);
                this.noteTitle.setHint(tr("notes.title"));
                this.addRenderableWidget(this.noteTitle);
                // room under it for its character count
                this.noteText = new MultiLineEditBox(this.font, ex, y + 18, ew, bottom - 30 - (y + 18), tr("notes.placeholder"), tr("notes.text"));
                this.noteText.setCharacterLimit(ComputerBlockEntity.MAX_TEXT);
                this.addRenderableWidget(this.noteText);
                int half = (ew - 4) / 2;
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("notes.save"), b -> this.saveNote()).bounds(ex, bottom - 14, half, 14).build());
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("notes.delete"), b -> this.deleteNote()).bounds(ex + half + 4, bottom - 14, half, 14).build());
                this.noteTitle.setValue(title);
                this.noteText.setValue(text);
            }
            case "chat" -> {
                if (!this.data.getBoolean("Router")) {
                    return;
                }
                int buttons = 44;
                this.chatInput = new EditBox(this.font, x, bottom - 14, w - buttons * 2 - 8, 14, tr("chat.input"));
                this.chatInput.setMaxLength(com.marco.otherside.computer.WifiNetwork.MAX_MESSAGE);
                this.chatInput.setHint(tr("chat.input"));
                this.addRenderableWidget(this.chatInput);
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("chat.send"), b -> this.sendChat()).bounds(x + w - buttons * 2 - 4, bottom - 14, buttons, 14).build());
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("chat.coords"), b -> this.send("chat_coords"))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(tr("chat.coords_hint"))).bounds(x + w - buttons, bottom - 14, buttons, 14).build());
            }
            case "gps" -> {
                if (!this.data.getBoolean("Tracker")) {
                    return;
                }
                int size = this.mapSize();
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(Component.literal("+"), b -> this.zoom(-1)).bounds(x + size - 26, y + 2, 12, 12).build());
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(Component.literal("-"), b -> this.zoom(1)).bounds(x + size - 13, y + 2, 12, 12).build());
                int px = x + size + 6, pw = w - size - 6;
                int third = (pw - 8) / 3;
                int row3 = bottom - 14, row2 = row3 - 17, row1 = row2 - 17;
                this.pointName = new EditBox(this.font, px, row1, pw, 14, tr("gps.name"));
                this.pointName.setMaxLength(ComputerBlockEntity.MAX_TITLE);
                this.pointName.setHint(tr("gps.name"));
                this.addRenderableWidget(this.pointName);
                int cw = (pw - 30 - 6) / 3;
                this.pointX = this.coordBox(px, row2, cw, "X");
                this.pointY = this.coordBox(px + cw + 2, row2, cw, "Y");
                this.pointZ = this.coordBox(px + (cw + 2) * 2, row2, cw, "Z");
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("gps.here"), b -> this.here()).bounds(px + pw - 28, row2, 28, 14).build());
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("gps.add"), b -> this.addPoint()).bounds(px, row3, third, 14).build());
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("gps.follow"), b -> this.follow()).bounds(px + third + 4, row3, third, 14).build());
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("gps.delete"), b -> this.deletePoint()).bounds(px + (third + 4) * 2, row3, pw - (third + 4) * 2, 14).build());
            }
            case "info" -> {
                this.rename = new EditBox(this.font, x + 50, y, w - 50 - 70, 14, tr("info.name"));
                this.rename.setMaxLength(ComputerBlockEntity.MAX_NAME);
                this.rename.setValue(this.data.getString("Name"));
                this.addRenderableWidget(this.rename);
                this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(tr("info.rename"), b -> {
                    CompoundTag args = new CompoundTag();
                    args.putString("Name", this.rename.getValue());
                    this.send("rename", args);
                    this.say("saved");
                }).bounds(x + w - 66, y, 66, 14).build());
            }
            default -> {
            }
        }
    }

    private EditBox coordBox(int x, int y, int w, String hint) {
        EditBox box = new EditBox(this.font, x, y, w, 14, Component.literal(hint));
        box.setMaxLength(9);
        box.setHint(Component.literal(hint));
        box.setFilter(s -> s.isEmpty() || s.equals("-") || s.matches("-?\\d{0,8}"));
        return this.addRenderableWidget(box);
    }

    private void open(@Nullable String next) {
        if (next == null && this.app != null) {
            this.closing = this.app;
            this.closeAge = 0;
        } else if (next != null) {
            this.windowAge = 0;
        }
        this.app = next;
        this.noteIndex = -1;
        this.pointIndex = -1;
        if (this.noteTitle != null) {
            this.noteTitle.setValue("");
        }
        if (this.noteText != null) {
            this.noteText.setValue("");
        }
        this.mapAge = -1;
        this.rebuild();
        if (next != null) {
            this.click();
        }
        if (next != null && this.saf() && (this.line == null || this.line.options().isEmpty())) {
            switch (next) {
                case "chat" -> this.say(this.data.getBoolean("Router") ? "open_chat" : "no_router");
                case "gps" -> this.say(this.data.getBoolean("Tracker") ? "open_gps" : "no_tracker");
                default -> this.say("open_" + next);
            }
        }
    }

    private void click() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.25F));
    }

    // ------------------------------------------------------------------
    // Saf
    // ------------------------------------------------------------------

    private void say(String id) {
        if (!this.saf()) {
            return;
        }
        SafPc.Line next = SafPc.LINES.get(id);
        if (next == null) {
            return;
        }
        this.line = next;
        this.lineAge = 0;
        SafVoice.play(SafVoice.PC, id);
        this.remarkLeft = next.options().isEmpty() ? 80 + this.text(next).getString().length() : -1;
    }

    private Component text(SafPc.Line line) {
        return Component.translatable(SafPc.textKey(line.id()));
    }

    /** How much of her line is typed out. */
    private int typed(SafPc.Line line) {
        return Math.min(this.text(line).getString().length(), (int) (this.lineAge * 1.6F));
    }

    private boolean typing() {
        return this.line != null && this.typed(this.line) < this.text(this.line).getString().length();
    }

    @Override
    public void tick() {
        this.age++;
        this.windowAge++;
        this.closeAge++;
        this.pressAge++;
        if (this.age == BOOT_TICKS) {
            this.rebuild();
            if (this.saf()) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 1.8F, 0.4F));
            }
        }
        if (this.shutdown >= 0 && ++this.shutdown > 30) {
            this.onClose();
            return;
        }
        if (this.saf() && this.age > BOOT_TICKS) {
            this.safShown = Math.min(15, this.safShown + 1);
            if (this.safShown == 15 && !this.greeted) {
                this.greeted = true;
                this.say(this.data.getBoolean("Met") ? SafPc.HELLO_AGAIN : SafPc.HELLO);
                if (!this.data.getBoolean("Met")) {
                    this.send("met");
                }
            }
        }
        if (this.line != null) {
            int before = this.typed(this.line);
            this.lineAge++;
            int after = this.typed(this.line);
            if (after > before && after % 3 == 0 && !SafVoice.speaking()) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), 1.7F + this.line.face().ordinal() % 4 * 0.05F, 0.12F));
            }
            if (!this.typing() && !SafVoice.speaking() && this.remarkLeft > 0 && --this.remarkLeft == 0) {
                this.line = null;
            }
        }
        if (++this.refresh >= 40 && this.shutdown < 0) {
            this.refresh = 0;
            this.send("refresh");
        }
        if ("gps".equals(this.app) && (this.mapAge < 0 || ++this.mapAge > 40)) {
            this.drawMap();
        }
    }

    // ------------------------------------------------------------------
    // The apps' doings
    // ------------------------------------------------------------------

    private ListTag notes() {
        return this.data.getList("Notes", Tag.TAG_COMPOUND);
    }

    private void fillNote() {
        if (this.noteTitle == null || this.noteText == null) {
            return;
        }
        ListTag notes = this.notes();
        if (this.noteIndex >= 0 && this.noteIndex < notes.size()) {
            this.noteTitle.setValue(notes.getCompound(this.noteIndex).getString("Title"));
            this.noteText.setValue(notes.getCompound(this.noteIndex).getString("Text"));
        } else {
            this.noteTitle.setValue("");
            this.noteText.setValue("");
        }
    }

    private void saveNote() {
        if (this.noteTitle == null || this.noteText == null) {
            return;
        }
        CompoundTag args = new CompoundTag();
        args.putInt("Index", this.noteIndex);
        String title = this.noteTitle.getValue().isBlank() ? tr("notes.untitled").getString() : this.noteTitle.getValue();
        args.putString("Title", title);
        args.putString("Text", this.noteText.getValue());
        this.newNote = this.noteIndex < 0;
        this.send("note_save", args);
        this.say("saved");
    }

    private void deleteNote() {
        if (this.noteIndex < 0) {
            return;
        }
        CompoundTag args = new CompoundTag();
        args.putInt("Index", this.noteIndex);
        this.send("note_delete", args);
        this.noteIndex = -1;
        this.fillNote();
        this.say("deleted");
    }

    private void sendChat() {
        if (this.chatInput == null || this.chatInput.getValue().isBlank()) {
            return;
        }
        CompoundTag args = new CompoundTag();
        args.putString("Text", this.chatInput.getValue());
        this.send("chat", args);
        this.chatInput.setValue("");
    }

    private void here() {
        if (this.pointX == null || this.minecraft.player == null) {
            return;
        }
        this.pointX.setValue(String.valueOf(this.minecraft.player.getBlockX()));
        this.pointY.setValue(String.valueOf(this.minecraft.player.getBlockY()));
        this.pointZ.setValue(String.valueOf(this.minecraft.player.getBlockZ()));
    }

    private void addPoint() {
        if (this.pointX == null) {
            return;
        }
        try {
            CompoundTag args = new CompoundTag();
            args.putString("Name", this.pointName.getValue());
            args.putInt("X", Integer.parseInt(this.pointX.getValue()));
            args.putInt("Y", this.pointY.getValue().isEmpty() ? 64 : Integer.parseInt(this.pointY.getValue()));
            args.putInt("Z", Integer.parseInt(this.pointZ.getValue()));
            this.send("point_add", args);
            this.pointName.setValue("");
            this.say("saved");
        } catch (NumberFormatException e) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F, 0.4F));
        }
    }

    private void savePoint(String name, int x, int y, int z) {
        CompoundTag args = new CompoundTag();
        args.putString("Name", name);
        args.putInt("X", x);
        args.putInt("Y", y);
        args.putInt("Z", z);
        this.send("point_add", args);
        this.say("saved");
    }

    /** How far the GPS reaches (from the tracker found). */
    private int range() {
        return this.data.contains("Range") ? this.data.getInt("Range") : ComputerBlockEntity.GPS_RANGE;
    }

    private void follow() {
        ListTag points = this.data.getList("Points", Tag.TAG_COMPOUND);
        if (this.pointIndex < 0 || this.pointIndex >= points.size()) {
            return;
        }
        CompoundTag point = points.getCompound(this.pointIndex);
        BlockPos tracker = BlockPos.of(this.data.getLong("TrackerPos"));
        if (!ComputerBlockEntity.inRange(tracker, this.range(), point.getInt("X"), point.getInt("Z"))) {
            this.say("too_far");
            return;
        }
        if (point.getString("Name").equals(this.data.getString("Target"))) {
            this.send("unfollow");
            return;
        }
        CompoundTag args = new CompoundTag();
        args.putInt("Index", this.pointIndex);
        this.send("follow", args);
        this.say("following");
    }

    private void deletePoint() {
        if (this.pointIndex < 0) {
            return;
        }
        CompoundTag args = new CompoundTag();
        args.putInt("Index", this.pointIndex);
        this.send("point_delete", args);
        this.pointIndex = -1;
        this.say("deleted");
    }

    private void zoom(int by) {
        this.zoom = Mth.clamp(this.zoom + by, 0, 7);
        this.mapAge = -1;
        this.click();
    }

    private int mapSize() {
        return Math.max(60, Math.min(this.wh - 20 - 12, this.ww - 8 - 120));
    }

    /** The map round the player, from the world loaded around them (blocks a pixel: 2^zoom). */
    private void drawMap() {
        this.mapAge = 0;
        Level level = this.minecraft.level;
        if (level == null || this.minecraft.player == null) {
            return;
        }
        if (this.map == null) {
            this.map = new DynamicTexture(MAP, MAP, true);
            this.minecraft.getTextureManager().register(MAP_ID, this.map);
        }
        NativeImage pixels = this.map.getPixels();
        if (pixels == null) {
            return;
        }
        int scale = 1 << this.zoom;
        this.mapX = this.minecraft.player.getBlockX();
        this.mapZ = this.minecraft.player.getBlockZ();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int px = 0; px < MAP; px++) {
            int x = this.mapX + (px - MAP / 2) * scale;
            int north = Integer.MIN_VALUE;
            for (int pz = 0; pz < MAP; pz++) {
                int z = this.mapZ + (pz - MAP / 2) * scale;
                int color = 0xFF1E1A16;
                if (level.hasChunk(x >> 4, z >> 4)) {
                    int h = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    at.set(x, h - 1, z);
                    BlockState state = level.getBlockState(at);
                    MapColor mapColor = state.getMapColor(level, at);
                    MapColor.Brightness light = north == Integer.MIN_VALUE || h == north ? MapColor.Brightness.NORMAL
                            : h > north ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
                    color = mapColor == MapColor.NONE ? 0xFF2A2A2A : mapColor.calculateRGBColor(light);
                    north = h;
                } else {
                    north = Integer.MIN_VALUE;
                }
                pixels.setPixelRGBA(px, pz, color);
            }
        }
        this.map.upload();
    }

    @Override
    public void removed() {
        current = null;
        SafVoice.stop();
        this.send("close");
        if (this.map != null) {
            this.minecraft.getTextureManager().release(MAP_ID);
            this.map = null;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.age < BOOT_TICKS || this.shutdown >= 0) {
            return true;
        }
        // Saf's bubble first: it lies over the window
        if (this.line != null && inside(this.bubbleBox, mouseX, mouseY)) {
            if (this.typing()) {
                this.lineAge = 1000;
                SafVoice.stop();
                return true;
            }
            for (int i = 0; i < this.optionBoxes.size(); i++) {
                if (inside(this.optionBoxes.get(i), mouseX, mouseY)) {
                    this.click();
                    String next = this.line.options().get(i).next();
                    if (next == null) {
                        this.line = null;
                        SafVoice.stop();
                    } else {
                        this.say(next);
                    }
                    return true;
                }
            }
            if (this.line.options().isEmpty()) {
                this.line = null;
                SafVoice.stop();
            }
            return true;
        }
        if (this.saf() && mouseX >= this.safX() + 16 && mouseX < this.safX() + SAF_W - 16 && mouseY >= this.safY() + 4 && mouseY < this.taskbarY) {
            // poked her
            if (this.line == null || this.line.options().isEmpty()) {
                this.pokes++;
                this.say(this.pokes % 7 == 0 ? "kiss" : "poke" + (1 + this.minecraft.level.random.nextInt(SafPc.POKES)));
            }
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        // the desktop's icons
        String[] icons = this.icons();
        for (int i = 0; i < icons.length; i++) {
            int ix = this.dx + 4, iy = this.dy + 6 + i * this.iconGap();
            if (mouseX >= ix && mouseX < ix + ICONS_W - 8 && mouseY >= iy && mouseY < iy + 32) {
                this.pressed = i;
                this.pressAge = 0;
                this.icon(icons[i]);
                return true;
            }
        }
        // the start button: Saf (or the system's details)
        if (mouseX >= this.dx + 2 && mouseX < this.dx + 40 && mouseY >= this.taskbarY + 2 && mouseY < this.taskbarY + TASKBAR - 2) {
            this.icon(this.saf() ? "saf" : "info");
            return true;
        }
        if (this.app != null) {
            // the window's close box
            if (mouseX >= this.wx + this.ww - 12 && mouseX < this.wx + this.ww - 2 && mouseY >= this.wy + 1 && mouseY < this.wy + 11) {
                this.open(null);
                return true;
            }
            for (int[] row : this.rows) {
                if (inside(row, mouseX, mouseY)) {
                    this.click();
                    if ("notes".equals(this.app)) {
                        this.noteIndex = row[4];
                        this.fillNote();
                    } else {
                        this.pointIndex = row[4];
                    }
                    return true;
                }
            }
            for (int[] box : this.wallBoxes) {
                if (inside(box, mouseX, mouseY)) {
                    this.click();
                    this.data.putInt("Wallpaper", box[4]);
                    CompoundTag args = new CompoundTag();
                    args.putInt("Index", box[4]);
                    this.send("wallpaper", args);
                    this.say("wallpaper");
                    return true;
                }
            }
            ListTag chat = this.data.getList("Chat", Tag.TAG_COMPOUND);
            for (int[] link : this.chatLinks) {
                if (inside(link, mouseX, mouseY) && link[4] < chat.size()) {
                    CompoundTag message = chat.getCompound(link[4]);
                    int[] c = message.getIntArray("Coords");
                    this.savePoint(message.getString("Player"), c[0], c[1], c[2]);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean inside(int[] box, double x, double y) {
        return x >= box[0] && x < box[0] + box[2] && y >= box[1] && y < box[1] + box[3];
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 257 && this.chatInput != null && this.chatInput.isFocused()) {
            this.sendChat();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Room for each desktop icon (less when the screen is short, so the last one clears the taskbar). */
    private int iconGap() {
        return Math.min(36, (this.taskbarY - this.dy - 6) / this.icons().length);
    }

    private String[] icons() {
        return this.saf() ? new String[]{"saf", "notes", "chat", "gps", "info", "off"} : new String[]{"notes", "info", "off"};
    }

    private void icon(String icon) {
        switch (icon) {
            case "saf" -> {
                this.click();
                this.say(SafPc.MENU);
            }
            case "off" -> {
                this.click();
                this.send("off");
            }
            default -> this.open(icon.equals(this.app) ? null : icon);
        }
    }

    // ------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------

    private int safX() {
        return this.dx + this.dw - SAF_W - 2;
    }

    private int safY() {
        float t = this.safShown / 15.0F;
        float ease = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        return this.taskbarY - SAF_H + (int) ((1.0F - ease) * (SAF_H + 4));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.time = this.age + partialTick;
        g.fill(0, 0, this.width, this.height, 0xC0080808);
        this.drawMonitor(g);
        if (this.age < BOOT_TICKS) {
            this.drawBoot(g, partialTick);
            return;
        }
        this.drawDesktop(g, mouseX, mouseY, partialTick);
        if (this.app != null && this.shutdown < 0) {
            g.pose().pushPose();
            this.windowPop(g, partialTick);
            this.drawWindow(g, mouseX, mouseY);
            g.pose().popPose();
        } else if (this.closing != null && this.closeAge < WINDOW_TICKS) {
            this.drawClosing(g, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        // the window's widgets pop open with it
        g.pose().pushPose();
        this.windowPop(g, partialTick);
        for (net.minecraft.client.gui.components.Renderable widget : this.renderables) {
            widget.render(g, mouseX, mouseY, partialTick);
        }
        g.pose().popPose();
        if (this.age >= BOOT_TICKS) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 300.0F);
            if (this.saf()) {
                this.drawSaf(g, mouseX, mouseY, partialTick);
            }
            this.drawTaskbar(g, mouseX, mouseY);
            if (this.shutdown >= 0) {
                this.drawShutdown(g, partialTick);
            }
            g.pose().popPose();
        }
    }

    private static float easeOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }

    /** Ease-out with a small overshoot (a pop that settles). */
    private static float backOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        float p = x - 1.0F;
        return 1.0F + 2.70158F * p * p * p + 1.70158F * p * p;
    }

    /** The window growing from a little smaller as it opens. */
    private void windowPop(GuiGraphics g, float partialTick) {
        if (this.windowAge >= WINDOW_TICKS || this.app == null) {
            return;
        }
        float k = backOut((this.windowAge + partialTick) / WINDOW_TICKS);
        float scale = 0.8F + 0.2F * k;
        float cx = this.wx + this.ww / 2.0F, cy = this.wy + this.wh / 2.0F;
        g.pose().translate(cx, cy + (1.0F - k) * 12.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-cx, -cy, 0.0F);
    }

    /** A closed window shrinking down into the taskbar, fading. */
    private void drawClosing(GuiGraphics g, float partialTick) {
        float k = easeOut((this.closeAge + partialTick) / WINDOW_TICKS);
        int alpha = (int) (220 * (1.0F - k));
        float scale = 1.0F - 0.6F * k;
        float cx = this.wx + this.ww / 2.0F, cy = Mth.lerp(k, this.wy + this.wh / 2.0F, this.taskbarY);
        int w = (int) (this.ww * scale), h = (int) (this.wh * scale);
        int x = (int) (cx - w / 2.0F), y = (int) (cy - h / 2.0F);
        g.fill(x, y, x + w, y + h, (alpha << 24) | 0xEDEDED);
        g.fill(x, y, x + w, y + Math.max(2, (int) (12 * scale)), (alpha << 24) | (this.saf() ? 0x4E9F2C : 0x174088));
    }

    /** Switching off: "shutting down", then the picture squeezed to a line and a dot, like an old monitor. */
    private void drawShutdown(GuiGraphics g, float partialTick) {
        float s = this.shutdown + partialTick;
        int x0 = this.dx, y0 = this.dy, x1 = this.dx + this.dw, y1 = this.dy + this.dh;
        int cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
        if (s < 14.0F) {
            int alpha = (int) Math.min(200, s * 16);
            g.fill(x0, y0, x1, y1, alpha << 24);
            String dots = ".".repeat(1 + (int) (s / 4) % 3);
            g.drawCenteredString(this.font, tr("shutting_down").getString().replace("...", "") + dots, cx, cy - 4, 0xFFAAAAAA);
            return;
        }
        float k = easeOut((s - 14.0F) / 10.0F);
        int half = Math.max(1, (int) ((y1 - y0) / 2.0F * (1.0F - k)));
        int width = (x1 - x0) / 2;
        if (s > 24.0F) {
            width = Math.max(1, (int) (width * (1.0F - easeOut((s - 24.0F) / 5.0F))));
            half = 1;
        }
        g.fill(x0, y0, x1, y1, 0xFF000000);
        int glow = (int) (255 * Math.min(1.0F, k * 1.4F));
        g.fill(cx - width, cy - half, cx + width, cy + half, (glow << 24) | 0xE8F4FF);
        if (s > 24.0F && s < 30.0F) {
            g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFFFFFF);
        }
    }

    private void drawMonitor(GuiGraphics g) {
        // the beige bezel, a little shading, the power light
        g.fill(this.mx - 2, this.my - 2, this.mx + this.mw + 2, this.my + this.mh + 2, 0x80000000);
        g.fill(this.mx, this.my, this.mx + this.mw, this.my + this.mh, 0xFFD6CCB2);
        g.fill(this.mx, this.my, this.mx + this.mw, this.my + 1, 0xFFEDE6D2);
        g.fill(this.mx, this.my + this.mh - 1, this.mx + this.mw, this.my + this.mh, 0xFFA89C80);
        g.fill(this.dx - 2, this.dy - 2, this.dx + this.dw + 2, this.dy + this.dh + 2, 0xFF5C5544);
        g.fill(this.dx - 1, this.dy - 1, this.dx + this.dw + 1, this.dy + this.dh + 1, 0xFF0A0A0A);
        int light = this.shutdown >= 0 ? 0xFF553311 : this.saf() ? 0xFF55FF66 : 0xFF66AAFF;
        g.fill(this.mx + this.mw - 12, this.my + this.mh - 5, this.mx + this.mw - 8, this.my + this.mh - 3, light);
    }

    private void drawBoot(GuiGraphics g, float partialTick) {
        g.fill(this.dx, this.dy, this.dx + this.dw, this.dy + this.dh, 0xFF000000);
        float t = (this.age + partialTick) / BOOT_TICKS;
        int cx = this.dx + this.dw / 2, cy = this.dy + this.dh / 2;
        if (this.saf()) {
            // her logo popping in and glowing: a little green screen with a face (blinking), her name, a loading bar
            float pop = backOut((this.age + partialTick - 6.0F) / 8.0F);
            g.pose().pushPose();
            g.pose().translate(cx, cy - 24, 0.0F);
            g.pose().scale(pop, pop, 1.0F);
            int glow = (int) (40 + 40 * Mth.sin((this.age + partialTick) * 0.4F));
            g.fill(-19, -15, 19, 15, (glow << 24) | 0x7BE34A);
            g.fill(-14, -10, 14, 10, 0xFF7BE34A);
            g.renderOutline(-15, -11, 30, 22, 0xFF3D3D3D);
            int eye = this.age % 20 < 2 ? 1 : 4;
            g.fill(-8, -4, -5, -4 + eye, 0xFF1C3A0E);
            g.fill(5, -4, 8, -4 + eye, 0xFF1C3A0E);
            g.fill(-4, 4, 4, 5, 0xFF1C3A0E);
            g.pose().popPose();
            g.drawCenteredString(this.font, tr("boot.saf"), cx, cy - 6, 0xFF7BE34A);
            g.fill(cx - 50, cy + 10, cx + 50, cy + 14, 0xFF143010);
            int filled = (int) (100 * Math.min(1.0F, t * 1.1F));
            g.fill(cx - 50, cy + 10, cx - 50 + filled, cy + 14, 0xFF7BE34A);
            int shine = (int) ((this.age + partialTick) * 6.0F) % 120 - 10;
            if (shine < filled) {
                g.fill(cx - 50 + Math.max(0, shine), cy + 10, cx - 50 + Math.min(filled, shine + 10), cy + 14, 0x80FFFFFF);
            }
        } else {
            String[] lines = {"BIOS v1.0  -  OtherSide Computers", tr("boot.memory").getString(), tr("boot.processor").getString(),
                    tr("boot.starting").getString()};
            int shown = Math.min(lines.length, (int) (t * 5.0F));
            for (int i = 0; i < shown; i++) {
                g.drawString(this.font, lines[i], this.dx + 8, this.dy + 8 + i * 11, 0xFFC0C0C0, false);
            }
            if ((this.age / 6) % 2 == 0) {
                g.fill(this.dx + 8, this.dy + 9 + shown * 11, this.dx + 14, this.dy + 17 + shown * 11, 0xFFC0C0C0);
            }
        }
        if (this.fromOff && this.age < 8) {
            // lighting up from a bright line in the middle
            float k = easeOut((this.age + partialTick) / 8.0F);
            int half = Math.max(1, (int) (this.dh / 2.0F * k));
            int x0 = this.dx, x1 = this.dx + this.dw, y0 = this.dy, y1 = this.dy + this.dh;
            g.fill(x0, y0, x1, Math.max(y0, cy - half), 0xFF000000);
            g.fill(x0, Math.min(y1, cy + half), x1, y1, 0xFF000000);
            g.fill(x0, cy - half, x1, cy + half, ((int) (200 * (1.0F - k)) << 24) | 0xE8F4FF);
        }
    }

    private int wallpaper() {
        return this.data.getInt("Wallpaper");
    }

    /** Where the wallpaper's middle motif goes: the middle of the free desktop. */
    private int[] wallpaperMiddle() {
        int cx = this.saf() ? this.dx + (this.dw - SAF_W) / 2 + ICONS_W / 2 : this.dx + ICONS_W + (this.dw - ICONS_W) / 2;
        return new int[]{cx, this.dy + (this.taskbarY - this.dy) / 2};
    }

    private void drawDesktop(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x2 = this.dx + this.dw, y2 = this.taskbarY;
        int[] middle = this.wallpaperMiddle();
        Wallpapers.draw(g, this.wallpaper(), this.saf(), this.dx, this.dy, x2, y2, middle[0], middle[1], this.time);
        String[] icons = this.icons();
        for (int i = 0; i < icons.length; i++) {
            int ix = this.dx + 4, iy = this.dy + 6 + i * this.iconGap();
            boolean hover = mouseX >= ix && mouseX < ix + ICONS_W - 8 && mouseY >= iy && mouseY < iy + 32;
            // hovered icons lift a little; a clicked one squashes and springs back
            this.iconLift[i] = Mth.lerp(0.25F, this.iconLift[i], hover ? 1.0F : 0.0F);
            if (hover || icons[i].equals(this.app)) {
                int a = icons[i].equals(this.app) ? 0x40 : (int) (0x40 * this.iconLift[i]);
                g.fill(ix - 1, iy - 1, ix + ICONS_W - 7, iy + 33, a << 24 | 0xFFFFFF);
            }
            float squash = i == this.pressed && this.pressAge < 6 ? Mth.sin((this.pressAge + partialTick) / 6.0F * Mth.PI) * 0.25F : 0.0F;
            float bob = hover ? Mth.sin(this.time * 0.3F) * 0.6F : 0.0F;
            float icx = ix + (ICONS_W - 8) / 2.0F, icy = iy + 18.0F;
            g.pose().pushPose();
            g.pose().translate(icx, icy - this.iconLift[i] * 2.0F + bob, 0.0F);
            g.pose().scale(1.0F + squash * 0.6F, 1.0F - squash, 1.0F);
            g.pose().translate(-icx, -icy, 0.0F);
            this.drawIcon(g, icons[i], ix + (ICONS_W - 8) / 2 - 9, iy + 1);
            g.pose().popPose();
            Component label = tr("app." + icons[i]);
            g.pose().pushPose();
            g.pose().translate(ix + (ICONS_W - 8) / 2.0F, iy + 23, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawCenteredString(this.font, label, 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }
    }

    /** A desktop icon, 18x18 at ({@code x}, {@code y}). */
    private void drawIcon(GuiGraphics g, String icon, int x, int y) {
        switch (icon) {
            case "saf" -> {
                g.fill(x + 1, y + 2, x + 17, y + 14, 0xFF3D3D3D);
                g.fill(x + 2, y + 3, x + 16, y + 13, 0xFF7BE34A);
                g.fill(x + 5, y + 6, x + 7, y + 8, 0xFF1C3A0E);
                g.fill(x + 11, y + 6, x + 13, y + 8, 0xFF1C3A0E);
                g.fill(x + 7, y + 10, x + 11, y + 11, 0xFF1C3A0E);
                g.fill(x + 7, y + 14, x + 11, y + 17, 0xFF5BB534);
                g.fill(x, y, x + 6, y + 3, 0xFFEDE3F0);
                g.fill(x + 12, y, x + 18, y + 3, 0xFFEDE3F0);
            }
            case "notes" -> {
                g.fill(x + 3, y + 1, x + 15, y + 17, 0xFFF4F4F4);
                g.fill(x + 12, y + 1, x + 15, y + 4, 0xFFB8B8B8);
                for (int i = 0; i < 4; i++) {
                    g.fill(x + 5, y + 6 + i * 3, x + 13, y + 7 + i * 3, 0xFF6A8CC8);
                }
            }
            case "chat" -> {
                g.fill(x + 1, y + 2, x + 17, y + 12, 0xFF46C8FF);
                g.fill(x + 4, y + 12, x + 7, y + 15, 0xFF46C8FF);
                g.fill(x + 4, y + 5, x + 14, y + 6, 0xFFFFFFFF);
                g.fill(x + 4, y + 8, x + 11, y + 9, 0xFFFFFFFF);
            }
            case "gps" -> {
                g.fill(x + 1, y + 3, x + 17, y + 16, 0xFF5E9A4A);
                g.fill(x + 1, y + 10, x + 9, y + 16, 0xFF3F6FB0);
                g.fill(x + 10, y + 1, x + 15, y + 6, 0xFFE03A3A);
                g.fill(x + 12, y + 6, x + 13, y + 10, 0xFFE03A3A);
                g.fill(x + 11, y + 2, x + 13, y + 4, 0xFFFFFFFF);
            }
            case "info" -> {
                g.fill(x + 2, y + 2, x + 16, y + 12, 0xFFD6CCB2);
                g.fill(x + 3, y + 3, x + 15, y + 11, 0xFF2F6C9E);
                g.fill(x + 6, y + 12, x + 12, y + 14, 0xFFA89C80);
                g.fill(x + 4, y + 14, x + 14, y + 16, 0xFFD6CCB2);
            }
            case "off" -> {
                g.fill(x + 3, y + 3, x + 15, y + 15, 0xFFC83A3A);
                g.fill(x + 5, y + 5, x + 13, y + 13, 0xFF7A1E1E);
                g.fill(x + 8, y + 2, x + 10, y + 9, 0xFFFFFFFF);
            }
            default -> {
            }
        }
    }

    private void drawTaskbar(GuiGraphics g, int mouseX, int mouseY) {
        int y = this.taskbarY, x2 = this.dx + this.dw;
        g.fill(this.dx, y, x2, y + TASKBAR, this.saf() ? 0xFF0B1A0E : 0xFFC0C0C0);
        g.fill(this.dx, y, x2, y + 1, this.saf() ? 0xFF7BE34A : 0xFFFFFFFF);
        // the start button
        boolean hover = mouseX >= this.dx + 2 && mouseX < this.dx + 40 && mouseY >= y + 2 && mouseY < y + TASKBAR - 2;
        g.fill(this.dx + 2, y + 3, this.dx + 40, y + TASKBAR - 2, this.saf() ? hover ? 0xFF5BB534 : 0xFF3E8A24 : hover ? 0xFFE0E0E0 : 0xFFD0D0D0);
        g.drawString(this.font, tr(this.saf() ? "start.saf" : "start.basic"), this.dx + 6, y + 5, this.saf() ? 0xFFFFFFFF : INK, false);
        if (this.app != null) {
            Component name = tr("app." + this.app);
            int full = this.font.width(name) + 12;
            int tab = (int) (full * easeOut(this.windowAge / (float) WINDOW_TICKS));
            g.enableScissor(this.dx + 44, y + 3, this.dx + 44 + tab, y + TASKBAR - 2);
            g.fill(this.dx + 44, y + 3, this.dx + 44 + full, y + TASKBAR - 2, this.saf() ? 0xFF1E3A22 : 0xFFE8E8E8);
            g.drawString(this.font, name, this.dx + 50, y + 5, this.saf() ? 0xFFB8F0A8 : INK, false);
            g.disableScissor();
        }
        // the tray: Wi-Fi, energy, the clock
        int tx = x2 - 4;
        int text = this.saf() ? 0xFFB8F0A8 : INK;
        String clock = clock(this.minecraft.level);
        if ((this.age / 10) % 2 == 1) {
            clock = clock.replace(':', ' ');
        }
        tx -= this.font.width(clock);
        g.drawString(this.font, clock, tx, y + 5, text, false);
        int energy = this.data.getInt("Energy") * 100 / ComputerBlockEntity.CAPACITY;
        String battery = energy + "%";
        tx -= this.font.width(battery) + 14;
        g.fill(tx, y + 5, tx + 9, y + 11, 0xFF505050);
        g.fill(tx + 9, y + 7, tx + 10, y + 9, 0xFF505050);
        g.fill(tx + 1, y + 6, tx + 1 + Math.max(1, energy * 7 / 100), y + 10, energy < 15 ? 0xFFE04040 : 0xFF60D060);
        g.drawString(this.font, battery, tx + 12, y + 5, text, false);
        if (this.data.getBoolean("Router")) {
            tx -= 14;
            for (int i = 0; i < 3; i++) {
                g.fill(tx + i * 3, y + 11 - i * 2 - 2, tx + i * 3 + 2, y + 11, text);
            }
        }
    }

    private static String clock(@Nullable Level level) {
        long time = level == null ? 0L : Math.floorMod(level.getDayTime(), 24000L);
        int hours = (int) ((time / 1000L + 6L) % 24L);
        int minutes = (int) (time % 1000L * 60L / 1000L);
        return String.format("%02d:%02d", hours, minutes);
    }

    private void drawWindow(GuiGraphics g, int mouseX, int mouseY) {
        int x = this.wx, y = this.wy, w = this.ww, h = this.wh;
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x60000000);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF303030);
        g.fill(x, y, x + w, y + h, 0xFFEDEDED);
        if (this.saf()) {
            g.fillGradient(x, y, x + w, y + 12, 0xFF5BB534, 0xFF3E8A24);
        } else {
            g.fillGradient(x, y, x + w, y + 12, 0xFF1F4FA0, 0xFF0F2F70);
        }
        g.drawString(this.font, tr("app." + this.app), x + 4, y + 2, 0xFFFFFFFF, false);
        boolean hover = mouseX >= x + w - 12 && mouseX < x + w - 2 && mouseY >= y + 1 && mouseY < y + 11;
        g.fill(x + w - 12, y + 1, x + w - 2, y + 11, hover ? 0xFFE04040 : 0xFFC03030);
        g.drawString(this.font, "x", x + w - 9, y + 1, 0xFFFFFFFF, false);
        this.rows.clear();
        this.chatLinks.clear();
        int bx = x + 4, by = y + 16, bw = w - 8, bottom = y + h - 4;
        switch (this.app) {
            case "notes" -> this.drawNotes(g, bx, by, bw, bottom, mouseX, mouseY);
            case "chat" -> this.drawChat(g, bx, by, bw, bottom, mouseX, mouseY);
            case "gps" -> this.drawGps(g, bx, by, bw, bottom, mouseX, mouseY);
            case "info" -> this.drawInfo(g, bx, by, bw, mouseX, mouseY);
            default -> {
            }
        }
    }

    private void drawNotes(GuiGraphics g, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        int list = Math.min(80, w / 3);
        g.fill(x, y, x + list, bottom - 18, 0xFFFFFFFF);
        g.renderOutline(x, y, list, bottom - 18 - y, 0xFFB0B0B0);
        ListTag notes = this.notes();
        if (notes.isEmpty()) {
            g.drawWordWrap(this.font, tr("notes.empty"), x + 3, y + 3, list - 6, INK_DIM);
        }
        for (int i = 0; i < notes.size() && y + 2 + i * 11 + 10 < bottom - 18; i++) {
            int ry = y + 2 + i * 11;
            boolean hover = mouseX >= x && mouseX < x + list && mouseY >= ry && mouseY < ry + 11;
            if (i == this.noteIndex) {
                g.fill(x + 1, ry, x + list - 1, ry + 11, this.saf() ? 0xFFB8E8A8 : 0xFFB8C8F0);
            } else if (hover) {
                g.fill(x + 1, ry, x + list - 1, ry + 11, 0xFFE4E4E4);
            }
            String title = this.font.plainSubstrByWidth(notes.getCompound(i).getString("Title"), list - 6);
            g.drawString(this.font, title, x + 3, ry + 2, INK, false);
            this.rows.add(new int[]{x, ry, list, 11, i});
        }
    }

    private void drawChat(GuiGraphics g, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        if (!this.data.getBoolean("Router")) {
            g.drawCenteredString(this.font, tr("chat.no_router"), x + w / 2, y + 20, 0xFFC03030);
            g.drawWordWrap(this.font, tr("chat.no_router_hint"), x + 8, y + 36, w - 16, INK_DIM);
            return;
        }
        ListTag online = this.data.getList("Online", Tag.TAG_STRING);
        List<String> names = new ArrayList<>();
        for (Tag t : online) {
            names.add(t.getAsString());
        }
        String who = this.font.plainSubstrByWidth(tr("chat.online", online.size(), String.join(", ", names)).getString(), w);
        g.drawString(this.font, who, x, y, 0xFF3E8A24, false);
        int top = y + 11, area = bottom - 18;
        g.fill(x, top, x + w, area, 0xFFFFFFFF);
        g.renderOutline(x, top, w, area - top, 0xFFB0B0B0);
        ListTag chat = this.data.getList("Chat", Tag.TAG_COMPOUND);
        if (chat.isEmpty()) {
            g.drawCenteredString(this.font, tr("chat.empty"), x + w / 2, top + 8, INK_DIM);
        }
        // the newest at the bottom, going up as far as there is room
        int line = area - 3;
        for (int i = chat.size() - 1; i >= 0 && line > top + 10; i--) {
            CompoundTag message = chat.getCompound(i);
            boolean coords = message.contains("Coords");
            Component head = Component.literal(message.getString("Player") + "@" + message.getString("Computer") + ": ")
                    .withStyle(s -> s.withColor(0x2E7A1C).withBold(true));
            Component body;
            if (coords) {
                int[] c = message.getIntArray("Coords");
                body = tr("chat.at", c[0], c[1], c[2]);
            } else {
                body = Component.literal(message.getString("Text"));
            }
            int link = coords ? this.font.width(tr("chat.save")) + 10 : 6;
            List<FormattedCharSequence> lines = this.font.split(Component.empty().append(head).append(body), w - link);
            line -= lines.size() * 10;
            for (int l = 0; l < lines.size(); l++) {
                if (line + l * 10 > top + 1) {
                    g.drawString(this.font, lines.get(l), x + 3, line + l * 10, INK, false);
                }
            }
            if (coords && line > top + 1) {
                Component save = tr("chat.save");
                int lx = x + w - this.font.width(save) - 4;
                boolean hover = mouseX >= lx && mouseX < lx + this.font.width(save) && mouseY >= line && mouseY < line + 9;
                g.drawString(this.font, save, lx, line, hover ? 0xFF1A60D0 : 0xFF2F6CC8, false);
                if (hover) {
                    g.fill(lx, line + 9, lx + this.font.width(save), line + 10, 0xFF1A60D0);
                }
                this.chatLinks.add(new int[]{lx, line, this.font.width(save), 9, i});
            }
            line -= 2;
        }
    }

    private void drawGps(GuiGraphics g, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        if (!this.data.getBoolean("Tracker")) {
            g.drawCenteredString(this.font, tr("gps.no_tracker"), x + w / 2, y + 20, 0xFFC03030);
            g.drawWordWrap(this.font, tr("gps.no_tracker_hint"), x + 8, y + 36, w - 16, INK_DIM);
            return;
        }
        int size = this.mapSize();
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF303030);
        if (this.map != null) {
            RenderSystem.enableBlend();
            g.blit(MAP_ID, x, y, size, size, 0.0F, 0.0F, MAP, MAP, MAP, MAP);
        }
        float scale = (1 << this.zoom) * (float) MAP / size;
        int cx = x + size / 2, cy = y + size / 2;
        g.enableScissor(x, y, x + size, y + size);
        // the tracker's reach, when it fits
        BlockPos tracker = BlockPos.of(this.data.getLong("TrackerPos"));
        float radius = this.range() / scale;
        if (radius < size * 3) {
            float tx = cx + (tracker.getX() - this.mapX) / scale, tz = cy + (tracker.getZ() - this.mapZ) / scale;
            for (int i = 0; i < 180; i++) {
                double a = i * Math.PI / 90.0D;
                int px = (int) (tx + Math.cos(a) * radius), pz = (int) (tz + Math.sin(a) * radius);
                g.fill(px, pz, px + 1, pz + 1, 0xC04060FF);
            }
        }
        this.marker(g, x, y, size, (tracker.getX() - this.mapX) / scale, (tracker.getZ() - this.mapZ) / scale, 0xFF4060FF);
        ListTag points = this.data.getList("Points", Tag.TAG_COMPOUND);
        for (int i = 0; i < points.size(); i++) {
            CompoundTag p = points.getCompound(i);
            boolean target = p.getString("Name").equals(this.data.getString("Target"));
            this.marker(g, x, y, size, (p.getInt("X") - this.mapX) / scale, (p.getInt("Z") - this.mapZ) / scale,
                    target ? 0xFFFF3030 : i == this.pointIndex ? 0xFFFFE040 : 0xFFFFFFFF);
        }
        // you, at the middle, an arrow the way you face
        if (this.minecraft.player != null) {
            float yaw = this.minecraft.player.getYRot() * Mth.DEG_TO_RAD;
            g.pose().pushPose();
            g.pose().translate(cx + 0.5F, cy + 0.5F, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(yaw + (float) Math.PI));
            g.fill(-1, -4, 1, 3, 0xFFFFFFFF);
            g.fill(-3, -2, 3, -1, 0xFFFFFFFF);
            g.fill(-2, -3, 2, -2, 0xFFFFFFFF);
            g.pose().popPose();
        }
        g.disableScissor();
        String scaleText = tr("gps.scale", 1 << this.zoom).getString();
        g.drawString(this.font, scaleText, x, y + size + 3, INK_DIM, false);
        // the points
        int px = x + size + 6, pw = w - size - 6;
        g.drawString(this.font, tr("gps.range", this.range()), px, y, 0xFF3E8A24, false);
        int listTop = y + 11, listBottom = bottom - 14 - 17 - 17 - 3;
        g.fill(px, listTop, px + pw, listBottom, 0xFFFFFFFF);
        g.renderOutline(px, listTop, pw, listBottom - listTop, 0xFFB0B0B0);
        if (points.isEmpty()) {
            g.drawWordWrap(this.font, tr("gps.empty"), px + 3, listTop + 3, pw - 6, INK_DIM);
        }
        for (int i = 0; i < points.size() && listTop + 2 + i * 11 + 10 < listBottom; i++) {
            CompoundTag p = points.getCompound(i);
            int ry = listTop + 2 + i * 11;
            boolean hover = mouseX >= px && mouseX < px + pw && mouseY >= ry && mouseY < ry + 11;
            if (i == this.pointIndex) {
                g.fill(px + 1, ry, px + pw - 1, ry + 11, 0xFFB8E8A8);
            } else if (hover) {
                g.fill(px + 1, ry, px + pw - 1, ry + 11, 0xFFE4E4E4);
            }
            boolean target = p.getString("Name").equals(this.data.getString("Target"));
            String distance = "";
            if (this.minecraft.player != null) {
                double ddx = p.getInt("X") - this.minecraft.player.getX(), ddz = p.getInt("Z") - this.minecraft.player.getZ();
                distance = (int) Math.sqrt(ddx * ddx + ddz * ddz) + "m";
            }
            String name = (target ? "> " : "") + p.getString("Name");
            name = this.font.plainSubstrByWidth(name, pw - 8 - this.font.width(distance));
            g.drawString(this.font, name, px + 3, ry + 2, target ? 0xFFC02020 : INK, false);
            g.drawString(this.font, distance, px + pw - 3 - this.font.width(distance), ry + 2, INK_DIM, false);
            this.rows.add(new int[]{px, ry, pw, 11, i});
        }
    }

    /** A point on the map at ({@code ox}, {@code oz}) pixels from its middle; kept to the edge when off it. */
    private void marker(GuiGraphics g, int x, int y, int size, float ox, float oz, int color) {
        float half = size / 2.0F - 3.0F;
        boolean off = Math.abs(ox) > half || Math.abs(oz) > half;
        float f = off ? half / Math.max(Math.abs(ox), Math.abs(oz)) : 1.0F;
        int px = (int) (x + size / 2.0F + ox * f), pz = (int) (y + size / 2.0F + oz * f);
        int r = off ? 1 : 2;
        g.fill(px - r - 1, pz - r - 1, px + r + 1, pz + r + 1, 0xFF000000);
        g.fill(px - r, pz - r, px + r, pz + r, color);
    }

    private void drawInfo(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        g.drawString(this.font, tr("info.name"), x, y + 3, INK, false);
        int line = y + 22;
        Component systemName = tr("system." + this.system.id());
        g.drawString(this.font, tr("info.system", systemName), x, line, INK, false);
        line += 12;
        int energy = this.data.getInt("Energy");
        g.drawString(this.font, tr("info.energy", energy, ComputerBlockEntity.CAPACITY), x, line, INK, false);
        line += 11;
        g.fill(x, line, x + w, line + 6, 0xFF505050);
        g.fill(x + 1, line + 1, x + 1 + (w - 2) * energy / ComputerBlockEntity.CAPACITY, line + 5, energy < ComputerBlockEntity.CAPACITY / 10 ? 0xFFE04040 : 0xFF60D060);
        line += 10;
        g.drawString(this.font, tr("info.use", this.system.use * 20), x, line, INK, false);
        line += 12;
        g.drawString(this.font, tr("info.router", tr(this.data.getBoolean("Router") ? "info.yes" : "info.no")), x, line, INK, false);
        line += 12;
        g.drawString(this.font, tr("info.tracker", tr(this.data.getBoolean("Tracker") ? "info.yes" : "info.no")), x, line, INK, false);
        line += 12;
        g.drawString(this.font, tr("info.files", this.notes().size(), ComputerBlockEntity.MAX_NOTES), x, line, INK, false);
        line += 14;
        // the wallpapers, each a small moving preview: click one to put it on the desktop
        g.drawString(this.font, tr("info.wallpaper"), x, line, INK, false);
        line += 11;
        this.wallBoxes.clear();
        int count = Wallpapers.IDS.length;
        int tw = Math.min(54, (w - (count - 1) * 4) / count), th = tw * 5 / 8;
        int current = Math.floorMod(this.wallpaper(), count);
        for (int i = 0; i < count; i++) {
            int tx = x + i * (tw + 4);
            boolean hover = inside(new int[]{tx, line, tw, th}, mouseX, mouseY);
            g.fill(tx - 2, line - 2, tx + tw + 2, line + th + 2, i == current ? (this.saf() ? 0xFF3E8A24 : 0xFF1F4FA0) : hover ? 0xFF909090 : 0xFFC8C8C8);
            g.enableScissor(tx, line, tx + tw, line + th);
            Wallpapers.draw(g, i, this.saf(), tx, line, tx + tw, line + th, tx + tw / 2, line + th / 2, this.time);
            g.disableScissor();
            this.wallBoxes.add(new int[]{tx - 2, line - 2, tw + 4, th + 4, i});
        }
        line += th + 4;
        g.drawString(this.font, tr("wallpaper." + Wallpapers.IDS[current]), x, line, INK_DIM, false);
        line += 14;
        g.drawWordWrap(this.font, tr(this.saf() ? "info.hint_saf" : "info.hint_basic"), x, line, w, INK_DIM);
    }

    /** Saf in the corner, in her human form, and her speech bubble. */
    private void drawSaf(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (this.safShown <= 0) {
            return;
        }
        SafPc.Face face = this.line != null ? this.line.face() : this.minecraft.level != null && (this.age / 80) % 9 == 8 ? SafPc.Face.SLEEPY : SafPc.Face.IDLE;
        float time = this.age + partialTick;
        float bob = Mth.sin(time * 0.08F) * 1.5F;
        if (this.typing()) {
            bob -= Math.abs(Mth.sin(time * 0.9F)) * 1.5F;
        }
        int sx = this.safX(), sy = this.safY();
        g.enableScissor(this.dx, this.dy, this.dx + this.dw, this.taskbarY);
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(sx, sy + bob, 0.0F);
        g.blit(face.texture, 0, 0, SAF_W, SAF_H, 0.0F, 0.0F, SafPc.FACE_W, SafPc.FACE_H, SafPc.FACE_W, SafPc.FACE_H);
        g.pose().popPose();
        RenderSystem.disableBlend();
        g.disableScissor();
        if (this.line == null) {
            this.bubbleBox = new int[4];
            return;
        }
        // the bubble, left of her, growing upward from the taskbar
        String full = this.text(this.line).getString();
        String shown = full.substring(0, this.typed(this.line));
        int bw = Math.min(BUBBLE_W, sx - this.dx - 10);
        List<FormattedCharSequence> lines = this.font.split(Component.literal(shown), bw - 12);
        int textLines = Math.max(1, this.font.split(Component.literal(full), bw - 12).size());
        boolean done = !this.typing();
        List<SafPc.Option> options = done ? this.line.options() : List.of();
        int bh = 16 + textLines * 10 + (options.isEmpty() ? 0 : 4 + options.size() * 12);
        int bx = sx - bw - 2, by = this.taskbarY - 10 - bh;
        this.bubbleBox = new int[]{bx, by, bw, bh};
        g.pose().pushPose();
        if (this.lineAge < 5) {
            float pop = backOut((this.lineAge + partialTick) / 5.0F);
            g.pose().translate(bx + bw, by + bh, 0.0F);
            g.pose().scale(0.5F + 0.5F * pop, 0.5F + 0.5F * pop, 1.0F);
            g.pose().translate(-(bx + bw), -(by + bh), 0.0F);
        }
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF2C3A2C);
        g.fill(bx, by, bx + bw, by + bh, 0xFFFDFDF8);
        // the tail toward her
        for (int i = 0; i < 6; i++) {
            g.fill(bx + bw, by + bh - 22 + i, bx + bw + 6 - i, by + bh - 21 + i, 0xFFFDFDF8);
        }
        g.fill(bx + 2, by + 2, bx + 6 + this.font.width("Saf") + 4, by + 12, 0xFF3E8A24);
        g.drawString(this.font, "Saf", bx + 6, by + 3, 0xFFFFFFFF, false);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(this.font, lines.get(i), bx + 6, by + 15 + i * 10, INK, false);
        }
        if (!done && (this.age / 4) % 2 == 0) {
            g.fill(bx + bw - 8, by + bh - 6, bx + bw - 4, by + bh - 4, 0xFF3E8A24);
        }
        this.optionBoxes.clear();
        int oy = by + 15 + textLines * 10 + 4;
        for (int i = 0; i < options.size(); i++) {
            int ry = oy + i * 12;
            boolean hover = mouseX >= bx + 3 && mouseX < bx + bw - 3 && mouseY >= ry - 1 && mouseY < ry + 11;
            if (hover) {
                g.fill(bx + 3, ry - 1, bx + bw - 3, ry + 11, 0xFFD8F0C8);
            }
            Component label = Component.literal("> ").append(Component.translatable(SafPc.optionKey(options.get(i).id())));
            g.drawString(this.font, this.font.plainSubstrByWidth(label.getString(), bw - 12), bx + 6, ry + 1, hover ? 0xFF1E5A10 : 0xFF3E6A30, false);
            this.optionBoxes.add(new int[]{bx + 3, ry - 1, bw - 6, 12});
        }
        g.pose().popPose();
    }
}
