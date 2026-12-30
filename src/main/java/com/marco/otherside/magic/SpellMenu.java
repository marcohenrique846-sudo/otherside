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
 * length, side by side with a gap between them, each group of spells kept apart under its name ({@link #layout}), in
 * rows of at most {@link #PER_ROW} (the first row on top); they pick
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
    public static final int PER_ROW = 9; // (1.102.0: nine utility spells)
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

    /** A group's name over its cards: the group, and where its middle is (right of the hand's middle, above the eyes). */
    public record Label(SpellGroup group, double x, double y) {
    }

    /**
     * Where each card of a hand is: how far right of the hand's middle and above the eyes its middle is, where it is in
     * its row (from -1, the row's left end, to 1, its right end), its row (0: the top one), and the groups' names.
     */
    public record Layout(int count, int rows, double[] x, double[] y, double[] along, int[] row, List<Label> labels) {
        /** The top of the hand (its top row's names), above the eyes. */
        public double top() {
            return -DROP + (this.rows - 1) / 2.0D * PITCH + CARD_H / 2.0D + LABEL;
        }

        /** The bottom of its bottom row, above the eyes (below: less than 0). */
        public double bottom() {
            return -DROP - (this.rows - 1) / 2.0D * PITCH - CARD_H / 2.0D - CURVE;
        }
    }

    /** The space between two groups side by side in a row, and the room over a row for its groups' names (blocks). */
    public static final double GROUP_GAP = 0.16D;
    public static final double LABEL = 0.06D;
    /** From one row's middle to the next. */
    public static final double PITCH = CARD_H + ROW_GAP + LABEL;

    /**
     * The hand of {@code spells} (in {@link #ordered} order): each group of spells kept together, apart from the next by
     * {@link #GROUP_GAP}, its name over it; the groups fill rows of at most {@link #PER_ROW} cards (a group never split
     * between two rows unless it is bigger than a row), the first row on top.
     */
    public static Layout layout(int[] spells) {
        int n = spells.length;
        // the groups (a group bigger than a row in pieces), then the rows they fill
        List<int[]> clusters = new ArrayList<>(); // first card, how many
        for (int i = 0; i < n; i++) {
            int[] last = clusters.isEmpty() ? null : clusters.get(clusters.size() - 1);
            if (last != null && Spell.byIndex(spells[last[0]]).group == Spell.byIndex(spells[i]).group && last[1] < PER_ROW) {
                last[1]++;
            } else {
                clusters.add(new int[]{i, 1});
            }
        }
        List<List<int[]>> rows = new ArrayList<>();
        int filled = PER_ROW;
        for (int[] cluster : clusters) {
            if (filled + cluster[1] > PER_ROW) {
                rows.add(new ArrayList<>());
                filled = 0;
            }
            rows.get(rows.size() - 1).add(cluster);
            filled += cluster[1];
        }
        int count = Math.max(1, rows.size());
        double[] x = new double[n];
        double[] y = new double[n];
        double[] along = new double[n];
        int[] row = new int[n];
        List<Label> labels = new ArrayList<>();
        for (int r = 0; r < rows.size(); r++) {
            double width = -GROUP_GAP;
            for (int[] cluster : rows.get(r)) {
                width += cluster[1] * (CARD_W + GAP) - GAP + GROUP_GAP;
            }
            double middleY = -DROP + ((count - 1) / 2.0D - r) * PITCH;
            double half = width / 2.0D - CARD_W / 2.0D;
            double at = -width / 2.0D;
            for (int[] cluster : rows.get(r)) {
                double span = cluster[1] * (CARD_W + GAP) - GAP;
                for (int k = 0; k < cluster[1]; k++) {
                    int i = cluster[0] + k;
                    x[i] = at + CARD_W / 2.0D + k * (CARD_W + GAP);
                    along[i] = half > 1.0E-6D ? Mth.clamp(x[i] / half, -1.0D, 1.0D) : 0.0D;
                    y[i] = middleY - CURVE * along[i] * along[i];
                    row[i] = r;
                }
                boolean first = cluster[0] == 0 || Spell.byIndex(spells[cluster[0] - 1]).group != Spell.byIndex(spells[cluster[0]]).group;
                if (first) {
                    labels.add(new Label(Spell.byIndex(spells[cluster[0]]).group, at + span / 2.0D, middleY + CARD_H / 2.0D + LABEL / 2.0D));
                }
                at += span + GROUP_GAP;
            }
        }
        return new Layout(n, count, x, y, along, row, labels);
    }

    /** {@code spells} (ordinals) in the hand's order: by group, then as in {@link Spell}. */
    public static int[] ordered(java.util.Collection<Spell> spells) {
        return spells.stream().sorted(java.util.Comparator.comparingInt((Spell spell) -> spell.group.ordinal()).thenComparingInt(Spell::ordinal))
                .mapToInt(Spell::ordinal).toArray();
    }

    /** The middle of the hand (at eye height), for eyes at {@code eye} and a menu opened facing {@code yaw}. */
    public static Vec3 center(Vec3 eye, float yaw) {
        return center(eye, yaw, DISTANCE);
    }

    /** The same, with the hand {@code distance} blocks from the eyes (the client's own setting). */
    public static Vec3 center(Vec3 eye, float yaw, double distance) {
        return eye.add(forward(yaw).scale(distance));
    }

    /** The middle of the {@code i}-th card of {@code layout}. */
    public static Vec3 slotPos(Vec3 eye, float yaw, Layout layout, int i) {
        return center(eye, yaw).add(right(yaw).scale(layout.x()[i])).add(0.0D, layout.y()[i], 0.0D);
    }

    /** How far to turn (yaw, degrees; right is more) from the menu's way to look at the {@code i}-th card of {@code layout}. */
    public static float cardYaw(Layout layout, int i) {
        return (float) Math.toDegrees(Math.atan2(layout.x()[i], DISTANCE));
    }

    /** How far down (pitch, degrees) to look from the eyes at the {@code i}-th card of {@code layout}. */
    public static float cardPitch(Layout layout, int i) {
        return (float) Math.toDegrees(Math.atan2(-layout.y()[i], Math.hypot(DISTANCE, layout.x()[i])));
    }

    /**
     * The card of {@code layout} that eyes at {@code eye} looking along {@code look} point at; -1: none. Looking at the
     * gap between two cards points at the nearer one; a card rises when pointed at, so the space just above it counts too.
     */
    public static int slotAt(Vec3 eye, Vec3 look, float yaw, Layout layout) {
        return slotAt(eye, look, yaw, layout, DISTANCE, 1.0D);
    }

    /** The same, for a hand {@code distance} blocks from the eyes and {@code scale} times the normal size. */
    public static int slotAt(Vec3 eye, Vec3 look, float yaw, Layout layout, double distance, double scale) {
        Vec3 f = forward(yaw);
        Vec3 dir = look.normalize();
        double facing = dir.dot(f);
        if (facing <= 0.05D || layout.count() <= 0) {
            return -1;
        }
        Vec3 hit = eye.add(dir.scale(distance / facing)).subtract(center(eye, yaw, distance)).scale(1.0D / scale);
        double side = hit.dot(right(yaw));
        int best = -1;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < layout.count(); i++) {
            double dx = side - layout.x()[i];
            double dy = hit.y - layout.y()[i];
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

    /** The spells {@code player} knows and can use now (with what they wear), by group (the hand's cards). */
    public static int[] spells(Player player, MagicData data) {
        List<Spell> known = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (data.level(spell) > 0 && Magic.canUse(player, spell)) {
                known.add(spell);
            }
        }
        return ordered(known);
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
