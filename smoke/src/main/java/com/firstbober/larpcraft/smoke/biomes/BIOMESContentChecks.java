package com.firstbober.larpcraft.smoke.biomes;

import com.firstbober.larpcraft.biomes.BiomesFeature;
import com.firstbober.larpcraft.biomes.BiomeFixture;
import com.firstbober.larpcraft.biomes.BiomeOverlay;
import com.firstbober.larpcraft.core.Features;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Registration and resolution checks for {@code larpcraft-biomes}: the mycelium block and its item resolve
 * by identifier, the seven biomes exist with their precipitation, and the overworld source gives every
 * recorded column its recorded biome.
 */
public final class BIOMESContentChecks {
    private static final String MOD = "larpcraft-biomes";
    private static final Identifier MYCELIUM = Identifier.of(MOD + ":" + BiomesFeature.MYCELIUM_PATH);

    private BIOMESContentChecks() {
    }

    /** Content registration; empty when the jar is absent or not up yet. */
    public static List<String> failures() {
        List<String> failures = new ArrayList<>();
        if (!Features.isInitialized(MOD)) return failures;
        Block block = BlockRegistry.INSTANCE.get(MYCELIUM);
        Item item = ItemRegistry.INSTANCE.get(MYCELIUM);
        if (block == null) failures.add(MOD + " did not register " + MYCELIUM);
        else {
            if (block.id < 256) failures.add(MYCELIUM + " took vanilla block id " + block.id);
            if (item == null || item != block.asItem()) failures.add(MYCELIUM + " has no block item under its identifier");
            else if (item.id <= 1023) failures.add(MYCELIUM + " took vanilla item id " + item.id);
            if (block.getHardness() != 0.6F) failures.add(MYCELIUM + " hardness " + block.getHardness() + " is not 0.6");
        }
        failures.addAll(biomeFailures(BiomesFeature.ocean, "ocean", false));
        failures.addAll(biomeFailures(BiomesFeature.frozenOcean, "frozen_ocean", true));
        failures.addAll(biomeFailures(BiomesFeature.river, "river", false));
        failures.addAll(biomeFailures(BiomesFeature.frozenRiver, "frozen_river", true));
        failures.addAll(biomeFailures(BiomesFeature.swamp, "swamp", false));
        failures.addAll(biomeFailures(BiomesFeature.windsweptHills, "windswept_hills", false));
        failures.addAll(biomeFailures(BiomesFeature.mushroomFields, "mushroom_fields", false));
        return failures;
    }

    /** The overworld biome source of {@code world} gives every recorded column its recorded biome. */
    public static List<String> biomeFailures(World world) {
        List<String> failures = new ArrayList<>();
        BiomeSource source = world.method_1781();
        for (BiomeFixture.Site site : BiomeFixture.SITES) {
            Biome biome = source.getBiome(site.x(), site.z());
            Biome expected = site.kind() == null ? null : BiomeOverlay.resolve(site.kind());
            if (expected == null) {
                if (biome == BiomesFeature.ocean || biome == BiomesFeature.frozenOcean || biome == BiomesFeature.river
                    || biome == BiomesFeature.frozenRiver || biome == BiomesFeature.swamp || biome == BiomesFeature.windsweptHills
                    || biome == BiomesFeature.mushroomFields) {
                    failures.add("vanilla column " + site.x() + "," + site.z() + " took " + biome.name);
                }
            } else if (biome != expected) {
                failures.add(site.name() + " column " + site.x() + "," + site.z() + " resolved " + name(biome));
            }
        }
        return failures;
    }

    /** {@code kind@x,z} for every recorded column, the string both multiplayer sides print. */
    public static String resolvedBiomes(World world) {
        BiomeSource source = world.method_1781();
        StringBuilder text = new StringBuilder();
        for (BiomeFixture.Site site : BiomeFixture.SITES) {
            if (text.length() > 0) text.append(';');
            text.append(name(source.getBiome(site.x(), site.z()))).append('@').append(site.x()).append(',').append(site.z());
        }
        return text.toString();
    }

    private static List<String> biomeFailures(Biome biome, String path, boolean snow) {
        List<String> failures = new ArrayList<>();
        if (biome == null) {
            failures.add(MOD + " did not register biome " + path);
            return failures;
        }
        if (biome.canSnow() != snow) failures.add(path + " canSnow()=" + biome.canSnow());
        if (biome.canRain() == snow) failures.add(path + " canRain()=" + biome.canRain());
        return failures;
    }

    private static String name(Biome biome) {
        return String.valueOf(biome.name).toLowerCase().replace(' ', '_');
    }
}
