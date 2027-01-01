package com.marco.otherside.cyber;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.104.0: the place on the Surgery Table's chair: nothing to be seen, it only holds whoever sits there (since the chair is
 * used until its menu is closed or they get up). Never saved; it goes with the chair or with the one sitting.
 */
public class SurgerySeatEntity extends Entity {

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, OtherSide.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<SurgerySeatEntity>> TYPE = ENTITIES.register("surgery_seat",
            () -> EntityType.Builder.<SurgerySeatEntity>of(SurgerySeatEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(20).build("surgery_seat"));

    /** Where one's feet would be, from the block's middle on the floor: so the thighs lie on the seat and the back on the padding. */
    private static final double UP = 0.39D;
    private static final double AHEAD = -0.05D;

    public SurgerySeatEntity(EntityType<? extends SurgerySeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Puts {@code player} on the chair at {@code pos}; false if somebody is on it, or they cannot sit now. */
    public static boolean sit(ServerPlayer player, BlockPos pos, BlockState state) {
        if (player.isPassenger() || player.isSpectator() || player.getScale() != 1.0F || Rebirth.robot(player) || occupied(player.level(), pos)) {
            return false;
        }
        SurgerySeatEntity seat = new SurgerySeatEntity(TYPE.get(), player.level());
        float yaw = state.getValue(SurgeryTableBlock.FACING).getOpposite().toYRot();
        seat.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
        if (!player.level().addFreshEntity(seat)) {
            return false;
        }
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        return player.startRiding(seat, true);
    }

    public static boolean occupied(Level level, BlockPos pos) {
        return !level.getEntitiesOfClass(SurgerySeatEntity.class, new AABB(pos), Entity::isVehicle).isEmpty();
    }

    /** Gets {@code player} up, if they sit on the chair at {@code pos}. */
    public static void leave(Player player, BlockPos pos) {
        if (player.getVehicle() instanceof SurgerySeatEntity seat && seat.blockPosition().equals(pos)) {
            player.stopRiding();
        }
    }

    @Override
    public void tick() {
        BlockPos pos = this.blockPosition();
        if (this.level().isClientSide) {
            if (this.isVehicle() && this.level().getBlockEntity(pos) instanceof SurgeryTableBlock.SurgeryTableBlockEntity chair) {
                chair.seatedAt = this.level().getGameTime();
            }
        } else if (!this.isVehicle() || !(this.level().getBlockState(pos).getBlock() instanceof SurgeryTableBlock)) {
            this.ejectPassengers();
            this.discard();
        }
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        Vec3 front = Vec3.directionFromRotation(0.0F, this.getYRot());
        move.accept(passenger, this.getX() + front.x * AHEAD, this.getY() + UP, this.getZ() + front.z * AHEAD);
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(this.getYRot());
        }
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        passenger.setYBodyRot(this.getYRot());
        float off = Mth.wrapDegrees(passenger.getYRot() - this.getYRot());
        float held = Mth.clamp(off, -75.0F, 75.0F);
        passenger.yRotO += held - off;
        passenger.setYRot(passenger.getYRot() + held - off);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /** In front of the chair; at its sides or behind it if there is no room. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Direction front = Direction.fromYRot(this.getYRot());
        for (Direction way : new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
            for (int down = 0; down >= -1; down--) {
                Vec3 at = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), this.blockPosition().relative(way).above(down), false);
                if (at != null) {
                    return at;
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
    }

    @Override
    public EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        return this.getType().getDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
