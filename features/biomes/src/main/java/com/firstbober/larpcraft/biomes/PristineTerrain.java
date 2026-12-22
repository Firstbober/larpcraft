package com.firstbober.larpcraft.biomes;

import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Derives Beta 1.7.3's pristine terrain per chunk: a private {@link OverworldChunkGenerator} built exactly
 * as {@code Dimension#createChunkGenerator} builds the live one, so every noise matches, runs
 * {@code buildTerrain} into a scratch array. The result is memoised per world and chunk, and evicted freely:
 * it is a pure function of the seed, so a recomputed chunk is the same chunk.
 *
 * <p>Before the call the live {@link BiomeSource#getBiomesInArea(int, int, int, int)} refreshes the climate
 * maps for the chunk as {@code getChunk} does; the four public buffers are saved and restored around it,
 * because StationAPI's {@code OverworldWorldSourceMixin} nulls them inside {@code buildTerrain}.
 */
final class PristineTerrain {
    /** Chunks kept per world; each record is a few kilobytes. */
    private static final int MAX_CACHED_CHUNKS = 1024;
    private static final LinkedHashMap<Long, PristineChunk> CACHE = new LinkedHashMap<>(256, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, PristineChunk> eldest) {
            return size() > MAX_CACHED_CHUNKS;
        }
    };
    private static final byte[] SCRATCH = new byte[32768];
    /**
     * Set while the terrain of a chunk is being derived, during which the climate maps are sampled for
     * other areas; the biome overlay lets those inner lookups through untouched.
     */
    static boolean refreshing;
    private static World cachedWorld;
    private static OverworldChunkGenerator generator;

    private PristineTerrain() {
    }

    static PristineChunk chunk(World world, int chunkX, int chunkZ) {
        if (world != cachedWorld) {
            CACHE.clear();
            cachedWorld = world;
            generator = null;
        }
        long key = (chunkX & 0xFFFFFFFFL) << 32 | (chunkZ & 0xFFFFFFFFL);
        PristineChunk chunk = CACHE.get(key);
        if (chunk != null) return chunk;

        BiomeSource source = world.method_1781();
        double[] temperatures = source.temperatureMap;
        double[] downfalls = source.downfallMap;
        double[] weirdness = source.weirdnessMap;
        Biome[] biomes = source.biomes;
        boolean outer = refreshing;
        refreshing = true;
        try {
            source.getBiomesInArea(chunkX * 16, chunkZ * 16, 16, 16);
            double[] chunkTemperatures = source.temperatureMap;
            double[] chunkDownfalls = source.downfallMap;
            if (generator == null) generator = new OverworldChunkGenerator(world, world.getSeed());
            generator.buildTerrain(chunkX, chunkZ, SCRATCH, source.biomes, chunkTemperatures);
            chunk = new PristineChunk(world.getSeed(), chunkX, chunkZ, SCRATCH, chunkTemperatures, chunkDownfalls);
            CACHE.put(key, chunk);
            return chunk;
        } finally {
            refreshing = outer;
            source.temperatureMap = temperatures;
            source.downfallMap = downfalls;
            source.weirdnessMap = weirdness;
            source.biomes = biomes;
        }
    }
}
