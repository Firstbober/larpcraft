package dev.larpest.b18structures;

import dev.larpest.b18structures.gen.Placement;
import dev.larpest.b18structures.gen.mineshaft.Mineshaft;
import dev.larpest.b18structures.gen.mineshaft.MineshaftPiece;
import dev.larpest.b18structures.world.BetaBlockIds;
import dev.larpest.b18structures.world.StructureGenerator;
import dev.larpest.core.Features;
import net.minecraft.world.World;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;
import net.modificationstation.stationapi.api.event.world.gen.WorldGenEvent;

import java.util.List;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * What the rest of the install may ask of this jar: whether it is active, the StationAPI listener, where
 * structures start, and the generator bound to a world once that world has decorated a chunk.
 */
public final class Structures {
    public static final String MOD_ID = "larpest-b18-structures";

    private static final WeakHashMap<World, StructureGenerator> GENERATORS = new WeakHashMap<>();

    private Structures() {
    }

    /** Whether structures generate on this side: the blocks jar is installed and registered its two blocks. */
    public static boolean active() {
        return Features.isLoaded("larpest-b18-blocks") && BetaBlockIds.resolve();
    }

    /**
     * The StationAPI chunk decoration listener: {@code x} and {@code z} are block coordinates of the decorated
     * chunk. Inactive without the blocks jar, and in the Nether and the Skylands, whose generators are not the
     * overworld's.
     */
    public static void decorate(WorldGenEvent.ChunkDecoration event) {
        if (!active() || !(event.worldSource instanceof OverworldChunkGenerator)) return;
        generator(event.world).decorate(event.world, event.x >> 4, event.z >> 4);
    }

    /** The generator of a world, created on its first decorated chunk. */
    public static synchronized StructureGenerator generator(World world) {
        StructureGenerator generator = GENERATORS.get(world);
        if (generator == null) {
            generator = new StructureGenerator(world);
            GENERATORS.put(world, generator);
        }
        return generator;
    }

    /** The generator of a world that has decorated a chunk already, or empty before that. */
    public static synchronized Optional<StructureGenerator> forWorld(World world) {
        return Optional.ofNullable(GENERATORS.get(world));
    }

    /** The mineshaft starting in a chunk of a seed, assembled from the seed alone; empty when none does. */
    public static List<MineshaftPiece> mineshaft(long seed, int chunkX, int chunkZ) {
        return Placement.isMineshaftChunk(seed, chunkX, chunkZ) ? Mineshaft.assemble(seed, chunkX, chunkZ) : List.of();
    }
}
