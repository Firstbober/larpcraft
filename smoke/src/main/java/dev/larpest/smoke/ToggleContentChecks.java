package dev.larpest.smoke;

import dev.larpest.core.FoodState;
import net.minecraft.entity.EntityRegistry;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A jar turned off by its config must have registered no content or food provider. Lookups use identifiers
 * so a turned-off jar's classes are never loaded here. Structures register nothing: their
 * absence is a generation check ({@code StructureSmoke#checkAbsent}).
 */
public final class ToggleContentChecks {
    private ToggleContentChecks() {
    }

    public static List<String> failures() {
        List<String> failures = new ArrayList<>();
        Set<String> off = SmokeChecks.off();
        if (off.contains("larpest-hunger") && FoodState.isInstalled()) {
            failures.add("food state provider is installed while larpest-hunger is off");
        }
        if (off.contains("larpest-blocks")) absent(failures, BlockRegistry.INSTANCE, "larpest-blocks:glass_pane");
        if (off.contains("larpest-food")) {
            absent(failures, ItemRegistry.INSTANCE, "larpest-food:melon_seeds");
            absent(failures, BlockRegistry.INSTANCE, "larpest-food:melon_stem");
        }
        if (off.contains("larpest-biomes")) absent(failures, BlockRegistry.INSTANCE, "larpest-biomes:mycelium");
        if (off.contains("larpest-mobs")) {
            absent(failures, ItemRegistry.INSTANCE, "larpest-mobs:ender_pearl");
            absent(failures, BlockRegistry.INSTANCE, "larpest-mobs:infested_stone");
            if (EntityRegistry.create("larpest-mobs:enderman", null) != null) {
                failures.add("larpest-mobs:enderman is registered while its jar is turned off");
            }
        }
        return failures;
    }

    private static <T> void absent(List<String> failures, Registry<T> registry, String id) {
        if (registry.get(Identifier.of(id)) != null) failures.add(id + " is registered while its jar is turned off");
    }
}
