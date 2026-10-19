package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The spell menu in the world: while its owner holds Alt, the spells they know float in an arc in front of them, at eye
 * height, turned toward them; they pick one by looking at it and right-clicking. Everyone around sees it (the server
 * tells them: {@link Shown}); only its owner can pick from it. The arc stays where the owner faced when it opened and
 * moves with them.
 */
public final class SpellMenu {

    /** How far the spells float from the eyes, how far below them, and the widest angle between two (degrees). */
    public static final double RADIUS = 1.7D;
    public static final double BELOW = 0.25D;
    private static final float STEP = 26.0F;
    /** The arc's widest spread (degrees, end to end). */
    private static final float SPREAD = 150.0F;
    /** How close (radians) the owner's look must come to a spell to point at it. */
    private static final double POINT = 0.2D;
    /** Players this far away are told. */
    private static final double SEEN = 64.0D;

    /** The open menus: their owner and the way they faced when it opened. */
    private static final Map<UUID, Float> OPEN = new ConcurrentHashMap<>();

    /** Client: a menu opened, changed or closed (set by the client setup). */
    public static Consumer<Shown> client = shown -> {
    };

    private SpellMenu() {
    }

    // ---------------------------------------------------------------------
    // Where the spells are (the same on the server and the clients)
    // ---------------------------------------------------------------------

    /** Degrees between two of the {@code count} spells of the arc. */
    public static float step(int count) {
        return count < 2 ? 0.0F : Math.min(STEP, SPREAD / (count - 1));
    }

    /** The way (yaw, degrees) the {@code i}-th of {@code count} spells is, from a menu opened facing {@code yaw}. */
    public static float slotYaw(float yaw, int i, int count) {
        return yaw + (i - (count - 1) / 2.0F) * step(count);
    }

    /** Where the {@code i}-th of {@code count} spells floats, for eyes at {@code eye} and a menu opened facing {@code yaw}. */
    public static Vec3 slotPos(Vec3 eye, float yaw, int i, int count) {
        float a = slotYaw(yaw, i, count) * Mth.DEG_TO_RAD;
        return eye.add(-Mth.sin(a) * RADIUS, -BELOW, Mth.cos(a) * RADIUS);
    }

    /** The spell (its place in the arc) that eyes at {@code eye} looking along {@code look} point at; -1: none. */
    public static int slotAt(Vec3 eye, Vec3 look, float yaw, int count) {
        int best = -1;
        double bestAngle = POINT;
        for (int i = 0; i < count; i++) {
            Vec3 to = slotPos(eye, yaw, i, count).subtract(eye).normalize();
            double angle = Math.acos(Mth.clamp(to.dot(look.normalize()), -1.0D, 1.0D));
            if (angle < bestAngle) {
                bestAngle = angle;
                best = i;
            }
        }
        return best;
    }

    /** The spells {@code data} knows, in their order (what the arc shows). */
    public static int[] spells(MagicData data) {
        List<Integer> known = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (data.level(spell) > 0) {
                known.add(spell.ordinal());
            }
        }
        return known.stream().mapToInt(Integer::intValue).toArray();
    }

    // ---------------------------------------------------------------------
    // Opening, closing, telling the others
    // ---------------------------------------------------------------------

    public static boolean isOpen(Player player) {
        return OPEN.containsKey(player.getUUID());
    }

    /** Opens (facing where the player now faces) or closes {@code player}'s menu, and tells everyone around. */
    public static void setOpen(ServerPlayer player, boolean open) {
        MagicData data = Magic.of(player);
        if (open && (!data.isUnlocked() || player.isSpectator() || spells(data).length == 0)) {
            open = false;
        }
        if (open == isOpen(player)) {
            return;
        }
        if (open) {
            OPEN.put(player.getUUID(), player.getYHeadRot());
            player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F, 1.6F);
        } else {
            OPEN.remove(player.getUUID());
        }
        tell(player);
    }

    /** The chosen spell changed: those around see it lit. */
    public static void chosen(ServerPlayer player) {
        if (isOpen(player)) {
            Vec3 eye = player.getEyePosition();
            player.level().playSound(null, eye.x, eye.y, eye.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.4F);
            tell(player);
        }
    }

    /** The player left, died or changed world: no menu. */
    public static void forget(Player player) {
        if (OPEN.remove(player.getUUID()) != null && player instanceof ServerPlayer sp) {
            tell(sp);
        }
    }

    private static void tell(ServerPlayer player) {
        Float yaw = OPEN.get(player.getUUID());
        MagicData data = Magic.of(player);
        Shown shown = new Shown(player.getId(), yaw != null, yaw != null ? yaw : 0.0F, spells(data), data.getSelected().ordinal());
        for (ServerPlayer viewer : player.serverLevel().players()) {
            if ((viewer == player || viewer.distanceToSqr(player) < SEEN * SEEN) && viewer.connection != null && viewer.connection.hasChannel(Shown.TYPE)) {
                viewer.connection.send(shown);
            }
        }
    }

    static void handleToggle(Toggle toggle, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            setOpen(player, toggle.open());
        }
    }

    // ---------------------------------------------------------------------
    // Messages
    // ---------------------------------------------------------------------

    /** Client to server: Alt pressed (open) or let go (close). */
    public record Toggle(boolean open) implements CustomPacketPayload {
        public static final Type<Toggle> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell_menu_toggle"));
        public static final StreamCodec<FriendlyByteBuf, Toggle> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeBoolean(p.open), buf -> new Toggle(buf.readBoolean()));

        @Override
        public Type<Toggle> type() {
            return TYPE;
        }
    }

    /** Server to client: the menu of player {@code entity}: open or not, the way it faces, its spells and the chosen one. */
    public record Shown(int entity, boolean open, float yaw, int[] spells, int selected) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell_menu"));
        public static final StreamCodec<FriendlyByteBuf, Shown> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeBoolean(p.open);
                    buf.writeFloat(p.yaw);
                    buf.writeVarIntArray(p.spells);
                    buf.writeVarInt(p.selected);
                },
                buf -> new Shown(buf.readVarInt(), buf.readBoolean(), buf.readFloat(), buf.readVarIntArray(), buf.readVarInt()));

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
