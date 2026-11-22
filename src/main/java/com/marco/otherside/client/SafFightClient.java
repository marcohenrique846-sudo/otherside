package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SafArmEntity;
import com.marco.otherside.entity.SafCoreEntity;
import com.marco.otherside.entity.SafEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * Saf's fight on the client: the shields' state under the boss bar, the screen shaking with her strikes and her arms'
 * blows, and sparks along her beam and round her racks. (Blows on her are Minecraft's own: no bar to time them.)
 */
public final class SafFightClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_fight");
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.2F, 0.1F), 1.0F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.3F, 0.9F, 1.0F), 0.8F);

    private static float shake;
    private static final Set<Long> SHAKEN = new HashSet<>();

    private SafFightClient() {
    }

    /** One of her arms hit (a smash, a clap, a grab): the screen shakes, harder the closer you are. */
    public static void onArmImpact(SafArmEntity arm) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        double d = Math.sqrt(mc.player.distanceToSqr(arm));
        shake = Math.max(shake, (float) Mth.clamp(1.6D - d / 10.0D, 0.0D, 1.4D));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            SHAKEN.clear();
            return;
        }
        shake *= 0.82F;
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
        renderShields(g, mc, delta.getGameTimeDeltaPartialTick(false));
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
}
