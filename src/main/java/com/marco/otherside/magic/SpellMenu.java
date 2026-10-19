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
 * The spell menu in the world: while its owner holds Alt, the spells they know (and can use with what they wear: no
 * grimoire spells without a grimoire, see {@link Magic#canUse}) float in front of them as a hand of cards at arm's
 * length, side by side with a gap between them, in rows of at most {@link #PER_ROW} (the first row on top); they pick
 * one by looking at its card and right-clicking. Everyone around sees it (the server tells them: {@link Shown}); only
 * its owner can pick from it. The hand stays the way the owner faced when it opened and moves with them.
 */
public final class SpellMenu {

    /** How far in front of the eyes the cards float, and how far below the eyes their middles are (blocks). */
    public static final double DISTANCE = 1.6D;
    public static final double DROP = 0.14D;
    /** A card's size (blocks; a playing card's proportions). */
    public static final double CARD_H = 0.42D;
    public static final double CARD_W = CARD_H * 63.0D / 88.0D;
    /** The space between two cards side by side, and between two rows (blocks). */
    public static final double GAP = 0.05D;
    public static final double ROW_GAP = 0.07D;
    /** The most cards in a row. */
    public static final int PER_ROW = 6;
    /** How much lower the cards at the ends of a row are than its middle (blocks): a slight fan. */
    public static final double CURVE = 0.03D;
    /** How far up the card pointed at rises (blocks): it can be pointed at up there too. */
    public static final double LIFT = 0.06D;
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
    // Where the cards are (the same on the server and the clients)
    // ---------------------------------------------------------------------

    /** The way a menu opened facing {@code yaw} faces (flat). */
    public static Vec3 forward(float yaw) {
        float a = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(a), 0.0D, Mth.cos(a));
    }

    /** The owner's right, for a menu opened facing {@code yaw}. */
    public static Vec3 right(float yaw) {
        return forward(yaw + 90.0F);
    }

    /** How many rows {@code count} cards make. */
    public static int rows(int count) {
        return Math.max(1, (count + PER_ROW - 1) / PER_ROW);
    }

    /** How many cards a full row holds, with {@code count} of them (the rows as even as can be). */
    public static int perRow(int count) {
        return Math.max(1, (count + rows(count) - 1) / rows(count));
    }

    /** The row of the {@code i}-th of {@code count} cards (0: the top one). */
    public static int row(int i, int count) {
        return i / perRow(count);
    }

    /** How many cards the row of the {@code i}-th of {@code count} holds. */
    private static int inRow(int i, int count) {
        return Math.min(perRow(count), count - row(i, count) * perRow(count));
    }

    /** Where the {@code i}-th of {@code count} cards is in its row, from -1 (its left end) to 1 (its right end). */
    public static double along(int i, int count) {
        int in = inRow(i, count);
        return in <= 1 ? 0.0D : 2.0D * (i % perRow(count)) / (in - 1) - 1.0D;
    }

    /** How far right of the middle the {@code i}-th of {@code count} cards is (the first of a row on its left). */
    public static double cardX(int i, int count) {
        return (i % perRow(count) - (inRow(i, count) - 1) / 2.0D) * (CARD_W + GAP);
    }

    /** How far above the eyes the middle of the {@code i}-th of {@code count} cards is (below: less than 0). */
    public static double cardY(int i, int count) {
        double off = along(i, count);
        return -DROP + ((rows(count) - 1) / 2.0D - row(i, count)) * (CARD_H + ROW_GAP) - CURVE * off * off;
    }

    /** The top of the hand's top row and the bottom of its bottom row, above the eyes (blocks). */
    public static double top(int count) {
        return -DROP + (rows(count) - 1) / 2.0D * (CARD_H + ROW_GAP) + CARD_H / 2.0D;
    }

    public static double bottom(int count) {
        return -DROP - (rows(count) - 1) / 2.0D * (CARD_H + ROW_GAP) - CARD_H / 2.0D - CURVE;
    }

    /** The middle of the hand (at eye height), for eyes at {@code eye} and a menu opened facing {@code yaw}. */
    public static Vec3 center(Vec3 eye, float yaw) {
        return eye.add(forward(yaw).scale(DISTANCE));
    }

    /** The middle of the {@code i}-th of {@code count} cards. */
    public static Vec3 slotPos(Vec3 eye, float yaw, int i, int count) {
        return center(eye, yaw).add(right(yaw).scale(cardX(i, count))).add(0.0D, cardY(i, count), 0.0D);
    }

    /** How far to turn (yaw, degrees; right is more) from the menu's way to look at the {@code i}-th of {@code count} cards. */
    public static float cardYaw(int i, int count) {
        return (float) Math.toDegrees(Math.atan2(cardX(i, count), DISTANCE));
    }

    /** How far down (pitch, degrees) to look from the eyes at the {@code i}-th of {@code count} cards. */
    public static float cardPitch(int i, int count) {
        return (float) Math.toDegrees(Math.atan2(-cardY(i, count), Math.hypot(DISTANCE, cardX(i, count))));
    }

    /**
     * The card that eyes at {@code eye} looking along {@code look} point at; -1: none. Looking at the gap between two
     * cards points at the nearer one; a card rises when pointed at, so the space just above it counts too.
     */
    public static int slotAt(Vec3 eye, Vec3 look, float yaw, int count) {
        Vec3 f = forward(yaw);
        Vec3 dir = look.normalize();
        double facing = dir.dot(f);
        if (facing <= 0.05D || count <= 0) {
            return -1;
        }
        Vec3 hit = eye.add(dir.scale(DISTANCE / facing)).subtract(center(eye, yaw));
        double side = hit.dot(right(yaw));
        int best = -1;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            double dx = side - cardX(i, count);
            double dy = hit.y - cardY(i, count);
            if (Math.abs(dx) > (CARD_W + GAP) / 2.0D || dy < -(CARD_H + ROW_GAP) / 2.0D || dy > CARD_H / 2.0D + LIFT) {
                continue;
            }
            double d = dx * dx / (CARD_W * CARD_W) + dy * dy / (CARD_H * CARD_H);
            if (d < nearest) {
                nearest = d;
                best = i;
            }
        }
        return best;
    }

    /** The spells {@code player} knows and can use now (with what they wear), in their order (the hand's cards). */
    public static int[] spells(Player player, MagicData data) {
        List<Integer> known = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (data.level(spell) > 0 && Magic.canUse(player, spell)) {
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
        if (open && (!data.isUnlocked() || player.isSpectator() || spells(player, data).length == 0)) {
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
        int[] spells = spells(player, data);
        int[] levels = new int[spells.length];
        for (int i = 0; i < spells.length; i++) {
            levels[i] = data.level(Spell.byIndex(spells[i]));
        }
        Shown shown = new Shown(player.getId(), yaw != null, yaw != null ? yaw : 0.0F, spells, levels, data.getSelected().ordinal());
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

    /** Server to client: the menu of player {@code entity}: open or not, the way it faces, its spells (and their levels) and the chosen one. */
    public record Shown(int entity, boolean open, float yaw, int[] spells, int[] levels, int selected) implements CustomPacketPayload {
        public static final Type<Shown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell_menu"));
        public static final StreamCodec<FriendlyByteBuf, Shown> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeBoolean(p.open);
                    buf.writeFloat(p.yaw);
                    buf.writeVarIntArray(p.spells);
                    buf.writeVarIntArray(p.levels);
                    buf.writeVarInt(p.selected);
                },
                buf -> new Shown(buf.readVarInt(), buf.readBoolean(), buf.readFloat(), buf.readVarIntArray(), buf.readVarIntArray(), buf.readVarInt()));

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }
}
