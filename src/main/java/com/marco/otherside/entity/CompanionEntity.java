package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Base of the pet companions summoned from an item (Ancient Sword, Fairy): a small spectral flyer that hovers by
 * its owner, passes through walls and players, blinks back when left behind, cannot be hurt by its owner and
 * turns back into its item when put away (sneak + right-click with an empty hand) or destroyed.
 * <p>
 * When summoned by an accessory slot it is "equipped": bound to the slot (it vanishes when unequipped and is
 * summoned again when missing), never saved, never hurt and never dropped as an item.
 */
public abstract class CompanionEntity extends TamableAnimal {

    /** Beyond this distance from its owner the companion blinks back to them. */
    public static final double TELEPORT_DISTANCE = 16.0D;

    /** Synced: the accessory level (the client draws a levelled companion differently). */
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);

    /** Summoned by an accessory slot (server only; never saved). */
    private boolean equipped;
    /** Level and experience: its own when set free on the ground, a copy of its slot's stack while equipped. */
    private AccessoryLevel progress = AccessoryLevel.DEFAULT;

    protected CompanionEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public boolean isEquipped() {
        return this.equipped;
    }

    public void setEquipped(boolean equipped) {
        this.equipped = equipped;
        if (equipped) {
            this.setInvulnerable(true);
        }
    }

    /** The item this companion was summoned from (returned on recall or death). */
    protected abstract ItemStack baseItem();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEVEL, 1);
    }

    /** Accessory level (synced to the client). */
    public int getAccessoryLevel() {
        return this.entityData.get(LEVEL);
    }

    public AccessoryLevel getProgress() {
        return this.progress;
    }

    /** The item whose levels this companion follows. */
    public Item getProgressItem() {
        return baseItem().getItem();
    }

    public void setProgress(AccessoryLevel progress) {
        this.progress = progress;
        if (this.getAccessoryLevel() != progress.level()) {
            this.entityData.set(LEVEL, progress.level());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AccessoryLevel", this.progress.level());
        tag.putInt("AccessoryXp", this.progress.xp());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AccessoryLevel")) {
            setProgress(new AccessoryLevel(Math.max(1, tag.getInt("AccessoryLevel")), Math.max(0, tag.getInt("AccessoryXp"))));
        }
    }

    /** Called each server tick while following an owner (not staying); default: hover at the follow spot. */
    protected void tickFollowing(ServerLevel level, LivingEntity owner) {
        hoverAt(followSpot(owner), this.distanceToSqr(owner) > 36.0D ? 0.7D : 0.4D);
        face(owner.getYRot(), 0.0F);
    }

    /** Called right after the companion is summoned from its item by {@code player}. */
    public void onSummoned(Player player) {
    }

    /** Called when the owner right-clicks it (not sneaking with an empty hand); default: stay / follow. */
    protected void onOwnerInteract(Player player) {
        boolean stay = !this.isOrderedToSit();
        if (stay && !this.level().noCollision(this)) {
            // Told to stay while drifting through a wall: put it at the owner's feet instead
            this.moveTo(player.getX(), player.getY(), player.getZ(), this.getYRot(), 0.0F);
        }
        this.setOrderedToSit(stay);
        this.setInSittingPose(stay);
        this.setTarget(null);
        this.playSound(stay ? SoundEvents.ANVIL_LAND : SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5F, stay ? 1.6F : 1.2F);
        player.displayClientMessage(Component.translatable(stay ? "message.otherside.familiar_stay" : "message.otherside.familiar_follow"), true);
    }

    /** Where it hovers relative to its owner; default: behind the right shoulder. */
    protected Vec3 followSpot(LivingEntity owner) {
        Vec3 look = Vec3.directionFromRotation(0.0F, owner.getYRot());
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        return owner.position().add(right.scale(0.9D)).add(look.scale(-0.5D)).add(0.0D, 0.9D, 0.0D);
    }

    // ---------------------------------------------------------------------
    // Server AI
    // ---------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        if (this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.0F);
        }
        LivingEntity owner = this.getOwner();
        if (this.equipped && (owner == null || !Accessories.isLinked(owner, this))) {
            this.discard(); // unequipped, owner gone or in another dimension: the slot summons a new one
            return;
        }
        if (this.isOrderedToSit() || owner == null) {
            this.setTarget(null);
            onResting(level);
            stayPlanted(level);
            return;
        }
        if (this.distanceToSqr(owner) > TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
            blinkTo(level, followSpot(owner));
            return;
        }
        tickFollowing(level, owner);
    }

    /** Called while staying (or ownerless), before it settles on the ground. */
    protected void onResting(ServerLevel level) {
    }

    /** Ordered to stay (or ownerless): sinks to the ground and settles there. */
    private void stayPlanted(ServerLevel level) {
        BlockPos below = this.blockPosition().below();
        boolean grounded = this.onGround() || !level.getBlockState(below).getCollisionShape(level, below).isEmpty() && this.getY() - below.getY() <= 1.05D;
        this.setDeltaMovement(grounded ? Vec3.ZERO : new Vec3(0.0D, -0.15D, 0.0D));
    }

    protected void blinkTo(ServerLevel level, Vec3 spot) {
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.6D, this.getZ(), 8, 0.1D, 0.3D, 0.1D, 0.02D);
        this.teleportTo(spot.x, spot.y, spot.z);
        this.setDeltaMovement(Vec3.ZERO);
        level.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 0.6D, spot.z, 8, 0.1D, 0.3D, 0.1D, 0.02D);
        this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.4F);
    }

    protected void hoverAt(Vec3 dest, double speed) {
        Vec3 delta = dest.subtract(this.position());
        double len = delta.length();
        Vec3 wanted = len > speed ? delta.scale(speed / len) : delta;
        this.setDeltaMovement(this.getDeltaMovement().scale(0.5D).add(wanted.scale(0.5D)));
    }

    protected void faceTowards(Vec3 point) {
        Vec3 d = point.subtract(this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D));
        double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
        face((float) (Mth.atan2(d.z, d.x) * (180.0D / Math.PI)) - 90.0F, (float) -(Mth.atan2(d.y, horizontal) * (180.0D / Math.PI)));
    }

    protected void face(float yaw, float pitch) {
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot(pitch);
    }

    // ---------------------------------------------------------------------
    // Interaction: owner's right-click, put back in the inventory
    // ---------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (this.equipped) {
            onEquippedInteract(player);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            recall(player);
            return InteractionResult.SUCCESS;
        }
        onOwnerInteract(player);
        return InteractionResult.SUCCESS;
    }

    /** Owner's right-click while equipped (it always follows; it is put away by unequipping it). */
    protected void onEquippedInteract(Player player) {
        player.displayClientMessage(Component.translatable("message.otherside.companion_equipped"), true);
    }

    /** Turns back into its item in the owner's inventory (or at their feet). */
    public void recall(Player player) {
        ItemStack stack = toItem();
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.6D, this.getZ(), 10, 0.15D, 0.4D, 0.15D, 0.03D);
        }
        this.playSound(SoundEvents.ITEM_PICKUP, 0.8F, 0.8F);
        this.discard();
    }

    protected ItemStack toItem() {
        ItemStack stack = baseItem();
        if (this.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        }
        if (!this.progress.equals(AccessoryLevel.DEFAULT)) {
            stack.set(OtherSide.ACCESSORY_LEVEL.get(), this.progress); // the level goes back into the item
        }
        return stack;
    }

    // ---------------------------------------------------------------------
    // Damage & death: never hurt by its owner; when destroyed it falls back as an item
    // ---------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.equipped && !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return false;
        }
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) {
            return false; // passes through blocks and crowds
        }
        if (!source.is(DamageTypes.GENERIC_KILL) && source.getEntity() != null && source.getEntity() == this.getOwner()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (!this.equipped) {
            this.spawnAtLocation(toItem()); // an equipped one's item is still in the slot
        }
    }

    @Override
    public void tick() {
        // Spectral: flies through walls and players (it only touches the ground when told to stay)
        this.noPhysics = !this.isInSittingPose();
        super.tick();
    }

    @Override
    public boolean shouldBeSaved() {
        return !this.equipped && super.shouldBeSaved();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
        // Never shoves its owner (or anyone) around
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    // ---------------------------------------------------------------------
    // Animal plumbing (companions do not breed or eat)
    // ---------------------------------------------------------------------

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return false;
    }
}
