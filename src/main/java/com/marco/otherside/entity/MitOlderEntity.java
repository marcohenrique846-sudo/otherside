package com.marco.otherside.entity;

import com.marco.otherside.world.AtlasRite;
import com.marco.otherside.world.OlderMitQuest;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 1.91.0: Mit grown up, many journeys later, in her grotto under the Fountain Island ({@code worldgen.plaza.PlazaNook}). Like
 * her younger self she stays where she stands and nobody can hurt her. Lent a Star Atlas she makes it the Radiant Atlas
 * ({@link OlderMitQuest}): while that lasts ({@link AtlasRite}) she faces the one she does it for and hears no one else.
 */
public class MitOlderEntity extends MitEntity {

    /** Whose atlas she is working on: their entity's id plus one (0: no one's). */
    private static final EntityDataAccessor<Integer> RITE = SynchedEntityData.defineId(MitOlderEntity.class, EntityDataSerializers.INT);
    /** How much bigger she stands than she was modelled (1.91.1); the cutscene's camera goes by it too. */
    public static final float GROWN = 1.13F;
    /** The way she faces: east, to the stair. */
    public static final float YAW = -90.0F;

    @Nullable
    private UUID giver;
    private int riteTicks;

    public MitOlderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RITE, 0);
    }

    /** She looks at whoever comes near, but never idly about: that would turn her back to the way in. */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 10.0F, 1.0F));
    }

    /** Her body does not follow her head: {@link #tick} turns it. */
    @Override
    protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
        return new net.minecraft.world.entity.ai.control.BodyRotationControl(this) {
            @Override
            public void clientTick() {
            }
        };
    }

    /** Puts her at {@code home}, facing the way in. */
    public void settle(Vec3 home) {
        this.moveTo(home.x, home.y, home.z, YAW, 0.0F);
        this.face(YAW);
        this.setHome(home);
    }

    private void face(float yaw) {
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
        this.setYHeadRot(yaw);
    }

    /** Wide enough for her key and, while she works, for the book and its light. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(this.inRite() ? 5.0D : 1.2D);
    }

    @Override
    protected boolean twinkles() {
        return false;
    }

    /** Whether she is at work on someone's atlas. */
    public boolean inRite() {
        return this.entityData.get(RITE) > 0;
    }

    /** The entity id of the one she works for (-1: no one). */
    public int riteFor() {
        return this.entityData.get(RITE) - 1;
    }

    /** How long she has been at it (ticks; each side counts its own). */
    public int riteTicks() {
        return this.riteTicks;
    }

    public void startRite(ServerPlayer player) {
        this.giver = player.getUUID();
        this.riteTicks = 0;
        this.entityData.set(RITE, player.getId() + 1);
        this.face(YAW);
    }

    /** Goes straight to its end (whoever watches skipped it). */
    public void skipRite(ServerPlayer player) {
        if (this.inRite() && player.getUUID().equals(this.giver)) {
            if (this.riteTicks < AtlasRite.CHANGE) {
                OlderMitQuest.improve(player, this);
            }
            this.finish(player);
        }
    }

    private void finish(@Nullable ServerPlayer player) {
        this.entityData.set(RITE, 0);
        this.riteTicks = 0;
        this.giver = null;
        if (player != null) {
            OlderMitQuest.finished(player, this);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.inRite()) {
            this.riteTicks = 0;
            if (this.level().isClientSide) {
                this.setYBodyRot(net.minecraft.util.Mth.approachDegrees(this.yBodyRot, this.getYRot(), 12.0F));
            } else if (this.talkTicks() == 0) {
                // left alone she turns back to the way in (her head still follows whoever comes near)
                this.setYBodyRot(net.minecraft.util.Mth.approachDegrees(this.yBodyRot, YAW, 6.0F));
                this.setYRot(this.yBodyRot);
            }
            return;
        }
        this.riteTicks++;
        this.face(YAW);
        if (this.level().isClientSide) {
            AtlasRite.clientTick(this);
            return;
        }
        ServerPlayer player = this.giver != null && this.level().getPlayerByUUID(this.giver) instanceof ServerPlayer p ? p : null;
        if (player == null || !player.isAlive() || player.distanceToSqr(this) > 100.0D) {
            this.finish(null); // gone: whatever she has not done yet stays as it was
            return;
        }
        if (this.riteTicks == AtlasRite.CHANGE) {
            OlderMitQuest.improve(player, this);
        }
        if (this.riteTicks >= AtlasRite.LENGTH) {
            this.finish(player);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer sp) {
            OlderMitQuest.talk(sp, this);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }
}
