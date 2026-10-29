package com.marco.otherside.computer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.CableBlock;
import com.marco.otherside.energy.EnergyNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Computer's insides: {@link #SLOTS} processor slots, an energy store of {@link #CAPACITY} filled through a
 * Low-Voltage Wire ({@link EnergyNetwork.Consumer#lowVoltage()}), and what its system keeps: its name, the Notepad's
 * files, the GPS's points. While on it uses its system's energy each tick and switches off when the energy or the
 * processor is gone. It finds the Wi-Fi Router and the Map Tracker touching it, or joined to it by wires or cables
 * (up to {@link #DEVICE_REACH} of them), or touching another device joined to it.
 */
public class ComputerBlockEntity extends BlockEntity implements MenuProvider, EnergyNetwork.Consumer {

    public static final int SLOTS = 2;
    public static final int CAPACITY = 2000;
    /** Turning on needs this much at least. */
    public static final int BOOT_ENERGY = 20;
    public static final int MAX_NOTES = 24;
    public static final int MAX_TITLE = 32;
    public static final int MAX_TEXT = 4000;
    public static final int MAX_POINTS = 32;
    public static final int MAX_NAME = 24;
    /** Wallpapers to pick from in the system's settings (0: the system's own). */
    public static final int WALLPAPERS = 6;
    /** How far from the Map Tracker the GPS works. */
    public static final int GPS_RANGE = 10000;
    /** ... with a chip in the tracker ({@link MapTrackerBlock#CHIP}). */
    public static final int GPS_CHIP_RANGE = 50000;
    public static final int DEVICE_REACH = 64;
    /** Synced to the case's screen: the energy. */
    public static final int DATA_ENERGY = 0;
    public static final int DATA_COUNT = 1;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof Processor;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            ComputerBlockEntity.this.setChanged();
        }
    };
    private int energy;
    private boolean on;
    private String name = "";
    /** Whether Saf has met whoever uses this computer already (she greets them differently after). */
    private boolean met;
    private int wallpaper;
    private final List<Note> notes = new ArrayList<>();
    private final List<Point> points = new ArrayList<>();
    @Nullable
    private BlockPos router;
    @Nullable
    private BlockPos tracker;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == DATA_ENERGY ? ComputerBlockEntity.this.energy : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    /** A Notepad file. */
    public record Note(String title, String text) {
    }

    /** A point saved in the GPS: a name and a place. */
    public record Point(String name, int x, int y, int z) {
    }

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        super(Computers.COMPUTER.get(), pos, state);
    }

    public ItemStackHandler items() {
        return this.items;
    }

    public int energy() {
        return this.energy;
    }

    public boolean isOn() {
        return this.on;
    }

    /** The system its best processor runs (null: no processor). */
    @Nullable
    public ComputerSystem system() {
        ComputerSystem best = null;
        for (int i = 0; i < SLOTS; i++) {
            if (this.items.getStackInSlot(i).getItem() instanceof Processor processor
                    && (best == null || processor.system().ordinal() > best.ordinal())) {
                best = processor.system();
            }
        }
        return best;
    }

    /** Its name on the Wi-Fi (made up from where it is until it is given one). */
    public String name() {
        if (this.name.isEmpty()) {
            return "PC-" + Integer.toHexString(Math.floorMod(this.worldPosition.hashCode(), 0xFFFF)).toUpperCase();
        }
        return this.name;
    }

    public void rename(String name) {
        this.name = clip(name.strip(), MAX_NAME);
        this.setChanged();
    }

    public boolean hasMet() {
        return this.met;
    }

    public int wallpaper() {
        return this.wallpaper;
    }

    /** The desktop's wallpaper (one of {@link #WALLPAPERS}). */
    public void setWallpaper(int wallpaper) {
        this.wallpaper = Math.floorMod(wallpaper, WALLPAPERS);
        this.setChanged();
    }

    public void meet() {
        this.met = true;
        this.setChanged();
    }

    // ------------------------------------------------------------------
    // Power
    // ------------------------------------------------------------------

    /** Switches it on: null if it is on, otherwise why not ("no_processor", "no_energy"). */
    @Nullable
    public String turnOn() {
        ComputerSystem system = this.system();
        if (system == null) {
            return "no_processor";
        }
        if (this.energy < Math.max(BOOT_ENERGY, system.use)) {
            return "no_energy";
        }
        if (!this.on) {
            this.on = true;
            this.updateScreen();
            this.setChanged();
            if (this.level != null) {
                this.level.playSound(null, this.worldPosition, system == ComputerSystem.SAF ? OtherSide.COMPUTER_BOOT_SAF.get()
                        : OtherSide.COMPUTER_BOOT_BASIC.get(), SoundSource.BLOCKS, 0.7F, 1.0F);
            }
        }
        return null;
    }

    public void turnOff() {
        if (!this.on) {
            return;
        }
        this.on = false;
        this.updateScreen();
        this.setChanged();
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, this.system() == ComputerSystem.SAF ? OtherSide.COMPUTER_SHUTDOWN_SAF.get()
                    : OtherSide.COMPUTER_SHUTDOWN_BASIC.get(), SoundSource.BLOCKS, 0.7F, 1.0F);
        }
    }

    private void updateScreen() {
        if (this.level == null) {
            return;
        }
        BlockState state = this.getBlockState();
        ComputerSystem system = this.system();
        ComputerBlock.Screen screen = !this.on || system == null ? ComputerBlock.Screen.OFF
                : system == ComputerSystem.SAF ? ComputerBlock.Screen.SAF : ComputerBlock.Screen.BASIC;
        if (state.hasProperty(ComputerBlock.SCREEN) && state.getValue(ComputerBlock.SCREEN) != screen) {
            this.level.setBlock(this.worldPosition, state.setValue(ComputerBlock.SCREEN, screen), 3);
        }
    }

    @Override
    public int energySpace() {
        return CAPACITY - this.energy;
    }

    @Override
    public void receiveEnergy(int amount) {
        this.energy = Math.min(CAPACITY, this.energy + amount);
        this.setChanged();
    }

    @Override
    public boolean lowVoltage() {
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ComputerBlockEntity computer) {
        if (level.getGameTime() % 20 == 0) {
            computer.findDevices();
        }
        if (!computer.on) {
            return;
        }
        ComputerSystem system = computer.system();
        if (system == null || computer.energy < system.use) {
            computer.turnOff();
            Computers.changed(computer);
            return;
        }
        computer.energy -= system.use;
        if (level.getGameTime() % 20 == 0) {
            computer.setChanged();
            if (computer.router != null && system == ComputerSystem.SAF && level instanceof ServerLevel server) {
                WifiNetwork.get(server).seen(server, computer);
            }
        }
        computer.updateScreen();
    }

    // ------------------------------------------------------------------
    // Devices
    // ------------------------------------------------------------------

    /** Looks for the router and the tracker: touching it, or along the wires and cables from it. */
    public void findDevices() {
        this.router = null;
        this.tracker = null;
        if (this.level == null) {
            return;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(this.worldPosition);
        queue.add(this.worldPosition);
        int lines = 0;
        while (!queue.isEmpty() && (this.router == null || this.tracker == null)) {
            BlockPos at = queue.poll();
            for (BlockPos next : EnergyNetwork.neighbours(this.level, at)) {
                if (!seen.add(next) || !this.level.isLoaded(next)) {
                    continue;
                }
                BlockState state = this.level.getBlockState(next);
                // devices touching each other join up too
                if (state.getBlock() instanceof WifiRouterBlock) {
                    this.router = this.router == null ? next : this.router;
                    queue.add(next);
                } else if (state.getBlock() instanceof MapTrackerBlock) {
                    this.tracker = this.tracker == null ? next : this.tracker;
                    queue.add(next);
                } else if (EnergyNetwork.isLine(state) && lines++ < DEVICE_REACH) {
                    queue.add(next);
                }
            }
        }
    }

    public boolean hasRouter() {
        return this.router != null;
    }

    @Nullable
    public BlockPos tracker() {
        return this.tracker;
    }

    // ------------------------------------------------------------------
    // Notepad
    // ------------------------------------------------------------------

    public List<Note> notes() {
        return this.notes;
    }

    /** Saves a file ({@code index} -1: a new one); false when there is no room for another. */
    public boolean saveNote(int index, String title, String text) {
        Note note = new Note(clip(title.strip(), MAX_TITLE), clip(text, MAX_TEXT));
        if (index >= 0 && index < this.notes.size()) {
            this.notes.set(index, note);
        } else if (this.notes.size() < MAX_NOTES) {
            this.notes.add(note);
        } else {
            return false;
        }
        this.setChanged();
        return true;
    }

    public void deleteNote(int index) {
        if (index >= 0 && index < this.notes.size()) {
            this.notes.remove(index);
            this.setChanged();
        }
    }

    // ------------------------------------------------------------------
    // GPS
    // ------------------------------------------------------------------

    public List<Point> points() {
        return this.points;
    }

    public boolean addPoint(String name, int x, int y, int z) {
        if (this.points.size() >= MAX_POINTS) {
            return false;
        }
        String label = clip(name.strip(), MAX_TITLE);
        this.points.add(new Point(label.isEmpty() ? x + ", " + y + ", " + z : label, x, y, z));
        this.setChanged();
        return true;
    }

    public void deletePoint(int index) {
        if (index >= 0 && index < this.points.size()) {
            this.points.remove(index);
            this.setChanged();
        }
    }

    /** How far the GPS reaches from its tracker ({@link MapTrackerBlock#range}; 0: no tracker). */
    public int gpsRange() {
        return this.tracker == null || this.level == null ? 0 : MapTrackerBlock.range(this.level.getBlockState(this.tracker));
    }

    /** Whether the GPS reaches ({@code x}, {@code z}): a tracker joined to it, at most {@link #gpsRange} away from it. */
    public boolean reaches(int x, int z) {
        return this.tracker != null && inRange(this.tracker, this.gpsRange(), x, z);
    }

    public static boolean inRange(BlockPos tracker, int range, double x, double z) {
        double dx = x - (tracker.getX() + 0.5D), dz = z - (tracker.getZ() + 0.5D);
        return dx * dx + dz * dz <= (double) range * range;
    }

    // ------------------------------------------------------------------

    private static String clip(String text, int max) {
        return text.length() > max ? text.substring(0, max) : text;
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < SLOTS; i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.items.getStackInSlot(i));
            this.items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    /** What the system's screen shows (sent to {@code viewer}). */
    public CompoundTag snapshot(@Nullable Player viewer) {
        CompoundTag tag = new CompoundTag();
        ComputerSystem system = this.system();
        tag.putString("Name", this.name());
        tag.putString("System", system == null ? "" : system.id());
        tag.putBoolean("On", this.on);
        tag.putInt("Energy", this.energy);
        tag.putBoolean("Met", this.met);
        tag.putInt("Wallpaper", this.wallpaper);
        tag.putBoolean("Router", this.router != null);
        tag.putBoolean("Tracker", this.tracker != null);
        if (this.tracker != null) {
            tag.putLong("TrackerPos", this.tracker.asLong());
            tag.putInt("Range", this.gpsRange());
        }
        tag.put("Notes", this.saveNotes());
        tag.put("Points", this.savePoints());
        if (this.router != null && system == ComputerSystem.SAF && this.level instanceof ServerLevel server) {
            WifiNetwork wifi = WifiNetwork.get(server);
            tag.put("Chat", wifi.saveMessages());
            tag.put("Online", wifi.online(server));
        }
        if (viewer != null) {
            CompoundTag target = Gps.target(viewer);
            if (target != null) {
                tag.putString("Target", target.getString("Name"));
            }
        }
        return tag;
    }

    private ListTag saveNotes() {
        ListTag list = new ListTag();
        for (Note note : this.notes) {
            CompoundTag c = new CompoundTag();
            c.putString("Title", note.title());
            c.putString("Text", note.text());
            list.add(c);
        }
        return list;
    }

    private ListTag savePoints() {
        ListTag list = new ListTag();
        for (Point point : this.points) {
            CompoundTag c = new CompoundTag();
            c.putString("Name", point.name());
            c.putInt("X", point.x());
            c.putInt("Y", point.y());
            c.putInt("Z", point.z());
            list.add(c);
        }
        return list;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.items.serializeNBT(registries));
        tag.putInt("Energy", this.energy);
        tag.putBoolean("On", this.on);
        tag.putString("Name", this.name);
        tag.putBoolean("Met", this.met);
        tag.putInt("Wallpaper", this.wallpaper);
        tag.put("Notes", this.saveNotes());
        tag.put("Points", this.savePoints());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.deserializeNBT(registries, tag.getCompound("Items"));
        this.energy = tag.getInt("Energy");
        this.on = tag.getBoolean("On");
        this.name = tag.getString("Name");
        this.met = tag.getBoolean("Met");
        this.wallpaper = Math.floorMod(tag.getInt("Wallpaper"), WALLPAPERS);
        this.notes.clear();
        for (Tag t : tag.getList("Notes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            this.notes.add(new Note(c.getString("Title"), c.getString("Text")));
        }
        this.points.clear();
        for (Tag t : tag.getList("Points", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            this.points.add(new Point(c.getString("Name"), c.getInt("X"), c.getInt("Y"), c.getInt("Z")));
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.otherside.computer");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ComputerMenu(id, inventory, this.items, this.data, ContainerLevelAccess.create(this.level, this.worldPosition));
    }
}
