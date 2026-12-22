package com.firstbober.larpcraft.blocks;

import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropsTest {
    private static RandomGenerator seeded() {
        return RandomGeneratorFactory.of("Xoroshiro128PlusPlus").create(1);
    }

    @Test
    void melonDropsThreeToSevenSlices() {
        RandomGenerator random = seeded();
        for (int i = 0; i < 2000; i++) {
            int count = Drops.melon(random);
            assertTrue(count >= Drops.MELON_MIN && count <= Drops.MELON_MAX, "melon dropped " + count);
        }
    }

    @Test
    void mushroomCapReproducesTheReferenceTableSplit() {
        // -6..2 is nine equally likely draws: seven clamp to 0, and 1 and 2 occur once each.
        RandomGenerator random = seeded();
        int[] counts = new int[3];
        int draws = 90_000;
        for (int i = 0; i < draws; i++) counts[Drops.mushroomCap(random)]++;
        assertEquals(7.0 / 9, (double) counts[0] / draws, 0.01);
        assertEquals(1.0 / 9, (double) counts[1] / draws, 0.01);
        assertEquals(1.0 / 9, (double) counts[2] / draws, 0.01);
    }
}
