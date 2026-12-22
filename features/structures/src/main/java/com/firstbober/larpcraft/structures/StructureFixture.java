package com.firstbober.larpcraft.structures;

import com.firstbober.larpcraft.structures.gen.Box;

/** The seed and coordinates the unit tests and the smokes share: a seed-0 world's first mineshaft and village. */
public final class StructureFixture {
    public static final long SEED = 0L;

    /** The mineshaft chunk nearest the origin of a seed-0 world. */
    public static final int MINESHAFT_CHUNK_X = -13;
    public static final int MINESHAFT_CHUNK_Z = -7;
    /** The room as grown, at y 50, before the whole tree moves down. */
    public static final Box MINESHAFT_ROOM_AT_START = new Box(-206, 50, -110, -197, 57, -102);
    /**
     * How far the tree moves down: the top of the whole tree, a two-floored crossing at y 65, lands at 23, so
     * the room ends at y 8 to 15.
     */
    public static final int MINESHAFT_SHIFT = -42;
    public static final int MINESHAFT_PIECES = 148;

    /** The village candidate of region (0, 0) in a seed-0 world; the biome there decides whether a village stands. */
    public static final int VILLAGE_CHUNK_X = 15;
    public static final int VILLAGE_CHUNK_Z = 2;

    private StructureFixture() {
    }
}
