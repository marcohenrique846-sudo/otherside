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
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The building helpers among the utility spells (1.52.0), next to {@link Building}:
 * <ul>
 * <li>{@link Spell#EXCAVATE Excavation}: digs a cube (side 3, 4, 5 with the level) into what the caster looks at, or, sneak
 * and cast to switch, a tunnel 3 by 3 and three times as long. The blocks crumble one after the other, nearest first, and
 * what they drop goes into the caster's inventory (as with a pickaxe; nothing in creative).</li>
 * <li>{@link Spell#SWAP Swap}: the surface of the block looked at (the blocks of that kind joined to it, out to a radius of
 * 2, 3, 4) is changed into the block in hand. The old blocks go into the inventory as themselves; stairs, slabs and logs
 * keep their way round.</li>
 * <li>{@link Spell#FLATTEN Flattening}, the advanced one: levels the ground round the caster (radius 3, 5, 7) at their
 * feet: everything up to 10 blocks over it is taken off (into the inventory) and the holes down to 3 blocks under it are
 * filled with the ground's own block, taken from the inventory (what was dug comes first).</li>
 * </ul>
 * Never touches what cannot be broken or is very hard (obsidian and up), blocks that hold things, liquids, or where the
 * caster may not build (and asks the protection mods: a block break event).
 */
public final class Shaping {

    public static final double RANGE = Building.RANGE;
    /** A tunnel is this many times as long as the spell's size. */
    public static final int TUNNEL_LENGTH = 3;
    /** Flattening: how high over the feet it clears, and how deep under them it fills. */
    public static final int CLEAR_HEIGHT = 10;
    public static final int FILL_DEPTH = 3;
    /** Blocks this hard or harder are left alone (obsidian is 50). */
    public static final float MAX_HARDNESS = 50.0F;
    /** Ticks the work is spread over. */
    private static final int SPREAD = 24;
    private static final ItemStack TOOL = new ItemStack(Items.NETHERITE_PICKAXE);
    private static final DustParticleOptions SAND = new DustParticleOptions(new Vector3f(0.85F, 0.7F, 0.45F), 1.0F);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.6F, 0.82F, 1.0F), 1.0F);

    /** Whether each caster digs tunnels (else cubes); not saved. */
    private static final Map<UUID, Boolean> TUNNELS = new ConcurrentHashMap<>();
    private static final List<Pending> PENDING = new ArrayList<>();

    private enum Kind { BREAK, SWAP, FILL }

    private record Pending(ResourceKey<Level> dimension, BlockPos pos, Kind kind, @Nullable BlockState was, @Nullable BlockState state,
                           @Nullable Item item, long at, UUID caster, boolean creative) {
    }

    private Shaping() {
    }

    public static boolean tunnel(ServerPlayer player) {
        return TUNNELS.getOrDefault(player.getUUID(), false);
    }

    /** Sneaking and casting Excavation: cube or tunnel (free). */
    public static void cycle(ServerPlayer player) {
        boolean tunnel = !tunnel(player);
        TUNNELS.put(player.getUUID(), tunnel);
        player.displayClientMessage(Component.translatable("message.otherside.excavate.shape",
                Component.translatable("excavate.otherside.shape." + (tunnel ? "tunnel" : "cube"))).withStyle(ChatFormatting.GOLD), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.4F);
    }

    /** Work still waiting (for tests). */
    public static int pending() {
        return PENDING.size();
    }

    @Nullable
    private static BlockHitResult aim(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        HitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(RANGE)), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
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

    /** The cube or tunnel Excavation digs for {@code player} looking at {@code hit}, nearest first. */
    public static List<BlockPos> excavation(ServerPlayer player, BlockHitResult hit, int size, boolean tunnel) {
        Direction into = hit.getDirection().getOpposite();
        Direction u = into.getAxis().isVertical() ? Direction.EAST : into.getClockWise();
        Direction v = into.getAxis().isVertical() ? Direction.SOUTH : Direction.UP;
        int across = tunnel ? 3 : size;
        int depth = tunnel ? size * TUNNEL_LENGTH : size;
        int lo = -(across - 1) / 2;
        BlockPos start = hit.getBlockPos();
        List<BlockPos> out = new ArrayList<>();
        for (int d = 0; d < depth; d++) {
            for (int a = lo; a < lo + across; a++) {
                for (int b = lo; b < lo + across; b++) {
                    out.add(start.relative(into, d).relative(u, a).relative(v, b));
                }
            }
        }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(start)));
        return out;
    }

    /** Casts Excavation; returns how many blocks are going (0: none, and it says why). */
    public static int excavate(ServerPlayer player, int level) {
        BlockHitResult hit = aim(player);
        if (hit == null) {
            player.displayClientMessage(Component.translatable("message.otherside.build.far", (int) RANGE).withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        ServerLevel world = player.serverLevel();
        List<BlockPos> going = new ArrayList<>();
        for (BlockPos pos : excavation(player, hit, Math.round(Spell.EXCAVATE.power(level)), tunnel(player))) {
            if (breakable(world, pos, player)) {
                going.add(pos.immutable());
            }
        }
        if (going.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.excavate.nothing").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        queue(player, going, Kind.BREAK, null, null);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6F, 0.8F);
        world.playSound(null, hit.getBlockPos(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        Vec3 c = Vec3.atCenterOf(hit.getBlockPos());
        world.sendParticles(SAND, c.x, c.y, c.z, 30, 0.8D, 0.8D, 0.8D, 0.0D);
        player.displayClientMessage(Component.translatable("message.otherside.excavate.dug", going.size()).withStyle(ChatFormatting.GOLD), true);
        return going.size();
    }

    /**
     * The surface Swap changes: the blocks of the kind looked at joined to it (side by side, or a step up or down) that
     * face the same way into the open, out to {@code radius} from it.
     */
    public static List<BlockPos> surface(ServerLevel world, BlockHitResult hit, int radius) {
        BlockPos start = hit.getBlockPos();
        Direction face = hit.getDirection();
        Block kind = world.getBlockState(start).getBlock();
        List<Direction> sideways = new ArrayList<>();
        for (Direction d : Direction.values()) {
            if (d.getAxis() != face.getAxis()) {
                sideways.add(d);
            }
        }
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            out.add(pos);
            for (Direction d : sideways) {
                for (int step = -1; step <= 1; step++) {
                    BlockPos next = pos.relative(d).relative(face, step);
                    if (Math.abs(next.getX() - start.getX()) > radius || Math.abs(next.getY() - start.getY()) > radius
                            || Math.abs(next.getZ() - start.getZ()) > radius || !seen.add(next)) {
                        continue;
                    }
                    if (world.isLoaded(next) && world.getBlockState(next).is(kind) && !world.getBlockState(next.relative(face)).isSolidRender(world, next.relative(face))) {
                        queue.add(next);
                    }
                }
            }
        }
        return out;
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

    /** Casts Swap; returns how many blocks are changing (0: none, and it says why). */
    public static int swap(ServerPlayer player, int level) {
        ItemStack held = Building.blocks(player);
        if (held.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.build.no_block").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        BlockHitResult hit = aim(player);
        if (hit == null) {
            player.displayClientMessage(Component.translatable("message.otherside.build.far", (int) RANGE).withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        ServerLevel world = player.serverLevel();
        Item item = held.getItem();
        Block block = ((BlockItem) item).getBlock();
        if (world.getBlockState(hit.getBlockPos()).is(block)) {
            player.displayClientMessage(Component.translatable("message.otherside.swap.same").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        boolean creative = player.getAbilities().instabuild;
        int have = creative ? Integer.MAX_VALUE : player.getInventory().countItem(item);
        List<BlockPos> going = new ArrayList<>();
        for (BlockPos pos : surface(world, hit, Math.round(Spell.SWAP.power(level)))) {
            if (going.size() >= have) {
                break;
            }
            if (breakable(world, pos, player)) {
                going.add(pos.immutable());
            }
        }
        if (going.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.excavate.nothing").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        if (!creative) {
            take(player, held, item, going.size());
        }
        BlockPos start = hit.getBlockPos();
        going.sort(Comparator.comparingDouble(p -> p.distSqr(start)));
        queue(player, going, Kind.SWAP, block.defaultBlockState(), item);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6F, 1.7F);
        player.displayClientMessage(Component.translatable("message.otherside.swap.swapped", going.size()).withStyle(ChatFormatting.AQUA), true);
        return going.size();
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
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        int perTick = Math.max(1, Mth.ceil(positions.size() / (float) SPREAD));
        boolean creative = player.getAbilities().instabuild;
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            PENDING.add(new Pending(world.dimension(), pos, kind, world.getBlockState(pos), state, item, now + delay + i / perTick, player.getUUID(), creative));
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
                    if (p.was() != null && now.is(p.was().getBlock()) && !now.isAir()) {
                        if (!p.creative()) {
                            for (ItemStack drop : Block.getDrops(now, world, p.pos(), null, null, TOOL)) {
                                give(server, world, p, drop);
                            }
                        }
                        world.destroyBlock(p.pos(), false);
                    }
                }
                case SWAP -> {
                    if (p.was() != null && now.is(p.was().getBlock()) && p.state() != null) {
                        if (!p.creative()) {
                            Item old = now.getBlock().asItem();
                            if (old != Items.AIR) {
                                give(server, world, p, new ItemStack(old));
                            }
                        }
                        BlockState next = keepShape(now, p.state());
                        world.setBlock(p.pos(), next.canSurvive(world, p.pos()) ? next : p.state(), 3);
                        world.levelEvent(2001, p.pos(), Block.getId(now));
                        world.sendParticles(BLUE, c.x, c.y, c.z, 4, 0.35D, 0.35D, 0.35D, 0.0D);
                    } else if (!p.creative() && p.item() != null) {
                        give(server, world, p, new ItemStack(p.item())); // it changed meanwhile: the block back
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
