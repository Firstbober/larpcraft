package com.firstbober.larpcraft.biomes;


import com.firstbober.larpcraft.core.Features;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import net.minecraft.client.color.world.FoliageColors;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.registry.BlockRegistryEvent;
import net.modificationstation.stationapi.api.event.world.biome.BiomeRegisterEvent;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.util.Identifier;
import net.modificationstation.stationapi.api.worldgen.biome.BiomeColorProvider;

/**
 * The Beta 1.8 biome set laid over Beta 1.7.3's terrain, with ravines and the mycelium block. Biomes are
 * never saved or sent: each side resolves them from its own seed through {@link BiomeOverlay}, so the
 * registries here only give the labels their properties. StationAPI gives the block its item.
 */
public final class BiomesFeature {
    public static final String MOD_ID = "larpcraft-biomes";
    public static final String MYCELIUM_PATH = "mycelium";

    public static Biome ocean;
    public static Biome frozenOcean;
    public static Biome river;
    public static Biome frozenRiver;
    public static Biome swamp;
    public static Biome windsweptHills;
    public static Biome mushroomFields;
    public static Block mycelium;

    public BiomesFeature() {
        Features.registerToggle(MOD_ID, BiomesConfig::enabled);
    }

    /**
     * Posted while {@code Biome} initialises, before any world exists: the instances are plain
     * {@link LarpcraftBiome}s whose grass and foliage colours are read from Beta's colour maps at the climate
     * 26.4.1 gives each biome. The client colour classes are named only inside the lambda bodies, so the
     * dedicated server never loads them.
     */
    @EventListener
    public static void registerBiomes(BiomeRegisterEvent event) {
        if (!BiomesConfig.enabled()) return;
        ocean = climateColours(new LarpcraftBiome("Ocean", 0x7ba4ff, false), 0.5, 0.5);
        frozenOcean = climateColours(new LarpcraftBiome("Frozen Ocean", 0x7ba4ff, true), 0.5, 0.5);
        river = climateColours(new LarpcraftBiome("River", -1, false), 0.5, 0.5);
        frozenRiver = climateColours(new LarpcraftBiome("Frozen River", -1, true), 0.5, 0.5);
        swamp = new LarpcraftBiome("Swamp", 0x78a7ff, false);
        swamp.setGrassColorProvider((BiomeSource source, int x, int z) ->
            BiomeMasks.swampGrassColor(((BiomeSourceWorld) source).larpcraft$world().getSeed(), x, z));
        swamp.setLeavesColor((BiomeColorProvider) (source, x, z) -> BiomeMasks.SWAMP_GRASS_LIGHT);
        windsweptHills = climateColours(new LarpcraftBiome("Windswept Hills", 0x7da2ff, false), 0.2, 0.3);
        mushroomFields = climateColours(new LarpcraftBiome("Mushroom Fields", 0x77a8ff, false), 0.9, 1.0);
    }

    @EventListener
    public static void registerBlocks(BlockRegistryEvent event) {
        if (!BiomesConfig.enabled()) return;
        mycelium = new MyceliumBlock(Registry.AUTO_ID)
            .setHardness(0.6F)
            .setSoundGroup(Block.DIRT_SOUND_GROUP);
        mycelium.setTranslationKey(Identifier.of(MOD_ID + ":" + MYCELIUM_PATH));
        Registry.register(BlockRegistry.INSTANCE, Identifier.of(MOD_ID + ":" + MYCELIUM_PATH), mycelium);
    }

    /** Runs after registration on both sides; until then the smoke treats the jar as present but not up. */
    @EventListener
    public static void init(InitEvent event) {
        if (!BiomesConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }

    /** Grass and foliage as 26.4.1's biome definitions read them from the colour maps. */
    private static LarpcraftBiome climateColours(LarpcraftBiome biome, double temperature, double downfall) {
        biome.setGrassColorProvider((BiomeSource source, int x, int z) -> GrassColors.getColor(temperature, downfall));
        biome.setLeavesColor((BiomeSource source, int x, int z) -> FoliageColors.getColor(temperature, downfall));
        return biome;
    }
}
