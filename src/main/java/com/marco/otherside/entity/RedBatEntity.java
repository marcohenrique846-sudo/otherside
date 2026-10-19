package com.marco.otherside.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.joml.Vector3f;

/**
 * Red Bat: a rare variant of the bat, found where bats are (dark caves). Same flight and roosting; it leaves a faint
 * trail of red dust and drops its wing, which with a Fairy Crystal makes the Bat Wings.
 */
public class RedBatEntity extends Bat {

    private static final DustParticleOptions RED_DUST = new DustParticleOptions(new Vector3f(0.75F, 0.08F, 0.1F), 0.6F);

    public RedBatEntity(EntityType<? extends Bat> entityType, Level level) {
        super(entityType, level);
    }

    /** Same rules as the bat (dark, below sea level; on Halloween anywhere dark), ignoring the type. */
    public static boolean checkRedBatSpawnRules(EntityType<RedBatEntity> type, LevelAccessor level, MobSpawnType reason,
                                                BlockPos pos, RandomSource random) {
        return Bat.checkBatSpawnRules(EntityType.BAT, level, reason, pos, random);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && !this.isResting() && this.tickCount % 4 == 0) {
            this.level().addParticle(RED_DUST, this.getX(), this.getY() + 0.3D, this.getZ(), 0.0D, 0.0D, 0.0D);
        }
    }
}
