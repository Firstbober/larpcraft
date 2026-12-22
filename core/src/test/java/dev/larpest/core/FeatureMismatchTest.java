package dev.larpest.core;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeatureMismatchTest {
    private static final Set<String> ALL_FEATURES = Set.of(
        "larpest-sprint", "larpest-hunger", "larpest-creative", "larpest-blocks",
        "larpest-food", "larpest-biomes", "larpest-mobs", "larpest-structures"
    );

    @Test
    void differenceIsReportedOnBothSidesInOrder() {
        FeatureMismatch mismatch = FeatureMismatch.between(Set.of("larpest", "larpest-mobs", "larpest-zeta"),
            Set.of("larpest", "larpest-food"));

        assertEquals(new TreeSet<>(Set.of("larpest-mobs", "larpest-zeta")), mismatch.onlyServer());
        assertEquals(Set.of("larpest-food"), mismatch.onlyClient());
        assertTrue(mismatch.reason().contains("Server: [larpest-mobs, larpest-zeta]"));
        assertTrue(mismatch.reason().contains("Yours: [larpest-food]"));
        assertTrue(mismatch.reason().length() <= 100, "the disconnect packet carries at most 100 characters");
    }

    @Test
    void singleFeatureReasonKeepsTheFullModId() {
        String reason = FeatureMismatch.between(Set.of("larpest-sprint"), Set.of()).reason();

        assertTrue(reason.contains("larpest-sprint"));
        assertTrue(reason.startsWith(FeatureMismatch.PREFIX));
    }

    @Test
    void longReasonUsesCompactWholeNamesAndKeepsBothSides() {
        Set<String> server = Set.of("larpest-sprint", "larpest-hunger", "larpest-creative", "larpest-blocks");
        Set<String> client = Set.of("larpest-food", "larpest-biomes", "larpest-mobs", "larpest-structures");
        String reason = FeatureMismatch.between(server, client).reason();

        assertTrue(reason.length() <= 100, "the disconnect packet carries at most 100 characters");
        assertTrue(reason.startsWith(FeatureMismatch.PREFIX));
        assertTrue(reason.contains("Server:[blocks,creative,hunger,sprint]"));
        assertTrue(reason.contains("Yours:[biomes,food,mobs,structures]"));
        for (String modId : ALL_FEATURES) {
            String compactName = modId.substring("larpest-".length());
            assertTrue(reason.contains(compactName), "missing complete compact name " + compactName);
            assertTrue(!reason.contains(modId), "the long form should not be used for every id");
        }
    }

    @Test
    void loginHelloCodecUsesAllEightBitsUnsigned() {
        Set<String> structures = Set.of("larpest-structures");

        assertEquals((byte) 0x80, FeatureSync.encode(structures));
        assertEquals(structures, FeatureSync.decode((byte) 0x80));
        assertEquals(ALL_FEATURES, FeatureSync.decode(FeatureSync.encode(ALL_FEATURES)));
    }

    @Test
    void equalSetsHaveNoMismatch() {
        assertTrue(FeatureMismatch.between(Set.of("larpest", "larpest-mobs"), Set.of("larpest-mobs", "larpest")).isEmpty());
    }
}
