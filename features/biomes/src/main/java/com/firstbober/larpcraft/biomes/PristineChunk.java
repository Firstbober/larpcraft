package com.firstbober.larpcraft.biomes;

/**
 * Beta 1.7.3's own terrain for one chunk before this jar edits it, with the climate the chunk was generated
 * under: the top of every column, what lies at sea level, and the biome each column takes. Column
 * {@code i} is {@code localX * 16 + localZ}, the order Beta fills its biome and block arrays in.
 */
public final class PristineChunk {
    public final long seed;
    public final int chunkX;
    public final int chunkZ;
    /** The y of each column's top block, or -1 for an empty column. */
    public final byte[] top = new byte[256];
    /** Whether each column holds water or ice at sea level, which makes it a sea whatever the biome says. */
    public final boolean[] sea = new boolean[256];
    /** Whether each column lies under Beta's ice sheet. */
    public final boolean[] ice = new boolean[256];
    public final float[] temperature = new float[256];
    public final float[] downfall = new float[256];
    private final BiomeKind[] kinds = new BiomeKind[256];

    /**
     * Reads the chunk Beta's generator produced in {@code blocks} ({@code (localX * 16 + localZ) * 128 + y})
     * together with the climate maps its 16×16 lookup sampled, and classifies every column.
     */
    public PristineChunk(long seed, int chunkX, int chunkZ, byte[] blocks, double[] temperatures, double[] downfalls) {
        this.seed = seed;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int column = column(localX, localZ);
                int base = column * 128;
                int top = -1;
                for (int y = 127; y >= 0; y--) {
                    if (blocks[base + y] != 0) {
                        top = y;
                        break;
                    }
                }
                int seaLevel = blocks[base + VanillaBlocks.SEA_LEVEL] & 0xFF;
                this.top[column] = (byte) top;
                this.sea[column] = VanillaBlocks.isWater(seaLevel) || seaLevel == VanillaBlocks.ICE;
                this.ice[column] = seaLevel == VanillaBlocks.ICE;
                this.temperature[column] = (float) temperatures[column];
                this.downfall[column] = (float) downfalls[column];
                this.kinds[column] = BiomeOverlay.classify(seed, chunkX * 16 + localX, chunkZ * 16 + localZ,
                    temperatures[column], downfalls[column], top, this.sea[column], this.ice[column]);
            }
        }
    }

    /** The index of a column in every per-column array of this record. */
    public static int column(int localX, int localZ) {
        return localX * 16 + localZ;
    }

    /** The biome this jar gives the column, or null where Beta's own biome stands. */
    public BiomeKind kind(int localX, int localZ) {
        return kinds[column(localX & 15, localZ & 15)];
    }
}
