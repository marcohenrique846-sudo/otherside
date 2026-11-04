package com.marco.otherside.combat;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A weapon made for the combat mode (Longsword, Greatsword, Spear, Daggers): an iron sword of its own heft that, in the
 * combat mode, strikes its own combo and special ({@link Style}) and guards with the use button (held, like a shield,
 * from the front). Outside it, an ordinary sword.
 */
public class CombatWeaponItem extends SwordItem {

    public final Style style;

    public CombatWeaponItem(Style style, float damage, float speed, float reach, Properties properties) {
        super(Tiers.IRON, properties.attributes(attributes(damage, speed, reach)));
        this.style = style;
    }

    /** {@code damage} on top of the iron tier's, {@code speed} added to the base 4, {@code reach} more blocks to hit from. */
    private static ItemAttributeModifiers attributes(float damage, float speed, float reach) {
        ItemAttributeModifiers modifiers = SwordItem.createAttributes(Tiers.IRON, damage, speed);
        if (reach > 0.0F) {
            modifiers = modifiers.withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "weapon_reach"), reach, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        return modifiers;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && Combat.inMode(player)) {
            // the guard: held up for as long as the button is
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.combat_weapon.style", Component.translatable("combat.otherside.style." + this.style.name().toLowerCase(java.util.Locale.ROOT)))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.otherside.combat_weapon.special", Component.translatable("combat.otherside.move." + this.style.special.name().toLowerCase(java.util.Locale.ROOT)))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.otherside.combat_weapon.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
