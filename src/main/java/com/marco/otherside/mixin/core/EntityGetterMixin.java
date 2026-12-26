package com.marco.otherside.mixin.core;

import com.marco.otherside.world.ColossusIsle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.78.0: the colossus is solid (1.79.0: the whole of it). The game asks here for the entities a moving body bumps into (to
 * move it, to see whether there is room, to keep a sneaking player from an edge): on the colossus's isle its boxes are
 * added to the answer.
 */
@Mixin(EntityGetter.class)
public interface EntityGetterMixin {

    @Inject(method = "getEntityCollisions", at = @At("RETURN"), cancellable = true)
    private void otherside$colossus(@Nullable Entity entity, AABB box, CallbackInfoReturnable<List<VoxelShape>> cir) {
        if (this instanceof Level level && box.getSize() >= 1.0E-7D) {
            otherside$add(ColossusIsle.here(level) ? ColossusIsle.shapes(level, entity, box) : List.of(), cir);
            // 1.92.0: and so are the whales
            otherside$add(com.marco.otherside.whale.WhaleBack.shapes(level, entity, box), cir);
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private static void otherside$add(List<VoxelShape> more, CallbackInfoReturnable<List<VoxelShape>> cir) {
        if (!more.isEmpty()) {
            List<VoxelShape> all = new ArrayList<>(cir.getReturnValue());
            all.addAll(more);
            cir.setReturnValue(all);
        }
    }
}
