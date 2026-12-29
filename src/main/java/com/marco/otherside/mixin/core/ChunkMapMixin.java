package com.marco.otherside.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marco.otherside.OtherSide;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;
import java.util.function.BooleanSupplier;

/**
 * 1.100.0: a fault of the game's own that kept a world "saving" for ever. A chunk let go and asked for again while it is still
 * being made (one dies, or is carried far off, and leaves the world right after) puts its unloading back in the queue each time
 * it is tried; on closing, when there is all the time in the world, the queue is emptied in one go, so the server went round it
 * without end, and never came to the work that would have finished the chunk. Here one round tries only what was waiting when it
 * began: the rest comes in the next.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {

    @Unique
    private int otherside$round = -1;

    @Inject(method = "processUnloads", at = @At("HEAD"), require = 0)
    private void otherside$begin(BooleanSupplier hasMoreTime, CallbackInfo ci) {
        this.otherside$round = -1;
    }

    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"), require = 0)
    private Object otherside$oneRound(Queue<?> queue, Operation<Object> poll) {
        if (this.otherside$round < 0) {
            this.otherside$round = queue.size();
        }
        if (this.otherside$round == 0) {
            if (!queue.isEmpty()) {
                OtherSide.LOGGER.debug("{} unloads left for the next round", queue.size());
            }
            return null;
        }
        this.otherside$round--;
        return poll.call(queue);
    }
}
