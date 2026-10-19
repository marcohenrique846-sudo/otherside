package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.player.Inventory;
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

/**
 * The utility spells ({@link SpellGroup#UTILITY}):
 * <ul>
 *   <li><b>Item Transfer</b> ({@link Spell#TRANSFER}): the container looked at (up to its range) empties into the
 *       caster's inventory, as much as fits; sneaking, the caster's inventory (not the hotbar) goes into it instead. Any
 *       container that holds items works (chests, barrels, other mods' ones), but not a locked one, nor where the caster
 *       may not build.</li>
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
        if (handler(world, block) == null || !world.mayInteract(player, pos)) {
            return null;
        }
        if (world.getBlockEntity(pos) instanceof BaseContainerBlockEntity container && !container.canOpen(player)) {
            return null; // locked
        }
        return block;
    }

    @Nullable
    private static IItemHandler handler(ServerLevel world, BlockHitResult hit) {
        IItemHandler handler = world.getCapability(Capabilities.ItemHandler.BLOCK, hit.getBlockPos(), hit.getDirection());
        return handler != null ? handler : world.getCapability(Capabilities.ItemHandler.BLOCK, hit.getBlockPos(), null);
    }

    /**
     * Item Transfer at {@code level}: the container looked at empties into the inventory (or, sneaking, the inventory
     * goes into it). Returns the number of items moved, or -1 when there is no container to reach (nothing is spent).
     */
    public static int transfer(ServerPlayer player, int level) {
        double range = Magic.power(player, Spell.TRANSFER, level);
        BlockHitResult hit = container(player, range);
        if (hit == null) {
            player.displayClientMessage(Component.translatable("message.otherside.transfer.none", Math.round(range)).withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return -1;
        }
        ServerLevel world = player.serverLevel();
        IItemHandler handler = handler(world, hit);
        boolean store = player.isShiftKeyDown();
        int moved = store ? store(player, handler) : take(player, handler);
        // a trail of gold between the container and the caster, the way the items went
        Vec3 box = Vec3.atCenterOf(hit.getBlockPos());
        Vec3 me = player.getEyePosition().subtract(0.0D, 0.4D, 0.0D);
        Vec3 from = store ? me : box;
        Vec3 to = store ? box : me;
        double length = from.distanceTo(to);
        Vec3 dir = to.subtract(from).normalize();
        for (double d = 0.3D; d < length; d += 0.35D) {
            Vec3 p = from.add(dir.scale(d));
            world.sendParticles(GOLD, p.x, p.y, p.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
        world.sendParticles(ParticleTypes.ENCHANT, box.x, box.y + 0.5D, box.z, 16, 0.3D, 0.3D, 0.3D, 0.5D);
        world.playSound(null, hit.getBlockPos(), SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.6F, 1.4F);
        world.playSound(null, player.blockPosition(), moved > 0 ? SoundEvents.ITEM_PICKUP : SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS,
                0.6F, moved > 0 ? 1.2F : 0.8F);
        player.displayClientMessage(Component.translatable(store ? "message.otherside.transfer.stored" : "message.otherside.transfer.taken", moved)
                .withStyle(ChatFormatting.GOLD), true);
        return moved;
    }

    /** Everything that fits goes from {@code handler} into the player's inventory. */
    private static int take(ServerPlayer player, IItemHandler handler) {
        int moved = 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack peek = handler.extractItem(slot, Integer.MAX_VALUE, true);
            if (peek.isEmpty()) {
                continue;
            }
            ItemStack copy = peek.copy();
            inventory.add(copy); // what is left in the copy did not fit
            int fit = peek.getCount() - copy.getCount();
            if (fit > 0) {
                handler.extractItem(slot, fit, false);
                moved += fit;
            }
        }
        if (moved > 0) {
            player.containerMenu.broadcastChanges();
        }
        return moved;
    }

    /** The player's inventory (not the hotbar, nor the armour) goes into {@code handler}, as much as fits. */
    private static int store(ServerPlayer player, IItemHandler handler) {
        int moved = 0;
        Inventory inventory = player.getInventory();
        for (int slot = Inventory.getSelectionSize(); slot < inventory.items.size(); slot++) {
            ItemStack stack = inventory.items.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
            moved += stack.getCount() - left.getCount();
            inventory.items.set(slot, left);
        }
        if (moved > 0) {
            player.containerMenu.broadcastChanges();
        }
        return moved;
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
