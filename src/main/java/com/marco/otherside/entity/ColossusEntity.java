package com.marco.otherside.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * 1.78.0: the colossus as the bestiary knows it (its picture there is drawn from this). The one that walks its isle is not
 * an entity: see {@code world.ColossusIsle}. One brought into a world (by command) goes away at once.
 */
public class ColossusEntity extends Mob {

    public ColossusEntity(EntityType<? extends ColossusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            this.discard();
            return;
        }
        super.tick();
    }
}
