package com.marco.otherside.mixin.core;

import com.marco.otherside.hearth.tree.HearthTree;
import com.marco.otherside.hearth.tree.HearthTrees;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.93.0: in the Hearthlands the trees come up as that world's own ({@link HearthTrees}). */
@Mixin(ConfiguredFeature.class)
public abstract class ConfiguredFeatureMixin {

    @Shadow
    @Final
    private FeatureConfiguration config;

    @Shadow
    @Final
    private net.minecraft.world.level.levelgen.feature.Feature<?> feature;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void otherside$hearthTree(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        // 1.104.0: nothing tall grows over a Crimson Rift
        if ((this.config instanceof TreeConfiguration || this.feature instanceof com.marco.otherside.hearth.VioletCrystalFeature) && com.marco.otherside.rift.RiftPiece.clears(level, pos)) {
            cir.setReturnValue(false);
            return;
        }
        if (this.config instanceof TreeConfiguration tree && HearthTrees.here(level)) {
            HearthTree kind = HearthTrees.kind(tree, random, pos);
            if (kind != null) {
                cir.setReturnValue(HearthTrees.grow(level, kind, tree, random, pos));
            }
        }
    }
}
