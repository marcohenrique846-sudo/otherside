package com.marco.otherside.bench;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 1.102.0: what lies in one of the Soul Bench's four slots; the north-west one knows too what they all make together. */
public class SoulBenchBlockEntity extends BlockEntity {

    private ItemStack item = ItemStack.EMPTY;
    /** (The north-west one's.) What stands over the circle, to be taken. */
    private ItemStack result = ItemStack.EMPTY;
    /** (Only the client's, for the renderer.) When something was last laid here; when what they make last appeared, and was last taken. */
    public long laidAt = Long.MIN_VALUE / 2;
    public long madeAt = Long.MIN_VALUE / 2;
    public long takenAt = Long.MIN_VALUE / 2;

    public SoulBenchBlockEntity(BlockPos pos, BlockState state) {
        super(SoulBench.ENTITY.get(), pos, state);
    }

    public ItemStack item() {
        return this.item;
    }

    public ItemStack result() {
        return this.result;
    }

    /**
     * The block as it is in the world. (The one this keeps is out of date on the block that completes a bench: the four are turned into one
     * while it is still being set, and the game then hands it the state it was set with.)
     */
    private BlockState state() {
        BlockState there = this.level == null ? this.getBlockState() : this.level.getBlockState(this.worldPosition);
        return there.is(SoulBench.BLOCK.get()) ? there : this.getBlockState();
    }

    /** Whether this is the one that keeps the result. */
    public boolean isMaster() {
        BlockState state = this.state();
        return state.getValue(SoulBenchBlock.FORMED) && state.getValue(SoulBenchBlock.FACING) == net.minecraft.core.Direction.NORTH;
    }

    public void clear() {
        this.item = ItemStack.EMPTY;
        this.result = ItemStack.EMPTY;
        this.changed();
    }

    private void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the hand

