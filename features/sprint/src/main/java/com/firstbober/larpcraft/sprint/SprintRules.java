package com.firstbober.larpcraft.sprint;

/**
 * Sprint arithmetic with no dependency on the game, so it is unit-tested directly. Each rule cites the
 * 26.4.1 member it reproduces.
 */
public final class SprintRules {
    /** Total speed while sprinting (26.4.1: {@code SPEED_MODIFIER_SPRINTING}, +0.30). */
    public static final float SPEED_MULTIPLIER = 1.30F;

    /** Field-of-view widening while sprinting (26.4.1: speed factor blended halfway with 1). */
    public static final float FOV_MULTIPLIER = 1.15F;

    /** Horizontal push of a sprint jump (26.4.1: {@code LivingEntity#jumpFromGround}). */
    public static final float SPRINT_JUMP_IMPULSE = 0.2F;

    /** A ground jump's first tick rises 0.42; anything higher is a teleport, not a jump. */
    private static final double MAX_JUMP_RISE = 0.5;

    /** 26.4.1 {@code LocalPlayer#isHorizontalCollisionMinor}: an angle below 8 degrees is minor. */
    private static final double MINOR_COLLISION_COSINE = Math.cos(0.13962634);

    private static final double DEGREES_TO_RADIANS = Math.PI / 180.0;

    private SprintRules() {
    }

    /**
     * The food gate (26.4.1: {@code FoodData#hasEnoughFood} is {@code foodLevel > 6}). Food must be strictly
     * above the threshold unless the player may fly.
     */
    public static boolean hasSprintFood(int foodLevel, boolean mayFly, int minFood) {
        return foodLevel < 0 || mayFly || minFood == 0 || foodLevel > minFood;
    }

    /** Horizontal distance in centimetres, rounded like {@code ServerPlayer#checkMovementStatistics}. */
    public static int centimetres(double dx, double dz) {
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz) * 100.0);
    }

    /** Exhaustion for a distance at a per-metre rate (26.4.1: {@code 0.1 * centimetres * 0.01}). */
    public static float distanceExhaustion(int centimetres, float perMetre) {
        return perMetre * centimetres * 0.01F;
    }

    /** Whether a movement packet's rise is the first tick of a jump from the ground. */
    public static boolean isGroundJump(boolean wasOnGround, double dy) {
        return wasOnGround && dy > 0.0 && dy <= MAX_JUMP_RISE;
    }

    /** X component of a forward push of {@code length} at this yaw, in b1.7.3's movement convention. */
    public static double forwardX(double yawDegrees, double length) {
        return -Math.sin(yawDegrees * DEGREES_TO_RADIANS) * length;
    }

    /** Z component of a forward push of {@code length} at this yaw, in b1.7.3's movement convention. */
    public static double forwardZ(double yawDegrees, double length) {
        return Math.cos(yawDegrees * DEGREES_TO_RADIANS) * length;
    }

    /**
     * X component of where the input wants to move, before collision: {@code sideways} and {@code forward}
     * are the raw input values (26.4.1 {@code xxa}, {@code zza}).
     */
    public static double wantedX(double sideways, double forward, double yawDegrees) {
        return sideways * Math.cos(yawDegrees * DEGREES_TO_RADIANS) - forward * Math.sin(yawDegrees * DEGREES_TO_RADIANS);
    }

    /** Z component of {@link #wantedX}. */
    public static double wantedZ(double sideways, double forward, double yawDegrees) {
        return forward * Math.cos(yawDegrees * DEGREES_TO_RADIANS) + sideways * Math.sin(yawDegrees * DEGREES_TO_RADIANS);
    }

    /**
     * A collision against a wall does not end sprint when the movement that did happen points within 8 degrees
     * of where the input wanted to go (26.4.1: {@code isHorizontalCollisionMinor}).
     */
    public static boolean isCollisionMinor(double wantedX, double wantedZ, double movedX, double movedZ) {
        double wantedLengthSquared = wantedX * wantedX + wantedZ * wantedZ;
        double movedLengthSquared = movedX * movedX + movedZ * movedZ;
        if (wantedLengthSquared < 1.0E-5 || movedLengthSquared < 1.0E-5) return false;
        double dot = wantedX * movedX + wantedZ * movedZ;
        return dot > Math.sqrt(wantedLengthSquared * movedLengthSquared) * MINOR_COLLISION_COSINE;
    }

    /**
     * Field-of-view multiplier (26.4.1: {@code lerp(effectScale, 1, modifier)} with modifier 1.15 while
     * sprinting).
     */
    public static float fovMultiplier(boolean sprinting, boolean flying, float effectScale) {
        float modifier = (sprinting ? FOV_MULTIPLIER : 1) * (flying ? 1.1F : 1);
        return 1 + (modifier - 1) * effectScale;
    }
}
