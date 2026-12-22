package com.firstbober.larpcraft.core;

import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Presence of Larpcraft modules on this side.
 *
 * <p>{@link #isLoaded} answers "is the jar installed", {@link #isEnabled} "is it installed and turned on
 * at startup", and {@link #isInitialized} "did its entrypoint finish and is it on". A jar that is turned
 * off registers no gameplay content. Gate optional integration on {@link #isEnabled} during registration
 * and on {@link #isInitialized} afterwards. An absent or disabled system jar leaves vanilla behaviour.
 */
public final class Features {
    public static final Logger LOGGER = LogManager.getLogger("larpcraft|features");

    private static final Map<String, BooleanSupplier> TOGGLES = new ConcurrentHashMap<>();

    private static final Set<String> INITIALIZED = new LinkedHashSet<>();

    private Features() {
    }

    public static boolean isLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    /**
     * Called once from a jar's entrypoint constructor, before any registry event. The supplier returns
     * the startup decision captured by GCAPI before registry events, or the default before that capture.
     */
    public static void registerToggle(String modId, BooleanSupplier enabled) {
        if (TOGGLES.put(modId, enabled) != null) {
            throw new IllegalStateException(modId + " registered its toggle twice");
        }
    }

    /** Installed and turned on. A jar without a toggle counts as on. */
    public static boolean isEnabled(String modId) {
        BooleanSupplier toggle = TOGGLES.get(modId);
        return isLoaded(modId) && (toggle == null || toggle.getAsBoolean());
    }

    /** Installed jars that are turned off, by mod id. Empty until the configs are read. */
    public static Set<String> disabled() {
        Set<String> disabled = new TreeSet<>();
        for (String modId : TOGGLES.keySet()) {
            if (!isEnabled(modId)) disabled.add(modId);
        }
        return disabled;
    }

    /**
     * Whether the module's entrypoint finished initializing and it is on. {@code InitEvent} can run before
     * config load, so the recorded initialization alone cannot tell whether a feature is on.
     */
    public static boolean isInitialized(String modId) {
        synchronized (INITIALIZED) {
            return INITIALIZED.contains(modId) && isEnabled(modId);
        }
    }

    /** Modules whose entrypoints finished initializing and that are on, in initialization order. */
    public static Set<String> initialized() {
        synchronized (INITIALIZED) {
            Set<String> initialized = new LinkedHashSet<>();
            for (String modId : INITIALIZED) {
                if (isEnabled(modId)) initialized.add(modId);
            }
            return Collections.unmodifiableSet(initialized);
        }
    }

    /** Called by a module's entrypoint once its own initialization finished; see {@link #isInitialized}. */
    public static void markInitialized(String modId) {
        synchronized (INITIALIZED) {
            if (!isEnabled(modId)) {
                throw new IllegalStateException(modId + " initialized while turned off");
            }
            if (!INITIALIZED.add(modId)) {
                throw new IllegalStateException(modId + " initialized twice");
            }
        }
        LOGGER.info("Module initialized: {}", modId);
    }
}
