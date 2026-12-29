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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import javax.annotation.Nullable;

/**
 * The Star Atlas (1.49.0): used, it opens a galaxy in 3D where the worlds one can go to shine as planets among the stars;
 * picking one takes its holder there. The Void Castle is reached only this way (the Void Key now only opens the Void Seal).
 * Since 1.52.0 it knows only the Overworld and the Void Castle: the Nether, the End and the Spirit Dimension are reached the
 * old ways (portals, the Soul Force). 1.57.0 added the Sky Sanctuary (sealed: a Celestial Key opens it); 1.68.0 the Fountain
 * Plaza (open), and sealed the Void Castle (an Astral Key, from Mit, opens it).
 * <p>1.91.0: the older Mit ({@link OlderMitQuest}) can make it the Radiant Atlas, whose {@link Place#radiant} worlds only show
 * and open to one who carries it.
 */
public final class StarAtlas {

    /** How long the atlas rests after a journey (ticks). */
    public static final int COOLDOWN = 100;

    /** Client: opens the atlas's galaxy (set by the client setup). */
    public static Runnable clientOpen = () -> {
    };
    /** Client: the places the player has opened (bits by ordinal), as the server last said. */
    public static int clientOpened = 0b11001;
    /** Client: called when the server says a place has just been opened (for the atlas's unseal animation). */
    public static java.util.function.IntConsumer clientUnsealed = i -> {
    };

    /** Where the places one has opened are kept on the player. */
    private static final String OPENED = "otherside_atlas_opened";

    /**
     * The places in the galaxy: their world, where they shine (x, y, z in the galaxy's own units, its middle at 0) and how big,
     * and their colour.
     */
    public enum Place {
        OVERWORLD(Level.OVERWORLD, 64.0F, 3.0F, 38.0F, 9.0F, 0x4FA3FF, null),
        /** 1.68.0: sealed until an Astral Key (Mit gives it) opens it. */
        VOID_CASTLE(VoidCastle.LEVEL, -126.0F, 16.0F, -46.0F, 10.0F, 0x9A6BFF, () -> OtherSide.ASTRAL_KEY.get()),
        /** 1.57.0: sealed until a Celestial Key opens it (since 1.68.0 Mit gives it, once The Silhouette is beaten). */
        SKY_SANCTUARY(SkySanctuary.LEVEL, 112.0F, -12.0F, -128.0F, 12.0F, 0xFFD46B, () -> OtherSide.CELESTIAL_KEY.get()),
        /** 1.68.0: the market square round the giant fountain, where Mit waits; always open. */
        FOUNTAIN_PLAZA(FountainPlaza.LEVEL, -34.0F, -22.0F, 104.0F, 9.0F, 0x5FE0C8, null),
        /** 1.78.0: the great grey isle the colossus walks; always open. */
        COLOSSUS_ISLE(ColossusIsle.LEVEL, -118.0F, -26.0F, 88.0F, 13.0F, 0xA9BDB0, null),
        /** 1.91.0: the worlds on the leaves the older Mit had hidden: only with the Radiant Atlas. */
        HEARTHLANDS(com.marco.otherside.hearth.Hearthlands.LEVEL, 150.0F, 6.0F, 62.0F, 11.0F, 0xC79BFF),
        CRYSTAL_GARDEN(RadiantIsles.CRYSTAL_GARDEN, -10.0F, 22.0F, -112.0F, 10.0F, 0xFF9BE0),
        STAR_OBSERVATORY(RadiantIsles.STAR_OBSERVATORY, 40.0F, -8.0F, 152.0F, 10.0F, 0x7FD8FF);

        public final ResourceKey<Level> dimension;
        public final float x;
        public final float y;
        public final float z;
        public final float size;
        public final int color;
        /** Sealed until the player opens it with its key. */
        public final boolean sealed;
        /** 1.91.0: open only to one who carries the Radiant Atlas. */
        public final boolean radiant;
        @Nullable
        private final java.util.function.Supplier<net.minecraft.world.item.Item> key;

        Place(ResourceKey<Level> dimension, float x, float y, float z, float size, int color,
              @Nullable java.util.function.Supplier<net.minecraft.world.item.Item> key) {
            this(dimension, x, y, z, size, color, key, false);
        }

        /** One of the Radiant Atlas's worlds. */
        Place(ResourceKey<Level> dimension, float x, float y, float z, float size, int color) {
            this(dimension, x, y, z, size, color, null, true);
        }

        Place(ResourceKey<Level> dimension, float x, float y, float z, float size, int color,
              @Nullable java.util.function.Supplier<net.minecraft.world.item.Item> key, boolean radiant) {
            this.radiant = radiant;
            this.sealed = key != null;
            this.key = key;
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.color = color;
        }

