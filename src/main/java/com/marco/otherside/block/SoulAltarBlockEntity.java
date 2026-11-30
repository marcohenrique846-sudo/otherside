package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.DivineWard;
import com.marco.otherside.world.AngelParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.75.0: what lies on a {@link SoulAltarBlock} and the rite going on: the souls draw in round the piece for
 * {@link #RITE_TICKS} ticks, then it takes one level of {@link DivineWard}. The client keeps its own count of the rite
 * for the picture ({@code client/renderer/SoulAltarRenderer}).
 */
public class SoulAltarBlockEntity extends BlockEntity {

    public static final int RITE_TICKS = 70;

    private ItemStack armor = ItemStack.EMPTY;
    /** Ticks into the rite (-1: none). */
    private int rite = -1;

    public SoulAltarBlockEntity(BlockPos pos, BlockState state) {
        super(OtherSide.SOUL_ALTAR_ENTITY.get(), pos, state);
    }

    public ItemStack getArmor() {
        return this.armor;
    }

    public void setArmor(ItemStack stack) {
        this.armor = stack;
        this.changed();
    }

    public boolean inRite() {
        return this.rite >= 0;
    }

    /** The rite's progress in ticks at {@code partialTick} (-1: none). */
    public float riteAge(float partialTick) {
        return this.rite < 0 ? -1.0F : this.rite + partialTick;
    }

    /** Begins the rite, if there is a piece that can still take a level. */
    public boolean startRite() {
        if (this.level == null || this.inRite() || this.armor.isEmpty()
                || DivineWard.level(this.level.registryAccess(), this.armor) >= DivineWard.MAX_LEVEL) {
            return false;
        }
        this.rite = 0;
        this.level.playSound(null, this.worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.2F, 0.6F);
        this.level.playSound(null, this.worldPosition, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 2.0F, 0.6F);
        this.changed();
        return true;
    }

    private void finishRite(ServerLevel level) {
        this.rite = -1;
        if (!this.armor.isEmpty()) {
            int next = DivineWard.level(level.registryAccess(), this.armor) + 1;
            this.armor.enchant(DivineWard.holder(level.registryAccess()), Math.min(DivineWard.MAX_LEVEL, next));
        }
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY() + 1.35D;
        double z = this.worldPosition.getZ() + 0.5D;
        level.sendParticles(AngelParticles.HOLY_SPARK.get(), x, y, z, 24, 0.25D, 0.25D, 0.25D, 0.12D);
        level.sendParticles(AngelParticles.LIGHT_RUNE.get(), x, y - 0.4D, z, 16, 0.45D, 0.15D, 0.45D, 0.02D);
        level.sendParticles(ParticleTypes.END_ROD, x, y - 0.2D, z, 12, 0.25D, 0.2D, 0.25D, 0.05D);
        level.playSound(null, this.worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 0.6F);
        level.playSound(null, this.worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 1.3F);
        this.changed();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SoulAltarBlockEntity altar) {
        if (altar.rite < 0) {
            return;
        }
        altar.rite++;
        if (level instanceof ServerLevel server) {
            if (altar.rite % 14 == 0) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.7F + altar.rite / (float) RITE_TICKS);
            }
            if (altar.rite >= RITE_TICKS) {
                altar.finishRite(server);
            }
        } else if (altar.rite < RITE_TICKS && level.random.nextInt(3) == 0) {
            double a = level.random.nextDouble() * Math.PI * 2.0D;
            level.addParticle(AngelParticles.LIGHT_RUNE.get(), pos.getX() + 0.5D + Math.cos(a) * 0.55D, pos.getY() + 0.8D,
                    pos.getZ() + 0.5D + Math.sin(a) * 0.55D, -Math.cos(a) * 0.012D, 0.025D, -Math.sin(a) * 0.012D);
        }
    }

    private void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.armor.isEmpty()) {
            tag.put("Armor", this.armor.save(registries));
        }
        tag.putInt("Rite", this.rite);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.armor = tag.contains("Armor") ? ItemStack.parseOptional(registries, tag.getCompound("Armor")) : ItemStack.EMPTY;
        this.rite = tag.contains("Rite") ? tag.getInt("Rite") : -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet,
                             HolderLookup.Provider registries) {
        // (an empty tag, no piece and no rite, must still clear what the client had)
        this.loadAdditional(packet.getTag(), registries);
    }
}
