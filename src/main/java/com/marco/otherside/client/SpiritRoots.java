package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import javax.annotation.Nullable;

/**
 * The Spirit Dimension's dark roots over every block. Drawn by the mod itself, not by the terrain shaders, so it works
 * the same with Sodium/Iris-like renderers: for each 16-block section near the camera, a mesh of see-through root
 * quads laid just over the faces of full blocks that are open to the air. The pattern is
 * {@code textures/environment/spirit_roots.png}, one 8x8-block tile laid out by world position, so the roots run on
 * from one block to the next.
 * <p>
 * Meshes are cached per section and rebuilt a few at a time on the client tick (the sections around the player
 * more often, so placed and broken blocks catch up within about a second). Drawn after block entities, before
 * water, with the mod's own {@code otherside:rendertype_spirit_roots} shader (the vanilla translucent terrain shader
 * plus a slow sway and a glow creeping along the roots; it replaces no vanilla shader, so Sodium-like renderers are
 * fine with it): lit by the light map and faded by the fog like the blocks. Nothing runs outside the Spirit Dimension.
 */
public final class SpiritRoots {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/spirit_roots.png");
    /** Blocks covered by one copy of the texture. */
    private static final int TILE = 8;
    /** Sections kept around the camera: 3 out horizontally (past the 40-block fog), 2 up and down. */
    private static final int RADIUS_XZ = 3;
    private static final int RADIUS_Y = 2;
    /** Sections built per tick: new ones first, then refreshes. */
    private static final int BUILDS_PER_TICK = 6;
    private static final int REFRESHES_PER_TICK = 2;
    /** How far the quads float above the face. */
    private static final float LIFT = 0.003F;

    /** The roots' own shader (registered by the client setup); the plain translucent one until it loads. */
    @Nullable
    public static ShaderInstance shader;
    private static final Long2ObjectMap<Section> SECTIONS = new Long2ObjectOpenHashMap<>();
    private static final LongArrayList WANTED = new LongArrayList();
    private static ByteBufferBuilder bytes;
    private static int refreshCursor;
    private static int nearCursor;
    @Nullable
    private static ClientLevel builtFor;

    private SpiritRoots() {
    }

    /** A section's mesh (null: nothing to draw there). */
    private static final class Section {
        @Nullable
        VertexBuffer buffer;
    }

    // ---------------------------------------------------------------------
    // Building
    // ---------------------------------------------------------------------

