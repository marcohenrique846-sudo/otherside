package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * The Adventure Book (1.99.0), in place of the menu of key F6: missions, bestiary, items, spells, implants and the soul.
 * Right-click opens it. Everyone gets one the first time they join a world, and it can be crafted.
 */
public class AdventureBookItem extends Item {

    private static final String GIVEN = "otherside_adventure_book";

    /** Client: opens the book (set by the client setup). */
    public static Runnable open = () -> {
    };

    public AdventureBookItem(Properties properties) {
        super(properties);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                welcome(player, com.marco.otherside.OtherSide.ADVENTURE_BOOK.get());
            }
        });
    }

    /** Gives {@code player} their book, once for each world; false if they had it already. */
    public static boolean welcome(ServerPlayer player, Item book) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag()); // (what is in it outlives them)
        }
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean(GIVEN)) {
            return false;
        }
        kept.putBoolean(GIVEN, true);
        ItemStack stack = new ItemStack(book);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.displayClientMessage(Component.translatable("message.otherside.adventure_book").withStyle(ChatFormatting.GOLD), false);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            open.run();
        } else {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
