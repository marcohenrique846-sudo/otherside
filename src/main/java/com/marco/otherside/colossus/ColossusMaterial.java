package com.marco.otherside.colossus;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.function.Supplier;

/**
 * 1.79.0: what a cell of the colossus is made of: the block textures it is drawn with (the game's own, and the mod's rune),
 * its tint, its shape, and the block that stands for it where blocks are set down on it ({@link #mirror}).
 */
public enum ColossusMaterial {

    STONE("stone", () -> Blocks.STONE),
    ANDESITE("andesite", () -> Blocks.ANDESITE),
    TUFF("tuff", () -> Blocks.TUFF),
    COBBLE("cobblestone", () -> Blocks.COBBLESTONE),
    MOSSY_COBBLE("mossy_cobblestone", () -> Blocks.MOSSY_COBBLESTONE),
    DEEPSLATE("deepslate", "deepslate_top", "deepslate_top", () -> Blocks.DEEPSLATE),
    COBBLED_DEEPSLATE("cobbled_deepslate", () -> Blocks.COBBLED_DEEPSLATE),
    POLISHED_TUFF("polished_tuff", () -> Blocks.POLISHED_TUFF),
    TUFF_BRICKS("tuff_bricks", () -> Blocks.TUFF_BRICKS),
    CHISELED_TUFF("chiseled_tuff", "chiseled_tuff_top", "chiseled_tuff_top", () -> Blocks.CHISELED_TUFF),
    BASALT("smooth_basalt", () -> Blocks.SMOOTH_BASALT),
    CALCITE("calcite", () -> Blocks.CALCITE),
    STONE_BRICKS("stone_bricks", () -> Blocks.STONE_BRICKS),
    MOSSY_BRICKS("mossy_stone_bricks", () -> Blocks.MOSSY_STONE_BRICKS),
    CRACKED_BRICKS("cracked_stone_bricks", () -> Blocks.CRACKED_STONE_BRICKS),
    CHISELED_BRICKS("chiseled_stone_bricks", () -> Blocks.CHISELED_STONE_BRICKS),
    POLISHED_ANDESITE("polished_andesite", () -> Blocks.POLISHED_ANDESITE),
    DEEP_TILES("deepslate_tiles", () -> Blocks.DEEPSLATE_TILES),
    MOSS("moss_block", "moss_block", "moss_block", 0xB4C0A2, Shape.FULL, () -> Blocks.MOSS_BLOCK),
    DIRT("dirt", () -> Blocks.DIRT),
    COARSE_DIRT("coarse_dirt", () -> Blocks.COARSE_DIRT),
    ROOTED_DIRT("rooted_dirt", () -> Blocks.ROOTED_DIRT),
    GRAVEL("gravel", () -> Blocks.GRAVEL),
    /** Dirt at the sides with the grass hanging over, grass on top. */
    GRASS("dirt", "grass_block_top", "dirt", 0x7E9466, Shape.FULL, () -> Blocks.GRASS_BLOCK),
    OAK_LOG("oak_log", "oak_log_top", "oak_log_top", () -> Blocks.OAK_LOG),
    SPRUCE_LOG("spruce_log", "spruce_log_top", "spruce_log_top", () -> Blocks.SPRUCE_LOG),
    DARK_WOOD("dark_oak_log", () -> Blocks.DARK_OAK_WOOD),
    PLANKS("dark_oak_planks", () -> Blocks.DARK_OAK_PLANKS),
    SPRUCE_PLANKS("spruce_planks", () -> Blocks.SPRUCE_PLANKS),
    OAK_LEAVES("oak_leaves", "oak_leaves", "oak_leaves", 0x84AC5C, Shape.LEAVES, () -> Blocks.OAK_LEAVES),
    SPRUCE_LEAVES("spruce_leaves", "spruce_leaves", "spruce_leaves", 0x6C9060, Shape.LEAVES, () -> Blocks.SPRUCE_LEAVES),
    AZALEA_LEAVES("azalea_leaves", "azalea_leaves", "azalea_leaves", 0xDCE4C4, Shape.LEAVES, () -> Blocks.AZALEA_LEAVES),
    SHORT_GRASS("short_grass", "short_grass", "short_grass", 0x82986A, Shape.CROSS, () -> Blocks.AIR),
    FERN("fern", "fern", "fern", 0x7A9064, Shape.CROSS, () -> Blocks.AIR),
    BLUET("azure_bluet", "azure_bluet", "azure_bluet", 0xE6ECF0, Shape.CROSS, () -> Blocks.AIR),
    LILY("lily_of_the_valley", "lily_of_the_valley", "lily_of_the_valley", 0xFFFFFF, Shape.CROSS, () -> Blocks.AIR),
    /** A low wall's post. */
    WALL("mossy_stone_bricks", "mossy_stone_bricks", "mossy_stone_bricks", 0xFFFFFF, Shape.POST, () -> Blocks.MOSSY_STONE_BRICK_WALL),
    LANTERN("sea_lantern", "sea_lantern", "sea_lantern", 0xE8FBFF, Shape.FULL, () -> Blocks.SEA_LANTERN),
    /** Stone cut with a glowing rune. */
    RUNE("cobbled_deepslate", () -> Blocks.COBBLED_DEEPSLATE),
    /** The colossus's eyes: white and shining, with no pupil. */
    EYE("white_concrete", "white_concrete", "white_concrete", 0xFFFFFF, Shape.FULL, () -> Blocks.CALCITE),
    CLAW("calcite", () -> Blocks.CALCITE),
    SOCKET("blackstone", "blackstone_top", "blackstone_top", () -> Blocks.BLACKSTONE),
    /** The raw mass while it is sculpted, before its skin is carved. */
    SKIN("tuff", () -> Blocks.TUFF),
    // 1.80.0: the hotel inside it (dark oak and white), and the grips of the parkour on its leg
    QUARTZ("quartz_block_side", "quartz_block_top", "quartz_block_bottom", () -> Blocks.QUARTZ_BLOCK),
    PILLAR("quartz_pillar", "quartz_pillar_top", "quartz_pillar_top", () -> Blocks.QUARTZ_PILLAR),
    STRIPPED("stripped_dark_oak_log", "stripped_dark_oak_log_top", "stripped_dark_oak_log_top", () -> Blocks.STRIPPED_DARK_OAK_LOG),
    WOOL("white_wool", () -> Blocks.WHITE_WOOL),
    RED_WOOL("red_wool", () -> Blocks.RED_WOOL),
    BOOKS("bookshelf", "oak_planks", "oak_planks", () -> Blocks.BOOKSHELF),
    GOLD("gold_block", () -> Blocks.GOLD_BLOCK),
    /** A hold to hang from with the use key (the parkour on the leg). */
    GRIP("mossy_cobblestone", () -> Blocks.MOSSY_COBBLESTONE),
    // 1.81.0: more of the hotel
    CONCRETE("white_concrete", () -> Blocks.WHITE_CONCRETE),
    /** The water of a pool or a fountain (drawn as tiles of pale blue). */
    POOL("light_blue_concrete", () -> Blocks.LIGHT_BLUE_CONCRETE),
    GREEN_WOOL("green_wool", () -> Blocks.GREEN_WOOL),
    // 1.82.0: colours and finer stone for the hotel's furnishings
    BLUE_WOOL("blue_wool", () -> Blocks.BLUE_WOOL),
    YELLOW_WOOL("yellow_wool", () -> Blocks.YELLOW_WOOL),
    PURPLE_WOOL("purple_wool", () -> Blocks.PURPLE_WOOL),
    ORANGE_WOOL("orange_wool", () -> Blocks.ORANGE_WOOL),
    BLACK_WOOL("black_wool", () -> Blocks.BLACK_WOOL),
    BRICKS("bricks", () -> Blocks.BRICKS),
    /** A warm lamp (the lanterns are cold). */
    GLOWSTONE("glowstone", () -> Blocks.GLOWSTONE),
    CHISELED_QUARTZ("chiseled_quartz_block", "chiseled_quartz_block_top", "chiseled_quartz_block_top", () -> Blocks.CHISELED_QUARTZ_BLOCK),
    /** The posts of the hotel's rails: dark oak, and gold at their ends. */
    FENCE("dark_oak_planks", "dark_oak_planks", "dark_oak_planks", 0xFFFFFF, Shape.POST, () -> Blocks.DARK_OAK_FENCE),
    GOLD_POST("gold_block", "gold_block", "gold_block", 0xFFFFFF, Shape.POST, () -> Blocks.DARK_OAK_FENCE);

