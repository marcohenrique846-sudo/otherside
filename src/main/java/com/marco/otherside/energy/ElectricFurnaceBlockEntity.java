package com.marco.otherside.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * The Electric Furnace's insides: input and output, the <b>heater</b> slot and three <b>chip</b> slots, and an energy
 * store of {@link #CAPACITY} filled by the network ({@link EnergyNetwork.Consumer}).
 * <p>
 * It must be fitted with a heating element ({@link HeaterItem}) to work; the element's tier sets how fast it smelts
 * ({@link #SPEED} times {@link #COOK_TICKS}-tick work per item), the energy it spends ({@link #ENERGY} a tick) and the
 * heat it makes ({@link #HEAT} a tick). Chips change that ({@link FurnaceChipItem}: faster, cooler, thriftier); the
 * Creative Chip smelts at once, free and cold. Without enough energy it stops, keeping its progress. The experience is
 * kept and given out when the output is taken.
 * <p>
 * <b>Heat:</b> standing idle it cools ({@link #IDLE_COOLING}), and each Furnace Cooler on top of it or beside it draws
 * off {@link #COOLING} more. At {@link #MAX_HEAT} it breaks: it bursts apart in smoke and flame, dropping what was in
 * it but not itself. Past {@link #WARNING} it smokes and sizzles.
 * <p>
 * Its finished output is pushed into Item Cables beside it; hoppers and cables put items into its input and take from
 * its output ({@link #handler}).
 */
public class ElectricFurnaceBlockEntity extends BlockEntity implements MenuProvider, EnergyNetwork.Consumer {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int HEATER = 2;
    public static final int CHIP = 3;
    public static final int CHIPS = 3;
    public static final int SLOTS = CHIP + CHIPS;
    public static final int CAPACITY = 4000;
    /** Work an item takes (100 ticks with the first element). */
    public static final int COOK_TICKS = 100;
    /** By heater tier (0: none): work a tick, energy a tick, heat a tick. */
    public static final int[] SPEED = {0, 1, 2, 4};
    public static final int[] ENERGY = {0, 4, 8, 16};
    public static final int[] HEAT = {0, 2, 4, 8};
    /** Kept for older code: the first element's energy a tick. */
    public static final int USE_PER_TICK = ENERGY[1];
    public static final int MAX_HEAT = 1200;
    public static final int WARNING = 900;
    public static final int IDLE_COOLING = 1;
    public static final int COOLING = 2;
    public static final int DATA_ENERGY = 0;
    public static final int DATA_PROGRESS = 1;
    public static final int DATA_HEAT = 2;
    public static final int DATA_COOLERS = 3;
    public static final int DATA_TIER = 4;
    /** Synced: the work, energy and heat a tick with the chips, x100. */
    public static final int DATA_SPEED = 5;
    public static final int DATA_USE = 6;
    public static final int DATA_HEATING = 7;
    public static final int DATA_COUNT = 8;
    /** Where coolers count: on top and the four sides. */
    private static final Direction[] COOLER_SIDES = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return fits(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= HEATER ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            ElectricFurnaceBlockEntity.this.setChanged();
        }

        @Override
        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
            super.deserializeNBT(provider, tag);
            if (this.stacks.size() != SLOTS) {
                // saved before the heater and chip slots
                NonNullList<ItemStack> resized = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
                for (int i = 0; i < Math.min(SLOTS, this.stacks.size()); i++) {
                    resized.set(i, this.stacks.get(i));
                }
                this.stacks = resized;
            }
        }
    };
    private int energy;
    private float progress;
    private float experience;
    private float heat;
    private int coolers;
    private Stats stats = Stats.NONE;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ElectricFurnaceBlockEntity f = ElectricFurnaceBlockEntity.this;
            return switch (index) {
                case DATA_ENERGY -> f.energy;
                case DATA_PROGRESS -> Math.round(f.progress);
                case DATA_HEAT -> Math.round(f.heat);
                case DATA_COOLERS -> f.coolers;
                case DATA_TIER -> f.stats.tier;
                case DATA_SPEED -> Math.round(f.stats.speed * 100.0F);
                case DATA_USE -> Math.round(f.stats.energy * 100.0F);
                case DATA_HEATING -> Math.round(f.stats.heat * 100.0F);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    /** What the furnace does a tick with its heater and chips. */
    public record Stats(int tier, float speed, float energy, float heat, boolean creative) {
        static final Stats NONE = new Stats(0, 0.0F, 0.0F, 0.0F, false);
    }

    public ElectricFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(Energy.ELECTRIC_FURNACE.get(), pos, state);
    }

    /** What may go in slot {@code slot}. */
    public static boolean fits(int slot, ItemStack stack) {
        if (slot == INPUT) {
            return !(stack.getItem() instanceof HeaterItem) && !(stack.getItem() instanceof FurnaceChipItem);
        }
        if (slot == HEATER) {
            return stack.getItem() instanceof HeaterItem;
        }
        return slot >= CHIP && (stack.getItem() instanceof FurnaceChipItem || stack.getItem() instanceof ChipItem chip && chip.creative);
    }

    /** The heater's tier and the chips' effects, from what is in the slots. */
    public Stats computeStats() {
        int tier = this.items.getStackInSlot(HEATER).getItem() instanceof HeaterItem heater ? heater.tier : 0;
        float speed = SPEED[tier];
        float energy = ENERGY[tier];
        float heat = HEAT[tier];
        boolean creative = false;
        for (int i = CHIP; i < CHIP + CHIPS; i++) {
            ItemStack chip = this.items.getStackInSlot(i);
            if (chip.getItem() instanceof FurnaceChipItem furnaceChip) {
                switch (furnaceChip.kind) {
                    case SPEED -> {
                        speed *= 1.5F;
                        energy *= 1.25F;
                    }
                    case THERMAL -> heat *= 0.7F;
                    case ECONOMY -> energy *= 0.75F;
                }
            } else if (chip.getItem() instanceof ChipItem c && c.creative) {
                creative = true;
            }
        }
        return new Stats(tier, speed, energy, heat, creative);
    }

    public ItemStackHandler items() {
        return this.items;
    }

    public int energy() {
        return this.energy;
    }

    public int progress() {
        return Math.round(this.progress);
    }

    public int heat() {
        return Math.round(this.heat);
    }

    /** For tests: sets the heat. */
    public void setHeat(int heat) {
        this.heat = heat;
    }

    /** Furnace Coolers on top of or beside the furnace at {@code pos}. */
    public static int coolersAround(Level level, BlockPos pos) {
        int count = 0;
        for (Direction side : COOLER_SIDES) {
            if (level.getBlockState(pos.relative(side)).getBlock() instanceof FurnaceCoolerBlock) {
                count++;
            }
        }
        return count;
    }

    @Override
    public int energySpace() {
        return CAPACITY - this.energy;
    }

    @Override
    public void receiveEnergy(int amount) {
        this.energy = Math.min(CAPACITY, this.energy + Math.max(0, amount));
        this.setChanged();
    }

    private Optional<RecipeHolder<SmeltingRecipe>> recipe(Level level) {
        ItemStack input = this.items.getStackInSlot(INPUT);
        if (input.isEmpty()) {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level);
    }

    /** What smelting the input would give, if it fits in the output (empty: nothing to do). */
    private ItemStack result(Level level, Optional<RecipeHolder<SmeltingRecipe>> recipe) {
        if (recipe.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = recipe.get().value().assemble(new SingleRecipeInput(this.items.getStackInSlot(INPUT)), level.registryAccess());
        ItemStack output = this.items.getStackInSlot(OUTPUT);
        if (result.isEmpty() || !output.isEmpty() && (!ItemStack.isSameItemSameComponents(output, result)
                || output.getCount() + result.getCount() > output.getMaxStackSize())) {
            return ItemStack.EMPTY;
        }
        return result;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElectricFurnaceBlockEntity furnace) {
        Stats stats = furnace.computeStats();
        furnace.stats = stats;
        Optional<RecipeHolder<SmeltingRecipe>> recipe = furnace.recipe(level);
        ItemStack result = furnace.result(level, recipe);
        boolean cooking = false;
        int use = (int) Math.ceil(stats.energy);
        if (result.isEmpty() || stats.tier == 0 && !stats.creative) {
            furnace.progress = 0.0F;
        } else if (stats.creative || furnace.energy >= use) {
            if (!stats.creative) {
                furnace.energy -= use;
            }
            furnace.progress = stats.creative ? COOK_TICKS : furnace.progress + stats.speed;
            cooking = true;
            if (furnace.progress >= COOK_TICKS) {
                furnace.progress = 0.0F;
                furnace.items.getStackInSlot(INPUT).shrink(1);
                ItemStack output = furnace.items.getStackInSlot(OUTPUT);
                if (output.isEmpty()) {
                    furnace.items.setStackInSlot(OUTPUT, result.copy());
                } else {
                    output.grow(result.getCount());
                }
                furnace.experience += recipe.get().value().getExperience();
            }
            furnace.setChanged();
        }
        // heat: up while smelting (by the element), down while idle and for each cooler
        furnace.coolers = coolersAround(level, pos);
        float before = furnace.heat;
        float gain = cooking && !stats.creative ? stats.heat : -IDLE_COOLING;
        furnace.heat = Math.max(0.0F, furnace.heat + gain - furnace.coolers * COOLING);
        if (furnace.heat != before) {
            furnace.setChanged();
        }
        if (furnace.heat >= MAX_HEAT) {
            furnace.breakDown(level, pos);
            return;
        }
        if (furnace.heat > WARNING && level.getGameTime() % 10 == 0 && level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, 3, 0.25D, 0.05D, 0.25D, 0.01D);
            server.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 1, 0.2D, 0.0D, 0.2D, 0.0D);
            if (level.getGameTime() % 40 == 0) {
                level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 0.8F);
            }
        }
        if (level.getGameTime() % 10 == 0) {
            furnace.updateCoolers(level, pos, cooking || furnace.heat > 0.0F);
            furnace.pushOutput(level, pos);
        }
        BlockState shown = state.setValue(ElectricFurnaceBlock.LIT, cooking).setValue(ElectricFurnaceBlock.TIER, stats.tier);
        if (shown != state) {
            level.setBlock(pos, shown, 3);
        }
    }

    /** The coolers around spin and steam while there is heat to draw off. */
    private void updateCoolers(Level level, BlockPos pos, boolean active) {
        for (Direction side : COOLER_SIDES) {
            BlockPos at = pos.relative(side);
            BlockState cooler = level.getBlockState(at);
            if (cooler.getBlock() instanceof FurnaceCoolerBlock && cooler.getValue(FurnaceCoolerBlock.ACTIVE) != active) {
                level.setBlock(at, cooler.setValue(FurnaceCoolerBlock.ACTIVE, active), 3);
            }
        }
    }

    /** The finished output goes on into an Item Cable beside the furnace. */
    private void pushOutput(Level level, BlockPos pos) {
        ItemStack output = this.items.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            return;
        }
        for (Direction side : Direction.values()) {
            if (level.getBlockEntity(pos.relative(side)) instanceof ItemCableBlockEntity cable
                    && ItemCableBlockEntity.route(level, pos.relative(side), output, pos) != null) {
                ItemStack left = cable.accept(output.copy(), side.getOpposite(), pos, false);
                if (left.isEmpty()) {
                    this.items.setStackInSlot(OUTPUT, ItemStack.EMPTY);
                    return;
                }
            }
        }
    }

    /** Too hot: it bursts apart (what was in it drops; the furnace itself is lost). */
    private void breakDown(Level level, BlockPos pos) {
        this.dropContents(level, pos);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 3, 0.3D, 0.3D, 0.3D, 0.0D);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D, 30, 0.4D, 0.4D, 0.4D, 0.05D);
            server.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 20, 0.4D, 0.4D, 0.4D, 0.08D);
        }
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8F, 1.3F);
        level.playSound(null, pos, SoundEvents.ANVIL_BREAK, SoundSource.BLOCKS, 0.8F, 0.8F);
        this.updateCoolers(level, pos, false);
        level.removeBlock(pos, false);
    }

    /**
     * The furnace as a container for hoppers and cables: items go into its input (only what it can smelt), come out
     * of its output.
     */
    public IItemHandler handler() {
        ElectricFurnaceBlockEntity furnace = this;
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 2;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return furnace.items.getStackInSlot(slot);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot != INPUT || furnace.level == null
                        || furnace.level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), furnace.level).isEmpty()) {
                    return stack;
                }
                return furnace.items.insertItem(INPUT, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == OUTPUT ? furnace.items.extractItem(OUTPUT, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == INPUT;
            }
        };
    }

    /** The output was taken: the experience gathered goes to {@code player}. */
    public void awardExperience(Player player) {
        if (this.experience <= 0.0F || !(this.level instanceof ServerLevel server)) {
            return;
        }
        int whole = (int) this.experience;
        float rest = this.experience - whole;
        if (rest > 0.0F && server.random.nextFloat() < rest) {
            whole++;
        }
        this.experience = 0.0F;
        if (whole > 0) {
            ExperienceOrb.award(server, Vec3.atCenterOf(this.worldPosition).add(0.0D, 0.5D, 0.0D), whole);
        }
        this.setChanged();
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < this.items.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.items.getStackInSlot(i));
            this.items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.items.serializeNBT(registries));
        tag.putInt("Energy", this.energy);
        tag.putFloat("Progress", this.progress);
        tag.putFloat("Experience", this.experience);
        tag.putFloat("Heat", this.heat);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.deserializeNBT(registries, tag.getCompound("Items"));
        this.energy = tag.getInt("Energy");
        this.progress = tag.getFloat("Progress");
        this.experience = tag.getFloat("Experience");
        this.heat = tag.getFloat("Heat");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.otherside.electric_furnace");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ElectricFurnaceMenu(id, inventory, this.items, this.data, ContainerLevelAccess.create(this.level, this.worldPosition), this);
    }
}
