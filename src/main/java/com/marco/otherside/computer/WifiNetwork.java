package com.marco.otherside.computer;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Wi-Fi: one chat shared by every Computer running Saf's system with a Wi-Fi Router (in the whole world, every
 * dimension). It keeps the last {@link #KEEP} messages, each from a computer and a player, maybe with coordinates; and
 * which computers are on it now ({@link #seen}, refreshed every second by those switched on).
 */
public class WifiNetwork extends SavedData {

    public static final int KEEP = 60;
    public static final int MAX_MESSAGE = 120;
    /** A computer not heard from in this long has gone off the Wi-Fi. */
    private static final long ONLINE_FOR = 60L;
    private static final String ID = "otherside_wifi";

    /** A message: who sent it (computer, player), the text, and coordinates when it carries them. */
    public record Message(String computer, String player, String text, @Nullable int[] coords, String dimension) {
    }

    private final List<Message> messages = new ArrayList<>();
    /** The computers on it: where (dimension and position) to their name and when they were last heard from. */
    private final Map<String, Online> online = new HashMap<>();

    private record Online(String name, long time) {
    }

    public static WifiNetwork get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(WifiNetwork::new, WifiNetwork::load, null), ID);
    }

    /** {@code computer} is on the Wi-Fi now. */
    public void seen(ServerLevel level, ComputerBlockEntity computer) {
        this.online.put(level.dimension().location() + "@" + computer.getBlockPos().toShortString(),
                new Online(computer.name(), level.getServer().overworld().getGameTime()));
    }

    /** The names of the computers on it now. */
    public ListTag online(ServerLevel level) {
        long now = level.getServer().overworld().getGameTime();
        this.online.values().removeIf(o -> now - o.time() > ONLINE_FOR);
        ListTag list = new ListTag();
        this.online.values().stream().map(Online::name).sorted().forEach(name -> list.add(StringTag.valueOf(name)));
        return list;
    }

    public void post(Message message) {
        String text = message.text().length() > MAX_MESSAGE ? message.text().substring(0, MAX_MESSAGE) : message.text();
        this.messages.add(new Message(message.computer(), message.player(), text, message.coords(), message.dimension()));
        while (this.messages.size() > KEEP) {
            this.messages.remove(0);
        }
        this.setDirty();
    }

    public List<Message> messages() {
        return this.messages;
    }

    public ListTag saveMessages() {
        ListTag list = new ListTag();
        for (Message message : this.messages) {
            CompoundTag c = new CompoundTag();
            c.putString("Computer", message.computer());
            c.putString("Player", message.player());
            c.putString("Text", message.text());
            if (message.coords() != null) {
                c.putIntArray("Coords", message.coords());
                c.putString("Dimension", message.dimension());
            }
            list.add(c);
        }
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Messages", this.saveMessages());
        return tag;
    }

    private static WifiNetwork load(CompoundTag tag, HolderLookup.Provider registries) {
        WifiNetwork wifi = new WifiNetwork();
        for (Tag t : tag.getList("Messages", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            wifi.messages.add(new Message(c.getString("Computer"), c.getString("Player"), c.getString("Text"),
                    c.contains("Coords") ? c.getIntArray("Coords") : null, c.getString("Dimension")));
        }
        return wifi;
    }
}
