package com.marco.otherside.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AncientBladeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** What came in 1.104.0 for the Ancient Blade: its model of meshes, the pictures of its health bar, and the phase the bar shows. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class AncientBladeGameTests {

    private static final String ASSETS = "/assets/otherside/";

    private AncientBladeGameTests() {
    }

    private static InputStream open(GameTestHelper helper, String path) {
        InputStream in = AncientBladeGameTests.class.getResourceAsStream(ASSETS + path);
        helper.assertTrue(in != null, "Missing: " + path);
        return in;
    }

    /** Width and height of a PNG, from its header. */
    private static int[] size(GameTestHelper helper, String path) {
        try (DataInputStream in = new DataInputStream(open(helper, path))) {
            in.skipNBytes(16);
            return new int[]{in.readInt(), in.readInt()};
        } catch (IOException e) {
            helper.fail("Unreadable: " + path);
            return new int[2];
        }
    }

    /** The mesh has its two parts, every picture place is inside the picture, its point is where the old one's was and it fits its body. */
    @GameTest(template = "flat17")
    public static void testAncientBladeMesh(GameTestHelper helper) throws IOException {
        JsonObject mesh;
        try (InputStreamReader in = new InputStreamReader(open(helper, "mesh/ancient_blade.json"), StandardCharsets.UTF_8)) {
            mesh = JsonParser.parseReader(in).getAsJsonObject();
        }
        JsonArray bones = mesh.getAsJsonArray("bones");
        helper.assertTrue(bones.size() == 2 && bones.get(0).getAsJsonObject().get("name").getAsString().equals("body")
                && bones.get(1).getAsJsonObject().get("name").getAsString().equals("crystal"), "A body and its crystal edges");
        float[] min = {99.0F, 99.0F, 99.0F};
        float[] max = {-99.0F, -99.0F, -99.0F};
        int quads = 0;
        for (var bone : bones) {
            for (var entry : bone.getAsJsonObject().getAsJsonArray("quads")) {
                JsonArray quad = entry.getAsJsonArray();
                helper.assertTrue(quad.size() == 20, "Four corners of x, y, z, u, v");
                quads++;
                for (int i = 0; i < 20; i++) {
                    float v = quad.get(i).getAsFloat();
                    if (i % 5 < 3) {
                        min[i % 5] = Math.min(min[i % 5], v);
                        max[i % 5] = Math.max(max[i % 5], v);
                    } else {
                        helper.assertTrue(v >= 0.0F && v <= 1.0F, "Inside its picture: " + v);
                    }
                }
            }
        }
        helper.assertTrue(quads > 400, "As finely made as the sheet: " + quads);
        helper.assertTrue(Math.abs(min[1] + 24.0F) < 0.6F, "Its point at -24: " + min[1]);
        helper.assertTrue(Math.abs(min[0] + max[0]) < 0.2F && Math.abs(min[2] + max[2]) < 0.2F, "The same on both sides");
        helper.assertTrue(max[1] - min[1] > (max[0] - min[0]) * 2.5F, "Long and slender");
        helper.succeed();
    }

    /** The bar has all its pieces at all its sizes, each as large as its name says. */
    @GameTest(template = "flat17")
    public static void testAncientBladeBarPictures(GameTestHelper helper) {
        int[] labels = {100, 75, 62, 50, 38, 25};
        float[] sizes = {1.0F, 0.75F, 0.625F, 0.5F, 0.375F, 0.25F};
        Object[][] pieces = {{"frame", 1240, 272}, {"front", 1240, 272}, {"lit", 1240, 272}, {"sword", 200, 192}, {"ring", 148, 148}, {"swirl", 148, 148}, {"dial", 236, 236}};
        for (int i = 0; i < labels.length; i++) {
            for (Object[] piece : pieces) {
                String path = "textures/gui/ancient_bar/" + piece[0] + "_" + labels[i] + ".png";
                int[] size = size(helper, path);
                helper.assertTrue(Math.abs(size[0] - (int) piece[1] * sizes[i]) <= 1.0F && Math.abs(size[1] - (int) piece[2] * sizes[i]) <= 1.0F,
                        path + " is " + size[0] + "x" + size[1]);
            }
        }
        for (String name : new String[]{"energy", "veins", "head", "burst", "warm", "glow", "star"}) {
            helper.assertTrue(size(helper, "textures/gui/ancient_bar/" + name + ".png")[0] > 0, name);
        }
        helper.succeed();
    }

    /** Below half its life it goes into the second phase (the one the bar burns hotter in); a dormant one does not. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testAncientBladePhase(GameTestHelper helper) {
        AncientBladeEntity asleep = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(3, 2, 3));
        AncientBladeEntity awake = helper.spawn(OtherSide.ANCIENT_BLADE.get(), new BlockPos(11, 2, 11));
        awake.forceAttack(AncientBladeEntity.STATE_IDLE);
        asleep.setHealth(asleep.getMaxHealth() * 0.3F);
        awake.setHealth(awake.getMaxHealth() * 0.3F);
        helper.succeedWhen(() -> {
            helper.assertTrue(awake.isEnraged(), "It burns");
            helper.assertTrue(asleep.isDormant() && !asleep.isEnraged(), "The one in its stone sleeps on");
        });
    }
}
