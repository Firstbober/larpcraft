package com.firstbober.larpcraft.structures.gen;

/**
 * What a piece may see of the world while one chunk is decorated. Every coordinate is a world coordinate; a
 * position outside the decorated chunk reads as air and is never written, so a piece spanning several chunks
 * writes the same intersection whichever chunk asks first.
 */
public interface WorldAccess {
    int MIN_Y = 0;
    int MAX_Y = 127;

    boolean inChunk(int x, int y, int z);
    /** The decorated chunk's origin. */
    int chunkMinX();

    int chunkMinZ();

    /** Block id, 0 outside the chunk or in air. */
    int block(int x, int y, int z);

    /** Writes without notifying neighbours; ignored outside the chunk. */
    void set(int x, int y, int z, int id, int meta);

    /** Beta's solid-face test: {@code World#shouldSuffocate}. False outside the chunk. */
    boolean sturdy(int x, int y, int z);

    /** Whether a fence may hang from the block: sturdy and not sand or gravel. */
    boolean canHangFrom(int x, int y, int z);

    boolean liquid(int x, int y, int z);

    /**
     * The generation-time surface of a column: the first free block above the terrain, from the seed-only
     * preview. Available for any column, inside the chunk or not.
     */
    int surface(int x, int z);

    /** The Beta block id of a kind, 0 when the kind is unavailable. */
    int id(BlockKey key);

    /**
     * A chest minecart on a rail cell, carrying {@code chests/abandoned_mineshaft} rolled from the seed
     * ({@code random.nextLong()} of that chest cell's piece stream), into 27 slots.
     */
    void chestMinecart(int x, int y, int z, long lootSeed);

    /** A spawner whose mob is the entity identifier, or nothing when that mob's jar is absent. */
    void spawner(int x, int y, int z, String entityId);

    /** A chest holding the slots ({@code null} where empty). */
    void chest(int x, int y, int z, LootStack[] slots);
}