    /** How a cell is drawn and bumped into. */
    public enum Shape {
        /** A whole block. */
        FULL,
        /** A whole block one can see into: its faces against other leaves are left out. */
        LEAVES,
        /** Two crossed planes (a plant): walked through. */
        CROSS,
        /** A thick post. */
        POST
    }

    private static final ColossusMaterial[] ALL = values();

    public final String side;
    public final String top;
    public final String bottom;
    public final int tint;
    public final Shape shape;
    private final Supplier<Block> block;

    ColossusMaterial(String texture, Supplier<Block> block) {
        this(texture, texture, texture, 0xFFFFFF, Shape.FULL, block);
    }

    ColossusMaterial(String side, String top, String bottom, Supplier<Block> block) {
        this(side, top, bottom, 0xFFFFFF, Shape.FULL, block);
    }

    ColossusMaterial(String side, String top, String bottom, int tint, Shape shape, Supplier<Block> block) {
        this.side = side;
        this.top = top;
        this.bottom = bottom;
        this.tint = tint;
        this.shape = shape;
        this.block = block;
    }

    public static ColossusMaterial byId(int id) {
        return ALL[id];
    }

    /** Whether one bumps into it. */
    public boolean solid() {
        return this.shape != Shape.CROSS;
    }

    /** Whether it hides the faces next to it. */
    public boolean hides() {
        return this.shape == Shape.FULL;
    }

    /** Whether it shines of itself. */
    public boolean glows() {
        return this == EYE || this == LANTERN;
    }

    /** Whether one may hang from it. */
    public boolean grips() {
        return this == GRIP;
    }

    /** The block standing for it in the building plot (what blocks set down on the colossus rest against). */
    public BlockState mirror() {
        BlockState state = this.block.get().defaultBlockState();
        return this.shape == Shape.LEAVES ? state.setValue(BlockStateProperties.PERSISTENT, true) : state;
    }
}
