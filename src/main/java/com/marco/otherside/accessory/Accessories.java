package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.CompanionEntity;
import com.marco.otherside.item.CompanionItem;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Accessory slots: the panel beside the inventory. Each slot takes the items of one tag:
 * <ul>
 *   <li>Back ({@link #BACK}): Fairy, Tentacle Pack, Bat Wings or Battery Pack (one at a time; the Battery Pack powers
 *       the Energy Form, {@link ElectricForm}).</li>
 *   <li>Blade ({@link #BLADE}): Ancient Sword.</li>
 *   <li>Grimoire ({@link #GRIMOIRE}, the book symbol): a grimoire (see {@link com.marco.otherside.magic.Magic}).</li>
 * </ul>
 * An equipped companion item keeps its companion beside the player (summoned by the slot, gone when unequipped);
 * the Tentacle Pack gives speed, step height, wall climbing and a raised stance; the Bat Wings give the fairy's
 * flight (same 30 s / 15 s timers) and, with the sprint key in the air, an elytra glide.
 */
public final class Accessories {

    public static final int BACK = 0;
    public static final int BLADE = 1;
    /** Shown first in the panel, but the last index so saves from before it keep their slots. */
    public static final int HEAD = 2;
    /** Shown last in the panel (the book symbol). */
    public static final int GRIMOIRE = 3;
    public static final int SLOTS = 4;

    public static final TagKey<Item> BACK_ITEMS = ItemTags.create(rl("accessories/back"));
    public static final TagKey<Item> BLADE_ITEMS = ItemTags.create(rl("accessories/blade"));
    public static final TagKey<Item> HEAD_ITEMS = ItemTags.create(rl("accessories/head"));
    public static final TagKey<Item> GRIMOIRE_ITEMS = ItemTags.create(rl("accessories/grimoire"));

    public static final ResourceLocation PACK_SPEED = rl("tentacle_pack_speed");
    public static final ResourceLocation PACK_STEP = rl("tentacle_pack_step");
    public static final ResourceLocation PACK_LIFT = rl("tentacle_pack_lift");
    /** Flight given by the Bat Wings while worn: no time limit (the fairy's blessing has its own modifier and timers). */
    public static final ResourceLocation WINGS_FLIGHT = rl("bat_wings_flight");
    /** Speed (blocks per tick, along the look) added by the beat that opens a bat-wing glide. */
    public static final double GLIDE_BOOST = 0.7D;
    /** 1.106.0: the same for wings that only glide. */
    public static final double GLIDE_HOP = 0.35D;
    /** Speed added each tick of a bat-wing glide by the wings beating, up to {@link #GLIDE_TOP_SPEED}. */
    public static final double GLIDE_THRUST = 0.04D;
    /** Fastest a bat-wing glide gets on its own (a firework rocket reaches about 1.7). */
    public static final double GLIDE_TOP_SPEED = 1.6D;
    public static final double PACK_SPEED_BONUS = 0.3D;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<AccessoryInventory>> INVENTORY = ATTACHMENTS.register("accessories",
            () -> AttachmentType.serializable(AccessoryInventory::new).copyOnDeath().build());
    public static final Supplier<AttachmentType<FairyFlight>> FAIRY_FLIGHT = ATTACHMENTS.register("fairy_flight",
            () -> AttachmentType.serializable(FairyFlight::new).copyOnDeath().build());

    private Accessories() {
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(Accessories::registerPayloads);
        NeoForge.EVENT_BUS.addListener(Accessories::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Accessories::onDrops);
        NeoForge.EVENT_BUS.addListener(Accessories::onFall);
        NeoForge.EVENT_BUS.addListener(Accessories::onStartTracking);
        NeoForge.EVENT_BUS.addListener(Accessories::onLogin);
        NeoForge.EVENT_BUS.addListener(Accessories::onRespawn);
        NeoForge.EVENT_BUS.addListener(Accessories::onChangedDimension);
    }

    public static AccessoryInventory of(Player player) {
        return player.getData(INVENTORY);
    }

    /** Whether {@code stack} goes in accessory slot {@code slot}. */
    public static boolean fits(int slot, ItemStack stack) {
        return switch (slot) {
            case BACK -> stack.is(BACK_ITEMS);
            case BLADE -> stack.is(BLADE_ITEMS);
            case HEAD -> stack.is(HEAD_ITEMS);
            case GRIMOIRE -> stack.is(GRIMOIRE_ITEMS);
            default -> false;
        };
    }

    public static boolean hasTentaclePack(Player player) {
        return of(player).getStackInSlot(BACK).is(OtherSide.TENTACLE_PACK.get());
    }

    public static boolean hasEtherealGoggles(Player player) {
        return of(player).getStackInSlot(HEAD).is(OtherSide.ETHEREAL_GOGGLES.get());
    }

    public static boolean hasXRayMonocle(Player player) {
        return of(player).getStackInSlot(HEAD).is(OtherSide.XRAY_MONOCLE.get());
    }

    /** The level of the X-Ray Vision worn (0: none worn). */
    public static int xRayLevel(Player player) {
        ItemStack head = of(player).getStackInSlot(HEAD);
        return head.is(OtherSide.XRAY_MONOCLE.get()) ? AccessoryLevel.of(head).level() : 0;
    }

    /** The grimoire equipped (empty if none). */
    public static ItemStack grimoire(Player player) {
        return of(player).getStackInSlot(GRIMOIRE);
    }

    public static boolean hasBatteryPack(Player player) {
        return of(player).getStackInSlot(BACK).is(OtherSide.BATTERY_PACK.get());
    }

    /** Client: the local player's Energy Form as they asked for it (the server confirms with its next sync). */
    public static void setElectric(Player player, boolean electric) {
        of(player).electric = electric;
    }

    /** 1.102.0: whether something hangs on {@code player}'s back where a cape would (wings, a pack; the Fairy flies beside them). */
    public static boolean coversBack(Player player) {
        ItemStack back = of(player).getStackInSlot(BACK);
        return !back.isEmpty() && !back.is(OtherSide.FAIRY.get());
    }

    public static boolean hasBatWings(Player player) {
        return of(player).getStackInSlot(BACK).is(OtherSide.BAT_WINGS.get());
    }

    /** Wings that fly and glide: the Bat Wings or (1.58.0) the Seraph Wing. */
    public static boolean hasWings(Player player) {
        return hasBatWings(player) || SeraphWing.worn(player);
    }

    /** 1.106.0: wings that fly: the Seraph Wing, or Bat Wings roused with Vesperite at the Soul Bench (the others only glide). */
    public static boolean canFly(Player player) {
        return hasBatWings(player) && roused(of(player).getStackInSlot(BACK)) || SeraphWing.worn(player);
    }

    public static boolean roused(ItemStack wings) {
        return Boolean.TRUE.equals(wings.get(com.marco.otherside.item.Curios.ROUSED.get()));
    }

    /** Fastest a glide gets on the wings worn. */
    public static double glideTopSpeed(Player player) {
        return SeraphWing.worn(player) ? SeraphWing.TOP_SPEED : GLIDE_TOP_SPEED;
    }

    /** True while {@code player} glides on their bat wings. */
    public static boolean isGliding(Player player) {
        return of(player).gliding;
    }

    /** The accessory slot of {@code owner} that keeps {@code companion} summoned, or -1. */
    public static int slotOf(Player owner, CompanionEntity companion) {
        UUID[] linked = of(owner).companions;
        for (int i = 0; i < linked.length; i++) {
            if (companion.getUUID().equals(linked[i])) {
                return i;
            }
        }
        return -1;
    }

    /** True if {@code companion} is the one an accessory slot of {@code owner} keeps summoned. */
    public static boolean isLinked(LivingEntity owner, CompanionEntity companion) {
        return owner instanceof Player player && Arrays.asList(of(player).companions).contains(companion.getUUID());
    }

    // ---------------------------------------------------------------------
    // Server: per-tick effects of what is equipped
    // ---------------------------------------------------------------------

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /** Keeps companions, tentacle pack bonuses and client copies in line with the equipped accessories. */
    public static void tick(ServerPlayer player) {
        AccessoryInventory inv = of(player);
        tickCompanion(player, inv, BACK);
        tickCompanion(player, inv, BLADE);
        tickTentaclePack(player, inv);
        tickBatWings(player, inv);
        SeraphWing.tick(player);
        ElectricForm.tick(player, inv);
        XRayVision.tick(player);
        syncIfChanged(player, inv);
    }

    private static void tickCompanion(ServerPlayer player, AccessoryInventory inv, int slot) {
        ItemStack stack = inv.getStackInSlot(slot);
        EntityType<? extends CompanionEntity> type = stack.getItem() instanceof CompanionItem item ? item.companionType() : null;
        ServerLevel level = player.serverLevel();
        UUID id = inv.companions[slot];
        Entity linked = id != null ? level.getEntity(id) : null;
        if (type == null || !player.isAlive() || player.isSpectator()) {
            if (linked != null) {
                linked.discard();
            }
            inv.companions[slot] = null;
            return;
        }
        if (linked instanceof CompanionEntity companion && companion.isAlive() && companion.getType() == type) {
            companion.setProgress(AccessoryLevel.of(stack)); // a level gained (or bribed) shows at once
            return;
        }
        if (linked != null) {
            linked.discard();
        }
        CompanionEntity companion = type.create(level);
        if (companion == null) {
            return;
        }
        Vec3 at = player.position().add(0.0D, player.getBbHeight() * 0.7D, 0.0D);
        companion.moveTo(at.x, at.y, at.z, player.getYRot(), 0.0F);
        companion.setTame(true, false);
        companion.setOwnerUUID(player.getUUID());
        companion.setEquipped(true);
        companion.setProgress(AccessoryLevel.of(stack));
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name != null) {
            companion.setCustomName(name);
        }
        level.addFreshEntity(companion);
        inv.companions[slot] = companion.getUUID();
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 12, 0.2D, 0.3D, 0.2D, 0.04D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private static void tickTentaclePack(ServerPlayer player, AccessoryInventory inv) {
        boolean pack = inv.getStackInSlot(BACK).is(OtherSide.TENTACLE_PACK.get());
        if (!pack || player.isSpectator()) {
            inv.lifted = false;
        }
        toggle(player, Attributes.MOVEMENT_SPEED, PACK_SPEED, PACK_SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, pack);
        toggle(player, Attributes.STEP_HEIGHT, PACK_STEP, 0.5D, AttributeModifier.Operation.ADD_VALUE, pack);
        // Raised on the tentacles: the client holds the height itself, so no gravity (and no "floating" kick)
        toggle(player, Attributes.GRAVITY, PACK_LIFT, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, inv.lifted);
        if (pack && (inv.lifted || player.horizontalCollision)) {
            player.resetFallDistance(); // standing on / climbing with the tentacles
        }
    }

    private static void tickBatWings(ServerPlayer player, AccessoryInventory inv) {
        boolean wings = hasWings(player) && player.isAlive();
        // Flight for as long as they are worn; taking them off takes it away (NeoForge stops the flying itself)
        toggle(player, NeoForgeMod.CREATIVE_FLIGHT, WINGS_FLIGHT, 1.0D, AttributeModifier.Operation.ADD_VALUE, wings && canFly(player) && !player.isSpectator());
        if (inv.gliding) {
            if (wings && canGlide(player)) {
                player.startFallFlying(); // vanilla clears the elytra flag without an elytra on the chest: keep it on
            } else {
                stopGliding(player, inv);
            }
        }
    }

    /** In the air, free to glide (the elytra rules, plus not flying). */
    public static boolean canGlide(Player player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.isPassenger() && !player.isSpectator()
                && !player.getAbilities().flying && !player.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
    }

    /** The beat that opens a glide: a burst of speed along the look (client side: the owner moves the player). */
    public static void glideBoost(Player player) {
        push(player, canFly(player) ? GLIDE_BOOST : GLIDE_HOP);
    }

    /**
     * One tick of a bat-wing glide: the wings keep beating, so unlike an elytra the glide speeds up along the look,
     * up to {@link #GLIDE_TOP_SPEED} (client side: the owner moves the player).
     */
    public static void glideThrust(Player player) {
        if (!canFly(player)) {
            return; // (1.106.0: wings not yet roused bear one down the air, no more)
        }
        push(player, GLIDE_THRUST);
    }

    private static void push(Player player, double amount) {
        Vec3 look = player.getLookAngle();
        Vec3 motion = player.getDeltaMovement();
        double along = motion.dot(look);
        double top = glideTopSpeed(player);
        if (along < top) {
            player.setDeltaMovement(motion.add(look.scale(Math.min(amount, top - along))));
        }
    }

    private static void stopGliding(Player player, AccessoryInventory inv) {
        inv.gliding = false;
        player.stopFallFlying();
    }

    /** Starts or ends a bat-wing glide (server: what the owner asked for, if the wings allow it). */
    public static void setGliding(Player player, boolean gliding) {
        AccessoryInventory inv = of(player);
        if (gliding && hasWings(player) && !com.marco.otherside.magic.Grounding.isGrounded(player)) {
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false; // from hovering straight into the glide
                player.onUpdateAbilities();
            }
            if (canGlide(player)) {
                inv.gliding = true;
                player.startFallFlying();
            }
        } else if (inv.gliding) {
            stopGliding(player, inv);
        }
    }

    private static void toggle(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount,
                               AttributeModifier.Operation operation, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        boolean has = instance.hasModifier(id);
        if (on && !has) {
            instance.addTransientModifier(new AttributeModifier(id, amount, operation));
        } else if (!on && has) {
            instance.removeModifier(id);
        }
    }

    // ---------------------------------------------------------------------
    // Sync: owner and trackers see the accessories (tentacle pack rendered on the back)
    // ---------------------------------------------------------------------

    private static void syncIfChanged(ServerPlayer player, AccessoryInventory inv) {
        boolean same = inv.sentLifted == inv.lifted && inv.sentElectric == inv.electric;
        for (int i = 0; i < SLOTS && same; i++) {
            same = inv.sent[i] != null && ItemStack.matches(inv.sent[i], inv.getStackInSlot(i));
        }
        if (same) {
            return;
        }
        for (int i = 0; i < SLOTS; i++) {
            inv.sent[i] = inv.getStackInSlot(i).copy();
        }
        inv.sentLifted = inv.lifted;
        inv.sentElectric = inv.electric;
        AccessoryPayloads.Sync payload = syncPayload(player);
        ChunkPos pos = player.chunkPosition();
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player || other.getChunkTrackingView().contains(pos)) {
                send(other, payload);
            }
        }
    }

    /** Sends only over connections that know the channel (GameTest mock players do not). */
    private static void send(ServerPlayer to, AccessoryPayloads.Sync payload) {
        if (to.connection != null && to.connection.hasChannel(AccessoryPayloads.Sync.TYPE)) {
            PacketDistributor.sendToPlayer(to, payload);
        }
    }

    private static AccessoryPayloads.Sync syncPayload(Player player) {
        AccessoryInventory inv = of(player);
        List<ItemStack> items = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            items.add(inv.getStackInSlot(i).copy());
        }
        return new AccessoryPayloads.Sync(player.getId(), items, inv.lifted, inv.electric);
    }

    private static void resync(Player player) {
        Arrays.fill(of(player).sent, null);
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer watcher) {
            send(watcher, syncPayload(target));
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            resync(player);
            FairyFlight.of(player).onLogin(player);
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        resync(event.getEntity());
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        resync(event.getEntity()); // the client made a new player object
    }

    // ---------------------------------------------------------------------
    // Death: accessories drop like the rest of the inventory (kept with keepInventory)
    // ---------------------------------------------------------------------

    private static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        AccessoryInventory inv = of(player);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (!stack.isEmpty()) {
                ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3D, player.getZ(), stack.copy());
                drop.setPickUpDelay(40);
                event.getDrops().add(drop);
                inv.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        inv.lifted = false;
        inv.gliding = false;
    }

    /** The tentacles break a fall: three blocks less and half the damage. */
    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && ElectricForm.isElectric(player)) {
            event.setCanceled(true); // energy does not fall
            return;
        }
        if (event.getEntity() instanceof Player player && hasTentaclePack(player)) {
            event.setDistance(Math.max(0.0F, event.getDistance() - 3.0F));
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.5F);
        }
    }

    // ---------------------------------------------------------------------
    // Network
    // ---------------------------------------------------------------------

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(AccessoryPayloads.Sync.TYPE, AccessoryPayloads.Sync.CODEC, Accessories::handleSync);
        registrar.playToServer(AccessoryPayloads.Click.TYPE, AccessoryPayloads.Click.CODEC, Accessories::handleClick);
        registrar.playToServer(AccessoryPayloads.QuickEquip.TYPE, AccessoryPayloads.QuickEquip.CODEC, Accessories::handleQuickEquip);
        registrar.playToServer(AccessoryPayloads.CreativeSet.TYPE, AccessoryPayloads.CreativeSet.CODEC, Accessories::handleCreativeSet);
        registrar.playToServer(AccessoryPayloads.Lift.TYPE, AccessoryPayloads.Lift.CODEC, Accessories::handleLift);
        registrar.playToServer(AccessoryPayloads.Glide.TYPE, AccessoryPayloads.Glide.CODEC, Accessories::handleGlide);
        registrar.playToServer(AccessoryPayloads.Electric.TYPE, AccessoryPayloads.Electric.CODEC,
                (payload, context) -> ElectricForm.set((ServerPlayer) context.player(), payload.on()));
        registrar.playToClient(AccessoryPayloads.FairyStatus.TYPE, AccessoryPayloads.FairyStatus.CODEC,
                (payload, context) -> FairyFlight.clientStatus.accept(payload));
        registrar.playToServer(AccessoryPayloads.XRayPulse.TYPE, AccessoryPayloads.XRayPulse.CODEC,
                (payload, context) -> XRayVision.pulse((ServerPlayer) context.player()));
        registrar.playToClient(AccessoryPayloads.XRayReveal.TYPE, AccessoryPayloads.XRayReveal.CODEC,
                (payload, context) -> XRayVision.clientReveal.accept(payload));
        registrar.playToClient(AccessoryPayloads.XRayInspect.TYPE, AccessoryPayloads.XRayInspect.CODEC,
                (payload, context) -> XRayVision.clientInspect.accept(payload));
        SeraphWing.register(registrar);
    }

    private static void handleSync(AccessoryPayloads.Sync payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.entityId()) instanceof Player player) {
            AccessoryInventory inv = of(player);
            for (int i = 0; i < Math.min(SLOTS, payload.items().size()); i++) {
                inv.setStackInSlot(i, payload.items().get(i));
            }
            inv.lifted = payload.lifted();
            inv.electric = payload.electric();
        }
    }

    private static void handleClick(AccessoryPayloads.Click payload, IPayloadContext context) {
        Player player = context.player();
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != player.inventoryMenu || player.isSpectator()) {
            return; // the panel only shows on the inventory screen
        }
        if (of(player).click(payload.slot(), payload.quick(), player, menu.getCarried(), menu::setCarried)) {
            menu.broadcastChanges();
        }
    }

    private static void handleQuickEquip(AccessoryPayloads.QuickEquip payload, IPayloadContext context) {
        Player player = context.player();
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != player.inventoryMenu || player.isSpectator() || payload.menuSlot() < 0 || payload.menuSlot() >= menu.slots.size()) {
            return;
        }
        Slot from = menu.getSlot(payload.menuSlot());
        if (equip(player, from.getItem()) >= 0 && from.mayPickup(player)) {
            ItemStack one = from.remove(1);
            of(player).setStackInSlot(equip(player, one), one);
            from.setChanged();
            menu.broadcastChanges();
        }
    }


    /** First free accessory slot that takes {@code stack}, or -1. */
    public static int equip(Player player, ItemStack stack) {
        AccessoryInventory inv = of(player);
        for (int i = 0; i < SLOTS; i++) {
            if (!stack.isEmpty() && fits(i, stack) && inv.getStackInSlot(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    private static void handleCreativeSet(AccessoryPayloads.CreativeSet payload, IPayloadContext context) {
        Player player = context.player();
        int slot = payload.slot();
        ItemStack stack = payload.stack();
        if (!player.isCreative() || slot < 0 || slot >= SLOTS || !stack.isEmpty() && !fits(slot, stack)) {
            return;
        }
        of(player).setStackInSlot(slot, stack.copyWithCount(Math.min(1, stack.getCount())));
    }

    private static void handleLift(AccessoryPayloads.Lift payload, IPayloadContext context) {
        Player player = context.player();
        AccessoryInventory inv = of(player);
        boolean lifted = payload.lifted() && hasTentaclePack(player) && !player.isSpectator();
        if (inv.lifted != lifted) {
            inv.lifted = lifted;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    lifted ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.6F, lifted ? 0.7F : 0.9F);
        }
    }

    private static void handleGlide(AccessoryPayloads.Glide payload, IPayloadContext context) {
        Player player = context.player();
        boolean was = of(player).gliding;
        setGliding(player, payload.gliding());
        if (of(player).gliding && !was) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
    }

    /** Test / server hook: raise or lower the tentacle pack as if its owner pressed the key. */
    public static void setLifted(Player player, boolean lifted) {
        of(player).lifted = lifted && hasTentaclePack(player);
    }
}
