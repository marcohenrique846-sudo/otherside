package com.marco.otherside.item;

import com.marco.otherside.entity.GrapplingHookEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Grappling Hook: right click throws its hook ({@link GrapplingHookEntity}); caught on a block it pulls the player
 * there. Using it again while the hook is out pulls the hook back. Each throw wears it a little.
 */
public class GrapplingHookItem extends Item {

    /** Ticks between two throws. */
    public static final int COOLDOWN = 8;

    public GrapplingHookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            List<GrapplingHookEntity> out = hooksOf(player);
            if (!out.isEmpty()) {
                // the hook out comes back
                out.forEach(GrapplingHookEntity::discard);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.0F, 0.6F);
            } else {
                level.addFreshEntity(new GrapplingHookEntity(level, player));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8F, 0.6F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.6F, 1.2F);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The hooks {@code player} has out. */
    public static List<GrapplingHookEntity> hooksOf(Player player) {
        double reach = GrapplingHookEntity.RANGE + 8.0D;
        return player.level().getEntitiesOfClass(GrapplingHookEntity.class, player.getBoundingBox().inflate(reach), hook -> hook.getOwner() == player);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.grappling_hook.desc").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }
}