        /** The key that opens it (null when it is not sealed). */
        @Nullable
        public net.minecraft.world.item.Item key() {
            return this.key == null ? null : this.key.get();
        }

        public String id() {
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

    /** Client: the places that shine in the galaxy: all, but for the Hearthlands where they are the Overworld (1.100.0). */
    public static java.util.List<Place> shown() {
        java.util.List<Place> out = new java.util.ArrayList<>(java.util.List.of(Place.values()));
        if (com.marco.otherside.hearth.Hearthlands.clientReplaced) {
            out.remove(Place.HEARTHLANDS);
        }
        return out;
    }

    /** Whether {@code stack} is an atlas: the Star Atlas or, since 1.91.0, the Radiant Atlas. */
    public static boolean isAtlas(net.minecraft.world.item.ItemStack stack) {
        return stack.is(OtherSide.STAR_ATLAS.get()) || isRadiant(stack);
    }

    public static boolean isRadiant(net.minecraft.world.item.ItemStack stack) {
        return stack.is(OtherSide.RADIANT_ATLAS.get());
    }

    /** Whether {@code player} carries the Radiant Atlas. */
    public static boolean carriesRadiant(net.minecraft.world.entity.player.Player player) {
        return player.getInventory().contains(StarAtlas::isRadiant);
    }

    /** The atlas in {@code player}'s hands (the main one first), or empty. */
    public static net.minecraft.world.item.ItemStack held(net.minecraft.world.entity.player.Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (isAtlas(player.getItemInHand(hand))) {
                return player.getItemInHand(hand);
            }
        }
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToServer(Travel.TYPE, Travel.CODEC, StarAtlas::handle);
            registrar.playToServer(Unseal.TYPE, Unseal.CODEC, StarAtlas::handleUnseal);
            registrar.playToClient(Opened.TYPE, Opened.CODEC, (p, c) -> {
                int before = clientOpened;
                clientOpened = p.mask;
                if (p.just >= 0 && (before & 1 << p.just) == 0) {
                    clientUnsealed.accept(p.just);
                }
            });
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p, -1);
            }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone e) -> {
            // what one has opened stays opened after dying
            net.minecraft.nbt.CompoundTag old = e.getOriginal().getPersistentData();
            if (old.contains(OPENED)) {
                e.getEntity().getPersistentData().putInt(OPENED, old.getInt(OPENED));
            }
        });
    }

    /** The places {@code player} has opened (bits by ordinal; the unsealed ones are always open, the radiant ones with their atlas). */
    public static int opened(ServerPlayer player) {
        int mask = player.getPersistentData().getInt(OPENED);
        boolean radiant = carriesRadiant(player);
        for (Place p : Place.values()) {
            if (p == Place.HEARTHLANDS && com.marco.otherside.hearth.Hearthlands.replaced(player.server)) {
                mask &= ~(1 << p.ordinal()); // (the Overworld is the Hearthlands: there is nowhere to go)
                continue;
            }
            if (p.radiant ? radiant : !p.sealed) {
                mask |= 1 << p.ordinal();
            }
        }
        return mask;
    }

    public static boolean isOpen(ServerPlayer player, Place place) {
        return (opened(player) & 1 << place.ordinal()) != 0;
    }

    /** Opens {@code place} for {@code player} (no key needed: see {@link #unseal}). */
    public static void open(ServerPlayer player, Place place) {
        player.getPersistentData().putInt(OPENED, player.getPersistentData().getInt(OPENED) | 1 << place.ordinal());
        sync(player, place.ordinal());
    }

    /** Tells the player's client which places are open ({@code just}: the one opened now, or -1). */
    public static void sync(ServerPlayer player, int just) {
        if (player.connection != null && player.connection.hasChannel(Opened.TYPE)) {
            player.connection.send(new Opened(opened(player), just));
        }
    }

    /** Uses up the place's key (Astral, Celestial) from the player's inventory to open {@code place}. False when it cannot be done. */
    public static boolean unseal(ServerPlayer player, Place place) {
        if (!place.sealed || isOpen(player, place)) {
            return false;
        }
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            net.minecraft.world.item.ItemStack stack = inventory.getItem(i);
            if (stack.is(place.key())) {
                stack.shrink(1); // (1.72.0: in creative too: a key opens one island and is gone)
                open(player, place);
                ServerLevel level = player.serverLevel();
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.PLAYERS, 1.2F, 1.0F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 1.3F);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2D, player.getZ(), 30, 0.4D, 0.6D, 0.4D, 0.08D);
                player.displayClientMessage(Component.translatable("atlas.otherside.unsealed", Component.translatable("atlas.otherside.place." + place.id()))
                        .withStyle(ChatFormatting.GOLD), true);
                return true;
            }
        }
        return false;
    }

    private static void handleUnseal(Unseal p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || p.place < 0 || p.place >= Place.values().length) {
            return;
        }
        if (!held(player).isEmpty() && !unseal(player, Place.values()[p.place])) {
            sync(player, -1);
        }
    }

    private static void handle(Travel p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || p.place < 0 || p.place >= Place.values().length) {
            return;
        }
        net.minecraft.world.item.ItemStack atlas = held(player);
        if (atlas.isEmpty() || player.getCooldowns().isOnCooldown(atlas.getItem()) || player.isPassenger() || player.isVehicle()) {
            return;
        }
        Place place = Place.values()[p.place];
        if (!isOpen(player, place)) {
            return;
        }
        if (travel(player, place)) {
            player.getCooldowns().addCooldown(OtherSide.STAR_ATLAS.get(), COOLDOWN);
            player.getCooldowns().addCooldown(OtherSide.RADIANT_ATLAS.get(), COOLDOWN);
            player.displayClientMessage(Component.translatable("atlas.otherside.place." + place.id()).withStyle(ChatFormatting.AQUA), true);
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
            IslandTravel.remember(player);
            return VoidCastle.travel(player);
        }
        if (VoidCastle.inCastle(player.level())) {
            // (1.73.0: home is the spot one left the Overworld from; the castle's own way back only when none is kept)
            if (place.dimension == VoidCastle.returnDimension(player) && (place != Place.OVERWORLD || IslandTravel.spot(player) == null)) {
                return VoidCastle.travel(player);
            }
            VoidCastle.forgetReturn(player);
        }
        if (place == Place.HEARTHLANDS) {
            // to the first village, as /ots hearthlands go
            IslandTravel.remember(player);
            return com.marco.otherside.hearth.Hearthlands.travel(player);
        }
        ServerLevel target = player.server.getLevel(place.dimension);
        if (target == null) {
            return false;
        }
        // (1.73.0) to the Overworld: back to the very spot one left it from
        IslandTravel.Spot left = place == Place.OVERWORLD ? IslandTravel.spot(player) : null;
        Vec3 back = left == null ? null : IslandTravel.safe(target, player, left.pos());
        Vec3 dest = place == Place.OVERWORLD
                ? back != null ? back : left != null ? ground(target, BlockPos.containing(left.pos())) : home(player, target)
                : place == Place.COLOSSUS_ISLE ? ColossusIsle.landing(target) : IslandTravel.arrival(place);
        if (dest == null) {
            return false;
        }
        if (place == Place.OVERWORLD) {
            IslandTravel.forget(player);
        } else {
            IslandTravel.remember(player);
        }
        ServerLevel from = player.serverLevel();
        from.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.3D, 0.9D, 0.3D, 0.08D);
        from.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
        Vec3 at = dest;
        boolean island = IslandTravel.isIsland(place);
        // facing the temple or the fountain; at home, the way one looked on leaving
        float yaw = island ? 180.0F : left != null ? left.yaw() : player.getYRot();
        float pitch = island ? 0.0F : left != null ? left.pitch() : player.getXRot();
        player.changeDimension(new DimensionTransition(target, dest, Vec3.ZERO, yaw, pitch,
                DimensionTransition.PLACE_PORTAL_TICKET.then(entity -> {
                    if (entity.level() instanceof ServerLevel arrived) {
                        if (island) {
                            VoidCastle.beam(arrived, entity, at); // (1.73.0: the castle's beam of light, on every island)
                        } else {
                            arrived.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0D, at.z, 50, 0.4D, 1.0D, 0.4D, 0.06D);
                            arrived.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.3D, at.z, 40, 0.6D, 0.2D, 0.6D, 0.05D);
                        }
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

    /** Where the spawn of the Void Castle is (where the atlas brings one). */
    public static BlockPos castleSpawn() {
        return CastlePlan.ARRIVAL;
    }

    /** Client to server (1.57.0): open the sealed place of this index with its key. */
    public record Unseal(int place) implements CustomPacketPayload {
        public static final Type<Unseal> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "star_atlas_unseal"));
        public static final StreamCodec<FriendlyByteBuf, Unseal> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeVarInt(p.place), buf -> new Unseal(buf.readVarInt()));

        @Override
        public Type<Unseal> type() {
            return TYPE;
        }
    }

    /** Server to client (1.57.0): the places the player has opened, and the one just opened (-1: none). */
    public record Opened(int mask, int just) implements CustomPacketPayload {
        public static final Type<Opened> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "star_atlas_opened"));
        public static final StreamCodec<FriendlyByteBuf, Opened> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.mask);
                    buf.writeVarInt(p.just);
                }, buf -> new Opened(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Opened> type() {
            return TYPE;
        }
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
