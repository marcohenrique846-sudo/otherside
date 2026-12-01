package com.marco.otherside.client.colossus;

import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusPayloads;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.world.ColossusBuild;
import com.marco.otherside.world.ColossusIsle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 1.79.0: building on the colossus, as this client does it: the blocks on it ({@link ColossusBuild} tells of them), drawn
 * going along with it; what of it the crosshair is on; using a hand there and breaking what was set down.
 */
public final class ColossusBuilding {

    /** What the crosshair is on: the cell of the trunk's frame, its face, the spot within it; {@code block}: one set down. */
    public record Aim(BlockPos cell, Direction face, Vec3 within, double distance, boolean block) {
    }

    private static final Long2ObjectLinkedOpenHashMap<BlockState> BLOCKS = new Long2ObjectLinkedOpenHashMap<>();
    private static final Long2ObjectLinkedOpenHashMap<List<AABB>> BOXES = new Long2ObjectLinkedOpenHashMap<>();
    @Nullable
    private static BlockPos breaking;
    private static float progress;
    private static int rest;

    private ColossusBuilding() {
    }

    /** The boxes of the block on the cell, for bumping into. */
    @Nullable
    public static List<AABB> boxes(int u, int y, int v) {
        return BOXES.isEmpty() ? null : BOXES.get(BlockPos.asLong(u, y, v));
    }

    @Nullable
    public static BlockState get(BlockPos cell) {
        return BLOCKS.get(cell.asLong());
    }

    public static void accept(ColossusPayloads.Blocks payload) {
        if (payload.full()) {
            BLOCKS.clear();
            BOXES.clear();
        }
        for (int i = 0; i < payload.cells().length; i++) {
            long cell = payload.cells()[i];
            BlockState state = payload.states()[i] == 0 ? null : Block.stateById(payload.states()[i]);
            if (state == null || state.isAir()) {
                BLOCKS.remove(cell);
                BOXES.remove(cell);
                continue;
            }
            BLOCKS.put(cell, state);
            List<AABB> boxes = ColossusBuild.boxesOf(state);
            if (boxes.isEmpty()) {
                BOXES.remove(cell);
            } else {
                BOXES.put(cell, boxes);
            }
        }
    }

    public static void onLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BLOCKS.clear();
        BOXES.clear();
        breaking = null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The crosshair
    // ---------------------------------------------------------------------------------------------------------------------

    /** The time the bodies stand at between ticks: where the colossus was when they were last carried. */
    public static long bodies(Minecraft mc) {
        return mc.level.getGameTime() - 1L;
    }

    /** How far the block being broken is worn (for the demo). */
    public static float worn() {
        return progress;
    }

