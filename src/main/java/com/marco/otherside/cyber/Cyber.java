package com.marco.otherside.cyber;

import com.marco.otherside.OtherSide;
import com.marco.otherside.race.Race;
import com.marco.otherside.race.Races;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Holder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The cyber-human race (since 1.42.0). At the Surgery Table a player puts implants in their body, one per part: the first
 * one makes them a cyber-human, taking the last one out makes
 * them human again. The implants work all the time (optics, arms, plating, tendons) but the Neural Accelerator, which
 * runs on the race key (B): for {@link #ACCEL_TICKS} the world around slows down while the player moves and strikes
 * faster, leaving coloured after-images behind (client). Since 1.44.0 the slowing is time itself within
 * {@link #ACCEL_RANGE}: every creature, item and falling block there lives only one tick in {@link #TIME_STEP}
 * (on the server and on the clients alike), arrows hang in the air, and other players are weighed down; only the ones
 * who carry an accelerator of their own are spared. The mark of the accelerator (a spine of metal down the back) can be
 * shown or hidden at the Surgery Table.
 */
public final class Cyber {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<CyberData>> DATA = ATTACHMENTS.register("cyber",
            () -> AttachmentType.serializable(CyberData::new).copyOnDeath().build());

    /** The Neural Accelerator: how long it runs, the wait after it, how far it reaches and how slow the world gets. */
    public static final int ACCEL_TICKS = 120;
    public static final int ACCEL_COOLDOWN = 600;
    public static final double ACCEL_RANGE = 20.0D;
    public static final double SLOW = 0.15D;
    /** How far from the Surgery Table the player may be. */
    public static final double TABLE_REACH = 6.0D;

    public static final float ARMS_DAMAGE = 3.0F;
    public static final float ARMS_MINING = 0.3F;
    public static final float PLATING_ARMOR = 5.0F;
    public static final float PLATING_TOUGHNESS = 2.0F;
    public static final float TENDONS_JUMP = 0.1F;
    public static final float TENDONS_FALL = 5.0F;
    public static final float ACCEL_SPEED = 1.0F;
    /** In the slowed field, everything but players and arrows lives one tick in this many (1.44.0). */
    public static final int TIME_STEP = 4;
    public static final float ACCEL_ATTACK = 1.0F;

    private static final ResourceLocation ARMS_DAMAGE_ID = id("cyber_arms_damage");
    private static final ResourceLocation ARMS_MINING_ID = id("cyber_arms_mining");
    private static final ResourceLocation PLATING_ARMOR_ID = id("cyber_plating_armor");
    private static final ResourceLocation PLATING_TOUGHNESS_ID = id("cyber_plating_toughness");
    private static final ResourceLocation TENDONS_JUMP_ID = id("cyber_tendons_jump");
    private static final ResourceLocation TENDONS_FALL_ID = id("cyber_tendons_fall");
    private static final ResourceLocation ACCEL_SPEED_ID = id("cyber_accel_speed");
    private static final ResourceLocation ACCEL_ATTACK_ID = id("cyber_accel_attack");

    /** Projectiles held up by an accelerator, with the game time their slowing lasts until. */
    private static final Set<Projectile> SLOWED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final String SLOW_TAG = "otherside_accel_slow";

    public static Consumer<Sync> clientSync = p -> {
    };
    /** Set by the client: what it knows of a player's implants (the bits of {@link Sync#implants}) and accelerator. */
    public static java.util.function.ToIntFunction<Player> clientImplants = p -> 0;
    public static java.util.function.Predicate<Player> clientRunning = p -> false;

    private Cyber() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    /** Server to clients: a player's implants (bits by ordinal), the accelerator's ticks left and its wait, and (1.104.0) the Rebirth Core's. */
    public record Sync(int entity, int implants, int active, int cooldown, int core) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("cyber_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.entity);
            buf.writeVarInt(p.implants);
            buf.writeVarInt(p.active);
            buf.writeVarInt(p.cooldown);
            buf.writeVarInt(p.core);
        }, buf -> new Sync(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        /** Over the implants' bits in {@link #implants}: the accelerator's mark shows on the back. */
        public static final int SPINE = 1 << 16;
        /** 1.83.0: the player is the Rebirth Core's little robot. */
        public static final int ROBOT = 1 << 17;

        public boolean has(Implant implant) {
            return (this.implants & implant.bit()) != 0;
        }

        public boolean spine() {
            return (this.implants & SPINE) != 0;
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /**
     * Client to server: put in the implant in inventory slot {@code value} ({@link #INSTALL}) or take implant
     * {@code value} out ({@link #REMOVE}) at the table at {@code table}; or run the accelerator ({@link #ACCELERATE}).
     */
    public record Action(int action, int value, BlockPos table) implements CustomPacketPayload {
        public static final int INSTALL = 0;
        public static final int REMOVE = 1;
        public static final int ACCELERATE = 2;
        /** Since 1.44.0: shows ({@code value} 1) or hides (0) the accelerator's mark on the back. */
        public static final int SPINE_MARK = 3;
        /** 1.83.0: the Scanner Eye's key pressed ({@code value} 1) or let go (0). */
        public static final int SCAN = 4;
        /** 1.104.0: the surgery's menu closed: the player gets up from the chair. */
        public static final int LEAVE = 5;
        public static final Type<Action> TYPE = new Type<>(id("cyber_action"));
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec((p, buf) -> {
            buf.writeVarInt(p.action);
            buf.writeVarInt(p.value);
            buf.writeBlockPos(p.table);
        }, buf -> new Action(buf.readVarInt(), buf.readVarInt(), buf.readBlockPos()));

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        SurgerySeatEntity.ENTITIES.register(modBus);
        Rebirth.register();
        modBus.addListener(Scanner::register);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientSync.accept(p));
            registrar.playToServer(Action.TYPE, Action.CODEC, Cyber::handleAction);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(Cyber::onEntityTick);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (!e.getLevel().isClientSide) {
                releaseProjectiles(e.getLevel().getGameTime());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof ServerPlayer seen && e.getEntity() instanceof ServerPlayer watcher
                    && watcher.connection != null && watcher.connection.hasChannel(Sync.TYPE)) {
                PacketDistributor.sendToPlayer(watcher, sync(seen));
            }
        });
    }

    public static CyberData of(Player player) {
        return player.getData(DATA);
    }

    private static void handleAction(Action action, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        switch (action.action) {
            case Action.INSTALL -> {
                Implant.Part part = atTable(player, action.table) ? partOf(player, action.value) : null;
                if (part != null && install(player, action.value)) {
                    operated(player, action.table, part);
                }
            }
            case Action.REMOVE -> {
                Implant implant = Implant.byIndex(action.value);
                if (atTable(player, action.table) && remove(player, implant)) {
                    operated(player, action.table, implant.part);
                }
            }
            case Action.ACCELERATE -> accelerate(player);
            case Action.SPINE_MARK -> {
                if (atTable(player, action.table)) {
                    showSpine(player, action.value != 0);
                }
            }
            case Action.SCAN -> scan(player, action.value != 0);
            case Action.LEAVE -> SurgerySeatEntity.leave(player, action.table);
            default -> {
            }
        }
    }

    /** The part of the body the implant in inventory slot {@code slot} goes in (null: there is none there). */
    @Nullable
    private static Implant.Part partOf(ServerPlayer player, int slot) {
        return slot >= 0 && slot < player.getInventory().getContainerSize() && player.getInventory().getItem(slot).getItem() instanceof ImplantItem item
                ? item.implant.part : null;
    }

    /** Everyone near sees the chair's arms at work on {@code part}. */
    private static void operated(ServerPlayer player, BlockPos table, Implant.Part part) {
        player.level().blockEvent(table, OtherSide.SURGERY_TABLE.get(), SurgeryTableBlock.OPERATE, part.ordinal());
    }

    /** Whether {@code player} stands near the Surgery Table at {@code pos}. */
    public static boolean atTable(Player player, BlockPos pos) {
        return player.level().isLoaded(pos) && player.level().getBlockState(pos).is(OtherSide.SURGERY_TABLE.get())
                && player.distanceToSqr(Vec3.atCenterOf(pos)) <= TABLE_REACH * TABLE_REACH;
    }

    /**
     * Puts in the implant held in inventory slot {@code slot}: one is spent, the one already in that part (if any) comes
     * back to the inventory. A human becomes a cyber-human.
     */
    public static boolean install(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof ImplantItem item)) {
            return false;
        }
        Implant implant = item.implant;
        CyberData data = of(player);
        if (implant == Implant.REBIRTH_CORE && Races.of(player).race() != Race.CYBER) {
            player.displayClientMessage(Component.translatable("cyber.otherside.needs_cyber").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (data.has(implant)) {
            player.displayClientMessage(Component.translatable("cyber.otherside.already").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        boolean first = !data.any();
        // one implant to a part: the other of that part comes back to the inventory
        for (Implant other : Implant.values()) {
            if (other != implant && other.part == implant.part && data.has(other)) {
                data.set(other, false);
                ItemStack old = new ItemStack(item(other));
                if (!player.getInventory().add(old)) {
                    player.drop(old, false);
                }
            }
        }
        data.set(implant, true);
        if (Races.of(player).race() != Race.CYBER) {
            Races.setRace(player, Race.CYBER);
        }
        apply(player, data);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.4F, 1.8F);
        level.playSound(null, player, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.6F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.3D, 0.6D, 0.3D, 0.1D);
        player.displayClientMessage(Component.translatable(first ? "cyber.otherside.became" : "cyber.otherside.installed",
                Component.translatable("item.otherside." + implant.key())).withStyle(ChatFormatting.AQUA), !first);
        syncNow(player);
        return true;
    }

    /** Takes implant {@code implant} out (back to the inventory); without any left the player is human again. */
    public static boolean remove(ServerPlayer player, Implant implant) {
        CyberData data = of(player);
        if (!data.has(implant)) {
            return false;
        }
        data.set(implant, false);
        if (implant == Implant.NEURAL_ACCELERATOR) {
            data.active = 0;
            data.spine = false;
        }
        ItemStack back = new ItemStack(item(implant));
        if (!player.getInventory().add(back)) {
            player.drop(back, false);
        }
        if (!data.any() && Races.of(player).race() == Race.CYBER) {
            Races.setRace(player, Race.HUMAN);
            player.displayClientMessage(Component.translatable("cyber.otherside.human_again").withStyle(ChatFormatting.GRAY), false);
        }
        apply(player, data);
        player.level().playSound(null, player, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.7F, 1.4F);
        syncNow(player);
        return true;
    }

    public static net.minecraft.world.item.Item item(Implant implant) {
        return switch (implant) {
            case CYBER_OPTICS -> OtherSide.CYBER_OPTICS.get();
            case NEURAL_ACCELERATOR -> OtherSide.NEURAL_ACCELERATOR.get();
            case HYDRAULIC_ARMS -> OtherSide.HYDRAULIC_ARMS.get();
            case SUBDERMAL_PLATING -> OtherSide.SUBDERMAL_PLATING.get();
            case REINFORCED_TENDONS -> OtherSide.REINFORCED_TENDONS.get();
            case SCANNER_EYE -> OtherSide.SCANNER_EYE.get();
            case REBIRTH_CORE -> OtherSide.REBIRTH_CORE.get();
        };
    }

    /** The Neural Accelerator (key B): the world slows down for {@link #ACCEL_TICKS}. */
    public static boolean accelerate(ServerPlayer player) {
        CyberData data = of(player);
        if (!data.has(Implant.NEURAL_ACCELERATOR) || Races.of(player).race() != Race.CYBER) {
            return false;
        }
        if (data.active > 0) {
            return false;
        }
        if (data.cooldown > 0) {
            player.displayClientMessage(Component.translatable("cyber.otherside.accel_wait", (data.cooldown + 19) / 20).withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        data.active = ACCEL_TICKS;
        data.cooldown = ACCEL_TICKS + ACCEL_COOLDOWN;
        data.dirty = true;
        ServerLevel level = player.serverLevel();
        level.playSound(null, player, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.5F);
        level.playSound(null, player, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.sendParticles(new DustParticleOptions(new Vector3f(0.3F, 1.0F, 0.5F), 1.0F), player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.4D, 0.8D, 0.4D, 0.0D);
        apply(player, data);
        syncNow(player);
        return true;
    }

    /** Whether {@code entity} is a player whose accelerator is running. */
    public static boolean accelerating(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        return player.level().isClientSide ? clientRunning.test(player) : of(player).active > 0;
    }

    /** Whether {@code entity} is a player who carries an accelerator: no one else's slows them (1.44.0). */
    public static boolean spared(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (player.level().isClientSide) {
            return (clientImplants.applyAsInt(player) & Implant.NEURAL_ACCELERATOR.bit()) != 0;
        }
        return of(player).has(Implant.NEURAL_ACCELERATOR) && Races.of(player).race() == Race.CYBER;
    }

    /** Whether {@code entity} stands where an accelerator (not its own) has slowed time down. */
    public static boolean inSlowField(Entity entity) {
        if (spared(entity)) {
            return false;
        }
        for (Player player : entity.level().players()) {
            if (player != entity && accelerating(player) && player.distanceToSqr(entity) <= ACCEL_RANGE * ACCEL_RANGE) {
                return true;
            }
        }
        return false;
    }

    /**
     * Time slowed down: in an accelerator's field everything but players and the arrows (which hang in the air on their
     * own, see {@link #slowAround}) skips three ticks in four. It runs the same on the server and on the clients, so the
     * creatures move in a stutter of stop-motion, the world as the one accelerating sees it.
     */
    private static void onEntityTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player || entity instanceof Projectile || entity.level().players().isEmpty()) {
            return;
        }
        if (entity.level().getGameTime() % TIME_STEP != 0 && inSlowField(entity)) {
            event.setCanceled(true);
        }
    }

    /** Shows or hides the accelerator's mark on the back (only with an accelerator in). */
    public static boolean showSpine(ServerPlayer player, boolean show) {
        CyberData data = of(player);
        if (show && !data.has(Implant.NEURAL_ACCELERATOR)) {
            return false;
        }
        data.setSpine(show);
        player.level().playSound(null, player, show ? SoundEvents.ANVIL_USE : SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.4F, 1.9F);
        syncNow(player);
        return true;
    }

    /** The Scanner Eye switched on or off (its night sight with it). */
    public static void scan(ServerPlayer player, boolean on) {
        CyberData data = of(player);
        on &= data.has(Implant.SCANNER_EYE);
        if (data.scanning == on) {
            return;
        }
        data.scanning = on;
        if (on) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
        } else {
            MobEffectInstance sight = player.getEffect(MobEffects.NIGHT_VISION);
            if (sight != null && sight.isAmbient()) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }

    static void tick(ServerPlayer player) {
        CyberData data = of(player);
        if (data.robot > 0) {
            Rebirth.tick(player, data);
        }
        if (data.rebirthWait > 0) {
            Rebirth.recharge(player, data);
        }
        if (data.scanning && player.tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
        }
        if (data.cooldown > 0) {
            data.cooldown--;
            if (data.cooldown == 0 || data.cooldown % 20 == 0) {
                data.dirty = true;
            }
        }
        if (data.active > 0) {
            data.active--;
            slowAround(player);
            if (data.active == 0) {
                data.dirty = true;
                player.level().playSound(null, player, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 0.7F);
                apply(player, data);
            }
        }
        if (player.tickCount % 10 == 0) {
            apply(player, data);
        }
        if (data.has(Implant.CYBER_OPTICS) && player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
        }
        if (data.dirty) {
            syncNow(player);
        }
    }

    /** Around an accelerating player: other players are weighed down, projectiles hang in the air (creatures: onEntityTick). */
    public static void slowAround(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().inflate(ACCEL_RANGE);
        long now = level.getGameTime();
        for (Entity entity : level.getEntities(player, box)) {
            if (spared(entity)) {
                continue;
            }
            // creatures need nothing here: time itself is slow for them (onEntityTick); other players are weighed down
            if (entity instanceof Player living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 5, true, false, false));
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 4, 3, true, false, false));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4, 1, true, false, false));
                Vec3 v = living.getDeltaMovement();
                living.setDeltaMovement(v.x * 0.4D, v.y > 0.0D ? v.y * 0.6D : v.y * 0.4D, v.z * 0.4D);
            } else if (entity instanceof Projectile projectile && projectile.getOwner() != player) {
                slow(projectile, now);
            }
        }
    }

    private static void slow(Projectile projectile, long now) {
        CompoundTag tag = projectile.getPersistentData();
        CompoundTag slow = tag.getCompound(SLOW_TAG);
        if (slow.isEmpty()) {
            Vec3 v = projectile.getDeltaMovement();
            slow.putDouble("x", v.x);
            slow.putDouble("y", v.y);
            slow.putDouble("z", v.z);
            slow.putBoolean("gravity", !projectile.isNoGravity());
            projectile.setNoGravity(true);
            SLOWED.add(projectile);
        }
        slow.putLong("until", now + 1);
        tag.put(SLOW_TAG, slow);
        projectile.setDeltaMovement(slow.getDouble("x") * SLOW, slow.getDouble("y") * SLOW, slow.getDouble("z") * SLOW);
        projectile.hurtMarked = true;
    }

    /** Projectiles no accelerator holds any more fly on at their old speed. */
    private static void releaseProjectiles(long now) {
        if (SLOWED.isEmpty()) {
            return;
        }
        SLOWED.removeIf(projectile -> {
            if (projectile.isRemoved()) {
                return true;
            }
            CompoundTag slow = projectile.getPersistentData().getCompound(SLOW_TAG);
            if (slow.isEmpty() || slow.getLong("until") >= now) {
                return slow.isEmpty();
            }
            projectile.setDeltaMovement(slow.getDouble("x"), slow.getDouble("y"), slow.getDouble("z"));
            projectile.setNoGravity(!slow.getBoolean("gravity"));
            projectile.hurtMarked = true;
            projectile.getPersistentData().remove(SLOW_TAG);
            return true;
        });
    }

    /** The implants' lasting effects as attribute modifiers (taken off when the implant is out). */
    public static void apply(Player player, CyberData data) {
        boolean cyber = Races.of(player).race() == Race.CYBER;
        boolean arms = cyber && data.has(Implant.HYDRAULIC_ARMS);
        boolean plating = cyber && data.has(Implant.SUBDERMAL_PLATING);
        boolean tendons = cyber && data.has(Implant.REINFORCED_TENDONS);
        boolean accel = cyber && data.active > 0;
        set(player, Attributes.ATTACK_DAMAGE, ARMS_DAMAGE_ID, arms ? ARMS_DAMAGE : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.BLOCK_BREAK_SPEED, ARMS_MINING_ID, arms ? ARMS_MINING : 0.0F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.ARMOR, PLATING_ARMOR_ID, plating ? PLATING_ARMOR : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ARMOR_TOUGHNESS, PLATING_TOUGHNESS_ID, plating ? PLATING_TOUGHNESS : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.JUMP_STRENGTH, TENDONS_JUMP_ID, tendons ? TENDONS_JUMP : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.SAFE_FALL_DISTANCE, TENDONS_FALL_ID, tendons ? TENDONS_FALL : 0.0F, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, ACCEL_SPEED_ID, accel ? ACCEL_SPEED : 0.0F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.ATTACK_SPEED, ACCEL_ATTACK_ID, accel ? ACCEL_ATTACK : 0.0F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        boolean robot = data.robot > 0;
        set(player, Attributes.SCALE, id("cyber_robot_scale"), robot ? -0.75F : 0.0F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.MAX_HEALTH, id("cyber_robot_health"), robot ? -0.5F : 0.0F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void set(Player player, Holder<Attribute> which, ResourceLocation id, float amount, AttributeModifier.Operation op) {
        AttributeInstance attribute = player.getAttribute(which);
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

    static Sync sync(ServerPlayer player) {
        CyberData data = of(player);
        return new Sync(player.getId(), data.implants | (data.spine ? Sync.SPINE : 0) | (data.robot > 0 ? Sync.ROBOT : 0), data.active, data.cooldown, data.rebirthWait);
    }

    /** Sends the player's implants to them and to everyone who sees them. */
    public static void syncNow(ServerPlayer player) {
        CyberData data = of(player);
        data.dirty = false;
        Sync sync = sync(player);
        // to the player and everyone near enough to see them (only those whose game has the mod's channel)
        for (ServerPlayer other : player.serverLevel().players()) {
            if ((other == player || other.distanceToSqr(player) < 128.0D * 128.0D) && other.connection != null && other.connection.hasChannel(Sync.TYPE)) {
                PacketDistributor.sendToPlayer(other, sync);
            }
        }
    }
}
