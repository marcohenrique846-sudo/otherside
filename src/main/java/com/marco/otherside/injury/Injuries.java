package com.marco.otherside.injury;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.world.Senders;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Holder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.joml.Vector3f;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Wounds (1.41.0; since 1.99.0, without the combat mode, from bosses alone): a boss's blow wounds the part of the body it lands on (by its
 * height: head, torso or arms, legs, feet), worse with each blow (up to {@link InjuryData#MAX}). Wounds do not heal on
 * their own: a {@link BandageItem} heals the part it is put on (picked in its screen). Each wounded part bleeds where
 * everyone sees it and hinders:
 * <ul>
 *   <li>head: dizzy spells (nausea), at the worst also the sight going dark;</li>
 *   <li>torso: less maximum health;</li>
 *   <li>arms (the hands): weaker, slower blows and slower mining;</li>
 *   <li>legs: slower steps;</li>
 *   <li>feet: slower steps and lower jumps.</li>
 * </ul>
 * A part at the worst level bleeds: a little damage every few seconds (never below one heart). Death heals everything.
 */
public final class Injuries {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<InjuryData>> DATA = ATTACHMENTS.register("injuries",
            () -> AttachmentType.serializable(InjuryData::new).build());
    public static final ResourceKey<DamageType> BLEEDING = ResourceKey.create(Registries.DAMAGE_TYPE, id("bleeding"));

    public static final int BLEED_EVERY = 100;
    public static final int DIZZY_EVERY = 240;
    /** How long a bandage stays on the healed part (ticks). */
    public static final int BANDAGE_SHOWN = 2400;
    /** Per level of a wound. */
    public static final float TORSO_HEALTH = 2.0F;
    public static final float ARM_DAMAGE = 0.12F;
    public static final float ARM_SPEED = 0.08F;
    public static final float ARM_MINING = 0.15F;
    public static final float LEG_SPEED = 0.08F;
    public static final float FOOT_SPEED = 0.05F;
    public static final float FOOT_JUMP = 0.06F;

    private static final ResourceLocation HEALTH_ID = id("wound_torso");
    private static final ResourceLocation DAMAGE_ID = id("wound_arms_damage");
    private static final ResourceLocation ATTACK_SPEED_ID = id("wound_arms_speed");
    private static final ResourceLocation MINING_ID = id("wound_arms_mining");
    private static final ResourceLocation LEGS_ID = id("wound_legs");
    private static final ResourceLocation FEET_ID = id("wound_feet");
    private static final ResourceLocation JUMP_ID = id("wound_feet_jump");

    public static Consumer<Sync> clientSync = p -> {
    };

    private Injuries() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    /** Server to clients: a player's wounds (two bits a part) and which parts show a bandage. */
    public record Sync(int entityId, int levels, int bandaged) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("injury_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.entityId);
            buf.writeVarInt(p.levels);
            buf.writeVarInt(p.bandaged);
        }, buf -> new Sync(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        public int level(BodyPart part) {
            return InjuryData.unpack(this.levels, part);
        }

        public boolean bandaged(BodyPart part) {
            return (this.bandaged & 1 << part.ordinal()) != 0;
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Client to server: put the bandage in hand on {@code part}. */
    public record Bandage(int part) implements CustomPacketPayload {
        public static final Type<Bandage> TYPE = new Type<>(id("injury_bandage"));
        public static final StreamCodec<FriendlyByteBuf, Bandage> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeVarInt(p.part), buf -> new Bandage(buf.readVarInt()));

        @Override
        public Type<Bandage> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientSync.accept(p));
            registrar.playToServer(Bandage.TYPE, Bandage.CODEC, Injuries::handleBandage);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(Injuries::onDamage);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof Player other && e.getEntity() instanceof ServerPlayer watcher) {
                Senders.send(watcher, sync(other));
            }
        });
    }

    public static InjuryData of(Player player) {
        return player.getData(DATA);
    }

    static Sync sync(Player player) {
        InjuryData data = of(player);
        return new Sync(player.getId(), data.packedLevels(), data.bandageMask());
    }

    /** A boss's blow on a player wounds the part it lands on. */
    private static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker) || !Bestiary.isBoss(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(attacker.getType()))) {
            return;
        }
        float chance = 0.5F + event.getNewDamage() * 0.08F;
        if (player.getRandom().nextFloat() >= chance) {
            return;
        }
        Entity hitter = source.getDirectEntity() != null ? source.getDirectEntity() : attacker;
        double y = hitter == attacker ? attacker.getEyeY() - 0.25D : hitter.getY(0.5D);
        float height = (float) ((y - player.getY()) / player.getBbHeight()) + (player.getRandom().nextFloat() - 0.5F) * 0.3F;
        BodyPart part = BodyPart.at(height, player.getRandom().nextFloat());
        wound(player, part, event.getNewDamage() >= 6.0F ? 2 : 1);
    }

    /** Wounds {@code part} of {@code player} by {@code amount} levels (also the command and the tests). */
    public static void wound(ServerPlayer player, BodyPart part, int amount) {
        InjuryData data = of(player);
        int before = data.level(part);
        data.wound(part, amount);
        apply(player, data);
        if (data.level(part) > before && player.level() instanceof ServerLevel level) {
            double y = player.getY() + player.getBbHeight() * (part.low + part.high) * 0.5D;
            level.sendParticles(new DustParticleOptions(new Vector3f(0.55F, 0.0F, 0.02F), 1.1F), player.getX(), y, player.getZ(),
                    10 + 6 * data.level(part), 0.25D, 0.15D, 0.25D, 0.0D);
        }
    }

    /** Heals {@code part} with a bandage; false if it was not wounded. */
    public static boolean bandage(ServerPlayer player, BodyPart part) {
        InjuryData data = of(player);
        if (data.level(part) <= 0) {
            return false;
        }
        data.bandage(part, BANDAGE_SHOWN);
        apply(player, data);
        player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.9F, 1.3F);
        player.level().playSound(null, player, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, 1.1F);
        return true;
    }

    private static void handleBandage(Bandage bandage, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        BodyPart part = BodyPart.byIndex(bandage.part);
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BandageItem && !player.getCooldowns().isOnCooldown(stack.getItem())) {
                if (bandage(player, part)) {
                    stack.consume(1, player);
                    player.getCooldowns().addCooldown(stack.getItem(), BandageItem.COOLDOWN);
                }
                return;
            }
        }
    }

    static void tick(ServerPlayer player) {
        InjuryData data = of(player);
        for (BodyPart part : BodyPart.ALL) {
            if (data.bandaged[part.ordinal()] > 0 && --data.bandaged[part.ordinal()] == 0) {
                data.dirty = true;
            }
        }
        if (player.tickCount % 10 == 0) {
            apply(player, data);
        }
        if (!player.isCreative() && !player.isSpectator()) {
            int head = data.level(BodyPart.HEAD);
            if (head >= 2 && --data.dizzyIn <= 0) {
                data.dizzyIn = DIZZY_EVERY - head * 40;
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
                if (head >= InjuryData.MAX) {
                    player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, true));
                }
            }
            if (data.worst() >= InjuryData.MAX && --data.bleedIn <= 0) {
                data.bleedIn = BLEED_EVERY;
                if (player.getHealth() > 2.0F) {
                    player.hurt(bleeding(player), 1.0F);
                }
            }
        }
        if (data.dirty) {
            data.dirty = false;
            Senders.broadcast(player, sync(player));
        }
    }

    public static DamageSource bleeding(LivingEntity entity) {
        Holder<DamageType> type = entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLEEDING);
        return new DamageSource(type);
    }

    /** The wounds' hindrances as attribute modifiers (taken off when healed). */
    public static void apply(Player player, InjuryData data) {
        int torso = data.level(BodyPart.TORSO);
        int arms = data.level(BodyPart.ARMS);
        int legs = data.level(BodyPart.LEGS);
        int feet = data.level(BodyPart.FEET);
        set(player.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, -TORSO_HEALTH * torso, AttributeModifier.Operation.ADD_VALUE);
        set(player.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_ID, -ARM_DAMAGE * arms, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player.getAttribute(Attributes.ATTACK_SPEED), ATTACK_SPEED_ID, -ARM_SPEED * arms, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), MINING_ID, -ARM_MINING * arms, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player.getAttribute(Attributes.MOVEMENT_SPEED), LEGS_ID, -LEG_SPEED * legs, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player.getAttribute(Attributes.MOVEMENT_SPEED), FEET_ID, -FOOT_SPEED * feet, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player.getAttribute(Attributes.JUMP_STRENGTH), JUMP_ID, -FOOT_JUMP * feet, AttributeModifier.Operation.ADD_VALUE);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void set(AttributeInstance attribute, ResourceLocation id, float amount, AttributeModifier.Operation op) {
        if (attribute == null) {
            return;
        }
        if (amount == 0.0F) {
            attribute.removeModifier(id);
        } else {
            AttributeModifier now = attribute.getModifier(id);
            if (now == null || now.amount() != amount) {
                attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
            }
        }
    }
}
