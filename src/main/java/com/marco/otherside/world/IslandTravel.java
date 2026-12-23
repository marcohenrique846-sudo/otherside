package com.marco.otherside.world;

import com.marco.otherside.worldgen.castle.CastlePlan;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;

import javax.annotation.Nullable;

/**
 * 1.73.0: coming and going between the Overworld and the islands of the Star Atlas.
 * <ul>
 * <li>One who dies on an island comes back on it, where the atlas brings one (not at one's bed).</li>
 * <li>One who leaves the Overworld through the atlas comes back to the very spot they left from, looking the way they looked
 * (moved up a little if something has been built there since; to the top of that column if there is nothing left to stand
 * on).</li>
 * </ul>
 */
public final class IslandTravel {

    /** Where in the Overworld one left from (kept on the player until they are brought back there). */
    private static final String SPOT = "otherside_overworld_spot";

    private IslandTravel() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerRespawnPositionEvent event) -> {
            if (event.isFromEndFight() || !(event.getEntity() instanceof ServerPlayer player)) {
                return;
            }
            DimensionTransition back = respawn(player);
            if (back != null) {
                event.setDimensionTransition(back);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone event) -> {
            // (dying makes a new player: where they came from goes with them)
            CompoundTag old = event.getOriginal().getPersistentData();
            for (String key : new String[]{SPOT, VoidCastle.RETURN}) {
                if (old.contains(key)) {
                    event.getEntity().getPersistentData().put(key, old.getCompound(key).copy());
                }
            }
        });
    }

    /** Whether {@code place} is an island (everywhere the atlas goes but the Overworld and the Hearthlands, a whole world too). */
    public static boolean isIsland(@Nullable StarAtlas.Place place) {
        return place != null && place != StarAtlas.Place.OVERWORLD && place != StarAtlas.Place.HEARTHLANDS;
    }

    /** Where the atlas brings one on the island {@code place} (null: not an island). */
    @Nullable
    public static Vec3 arrival(@Nullable StarAtlas.Place place) {
        if (place == null) {
            return null;
        }
        return switch (place) {
            case VOID_CASTLE -> Vec3.atBottomCenterOf(CastlePlan.ARRIVAL);
            case SKY_SANCTUARY -> SkySanctuary.arrival();
            case FOUNTAIN_PLAZA -> FountainPlaza.arrival();
            case COLOSSUS_ISLE -> ColossusIsle.arrival();
            case CRYSTAL_GARDEN, STAR_OBSERVATORY -> RadiantIsles.arrival(place);
            case OVERWORLD, HEARTHLANDS -> null;
        };
    }

    /** Where {@code player}, having died where they are, comes back: on the island they died on (null: as the game says). */
    @Nullable
    public static DimensionTransition respawn(ServerPlayer player) {
        StarAtlas.Place place = StarAtlas.Place.of(player.level().dimension());
        if (!isIsland(place)) {
            return null;
        }
        ServerLevel level = player.server.getLevel(place.dimension);
        if (level == null) {
            return null;
        }
        // facing the castle, the temple, the fountain or the isle's middle
        Vec3 at = place == StarAtlas.Place.COLOSSUS_ISLE ? ColossusIsle.landing(level) : arrival(place);
        return new DimensionTransition(level, at, Vec3.ZERO, 180.0F, 0.0F, DimensionTransition.DO_NOTHING);
    }

    /** Remembers where {@code player} stands, if that is in the Overworld (they are about to leave it). */
    public static void remember(Player player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        CompoundTag spot = new CompoundTag();
        spot.putDouble("x", player.getX());
        spot.putDouble("y", player.getY());
        spot.putDouble("z", player.getZ());
        spot.putFloat("yaw", player.getYRot());
        spot.putFloat("pitch", player.getXRot());
        player.getPersistentData().put(SPOT, spot);
    }

    /** Where in the Overworld to bring someone back to: the spot (x, y, z) and where they looked (yaw, pitch). */
    public record Spot(Vec3 pos, float yaw, float pitch) {
    }

    /** The spot {@code player} left the Overworld from, or null if none is kept. */
    @Nullable
    public static Spot spot(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(SPOT)) {
            return null;
        }
        CompoundTag s = data.getCompound(SPOT);
        return new Spot(new Vec3(s.getDouble("x"), s.getDouble("y"), s.getDouble("z")), s.getFloat("yaw"), s.getFloat("pitch"));
    }

    public static void forget(Player player) {
        player.getPersistentData().remove(SPOT);
    }

    /**
     * Where to put {@code player} in {@code level} for the spot {@code at}: the spot itself when there is room there and
     * something to stand on (or they can fly), else just above it where there is room; null when nothing near will do.
     */
    @Nullable
    public static Vec3 safe(ServerLevel level, ServerPlayer player, Vec3 at) {
        level.getChunk(net.minecraft.core.BlockPos.containing(at));
        for (int up = 0; up <= 6; up++) {
            Vec3 p = up == 0 ? at : new Vec3(at.x, Math.floor(at.y) + up, at.z);
            AABB box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(p).deflate(1.0E-3D);
            if (!level.noBlockCollision(null, box)) {
                continue;
            }
            boolean held = player.getAbilities().mayfly || !level.noBlockCollision(null, box.expandTowards(0.0D, -4.0D, 0.0D));
            if (held) {
                return p;
            }
        }
        return null;
    }
}
