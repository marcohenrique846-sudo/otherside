package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * 1.75.0: server to client: one of the Little Angel's spells, to be drawn there ({@code client/AngelSpells}): the server
 * keeps the harm, the client the light. What {@code a}, {@code b}, {@code value} and {@code ticks} mean depends on the
 * kind (see each constant).
 */
public record AngelFx(int kind, Vec3 a, Vec3 b, float value, int ticks) implements CustomPacketPayload {

    /** A spear of light flying from {@code a} with the velocity {@code b} for {@code ticks} at most. */
    public static final int SPEAR = 0;
    /** A feather of light, as the spear. */
    public static final int FEATHER = 1;
    /** A circle on the ground at {@code a}; after {@code ticks} a beam falls from the sky on it. */
    public static final int STRIKE = 2;
    /**
     * Two beams sweeping the floor round {@code a}, {@code value} radians at the start, {@code b.x} long, for
     * {@code ticks} (see {@code LittleAngelEntity.beamAngle}).
     */
    public static final int SWEEP = 3;
    /** A wall of light running out over the floor from {@code a} to {@code value} blocks. */
    public static final int RING = 4;
    /** A ray from the halo at {@code a} through to {@code b}: a thin warning for {@code ticks}, then the beam. */
    public static final int LANCE = 5;
    /** A ring of runes (a halo) hanging at {@code a}, facing along {@code b}, for {@code ticks}. */
    public static final int SIGIL = 6;
    /** A crack of light from {@code a} along the angle {@code value}, {@code b.x} long; it erupts after {@code ticks}. */
    public static final int FISSURE = 7;
    /** The streak it leaves vanishing from {@code a} to {@code b}. */
    public static final int DASH = 8;
    /** Light drawn in to {@code a} from {@code value} blocks for {@code ticks}: whoever is near is dragged toward it. */
    public static final int PULL = 9;
    /** A sphere of light bursting from {@code a} out to {@code value} blocks. */
    public static final int NOVA = 10;
    /** How far off (blocks) a player is still told. */
    public static final double RANGE = 128.0D;

    public static final Type<AngelFx> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "angel_fx"));
    public static final StreamCodec<FriendlyByteBuf, AngelFx> CODEC = CustomPacketPayload.codec(
            (p, buf) -> {
                buf.writeVarInt(p.kind);
                buf.writeVec3(p.a);
                buf.writeVec3(p.b);
                buf.writeFloat(p.value);
                buf.writeVarInt(p.ticks);
            },
            buf -> new AngelFx(buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt()));

    /** Set by the client: what to do with one. */
    public static Consumer<AngelFx> client = p -> {
    };

    public static void send(ServerLevel level, int kind, Vec3 a, Vec3 b, float value, int ticks) {
        AngelFx fx = new AngelFx(kind, a, b, value, ticks);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(a) < RANGE * RANGE && player.connection != null && player.connection.hasChannel(TYPE)) {
                player.connection.send(fx);
            }
        }
    }

    @Override
    public Type<AngelFx> type() {
        return TYPE;
    }
}
