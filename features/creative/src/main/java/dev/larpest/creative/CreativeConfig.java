package dev.larpest.creative;

import dev.larpest.core.FeatureToggle;
import net.glasslauncher.mods.gcapi3.api.ConfigCategory;
import net.glasslauncher.mods.gcapi3.api.ConfigEntry;
import net.glasslauncher.mods.gcapi3.api.ConfigRoot;

/** Larpest Creative's on/off config in {@code config/larpest-creative/config.yml}. */
public final class CreativeConfig implements FeatureToggle {
    /** The loaded config; non-null once GCAPI has run its pre-launch load. */
    public static CreativeConfig INSTANCE;

    private static boolean startupEnabled = true;

    @ConfigRoot(value = "config", visibleName = "Larpest Creative", index = 0)
    public final Root root = new Root();

    public CreativeConfig() {
        INSTANCE = this;
    }

    @Override
    public void captureStartupToggle() {
        startupEnabled = root.feature.enabled;
    }

    public static boolean enabled() {
        return startupEnabled;
    }

    public static final class Root {
        @ConfigCategory(name = "Feature")
        public final Feature feature = new Feature();
    }

    public static final class Feature {
        @ConfigEntry(name = "Enabled", requiresRestart = true,
            comment = "Off: the jar stays installed but adds nothing. Back up worlds before disabling. Applies after a restart.")
        public Boolean enabled = Boolean.TRUE;
    }
}
