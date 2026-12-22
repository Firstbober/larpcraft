package com.firstbober.larpcraft.core;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeatureMismatchTest {
    private static final Set<String> ALL_FEATURES = Set.of(
        "larpcraft-sprint", "larpcraft-hunger", "larpcraft-creative", "larpcraft-blocks",
        "larpcraft-food", "larpcraft-biomes", "larpcraft-mobs", "larpcraft-structures"
    );

    @Test
    void differenceIsReportedOnBothSidesInOrder() {
        FeatureMismatch mismatch = FeatureMismatch.between(Set.of("larpcraft", "larpcraft-mobs", "larpcraft-zeta"),
            Set.of("larpcraft", "larpcraft-food"));

        assertEquals(new TreeSet<>(Set.of("larpcraft-mobs", "larpcraft-zeta")), mismatch.onlyServer());
        assertEquals(Set.of("larpcraft-food"), mismatch.onlyClient());
        assertTrue(mismatch.reason().contains("Server: [larpcraft-mobs, larpcraft-zeta]"));
        assertTrue(mismatch.reason().contains("Yours: [larpcraft-food]"));
        assertTrue(mismatch.reason().length() <= 100, "the disconnect packet carries at most 100 characters");
    }

    @Test
    void singleFeatureReasonKeepsTheFullModId() {
        String reason = FeatureMismatch.between(Set.of("larpcraft-sprint"), Set.of()).reason();

        assertTrue(reason.contains("larpcraft-sprint"));
        assertTrue(reason.startsWith(FeatureMismatch.PREFIX));
    }

    @Test
    void longReasonUsesCompactWholeNamesAndKeepsBothSides() {
        Set<String> server = Set.of("larpcraft-sprint", "larpcraft-hunger", "larpcraft-creative", "larpcraft-blocks");
        Set<String> client = Set.of("larpcraft-food", "larpcraft-biomes", "larpcraft-mobs", "larpcraft-structures");
        String reason = FeatureMismatch.between(server, client).reason();

        assertTrue(reason.length() <= 100, "the disconnect packet carries at most 100 characters");
        assertTrue(reason.startsWith(FeatureMismatch.PREFIX));
        assertTrue(reason.contains("Server:[blocks,creative,hunger,sprint]"));
        assertTrue(reason.contains("Yours:[biomes,food,mobs,structures]"));
        for (String modId : ALL_FEATURES) {
            String compactName = modId.substring("larpcraft-".length());
            assertTrue(reason.contains(compactName), "missing complete compact name " + compactName);
            assertTrue(!reason.contains(modId), "the long form should not be used for every id");
        }
    }

    @Test
    void loginHelloCodecUsesAllEightBitsUnsigned() {
        Set<String> structures = Set.of("larpcraft-structures");

        assertEquals((byte) 0x80, FeatureSync.encode(structures));
        assertEquals(structures, FeatureSync.decode((byte) 0x80));
        assertEquals(ALL_FEATURES, FeatureSync.decode(FeatureSync.encode(ALL_FEATURES)));
    }

    @Test
    void equalSetsHaveNoMismatch() {
        assertTrue(FeatureMismatch.between(Set.of("larpcraft", "larpcraft-mobs"), Set.of("larpcraft-mobs", "larpcraft")).isEmpty());
    }
}
