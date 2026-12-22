package dev.larpest.sprint;

import net.glasslauncher.mods.gcapi3.api.ConfigCategory;
import net.glasslauncher.mods.gcapi3.api.ConfigEntry;
import net.glasslauncher.mods.gcapi3.api.ConfigRoot;

/**
 * Larpest Sprint's config: one GCAPI root in {@code config/larpest-sprint/config.yml}.
 *
 * <p>There is no on/off entry; removing the jar is the only switch. Every default is the 26.4.1 value.
 * GCAPI constructs this class for the {@code gcapi3} entrypoint and loads the file into it, which is when
 * {@link #INSTANCE} is set.
 */
public final class SprintConfig {
    /** The loaded config; non-null once GCAPI has run its pre-launch load. */
    public static SprintConfig INSTANCE;

    @ConfigRoot(value = "config", visibleName = "Larpest Sprint", index = 0)
    public final Root root = new Root();

    public SprintConfig() {
        INSTANCE = this;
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
        @ConfigCategory(name = "Client")
        public final Client client = new Client();

        @ConfigCategory(name = "Gameplay", multiplayerSynced = true)
        public final Gameplay gameplay = new Gameplay();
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
     * effect while Larpest Hunger is installed; without it there is no food level to gate on or to drain.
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
