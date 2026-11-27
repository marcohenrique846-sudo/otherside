package com.marco.otherside.tools;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates the Dune Guardian placeholder textures and the Desert Sanctuary structure NBT.
 * Run with {@code ./gradlew generateAssets}. Not part of the regular build, so hand-made
 * textures placed over the placeholders are never overwritten.
 */
public final class AssetGenerator {

    public static final String STRUCTURE = "data/otherside/structure/desert_sanctuary.nbt";

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : "").toAbsolutePath();
        Path resources = root.resolve("src/main/resources");
        writeSafCastle(root, resources);
        if (args.length > 1 && args[1].equals("saf")) {
            // only Saf's castle: ./gradlew generateAssets --args="<project dir> saf"
            return;
        }
        generateGuardianTextures(resources.resolve("assets/otherside/textures/entity"));
        generateSealTexture(resources.resolve("assets/otherside/textures/block"));
        Path nbt = resources.resolve(STRUCTURE);
        CompoundTag structure = buildSanctuary();
        Files.createDirectories(nbt.getParent());
        NbtIo.writeCompressed(structure, nbt);
        Files.createDirectories(root.resolve("gameteststructures"));
        Files.writeString(root.resolve("gameteststructures/desert_sanctuary.snbt"), NbtUtils.structureToSnbt(structure));

        Path entityTextures = resources.resolve("assets/otherside/textures/entity");
        generateAgentTextures(entityTextures);
        generateDroneTextures(entityTextures);
        CompoundTag camp = buildCamp();
        NbtIo.writeCompressed(camp, resources.resolve(CAMP_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/agent_camp.snbt"), NbtUtils.structureToSnbt(camp));

        generateLabTextures(resources);
        CompoundTag lab = buildLab();
        NbtIo.writeCompressed(lab, resources.resolve(LAB_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/flesh_lab.snbt"), NbtUtils.structureToSnbt(lab));

        generateBladeTextures(resources);
        generateButterflyTextures(resources);
        generateSapTextures(resources);
        generateFairyTextures(resources);
        generateTentacleTextures(resources);
        generateSentinelTextures(resources);
        CompoundTag sentinelTemple = buildSentinelTemple();
        NbtIo.writeCompressed(sentinelTemple, resources.resolve(SENTINEL_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/sentinel_temple.snbt"), NbtUtils.structureToSnbt(sentinelTemple));
        CompoundTag flat = buildFlatTestArea();
        NbtIo.writeCompressed(flat, resources.resolve(FLAT_TEST_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/flat17.snbt"), NbtUtils.structureToSnbt(flat));
        CompoundTag temple = buildTemple();
        NbtIo.writeCompressed(temple, resources.resolve(TEMPLE_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/ancestral_sword.snbt"), NbtUtils.structureToSnbt(temple));
        generateBatTextures(root, resources);
        generateSpiritTextures(resources);
        generateSpiritRoots(resources);
        generateNightmareTextures(resources);
        CompoundTag pit = buildNightmarePit();
        NbtIo.writeCompressed(pit, resources.resolve(NIGHTMARE_STRUCTURE));
        CompoundTag house = buildAbandonedHouse();
        NbtIo.writeCompressed(house, resources.resolve(HOUSE_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/abandoned_house.snbt"), NbtUtils.structureToSnbt(house));
        Files.writeString(root.resolve("gameteststructures/nightmare_pit.snbt"), NbtUtils.structureToSnbt(pit));
        generateDummyTextures(resources);
        System.out.println("Assets generated in " + resources);
    }

    // ------------------------------------------------------------------
    // Agent B-75 textures
    // ------------------------------------------------------------------

    /** Emissive maps derived from the bright, saturated pixels (visor, lights) of the Blockbench texture. */
    private static void generateAgentTextures(Path dir) throws IOException {
        BufferedImage base = ImageIO.read(dir.resolve("agent_b75.png").toFile());
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage glow = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        BufferedImage enraged = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = base.getRGB(x, y);
                if ((argb >>> 24) < 128) {
                    continue;
                }
                int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                if (max >= 200 && max - min >= 60) {
                    glow.setRGB(x, y, argb | 0xFF000000);
                    int heat = 40 + (max - 200);
                    enraged.setRGB(x, y, 0xFF000000 | (255 << 16) | (Math.min(255, heat) << 8) | 20);
                }
            }
        }
        ImageIO.write(glow, "PNG", dir.resolve("agent_b75_glow.png").toFile());
        ImageIO.write(enraged, "PNG", dir.resolve("agent_b75_glow_enraged.png").toFile());

        // Shield: hexagon grid on transparent background (scrolled by the energy swirl render type)
        BufferedImage shield = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = shield.createGraphics();
        g.setColor(new Color(120, 220, 255));
        for (int row = -1; row < 6; row++) {
            for (int col = -1; col < 5; col++) {
                int cx = col * 16 + (row % 2 == 0 ? 0 : 8);
                int cy = row * 12;
                int[] xs = new int[6];
                int[] ys = new int[6];
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI / 3.0D * i + Math.PI / 6.0D;
                    xs[i] = (int) Math.round(cx + Math.cos(a) * 7.0D);
                    ys[i] = (int) Math.round(cy + Math.sin(a) * 7.0D);
                }
                g.drawPolygon(xs, ys, 6);
            }
        }
        g.dispose();
        ImageIO.write(shield, "PNG", dir.resolve("agent_b75_shield.png").toFile());
    }

    /** Placeholder drone texture (flat colours per box) and its glowing eye. */
    private static void generateDroneTextures(Path dir) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        box(g, 0, 0, 6, 3, 6, new Color(52, 56, 64));     // core
        box(g, 0, 9, 2, 1, 1, new Color(200, 30, 30));    // eye
        box(g, 12, 12, 1, 1, 3, new Color(30, 30, 34));   // cannon
        box(g, 0, 12, 1, 1, 5, new Color(90, 94, 100));   // arms
        box(g, 0, 18, 5, 0, 5, new Color(150, 155, 160)); // rotors
        g.setColor(new Color(255, 176, 0));               // status light on top
        g.fillRect(8, 2, 2, 2);
        g.dispose();
        ImageIO.write(img, "PNG", dir.resolve("agent_drone.png").toFile());

        BufferedImage glow = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gg = glow.createGraphics();
        gg.setColor(new Color(255, 40, 40));
        gg.fillRect(0, 9, 6, 2);
        gg.setColor(new Color(255, 176, 0));
        gg.fillRect(8, 2, 2, 2);
        gg.dispose();
        ImageIO.write(glow, "PNG", dir.resolve("agent_drone_glow.png").toFile());
    }

    // ------------------------------------------------------------------
    // Structure: Agent B-75 desert camp (the boss sits by the campfire)
    // ------------------------------------------------------------------

    public static final String CAMP_STRUCTURE = "data/otherside/structure/agent_camp.nbt";
    public static final int CAMP_SIZE = 25;
    public static final int CAMP_HEIGHT = 8;
    public static final int[] AGENT_SEAT = {12, 1, 15};

    private static final String CAMP_LOOT = "otherside:chests/agent_camp";

    public static CompoundTag buildCamp() {
        StructureBuilder s = new StructureBuilder(CAMP_SIZE, CAMP_HEIGHT, CAMP_SIZE);

        // Flatten: sand floor, air above
        for (int x = 0; x < CAMP_SIZE; x++) {
            for (int z = 0; z < CAMP_SIZE; z++) {
                s.set(x, 0, z, "minecraft:sand");
                for (int y = 1; y < CAMP_HEIGHT; y++) {
                    s.set(x, y, z, AIR);
                }
            }
        }

        // Campfire with log benches; the agent sits on the south side facing the fire
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 2) {
                    s.set(12 + dx, 0, 12 + dz, "minecraft:coarse_dirt");
                }
            }
        }
        s.set(12, 1, 12, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        for (int x = 11; x <= 13; x++) {
            s.set(x, 1, 9, "minecraft:stripped_spruce_log[axis=x]");
        }
        for (int z = 11; z <= 13; z++) {
            s.set(9, 1, z, "minecraft:stripped_spruce_log[axis=z]");
        }

        // Field lab next to the fire
        s.set(15, 1, 11, "minecraft:crafting_table");
        s.set(15, 1, 12, "minecraft:brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]");
        s.set(15, 1, 13, "minecraft:cartography_table");

        // Two military tents
        tent(s, 2, 2, "minecraft:green_wool");
        s.set(4, 1, 3, "minecraft:red_bed[facing=north,occupied=false,part=head]");
        s.set(4, 1, 4, "minecraft:red_bed[facing=north,occupied=false,part=foot]");
        s.setWithLoot(5, 1, 7, "minecraft:chest[facing=west,type=single,waterlogged=false]", "minecraft:chest", CAMP_LOOT);
        s.set(4, 2, 6, "minecraft:lantern[hanging=true,waterlogged=false]");

        tent(s, 18, 2, "minecraft:light_gray_wool");
        s.setWithLoot(19, 1, 3, "minecraft:barrel[facing=up,open=false]", "minecraft:barrel", CAMP_LOOT);
        s.set(20, 1, 3, "minecraft:smithing_table");
        s.setWithLoot(21, 1, 3, "minecraft:barrel[facing=up,open=false]", "minecraft:barrel", CAMP_LOOT);
        s.set(20, 2, 6, "minecraft:lantern[hanging=true,waterlogged=false]");

        // Supply crates
        s.setWithLoot(8, 1, 4, "minecraft:barrel[facing=north,open=false]", "minecraft:barrel", CAMP_LOOT);
        s.set(9, 1, 4, "minecraft:barrel[facing=north,open=false]");
        s.set(8, 2, 4, "minecraft:barrel[facing=up,open=false]");

        // Radar mast
        for (int x = 4; x <= 6; x++) {
            for (int z = 17; z <= 19; z++) {
                s.set(x, 0, z, "minecraft:smooth_stone");
            }
        }
        for (int y = 1; y <= 4; y++) {
            s.set(5, y, 18, "minecraft:iron_bars[east=false,north=false,south=false,waterlogged=false,west=false]");
        }
        s.set(5, 5, 18, "minecraft:iron_block");
        String dish = "minecraft:daylight_detector[inverted=false,power=0]";
        s.set(4, 5, 18, dish);
        s.set(6, 5, 18, dish);
        s.set(5, 5, 17, dish);
        s.set(5, 5, 19, dish);
        s.set(5, 6, 18, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]");

        // Crashed drop pod with a smoking wreck beside it
        for (int x = 16; x <= 22; x++) {
            for (int z = 15; z <= 22; z++) {
                s.set(x, 0, z, "minecraft:smooth_stone");
            }
        }
        for (int x = 17; x <= 21; x++) {
            for (int z = 16; z <= 21; z++) {
                for (int y = 1; y <= 4; y++) {
                    boolean wall = x == 17 || x == 21 || z == 16 || z == 21 || y == 4;
                    s.set(x, y, z, wall ? (y == 4 ? "minecraft:light_gray_concrete" : "minecraft:white_concrete") : AIR);
                }
            }
        }
        s.set(17, 2, 18, "minecraft:light_blue_stained_glass");
        s.set(17, 2, 19, "minecraft:light_blue_stained_glass");
        s.set(21, 2, 18, "minecraft:light_blue_stained_glass");
        s.set(21, 2, 19, "minecraft:light_blue_stained_glass");
        s.set(19, 1, 16, AIR);
        s.set(19, 2, 16, AIR);
        s.set(19, 4, 18, "minecraft:sea_lantern");
        s.set(18, 1, 20, "minecraft:iron_block");
        s.setWithLoot(20, 1, 20, "minecraft:chest[facing=west,type=single,waterlogged=false]", "minecraft:chest", CAMP_LOOT);
        s.set(23, 0, 22, "minecraft:hay_block[axis=y]");
        s.set(23, 1, 22, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]");

        // Lamp posts
        int[][] posts = {{8, 8}, {16, 8}, {8, 16}, {16, 16}};
        for (int[] p : posts) {
            s.set(p[0], 1, p[1], "minecraft:oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
            s.set(p[0], 2, p[1], "minecraft:oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
            s.set(p[0], 3, p[1], "minecraft:lantern[hanging=false,waterlogged=false]");
        }

        // Sandbag barricades
        String sandbag = "minecraft:cut_sandstone_slab[type=bottom,waterlogged=false]";
        for (int i = 8; i <= 16; i++) {
            s.set(i, 1, 0, sandbag);
            s.set(i, 1, 24, sandbag);
        }
        for (int i = 10; i <= 14; i++) {
            s.set(0, 1, i, sandbag);
            s.set(24, 1, i, sandbag);
        }

        // The boss itself, powered down at the campfire
        CompoundTag agent = new CompoundTag();
        agent.putString("id", "otherside:agent_b75");
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(180.0F));
        rotation.add(FloatTag.valueOf(0.0F));
        agent.put("Rotation", rotation);
        agent.putBoolean("PersistenceRequired", true);
        s.addEntity(AGENT_SEAT[0] + 0.5D, AGENT_SEAT[1], AGENT_SEAT[2] + 0.5D, agent);

        return s.build();
    }

    // ------------------------------------------------------------------
    // Flesh Lab: containment cages, keycard readers and research logs
    // ------------------------------------------------------------------

    public static final String LAB_STRUCTURE = "data/otherside/structure/flesh_lab.nbt";
    public static final int LAB_X = 23;
    public static final int LAB_Y = 10;
    public static final int LAB_Z = 19;
    /** Readers of the six cages (x, y, z); the last one (cage 6) is the "escaped" cage, left open. */
    public static final int[][] LAB_READERS = {{4, 2, 6}, {4, 2, 10}, {4, 2, 14}, {18, 2, 6}, {18, 2, 10}, {18, 2, 14}};

    private static final String LAB_LOOT = "otherside:chests/flesh_lab";
    private static final String GLASS = "otherside:cage_glass[door=false,open=false]";
    private static final String DOOR_CLOSED = "otherside:cage_glass[door=true,open=false]";
    private static final String DOOR_OPEN = "otherside:cage_glass[door=true,open=true]";

    public static CompoundTag buildLab() {
        StructureBuilder s = new StructureBuilder(LAB_X, LAB_Y, LAB_Z);

        // Building shell: x 0..22, z 2..18, floor y0, walls y1..5, roof y6
        for (int x = 0; x < LAB_X; x++) {
            for (int z = 2; z < LAB_Z; z++) {
                boolean wallX = x == 0 || x == LAB_X - 1;
                boolean wallZ = z == 2 || z == LAB_Z - 1;
                s.set(x, 0, z, wallX || wallZ ? "minecraft:smooth_stone" : "minecraft:polished_andesite");
                for (int y = 1; y < LAB_Y; y++) {
                    s.set(x, y, z, AIR);
                }
                if (wallX || wallZ) {
                    for (int y = 1; y <= 5; y++) {
                        String wall = (wallX && wallZ) ? "minecraft:gray_concrete"
                                : y == 1 ? "minecraft:light_gray_concrete" : "minecraft:white_concrete";
                        s.set(x, y, z, wall);
                    }
                    s.set(x, 7, z, "minecraft:smooth_stone_slab[type=bottom,waterlogged=false]");
                }
                boolean lamp = (x == 2 || x == 7 || x == 11 || x == 15 || x == 20) && (z == 4 || z == 8 || z == 12 || z == 16);
                s.set(x, 6, z, wallX || wallZ ? "minecraft:smooth_stone" : lamp ? "minecraft:sea_lantern" : "minecraft:white_concrete");
            }
        }
        // Windows
        for (int x : new int[]{6, 7, 8, 14, 15, 16}) {
            for (int y = 2; y <= 3; y++) {
                s.set(x, y, 2, "minecraft:light_gray_stained_glass");
                s.set(x, y, LAB_Z - 1, "minecraft:light_gray_stained_glass");
            }
        }
        // Hazard stripes in front of the cages
        for (int z = 3; z <= 15; z++) {
            String stripe = z % 2 == 0 ? "minecraft:yellow_concrete" : "minecraft:black_concrete";
            s.set(5, 0, z, stripe);
            s.set(17, 0, z, stripe);
        }

        // Entrance porch with awning and an iron door opened by pressure plates
        for (int x = 8; x <= 14; x++) {
            for (int z = 0; z <= 1; z++) {
                s.set(x, 0, z, "minecraft:polished_andesite");
                for (int y = 1; y <= 2; y++) {
                    s.set(x, y, z, AIR);
                }
                s.set(x, 3, z, "minecraft:smooth_stone_slab[type=bottom,waterlogged=false]");
            }
        }
        s.set(9, 2, 0, "minecraft:lantern[hanging=true,waterlogged=false]");
        s.set(13, 2, 0, "minecraft:lantern[hanging=true,waterlogged=false]");
        s.set(11, 1, 2, "minecraft:iron_door[facing=south,half=lower,hinge=left,open=false,powered=false]");
        s.set(11, 2, 2, "minecraft:iron_door[facing=south,half=upper,hinge=left,open=false,powered=false]");
        s.set(11, 1, 1, "minecraft:polished_blackstone_pressure_plate[powered=false]");
        s.set(11, 1, 3, "minecraft:polished_blackstone_pressure_plate[powered=false]");

        // Six glass cages, three on each side
        for (int side = 0; side < 2; side++) {
            for (int cage = 0; cage < 3; cage++) {
                boolean escaped = side == 1 && cage == 2;
                buildCage(s, side == 0, 4 + cage * 4, escaped);
            }
        }

        // Central lab: two benches and a dissection table
        for (int z = 6; z <= 10; z++) {
            s.set(8, 1, z, "minecraft:polished_diorite_slab[type=top,waterlogged=false]");
            s.set(14, 1, z, "minecraft:polished_diorite_slab[type=top,waterlogged=false]");
        }
        s.set(8, 2, 6, "minecraft:brewing_stand[has_bottle_0=true,has_bottle_1=false,has_bottle_2=true]");
        s.set(8, 2, 8, "minecraft:red_stained_glass");
        s.set(8, 2, 10, "minecraft:lime_stained_glass");
        s.set(14, 2, 6, "minecraft:cauldron");
        s.set(14, 2, 8, "minecraft:red_stained_glass");
        s.set(14, 2, 10, "minecraft:brewing_stand[has_bottle_0=false,has_bottle_1=true,has_bottle_2=true]");
        for (int z = 7; z <= 9; z++) {
            s.set(11, 1, z, "minecraft:iron_block");
            s.set(11, 2, z, z == 8 ? "minecraft:red_carpet" : "minecraft:white_carpet");
        }
        s.set(10, 1, 9, "minecraft:bone_block[axis=y]");
        s.set(12, 1, 7, "minecraft:red_carpet");
        lectern(s, 11, 1, 11, "north", REPORT_GROWTH);

        // Office: bookshelves, desk, second lectern, security locker
        for (int z = 16; z <= 17; z++) {
            for (int y = 1; y <= 3; y++) {
                s.set(1, y, z, "minecraft:bookshelf");
            }
        }
        s.set(5, 1, 17, "minecraft:spruce_slab[type=top,waterlogged=false]");
        s.set(6, 1, 17, "minecraft:spruce_slab[type=top,waterlogged=false]");
        s.set(5, 1, 16, "minecraft:spruce_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");
        s.set(6, 2, 17, "minecraft:potted_dead_bush");
        lectern(s, 3, 1, 16, "east", REPORT_MUTATION);
        CompoundTag locker = new CompoundTag();
        locker.putString("id", "minecraft:chest");
        ListTag items = new ListTag();
        CompoundTag card = new CompoundTag();
        card.putByte("Slot", (byte) 13);
        card.putString("id", "otherside:lab_keycard");
        card.putInt("count", 1);
        items.add(card);
        String[][] lockerBooks = {REPORT_DIVISION, SECURITY_LOG, ACCESS_PROTOCOL};
        for (int i = 0; i < lockerBooks.length; i++) {
            CompoundTag book = book(lockerBooks[i]);
            book.putByte("Slot", (byte) (i * 2));
            items.add(book);
        }
        locker.put("Items", items);
        s.setWithNbt(21, 1, 16, "minecraft:chest[facing=west,type=single,waterlogged=false]", locker);
        s.set(21, 2, 16, "minecraft:iron_trapdoor[facing=west,half=bottom,open=false,powered=false,waterlogged=false]");
        s.setWithLoot(21, 1, 17, "minecraft:barrel[facing=up,open=false]", "minecraft:barrel", LAB_LOOT);
        s.setWithLoot(15, 1, 17, "minecraft:chest[facing=north,type=single,waterlogged=false]", "minecraft:chest", LAB_LOOT);
        s.set(18, 1, 17, "minecraft:water_cauldron[level=2]");
        s.set(19, 1, 17, "minecraft:smoker[facing=north,lit=false]");

        // Roof: antenna and vents
        for (int y = 7; y <= 9; y++) {
            s.set(18, y, 15, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]");
        }
        s.set(5, 7, 14, "minecraft:iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]");
        s.set(6, 7, 14, "minecraft:iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]");

        // Subjects
        String east = "-90", west = "90";
        addSubject(s, "otherside:flesh_fish", 1.6D, 4.6D, east, 0);
        addSubject(s, "otherside:flesh_fish", 2.7D, 6.4D, east, 0);
        addSubject(s, "otherside:flesh_fish", 2.5D, 9.5D, east, 3);
        addSubject(s, "otherside:flesh_rat", 2.5D, 13.5D, east, -1);
        addSubject(s, "otherside:flesh_rat", 20.5D, 5.5D, west, -1);
        addSubject(s, "otherside:flesh_fish", 19.6D, 8.6D, west, 1);
        addSubject(s, "otherside:flesh_fish", 21.4D, 9.5D, west, 1);
        addSubject(s, "otherside:flesh_fish", 20.2D, 10.4D, west, 1);
        return s.build();
    }

    /** A 3x3x3 glass cell against the outer wall, with a 2-high door and a keycard reader facing the corridor. */
    private static void buildCage(StructureBuilder s, boolean left, int z0, boolean escaped) {
        int back = left ? 1 : 21;
        int step = left ? 1 : -1;
        int front = back + step * 3;
        for (int i = 0; i < 3; i++) {
            int x = back + step * i;
            for (int z = z0; z <= z0 + 2; z++) {
                s.set(x, 0, z, "minecraft:light_gray_concrete");
                s.set(x, 4, z, GLASS);
            }
            for (int y = 1; y <= 4; y++) {
                s.set(x, y, z0 - 1, GLASS);
                s.set(x, y, z0 + 3, GLASS);
            }
        }
        for (int z = z0 - 1; z <= z0 + 3; z++) {
            for (int y = 1; y <= 4; y++) {
                s.set(front, y, z, GLASS);
            }
        }
        int doorZ = z0 + 1;
        s.set(front, 1, doorZ, escaped ? DOOR_OPEN : DOOR_CLOSED);
        s.set(front, 2, doorZ, escaped ? DOOR_OPEN : DOOR_CLOSED);
        s.set(front, 2, z0 + 2, "otherside:keycard_reader[facing=" + (left ? "east" : "west") + ",unlocked=" + escaped + "]");
        // Blood on the floor
        s.set(back, 1, z0, "minecraft:red_carpet");
        s.set(back + step, 1, z0 + 2, "minecraft:red_carpet");
        if (escaped) {
            s.set(back + step, 1, z0, "minecraft:red_carpet");
            s.set(front + step, 1, doorZ, "minecraft:red_carpet");
            s.set(front + step * 2, 1, doorZ + 1, "minecraft:red_carpet");
            s.set(back, 1, z0 + 2, "minecraft:bone_block[axis=y]");
        }
    }

    private static void addSubject(StructureBuilder s, String id, double x, double z, String yaw, int growthStage) {
        CompoundTag mob = new CompoundTag();
        mob.putString("id", id);
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(Float.parseFloat(yaw)));
        rotation.add(FloatTag.valueOf(0.0F));
        mob.put("Rotation", rotation);
        mob.putBoolean("PersistenceRequired", true);
        if (growthStage >= 0) {
            mob.putInt("GrowthStage", growthStage);
        }
        s.addEntity(x, 1.0D, z, mob);
    }

    private static void lectern(StructureBuilder s, int x, int y, int z, String facing, String[] report) {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", "minecraft:lectern");
        nbt.put("Book", book(report));
        nbt.putInt("Page", 0);
        s.setWithNbt(x, y, z, "minecraft:lectern[facing=" + facing + ",has_book=true,powered=false]", nbt);
    }

    /** Written book item NBT (1.21 components). report[0] = title, report[1] = author, rest = pages. */
    private static CompoundTag book(String[] report) {
        CompoundTag content = new CompoundTag();
        content.putString("title", report[0]);
        content.putString("author", report[1]);
        content.putBoolean("resolved", true);
        ListTag pages = new ListTag();
        for (int i = 2; i < report.length; i++) {
            pages.add(net.minecraft.nbt.StringTag.valueOf(new com.google.gson.JsonPrimitive(report[i]).toString()));
        }
        content.put("pages", pages);
        CompoundTag components = new CompoundTag();
        components.put("minecraft:written_book_content", content);
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:written_book");
        stack.putInt("count", 1);
        stack.put("components", components);
        return stack;
    }

    private static final String[] REPORT_GROWTH = {
            "Relatorio FF-01", "Dra. Helena Vasquez",
            "PROJETO CARNE VIVA\nRelatório FF-01\n\nEspécime: Flesh Fish\nOrigem: carcaças de porco (20% dos casos).\n\nAtaca qualquer ser vivo, exceto outros da mesma espécie.",
            "TESTE DE CRESCIMENTO\n\nPresa 1: maior, +6 vida\nPresa 2: maior, +6 vida\nPresa 3: maior, +6 vida\nPresa 4+: não cresce mais.\n\nVida: 16 > 34\nDano: 4 > 8,5",
            "OBSERVAÇÃO\n\nO crescimento para no 3º estágio. Depois disso a biomassa extra é acumulada de outra forma...\n\nVer relatório FF-02."
    };
    private static final String[] REPORT_DIVISION = {
            "Relatorio FF-02", "Dra. Helena Vasquez",
            "RELATÓRIO FF-02\nDivisão celular\n\nNa 4ª presa o espécime libera a biomassa acumulada.\n\nTestes: 10\nDuplicações: 7\nAnomalias: 3 (ver FR-01)",
            "DUPLICAÇÃO\n\nUm novo Flesh Fish (estágio 0) se separa do corpo e já nasce caçando o mesmo alvo.\n\nO contador de presas zera: a cada 4 presas, nova divisão.",
            "AVISO\n\nCom mais de 12 indivíduos por perto a divisão não acontece.\n\nManter grupos pequenos nas jaulas."
    };
    private static final String[] REPORT_MUTATION = {
            "Relatorio FR-01", "Dra. Helena Vasquez",
            "RELATÓRIO FR-01\nAnomalia: MUTAÇÃO\n\nEm 3 de 10 testes, a 4ª presa não gerou divisão.\n\nO espécime parou, convulsionou por ~2,5s e o corpo se rompeu.",
            "Do interior saiu um novo organismo, apelidado de FLESH RAT.\n\nVida: 50\nDano: 9\nArmadura: 4\nSalta sobre a presa.",
            "Flesh Rats e Flesh Fish não se atacam. Cooperação?\n\nRecomendo jaulas individuais de vidro reforçado para cada rato."
    };
    private static final String[] SECURITY_LOG = {
            "Diario de Seguranca", "Guarda R. Mendes",
            "DIA 12\nO rato da jaula 6 ficou batendo no vidro a noite toda.\n\nDIA 13\nAlguém esqueceu o cartão encostado no leitor da jaula 6.",
            "DIA 14\nJaula 6 vazia. Sangue no corredor.\nNinguém sabe onde o espécime está.\n\nDIA 15\nEvacuação. Deixei o cartão no armário."
    };
    private static final String[] ACCESS_PROTOCOL = {
            "Protocolo de Acesso", "Setor de Seguranca",
            "PROTOCOLO DE CONTENÇÃO\n\n1. Use o CARTÃO DE ACESSO no leitor ao lado da porta da jaula.\n2. Luz verde: jaula aberta.\n3. Use de novo para trancar.",
            "4. NUNCA abra uma jaula sem armadura.\n5. Não alimente os espécimes: eles crescem e se multiplicam.\n6. Devolva o cartão ao armário de segurança."
    };

    // ------------------------------------------------------------------
    // Flesh Lab textures (placeholders)
    // ------------------------------------------------------------------

    private static void generateLabTextures(Path resources) throws IOException {
        Path blocks = resources.resolve("assets/otherside/textures/block");
        Path items = resources.resolve("assets/otherside/textures/item");
        Files.createDirectories(blocks);
        Files.createDirectories(items);

        BufferedImage glass = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = glass.createGraphics();
        g.setColor(new Color(170, 230, 240, 55));
        g.fillRect(0, 0, 16, 16);
        g.setColor(new Color(220, 250, 255, 120));
        for (int i = 0; i < 5; i++) {
            g.fillRect(3 + i, 9 - i, 1, 1);
            g.fillRect(8 + i, 12 - i, 1, 1);
        }
        g.setColor(new Color(150, 160, 170, 255));
        g.drawRect(0, 0, 15, 15);
        g.setColor(new Color(90, 100, 110, 255));
        g.fillRect(0, 0, 1, 1);
        g.fillRect(15, 0, 1, 1);
        g.fillRect(0, 15, 1, 1);
        g.fillRect(15, 15, 1, 1);
        g.dispose();
        ImageIO.write(glass, "png", blocks.resolve("cage_glass.png").toFile());

        ImageIO.write(readerTexture(null), "png", blocks.resolve("keycard_reader_side.png").toFile());
        ImageIO.write(readerTexture(null), "png", blocks.resolve("keycard_reader_top.png").toFile());
        ImageIO.write(readerTexture(new Color(230, 40, 30)), "png", blocks.resolve("keycard_reader_front.png").toFile());
        ImageIO.write(readerTexture(new Color(40, 230, 70)), "png", blocks.resolve("keycard_reader_front_unlocked.png").toFile());

        BufferedImage card = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        g = card.createGraphics();
        g.setColor(new Color(235, 238, 240));
        g.fillRect(1, 4, 14, 9);
        g.setColor(new Color(40, 90, 200));
        g.fillRect(1, 4, 14, 2);
        g.setColor(new Color(222, 180, 52));
        g.fillRect(3, 7, 3, 3);
        g.setColor(new Color(150, 20, 20));
        g.fillRect(8, 8, 5, 1);
        g.fillRect(8, 10, 4, 1);
        g.setColor(new Color(90, 95, 100));
        g.drawRect(1, 4, 13, 8);
        g.dispose();
        ImageIO.write(card, "png", items.resolve("lab_keycard.png").toFile());
    }

    /** Dark metal panel; with an LED colour it becomes the front with card slot, screen and status light. */
    private static BufferedImage readerTexture(Color led) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(70, 74, 80));
        g.fillRect(0, 0, 16, 16);
        g.setColor(new Color(95, 100, 108));
        g.drawRect(0, 0, 15, 15);
        g.setColor(new Color(50, 53, 58));
        g.drawRect(1, 1, 13, 13);
        if (led != null) {
            g.setColor(new Color(20, 22, 25));
            g.fillRect(3, 3, 10, 4);
            g.setColor(new Color(0, 200, 230));
            g.fillRect(4, 4, 8, 2);
            g.setColor(new Color(10, 10, 12));
            g.fillRect(3, 9, 10, 1);
            g.setColor(led);
            g.fillRect(7, 11, 2, 2);
        } else {
            g.setColor(new Color(55, 58, 63));
            for (int y = 4; y <= 11; y += 3) {
                g.fillRect(4, y, 8, 1);
            }
        }
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------
    // Stone Temple: the Ancient Blade's arena, the ancestral prison built by hand
    // ------------------------------------------------------------------

    public static final String TEMPLE_STRUCTURE = "data/otherside/structure/ancestral_sword.nbt";
    /** The ancestral prison as built by hand (src/test/resources/structures/ancestral_prison.nbt). */
    public static final String TEMPLE_SOURCE = "/structures/ancestral_prison.nbt";
    /** The middle of the round arena (the top of the dais). */
    public static final int TEMPLE_CENTER = 31;
    /** How tall the arena is (the hand-built one is 8 blocks; the rest is air). */
    public static final int TEMPLE_HEIGHT = 16;
    /** Where the blade stands (feet): planted in the dais in the middle. */
    public static final double[] BLADE_SPOT = {31.5D, 2.0D, 31.5D};

    private static final String TEMPLE_LOOT = "otherside:chests/stone_temple";

    /**
     * The hand-built ancestral prison (a round open arena, two rings of basalt columns with candles, a raised dais in the
     * middle) with the Ancient Blade planted in the dais, the chronicle on a lectern and two chests on the path north of
     * it. The air around the round floor is left out, so the land outside the arena stays as it was.
     */
    public static CompoundTag buildTemple() throws IOException {
        CompoundTag source;
        try (var in = AssetGenerator.class.getResourceAsStream(TEMPLE_SOURCE)) {
            if (in == null) {
                throw new IOException("Missing " + TEMPLE_SOURCE);
            }
            source = NbtIo.readCompressed(in, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        }
        ListTag size = source.getList("size", Tag.TAG_INT);
        int sx = size.getInt(0);
        int built = size.getInt(1);
        // taller than built: the air over the floor clears trees growing in the arena (and leaves the blade room to fly)
        int sy = Math.max(built, TEMPLE_HEIGHT);
        int sz = size.getInt(2);
        List<String> palette = new ArrayList<>();
        for (Tag t : source.getList("palette", Tag.TAG_COMPOUND)) {
            CompoundTag state = (CompoundTag) t;
            StringBuilder name = new StringBuilder(state.getString("Name"));
            CompoundTag props = state.getCompound("Properties");
            if (!props.isEmpty()) {
                // sorted, so the same state always reads the same
                name.append('[').append(String.join(",", new java.util.TreeSet<>(props.getAllKeys()).stream()
                        .map(k -> k + "=" + props.getString(k)).toList())).append(']');
            }
            palette.add(name.toString());
        }
        ListTag blocks = source.getList("blocks", Tag.TAG_COMPOUND);
        boolean[][] floor = new boolean[sx][sz];
        for (Tag t : blocks) {
            ListTag pos = ((CompoundTag) t).getList("pos", Tag.TAG_INT);
            if (pos.getInt(1) == 0 && !AIR.equals(palette.get(((CompoundTag) t).getInt("state")))) {
                floor[pos.getInt(0)][pos.getInt(2)] = true;
            }
        }
        // only the arena (its floor and the air over it): what lies around the round floor is left as it was
        StructureBuilder s = new StructureBuilder(sx, sy, sz);
        for (Tag t : blocks) {
            CompoundTag block = (CompoundTag) t;
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            if (floor[pos.getInt(0)][pos.getInt(2)]) {
                s.set(pos.getInt(0), pos.getInt(1), pos.getInt(2), palette.get(block.getInt("state")));
            }
        }
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                for (int y = built; y < sy && floor[x][z]; y++) {
                    s.set(x, y, z, AIR);
                }
            }
        }
        int c = TEMPLE_CENTER;
        lectern(s, c, 1, c - 6, "north", BLADE_CHRONICLE);
        s.setWithLoot(c - 2, 1, c - 5, "minecraft:chest[facing=north,type=single,waterlogged=false]", "minecraft:chest", TEMPLE_LOOT);
        s.setWithLoot(c + 2, 1, c - 5, "minecraft:chest[facing=north,type=single,waterlogged=false]", "minecraft:chest", TEMPLE_LOOT);

        // The boss: planted in the dais
        CompoundTag blade = new CompoundTag();
        blade.putString("id", "otherside:ancient_blade");
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(180.0F));
        rotation.add(FloatTag.valueOf(0.0F));
        blade.put("Rotation", rotation);
        blade.putBoolean("PersistenceRequired", true);
        s.addEntity(BLADE_SPOT[0], BLADE_SPOT[1], BLADE_SPOT[2], blade);

        return s.build();
    }

    private static final String[] BLADE_CHRONICLE = {
            "Cronica da Lamina", "Irmao Aldric",
            "CRÔNICA DA LÂMINA\n\nForjada para um rei que nunca voltou da guerra, a lâmina bebeu almas demais e ganhou vontade própria.\n\nNós a cravamos na pedra deste templo.",
            "Quem a arranca da pedra a desperta. Ela voa e luta sozinha, e não descansa até que o desafiante caia.\n\nSe ninguém restar, ela volta a se cravar no altar, inteira de novo.",
            "O QUE APRENDEMOS\n\n- Quando ela investe e acerta uma coluna, a parede ou o chão, fica presa por alguns instantes. É a hora de golpear.\n- Círculos de fogo azul no chão: lâminas cairão do céu.",
            "- Quando ela sobe e marca o chão, vai despencar de ponta. Saia de baixo!\n- Ferida pela metade, ela arde em fúria e fica mais rápida.\n\nQue os deuses guardem quem a desafiar."
    };

    private static final Color STEEL = new Color(184, 192, 202);
    private static final Color STEEL_LIGHT = new Color(222, 228, 236);
    private static final Color STEEL_DARK = new Color(110, 118, 130);
    private static final Color IRON_DARK = new Color(58, 60, 68);
    private static final Color LEATHER = new Color(96, 60, 36);
    private static final Color RUNE_ENGRAVED = new Color(44, 96, 116);

    /** Rune pixels (x, y) on the front and back faces of the blade box; shared by the base and glow textures. */
    private static java.util.List<int[]> bladeRunes() {
        java.util.List<int[]> runes = new java.util.ArrayList<>();
        for (int face : new int[]{1, 6}) {
            for (int y = 20; y <= 45; y += 4) {
                runes.add(new int[]{face + 1, y});
                runes.add(new int[]{face + 2, y + 1});
                if ((y / 4) % 2 == 0) {
                    runes.add(new int[]{face + 1, y + 2});
                } else {
                    runes.add(new int[]{face + 2, y + 2});
                }
            }
        }
        return runes;
    }

    private static void generateBladeTextures(Path resources) throws IOException {
        Path entity = resources.resolve("assets/otherside/textures/entity");
        Files.createDirectories(entity);
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        box(g, 0, 0, 4, 3, 4, IRON_DARK);       // pommel
        g.setColor(GOLD);
        g.fillRect(0, 5, 16, 1);
        box(g, 16, 0, 2, 7, 2, LEATHER);       // grip
        g.setColor(LEATHER.darker());
        for (int y = 3; y <= 8; y += 2) {
            g.fillRect(16, y, 8, 1);
        }
        box(g, 0, 10, 14, 3, 3, STEEL_DARK);   // crossguard
        g.setColor(GOLD);
        g.fillRect(0, 13, 34, 1);
        box(g, 36, 0, 3, 4, 4, GOLD);          // gem housing
        front(g, 36, 0, 3, 4, 1, 1, 1, 2, CYAN);
        g.fillRect(36 + 4 + 3 + 4 + 1, 5, 1, 2); // gem on the back face
        box(g, 36, 10, 2, 4, 2, GOLD);         // wings
        box(g, 46, 10, 2, 4, 2, GOLD);
        box(g, 0, 17, 4, 31, 1, STEEL);        // blade
        g.setColor(STEEL_LIGHT);               // sharpened edges
        g.fillRect(0, 18, 1, 31);
        g.fillRect(5, 18, 1, 31);
        g.setColor(STEEL_DARK);                // fuller
        g.fillRect(2, 18, 2, 31);
        g.fillRect(7, 18, 2, 31);
        box(g, 12, 17, 2, 3, 1, STEEL);        // taper
        box(g, 20, 17, 1, 1, 1, STEEL_LIGHT);  // tip
        g.dispose();
        for (int[] p : bladeRunes()) {
            img.setRGB(p[0], p[1], RUNE_ENGRAVED.getRGB());
        }
        ImageIO.write(img, "PNG", entity.resolve("ancient_blade.png").toFile());

        for (boolean enraged : new boolean[]{false, true}) {
            BufferedImage glow = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Color c = enraged ? new Color(255, 50, 40) : new Color(80, 230, 255);
            for (int[] p : bladeRunes()) {
                glow.setRGB(p[0], p[1], c.getRGB());
            }
            Graphics2D gg = glow.createGraphics();
            gg.setColor(c);
            gg.fillRect(41, 5, 1, 2);
            gg.fillRect(48, 5, 1, 2);
            gg.dispose();
            ImageIO.write(glow, "PNG", entity.resolve(enraged ? "ancient_blade_glow_enraged.png" : "ancient_blade_glow.png").toFile());
        }

        // Item: diagonal sword, pommel bottom-left, tip top-right
        Path item = resources.resolve("assets/otherside/textures/item");
        Files.createDirectories(item);
        BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 6; i <= 14; i++) {
            icon.setRGB(i, 15 - i, STEEL_LIGHT.getRGB());
            icon.setRGB(i + 1, 15 - i, STEEL.getRGB());
            icon.setRGB(i, 16 - i, STEEL_DARK.getRGB());
        }
        icon.setRGB(15, 0, STEEL_LIGHT.getRGB());
        icon.setRGB(9, 7, CYAN.getRGB());
        icon.setRGB(11, 5, CYAN.getRGB());
        for (int k = -2; k <= 2; k++) {
            icon.setRGB(5 + k, 10 + k, (Math.abs(k) == 2 ? GOLD.darker() : GOLD).getRGB());
        }
        icon.setRGB(5, 10, CYAN.getRGB());
        icon.setRGB(4, 11, LEATHER.getRGB());
        icon.setRGB(3, 12, LEATHER.darker().getRGB());
        icon.setRGB(2, 13, LEATHER.getRGB());
        icon.setRGB(1, 14, GOLD.getRGB());
        icon.setRGB(0, 15, IRON_DARK.getRGB());
        ImageIO.write(icon, "PNG", item.resolve("ancient_sword.png").toFile());
    }

    /** Flat 17x17 grass field with open sky, for GameTests that need room (fallen tree feature, fairy flight). */
    public static final String FLAT_TEST_STRUCTURE = "data/otherside/structure/flat17.nbt";

    public static CompoundTag buildFlatTestArea() {
        StructureBuilder s = new StructureBuilder(17, 10, 17);
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 17; z++) {
                s.set(x, 0, z, "minecraft:grass_block[snowy=false]");
                for (int y = 1; y < 10; y++) {
                    s.set(x, y, z, AIR);
                }
            }
        }
        return s.build();
    }

    // ------------------------------------------------------------------
    // Butterfly (4 wing colours) and its body item
    // ------------------------------------------------------------------

    /** Wing silhouette, 6 px span (column 0 at the body) by 7 px (row 0 at the head). */
    private static final String[] WING = {
            "111110",
            "111111",
            "111111",
            "111100",
            "111110",
            "111100",
            "011000"};
    /** base, border, spot colours per variant: monarch, morpho, sulphur, amethyst. */
    private static final int[][] WING_COLORS = {
            {0xE8862A, 0x1E120C, 0xF4F0E6},
            {0x2F7CE8, 0x0E1A3A, 0x9FE6FF},
            {0xF2D64B, 0x5A4310, 0xFFFBE0},
            {0x9A55E0, 0x2A1240, 0xF0C8FF}};

    private static boolean wingAt(int x, int y) {
        return x >= 0 && y >= 0 && y < WING.length && x < 6 && WING[y].charAt(x) == '1';
    }

    private static void generateButterflyTextures(Path resources) throws IOException {
        Path entity = resources.resolve("assets/otherside/textures/entity");
        for (int v = 0; v < WING_COLORS.length; v++) {
            int[] c = WING_COLORS[v];
            BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            for (int[] origin : new int[][]{{7, 0}, {13, 0}, {7, 7}, {13, 7}}) {
                for (int y = 0; y < 7; y++) {
                    for (int x = 0; x < 6; x++) {
                        if (!wingAt(x, y)) {
                            continue;
                        }
                        boolean edge = !wingAt(x + 1, y) || !wingAt(x, y - 1) || !wingAt(x, y + 1) || x == 5;
                        boolean spot = (x == 4 && (y == 1 || y == 2)) || (x == 3 && y == 4);
                        boolean vein = x == 2 && y < 3;
                        int rgb = edge ? c[1] : spot ? c[2] : vein ? darker(c[0]) : c[0];
                        img.setRGB(origin[0] + x, origin[1] + y, 0xFF000000 | rgb);
                    }
                }
            }
            Graphics2D g = img.createGraphics();
            box(g, 0, 16, 1, 1, 5, new Color(0x2A1A12));   // body
            box(g, 12, 16, 2, 2, 2, new Color(0x1A100A));  // head
            g.setColor(new Color(0x1A100A));                // antennae tips
            g.fillRect(0, 23, 1, 1);
            g.fillRect(2, 23, 1, 1);
            g.fillRect(1, 24, 1, 1);
            g.dispose();
            ImageIO.write(img, "PNG", entity.resolve("butterfly_" + v + ".png").toFile());
        }

        // Item: the butterfly's body. Eyes, a furry thorax with blue wing-scales at the shoulders, legs, a banded
        // abdomen, clubbed antennae and two motes of wing dust
        BufferedImage icon = pixelArt(new String[]{
            "....k......k....",
            ".....a....a.....",
            "......a..a......",
            "......a..a.....s",
            "......oooo......",
            ".....oEmmEo.....",
            ".....ommmdo.....",
            "....ofhhffFo....",
            "...aobfhfFBoa...",
            "..a.obffFFBo.a..",
            "...a.oGggDo.a...",
            "..a..ohmmdo..a..",
            ".....oGgDDo.....",
            "......ohdo......",
            ".s....oGDo......",
            ".......oo......."
        }, palette("odmhfFbBGgDEaks", 0x24140E, 0x4A2C1C, 0x7A4A2E, 0xF0D8B0, 0xD8B48A, 0xA07A58, 0x4AA0EA, 0x2A5EA8,
                0xE8A868, 0xB86A30, 0x6A3418, 0x0E0808, 0x2A1810, 0xF0C050, 0x9ADCFF));
        Files.createDirectories(resources.resolve("assets/otherside/textures/item"));
        ImageIO.write(icon, "PNG", resources.resolve("assets/otherside/textures/item/butterfly_body.png").toFile());
    }

    // ------------------------------------------------------------------
    // Mystic Sap, Mystic Cauldron, Fairy Crystal (placeholders)
    // ------------------------------------------------------------------

    private static final int SAP_PURPLE = 0x9B4DFF;
    private static final int SAP_BLUE = 0x4FC8FF;

    /**
     * A sprite drawn as a pixel-art grid: one character per pixel, '.' is clear and every other character is looked up
     * in {@code palette} (see {@link #palette}); colours without an alpha byte are opaque.
     */
    private static BufferedImage pixelArt(String[] rows, Map<Character, Integer> palette) {
        BufferedImage img = new BufferedImage(rows[0].length(), rows.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char c = rows[y].charAt(x);
                if (c != '.') {
                    int argb = palette.get(c);
                    img.setRGB(x, y, (argb >>> 24) == 0 ? 0xFF000000 | argb : argb);
                }
            }
        }
        return img;
    }

    /** Palette for {@link #pixelArt}: the n-th character of {@code keys} is the n-th colour. */
    private static Map<Character, Integer> palette(String keys, int... colors) {
        Map<Character, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < keys.length(); i++) {
            map.put(keys.charAt(i), colors[i]);
        }
        return map;
    }

    /** Draws {@code grid} into {@code img} at (x0, y0), mirrored left-right if asked. */
    private static void blitGrid(BufferedImage img, String[] grid, Map<Character, Integer> palette, int x0, int y0, boolean mirror) {
        BufferedImage art = pixelArt(grid, palette);
        int w = art.getWidth();
        for (int y = 0; y < art.getHeight(); y++) {
            for (int x = 0; x < w; x++) {
                int argb = art.getRGB(x, y);
                if ((argb >>> 24) != 0) {
                    img.setRGB(x0 + (mirror ? w - 1 - x : x), y0 + y, argb);
                }
            }
        }
    }

    private static int mix(int a, int b, double t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    private static void generateSapTextures(Path resources) throws IOException {
        Path block = resources.resolve("assets/otherside/textures/block");
        Path item = resources.resolve("assets/otherside/textures/item");
        Files.createDirectories(block);
        Files.createDirectories(item);

        // The bark is hand-drawn (textures/block/sap_log.png); the glowing overlay is its vein, the blue and
        // purple pixels, drawn full-bright over it (transparent elsewhere)
        BufferedImage bark = ImageIO.read(block.resolve("sap_log.png").toFile());
        BufferedImage vein = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = bark.getRGB(x, y);
                int r = c >> 16 & 255;
                int bl = c & 255;
                if (bl > r + 30 && bl > 100) {
                    vein.setRGB(x, y, 0xFF000000 | c);
                }
            }
        }
        ImageIO.write(vein, "PNG", block.resolve("sap_log_vein.png").toFile());

        // Liquid surface: 8-frame swirling animation
        int frames = 8;
        BufferedImage liquid = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            double phase = f * Math.PI * 2 / frames;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    double dx = x - 7.5D, dy = y - 7.5D;
                    double v = Math.sin(Math.sqrt(dx * dx + dy * dy) * 0.9D - phase + Math.atan2(dy, dx) * 2.0D) * 0.5D + 0.5D;
                    int rgb = mix(SAP_PURPLE, SAP_BLUE, v);
                    if (v > 0.93D) {
                        rgb = mix(rgb, 0xFFFFFF, 0.5D);
                    }
                    liquid.setRGB(x, f * 16 + y, 0xFF000000 | rgb);
                }
            }
        }
        ImageIO.write(liquid, "PNG", block.resolve("mystic_sap_still.png").toFile());
        Files.writeString(block.resolve("mystic_sap_still.png.mcmeta"), "{\n  \"animation\": {\n    \"frametime\": 3,\n    \"interpolate\": true\n  }\n}\n");

        // Cauldron: dark slate stone with amethyst bands
        int stone = 0x2E2A38, stoneDark = 0x221F2A, amethyst = 0x8E5BD6;
        String[] names = {"mystic_cauldron_side", "mystic_cauldron_top", "mystic_cauldron_bottom", "mystic_cauldron_inner"};
        for (String name : names) {
            BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    boolean speck = ((x * 7 + y * 13) % 11) == 0;
                    int rgb = speck ? stoneDark : stone;
                    if (name.endsWith("side") && (y == 2 || y == 13)) {
                        rgb = amethyst;
                    }
                    if (name.endsWith("side") && y >= 14 && x >= 4 && x <= 11) {
                        rgb = stoneDark;
                    }
                    if (name.endsWith("top") && (x <= 1 || x >= 14 || y <= 1 || y >= 14)) {
                        rgb = (x + y) % 4 == 0 ? amethyst : 0x3A3546;
                    }
                    if (name.endsWith("inner")) {
                        rgb = speck ? 0x1A1820 : stoneDark;
                    }
                    img.setRGB(x, y, 0xFF000000 | rgb);
                }
            }
            if (name.endsWith("top")) {
                for (int y = 2; y < 14; y++) {
                    for (int x = 2; x < 14; x++) {
                        img.setRGB(x, y, 0);
                    }
                }
            }
            ImageIO.write(img, "PNG", block.resolve(name + ".png").toFile());
        }

        // Bottle of Mystic Sap (the player's drawing): a round flask with a copper cork, the sap swirling purple and cyan
        ImageIO.write(pixelArt(new String[]{
                "................",
                "................",
                ".......aab......",
                "......cddde.....",
                "......ebbfe.....",
                ".......egh......",
                ".......eih......",
                "......cjgjh.....",
                ".....cgekgih....",
                "....ckeigjkgh...",
                "....ciekjigjh...",
                "....egjgjklih...",
                "....hjgkkilgh...",
                ".....hjgjljh....",
                "......hhhhh.....",
                "................"
        }, palette("abcdefghijkl", 0xD46D49, 0xA94725, 0xD4E5F7, 0xCCAFA5, 0xB3CFEC, 0x973716, 0xB870FA, 0x5D8FC2, 0x9856D4, 0x70E0FA,
                0x5BC1D8, 0x8BADD0)), "PNG", item.resolve("mystic_sap.png").toFile());

        // Fairy Crystal: faceted shard, purple at the base turning blue at the tip
        BufferedImage crystal = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 1; y <= 14; y++) {
            int half = y < 8 ? (y + 1) / 2 : (15 - y) / 2 + 1;
            for (int x = 8 - half; x <= 7 + half; x++) {
                double t = 1.0D - (y - 1) / 13.0D;
                int rgb = mix(SAP_PURPLE, SAP_BLUE, t);
                if (x == 8 - half || x == 7 + half) {
                    rgb = mix(rgb, 0x1A0F33, 0.45D);
                } else if (x < 8) {
                    rgb = mix(rgb, 0xFFFFFF, 0.2D);
                }
                crystal.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        crystal.setRGB(6, 4, 0xFFFFFFFF);
        crystal.setRGB(6, 5, 0xFFE8F6FF);
        crystal.setRGB(5, 7, 0xFFE8F6FF);
        ImageIO.write(crystal, "PNG", item.resolve("fairy_crystal.png").toFile());
    }

    // ------------------------------------------------------------------
    // Fairy (entity + item)
    // ------------------------------------------------------------------

    private static void generateFairyTextures(Path resources) throws IOException {
        // Orb surface (wrapped around the core and shell spheres): swirling pink / cyan / lavender bands
        BufferedImage orb = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double u = x / 32.0D * Math.PI * 2.0D;
                double v = y / 32.0D * Math.PI;
                double swirl = Math.sin(u * 2.0D + v * 3.0D) * 0.5D + 0.5D;
                double band = Math.sin(u * 3.0D - v * 2.0D + 1.3D) * 0.5D + 0.5D;
                int rgb = mix(mix(0xFFA8F0, 0x8FF0FF, swirl), 0xC9A8FF, band * 0.6D);
                double light = 0.6D + 0.4D * Math.pow(swirl * band, 0.5D);
                int r = (int) ((rgb >> 16 & 255) * light), g = (int) ((rgb >> 8 & 255) * light), bl = (int) ((rgb & 255) * light);
                orb.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | bl);
            }
        }
        ImageIO.write(orb, "PNG", resources.resolve("assets/otherside/textures/entity/fairy_orb.png").toFile());

        // Soft glow for the halo, rings and motes (drawn additively: black adds nothing)
        BufferedImage glow = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double r = Math.hypot(x - 15.5D, y - 15.5D) / 15.5D;
                double i = Math.pow(Math.max(0.0D, 1.0D - r), 2.2D);
                int c = (int) Math.round(255 * i);
                glow.setRGB(x, y, 0xFF000000 | c << 16 | c << 8 | c);
            }
        }
        ImageIO.write(glow, "PNG", resources.resolve("assets/otherside/textures/entity/fairy_glow.png").toFile());

        // Items: a glowing orb with two pairs of butterfly wings and a sparkle above it. The Dark Fairy (level 2) is the
        // same sprite in its own palette: a dusky violet orb, dark wings edged in purple, magenta sparkle
        String[] fairy = {
                "..xxx......xxx..",
                ".xwwwx.yy.xwwwx.",
                "xwcwwwyYYywwwcwx",
                "xwwcwwxyyxwwcwwx",
                "xwwwcx....xcwwwx",
                ".xxwwxooooxwwxx.",
                "...xxoWWppoxx...",
                "....oWWWppPo....",
                "....oWWppPPo....",
                "....opppPPvo....",
                "..xxocpPPvvoxx..",
                ".xwcxocCvvoxcwx.",
                "xwwcwxooooxwcwwx",
                "xwwwx......xwwwx",
                ".xxx........xxx.",
                "................"
        };
        String keys = "oWpPvcCwxyY";
        ImageIO.write(pixelArt(fairy, palette(keys, 0x4A2266, 0xFFFFFF, 0xFFD6F6, 0xF59AE6, 0xB27AF0, 0xA8ECFF, 0x71D6F2,
                0xE0EEF8FF, 0xA58CE0, 0xFFF3A8, 0xFFFFFF)), "PNG", resources.resolve("assets/otherside/textures/item/fairy.png").toFile());
        ImageIO.write(pixelArt(fairy, palette(keys, 0x14061F, 0xC48AFF, 0x7A3AC8, 0x4E1C8A, 0x2C0C52, 0xD04A9A, 0x8A2A70,
                0xE6301450, 0x8A34D0, 0xE050B0, 0xFFB8F0)), "PNG", resources.resolve("assets/otherside/textures/item/fairy_dark.png").toFile());
        generatePowerBribe(resources);
        generateXRayMonocle(resources);
        generateEtherealGoggles(resources);
        // the Magic Book's icon is hand-drawn (textures/item/magic_book.png)
        generateSpiritPortal(resources);
        generateSoulWisp(resources);
        generateSoul(resources);
        generateGrimoire(resources);
        generateEnergy(resources);
        generateMachines(resources);
        generateMachines2(resources);
        generateCreativeBanners(resources);
        generateFurnaceParts(resources);
        generateWaterParticles(resources);
        generateDruidParts(resources);
    }

    private static final int GOGGLE_BRASS = 0xC89A40;
    private static final int GOGGLE_GLASS = 0x9FE6FF;
    private static final int GOGGLE_STRAP = 0x5A3A22;

    /**
     * Ethereal Goggles. Worn texture (64x32, see EtherealGogglesLayer): a stitched leather strap, brass frames, pale
     * blue glass (see-through, brighter at its top-left). Item: two round brass-rimmed lenses of pale blue glass with
     * a glint, the bridge between them and the strap's ends at the sides.
     */
    /**
     * Magic Book (item): a thick violet tome with gold corners and a glowing cyan rune on the cover, its pages showing
     * along the right side and the bottom.
     */
    /**
     * The Portal Guardian's temple portal: a slow violet-and-cyan swirl, 16 frames (blended by the .mcmeta), see-through,
     * brighter toward the swirl's arms; and the Portal Key: an old gold key with a cyan crystal in its bow.
     */
    /** The Soul Force's wisps (particles): two soft round glows, white at the heart (tinted pale cyan in game). */
    private static void generateSoulWisp(Path resources) throws IOException {
        Path dir = resources.resolve("assets/otherside/textures/particle");
        Files.createDirectories(dir);
        for (int i = 0; i < 2; i++) {
            BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
            double radius = i == 0 ? 3.6D : 2.8D;
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    double d = Math.hypot(x + 0.5D - 4.0D, y + 0.5D - 4.0D) / radius;
                    if (d < 1.0D) {
                        int alpha = (int) Math.round(255 * Math.pow(1.0D - d, 1.4D));
                        img.setRGB(x, y, alpha << 24 | 0xFFFFFF);
                    }
                }
            }
            ImageIO.write(img, "PNG", dir.resolve("soul_wisp_" + i + ".png").toFile());
        }
    }

    private static final int GRIM_GOLD = 0xE2B84A;
    private static final int GRIM_GOLD_LIGHT = 0xFFE08A;
    private static final int GRIM_GOLD_DARK = 0x9A7420;
    private static final int GRIM_PURPLE = 0x6A2A9A;
    private static final int GRIM_PURPLE_DARK = 0x3A1258;
    private static final int GRIM_PURPLE_LIGHT = 0xB070E8;
    private static final int GRIM_PAGE = 0xF2E6C4;
    private static final int GRIM_INK = 0x8A6AA0;

    /**
     * Grimoire: The Truth of Potential, yellowish gold with violet. Item (a 3D model, models/item/grimoire.json): the
     * cover (gold, a violet frame, violet corner studs and a violet eye with a glowing pupil in the middle) and the
     * parts sheet (gold, violet, page edges with ink lines, the magenta gem). Floating (the enchanting-table book
     * model, 64x32): gold outer covers with the eye, violet velvet inside, a violet spine banded in gold, cream pages
     * with lines of violet writing. The slot's book symbol for the accessory panel.
     */
    private static void generateGrimoire(Path resources) throws IOException {
        Path item = resources.resolve("assets/otherside/textures/item");
        ImageIO.write(pixelArt(new String[]{
                "pPPPPPPPPPPPPPPp",
                "PgGGGGGGGGGGGGgP",
                "PGlGGGGGGGGGGlGP",
                "PGGGGGGGGGGGGGGP",
                "PGGGGGPPPPGGGGGP",
                "PGGGGPvvvvPGGGGP",
                "PGGGPvLvvLvPGGGP",
                "PGGPvvvccvvvPGGP",
                "PGGPvvvccvvvPGGP",
                "PGGGPvLvvLvPGGGP",
                "PGGGGPvvvvPGGGGP",
                "PGGGGGPPPPGGGGGP",
                "PGGGGGGGGGGGGGGP",
                "PGlGGGGGGGGGGlGP",
                "PgGGGGGGGGGGGGgP",
                "pPPPPPPPPPPPPPPp"
        }, palette("pPGglvLc", GRIM_PURPLE_DARK, GRIM_PURPLE, GRIM_GOLD, GRIM_GOLD_LIGHT, GRIM_PURPLE_LIGHT, GRIM_PURPLE_DARK, GRIM_PURPLE_LIGHT, 0xF0D8FF)),
                "PNG", item.resolve("grimoire_cover.png").toFile());
        BufferedImage parts = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c;
                if (y < 8) {
                    c = x < 8 ? ((x + y) % 5 == 0 ? GRIM_GOLD_LIGHT : y == 7 || x == 7 ? GRIM_GOLD_DARK : GRIM_GOLD)
                            : (y == 2 || y == 5 ? GRIM_GOLD : (x + y) % 4 == 0 ? GRIM_PURPLE_LIGHT : GRIM_PURPLE);
                } else if (x < 8) {
                    c = y % 2 == 1 && x > 0 && x < 7 && (x * 3 + y) % 5 != 0 ? GRIM_INK : GRIM_PAGE;
                } else {
                    double d = Math.hypot(x - 11.5D, y - 11.5D);
                    c = d < 1.5D ? 0xFFC8F8 : d < 3.0D ? 0xE040C0 : d < 4.2D ? 0x8A1A80 : GRIM_GOLD;
                }
                parts.setRGB(x, y, 0xFF000000 | c);
            }
        }
        ImageIO.write(parts, "PNG", item.resolve("grimoire_parts.png").toFile());

        // The floating book: the enchanting-table book layout (64x32)
        BufferedImage book = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 28; x++) {
                int c;
                boolean outside = x < 6 || x >= 22;
                boolean spine = x >= 12 && x < 16;
                if (spine) {
                    c = y == 1 || y == 8 ? GRIM_GOLD : GRIM_PURPLE;
                } else if (outside) {
                    int lx = x < 6 ? x : x - 22;
                    boolean edge = lx == 0 || lx == 5 || y == 0 || y == 9;
                    boolean eye = (lx == 2 || lx == 3) && (y == 4 || y == 5);
                    boolean ring = (lx >= 1 && lx <= 4) && (y >= 3 && y <= 6) && !eye;
                    c = edge ? GRIM_PURPLE : eye ? 0xF0D8FF : ring ? GRIM_PURPLE_LIGHT : (lx + y) % 4 == 0 ? GRIM_GOLD_LIGHT : GRIM_GOLD;
                } else {
                    c = (x + y) % 3 == 0 ? GRIM_PURPLE : GRIM_PURPLE_DARK; // velvet lining
                }
                book.setRGB(x, y, 0xFF000000 | c);
            }
        }
        for (int y = 10; y < 19; y++) {
            for (int x = 0; x < 34; x++) {
                boolean writing = y % 2 == 0 && y > 11 && y < 18 && (x * 7 + y * 3) % 6 != 0 && x % 6 != 0;
                book.setRGB(x, y, 0xFF000000 | (writing ? GRIM_INK : GRIM_PAGE));
            }
        }
        ImageIO.write(book, "PNG", resources.resolve("assets/otherside/textures/entity/grimoire_book.png").toFile());

        writeOutline(resources.resolve("assets/otherside/textures/gui/accessory/grimoire.png"), new String[]{
                "................",
                "................",
                "..###.....###...",
                ".#...#...#...#..",
                ".#....#.#....#..",
                ".#.##..#..##.#..",
                ".#.....#.....#..",
                ".#.##..#..##.#..",
                ".#.....#.....#..",
                ".#.##..#..##.#..",
                ".#.....#.....#..",
                ".#####.#.#####..",
                "......###.......",
                "................",
                "................",
                "................"});
    }

    /**
     * Solar energy. The Solar Panel: a 2x2 grid of deep blue cells with fine silver lines and a pale glint, in a silver
     * frame (top); brushed grey metal with a dark base stripe and a small green light (sides); plain dark metal
     * (bottom). The chips: a green board with gold pins and a black die with a yellow spark (Efficiency), a magenta
     * board with a glowing star (Creative). The Battery Pack's parts sheet (dark fabric, metal, a yellow cell with a
     * band, a dark plate with a yellow bolt) for its 3D model. The Energy Form's aura (64x64, drawn additively, scrolled
     * over the player): jagged branching streaks of cyan-white lightning on black.
     */
    private static void generateEnergy(Path resources) throws IOException {
        Path block = resources.resolve("assets/otherside/textures/block");
        Path item = resources.resolve("assets/otherside/textures/item");
        BufferedImage top = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c;
                if (x == 0 || y == 0 || x == 15 || y == 15) {
                    c = 0xB8C0C8; // frame
                } else if (x == 7 || x == 8 || y == 7 || y == 8) {
                    c = x == 8 || y == 8 ? 0x5A6470 : 0x9AA4B0; // the gap between cells
                } else {
                    int lx = x % 8;
                    int ly = y % 8;
                    boolean line = lx == 4 || ly == 4;
                    boolean glint = lx + ly == 4 || lx + ly == 5;
                    c = glint ? 0x5A86D8 : line ? 0x2A3E7A : (x + y) % 3 == 0 ? 0x1A2A60 : 0x15225A;
                }
                top.setRGB(x, y, 0xFF000000 | c);
            }
        }
        ImageIO.write(top, "PNG", block.resolve("solar_panel_top.png").toFile());
        BufferedImage side = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = y >= 14 ? 0x3A4048 : y == 10 ? 0xD0D6DC : (x * 3 + y) % 7 == 0 ? 0x9AA2AA : 0xA8B0B8;
                if (y == 12 && (x == 12 || x == 13)) {
                    c = 0x5AFF7A; // the charging light
                }
                side.setRGB(x, y, 0xFF000000 | c);
            }
        }
        ImageIO.write(side, "PNG", block.resolve("solar_panel_side.png").toFile());
        BufferedImage bottom = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                bottom.setRGB(x, y, 0xFF000000 | ((x + y) % 4 == 0 ? 0x4A5058 : 0x3A4048));
            }
        }
        ImageIO.write(bottom, "PNG", block.resolve("solar_panel_bottom.png").toFile());

        String[] chip = {
                "................",
                "..g.g.g.g.g.g...",
                ".oooooooooooooo.",
                "goBBBBBBBBBBBBog",
                ".oBbBBBBBBBBbBo.",
                "goBBBkkkkkkBBBog",
                ".oBBBkkkkkkBBBo.",
                "goBBBkkyykkBBBog",
                ".oBBBkkyykkBBBo.",
                "goBBBkkkkkkBBBog",
                ".oBBBkkkkkkBBBo.",
                "goBbBBBBBBBBbBog",
                ".oBBBBBBBBBBBBo.",
                ".oooooooooooooo.",
                "..g.g.g.g.g.g...",
                "................"};
        ImageIO.write(pixelArt(chip, palette("ogBbky", 0x0E2A14, 0xF0C040, 0x2E8A3E, 0x5AC86A, 0x16181C, 0xFFE040)),
                "PNG", item.resolve("efficiency_chip.png").toFile());
        ImageIO.write(pixelArt(chip, palette("ogBbky", 0x3A0A3A, 0xF0C040, 0xB02AA8, 0xF070E8, 0x2A0A30, 0xFFFFFF)),
                "PNG", item.resolve("creative_chip.png").toFile());

        BufferedImage parts = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c;
                if (y < 8 && x < 8) {
                    c = (x + y * 2) % 5 == 0 ? 0x3A3E46 : 0x2C2F36; // fabric
                } else if (y < 8) {
                    c = y == 0 || y == 7 ? 0x6A7078 : (x + y) % 4 == 0 ? 0xC8D0D8 : 0xA0A8B0; // metal
                } else if (x < 8) {
                    c = y == 9 || y == 14 ? 0x2A2A2A : x == 1 ? 0xFFF0A0 : y == 11 || y == 12 ? 0x7AD84A : 0xF0C828; // cell
                } else {
                    int lx = x - 8;
                    int ly = y - 8;
                    boolean bolt = (ly <= 3 && (lx == 5 - ly || lx == 4 - ly)) || ly == 4 && lx >= 2 && lx <= 5 || ly >= 4 && (lx == 7 - ly + 1 || lx == 6 - ly + 1) && ly <= 7;
                    c = bolt ? 0xFFE040 : lx == 0 || ly == 0 || lx == 7 || ly == 7 ? 0x4A505A : 0x1E2026;
                }
                parts.setRGB(x, y, 0xFF000000 | c);
            }
        }
        ImageIO.write(parts, "PNG", item.resolve("battery_pack_parts.png").toFile());

        // The aura: branching random walks of light, wrapped so it tiles
        BufferedImage aura = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                aura.setRGB(x, y, 0xFF000000);
            }
        }
        java.util.Random rnd = new java.util.Random(1260L);
        for (int bolt = 0; bolt < 9; bolt++) {
            int x = rnd.nextInt(64);
            int y = rnd.nextInt(64);
            int dx = rnd.nextBoolean() ? 1 : -1;
            for (int step = 0; step < 40; step++) {
                int px = Math.floorMod(x, 64);
                int py = Math.floorMod(y, 64);
                aura.setRGB(px, py, 0xFF000000 | (step % 6 == 0 ? 0xFFFFFF : 0x9FE6FF));
                // a dim halo either side
                int hx = Math.floorMod(px + 1, 64);
                if ((aura.getRGB(hx, py) & 0xFFFFFF) == 0) {
                    aura.setRGB(hx, py, 0xFF1E4A70);
                }
                y += 1;
                x += rnd.nextInt(5) == 0 ? -dx : dx * (rnd.nextInt(3) == 0 ? 0 : 1);
                if (rnd.nextInt(14) == 0) {
                    dx = -dx; // a fork's turn
                }
            }
        }
        ImageIO.write(aura, "PNG", resources.resolve("assets/otherside/textures/entity/electric_aura.png").toFile());
    }

    /**
     * The Cable's sheet (its model takes pieces of it): the black rubber core (top left), the copper end of an arm
     * (a copper disc in rubber, top middle), the arm's side (rubber with a thin highlight and a copper band, second row)
     * and the long side for the item (third row). The Electric Furnace: brushed steel sides with rivets, a top with a
     * vent grille, and a front with a dark window and a little panel below; lit, the window glows with orange coils
     * and a blue spark.
     */
    private static void generateMachines(Path resources) throws IOException {
        Path block = resources.resolve("assets/otherside/textures/block");
        BufferedImage cable = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c;
                if (y < 4 && x < 4) {
                    c = x == 0 || y == 0 ? 0x3A3A42 : 0x22222A;
                } else if (y < 4 && x >= 8 && x < 12) {
                    int lx = x - 8;
                    c = (lx == 1 || lx == 2) && (y == 1 || y == 2) ? (lx == 1 && y == 1 ? 0xF8B070 : 0xD8743A) : 0x22222A;
                } else if (y >= 4 && y < 8) {
                    c = y == 4 ? 0x44444E : x % 6 == 2 ? 0xC8642E : 0x26262E;
                } else if (y >= 8 && y < 12) {
                    c = y == 8 ? 0x44444E : x % 6 == 2 ? 0xC8642E : 0x26262E;
                } else {
                    c = 0x26262E;
                }
                cable.setRGB(x, y, 0xFF000000 | c);
            }
        }
        ImageIO.write(cable, "PNG", block.resolve("cable.png").toFile());

        BufferedImage side = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage top = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage front = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage frontOn = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                boolean rivet = (x == 2 || x == 13) && (y == 2 || y == 13);
                int steel = edge ? 0x4A5058 : rivet ? 0xD8DEE4 : (x + y * 3) % 7 == 0 ? 0x9AA2AA : 0x8A929A;
                side.setRGB(x, y, 0xFF000000 | steel);
                boolean vent = x >= 3 && x <= 12 && y >= 3 && y <= 12 && y % 2 == 1;
                top.setRGB(x, y, 0xFF000000 | (vent ? 0x2A2E34 : steel));
                int f = steel;
                int on = steel;
                if (x >= 3 && x <= 12 && y >= 3 && y <= 9) {
                    boolean frame = x == 3 || x == 12 || y == 3 || y == 9;
                    f = frame ? 0x30343A : 0x14161A;
                    boolean coil = !frame && (y == 5 || y == 7) && x % 2 == 0;
                    boolean spark = !frame && x == 7 && y == 6;
                    on = frame ? 0x30343A : spark ? 0xB8F4FF : coil ? 0xFFB040 : (y == 5 || y == 7) ? 0xE05A1A : 0x6A2A10;
                } else if (y >= 11 && y <= 12 && x >= 4 && x <= 11) {
                    f = x == 10 ? 0x406A40 : 0x2A2E34; // the little panel and its light (off)
                    on = x == 10 ? 0x5AFF7A : 0x2A2E34;
                }
                front.setRGB(x, y, 0xFF000000 | f);
                frontOn.setRGB(x, y, 0xFF000000 | on);
            }
        }
        ImageIO.write(side, "PNG", block.resolve("electric_furnace_side.png").toFile());
        ImageIO.write(top, "PNG", block.resolve("electric_furnace_top.png").toFile());
        ImageIO.write(front, "PNG", block.resolve("electric_furnace_front.png").toFile());
        ImageIO.write(frontOn, "PNG", block.resolve("electric_furnace_front_on.png").toFile());
    }

    /**
     * The powered energy cable (the cable's sheet, 8 frames blended: a bright cyan pulse runs along the copper bands and
     * the arm), the Item Cable's glass (8 frames: clear pale cyan with a brighter rim and a shimmer sweeping across),
     * and the Furnace Cooler: frosted steel sides with vents, a fan under a grille on top (still, and 4 frames turning).
     */
    private static void generateMachines2(Path resources) throws IOException {
        Path block = resources.resolve("assets/otherside/textures/block");
        BufferedImage cable = ImageIO.read(block.resolve("cable.png").toFile());
        int frames = 8;
        BufferedImage powered = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int c = cable.getRGB(x, y) & 0xFFFFFF;
                    boolean band = c == 0xC8642E;
                    int pulse = Math.floorMod(x - f * 2, 16);
                    if (band) {
                        c = pulse < 4 ? 0xA8F8FF : 0xF0A040; // the bands glow, a cyan pulse running through
                    } else if (y >= 4 && y < 12 && pulse < 2 && y != 4 && y != 8) {
                        c = 0x3A8AA0; // the pulse shows faintly through the rubber
                    } else if (y < 4 && x >= 8 && x < 12 && c != 0x22222A) {
                        c = f % 2 == 0 ? 0xBFF8FF : 0x6AD8F0; // the copper end flickers cyan
                    }
                    powered.setRGB(x, f * 16 + y, 0xFF000000 | c);
                }
            }
        }
        ImageIO.write(powered, "PNG", block.resolve("cable_powered.png").toFile());

        BufferedImage glass = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    boolean rim = x == 0 || y == 0 || x == 15 || y == 15 || (x == 3 || x == 12) && y >= 3 && y <= 12 || (y == 3 || y == 12) && x >= 3 && x <= 12;
                    int sweep = Math.floorMod(x + y - f * 4, 32);
                    int a;
                    int c;
                    if (rim) {
                        a = 170;
                        c = 0x9FE6F0;
                    } else if (sweep < 3) {
                        a = 110;
                        c = 0xE8FFFF; // the shimmer
                    } else {
                        a = 46;
                        c = 0xB8EEF4;
                    }
                    glass.setRGB(x, f * 16 + y, a << 24 | c);
                }
            }
        }
        ImageIO.write(glass, "PNG", block.resolve("item_cable.png").toFile());

        BufferedImage side = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage bottom = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                boolean vent = x >= 3 && x <= 12 && y >= 4 && y <= 11 && y % 2 == 0;
                int frost = (x * 7 + y * 3) % 11 == 0 ? 0xE8F8FF : 0xA8C8D8;
                side.setRGB(x, y, 0xFF000000 | (edge ? 0x5A7080 : vent ? 0x2A3A48 : frost));
                bottom.setRGB(x, y, 0xFF000000 | (edge ? 0x5A7080 : 0x7A90A0));
            }
        }
        ImageIO.write(side, "PNG", block.resolve("furnace_cooler_side.png").toFile());
        ImageIO.write(bottom, "PNG", block.resolve("furnace_cooler_bottom.png").toFile());
        int fanFrames = 4;
        BufferedImage spin = new BufferedImage(16, 16 * fanFrames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < fanFrames; f++) {
            BufferedImage frame = coolerTop(f * Math.PI / 2.0D / fanFrames);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    spin.setRGB(x, f * 16 + y, frame.getRGB(x, y));
                }
            }
        }
        ImageIO.write(coolerTop(0.0D), "PNG", block.resolve("furnace_cooler_top.png").toFile());
        ImageIO.write(spin, "PNG", block.resolve("furnace_cooler_top_on.png").toFile());
    }

    /** The cooler's top: a steel frame, a dark well, four fan blades turned by {@code angle}, a grille over it all. */
    private static BufferedImage coolerTop(double angle) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double dx = x + 0.5D - 8.0D;
                double dy = y + 0.5D - 8.0D;
                double r = Math.sqrt(dx * dx + dy * dy);
                int c;
                if (x == 0 || y == 0 || x == 15 || y == 15 || r > 7.0D) {
                    c = x == 0 || y == 0 || x == 15 || y == 15 ? 0x5A7080 : 0xA8C8D8;
                } else if (r < 1.5D) {
                    c = 0xC8D8E0; // the hub
                } else {
                    double a = Math.atan2(dy, dx) - angle;
                    boolean blade = Math.cos(4.0D * a + r * 0.25D) > 0.35D;
                    c = blade ? 0x8AB8D0 : 0x1E2A34;
                }
                if (x % 4 == 0 && x > 0 && x < 15 && r <= 7.0D) {
                    c = 0x4A5A68; // the grille
                }
                img.setRGB(x, y, 0xFF000000 | c);
            }
        }
        return img;
    }

    /**
     * The creative tab's section banners (162x18, a row of 9 slots) and the section markers' blank icon. The main part:
     * the Spirit Dimension's night, deep violet into blue with stars, a pale moon, cyan roots along the bottom and a few
     * drifting wisps. Technology: a dark circuit board, cyan traces with glowing nodes and chips, a lighter glow on the
     * right.
     */
    private static void generateCreativeBanners(Path resources) throws IOException {
        Path gui = resources.resolve("assets/otherside/textures/gui/creative");
        Files.createDirectories(gui);
        int w = 162;
        int h = 18;
        java.util.Random rnd = new java.util.Random(1282L);
        BufferedImage night = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double t = y / (double) (h - 1);
                int c = mix(0x1A0A38, 0x3A2A7A, t * 0.7D + x / (double) w * 0.3D);
                night.setRGB(x, y, 0xFF000000 | c);
            }
        }
        for (int i = 0; i < 40; i++) {
            night.setRGB(rnd.nextInt(w), rnd.nextInt(h - 6), 0xFF000000 | (rnd.nextInt(3) == 0 ? 0xFFFFFF : 0xB8A8FF));
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double d = Math.hypot(x - 138.0D, y - 6.0D);
                if (d < 4.2D) {
                    night.setRGB(x, y, 0xFF000000 | (d < 3.2D ? 0xF0ECFF : 0xB8B0E8));
                }
            }
        }
        for (int x = 0; x < w; x++) {
            int top = h - 3 - (int) Math.round(2.0D + 2.0D * Math.sin(x * 0.11D) + Math.sin(x * 0.37D));
            for (int y = top; y < h; y++) {
                night.setRGB(x, y, 0xFF000000 | (y == top ? 0x7FF4FF : (x + y) % 5 == 0 ? 0x3FB8C8 : 0x16384A));
            }
        }
        for (int i = 0; i < 6; i++) {
            int x = 40 + rnd.nextInt(110);
            int y = 4 + rnd.nextInt(7);
            night.setRGB(x, y, 0xFFA8F4FF);
            night.setRGB(x + 1, y, 0xFF5FD8E8);
        }
        ImageIO.write(night, "PNG", gui.resolve("banner_otherside.png").toFile());

        BufferedImage board = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double glow = Math.max(0.0D, (x - 90) / 72.0D);
                int c = mix(0x08121C, 0x10304A, glow * 0.8D);
                if ((x + y * 2) % 13 == 0) {
                    c = mix(c, 0x1A3A50, 0.5D);
                }
                board.setRGB(x, y, 0xFF000000 | c);
            }
        }
        for (int i = 0; i < 9; i++) {
            int y = 2 + rnd.nextInt(h - 4);
            int x0 = 50 + rnd.nextInt(80);
            int len = 10 + rnd.nextInt(30);
            for (int x = x0; x < Math.min(w, x0 + len); x++) {
                board.setRGB(x, y, 0xFF2E9AB0);
            }
            int end = Math.min(w - 1, x0 + len);
            int y2 = Math.max(1, Math.min(h - 2, y + (rnd.nextBoolean() ? 4 : -4)));
            for (int y1 = Math.min(y, y2); y1 <= Math.max(y, y2); y1++) {
                board.setRGB(end, y1, 0xFF2E9AB0);
            }
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int px = Math.max(0, Math.min(w - 1, end + dx));
                    int py = Math.max(0, Math.min(h - 1, y2 + dy));
                    board.setRGB(px, py, 0xFF000000 | (dx == 0 && dy == 0 ? 0xC8FFFF : 0x2EE6FF));
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            int x0 = 95 + i * 22;
            int y0 = 5 + (i % 2) * 2;
            for (int y = y0; y < y0 + 7; y++) {
                for (int x = x0; x < x0 + 9; x++) {
                    boolean edge = y == y0 || x == x0 || y == y0 + 6 || x == x0 + 8;
                    board.setRGB(x, y, 0xFF000000 | (edge ? 0x3A5A70 : 0x10161E));
                }
            }
            for (int x = x0 + 1; x < x0 + 8; x += 2) {
                board.setRGB(x, y0 - 1, 0xFFE0B040);
                board.setRGB(x, y0 + 7, 0xFFE0B040);
            }
        }
        ImageIO.write(board, "PNG", gui.resolve("banner_tech.png").toFile());
        ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "PNG",
                resources.resolve("assets/otherside/textures/item/section_marker.png").toFile());
    }

    /**
     * The Electric Furnace's 3D model parts: brushed steel panels, dark trim, side vents, a control strip with lights, a
     * copper pipe; its window by heater tier (empty; copper coils; thick iron coils; plasma coils), each dull and, lit,
     * glowing (4 frames flickering). The cooler's frosted fins. The heating elements (copper, blazing, plasma coils on a
     * base) and the furnace chips (speed: amber board, thermal: icy board, economy: teal board).
     */
    private static void generateFurnaceParts(Path resources) throws IOException {
        Path block = resources.resolve("assets/otherside/textures/block");
        Path item = resources.resolve("assets/otherside/textures/item");
        BufferedImage steel = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage dark = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage vent = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage panel = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage pipe = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage fin = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int brushed = (x * 5 + y * 13) % 9 == 0 ? 0xB4BCC4 : y % 4 == 0 ? 0x98A0A8 : 0xA6AEB6;
                boolean seam = x == 0 || x == 15 || y == 7 && x > 0 && x < 15;
                boolean rivet = (x == 2 || x == 13) && (y == 2 || y == 12);
                steel.setRGB(x, y, 0xFF000000 | (rivet ? 0xE0E6EA : seam ? 0x6A727A : brushed));
                dark.setRGB(x, y, 0xFF000000 | ((x + y) % 5 == 0 ? 0x3A4048 : y == 0 ? 0x4A525A : 0x2A2F36));
                boolean slot = x >= 3 && x <= 12 && y >= 4 && y <= 12 && y % 2 == 0;
                vent.setRGB(x, y, 0xFF000000 | (slot ? 0x14181E : x == 0 || x == 15 ? 0x6A727A : brushed));
                int p = 0x22262C;
                if (y >= 7 && y <= 8) {
                    p = x == 2 ? 0x5AFF7A : x == 4 ? 0xFFC040 : x == 6 ? 0x5FD8FF : x >= 9 && x <= 13 ? (x % 2 == 0 ? 0x3A90A8 : 0x2A6070) : 0x30363E;
                }
                panel.setRGB(x, y, 0xFF000000 | p);
                int band = x % 6;
                pipe.setRGB(x, y, 0xFF000000 | (y >= 8 ? (Math.hypot(x % 8 - 3.5D, y - 11.5D) < 2.5D ? 0x1A1A1A : 0xB8743A)
                        : band == 0 ? 0x8A4A24 : band == 1 ? 0xF0A060 : 0xC8763A));
                fin.setRGB(x, y, 0xFF000000 | ((x + y * 2) % 7 == 0 ? 0xF0FCFF : x % 2 == 0 ? 0xB8D8E8 : 0x98BCD0));
            }
        }
        ImageIO.write(steel, "PNG", block.resolve("ef_steel.png").toFile());
        ImageIO.write(dark, "PNG", block.resolve("ef_dark.png").toFile());
        ImageIO.write(vent, "PNG", block.resolve("ef_vent.png").toFile());
        ImageIO.write(panel, "PNG", block.resolve("ef_panel.png").toFile());
        ImageIO.write(pipe, "PNG", block.resolve("ef_pipe.png").toFile());
        ImageIO.write(fin, "PNG", block.resolve("cooler_fin.png").toFile());

        // the window: a dark chamber, the coils by tier (rows from y 4 to 12), dull or glowing
        int[][] coilOff = {{}, {0x8A5A3A, 0x6A3A20}, {0x7A7A84, 0x55555E}, {0x50607A, 0x3A4458}};
        int[][] coilOn = {{}, {0xFFA040, 0xFF6020}, {0xFFE070, 0xFF8A20}, {0xD8FAFF, 0x6AE0FF}};
        int[] glowOn = {0, 0x6A2008, 0x7A3008, 0x10406A};
        for (int tier = 0; tier <= 3; tier++) {
            for (int on = 0; on <= (tier > 0 ? 1 : 0); on++) {
                int frames = on == 1 ? 4 : 1;
                BufferedImage img = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
                for (int fr = 0; fr < frames; fr++) {
                    double flicker = on == 1 ? 0.8D + 0.2D * Math.sin(fr * Math.PI / 2.0D) : 1.0D;
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            int c = mix(0x0C0E12, 0x1C2028, y / 16.0D);
                            if (on == 1) {
                                c = mix(c, glowOn[tier], 0.6D * flicker);
                            }
                            if (tier > 0) {
                                int rows = tier == 1 ? 2 : 3;
                                for (int r = 0; r < rows; r++) {
                                    int cy = 5 + r * (tier == 1 ? 4 : 3);
                                    // a zigzag coil across the chamber
                                    int zig = (x / 2) % 2 == 0 ? 0 : 1;
                                    boolean wire = y == cy + zig || tier >= 2 && y == cy + zig + 1 && x % 2 == 0;
                                    if (wire && x >= 1 && x <= 14) {
                                        int[] coil = on == 1 ? coilOn[tier] : coilOff[tier];
                                        c = x % 3 == 0 ? coil[1] : coil[0];
                                        if (on == 1) {
                                            c = mix(c, 0xFFFFFF, (flicker - 0.8D) * 1.5D);
                                        }
                                    }
                                }
                                if (tier == 3 && on == 1 && (x * 7 + y * 3 + fr * 5) % 23 == 0) {
                                    c = 0xFFFFFF; // plasma sparks
                                }
                            }
                            img.setRGB(x, fr * 16 + y, 0xFF000000 | c);
                        }
                    }
                }
                ImageIO.write(img, "PNG", block.resolve("ef_window_t" + tier + (on == 1 ? "_on" : "") + ".png").toFile());
            }
        }

        // heating elements: a coil on a ceramic base
        int[][] heaterColors = {{0xC8763A, 0x8A4A24, 0xF0A060}, {0xFF8A20, 0xA03A10, 0xFFE070}, {0x6AE0FF, 0x2A6AA8, 0xE8FCFF}};
        for (int t = 0; t < 3; t++) {
            BufferedImage heater = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int c = 0;
                    if (y >= 12 && y <= 14 && x >= 2 && x <= 13) {
                        c = 0xFF000000 | (y == 12 ? 0xE8E0D0 : x == 2 || x == 13 || y == 14 ? 0x8A8070 : 0xC8BEB0); // ceramic base
                    } else if (y >= 2 && y <= 11 && x >= 3 && x <= 12) {
                        int turn = (y - 2) % 3;
                        boolean wire = turn == 0 || (turn == 1 && (x == 3 || x == 12)) || (turn == 2 && x % 3 == (y / 3) % 3);
                        if (turn == 0 || x == 3 && (y / 3) % 2 == 0 || x == 12 && (y / 3) % 2 == 1) {
                            c = 0xFF000000 | ((x + y) % 4 == 0 ? heaterColors[t][2] : heaterColors[t][0]);
                        } else if (wire && turn == 2 && t == 2) {
                            c = 0xFF000000 | heaterColors[t][1];
                        }
                    } else if ((x == 4 || x == 11) && y == 15) {
                        c = 0xFF505050; // the pins
                    }
                    heater.setRGB(x, y, c);
                }
            }
            ImageIO.write(heater, "PNG", item.resolve("heater_" + (t + 1) + ".png").toFile());
        }
        String[] chip = {
                "................",
                "..g.g.g.g.g.g...",
                ".oooooooooooooo.",
                "goBBBBBBBBBBBBog",
                ".oBbBBBBBBBBbBo.",
                "goBBBkkkkkkBBBog",
                ".oBBBkkkkkkBBBo.",
                "goBBBkkyykkBBBog",
                ".oBBBkkyykkBBBo.",
                "goBBBkkkkkkBBBog",
                ".oBBBkkkkkkBBBo.",
                "goBbBBBBBBBBbBog",
                ".oBBBBBBBBBBBBo.",
                ".oooooooooooooo.",
                "..g.g.g.g.g.g...",
                "................"};
        ImageIO.write(pixelArt(chip, palette("ogBbky", 0x3A1E08, 0xF0C040, 0xC87A1E, 0xFFC060, 0x16181C, 0xFFF0A0)),
                "PNG", item.resolve("speed_chip.png").toFile());
        ImageIO.write(pixelArt(chip, palette("ogBbky", 0x0E2A3A, 0xF0C040, 0x3A8AB8, 0xA8E4FF, 0x16181C, 0xE8FCFF)),
                "PNG", item.resolve("thermal_chip.png").toFile());
        ImageIO.write(pixelArt(chip, palette("ogBbky", 0x0A2A28, 0xF0C040, 0x1E8A80, 0x6AE8D8, 0x16181C, 0x9AFFE0)),
                "PNG", item.resolve("economy_chip.png").toFile());
    }

    /**
     * The water effects' particles: a thin ring (brighter on its outer edge, a fainter one inside), three patches of foam
     * (clusters of soft white bubbles) and a drop of water.
     */
    private static void generateWaterParticles(Path resources) throws IOException {
        Path dir = resources.resolve("assets/otherside/textures/particle");
        Files.createDirectories(dir);
        BufferedImage ring = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double d = Math.hypot(x - 15.5D, y - 15.5D);
                double outer = Math.max(0.0D, 1.0D - Math.abs(d - 14.0D) / 1.6D);
                double inner = Math.max(0.0D, 1.0D - Math.abs(d - 9.5D) / 1.2D) * 0.45D;
                int a = (int) Math.round(Math.min(1.0D, outer + inner) * 255.0D);
                ring.setRGB(x, y, a << 24 | 0xFFFFFF);
            }
        }
        ImageIO.write(ring, "PNG", dir.resolve("water_ripple.png").toFile());
        java.util.Random random = new java.util.Random(1284L);
        for (int k = 0; k < 3; k++) {
            BufferedImage foam = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            double[][] bubbles = new double[7 + k * 2][];
            for (int i = 0; i < bubbles.length; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double r = random.nextDouble() * 4.0D;
                bubbles[i] = new double[]{7.5D + Math.cos(angle) * r, 7.5D + Math.sin(angle) * r, 1.6D + random.nextDouble() * 2.2D};
            }
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    double best = 0.0D;
                    boolean rim = false;
                    for (double[] b : bubbles) {
                        double d = Math.hypot(x - b[0], y - b[1]) / b[2];
                        if (d < 1.0D) {
                            best = Math.max(best, 1.0D - d * 0.5D);
                            rim |= d > 0.7D;
                        }
                    }
                    if (best > 0.0D) {
                        int a = (int) Math.round((rim ? 0.95D : 0.6D) * best * 255.0D);
                        foam.setRGB(x, y, a << 24 | (rim ? 0xFFFFFF : 0xE8F4FF));
                    }
                }
            }
            ImageIO.write(foam, "PNG", dir.resolve("water_foam_" + k + ".png").toFile());
        }
        String[] drop = {
                "...ww...",
                "...ww...",
                "..wllw..",
                ".wllllw.",
                ".wlhllw.",
                ".wllllw.",
                "..wllw..",
                "...ww..."};
        ImageIO.write(pixelArt(drop, palette("wlh", 0xC0A8D8FF, 0xE0E8F6FF, 0xFFFFFFFF)), "PNG", dir.resolve("water_droplet.png").toFile());
    }

    /**
     * The Druid Gem Necklace (a golden chain hanging in a loop, a green gem set in gold at the bottom) and the falling
     * leaves (three shapes in light grey, tinted by the leaves they fall from).
     */
    private static void generateDruidParts(Path resources) throws IOException {
        ImageIO.write(pixelArt(new String[]{
                "................",
                "...gGg....gGg...",
                "..g...g..g...g..",
                ".G.....gg.....G.",
                ".g............g.",
                ".G............G.",
                "..g..........g..",
                "..G..........G..",
                "...g........g...",
                "....gG....Gg....",
                "......gooG......",
                ".....oEeeEo.....",
                ".....oeLeeo.....",
                ".....oEeeDo.....",
                "......oDDo......",
                ".......oo......."
        }, palette("gGoEeLD", 0xC89A2A, 0xFFE07A, 0x7A5A10, 0x2EB85A, 0x5FE87A, 0xD8FFE0, 0x14702E)),
                "PNG", resources.resolve("assets/otherside/textures/item/druid_necklace.png").toFile());
        Path dir = resources.resolve("assets/otherside/textures/particle");
        String[][] leaves = {{
                "........",
                "......ww",
                "....wwlw",
                "...wllw.",
                "..wlvw..",
                ".wlvw...",
                ".wvw....",
                "w......."}, {
                "...ww...",
                "..wllw..",
                ".wlvlw..",
                ".wlvllw.",
                "..wvllw.",
                "..wvlw..",
                "...vw...",
                "...v...."}, {
                "........",
                ".ww.....",
                "wllww...",
                "wlvllw..",
                ".wlvllw.",
                "..wwvlw.",
                "....wvw.",
                "......v."}};
        // the wind's faint streak: a soft white dot
        BufferedImage wisp = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                double d = Math.hypot(x - 3.5D, y - 3.5D) / 4.0D;
                int a = (int) Math.round(Math.max(0.0D, 1.0D - d) * Math.max(0.0D, 1.0D - d) * 255.0D);
                wisp.setRGB(x, y, a << 24 | 0xFFFFFF);
            }
        }
        ImageIO.write(wisp, "PNG", dir.resolve("wind_wisp.png").toFile());
        for (int i = 0; i < leaves.length; i++) {
            ImageIO.write(pixelArt(leaves[i], palette("wlv", 0xC8C8C8, 0xF0F0F0, 0x9A9A9A)), "PNG", dir.resolve("falling_leaf_" + i + ".png").toFile());
        }
    }

    /** A Soul (item): a little cyan flame of a spirit with two dark eyes, white at its heart, trailing a wisp. */
    private static void generateSoul(Path resources) throws IOException {
        ImageIO.write(pixelArt(new String[]{
                "................",
                ".......oo.......",
                "......oCCo......",
                ".....oCwwCo.....",
                "....oCwWWwCo....",
                "....oCWWWWCo....",
                "...oCwWWWWwCo...",
                "...oCwWeWeWCo...",
                "...oCwWWWWwCo...",
                "...oCCwWWwCCo...",
                "....oCCwwCCo....",
                ".....ocCCco.....",
                "......occo......",
                ".......oco......",
                "........oco.....",
                ".........o......"
        }, palette("oCcwWe", 0x0E3A44, 0x3FD8E8, 0x2A9AB0, 0xA8F4FF, 0xFFFFFF, 0x0E3A44)),
                "PNG", resources.resolve("assets/otherside/textures/item/soul.png").toFile());
    }

    private static void generateSpiritPortal(Path resources) throws IOException {
        int frames = 16;
        BufferedImage portal = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            double phase = Math.PI * 2.0D * f / frames;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    double dx = (x + 0.5D - 8.0D) / 8.0D;
                    double dy = (y + 0.5D - 8.0D) / 8.0D;
                    double r = Math.sqrt(dx * dx + dy * dy);
                    double a = Math.atan2(dy, dx);
                    // two swirling arms turning with the frames, plus a soft ripple along x
                    double arms = 0.5D + 0.5D * Math.sin(a * 2.0D + r * 6.0D - phase);
                    double ripple = 0.5D + 0.5D * Math.sin((x + y) * 0.7D + phase * 2.0D);
                    double t = Math.min(1.0D, arms * 0.75D + ripple * 0.25D);
                    int rgb = mix(0x2A0E5A, mix(0x7A3FE0, 0x7FE8FF, t), t);
                    int alpha = (int) Math.round(150 + 80 * t);
                    portal.setRGB(x, f * 16 + y, alpha << 24 | rgb);
                }
            }
        }
        ImageIO.write(portal, "PNG", resources.resolve("assets/otherside/textures/block/spirit_portal.png").toFile());
        // the Portal Key (the player's drawing): a violet key, its bit set with pale blue crystal
        ImageIO.write(pixelArt(new String[]{
                "................",
                "...a............",
                "..abc...........",
                ".cdcea..........",
                ".aafcgc.........",
                ".hf.icgc........",
                "....cdaea.......",
                "....aciagc.caaa.",
                "....hf.icbccbgc.",
                "........iacadbc.",
                "........ccagjga.",
                "........abjddgc.",
                "........agegbga.",
                "........acaacac.",
                "........hifhifi.",
                "................"
        }, palette("abcdefghij", 0x813FBE, 0x5EADFF, 0x9856D4, 0xD8EBFF, 0x87C2FF, 0x4C167D, 0x3D85CF, 0x592787, 0x3D1264, 0xAAD4FF)),
                "PNG", resources.resolve("assets/otherside/textures/item/portal_key.png").toFile());
    }

    private static void generateEtherealGoggles(Path resources) throws IOException {
        java.util.Random rnd = new java.util.Random(613L);
        BufferedImage worn = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 11; y++) {
            for (int x = 0; x < 40; x++) {
                int c = shade(GOGGLE_STRAP, (rnd.nextDouble() - 0.5D) * 0.2D);
                if (x % 3 == 0 && (y % 11 == 9 || y % 11 == 10)) {
                    c = shade(GOGGLE_STRAP, 0.45D); // stitches
                }
                worn.setRGB(x, y, 0xFF000000 | c);
            }
        }
        for (int y = 12; y < 20; y++) {
            for (int x = 0; x < 18; x++) {
                worn.setRGB(x, y, 0xFF000000 | shade(GOGGLE_BRASS, (rnd.nextDouble() - 0.4D) * 0.3D));
            }
        }
        for (int y = 12; y < 16; y++) {
            for (int x = 20; x < 28; x++) {
                double shine = Math.max(0.0D, 1.0D - ((x - 20) % 3 + (y - 12)) / 3.5D);
                worn.setRGB(x, y, (0x88 + (int) (shine * 0x50)) << 24 | mix(GOGGLE_GLASS, 0xF0FFFF, shine));
            }
        }
        ImageIO.write(worn, "PNG", resources.resolve("assets/otherside/textures/entity/ethereal_goggles.png").toFile());

        BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                for (double cx : new double[]{4.0D, 11.0D}) {
                    double dx = x - cx;
                    double dy = y - 8.0D;
                    double r = Math.hypot(dx, dy);
                    if (r <= 2.4D) {
                        double shine = Math.max(0.0D, 1.0D - Math.hypot(dx + 1.0D, dy + 1.0D) / 2.2D);
                        icon.setRGB(x, y, 0xD8 << 24 | mix(mix(GOGGLE_GLASS, 0x5AB8E0, Math.max(0.0D, (dx + dy) / 4.0D)), 0xF0FFFF, shine * 0.8D));
                    } else if (r <= 3.5D) {
                        icon.setRGB(x, y, 0xFF000000 | shade(GOGGLE_BRASS, dx + dy < 0 ? 0.25D : -0.25D));
                    }
                }
            }
        }
        for (int x : new int[]{7, 8}) {
            icon.setRGB(x, 7, 0xFF000000 | shade(GOGGLE_BRASS, -0.1D)); // bridge
        }
        for (int[] p : new int[][]{{0, 7}, {0, 8}, {15, 7}, {15, 8}}) {
            icon.setRGB(p[0], p[1], 0xFF000000 | GOGGLE_STRAP); // strap ends
        }
        icon.setRGB(3, 7, 0xFFFFFFFF);
        icon.setRGB(10, 7, 0xFFFFFFFF);
        ImageIO.write(icon, "PNG", resources.resolve("assets/otherside/textures/item/ethereal_goggles.png").toFile());
    }

    private static final int XRAY_METAL = 0x2E2A36;
    private static final int XRAY_PURPLE = 0x9A3CFF;

    /**
     * X-Ray Vision: half a pair of glasses. Worn texture (32x32, see XRayMonocleLayer): dark metal for the frame and
     * the arm, translucent purple glass for the lens (brighter at its top-left), bright purple for the gem and the
     * inlay. Item: the round purple lens in its rim, the temple arm and the broken stub of the bridge.
     */
    private static void generateXRayMonocle(Path resources) throws IOException {
        java.util.Random rnd = new java.util.Random(29L);
        BufferedImage worn = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 16; x++) {
                worn.setRGB(x, y, 0xFF000000 | shade(XRAY_METAL, (rnd.nextDouble() - 0.3D) * 0.25D));
            }
        }
        for (int y = 0; y < 4; y++) {
            for (int x = 16; x < 24; x++) {
                int lx = (x - 16) % 3;
                double shine = 1.0D - (lx + y) / 4.0D;
                int c = mix(0x5A1EA0, 0xD8A8FF, Math.max(0.0D, shine) * 0.7D);
                worn.setRGB(x, y, (0x90 + (int) (shine * 0x40)) << 24 | c);
            }
        }
        for (int y = 8; y < 18; y++) {
            for (int x = 16; x < 32; x++) {
                worn.setRGB(x, y, 0xFF000000 | shade(XRAY_PURPLE, (rnd.nextDouble() - 0.5D) * 0.2D));
            }
        }
        ImageIO.write(worn, "PNG", resources.resolve("assets/otherside/textures/entity/xray_monocle.png").toFile());

        BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        double cx = 6.5D, cy = 8.5D;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double r = Math.hypot(x - cx, y - cy);
                if (r <= 3.4D) {
                    double shine = Math.max(0.0D, 1.0D - Math.hypot(x - (cx - 1.5D), y - (cy - 1.5D)) / 3.0D);
                    icon.setRGB(x, y, 0xC0 << 24 | mix(0x6A22C0, 0xE0C0FF, shine * 0.8D));
                } else if (r <= 4.6D) {
                    boolean lit = x + y < cx + cy;
                    icon.setRGB(x, y, 0xFF000000 | shade(XRAY_METAL, lit ? 0.35D : -0.05D));
                }
            }
        }
        // temple arm toward the top right, a purple tip at its end
        int[][] arm = {{11, 6}, {12, 5}, {13, 4}, {14, 3}, {14, 2}};
        for (int[] p : arm) {
            icon.setRGB(p[0], p[1], 0xFF000000 | shade(XRAY_METAL, 0.2D));
        }
        icon.setRGB(15, 2, 0xFF000000 | XRAY_PURPLE);
        icon.setRGB(15, 1, 0xFF000000 | XRAY_PURPLE);
        // the broken bridge on the left: a stub and its jagged end
        icon.setRGB(1, 8, 0xFF000000 | shade(XRAY_METAL, 0.2D));
        icon.setRGB(0, 9, 0xFF000000 | shade(XRAY_METAL, 0.0D));
        icon.setRGB(0, 7, 0xFF000000 | shade(XRAY_METAL, -0.1D));
        // purple gem on the rim, a glint on the glass
        icon.setRGB(10, 5, 0xFF000000 | 0xC070FF);
        icon.setRGB(9, 4, 0xFF000000 | XRAY_PURPLE);
        icon.setRGB(5, 7, 0xFFFFFFFF);
        ImageIO.write(icon, "PNG", resources.resolve("assets/otherside/textures/item/xray_monocle.png").toFile());
    }

    /** Power Bribe: a gold coin with a raised rim, a violet gem set in a crown in its middle and a glint of light. */
    private static void generatePowerBribe(Path resources) throws IOException {
        BufferedImage coin = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double dx = x - 7.5D;
                double dy = y - 7.5D;
                double r = Math.hypot(dx, dy);
                if (r > 7.0D) {
                    continue;
                }
                // lit from the top left
                double light = 0.5D - (dx + dy) / 20.0D;
                int c;
                if (r > 5.8D) {
                    c = shade(0xE0A82A, light * 0.5D - 0.15D); // rim
                } else if (r > 5.0D) {
                    c = shade(0x9A6A10, -0.1D); // groove inside the rim
                } else {
                    c = shade(0xF2C640, light * 0.4D - 0.1D); // face
                }
                coin.setRGB(x, y, 0xFF000000 | c);
            }
        }
        // a little crown on the face, a violet gem below its points
        int crown = 0xB07A12;
        for (int x = 5; x <= 10; x++) {
            coin.setRGB(x, 9, 0xFF000000 | crown);
            coin.setRGB(x, 8, 0xFF000000 | crown);
        }
        for (int[] p : new int[][]{{5, 7}, {5, 6}, {7, 7}, {8, 7}, {7, 6}, {8, 6}, {7, 5}, {10, 7}, {10, 6}}) {
            coin.setRGB(p[0], p[1], 0xFF000000 | crown);
        }
        coin.setRGB(7, 8, 0xFF9A3CFF);
        coin.setRGB(8, 8, 0xFF6A1EB0);
        coin.setRGB(7, 10, 0xFFFFF0A0);
        // glint on the rim
        coin.setRGB(4, 2, 0xFFFFFFFF);
        coin.setRGB(3, 3, 0xFFFFF6C0);
        coin.setRGB(2, 4, 0xFFFFF6C0);
        ImageIO.write(coin, "PNG", resources.resolve("assets/otherside/textures/item/power_bribe.png").toFile());
    }

    // ------------------------------------------------------------------
    // Stone Sentinel: open mountain-top temple with a dormant portal behind it
    // ------------------------------------------------------------------

    public static final String SENTINEL_STRUCTURE = "data/otherside/structure/sentinel_temple.nbt";
    public static final int SENTINEL_X = com.marco.otherside.world.GuardianTemple.SIZE_X;
    public static final int SENTINEL_Y = com.marco.otherside.world.GuardianTemple.SIZE_Y;
    public static final int SENTINEL_Z = com.marco.otherside.world.GuardianTemple.SIZE_Z;
    /** The pillar left broken (a charge long ago): shorter, its top torn, rubble round it. */
    public static final int BROKEN_PILLAR = 6;

    /** A steady hash of a block (0..1): the same block always gets the same texture. */
    private static double arenaHash(int x, int y, int z, int salt) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ salt * 2654435761L;
        h ^= h >>> 13;
        h *= 0x5bd1e995L;
        h ^= h >>> 15;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    /** Stone bricks textured as worn: a cracked one here and there, moss creeping in toward the edge (outward 0..1). */
    private static String wornBricks(int x, int y, int z, double outward) {
        double r = arenaHash(x, y, z, 7);
        if (r < 0.07D) {
            return "minecraft:cracked_stone_bricks";
        }
        if (r < 0.07D + 0.10D * outward) {
            return "minecraft:mossy_stone_bricks";
        }
        return "minecraft:stone_bricks";
    }

    private static String stairs(String block, String facing, boolean top) {
        return "minecraft:" + block + "[facing=" + facing + ",half=" + (top ? "top" : "bottom") + ",shape=straight,waterlogged=false]";
    }

    /** Which way a block at (dx, dz) from a centre looks toward it (the high side of a stair climbing to the centre). */
    private static String toward(int dx, int dz) {
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx < 0 ? "east" : "west";
        }
        return dz < 0 ? "south" : "north";
    }

    /**
     * 1.65.0: the Portal Guardian's arena, built from {@link com.marco.otherside.world.GuardianTemple}'s measures (the old
     * hand-built square temple is replaced). Following the building rules (circle and rectangles, the tallest towers by the
     * gate, frame and recessed panel, worn texture by position):
     * <ul>
     *   <li>a round floor of stone bricks (radius 21) on a foundation sunk into the ground, with rings of polished andesite,
     *       deepslate and chiseled bricks and eight spokes running to a raised dais in the middle, where the Guardian
     *       stands;</li>
     *   <li>a low ring wall with crenels and sixteen posts carrying soul lanterns, open to the south (the way in) and to
     *       the north (the gate);</li>
     *   <li>eight great pillars (3 by 3, 11 tall, base and capital of stairs) on a ring of 14 between the four winds, for
     *       the Guardian to be lured into; one is already broken, its rubble round it;</li>
     *   <li>the gate of the portal on the north side: a raised deepslate dais, a frame of deepslate with a 5 by 7 opening
     *       and a crown, and two obelisks either side, the tallest things there.</li>
     * </ul>
     */
    public static CompoundTag buildSentinelTemple() {
        StructureBuilder s = new StructureBuilder(SENTINEL_X, SENTINEL_Y, SENTINEL_Z);
        int cx = com.marco.otherside.world.GuardianTemple.ARENA_X;
        int cz = com.marco.otherside.world.GuardianTemple.ARENA_Z;
        int fy = com.marco.otherside.world.GuardianTemple.FLOOR_Y;
        int fr = com.marco.otherside.world.GuardianTemple.FLOOR_RADIUS;
        double outer = fr + 2.5D;
        int pz = com.marco.otherside.world.GuardianTemple.PORTAL_Z;
        int half = com.marco.otherside.world.GuardianTemple.PORTAL_HALF_WIDTH;
        int pBottom = com.marco.otherside.world.GuardianTemple.PORTAL_BOTTOM;
        int pTop = pBottom + com.marco.otherside.world.GuardianTemple.PORTAL_HEIGHT; // the lintel
        // --- foundation and floor of the round arena
        for (int x = 0; x < SENTINEL_X; x++) {
            for (int z = 0; z < SENTINEL_Z; z++) {
                int dx = x - cx;
                int dz = z - cz;
                double d = Math.sqrt(dx * dx + dz * dz);
                boolean gatePlatform = z >= pz - 4 && z <= cz - fr + 1 && Math.abs(dx) <= 9;
                if (d > outer && !gatePlatform) {
                    continue;
                }
                double outward = Math.min(1.0D, d / outer);
                for (int y = 0; y < fy; y++) {
                    // dark and rough below, cleaner up toward the floor
                    double r = arenaHash(x, y, z, 3);
                    String block = switch (y) {
                        case 0 -> r < 0.45D ? "minecraft:cobblestone" : r < 0.75D ? "minecraft:mossy_cobblestone" : "minecraft:tuff";
                        case 1 -> r < 0.5D ? "minecraft:cobblestone" : r < 0.8D ? "minecraft:stone" : "minecraft:mossy_cobblestone";
                        case 2 -> r < 0.6D ? "minecraft:stone_bricks" : r < 0.85D ? "minecraft:cobblestone" : "minecraft:mossy_stone_bricks";
                        default -> "minecraft:polished_andesite"; // a band under the floor's edge
                    };
                    s.set(x, y, z, block);
                }
                String floor;
                if (gatePlatform && d > fr + 0.5D) {
                    floor = arenaHash(x, fy, z, 5) < 0.3D ? "minecraft:cracked_deepslate_tiles" : "minecraft:deepslate_tiles";
                } else if (d >= fr + 0.5D) {
                    floor = wornBricks(x, fy, z, 1.0D);
                } else if (d >= 16.5D && d < 17.5D) {
                    floor = "minecraft:deepslate_tiles";
                } else if (d >= 10.0D && d < 11.0D) {
                    floor = "minecraft:chiseled_stone_bricks";
                } else if (d >= 4.5D && d < 5.5D) {
                    floor = "minecraft:polished_deepslate";
                } else {
                    double a = Math.atan2(dz, dx);
                    double spoke = Math.abs(Math.IEEEremainder(a, Math.PI / 4.0D)) * d;
                    floor = d >= 5.5D && d < 16.5D && spoke < 0.6D ? "minecraft:polished_andesite" : wornBricks(x, fy, z, outward);
                }
                s.set(x, fy, z, floor);
            }
        }
        // --- the dais in the middle: a disc one block up, stairs climbing to it, chiseled bricks under the Guardian
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < 1.5D) {
                    s.set(cx + dx, fy + 1, cz + dz, "minecraft:chiseled_stone_bricks");
                } else if (d < 2.6D) {
                    s.set(cx + dx, fy + 1, cz + dz, "minecraft:polished_andesite");
                } else if (d < 3.6D) {
                    boolean diagonal = Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1;
                    s.set(cx + dx, fy + 1, cz + dz, diagonal ? "minecraft:polished_andesite_slab[type=bottom,waterlogged=false]"
                            : stairs("polished_andesite_stairs", toward(dx, dz), false));
                }
            }
        }
        // --- the ring wall: two courses of brick, crenels on top, posts with soul lanterns; open south and north
        for (int x = 0; x < SENTINEL_X; x++) {
            for (int z = 0; z < SENTINEL_Z; z++) {
                int dx = x - cx;
                int dz = z - cz;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < fr + 0.5D || d > outer) {
                    continue;
                }
                if ((dz > 0 && Math.abs(dx) <= 2) || (dz < 0 && Math.abs(dx) <= 5)) {
                    continue; // the way in and the gate
                }
                s.set(x, fy + 1, z, wornBricks(x, fy + 1, z, 1.0D));
                s.set(x, fy + 2, z, wornBricks(x, fy + 2, z, 0.8D));
                boolean crenel = (Math.floorMod((int) Math.round(Math.atan2(dz, dx) * outer), 2) == 0) && d > fr + 1.5D;
                if (crenel) {
                    s.set(x, fy + 3, z, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]");
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            double a = Math.toRadians(11.25D + 22.5D * i);
            int x = cx + (int) Math.round(Math.cos(a) * (fr + 1.5D));
            int z = cz + (int) Math.round(Math.sin(a) * (fr + 1.5D));
            int dx = x - cx;
            int dz = z - cz;
            if ((dz > 0 && Math.abs(dx) <= 3) || (dz < 0 && Math.abs(dx) <= 6)) {
                continue;
            }
            for (int y = fy + 1; y <= fy + 4; y++) {
                s.set(x, y, z, y == fy + 4 ? "minecraft:chiseled_stone_bricks" : "minecraft:polished_andesite");
            }
            s.set(x, fy + 5, z, "minecraft:soul_lantern[hanging=false,waterlogged=false]");
        }
        // --- the pillars
        int top = fy + com.marco.otherside.world.GuardianTemple.PILLAR_HEIGHT;
        for (int i = 0; i < com.marco.otherside.world.GuardianTemple.PILLARS; i++) {
            net.minecraft.core.BlockPos p = com.marco.otherside.world.GuardianTemple.pillar(i);
            boolean broken = i == BROKEN_PILLAR;
            int shaftTop = broken ? fy + 5 : top - 1;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int x = p.getX() + dx;
                    int z = p.getZ() + dz;
                    boolean core = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                    boolean ring = !core && !(Math.abs(dx) == 2 && Math.abs(dz) == 2);
                    if (ring) {
                        // the base's stairs, and the capital's overhang (upside down)
                        String facing = toward(dx, dz);
                        s.set(x, fy + 1, z, stairs("stone_brick_stairs", facing, false));
                        if (!broken) {
                            s.set(x, top, z, stairs("stone_brick_stairs", facing, true));
                        }
                        continue;
                    }
                    if (!core) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    s.set(x, fy + 1, z, "minecraft:polished_andesite");
                    for (int y = fy + 2; y <= shaftTop; y++) {
                        if (broken && y == shaftTop && arenaHash(x, y, z, 11) < 0.45D) {
                            continue; // torn off
                        }
                        String block;
                        if (y == fy + 6) {
                            block = "minecraft:chiseled_stone_bricks"; // a carved band
                        } else if (corner) {
                            block = "minecraft:polished_andesite"; // the frame
                        } else if (dx == 0 && dz == 0) {
                            block = "minecraft:stone_bricks";
                        } else {
                            block = broken ? "minecraft:cracked_stone_bricks" : wornBricks(x, y, z, 0.6D);
                        }
                        s.set(x, y, z, block);
                    }
                    if (!broken) {
                        s.set(x, top, z, "minecraft:polished_andesite");
                        s.set(x, top + 1, z, dx == 0 && dz == 0 ? "minecraft:chiseled_stone_bricks" : "minecraft:stone_brick_slab[type=bottom,waterlogged=false]");
                    }
                }
            }
            if (!broken) {
                s.set(p.getX(), top + 2, p.getZ(), "minecraft:soul_lantern[hanging=false,waterlogged=false]");
            } else {
                // its rubble, fallen toward the middle
                for (int n = 0; n < 14; n++) {
                    double a = arenaHash(i, n, 1, 13) * Math.PI * 2.0D;
                    double r = 2.0D + arenaHash(i, n, 2, 13) * 3.5D;
                    int x = p.getX() + (int) Math.round(Math.cos(a) * r);
                    int z = p.getZ() + (int) Math.round(Math.sin(a) * r);
                    if (s.get(x, fy + 1, z) == null) {
                        double k = arenaHash(x, n, z, 17);
                        s.set(x, fy + 1, z, k < 0.4D ? "minecraft:cobblestone_slab[type=bottom,waterlogged=false]"
                                : k < 0.7D ? "minecraft:stone_brick_slab[type=bottom,waterlogged=false]" : "minecraft:cracked_stone_bricks");
                    }
                }
            }
        }
        // --- the gate: a raised dais, the frame, its crown, two obelisks
        for (int x = cx - 9; x <= cx + 9; x++) {
            for (int z = pz - 3; z <= pz + 3; z++) {
                s.set(x, fy + 1, z, Math.abs(x - cx) <= 1 && z > pz ? "minecraft:chiseled_deepslate" : "minecraft:polished_deepslate");
            }
            s.set(x, fy + 1, pz + 4, stairs("polished_deepslate_stairs", "north", false));
        }
        for (int x = cx - half - 2; x <= cx + half + 2; x++) {
            for (int z = pz - 1; z <= pz + 1; z++) {
                boolean side = Math.abs(x - cx) > half;
                for (int y = pBottom - 1; y <= pTop; y++) {
                    boolean opening = !side && y >= pBottom && y < pTop;
                    if (opening) {
                        continue;
                    }
                    if (!side && z != pz && y < pTop) {
                        continue;
                    }
                    String block;
                    if (y == pBottom - 1) {
                        block = side ? "minecraft:polished_deepslate" : "minecraft:chiseled_deepslate"; // the threshold
                    } else if (y == pTop) {
                        block = z == pz ? "minecraft:polished_deepslate" : "minecraft:deepslate_tiles";
                    } else if (Math.abs(x - cx) == half + 1 && z == pz) {
                        block = (y - pBottom) % 3 == 1 ? "minecraft:chiseled_deepslate" : "minecraft:polished_deepslate";
                    } else {
                        block = arenaHash(x, y, z, 19) < 0.15D ? "minecraft:cracked_deepslate_bricks" : "minecraft:deepslate_bricks";
                    }
                    s.set(x, y, z, block);
                }
            }
        }
        // the crown over the lintel
        for (int x = cx - half - 3; x <= cx + half + 3; x++) {
            int dx = x - cx;
            String block = Math.abs(dx) == half + 3 ? stairs("deepslate_tile_stairs", dx < 0 ? "east" : "west", false) : "minecraft:deepslate_tiles";
            s.set(x, pTop + 1, pz, block);
            if (Math.abs(dx) <= 1) {
                s.set(x, pTop + 2, pz, dx == 0 ? "minecraft:chiseled_deepslate" : "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]");
            }
        }
        s.set(cx, pTop + 3, pz, "minecraft:soul_lantern[hanging=false,waterlogged=false]");
        // the obelisks
        for (int side = -1; side <= 1; side += 2) {
            int ox = cx + side * 7;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    for (int y = fy + 2; y <= SENTINEL_Y - 5; y++) {
                        String block;
                        if (y == fy + 6 || y == fy + 11) {
                            block = "minecraft:chiseled_deepslate";
                        } else if (corner) {
                            block = "minecraft:polished_deepslate";
                        } else {
                            block = arenaHash(ox + dx, y, pz + dz, 23) < 0.12D ? "minecraft:cracked_deepslate_bricks" : "minecraft:deepslate_bricks";
                        }
                        s.set(ox + dx, y, pz + dz, block);
                    }
                    int capital = SENTINEL_Y - 4;
                    s.set(ox + dx, capital, pz + dz, corner ? "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]" : "minecraft:polished_deepslate");
                }
            }
            s.set(ox, SENTINEL_Y - 3, pz, "minecraft:chiseled_deepslate");
            s.set(ox, SENTINEL_Y - 2, pz, "minecraft:soul_lantern[hanging=false,waterlogged=false]");
            // soul lanterns lighting the way up to the gate
            s.set(cx + side * 4, fy + 2, pz + 3, "minecraft:soul_lantern[hanging=false,waterlogged=false]");
        }
        // --- moss creeping over the outer floor
        for (int x = 0; x < SENTINEL_X; x++) {
            for (int z = 0; z < SENTINEL_Z; z++) {
                int dx = x - cx;
                int dz = z - cz;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 17.5D && d < fr + 0.5D && s.get(x, fy + 1, z) == null && arenaHash(x / 2, 0, z / 2, 29) < 0.18D
                        && arenaHash(x, 1, z, 31) < 0.7D) {
                    s.set(x, fy + 1, z, "minecraft:moss_carpet");
                }
            }
        }
        // --- air over all of it (the mountain's rock and snow cleared away); nothing is placed outside its shape
        for (int x = 0; x < SENTINEL_X; x++) {
            for (int z = 0; z < SENTINEL_Z; z++) {
                if (s.get(x, fy, z) == null) {
                    continue;
                }
                for (int y = fy + 1; y < SENTINEL_Y; y++) {
                    if (s.get(x, y, z) == null) {
                        s.set(x, y, z, AIR);
                    }
                }
            }
        }
        // --- the Guardian on its dais, facing south (its back to the portal)
        CompoundTag sentinel = new CompoundTag();
        sentinel.putString("id", "otherside:stone_sentinel");
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(0.0F));
        rotation.add(FloatTag.valueOf(0.0F));
        sentinel.put("Rotation", rotation);
        sentinel.putBoolean("PersistenceRequired", true);
        net.minecraft.core.BlockPos home = com.marco.otherside.world.GuardianTemple.HOME;
        s.addEntity(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, sentinel);
        return s.build();
    }

    private static int shade(int rgb, double amount) {
        int r = (int) Math.max(0, Math.min(255, (rgb >> 16 & 255) * (1.0D + amount)));
        int g = (int) Math.max(0, Math.min(255, (rgb >> 8 & 255) * (1.0D + amount)));
        int b = (int) Math.max(0, Math.min(255, (rgb & 255) * (1.0D + amount)));
        return r << 16 | g << 8 | b;
    }

    /**
     * The Portal Guardian (the Stone Sentinel's body): its texture comes from its Blockbench model
     * (tools/bbmodel_to_java.py writes portal_guardian.png); here only the glow maps are derived from it. Its bright
     * saturated pixels (the cyan crystals and eyes, the runes) glow cyan once it wakes; in fury the same pixels glow
     * red-orange.
     */
    private static void generateSentinelTextures(Path resources) throws IOException {
        Path entity = resources.resolve("assets/otherside/textures/entity");
        BufferedImage base = ImageIO.read(entity.resolve("portal_guardian.png").toFile());
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage glow = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        BufferedImage fury = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = base.getRGB(x, y);
                if ((argb >>> 24) < 128) {
                    continue;
                }
                int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                if (max >= 170 && max - min >= 70) {
                    glow.setRGB(x, y, argb | 0xFF000000);
                    int heat = Math.min(255, 60 + (max - 170));
                    fury.setRGB(x, y, 0xFF000000 | 255 << 16 | heat << 8 | 24);
                }
            }
        }
        ImageIO.write(glow, "PNG", entity.resolve("portal_guardian_glow.png").toFile());
        ImageIO.write(fury, "PNG", entity.resolve("portal_guardian_glow_fury.png").toFile());
    }

    /** Runes carved down both halves of the tower shield (x, y on its 26x40 front face). */
    private static final int[][] SENTINEL_RUNES = {
            {5, 4}, {5, 5}, {6, 5}, {5, 6}, {19, 4}, {20, 4}, {20, 5}, {20, 6}, {19, 6},
            {5, 19}, {6, 20}, {5, 21}, {6, 22}, {19, 19}, {19, 20}, {20, 20}, {19, 21},
            {5, 28}, {5, 29}, {6, 29}, {6, 30}, {20, 28}, {19, 29}, {20, 30}, {19, 31},
            {12, 23}, {13, 23}, {12, 27}, {13, 27}, {12, 31}, {13, 31}, {12, 35}, {13, 35}};

    // ------------------------------------------------------------------
    // Tentacle Pack (Agent B-75 tentacles) and the accessory panel icons
    // ------------------------------------------------------------------

    private static final int GUNMETAL = 0x3A3D46;
    private static final int GUNMETAL_DARK = 0x24262C;
    private static final int GUNMETAL_LIGHT = 0x5C616E;
    private static final int AMBER = 0xFFB000;

    private static void generateTentacleTextures(Path resources) throws IOException {
        // Entity skin, 32x32: left half = tentacle (4 faces of 4 px, length runs down v), right half = pack case
        BufferedImage skin = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 16; x++) {
                int face = x % 4;
                int rgb = face == 0 ? GUNMETAL_LIGHT : face == 3 ? GUNMETAL_DARK : GUNMETAL;
                if (y % 4 == 3) {
                    rgb = GUNMETAL_DARK; // segment joints
                } else if (y % 8 == 1 && (face == 1 || face == 2)) {
                    rgb = AMBER; // status light on every other segment
                }
                skin.setRGB(x, y, 0xFF000000 | rgb);
            }
            for (int x = 16; x < 32; x++) {
                boolean rim = x == 16 || x == 31 || y == 0 || y == 31;
                int rgb = rim ? GUNMETAL_DARK : (x + y) % 9 == 0 ? GUNMETAL_LIGHT : GUNMETAL;
                if (y >= 6 && y <= 8 && x >= 20 && x <= 27) {
                    rgb = AMBER; // visor-like light strip
                } else if ((y == 14 || y == 22) && x > 17 && x < 30) {
                    rgb = GUNMETAL_DARK; // panel seams
                } else if ((x == 19 || x == 28) && (y == 18 || y == 26)) {
                    rgb = GUNMETAL_LIGHT; // rivets
                }
                skin.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        ImageIO.write(skin, "PNG", resources.resolve("assets/otherside/textures/entity/tentacle.png").toFile());

        // The item icon is hand-drawn (textures/item/tentacle_pack.png)

        // Panel slot icons (drawn while the slot is empty): pale outlines like the vanilla armor slot icons
        Path gui = resources.resolve("assets/otherside/textures/gui/accessory");
        Files.createDirectories(gui);
        // Back slot: a backpack (handle, flap, front pocket), same outline colour as vanilla's slot icons
        String[] back = {
                "................",
                "......####......",
                "......#..#......",
                "...##########...",
                "..#..........#..",
                "..#.########.#..",
                "..#.#......#.#..",
                "..#.########.#..",
                "..#..........#..",
                "..#...####...#..",
                "..#...#..#...#..",
                "..#...####...#..",
                "..#..........#..",
                "...##########...",
                "................",
                "................"};
        writeOutline(gui.resolve("back.png"), back);
    }

    private static void writeOutline(Path file, String[] rows) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (rows[y].charAt(x) == '#') {
                    img.setRGB(x, y, 0xFF555555);
                }
            }
        }
        ImageIO.write(img, "PNG", file.toFile());
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 255) * 3 / 4, g = (rgb >> 8 & 255) * 3 / 4, b = (rgb & 255) * 3 / 4;
        return r << 16 | g << 8 | b;
    }

    private static void tent(StructureBuilder s, int x0, int z0, String wool) {
        for (int z = z0; z <= z0 + 6; z++) {
            s.set(x0, 1, z, wool);
            s.set(x0 + 4, 1, z, wool);
            s.set(x0 + 1, 2, z, wool);
            s.set(x0 + 3, 2, z, wool);
            s.set(x0 + 2, 3, z, wool);
        }
        for (int x = x0 + 1; x <= x0 + 3; x++) {
            s.set(x, 1, z0, wool);
            for (int z = z0 + 1; z <= z0 + 6; z++) {
                s.set(x, 0, z, "minecraft:spruce_planks");
            }
        }
        s.set(x0 + 2, 2, z0, wool);
    }

    // ------------------------------------------------------------------
    // Red Bat, its wing and the Bat Wings accessory
    // ------------------------------------------------------------------

    /** Reads a vanilla texture from the classpath, or from the Minecraft resources jar of the dev environment. */
    private static BufferedImage readVanilla(Path root, String path) throws IOException {
        try (var in = AssetGenerator.class.getResourceAsStream("/" + path)) {
            if (in != null) {
                return ImageIO.read(in);
            }
        }
        try (var stream = Files.list(root.resolve("build/moddev/artifacts"))) {
            Path jar = stream.filter(f -> f.getFileName().toString().contains("client-extra")).findFirst()
                    .orElseThrow(() -> new IOException("Minecraft resources jar not found"));
            try (var zip = new java.util.zip.ZipFile(jar.toFile())) {
                return ImageIO.read(zip.getInputStream(zip.getEntry(path)));
            }
        }
    }

    private static final int BAT_RED_DARK = 0x2A0508;
    private static final int BAT_RED = 0xB0202A;
    private static final int BAT_BONE = 0x3A2224;

    private static void generateBatTextures(Path root, Path resources) throws IOException {
        Path entity = resources.resolve("assets/otherside/textures/entity");
        Path item = resources.resolve("assets/otherside/textures/item");
        // Red Bat: the vanilla bat recoloured by brightness into crimson, the eyes kept bright
        BufferedImage bat = readVanilla(root, "assets/minecraft/textures/entity/bat.png");
        BufferedImage red = new BufferedImage(bat.getWidth(), bat.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < bat.getHeight(); y++) {
            for (int x = 0; x < bat.getWidth(); x++) {
                int argb = bat.getRGB(x, y);
                int a = argb >>> 24;
                if (a == 0) {
                    continue;
                }
                int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
                double lum = (0.3D * r + 0.59D * g + 0.11D * b) / 255.0D;
                int color = mix(BAT_RED_DARK, BAT_RED, Math.min(1.0D, Math.pow(lum, 0.8D) * 1.6D));
                if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 80 && lum > 0.45D) {
                    color = 0xFFD84A; // eyes
                }
                red.setRGB(x, y, a << 24 | color);
            }
        }
        ImageIO.write(red, "PNG", entity.resolve("red_bat.png").toFile());

        // Worn wings (64x32, see BatWingsModel): bone boxes along the top rows (arm, leading finger, wrist knob, the pale
        // thumb claw), then the membranes as pixel art, texel for texel with the model: the inner one (8x13: arm on top,
        // body on the left) and the hand (12x14: fingers fanning from the wrist to a scalloped edge, a lighter line
        // where the light shows through the thin edge). Each zero-thickness membrane has its back face mirrored, so both
        // faces land on the same texels and never flicker.
        BufferedImage wings = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        java.util.Random rnd = new java.util.Random(11L);
        for (int[] r : new int[][]{{0, 0, 18, 2}, {20, 0, 26, 2}, {46, 0, 6, 3}}) {
            for (int y = r[1]; y < r[1] + r[3]; y++) {
                for (int x = r[0]; x < r[0] + r[2]; x++) {
                    wings.setRGB(x, y, 0xFF000000 | shade(BAT_BONE, (y == r[1] ? 0.25D : 0.0D) + (rnd.nextDouble() - 0.5D) * 0.15D));
                }
            }
        }
        fill(wings, 54, 0, 3, 3, 0xE8DCC8); // claw
        fill(wings, 54, 2, 3, 1, 0x9A8A78);
        String[] inner = {
                "RRRRRRRR",
                "RRRRRRRR",
                "RRRRRRRR",
                "RRRRRRRR",
                "rrrrrrrr",
                "rrrrrrrr",
                "rrrrrrrr",
                "rrrrrrrr",
                "rrreerrr",
                "qeenneqq",
                "enn..neq",
                "n.....ne",
                ".......n"
        };
        String[] hand = {
                "RRRRRRRRRRRe",
                "bbRRRRRRRRen",
                "bRbbRRRRRen.",
                "bRbRbbRRRn..",
                "RbRbRRbbRRn.",
                "rbrbrrrrbbee",
                "rbrrbrrrrebb",
                "rbrrbrrren..",
                "rbrrrbren...",
                "qbqqqbqn....",
                "qqbqeebn....",
                "qqbennbn....",
                "eebn...b....",
                "nnb........."
        };
        Map<Character, Integer> membrane = palette("Rrqneb", 0xC82C3C, 0x9E1C2C, 0x741220, 0x400810, 0xD8505C, BAT_BONE);
        blitGrid(wings, inner, membrane, 0, 4, false);
        blitGrid(wings, inner, membrane, 8, 4, true);
        blitGrid(wings, hand, membrane, 16, 4, false);
        blitGrid(wings, hand, membrane, 28, 4, true);
        ImageIO.write(wings, "PNG", entity.resolve("bat_wings.png").toFile());
        // Glow of the veins (drawn additively in the air): the finger bones of the membranes, and a faint ember along
        // the dark trailing edge
        BufferedImage veins = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 4; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                int argb = wings.getRGB(x, y);
                if ((argb >>> 24) == 0) {
                    continue;
                }
                boolean edge = y + 1 >= 32 || (wings.getRGB(x, y + 1) >>> 24) == 0;
                if ((argb & 0xFFFFFF) == BAT_BONE) {
                    veins.setRGB(x, y, 0xFFFF3048);
                } else if (edge) {
                    veins.setRGB(x, y, 0xFF7A0A16);
                }
            }
        }
        ImageIO.write(veins, "PNG", entity.resolve("bat_wings_glow.png").toFile());

        // Items: one wing (the Red Bat Wing), and the pair joined by a Fairy Crystal clasp (Bat Wings). Pixel art: a
        // crimson membrane lighter toward the top, finger bones from the wrist, a scalloped trailing edge with a dark rim
        // and the pale thumb claw
        Map<Character, Integer> wingPalette = palette("oRrqnbBkgG", 0x22070B, 0xD43C4A, 0xAC2230, 0x7E1422, 0x4E0A14,
                0x6E1A26, 0x8E4048, 0xF0E4D0, 0xD8B4FF, 0x8A56E0);
        ImageIO.write(pixelArt(new String[]{
                ".obooo..........",
                ".oRbbboo........",
                ".oRRRbbbook.....",
                "oRRRRRRbbbo.....",
                "oRRRRbbbbbo.....",
                "nbbbbbrbbbBo....",
                "onnrrrbbbrBBo...",
                ".oorrbbrbrrBo...",
                "..orbbrbbrrBBo..",
                ".orbbrrbrrrrBo..",
                ".obboqqbqqqqBBo.",
                "..ooonbbnqqqqBo.",
                ".....obnonqqqBBo",
                ".....obo.oqqqqBo",
                "......o..onqqqqo",
                "..........onnnnn"
        }, wingPalette), "PNG", item.resolve("red_bat_wing.png").toFile());
        ImageIO.write(pixelArt(new String[]{
                "................",
                ".oko........oko.",
                "oRbRo......oRbRo",
                "oRbBRo....oRBbRo",
                "obbbBBooooBBbbbo",
                "obbbrBBrrBBrbbbo",
                "obbbrrrBBrrrbbbo",
                "obrbbrrgGrrbbrbo",
                "obnbbrrGgrrbbnbo",
                ".oobqbqqqqbqboo.",
                "..obqbqnnqbqbo..",
                "..obnoboobonbo..",
                "...oo.o..o.oo...",
                "................",
                "................",
                "................"
        }, wingPalette), "PNG", item.resolve("bat_wings.png").toFile());
    }

    // ------------------------------------------------------------------
    // The Spirit Dimension's roots (client/SpiritRoots)
    // ------------------------------------------------------------------

    /**
     * The roots laid over every block in the Spirit Dimension: one tile covering 8x8 blocks (16 px each), seamless,
     * transparent except for the roots, in a see-through cyan so the block still shows through them:
     * <ul>
     *   <li>thick roots winding across the blocks, with a darker rim, a grain of bark along them and a bright vein
     *       down the middle;</li>
     *   <li>thinner roots branching between them, and patches of fine rootlets;</li>
     *   <li>faint hair-thin capillaries over everything;</li>
     *   <li>glowing knots on the thick roots and a few specks of spores around them (the brightest pixels, which the
     *       shader makes pulse).</li>
     * </ul>
     */
    private static void generateSpiritRoots(Path resources) throws IOException {
        Path dir = resources.resolve("assets/otherside/textures/environment");
        Files.createDirectories(dir);
        int blocks = 8;
        int size = blocks * 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        double[][] thick = new double[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double px = (x + 0.5D) / 16.0D;
                double py = (y + 0.5D) / 16.0D;
                // thick roots: t runs 0 at the rim to 1 down the middle
                double ridge = 1.0D - Math.abs(rootNoise(px * 0.5D, py * 0.5D, blocks / 2) * 2.0D - 1.0D);
                double body = smooth(0.78D, 0.86D, ridge);
                double t = Math.max(0.0D, Math.min(1.0D, (ridge - 0.8D) / 0.2D));
                thick[y][x] = body;
                // thinner roots between them
                double midRidge = 1.0D - Math.abs(rootNoise(px + 11.0D, py + 11.0D, blocks) * 2.0D - 1.0D);
                double mid = smooth(0.88D, 0.94D, midRidge);
                // patches of fine rootlets
                double small = rootNoise(px * 2.0D + 7.0D, py * 2.0D + 7.0D, blocks * 2);
                double patch = rootNoise(px * 0.25D + 3.0D, py * 0.25D + 3.0D, blocks / 4) >= 0.35D ? 1.0D : 0.0D;
                double rootlets = smooth(0.88D, 0.96D, 1.0D - Math.abs(small * 2.0D - 1.0D)) * patch;
                // hair-thin capillaries everywhere
                double hair = smooth(0.95D, 0.99D, 1.0D - Math.abs(rootNoise(px * 4.0D + 5.0D, py * 4.0D + 5.0D, blocks * 4) * 2.0D - 1.0D));
                // grain of bark: fine noise, stretched a little so it reads as fibres
                double grain = rootNoise(px * 7.0D + 1.0D, py * 3.5D + 1.0D, blocks * 7) * 0.6D
                        + rootNoise(px * 3.5D + 2.0D, py * 7.0D + 2.0D, blocks * 7) * 0.4D;

                double a = 0.0D;
                double red = 0;
                double green = 0;
                double blue = 0;
                if (body > 0.0D) {
                    double rim = 1.0D - smooth(0.0D, 0.35D, t);
                    double vein = smooth(0.82D, 1.0D, t);
                    double shade = 0.75D + 0.5D * grain;
                    red = (40 + 30 * shade) * (1.0D - rim * 0.6D) + 140 * vein;
                    green = (150 + 60 * shade) * (1.0D - rim * 0.35D) + 60 * vein;
                    blue = (170 + 50 * shade) * (1.0D - rim * 0.3D) + 50 * vein;
                    a = body * (0.38D + 0.14D * rim + 0.08D * vein + 0.05D * (grain - 0.5D));
                }
                double thin = Math.max(mid * 0.8D, rootlets * 0.7D);
                if (thin > 0.0D && a < thin * 0.36D) {
                    double shade = 0.85D + 0.3D * grain;
                    red = 60 * shade;
                    green = 205 * shade;
                    blue = 220 * shade;
                    a = thin * 0.36D;
                }
                if (hair > 0.0D && a < hair * 0.16D) {
                    red = 110;
                    green = 230;
                    blue = 235;
                    a = hair * 0.16D;
                }
                putRoot(img, x, y, a, red, green, blue);
            }
        }
        // knots on the thick roots and spores around them; wrapped so the tile stays seamless
        java.util.Random rnd = new java.util.Random(808L);
        for (int i = 0; i < 420; i++) {
            int cx = rnd.nextInt(size);
            int cy = rnd.nextInt(size);
            if (thick[cy][cx] < 0.95D) {
                continue;
            }
            if (rnd.nextInt(5) == 0) {
                double radius = 1.3D + rnd.nextDouble() * 0.9D;
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dx = -3; dx <= 3; dx++) {
                        double d = Math.sqrt(dx * dx + dy * dy) / radius;
                        if (d <= 1.0D) {
                            double k = 1.0D - d * d;
                            putRoot(img, Math.floorMod(cx + dx, size), Math.floorMod(cy + dy, size), 0.42D + 0.2D * k, 120 + 120 * k, 235 + 20 * k, 245 + 10 * k);
                        }
                    }
                }
            } else if (rnd.nextInt(3) == 0) {
                int sx = Math.floorMod(cx + rnd.nextInt(9) - 4, size);
                int sy = Math.floorMod(cy + rnd.nextInt(9) - 4, size);
                putRoot(img, sx, sy, 0.5D, 210, 255, 255);
            }
        }
        ImageIO.write(img, "PNG", dir.resolve("spirit_roots.png").toFile());
    }

    private static void putRoot(BufferedImage img, int x, int y, double alpha, double red, double green, double blue) {
        int a = (int) Math.round(Math.max(0.0D, Math.min(1.0D, alpha)) * 255.0D);
        if (a <= 0) {
            img.setRGB(x, y, 0);
            return;
        }
        int r = (int) Math.max(0, Math.min(255, Math.round(red)));
        int g = (int) Math.max(0, Math.min(255, Math.round(green)));
        int b = (int) Math.max(0, Math.min(255, Math.round(blue)));
        img.setRGB(x, y, a << 24 | r << 16 | g << 8 | b);
    }

    private static double rootHash(double x, double y, int period) {
        x = Math.floorMod((int) Math.floor(x), period);
        y = Math.floorMod((int) Math.floor(y), period);
        double h = Math.sin(x * 127.1D + y * 311.7D) * 43758.5453D;
        return h - Math.floor(h);
    }

    /** Value noise that repeats every {@code period} lattice cells. */
    private static double rootNoise(double x, double y, int period) {
        double ix = Math.floor(x);
        double iy = Math.floor(y);
        double fx = x - ix;
        double fy = y - iy;
        fx = fx * fx * (3.0D - 2.0D * fx);
        fy = fy * fy * (3.0D - 2.0D * fy);
        double a = rootHash(ix, iy, period);
        double b = rootHash(ix + 1.0D, iy, period);
        double c = rootHash(ix, iy + 1.0D, period);
        double d = rootHash(ix + 1.0D, iy + 1.0D, period);
        double top = a + (b - a) * fx;
        double bottom = c + (d - c) * fx;
        return top + (bottom - top) * fy;
    }

    private static double smooth(double edge0, double edge1, double x) {
        double t = Math.max(0.0D, Math.min(1.0D, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0D - 2.0D * t);
    }

    // ------------------------------------------------------------------
    // The Spirit Dimension: the Otherside scissors and the rift they cut
    // ------------------------------------------------------------------

    /**
     * Otherside (item): glowing scissors, a little open. Silver blades with a violet cutting edge and a glint at the
     * tip, a gold pivot screw, two purple handle rings. The rift (see SpiritRiftRenderer): the void seen through it, a
     * dark violet spiral with a few stars (64x64), and a soft round glow for its halo and edge (32x32, drawn additively).
     */
    private static void generateSpiritTextures(Path resources) throws IOException {
        Path item = resources.resolve("assets/otherside/textures/item");
        Path entity = resources.resolve("assets/otherside/textures/entity");
        ImageIO.write(pixelArt(new String[]{
                "..............o.",
                "............oowo",
                "...........oSso.",
                "..........oSsgo.",
                ".........oSsgooo",
                "........oSsgoSSd",
                ".......oSsgoSddo",
                ".ooo...osgSSdoo.",
                "oPPPoooocSddo...",
                "P...Phhhhooo....",
                "P...Poooho......",
                "oPPPoppho.......",
                ".ooop..po.......",
                "...op..po.......",
                "....oppo........",
                ".....oo........."
        }, palette("osSdgpPhwc", 0x1E1028, 0xF2F4FF, 0xB4B4D4, 0x74749A, 0xC890FF, 0x6A22B0, 0xB060F0, 0x4A2A70, 0xFFFFFF, 0xF0C040)),
                "PNG", item.resolve("otherside.png").toFile());

        BufferedImage voidTex = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        java.util.Random rnd = new java.util.Random(404L);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                double dx = (x - 31.5D) / 32.0D;
                double dy = (y - 31.5D) / 32.0D;
                double r = Math.sqrt(dx * dx + dy * dy);
                double a = Math.atan2(dy, dx);
                // three arms winding in toward the middle, brighter toward the centre
                double arm = 0.5D + 0.5D * Math.sin(a * 3.0D + r * 11.0D);
                double light = Math.pow(arm, 3.0D) * (1.0D - Math.min(1.0D, r)) * 0.9D + (1.0D - Math.min(1.0D, r)) * 0.15D;
                int c = mix(0x07020E, 0x9A58FF, Math.min(1.0D, light));
                voidTex.setRGB(x, y, 0xFF000000 | c);
            }
        }
        for (int i = 0; i < 40; i++) {
            voidTex.setRGB(rnd.nextInt(64), rnd.nextInt(64), 0xFF000000 | (rnd.nextBoolean() ? 0xF0E8FF : 0xC8A8FF));
        }
        ImageIO.write(voidTex, "PNG", entity.resolve("spirit_rift_void.png").toFile());

        BufferedImage glow = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double r = Math.hypot(x - 15.5D, y - 15.5D) / 16.0D;
                int v = (int) (255.0D * Math.pow(Math.max(0.0D, 1.0D - r), 2.2D));
                glow.setRGB(x, y, 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
        ImageIO.write(glow, "PNG", entity.resolve("spirit_rift_glow.png").toFile());
    }

    // ------------------------------------------------------------------
    // Bone Nightmare: skull, hands and the Nightmare Pit
    // ------------------------------------------------------------------

    public static final String NIGHTMARE_STRUCTURE = "data/otherside/structure/nightmare_pit.nbt";
    public static final int PIT_SIZE = 33;
    public static final int PIT_HEIGHT = 14;
    /** Where the skull sleeps: on the altar in the middle of the pit. */
    public static final int[] NIGHTMARE_SPOT = {16, 2, 16};

    private static final int BONE = 0xE3D9BF;
    private static final int BONE_DARK = 0xB5A986;
    private static final int SOCKET = 0x1A1410;

    private static void boneBox(BufferedImage img, java.util.Random r, int u, int v, int w, int h, int d, int base) {
        int[][] faces = {
                {u + d, v, w, d}, {u + d + w, v, w, d},
                {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + 2 * d + w, v + d, w, h}};
        for (int[] f : faces) {
            for (int y = 0; y < f[3]; y++) {
                for (int x = 0; x < f[2]; x++) {
                    boolean rim = x == 0 || y == 0 || x == f[2] - 1 || y == f[3] - 1;
                    double n = (r.nextDouble() - 0.5D) * 0.1D + (rim ? -0.08D : 0.0D);
                    img.setRGB(f[0] + x, f[1] + y, 0xFF000000 | shade(base, n));
                }
            }
        }
    }

    private static void fill(BufferedImage img, int x, int y, int w, int h, int rgb) {
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                img.setRGB(x + i, y + j, 0xFF000000 | rgb);
            }
        }
    }

    private static void generateNightmareTextures(Path resources) throws IOException {
        Path entity = resources.resolve("assets/otherside/textures/entity");
        java.util.Random r = new java.util.Random(66L);
        BufferedImage skull = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        boneBox(skull, r, 0, 0, 9, 8, 9, BONE);          // cranium
        boneBox(skull, r, 36, 0, 6, 5, 13, BONE);        // snout
        boneBox(skull, r, 74, 0, 5, 2, 16, BONE_DARK);   // jaw
        boneBox(skull, r, 0, 18, 4, 1, 11, BONE);        // nasal ridge
        boneBox(skull, r, 30, 18, 2, 1, 6, BONE_DARK);   // crest
        boneBox(skull, r, 46, 18, 1, 2, 6, BONE_DARK);   // cheek bones
        boneBox(skull, r, 60, 18, 5, 1, 4, 0xF2EEDC);    // upper teeth
        boneBox(skull, r, 78, 18, 4, 1, 4, 0xF2EEDC);    // lower teeth
        boneBox(skull, r, 94, 18, 10, 1, 3, BONE_DARK);  // brow ridges
        // Eye sockets on both sides of the cranium, toward the front (west face: front on the right; east: on the left)
        int[][] sockets = {{5, 10}, {19, 10}};
        for (int[] sk : sockets) {
            fill(skull, sk[0], sk[1], 4, 4, SOCKET);
            fill(skull, sk[0] + 1, sk[1] - 1, 2, 1, shade(BONE, -0.35D));
        }
        // Nostrils on the snout's front (north face at 49,13, 6x5)
        fill(skull, 50, 14, 1, 2, SOCKET);
        fill(skull, 53, 14, 1, 2, SOCKET);
        // Gaps between the teeth (front and sides)
        for (int x = 64; x < 69; x += 2) {
            skull.setRGB(x, 22, 0xFF000000 | 0x6A5E48);
        }
        for (int x = 82; x < 86; x += 2) {
            skull.setRGB(x, 22, 0xFF000000 | 0x6A5E48);
        }
        // Sutures and cracks across the top of the cranium (top face at 9,0 9x9)
        int[][] cracks = {{11, 2}, {12, 3}, {12, 4}, {13, 5}, {14, 5}, {15, 6}, {13, 1}, {41, 3}, {42, 4}, {43, 4}, {44, 5}, {52, 8}, {53, 9}, {53, 10}};
        for (int[] c : cracks) {
            skull.setRGB(c[0], c[1], 0xFF000000 | 0x7A6E54);
        }
        ImageIO.write(skull, "PNG", entity.resolve("bone_nightmare_skull.png").toFile());

        for (int[] tint : new int[][]{{0x3FE0C8, 0}, {0xFF4A1A, 1}}) {
            BufferedImage glow = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
            for (int[] sk : sockets) {
                fill(glow, sk[0] + 1, sk[1] + 1, 2, 2, tint[0]);
                glow.setRGB(sk[0] + 1, sk[1] + 3, 0xFF000000 | shade(tint[0], -0.4D));
            }
            ImageIO.write(glow, "PNG", entity.resolve(tint[1] == 0 ? "bone_nightmare_skull_glow.png" : "bone_nightmare_skull_glow_fury.png").toFile());
        }

        BufferedImage hand = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        boneBox(hand, r, 0, 0, 7, 2, 3, BONE_DARK);  // carpals
        boneBox(hand, r, 0, 6, 1, 1, 5, BONE);       // metacarpals
        boneBox(hand, r, 12, 6, 1, 1, 4, BONE);      // proximal phalanges
        boneBox(hand, r, 22, 6, 1, 1, 3, 0xF0E8D2);  // finger tips
        boneBox(hand, r, 0, 12, 1, 1, 9, BONE_DARK); // forearm bones
        // knuckles: darker joint ends on the side faces of the finger bones
        for (int y = 7; y < 11; y++) {
            hand.setRGB(12, y, 0xFF000000 | shade(BONE, -0.3D));
            hand.setRGB(22, y, 0xFF000000 | shade(BONE, -0.3D));
        }
        // claws: dark points at the far end of the tips (front faces)
        hand.setRGB(25, 9, 0xFF000000 | 0x3A3428);
        hand.setRGB(27, 9, 0xFF000000 | 0x3A3428);
        ImageIO.write(hand, "PNG", entity.resolve("bone_nightmare_hand.png").toFile());
    }

    /**
     * The Nightmare Pit: a round arena sunk 11 blocks into the ground. Two-block deepslate wall with bone pillars, a
     * ledge spiralling up the wall to the rim, a tiled floor with a bone ritual circle, lantern posts, scattered bones,
     * skulls and candles, chains hanging from the rim, cobwebs; the Bone Nightmare asleep on the altar in the middle.
     * Only the cylinder is written: the ground around it is left as it is.
     */
    public static CompoundTag buildNightmarePit() {
        StructureBuilder s = new StructureBuilder(PIT_SIZE, PIT_HEIGHT, PIT_SIZE);
        java.util.Random r = new java.util.Random(1313L);
        int c = 16;
        int rim = 12;
        for (int x = 0; x < PIT_SIZE; x++) {
            for (int z = 0; z < PIT_SIZE; z++) {
                double d = Math.sqrt((x - c) * (x - c) + (z - c) * (z - c));
                if (d > 16.4D) {
                    continue;
                }
                if (d >= 14.5D) {
                    // Wall
                    double a = Math.atan2(z - c, x - c);
                    int sector = (int) Math.floor((a + Math.PI) / (Math.PI * 2.0D) * 8.0D + 0.5D) % 8;
                    double sectorAngle = sector * Math.PI * 2.0D / 8.0D - Math.PI;
                    boolean pillar = d < 15.5D && Math.abs(Math.sin(a - sectorAngle)) * d < 0.8D;
                    for (int y = 0; y <= rim; y++) {
                        String block;
                        if (y == rim) {
                            block = "minecraft:polished_blackstone_bricks";
                        } else if (pillar && y >= 1) {
                            block = "minecraft:bone_block[axis=y]";
                        } else {
                            double roll = r.nextDouble();
                            block = roll < 0.55D ? "minecraft:deepslate_bricks" : roll < 0.8D ? "minecraft:cracked_deepslate_bricks"
                                    : roll < 0.92D ? "minecraft:deepslate_tiles" : "minecraft:mossy_cobblestone";
                        }
                        s.set(x, y, z, block);
                    }
                    continue;
                }
                // Floor
                String floor;
                if (d < 2.6D) {
                    floor = "minecraft:polished_blackstone_bricks";
                } else if (d >= 6.4D && d < 7.4D) {
                    floor = "minecraft:bone_block[axis=y]";
                } else {
                    double roll = r.nextDouble();
                    floor = roll < 0.55D ? "minecraft:deepslate_tiles" : roll < 0.75D ? "minecraft:cracked_deepslate_tiles"
                            : roll < 0.88D ? "minecraft:polished_deepslate" : "minecraft:soul_soil";
                }
                s.set(x, 0, z, floor);
                for (int y = 1; y < PIT_HEIGHT; y++) {
                    s.set(x, y, z, AIR);
                }
            }
        }
        // Altar: a raised slab of blackstone, its rim of stairs facing out
        for (int x = c - 2; x <= c + 2; x++) {
            for (int z = c - 2; z <= c + 2; z++) {
                double d = Math.sqrt((x - c) * (x - c) + (z - c) * (z - c));
                if (d < 1.6D) {
                    s.set(x, 1, z, x == c && z == c ? "minecraft:chiseled_polished_blackstone" : "minecraft:polished_blackstone_bricks");
                } else if (d < 2.6D && (x == c || z == c)) {
                    String facing = x < c ? "east" : x > c ? "west" : z < c ? "south" : "north";
                    s.set(x, 1, z, "minecraft:polished_blackstone_brick_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]");
                }
            }
        }
        // Ledge spiralling up along the wall, from the floor to the rim
        for (int x = 0; x < PIT_SIZE; x++) {
            for (int z = 0; z < PIT_SIZE; z++) {
                double d = Math.sqrt((x - c) * (x - c) + (z - c) * (z - c));
                if (d < 13.4D || d >= 14.5D) {
                    continue;
                }
                double turn = (Math.atan2(z - c, x - c) + Math.PI) / (Math.PI * 2.0D);
                int y = 1 + (int) Math.floor(turn * 11.5D);
                s.set(x, y, z, "minecraft:polished_deepslate");
                if (y > 1) {
                    s.set(x, y - 1, z, "minecraft:deepslate_tiles");
                }
            }
        }
        // Lantern posts (bone) inside the wall, between the pillars
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2.0D * (i + 0.5D) / 8.0D - Math.PI;
            int x = c + (int) Math.round(Math.cos(a) * 11.0D);
            int z = c + (int) Math.round(Math.sin(a) * 11.0D);
            s.set(x, 1, z, "minecraft:bone_block[axis=y]");
            s.set(x, 2, z, "minecraft:soul_lantern[hanging=false,waterlogged=false]");
        }
        // Chains hanging from the rim
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 0.5D * i + 0.3D;
            int x = c + (int) Math.round(Math.cos(a) * 12.0D);
            int z = c + (int) Math.round(Math.sin(a) * 12.0D);
            for (int y = 7; y < PIT_HEIGHT; y++) {
                s.set(x, y, z, "minecraft:chain[axis=y,waterlogged=false]");
            }
        }
        // Scattered bones, skulls and cobwebs
        for (int i = 0; i < 26; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double d = 3.5D + r.nextDouble() * 9.0D;
            int x = c + (int) Math.round(Math.cos(a) * d);
            int z = c + (int) Math.round(Math.sin(a) * d);
            if (!AIR.equals(s.get(x, 1, z))) {
                continue;
            }
            int kind = i % 4;
            String block = switch (kind) {
                case 0 -> "minecraft:bone_block[axis=" + (r.nextBoolean() ? "x" : "z") + "]";
                case 1 -> "minecraft:skeleton_skull[rotation=" + r.nextInt(16) + "]";
                case 2 -> "minecraft:cobweb";
                default -> "minecraft:black_candle[candles=" + (1 + r.nextInt(4)) + ",lit=true,waterlogged=false]";
            };
            s.set(x, 1, z, block);
        }

        CompoundTag nightmare = new CompoundTag();
        nightmare.putString("id", "otherside:bone_nightmare");
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(0.0F));
        rotation.add(FloatTag.valueOf(0.0F));
        nightmare.put("Rotation", rotation);
        nightmare.putBoolean("PersistenceRequired", true);
        s.addEntity(NIGHTMARE_SPOT[0] + 0.5D, NIGHTMARE_SPOT[1], NIGHTMARE_SPOT[2] + 0.5D, nightmare);
        return s.build();
    }

    /** Minimal structure-template writer: palette, blocks (with optional block entity NBT) and entities. */
    // ------------------------------------------------------------------
    // Saf's castle: the user's build (src/test/resources/structures/saf_castle.nbt) and its basement arena
    // ------------------------------------------------------------------

    public static final String SAF_CASTLE_STRUCTURE = "data/otherside/structure/saf_castle.nbt";
    public static final String SAF_BASEMENT_STRUCTURE = "data/otherside/structure/saf_castle_basement.nbt";
    public static final String SAF_SOURCE = "/structures/saf_castle.nbt";
    /** How far below the castle's floor the basement template starts (its top layer is the castle's floor). */
    public static final int SAF_BASEMENT_DEPTH = 40;
    /**
     * Where the castle's corner is in the basement template (x, z): the arena reaches well past the castle's walls, so
     * the template starts that far west and north of it (the structure's {@code basement_offset}).
     */
    public static final int[] SAF_BASEMENT_OFFSET = {30, 29};
    /** The basement template's size (x, z). */
    public static final int[] SAF_BASEMENT_SIZE = {67, 75};
    /** Saf's monitor: on the wall facing the entrance, looking west at it, over the desk monitors in front of it. */
    public static final double[] SAF_SPOT = {21.25D, 2.0D, 23.0D};
    /** The entrance (west wall): two glass door leaves, at z and z + 1, three blocks tall from y. */
    public static final int[] SAF_DOOR = {0, 1, 22};
    /** The top step of the stairs down to the basement (in the hole in the corner); each step is one lower, one north. */
    public static final int[] SAF_STAIRS_TOP = {33, 0, 40};
    public static final int SAF_STAIRS = 37;
    /** The round arena (castle coordinates): its middle, the standing level of its floor, and its rings. */
    public static final int SAF_ARENA_X = 1;
    public static final int SAF_ARENA_Z = 2;
    public static final int SAF_ARENA_FLOOR = -36;
    public static final double SAF_PLATFORM_RADIUS = 20.0D;
    public static final double SAF_LAVA_RADIUS = 27.0D;
    public static final double SAF_WALL_RADIUS = 31.0D;
    /** The ceiling's underside (castle y). */
    public static final int SAF_ARENA_CEILING = -14;
    /** Saf's core hangs this high over the floor (SafCoreEntity.HOVER). */
    public static final int SAF_CORE_HOVER = 10;
    /** The doorway from the stairs into the arena, facing its middle: shutters at x, on z to z + 2, three tall from the floor. */
    public static final int[] SAF_SHUTTER = {31, SAF_ARENA_FLOOR, 1};
    /** The server racks on the platform (x, z offsets from the middle), three tall: Saf's lasers overload them. */
    public static final int[][] SAF_RACKS = {{10, 10}, {-10, 10}, {10, -10}, {-10, -10}};

    private static void writeSafCastle(Path root, Path resources) throws IOException {
        CompoundTag castle = buildSafCastle();
        NbtIo.writeCompressed(castle, resources.resolve(SAF_CASTLE_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/saf_castle.snbt"), NbtUtils.structureToSnbt(castle));
        CompoundTag basement = buildSafBasement();
        NbtIo.writeCompressed(basement, resources.resolve(SAF_BASEMENT_STRUCTURE));
        Files.writeString(root.resolve("gameteststructures/saf_castle_basement.snbt"), NbtUtils.structureToSnbt(basement));
    }

    /**
     * The user's castle with the red concrete left out (the ground stays there), the hay bales made server racks and the
     * stonecutters monitors (dark until Saf wakes). Added: the automatic glass door at the entrance and Saf on the wall
     * facing it. The hole in the corner (under the stairs up) leads down to the basement, a separate template placed
     * under the castle when it generates.
     */
    public static CompoundTag buildSafCastle() throws IOException {
        CompoundTag source;
        try (var in = AssetGenerator.class.getResourceAsStream(SAF_SOURCE)) {
            if (in == null) {
                throw new IOException("Missing " + SAF_SOURCE);
            }
            source = NbtIo.readCompressed(in, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        }
        ListTag size = source.getList("size", Tag.TAG_INT);
        List<String> palette = new ArrayList<>();
        for (Tag t : source.getList("palette", Tag.TAG_COMPOUND)) {
            CompoundTag state = (CompoundTag) t;
            String name = state.getString("Name");
            CompoundTag props = state.getCompound("Properties");
            if (name.equals("minecraft:hay_block")) {
                name = "otherside:server";
            } else if (name.equals("minecraft:stonecutter")) {
                // the stonecutter faces whoever placed it: so does the monitor's screen
                name = "otherside:monitor[facing=" + props.getString("facing") + ",screen=off]";
            } else if (!props.isEmpty()) {
                name += "[" + String.join(",", new java.util.TreeSet<>(props.getAllKeys()).stream()
                        .map(k -> k + "=" + props.getString(k)).toList()) + "]";
            }
            palette.add(name);
        }
        StructureBuilder s = new StructureBuilder(size.getInt(0), size.getInt(1), size.getInt(2));
        for (Tag t : source.getList("blocks", Tag.TAG_COMPOUND)) {
            CompoundTag block = (CompoundTag) t;
            String state = palette.get(block.getInt("state"));
            if (state.equals("minecraft:red_concrete")) {
                continue; // not part of the castle
            }
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            s.set(pos.getInt(0), pos.getInt(1), pos.getInt(2), state);
        }
        // the entrance: two leaves sliding apart (into the walls north and south)
        for (int part = 0; part < 3; part++) {
            s.set(SAF_DOOR[0], SAF_DOOR[1] + part, SAF_DOOR[2], "otherside:glass_door[facing=west,hinge=left,open=false,part=" + part + "]");
            s.set(SAF_DOOR[0], SAF_DOOR[1] + part, SAF_DOOR[2] + 1, "otherside:glass_door[facing=west,hinge=right,open=false,part=" + part + "]");
        }
        CompoundTag saf = new CompoundTag();
        saf.putString("id", "otherside:saf");
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(90.0F)); // facing west, at the door
        rotation.add(FloatTag.valueOf(0.0F));
        saf.put("Rotation", rotation);
        s.addEntity(SAF_SPOT[0], SAF_SPOT[1], SAF_SPOT[2], saf);
        return s.build();
    }

    /**
     * The basement under the castle (its top layer is the castle's floor; y 0 here is the castle's y -25): Saf's round
     * arena, after the user's drawing: a round platform of blackstone with her four server racks in a square, ringed by
     * a moat of lava inside a round wall of tuff with lit pilasters, under a lit ceiling. Her core hangs over the middle.
     * The stairs from the hole in the castle's corner run down a walled stairwell along the east side to a landing; from
     * there the doorway (with its open security shutters) faces the middle, and a straight bridge crosses the lava to the
     * platform (it falls in when the fight starts). Solid all round, so no water or lava from outside gets in.
     */
    public static CompoundTag buildSafBasement() {
        int depth = SAF_BASEMENT_DEPTH;
        int ox = SAF_BASEMENT_OFFSET[0], oz = SAF_BASEMENT_OFFSET[1];
        StructureBuilder s = new StructureBuilder(SAF_BASEMENT_SIZE[0], depth + 1, SAF_BASEMENT_SIZE[1]);
        // castle coordinates in, template coordinates out
        java.util.function.BiConsumer<int[], String> put = (p, state) -> s.set(p[0] + ox, p[1] + depth, p[2] + oz, state);
        int cx = SAF_ARENA_X, cz = SAF_ARENA_Z, floor = SAF_ARENA_FLOOR, ceiling = SAF_ARENA_CEILING;
        int bottom = -depth;
        int reach = (int) Math.ceil(SAF_WALL_RADIUS);
        for (int x = cx - reach; x <= cx + reach; x++) {
            for (int z = cz - reach; z <= cz + reach; z++) {
                double r = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                if (r > SAF_WALL_RADIUS) {
                    continue;
                }
                double angle = Math.atan2(z - cz, x - cx);
                boolean wall = r > SAF_LAVA_RADIUS;
                // a pilaster every 30 degrees round the wall
                double turn = angle * 6.0D / Math.PI;
                boolean pilaster = wall && Math.abs(turn - Math.round(turn)) < 0.08D;
                put.accept(new int[]{x, bottom, z}, "minecraft:stone_bricks");
                for (int y = bottom + 1; y < ceiling + 1; y++) {
                    String state;
                    if (wall) {
                        int h = y - floor;
                        state = pilaster ? (h % 5 == 2 ? "minecraft:sea_lantern" : "minecraft:polished_tuff")
                                : h <= 0 ? "minecraft:stone_bricks" : y >= ceiling - 1 ? "minecraft:chiseled_tuff_bricks" : "minecraft:tuff_bricks";
                    } else if (r > SAF_PLATFORM_RADIUS) {
                        // the moat: lava a block under the platform's top
                        state = y == floor - 2 ? "minecraft:lava[level=0]" : y < floor - 2 ? "minecraft:blackstone" : AIR;
                    } else if (y < floor - 1) {
                        state = "minecraft:blackstone";
                    } else if (y == floor - 1) {
                        // the platform's top: rings of polished blackstone and a gilded one
                        state = r > SAF_PLATFORM_RADIUS - 0.8D ? "minecraft:chiseled_polished_blackstone"
                                : Math.abs(r - 12.0D) < 0.5D ? "minecraft:gilded_blackstone"
                                : Math.abs(r - 5.0D) < 0.5D ? "minecraft:polished_blackstone_bricks"
                                : r < 1.0D ? "minecraft:sea_lantern" : "minecraft:polished_blackstone";
                    } else {
                        state = AIR;
                    }
                    put.accept(new int[]{x, y, z}, state);
                }
                boolean lamp = !wall && (x - cx) % 5 == 0 && (z - cz) % 5 == 0;
                put.accept(new int[]{x, ceiling + 1, z}, lamp ? "minecraft:sea_lantern" : "minecraft:polished_andesite");
                put.accept(new int[]{x, ceiling + 2, z}, "minecraft:stone_bricks");
            }
        }
        // invisible lights over the platform: no dark floor for monsters to spawn on
        for (int x = cx - 16; x <= cx + 16; x += 4) {
            for (int z = cz - 16; z <= cz + 16; z += 4) {
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) < SAF_PLATFORM_RADIUS * SAF_PLATFORM_RADIUS) {
                    put.accept(new int[]{x, floor + 3, z}, "minecraft:light[level=15,waterlogged=false]");
                }
            }
        }
        // Saf's racks
        for (int[] rack : SAF_RACKS) {
            for (int y = floor; y < floor + 3; y++) {
                put.accept(new int[]{cx + rack[0], y, cz + rack[1]}, "otherside:server[burnt=false]");
            }
        }
        safArenaDetails(put, cx, cz, floor, ceiling);
        // the stairs: from the hole in the castle's floor down a walled stairwell along the east side
        int sx = SAF_STAIRS_TOP[0], sy = SAF_STAIRS_TOP[1], sz = SAF_STAIRS_TOP[2];
        int last = sz - (SAF_STAIRS - 1);
        int landing = SAF_SHUTTER[2];
        for (int z = landing - 1; z <= sz + 1; z++) {
            for (int y = floor - 1; y <= sy - 1; y++) {
                for (int x = sx - 1; x <= sx + 2; x++) {
                    put.accept(new int[]{x, y, z}, "minecraft:stone_bricks");
                }
            }
        }
        for (int k = 0; k < SAF_STAIRS; k++) {
            int y = sy - k, z = sz - k;
            for (int x = sx; x <= sx + 1; x++) {
                put.accept(new int[]{x, y, z}, "minecraft:polished_andesite_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");
                for (int a = y + 1; a <= Math.min(sy - 1, y + 4); a++) {
                    put.accept(new int[]{x, a, z}, AIR);
                }
                if (y - 1 >= floor) {
                    put.accept(new int[]{x, y - 1, z}, "minecraft:polished_andesite_stairs[facing=north,half=top,shape=straight,waterlogged=false]");
                }
            }
            if (k % 4 == 2 && k > 2) {
                put.accept(new int[]{sx + 2, y + 2, z}, "minecraft:sea_lantern");
            }
        }
        // the landing at the bottom of the stairs, as wide as the doorway
        for (int z = landing; z < Math.max(last, landing + 3); z++) {
            for (int x = sx; x <= sx + 1; x++) {
                for (int y = floor; y < floor + 4; y++) {
                    put.accept(new int[]{x, y, z}, AIR);
                }
            }
        }
        // the doorway west through the wall (its shutters open), then the bridge straight over the lava to the middle
        for (int x = sx - 1; x >= cx; x--) {
            for (int z = landing; z <= landing + 2; z++) {
                double r = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                if (r <= SAF_PLATFORM_RADIUS) {
                    continue;
                }
                boolean inWall = r > SAF_LAVA_RADIUS || x >= sx - 1;
                put.accept(new int[]{x, floor - 1, z}, inWall ? "minecraft:polished_tuff" : "minecraft:polished_blackstone_bricks");
                for (int y = floor; y < floor + 3; y++) {
                    put.accept(new int[]{x, y, z}, x == SAF_SHUTTER[0] ? "otherside:saf_shutter[closed=false]" : AIR);
                }
                if (inWall) {
                    put.accept(new int[]{x, floor + 3, z}, x == SAF_SHUTTER[0] + 1 ? "minecraft:sea_lantern" : "minecraft:polished_tuff");
                }
            }
        }
        // the castle's own floor stays: only the top step, in the hole, is in the top layer
        for (int x = 0; x < SAF_BASEMENT_SIZE[0]; x++) {
            for (int z = 0; z < SAF_BASEMENT_SIZE[1]; z++) {
                if (!(z == sz + oz && (x == sx + ox || x == sx + 1 + ox))) {
                    s.remove(x, depth, z);
                }
            }
        }
        // Saf's core over the middle, facing the doorway
        CompoundTag core = new CompoundTag();
        core.putString("id", "otherside:saf_core");
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(-90.0F));
        rotation.add(FloatTag.valueOf(0.0F));
        core.put("Rotation", rotation);
        s.addEntity(cx + ox + 0.5D, floor + SAF_CORE_HOVER + depth, cz + oz + 0.5D, core);
        return s.build();
    }

    /** The angles (degrees) of the screens round the arena's wall, between its pilasters; at {@link #SAF_LAVA_FALLS} lava pours instead. */
    public static final int[] SAF_SCREENS = {15, 45, 75, 105, 165, 195, 255, 285, 315, 345};
    public static final int[] SAF_LAVA_FALLS = {135, 225};

    /**
     * 1.43.0: more to Saf's arena. Copper circuit traces in the floor (wiring her racks to the middle), deepslate beams
     * across the ceiling, glowing screens and copper conduits round the wall, soul lanterns hanging on chains over the lava
     * and two falls of lava pouring from the wall into the moat.
     */
    private static void safArenaDetails(java.util.function.BiConsumer<int[], String> put, int cx, int cz, int floor, int ceiling) {
        String trace = "minecraft:waxed_oxidized_cut_copper";
        // the floor: eight traces from the middle out (between the racks), and one to each rack, ending on a dark base
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(22.5D + k * 45.0D);
            for (double r = 6.0D; r <= 19.0D; r += 0.5D) {
                if (Math.abs(r - 12.0D) < 0.6D) {
                    continue; // the gilded ring stays whole
                }
                put.accept(new int[]{cx + (int) Math.round(Math.cos(a) * r), floor - 1, cz + (int) Math.round(Math.sin(a) * r)},
                        r == 6.0D || r == 19.0D ? "minecraft:sea_lantern" : trace);
            }
        }
        for (int[] rack : SAF_RACKS) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    put.accept(new int[]{cx + rack[0] + dx, floor - 1, cz + rack[1] + dz}, "minecraft:polished_deepslate");
                }
            }
            double a = Math.atan2(rack[1], rack[0]);
            for (double r = 6.0D; r <= Math.hypot(rack[0], rack[1]) - 1.5D; r += 0.5D) {
                put.accept(new int[]{cx + (int) Math.round(Math.cos(a) * r), floor - 1, cz + (int) Math.round(Math.sin(a) * r)}, trace);
            }
        }
        // the ceiling: a ring of beams round where her cables hang, and eight beams out to the wall (the lamps left clear)
        for (int x = cx - 28; x <= cx + 28; x++) {
            for (int z = cz - 28; z <= cz + 28; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r > SAF_LAVA_RADIUS || (x - cx) % 5 == 0 && (z - cz) % 5 == 0) {
                    continue;
                }
                double angle = Math.toDegrees(Math.atan2(z - cz, x - cx));
                double off = Math.abs(((angle % 45.0D) + 45.0D) % 45.0D);
                boolean beam = r >= 6.0D && Math.min(off, 45.0D - off) * Math.PI / 180.0D * r < 0.7D;
                boolean ring = Math.abs(r - 5.0D) < 0.6D;
                if (beam || ring) {
                    put.accept(new int[]{x, ceiling, z}, "minecraft:polished_deepslate_slab[type=top,waterlogged=false]");
                }
            }
        }
        // soul lanterns on chains over the lava, each hanging its own length
        for (int k = 0; k < 12; k++) {
            double a = Math.toRadians(15.0D + k * 30.0D);
            int x = cx + (int) Math.round(Math.cos(a) * 24.0D), z = cz + (int) Math.round(Math.sin(a) * 24.0D);
            int length = 3 + k % 3 * 2;
            for (int y = ceiling; y > ceiling - length; y--) {
                put.accept(new int[]{x, y, z}, "minecraft:chain[axis=y,waterlogged=false]");
            }
            put.accept(new int[]{x, ceiling - length, z}, "minecraft:soul_lantern[hanging=true,waterlogged=false]");
        }
        // the wall's inner face: copper conduits all round, screens between the pilasters, lava falls
        for (int x = cx - 29; x <= cx + 29; x++) {
            for (int z = cz - 29; z <= cz + 29; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r <= SAF_LAVA_RADIUS || r > SAF_LAVA_RADIUS + 1.2D) {
                    continue;
                }
                double angle = (Math.toDegrees(Math.atan2(z - cz, x - cx)) + 360.0D) % 360.0D;
                double turn = angle / 30.0D;
                if (Math.abs(turn - Math.round(turn)) < 0.08D) {
                    continue; // a pilaster
                }
                put.accept(new int[]{x, floor + 9, z}, "minecraft:waxed_cut_copper");
                put.accept(new int[]{x, floor + 12, z}, "minecraft:waxed_exposed_cut_copper");
                for (int screen : SAF_SCREENS) {
                    if (Math.abs(angle - screen) <= 5.5D) {
                        for (int h = 3; h <= 5; h++) {
                            boolean edge = h != 4 || Math.abs(angle - screen) > 4.0D;
                            put.accept(new int[]{x, floor + h, z}, edge ? "minecraft:black_stained_glass" : "minecraft:cyan_stained_glass");
                        }
                    }
                }
                for (int fall : SAF_LAVA_FALLS) {
                    if (Math.abs(angle - fall) <= 2.0D) {
                        put.accept(new int[]{x, floor + 7, z}, "minecraft:lava[level=0]");
                        put.accept(new int[]{x, floor + 8, z}, "minecraft:magma_block");
                    }
                }
            }
        }
        // behind each screen, the light that makes it glow
        for (int screen : SAF_SCREENS) {
            for (double da = -4.0D; da <= 4.0D; da += 1.0D) {
                double a = Math.toRadians(screen + da);
                int x = cx + (int) Math.round(Math.cos(a) * (SAF_LAVA_RADIUS + 1.8D)), z = cz + (int) Math.round(Math.sin(a) * (SAF_LAVA_RADIUS + 1.8D));
                if (Math.hypot(x - cx, z - cz) > SAF_LAVA_RADIUS + 1.2D) {
                    put.accept(new int[]{x, floor + 4, z}, "minecraft:sea_lantern");
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Abandoned house (taiga): a ruined spruce cottage holding the Magic Book
    // ------------------------------------------------------------------

    public static final String HOUSE_STRUCTURE = "data/otherside/structure/abandoned_house.nbt";
    public static final String HOUSE_LOOT = "otherside:chests/abandoned_house";
    public static final String HOUSE_SOURCE = "/structures/abandoned_house.nbt";
    public static final int[] HOUSE_CHEST = {3, 1, 8};

    /**
     * The user's cottage (src/test/resources/structures/abandoned_house.nbt): stone footing, spruce and mangrove walls,
     * a cobblestone roof, cobwebs, a cold campfire and a bed. The red concrete round it marks the ground and is left out
     * (with the air over it, so the trees and the slope next to the house stay); its chest holds the Magic Book.
     */
    public static CompoundTag buildAbandonedHouse() throws IOException {
        CompoundTag source;
        try (var in = AssetGenerator.class.getResourceAsStream(HOUSE_SOURCE)) {
            if (in == null) {
                throw new IOException("Missing " + HOUSE_SOURCE);
            }
            source = NbtIo.readCompressed(in, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        }
        ListTag size = source.getList("size", Tag.TAG_INT);
        List<String> palette = new ArrayList<>();
        for (Tag t : source.getList("palette", Tag.TAG_COMPOUND)) {
            CompoundTag state = (CompoundTag) t;
            CompoundTag props = state.getCompound("Properties");
            String name = state.getString("Name");
            if (!props.isEmpty()) {
                name += "[" + String.join(",", new java.util.TreeSet<>(props.getAllKeys()).stream()
                        .map(k -> k + "=" + props.getString(k)).toList()) + "]";
            }
            palette.add(name);
        }
        java.util.Set<Long> ground = new java.util.HashSet<>();
        for (Tag t : source.getList("blocks", Tag.TAG_COMPOUND)) {
            CompoundTag block = (CompoundTag) t;
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            if (palette.get(block.getInt("state")).equals("minecraft:red_concrete")) {
                ground.add(((long) pos.getInt(0) << 16) | pos.getInt(2));
            }
        }
        StructureBuilder s = new StructureBuilder(size.getInt(0), size.getInt(1), size.getInt(2));
        for (Tag t : source.getList("blocks", Tag.TAG_COMPOUND)) {
            CompoundTag block = (CompoundTag) t;
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            int x = pos.getInt(0), y = pos.getInt(1), z = pos.getInt(2);
            String state = palette.get(block.getInt("state"));
            if (ground.contains(((long) x << 16) | z) && (state.equals("minecraft:red_concrete") || state.equals(AIR))) {
                continue;
            }
            if (x == HOUSE_CHEST[0] && y == HOUSE_CHEST[1] && z == HOUSE_CHEST[2]) {
                s.setWithLoot(x, y, z, state, "minecraft:chest", HOUSE_LOOT);
            } else if (block.contains("nbt")) {
                CompoundTag nbt = block.getCompound("nbt").copy();
                s.setWithNbt(x, y, z, state, nbt);
            } else {
                s.set(x, y, z, state);
            }
        }
        return s.build();
    }

    private static final class StructureBuilder {
        private final int sx, sy, sz;
        private final Map<Long, String> states = new LinkedHashMap<>();
        private final Map<Long, CompoundTag> blockNbt = new LinkedHashMap<>();
        private final ListTag entities = new ListTag();

        StructureBuilder(int sx, int sy, int sz) {
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
        }

        private static long key(int x, int y, int z) {
            return ((long) y << 32) | ((long) z << 16) | x;
        }

        void set(int x, int y, int z, String state) {
            long k = key(x, y, z);
            this.states.put(k, state);
            this.blockNbt.remove(k);
        }

        void remove(int x, int y, int z) {
            this.states.remove(key(x, y, z));
            this.blockNbt.remove(key(x, y, z));
        }

        String get(int x, int y, int z) {
            return this.states.get(key(x, y, z));
        }

        void setWithLoot(int x, int y, int z, String state, String blockEntityId, String lootTable) {
            set(x, y, z, state);
            CompoundTag nbt = new CompoundTag();
            nbt.putString("id", blockEntityId);
            nbt.putString("LootTable", lootTable);
            this.blockNbt.put(key(x, y, z), nbt);
        }

        void setWithNbt(int x, int y, int z, String state, CompoundTag nbt) {
            set(x, y, z, state);
            this.blockNbt.put(key(x, y, z), nbt);
        }

        void addEntity(double x, double y, double z, CompoundTag nbt) {
            CompoundTag entry = new CompoundTag();
            ListTag pos = new ListTag();
            pos.add(DoubleTag.valueOf(x));
            pos.add(DoubleTag.valueOf(y));
            pos.add(DoubleTag.valueOf(z));
            entry.put("pos", pos);
            ListTag blockPos = new ListTag();
            blockPos.add(IntTag.valueOf((int) Math.floor(x)));
            blockPos.add(IntTag.valueOf((int) Math.floor(y)));
            blockPos.add(IntTag.valueOf((int) Math.floor(z)));
            entry.put("blockPos", blockPos);
            entry.put("nbt", nbt);
            this.entities.add(entry);
        }

        CompoundTag build() {
            Map<String, Integer> palette = new LinkedHashMap<>();
            ListTag blocks = new ListTag();
            // Deterministic order: y, z, x
            for (int y = 0; y < this.sy; y++) {
                for (int z = 0; z < this.sz; z++) {
                    for (int x = 0; x < this.sx; x++) {
                        long k = key(x, y, z);
                        String state = this.states.get(k);
                        if (state == null) {
                            continue;
                        }
                        CompoundTag entry = new CompoundTag();
                        entry.putInt("state", palette.computeIfAbsent(state, s -> palette.size()));
                        ListTag pos = new ListTag();
                        pos.add(IntTag.valueOf(x));
                        pos.add(IntTag.valueOf(y));
                        pos.add(IntTag.valueOf(z));
                        entry.put("pos", pos);
                        CompoundTag nbt = this.blockNbt.get(k);
                        if (nbt != null) {
                            entry.put("nbt", nbt);
                        }
                        blocks.add(entry);
                    }
                }
            }
            CompoundTag root = new CompoundTag();
            root.putInt("DataVersion", 3955);
            ListTag size = new ListTag();
            size.add(IntTag.valueOf(this.sx));
            size.add(IntTag.valueOf(this.sy));
            size.add(IntTag.valueOf(this.sz));
            root.put("size", size);
            root.put("palette", paletteTag(palette));
            root.put("blocks", blocks);
            root.put("entities", this.entities);
            return root;
        }
    }

    private static ListTag paletteTag(Map<String, Integer> palette) {
        ListTag paletteTag = new ListTag();
        for (String stateStr : palette.keySet()) {
            CompoundTag stateEntry = new CompoundTag();
            int bracket = stateStr.indexOf('[');
            if (bracket >= 0) {
                stateEntry.putString("Name", stateStr.substring(0, bracket));
                CompoundTag props = new CompoundTag();
                for (String part : stateStr.substring(bracket + 1, stateStr.length() - 1).split(",")) {
                    String[] kv = part.split("=");
                    props.putString(kv[0], kv[1]);
                }
                stateEntry.put("Properties", props);
            } else {
                stateEntry.putString("Name", stateStr);
            }
            paletteTag.add(stateEntry);
        }
        return paletteTag;
    }

    // ------------------------------------------------------------------
    // Textures (placeholders: flat colour per model box)
    // ------------------------------------------------------------------

    private static final Color SANDSTONE = new Color(214, 196, 140);
    private static final Color SANDSTONE_DARK = new Color(176, 152, 100);
    private static final Color GOLD = new Color(222, 180, 52);
    private static final Color LAPIS = new Color(44, 72, 150);
    private static final Color CYAN = new Color(0, 229, 255);
    private static final Color ORANGE = new Color(255, 110, 20);

    /** Fills a whole box UV footprint; the top/bottom strip is drawn a shade darker. */
    private static void box(Graphics2D g, int u, int v, int w, int h, int d, Color color) {
        g.setColor(color);
        g.fillRect(u, v + d, 2 * (w + d), h);
        g.setColor(color.darker());
        g.fillRect(u + d, v, 2 * w, d);
    }

    /** Front (north) face of a box. */
    private static void front(Graphics2D g, int u, int v, int w, int d, int x, int y, int fw, int fh, Color color) {
        g.setColor(color);
        g.fillRect(u + d + x, v + d + y, fw, fh);
    }

    private static void generateGuardianTextures(Path dir) throws IOException {
        Files.createDirectories(dir);
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        box(g, 0, 0, 18, 16, 10, SANDSTONE);          // torso
        box(g, 0, 26, 18, 4, 10, GOLD);               // collar
        box(g, 96, 0, 5, 5, 1, CYAN);                 // chest gem
        box(g, 56, 0, 10, 11, 10, SANDSTONE);         // skull
        box(g, 56, 21, 12, 5, 12, GOLD);              // headdress
        box(g, 104, 21, 2, 12, 5, LAPIS);             // lappets
        box(g, 104, 38, 2, 12, 5, LAPIS);
        box(g, 118, 21, 2, 5, 2, LAPIS);              // beard
        box(g, 118, 28, 2, 4, 2, GOLD);               // uraeus
        box(g, 0, 40, 6, 12, 6, SANDSTONE_DARK);      // arms
        box(g, 0, 60, 6, 12, 6, SANDSTONE_DARK);
        box(g, 24, 40, 7, 12, 8, SANDSTONE);          // gauntlets
        box(g, 24, 60, 7, 12, 8, SANDSTONE);
        box(g, 54, 40, 7, 6, 10, GOLD);               // pauldrons
        box(g, 54, 56, 7, 6, 10, GOLD);
        box(g, 0, 80, 18, 2, 10, GOLD);               // belt
        box(g, 0, 92, 16, 7, 10, LAPIS);              // kilt
        box(g, 56, 80, 7, 18, 7, SANDSTONE_DARK);     // legs
        box(g, 84, 80, 7, 18, 7, SANDSTONE_DARK);
        box(g, 88, 40, 3, 3, 3, SANDSTONE_DARK);      // rune stones

        // Minimal face: dark eye sockets + mouth line on the skull front
        front(g, 56, 0, 10, 10, 2, 5, 2, 1, Color.BLACK);
        front(g, 56, 0, 10, 10, 6, 5, 2, 1, Color.BLACK);
        front(g, 56, 0, 10, 10, 3, 9, 4, 1, SANDSTONE_DARK);
        g.dispose();
        ImageIO.write(img, "PNG", dir.resolve("dune_guardian.png").toFile());

        writeGlow(dir.resolve("dune_guardian_glow.png"), CYAN);
        writeGlow(dir.resolve("dune_guardian_glow_enraged.png"), ORANGE);
    }

    private static void writeGlow(Path file, Color color) throws IOException {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        front(g, 56, 0, 10, 10, 2, 5, 2, 1, color);   // eyes
        front(g, 56, 0, 10, 10, 6, 5, 2, 1, color);
        front(g, 96, 0, 5, 1, 0, 0, 5, 5, color);     // chest gem
        g.setColor(color);
        g.fillRect(88 + 3, 40 + 3, 3, 3);             // rune stone faces
        g.fillRect(88 + 9, 40 + 3, 3, 3);
        g.fillRect(88, 40 + 3 + 1, 3, 1);
        g.fillRect(88 + 6, 40 + 3 + 1, 3, 1);
        g.dispose();
        ImageIO.write(img, "PNG", file.toFile());
    }

    private static void generateSealTexture(Path dir) throws IOException {
        Files.createDirectories(dir);
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(SANDSTONE);
        g.fillRect(0, 0, 16, 16);
        g.setColor(GOLD);
        g.drawRect(0, 0, 15, 15);
        g.setColor(CYAN);
        g.fillRect(7, 3, 2, 10);
        g.fillRect(4, 6, 8, 2);
        g.dispose();
        ImageIO.write(img, "PNG", dir.resolve("sand_seal.png").toFile());
    }

    // ------------------------------------------------------------------
    // Structure: hollow stepped pyramid with a 29x29 boss arena
    // ------------------------------------------------------------------

    public static final int SIZE = 33;
    public static final int HEIGHT = 25;
    public static final int C = 16;
    public static final int ROOF_Y = 22;
    public static final int[] ALTAR = {C, 2, C};

    private static final String AIR = "minecraft:air";
    private static final String SANDSTONE_B = "minecraft:sandstone";
    private static final String CUT = "minecraft:cut_sandstone";
    private static final String SMOOTH = "minecraft:smooth_sandstone";
    private static final String CHISELED = "minecraft:chiseled_sandstone";
    private static final String ORANGE_TC = "minecraft:orange_terracotta";
    private static final String BLUE_TC = "minecraft:blue_terracotta";
    private static final String GOLD_BLOCK = "minecraft:gold_block";
    private static final String LIGHT = "minecraft:ochre_froglight[axis=y]";
    private static final String ALTAR_STATE = "otherside:dune_altar[awakened=false]";
    private static final String SEAL_WALL = "otherside:sand_seal[door=false]";
    private static final String SEAL_DOOR = "otherside:sand_seal[door=true]";
    private static final String CHEST = "minecraft:chest[facing=south,type=single,waterlogged=false]";
    private static final String SUS_SAND = "minecraft:suspicious_sand[dusted=0]";

    /** Outer half-width of the pyramid shell at a given layer. */
    private static int halfWidth(int y) {
        return 16 - (y - 1) / 2;
    }

    private static boolean isPillar(int dx, int dz) {
        int[][] centers = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}, {-8, 0}, {8, 0}};
        for (int[] c : centers) {
            if (Math.abs(dx - c[0]) <= 1 && Math.abs(dz - c[1]) <= 1) {
                return true;
            }
        }
        return false;
    }

    private static String blockAt(int x, int y, int z) {
        int dx = x - C;
        int dz = z - C;
        int d = Math.max(Math.abs(dx), Math.abs(dz));

        // Floor with terracotta mosaic
        if (y == 0) {
            if (d >= 15) return SANDSTONE_B;
            if (d == 0) return BLUE_TC;
            if (d == 12) return ORANGE_TC;
            if (d == 3 && Math.abs(dx) == Math.abs(dz)) return LIGHT;
            if (d == 6 && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz))) return BLUE_TC;
            if (dx == 0 || dz == 0) return CUT;
            if (d % 4 == 0) return CHISELED;
            return SMOOTH;
        }

        // Pyramidion on the roof
        if (y > ROOF_Y) {
            if (y == ROOF_Y + 1 && d <= 1) return CHISELED;
            if (y == ROOF_Y + 2 && d == 0) return GOLD_BLOCK;
            return AIR;
        }

        int h = halfWidth(y);
        if (d > h) return AIR;

        // Southern entrance (3 wide, 3 tall)
        if (dz > 0 && Math.abs(dx) <= 1 && y <= 3 && d >= h - 1) return AIR;

        // Shell (2 thick) and solid roof
        if (y == ROOF_Y || d >= h - 1) {
            if (d == h) {
                if (dz > 0 && Math.abs(dx) == 2 && y <= 4) return CHISELED; // entrance frame
                if (y % 8 == 4) return ORANGE_TC;
                return halfWidth(y + 1) < h ? SMOOTH : SANDSTONE_B;
            }
            if ((y == 5 || y == 11) && (dx % 6 == 0) != (dz % 6 == 0)) return LIGHT; // wall lamps
            return CUT;
        }

        // ---- Interior ----
        // Central dais + altar
        if (y == 1 && d <= 2) return CUT;
        if (x == ALTAR[0] && y == ALTAR[1] && z == ALTAR[2]) return ALTAR_STATE;

        // Pillars (3x3) rising until they merge with the sloped ceiling
        if (isPillar(dx, dz)) {
            if ((y == 4 || y == 9) && isPillarFaceCenter(dx, dz)) return LIGHT;
            if (y % 5 == 0) return CHISELED;
            return CUT;
        }

        // Sealed vault in the north part of the arena
        String vault = vaultBlock(x, y, z);
        if (vault != null) return vault;

        return AIR;
    }

    private static boolean isPillarFaceCenter(int dx, int dz) {
        int[][] centers = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}, {-8, 0}, {8, 0}};
        for (int[] c : centers) {
            int ox = dx - c[0];
            int oz = dz - c[1];
            if (Math.abs(ox) + Math.abs(oz) == 1) {
                return true;
            }
        }
        return false;
    }

    private static final int VX0 = 12, VX1 = 20, VZ0 = 2, VZ1 = 7, VY1 = 5;

    private static String vaultBlock(int x, int y, int z) {
        if (x < VX0 || x > VX1 || z < VZ0 || z > VZ1 || y > VY1) {
            return null;
        }
        boolean wall = x == VX0 || x == VX1 || z == VZ0 || z == VZ1 || y == VY1;
        if (wall) {
            if (z == VZ1 && Math.abs(x - C) <= 1 && y <= 3) return SEAL_DOOR;
            if (y == VY1 && x == C && z == 4) return LIGHT;
            return SEAL_WALL;
        }
        if (y == 1 && z == 3 && (x == 14 || x == 18)) return CHEST;
        if (y == 1 && z == 3 && x == C) return GOLD_BLOCK;
        return AIR;
    }

    public static CompoundTag buildSanctuary() {
        Map<String, Integer> palette = new LinkedHashMap<>();
        ListTag blocks = new ListTag();

        for (int y = 0; y < HEIGHT; y++) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    String state = blockAt(x, y, z);
                    // Suspicious sand hidden in the four floor corners of the arena
                    if (y == 0 && Math.abs(x - C) == 13 && Math.abs(z - C) == 13) {
                        state = SUS_SAND;
                    }
                    if (state.equals(AIR) && !(y > 0 && y < ROOF_Y && isInside(x, y, z))) {
                        continue; // outside air is left untouched (structure void)
                    }
                    CompoundTag entry = new CompoundTag();
                    entry.putInt("state", palette.computeIfAbsent(state, k -> palette.size()));
                    ListTag pos = new ListTag();
                    pos.add(IntTag.valueOf(x));
                    pos.add(IntTag.valueOf(y));
                    pos.add(IntTag.valueOf(z));
                    entry.put("pos", pos);
                    if (state.equals(CHEST)) {
                        CompoundTag nbt = new CompoundTag();
                        nbt.putString("id", "minecraft:chest");
                        nbt.putString("LootTable", "otherside:chests/sanctuary_vault");
                        entry.put("nbt", nbt);
                    } else if (state.equals(SUS_SAND)) {
                        CompoundTag nbt = new CompoundTag();
                        nbt.putString("id", "minecraft:brushable_block");
                        nbt.putString("LootTable", "minecraft:archaeology/desert_pyramid");
                        entry.put("nbt", nbt);
                    }
                    blocks.add(entry);
                }
            }
        }

        CompoundTag root = new CompoundTag();
        root.putInt("DataVersion", 3955);
        ListTag size = new ListTag();
        size.add(IntTag.valueOf(SIZE));
        size.add(IntTag.valueOf(HEIGHT));
        size.add(IntTag.valueOf(SIZE));
        root.put("size", size);

        ListTag paletteTag = new ListTag();
        for (String stateStr : palette.keySet()) {
            CompoundTag stateEntry = new CompoundTag();
            int bracket = stateStr.indexOf('[');
            if (bracket >= 0) {
                stateEntry.putString("Name", stateStr.substring(0, bracket));
                CompoundTag props = new CompoundTag();
                for (String part : stateStr.substring(bracket + 1, stateStr.length() - 1).split(",")) {
                    String[] kv = part.split("=");
                    props.putString(kv[0], kv[1]);
                }
                stateEntry.put("Properties", props);
            } else {
                stateEntry.putString("Name", stateStr);
            }
            paletteTag.add(stateEntry);
        }
        root.put("palette", paletteTag);
        root.put("blocks", blocks);
        root.put("entities", new ListTag());
        return root;
    }

    /** Inside the pyramid shell (interior air must be written explicitly to clear sand/terrain). */
    private static boolean isInside(int x, int y, int z) {
        int d = Math.max(Math.abs(x - C), Math.abs(z - C));
        boolean entrance = z > C && Math.abs(x - C) <= 1 && y <= 3;
        return d <= halfWidth(y) || entrance;
    }

    // ------------------------------------------------------------------
    // Training Dummy
    // ------------------------------------------------------------------

    /**
     * The Training Dummy (64x64, see TrainingDummyModel for the boxes): a burlap sack head with a stitched face, a straw
     * body with a red and white target on the chest, straw arms bound with rope, a wooden post and base. And its item: the
     * dummy on its post.
     */
    private static void generateDummyTextures(Path resources) throws IOException {
        java.util.Random random = new java.util.Random(1324);
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        // burlap: the head (8x8x8 at 0,0) and the body (8x12x4 at 0,16)
        noisy(img, random, 0, 0, 32, 16, 0xC8A468, 18);
        noisy(img, random, 0, 16, 24, 16, 0xD8B866, 16);
        // straw arms (6x4x4 at 24,16 and 24,24), streaked along their length
        noisy(img, random, 24, 16, 20, 16, 0xE2C25A, 14);
        for (int y = 16; y < 32; y += 2) {
            for (int x = 24; x < 44; x++) {
                if (random.nextInt(3) == 0) {
                    img.setRGB(x, y, 0xFFB8963A);
                }
            }
        }
        // the post (2x10x2 at 44,16) and the base (10x2x10 at 0,32): wood
        noisy(img, random, 44, 16, 8, 12, 0x7A5230, 10);
        noisy(img, random, 0, 32, 40, 12, 0x9C7A48, 12);
        for (int x = 0; x < 40; x += 5) {
            for (int y = 32; y < 44; y++) {
                img.setRGB(x, y, 0xFF6E5230);
            }
        }
        // the face (the head's front: 8,8 to 16,16): X eyes and a stitched mouth
        int thread = 0xFF3A2614;
        for (int eye = 9; eye <= 12; eye += 3) {
            // a stitched X: three wide, three high
            img.setRGB(eye, 9, thread);
            img.setRGB(eye + 2, 9, thread);
            img.setRGB(eye + 1, 10, thread);
            img.setRGB(eye, 11, thread);
            img.setRGB(eye + 2, 11, thread);
        }
        for (int x = 9; x <= 14; x++) {
            img.setRGB(x, 13, thread);
        }
        for (int x = 10; x <= 13; x += 3) {
            img.setRGB(x, 12, thread);
            img.setRGB(x, 14, thread);
        }
        // a seam round the head (its sides, low)
        for (int x = 0; x < 32; x++) {
            if (x % 2 == 0) {
                img.setRGB(x, 15, 0xFF8A6A3A);
            }
        }
        // the target on the chest (the body's front: 4,20 to 12,32)
        for (int y = 20; y < 32; y++) {
            for (int x = 4; x < 12; x++) {
                double dx = x - 7.5D;
                double dy = y - 24.5D;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d < 1.2D) {
                    img.setRGB(x, y, 0xFFD02A2A);
                } else if (d < 2.3D) {
                    img.setRGB(x, y, 0xFFF2ECE0);
                } else if (d < 3.5D) {
                    img.setRGB(x, y, 0xFFD02A2A);
                }
            }
        }
        // rope round the waist and the wrists
        for (int x = 0; x < 24; x++) {
            img.setRGB(x, 30, (x % 3 == 0) ? 0xFF8A6A3A : 0xFFA88450);
        }
        for (int y = 20; y < 24; y++) {
            img.setRGB(24, y, 0xFFA88450);
            img.setRGB(43, y, 0xFFA88450);
        }
        for (int y = 28; y < 32; y++) {
            img.setRGB(24, y, 0xFFA88450);
            img.setRGB(43, y, 0xFFA88450);
        }
        Path entity = resources.resolve("assets/otherside/textures/entity");
        Files.createDirectories(entity);
        ImageIO.write(img, "PNG", entity.resolve("training_dummy.png").toFile());

        Path item = resources.resolve("assets/otherside/textures/item");
        Files.createDirectories(item);
        ImageIO.write(pixelArt(new String[]{
                "......kkkk......",
                ".....kSSSSk.....",
                ".....kxSSxk.....",
                ".....kSttSk.....",
                "......kSSk......",
                "..kkkkbbbbkkkk..",
                ".kYYYYbrrbYYYYk.",
                ".kyYYYrWWrYYYyk.",
                "..kkkkrWWrkkkk..",
                ".....kbrrbk.....",
                ".....kbbbbk.....",
                "......kwwk......",
                "......kwwk......",
                "......kwwk......",
                "...kkkkwwkkkk...",
                "...kppppppppk...",
        }, palette("kSxtYybrwpW", 0x2A1A0E, 0xC8A468, 0x3A2614, 0x6A4A28, 0xE2C25A, 0xB8963A, 0xD8B866, 0xD02A2A, 0x7A5230, 0x9C7A48, 0xF2ECE0)),
                "PNG", item.resolve("training_dummy.png").toFile());
    }

    /** Fills a rectangle with {@code rgb}, each pixel a little lighter or darker. */
    private static void noisy(BufferedImage img, java.util.Random random, int x0, int y0, int w, int h, int rgb, int spread) {
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                int d = random.nextInt(2 * spread + 1) - spread;
                int r = Math.max(0, Math.min(255, (rgb >> 16 & 255) + d));
                int g = Math.max(0, Math.min(255, (rgb >> 8 & 255) + d));
                int b = Math.max(0, Math.min(255, (rgb & 255) + d));
                img.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | b);
            }
        }
    }

    private AssetGenerator() {
    }
}
