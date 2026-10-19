package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * The update of the mod each creature and item came in, shown in the bestiary. The spawn eggs came with their
 * creature. Vanilla things show "Minecraft". Add the new ones here with each update.
 */
public final class Additions {

    /** Creatures (entity ids), then items (item ids; blocks by their item). */
    private static final Map<String, String> CREATURES = Map.ofEntries(
            Map.entry("dune_guardian", "1.1.0"),
            Map.entry("flesh_fish", "1.2.0"),
            Map.entry("agent_b75", "1.3.0"),
            Map.entry("agent_drone", "1.3.0"),
            Map.entry("flesh_rat", "1.5.0"),
            Map.entry("ancient_blade", "1.7.0"),
            Map.entry("blade_familiar", "1.8.0"),
            Map.entry("butterfly", "1.11.0"),
            Map.entry("fairy", "1.12.0"),
            Map.entry("stone_sentinel", "1.16.0"),
            Map.entry("red_bat", "1.18.0"),
            Map.entry("bone_nightmare", "1.18.0"));

    private static final Map<String, String> ITEMS = Map.ofEntries(
            Map.entry("dune_altar", "1.1.0"),
            Map.entry("dune_core", "1.1.0"),
            Map.entry("sand_seal", "1.2.0"),
            Map.entry("cage_glass", "1.6.0"),
            Map.entry("keycard_reader", "1.6.0"),
            Map.entry("lab_keycard", "1.6.0"),
            Map.entry("ancient_sword", "1.7.0"),
            Map.entry("butterfly_body", "1.11.0"),
            Map.entry("sap_log", "1.11.0"),
            Map.entry("mystic_sap", "1.11.0"),
            Map.entry("mystic_cauldron", "1.11.0"),
            Map.entry("fairy_crystal", "1.11.0"),
            Map.entry("fairy", "1.12.0"),
            Map.entry("tentacle_pack", "1.13.0"),
            Map.entry("sentinel_shield", "1.16.0"),
            Map.entry("red_bat_wing", "1.18.0"),
            Map.entry("bat_wings", "1.18.0"),
            Map.entry("power_bribe", "1.20.0"),
            Map.entry("xray_monocle", "1.21.0"),
            Map.entry("otherside", "1.22.0"),
            Map.entry("ethereal_goggles", "1.23.0"),
            Map.entry("magic_book", "1.24.0"),
            Map.entry("portal_key", "1.24.1"),
            Map.entry("soul", "1.24.3"),
            Map.entry("grimoire", "1.25.0"),
            Map.entry("solar_panel", "1.26.0"),
            Map.entry("battery_pack", "1.26.0"),
            Map.entry("efficiency_chip", "1.26.0"),
            Map.entry("creative_chip", "1.26.0"),
            Map.entry("cable", "1.28.0"),
            Map.entry("electric_furnace", "1.28.0"),
            Map.entry("item_cable", "1.28.1"),
            Map.entry("furnace_cooler", "1.28.1"),
            Map.entry("heater_1", "1.28.3"),
            Map.entry("heater_2", "1.28.3"),
            Map.entry("heater_3", "1.28.3"),
            Map.entry("speed_chip", "1.28.3"),
            Map.entry("thermal_chip", "1.28.3"),
            Map.entry("economy_chip", "1.28.3"),
            Map.entry("druid_necklace", "1.28.5"),
            Map.entry("solid_soul", "1.31.0"),
            Map.entry("grappling_hook", "1.31.0"));

    private Additions() {
    }

    /** The update the creature {@code id} came in ("Minecraft" for vanilla ones; null: unknown). */
    @Nullable
    public static String creature(ResourceLocation id) {
        if (!id.getNamespace().equals(OtherSide.MODID)) {
            return id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? "Minecraft" : null;
        }
        return CREATURES.get(id.getPath());
    }

    /** The update the mod's item {@code id} came in; a spawn egg came with its creature. */
    @Nullable
    public static String item(ResourceLocation id) {
        String path = id.getPath();
        if (path.endsWith("_spawn_egg")) {
            return CREATURES.get(path.substring(0, path.length() - "_spawn_egg".length()));
        }
        return ITEMS.get(path);
    }
}
