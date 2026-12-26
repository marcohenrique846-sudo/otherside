package com.marco.otherside.clockwork;

import com.marco.otherside.world.WindWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

/** 1.94.0: what winds the springs: the hand crank, the water wheel, the windmill and the expansion furnace. */
public final class Generators {

    private Generators() {
    }

    // --- the hand crank

    public static class CrankBlock extends KineticBlock {

        /** Toward what it turns. */
        public static final DirectionProperty FACING = BlockStateProperties.FACING;
        private static final VoxelShape[] SHAPES = {Block.box(3, 0, 3, 13, 10, 13), Block.box(3, 6, 3, 13, 16, 13), Block.box(3, 3, 0, 13, 13, 10),
                Block.box(3, 3, 6, 13, 13, 16), Block.box(0, 3, 3, 10, 13, 13), Block.box(6, 3, 3, 16, 13, 13)};

        public CrankBlock(Properties properties) {
            super(properties, SHAPES[0], Crank::new);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES[state.getValue(FACING).get3DDataValue()];
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side == state.getValue(FACING);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.getBlockEntity(pos) instanceof Crank crank) {
                if (!level.isClientSide) {
                    crank.wind(player);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }

    public static class Crank extends GeneratorBlockEntity {

        /** How long one push of it lasts (the use key, held, pushes every four ticks). */
        public static final int PUSH = 10;
        private long until;
        private int pushes;

        public Crank(BlockPos pos, BlockState state) {
            super(Clockwork.CRANK_ENTITY.get(), pos, state);
        }

        public void wind(@javax.annotation.Nullable Player player) {
            this.until = this.level.getGameTime() + PUSH;
            if (player != null) {
                player.causeFoodExhaustion(0.04F);
            }
            if (this.pushes++ % 3 == 0) {
                this.level.playSound(null, this.worldPosition, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.35F, 0.6F + (this.pushes % 2) * 0.12F);
            }
        }

        @Override
        public float rate() {
            return this.level != null && this.level.getGameTime() <= this.until ? (float) ClockConfig.of(ClockConfig.CRANK_ENERGY) : 0.0F;
        }

        @Override
        public float torque() {
            return (float) ClockConfig.of(ClockConfig.CRANK_TORQUE);
        }

        @Override
        public float pace() {
            return 11.0F;
        }
    }

    // --- the water wheel

    public static class WheelBlock extends KineticBlock {

        public WheelBlock(Properties properties) {
            super(properties, Block.box(1, 1, 1, 15, 15, 15), Wheel::new);
        }

        /** Its axle: the way its front looks, and out at both ends. */
        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis() == state.getValue(FACING).getAxis();
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Wheel wheel) {
                wheel.look();
                tell(player, wheel.blocked ? "wheel.blocked" : wheel.flow ? "generator" : "wheel.dry", DrumItem.number(wheel.torque()), DrumItem.number(wheel.rate()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class Wheel extends GeneratorBlockEntity {

        private boolean flow;
        private boolean blocked;

        public Wheel(BlockPos pos, BlockState state) {
            super(Clockwork.WHEEL_ENTITY.get(), pos, state);
        }

        /** Looks at the eight blocks its rim sweeps: running water in any of them turns it, a solid one stops it. */
        void look() {
            this.flow = false;
            this.blocked = false;
            Direction.Axis axis = this.getBlockState().getValue(KineticBlock.FACING).getAxis();
            for (int a = -1; a <= 1; a++) {
                for (int y = -1; y <= 1; y++) {
                    if (a == 0 && y == 0) {
                        continue;
                    }
                    BlockPos at = axis == Direction.Axis.X ? this.worldPosition.offset(0, y, a) : this.worldPosition.offset(a, y, 0);
                    BlockState state = this.level.getBlockState(at);
                    if (state.isCollisionShapeFullBlock(this.level, at)) {
                        this.blocked = true;
                    }
                    FluidState fluid = state.getFluidState();
                    if (fluid.is(FluidTags.WATER) && (!fluid.isSource() || fluid.getFlow(this.level, at).lengthSqr() > 1.0E-4D)) {
                        this.flow = true;
                    }
                }
            }
        }

        @Override
        protected void serverTick() {
            if ((this.level.getGameTime() + this.worldPosition.asLong()) % 20L == 0L) {
                this.look();
            }
            super.serverTick();
        }

        @Override
        public float rate() {
            return this.flow && !this.blocked ? (float) ClockConfig.of(ClockConfig.WHEEL_ENERGY) : 0.0F;
        }

        @Override
        public float torque() {
            return (float) ClockConfig.of(ClockConfig.WHEEL_TORQUE);
        }

        @Override
        public float pace() {
            return 3.0F;
        }
    }

    // --- the windmill

    public static class MillBlock extends KineticBlock {

        public MillBlock(Properties properties) {
            super(properties, net.minecraft.world.phys.shapes.Shapes.block(), Mill::new);
        }

        /** Its sails look at whoever puts it there; the shaft goes out behind. */
        @Override
        protected boolean ahead() {
            return false;
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side == state.getValue(FACING).getOpposite();
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Mill mill) {
                mill.look();
                tell(player, mill.open ? "generator" : "mill.blocked", DrumItem.number(mill.torque()), DrumItem.number(mill.rate()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class Mill extends GeneratorBlockEntity {

        /** How far its sails reach (blocks from the hub). */
        public static final int REACH = 2;
        private boolean open;
        private float wind;

        public Mill(BlockPos pos, BlockState state) {
            super(Clockwork.MILL_ENTITY.get(), pos, state);
        }

        /** How hard the wind blows up there (0..1): by the height, harder in the rain, in a storm and in the mod's own wind. */
        void look() {
            Direction front = this.getBlockState().getValue(KineticBlock.FACING);
            BlockPos hub = this.worldPosition.relative(front);
            this.open = this.level.canSeeSky(hub.above(REACH + 1));
            for (int a = -REACH; a <= REACH && this.open; a++) {
                for (int y = -REACH; y <= REACH; y++) {
                    BlockPos at = hub.relative(front.getClockWise(), a).above(y);
                    if (!this.level.getBlockState(at).getCollisionShape(this.level, at).isEmpty()) {
                        this.open = false;
                        break;
                    }
                }
            }
            float height = Mth.clamp((this.worldPosition.getY() - this.level.getSeaLevel()) / 110.0F, 0.0F, 1.0F);
            float weather = this.level.isThundering() ? 0.5F : this.level.isRaining() ? 0.25F : 0.0F;
            if (this.level instanceof ServerLevel server && WindWeather.isWindy(server.getServer())) {
                weather = Math.max(weather, 0.6F);
            }
            this.wind = Math.min(1.0F, height * 0.75F + weather);
        }

        @Override
        protected void serverTick() {
            if ((this.level.getGameTime() + this.worldPosition.asLong()) % 40L == 0L) {
                this.look();
            }
            super.serverTick();
        }

        public float wind() {
            return this.wind;
        }

        @Override
        public float rate() {
            return this.open ? Mth.lerp(this.wind, (float) ClockConfig.of(ClockConfig.MILL_ENERGY_MIN), (float) ClockConfig.of(ClockConfig.MILL_ENERGY_MAX)) : 0.0F;
        }

        @Override
        public float torque() {
            return Math.round(Mth.lerp(this.wind, (float) ClockConfig.of(ClockConfig.MILL_TORQUE_MIN), (float) ClockConfig.of(ClockConfig.MILL_TORQUE_MAX)));
        }

        @Override
        public float pace() {
            return 1.5F + 3.5F * this.wind;
        }
    }

    // --- the expansion furnace

    public static class FurnaceBlock extends KineticBlock {

        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public FurnaceBlock(Properties properties) {
            super(properties, net.minecraft.world.phys.shapes.Shapes.block(), Furnace::new);
            this.registerDefaultState(this.defaultBlockState().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, LIT);
        }

        @Override
        protected boolean ahead() {
            return false;
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis().isHorizontal() && side != state.getValue(FACING);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof Furnace furnace)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (FluidUtil.getFluidHandler(stack.copyWithCount(1)).isPresent()) {
                if (!level.isClientSide) {
                    FluidUtil.interactWithFluidHandler(player, hand, furnace.tank);
                    furnace.say(player);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (stack.getBurnTime(null) > 0) {
                if (!level.isClientSide) {
                    player.setItemInHand(hand, furnace.fuel.insertItem(0, stack, false));
                    furnace.say(player);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Furnace furnace) {
                if (player.isShiftKeyDown()) {
                    player.getInventory().placeItemBackInInventory(furnace.fuel.extractItem(0, 64, false));
                }
                furnace.say(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!state.getValue(LIT)) {
                return;
            }
            Direction facing = state.getValue(FACING);
            double along = random.nextDouble() * 0.5D - 0.25D;
            Vec3 at = Vec3.atBottomCenterOf(pos).add(facing.getStepX() * 0.52D + facing.getStepZ() * along, 0.25D + random.nextDouble() * 0.2D,
                    facing.getStepZ() * 0.52D + facing.getStepX() * along);
            level.addParticle(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5D + facing.getStepX() * -0.2D, pos.getY() + 1.25D, pos.getZ() + 0.5D + facing.getStepZ() * -0.2D, 0.0D, 0.06D, 0.0D);
            if (random.nextInt(8) == 0) {
                level.playLocalSound(pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 0.8F, false);
            }
        }
    }

    /** Boils water to push its piston: hard and steady, for fuel and water. It burns them only while its turning is used. */
    public static class Furnace extends GeneratorBlockEntity {

        public static final int TANK = 4000;
        public final ItemStackHandler fuel = new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.getBurnTime(null) > 0;
            }

            @Override
            protected void onContentsChanged(int slot) {
                Furnace.this.setChanged();
            }
        };
        public final FluidTank tank = new FluidTank(TANK, f -> f.is(Fluids.WATER)) {
            @Override
            protected void onContentsChanged() {
                Furnace.this.setChanged();
            }
        };
        private int burning;
        private float thirst;
        private long used = -100L;

        public Furnace(BlockPos pos, BlockState state) {
            super(Clockwork.FURNACE_ENTITY.get(), pos, state);
        }

        void say(Player player) {
            KineticBlock.tell(player, "furnace", this.tank.getFluidAmount(), TANK, this.fuel.getStackInSlot(0).getCount(), DrumItem.number(this.torque()),
                    DrumItem.number((float) ClockConfig.of(ClockConfig.FURNACE_ENERGY)));
        }

        private boolean ready() {
            return this.tank.getFluidAmount() > 0 && (this.burning > 0 || !this.fuel.getStackInSlot(0).isEmpty());
        }

        @Override
        protected void spent(float energy) {
            this.used = this.level.getGameTime();
        }

        @Override
        protected void serverTick() {
            // a spring beside it (or under it) keeps it full
            if (this.level.getGameTime() % 10L == 0L && this.tank.getSpace() > 0) {
                for (Direction side : Direction.values()) {
                    if (this.level.getFluidState(this.worldPosition.relative(side)).isSourceOfType(Fluids.WATER)) {
                        this.tank.fill(new FluidStack(Fluids.WATER, 100), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                        break;
                    }
                }
            }
            boolean working = this.level.getGameTime() - this.used <= 5L && this.tank.getFluidAmount() > 0;
            if (working && this.burning <= 0) {
                ItemStack stack = this.fuel.getStackInSlot(0);
                this.burning = stack.getBurnTime(null);
                if (this.burning > 0) {
                    ItemStack rest = stack.getCraftingRemainingItem();
                    if (stack.getCount() == 1 && !rest.isEmpty()) {
                        this.fuel.setStackInSlot(0, rest);
                    } else {
                        this.fuel.extractItem(0, 1, false);
                    }
                }
            }
            working &= this.burning > 0;
            if (working) {
                this.burning--;
                this.thirst += ClockConfig.of(ClockConfig.FURNACE_WATER) / 20.0F;
                if (this.thirst >= 1.0F) {
                    this.tank.drain((int) this.thirst, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                    this.thirst -= (int) this.thirst;
                }
                this.turn(this.pace());
                this.setChanged();
            }
            BlockState state = this.getBlockState();
            if (state.getValue(FurnaceBlock.LIT) != working && (working || this.level.getGameTime() - this.used > 20L)) {
                this.level.setBlock(this.worldPosition, state.setValue(FurnaceBlock.LIT, working), Block.UPDATE_ALL);
            }
        }

        @Override
        public float rate() {
            return this.ready() ? (float) ClockConfig.of(ClockConfig.FURNACE_ENERGY) : 0.0F;
        }

        @Override
        public float torque() {
            return (float) ClockConfig.of(ClockConfig.FURNACE_TORQUE);
        }

        @Override
        public float pace() {
            return 9.0F;
        }

        @Override
        public void dropContents() {
            Block.popResource(this.level, this.worldPosition, this.fuel.getStackInSlot(0));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Fuel", this.fuel.serializeNBT(registries));
            tag.put("Tank", this.tank.writeToNBT(registries, new CompoundTag()));
            tag.putInt("Burning", this.burning);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.fuel.deserializeNBT(registries, tag.getCompound("Fuel"));
            this.tank.readFromNBT(registries, tag.getCompound("Tank"));
            this.burning = tag.getInt("Burning");
        }
    }
}