    /** Client tick: keeps the meshes around the camera built, or drops them all outside the Spirit Dimension. */
    public static void tick(boolean inSpirit) {
        Minecraft mc = Minecraft.getInstance();
        if (!inSpirit || mc.level == null || mc.player == null) {
            clear();
            return;
        }
        if (builtFor != mc.level) {
            clear();
            builtFor = mc.level;
        }
        SectionPos centre = SectionPos.of(mc.gameRenderer.getMainCamera().getBlockPosition());
        WANTED.clear();
        for (int dy = -RADIUS_Y; dy <= RADIUS_Y; dy++) {
            int y = centre.y() + dy;
            if (y < mc.level.getMinSection() || y >= mc.level.getMaxSection()) {
                continue;
            }
            for (int dx = -RADIUS_XZ; dx <= RADIUS_XZ; dx++) {
                for (int dz = -RADIUS_XZ; dz <= RADIUS_XZ; dz++) {
                    WANTED.add(SectionPos.asLong(centre.x() + dx, y, centre.z() + dz));
                }
            }
        }
        // Drop the sections left behind
        var it = SECTIONS.long2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (!WANTED.contains(entry.getLongKey())) {
                close(entry.getValue());
                it.remove();
            }
        }
        // New ones, nearest first (WANTED runs outward from the bottom layer, close enough)
        int built = 0;
        for (int i = 0; i < WANTED.size() && built < BUILDS_PER_TICK; i++) {
            long key = WANTED.getLong(i);
            if (!SECTIONS.containsKey(key) && isLoaded(mc.level, key)) {
                rebuild(mc.level, key);
                built++;
            }
        }
        // One of the 27 around the camera, and a couple of the rest, every tick
        long near = SectionPos.asLong(centre.x() + nearCursor % 3 - 1, centre.y() + nearCursor / 3 % 3 - 1, centre.z() + nearCursor / 9 - 1);
        nearCursor = (nearCursor + 1) % 27;
        if (SECTIONS.containsKey(near)) {
            rebuild(mc.level, near);
        }
        for (int i = 0; i < REFRESHES_PER_TICK && !WANTED.isEmpty(); i++) {
            refreshCursor = (refreshCursor + 1) % WANTED.size();
            long key = WANTED.getLong(refreshCursor);
            if (SECTIONS.containsKey(key)) {
                rebuild(mc.level, key);
            }
        }
    }

    private static boolean isLoaded(ClientLevel level, long key) {
        return level.getChunkSource().getChunk(SectionPos.x(key), SectionPos.z(key), false) != null;
    }

    private static void rebuild(ClientLevel level, long key) {
        Section section = SECTIONS.computeIfAbsent(key, k -> new Section());
        MeshData mesh = mesh(level, key);
        if (mesh == null) {
            close(section);
            return;
        }
        if (section.buffer == null) {
            section.buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        }
        section.buffer.bind();
        section.buffer.upload(mesh);
        VertexBuffer.unbind();
    }

    /** The root quads of one section, relative to its origin (null when it has none). */
    @Nullable
    private static MeshData mesh(ClientLevel level, long key) {
        int sx = SectionPos.x(key);
        int sy = SectionPos.y(key);
        int sz = SectionPos.z(key);
        LevelChunk chunk = level.getChunkSource().getChunk(sx, sz, false);
        if (chunk == null) {
            return null;
        }
        int index = level.getSectionIndexFromSectionY(sy);
        if (index < 0 || index >= chunk.getSections().length) {
            return null;
        }
        LevelChunkSection blocks = chunk.getSection(index);
        if (blocks.hasOnlyAir()) {
            return null;
        }
        if (bytes == null) {
            bytes = new ByteBufferBuilder(1 << 16);
        }
        BufferBuilder out = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        int ox = SectionPos.sectionToBlockCoord(sx);
        int oy = SectionPos.sectionToBlockCoord(sy);
        int oz = SectionPos.sectionToBlockCoord(sz);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = blocks.getBlockState(x, y, z);
                    if (state.isAir()) {
                        continue;
                    }
                    pos.set(ox + x, oy + y, oz + z);
                    if (!state.isSolidRender(level, pos)) {
                        continue;
                    }
                    for (Direction face : Direction.values()) {
                        next.setWithOffset(pos, face);
                        BlockState neighbour = level.getBlockState(next);
                        if (neighbour.isSolidRender(level, next)) {
                            continue;
                        }
                        quad(out, face, x, y, z, pos, LevelRenderer.getLightColor(level, next));
                    }
                }
            }
        }
        return out.build();
    }

    /** One face's root quad; the texture is laid out by world position, {@link #TILE} blocks per copy. */
    private static void quad(BufferBuilder out, Direction face, int x, int y, int z, BlockPos world, int light) {
        float nx = face.getStepX();
        float ny = face.getStepY();
        float nz = face.getStepZ();
        // The face's plane, its two in-plane axes (a, b) and the texture coordinates of its corner at a = b = 0
        float px = x + Math.max(0.0F, nx) + nx * LIFT;
        float py = y + Math.max(0.0F, ny) + ny * LIFT;
        float pz = z + Math.max(0.0F, nz) + nz * LIFT;
        int tu;
        int tv;
        if (face.getAxis() == Direction.Axis.Y) {
            tu = Math.floorMod(world.getX(), TILE);
            tv = Math.floorMod(world.getZ(), TILE);
            corner(out, face, px, py, pz, tu, tv, 0, 0, light);
            corner(out, face, px, py, pz + 1, tu, tv, 0, 1, light);
            corner(out, face, px + 1, py, pz + 1, tu, tv, 1, 1, light);
            corner(out, face, px + 1, py, pz, tu, tv, 1, 0, light);
        } else {
            // Upright on the walls: v runs down the blocks
            tu = Math.floorMod(face.getAxis() == Direction.Axis.X ? world.getZ() : world.getX(), TILE);
            tv = Math.floorMod(-world.getY() - 1, TILE);
            boolean alongZ = face.getAxis() == Direction.Axis.X;
            float ax = alongZ ? 0.0F : 1.0F;
            float az = alongZ ? 1.0F : 0.0F;
            corner(out, face, px, py, pz, tu, tv, 0, 1, light);
            corner(out, face, px + ax, py, pz + az, tu, tv, 1, 1, light);
            corner(out, face, px + ax, py + 1, pz + az, tu, tv, 1, 0, light);
            corner(out, face, px, py + 1, pz, tu, tv, 0, 0, light);
        }
    }

    private static void corner(BufferBuilder out, Direction face, float x, float y, float z, int tu, int tv, int du, int dv, int light) {
        out.addVertex(x, y, z)
                .setColor(-1)
                .setUv((tu + du) / (float) TILE, (tv + dv) / (float) TILE)
                .setLight(light)
                .setNormal(face.getStepX(), face.getStepY(), face.getStepZ());
    }

    /**
     * A chunk arrived on the client: its sections are built again from scratch (one built before its blocks came in
     * would otherwise stay empty until its next refresh).
     */
    public static void onChunkLoad(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (builtFor == null || event.getLevel() != builtFor || SECTIONS.isEmpty()) {
            return;
        }
        int cx = event.getChunk().getPos().x;
        int cz = event.getChunk().getPos().z;
        var it = SECTIONS.long2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (SectionPos.x(entry.getLongKey()) == cx && SectionPos.z(entry.getLongKey()) == cz) {
                close(entry.getValue());
                it.remove();
            }
        }
    }

    private static void close(Section section) {
        if (section.buffer != null) {
            section.buffer.close();
            section.buffer = null;
        }
    }

    /** Frees every mesh (left the Spirit Dimension, changed world). */
    public static void clear() {
        if (!SECTIONS.isEmpty()) {
            for (Section section : SECTIONS.values()) {
                close(section);
            }
            SECTIONS.clear();
        }
        builtFor = null;
    }

    // ---------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------

    /** The alpha the roots are drawn with under a shader pack: the Other Side pack knows them by it (1.90.0). */
    private static final float PACK_MARK = 252.0F / 255.0F;

    public static void registerShader(net.neoforged.neoforge.client.event.RegisterShadersEvent event) throws java.io.IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "rendertype_spirit_roots"),
                DefaultVertexFormat.BLOCK), loaded -> shader = loaded);
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || SECTIONS.isEmpty()) {
            return;
        }
        // 1.90.0: Iris hides whatever is drawn with a shader it does not know, so under a shader pack the roots were gone: there
        // they are drawn with the beacon beam's (every pack has one), marked by their alpha; the Other Side pack knows the mark
        // and moves and lights them as the mod's own shader does (program/unlit.fsh spiritRoots)
        boolean pack = CinematicShader.irisShaders();
        if (pack && CinematicShader.irisShadowPass()) {
            return;
        }
        ShaderInstance shader = pack ? GameRenderer.getRendertypeBeaconBeamShader()
                : SpiritRoots.shader != null ? SpiritRoots.shader : GameRenderer.getRendertypeTranslucentShader();
        if (shader == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        Window window = mc.getWindow();
        RenderSystem.setShaderTexture(0, TEXTURE);
        mc.gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1.0F, -10.0F);
        if (pack) {
            // as light as the place the player is in, but never quite dark (they glow)
            float light = mc.level == null ? 1.0F : Mth.lerp(mc.level.getMaxLocalRawBrightness(net.minecraft.core.BlockPos.containing(camera)) / 15.0F, 0.45F, 0.9F);
            RenderSystem.setShaderColor(light, light, light, PACK_MARK);
        }
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, event.getModelViewMatrix(), event.getProjectionMatrix(), window);
        shader.apply();
        Uniform offset = shader.CHUNK_OFFSET;
        double far = (RADIUS_XZ + 1) * 16.0D;
        for (var entry : SECTIONS.long2ObjectEntrySet()) {
            VertexBuffer buffer = entry.getValue().buffer;
            if (buffer == null) {
                continue;
            }
            long key = entry.getLongKey();
            double x = SectionPos.sectionToBlockCoord(SectionPos.x(key)) - camera.x;
            double y = SectionPos.sectionToBlockCoord(SectionPos.y(key)) - camera.y;
            double z = SectionPos.sectionToBlockCoord(SectionPos.z(key)) - camera.z;
            if (Mth.lengthSquared(x + 8.0D, y + 8.0D, z + 8.0D) > far * far) {
                continue;
            }
            if (pack) {
                // (a pack's program may leave the chunk's offset out: the section is moved by the view itself)
                shader.setDefaultUniforms(VertexFormat.Mode.QUADS, new org.joml.Matrix4f(event.getModelViewMatrix()).translate((float) x, (float) y, (float) z),
                        event.getProjectionMatrix(), window);
                shader.apply();
            } else if (offset != null) {
                offset.set((float) x, (float) y, (float) z);
                offset.upload();
            }
            buffer.bind();
            buffer.draw();
        }
        if (offset != null) {
            offset.set(0.0F, 0.0F, 0.0F);
        }
        shader.clear();
        VertexBuffer.unbind();
        if (pack) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        mc.gameRenderer.lightTexture().turnOffLightLayer();
    }
}
