package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;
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
            Map.entry("bone_nightmare", "1.18.0"),
            Map.entry("little_angel", "1.34.0"),
            Map.entry("island_colossus", "1.78.0"),
            Map.entry("stone_mimic", "1.40.2"),
            Map.entry("silhouette", "1.47.0"),
            Map.entry("void_knight", "1.48.0"));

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
            Map.entry("archmage_key", "1.77.0"),
            Map.entry("archmage_hat", "1.77.0"),
            Map.entry("archmage_robe", "1.77.0"),
            Map.entry("archmage_trousers", "1.77.0"),
            Map.entry("archmage_boots", "1.77.0"),
            Map.entry("soul_altar", "1.75.0"),
            Map.entry("divine_seal", "1.75.0"),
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
            Map.entry("grappling_hook", "1.31.0"),
            Map.entry("training_dummy", "1.32.4"),
            Map.entry("celestial_feather", "1.34.0"),
            Map.entry("server", "1.35.0"),
            Map.entry("monitor", "1.35.0"),
            Map.entry("glass_door", "1.35.0"),
            Map.entry("saf_processor", "1.36.0"),
            Map.entry("low_voltage_wire", "1.38.0"),
            Map.entry("computer", "1.38.0"),
            Map.entry("basic_processor", "1.38.0"),
            Map.entry("wifi_router", "1.38.0"),
            Map.entry("map_tracker", "1.38.0"),
            Map.entry("wire_connector", "1.39.0"),
            Map.entry("longsword", "1.40.0"),
            Map.entry("greatsword", "1.40.0"),
            Map.entry("spear", "1.40.0"),
            Map.entry("daggers", "1.40.0"),
            Map.entry("vampire_blood", "1.40.2"),
            Map.entry("data_server", "1.40.2"),
            Map.entry("holo_projector", "1.40.2"),
            Map.entry("bandage", "1.41.0"),
            Map.entry("padded_cap", "1.41.0"),
            Map.entry("gambeson", "1.41.0"),
            Map.entry("padded_trousers", "1.41.0"),
            Map.entry("padded_boots", "1.41.0"),
            Map.entry("bone_mail_coif", "1.41.0"),
            Map.entry("bone_mail_shirt", "1.41.0"),
            Map.entry("bone_mail_leggings", "1.41.0"),
            Map.entry("bone_mail_boots", "1.41.0"),
            Map.entry("spirit_weave_hood", "1.41.0"),
            Map.entry("spirit_weave_robe", "1.41.0"),
            Map.entry("spirit_weave_leggings", "1.41.0"),
            Map.entry("spirit_weave_shoes", "1.41.0"),
            Map.entry("surgery_table", "1.42.0"),
            Map.entry("cyber_optics", "1.42.0"),
            Map.entry("arcane_door", "1.83.0"),
            Map.entry("celestial_arcane_door", "1.84.0"),
            Map.entry("infernal_arcane_door", "1.84.0"),
            Map.entry("druid_arcane_door", "1.84.0"),
            Map.entry("scrap", "1.83.0"),
            Map.entry("energy_cell", "1.83.0"),
            Map.entry("pulse_pistol", "1.83.0"),
            Map.entry("scatter_blaster", "1.83.0"),
            Map.entry("plasma_rifle", "1.83.0"),
            Map.entry("scanner_eye", "1.83.0"),
            Map.entry("rebirth_core", "1.83.0"),
            Map.entry("violet_birch_leaves", "1.86.0"),
            Map.entry("violet_birch_sapling", "1.86.0"),
            Map.entry("neural_accelerator", "1.42.0"),
            Map.entry("hydraulic_arms", "1.42.0"),
            Map.entry("subdermal_plating", "1.42.0"),
            Map.entry("reinforced_tendons", "1.42.0"),
            Map.entry("void_key", "1.44.0"),
            Map.entry("star_atlas", "1.49.0"),
            Map.entry("celestial_key", "1.57.0"),
            Map.entry("astral_key", "1.68.0"),
            Map.entry("seraph_wing", "1.58.0"));

    // generated from the bestiary texts: the updates that changed each entry (the first is when it came)
    private static final Map<String, List<String>> HISTORY = Map.ofEntries(
            Map.entry("creature:dune_guardian", List.of("1.1.0", "1.2.0", "1.31.0", "1.32.1", "1.32.2", "1.32.3")),
            Map.entry("creature:flesh_fish", List.of("1.2.0", "1.4.0", "1.4.1", "1.5.0", "1.6.0")),
            Map.entry("creature:agent_b75", List.of("1.3.0", "1.4.0", "1.9.0", "1.10.0", "1.13.0", "1.31.0", "1.32.1", "1.32.2", "1.32.3", "1.39.1", "1.39.2")),
            Map.entry("creature:agent_drone", List.of("1.3.0")),
            Map.entry("creature:flesh_rat", List.of("1.5.0", "1.23.1")),
            Map.entry("creature:ancient_blade", List.of("1.7.0", "1.8.0", "1.9.0", "1.31.0", "1.32.1", "1.32.2", "1.32.3", "1.33.0", "1.33.1", "1.33.2", "1.39.2")),
            Map.entry("creature:blade_familiar", List.of("1.8.0", "1.9.0", "1.13.0", "1.23.1")),
            Map.entry("creature:butterfly", List.of("1.11.0", "1.22.0")),
            Map.entry("creature:fairy", List.of("1.12.0", "1.13.0", "1.15.0", "1.20.0", "1.21.2", "1.32.1")),
            Map.entry("creature:stone_sentinel", List.of("1.16.0", "1.17.0", "1.23.0", "1.23.1", "1.24.3", "1.31.0", "1.32.1", "1.32.2", "1.32.3", "1.50.0", "1.65.0")),
            Map.entry("creature:red_bat", List.of("1.18.0", "1.23.2")),
            Map.entry("creature:bone_nightmare", List.of("1.18.0", "1.18.1", "1.23.1", "1.28.5", "1.31.0", "1.32.1", "1.32.2", "1.32.3")),
            Map.entry("creature:little_angel", List.of("1.34.0", "1.57.0", "1.58.0", "1.59.0", "1.62.0", "1.74.0", "1.75.0", "1.76.0", "1.78.0")),
            Map.entry("item:celestial_feather", List.of("1.34.0")),
            Map.entry("item:server", List.of("1.35.0", "1.36.0", "1.37.0", "1.38.0", "1.39.0")),
            Map.entry("item:monitor", List.of("1.35.0")),
            Map.entry("item:glass_door", List.of("1.35.0", "1.36.0")),
            Map.entry("item:saf_processor", List.of("1.36.0", "1.38.0", "1.39.3")),
            Map.entry("item:low_voltage_wire", List.of("1.38.0", "1.39.0")),
            Map.entry("item:wire_connector", List.of("1.39.0")),
            Map.entry("item:computer", List.of("1.38.0", "1.39.1", "1.39.2", "1.40.2")),
            Map.entry("item:basic_processor", List.of("1.38.0")),
            Map.entry("item:wifi_router", List.of("1.38.0")),
            Map.entry("item:map_tracker", List.of("1.38.0", "1.39.0")),
            Map.entry("item:dune_altar", List.of("1.1.0", "1.2.0")),
            Map.entry("item:dune_core", List.of("1.1.0", "1.2.0")),
            Map.entry("item:sand_seal", List.of("1.2.0")),
            Map.entry("item:cage_glass", List.of("1.6.0")),
            Map.entry("item:keycard_reader", List.of("1.6.0")),
            Map.entry("item:lab_keycard", List.of("1.6.0")),
            Map.entry("item:ancient_sword", List.of("1.7.0", "1.8.0", "1.13.0", "1.14.0", "1.20.0", "1.23.1")),
            Map.entry("item:butterfly_body", List.of("1.11.0", "1.21.2")),
            Map.entry("item:sap_log", List.of("1.11.0", "1.22.0", "1.23.1")),
            Map.entry("item:mystic_sap", List.of("1.11.0", "1.28.5")),
            Map.entry("item:soul_altar", List.of("1.75.0")),
            Map.entry("item:divine_seal", List.of("1.75.0", "1.76.0")),
            Map.entry("item:mystic_cauldron", List.of("1.11.0")),
            Map.entry("item:fairy_crystal", List.of("1.11.0")),
            Map.entry("item:fairy", List.of("1.12.0", "1.13.0", "1.14.0", "1.20.0", "1.21.2", "1.32.3")),
            Map.entry("item:tentacle_pack", List.of("1.13.0", "1.14.0", "1.24.3")),
            Map.entry("item:sentinel_shield", List.of("1.16.0", "1.23.0", "1.23.1", "1.51.0")),
            Map.entry("item:red_bat_wing", List.of("1.18.0")),
            Map.entry("item:bat_wings", List.of("1.18.0", "1.19.0", "1.21.2", "1.32.3", "1.58.0")),
            Map.entry("item:power_bribe", List.of("1.20.0")),
            Map.entry("item:xray_monocle", List.of("1.21.0", "1.32.2")),
            Map.entry("item:otherside", List.of("1.22.0", "1.24.3")),
            Map.entry("item:ethereal_goggles", List.of("1.23.0", "1.30.2")),
            Map.entry("item:magic_book", List.of("1.24.0", "1.31.0", "1.32.3", "1.32.4", "1.32.5", "1.35.0", "1.36.0", "1.37.0")),
            Map.entry("item:portal_key", List.of("1.24.1", "1.28.5", "1.65.0")),
            Map.entry("item:soul", List.of("1.24.3", "1.30.2", "1.31.0")),
            Map.entry("item:grimoire", List.of("1.25.0", "1.28.1", "1.28.5", "1.28.6", "1.31.0", "1.32.2", "1.32.4", "1.32.5")),
            Map.entry("item:solar_panel", List.of("1.26.0", "1.28.0", "1.28.2")),
            Map.entry("item:battery_pack", List.of("1.26.0", "1.26.1")),
            Map.entry("item:efficiency_chip", List.of("1.26.0", "1.39.0")),
            Map.entry("item:creative_chip", List.of("1.26.0")),
            Map.entry("item:cable", List.of("1.28.0", "1.28.1", "1.39.2")),
            Map.entry("item:electric_furnace", List.of("1.28.0", "1.28.1", "1.28.2", "1.28.3", "1.28.4")),
            Map.entry("item:item_cable", List.of("1.28.1")),
            Map.entry("item:furnace_cooler", List.of("1.28.1", "1.28.3", "1.28.4")),
            Map.entry("item:heater_1", List.of("1.28.3")),
            Map.entry("item:heater_2", List.of("1.28.3")),
            Map.entry("item:heater_3", List.of("1.28.3")),
            Map.entry("item:speed_chip", List.of("1.28.3")),
            Map.entry("item:thermal_chip", List.of("1.28.3")),
            Map.entry("item:economy_chip", List.of("1.28.3")),
            Map.entry("item:druid_necklace", List.of("1.28.5")),
            Map.entry("item:solid_soul", List.of("1.31.0")),
            Map.entry("item:grappling_hook", List.of("1.31.0")),
            Map.entry("item:training_dummy", List.of("1.32.4")),
            Map.entry("item:longsword", List.of("1.40.0", "1.41.0", "1.66.0", "1.78.0")),
            Map.entry("item:greatsword", List.of("1.40.0", "1.66.0", "1.78.0")),
            Map.entry("item:spear", List.of("1.40.0", "1.66.0", "1.78.0")),
            Map.entry("item:daggers", List.of("1.40.0", "1.66.0", "1.78.0")),
            Map.entry("item:vampire_blood", List.of("1.40.2")),
            Map.entry("item:data_server", List.of("1.40.2")),
            Map.entry("item:holo_projector", List.of("1.40.2", "1.41.0", "1.42.0")),
            Map.entry("creature:stone_mimic", List.of("1.40.2")),
            Map.entry("item:bandage", List.of("1.41.0")),
            Map.entry("item:padded_cap", List.of("1.41.0")),
            Map.entry("item:gambeson", List.of("1.41.0")),
            Map.entry("item:padded_trousers", List.of("1.41.0")),
            Map.entry("item:padded_boots", List.of("1.41.0")),
            Map.entry("item:bone_mail_coif", List.of("1.41.0")),
            Map.entry("item:bone_mail_shirt", List.of("1.41.0")),
            Map.entry("item:bone_mail_leggings", List.of("1.41.0")),
            Map.entry("item:bone_mail_boots", List.of("1.41.0")),
            Map.entry("item:spirit_weave_hood", List.of("1.41.0")),
            Map.entry("item:spirit_weave_robe", List.of("1.41.0")),
            Map.entry("item:spirit_weave_leggings", List.of("1.41.0")),
            Map.entry("item:spirit_weave_shoes", List.of("1.41.0")),
            Map.entry("item:surgery_table", List.of("1.42.0", "1.44.0", "1.52.0")),
            Map.entry("item:cyber_optics", List.of("1.42.0")),
            Map.entry("item:neural_accelerator", List.of("1.42.0", "1.44.0")),
            Map.entry("item:hydraulic_arms", List.of("1.42.0")),
            Map.entry("item:subdermal_plating", List.of("1.42.0")),
            Map.entry("item:reinforced_tendons", List.of("1.42.0")),
            Map.entry("item:void_key", List.of("1.44.0", "1.45.0", "1.46.0", "1.47.0", "1.48.0", "1.49.0")),
            Map.entry("creature:silhouette", List.of("1.47.0", "1.48.0", "1.57.0", "1.68.0")),
            Map.entry("creature:void_knight", List.of("1.48.0")),
            Map.entry("item:star_atlas", List.of("1.49.0", "1.52.0", "1.57.0", "1.68.0", "1.69.0", "1.76.0", "1.77.0", "1.78.0")),
            Map.entry("item:celestial_key", List.of("1.57.0", "1.68.0")),
            Map.entry("item:seraph_wing", List.of("1.58.0", "1.62.0", "1.75.0", "1.77.0")),
            Map.entry("item:astral_key", List.of("1.68.0")),
            Map.entry("item:archmage_key", List.of("1.77.0")),
            Map.entry("item:archmage_hat", List.of("1.77.0")),
            Map.entry("item:archmage_robe", List.of("1.77.0")),
            Map.entry("item:archmage_trousers", List.of("1.77.0")),
            Map.entry("item:archmage_boots", List.of("1.77.0")),
            Map.entry("creature:island_colossus", List.of("1.78.0", "1.79.0", "1.80.0", "1.81.0", "1.82.0")),
            Map.entry("item:arcane_door", List.of("1.83.0", "1.84.0")),
            Map.entry("item:celestial_arcane_door", List.of("1.84.0")),
            Map.entry("item:infernal_arcane_door", List.of("1.84.0")),
            Map.entry("item:druid_arcane_door", List.of("1.84.0")),
            Map.entry("item:scrap", List.of("1.83.0")),
            Map.entry("item:energy_cell", List.of("1.83.0")),
            Map.entry("item:pulse_pistol", List.of("1.83.0")),
            Map.entry("item:scatter_blaster", List.of("1.83.0")),
            Map.entry("item:plasma_rifle", List.of("1.83.0")),
            Map.entry("item:scanner_eye", List.of("1.83.0")),
            Map.entry("item:rebirth_core", List.of("1.83.0", "1.85.0")),
            Map.entry("item:violet_birch_leaves", List.of("1.86.0")),
            Map.entry("item:violet_birch_sapling", List.of("1.86.0")));

    /** The day each update came out. */
    private static final Map<String, String> DATES = Map.ofEntries(
            Map.entry("1.77.0", "2026-11-30"),
            Map.entry("1.78.0", "2026-12-01"),
            Map.entry("1.79.0", "2026-12-01"),
            Map.entry("1.80.0", "2026-12-01"),
            Map.entry("1.81.0", "2026-12-02"),
            Map.entry("1.82.0", "2026-12-02"),
            Map.entry("1.83.0", "2026-12-03"),
            Map.entry("1.84.0", "2026-12-03"),
            Map.entry("1.85.0", "2026-12-03"),
            Map.entry("1.86.0", "2026-12-21"),
            Map.entry("1.76.0", "2026-11-30"),
            Map.entry("1.75.0", "2026-11-30"),
            Map.entry("1.74.0", "2026-11-30"),
            Map.entry("1.1.0", "2026-10-13"),
            Map.entry("1.2.0", "2026-10-13"),
            Map.entry("1.3.0", "2026-10-14"),
            Map.entry("1.4.0", "2026-10-14"),
            Map.entry("1.4.1", "2026-10-14"),
            Map.entry("1.5.0", "2026-10-14"),
            Map.entry("1.6.0", "2026-10-14"),
            Map.entry("1.7.0", "2026-10-14"),
            Map.entry("1.8.0", "2026-10-15"),
            Map.entry("1.9.0", "2026-10-15"),
            Map.entry("1.10.0", "2026-10-15"),
            Map.entry("1.11.0", "2026-10-15"),
            Map.entry("1.12.0", "2026-10-15"),
            Map.entry("1.13.0", "2026-10-15"),
            Map.entry("1.14.0", "2026-10-15"),
            Map.entry("1.15.0", "2026-10-15"),
            Map.entry("1.16.0", "2026-10-15"),
            Map.entry("1.17.0", "2026-10-15"),
            Map.entry("1.18.0", "2026-10-16"),
            Map.entry("1.18.1", "2026-10-16"),
            Map.entry("1.19.0", "2026-10-16"),
            Map.entry("1.20.0", "2026-10-16"),
            Map.entry("1.21.0", "2026-10-16"),
            Map.entry("1.21.2", "2026-10-16"),
            Map.entry("1.22.0", "2026-10-16"),
            Map.entry("1.23.0", "2026-10-16"),
            Map.entry("1.23.1", "2026-10-16"),
            Map.entry("1.23.2", "2026-10-16"),
            Map.entry("1.24.0", "2026-10-16"),
            Map.entry("1.24.1", "2026-10-16"),
            Map.entry("1.24.3", "2026-10-16"),
            Map.entry("1.25.0", "2026-10-17"),
            Map.entry("1.26.0", "2026-10-17"),
            Map.entry("1.26.1", "2026-10-17"),
            Map.entry("1.28.0", "2026-10-17"),
            Map.entry("1.28.1", "2026-10-17"),
            Map.entry("1.28.2", "2026-10-17"),
            Map.entry("1.28.3", "2026-10-17"),
            Map.entry("1.28.4", "2026-10-17"),
            Map.entry("1.28.5", "2026-10-17"),
            Map.entry("1.28.6", "2026-10-17"),
            Map.entry("1.30.2", "2026-10-17"),
            Map.entry("1.31.0", "2026-10-19"),
            Map.entry("1.31.1", "2026-10-19"),
            Map.entry("1.32.1", "2026-10-19"),
            Map.entry("1.32.2", "2026-10-19"),
            Map.entry("1.32.3", "2026-10-19"),
            Map.entry("1.32.4", "2026-10-19"),
            Map.entry("1.32.5", "2026-10-19"),
            Map.entry("1.33.0", "2026-10-21"),
            Map.entry("1.33.1", "2026-10-21"),
            Map.entry("1.33.2", "2026-10-21"),
            Map.entry("1.34.0", "2026-10-22"),
            Map.entry("1.35.0", "2026-10-27"),
            Map.entry("1.36.0", "2026-10-27"),
            Map.entry("1.37.0", "2026-10-28"),
            Map.entry("1.38.0", "2026-10-28"),
            Map.entry("1.39.0", "2026-10-28"),
            Map.entry("1.39.1", "2026-10-28"),
            Map.entry("1.39.2", "2026-10-29"),
            Map.entry("1.39.3", "2026-10-30"),
            Map.entry("1.40.0", "2026-11-04"),
            Map.entry("1.40.2", "2026-11-04"),
            Map.entry("1.41.0", "2026-11-05"),
            Map.entry("1.42.0", "2026-11-22"),
            Map.entry("1.44.0", "2026-11-22"),
            Map.entry("1.45.0", "2026-11-22"),
            Map.entry("1.46.0", "2026-11-22"),
            Map.entry("1.47.0", "2026-11-23"),
            Map.entry("1.48.0", "2026-11-23"),
            Map.entry("1.49.0", "2026-11-23"),
            Map.entry("1.50.0", "2026-11-23"),
            Map.entry("1.51.0", "2026-11-23"),
            Map.entry("1.52.0", "2026-11-24"),
            Map.entry("1.57.0", "2026-11-25"),
            Map.entry("1.58.0", "2026-11-25"),
            Map.entry("1.59.0", "2026-11-25"),
            Map.entry("1.62.0", "2026-11-25"),
            Map.entry("1.65.0", "2026-11-27"),
            Map.entry("1.66.0", "2026-11-27"),
            Map.entry("1.68.0", "2026-11-29"),
            Map.entry("1.69.0", "2026-11-29"));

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

    /** The kinds of entries in {@link #history}. */
    public static final String CREATURE = "creature";
    public static final String ITEM = "item";

    /**
     * The updates that changed the {@code kind} entry {@code id}, oldest first (the first is when it came); each has the
     * text {@code history.otherside.<kind>.<id>.<version>}. Empty for vanilla creatures; a spawn egg has its update only.
     */
    public static List<String> history(String kind, ResourceLocation id) {
        if (!id.getNamespace().equals(OtherSide.MODID)) {
            return List.of();
        }
        List<String> known = HISTORY.get(kind + ":" + id.getPath());
        if (known != null) {
            return known;
        }
        String version = kind.equals(CREATURE) ? creature(id) : item(id);
        return version != null ? List.of(version) : List.of();
    }

    /** Whether the entry has its own texts ({@code about.otherside.<kind>.<id>} and its history). */
    public static boolean described(String kind, ResourceLocation id) {
        return id.getNamespace().equals(OtherSide.MODID) && HISTORY.containsKey(kind + ":" + id.getPath());
    }

    /** The day {@code version} came out ("2026-10-16"), or null. */
    @Nullable
    public static String date(String version) {
        return DATES.get(version);
    }
}
