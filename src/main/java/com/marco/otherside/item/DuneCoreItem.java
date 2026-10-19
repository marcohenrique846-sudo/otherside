package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class DuneCoreItem extends Item {

    public DuneCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            // Apply buffs: Resistance II and Strength I
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));

            // Cooldown: 12 seconds
            player.getCooldowns().addCooldown(this, 240);

            // Audio effect
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.3F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SAND_FALL, SoundSource.PLAYERS, 1.2F, 0.8F);

            // Repel nearby hostile monsters with a sand burst
            AABB area = player.getBoundingBox().inflate(6.0D, 2.0D, 6.0D);
            List<Monster> monsters = level.getEntitiesOfClass(Monster.class, area, LivingEntity::isAlive);

            for (Monster monster : monsters) {
                Vec3 push = monster.position().subtract(player.position()).normalize().scale(1.2D);
                monster.setDeltaMovement(monster.getDeltaMovement().add(push.x, 0.35D, push.z));
                monster.hurt(level.damageSources().playerAttack(player), 5.0F);
            }

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.3D, player.getZ(), 35, 1.2D, 0.3D, 1.2D, 0.05D);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.5D, player.getZ(), 20, 0.8D, 0.3D, 0.8D, 0.03D);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.otherside.dune_core.desc").withStyle(ChatFormatting.GOLD));
    }
}
