package com.marco.otherside.colossus;

import javax.annotation.Nullable;

/**
 * 1.79.0: one rigid piece of the colossus as a grid of cells in its own frame (the cell from x to x+1, and so on): the
 * client draws it from this, and the same grid is what one bumps into.
 */
public final class ColossusShape {

    public final int minX;
    public final int minY;
    public final int minZ;
    public final int maxX;
    public final int maxY;
    public final int maxZ;
    private final int sizeY;
    private final int sizeZ;
    /** 0: empty; otherwise one above the material's ordinal. */
    private final byte[] cells;

    public ColossusShape(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.sizeY = maxY - minY + 1;
        this.sizeZ = maxZ - minZ + 1;
        this.cells = new byte[(maxX - minX + 1) * this.sizeY * this.sizeZ];
    }

    public boolean in(int x, int y, int z) {
        return x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
    }

    private int index(int x, int y, int z) {
        return ((x - this.minX) * this.sizeY + y - this.minY) * this.sizeZ + z - this.minZ;
    }

    @Nullable
    public ColossusMaterial get(int x, int y, int z) {
        if (!this.in(x, y, z)) {
            return null;
        }
        byte c = this.cells[this.index(x, y, z)];
        return c == 0 ? null : ColossusMaterial.byId(c - 1);
    }

    public void set(int x, int y, int z, @Nullable ColossusMaterial material) {
        if (this.in(x, y, z)) {
            this.cells[this.index(x, y, z)] = material == null ? 0 : (byte) (material.ordinal() + 1);
        }
    }

    /** Sets it only where there is nothing yet. */
    public void fill(int x, int y, int z, ColossusMaterial material) {
        if (this.in(x, y, z) && this.cells[this.index(x, y, z)] == 0) {
            this.cells[this.index(x, y, z)] = (byte) (material.ordinal() + 1);
        }
    }

    public boolean filled(int x, int y, int z) {
        return this.in(x, y, z) && this.cells[this.index(x, y, z)] != 0;
    }

    public boolean solid(int x, int y, int z) {
        ColossusMaterial m = this.get(x, y, z);
        return m != null && m.solid();
    }

    /** Whether the cell is hidden on every side (nothing of it can ever be seen). */
    public boolean buried(int x, int y, int z) {
        return this.hidden(x + 1, y, z) && this.hidden(x - 1, y, z) && this.hidden(x, y + 1, z) && this.hidden(x, y - 1, z)
                && this.hidden(x, y, z + 1) && this.hidden(x, y, z - 1);
    }

    private boolean hidden(int x, int y, int z) {
        ColossusMaterial m = this.get(x, y, z);
        return m != null && m.hides();
    }
}
