package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Building ({@link Spell#BUILD}), the advanced utility spell, reworked in 1.61.0 after the Effortless Building mod: the
 * caster picks a {@link Shape} on the wheel (hold the cast key) and marks it with taps of the cast key, the first on the
 * block looked at and the next dragged out along a line, a plane or a height ({@link BuildShapes#pick}); a ghost of it
 * follows the look until the last tap, when the client sends it ({@link Request}). Then the block in hand (or the first on
 * the hotbar) flies out block by block to fill it, taken from the inventory (none in creative), or, digging, the shape
 * crumbles and its drops go into the inventory. Options: filled, hollow or a skeleton; build over only air, air and
 * blocks, or only blocks (a swap); and the modifiers: mirrors, a radial mirror and an array. Each cast can be undone and
 * redone ({@link #undo}, {@link #redo}). How many blocks one cast may take grows with the level ({@link Spell#power}); its
 * mana grows with the blocks ({@link #costFor}). Flattening stays as it was, a mode cast at once.
 */
public final class Building {

    /** How far the caster can mark a corner. */
    public static final double RANGE = 24.0D;
    /** Ticks the building is spread over (the blocks leave the caster one after the other). */
    private static final int SPREAD = 30;
    /** Casts that can be undone, for each caster. */
    public static final int HISTORY = 20;
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.5F, 0.95F, 0.65F), 1.0F);

    /**
     * The shapes (1.61.0, after Effortless Building), each marked with {@code clicks} taps of the cast key (Flattening: none,
     * it is cast at once round the caster's feet). {@code fills}: the fills it can take.
     */
    public enum Shape {
        SINGLE("single", Items.STONE, 1, false),
        LINE("line", Items.STICK, 2, false),
        WALL("wall", Items.BRICKS, 2, true),
        FLOOR("floor", Items.SMOOTH_STONE_SLAB, 2, true),
        CUBE("cube", Items.STONE_BRICKS, 3, true),
        DIAGONAL_LINE("diagonal_line", Items.END_ROD, 3, false),
        DIAGONAL_WALL("diagonal_wall", Items.GLASS_PANE, 3, true),
        SLOPE("slope", Items.STONE_BRICK_STAIRS, 3, false),
        CIRCLE("circle", Items.CLOCK, 2, true),
        CYLINDER("cylinder", Items.CAULDRON, 3, true),
        SPHERE("sphere", Items.SLIME_BALL, 3, true),
        FLATTEN("flatten", Items.IRON_SHOVEL, 0, false);

        public final String id;
        public final Item icon;
        public final int clicks;
        public final boolean fills;

        Shape(String id, Item icon, int clicks, boolean fills) {
            this.id = id;
            this.icon = icon;
            this.clicks = clicks;
            this.fills = fills;
        }

        /** The mana it costs at least (Flattening: all of it, cast at once). */
        public int mana() {
            return this == FLATTEN ? 60 : costFor(1);
        }

        public String nameKey() {
            return "build.otherside.shape." + this.id;
        }

        public String descKey() {
            return "build.otherside.shape." + this.id + ".desc";
        }

        /** Whether it is marked with taps (all but Flattening). */
        public boolean marked() {
            return this.clicks > 0;
        }

        /** Whether it takes the skeleton fill (only the cube). */
        public boolean skeleton() {
            return this == CUBE;
        }

        public Shape next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static Shape byIndex(int index) {
            return index >= 0 && index < values().length ? values()[index] : WALL;
        }
    }

    /** The shape each caster builds next (not saved: a wall after a restart). */
    private static final Map<UUID, Shape> SHAPES = new ConcurrentHashMap<>();
    /** A marked shape on its way through {@link Magic#cast}, so that its cost is known there. */
    private static final Map<UUID, Prepared> PREPARED = new ConcurrentHashMap<>();
    /** Blocks flying to their place: set down at {@code at}. */
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<UUID, Deque<Entry>> UNDO = new ConcurrentHashMap<>();
    private static final Map<UUID, Deque<Entry>> REDO = new ConcurrentHashMap<>();

    private record Pending(ResourceKey<Level> dimension, BlockPos pos, BlockState state, long at, UUID caster, Item item, boolean taken,
                           boolean replace, Entry entry) {
    }

    /** A request worked out: the blocks, what to do with them, and its cost (the planned blocks', then the built ones'). */
    private static final class Prepared {
        final Request request;
        final List<BlockPos> blocks;
        int cost;

        Prepared(Request request, List<BlockPos> blocks) {
            this.request = request;
            this.blocks = blocks;
            this.cost = costFor(blocks.size());
        }
    }

    /** One block changed by a cast: what was there and what it became. */
    public record Change(BlockPos pos, BlockState before, BlockState after) {
    }

    /** One cast, for undoing: its changes, filled in as its blocks land or crumble. */
    public static final class Entry {
        final ResourceKey<Level> dimension;
        final List<Change> changes = new ArrayList<>();

        Entry(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }

        public synchronized void add(BlockPos pos, BlockState before, BlockState after) {
            this.changes.add(new Change(pos.immutable(), before, after));
        }
    }

    /** Client: blocks flew out to be built (set by the client setup). */
    public static Consumer<Built> client = built -> {
    };

    private Building() {
    }

    public static Shape shape(Player player) {
        return SHAPES.getOrDefault(player.getUUID(), Shape.WALL);
    }

    public static void setShape(Player player, Shape shape) {
        SHAPES.put(player.getUUID(), shape);
    }

    /** {@code player} picked {@code shape} (on the wheel): it says so, and the HUD shows it. */
    public static void choose(ServerPlayer player, Shape shape) {
        setShape(player, shape);
        player.displayClientMessage(Component.translatable("message.otherside.build.shape", Component.translatable(shape.nameKey()))
                .withStyle(ChatFormatting.GREEN), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.4F);
        Magic.sync(player);
    }

    /** The most blocks one cast may take at spell level {@code level}. */
    public static int maxBlocks(int level) {
        return level <= 1 ? 256 : level == 2 ? 1024 : 2048;
    }

    /**
     * 1.74.0: whether nothing may be built, dug or undone where {@code player} is (the Fountain Island is kept as it is:
     * this magic set blocks down there, past the guard on blocks placed by hand), saying so.
     */
    private static boolean kept(ServerPlayer player) {
        if (!com.marco.otherside.world.FountainPlaza.inPlaza(player.level())) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.otherside.build.not_here").withStyle(ChatFormatting.YELLOW), true);
        return true;
    }

    /** The mana a cast of {@code blocks} blocks costs: 5, and one more for each 8 blocks. */
    public static int costFor(int blocks) {
        return 5 + Mth.ceil(Math.max(0, blocks) / 8.0F);
    }

    /** The mana Building costs {@code player} now: the marked shape's, or the mode's least. */
    public static int cost(Player player) {
        Prepared prepared = PREPARED.get(player.getUUID());
        return prepared != null ? prepared.cost : shape(player).mana();
    }

    /** Casts the spell: Flattening at once, a marked shape when one came (0: nothing went, and it says why). */
    public static int cast(ServerPlayer player, int level) {
        if (kept(player)) {
            return 0;
        }
        Shape shape = shape(player);
        if (shape == Shape.FLATTEN) {
            return Shaping.flatten(player, level);
        }
        Prepared prepared = PREPARED.get(player.getUUID());
        if (prepared == null) {
            player.displayClientMessage(Component.translatable("message.otherside.build.mark").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        Entry entry = new Entry(player.serverLevel().dimension());
        int moved = prepared.request.action() == BuildShapes.Action.DIG ? Shaping.dig(player, prepared.blocks, entry)
                : build(player, prepared.blocks, prepared.request.replace(), entry);
        if (moved > 0) {
            prepared.cost = costFor(moved);
            remember(player, entry);
        }
        return moved;
    }

    /**
     * A marked shape came from {@code player}'s client: checked (its corners near enough, not too many blocks) and cast
     * through {@link Magic#cast} (Building chosen, its cooldown, its mana). Returns whether it was cast.
     */
    public static boolean request(ServerPlayer player, Request request) {
        MagicData data = Magic.of(player);
        int level = data.level(Spell.BUILD);
        Shape shape = request.shape();
        if (level <= 0 || data.getSelected() != Spell.BUILD || !shape.marked() || request.points().size() != shape.clicks) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        for (BlockPos corner : request.points()) {
            if (Vec3.atCenterOf(corner).distanceTo(eye) > RANGE + BuildShapes.MAX_SPAN * 1.8D) {
                return false;
            }
        }
        if (Vec3.atCenterOf(request.points().get(0)).distanceTo(eye) > RANGE + 2.0D) {
            return false;
        }
        List<BlockPos> blocks = BuildShapes.apply(BuildShapes.positions(shape, request.fill(), request.points()), request.modifiers());
        if (BuildShapes.volume(shape, request.points()) > BuildShapes.MAX_VOLUME || blocks.size() > maxBlocks(level)) {
            player.displayClientMessage(Component.translatable("message.otherside.build.too_big", blocks.size(), maxBlocks(level))
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        setShape(player, shape);
        PREPARED.put(player.getUUID(), new Prepared(request, blocks));
        try {
            return Magic.cast(player);
        } finally {
            PREPARED.remove(player.getUUID());
        }
    }

    /** Blocks flying to their place now (for tests). */
    public static int pending() {
        return PENDING.size();
    }

    /** Whether {@code stack} can be built with: a block that holds nothing and is a single block tall. */
    public static boolean buildable(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        Block block = item.getBlock();
        BlockState state = block.defaultBlockState();
        return !state.isAir() && !(block instanceof EntityBlock) && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && !state.hasProperty(BlockStateProperties.BED_PART);
    }

    /** The blocks {@code player} builds with: what is in their hand, else the off hand, else the first on the hotbar. */
    public static ItemStack blocks(Player player) {
        if (buildable(player.getMainHandItem())) {
            return player.getMainHandItem();
        }
        if (buildable(player.getOffhandItem())) {
            return player.getOffhandItem();
        }
        for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            if (buildable(player.getInventory().getItem(i))) {
                return player.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    /** The block set down: stairs face the way the caster looks. */
    private static BlockState placed(Block block, Direction ahead) {
        BlockState state = block.defaultBlockState();
        if (block instanceof StairBlock) {
            state = state.setValue(StairBlock.FACING, ahead);
        }
        return state;
    }

    /** Whether {@code state} can be set down at {@code pos} over air (or plants, or a liquid) now. */
    private static boolean free(ServerLevel world, BlockPos pos, BlockState state) {
        return world.isInWorldBounds(pos) && world.isLoaded(pos) && world.getBlockState(pos).canBeReplaced() && state.canSurvive(world, pos)
                && world.isUnobstructed(state, pos, CollisionContext.empty());
    }

    /** Whether the block at {@code pos} may be swapped for {@code state} (a solid block, not the same, the caster may break it). */
    private static boolean swappable(ServerLevel world, BlockPos pos, BlockState state, ServerPlayer player) {
        BlockState now = world.getBlockState(pos);
        return !now.canBeReplaced() && !now.is(state.getBlock()) && Shaping.breakable(world, pos, player)
                && world.isUnobstructed(state, pos, CollisionContext.empty());
    }

    /**
     * Builds {@code plan} with the block {@code player} holds, over what {@code replace} allows: the blocks taken (as many
     * as they have; all in creative) and sent flying. Returns how many went (0: nothing built, and it says why).
     */
    public static int build(ServerPlayer player, List<BlockPos> plan, BuildShapes.Replace replace, Entry entry) {
        ServerLevel world = player.serverLevel();
        ItemStack held = blocks(player);
        if (held.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.build.no_block").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        Item item = held.getItem();
        Block block = ((BlockItem) item).getBlock();
        BlockState state = placed(block, player.getDirection());
        boolean creative = player.getAbilities().instabuild;
        int have = creative ? Integer.MAX_VALUE : player.getInventory().countItem(item);
        List<BlockPos> going = new ArrayList<>();
        List<Boolean> swaps = new ArrayList<>();
        for (BlockPos pos : plan) {
            if (going.size() >= have) {
                break;
            }
            if (!player.mayBuild() || !world.mayInteract(player, pos) || !world.isInWorldBounds(pos) || !world.isLoaded(pos)) {
                continue;
            }
            boolean overAir = replace != BuildShapes.Replace.BLOCKS && free(world, pos, state);
            boolean swap = !overAir && replace != BuildShapes.Replace.AIR && swappable(world, pos, state, player);
            if (overAir || swap) {
                going.add(pos.immutable());
                swaps.add(swap);
            }
        }
        if (going.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.build.no_room").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        if (!creative) {
            take(player, held, item, going.size());
        }
        Vec3 from = Magic.castOrigin(player);
        long now = world.getGameTime();
        int perTick = perTick(going.size());
        for (int i = 0; i < going.size(); i++) {
            BlockPos pos = going.get(i);
            PENDING.add(new Pending(world.dimension(), pos, state, now + i / perTick + flightTicks(from, pos), player.getUUID(), item, !creative,
                    swaps.get(i), entry));
        }
        Built built = new Built(from, Block.getId(state), going, perTick);
        for (ServerPlayer viewer : world.players()) {
            if (viewer.distanceToSqr(from) < 96.0D * 96.0D && viewer.connection != null && viewer.connection.hasChannel(Built.TYPE)) {
                viewer.connection.send(built);
            }
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6F, 1.5F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        if (going.size() < plan.size() && !creative && going.size() >= have) {
            player.displayClientMessage(Component.translatable("message.otherside.build.ran_out", going.size()).withStyle(ChatFormatting.YELLOW), true);
        } else {
            player.displayClientMessage(Component.translatable("message.otherside.build.built", going.size(), Component.translatable(shape(player).nameKey()))
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return going.size();
    }

    /** Takes {@code count} of {@code item}, from the stack used first, then from the rest of the inventory. */
    static void take(ServerPlayer player, ItemStack held, Item item, int count) {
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

    /** How many blocks leave the caster each tick, so that {@code count} of them are off within about {@link #SPREAD} ticks. */
    public static int perTick(int count) {
        return Math.max(1, Mth.ceil(count / (float) SPREAD));
    }

    /** Ticks a block flies from {@code from} to {@code pos}: longer for farther ones, between 6 and 20. */
    public static int flightTicks(Vec3 from, BlockPos pos) {
        return Mth.clamp((int) (from.distanceTo(Vec3.atCenterOf(pos)) * 0.8D), 6, 20);
    }

    private static void giveBack(MinecraftServer server, ServerLevel world, UUID caster, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (server.getPlayerList().getPlayer(caster) instanceof ServerPlayer owner && owner.level() == world) {
            if (!owner.getInventory().add(stack)) {
                owner.drop(stack, false);
            }
        } else {
            Block.popResource(world, pos, stack);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        PENDING.removeIf(p -> {
            ServerLevel world = server.getLevel(p.dimension());
            if (world == null) {
                return true;
            }
            if (world.getGameTime() < p.at()) {
                return false;
            }
            BlockState before = world.getBlockState(p.pos());
            boolean canSwap = p.replace() && !before.canBeReplaced() && !before.is(p.state().getBlock()) && !before.hasBlockEntity()
                    && before.getDestroySpeed(world, p.pos()) >= 0.0F && before.getDestroySpeed(world, p.pos()) < Shaping.MAX_HARDNESS;
            if (canSwap || !p.replace() && free(world, p.pos(), p.state())) {
                BlockState state = canSwap ? Shaping.keepShape(before, p.state()) : p.state();
                if (canSwap) {
                    if (p.taken()) {
                        giveBack(server, world, p.caster(), p.pos(), new ItemStack(before.getBlock().asItem()));
                    }
                    world.levelEvent(2001, p.pos(), Block.getId(before));
                }
                world.setBlock(p.pos(), state.canSurvive(world, p.pos()) ? state : p.state(), 3);
                p.entry().add(p.pos(), before, world.getBlockState(p.pos()));
                var sound = state.getSoundType();
                world.playSound(null, p.pos(), sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                Vec3 c = Vec3.atCenterOf(p.pos());
                world.sendParticles(GREEN, c.x, c.y, c.z, 4, 0.35D, 0.35D, 0.35D, 0.0D);
            } else if (p.taken()) {
                // it cannot stand there now: back to the caster (or dropped there)
                giveBack(server, world, p.caster(), p.pos(), new ItemStack(p.item()));
            }
            return true;
        });
    }

    // ---------------------------------------------------------------------
    // Undo and redo

    private static void remember(ServerPlayer player, Entry entry) {
        Deque<Entry> undo = UNDO.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        undo.push(entry);
        while (undo.size() > HISTORY) {
            undo.removeLast();
        }
        REDO.remove(player.getUUID());
    }

    /** Casts that {@code player} can undo now (for tests). */
    public static int undoable(Player player) {
        Deque<Entry> undo = UNDO.get(player.getUUID());
        return undo == null ? 0 : undo.size();
    }

    /** Undoes {@code player}'s last cast; returns how many blocks went back. */
    public static int undo(ServerPlayer player) {
        return step(player, UNDO, REDO, true);
    }

    /** Does again the last cast {@code player} undid; returns how many blocks. */
    public static int redo(ServerPlayer player) {
        return step(player, REDO, UNDO, false);
    }

    /**
     * Turns the last entry of {@code from} back ({@code back}: each block to what it was) or forth, and moves it to
     * {@code to}. Each block only if it is still what the cast left (or undid); out of creative the blocks set down are
     * taken from the inventory and those taken away given to it (one that is not in the inventory is left as it is).
     */
    private static int step(ServerPlayer player, Map<UUID, Deque<Entry>> from, Map<UUID, Deque<Entry>> to, boolean back) {
        if (kept(player)) {
            return 0;
        }
        Deque<Entry> stack = from.get(player.getUUID());
        if (stack == null || stack.isEmpty()) {
            player.displayClientMessage(Component.translatable(back ? "message.otherside.build.nothing_to_undo" : "message.otherside.build.nothing_to_redo")
                    .withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        Entry entry = stack.peek();
        ServerLevel world = player.serverLevel();
        if (entry.dimension != world.dimension()) {
            player.displayClientMessage(Component.translatable("message.otherside.build.other_world").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        stack.pop();
        boolean creative = player.getAbilities().instabuild;
        int done = 0;
        List<Change> changes;
        synchronized (entry) {
            changes = new ArrayList<>(entry.changes);
        }
        for (int i = back ? changes.size() - 1 : 0; back ? i >= 0 : i < changes.size(); i += back ? -1 : 1) {
            Change c = changes.get(i);
            BlockState expect = back ? c.after() : c.before();
            BlockState target = back ? c.before() : c.after();
            BlockState now = world.getBlockState(c.pos());
            if (now.getBlock() != expect.getBlock() || !player.mayBuild() || !world.mayInteract(player, c.pos())) {
                continue;
            }
            if (!creative && !target.isAir()) {
                Item need = target.getBlock().asItem();
                if (need == Items.AIR || player.getInventory().countItem(need) <= 0) {
                    continue; // nothing to set it down with
                }
                take(player, ItemStack.EMPTY, need, 1);
            }
            if (!creative && !now.isAir() && now.getBlock().asItem() != Items.AIR) {
                giveBack(player.server, world, player.getUUID(), c.pos(), new ItemStack(now.getBlock().asItem()));
            }
            world.setBlock(c.pos(), target, 3);
            world.levelEvent(2001, c.pos(), Block.getId(target.isAir() ? now : target));
            done++;
        }
        to.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>()).push(entry);
        world.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, back ? 0.7F : 1.3F);
        player.displayClientMessage(Component.translatable(back ? "message.otherside.build.undone" : "message.otherside.build.redone", done)
                .withStyle(ChatFormatting.GREEN), true);
        return done;
    }

    // ---------------------------------------------------------------------
    // Packets

    /** Client to server: a shape marked with all its corners, its options and modifiers. */
    public record Request(Shape shape, BuildShapes.Fill fill, BuildShapes.Action action, BuildShapes.Replace replace, List<BlockPos> points,
                          BuildShapes.Modifiers modifiers) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "build_request"));
        public static final StreamCodec<FriendlyByteBuf, Request> CODEC = CustomPacketPayload.codec(
                (r, buf) -> {
                    buf.writeVarInt(r.shape.ordinal());
                    buf.writeVarInt(r.fill.ordinal());
                    buf.writeVarInt(r.action.ordinal());
                    buf.writeVarInt(r.replace.ordinal());
                    buf.writeVarInt(r.points.size());
                    for (BlockPos pos : r.points) {
                        buf.writeBlockPos(pos);
                    }
                    r.modifiers.write(buf);
                },
                buf -> {
                    Shape shape = Shape.byIndex(buf.readVarInt());
                    BuildShapes.Fill fill = BuildShapes.Fill.byIndex(buf.readVarInt());
                    BuildShapes.Action action = BuildShapes.Action.byIndex(buf.readVarInt());
                    BuildShapes.Replace replace = BuildShapes.Replace.byIndex(buf.readVarInt());
                    int n = Math.min(4, buf.readVarInt());
                    List<BlockPos> points = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        points.add(buf.readBlockPos());
                    }
                    return new Request(shape, fill, action, replace, points, BuildShapes.Modifiers.read(buf));
                });

        @Override
        public Type<Request> type() {
            return TYPE;
        }

        public static void handle(Request request, IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                Building.request(player, request);
            }
        }
    }

    /** Server to client: blocks of {@code state} fly from {@code from} to {@code positions}, {@code perTick} leaving each tick. */
    public record Built(Vec3 from, int state, List<BlockPos> positions, int perTick) implements CustomPacketPayload {
        public static final Type<Built> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "built"));
        public static final StreamCodec<FriendlyByteBuf, Built> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVec3(p.from);
                    buf.writeVarInt(p.state);
                    buf.writeVarInt(p.positions.size());
                    for (BlockPos pos : p.positions) {
                        buf.writeBlockPos(pos);
                    }
                    buf.writeVarInt(p.perTick);
                },
                buf -> {
                    Vec3 from = buf.readVec3();
                    int state = buf.readVarInt();
                    int count = buf.readVarInt();
                    List<BlockPos> positions = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        positions.add(buf.readBlockPos());
                    }
                    return new Built(from, state, positions, buf.readVarInt());
                });

        @Override
        public Type<Built> type() {
            return TYPE;
        }
    }
}
