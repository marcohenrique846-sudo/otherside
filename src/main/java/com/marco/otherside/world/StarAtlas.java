package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.worldgen.castle.CastlePlan;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import javax.annotation.Nullable;

/**
 * The Star Atlas (1.49.0): used, it opens a galaxy in 3D where the worlds one can go to shine as planets among the stars;
 * picking one takes its holder there. The Void Castle is reached only this way (the Void Key now only opens the Void Seal).
 */
public final class StarAtlas {

    /** How long the atlas rests after a journey (ticks). */
    public static final int COOLDOWN = 100;

    /** Client: opens the atlas's galaxy (set by the client setup). */
    public static Runnable clientOpen = () -> {
    };

    /**
     * The places in the galaxy: their world, where they shine (x, y, z in the galaxy's own units, its middle at 0) and how big,
     * and their colour.
     */
    public enum Place {
        OVERWORLD(Level.OVERWORLD, 64.0F, 3.0F, 38.0F, 9.0F, 0x4FA3FF),
        SPIRIT(SpiritDimension.SPIRIT, 86.0F, 10.0F, 60.0F, 7.0F, 0x5FF5E8),
        NETHER(Level.NETHER, -78.0F, -6.0F, 58.0F, 8.0F, 0xFF5A2A),
        END(Level.END, 28.0F, 12.0F, -118.0F, 7.5F, 0xE6DDA0),
        VOID_CASTLE(VoidCastle.LEVEL, -126.0F, 16.0F, -46.0F, 10.0F, 0x9A6BFF);

        public final ResourceKey<Level> dimension;
        public final float x;
        public final float y;
        public final float z;
        public final float size;
        public final int color;

        Place(ResourceKey<Level> dimension, float x, float y, float z, float size, int color) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.color = color;
        }

