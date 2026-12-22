package com.firstbober.larpcraft.biomes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiomeOverlayTest {
    private static final long SEED = BiomeFixture.SEED;

    @Test
    void recordedSitesClassifyAsRecordedHoweverOftenAsked() {
        for (BiomeFixture.Site site : BiomeFixture.SITES) {
            for (int call = 0; call < 3; call++) {
                assertEquals(site.kind(), classify(site), site.name() + " on call " + call);
            }
        }
    }

    @Test
    void everyBiomeHasARecordedColumn() {
        long labelled = BiomeFixture.SITES.stream().filter(site -> site.kind() != null).map(site -> site.kind()).distinct().count();
        assertEquals(BiomeKind.values().length, labelled);
        assertNull(BiomeFixture.VANILLA.kind(), "the untouched site records Beta's own biome");
    }

    @Test
    void hillsAndSwampStayOnTheirGroundAndClimate() {
        double[] temperatures = {0.2, 0.275, 0.5, 0.6, 0.601, 0.9};
        double[] downfalls = {0.3, 0.5, 0.501, 0.9};
        int[] tops = {63, 64, 70, 71, 77, 78, 90};
        int untouched = 0;
        for (int x = -220; x <= 220; x += 11) {
            for (int z = -200; z <= 200; z += 7) {
                int crest = BiomeMasks.domeCrest(SEED, x, z);
                double ridge = Math.abs(BiomeMasks.ridge(SEED, x, z));
                for (int top : tops) for (double temperature : temperatures) for (double downfall : downfalls) {
                    BiomeKind land = BiomeOverlay.classify(SEED, x, z, temperature, downfall, top, false, false);
                    if (land == BiomeKind.WINDSWEPT_HILLS) assertTrue(top >= 78 && temperature <= 0.6, "hills on a " + top + " high column at " + temperature);
                    if (land == BiomeKind.SWAMP) {
                        assertTrue(top >= 63 && top <= 70 && temperature >= 0.275 && temperature <= 0.6 && downfall > 0.5,
                            "swamp on a " + top + " high column at " + temperature + "/" + downfall);
                    }
                    if (land == BiomeKind.RIVER) assertTrue(ridge < 0.05 && temperature >= 0.5, "warm river");
                    if (land == BiomeKind.FROZEN_RIVER) assertTrue(ridge < 0.05 && temperature < 0.5, "frozen river");
                    if (crest >= 64) assertEquals(BiomeKind.MUSHROOM_FIELDS, land, "a dome takes the column");
                    else {
                        assertFalse(land == BiomeKind.MUSHROOM_FIELDS, "no dome, no mushroom fields");
                        if (land == null) untouched++;
                    }
                    BiomeKind sea = BiomeOverlay.classify(SEED, x, z, temperature, downfall, top, true, false);
                    BiomeKind frozen = BiomeOverlay.classify(SEED, x, z, temperature, downfall, top, true, true);
                    assertEquals(crest >= 64 ? BiomeKind.MUSHROOM_FIELDS : BiomeKind.OCEAN, sea, "sea labels");
                    assertEquals(crest >= 64 ? BiomeKind.MUSHROOM_FIELDS : BiomeKind.FROZEN_OCEAN, frozen, "frozen sea labels");
                }
            }
        }
        assertTrue(untouched > 0, "some columns keep Beta's biome");
    }

    @Test
    void mushroomFieldsOnlyInsideADome() {
        BiomeFixture.Site site = BiomeFixture.MUSHROOM_FIELDS;
        int crest = BiomeMasks.domeCrest(SEED, site.x(), site.z());
        assertTrue(crest >= 66 && crest <= 68, "the site is near the dome's centre: crest " + crest);
        for (int x = site.x() - 120; x <= site.x() + 120; x += 3) {
            for (int z = site.z() - 120; z <= site.z() + 120; z += 3) {
                int here = BiomeMasks.domeCrest(SEED, x, z);
                BiomeKind kind = BiomeOverlay.classify(SEED, x, z, 0.9, 0.9, 63, false, false);
                assertEquals(here >= 64, kind == BiomeKind.MUSHROOM_FIELDS, "dome crest " + here + " at " + x + "," + z);
            }
        }
    }

    @Test
    void emptyColumnsKeepBetaBiomeWhateverTheClimate() {
        for (double temperature : new double[]{0.1, 0.4, 0.6, 0.9}) {
            assertNull(BiomeOverlay.classify(SEED, BiomeFixture.SWAMP.x(), BiomeFixture.SWAMP.z(), temperature, 0.9, -1, false, false));
        }
    }

    private static BiomeKind classify(BiomeFixture.Site site) {
        return BiomeOverlay.classify(SEED, site.x(), site.z(), site.temperature(), site.downfall(), site.top(), site.sea(), site.ice());
    }
}
