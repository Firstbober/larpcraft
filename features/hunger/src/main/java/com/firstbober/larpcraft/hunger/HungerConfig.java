package com.firstbober.larpcraft.hunger;

import com.firstbober.larpcraft.core.FeatureToggle;
import net.glasslauncher.mods.gcapi3.api.ConfigCategory;
import net.glasslauncher.mods.gcapi3.api.ConfigEntry;
import net.glasslauncher.mods.gcapi3.api.ConfigRoot;

/**
 * Larpcraft Hunger's config: one GCAPI root in {@code config/larpcraft-hunger/config.yml}.
 *
 * <p>The Feature category controls whether this jar is active; disabling it takes effect after a restart.
 * Every gameplay setting is server-synced, so a server's values apply to everyone on it. GCAPI constructs
 * this class for the {@code gcapi3} entrypoint and loads the file into it, which is when {@link #INSTANCE}
 * is set.
 */
public final class HungerConfig implements FeatureToggle {
    /** The loaded config; non-null once GCAPI has run its pre-launch load. */
    public static HungerConfig INSTANCE;

    private static boolean startupEnabled = true;

    @ConfigRoot(value = "config", visibleName = "Larpcraft Hunger", index = 0)
    public final Root root = new Root();

    public HungerConfig() {
        INSTANCE = this;
    }

    @Override
    public void captureStartupToggle() {
        startupEnabled = root.feature.enabled;
    }

    /** Whether this jar's feature is active; the config is treated as enabled before GCAPI loads it. */
    public static boolean enabled() {
        return startupEnabled;
    }

    /** The settings in range: a valid number outside its documented range uses the nearest bound. */
    public static HungerSettings settings() {
        Root config = INSTANCE.root;
        return new HungerSettings(
            clamp(config.drain.exhaustionMultiplier, 0.0F, 100.0F),
            config.regeneration.naturalRegeneration,
            clamp(config.regeneration.regenMinFood, 0, 20),
            clamp(config.regeneration.regenTicks, 1, 72000),
            config.regeneration.fastRegeneration,
            clamp(config.regeneration.fastRegenMinFood, 0, 20),
            clamp(config.regeneration.fastRegenTicks, 1, 72000),
            config.starvation.starvation,
            clamp(config.starvation.starvationTicks, 1, 72000),
            clamp(config.starvation.starvationMinHealth, -1, 20),
            clamp(config.eating.eatTicks, 1, 72000));
    }

    private static int clamp(Integer value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(Float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static final class Root {
        @ConfigCategory(name = "Feature")
        public final Feature feature = new Feature();

        @ConfigCategory(name = "Drain", multiplayerSynced = true)
        public final Drain drain = new Drain();

        @ConfigCategory(name = "Regeneration", multiplayerSynced = true)
        public final Regeneration regeneration = new Regeneration();

        @ConfigCategory(name = "Starvation", multiplayerSynced = true)
        public final Starvation starvation = new Starvation();

        @ConfigCategory(name = "Eating", multiplayerSynced = true)
        public final Eating eating = new Eating();
    }

    public static final class Feature {
        @ConfigEntry(name = "Enabled", requiresRestart = true,
            comment = "Off: the jar stays installed but adds nothing. Back up worlds before disabling. Applies after a restart.")
        public Boolean enabled = Boolean.TRUE;
    }

    public static final class Drain {
        @ConfigEntry(name = "Exhaustion multiplier", minValue = -Float.MAX_VALUE, maxValue = Float.MAX_VALUE,
            comment = "Multiplies every exhaustion source once: sprinting, jumping, swimming, mining, attacking, damage taken and healing. Effective range: 0-100. 0 means activity never drains food.")
        public Float exhaustionMultiplier = Float.valueOf(1.0F);
    }

    public static final class Regeneration {
        @ConfigEntry(name = "Natural regeneration",
            comment = "Off disables both healing branches. Starvation is unaffected.")
        public Boolean naturalRegeneration = Boolean.TRUE;

        @ConfigEntry(name = "Regeneration minimum food", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Ordinary regeneration needs at least this much food. Effective range: 0-20.")
        public Integer regenMinFood = Integer.valueOf(18);

        @ConfigEntry(name = "Regeneration ticks", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Ticks between ordinary regeneration heals. Effective range: 1-72000.")
        public Integer regenTicks = Integer.valueOf(80);

        @ConfigEntry(name = "Fast regeneration",
            comment = "Enables healing from saturation at high food, every fast ticks.")
        public Boolean fastRegeneration = Boolean.TRUE;

        @ConfigEntry(name = "Fast regeneration minimum food", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Fast regeneration needs at least this much food and positive saturation. Effective range: 0-20.")
        public Integer fastRegenMinFood = Integer.valueOf(20);

        @ConfigEntry(name = "Fast regeneration ticks", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Ticks between fast regeneration heals. Effective range: 1-72000.")
        public Integer fastRegenTicks = Integer.valueOf(10);
    }

    public static final class Starvation {
        @ConfigEntry(name = "Starvation", comment = "Off: zero food never damages.")
        public Boolean starvation = Boolean.TRUE;

        @ConfigEntry(name = "Starvation ticks", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "Ticks between starvation damages at zero food. Effective range: 1-72000.")
        public Integer starvationTicks = Integer.valueOf(80);

        @ConfigEntry(name = "Starvation minimum health", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "-1 keeps the 26.4.1 difficulty rule (Easy stops at 10 health, Normal at 1, Hard never). Any other value is a health floor on every difficulty. Effective range: -1-20.")
        public Integer starvationMinHealth = Integer.valueOf(-1);
    }

    public static final class Eating {
        @ConfigEntry(name = "Eating ticks", minValue = Integer.MIN_VALUE, maxValue = Integer.MAX_VALUE,
            comment = "How long eating any food takes, in ticks. Effective range: 1-72000.")
        public Integer eatTicks = Integer.valueOf(32);
    }
}
