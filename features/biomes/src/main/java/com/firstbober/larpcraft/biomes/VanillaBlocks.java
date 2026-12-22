package com.firstbober.larpcraft.biomes;

/**
 * The Beta 1.7.3 blocks the world generation reads or writes inside a chunk's legacy {@code byte[]}. The
 * ids are fixed by the save format; naming them here keeps the generator testable without the block
 * registry, and only vanilla ids can travel through that array anyway.
 */
final class VanillaBlocks {
    /** Beta's sea level: water up to and including this y, ice on top of it where the climate is cold. */
    static final int SEA_LEVEL = 63;

    static final int AIR = 0;
    static final int STONE = 1;
    static final int GRASS_BLOCK = 2;
    static final int DIRT = 3;
    static final int BEDROCK = 7;
    static final int FLOWING_WATER = 8;
    static final int WATER = 9;
    static final int SAND = 12;
    static final int GRAVEL = 13;
    static final int SANDSTONE = 24;
    static final int ICE = 79;

    private VanillaBlocks() {
    }

    static boolean isWater(int id) {
        return id == WATER || id == FLOWING_WATER;
    }

    /** Anything a column is built from, as opposed to air and the two sea-level fluids. */
    static boolean isSolid(int id) {
        return id != AIR && !isWater(id) && id != ICE;
    }
}
