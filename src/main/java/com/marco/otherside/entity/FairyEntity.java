package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.FairyFlight;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;


/**
 * The Fairy: a peaceful spirit orb (see the client's FairyRenderer) that floats by its owner's head (it never attacks). While it is with its owner
 * they may fly: 30 seconds from take-off, then, once they touch the ground, a 15 second recharge (see
 * {@link FairyFlight}, kept on the player). Placed on the ground or worn in the accessory panel's back slot.
 * Sneak + right-click with an empty hand puts a placed one back in the inventory.
 * <p>
 * At level 2 ({@link com.marco.otherside.accessory.AccessoryLevel}) it is the Dark Fairy: a darker orb with shadowy
 * sparkles, flight with no time limit, and while its owner flies a dark aura swirls around them.
 */
public class FairyEntity extends CompanionEntity {

    public static final int FLIGHT_TICKS = FairyFlight.FLIGHT_TICKS;
    public static final int RECHARGE_TICKS = FairyFlight.RECHARGE_TICKS;
    private static final EntityDataAccessor<Integer> FLIGHT_LEFT = SynchedEntityData.defineId(FairyEntity.class, EntityDataSerializers.INT);
    private static final DustParticleOptions PINK_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.6F, 0.95F), 0.8F);
    private static final DustParticleOptions BLUE_DUST = new DustParticleOptions(new Vector3f(0.45F, 0.85F, 1.0F), 0.8F);
    private static final DustParticleOptions PINK_DUST_SMALL = new DustParticleOptions(new Vector3f(1.0F, 0.7F, 0.97F), 0.45F);
    private static final DustParticleOptions BLUE_DUST_SMALL = new DustParticleOptions(new Vector3f(0.6F, 0.92F, 1.0F), 0.45F);
    // The Dark Fairy's colours: deep violet and near-black, and the aura's dust fading from violet into black
    private static final DustParticleOptions VIOLET_DUST = new DustParticleOptions(new Vector3f(0.45F, 0.14F, 0.66F), 0.8F);
    private static final DustParticleOptions SHADOW_DUST = new DustParticleOptions(new Vector3f(0.14F, 0.05F, 0.22F), 0.8F);
    private static final DustParticleOptions VIOLET_DUST_SMALL = new DustParticleOptions(new Vector3f(0.55F, 0.2F, 0.78F), 0.45F);
    private static final DustParticleOptions SHADOW_DUST_SMALL = new DustParticleOptions(new Vector3f(0.2F, 0.08F, 0.3F), 0.45F);
    private static final DustColorTransitionOptions AURA = new DustColorTransitionOptions(
            new Vector3f(0.5F, 0.16F, 0.75F), new Vector3f(0.05F, 0.0F, 0.08F), 0.9F);

    public FairyEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected ItemStack baseItem() {
        return new ItemStack(OtherSide.FAIRY.get());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLIGHT_LEFT, 0);
    }

    /** Synced: ticks of flight left while the owner is flying (the fairy glows brighter and flaps faster). */
    public int getFlightLeft() {
        return this.entityData.get(FLIGHT_LEFT);
    }

    public boolean isGrantingFlight() {
        return getFlightLeft() > 0;
    }

    /** The Dark Fairy: level 2 (synced). */
    public boolean isDark() {
        return getAccessoryLevel() >= 2;
    }

    @Override
    protected void registerGoals() {
        // Peaceful: no target goals, it only follows (movement in customServerAiStep)
    }

    // ---------------------------------------------------------------------
    // Following: flutters around its owner's head
    // ---------------------------------------------------------------------

    @Override
    protected Vec3 followSpot(LivingEntity owner) {
        double angle = (this.tickCount + this.getId() * 7) * 0.05D;
        Vec3 look = Vec3.directionFromRotation(0.0F, owner.getYRot());
        Vec3 left = new Vec3(look.z, 0.0D, -look.x);
        return owner.position().add(left.scale(0.75D + Math.sin(angle) * 0.15D)).add(look.scale(-0.3D + Math.cos(angle) * 0.25D))
                .add(0.0D, owner.getBbHeight() + 0.15D + Math.sin(angle * 2.3D) * 0.15D, 0.0D);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.isRemoved()) {
            return;
        }
        int left = 0;
        if (this.getOwner() instanceof ServerPlayer owner && owner.level() == this.level() && owner.isAlive()) {
            FairyFlight flight = FairyFlight.of(owner);
            flight.tick(owner, this);
            if (isDark()) {
                left = owner.getAbilities().flying && FairyFlight.hasFlight(owner) ? FLIGHT_TICKS : 0; // no countdown
            } else {
                left = flight.phase() == FairyFlight.Phase.FLYING ? flight.ticks() : 0;
            }
        }
        if (left != getFlightLeft()) {
            this.entityData.set(FLIGHT_LEFT, left);
        }
    }

    /** Summoned: tells its owner how to fly. */
    @Override
    public void onSummoned(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            showStatus(serverPlayer);
        }
    }

    @Override
    protected void onOwnerInteract(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            showStatus(serverPlayer);
        }
    }

    @Override
    protected void onEquippedInteract(Player player) {
        onOwnerInteract(player);
    }

    private void showStatus(ServerPlayer player) {
        FairyFlight flight = FairyFlight.of(player);
        switch (flight.phase()) {
            case READY -> player.displayClientMessage(Component.translatable("message.otherside.fairy_ready"), true);
            case FLYING -> player.displayClientMessage(Component.translatable("message.otherside.fairy_flying", flight.ticks() / 20), true);
            case LANDING -> player.displayClientMessage(Component.translatable("message.otherside.fairy_landing"), true);
            case RECHARGING -> {
                player.displayClientMessage(Component.translatable("message.otherside.fairy_recharging", (flight.ticks() + 19) / 20), true);
                this.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5F, 0.6F);
            }
        }
    }

    /** True while {@code player} may fly thanks to a fairy. */
    public static boolean hasFairyFlight(Player player) {
        return FairyFlight.hasFlight(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        // Put away, unequipped, destroyed or unloaded: without a fairy there is no flight
        if (!this.level().isClientSide && this.getOwner() instanceof ServerPlayer owner && !hasOtherFairy(owner)) {
            FairyFlight.of(owner).onFairyGone(owner, this);
        }
        super.remove(reason);
    }

    private boolean hasOtherFairy(ServerPlayer owner) {
        return hasFairy(owner, this);
    }

    /** True if a fairy of {@code owner} other than {@code except} is out near them. */
    public static boolean hasFairy(ServerPlayer owner, @javax.annotation.Nullable FairyEntity except) {
        return !owner.level().getEntitiesOfClass(FairyEntity.class, owner.getBoundingBox().inflate(TELEPORT_DISTANCE * 2.0D),
                f -> f != except && f.isAlive() && f.isOwnedBy(owner)).isEmpty();
    }

    // ---------------------------------------------------------------------
    // Client sparkles, sounds, persistence
    // ---------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            spawnOrbParticles();
        }
    }

    /**
     * Client: the orb's sparkle. Two motes spiral around it, glitter drifts off its surface and an occasional
     * spark rises from it; while the owner is flying it sheds more and leaves a glittering trail.
     */
    private void spawnOrbParticles() {
        boolean blessing = isGrantingFlight();
        boolean dark = isDark();
        double cx = this.getX();
        double cy = this.getY() + 0.3D;
        double cz = this.getZ();
        double angle = this.tickCount * (blessing ? 0.5D : 0.3D);
        for (int i = 0; i < 2; i++) {
            double a = angle + i * Math.PI;
            double r = 0.45D;
            this.level().addParticle(dark ? (i == 0 ? VIOLET_DUST_SMALL : SHADOW_DUST_SMALL) : (i == 0 ? PINK_DUST_SMALL : BLUE_DUST_SMALL),
                    cx + Math.cos(a) * r, cy + Math.sin(this.tickCount * 0.15D + i * Math.PI) * 0.2D, cz + Math.sin(a) * r, 0.0D, 0.0D, 0.0D);
        }
        if (this.random.nextInt(blessing ? 1 : 3) == 0) {
            double dx = this.random.nextGaussian();
            double dy = this.random.nextGaussian();
            double dz = this.random.nextGaussian();
            double len = Math.max(1.0E-3D, Math.sqrt(dx * dx + dy * dy + dz * dz));
            this.level().addParticle(dark ? (this.random.nextBoolean() ? VIOLET_DUST : SHADOW_DUST) : (this.random.nextBoolean() ? PINK_DUST : BLUE_DUST),
                    cx + dx / len * 0.22D, cy + dy / len * 0.22D, cz + dz / len * 0.22D, dx / len * 0.02D, dy / len * 0.02D - 0.01D, dz / len * 0.02D);
        }
        if (this.random.nextInt(blessing ? 4 : 12) == 0) {
            this.level().addParticle(dark ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.END_ROD, cx, cy, cz,
                    (this.random.nextDouble() - 0.5D) * 0.03D, 0.03D + this.random.nextDouble() * 0.02D, (this.random.nextDouble() - 0.5D) * 0.03D);
        }
        if (blessing && this.getDeltaMovement().lengthSqr() > 0.004D) {
            this.level().addParticle(dark ? ParticleTypes.SMOKE : ParticleTypes.WAX_OFF, cx, cy, cz, 0.0D, 0.0D, 0.0D);
        }
        if (dark && blessing && this.getOwner() instanceof Player owner) {
            spawnAura(owner);
        }
    }

    /**
     * Client: the Dark Fairy's aura around its owner in flight. Two strands of dust spiral up around them in opposite
     * directions, a ring turns at their feet, and now and then a wisp of void rises through it.
     */
    private void spawnAura(Player owner) {
        double t = this.tickCount;
        double h = owner.getBbHeight();
        for (int strand = 0; strand < 2; strand++) {
            double a = (strand == 0 ? t : -t) * 0.35D + strand * Math.PI;
            double y = ((t * 0.05D + strand * 0.5D) % 1.0D) * h;
            double r = 0.75D + Math.sin(t * 0.2D + strand) * 0.08D;
            this.level().addParticle(AURA, owner.getX() + Math.cos(a) * r, owner.getY() + y, owner.getZ() + Math.sin(a) * r, 0.0D, 0.01D, 0.0D);
        }
        double ring = t * 0.5D;
        for (int i = 0; i < 3; i++) {
            double a = ring + i * Math.PI * 2.0D / 3.0D;
            this.level().addParticle(SHADOW_DUST, owner.getX() + Math.cos(a) * 0.9D, owner.getY() + 0.05D, owner.getZ() + Math.sin(a) * 0.9D, 0.0D, 0.0D, 0.0D);
        }
        if (this.random.nextInt(3) == 0) {
            this.level().addParticle(ParticleTypes.REVERSE_PORTAL, owner.getX() + (this.random.nextDouble() - 0.5D) * 1.2D, owner.getY() + this.random.nextDouble() * h,
                    owner.getZ() + (this.random.nextDouble() - 0.5D) * 1.2D, 0.0D, 0.04D, 0.0D);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }
}
