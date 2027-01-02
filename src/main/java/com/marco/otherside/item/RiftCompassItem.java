package com.marco.otherside.item;

import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.rift.RiftFinder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * 1.106.0: a compass worked with souls and Vesperite: its needle turns to the nearest Crimson Rift ({@link RiftFinder}), or, in the Eden, to
 * the nearest way back. In a world that has none it only spins. Used, it tells how far it is and shows the way with a line of light.
 */
public class RiftCompassItem extends Item {

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.34F, 0.42F), 1.0F);

    public RiftCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || (level.getGameTime() + entity.getId()) % 10 != 0) {
            return;
        }
        BlockPos at = RiftFinder.nearest((ServerLevel) level, player);
        GlobalPos now = at == null ? null : GlobalPos.of(level.dimension(), at);
        if (now == null && RiftFinder.looking(player)) {
            GlobalPos had = stack.get(Curios.RIFT.get());
            if (had != null && had.dimension().equals(level.dimension())) {
                return; // (the last one known, until it has looked about)
            }
        }
        if (!java.util.Objects.equals(now, stack.get(Curios.RIFT.get()))) {
            stack.set(Curios.RIFT.get(), now);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer one) {
            GlobalPos to = stack.get(Curios.RIFT.get());
            boolean known = to != null && to.dimension().equals(level.dimension());
            if (known) {
                Vec3 eye = player.getEyePosition();
                Vec3 way = Vec3.atCenterOf(to.pos()).subtract(eye);
                int far = (int) Math.round(way.horizontalDistance());
                one.displayClientMessage(Component.translatable(level.dimension().equals(CrimsonEden.LEVEL) ? "message.otherside.rift_compass.back" : "message.otherside.rift_compass.far", far)
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                Vec3 flat = new Vec3(way.x, 0.0D, way.z);
                Vec3 go = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, -1.0D, 0.0D) : flat.normalize();
                for (int i = 0; i < 26; i++) {
                    Vec3 p = eye.add(0.0D, -0.45D, 0.0D).add(go.scale(0.9D + i * 0.28D));
                    ((ServerLevel) level).sendParticles(one, RED, false, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.8F, 1.5F);
            } else {
                one.displayClientMessage(Component.translatable(RiftFinder.looking(one) ? "message.otherside.rift_compass.looking" : "message.otherside.rift_compass.none").withStyle(ChatFormatting.GRAY), true);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.6F);
            }
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** (The needle moves: the hand does not start anew.) */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
