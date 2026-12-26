package com.marco.otherside.clockwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.items.IItemHandler;

/** 1.94.0: where turning is kept: the drum stand and the counterweight. Both are wound at their back and drive at their front. */
public final class Stores {

    /** The most that goes into one a tick. */
    private static final float GULP = 8.0F;

    private Stores() {
    }

    // --- the drum stand

    public static class StandBlock extends KineticBlock {

        public StandBlock(Properties properties) {
            super(properties, Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(2, 4, 2, 14, 14, 14)), Stand::new);
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis() == state.getValue(FACING).getAxis();
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.getItem() instanceof DrumItem && level.getBlockEntity(pos) instanceof Stand stand) {
                if (!level.isClientSide) {
                    ItemStack old = stand.drum();
                    stand.setDrum(stack.copyWithCount(1));
                    stack.consume(1, player);
                    player.getInventory().placeItemBackInInventory(old);
                    level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 0.8F);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Stand stand) {
                if (stand.drum().isEmpty()) {
                    tell(player, "stand.empty");
                } else if (player.isShiftKeyDown()) {
                    player.getInventory().placeItemBackInInventory(stand.drum());
                    stand.setDrum(ItemStack.EMPTY);
                    level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F);
                } else {
                    stand.say(player);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof Stand stand ? signal(DrumItem.part(stand.drum())) : 0;
        }
    }

    static int signal(float part) {
        return part <= 0.0F ? 0 : 1 + (int) (part * 14.0F);
    }

    public static class Stand extends KineticBlockEntity implements ClockNet.Source, DrumHolder {

        private ItemStack drum = ItemStack.EMPTY;
        private int shown = -1;

        public Stand(BlockPos pos, BlockState state) {
            super(Clockwork.STAND_ENTITY.get(), pos, state);
        }

        private Direction front() {
            return this.getBlockState().getValue(KineticBlock.FACING);
        }

        void say(Player player) {
            SpringTier tier = ((DrumItem) this.drum.getItem()).tier;
            float reaches = ClockNet.torque(this.level, this.worldPosition, this.front().getOpposite());
            String turns = DrumItem.number(DrumItem.energy(this.drum) / tier.torque());
            KineticBlock.tell(player, reaches > 0.0F && reaches < tier.torque() - 1.0E-3F && !this.done() ? "stand.weak" : "stand", turns, DrumItem.number(tier.turns()),
                    DrumItem.number(tier.torque()), DrumItem.number(reaches));
        }

        @Override
        public ItemStack drum() {
            return this.drum;
        }

        @Override
        public boolean done() {
            return DrumItem.full(this.drum);
        }

        @Override
        public void setDrum(ItemStack drum) {
            this.drum = drum;
            this.show(true);
        }

        /** Tells the players and the comparators, when there is something to see. */
        private void show(boolean always) {
            int now = signal(DrumItem.part(this.drum));
            if (always || now != this.shown) {
                this.shown = now;
                this.sync();
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
        }

        @Override
        protected void serverTick() {
            if (this.drum.getItem() instanceof DrumItem item && DrumItem.space(this.drum) > 0.0F) {
                float got = ClockNet.draw(this.level, this.worldPosition, Math.min(GULP, DrumItem.space(this.drum)), item.tier.torque(), this.front().getOpposite());
                if (got > 0.0F) {
                    DrumItem.set(this.drum, DrumItem.energy(this.drum) + got);
                    this.turn(4.0F);
                    this.setChanged();
                    this.show(this.done());
                }
            }
        }

        @Override
        public boolean gives(Direction side) {
            return side == this.front();
        }

        @Override
        public float torque() {
            return this.drum.getItem() instanceof DrumItem item ? item.tier.torque() : 0.0F;
        }

        @Override
        public float left() {
            return DrumItem.energy(this.drum);
        }

        @Override
        public float take(float energy) {
            float took = Math.min(this.left(), Math.max(0.0F, energy));
            if (took > 0.0F) {
                DrumItem.set(this.drum, this.left() - took);
                this.turn(this.pace());
                this.setChanged();
                this.show(false);
            }
            return took;
        }

        @Override
        public float pace() {
            return 7.0F;
        }

        /** Empty drums in, full ones out (hoppers, belts, arms). */
        public IItemHandler handler() {
            return new DrumSlot(this, () -> DrumItem.full(this.drum), stack -> !DrumItem.full(stack));
        }

        @Override
        public void dropContents() {
            Block.popResource(this.level, this.worldPosition, this.drum);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Drum", this.drum.saveOptional(registries));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.drum = ItemStack.parseOptional(registries, tag.getCompound("Drum"));
        }
    }

    /** A holder's one place, as other blocks see it. */
    public record DrumSlot(DrumHolder holder, java.util.function.BooleanSupplier out, java.util.function.Predicate<ItemStack> in) implements IItemHandler {

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.holder.drum();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!this.isItemValid(slot, stack) || !this.holder.drum().isEmpty()) {
                return stack;
            }
            if (!simulate) {
                this.holder.setDrum(stack.copyWithCount(1));
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount < 1 || this.holder.drum().isEmpty() || !this.out.getAsBoolean()) {
                return ItemStack.EMPTY;
            }
            ItemStack drum = this.holder.drum().copy();
            if (!simulate) {
                this.holder.setDrum(ItemStack.EMPTY);
            }
            return drum;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof DrumItem && this.in.test(stack);
        }
    }

    // --- the counterweight

    public static class WeightBlock extends KineticBlock {

        public WeightBlock(Properties properties) {
            super(properties, Block.box(0, 4, 0, 16, 16, 16), Weight::new);
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis() == state.getValue(FACING).getAxis();
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (Weight.each(stack) > 0.0F && level.getBlockEntity(pos) instanceof Weight weight) {
                if (!level.isClientSide) {
                    if (weight.add(stack)) {
                        stack.consume(1, player);
                        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 0.6F);
                    }
                    weight.say(player);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Weight weight) {
                if (player.isShiftKeyDown() && !weight.blocks.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(weight.blocks.split(1));
                    weight.clamp();
                    weight.sync();
                }
                weight.say(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof Weight weight && weight.most() > 0.0F ? signal(weight.energy / weight.most()) : 0;
        }
    }

    /** A load of stone or iron on a rope. Wound, it rises; coming down it gives back weight x height. */
    public static class Weight extends KineticBlockEntity implements ClockNet.Source {

        public static final int MOST = 8;
        private ItemStack blocks = ItemStack.EMPTY;
        private float energy;
        private int drop;
        private int shown = -1;

        public Weight(BlockPos pos, BlockState state) {
            super(Clockwork.WEIGHT_ENTITY.get(), pos, state);
        }

        /** What one block weighs (0: it is no load). */
        static float each(ItemStack stack) {
            if (stack.is(net.minecraft.world.item.Items.IRON_BLOCK)) {
                return (float) ClockConfig.of(ClockConfig.WEIGHT_IRON);
            }
            return stack.is(net.neoforged.neoforge.common.Tags.Items.STONES) || stack.is(net.neoforged.neoforge.common.Tags.Items.COBBLESTONES)
                    ? (float) ClockConfig.of(ClockConfig.WEIGHT_STONE) : 0.0F;
        }

        public boolean add(ItemStack stack) {
            if (each(stack) <= 0.0F || this.blocks.getCount() >= MOST || !this.blocks.isEmpty() && !ItemStack.isSameItemSameComponents(this.blocks, stack)) {
                return false;
            }
            this.blocks = stack.copyWithCount(this.blocks.getCount() + 1);
            this.measure();
            this.sync();
            return true;
        }

        void say(Player player) {
            if (this.blocks.isEmpty()) {
                KineticBlock.tell(player, "weight.empty", MOST);
            } else if (this.drop < 1) {
                KineticBlock.tell(player, "weight.no_room");
            } else {
                KineticBlock.tell(player, "weight", DrumItem.number(this.energy), DrumItem.number(this.most()), DrumItem.number(this.torque()), this.drop);
            }
        }

        public ItemStack blocks() {
            return this.blocks;
        }

        /** How far it may hang (blocks). */
        public int drop() {
            return this.drop;
        }

        /** How far up it is (0..1). */
        public float height() {
            return this.most() <= 0.0F ? 0.0F : this.energy / this.most();
        }

        private float load() {
            return each(this.blocks) * this.blocks.getCount();
        }

        public float most() {
            return this.load() * this.drop;
        }

        private void clamp() {
            this.energy = Math.min(this.energy, this.most());
        }

        /** The free height under it. */
        void measure() {
            int far = 0;
            int longest = ClockConfig.of(ClockConfig.WEIGHT_DROP);
            BlockPos.MutableBlockPos at = this.worldPosition.mutable();
            while (far < longest) {
                at.move(Direction.DOWN);
                if (at.getY() < this.level.getMinBuildHeight() || !this.level.getBlockState(at).getCollisionShape(this.level, at).isEmpty()) {
                    break;
                }
                far++;
            }
            if (far != this.drop) {
                this.drop = far;
                this.clamp();
                this.sync();
            }
        }

        private void show() {
            this.setChanged();
            int now = Math.round(this.height() * 64.0F);
            if (now != this.shown) {
                this.shown = now;
                this.sync();
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
        }

        @Override
        protected void serverTick() {
            if (this.level.getGameTime() % 20L == 0L) {
                this.measure();
            }
            float space = this.most() - this.energy;
            if (space > 0.001F) {
                float got = ClockNet.draw(this.level, this.worldPosition, Math.min(GULP, space), this.torque(), this.getBlockState().getValue(KineticBlock.FACING).getOpposite());
                if (got > 0.0F) {
                    this.energy += got;
                    this.turn(4.0F);
                    this.show();
                }
            }
        }

        @Override
        public boolean gives(Direction side) {
            return side == this.getBlockState().getValue(KineticBlock.FACING);
        }

        /** By how heavy it is: 1, 2, 4 or 8 (eight iron blocks). */
        @Override
        public float torque() {
            float load = this.load() / 32.0F;
            return load >= 8.0F ? 8.0F : load >= 4.0F ? 4.0F : load >= 2.0F ? 2.0F : 1.0F;
        }

        @Override
        public float left() {
            return this.energy;
        }

        @Override
        public float take(float want) {
            float took = Math.min(this.energy, Math.max(0.0F, want));
            if (took > 0.0F) {
                this.energy -= took;
                this.turn(-this.pace());
                this.show();
            }
            return took;
        }

        @Override
        public float pace() {
            return 5.0F;
        }

        @Override
        public void dropContents() {
            Block.popResource(this.level, this.worldPosition, this.blocks);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Blocks", this.blocks.saveOptional(registries));
            tag.putFloat("Energy", this.energy);
            tag.putInt("Drop", this.drop);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.blocks = ItemStack.parseOptional(registries, tag.getCompound("Blocks"));
            this.energy = tag.getFloat("Energy");
            this.drop = tag.getInt("Drop");
        }
    }
}
