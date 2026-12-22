package com.firstbober.larpcraft.structures;

import com.firstbober.larpcraft.structures.gen.Placement;
import com.firstbober.larpcraft.structures.gen.Seeds;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Placement rules 1 to 4 with {@code java.util.Random}: where structures start and how often. */
class PlacementTest {
    private static final int SCAN = 64;

    @Test
    void seedZeroGivesTheFixtureStarts() {
        long seed = StructureFixture.SEED;
        assertTrue(Placement.isMineshaftChunk(seed, StructureFixture.MINESHAFT_CHUNK_X, StructureFixture.MINESHAFT_CHUNK_Z));
        // Every chunk closer to the origin than the fixture one fails the mineshaft test.
        for (int x = -SCAN; x <= SCAN; x++) {
            for (int z = -SCAN; z <= SCAN; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                int fixtureRing = Math.max(Math.abs(StructureFixture.MINESHAFT_CHUNK_X), Math.abs(StructureFixture.MINESHAFT_CHUNK_Z));
                if (ring < fixtureRing) {
                    assertTrue(!Placement.isMineshaftChunk(seed, x, z), "mineshaft at " + x + ", " + z);
                }
            }
        }
        assertArrayEquals(new int[]{StructureFixture.VILLAGE_CHUNK_X, StructureFixture.VILLAGE_CHUNK_Z},
            Placement.villageStartChunk(seed, 0, 0));
    }

    @Test
    void villageCandidatesFollowSpacingAndSeparation() {
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            long seed = random.nextLong();
            int regionX = random.nextInt(40) - 20, regionZ = random.nextInt(40) - 20;
            int[] chunk = Placement.villageStartChunk(seed, regionX, regionZ);
            assertEquals(regionX, Math.floorDiv(chunk[0], Placement.VILLAGE_SPACING));
            assertEquals(regionZ, Math.floorDiv(chunk[1], Placement.VILLAGE_SPACING));
            int spread = Placement.VILLAGE_SPACING - Placement.VILLAGE_SEPARATION;
            assertTrue(Math.floorMod(chunk[0], Placement.VILLAGE_SPACING) < spread, "x " + chunk[0]);
            assertTrue(Math.floorMod(chunk[1], Placement.VILLAGE_SPACING) < spread, "z " + chunk[1]);
        }
        // A chunk near a region border is reachable from two regions; most chunks from one.
        assertEquals(0, Placement.minVillageRegion(15));
        assertEquals(0, Placement.maxVillageRegion(15));
        assertEquals(0, Placement.minVillageRegion(40));
        assertEquals(1, Placement.maxVillageRegion(40));
        assertEquals(-1, Placement.minVillageRegion(-1));
        assertEquals(0, Placement.maxVillageRegion(-1));
    }

    @Test
    void mineshaftsStartInAboutFourChunksInAThousand() {
        long seed = 0;
        int passed = 0;
        for (int x = 0; x < 400; x++) {
            for (int z = 0; z < 400; z++) {
                if (Placement.isMineshaftChunk(seed, x, z)) passed++;
            }
        }
        assertEquals(Placement.MINESHAFT_FREQUENCY, passed / 160_000.0, 0.0005);
    }

    @Test
    void seedsReproduceTheReferenceFormulas() {
        Random salted = Seeds.largeFeatureWithSalt(5, 3, -4, 10387312);
        Random expected = new Random();
        expected.setSeed(3 * 341873128712L + (-4) * 132897987541L + 5 + 10387312);
        assertEquals(expected.nextLong(), salted.nextLong());

        Random large = Seeds.largeFeature(7, 12, -3);
        expected.setSeed(7);
        long xScale = expected.nextLong(), zScale = expected.nextLong();
        expected.setSeed(12 * xScale ^ (-3) * zScale ^ 7);
        assertEquals(expected.nextDouble(), large.nextDouble());
    }
}
