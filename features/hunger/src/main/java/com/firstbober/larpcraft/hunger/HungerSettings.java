package com.firstbober.larpcraft.hunger;

/** The gameplay settings the tick and the eating code read; every value is within its documented range. */
public record HungerSettings(
    float exhaustionMultiplier,
    boolean naturalRegeneration,
    int regenMinFood,
    int regenTicks,
    boolean fastRegeneration,
    int fastRegenMinFood,
    int fastRegenTicks,
    boolean starvation,
    int starvationTicks,
    int starvationMinHealth,
    int eatTicks) {

    /** The 26.4.1 values. */
    public static final HungerSettings DEFAULT = new HungerSettings(1.0F, true, 18, 80, true, 20, 10, true, 80, -1, 32);
}
