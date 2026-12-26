package com.marco.otherside.clockwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/** 1.94.0: what machines are programmed with: the escapement (the beat), the cam cylinder (what is done on each beat) and the end bell. */
public final class Controls {

    /** What a cam cylinder moves, beside it: {@code track} 0 to 3. */
    public interface Cammed {
        void cam(int track);
    }

    private Controls() {
    }

    // --- the escapement

    public static class EscapementBlock extends KineticBlock {

        /** The pendulum: short, medium, long. */
        public static final IntegerProperty PENDULUM = IntegerProperty.create("pendulum", 0, 2);

        public EscapementBlock(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 16, 15), Escapement::new);
            this.registerDefaultState(this.defaultBlockState().setValue(PENDULUM, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, PENDULUM);
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis() == state.getValue(FACING).getAxis();
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                BlockState next = state.cycle(PENDULUM);
                level.setBlock(pos, next, Block.UPDATE_ALL);
                int i = next.getValue(PENDULUM);
                tell(player, "escapement." + i, ClockConfig.of(ClockConfig.PENDULUM[i]));
                level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5F, 1.4F - 0.25F * i);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /**
     * Lets the turning go in beats: every so many ticks it takes a little ({@link ClockConfig#PULSE_ENERGY}) and everything
     * at the ends of the shafts before it does one thing. What it holds back stays wound behind it.
     */
    public static class Escapement extends KineticBlockEntity implements ClockNet.Source {

        private int wait;
        /** (The client's: which way the pendulum last went, and when.) */
        public long beatAt = -100L;
        public int beats;

        public Escapement(BlockPos pos, BlockState state) {
            super(Clockwork.ESCAPEMENT_ENTITY.get(), pos, state);
        }

        private Direction front() {
            return this.getBlockState().getValue(KineticBlock.FACING);
        }

        public int period() {
            return ClockConfig.of(ClockConfig.PENDULUM[this.getBlockState().getValue(EscapementBlock.PENDULUM)]);
        }

        @Override
        protected void serverTick() {
            if (++this.wait < this.period()) {
                return;
            }
            this.wait = 0;
            Direction front = this.front();
            var ends = ClockNet.ends(this.level, this.worldPosition, front);
            if (ends.isEmpty()) {
                return;
            }
            float cost = (float) ClockConfig.of(ClockConfig.PULSE_ENERGY);
            if (cost > 0.0F && ClockNet.draw(this.level, this.worldPosition, cost, 0.0F, front.getOpposite()) < cost * 0.99F) {
                return;
            }
            this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, 0);
            this.level.playSound(null, this.worldPosition, SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.25F, 1.9F);
            for (BlockPos end : ends) {
                if (this.level.getBlockEntity(end) instanceof ClockNet.Pulsed pulsed) {
                    pulsed.pulse();
                }
            }
        }

        @Override
        public boolean triggerEvent(int id, int data) {
            if (id == 1) {
                this.beatAt = this.level.getGameTime();
                this.beats++;
                return true;
            }
            return super.triggerEvent(id, data);
        }

        @Override
        public boolean gives(Direction side) {
            return side == this.front();
        }

        @Override
        public float torque() {
            return ClockNet.torque(this.level, this.worldPosition, this.front().getOpposite());
        }

        @Override
        public float left() {
            return this.torque() > 0.0F ? Float.MAX_VALUE : 0.0F;
        }

        @Override
        public float take(float energy) {
            float got = ClockNet.draw(this.level, this.worldPosition, energy, this.torque(), this.front().getOpposite());
            if (got > 0.0F) {
                this.turn(this.pace());
            }
            return got;
        }

        @Override
        public float pace() {
            return 6.0F;
        }

