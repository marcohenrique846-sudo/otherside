package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Network messages of the accessory panel, the tentacle pack, the bat wings and the X-Ray Vision. */
public final class AccessoryPayloads {

    private AccessoryPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, name));
    }

    /** Server to clients: a player's accessories, whether their tentacle pack is raised, whether they are in the Energy Form. */
    public record Sync(int entityId, List<ItemStack> items, boolean lifted, boolean electric) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = payloadType("accessory_sync");
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sync::entityId,
                ItemStack.OPTIONAL_LIST_STREAM_CODEC, Sync::items,
                ByteBufCodecs.BOOL, Sync::lifted,
                ByteBufCodecs.BOOL, Sync::electric,
                Sync::new);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Client to server: clicked accessory slot {@code slot} in the panel (quick = shift-click, back to the inventory). */
    public record Click(int slot, boolean quick) implements CustomPacketPayload {
        public static final Type<Click> TYPE = payloadType("accessory_click");
        public static final StreamCodec<ByteBuf, Click> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Click::slot,
                ByteBufCodecs.BOOL, Click::quick,
                Click::new);

        @Override
        public Type<Click> type() {
            return TYPE;
        }
    }

    /** Client to server: shift-clicked inventory slot {@code menuSlot} holding an accessory: equip it. */
    public record QuickEquip(int menuSlot) implements CustomPacketPayload {
        public static final Type<QuickEquip> TYPE = payloadType("accessory_quick_equip");
        public static final StreamCodec<ByteBuf, QuickEquip> CODEC = ByteBufCodecs.VAR_INT.map(QuickEquip::new, QuickEquip::menuSlot);

        @Override
        public Type<QuickEquip> type() {
            return TYPE;
        }
    }

    /** Client to server, creative inventory only (its held item lives on the client, like vanilla creative slots). */
    public record CreativeSet(int slot, ItemStack stack) implements CustomPacketPayload {
        public static final Type<CreativeSet> TYPE = payloadType("accessory_creative_set");
        public static final StreamCodec<RegistryFriendlyByteBuf, CreativeSet> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CreativeSet::slot,
                ItemStack.OPTIONAL_STREAM_CODEC, CreativeSet::stack,
                CreativeSet::new);

        @Override
        public Type<CreativeSet> type() {
            return TYPE;
        }
    }

    /** Client to server: raise / lower the tentacle pack. */
    public record Lift(boolean lifted) implements CustomPacketPayload {
        public static final Type<Lift> TYPE = payloadType("tentacle_lift");
        public static final StreamCodec<ByteBuf, Lift> CODEC = ByteBufCodecs.BOOL.map(Lift::new, Lift::lifted);

        @Override
        public Type<Lift> type() {
            return TYPE;
        }
    }

    /** Client to server: enter / leave the Energy Form (the back key, Battery Pack worn). */
    public record Electric(boolean on) implements CustomPacketPayload {
        public static final Type<Electric> TYPE = payloadType("energy_form");
        public static final StreamCodec<ByteBuf, Electric> CODEC = ByteBufCodecs.BOOL.map(Electric::new, Electric::on);

        @Override
        public Type<Electric> type() {
            return TYPE;
        }
    }

    /** Client to server: start / stop gliding on the bat wings (sprint key in the air). */
    public record Glide(boolean gliding) implements CustomPacketPayload {
        public static final Type<Glide> TYPE = payloadType("bat_wings_glide");
        public static final StreamCodec<ByteBuf, Glide> CODEC = ByteBufCodecs.BOOL.map(Glide::new, Glide::gliding);

        @Override
        public Type<Glide> type() {
            return TYPE;
        }
    }

    /** Client to server: the X-Ray Vision's key (sneak + R) was pressed. */
    public record XRayPulse() implements CustomPacketPayload {
        public static final Type<XRayPulse> TYPE = payloadType("xray_pulse");
        public static final StreamCodec<ByteBuf, XRayPulse> CODEC = StreamCodec.unit(new XRayPulse());

        @Override
        public Type<XRayPulse> type() {
            return TYPE;
        }
    }

    /** Server to the wearer: the creatures the X-Ray Vision reveals (entity ids), for {@code ticks} ticks. */
    public record XRayReveal(List<Integer> entityIds, int ticks) implements CustomPacketPayload {
        public static final Type<XRayReveal> TYPE = payloadType("xray_reveal");
        public static final StreamCodec<ByteBuf, XRayReveal> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), XRayReveal::entityIds,
                ByteBufCodecs.VAR_INT, XRayReveal::ticks,
                XRayReveal::new);

        @Override
        public Type<XRayReveal> type() {
            return TYPE;
        }
    }

    /**
     * Server to the wearer of a level 2 X-Ray Vision: what the creature they look at ({@code entity}; -1: none) has that
     * their client cannot know: its Magic Practice, its mana ({@code -1}: it has none) and the spell it has chosen or
     * casts ({@code -1}: none).
     */
    public record XRayInspect(int entity, int practice, int mana, int maxMana, int spell) implements CustomPacketPayload {
        public static final Type<XRayInspect> TYPE = payloadType("xray_inspect");
        public static final StreamCodec<ByteBuf, XRayInspect> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, XRayInspect::entity,
                ByteBufCodecs.VAR_INT, XRayInspect::practice,
                ByteBufCodecs.VAR_INT, XRayInspect::mana,
                ByteBufCodecs.VAR_INT, XRayInspect::maxMana,
                ByteBufCodecs.VAR_INT, XRayInspect::spell,
                XRayInspect::new);
        public static final XRayInspect NONE = new XRayInspect(-1, 0, -1, 0, -1);

        @Override
        public Type<XRayInspect> type() {
            return TYPE;
        }
    }

    /**
     * Server to the owner: their fairy's phase ({@link FairyFlight.Phase} ordinal), the ticks it has left, its full
     * length (0 when it does not count down) and whether the fairy is the Dark Fairy. Sent only when the phase changes.
     */
    public record FairyStatus(int phase, int ticks, int total, boolean dark) implements CustomPacketPayload {
        public static final Type<FairyStatus> TYPE = payloadType("fairy_status");
        public static final StreamCodec<ByteBuf, FairyStatus> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, FairyStatus::phase,
                ByteBufCodecs.VAR_INT, FairyStatus::ticks,
                ByteBufCodecs.VAR_INT, FairyStatus::total,
                ByteBufCodecs.BOOL, FairyStatus::dark,
                FairyStatus::new);

        @Override
        public Type<FairyStatus> type() {
            return TYPE;
        }
    }
}
