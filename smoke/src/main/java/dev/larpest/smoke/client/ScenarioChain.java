package dev.larpest.smoke.client;

import dev.larpest.core.Features;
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
        "larpest-blocks", "larpest-food", "larpest-biomes", "larpest-mobs", "larpest-structures");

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
            case "larpest-food" -> dev.larpest.smoke.food.FOODGameplaySmoke.start(client, priorScenarioFailed);
            case "larpest-biomes" -> dev.larpest.smoke.biomes.BIOMESGameplaySmoke.start(client, priorScenarioFailed);
            case "larpest-mobs" -> dev.larpest.smoke.mobs.MOBSGameplaySmoke.start(client, priorScenarioFailed);
            case "larpest-structures" -> dev.larpest.smoke.structures.STRUCTURESGameplaySmoke.start(client, priorScenarioFailed);
            default -> throw new IllegalArgumentException(feature);
        }
    }
}
