package com.marco.otherside.item;

import com.marco.otherside.entity.StoneSentinelEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * The Sentinel Shield, dropped by the Stone Sentinel. A sturdy shield that also <b>parries</b>: a hit taken from the
 * front within {@link #PARRY_TICKS} ticks (0.2 s) of raising it is negated completely (it even works before a normal
 * shield would be up) and the attacker is thrown back and staggered; a parried Stone Sentinel drops to its knees.
 * The parry grants a short burst of Strength for the counter-attack. Later hits are ordinary shield blocks.
 * Lowering the shield puts it on a {@link #RAISE_COOLDOWN} cooldown, so the parry cannot be fished for by
 * tapping the shield up and down.
 */
public class SentinelShieldItem extends ShieldItem {

    /** Parry window after raising the shield: 0.2 seconds. */
    public static final int PARRY_TICKS = 4;
    /** After lowering the shield it cannot be raised again for 1 second. */
    public static final int RAISE_COOLDOWN = 20;

    public SentinelShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return this.getDescriptionId(); // no banner colours
    }

    @Override
    public void releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, LivingEntity entity, int timeLeft) {
        super.releaseUsing(stack, level, entity, timeLeft);
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, RAISE_COOLDOWN);
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Items.CHISELED_STONE_BRICKS) || super.isValidRepairItem(stack, repairCandidate);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.GOLD));
    }

    /** Whether {@code ticksRaised} ticks after raising the shield still counts as a parry. */
    public static boolean isParryTiming(int ticksRaised) {
        return ticksRaised <= PARRY_TICKS;
    }

    /** True while {@code entity} has just raised a Sentinel Shield (within the parry window). */
    public static boolean isParrying(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof SentinelShieldItem
                && isParryTiming(entity.getTicksUsingItem());
    }

    /** Parry check, before any damage is dealt. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        DamageSource source = event.getSource();
        if (defender.level().isClientSide || !isParrying(defender) || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || !comesFromFront(defender, source)) {
            return;
        }
        event.setCanceled(true);
        parry(defender, source);
    }

    /** Same cone as a vanilla shield: the hit comes from in front of where the defender is looking. */
    private static boolean comesFromFront(LivingEntity defender, DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return false;
        }
        Vec3 view = defender.calculateViewVector(0.0F, defender.getYHeadRot());
        Vec3 to = from.vectorTo(defender.position());
        to = new Vec3(to.x, 0.0D, to.z).normalize();
        return to.dot(view) < 0.0D;
    }

    private static void parry(LivingEntity defender, DamageSource source) {
        ServerLevel level = (ServerLevel) defender.level();
        ItemStack shield = defender.getUseItem();
        EquipmentSlot slot = defender.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        shield.hurtAndBreak(1, defender, slot);
        Vec3 at = defender.getEyePosition().add(defender.getLookAngle().scale(0.8D));
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 15, 0.3D, 0.3D, 0.3D, 0.4D);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 10, 0.3D, 0.3D, 0.3D, 0.3D);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, defender.getX(), defender.getY(), defender.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9F, 1.8F);
        level.playSound(null, defender.getX(), defender.getY(), defender.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2F, 1.4F);
        defender.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, false, true));
        if (defender instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.otherside.parry").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        }
        if (source.getEntity() instanceof LivingEntity attacker && attacker != defender && attacker.distanceToSqr(defender) < 64.0D) {
            // Thrown off balance
            if (attacker instanceof StoneSentinelEntity sentinel) {
                sentinel.stagger(StoneSentinelEntity.TIRED_TICKS);
            } else {
                attacker.knockback(1.2D, defender.getX() - attacker.getX(), defender.getZ() - attacker.getZ());
                attacker.hurtMarked = true;
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), defender);
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1), defender);
            }
        }
    }
}
