package com.firstbober.larpcraft.food;

import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MelonStemTest {
    private static RandomGenerator seeded(long seed) {
        return RandomGeneratorFactory.of("Xoroshiro128PlusPlus").create(seed);
    }

    private static float[] ground(boolean centreMoist, boolean allFarmland, boolean allMoist) {
        float[] ground = new float[9];
        for (int i = 0; i < 9; i++) {
            boolean centre = i == 4;
            boolean farmland = centre || allFarmland;
            ground[i] = MelonStem.groundValue(farmland, centre ? centreMoist : allMoist, centre);
        }
        return ground;
    }

    @Test
    void growthSpeedMatchesTheReferenceMoistureArithmetic() {
        assertEquals(2.0F, MelonStem.growthSpeed(ground(false, false, false), false, false, false), 1.0e-6F);
        assertEquals(4.0F, MelonStem.growthSpeed(ground(true, false, false), false, false, false), 1.0e-6F);
        assertEquals(4.0F, MelonStem.growthSpeed(ground(false, true, false), false, false, false), 1.0e-6F);
        assertEquals(10.0F, MelonStem.growthSpeed(ground(true, true, true), false, false, false), 1.0e-6F);
        assertEquals(5.0F, MelonStem.growthSpeed(ground(true, true, true), true, true, false), 1.0e-6F);
        assertEquals(5.0F, MelonStem.growthSpeed(ground(true, true, true), false, false, true), 1.0e-6F);
        assertEquals(10.0F, MelonStem.growthSpeed(ground(true, true, true), true, false, false), 1.0e-6F);
        assertEquals(0.75F, MelonStem.groundValue(true, true, false), 1.0e-7F);
        assertEquals(0.0F, MelonStem.groundValue(false, true, true), 0.0F);
    }

    @Test
    void growthRollIsBoundedBetweenTheSlowestAndTheFastestStem() {
        // (int)(25 / speed) + 1 for the growth speeds a planted stem can have.
        assertEquals(26, MelonStem.growthDenominator(1.0F));
        assertEquals(13, MelonStem.growthDenominator(2.0F));
        assertEquals(9, MelonStem.growthDenominator(3.0F));
        assertEquals(6, MelonStem.growthDenominator(5.0F));
        assertEquals(2, MelonStem.growthDenominator(25.0F));
        assertEquals(1, MelonStem.growthDenominator(50.0F));
        // The slowest stem, dry farmland under a diagonal neighbour, grows at 1/26 per random tick; the
        // fastest, nine moist farmland blocks, at 1/3; moisture never lowers the chance.
        float slowest = MelonStem.growthSpeed(ground(false, false, false), false, false, true);
        float fastest = MelonStem.growthSpeed(ground(true, true, true), false, false, false);
        assertEquals(26, MelonStem.growthDenominator(slowest));
        assertEquals(3, MelonStem.growthDenominator(fastest));
        for (int moisture = 0; moisture <= 1; moisture++) {
            for (boolean farmland : new boolean[]{false, true}) {
                float speed = MelonStem.growthSpeed(ground(moisture == 1, farmland, moisture == 1), false, false, false);
                assertTrue(MelonStem.growthDenominator(speed) >= 3 && MelonStem.growthDenominator(speed) <= 26);
            }
        }
    }

    @Test
    void directionDrawCoversTheFourHorizontalSidesInReferenceOrder() {
        RandomGenerator random = seeded(3);
        boolean[] seen = new boolean[4];
        for (int i = 0; i < 4000; i++) seen[MelonStem.direction(random)] = true;
        for (int direction = 0; direction < 4; direction++) assertTrue(seen[direction], "direction " + direction + " never drawn");
        // Direction.Plane.HORIZONTAL: north (-z), east (+x), south (+z), west (-x).
        assertArrayEquals(new int[]{0, 1, 0, -1}, MelonStem.DX);
        assertArrayEquals(new int[]{-1, 0, 1, 0}, MelonStem.DZ);
    }

    @Test
    void seedsCoverZeroToThreeForEveryAgeAndFollowTheBinomial() {
        RandomGenerator random = seeded(4);
        int draws = 60_000;
        for (int age = 0; age <= MelonStem.ATTACHED; age++) {
            int[] counts = new int[4];
            long total = 0;
            for (int i = 0; i < draws; i++) {
                int count = 0;
                for (int trial = 0; trial < 3; trial++) if (MelonStem.dropsSeed(random, age)) count++;
                counts[count]++;
                total += count;
            }
            for (int count = 0; count <= 3; count++) assertTrue(counts[count] > 0, "age " + age + " never dropped " + count);
            assertEquals(3 * MelonStem.seedProbability(age), (double) total / draws, 0.05, "age " + age);
        }
        assertEquals(1.0F / 15, MelonStem.seedProbability(0), 1.0e-7F);
        assertEquals(8.0F / 15, MelonStem.seedProbability(MelonStem.MAX_AGE), 1.0e-7F);
        assertEquals(0.53333336F, MelonStem.seedProbability(MelonStem.ATTACHED), 1.0e-6F);
    }

    @Test
    void tintFollowsTheStemCurveAndTheAttachedConstant() {
        assertEquals(0xFF00FF00, MelonStem.tint(0));
        assertEquals(0xFF40EF08, MelonStem.tint(2));
        assertEquals(0xFFE0C71C, MelonStem.tint(MelonStem.MAX_AGE));
        assertEquals(MelonStem.ATTACHED_TINT, MelonStem.tint(MelonStem.ATTACHED));
        assertEquals(-2046180, MelonStem.tint(MelonStem.ATTACHED));
    }
}
