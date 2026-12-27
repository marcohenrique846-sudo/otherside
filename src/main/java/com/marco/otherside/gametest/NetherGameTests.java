package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.nether.DragonFireballEntity;
import com.marco.otherside.nether.FrozenSpires;
import com.marco.otherside.nether.IceBallEntity;
import com.marco.otherside.nether.IceMonsterEntity;
import com.marco.otherside.nether.NetherDragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** 1.95.0: the Frozen Spires, the ice monster and the dragons. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public class NetherGameTests {

    /** The biome of ice is one of the Nether's, covers a fair part of it, and where it is there are ice, frozen rock and tall spikes. */
    @GameTest(template = "empty3x3", timeoutTicks = 1200, batch = "frozenSpires")
    public static void testFrozenSpiresGrow(GameTestHelper helper) {
        var nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        var generator = nether.getChunkSource().getGenerator();
        var source = generator.getBiomeSource();
        helper.assertTrue(source.possibleBiomes().stream().anyMatch(b -> b.is(FrozenSpires.BIOME)), "Among the Nether's biomes");
        // as in a world of a player's: the lists worked out before the biome came
        var late = new net.minecraft.world.level.biome.BiomeSource[]{net.minecraft.world.level.biome.MultiNoiseBiomeSource.createFromPreset(
                nether.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                        .getHolderOrThrow(net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists.NETHER))};
        helper.assertTrue(late[0].possibleBiomes().stream().noneMatch(b -> b.is(FrozenSpires.BIOME)), "Not there by itself");
        FrozenSpires.join(nether.registryAccess(), late[0]);
        helper.assertTrue(late[0].possibleBiomes().stream().anyMatch(b -> b.is(FrozenSpires.BIOME)), "There although the list had been made");
        var sampler = nether.getChunkSource().randomState().sampler();
        int in = 0;
        ChunkPos inside = null;
        for (int x = -60; x < 60; x++) {
            for (int z = -60; z < 60; z++) {
                if (source.getNoiseBiome(x * 12, 16, z * 12, sampler).is(FrozenSpires.BIOME)) {
                    in++;
                    boolean deep = true;
                    for (int i = 0; i < 8 && deep; i++) {
                        deep = source.getNoiseBiome(x * 12 + (int) (Math.cos(i * 0.785D) * 11), 16, z * 12 + (int) (Math.sin(i * 0.785D) * 11), sampler).is(FrozenSpires.BIOME);
                    }
                    if (inside == null && deep) {
                        inside = new ChunkPos(x * 48 >> 4, z * 48 >> 4);
                    }
                }
            }
        }
        double part = in / 14400.0D;
        OtherSide.LOGGER.info("[frozen spires] {} of the Nether, looking at chunk {}", part, inside);
        helper.assertTrue(part > 0.04D && part < 0.3D, "Its part of the Nether: " + part);
        helper.assertTrue(inside != null, "Somewhere wide enough");
        int ice = 0;
        int rock = 0;
        int frozen = 0;
        int glow = 0;
        int tallest = 0;
        for (int cx = 0; cx < 3; cx++) {
            for (int cz = 0; cz < 3; cz++) {
                var chunk = nether.getChunk(inside.x + cx - 1, inside.z + cz - 1);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int run = 0;
                        for (int y = 5; y < 122; y++) {
                            var s = chunk.getBlockState(new BlockPos(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z));
                            boolean is = s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(OtherSide.GLOWING_ICE.get()) || s.is(Blocks.ICE);
                            ice += is ? 1 : 0;
                            glow += s.is(OtherSide.GLOWING_ICE.get()) ? 1 : 0;
                            frozen += s.is(OtherSide.FROZEN_NETHERRACK.get()) ? 1 : 0;
                            rock += s.is(Blocks.NETHERRACK) ? 1 : 0;
                            run = is ? run + 1 : 0;
                            tallest = Math.max(tallest, run);
                        }
                    }
                }
            }
        }
        OtherSide.LOGGER.info("[frozen spires] in nine chunks: ice {}, glowing {}, frozen rock {}, bare rock {}, tallest column {}", ice, glow, frozen, rock, tallest);
        helper.assertTrue(ice > 2500 && frozen > 1500, "Ice " + ice + " and frozen rock " + frozen);
        helper.assertTrue(tallest >= 14, "A giant spike: " + tallest);
        helper.succeed();
    }

    /** A ball of ice hurts and slows what it hits, and its thrower's own kind it passes by. */
    @GameTest(template = "flat17", timeoutTicks = 60)
    public static void testIceBallSlows(GameTestHelper helper) {
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(8, 2, 12));
        var monster = helper.spawnWithNoFreeWill(OtherSide.ICE_MONSTER.get(), new BlockPos(8, 2, 4));
        IceBallEntity ball = new IceBallEntity(helper.getLevel(), monster).damage(3.0F).straight();
        ball.setPos(monster.getX(), pig.getY(0.5D), monster.getZ() + 1.0D);
        ball.shoot(0.0D, 0.0D, 1.0D, 1.2F, 0.0F);
        helper.getLevel().addFreshEntity(ball);
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Slowed: ball at " + ball.position().subtract(pig.position()) + ", gone " + ball.getRemovalReason() + ", pig " + pig.getHealth() + " " + pig.getRemovalReason());
            helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "Hurt");
            helper.assertTrue(ball.isRemoved(), "The ball broke");
        });
    }

    /** The monster throws at what is far off. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testIceMonsterThrows(GameTestHelper helper) {
        var golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(8, 2, 14));
        IceMonsterEntity monster = helper.spawn(OtherSide.ICE_MONSTER.get(), new BlockPos(8, 2, 3));
        monster.setTarget(golem);
        helper.succeedWhen(() -> helper.assertTrue(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Slowed from afar; target " + monster.getTarget()));
    }

    /** Running at a dragon startles it, walking at it a little, creeping not at all, nor does one far away. */
    @GameTest(template = "empty3x3")
    public static void testDragonMindsHaste(GameTestHelper helper) {
        Vec3 there = new Vec3(0.0D, 0.0D, 6.0D);
        int run = NetherDragonEntity.startles(6.0D, new Vec3(0.0D, 0.0D, 0.28D), there, false);
        int walk = NetherDragonEntity.startles(6.0D, new Vec3(0.0D, 0.0D, 0.21D), there, false);
        int creep = NetherDragonEntity.startles(3.0D, new Vec3(0.0D, 0.0D, 0.065D), there, true);
        int away = NetherDragonEntity.startles(8.0D, new Vec3(0.0D, 0.0D, -0.28D), there, false);
        int far = NetherDragonEntity.startles(20.0D, new Vec3(0.0D, 0.0D, 0.28D), there, false);
        helper.assertTrue(run >= 4 && walk >= 1 && walk < run && creep == 0 && away == 0 && far == 0,
                "run " + run + ", walk " + walk + ", creep " + creep + ", away " + away + ", far " + far);
        helper.assertTrue(NetherDragonEntity.ATTACK_AT / run <= 20, "A second of running at it is enough");
        helper.succeed();
    }

    /** Each dragon spits its own: the red one fire, the one of snow ice. */
    @GameTest(template = "flat17", timeoutTicks = 200, batch = "dragons")
    public static void testDragonsSpit(GameTestHelper helper) {
        var golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 13));
        var other = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(13, 2, 13));
        NetherDragonEntity red = helper.spawn(OtherSide.RED_DRAGON.get(), new BlockPos(3, 2, 4));
        NetherDragonEntity snow = helper.spawn(OtherSide.SNOW_DRAGON.get(), new BlockPos(13, 2, 4));
        boolean[] spat = new boolean[2];
        helper.onEachTick(() -> {
            // (what startled it stays: nobody is here to go on doing it)
            red.setTarget(golem);
            snow.setTarget(other);
            var box = helper.getBounds().inflate(8.0D);
            spat[0] |= !helper.getLevel().getEntitiesOfClass(DragonFireballEntity.class, box, b -> b.getOwner() == red).isEmpty();
            spat[1] |= !helper.getLevel().getEntitiesOfClass(IceBallEntity.class, box, b -> b.getOwner() == snow).isEmpty();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(red.getMood() == NetherDragonEntity.ANGRY, "Angry");
            helper.assertTrue(spat[0] && spat[1], "Fire " + spat[0] + ", ice " + spat[1]);
            helper.assertTrue(other.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Slowed by the ice");
        });
    }

    /** Standing, one is growled at; crouching, a fire charge tames it at once; then it sits and stands when told. */
    @GameTest(template = "flat17", timeoutTicks = 60, batch = "dragons")
    public static void testDragonTamedCrouching(GameTestHelper helper) {
        for (var type : java.util.List.of(OtherSide.RED_DRAGON.get(), OtherSide.SNOW_DRAGON.get())) {
            NetherDragonEntity dragon = helper.spawnWithNoFreeWill(type, new BlockPos(8, 2, 8));
            var player = helper.makeMockServerPlayerInLevel(); // (its owner is looked for in the level)
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(dragon.position().add(1.5D, 0.0D, 0.0D));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIRE_CHARGE, 3));
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!dragon.isTame() && dragon.getStartled() >= NetherDragonEntity.GROWL_AT && player.getMainHandItem().getCount() == 3, "Not standing");
            player.setPose(Pose.CROUCHING);
            helper.assertTrue(player.isCrouching(), "Crouching");
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(dragon.isTame() && dragon.isOwnedBy(player) && player.getMainHandItem().getCount() == 2, "Tame, and the charge eaten: " + dragon.isTame() + ", " + dragon.isOwnedBy(player) + ", " + player.getMainHandItem());
            helper.assertTrue(dragon.getStartled() == 0 && dragon.getMaxHealth() == 50.0F, "At ease");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(dragon.isOrderedToSit(), "Sits");
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!dragon.isOrderedToSit(), "Stands up");
            var young = (NetherDragonEntity) dragon.getBreedOffspring(helper.getLevel(), dragon);
            helper.assertTrue(young != null && young.isTame() && young.isSnow() == dragon.isSnow(), "Its young");
            helper.assertTrue(!new DragonFireballEntity(helper.getLevel(), dragon, dragon.mouth(), new Vec3(1, 0, 0)).canHit(player), "Spares its owner");
            dragon.discard();
            player.discard();
        }
        helper.succeed();
    }

    /** It takes wing when it falls, and lands again. */
    @GameTest(template = "flat17", timeoutTicks = 300, batch = "dragons")
    public static void testDragonFliesAndLands(GameTestHelper helper) {
        NetherDragonEntity dragon = helper.spawn(OtherSide.RED_DRAGON.get(), new BlockPos(8, 7, 8));
        boolean[] flew = new boolean[1];
        String[] hurt = {""};
        helper.onEachTick(() -> {
            flew[0] |= dragon.isFlying();
            if (dragon.hurtTime == 9) {
                hurt[0] += dragon.getLastDamageSource() + " at " + helper.relativePos(dragon.blockPosition()) + " in " + dragon.getInBlockState() + "; ";
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(flew[0], "Took wing");
            helper.assertTrue(!dragon.isFlying() && dragon.onGround() && dragon.getHealth() == dragon.getMaxHealth(), "Landed unhurt: flying " + dragon.isFlying() + " at " + dragon.getY() + ", on ground " + dragon.onGround() + ", health " + dragon.getHealth() + ", hurt by " + hurt[0] + ", " + dragon.getDeltaMovement());
        });
    }
}
