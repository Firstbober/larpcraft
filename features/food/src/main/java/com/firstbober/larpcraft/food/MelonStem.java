package com.firstbober.larpcraft.food;

import java.util.random.RandomGenerator;

/**
 * The melon stem's arithmetic, as 26.4.1's {@code StemBlock}, {@code CropBlock#getGrowthSpeed},
 * {@code BlockLootSubProvider#createStemDrops} and {@code BlockTintSources#stem} define it.
 */
public final class MelonStem {
    /** {@code StemBlock#MAX_AGE}: a stem grows through ages 0..7. */
    public static final int MAX_AGE = 7;
    /** This jar's attached stem: metadata 8 marks a stem that has placed its melon. */
    public static final int ATTACHED = MAX_AGE + 1;
    /** {@code Direction.Plane.HORIZONTAL.getRandomDirection}: north, east, south, west, in that order. */
    public static final int[] DX = {0, 1, 0, -1};
    public static final int[] DZ = {-1, 0, 1, 0};
    /** {@code BlockColors}: every attached stem is drawn in one constant colour. */
    public static final int ATTACHED_TINT = -2046180;

    private MelonStem() {
    }

    /**
     * {@code CropBlock#getGrowthSpeed}: 1 plus the nine ground values, halved when stems stand on both axes
     * or at a diagonal.
     *
     * @param ground       what each of the nine blocks below and around the stem contributes: 3 for moist
     *                     farmland, 1 for dry farmland, 0 otherwise, a quarter of that outside the centre
     * @param horizontal   a stem on the x axis beside it
     * @param vertical     a stem on the z axis beside it
     * @param diagonal     a stem at a diagonal
     */
    public static float growthSpeed(float[] ground, boolean horizontal, boolean vertical, boolean diagonal) {
        float speed = 1.0F;
        for (float value : ground) speed += value;
        if (horizontal && vertical || diagonal) speed /= 2.0F;
        return speed;
    }

    /** One ground block's contribution: farmland counts, a moist one three times as much, a quarter off the centre. */
    public static float groundValue(boolean farmland, boolean moist, boolean centre) {
        float value = !farmland ? 0.0F : moist ? 3.0F : 1.0F;
        return centre ? value : value / 4.0F;
    }

    /** {@code StemBlock#randomTick}: the growth roll succeeds when {@code nextInt(denominator)} is 0. */
    public static int growthDenominator(float speed) {
        return (int) (25.0F / speed) + 1;
    }

    /** The horizontal direction a fruiting stem rolls, as an index into {@link #DX} and {@link #DZ}. */
    public static int direction(RandomGenerator random) {
        return random.nextInt(DX.length);
    }

    /** {@code createStemDrops}: {@code binomial(3, (age + 1) / 15)}; the attached stem's {@code 8/15} is age 7's plus one. */
    public static float seedProbability(int age) {
        return (Math.min(age, MAX_AGE) + 1) / 15.0F;
    }

    /** One of the three binomial trials of a stem's seed drop. */
    public static boolean dropsSeed(RandomGenerator random, int age) {
        return random.nextFloat() < seedProbability(age);
    }

    /** {@code BlockTintSources#stem}: RGB(age × 32, 255 − age × 8, age × 4); the attached stem keeps its constant. */
    public static int tint(int age) {
        if (age >= ATTACHED) return ATTACHED_TINT;
        return 0xFF000000 | (age * 32 << 16) | (255 - age * 8 << 8) | age * 4;
    }
}
