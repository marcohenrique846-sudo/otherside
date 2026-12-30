package com.marco.otherside.client.armor;

import net.minecraft.world.entity.EquipmentSlot;

import java.util.List;

/** 1.102.0: the boxes of the Archmage's attire. Written by tools/archmage_1102_model.py from blockbench/archmage.bbmodel: do not edit by hand. */
final class ArchmageParts {

    /** A box of a slot's mesh, on a bone of the wearer (or on a moving group of it), from its own pivot, which is from the bone's. */
    record Part(EquipmentSlot slot, String bone, String group, String name, int u, int v, float x, float y, float z, float w, float h, float d, float grow,
                float px, float py, float pz, float rx, float ry, float rz) {
    }

    static final List<Part> ALL = List.of(
            new Part(EquipmentSlot.HEAD, "head", null, "hood_roof", 98, 0, 0.0F, 0.0F, -3.6F, 1.0F, 6.0F, 8.0F, 0.0F, 0.35F, -11.55F, 0.0F, 0.0F, 0.0F, 1.235F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_roof_left", 0, 18, -1.0F, 0.0F, -3.6F, 1.0F, 6.0F, 8.0F, 0.0F, -0.35F, -11.55F, 0.0F, 0.0F, 0.0F, -1.235F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_roof_trim", 32, 42, 0.0F, 0.0F, -5.6F, 1.0F, 6.0F, 2.0F, 0.14F, 0.35F, -11.55F, 0.0F, 0.0F, 0.0F, 1.235F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_roof_trim_left", 38, 42, -1.0F, 0.0F, -5.6F, 1.0F, 6.0F, 2.0F, 0.14F, -0.35F, -11.55F, 0.0F, 0.0F, 0.0F, -1.235F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_roof_back", 76, 42, 0.0F, 0.0F, 4.4F, 3.0F, 6.0F, 1.0F, 0.0F, 0.35F, -11.55F, 0.0F, 0.0F, 0.0F, 1.235F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_roof_back_left", 84, 42, -3.0F, 0.0F, 4.4F, 3.0F, 6.0F, 1.0F, 0.0F, -0.35F, -11.55F, 0.0F, 0.0F, 0.0F, -1.235F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_side", 38, 0, 0.0F, 0.0F, -3.6F, 1.0F, 8.0F, 8.0F, 0.0F, -4.95F, -9.7F, 0.0F, 0.0F, 0.0F, 0.3323F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_side_left", 56, 0, -1.0F, 0.0F, -3.6F, 1.0F, 8.0F, 8.0F, 0.0F, 4.95F, -9.7F, 0.0F, 0.0F, 0.0F, -0.3323F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_side_trim", 18, 32, 0.0F, 0.0F, -5.6F, 1.0F, 8.0F, 2.0F, 0.12F, -4.95F, -9.7F, 0.0F, 0.0F, 0.0F, 0.3323F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_side_trim_left", 24, 32, -1.0F, 0.0F, -5.6F, 1.0F, 8.0F, 2.0F, 0.12F, 4.95F, -9.7F, 0.0F, 0.0F, 0.0F, -0.3323F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_side_back", 62, 32, 0.0F, 0.0F, 4.4F, 4.0F, 8.0F, 1.0F, 0.03F, -4.95F, -9.7F, 0.0F, 0.0F, 0.0F, 0.3323F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_side_back_left", 72, 32, -4.0F, 0.0F, 4.4F, 4.0F, 8.0F, 1.0F, 0.03F, 4.95F, -9.7F, 0.0F, 0.0F, 0.0F, -0.3323F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_jaw", 50, 18, 0.0F, 0.0F, -3.6F, 1.0F, 4.0F, 8.0F, 0.0F, -7.4F, -2.6F, 0.0F, 0.0F, 0.0F, -0.9894F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_jaw_left", 68, 18, -1.0F, 0.0F, -3.6F, 1.0F, 4.0F, 8.0F, 0.0F, 7.4F, -2.6F, 0.0F, 0.0F, 0.0F, 0.9894F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_jaw_trim", 36, 57, 0.0F, 0.0F, -5.6F, 1.0F, 4.0F, 2.0F, 0.14F, -7.4F, -2.6F, 0.0F, 0.0F, 0.0F, -0.9894F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_jaw_trim_left", 42, 57, -1.0F, 0.0F, -5.6F, 1.0F, 4.0F, 2.0F, 0.14F, 7.4F, -2.6F, 0.0F, 0.0F, 0.0F, 0.9894F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_jaw_back", 114, 57, 0.0F, 0.0F, 4.4F, 3.0F, 4.0F, 1.0F, -0.03F, -7.4F, -2.6F, 0.0F, 0.0F, 0.0F, -0.9894F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_jaw_back_left", 0, 63, -3.0F, 0.0F, 4.4F, 3.0F, 4.0F, 1.0F, -0.03F, 7.4F, -2.6F, 0.0F, 0.0F, 0.0F, 0.9894F),
            new Part(EquipmentSlot.HEAD, "head", null, "hood_back", 0, 32, -4.0F, -4.5F, -0.5F, 8.0F, 9.0F, 1.0F, 0.06F, 0.0F, -5.1F, 4.9F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.HEAD, "head", null, "clasp", 58, 63, -1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F, 0.05F, -3.9F, -1.5F, -5.6F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.HEAD, "head", null, "clasp_left", 64, 63, -1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F, 0.05F, 3.9F, -1.5F, -5.6F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", null, "torso", 74, 0, -4.0F, -6.0F, -2.0F, 8.0F, 12.0F, 4.0F, 0.5F, 0.0F, 6.45F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", null, "scarf", 30, 32, -4.0F, -1.0F, -4.0F, 8.0F, 2.0F, 8.0F, 0.45F, 0.0F, 1.3F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", null, "strap", 0, 68, -5.0F, -0.95F, -0.4F, 10.0F, 2.0F, 1.0F, 0.12F, 0.0F, 4.5F, -3.0F, 0.0F, 0.0F, -0.2269F),
            new Part(EquipmentSlot.CHEST, "body", null, "buckle", 48, 63, -2.03F, -1.5F, -0.5F, 4.0F, 3.0F, 1.0F, 0.1F, -0.72F, 4.25F, -3.5F, 0.0F, 0.0F, -0.2443F),
            new Part(EquipmentSlot.CHEST, "body", null, "sash_rim", 74, 68, -4.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, 0.1F, 0.0F, 6.5F, -2.6F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", null, "capelet", 94, 63, -5.0F, -1.0F, -0.5F, 10.0F, 2.0F, 1.0F, 0.1F, 0.0F, 1.55F, 3.1F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", null, "back_rim", 42, 68, -5.0F, -0.5F, -0.5F, 10.0F, 1.0F, 1.0F, 0.12F, 0.0F, 2.6F, 3.2F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", null, "back_rim_low", 64, 68, -2.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, 0.12F, 0.0F, 3.6F, 3.35F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", "cape", "cape_middle", 0, 0, -3.0F, -8.5F, -0.5F, 6.0F, 17.0F, 1.0F, 0.0F, 0.0F, 11.5F, 3.75F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "body", "cape", "cape_side", 14, 0, 0.0F, 0.0F, -0.5F, 5.0F, 16.0F, 1.0F, -0.06F, -5.3F, 3.0F, 3.7F, 0.0F, 0.0F, 0.1484F),
            new Part(EquipmentSlot.CHEST, "body", "cape", "cape_side_left", 26, 0, -5.0F, 0.0F, -0.5F, 5.0F, 16.0F, 1.0F, -0.06F, 5.3F, 3.0F, 3.7F, 0.0F, 0.0F, -0.1484F),
            new Part(EquipmentSlot.CHEST, "right_arm", null, "sleeve", 86, 18, -2.0F, -3.5F, -2.0F, 4.0F, 7.0F, 4.0F, 0.36F, -1.0F, 0.95F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "left_arm", null, "sleeve_left", 102, 18, -2.0F, -3.5F, -2.0F, 4.0F, 7.0F, 4.0F, 0.36F, 1.0F, 0.95F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "right_arm", null, "pad", 82, 32, -2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F, 0.12F, -1.75F, -1.85F, 0.0F, 0.0F, 0.0F, 0.2967F),
            new Part(EquipmentSlot.CHEST, "left_arm", null, "pad_left", 104, 32, -2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F, 0.12F, 1.75F, -1.85F, 0.0F, 0.0F, 0.0F, -0.2967F),
            new Part(EquipmentSlot.CHEST, "right_arm", null, "pad_rim", 108, 42, -2.05F, -0.5F, -3.0F, 4.0F, 1.0F, 6.0F, 0.16F, -2.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2269F),
            new Part(EquipmentSlot.CHEST, "left_arm", null, "pad_rim_left", 0, 50, -1.95F, -0.5F, -3.0F, 4.0F, 1.0F, 6.0F, 0.16F, 2.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2269F),
            new Part(EquipmentSlot.CHEST, "right_arm", null, "band", 76, 50, -2.0F, -0.5F, -2.5F, 4.0F, 1.0F, 5.0F, 0.2F, -1.7F, 3.2F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "left_arm", null, "band_left", 94, 50, -2.0F, -0.5F, -2.5F, 4.0F, 1.0F, 5.0F, 0.2F, 1.7F, 3.2F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "right_arm", null, "cuff", 44, 42, -2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, 0.52F, -1.0F, 5.3F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "left_arm", null, "cuff_left", 60, 42, -2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, 0.52F, 1.0F, 5.3F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "right_arm", null, "cuff_end", 0, 57, -2.0F, -0.5F, -2.5F, 4.0F, 1.0F, 5.0F, 0.24F, -1.4F, 7.1F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.CHEST, "left_arm", null, "cuff_end_left", 18, 57, -2.0F, -0.5F, -2.5F, 4.0F, 1.0F, 5.0F, 0.24F, 1.4F, 7.1F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "body", null, "waist", 52, 50, -4.0F, -1.5F, -2.0F, 8.0F, 3.0F, 4.0F, 0.36F, 0.0F, 10.5F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "body", null, "belt", 58, 57, -4.0F, -0.5F, -2.0F, 8.0F, 1.0F, 4.0F, 0.86F, 0.0F, 10.4F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "body", null, "diamond", 70, 63, -1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F, 0.12F, 0.0F, 10.9F, -3.7F, 0.0F, 0.0F, 0.7854F),
            new Part(EquipmentSlot.LEGS, "body", null, "diamond_plate", 116, 63, -2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, 0.3F, 0.0F, 10.4F, -3.1F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "body", "tabard", "tabard", 48, 57, -2.0F, -2.5F, -0.5F, 4.0F, 5.0F, 1.0F, -0.2F, 0.0F, 13.9F, -3.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "body", "tabard", "tabard_point", 78, 63, -1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F, -0.24F, 0.0F, 16.25F, -3.0F, 0.0F, 0.0F, 0.7854F),
            new Part(EquipmentSlot.LEGS, "body", "tabard", "tabard_edge", 40, 63, 0.0F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, -0.12F, 0.0F, 18.5F, -3.0F, 0.0F, 0.0F, -0.7854F),
            new Part(EquipmentSlot.LEGS, "body", "tabard", "tabard_edge_left", 44, 63, -1.0F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, -0.12F, 0.0F, 18.5F, -3.0F, 0.0F, 0.0F, 0.7854F),
            new Part(EquipmentSlot.LEGS, "right_leg", null, "trouser", 18, 18, -2.0F, -4.5F, -2.0F, 4.0F, 9.0F, 4.0F, 0.3F, 0.0F, 4.5F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "left_leg", null, "trouser_left", 34, 18, -2.0F, -4.5F, -2.0F, 4.0F, 9.0F, 4.0F, 0.3F, 0.0F, 4.5F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "right_leg", null, "thigh", 20, 50, -2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, 0.72F, 0.0F, 1.4F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "left_leg", null, "thigh_left", 36, 50, -2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, 0.72F, 0.0F, 1.4F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "right_leg", null, "knee_strap", 8, 63, -2.0F, -0.5F, -2.0F, 4.0F, 1.0F, 4.0F, 0.56F, 0.0F, 3.9F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "left_leg", null, "knee_strap_left", 24, 63, -2.0F, -0.5F, -2.0F, 4.0F, 1.0F, 4.0F, 0.56F, 0.0F, 3.9F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "right_leg", null, "knee", 92, 42, -0.5F, -2.0F, -1.5F, 1.0F, 4.0F, 3.0F, 0.1F, -2.55F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.LEGS, "left_leg", null, "knee_left", 100, 42, -0.5F, -2.0F, -1.5F, 1.0F, 4.0F, 3.0F, 0.1F, 2.55F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "right_leg", null, "boot", 0, 42, -2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, 0.44F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "left_leg", null, "boot_left", 16, 42, -2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, 0.44F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "right_leg", null, "boot_cuff", 82, 57, -2.0F, -0.5F, -2.0F, 4.0F, 1.0F, 4.0F, 0.74F, 0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "left_leg", null, "boot_cuff_left", 98, 57, -2.0F, -0.5F, -2.0F, 4.0F, 1.0F, 4.0F, 0.74F, 0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "right_leg", null, "toe", 22, 68, -2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, 0.42F, 0.0F, 11.0F, -2.9F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "left_leg", null, "toe_left", 32, 68, -2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, 0.42F, 0.0F, 11.0F, -2.9F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "right_leg", null, "boot_buckle", 86, 63, -0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, 0.06F, -0.1F, 8.4F, -2.7F, 0.0F, 0.0F, 0.0F),
            new Part(EquipmentSlot.FEET, "left_leg", null, "boot_buckle_left", 90, 63, -0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, 0.06F, 0.1F, 8.4F, -2.7F, 0.0F, 0.0F, 0.0F));

    private ArchmageParts() {
    }
}
