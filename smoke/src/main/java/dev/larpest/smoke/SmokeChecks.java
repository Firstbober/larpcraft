package dev.larpest.smoke;

import dev.larpest.core.Features;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Assertions behind {@code gradle smokeServer} / {@code gradle smokeClient} / {@code gradle smokeMatrix}.
 * The mixins in this module print {@code LARPEST-SMOKE: OK|FAIL} and {@code LARPEST-CLIENT-SMOKE: OK|FAIL}
 * and then end the process.
 */
public final class SmokeChecks {
    public static final Logger LOGGER = LogManager.getLogger("larpest|smoke");

    /**
     * Set by the Gradle run configuration: the Larpest jars this run must see, comma-separated, so a
     * subset run can assert "exactly these jars" rather than "all jars".
     */
    public static final String MODULES_ENV = "LARPEST_SMOKE_MODULES";

    private SmokeChecks() {
    }

    /**
     * Missing jars, entrypoints that did not run, or a Larpest jar outside this run's expected set.
     * Same contract on both sides: one jar serves both.
     */
    public static List<String> failures() {
        List<String> failures = new ArrayList<>();
        String expected = System.getenv(MODULES_ENV);
        if (expected == null || expected.isBlank()) {
            failures.add(MODULES_ENV + " is not set; smoke runs are started by Gradle");
            return failures;
        }
        if (!FabricLoader.getInstance().isModLoaded("stationapi")) {
            failures.add("stationapi is not installed");
        }
        List<String> modules = Arrays.stream(expected.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        for (String modId : modules) {
            if (!Features.isLoaded(modId)) {
                failures.add(modId + " is not installed");
            } else if (!Features.isInitialized(modId)) {
                failures.add(modId + " is installed but its entrypoint did not run");
            }
        }
        Set<String> present = new TreeSet<>();
        FabricLoader.getInstance().getAllMods().stream()
            .map(container -> container.getMetadata().getId())
            .filter(id -> id.startsWith("larpest") && !id.equals("larpest-smoke"))
            .forEach(present::add);
        for (String modId : present) {
            if (!modules.contains(modId)) {
                failures.add(modId + " is installed but not part of this run");
            }
        }
        return failures;
    }
}
