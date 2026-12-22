package com.firstbober.larpcraft.structures.world;

import com.firstbober.larpcraft.structures.gen.Surface;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;

import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The seed-only terrain preview: the same {@link OverworldChunkGenerator#getChunk} call the game makes for the
 * real chunk, run on a throwaway chunk. Heights and base block ids are cached separately; the latter give
 * mineshaft placement stable terrain reads instead of depending on which decoration ran first. Both caches
 * are pure per generator and coordinates, so eviction never changes an answer.
 */
final class TerrainPreview implements Surface {
    private static final int HEIGHT_CAPACITY = 512;
    private static final int BLOCK_CAPACITY = 16;

    // The generator map is weakly keyed by World; neither preview reference may retain that key.
    private final WeakReference<World> world;
    private final long seed;
    private WeakReference<OverworldChunkGenerator> generator = new WeakReference<>(null);
    private final Map<Long, int[]> columns = new LinkedHashMap<>(256, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, int[]> eldest) {
            return size() > HEIGHT_CAPACITY;
        }
    };
    private final Map<Long, short[]> blocks = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, short[]> eldest) {
            return size() > BLOCK_CAPACITY;
        }
    };

    TerrainPreview(World world, long seed) {
        this.world = new WeakReference<>(world);
        this.seed = seed;
    }

    @Override
    public int height(int x, int z) {
        int[] heights = heights(x >> 4, z >> 4);
        return heights[(z & 15) << 4 | (x & 15)];
    }

    private int[] heights(int chunkX, int chunkZ) {
        long key = (long) chunkX << 32 ^ chunkZ & 0xffffffffL;
        synchronized (columns) {
            int[] heights = columns.get(key);
            if (heights == null) {
                Chunk chunk = generate(chunkX, chunkZ);
                heights = new int[256];
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) heights[z << 4 | x] = chunk.getHeight(x, z);
                }
                columns.put(key, heights);
            }
            return heights;
        }
    }

    int block(int x, int y, int z) {
        if (y < 0 || y > 127) return 0;
        int chunkX = x >> 4, chunkZ = z >> 4;
        long key = (long) chunkX << 32 ^ chunkZ & 0xffffffffL;
        synchronized (blocks) {
            short[] chunkBlocks = blocks.get(key);
            if (chunkBlocks == null) {
                Chunk chunk = generate(chunkX, chunkZ);
                chunkBlocks = new short[32768];
                for (int localX = 0; localX < 16; localX++) {
                    for (int localZ = 0; localZ < 16; localZ++) {
                        for (int blockY = 0; blockY < 128; blockY++) {
                            chunkBlocks[index(localX, blockY, localZ)] = (short) chunk.getBlockId(localX, blockY, localZ);
                        }
                    }
                }
                blocks.put(key, chunkBlocks);
            }
            return Short.toUnsignedInt(chunkBlocks[index(x & 15, y, z & 15)]);
        }
    }

    private synchronized Chunk generate(int chunkX, int chunkZ) {
        OverworldChunkGenerator preview = generator.get();
        if (preview == null) {
            World source = world.get();
            if (source == null) throw new IllegalStateException("terrain preview world was collected");
            preview = new OverworldChunkGenerator(source, seed);
            generator = new WeakReference<>(preview);
        }
        return preview.getChunk(chunkX, chunkZ);
    }

    private static int index(int x, int y, int z) {
        return x << 11 | z << 7 | y;
    }
}
