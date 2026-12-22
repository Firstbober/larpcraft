package dev.larpest.core;

import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Presence of Larpest modules on this side.
 *
 * <p>{@link #isLoaded} answers "is the jar installed"; {@link #isInitialized} answers "did its entrypoint
 * finish on this side". Content jars gate optional integration on these; a system jar that is absent
 * means vanilla Beta 1.7.3 behaviour applies.
 */
public final class Features {
    public static final Logger LOGGER = LogManager.getLogger("larpest|features");

    private static final Set<String> INITIALIZED = new LinkedHashSet<>();

    private Features() {
    }

    public static boolean isLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static boolean isInitialized(String modId) {
        synchronized (INITIALIZED) {
            return INITIALIZED.contains(modId);
        }
    }

    /** Modules whose entrypoints finished initializing, in initialization order. */
    public static Set<String> initialized() {
        synchronized (INITIALIZED) {
            return Collections.unmodifiableSet(new LinkedHashSet<>(INITIALIZED));
        }
    }

    /** Called by a module's entrypoint once its own initialization finished. */
    public static void markInitialized(String modId) {
        synchronized (INITIALIZED) {
            if (!INITIALIZED.add(modId)) {
                throw new IllegalStateException(modId + " initialized twice");
            }
        }
        LOGGER.info("Module initialized: {}", modId);
    }
}
