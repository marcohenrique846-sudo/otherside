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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Building ({@link Spell#BUILD}), the advanced utility spell: the block in the caster's hand (or the first one on their
 * hotbar) flies out of them block by block and builds a {@link Shape}: a wall facing them or a floor where they look, a
 * bridge ahead of them at their feet, or a staircase climbing ahead. Its size grows with the level ({@link Spell#power}:
 * 5, 7, 9). Sneaking and casting changes the shape (free). Each block is taken from the inventory when cast (none in
 * creative) and set down when it lands; one that cannot be set down then (the place got filled, it cannot stand there)
 * goes back to the caster. Only air and what plants or liquids fill is built over, never where a creature stands nor
 * where the caster may not build; blocks that hold things or are two blocks tall are not used.
 */
public final class Building {

    /** How far the caster can aim a wall or a floor. */
    public static final double RANGE = 24.0D;
    /** The bridge is this many times as long as the spell's size, three blocks wide; the staircase is three wide. */
    public static final int BRIDGE_LENGTH = 3;
    public static final int WIDTH = 3;
    /** Ticks the building is spread over (the blocks leave the caster one after the other). */
    private static final int SPREAD = 30;
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.5F, 0.95F, 0.65F), 1.0F);

    /**
     * What the spell does, its mode (1.58.0: the four shapes it builds and the four helpers that were spells of their own,
     * see {@link Shaping}). Each mode has its own mana cost; the size grows with the spell's level as before.
     */
    public enum Shape {
        WALL("wall", net.minecraft.world.item.Items.BRICKS, 30),
        FLOOR("floor", net.minecraft.world.item.Items.SMOOTH_STONE_SLAB, 30),
        BRIDGE("bridge", net.minecraft.world.item.Items.OAK_PLANKS, 30),
        STAIRS("stairs", net.minecraft.world.item.Items.STONE_BRICK_STAIRS, 30),
        CUBE("cube", net.minecraft.world.item.Items.IRON_PICKAXE, 20),
        TUNNEL("tunnel", net.minecraft.world.item.Items.MINECART, 20),
        SWAP("swap", net.minecraft.world.item.Items.BRUSH, 15),
        FLATTEN("flatten", net.minecraft.world.item.Items.IRON_SHOVEL, 60);

        public final String id;
        public final Item icon;
        public final int mana;

        Shape(String id, Item icon, int mana) {
            this.id = id;
            this.icon = icon;
            this.mana = mana;
        }

        public String nameKey() {
            return "build.otherside.shape." + this.id;
        }

        public String descKey() {
            return "build.otherside.shape." + this.id + ".desc";
        }

        /** Whether it builds with the block in hand (the first four), rather than digging or levelling. */
        public boolean builds() {
            return this.ordinal() <= STAIRS.ordinal();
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
    /** Blocks flying to their place: set down at {@code at}. */
    private static final List<Pending> PENDING = new ArrayList<>();

    private record Pending(ResourceKey<Level> dimension, BlockPos pos, BlockState state, long at, UUID caster, Item item, boolean taken) {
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

    /** The next mode for {@code player} (sneaking and casting). */
    public static void cycle(ServerPlayer player) {
        choose(player, shape(player).next());
    }

    /** {@code player} picked {@code shape} (on the wheel, or in turn): it says so, and the HUD shows it. */
    public static void choose(ServerPlayer player, Shape shape) {
        setShape(player, shape);
        player.displayClientMessage(Component.translatable("message.otherside.build.shape", Component.translatable(shape.nameKey()))
                .withStyle(ChatFormatting.GREEN), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.4F);
        Magic.sync(player);
    }

    /** Casts the spell in {@code player}'s mode; returns how many blocks went (0: none, and it says why). */
    public static int cast(ServerPlayer player, int level) {
        return switch (shape(player)) {
            case CUBE -> Shaping.excavate(player, level, false);
            case TUNNEL -> Shaping.excavate(player, level, true);
            case SWAP -> Shaping.swap(player, level);
            case FLATTEN -> Shaping.flatten(player, level);
            default -> build(player, level);
        };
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

    /**
     * Where {@code shape} of size {@code size} goes for {@code player} (null: they look at nothing near enough), in the
     * order it is built: a wall from the bottom up, a floor from the middle out, a bridge and a staircase from the
     * caster away.
     */
    @Nullable
    public static List<BlockPos> plan(ServerPlayer player, Shape shape, int size) {
        Direction ahead = player.getDirection();
        Direction right = ahead.getClockWise();
        List<BlockPos> plan = new ArrayList<>();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.01D, player.getZ());
        switch (shape) {
            case WALL, FLOOR -> {
                Vec3 eye = player.getEyePosition();
                HitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(RANGE)), ClipContext.Block.OUTLINE,
                        ClipContext.Fluid.NONE, player));
                if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
                    return null;
                }
                BlockPos base = block.getBlockPos().relative(block.getDirection());
                int half = size / 2;
                if (shape == Shape.WALL) {
                    for (int y = 0; y < size; y++) {
                        for (int s = -half; s <= half; s++) {
                            plan.add(base.relative(right, s).above(y));
                        }
                    }
                    BlockPos low = base;
                    plan.sort(Comparator.<BlockPos>comparingInt(p -> p.getY()).thenComparingInt(p -> p.distManhattan(low)));
                } else {
                    for (int a = -half; a <= half; a++) {
                        for (int s = -half; s <= half; s++) {
                            plan.add(base.relative(ahead, a).relative(right, s));
                        }
                    }
                    plan.sort(Comparator.comparingDouble(p -> p.distSqr(base)));
                }
            }
            case BRIDGE -> {
                BlockPos start = feet.below();
                for (int a = 1; a <= size * BRIDGE_LENGTH; a++) {
                    for (int s = -WIDTH / 2; s <= WIDTH / 2; s++) {
                        plan.add(start.relative(ahead, a).relative(right, s));
                    }
                }
            }
            case STAIRS -> {
                for (int step = 0; step < size; step++) {
                    for (int s = -WIDTH / 2; s <= WIDTH / 2; s++) {
                        plan.add(feet.relative(ahead, step + 1).relative(right, s).above(step));
                    }
                }
            }
        }
        return plan;
    }

    /** The block set down at {@code pos}: stairs face the way the caster looks (so a staircase climbs ahead). */
    private static BlockState placed(Block block, Direction ahead) {
        BlockState state = block.defaultBlockState();
        if (block instanceof StairBlock) {
            state = state.setValue(StairBlock.FACING, ahead);
        }
        return state;
    }

    /** Whether {@code state} can be set down at {@code pos} now. */
    private static boolean free(ServerLevel world, BlockPos pos, BlockState state) {
        return world.isInWorldBounds(pos) && world.isLoaded(pos) && world.getBlockState(pos).canBeReplaced() && state.canSurvive(world, pos)
                && world.isUnobstructed(state, pos, CollisionContext.empty());
    }

    /**
     * Builds {@code player}'s shape at spell level {@code level}: the blocks taken (as many as they have; all in
     * creative) and sent flying to their places. Returns how many went (0: nothing built, and it says why).
     */
    public static int build(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        ItemStack held = blocks(player);
        if (held.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.build.no_block").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        Item item = held.getItem();
        Block block = ((BlockItem) item).getBlock();
        Shape shape = shape(player);
        List<BlockPos> plan = plan(player, shape, Math.round(Spell.BUILD.power(level)));
        if (plan == null) {
            player.displayClientMessage(Component.translatable("message.otherside.build.far", (int) RANGE).withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        BlockState state = placed(block, player.getDirection());
        boolean creative = player.getAbilities().instabuild;
        int have = creative ? Integer.MAX_VALUE : player.getInventory().countItem(item);
        List<BlockPos> going = new ArrayList<>();
        for (BlockPos pos : plan) {
            if (going.size() >= have) {
                break;
            }
            if (player.mayBuild() && world.mayInteract(player, pos) && free(world, pos, state)) {
                going.add(pos.immutable());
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
            PENDING.add(new Pending(world.dimension(), pos, state, now + i / perTick + flightTicks(from, pos), player.getUUID(), item, !creative));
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
            player.displayClientMessage(Component.translatable("message.otherside.build.built", going.size(), Component.translatable(shape.nameKey()))
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return going.size();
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

    /** How many blocks leave the caster each tick, so that {@code count} of them are off within about {@link #SPREAD} ticks. */
    public static int perTick(int count) {
        return Math.max(1, Mth.ceil(count / (float) SPREAD));
    }

    /** Ticks a block flies from {@code from} to {@code pos}: longer for farther ones, between 6 and 20. */
    public static int flightTicks(Vec3 from, BlockPos pos) {
        return Mth.clamp((int) (from.distanceTo(Vec3.atCenterOf(pos)) * 0.8D), 6, 20);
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
            if (free(world, p.pos(), p.state())) {
                world.setBlock(p.pos(), p.state(), 3);
                var sound = p.state().getSoundType();
                world.playSound(null, p.pos(), sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                Vec3 c = Vec3.atCenterOf(p.pos());
                world.sendParticles(GREEN, c.x, c.y, c.z, 4, 0.35D, 0.35D, 0.35D, 0.0D);
            } else if (p.taken()) {
                // it cannot stand there now: back to the caster (or dropped there)
                ItemStack back = new ItemStack(p.item());
                if (server.getPlayerList().getPlayer(p.caster()) instanceof ServerPlayer owner && owner.level() == world) {
                    if (!owner.getInventory().add(back)) {
                        owner.drop(back, false);
                    }
                } else {
                    Block.popResource(world, p.pos(), back);
                }
            }
            return true;
        });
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
