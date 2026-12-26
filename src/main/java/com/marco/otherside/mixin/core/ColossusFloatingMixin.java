package com.marco.otherside.mixin.core;

import com.marco.otherside.colossus.ColossusRide;
import com.marco.otherside.world.ColossusIsle;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.78.0: one standing on the colossus has no blocks under them, which a server that forbids flying
 * takes for flying and kicks. Riding it is not flying.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ColossusFloatingMixin {

    @Shadow
    public ServerPlayer player;

    @Shadow
    private boolean clientIsFloating;

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void otherside$riding(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (this.clientIsFloating && ColossusIsle.here(this.player.level())
                && (ColossusRide.riding(this.player.level().getGameTime(), this.player.position(),
                ColossusIsle.built(this.player.level())) >= 0
                // (or hanging from a grip of the parkour)
                || com.marco.otherside.colossus.ColossusParkour.nearest(this.player.level().getGameTime(),
                this.player.position().add(0.0D, this.player.getBbHeight() + 0.15D, 0.0D), 3.0D) != null)) {
            this.clientIsFloating = false;
        }
        // 1.92.0: nor is standing on a whale
        if (this.clientIsFloating && com.marco.otherside.whale.WhaleBack.on(this.player) != null) {
            this.clientIsFloating = false;
        }
    }
}
