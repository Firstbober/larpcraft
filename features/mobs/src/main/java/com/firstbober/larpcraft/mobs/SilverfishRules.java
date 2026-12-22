package com.firstbober.larpcraft.mobs;

import net.minecraft.util.math.MathHelper;

import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * Pure 26.4.1 rules of the silverfish: the friend wake-up scan and the death drops of the three mobs,
 * kept free of world access so their order and ranges can be checked.
 */
public final class SilverfishRules {
    /** Damage with an attacker starts this timer; the scan runs when it expires. */
    public static final int WAKE_DELAY = 20;
    public static final int WAKE_HORIZONTAL = 10;
    public static final int WAKE_VERTICAL = 5;
    /** An idle silverfish tries to merge once per ten checks. */
    public static final int MERGE_CHANCE = 10;
    /** Other silverfish within this distance are alerted. */
    public static final double ALERT_RANGE = 16.0;

    public static boolean withinAlertRange(double dx, double dy, double dz) {
        return dx * dx + dy * dy + dz * dz <= ALERT_RANGE * ALERT_RANGE;
    }

    /** The reference iteration: 0, 1, -1, 2, -2 ... up to the radius, both ends included. */
    public static int offset(int index) {
        if (index == 0) return 0;
        return index % 2 == 1 ? (index + 1) / 2 : -(index / 2);
    }

    /** Whether an infested block sits at a position; the world or a test answers. */
    @FunctionalInterface
    public interface InfestedAt {
        boolean test(int x, int y, int z);
    }

    /** Removes an infested block, releasing what it holds. */
    @FunctionalInterface
    public interface Destroy {
        void at(int x, int y, int z);
    }

    /**
     * Visits every block of the x, z +-10 / y +-5 box around the caller in the reference order (y outer,
     * x middle, z inner, each 0, 1, -1, 2, -2 ...). Every infested block found is destroyed through
     * {@code destroy}, and after each find the coin ends the scan at one half. Returns the number destroyed.
     */
    public static int wakeUp(int x, int y, int z, InfestedAt infested, BooleanSupplier coin, Destroy destroy) {
        int destroyed = 0;
        int horizontal = WAKE_HORIZONTAL * 2 + 1;
        int vertical = WAKE_VERTICAL * 2 + 1;
        for (int yIndex = 0; yIndex < vertical; yIndex++) {
            int dy = offset(yIndex);
            for (int xIndex = 0; xIndex < horizontal; xIndex++) {
                int dx = offset(xIndex);
                for (int zIndex = 0; zIndex < horizontal; zIndex++) {
                    int dz = offset(zIndex);
                    int bx = x + dx;
                    int by = y + dy;
                    int bz = z + dz;
                    if (infested.test(bx, by, bz)) {
                        destroy.at(bx, by, bz);
                        destroyed++;
                        if (coin.getAsBoolean()) return destroyed;
                    }
                }
            }
        }
        return destroyed;
    }

    /** Enderman death drops 0-1 pearls uniformly. */
    public static int pearls(Random random) {
        return random.nextInt(2);
    }

    /** Cave spider death drops 0-2 string uniformly. */
    public static int string(Random random) {
        return random.nextInt(3);
    }

    /** A merge picks one of the six directions, up and down included. */
    public static int[] mergeDirection(Random random) {
        int axis = random.nextInt(3);
        int sign = random.nextBoolean() ? 1 : -1;
        int[] direction = new int[3];
        direction[axis] = sign;
        return direction;
    }

    /** The distance walked since the last step sound, scaled as Beta's own step accumulator is. */
    public static float stepDistance(float accumulated, double dx, double dz) {
        return accumulated + MathHelper.sqrt((float) (dx * dx + dz * dz)) * 0.6F;
    }

    private SilverfishRules() {
    }
}
