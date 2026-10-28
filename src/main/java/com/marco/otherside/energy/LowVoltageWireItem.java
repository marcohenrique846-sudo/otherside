package com.marco.otherside.energy;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Low-Voltage Wire, a spool of it. Clicked on a {@link WireConnectorBlock Wire Connector} and then on another, it
 * strings a wire hanging between them, up to {@link WireConnectorBlockEntity#MAX_LENGTH} blocks, using one wire for every
 * {@link WireConnectorBlockEntity#BLOCKS_PER_WIRE} blocks (the first connector is kept on the spool meanwhile; sneaking
 * in the air lets it go). The same two connectors again take the wire down and give it back. Anywhere else it is laid
 * as a short wire along the blocks ({@link LowVoltageWireBlock}).
 */
public class LowVoltageWireItem extends BlockItem {

    private static final String FROM = "OthersideWireFrom";
    private static final String DIMENSION = "OthersideWireDimension";

    public LowVoltageWireItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The connector the wire on {@code stack} starts from, in {@code level} (null: none). */
    @Nullable
    public static BlockPos start(ItemStack stack, Level level) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains(FROM) || !tag.getString(DIMENSION).equals(level.dimension().location().toString())) {
            return null;
        }
        return BlockPos.of(tag.getLong(FROM));
    }

    private static void setStart(ItemStack stack, Level level, @Nullable BlockPos pos) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (pos == null) {
                tag.remove(FROM);
                tag.remove(DIMENSION);
            } else {
                tag.putLong(FROM, pos.asLong());
                tag.putString(DIMENSION, level.dimension().location().toString());
            }
        });
        if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof WireConnectorBlock)) {
            return super.useOn(context);
        }
        if (!level.isClientSide && context.getPlayer() != null) {
            this.clickConnector(context.getItemInHand(), level, pos, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code player} clicked the connector at {@code pos} with {@code stack}: the wire's first end, or its second. */
    public void clickConnector(ItemStack stack, Level level, BlockPos pos, Player player) {
        BlockPos from = start(stack, level);
        if (from == null || !(level.getBlockEntity(from) instanceof WireConnectorBlockEntity)) {
            setStart(stack, level, pos);
            player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire.start"), true);
            level.playSound(null, pos, SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            return;
        }
        if (from.equals(pos)) {
            setStart(stack, level, null);
            player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire.cancel"), true);
            return;
        }
        int cost = WireConnectorBlockEntity.cost(from, pos);
        if (WireConnectorBlockEntity.linked(level, from, pos)) {
            WireConnectorBlockEntity.unlink(level, from, pos);
            setStart(stack, level, null);
            if (!player.getAbilities().instabuild) {
                player.getInventory().placeItemBackInInventory(new ItemStack(this, cost));
            }
            player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire.removed"), true);
            level.playSound(null, pos, SoundEvents.LEASH_KNOT_BREAK, SoundSource.BLOCKS, 0.6F, 1.0F);
            return;
        }
        String problem = WireConnectorBlockEntity.problem(level, from, pos);
        if (problem != null) {
            player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire." + problem,
                    (int) WireConnectorBlockEntity.MAX_LENGTH, WireConnectorBlockEntity.MAX_LINKS), true);
            return;
        }
        if (!player.getAbilities().instabuild) {
            if (count(player) < cost) {
                player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire.not_enough", cost), true);
                return;
            }
            setStart(stack, level, null);
            this.take(player, stack, cost);
        } else {
            setStart(stack, level, null);
        }
        WireConnectorBlockEntity.link(level, from, pos);
        player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire.linked", cost), true);
        level.playSound(null, pos, SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /** How many Low-Voltage Wires {@code player} carries. */
    private int count(Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(this)) {
                count += stack.getCount();
            }
        }
        return count + (player.getOffhandItem().is(this) ? player.getOffhandItem().getCount() : 0);
    }

    /** Takes {@code amount} wires from {@code player}: the spool in hand first. */
    private void take(Player player, ItemStack hand, int amount) {
        int fromHand = Math.min(amount, hand.getCount());
        hand.shrink(fromHand);
        amount -= fromHand;
        List<ItemStack> all = new java.util.ArrayList<>(player.getInventory().items);
        all.add(player.getOffhandItem());
        for (ItemStack stack : all) {
            if (amount <= 0) {
                break;
            }
            if (stack.is(this)) {
                int part = Math.min(amount, stack.getCount());
                stack.shrink(part);
                amount -= part;
            }
        }
    }

    /** Sneaking in the air lets the first end go. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive() && start(stack, level) != null) {
            if (!level.isClientSide) {
                setStart(stack, level, null);
                player.displayClientMessage(Component.translatable("item.otherside.low_voltage_wire.cancel"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(FROM) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.low_voltage_wire.desc", (int) WireConnectorBlockEntity.MAX_LENGTH,
                (int) WireConnectorBlockEntity.BLOCKS_PER_WIRE).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.otherside.low_voltage_wire.desc2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
