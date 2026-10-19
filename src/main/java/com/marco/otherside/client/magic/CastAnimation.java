package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * A player casting a spell, as everyone sees it (the server tells them: {@link MagicPayloads.Cast}): the casting arm
 * swings up and points where they look, holds there a moment and comes back down, sparks of the spell's colour at the
 * hand. The big spells (the advanced ones) take both arms, raised high and apart. Seen from one's own eyes, the hand
 * thrusts forward. A held spell (Celestial Judgment) keeps both arms up for as long as it charges ({@link #channel}). The
 * arms are posed after the model's own animation (a mixin calls {@link #pose}).
 */
public final class CastAnimation {

    /** How long a cast takes, in ticks: the arm rises over the first part, holds, then falls. */
    public static final float TICKS = 14.0F;
    private static final float RISE = 0.22F;
    private static final float FALL = 0.55F;

    /** A cast under way: the caster's age (ticks) when it began, and the spell. */
    private record Cast(int start, Spell spell) {
    }

    private static final Map<Integer, Cast> CASTS = new HashMap<>();
    /** Players holding a spell that charges (both arms up until it fires or is let go). */
    private static final Map<Integer, Spell> CHANNELS = new HashMap<>();

    private CastAnimation() {
    }

    public static void init() {
        Magic.clientCast = CastAnimation::start;
    }

    private static void start(MagicPayloads.Cast cast) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level != null ? mc.level.getEntity(cast.entity()) : null;
        if (entity instanceof Player) {
            CASTS.put(entity.getId(), new Cast(entity.tickCount, Spell.byIndex(cast.spell())));
        }
    }

    /** Player {@code entity} starts ({@code on}) or stops holding {@code spell} up while it charges. */
    public static void channel(int entity, Spell spell, boolean on) {
        if (on) {
            CHANNELS.put(entity, spell);
        } else {
            CHANNELS.remove(entity);
        }
    }

    /** Whether {@code spell} is cast with both arms. */
    public static boolean twoHanded(Spell spell) {
        return spell.group.advanced();
    }

    /** How far the arm is raised (0 to 1) at {@code age} ticks of the caster's life, for {@code cast}. */
    private static float raised(Cast cast, float age) {
        float t = (age - cast.start) / TICKS;
        if (t < 0.0F || t >= 1.0F) {
            return 0.0F;
        }
        if (t < RISE) {
            float k = t / RISE;
            return 1.0F - (1.0F - k) * (1.0F - k);
        }
        if (t < FALL) {
            return 1.0F;
        }
        float k = (t - FALL) / (1.0F - FALL);
        return 1.0F - k * k;
    }

    /** Poses {@code model}'s arms for {@code entity}'s cast, if it is casting (after the model's own animation). */
    public static void pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        if (CASTS.isEmpty() && CHANNELS.isEmpty()) {
            return;
        }
        Spell held = CHANNELS.get(entity.getId());
        Cast cast = held != null ? new Cast(0, held) : CASTS.get(entity.getId());
        if (cast == null) {
            return;
        }
        float up = held != null ? 1.0F : raised(cast, ageInTicks);
        if (up <= 0.0F) {
            return;
        }
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = right ? model.rightArm : model.leftArm;
        ModelPart off = right ? model.leftArm : model.rightArm;
        float out = right ? 1.0F : -1.0F; // the right arm opens outward with +z, the left with -z
        if (twoHanded(cast.spell)) {
            // both arms raised high and apart, calling it down
            aim(main, up, -2.7F + model.head.xRot * 0.3F, model.head.yRot * 0.5F, 0.35F * out);
            aim(off, up, -2.7F + model.head.xRot * 0.3F, model.head.yRot * 0.5F, -0.35F * out);
        } else {
            // the casting arm points where they look; the other opens a little
            aim(main, up, -Mth.HALF_PI + model.head.xRot, model.head.yRot - 0.1F * out, 0.0F);
            aim(off, up * 0.6F, -0.35F, 0.0F, -0.25F * out);
        }
    }

    private static void aim(ModelPart arm, float k, float xRot, float yRot, float zRot) {
        arm.xRot = Mth.lerp(k, arm.xRot, xRot);
        arm.yRot = Mth.lerp(k, arm.yRot, yRot);
        arm.zRot = Mth.lerp(k, arm.zRot, zRot);
    }

    /** Sparks of the spell's colour at the casting hand while the arm is up; casts that are over are forgotten. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            CASTS.clear();
            CHANNELS.clear();
            return;
        }
        CHANNELS.keySet().removeIf(id -> !(mc.level.getEntity(id) instanceof Player));
        for (Map.Entry<Integer, Spell> entry : CHANNELS.entrySet()) {
            Entity entity = mc.level.getEntity(entry.getKey());
            if (entity instanceof Player player && (player != mc.player || !mc.options.getCameraType().isFirstPerson())) {
                sparks(mc, player, entry.getValue());
            }
        }
        for (Iterator<Map.Entry<Integer, Cast>> it = CASTS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Cast> entry = it.next();
            Entity entity = mc.level.getEntity(entry.getKey());
            Cast cast = entry.getValue();
            if (!(entity instanceof Player player) || entity.tickCount - cast.start >= TICKS) {
                it.remove();
                continue;
            }
            if (raised(cast, entity.tickCount) < 0.7F || player == mc.player && mc.options.getCameraType().isFirstPerson()
                    || CHANNELS.containsKey(player.getId())) {
                continue;
            }
            sparks(mc, player, cast.spell);
        }
    }

    /** Sparks of {@code spell}'s colour at the hands of {@code player} (raised). */
    private static void sparks(Minecraft mc, Player player, Spell spell) {
        int rgb = spell.color;
        DustParticleOptions dust = new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F), 0.7F);
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 side = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw)); // toward the right hand
        Vec3 look = player.getLookAngle();
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        if (twoHanded(spell)) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 hand = player.position().add(0.0D, 2.15D, 0.0D).add(side.scale(0.45D * s));
                mc.level.addParticle(dust, hand.x, hand.y, hand.z, 0.0D, 0.02D, 0.0D);
            }
        } else {
            Vec3 hand = player.getEyePosition().add(look.scale(0.75D)).add(side.scale(right ? 0.35D : -0.35D)).subtract(0.0D, 0.3D, 0.0D);
            mc.level.addParticle(dust, hand.x, hand.y, hand.z, look.x * 0.02D, look.y * 0.02D, look.z * 0.02D);
        }
    }

    /** Seen from one's own eyes: the casting hand thrusts forward and up while the arm is raised. */
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Cast cast = CASTS.get(mc.player.getId());
        if (cast == null && !CHANNELS.containsKey(mc.player.getId())) {
            return;
        }
        float up = CHANNELS.containsKey(mc.player.getId()) ? 1.0F : raised(cast, mc.player.tickCount + event.getPartialTick());
        if (up <= 0.0F) {
            return;
        }
        event.getPoseStack().translate(0.0F, 0.1F * up, -0.18F * up);
        event.getPoseStack().mulPose(Axis.XP.rotationDegrees(-18.0F * up));
    }
}
