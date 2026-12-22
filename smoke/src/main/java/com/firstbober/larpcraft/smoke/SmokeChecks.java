package com.firstbober.larpcraft.smoke;

import com.firstbober.larpcraft.core.Features;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Assertions behind {@code gradle smokeServer} / {@code gradle smokeClient} / {@code gradle smokeMatrix}.
 * The mixins in this module print {@code LARPCRAFT-SMOKE: OK|FAIL} and {@code LARPCRAFT-CLIENT-SMOKE: OK|FAIL}
 * and then end the process.
 */
public final class SmokeChecks {
    public static final Logger LOGGER = LogManager.getLogger("larpcraft|smoke");

    /**
     * Set by the Gradle run configuration: the Larpcraft jars this run must see, comma-separated, so a
     * subset run can assert "exactly these jars" rather than "all jars".
     */
    public static final String MODULES_ENV = "LARPCRAFT_SMOKE_MODULES";

    /** The Larpcraft jars this run must find turned off by their configs, comma-separated mod ids; unset otherwise. */
    public static final String OFF_ENV = "LARPCRAFT_SMOKE_OFF";

    private SmokeChecks() {
    }

    /** The mod ids listed in {@link #OFF_ENV}; empty in an ordinary run. */
    public static Set<String> off() {
        String off = System.getenv(OFF_ENV);
        if (off == null || off.isBlank()) return Set.of();
        return Arrays.stream(off.split(",")).map(String::trim).filter(s -> !s.isEmpty())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * Missing jars, entrypoints that did not run, or a Larpcraft jar outside this run's expected set. A jar
     * listed as turned off must be installed with its toggle off, and no other jar may be off.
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
        Set<String> off = off();
        for (String modId : off) {
            if (!modules.contains(modId)) failures.add(OFF_ENV + " lists " + modId + ", which is not part of this run");
        }
        for (String modId : modules) {
            if (!Features.isLoaded(modId)) {
                failures.add(modId + " is not installed");
            } else if (off.contains(modId)) {
                if (Features.isEnabled(modId)) failures.add(modId + " is expected to be turned off, but its config has it on");
            } else if (!Features.isInitialized(modId)) {
                failures.add(modId + " is installed but its entrypoint did not run");
            }
        }
        Set<String> disabled = Features.disabled();
        if (!disabled.equals(off)) failures.add("turned off by their configs: " + disabled + " (expected " + off + ")");
        Set<String> present = new TreeSet<>();
        FabricLoader.getInstance().getAllMods().stream()
            .map(container -> container.getMetadata().getId())
            .filter(id -> id.startsWith("larpcraft") && !id.equals("larpcraft-smoke"))
            .forEach(present::add);
        for (String modId : present) {
            if (!modules.contains(modId)) {
                failures.add(modId + " is installed but not part of this run");
            }
        }
        return failures;
    }
}
