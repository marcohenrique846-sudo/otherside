package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SafCoreEntity;
import com.marco.otherside.entity.SafEntity;
import com.marco.otherside.entity.SafFight;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Saf's fight on the client: the bar for timing blows while she is dazed (as in Undertale: a cursor runs across a target,
 * click as it crosses the middle), the damage it did popping up over it, the shields' state under the boss bar, the
 * screen shaking with her strikes, and sparks along her beam and round her racks.
 */
public final class SafFightClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_fight");
    /** The cursor crosses the whole bar in this long. */
    public static final int BAR_TICKS = 20;
    /** The result shows this long before the bar closes. */
    private static final int RESULT_TICKS = 24;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.2F, 0.1F), 1.0F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.3F, 0.9F, 1.0F), 0.8F);

    /** The bar: the core it is aimed at, ticks since it opened, where the cursor stopped (-1 running, 2 missed), the damage done. */
    @Nullable
    private static SafCoreEntity barTarget;
    private static int barAge;
    private static float stopped = -1.0F;
    private static int resultAge;
    private static float dealt;
    private static boolean critical;
    private static float shake;
    private static final Set<Long> SHAKEN = new HashSet<>();

    private SafFightClient() {
    }

    /** Whether the bar is up (the speech panel steps aside for it). */
    public static boolean isBarOpen() {
        return barTarget != null;
    }

    private static float cursor(float partial) {
        return (barAge + partial) / BAR_TICKS;
    }

    /** The attack key: opens the bar on a dazed Saf in reach, and stops it the next time. */
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null) {
            return;
        }
        if (barTarget != null && stopped < 0.0F) {
            event.setCanceled(true);
            event.setSwingHand(true);
            stop(mc, cursor(0.0F));
            return;
        }
        if (barTarget != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof SafCoreEntity core
                && core.getState() == SafEntity.STATE_STUNNED && core.distanceTo(mc.player) <= SafCoreEntity.STRIKE_REACH) {
            event.setCanceled(true);
            event.setSwingHand(false);
            barTarget = core;
            barAge = 0;
            stopped = -1.0F;
            resultAge = 0;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), 1.0F, 0.6F));
        }
    }

    /** For the demo: opens the bar on {@code core}, and stops it where the cursor is. */
    public static void demoOpen(SafCoreEntity core) {
        barTarget = core;
        barAge = 0;
        stopped = -1.0F;
        resultAge = 0;
    }

    public static void demoStop() {
        if (barTarget != null && stopped < 0.0F) {
            stop(Minecraft.getInstance(), cursor(0.0F));
        }
    }

    private static void stop(Minecraft mc, float at) {
        float accuracy = at > 1.0F ? -1.0F : 1.0F - Math.abs(at - 0.5F) * 2.0F;
        stopped = at > 1.0F ? 2.0F : at;
        float multiplier = SafCoreEntity.strikeMultiplier(accuracy);
        dealt = SafCoreEntity.strikeBase(mc.player) * multiplier;
        critical = multiplier >= 3.0F;
        resultAge = 0;
        PacketDistributor.sendToServer(new SafFight.Strike(barTarget.getId(), accuracy));
        if (multiplier > 0.0F) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_SWEEP, critical ? 0.7F : 1.0F, 1.0F));
            shake = Math.max(shake, critical ? 1.6F : 0.7F);
        } else {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F, 0.8F));
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            barTarget = null;
            SHAKEN.clear();
            return;
        }
        shake *= 0.82F;
        if (barTarget != null) {
            if (barTarget.isRemoved() || (stopped < 0.0F && barTarget.getState() != SafEntity.STATE_STUNNED)) {
                barTarget = null;
            } else if (stopped < 0.0F) {
                if (++barAge > BAR_TICKS) {
                    stop(mc, 2.0F); // ran off the end: a miss
                }
            } else if (++resultAge > RESULT_TICKS) {
                barTarget = null;
            }
        }
        if (mc.isPaused()) {
            return;
        }
        RandomSource random = mc.level.random;
        long time = mc.level.getGameTime();
        for (SafCoreEntity core : mc.level.getEntitiesOfClass(SafCoreEntity.class, mc.player.getBoundingBox().inflate(48.0D))) {
            if (!core.isFighting()) {
                continue;
            }
            Vec3 h = core.getHome();
            double floor = core.floorY();
            // her strikes shake the screen of whoever is close
            for (double[] laser : core.lasers()) {
                long strikeAt = (long) laser[3] + SafCoreEntity.LASER_WARNING;
                if (time >= strikeAt && SHAKEN.add(strikeAt * 31L + (long) (laser[0] * 7.0D + laser[2]))) {
                    double d = mc.player.distanceToSqr(laser[0], laser[1], laser[2]);
                    shake = Math.max(shake, (float) Mth.clamp(1.2D - Math.sqrt(d) / 12.0D, 0.0D, 1.0D));
                }
            }
            if (SHAKEN.size() > 64) {
                SHAKEN.clear();
            }
            // data rising off her screen
            if (random.nextInt(2) == 0) {
                mc.level.addParticle(core.getState() == SafEntity.STATE_STUNNED ? ParticleTypes.SMOKE : ParticleTypes.ELECTRIC_SPARK,
                        core.getX() + (random.nextDouble() - 0.5D) * 3.5D, core.getY() + 0.4D + random.nextDouble() * 2.4D,
                        core.getZ() + (random.nextDouble() - 0.5D) * 3.5D, 0.0D, 0.04D, 0.0D);
            }
            // her racks: shimmering shields, or sparking bare
            for (BlockPos rack : core.racks()) {
                if (random.nextInt(core.shieldsUp() ? 6 : 3) != 0) {
                    continue;
                }
                double a = random.nextDouble() * Math.PI * 2.0D;
                mc.level.addParticle(core.shieldsUp() ? CYAN : ParticleTypes.ELECTRIC_SPARK,
                        rack.getX() + 0.5D + Math.cos(a) * 0.75D, rack.getY() + random.nextDouble(), rack.getZ() + 0.5D + Math.sin(a) * 0.75D,
                        0.0D, 0.02D, 0.0D);
            }
            CompoundTag attack = core.attack();
            if (attack.getInt("k") == SafCoreEntity.ATTACK_SWEEP) {
                float age = time - attack.getLong("t");
                if (age >= SafCoreEntity.SWEEP_WARNING) {
                    int n = attack.getInt("n");
                    for (int arm = 0; arm < n; arm++) {
                        double a = SafCoreEntity.sweepAngle(attack, age) + arm * Math.PI * 2.0D / n;
                        for (int i = 0; i < 3; i++) {
                            double r = 1.0D + random.nextDouble() * (SafCoreEntity.PLATFORM_RADIUS - 1.0D);
                            mc.level.addParticle(random.nextBoolean() ? ParticleTypes.SMALL_FLAME : RED,
                                    h.x + Math.cos(a) * r, floor + 0.15D, h.z + Math.sin(a) * r,
                                    -Math.sin(a) * attack.getInt("s") * 0.05D, 0.03D, Math.cos(a) * attack.getInt("s") * 0.05D);
                        }
                    }
                }
            } else if (attack.getInt("k") == SafCoreEntity.ATTACK_PULSE) {
                float age = time - attack.getLong("t");
                for (int i = 0; i < attack.getInt("n"); i++) {
                    double r = SafCoreEntity.pulseRadius(age, i);
                    if (r >= 1.0D && r <= SafCoreEntity.PLATFORM_RADIUS + 1.0D) {
                        for (int p = 0; p < 4; p++) {
                            double a = random.nextDouble() * Math.PI * 2.0D;
                            mc.level.addParticle(ParticleTypes.LAVA, h.x + Math.cos(a) * r, floor + 0.2D, h.z + Math.sin(a) * r, 0.0D, 0.0D, 0.0D);
                        }
                    }
                }
            }
        }
    }

    /** The screen shaking with her strikes and your best blows. */
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shake < 0.02F) {
            return;
        }
        float t = (float) event.getPartialTick();
        long time = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
        float s = shake * 1.6F;
        event.setPitch(event.getPitch() + Mth.sin((time + t) * 2.7F) * s);
        event.setYaw(event.getYaw() + Mth.sin((time + t) * 3.3F + 1.0F) * s * 0.6F);
        event.setRoll(event.getRoll() + Mth.sin((time + t) * 2.1F + 2.0F) * s * 0.8F);
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        renderShields(g, mc, partial);
        if (barTarget != null) {
            renderBar(g, mc.font, partial);
        }
    }

    /** Under the boss bar: whether her racks are shielded (red and blinking while they are not). */
    private static void renderShields(GuiGraphics g, Minecraft mc, float partial) {
        for (SafCoreEntity core : mc.level.getEntitiesOfClass(SafCoreEntity.class, mc.player.getBoundingBox().inflate(32.0D))) {
            if (!core.isFighting() || core.getState() == SafEntity.STATE_BOOTING || !core.isInside(mc.player)) {
                continue;
            }
            boolean up = core.shieldsUp();
            Component label = Component.translatable("saf.otherside.shields")
                    .append(Component.translatable(up ? "saf.otherside.shields.up" : "saf.otherside.shields.down"));
            float blink = up ? 1.0F : 0.6F + 0.4F * Mth.sin((mc.level.getGameTime() + partial) * 0.6F);
            int colour = up ? 0x5FE8FF : 0xFF4A3A;
            int width = mc.font.width(label);
            int x = (g.guiWidth() - width) / 2;
            int y = 31; // under her boss bar
            g.fill(x - 4, y - 2, x + width + 4, y + 10, 0x90000000);
            g.drawString(mc.font, label, x, y, ((int) (blink * 255.0F) << 24) | colour, false);
            return;
        }
    }

    /** The bar: a white box, the target (green in the middle to red at the ends), the cursor, and the damage done. */
    private static void renderBar(GuiGraphics g, Font font, float partial) {
        int w = Math.min(240, g.guiWidth() - 40);
        int h = 44;
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() - 108;
        float open = Mth.clamp((barAge + (stopped < 0.0F ? partial : 0.0F)) / 4.0F, 0.0F, 1.0F);
        float close = stopped < 0.0F ? 1.0F : Mth.clamp((RESULT_TICKS - resultAge - partial) / 6.0F, 0.0F, 1.0F);
        float grow = (1.0F - (1.0F - open) * (1.0F - open)) * close;
        int shownH = Math.max(2, (int) (h * grow));
        int top = y + (h - shownH) / 2;
        g.fill(x - 3, top - 3, x + w + 3, top + shownH + 3, 0xFFFFFFFF);
        g.fill(x, top, x + w, top + shownH, 0xFF000000);
        if (grow < 0.98F) {
            return;
        }
        // the target: an eye, green in the middle, yellow, then red at the ends
        int mid = y + h / 2;
        for (int i = 0; i < w; i++) {
            float t = (i + 0.5F) / w * 2.0F - 1.0F;
            int half = (int) ((h / 2 - 4) * Math.sqrt(1.0F - t * t));
            float a = Math.abs(t);
            int colour = a < 0.08F ? 0xFFE8FFE0 : a < 0.45F ? lerp(0xFF2EE85A, 0xFFF2E33A, (a - 0.08F) / 0.37F) : lerp(0xFFF2E33A, 0xFFD8262A, (a - 0.45F) / 0.55F);
            if (i % 2 == 0) {
                colour = lerp(colour, 0xFF000000, 0.25F);
            }
            g.fill(x + i, mid - half, x + i + 1, mid + half, colour);
        }
        g.fill(x + w / 2 - 1, y + 3, x + w / 2 + 1, y + h - 3, 0xFFFFFFFF);
        // the cursor
        float at = stopped < 0.0F ? cursor(partial) : Math.min(stopped, 1.0F);
        int cx = x + (int) (Mth.clamp(at, 0.0F, 1.0F) * (w - 6));
        boolean flash = stopped >= 0.0F && stopped <= 1.0F && (resultAge / 2) % 2 == 0;
        g.fill(cx - 1, y + 1, cx + 7, y + h - 1, 0xFF000000);
        g.fill(cx, y + 2, cx + 6, y + h - 2, flash ? 0xFF000000 : 0xFFFFFFFF);
        g.fill(cx + 2, y + 4, cx + 4, y + h - 4, flash ? 0xFFFFFFFF : 0xFF000000);
        if (stopped < 0.0F) {
            Component hint = Component.translatable("saf.otherside.bar_hint");
            g.drawString(font, hint, (g.guiWidth() - font.width(hint)) / 2, y - 16, 0xFFFFFFFF, true);
            return;
        }
        renderSlash(g, partial);
        // the damage, popping up and settling
        float t = resultAge + partial;
        float bounce = t < 8.0F ? Mth.sin(t / 8.0F * (float) Math.PI) * 14.0F : 0.0F;
        String text = dealt <= 0.0F ? Component.translatable("saf.otherside.miss").getString() : String.valueOf(Math.round(dealt));
        int colour = dealt <= 0.0F ? 0xFFC0C0C0 : critical ? 0xFFFFD43A : 0xFFFF3030;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(g.guiWidth() / 2.0F, y - 22.0F - bounce, 0.0F);
        float scale = critical ? 2.6F : 2.0F;
        pose.scale(scale, scale, 1.0F);
        g.drawString(font, text, -font.width(text) / 2, -4, colour, true);
        pose.popPose();
        if (critical) {
            Component crit = Component.translatable("saf.otherside.crit");
            g.drawString(font, crit, (g.guiWidth() - font.width(crit)) / 2, (int) (y - 46.0F - bounce), 0xFFFFE680, true);
        }
    }

    /** The cut across the middle of the screen (over her), right after a blow lands. */
    private static void renderSlash(GuiGraphics g, float partial) {
        if (dealt <= 0.0F) {
            return;
        }
        float t = resultAge + partial;
        if (t > 10.0F) {
            return;
        }
        float grow = Mth.clamp(t / 4.0F, 0.0F, 1.0F);
        int alpha = (int) (255 * Mth.clamp((10.0F - t) / 6.0F, 0.0F, 1.0F));
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int length = (int) (70 * grow);
        for (int k = -1; k <= 1; k++) {
            int width = k == 0 ? 3 : 1;
            for (int i = -length; i <= length; i++) {
                int px = cx + i + k * 6;
                int py = cy - i + k * 2;
                g.fill(px, py - width, px + 1, py + width, alpha << 24 | (critical ? 0xFFD43A : 0xFF2020));
            }
        }
    }

    private static int lerp(int from, int to, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int a = (int) Mth.lerp(t, from >>> 24, to >>> 24);
        int r = (int) Mth.lerp(t, from >> 16 & 255, to >> 16 & 255);
        int gr = (int) Mth.lerp(t, from >> 8 & 255, to >> 8 & 255);
        int b = (int) Mth.lerp(t, from & 255, to & 255);
        return a << 24 | r << 16 | gr << 8 | b;
    }
}
