package com.marco.otherside.reincarnation;

import com.marco.otherside.OtherSide;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The soul's archive: what a player sealed to carry to another world. It lives outside every world, in
 * {@code <game folder>/otherside/reincarnation/<player's uuid>.dat}, so the next world (on the same computer, or the same
 * server) finds it. It remembers the world it was sealed in, where it cannot be awakened.
 */
public final class SoulArchive {

    /** For the GameTests: where the archives are written (null: the game folder). */
    static Path folder;

    final Map<Memory, CompoundTag> memories = new EnumMap<>(Memory.class);
    final List<ItemStack> items = new ArrayList<>();
    String sealedIn = "";

    public boolean isEmpty() {
        return this.memories.isEmpty() && this.items.isEmpty();
    }

    public boolean has(Memory memory) {
        return memory == Memory.ITEM ? !this.items.isEmpty() : this.memories.containsKey(memory);
    }

    public List<ItemStack> items() {
        return this.items;
    }

    public String sealedIn() {
        return this.sealedIn;
    }

    /** Marks the world the archive was sealed in (the GameTests pretend another world). */
    public void setSealedIn(String world) {
        this.sealedIn = world;
    }

    public int mask() {
        int mask = 0;
        for (Memory memory : Memory.values()) {
            if (this.has(memory)) {
                mask |= memory.bit();
            }
        }
        return mask;
    }

    static Path file(UUID player) {
        Path root = folder != null ? folder : FMLPaths.GAMEDIR.get().resolve(OtherSide.MODID).resolve("reincarnation");
        return root.resolve(player + ".dat");
    }

    /** The archive of {@code player} (empty when there is none or it cannot be read). */
    public static SoulArchive load(UUID player, HolderLookup.Provider provider) {
        SoulArchive archive = new SoulArchive();
        Path file = file(player);
        if (!Files.exists(file)) {
            return archive;
        }
        try {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            archive.sealedIn = tag.getString("sealed_in");
            CompoundTag memories = tag.getCompound("memories");
            for (Memory memory : Memory.values()) {
                if (memory != Memory.ITEM && memories.contains(memory.key())) {
                    archive.memories.put(memory, memories.getCompound(memory.key()));
                }
            }
            for (Tag item : tag.getList("items", Tag.TAG_COMPOUND)) {
                ItemStack.parse(provider, item).ifPresent(archive.items::add);
            }
        } catch (IOException e) {
            OtherSide.LOGGER.warn("Could not read the soul archive {}", file, e);
        }
        return archive;
    }

    /** Writes the archive of {@code player} (or deletes the file when it is empty). */
    public void save(UUID player, HolderLookup.Provider provider) {
        Path file = file(player);
        try {
            if (this.isEmpty()) {
                Files.deleteIfExists(file);
                return;
            }
            Files.createDirectories(file.getParent());
            CompoundTag tag = new CompoundTag();
            tag.putString("sealed_in", this.sealedIn);
            CompoundTag memories = new CompoundTag();
            this.memories.forEach((memory, data) -> memories.put(memory.key(), data));
            tag.put("memories", memories);
            ListTag items = new ListTag();
            for (ItemStack stack : this.items) {
                items.add(stack.save(provider));
            }
            tag.put("items", items);
            NbtIo.writeCompressed(tag, file);
        } catch (IOException e) {
            OtherSide.LOGGER.warn("Could not write the soul archive {}", file, e);
        }
    }
}
