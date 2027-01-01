package com.marco.otherside.mixin.core;

import com.marco.otherside.client.magic.CastAnimation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player casting a spell raises their arm ({@link CastAnimation}): posed after the model's own animation, before the
 * player model copies the arms onto the sleeves.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelCastMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void otherside$castPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                                    float headPitch, CallbackInfo ci) {
        if (entity instanceof Player) {
            com.marco.otherside.client.VesperiteBlade.pose((HumanoidModel<?>) (Object) this, entity, limbSwing, limbSwingAmount, ageInTicks);
            CastAnimation.pose((HumanoidModel<?>) (Object) this, entity, ageInTicks);
            com.marco.otherside.client.rift.RiftPose.pose((HumanoidModel<?>) (Object) this);
        }
    }
}
