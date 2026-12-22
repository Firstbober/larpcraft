package com.firstbober.larpcraft.structures.gen;

/** The biome tests a village makes; pure noise, no chunk is needed. */
public interface Biomes {
    /** Whether the biome at a block position can hold a village. */
    boolean village(int x, int z);

    /**
     * Whether every biome sample of the square of {@code half} blocks around a centre is a village biome, as
     * Beta 1.8's {@code areBiomesViable} samples it on a grid of four blocks.
     */
    boolean villageOnly(int centreX, int centreZ, int half);
}
