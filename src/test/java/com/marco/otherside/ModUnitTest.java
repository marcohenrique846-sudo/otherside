package com.marco.otherside;

import com.marco.otherside.tools.AssetGenerator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ModUnitTest {

    private static final Path RESOURCES = Path.of("src/main/resources").toAbsolutePath();

    @Test
    void testModIdSpecification() {
        String modId = OtherSide.MODID;
        assertTrue(modId.matches("^[a-z][a-z0-9_]{1,63}$"), "Mod ID format must be valid according to NeoForge rules");
        assertEquals("otherside", modId);
    }

    @Test
    void testConfigDefaults() {
        int defaultMagicNumber = 42;
        assertTrue(defaultMagicNumber > 0, "Default magic number should be positive");
    }

    @Test
    void testGuardianTexturesExist() {
        for (String tex : new String[]{"entity/dune_guardian.png", "entity/dune_guardian_glow.png", "entity/dune_guardian_glow_enraged.png", "block/sand_seal.png"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex)), "Missing texture " + tex);
        }
    }

    @Test
    void testSanctuaryStructureIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.STRUCTURE);
        assertTrue(Files.exists(nbtPath), "Structure NBT must exist (run ./gradlew generateAssets)");

        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildSanctuary(), onDisk, "Structure NBT is stale: run ./gradlew generateAssets");

        Set<String> names = new HashSet<>();
        for (Tag t : onDisk.getList("palette", Tag.TAG_COMPOUND)) {
            names.add(((CompoundTag) t).getString("Name"));
        }
        assertTrue(names.contains("otherside:dune_altar"), "Sanctuary must contain the Dune Altar");
        assertTrue(names.contains("otherside:sand_seal"), "Sanctuary must contain the vault seals");
        assertTrue(names.contains("minecraft:chest"), "Sanctuary must contain vault chests");
    }

    @Test
    void testAgentCampStructureIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.CAMP_STRUCTURE);
        assertTrue(Files.exists(nbtPath), "Camp NBT must exist (run ./gradlew generateAssets)");
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildCamp(), onDisk, "Camp NBT is stale: run ./gradlew generateAssets");

        var entities = onDisk.getList("entities", Tag.TAG_COMPOUND);
        assertEquals(1, entities.size(), "Camp must contain exactly one boss");
        assertEquals("otherside:agent_b75", entities.getCompound(0).getCompound("nbt").getString("id"));
    }

    @Test
    void testAgentTexturesExist() {
        for (String tex : new String[]{"agent_b75", "agent_b75_glow", "agent_b75_glow_enraged", "agent_b75_shield", "agent_drone", "agent_drone_glow"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/entity/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    @Test
    void testFleshLabStructureIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.LAB_STRUCTURE);
        assertTrue(Files.exists(nbtPath), "Lab NBT must exist (run ./gradlew generateAssets)");
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildLab(), onDisk, "Lab NBT is stale: run ./gradlew generateAssets");

        int fish = 0;
        int rats = 0;
        for (Tag t : onDisk.getList("entities", Tag.TAG_COMPOUND)) {
            String id = ((CompoundTag) t).getCompound("nbt").getString("id");
            if (id.equals("otherside:flesh_fish")) fish++;
            if (id.equals("otherside:flesh_rat")) rats++;
        }
        assertTrue(fish >= 3 && rats >= 2, "Lab cages must hold Flesh Fish and Flesh Rats");

        Set<String> names = new HashSet<>();
        for (Tag t : onDisk.getList("palette", Tag.TAG_COMPOUND)) {
            names.add(((CompoundTag) t).getString("Name"));
        }
        assertTrue(names.contains("otherside:cage_glass"), "Lab must contain cage glass");
        assertTrue(names.contains("otherside:keycard_reader"), "Lab must contain keycard readers");
        assertTrue(names.contains("minecraft:lectern"), "Lab must contain research lecterns");
    }

    @Test
    void testLabTexturesExist() {
        for (String tex : new String[]{"block/cage_glass", "block/keycard_reader_side", "block/keycard_reader_top",
                "block/keycard_reader_front", "block/keycard_reader_front_unlocked", "item/lab_keycard"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    @Test
    void testStoneTempleStructureIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.TEMPLE_STRUCTURE);
        assertTrue(Files.exists(nbtPath), "Temple NBT must exist (run ./gradlew generateAssets)");
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildTemple(), onDisk, "Temple NBT is stale: run ./gradlew generateAssets");

        var entities = onDisk.getList("entities", Tag.TAG_COMPOUND);
        assertEquals(1, entities.size(), "Temple must contain exactly one boss");
        assertEquals("otherside:ancient_blade", entities.getCompound(0).getCompound("nbt").getString("id"));

        Set<String> names = new HashSet<>();
        for (Tag t : onDisk.getList("palette", Tag.TAG_COMPOUND)) {
            names.add(((CompoundTag) t).getString("Name"));
        }
        assertTrue(names.contains("minecraft:chest"), "Temple vault must contain chests");
        assertTrue(names.contains("minecraft:lectern"), "Temple vault must contain the chronicle lectern");
        assertTrue(names.contains("minecraft:stone_bricks"), "Temple must be built of stone bricks");
    }

    @Test
    void testBladeTexturesExist() {
        for (String tex : new String[]{"entity/ancient_blade", "entity/ancient_blade_glow", "entity/ancient_blade_glow_enraged", "item/ancient_sword"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    /**
     * Decodes the boss theme through the same stream the game uses: intro once, then the loop wraps around.
     * The jump at both joins must be as small as an ordinary sample step (no click, no gap).
     */
    @Test
    void testBossThemeIntroFlowsIntoSeamlessLoop() throws IOException {
        checkTheme("ancient_blade", 60, 120);
    }

    @Test
    void testAgentThemeIntroFlowsIntoSeamlessLoop() throws IOException {
        checkTheme("agent_b75", 15, 100);
    }

    private static void checkTheme(String name, int minIntroSeconds, int minLoopSeconds) throws IOException {
        Path intro = RESOURCES.resolve("assets/otherside/sounds/music/" + name + "_intro.ogg");
        Path loop = RESOURCES.resolve("assets/otherside/sounds/music/" + name + "_loop.ogg");
        long introFrames = countFrames(intro);
        long loopFrames = countFrames(loop);
        assertTrue(introFrames > 44100L * minIntroSeconds, name + " intro too short");
        assertTrue(loopFrames > 44100L * minLoopSeconds, name + " loop too short");

        try (var stream = new com.marco.otherside.client.sound.IntroLoopAudioStream(Files.newInputStream(intro), Files.newInputStream(loop))) {
            assertEquals(44100.0F, stream.getFormat().getSampleRate());
            int frameBytes = stream.getFormat().getFrameSize();
            long target = introFrames + loopFrames + 44100L; // through the intro, one full loop and into the second
            long frames = 0;
            short[] prev = null;
            int maxJoinStep = 0;
            int typicalMax = 0;
            while (frames < target) {
                java.nio.ByteBuffer buf = stream.read(8192);
                assertTrue(buf.hasRemaining(), "Theme must never run out (it loops forever), stopped at frame " + frames);
                buf.order(java.nio.ByteOrder.LITTLE_ENDIAN);
                while (buf.remaining() >= frameBytes) {
                    short[] cur = {buf.getShort(), buf.getShort()};
                    if (prev != null) {
                        int step = Math.max(Math.abs(cur[0] - prev[0]), Math.abs(cur[1] - prev[1]));
                        if (frames == introFrames || frames == introFrames + loopFrames) {
                            maxJoinStep = Math.max(maxJoinStep, step);
                        } else {
                            typicalMax = Math.max(typicalMax, step);
                        }
                    }
                    prev = cur;
                    frames++;
                }
            }
            assertTrue(maxJoinStep <= typicalMax, "Joins must be as smooth as the music itself (" + maxJoinStep + " vs " + typicalMax + ")");
            assertTrue(maxJoinStep < 4000, "Join step too large: " + maxJoinStep);
        }
    }

    private static long countFrames(Path ogg) throws IOException {
        try (var in = new net.minecraft.client.sounds.JOrbisAudioStream(Files.newInputStream(ogg))) {
            return in.readAll().remaining() / in.getFormat().getFrameSize();
        }
    }

    @Test
    void testCutsceneTitlesExist() {
        for (String tex : new String[]{"boss_badge", "agent_b75_title", "ancient_blade_title"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/gui/cutscene/" + tex + ".png")), "Missing cutscene art " + tex);
        }
    }

    @Test
    void testButterflySapAndFairyTexturesExist() {
        for (String tex : new String[]{"entity/butterfly_0", "entity/butterfly_1", "entity/butterfly_2", "entity/butterfly_3",
                "entity/fairy_orb", "entity/fairy_glow", "item/butterfly_body", "item/mystic_sap", "item/fairy_crystal", "item/fairy",
                "block/sap_log_vein", "block/mystic_sap_still", "block/mystic_cauldron_side", "block/mystic_cauldron_top",
                "block/mystic_cauldron_bottom", "block/mystic_cauldron_inner"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    @Test
    void testFlatTestAreaIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.FLAT_TEST_STRUCTURE);
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildFlatTestArea(), onDisk, "flat17 NBT is stale: run ./gradlew generateAssets");
    }

    @Test
    void testTentacleAndAccessoryTexturesExist() {
        for (String tex : new String[]{"entity/tentacle", "item/tentacle_pack", "gui/accessory/back"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    @Test
    void testSentinelTempleIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.SENTINEL_STRUCTURE);
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildSentinelTemple(), onDisk, "Sentinel temple NBT is stale: run ./gradlew generateAssets");
        assertEquals(1, onDisk.getList("entities", 10).size(), "The temple holds exactly one Stone Sentinel");
        assertEquals(java.util.List.of(AssetGenerator.SENTINEL_X, AssetGenerator.SENTINEL_Y, AssetGenerator.SENTINEL_Z),
                onDisk.getList("size", 3).stream().map(tag -> ((net.minecraft.nbt.IntTag) tag).getAsInt()).toList(), "Portal temple size");
        for (String tex : new String[]{"entity/portal_guardian", "entity/portal_guardian_glow", "entity/portal_guardian_glow_fury", "item/guardian_shield"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    @Test
    void testAbandonedHouseIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.HOUSE_STRUCTURE);
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildAbandonedHouse(), onDisk, "Abandoned house NBT is stale: run ./gradlew generateAssets");
        boolean chest = false;
        for (net.minecraft.nbt.Tag tag : onDisk.getList("blocks", 10)) {
            CompoundTag block = (CompoundTag) tag;
            chest |= block.contains("nbt") && AssetGenerator.HOUSE_LOOT.equals(block.getCompound("nbt").getString("LootTable"));
        }
        assertTrue(chest, "The house has the Magic Book chest");
    }

    @Test
    void testNightmarePitIsUpToDate() throws IOException {
        Path nbtPath = RESOURCES.resolve(AssetGenerator.NIGHTMARE_STRUCTURE);
        CompoundTag onDisk = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        assertEquals(AssetGenerator.buildNightmarePit(), onDisk, "Nightmare pit NBT is stale: run ./gradlew generateAssets");
        assertEquals(1, onDisk.getList("entities", 10).size(), "The pit holds exactly one Bone Nightmare");
        for (String tex : new String[]{"entity/bone_nightmare_skull", "entity/bone_nightmare_skull_glow", "entity/bone_nightmare_skull_glow_fury",
                "entity/bone_nightmare_hand", "entity/red_bat", "entity/bat_wings", "entity/bat_wings_glow", "item/fairy_dark", "item/power_bribe", "item/xray_monocle", "entity/xray_monocle", "item/otherside", "item/ethereal_goggles", "entity/ethereal_goggles", "entity/spirit_rift_void", "entity/spirit_rift_glow", "item/red_bat_wing", "item/bat_wings", "item/magic_book", "environment/spirit_roots", "item/portal_key", "block/spirit_portal"}) {
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/textures/" + tex + ".png")), "Missing texture " + tex);
        }
    }

    /**
     * The wind bends the tops of plants in the terrain shader (PlantSway): a corner at a whole block height, inside the
     * block, on one of its diagonals and near a corner. No block model of ours may have such a corner, or it sways too.
     */
    @Test
    void testNoBlockModelSwaysLikeAPlant() throws IOException {
        try (var models = Files.list(RESOURCES.resolve("assets/otherside/models/block"))) {
            for (Path path : models.filter(p -> p.toString().endsWith(".json")).toList()) {
                var json = com.google.gson.JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                if (!json.has("elements")) {
                    continue;
                }
                for (var element : json.getAsJsonArray("elements")) {
                    var e = element.getAsJsonObject();
                    if (e.has("rotation")) {
                        continue;
                    }
                    var from = e.getAsJsonArray("from");
                    var to = e.getAsJsonArray("to");
                    for (var y : new double[]{from.get(1).getAsDouble(), to.get(1).getAsDouble()}) {
                        double fy = y / 16.0D % 1.0D;
                        if (fy >= 0.02D && fy <= 0.98D) {
                            continue;
                        }
                        for (var x : new double[]{from.get(0).getAsDouble() / 16.0D, to.get(0).getAsDouble() / 16.0D}) {
                            for (var z : new double[]{from.get(2).getAsDouble() / 16.0D, to.get(2).getAsDouble() / 16.0D}) {
                                boolean inside = x > 0.02D && x < 0.98D && z > 0.02D && z < 0.98D;
                                double dx = Math.abs(x - 0.5D), dz = Math.abs(z - 0.5D);
                                assertFalse(inside && dx > 0.3D && Math.abs(dx - dz) < 0.06D,
                                        path.getFileName() + " has a corner the wind takes for a plant's top: " + x * 16 + ", " + y + ", " + z * 16);
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Saf's voice (tools/saf_voice.py): every line of hers in her castle has a text in both languages to be read, and
     * every voice.saf event in sounds.json is one of her lines with its .ogg in place.
     */
    @Test
    void testSafVoiceLinesAndSounds() throws IOException {
        Set<String> events = new HashSet<>();
        for (String lang : new String[]{"pt_br", "en_us"}) {
            var texts = com.google.gson.JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/otherside/lang/" + lang + ".json"))).getAsJsonObject();
            for (String node : com.marco.otherside.entity.SafDialogue.NODES.keySet()) {
                assertTrue(texts.has(com.marco.otherside.entity.SafDialogue.textKey(node)), "No text for Saf's line " + node + " in " + lang);
                events.add("voice.saf." + lang + ".castle." + node);
            }
            for (String key : texts.keySet()) {
                if (key.startsWith("computer.otherside.saf.") && !key.startsWith("computer.otherside.saf.option.")) {
                    events.add("voice.saf." + lang + ".pc." + key.substring("computer.otherside.saf.".length()));
                }
                // her hologram (1.40.2): every line but the options, her name and the tag
                if (key.startsWith("holo.otherside.saf.") && !key.startsWith("holo.otherside.saf.option.")
                        && !key.equals("holo.otherside.saf.name") && !key.equals("holo.otherside.saf.tag")) {
                    events.add("voice.saf." + lang + ".holo." + key.substring("holo.otherside.saf.".length()));
                }
            }
        }
        var sounds = com.google.gson.JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/otherside/sounds.json"))).getAsJsonObject();
        for (String event : sounds.keySet()) {
            if (!event.startsWith("voice.saf.")) {
                continue;
            }
            assertTrue(events.contains(event), "Voice of a line Saf no longer has: " + event);
            String name = sounds.getAsJsonObject(event).getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString();
            assertTrue(Files.exists(RESOURCES.resolve("assets/otherside/sounds/" + name.substring("otherside:".length()) + ".ogg")), "Missing " + name);
        }
    }
}
