package com.marco.otherside.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Building's helpers (1.52.0 as spells of their own; modes of {@link Building} since 1.58.0):
 * <ul>
 * <li>{@link #dig Dig} (1.61.0, Building's Dig action): the blocks of a marked shape crumble one after the other, and what
 * they drop goes into the caster's inventory (as with a pickaxe; nothing in creative).</li>
 * <li>{@link #flatten Flattening}: levels the ground round the caster (radius 3, 5, 7) at their
 * feet: everything up to 10 blocks over it is taken off (into the inventory) and the holes down to 3 blocks under it are
 * filled with the ground's own block, taken from the inventory (what was dug comes first).</li>
 * </ul>
 * Never touches what cannot be broken or is very hard (obsidian and up), blocks that hold things, liquids, or where the
 * caster may not build (and asks the protection mods: a block break event).
 */
public final class Shaping {

    public static final double RANGE = Building.RANGE;
    /** Flattening: how high over the feet it clears, and how deep under them it fills. */
    public static final int CLEAR_HEIGHT = 10;
    public static final int FILL_DEPTH = 3;
    /** Blocks this hard or harder are left alone (obsidian is 50). */
    public static final float MAX_HARDNESS = 50.0F;
    /** Ticks the work is spread over. */
    private static final int SPREAD = 24;
    private static final ItemStack TOOL = new ItemStack(Items.NETHERITE_PICKAXE);
    private static final DustParticleOptions SAND = new DustParticleOptions(new Vector3f(0.85F, 0.7F, 0.45F), 1.0F);

    private static final List<Pending> PENDING = new ArrayList<>();

    private enum Kind { BREAK, FILL }

    private record Pending(ResourceKey<Level> dimension, BlockPos pos, Kind kind, @Nullable BlockState was, @Nullable BlockState state,
                           @Nullable Item item, long at, UUID caster, boolean creative, @Nullable Building.Entry entry) {
    }

    private Shaping() {
    }

    /** Work still waiting (for tests). */
    public static int pending() {
        return PENDING.size();
    }

    /** Whether the spells may take the block at {@code pos} away. */
    public static boolean breakable(ServerLevel world, BlockPos pos, ServerPlayer player) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.hasBlockEntity()) {
            return false;
        }
        float hardness = state.getDestroySpeed(world, pos);
        if (hardness < 0.0F || hardness >= MAX_HARDNESS) {
            return false;
        }
        if (!player.mayBuild() || !world.mayInteract(player, pos)) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, pos, state, player)).isCanceled();
    }

    /**
     * 1.61.0: Building's Dig: the blocks of {@code shape} the caster may take away crumble one after the other, nearest the
     * first corner first, their drops into the caster's inventory (as with a pickaxe; nothing in creative); each one is
     * written into {@code entry} for undoing. Returns how many are going (0: none, and it says why).
     */
    public static int dig(ServerPlayer player, List<BlockPos> shape, Building.Entry entry) {
        ServerLevel world = player.serverLevel();
        List<BlockPos> going = new ArrayList<>();
        for (BlockPos pos : shape) {
            if (world.isLoaded(pos) && breakable(world, pos, player)) {
                going.add(pos.immutable());
            }
        }
        if (going.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.excavate.nothing").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        queue(player, going, Kind.BREAK, null, null, 2, entry);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6F, 0.8F);
        world.playSound(null, going.get(0), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        Vec3 c = Vec3.atCenterOf(going.get(0));
        world.sendParticles(SAND, c.x, c.y, c.z, 30, 0.8D, 0.8D, 0.8D, 0.0D);
        player.displayClientMessage(Component.translatable("message.otherside.excavate.dug", going.size()).withStyle(ChatFormatting.GOLD), true);
        return going.size();
    }

    /** {@code to} with as much of {@code from}'s way round as it has (stairs, slabs, logs...). */
    public static BlockState keepShape(BlockState from, BlockState to) {
        for (Property<?> property : from.getProperties()) {
            if (to.hasProperty(property)) {
                to = copy(from, to, property);
            }
        }
        return to;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    /** The block the holes are filled with where {@code ground} is the ground (grass and its kin give dirt), or null. */
    @Nullable
    public static Item fillItem(BlockState ground) {
        if (ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.MYCELIUM) || ground.is(Blocks.PODZOL) || ground.is(Blocks.DIRT_PATH)
                || ground.is(Blocks.FARMLAND) || ground.is(Blocks.ROOTED_DIRT)) {
            return Items.DIRT;
        }
        Item item = ground.getBlock().asItem();
        return item instanceof BlockItem && Building.buildable(new ItemStack(item)) ? item : null;
    }

    /** Casts Flattening; returns how many blocks are going or coming (0: none, and it says why). */
    public static int flatten(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.01D, player.getZ());
        if (!player.onGround()) {
            player.displayClientMessage(Component.translatable("message.otherside.flatten.ground").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        BlockState ground = world.getBlockState(feet.below());
        Item fill = fillItem(ground);
        int radius = Math.round(Spell.FLATTEN.power(level));
        List<BlockPos> clear = new ArrayList<>();
        List<BlockPos> holes = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + radius) {
                    continue; // round, not square
                }
                for (int dy = CLEAR_HEIGHT - 1; dy >= 0; dy--) {
                    BlockPos pos = feet.offset(dx, dy, dz);
                    if (breakable(world, pos, player)) {
                        clear.add(pos);
                    }
                }
                if (fill != null) {
                    for (int dy = -1; dy >= -FILL_DEPTH; dy--) {
                        BlockPos pos = feet.offset(dx, dy, dz);
                        BlockState there = world.getBlockState(pos);
                        if (there.canBeReplaced() && there.getFluidState().isEmpty() && player.mayBuild() && world.mayInteract(player, pos)) {
                            holes.add(pos);
                        }
                    }
                }
            }
        }
        if (clear.isEmpty() && holes.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.flatten.flat").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        // from the top down, the nearest first at each height; then the holes, the deepest first
        clear.sort(Comparator.<BlockPos>comparingInt(p -> -p.getY()).thenComparingInt(p -> p.distManhattan(feet)));
        holes.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingInt(p -> p.distManhattan(feet)));
        queue(player, clear, Kind.BREAK, null, null);
        if (fill != null && !holes.isEmpty()) {
            BlockState fillState = ((BlockItem) fill).getBlock().defaultBlockState();
            // the top layer of a grassy ground is grass again
            BlockState topState = fill == Items.DIRT && ground.is(Blocks.GRASS_BLOCK) ? Blocks.GRASS_BLOCK.defaultBlockState() : fillState;
            List<BlockPos> deep = holes.stream().filter(p -> p.getY() < feet.getY() - 1).toList();
            List<BlockPos> top = holes.stream().filter(p -> p.getY() == feet.getY() - 1).toList();
            long after = 4 + (clear.isEmpty() ? 0 : clear.size() / Math.max(1, Mth.ceil(clear.size() / (float) SPREAD)));
            queue(player, deep, Kind.FILL, fillState, fill, after);
            queue(player, top, Kind.FILL, topState, fill, after + 2 + deep.size() / Math.max(1, Mth.ceil(deep.size() / (float) SPREAD)));
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.7F, 0.6F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 0.5F);
        for (int k = 0; k < 48; k++) {
            float a = k * Mth.TWO_PI / 48.0F;
            world.sendParticles(SAND, player.getX() + Mth.cos(a) * radius, feet.getY() + 0.1D, player.getZ() + Mth.sin(a) * radius, 1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
        player.displayClientMessage(Component.translatable("message.otherside.flatten.done", clear.size(), holes.size()).withStyle(ChatFormatting.GOLD), true);
        return clear.size() + holes.size();
    }

    private static void queue(ServerPlayer player, List<BlockPos> positions, Kind kind, @Nullable BlockState state, @Nullable Item item) {
        queue(player, positions, kind, state, item, 2);
    }

    private static void queue(ServerPlayer player, List<BlockPos> positions, Kind kind, @Nullable BlockState state, @Nullable Item item, long delay) {
        queue(player, positions, kind, state, item, delay, null);
    }

    private static void queue(ServerPlayer player, List<BlockPos> positions, Kind kind, @Nullable BlockState state, @Nullable Item item, long delay,
                              @Nullable Building.Entry entry) {
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        int perTick = Math.max(1, Mth.ceil(positions.size() / (float) SPREAD));
        boolean creative = player.getAbilities().instabuild;
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            PENDING.add(new Pending(world.dimension(), pos, kind, world.getBlockState(pos), state, item, now + delay + i / perTick, player.getUUID(), creative, entry));
        }
    }

    /** Takes {@code count} of {@code item}, from the stack used first, then from the rest of the inventory. */
    private static void take(ServerPlayer player, ItemStack held, Item item, int count) {
        int left = count - Math.min(count, held.getCount());
        held.shrink(count - left);
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) {
                int used = Math.min(left, stack.getCount());
                stack.shrink(used);
                left -= used;
            }
        }
        inventory.setChanged();
    }

    private static void give(MinecraftServer server, ServerLevel world, Pending p, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (server.getPlayerList().getPlayer(p.caster()) instanceof ServerPlayer owner && owner.level() == world) {
            if (!owner.getInventory().add(stack)) {
                owner.drop(stack, false);
            }
        } else {
            Block.popResource(world, p.pos(), stack);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        List<Pending> due = new ArrayList<>();
        PENDING.removeIf(p -> {
            ServerLevel world = server.getLevel(p.dimension());
            if (world == null) {
                return true;
            }
            if (world.getGameTime() < p.at()) {
                return false;
            }
            due.add(p);
            return true;
        });
        for (Pending p : due) {
            ServerLevel world = server.getLevel(p.dimension());
            BlockState now = world.getBlockState(p.pos());
            Vec3 c = Vec3.atCenterOf(p.pos());
            switch (p.kind()) {
                case BREAK -> {
                    // only if it is still what was there when cast
                    if (p.was() != null && now.is(p.was().getBlock()) && !now.isAir() && (p.creative() || !com.marco.otherside.worldgen.pyramid.PyramidWard.guards(world, p.pos(), now))) {
                        if (!p.creative()) {
                            for (ItemStack drop : Block.getDrops(now, world, p.pos(), null, null, TOOL)) {
                                give(server, world, p, drop);
                            }
                        }
                        world.destroyBlock(p.pos(), false);
                        if (p.entry() != null) {
                            p.entry().add(p.pos(), now, world.getBlockState(p.pos()));
                        }
                    }
                }
                case FILL -> {
                    if (p.state() == null || p.item() == null || !now.canBeReplaced() || !now.getFluidState().isEmpty()
                            || !world.isUnobstructed(p.state(), p.pos(), CollisionContext.empty())) {
                        break;
                    }
                    if (!p.creative()) {
                        if (!(server.getPlayerList().getPlayer(p.caster()) instanceof ServerPlayer owner) || owner.getInventory().countItem(p.item()) <= 0) {
                            break; // nothing left to fill with
                        }
                        ItemStack first = ItemStack.EMPTY;
                        for (int i = 0; i < owner.getInventory().getContainerSize(); i++) {
                            if (owner.getInventory().getItem(i).is(p.item())) {
                                first = owner.getInventory().getItem(i);
                                break;
                            }
                        }
                        take(owner, first, p.item(), 1);
                    }
                    BlockState state = p.state();
                    world.setBlock(p.pos(), state, 3);
                    var sound = state.getSoundType();
                    world.playSound(null, p.pos(), sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                    world.sendParticles(SAND, c.x, c.y, c.z, 3, 0.35D, 0.35D, 0.35D, 0.0D);
                }
            }
        }
    }
}
