package com.marco.otherside.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marco.otherside.OtherSide;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.cyber.SurgerySeatEntity;
import com.marco.otherside.cyber.SurgeryTableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** The Surgery Table's chair of 1.104.0: sitting on it, getting up, what its menu is told, and its files. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class ClinicGameTests {

    private static final BlockPos CHAIR = new BlockPos(8, 2, 8);

    private ClinicGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, double x, double y, double z) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos o = helper.absolutePos(BlockPos.ZERO);
        player.teleportTo(o.getX() + x, o.getY() + y, o.getZ() + z);
        return player;
    }

    private static void use(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(CHAIR);
        helper.getLevel().getBlockState(pos).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** Used, it seats the player, facing its front; another finds it taken; got up, they stand in front of it; broken, it lets them go. */
    @GameTest(template = "flat17")
    public static void testSurgeryChairSeat(GameTestHelper helper) {
        for (Direction back : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CHAIR, OtherSide.SURGERY_TABLE.get().defaultBlockState().setValue(SurgeryTableBlock.FACING, back));
            BlockPos pos = helper.absolutePos(CHAIR);
            ServerPlayer player = player(helper, 8.5D, 2.0D, 11.5D);
            use(helper, player);
            helper.assertTrue(player.getVehicle() instanceof SurgerySeatEntity, "Sitting, its back to the " + back);
            Direction front = back.getOpposite();
            helper.assertTrue(player.getDirection() == front, "Facing the front: " + player.getDirection());
            player.getVehicle().positionRider(player);
            helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(pos)) < 0.6D, "On the seat: " + player.position());
            helper.assertTrue(Cyber.atTable(player, pos), "And near enough to be operated on");
            ServerPlayer other = player(helper, 8.5D, 2.0D, 11.5D);
            use(helper, other);
            helper.assertFalse(other.isPassenger(), "Taken");
            SurgerySeatEntity.leave(player, pos.above(7));
            helper.assertTrue(player.isPassenger(), "Another chair's menu does not get them up");
            SurgerySeatEntity.leave(player, pos);
            helper.assertFalse(player.isPassenger(), "Up");
            BlockPos stands = player.blockPosition();
            helper.assertTrue(stands.equals(pos.relative(front)), "In front of it: " + stands.subtract(pos));
            helper.assertTrue(helper.getLevel().noCollision(player), "Not inside anything");
            player.discard();
            other.discard();
        }
        // one walled in gets up at a side of it
        helper.setBlock(CHAIR, OtherSide.SURGERY_TABLE.get().defaultBlockState().setValue(SurgeryTableBlock.FACING, Direction.NORTH));
        helper.setBlock(CHAIR.south(), Blocks.STONE);
        helper.setBlock(CHAIR.south().above(), Blocks.STONE);
        ServerPlayer last = player(helper, 10.5D, 2.0D, 8.5D);
        use(helper, last);
        last.stopRiding();
        helper.assertTrue(helper.getLevel().noCollision(last), "Beside the wall: " + last.position());
        use(helper, last);
        helper.assertTrue(last.isPassenger(), "Sat again at once");
        helper.setBlock(CHAIR, Blocks.AIR);
        helper.runAfterDelay(3, () -> {
            helper.assertFalse(last.isPassenger(), "The chair is gone, and the seat with it");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(SurgerySeatEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(CHAIR)).inflate(2.0D)).isEmpty(),
                    "No seat left behind");
            last.discard();
            helper.succeed();
        });
    }

    /** One of two implants for the eyes takes the other's place; the core needs a cyber-human; the menu is told how long both charges take. */
    @GameTest(template = "flat17")
    public static void testSurgerySwapAndCharge(GameTestHelper helper) {
        helper.setBlock(CHAIR, OtherSide.SURGERY_TABLE.get());
        ServerPlayer player = player(helper, 8.5D, 2.0D, 10.5D);
        player.getInventory().setItem(0, new ItemStack(OtherSide.REBIRTH_CORE.get()));
        player.getInventory().setItem(1, new ItemStack(OtherSide.CYBER_OPTICS.get()));
        player.getInventory().setItem(2, new ItemStack(OtherSide.SCANNER_EYE.get()));
        helper.assertFalse(Cyber.install(player, 0), "No core in a human");
        helper.assertTrue(Cyber.install(player, 1) && Cyber.install(player, 2) && Cyber.install(player, 0), "The rest go in, and then the core");
        helper.assertTrue(Cyber.of(player).has(Implant.SCANNER_EYE) && !Cyber.of(player).has(Implant.CYBER_OPTICS), "One pair of eyes");
        helper.assertTrue(player.getInventory().countItem(OtherSide.CYBER_OPTICS.get()) == 1, "The old ones came back");
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        Cyber.Sync sent = new Cyber.Sync(7, 5, 11, 300, 4200);
        Cyber.Sync.CODEC.encode(buf, sent);
        helper.assertTrue(sent.equals(Cyber.Sync.CODEC.decode(buf)), "The recharges arrive as sent");
        helper.assertTrue(buf.readableBytes() == 0, "And nothing more");
        player.discard();
        helper.succeed();
    }

    /** Set down, its back is away from whoever sets it; its model, its texture and the parts the game moves are all there. */
    @GameTest(template = "empty3x3")
    public static void testSurgeryChairModel(GameTestHelper helper) {
        try {
            JsonObject mesh = JsonParser.parseString(read("mesh/surgery_chair.json")).getAsJsonObject();
            JsonObject parts = mesh.getAsJsonObject("parts");
            int lights = 0;
            for (String name : Set.of("base", "seat", "back", "upper_l", "upper_r", "fore_l", "fore_r", "hand_l", "hand_r", "finger")) {
                helper.assertTrue(parts.has(name) && !parts.getAsJsonArray(name).isEmpty(), "The part " + name);
                for (var one : parts.getAsJsonArray(name)) {
                    JsonArray quad = one.getAsJsonArray();
                    helper.assertTrue(quad.size() == 24, "Four corners, a side and whether it shines");
                    for (int i = 0; i < 20; i += 5) {
                        float u = quad.get(i + 3).getAsFloat();
                        float v = quad.get(i + 4).getAsFloat();
                        helper.assertTrue(u >= 0.0F && u <= 1.0F && v >= 0.0F && v <= 1.0F, "On the texture: " + name);
                    }
                    lights += quad.get(23).getAsInt();
                }
            }
            helper.assertTrue(lights >= 8, "The cyan of the joints and the red of the vents: " + lights);
            for (String model : new String[]{"item"}) {
                JsonObject json = JsonParser.parseString(read("models/" + model + "/surgery_table.json")).getAsJsonObject();
                helper.assertTrue(json.get("loader").getAsString().equals("neoforge:obj"), "An OBJ for the " + model);
                String obj = read("models/" + model + "/surgery_table.obj");
                helper.assertTrue(obj.lines().filter(l -> l.startsWith("f ")).count() > 100, "With its faces");
                helper.assertTrue(read("models/" + model + "/surgery_table.mtl").contains("Ka 1"), "And its lights");
            }
            try (InputStream in = ClinicGameTests.class.getResourceAsStream("/assets/otherside/textures/block/surgery_chair.png")) {
                var skin = javax.imageio.ImageIO.read(in);
                helper.assertTrue(skin.getWidth() == 128 && skin.getHeight() == 128, "Its texture");
            }
        } catch (java.io.IOException e) {
            helper.fail("Cannot read the chair: " + e);
        }
        helper.succeed();
    }

    private static String read(String path) throws java.io.IOException {
        try (InputStream in = ClinicGameTests.class.getResourceAsStream("/assets/otherside/" + path)) {
            if (in == null) {
                throw new java.io.FileNotFoundException(path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