    /** What of the colossus {@code player} looks at, nearer than anything of the world, or null. */
    @Nullable
    public static Aim aim(Minecraft mc, double time) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !ColossusIsle.here(mc.level) || player.isSpectator()) {
            return null;
        }
        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        ColossusParts.Posed trunk = ColossusParts.posed(time).get(ColossusParts.BODY);
        Vec3 from = trunk.toLocal(eye);
        Vec3 to = trunk.toLocal(eye.add(look.scale(reach)));
        Vec3 way = to.subtract(from).scale(1.0D / reach);
        // cell by cell along the way
        int x = Mth.floor(from.x);
        int y = Mth.floor(from.y);
        int z = Mth.floor(from.z);
        int sx = way.x > 0.0D ? 1 : -1;
        int sy = way.y > 0.0D ? 1 : -1;
        int sz = way.z > 0.0D ? 1 : -1;
        double dx = Math.abs(way.x) < 1.0E-9D ? Double.MAX_VALUE : Math.abs(1.0D / way.x);
        double dy = Math.abs(way.y) < 1.0E-9D ? Double.MAX_VALUE : Math.abs(1.0D / way.y);
        double dz = Math.abs(way.z) < 1.0E-9D ? Double.MAX_VALUE : Math.abs(1.0D / way.z);
        double tx = dx == Double.MAX_VALUE ? dx : (sx > 0 ? x + 1 - from.x : from.x - x) * dx;
        double ty = dy == Double.MAX_VALUE ? dy : (sy > 0 ? y + 1 - from.y : from.y - y) * dy;
        double tz = dz == Double.MAX_VALUE ? dz : (sz > 0 ? z + 1 - from.z : from.z - z) * dz;
        double t = 0.0D;
        Direction face = Direction.UP;
        Aim found = null;
        for (int step = 0; step < 64 && t <= reach; step++) {
            BlockPos cell = new BlockPos(x, y, z);
            BlockState state = get(cell);
            if (state != null) {
                VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                BlockHitResult hit = shape.clip(from, to, cell);
                if (hit != null) {
                    Vec3 within = hit.getLocation().subtract(Vec3.atLowerCornerOf(cell));
                    found = new Aim(cell, hit.getDirection(), within, from.distanceTo(hit.getLocation()), true);
                    break;
                }
            } else if (step > 0 && ColossusIsland.solid(x, y, z)) {
                Vec3 within = from.add(way.scale(t)).subtract(Vec3.atLowerCornerOf(cell));
                found = new Aim(cell, face, within, t, false);
                break;
            }
            if (tx < ty && tx < tz) {
                x += sx;
                t = tx;
                tx += dx;
                face = sx > 0 ? Direction.WEST : Direction.EAST;
            } else if (ty < tz) {
                y += sy;
                t = ty;
                ty += dy;
                face = sy > 0 ? Direction.DOWN : Direction.UP;
            } else {
                z += sz;
                t = tz;
                tz += dz;
                face = sz > 0 ? Direction.NORTH : Direction.SOUTH;
            }
        }
        if (found == null) {
            return null;
        }
        HitResult world = mc.hitResult;
        if (world != null && world.getType() != HitResult.Type.MISS && world.getLocation().distanceTo(eye) < found.distance()) {
            return null;
        }
        return found;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Hands
    // ---------------------------------------------------------------------------------------------------------------------

    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Aim aim = aim(mc, bodies(mc));
        if (aim == null) {
            return;
        }
        if (event.isUseItem()) {
            ItemStack held = mc.player.getItemInHand(event.getHand());
            // an empty hand or a thing in it works what was set down; a block can be set anywhere on its trunk
            if (!(held.getItem() instanceof BlockItem) && !aim.block()) {
                return;
            }
            use(event.getHand(), aim);
            event.setCanceled(true);
            event.setSwingHand(true);
        } else if (event.isAttack() && aim.block()) {
            event.setCanceled(true);
            event.setSwingHand(true);
        } else if (event.isPickBlock() && aim.block() && mc.player.getAbilities().instabuild && mc.gameMode != null) {
            ItemStack stack = new ItemStack(get(aim.cell()).getBlock());
            if (!stack.isEmpty()) {
                mc.player.getInventory().setPickedItem(stack);
                mc.gameMode.handleCreativeModeItemAdd(mc.player.getItemInHand(InteractionHand.MAIN_HAND),
                        36 + mc.player.getInventory().selected);
            }
            event.setCanceled(true);
        }
    }

    /** Asks the server to use the hand on what is aimed at. */
    public static void use(InteractionHand hand, Aim aim) {
        PacketDistributor.sendToServer(new ColossusPayloads.Use(hand == InteractionHand.OFF_HAND ? 1 : 0, aim.cell().asLong(),
                aim.face().get3DDataValue(), (float) aim.within().x, (float) aim.within().y, (float) aim.within().z));
    }

    /** Breaking what was set down: holding the attack key wears at it as at any block. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !ColossusIsle.here(mc.level)) {
            breaking = null;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (rest > 0) {
            rest--;
        }
        Aim aim = mc.screen == null && mc.options.keyAttack.isDown() ? aim(mc, bodies(mc)) : null;
        if (aim == null || !aim.block()) {
            breaking = null;
            progress = 0.0F;
            return;
        }
        if (!aim.cell().equals(breaking)) {
            breaking = aim.cell();
            progress = 0.0F;
        }
        if (rest > 0) {
            return;
        }
        BlockState state = get(aim.cell());
        if (player.getAbilities().instabuild) {
            progress = 1.0F;
        } else {
            progress += state.getDestroyProgress(player, mc.level, player.blockPosition());
            if (player.tickCount % 4 == 0) {
                SoundType sound = state.getSoundType();
                mc.getSoundManager().play(new SimpleSoundInstance(sound.getHitSound(), SoundSource.BLOCKS,
                        (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F, mc.level.random, aim_at(mc, aim.cell())));
            }
        }
        player.swing(InteractionHand.MAIN_HAND);
        if (progress >= 1.0F) {
            burst(mc, aim.cell(), state);
            PacketDistributor.sendToServer(new ColossusPayloads.Break(aim.cell().asLong()));
            progress = 0.0F;
            rest = 6;
        }
    }

    private static BlockPos aim_at(Minecraft mc, BlockPos cell) {
        return BlockPos.containing(ColossusWalk.frame(mc.level.getGameTime())
                .toWorld(cell.getX() + 0.5D, cell.getY() + 0.5D, cell.getZ() + 0.5D));
    }

    private static void burst(Minecraft mc, BlockPos cell, BlockState state) {
        Vec3 at = ColossusWalk.frame(mc.level.getGameTime())
                .toWorld(cell.getX() + 0.5D, cell.getY() + 0.5D, cell.getZ() + 0.5D);
        BlockParticleOption bits = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < 24; i++) {
            mc.level.addParticle(bits, at.x + mc.level.random.nextDouble() - 0.5D, at.y + mc.level.random.nextDouble() - 0.5D,
                    at.z + mc.level.random.nextDouble() - 0.5D, 0.0D, 0.0D, 0.0D);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------------------------------------------------------

    static void render(RenderLevelStageEvent event, ColossusWalk.Frame frame) {
        Minecraft mc = Minecraft.getInstance();
        double time = ColossusRenderer.time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        Aim aim = mc.options.hideGui ? null : aim(mc, time);
        boolean outline = aim != null && (aim.block() || mc.player.getMainHandItem().getItem() instanceof BlockItem
                || mc.player.getOffhandItem().getItem() instanceof BlockItem);
        if (BLOCKS.isEmpty() && !outline) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        ColossusRenderer.frame(pose, frame, camera);
        Vec3 eye = frame.toLocal(camera);
        for (Long2ObjectMap.Entry<BlockState> entry : BLOCKS.long2ObjectEntrySet()) {
            BlockPos cell = BlockPos.of(entry.getLongKey());
            if (cell.distToCenterSqr(eye) > 200.0D * 200.0D) {
                continue;
            }
            BlockState state = entry.getValue();
            pose.pushPose();
            pose.translate(cell.getX(), cell.getY(), cell.getZ());
            mc.getBlockRenderer().renderSingleBlock(state, pose, buffers,
                    LightTexture.pack(state.getLightEmission(), 15), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
        buffers.endBatch();
        if (outline) {
            BlockPos cell = aim.cell();
            BlockState state = get(cell);
            AABB box = new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);
            if (state != null) {
                VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                box = shape.isEmpty() ? box : shape.bounds();
            }
            box = box.move(cell.getX(), cell.getY(), cell.getZ()).inflate(0.004D);
            LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), box, 0.0F, 0.0F, 0.0F, 0.45F);
            buffers.endBatch(RenderType.lines());
            if (state != null && progress > 0.0F && cell.equals(breaking)) {
                crack(pose, buffers, box.inflate(0.002D), Math.min(9, (int) (progress * 10.0F)));
            }
        }
        pose.popPose();
    }

    private static void crack(PoseStack pose, MultiBufferSource.BufferSource buffers, AABB box, int stage) {
        TextureAtlasSprite t = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.withDefaultNamespace("block/destroy_stage_" + stage));
        RenderType type = RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer out = buffers.getBuffer(type);
        PoseStack.Pose p = pose.last();
        float[] u = {t.getU0(), t.getU0(), t.getU1(), t.getU1()};
        float[] v = {t.getV0(), t.getV1(), t.getV1(), t.getV0()};
        for (Direction d : Direction.values()) {
            float[] c = ColossusMesh.corners(d, (float) box.minX, (float) box.minY, (float) box.minZ, (float) box.maxX,
                    (float) box.maxY, (float) box.maxZ);
            for (int n = 0; n < 4; n++) {
                out.addVertex(p, c[n * 3], c[n * 3 + 1], c[n * 3 + 2]).setColor(0xD0FFFFFF).setUv(u[n], v[n])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.pack(0, 15))
                        .setNormal(p, d.getStepX(), d.getStepY(), d.getStepZ());
            }
        }
        buffers.endBatch(type);
    }
}
