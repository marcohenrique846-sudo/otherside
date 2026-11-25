package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Network messages of the magic system. */
public final class MagicPayloads {

    private MagicPayloads() {
    }

    /**
     * Server to client: the player's own magic (cooldowns as ticks left per spell; {@code noCooldown}: the command took
     * them away; {@code flying}: the Flight spell is on).
     */
    public record Sync(boolean unlocked, float mana, int maxMana, float growth, int xp, int[] levels, int selected,
                       int[] cooldowns, int practice, boolean noCooldown, boolean flying, int buildMode) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "magic_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec(Sync::write, Sync::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeBoolean(this.unlocked);
            buf.writeFloat(this.mana);
            buf.writeVarInt(this.maxMana);
            buf.writeFloat(this.growth);
            buf.writeVarInt(this.xp);
            buf.writeVarIntArray(this.levels);
            buf.writeVarInt(this.selected);
            buf.writeVarIntArray(this.cooldowns);
            buf.writeVarInt(this.practice);
            buf.writeBoolean(this.noCooldown);
            buf.writeBoolean(this.flying);
            buf.writeVarInt(this.buildMode);
        }

        private static Sync read(FriendlyByteBuf buf) {
            return new Sync(buf.readBoolean(), buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(),
                    buf.readVarIntArray(), buf.readVarInt(), buf.readVarIntArray(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(),
                    buf.readVarInt());
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Client to server: cast the chosen spell, learn / train a spell, or choose the spell to cast. */
    public record Action(int action, int spell) implements CustomPacketPayload {
        public static final int CAST = 0;
        public static final int TRAIN = 1;
        public static final int SELECT = 2;
        /** Buys Magic Practice with Magic XP ({@code spell} holds how many points). */
        public static final int PRACTICE = 3;
        /** The cast key let go (a held spell, see {@link Spell#held}). */
        public static final int RELEASE = 4;
        /** Building's mode chosen on its wheel ({@code spell} holds the mode, a {@link Building.Shape} ordinal). */
        public static final int BUILD_MODE = 5;
        /** 1.61.0: undo / redo the last Building cast. */
        public static final int BUILD_UNDO = 6;
        public static final int BUILD_REDO = 7;
        public static final Type<Action> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "magic_action"));
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec(
                (a, buf) -> {
                    buf.writeVarInt(a.action);
                    buf.writeVarInt(a.spell);
                },
                buf -> new Action(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    /** Server to client: player {@code entity} cast {@code spell} (its ordinal): they raise their arm (both, for the big ones). */
    public record Cast(int entity, int spell) implements CustomPacketPayload {
        public static final Type<Cast> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell_cast"));
        public static final StreamCodec<FriendlyByteBuf, Cast> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeVarInt(p.spell);
                },
                buf -> new Cast(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Cast> type() {
            return TYPE;
        }
    }

    /** Server to client: a player cast a spell from their grimoire (its pages flip, it flares). */
    public record GrimoireCast(int entity) implements CustomPacketPayload {
        public static final Type<GrimoireCast> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.marco.otherside.OtherSide.MODID, "grimoire_cast"));
        public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, GrimoireCast> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeVarInt(p.entity), buf -> new GrimoireCast(buf.readVarInt()));

        @Override
        public Type<GrimoireCast> type() {
            return TYPE;
        }
    }
}
