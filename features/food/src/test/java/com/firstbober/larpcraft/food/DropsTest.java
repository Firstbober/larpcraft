package com.firstbober.larpcraft.food;

import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropsTest {
    private static RandomGenerator seeded(long seed) {
        return RandomGeneratorFactory.of("Xoroshiro128PlusPlus").create(seed);
    }

    @Test
    void melonDropsThreeToSevenSlicesAndEveryCountIsReachable() {
        RandomGenerator random = seeded(1);
        boolean[] seen = new boolean[Drops.MELON_MAX + 1];
        for (int i = 0; i < 4000; i++) {
            int count = Drops.melonSlices(random);
            assertTrue(count >= Drops.MELON_MIN && count <= Drops.MELON_MAX, "melon dropped " + count);
            seen[count] = true;
        }
        for (int count = Drops.MELON_MIN; count <= Drops.MELON_MAX; count++) {
            assertTrue(seen[count], "melon never dropped " + count);
        }
    }

    @Test
    void zombieFleshRollsZeroOneAndTwoEqually() {
        RandomGenerator random = seeded(2);
        int[] counts = new int[Drops.ZOMBIE_FLESH_MAX + 1];
        int draws = 90_000;
        for (int i = 0; i < draws; i++) counts[Drops.zombieFlesh(random)]++;
        for (int count = 0; count <= Drops.ZOMBIE_FLESH_MAX; count++) {
            assertEquals(1.0 / 3, (double) counts[count] / draws, 0.01, "zombie flesh count " + count);
        }
    }
}
