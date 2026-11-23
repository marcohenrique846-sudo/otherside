package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.VoidKnightEntity;
import com.marco.otherside.worldgen.castle.CastlePlan;
import com.marco.otherside.worldgen.castle.VoidCastleGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Void Knights' watch (1.48.0): every few seconds, round each player in the Void Castle, a knight steps into one of the rooms
 * near them (not the one they stand in, never the arena), as long as only a few are about already.
 */
public final class VoidKnights {

    public static final int EVERY = 100;
    /** Knights about a player before no more come. */
    public static final int NEAR_CAP = 5;
    public static final int LEVEL_CAP = 40;
    public static final double MIN_DIST = 14.0D;
    public static final double MAX_DIST = 44.0D;

    private VoidKnights() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VoidKnights::onLevelTick);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !VoidCastle.inCastle(level) || level.getGameTime() % EVERY != 0
                || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        CastlePlan plan = VoidCastleGenerator.plan(level.getChunkSource().randomState());
        int total = level.getEntities(OtherSide.VOID_KNIGHT.get(), e -> e.isAlive()).size();
        for (ServerPlayer p : level.players()) {
            if (total >= LEVEL_CAP) {
                return;
            }
            if (p.isSpectator() || p.isCreative()) {
                continue;
            }
            if (level.getEntitiesOfClass(VoidKnightEntity.class, p.getBoundingBox().inflate(48.0D, 24.0D, 48.0D)).size() >= NEAR_CAP) {
                continue;
            }
            if (spawnNear(level, plan, p.blockPosition(), level.random) != null) {
                total++;
            }
        }
    }

    /** Where in the castle a knight could step out near {@code at}: a room's floor, clear, not the arena; or null. */
    @Nullable
    public static BlockPos placeNear(ServerLevel level, CastlePlan plan, BlockPos at, RandomSource random) {
        List<CastlePlan.Room> rooms = plan.rooms();
        for (int tries = 0; tries < 40; tries++) {
            CastlePlan.Room rm = rooms.get(random.nextInt(rooms.size()));
            if (rm.kind() == CastlePlan.Kind.ARENA || rm.kind() == CastlePlan.Kind.NARROW) {
                continue;
            }
            int x = rm.x0() + random.nextInt(rm.x1() - rm.x0() + 1);
            int z = rm.z0() + random.nextInt(rm.z1() - rm.z0() + 1);
            int y = rm.floorY() + 1;
            double dx = x + 0.5D - at.getX();
            double dz = z + 0.5D - at.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < MIN_DIST || d > MAX_DIST || Math.abs(y - at.getY()) > 14 || rm.inside(at.getX(), at.getZ()) && Math.abs(y - at.getY()) < 4) {
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isLoaded(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                    || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    || !level.noCollision(new AABB(pos).inflate(0.2D, 0.0D, 0.2D).expandTowards(0.0D, 1.0D, 0.0D))) {
                continue;
            }
            return pos;
        }
        return null;
    }

    @Nullable
    public static VoidKnightEntity spawnNear(ServerLevel level, CastlePlan plan, BlockPos at, RandomSource random) {
        BlockPos pos = placeNear(level, plan, at, random);
        if (pos == null) {
            return null;
        }
        VoidKnightEntity knight = OtherSide.VOID_KNIGHT.get().create(level);
        if (knight == null) {
            return null;
        }
        knight.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        knight.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        level.addFreshEntity(knight);
        return knight;
    }
}
