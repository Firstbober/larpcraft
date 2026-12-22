package com.firstbober.larpcraft.structures.world;

import com.firstbober.larpcraft.structures.gen.Biomes;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;

import java.lang.ref.WeakReference;
import java.util.Set;

/** The village biome tests over Beta's biome source: plains, savanna and desert, sampled on a grid of four. */
final class BetaBiomes implements Biomes {
    private static final Set<Biome> VILLAGE_BIOMES = Set.of(Biome.PLAINS, Biome.SAVANNA, Biome.DESERT);
    private static final int GRID = 4;

    // Sibling biome sources can hold their owning world.
    private final WeakReference<BiomeSource> source;

    BetaBiomes(BiomeSource source) {
        this.source = new WeakReference<>(source);
    }

    @Override
    public boolean village(int x, int z) {
        return VILLAGE_BIOMES.contains(source.get().getBiome(x, z));
    }

    @Override
    public boolean villageOnly(int centreX, int centreZ, int half) {
        int minX = Math.floorDiv(centreX - half, GRID), maxX = Math.floorDiv(centreX + half, GRID);
        int minZ = Math.floorDiv(centreZ - half, GRID), maxZ = Math.floorDiv(centreZ + half, GRID);
        BiomeSource sampler = source.get();
        for (int gx = minX; gx <= maxX; gx++) {
            for (int gz = minZ; gz <= maxZ; gz++) {
                if (!VILLAGE_BIOMES.contains(sampler.getBiome(gx << 2, gz << 2))) return false;
            }
        }
        return true;
    }
}
