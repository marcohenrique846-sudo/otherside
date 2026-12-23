package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.MitEntity;
import com.marco.otherside.entity.MitOlderEntity;
import com.marco.otherside.entity.PlazaMerchantEntity;
import com.marco.otherside.worldgen.plaza.PlazaGenerator;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * The Fountain Plaza (1.68.0): an island in the sky with a market square round a giant fountain ({@link PlazaPlan}), reached by
 * the Star Atlas (always open). Its shopkeepers keep the stalls and Mit waits by the fountain: whenever someone is there, any
 * of them missing is brought back to their place (and any one too many sent away).
 */
public final class FountainPlaza {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "fountain_grotto")); // (renamed when the island changes, so worlds that saw it get it whole: 1.69.0 fountain_island, 1.72.0 fountain_castle, 1.73.0 fountain_keep, 1.76.0 fountain_lake, 1.77.0 fountain_arcana, 1.83.0 fountain_neon, 1.84.0 fountain_metro, 1.85.0 fountain_cyber, 1.91.0 fountain_grotto)
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    static {
        GENERATORS.register("fountain_plaza", () -> PlazaGenerator.CODEC);
    }

    private FountainPlaza() {
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL && level.getGameTime() % 40 == 0
                    && !level.players().isEmpty()) {
                tick(level);
            }
        });
        // 1.69.0: the plaza is kept as it is: no block is broken there (not even in creative) and explosions break nothing,
        // and Mit and the shopkeepers cannot be struck
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) -> {
            if (event.getLevel() instanceof Level level && inPlaza(level)) {
                event.setCanceled(true);
            }
        });
        // 1.71.0: nor is any block placed there (not even in creative), nor any liquid poured out of a bucket
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event) -> {
            if (event.getLevel() instanceof Level level && inPlaza(level)) {
                event.setCanceled(true);
                // 1.74.0: the game puts the block's count back, but the player's client had already taken one: send it again
                if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && player.connection != null) {
                    player.containerMenu.sendAllDataToRemote();
                }
            }
        });
        // 1.74.0: better still, a block in hand is not used on a block there at all (on both sides, so nothing is even
        // predicted); the block clicked still answers (doors, chests)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) -> {
            if (inPlaza(event.getLevel()) && places(event.getItemStack())) {
                event.setUseItem(net.neoforged.neoforge.common.util.TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) -> {
            if (inPlaza(event.getLevel()) && pours(event.getItemStack())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) -> {
            if (inPlaza(event.getLevel()) && pours(event.getItemStack())) {
                event.setCanceled(true);
            }
        });
        // 1.72.0: no ender pearl there (thrown nor landing), and nobody flies but in creative (magic.Grounding.noFlight)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) -> {
            if (inPlaza(event.getLevel()) && event.getItemStack().is(net.minecraft.world.item.Items.ENDER_PEARL)) {
                event.setCanceled(true);
            }
        });
        // its rain is its own and never stormy (world.PlazaRain): no lightning strikes it when the Overworld thunders
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.LightningBolt && inPlaza(event.getLevel())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderPearl event) -> {
            if (inPlaza(event.getEntity().level())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) -> {
            if (inPlaza(event.getLevel())) {
                event.getAffectedBlocks().clear();
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) -> {
            if (isProtected(event.getTarget())) {
                event.setCanceled(true);
            }
        });
    }

    /** Mit and the plaza's shopkeepers: nobody can strike them (only /kill takes them away). */
    public static boolean isProtected(net.minecraft.world.entity.Entity entity) {
        return entity instanceof MitEntity || entity instanceof PlazaMerchantEntity;
    }

    /** Whether {@code stack} is a block one would set down. */
    public static boolean places(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem;
    }

    /** Whether {@code stack} would pour something out (a bucket of water, lava, powder snow, a fish...). */
    public static boolean pours(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.BucketItem bucket && bucket.content != net.minecraft.world.level.material.Fluids.EMPTY
                || stack.getItem() instanceof net.minecraft.world.item.SolidBucketItem;
    }

    /** 1.71.0: Mit's light: a light block where she floats (and one above), so she lights the stones round her. */
    public static final int MIT_LIGHT = 11;

    public static void lightMit(ServerLevel level) {
        lightAt(level, PlazaPlan.MIT);
    }

    /** Puts Mit's light at {@code at} and the block above it, where they are air. */
    public static void lightAt(Level level, BlockPos at) {
        for (BlockPos pos : new BlockPos[]{at, at.above()}) {
            net.minecraft.world.level.block.state.BlockState here = level.getBlockState(pos);
            if (here.isAir()) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LightBlock.LEVEL, MIT_LIGHT), 3);
            }
        }
    }

    public static boolean inPlaza(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Where the Star Atlas brings one: the end of the path, facing the fountain. */
    public static Vec3 arrival() {
        return Vec3.atBottomCenterOf(PlazaPlan.ARRIVAL);
    }

    /** Where Mit stands. */
    public static Vec3 mitHome() {
        return Vec3.atBottomCenterOf(PlazaPlan.MIT);
    }

    /** Puts back whoever is missing (once their chunk's creatures are loaded, so as not to make a second one). */
    public static void tick(ServerLevel level) {
        populate(level);
        populateCity(level);
        populateNook(level);
    }

    /** Where the older Mit stands: on the dial of her grotto ({@link com.marco.otherside.worldgen.plaza.PlazaNook}). */
    public static Vec3 olderMitHome() {
        return Vec3.atBottomCenterOf(com.marco.otherside.worldgen.plaza.PlazaNook.MIT);
    }

    /** 1.91.0: puts the older Mit in her grotto if she is not there. */
    public static void populateNook(ServerLevel level) {
        BlockPos pos = com.marco.otherside.worldgen.plaza.PlazaNook.MIT;
        if (!loaded(level, pos)) {
            return;
        }
        List<MitOlderEntity> here = level.getEntitiesOfClass(MitOlderEntity.class, new AABB(pos).inflate(32.0D));
        Vec3 at = olderMitHome();
        if (here.isEmpty()) {
            MitOlderEntity mit = OtherSide.MIT_OLDER.get().create(level);
            if (mit != null) {
                mit.settle(at);
                level.addFreshEntity(mit);
            }
            return;
        }
        for (int i = 1; i < here.size(); i++) {
            here.get(i).discard();
        }
        here.get(0).setHome(at);
    }

    /** Puts Mit and the shopkeepers where they belong if they are not there. Kept public for the tests and the demo. */
    public static void populate(ServerLevel level) {
        BlockPos mitPos = PlazaPlan.MIT;
        if (loaded(level, mitPos)) {
            lightMit(level);
            List<MitEntity> mits = level.getEntitiesOfClass(MitEntity.class, new AABB(mitPos).inflate(64.0D),
                    m -> !(m instanceof MitOlderEntity));
            if (mits.isEmpty()) {
                MitEntity mit = OtherSide.MIT.get().create(level);
                if (mit != null) {
                    Vec3 at = mitHome();
                    mit.moveTo(at.x, at.y, at.z, 0.0F, 0.0F); // facing the path (south)
                    mit.setYHeadRot(0.0F);
                    mit.setYBodyRot(0.0F);
                    mit.setHome(at);
                    mit.finalizeSpawn(level, level.getCurrentDifficultyAt(mitPos), MobSpawnType.STRUCTURE, null);
                    level.addFreshEntity(mit);
                }
            } else {
                for (int i = 1; i < mits.size(); i++) {
                    mits.get(i).discard();
                }
                mits.get(0).setHome(mitHome());
            }
        }
        for (PlazaPlan.Stall stall : PlazaPlan.STALLS) {
            BlockPos pos = stall.keeper();
            if (!loaded(level, pos)) {
                continue;
            }
            Vec3 at = Vec3.atBottomCenterOf(pos);
            List<PlazaMerchantEntity> here = level.getEntitiesOfClass(PlazaMerchantEntity.class, new AABB(pos).inflate(64.0D),
                    m -> m.shop() == stall.shop());
            if (here.isEmpty()) {
                PlazaMerchantEntity m = OtherSide.PLAZA_MERCHANT.get().create(level);
                if (m != null) {
                    float yaw = (float) Math.toDegrees(Math.atan2(stall.dx(), -stall.dz())); // facing the fountain
                    m.moveTo(at.x, at.y, at.z, yaw, 0.0F);
                    m.setYHeadRot(yaw);
                    m.setYBodyRot(yaw);
                    m.setShop(stall.shop());
                    m.setHome(at);
                    level.addFreshEntity(m);
                }
            } else {
                for (int i = 1; i < here.size(); i++) {
                    here.get(i).discard();
                }
                here.get(0).setHome(at);
            }
        }
    }

    /** 1.83.0: the city's keepers, put back where they belong. */
    public static void populateCity(ServerLevel level) {
        for (var stall : com.marco.otherside.worldgen.plaza.PlazaCity.STALLS) {
            BlockPos pos = stall.keeper();
            if (!loaded(level, pos)) {
                continue;
            }
            Vec3 at = Vec3.atBottomCenterOf(pos);
            List<PlazaMerchantEntity> here = level.getEntitiesOfClass(PlazaMerchantEntity.class, new AABB(pos).inflate(12.0D),
                    m -> m.shop() == stall.shop());
            if (here.isEmpty()) {
                PlazaMerchantEntity m = OtherSide.PLAZA_MERCHANT.get().create(level);
                if (m != null) {
                    m.moveTo(at.x, at.y, at.z, stall.yaw(), 0.0F);
                    m.setYHeadRot(stall.yaw());
                    m.setYBodyRot(stall.yaw());
                    m.setShop(stall.shop());
                    m.setHome(at);
                    level.addFreshEntity(m);
                }
            } else {
                for (int i = 1; i < here.size(); i++) {
                    here.get(i).discard();
                }
                here.get(0).setHome(at);
            }
        }
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.areEntitiesLoaded(ChunkPos.asLong(pos));
    }
}