    /** Lays what is in the hand in this slot: with what is there already, or in its place. */
    public void lay(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (this.item.isEmpty()) {
            this.item = held.copy();
            if (!player.hasInfiniteMaterials()) {
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
        } else if (ItemStack.isSameItemSameComponents(this.item, held)) {
            int more = Math.min(held.getCount(), this.item.getMaxStackSize() - this.item.getCount());
            if (more <= 0) {
                return;
            }
            this.item.grow(more);
            held.consume(more, player);
        } else {
            ItemStack there = this.item;
            this.item = held.copy();
            if (player.hasInfiniteMaterials()) {
                player.getInventory().placeItemBackInInventory(there);
            } else {
                player.setItemInHand(hand, there);
            }
        }
        this.sound(SoundEvents.ITEM_FRAME_ADD_ITEM, 0.9F);
        this.changed();
        this.reckon(true);
    }

    /** Takes what is in this slot back. */
    public void pick(Player player) {
        if (this.item.isEmpty()) {
            return;
        }
        player.getInventory().placeItemBackInInventory(this.item);
        this.item = ItemStack.EMPTY;
        this.sound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.9F);
        this.changed();
        this.reckon(false);
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, 1.0F, pitch);
    }

    // ------------------------------------------------------------------------------------------------------------------ what they make

    /** The four of this bench, the north-west one first and then as {@link SoulBenchBlock#quarters} has them. */
    public List<SoulBenchBlockEntity> all() {
        List<SoulBenchBlockEntity> list = new ArrayList<>(4);
        for (BlockPos at : SoulBenchBlock.quarters(SoulBenchBlock.master(this.worldPosition, this.state()))) {
            if (this.level.getBlockEntity(at) instanceof SoulBenchBlockEntity bench) {
                list.add(bench);
            }
        }
        return list;
    }

    private Optional<RecipeHolder<SoulBenchRecipe>> recipe(List<SoulBenchBlockEntity> all) {
        return all.size() < 4 ? Optional.empty()
                : this.level.getRecipeManager().getRecipeFor(SoulBench.RECIPE.get(), new SoulBenchRecipe.Slots(all.stream().map(SoulBenchBlockEntity::item).toList()), this.level);
    }

    /** Works out what the four slots make, and shows it over the circle. */
    private void reckon(boolean show) {
        List<SoulBenchBlockEntity> all = this.all();
        if (all.isEmpty()) {
            return;
        }
        SoulBenchBlockEntity master = all.getFirst();
        SoulBenchRecipe.Slots laid = new SoulBenchRecipe.Slots(all.stream().map(SoulBenchBlockEntity::item).toList());
        ItemStack made = this.recipe(all).map(r -> r.value().made(laid)).orElse(ItemStack.EMPTY);
        boolean fresh = !made.isEmpty() && master.result.isEmpty();
        master.result = made;
        master.changed();
        if (fresh && show && this.level instanceof ServerLevel server) {
            BlockPos m = master.worldPosition;
            server.playSound(null, m.getX() + 1.0D, m.getY() + 1.0D, m.getZ() + 1.0D, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.6F, 0.8F);
            server.sendParticles(ParticleTypes.SOUL, m.getX() + 1.0D, m.getY() + 1.1D, m.getZ() + 1.0D, 10, 0.5D, 0.05D, 0.5D, 0.03D);
        }
    }

    /** (The north-west one's.) The hand on the circle: takes what was made; with nothing made, tells what may be. */
    public void take(Player player) {
        List<SoulBenchBlockEntity> all = this.all();
        Optional<RecipeHolder<SoulBenchRecipe>> found = this.recipe(all);
        if (found.isEmpty()) {
            this.tell(player);
            return;
        }
        SoulBenchRecipe recipe = found.get().value();
        SoulBenchRecipe.Slots laid = new SoulBenchRecipe.Slots(all.stream().map(SoulBenchBlockEntity::item).toList());
        int[] from = recipe.slots(laid);
        ItemStack made = recipe.made(laid); // (before they are used up)
        for (int i = 0; from != null && i < from.length; i++) {
            SoulBenchBlockEntity one = all.get(from[i]);
            one.item.shrink(recipe.ingredients().get(i).count());
            one.changed();
        }
        made.onCraftedBy(this.level, player, made.getCount());
        player.getInventory().placeItemBackInInventory(made);
        if (this.level instanceof ServerLevel server) {
            double x = this.worldPosition.getX() + 1.0D, y = this.worldPosition.getY() + 1.15D, z = this.worldPosition.getZ() + 1.0D;
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 30, 0.15D, 0.1D, 0.15D, 0.09D);
            server.sendParticles(new DustParticleOptions(new Vector3f(0.62F, 0.36F, 1.0F), 1.2F), x, y + 0.2D, z, 30, 0.35D, 0.25D, 0.35D, 0.0D);
            server.playSound(null, x, y, z, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
            server.playSound(null, x, y, z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 2.0F, 0.7F);
            server.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.4F, 0.8F);
        }
        this.result = ItemStack.EMPTY;
        this.reckon(false);
    }

    /** There is no screen, so the bench says for itself what can be worked on it. */
    private void tell(Player player) {
        for (RecipeHolder<SoulBenchRecipe> one : this.level.getRecipeManager().getAllRecipesFor(SoulBench.RECIPE.get())) {
            MutableComponent line = Component.empty().append(one.value().result().getHoverName().copy().withStyle(ChatFormatting.LIGHT_PURPLE)).append(": ");
            for (int i = 0; i < one.value().ingredients().size(); i++) {
                var need = one.value().ingredients().get(i);
                line.append(i == 0 ? "" : ", ").append(need.count() + " ").append(need.getItems()[0].getHoverName().copy().withStyle(ChatFormatting.AQUA));
            }
            player.displayClientMessage(line, false);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ keeping it

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("item", this.item.saveOptional(registries));
        tag.put("result", this.result.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int had = this.item.getCount();
        boolean was = !this.result.isEmpty();
        this.item = ItemStack.parseOptional(registries, tag.getCompound("item"));
        this.result = ItemStack.parseOptional(registries, tag.getCompound("result"));
        if (this.level != null && this.level.isClientSide) {
            long now = this.level.getGameTime();
            if (this.item.getCount() > had) {
                this.laidAt = now;
            }
            if (was == this.result.isEmpty()) {
                if (was) {
                    this.takenAt = now;
                } else {
                    this.madeAt = now;
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
