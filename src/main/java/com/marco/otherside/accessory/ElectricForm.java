package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.BatteryPackItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * The Energy Form: with a charged Battery Pack on the back, the back key (G) turns the wearer into electric energy.
 * While in it they are very fast ({@link #SPEED_BONUS}), can fly, but no higher than {@link #MAX_HEIGHT} blocks above
 * the ground, take no fall damage, and the pack spends {@link #DRAIN} charge a tick. It ends with the key again, when
 * the pack runs dry or is taken off (with a few seconds of slow falling if that happens in the air). The clients draw
 * it (client/accessory/ElectricClient): an electric glow, sparks and arcs around the player.
 * <p>
 * The pack levels up with time in the form ({@link #XP_TICKS} ticks a point, see
 * {@link com.marco.otherside.accessory.AccessoryLevel}). At level 2 the form is the <b>Electric Ball</b>: the wearer
 * becomes a crackling ball of electricity (the clients draw the ball in place of the body), faster still
 * ({@link #BALL_SPEED_BONUS}), and every {@link #SHOCK_EVERY} ticks it shocks everything within {@link #BALL_RADIUS}
 * blocks for a little damage ({@link #BALL_DAMAGE}); the wearer's own pets and companions, and players they may not
 * hurt, are spared.
 */
public final class ElectricForm {

    public static final ResourceLocation SPEED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "energy_form_speed");
    public static final ResourceLocation FLIGHT = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "energy_form_flight");
    /** Walking speed +120%; flying speed doubled. */
    public static final double SPEED_BONUS = 1.2D;
    public static final float FLYING_SPEED = 0.1F;
    private static final float VANILLA_FLYING_SPEED = 0.05F;
    /** Highest it flies above the ground, in blocks. */
    public static final double MAX_HEIGHT = 10.0D;
    /** Charge spent a tick (a full pack lasts 150 s), taken every {@link #DRAIN_EVERY} ticks. */
    public static final int DRAIN = 2;
    public static final int DRAIN_EVERY = 10;
    /** Ticks in the form for one experience point of the pack. */
    public static final int XP_TICKS = 400;
    /** The Electric Ball (level 2): walking speed +200%, flying speed tripled, a shock of 1 damage every half second within 3 blocks. */
    public static final double BALL_SPEED_BONUS = 2.0D;
    public static final float BALL_FLYING_SPEED = 0.15F;
    public static final double BALL_RADIUS = 3.0D;
    public static final float BALL_DAMAGE = 1.0F;
    public static final int SHOCK_EVERY = 10;

    private ElectricForm() {
    }

    public static boolean isElectric(Player player) {
        return Accessories.of(player).electric;
    }

    /** In the Energy Form with a level 2 pack: the Electric Ball. */
    public static boolean isBall(Player player) {
        return isElectric(player) && com.marco.otherside.accessory.AccessoryLevel.of(pack(player)).level() >= 2;
    }

    /** The Battery Pack on the back (empty if none). */
    public static ItemStack pack(Player player) {
        ItemStack back = Accessories.of(player).getStackInSlot(Accessories.BACK);
        return back.getItem() instanceof BatteryPackItem ? back : ItemStack.EMPTY;
    }

    /** Whether the Energy Form can start now: a pack with charge, not a spectator. */
    public static boolean canStart(Player player) {
        ItemStack pack = pack(player);
        return !pack.isEmpty() && BatteryPackItem.charge(pack) > 0 && !player.isSpectator();
    }

    /** Server: starts or ends the Energy Form (what the wearer asked for, if the pack allows it). */
    public static void set(ServerPlayer player, boolean on) {
        AccessoryInventory inv = Accessories.of(player);
        if (on == inv.electric) {
            return;
        }
        if (on) {
            if (!canStart(player)) {
                player.displayClientMessage(Component.translatable("message.otherside.energy_form.empty").withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            inv.electric = true;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35F, 1.8F);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
            player.displayClientMessage(Component.translatable("message.otherside.energy_form.on").withStyle(ChatFormatting.AQUA), true);
        } else {
            end(player, inv, null);
        }
    }

    private static void end(ServerPlayer player, AccessoryInventory inv, String why) {
        inv.electric = false;
        if (!player.onGround() && !player.isInWater()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false));
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
        player.displayClientMessage(Component.translatable(why != null ? why : "message.otherside.energy_form.off").withStyle(ChatFormatting.GRAY), true);
    }

    /** Server, every tick: keeps the form's bonuses in line, spends the charge, holds the height. */
    static void tick(ServerPlayer player, AccessoryInventory inv) {
        if (inv.electric) {
            ItemStack pack = pack(player);
            if (pack.isEmpty() || player.isSpectator() || !player.isAlive()) {
                end(player, inv, null);
            } else {
                if (player.tickCount % DRAIN_EVERY == 0) {
                    int charge = BatteryPackItem.charge(pack) - DRAIN * DRAIN_EVERY;
                    BatteryPackItem.setCharge(pack, charge);
                    if (charge <= 0) {
                        end(player, inv, "message.otherside.energy_form.drained");
                    }
                }
                if (inv.electric && ++inv.electricTicks % XP_TICKS == 0) {
                    gainXp(player, pack);
                }
                if (inv.electric && isBall(player) && player.tickCount % SHOCK_EVERY == 0) {
                    shock(player);
                }
            }
        }
        boolean on = inv.electric;
        boolean ball = on && isBall(player);
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, on ? (ball ? BALL_SPEED_BONUS : SPEED_BONUS) : 0.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setModifier(player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT), FLIGHT, on ? 1.0D : 0.0D, AttributeModifier.Operation.ADD_VALUE);
        float flying = on ? (ball ? BALL_FLYING_SPEED : FLYING_SPEED) : VANILLA_FLYING_SPEED;
        if (flying != inv.electricFlyingSpeed && !player.getAbilities().instabuild) {
            player.getAbilities().setFlyingSpeed(flying);
            player.onUpdateAbilities();
        }
        inv.electricFlyingSpeed = flying;
        if (on) {
            player.resetFallDistance();
            // the client holds the height; a long way too high (lag, a cliff edge) stops the flight here
            if (player.getAbilities().flying && heightAboveGround(player, (int) MAX_HEIGHT + 4) > MAX_HEIGHT + 3.0D) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    /** Puts modifier {@code id} at {@code amount} (0: none), replacing one of another amount. */
    private static void setModifier(AttributeInstance instance, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (current != null && current.amount() == amount) {
            return;
        }
        if (current != null) {
            instance.removeModifier(id);
        }
        if (amount != 0.0D) {
            instance.addTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /** One experience point for the worn pack (time spent in the form); a level-up is celebrated. */
    private static void gainXp(ServerPlayer player, ItemStack pack) {
        AccessoryLevel before = AccessoryLevel.of(pack);
        AccessoryLevel after = before.plusXp(pack.getItem(), 1);
        if (after.equals(before)) {
            return;
        }
        pack.set(OtherSide.ACCESSORY_LEVEL.get(), after);
        if (after.level() > before.level()) {
            AccessoryLeveling.celebrate(player, pack, after.level());
        }
    }

    /** The Electric Ball's shock: a little damage to everything within {@link #BALL_RADIUS} blocks but its friends. */
    public static int shock(ServerPlayer player) {
        var level = player.serverLevel();
        var center = player.position().add(0.0D, 0.9D, 0.0D);
        int hit = 0;
        for (var victim : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(BALL_RADIUS),
                e -> e != player && e.isAlive() && !e.isSpectator() && e.getBoundingBox().distanceToSqr(center) <= BALL_RADIUS * BALL_RADIUS)) {
            if (!shocks(player, victim)) {
                continue;
            }
            if (victim.hurt(player.damageSources().source(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT, player), BALL_DAMAGE)) {
                hit++;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5D,
                        victim.getZ(), 8, victim.getBbWidth() * 0.4D, victim.getBbHeight() * 0.3D, victim.getBbWidth() * 0.4D, 0.3D);
            }
        }
        if (hit > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.PLAYERS, 0.6F, 1.8F);
        }
        return hit;
    }

    /** Whether the ball shocks {@code victim}: not the wearer's pets, companions or allies, nor players they may not hurt. */
    public static boolean shocks(Player player, net.minecraft.world.entity.LivingEntity victim) {
        if (victim instanceof net.minecraft.world.entity.decoration.ArmorStand || victim.isAlliedTo(player)) {
            return false;
        }
        if (victim instanceof net.minecraft.world.entity.OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) {
            return false;
        }
        return !(victim instanceof Player other && !player.canHarmPlayer(other));
    }

    /** How high {@code player}'s feet are above the ground (or water) below, looking at most {@code limit} blocks down. */
    public static double heightAboveGround(Player player, int limit) {
        Level level = player.level();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY(), player.getZ());
        for (int i = 0; i <= limit; i++) {
            BlockPos pos = feet.below(i);
            BlockState state = level.getBlockState(pos);
            var shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return Math.max(0.0D, player.getY() - (pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y)));
            }
            if (!state.getFluidState().isEmpty()) {
                return Math.max(0.0D, player.getY() - (pos.getY() + 0.9D));
            }
        }
        return limit + 1.0D;
    }
}
