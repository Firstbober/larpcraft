package dev.larpest.food;

import net.glasslauncher.mods.gcapi3.api.ConfigCategory;
import net.glasslauncher.mods.gcapi3.api.ConfigEntry;
import net.glasslauncher.mods.gcapi3.api.ConfigRoot;
import dev.larpest.core.FeatureToggle;

/** GCAPI configuration for Larpest Food. */
public final class FoodConfig implements FeatureToggle {
    /** The loaded config; non-null once GCAPI has run its pre-launch load. */
    public static FoodConfig INSTANCE;

    private static boolean startupEnabled = true;

    @ConfigRoot(value = "config", visibleName = "Larpest Food", index = 0)
    public final Root root = new Root();

    public FoodConfig() {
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
        @ConfigEntry(name = "Enabled", comment = "Off: the jar stays installed but adds no foods or stems. Back up worlds before disabling. Applies after a restart.", requiresRestart = true)
        public Boolean enabled = Boolean.TRUE;
    }
}
