package com.firstbober.larpcraft.structures.world;

import com.firstbober.larpcraft.structures.gen.AssemblyCache;
import com.firstbober.larpcraft.structures.gen.Placement;
import com.firstbober.larpcraft.structures.gen.mineshaft.Mineshaft;
import com.firstbober.larpcraft.structures.gen.mineshaft.MineshaftPiece;
import com.firstbober.larpcraft.structures.gen.village.Village;
import com.firstbober.larpcraft.structures.gen.village.VillagePiece;
import com.firstbober.larpcraft.structures.gen.village.VillageWriter;
import com.firstbober.larpcraft.structures.StructuresConfig;
import net.minecraft.world.World;

import java.util.List;
import java.util.Optional;

/**
 * The structures of one world: the seed, the terrain preview of its generator, the biome tests and the
 * assembly cache. Decorates a chunk by asking the regions whose structure could reach it, assembling each
 * once, and writing every piece's intersection with the chunk: mineshafts first, villages after.
 */
public final class StructureGenerator {
    private static final int ASSEMBLY_CAPACITY = 32;

    private final long seed;
    private final TerrainPreview preview;
    private final BetaBiomes biomes;
    private final AssemblyCache<List<MineshaftPiece>> mineshafts = new AssemblyCache<>(ASSEMBLY_CAPACITY);
    private final AssemblyCache<Village> villages = new AssemblyCache<>(ASSEMBLY_CAPACITY);

    public StructureGenerator(World world) {
        seed = world.getSeed();
        preview = new TerrainPreview(world, seed);
        biomes = new BetaBiomes(world.method_1781());
    }

    public long seed() {
        return seed;
    }

    /** The mineshaft starting in a chunk, in assembly order; empty when none does. */
    public List<MineshaftPiece> mineshaft(int chunkX, int chunkZ) {
        return mineshafts.get(new AssemblyCache.Key(seed, false, chunkX, chunkZ), () -> Optional.ofNullable(
            Placement.isMineshaftChunk(seed, chunkX, chunkZ) ? Mineshaft.assemble(seed, chunkX, chunkZ) : null)).orElse(List.of());
    }

    /** Whether the chunk's start position lies in a village biome, before the layout decides if a village stands. */
    public boolean villageBiome(int chunkX, int chunkZ) {
        return biomes.village(chunkX * 16 + 5, chunkZ * 16 + 5);
    }

    /** The village starting in a chunk, or empty when its biome is no village biome or it stays too small. */
    public Optional<Village> village(int chunkX, int chunkZ) {
        return villages.get(new AssemblyCache.Key(seed, true, chunkX, chunkZ),
            () -> Optional.ofNullable(Village.assemble(seed, chunkX, chunkZ, preview, biomes)));
    }

    /**
     * Writes every piece of every structure that reaches the chunk, into that chunk only, then the same for
     * each populated neighbour: Beta's lake feature reaches eight blocks past its own chunk, so a neighbour
     * decorated later would otherwise carve through cells this chunk already wrote.
     */
    public void decorate(World world, int chunkX, int chunkZ) {
        if (!StructuresConfig.enabled()) return;
        write(world, chunkX, chunkZ);
        net.minecraft.world.chunk.ChunkSource cache = world.getChunkSource();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                int neighbourX = chunkX + dx, neighbourZ = chunkZ + dz;
                if (!cache.isChunkLoaded(neighbourX, neighbourZ)) continue;
                net.minecraft.world.chunk.Chunk neighbour = cache.getChunk(neighbourX, neighbourZ);
                if (neighbour != null && neighbour.terrainPopulated) write(world, neighbourX, neighbourZ);
            }
        }
    }

    private void write(World world, int chunkX, int chunkZ) {
        BetaChunkView mineView = null;
        for (int sx = chunkX - Placement.MINESHAFT_REACH_CHUNKS; sx <= chunkX + Placement.MINESHAFT_REACH_CHUNKS; sx++) {
            for (int sz = chunkZ - Placement.MINESHAFT_REACH_CHUNKS; sz <= chunkZ + Placement.MINESHAFT_REACH_CHUNKS; sz++) {
                if (!Placement.isMineshaftChunk(seed, sx, sz)) continue;
                List<MineshaftPiece> pieces = mineshaft(sx, sz);
                for (int index = 0; index < pieces.size(); index++) {
                    MineshaftPiece piece = pieces.get(index);
                    if (piece.touches(chunkX, chunkZ)) {
                        if (mineView == null) mineView = new BetaChunkView(world, chunkX, chunkZ, preview, true);
                        piece.postProcess(mineView);
                    }
                }
            }
        }
        BetaChunkView villageView = new BetaChunkView(world, chunkX, chunkZ, preview, false);
        for (int rx = Placement.minVillageRegion(chunkX); rx <= Placement.maxVillageRegion(chunkX); rx++) {
            for (int rz = Placement.minVillageRegion(chunkZ); rz <= Placement.maxVillageRegion(chunkZ); rz++) {
                int[] start = Placement.villageStartChunk(seed, rx, rz);
                if (Math.abs(start[0] - chunkX) > Placement.VILLAGE_REACH_CHUNKS
                    || Math.abs(start[1] - chunkZ) > Placement.VILLAGE_REACH_CHUNKS) continue;
                for (VillagePiece piece : village(start[0], start[1]).map(Village::pieces).orElse(List.of())) {
                    if (piece.touches(chunkX, chunkZ)) VillageWriter.write(piece, villageView);
                }
            }
        }
    }
}
