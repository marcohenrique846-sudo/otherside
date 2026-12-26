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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collection;
import java.util.List;

/**
 * 1.86.0: the Hearthlands, a world much like the Overworld (its own terrain, from the wide-biome noise) with the Violet
 * Birch Forest and great villages that grow ({@link Villages}). For now it is reached only by command:
 * {@code /ots hearthlands go} (and {@code back}).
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

    public static boolean in(Level level) {
        return level.dimension() == LEVEL;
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

    /** To the Hearthlands, south of the first village and facing it; where one was is kept for {@link #home}. */
    public static boolean travel(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(LEVEL);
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
        BlockPos site = Villages.site(target, 0, 0).orElse(BlockPos.ZERO);
        // the first village stands, at its age, before the player sees it
        Villages.prepareNear(target, site.getX(), site.getZ());
        BlockPos spot = new BlockPos(site.getX(), 0, site.getZ() + 74);
        target.getChunk(spot.getX() >> 4, spot.getZ() >> 4);
        // (the ground, not the bough of a tree over it)
        BlockPos top = spot.atY(com.marco.otherside.hearth.village.Village.groundY(target, spot.getX(), spot.getZ()) + 1);
        Vec3 dest = Vec3.atBottomCenterOf(top);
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
