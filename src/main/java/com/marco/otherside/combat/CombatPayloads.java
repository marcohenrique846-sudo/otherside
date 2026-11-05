package com.marco.otherside.combat;

import com.marco.otherside.OtherSide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Network messages of the combat mode. */
public final class CombatPayloads {

    private CombatPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name));
    }

    /** Server to client: the player's own combat mode (skills as ordinals, -1 for an empty slot). */
    public record Sync(boolean mode, int points, int learned, int dodge, int passive0, int passive1, float stamina,
                       float maxStamina, float fury) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = CombatPayloads.type("combat_sync");
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeBoolean(p.mode);
            buf.writeVarInt(p.points);
            buf.writeVarInt(p.learned);
            buf.writeVarInt(p.dodge);
            buf.writeVarInt(p.passive0);
            buf.writeVarInt(p.passive1);
            buf.writeFloat(p.stamina);
            buf.writeFloat(p.maxStamina);
            buf.writeFloat(p.fury);
        }, buf -> new Sync(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readFloat(), buf.readFloat(), buf.readFloat()));

        public boolean knows(CombatSkill skill) {
            return (this.learned & 1 << skill.ordinal()) != 0;
        }

        public boolean has(CombatSkill skill) {
            return switch (skill.slot) {
                case DODGE -> this.dodge == skill.ordinal();
                case MOVE -> this.knows(skill);
                case PASSIVE -> this.passive0 == skill.ordinal() || this.passive1 == skill.ordinal();
            };
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /**
     * Client to server: the combat mode on / off ({@link #TOGGLE}, {@code param} 1 / 0), a click ({@link #ATTACK}), a
     * dodge ({@code param}: its direction, degrees as the yaw counts), the special, buying a skill or equipping one
     * ({@code param}: the passive slot).
     */
    public record Action(int action, int skill, float param) implements CustomPacketPayload {
        public static final int TOGGLE = 0;
        public static final int ATTACK = 1;
        public static final int DODGE = 2;
        public static final int SPECIAL = 3;
        public static final int LEARN = 4;
        public static final int EQUIP = 5;
        public static final Type<Action> TYPE = CombatPayloads.type("combat_action");
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.action);
            buf.writeVarInt(p.skill);
            buf.writeFloat(p.param);
        }, buf -> new Action(buf.readVarInt(), buf.readVarInt(), buf.readFloat()));

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    /** Server to client: {@code entity} starts {@code move} ({@code angle}: a dodge's direction; {@code speed}: ticks a tick). */
    public record Moved(int entity, int move, float angle, float speed) implements CustomPacketPayload {
        public static final Type<Moved> TYPE = CombatPayloads.type("combat_move");
        public static final StreamCodec<FriendlyByteBuf, Moved> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.entity);
            buf.writeVarInt(p.move);
            buf.writeFloat(p.angle);
            buf.writeFloat(p.speed);
        }, buf -> new Moved(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat()));

        @Override
        public Type<Moved> type() {
            return TYPE;
        }
    }

    /** Server to client: {@code entity} is in the combat mode or not (others see their stance). */
    public record Stance(int entity, boolean on) implements CustomPacketPayload {
        public static final Type<Stance> TYPE = CombatPayloads.type("combat_stance");
        public static final StreamCodec<FriendlyByteBuf, Stance> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.entity);
            buf.writeBoolean(p.on);
        }, buf -> new Stance(buf.readVarInt(), buf.readBoolean()));

        @Override
        public Type<Stance> type() {
            return TYPE;
        }
    }

    /**
     * Server to client: a guard broken ({@link #BREAK}: grey shards), a parry ({@link #PARRY}: a flash and gold sparks) or
     * two blows meeting at the same instant ({@link #CLASH}: a burst of sparks, the blades of {@code a} and {@code b}
     * thrown back) at ({@code x}, {@code y}, {@code z}).
     */
    public record Clash(double x, double y, double z, int kind, int a, int b) implements CustomPacketPayload {
        public static final int BREAK = 0;
        public static final int PARRY = 1;
        public static final int CLASH = 2;
        public static final Type<Clash> TYPE = CombatPayloads.type("combat_clash");
        public static final StreamCodec<FriendlyByteBuf, Clash> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
            buf.writeVarInt(p.kind);
            buf.writeVarInt(p.a);
            buf.writeVarInt(p.b);
        }, buf -> new Clash(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        public boolean parry() {
            return this.kind == PARRY;
        }

        @Override
        public Type<Clash> type() {
            return TYPE;
        }
    }

    /**
     * Server to client: a blow of {@code attacker} landed at ({@code x}, {@code y}, {@code z}) on {@code target} (-1: the
     * ground, a smash): the hit-stop on both bodies, the flash and sparks, the screen shaking ({@code power}: the move's
     * multiplier; {@code kind}: {@link #CUT}, {@link #PIERCE}, {@link #BLUNT}, {@link #GROUND}).
     */
    public record Impact(int attacker, int target, float x, float y, float z, float power, int kind, int move) implements CustomPacketPayload {
        public static final int CUT = 0;
        public static final int PIERCE = 1;
        public static final int BLUNT = 2;
        public static final int GROUND = 3;
        public static final Type<Impact> TYPE = CombatPayloads.type("combat_impact");
        public static final StreamCodec<FriendlyByteBuf, Impact> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.attacker);
            buf.writeVarInt(p.target);
            buf.writeFloat(p.x);
            buf.writeFloat(p.y);
            buf.writeFloat(p.z);
            buf.writeFloat(p.power);
            buf.writeByte(p.kind);
            buf.writeVarInt(p.move);
        }, buf -> new Impact(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readByte(), buf.readVarInt()));

        /** What kind of mark a blow of {@code move} leaves. */
        public static int kindOf(Move move) {
            return switch (move.anim) {
                case THRUST, FLURRY -> PIERCE;
                case PUNCH, UPPERCUT -> BLUNT;
                default -> CUT;
            };
        }

        @Override
        public Type<Impact> type() {
            return TYPE;
        }
    }
}
