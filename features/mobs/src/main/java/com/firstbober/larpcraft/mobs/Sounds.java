package com.firstbober.larpcraft.mobs;

/** The 26.4.1 sound events this jar ships, named as StationAPI's Audio Loader registers them. */
public final class Sounds {
    private static final String NAMESPACE = MobsFeature.MOD_ID + ":";

    public static final String ENDERMAN_IDLE = NAMESPACE + "enderman_ambient";
    public static final String ENDERMAN_SCREAM = NAMESPACE + "enderman_scream";
    public static final String ENDERMAN_STARE = NAMESPACE + "enderman_stare";
    public static final String ENDERMAN_HURT = NAMESPACE + "enderman_hit";
    public static final String ENDERMAN_DEATH = NAMESPACE + "enderman_death";
    /** Both teleport events of 26.4.1 resolve to the same two files. */
    public static final String TELEPORT = NAMESPACE + "enderman_teleport";
    public static final String PEARL_THROW = NAMESPACE + "ender_pearl_throw";

    public static final String SILVERFISH_SAY = NAMESPACE + "silverfish_ambient";
    public static final String SILVERFISH_HURT = NAMESPACE + "silverfish_hit";
    public static final String SILVERFISH_DEATH = NAMESPACE + "silverfish_death";
    public static final String SILVERFISH_STEP = NAMESPACE + "silverfish_step";

    private Sounds() {
    }
}
