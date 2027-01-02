package com.marco.otherside.eden;

import com.marco.otherside.OtherSide;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** 1.104.0: the Crimson Eden, a bright world shaped like the Nether, of pale red woods and clear water. It lies inside the earth: its sky is a vault of rock far up. */
public final class CrimsonEden {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, id("crimson_eden"));
    /** Tall broad crowns over a coral turf. */
    public static final ResourceKey<Biome> FOREST = biome("blushwood_forest");
    /** Giant mushrooms with hanging veils, the bright sister of the Nether's forests. */
    public static final ResourceKey<Biome> GROVE = biome("veil_grove");
    /** Open heights in flower. */
    public static final ResourceKey<Biome> MEADOWS = biome("dawn_meadows");
    /** The seas and their shores. */
    public static final ResourceKey<Biome> SHALLOWS = biome("rosewater_shallows");
    /** 1.105.0: the red swamps, whose water boils ({@link Boiling}). */
    public static final ResourceKey<Biome> EMBER = biome("ember_fen");

    /** 1.107.0: the deep sea, with plants of its own ({@link OceanBlocks}), over which the Secret Garden floats. */
    public static final ResourceKey<Biome> OCEAN = biome("rose_ocean");

    private static final String RETURN = "otherside_eden_return";

    private CrimsonEden() {
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    private static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, id(path));
    }

    public static void register(IEventBus modEventBus) {
        EdenBlocks.register();
        Boiling.register();
        Steam.PARTICLES.register(modEventBus);
        com.marco.otherside.eden.garden.GardenVisit.register(modEventBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CrimsonEden::onSlept);
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(EdenBlocks::burn));
        var sources = DeferredRegister.create(Registries.BIOME_SOURCE, OtherSide.MODID);
        sources.register("crimson_eden", () -> EdenBiomeSource.CODEC);
        sources.register(modEventBus);
        var generators = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);
        generators.register("crimson_eden", () -> EdenGenerator.CODEC);
        generators.register(modEventBus);
        OtherSide.FEATURES.register("eden_tree", () -> new EdenTreeFeature(EdenTreeFeature.Config.CODEC));
        OtherSide.FEATURES.register("eden_growth", () -> new EdenGrowthFeature(NoneFeatureConfiguration.CODEC));
        OtherSide.FEATURES.register("eden_falls", () -> new EdenFallsFeature(NoneFeatureConfiguration.CODEC));
        OtherSide.FEATURES.register("eden_pool", () -> new EdenPoolFeature(NoneFeatureConfiguration.CODEC));
    }

    /** What the creative tab shows of it. */
    public static List<Supplier<ItemStack>> tab() {
        List<Supplier<ItemStack>> tab = EdenBlocks.tab();
        tab.add(() -> new ItemStack(com.marco.otherside.rift.Rift.ROCK.get()));
        tab.add(() -> new ItemStack(com.marco.otherside.rift.Rift.VEINED_ROCK.get()));
        return tab;
    }

    /** 1.107.0: there is night in the Eden now, and one may sleep through it: the hour is the whole world's, which only its first level can change. */
    private static void onSlept(net.neoforged.neoforge.event.level.SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL) {
            level.getServer().overworld().setDayTime(event.getNewTime());
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ coming down

    /** How far round {@link #landing} looks, in steps of this many blocks. */
    private static final int STEP = 12;
    private static final int RINGS = 16;

    /**
     * A place to come down on near {@code near} (its feet): dry and solid, with open sky over it up to the top of the world. Looked for by
     * the shape of the land first, which costs next to nothing, and then in the few chunks that look well; where there is only water or
     * crowns for 200 blocks round, a patch of turf is laid.
     */
    public static BlockPos landing(ServerLevel level, BlockPos near) {
        int loaded = 0;
        if (level.getChunkSource().getGenerator() instanceof EdenGenerator generator) {
            EdenLand land = generator.land();
            for (int ring = 0; ring <= RINGS && loaded < 10; ring++) {
                int n = Math.max(1, ring * 6);
                for (int i = 0; i < n && loaded < 10; i++) {
                    double a = Math.PI * 2.0D * i / n;
                    int x = near.getX() + (int) Math.round(Math.cos(a) * ring * STEP);
                    int z = near.getZ() + (int) Math.round(Math.sin(a) * ring * STEP);
                    int y = land.top(x, z);
                    if (y <= EdenLand.SEA + 1 || Math.abs(land.top(x + 4, z) - y) > 2 || Math.abs(land.top(x - 4, z) - y) > 2
                            || Math.abs(land.top(x, z + 4) - y) > 2 || Math.abs(land.top(x, z - 4) - y) > 2) {
                        continue;
                    }
                    loaded++;
                    BlockPos open = clearing(level, level.getChunk(x >> 4, z >> 4), x, z);
                    if (open != null) {
                        return open;
                    }
                }
            }
        }
        return lay(level, near);
    }

    /** The place nearest to {@code (x, z)} in a chunk with nothing over it nor over what is round it. */
    @Nullable
    private static BlockPos clearing(ServerLevel level, LevelChunk chunk, int x, int z) {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (int i = 1; i < 15; i++) {
            for (int j = 1; j < 15; j++) {
                int px = chunk.getPos().getMinBlockX() + i;
                int pz = chunk.getPos().getMinBlockZ() + j;
                double d = (px - x) * (double) (px - x) + (pz - z) * (double) (pz - z);
                if (d >= nearest) {
                    continue;
                }
                BlockPos feet = new BlockPos(px, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz) + 1, pz);
                if (open(level, chunk, feet)) {
                    best = feet;
                    nearest = d;
                }
            }
        }
        return best;
    }

    /** Whether {@code feet} is a good place: firm natural ground, and round it nothing higher than a step, no water, no crown. */
    private static boolean open(ServerLevel level, LevelChunk chunk, BlockPos feet) {
        BlockState ground = chunk.getBlockState(feet.below());
        if (!ground.isFaceSturdy(level, feet.below(), Direction.UP) || ground.is(BlockTags.LEAVES) || ground.is(BlockTags.LOGS) || ground.is(EdenBlocks.CAP)
                || !chunk.getFluidState(feet).isEmpty() || level.getBiome(feet).is(EMBER)) {
            return false;
        }
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                BlockPos side = feet.offset(i, 0, j);
                int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, side.getX(), side.getZ()) + 1;
                if (Math.abs(top - feet.getY()) > 1 || !chunk.getFluidState(side.atY(top - 1)).isEmpty() || !chunk.getFluidState(side.below()).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A small round patch of turf on whatever is at {@code near}, and the way down to it clear. */
    private static BlockPos lay(ServerLevel level, BlockPos near) {
        level.getChunk(near);
        int y = Math.max(EdenLand.SEA + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()));
        BlockPos feet = new BlockPos(near.getX(), Math.min(y, EdenLand.TOP + 24), near.getZ());
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-3, -3, -3), feet.offset(3, -1, 3))) {
            int dx = p.getX() - feet.getX();
            int dz = p.getZ() - feet.getZ();
            int down = feet.getY() - 1 - p.getY();
            if (dx * dx + dz * dz <= (3.4D - down) * (3.4D - down)) {
                level.setBlockAndUpdate(p, down == 0 ? EdenBlocks.TURF.get().defaultBlockState() : EdenBlocks.STONE.get().defaultBlockState());
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 48, 1))) {
            if (p.getY() < level.getMaxBuildHeight() && !level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return feet;
    }

    // ------------------------------------------------------------------------------------------------------------------ the command

    /** {@code /ots eden go|back [targets]}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("eden")
                .then(Commands.literal("go")
                        .executes(c -> go(c.getSource(), List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> go(c.getSource(), EntityArgument.getPlayers(c, "targets")))))
                .then(Commands.literal("back")
                        .executes(c -> back(List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> back(EntityArgument.getPlayers(c, "targets")))));
    }

    private static int go(CommandSourceStack source, Collection<ServerPlayer> players) {
        int n = 0;
        for (ServerPlayer p : players) {
            n += travel(p) ? 1 : 0;
        }
        if (n == 0) {
            source.sendFailure(Component.translatable("commands.otherside.eden.failed"));
        }
        return n;
    }

    /** To the Eden, near the same place of it; where one was is kept for {@code back}. */
    public static boolean travel(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(LEVEL);
        if (target == null) {
            return false;
        }
        if (player.level().dimension() != LEVEL) {
            CompoundTag back = new CompoundTag();
            back.putString("dim", player.level().dimension().location().toString());
            back.putDouble("x", player.getX());
            back.putDouble("y", player.getY());
            back.putDouble("z", player.getZ());
            player.getPersistentData().put(RETURN, back);
        }
        BlockPos feet = landing(target, player.blockPosition());
        player.changeDimension(new DimensionTransition(target, Vec3.atBottomCenterOf(feet), Vec3.ZERO, player.getYRot(), 0.0F, DimensionTransition.PLACE_PORTAL_TICKET));
        player.fallDistance = 0.0F;
        return true;
    }

    private static int back(Collection<ServerPlayer> players) {
        int n = 0;
        for (ServerPlayer player : players) {
            if (player.level().dimension() != LEVEL) {
                continue;
            }
            CompoundTag back = player.getPersistentData().getCompound(RETURN);
            ServerLevel target = back.contains("dim") ? player.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("dim")))) : null;
            Vec3 dest;
            if (target != null) {
                dest = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
            } else {
                target = player.server.overworld();
                dest = Vec3.atBottomCenterOf(target.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getSharedSpawnPos()));
            }
            player.getPersistentData().remove(RETURN);
            player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, player.getYRot(), 0.0F, DimensionTransition.PLACE_PORTAL_TICKET));
            player.fallDistance = 0.0F;
            n++;
        }
        return n;
    }
}
