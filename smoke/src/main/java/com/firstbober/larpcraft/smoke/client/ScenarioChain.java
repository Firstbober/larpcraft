package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.core.Features;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * The content jars' singleplayer scenarios, in run order. Each one hands the open game to the next jar that is
 * loaded, and the last one to run ends the process with the run's status, so a selection of any subset of them
 * plays every scenario in one boot.
 */
@Environment(EnvType.CLIENT)
public final class ScenarioChain {
    private static final List<String> ORDER = List.of(
        "larpcraft-blocks", "larpcraft-food", "larpcraft-biomes", "larpcraft-mobs", "larpcraft-structures");

    private ScenarioChain() {
    }

    /** Starts the first loaded scenario after {@code after}, or ends the process when none is left. */
    public static void next(Minecraft client, String after, boolean priorScenarioFailed) {
        for (int i = ORDER.indexOf(after) + 1; i < ORDER.size(); i++) {
            String feature = ORDER.get(i);
            if (Features.isEnabled(feature)) {
                start(feature, client, priorScenarioFailed);
                return;
            }
        }
        System.exit(priorScenarioFailed ? 1 : 0);
    }

    private static void start(String feature, Minecraft client, boolean priorScenarioFailed) {
        switch (feature) {
            case "larpcraft-food" -> com.firstbober.larpcraft.smoke.food.FOODGameplaySmoke.start(client, priorScenarioFailed);
            case "larpcraft-biomes" -> com.firstbober.larpcraft.smoke.biomes.BIOMESGameplaySmoke.start(client, priorScenarioFailed);
            case "larpcraft-mobs" -> com.firstbober.larpcraft.smoke.mobs.MOBSGameplaySmoke.start(client, priorScenarioFailed);
            case "larpcraft-structures" -> com.firstbober.larpcraft.smoke.structures.STRUCTURESGameplaySmoke.start(client, priorScenarioFailed);
            default -> throw new IllegalArgumentException(feature);
        }
    }
}