        @Override
        public boolean beats() {
            return true;
        }
    }

    // --- the cam cylinder

    public static class CamBlock extends KineticBlock {

        public CamBlock(Properties properties) {
            super(properties, Shapes.or(Block.box(0, 0, 1, 16, 4, 15), Block.box(1, 4, 3, 15, 14, 13)), Cams::new);
        }

        /** Its front (the pins, and the screen) looks at the player; it is driven from behind or either side. */
        @Override
        protected boolean ahead() {
            return false;
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis().isHorizontal() && side != state.getValue(FACING);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Cams cams) {
                server.openMenu(cams, buf -> buf.writeBlockPos(pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        /** The tracks with a pin at this step, added up: 1, 2, 4 and 8. */
        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof Cams cams ? cams.tracks(cams.step()) : 0;
        }
    }

    /** Eight steps, four tracks. Each beat moves it on a step; each pin there moves what stands beside it ({@link Cammed}). */
    public static class Cams extends KineticBlockEntity implements ClockNet.Pulsed, MenuProvider {

        public static final int STEPS = 8;
        public static final int TRACKS = 4;
        /** The document's own program: take, turn right, let go, come back. */
        private int pins = bit(0, 0) | bit(2, 1) | bit(4, 2) | bit(6, 3);
        private int step = STEPS - 1;
        /** (The client's.) */
        public long stepAt = -100L;

        private final ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                return index == 0 ? Cams.this.pins & 0xFFFF : index == 1 ? Cams.this.pins >>> 16 : Cams.this.step;
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        };

        public Cams(BlockPos pos, BlockState state) {
            super(Clockwork.CAMS_ENTITY.get(), pos, state);
        }

        public static int bit(int step, int track) {
            return 1 << (step * TRACKS + track);
        }

        public int pins() {
            return this.pins;
        }

        public int step() {
            return this.step;
        }

        /** The tracks with a pin at a step, as bits. */
        public int tracks(int step) {
            return this.pins >>> (step * TRACKS) & 15;
        }

        public void setPins(int pins) {
            this.pins = pins;
            this.sync();
        }

        @Override
        public void pulse() {
            this.step = (this.step + 1) % STEPS;
            this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, this.step);
            this.setChanged();
            int now = this.tracks(this.step);
            if (now != 0) {
                this.level.playSound(null, this.worldPosition, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.3F, 1.5F);
            }
            this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            for (int track = 0; track < TRACKS; track++) {
                if ((now & 1 << track) != 0) {
                    for (Direction side : Direction.values()) {
                        if (this.level.getBlockEntity(this.worldPosition.relative(side)) instanceof Cammed moved) {
                            moved.cam(track);
                        }
                    }
                }
            }
        }

        /** Whether a cylinder stands beside {@code pos}. */
        public static boolean beside(Level level, BlockPos pos) {
            for (Direction side : Direction.values()) {
                if (level.getBlockState(pos.relative(side)).getBlock() instanceof CamBlock) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean triggerEvent(int id, int data) {
            if (id == 1) {
                this.step = data;
                this.stepAt = this.level.getGameTime();
                return true;
            }
            return super.triggerEvent(id, data);
        }

        @Override
        public Component getDisplayName() {
            return this.getBlockState().getBlock().getName();
        }

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            return new CamMenu(id, this.data, ContainerLevelAccess.create(this.level, this.worldPosition));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Pins", this.pins);
            tag.putInt("Step", this.step);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            if (tag.contains("Pins")) {
                this.pins = tag.getInt("Pins");
                this.step = tag.getInt("Step") & 7;
            }
        }
    }

    /** The cylinder's screen has no places for items: only pins, put in and taken out with a click ({@link #clickMenuButton}). */
    public static class CamMenu extends AbstractContainerMenu {

        public static final int CLEAR = 32;
        private final ContainerData data;
        private final ContainerLevelAccess access;

        public CamMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
            this(id, new SimpleContainerData(3), ContainerLevelAccess.NULL);
        }

        public CamMenu(int id, ContainerData data, ContainerLevelAccess access) {
            super(Clockwork.CAM_MENU.get(), id);
            this.data = data;
            this.access = access;
            this.addDataSlots(data);
        }

        public int pins() {
            return this.data.get(0) & 0xFFFF | this.data.get(1) << 16;
        }

        public int step() {
            return this.data.get(2);
        }

        @Override
        public boolean clickMenuButton(Player player, int button) {
            if (button < 0 || button > CLEAR) {
                return false;
            }
            this.access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof Cams cams) {
                    cams.setPins(button == CLEAR ? 0 : cams.pins() ^ 1 << button);
                    level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, 1.6F);
                }
            });
            return true;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return this.access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof CamBlock && player.canInteractWithBlock(pos, 4.0D), true);
        }
    }

    // --- the end bell

    /** Hung on a stand or a machine: a redstone signal (and a ring) while the drum there is down to its last turns. */
    public static class BellBlock extends Block {

        /** Toward what it watches. */
        public static final DirectionProperty FACING = BlockStateProperties.FACING;
        public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

        public BellBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(POWERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, POWERED);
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
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return Block.box(3, 3, 3, 13, 13, 13);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!old.is(this)) {
                level.scheduleTick(pos, this, 4);
            }
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            level.scheduleTick(pos, this, 4);
            boolean low = level.getBlockEntity(pos.relative(state.getValue(FACING))) instanceof DrumHolder holder && holder.low();
            if (low != state.getValue(POWERED)) {
                level.setBlock(pos, state.setValue(POWERED, low), Block.UPDATE_ALL);
                if (low) {
                    level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2F, 1.2F);
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
        }

        @Override
        public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            lines.add(Component.translatable(this.getDescriptionId() + ".hint").withStyle(net.minecraft.ChatFormatting.GRAY));
        }

        @Override
        protected boolean isSignalSource(BlockState state) {
            return true;
        }

        @Override
        protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
            return state.getValue(POWERED) ? 15 : 0;
        }
    }
}
