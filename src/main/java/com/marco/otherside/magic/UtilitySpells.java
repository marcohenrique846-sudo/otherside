package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The utility spells ({@link SpellGroup#UTILITY}):
 * <ul>
 *   <li><b>Item Transfer</b> ({@link Spell#TRANSFER}): from one container to another. Cast at a container (up to its
 *       range), it is marked; cast at another, everything that fits goes from the marked one into it, the items seen
 *       flying across (their lids opening and closing). Marking is free; casting at the marked one again, or sneaking,
 *       takes the mark off. Any container that holds items works (chests, barrels, other mods' ones), but not a locked
 *       one, nor where the caster may not build.</li>
 *   <li><b>Flight</b> ({@link Spell#FLIGHT}): slow flight until cast again. Every second spent in the air costs
 *       {@link Spell#power} mana (4 at level 1, 2 at level 2, none at level 3), and while it is on at levels 1 and 2 the
 *       mana does not refill; when the mana runs out, the flight ends (with a slow fall). The bosses can cut it short
 *       ({@link Grounding}).</li>
 * </ul>
 */
public final class UtilitySpells {

    /** The Flight spell's permission to fly (a transient {@code CREATIVE_FLIGHT} modifier). */
    public static final ResourceLocation FLIGHT_MODIFIER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell_flight");
    /** The spell's flying speed: slow (Minecraft's own is 0.05). */
    public static final float FLYING_SPEED = 0.025F;
    public static final float VANILLA_FLYING_SPEED = 0.05F;
    private static final DustParticleOptions WIND = new DustParticleOptions(new Vector3f(0.8F, 0.95F, 1.0F), 0.8F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.75F, 0.35F), 1.0F);

    private UtilitySpells() {
    }

    // ---------------------------------------------------------------------
    // Item Transfer
    // ---------------------------------------------------------------------

    /** How far from the caster the marked container may be when the items are moved out of it (blocks). */
    public static final double LINK = 64.0D;
    /** Ticks between two items leaving, and the most items drawn flying (one per slot moved). */
    private static final int STAGGER = 2;
    private static final int SHOWN = 16;
    /** The container each caster marked to empty next: its world and place. */
    private static final Map<UUID, GlobalPos> SOURCES = new ConcurrentHashMap<>();
    /** Container lids to open or close later (the items flying between them). */
    private static final List<Lid> LIDS = new ArrayList<>();

    private record Lid(ResourceKey<Level> dimension, BlockPos pos, long at, boolean open) {
    }

    /** Client: items flew from a container to another (set by the client setup). */
    public static Consumer<Moved> clientMoved = moved -> {
    };

    /** Where the container {@code player} looks at is, within {@code range} (null: none, or one they may not open). */
    @Nullable
    public static BlockHitResult container(ServerPlayer player, double range) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        HitResult hit = world.clip(new ClipContext(from, from.add(player.getLookAngle().scale(range)), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = block.getBlockPos();
        if (handler(world, pos) == null || !world.mayInteract(player, pos)) {
            return null;
        }
        if (world.getBlockEntity(pos) instanceof BaseContainerBlockEntity container && !container.canOpen(player)) {
            return null; // locked
        }
        return block;
    }

    @Nullable
    private static IItemHandler handler(ServerLevel world, BlockPos pos) {
        return world.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }

    /** The container {@code player} marked to empty next (null: none). */
    @Nullable
    public static GlobalPos marked(Player player) {
        return SOURCES.get(player.getUUID());
    }

    /** Whether {@code a} and {@code b} are the same container (the two halves of a double chest are). */
    private static boolean same(ServerLevel world, BlockPos a, BlockPos b) {
        if (a.equals(b)) {
            return true;
        }
        BlockState state = world.getBlockState(a);
        return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                && a.relative(ChestBlock.getConnectedDirection(state)).equals(b);
    }

    /**
     * Item Transfer cast by {@code player} at {@code level}, before anything is spent: the first container they cast it
     * at is marked as the one to empty (free); cast at another one, the items go from the marked one into it, and that
     * one is returned (the cast goes on: {@link #transfer}). Cast at the marked one again, or sneaking, the mark is taken
     * off. Returns null (nothing spent) for a mark, an unmark or nothing in sight.
     */
    @Nullable
    public static BlockHitResult aimTransfer(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        double range = Magic.power(player, Spell.TRANSFER, level);
        if (player.isShiftKeyDown()) {
            if (SOURCES.remove(player.getUUID()) != null) {
                say(player, "message.otherside.transfer.unmarked");
                world.playSound(null, player.blockPosition(), SoundEvents.CHEST_CLOSE, SoundSource.PLAYERS, 0.5F, 1.4F);
            } else {
                say(player, "message.otherside.transfer.how");
            }
            return null;
        }
        BlockHitResult hit = container(player, range);
        if (hit == null) {
            player.displayClientMessage(Component.translatable("message.otherside.transfer.none", Math.round(range)).withStyle(ChatFormatting.GOLD), true);
            world.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        GlobalPos source = SOURCES.get(player.getUUID());
        boolean usable = source != null && source.dimension() == world.dimension() && world.isLoaded(source.pos())
                && handler(world, source.pos()) != null && source.pos().closerToCenterThan(player.position(), LINK);
        if (usable && same(world, source.pos(), pos)) {
            SOURCES.remove(player.getUUID());
            say(player, "message.otherside.transfer.unmarked");
            world.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.PLAYERS, 0.5F, 1.4F);
            return null;
        }
        if (!usable) {
            // the first container: marked, its items wait to go
            SOURCES.put(player.getUUID(), GlobalPos.of(world.dimension(), pos.immutable()));
            say(player, "message.otherside.transfer.marked");
            Vec3 box = Vec3.atCenterOf(pos);
            world.sendParticles(GOLD, box.x, box.y + 0.6D, box.z, 24, 0.35D, 0.3D, 0.35D, 0.0D);
            world.sendParticles(ParticleTypes.ENCHANT, box.x, box.y + 0.5D, box.z, 16, 0.3D, 0.3D, 0.3D, 0.5D);
            world.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
            Magic.castMotion(player, Spell.TRANSFER);
            return null;
        }
        return hit;
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
    }

    /**
     * Item Transfer: everything that fits goes from the container {@code player} marked into {@code target}, the items
     * seen flying from one to the other (the lids opening and closing). Returns how many items went; none (the marked one
     * empty, or {@code target} full): the mark stays and nothing is spent.
     */
    public static int transfer(ServerPlayer player, BlockHitResult target) {
        ServerLevel world = player.serverLevel();
        GlobalPos source = SOURCES.get(player.getUUID());
        IItemHandler from = source != null ? handler(world, source.pos()) : null;
        IItemHandler to = handler(world, target.getBlockPos());
        if (from == null || to == null) {
            return 0;
        }
        int moved = 0;
        List<Item> shown = new ArrayList<>();
        for (int slot = 0; slot < from.getSlots(); slot++) {
            ItemStack peek = from.extractItem(slot, Integer.MAX_VALUE, true);
            if (peek.isEmpty()) {
                continue;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(to, peek.copy(), true);
            int fit = peek.getCount() - left.getCount();
            if (fit <= 0) {
                continue;
            }
            ItemStack taken = from.extractItem(slot, fit, false);
            ItemStack back = ItemHandlerHelper.insertItemStacked(to, taken, false);
            if (!back.isEmpty()) {
                // what did not go in after all goes back where it was
                ItemStack lost = from.insertItem(slot, back, false);
                if (!lost.isEmpty()) {
                    net.minecraft.world.Containers.dropItemStack(world, player.getX(), player.getY(), player.getZ(), lost);
                }
            }
            moved += taken.getCount() - back.getCount();
            if (shown.size() < SHOWN) {
                shown.add(taken.getItem());
            }
        }
        BlockPos fromPos = source.pos();
        BlockPos toPos = target.getBlockPos();
        if (moved <= 0) {
            say(player, from.getSlots() == 0 || isEmpty(from) ? "message.otherside.transfer.empty" : "message.otherside.transfer.full");
            world.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return 0;
        }
        SOURCES.remove(player.getUUID());
        // the items fly from one to the other: the first lid opens now, the second as they arrive, both close after
        int fly = flightTicks(fromPos, toPos);
        int last = (shown.size() - 1) * STAGGER;
        long now = world.getGameTime();
        lid(world, fromPos, true);
        LIDS.add(new Lid(world.dimension(), fromPos.immutable(), now + last + 8, false));
        LIDS.add(new Lid(world.dimension(), toPos.immutable(), now + Math.max(1, fly - 4), true));
        LIDS.add(new Lid(world.dimension(), toPos.immutable(), now + last + fly + 10, false));
        Moved message = new Moved(fromPos, toPos, shown, fly);
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(Vec3.atCenterOf(toPos)) < 96.0D * 96.0D && viewer.connection != null && viewer.connection.hasChannel(Moved.TYPE)) {
                viewer.connection.send(message);
            }
        }
        world.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        player.displayClientMessage(Component.translatable("message.otherside.transfer.moved", moved).withStyle(ChatFormatting.GOLD), true);
        return moved;
    }

    private static boolean isEmpty(IItemHandler handler) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (!handler.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Ticks an item takes to fly from {@code from} to {@code to}: longer the farther, never too long. */
    public static int flightTicks(BlockPos from, BlockPos to) {
        return Mth.clamp(12 + (int) Math.round(Math.sqrt(from.distSqr(to)) * 0.6D), 12, 40);
    }

    /** Opens or closes the lid of the container at {@code pos} (a chest's, a shulker box's, a barrel's), with its sound. */
    private static void lid(ServerLevel world, BlockPos pos, boolean open) {
        BlockState state = world.getBlockState(pos);
        BlockEntity entity = world.getBlockEntity(pos);
        if (entity instanceof ChestBlockEntity || entity instanceof ShulkerBoxBlockEntity) {
            int openers = entity instanceof ChestBlockEntity ? ChestBlockEntity.getOpenCount(world, pos) : 0;
            int count = open ? Math.max(1, openers) : openers;
            world.blockEvent(pos, state.getBlock(), 1, count);
            if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                world.blockEvent(other, state.getBlock(), 1, count);
            }
            if (openers == 0) {
                boolean shulker = entity instanceof ShulkerBoxBlockEntity;
                world.playSound(null, pos, open ? (shulker ? SoundEvents.SHULKER_BOX_OPEN : SoundEvents.CHEST_OPEN)
                        : (shulker ? SoundEvents.SHULKER_BOX_CLOSE : SoundEvents.CHEST_CLOSE), SoundSource.BLOCKS, 0.5F, 1.1F);
            }
        } else if (state.hasProperty(BarrelBlock.OPEN) && state.getValue(BarrelBlock.OPEN) != open) {
            world.setBlock(pos, state.setValue(BarrelBlock.OPEN, open), Block.UPDATE_ALL);
            world.playSound(null, pos, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.5F, 1.1F);
        }
    }

    /** The lids waiting to open or close. */
    public static void onServerTick(ServerTickEvent.Post event) {
        if (LIDS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        LIDS.removeIf(lid -> {
            ServerLevel world = server.getLevel(lid.dimension());
            if (world == null) {
                return true;
            }
            if (world.getGameTime() < lid.at()) {
                return false;
            }
            if (world.isLoaded(lid.pos())) {
                lid(world, lid.pos(), lid.open());
            }
            return true;
        });
    }

    /** Server to client: {@code items} flew from the container at {@code from} into the one at {@code to}, {@code fly} ticks each. */
    public record Moved(BlockPos from, BlockPos to, List<Item> items, int fly) implements CustomPacketPayload {
        public static final Type<Moved> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "items_moved"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Moved> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Moved::from,
                BlockPos.STREAM_CODEC, Moved::to,
                ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list()), Moved::items,
                ByteBufCodecs.VAR_INT, Moved::fly,
                Moved::new);

        @Override
        public Type<Moved> type() {
            return TYPE;
        }
    }

    // ---------------------------------------------------------------------
    // Flight
    // ---------------------------------------------------------------------

    /** Whether {@code player} flies by the spell. */
    public static boolean flying(Player player) {
        return Magic.of(player).spellFlight();
    }

    /** Mana a second the flight costs {@code player} at the spell's level (0 at level 3). */
    public static float flightCost(Player player) {
        return Spell.FLIGHT.power(Magic.of(player).level(Spell.FLIGHT));
    }

    /** Takes off: the spell lets {@code player} fly (slowly) until cast again. Returns false while a boss holds them down. */
    public static boolean startFlight(ServerPlayer player) {
        if (Grounding.isGrounded(player)) {
            player.displayClientMessage(Component.translatable("message.otherside.grounded_still").withStyle(ChatFormatting.RED), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return false;
        }
        Magic.of(player).setSpellFlight(true);
        applyFlight(player);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.push(0.0D, 0.35D, 0.0D);
        player.hurtMarked = true;
        ServerLevel world = player.serverLevel();
        world.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.4D, 0.05D, 0.4D, 0.03D);
        world.sendParticles(WIND, player.getX(), player.getY() + 0.8D, player.getZ(), 20, 0.4D, 0.5D, 0.4D, 0.0D);
        world.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.8F, 1.4F);
        world.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F, 1.8F);
        float cost = flightCost(player);
        player.displayClientMessage(cost > 0.0F
                ? Component.translatable("message.otherside.flight.on", number(cost)).withStyle(ChatFormatting.AQUA)
                : Component.translatable("message.otherside.flight.on_free").withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    /**
     * Lands: the spell's flight ends ({@code why}: the action bar message, null for the spell cast again). Falling from
     * high up, the player falls slowly for a while.
     */
    public static void stopFlight(ServerPlayer player, @Nullable String why) {
        MagicData data = Magic.of(player);
        if (!data.spellFlight()) {
            return;
        }
        data.setSpellFlight(false);
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null) {
            flight.removeModifier(FLIGHT_MODIFIER);
        }
        if (!player.getAbilities().instabuild && player.getAbilities().getFlyingSpeed() == FLYING_SPEED) {
            player.getAbilities().setFlyingSpeed(VANILLA_FLYING_SPEED);
            player.onUpdateAbilities();
        }
        if (!player.onGround() && !player.isInWater() && !player.getAbilities().instabuild) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, true));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.6F, 0.8F);
        player.displayClientMessage(Component.translatable(why != null ? why : "message.otherside.flight.off").withStyle(ChatFormatting.GRAY), true);
        Magic.sync(player);
    }

    /** The permission to fly, and the slow speed (unless the Energy Form, which flies at its own speed, is on). */
    private static void applyFlight(ServerPlayer player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null && !flight.hasModifier(FLIGHT_MODIFIER)) {
            flight.addTransientModifier(new AttributeModifier(FLIGHT_MODIFIER, 1.0D, AttributeModifier.Operation.ADD_VALUE));
        }
        if (!player.getAbilities().instabuild && !com.marco.otherside.accessory.ElectricForm.isElectric(player)
                && player.getAbilities().getFlyingSpeed() != FLYING_SPEED) {
            player.getAbilities().setFlyingSpeed(FLYING_SPEED);
            player.onUpdateAbilities();
        }
    }

    /**
     * Every tick, for a player flying by the spell: keeps the permission (it does not survive a respawn), spends the
     * mana for each second in the air and lands them when it runs out. Returns whether the mana must not refill now.
     */
    public static boolean tickFlight(ServerPlayer player) {
        MagicData data = Magic.of(player);
        if (!data.spellFlight()) {
            return false;
        }
        if (player.isSpectator() || !player.isAlive() || data.level(Spell.FLIGHT) <= 0) {
            stopFlight(player, null);
            return false;
        }
        applyFlight(player);
        float cost = flightCost(player);
        boolean airborne = player.getAbilities().flying;
        if (airborne && !player.getAbilities().instabuild && cost > 0.0F) {
            float tick = cost / 20.0F;
            if (data.getMana() < tick) {
                stopFlight(player, "message.otherside.flight.no_mana");
                return false;
            }
            data.spend(tick);
            if (player.tickCount % 10 == 0) {
                Magic.sync(player);
            }
        }
        if (airborne) {
            player.resetFallDistance();
            if (player.tickCount % 3 == 0) {
                player.serverLevel().sendParticles(WIND, player.getX(), player.getY() + 0.05D, player.getZ(), 1, 0.25D, 0.02D, 0.25D, 0.0D);
            }
        }
        return cost > 0.0F;
    }

    /** A number as the cards show it (2, or 1.5). */
    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }
}
