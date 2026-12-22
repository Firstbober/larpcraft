package com.firstbober.larpcraft.biomes;

import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;

/**
 * Lays this jar's biome set over Beta 1.7.3's: a pure classifier that reads a column's pristine terrain
 * and climate, and the resolution hook that applies it to every biome lookup of the overworld.
 *
 * <p>26.4.1 selects by nearest climate; the signals Beta has stand in for them: continentalness is the
 * pristine column (sea or land, and the land's height), temperature and humidity are Beta's climate maps
 * mapped linearly through {@code climate(T) = (T + 1) / 2}, flatness is the land's height, and rivers follow
 * a slow ridge noise. The first matching rule wins; every other column keeps the biome Beta chose.
 */
public final class BiomeOverlay {
    /**
     * Beta's {@code buildTerrain} freezes y = 63 below this temperature. The frozen labels follow that ice,
     * not 26.4.1's own cut of -0.45, so a frozen biome is exactly one that holds ice.
     */
    public static final double ICE_TEMPERATURE = 0.5;
    /** 26.4.1 puts windswept hills on high ground: a land column at least this tall. */
    public static final int HILLS_MIN_TOP = 78;
    /** 26.4.1's temperature bound for hills and swamp, T <= 0.2. */
    public static final double HILLS_MAX_TEMPERATURE = 0.6;
    /** Erosion 0.55..1.0: swamp is low ground only. */
    public static final int SWAMP_MAX_TOP = 70;
    /** Swamp's temperature band T in [-0.45, 0.2]. */
    public static final double SWAMP_MIN_TEMPERATURE = 0.275;
    public static final double SWAMP_MAX_TEMPERATURE = 0.6;
    /** Beta's own wetness cut, which is also what flattens its terrain. */
    public static final double SWAMP_MIN_DOWNFALL = 0.5;

    private BiomeOverlay() {
    }

    /**
     * The biome this jar gives a column, or null where Beta's own biome stands.
     *
     * @param top the y of the pristine column's top block, or -1 when it is empty; a land column's top is
     *            never below sea level, since Beta fills everything under it with water or ice
     * @param sea whether the pristine column holds water or ice at sea level
     * @param ice whether the pristine column holds Beta's ice at sea level
     */
    public static BiomeKind classify(long seed, int x, int z, double temperature, double downfall, int top,
                                     boolean sea, boolean ice) {
        if (BiomeMasks.domeCrest(seed, x, z) > VanillaBlocks.SEA_LEVEL) return BiomeKind.MUSHROOM_FIELDS;
        if (sea) return ice ? BiomeKind.FROZEN_OCEAN : BiomeKind.OCEAN;
        if (top < 0) return null;
        double ridge = Math.abs(BiomeMasks.ridge(seed, x, z));
        if (ridge < BiomeMasks.RIVER_HALF_WIDTH) {
            return temperature < ICE_TEMPERATURE ? BiomeKind.FROZEN_RIVER : BiomeKind.RIVER;
        }
        if (top >= HILLS_MIN_TOP && temperature <= HILLS_MAX_TEMPERATURE) return BiomeKind.WINDSWEPT_HILLS;
        if (top <= SWAMP_MAX_TOP && temperature >= SWAMP_MIN_TEMPERATURE && temperature <= SWAMP_MAX_TEMPERATURE
            && downfall > SWAMP_MIN_DOWNFALL) return BiomeKind.SWAMP;
        return null;
    }

    /** The registered biome a classification names. */
    public static Biome resolve(BiomeKind kind) {
        return switch (kind) {
            case OCEAN -> BiomesFeature.ocean;
            case FROZEN_OCEAN -> BiomesFeature.frozenOcean;
            case RIVER -> BiomesFeature.river;
            case FROZEN_RIVER -> BiomesFeature.frozenRiver;
            case SWAMP -> BiomesFeature.swamp;
            case WINDSWEPT_HILLS -> BiomesFeature.windsweptHills;
            case MUSHROOM_FIELDS -> BiomesFeature.mushroomFields;
        };
    }

    /**
     * Rewrites the entries of a finished {@link BiomeSource#getBiomesInArea(Biome[], int, int, int, int)}
     * call. Entry {@code i} is the column {@code (x + i / depth, z + i % depth)}, as Beta fills it. While
     * the pristine terrain is derived, the climate maps are refreshed for other areas, so Beta's lookup is
     * then run once more over this area before the classifier reads it.
     */
    public static void overlay(World world, BiomeSource source, Biome[] result, int x, int z, int width, int depth) {
        if (PristineTerrain.refreshing || world == null || world.dimension.id != 0) return;
        int count = width * depth;
        boolean outer = PristineTerrain.refreshing;
        PristineTerrain.refreshing = true;
        try {
            for (int i = 0; i < count; i++) {
                PristineTerrain.chunk(world, (x + i / depth) >> 4, (z + i % depth) >> 4);
            }
            source.getBiomesInArea(result, x, z, width, depth);
        } finally {
            PristineTerrain.refreshing = outer;
        }
        for (int i = 0; i < count; i++) {
            int columnX = x + i / depth;
            int columnZ = z + i % depth;
            PristineChunk chunk = PristineTerrain.chunk(world, columnX >> 4, columnZ >> 4);
            BiomeKind kind = chunk.kind(columnX & 15, columnZ & 15);
            if (kind != null) result[i] = resolve(kind);
        }
    }
}
