package com.marco.otherside.item;

import com.marco.otherside.flora.VioletCaves;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

import java.util.List;

/**
 * 1.102.0: the Vesperite Sword. Raised (right click) just before a blow falls it parries it, which only undoes that blow's harm; held raised
 * against a wall by a player who falls, it is driven into the wall and slows the fall ({@link #wallAhead}). Its model:
 * {@code tools/vesperite_sword_1102_model.py}; how it lies in the hand and its trail: {@code client/VesperiteBlade}.
 */
public class VesperiteSwordItem extends SwordItem {

    public static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1850, 8.5F, 4.0F, 18, () -> Ingredient.of(VioletCaves.VESPERITE.get()));

    /** A blow that falls within so many ticks of the sword being raised is parried: half a second. */
    public static final int PARRY_TICKS = 10;
    /** Lowered, it cannot be raised again for so long. */
    public static final int RAISE_COOLDOWN = 14;
    /** How fast one still slides with the sword in the wall, and how much of the rest of the speed is lost each tick. */
    public static final double SLIDE = 0.11D;
    public static final double BRAKE = 0.22D;

    public static final Vector3f VIOLET = new Vector3f(0.66F, 0.36F, 1.0F);
    public static final Vector3f CYAN = new Vector3f(0.34F, 0.95F, 0.92F);

    public VesperiteSwordItem(Properties properties) {
        super(TIER, properties.attributes(SwordItem.createAttributes(TIER, 3, -2.4F)));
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player && wallAhead(player) == null) {
            player.getCooldowns().addCooldown(this, RAISE_COOLDOWN);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the wall

    /**
     * The block a player in the air could drive the sword into: a solid one before their chest, where they face; null when there is none, or
     * when they stand, swim, climb, fly or glide.
     */
    public static BlockPos wallAhead(LivingEntity entity) {
        if (entity.onGround() || entity.isInWater() || entity.isInLava() || entity.onClimbable() || entity.isFallFlying() || entity.isPassenger()
                || entity instanceof Player player && player.getAbilities().flying) {
            return null;
        }
        Vec3 way = Vec3.directionFromRotation(0.0F, entity.getYRot()).scale(0.45D);
        AABB body = entity.getBoundingBox();
        AABB chest = new AABB(body.minX + 0.08D, body.minY + 0.7D, body.minZ + 0.08D, body.maxX - 0.08D, body.maxY - 0.2D, body.maxZ - 0.08D).move(way.x, 0.0D, way.z);
        if (entity.level().noBlockCollision(entity, chest)) {
            return null;
        }
        Vec3 heart = body.getCenter().add(0.0D, 0.3D, 0.0D);
        for (double far = 0.35D; far <= 0.95D; far += 0.2D) {
            for (double up : new double[]{0.0D, 0.5D, -0.4D}) {
                BlockPos at = BlockPos.containing(heart.add(way.normalize().scale(far)).add(0.0D, up, 0.0D));
                if (!entity.level().getBlockState(at).getCollisionShape(entity.level(), at).isEmpty()) {
                    return at;
                }
            }
        }
        return BlockPos.containing(chest.getCenter());
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int left) {
        BlockPos wall = wallAhead(entity);
        if (wall == null) {
            return;
        }
        Vec3 motion = entity.getDeltaMovement();
        if (level.isClientSide || !(entity instanceof Player)) {
            // (a player's movement is their own client's)
            if (motion.y < -SLIDE) {
                entity.setDeltaMovement(motion.x * 0.6D, motion.y + (-SLIDE - motion.y) * BRAKE, motion.z * 0.6D);
            }
        }
        if (level instanceof ServerLevel server && entity.fallDistance > 0.0F) {
            // the fall is forgotten as fast as it is braked
            entity.fallDistance *= 1.0F - (float) BRAKE;
            BlockState state = level.getBlockState(wall);
            Vec3 way = Vec3.directionFromRotation(0.0F, entity.getYRot());
            Vec3 at = entity.position().add(way.x * 0.62D, entity.getBbHeight() * 0.72D, way.z * 0.62D);
            if (!state.isAir()) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y + 0.2D, at.z, 4, 0.06D, 0.15D, 0.06D, 0.05D);
            }
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 3, 0.05D, 0.08D, 0.05D, 0.25D);
            server.sendParticles(new DustColorTransitionOptions(VIOLET, CYAN, 0.9F), at.x, at.y + 0.3D, at.z, 2, 0.05D, 0.25D, 0.05D, 0.0D);
            int age = this.getUseDuration(stack, entity) - left;
            if (age % 4 == 0) {
                server.playSound(null, at.x, at.y, at.z, SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.35F, 1.4F + entity.getRandom().nextFloat() * 0.4F);
            }
            if (age % 20 == 19) {
                stack.hurtAndBreak(1, entity, entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the parry and the blow

    public static boolean isParrying(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof VesperiteSwordItem && entity.getTicksUsingItem() <= PARRY_TICKS;
    }

    /** Before any harm is done: the parry undoes it, and nothing more. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        DamageSource source = event.getSource();
        if (!(defender.level() instanceof ServerLevel level) || !isParrying(defender) || source.getEntity() == null || source.getEntity() == defender
                || source.is(DamageTypeTags.BYPASSES_SHIELD) || !SentinelShieldItem.comesFromFront(defender, source)) {
            return;
        }
        event.setCanceled(true);
        defender.getUseItem().hurtAndBreak(1, defender, defender.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        Vec3 at = defender.getEyePosition().add(defender.getLookAngle().scale(0.8D)).add(0.0D, -0.15D, 0.0D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 14, 0.15D, 0.15D, 0.15D, 0.5D);
        level.sendParticles(new DustColorTransitionOptions(VIOLET, CYAN, 1.1F), at.x, at.y, at.z, 16, 0.3D, 0.3D, 0.3D, 0.0D);
        level.playSound(null, defender.getX(), defender.getY(), defender.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9F, 1.6F);
        level.playSound(null, defender.getX(), defender.getY(), defender.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.3F);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(new DustColorTransitionOptions(VIOLET, CYAN, 1.0F), target.getX(), target.getY(0.6D), target.getZ(), 10, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.2D,
                    target.getBbWidth() * 0.4D, 0.0D);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.vesperite_sword.desc").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.otherside.vesperite_sword.desc2").withStyle(ChatFormatting.AQUA));
    }
}
