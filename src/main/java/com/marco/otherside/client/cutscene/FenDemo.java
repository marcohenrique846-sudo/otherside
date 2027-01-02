package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.CrocodileEntity;
import com.marco.otherside.eden.Boiling;
import com.marco.otherside.eden.EdenGenerator;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.EdenTree;
import com.marco.otherside.eden.EmberBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

import static com.marco.otherside.client.cutscene.WildsDemo.client;
import static com.marco.otherside.client.cutscene.WildsDemo.land;
import static com.marco.otherside.client.cutscene.WildsDemo.server;
import static com.marco.otherside.client.cutscene.WildsDemo.shot;
import static com.marco.otherside.client.cutscene.WildsDemo.view;

/** Development aid only (1.105.0), run by {@link WildsDemo}: {@code fen}: the Eden's vault, the Ember Fen and the caves; {@code crocs}: the crocodiles. */
final class FenDemo {

    private FenDemo() {
    }

    private static LivingEntity actor;
    private static BlockPos water;

    static void plan() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(12));
        EdenDemo.go(EdenLand.Kind.FOREST, 0);
        EdenDemo.look("fen_vault", 200.0F, -30.0F);
        EdenDemo.look("fen_vault_sun", -90.0F, -38.0F);
        EdenDemo.look("fen_vault_up", 20.0F, -75.0F);
        EdenDemo.iris(false);
        EdenDemo.look("fen_vault_plain", 200.0F, -30.0F);
        EdenDemo.look("fen_vault_sun_plain", -90.0F, -38.0F);
        EdenDemo.iris(true);
        for (int i = 1; i < 3; i++) {
            cave(i);
        }
        EdenDemo.go(EdenLand.Kind.EMBER, 5);
        server(5, (mc, server, player) -> view(player, WildsDemo.spot.getCenter().add(0, 84 - WildsDemo.spot.getY(), 0), WildsDemo.spot.getCenter().add(-60, 40 - WildsDemo.spot.getY(), -40)));
        client(160, (mc, server, player) -> shot(mc, "fen_wide"));
        EdenDemo.walk("fen_walk", 4);
        server(5, (mc, server, player) -> {
            shore(player);
        });
        client(110, (mc, server, player) -> {
        });
        server(1, (mc, server, player) -> scald(player));
        client(90, (mc, server, player) -> {
        });
        client(1, (mc, server, player) -> shot(mc, "fen_boil"));
        server(1, (mc, server, player) -> OtherSide.LOGGER.info("[fen demo] the pig in the water: {} of {}, alive {}", actor.getHealth(), actor.getMaxHealth(), actor.isAlive()));
        EdenDemo.iris(false);
        client(50, (mc, server, player) -> shot(mc, "fen_boil_plain"));
        EdenDemo.walk("fen_plain", 2);
        EdenDemo.iris(true);
        for (EdenTree kind : new EdenTree[]{EdenTree.EMBERWOOD, EdenTree.PYRE, EdenTree.STILT, EdenTree.SCION}) {
            EdenDemo.tree(kind);
        }
    }

    /** {@code steam}: only the boiling water and the vault, with the pack and without. */
    static void steam() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(10));
        EdenDemo.go(EdenLand.Kind.EMBER, 9);
        server(150, (mc, server, player) -> shore(player));
        client(5, (mc, server, player) -> shot(mc, "steam_pack"));
        for (int i = 0; i < 4; i++) {
            EdenDemo.look("steam_vault" + i, -90.0F + 27.0F + 90.0F * i, -32.0F);
        }
        server(40, (mc, server, player) -> view(player, water.getCenter().add(3.0D, 2.2D, 3.0D), water.getCenter().add(-4.0D, 0.0D, -4.0D)));
        client(5, (mc, server, player) -> shot(mc, "steam_near"));
        EdenDemo.iris(false);
        client(5, (mc, server, player) -> shot(mc, "steam_near_plain"));
        server(40, (mc, server, player) -> view(player, water.getCenter().add(9.0D, 2.6D, 7.0D), water.getCenter().add(-2.0D, 0.0D, -2.0D)));
        client(5, (mc, server, player) -> shot(mc, "steam_plain"));
        EdenDemo.iris(true);
    }

    /** One of the halls under the land, seen from its floor. */
    private static void cave(int which) {
        server(3, (mc, server, player) -> {
            ServerLevel level = player.serverLevel();
            EdenLand land = ((EdenGenerator) level.getChunkSource().getGenerator()).land();
            int found = 0;
            BlockPos best = null;
            int tall = 0;
            for (int n = 0; n < 5000; n++) {
                int x = which * 420 + n % 71 * 6;
                int z = -300 + n / 71 * 6;
                byte[] column = land.column(x, z);
                int run = 0;
                for (int y = 6; y < 70; y++) {
                    run = column[y] == EdenLand.CAVE ? run + 1 : 0;
                    if (run > tall) {
                        tall = run;
                        best = new BlockPos(x, y - run + 1, z);
                    }
                }
                found += run > 0 ? 1 : 0;
            }
            OtherSide.LOGGER.info("[fen demo] cave {} at {}, {} high", which, best, tall);
            WildsDemo.spot = best;
            player.teleportTo(level, best.getX() + 0.5D, best.getY() + 2.0D, best.getZ() + 0.5D, 0.0F, 0.0F);
        });
        land();
        server(60, (mc, server, player) -> {
            // the way one sees farthest
            ServerLevel level = player.serverLevel();
            Vec3 eye = WildsDemo.spot.getBottomCenter().add(0.0D, 2.6D, 0.0D);
            double most = 0.0D;
            Vec3 to = eye.add(1.0D, 0.0D, 0.0D);
            for (int a = 0; a < 24; a++) {
                Vec3 way = Vec3.directionFromRotation(-4.0F, a * 15.0F);
                double far = level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(way.scale(60.0D)), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getLocation().distanceTo(eye);
                if (far > most) {
                    most = far;
                    to = eye.add(way);
                }
            }
            view(player, eye, to);
        });
        client(60, (mc, server, player) -> shot(mc, "fen_cave" + which));
    }

    /** To the edge of the widest water near the spot, looking over it. */
    private static void shore(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int most = 0;
        water = WildsDemo.spot;
        for (int x = -56; x <= 56; x += 4) {
            for (int z = -56; z <= 56; z += 4) {
                BlockPos at = new BlockPos(WildsDemo.spot.getX() + x, EdenLand.SEA - 1, WildsDemo.spot.getZ() + z);
                int n = 0;
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 0, 7))) {
                    n += level.getFluidState(p).is(FluidTags.WATER) && Boiling.boils(level, p) && level.isEmptyBlock(p.above()) ? 1 : 0;
                }
                if (n > most) {
                    most = n;
                    water = at;
                }
            }
        }
        OtherSide.LOGGER.info("[fen demo] water at {}, {} of 225 blocks", water, most);
        view(player, water.getCenter().add(9.0D, 2.6D, 7.0D), water.getCenter().add(-2.0D, 0.0D, -2.0D));
    }

    private static void scald(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        actor = EntityType.PIG.create(level);
        actor.moveTo(water.getX() + 0.5D, water.getY(), water.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(actor);
    }

    // ------------------------------------------------------------------------------------------------------------------ the crocodiles

    private static CrocodileEntity croc(ServerPlayer player, boolean red, Vec3 at, float yaw, boolean still) {
        ServerLevel level = player.serverLevel();
        CrocodileEntity croc = (red ? OtherSide.CRIMSON_CROCODILE : OtherSide.CROCODILE).get().create(level);
        croc.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        croc.setYHeadRot(yaw);
        croc.setYBodyRot(yaw);
        croc.setNoAi(still);
        croc.setPersistenceRequired();
        level.addFreshEntity(croc);
        actor = croc;
        return croc;
    }

    /** From the side, a little over and before it. */
    private static void beside(ServerPlayer player, double side, double up, double fore) {
        Vec3 at = actor.position().add(0.0D, 0.5D, 0.0D);
        float a = actor.getYRot() * ((float) Math.PI / 180.0F);
        Vec3 ahead = new Vec3(-Math.sin(a), 0.0D, Math.cos(a));
        Vec3 right = new Vec3(-ahead.z, 0.0D, ahead.x);
        view(player, at.add(ahead.scale(fore)).add(right.scale(side)).add(0.0D, up, 0.0D), at);
    }

    /** An island of the fen's ground high over it, with a pool on one side. */
    private static void island(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos at = new BlockPos(WildsDemo.spot.getX(), 120, WildsDemo.spot.getZ());
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                if (x * x + z * z < 320) {
                    boolean wet = (x - 8) * (x - 8) + z * z < 42;
                    for (int y = -5; y <= 0; y++) {
                        level.setBlock(at.offset(x, y, z), (y < -3 ? EmberBlocks.STONE.get() : wet ? net.minecraft.world.level.block.Blocks.WATER : y == 0 ? EmberBlocks.TURF.get() : EmberBlocks.MUD.get()).defaultBlockState(), 2);
                    }
                }
            }
        }
        water = at.offset(8, 0, 0);
        player.teleportTo(level, at.getX() + 0.5D, 126.0D, at.getZ() + 12.5D, 180.0F, 30.0F);
    }

    static void red() {
        EdenDemo.go(EdenLand.Kind.EMBER, 5);
        server(90, (mc, server, player) -> {
            int there = player.serverLevel().getEntitiesOfClass(CrocodileEntity.class, player.getBoundingBox().inflate(160.0D)).size();
            OtherSide.LOGGER.info("[fen demo] red crocodiles that came by themselves: {}", there);
            island(player);
        });
        server(70, (mc, server, player) -> {
            croc(player, true, water.getCenter().add(-14.0D, 0.5D, 0.0D), -60.0F, true);
            beside(player, 3.4D, 1.2D, 3.2D);
        });
        client(2, (mc, server, player) -> shot(mc, "croc_red_stand"));
        server(20, (mc, server, player) -> beside(player, 4.6D, 0.8D, 0.0D));
        client(2, (mc, server, player) -> shot(mc, "croc_red_side"));
        server(28, (mc, server, player) -> {
            beside(player, 5.5D, 1.3D, 3.5D);
            ((CrocodileEntity) actor).show(CrocodileEntity.BREATH);
        });
        client(8, (mc, server, player) -> shot(mc, "croc_red_breath0"));
        client(40, (mc, server, player) -> shot(mc, "croc_red_breath1"));
        server(8, (mc, server, player) -> ((CrocodileEntity) actor).show(CrocodileEntity.BITE));
        client(20, (mc, server, player) -> shot(mc, "croc_red_bite"));
        // and as it comes for somebody on the shore
        server(20, (mc, server, player) -> {
            actor.discard();
            CrocodileEntity croc = croc(player, true, water.getCenter().add(2.0D, -0.6D, 0.0D), 90.0F, false);
            LivingEntity golem = EntityType.IRON_GOLEM.create(player.serverLevel());
            golem.moveTo(water.getX() - 10.5D, water.getY() + 1.0D, water.getZ() + 0.5D, -90.0F, 0.0F);
            player.serverLevel().addFreshEntity(golem);
            ((net.minecraft.world.entity.Mob) golem).setNoAi(true);
            croc.setTarget(golem);
            view(player, water.getCenter().add(-4.0D, 4.0D, 10.0D), water.getCenter().add(-4.0D, 0.0D, 0.0D));
        });
        for (int i = 0; i < 8; i++) {
            int n = i;
            client(18, (mc, server, player) -> {
                shot(mc, "croc_red_hunt" + n);
                OtherSide.LOGGER.info("[fen demo] hunt {}: {}", n, actor.position().subtract(water.getCenter()));
            });
        }
    }

    static void crocodiles() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(10));
        red();
        // the green one, in a swamp of the game's own
        server(5, (mc, server, player) -> {
            ServerLevel over = server.overworld();
            var swamp = over.findClosestBiome3d(b -> b.is(Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP), new BlockPos(0, 64, 0), 6400, 64, 64);
            OtherSide.LOGGER.info("[fen demo] swamp {}", swamp);
            WildsDemo.spot = WildsDemo.ground(over, swamp == null ? new BlockPos(0, 64, 0) : swamp.getFirst());
            player.teleportTo(over, WildsDemo.spot.getX(), WildsDemo.spot.getY() + 20.0D, WildsDemo.spot.getZ(), 0.0F, 40.0F);
        });
        land();
        server(200, (mc, server, player) -> {
            ServerLevel over = player.serverLevel();
            var all = over.getEntitiesOfClass(CrocodileEntity.class, player.getBoundingBox().inflate(160.0D));
            OtherSide.LOGGER.info("[fen demo] crocodiles that came by themselves: {}", all.stream().map(c -> c.blockPosition().toShortString() + (c.isInWater() ? " in water" : "")).toList());
            water = WildsDemo.spot;
            int most = 0;
            for (int x = -60; x <= 60; x += 4) {
                for (int z = -60; z <= 60; z += 4) {
                    BlockPos at = new BlockPos(WildsDemo.spot.getX() + x, over.getSeaLevel() - 1, WildsDemo.spot.getZ() + z);
                    int n = 0;
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-5, 0, -5), at.offset(5, 0, 5))) {
                        n += over.getFluidState(p).is(FluidTags.WATER) && over.isEmptyBlock(p.above()) ? 1 : 0;
                    }
                    if (n > most) {
                        most = n;
                        water = at;
                    }
                }
            }
            croc(player, false, water.getCenter().add(0.0D, -0.2D, 0.0D), 60.0F, false);
            view(player, water.getCenter().add(5.0D, 2.2D, 4.0D), water.getCenter());
        });
        client(60, (mc, server, player) -> shot(mc, "croc_swamp"));
        server(5, (mc, server, player) -> {
            LivingEntity cow = EntityType.COW.create(player.serverLevel());
            cow.moveTo(actor.getX() + 5.0D, actor.getY() + 0.4D, actor.getZ() + 1.0D, 0.0F, 0.0F);
            player.serverLevel().addFreshEntity(cow);
            ((CrocodileEntity) actor).setTarget(cow);
            view(player, actor.position().add(3.0D, 3.0D, 6.0D), actor.position().add(2.5D, 0.0D, 0.5D));
        });
        for (int i = 0; i < 6; i++) {
            int n = i;
            client(16, (mc, server, player) -> shot(mc, "croc_swamp_hunt" + n));
        }
        server(5, (mc, server, player) -> {
            BlockPos ground = WildsDemo.ground(player.serverLevel(), WildsDemo.spot);
            CrocodileEntity croc = croc(player, false, ground.getBottomCenter(), 30.0F, true);
            beside(player, 3.2D, 1.1D, 2.8D);
        });
        client(60, (mc, server, player) -> shot(mc, "croc_stand"));
        server(1, (mc, server, player) -> beside(player, 4.2D, 0.9D, 0.0D));
        client(20, (mc, server, player) -> shot(mc, "croc_side"));
        server(1, (mc, server, player) -> ((CrocodileEntity) actor).show(CrocodileEntity.BITE));
        client(6, (mc, server, player) -> shot(mc, "croc_bite"));
    }

    /** {@code dive} (1.107.0): a crocodile swims in a deep basin, goes down and comes up, seen from under water and from over it. */
    static void dive() {
        client(1, (mc, server, player) -> mc.options.renderDistance().set(8));
        EdenDemo.iris(false);
        server(40, (mc, server, player) -> {
            ServerLevel over = server.overworld();
            BlockPos base = new BlockPos(0, 200, 0);
            player.teleportTo(over, 0.5D, 212.0D, 0.5D, 0.0F, 0.0F);
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-14, -1, -10), base.offset(14, 8, 10))) {
                boolean floor = p.getY() < 200;
                boolean wall = Math.abs(p.getX()) == 14 || Math.abs(p.getZ()) == 10;
                over.setBlock(p, (floor ? net.minecraft.world.level.block.Blocks.SAND : wall ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState(), 2);
            }
            over.setDayTime(5000);
            actor = null;
        });
        for (int k = 0; k < 2; k++) {
            boolean red = k == 1;
            String name = red ? "dive_red_" : "dive_";
            server(40, (mc, server, player) -> {
                player.serverLevel().getEntitiesOfClass(CrocodileEntity.class, player.getBoundingBox().inflate(60.0D)).forEach(net.minecraft.world.entity.Entity::discard);
                croc(player, red, new Vec3(0.0D, 208.0D, 0.0D), 60.0F, false);
                follow(player, 4.5D, red ? 2.2D : -1.2D);
            });
            for (int i = 0; i < 14; i++) {
                int n = i;
                server(1, (mc, server, player) -> {
                    if (n == 3) {
                        ((CrocodileEntity) actor).diveNow();
                    }
                    follow(player, 4.5D, red && n < 5 ? 2.2D : -0.6D);
                });
                client(11, (mc, server, player) -> shot(mc, name + String.format("%02d", n) + (((CrocodileEntity) actor).isDiving() ? "d" : "")));
            }
        }
        EdenDemo.iris(true);
    }

    /** Beside the actor, a little before it. */
    private static void follow(ServerPlayer player, double far, double up) {
        double a = Math.toRadians(actor.getYRot());
        Vec3 side = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
        Vec3 eye = actor.position().add(side.scale(far)).add(0.0D, up, 0.0D);
        view(player, new Vec3(net.minecraft.util.Mth.clamp(eye.x, -13.0D, 13.0D), Math.max(eye.y, 200.6D), net.minecraft.util.Mth.clamp(eye.z, -9.0D, 9.0D)), actor.position().add(0.0D, 0.3D, 0.0D));
    }

    /** {@code deeds}: the book's chapter of achievements, nothing done, some, all. */
    static void deeds() {
        client(40, (mc, server, player) -> mc.options.renderDistance().set(6));
        server(40, (mc, server, player) -> com.marco.otherside.deeds.Deeds.all(server).forEach(a -> a.value().criteria().keySet().forEach(c -> player.getAdvancements().revoke(a, c))));
        client(110, (mc, server, player) -> {
            mc.setScreen(null);
            com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.DEEDS, 0);
            com.marco.otherside.item.AdventureBookItem.open.run();
        });
        client(5, (mc, server, player) -> shot(mc, "deeds_none"));
        server(20, (mc, server, player) -> {
            for (String name : java.util.List.of("root", "first_spell", "dune_guardian", "agent_b75", "spirit_world", "silhouette", "crimson_eden", "crocodile", "whale_rider")) {
                com.marco.otherside.deeds.Deeds.grant(player, name);
            }
            com.marco.otherside.magic.Bestiary.of(player).kill(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "dune_guardian"));
            com.marco.otherside.magic.Bestiary.of(player).kill(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "agent_b75"));
            com.marco.otherside.deeds.Deeds.remember(player);
        });
        for (int i = 0; i < 6; i++) {
            int leaf = i;
            client(110, (mc, server, player) -> {
            mc.setScreen(null);
            com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.DEEDS, leaf);
            com.marco.otherside.item.AdventureBookItem.open.run();
        });
            client(3, (mc, server, player) -> shot(mc, "deeds_some" + leaf));
        }
        server(40, (mc, server, player) -> com.marco.otherside.deeds.Deeds.ORDER.forEach(name -> com.marco.otherside.deeds.Deeds.grant(player, name)));
        client(110, (mc, server, player) -> {
            mc.setScreen(null);
            com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.DEEDS, 0);
            com.marco.otherside.item.AdventureBookItem.open.run();
        });
        client(5, (mc, server, player) -> {
            shot(mc, "deeds_all");
            mc.setScreen(null);
        });
    }
}
