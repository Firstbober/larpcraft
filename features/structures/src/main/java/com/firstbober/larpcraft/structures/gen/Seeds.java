package com.firstbober.larpcraft.structures.gen;

import java.util.Random;

/**
 * 26.4.1's world generation seeding, reproduced with {@link Random}: {@code WorldgenRandom} wraps the 48-bit LCG
 * that {@code java.util.Random} implements with the same constants.
 */
public final class Seeds {
    private Seeds() {
    }

    /** {@code WorldgenRandom#setLargeFeatureWithSalt}. */
    public static Random largeFeatureWithSalt(long seed, int x, int z, int salt) {
        Random random = new Random();
        random.setSeed(x * 341873128712L + z * 132897987541L + seed + salt);
        return random;
    }

    /** {@code WorldgenRandom#setLargeFeatureSeed}. */
    public static Random largeFeature(long seed, int chunkX, int chunkZ) {
        Random random = new Random();
        random.setSeed(seed);
        long xScale = random.nextLong();
        long zScale = random.nextLong();
        random.setSeed(chunkX * xScale ^ chunkZ * zScale ^ seed);
        return random;
    }

    /**
     * {@code WorldgenRandom#setDecorationSeed}: the stream every feature of a chunk draws from. Returns the seed
     * it ended on, which {@link #featureSeed} derives the per-feature streams from.
     */
    public static long decorationSeed(Random random, long seed, int chunkX, int chunkZ) {
        random.setSeed(seed);
        long xScale = random.nextLong() | 1L;
        long zScale = random.nextLong() | 1L;
        long result = chunkX * xScale + chunkZ * zScale ^ seed;
        random.setSeed(result);
        return result;
    }

    /** {@code WorldgenRandom#setFeatureSeed}. */
    public static void featureSeed(Random random, long decorationSeed, int index, int step) {
        random.setSeed(decorationSeed + index + 10000L * step);
    }

    /** The stream one structure step uses while writing into a chunk. */
    public static Random chunkRandom(long worldSeed, long salt, int chunkX, int chunkZ, int index, int step) {
        Random random = new Random();
        long decorationSeed = decorationSeed(random, worldSeed ^ salt, chunkX, chunkZ);
        featureSeed(random, decorationSeed, index, step);
        return random;
    }

    /** A stream bound to one piece of one structure, independent of the assembly stream. */
    public static Random pieceRandom(long seed, long salt, int a, int b, int piece) {
        Random random = largeFeatureWithSalt(seed, a, b, (int) salt);
        random.setSeed(random.nextLong() ^ salt * 31L + piece);
        return random;
    }
}
