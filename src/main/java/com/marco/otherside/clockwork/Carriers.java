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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** 1.94.0: what carries drums and goods about: the belt and the mechanical arm. */
public final class Carriers {

    private Carriers() {
    }

    // --- the belt

    /** Carries what lies on it the way its front looks: out of the container behind it, into the one ahead. */
    public static class BeltBlock extends KineticBlock {

        public BeltBlock(Properties properties) {
            super(properties, Block.box(0, 0, 0, 16, 4, 16), Belt::new);
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return false;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (entity instanceof ItemEntity item) {
                if (!level.isClientSide && item.isAlive() && level.getBlockEntity(pos) instanceof Belt belt && belt.stack.isEmpty() && item.onGround()) {
                    belt.put(item.getItem().copy(), 0.5F);
                    item.discard();
                }
                return;
            }
            if (entity.onGround() && !entity.isShiftKeyDown()) {
                Direction way = state.getValue(FACING);
                Vec3 v = entity.getDeltaMovement();
                entity.setDeltaMovement(v.x + way.getStepX() * 0.045D, v.y, v.z + way.getStepZ() * 0.045D);
            }
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.getBlockEntity(pos) instanceof Belt belt && belt.stack.isEmpty() && !(stack.getItem() instanceof net.minecraft.world.item.BlockItem)) {
                if (!level.isClientSide) {
                    belt.put(stack.copy(), 0.3F);
                    player.setItemInHand(hand, ItemStack.EMPTY);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.getBlockEntity(pos) instanceof Belt belt && !belt.stack.isEmpty()) {
                if (!level.isClientSide) {
                    player.getInventory().placeItemBackInInventory(belt.stack);
                    belt.put(ItemStack.EMPTY, 0.0F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }

    public static class Belt extends KineticBlockEntity {

        /** Part of a block a tick. */
        public static final float SPEED = 0.0625F;
        /** The most it takes out of a container at once. */
        public static final int GRAB = 8;
        private ItemStack stack = ItemStack.EMPTY;
        private float along;

        public Belt(BlockPos pos, BlockState state) {
            super(Clockwork.BELT_ENTITY.get(), pos, state);
        }

        public ItemStack stack() {
            return this.stack;
        }

        /** How far along the block it lies (0..1). */
        public float along(float partial) {
            return Math.min(1.0F, this.along + (this.along < 1.0F ? SPEED * partial : 0.0F));
        }

        public void put(ItemStack stack, float along) {
            this.stack = stack;
            this.along = along;
            this.sync();
        }

        private Direction way() {
            return this.getBlockState().getValue(KineticBlock.FACING);
        }

        @Override
        protected void clientTick() {
            this.along = Math.min(1.0F, this.along + SPEED);
        }

        @Override
        protected void serverTick() {
            if (this.stack.isEmpty()) {
                if ((this.level.getGameTime() + this.worldPosition.asLong()) % 8L == 0L) {
                    this.fetch();
                }
                return;
            }
            this.along = Math.min(1.0F, this.along + SPEED);
            if (this.along >= 1.0F) {
                this.pass();
            }
        }

        private void fetch() {
            Direction way = this.way();
            BlockPos behind = this.worldPosition.relative(way.getOpposite());
            if (this.level.getBlockState(behind).getBlock() instanceof BeltBlock) {
                return; // (belts hand on by themselves)
            }
            IItemHandler from = this.level.getCapability(Capabilities.ItemHandler.BLOCK, behind, way);
            if (from == null) {
                return;
            }
            for (int i = 0; i < from.getSlots(); i++) {
                ItemStack got = from.extractItem(i, GRAB, false);
                if (!got.isEmpty()) {
                    this.put(got, 0.0F);
                    return;
                }
            }
        }

        private void pass() {
            Direction way = this.way();
            BlockPos ahead = this.worldPosition.relative(way);
            if (this.level.getBlockEntity(ahead) instanceof Belt next) {
                if (next.stack.isEmpty() && next.way() != way.getOpposite()) {
                    next.put(this.stack, next.way() == way ? 0.0F : 0.5F);
                    this.put(ItemStack.EMPTY, 0.0F);
                }
                return;
            }
            IItemHandler to = this.level.getCapability(Capabilities.ItemHandler.BLOCK, ahead, way.getOpposite());
            if (to != null) {
                if (this.level.getGameTime() % 4L == 0L) {
                    ItemStack rest = ItemHandlerHelper.insertItemStacked(to, this.stack.copy(), false);
                    if (rest.getCount() != this.stack.getCount()) {
                        this.put(rest, 1.0F);
                    }
                }
                return;
            }
            if (this.level.getBlockState(ahead).getCollisionShape(this.level, ahead).isEmpty()) {
                Vec3 at = Vec3.atBottomCenterOf(this.worldPosition).add(way.getStepX() * 0.62D, 0.3D, way.getStepZ() * 0.62D);
                ItemEntity item = new ItemEntity(this.level, at.x, at.y, at.z, this.stack, way.getStepX() * 0.08D, 0.05D, way.getStepZ() * 0.08D);
                item.setDefaultPickUpDelay();
                this.level.addFreshEntity(item);
                this.put(ItemStack.EMPTY, 0.0F);
            }
        }

        /** Others (hoppers, machines, arms) lay things on it when it is free; they may take them off too. */
        public IItemHandler handler() {
            return new IItemHandler() {
                @Override
                public int getSlots() {
                    return 1;
                }

                @Override
                public ItemStack getStackInSlot(int slot) {
                    return Belt.this.stack;
                }

                @Override
                public ItemStack insertItem(int slot, ItemStack in, boolean simulate) {
                    if (in.isEmpty() || !Belt.this.stack.isEmpty()) {
                        return in;
                    }
                    if (!simulate) {
                        Belt.this.put(in.copy(), 0.3F);
                    }
                    return ItemStack.EMPTY;
                }

                @Override
                public ItemStack extractItem(int slot, int amount, boolean simulate) {
                    if (amount < 1 || Belt.this.stack.isEmpty()) {
                        return ItemStack.EMPTY;
                    }
                    ItemStack out = Belt.this.stack.copyWithCount(Math.min(amount, Belt.this.stack.getCount()));
                    if (!simulate) {
                        Belt.this.put(Belt.this.stack.copyWithCount(Belt.this.stack.getCount() - out.getCount()), Belt.this.along);
                    }
                    return out;
                }

                @Override
                public int getSlotLimit(int slot) {
                    return 64;
                }

                @Override
                public boolean isItemValid(int slot, ItemStack stack) {
                    return true;
                }
            };
        }

        @Override
        public void dropContents() {
            Block.popResource(this.level, this.worldPosition, this.stack);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Item", this.stack.saveOptional(registries));
            tag.putFloat("Along", this.along);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.stack = ItemStack.parseOptional(registries, tag.getCompound("Item"));
            this.along = tag.getFloat("Along");
        }
    }

    // --- the mechanical arm

    /**
     * Moved by the cams beside it: 1 takes, 2 turns right (a quarter), 3 lets go, 4 comes back. It takes from its front (the
     * block next to it, or the one after) and, turned, reaches to the right of it.
     */
    public static class ArmBlock extends KineticBlock {

        public ArmBlock(Properties properties) {
            super(properties, Shapes.or(Block.box(2, 0, 2, 14, 6, 14), Block.box(5, 6, 5, 11, 16, 11)), Arm::new);
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return false;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.getItem() instanceof net.minecraft.world.item.BlockItem && player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof Arm arm)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                arm.only = stack.copyWithCount(1);
                arm.sync();
                tell(player, "arm.only", stack.getHoverName());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Arm arm) {
                if (player.isShiftKeyDown()) {
                    player.getInventory().placeItemBackInInventory(arm.held);
                    arm.held = ItemStack.EMPTY;
                    arm.only = ItemStack.EMPTY;
                    arm.sync();
                }
                tell(player, arm.only.isEmpty() ? "arm.any" : "arm.only", arm.only.getHoverName());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class Arm extends KineticBlockEntity implements Controls.Cammed {

        public static final int GRAB = 16;
        private ItemStack held = ItemStack.EMPTY;
        private ItemStack only = ItemStack.EMPTY;
        private boolean turned;
        /** (The client's: how far round it is, and how far down.) */
        public float yaw;
        public float yawO;
        public long reachAt = -100L;

        public Arm(BlockPos pos, BlockState state) {
            super(Clockwork.ARM_ENTITY.get(), pos, state);
        }

        public ItemStack held() {
            return this.held;
        }

        public boolean turned() {
            return this.turned;
        }

        public void only(ItemStack item) {
            this.only = item;
        }

        private Direction way() {
            Direction front = this.getBlockState().getValue(KineticBlock.FACING);
            return this.turned ? front.getClockWise() : front;
        }

        @Override
        public void cam(int track) {
            switch (track) {
                case 0 -> this.pick();
                case 1 -> this.swing(true);
                case 2 -> this.drop();
                case 3 -> this.swing(false);
                default -> {
                }
            }
        }

        private void swing(boolean turned) {
            if (this.turned != turned) {
                this.turned = turned;
                this.level.playSound(null, this.worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.15F, 1.7F);
                this.sync();
            }
        }

        private void reach() {
            this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, 0);
        }

        /** What it reaches that way: the first of the two blocks there that holds things. */
        @Nullable
        private BlockPos container() {
            for (int far = 1; far <= 2; far++) {
                BlockPos at = this.worldPosition.relative(this.way(), far);
                if (this.level.getBlockEntity(at) instanceof DrumHolder || this.level.getCapability(Capabilities.ItemHandler.BLOCK, at, this.way().getOpposite()) != null) {
                    return at;
                }
            }
            return null;
        }

        /** Told a drum, it takes only drums as wound as that one: spent ones for a spent one, others for any other. */
        private boolean wants(ItemStack stack) {
            if (stack.isEmpty() || !this.only.isEmpty() && !stack.is(this.only.getItem())) {
                return false;
            }
            return !(this.only.getItem() instanceof DrumItem) || spent(stack) == spent(this.only);
        }

        private static boolean spent(ItemStack drum) {
            return DrumItem.part(drum) <= ClockConfig.of(ClockConfig.BELL_AT) + 1.0E-4F;
        }

        private void pick() {
            this.reach();
            if (!this.held.isEmpty()) {
                return;
            }
            BlockPos at = this.container();
            if (at == null) {
                for (ItemEntity item : this.level.getEntitiesOfClass(ItemEntity.class, new AABB(this.worldPosition.relative(this.way())))) {
                    if (item.isAlive() && this.wants(item.getItem())) {
                        this.held = item.getItem().split(GRAB);
                        if (item.getItem().isEmpty()) {
                            item.discard();
                        }
                        break;
                    }
                }
            } else {
                IItemHandler from = this.level.getCapability(Capabilities.ItemHandler.BLOCK, at, this.way().getOpposite());
                for (int i = 0; from != null && i < from.getSlots() && this.held.isEmpty(); i++) {
                    if (this.wants(from.extractItem(i, GRAB, true))) {
                        this.held = from.extractItem(i, GRAB, false);
                    }
                }
                if (this.held.isEmpty() && this.level.getBlockEntity(at) instanceof DrumHolder holder && holder.done() && this.wants(holder.drum())) {
                    this.held = holder.drum();
                    holder.setDrum(ItemStack.EMPTY);
                }
            }
            if (!this.held.isEmpty()) {
                this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5F, 1.1F);
                this.sync();
            }
        }

        private void drop() {
            this.reach();
            if (this.held.isEmpty()) {
                return;
            }
            BlockPos at = this.container();
            int before = this.held.getCount();
            if (at == null) {
                BlockPos next = this.worldPosition.relative(this.way());
                if (this.level.getBlockState(next).getCollisionShape(this.level, next).isEmpty()) {
                    ItemEntity item = new ItemEntity(this.level, next.getX() + 0.5D, next.getY() + 0.3D, next.getZ() + 0.5D, this.held, 0.0D, 0.0D, 0.0D);
                    item.setDefaultPickUpDelay();
                    this.level.addFreshEntity(item);
                    this.held = ItemStack.EMPTY;
                }
            } else if (this.held.getItem() instanceof DrumItem && this.level.getBlockEntity(at) instanceof DrumHolder holder) {
                // a drum for a drum: the one that is done comes back in its hand
                ItemStack old = holder.trade(this.held);
                if (old != null) {
                    this.held = old;
                    before = -1;
                }
            } else {
                IItemHandler to = this.level.getCapability(Capabilities.ItemHandler.BLOCK, at, this.way().getOpposite());
                if (to != null) {
                    this.held = ItemHandlerHelper.insertItemStacked(to, this.held.copy(), false);
                }
            }
            if (this.held.getCount() != before) {
                this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.5F, 0.9F);
                this.sync();
            }
        }

        @Override
        protected void clientTick() {
            this.yawO = this.yaw;
            this.yaw += ((this.turned ? 90.0F : 0.0F) - this.yaw) * 0.28F;
        }

        @Override
        public boolean triggerEvent(int id, int data) {
            if (id == 1) {
                this.reachAt = this.level.getGameTime();
                return true;
            }
            return super.triggerEvent(id, data);
        }

        @Override
        public void dropContents() {
            Block.popResource(this.level, this.worldPosition, this.held);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Held", this.held.saveOptional(registries));
            tag.put("Only", this.only.saveOptional(registries));
            tag.putBoolean("Turned", this.turned);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.held = ItemStack.parseOptional(registries, tag.getCompound("Held"));
            this.only = ItemStack.parseOptional(registries, tag.getCompound("Only"));
            this.turned = tag.getBoolean("Turned");
        }
    }
}
