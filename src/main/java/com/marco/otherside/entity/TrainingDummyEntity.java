package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Training Dummy: a straw dummy on a post, placed with its item. Hit it and it shows how much damage the hit did, a
 * number popping out of it for everyone around ({@link Hit}), and tells whoever hit it the hit, the total of the
 * current round and the damage per second (a round ends after {@link #ROUND} ticks without a hit). It never dies nor
 * moves: its health is put back after every hit and nothing pushes it. A player sneaking breaks it with a punch (it
 * drops as its item, except in creative).
 */
public class TrainingDummyEntity extends LivingEntity {

    /** Ticks without a hit before the count starts over. */
    public static final int ROUND = 100;
    private static final NonNullList<ItemStack> NOTHING = NonNullList.withSize(4, ItemStack.EMPTY);

    /** Client: a hit to show (set by the client setup). */
    public static Consumer<Hit> client = hit -> {
    };

    private float total;
    private long roundStart = -1L;
    private long lastHit;
    private float lastDealt;

    public TrainingDummyEntity(EntityType<? extends TrainingDummyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 1024.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(Hit.TYPE, Hit.CODEC, (payload, context) -> client.accept(payload)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // /kill, the void
            this.discard();
            return false;
        }
        if (source.is(net.minecraft.world.damagesource.DamageTypes.DROWN) || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            return false; // it does not breathe
        }
        if (source.getDirectEntity() instanceof Player player && player.isShiftKeyDown()) {
            this.breakApart(player);
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(source, amount);
        float dealt = Math.max(0.0F, before - this.getHealth());
        this.setHealth(this.getMaxHealth());
        this.record(source, dealt);
    }

    /** A hit of {@code dealt} damage: counted in the round, shown over the dummy and told to whoever hit it. */
    private void record(DamageSource source, float dealt) {
        long now = this.level().getGameTime();
        if (this.roundStart < 0L || now - this.lastHit > ROUND) {
            this.roundStart = now;
            this.total = 0.0F;
        }
        this.total += dealt;
        this.lastHit = now;
        this.lastDealt = dealt;
        PacketDistributor.sendToPlayersTrackingEntity(this, new Hit(this.getId(), dealt, source.getEntity() instanceof Player));
        if (source.getEntity() instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.otherside.dummy.hit", number(dealt), number(this.total), number(this.perSecond()))
                    .withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /** The damage per second of the round so far (over at least a second). */
    public float perSecond() {
        float seconds = Math.max(1.0F, (this.lastHit - this.roundStart) / 20.0F);
        return this.total / seconds;
    }

    /** The damage of the round so far (the hits less than {@link #ROUND} ticks apart). */
    public float total() {
        return this.total;
    }

    /** The damage of the last hit. */
    public float lastDealt() {
        return this.lastDealt;
    }

    public static String number(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /** Broken by a sneaking player: it drops as its item (not in creative), with a puff of straw. */
    public void breakApart(Player player) {
        if (this.level() instanceof ServerLevel world) {
            if (!player.getAbilities().instabuild) {
                this.spawnAtLocation(new ItemStack(OtherSide.TRAINING_DUMMY.get()));
            }
            world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), this.getX(), this.getY(0.6D), this.getZ(),
                    30, 0.25D, 0.5D, 0.25D, 0.05D);
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_STAND_BREAK, this.getSoundSource(), 1.0F, 0.8F);
        }
        this.discard();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(OtherSide.TRAINING_DUMMY.get());
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMOR_STAND_BREAK;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return NOTHING;
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    /** Server to client: dummy {@code entity} took {@code amount} damage ({@code byPlayer}: a player's hit). */
    public record Hit(int entity, float amount, boolean byPlayer) implements CustomPacketPayload {
        public static final Type<Hit> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "dummy_hit"));
        public static final StreamCodec<FriendlyByteBuf, Hit> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeFloat(p.amount);
                    buf.writeBoolean(p.byPlayer);
                },
                buf -> new Hit(buf.readVarInt(), buf.readFloat(), buf.readBoolean()));

        @Override
        public Type<Hit> type() {
            return TYPE;
        }
    }
}
