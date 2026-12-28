package com.marco.otherside.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marco.otherside.hearth.HearthGate;
import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.96.0: a portal in the Nether takes one back to the world one came from, the Overworld or the Hearthlands. */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {

    @WrapOperation(method = "getPortalDestination", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;getLevel(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/server/level/ServerLevel;"))
    private ServerLevel otherside$whereFrom(MinecraftServer server, ResourceKey<Level> to, Operation<ServerLevel> original, ServerLevel level, Entity entity, BlockPos pos) {
        HearthGate.remember(entity, level); // (stepping in: this is where it comes back to)
        if (to == Level.OVERWORLD && HearthGate.fromHearth(entity)) {
            ServerLevel hearth = original.call(server, Hearthlands.LEVEL);
            if (hearth != null) {
                return hearth;
            }
        }
        return original.call(server, to);
    }
}
