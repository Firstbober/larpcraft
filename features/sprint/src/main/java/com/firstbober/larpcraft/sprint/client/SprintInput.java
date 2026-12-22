package com.firstbober.larpcraft.sprint.client;

/**
 * Local player's keyboard state and sprint bookkeeping for one tick to the next. Lives on the
 * {@code ClientPlayerEntity}, so it resets when the player entity is replaced.
 */
public final class SprintInput {
    public boolean sprintKeyHeld;
    public boolean sprintToggled;
    public boolean backKey;
    public boolean startedWithKey;
    /** Ticks left in the forward double-tap window; 0 means closed. */
    public int triggerTime;
    public boolean hadForwardImpulse;
    /** Input that produced the last tick's movement, and where that movement started. */
    public float lastSideways;
    public float lastForward;
    public float lastYaw;
    public double lastX = Double.NaN;
    public double lastZ;

    /** The game released every key (a screen opened or the window lost focus). */
    public void reset() {
        sprintKeyHeld = false;
        hadForwardImpulse = false;
        backKey = false;
        triggerTime = 0;
    }
}
