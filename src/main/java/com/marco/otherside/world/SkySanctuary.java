package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import com.marco.otherside.worldgen.sanctuary.SanctuaryPlan;
import com.marco.otherside.worldgen.sanctuary.SkySanctuaryGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Sky Sanctuary (1.57.0): an island alone in the sky with the Little Angel's palace ({@link SanctuaryPlan}), reached only
 * by the Star Atlas, and only once a Celestial Key (Mit gives it) has opened its way there. Whoever walks into the round arena
 * in the middle of the palace (1.73.0) brings the angel down into it; after he is gone he comes again only a while later.
 */
public final class SkySanctuary {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sky_palace")); // (1.73.0: was sky_sanctuary; renamed so worlds that saw the old island get the palace whole)
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    static {
        GENERATORS.register("sky_sanctuary", () -> SkySanctuaryGenerator.CODEC);
    }

    /** How near the arena's middle (blocks) one must come for the angel to come down: inside it. */
    public static final double CALL_RANGE = SanctuaryPlan.ARENA_R - 0.5D;
    /** How long (ticks) after he came down before he can come again (5 minutes). */
    public static final long RESPAWN = 6000L;

    /** When the angel may next come down, per sanctuary (it is kept only while the server runs). */
    private static final Map<ServerLevel, Long> NEXT = new WeakHashMap<>();

    private SkySanctuary() {
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL && level.getGameTime() % 20 == 0) {
                tick(level);
            }
        });
    }

    public static boolean inSanctuary(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Where the Star Atlas brings one: the far end of the avenue up to the palace. */
    public static Vec3 arrival() {
        return Vec3.atBottomCenterOf(SanctuaryPlan.ARRIVAL);
    }

    /** Calls the angel down for whoever has come into the arena, if he is not there already and may come again. */
    public static void tick(ServerLevel level) {
        BlockPos hall = SanctuaryPlan.ARENA;
        ServerPlayer caller = null;
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild
                    && p.distanceToSqr(hall.getX() + 0.5D, p.getY(), hall.getZ() + 0.5D) < CALL_RANGE * CALL_RANGE
                    && p.getY() > SanctuaryPlan.ARENA.getY() - 2) {
                caller = p;
                break;
            }
        }
        if (caller == null || level.getGameTime() < NEXT.getOrDefault(level, 0L)) {
            return;
        }
        if (!level.getEntitiesOfClass(LittleAngelEntity.class, new AABB(hall).inflate(160.0D, 200.0D, 160.0D)).isEmpty()) {
            return;
        }
        callAngel(level, caller);
    }

    /** Brings the angel down into the arena, against {@code caller}. */
    public static LittleAngelEntity callAngel(ServerLevel level, ServerPlayer caller) {
        NEXT.put(level, level.getGameTime() + RESPAWN);
        caller.displayClientMessage(Component.translatable("message.otherside.sanctuary.angel").withStyle(net.minecraft.ChatFormatting.GOLD), true);
        return LittleAngelEntity.summon(level, Vec3.atBottomCenterOf(SanctuaryPlan.ANGEL), caller);
    }
}
