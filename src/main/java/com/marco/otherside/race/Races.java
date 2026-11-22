package com.marco.otherside.race;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Morph;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.joml.Vector3f;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The races. Everyone starts human; drinking the Vampire Blood ({@link VampireBloodItem}) makes a vampire: stronger
 * ({@link RaceSkill#FANGS}) and tougher ({@link RaceSkill#NIGHT_SKIN}) from then on, and with Blood (earned defeating
 * creatures) the vampire unlocks more in the F6 screen's Race tab: seeing in the dark, running faster at night, turning
 * into a bat for a few seconds (key B, through the {@link Morph} shapes, free of the necklace and the mana) and healing
 * with each blow. The race stays through death.
 */
public final class Races {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<RaceData>> DATA = ATTACHMENTS.register("race",
            () -> AttachmentType.serializable(RaceData::new).copyOnDeath().build());

    public static final float STRENGTH = 3.0F;
    public static final float ARMOR = 4.0F;
    public static final float TOUGHNESS = 2.0F;
    /** Night Stride: how much faster at night. */
    public static final float STRIDE = 0.2F;
    /** Blood Thirst: the share of a blow's damage healed. */
    public static final float THIRST = 0.2F;
    /** The bat form: how long it lasts, and the wait after it before the next (both in ticks). */
    public static final int BAT_TICKS = 200;
    public static final int BAT_COOLDOWN = 600;
    /** Blood for a creature defeated, a player, and for another Vampire Blood drunk. */
    public static final int BLOOD_PER_KILL = 1;
    public static final int BLOOD_PER_PLAYER = 3;
    public static final int BLOOD_PER_DRINK = 5;

    private static final ResourceLocation STRENGTH_ID = id("vampire_strength");
    private static final ResourceLocation ARMOR_ID = id("vampire_armor");
    private static final ResourceLocation TOUGHNESS_ID = id("vampire_toughness");
    private static final ResourceLocation KNOCKBACK_ID = id("vampire_knockback");
    private static final ResourceLocation STRIDE_ID = id("vampire_stride");

    public static Consumer<Sync> clientSync = p -> {
    };

    private Races() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    /** Server to client: the player's race, Blood, gifts unlocked (bits by ordinal) and the bat form's wait. */
    public record Sync(int race, int blood, int learned, int batCooldown) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("race_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.race);
            buf.writeVarInt(p.blood);
            buf.writeVarInt(p.learned);
            buf.writeVarInt(p.batCooldown);
        }, buf -> new Sync(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        public Race raceType() {
            return Race.byIndex(this.race);
        }

        public boolean has(RaceSkill skill) {
            return skill.race == this.raceType() && (skill.innate || (this.learned & 1 << skill.ordinal()) != 0);
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Client to server: unlock a gift ({@link #LEARN}) or take / leave the bat form ({@link #BAT}). */
    public record Action(int action, int skill) implements CustomPacketPayload {
        public static final int LEARN = 0;
        public static final int BAT = 1;
        public static final Type<Action> TYPE = new Type<>(id("race_action"));
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.action);
            buf.writeVarInt(p.skill);
        }, buf -> new Action(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientSync.accept(p));
            registrar.playToServer(Action.TYPE, Action.CODEC, Races::handleAction);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(Races::onDeath);
        NeoForge.EVENT_BUS.addListener(Races::onDamage);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> of(e.getEntity()).dirty = true);
    }

    public static RaceData of(Player player) {
        return player.getData(DATA);
    }

    public static boolean isVampire(Player player) {
        return of(player).race == Race.VAMPIRE;
    }

    private static void handleAction(Action action, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (action.action == Action.LEARN) {
            RaceSkill skill = RaceSkill.byIndex(action.skill);
            if (of(player).learn(skill)) {
                player.level().playSound(null, player, SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 0.5F, 1.6F);
            }
        } else if (action.action == Action.BAT) {
            bat(player);
        }
    }

    /** Makes {@code player} a vampire (the first Vampire Blood); another one only adds Blood. */
    public static void drink(ServerPlayer player) {
        RaceData data = of(player);
        ServerLevel level = player.serverLevel();
        if (data.race == Race.CYBER) {
            // the implants' metal rejects the blood
            player.displayClientMessage(Component.translatable("race.otherside.cyber_rejects_blood").withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, player, SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.6F, 1.4F);
            return;
        }
        if (data.race == Race.VAMPIRE) {
            data.addBlood(BLOOD_PER_DRINK);
            player.displayClientMessage(Component.translatable("race.otherside.more_blood", BLOOD_PER_DRINK).withStyle(ChatFormatting.DARK_RED), true);
            level.playSound(null, player, SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.8F, 0.6F);
            return;
        }
        data.setRace(Race.VAMPIRE);
        apply(player, data);
        player.heal(player.getMaxHealth());
        DustParticleOptions blood = new DustParticleOptions(new Vector3f(0.6F, 0.02F, 0.06F), 1.6F);
        level.sendParticles(blood, player.getX(), player.getY() + 1.0D, player.getZ(), 60, 0.5D, 0.8D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.4D, 0.7D, 0.4D, 0.02D);
        level.playSound(null, player, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.35F, 1.8F);
        level.playSound(null, player, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 0.8F, 0.7F);
        player.displayClientMessage(Component.translatable("race.otherside.became_vampire").withStyle(ChatFormatting.DARK_RED), false);
    }

    /** Sets {@code player}'s race (the command): their gifts follow at once. */
    public static void setRace(ServerPlayer player, Race race) {
        RaceData data = of(player);
        if (race == Race.HUMAN && Morph.isFree(player)) {
            Morph.revert(player);
        }
        data.setRace(race);
        apply(player, data);
        syncNow(player);
    }

    /** The bat form (key B): turns into a red bat for {@link #BAT_TICKS}, or back early if already one. */
    public static boolean bat(ServerPlayer player) {
        RaceData data = of(player);
        if (Morph.isFree(player)) {
            Morph.revert(player);
            return true;
        }
        if (!data.has(RaceSkill.BAT_FORM)) {
            player.displayClientMessage(Component.translatable("race.otherside.bat_locked").withStyle(ChatFormatting.DARK_RED), true);
            return false;
        }
        if (data.batCooldown > 0) {
            player.displayClientMessage(Component.translatable("race.otherside.bat_wait", (data.batCooldown + 19) / 20).withStyle(ChatFormatting.DARK_RED), true);
            return false;
        }
        if (Morph.isMorphed(player)) {
            return false; // already in another shape
        }
        Morph.becomeFree(player, BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.RED_BAT.get()), BAT_TICKS);
        data.batCooldown = BAT_TICKS + BAT_COOLDOWN;
        data.dirty = true;
        ServerLevel level = player.serverLevel();
        level.sendParticles(new DustParticleOptions(new Vector3f(0.45F, 0.0F, 0.05F), 1.2F), player.getX(), player.getY() + 0.8D, player.getZ(), 40, 0.5D, 0.6D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.6D, player.getZ(), 16, 0.4D, 0.4D, 0.4D, 0.02D);
        level.playSound(null, player, SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.0F, 0.8F);
        return true;
    }

    static void tick(ServerPlayer player) {
        RaceData data = of(player);
        if (data.batCooldown > 0) {
            data.batCooldown--;
            if (data.batCooldown == 0 || data.batCooldown % 20 == 0) {
                data.dirty = true;
            }
        }
        if (player.tickCount % 10 == 0) {
            apply(player, data);
        }
        if (data.has(RaceSkill.NIGHT_EYES) && player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
        }
        if (data.dirty) {
            syncNow(player);
        }
    }

    public static void syncNow(ServerPlayer player) {
        RaceData data = of(player);
        data.dirty = false;
        Sync sync = new Sync(data.race.ordinal(), data.blood, data.learnedMask(), data.batCooldown);
        if (player.connection != null && player.connection.hasChannel(Sync.TYPE)) {
            PacketDistributor.sendToPlayer(player, sync);
        }
    }

    /** The race's lasting gifts as attribute modifiers (taken off for a human). */
    static void apply(ServerPlayer player, RaceData data) {
        set(player.getAttribute(Attributes.ATTACK_DAMAGE), STRENGTH_ID, data.has(RaceSkill.FANGS) ? STRENGTH : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        boolean skin = data.has(RaceSkill.NIGHT_SKIN);
        set(player.getAttribute(Attributes.ARMOR), ARMOR_ID, skin ? ARMOR : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player.getAttribute(Attributes.ARMOR_TOUGHNESS), TOUGHNESS_ID, skin ? TOUGHNESS : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), KNOCKBACK_ID, skin ? 0.1F : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        boolean night = data.has(RaceSkill.NIGHT_STRIDE) && (player.level().isNight() || player.level().dimension() == com.marco.otherside.world.SpiritDimension.SPIRIT);
        set(player.getAttribute(Attributes.MOVEMENT_SPEED), STRIDE_ID, night ? STRIDE : 0.0F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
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

    /** A vampire who defeats a creature drinks its Blood. */
    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity() && isVampire(player)) {
            int blood = event.getEntity() instanceof Player ? BLOOD_PER_PLAYER : BLOOD_PER_KILL;
            of(player).addBlood(blood);
            player.displayClientMessage(Component.translatable("race.otherside.blood_gained", blood, of(player).blood).withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    /** Blood Thirst: a vampire's blows heal them a part of what they did. */
    private static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player
                && of(player).has(RaceSkill.BLOOD_THIRST) && event.getNewDamage() > 0.0F) {
            player.heal(event.getNewDamage() * THIRST);
            LivingEntity hurt = event.getEntity();
            if (hurt.level() instanceof ServerLevel level) {
                level.sendParticles(new DustParticleOptions(new Vector3f(0.7F, 0.02F, 0.05F), 0.9F),
                        hurt.getX(), hurt.getY(0.6D), hurt.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.0D);
            }
        }
    }
}
