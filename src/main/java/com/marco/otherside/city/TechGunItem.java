package com.marco.otherside.city;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** 1.83.0: the city's guns: a shot of light that hits at once, one energy cell a shot. */
public class TechGunItem extends Item {

    public enum Kind {
        PISTOL(6.0F, 1, 32.0D, 8, 0.0F, false, 0x40E8FF),
        SCATTER(3.0F, 6, 14.0D, 22, 0.12F, false, 0xFFB040),
        RIFLE(12.0F, 1, 64.0D, 18, 0.0F, true, 0xFF48C8);

        public final float damage;
        public final int rays;
        public final double range;
        public final int cooldown;
        final float spread;
        final boolean pierces;
        final int color;

        Kind(float damage, int rays, double range, int cooldown, float spread, boolean pierces, int color) {
            this.damage = damage;
            this.rays = rays;
            this.range = range;
            this.cooldown = cooldown;
            this.spread = spread;
            this.pierces = pierces;
            this.color = color;
        }
    }

    public final Kind kind;

    public TechGunItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        boolean free = player.getAbilities().instabuild;
        if (!free && player.getInventory().countItem(OtherSide.ENERGY_CELL.get()) <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.otherside.no_cells"), true);
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.7F, 1.4F);
            }
            return InteractionResultHolder.fail(gun);
        }
        player.getCooldowns().addCooldown(this, this.kind.cooldown);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            if (!free) {
                player.getInventory().clearOrCountMatchingItems(s -> s.is(OtherSide.ENERGY_CELL.get()), 1, player.inventoryMenu.getCraftSlots());
            }
            this.fire(server, sp);
        }
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    /** One shot from where {@code player} looks (public for the tests). */
    public void fire(ServerLevel level, ServerPlayer player) {
        Vec3 from = player.getEyePosition();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f((this.kind.color >> 16 & 255) / 255.0F,
                (this.kind.color >> 8 & 255) / 255.0F, (this.kind.color & 255) / 255.0F), 0.8F);
        var random = player.getRandom();
        for (int ray = 0; ray < this.kind.rays; ray++) {
            Vec3 dir = player.getLookAngle();
            if (this.kind.spread > 0.0F && ray > 0) {
                double s = this.kind.spread * 0.5D;
                dir = dir.add(random.nextGaussian() * s, random.nextGaussian() * s, random.nextGaussian() * s).normalize();
            }
            Vec3 to = from.add(dir.scale(this.kind.range));
            HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (block.getType() != HitResult.Type.MISS) {
                to = block.getLocation();
            }
            Vec3 end = to;
            List<Entity> hit = level.getEntities(player, new AABB(from, to).inflate(1.0D),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.getBoundingBox().inflate(0.2D).clip(from, end).isPresent());
            hit.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(from)));
            for (Entity target : hit) {
                target.invulnerableTime = 0;
                target.hurt(level.damageSources().playerAttack(player), this.kind.damage);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.6D), target.getZ(), 8, 0.2D, 0.3D, 0.2D, 0.1D);
                if (!this.kind.pierces) {
                    to = target.getBoundingBox().getCenter();
                    break;
                }
            }
            Vec3 start = from.add(dir.scale(0.8D)).subtract(0.0D, 0.2D, 0.0D);
            double length = start.distanceTo(to);
            Vec3 step = to.subtract(start).normalize();
            for (double d = 0.0D; d < length; d += 0.5D) {
                Vec3 p = start.add(step.scale(d));
                level.sendParticles(dust, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 3, 0.05D, 0.05D, 0.05D, 0.05D);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, this.kind == Kind.PISTOL ? 1.9F : 1.2F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5F, 2.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String damage = this.kind.rays > 1 ? this.kind.rays + "x" + (int) this.kind.damage : String.valueOf((int) this.kind.damage);
        lines.add(Component.translatable("item.otherside.tech_gun.desc", damage, (int) this.kind.range).withStyle(ChatFormatting.GRAY));
    }
}
