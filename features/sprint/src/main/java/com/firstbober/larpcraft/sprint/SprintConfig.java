package com.firstbober.larpcraft.sprint;

import com.firstbober.larpcraft.core.FeatureToggle;
import net.glasslauncher.mods.gcapi3.api.ConfigCategory;
import net.glasslauncher.mods.gcapi3.api.ConfigEntry;
import net.glasslauncher.mods.gcapi3.api.ConfigRoot;

/**
 * Larpcraft Sprint's config: one GCAPI root in {@code config/larpcraft-sprint/config.yml}.
 *
 * <p>The Feature/Enabled entry leaves the jar installed but makes it behave as absent; changes apply after restart.
 * Every default is the 26.4.1 value. GCAPI constructs this class for the {@code gcapi3} entrypoint and sets
 * {@link #INSTANCE} when it loads the file.
 */
public final class SprintConfig implements FeatureToggle {
    /** The loaded config; non-null once GCAPI has run its pre-launch load. */
    public static SprintConfig INSTANCE;

    private static boolean startupEnabled = true;

    @ConfigRoot(value = "config", visibleName = "Larpcraft Sprint", index = 0)
    public final Root root = new Root();

    public SprintConfig() {
        INSTANCE = this;
    }

    @Override
    public void captureStartupToggle() {
        startupEnabled = root.feature.enabled;
    }

    public static boolean enabled() {
        return startupEnabled;
    }

    public static boolean toggleSprint() {
        return INSTANCE.root.client.toggleSprint;
    }

    public static int doubleTapWindow() {
        return Math.max(0, Math.min(10, INSTANCE.root.client.doubleTapWindow));
    }

    public static float fovEffectScale() {
        return Math.max(0, Math.min(1, INSTANCE.root.client.fovEffectScale));
    }

    public static int minFoodToSprint() {
        return Math.max(0, Math.min(20, INSTANCE.root.gameplay.minFoodToSprint));
    }

    public static float sprintExhaustion() {
        return Math.max(0, Math.min(100, INSTANCE.root.gameplay.sprintExhaustion));
    }

    public static float sprintJumpExhaustion() {
        return Math.max(0, Math.min(100, INSTANCE.root.gameplay.sprintJumpExhaustion));
    }

    public static final class Root {
        @ConfigCategory(name = "Feature")
        public final Feature feature = new Feature();

        @ConfigCategory(name = "Client")
        public final Client client = new Client();

        @ConfigCategory(name = "Gameplay", multiplayerSynced = true)
        public final Gameplay gameplay = new Gameplay();
    }

    public static final class Feature {
        @ConfigEntry(name = "Enabled", requiresRestart = true,
            comment = "Off: the jar stays installed but adds nothing. Back up worlds before disabling. Applies after a restart.")
        public Boolean enabled = Boolean.TRUE;
    }

    /** Local to each player; changes apply immediately and are not synced. */
    public static final class Client {
        @ConfigEntry(name = "Toggle sprint", comment = "Off: hold the sprint key. On: the sprint key toggles sprinting.")
        public Boolean toggleSprint = Boolean.FALSE;

        @ConfigEntry(name = "Double-tap window", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Effective range: 0–10 ticks. 0 disables double-tap.")
        public Integer doubleTapWindow = Integer.valueOf(7);

        @ConfigEntry(name = "FOV effect scale", minValue = -Float.MAX_VALUE, maxValue = Float.MAX_VALUE,
            comment = "Effective range: 0–1. 0 turns field-of-view widening off.")
        public Float fovEffectScale = Float.valueOf(1.0F);
    }

    /**
     * Gameplay: the server's values apply on a server, the local ones in singleplayer. They only have an
     * effect while Larpcraft Hunger is installed; without it there is no food level to gate on or to drain.
     */
    public static final class Gameplay {
        @ConfigEntry(name = "Minimum food to sprint", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Sprint needs more food than this. 0 disables the gate. Effective range: 0–20.")
        public Integer minFoodToSprint = Integer.valueOf(6);

        @ConfigEntry(name = "Sprint exhaustion", minValue = -Float.MAX_VALUE, maxValue = Float.MAX_VALUE,
            comment = "Exhaustion per ground metre. Effective range: 0–100.")
        public Float sprintExhaustion = Float.valueOf(0.1F);

        @ConfigEntry(name = "Sprint jump exhaustion", minValue = -Float.MAX_VALUE, maxValue = Float.MAX_VALUE,
            comment = "Exhaustion per sprint jump. Effective range: 0–100.")
        public Float sprintJumpExhaustion = Float.valueOf(0.2F);
    }
}
