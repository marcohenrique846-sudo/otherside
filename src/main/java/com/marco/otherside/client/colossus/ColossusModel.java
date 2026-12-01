package com.marco.otherside.client.colossus;

import com.marco.otherside.colossus.ColossusIsland;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.78.0: the colossus as quads of the game's own block textures: the island on its back block by block, the body, the
 * turtle's head, the tail and the legs as heaps of turned rocks. Made once (again when the textures are reloaded).
 */
public final class ColossusModel {

    /** A quad: its four corners (x, y, z, u, v each), its facing, its colour, and whether it shines. */
    public record Quad(float[] corners, float nx, float ny, float nz, int color, boolean glow) {
    }

    /** The length of the two bones of each leg. */
    public static final float THIGH = 14.0F;
    public static final float SHIN = 14.0F;
    /** How high the ankle is over the sole. */
    public static final float ANKLE = 4.0F;

    private static final int GRASS = 0xFF788E62;
    private static final int LEAF = 0xFF62784E;
    private static final int NEEDLE = 0xFF53684C;
    private static final int WATER = 0xC87696A6;
    private static final int WHITE = 0xFFFFFFFF;

    public final List<Quad> island = new ArrayList<>();
    public final List<Quad> water = new ArrayList<>();
    public final List<Quad> body = new ArrayList<>();
    /** About the neck's root. */
    public final List<Quad> head = new ArrayList<>();
    /** About the hinge of the jaw (in the head's own frame). */
    public final List<Quad> jaw = new ArrayList<>();
    /** About the tail's root. */
    public final List<Quad> tail = new ArrayList<>();
    /** About a hip (hanging down), a knee (hanging down) and a sole: one of each for each leg. */
    public final List<List<Quad>> thighs = new ArrayList<>();
    public final List<List<Quad>> shins = new ArrayList<>();
    public final List<List<Quad>> feet = new ArrayList<>();

    private static ColossusModel built;
    private static TextureAtlasSprite probe;

    private final Map<String, TextureAtlasSprite> sprites = new HashMap<>();

