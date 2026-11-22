package com.marco.otherside.worldgen.castle;

import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * One piece of the Void Castle's plan: a box of blocks and what goes at each place in it ({@code null}: leave what is
 * there). Pieces are laid in order, each over the ones before, so a hall is first built solid, then carved out, then
 * furnished.
 */
public record Piece(int x0, int y0, int z0, int x1, int y1, int z1, Fill fill) {

    @FunctionalInterface
    public interface Fill {
        @Nullable
        BlockState at(int x, int y, int z);
    }

    public static Piece of(int xa, int ya, int za, int xb, int yb, int zb, Fill fill) {
        return new Piece(Math.min(xa, xb), Math.min(ya, yb), Math.min(za, zb), Math.max(xa, xb), Math.max(ya, yb), Math.max(za, zb), fill);
    }

    public boolean contains(int x, int y, int z) {
        return x >= this.x0 && x <= this.x1 && y >= this.y0 && y <= this.y1 && z >= this.z0 && z <= this.z1;
    }

    public boolean meets(int xa, int za, int xb, int zb) {
        return this.x1 >= xa && this.x0 <= xb && this.z1 >= za && this.z0 <= zb;
    }
}
