package com.marco.otherside.mixin.core;

import com.marco.otherside.client.combat.CombatAnimator;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The combat mode's blows posed on any humanoid body ({@link CombatAnimator}): right after the model's own animation
 * (whatever model it is: zombies and skeletons pose their arms in their own setupAnim), before it is drawn; the blade's
 * trail is drawn there too, in the model's frame.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererCombatMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Shadow
    protected M model;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER),
            require = 0)
    private void otherside$combatPose(T entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                      CallbackInfo ci) {
        if (this.model instanceof HumanoidModel<?> humanoid) {
            CombatAnimator.render(humanoid, entity, partialTicks, poseStack, buffer);
        }
    }
}
