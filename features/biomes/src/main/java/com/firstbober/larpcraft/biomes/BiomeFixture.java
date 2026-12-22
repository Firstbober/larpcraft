package com.firstbober.larpcraft.biomes;

import java.util.List;

/**
 * The world the smokes play and the columns they visit on it. Seed 1 is also the dedicated smoke server's
 * {@code level-seed}, so the loopback pair resolves the same columns; every site was picked off Beta's
 * pristine terrain for that seed with a margin around each rule, so a one-block rounding difference
 * elsewhere cannot move it out of its biome.
 */
public final class BiomeFixture {
    public static final long SEED = 1L;

    /**
     * A recorded column: where it is, what Beta's pristine terrain and climate are there, and the biome this
     * jar gives it (null: Beta's own biome stands).
     */
    public record Site(String name, BiomeKind kind, int x, int z, int top, boolean sea, boolean ice,
                       double temperature, double downfall) {
        public int chunkX() {
            return x >> 4;
        }

        public int chunkZ() {
            return z >> 4;
        }
    }

    /** Deep warm sea at the origin: Beta's floor is gravel after this jar. */
    public static final Site OCEAN = new Site("ocean", BiomeKind.OCEAN, 4, 4, 63, true, false, 0.984756, 0.047670);
    /** A sea-level shore on the river that runs past the origin, with its gravel floor at y = 58. */
    public static final Site RIVER = new Site("river", BiomeKind.RIVER, -12, -112, 63, false, false, 0.975545, 0.490125);
    /** A column no mask touches: Beta's own biome and surface stand. */
    public static final Site VANILLA = new Site("vanilla", null, -60, 69, 67, false, false, 0.899214, 0.187385);
    /** The cold coast north-east of the origin: four sites within a hundred blocks of each other. */
    public static final Site WINDSWEPT_HILLS = new Site("windswept_hills", BiomeKind.WINDSWEPT_HILLS, 347, 1150, 80, false, false, 0.538394, 0.581447);
    public static final Site FROZEN_RIVER = new Site("frozen_river", BiomeKind.FROZEN_RIVER, 441, 1119, 72, false, false, 0.420101, 0.877787);
    public static final Site SWAMP = new Site("swamp", BiomeKind.SWAMP, 363, 1089, 63, false, false, 0.538608, 0.733864);
    public static final Site FROZEN_OCEAN = new Site("frozen_ocean", BiomeKind.FROZEN_OCEAN, 375, 1081, 63, true, true, 0.467135, 0.854792);
    /** The crest of a dome (crest 66) raised through terrain of 74: mycelium over three dirt. */
    public static final Site MUSHROOM_FIELDS = new Site("mushroom_fields", BiomeKind.MUSHROOM_FIELDS, -1902, -350, 74, false, false, 0.983268, 0.545464);

    public static final List<Site> SITES = List.of(OCEAN, RIVER, VANILLA, WINDSWEPT_HILLS, FROZEN_RIVER, SWAMP,
        FROZEN_OCEAN, MUSHROOM_FIELDS);

    /** The centre of the ravine the source chunk (-1, -6) starts: eleven blocks of air from y = 31. */
    public static final int RAVINE_X = 0;
    public static final int RAVINE_Y = 36;
    public static final int RAVINE_Z = -97;
    public static final int RAVINE_SOURCE_CHUNK_X = -1;
    public static final int RAVINE_SOURCE_CHUNK_Z = -6;
    /** {@code (localX * 16 + localZ) * 128 + y} of the ravine centre in its chunk. */
    public static final int RAVINE_INDEX = (RAVINE_X & 15) * 16 * 128 + (RAVINE_Z & 15) * 128 + RAVINE_Y;

    private BiomeFixture() {
    }
}
