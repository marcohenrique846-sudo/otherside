package com.marco.otherside.client;

import com.marco.otherside.magic.Morph;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Players in a Shapeshift form ({@link Morph}) are drawn as that creature: each has a stand-in of it, never added to the
 * world, that follows them every tick (place, turn, head, walk) and is drawn in their place; the owner's hand is hidden
 * in first person.
 */
public final class MorphClient {

    /** The stand-in of each shapeshifted player in sight (entity id). */
    private static final Int2ObjectMap<LivingEntity> STAND_INS = new Int2ObjectOpenHashMap<>();
    private static ClientLevel lastLevel;

    private MorphClient() {
    }

    public static void init() {
        Morph.clientChanged = STAND_INS::remove;
    }

    /** The stand-in for {@code player} (made when first needed), or null when they are themselves. */
    static LivingEntity standIn(Player player) {
        ResourceLocation form = Morph.formOf(player);
        if (form == null) {
            return null;
        }
        LivingEntity standIn = STAND_INS.get(player.getId());
        if (standIn == null || !BuiltInRegistries.ENTITY_TYPE.getKey(standIn.getType()).equals(form)) {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(form).orElse(null);
            if (type == null || !(type.create(player.level()) instanceof LivingEntity made)) {
                return null;
            }
            if (made instanceof Mob mob) {
                mob.setNoAi(true);
            }
            made.setPos(player.getX(), player.getY(), player.getZ());
            follow(made, player, true);
            standIn = made;
            STAND_INS.put(player.getId(), standIn);
        }
        return standIn;
    }

    /** Moves the stand-in with its player; {@code snap}: no movement in between (just made). */
    private static void follow(LivingEntity standIn, Player player, boolean snap) {
        standIn.xo = snap ? player.getX() : standIn.getX();
        standIn.yo = snap ? player.getY() : standIn.getY();
        standIn.zo = snap ? player.getZ() : standIn.getZ();
        standIn.xOld = standIn.xo;
        standIn.yOld = standIn.yo;
        standIn.zOld = standIn.zo;
        standIn.setPos(player.getX(), player.getY(), player.getZ());
        standIn.yRotO = snap ? player.getYRot() : standIn.getYRot();
        standIn.xRotO = snap ? player.getXRot() : standIn.getXRot();
        standIn.setYRot(player.getYRot());
        standIn.setXRot(player.getXRot());
        standIn.yBodyRotO = snap ? player.yBodyRot : standIn.yBodyRot;
        standIn.yBodyRot = player.yBodyRot;
        standIn.yHeadRotO = snap ? player.yHeadRot : standIn.yHeadRot;
        standIn.yHeadRot = player.yHeadRot;
        standIn.setOnGround(player.onGround());
        standIn.setShiftKeyDown(player.isShiftKeyDown());
        standIn.setSprinting(player.isSprinting());
        standIn.hurtTime = player.hurtTime;
        standIn.hurtDuration = player.hurtDuration;
        standIn.deathTime = player.deathTime;
        standIn.swinging = player.swinging;
        standIn.swingTime = player.swingTime;
        standIn.attackAnim = player.attackAnim;
        standIn.oAttackAnim = player.oAttackAnim;
        standIn.setInvisible(player.isInvisible());
        standIn.tickCount = player.tickCount;
        if (!snap) {
            standIn.calculateEntityAnimation(false);
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != lastLevel) {
            STAND_INS.clear();
            lastLevel = mc.level;
        }
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        if (Morph.clientLeft > 0) {
            Morph.clientLeft--;
        }
        STAND_INS.int2ObjectEntrySet().removeIf(entry -> !(mc.level.getEntity(entry.getIntKey()) instanceof Player player) || !Morph.isMorphed(player));
        for (Player player : mc.level.players()) {
            if (Morph.isMorphed(player)) {
                LivingEntity standIn = standIn(player);
                if (standIn != null) {
                    follow(standIn, player, false);
                }
            }
        }
    }

    /** A shapeshifted player is drawn as their creature instead. */
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        LivingEntity standIn = standIn(event.getEntity());
        if (standIn == null) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = event.getPoseStack();
        float partialTick = event.getPartialTick();
        float yaw = net.minecraft.util.Mth.lerp(partialTick, standIn.yRotO, standIn.getYRot());
        var renderer = mc.getEntityRenderDispatcher().getRenderer(standIn);
        pose.pushPose();
        renderer.render(standIn, yaw, partialTick, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    /** No hand in first person while shapeshifted. */
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && Morph.isMorphed(mc.player)) {
            event.setCanceled(true);
        }
    }
}
