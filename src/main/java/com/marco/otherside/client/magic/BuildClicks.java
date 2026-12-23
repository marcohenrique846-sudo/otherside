package com.marco.otherside.client.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.BuildShapes;
import com.marco.otherside.magic.Building;
import com.marco.otherside.magic.MagicPayloads;
import com.marco.otherside.magic.Spell;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.61.0: marking Building's shapes on the client, after the Effortless Building mod. With a marked shape chosen, each
 * tap of the cast key sets the next corner ({@link BuildShapes#pick}); sneaking and tapping lets go of the corners. A
 * ghost of the blocks follows the look (green to build, gold to dig, blue to swap), with a line under the crosshair
 * telling the shape, the corner to set, its size, its blocks and its mana. The last tap sends it ({@link Building.Request}).
 * The options and modifiers chosen on the wheel ({@link BuildModeScreen}) live here; Ctrl+Z and Ctrl+Y undo and redo.
 */
public final class BuildClicks {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "build_preview");
    public static final KeyMapping UNDO_KEY = new KeyMapping("key.otherside.build_undo", KeyConflictContext.IN_GAME, KeyModifier.CONTROL,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.otherside");
    public static final KeyMapping REDO_KEY = new KeyMapping("key.otherside.build_redo", KeyConflictContext.IN_GAME, KeyModifier.CONTROL,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, "key.categories.otherside");

    // the options and modifiers (kept until the game closes)
    public static BuildShapes.Fill fill = BuildShapes.Fill.FULL;
    public static BuildShapes.Action action = BuildShapes.Action.BUILD;
    public static BuildShapes.Replace replace = BuildShapes.Replace.AIR;
    public static boolean mirrorX;
    public static boolean mirrorZ;
    public static boolean radial;
    public static int array = 1;
    public static BlockPos center = BlockPos.ZERO;
    public static Direction arrayDir = Direction.NORTH;

    /** The corners set so far. */
    private static final List<BlockPos> MARKED = new ArrayList<>();
    @Nullable
    private static Building.Shape markedFor;
    /** The preview: the corner the next tap would set, and the blocks the shape would take with it. */
    @Nullable
    private static BlockPos candidate;
    private static List<BlockPos> preview = List.of();
    private static Set<BlockPos> previewSet = Set.of();
    private static boolean tooBig;

    private BuildClicks() {
    }

    public static BuildShapes.Modifiers modifiers() {
        return new BuildShapes.Modifiers(mirrorX, mirrorZ, radial, array, center, arrayDir);
    }

    /** The fill used for {@code shape}: what was chosen, if the shape takes it. */
    public static BuildShapes.Fill fillFor(Building.Shape shape) {
        if (!shape.fills || fill == BuildShapes.Fill.SKELETON && !shape.skeleton()) {
            return BuildShapes.Fill.FULL;
        }
        return fill;
    }

    /** Puts the modifiers' centre (and the array's way) where the player stands, looking. */
    public static void centerHere() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            center = mc.player.blockPosition();
            arrayDir = mc.player.getDirection();
        }
    }

    static Building.Shape shape() {
        MagicPayloads.Sync state = MagicClient.state();
        return Building.Shape.byIndex(state == null ? 0 : state.buildMode());
    }

    /** Whether Building is the chosen spell and its shape is marked with taps. */
    static boolean active() {
        MagicPayloads.Sync state = MagicClient.state();
        return MagicClient.unlocked() && state != null && Spell.byIndex(state.selected()) == Spell.BUILD && state.levels()[Spell.BUILD.ordinal()] > 0
                && shape().marked();
    }

    static int level() {
        MagicPayloads.Sync state = MagicClient.state();
        return state == null ? 0 : state.levels()[Spell.BUILD.ordinal()];
    }

    /** The mana the shape in the preview would cost (0: none in the preview). */
    public static int previewCost() {
        return preview.isEmpty() ? 0 : Building.costFor(preview.size());
    }

    public static int marked() {
        return MARKED.size();
    }

    /** A tap of the cast key with Building chosen: the next corner, or (Flattening) the cast. */
    public static void tap() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Building.Shape shape = shape();
        if (!shape.marked()) {
            MagicClient.send(MagicPayloads.Action.CAST, Spell.BUILD);
            return;
        }
        refresh(mc);
        if (candidate == null) {
            mc.player.displayClientMessage(Component.translatable("message.otherside.build.far", (int) Building.RANGE).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        MARKED.add(candidate);
        markedFor = shape;
        if (MARKED.size() < shape.clicks) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_HIT, 1.0F + 0.2F * MARKED.size()));
            refresh(mc);
            return;
        }
        if (!tooBig) {
            PacketDistributor.sendToServer(new Building.Request(shape, fillFor(shape), action, replace, List.copyOf(MARKED), modifiers()));
        } else {
            mc.player.displayClientMessage(Component.translatable("message.otherside.build.too_big", preview.size(), Building.maxBlocks(level()))
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        clear();
    }

    /** Sneaking and tapping: the corners let go. */
    public static void cancel() {
        Minecraft mc = Minecraft.getInstance();
        if (!MARKED.isEmpty() && mc.player != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F));
            mc.player.displayClientMessage(Component.translatable("message.otherside.build.cancelled").withStyle(ChatFormatting.GRAY), true);
        }
        clear();
    }

    public static void clear() {
        MARKED.clear();
        markedFor = null;
        candidate = null;
        preview = List.of();
        previewSet = Set.of();
        tooBig = false;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            clear();
            return;
        }
        while (UNDO_KEY.consumeClick()) {
            if (level() > 0) {
                MagicClient.send(MagicPayloads.Action.BUILD_UNDO, Spell.BUILD);
            }
        }
        while (REDO_KEY.consumeClick()) {
            if (level() > 0) {
                MagicClient.send(MagicPayloads.Action.BUILD_REDO, Spell.BUILD);
            }
        }
        if (!active() || markedFor != null && markedFor != shape()) {
            clear();
            return;
        }
        refresh(mc);
    }

    /** Works out the corner the next tap would set and the blocks of the shape with it. */
    private static void refresh(Minecraft mc) {
        Building.Shape shape = shape();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        BlockHitResult hit = null;
        boolean replaceable = false;
        if (MARKED.isEmpty()) {
            HitResult h = mc.level.clip(new ClipContext(eye, eye.add(look.scale(Building.RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            if (h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK) {
                hit = b;
                replaceable = action == BuildShapes.Action.BUILD && replace == BuildShapes.Replace.AIR && mc.level.getBlockState(b.getBlockPos()).canBeReplaced()
                        || action == BuildShapes.Action.BUILD && replace == BuildShapes.Replace.BLOCKS;
            }
        }
        candidate = BuildShapes.pick(shape, MARKED.size(), MARKED, eye, look, hit, action == BuildShapes.Action.DIG, replaceable);
        if (candidate == null) {
            preview = List.of();
            previewSet = Set.of();
            tooBig = false;
            return;
        }
        // the shape as it would be with this corner (the corners still to set: on this one)
        List<BlockPos> corners = new ArrayList<>(MARKED);
        while (corners.size() < shape.clicks) {
            corners.add(candidate);
        }
        boolean huge = BuildShapes.volume(shape, corners) > BuildShapes.MAX_VOLUME;
        preview = huge ? List.of(candidate) : BuildShapes.apply(BuildShapes.positions(shape, fillFor(shape), corners), modifiers());
        tooBig = huge || preview.size() > Building.maxBlocks(level());
        previewSet = new HashSet<>(preview);
    }

    // ---------------------------------------------------------------------
    // The ghost

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || mc.screen != null && !(mc.screen instanceof BuildModeScreen)
                || preview.isEmpty() || !active() || mc.options.hideGui || com.marco.otherside.client.cutscene.AtlasRiteCutscene.isActive()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float[] c = tooBig ? new float[]{1.0F, 0.35F, 0.3F} : action == BuildShapes.Action.DIG ? new float[]{1.0F, 0.75F, 0.35F}
                : replace == BuildShapes.Replace.BLOCKS ? new float[]{0.45F, 0.75F, 1.0F} : new float[]{0.45F, 1.0F, 0.6F};
        float pulse = 0.8F + 0.2F * (float) Math.sin((mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.25D);
        VertexConsumer quads = buffers.getBuffer(RenderType.debugQuads());
        int drawn = 0;
        for (BlockPos p : preview) {
            if (drawn > 30000) {
                break;
            }
            for (Direction d : Direction.values()) {
                if (!previewSet.contains(p.relative(d))) {
                    face(m, quads, p, d, c, 0.22F * pulse);
                    drawn++;
                }
            }
        }
        // the corners set, and the one the next tap sets
        for (BlockPos corner : MARKED) {
            box(m, quads, corner, new float[]{1.0F, 1.0F, 1.0F}, 0.35F);
        }
        if (modifiers().any()) {
            markers(m, quads);
        }
        buffers.endBatch(RenderType.debugQuads());
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        AABB bounds = new AABB(preview.get(0));
        for (BlockPos p : preview) {
            bounds = bounds.minmax(new AABB(p));
        }
        LevelRenderer.renderLineBox(pose, lines, bounds.inflate(0.01D), c[0], c[1], c[2], 0.9F);
        if (candidate != null) {
            LevelRenderer.renderLineBox(pose, lines, new AABB(candidate).inflate(0.02D), 1.0F, 1.0F, 1.0F, 1.0F);
        }
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    /** One face of the block at {@code p}, a hair outside it (drawn from both sides: the render type does not cull). */
    private static void face(Matrix4f m, VertexConsumer b, BlockPos p, Direction d, float[] c, float a) {
        float e = 0.004F;
        float x0 = p.getX() - e, y0 = p.getY() - e, z0 = p.getZ() - e;
        float x1 = p.getX() + 1 + e, y1 = p.getY() + 1 + e, z1 = p.getZ() + 1 + e;
        float[][] v = switch (d) {
            case DOWN -> new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}};
            case UP -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case NORTH -> new float[][]{{x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}};
            case SOUTH -> new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
            case WEST -> new float[][]{{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}};
            case EAST -> new float[][]{{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}};
        };
        for (int i = 0; i < 4; i++) {
            b.addVertex(m, v[i][0], v[i][1], v[i][2]).setColor(c[0], c[1], c[2], a);
        }
    }

    private static void box(Matrix4f m, VertexConsumer b, BlockPos p, float[] c, float a) {
        for (Direction d : Direction.values()) {
            face(m, b, p, d, c, a);
        }
    }

    /** The mirrors' planes and the radial mirror's axis, faint, round the centre. */
    private static void markers(Matrix4f m, VertexConsumer b) {
        float cx = center.getX() + 0.5F, cz = center.getZ() + 0.5F;
        float y0 = center.getY() - 2.0F, y1 = center.getY() + 10.0F;
        float r = 12.0F;
        float a = 0.09F;
        if (mirrorX) {
            plane(m, b, new float[]{cx, y0, cz - r}, new float[]{cx, y1, cz - r}, new float[]{cx, y1, cz + r}, new float[]{cx, y0, cz + r},
                    new float[]{0.8F, 0.55F, 1.0F}, a);
        }
        if (mirrorZ) {
            plane(m, b, new float[]{cx - r, y0, cz}, new float[]{cx - r, y1, cz}, new float[]{cx + r, y1, cz}, new float[]{cx + r, y0, cz},
                    new float[]{0.55F, 0.8F, 1.0F}, a);
        }
        if (radial || array > 1) {
            float w = 0.06F;
            float[] gold = {1.0F, 0.85F, 0.4F};
            plane(m, b, new float[]{cx - w, y0, cz}, new float[]{cx - w, y1, cz}, new float[]{cx + w, y1, cz}, new float[]{cx + w, y0, cz}, gold, 0.6F);
            plane(m, b, new float[]{cx, y0, cz - w}, new float[]{cx, y1, cz - w}, new float[]{cx, y1, cz + w}, new float[]{cx, y0, cz + w}, gold, 0.6F);
        }
    }

    private static void plane(Matrix4f m, VertexConsumer b, float[] p0, float[] p1, float[] p2, float[] p3, float[] c, float a) {
        float[][] v = {p0, p1, p2, p3};
        for (int i = 0; i < 4; i++) {
            b.addVertex(m, v[i][0], v[i][1], v[i][2]).setColor(c[0], c[1], c[2], a);
        }
    }

    // ---------------------------------------------------------------------
    // The line under the crosshair

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || mc.player == null || !active()) {
            return;
        }
        Building.Shape shape = shape();
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() / 2 + 14;
        Component step = Component.translatable("hud.otherside.build.step", Component.translatable(shape.nameKey()),
                Math.min(MARKED.size() + 1, shape.clicks), shape.clicks, Component.translatable(cornerKey(shape, MARKED.size())));
        g.drawCenteredString(mc.font, step, cx, y, 0xFFC8FFD8);
        if (!preview.isEmpty()) {
            int[] s = BuildShapes.size(preview);
            MagicPayloads.Sync state = MagicClient.state();
            int cost = previewCost();
            boolean poor = state != null && state.mana() < cost && !mc.player.getAbilities().instabuild;
            Component info = tooBig
                    ? Component.translatable("message.otherside.build.too_big", preview.size(), Building.maxBlocks(level()))
                    : Component.translatable("hud.otherside.build.size", s[0], s[1], s[2], preview.size(), cost);
            g.drawCenteredString(mc.font, info, cx, y + 11, tooBig ? 0xFFFF7A6A : poor ? 0xFF8FB8D8 : 0xFF8FD8FF);
        }
        List<Component> tags = new ArrayList<>();
        if (action == BuildShapes.Action.DIG) {
            tags.add(Component.translatable(action.nameKey()));
        } else if (replace != BuildShapes.Replace.AIR) {
            tags.add(Component.translatable(replace.nameKey()));
        }
        if (shape.fills && fillFor(shape) != BuildShapes.Fill.FULL) {
            tags.add(Component.translatable(fillFor(shape).nameKey()));
        }
        if (mirrorX) {
            tags.add(Component.translatable("build.otherside.mod.mirror_x"));
        }
        if (mirrorZ) {
            tags.add(Component.translatable("build.otherside.mod.mirror_z"));
        }
        if (radial) {
            tags.add(Component.translatable("build.otherside.mod.radial"));
        }
        if (array > 1) {
            tags.add(Component.translatable("build.otherside.mod.array_n", array));
        }
        if (!tags.isEmpty()) {
            Component line = Component.empty();
            for (int i = 0; i < tags.size(); i++) {
                line = line.copy().append(i == 0 ? Component.empty() : Component.literal(" · ")).append(tags.get(i));
            }
            g.drawCenteredString(mc.font, line, cx, y + (preview.isEmpty() ? 11 : 22), 0xFFE8C070);
        }
    }

    /** What the next tap sets: the start, the end, or the height. */
    private static String cornerKey(Building.Shape shape, int marked) {
        if (marked == 0) {
            return shape == Building.Shape.CIRCLE || shape == Building.Shape.CYLINDER || shape == Building.Shape.SPHERE
                    ? "hud.otherside.build.corner.center" : "hud.otherside.build.corner.start";
        }
        if (marked == 1) {
            return shape == Building.Shape.CIRCLE || shape == Building.Shape.CYLINDER || shape == Building.Shape.SPHERE
                    ? "hud.otherside.build.corner.radius" : "hud.otherside.build.corner.end";
        }
        return "hud.otherside.build.corner.height";
    }
}
