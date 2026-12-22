package com.firstbober.larpcraft.biomes;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.biome.Biome;

/**
 * One of this jar's biomes. {@code Biome#Biome()} keeps Beta's default spawn lists and tree roll, so spawning
 * and Beta's own 0–1 oaks are unchanged; the frozen variants only add snow on top of Beta's ice sheets.
 */
public class LarpcraftBiome extends Biome {
    /** Negative keeps Beta's climate formula, which is what 26.4.1 leaves the river with. */
    private final int skyColor;

    LarpcraftBiome(String name, int skyColor, boolean snow) {
        super();
        this.skyColor = skyColor;
        if (snow) this.enableSnow();
        this.setName(name);
    }

    @Environment(EnvType.CLIENT)
    @Override
    public int getSkyColor(float temperature) {
        return skyColor < 0 ? super.getSkyColor(temperature) : skyColor;
    }
}
