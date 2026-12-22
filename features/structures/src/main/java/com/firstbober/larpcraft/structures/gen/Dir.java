package com.firstbober.larpcraft.structures.gen;

/**
 * The four horizontal directions in the order of 26.4.1's {@code Direction#get2DDataValue}:
 * SOUTH 0, WEST 1, NORTH 2, EAST 3.
 */
public enum Dir {
    SOUTH(0, 0, 1),
    WEST(1, -1, 0),
    NORTH(2, 0, -1),
    EAST(3, 1, 0);

    /** {@code Direction#get2DDataValue}. */
    public final int data2D;
    public final int stepX;
    public final int stepZ;

    Dir(int data2D, int stepX, int stepZ) {
        this.data2D = data2D;
        this.stepX = stepX;
        this.stepZ = stepZ;
    }

    public static Dir by2D(int value) {
        return values()[value & 3];
    }

    public Dir opposite() {
        return by2D(data2D + 2);
    }

    /** As seen from above with north up: NORTH to EAST to SOUTH to WEST. */
    public Dir clockwise() {
        return by2D(data2D + 1);
    }

    public Dir counterClockwise() {
        return by2D(data2D + 3);
    }

    public boolean isZAxis() {
        return this == NORTH || this == SOUTH;
    }
}
