package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The Fountain Plaza's shopkeepers (1.68.0): one behind the counter of each stall, selling for emeralds (and buying a little
 * back). Their wares never run out. Each keeps to their stall, is never hurt (only /kill takes them away) and wears the coat of
 * their trade.
 */
public class PlazaMerchantEntity extends AbstractVillager implements VillagerDataHolder {

    private static final EntityDataAccessor<Integer> SHOP = SynchedEntityData.defineId(PlazaMerchantEntity.class, EntityDataSerializers.INT);
    /** How many times a trade can be made before it rests (it restocks every few minutes, and on each new talk after that). */
    public static final int STOCK = 64;

    /** The stalls: what each sells, the coat they wear and the colour of their awning. */
    public enum Shop {
        WEAPONS(VillagerProfession.WEAPONSMITH, 0xB02E26),
        MAGIC(VillagerProfession.CLERIC, 0x8932B8),
        EXPLORER(VillagerProfession.CARTOGRAPHER, 0x3C44AA),
        APOTHECARY(VillagerProfession.LEATHERWORKER, 0x80C71F),
        FOOD(VillagerProfession.BUTCHER, 0xF9801D),
        TECH(VillagerProfession.TOOLSMITH, 0x169C9C),
        // 1.80.0: the people of the hotel in the colossus
        RECEPTION(VillagerProfession.LIBRARIAN, 0xF4EFE4),
        BAKERY(VillagerProfession.FARMER, 0xD9A066),
        BAR(VillagerProfession.SHEPHERD, 0x7A4B2A),
        SWEETS(VillagerProfession.FLETCHER, 0xE8A0B8),
        // 1.83.0: the retro-future city's, who deal in Bytecoins
        SCRAPPER(VillagerProfession.MASON, 0xC07830),
        ARMORY(VillagerProfession.ARMORER, 0x30B8C8),
        CLINIC(VillagerProfession.CLERIC, 0xD848B0);

        /** Whether they deal in Bytecoins, in a window of their own. */
        public boolean bytecoins() {
            return this == SCRAPPER || this == ARMORY || this == CLINIC;
        }

        public final VillagerProfession profession;
        public final int color;

        Shop(VillagerProfession profession, int color) {
            this.profession = profession;
            this.color = color;
        }

        public String key() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("entity.otherside.plaza_merchant." + this.key());
        }

        public static Shop of(int i) {
            Shop[] all = values();
            return all[Math.floorMod(i, all.length)];
        }

