package com.marco.otherside.item;

import com.marco.otherside.accessory.AccessoryLevel;
import com.marco.otherside.entity.CompanionEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;
import java.util.function.Supplier;

/**
 * Companion item (Ancient Sword, Fairy). Worn in the accessory panel (equipped in the inventory only), which keeps the
 * companion summoned while equipped; sneak + right-click on the ground sets the companion free there instead (it
 * belongs to whoever placed it and turns back into this item when put away). Tooltip lines: {@code <item key>.desc}, {@code .desc2} and {@code .desc3}.
 */
public class CompanionItem extends Item {

    private final Supplier<? extends EntityType<? extends CompanionEntity>> companion;

    public CompanionItem(Supplier<? extends EntityType<? extends CompanionEntity>> companion, Properties properties) {
        super(properties);
        this.companion = companion;
    }

    public EntityType<? extends CompanionEntity> companionType() {
        return this.companion.get();
    }

    /** Sneak + right-click on a block: set the companion free there. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        CompanionEntity entity = this.companion.get().create(level);
        if (entity == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        entity.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWN_EGG, null);
        if (player != null) {
            entity.tame(player);
        }
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name != null) {
            entity.setCustomName(name);
        }
        entity.setProgress(AccessoryLevel.of(stack)); // the level goes with it
        level.addFreshEntity(entity);

        level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 0.6D, entity.getZ(), 16, 0.2D, 0.5D, 0.2D, 0.04D);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8F, 1.6F);
        if (player != null) {
            entity.onSummoned(player);
        }
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc3").withStyle(ChatFormatting.DARK_AQUA));
    }
}
