package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Shapeshift spell ({@link Spell#MORPH}): with the Druid Gem Necklace worn, the caster becomes one of the creatures
 * they have defeated (the one chosen in the bestiary, or else the one defeated most) for {@link Spell#power} seconds:
 * its size (hitbox and eyes), its maximum health (as hurt as before, in proportion) and, drawn by the client, its look
 * and walk. A flying creature lets them fly, a water one
 * breathe under water and swim fast, a fireproof one shrug off fire. A shape costs {@link #DRAIN} mana a second (mana does
 * not refill meanwhile) and ends when the mana runs out. Bosses cannot be become. The shape menu (hold V) picks the
 * creature and turns into it at once ({@link Become}). Casting it again (free), taking the necklace off,
 * the time running out or dying turns them back.
 */
public final class Morph {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<Data>> DATA = ATTACHMENTS.register("morph", () -> AttachmentType.serializable(Data::new).build());

    /** Mana a second a shape costs while it lasts (mana does not refill meanwhile). */
    public static final float DRAIN = 1.0F;

    /** Client: the form of each player in sight (entity id), and the local player's chosen form. */
    public static final Map<Integer, ResourceLocation> CLIENT_FORMS = new HashMap<>();
    @Nullable
    public static ResourceLocation clientChosen;
    /** Client: ticks left in the local player's shape (counted down by the client). */
    public static int clientLeft;
    /** Client hook: a player's form changed (the renderer drops its stand-in). */
    public static java.util.function.IntConsumer clientChanged = id -> {
    };

    private Morph() {
    }

    /** A player's shapeshift: the form they are in (null: themselves), its time left and what it gives; the form chosen. */
    public static final class Data implements INBTSerializable<CompoundTag> {
        @Nullable
        ResourceLocation form;
        @Nullable
        ResourceLocation chosen;
        int left;
        boolean flies;
        boolean swims;
        boolean fireproof;
        /** Ticks toward the next second's mana. */
        int drainTicks;
        /** The flight was given by the form (taken back with it). */
        boolean gaveFlight;
        /** A race's shape (the vampire's bat): no necklace needed, no mana spent. */
        boolean free;
        boolean dirty = true;

        @Nullable
        public ResourceLocation form() {
            return this.form;
        }

        @Nullable
        public ResourceLocation chosen() {
            return this.chosen;
        }

        public int left() {
            return this.left;
        }

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            if (this.form != null) {
                tag.putString("form", this.form.toString());
                tag.putInt("left", this.left);
                tag.putBoolean("flies", this.flies);
                tag.putBoolean("swims", this.swims);
                tag.putBoolean("fireproof", this.fireproof);
                tag.putBoolean("gave_flight", this.gaveFlight);
                tag.putBoolean("free", this.free);
            }
            if (this.chosen != null) {
                tag.putString("chosen", this.chosen.toString());
            }
            return tag;
        }

        @Override
        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
            this.form = tag.contains("form") ? ResourceLocation.tryParse(tag.getString("form")) : null;
            this.chosen = tag.contains("chosen") ? ResourceLocation.tryParse(tag.getString("chosen")) : null;
            this.left = tag.getInt("left");
            this.flies = tag.getBoolean("flies");
            this.swims = tag.getBoolean("swims");
            this.fireproof = tag.getBoolean("fireproof");
            this.gaveFlight = tag.getBoolean("gave_flight");
            this.free = tag.getBoolean("free");
            this.dirty = true;
        }
    }

    /** Server to clients: {@code entity}'s form ("" for none). */
    public record Sync(int entity, String form, int left) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "morph_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeUtf(p.form);
                    buf.writeVarInt(p.left);
                },
                buf -> new Sync(buf.readVarInt(), buf.readUtf(), buf.readVarInt()));

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Both ways: the form chosen in the bestiary (client asks, server confirms; "" for none). */
    public record Choose(String form) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "morph_choose"));
        public static final StreamCodec<FriendlyByteBuf, Choose> CODEC = CustomPacketPayload.codec((p, buf) -> buf.writeUtf(p.form),
                buf -> new Choose(buf.readUtf()));

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /**
     * Client to server, from the shape menu: become {@code form} now ("" turns back). Changing from one shape to another
     * costs the spell's mana but has no cooldown.
     */
    public record Become(String form) implements CustomPacketPayload {
        public static final Type<Become> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "morph_become"));
        public static final StreamCodec<FriendlyByteBuf, Become> CODEC = CustomPacketPayload.codec((p, buf) -> buf.writeUtf(p.form),
                buf -> new Become(buf.readUtf()));

        @Override
        public Type<Become> type() {
            return TYPE;
        }
    }

    /** The shape menu's choice: turns back ({@code form} null), changes shape, or casts the spell into {@code form}. */
    public static boolean becomeFromMenu(ServerPlayer player, @Nullable ResourceLocation form) {
        if (form == null) {
            if (isMorphed(player)) {
                revert(player);
                Magic.sync(player);
                return true;
            }
            return false;
        }
        if (Bestiary.of(player).kills(form) <= 0 || !canBecome(player.level(), form)) {
            return false;
        }
        choose(player, form);
        MagicData magic = Magic.of(player);
        if (magic.level(Spell.MORPH) <= 0) {
            return false;
        }
        if (isMorphed(player)) {
            if (form.equals(formOf(player))) {
                return false;
            }
            if (!hasNecklace(player)) {
                return false;
            }
            if (magic.getMana() < Spell.MORPH.manaCost && !player.getAbilities().instabuild) {
                player.displayClientMessage(Component.translatable("message.otherside.no_mana").withStyle(ChatFormatting.AQUA), true);
                return false;
            }
            if (!player.getAbilities().instabuild) {
                magic.spend(Spell.MORPH.manaCost);
            }
            become(player, form, Math.round(Magic.power(player, Spell.MORPH, magic.level(Spell.MORPH)) * 20.0F));
            Magic.sync(player);
            return true;
        }
        magic.select(Spell.MORPH);
        return Magic.cast(player);
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (payload, context) -> context.enqueueWork(() -> {
                ResourceLocation form = payload.form().isEmpty() ? null : ResourceLocation.tryParse(payload.form());
                if (form == null) {
                    CLIENT_FORMS.remove(payload.entity());
                } else {
                    CLIENT_FORMS.put(payload.entity(), form);
                }
                if (payload.entity() == context.player().getId()) {
                    clientLeft = payload.left();
                }
                Entity entity = context.player().level().getEntity(payload.entity());
                if (entity != null) {
                    entity.refreshDimensions();
                }
                clientChanged.accept(payload.entity());
            }));
            registrar.playToServer(Become.TYPE, Become.CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    becomeFromMenu(player, payload.form().isEmpty() ? null : ResourceLocation.tryParse(payload.form()));
                }
            }));
            registrar.playBidirectional(Choose.TYPE, Choose.CODEC, (payload, context) -> context.enqueueWork(() -> {
                ResourceLocation form = payload.form().isEmpty() ? null : ResourceLocation.tryParse(payload.form());
                if (context.player() instanceof ServerPlayer player) {
                    choose(player, form);
                } else {
                    clientChosen = form;
                }
            }));
        });
        NeoForge.EVENT_BUS.addListener(Morph::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Morph::onSize);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
            if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer viewer) {
                send(viewer, new Sync(target.getId(), formOf(target) == null ? "" : formOf(target).toString(), 0));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> resync(e.getEntity()));
    }

    private static void resync(Player player) {
        if (player.hasData(DATA)) {
            of(player).dirty = true;
        }
        player.refreshDimensions();
    }

    public static Data of(Player player) {
        return player.getData(DATA);
    }

    /** The form {@code player} is in (null: none); on the client, as last sent. */
    @Nullable
    public static ResourceLocation formOf(Player player) {
        if (player.level().isClientSide) {
            return CLIENT_FORMS.get(player.getId());
        }
        return player.hasData(DATA) ? of(player).form : null;
    }

    public static boolean isMorphed(Player player) {
        return formOf(player) != null;
    }

    public static boolean hasNecklace(Player player) {
        return Accessories.of(player).getStackInSlot(Accessories.HEAD).is(OtherSide.DRUID_NECKLACE.get());
    }

    /** Whether a player can take the shape of {@code id}: a creature (not a player, not a boss: {@link Bestiary#BOSSES}). */
    public static boolean canBecome(Level level, @Nullable ResourceLocation id) {
        if (id == null) {
            return false;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null || type == EntityType.ENDER_DRAGON || type == EntityType.PLAYER || Bestiary.isBoss(id)) {
            return false; // no bosses
        }
        Entity sample = type.create(level);
        boolean mob = sample instanceof Mob;
        if (sample != null) {
            sample.discard();
        }
        return mob;
    }

    /** The form a cast turns {@code player} into: the chosen one, else the creature they defeated most (null: none). */
    @Nullable
    public static ResourceLocation formFor(ServerPlayer player) {
        Bestiary.Data bestiary = Bestiary.of(player);
        Data data = of(player);
        if (data.chosen != null && bestiary.kills(data.chosen) > 0 && canBecome(player.level(), data.chosen)) {
            return data.chosen;
        }
        ResourceLocation best = null;
        int most = 0;
        for (Map.Entry<ResourceLocation, Integer> entry : bestiary.met.entrySet()) {
            if (entry.getValue() > most && canBecome(player.level(), entry.getKey())) {
                best = entry.getKey();
                most = entry.getValue();
            }
        }
        return best;
    }

    /** The bestiary's choice: a defeated creature to become next time (null clears it). */
    public static void choose(ServerPlayer player, @Nullable ResourceLocation form) {
        if (form != null && (Bestiary.of(player).kills(form) <= 0 || !canBecome(player.level(), form))) {
            return;
        }
        of(player).chosen = form;
        send(player, new Choose(form == null ? "" : form.toString()));
    }

    /** Casting the spell: turns back if in a form, else into {@link #formFor}. Returns whether anything happened. */
    public static boolean cast(ServerPlayer player, int level) {
        if (isMorphed(player)) {
            revert(player);
            return true;
        }
        ResourceLocation form = formFor(player);
        if (form == null) {
            player.displayClientMessage(Component.translatable("message.otherside.morph_none").withStyle(ChatFormatting.GREEN), true);
            return false;
        }
        become(player, form, Math.round(Magic.power(player, Spell.MORPH, level) * 20.0F));
        return true;
    }

    /** Turns {@code player} into {@code form} for {@code ticks}. */
    public static void become(ServerPlayer player, ResourceLocation form, int ticks) {
        Data data = of(player);
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(form);
        Entity sample = type.create(player.level());
        data.form = form;
        data.left = ticks;
        data.flies = sample instanceof net.minecraft.world.entity.animal.FlyingAnimal || sample instanceof FlyingMob
                || sample instanceof net.minecraft.world.entity.ambient.Bat || sample instanceof net.minecraft.world.entity.monster.Blaze
                || sample instanceof net.minecraft.world.entity.monster.Vex || sample instanceof net.minecraft.world.entity.boss.wither.WitherBoss;
        data.swims = sample instanceof net.minecraft.world.entity.animal.WaterAnimal || sample instanceof net.minecraft.world.entity.monster.Guardian
                || sample instanceof net.minecraft.world.entity.animal.axolotl.Axolotl
                || sample instanceof net.minecraft.world.entity.LivingEntity living && living.canBreatheUnderwater();
        data.fireproof = type.fireImmune();
        float health = sample instanceof net.minecraft.world.entity.LivingEntity living ? living.getMaxHealth() : 0.0F;
        if (sample != null) {
            sample.discard();
        }
        setHealth(player, health);
        if (data.flies && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
            data.gaveFlight = true;
        }
        data.dirty = true;
        player.refreshDimensions();
        puff(player, 0x5FE87A);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9F, 1.3F);
        player.displayClientMessage(Component.translatable("message.otherside.morph_into", type.getDescription(), ticks / 20).withStyle(ChatFormatting.GREEN), true);
    }

    /** A race's shape ({@code form} for {@code ticks}): it needs no necklace and spends no mana. */
    public static void becomeFree(ServerPlayer player, ResourceLocation form, int ticks) {
        become(player, form, ticks);
        of(player).free = true;
    }

    /** Whether {@code player} is in a race's shape (server side). */
    public static boolean isFree(Player player) {
        return player.hasData(DATA) && of(player).form != null && of(player).free;
    }

    /** Turns {@code player} back into themselves. */
    public static void revert(ServerPlayer player) {
        Data data = of(player);
        if (data.form == null) {
            return;
        }
        data.form = null;
        data.left = 0;
        data.free = false;
        if (data.gaveFlight) {
            data.gaveFlight = false;
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
        data.flies = data.swims = data.fireproof = false;
        setHealth(player, 0.0F);
        data.dirty = true;
        player.refreshDimensions();
        puff(player, 0xB8F0C8);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    /** The modifier that gives a shapeshifted player their creature's maximum health. */
    public static final ResourceLocation HEALTH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "morph_health");

    /**
     * Gives {@code player} a maximum health of {@code health} (0: their own again), keeping how hurt they are: at half
     * health as a player, half health as the creature.
     */
    static void setHealth(ServerPlayer player, float health) {
        var attribute = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        float share = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
        attribute.removeModifier(HEALTH);
        if (health > 0.0F) {
            double own = attribute.getValue();
            attribute.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(HEALTH, health - own,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        }
        player.setHealth(Math.max(1.0F, share * player.getMaxHealth()));
    }

    private static void puff(ServerPlayer player, int color) {
        ServerLevel level = player.serverLevel();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F), 1.4F);
        level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.6D, player.getZ(), 20, 0.4D, 0.5D, 0.4D, 0.04D);
        level.sendParticles(dust, player.getX(), player.getY() + 0.8D, player.getZ(), 30, 0.5D, 0.6D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.5D, 0.6D, 0.5D, 0.0D);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(DATA)) {
            return;
        }
        Data data = of(player);
        if (data.form != null) {
            MagicData magic = Magic.of(player);
            if (!data.free && ++data.drainTicks >= 20 && !player.getAbilities().instabuild) {
                data.drainTicks = 0;
                // the shape costs mana while it lasts
                magic.setMana(magic.getMana() - DRAIN);
                Magic.sync(player);
            }
            if (!player.isAlive() || (!data.free && !hasNecklace(player)) || --data.left <= 0) {
                revert(player);
            } else if (!data.free && magic.getMana() < 0.01F && !player.getAbilities().instabuild) {
                revert(player);
                player.displayClientMessage(Component.translatable("message.otherside.morph_no_mana").withStyle(ChatFormatting.AQUA), true);
            } else {
                if (data.swims) {
                    player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, true, false, true));
                    if (player.isInWater()) {
                        player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, true, false, true));
                    }
                }
                if (data.fireproof) {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, true, false, true));
                }
                if (data.flies && !player.getAbilities().mayfly && !Grounding.noFlight(player)) {
                    player.getAbilities().mayfly = true;
                    player.onUpdateAbilities();
                    data.gaveFlight = true;
                }
                if (data.left == 100 && !data.free) {
                    player.displayClientMessage(Component.translatable("message.otherside.morph_ending").withStyle(ChatFormatting.GREEN), true);
                }
            }
        }
        if (data.dirty) {
            data.dirty = false;
            Sync sync = new Sync(player.getId(), data.form == null ? "" : data.form.toString(), data.left);
            send(player, sync);
            for (ServerPlayer viewer : player.serverLevel().players()) {
                if (viewer != player && viewer.distanceToSqr(player) < 128.0D * 128.0D) {
                    send(viewer, sync);
                }
            }
            send(player, new Choose(data.chosen == null ? "" : data.chosen.toString()));
        }
    }

    private static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            player.connection.send(payload);
        }
    }

    /** A player in a form has its size (and eye height). */
    private static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ResourceLocation form = formOf(player);
        if (form != null) {
            BuiltInRegistries.ENTITY_TYPE.getOptional(form).ifPresent(type -> event.setNewSize(type.getDimensions()));
        }
    }
}
