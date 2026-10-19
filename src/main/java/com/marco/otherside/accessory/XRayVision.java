package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.MagicPower;
import com.marco.otherside.magic.MobSpells;
import com.marco.otherside.magic.Spell;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Consumer;

/**
 * X-Ray Vision (worn in the head slot): sneak + R makes every creature within {@link #RADIUS} blocks blink with a
 * purple outline, seen through walls, for {@link #REVEAL_TICKS}; then it recharges for {@link #COOLDOWN_TICKS}.
 * Only the wearer sees the outlines (their client lights them, see the client's XRayClient); the server picks the
 * creatures and keeps the recharge as an item cooldown, which the accessory panel draws over the worn item.
 * <p>
 * Every reveal that finds a creature trains it ({@link AccessoryLevel#XRAY_REVEALS_TO_LEVEL_2} make level 2). At level
 * 2, the creature or player the wearer looks at (up to {@link #INSPECT_RANGE} blocks, through walls) is inspected: the
 * wearer's screen shows its name, health, mana, Magic Practice, the item in its hand and its chosen spell. The client
 * knows the name, health and hand; the server sends the rest ({@link AccessoryPayloads.XRayInspect}).
 */
public final class XRayVision {

    public static final int REVEAL_TICKS = 2 * 20;
    public static final int COOLDOWN_TICKS = 15 * 20;
    public static final double RADIUS = 24.0D;
    /** How far a level 2 X-Ray Vision inspects, and every how many ticks the server tells what is looked at. */
    public static final double INSPECT_RANGE = 32.0D;
    public static final int INSPECT_EVERY = 4;
    /** The creature each wearer was last told about (to tell "nothing" only once). */
    private static final java.util.Map<java.util.UUID, Integer> INSPECTED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Client hook (set by the client): shows the outlines of a reveal sent to this player. */
    public static Consumer<AccessoryPayloads.XRayReveal> clientReveal = payload -> {
    };
    /** Client hook (set by the client): what the level 2 lens inspects. */
    public static Consumer<AccessoryPayloads.XRayInspect> clientInspect = payload -> {
    };

    private XRayVision() {
    }

    /**
     * The wearer pressed sneak + R: reveals the creatures around them and starts the recharge (2 s of reveal, then
     * 15 s). Returns the creatures revealed, or an empty list when it is not worn or still recharging.
     */
    public static List<LivingEntity> pulse(ServerPlayer player) {
        if (!Accessories.hasXRayMonocle(player) || player.isSpectator()) {
            return List.of();
        }
        Item item = OtherSide.XRAY_MONOCLE.get();
        ItemCooldowns cooldowns = player.getCooldowns();
        if (cooldowns.isOnCooldown(item)) {
            int seconds = Mth.ceil(cooldowns.getCooldownPercent(item, 0.0F) * (REVEAL_TICKS + COOLDOWN_TICKS) / 20.0F);
            player.displayClientMessage(Component.translatable("message.otherside.xray_recharging", seconds), true);
            return List.of();
        }
        ServerLevel level = player.serverLevel();
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && !e.isInvisible() && e.distanceToSqr(player) <= RADIUS * RADIUS);
        cooldowns.addCooldown(item, REVEAL_TICKS + COOLDOWN_TICKS);
        if (player.connection != null && player.connection.hasChannel(AccessoryPayloads.XRayReveal.TYPE)) {
            PacketDistributor.sendToPlayer(player, new AccessoryPayloads.XRayReveal(found.stream().map(LivingEntity::getId).toList(), REVEAL_TICKS));
        }
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.9F);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.7F);
        player.displayClientMessage(Component.translatable("message.otherside.xray_reveal", found.size()), true);
        if (!found.isEmpty()) {
            train(player);
        }
        return found;
    }

    /** A reveal found something: one experience point for the worn lens; a level-up is celebrated. */
    private static void train(ServerPlayer player) {
        AccessoryInventory inv = Accessories.of(player);
        ItemStack worn = inv.getStackInSlot(Accessories.HEAD);
        AccessoryLevel before = AccessoryLevel.of(worn);
        AccessoryLevel after = before.plusXp(worn.getItem(), 1);
        if (after.equals(before)) {
            return;
        }
        ItemStack copy = worn.copy();
        copy.set(OtherSide.ACCESSORY_LEVEL.get(), after);
        inv.setStackInSlot(Accessories.HEAD, copy);
        if (after.level() > before.level()) {
            AccessoryLeveling.celebrate(player, copy, after.level());
        }
    }

    /** Every tick: a level 2 lens tells its wearer about the creature they look at. */
    public static void tick(ServerPlayer player) {
        if (player.tickCount % INSPECT_EVERY != 0) {
            return;
        }
        boolean inspecting = Accessories.xRayLevel(player) >= 2 && !player.isSpectator();
        LivingEntity target = inspecting ? lookedAt(player) : null;
        Integer told = INSPECTED.get(player.getUUID());
        if (target == null) {
            if (told != null && told >= 0) {
                send(player, AccessoryPayloads.XRayInspect.NONE);
            }
            if (told == null || told >= 0) {
                INSPECTED.put(player.getUUID(), -1);
            }
            return;
        }
        INSPECTED.put(player.getUUID(), target.getId());
        send(player, inspect(target));
    }

    /** What the server knows of {@code target} that its viewer's client does not. */
    public static AccessoryPayloads.XRayInspect inspect(LivingEntity target) {
        int practice = MagicPower.practice(target);
        if (target instanceof net.minecraft.world.entity.player.Player other) {
            MagicData data = Magic.of(other);
            return data.isUnlocked()
                    ? new AccessoryPayloads.XRayInspect(target.getId(), practice, Math.round(data.getMana()), data.getMaxMana(), data.getSelected().ordinal())
                    : new AccessoryPayloads.XRayInspect(target.getId(), practice, -1, 0, -1);
        }
        Spell spell = MobSpells.spell(target);
        return new AccessoryPayloads.XRayInspect(target.getId(), practice, -1, 0, spell != null ? spell.ordinal() : -1);
    }

    /** The creature {@code player} looks at, up to {@link #INSPECT_RANGE} blocks away, walls or not (null: none). */
    @javax.annotation.Nullable
    public static LivingEntity lookedAt(ServerPlayer player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(INSPECT_RANGE));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, from, to, new AABB(from, to).inflate(1.0D),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !e.isInvisible() && !(e instanceof ArmorStand), 0.3F);
        return hit != null ? (LivingEntity) hit.getEntity() : null;
    }

    private static void send(ServerPlayer player, AccessoryPayloads.XRayInspect inspect) {
        if (player.connection != null && player.connection.hasChannel(AccessoryPayloads.XRayInspect.TYPE)) {
            PacketDistributor.sendToPlayer(player, inspect);
        }
    }
}
