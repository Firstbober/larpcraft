package com.firstbober.larpcraft.structures.gen;

/** Beta block metadata by world direction, for the blocks a structure places with a facing. */
public final class Metas {
    private Metas() {
    }

    /** Torch hanging on a wall: 1 {@code -x}, 2 {@code +x}, 3 {@code -z}, 4 {@code +z}; 5 stands on the floor. */
    public static int torch(Dir wall) {
        return switch (wall) {
            case WEST -> 1;
            case EAST -> 2;
            case NORTH -> 3;
            default -> 4;
        };
    }

    /** Ladder leaning on a wall: 2 {@code +z}, 3 {@code -z}, 4 {@code +x}, 5 {@code -x}. */
    public static int ladder(Dir wall) {
        return switch (wall) {
            case SOUTH -> 2;
            case NORTH -> 3;
            case EAST -> 4;
            default -> 5;
        };
    }

    /** Stairs rising toward a direction: 0 {@code +x}, 1 {@code -x}, 2 {@code +z}, 3 {@code -z}. */
    public static int stairs(Dir ascend) {
        return switch (ascend) {
            case EAST -> 0;
            case WEST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
    }

    /** Furnace front on a face: 2 {@code -z}, 3 {@code +z}, 4 {@code -x}, 5 {@code +x}. */
    public static int furnace(Dir front) {
        return switch (front) {
            case NORTH -> 2;
            case SOUTH -> 3;
            case WEST -> 4;
            default -> 5;
        };
    }

    /** Pane and bars connection bit: 1 {@code -z}, 2 {@code +x}, 4 {@code +z}, 8 {@code -x}. */
    public static int paneBit(Dir side) {
        return switch (side) {
            case NORTH -> 1;
            case EAST -> 2;
            case SOUTH -> 4;
            default -> 8;
        };
    }

    /**
     * The lower half of a closed wooden door in a wall running along {@code front}'s perpendicular: 1 puts the
     * panel on the block's {@code -z} edge, 0 on its {@code -x} edge. The upper half adds 8.
     */
    public static int door(Dir front) {
        return front.isZAxis() ? 1 : 0;
    }
}