        public String key() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }

        /** The place {@code dimension} is, or null if the atlas does not know it. */
        @Nullable
        public static Place of(ResourceKey<Level> dimension) {
            for (Place p : values()) {
                if (p.dimension == dimension) {
                    return p;
                }
            }
            return null;
        }
    }

    private StarAtlas() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("1").playToServer(Travel.TYPE, Travel.CODEC, StarAtlas::handle));
    }

    private static void handle(Travel p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || p.place < 0 || p.place >= Place.values().length) {
            return;
        }
        boolean holding = player.getItemInHand(InteractionHand.MAIN_HAND).is(OtherSide.STAR_ATLAS.get())
                || player.getItemInHand(InteractionHand.OFF_HAND).is(OtherSide.STAR_ATLAS.get());
        if (!holding || player.getCooldowns().isOnCooldown(OtherSide.STAR_ATLAS.get()) || player.isPassenger() || player.isVehicle()) {
            return;
        }
        Place place = Place.values()[p.place];
        if (travel(player, place)) {
            player.getCooldowns().addCooldown(OtherSide.STAR_ATLAS.get(), COOLDOWN);
            player.displayClientMessage(Component.translatable("atlas.otherside.place." + place.key()).withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** Takes {@code player} to {@code place}. False where it cannot be done (already there, or the world does not exist). */
    public static boolean travel(ServerPlayer player, Place place) {
        ResourceKey<Level> here = player.level().dimension();
        if (place.dimension == here) {
            return false;
        }
        if (place == Place.VOID_CASTLE) {
            // to the spawn on the lowland, in a beam of blue light; the castle keeps where one came from
            return VoidCastle.travel(player);
        }
        if (VoidCastle.inCastle(player.level())) {
            if (place.dimension == VoidCastle.returnDimension(player)) {
                return VoidCastle.travel(player);
            }
            VoidCastle.forgetReturn(player);
        }
        ServerLevel target = player.server.getLevel(place.dimension);
        if (target == null) {
            return false;
        }
        Vec3 dest = switch (place) {
            case OVERWORLD -> here == SpiritDimension.SPIRIT ? SpiritDimension.arrival(target, player.position()) : home(player, target);
            case SPIRIT -> here == Level.OVERWORLD ? SpiritDimension.arrival(target, player.position())
                    : ground(target, player.server.overworld().getSharedSpawnPos());
            case NETHER -> nether(target, here == Level.OVERWORLD ? BlockPos.containing(player.getX() / 8.0D, 64, player.getZ() / 8.0D) : BlockPos.ZERO);
            case END -> {
                EndPlatformFeature.createEndPlatform(target, ServerLevel.END_SPAWN_POINT.below(), true);
                yield Vec3.atBottomCenterOf(ServerLevel.END_SPAWN_POINT);
            }
            default -> null;
        };
        if (dest == null) {
            return false;
        }
        ServerLevel from = player.serverLevel();
        from.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.3D, 0.9D, 0.3D, 0.08D);
        from.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
        Vec3 at = dest;
        player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, player.getYRot(), player.getXRot(),
                DimensionTransition.PLACE_PORTAL_TICKET.then(entity -> {
                    if (entity.level() instanceof ServerLevel arrived) {
                        arrived.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0D, at.z, 50, 0.4D, 1.0D, 0.4D, 0.06D);
                        arrived.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.3D, at.z, 40, 0.6D, 0.2D, 0.6D, 0.05D);
                        arrived.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
                    }
                })));
        player.fallDistance = 0.0F;
        return true;
    }

    /** Home in the Overworld: one's bed (or anchor) when it is there, else the world's spawn. */
    private static Vec3 home(ServerPlayer player, ServerLevel overworld) {
        BlockPos bed = player.getRespawnPosition();
        if (bed != null && player.getRespawnDimension() == Level.OVERWORLD) {
            return SpiritDimension.arrival(overworld, Vec3.atBottomCenterOf(bed.above()));
        }
        return ground(overworld, overworld.getSharedSpawnPos());
    }

    /** The top of the ground at {@code pos}'s column. */
    private static Vec3 ground(ServerLevel level, BlockPos pos) {
        level.getChunk(pos);
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        if (top.getY() <= level.getMinBuildHeight()) {
            return SpiritDimension.arrival(level, new Vec3(pos.getX() + 0.5D, 80.0D, pos.getZ() + 0.5D));
        }
        return Vec3.atBottomCenterOf(top);
    }

    /**
     * A safe place in the Nether near {@code near}: ground with two blocks of air over it, out of lava and fire; failing that,
     * a little platform of obsidian in the open.
     */
    public static Vec3 nether(ServerLevel level, BlockPos near) {
        for (int r = 0; r <= 24; r += 3) {
            for (int dx = -r; dx <= r; dx += 3) {
                for (int dz = -r; dz <= r; dz += 3) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int x = near.getX() + dx;
                    int z = near.getZ() + dz;
                    level.getChunk(new BlockPos(x, 64, z));
                    for (int y = 100; y >= 32; y--) {
                        BlockPos feet = new BlockPos(x, y, z);
                        if (safe(level, feet)) {
                            return Vec3.atBottomCenterOf(feet);
                        }
                    }
                }
            }
        }
        BlockPos at = new BlockPos(near.getX(), 70, near.getZ());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(at.offset(dx, -1, dz), Blocks.OBSIDIAN.defaultBlockState());
                for (int dy = 0; dy < 3; dy++) {
                    level.setBlockAndUpdate(at.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        return Vec3.atBottomCenterOf(at);
    }

    private static boolean safe(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        var ground = level.getBlockState(below);
        return ground.isFaceSturdy(level, below, net.minecraft.core.Direction.UP) && !ground.is(Blocks.MAGMA_BLOCK)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getFluidState(feet).isEmpty() && level.getFluidState(feet.above()).isEmpty()
                && !level.getBlockState(feet).is(Blocks.FIRE) && !level.getBlockState(feet).is(Blocks.SOUL_FIRE);
    }

    /** Where the spawn of the Void Castle is (where the atlas brings one). */
    public static BlockPos castleSpawn() {
        return CastlePlan.ARRIVAL;
    }

    /** Client to server: go to the place of this index. */
    public record Travel(int place) implements CustomPacketPayload {
        public static final Type<Travel> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "star_atlas_travel"));
        public static final StreamCodec<FriendlyByteBuf, Travel> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeVarInt(p.place), buf -> new Travel(buf.readVarInt()));

        @Override
        public Type<Travel> type() {
            return TYPE;
        }
    }
}