        /** What the stall sells (and buys). */
        public List<MerchantOffer> offers() {
            return switch (this) {
                case WEAPONS -> List.of(
                        sell(() -> Items.IRON_SWORD, 1, 5),
                        sell(() -> Items.IRON_AXE, 1, 6),
                        sell(() -> Items.BOW, 1, 5),
                        sell(() -> Items.CROSSBOW, 1, 7),
                        sell(() -> Items.SHIELD, 1, 4),
                        sell(() -> Items.ARROW, 16, 1),
                        buy(Items.IRON_INGOT, 4, 1));
                case MAGIC -> List.of(
                        sell(OtherSide.SOUL::get, 4, 3),
                        sell(OtherSide.SOLID_SOUL::get, 1, 8),
                        sell(OtherSide.MYSTIC_SAP::get, 2, 4),
                        sell(OtherSide.FAIRY_CRYSTAL::get, 1, 6),
                        sell(() -> Items.EXPERIENCE_BOTTLE, 3, 2),
                        sell(() -> Items.LAPIS_LAZULI, 8, 1),
                        buy(Items.AMETHYST_SHARD, 6, 1));
                case EXPLORER -> List.of(
                        sell(OtherSide.STAR_ATLAS::get, 1, 10),
                        sell(OtherSide.GRAPPLING_HOOK::get, 1, 8),
                        sell(() -> Items.SPYGLASS, 1, 3),
                        sell(() -> Items.COMPASS, 1, 2),
                        sell(() -> Items.MAP, 1, 1),
                        sell(() -> Items.ENDER_PEARL, 2, 4),
                        buy(Items.LEATHER, 6, 1));
                case APOTHECARY -> List.of(
                        sellStack(() -> PotionContents.createItemStack(Items.POTION, Potions.HEALING), 3),
                        sellStack(() -> PotionContents.createItemStack(Items.POTION, Potions.REGENERATION), 5),
                        sell(() -> Items.GOLDEN_APPLE, 1, 6),
                        sell(() -> Items.HONEY_BOTTLE, 2, 1),
                        buy(Items.GLISTERING_MELON_SLICE, 2, 1));
                case FOOD -> List.of(
                        sell(com.marco.otherside.flora.Flora.BANANA::get, 6, 1),
                        sell(com.marco.otherside.flora.Flora.PINEAPPLE::get, 2, 1),
                        sell(() -> Items.BREAD, 6, 1),
                        sell(() -> Items.COOKED_BEEF, 4, 2),
                        sell(() -> Items.PUMPKIN_PIE, 3, 1),
                        sell(() -> Items.GOLDEN_CARROT, 4, 3),
                        sell(() -> Items.CAKE, 1, 3),
                        buy(Items.WHEAT, 20, 1),
                        buy(Items.CARROT, 22, 1));
                case RECEPTION -> List.of(
                        sell(() -> Items.WHITE_BED, 1, 4),
                        sell(() -> Items.CLOCK, 1, 2),
                        sell(() -> Items.LANTERN, 2, 1),
                        sell(() -> Items.WRITABLE_BOOK, 1, 2),
                        sell(() -> Items.RED_CARPET, 8, 1),
                        sell(() -> Items.MAP, 1, 1));
                case BAKERY -> List.of(
                        sell(() -> Items.BREAD, 8, 1),
                        sell(() -> Items.COOKIE, 8, 1),
                        sell(() -> Items.PUMPKIN_PIE, 2, 1),
                        sell(() -> Items.CAKE, 1, 3),
                        buy(Items.WHEAT, 20, 1),
                        buy(Items.SUGAR, 16, 1));
                case BAR -> List.of(
                        sell(() -> Items.HONEY_BOTTLE, 2, 1),
                        sell(() -> Items.MILK_BUCKET, 1, 2),
                        sellStack(() -> PotionContents.createItemStack(Items.POTION, Potions.NIGHT_VISION), 4),
                        sellStack(() -> PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS), 4),
                        sell(() -> Items.SWEET_BERRIES, 6, 1),
                        buy(Items.GLASS_BOTTLE, 8, 1));
                case SWEETS -> List.of(
                        sell(() -> Items.COOKIE, 12, 1),
                        sell(() -> Items.GLOW_BERRIES, 6, 1),
                        sell(() -> Items.HONEY_BOTTLE, 1, 1),
                        sell(() -> Items.GOLDEN_CARROT, 2, 2),
                        sell(() -> Items.GOLDEN_APPLE, 1, 6),
                        buy(Items.COCOA_BEANS, 12, 1));
                case TECH -> List.of(
                        sell(OtherSide.SOLAR_PANEL_ITEM::get, 1, 6),
                        sell(OtherSide.CABLE_ITEM::get, 8, 2),
                        sell(OtherSide.BASIC_PROCESSOR::get, 1, 5),
                        sell(OtherSide.BATTERY_PACK::get, 1, 8),
                        sell(OtherSide.SPEED_CHIP::get, 1, 10),
                        sell(OtherSide.ELECTRIC_FURNACE_ITEM::get, 1, 8),
                        buy(Items.REDSTONE, 16, 1));
                case SCRAPPER, ARMORY, CLINIC -> List.of();
            };
        }

        private static MerchantOffer sell(Supplier<? extends ItemLike> item, int count, int emeralds) {
            return sellStack(() -> new ItemStack(item.get(), count), emeralds);
        }

        private static MerchantOffer sellStack(Supplier<ItemStack> stack, int emeralds) {
            return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.empty(), stack.get(), STOCK, 0, 0.0F);
        }

        private static MerchantOffer buy(ItemLike item, int count, int emeralds) {
            return new MerchantOffer(new ItemCost(item, count), Optional.empty(), new ItemStack(Items.EMERALD, emeralds), STOCK, 0, 0.0F);
        }
    }

    @Nullable
    private Vec3 home;
    /** 1.80.0: which place of the colossus's hotel they keep ({@link com.marco.otherside.colossus.ColossusHotel#KEEPERS}), or -1. */
    private int slot = -1;
    /** 1.76.0: how near (blocks) a customer is greeted, and how far they must go to be said goodbye to. */
    public static final double GREET_RANGE = 6.0D;
    public static final double LEAVE_RANGE = 8.0D;
    // client: the tick a customer came near, and the tick they left (-1: neither)
    private int greetedAt = -1;
    private int leftAt = -1;

    public PlazaMerchantEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHOP, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F, 0.6F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    public Shop shop() {
        return Shop.of(this.entityData.get(SHOP));
    }

    public void setShop(Shop shop) {
        this.entityData.set(SHOP, shop.ordinal());
        this.offers = null;
        this.setCustomName(shop.title());
        this.setCustomNameVisible(true);
    }

    public void setHome(Vec3 home) {
        this.home = home;
    }

    /** Has them keep a place of the colossus's hotel: they go along with the colossus, standing where that place is. */
    public void keep(int slot) {
        this.slot = slot;
    }

    public int slot() {
        return this.slot;
    }

    /** Whether they stand in the colossus's hotel (and so go along with it). */
    public boolean onColossus() {
        return this.slot >= 0;
    }

    /** Where in the world the place they keep is now, and which way they face (a yaw). */
    private void carryWithColossus() {
        var keeper = com.marco.otherside.colossus.ColossusHotel.KEEPERS.get(this.slot);
        var frame = com.marco.otherside.colossus.ColossusWalk.frame(this.level().getGameTime());
        Vec3 at = frame.toWorld(keeper.u(), keeper.y(), keeper.v());
        float yaw = keeper.yaw() + (float) Math.toDegrees(frame.yaw());
        this.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
        if (this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), GREET_RANGE,
                net.minecraft.world.entity.EntitySelector.NO_SPECTATORS) == null) {
            this.yBodyRot = yaw;
        }
        // (two of one place: the one that came later goes)
        if (this.tickCount % 40 == 7) {
            for (PlazaMerchantEntity other : this.level().getEntitiesOfClass(PlazaMerchantEntity.class, this.getBoundingBox().inflate(4.0D),
                    m -> m != this && m.slot == this.slot && m.isAlive())) {
                if (other.getUUID().compareTo(this.getUUID()) < 0) {
                    this.discard();
                    return;
                }
            }
        }
    }

    @Override
    public VillagerData getVillagerData() {
        return new VillagerData(VillagerType.PLAINS, this.shop().profession, 5);
    }

    @Override
    public void setVillagerData(VillagerData data) {
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = this.getOffers();
        offers.clear();
        offers.addAll(this.shop().offers());
    }

    /** The trades are made again with full stock (they never run out for long). */
    public void restock() {
        for (MerchantOffer offer : this.getOffers()) {
            offer.resetUses();
        }
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.shop().bytecoins()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer customer) {
                com.marco.otherside.city.Bytecoins.open(customer, this.shop());
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (!this.isAlive() || this.isTrading() || player.isSecondaryUseActive()) {
            return super.mobInteract(player, hand);
        }
        if (hand == InteractionHand.MAIN_HAND && !this.level().isClientSide) {
            if (this.getOffers().isEmpty()) {
                return InteractionResult.CONSUME;
            }
            this.restock();
            this.setTradingPlayer(player);
            this.openTradingScreen(player, this.shop().title(), 1);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            tickGreeting();
        }
        if (!this.level().isClientSide) {
            Player near = this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), GREET_RANGE,
                    net.minecraft.world.entity.EntitySelector.NO_SPECTATORS);
            if (near != null) {
                this.getLookControl().setLookAt(near, 40.0F, 40.0F);
            }
        }
        if (!this.level().isClientSide && this.slot >= 0
                && this.slot < com.marco.otherside.colossus.ColossusHotel.KEEPERS.size()
                && com.marco.otherside.world.ColossusIsle.here(this.level())) {
            this.carryWithColossus();
        }
        if (!this.level().isClientSide && this.home != null && this.position().distanceToSqr(this.home) > 0.25D) {
            this.teleportTo(this.home.x, this.home.y, this.home.z);
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** 1.76.0: client: ticks since a customer came near (-1: nobody is). */
    public float greeting(float partial) {
        return this.greetedAt < 0 ? -1.0F : Math.max(0.0F, this.tickCount - this.greetedAt + partial);
    }

    /** Client: ticks since the customer left (-1: nobody has lately). */
    public float farewell(float partial) {
        return this.leftAt < 0 ? -1.0F : Math.max(0.0F, this.tickCount - this.leftAt + partial);
    }

    /** Client: notices customers coming and going (the greeting's animation, its sound and a few sparks). */
    private void tickGreeting() {
        boolean near = this.greetedAt >= 0;
        Player customer = this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), near ? LEAVE_RANGE : GREET_RANGE,
                net.minecraft.world.entity.EntitySelector.NO_SPECTATORS);
        if (customer != null && !near) {
            this.greetedAt = this.tickCount;
            this.leftAt = -1;
            this.level().playLocalSound(this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.VILLAGER_YES, this.getSoundSource(),
                    0.6F, 1.05F + this.random.nextFloat() * 0.15F, false);
        } else if (customer == null && near) {
            this.greetedAt = -1;
            this.leftAt = this.tickCount;
        }
        if (this.greetedAt < 0) {
            return;
        }
        int t = this.tickCount - this.greetedAt;
        var dust = new net.minecraft.core.particles.DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(this.shop().color).toVector3f(), 0.9F);
        if (t == 8) {
            // a little burst in the stall's colour as the hand goes up
            for (int i = 0; i < 14; i++) {
                double a = Math.PI * 2.0D * i / 14.0D;
                this.level().addParticle(dust, this.getX() + Math.cos(a) * 0.65D, this.getY() + 2.1D + Math.sin(a * 2.0D) * 0.1D,
                        this.getZ() + Math.sin(a) * 0.65D, 0.0D, 0.02D, 0.0D);
            }
        }
        // the trader of magic leaves sparks as their hands circle
        if (this.shop() == Shop.MAGIC && t >= 64 && (t - 64) % 90 >= 56 && t % 2 == 0) {
            this.level().addParticle(net.minecraft.core.particles.ParticleTypes.WITCH, this.getRandomX(0.7D), this.getY() + 1.9D,
                    this.getRandomZ(0.7D), 0.0D, 0.05D, 0.0D);
        }
    }

    /** 1.76.0: with a customer near, the keeper turns round to them, body and all, so the greeting is seen from the front. */
    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        Player customer = this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), GREET_RANGE,
                net.minecraft.world.entity.EntitySelector.NO_SPECTATORS);
        if (customer == null) {
            return super.tickHeadTurn(yRot, animStep);
        }
        float to = (float) (net.minecraft.util.Mth.atan2(customer.getZ() - this.getZ(), customer.getX() - this.getX())
                * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
        this.yBodyRot = net.minecraft.util.Mth.approachDegrees(this.yBodyRotO, to, 15.0F);
        this.yHeadRot = net.minecraft.util.Mth.approachDegrees(this.yHeadRotO, to, 20.0F);
        return animStep;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // nobody can hurt them, not even in creative (1.69.0); only /kill takes them away
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean yes) {
        return yes ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Shop", this.entityData.get(SHOP));
        tag.putInt("ColossusSlot", this.slot);
        if (this.home != null) {
            tag.putDouble("HomeX", this.home.x);
            tag.putDouble("HomeY", this.home.y);
            tag.putDouble("HomeZ", this.home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(SHOP, tag.getInt("Shop"));
        this.slot = tag.contains("ColossusSlot") ? tag.getInt("ColossusSlot") : -1;
        if (tag.contains("HomeX")) {
            this.home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        }
    }
}
