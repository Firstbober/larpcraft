package com.firstbober.larpcraft.structures.gen;

import java.util.List;

/** Inclusive integer bounds of a piece in world space. Mutable so a whole tree can be shifted before it is used. */
public final class Box {
    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;

    public Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
    }

    public int xSpan() {
        return maxX - minX + 1;
    }

    public int ySpan() {
        return maxY - minY + 1;
    }

    public int zSpan() {
        return maxZ - minZ + 1;
    }

    public Box move(int dx, int dy, int dz) {
        minX += dx;
        minY += dy;
        minZ += dz;
        maxX += dx;
        maxY += dy;
        maxZ += dz;
        return this;
    }

    public Box copy() {
        return new Box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public void enclose(Box other) {
        minX = Math.min(minX, other.minX);
        minY = Math.min(minY, other.minY);
        minZ = Math.min(minZ, other.minZ);
        maxX = Math.max(maxX, other.maxX);
        maxY = Math.max(maxY, other.maxY);
        maxZ = Math.max(maxZ, other.maxZ);
    }

    public boolean intersects(Box other) {
        return maxX >= other.minX && minX <= other.maxX
            && maxZ >= other.minZ && minZ <= other.maxZ
            && maxY >= other.minY && minY <= other.maxY;
    }

    /** Horizontal overlap only: the test village pieces use, since each stands at its own height. */
    public boolean intersectsXZ(int minX, int minZ, int maxX, int maxZ) {
        return this.maxX >= minX && this.minX <= maxX && this.maxZ >= minZ && this.minZ <= maxZ;
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    /** The smallest box holding every piece. */
    public static Box enclosing(List<? extends Piece> pieces) {
        Box box = null;
        for (Piece piece : pieces) {
            if (box == null) box = piece.box.copy();
            else box.enclose(piece.box);
        }
        if (box == null) throw new IllegalArgumentException("no pieces");
        return box;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Box box
            && box.minX == minX && box.minY == minY && box.minZ == minZ
            && box.maxX == maxX && box.maxY == maxY && box.maxZ == maxZ;
    }

    @Override
    public int hashCode() {
        return (minX * 31 + minY) * 31 + minZ ^ (maxX * 31 + maxY) * 31 + maxZ;
    }

    @Override
    public String toString() {
        return "[" + minX + ", " + minY + ", " + minZ + " -> " + maxX + ", " + maxY + ", " + maxZ + "]";
    }
}
