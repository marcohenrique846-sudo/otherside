package com.marco.otherside.colossus;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 1.79.0: the messages of building on the colossus. Positions are cells of its trunk's own frame. */
public final class ColossusPayloads {

    private ColossusPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name));
    }

    /** To the server: a hand used on the face {@code face} of the cell {@code pos}, at the spot (x, y, z) within it. */
    public record Use(int hand, long pos, int face, float x, float y, float z) implements CustomPacketPayload {
        public static final Type<Use> TYPE = ColossusPayloads.type("colossus_use");
        public static final StreamCodec<FriendlyByteBuf, Use> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeByte(p.hand);
            buf.writeLong(p.pos);
            buf.writeByte(p.face);
            buf.writeFloat(p.x);
            buf.writeFloat(p.y);
            buf.writeFloat(p.z);
        }, buf -> new Use(buf.readByte(), buf.readLong(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

        @Override
        public Type<Use> type() {
            return TYPE;
        }
    }

    /** To the server: the block set down in the cell {@code pos} is broken. */
    public record Break(long pos) implements CustomPacketPayload {
        public static final Type<Break> TYPE = ColossusPayloads.type("colossus_break");
        public static final StreamCodec<FriendlyByteBuf, Break> CODEC = CustomPacketPayload.codec((p, buf) -> buf.writeLong(p.pos),
                buf -> new Break(buf.readLong()));

        @Override
        public Type<Break> type() {
            return TYPE;
        }
    }

    /**
     * To the client: cells and the blocks now in them ({@code states}: the game's block state numbers, 0 for none);
     * {@code full}: all there is, in place of whatever the client knew.
     */
    public record Blocks(boolean full, long[] cells, int[] states) implements CustomPacketPayload {
        public static final Type<Blocks> TYPE = ColossusPayloads.type("colossus_blocks");
        public static final StreamCodec<FriendlyByteBuf, Blocks> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeBoolean(p.full);
            buf.writeVarInt(p.cells.length);
            for (int i = 0; i < p.cells.length; i++) {
                buf.writeLong(p.cells[i]);
                buf.writeVarInt(p.states[i]);
            }
        }, buf -> {
            boolean full = buf.readBoolean();
            int n = buf.readVarInt();
            long[] cells = new long[n];
            int[] states = new int[n];
            for (int i = 0; i < n; i++) {
                cells[i] = buf.readLong();
                states[i] = buf.readVarInt();
            }
            return new Blocks(full, cells, states);
        });

        @Override
        public Type<Blocks> type() {
            return TYPE;
        }
    }
}