    public static ColossusModel get() {
        TextureAtlasSprite stone = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.withDefaultNamespace("block/stone"));
        if (built == null || probe != stone) {
            probe = stone;
            built = new ColossusModel();
        }
        return built;
    }

    private ColossusModel() {
        this.buildIsland();
        this.buildBody();
        this.buildHead();
        this.buildTail();
        for (int leg = 0; leg < 4; leg++) {
            this.buildLeg(leg);
        }
    }

    private TextureAtlasSprite sprite(String name) {
        return this.sprites.computeIfAbsent(name, n -> Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.withDefaultNamespace("block/" + n)));
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The island, block by block
    // ---------------------------------------------------------------------------------------------------------------------

    private static boolean leaves(@Nullable BlockState s) {
        return s != null && (s.is(Blocks.OAK_LEAVES) || s.is(Blocks.SPRUCE_LEAVES));
    }

    private static boolean crossed(BlockState s) {
        return s.is(Blocks.SHORT_GRASS) || s.is(Blocks.FERN) || s.is(Blocks.HANGING_ROOTS);
    }

    /** Whether a block there hides the faces next to it. */
    private static boolean hides(@Nullable BlockState s) {
        return s != null && !leaves(s) && !crossed(s) && !s.is(Blocks.WATER) && !s.is(Blocks.MOSSY_STONE_BRICK_WALL);
    }

    private void buildIsland() {
        for (int u = ColossusIsland.MIN_U; u <= ColossusIsland.MAX_U; u++) {
            for (int y = ColossusIsland.MIN_Y; y <= ColossusIsland.MAX_Y; y++) {
                for (int v = ColossusIsland.MIN_V; v <= ColossusIsland.MAX_V; v++) {
                    BlockState s = ColossusIsland.get(u, y, v);
                    if (s != null) {
                        this.block(s, u, y, v);
                    }
                }
            }
        }
    }

    private void block(BlockState s, int u, int y, int v) {
        if (crossed(s)) {
            boolean roots = s.is(Blocks.HANGING_ROOTS);
            TextureAtlasSprite t = this.sprite(roots ? "hanging_roots" : s.is(Blocks.FERN) ? "fern" : "short_grass");
            int color = roots ? 0xFFB0A898 : GRASS;
            this.quad(this.island, t, color, false, 0.0F, 1.0F, 0.0F,
                    u + 0.1F, y + 1, v + 0.1F, u + 0.1F, y, v + 0.1F, u + 0.9F, y, v + 0.9F, u + 0.9F, y + 1, v + 0.9F);
            this.quad(this.island, t, color, false, 0.0F, 1.0F, 0.0F,
                    u + 0.9F, y + 1, v + 0.1F, u + 0.9F, y, v + 0.1F, u + 0.1F, y, v + 0.9F, u + 0.1F, y + 1, v + 0.9F);
            return;
        }
        if (s.is(Blocks.MOSSY_STONE_BRICK_WALL)) {
            for (Direction d : Direction.values()) {
                this.face(this.island, this.sprite("mossy_stone_bricks"), WHITE, false, d, u + 0.25F, y, v + 0.25F, u + 0.75F, y + 1, v + 0.75F);
            }
            return;
        }
        Block b = s.getBlock();
        boolean water = b == Blocks.WATER;
        boolean leaf = leaves(s);
        for (Direction d : Direction.values()) {
            BlockState next = ColossusIsland.get(u + d.getStepX(), y + d.getStepY(), v + d.getStepZ());
            if (hides(next) || water && next != null && next.is(Blocks.WATER) || leaf && leaves(next)) {
                continue;
            }
            if (water) {
                // the water's own top a little low
                float top = d == Direction.UP || next == null ? 0.88F : 1.0F;
                this.face(this.water, this.sprite(d.getAxis() == Direction.Axis.Y ? "water_still" : "water_flow"), WATER, false, d,
                        u, y, v, u + 1, y + (ColossusIsland.get(u, y + 1, v) == null ? top : 1.0F), v + 1);
                continue;
            }
            String name = BLOCK_NAMES.getOrDefault(b, "stone");
            int color = WHITE;
            if (b == Blocks.GRASS_BLOCK) {
                if (d == Direction.UP) {
                    name = "grass_block_top";
                    color = GRASS;
                } else if (d == Direction.DOWN) {
                    name = "dirt";
                } else {
                    name = "dirt";
                }
            } else if (b == Blocks.OAK_LOG || b == Blocks.SPRUCE_LOG) {
                name = d.getAxis() == Direction.Axis.Y ? name + "_top" : name;
            } else if (b == Blocks.DEEPSLATE) {
                name = d.getAxis() == Direction.Axis.Y ? "deepslate_top" : "deepslate";
            } else if (leaf) {
                color = b == Blocks.SPRUCE_LEAVES ? NEEDLE : LEAF;
            }
            this.face(this.island, this.sprite(name), color, b == Blocks.SEA_LANTERN, d, u, y, v, u + 1, y + 1, v + 1);
            if (b == Blocks.GRASS_BLOCK && d.getAxis() != Direction.Axis.Y) {
                // the grass hanging over the side, a hair out from it
                float o = 0.004F;
                this.face(this.island, this.sprite("grass_block_side_overlay"), GRASS, false, d, u - o * Math.abs(d.getStepX()), y,
                        v - o * Math.abs(d.getStepZ()), u + 1 + o * Math.abs(d.getStepX()), y + 1, v + 1 + o * Math.abs(d.getStepZ()));
            }
        }
    }

    private static final Map<Block, String> BLOCK_NAMES = Map.ofEntries(
            Map.entry(Blocks.MOSS_BLOCK, "moss_block"), Map.entry(Blocks.COARSE_DIRT, "coarse_dirt"), Map.entry(Blocks.DIRT, "dirt"),
            Map.entry(Blocks.ROOTED_DIRT, "rooted_dirt"), Map.entry(Blocks.STONE, "stone"), Map.entry(Blocks.ANDESITE, "andesite"),
            Map.entry(Blocks.TUFF, "tuff"), Map.entry(Blocks.COBBLESTONE, "cobblestone"),
            Map.entry(Blocks.MOSSY_COBBLESTONE, "mossy_cobblestone"), Map.entry(Blocks.STONE_BRICKS, "stone_bricks"),
            Map.entry(Blocks.MOSSY_STONE_BRICKS, "mossy_stone_bricks"), Map.entry(Blocks.CRACKED_STONE_BRICKS, "cracked_stone_bricks"),
            Map.entry(Blocks.CHISELED_STONE_BRICKS, "chiseled_stone_bricks"), Map.entry(Blocks.POLISHED_ANDESITE, "polished_andesite"),
            Map.entry(Blocks.SEA_LANTERN, "sea_lantern"), Map.entry(Blocks.DARK_OAK_PLANKS, "dark_oak_planks"),
            Map.entry(Blocks.DARK_OAK_WOOD, "dark_oak_log"), Map.entry(Blocks.OAK_LOG, "oak_log"),
            Map.entry(Blocks.SPRUCE_LOG, "spruce_log"), Map.entry(Blocks.OAK_LEAVES, "oak_leaves"),
            Map.entry(Blocks.SPRUCE_LEAVES, "spruce_leaves"));

    // ---------------------------------------------------------------------------------------------------------------------
    // Quads
    // ---------------------------------------------------------------------------------------------------------------------

    /** A quad of the whole sprite on four corners (top left, bottom left, bottom right, top right). */
    private void quad(List<Quad> out, TextureAtlasSprite t, int color, boolean glow, float nx, float ny, float nz,
                      float... p) {
        float u0 = t.getU0();
        float u1 = t.getU1();
        float v0 = t.getV0();
        // (an animated sprite's first frame is all that its place on the atlas holds)
        float v1 = t.getV1();
        out.add(new Quad(new float[]{p[0], p[1], p[2], u0, v0, p[3], p[4], p[5], u0, v1, p[6], p[7], p[8], u1, v1,
                p[9], p[10], p[11], u1, v0}, nx, ny, nz, color, glow));
    }

    /** One face of the box from (x0, y0, z0) to (x1, y1, z1). */
    private void face(List<Quad> out, TextureAtlasSprite t, int color, boolean glow, Direction d, float x0, float y0, float z0,
                      float x1, float y1, float z1) {
        float[] c = corners(d, x0, y0, z0, x1, y1, z1);
        this.quad(out, t, color, glow, d.getStepX(), d.getStepY(), d.getStepZ(), c);
    }

    private static float[] corners(Direction d, float x0, float y0, float z0, float x1, float y1, float z1) {
        return switch (d) {
            case UP -> new float[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0};
            case DOWN -> new float[]{x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1};
            case NORTH -> new float[]{x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0};
            case SOUTH -> new float[]{x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1};
            case WEST -> new float[]{x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1};
            case EAST -> new float[]{x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0};
        };
    }

    /**
     * A rock: a box {@code sx} by {@code sy} by {@code sz} about ({@code cx}, {@code cy}, {@code cz}), turned by
     * ({@code rx}, {@code ry}, {@code rz}) degrees, its faces tiled with the texture (a tile about 3 blocks).
     */
    private void rock(List<Quad> out, String texture, int color, boolean glow, float cx, float cy, float cz, float sx, float sy,
                      float sz, float rx, float ry, float rz) {
        TextureAtlasSprite t = this.sprite(texture);
        Quaternionf turn = new Quaternionf().rotationXYZ(rx * Mth.DEG_TO_RAD, ry * Mth.DEG_TO_RAD, rz * Mth.DEG_TO_RAD);
        int nx = Math.max(1, Math.round(sx / 3.2F));
        int ny = Math.max(1, Math.round(sy / 3.2F));
        int nz = Math.max(1, Math.round(sz / 3.2F));
        float[] size = {sx, sy, sz};
        int[] tiles = {nx, ny, nz};
        for (Direction d : Direction.values()) {
            int axis = d.getAxis().ordinal();
            int a = (axis + 1) % 3;
            int b = (axis + 2) % 3;
            for (int i = 0; i < tiles[a]; i++) {
                for (int j = 0; j < tiles[b]; j++) {
                    float[] lo = new float[3];
                    float[] hi = new float[3];
                    lo[axis] = -size[axis] / 2.0F;
                    hi[axis] = size[axis] / 2.0F;
                    lo[a] = -size[a] / 2.0F + size[a] * i / tiles[a];
                    hi[a] = -size[a] / 2.0F + size[a] * (i + 1) / tiles[a];
                    lo[b] = -size[b] / 2.0F + size[b] * j / tiles[b];
                    hi[b] = -size[b] / 2.0F + size[b] * (j + 1) / tiles[b];
                    float[] c = corners(d, lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]);
                    for (int k = 0; k < 4; k++) {
                        Vector3f p = turn.transform(new Vector3f(c[k * 3], c[k * 3 + 1], c[k * 3 + 2])).add(cx, cy, cz);
                        c[k * 3] = p.x;
                        c[k * 3 + 1] = p.y;
                        c[k * 3 + 2] = p.z;
                    }
                    Vector3f n = turn.transform(new Vector3f(d.getStepX(), d.getStepY(), d.getStepZ()));
                    this.quad(out, t, color, glow, n.x, n.y, n.z, c);
                }
            }
        }
    }

    /** A strand of vine hanging from ({@code x}, {@code y}, {@code z}). */
    private void vine(List<Quad> out, float x, float y, float z, float length, float turn) {
        TextureAtlasSprite t = this.sprite("vine");
        float dx = Mth.cos(turn) * 0.9F;
        float dz = Mth.sin(turn) * 0.9F;
        for (float down = 0.0F; down < length; down += 1.8F) {
            float bottom = Math.max(y - length, y - down - 1.8F);
            this.quad(out, t, LEAF, false, 0.0F, 1.0F, 0.0F, x - dx, y - down, z - dz, x - dx, bottom, z - dz,
                    x + dx, bottom, z + dz, x + dx, y - down, z + dz);
        }
    }

    private static final String[] STONES = {"stone", "andesite", "tuff", "cobblestone", "stone", "andesite"};

    private static String stone(RandomSource r, boolean mossy) {
        return mossy && r.nextFloat() < 0.35F ? (r.nextBoolean() ? "mossy_cobblestone" : "moss_block") : STONES[r.nextInt(STONES.length)];
    }

    private static int shade(String texture) {
        return texture.equals("moss_block") ? 0xFFB8C4A8 : 0xFFE2E0DA;
    }

    private void lump(List<Quad> out, RandomSource r, boolean mossy, float x, float y, float z, float size, float turn) {
        String t = stone(r, mossy);
        this.rock(out, t, shade(t), false, x, y, z, size * (0.85F + r.nextFloat() * 0.35F), size * (0.7F + r.nextFloat() * 0.3F),
                size * (0.85F + r.nextFloat() * 0.35F), (r.nextFloat() - 0.5F) * turn, (r.nextFloat() - 0.5F) * turn * 2.0F,
                (r.nextFloat() - 0.5F) * turn);
    }

    // ---------------------------------------------------------------------------------------------------------------------
    // The body
    // ---------------------------------------------------------------------------------------------------------------------

    private void buildBody() {
        RandomSource r = RandomSource.create(1781L);
        // the mass within
        this.rock(this.body, "tuff", 0xFFA8A49C, false, 0.0F, 30.0F, -7.0F, 31.0F, 15.0F, 46.0F, 0.0F, 0.0F, 0.0F);
        this.rock(this.body, "deepslate", 0xFFB4B0A8, false, 0.0F, 24.0F, -6.0F, 24.0F, 8.0F, 36.0F, 0.0F, 0.0F, 0.0F);
        // rocks heaped over its flanks and belly
        for (int ring = 0; ring < 5; ring++) {
            float y = 21.0F + ring * 4.4F;
            float wide = ring == 0 ? 13.0F : ring == 4 ? 18.0F : 19.0F;
            float far = ring == 0 ? 22.0F : 28.0F;
            for (int i = 0; i < 18; i++) {
                float a = (i + (ring % 2) * 0.5F) * Mth.TWO_PI / 18.0F;
                this.lump(this.body, r, ring >= 3, Mth.cos(a) * wide + r.nextFloat() * 2.0F - 1.0F, y + r.nextFloat() * 2.0F - 1.0F,
                        -7.0F + Mth.sin(a) * far, 7.0F + r.nextFloat() * 3.5F, 42.0F);
            }
        }
        // great shoulders and haunches over the legs, and the breast under the neck
        for (int side = -1; side <= 1; side += 2) {
            this.lump(this.body, r, true, side * 18.5F, 30.0F, 18.0F, 15.0F, 26.0F);
            this.lump(this.body, r, true, side * 21.0F, 36.0F, 14.0F, 10.0F, 40.0F);
            this.lump(this.body, r, true, side * 17.5F, 29.0F, -22.0F, 13.5F, 26.0F);
            this.lump(this.body, r, true, side * 15.0F, 36.0F, 23.0F, 9.0F, 50.0F);
        }
        this.lump(this.body, r, false, 0.0F, 26.0F, 22.0F, 17.0F, 18.0F);
        this.lump(this.body, r, true, -7.0F, 38.0F, 26.0F, 10.0F, 40.0F);
        this.lump(this.body, r, true, 8.0F, 39.0F, 25.0F, 9.0F, 40.0F);
        // moss and vines trailing from its belly and flanks
        for (int i = 0; i < 70; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float out = 0.75F + r.nextFloat() * 0.35F;
            this.vine(this.body, Mth.cos(a) * 21.0F * out, 23.0F + r.nextFloat() * 14.0F, -7.0F + Mth.sin(a) * 30.0F * out,
                    3.0F + r.nextFloat() * 11.0F, a + Mth.HALF_PI);
        }
    }

    private void buildHead() {
        RandomSource r = RandomSource.create(1782L);
        List<Quad> h = this.head;
        // the neck
        this.rock(h, "tuff", 0xFFD8D4CC, false, 0.0F, 0.0F, 4.0F, 14.0F, 13.0F, 11.0F, -8.0F, 0.0F, 0.0F);
        this.rock(h, "andesite", 0xFFD8D4CC, false, 0.0F, 1.2F, 11.0F, 12.5F, 11.5F, 10.0F, -14.0F, 0.0F, 6.0F);
        this.rock(h, "stone", 0xFFD8D4CC, false, 0.0F, 3.0F, 17.0F, 11.5F, 10.5F, 9.0F, -8.0F, 0.0F, -5.0F);
        for (int i = 0; i < 20; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float z = 2.0F + r.nextFloat() * 16.0F;
            this.lump(h, r, Mth.sin(a) > 0.2F, Mth.cos(a) * 6.4F, 1.5F + Mth.sin(a) * 5.8F, z, 4.0F + r.nextFloat() * 2.0F, 50.0F);
        }
        // the skull, rounded: a middle block, a crown, cheeks
        this.rock(h, "andesite", WHITE, false, 0.0F, 5.0F, 26.0F, 16.0F, 12.0F, 15.0F, 0.0F, 0.0F, 0.0F);
        this.rock(h, "stone", WHITE, false, 0.0F, 11.4F, 24.5F, 13.0F, 3.6F, 12.0F, -5.0F, 0.0F, 0.0F);
        this.rock(h, "andesite", WHITE, false, 0.0F, 12.8F, 23.5F, 8.0F, 2.4F, 8.0F, -4.0F, 0.0F, 0.0F);
        for (int side = -1; side <= 1; side += 2) {
            this.rock(h, "stone", WHITE, false, side * 8.4F, 3.6F, 24.5F, 3.4F, 8.4F, 11.0F, 0.0F, side * 4.0F, side * -8.0F);
            // the heavy brow over each eye
            this.rock(h, "tuff", 0xFFD0CCC4, false, side * 6.6F, 10.0F, 31.8F, 6.4F, 3.0F, 7.4F, 8.0F, side * 20.0F, side * -16.0F);
            // the eye: amber, shining, with a dark slit
            this.rock(h, "ochre_froglight_side", 0xFFFFB347, true, side * 7.5F, 6.4F, 32.4F, 2.0F, 3.0F, 3.2F, 0.0F, side * 22.0F, 0.0F);
            this.rock(h, "black_concrete", WHITE, false, side * 8.55F, 6.4F, 33.0F, 0.5F, 2.4F, 0.9F, 0.0F, side * 22.0F, 0.0F);
            this.rock(h, "tuff", 0xFFC8C4BC, false, side * 7.4F, 3.9F, 33.0F, 3.2F, 1.4F, 4.6F, 0.0F, side * 20.0F, side * 10.0F);
        }
        // the snout and the hooked beak
        this.rock(h, "stone", WHITE, false, 0.0F, 4.4F, 35.6F, 11.4F, 8.4F, 8.0F, 5.0F, 0.0F, 0.0F);
        this.rock(h, "andesite", WHITE, false, 0.0F, 6.0F, 40.0F, 8.0F, 5.0F, 4.0F, 14.0F, 0.0F, 0.0F);
        this.rock(h, "tuff", 0xFFD8D4CC, false, 0.0F, 2.2F, 41.4F, 4.6F, 5.0F, 2.8F, 18.0F, 0.0F, 0.0F);
        for (int side = -1; side <= 1; side += 2) {
            this.rock(h, "black_concrete", WHITE, false, side * 1.9F, 7.0F, 41.9F, 1.1F, 0.8F, 0.6F, 14.0F, 0.0F, 0.0F);
        }
        // the inside of the mouth, seen when the jaw drops
        this.rock(h, "deepslate", 0xFF6A5A58, false, 0.0F, -0.4F, 31.0F, 10.0F, 1.0F, 16.0F, 0.0F, 0.0F, 0.0F);
        for (int i = 0; i < 26; i++) {
            this.rock(h, "moss_block", 0xFFA8B898, false, r.nextFloat() * 13.0F - 6.5F, 12.0F + r.nextFloat() * 2.2F,
                    17.0F + r.nextFloat() * 14.0F, 1.5F + r.nextFloat() * 2.5F, 0.6F + r.nextFloat() * 0.6F, 1.5F + r.nextFloat() * 2.5F,
                    0.0F, r.nextFloat() * 90.0F, 0.0F);
        }
        // the lower jaw, hinged at the back of the head
        this.rock(this.jaw, "tuff", 0xFFD8D4CC, false, 0.0F, -3.0F, 11.0F, 12.0F, 4.2F, 16.0F, 0.0F, 0.0F, 0.0F);
        this.rock(this.jaw, "stone", WHITE, false, 0.0F, -3.4F, 19.0F, 8.4F, 3.6F, 4.4F, -10.0F, 0.0F, 0.0F);
        this.rock(this.jaw, "andesite", WHITE, false, 0.0F, -5.6F, 8.0F, 9.0F, 2.8F, 10.0F, 4.0F, 0.0F, 0.0F);
        for (int i = 0; i < 26; i++) {
            this.vine(this.jaw, r.nextFloat() * 11.0F - 5.5F, -5.0F, 3.0F + r.nextFloat() * 18.0F, 3.0F + r.nextFloat() * 9.0F,
                    r.nextFloat() * Mth.PI);
        }
    }

    private void buildTail() {
        RandomSource r = RandomSource.create(1783L);
        float[][] parts = {{0.0F, -1.0F, -4.0F, 11.0F}, {0.0F, -3.5F, -11.0F, 8.5F}, {0.0F, -6.5F, -17.0F, 6.0F}, {0.0F, -9.5F, -21.5F, 4.0F}};
        for (float[] p : parts) {
            this.lump(this.tail, r, true, p[0], p[1], p[2], p[3], 24.0F);
            this.lump(this.tail, r, false, p[0] + 1.5F, p[1] - 1.0F, p[2] - 2.0F, p[3] * 0.6F, 50.0F);
        }
        for (int i = 0; i < 14; i++) {
            this.vine(this.tail, r.nextFloat() * 8.0F - 4.0F, -3.0F - r.nextFloat() * 6.0F, -r.nextFloat() * 20.0F, 4.0F + r.nextFloat() * 9.0F,
                    r.nextFloat() * Mth.PI);
        }
    }

    private void buildLeg(int leg) {
        RandomSource r = RandomSource.create(1790L + leg);
        List<Quad> thigh = new ArrayList<>();
        this.lump(thigh, r, true, 0.0F, -1.0F, 0.0F, 12.5F, 30.0F);
        this.lump(thigh, r, false, 0.0F, -6.5F, 0.0F, 10.0F, 34.0F);
        this.lump(thigh, r, false, 0.0F, -11.0F, 0.0F, 9.0F, 34.0F);
        for (int i = 0; i < 9; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            this.lump(thigh, r, true, Mth.cos(a) * 4.6F, -2.0F - r.nextFloat() * 10.0F, Mth.sin(a) * 4.6F, 4.5F + r.nextFloat() * 2.0F, 60.0F);
        }
        // the knee
        this.lump(thigh, r, true, 0.0F, -THIGH, 0.0F, 10.5F, 40.0F);
        List<Quad> shin = new ArrayList<>();
        this.lump(shin, r, false, 0.0F, -3.0F, 0.0F, 8.6F, 28.0F);
        this.lump(shin, r, false, 0.0F, -7.8F, 0.0F, 9.4F, 28.0F);
        this.lump(shin, r, true, 0.0F, -12.4F, 0.0F, 10.6F, 24.0F);
        for (int i = 0; i < 8; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            this.lump(shin, r, true, Mth.cos(a) * 4.4F, -3.0F - r.nextFloat() * 10.0F, Mth.sin(a) * 4.4F, 3.8F + r.nextFloat() * 2.0F, 60.0F);
        }
        for (int i = 0; i < 6; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            this.vine(shin, Mth.cos(a) * 5.4F, -1.0F, Mth.sin(a) * 5.4F, 4.0F + r.nextFloat() * 7.0F, a + Mth.HALF_PI);
        }
        List<Quad> foot = new ArrayList<>();
        this.rock(foot, "stone", 0xFFD8D4CC, false, 0.0F, 2.1F, 0.0F, 12.6F, 4.2F, 12.6F, 0.0F, 8.0F * (leg - 1.5F), 0.0F);
        this.lump(foot, r, false, 0.0F, 4.4F, -0.5F, 10.0F, 16.0F);
        for (int i = -1; i <= 1; i++) {
            this.rock(foot, "andesite", WHITE, false, i * 4.4F, 1.4F, 7.0F - Math.abs(i), 3.8F, 2.8F, 4.6F, 8.0F, i * 22.0F, 0.0F);
        }
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.TWO_PI / 8.0F;
            this.lump(foot, r, i % 3 == 0, Mth.cos(a) * 5.8F, 1.8F, Mth.sin(a) * 5.8F, 3.8F, 30.0F);
        }
        this.thighs.add(thigh);
        this.shins.add(shin);
        this.feet.add(foot);
    }
}
