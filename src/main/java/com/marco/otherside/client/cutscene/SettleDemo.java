package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.hearth.village.Hanging;
import com.marco.otherside.hearth.village.Village;
import com.marco.otherside.hearth.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Development aid only (1.104.0), run by {@link WildsDemo}: {@code settle}: where one is born and how far the villages are from it; then a
 * village new made on the most uneven land of ten places, from its sides, with nothing
 * left hanging over it.
 */
final class SettleDemo {

    private SettleDemo() {
    }

    /** The heights of the land round {@code at}: how far apart. */
    private static int uneven(ServerLevel land, BlockPos at) {
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int h = land.getChunkSource().getGenerator().getBaseHeight(at.getX() + x * 28, at.getZ() + z * 28, Heightmap.Types.OCEAN_FLOOR_WG, land, land.getChunkSource().randomState());
                if (h < land.getSeaLevel()) {
                    return 0;
                }
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
        }
        return hi - lo;
    }

    static void plan() {
        WildsDemo.client(5, (mc, server, player) -> mc.options.renderDistance().set(9));
        WildsDemo.server(5, (mc, server, player) -> {
            ServerLevel land = Hearthlands.level(server);
            BlockPos hub = Hearthlands.hub(land);
            OtherSide.LOGGER.info("[settle demo] born at {}, the nearest village's site at {}", hub, Villages.firstSite(land).orElse(null));
        });
        WildsDemo.server(60, (mc, server, player) -> {
            ServerLevel land = Hearthlands.level(server);
            var source = land.getChunkSource().getGenerator().getBiomeSource();
            var sampler = land.getChunkSource().randomState().sampler();
            BlockPos best = null;
            int most = -1;
            int seen = 0;
            for (int i = 0; i < 6000 && seen < 10; i++) {
                // (each run other regions, so that the village is new)
                int rx = 40 + player.getRandom().nextInt(4000);
                int rz = 40 + player.getRandom().nextInt(4000);
                var biome = source.getNoiseBiome(rx * Villages.REGION >> 2, 20, rz * Villages.REGION >> 2, sampler);
                if (!biome.is(Hearthlands.VIOLET_BIRCH_FOREST) && !biome.is(Biomes.FOREST) && !biome.is(Biomes.MEADOW) && !biome.is(Biomes.TAIGA) && !biome.is(Biomes.JUNGLE)) {
                    continue;
                }
                BlockPos site = Villages.site(land, rx, rz).orElse(null);
                if (site == null) {
                    continue;
                }
                seen++;
                int u = uneven(land, site);
                if (u > most) {
                    most = u;
                    best = site;
                }
            }
            long t0 = System.currentTimeMillis();
            Villages.prepareNear(land, best.getX(), best.getZ());
            Village v = Villages.get(land).nearest(best, 60);
            WildsDemo.spot = v.center;
            // what somebody finds who looks for hanging things with the careful eye
            Hanging look = new Hanging(land, v, false);
            for (int x = -Village.GR; x <= Village.GR; x++) {
                for (int z = -Village.GR; z <= Village.GR; z++) {
                    look.column(v.center.getX() + x, v.center.getZ() + z);
                }
            }
            OtherSide.LOGGER.info("[settle demo] village {} at {} in {}, land {} blocks uneven, level {}, in {} ms; still hanging over it: {}", v.name, v.center,
                    land.getBiome(v.center).unwrapKey().orElse(null), most, v.level(), System.currentTimeMillis() - t0, look.taken);
            land.setDayTime(5000L);
            player.teleportTo(land, v.center.getX() + 0.5D, v.center.getY() + 50.0D, v.center.getZ() + 0.5D, 0.0F, 60.0F);
        });
        WildsDemo.land();
        double[][] views = {{78, 34, 78}, {-78, 34, 78}, {-78, 34, -78}, {78, 34, -78}, {0, 7, 30}, {-34, 5, 0}};
        for (int i = 0; i < views.length; i++) {
            double[] at = views[i];
            String shot = "settle_" + i;
            WildsDemo.server(45, (mc, server, player) -> {
                BlockPos c = WildsDemo.spot;
                WildsDemo.view(player, new Vec3(c.getX() + at[0], c.getY() + at[1], c.getZ() + at[2]), Vec3.atCenterOf(c).add(0.0D, at[1] > 20 ? 4.0D : 10.0D, 0.0D));
            });
            WildsDemo.client(3, (mc, server, player) -> WildsDemo.shot(mc, shot));
        }
    }
}
