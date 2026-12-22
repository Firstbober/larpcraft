package com.firstbober.larpcraft.structures.gen;

import java.util.Random;

/**
 * Where structures start (26.4.1 {@code RandomSpreadStructurePlacement}, {@code AbstractSpreadingStructurePlacement}):
 * pure functions of the world seed and the coordinates, so any chunk can be decorated on its own.
 */
public final class Placement {
    public static final int VILLAGE_SPACING = 34;
    public static final int VILLAGE_SEPARATION = 8;
    public static final int VILLAGE_SALT = 10387312;
    /** A village reaches at most 112 blocks from its well, which is 8 chunks away. */
    public static final int VILLAGE_REACH_CHUNKS = 8;
    /** Mineshaft reach: 80 blocks from the room corner, plus the longest piece, is 6 chunks. */
    public static final int MINESHAFT_REACH_CHUNKS = 6;
    public static final double MINESHAFT_FREQUENCY = 0.004;

    private Placement() {
    }

    /**
     * The chunk that starts the village of region ({@code regionX}, {@code regionZ}): the region origin plus
     * {@code nextInt(spacing - separation)} on both axes.
     */
    public static int[] villageStartChunk(long seed, int regionX, int regionZ) {
        Random random = Seeds.largeFeatureWithSalt(seed, regionX, regionZ, VILLAGE_SALT);
        int limit = VILLAGE_SPACING - VILLAGE_SEPARATION;
        return new int[]{regionX * VILLAGE_SPACING + random.nextInt(limit), regionZ * VILLAGE_SPACING + random.nextInt(limit)};
    }

    /** The first region whose village can reach the chunk. */
    public static int minVillageRegion(int chunk) {
        return Math.floorDiv(chunk - VILLAGE_REACH_CHUNKS, VILLAGE_SPACING);
    }

    /** The last region whose village can reach the chunk. */
    public static int maxVillageRegion(int chunk) {
        return Math.floorDiv(chunk + VILLAGE_REACH_CHUNKS, VILLAGE_SPACING);
    }

    /** {@code legacy_type_3}: a chunk starts a mineshaft when a draw seeded like the structure's own stream is below 0.004. */
    public static boolean isMineshaftChunk(long seed, int chunkX, int chunkZ) {
        Random random = Seeds.largeFeature(seed, chunkX, chunkZ);
        return random.nextDouble() < MINESHAFT_FREQUENCY;
    }
}
