package com.marco.otherside.client.colossus;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.colossus.ColossusHotel;
import com.marco.otherside.colossus.ColossusMaterial;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusShape;
import com.marco.otherside.colossus.ColossusShade;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 1.79.0: the colossus as meshes kept on the graphics card. Every face of its cells that can be seen, with its shade baked
 * into the corners ({@link ColossusShade}: the dim of nooks and crevices, and the shadows its own bulk casts), in cubes of
 * {@link #SECTOR} cells a side so that what is out of view is not drawn. Worked out in the background, then handed to the
 * card a few cubes a frame.
 */
public final class ColossusMesh {

    /** The side of a sector (cells). */
    public static final int SECTOR = 40;
    /** The layers: solid stone, plants (seen from both sides), and what shines (added over the picture). */
    public static final int SOLID = 0;
    public static final int PLANTS = 1;
    public static final int GLOW = 2;
    public static final int LAYERS = 3;
    /** How long a frame may spend handing meshes to the card (nanoseconds). */
    private static final long BUDGET = 6_000_000L;

    /** The faces of one sector in one layer: five floats (x, y, z, u, v), a colour, a light and a facing for each corner. */
    private static final class Faces {
        final FloatArrayList at = new FloatArrayList();
        final IntArrayList colors = new IntArrayList();
        final IntArrayList lights = new IntArrayList();
        final IntArrayList facings = new IntArrayList();

        void vertex(float x, float y, float z, float u, float v, int color, int light, Direction facing) {
            this.at.add(x);
            this.at.add(y);
            this.at.add(z);
            this.at.add(u);
            this.at.add(v);
            this.colors.add(color);
            this.lights.add(light);
            this.facings.add(facing.get3DDataValue());
        }
    }

    /** A sector ready to draw: its middle and reach in its piece's frame, and its buffer in each layer (null: none). */
    public static final class Sector {
        public final float x;
        public final float y;
        public final float z;
        public final float reach;
        public final VertexBuffer[] buffers = new VertexBuffer[LAYERS];
        private final Faces[] faces = new Faces[LAYERS];

        private Sector(int sx, int sy, int sz) {
            this.x = (sx + 0.5F) * SECTOR;
            this.y = (sy + 0.5F) * SECTOR;
            this.z = (sz + 0.5F) * SECTOR;
            this.reach = SECTOR * 0.5F;
        }

        private Faces layer(int layer) {
            if (this.faces[layer] == null) {
                this.faces[layer] = new Faces();
            }
            return this.faces[layer];
        }
    }

    /** What is drawn of a shape. */
    private static final class Built {
        final Map<ColossusShape, List<Sector>> pieces = new IdentityHashMap<>();
        int quads;
    }

    private static CompletableFuture<Built> building;
    private static Built built;
    private static final List<Sector> waiting = new ArrayList<>();
    private static final Map<ColossusShape, List<Sector>> ready = new IdentityHashMap<>();
    private static TextureAtlasSprite probe;
    private static boolean shaders;
    /** How many quads the whole of it takes (for the demo). */
    public static int quads;

    private ColossusMesh() {
    }

    private static TextureAtlasSprite sprite(String name) {
        ResourceLocation id = name.equals("colossus_rune") ? ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "block/" + name)
                : ResourceLocation.withDefaultNamespace("block/" + name);
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    /** The sectors of a shape that are on the card by now (none while it is still being made). */
    public static List<Sector> sectors(ColossusShape shape) {
        return ready.getOrDefault(shape, List.of());
    }

    /** Whether all of it is on the card. */
    public static boolean complete() {
        return built != null && waiting.isEmpty();
    }

    /** Once a frame, on the render thread: starts the work, or hands some of it to the card. */
    public static void prepare() {
        TextureAtlasSprite stone = sprite("stone");
        boolean pack = CinematicShader.irisShaders();
        // (new textures, or shaders turned on or off, which want their corners written another way)
        if (probe != stone || shaders != pack) {
            probe = stone;
            shaders = pack;
            close();
            Map<String, float[]> uv = new HashMap<>();
            for (ColossusMaterial m : ColossusMaterial.values()) {
                for (String name : new String[]{m.side, m.top, m.bottom}) {
                    put(uv, name);
                }
            }
            put(uv, "grass_block_side_overlay");
            put(uv, "colossus_rune");
            building = CompletableFuture.supplyAsync(() -> build(uv), Util.backgroundExecutor());
        }
        if (building != null && building.isDone()) {
            built = building.join();
            building = null;
            quads = built.quads;
            for (Map.Entry<ColossusShape, List<Sector>> piece : built.pieces.entrySet()) {
                ready.put(piece.getKey(), new ArrayList<>());
                waiting.addAll(piece.getValue());
            }
        }
        long until = System.nanoTime() + BUDGET;
        while (!waiting.isEmpty() && System.nanoTime() < until) {
            Sector sector = waiting.remove(waiting.size() - 1);
            for (int layer = 0; layer < LAYERS; layer++) {
                if (sector.faces[layer] != null) {
                    sector.buffers[layer] = upload(sector.faces[layer]);
                    sector.faces[layer] = null;
                }
            }
            for (Map.Entry<ColossusShape, List<Sector>> piece : built.pieces.entrySet()) {
                if (piece.getValue().contains(sector)) {
                    ready.get(piece.getKey()).add(sector);
                }
            }
        }
    }

    private static void put(Map<String, float[]> uv, String name) {
        TextureAtlasSprite t = sprite(name);
        uv.put(name, new float[]{t.getU0(), t.getU1(), t.getV0(), t.getV1()});
    }

    private static void close() {
        for (List<Sector> list : ready.values()) {
            for (Sector sector : list) {
                for (VertexBuffer buffer : sector.buffers) {
                    if (buffer != null) {
                        buffer.close();
                    }
                }
            }
        }
        ready.clear();
        waiting.clear();
        built = null;
        building = null;
    }

    @Nullable
    private static VertexBuffer upload(Faces faces) {
        int count = faces.colors.size();
        if (count == 0) {
            return null;
        }
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(count * 64)) {
            BufferBuilder out = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            for (int i = 0; i < count; i++) {
                int k = i * 5;
                Direction d = Direction.from3DDataValue(faces.facings.getInt(i));
                out.addVertex(faces.at.getFloat(k), faces.at.getFloat(k + 1), faces.at.getFloat(k + 2))
                        .setColor(faces.colors.getInt(i))
                        .setUv(faces.at.getFloat(k + 3), faces.at.getFloat(k + 4))
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(faces.lights.getInt(i))
                        .setNormal(d.getStepX(), d.getStepY(), d.getStepZ());
            }
            MeshData mesh = out.buildOrThrow();
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh);
            VertexBuffer.unbind();
            return buffer;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The faces
    // ---------------------------------------------------------------------------------------------------------------------

    private static Built build(Map<String, float[]> uv) {
        Built out = new Built();
        for (int i = 0; i < ColossusParts.COUNT; i++) {
            ColossusShape shape = ColossusParts.shape(i);
            if (out.pieces.containsKey(shape)) {
                continue;
            }
            Map<Long, Sector> sectors = new HashMap<>();
            for (int x = shape.minX; x <= shape.maxX; x++) {
                for (int y = shape.minY; y <= shape.maxY; y++) {
                    for (int z = shape.minZ; z <= shape.maxZ; z++) {
                        ColossusMaterial m = shape.get(x, y, z);
                        if (m == null || m.hides() && shape.buried(x, y, z)) {
                            continue;
                        }
                        int sx = Math.floorDiv(x, SECTOR);
                        int sy = Math.floorDiv(y, SECTOR);
                        int sz = Math.floorDiv(z, SECTOR);
                        Sector sector = sectors.computeIfAbsent(((long) (sx + 512) << 40) | ((long) (sy + 512) << 20) | (sz + 512),
                                key -> new Sector(sx, sy, sz));
                        out.quads += cell(shape, sector, uv, m, x, y, z);
                    }
                }
            }
            List<Sector> list = new ArrayList<>(sectors.values());
            list.removeIf(s -> s.faces[SOLID] == null && s.faces[PLANTS] == null && s.faces[GLOW] == null);
            out.pieces.put(shape, list);
        }
        return out;
    }

    private static int cell(ColossusShape shape, Sector sector, Map<String, float[]> uv, ColossusMaterial m, int x, int y, int z) {
        float vary = 0.93F + 0.12F * (float) ColossusShade.speckle(x, y, z);
        if (m.shape == ColossusMaterial.Shape.CROSS) {
            float shade = (float) ColossusShade.open(shape, x, y, z, Direction.UP) * vary;
            int color = color(m.tint, shade);
            float[] t = uv.get(m.side);
            int light = LightTexture.pack(0, 15);
            float[][] planes = {{0.12F, 0.12F, 0.88F, 0.88F}, {0.88F, 0.12F, 0.12F, 0.88F}};
            for (float[] p : planes) {
                Faces f = sector.layer(PLANTS);
                f.vertex(x + p[0], y + 1, z + p[1], t[0], t[2], color, light, Direction.UP);
                f.vertex(x + p[0], y, z + p[1], t[0], t[3], color, light, Direction.UP);
                f.vertex(x + p[2], y, z + p[3], t[1], t[3], color, light, Direction.UP);
                f.vertex(x + p[2], y + 1, z + p[3], t[1], t[2], color, light, Direction.UP);
            }
            return 2;
        }
        int quads = 0;
        boolean post = m.shape == ColossusMaterial.Shape.POST;
        for (Direction d : Direction.values()) {
            ColossusMaterial next = shape.get(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
            if (post ? d.getAxis() == Direction.Axis.Y && next != null && (next.hides() || next == m)
                    : next != null && (next.hides() || m.shape == ColossusMaterial.Shape.LEAVES && next.shape == m.shape)) {
                continue;
            }
            String name = d == Direction.UP ? m.top : d == Direction.DOWN ? m.bottom : m.side;
            int tint = m == ColossusMaterial.GRASS && d != Direction.UP ? 0xFFFFFF : m.tint;
            boolean shines = m.glows();
            face(shape, sector.layer(SOLID), uv.get(name), tint, vary, shines, post ? 0.25F : 0.0F, 0.0F, d, x, y, z);
            quads++;
            if (m == ColossusMaterial.GRASS && d.getAxis() != Direction.Axis.Y) {
                face(shape, sector.layer(SOLID), uv.get("grass_block_side_overlay"), m.tint, vary, false, 0.0F, 0.004F, d, x, y, z);
                quads++;
            }
            if (m == ColossusMaterial.RUNE) {
                face(shape, sector.layer(GLOW), uv.get("colossus_rune"), 0xB8F4FF, 1.0F, true, 0.0F, 0.012F, d, x, y, z);
                quads++;
            }
            if (m.glows()) {
                face(shape, sector.layer(GLOW), uv.get(m.side), m == ColossusMaterial.EYE ? 0xC8D8E0 : 0x405860, 1.0F, true, 0.0F,
                        0.012F, d, x, y, z);
                quads++;
            }
        }
        return quads;
    }

    /** The corners of a face of the unit cell, top left first, going round as seen from outside. */
    static float[] corners(Direction d, float x0, float y0, float z0, float x1, float y1, float z1) {
        return switch (d) {
            case UP -> new float[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0};
            case DOWN -> new float[]{x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1};
            case NORTH -> new float[]{x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0};
            case SOUTH -> new float[]{x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1};
            case WEST -> new float[]{x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1};
            case EAST -> new float[]{x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0};
        };
    }

    private static void face(ColossusShape shape, Faces out, float[] t, int tint, float vary, boolean shines, float inset,
                             float lift, Direction d, int x, int y, int z) {
        float[] c = corners(d, inset, 0.0F, inset, 1.0F - inset, 1.0F, 1.0F - inset);
        float[] shade = {1.0F, 1.0F, 1.0F, 1.0F};
        if (!shines) {
            double open = ColossusShade.open(shape, x, y, z, d);
            for (int i = 0; i < 4; i++) {
                int cx = c[i * 3] > 0.5F ? 1 : 0;
                int cy = c[i * 3 + 1] > 0.5F ? 1 : 0;
                int cz = c[i * 3 + 2] > 0.5F ? 1 : 0;
                shade[i] = (float) (ColossusShade.corner(shape, x, y, z, d, cx, cy, cz) * open
                        * ColossusShade.sun(shape, x, y, z, d, cx, cy, cz)) * vary;
            }
        }
        // the rooms of the hotel are lit of themselves, however shut in
        if (!shines && ColossusHotel.lit(x, y, z) && shape == ColossusParts.shape(ColossusParts.BODY)) {
            for (int i = 0; i < 4; i++) {
                shade[i] = Math.max(shade[i], 0.86F * vary);
            }
        }
        // the quad is split along the diagonal that keeps its shade even
        int first = shade[0] + shade[2] < shade[1] + shade[3] ? 1 : 0;
        int light = shines ? LightTexture.FULL_BRIGHT : LightTexture.pack(0, 15);
        float[] u = {t[0], t[0], t[1], t[1]};
        float[] v = {t[2], t[3], t[3], t[2]};
        float ox = d.getStepX() * lift;
        float oy = d.getStepY() * lift;
        float oz = d.getStepZ() * lift;
        for (int n = 0; n < 4; n++) {
            int i = (first + n) % 4;
            out.vertex(x + c[i * 3] + ox, y + c[i * 3 + 1] + oy, z + c[i * 3 + 2] + oz, u[i], v[i], color(tint, shade[i]), light, d);
        }
    }

    private static int color(int rgb, float shade) {
        float s = Math.max(0.38F, Math.min(1.0F, shade));
        int r = (int) (((rgb >> 16) & 0xFF) * s);
        int g = (int) (((rgb >> 8) & 0xFF) * s);
        int b = (int) ((rgb & 0xFF) * s);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
