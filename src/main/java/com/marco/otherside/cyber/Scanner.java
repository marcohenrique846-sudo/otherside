package com.marco.otherside.cyber;

import com.marco.otherside.OtherSide;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 1.83.0: what the Scanner Eye reads of a creature. Only the server knows most of it (a hen's next egg, a fuse, a drawn
 * bow), so the client asks about the creature picked and is told its lines.
 */
public final class Scanner {

    public static final double RANGE = 40.0D;

    public static Consumer<Info> clientInfo = p -> {
    };

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    public record Query(int entity) implements CustomPacketPayload {
        public static final Type<Query> TYPE = new Type<>(id("scan_query"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Query> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.entity),
                b -> new Query(b.readVarInt()));

        @Override
        public Type<Query> type() {
            return TYPE;
        }
    }

    public record Info(int entity, List<Component> lines) implements CustomPacketPayload {
        public static final Type<Info> TYPE = new Type<>(id("scan_info"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Info> CODEC = CustomPacketPayload.codec((p, b) -> {
            b.writeVarInt(p.entity);
            b.writeVarInt(p.lines.size());
            for (Component line : p.lines) {
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, line);
            }
        }, b -> {
            int entity = b.readVarInt();
            int n = b.readVarInt();
            List<Component> lines = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                lines.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b));
            }
            return new Info(entity, lines);
        });

        @Override
        public Type<Info> type() {
            return TYPE;
        }
    }

    private Scanner() {
    }

    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(Info.TYPE, Info.CODEC, (p, c) -> clientInfo.accept(p));
        registrar.playToServer(Query.TYPE, Query.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player && Cyber.of(player).has(Implant.SCANNER_EYE)
                    && player.level().getEntity(p.entity) instanceof LivingEntity target && target.distanceToSqr(player) <= RANGE * RANGE
                    && player.connection.hasChannel(Info.TYPE)) {
                PacketDistributor.sendToPlayer(player, new Info(p.entity, read(target)));
            }
        });
    }

    private static String seconds(int ticks) {
        int s = Math.max(0, (ticks + 19) / 20);
        return s >= 60 ? s / 60 + "m " + s % 60 + "s" : s + "s";
    }

    /** The lines the eye shows of {@code target}. */
    public static List<Component> read(LivingEntity target) {
        List<Component> lines = new ArrayList<>();
        lines.add(line("health", String.format(Locale.ROOT, "%.1f / %.0f", target.getHealth(), target.getMaxHealth())));
        lines.add(line(target instanceof Enemy ? "hostile" : "passive"));
        if (target.getArmorValue() > 0) {
            lines.add(line("armor", target.getArmorValue()));
        }
        if (target.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
            lines.add(line("attack", String.format(Locale.ROOT, "%.0f", target.getAttributeValue(Attributes.ATTACK_DAMAGE))));
        }
        if (target instanceof Chicken chicken && !chicken.isBaby()) {
            lines.add(line("egg", seconds(chicken.eggTime)));
        }
        if (target instanceof Creeper creeper) {
            float swell = creeper.getSwelling(1.0F);
            lines.add(swell > 0.0F ? line("explodes", String.format(Locale.ROOT, "%.1fs", Math.max(0.0F, 1.0F - swell) * 1.4F)) : line("calm"));
        }
        if (target instanceof AbstractSkeleton skeleton) {
            lines.add(skeleton.isUsingItem() ? line("bow", Math.min(100, skeleton.getTicksUsingItem() * 5) + "%") : line("calm"));
        }
        if (target instanceof AgeableMob ageable && ageable.isBaby()) {
            lines.add(line("grows", seconds(-ageable.getAge())));
        } else if (target instanceof Animal animal && animal.getAge() > 0) {
            lines.add(line("breed", seconds(animal.getAge())));
        }
        if (target instanceof Sheep sheep) {
            lines.add(line(sheep.isSheared() ? "sheared" : "wool"));
        }
        return lines;
    }

    private static Component line(String key, Object... args) {
        return Component.translatable("scan.otherside." + key, args);
    }
}
