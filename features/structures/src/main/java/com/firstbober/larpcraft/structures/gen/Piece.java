package com.firstbober.larpcraft.structures.gen;

/** One part of a structure, in world space. Subclasses map their local coordinates onto {@link #box}. */
public abstract class Piece {
    public Box box;
    /** The direction the piece faces; null when its local coordinates are world coordinates. */
    public final Dir facing;
    /** Steps from the start piece; a branch ends at 9. */
    public final int depth;

    protected Piece(Box box, Dir facing, int depth) {
        this.box = box;
        this.facing = facing;
        this.depth = depth;
    }

    public abstract String kind();

    public void move(int dx, int dy, int dz) {
        box.move(dx, dy, dz);
    }

    /** Whether the piece's box touches the chunk, with one block of margin for what hangs outside it. */
    public boolean touches(int chunkX, int chunkZ) {
        return box.intersectsXZ(chunkX * 16 - 1, chunkZ * 16 - 1, chunkX * 16 + 16, chunkZ * 16 + 16);
    }

    @Override
    public String toString() {
        return kind() + depth + " " + box;
    }
}
