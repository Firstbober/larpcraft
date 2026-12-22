package com.firstbober.larpcraft.biomes;

import com.firstbober.larpcraft.core.FeatureToggle;
import net.glasslauncher.mods.gcapi3.api.ConfigCategory;
import net.glasslauncher.mods.gcapi3.api.ConfigEntry;
import net.glasslauncher.mods.gcapi3.api.ConfigRoot;

/** Larpcraft Biomes' config in {@code config/larpcraft-biomes/config.yml}. */
public final class BiomesConfig implements FeatureToggle {
    private static boolean startupEnabled = true;
    public static BiomesConfig INSTANCE;

    @ConfigRoot(value = "config", visibleName = "Larpcraft Biomes", index = 0)
    public final Root root = new Root();

    public BiomesConfig() {
        INSTANCE = this;
    }

    public static boolean enabled() {
        return startupEnabled;
    }

    @Override
    public void captureStartupToggle() {
        startupEnabled = root.feature.enabled;
    }

    public static final class Root {
        @ConfigCategory(name = "Feature")
        public final Feature feature = new Feature();
    }

    public static final class Feature {
        @ConfigEntry(name = "Enabled", comment = "Off: the jar stays installed but adds no biomes or terrain. Back up worlds before changing this setting. Applies after a restart.", requiresRestart = true)
        public Boolean enabled = Boolean.TRUE;
    }
}
