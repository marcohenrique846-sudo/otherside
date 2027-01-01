package com.marco.otherside.hearth;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.village.Villages;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.MapCodec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;

/**
 * 1.86.0: the Hearthlands, a world much like the Overworld (its own terrain, from the wide-biome noise) with the Violet
 * Birch Forest and great villages that grow ({@link Villages}). 1.100.0: it takes the Overworld's place in new worlds
 * ({@code data/minecraft/worldgen/world_preset/normal.json}); a world made before keeps it as a world apart, reached with the
 * Radiant Atlas and by {@code /ots hearthlands go} (and {@code back}).
 */
public final class Hearthlands {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, id("hearthlands"));
    public static final ResourceKey<Biome> VIOLET_BIRCH_FOREST = ResourceKey.create(Registries.BIOME, id("violet_birch_forest"));
    public static final ResourceKey<ConfiguredFeature<?, ?>> VIOLET_BIRCH = ResourceKey.create(Registries.CONFIGURED_FEATURE, id("violet_birch"));
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, OtherSide.MODID);

    public static final DeferredRegister<MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, OtherSide.MODID);
    /** 1.87.0: the motes of magic drifting through the Violet Birch Forest (the biome's ambient particle). */
    public static final java.util.function.Supplier<net.minecraft.core.particles.SimpleParticleType> VIOLET_MOTE =
            PARTICLES.register("violet_mote", () -> new net.minecraft.core.particles.SimpleParticleType(false));
    /** 1.88.0: the soft cyan, violet and white globes of the forest's aura. */
    public static final java.util.function.Supplier<net.minecraft.core.particles.SimpleParticleType> VIOLET_AURA =
            PARTICLES.register("violet_aura", () -> new net.minecraft.core.particles.SimpleParticleType(true));

    static {
        BIOME_SOURCES.register("hearthlands", () -> HearthBiomeSource.CODEC);
        GENERATORS.register("hearthlands", () -> HearthGenerator.CODEC);
    }

    private static final String RETURN = "otherside_hearth_return";

    private Hearthlands() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    public static void register(IEventBus modEventBus) {
        BIOME_SOURCES.register(modEventBus);
        GENERATORS.register(modEventBus);
        PARTICLES.register(modEventBus);
        Villages.register();
        HearthGate.register(modEventBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Hearthlands::placeSpawn);
    }

    /**
     * 1.89.0: the Hearthlands' green a warmer, yellower green (late summer): a green turned towards gold, its blue
     * lessened. Colours that are not green (the violet forest's grass and leaves, the dry savanna) are left as they are.
     */
    public static int warm(int color) {
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        if (g <= r || g <= b) {
            return color;
        }
        float nr = r + (g - r) * 0.5F + 6.0F;
        float ng = g * 0.98F + 4.0F;
        float nb = b * 0.7F;
        return color & 0xFF000000 | Math.clamp(Math.round(nr), 0, 255) << 16 | Math.clamp(Math.round(ng), 0, 255) << 8 | Math.clamp(Math.round(nb), 0, 255);
    }

    /** Client: whether the server said its Overworld is the Hearthlands. */
    public static boolean clientReplaced;

    /** Whether {@code level} is the Hearthlands: since 1.100.0 the Overworld itself, in a world made since then. */
    public static boolean in(Level level) {
        if (level.dimension() == LEVEL) {
            return true;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        return level instanceof ServerLevel server ? server.getChunkSource() != null && server.getChunkSource().getGenerator() instanceof HearthGenerator : clientReplaced;
    }

    /** Whether {@code level} is the Hearthlands as a world apart from the Overworld (worlds made before 1.100.0). */
    public static boolean apart(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Whether the Overworld of this world is the Hearthlands. */
    public static boolean replaced(MinecraftServer server) {
        return in(server.overworld());
    }

    /** The Hearthlands of this world: its Overworld, or the world apart; null when it has neither (a flat world). */
    @Nullable
    public static ServerLevel level(MinecraftServer server) {
        return replaced(server) ? server.overworld() : server.getLevel(LEVEL);
    }

    /** {@code /ots hearthlands go|back [targets]}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("hearthlands")
                .then(Commands.literal("go")
                        .executes(c -> go(c.getSource(), List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> go(c.getSource(), EntityArgument.getPlayers(c, "targets")))))
                .then(Commands.literal("back")
                        .executes(c -> back(c.getSource(), List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> back(c.getSource(), EntityArgument.getPlayers(c, "targets")))));
    }

    private static int go(CommandSourceStack source, Collection<ServerPlayer> players) {
        int n = 0;
        for (ServerPlayer p : players) {
            if (travel(p)) {
                n++;
            }
        }
        if (n == 0) {
            source.sendFailure(Component.translatable("commands.otherside.hearthlands.failed"));
        }
        return n;
    }

    private static int back(CommandSourceStack source, Collection<ServerPlayer> players) {
        int n = 0;
        for (ServerPlayer p : players) {
            if (in(p.level())) {
                home(p);
                n++;
            }
        }
        return n;
    }

    /** To where one is born in the Hearthlands ({@link #arrival}); where one was is kept for {@link #home}. */
    public static boolean travel(ServerPlayer player) {
        ServerLevel target = level(player.server);
        if (target == null) {
            return false;
        }
        if (!in(player.level())) {
            CompoundTag back = new CompoundTag();
            back.putString("dim", player.level().dimension().location().toString());
            back.putDouble("x", player.getX());
            back.putDouble("y", player.getY());
            back.putDouble("z", player.getZ());
            back.putFloat("yaw", player.getYRot());
            player.getPersistentData().put(RETURN, back);
        }
        Vec3 dest = arrival(target);
        ServerLevel from = player.serverLevel();
        from.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.4D, 0.9D, 0.4D, 0.0D);
        player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, 180.0F, 5.0F,
                DimensionTransition.PLACE_PORTAL_TICKET.then(entity -> {
                    if (entity.level() instanceof ServerLevel arrived) {
                        arrived.sendParticles(ParticleTypes.CHERRY_LEAVES, dest.x, dest.y + 2.0D, dest.z, 60, 1.5D, 1.0D, 1.5D, 0.0D);
                        arrived.playSound(null, dest.x, dest.y, dest.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.8F);
                    }
                })));
        player.fallDistance = 0.0F;
        return true;
    }

    /** How near a village's middle one is never set down (its buildings and streets). */
    private static final int CLEAR_OF_VILLAGE = 70;

    /**
     * 1.104.0: where one is born in the Hearthlands: the world's spawn or, where they are a world apart, a place of their own, found
     * once and kept: by the village one used to arrive at if it stands, else on open land. No village is founded near it
     * ({@link Villages#SPAWN_CLEAR}).
     */
    public static BlockPos hub(ServerLevel level) {
        if (!apart(level)) {
            return level.getSharedSpawnPos();
        }
        Villages data = Villages.get(level);
        if (data.arrival == null) {
            data.arrival = Villages.oldFirst(level).map(v -> land(level, v.center.getX(), v.center.getZ() + 74, v.center)).orElseGet(() -> openLand(level));
            data.setDirty();
        }
        return data.arrival;
    }

    /** Where one arrives, or is born again: on dry land at the {@link #hub}, clear of the houses if a village of old stands by it. */
    public static Vec3 arrival(ServerLevel level) {
        BlockPos hub = hub(level);
        var village = Villages.get(level).nearest(hub, 150);
        return Vec3.atBottomCenterOf(land(level, hub.getX(), hub.getZ(), village == null ? null : village.center));
    }

    /** Good ground to begin a world on, the nearest to its middle: a mild land, no slope to speak of, away from the water. */
    private static BlockPos openLand(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        // (neither snow nor desert, when there is milder land within two kilometres)
        for (int ring = 0, far = 0; ring <= 90; ring++) {
            if (ring == 32 && far == 0) {
                ring = 0;
                far = 1;
            }
            int n = Math.max(1, ring * 6);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2.0D * i / n;
                int x = (int) Math.round(Math.cos(a) * ring * 64.0D);
                int z = (int) Math.round(Math.sin(a) * ring * 64.0D);
                float warmth = generator.getBiomeSource().getNoiseBiome(x >> 2, 64 >> 2, z >> 2, random.sampler()).value().getBaseTemperature();
                if (!Villages.good(level, x, z) || far == 0 && (warmth < 0.3F || warmth > 1.3F)) {
                    continue;
                }
                int lo = Integer.MAX_VALUE;
                int hi = Integer.MIN_VALUE;
                for (int k = 0; k < 5; k++) {
                    int h = generator.getBaseHeight(x + (k == 1 ? 20 : k == 2 ? -20 : 0), z + (k == 3 ? 20 : k == 4 ? -20 : 0), Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                    lo = Math.min(lo, h);
                    hi = Math.max(hi, h);
                }
                if (lo > level.getSeaLevel() && hi - lo <= 9) {
                    return land(level, x, z, null);
                }
            }
        }
        return land(level, 0, 0, null);
    }

    /** A new world whose Overworld is the Hearthlands begins on open land, with no village in sight (1.104.0). */
    private static void placeSpawn(net.neoforged.neoforge.event.level.LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && in(level)) {
            event.getSettings().setSpawn(openLand(level), 180.0F);
            event.setCanceled(true);
        }
    }

    /**
     * 1.96.0: the nearest dry land to {@code (x, z)}, clear of the village at {@code site}: looked for in widening rings, by
     * the terrain's noise first (cheap), then by the blocks that are there. With nothing but water for 400 blocks round, a
     * patch of turf is laid on it.
     */
    public static BlockPos land(ServerLevel level, int x, int z, BlockPos site) {
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int looked = 0;
        for (int ring = 0; ring <= 33 && looked < 60; ring++) {
            int n = Math.max(1, ring * 6);
            for (int i = 0; i < n && looked < 60; i++) {
                double a = Math.PI * (0.5D + 2.0D * i / n);
                int px = x + (int) Math.round(Math.cos(a) * ring * 12.0D);
                int pz = z + (int) Math.round(Math.sin(a) * ring * 12.0D);
                if (site != null && site.distToCenterSqr(px, site.getY(), pz) < CLEAR_OF_VILLAGE * CLEAR_OF_VILLAGE) {
                    continue;
                }
                int floor = generator.getBaseHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                if (floor <= level.getSeaLevel() || generator.getBaseHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, level, random) != floor) {
                    continue;
                }
                looked++;
                level.getChunk(px >> 4, pz >> 4);
                // (the ground, not the bough of a tree over it)
                BlockPos feet = new BlockPos(px, com.marco.otherside.hearth.village.Village.groundY(level, px, pz) + 1, pz);
                if (dry(level, feet)) {
                    return feet;
                }
            }
        }
        BlockPos feet = new BlockPos(x, level.getSeaLevel() + 1, z);
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
            level.setBlockAndUpdate(p, (p.getY() < feet.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState());
        }
        return feet;
    }

    /** Whether one can stand with one's feet at {@code feet}: firm ground, room, and no water or lava there or next to it. */
    public static boolean dry(ServerLevel level, BlockPos feet) {
        if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) {
            return false;
        }
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))) {
            if (!level.getFluidState(p).isEmpty()) {
                return false;
            }
        }
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    /** Dying makes a new player: where they came from goes with them. */
    static void keepReturn(Player from, Player to) {
        if (from.getPersistentData().contains(RETURN)) {
            to.getPersistentData().put(RETURN, from.getPersistentData().getCompound(RETURN).copy());
        }
    }

    /** Back to where one came from (the Overworld's spawn when that is not known). */
    public static void home(ServerPlayer player) {
        CompoundTag back = player.getPersistentData().getCompound(RETURN);
        ServerLevel target = null;
        if (back.contains("dim")) {
            target = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("dim"))));
        }
        Vec3 dest;
        float yaw = player.getYRot();
        if (target != null && back.contains("x")) {
            dest = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
            yaw = back.getFloat("yaw");
        } else {
            target = player.server.overworld();
            dest = Vec3.atBottomCenterOf(target.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getSharedSpawnPos()));
        }
        player.getPersistentData().remove(RETURN);
        player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, yaw, 0.0F, DimensionTransition.PLACE_PORTAL_TICKET));
        player.fallDistance = 0.0F;
    }
}
