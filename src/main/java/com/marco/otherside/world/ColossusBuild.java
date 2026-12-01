package com.marco.otherside.world;

import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusPayloads;
import com.marco.otherside.colossus.ColossusRide;
import com.marco.otherside.colossus.ColossusWalk;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 1.79.0: blocks set down on the colossus. They are real blocks, kept in a plot far out in the empty sky of its world (a
 * cell of the trunk's frame at (u, y, v) lies at ({@link #PLOT} + u, y, {@link #PLOT} + v)), so they behave as blocks do:
 * stairs turn the way one faces, chests keep what is put in them, doors open. The client draws them carried along on the
 * colossus and bumps into them there. What one does to them there is done to them here:
 * <ul>
 * <li>a hand used on a cell is used on the block in the plot (with the colossus's own cells stood in for round it, so
 * that there is something to rest against);</li>
 * <li>items and orbs that appear in the plot, and its sounds, come out where the colossus is;</li>
 * <li>a player may keep open a chest or a table there while near it on the colossus ({@code mixin.core.ColossusReachMixin}).</li>
 * </ul>
 */
public final class ColossusBuild extends SavedData {

    /** Where the plot lies (x and z). */
    public static final int PLOT = 1_000_000;
    /** The cells of the trunk's frame one may build in. */
    public static final int REACH_U = 118;
    public static final int MIN_Y = 30;
    public static final int MAX_Y = 330;
    public static final int MIN_V = -180;
    public static final int MAX_V = 120;
    /** The most blocks it will bear. */
    public static final int MOST = 8000;
    /** How far round what was used the plot is looked over for what changed. */
    private static final int AROUND = 3;
    private static final String NAME = "otherside_colossus_blocks";

    /** Where the client takes the blocks to. */
    public static Consumer<ColossusPayloads.Blocks> clientSync = p -> {
    };

    /** The blocks on it, by cell (as {@link BlockPos#asLong} of the trunk's frame). */
    private final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<List<AABB>> boxes = new Long2ObjectLinkedOpenHashMap<>();

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) -> {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(ColossusPayloads.Blocks.TYPE, ColossusPayloads.Blocks.CODEC, (p, c) -> clientSync.accept(p));
            registrar.playToServer(ColossusPayloads.Use.TYPE, ColossusPayloads.Use.CODEC, (p, c) -> {
                if (c.player() instanceof ServerPlayer player && p.face() >= 0 && p.face() < 6) {
                    use(player, p.hand() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, BlockPos.of(p.pos()),
                            Direction.from3DDataValue(p.face()), new Vec3(p.x(), p.y(), p.z()));
                }
            });
            registrar.playToServer(ColossusPayloads.Break.TYPE, ColossusPayloads.Break.CODEC, (p, c) -> {
                if (c.player() instanceof ServerPlayer player) {
                    broke(player, BlockPos.of(p.pos()));
                }
            });
        });
        // what drops in the plot falls where the colossus is
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (!event.getLevel().isClientSide && (event.getEntity() instanceof ItemEntity || event.getEntity() instanceof ExperienceOrb
                    || event.getEntity() instanceof PrimedTnt) && ColossusIsle.here(event.getLevel()) && inPlot(event.getEntity().blockPosition())) {
                Vec3 at = event.getEntity().position();
                Vec3 to = ColossusWalk.frame(event.getLevel().getGameTime()).toWorld(at.x - PLOT, at.y, at.z - PLOT);
                event.getEntity().setPos(to.x, to.y + 0.1D, to.z);
            }
        });
        // a blast on the colossus breaks what is built where it comes (and not the world's ground beneath it)
        NeoForge.EVENT_BUS.addListener((ExplosionEvent.Detonate event) -> {
            if (event.getLevel() instanceof ServerLevel level && ColossusIsle.here(level)) {
                bombed(level, event.getExplosion().center(), event.getExplosion().radius(), event.getAffectedBlocks());
            }
        });
        // and what sounds there is heard there
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> {
            Level level = event.getLevel();
            Vec3 at = event.getPosition();
            if (!level.isClientSide && event.getSound() != null && ColossusIsle.here(level) && inPlot(BlockPos.containing(at))) {
                event.setCanceled(true);
                Vec3 to = ColossusWalk.frame(level.getGameTime()).toWorld(at.x - PLOT, at.y, at.z - PLOT);
                level.playSound(null, to.x, to.y, to.z, event.getSound(), event.getSource(), event.getNewVolume(), event.getNewPitch());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> sync(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> sync(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> sync(event.getEntity()));
        // what changes of itself (a door shut by redstone, a crop grown, a block that fell off)
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == ColossusIsle.LEVEL && level.getGameTime() % 5 == 0) {
                of(level).look(level);
            }
        });
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The plot
    // ---------------------------------------------------------------------------------------------------------------------

    public static BlockPos plot(BlockPos cell) {
        return cell.offset(PLOT, 0, PLOT);
    }

    public static BlockPos cellOf(BlockPos plot) {
        return plot.offset(-PLOT, 0, -PLOT);
    }

    public static boolean inPlot(BlockPos pos) {
        return Math.abs(pos.getX() - PLOT) < 1000 && Math.abs(pos.getZ() - PLOT) < 1000;
    }

    public static boolean allowed(BlockPos cell) {
        return Math.abs(cell.getX()) <= REACH_U && cell.getY() >= MIN_Y && cell.getY() <= MAX_Y && cell.getZ() >= MIN_V
                && cell.getZ() <= MAX_V;
    }

    /** Whether {@code player} is near enough the cell, where it is on the colossus now, to use it. */
    public static boolean reaches(Player player, BlockPos cell, double extra) {
        Vec3 at = ColossusWalk.frame(player.level().getGameTime())
                .toWorld(cell.getX() + 0.5D, cell.getY() + 0.5D, cell.getZ() + 0.5D);
        double most = player.blockInteractionRange() + extra + 1.0D;
        return player.getEyePosition().distanceToSqr(at) < most * most;
    }

    public static ColossusBuild of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(ColossusBuild::new,
                (tag, registries) -> load(level, tag)), NAME);
    }

    private static ColossusBuild load(ServerLevel level, CompoundTag tag) {
        ColossusBuild out = new ColossusBuild();
        for (long cell : tag.getLongArray("Cells")) {
            BlockState state = level.getBlockState(plot(BlockPos.of(cell)));
            if (!state.isAir()) {
                out.keep(cell, state);
            }
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Cells", this.blocks.keySet().toLongArray());
        return tag;
    }

    /** The block on the cell, or null. */
    public BlockState get(BlockPos cell) {
        return this.blocks.get(cell.asLong());
    }

    public int count() {
        return this.blocks.size();
    }

    /** The boxes of the blocks on it, as bodies bump into them. */
    public ColossusRide.Built built() {
        return this.boxes.isEmpty() ? ColossusRide.Built.NOTHING : (u, y, v) -> this.boxes.get(BlockPos.asLong(u, y, v));
    }

    /** The boxes of a block within its cell. */
    public static List<AABB> boxesOf(BlockState state) {
        return state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs();
    }

    private void keep(long cell, BlockState state) {
        this.blocks.put(cell, state);
        List<AABB> boxes = boxesOf(state);
        if (boxes.isEmpty()) {
            this.boxes.remove(cell);
        } else {
            this.boxes.put(cell, boxes);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Using and breaking
    // ---------------------------------------------------------------------------------------------------------------------

    /** A hand of {@code player} used on the face {@code face} of the cell, at the spot {@code within} it. */
    public static InteractionResult use(ServerPlayer player, InteractionHand hand, BlockPos cell, Direction face, Vec3 within) {
        ServerLevel level = player.serverLevel();
        if (!ColossusIsle.here(level) || player.isSpectator() || !allowed(cell) || !reaches(player, cell, 2.5D)) {
            return InteractionResult.FAIL;
        }
        ColossusBuild data = of(level);
        boolean onBlock = data.get(cell) != null;
        if (!onBlock && !ColossusIsland.solid(cell.getX(), cell.getY(), cell.getZ())) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean block = held.getItem() instanceof BlockItem;
        if (!onBlock && !block) {
            return InteractionResult.PASS;
        }
        Block placing = block ? ((BlockItem) held.getItem()).getBlock() : Blocks.AIR;
        // sand would fall off it, and a bed would take its sleeper out to the plot
        if (placing instanceof FallingBlock || placing instanceof BedBlock
                || onBlock && data.get(cell).getBlock() instanceof BedBlock) {
            player.displayClientMessage(Component.translatable("message.otherside.colossus.cannot"), true);
            return InteractionResult.FAIL;
        }
        if (block && data.count() >= MOST) {
            player.displayClientMessage(Component.translatable("message.otherside.colossus.full"), true);
            return InteractionResult.FAIL;
        }
        BlockPos at = plot(cell);
        data.standIn(level, cell);
        Map<BlockPos, BlockState> before = around(level, at);
        ItemStack kind = held.copyWithCount(1);
        float yaw = player.getYRot();
        InteractionResult result;
        try {
            // facing, as the block sees it, in the colossus's own frame
            player.setYRot(yaw - (float) Math.toDegrees(ColossusWalk.frame(level.getGameTime()).yaw()));
            result = player.gameMode.useItemOn(player, level, held, hand, new BlockHitResult(Vec3.atLowerCornerOf(at).add(within),
                    face, at, false));
        } finally {
            player.setYRot(yaw);
        }
        data.settle(level, player, before, kind);
        return result;
    }

    /** {@code player} has broken the block on the cell. */
    public static boolean broke(ServerPlayer player, BlockPos cell) {
        ServerLevel level = player.serverLevel();
        if (!ColossusIsle.here(level) || player.isSpectator() || !allowed(cell) || !reaches(player, cell, 2.5D)) {
            return false;
        }
        ColossusBuild data = of(level);
        BlockState state = data.get(cell);
        if (state == null) {
            return false;
        }
        BlockPos at = plot(cell);
        data.standIn(level, cell);
        Map<BlockPos, BlockState> before = around(level, at);
        boolean done = player.gameMode.destroyBlock(at);
        data.settle(level, player, before, ItemStack.EMPTY);
        if (done) {
            Vec3 seen = ColossusWalk.frame(level.getGameTime())
                    .toWorld(cell.getX() + 0.5D, cell.getY() + 0.5D, cell.getZ() + 0.5D);
            SoundType sound = state.getSoundType();
            level.playSound(null, seen.x, seen.y, seen.z, sound.getBreakSound(), SoundSource.BLOCKS,
                    (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        }
        return done;
    }

    /**
     * A blast of {@code radius} at {@code center} (in the world): the blocks set down on the colossus round that spot are
     * broken (those that would give way) and their drops fall there; the world's own blocks under it are left whole.
     */
    public static void bombed(ServerLevel level, Vec3 center, float radius, List<BlockPos> world) {
        ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime());
        Vec3 at = frame.toLocal(center);
        var body = ColossusParts.posed(level.getGameTime()).get(ColossusParts.BODY).bounds();
        if (!body.inflate(radius).contains(center)) {
            return;
        }
        world.clear();
        ColossusBuild data = of(level);
        double reach = radius * 1.1D;
        for (long key : data.blocks.keySet().toLongArray()) {
            BlockPos cell = BlockPos.of(key);
            double dist = Math.sqrt(cell.distToCenterSqr(at.x, at.y, at.z));
            if (dist > reach) {
                continue;
            }
            BlockPos in = plot(cell);
            BlockState state = level.getBlockState(in);
            float resistance = state.getBlock().getExplosionResistance();
            double power = radius * (1.0D - dist / reach) * (0.7D + level.random.nextDouble() * 0.6D) + 0.4D;
            if (!state.isAir() && state.getDestroySpeed(level, in) >= 0.0F && resistance * 0.3D + 0.3D < power) {
                level.destroyBlock(in, level.random.nextFloat() < 0.3F);
            }
        }
        data.look(level);
    }

    /** Where the colossus is solid round a cell, a block stands in for it in the plot. */
    private void standIn(ServerLevel level, BlockPos cell) {
        BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    near.set(cell.getX() + x, cell.getY() + y, cell.getZ() + z);
                    var material = ColossusParts.shape(ColossusParts.BODY).get(near.getX(), near.getY(), near.getZ());
                    if (material != null && material.solid() && !this.blocks.containsKey(near.asLong())
                            && level.getBlockState(plot(near)).isAir()) {
                        level.setBlock(plot(near), material.mirror(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    private static Map<BlockPos, BlockState> around(ServerLevel level, BlockPos at) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-AROUND, -AROUND, -AROUND), at.offset(AROUND, AROUND, AROUND))) {
            out.put(pos.immutable(), level.getBlockState(pos));
        }
        return out;
    }

    /** After the plot was used: what appeared is on the colossus now, what went is gone, and a stand-in changed is put back. */
    private void settle(ServerLevel level, ServerPlayer player, Map<BlockPos, BlockState> before, ItemStack used) {
        Map<Long, BlockState> changed = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> entry : before.entrySet()) {
            BlockPos at = entry.getKey();
            BlockPos cell = cellOf(at);
            long key = cell.asLong();
            BlockState was = entry.getValue();
            BlockState now = level.getBlockState(at);
            BlockState known = this.blocks.get(key);
            if (known != null) {
                if (now.isAir()) {
                    this.remove(level, key, changed);
                } else if (now != known) {
                    this.keep(key, now);
                    changed.put(key, now);
                }
            } else if (now != was) {
                if (!was.isAir() || !allowed(cell)) {
                    level.setBlock(at, was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                } else if (this.inside(level, player, cell, now)) {
                    // not into oneself: taken back
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (!used.isEmpty() && !player.getAbilities().instabuild) {
                        player.getInventory().placeItemBackInInventory(used.copy());
                    }
                } else if (!now.isAir()) {
                    this.add(level, key, now, changed);
                    SoundType sound = now.getSoundType();
                    player.playNotifySound(sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F,
                            sound.getPitch() * 0.8F);
                }
            }
        }
        this.send(level, changed);
    }

    private boolean inside(ServerLevel level, ServerPlayer player, BlockPos cell, BlockState state) {
        var trunk = ColossusParts.posed(level.getGameTime()).get(ColossusParts.BODY);
        AABB body = player.getBoundingBox().deflate(0.12D);
        for (AABB box : boxesOf(state)) {
            if (ColossusRide.cell(trunk.world(), cell.getX(), cell.getY(), cell.getZ(), box).intersects(body)) {
                return true;
            }
        }
        return false;
    }

    private void add(ServerLevel level, long key, BlockState state, Map<Long, BlockState> changed) {
        ChunkPos chunk = new ChunkPos(plot(BlockPos.of(key)));
        level.setChunkForced(chunk.x, chunk.z, true);
        this.keep(key, state);
        changed.put(key, state);
        this.setDirty();
    }

    private void remove(ServerLevel level, long key, Map<Long, BlockState> changed) {
        this.blocks.remove(key);
        this.boxes.remove(key);
        changed.put(key, Blocks.AIR.defaultBlockState());
        this.setDirty();
        ChunkPos chunk = new ChunkPos(plot(BlockPos.of(key)));
        for (long other : this.blocks.keySet()) {
            if (new ChunkPos(plot(BlockPos.of(other))).equals(chunk)) {
                return;
            }
        }
        level.setChunkForced(chunk.x, chunk.z, false);
    }

    /** Looks over the blocks on it for what changed of itself. */
    public void look(ServerLevel level) {
        if (this.blocks.isEmpty()) {
            return;
        }
        Map<Long, BlockState> changed = new HashMap<>();
        for (long key : this.blocks.keySet().toLongArray()) {
            BlockPos cell = BlockPos.of(key);
            BlockState now = level.getBlockState(plot(cell));
            if (now.isAir()) {
                this.remove(level, key, changed);
                continue;
            }
            if (now != this.blocks.get(key)) {
                this.keep(key, now);
                changed.put(key, now);
            }
            // what spread or was pushed out beside it
            for (Direction d : Direction.values()) {
                BlockPos next = cell.relative(d);
                if (this.blocks.containsKey(next.asLong()) || !allowed(next)
                        || ColossusIsland.solid(next.getX(), next.getY(), next.getZ())) {
                    continue;
                }
                BlockState beside = level.getBlockState(plot(next));
                if (!beside.isAir() && !beside.is(Blocks.MOVING_PISTON) && this.count() < MOST) {
                    this.add(level, next.asLong(), beside, changed);
                }
            }
        }
        this.send(level, changed);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Telling the clients
    // ---------------------------------------------------------------------------------------------------------------------

    private static ColossusPayloads.Blocks payload(boolean full, Map<Long, BlockState> blocks) {
        long[] cells = new long[blocks.size()];
        int[] states = new int[blocks.size()];
        int i = 0;
        for (Map.Entry<Long, BlockState> e : blocks.entrySet()) {
            cells[i] = e.getKey();
            states[i++] = e.getValue().isAir() ? 0 : Block.getId(e.getValue());
        }
        return new ColossusPayloads.Blocks(full, cells, states);
    }

    private static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    private void send(ServerLevel level, Map<Long, BlockState> changed) {
        if (!changed.isEmpty()) {
            ColossusPayloads.Blocks payload = payload(false, changed);
            for (ServerPlayer player : new ArrayList<>(level.players())) {
                send(player, payload);
            }
        }
    }

    /** Tells a player who has come to the isle all that is on the colossus. */
    private static void sync(Player player) {
        if (player instanceof ServerPlayer p && p.serverLevel().dimension() == ColossusIsle.LEVEL) {
            send(p, payload(true, of(p.serverLevel()).blocks));
        }
    }
}
